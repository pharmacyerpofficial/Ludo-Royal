package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.rememberTextMeasurer
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Constraints
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import com.example.game.BoardGeometry
import com.example.game.BoardLayout
import com.example.game.ChessPromotion
import com.example.game.HexCellFrame
import com.example.game.LudoEngine
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.TokenState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.BoardFrameColor
import com.example.ui.theme.BoardGridLine
import com.example.ui.theme.BoardPaper
import com.example.ui.theme.BoardStarIcon
import com.example.ui.theme.BoardStarTint
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.PlayerPalette
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.hypot
import kotlin.math.roundToInt
import kotlin.math.sin

private data class RenderedToken(
  val token: TokenState,
  val targetX: Float, // normalized 0f..1f
  val targetY: Float, // normalized 0f..1f
  val scaleFactor: Float,
  val isLegal: Boolean,
  val isMoving: Boolean,
)

private data class BoardThemePalette(
  val paper: Color,
  val gridLine: Color,
  val starTint: Color,
  val starIcon: Color,
  val hexBackdrop: Color,
  val frameBg: Color,
  val frameBorder: Color,
)

private fun boardThemePalette(themeId: String): BoardThemePalette = when (themeId) {
  "board_classic_wood" -> BoardThemePalette(
    paper = Color(0xFFEBD3AE),
    gridLine = Color(0xFF7B4B2A),
    starTint = Color(0xFFD9AE73),
    starIcon = Color(0xFF5A3318),
    hexBackdrop = Color(0xFFDDC096),
    frameBg = Color(0xFF4F2D17),
    frameBorder = Color(0xFFD4A359),
  )
  "board_futuristic_neon" -> BoardThemePalette(
    paper = Color(0xFF0C1228),
    gridLine = Color(0xFF1F6696),
    starTint = Color(0xFF162756),
    starIcon = Color(0xFF00F5D4),
    hexBackdrop = Color(0xFF090E20),
    frameBg = Color(0xFF070A16),
    frameBorder = Color(0xFF00F5D4),
  )
  "board_royal_marble" -> BoardThemePalette(
    paper = Color(0xFFF6F1E7),
    gridLine = Color(0xFFB59556),
    starTint = Color(0xFFEBE0CB),
    starIcon = Color(0xFFD49B1A),
    hexBackdrop = Color(0xFFEDE5D6),
    frameBg = Color(0xFF281D36),
    frameBorder = Color(0xFFFFD54F),
  )
  "board_candy" -> BoardThemePalette(
    paper = Color(0xFFFFF1F7),
    gridLine = Color(0xFFF39EC2),
    starTint = Color(0xFFFFDCEB),
    starIcon = Color(0xFFFF4D94),
    hexBackdrop = Color(0xFFFFE5F0),
    frameBg = Color(0xFFD94A88),
    frameBorder = Color(0xFFFFD6E8),
  )
  "board_emerald" -> BoardThemePalette(
    paper = Color(0xFF154B37),
    gridLine = Color(0xFF81C784),
    starTint = Color(0xFF1F694E),
    starIcon = Color(0xFFFFD54F),
    hexBackdrop = Color(0xFF0E3A2A),
    frameBg = Color(0xFF0B2C20),
    frameBorder = Color(0xFF2EE59D),
  )
  "board_crimson" -> BoardThemePalette(
    paper = Color(0xFF531222),
    gridLine = Color(0xFFE57373),
    starTint = Color(0xFF721C32),
    starIcon = Color(0xFFFFD54F),
    hexBackdrop = Color(0xFF3E0B18),
    frameBg = Color(0xFF310712),
    frameBorder = Color(0xFFFFB74D),
  )
  "board_ocean" -> BoardThemePalette(
    paper = Color(0xFF0F3558),
    gridLine = Color(0xFF4FC3F7),
    starTint = Color(0xFF194B7A),
    starIcon = Color(0xFFFFF59D),
    hexBackdrop = Color(0xFF0A2742),
    frameBg = Color(0xFF071D33),
    frameBorder = Color(0xFF4FC3F7),
  )
  "board_midnight" -> BoardThemePalette(
    paper = Color(0xFF161B38),
    gridLine = Color(0xFF4B5897),
    starTint = Color(0xFF252E5B),
    starIcon = Color(0xFFFFCA28),
    hexBackdrop = Color(0xFF10142A),
    frameBg = Color(0xFF0D1022),
    frameBorder = Color(0xFFFFCA28),
  )
  "board_cyber_magenta" -> BoardThemePalette(
    paper = Color(0xFF170929),
    gridLine = Color(0xFFA81E78),
    starTint = Color(0xFF2E104E),
    starIcon = Color(0xFFFF2E93),
    hexBackdrop = Color(0xFF10061E),
    frameBg = Color(0xFF0B0415),
    frameBorder = Color(0xFFFF2E93),
  )
  "board_plasma_violet" -> BoardThemePalette(
    paper = Color(0xFF0E0826),
    gridLine = Color(0xFF5D2BBF),
    starTint = Color(0xFF1E134A),
    starIcon = Color(0xFFB5FF2B),
    hexBackdrop = Color(0xFF09051A),
    frameBg = Color(0xFF060312),
    frameBorder = Color(0xFFB5FF2B),
  )
  "board_royal_mahogany" -> BoardThemePalette(
    paper = Color(0xFF5B2618),
    gridLine = Color(0xFF9C5431),
    starTint = Color(0xFF773422),
    starIcon = Color(0xFFE6B566),
    hexBackdrop = Color(0xFF451B10),
    frameBg = Color(0xFF331109),
    frameBorder = Color(0xFFE6B566),
  )
  "board_obsidian_marble" -> BoardThemePalette(
    paper = Color(0xFF191C28),
    gridLine = Color(0xFF6B5D38),
    starTint = Color(0xFF262A3A),
    starIcon = Color(0xFFFFD54F),
    hexBackdrop = Color(0xFF11131C),
    frameBg = Color(0xFF0A0C12),
    frameBorder = Color(0xFFFFD54F),
  )
  "board_imperial_jade" -> BoardThemePalette(
    paper = Color(0xFF0D3D30),
    gridLine = Color(0xFF2CA886),
    starTint = Color(0xFF155443),
    starIcon = Color(0xFFFFCA28),
    hexBackdrop = Color(0xFF082920),
    frameBg = Color(0xFF06211A),
    frameBorder = Color(0xFFFFCA28),
  )
  "board_conqueror_palace" -> BoardThemePalette(
    paper = Color(0xFF210E36),
    gridLine = Color(0xFFB0842A),
    starTint = Color(0xFF341854),
    starIcon = Color(0xFFFFE066),
    hexBackdrop = Color(0xFF160826),
    frameBg = Color(0xFF11051D),
    frameBorder = Color(0xFFFFE066),
  )
  "board_sunset_amber" -> BoardThemePalette(
    paper = Color(0xFFFFF3E0),
    gridLine = Color(0xFFD97736),
    starTint = Color(0xFFFFDFB5),
    starIcon = Color(0xFFD84315),
    hexBackdrop = Color(0xFFFFE8C8),
    frameBg = Color(0xFF8A2B11),
    frameBorder = Color(0xFFFFAB40),
  )
  "board_arctic_frost" -> BoardThemePalette(
    paper = Color(0xFFEAF7FF),
    gridLine = Color(0xFF60B6DF),
    starTint = Color(0xFFCBEBFF),
    starIcon = Color(0xFF0284C7),
    hexBackdrop = Color(0xFFD8F0FF),
    frameBg = Color(0xFF0F4C75),
    frameBorder = Color(0xFF7DD3FC),
  )
  "board_cherry_blossom" -> BoardThemePalette(
    paper = Color(0xFFFFF0F6),
    gridLine = Color(0xFFE27AA8),
    starTint = Color(0xFFFFD6E8),
    starIcon = Color(0xFFC2185B),
    hexBackdrop = Color(0xFFFFE3EF),
    frameBg = Color(0xFF8E1B4C),
    frameBorder = Color(0xFFFF9EC9),
  )
  "board_galaxy_nebula" -> BoardThemePalette(
    paper = Color(0xFF1B194D),
    gridLine = Color(0xFF7A63D6),
    starTint = Color(0xFF2D2775),
    starIcon = Color(0xFFE879F9),
    hexBackdrop = Color(0xFF14123B),
    frameBg = Color(0xFF1A1652),
    frameBorder = Color(0xFFA78BFA),
  )
  "board_jade_dragon" -> BoardThemePalette(
    paper = Color(0xFF0E4735),
    gridLine = Color(0xFF5EEAD4),
    starTint = Color(0xFF16614A),
    starIcon = Color(0xFFFFD54F),
    hexBackdrop = Color(0xFF093225),
    frameBg = Color(0xFF07261C),
    frameBorder = Color(0xFF5EEAD4),
  )
  "board_velvet_noir" -> BoardThemePalette(
    paper = Color(0xFF1C1922),
    gridLine = Color(0xFF7A565E),
    starTint = Color(0xFF2C2534),
    starIcon = Color(0xFFF4A29E),
    hexBackdrop = Color(0xFF141118),
    frameBg = Color(0xFF0E0C12),
    frameBorder = Color(0xFFF4A29E),
  )
  "board_cyber_circuit" -> BoardThemePalette(
    paper = Color(0xFF091B3A),
    gridLine = Color(0xFF2563EB),
    starTint = Color(0xFF132E61),
    starIcon = Color(0xFF38BDF8),
    hexBackdrop = Color(0xFF07132A),
    frameBg = Color(0xFF050E20),
    frameBorder = Color(0xFF38BDF8),
  )
  "board_sakura_gold" -> BoardThemePalette(
    paper = Color(0xFFFFF7FA),
    gridLine = Color(0xFFD4A338),
    starTint = Color(0xFFFFE4EE),
    starIcon = Color(0xFFD49B1A),
    hexBackdrop = Color(0xFFFFEEF5),
    frameBg = Color(0xFF581D38),
    frameBorder = Color(0xFFFFD54F),
  )
  "board_celestial_gold" -> BoardThemePalette(
    paper = Color(0xFF161342),
    gridLine = Color(0xFFB5922E),
    starTint = Color(0xFF262068),
    starIcon = Color(0xFFFFE066),
    hexBackdrop = Color(0xFF100D30),
    frameBg = Color(0xFF0B0924),
    frameBorder = Color(0xFFFFE066),
  )
  else -> BoardThemePalette(
    paper = BoardPaper,
    gridLine = BoardGridLine,
    starTint = BoardStarTint,
    starIcon = BoardStarIcon,
    hexBackdrop = Color(0xFFF3EFE6),
    frameBg = BoardFrameColor,
    frameBorder = Color(0xFF5D76D1),
  )
}

internal fun boardThemeArenaColors(themeId: String): Pair<Color, Color> = when (themeId) {
  "board_classic_wood" -> Color(0xFF6B3215) to Color(0xFF3E1C26)
  "board_futuristic_neon" -> Color(0xFF142A7A) to Color(0xFF381478)
  "board_royal_marble" -> Color(0xFF3E2257) to Color(0xFF1F1633)
  "board_candy" -> Color(0xFF7D2266) to Color(0xFF146E6A)
  "board_emerald" -> Color(0xFF0C6847) to Color(0xFF1D4886)
  "board_crimson" -> Color(0xFF6E1128) to Color(0xFF2E0B1A)
  "board_ocean" -> Color(0xFF0E4D7A) to Color(0xFF0B2547)
  "board_cyber_magenta" -> Color(0xFF4A0D5A) to Color(0xFF1B0936)
  "board_plasma_violet" -> Color(0xFF240F5E) to Color(0xFF0B2748)
  "board_royal_mahogany" -> Color(0xFF4F1D11) to Color(0xFF2A0F13)
  "board_obsidian_marble" -> Color(0xFF1A2136) to Color(0xFF0F121E)
  "board_imperial_jade" -> Color(0xFF084C3D) to Color(0xFF0D2E42)
  "board_conqueror_palace" -> Color(0xFF4C1C7A) to Color(0xFF231048)
  "board_sunset_amber" -> Color(0xFF9C351B) to Color(0xFF4E1E4A)
  "board_arctic_frost" -> Color(0xFF155E8C) to Color(0xFF13487A)
  "board_cherry_blossom" -> Color(0xFF8C2455) to Color(0xFF3E2975)
  "board_galaxy_nebula" -> Color(0xFF2D2378) to Color(0xFF184D8C)
  "board_jade_dragon" -> Color(0xFF0A4D38) to Color(0xFF092A2A)
  "board_velvet_noir" -> Color(0xFF2B222C) to Color(0xFF141118)
  "board_cyber_circuit" -> Color(0xFF0B2452) to Color(0xFF081430)
  "board_sakura_gold" -> Color(0xFF6B2246) to Color(0xFF3B1A33)
  "board_celestial_gold" -> Color(0xFF221A63) to Color(0xFF101B4D)
  "board_midnight" -> Color(0xFF1F2E70) to Color(0xFF131D4F)
  else -> ArenaBackground to ArenaBackgroundDeep
}

@Composable
fun LudoBoardCanvas(
  players: List<PlayerConfig>,
  tokens: Map<PlayerColor, List<TokenState>>,
  rules: LudoRules,
  currentTurnColor: PlayerColor,
  legalTokenIds: List<Int>,
  activeMovingTokens: Pair<PlayerColor, List<Int>>?,
  captureBurst: CaptureBurstState?,
  onTokenTap: (Int) -> Unit,
  modifier: Modifier = Modifier,
  boardThemeId: String = "board_classic",
  tokenStyleId: String = "token_classic",
  selectedDiceValue: Int = 0,
) {
  val boardTheme = remember(boardThemeId) { boardThemePalette(boardThemeId) }
  var boardPixelSize by remember { mutableStateOf(IntSize.Zero) }
  var pressedTokenId by remember { mutableStateOf<Int?>(null) }
  val textMeasurer = rememberTextMeasurer()
  val density = LocalDensity.current
  val layout = remember(players.size) { BoardLayout.forPlayerCount(players.size) }

  val infiniteTransition = rememberInfiniteTransition(label = "tokenPulse")
  val pulseProgress by infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 850, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  val burstAnim = remember { Animatable(0f) }
  val shakeAnim = remember { Animatable(0f) }
  LaunchedEffect(captureBurst?.id) {
    if (captureBurst != null) {
      burstAnim.snapTo(0f)
      burstAnim.animateTo(1f, tween(durationMillis = 480, easing = FastOutSlowInEasing))
    }
  }
  LaunchedEffect(captureBurst?.id) {
    if (captureBurst != null) {
      shakeAnim.snapTo(0f)
      shakeAnim.animateTo(1f, tween(durationMillis = 360))
    }
  }

  var previousMovingTokens by remember { mutableStateOf<Pair<PlayerColor, List<Int>>?>(null) }
  var landedHighlightCoords by remember { mutableStateOf<Pair<Float, Float>?>(null) }
  val landRippleAnim = remember { Animatable(1f) }
  LaunchedEffect(activeMovingTokens, tokens) {
    val prev = previousMovingTokens
    if (prev != null && activeMovingTokens == null) {
      val landedToken = tokens[prev.first]?.firstOrNull { it.id in prev.second }
      if (landedToken != null && landedToken.progress >= 0) {
        val norm = BoardGeometry.tokenCenterNormalized(
          color = landedToken.color,
          tokenId = landedToken.id,
          progress = landedToken.progress,
          layout = layout,
          tokensPerPlayer = rules.tokensPerPlayer,
          finishedSlotIndex = 0,
          boardSlot = landedToken.boardSlot,
        )
        landedHighlightCoords = norm
        landRippleAnim.snapTo(0f)
        landRippleAnim.animateTo(1f, tween(durationMillis = 300, easing = FastOutSlowInEasing))
      }
    }
    previousMovingTokens = activeMovingTokens
  }

  val playerByColor = remember(players) { players.associateBy { it.color } }
  val playerBySlot = remember(players) { players.associateBy { it.boardSlot.coerceIn(0, 3) } }
  val slotColors = remember(players, playerBySlot) {
    val usedByPlayers = players.map { it.color }.toSet()
    val fallbackPool = (PlayerColor.CLASSIC_COLORS.filter { it !in usedByPlayers } +
      PlayerColor.ALL_COLORS.filter { it !in usedByPlayers }).distinct().toMutableList()
    (0..3).associateWith { slot ->
      playerBySlot[slot]?.color ?: fallbackPool.removeAt(0)
    }
  }

  val allTokensFlat = remember(tokens) { tokens.values.flatten() }
  val slotGroups = remember(allTokensFlat, layout) {
    allTokensFlat
      .filter { it.progress in 0 until layout.goalProgress }
      .groupBy { BoardGeometry.cellOccupancyKey(it) }
  }
  val blockedTrackSquares = remember(allTokensFlat, rules.blockingEnabled) {
    if (!rules.blockingEnabled) {
      emptySet()
    } else {
      allTokensFlat
        .mapNotNull { t -> t.mainTrackIndex()?.let { idx -> idx to t.color } }
        .groupBy { it.first }
        .filter { (_, entries) ->
          entries.groupBy { it.second }.any { (_, sameColor) -> sameColor.size >= 2 }
        }
        .keys
    }
  }
  val finishedCounters = remember(allTokensFlat) {
    allTokensFlat
      .filter { it.isFinished }
      .groupBy { it.color }
      .mapValues { (_, list) -> list.mapIndexed { idx, t -> t.id to idx }.toMap() }
  }
  val finishedColors = remember(tokens) {
    tokens.filterValues { list -> list.isNotEmpty() && list.all { it.isFinished } }.keys
  }

  val cellNormUnit = if (layout == BoardLayout.HEX_6) BoardGeometry.HEX_CELL_NORM else (1f / 15f)

  val renderedTargets = remember(tokens, currentTurnColor, legalTokenIds, activeMovingTokens, layout, rules.tokensPerPlayer) {
    allTokensFlat.map { token ->
      val key = BoardGeometry.cellOccupancyKey(token)
      val group = if (key != null) slotGroups[key].orEmpty() else emptyList()
      val baseCenter = BoardGeometry.tokenCenterNormalized(
        color = token.color,
        tokenId = token.id,
        progress = token.progress,
        layout = layout,
        tokensPerPlayer = rules.tokensPerPlayer,
        finishedSlotIndex = finishedCounters[token.color]?.get(token.id) ?: 0,
        boardSlot = token.boardSlot,
      )
      val (offsetX, offsetY, scale) = if (group.size > 1) {
        val indexInGroup = group.indexOfFirst { it.color == token.color && it.id == token.id }
        val angle = (2.0 * PI * indexInGroup) / group.size
        val spread = (if (group.size == 2) 0.19f else 0.22f) * cellNormUnit
        Triple(
          (cos(angle) * spread).toFloat(),
          (sin(angle) * spread).toFloat(),
          if (group.size >= 3) 0.72f else 0.80f,
        )
      } else {
        Triple(0f, 0f, 1f)
      }

      val isMoving = activeMovingTokens != null &&
        activeMovingTokens.first == token.color &&
        token.id in activeMovingTokens.second

      RenderedToken(
        token = token,
        targetX = baseCenter.first + offsetX,
        targetY = baseCenter.second + offsetY,
        scaleFactor = if (token.isFinished) 0.86f else scale,
        isLegal = token.color == currentTurnColor && token.id in legalTokenIds,
        isMoving = isMoving,
      )
    }
  }

  val movePreviews = remember(
    renderedTargets,
    selectedDiceValue,
    activeMovingTokens,
    currentTurnColor,
    rules,
    layout,
  ) {
    if (selectedDiceValue !in 1..6 || activeMovingTokens != null) {
      emptyList()
    } else {
      renderedTargets
        .filter { it.isLegal && !it.token.isFinished }
        .map { rt ->
          val destProgress = LudoEngine.targetProgress(
            fromProgress = rt.token.progress,
            diceValue = selectedDiceValue,
            rules = rules,
            layout = layout,
          )
          val destNorm = BoardGeometry.tokenCenterNormalized(
            color = rt.token.color,
            tokenId = rt.token.id,
            progress = destProgress,
            layout = layout,
            tokensPerPlayer = rules.tokensPerPlayer,
            finishedSlotIndex = (finishedCounters[rt.token.color]?.size ?: 0).coerceAtMost(3),
            boardSlot = rt.token.boardSlot,
          )
          Triple(
            Pair(rt.targetX, rt.targetY),
            destNorm,
            rt.token.color,
          )
        }
    }
  }

  val animatedPositions = renderedTargets.associate { rt ->
    val animX by animateFloatAsState(
      targetValue = rt.targetX,
      animationSpec = tween(
        durationMillis = 120,
        easing = FastOutSlowInEasing,
      ),
      label = "tx_${rt.token.color}_${rt.token.id}",
    )
    val animY by animateFloatAsState(
      targetValue = rt.targetY,
      animationSpec = tween(
        durationMillis = 120,
        easing = FastOutSlowInEasing,
      ),
      label = "ty_${rt.token.color}_${rt.token.id}",
    )
    val isPressed = rt.isLegal && pressedTokenId == rt.token.id
    val animScale by animateFloatAsState(
      targetValue = when {
        isPressed -> rt.scaleFactor * 0.90f
        rt.isMoving -> rt.scaleFactor * 1.18f
        else -> rt.scaleFactor
      },
      animationSpec = spring(stiffness = Spring.StiffnessHigh),
      label = "ts_${rt.token.color}_${rt.token.id}",
    )
    (rt.token.color to rt.token.id) to Triple(animX, animY, animScale)
  }

  val latestLegalIds by rememberUpdatedState(legalTokenIds)
  val latestRenderedTargets by rememberUpdatedState(renderedTargets)
  val latestAnimatedPositions by rememberUpdatedState(animatedPositions)
  val latestBoardPixelSize by rememberUpdatedState(boardPixelSize)
  val latestCellNormUnit by rememberUpdatedState(cellNormUnit)
  val latestOnTokenTap by rememberUpdatedState(onTokenTap)

  Box(
    modifier = modifier
      .aspectRatio(1f)
      .graphicsLayer {
        cameraDistance = 18f * density.density
        rotationX = 4.5f
        val sp = shakeAnim.value
        if (sp > 0f && sp < 1f) {
          val amp = (1f - sp) * 8.dp.toPx()
          translationX = (sin(sp * 6.0 * PI) * amp).toFloat()
          translationY = (cos(sp * 5.0 * PI) * amp * 0.45).toFloat()
        }
      }
      .drawBehind {
        // Subtle 3D extruded cabinet base thickness underneath the tilted board
        val lipOffset = 7.dp.toPx()
        val corner = CornerRadius(24.dp.toPx(), 24.dp.toPx())
        drawRoundRect(
          color = Color.Black.copy(alpha = 0.36f),
          topLeft = Offset(2.dp.toPx(), lipOffset + 5.dp.toPx()),
          size = Size(size.width - 4.dp.toPx(), size.height),
          cornerRadius = corner,
        )
        drawRoundRect(
          color = boardTheme.frameBg.copy(
            red = (boardTheme.frameBg.red * 0.55f).coerceIn(0f, 1f),
            green = (boardTheme.frameBg.green * 0.55f).coerceIn(0f, 1f),
            blue = (boardTheme.frameBg.blue * 0.55f).coerceIn(0f, 1f),
          ),
          topLeft = Offset(0f, lipOffset),
          size = size,
          cornerRadius = corner,
        )
      }
      .clip(RoundedCornerShape(22.dp))
      .background(
        Brush.verticalGradient(
          colors = listOf(
            boardTheme.frameBg.copy(
              red = (boardTheme.frameBg.red * 1.18f).coerceAtMost(1f),
              green = (boardTheme.frameBg.green * 1.18f).coerceAtMost(1f),
              blue = (boardTheme.frameBg.blue * 1.18f).coerceAtMost(1f),
            ),
            boardTheme.frameBg,
          ),
        ),
      )
      .border(3.dp, boardTheme.frameBorder, RoundedCornerShape(22.dp))
      .padding(6.dp)
      .clip(RoundedCornerShape(16.dp))
      .background(boardTheme.paper)
      .onSizeChanged { boardPixelSize = it }
      .testTag("ludo_board")
      .pointerInput(currentTurnColor) {
        fun findHitToken(offset: Offset, maxCellDistOverride: Double? = null): RenderedToken? {
          if (latestLegalIds.isEmpty() || latestBoardPixelSize.width == 0) return null
          val w = latestBoardPixelSize.width.toFloat()
          val tapNormX = offset.x / w
          val tapNormY = offset.y / w
          val legalCandidates = latestRenderedTargets.filter { it.isLegal }
          if (legalCandidates.isEmpty()) return null

          val best = legalCandidates.minByOrNull { rt ->
            val pos = latestAnimatedPositions[rt.token.color to rt.token.id]
            val nx = pos?.first ?: rt.targetX
            val ny = pos?.second ?: rt.targetY
            hypot((tapNormX - nx).toDouble(), (tapNormY - ny).toDouble())
          } ?: return null

          val pos = latestAnimatedPositions[best.token.color to best.token.id]
          val nx = pos?.first ?: best.targetX
          val ny = pos?.second ?: best.targetY
          val distInCells = hypot((tapNormX - nx).toDouble(), (tapNormY - ny).toDouble()) / latestCellNormUnit
          val maxRadius = maxCellDistOverride ?: if (legalCandidates.size == 1) 2.45 else 1.95
          return if (distInCells <= maxRadius) best else null
        }

        awaitEachGesture {
          val down = awaitFirstDown(requireUnconsumed = false)
          if (latestLegalIds.isEmpty()) {
            pressedTokenId = null
            return@awaitEachGesture
          }

          val downHit = findHitToken(down.position)
          pressedTokenId = downHit?.token?.id
          if (downHit != null) {
            down.consume()
          }

          var lastPos = down.position
          var pointerUp = false
          var cancelled = false
          while (!pointerUp && !cancelled) {
            val event = awaitPointerEvent()
            val change = event.changes.firstOrNull { it.id == down.id } ?: event.changes.firstOrNull()
            if (change == null) {
              cancelled = true
              break
            }
            lastPos = change.position
            if (!change.pressed) {
              pointerUp = true
              if (pressedTokenId != null) {
                change.consume()
              }
            } else {
              val trackedHit = findHitToken(lastPos, maxCellDistOverride = 2.65)
              pressedTokenId = trackedHit?.token?.id
              if (pressedTokenId != null) {
                change.consume()
              }
            }
          }

          val activePressed = pressedTokenId
          pressedTokenId = null
          if (pointerUp) {
            val upHit = findHitToken(lastPos, maxCellDistOverride = 2.55)
            val resolvedId = upHit?.token?.id ?: activePressed?.takeIf { id ->
              latestLegalIds.contains(id) && findHitToken(lastPos, maxCellDistOverride = 2.85)?.token?.id == id
            }
            if (resolvedId != null) {
              latestOnTokenTap(resolvedId)
            }
          }
        }
      },
  ) {
    // Layer 1: Static board geometry & typography cached in its own RenderNode (never re-drawn on 60fps pulse frames)
    Canvas(
      modifier = Modifier
        .fillMaxSize()
        .graphicsLayer(),
    ) {
      val boardSize = size.width
      val cell = boardSize * cellNormUnit

      drawRect(color = boardTheme.paper, size = size)
      drawBoardThemeTexture(boardThemeId = boardThemeId, boardSize = boardSize)

      if (layout == BoardLayout.CLASSIC_4) {
        drawClassicFourPlayerBoard(
          cell = cell,
          rules = rules,
          boardTheme = boardTheme,
          playerBySlot = playerBySlot,
          slotColors = slotColors,
          finishedColors = finishedColors,
          textMeasurer = textMeasurer,
          densityScale = density.density,
        )
      } else {
        drawHexSixPlayerBoard(
          boardSize = boardSize,
          cell = cell,
          rules = rules,
          boardTheme = boardTheme,
          playerByColor = playerByColor,
          finishedColors = finishedColors,
          textMeasurer = textMeasurer,
          densityScale = density.density,
        )
      }
    }

    // Layer 2: Lightweight animated overlay (active-turn highlight, blocked rings, capture burst, and tokens)
    Canvas(modifier = Modifier.fillMaxSize()) {
      val boardSize = size.width
      val cell = boardSize * cellNormUnit

      if (layout == BoardLayout.CLASSIC_4) {
        for (slot in 0..3) {
          val assigned = playerBySlot[slot] ?: continue
          if (assigned.color == currentTurnColor) {
            val (ox, oy) = BoardGeometry.yardOriginForSlot(slot)
            val yardTopLeft = Offset(ox * cell, oy * cell)
            val yardSize = Size(6f * cell, 6f * cell)
            drawRect(
              color = Color.White.copy(alpha = 0.14f + pulseProgress * 0.14f),
              topLeft = yardTopLeft,
              size = yardSize,
            )
            // Outer warm halo stroke for active turn readability
            drawRoundRect(
              color = GoldAccent.copy(alpha = 0.25f + pulseProgress * 0.22f),
              topLeft = Offset(yardTopLeft.x - 2f, yardTopLeft.y - 2f),
              size = Size(yardSize.width + 4f, yardSize.height + 4f),
              cornerRadius = CornerRadius(cell * 0.24f, cell * 0.24f),
              style = Stroke(width = 6f),
            )
            drawRect(
              color = GoldAccent.copy(alpha = 0.65f + pulseProgress * 0.30f),
              topLeft = yardTopLeft,
              size = yardSize,
              style = Stroke(width = 3f),
            )
            // Subtle glowing corner beacons
            val beaconR = cell * (0.14f + pulseProgress * 0.04f)
            val corners = listOf(
              yardTopLeft,
              Offset(yardTopLeft.x + yardSize.width, yardTopLeft.y),
              Offset(yardTopLeft.x, yardTopLeft.y + yardSize.height),
              Offset(yardTopLeft.x + yardSize.width, yardTopLeft.y + yardSize.height),
            )
            corners.forEach { c ->
              drawCircle(
                color = GoldAccent.copy(alpha = 0.85f),
                radius = beaconR,
                center = c,
              )
              drawCircle(
                color = Color.White.copy(alpha = 0.7f + pulseProgress * 0.25f),
                radius = beaconR * 0.45f,
                center = c,
              )
            }
          }
        }
        blockedTrackSquares.forEach { idx ->
          val (col, row) = BoardGeometry.MAIN_TRACK_CELLS[idx]
          drawRoundRect(
            color = GoldAccent,
            topLeft = Offset(col * cell + 2f, row * cell + 2f),
            size = Size(cell - 4f, cell - 4f),
            cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
            style = Stroke(width = cell * 0.08f),
          )
        }
      } else {
        playerByColor[currentTurnColor]?.let {
          val (nx, ny) = BoardGeometry.hexYardCenterNormalized(currentTurnColor)
          val center = Offset(nx * boardSize, ny * boardSize)
          drawCircle(
            color = Color.White.copy(alpha = 0.18f + pulseProgress * 0.18f),
            radius = cell * (1.84f + pulseProgress * 0.08f),
            center = center,
            style = Stroke(width = cell * 0.06f),
          )
          drawCircle(
            color = GoldAccent.copy(alpha = 0.36f + pulseProgress * 0.32f),
            radius = cell * 1.72f,
            center = center,
            style = Stroke(width = cell * 0.14f),
          )
        }
        blockedTrackSquares.forEach { idx ->
          val frame = BoardGeometry.hexTrackCellFrame(idx)
          val center = Offset(frame.centerX * boardSize, frame.centerY * boardSize)
          val deg = (frame.angleRad * 180.0 / PI).toFloat()
          rotate(degrees = deg, pivot = center) {
            drawRoundRect(
              color = GoldAccent,
              topLeft = Offset(center.x - cell * 0.45f, center.y - cell * 0.45f),
              size = Size(cell * 0.90f, cell * 0.90f),
              cornerRadius = CornerRadius(cell * 0.18f, cell * 0.18f),
              style = Stroke(width = cell * 0.08f),
            )
          }
        }
      }

      // Capture burst (coordinates are normalized 0..1)
      if (captureBurst != null) {
        val progress = burstAnim.value
        val radius = cell * (0.4f + progress * 1.15f)
        val alpha = (1f - progress).coerceIn(0f, 1f)
        val burstCenter = Offset(captureBurst.x * boardSize, captureBurst.y * boardSize)
        drawCircle(
          color = GoldAccent.copy(alpha = alpha * 0.45f),
          radius = radius * 1.3f,
          center = burstCenter,
          style = Stroke(width = cell * 0.06f),
        )
        drawCircle(
          color = captureBurst.victimColor.palette().primary.copy(alpha = alpha * 0.75f),
          radius = radius,
          center = burstCenter,
          style = Stroke(width = cell * 0.14f),
        )
        drawCircle(
          color = GoldAccent.copy(alpha = alpha * 0.85f),
          radius = radius * 0.65f,
          center = burstCenter,
          style = Stroke(width = cell * 0.08f),
        )
      }

      // Finite landing shockwave ripple after token step arrives
      val landCoords = landedHighlightCoords
      val rippleProgress = landRippleAnim.value
      if (landCoords != null && rippleProgress > 0f && rippleProgress < 1f) {
        val rippleAlpha = (1f - rippleProgress).coerceIn(0f, 1f) * 0.75f
        val rippleCenter = Offset(landCoords.first * boardSize, landCoords.second * boardSize)
        drawCircle(
          color = GoldAccent.copy(alpha = rippleAlpha),
          radius = cell * (0.28f + rippleProgress * 0.55f),
          center = rippleCenter,
          style = Stroke(width = cell * 0.09f),
        )
      }

      // Move-preview dashed guide line + destination ghost rings for legal tokens
      if (movePreviews.isNotEmpty()) {
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.12f), 0f)
        val ghostAlpha = 0.55f + pulseProgress * 0.35f
        movePreviews.forEach { (fromNorm, destNorm, color) ->
          val fromPx = Offset(fromNorm.first * boardSize, fromNorm.second * boardSize)
          val destPx = Offset(destNorm.first * boardSize, destNorm.second * boardSize)
          val previewColor = color.palette().highlight
          drawLine(
            color = previewColor.copy(alpha = ghostAlpha * 0.65f),
            start = fromPx,
            end = destPx,
            strokeWidth = (cell * 0.07f).coerceAtLeast(2f),
            cap = StrokeCap.Round,
            pathEffect = dashEffect,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = ghostAlpha * 0.25f),
            radius = cell * 0.38f,
            center = destPx,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = ghostAlpha),
            radius = cell * 0.38f,
            center = destPx,
            style = Stroke(
              width = (cell * 0.075f).coerceAtLeast(2f),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.15f, cell * 0.1f), 0f),
            ),
          )
          drawCircle(
            color = previewColor.copy(alpha = ghostAlpha),
            radius = cell * 0.13f,
            center = destPx,
          )
        }
      }

      // Pawns (coordinates are normalized 0..1)
      val sortedToDraw = renderedTargets.sortedWith(
        compareBy<RenderedToken> { it.isLegal }
          .thenBy { it.isMoving }
          .thenBy { it.token.isFinished },
      )
      for (rt in sortedToDraw) {
        val pos = animatedPositions[rt.token.color to rt.token.id]
        val nx = pos?.first ?: rt.targetX
        val ny = pos?.second ?: rt.targetY
        val sc = pos?.third ?: rt.scaleFactor
        val centerPx = Offset(nx * boardSize, ny * boardSize)
        val pieceR = cell * 0.42f * sc
        val playerTokenStyle = playerByColor[rt.token.color]
          ?.tokenStyleId
          ?.takeIf { it.isNotBlank() }
          ?: tokenStyleId
        drawTokenPiece(
          center = centerPx,
          radius = pieceR,
          color = rt.token.color,
          tokenStyleId = playerTokenStyle,
          isLegal = rt.isLegal,
          isPressed = rt.isLegal && pressedTokenId == rt.token.id,
          isMoving = rt.isMoving,
          pulse = pulseProgress,
          promotedPiece = if (rt.token.isFinished && playerTokenStyle == "token_chess_pawn") rt.token.promotedPiece else null,
        )
      }
    }
  }
}

private fun DrawScope.drawClassicFourPlayerBoard(
  cell: Float,
  rules: LudoRules,
  boardTheme: BoardThemePalette,
  playerBySlot: Map<Int, PlayerConfig>,
  slotColors: Map<Int, PlayerColor>,
  finishedColors: Set<PlayerColor>,
  textMeasurer: TextMeasurer,
  densityScale: Float,
) {
  val slot0Color = slotColors[0] ?: PlayerColor.RED
  val slot1Color = slotColors[1] ?: PlayerColor.GREEN
  val slot2Color = slotColors[2] ?: PlayerColor.YELLOW
  val slot3Color = slotColors[3] ?: PlayerColor.BLUE

  // 1. 52 outer track cells
  BoardGeometry.MAIN_TRACK_CELLS.forEachIndexed { idx, (col, row) ->
    val isStart = idx in BoardGeometry.START_TRACK_INDICES.values
    val isMidStar = idx in BoardGeometry.STAR_TRACK_INDICES
    val cellBg = when {
      idx == 0 -> slot0Color.palette().primary
      idx == 13 -> slot1Color.palette().primary
      idx == 26 -> slot2Color.palette().primary
      idx == 39 -> slot3Color.palette().primary
      isMidStar && rules.safeStarSquares -> boardTheme.starTint
      else -> boardTheme.paper
    }
    drawBoardCell(col, row, cell, cellBg, boardTheme.gridLine)

    if (isMidStar && rules.safeStarSquares) {
      drawStarSymbol(
        center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
        outerRadius = cell * 0.34f,
        color = boardTheme.starIcon,
      )
    } else if (isStart) {
      if (rules.safeStarSquares) {
        drawStarSymbol(
          center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
          outerRadius = cell * 0.33f,
          color = Color.White.copy(alpha = 0.92f),
        )
      } else {
        drawCircle(
          color = Color.White.copy(alpha = 0.7f),
          radius = cell * 0.18f,
          center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
        )
      }
    }
  }

  // 2. 4 colored home stretch arms mapped by boardSlot
  for (slot in 0..3) {
    val pal = (slotColors[slot] ?: PlayerColor.CLASSIC_COLORS[slot]).palette()
    for (step in 0..4) {
      val (col, row) = BoardGeometry.homeStretchCellForSlot(slot, step)
      drawBoardCell(col, row, cell, pal.primary.copy(alpha = 0.88f), boardTheme.gridLine)
    }
  }

  // 3. 4 corner 6x6 yards mapped by boardSlot
  for (slot in 0..3) {
    val assigned = playerBySlot[slot]
    val slotColor = slotColors[slot] ?: PlayerColor.CLASSIC_COLORS[slot]
    val isPlayerDone = assigned != null && assigned.color in finishedColors
    drawHomeYard(
      boardSlot = slot,
      color = slotColor,
      player = assigned,
      tokensPerPlayer = rules.tokensPerPlayer,
      teamMode = rules.teamMode && playerBySlot.size == 4,
      isPlayerDone = isPlayerDone,
      cell = cell,
      trayColor = boardTheme.paper,
      textMeasurer = textMeasurer,
      densityScale = densityScale,
    )
  }

  // 4. Center goal triangles matching each arm's active player color
  drawCenterGoal(
    cell = cell,
    gridLineColor = boardTheme.gridLine,
    slotColors = slotColors,
  )
}

private fun DrawScope.drawHexSixPlayerBoard(
  boardSize: Float,
  cell: Float,
  rules: LudoRules,
  boardTheme: BoardThemePalette,
  playerByColor: Map<PlayerColor, PlayerConfig>,
  finishedColors: Set<PlayerColor>,
  textMeasurer: TextMeasurer,
  densityScale: Float,
) {
  // Subtle circular backdrop framing the hexagonal board
  drawCircle(
    color = boardTheme.hexBackdrop,
    radius = boardSize * 0.486f,
    center = Offset(boardSize * 0.5f, boardSize * 0.5f),
  )
  drawCircle(
    color = boardTheme.gridLine,
    radius = boardSize * 0.486f,
    center = Offset(boardSize * 0.5f, boardSize * 0.5f),
    style = Stroke(width = 1.6f),
  )

  // 1. 78 main outer track cells
  val startIndices = BoardGeometry.HEX_START_TRACK_INDICES
  val starIndices = BoardGeometry.HEX_STAR_TRACK_INDICES
  val startColorByIdx = startIndices.entries.associate { (c, i) -> i to c }

  for (idx in 0 until 78) {
    val frame = BoardGeometry.hexTrackCellFrame(idx)
    val startColor = startColorByIdx[idx]
    val isMidStar = idx in starIndices
    val cellBg = when {
      startColor != null -> startColor.palette().primary
      isMidStar && rules.safeStarSquares -> boardTheme.starTint
      else -> boardTheme.paper
    }
    drawHexCell(frame = frame, boardSize = boardSize, fill = cellBg, gridLineColor = boardTheme.gridLine)

    val center = Offset(frame.centerX * boardSize, frame.centerY * boardSize)
    if (isMidStar && rules.safeStarSquares) {
      drawStarSymbol(center = center, outerRadius = cell * 0.34f, color = boardTheme.starIcon)
    } else if (startColor != null) {
      if (rules.safeStarSquares) {
        drawStarSymbol(center = center, outerRadius = cell * 0.33f, color = Color.White.copy(alpha = 0.92f))
      } else {
        drawCircle(color = Color.White.copy(alpha = 0.7f), radius = cell * 0.18f, center = center)
      }
    }
  }

  // 2. 6 colored home stretch lanes (5 squares each)
  PlayerColor.ALL_COLORS.forEach { color ->
    val pal = color.palette()
    for (step in 0..4) {
      val frame = BoardGeometry.hexHomeStretchCellFrame(color, step)
      drawHexCell(frame = frame, boardSize = boardSize, fill = pal.primary.copy(alpha = 0.88f), gridLineColor = boardTheme.gridLine)
    }
  }

  // 3. Central 6-triangle hexagonal goal hub
  drawHexCenterGoal(boardSize = boardSize, cell = cell, gridLineColor = boardTheme.gridLine)

  // 4. 6 circular home yards positioned between arms adjacent to their start square
  PlayerColor.ALL_COLORS.forEach { color ->
    val assigned = playerByColor[color]
    val isPlayerDone = assigned != null && color in finishedColors
    drawHexHomeYard(
      color = color,
      player = assigned,
      tokensPerPlayer = rules.tokensPerPlayer,
      teamMode = rules.teamMode && playerByColor.size == 6,
      isPlayerDone = isPlayerDone,
      boardSize = boardSize,
      cell = cell,
      trayColor = boardTheme.paper,
      textMeasurer = textMeasurer,
      densityScale = densityScale,
    )
  }
}

private fun DrawScope.drawHexCell(
  frame: HexCellFrame,
  boardSize: Float,
  fill: Color,
  gridLineColor: Color,
) {
  val cx = frame.centerX * boardSize
  val cy = frame.centerY * boardSize
  val cellPx = frame.cellSize * boardSize
  val half = cellPx * 0.5f
  val deg = (frame.angleRad * 180.0 / PI).toFloat()
  rotate(degrees = deg, pivot = Offset(cx, cy)) {
    drawRect(
      color = fill,
      topLeft = Offset(cx - half, cy - half),
      size = Size(cellPx, cellPx),
    )
    drawRect(
      color = gridLineColor,
      topLeft = Offset(cx - half, cy - half),
      size = Size(cellPx, cellPx),
      style = Stroke(width = 1.15f),
    )
  }
}

private fun DrawScope.drawHexCenterGoal(
  boardSize: Float,
  cell: Float,
  gridLineColor: Color,
) {
  val cx = boardSize * 0.5f
  val cy = boardSize * 0.5f
  val radius = 3.0f * cell

  val vertices = List(6) { k ->
    val angle = BoardGeometry.hexArmAngleRad(k) - (PI / 6.0).toFloat()
    Offset(
      cx + radius * cos(angle.toDouble()).toFloat(),
      cy + radius * sin(angle.toDouble()).toFloat(),
    )
  }

  PlayerColor.ALL_COLORS.forEachIndexed { k, color ->
    val p1 = vertices[k]
    val p2 = vertices[(k + 1) % 6]
    drawTriangle(p1, p2, Offset(cx, cy), color.palette().primary)
  }

  val borderPath = Path().apply {
    vertices.forEachIndexed { i, v ->
      if (i == 0) moveTo(v.x, v.y) else lineTo(v.x, v.y)
    }
    close()
  }
  drawPath(path = borderPath, color = gridLineColor, style = Stroke(width = 2f))

  vertices.forEach { v ->
    drawLine(Color.White.copy(alpha = 0.75f), Offset(cx, cy), v, strokeWidth = 1.8f)
  }

  drawCircle(color = Color.White, radius = cell * 0.46f, center = Offset(cx, cy))
  drawCircle(color = GoldAccent, radius = cell * 0.37f, center = Offset(cx, cy))
  drawStarSymbol(center = Offset(cx, cy), outerRadius = cell * 0.24f, color = Color.White)
}

private fun DrawScope.drawHexHomeYard(
  color: PlayerColor,
  player: PlayerConfig?,
  tokensPerPlayer: Int,
  teamMode: Boolean,
  isPlayerDone: Boolean,
  boardSize: Float,
  cell: Float,
  trayColor: Color,
  textMeasurer: TextMeasurer,
  densityScale: Float,
) {
  val (nx, ny) = BoardGeometry.hexYardCenterNormalized(color)
  val center = Offset(nx * boardSize, ny * boardSize)
  val pal = color.palette()
  val isAssigned = player != null
  val yardRadius = cell * 1.56f

  drawCircle(
    color = if (isAssigned) pal.primary else pal.primary.copy(alpha = 0.42f),
    radius = yardRadius,
    center = center,
  )
  drawCircle(
    color = pal.deep,
    radius = yardRadius,
    center = center,
    style = Stroke(width = 2f),
  )

  // Inner tray
  val trayRadius = cell * 1.22f
  drawCircle(
    color = if (isAssigned) trayColor else trayColor.copy(alpha = 0.72f),
    radius = trayRadius,
    center = center,
  )
  drawCircle(
    color = pal.deep.copy(alpha = 0.35f),
    radius = trayRadius,
    center = center,
    style = Stroke(width = 1.6f),
  )

  // Token pads (1, 2, 3, or 4)
  for (id in 0 until tokensPerPlayer.coerceIn(1, 4)) {
    val (px, py) = BoardGeometry.hexYardTokenCenterNormalized(color, id, tokensPerPlayer)
    val padCenter = Offset(px * boardSize, py * boardSize)
    drawCircle(
      color = if (isAssigned) pal.soft else pal.soft.copy(alpha = 0.45f),
      radius = cell * 0.38f,
      center = padCenter,
    )
    drawCircle(
      color = pal.primary.copy(alpha = if (isAssigned) 0.55f else 0.25f),
      radius = cell * 0.38f,
      center = padCenter,
      style = Stroke(width = 1.6f),
    )
  }

  if (player != null) {
    val prefix = if (teamMode) "T${player.teamId + 1} " else ""
    val suffix = if (isPlayerDone) " ★" else ""
    val label = "$prefix${player.name}$suffix"
    val fontSizeSp = with(androidx.compose.ui.unit.Density(densityScale)) {
      (cell * 0.42f).toSp()
    }
    val maxTextWidth = (3.6f * cell).roundToInt().coerceAtLeast(1)
    val measured = textMeasurer.measure(
      text = label,
      style = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp,
        color = Color.White,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      constraints = Constraints(maxWidth = maxTextWidth),
    )

    val bisector = BoardGeometry.hexArmAngleRad(color.ordinal) + (PI / 6.0).toFloat()
    val pillW = (measured.size.width + cell * 0.55f).coerceAtMost(4.0f * cell)
    val pillH = cell * 0.62f
    val pillRadiusDist = 8.28f * cell
    val rawCenterX = boardSize * 0.5f + pillRadiusDist * cos(bisector.toDouble()).toFloat()
    val rawCenterY = boardSize * 0.5f + pillRadiusDist * sin(bisector.toDouble()).toFloat()
    val clampedCenterX = rawCenterX.coerceIn(pillW * 0.5f + 4f, boardSize - pillW * 0.5f - 4f)
    val clampedCenterY = rawCenterY.coerceIn(pillH * 0.5f + 4f, boardSize - pillH * 0.5f - 4f)
    val pillLeft = clampedCenterX - pillW * 0.5f
    val pillTop = clampedCenterY - pillH * 0.5f

    drawRoundRect(
      color = pal.deep.copy(alpha = 0.90f),
      topLeft = Offset(pillLeft, pillTop),
      size = Size(pillW, pillH),
      cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
    )

    drawText(
      textLayoutResult = measured,
      topLeft = Offset(
        x = clampedCenterX - measured.size.width * 0.5f,
        y = clampedCenterY - measured.size.height * 0.5f,
      ),
    )
  }
}

private fun DrawScope.drawBoardCell(
  col: Int,
  row: Int,
  cell: Float,
  fill: Color,
  gridLineColor: Color,
) {
  val topLeft = Offset(col * cell, row * cell)
  val cellSize = Size(cell, cell)
  val shadedBottom = Color(
    red = (fill.red * 0.90f).coerceIn(0f, 1f),
    green = (fill.green * 0.90f).coerceIn(0f, 1f),
    blue = (fill.blue * 0.90f).coerceIn(0f, 1f),
    alpha = fill.alpha,
  )
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(fill, shadedBottom),
      startY = topLeft.y,
      endY = topLeft.y + cell,
    ),
    topLeft = topLeft,
    size = cellSize,
  )
  // Top-left bevel highlight & bottom shadow edge for gentle 3D tile relief
  drawLine(
    color = Color.White.copy(alpha = 0.42f),
    start = Offset(topLeft.x + 1f, topLeft.y + 1.2f),
    end = Offset(topLeft.x + cell - 1f, topLeft.y + 1.2f),
    strokeWidth = 1.2f,
  )
  drawLine(
    color = Color.Black.copy(alpha = 0.08f),
    start = Offset(topLeft.x + 1f, topLeft.y + cell - 1f),
    end = Offset(topLeft.x + cell - 1f, topLeft.y + cell - 1f),
    strokeWidth = 1.1f,
  )
  drawRect(
    color = gridLineColor,
    topLeft = topLeft,
    size = cellSize,
    style = Stroke(width = 1.2f),
  )
}

private fun DrawScope.drawHomeYard(
  boardSlot: Int,
  color: PlayerColor,
  player: PlayerConfig?,
  tokensPerPlayer: Int,
  teamMode: Boolean,
  isPlayerDone: Boolean,
  cell: Float,
  trayColor: Color,
  textMeasurer: TextMeasurer,
  densityScale: Float,
) {
  val (ox, oy) = BoardGeometry.yardOriginForSlot(boardSlot)
  val pal = color.palette()
  val yardTopLeft = Offset(ox * cell, oy * cell)
  val yardSize = Size(6f * cell, 6f * cell)
  val isAssigned = player != null

  val baseColor = if (isAssigned) pal.primary else pal.primary.copy(alpha = 0.42f)
  val deepColor = if (isAssigned) pal.deep else pal.deep.copy(alpha = 0.42f)
  drawRect(
    brush = Brush.verticalGradient(
      colors = listOf(baseColor, deepColor),
      startY = yardTopLeft.y,
      endY = yardTopLeft.y + 6f * cell,
    ),
    topLeft = yardTopLeft,
    size = yardSize,
  )
  drawLine(
    color = Color.White.copy(alpha = 0.32f),
    start = Offset(yardTopLeft.x + 2f, yardTopLeft.y + 2f),
    end = Offset(yardTopLeft.x + 6f * cell - 2f, yardTopLeft.y + 2f),
    strokeWidth = 2f,
  )
  drawRect(
    color = pal.deep,
    topLeft = yardTopLeft,
    size = yardSize,
    style = Stroke(width = 2f),
  )

  val trayMargin = cell * 0.85f
  val traySize = 6f * cell - trayMargin * 2f
  val trayTopLeft = Offset(yardTopLeft.x + trayMargin, yardTopLeft.y + trayMargin)
  val trayCorner = CornerRadius(cell * 0.65f, cell * 0.65f)
  // Recessed inner yard bezel drop-lip
  drawRoundRect(
    color = pal.deep.copy(alpha = 0.45f),
    topLeft = Offset(trayTopLeft.x, trayTopLeft.y - cell * 0.06f),
    size = Size(traySize, traySize + cell * 0.08f),
    cornerRadius = trayCorner,
  )
  drawRoundRect(
    brush = Brush.verticalGradient(
      colors = listOf(
        if (isAssigned) trayColor else trayColor.copy(alpha = 0.72f),
        Color(
          red = (trayColor.red * 0.93f).coerceIn(0f, 1f),
          green = (trayColor.green * 0.93f).coerceIn(0f, 1f),
          blue = (trayColor.blue * 0.93f).coerceIn(0f, 1f),
          alpha = if (isAssigned) 1f else 0.72f,
        ),
      ),
      startY = trayTopLeft.y,
      endY = trayTopLeft.y + traySize,
    ),
    topLeft = trayTopLeft,
    size = Size(traySize, traySize),
    cornerRadius = trayCorner,
  )
  drawRoundRect(
    color = pal.deep.copy(alpha = 0.35f),
    topLeft = trayTopLeft,
    size = Size(traySize, traySize),
    cornerRadius = trayCorner,
    style = Stroke(width = 2f),
  )

  val clampedTokens = tokensPerPlayer.coerceIn(1, 4)
  val padRadius = if (clampedTokens == 1) cell * 0.66f else cell * 0.56f
  for (id in 0 until clampedTokens) {
    val (cx, cy) = BoardGeometry.yardTokenCenterForSlot(boardSlot, id, clampedTokens)
    val padCenter = Offset(cx * cell, cy * cell)
    // Concave 3D resting socket
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          if (isAssigned) pal.soft else pal.soft.copy(alpha = 0.45f),
          if (isAssigned) pal.primary.copy(alpha = 0.24f) else pal.primary.copy(alpha = 0.12f),
        ),
        center = Offset(padCenter.x + padRadius * 0.14f, padCenter.y + padRadius * 0.16f),
        radius = padRadius * 1.1f,
      ),
      radius = padRadius,
      center = padCenter,
    )
    drawCircle(
      color = pal.deep.copy(alpha = if (isAssigned) 0.48f else 0.22f),
      radius = padRadius,
      center = padCenter,
      style = Stroke(width = 2f),
    )
  }

  if (player != null) {
    val prefix = if (teamMode) "T${player.teamId + 1} " else ""
    val suffix = if (isPlayerDone) " ★" else ""
    val label = "$prefix${player.name}$suffix"
    val fontSizeSp = with(androidx.compose.ui.unit.Density(densityScale)) {
      (cell * 0.42f).toSp()
    }
    val maxTextWidth = (5.2f * cell).roundToInt().coerceAtLeast(1)
    val measured = textMeasurer.measure(
      text = label,
      style = TextStyle(
        fontFamily = FredokaFontFamily,
        fontWeight = FontWeight.Bold,
        fontSize = fontSizeSp,
        color = Color.White,
      ),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      constraints = Constraints(maxWidth = maxTextWidth),
    )
    val isTopYard = oy == 0
    val stripCenterY = if (isTopYard) oy * cell + cell * 0.43f else (oy + 6f) * cell - cell * 0.43f
    val pillW = (measured.size.width + cell * 0.65f).coerceAtMost(5.5f * cell)
    val pillH = cell * 0.64f
    val pillLeft = (ox + 3f) * cell - pillW / 2f
    val pillTop = stripCenterY - pillH / 2f

    drawRoundRect(
      color = pal.deep.copy(alpha = 0.88f),
      topLeft = Offset(pillLeft, pillTop),
      size = Size(pillW, pillH),
      cornerRadius = CornerRadius(pillH * 0.5f, pillH * 0.5f),
    )

    drawText(
      textLayoutResult = measured,
      topLeft = Offset(
        x = (ox + 3f) * cell - measured.size.width / 2f,
        y = stripCenterY - measured.size.height / 2f,
      ),
    )
  }
}

private fun DrawScope.drawCenterGoal(
  cell: Float,
  gridLineColor: Color,
  slotColors: Map<Int, PlayerColor>,
) {
  val left = 6f * cell
  val top = 6f * cell
  val right = 9f * cell
  val bottom = 9f * cell
  val cx = 7.5f * cell
  val cy = 7.5f * cell

  drawFacetedTriangle(Offset(left, top), Offset(left, bottom), Offset(cx, cy), (slotColors[0] ?: PlayerColor.RED).palette())
  drawFacetedTriangle(Offset(left, top), Offset(right, top), Offset(cx, cy), (slotColors[1] ?: PlayerColor.GREEN).palette())
  drawFacetedTriangle(Offset(right, top), Offset(right, bottom), Offset(cx, cy), (slotColors[2] ?: PlayerColor.YELLOW).palette())
  drawFacetedTriangle(Offset(left, bottom), Offset(right, bottom), Offset(cx, cy), (slotColors[3] ?: PlayerColor.BLUE).palette())

  drawRect(
    color = gridLineColor,
    topLeft = Offset(left, top),
    size = Size(3f * cell, 3f * cell),
    style = Stroke(width = 2.2f),
  )
  drawLine(Color.White.copy(alpha = 0.78f), Offset(left, top), Offset(right, bottom), strokeWidth = 2.2f)
  drawLine(Color.White.copy(alpha = 0.78f), Offset(right, top), Offset(left, bottom), strokeWidth = 2.2f)

  // Raised 3D golden center medallion
  val centerPt = Offset(cx, cy)
  drawCircle(
    color = Color.Black.copy(alpha = 0.30f),
    radius = cell * 0.47f,
    center = Offset(cx, cy + cell * 0.08f),
  )
  drawCircle(color = Color.White, radius = cell * 0.46f, center = centerPt)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      center = Offset(cx - cell * 0.12f, cy - cell * 0.14f),
      radius = cell * 0.52f,
    ),
    radius = cell * 0.38f,
    center = centerPt,
  )
  drawStarSymbol(center = centerPt, outerRadius = cell * 0.24f, color = Color.White)
}

private fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
  val path = Path().apply {
    moveTo(p1.x, p1.y)
    lineTo(p2.x, p2.y)
    lineTo(p3.x, p3.y)
    close()
  }
  drawPath(path = path, color = color)
}

private fun DrawScope.drawFacetedTriangle(p1: Offset, p2: Offset, p3: Offset, pal: PlayerPalette) {
  val path = Path().apply {
    moveTo(p1.x, p1.y)
    lineTo(p2.x, p2.y)
    lineTo(p3.x, p3.y)
    close()
  }
  val midEdge = Offset((p1.x + p2.x) * 0.5f, (p1.y + p2.y) * 0.5f)
  drawPath(
    path = path,
    brush = Brush.linearGradient(
      colors = listOf(pal.primary, pal.deep),
      start = p3,
      end = midEdge,
    ),
  )
}

private fun DrawScope.drawStarSymbol(center: Offset, outerRadius: Float, color: Color) {
  val innerRadius = outerRadius * 0.44f
  val path = Path()
  for (i in 0 until 10) {
    val r = if (i % 2 == 0) outerRadius else innerRadius
    val angle = -PI / 2.0 + i * (PI / 5.0)
    val x = center.x + (cos(angle) * r).toFloat()
    val y = center.y + (sin(angle) * r).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
  }
  path.close()
  drawPath(path = path, color = color)
}

internal fun DrawScope.drawTokenPiece(
  center: Offset,
  radius: Float,
  color: PlayerColor,
  tokenStyleId: String,
  isLegal: Boolean = false,
  isPressed: Boolean = false,
  isMoving: Boolean = false,
  pulse: Float = 0f,
  promotedPiece: ChessPromotion? = null,
) {
  val pal = color.palette()

  if (isPressed) {
    drawCircle(
      color = Color.White.copy(alpha = 0.58f),
      radius = radius * 1.55f,
      center = center,
    )
    drawCircle(
      color = GoldAccent,
      radius = radius * 1.32f,
      center = center,
      style = Stroke(width = radius * 0.20f),
    )
  } else if (isLegal) {
    drawCircle(
      color = GoldAccent.copy(alpha = 0.38f + pulse * 0.38f),
      radius = radius * (1.26f + pulse * 0.25f),
      center = center,
    )
    drawCircle(
      color = Color.White.copy(alpha = 0.85f),
      radius = radius * 1.15f,
      center = center,
      style = Stroke(width = radius * 0.14f),
    )
  }

  val activePromotion = if (promotedPiece != null && tokenStyleId == "token_chess_pawn") {
    promotedPiece
  } else {
    null
  }

  if (activePromotion != null) {
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          GoldAccent.copy(alpha = 0.45f + pulse * 0.18f),
          Color.Transparent,
        ),
        center = center,
        radius = radius * 1.45f,
      ),
      radius = radius * 1.45f,
      center = center,
    )
    when (activePromotion) {
      ChessPromotion.QUEEN -> drawChessQueenPiece(center, radius, pal, isMoving)
      ChessPromotion.KNIGHT -> drawChessKnightPiece(center, radius, pal, isMoving)
      ChessPromotion.BISHOP -> drawChessBishopPiece(center, radius, pal, isMoving)
    }
    return
  }

  when (tokenStyleId) {
    "token_chess_pawn" -> drawChessPawnPiece(center, radius, pal, isMoving)
    "token_chess_knight" -> drawChessKnightPiece(center, radius, pal, isMoving)
    "token_chess_king" -> drawChessKingPiece(center, radius, pal, isMoving)
    "token_royal_gem" -> drawRoyalGemPiece(center, radius * 0.94f, pal, isMoving)
    "token_star_emblem" -> drawStarEmblemPiece(center, radius * 0.92f, pal, isMoving)
    "token_cyber_neon" -> drawCyberNeonPiece(center, radius * 0.92f, pal, isMoving)
    "token_royal_crown" -> drawRoyalCrownPiece(center, radius * 0.94f, pal, isMoving)
    "token_obsidian_gold" -> drawObsidianGoldPiece(center, radius * 0.92f, pal, isMoving)
    "token_celestial_lotus" -> drawCelestialLotusPiece(center, radius * 0.94f, pal, isMoving)
    "token_candy_swirl" -> drawCandySwirlPiece(center, radius * 0.92f, pal, isMoving)
    "token_platinum_crest" -> drawPlatinumCrestPiece(center, radius * 0.93f, pal, isMoving)
    "token_diamond_prism" -> drawDiamondPrismPiece(center, radius * 0.95f, pal, isMoving)
    "token_champion_aegis" -> drawChampionAegisPiece(center, radius * 0.95f, pal, isMoving)
    "token_golden_shield" -> drawGoldenShieldPiece(center, radius * 0.94f, pal, isMoving)
    "token_emerald_orb" -> drawEmeraldOrbPiece(center, radius * 0.93f, pal, isMoving)
    "token_phoenix_crest" -> drawPhoenixCrestPiece(center, radius * 0.95f, pal, isMoving)
    "token_samurai_helm" -> drawSamuraiHelmPiece(center, radius * 0.94f, pal, isMoving)
    "token_dragon_orb" -> drawDragonOrbPiece(center, radius * 0.94f, pal, isMoving)
    "token_cyber_blade" -> drawCyberBladePiece(center, radius * 0.94f, pal, isMoving)
    "token_celestial_trident" -> drawCelestialTridentPiece(center, radius * 0.94f, pal, isMoving)
    "token_astral_monarch" -> drawAstralMonarchPiece(center, radius * 0.95f, pal, isMoving)
    else -> drawClassicDiscPiece(center, radius * 0.88f, pal, isMoving)
  }
}

private fun DrawScope.drawClassicDiscPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  // Tabletop drop shadow (drops slightly lower when hopping)
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.40f else 0.30f),
    topLeft = Offset(center.x - r * 0.98f, center.y - r * 0.68f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.96f, r * 1.66f),
  )

  // Extruded 3D puck cylinder thickness base
  drawCircle(
    color = pal.deep,
    radius = r * 1.01f,
    center = Offset(center.x, center.y + r * 0.14f),
  )

  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Outer sculpted rim + glossy white collar
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.primary, pal.deep),
      center = Offset(capCenter.x - r * 0.25f, capCenter.y - r * 0.28f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = capCenter,
  )
  drawCircle(color = Color.White, radius = r * 0.86f, center = capCenter)

  // Domed 3D inner crown gradient
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      center = Offset(capCenter.x - r * 0.22f, capCenter.y - r * 0.24f),
      radius = r * 0.95f,
    ),
    radius = r * 0.72f,
    center = capCenter,
  )
  // Specular jewel glint
  drawCircle(
    color = Color.White.copy(alpha = 0.65f),
    radius = r * 0.22f,
    center = Offset(capCenter.x - r * 0.24f, capCenter.y - r * 0.26f),
  )
}

private fun DrawScope.drawOutlinedSculptedPath(
  path: Path,
  center: Offset,
  halfWidth: Float,
  pal: PlayerPalette,
  strokeScale: Float,
) {
  drawPath(
    path = path,
    color = Color.White,
    style = Stroke(width = strokeScale * 2.2f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawPath(
    path = path,
    color = pal.deep,
    style = Stroke(width = strokeScale * 1.0f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawPath(
    path = path,
    brush = Brush.horizontalGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      startX = center.x - halfWidth,
      endX = center.x + halfWidth,
    ),
  )
}

private fun DrawScope.drawChessPedestal(
  center: Offset,
  w: Float,
  h: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val shadowAlpha = if (isMoving) 0.40f else 0.28f
  drawOval(
    color = Color.Black.copy(alpha = shadowAlpha),
    topLeft = Offset(center.x - w * 0.92f, center.y + h * (if (isMoving) 0.68f else 0.58f)),
    size = Size(w * 1.84f, h * 0.46f),
  )

  val baseRectTop = center.y + h * 0.50f
  val baseHeight = h * 0.38f
  val baseLeft = center.x - w * 0.82f
  val baseWidth = w * 1.64f
  val corner = CornerRadius(baseHeight * 0.48f, baseHeight * 0.48f)

  drawRoundRect(
    color = Color.White,
    topLeft = Offset(baseLeft - w * 0.08f, baseRectTop - h * 0.05f),
    size = Size(baseWidth + w * 0.16f, baseHeight + h * 0.10f),
    cornerRadius = corner,
  )
  drawRoundRect(
    color = pal.deep,
    topLeft = Offset(baseLeft - w * 0.03f, baseRectTop - h * 0.01f),
    size = Size(baseWidth + w * 0.06f, baseHeight + h * 0.05f),
    cornerRadius = corner,
  )
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      startX = baseLeft,
      endX = baseLeft + baseWidth,
    ),
    topLeft = Offset(baseLeft, baseRectTop),
    size = Size(baseWidth, baseHeight),
    cornerRadius = corner,
  )
  drawRoundRect(
    color = Color.White.copy(alpha = 0.42f),
    topLeft = Offset(center.x - w * 0.62f, baseRectTop + baseHeight * 0.15f),
    size = Size(w * 0.95f, baseHeight * 0.22f),
    cornerRadius = corner,
  )
}

private fun DrawScope.drawChessPawnPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val w = radius * 0.90f
  val h = radius * 1.06f
  val strokeUnit = radius * 0.11f
  val pieceCenter = if (isMoving) Offset(center.x, center.y - h * 0.09f) else center

  drawChessPedestal(pieceCenter, w, h, pal, isMoving)

  // Tapered chess pawn stem with cylindrical 3D gradient
  val stemPath = Path().apply {
    moveTo(pieceCenter.x - w * 0.56f, pieceCenter.y + h * 0.54f)
    quadraticTo(
      pieceCenter.x - w * 0.28f,
      pieceCenter.y + h * 0.20f,
      pieceCenter.x - w * 0.22f,
      pieceCenter.y - h * 0.12f,
    )
    lineTo(pieceCenter.x + w * 0.22f, pieceCenter.y - h * 0.12f)
    quadraticTo(
      pieceCenter.x + w * 0.28f,
      pieceCenter.y + h * 0.20f,
      pieceCenter.x + w * 0.56f,
      pieceCenter.y + h * 0.54f,
    )
    close()
  }
  drawOutlinedSculptedPath(stemPath, pieceCenter, w * 0.56f, pal, strokeUnit)

  // Collar ring
  val collarTop = pieceCenter.y - h * 0.22f
  val collarH = h * 0.16f
  drawRoundRect(
    color = Color.White,
    topLeft = Offset(pieceCenter.x - w * 0.46f, collarTop - strokeUnit * 0.5f),
    size = Size(w * 0.92f, collarH + strokeUnit),
    cornerRadius = CornerRadius(collarH, collarH),
  )
  drawRoundRect(
    color = pal.deep,
    topLeft = Offset(pieceCenter.x - w * 0.42f, collarTop),
    size = Size(w * 0.84f, collarH),
    cornerRadius = CornerRadius(collarH, collarH),
  )
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(Color.White.copy(alpha = 0.8f), pal.highlight, pal.primary),
      startX = pieceCenter.x - w * 0.36f,
      endX = pieceCenter.x + w * 0.36f,
    ),
    topLeft = Offset(pieceCenter.x - w * 0.36f, collarTop + collarH * 0.18f),
    size = Size(w * 0.72f, collarH * 0.64f),
    cornerRadius = CornerRadius(collarH, collarH),
  )

  // 3D sphere pawn head
  val headCenter = Offset(pieceCenter.x, pieceCenter.y - h * 0.50f)
  val headR = h * 0.33f
  drawCircle(color = Color.White, radius = headR + strokeUnit * 1.0f, center = headCenter)
  drawCircle(color = pal.deep, radius = headR + strokeUnit * 0.35f, center = headCenter)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color.White.copy(alpha = 0.85f), pal.highlight, pal.primary, pal.deep),
      center = Offset(headCenter.x - headR * 0.34f, headCenter.y - headR * 0.34f),
      radius = headR * 1.38f,
    ),
    radius = headR,
    center = headCenter,
  )
}

private fun DrawScope.drawChessKnightPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val w = radius * 0.92f
  val h = radius * 1.08f
  val strokeUnit = radius * 0.105f
  val pieceCenter = if (isMoving) Offset(center.x, center.y - h * 0.09f) else center

  drawChessPedestal(pieceCenter, w, h, pal, isMoving)

  val knightPath = Path().apply {
    moveTo(pieceCenter.x - w * 0.46f, pieceCenter.y + h * 0.54f)
    quadraticTo(
      pieceCenter.x - w * 0.32f,
      pieceCenter.y + h * 0.14f,
      pieceCenter.x - w * 0.14f,
      pieceCenter.y - h * 0.04f,
    )
    lineTo(pieceCenter.x - w * 0.52f, pieceCenter.y - h * 0.06f)
    quadraticTo(
      pieceCenter.x - w * 0.78f,
      pieceCenter.y - h * 0.12f,
      pieceCenter.x - w * 0.72f,
      pieceCenter.y - h * 0.34f,
    )
    lineTo(pieceCenter.x - w * 0.18f, pieceCenter.y - h * 0.66f)
    lineTo(pieceCenter.x - w * 0.02f, pieceCenter.y - h * 0.94f)
    lineTo(pieceCenter.x + w * 0.18f, pieceCenter.y - h * 0.72f)
    quadraticTo(
      pieceCenter.x + w * 0.64f,
      pieceCenter.y - h * 0.46f,
      pieceCenter.x + w * 0.54f,
      pieceCenter.y + h * 0.54f,
    )
    close()
  }
  drawOutlinedSculptedPath(knightPath, pieceCenter, w * 0.72f, pal, strokeUnit)

  // Sculpted mane sheen
  val manePath = Path().apply {
    moveTo(pieceCenter.x + w * 0.14f, pieceCenter.y - h * 0.56f)
    quadraticTo(
      pieceCenter.x + w * 0.46f,
      pieceCenter.y - h * 0.20f,
      pieceCenter.x + w * 0.36f,
      pieceCenter.y + h * 0.36f,
    )
  }
  drawPath(
    path = manePath,
    color = Color.White.copy(alpha = 0.55f),
    style = Stroke(width = strokeUnit * 1.1f, cap = StrokeCap.Round),
  )

  drawCircle(
    color = Color.White,
    radius = radius * 0.075f,
    center = Offset(pieceCenter.x - w * 0.22f, pieceCenter.y - h * 0.43f),
  )
}

private fun DrawScope.drawChessKingPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val w = radius * 0.92f
  val h = radius * 1.08f
  val strokeUnit = radius * 0.105f
  val pieceCenter = if (isMoving) Offset(center.x, center.y - h * 0.09f) else center

  drawChessPedestal(pieceCenter, w, h, pal, isMoving)

  // Crowned body silhouette with 3D cylindrical shading
  val kingPath = Path().apply {
    moveTo(pieceCenter.x - w * 0.54f, pieceCenter.y + h * 0.54f)
    quadraticTo(
      pieceCenter.x - w * 0.28f,
      pieceCenter.y + h * 0.14f,
      pieceCenter.x - w * 0.34f,
      pieceCenter.y - h * 0.12f,
    )
    lineTo(pieceCenter.x - w * 0.68f, pieceCenter.y - h * 0.52f)
    lineTo(pieceCenter.x - w * 0.28f, pieceCenter.y - h * 0.36f)
    lineTo(pieceCenter.x, pieceCenter.y - h * 0.64f)
    lineTo(pieceCenter.x + w * 0.28f, pieceCenter.y - h * 0.36f)
    lineTo(pieceCenter.x + w * 0.68f, pieceCenter.y - h * 0.52f)
    lineTo(pieceCenter.x + w * 0.34f, pieceCenter.y - h * 0.12f)
    quadraticTo(
      pieceCenter.x + w * 0.28f,
      pieceCenter.y + h * 0.14f,
      pieceCenter.x + w * 0.54f,
      pieceCenter.y + h * 0.54f,
    )
    close()
  }
  drawOutlinedSculptedPath(kingPath, pieceCenter, w * 0.68f, pal, strokeUnit)

  // 3D golden collar band
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      startX = pieceCenter.x - w * 0.42f,
      endX = pieceCenter.x + w * 0.42f,
    ),
    topLeft = Offset(pieceCenter.x - w * 0.42f, pieceCenter.y - h * 0.10f),
    size = Size(w * 0.84f, h * 0.14f),
    cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
  )

  // Royal cross finial atop the crown
  val crossCy = pieceCenter.y - h * 0.80f
  drawLine(
    color = Color.White,
    start = Offset(pieceCenter.x, pieceCenter.y - h * 0.58f),
    end = Offset(pieceCenter.x, pieceCenter.y - h * 1.00f),
    strokeWidth = strokeUnit * 2.0f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = Color.White,
    start = Offset(pieceCenter.x - w * 0.24f, crossCy),
    end = Offset(pieceCenter.x + w * 0.24f, crossCy),
    strokeWidth = strokeUnit * 2.0f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = GoldAccent,
    start = Offset(pieceCenter.x, pieceCenter.y - h * 0.60f),
    end = Offset(pieceCenter.x, pieceCenter.y - h * 0.98f),
    strokeWidth = strokeUnit * 1.15f,
    cap = StrokeCap.Round,
  )
  drawLine(
    color = GoldAccent,
    start = Offset(pieceCenter.x - w * 0.21f, crossCy),
    end = Offset(pieceCenter.x + w * 0.21f, crossCy),
    strokeWidth = strokeUnit * 1.15f,
    cap = StrokeCap.Round,
  )
}

private fun DrawScope.drawChessQueenPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val w = radius * 0.94f
  val h = radius * 1.08f
  val strokeUnit = radius * 0.105f
  val pieceCenter = if (isMoving) Offset(center.x, center.y - h * 0.09f) else center

  drawChessPedestal(pieceCenter, w, h, pal, isMoving)

  // Sculpted flared 5-point royal Queen coronet
  val queenPath = Path().apply {
    moveTo(pieceCenter.x - w * 0.56f, pieceCenter.y + h * 0.54f)
    quadraticTo(
      pieceCenter.x - w * 0.26f,
      pieceCenter.y + h * 0.12f,
      pieceCenter.x - w * 0.38f,
      pieceCenter.y - h * 0.14f,
    )
    lineTo(pieceCenter.x - w * 0.74f, pieceCenter.y - h * 0.54f)
    lineTo(pieceCenter.x - w * 0.36f, pieceCenter.y - h * 0.36f)
    lineTo(pieceCenter.x - w * 0.26f, pieceCenter.y - h * 0.72f)
    lineTo(pieceCenter.x - w * 0.08f, pieceCenter.y - h * 0.40f)
    lineTo(pieceCenter.x, pieceCenter.y - h * 0.80f)
    lineTo(pieceCenter.x + w * 0.08f, pieceCenter.y - h * 0.40f)
    lineTo(pieceCenter.x + w * 0.26f, pieceCenter.y - h * 0.72f)
    lineTo(pieceCenter.x + w * 0.36f, pieceCenter.y - h * 0.36f)
    lineTo(pieceCenter.x + w * 0.74f, pieceCenter.y - h * 0.54f)
    lineTo(pieceCenter.x + w * 0.38f, pieceCenter.y - h * 0.14f)
    quadraticTo(
      pieceCenter.x + w * 0.26f,
      pieceCenter.y + h * 0.12f,
      pieceCenter.x + w * 0.56f,
      pieceCenter.y + h * 0.54f,
    )
    close()
  }
  drawOutlinedSculptedPath(queenPath, pieceCenter, w * 0.74f, pal, strokeUnit)

  // Golden jewel waist band
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      startX = pieceCenter.x - w * 0.44f,
      endX = pieceCenter.x + w * 0.44f,
    ),
    topLeft = Offset(pieceCenter.x - w * 0.44f, pieceCenter.y - h * 0.12f),
    size = Size(w * 0.88f, h * 0.14f),
    cornerRadius = CornerRadius(h * 0.08f, h * 0.08f),
  )

  // Pearl finials tipping the 5 crown spires
  val crownTips = listOf(
    Offset(pieceCenter.x - w * 0.74f, pieceCenter.y - h * 0.56f) to (radius * 0.095f),
    Offset(pieceCenter.x - w * 0.26f, pieceCenter.y - h * 0.74f) to (radius * 0.105f),
    Offset(pieceCenter.x, pieceCenter.y - h * 0.84f) to (radius * 0.125f),
    Offset(pieceCenter.x + w * 0.26f, pieceCenter.y - h * 0.74f) to (radius * 0.105f),
    Offset(pieceCenter.x + w * 0.74f, pieceCenter.y - h * 0.56f) to (radius * 0.095f),
  )
  crownTips.forEach { (tip, tipR) ->
    drawCircle(color = Color.White, radius = tipR + strokeUnit * 0.45f, center = tip)
    drawCircle(color = GoldAccent, radius = tipR, center = tip)
  }
}

private fun DrawScope.drawChessBishopPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  val w = radius * 0.90f
  val h = radius * 1.08f
  val strokeUnit = radius * 0.105f
  val pieceCenter = if (isMoving) Offset(center.x, center.y - h * 0.09f) else center

  drawChessPedestal(pieceCenter, w, h, pal, isMoving)

  // Tapered bishop stem + pointed mitre silhouette
  val bishopPath = Path().apply {
    moveTo(pieceCenter.x - w * 0.52f, pieceCenter.y + h * 0.54f)
    quadraticTo(
      pieceCenter.x - w * 0.26f,
      pieceCenter.y + h * 0.16f,
      pieceCenter.x - w * 0.24f,
      pieceCenter.y - h * 0.08f,
    )
    quadraticTo(
      pieceCenter.x - w * 0.50f,
      pieceCenter.y - h * 0.42f,
      pieceCenter.x,
      pieceCenter.y - h * 0.82f,
    )
    quadraticTo(
      pieceCenter.x + w * 0.50f,
      pieceCenter.y - h * 0.42f,
      pieceCenter.x + w * 0.24f,
      pieceCenter.y - h * 0.08f,
    )
    quadraticTo(
      pieceCenter.x + w * 0.26f,
      pieceCenter.y + h * 0.16f,
      pieceCenter.x + w * 0.52f,
      pieceCenter.y + h * 0.54f,
    )
    close()
  }
  drawOutlinedSculptedPath(bishopPath, pieceCenter, w * 0.52f, pal, strokeUnit)

  // Collar ring
  val collarTop = pieceCenter.y - h * 0.12f
  val collarH = h * 0.14f
  drawRoundRect(
    brush = Brush.horizontalGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      startX = pieceCenter.x - w * 0.40f,
      endX = pieceCenter.x + w * 0.40f,
    ),
    topLeft = Offset(pieceCenter.x - w * 0.40f, collarTop),
    size = Size(w * 0.80f, collarH),
    cornerRadius = CornerRadius(collarH, collarH),
  )

  // Signature Bishop mitre diagonal cleft
  drawLine(
    color = Color.White.copy(alpha = 0.92f),
    start = Offset(pieceCenter.x + w * 0.04f, pieceCenter.y - h * 0.56f),
    end = Offset(pieceCenter.x + w * 0.24f, pieceCenter.y - h * 0.30f),
    strokeWidth = strokeUnit * 1.45f,
    cap = StrokeCap.Round,
  )

  // Top finial orb
  val finialCenter = Offset(pieceCenter.x, pieceCenter.y - h * 0.88f)
  val finialR = radius * 0.135f
  drawCircle(color = Color.White, radius = finialR + strokeUnit * 0.55f, center = finialCenter)
  drawCircle(color = GoldAccent, radius = finialR, center = finialCenter)
}

private fun DrawScope.drawRoyalGemPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.64f + r * (if (isMoving) 0.38f else 0.24f)),
    size = Size(r * 1.92f, r * 1.60f),
  )

  val liftY = if (isMoving) -r * 0.12f else 0f
  val gemCenter = Offset(center.x, center.y + liftY)

  fun octagonPath(scale: Float): Path = Path().apply {
    for (i in 0 until 8) {
      val angle = -PI / 8.0 + i * (PI / 4.0)
      val x = gemCenter.x + (cos(angle) * r * scale).toFloat()
      val y = gemCenter.y + (sin(angle) * r * scale).toFloat()
      if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
  }

  // Faceted bevel base + crisp white border
  drawPath(path = octagonPath(1.06f), color = Color.White)
  drawPath(
    path = octagonPath(0.98f),
    brush = Brush.linearGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      start = Offset(gemCenter.x - r, gemCenter.y - r),
      end = Offset(gemCenter.x + r, gemCenter.y + r),
    ),
  )
  // Upper-left bright crystal facet
  val topFacet = Path().apply {
    moveTo(gemCenter.x - r * 0.65f, gemCenter.y - r * 0.55f)
    lineTo(gemCenter.x + r * 0.35f, gemCenter.y - r * 0.80f)
    lineTo(gemCenter.x + r * 0.10f, gemCenter.y - r * 0.10f)
    lineTo(gemCenter.x - r * 0.78f, gemCenter.y + r * 0.15f)
    close()
  }
  drawPath(path = topFacet, color = Color.White.copy(alpha = 0.28f))

  // Inner diamond table facet
  drawPath(
    path = octagonPath(0.54f),
    brush = Brush.radialGradient(
      colors = listOf(Color.White.copy(alpha = 0.75f), pal.highlight, pal.primary),
      center = Offset(gemCenter.x - r * 0.16f, gemCenter.y - r * 0.18f),
      radius = r * 0.75f,
    ),
  )
  drawPath(
    path = octagonPath(0.54f),
    color = Color.White.copy(alpha = 0.7f),
    style = Stroke(width = r * 0.09f),
  )
}

private fun DrawScope.drawStarEmblemPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.40f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )

  // Extruded gold edge base
  drawCircle(
    color = Color(0xFF9E6E00),
    radius = r * 1.01f,
    center = Offset(center.x, center.y + r * 0.14f),
  )

  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Gold outer medallion ring
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      center = Offset(capCenter.x - r * 0.22f, capCenter.y - r * 0.22f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = capCenter,
  )
  // Colored enamel field
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      center = Offset(capCenter.x - r * 0.18f, capCenter.y - r * 0.20f),
      radius = r * 0.85f,
    ),
    radius = r * 0.78f,
    center = capCenter,
  )
  // Gold central 5-point crest star
  drawStarSymbol(
    center = capCenter,
    outerRadius = r * 0.56f,
    color = Color.White,
  )
  drawStarSymbol(
    center = capCenter,
    outerRadius = r * 0.45f,
    color = GoldAccent,
  )
}

private fun DrawScope.drawCyberNeonPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.45f else 0.34f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )

  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Outer neon aura
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight.copy(alpha = 0.55f), pal.primary.copy(alpha = 0.2f), Color.Transparent),
      center = capCenter,
      radius = r * 1.25f,
    ),
    radius = r * 1.25f,
    center = capCenter,
  )
  // Dark slate reactor casing
  drawCircle(
    color = Color(0xFF0E1326),
    radius = r * 0.98f,
    center = capCenter,
  )
  // Glowing plasma perimeter ring
  drawCircle(
    color = pal.highlight,
    radius = r * 0.86f,
    center = capCenter,
    style = Stroke(width = r * 0.18f),
  )
  // Inner crisp cyan/white energy core
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color.White, pal.highlight, pal.primary),
      center = capCenter,
      radius = r * 0.45f,
    ),
    radius = r * 0.42f,
    center = capCenter,
  )
}

private fun DrawScope.drawObsidianGoldPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.32f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  drawCircle(
    color = Color(0xFF090B16),
    radius = r * 1.01f,
    center = Offset(center.x, center.y + r * 0.14f),
  )

  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Colored collar rim so seat color reads instantly
  drawCircle(
    color = pal.primary,
    radius = r,
    center = capCenter,
  )
  // Deep obsidian inner body
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF2B3154), Color(0xFF131628)),
      center = Offset(capCenter.x - r * 0.18f, capCenter.y - r * 0.18f),
      radius = r * 0.86f,
    ),
    radius = r * 0.82f,
    center = capCenter,
  )
  // Royal gold inner ring
  drawCircle(
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFFFF3B0), GoldAccent, Color(0xFFB27500)),
      start = Offset(capCenter.x - r * 0.6f, capCenter.y - r * 0.6f),
      end = Offset(capCenter.x + r * 0.6f, capCenter.y + r * 0.6f),
    ),
    radius = r * 0.60f,
    center = capCenter,
    style = Stroke(width = r * 0.14f),
  )
  // Central colored jewel stud
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color.White.copy(alpha = 0.7f), pal.highlight, pal.primary),
      center = Offset(capCenter.x - r * 0.10f, capCenter.y - r * 0.10f),
      radius = r * 0.34f,
    ),
    radius = r * 0.30f,
    center = capCenter,
  )
}

private fun DrawScope.drawCelestialLotusPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Outer golden aura ring
  drawCircle(
    color = Color(0xFFB38600),
    radius = r * 1.02f,
    center = Offset(center.x, center.y + r * 0.12f),
  )
  drawCircle(
    color = pal.deep,
    radius = r * 0.98f,
    center = capCenter,
  )
  // 8 radial lotus petals
  for (i in 0 until 8) {
    val angle = (i * PI / 4.0)
    val petalOffset = Offset(
      x = capCenter.x + (cos(angle) * r * 0.44f).toFloat(),
      y = capCenter.y + (sin(angle) * r * 0.44f).toFloat(),
    )
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(Color.White.copy(alpha = 0.55f), pal.highlight, pal.primary),
        center = petalOffset,
        radius = r * 0.46f,
      ),
      radius = r * 0.44f,
      center = petalOffset,
    )
  }
  // Golden center ring & pearl core
  drawCircle(
    color = GoldAccent,
    radius = r * 0.48f,
    center = capCenter,
    style = Stroke(width = r * 0.12f),
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color.White, Color(0xFFFFF3B0), GoldAccent),
      center = Offset(capCenter.x - r * 0.08f, capCenter.y - r * 0.08f),
      radius = r * 0.40f,
    ),
    radius = r * 0.36f,
    center = capCenter,
  )
}

private fun DrawScope.drawCandySwirlPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.40f else 0.28f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  drawCircle(
    color = pal.deep,
    radius = r * 1.00f,
    center = Offset(center.x, center.y + r * 0.14f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  // Creamy sugar glaze base
  drawCircle(
    color = Color(0xFFFFF5FA),
    radius = r,
    center = capCenter,
  )
  // Peppermint swirl wedges
  val swirlSize = Size(r * 1.72f, r * 1.72f)
  val swirlTopLeft = Offset(capCenter.x - r * 0.86f, capCenter.y - r * 0.86f)
  for (s in 0 until 4) {
    drawArc(
      color = pal.primary,
      startAngle = s * 90f + 12f,
      sweepAngle = 44f,
      useCenter = true,
      topLeft = swirlTopLeft,
      size = swirlSize,
    )
  }
  drawCircle(
    color = pal.highlight,
    radius = r * 0.34f,
    center = capCenter,
  )
  drawCircle(
    color = Color.White,
    radius = r * 0.96f,
    center = capCenter,
    style = Stroke(width = r * 0.12f),
  )
  // Glossy candy shine dot
  drawCircle(
    color = Color.White.copy(alpha = 0.80f),
    radius = r * 0.18f,
    center = Offset(capCenter.x - r * 0.30f, capCenter.y - r * 0.32f),
  )
}

private fun DrawScope.drawRoyalCrownPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  drawCircle(
    color = pal.deep,
    radius = r * 1.00f,
    center = Offset(center.x, center.y + r * 0.14f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val capCenter = Offset(center.x, center.y + liftY)

  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      center = Offset(capCenter.x - r * 0.2f, capCenter.y - r * 0.2f),
      radius = r * 1.1f,
    ),
    radius = r,
    center = capCenter,
  )
  drawCircle(
    color = GoldAccent,
    radius = r * 0.90f,
    center = capCenter,
    style = Stroke(width = r * 0.12f),
  )
  val crownPath = Path().apply {
    moveTo(capCenter.x - r * 0.48f, capCenter.y + r * 0.30f)
    lineTo(capCenter.x - r * 0.56f, capCenter.y - r * 0.28f)
    lineTo(capCenter.x - r * 0.22f, capCenter.y - r * 0.02f)
    lineTo(capCenter.x, capCenter.y - r * 0.48f)
    lineTo(capCenter.x + r * 0.22f, capCenter.y - r * 0.02f)
    lineTo(capCenter.x + r * 0.56f, capCenter.y - r * 0.28f)
    lineTo(capCenter.x + r * 0.48f, capCenter.y + r * 0.30f)
    close()
  }
  drawPath(
    path = crownPath,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF8DC), GoldAccent, Color(0xFFB27500)),
      startY = capCenter.y - r * 0.48f,
      endY = capCenter.y + r * 0.32f,
    ),
  )
  drawPath(
    path = crownPath,
    color = Color.White.copy(alpha = 0.85f),
    style = Stroke(width = r * 0.07f, join = StrokeJoin.Round),
  )
  listOf(
    Offset(capCenter.x - r * 0.56f, capCenter.y - r * 0.32f),
    Offset(capCenter.x, capCenter.y - r * 0.52f),
    Offset(capCenter.x + r * 0.56f, capCenter.y - r * 0.32f),
  ).forEach { tip ->
    drawCircle(color = Color.White, radius = r * 0.10f, center = tip)
  }
}

private fun DrawScope.drawPlatinumCrestPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFF64748B), radius = r * 1.00f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFF8FAFC), Color(0xFFCBD5E1), Color(0xFF64748B)),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.22f),
      radius = r * 1.15f,
    ),
    radius = r * 0.98f,
    center = cap,
  )
  val shield = Path().apply {
    moveTo(cap.x - r * 0.52f, cap.y - r * 0.42f)
    lineTo(cap.x + r * 0.52f, cap.y - r * 0.42f)
    lineTo(cap.x + r * 0.46f, cap.y + r * 0.16f)
    lineTo(cap.x, cap.y + r * 0.56f)
    lineTo(cap.x - r * 0.46f, cap.y + r * 0.16f)
    close()
  }
  drawPath(
    path = shield,
    brush = Brush.verticalGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      startY = cap.y - r * 0.42f,
      endY = cap.y + r * 0.56f,
    ),
  )
  drawPath(
    path = shield,
    color = Color.White.copy(alpha = 0.88f),
    style = Stroke(width = r * 0.08f, join = StrokeJoin.Round),
  )
  drawStarSymbol(center = Offset(cap.x, cap.y - r * 0.02f), outerRadius = r * 0.26f, color = Color.White)
}

private fun DrawScope.drawDiamondPrismPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  fun hex(scale: Float): Path = Path().apply {
    for (i in 0 until 6) {
      val a = -PI / 2.0 + i * (PI / 3.0)
      val x = cap.x + (cos(a) * r * scale).toFloat()
      val y = cap.y + (sin(a) * r * scale).toFloat()
      if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
  }
  drawPath(path = hex(1.02f), color = Color(0xFF0E2F4F))
  drawPath(
    path = hex(0.94f),
    brush = Brush.linearGradient(
      colors = listOf(Color(0xFFE0F7FA), pal.highlight, pal.primary, Color(0xFF0284C7)),
      start = Offset(cap.x - r, cap.y - r),
      end = Offset(cap.x + r, cap.y + r),
    ),
  )
  drawPath(
    path = hex(0.94f),
    color = Color.White.copy(alpha = 0.90f),
    style = Stroke(width = r * 0.09f, join = StrokeJoin.Round),
  )
  val kite = Path().apply {
    moveTo(cap.x, cap.y - r * 0.56f)
    lineTo(cap.x + r * 0.44f, cap.y)
    lineTo(cap.x, cap.y + r * 0.56f)
    lineTo(cap.x - r * 0.44f, cap.y)
    close()
  }
  drawPath(path = kite, color = Color.White.copy(alpha = 0.45f))
  drawCircle(color = Color.White, radius = r * 0.16f, center = Offset(cap.x - r * 0.14f, cap.y - r * 0.16f))
}

private fun DrawScope.drawChampionAegisPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.45f else 0.34f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFF8C6200), radius = r * 1.04f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF8DC), GoldAccent, Color(0xFFA86A00)),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = cap,
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, Color(0xFF280818)),
      center = cap,
      radius = r * 0.78f,
    ),
    radius = r * 0.78f,
    center = cap,
  )
  val wing = Path().apply {
    moveTo(cap.x - r * 0.56f, cap.y - r * 0.18f)
    lineTo(cap.x - r * 0.22f, cap.y + r * 0.36f)
    lineTo(cap.x, cap.y - r * 0.44f)
    lineTo(cap.x + r * 0.22f, cap.y + r * 0.36f)
    lineTo(cap.x + r * 0.56f, cap.y - r * 0.18f)
    lineTo(cap.x + r * 0.30f, cap.y + r * 0.50f)
    lineTo(cap.x - r * 0.30f, cap.y + r * 0.50f)
    close()
  }
  drawPath(path = wing, color = GoldAccent)
  drawStarSymbol(center = Offset(cap.x, cap.y + r * 0.04f), outerRadius = r * 0.28f, color = Color.White)
}

private fun DrawScope.drawGoldenShieldPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFFB27500), radius = r * 1.02f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF8DC), GoldAccent, Color(0xFFD99400)),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.1f,
    ),
    radius = r,
    center = cap,
  )
  val shield = Path().apply {
    moveTo(cap.x - r * 0.56f, cap.y - r * 0.46f)
    lineTo(cap.x + r * 0.56f, cap.y - r * 0.46f)
    lineTo(cap.x + r * 0.48f, cap.y + r * 0.18f)
    lineTo(cap.x, cap.y + r * 0.62f)
    lineTo(cap.x - r * 0.48f, cap.y + r * 0.18f)
    close()
  }
  drawPath(
    path = shield,
    brush = Brush.verticalGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      startY = cap.y - r * 0.46f,
      endY = cap.y + r * 0.62f,
    ),
  )
  drawPath(
    path = shield,
    color = Color.White.copy(alpha = 0.90f),
    style = Stroke(width = r * 0.08f, join = StrokeJoin.Round),
  )
  drawCircle(color = GoldAccent, radius = r * 0.20f, center = Offset(cap.x, cap.y - r * 0.04f))
}

private fun DrawScope.drawEmeraldOrbPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.42f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = pal.deep, radius = r * 1.01f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFA7F9D4), Color(0xFF2EE59D), pal.primary, pal.deep),
      center = Offset(cap.x - r * 0.24f, cap.y - r * 0.24f),
      radius = r * 1.12f,
    ),
    radius = r * 0.98f,
    center = cap,
  )
  drawCircle(
    color = Color.White.copy(alpha = 0.85f),
    radius = r * 0.72f,
    center = cap,
    style = Stroke(width = r * 0.10f),
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color.White, pal.highlight, pal.primary),
      center = Offset(cap.x - r * 0.16f, cap.y - r * 0.16f),
      radius = r * 0.56f,
    ),
    radius = r * 0.48f,
    center = cap,
  )
}

private fun DrawScope.drawPhoenixCrestPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.32f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFFA63D00), radius = r * 1.02f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFB74D), pal.primary, pal.deep),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = cap,
  )
  val flame = Path().apply {
    moveTo(cap.x, cap.y - r * 0.68f)
    lineTo(cap.x + r * 0.38f, cap.y - r * 0.12f)
    lineTo(cap.x + r * 0.58f, cap.y - r * 0.32f)
    lineTo(cap.x + r * 0.34f, cap.y + r * 0.48f)
    lineTo(cap.x, cap.y + r * 0.22f)
    lineTo(cap.x - r * 0.34f, cap.y + r * 0.48f)
    lineTo(cap.x - r * 0.58f, cap.y - r * 0.32f)
    lineTo(cap.x - r * 0.38f, cap.y - r * 0.12f)
    close()
  }
  drawPath(
    path = flame,
    brush = Brush.verticalGradient(
      colors = listOf(Color(0xFFFFF8DC), GoldAccent, Color(0xFFFF6D00)),
      startY = cap.y - r * 0.68f,
      endY = cap.y + r * 0.48f,
    ),
  )
  drawPath(
    path = flame,
    color = Color.White.copy(alpha = 0.9f),
    style = Stroke(width = r * 0.07f, join = StrokeJoin.Round),
  )
}

private fun DrawScope.drawSamuraiHelmPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.30f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = pal.deep, radius = r * 1.02f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, pal.deep),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.1f,
    ),
    radius = r,
    center = cap,
  )
  val horns = Path().apply {
    moveTo(cap.x - r * 0.68f, cap.y - r * 0.50f)
    lineTo(cap.x - r * 0.22f, cap.y - r * 0.10f)
    lineTo(cap.x, cap.y - r * 0.44f)
    lineTo(cap.x + r * 0.22f, cap.y - r * 0.10f)
    lineTo(cap.x + r * 0.68f, cap.y - r * 0.50f)
    lineTo(cap.x + r * 0.36f, cap.y + r * 0.18f)
    lineTo(cap.x - r * 0.36f, cap.y + r * 0.18f)
    close()
  }
  drawPath(path = horns, color = GoldAccent)
  drawPath(
    path = horns,
    color = Color.White.copy(alpha = 0.85f),
    style = Stroke(width = r * 0.07f, join = StrokeJoin.Round),
  )
  drawRoundRect(
    color = Color(0xFF1E1924),
    topLeft = Offset(cap.x - r * 0.46f, cap.y + r * 0.14f),
    size = Size(r * 0.92f, r * 0.34f),
    cornerRadius = CornerRadius(r * 0.14f, r * 0.14f),
  )
}

private fun DrawScope.drawDragonOrbPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.32f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFF062C22), radius = r * 1.02f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF5EEAD4), Color(0xFF0E6B52), pal.deep),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = cap,
  )
  drawCircle(
    color = GoldAccent,
    radius = r * 0.88f,
    center = cap,
    style = Stroke(width = r * 0.12f),
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFFFF8DC), GoldAccent, pal.primary),
      center = cap,
      radius = r * 0.48f,
    ),
    radius = r * 0.44f,
    center = cap,
  )
}

private fun DrawScope.drawCyberBladePiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.32f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  val hex = Path().apply {
    for (i in 0 until 6) {
      val a = i * (PI / 3.0)
      val x = cap.x + (cos(a) * r).toFloat()
      val y = cap.y + (sin(a) * r).toFloat()
      if (i == 0) moveTo(x, y) else lineTo(x, y)
    }
    close()
  }
  drawPath(path = hex, color = Color(0xFF091630))
  drawPath(
    path = hex,
    color = Color(0xFF38BDF8),
    style = Stroke(width = r * 0.14f, join = StrokeJoin.Round),
  )
  val blade = Path().apply {
    moveTo(cap.x, cap.y - r * 0.68f)
    lineTo(cap.x + r * 0.56f, cap.y)
    lineTo(cap.x, cap.y + r * 0.68f)
    lineTo(cap.x - r * 0.56f, cap.y)
    close()
  }
  drawPath(
    path = blade,
    brush = Brush.verticalGradient(
      colors = listOf(Color.White, pal.highlight, pal.primary),
      startY = cap.y - r * 0.68f,
      endY = cap.y + r * 0.68f,
    ),
  )
}

private fun DrawScope.drawCelestialTridentPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.44f else 0.32f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(color = Color(0xFF0C1D38), radius = r * 1.02f, center = Offset(center.x, center.y + r * 0.12f))
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.highlight, pal.primary, Color(0xFF0E2952)),
      center = Offset(cap.x - r * 0.2f, cap.y - r * 0.2f),
      radius = r * 1.15f,
    ),
    radius = r,
    center = cap,
  )
  drawCircle(color = GoldAccent, radius = r * 0.90f, center = cap, style = Stroke(width = r * 0.10f))
  val forkStroke = r * 0.14f
  drawLine(GoldAccent, Offset(cap.x, cap.y - r * 0.58f), Offset(cap.x, cap.y + r * 0.56f), strokeWidth = forkStroke, cap = StrokeCap.Round)
  drawLine(GoldAccent, Offset(cap.x - r * 0.40f, cap.y - r * 0.42f), Offset(cap.x - r * 0.32f, cap.y + r * 0.10f), strokeWidth = forkStroke, cap = StrokeCap.Round)
  drawLine(GoldAccent, Offset(cap.x + r * 0.40f, cap.y - r * 0.42f), Offset(cap.x + r * 0.32f, cap.y + r * 0.10f), strokeWidth = forkStroke, cap = StrokeCap.Round)
  drawLine(GoldAccent, Offset(cap.x - r * 0.32f, cap.y + r * 0.10f), Offset(cap.x + r * 0.32f, cap.y + r * 0.10f), strokeWidth = forkStroke, cap = StrokeCap.Round)
  drawCircle(color = Color.White, radius = r * 0.14f, center = Offset(cap.x, cap.y - r * 0.58f))
}

private fun DrawScope.drawAstralMonarchPiece(
  center: Offset,
  r: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  drawOval(
    color = Color.Black.copy(alpha = if (isMoving) 0.46f else 0.34f),
    topLeft = Offset(center.x - r * 0.96f, center.y - r * 0.66f + r * (if (isMoving) 0.38f else 0.22f)),
    size = Size(r * 1.92f, r * 1.62f),
  )
  val liftY = if (isMoving) -r * 0.12f else 0f
  val cap = Offset(center.x, center.y + liftY)
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFFE879F9).copy(alpha = 0.55f), Color.Transparent),
      center = cap,
      radius = r * 1.24f,
    ),
    radius = r * 1.24f,
    center = cap,
  )
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(Color(0xFF3E1C78), Color(0xFF1A0D3D)),
      center = cap,
      radius = r,
    ),
    radius = r,
    center = cap,
  )
  drawCircle(color = GoldAccent, radius = r * 0.88f, center = cap, style = Stroke(width = r * 0.12f))
  drawCircle(color = pal.primary, radius = r * 0.62f, center = cap)
  drawStarSymbol(center = cap, outerRadius = r * 0.50f, color = Color(0xFFFFE066))
  drawCircle(color = Color.White, radius = r * 0.16f, center = cap)
}

private fun DrawScope.drawBoardThemeTexture(
  boardThemeId: String,
  boardSize: Float,
) {
  when (boardThemeId) {
    "board_classic_wood" -> {
      // Warm wood grain striations & subtle oak sheen
      val grainCount = 18
      val step = boardSize / grainCount
      for (i in 0 until grainCount) {
        val y = i * step + step * 0.35f
        drawLine(
          color = Color(0xFF6B3E1E).copy(alpha = if (i % 2 == 0) 0.08f else 0.04f),
          start = Offset(0f, y),
          end = Offset(boardSize, y + step * 0.25f),
          strokeWidth = (boardSize * 0.004f).coerceAtLeast(1f),
        )
      }
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFF5E1).copy(alpha = 0.16f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.45f),
          radius = boardSize * 0.65f,
        ),
        size = Size(boardSize, boardSize),
      )
    }
    "board_royal_mahogany" -> {
      val grainCount = 22
      val step = boardSize / grainCount
      for (i in 0 until grainCount) {
        val y = i * step + step * 0.3f
        drawLine(
          color = Color(0xFF280D06).copy(alpha = if (i % 2 == 0) 0.18f else 0.09f),
          start = Offset(0f, y),
          end = Offset(boardSize, y + step * 0.18f),
          strokeWidth = (boardSize * 0.0045f).coerceAtLeast(1f),
        )
      }
      drawRect(
        color = Color(0xFFE6B566).copy(alpha = 0.24f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0055f).coerceAtLeast(1.5f)),
      )
    }
    "board_futuristic_neon" -> {
      // Holographic cyber glow & diagonal circuit sheen
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF00F5D4).copy(alpha = 0.12f), Color(0xFF7B2CBF).copy(alpha = 0.06f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFF00F5D4).copy(alpha = 0.28f),
        topLeft = Offset(2f, 2f),
        size = Size(boardSize - 4f, boardSize - 4f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
    "board_cyber_magenta" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFF2E93).copy(alpha = 0.14f), Color(0xFF00F5D4).copy(alpha = 0.07f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.75f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFF2E93).copy(alpha = 0.34f),
        topLeft = Offset(2f, 2f),
        size = Size(boardSize - 4f, boardSize - 4f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
    "board_plasma_violet" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFB5FF2B).copy(alpha = 0.12f), Color(0xFF7B2CBF).copy(alpha = 0.14f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.74f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFB5FF2B).copy(alpha = 0.30f),
        topLeft = Offset(2f, 2f),
        size = Size(boardSize - 4f, boardSize - 4f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
    "board_royal_marble" -> {
      // Cream Carrara marble veining with subtle 24k gold-leaf wisps & gilded trim
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.55f), Color(0xFFE6DCC8).copy(alpha = 0.25f)),
          center = Offset(boardSize * 0.48f, boardSize * 0.44f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      val stoneVein = Color(0xFF9E9484).copy(alpha = 0.22f)
      val goldVein = Color(0xFFD4A338).copy(alpha = 0.26f)
      drawLine(
        color = stoneVein,
        start = Offset(0f, boardSize * 0.22f),
        end = Offset(boardSize * 0.78f, boardSize * 0.88f),
        strokeWidth = (boardSize * 0.0055f).coerceAtLeast(1.4f),
      )
      drawLine(
        color = goldVein,
        start = Offset(boardSize * 0.08f, boardSize * 0.76f),
        end = Offset(boardSize * 0.90f, boardSize * 0.12f),
        strokeWidth = (boardSize * 0.0042f).coerceAtLeast(1.1f),
      )
      drawLine(
        color = stoneVein,
        start = Offset(boardSize * 0.34f, 0f),
        end = Offset(boardSize, boardSize * 0.62f),
        strokeWidth = (boardSize * 0.0038f).coerceAtLeast(1f),
      )
      drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.38f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0058f).coerceAtLeast(1.5f)),
      )
    }
    "board_obsidian_marble" -> {
      drawLine(
        color = Color(0xFFFFD54F).copy(alpha = 0.14f),
        start = Offset(0f, boardSize * 0.25f),
        end = Offset(boardSize * 0.85f, boardSize * 0.78f),
        strokeWidth = (boardSize * 0.005f).coerceAtLeast(1.2f),
      )
      drawLine(
        color = Color.White.copy(alpha = 0.08f),
        start = Offset(boardSize * 0.18f, boardSize),
        end = Offset(boardSize * 0.92f, boardSize * 0.14f),
        strokeWidth = (boardSize * 0.004f).coerceAtLeast(1f),
      )
      drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.28f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_imperial_jade" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF2EE59D).copy(alpha = 0.14f), Color(0xFF041D16).copy(alpha = 0.30f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.70f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFFCA28).copy(alpha = 0.28f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_conqueror_palace" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFE066).copy(alpha = 0.16f), Color(0xFF7B2CBF).copy(alpha = 0.12f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.74f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFFE066).copy(alpha = 0.36f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
    "board_candy" -> {
      // Frosted pastel sheen & sugar sprinkles accent
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.45f), Color(0xFFFFC2DC).copy(alpha = 0.22f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.70f,
        ),
        size = Size(boardSize, boardSize),
      )
      val sprinkleColors = listOf(Color(0xFFFF6B9D), Color(0xFF4DD0E1), Color(0xFFFFD166))
      for (i in 0 until 12) {
        val fx = ((i * 37 + 19) % 100) / 100f * boardSize
        val fy = ((i * 53 + 11) % 100) / 100f * boardSize
        drawCircle(
          color = sprinkleColors[i % sprinkleColors.size].copy(alpha = 0.35f),
          radius = (boardSize * 0.008f).coerceAtLeast(1.5f),
          center = Offset(fx, fy),
        )
      }
    }
    "board_crimson" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFB74D).copy(alpha = 0.14f), Color(0xFF2D040E).copy(alpha = 0.30f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFFB74D).copy(alpha = 0.25f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_ocean" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF4FC3F7).copy(alpha = 0.16f), Color(0xFF061526).copy(alpha = 0.28f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFF4FC3F7).copy(alpha = 0.26f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_sunset_amber" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.28f), Color(0xFFFF7043).copy(alpha = 0.14f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.42f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFFAB40).copy(alpha = 0.32f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_arctic_frost" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.52f), Color(0xFF7DD3FC).copy(alpha = 0.20f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.74f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFF38BDF8).copy(alpha = 0.34f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.005f).coerceAtLeast(1.5f)),
      )
    }
    "board_cherry_blossom" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.45f), Color(0xFFFFB2DD).copy(alpha = 0.24f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      for (i in 0 until 10) {
        val fx = ((i * 41 + 17) % 100) / 100f * boardSize
        val fy = ((i * 61 + 23) % 100) / 100f * boardSize
        drawCircle(
          color = Color(0xFFFF4D94).copy(alpha = 0.22f),
          radius = (boardSize * 0.011f).coerceAtLeast(2f),
          center = Offset(fx, fy),
        )
      }
    }
    "board_galaxy_nebula" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFE879F9).copy(alpha = 0.20f), Color(0xFF38BDF8).copy(alpha = 0.14f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.76f,
        ),
        size = Size(boardSize, boardSize),
      )
      for (i in 0 until 14) {
        val sx = ((i * 47 + 13) % 100) / 100f * boardSize
        val sy = ((i * 59 + 29) % 100) / 100f * boardSize
        drawCircle(
          color = Color(0xFFFFE066).copy(alpha = 0.45f),
          radius = (boardSize * 0.0045f).coerceAtLeast(1.2f),
          center = Offset(sx, sy),
        )
      }
      drawRect(
        color = Color(0xFFA78BFA).copy(alpha = 0.36f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0055f).coerceAtLeast(1.5f)),
      )
    }
    "board_jade_dragon" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF5EEAD4).copy(alpha = 0.16f), Color(0xFF062118).copy(alpha = 0.32f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.32f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0055f).coerceAtLeast(1.5f)),
      )
    }
    "board_velvet_noir" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFF4A29E).copy(alpha = 0.14f), Color(0xFF0B090E).copy(alpha = 0.35f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.74f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFFF4A29E).copy(alpha = 0.34f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0055f).coerceAtLeast(1.5f)),
      )
    }
    "board_cyber_circuit" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.16f), Color(0xFF050E20).copy(alpha = 0.25f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.74f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawRect(
        color = Color(0xFF38BDF8).copy(alpha = 0.36f),
        topLeft = Offset(2f, 2f),
        size = Size(boardSize - 4f, boardSize - 4f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
    "board_sakura_gold" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color.White.copy(alpha = 0.45f), Color(0xFFFFC2DC).copy(alpha = 0.18f)),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.72f,
        ),
        size = Size(boardSize, boardSize),
      )
      drawLine(
        color = Color(0xFFD4A338).copy(alpha = 0.32f),
        start = Offset(0f, boardSize * 0.26f),
        end = Offset(boardSize * 0.74f, boardSize * 0.90f),
        strokeWidth = (boardSize * 0.0045f).coerceAtLeast(1.2f),
      )
      drawRect(
        color = Color(0xFFFFD54F).copy(alpha = 0.38f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0055f).coerceAtLeast(1.5f)),
      )
    }
    "board_celestial_gold" -> {
      drawRect(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFE066).copy(alpha = 0.16f), Color(0xFF4C1D95).copy(alpha = 0.18f), Color.Transparent),
          center = Offset(boardSize * 0.5f, boardSize * 0.5f),
          radius = boardSize * 0.76f,
        ),
        size = Size(boardSize, boardSize),
      )
      for (i in 0 until 12) {
        val sx = ((i * 43 + 17) % 100) / 100f * boardSize
        val sy = ((i * 67 + 23) % 100) / 100f * boardSize
        drawCircle(
          color = Color(0xFFFFE066).copy(alpha = 0.48f),
          radius = (boardSize * 0.0048f).coerceAtLeast(1.2f),
          center = Offset(sx, sy),
        )
      }
      drawRect(
        color = Color(0xFFFFE066).copy(alpha = 0.38f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.006f).coerceAtLeast(1.5f)),
      )
    }
  }
}

internal fun DrawScope.drawBoardThemeMiniPreview(themeId: String) {
  val theme = boardThemePalette(themeId)
  val w = size.minDimension
  val cell = w / 9f

  // Outer themed bezel & inner surface
  drawRoundRect(
    color = theme.frameBg,
    size = size,
    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
  )
  drawRoundRect(
    color = theme.frameBorder,
    size = size,
    cornerRadius = CornerRadius(w * 0.16f, w * 0.16f),
    style = Stroke(width = w * 0.045f),
  )

  val inset = w * 0.08f
  val innerSize = w - inset * 2f
  drawRoundRect(
    color = theme.paper,
    topLeft = Offset(inset, inset),
    size = Size(innerSize, innerSize),
    cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
  )

  // Cross track grid lines
  val unit = innerSize / 9f
  for (i in 0..9) {
    val p = inset + i * unit
    drawLine(
      color = theme.gridLine.copy(alpha = 0.55f),
      start = Offset(inset, p),
      end = Offset(inset + innerSize, p),
      strokeWidth = 1f,
    )
    drawLine(
      color = theme.gridLine.copy(alpha = 0.55f),
      start = Offset(p, inset),
      end = Offset(p, inset + innerSize),
      strokeWidth = 1f,
    )
  }

  // 4 mini corner yards
  val yardSize = unit * 3.4f
  val corners = listOf(
    Offset(inset, inset) to PlayerColor.RED.palette(),
    Offset(inset + innerSize - yardSize, inset) to PlayerColor.GREEN.palette(),
    Offset(inset + innerSize - yardSize, inset + innerSize - yardSize) to PlayerColor.YELLOW.palette(),
    Offset(inset, inset + innerSize - yardSize) to PlayerColor.BLUE.palette(),
  )
  corners.forEach { (topLeft, pal) ->
    drawRoundRect(
      color = pal.primary,
      topLeft = topLeft,
      size = Size(yardSize, yardSize),
      cornerRadius = CornerRadius(w * 0.05f, w * 0.05f),
    )
    drawRoundRect(
      color = theme.paper,
      topLeft = Offset(topLeft.x + yardSize * 0.22f, topLeft.y + yardSize * 0.22f),
      size = Size(yardSize * 0.56f, yardSize * 0.56f),
      cornerRadius = CornerRadius(w * 0.04f, w * 0.04f),
    )
  }

  // Center colored goal medallion
  val mid = Offset(w * 0.5f, w * 0.5f)
  val halfG = unit * 1.1f
  drawTriangle(Offset(mid.x - halfG, mid.y - halfG), Offset(mid.x - halfG, mid.y + halfG), mid, PlayerColor.RED.palette().primary)
  drawTriangle(Offset(mid.x - halfG, mid.y - halfG), Offset(mid.x + halfG, mid.y - halfG), mid, PlayerColor.GREEN.palette().primary)
  drawTriangle(Offset(mid.x + halfG, mid.y - halfG), Offset(mid.x + halfG, mid.y + halfG), mid, PlayerColor.YELLOW.palette().primary)
  drawTriangle(Offset(mid.x - halfG, mid.y + halfG), Offset(mid.x + halfG, mid.y + halfG), mid, PlayerColor.BLUE.palette().primary)

  when (themeId) {
    "board_classic_wood", "board_royal_mahogany" -> {
      drawLine(
        color = Color(0xFF280D06).copy(alpha = 0.28f),
        start = Offset(inset, inset + innerSize * 0.25f),
        end = Offset(inset + innerSize, inset + innerSize * 0.30f),
        strokeWidth = cell * 0.14f,
      )
    }
    "board_futuristic_neon", "board_cyber_magenta", "board_plasma_violet" -> {
      drawCircle(
        color = theme.frameBorder.copy(alpha = 0.88f),
        radius = unit * 0.65f,
        center = mid,
        style = Stroke(width = w * 0.032f),
      )
    }
    "board_candy" -> {
      drawCircle(color = Color(0xFFFF85B3), radius = w * 0.035f, center = Offset(w * 0.5f, inset + unit * 0.9f))
      drawCircle(color = Color(0xFF5CE1E6), radius = w * 0.035f, center = Offset(inset + unit * 0.9f, w * 0.5f))
    }
    "board_royal_marble" -> {
      drawLine(
        color = Color(0xFF9E9484).copy(alpha = 0.36f),
        start = Offset(inset, inset + innerSize * 0.22f),
        end = Offset(inset + innerSize * 0.82f, inset + innerSize * 0.88f),
        strokeWidth = (cell * 0.14f).coerceAtLeast(1.2f),
      )
      drawLine(
        color = Color(0xFFD4A338).copy(alpha = 0.55f),
        start = Offset(inset + innerSize * 0.12f, inset + innerSize * 0.80f),
        end = Offset(inset + innerSize * 0.90f, inset + innerSize * 0.14f),
        strokeWidth = (cell * 0.11f).coerceAtLeast(1f),
      )
      drawCircle(
        color = Color(0xFFFFD54F).copy(alpha = 0.92f),
        radius = unit * 0.68f,
        center = mid,
        style = Stroke(width = w * 0.036f),
      )
    }
    "board_crimson", "board_ocean", "board_obsidian_marble", "board_imperial_jade", "board_conqueror_palace",
    "board_jade_dragon", "board_velvet_noir", "board_cyber_circuit", "board_sakura_gold", "board_celestial_gold" -> {
      drawCircle(
        color = theme.frameBorder.copy(alpha = 0.88f),
        radius = unit * 0.65f,
        center = mid,
        style = Stroke(width = w * 0.032f),
      )
    }
  }
}

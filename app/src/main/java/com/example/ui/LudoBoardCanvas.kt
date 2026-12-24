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
  val pulseProgressState = infiniteTransition.animateFloat(
    initialValue = 0f,
    targetValue = 1f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 780, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "pulseAlpha",
  )

  val burstAnim = remember { Animatable(0f) }
  val shakeAnim = remember { Animatable(0f) }
  val captureParticles = remember(
    captureBurst?.id,
    captureBurst?.capturedCount,
    captureBurst?.isCelebration,
    captureBurst?.kind,
  ) {
    if (captureBurst == null) {
      emptyList()
    } else {
      buildCaptureParticles(
        seed = captureBurst.id,
        capturedCount = captureBurst.capturedCount,
        isCelebration = captureBurst.isCelebration,
        kind = captureBurst.kind,
      )
    }
  }
  LaunchedEffect(captureBurst?.id) {
    if (captureBurst != null) {
      burstAnim.snapTo(0f)
      val duration = when (captureBurst.kind) {
        BurstKind.GOAL -> 1050
        BurstKind.CAPTURE -> 900
        BurstKind.PENALTY -> 480
      }
      burstAnim.animateTo(1f, tween(durationMillis = duration, easing = FastOutSlowInEasing))
    }
  }
  LaunchedEffect(captureBurst?.id) {
    if (captureBurst != null && captureBurst.kind != BurstKind.GOAL) {
      shakeAnim.snapTo(0f)
      shakeAnim.animateTo(
        1f,
        tween(durationMillis = if (captureBurst.kind == BurstKind.CAPTURE) 420 else 300),
      )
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
          val maxAmpDp = if (captureBurst?.kind == BurstKind.CAPTURE) 11f else 5.5f
          val amp = (1f - sp) * maxAmpDp.dp.toPx()
          translationX = (sin(sp * 7.0 * PI) * amp).toFloat()
          translationY = (cos(sp * 5.0 * PI) * amp * 0.5).toFloat()
        } else {
          translationX = 0f
          translationY = 0f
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
          boardThemeId = boardThemeId,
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
          boardThemeId = boardThemeId,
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
      val pulseProgress = pulseProgressState.value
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
              color = Color.White.copy(alpha = 0.16f + pulseProgress * 0.16f),
              topLeft = yardTopLeft,
              size = yardSize,
            )
            // Outer warm halo stroke for active turn readability
            drawRoundRect(
              color = GoldAccent.copy(alpha = 0.34f + pulseProgress * 0.28f),
              topLeft = Offset(yardTopLeft.x - 3f, yardTopLeft.y - 3f),
              size = Size(yardSize.width + 6f, yardSize.height + 6f),
              cornerRadius = CornerRadius(cell * 0.26f, cell * 0.26f),
              style = Stroke(width = 8f),
            )
            drawRect(
              color = GoldAccent.copy(alpha = 0.78f + pulseProgress * 0.22f),
              topLeft = yardTopLeft,
              size = yardSize,
              style = Stroke(width = 4f),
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

      // Capture celebratory particle burst (coordinates are normalized 0..1)
      if (captureBurst != null) {
        drawCaptureCelebration(
          burst = captureBurst,
          progress = burstAnim.value,
          boardSize = boardSize,
          cell = cell,
          particles = captureParticles,
          textMeasurer = textMeasurer,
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

      // Move-preview dashed guide line + brighter destination rings for legal tokens
      if (movePreviews.isNotEmpty()) {
        val dashEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.16f, cell * 0.12f), 0f)
        val ghostAlpha = 0.68f + pulseProgress * 0.32f
        movePreviews.forEach { (fromNorm, destNorm, color) ->
          val fromPx = Offset(fromNorm.first * boardSize, fromNorm.second * boardSize)
          val destPx = Offset(destNorm.first * boardSize, destNorm.second * boardSize)
          val previewColor = color.palette().highlight
          drawLine(
            color = previewColor.copy(alpha = ghostAlpha * 0.78f),
            start = fromPx,
            end = destPx,
            strokeWidth = (cell * 0.085f).coerceAtLeast(2.5f),
            cap = StrokeCap.Round,
            pathEffect = dashEffect,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = ghostAlpha * 0.32f),
            radius = cell * (0.40f + pulseProgress * 0.05f),
            center = destPx,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = ghostAlpha),
            radius = cell * (0.40f + pulseProgress * 0.05f),
            center = destPx,
            style = Stroke(
              width = (cell * 0.09f).coerceAtLeast(2.5f),
              pathEffect = PathEffect.dashPathEffect(floatArrayOf(cell * 0.15f, cell * 0.1f), 0f),
            ),
          )
          drawCircle(
            color = previewColor.copy(alpha = ghostAlpha),
            radius = cell * 0.15f,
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
        val trackIdx = rt.token.mainTrackIndex()
        val isOnSafe = trackIdx != null && LudoEngine.isSafeTrackIndex(trackIdx, rules, rt.token.layout)
        drawTokenPiece(
          center = centerPx,
          radius = pieceR,
          color = rt.token.color,
          tokenStyleId = playerTokenStyle,
          isLegal = rt.isLegal,
          isPressed = rt.isLegal && pressedTokenId == rt.token.id,
          isMoving = rt.isMoving,
          pulse = pulseProgress,
          promotedPiece = if (rt.token.isFinished && com.example.data.CoinEconomyCatalog.isChessPawnToken(playerTokenStyle)) rt.token.promotedPiece else null,
          isFinished = rt.token.isFinished,
          isOnSafeSquare = isOnSafe,
        )
      }
    }
  }
}

private fun DrawScope.drawClassicFourPlayerBoard(
  cell: Float,
  rules: LudoRules,
  boardThemeId: String,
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
  val isChessTheme = boardThemeId == "board_chess"

  // 1. 52 outer track cells
  BoardGeometry.MAIN_TRACK_CELLS.forEachIndexed { idx, (col, row) ->
    val isStart = idx in BoardGeometry.START_TRACK_INDICES.values
    val isMidStar = idx in BoardGeometry.STAR_TRACK_INDICES
    val isDarkChessTile = isChessTheme && !isStart && ((col + row) % 2 == 1)
    val cellBg = when {
      idx == 0 -> slot0Color.palette().primary
      idx == 13 -> slot1Color.palette().primary
      idx == 26 -> slot2Color.palette().primary
      idx == 39 -> slot3Color.palette().primary
      isChessTheme -> if (isDarkChessTile) Color(0xFF181C26) else Color(0xFFFFFFFF)
      isMidStar && rules.safeStarSquares -> boardTheme.starTint
      else -> boardTheme.paper
    }
    drawBoardCell(col, row, cell, cellBg, boardTheme.gridLine)

    if (isMidStar && rules.safeStarSquares) {
      drawStarSymbol(
        center = Offset((col + 0.5f) * cell, (row + 0.5f) * cell),
        outerRadius = cell * 0.34f,
        color = if (isChessTheme) {
          if (isDarkChessTile) Color(0xFFFBBF24) else Color(0xFFB45309)
        } else {
          boardTheme.starIcon
        },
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
  boardThemeId: String,
  boardTheme: BoardThemePalette,
  playerByColor: Map<PlayerColor, PlayerConfig>,
  finishedColors: Set<PlayerColor>,
  textMeasurer: TextMeasurer,
  densityScale: Float,
) {
  val isChessTheme = boardThemeId == "board_chess"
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
    val isDarkChessTile = isChessTheme && startColor == null && (idx % 2 == 1)
    val cellBg = when {
      startColor != null -> startColor.palette().primary
      isChessTheme -> if (isDarkChessTile) Color(0xFF181C26) else Color(0xFFFFFFFF)
      isMidStar && rules.safeStarSquares -> boardTheme.starTint
      else -> boardTheme.paper
    }
    drawHexCell(frame = frame, boardSize = boardSize, fill = cellBg, gridLineColor = boardTheme.gridLine)

    val center = Offset(frame.centerX * boardSize, frame.centerY * boardSize)
    if (isMidStar && rules.safeStarSquares) {
      drawStarSymbol(
        center = center,
        outerRadius = cell * 0.34f,
        color = if (isChessTheme) {
          if (isDarkChessTile) Color(0xFFFBBF24) else Color(0xFFB45309)
        } else {
          boardTheme.starIcon
        },
      )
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

internal fun DrawScope.drawTriangle(p1: Offset, p2: Offset, p3: Offset, color: Color) {
  val path = Path().apply {
    moveTo(p1.x, p1.y)
    lineTo(p2.x, p2.y)
    lineTo(p3.x, p3.y)
    close()
  }
  drawPath(path = path, color = color)
}

internal fun DrawScope.drawFacetedTriangle(p1: Offset, p2: Offset, p3: Offset, pal: PlayerPalette) {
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

internal fun DrawScope.drawStarSymbol(center: Offset, outerRadius: Float, color: Color) {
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


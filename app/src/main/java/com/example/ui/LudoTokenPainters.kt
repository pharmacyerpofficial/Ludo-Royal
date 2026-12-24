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
  isFinished: Boolean = false,
  isOnSafeSquare: Boolean = false,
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

  val activePromotion = if (promotedPiece != null && com.example.data.CoinEconomyCatalog.isChessPawnToken(tokenStyleId)) {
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

  // Signature visual effects for unique milestone tokens at home or safe stars
  if (isFinished || (tokenStyleId == "token_champion_aegis" && isOnSafeSquare)) {
    drawUniqueTokenEffectAura(
      center = center,
      radius = radius,
      tokenStyleId = tokenStyleId,
      pulse = pulse,
    )
  }

  when (tokenStyleId) {
    "token_chess_pawn" -> drawChessPawnPiece(center, radius, pal, isMoving)
    "token_champion_chess_pawn" -> drawChampionSmallChessPawnPiece(center, radius, pal, isMoving)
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

private fun DrawScope.drawUniqueTokenEffectAura(
  center: Offset,
  radius: Float,
  tokenStyleId: String,
  pulse: Float,
) {
  when (tokenStyleId) {
    "token_phoenix_crest" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFB300).copy(alpha = 0.56f), Color(0xFFFF5722).copy(alpha = 0.25f), Color.Transparent),
          center = center,
          radius = radius * 1.65f,
        ),
        radius = radius * 1.65f,
        center = center,
      )
      for (side in listOf(-1f, 1f)) {
        val wing = Path().apply {
          moveTo(center.x + side * radius * 0.35f, center.y + radius * 0.1f)
          quadraticTo(
            center.x + side * radius * 1.45f, center.y - radius * 0.2f,
            center.x + side * radius * 1.2f, center.y - radius * 0.95f,
          )
          quadraticTo(
            center.x + side * radius * 0.85f, center.y - radius * 0.35f,
            center.x + side * radius * 0.35f, center.y - radius * 0.2f,
          )
          close()
        }
        drawPath(wing, color = Color(0xFFFFB300).copy(alpha = 0.72f + pulse * 0.18f))
      }
    }
    "token_astral_monarch" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFE879F9).copy(alpha = 0.48f), Color(0xFF6366F1).copy(alpha = 0.22f), Color.Transparent),
          center = center,
          radius = radius * 1.62f,
        ),
        radius = radius * 1.62f,
        center = center,
      )
      drawCircle(
        color = Color(0xFFFFE066).copy(alpha = 0.75f),
        radius = radius * (1.28f + pulse * 0.08f),
        center = center,
        style = Stroke(width = radius * 0.08f),
      )
      for (i in 0 until 4) {
        val angle = (PI / 2.0) * i + pulse * 0.8
        val starPos = Offset(
          center.x + (cos(angle) * radius * 1.28f).toFloat(),
          center.y + (sin(angle) * radius * 1.28f).toFloat(),
        )
        drawCircle(color = Color.White, radius = radius * 0.12f, center = starPos)
      }
    }
    "token_obsidian_gold" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.50f), Color.Transparent),
          center = center,
          radius = radius * 1.60f,
        ),
        radius = radius * 1.60f,
        center = center,
      )
      drawCircle(
        color = Color(0xFFFFD54F).copy(alpha = 0.85f),
        radius = radius * 1.20f,
        center = center,
        style = Stroke(width = radius * 0.10f),
      )
      drawCircle(
        color = Color(0xFFFFF3B0).copy(alpha = 0.65f),
        radius = radius * 1.38f,
        center = center,
        style = Stroke(width = radius * 0.05f),
      )
    }
    "token_celestial_trident" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF38BDF8).copy(alpha = 0.52f), Color(0xFFFFD54F).copy(alpha = 0.22f), Color.Transparent),
          center = center,
          radius = radius * 1.56f,
        ),
        radius = radius * 1.56f,
        center = center,
      )
      drawCircle(
        color = Color(0xFFFFD54F).copy(alpha = 0.72f),
        radius = radius * 1.22f,
        center = center,
        style = Stroke(width = radius * 0.08f),
      )
    }
    "token_royal_crown" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.52f), Color.Transparent),
          center = center,
          radius = radius * 1.55f,
        ),
        radius = radius * 1.55f,
        center = center,
      )
      drawCircle(
        color = GoldAccent.copy(alpha = 0.80f),
        radius = radius * (1.20f + pulse * 0.08f),
        center = center,
        style = Stroke(width = radius * 0.09f),
      )
    }
    "token_champion_aegis" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFFFFD54F).copy(alpha = 0.48f), Color(0xFFEF4444).copy(alpha = 0.16f), Color.Transparent),
          center = center,
          radius = radius * 1.52f,
        ),
        radius = radius * 1.52f,
        center = center,
      )
      drawCircle(
        color = Color(0xFFFFE066).copy(alpha = 0.82f),
        radius = radius * 1.22f,
        center = center,
        style = Stroke(width = radius * 0.10f),
      )
    }
    "token_dragon_orb" -> {
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(Color(0xFF5EEAD4).copy(alpha = 0.46f), Color(0xFFFF7A2E).copy(alpha = 0.22f), Color.Transparent),
          center = center,
          radius = radius * 1.50f,
        ),
        radius = radius * 1.50f,
        center = center,
      )
    }
  }
}

internal fun DrawScope.drawClassicDiscPiece(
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

internal fun DrawScope.drawOutlinedSculptedPath(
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

internal fun DrawScope.drawChessPedestal(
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

internal fun DrawScope.drawChessPawnPiece(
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

internal fun DrawScope.drawChampionSmallChessPawnPiece(
  center: Offset,
  radius: Float,
  pal: PlayerPalette,
  isMoving: Boolean,
) {
  // Compact small chess pawn with crisp black/ivory chessboard pedestal + golden collar
  val smallR = radius * 0.84f
  val liftY = if (isMoving) -radius * 0.08f else 0f
  val pieceCenter = Offset(center.x, center.y + liftY + radius * 0.08f)
  drawCircle(
    color = Color(0xFF111827).copy(alpha = 0.88f),
    radius = radius * 0.86f,
    center = Offset(center.x, center.y + radius * 0.20f),
  )
  drawCircle(
    color = Color.White,
    radius = radius * 0.86f,
    center = Offset(center.x, center.y + radius * 0.20f),
    style = Stroke(width = (radius * 0.09f).coerceAtLeast(1.4f)),
  )
  drawChessPawnPiece(pieceCenter, smallR, pal, isMoving)
  // Tiny royal gold halo dot on top of the pawn collar to signify promotion power
  drawCircle(
    color = GoldAccent,
    radius = (smallR * 0.14f).coerceAtLeast(2f),
    center = Offset(pieceCenter.x, pieceCenter.y - smallR * 0.16f),
  )
}

internal fun DrawScope.drawChessKnightPiece(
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

internal fun DrawScope.drawChessKingPiece(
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

internal fun DrawScope.drawChessQueenPiece(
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

internal fun DrawScope.drawChessBishopPiece(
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

internal fun DrawScope.drawRoyalGemPiece(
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

internal fun DrawScope.drawStarEmblemPiece(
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

internal fun DrawScope.drawCyberNeonPiece(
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

internal fun DrawScope.drawObsidianGoldPiece(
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

internal fun DrawScope.drawCelestialLotusPiece(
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

internal fun DrawScope.drawCandySwirlPiece(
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

internal fun DrawScope.drawRoyalCrownPiece(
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

internal fun DrawScope.drawPlatinumCrestPiece(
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

internal fun DrawScope.drawDiamondPrismPiece(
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

internal fun DrawScope.drawChampionAegisPiece(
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

internal fun DrawScope.drawGoldenShieldPiece(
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

internal fun DrawScope.drawEmeraldOrbPiece(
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

internal fun DrawScope.drawPhoenixCrestPiece(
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

internal fun DrawScope.drawSamuraiHelmPiece(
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

internal fun DrawScope.drawDragonOrbPiece(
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

internal fun DrawScope.drawCyberBladePiece(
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

internal fun DrawScope.drawCelestialTridentPiece(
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

internal fun DrawScope.drawAstralMonarchPiece(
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


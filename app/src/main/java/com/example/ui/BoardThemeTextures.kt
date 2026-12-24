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

internal fun DrawScope.drawBoardThemeTexture(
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
    "board_chess" -> {
      // Alternating black & white tiles are drawn exclusively on neutral outer track cells
      // inside LudoBoardCanvas so yards, start squares, color columns, and center home stay clear.
      drawRect(
        color = Color(0xFFF59E0B).copy(alpha = 0.55f),
        topLeft = Offset(3f, 3f),
        size = Size(boardSize - 6f, boardSize - 6f),
        style = Stroke(width = (boardSize * 0.0065f).coerceAtLeast(1.8f)),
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
  if (themeId == "board_chess") {
    // Draw alternating black & white tiles ONLY on the neutral outer track squares
    // (excluding the 4 corner home yards, 4 start cells, 4 colored home columns, and center goal).
    for (r in 0 until 9) {
      for (c in 0 until 9) {
        val inCrossArm = (r in 3..5) || (c in 3..5)
        val inCenterHome = (r in 3..5) && (c in 3..5)
        val inHomeColumn = (r == 4 && c in 1..2) || (r == 4 && c in 6..7) ||
          (c == 4 && r in 1..2) || (c == 4 && r in 6..7)
        val isStart = (r == 3 && c == 1) || (r == 1 && c == 5) ||
          (r == 5 && c == 7) || (r == 7 && c == 3)
        if (inCrossArm && !inCenterHome && !inHomeColumn && !isStart) {
          val isDark = (r + c) % 2 == 1
          drawRect(
            color = if (isDark) Color(0xFF181C26) else Color.White,
            topLeft = Offset(inset + c * unit, inset + r * unit),
            size = Size(unit, unit),
          )
        } else if (inHomeColumn) {
          val colColor = when {
            r == 4 && c < 4 -> PlayerColor.RED.palette().primary
            c == 4 && r < 4 -> PlayerColor.GREEN.palette().primary
            r == 4 && c > 4 -> PlayerColor.YELLOW.palette().primary
            else -> PlayerColor.BLUE.palette().primary
          }
          drawRect(
            color = colColor,
            topLeft = Offset(inset + c * unit, inset + r * unit),
            size = Size(unit, unit),
          )
        } else if (isStart) {
          val startColor = when {
            r == 3 && c == 1 -> PlayerColor.RED.palette().primary
            r == 1 && c == 5 -> PlayerColor.GREEN.palette().primary
            r == 5 && c == 7 -> PlayerColor.YELLOW.palette().primary
            else -> PlayerColor.BLUE.palette().primary
          }
          drawRect(
            color = startColor,
            topLeft = Offset(inset + c * unit, inset + r * unit),
            size = Size(unit, unit),
          )
        }
      }
    }
  }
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
    "board_chess" -> {
      drawCircle(
        color = Color(0xFFF59E0B),
        radius = unit * 0.72f,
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

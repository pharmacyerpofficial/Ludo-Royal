package com.example.ui.theme

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.drawWithCache
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class BackdropPalette(
  val gradientColors: List<Color>,
  val topLeftGlow: Color,
  val topRightGlow: Color,
  val bottomLeftGlow: Color,
  val bottomRightGlow: Color,
  val gridTint: Color,
  val starTint: Color,
  val confettiColors: List<Color>,
)

private fun backdropPaletteForTheme(boardThemeId: String): BackdropPalette = when (boardThemeId) {
  "board_classic_wood" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF6B3215),
      Color(0xFF4F2414),
      Color(0xFF3E1C26),
      Color(0xFF5A2A10),
    ),
    topLeftGlow = Color(0xFFE53935),
    topRightGlow = Color(0xFF00B86B),
    bottomLeftGlow = Color(0xFF1E88E5),
    bottomRightGlow = Color(0xFFFFB300),
    gridTint = Color(0xFFFFDDA1),
    starTint = Color(0xFFFFCA28),
    confettiColors = listOf(
      Color(0xFFFF6E6E),
      Color(0xFF5CF2AD),
      Color(0xFFFFCA28),
      Color(0xFF6AB7FF),
    ),
  )

  "board_futuristic_neon" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF142A7A),
      Color(0xFF381478),
      Color(0xFF0D4D73),
      Color(0xFF1E135C),
    ),
    topLeftGlow = Color(0xFFFF2E93),
    topRightGlow = Color(0xFF00F5D4),
    bottomLeftGlow = Color(0xFF3B82F6),
    bottomRightGlow = Color(0xFFB5FF2B),
    gridTint = Color(0xFF00F5D4),
    starTint = Color(0xFFFF5EC4),
    confettiColors = listOf(
      Color(0xFF00F5D4),
      Color(0xFFFF2E93),
      Color(0xFFFFE600),
      Color(0xFF60A5FA),
    ),
  )

  "board_royal_marble" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF3E2257),
      Color(0xFF281D36),
      Color(0xFF1F1633),
      Color(0xFF472B4B),
    ),
    topLeftGlow = Color(0xFFE53935),
    topRightGlow = Color(0xFFFFD54F),
    bottomLeftGlow = Color(0xFF4FC3F7),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFF6E7C1),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFFFFD54F),
      Color(0xFFF6F1E7),
      Color(0xFFFF6E6E),
      Color(0xFF60B5FF),
    ),
  )

  "board_candy" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF7D2266),
      Color(0xFF4D2486),
      Color(0xFF146E6A),
      Color(0xFF8C2D52),
    ),
    topLeftGlow = Color(0xFFFF5C93),
    topRightGlow = Color(0xFF2CE8B5),
    bottomLeftGlow = Color(0xFF57B8FF),
    bottomRightGlow = Color(0xFFFFD147),
    gridTint = Color(0xFFFFC1E3),
    starTint = Color(0xFFFFE066),
    confettiColors = listOf(
      Color(0xFFFF7EB6),
      Color(0xFF64F4D0),
      Color(0xFFFFD54F),
      Color(0xFF7CC6FE),
    ),
  )

  "board_emerald" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF0C6847),
      Color(0xFF0E6473),
      Color(0xFF1D4886),
      Color(0xFF095843),
    ),
    topLeftGlow = Color(0xFFFF5252),
    topRightGlow = Color(0xFF2EE59D),
    bottomLeftGlow = Color(0xFF40A9FF),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFF9DF7D6),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFF2EE59D),
      Color(0xFFFFCA28),
      Color(0xFF60B5FF),
      Color(0xFFFF6B6B),
    ),
  )

  "board_crimson" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF6E1128),
      Color(0xFF4A0D20),
      Color(0xFF2E0B1A),
      Color(0xFF5A1025),
    ),
    topLeftGlow = Color(0xFFFF5252),
    topRightGlow = Color(0xFFFFB74D),
    bottomLeftGlow = Color(0xFFE91E63),
    bottomRightGlow = Color(0xFFFFD54F),
    gridTint = Color(0xFFFFB74D),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFFFF8A80),
      Color(0xFFFFB74D),
      Color(0xFFFFD54F),
      Color(0xFFFF80AB),
    ),
  )

  "board_ocean" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF0E4D7A),
      Color(0xFF0B3763),
      Color(0xFF0B2547),
      Color(0xFF105D7E),
    ),
    topLeftGlow = Color(0xFF4FC3F7),
    topRightGlow = Color(0xFF2EE59D),
    bottomLeftGlow = Color(0xFF29B6F6),
    bottomRightGlow = Color(0xFFFFF59D),
    gridTint = Color(0xFF81D4FA),
    starTint = Color(0xFFFFF59D),
    confettiColors = listOf(
      Color(0xFF4FC3F7),
      Color(0xFF80DEEA),
      Color(0xFF2EE59D),
      Color(0xFFFFF59D),
    ),
  )

  "board_cyber_magenta" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF4A0D5A),
      Color(0xFF2C0848),
      Color(0xFF1B0936),
      Color(0xFF3E0A4F),
    ),
    topLeftGlow = Color(0xFFFF2E93),
    topRightGlow = Color(0xFF00F5D4),
    bottomLeftGlow = Color(0xFF9B5DE5),
    bottomRightGlow = Color(0xFFFF6EC7),
    gridTint = Color(0xFFFF2E93),
    starTint = Color(0xFF00F5D4),
    confettiColors = listOf(
      Color(0xFFFF2E93),
      Color(0xFF00F5D4),
      Color(0xFFFFE600),
      Color(0xFFC084FC),
    ),
  )

  "board_plasma_violet" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF240F5E),
      Color(0xFF150942),
      Color(0xFF0B2748),
      Color(0xFF291168),
    ),
    topLeftGlow = Color(0xFFB5FF2B),
    topRightGlow = Color(0xFF8B5CF6),
    bottomLeftGlow = Color(0xFF00F5D4),
    bottomRightGlow = Color(0xFFB5FF2B),
    gridTint = Color(0xFFB5FF2B),
    starTint = Color(0xFFB5FF2B),
    confettiColors = listOf(
      Color(0xFFB5FF2B),
      Color(0xFFA78BFA),
      Color(0xFF38BDF8),
      Color(0xFFFF4081),
    ),
  )

  "board_royal_mahogany" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF4F1D11),
      Color(0xFF3B150D),
      Color(0xFF2A0F13),
      Color(0xFF48190E),
    ),
    topLeftGlow = Color(0xFFE6B566),
    topRightGlow = Color(0xFF00B86B),
    bottomLeftGlow = Color(0xFFE53935),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFE6B566),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFFE6B566),
      Color(0xFFFFCA28),
      Color(0xFFFF7043),
      Color(0xFF5CF2AD),
    ),
  )

  "board_obsidian_marble", "board_midnight" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF1A2136),
      Color(0xFF121629),
      Color(0xFF0C1029),
      Color(0xFF1B2340),
    ),
    topLeftGlow = Color(0xFFFFD54F),
    topRightGlow = Color(0xFF38BDF8),
    bottomLeftGlow = Color(0xFF818CF8),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFFFD54F),
    starTint = Color(0xFFFFCA28),
    confettiColors = listOf(
      Color(0xFFFFD54F),
      Color(0xFF60A5FA),
      Color(0xFFA78BFA),
      Color(0xFF34D399),
    ),
  )

  "board_imperial_jade" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF084C3D),
      Color(0xFF093936),
      Color(0xFF0D2E42),
      Color(0xFF0A4335),
    ),
    topLeftGlow = Color(0xFF2EE59D),
    topRightGlow = Color(0xFFFFCA28),
    bottomLeftGlow = Color(0xFF38BDF8),
    bottomRightGlow = Color(0xFFFFD54F),
    gridTint = Color(0xFF5EEAD4),
    starTint = Color(0xFFFFCA28),
    confettiColors = listOf(
      Color(0xFF2EE59D),
      Color(0xFFFFCA28),
      Color(0xFF5EEAD4),
      Color(0xFFFF8A65),
    ),
  )

  "board_conqueror_palace" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF4C1C7A),
      Color(0xFF33145E),
      Color(0xFF231048),
      Color(0xFF542080),
    ),
    topLeftGlow = Color(0xFFFFE066),
    topRightGlow = Color(0xFFD8B4FE),
    bottomLeftGlow = Color(0xFFFB7185),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFFFE066),
    starTint = Color(0xFFFFE066),
    confettiColors = listOf(
      Color(0xFFFFE066),
      Color(0xFFD8B4FE),
      Color(0xFFFB7185),
      Color(0xFF38BDF8),
    ),
  )

  "board_sunset_amber" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF9C351B),
      Color(0xFF732234),
      Color(0xFF4E1E4A),
      Color(0xFFAD4716),
    ),
    topLeftGlow = Color(0xFFFF8F00),
    topRightGlow = Color(0xFFFFD54F),
    bottomLeftGlow = Color(0xFFFF5252),
    bottomRightGlow = Color(0xFFFFAB40),
    gridTint = Color(0xFFFFE0B2),
    starTint = Color(0xFFFFCA28),
    confettiColors = listOf(
      Color(0xFFFFAB40),
      Color(0xFFFFD54F),
      Color(0xFFFF7043),
      Color(0xFFFF80AB),
    ),
  )

  "board_arctic_frost" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF155E8C),
      Color(0xFF1D74A8),
      Color(0xFF13487A),
      Color(0xFF1E7E9C),
    ),
    topLeftGlow = Color(0xFF7DD3FC),
    topRightGlow = Color(0xFFE0F7FA),
    bottomLeftGlow = Color(0xFF38BDF8),
    bottomRightGlow = Color(0xFF2EE59D),
    gridTint = Color(0xFFBAE6FD),
    starTint = Color(0xFFE0F7FA),
    confettiColors = listOf(
      Color(0xFF7DD3FC),
      Color(0xFFE0F7FA),
      Color(0xFF38BDF8),
      Color(0xFF6EE7B7),
    ),
  )

  "board_cherry_blossom" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF8C2455),
      Color(0xFF6B246D),
      Color(0xFF3E2975),
      Color(0xFF9E315D),
    ),
    topLeftGlow = Color(0xFFFF80AB),
    topRightGlow = Color(0xFFFFC1E3),
    bottomLeftGlow = Color(0xFFF472B6),
    bottomRightGlow = Color(0xFFFFD54F),
    gridTint = Color(0xFFFFD6E8),
    starTint = Color(0xFFFFB2DD),
    confettiColors = listOf(
      Color(0xFFFF80AB),
      Color(0xFFFFD6E8),
      Color(0xFFF472B6),
      Color(0xFFFFE066),
    ),
  )

  "board_galaxy_nebula" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF2D2378),
      Color(0xFF4E238A),
      Color(0xFF184D8C),
      Color(0xFF37207A),
    ),
    topLeftGlow = Color(0xFFA78BFA),
    topRightGlow = Color(0xFF38BDF8),
    bottomLeftGlow = Color(0xFFE879F9),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFC4B5FD),
    starTint = Color(0xFFFFE066),
    confettiColors = listOf(
      Color(0xFFA78BFA),
      Color(0xFF38BDF8),
      Color(0xFFE879F9),
      Color(0xFFFFD54F),
    ),
  )

  "board_jade_dragon" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF0A4D38),
      Color(0xFF0D3A2D),
      Color(0xFF092A2A),
      Color(0xFF0E543D),
    ),
    topLeftGlow = Color(0xFF5EEAD4),
    topRightGlow = Color(0xFFFFD54F),
    bottomLeftGlow = Color(0xFF2EE59D),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFF5EEAD4),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFF5EEAD4),
      Color(0xFFFFD54F),
      Color(0xFF2EE59D),
      Color(0xFFFF8A65),
    ),
  )

  "board_velvet_noir" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF2B222C),
      Color(0xFF1D1821),
      Color(0xFF141118),
      Color(0xFF2F2029),
    ),
    topLeftGlow = Color(0xFFF4A29E),
    topRightGlow = Color(0xFFFFD54F),
    bottomLeftGlow = Color(0xFFCE93D8),
    bottomRightGlow = Color(0xFFF48FB1),
    gridTint = Color(0xFFF4A29E),
    starTint = Color(0xFFF4A29E),
    confettiColors = listOf(
      Color(0xFFF4A29E),
      Color(0xFFFFD54F),
      Color(0xFFCE93D8),
      Color(0xFFE0E0E0),
    ),
  )

  "board_cyber_circuit" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF0B2452),
      Color(0xFF09193D),
      Color(0xFF0D2E5E),
      Color(0xFF081430),
    ),
    topLeftGlow = Color(0xFF38BDF8),
    topRightGlow = Color(0xFF00F5D4),
    bottomLeftGlow = Color(0xFF60A5FA),
    bottomRightGlow = Color(0xFFA78BFA),
    gridTint = Color(0xFF38BDF8),
    starTint = Color(0xFF00F5D4),
    confettiColors = listOf(
      Color(0xFF38BDF8),
      Color(0xFF00F5D4),
      Color(0xFF818CF8),
      Color(0xFFFFCA28),
    ),
  )

  "board_sakura_gold" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF6B2246),
      Color(0xFF4D1B3B),
      Color(0xFF3B1A33),
      Color(0xFF75294C),
    ),
    topLeftGlow = Color(0xFFFFB2DD),
    topRightGlow = Color(0xFFFFD54F),
    bottomLeftGlow = Color(0xFFFF80AB),
    bottomRightGlow = Color(0xFFFFE066),
    gridTint = Color(0xFFFFD6E8),
    starTint = Color(0xFFFFD54F),
    confettiColors = listOf(
      Color(0xFFFFB2DD),
      Color(0xFFFFD54F),
      Color(0xFFFF80AB),
      Color(0xFFFFF8E1),
    ),
  )

  "board_celestial_gold" -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF221A63),
      Color(0xFF17124A),
      Color(0xFF101B4D),
      Color(0xFF2B1C6E),
    ),
    topLeftGlow = Color(0xFFFFE066),
    topRightGlow = Color(0xFF60A5FA),
    bottomLeftGlow = Color(0xFFE879F9),
    bottomRightGlow = Color(0xFFFFD54F),
    gridTint = Color(0xFFFFE066),
    starTint = Color(0xFFFFE066),
    confettiColors = listOf(
      Color(0xFFFFE066),
      Color(0xFF60A5FA),
      Color(0xFFE879F9),
      Color(0xFFFFCA28),
    ),
  )

  else -> BackdropPalette(
    gradientColors = listOf(
      Color(0xFF1F57CC),
      Color(0xFF127EA6),
      Color(0xFF4F2CA3),
      Color(0xFF137D6B),
    ),
    topLeftGlow = Color(0xFFFF5252),
    topRightGlow = Color(0xFF2EE59D),
    bottomLeftGlow = Color(0xFF38BDF8),
    bottomRightGlow = Color(0xFFFFCA28),
    gridTint = Color(0xFFC9E0FF),
    starTint = Color(0xFFFFCA28),
    confettiColors = listOf(
      Color(0xFFFF5A52),
      Color(0xFF2EE59D),
      Color(0xFFFFCA28),
      Color(0xFF56B4FF),
    ),
  )
}

@Composable
fun LudoColorfulBackground(
  modifier: Modifier = Modifier,
  contentModifier: Modifier = Modifier,
  boardThemeId: String = "board_classic",
  contentAlignment: Alignment = Alignment.TopStart,
  content: @Composable BoxScope.() -> Unit,
) {
  val palette = remember(boardThemeId) { backdropPaletteForTheme(boardThemeId) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.linearGradient(
          colors = palette.gradientColors,
        ),
      ),
  ) {
    Spacer(
      modifier = Modifier
        .fillMaxSize()
        .drawWithCache {
          val w = size.width
          val h = size.height
          if (w <= 0f || h <= 0f) {
            onDrawBehind { }
          } else {
            val tlCenter = Offset(w * 0.06f, h * 0.08f)
            val tlRadius = w * 0.62f
            val tlBrush = Brush.radialGradient(
              colors = listOf(palette.topLeftGlow.copy(alpha = 0.42f), Color.Transparent),
              center = tlCenter,
              radius = tlRadius,
            )

            val trCenter = Offset(w * 0.94f, h * 0.12f)
            val trRadius = w * 0.58f
            val trBrush = Brush.radialGradient(
              colors = listOf(palette.topRightGlow.copy(alpha = 0.36f), Color.Transparent),
              center = trCenter,
              radius = trRadius,
            )

            val blCenter = Offset(w * 0.08f, h * 0.90f)
            val blRadius = w * 0.60f
            val blBrush = Brush.radialGradient(
              colors = listOf(palette.bottomLeftGlow.copy(alpha = 0.36f), Color.Transparent),
              center = blCenter,
              radius = blRadius,
            )

            val brCenter = Offset(w * 0.92f, h * 0.88f)
            val brRadius = w * 0.60f
            val brBrush = Brush.radialGradient(
              colors = listOf(palette.bottomRightGlow.copy(alpha = 0.36f), Color.Transparent),
              center = brCenter,
              radius = brRadius,
            )

            val topScrimBrush = Brush.verticalGradient(
              colors = listOf(Color(0x4A091234), Color.Transparent),
              startY = 0f,
              endY = (h * 0.22f).coerceAtLeast(140.dp.toPx()),
            )

            val cell = 64.dp.toPx()
            val diagStroke = 1.dp.toPx()
            val yardSize = 96.dp.toPx()
            val tileCorner = CornerRadius(4.dp.toPx(), 4.dp.toPx())
            val tileStroke = Stroke(width = 1.dp.toPx())
            val starSpecs = listOf(
              Offset(w * 0.16f, h * 0.24f) to 11.dp.toPx(),
              Offset(w * 0.86f, h * 0.34f) to 13.dp.toPx(),
              Offset(w * 0.12f, h * 0.56f) to 12.dp.toPx(),
              Offset(w * 0.88f, h * 0.65f) to 11.dp.toPx(),
              Offset(w * 0.50f, h * 0.14f) to 9.dp.toPx(),
              Offset(w * 0.48f, h * 0.86f) to 10.dp.toPx(),
            ).mapIndexed { idx, (pos, radius) ->
              val starColor = (if (idx % 2 == 0) palette.starTint else palette.confettiColors[idx % palette.confettiColors.size])
                .copy(alpha = 0.24f)
              buildFivePointStarPath(center = pos, outerRadius = radius, innerRadius = radius * 0.45f) to starColor
            }

            val tileSpecs = listOf(
              Triple(Offset(w * 0.78f, h * 0.07f), 14.dp.toPx(), 18f),
              Triple(Offset(w * 0.24f, h * 0.11f), 11.dp.toPx(), -22f),
              Triple(Offset(w * 0.08f, h * 0.39f), 13.dp.toPx(), 25f),
              Triple(Offset(w * 0.91f, h * 0.49f), 14.dp.toPx(), -18f),
              Triple(Offset(w * 0.22f, h * 0.79f), 12.dp.toPx(), 15f),
              Triple(Offset(w * 0.76f, h * 0.81f), 13.dp.toPx(), -24f),
            )

            val yardSpecs = listOf(
              Triple(Offset(-24.dp.toPx(), 48.dp.toPx()), palette.topLeftGlow, -14f),
              Triple(Offset(w - yardSize + 22.dp.toPx(), 78.dp.toPx()), palette.topRightGlow, 16f),
              Triple(Offset(-20.dp.toPx(), h - yardSize - 68.dp.toPx()), palette.bottomLeftGlow, 12f),
              Triple(Offset(w - yardSize + 18.dp.toPx(), h - yardSize - 44.dp.toPx()), palette.bottomRightGlow, -12f),
            )

            val gridPrimary = palette.gridTint.copy(alpha = 0.07f)
            val gridSecondary = palette.gridTint.copy(alpha = 0.06f)

            onDrawBehind {
              drawCircle(brush = tlBrush, radius = tlRadius, center = tlCenter)
              drawCircle(brush = trBrush, radius = trRadius, center = trCenter)
              drawCircle(brush = blBrush, radius = blRadius, center = blCenter)
              drawCircle(brush = brBrush, radius = brRadius, center = brCenter)

              var offsetX = -h
              while (offsetX < w + h) {
                drawLine(
                  color = gridPrimary,
                  start = Offset(offsetX, 0f),
                  end = Offset(offsetX + h, h),
                  strokeWidth = diagStroke,
                )
                drawLine(
                  color = gridSecondary,
                  start = Offset(offsetX + h, 0f),
                  end = Offset(offsetX, h),
                  strokeWidth = diagStroke,
                )
                offsetX += cell
              }

              yardSpecs.forEach { (topLeft, houseColor, deg) ->
                drawCornerLudoYard(
                  topLeft = topLeft,
                  yardSize = yardSize,
                  houseColor = houseColor,
                  rotationDeg = deg,
                )
              }

              starSpecs.forEach { (starPath, starColor) ->
                drawPath(path = starPath, color = starColor)
              }

              tileSpecs.forEachIndexed { idx, (center, tileSize, angle) ->
                val col = palette.confettiColors[idx % palette.confettiColors.size]
                rotate(degrees = angle, pivot = center) {
                  drawRoundRect(
                    color = col.copy(alpha = 0.22f),
                    topLeft = Offset(center.x - tileSize / 2f, center.y - tileSize / 2f),
                    size = Size(tileSize, tileSize),
                    cornerRadius = tileCorner,
                  )
                  drawRoundRect(
                    color = Color.White.copy(alpha = 0.18f),
                    topLeft = Offset(center.x - tileSize / 2f, center.y - tileSize / 2f),
                    size = Size(tileSize, tileSize),
                    cornerRadius = tileCorner,
                    style = tileStroke,
                  )
                }
              }

              drawRect(brush = topScrimBrush)
            }
          }
        },
    )

    Box(
      modifier = Modifier
        .fillMaxSize()
        .then(contentModifier),
      contentAlignment = contentAlignment,
      content = content,
    )
  }
}

private fun DrawScope.drawCornerLudoYard(
  topLeft: Offset,
  yardSize: Float,
  houseColor: Color,
  rotationDeg: Float,
) {
  val center = Offset(topLeft.x + yardSize / 2f, topLeft.y + yardSize / 2f)
  rotate(degrees = rotationDeg, pivot = center) {
    drawRoundRect(
      color = houseColor.copy(alpha = 0.16f),
      topLeft = topLeft,
      size = Size(yardSize, yardSize),
      cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
    )
    drawRoundRect(
      color = Color.White.copy(alpha = 0.16f),
      topLeft = topLeft,
      size = Size(yardSize, yardSize),
      cornerRadius = CornerRadius(20.dp.toPx(), 20.dp.toPx()),
      style = Stroke(width = 1.5.dp.toPx()),
    )
    val pad = yardSize * 0.29f
    val socketRadius = yardSize * 0.105f
    val offsets = listOf(
      Offset(topLeft.x + pad, topLeft.y + pad),
      Offset(topLeft.x + yardSize - pad, topLeft.y + pad),
      Offset(topLeft.x + pad, topLeft.y + yardSize - pad),
      Offset(topLeft.x + yardSize - pad, topLeft.y + yardSize - pad),
    )
    offsets.forEach { pt ->
      drawCircle(
        color = Color.White.copy(alpha = 0.18f),
        radius = socketRadius,
        center = pt,
      )
      drawCircle(
        color = houseColor.copy(alpha = 0.25f),
        radius = socketRadius * 0.62f,
        center = pt,
      )
    }
  }
}

private fun buildFivePointStarPath(
  center: Offset,
  outerRadius: Float,
  innerRadius: Float,
): Path {
  val path = Path()
  val step = PI / 5.0
  var angle = -PI / 2.0
  for (i in 0 until 10) {
    val r = if (i % 2 == 0) outerRadius else innerRadius
    val x = center.x + (cos(angle) * r).toFloat()
    val y = center.y + (sin(angle) * r).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    angle += step
  }
  path.close()
  return path
}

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
  val topColor: Color,
  val midColor: Color,
  val bottomColor: Color,
  val confettiColors: List<Color>,
)

/** Always keeps daylight sky-blue -> airy sky -> warm-cream luminosity, subtly tinted per board theme. */
private fun backdropPaletteForTheme(boardThemeId: String): BackdropPalette = when (boardThemeId) {
  "board_candy" -> BackdropPalette(
    topColor = Color(0xFF60A5FA),
    midColor = Color(0xFFFCE7F3),
    bottomColor = Color(0xFFFEF9C3),
    confettiColors = VIBGYOR_COLORS,
  )
  "board_emerald" -> BackdropPalette(
    topColor = Color(0xFF38BDF8),
    midColor = Color(0xFFDCFCE7),
    bottomColor = Color(0xFFFEF9C3),
    confettiColors = VIBGYOR_COLORS,
  )
  "board_classic_wood" -> BackdropPalette(
    topColor = Color(0xFF38BDF8),
    midColor = Color(0xFFBAE6FD),
    bottomColor = Color(0xFFFEF3C7),
    confettiColors = VIBGYOR_COLORS,
  )
  else -> BackdropPalette(
    topColor = ToyboxSkyTop,      // #38BDF8
    midColor = ToyboxSkyMid,      // #BAE6FD
    bottomColor = ToyboxSkyBottom,// #FEF9C3
    confettiColors = VIBGYOR_COLORS,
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
  val themePalette = remember(boardThemeId) { backdropPaletteForTheme(boardThemeId) }

  Box(
    modifier = modifier
      .fillMaxSize()
      .background(
        Brush.verticalGradient(
          colorStops = arrayOf(
            0.0f to themePalette.topColor,
            0.55f to themePalette.midColor,
            1.0f to themePalette.bottomColor,
          ),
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
            // Warm glowing morning sun halo in the upper right
            val sunCenter = Offset(w * 0.86f, h * 0.08f)
            val sunGlow = Brush.radialGradient(
              colors = listOf(Color(0xBBFEF08A), Color(0x44FDE047), Color.Transparent),
              center = sunCenter,
              radius = w * 0.50f,
            )

            // Soft white cartoon clouds positioned cheerfully across the sky
            val clouds = listOf(
              Triple(Offset(w * 0.14f, h * 0.11f), 58.dp.toPx(), 0.92f),
              Triple(Offset(w * 0.78f, h * 0.19f), 52.dp.toPx(), 0.88f),
              Triple(Offset(w * 0.18f, h * 0.44f), 46.dp.toPx(), 0.78f),
              Triple(Offset(w * 0.89f, h * 0.52f), 56.dp.toPx(), 0.84f),
              Triple(Offset(w * 0.12f, h * 0.78f), 62.dp.toPx(), 0.86f),
              Triple(Offset(w * 0.84f, h * 0.86f), 50.dp.toPx(), 0.80f),
            )

            // Floating golden stars with crisp white shimmer
            val goldenStars = listOf(
              Offset(w * 0.28f, h * 0.07f) to 10.dp.toPx(),
              Offset(w * 0.62f, h * 0.06f) to 8.dp.toPx(),
              Offset(w * 0.92f, h * 0.29f) to 11.dp.toPx(),
              Offset(w * 0.07f, h * 0.28f) to 9.dp.toPx(),
              Offset(w * 0.48f, h * 0.14f) to 7.dp.toPx(),
              Offset(w * 0.88f, h * 0.66f) to 10.dp.toPx(),
              Offset(w * 0.09f, h * 0.62f) to 9.dp.toPx(),
              Offset(w * 0.65f, h * 0.92f) to 11.dp.toPx(),
              Offset(w * 0.34f, h * 0.93f) to 8.dp.toPx(),
            ).map { (pt, r) ->
              buildFivePointStarPath(pt, outerRadius = r, innerRadius = r * 0.46f)
            }

            // Pastel rainbow confetti strips and dots across the margins
            val confetti = listOf(
              Triple(Offset(w * 0.06f, h * 0.16f), 14.dp.toPx(), 28f) to VibgyorLavender,
              Triple(Offset(w * 0.40f, h * 0.09f), 12.dp.toPx(), -22f) to VibgyorCyan,
              Triple(Offset(w * 0.72f, h * 0.12f), 13.dp.toPx(), 18f) to VibgyorOrange,
              Triple(Offset(w * 0.94f, h * 0.38f), 14.dp.toPx(), -30f) to VibgyorRed,
              Triple(Offset(w * 0.05f, h * 0.40f), 12.dp.toPx(), 35f) to VibgyorGreen,
              Triple(Offset(w * 0.93f, h * 0.74f), 13.dp.toPx(), 22f) to VibgyorYellow,
              Triple(Offset(w * 0.06f, h * 0.72f), 14.dp.toPx(), -18f) to VibgyorSkyBlue,
              Triple(Offset(w * 0.50f, h * 0.95f), 13.dp.toPx(), 15f) to VibgyorLavender,
              Triple(Offset(w * 0.22f, h * 0.89f), 12.dp.toPx(), -26f) to VibgyorRed,
              Triple(Offset(w * 0.80f, h * 0.94f), 12.dp.toPx(), 32f) to VibgyorGreen,
            )

            val confettiDots = listOf(
              Offset(w * 0.18f, h * 0.20f) to VibgyorYellow,
              Offset(w * 0.56f, h * 0.11f) to VibgyorRed,
              Offset(w * 0.84f, h * 0.36f) to VibgyorLavender,
              Offset(w * 0.11f, h * 0.53f) to VibgyorOrange,
              Offset(w * 0.86f, h * 0.60f) to VibgyorCyan,
              Offset(w * 0.24f, h * 0.82f) to VibgyorGreen,
              Offset(w * 0.74f, h * 0.84f) to VibgyorSkyBlue,
            )

            onDrawBehind {
              // Sunny morning glow
              drawCircle(brush = sunGlow, radius = w * 0.50f, center = sunCenter)

              // Fluffy soft white cartoon clouds
              clouds.forEach { (center, widthPx, alpha) ->
                drawCartoonCloud(center, widthPx, alpha)
              }

              // Floating golden stars with crisp white sticker rim
              goldenStars.forEach { starPath ->
                drawPath(path = starPath, color = Color.White, style = Stroke(width = 3.dp.toPx()))
                drawPath(path = starPath, color = ToyboxSunnyGoldFill)
              }

              // Cheerful pastel rainbow confetti strips
              confetti.forEach { (spec, color) ->
                val (center, len, angle) = spec
                val thickness = len * 0.44f
                rotate(degrees = angle, pivot = center) {
                  drawRoundRect(
                    color = color.copy(alpha = 0.72f),
                    topLeft = Offset(center.x - len / 2f, center.y - thickness / 2f),
                    size = Size(len, thickness),
                    cornerRadius = CornerRadius(thickness / 2f, thickness / 2f),
                  )
                }
              }

              // Confetti dots
              confettiDots.forEach { (center, color) ->
                drawCircle(color = Color.White.copy(alpha = 0.85f), radius = 5.5.dp.toPx(), center = center)
                drawCircle(color = color.copy(alpha = 0.80f), radius = 4.dp.toPx(), center = center)
              }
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

private fun DrawScope.drawCartoonCloud(
  center: Offset,
  widthPx: Float,
  alpha: Float,
) {
  val baseR = widthPx * 0.28f
  val shadowCol = Color(0xFFBAE6FD).copy(alpha = alpha * 0.55f)
  val cloudCol = Color.White.copy(alpha = alpha)

  // Soft sky shadow under cloud puff
  drawRoundRect(
    color = shadowCol,
    topLeft = Offset(center.x - widthPx * 0.50f, center.y - baseR * 0.28f + 4.dp.toPx()),
    size = Size(widthPx, baseR * 1.15f),
    cornerRadius = CornerRadius(baseR, baseR),
  )

  // Fluffy overlapping puffs
  drawCircle(cloudCol, radius = baseR * 0.92f, center = Offset(center.x - widthPx * 0.27f, center.y + baseR * 0.08f))
  drawCircle(cloudCol, radius = baseR * 1.22f, center = Offset(center.x - widthPx * 0.02f, center.y - baseR * 0.28f))
  drawCircle(cloudCol, radius = baseR * 0.96f, center = Offset(center.x + widthPx * 0.26f, center.y + baseR * 0.05f))
  drawRoundRect(
    color = cloudCol,
    topLeft = Offset(center.x - widthPx * 0.48f, center.y - baseR * 0.22f),
    size = Size(widthPx * 0.96f, baseR * 1.05f),
    cornerRadius = CornerRadius(baseR * 0.7f, baseR * 0.7f),
  )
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

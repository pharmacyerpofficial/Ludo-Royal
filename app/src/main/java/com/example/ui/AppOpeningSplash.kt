package com.example.ui

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawWithContent
import androidx.compose.ui.draw.shadow
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.game.PlayerColor
import com.example.ui.theme.OutlinedCandyText
import com.example.ui.theme.ToyboxSunnyGoldFill
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

private data class SplashParticle(
  val angleRad: Float,
  val baseDistance: Float,
  val travelDistance: Float,
  val radiusDp: Float,
  val color: Color,
  val isStar: Boolean,
  val spinSpeed: Float,
  val startDelay: Float,
)

private val SplashParticles = listOf(
  SplashParticle(0.15f, 0.14f, 0.34f, 11f, Color(0xFFFDE047), true, 160f, 0.08f),
  SplashParticle(0.75f, 0.12f, 0.38f, 9f, Color(0xFFFB7185), false, -200f, 0.10f),
  SplashParticle(1.35f, 0.13f, 0.33f, 12f, Color(0xFF4ADE80), true, 140f, 0.12f),
  SplashParticle(1.98f, 0.15f, 0.36f, 8f, Color(0xFFFFFFFF), false, 220f, 0.07f),
  SplashParticle(2.55f, 0.13f, 0.40f, 11f, Color(0xFFFBBF24), true, -180f, 0.09f),
  SplashParticle(3.22f, 0.12f, 0.35f, 9f, Color(0xFF38BDF8), false, 190f, 0.14f),
  SplashParticle(3.85f, 0.14f, 0.37f, 12f, Color(0xFFFDE047), true, -140f, 0.11f),
  SplashParticle(4.48f, 0.13f, 0.34f, 8f, Color(0xFFF472B6), false, 210f, 0.08f),
  SplashParticle(5.05f, 0.14f, 0.39f, 10f, Color(0xFF86EFAC), true, 175f, 0.13f),
  SplashParticle(5.68f, 0.12f, 0.33f, 9f, Color(0xFFFFFFFF), false, -165f, 0.10f),
)

/**
 * Playful daylight toy-box app opening animation featuring the new Ludo Royale
 * crown-and-dice emblem, spinning golden sunbeams, confetti/star burst, glossy
 * light sweep, staggered candy title, and smooth zoom-fade exit.
 *
 * Uses a single linear timeline [Animatable] so Robolectric/Compose tests with
 * auto-advance cleanly complete the animation during waitForIdle(), while real
 * devices render the full 2.1-second 60-120fps opening sequence (tap to skip).
 */
@Composable
fun AppOpeningSplash(
  onFinished: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val timeline = remember { Animatable(0f) }
  var skipped by remember { mutableStateOf(false) }

  LaunchedEffect(skipped) {
    if (skipped) {
      onFinished()
      return@LaunchedEffect
    }
    timeline.animateTo(
      targetValue = 1f,
      animationSpec = tween(durationMillis = 2150, easing = LinearEasing),
    )
    onFinished()
  }

  val t = timeline.value
  // Exit zoom-fade during the final 18% of the timeline (t in 0.82..1.0)
  val exitProgress = ((t - 0.82f) / 0.18f).coerceIn(0f, 1f)
  val easedExit = FastOutSlowInEasing.transform(exitProgress)
  val containerAlpha = 1f - easedExit
  val containerScale = 1f + easedExit * 0.10f

  // Elastic spring-like pop curve for the emblem (t in 0.0..0.38)
  val logoPop = bounceOutProgress((t / 0.36f).coerceIn(0f, 1f))
  val logoTilt = when {
    t < 0.24f -> -10f * (1f - t / 0.24f)
    t < 0.38f -> 4f * sin(((t - 0.24f) / 0.14f) * PI).toFloat()
    else -> 1.5f * sin(((t - 0.38f) / 0.62f) * PI * 2.0).toFloat()
  }
  val logoFloatDp = 5f * sin(((t * 3.0).coerceAtLeast(0.0)) * PI).toFloat()

  // Diagonal glossy shine sweep across the emblem (t in 0.30..0.64)
  val shineProgress = ((t - 0.30f) / 0.34f).coerceIn(0f, 1f)

  // Title & tagline staggered pop-in
  val titlePop = bounceOutProgress(((t - 0.18f) / 0.28f).coerceIn(0f, 1f))
  val titleAlpha = ((t - 0.18f) / 0.14f).coerceIn(0f, 1f)
  val taglineAlpha = ((t - 0.34f) / 0.16f).coerceIn(0f, 1f)
  val taglineOffsetY = (1f - FastOutSlowInEasing.transform(((t - 0.34f) / 0.20f).coerceIn(0f, 1f))) * 18f

  val sunbeamAngle = t * 52f
  val ringScale = 0.65f + FastOutSlowInEasing.transform(((t - 0.05f) / 0.55f).coerceIn(0f, 1f)) * 0.9f
  val ringAlpha = (1f - ((t - 0.05f) / 0.55f).coerceIn(0f, 1f)) * 0.55f

  Box(
    modifier = modifier
      .fillMaxSize()
      .graphicsLayer {
        alpha = containerAlpha
        scaleX = containerScale
        scaleY = containerScale
      }
      .background(
        Brush.verticalGradient(
          colors = listOf(
            Color(0xFF1A56DB),
            Color(0xFF2071F8),
            Color(0xFF38BDF8),
          ),
        ),
      )
      .clickable(
        interactionSource = remember { MutableInteractionSource() },
        indication = null,
        role = Role.Button,
        onClickLabel = "Skip intro animation",
      ) { skipped = true }
      .testTag("app_opening_splash"),
    contentAlignment = Alignment.Center,
  ) {
    // Rotating golden sunbeams, expanding ripple ring, and celebratory confetti/stars
    Canvas(modifier = Modifier.fillMaxSize()) {
      val center = Offset(size.width / 2f, size.height * 0.44f)
      val maxDim = maxOf(size.width, size.height) * 1.1f

      // Radial golden glow behind the logo
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(
            Color(0x66FEF08A),
            Color(0x22FFFFFF),
            Color.Transparent,
          ),
          center = center,
          radius = size.minDimension * 0.62f,
        ),
        radius = size.minDimension * 0.62f,
        center = center,
      )

      // Alternating translucent sunbeams
      val rayCount = 12
      val raySweep = 360f / rayCount
      rotate(degrees = sunbeamAngle, pivot = center) {
        for (i in 0 until rayCount) {
          val startAngle = i * raySweep
          val path = Path().apply {
            moveTo(center.x, center.y)
            val rad1 = Math.toRadians(startAngle.toDouble())
            val rad2 = Math.toRadians((startAngle + raySweep * 0.42f).toDouble())
            lineTo(
              center.x + (cos(rad1) * maxDim).toFloat(),
              center.y + (sin(rad1) * maxDim).toFloat(),
            )
            lineTo(
              center.x + (cos(rad2) * maxDim).toFloat(),
              center.y + (sin(rad2) * maxDim).toFloat(),
            )
            close()
          }
          drawPath(
            path = path,
            color = Color.White.copy(alpha = 0.08f),
          )
        }
      }

      // Expanding white shockwave ring when the emblem pops in
      if (ringAlpha > 0.01f) {
        drawCircle(
          color = Color.White.copy(alpha = ringAlpha),
          radius = size.minDimension * 0.34f * ringScale,
          center = center,
          style = androidx.compose.ui.graphics.drawscope.Stroke(width = (10.dp.toPx() * (1f - ringScale * 0.5f)).coerceAtLeast(2f)),
        )
      }

      // Bursting confetti dots and twinkling 4-point stars
      val baseRadius = size.minDimension
      SplashParticles.forEach { p ->
        val localT = ((t - p.startDelay) / 0.68f).coerceIn(0f, 1f)
        if (localT > 0f) {
          val eased = FastOutSlowInEasing.transform(localT)
          val dist = baseRadius * (p.baseDistance + p.travelDistance * eased)
          val px = center.x + cos(p.angleRad) * dist
          val py = center.y + sin(p.angleRad) * dist - (eased * 18.dp.toPx())
          val pAlpha = when {
            localT < 0.2f -> localT / 0.2f
            localT > 0.72f -> (1f - localT) / 0.28f
            else -> 1f
          }.coerceIn(0f, 1f)
          val pSize = p.radiusDp.dp.toPx() * (0.6f + 0.55f * sin(localT * PI).toFloat())

          rotate(degrees = p.spinSpeed * localT, pivot = Offset(px, py)) {
            if (p.isStar) {
              val starPath = Path().apply {
                moveTo(px, py - pSize)
                quadraticTo(px, py, px + pSize, py)
                quadraticTo(px, py, px, py + pSize)
                quadraticTo(px, py, px - pSize, py)
                quadraticTo(px, py, px, py - pSize)
                close()
              }
              drawPath(starPath, color = p.color.copy(alpha = pAlpha))
            } else {
              drawRoundRect(
                color = p.color.copy(alpha = pAlpha),
                topLeft = Offset(px - pSize * 0.75f, py - pSize * 0.38f),
                size = Size(pSize * 1.5f, pSize * 0.76f),
                cornerRadius = androidx.compose.ui.geometry.CornerRadius(pSize * 0.3f, pSize * 0.3f),
              )
            }
          }
        }
      }
    }

    // Center Emblem + Title Lockup
    Column(
      modifier = Modifier.padding(horizontal = 32.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.Center,
    ) {
      Box(
        modifier = Modifier
          .size(164.dp)
          .graphicsLayer {
            scaleX = logoPop
            scaleY = logoPop
            rotationZ = logoTilt
            translationY = logoFloatDp.dp.toPx()
          }
          .shadow(elevation = 22.dp, shape = RoundedCornerShape(42.dp), ambientColor = Color(0x660F172A), spotColor = Color(0x880F172A))
          .clip(RoundedCornerShape(42.dp))
          .background(Color(0xFF2071F8))
          .border(width = 5.dp, color = Color.White, shape = RoundedCornerShape(42.dp))
          .padding(4.dp)
          .clip(RoundedCornerShape(38.dp))
          .border(width = 3.dp, color = ToyboxSunnyGoldFill, shape = RoundedCornerShape(38.dp))
          .drawWithContent {
            drawContent()
            // Glossy diagonal light sweep across the emblem
            if (shineProgress in 0.01f..0.99f) {
              val bandWidth = size.width * 0.42f
              val startX = -bandWidth + (size.width + bandWidth * 2.2f) * shineProgress
              drawRect(
                brush = Brush.linearGradient(
                  colors = listOf(
                    Color.Transparent,
                    Color.White.copy(alpha = 0.45f),
                    Color.Transparent,
                  ),
                  start = Offset(startX, 0f),
                  end = Offset(startX + bandWidth, size.height),
                ),
              )
            }
          },
        contentAlignment = Alignment.Center,
      ) {
        Image(
          painter = painterResource(id = R.drawable.ic_ludo_emblem),
          contentDescription = stringResource(R.string.app_name),
          contentScale = ContentScale.Crop,
          modifier = Modifier.fillMaxSize(),
        )
      }

      Spacer(modifier = Modifier.height(22.dp))

      // Staggered 4-color pawn dots echoing the Ludo Royale crest
      Row(
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        PlayerColor.CLASSIC_COLORS.forEachIndexed { idx, color ->
          val dotT = ((t - 0.14f - idx * 0.05f) / 0.22f).coerceIn(0f, 1f)
          val dotScale = bounceOutProgress(dotT)
          val bob = if (t > 0.35f) {
            sin(((t - 0.35f) * 8.0 + idx * 0.9)).toFloat() * 3.5f
          } else {
            0f
          }
          Box(
            modifier = Modifier
              .size(14.dp)
              .graphicsLayer {
                scaleX = dotScale
                scaleY = dotScale
                translationY = bob.dp.toPx()
              }
              .clip(CircleShape)
              .background(color.palette().primary)
              .border(2.5.dp, Color.White, CircleShape),
          )
        }
      }

      Spacer(modifier = Modifier.height(14.dp))

      Box(
        modifier = Modifier.graphicsLayer {
          alpha = titleAlpha
          scaleX = titlePop.coerceAtLeast(0.01f)
          scaleY = titlePop.coerceAtLeast(0.01f)
        },
      ) {
        OutlinedCandyText(
          text = stringResource(R.string.app_name),
          fontSize = 40.sp,
          fillColor = ToyboxSunnyGoldFill,
          outlineColor = Color(0xFF0F172A),
          outlineWidthPx = 9f,
        )
      }

      Spacer(modifier = Modifier.height(8.dp))

      Text(
        text = "ROLL  •  RACE  •  RULE",
        color = Color.White,
        fontSize = 14.sp,
        fontWeight = FontWeight.ExtraBold,
        letterSpacing = 2.6.sp,
        textAlign = TextAlign.Center,
        modifier = Modifier
          .graphicsLayer {
            alpha = taglineAlpha
            translationY = taglineOffsetY.dp.toPx()
          },
      )
    }

    // Subtle tap-to-skip hint at bottom
    Text(
      text = "Tap anywhere to start",
      color = Color.White.copy(alpha = (taglineAlpha * 0.72f).coerceIn(0f, 0.72f)),
      fontSize = 12.sp,
      fontWeight = FontWeight.SemiBold,
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 36.dp),
    )
  }
}

/**
 * Elastic overshoot easing curve (0 -> ~1.12 -> 1.0) so icons and titles pop
 * with crisp toy-box energy without relying on unbounded spring loops.
 */
private fun bounceOutProgress(x: Float): Float {
  val t = x.coerceIn(0f, 1f)
  if (t == 0f || t == 1f) return t
  val c1 = 1.70158f
  val c3 = c1 + 1f
  val tm = t - 1f
  return (1f + c3 * tm * tm * tm + c1 * tm * tm).coerceAtLeast(0f)
}

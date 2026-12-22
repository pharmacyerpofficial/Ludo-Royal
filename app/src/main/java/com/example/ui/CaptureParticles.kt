package com.example.ui

import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.text.TextMeasurer
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.drawText
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import com.example.game.PlayerColor
import com.example.ui.theme.FredokaFontFamily
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin
import kotlin.random.Random

internal enum class ParticleShape {
  STAR,
  CONFETTI,
  DIAMOND,
  SPARK,
}

internal enum class ParticleTint {
  GOLD,
  ATTACKER_PRIMARY,
  ATTACKER_HIGHLIGHT,
  VICTIM_PRIMARY,
  VICTIM_HIGHLIGHT,
  MINT,
  WHITE,
}

internal data class CaptureParticle(
  val angleRad: Float,
  val speedFactor: Float,
  val sizeFactor: Float,
  val rotationDeg: Float,
  val spinDeg: Float,
  val gravityFactor: Float,
  val fadeStart: Float,
  val twinklePhase: Float,
  val shape: ParticleShape,
  val tint: ParticleTint,
)

internal fun buildCaptureParticles(
  seed: Long,
  capturedCount: Int = 1,
  isCelebration: Boolean = true,
  kind: BurstKind = if (isCelebration) BurstKind.CAPTURE else BurstKind.PENALTY,
): List<CaptureParticle> {
  val rng = Random(seed)
  if (kind == BurstKind.PENALTY || !isCelebration) {
    return List(8) { index ->
      val angle = ((2.0 * PI * index) / 8.0).toFloat() + (rng.nextFloat() - 0.5f) * 0.28f
      CaptureParticle(
        angleRad = angle,
        speedFactor = 1.05f + rng.nextFloat() * 0.75f,
        sizeFactor = 0.08f + rng.nextFloat() * 0.05f,
        rotationDeg = rng.nextFloat() * 360f,
        spinDeg = (rng.nextFloat() - 0.5f) * 240f,
        gravityFactor = 0.35f,
        fadeStart = 0.35f,
        twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
        shape = ParticleShape.SPARK,
        tint = if (index % 2 == 0) ParticleTint.VICTIM_PRIMARY else ParticleTint.VICTIM_HIGHLIGHT,
      )
    }
  }

  val isGoal = kind == BurstKind.GOAL
  val count = when {
    isGoal -> 32
    capturedCount >= 2 -> 38
    else -> 26
  }
  val celebrationTints = if (isGoal) {
    listOf(
      ParticleTint.GOLD,
      ParticleTint.MINT,
      ParticleTint.WHITE,
      ParticleTint.ATTACKER_PRIMARY,
      ParticleTint.ATTACKER_HIGHLIGHT,
      ParticleTint.GOLD,
    )
  } else {
    listOf(
      ParticleTint.GOLD,
      ParticleTint.ATTACKER_PRIMARY,
      ParticleTint.ATTACKER_HIGHLIGHT,
      ParticleTint.VICTIM_HIGHLIGHT,
      ParticleTint.MINT,
      ParticleTint.WHITE,
    )
  }
  val shapes = listOf(
    ParticleShape.STAR,
    ParticleShape.CONFETTI,
    ParticleShape.DIAMOND,
    ParticleShape.SPARK,
  )

  return List(count) { index ->
    // Even angular distribution with playful jitter so the burst reads full from every angle.
    val baseAngle = ((2.0 * PI * index) / count).toFloat()
    val angle = baseAngle + (rng.nextFloat() - 0.5f) * 0.34f
    val shape = when {
      isGoal && index % 3 == 0 -> ParticleShape.STAR
      index % 4 == 0 -> ParticleShape.STAR
      index % 4 == 1 -> ParticleShape.CONFETTI
      index % 4 == 2 -> ParticleShape.DIAMOND
      else -> shapes[rng.nextInt(shapes.size)]
    }
    val tint = if (shape == ParticleShape.STAR && index % 3 == 0) {
      ParticleTint.GOLD
    } else {
      celebrationTints[(index + rng.nextInt(2)) % celebrationTints.size]
    }
    val burstBoost = when {
      isGoal -> 1.15f
      capturedCount >= 2 -> 1.18f
      else -> 1.0f
    }
    CaptureParticle(
      angleRad = angle,
      speedFactor = (1.15f + rng.nextFloat() * 1.45f) * burstBoost,
      sizeFactor = when (shape) {
        ParticleShape.STAR -> 0.14f + rng.nextFloat() * 0.08f
        ParticleShape.CONFETTI -> 0.13f + rng.nextFloat() * 0.08f
        ParticleShape.DIAMOND -> 0.11f + rng.nextFloat() * 0.06f
        ParticleShape.SPARK -> 0.075f + rng.nextFloat() * 0.055f
      },
      rotationDeg = rng.nextFloat() * 360f,
      spinDeg = (rng.nextFloat() * 2f - 1f) * 520f,
      gravityFactor = when (shape) {
        ParticleShape.CONFETTI -> if (isGoal) 0.72f + rng.nextFloat() * 0.30f else 0.95f + rng.nextFloat() * 0.35f
        ParticleShape.STAR -> 0.25f + rng.nextFloat() * 0.22f
        ParticleShape.DIAMOND -> 0.42f + rng.nextFloat() * 0.25f
        ParticleShape.SPARK -> 0.55f + rng.nextFloat() * 0.28f
      },
      fadeStart = 0.44f + rng.nextFloat() * 0.22f,
      twinklePhase = rng.nextFloat() * (2f * PI.toFloat()),
      shape = shape,
      tint = tint,
    )
  }
}

private fun ParticleTint.resolve(
  attackerColor: PlayerColor,
  victimColor: PlayerColor,
): Color = when (this) {
  ParticleTint.GOLD -> GoldAccent
  ParticleTint.ATTACKER_PRIMARY -> attackerColor.palette().primary
  ParticleTint.ATTACKER_HIGHLIGHT -> attackerColor.palette().highlight
  ParticleTint.VICTIM_PRIMARY -> victimColor.palette().primary
  ParticleTint.VICTIM_HIGHLIGHT -> victimColor.palette().highlight
  ParticleTint.MINT -> MintSuccess
  ParticleTint.WHITE -> Color.White
}

internal fun DrawScope.drawCaptureCelebration(
  burst: CaptureBurstState,
  progress: Float,
  boardSize: Float,
  cell: Float,
  particles: List<CaptureParticle>,
  textMeasurer: TextMeasurer,
) {
  val p = progress.coerceIn(0f, 1f)
  if (p >= 1f) return

  val center = Offset(burst.x * boardSize, burst.y * boardSize)
  val attackerPal = burst.attackerColor.palette()
  val victimPal = burst.victimColor.palette()
  val isGoal = burst.kind == BurstKind.GOAL

  // 1. Impact core flash (fast crisp burst on landing)
  if (p < 0.38f) {
    val flashT = (1f - p / 0.38f).coerceIn(0f, 1f)
    val flashRadius = cell * (0.60f + (1f - flashT) * if (isGoal) 1.55f else 1.15f)
    val flashColor = when {
      isGoal -> MintSuccess
      burst.isCelebration -> GoldAccent
      else -> victimPal.highlight
    }
    drawCircle(
      brush = Brush.radialGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.95f * flashT),
          flashColor.copy(alpha = 0.68f * flashT),
          (if (isGoal) GoldAccent else attackerPal.primary).copy(alpha = 0.28f * flashT),
          Color.Transparent,
        ),
        center = center,
        radius = flashRadius,
      ),
      radius = flashRadius,
      center = center,
    )
  }

  // 2. Expanding dual shockwave rings
  val ringAlpha = (1f - p).coerceIn(0f, 1f)
  val radius = cell * (0.38f + p * when {
    isGoal -> 1.95f
    burst.isCelebration -> 1.65f
    else -> 1.15f
  })
  if (burst.isCelebration) {
    drawCircle(
      color = (if (isGoal) MintSuccess else GoldAccent).copy(alpha = ringAlpha * 0.55f),
      radius = radius * 1.24f,
      center = center,
      style = Stroke(width = cell * 0.06f),
    )
  }
  drawCircle(
    color = (if (isGoal) GoldAccent else victimPal.primary).copy(alpha = ringAlpha * 0.80f),
    radius = radius,
    center = center,
    style = Stroke(width = cell * (0.14f * (1f - p * 0.45f)).coerceAtLeast(1.5f)),
  )
  drawCircle(
    color = (if (burst.isCelebration) GoldAccent else victimPal.highlight).copy(alpha = ringAlpha * 0.90f),
    radius = radius * 0.64f,
    center = center,
    style = Stroke(width = cell * 0.075f),
  )

  // 3. Radial sunlit burst rays for captures & goal reaches
  if (burst.isCelebration && p < 0.56f) {
    val rayProgress = p / 0.56f
    val rayAlpha = (1f - rayProgress).coerceIn(0f, 1f) * 0.88f
    val rayCount = if (isGoal || burst.capturedCount >= 2) 12 else 8
    val innerR = cell * (0.28f + rayProgress * 0.65f)
    val outerR = cell * (0.72f + rayProgress * (if (isGoal) 1.50f else 1.28f))
    for (i in 0 until rayCount) {
      val rad = (2.0 * PI * i / rayCount) + PI / rayCount
      val dx = cos(rad).toFloat()
      val dy = sin(rad).toFloat()
      val rayTint = when {
        isGoal && i % 3 == 0 -> MintSuccess
        i % 2 == 0 -> GoldAccent
        else -> Color.White
      }
      drawLine(
        color = rayTint.copy(alpha = rayAlpha * (if (rayTint == Color.White) 0.85f else 1f)),
        start = Offset(center.x + dx * innerR, center.y + dy * innerR),
        end = Offset(center.x + dx * outerR, center.y + dy * outerR),
        strokeWidth = (cell * 0.075f * (1f - rayProgress * 0.5f)).coerceAtLeast(2f),
        cap = StrokeCap.Round,
      )
    }
  }

  // 4. Celebratory confetti, stars, diamonds & sparks
  val easedOut = 1f - (1f - p) * (1f - p)
  particles.forEach { particle ->
    val dist = cell * particle.speedFactor * easedOut
    val lift = when {
      isGoal -> -cell * 0.52f * easedOut
      burst.isCelebration -> -cell * 0.28f * easedOut
      else -> 0f
    }
    val gravityDrop = cell * particle.gravityFactor * p * p
    val px = center.x + cos(particle.angleRad) * dist
    val py = center.y + sin(particle.angleRad) * dist + lift + gravityDrop

    val fade = if (p <= particle.fadeStart) {
      1f
    } else {
      (1f - (p - particle.fadeStart) / (1f - particle.fadeStart)).coerceIn(0f, 1f)
    }
    val twinkle = if (particle.shape == ParticleShape.STAR) {
      0.72f + 0.28f * sin(p * 14f + particle.twinklePhase)
    } else {
      1f
    }
    val alpha = (fade * twinkle).coerceIn(0f, 1f)
    if (alpha <= 0.02f) return@forEach

    val color = particle.tint.resolve(burst.attackerColor, burst.victimColor).copy(alpha = alpha)
    val baseSize = cell * particle.sizeFactor * (1f - p * 0.25f)
    val angleDeg = particle.rotationDeg + particle.spinDeg * p

    when (particle.shape) {
      ParticleShape.STAR -> {
        rotate(degrees = angleDeg, pivot = Offset(px, py)) {
          val starPath = Path().apply {
            val outer = baseSize * 1.15f
            val inner = baseSize * 0.34f
            moveTo(px, py - outer)
            lineTo(px + inner, py - inner)
            lineTo(px + outer, py)
            lineTo(px + inner, py + inner)
            lineTo(px, py + outer)
            lineTo(px - inner, py + inner)
            lineTo(px - outer, py)
            lineTo(px - inner, py - inner)
            close()
          }
          drawPath(path = starPath, color = color)
          drawCircle(
            color = Color.White.copy(alpha = alpha * 0.85f),
            radius = baseSize * 0.24f,
            center = Offset(px, py),
          )
        }
      }
      ParticleShape.CONFETTI -> {
        rotate(degrees = angleDeg, pivot = Offset(px, py)) {
          val w = baseSize * 1.35f
          val h = baseSize * 0.62f
          drawRoundRect(
            color = color,
            topLeft = Offset(px - w / 2f, py - h / 2f),
            size = Size(w, h),
            cornerRadius = CornerRadius(h * 0.25f, h * 0.25f),
          )
        }
      }
      ParticleShape.DIAMOND -> {
        rotate(degrees = angleDeg, pivot = Offset(px, py)) {
          val d = baseSize * 0.92f
          val diamondPath = Path().apply {
            moveTo(px, py - d)
            lineTo(px + d * 0.72f, py)
            lineTo(px, py + d)
            lineTo(px - d * 0.72f, py)
            close()
          }
          drawPath(path = diamondPath, color = color)
          drawPath(
            path = diamondPath,
            color = Color.White.copy(alpha = alpha * 0.55f),
            style = Stroke(width = (cell * 0.02f).coerceAtLeast(1f)),
          )
        }
      }
      ParticleShape.SPARK -> {
        drawCircle(
          color = color,
          radius = baseSize,
          center = Offset(px, py),
        )
        drawCircle(
          color = Color.White.copy(alpha = alpha * 0.75f),
          radius = baseSize * 0.42f,
          center = Offset(px, py),
        )
      }
    }
  }

  // 5. Floating celebratory callout badge rising above the target square
  if (burst.isCelebration && p < 0.92f) {
    val label = when {
      isGoal -> "GOAL!"
      burst.capturedCount >= 2 -> "+${burst.capturedCount}x!"
      else -> "CAPTURED!"
    }
    val popScale = when {
      p < 0.16f -> 0.55f + (p / 0.16f) * 0.58f
      p < 0.30f -> 1.13f - ((p - 0.16f) / 0.14f) * 0.13f
      else -> 1f
    }
    val textAlpha = when {
      p < 0.62f -> 1f
      else -> (1f - (p - 0.62f) / 0.30f).coerceIn(0f, 1f)
    }
    val riseY = center.y - cell * (0.68f + easedOut * 0.95f)
    val textStyle = TextStyle(
      fontFamily = FredokaFontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = ((cell * 0.30f).coerceIn(11f, 20f) * popScale).sp,
      letterSpacing = 0.4.sp,
    )
    val measured = textMeasurer.measure(text = label, style = textStyle)
    val badgeX = (center.x - measured.size.width / 2f).coerceIn(cell * 0.15f, boardSize - measured.size.width - cell * 0.15f)
    val badgeY = (riseY - measured.size.height / 2f).coerceIn(cell * 0.12f, boardSize - measured.size.height - cell * 0.12f)
    val padX = cell * 0.18f
    val padY = cell * 0.08f
    val badgeBg = if (isGoal) Color(0xFF0A3D28) else attackerPal.deep
    val badgeBorder = if (isGoal) MintSuccess else GoldAccent
    drawRoundRect(
      color = badgeBg.copy(alpha = 0.90f * textAlpha),
      topLeft = Offset(badgeX - padX, badgeY - padY),
      size = Size(measured.size.width + padX * 2f, measured.size.height + padY * 2f),
      cornerRadius = CornerRadius(cell * 0.30f, cell * 0.30f),
    )
    drawRoundRect(
      color = badgeBorder.copy(alpha = 0.96f * textAlpha),
      topLeft = Offset(badgeX - padX, badgeY - padY),
      size = Size(measured.size.width + padX * 2f, measured.size.height + padY * 2f),
      cornerRadius = CornerRadius(cell * 0.30f, cell * 0.30f),
      style = Stroke(width = (cell * 0.045f).coerceAtLeast(1.5f)),
    )
    drawText(
      textLayoutResult = measured,
      color = (if (isGoal) Color(0xFF9BFFCE) else GoldAccent).copy(alpha = textAlpha),
      topLeft = Offset(badgeX, badgeY),
    )
  }
}

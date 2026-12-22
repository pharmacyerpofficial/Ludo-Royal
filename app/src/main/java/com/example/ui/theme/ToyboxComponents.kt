package com.example.ui.theme

import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateDpAsState
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.spring
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.RowScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Icon
import androidx.compose.material3.Text
import androidx.compose.material3.ripple
import androidx.compose.runtime.Composable
import androidx.compose.runtime.compositionLocalOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.draw.scale
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.game.PlayerColor
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.min
import kotlin.math.sin

/**
 * App-wide UI bubble-pop sound trigger (native synthesized equivalent of Web Audio pop).
 */
val LocalUiBubblePop = compositionLocalOf<() -> Unit> { {} }

/**
 * Collectible rarity tiers used by the Royal Shop 2-column grid.
 */
enum class ToyboxRarity(
  val label: String,
  val borderColor: Color,
  val glowColor: Color,
  val lipColor: Color,
) {
  COMMON(
    label = "COMMON",
    borderColor = VibgyorGreen,
    glowColor = Color(0x444ADE80),
    lipColor = Color(0xFF16A34A),
  ),
  RARE(
    label = "RARE",
    borderColor = VibgyorSkyBlue,
    glowColor = Color(0x4860A5FA),
    lipColor = Color(0xFF2563EB),
  ),
  EPIC(
    label = "EPIC",
    borderColor = VibgyorLavender,
    glowColor = Color(0x4AC084FC),
    lipColor = Color(0xFF9333EA),
  ),
  LEGENDARY(
    label = "LEGENDARY",
    borderColor = ToyboxSunnyGold,
    glowColor = Color(0x52FACC15),
    lipColor = ToyboxSunnyGoldLip,
  ),
}

fun rarityForCosmetic(
  cost: Int,
  questHint: String? = null,
  rankRewardId: String? = null,
): ToyboxRarity = when {
  rankRewardId != null || cost >= 1000 -> ToyboxRarity.LEGENDARY
  questHint != null || cost >= 500 -> ToyboxRarity.EPIC
  cost > 0 -> ToyboxRarity.RARE
  else -> ToyboxRarity.COMMON
}

/**
 * Darkens a base color deterministically to produce chunky 3D button bottom lips.
 */
fun darkenColor(color: Color, factor: Float = 0.72f): Color = Color(
  red = (color.red * factor).coerceIn(0f, 1f),
  green = (color.green * factor).coerceIn(0f, 1f),
  blue = (color.blue * factor).coerceIn(0f, 1f),
  alpha = color.alpha,
)

/**
 * Crisp white candy-gloss text with a dark outline stroke so button labels pop effortlessly in daylight.
 */
@Composable
fun OutlinedCandyText(
  text: String,
  modifier: Modifier = Modifier,
  fontSize: TextUnit = 16.sp,
  fontFamily: FontFamily = Baloo2FontFamily,
  fontWeight: FontWeight = FontWeight.ExtraBold,
  fillColor: Color = Color.White,
  outlineColor: Color = Color(0xCC1E293B),
  outlineWidthPx: Float = 5f,
  maxLines: Int = 1,
  textAlign: TextAlign = TextAlign.Center,
) {
  Box(modifier = modifier, contentAlignment = Alignment.Center) {
    Text(
      text = text,
      style = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        color = outlineColor,
        drawStyle = Stroke(
          width = outlineWidthPx,
          join = StrokeJoin.Round,
          cap = StrokeCap.Round,
        ),
        textAlign = textAlign,
      ),
      maxLines = maxLines,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
    Text(
      text = text,
      style = TextStyle(
        fontFamily = fontFamily,
        fontWeight = fontWeight,
        fontSize = fontSize,
        color = fillColor,
        textAlign = textAlign,
      ),
      maxLines = maxLines,
      softWrap = false,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Glossy Pure White / Vanilla Cream toy-box container with thick Sunny Gold (5.dp solid #F59E0B)
 * outer border, soft golden drop shadow (0 8.dp 0 rgba(217,119,6,0.25)), and playful 3D crown & die accents!
 */
@Composable
fun SunnyGoldToyFrame(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 32.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(modifier = modifier.padding(top = 14.dp, bottom = 10.dp)) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .drawBehind {
          val r = cornerRadius.toPx()
          // Soft warm amber drop shadow: 0 8px 0 rgba(217, 119, 6, 0.25)
          drawRoundRect(
            color = ToyboxAmberDropShadow,
            topLeft = Offset(0f, 8.dp.toPx()),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(r, r),
          )
        }
        .clip(shape)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(ToyboxPuffyWhite, ToyboxVanillaCream),
          ),
          shape = shape,
        )
        .border(width = 5.dp, color = ToyboxSunnyGold, shape = shape)
        .drawBehind {
          // Glossy white inner rim sheen along top edge
          drawLine(
            color = Color.White,
            start = Offset(cornerRadius.toPx() * 0.7f, 7.dp.toPx()),
            end = Offset(size.width - cornerRadius.toPx() * 0.7f, 7.dp.toPx()),
            strokeWidth = 3.dp.toPx(),
            cap = StrokeCap.Round,
          )
        }
        .padding(contentPadding),
      content = content,
    )

    // Playful 3D Crown perched on top-left corner
    ToyCrownCornerAccent(
      modifier = Modifier
        .size(40.dp)
        .align(Alignment.TopStart)
        .offset(x = (-6).dp, y = (-18).dp),
    )

    // Playful 3D Sunny Coral Die perched on top-right corner
    ToyDiceCornerAccent(
      modifier = Modifier
        .size(36.dp)
        .align(Alignment.TopEnd)
        .offset(x = 5.dp, y = (-14).dp),
    )
  }
}

@Composable
private fun ToyCrownCornerAccent(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    rotate(degrees = -16f, pivot = Offset(w * 0.5f, h * 0.55f)) {
      val crown = Path().apply {
        moveTo(w * 0.14f, h * 0.78f)
        lineTo(w * 0.10f, h * 0.30f)
        lineTo(w * 0.34f, h * 0.50f)
        lineTo(w * 0.50f, h * 0.16f)
        lineTo(w * 0.66f, h * 0.50f)
        lineTo(w * 0.90f, h * 0.30f)
        lineTo(w * 0.86f, h * 0.78f)
        close()
      }
      drawPath(crown, color = Color.White, style = Stroke(width = w * 0.17f, join = StrokeJoin.Round, cap = StrokeCap.Round))
      drawPath(
        crown,
        brush = Brush.verticalGradient(listOf(Color(0xFFFEF08A), VibgyorYellow, VibgyorOrange)),
      )
      drawPath(crown, color = ToyboxSunnyGoldLip, style = Stroke(width = w * 0.06f, join = StrokeJoin.Round))
      drawCircle(VibgyorRed, w * 0.08f, Offset(w * 0.50f, h * 0.60f))
      drawCircle(VibgyorCyan, w * 0.06f, Offset(w * 0.28f, h * 0.62f))
      drawCircle(VibgyorGreen, w * 0.06f, Offset(w * 0.72f, h * 0.62f))
    }
  }
}

@Composable
private fun ToyDiceCornerAccent(modifier: Modifier = Modifier) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    rotate(degrees = 15f, pivot = Offset(w * 0.5f, h * 0.5f)) {
      val s = w * 0.72f
      val left = (w - s) / 2f
      val top = (h - s) / 2f
      val cr = CornerRadius(s * 0.26f, s * 0.26f)
      drawRoundRect(
        color = Color.White,
        topLeft = Offset(left - 2.5.dp.toPx(), top - 2.5.dp.toPx()),
        size = Size(s + 5.dp.toPx(), s + 5.dp.toPx()),
        cornerRadius = CornerRadius(s * 0.34f, s * 0.34f),
      )
      drawRoundRect(
        brush = Brush.verticalGradient(listOf(Color(0xFFFCA5A5), VibgyorRed)),
        topLeft = Offset(left, top),
        size = Size(s, s),
        cornerRadius = cr,
      )
      drawRoundRect(
        color = Color.White.copy(alpha = 0.45f),
        topLeft = Offset(left + 2.dp.toPx(), top + 2.dp.toPx()),
        size = Size(s - 4.dp.toPx(), s * 0.35f),
        cornerRadius = CornerRadius(s * 0.2f, s * 0.2f),
      )
      val pipR = s * 0.105f
      val off = s * 0.22f
      val cx = w / 2f
      val cy = h / 2f
      drawCircle(Color.White, pipR, Offset(cx - off, cy - off))
      drawCircle(Color.White, pipR, Offset(cx + off, cy - off))
      drawCircle(Color.White, pipR, Offset(cx, cy))
      drawCircle(Color.White, pipR, Offset(cx - off, cy + off))
      drawCircle(Color.White, pipR, Offset(cx + off, cy + off))
    }
  }
}

/**
 * Glossy Pure White / Vanilla Cream panel with thick Sunny Gold (default 4.dp-5.dp) border
 * and soft warm amber drop shadow (zero dark navy/purple!).
 */
@Composable
fun ToyboxPanel(
  modifier: Modifier = Modifier,
  cornerRadius: Dp = 24.dp,
  borderWidth: Dp = 4.dp,
  borderColor: Color = ToyboxSunnyGold,
  topColor: Color = ToyboxPuffyWhite,
  bottomColor: Color = ToyboxVanillaCream,
  shadowColor: Color = ToyboxAmberDropShadow,
  shadowDepth: Dp = 8.dp,
  contentPadding: PaddingValues = PaddingValues(16.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val shape = RoundedCornerShape(cornerRadius)
  Box(
    modifier = modifier
      .padding(bottom = shadowDepth)
      .drawBehind {
        val r = cornerRadius.toPx()
        val depth = shadowDepth.toPx()
        drawRoundRect(
          color = shadowColor,
          topLeft = Offset(0f, depth),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
      }
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(colors = listOf(topColor, bottomColor)),
        shape = shape,
      )
      .border(width = borderWidth, color = borderColor, shape = shape)
      .drawBehind {
        val inset = borderWidth.toPx() + 1.5.dp.toPx()
        drawLine(
          color = Color.White.copy(alpha = 0.80f),
          start = Offset(cornerRadius.toPx() * 0.55f, inset),
          end = Offset(size.width - cornerRadius.toPx() * 0.55f, inset),
          strokeWidth = 2.5.dp.toPx(),
          cap = StrokeCap.Round,
        )
      }
      .padding(contentPadding),
    content = content,
  )
}

/**
 * Left-to-Right Expanding VIBGYOR Rainbow Tile with INCREASING VISUAL QUANTITY from left to right!
 * - Left items (Lavender/Blue): compact 3.dp-4.dp lip, 1 decorative star/pip.
 * - Middle items (Cyan/Green): medium 5.dp-6.dp lip, 2 sparkles.
 * - Right items (Yellow/Orange/Cherry Red): tall high-energy 7.dp-9.dp 3D lip, 3 sparkles + mini crown badge!
 */
@Composable
fun VibgyorEscalatingTile(
  stepIndex: Int,
  stepCount: Int,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  cornerRadius: Dp = 20.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 4.dp, vertical = 7.dp),
  content: @Composable BoxScope.(tintColor: Color, inkColor: Color) -> Unit,
) {
  val bubblePop = LocalUiBubblePop.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()

  val t = if (stepCount <= 1) 1f else stepIndex.coerceIn(0, stepCount - 1).toFloat() / (stepCount - 1).toFloat()
  val rainbowFace = vibgyorColorAt(stepIndex, stepCount)
  val lipDepth = (3.5f + 5.5f * t).dp // Smoothly escalates 3.5.dp -> 9.dp left-to-right!
  val minHeight = (64f + 16f * t).dp   // Escalating height & visual weight left-to-right!
  val lipColor = darkenColor(rainbowFace, 0.68f)
  val starCount = when {
    t >= 0.85f -> 3
    t >= 0.45f -> 2
    else -> 1
  }
  val showCrown = t >= 0.85f

  // Squash-and-bounce press animation!
  val pressOffset by animateDpAsState(
    targetValue = if (isPressed && enabled) (lipDepth * 0.65f) else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "vibgyorPress",
  )
  val squashX by animateFloatAsState(
    targetValue = if (isPressed && enabled) 1.05f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "vibgyorSquashX",
  )
  val squashY by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.91f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "vibgyorSquashY",
  )

  val inkColor = vibgyorInkFor(rainbowFace)
  val borderCol = if (selected) ToyboxSunnyGold else Color.White
  val borderW = if (selected) 3.5.dp else 2.5.dp
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = squashX
        scaleY = squashY
      }
      .padding(top = if (showCrown) 8.dp else 2.dp),
  ) {
    Box(
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = minHeight + lipDepth)
        .padding(bottom = lipDepth)
        .drawBehind {
          val r = cornerRadius.toPx()
          val depth = lipDepth.toPx()
          // Soft warm shadow
          drawRoundRect(
            color = ToyboxAmberDropShadow,
            topLeft = Offset(0f, depth + 2.dp.toPx()),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(r, r),
          )
          // Escalating 3D lip (3.5.dp left -> 9.dp right)
          drawRoundRect(
            color = lipColor,
            topLeft = Offset(0f, depth),
            size = Size(size.width, size.height),
            cornerRadius = CornerRadius(r, r),
          )
        }
        .offset(y = pressOffset)
        .clip(shape)
        .background(
          brush = Brush.verticalGradient(
            colors = listOf(rainbowFace, darkenColor(rainbowFace, 0.90f)),
          ),
          shape = shape,
        )
        .border(width = borderW, color = borderCol, shape = shape)
        .drawBehind {
          // Glossy white top specular highlight
          drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(4.dp.toPx(), 3.dp.toPx()),
            size = Size(
              width = (size.width - 8.dp.toPx()).coerceAtLeast(0f),
              height = (size.height * 0.34f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(cornerRadius.toPx() * 0.7f, cornerRadius.toPx() * 0.7f),
          )
          // Escalating star pips drawn at the top edge
          drawEscalatingStars(starCount = starCount, active = selected)
        }
        .semantics { role = Role.Button }
        .clickable(
          enabled = enabled,
          interactionSource = interactionSource,
          indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.45f)),
          onClick = {
            bubblePop()
            onClick()
          },
        )
        .padding(contentPadding),
      contentAlignment = Alignment.Center,
    ) {
      content(rainbowFace, inkColor)
    }

    // Extra mini crown badge on the rightmost highest-energy rainbow tile!
    if (showCrown) {
      Canvas(
        modifier = Modifier
          .size(22.dp)
          .align(Alignment.TopEnd)
          .offset(x = 2.dp, y = (-10).dp),
      ) {
        val w = size.width
        val h = size.height
        val crown = Path().apply {
          moveTo(w * 0.14f, h * 0.80f)
          lineTo(w * 0.10f, h * 0.28f)
          lineTo(w * 0.36f, h * 0.50f)
          lineTo(w * 0.50f, h * 0.12f)
          lineTo(w * 0.64f, h * 0.50f)
          lineTo(w * 0.90f, h * 0.28f)
          lineTo(w * 0.86f, h * 0.80f)
          close()
        }
        drawPath(crown, Color.White, style = Stroke(w * 0.18f, join = StrokeJoin.Round))
        drawPath(crown, ToyboxSunnyGoldFill)
        drawPath(crown, ToyboxSunnyGoldLip, style = Stroke(w * 0.06f, join = StrokeJoin.Round))
      }
    }
  }
}

private fun DrawScope.drawEscalatingStars(starCount: Int, active: Boolean) {
  val starR = if (active) 3.8.dp.toPx() else 3.dp.toPx()
  val y = 8.dp.toPx()
  val positions = when (starCount) {
    1 -> listOf(size.width * 0.18f)
    2 -> listOf(size.width * 0.18f, size.width * 0.82f)
    else -> listOf(size.width * 0.16f, size.width * 0.50f, size.width * 0.84f)
  }
  positions.forEach { cx ->
    val p = buildMiniStarPath(Offset(cx, y), starR, starR * 0.45f)
    drawPath(p, color = Color.White.copy(alpha = if (active) 0.96f else 0.78f))
  }
}

private fun buildMiniStarPath(center: Offset, outerR: Float, innerR: Float): Path {
  val path = Path()
  val step = PI / 5.0
  var angle = -PI / 2.0
  for (i in 0 until 10) {
    val r = if (i % 2 == 0) outerR else innerR
    val x = center.x + (cos(angle) * r).toFloat()
    val y = center.y + (sin(angle) * r).toFloat()
    if (i == 0) path.moveTo(x, y) else path.lineTo(x, y)
    angle += step
  }
  path.close()
  return path
}

/**
 * Glossy segmented VIBGYOR rainbow progress bar (Lavender -> Sky -> Cyan -> Green -> Yellow -> Orange -> Red).
 */
@Composable
fun VibgyorProgressBar(
  progress: Float,
  modifier: Modifier = Modifier,
  height: Dp = 14.dp,
  segments: Int = 7,
) {
  val clamped = progress.coerceIn(0f, 1f)
  val filledCount = (clamped * segments).toInt().coerceIn(0, segments)
  Row(
    modifier = modifier
      .fillMaxWidth()
      .clip(RoundedCornerShape(height))
      .background(Color(0xFFF1F5F9))
      .border(2.dp, Color.White, RoundedCornerShape(height))
      .padding(2.dp),
    horizontalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    repeat(segments) { idx ->
      val color = vibgyorColorAt(idx, segments)
      val active = idx < filledCount
      Box(
        modifier = Modifier
          .weight(1f)
          .heightIn(min = height - 4.dp)
          .clip(RoundedCornerShape(height))
          .background(if (active) color else Color(0xFFE2E8F0)),
      )
    }
  }
}

/**
 * Puffy glossy white/ice-blue squircle tile (22.dp radius, 6.dp bright silver/gold bottom lip,
 * inner top white shine, squash-and-bounce press, and bubble-pop sound on tap).
 */
@Composable
fun PuffySquircleTile(
  selected: Boolean = false,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  accentColor: Color = ToyboxSunnyGold,
  cornerRadius: Dp = 22.dp,
  lipDepth: Dp = 6.dp,
  minHeight: Dp = 64.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 8.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val bubblePop = LocalUiBubblePop.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressOffset by animateDpAsState(
    targetValue = if (isPressed && enabled) 4.dp else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "puffyTilePress",
  )
  val squashX by animateFloatAsState(
    targetValue = if (isPressed && enabled) 1.04f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "puffySquashX",
  )
  val squashY by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.92f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "puffySquashY",
  )

  val topFace = if (selected) Color(0xFFFFFBEB) else ToyboxPuffyWhite
  val bottomFace = if (selected) Color(0xFFFEF08A) else ToyboxPuffyIceBlue
  val lipCol = if (selected) ToyboxSunnyGoldLip else ToyboxPuffyLip
  val borderCol = if (selected) ToyboxSunnyGold else Color.White
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = squashX
        scaleY = squashY
      }
      .heightIn(min = minHeight + lipDepth)
      .padding(bottom = lipDepth)
      .drawBehind {
        val r = cornerRadius.toPx()
        val depth = lipDepth.toPx()
        drawRoundRect(
          color = ToyboxAmberDropShadow,
          topLeft = Offset(0f, depth + 2.dp.toPx()),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
          color = lipCol,
          topLeft = Offset(0f, depth),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
      }
      .offset(y = pressOffset)
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(colors = listOf(topFace, bottomFace)),
        shape = shape,
      )
      .border(width = if (selected) 3.dp else 2.5.dp, color = borderCol, shape = shape)
      .drawBehind {
        drawRoundRect(
          color = Color.White.copy(alpha = 0.80f),
          topLeft = Offset(4.dp.toPx(), 3.dp.toPx()),
          size = Size(
            width = (size.width - 8.dp.toPx()).coerceAtLeast(0f),
            height = (size.height * 0.34f).coerceAtLeast(0f),
          ),
          cornerRadius = CornerRadius(cornerRadius.toPx() * 0.75f, cornerRadius.toPx() * 0.75f),
        )
      }
      .semantics { role = Role.Button }
      .clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = accentColor.copy(alpha = 0.32f)),
        onClick = {
          bubblePop()
          onClick()
        },
      )
      .padding(contentPadding),
    contentAlignment = Alignment.Center,
    content = content,
  )
}

/**
 * Thick white sticker-outlined badge container with soft warm shadow for icons, trophies, coins & pawns.
 */
@Composable
fun StickerIconBadge(
  accentColor: Color,
  modifier: Modifier = Modifier,
  size: Dp = 44.dp,
  content: @Composable BoxScope.() -> Unit,
) {
  Box(
    modifier = modifier
      .size(size)
      .drawBehind {
        drawCircle(
          color = ToyboxAmberDropShadow,
          radius = this.size.minDimension * 0.50f,
          center = Offset(this.size.width / 2f, this.size.height / 2f + 3.dp.toPx()),
        )
      }
      .clip(CircleShape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(accentColor, darkenColor(accentColor, 0.82f)),
        ),
        shape = CircleShape,
      )
      .border(width = 3.dp, color = Color.White, shape = CircleShape)
      .drawBehind {
        drawOval(
          color = Color.White.copy(alpha = 0.42f),
          topLeft = Offset(this.size.width * 0.22f, this.size.height * 0.14f),
          size = Size(this.size.width * 0.56f, this.size.height * 0.24f),
        )
      },
    contentAlignment = Alignment.Center,
    content = content,
  )
}

/**
 * Original thick-outlined cartoon vector illustrations for the 4 main Ludo modes.
 */
@Composable
fun CartoonModeIllustration(
  modeKey: String,
  modifier: Modifier = Modifier.size(34.dp),
) {
  Canvas(modifier = modifier) {
    val w = size.width
    val h = size.height
    val ink = ToyboxStickerInk
    val strokeW = w * 0.085f
    val outline = Stroke(width = strokeW, cap = StrokeCap.Round, join = StrokeJoin.Round)

    when (modeKey) {
      "BOTS" -> {
        drawLine(ink, Offset(w * 0.5f, h * 0.14f), Offset(w * 0.5f, h * 0.28f), strokeW, StrokeCap.Round)
        drawCircle(Color.White, w * 0.11f, Offset(w * 0.5f, h * 0.12f))
        drawCircle(VibgyorRed, w * 0.085f, Offset(w * 0.5f, h * 0.12f))
        drawCircle(ink, w * 0.085f, Offset(w * 0.5f, h * 0.12f), style = Stroke(w * 0.055f))
        drawRoundRect(
          color = Color.White,
          topLeft = Offset(w * 0.12f, h * 0.24f),
          size = Size(w * 0.76f, h * 0.62f),
          cornerRadius = CornerRadius(w * 0.22f, w * 0.22f),
        )
        drawRoundRect(
          brush = Brush.verticalGradient(listOf(Color(0xFFE0F2FE), Color(0xFF7DD3FC))),
          topLeft = Offset(w * 0.16f, h * 0.28f),
          size = Size(w * 0.68f, h * 0.54f),
          cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
        )
        drawRoundRect(
          color = ink,
          topLeft = Offset(w * 0.16f, h * 0.28f),
          size = Size(w * 0.68f, h * 0.54f),
          cornerRadius = CornerRadius(w * 0.18f, w * 0.18f),
          style = outline,
        )
        drawRoundRect(
          color = Color(0xFF334155),
          topLeft = Offset(w * 0.26f, h * 0.42f),
          size = Size(w * 0.48f, h * 0.22f),
          cornerRadius = CornerRadius(w * 0.10f, w * 0.10f),
        )
        drawCircle(VibgyorGreen, w * 0.068f, Offset(w * 0.39f, h * 0.53f))
        drawCircle(VibgyorGreen, w * 0.068f, Offset(w * 0.61f, h * 0.53f))
        drawLine(ink, Offset(w * 0.39f, h * 0.72f), Offset(w * 0.61f, h * 0.72f), w * 0.06f, StrokeCap.Round)
      }
      "PASS_AND_PLAY" -> {
        listOf(
          Triple(w * 0.34f, VibgyorRed, Color(0xFFFCA5A5)),
          Triple(w * 0.66f, VibgyorGreen, Color(0xFFBBF7D0)),
        ).forEach { (cx, bodyCol, hiCol) ->
          val body = Path().apply {
            moveTo(cx - w * 0.19f, h * 0.84f)
            lineTo(cx - w * 0.09f, h * 0.44f)
            lineTo(cx + w * 0.09f, h * 0.44f)
            lineTo(cx + w * 0.19f, h * 0.84f)
            close()
          }
          drawPath(body, Color.White, style = Stroke(w * 0.14f, join = StrokeJoin.Round))
          drawPath(body, bodyCol)
          drawPath(body, ink, style = outline)
          drawCircle(Color.White, w * 0.17f, Offset(cx, h * 0.32f))
          drawCircle(brush = Brush.radialGradient(listOf(hiCol, bodyCol), center = Offset(cx - w * 0.04f, h * 0.27f), radius = w * 0.22f), radius = w * 0.135f, center = Offset(cx, h * 0.32f))
          drawCircle(ink, w * 0.135f, Offset(cx, h * 0.32f), style = outline)
        }
      }
      "ONLINE" -> {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.36f
        drawCircle(Color.White, r + w * 0.06f, Offset(cx, cy))
        drawCircle(
          brush = Brush.radialGradient(listOf(Color(0xFFBAE6FD), VibgyorSkyBlue), center = Offset(cx - r * 0.3f, cy - r * 0.3f), radius = r * 1.4f),
          radius = r,
          center = Offset(cx, cy),
        )
        drawOval(VibgyorGreen, Offset(cx - r * 0.65f, cy - r * 0.45f), Size(r * 0.72f, r * 0.52f))
        drawOval(VibgyorGreen, Offset(cx + r * 0.05f, cy + r * 0.02f), Size(r * 0.60f, r * 0.55f))
        drawCircle(ink, r, Offset(cx, cy), style = outline)
        drawOval(Color.White.copy(alpha = 0.72f), Offset(cx - r * 0.48f, cy - r * 0.66f), Size(r * 0.42f, r * 0.20f))
      }
      else -> {
        val cx = w * 0.5f
        val cy = h * 0.5f
        val r = w * 0.36f
        drawCircle(Color.White, r + w * 0.06f, Offset(cx, cy))
        drawCircle(
          brush = Brush.verticalGradient(listOf(Color(0xFFE9D5FF), VibgyorLavender)),
          radius = r,
          center = Offset(cx, cy),
        )
        drawCircle(ink, r, Offset(cx, cy), style = outline)
        val bt = Path().apply {
          moveTo(cx - w * 0.11f, cy - h * 0.11f)
          lineTo(cx + w * 0.12f, cy + h * 0.11f)
          lineTo(cx, cy + h * 0.23f)
          lineTo(cx, cy - h * 0.23f)
          lineTo(cx + w * 0.12f, cy - h * 0.11f)
          lineTo(cx - w * 0.11f, cy + h * 0.11f)
        }
        drawPath(bt, Color.White, style = Stroke(width = w * 0.085f, cap = StrokeCap.Round, join = StrokeJoin.Round))
      }
    }
  }
}

/**
 * Glossy juicy candy action button featuring:
 * - Chunky darker 3D bottom lip (default 8.dp)
 * - Crisp white top specular highlight band
 * - Squash-and-bounce spring press animation (scaleX widens, scaleY squashes)
 * - Bubble-pop sound trigger on tap
 * - Minimum 48.dp touch target
 */
@Composable
fun ToyboxButton(
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  faceColor: Color = VibgyorOrange,
  lipColor: Color = darkenColor(faceColor, 0.72f),
  borderColor: Color = Color.White,
  contentColor: Color = Color.White,
  cornerRadius: Dp = 22.dp,
  lipDepth: Dp = 8.dp,
  minHeight: Dp = 50.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 16.dp, vertical = 10.dp),
  content: @Composable RowScope.() -> Unit,
) {
  val bubblePop = LocalUiBubblePop.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressOffset by animateDpAsState(
    targetValue = if (isPressed && enabled) (lipDepth * 0.62f) else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "candyBtnPress",
  )
  val squashX by animateFloatAsState(
    targetValue = if (isPressed && enabled) 1.045f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "candyBtnSquashX",
  )
  val squashY by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.91f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "candyBtnSquashY",
  )

  val resolvedFace = if (enabled) faceColor else Color(0xFFCBD5E1)
  val resolvedLip = if (enabled) lipColor else Color(0xFF94A3B8)
  val resolvedBorder = if (enabled) borderColor else Color(0xFFE2E8F0)
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = squashX
        scaleY = squashY
      }
      .heightIn(min = minHeight + lipDepth)
      .padding(bottom = lipDepth)
      .drawBehind {
        val r = cornerRadius.toPx()
        val depth = lipDepth.toPx()
        drawRoundRect(
          color = ToyboxAmberDropShadow,
          topLeft = Offset(0f, depth + 2.5.dp.toPx()),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
        drawRoundRect(
          color = resolvedLip,
          topLeft = Offset(0f, depth),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
      }
      .offset(y = pressOffset)
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(
            resolvedFace,
            darkenColor(resolvedFace, 0.91f),
          ),
        ),
        shape = shape,
      )
      .border(width = 2.5.dp, color = resolvedBorder, shape = shape)
      .drawBehind {
        if (enabled) {
          drawRoundRect(
            color = Color.White.copy(alpha = 0.42f),
            topLeft = Offset(5.dp.toPx(), 3.dp.toPx()),
            size = Size(
              width = (size.width - 10.dp.toPx()).coerceAtLeast(0f),
              height = (size.height * 0.37f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(cornerRadius.toPx() * 0.7f, cornerRadius.toPx() * 0.7f),
          )
        }
      }
      .semantics { role = Role.Button }
      .clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.42f)),
        onClick = {
          bubblePop()
          onClick()
        },
      )
      .padding(contentPadding),
    contentAlignment = Alignment.Center,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.Center,
      content = content,
    )
  }
}

/**
 * Chunky 3D bouncy pill toggle for tabs, bracket sizes, and presets (squash-and-bounce + bubble pop).
 */
@Composable
fun ToyboxPillToggle(
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
  enabled: Boolean = true,
  activeFaceColor: Color = VibgyorYellow,
  activeLipColor: Color = darkenColor(activeFaceColor, 0.72f),
  activeContentColor: Color = ToyboxStickerInk,
  inactiveFaceColor: Color = ToyboxPuffyWhite,
  inactiveLipColor: Color = ToyboxPuffyLip,
  inactiveContentColor: Color = ToyboxStickerInk,
  cornerRadius: Dp = 16.dp,
  lipDepth: Dp = if (selected) 6.dp else 4.dp,
  minHeight: Dp = 48.dp,
  contentPadding: PaddingValues = PaddingValues(horizontal = 8.dp, vertical = 6.dp),
  content: @Composable BoxScope.() -> Unit,
) {
  val bubblePop = LocalUiBubblePop.current
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val pressOffset by animateDpAsState(
    targetValue = if (isPressed && enabled) 3.dp else 0.dp,
    animationSpec = spring(
      dampingRatio = Spring.DampingRatioMediumBouncy,
      stiffness = Spring.StiffnessMedium,
    ),
    label = "toyboxPillPress",
  )
  val squashX by animateFloatAsState(
    targetValue = if (isPressed && enabled) 1.04f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "pillSquashX",
  )
  val squashY by animateFloatAsState(
    targetValue = if (isPressed && enabled) 0.91f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy, stiffness = Spring.StiffnessMedium),
    label = "pillSquashY",
  )

  val face = if (selected) activeFaceColor else inactiveFaceColor
  val lip = if (selected) activeLipColor else inactiveLipColor
  val borderCol = when {
    !enabled -> Color(0xFFCBD5E1)
    selected -> Color.White
    else -> Color(0xFFE2E8F0)
  }
  val shape = RoundedCornerShape(cornerRadius)

  Box(
    modifier = modifier
      .graphicsLayer {
        scaleX = squashX
        scaleY = squashY
      }
      .heightIn(min = minHeight)
      .padding(bottom = lipDepth)
      .drawBehind {
        val r = cornerRadius.toPx()
        val depth = lipDepth.toPx()
        drawRoundRect(
          color = lip,
          topLeft = Offset(0f, depth),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
      }
      .offset(y = pressOffset)
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(face, darkenColor(face, if (selected) 0.92f else 0.96f)),
        ),
        shape = shape,
      )
      .border(width = 2.dp, color = borderCol, shape = shape)
      .drawBehind {
        if (enabled) {
          drawRoundRect(
            color = Color.White.copy(alpha = if (selected) 0.38f else 0.65f),
            topLeft = Offset(3.dp.toPx(), 2.dp.toPx()),
            size = Size(
              width = (size.width - 6.dp.toPx()).coerceAtLeast(0f),
              height = (size.height * 0.36f).coerceAtLeast(0f),
            ),
            cornerRadius = CornerRadius(cornerRadius.toPx() * 0.6f, cornerRadius.toPx() * 0.6f),
          )
        }
      }
      .semantics { role = Role.Tab }
      .clickable(
        enabled = enabled,
        interactionSource = interactionSource,
        indication = ripple(bounded = true, color = Color.White.copy(alpha = 0.38f)),
        onClick = {
          bubblePop()
          onClick()
        },
      )
      .padding(contentPadding),
    contentAlignment = Alignment.Center,
    content = content,
  )
}

/**
 * Glossy 3D Ludo token swatch with thick white sticker outline and golden crown ring when selected.
 */
@Composable
fun GlossyTokenSwatch(
  color: PlayerColor,
  selected: Boolean,
  onClick: () -> Unit,
  modifier: Modifier = Modifier,
) {
  val bubblePop = LocalUiBubblePop.current
  val pal = color.palette()
  val interactionSource = remember { MutableInteractionSource() }
  val isPressed by interactionSource.collectIsPressedAsState()
  val scaleAnim by animateFloatAsState(
    targetValue = if (isPressed) 0.90f else 1f,
    animationSpec = spring(dampingRatio = Spring.DampingRatioMediumBouncy),
    label = "tokenSwatchScale",
  )

  Box(
    modifier = modifier
      .size(48.dp)
      .scale(scaleAnim)
      .clickable(
        interactionSource = interactionSource,
        indication = ripple(bounded = false, radius = 24.dp),
        role = Role.RadioButton,
        onClick = {
          bubblePop()
          onClick()
        },
      ),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      val cx = size.width / 2f
      val cy = size.height / 2f
      val baseR = min(size.width, size.height) * (if (selected) 0.39f else 0.35f)

      if (selected) {
        drawCircle(color = ToyboxSunnyGoldFill.copy(alpha = 0.40f), radius = baseR * 1.24f, center = Offset(cx, cy))
        drawCircle(
          brush = Brush.verticalGradient(listOf(ToyboxGoldHighlight, ToyboxSunnyGold, ToyboxSunnyGoldLip)),
          radius = baseR * 1.15f,
          center = Offset(cx, cy),
          style = Stroke(width = 3.2.dp.toPx()),
        )
        val crownPath = Path().apply {
          val topY = cy - baseR * 1.15f
          moveTo(cx - baseR * 0.38f, topY + 2.dp.toPx())
          lineTo(cx - baseR * 0.46f, topY - 5.dp.toPx())
          lineTo(cx - baseR * 0.16f, topY - 1.dp.toPx())
          lineTo(cx, topY - 7.dp.toPx())
          lineTo(cx + baseR * 0.16f, topY - 1.dp.toPx())
          lineTo(cx + baseR * 0.46f, topY - 5.dp.toPx())
          lineTo(cx + baseR * 0.38f, topY + 2.dp.toPx())
          close()
        }
        drawPath(crownPath, color = Color.White, style = Stroke(width = 3.dp.toPx(), join = StrokeJoin.Round))
        drawPath(crownPath, brush = Brush.verticalGradient(listOf(ToyboxGoldHighlight, ToyboxSunnyGoldFill)))
        drawPath(crownPath, color = ToyboxSunnyGoldLip, style = Stroke(width = 1.dp.toPx(), join = StrokeJoin.Round))
      }

      drawCircle(color = ToyboxAmberDropShadow, radius = baseR + 1.5.dp.toPx(), center = Offset(cx, cy + 3.dp.toPx()))
      drawCircle(color = Color.White, radius = baseR + 1.5.dp.toPx(), center = Offset(cx, cy))
      drawCircle(color = pal.deep, radius = baseR * 0.94f, center = Offset(cx, cy + 1.dp.toPx()))
      drawCircle(
        brush = Brush.radialGradient(
          colors = listOf(pal.highlight, pal.primary, pal.deep),
          center = Offset(cx - baseR * 0.32f, cy - baseR * 0.32f),
          radius = baseR * 1.35f,
        ),
        radius = baseR * 0.86f,
        center = Offset(cx, cy),
      )
      drawCircle(color = Color.White.copy(alpha = 0.88f), radius = baseR * 0.54f, center = Offset(cx, cy), style = Stroke(width = 1.8.dp.toPx()))
      drawOval(
        color = Color.White.copy(alpha = 0.72f),
        topLeft = Offset(cx - baseR * 0.38f, cy - baseR * 0.56f),
        size = Size(baseR * 0.50f, baseR * 0.28f),
      )
    }
  }
}

/**
 * Bold, colorful RPG sticker stat badge for the Player Value Index breakdown.
 */
@Composable
fun ToyboxStatBadge(
  label: String,
  points: Int,
  icon: ImageVector,
  accentColor: Color,
  modifier: Modifier = Modifier,
) {
  val shape = RoundedCornerShape(16.dp)
  val lip = darkenColor(accentColor, 0.70f)
  Column(
    modifier = modifier
      .padding(bottom = 5.dp)
      .drawBehind {
        val r = 16.dp.toPx()
        drawRoundRect(
          color = lip,
          topLeft = Offset(0f, 5.dp.toPx()),
          size = Size(size.width, size.height),
          cornerRadius = CornerRadius(r, r),
        )
      }
      .clip(shape)
      .background(
        brush = Brush.verticalGradient(
          colors = listOf(Color.White, accentColor.copy(alpha = 0.22f)),
        ),
        shape = shape,
      )
      .border(width = 2.5.dp, color = Color.White, shape = shape)
      .padding(vertical = 8.dp, horizontal = 3.dp),
    horizontalAlignment = Alignment.CenterHorizontally,
    verticalArrangement = Arrangement.spacedBy(2.dp),
  ) {
    Box(
      modifier = Modifier
        .size(24.dp)
        .clip(CircleShape)
        .background(accentColor)
        .border(2.dp, Color.White, CircleShape),
      contentAlignment = Alignment.Center,
    ) {
      Icon(
        imageVector = icon,
        contentDescription = label,
        tint = Color.White,
        modifier = Modifier.size(14.dp),
      )
    }
    Text(
      text = "$points",
      fontFamily = Baloo2FontFamily,
      fontWeight = FontWeight.ExtraBold,
      fontSize = 14.sp,
      color = ToyboxStickerInk,
      maxLines = 1,
    )
    Text(
      text = label.uppercase(),
      fontFamily = FredokaFontFamily,
      fontWeight = FontWeight.Bold,
      fontSize = 9.sp,
      color = darkenColor(accentColor, 0.65f),
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
    )
  }
}

/**
 * Draws a bright lit glowing pedestal underneath a collectible item in the Royal Shop grid.
 */
fun DrawScope.drawLitPedestal(rarity: ToyboxRarity) {
  val w = size.width
  val h = size.height
  val cx = w * 0.5f
  val baseY = h * 0.78f

  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(rarity.borderColor.copy(alpha = 0.35f), Color.Transparent),
      center = Offset(cx, h * 0.45f),
      radius = w * 0.56f,
    ),
    radius = w * 0.56f,
    center = Offset(cx, h * 0.45f),
  )
  drawOval(
    color = ToyboxAmberDropShadow,
    topLeft = Offset(cx - w * 0.36f, baseY - h * 0.03f),
    size = Size(w * 0.72f, h * 0.17f),
  )
  drawOval(
    brush = Brush.verticalGradient(
      colors = listOf(
        rarity.borderColor.copy(alpha = 0.85f),
        darkenColor(rarity.borderColor, 0.65f),
      ),
    ),
    topLeft = Offset(cx - w * 0.34f, baseY - h * 0.08f),
    size = Size(w * 0.68f, h * 0.15f),
  )
  drawOval(
    color = Color.White.copy(alpha = 0.85f),
    topLeft = Offset(cx - w * 0.30f, baseY - h * 0.07f),
    size = Size(w * 0.60f, h * 0.09f),
    style = Stroke(width = 1.6.dp.toPx()),
  )
}

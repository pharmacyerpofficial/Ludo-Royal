package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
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
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AdPlacementConfig
import com.example.data.LudoStats
import com.example.data.OnlineMember
import com.example.data.QuickChatCatalog
import com.example.data.RoomChatEvent
import com.example.data.ShopCategory
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.TokenState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

internal data class CubeVec3(val x: Float, val y: Float, val z: Float)

internal data class ProjectedCubeFace(
  val value: Int,
  val depthZ: Float,
  val normal: CubeVec3,
  val center: CubeVec3,
  val tangentU: CubeVec3,
  val tangentV: CubeVec3,
  val lightShade: Float,
)

internal val CUBE_PIP_CIRCLE_COS = FloatArray(10) { i -> cos(2.0 * PI * i / 10.0).toFloat() }
internal val CUBE_PIP_CIRCLE_SIN = FloatArray(10) { i -> sin(2.0 * PI * i / 10.0).toFloat() }

internal fun cubeFaceValues(front: Int): IntArray = when (front) {
  1 -> intArrayOf(1, 6, 3, 4, 2, 5) // +Z, -Z, +X, -X, +Y, -Y
  2 -> intArrayOf(2, 5, 3, 4, 6, 1)
  3 -> intArrayOf(3, 4, 6, 1, 2, 5)
  4 -> intArrayOf(4, 3, 1, 6, 2, 5)
  5 -> intArrayOf(5, 2, 3, 4, 1, 6)
  else -> intArrayOf(6, 1, 4, 3, 2, 5)
}

internal fun DrawScope.drawDieFace(
  value: Int,
  diceThemeId: String,
  dieColors: DiceThemeColors = diceThemeColors(diceThemeId),
  shadeFactor: Float = 1f,
  rotXDeg: Float = 14f,
  rotYDeg: Float = -14f,
  sixCelebration: Float = 0f,
) {
  draw3DDiceCube(
    frontValue = value,
    diceThemeId = diceThemeId,
    dieColors = dieColors,
    rotXDeg = rotXDeg,
    rotYDeg = rotYDeg,
    rotZDeg = 0f,
    sixCelebration = sixCelebration,
    extraShade = shadeFactor,
  )
}

internal fun DrawScope.draw3DDiceCube(
  frontValue: Int,
  diceThemeId: String,
  dieColors: DiceThemeColors = diceThemeColors(diceThemeId),
  rotXDeg: Float = 14f,
  rotYDeg: Float = -14f,
  rotZDeg: Float = 0f,
  sixCelebration: Float = 0f,
  extraShade: Float = 1f,
) {
  val rx = (rotXDeg * PI / 180.0).toFloat()
  val ry = (rotYDeg * PI / 180.0).toFloat()
  val rz = (rotZDeg * PI / 180.0).toFloat()
  val cx = cos(rx)
  val sx = sin(rx)
  val cy = cos(ry)
  val sy = sin(ry)
  val cz = cos(rz)
  val sz = sin(rz)

  fun rot(v: CubeVec3): CubeVec3 {
    val y1 = v.y * cx - v.z * sx
    val z1 = v.y * sx + v.z * cx
    val x2 = v.x * cy + z1 * sy
    val z2 = -v.x * sy + z1 * cy
    val x3 = x2 * cz - y1 * sz
    val y3 = x2 * sz + y1 * cz
    return CubeVec3(x3, y3, z2)
  }

  val camZ = 4.8f
  val centerX = size.width * 0.5f
  val centerY = size.height * 0.5f
  val baseScale = size.minDimension * 0.315f

  fun project(v: CubeVec3): Offset {
    val depth = (camZ - v.z).coerceAtLeast(1.1f)
    val f = (camZ / depth) * baseScale
    return Offset(centerX + v.x * f, centerY - v.y * f)
  }

  val faceValues = cubeFaceValues(frontValue.coerceIn(1, 6))
  // Standard unit cube faces: (+Z Front, -Z Back, +X Right, -X Left, +Y Top, -Y Bottom)
  val basis = arrayOf(
    Triple(CubeVec3(0f, 0f, 1f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(0f, 0f, -1f), CubeVec3(-1f, 0f, 0f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, -1f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(-1f, 0f, 0f), CubeVec3(0f, 0f, 1f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(0f, 1f, 0f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, -1f)),
    Triple(CubeVec3(0f, -1f, 0f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, 1f)),
  )

  val visibleFaces = ArrayList<ProjectedCubeFace>(3)
  for (i in 0 until 6) {
    val nRot = rot(basis[i].first)
    // Back-face cull using true perspective view ray (camera at (0, 0, camZ) to face center nRot)
    val viewDot = nRot.x * (-nRot.x) + nRot.y * (-nRot.y) + nRot.z * (camZ - nRot.z)
    if (viewDot > 0.01f) {
      val uRot = rot(basis[i].second)
      val vRot = rot(basis[i].third)
      val lightDot = (nRot.x * -0.34f + nRot.y * 0.50f + nRot.z * 0.79f).coerceIn(0f, 1f)
      val shade = ((0.62f + 0.42f * lightDot) * extraShade).coerceIn(0.48f, 1.05f)
      visibleFaces.add(
        ProjectedCubeFace(
          value = faceValues[i],
          depthZ = nRot.z,
          normal = nRot,
          center = nRot,
          tangentU = uRot,
          tangentV = vRot,
          lightShade = shade,
        ),
      )
    }
  }
  visibleFaces.sortBy { it.depthZ }

  fun buildProjectedRoundedFacePath(
    faceCenter: CubeVec3,
    uVec: CubeVec3,
    vVec: CubeVec3,
    halfSpan: Float,
    cornerCut: Float,
  ): Path {
    fun pt(u: Float, v: Float): Offset = project(
      CubeVec3(
        faceCenter.x + u * uVec.x + v * vVec.x,
        faceCenter.y + u * uVec.y + v * vVec.y,
        faceCenter.z + u * uVec.z + v * vVec.z,
      ),
    )

    val s = halfSpan
    val r = cornerCut.coerceIn(0f, halfSpan * 0.48f)
    val c = s - r
    // Circular cubic Bezier control offset so every corner is smoothly rounded in 3D perspective.
    val k = r * 0.5522848f

    return Path().apply {
      moveTo(pt(-c, s).x, pt(-c, s).y)
      lineTo(pt(c, s).x, pt(c, s).y)
      cubicTo(
        pt(c + k, s).x, pt(c + k, s).y,
        pt(s, c + k).x, pt(s, c + k).y,
        pt(s, c).x, pt(s, c).y,
      )
      lineTo(pt(s, -c).x, pt(s, -c).y)
      cubicTo(
        pt(s, -c - k).x, pt(s, -c - k).y,
        pt(c + k, -s).x, pt(c + k, -s).y,
        pt(c, -s).x, pt(c, -s).y,
      )
      lineTo(pt(-c, -s).x, pt(-c, -s).y)
      cubicTo(
        pt(-c - k, -s).x, pt(-c - k, -s).y,
        pt(-s, -c - k).x, pt(-s, -c - k).y,
        pt(-s, -c).x, pt(-s, -c).y,
      )
      lineTo(pt(-s, c).x, pt(-s, c).y)
      cubicTo(
        pt(-s, c + k).x, pt(-s, c + k).y,
        pt(-c - k, s).x, pt(-c - k, s).y,
        pt(-c, s).x, pt(-c, s).y,
      )
      close()
    }
  }

  val baseFaceColor = dieColors.baseFace
  val lipColor = dieColors.lip

  for (face in visibleFaces) {
    val bodyShade = (face.lightShade * 0.86f).coerceIn(0.48f, 0.98f)
    val outerBodyColor = Color(
      red = (lipColor.red * bodyShade).coerceIn(0f, 1f),
      green = (lipColor.green * bodyShade).coerceIn(0f, 1f),
      blue = (lipColor.blue * bodyShade).coerceIn(0f, 1f),
      alpha = 1f,
    )
    // Smooth borderless outer cube shell with minimal lip margin so faces meet seamlessly
    val shellPath = buildProjectedRoundedFacePath(
      faceCenter = face.center,
      uVec = face.tangentU,
      vVec = face.tangentV,
      halfSpan = 0.98f,
      cornerCut = 0.36f,
    )
    drawPath(
      path = shellPath,
      color = outerBodyColor,
      style = Stroke(
        width = (size.minDimension * 0.024f).coerceAtLeast(1.0f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )
    drawPath(path = shellPath, color = outerBodyColor)

    // Inset curved face plate shaded by surface normal lighting
    val faceLightTop = (face.lightShade * 1.05f).coerceIn(0f, 1f)
    val faceLightBot = (face.lightShade * 0.88f).coerceIn(0f, 1f)
    val topColor = Color(
      red = (baseFaceColor.red * faceLightTop).coerceIn(0f, 1f),
      green = (baseFaceColor.green * faceLightTop).coerceIn(0f, 1f),
      blue = (baseFaceColor.blue * faceLightTop).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val botColor = Color(
      red = (baseFaceColor.red * faceLightBot).coerceIn(0f, 1f),
      green = (baseFaceColor.green * faceLightBot).coerceIn(0f, 1f),
      blue = (baseFaceColor.blue * faceLightBot).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val pTop = project(
      CubeVec3(
        face.center.x - 0.8f * face.tangentU.x + 0.8f * face.tangentV.x,
        face.center.y - 0.8f * face.tangentU.y + 0.8f * face.tangentV.y,
        face.center.z - 0.8f * face.tangentU.z + 0.8f * face.tangentV.z,
      ),
    )
    val pBot = project(
      CubeVec3(
        face.center.x + 0.8f * face.tangentU.x - 0.8f * face.tangentV.x,
        face.center.y + 0.8f * face.tangentU.y - 0.8f * face.tangentV.y,
        face.center.z + 0.8f * face.tangentU.z - 0.8f * face.tangentV.z,
      ),
    )
    val facePlatePath = buildProjectedRoundedFacePath(
      faceCenter = face.center,
      uVec = face.tangentU,
      vVec = face.tangentV,
      halfSpan = 0.95f,
      cornerCut = 0.35f,
    )
    drawPath(
      path = facePlatePath,
      brush = Brush.linearGradient(
        colors = listOf(topColor, botColor),
        start = pTop,
        end = pBot,
      ),
    )

    when (dieColors.materialStyle) {
      DiceMaterialStyle.WOOD_GRAIN -> {
        val grainBase = dieColors.grainColor ?: Color(0xFF2B1408)
        val grainColor = grainBase.copy(alpha = (0.34f * face.lightShade).coerceIn(0.14f, 0.44f))
        val grainHighlight = Color.White.copy(alpha = (0.10f * face.lightShade).coerceIn(0.04f, 0.14f))
        val grainWidth = (size.minDimension * 0.015f).coerceAtLeast(0.8f)
        for (g in -3..3) {
          val vBase = g * 0.21f
          val arch = if (g % 2 == 0) 0.06f else -0.05f
          val gPath = Path()
          for (s in 0..4) {
            val frac = -0.76f + (s / 4f) * 1.52f
            val vWave = vBase + arch * (1f - frac * frac) + 0.025f * sin(frac * 3.1f + g)
            val pt = project(
              CubeVec3(
                face.center.x + frac * face.tangentU.x + vWave * face.tangentV.x,
                face.center.y + frac * face.tangentU.y + vWave * face.tangentV.y,
                face.center.z + frac * face.tangentU.z + vWave * face.tangentV.z,
              ),
            )
            if (s == 0) gPath.moveTo(pt.x, pt.y) else gPath.lineTo(pt.x, pt.y)
          }
          drawPath(
            path = gPath,
            color = if (g == 0) grainHighlight else grainColor,
            style = Stroke(width = grainWidth, cap = StrokeCap.Round),
          )
        }
      }
      DiceMaterialStyle.NEON_CIRCUIT -> {
        val neon = dieColors.glowRim ?: dieColors.standardPip
        val tickStroke = (size.minDimension * 0.018f).coerceAtLeast(1f)
        val cornerPairs = listOf(-1f to 1f, 1f to 1f, 1f to -1f, -1f to -1f)
        for ((su, sv) in cornerPairs) {
          val cPt = project(
            CubeVec3(
              face.center.x + (su * 0.72f) * face.tangentU.x + (sv * 0.72f) * face.tangentV.x,
              face.center.y + (su * 0.72f) * face.tangentU.y + (sv * 0.72f) * face.tangentV.y,
              face.center.z + (su * 0.72f) * face.tangentU.z + (sv * 0.72f) * face.tangentV.z,
            ),
          )
          val uArm = project(
            CubeVec3(
              face.center.x + (su * 0.50f) * face.tangentU.x + (sv * 0.72f) * face.tangentV.x,
              face.center.y + (su * 0.50f) * face.tangentU.y + (sv * 0.72f) * face.tangentV.y,
              face.center.z + (su * 0.50f) * face.tangentU.z + (sv * 0.72f) * face.tangentV.z,
            ),
          )
          val vArm = project(
            CubeVec3(
              face.center.x + (su * 0.72f) * face.tangentU.x + (sv * 0.50f) * face.tangentV.x,
              face.center.y + (su * 0.72f) * face.tangentU.y + (sv * 0.50f) * face.tangentV.y,
              face.center.z + (su * 0.72f) * face.tangentU.z + (sv * 0.50f) * face.tangentV.z,
            ),
          )
          drawLine(neon.copy(alpha = 0.72f * face.lightShade), uArm, cPt, strokeWidth = tickStroke, cap = StrokeCap.Round)
          drawLine(neon.copy(alpha = 0.72f * face.lightShade), cPt, vArm, strokeWidth = tickStroke, cap = StrokeCap.Round)
        }
      }
      DiceMaterialStyle.METALLIC -> {
        val sheenColor = (dieColors.glowRim ?: Color.White).copy(alpha = 0.18f * face.lightShade)
        val sheenA = project(
          CubeVec3(
            face.center.x - 0.62f * face.tangentU.x + 0.62f * face.tangentV.x,
            face.center.y - 0.62f * face.tangentU.y + 0.62f * face.tangentV.y,
            face.center.z - 0.62f * face.tangentU.z + 0.62f * face.tangentV.z,
          ),
        )
        val sheenB = project(
          CubeVec3(
            face.center.x + 0.62f * face.tangentU.x - 0.62f * face.tangentV.x,
            face.center.y + 0.62f * face.tangentU.y - 0.62f * face.tangentV.y,
            face.center.z + 0.62f * face.tangentU.z - 0.62f * face.tangentV.z,
          ),
        )
        drawLine(
          color = sheenColor,
          start = sheenA,
          end = sheenB,
          strokeWidth = (size.minDimension * 0.08f).coerceAtLeast(2f),
          cap = StrokeCap.Round,
        )
      }
      DiceMaterialStyle.STANDARD -> Unit
    }

    val rimColor = when {
      dieColors.materialStyle == DiceMaterialStyle.NEON_CIRCUIT && dieColors.glowRim != null ->
        dieColors.glowRim.copy(alpha = (0.48f * face.lightShade).coerceIn(0.22f, 0.58f))
      dieColors.glowRim != null ->
        dieColors.glowRim.copy(alpha = (0.22f * face.lightShade).coerceIn(0.10f, 0.28f))
      dieColors.materialStyle == DiceMaterialStyle.WOOD_GRAIN ->
        Color(0xFFFFE0A3).copy(alpha = 0.10f * face.lightShade)
      else ->
        Color.White.copy(alpha = if (diceThemeId == "dice_dark") 0.06f else 0.14f * face.lightShade)
    }
    drawPath(
      path = facePlatePath,
      color = rimColor,
      style = Stroke(
        width = (size.minDimension * 0.008f).coerceAtLeast(0.5f),
        cap = StrokeCap.Round,
        join = StrokeJoin.Round,
      ),
    )

    if (sixCelebration > 0f) {
      drawPath(
        path = facePlatePath,
        color = GoldAccent.copy(alpha = 0.34f * sixCelebration),
      )
    }

    // 3D perspective-foreshortened pips projected onto this face's (tangentU, tangentV) plane
    val pipBaseColor = if (face.value == 1) dieColors.onePip else dieColors.standardPip
    val pipShade = (0.72f + 0.28f * face.lightShade).coerceIn(0.55f, 1f)
    val pipColor = Color(
      red = (pipBaseColor.red * pipShade).coerceIn(0f, 1f),
      green = (pipBaseColor.green * pipShade).coerceIn(0f, 1f),
      blue = (pipBaseColor.blue * pipShade).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val pDist = 0.47f
    val pipRadius = if (face.value == 1) 0.215f else 0.155f
    val pipOffsets = when (face.value) {
      1 -> arrayOf(0f to 0f)
      2 -> arrayOf(-pDist to pDist, pDist to -pDist)
      3 -> arrayOf(-pDist to pDist, 0f to 0f, pDist to -pDist)
      4 -> arrayOf(-pDist to pDist, pDist to pDist, -pDist to -pDist, pDist to -pDist)
      5 -> arrayOf(-pDist to pDist, pDist to pDist, 0f to 0f, -pDist to -pDist, pDist to -pDist)
      else -> arrayOf(
        -pDist to pDist,
        pDist to pDist,
        -pDist to 0f,
        pDist to 0f,
        -pDist to -pDist,
        pDist to -pDist,
      )
    }

    for ((pu, pv) in pipOffsets) {
      val pipPath = Path()
      val rimPath = Path()
      for (k in 0 until 10) {
        val u = pu + pipRadius * CUBE_PIP_CIRCLE_COS[k]
        val v = pv + pipRadius * CUBE_PIP_CIRCLE_SIN[k]
        val screenPt = project(
          CubeVec3(
            face.center.x + u * face.tangentU.x + v * face.tangentV.x,
            face.center.y + u * face.tangentU.y + v * face.tangentV.y,
            face.center.z + u * face.tangentU.z + v * face.tangentV.z,
          ),
        )
        val rimPt = project(
          CubeVec3(
            face.center.x + u * face.tangentU.x + (v - 0.036f) * face.tangentV.x,
            face.center.y + u * face.tangentU.y + (v - 0.036f) * face.tangentV.y,
            face.center.z + u * face.tangentU.z + (v - 0.036f) * face.tangentV.z,
          ),
        )
        if (k == 0) {
          pipPath.moveTo(screenPt.x, screenPt.y)
          rimPath.moveTo(rimPt.x, rimPt.y)
        } else {
          pipPath.lineTo(screenPt.x, screenPt.y)
          rimPath.lineTo(rimPt.x, rimPt.y)
        }
      }
      pipPath.close()
      rimPath.close()
      when (dieColors.materialStyle) {
        DiceMaterialStyle.WOOD_GRAIN -> {
          drawPath(path = rimPath, color = Color.Black.copy(alpha = 0.42f * face.lightShade))
        }
        DiceMaterialStyle.NEON_CIRCUIT -> {
          drawPath(
            path = pipPath,
            color = pipBaseColor.copy(alpha = 0.35f * face.lightShade),
            style = Stroke(width = (size.minDimension * 0.038f).coerceAtLeast(1.5f)),
          )
        }
        else -> {
          drawPath(path = rimPath, color = Color.White.copy(alpha = 0.24f * face.lightShade))
        }
      }
      drawPath(path = pipPath, color = pipColor)
    }
  }
}

internal enum class DiceMaterialStyle {
  STANDARD,
  WOOD_GRAIN,
  NEON_CIRCUIT,
  METALLIC,
}

internal data class DiceThemeColors(
  val baseFace: Color,
  val lip: Color,
  val standardPip: Color,
  val onePip: Color,
  val glowRim: Color? = null,
  val materialStyle: DiceMaterialStyle = DiceMaterialStyle.STANDARD,
  val grainColor: Color? = null,
)

internal fun diceThemeColors(diceThemeId: String): DiceThemeColors {
  return when (diceThemeId) {
    "dice_gold" -> DiceThemeColors(
      baseFace = Color(0xFFFFD54F),
      lip = Color(0xFFC79100),
      standardPip = Color(0xFF3E2723),
      onePip = Color(0xFFB71C1C),
      glowRim = Color(0xFFFFF3B0),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_chess_bw" -> DiceThemeColors(
      baseFace = Color(0xFF14161C),
      lip = Color(0xFF000000),
      standardPip = Color(0xFFFFFFFF),
      onePip = Color(0xFFF9FAFB),
      glowRim = Color(0xFFFFFFFF),
      materialStyle = DiceMaterialStyle.STANDARD,
    )
    "dice_dark" -> DiceThemeColors(
      baseFace = Color(0xFF1E2448),
      lip = Color(0xFF10142D),
      standardPip = Color(0xFFFFCA28),
      onePip = Color(0xFFFF5252),
      glowRim = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_ruby" -> DiceThemeColors(
      baseFace = Color(0xFFD32F2F),
      lip = Color(0xFF8E0000),
      standardPip = Color(0xFFFFF8E1),
      onePip = Color(0xFFFFD54F),
    )
    "dice_emerald" -> DiceThemeColors(
      baseFace = Color(0xFF1B8E5A),
      lip = Color(0xFF0D4E32),
      standardPip = Color(0xFFE8FFF4),
      onePip = Color(0xFFFFD54F),
    )
    "dice_sapphire" -> DiceThemeColors(
      baseFace = Color(0xFF1565C0),
      lip = Color(0xFF0A3875),
      standardPip = Color(0xFFE3F2FD),
      onePip = Color(0xFFFFCA28),
    )
    "dice_neon" -> DiceThemeColors(
      baseFace = Color(0xFF0D1224),
      lip = Color(0xFF00BFA5),
      standardPip = Color(0xFF00F5D4),
      onePip = Color(0xFFFF4081),
      glowRim = Color(0xFF00F5D4),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_cyber_pink" -> DiceThemeColors(
      baseFace = Color(0xFF1A092E),
      lip = Color(0xFFAA1461),
      standardPip = Color(0xFFFF4DA6),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFFFF2E93),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_plasma_volt" -> DiceThemeColors(
      baseFace = Color(0xFF110A2B),
      lip = Color(0xFF5D1FBF),
      standardPip = Color(0xFFB5FF2B),
      onePip = Color(0xFFFF4081),
      glowRim = Color(0xFFB5FF2B),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_rose" -> DiceThemeColors(
      baseFace = Color(0xFFF8BBD0),
      lip = Color(0xFFAD1457),
      standardPip = Color(0xFF560027),
      onePip = Color(0xFFD50000),
    )
    "dice_slate" -> DiceThemeColors(
      baseFace = Color(0xFF2D3958),
      lip = Color(0xFF192138),
      standardPip = Color(0xFFE3ECFF),
      onePip = Color(0xFFFFCA28),
    )
    "dice_walnut" -> DiceThemeColors(
      baseFace = Color(0xFF6D4023),
      lip = Color(0xFF422310),
      standardPip = Color(0xFFFFF4DC),
      onePip = Color(0xFFFFB300),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF341808),
    )
    "dice_bamboo_carved" -> DiceThemeColors(
      baseFace = Color(0xFFC89B54),
      lip = Color(0xFF8C6328),
      standardPip = Color(0xFF3A230C),
      onePip = Color(0xFFB71C1C),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF6E4716),
    )
    "dice_teak_amber" -> DiceThemeColors(
      baseFace = Color(0xFF945026),
      lip = Color(0xFF5A2B10),
      standardPip = Color(0xFFFFE7BE),
      onePip = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF471E09),
    )
    "dice_rosewood_gold" -> DiceThemeColors(
      baseFace = Color(0xFF5A1E1B),
      lip = Color(0xFF330D0B),
      standardPip = Color(0xFFFFD54F),
      onePip = Color(0xFFFF6E6E),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF260806),
    )
    "dice_ebony_inlay" -> DiceThemeColors(
      baseFace = Color(0xFF281B14),
      lip = Color(0xFF140C08),
      standardPip = Color(0xFFF7E7CE),
      onePip = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF0A0604),
    )
    "dice_dragon_wood" -> DiceThemeColors(
      baseFace = Color(0xFF4A1610),
      lip = Color(0xFF270906),
      standardPip = Color(0xFFFFCA28),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFFFFB300),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF220503),
    )
    "dice_jade_carved" -> DiceThemeColors(
      baseFace = Color(0xFF1F6E4A),
      lip = Color(0xFF0E3B26),
      standardPip = Color(0xFFFFF5D6),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFF69F0AE),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF0B2E1E),
    )
    "dice_amethyst" -> DiceThemeColors(
      baseFace = Color(0xFF6A2C91),
      lip = Color(0xFF3E1459),
      standardPip = Color(0xFFF3E5F5),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFFE0B0FF),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_lava_ember" -> DiceThemeColors(
      baseFace = Color(0xFF29110D),
      lip = Color(0xFFB71C1C),
      standardPip = Color(0xFFFF8A50),
      onePip = Color(0xFFFFD54F),
      glowRim = Color(0xFFFF5722),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_obsidian_flame" -> DiceThemeColors(
      baseFace = Color(0xFF1C1014),
      lip = Color(0xFF7F1D1D),
      standardPip = Color(0xFFFF5252),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFFFF5252),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_cyber_holo" -> DiceThemeColors(
      baseFace = Color(0xFF0A1D38),
      lip = Color(0xFF0284C7),
      standardPip = Color(0xFF38BDF8),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFF38BDF8),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_pearl_gold" -> DiceThemeColors(
      baseFace = Color(0xFFF6EFE0),
      lip = Color(0xFFD4A338),
      standardPip = Color(0xFF7C5313),
      onePip = Color(0xFFB71C1C),
      glowRim = Color(0xFFFFD54F),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_jade_imperial" -> DiceThemeColors(
      baseFace = Color(0xFF0E4A39),
      lip = Color(0xFF062C22),
      standardPip = Color(0xFFFFE066),
      onePip = Color(0xFF5EEAD4),
      glowRim = Color(0xFF5EEAD4),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_starlight_prism" -> DiceThemeColors(
      baseFace = Color(0xFF20134D),
      lip = Color(0xFF4C1D95),
      standardPip = Color(0xFFE879F9),
      onePip = Color(0xFFFFE066),
      glowRim = Color(0xFFE879F9),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    else -> DiceThemeColors(
      baseFace = Color(0xFFFFFCF5),
      lip = Color(0xFFE0D7BF),
      standardPip = Color(0xFF1E2448),
      onePip = Color(0xFFE53935),
    )
  }
}

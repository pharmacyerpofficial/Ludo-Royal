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

internal data class BoardThemePalette(
  val paper: Color,
  val gridLine: Color,
  val starTint: Color,
  val starIcon: Color,
  val hexBackdrop: Color,
  val frameBg: Color,
  val frameBorder: Color,
)

internal fun boardThemePalette(themeId: String): BoardThemePalette = when (themeId) {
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
  "board_chess" -> BoardThemePalette(
    paper = Color(0xFFFFFFFF),
    gridLine = Color(0xFF1F2937),
    starTint = Color(0xFFE5E7EB),
    starIcon = Color(0xFFB45309),
    hexBackdrop = Color(0xFFF3F4F6),
    frameBg = Color(0xFF111827),
    frameBorder = Color(0xFFF59E0B),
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
  "board_chess" -> Color(0xFF1F2937) to Color(0xFF0F172A)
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


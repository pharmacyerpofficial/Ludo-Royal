package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LudoDaylightColorScheme = lightColorScheme(
  primary = ToyboxSunnyGold,
  onPrimary = Color.White,
  primaryContainer = GoldContainer,
  onPrimaryContainer = Color(0xFF78350F),
  secondary = ToyboxCandyGreen,
  onSecondary = ToyboxStickerInk,
  secondaryContainer = Color(0xFFDCFCE7),
  onSecondaryContainer = Color(0xFF14532D),
  tertiary = VibgyorSkyBlue,
  onTertiary = Color.White,
  background = ToyboxSkyTop,
  onBackground = ArenaTextPrimary,
  surface = ArenaSurface,
  onSurface = ArenaTextPrimary,
  surfaceVariant = ArenaSurfaceElevated,
  onSurfaceVariant = ArenaTextSecondary,
  outline = ArenaOutline,
  outlineVariant = Color(0xFFFDE68A),
)

private val LudoShapes = Shapes(
  small = RoundedCornerShape(14.dp),
  medium = RoundedCornerShape(20.dp),
  large = RoundedCornerShape(26.dp),
  extraLarge = RoundedCornerShape(32.dp),
)

@Composable
fun LudoRoyaleTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = LudoDaylightColorScheme,
    typography = LudoTypography,
    shapes = LudoShapes,
    content = content,
  )
}

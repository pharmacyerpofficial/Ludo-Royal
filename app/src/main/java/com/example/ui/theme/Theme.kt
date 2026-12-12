package com.example.ui.theme

import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Shapes
import androidx.compose.material3.darkColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp

private val LudoDarkColorScheme = darkColorScheme(
  primary = GoldAccent,
  onPrimary = Color(0xFF261C00),
  primaryContainer = GoldContainer,
  onPrimaryContainer = Color(0xFFFFE58F),
  secondary = MintSuccess,
  onSecondary = Color(0xFF002918),
  secondaryContainer = Color(0xFF0B422C),
  onSecondaryContainer = Color(0xFFA7F9D4),
  tertiary = BluePalette.primary,
  onTertiary = Color.White,
  background = ArenaBackground,
  onBackground = ArenaTextPrimary,
  surface = ArenaSurface,
  onSurface = ArenaTextPrimary,
  surfaceVariant = ArenaSurfaceElevated,
  onSurfaceVariant = ArenaTextSecondary,
  outline = ArenaOutline,
)

private val LudoShapes = Shapes(
  small = RoundedCornerShape(12.dp),
  medium = RoundedCornerShape(18.dp),
  large = RoundedCornerShape(24.dp),
  extraLarge = RoundedCornerShape(30.dp),
)

@Composable
fun LudoRoyaleTheme(
  content: @Composable () -> Unit,
) {
  MaterialTheme(
    colorScheme = LudoDarkColorScheme,
    typography = LudoTypography,
    shapes = LudoShapes,
    content = content,
  )
}

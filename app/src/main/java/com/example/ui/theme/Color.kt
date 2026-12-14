package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.game.PlayerColor

// Tabletop Arena Surfaces (vibrant playful Royal Sapphire & Indigo)
val ArenaBackground = Color(0xFF1F54C7)
val ArenaBackgroundDeep = Color(0xFF1A3A8F)
val ArenaSurface = Color(0xF0223E8A)
val ArenaSurfaceElevated = Color(0xF52D4FA8)
val ArenaOutline = Color(0xFF698BE6)
val ArenaTextPrimary = Color(0xFFFCFDFF)
val ArenaTextSecondary = Color(0xFFDCE6FF)

// Classic Board Palette
val BoardFrameColor = Color(0xFF2D4799)
val BoardPaper = Color(0xFFFFFDF7)
val BoardGridLine = Color(0xFFD9D3C7)
val BoardStarTint = Color(0xFFF0EDE4)
val BoardStarIcon = Color(0xFF7B7466)

// Brand Accents
val GoldAccent = Color(0xFFFFCA28)
val GoldContainer = Color(0xFF6B4E0E)
val MintSuccess = Color(0xFF2EE59D)

// Ludo Player Colors
data class PlayerPalette(
  val primary: Color,
  val deep: Color,
  val soft: Color,
  val highlight: Color,
  val onPrimary: Color,
)

val RedPalette = PlayerPalette(
  primary = Color(0xFFE53935),
  deep = Color(0xFF9E1B1B),
  soft = Color(0xFFFFE5E5),
  highlight = Color(0xFFFF7961),
  onPrimary = Color.White,
)

val GreenPalette = PlayerPalette(
  primary = Color(0xFF00B86B),
  deep = Color(0xFF007040),
  soft = Color(0xFFE0F9ED),
  highlight = Color(0xFF5CF2AD),
  onPrimary = Color.White,
)

val YellowPalette = PlayerPalette(
  primary = Color(0xFFFFB300),
  deep = Color(0xFFB27500),
  soft = Color(0xFFFFF5D6),
  highlight = Color(0xFFFFE54C),
  onPrimary = Color(0xFF2A1C00),
)

val BluePalette = PlayerPalette(
  primary = Color(0xFF1E88E5),
  deep = Color(0xFF0D4E96),
  soft = Color(0xFFE1F1FF),
  highlight = Color(0xFF6AB7FF),
  onPrimary = Color.White,
)

val PurplePalette = PlayerPalette(
  primary = Color(0xFF9C27B0),
  deep = Color(0xFF5E0D73),
  soft = Color(0xFFF3E5F5),
  highlight = Color(0xFFD05CE3),
  onPrimary = Color.White,
)

val CyanPalette = PlayerPalette(
  primary = Color(0xFF00ACC1),
  deep = Color(0xFF006978),
  soft = Color(0xFFE0F7FA),
  highlight = Color(0xFF5DDEF4),
  onPrimary = Color.White,
)

val OrangePalette = PlayerPalette(
  primary = Color(0xFFFF6D00),
  deep = Color(0xFFA63D00),
  soft = Color(0xFFFFEDE0),
  highlight = Color(0xFFFFA040),
  onPrimary = Color.White,
)

val PinkPalette = PlayerPalette(
  primary = Color(0xFFEC407A),
  deep = Color(0xFF9B1448),
  soft = Color(0xFFFFE4EE),
  highlight = Color(0xFFFF77A9),
  onPrimary = Color.White,
)

fun PlayerColor.palette(): PlayerPalette = when (this) {
  PlayerColor.RED -> RedPalette
  PlayerColor.GREEN -> GreenPalette
  PlayerColor.YELLOW -> YellowPalette
  PlayerColor.BLUE -> BluePalette
  PlayerColor.PURPLE -> PurplePalette
  PlayerColor.CYAN -> CyanPalette
  PlayerColor.ORANGE -> OrangePalette
  PlayerColor.PINK -> PinkPalette
}

data class LeaguePalette(
  val primary: Color,
  val deep: Color,
  val rim: Color,
  val highlight: Color,
)

fun com.example.data.LeagueFamily.palette(): LeaguePalette = when (this) {
  com.example.data.LeagueFamily.BRONZE -> LeaguePalette(
    primary = Color(0xFFCD7F32),
    deep = Color(0xFF6B3A14),
    rim = Color(0xFFE8A864),
    highlight = Color(0xFFFFCA8C),
  )
  com.example.data.LeagueFamily.SILVER -> LeaguePalette(
    primary = Color(0xFFAEC0D6),
    deep = Color(0xFF475569),
    rim = Color(0xFFE2E8F0),
    highlight = Color(0xFFF8FAFC),
  )
  com.example.data.LeagueFamily.GOLD -> LeaguePalette(
    primary = Color(0xFFFFB300),
    deep = Color(0xFF8C5800),
    rim = Color(0xFFFFDF6B),
    highlight = Color(0xFFFFF3B0),
  )
  com.example.data.LeagueFamily.PLATINUM -> LeaguePalette(
    primary = Color(0xFF26D7C4),
    deep = Color(0xFF0A665E),
    rim = Color(0xFF88F7EC),
    highlight = Color(0xFFC8FFF8),
  )
  com.example.data.LeagueFamily.DIAMOND -> LeaguePalette(
    primary = Color(0xFF4BA3FF),
    deep = Color(0xFF14428A),
    rim = Color(0xFF9CD0FF),
    highlight = Color(0xFFE0F2FF),
  )
  com.example.data.LeagueFamily.CROWN -> LeaguePalette(
    primary = Color(0xFFB55CFF),
    deep = Color(0xFF56158C),
    rim = Color(0xFFE1A8FF),
    highlight = Color(0xFFF5DBFF),
  )
  com.example.data.LeagueFamily.CHAMPION -> LeaguePalette(
    primary = Color(0xFFFF4545),
    deep = Color(0xFF7D0E1B),
    rim = Color(0xFFFFCA28),
    highlight = Color(0xFFFF9C9C),
  )
  com.example.data.LeagueFamily.CONQUEROR -> LeaguePalette(
    primary = Color(0xFFFF8F00),
    deep = Color(0xFF5C1900),
    rim = Color(0xFFFFE57F),
    highlight = Color(0xFFFFF8E1),
  )
}

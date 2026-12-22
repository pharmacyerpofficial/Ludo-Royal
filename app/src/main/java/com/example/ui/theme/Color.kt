package com.example.ui.theme

import androidx.compose.ui.graphics.Color
import com.example.game.PlayerColor

// Ultra-Bright Daylight Toy-Box Palette (ZERO dark purple or dark navy backgrounds!)
val ArenaBackground = Color(0xFF38BDF8)
val ArenaBackgroundDeep = Color(0xFFBAE6FD)
val ArenaSurface = Color(0xFFFFFFFF) // Glossy Pure White
val ArenaSurfaceElevated = Color(0xFFFFFDF7) // Vanilla Cream
val ArenaOutline = Color(0xFFF59E0B) // Sunny Gold border
val ArenaTextPrimary = Color(0xFF1E293B) // High-contrast Dark Slate ink
val ArenaTextSecondary = Color(0xFF475569) // Crisp Slate secondary ink

// Bright Daylight Sky & Structural Tokens
val ToyboxSkyTop = Color(0xFF38BDF8) // #38BDF8 Sunny Sky Blue
val ToyboxSkyMid = Color(0xFFBAE6FD) // #BAE6FD Soft Airy Sky
val ToyboxSkyBottom = Color(0xFFFEF9C3) // #FEF9C3 Warm Daylight Cream
val ToyboxSunnyGold = Color(0xFFF59E0B) // #F59E0B Sunny Gold frame border
val ToyboxSunnyGoldFill = Color(0xFFFACC15) // #FACC15 Bright Yellow fill
val ToyboxSunnyGoldLip = Color(0xFFD97706) // #D97706 Warm Amber lip
val ToyboxAmberDropShadow = Color(0x40D97706) // rgba(217, 119, 6, 0.25)
val ToyboxVanillaCream = Color(0xFFFFFDF7) // #FFFDF7
val ToyboxPuffyWhite = Color(0xFFFFFFFF) // #FFFFFF
val ToyboxPuffyIceBlue = Color(0xFFF0F9FF) // Soft sky tint inside white tiles
val ToyboxPuffyLip = Color(0xFFCBD5E1) // Bright silver-sky lip for white tiles
val ToyboxCandyGreen = Color(0xFF4ADE80) // #4ADE80 Candy Green
val ToyboxCandyGreenLip = Color(0xFF16A34A)
val ToyboxCandyOrange = Color(0xFFFB923C) // #FB923C Juicy Orange
val ToyboxCandyOrangeLip = Color(0xFFEA580C)
val ToyboxCherryRed = Color(0xFFF87171) // #F87171 Cherry Red
val ToyboxCherryRedLip = Color(0xFFDC2626)
val ToyboxStickerInk = Color(0xFF1E293B) // Crisp Dark Slate ink

// Left-to-Right Expanding VIBGYOR Rainbow System (high-luminance daylight spectrum)
val VibgyorLavender = Color(0xFFC084FC) // V - Bright Lavender
val VibgyorSkyBlue = Color(0xFF60A5FA)  // I - Sky Blue
val VibgyorCyan = Color(0xFF22D3EE)     // B - Cyan
val VibgyorGreen = Color(0xFF4ADE80)    // G - Candy Green
val VibgyorYellow = Color(0xFFFACC15)   // Y - Sunny Yellow
val VibgyorOrange = Color(0xFFFB923C)   // O - Juicy Orange
val VibgyorRed = Color(0xFFF87171)      // R - Cherry Red

val VIBGYOR_COLORS: List<Color> = listOf(
  VibgyorLavender,
  VibgyorSkyBlue,
  VibgyorCyan,
  VibgyorGreen,
  VibgyorYellow,
  VibgyorOrange,
  VibgyorRed,
)

/** Returns the exact VIBGYOR rainbow color evenly distributed across `count` left-to-right items. */
fun vibgyorColorAt(index: Int, count: Int): Color {
  if (count <= 1) return VibgyorRed
  val pos = (index.coerceIn(0, count - 1).toFloat() / (count - 1).toFloat()) * (VIBGYOR_COLORS.size - 1)
  return VIBGYOR_COLORS[pos.toInt().coerceIn(0, VIBGYOR_COLORS.lastIndex)]
}

/** Returns high-contrast text/icon ink color for a given VIBGYOR tile surface. */
fun vibgyorInkFor(color: Color): Color {
  // Light luminance surfaces (Yellow, Cyan, Green) use crisp dark-slate ink for maximum daylight legibility
  return when (color) {
    VibgyorYellow, VibgyorCyan, VibgyorGreen -> ToyboxStickerInk
    else -> Color.White
  }
}

// Legacy structural token names mapped to bright daylight values so ALL screens instantly brighten!
val ToyboxPanelTop = Color(0xFFFFFFFF)
val ToyboxPanelBottom = Color(0xFFFFFDF7)
val ToyboxPanelBorder = Color(0xFFF59E0B)
val ToyboxShadowNavy = Color(0x40D97706) // Soft warm golden shadow instead of dark navy!
val ToyboxHighlightTop = Color(0xAAFFFFFF)
val ToyboxGoldLip = Color(0xFFD97706)
val ToyboxGoldHighlight = Color(0xFFFEF08A)
val ToyboxBlueLip = Color(0xFF2563EB)
val ToyboxGreenLip = Color(0xFF16A34A)
val ToyboxPurpleLip = Color(0xFF9333EA)
val ToyboxRedLip = Color(0xFFDC2626)
val ToyboxIndigoLip = Color(0xFF3B82F6)

// Collectible Rarity Colors (bright daylight edition)
val RarityCommonGreen = Color(0xFF4ADE80)
val RarityRareBlue = Color(0xFF38BDF8)
val RarityEpicPurple = Color(0xFFC084FC)
val RarityLegendaryGold = Color(0xFFF59E0B)

// Classic Board Palette
val BoardFrameColor = Color(0xFFF59E0B)
val BoardPaper = Color(0xFFFFFDF7)
val BoardGridLine = Color(0xFFD9D3C7)
val BoardStarTint = Color(0xFFFEF3C7)
val BoardStarIcon = Color(0xFFD97706)

// Brand Accents
val GoldAccent = Color(0xFFF59E0B)
val GoldInk = Color(0xFFB45309) // WCAG AA amber text on white/cream
val GoldInkDeep = Color(0xFF92400E) // High-contrast amber text on #FEF3C7 pills
val GoldContainer = Color(0xFFFEF3C7)
val MintSuccess = Color(0xFF16A34A)

// Ludo Player Colors
data class PlayerPalette(
  val primary: Color,
  val deep: Color,
  val soft: Color,
  val highlight: Color,
  val onPrimary: Color,
)

val RedPalette = PlayerPalette(
  primary = Color(0xFFEF4444),
  deep = Color(0xFFB91C1C),
  soft = Color(0xFFFEE2E2),
  highlight = Color(0xFFFCA5A5),
  onPrimary = Color.White,
)

val GreenPalette = PlayerPalette(
  primary = Color(0xFF22C55E),
  deep = Color(0xFF15803D),
  soft = Color(0xFFDCFCE7),
  highlight = Color(0xFF86EFAC),
  onPrimary = Color.White,
)

val YellowPalette = PlayerPalette(
  primary = Color(0xFFFACC15),
  deep = Color(0xFFD97706),
  soft = Color(0xFFFEF9C3),
  highlight = Color(0xFFFEF08A),
  onPrimary = Color(0xFF1E293B),
)

val BluePalette = PlayerPalette(
  primary = Color(0xFF3B82F6),
  deep = Color(0xFF1D4ED8),
  soft = Color(0xFFDBEAFE),
  highlight = Color(0xFF93C5FD),
  onPrimary = Color.White,
)

val PurplePalette = PlayerPalette(
  primary = Color(0xFFA855F7),
  deep = Color(0xFF7E22CE),
  soft = Color(0xFFF3E8FF),
  highlight = Color(0xFFD8B4FE),
  onPrimary = Color.White,
)

val CyanPalette = PlayerPalette(
  primary = Color(0xFF06B6D4),
  deep = Color(0xFF0E7490),
  soft = Color(0xFFCFFAFE),
  highlight = Color(0xFF67E8F9),
  onPrimary = Color.White,
)

val OrangePalette = PlayerPalette(
  primary = Color(0xFFF97316),
  deep = Color(0xFFC2410C),
  soft = Color(0xFFFFEDD5),
  highlight = Color(0xFFFDBA74),
  onPrimary = Color.White,
)

val PinkPalette = PlayerPalette(
  primary = Color(0xFFEC4899),
  deep = Color(0xFFBE185D),
  soft = Color(0xFFFCE7F3),
  highlight = Color(0xFFF9A8D4),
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
    primary = Color(0xFFD97706),
    deep = Color(0xFF92400E),
    rim = Color(0xFFFCD34D),
    highlight = Color(0xFFFEF3C7),
  )
  com.example.data.LeagueFamily.SILVER -> LeaguePalette(
    primary = Color(0xFF94A3B8),
    deep = Color(0xFF475569),
    rim = Color(0xFFE2E8F0),
    highlight = Color(0xFFF8FAFC),
  )
  com.example.data.LeagueFamily.GOLD -> LeaguePalette(
    primary = Color(0xFFF59E0B),
    deep = Color(0xFFB45309),
    rim = Color(0xFFFDE047),
    highlight = Color(0xFFFEF9C3),
  )
  com.example.data.LeagueFamily.PLATINUM -> LeaguePalette(
    primary = Color(0xFF22D3EE),
    deep = Color(0xFF0891B2),
    rim = Color(0xFFA5F3FC),
    highlight = Color(0xFFECFEFF),
  )
  com.example.data.LeagueFamily.DIAMOND -> LeaguePalette(
    primary = Color(0xFF60A5FA),
    deep = Color(0xFF2563EB),
    rim = Color(0xFFBFDBFE),
    highlight = Color(0xFFEFF6FF),
  )
  com.example.data.LeagueFamily.CROWN -> LeaguePalette(
    primary = Color(0xFFC084FC),
    deep = Color(0xFF9333EA),
    rim = Color(0xFFE9D5FF),
    highlight = Color(0xFFFAF5FF),
  )
  com.example.data.LeagueFamily.CHAMPION -> LeaguePalette(
    primary = Color(0xFFF87171),
    deep = Color(0xFFDC2626),
    rim = Color(0xFFFDE047),
    highlight = Color(0xFFFEE2E2),
  )
  com.example.data.LeagueFamily.CONQUEROR -> LeaguePalette(
    primary = Color(0xFFFB923C),
    deep = Color(0xFFEA580C),
    rim = Color(0xFFFEF08A),
    highlight = Color(0xFFFFF7ED),
  )
}

package com.example.ui

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.AutoAwesome
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Diamond
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material.icons.rounded.Pets
import androidx.compose.material.icons.rounded.RocketLaunch
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material.icons.rounded.WorkspacePremium
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import com.example.game.PlayerColor

internal data class AvatarOption(
  val id: Int,
  val title: String,
  val icon: ImageVector,
  val color: PlayerColor,
)

internal val AVATAR_OPTIONS: List<AvatarOption> = listOf(
  AvatarOption(0, "Trophy", Icons.Rounded.EmojiEvents, PlayerColor.YELLOW),
  AvatarOption(1, "Lucky Die", Icons.Rounded.Casino, PlayerColor.RED),
  AvatarOption(2, "Star", Icons.Rounded.Star, PlayerColor.BLUE),
  AvatarOption(3, "Lightning", Icons.Rounded.Bolt, PlayerColor.GREEN),
  AvatarOption(4, "Shield", Icons.Rounded.Shield, PlayerColor.PURPLE),
  AvatarOption(5, "Rocket", Icons.Rounded.RocketLaunch, PlayerColor.CYAN),
  AvatarOption(6, "Blaze", Icons.Rounded.LocalFireDepartment, PlayerColor.ORANGE),
  AvatarOption(7, "Spark", Icons.Rounded.AutoAwesome, PlayerColor.PINK),
  AvatarOption(8, "Crystal", Icons.Rounded.Diamond, PlayerColor.CYAN),
  AvatarOption(9, "Lion", Icons.Rounded.Pets, PlayerColor.YELLOW),
  AvatarOption(10, "Crown", Icons.Rounded.WorkspacePremium, PlayerColor.PURPLE),
  AvatarOption(11, "Arcade", Icons.Rounded.SportsEsports, PlayerColor.GREEN),
)

internal val AVATAR_ICONS: List<Pair<ImageVector, PlayerColor>> =
  AVATAR_OPTIONS.map { it.icon to it.color }

internal data class DiceSkinOption(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val swatchColor: Color,
  val accentColor: Color,
)

internal val DICE_SKIN_OPTIONS: List<DiceSkinOption> = listOf(
  DiceSkinOption(
    id = "dice_ivory",
    title = "Ivory Classic",
    subtitle = "Crisp cream tabletop die",
    cost = 0,
    swatchColor = Color(0xFFFFFCF5),
    accentColor = Color(0xFF1E2448),
  ),
  DiceSkinOption(
    id = "dice_slate",
    title = "Royal Slate",
    subtitle = "Brushed slate blue with silver pips",
    cost = 0,
    swatchColor = Color(0xFF2D3958),
    accentColor = Color(0xFFE3ECFF),
  ),
  DiceSkinOption(
    id = "dice_walnut",
    title = "Warm Walnut",
    subtitle = "Carved oak wood with cream pips",
    cost = 0,
    swatchColor = Color(0xFF6D4023),
    accentColor = Color(0xFFFFF4DC),
  ),
  DiceSkinOption(
    id = "dice_ruby",
    title = "Ruby Crimson",
    subtitle = "Deep crimson die with ivory pips",
    cost = 140,
    swatchColor = Color(0xFFD32F2F),
    accentColor = Color(0xFFFFF8E1),
  ),
  DiceSkinOption(
    id = "dice_gold",
    title = "Royal Gold",
    subtitle = "Brushed golden metallic die",
    cost = 150,
    swatchColor = Color(0xFFFFD54F),
    accentColor = Color(0xFF3E2723),
  ),
  DiceSkinOption(
    id = "dice_emerald",
    title = "Emerald Jade",
    subtitle = "Rich casino jade die with crisp pips",
    cost = 160,
    swatchColor = Color(0xFF1B8E5A),
    accentColor = Color(0xFFE8FFF4),
  ),
  DiceSkinOption(
    id = "dice_sapphire",
    title = "Sapphire Frost",
    subtitle = "Royal azure die with gold ace pip",
    cost = 180,
    swatchColor = Color(0xFF1565C0),
    accentColor = Color(0xFFE3F2FD),
  ),
  DiceSkinOption(
    id = "dice_dark",
    title = "Obsidian Onyx",
    subtitle = "Dark slate die with gold pips",
    cost = 200,
    swatchColor = Color(0xFF1E2448),
    accentColor = Color(0xFFFFCA28),
  ),
  DiceSkinOption(
    id = "dice_neon",
    title = "Cyber Neon",
    subtitle = "Glowing cyan circuit-edge die",
    cost = 240,
    swatchColor = Color(0xFF0D1224),
    accentColor = Color(0xFF00F5D4),
  ),
  DiceSkinOption(
    id = "dice_rose",
    title = "Rose Quartz",
    subtitle = "Pastel rose finish with wine pips",
    cost = 280,
    swatchColor = Color(0xFFF8BBD0),
    accentColor = Color(0xFF560027),
  ),
)

internal fun diceSkinTitle(diceThemeId: String): String {
  return DICE_SKIN_OPTIONS.firstOrNull { it.id == diceThemeId }?.title ?: "Ivory Classic"
}

internal fun avatarOptionFor(avatarId: Int): AvatarOption {
  return AVATAR_OPTIONS[avatarId.coerceIn(AVATAR_OPTIONS.indices)]
}

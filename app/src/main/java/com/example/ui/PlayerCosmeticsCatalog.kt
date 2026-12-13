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
import com.example.data.CoinEconomyCatalog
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
  val badgeLabel: String,
  val swatchColor: Color,
  val accentColor: Color,
  val rankRewardId: String? = null,
  val rankRequirementLabel: String? = null,
)

internal val DICE_SKIN_OPTIONS: List<DiceSkinOption> = listOf(
  DiceSkinOption(
    id = "dice_ivory",
    title = "Ivory Classic",
    subtitle = "Crisp cream tabletop die",
    cost = 0,
    badgeLabel = "Classic",
    swatchColor = Color(0xFFFFFCF5),
    accentColor = Color(0xFF1E2448),
  ),
  DiceSkinOption(
    id = "dice_slate",
    title = "Royal Slate",
    subtitle = "Brushed slate blue with silver pips",
    cost = 0,
    badgeLabel = "Classic",
    swatchColor = Color(0xFF2D3958),
    accentColor = Color(0xFFE3ECFF),
  ),
  DiceSkinOption(
    id = "dice_walnut",
    title = "Warm Walnut Wood",
    subtitle = "Hand-carved walnut grain with cream pips",
    cost = 0,
    badgeLabel = "Wood",
    swatchColor = Color(0xFF6D4023),
    accentColor = Color(0xFFFFF4DC),
  ),
  DiceSkinOption(
    id = "dice_bamboo_carved",
    title = "Carved Bamboo",
    subtitle = "Warm golden bamboo grain & burned-oak pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_bamboo_carved"),
    badgeLabel = "Wood",
    swatchColor = Color(0xFFC89B54),
    accentColor = Color(0xFF3A230C),
  ),
  DiceSkinOption(
    id = "dice_teak_amber",
    title = "Teak Amber Wood",
    subtitle = "Oiled Burmese teakwood with ivory inlay",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_teak_amber"),
    badgeLabel = "Wood",
    swatchColor = Color(0xFF8C4A22),
    accentColor = Color(0xFFFFE7BE),
  ),
  DiceSkinOption(
    id = "dice_ruby",
    title = "Ruby Crimson",
    subtitle = "Deep crimson die with ivory pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_ruby"),
    badgeLabel = "Gem",
    swatchColor = Color(0xFFD32F2F),
    accentColor = Color(0xFFFFF8E1),
  ),
  DiceSkinOption(
    id = "dice_emerald",
    title = "Emerald Jade",
    subtitle = "Rich casino jade die with crisp pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_emerald"),
    badgeLabel = "Gem",
    swatchColor = Color(0xFF1B8E5A),
    accentColor = Color(0xFFE8FFF4),
  ),
  DiceSkinOption(
    id = "dice_rose",
    title = "Rose Quartz",
    subtitle = "Pastel rose finish with wine pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_rose"),
    badgeLabel = "Quartz",
    swatchColor = Color(0xFFF8BBD0),
    accentColor = Color(0xFF560027),
  ),
  DiceSkinOption(
    id = "dice_cyber_pink",
    title = "Cyber Magenta Neon",
    subtitle = "Dark synth core with hot-pink laser edge glow",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_cyber_pink"),
    badgeLabel = "Neon",
    swatchColor = Color(0xFF1A092E),
    accentColor = Color(0xFFFF2E93),
  ),
  DiceSkinOption(
    id = "dice_rosewood_gold",
    title = "Rosewood & Brass",
    subtitle = "Fine red rosewood with burnished brass pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_rosewood_gold"),
    badgeLabel = "Wood",
    swatchColor = Color(0xFF5A1E1B),
    accentColor = Color(0xFFFFD54F),
  ),
  DiceSkinOption(
    id = "dice_sapphire",
    title = "Sapphire Frost",
    subtitle = "Royal azure die with gold ace pip",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_sapphire"),
    badgeLabel = "Gem",
    swatchColor = Color(0xFF1565C0),
    accentColor = Color(0xFFE3F2FD),
  ),
  DiceSkinOption(
    id = "dice_neon",
    title = "Cyber Cyan Neon",
    subtitle = "Glowing cyan circuit-edge neon die",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_neon"),
    badgeLabel = "Neon",
    swatchColor = Color(0xFF0D1224),
    accentColor = Color(0xFF00F5D4),
  ),
  DiceSkinOption(
    id = "dice_ebony_inlay",
    title = "Ebony Pearl Inlay",
    subtitle = "25-Win Masterwork • Aged black ebony & pearl pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_ebony_inlay"),
    badgeLabel = "Wood 25W",
    swatchColor = Color(0xFF281B14),
    accentColor = Color(0xFFF7E7CE),
  ),
  DiceSkinOption(
    id = "dice_gold",
    title = "Royal Bullion Gold",
    subtitle = "25-Win Masterwork • Solid brushed gold finish",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_gold"),
    badgeLabel = "25-Win",
    swatchColor = Color(0xFFFFD54F),
    accentColor = Color(0xFF3E2723),
  ),
  DiceSkinOption(
    id = "dice_dark",
    title = "Obsidian Mythic",
    subtitle = "30-Win Legend • Matte black onyx with 24k pips",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("dice_dark"),
    badgeLabel = "Mythic",
    swatchColor = Color(0xFF1E2448),
    accentColor = Color(0xFFFFCA28),
  ),
  DiceSkinOption(
    id = "dice_plasma_volt",
    title = "Plasma Volt Neon",
    subtitle = "Rank Exclusive • Reach Platinum I (1,180 Trophies)",
    cost = 0,
    badgeLabel = "Platinum I",
    swatchColor = Color(0xFF110A2B),
    accentColor = Color(0xFFB5FF2B),
    rankRewardId = "rank_platinum_1",
    rankRequirementLabel = "Platinum I",
  ),
  DiceSkinOption(
    id = "dice_dragon_wood",
    title = "Imperial Dragonwood",
    subtitle = "Rank Exclusive • Reach Crown I (3,150 Trophies)",
    cost = 0,
    badgeLabel = "Crown I",
    swatchColor = Color(0xFF471610),
    accentColor = Color(0xFFFFB300),
    rankRewardId = "rank_crown_1",
    rankRequirementLabel = "Crown I",
  ),
)

internal data class BoardSkinOption(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val badgeLabel: String,
  val swatchColor: Color,
  val accentColor: Color,
  val rankRewardId: String? = null,
  val rankRequirementLabel: String? = null,
)

internal val BOARD_SKIN_OPTIONS: List<BoardSkinOption> = listOf(
  BoardSkinOption(
    id = "board_classic_wood",
    title = "Classic Wood",
    subtitle = "Warm oiled oak & carved mahogany frame",
    cost = 0,
    badgeLabel = "Wood",
    swatchColor = Color(0xFF4F2D17),
    accentColor = Color(0xFFD4A359),
  ),
  BoardSkinOption(
    id = "board_futuristic_neon",
    title = "Neon Futuristic",
    subtitle = "Cyberpunk carbon grid with glowing cyan trim",
    cost = 0,
    badgeLabel = "Neon",
    swatchColor = Color(0xFF0C1228),
    accentColor = Color(0xFF00F5D4),
  ),
  BoardSkinOption(
    id = "board_royal_marble",
    title = "Royal Marble",
    subtitle = "Cream Carrara marble with veined 24k gold inlay",
    cost = 0,
    badgeLabel = "Marble",
    swatchColor = Color(0xFFF6F1E7),
    accentColor = Color(0xFFFFD54F),
  ),
  BoardSkinOption(
    id = "board_candy",
    title = "Candy Kingdom",
    subtitle = "Frosted strawberry glaze & sugar sprinkles",
    cost = 0,
    badgeLabel = "Candy",
    swatchColor = Color(0xFFD94A88),
    accentColor = Color(0xFFFFD6E8),
  ),
  BoardSkinOption(
    id = "board_classic",
    title = "Classic Parchment",
    subtitle = "Traditional warm ivory tournament board",
    cost = 0,
    badgeLabel = "Classic",
    swatchColor = Color(0xFFFFFDF7),
    accentColor = Color(0xFFD9D3C7),
  ),
  BoardSkinOption(
    id = "board_emerald",
    title = "Emerald Felt",
    subtitle = "Rich tabletop casino felt surface",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_emerald"),
    badgeLabel = "Felt",
    swatchColor = Color(0xFF154B37),
    accentColor = Color(0xFF2EE59D),
  ),
  BoardSkinOption(
    id = "board_crimson",
    title = "Crimson Velvet",
    subtitle = "Imperial ruby baize with burnished gold trim",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_crimson"),
    badgeLabel = "Velvet",
    swatchColor = Color(0xFF531222),
    accentColor = Color(0xFFFFB74D),
  ),
  BoardSkinOption(
    id = "board_ocean",
    title = "Ocean Sapphire",
    subtitle = "Deep cerulean marine table with coral sheen",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_ocean"),
    badgeLabel = "Marine",
    swatchColor = Color(0xFF0F3558),
    accentColor = Color(0xFF4FC3F7),
  ),
  BoardSkinOption(
    id = "board_cyber_magenta",
    title = "Cyber Synthwave",
    subtitle = "Neon magenta & cyan synth grid with laser rails",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_cyber_magenta"),
    badgeLabel = "Neon",
    swatchColor = Color(0xFF170929),
    accentColor = Color(0xFFFF2E93),
  ),
  BoardSkinOption(
    id = "board_plasma_violet",
    title = "Plasma Volt Arena",
    subtitle = "Electric violet cyber matrix with volt-lime glow",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_plasma_violet"),
    badgeLabel = "Neon",
    swatchColor = Color(0xFF0E0826),
    accentColor = Color(0xFFB5FF2B),
  ),
  BoardSkinOption(
    id = "board_royal_mahogany",
    title = "Royal Mahogany",
    subtitle = "Handcrafted dark mahogany heartwood & brass inlay",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_royal_mahogany"),
    badgeLabel = "Wood",
    swatchColor = Color(0xFF3E1A11),
    accentColor = Color(0xFFE6B566),
  ),
  BoardSkinOption(
    id = "board_obsidian_marble",
    title = "Obsidian Marble",
    subtitle = "25-Win Masterwork • Veined black marble & gold leaf",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_obsidian_marble"),
    badgeLabel = "25-Win",
    swatchColor = Color(0xFF151822),
    accentColor = Color(0xFFFFD54F),
  ),
  BoardSkinOption(
    id = "board_midnight",
    title = "Midnight Sovereign",
    subtitle = "30-Win Legend • Royal obsidian palace & gilded grid",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("board_midnight"),
    badgeLabel = "Mythic",
    swatchColor = Color(0xFF161B38),
    accentColor = Color(0xFFFFCA28),
  ),
  BoardSkinOption(
    id = "board_imperial_jade",
    title = "Imperial Jade",
    subtitle = "Rank Exclusive • Reach Gold I (650 Trophies)",
    cost = 0,
    badgeLabel = "Gold I",
    swatchColor = Color(0xFF0C362B),
    accentColor = Color(0xFFFFCA28),
    rankRewardId = "rank_gold_1",
    rankRequirementLabel = "Gold I",
  ),
  BoardSkinOption(
    id = "board_conqueror_palace",
    title = "Conqueror Palace",
    subtitle = "Rank Exclusive • Reach Conqueror (4,700 Trophies)",
    cost = 0,
    badgeLabel = "Conqueror",
    swatchColor = Color(0xFF210E36),
    accentColor = Color(0xFFFFE066),
    rankRewardId = "rank_conqueror",
    rankRequirementLabel = "Conqueror",
  ),
)

internal fun boardSkinTitle(themeId: String): String {
  return BOARD_SKIN_OPTIONS.firstOrNull { it.id == themeId }?.title ?: "Classic Parchment"
}

internal data class TokenSkinOption(
  val id: String,
  val title: String,
  val subtitle: String,
  val cost: Int,
  val swatchColor: Color,
  val accentColor: Color,
  val questRewardHint: String? = null,
  val rankRewardId: String? = null,
  val rankRequirementLabel: String? = null,
)

internal val TOKEN_SKIN_OPTIONS: List<TokenSkinOption> = listOf(
  TokenSkinOption(
    id = "token_classic",
    title = "Classic Disc",
    subtitle = "Traditional glossy Ludo ring",
    cost = 0,
    swatchColor = Color(0xFF1D234A),
    accentColor = Color(0xFFFFCA28),
  ),
  TokenSkinOption(
    id = "token_chess_pawn",
    title = "Chess Pawn",
    subtitle = "Staunton pawn • Promotes on Goal",
    cost = 0,
    swatchColor = Color(0xFF1D234A),
    accentColor = Color(0xFFFFCA28),
  ),
  TokenSkinOption(
    id = "token_celestial_lotus",
    title = "Celestial Lotus",
    subtitle = "8-petal golden lotus crest (Win 3 Online Quests)",
    cost = 0,
    swatchColor = Color(0xFF18224A),
    accentColor = Color(0xFFFFCA28),
    questRewardHint = "Quest",
  ),
  TokenSkinOption(
    id = "token_candy_swirl",
    title = "Candy Swirl",
    subtitle = "Peppermint sugar glaze disc (Capture 4 Quests)",
    cost = 0,
    swatchColor = Color(0xFF3E1832),
    accentColor = Color(0xFFFF85B3),
    questRewardHint = "Quest",
  ),
  TokenSkinOption(
    id = "token_chess_knight",
    title = "Chess Knight",
    subtitle = "Carved royal stallion piece",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_chess_knight"),
    swatchColor = Color(0xFF1D234A),
    accentColor = Color(0xFFFFCA28),
  ),
  TokenSkinOption(
    id = "token_royal_gem",
    title = "Royal Diamond",
    subtitle = "Faceted crystal octagon",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_royal_gem"),
    swatchColor = Color(0xFF1A2246),
    accentColor = Color(0xFF81D4FA),
  ),
  TokenSkinOption(
    id = "token_star_emblem",
    title = "Star Medallion",
    subtitle = "Gold-rimmed royal star crest",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_star_emblem"),
    swatchColor = Color(0xFF281F0C),
    accentColor = Color(0xFFFFCA28),
  ),
  TokenSkinOption(
    id = "token_chess_king",
    title = "Chess King",
    subtitle = "Crowned grandmaster piece",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_chess_king"),
    swatchColor = Color(0xFF1D234A),
    accentColor = Color(0xFFFFCA28),
  ),
  TokenSkinOption(
    id = "token_cyber_neon",
    title = "Cyber Neon",
    subtitle = "Dark core with glowing plasma ring",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_cyber_neon"),
    swatchColor = Color(0xFF0D1224),
    accentColor = Color(0xFF00F5D4),
  ),
  TokenSkinOption(
    id = "token_royal_crown",
    title = "Royal Crown",
    subtitle = "25-Win Masterwork • Three-spire gold coronet",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_royal_crown"),
    swatchColor = Color(0xFF38193B),
    accentColor = Color(0xFFFFD54F),
  ),
  TokenSkinOption(
    id = "token_obsidian_gold",
    title = "Obsidian Crest",
    subtitle = "35-Win Flagship • Black onyx inlaid with royal gold",
    cost = CoinEconomyCatalog.PAID_SHOP_COSTS.getValue("token_obsidian_gold"),
    swatchColor = Color(0xFF121526),
    accentColor = Color(0xFFFFD54F),
  ),
  TokenSkinOption(
    id = "token_platinum_crest",
    title = "Silver Vanguard",
    subtitle = "Rank Exclusive • Reach Silver I (300 Trophies)",
    cost = 0,
    swatchColor = Color(0xFF283344),
    accentColor = Color(0xFFE2E8F0),
    rankRewardId = "rank_silver_1",
    rankRequirementLabel = "Silver I",
  ),
  TokenSkinOption(
    id = "token_diamond_prism",
    title = "Diamond Prism",
    subtitle = "Rank Exclusive • Reach Diamond I (1,950 Trophies)",
    cost = 0,
    swatchColor = Color(0xFF0E2F4F),
    accentColor = Color(0xFF7DD3FC),
    rankRewardId = "rank_diamond_1",
    rankRequirementLabel = "Diamond I",
  ),
  TokenSkinOption(
    id = "token_champion_aegis",
    title = "Champion Aegis",
    subtitle = "Rank Exclusive • Reach Champion I (4,100 Trophies)",
    cost = 0,
    swatchColor = Color(0xFF4D0E1F),
    accentColor = Color(0xFFFFD54F),
    rankRewardId = "rank_champion_1",
    rankRequirementLabel = "Champion I",
  ),
)

internal fun tokenSkinTitle(tokenStyleId: String): String {
  return TOKEN_SKIN_OPTIONS.firstOrNull { it.id == tokenStyleId }?.title ?: "Classic Disc"
}

internal fun diceSkinTitle(diceThemeId: String): String {
  return DICE_SKIN_OPTIONS.firstOrNull { it.id == diceThemeId }?.title ?: "Ivory Classic"
}

internal fun avatarOptionFor(avatarId: Int): AvatarOption {
  return AVATAR_OPTIONS[avatarId.coerceIn(AVATAR_OPTIONS.indices)]
}

package com.example.data

object CoinEconomyCatalog {
  const val INITIAL_STARTER_COINS = 250

  val STARTER_BOARD_IDS: Set<String> = setOf(
    "board_classic",
    "board_classic_wood",
    "board_futuristic_neon",
    "board_royal_marble",
    "board_candy",
  )

  val STARTER_DICE_IDS: Set<String> = setOf(
    "dice_ivory",
    "dice_slate",
    "dice_walnut",
  )

  val STARTER_TOKEN_IDS: Set<String> = setOf(
    "token_classic",
    "token_chess_pawn",
  )

  val STARTER_FREE_ITEMS: Set<String> =
    STARTER_BOARD_IDS + STARTER_DICE_IDS + STARTER_TOKEN_IDS

  val PAID_AVATAR_ID_BY_ITEM: Map<String, Int> = mapOf(
    "avatar_royal_dragon" to 12,
    "avatar_cyber_fox" to 13,
    "avatar_golden_pharaoh" to 14,
    "avatar_emerald_knight" to 15,
    "avatar_galactic_wizard" to 16,
    "avatar_phoenix_lord" to 17,
    "avatar_diamond_sovereign" to 18,
    "avatar_mythic_emperor" to 19,
  )

  val PAID_AVATAR_ITEM_BY_ID: Map<Int, String> =
    PAID_AVATAR_ID_BY_ITEM.entries.associate { (k, v) -> v to k }

  const val CHAMPION_SHOP_MIN_TROPHIES = 3600
  const val CHAMPION_SHOP_RANK_LABEL = "Champion II"

  val CHESS_PAWN_TOKEN_IDS: Set<String> = setOf(
    "token_chess_pawn",
    "token_champion_chess_pawn",
  )

  // Must match shopCostMap() in firestore.rules and functions/src/shopCatalog.js identically.
  // Progression ladder spans accessible entry items (420-650) up to Champion Chess (4000).
  val PAID_SHOP_COSTS: Map<String, Int> = mapOf(
    // Board themes (standard, neon, wood, luxury & 25-win prestige)
    "board_chess" to 4000,
    "board_emerald" to 450,
    "board_sunset_amber" to 520,
    "board_crimson" to 650,
    "board_jade_dragon" to 820,
    "board_ocean" to 950,
    "board_arctic_frost" to 1150,
    "board_velvet_noir" to 1250,
    "board_cyber_magenta" to 1350,
    "board_cherry_blossom" to 1550,
    "board_cyber_circuit" to 1650,
    "board_plasma_violet" to 1750,
    "board_sakura_gold" to 2050,
    "board_royal_mahogany" to 2200,
    "board_obsidian_marble" to 2650,
    "board_galaxy_nebula" to 2850,
    "board_midnight" to 3100,
    "board_celestial_gold" to 3250,
    // Dice designs (carved wooden, neon circuit, gemstone & 25-win bullion)
    "dice_bamboo_carved" to 420,
    "dice_teak_amber" to 580,
    "dice_jade_carved" to 640,
    "dice_obsidian_flame" to 720,
    "dice_ruby" to 780,
    "dice_emerald" to 980,
    "dice_cyber_holo" to 1080,
    "dice_rose" to 1150,
    "dice_cyber_pink" to 1350,
    "dice_amethyst" to 1480,
    "dice_pearl_gold" to 1520,
    "dice_rosewood_gold" to 1600,
    "dice_sapphire" to 1850,
    "dice_jade_imperial" to 2050,
    "dice_neon" to 2150,
    "dice_lava_ember" to 2350,
    "dice_ebony_inlay" to 2550,
    "dice_starlight_prism" to 2750,
    "dice_gold" to 2900,
    "dice_dark" to 3300,
    // Token pieces
    "token_chess_knight" to 450,
    "token_samurai_helm" to 620,
    "token_royal_gem" to 700,
    "token_golden_shield" to 880,
    "token_star_emblem" to 1050,
    "token_dragon_orb" to 1200,
    "token_chess_king" to 1450,
    "token_emerald_orb" to 1680,
    "token_cyber_blade" to 1750,
    "token_cyber_neon" to 1950,
    "token_celestial_trident" to 2250,
    "token_royal_crown" to 2500,
    "token_phoenix_crest" to 2950,
    "token_astral_monarch" to 3150,
    "token_obsidian_gold" to 3500,
    // Champion-rank Black & White Chess Die & Small Pawn (sold separately, 4,000 Coins each)
    "dice_chess_bw" to 4000,
    "token_champion_chess_pawn" to 4000,
    // Paid Avatar Emblems (indices 12..19)
    "avatar_royal_dragon" to 500,
    "avatar_cyber_fox" to 680,
    "avatar_golden_pharaoh" to 900,
    "avatar_emerald_knight" to 1150,
    "avatar_galactic_wizard" to 1450,
    "avatar_phoenix_lord" to 1800,
    "avatar_diamond_sovereign" to 2300,
    "avatar_mythic_emperor" to 2800,
  )

  val SHOP_MIN_TROPHIES_BY_ITEM: Map<String, Int> = mapOf(
    "board_chess" to CHAMPION_SHOP_MIN_TROPHIES,
    "dice_chess_bw" to CHAMPION_SHOP_MIN_TROPHIES,
    "token_champion_chess_pawn" to CHAMPION_SHOP_MIN_TROPHIES,
  )

  // Must match shopRequiredWins() in firestore.rules and functions/src/shopCatalog.js identically.
  val SHOP_MIN_WINS_BY_ITEM: Map<String, Int> = mapOf(
    "board_obsidian_marble" to 25,
    "board_midnight" to 30,
    "board_celestial_gold" to 30,
    "dice_ebony_inlay" to 25,
    "dice_starlight_prism" to 25,
    "dice_gold" to 25,
    "dice_dark" to 30,
    "token_celestial_trident" to 25,
    "token_royal_crown" to 25,
    "token_phoenix_crest" to 25,
    "token_astral_monarch" to 30,
    "token_obsidian_gold" to 35,
  )

  // Unique token abilities synced with UNIQUE_TOKEN_EFFECTS in functions/src/constants.js.
  val UNIQUE_TOKEN_EFFECTS: Map<String, String> = mapOf(
    "token_chess_pawn" to "CHESS_PROMOTION",
    "token_champion_chess_pawn" to "CHESS_PROMOTION",
    "token_phoenix_crest" to "PHOENIX_ASCEND",
    "token_astral_monarch" to "ASTRAL_CROWN",
    "token_obsidian_gold" to "SOVEREIGN_CROWN",
    "token_celestial_trident" to "TRIDENT_CREST",
    "token_royal_crown" to "ROYAL_CORONATION",
    "token_champion_aegis" to "AEGIS_RADIANCE",
    "token_dragon_orb" to "DRAGON_AWAKEN",
  )

  // Quest-only rewards cannot be bought in the shop.
  val QUEST_EXCLUSIVE_SKIN_IDS: Set<String> = setOf(
    "token_celestial_lotus",
    "token_candy_swirl",
  )

  // Rank-only rewards cannot be bought with Coins; earned strictly by reaching Arena League Tiers.
  val RANK_EXCLUSIVE_ITEM_IDS: Set<String> = setOf(
    "token_platinum_crest",
    "board_imperial_jade",
    "dice_plasma_volt",
    "token_diamond_prism",
    "dice_dragon_wood",
    "token_champion_aegis",
    "board_conqueror_palace",
  )

  val TOURNAMENT_ENTRY_FEES: List<Int> = listOf(40, 100, 200, 500)
  const val MIN_TOURNAMENT_PLAYERS = 4
  const val MAX_TOURNAMENT_PLAYERS = 100
  const val HOST_COINS_PER_PLAYER = 2
  val TOURNAMENT_POD_SIZES: List<Int> = listOf(2, 3, 4)

  fun costOf(itemId: String): Int? = when {
    itemId in STARTER_FREE_ITEMS -> 0
    else -> PAID_SHOP_COSTS[itemId]
  }

  fun isPurchasableInShop(itemId: String): Boolean = itemId in PAID_SHOP_COSTS

  fun requiredTrophiesOf(itemId: String): Int = SHOP_MIN_TROPHIES_BY_ITEM[itemId] ?: 0

  fun requiredWinsOf(itemId: String): Int = SHOP_MIN_WINS_BY_ITEM[itemId] ?: 0

  fun requiredRankLabelOf(itemId: String): String? =
    if (requiredTrophiesOf(itemId) >= CHAMPION_SHOP_MIN_TROPHIES) CHAMPION_SHOP_RANK_LABEL else null

  fun requiredMilestoneLabelOf(itemId: String): String? = when {
    requiredTrophiesOf(itemId) >= CHAMPION_SHOP_MIN_TROPHIES -> CHAMPION_SHOP_RANK_LABEL
    requiredWinsOf(itemId) > 0 -> "${requiredWinsOf(itemId)} Wins"
    else -> null
  }

  fun specialEffectOf(tokenStyleId: String): String? = UNIQUE_TOKEN_EFFECTS[tokenStyleId]

  fun uniqueEffectLabelOf(tokenStyleId: String): String? = when (UNIQUE_TOKEN_EFFECTS[tokenStyleId]) {
    "CHESS_PROMOTION" -> "Promotes to Queen, Knight or Bishop at home"
    "PHOENIX_ASCEND" -> "Phoenix rebirth flame wings & solar halo at home"
    "ASTRAL_CROWN" -> "Starlight orbiting crown halo at home"
    "SOVEREIGN_CROWN" -> "Gilded triple-ring monarch seal at home"
    "TRIDENT_CREST" -> "Sapphire-gold tidal sovereign aura at home"
    "ROYAL_CORONATION" -> "Golden triple coronation glow at home"
    "AEGIS_RADIANCE" -> "Golden shield aura on safe stars & home"
    "DRAGON_AWAKEN" -> "Awakened jade & ember dragon halo at home"
    else -> null
  }

  fun isChessPawnToken(tokenStyleId: String): Boolean = tokenStyleId in CHESS_PAWN_TOKEN_IDS

  fun isUniqueToken(tokenStyleId: String): Boolean = tokenStyleId in UNIQUE_TOKEN_EFFECTS

  fun isRankExclusive(itemId: String): Boolean = itemId in RANK_EXCLUSIVE_ITEM_IDS

  fun avatarIdForShopItem(itemId: String): Int? = PAID_AVATAR_ID_BY_ITEM[itemId]

  fun paidAvatarItemForId(avatarId: Int): String? = PAID_AVATAR_ITEM_BY_ID[avatarId]

  fun isAvatarOwned(avatarId: Int, unlockedItems: Collection<String>): Boolean {
    if (avatarId in 0..LudoStats.MAX_FREE_AVATAR_ID) return true
    val shopId = paidAvatarItemForId(avatarId) ?: return false
    return shopId in unlockedItems
  }

  fun categoryOf(itemId: String): ShopCategory? = when {
    itemId.startsWith("board_") -> ShopCategory.BOARD
    itemId.startsWith("dice_") -> ShopCategory.DICE
    itemId.startsWith("token_") -> ShopCategory.TOKEN
    itemId.startsWith("avatar_") -> ShopCategory.AVATAR
    else -> null
  }

  fun calculateTournamentHostFee(bracketSize: Int): Int {
    if (bracketSize !in MIN_TOURNAMENT_PLAYERS..MAX_TOURNAMENT_PLAYERS) return 0
    return bracketSize * HOST_COINS_PER_PLAYER
  }

  fun calculateTournamentPot(entryFee: Int, bracketSize: Int): Int {
    if (entryFee !in TOURNAMENT_ENTRY_FEES || bracketSize !in MIN_TOURNAMENT_PLAYERS..MAX_TOURNAMENT_PLAYERS) return 0
    return entryFee * bracketSize
  }

  fun calculateChampionPrize(entryFee: Int, bracketSize: Int): Int {
    val pot = calculateTournamentPot(entryFee, bracketSize)
    return (pot * 3) / 4
  }

  fun calculateRunnerUpPrize(entryFee: Int, bracketSize: Int): Int {
    val pot = calculateTournamentPot(entryFee, bracketSize)
    return pot / 4
  }

  fun evaluateRandomMatchReward(
    room: OnlineRoom,
    uid: String,
  ): MatchCoinBreakdown {
    if (room.status != "finished") return MatchCoinBreakdown()
    if (room.matchMode !in setOf("random", "quick")) return MatchCoinBreakdown()
    if (uid !in room.memberUids || room.memberUids.size < 2) return MatchCoinBreakdown()

    val standingIdx = room.standingsUids.indexOf(uid)
    val rank = if (standingIdx >= 0) standingIdx + 1 else 4
    return MatchRewardCalculator.calculate(
      isQuickOnline = true,
      rank = rank,
      earnedFirstOpeningBonus = room.firstOpeningUid == uid,
      earnedFirstHomeBonus = room.firstHomeUid == uid,
    )
  }
}

data class OnlineActionSummary(
  val sixes: Int = 0,
  val captures: Int = 0,
  val homes: Int = 0,
)

data class OnlineDailyQuestSnapshot(
  val dayKey: String,
  val missions: List<DailyMissionProgress>,
  val proofRoomIdsByQuest: Map<String, List<String>>,
  val grandBonusClaimed: Boolean,
  val claimedAchievementIds: Set<String> = emptySet(),
  val claimedRankRewardIds: Set<String> = emptySet(),
  val rewardedAdsClaimedToday: Int = 0,
)

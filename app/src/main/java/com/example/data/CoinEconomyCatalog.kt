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

  // Must match shopCostMap() in firestore.rules identically.
  // Progression ladder spans accessible entry items (420-650) up to 25-Win Grandmaster Masterworks (2500-3500).
  val PAID_SHOP_COSTS: Map<String, Int> = mapOf(
    // Board themes (standard, neon, wood, luxury & 25-win prestige)
    "board_emerald" to 450,
    "board_sunset_amber" to 520,
    "board_crimson" to 650,
    "board_ocean" to 950,
    "board_arctic_frost" to 1150,
    "board_cyber_magenta" to 1350,
    "board_cherry_blossom" to 1550,
    "board_plasma_violet" to 1750,
    "board_royal_mahogany" to 2200,
    "board_obsidian_marble" to 2650,
    "board_galaxy_nebula" to 2850,
    "board_midnight" to 3100,
    // Dice designs (carved wooden, neon circuit, gemstone & 25-win bullion)
    "dice_bamboo_carved" to 420,
    "dice_teak_amber" to 580,
    "dice_jade_carved" to 640,
    "dice_ruby" to 780,
    "dice_emerald" to 980,
    "dice_rose" to 1150,
    "dice_cyber_pink" to 1350,
    "dice_amethyst" to 1480,
    "dice_rosewood_gold" to 1600,
    "dice_sapphire" to 1850,
    "dice_neon" to 2150,
    "dice_lava_ember" to 2350,
    "dice_ebony_inlay" to 2550,
    "dice_gold" to 2900,
    "dice_dark" to 3300,
    // Token pieces
    "token_chess_knight" to 450,
    "token_royal_gem" to 700,
    "token_golden_shield" to 880,
    "token_star_emblem" to 1050,
    "token_chess_king" to 1450,
    "token_emerald_orb" to 1680,
    "token_cyber_neon" to 1950,
    "token_royal_crown" to 2500,
    "token_phoenix_crest" to 2950,
    "token_obsidian_gold" to 3500,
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

  fun isRankExclusive(itemId: String): Boolean = itemId in RANK_EXCLUSIVE_ITEM_IDS

  fun categoryOf(itemId: String): ShopCategory? = when {
    itemId.startsWith("board_") -> ShopCategory.BOARD
    itemId.startsWith("dice_") -> ShopCategory.DICE
    itemId.startsWith("token_") -> ShopCategory.TOKEN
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
)

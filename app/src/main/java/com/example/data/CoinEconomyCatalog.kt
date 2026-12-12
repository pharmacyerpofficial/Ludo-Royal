package com.example.data

object CoinEconomyCatalog {
  const val INITIAL_STARTER_COINS = 250

  val STARTER_BOARD_IDS: Set<String> = setOf(
    "board_classic",
    "board_classic_wood",
    "board_futuristic_neon",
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
  val PAID_SHOP_COSTS: Map<String, Int> = mapOf(
    // Board themes
    "board_emerald" to 150,
    "board_midnight" to 250,
    // Dice skins
    "dice_ruby" to 140,
    "dice_gold" to 150,
    "dice_emerald" to 160,
    "dice_sapphire" to 180,
    "dice_dark" to 200,
    "dice_neon" to 240,
    "dice_rose" to 280,
    // Token styles
    "token_chess_knight" to 120,
    "token_royal_gem" to 150,
    "token_star_emblem" to 180,
    "token_chess_king" to 200,
    "token_cyber_neon" to 220,
    "token_obsidian_gold" to 260,
  )

  // Quest-only rewards cannot be bought in the shop.
  val QUEST_EXCLUSIVE_SKIN_IDS: Set<String> = setOf(
    "token_celestial_lotus",
    "token_candy_swirl",
  )

  val TOURNAMENT_ENTRY_FEES: List<Int> = listOf(40, 100, 200, 500)

  fun costOf(itemId: String): Int? = when {
    itemId in STARTER_FREE_ITEMS -> 0
    else -> PAID_SHOP_COSTS[itemId]
  }

  fun isPurchasableInShop(itemId: String): Boolean = itemId in PAID_SHOP_COSTS

  fun categoryOf(itemId: String): ShopCategory? = when {
    itemId.startsWith("board_") -> ShopCategory.BOARD
    itemId.startsWith("dice_") -> ShopCategory.DICE
    itemId.startsWith("token_") -> ShopCategory.TOKEN
    else -> null
  }

  fun calculateTournamentPot(entryFee: Int, bracketSize: Int): Int {
    if (entryFee !in TOURNAMENT_ENTRY_FEES || bracketSize !in setOf(4, 8)) return 0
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
)

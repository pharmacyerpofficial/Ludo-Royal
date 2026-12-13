package com.example.data

enum class AchievementMetric {
  ONLINE_WINS,
  ONLINE_GAMES,
  ONLINE_CAPTURES,
  ONLINE_STREAK,
  QUEST_STREAK,
  UNLOCKED_COSMETICS,
}

data class AchievementSpec(
  val id: String,
  val title: String,
  val subtitle: String,
  val metric: AchievementMetric,
  val target: Int,
  val rewardCoins: Int,
  val rewardBadge: ProfileBadge,
)

data class AchievementProgress(
  val spec: AchievementSpec,
  val current: Int,
  val claimed: Boolean,
) {
  val clampedCurrent: Int get() = current.coerceIn(0, spec.target)
  val isCompleted: Boolean get() = current >= spec.target
  val canClaim: Boolean get() = isCompleted && !claimed
  val progressFraction: Float get() = (clampedCurrent.toFloat() / spec.target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class RankRewardSpec(
  val id: String,
  val tierTitle: String,
  val family: LeagueFamily,
  val minTrophies: Int,
  val minGames: Int,
  val rewardCoins: Int,
  val rewardItemId: String,
  val rewardItemTitle: String,
  val rewardBadge: ProfileBadge,
)

data class RankRewardProgress(
  val spec: RankRewardSpec,
  val currentTrophies: Int,
  val currentGames: Int,
  val claimed: Boolean,
) {
  val isUnlocked: Boolean
    get() = currentTrophies >= spec.minTrophies && currentGames >= spec.minGames

  val canClaim: Boolean
    get() = isUnlocked && !claimed
}

data class MilestoneClaimResult(
  val milestoneId: String,
  val coinsAwarded: Int,
  val newCoinBalance: Int,
  val unlockedItemId: String? = null,
  val unlockedItemTitle: String? = null,
  val unlockedBadge: ProfileBadge? = null,
)

object AchievementsCatalog {

  // Must match achievementSpec() in firestore.rules identically.
  val ACHIEVEMENTS: List<AchievementSpec> = listOf(
    AchievementSpec(
      id = "ach_first_victor",
      title = "First Online Victory",
      subtitle = "Win your first Random Match or Online Ranked game",
      metric = AchievementMetric.ONLINE_WINS,
      target = 1,
      rewardCoins = 75,
      rewardBadge = ProfileBadge.FIRST_VICTOR,
    ),
    AchievementSpec(
      id = "ach_win_10",
      title = "Tenfold Contender",
      subtitle = "Claim 1st place in 10 online ranked matches",
      metric = AchievementMetric.ONLINE_WINS,
      target = 10,
      rewardCoins = 220,
      rewardBadge = ProfileBadge.DECATHLON_STAR,
    ),
    AchievementSpec(
      id = "ach_win_25",
      title = "25-Win Grandmaster",
      subtitle = "Earn 25 1st-place online wins to fund Royal Masterworks",
      metric = AchievementMetric.ONLINE_WINS,
      target = 25,
      rewardCoins = 550,
      rewardBadge = ProfileBadge.TWENTY_FIVE_MASTER,
    ),
    AchievementSpec(
      id = "ach_captures_25",
      title = "Tactical Hunter",
      subtitle = "Capture 25 opponent pawns across online ranked matches",
      metric = AchievementMetric.ONLINE_CAPTURES,
      target = 25,
      rewardCoins = 160,
      rewardBadge = ProfileBadge.TACTICAL_HUNTER,
    ),
    AchievementSpec(
      id = "ach_streak_5",
      title = "Unstoppable Streak",
      subtitle = "Build a 5-match online ranked winning streak",
      metric = AchievementMetric.ONLINE_STREAK,
      target = 5,
      rewardCoins = 240,
      rewardBadge = ProfileBadge.UNSTOPPABLE_STREAK,
    ),
    AchievementSpec(
      id = "ach_matches_30",
      title = "Arena Marathon",
      subtitle = "Complete 30 Random Match / Online Ranked games",
      metric = AchievementMetric.ONLINE_GAMES,
      target = 30,
      rewardCoins = 260,
      rewardBadge = ProfileBadge.ARENA_MARATHON,
    ),
    AchievementSpec(
      id = "ach_quest_streak_3",
      title = "Quest Devotee",
      subtitle = "Maintain a 3-day Online Daily Quest streak",
      metric = AchievementMetric.QUEST_STREAK,
      target = 3,
      rewardCoins = 180,
      rewardBadge = ProfileBadge.QUEST_DEVOTEE,
    ),
    AchievementSpec(
      id = "ach_collector_6",
      title = "Royal Collector",
      subtitle = "Unlock 6 custom boards, wooden/neon dice, or tokens",
      metric = AchievementMetric.UNLOCKED_COSMETICS,
      target = 6,
      rewardCoins = 300,
      rewardBadge = ProfileBadge.ROYAL_COLLECTOR,
    ),
  )

  // Must match rankRewardSpec() in firestore.rules identically.
  // Exclusively unlocked by climbing Arena League Rank — never buyable with Coins.
  val RANK_REWARDS: List<RankRewardSpec> = listOf(
    RankRewardSpec(
      id = "rank_silver_1",
      tierTitle = "Silver I",
      family = LeagueFamily.SILVER,
      minTrophies = 300,
      minGames = 3,
      rewardCoins = 100,
      rewardItemId = "token_platinum_crest",
      rewardItemTitle = "Silver Vanguard Crest Token",
      rewardBadge = ProfileBadge.SILVER_VANGUARD,
    ),
    RankRewardSpec(
      id = "rank_gold_1",
      tierTitle = "Gold I",
      family = LeagueFamily.GOLD,
      minTrophies = 650,
      minGames = 6,
      rewardCoins = 180,
      rewardItemId = "board_imperial_jade",
      rewardItemTitle = "Imperial Jade Board",
      rewardBadge = ProfileBadge.GOLD_CHALLENGER,
    ),
    RankRewardSpec(
      id = "rank_platinum_1",
      tierTitle = "Platinum I",
      family = LeagueFamily.PLATINUM,
      minTrophies = 1180,
      minGames = 10,
      rewardCoins = 260,
      rewardItemId = "dice_plasma_volt",
      rewardItemTitle = "Plasma Volt Neon Die",
      rewardBadge = ProfileBadge.PLATINUM_ELITE,
    ),
    RankRewardSpec(
      id = "rank_diamond_1",
      tierTitle = "Diamond I",
      family = LeagueFamily.DIAMOND,
      minTrophies = 1950,
      minGames = 15,
      rewardCoins = 380,
      rewardItemId = "token_diamond_prism",
      rewardItemTitle = "Diamond Prism Crown Token",
      rewardBadge = ProfileBadge.DIAMOND_MASTER,
    ),
    RankRewardSpec(
      id = "rank_crown_1",
      tierTitle = "Crown I",
      family = LeagueFamily.CROWN,
      minTrophies = 3150,
      minGames = 22,
      rewardCoins = 520,
      rewardItemId = "dice_dragon_wood",
      rewardItemTitle = "Imperial Dragonwood Die",
      rewardBadge = ProfileBadge.CROWN_SOVEREIGN,
    ),
    RankRewardSpec(
      id = "rank_champion_1",
      tierTitle = "Champion I",
      family = LeagueFamily.CHAMPION,
      minTrophies = 4100,
      minGames = 28,
      rewardCoins = 700,
      rewardItemId = "token_champion_aegis",
      rewardItemTitle = "Champion Aegis Token",
      rewardBadge = ProfileBadge.CHAMPION_LEGEND,
    ),
    RankRewardSpec(
      id = "rank_conqueror",
      tierTitle = "Conqueror",
      family = LeagueFamily.CONQUEROR,
      minTrophies = 4700,
      minGames = 35,
      rewardCoins = 1000,
      rewardItemId = "board_conqueror_palace",
      rewardItemTitle = "Conqueror Auric Palace Board",
      rewardBadge = ProfileBadge.CONQUEROR_SUPREME,
    ),
  )

  fun findAchievement(id: String): AchievementSpec? = ACHIEVEMENTS.firstOrNull { it.id == id }

  fun findRankReward(id: String): RankRewardSpec? = RANK_REWARDS.firstOrNull { it.id == id }

  fun rankSpecForItem(itemId: String): RankRewardSpec? = RANK_REWARDS.firstOrNull { it.rewardItemId == itemId }

  fun evaluateAchievementValue(spec: AchievementSpec, stats: LudoStats): Int {
    val nonStarterUnlockedCount = (stats.unlockedItems - CoinEconomyCatalog.STARTER_FREE_ITEMS).size
    return when (spec.metric) {
      AchievementMetric.ONLINE_WINS -> stats.quickOnlineWins
      AchievementMetric.ONLINE_GAMES -> stats.quickOnlinePlayed
      AchievementMetric.ONLINE_CAPTURES -> stats.quickOnlineCaptures
      AchievementMetric.ONLINE_STREAK -> stats.quickOnlineBestStreak
      AchievementMetric.QUEST_STREAK -> stats.dailyQuestStreak
      AchievementMetric.UNLOCKED_COSMETICS -> nonStarterUnlockedCount
    }.coerceAtLeast(0)
  }

  fun achievementProgressList(stats: LudoStats): List<AchievementProgress> {
    return ACHIEVEMENTS.map { spec ->
      AchievementProgress(
        spec = spec,
        current = evaluateAchievementValue(spec, stats),
        claimed = spec.id in stats.claimedAchievementIds,
      )
    }
  }

  fun rankRewardProgressList(stats: LudoStats): List<RankRewardProgress> {
    val trophies = stats.leagueTrophies
    val games = stats.quickOnlinePlayed
    return RANK_REWARDS.map { spec ->
      RankRewardProgress(
        spec = spec,
        currentTrophies = trophies,
        currentGames = games,
        claimed = spec.id in stats.claimedRankRewardIds,
      )
    }
  }
}

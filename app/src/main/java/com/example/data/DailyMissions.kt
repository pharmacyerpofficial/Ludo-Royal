package com.example.data

import java.time.LocalDate

enum class ProfileBadge(
  val id: String,
  val title: String,
  val subtitle: String,
  val accentHex: Long,
  val deepHex: Long,
  val sourceCategory: String = "Daily Quest",
) {
  LUCKY_SIX(
    id = "badge_lucky_six",
    title = "Lucky Six",
    subtitle = "Rolled 5 sixes in a single day",
    accentHex = 0xFFFFCA28L,
    deepHex = 0xFF4A3100L,
    sourceCategory = "Daily Quest",
  ),
  HOMEBOUND_ACE(
    id = "badge_homebound_ace",
    title = "Homebound Ace",
    subtitle = "Guided 4 tokens safely Home",
    accentHex = 0xFF2EE59DL,
    deepHex = 0xFF0A3D28L,
    sourceCategory = "Daily Quest",
  ),
  ARENA_VETERAN(
    id = "badge_arena_veteran",
    title = "Arena Veteran",
    subtitle = "Completed 2 Quick Online matches",
    accentHex = 0xFF38B6FFL,
    deepHex = 0xFF0C2D48L,
    sourceCategory = "Daily Quest",
  ),
  QUEST_LEGEND(
    id = "badge_quest_legend",
    title = "Quest Sovereign",
    subtitle = "Completed all 5 Daily Quests in one day",
    accentHex = 0xFFFF70A6L,
    deepHex = 0xFF4A1028L,
    sourceCategory = "Daily Quest",
  ),

  // Career Achievement Badges
  FIRST_VICTOR(
    id = "badge_first_victor",
    title = "Arena Victor",
    subtitle = "Won 1 online ranked match",
    accentHex = 0xFF4ADE80L,
    deepHex = 0xFF0C3820L,
    sourceCategory = "Achievement",
  ),
  DECATHLON_STAR(
    id = "badge_decathlon_star",
    title = "Tenfold Victor",
    subtitle = "Won 10 online ranked matches",
    accentHex = 0xFF60A5FAL,
    deepHex = 0xFF102A52L,
    sourceCategory = "Achievement",
  ),
  TWENTY_FIVE_MASTER(
    id = "badge_twenty_five_master",
    title = "25-Win Master",
    subtitle = "Earned 25 online 1st-place victories",
    accentHex = 0xFFFFD54FL,
    deepHex = 0xFF4E3400L,
    sourceCategory = "Achievement",
  ),
  TACTICAL_HUNTER(
    id = "badge_tactical_hunter",
    title = "Tactical Hunter",
    subtitle = "Captured 25 opponent pawns online",
    accentHex = 0xFFFF6B6BL,
    deepHex = 0xFF4A1215L,
    sourceCategory = "Achievement",
  ),
  UNSTOPPABLE_STREAK(
    id = "badge_unstoppable_streak",
    title = "Streak Titan",
    subtitle = "Achieved a 5-win online streak",
    accentHex = 0xFFFF9F43L,
    deepHex = 0xFF4A2504L,
    sourceCategory = "Achievement",
  ),
  ARENA_MARATHON(
    id = "badge_arena_marathon",
    title = "Arena Marathon",
    subtitle = "Completed 30 online ranked matches",
    accentHex = 0xFF38BDF8L,
    deepHex = 0xFF0A2E46L,
    sourceCategory = "Achievement",
  ),
  QUEST_DEVOTEE(
    id = "badge_quest_devotee",
    title = "Quest Devotee",
    subtitle = "Reached a 3-day Daily Quest streak",
    accentHex = 0xFFC084FCL,
    deepHex = 0xFF301254L,
    sourceCategory = "Achievement",
  ),
  ROYAL_COLLECTOR(
    id = "badge_royal_collector",
    title = "Royal Collector",
    subtitle = "Unlocked 6 studio boards, dice or tokens",
    accentHex = 0xFF00F5D4L,
    deepHex = 0xFF063A38L,
    sourceCategory = "Achievement",
  ),

  // League Rank Milestone Badges
  SILVER_VANGUARD(
    id = "badge_silver_vanguard",
    title = "Silver Vanguard",
    subtitle = "Reached Silver I League (300+ Trophies)",
    accentHex = 0xFFE2E8F0L,
    deepHex = 0xFF283344L,
    sourceCategory = "League Rank",
  ),
  GOLD_CHALLENGER(
    id = "badge_gold_challenger",
    title = "Gold Challenger",
    subtitle = "Reached Gold I League (650+ Trophies)",
    accentHex = 0xFFFFCA28L,
    deepHex = 0xFF4A3100L,
    sourceCategory = "League Rank",
  ),
  PLATINUM_ELITE(
    id = "badge_platinum_elite",
    title = "Platinum Tactician",
    subtitle = "Reached Platinum I League (1180+ Trophies)",
    accentHex = 0xFF5EEAD4L,
    deepHex = 0xFF0B3A38L,
    sourceCategory = "League Rank",
  ),
  DIAMOND_MASTER(
    id = "badge_diamond_master",
    title = "Diamond Master",
    subtitle = "Reached Diamond I League (1950+ Trophies)",
    accentHex = 0xFF7DD3FCL,
    deepHex = 0xFF0E2F4FL,
    sourceCategory = "League Rank",
  ),
  CROWN_SOVEREIGN(
    id = "badge_crown_sovereign",
    title = "Crown Sovereign",
    subtitle = "Reached Crown I League (3150+ Trophies)",
    accentHex = 0xFFD8B4FEL,
    deepHex = 0xFF35135CL,
    sourceCategory = "League Rank",
  ),
  CHAMPION_LEGEND(
    id = "badge_champion_legend",
    title = "Champion Legend",
    subtitle = "Reached Champion I League (4100+ Trophies)",
    accentHex = 0xFFFB7185L,
    deepHex = 0xFF4D0E1FL,
    sourceCategory = "League Rank",
  ),
  CONQUEROR_SUPREME(
    id = "badge_conqueror_supreme",
    title = "Supreme Conqueror",
    subtitle = "Reached Conqueror League (4700+ Trophies)",
    accentHex = 0xFFFFE066L,
    deepHex = 0xFF45194DL,
    sourceCategory = "League Rank",
  );

  companion object {
    fun fromId(id: String?): ProfileBadge? = entries.firstOrNull { it.id == id }
  }
}

enum class DailyMissionType(
  val id: String,
  val title: String,
  val subtitle: String,
  val target: Int,
  val rewardCoins: Int,
  val bonusTokenSkinId: String? = null,
  val bonusTokenSkinTitle: String? = null,
  val bonusBadge: ProfileBadge? = null,
  val repeatBonusCoins: Int = 0,
) {
  WIN_ONLINE_3(
    id = "win_online_3",
    title = "Win 3 online matches",
    subtitle = "Take #1 in Random / Quick Online matches",
    target = 3,
    rewardCoins = 60,
    bonusTokenSkinId = "token_celestial_lotus",
    bonusTokenSkinTitle = "Celestial Lotus",
    repeatBonusCoins = 80,
  ),
  ROLL_SIX_5(
    id = "roll_six_5",
    title = "Roll a 6 five times",
    subtitle = "Land five 6s with your dice in live matches",
    target = 5,
    rewardCoins = 35,
    bonusBadge = ProfileBadge.LUCKY_SIX,
    repeatBonusCoins = 50,
  ),
  CAPTURE_OPPONENT_4(
    id = "capture_opponent_4",
    title = "Capture 4 enemy tokens",
    subtitle = "Knock 4 opponent pawns back to yard",
    target = 4,
    rewardCoins = 40,
    bonusTokenSkinId = "token_candy_swirl",
    bonusTokenSkinTitle = "Candy Swirl",
    repeatBonusCoins = 70,
  ),
  REACH_HOME_4(
    id = "reach_home_4",
    title = "Guide 4 tokens Home",
    subtitle = "Reach the center goal with 4 tokens",
    target = 4,
    rewardCoins = 40,
    bonusBadge = ProfileBadge.HOMEBOUND_ACE,
    repeatBonusCoins = 55,
  ),
  PLAY_QUICK_ONLINE_2(
    id = "play_quick_online_2",
    title = "Play 2 Quick Online matches",
    subtitle = "Finish 2 Random / Quick Online games",
    target = 2,
    rewardCoins = 50,
    bonusBadge = ProfileBadge.ARENA_VETERAN,
    repeatBonusCoins = 50,
  ),
}

data class DailyQuestClaimResult(
  val coinsAwarded: Int = 0,
  val unlockedSkinId: String? = null,
  val unlockedSkinTitle: String? = null,
  val unlockedBadge: ProfileBadge? = null,
  val dailyStreak: Int = 0,
)

object DailyQuestConstants {
  const val GRAND_CHEST_CLAIM_ID = "daily_grand_chest"
  const val GRAND_CHEST_BASE_COINS = 120
  const val GRAND_CHEST_REPEAT_COINS = 80
  val GRAND_CHEST_BADGE = ProfileBadge.QUEST_LEGEND
}

data class DailyMissionProgress(
  val type: DailyMissionType,
  val current: Int,
  val claimed: Boolean,
) {
  val id: String get() = type.id
  val title: String get() = type.title
  val subtitle: String get() = type.subtitle
  val target: Int get() = type.target
  val rewardCoins: Int get() = type.rewardCoins
  val bonusTokenSkinId: String? get() = type.bonusTokenSkinId
  val bonusTokenSkinTitle: String? get() = type.bonusTokenSkinTitle
  val bonusBadge: ProfileBadge? get() = type.bonusBadge

  val clampedCurrent: Int get() = current.coerceIn(0, target)
  val isCompleted: Boolean get() = current >= target
  val canClaim: Boolean get() = isCompleted && !claimed
  val progressFraction: Float get() = (clampedCurrent.toFloat() / target.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
}

data class MatchCoinBreakdown(
  val isQuickOnline: Boolean = false,
  val rank: Int = 0,
  val placementCoins: Int = 0,
  val firstOpeningCoins: Int = 0,
  val firstHomeCoins: Int = 0,
) {
  val totalCoins: Int
    get() = placementCoins + firstOpeningCoins + firstHomeCoins
}

object MatchRewardCalculator {
  const val QUICK_1ST_COINS = 100
  const val QUICK_2ND_COINS = 40
  const val QUICK_3RD_COINS = 10 // 10% of winner (100)
  const val QUICK_4TH_COINS = 0
  const val FIRST_OPENING_BONUS_COINS = 15
  const val FIRST_HOME_BONUS_COINS = 25

  fun placementCoins(rank: Int, isQuickOnline: Boolean): Int {
    if (!isQuickOnline) return 0
    return when (rank) {
      1 -> QUICK_1ST_COINS
      2 -> QUICK_2ND_COINS
      3 -> QUICK_3RD_COINS
      else -> QUICK_4TH_COINS
    }
  }

  fun calculate(
    isQuickOnline: Boolean,
    rank: Int,
    earnedFirstOpeningBonus: Boolean,
    earnedFirstHomeBonus: Boolean,
  ): MatchCoinBreakdown {
    if (!isQuickOnline) return MatchCoinBreakdown(isQuickOnline = false, rank = rank)
    return MatchCoinBreakdown(
      isQuickOnline = true,
      rank = rank,
      placementCoins = placementCoins(rank, isQuickOnline = true),
      firstOpeningCoins = if (earnedFirstOpeningBonus) FIRST_OPENING_BONUS_COINS else 0,
      firstHomeCoins = if (earnedFirstHomeBonus) FIRST_HOME_BONUS_COINS else 0,
    )
  }

  fun currentDayKey(): String = LocalDate.now(java.time.ZoneOffset.UTC).toString()
}

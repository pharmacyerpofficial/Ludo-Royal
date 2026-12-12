package com.example.data

import java.time.LocalDate

enum class ProfileBadge(
  val id: String,
  val title: String,
  val subtitle: String,
  val accentHex: Long,
  val deepHex: Long,
) {
  LUCKY_SIX(
    id = "badge_lucky_six",
    title = "Lucky Six",
    subtitle = "Rolled 5 sixes in a single day",
    accentHex = 0xFFFFCA28L,
    deepHex = 0xFF4A3100L,
  ),
  HOMEBOUND_ACE(
    id = "badge_homebound_ace",
    title = "Homebound Ace",
    subtitle = "Guided 4 tokens safely Home",
    accentHex = 0xFF2EE59DL,
    deepHex = 0xFF0A3D28L,
  ),
  ARENA_VETERAN(
    id = "badge_arena_veteran",
    title = "Arena Veteran",
    subtitle = "Completed 2 Quick Online matches",
    accentHex = 0xFF38B6FFL,
    deepHex = 0xFF0C2D48L,
  ),
  QUEST_LEGEND(
    id = "badge_quest_legend",
    title = "Quest Sovereign",
    subtitle = "Completed all 5 Daily Quests in one day",
    accentHex = 0xFFFF70A6L,
    deepHex = 0xFF4A1028L,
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

  fun currentDayKey(): String = LocalDate.now().toString()
}

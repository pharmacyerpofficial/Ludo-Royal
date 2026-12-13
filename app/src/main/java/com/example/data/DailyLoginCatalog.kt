package com.example.data

import java.time.LocalDate
import java.time.ZoneOffset

enum class PowerUpType(
  val id: String,
  val title: String,
  val shortLabel: String,
  val description: String,
  val firestoreField: String,
) {
  REROLL(
    id = "reroll",
    title = "Lucky Re-Roll",
    shortLabel = "Re-Roll",
    description = "Re-roll your dice before choosing a token",
    firestoreField = "powerUpRerolls",
  ),
  SHIELD(
    id = "shield",
    title = "Safe Shield",
    shortLabel = "Shield",
    description = "Protect your tokens from capture for 1 round",
    firestoreField = "powerUpShields",
  ),
  LUCKY_SIX(
    id = "lucky_six",
    title = "Lucky Six",
    shortLabel = "Lucky 6",
    description = "Roll a guaranteed 6 on your next throw",
    firestoreField = "powerUpLuckySixes",
  );

  companion object {
    fun fromId(id: String?): PowerUpType? = entries.firstOrNull { it.id == id }
  }
}

data class DailyLoginDayReward(
  val cycleDay: Int,
  val coins: Int,
  val rerolls: Int = 0,
  val shields: Int = 0,
  val luckySixes: Int = 0,
) {
  val totalPowerUps: Int
    get() = rerolls + shields + luckySixes

  fun summaryLabel(): String {
    val parts = mutableListOf("+${coins} Coins")
    if (rerolls > 0) parts += "+$rerolls Re-Roll"
    if (shields > 0) parts += "+$shields Shield"
    if (luckySixes > 0) parts += "+$luckySixes Lucky 6"
    return parts.joinToString(" • ")
  }
}

data class DailyLoginClaimResult(
  val streakDay: Int,
  val cycleDay: Int,
  val dayKey: String,
  val reward: DailyLoginDayReward,
  val newCoinBalance: Int,
  val newRerolls: Int,
  val newShields: Int,
  val newLuckySixes: Int,
)

object DailyLoginCatalog {
  // Must match dailyLoginRewardSpec() in firestore.rules identically.
  val SEVEN_DAY_REWARDS: List<DailyLoginDayReward> = listOf(
    DailyLoginDayReward(cycleDay = 1, coins = 25, rerolls = 1, shields = 0, luckySixes = 0),
    DailyLoginDayReward(cycleDay = 2, coins = 40, rerolls = 0, shields = 1, luckySixes = 0),
    DailyLoginDayReward(cycleDay = 3, coins = 55, rerolls = 0, shields = 0, luckySixes = 1),
    DailyLoginDayReward(cycleDay = 4, coins = 75, rerolls = 1, shields = 1, luckySixes = 0),
    DailyLoginDayReward(cycleDay = 5, coins = 100, rerolls = 0, shields = 1, luckySixes = 1),
    DailyLoginDayReward(cycleDay = 6, coins = 125, rerolls = 2, shields = 0, luckySixes = 1),
    DailyLoginDayReward(cycleDay = 7, coins = 200, rerolls = 2, shields = 2, luckySixes = 2),
  )

  fun rewardForStreakDay(streakDay: Int): DailyLoginDayReward {
    val safeStreak = streakDay.coerceAtLeast(1)
    val index = (safeStreak - 1) % SEVEN_DAY_REWARDS.size
    return SEVEN_DAY_REWARDS[index]
  }

  fun currentUtcDayKey(today: LocalDate = LocalDate.now(ZoneOffset.UTC)): String = today.toString()

  fun computeNextStreak(
    currentStreak: Int,
    lastRewardDayKey: String,
    todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC),
  ): Int {
    val yesterdayKey = todayUtc.minusDays(1).toString()
    return if (lastRewardDayKey == yesterdayKey) {
      currentStreak.coerceAtLeast(0) + 1
    } else {
      1
    }
  }
}

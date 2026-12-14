package com.example.data

import java.time.LocalDate
import java.time.ZoneOffset

data class DailyLoginDayReward(
  val cycleDay: Int,
  val coins: Int,
) {
  fun summaryLabel(): String = "+${coins} Coins"
}

data class DailyLoginClaimResult(
  val streakDay: Int,
  val cycleDay: Int,
  val dayKey: String,
  val reward: DailyLoginDayReward,
  val newCoinBalance: Int,
)

object DailyLoginCatalog {
  // Must match dailyLoginSpec() in firestore.rules identically.
  val SEVEN_DAY_REWARDS: List<DailyLoginDayReward> = listOf(
    DailyLoginDayReward(cycleDay = 1, coins = 25),
    DailyLoginDayReward(cycleDay = 2, coins = 40),
    DailyLoginDayReward(cycleDay = 3, coins = 55),
    DailyLoginDayReward(cycleDay = 4, coins = 75),
    DailyLoginDayReward(cycleDay = 5, coins = 100),
    DailyLoginDayReward(cycleDay = 6, coins = 125),
    DailyLoginDayReward(cycleDay = 7, coins = 200),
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

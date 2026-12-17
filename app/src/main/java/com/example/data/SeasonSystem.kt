package com.example.data

import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit

data class SeasonRolloverResult(
  val rolledOver: Boolean,
  val previousSeasonKey: String = "",
  val newSeasonKey: String = "",
  val previousTrophies: Int = 0,
  val newTrophies: Int = 0,
  val previousTierTitle: String = "",
  val newTierTitle: String = "",
  val bonusCoins: Int = 0,
)

/**
 * Coordinates monthly UTC competitive seasons (YYYY-MM).
 * At the start of every new UTC month, leaderboard trophies & Arena League rank reset
 * downward with partial carryover (50%, capped at 1,500) and award tier-based end-of-season
 * bonus Coins while preserving existing Coins, unlocked cosmetics, and career totals.
 */
object SeasonSystem {

  const val CARRYOVER_PERCENT = 50
  const val MAX_CARRYOVER_TROPHIES = 1500
  const val MIN_RESET_ELIGIBLE_TROPHIES = 20

  fun currentUtcSeasonKey(todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC)): String {
    val ym = YearMonth.from(todayUtc)
    return "%04d-%02d".format(ym.year, ym.monthValue)
  }

  fun isValidSeasonKey(key: String): Boolean {
    return key.matches(Regex("^20[2-9][0-9]-(0[1-9]|1[0-2])$"))
  }

  fun seasonDisplayTitle(seasonKey: String = currentUtcSeasonKey()): String {
    val ym = runCatching { YearMonth.parse(seasonKey) }.getOrNull() ?: return "Monthly Season"
    val monthName = ym.month.name.lowercase().replaceFirstChar { it.uppercase() }
    return "$monthName ${ym.year} Season"
  }

  fun daysRemainingInSeason(todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC)): Int {
    val endOfMonth = YearMonth.from(todayUtc).atEndOfMonth()
    return (ChronoUnit.DAYS.between(todayUtc, endOfMonth) + 1L).coerceAtLeast(1L).toInt()
  }

  /**
   * Computes decayed starting trophies for the new monthly season.
   * Players drop down to 50% of previous trophies (rounded down to nearest 10, capped at 1,500),
   * ensuring high-rank Conqueror/Champion/Crown tiers reset down cleanly each month.
   */
  fun decayTrophiesForNewMonth(previousTrophies: Int): Int {
    if (previousTrophies < MIN_RESET_ELIGIBLE_TROPHIES) return 0
    val half = (previousTrophies * CARRYOVER_PERCENT) / 100
    val rounded = (half / 10) * 10
    return rounded.coerceIn(0, MAX_CARRYOVER_TROPHIES)
  }

  /**
   * Computes end-of-season bonus Coins based on ending monthly trophies before decay.
   */
  fun seasonEndBonusCoins(previousTrophies: Int): Int = when {
    previousTrophies >= 4700 -> 1500
    previousTrophies >= 4100 -> 900
    previousTrophies >= 3150 -> 650
    previousTrophies >= 1950 -> 400
    previousTrophies >= 1180 -> 250
    previousTrophies >= 650 -> 125
    previousTrophies >= 300 -> 60
    previousTrophies >= MIN_RESET_ELIGIBLE_TROPHIES -> 25
    else -> 0
  }

  fun shouldRollOverSeason(storedSeasonKey: String, currentSeasonKey: String = currentUtcSeasonKey()): Boolean {
    return storedSeasonKey.isNotBlank() &&
      isValidSeasonKey(storedSeasonKey) &&
      isValidSeasonKey(currentSeasonKey) &&
      storedSeasonKey < currentSeasonKey
  }

  fun formatPlayTimeDuration(totalSeconds: Long): String {
    val clamped = totalSeconds.coerceAtLeast(0L)
    val hours = clamped / 3600L
    val minutes = (clamped % 3600L) / 60L
    val secs = clamped % 60L
    return when {
      hours > 0L -> "${hours}h ${minutes}m"
      minutes > 0L -> "${minutes}m ${secs}s"
      else -> "${secs}s"
    }
  }

  fun isRecentlyActive(onlineNow: Boolean, lastActiveMs: Long, nowMs: Long = Instant.now().toEpochMilli()): Boolean {
    if (!onlineNow) return false
    if (lastActiveMs <= 0L) return true
    return (nowMs - lastActiveMs) <= ONLINE_ACTIVE_WINDOW_MS
  }

  private const val ONLINE_ACTIVE_WINDOW_MS = 5 * 60_000L
}

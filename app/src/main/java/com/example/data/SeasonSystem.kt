package com.example.data

import androidx.annotation.Keep
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneOffset
import java.time.temporal.ChronoUnit
import kotlin.math.floor

@Keep
data class CoCSeasonConfig(
  val firstPlaceCoins: Int = 10_000,
  val secondPlaceCoins: Int = 5_000,
  val thirdPlaceCoins: Int = 1_000,
  val resetFloorTrophies: Int = 2_000,
  val retentionPercent: Int = 50,
  val maxCarryoverTrophies: Int = 4_500,
  val minResetEligibleTrophies: Int = 20,
) {
  fun normalized(): CoCSeasonConfig {
    val floorT = resetFloorTrophies.coerceIn(0, 4_000)
    return copy(
      firstPlaceCoins = firstPlaceCoins.coerceIn(0, 10_000),
      secondPlaceCoins = secondPlaceCoins.coerceIn(0, 10_000),
      thirdPlaceCoins = thirdPlaceCoins.coerceIn(0, 10_000),
      resetFloorTrophies = floorT,
      retentionPercent = retentionPercent.coerceIn(0, 100),
      maxCarryoverTrophies = maxCarryoverTrophies.coerceIn(floorT, 10_000),
      minResetEligibleTrophies = minResetEligibleTrophies.coerceIn(0, 1_000),
    )
  }
}

@Keep
data class ArchivedSeasonRanking(
  val uid: String = "",
  val displayName: String = "Player",
  val rank: Int = 1,
  val previousTrophies: Int = 0,
  val newTrophies: Int = 0,
  val previousTierTitle: String = "Bronze III",
  val newTierTitle: String = "Bronze III",
  val payoutCoins: Int = 0,
  val wins: Int = 0,
  val gamesPlayed: Int = 0,
  val seasonKey: String = "",
)

@Keep
data class ArchivedSeasonSummary(
  val seasonKey: String = "",
  val nextSeasonKey: String = "",
  val settled: Boolean = false,
  val settledAtMs: Long = 0L,
  val playerCount: Int = 0,
  val reason: String = "",
  val podium: List<ArchivedSeasonRanking> = emptyList(),
)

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
 * Coordinates monthly UTC competitive seasons (YYYY-MM) and Clash-of-Clans style
 * partial trophy resets + podium payouts (1st up to 10,000, 2nd 5,000, 3rd 1,000).
 */
object SeasonSystem {

  const val CARRYOVER_PERCENT = 50
  const val MAX_CARRYOVER_TROPHIES = 1500
  const val MIN_RESET_ELIGIBLE_TROPHIES = 20

  fun currentUtcSeasonKey(todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC)): String {
    val ym = YearMonth.from(todayUtc)
    return "%04d-%02d".format(ym.year, ym.monthValue)
  }

  fun previousUtcSeasonKey(todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC)): String {
    val ym = YearMonth.from(todayUtc).minusMonths(1)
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
   * Clash-of-Clans style configurable partial trophy reset:
   * Players at or below `resetFloorTrophies` keep all trophies (never wiped to zero).
   * Players above `resetFloorTrophies` retain `floor + floor((trophies - floor) * retentionPercent / 100)`,
   * capped at `maxCarryoverTrophies`. Mirrors `functions/src/seasonService.js`.
   */
  fun computeCocPartialTrophyReset(
    previousTrophies: Int,
    config: CoCSeasonConfig = CoCSeasonConfig(),
  ): Int {
    val safe = previousTrophies.coerceAtLeast(0)
    val cfg = config.normalized()
    if (safe <= cfg.resetFloorTrophies) return safe
    val excess = safe - cfg.resetFloorTrophies
    val retainedExcess = floor((excess.toDouble() * cfg.retentionPercent) / 100.0).toInt()
    return (cfg.resetFloorTrophies + retainedExcess)
      .coerceIn(cfg.resetFloorTrophies, cfg.maxCarryoverTrophies)
  }

  fun cocSeasonPayoutForRank(
    rank: Int,
    previousTrophies: Int,
    config: CoCSeasonConfig = CoCSeasonConfig(),
  ): Int {
    val cfg = config.normalized()
    val safeTrophies = previousTrophies.coerceAtLeast(0)
    if (safeTrophies < cfg.minResetEligibleTrophies) return 0
    return when (rank) {
      1 -> cfg.firstPlaceCoins
      2 -> cfg.secondPlaceCoins
      3 -> cfg.thirdPlaceCoins
      else -> when {
        safeTrophies >= 4700 -> 600
        safeTrophies >= 3150 -> 400
        safeTrophies >= 1950 -> 250
        safeTrophies >= 1180 -> 150
        safeTrophies >= 650 -> 90
        safeTrophies >= 300 -> 50
        safeTrophies >= 20 -> 25
        else -> 0
      }
    }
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

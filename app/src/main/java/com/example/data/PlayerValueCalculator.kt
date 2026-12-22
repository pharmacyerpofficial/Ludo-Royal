package com.example.data

import androidx.annotation.Keep
import kotlin.math.min
import kotlin.math.roundToInt

@Keep
data class PlayerValueBreakdown(
  val score: Int = 0,
  val tierLabel: String = "Rookie Roller",
  val isRealMoney: Boolean = false,
  val disclaimer: String = DISCLAIMER,
  val trophyPoints: Int = 0,
  val skillPoints: Int = 0,
  val tournamentPoints: Int = 0,
  val activityPoints: Int = 0,
  val progressionPoints: Int = 0,
) {
  companion object {
    const val DISCLAIMER =
      "Player Value is an in-game performance and prestige index calculated on the backend. " +
        "It is not real money, cryptocurrency, or a withdrawable currency."
  }
}

/**
 * Deterministic mirror of the backend `functions/src/playerValue.js` calculation.
 * Server-stored `playerValue` on `/users/{uid}` is authoritative when signed in;
 * local calculation provides breakdown visualization and offline preview.
 */
object PlayerValueCalculator {

  fun tierForScore(score: Int): String = when {
    score >= 7000 -> "Mythic Sovereign"
    score >= 4500 -> "Grandmaster"
    score >= 2500 -> "Royal Elite"
    score >= 1200 -> "Arena Contender"
    score >= 400 -> "Rising Tactician"
    else -> "Rookie Roller"
  }

  fun calculate(
    trophies: Int,
    onlineWins: Int,
    onlineGames: Int,
    bestStreak: Int,
    gamesPlayed: Int,
    totalCaptures: Int,
    totalSixes: Int,
    dailyQuestStreak: Int,
    unlockedNonStarterItemsCount: Int,
    unlockedBadgesCount: Int,
    tournamentChampionships: Int = 0,
    tournamentRunnerUps: Int = 0,
  ): PlayerValueBreakdown {
    val safeTrophies = trophies.coerceAtLeast(0)
    val safeOnlineWins = onlineWins.coerceAtLeast(0)
    val safeOnlineGames = onlineGames.coerceAtLeast(0)
    val safeBestStreak = bestStreak.coerceAtLeast(0)
    val safeGames = maxOf(safeOnlineGames, gamesPlayed.coerceAtLeast(0))
    val safeCaptures = totalCaptures.coerceAtLeast(0)
    val safeSixes = totalSixes.coerceAtLeast(0)
    val safeQuestStreak = dailyQuestStreak.coerceAtLeast(0)
    val safeItems = unlockedNonStarterItemsCount.coerceAtLeast(0)
    val safeBadges = unlockedBadgesCount.coerceAtLeast(0)
    val safeChamps = tournamentChampionships.coerceAtLeast(0)
    val safeRunners = tournamentRunnerUps.coerceAtLeast(0)

    val trophyPoints = min(4500, (safeTrophies * 1.1).roundToInt())

    val winRate = if (safeOnlineGames > 0) (safeOnlineWins.toDouble() / safeOnlineGames).coerceAtMost(1.0) else 0.0
    val sampleWeight = (safeOnlineGames / 20.0).coerceAtMost(1.0)
    val skillPoints = min(
      2200,
      (winRate * sampleWeight * 900.0 + min(safeOnlineWins, 120) * 8 + min(safeBestStreak, 20) * 35).roundToInt(),
    )

    val tournamentPoints = min(2000, safeChamps * 400 + safeRunners * 200)

    val activityPoints = min(
      1400,
      (min(safeGames, 400) * 2.5 + min(safeCaptures, 800) * 0.8 + min(safeSixes, 1500) * 0.15).roundToInt(),
    )

    val progressionPoints = min(
      1900,
      safeItems * 25 + safeBadges * 55 + min(safeQuestStreak, 30) * 20,
    )

    val score = (trophyPoints + skillPoints + tournamentPoints + activityPoints + progressionPoints)
      .coerceAtLeast(0)

    return PlayerValueBreakdown(
      score = score,
      tierLabel = tierForScore(score),
      isRealMoney = false,
      disclaimer = PlayerValueBreakdown.DISCLAIMER,
      trophyPoints = trophyPoints,
      skillPoints = skillPoints,
      tournamentPoints = tournamentPoints,
      activityPoints = activityPoints,
      progressionPoints = progressionPoints,
    )
  }

  fun fromStats(stats: LudoStats): PlayerValueBreakdown {
    val nonStarterCount = stats.unlockedItems.count { it !in CoinEconomyCatalog.STARTER_FREE_ITEMS }
    val calculated = calculate(
      trophies = stats.leagueTrophies,
      onlineWins = stats.quickOnlineWins,
      onlineGames = stats.quickOnlinePlayed,
      bestStreak = stats.quickOnlineBestStreak,
      gamesPlayed = stats.gamesPlayed,
      totalCaptures = stats.totalCaptures,
      totalSixes = stats.totalSixes,
      dailyQuestStreak = stats.dailyQuestStreak,
      unlockedNonStarterItemsCount = nonStarterCount,
      unlockedBadgesCount = stats.unlockedBadges.size,
      tournamentChampionships = stats.tournamentChampionships,
      tournamentRunnerUps = stats.tournamentRunnerUps,
    )
    return if (stats.isBackendEconomySynced && stats.backendPlayerValueScore > 0 && stats.serverTrophies == null) {
      calculated.copy(
        score = stats.backendPlayerValueScore,
        tierLabel = stats.backendPlayerValueTier.ifBlank { tierForScore(stats.backendPlayerValueScore) },
      )
    } else {
      calculated
    }
  }
}

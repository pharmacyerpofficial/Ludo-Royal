package com.example.ui

import com.example.data.LudoStats
import com.example.data.MatchReplay
import com.example.game.PlayerColor
import kotlin.math.roundToInt

data class PlayerStatsTrendSummary(
  val winRatePercent: Int,
  val avgCapturesPerMatch: Float,
  val avgTurnsPerReplay: Int,
  val currentWinStreak: Int,
  val bestWinStreak: Int,
  val recentForm: List<Boolean>, // newest first: true = win, false = loss
)

object MatchStatsAnalytics {

  fun compute(
    stats: LudoStats,
    recentReplays: List<MatchReplay>,
    profileName: String,
  ): PlayerStatsTrendSummary {
    val played = stats.gamesPlayed.coerceAtLeast(0)
    val won = stats.gamesWon.coerceIn(0, played.coerceAtLeast(stats.gamesWon))
    val winRate = if (played > 0) ((won.toFloat() / played.toFloat()) * 100f).roundToInt().coerceIn(0, 100) else 0
    val avgCaptures = if (played > 0) stats.totalCaptures.toFloat() / played.toFloat() else 0f
    val avgTurns = if (recentReplays.isNotEmpty()) {
      (recentReplays.sumOf { it.totalTurns.coerceAtLeast(1) }.toFloat() / recentReplays.size.toFloat()).roundToInt()
    } else {
      0
    }

    val cleanProfile = profileName.trim().lowercase()
    val form = recentReplays.mapNotNull { replay ->
      val matchingPlayer = replay.players.firstOrNull {
        cleanProfile.isNotBlank() && it.name.trim().lowercase() == cleanProfile
      } ?: replay.players.firstOrNull { !it.isAi } ?: return@mapNotNull null
      matchingPlayer.color in replay.winningColors
    }

    var currentStreak = 0
    for (didWin in form) {
      if (didWin) currentStreak++ else break
    }
    var bestStreak = 0
    var running = 0
    for (didWin in form) {
      if (didWin) {
        running++
        if (running > bestStreak) bestStreak = running
      } else {
        running = 0
      }
    }

    return PlayerStatsTrendSummary(
      winRatePercent = winRate,
      avgCapturesPerMatch = avgCaptures,
      avgTurnsPerReplay = avgTurns,
      currentWinStreak = currentStreak,
      bestWinStreak = bestStreak,
      recentForm = form,
    )
  }

  fun formatMatchDuration(durationSec: Int): String {
    val safe = durationSec.coerceAtLeast(0)
    val mins = safe / 60
    val secs = safe % 60
    return if (mins > 0) "${mins}m ${secs}s" else "${secs}s"
  }

  fun topCapturer(capturesByPlayer: Map<PlayerColor, Int>): Pair<PlayerColor, Int>? =
    capturesByPlayer.entries
      .filter { it.value > 0 }
      .maxByOrNull { it.value }
      ?.let { it.key to it.value }
}

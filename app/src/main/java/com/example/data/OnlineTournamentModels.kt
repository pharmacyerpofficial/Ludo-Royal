package com.example.data

import androidx.annotation.Keep
import com.example.game.LudoRules
import com.google.firebase.firestore.IgnoreExtraProperties

@Keep
@IgnoreExtraProperties
data class OnlineTournamentParticipant(
  val uid: String = "",
  val name: String = "Player",
  val avatarId: Int = 0,
  val seed: Int = 1,
)

@Keep
@IgnoreExtraProperties
data class OnlineTournamentMatch(
  val matchId: String = "",
  val roundIndex: Int = 0,
  val roundLabel: String = "Round",
  val slotIndex: Int = 0,
  val expectedPlayers: Int = 2,
  val isBye: Boolean = false,
  val players: List<OnlineTournamentParticipant> = emptyList(),
  val player1Uid: String = "",
  val player1Name: String = "",
  val player1AvatarId: Int = 0,
  val player2Uid: String = "",
  val player2Name: String = "",
  val player2AvatarId: Int = 0,
  val winnerUid: String = "",
  val roomCode: String = "",
  val nextMatchId: String = "",
  val nextSlot: Int = 0,
) {
  val effectivePlayers: List<OnlineTournamentParticipant>
    get() = if (players.isNotEmpty()) {
      players
    } else {
      buildList {
        if (player1Uid.isNotBlank()) {
          add(
            OnlineTournamentParticipant(
              uid = player1Uid,
              name = player1Name.ifBlank { "Player 1" },
              avatarId = player1AvatarId,
              seed = 1,
            ),
          )
        }
        if (player2Uid.isNotBlank()) {
          add(
            OnlineTournamentParticipant(
              uid = player2Uid,
              name = player2Name.ifBlank { "Player 2" },
              avatarId = player2AvatarId,
              seed = 2,
            ),
          )
        }
      }
    }

  fun containsUid(uid: String): Boolean =
    effectivePlayers.any { it.uid == uid }

  val isReadyToPlay: Boolean
    get() = !isBye &&
      winnerUid.isBlank() &&
      effectivePlayers.size >= 2 &&
      effectivePlayers.size >= expectedPlayers.coerceIn(2, 4)

  val isCompleted: Boolean
    get() = winnerUid.isNotBlank()
}

@Keep
@IgnoreExtraProperties
data class OnlineTournament(
  val tourneyId: String = "",
  val title: String = "Coin Cup",
  val hostUid: String = "",
  val hostName: String = "Host",
  val status: String = "waiting",
  val bracketSize: Int = 4,
  val podSize: Int = 2,
  val simultaneousMatches: Boolean = true,
  val hostFeeCoins: Int = 8,
  val entryFee: Int = 100,
  val tokensPerPlayer: Int = 4,
  val rules: LudoRules = LudoRules.classic(),
  val publicListing: Boolean = true,
  val participantUids: List<String> = emptyList(),
  val participants: List<OnlineTournamentParticipant> = emptyList(),
  val refundedUids: List<String> = emptyList(),
  val payoutClaimedUids: List<String> = emptyList(),
  val matches: List<OnlineTournamentMatch> = emptyList(),
  val championUid: String = "",
  val runnerUpUid: String = "",
) {
  val totalPotCoins: Int
    get() = CoinEconomyCatalog.calculateTournamentPot(entryFee, bracketSize)

  val championPrizeCoins: Int
    get() = CoinEconomyCatalog.calculateChampionPrize(entryFee, bracketSize)

  val runnerUpPrizeCoins: Int
    get() = CoinEconomyCatalog.calculateRunnerUpPrize(entryFee, bracketSize)

  val totalRounds: Int
    get() = (matches.maxOfOrNull { it.roundIndex } ?: 0) + 1

  val activeSequentialMatchId: String?
    get() = if (simultaneousMatches) {
      null
    } else {
      matches.sortedWith(compareBy<OnlineTournamentMatch> { it.roundIndex }.thenBy { it.slotIndex })
        .firstOrNull { it.isReadyToPlay }
        ?.matchId
    }

  fun isMatchPlayableNow(match: OnlineTournamentMatch): Boolean {
    if (!match.isReadyToPlay) return false
    return simultaneousMatches || activeSequentialMatchId == match.matchId
  }

  fun roundTitle(roundIndex: Int): String {
    val total = totalRounds
    return when {
      roundIndex >= total - 1 -> "Grand Final"
      roundIndex == total - 2 -> "Semifinals"
      roundIndex == total - 3 -> "Quarterfinals"
      else -> "Phase ${roundIndex + 1}"
    }
  }
}

object OnlineTournamentEngine {
  fun generateInitialMatches(
    participants: List<OnlineTournamentParticipant>,
    bracketSize: Int,
    podSize: Int = 2,
  ): List<OnlineTournamentMatch> {
    val safeSize = bracketSize.coerceIn(
      CoinEconomyCatalog.MIN_TOURNAMENT_PLAYERS,
      CoinEconomyCatalog.MAX_TOURNAMENT_PLAYERS,
    )
    val safePod = podSize.coerceIn(2, 4)
    val seeded = participants.take(safeSize)
    require(seeded.size == safeSize) { "Expected $safeSize participants to start online tournament." }

    // Build round-by-round pod layout from bottom up, then propagate any BYE winners.
    val roundPodCounts = mutableListOf<List<Int>>()
    var contenders = safeSize
    while (contenders > 1) {
      val podCounts = computeRoundPodSizes(contenders, safePod)
      roundPodCounts += podCounts
      contenders = podCounts.size
    }

    val totalRounds = roundPodCounts.size
    var matchSeq = 1
    val roundMatchIds = roundPodCounts.map { podCounts ->
      podCounts.map { "M${matchSeq++}" }
    }

    val allMatches = mutableListOf<OnlineTournamentMatch>()
    roundPodCounts.forEachIndexed { rIdx, podCounts ->
      val idsInRound = roundMatchIds[rIdx]
      val nextIds = roundMatchIds.getOrNull(rIdx + 1).orEmpty()
      val nextPodSizes = roundPodCounts.getOrNull(rIdx + 1).orEmpty()

      // Precompute cumulative slot ranges for mapping slot i -> (nextMatchId, nextSlot)
      val nextCumulativeStarts = IntArray(nextPodSizes.size)
      var acc = 0
      for (nIdx in nextPodSizes.indices) {
        nextCumulativeStarts[nIdx] = acc
        acc += nextPodSizes[nIdx]
      }

      var seededCursor = 0
      podCounts.forEachIndexed { slot, expected ->
        val podPlayers = if (rIdx == 0) {
          val slice = seeded.subList(seededCursor, seededCursor + expected)
          seededCursor += expected
          slice
        } else {
          emptyList()
        }

        val isBye = rIdx == 0 && expected == 1 && podPlayers.size == 1
        val byeWinner = if (isBye) podPlayers.first() else null

        var nextMatchId = ""
        var nextSlot = 0
        if (nextIds.isNotEmpty()) {
          for (nIdx in nextPodSizes.indices) {
            val start = nextCumulativeStarts[nIdx]
            val end = start + nextPodSizes[nIdx]
            if (slot in start until end) {
              nextMatchId = nextIds[nIdx]
              nextSlot = slot - start
              break
            }
          }
        }

        val label = when {
          rIdx == totalRounds - 1 -> "Grand Final"
          rIdx == totalRounds - 2 -> "Semifinal ${slot + 1}"
          rIdx == totalRounds - 3 -> "Quarterfinal ${slot + 1}"
          else -> "Phase ${rIdx + 1} • Pod ${slot + 1}"
        }

        allMatches += OnlineTournamentMatch(
          matchId = idsInRound[slot],
          roundIndex = rIdx,
          roundLabel = label,
          slotIndex = slot,
          expectedPlayers = expected,
          isBye = isBye,
          players = podPlayers,
          player1Uid = podPlayers.getOrNull(0)?.uid.orEmpty(),
          player1Name = podPlayers.getOrNull(0)?.name.orEmpty(),
          player1AvatarId = podPlayers.getOrNull(0)?.avatarId ?: 0,
          player2Uid = podPlayers.getOrNull(1)?.uid.orEmpty(),
          player2Name = podPlayers.getOrNull(1)?.name.orEmpty(),
          player2AvatarId = podPlayers.getOrNull(1)?.avatarId ?: 0,
          winnerUid = byeWinner?.uid.orEmpty(),
          nextMatchId = nextMatchId,
          nextSlot = nextSlot,
        )
      }
    }

    // Propagate any BYE winners into Round 1
    var workingMatches = allMatches.toList()
    workingMatches.filter { it.roundIndex == 0 && it.isBye && it.winnerUid.isNotBlank() }
      .forEach { byeMatch ->
        val winner = byeMatch.effectivePlayers.firstOrNull { it.uid == byeMatch.winnerUid } ?: return@forEach
        workingMatches = insertPlayerIntoMatch(workingMatches, byeMatch.nextMatchId, byeMatch.nextSlot, winner)
      }

    return workingMatches
  }

  private fun computeRoundPodSizes(contenders: Int, podSize: Int): List<Int> {
    if (contenders <= podSize) {
      return listOf(contenders)
    }
    val numPods = (contenders + podSize - 1) / podSize
    val base = contenders / numPods
    val rem = contenders % numPods
    return List(numPods) { idx ->
      base + if (idx < rem) 1 else 0
    }
  }

  private fun insertPlayerIntoMatch(
    matches: List<OnlineTournamentMatch>,
    targetMatchId: String,
    targetSlot: Int,
    participant: OnlineTournamentParticipant,
  ): List<OnlineTournamentMatch> {
    if (targetMatchId.isBlank()) return matches
    return matches.map { m ->
      if (m.matchId != targetMatchId) {
        m
      } else {
        val current = m.effectivePlayers.filterNot { it.uid == participant.uid }.toMutableList()
        val boundedSlot = targetSlot.coerceIn(0, current.size)
        current.add(boundedSlot, participant)
        val sortedBySeed = current.take(4)
        m.copy(
          players = sortedBySeed,
          player1Uid = sortedBySeed.getOrNull(0)?.uid ?: m.player1Uid,
          player1Name = sortedBySeed.getOrNull(0)?.name ?: m.player1Name,
          player1AvatarId = sortedBySeed.getOrNull(0)?.avatarId ?: m.player1AvatarId,
          player2Uid = sortedBySeed.getOrNull(1)?.uid ?: m.player2Uid,
          player2Name = sortedBySeed.getOrNull(1)?.name ?: m.player2Name,
          player2AvatarId = sortedBySeed.getOrNull(1)?.avatarId ?: m.player2AvatarId,
        )
      }
    }
  }

  data class BracketAdvanceResult(
    val matches: List<OnlineTournamentMatch>,
    val isFinished: Boolean,
    val championUid: String,
    val runnerUpUid: String,
  )

  fun advanceMatchWinner(
    matches: List<OnlineTournamentMatch>,
    matchId: String,
    winnerUid: String,
    runnerUpUidOverride: String = "",
  ): BracketAdvanceResult {
    val target = matches.firstOrNull { it.matchId == matchId }
      ?: throw IllegalArgumentException("Match $matchId not found in bracket.")
    val roster = target.effectivePlayers
    val winner = roster.firstOrNull { it.uid == winnerUid }
      ?: throw IllegalArgumentException("Winner must be one of the pod participants.")

    val fallbackRunnerUp = roster.firstOrNull { it.uid != winnerUid }?.uid.orEmpty()
    val runnerUpUid = runnerUpUidOverride
      .takeIf { it.isNotBlank() && it != winnerUid && roster.any { p -> p.uid == it } }
      ?: fallbackRunnerUp

    var updated = matches.map { match ->
      if (match.matchId == target.matchId) {
        match.copy(winnerUid = winnerUid)
      } else {
        match
      }
    }
    if (target.nextMatchId.isNotBlank()) {
      updated = insertPlayerIntoMatch(updated, target.nextMatchId, target.nextSlot, winner)
    }

    val isFinal = target.nextMatchId.isBlank()
    return BracketAdvanceResult(
      matches = updated,
      isFinished = isFinal,
      championUid = if (isFinal) winnerUid else "",
      runnerUpUid = if (isFinal) runnerUpUid else "",
    )
  }
}

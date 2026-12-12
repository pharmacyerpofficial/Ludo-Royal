package com.example.data

import androidx.annotation.Keep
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
  val isReadyToPlay: Boolean
    get() = player1Uid.isNotBlank() && player2Uid.isNotBlank() && winnerUid.isBlank()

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
  val entryFee: Int = 100,
  val tokensPerPlayer: Int = 4,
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
    get() = if (bracketSize >= 8) 3 else 2

  fun roundTitle(roundIndex: Int): String = when {
    bracketSize >= 8 && roundIndex == 0 -> "Quarterfinals"
    bracketSize >= 8 && roundIndex == 1 -> "Semifinals"
    bracketSize >= 8 && roundIndex == 2 -> "Grand Final"
    roundIndex == 0 -> "Semifinals"
    else -> "Grand Final"
  }
}

object OnlineTournamentEngine {
  fun generateInitialMatches(
    participants: List<OnlineTournamentParticipant>,
    bracketSize: Int,
  ): List<OnlineTournamentMatch> {
    val size = if (bracketSize >= 8) 8 else 4
    val seeded = participants.take(size)
    require(seeded.size == size) { "Expected $size participants to start online tournament." }

    return if (size == 4) {
      listOf(
        OnlineTournamentMatch(
          matchId = "M1",
          roundIndex = 0,
          roundLabel = "Semifinal 1",
          slotIndex = 0,
          player1Uid = seeded[0].uid,
          player1Name = seeded[0].name,
          player1AvatarId = seeded[0].avatarId,
          player2Uid = seeded[1].uid,
          player2Name = seeded[1].name,
          player2AvatarId = seeded[1].avatarId,
          nextMatchId = "M3",
          nextSlot = 0,
        ),
        OnlineTournamentMatch(
          matchId = "M2",
          roundIndex = 0,
          roundLabel = "Semifinal 2",
          slotIndex = 1,
          player1Uid = seeded[2].uid,
          player1Name = seeded[2].name,
          player1AvatarId = seeded[2].avatarId,
          player2Uid = seeded[3].uid,
          player2Name = seeded[3].name,
          player2AvatarId = seeded[3].avatarId,
          nextMatchId = "M3",
          nextSlot = 1,
        ),
        OnlineTournamentMatch(
          matchId = "M3",
          roundIndex = 1,
          roundLabel = "Grand Final",
          slotIndex = 0,
          nextMatchId = "",
          nextSlot = 0,
        ),
      )
    } else {
      listOf(
        OnlineTournamentMatch(
          matchId = "M1",
          roundIndex = 0,
          roundLabel = "Quarterfinal 1",
          slotIndex = 0,
          player1Uid = seeded[0].uid,
          player1Name = seeded[0].name,
          player1AvatarId = seeded[0].avatarId,
          player2Uid = seeded[1].uid,
          player2Name = seeded[1].name,
          player2AvatarId = seeded[1].avatarId,
          nextMatchId = "M5",
          nextSlot = 0,
        ),
        OnlineTournamentMatch(
          matchId = "M2",
          roundIndex = 0,
          roundLabel = "Quarterfinal 2",
          slotIndex = 1,
          player1Uid = seeded[2].uid,
          player1Name = seeded[2].name,
          player1AvatarId = seeded[2].avatarId,
          player2Uid = seeded[3].uid,
          player2Name = seeded[3].name,
          player2AvatarId = seeded[3].avatarId,
          nextMatchId = "M5",
          nextSlot = 1,
        ),
        OnlineTournamentMatch(
          matchId = "M3",
          roundIndex = 0,
          roundLabel = "Quarterfinal 3",
          slotIndex = 2,
          player1Uid = seeded[4].uid,
          player1Name = seeded[4].name,
          player1AvatarId = seeded[4].avatarId,
          player2Uid = seeded[5].uid,
          player2Name = seeded[5].name,
          player2AvatarId = seeded[5].avatarId,
          nextMatchId = "M6",
          nextSlot = 0,
        ),
        OnlineTournamentMatch(
          matchId = "M4",
          roundIndex = 0,
          roundLabel = "Quarterfinal 4",
          slotIndex = 3,
          player1Uid = seeded[6].uid,
          player1Name = seeded[6].name,
          player1AvatarId = seeded[6].avatarId,
          player2Uid = seeded[7].uid,
          player2Name = seeded[7].name,
          player2AvatarId = seeded[7].avatarId,
          nextMatchId = "M6",
          nextSlot = 1,
        ),
        OnlineTournamentMatch(
          matchId = "M5",
          roundIndex = 1,
          roundLabel = "Semifinal 1",
          slotIndex = 0,
          nextMatchId = "M7",
          nextSlot = 0,
        ),
        OnlineTournamentMatch(
          matchId = "M6",
          roundIndex = 1,
          roundLabel = "Semifinal 2",
          slotIndex = 1,
          nextMatchId = "M7",
          nextSlot = 1,
        ),
        OnlineTournamentMatch(
          matchId = "M7",
          roundIndex = 2,
          roundLabel = "Grand Final",
          slotIndex = 0,
          nextMatchId = "",
          nextSlot = 0,
        ),
      )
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
  ): BracketAdvanceResult {
    val target = matches.firstOrNull { it.matchId == matchId }
      ?: throw IllegalArgumentException("Match $matchId not found in bracket.")
    require(winnerUid == target.player1Uid || winnerUid == target.player2Uid) {
      "Winner must be one of the two bracket participants."
    }

    val winnerName = if (winnerUid == target.player1Uid) target.player1Name else target.player2Name
    val winnerAvatar = if (winnerUid == target.player1Uid) target.player1AvatarId else target.player2AvatarId
    val loserUid = if (winnerUid == target.player1Uid) target.player2Uid else target.player1Uid

    val updated = matches.map { match ->
      when {
        match.matchId == target.matchId -> match.copy(winnerUid = winnerUid)
        match.matchId == target.nextMatchId -> {
          if (target.nextSlot == 0) {
            match.copy(
              player1Uid = winnerUid,
              player1Name = winnerName,
              player1AvatarId = winnerAvatar,
            )
          } else {
            match.copy(
              player2Uid = winnerUid,
              player2Name = winnerName,
              player2AvatarId = winnerAvatar,
            )
          }
        }
        else -> match
      }
    }

    val isFinal = target.nextMatchId.isBlank()
    return BracketAdvanceResult(
      matches = updated,
      isFinished = isFinal,
      championUid = if (isFinal) winnerUid else "",
      runnerUpUid = if (isFinal) loserUid else "",
    )
  }
}

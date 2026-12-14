package com.example.data

import android.content.Context
import com.example.R
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

class OnlineTournamentRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google to join Online Coin Tournaments.")
  }

  fun observeOpenTournaments(): Flow<List<OnlineTournament>> = flow {
    val uid = requireUserId()
    val path = "online_tournaments"
    emitAll(
      db.collection(path)
        .whereEqualTo("publicListing", true)
        .limit(30)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::parseTournament)
            .filter { it.status == "waiting" }
        }
        .catch { err ->
          val firestoreError = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && err is CancellationException) throw err
          val ex = firestoreError ?: (err as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          throw err
        },
    )
  }

  fun observeMyTournaments(): Flow<List<OnlineTournament>> = flow {
    val uid = requireUserId()
    val path = "online_tournaments"
    emitAll(
      db.collection(path)
        .whereArrayContains("participantUids", uid)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          snapshot.documents.mapNotNull(::parseTournament)
            .sortedBy {
              when (it.status) {
                "playing" -> 0
                "waiting" -> 1
                "finished" -> 2
                else -> 3
              }
            }
        }
        .catch { err ->
          val firestoreError = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && err is CancellationException) throw err
          val ex = firestoreError ?: (err as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.LIST, path)
          }
          throw err
        },
    )
  }

  fun observeTournament(tourneyId: String): Flow<OnlineTournament?> = flow {
    val uid = requireUserId()
    val docRef = db.collection("online_tournaments").document(tourneyId)
    emitAll(
      docRef.snapshots()
        .map { snap -> if (snap.exists()) parseTournament(snap) else null }
        .catch { err ->
          val firestoreError = generateSequence(err) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && err is CancellationException) throw err
          val ex = firestoreError ?: (err as? Exception)
          if (ex != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(ex, OperationType.GET, docRef.path)
          }
          throw err
        },
    )
  }

  suspend fun createTournament(
    title: String,
    bracketSize: Int,
    entryFee: Int,
    tokensPerPlayer: Int,
    playerName: String,
    avatarId: Int,
    podSize: Int = 2,
    simultaneousMatches: Boolean = true,
    rulesTemplate: LudoRules = LudoRules.classic(),
  ): Result<OnlineTournament> {
    val size = bracketSize.coerceIn(
      CoinEconomyCatalog.MIN_TOURNAMENT_PLAYERS,
      CoinEconomyCatalog.MAX_TOURNAMENT_PLAYERS,
    )
    val safePod = podSize.coerceIn(2, 4)
    val fee = if (entryFee in CoinEconomyCatalog.TOURNAMENT_ENTRY_FEES) entryFee else 100
    val hostFee = CoinEconomyCatalog.calculateTournamentHostFee(size)
    val tokens = tokensPerPlayer.coerceIn(1, 4)
    val normalizedRules = rulesTemplate.copy(
      tokensPerPlayer = tokens,
      diceCount = rulesTemplate.diceCount.coerceIn(1, 2),
      teamMode = false,
      winCondition = WinCondition.FIRST_TO_FINISH,
    )
    val cleanTitle = title.trim().ifBlank { "$fee Coin Cup ($size)" }.take(36)
    val cleanName = playerName.trim().ifBlank { "Player" }.take(24)
    val safeAvatar = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)

    return try {
      val uid = requireUserId()
      var tourneyId = generateTourneyId()
      var tourneyRef = db.collection("online_tournaments").document(tourneyId)
      repeat(3) {
        if (!tourneyRef.get().await().exists()) return@repeat
        tourneyId = generateTourneyId()
        tourneyRef = db.collection("online_tournaments").document(tourneyId)
      }

      val userRef = db.collection("users").document(uid)
      val entryTxId = "tourney_in_${tourneyId}_$uid"
      val entryLedgerRef = userRef.collection("coin_ledger").document(entryTxId)
      val hostParticipant = OnlineTournamentParticipant(
        uid = uid,
        name = cleanName,
        avatarId = safeAvatar,
        seed = 1,
      )
      val totalNeeded = fee + hostFee

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Syncing player profile... retry in a moment.")
        }
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        if (currentCoins < totalNeeded) {
          throw IllegalStateException(
            "Insufficient Coins: need $totalNeeded Coins ($fee Entry + $hostFee Host Fee for $size players).",
          )
        }
        val afterCoins = currentCoins - totalNeeded

        tx.set(
          entryLedgerRef,
          mapOf(
            "txId" to entryTxId,
            "userId" to uid,
            "type" to "TOURNAMENT_ENTRY",
            "delta" to -totalNeeded,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to tourneyId,
            "questId" to "",
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to entryTxId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          tourneyRef,
          mapOf(
            "tourneyId" to tourneyId,
            "title" to cleanTitle,
            "hostUid" to uid,
            "hostName" to cleanName,
            "status" to "waiting",
            "bracketSize" to size,
            "podSize" to safePod,
            "simultaneousMatches" to simultaneousMatches,
            "hostFeeCoins" to hostFee,
            "entryFee" to fee,
            "tokensPerPlayer" to tokens,
            "rules" to encodeRules(normalizedRules),
            "publicListing" to true,
            "participantUids" to listOf(uid),
            "participants" to listOf(encodeParticipant(hostParticipant)),
            "refundedUids" to emptyList<String>(),
            "payoutClaimedUids" to emptyList<String>(),
            "matches" to emptyList<Map<String, Any>>(),
            "championUid" to "",
            "runnerUpUid" to "",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()

      Result.success(
        OnlineTournament(
          tourneyId = tourneyId,
          title = cleanTitle,
          hostUid = uid,
          hostName = cleanName,
          status = "waiting",
          bracketSize = size,
          podSize = safePod,
          simultaneousMatches = simultaneousMatches,
          hostFeeCoins = hostFee,
          entryFee = fee,
          tokensPerPlayer = tokens,
          rules = normalizedRules,
          publicListing = true,
          participantUids = listOf(uid),
          participants = listOf(hostParticipant),
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, "online_tournaments")
      Result.failure(e)
    }
  }

  suspend fun joinTournament(
    rawCode: String,
    playerName: String,
    avatarId: Int,
  ): Result<OnlineTournament> {
    val tourneyId = rawCode.trim().uppercase()
    if (!TOURNEY_CODE_REGEX.matches(tourneyId)) {
      return Result.failure(IllegalArgumentException("Enter a valid 6–16 character Tournament ID."))
    }
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val cleanName = playerName.trim().ifBlank { "Player" }.take(24)
      val safeAvatar = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val txId = "tourney_in_${tourneyId}_$uid"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val joined = db.runTransaction { tx ->
        val snap = tx.get(tourneyRef)
        if (!snap.exists()) throw IllegalStateException("Tournament $tourneyId not found.")
        val tourney = parseTournament(snap) ?: throw IllegalStateException("Invalid tournament.")

        if (uid in tourney.participantUids) return@runTransaction tourney
        if (tourney.status != "waiting") {
          throw IllegalStateException("Tournament has already started or closed.")
        }
        if (uid in tourney.refundedUids) {
          throw IllegalStateException("You already withdrew from $tourneyId; join or create another cup.")
        }
        if (tourney.participantUids.size >= tourney.bracketSize) {
          throw IllegalStateException("Tournament $tourneyId bracket is already full.")
        }

        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) throw IllegalStateException("Player profile not synced.")
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        if (currentCoins < tourney.entryFee) {
          throw IllegalStateException("Need ${tourney.entryFee} Coins to enter (you have $currentCoins).")
        }
        val afterCoins = currentCoins - tourney.entryFee

        val nextSeed = tourney.participants.size + 1
        val newMember = OnlineTournamentParticipant(
          uid = uid,
          name = cleanName,
          avatarId = safeAvatar,
          seed = nextSeed,
        )
        val nextUids = tourney.participantUids + uid
        val nextParticipants = tourney.participants + newMember

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "TOURNAMENT_ENTRY",
            "delta" to -tourney.entryFee,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to tourneyId,
            "questId" to "",
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          tourneyRef,
          mapOf(
            "participantUids" to nextUids,
            "participants" to nextParticipants.map(::encodeParticipant),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        tourney.copy(participantUids = nextUids, participants = nextParticipants)
      }.await()

      Result.success(joined)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tourneyRef.path)
      Result.failure(e)
    }
  }

  suspend fun leaveOrCancelWithRefund(tourneyId: String): Result<Int> {
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val refTxId = "tourney_ref_${tourneyId}_$uid"
      val refLedgerRef = userRef.collection("coin_ledger").document(refTxId)

      val refundedCoins = db.runTransaction { tx ->
        val snap = tx.get(tourneyRef)
        if (!snap.exists()) return@runTransaction 0
        val tourney = parseTournament(snap) ?: return@runTransaction 0
        if (tourney.status == "waiting" && tourney.hostUid == uid) {
          tx.update(
            tourneyRef,
            mapOf(
              "status" to "cancelled",
              "publicListing" to false,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          return@runTransaction 0
        }

        if (tourney.status == "waiting" && uid in tourney.participantUids && uid != tourney.hostUid) {
          val userSnap = tx.get(userRef)
          val alreadyRefunded = tx.get(refLedgerRef).exists()
          if (alreadyRefunded) return@runTransaction 0
          val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
          val afterCoins = currentCoins + tourney.entryFee
          val remainingUids = tourney.participantUids.filterNot { it == uid }
          val remainingMembers = tourney.participants.filterNot { it.uid == uid }
            .mapIndexed { idx, p -> p.copy(seed = idx + 1) }
          val nextRefunded = (tourney.refundedUids + uid).distinct()

          tx.set(
            refLedgerRef,
            mapOf(
              "txId" to refTxId,
              "userId" to uid,
              "type" to "TOURNAMENT_REFUND",
              "delta" to tourney.entryFee,
              "balanceBefore" to currentCoins,
              "balanceAfter" to afterCoins,
              "unlockedItem" to "",
              "unlockedBadge" to "",
              "roomId" to "",
              "tourneyId" to tourneyId,
              "questId" to "",
              "dayKey" to "",
              "proofRoomIds" to emptyList<String>(),
              "createdAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            userRef,
            mapOf(
              "coins" to afterCoins,
              "lastLedgerTxId" to refTxId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          tx.update(
            tourneyRef,
            mapOf(
              "participantUids" to remainingUids,
              "participants" to remainingMembers.map(::encodeParticipant),
              "refundedUids" to nextRefunded,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          return@runTransaction tourney.entryFee
        }
        0
      }.await()

      val postSnap = tourneyRef.get().await()
      val postTourney = parseTournament(postSnap)
      if (postTourney?.status == "cancelled" && uid in postTourney.participantUids) {
        val claimed = claimCancelledRefund(tourneyId).getOrDefault(0)
        return Result.success(claimed)
      }

      Result.success(refundedCoins)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tourneyRef.path)
      Result.failure(e)
    }
  }

  suspend fun claimCancelledRefund(tourneyId: String): Result<Int> {
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val refTxId = "tourney_ref_${tourneyId}_$uid"
      val refLedgerRef = userRef.collection("coin_ledger").document(refTxId)

      val refunded = db.runTransaction { tx ->
        val tourneySnap = tx.get(tourneyRef)
        val tourney = parseTournament(tourneySnap) ?: return@runTransaction 0
        if (tourney.status != "cancelled" || uid !in tourney.participantUids) {
          return@runTransaction 0
        }
        if (tx.get(refLedgerRef).exists()) return@runTransaction 0

        val refundAmount = tourney.entryFee + (if (tourney.hostUid == uid) tourney.hostFeeCoins else 0)
        if (refundAmount <= 0) return@runTransaction 0

        val userSnap = tx.get(userRef)
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = currentCoins + refundAmount

        tx.set(
          refLedgerRef,
          mapOf(
            "txId" to refTxId,
            "userId" to uid,
            "type" to "TOURNAMENT_REFUND",
            "delta" to refundAmount,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to tourneyId,
            "questId" to "",
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to refTxId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        refundAmount
      }.await()

      Result.success(refunded)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/coin_ledger/$tourneyId")
      Result.failure(e)
    }
  }

  suspend fun startBracket(tourneyId: String): Result<OnlineTournament> {
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      val uid = requireUserId()
      val started = db.runTransaction { tx ->
        val snap = tx.get(tourneyRef)
        val tourney = parseTournament(snap) ?: throw IllegalStateException("Tournament not found.")
        check(tourney.hostUid == uid) { "Only the host can start the tournament." }
        check(tourney.status == "waiting") { "Tournament has already started." }
        check(tourney.participantUids.size == tourney.bracketSize) {
          "Wait until all ${tourney.bracketSize} players join (${tourney.participantUids.size}/${tourney.bracketSize})."
        }

        val matches = OnlineTournamentEngine.generateInitialMatches(
          participants = tourney.participants,
          bracketSize = tourney.bracketSize,
          podSize = tourney.podSize,
        )
        tx.update(
          tourneyRef,
          mapOf(
            "status" to "playing",
            "publicListing" to false,
            "matches" to matches.map(::encodeMatch),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tourney.copy(status = "playing", publicListing = false, matches = matches)
      }.await()

      Result.success(started)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tourneyRef.path)
      Result.failure(e)
    }
  }

  suspend fun bindOrJoinDuelRoom(
    tourney: OnlineTournament,
    matchId: String,
    playerName: String,
    avatarId: Int,
    onlineRepo: OnlineMatchRepository,
    tokenStyle: String = "token_classic",
  ): Result<OnlineRoom> {
    val uid = requireUserId()
    val match = tourney.matches.firstOrNull { it.matchId == matchId }
      ?: return Result.failure(IllegalArgumentException("Bracket match $matchId not found."))
    if (!match.containsUid(uid)) {
      return Result.failure(IllegalStateException("You are not assigned to this pod match."))
    }
    if (match.winnerUid.isNotBlank()) {
      return Result.failure(IllegalStateException("This match has already finished."))
    }
    if (!tourney.isMatchPlayableNow(match)) {
      return Result.failure(IllegalStateException("Host set Sequential Mode — wait for the active pod match to finish."))
    }

    var staleClosedCode = ""
    if (match.roomCode.isNotBlank()) {
      val existingSnap = runCatching {
        db.collection("online_rooms").document(match.roomCode).get().await()
      }.getOrNull()
      val existingRoom = existingSnap?.let { OnlineMatchRepository.parseRoomStatic(it) }
      when (existingRoom?.status) {
        "waiting", "playing" -> return onlineRepo.joinRoom(match.roomCode, playerName, avatarId, tokenStyle)
        "finished" -> {
          syncMatchResultFromRoom(tourney.tourneyId, matchId)
          return Result.failure(IllegalStateException("Match finished — bracket updated."))
        }
        "closed" -> staleClosedCode = match.roomCode
        else -> if (existingSnap?.exists() != true) staleClosedCode = match.roomCode
      }
    }

    val roomCodeCandidate = if (staleClosedCode.isBlank()) {
      "TM${tourney.tourneyId.take(7)}$matchId".uppercase().take(16)
    } else {
      "TM${tourney.tourneyId.take(5)}$matchId${Random.nextInt(10, 99)}".uppercase().take(16)
    }

    val createRes = onlineRepo.createTournamentDuelRoom(
      roomCode = roomCodeCandidate,
      playerName = playerName,
      avatarId = avatarId,
      tokensPerPlayer = tourney.tokensPerPlayer,
      tourneyId = tourney.tourneyId,
      matchId = matchId,
      tokenStyle = tokenStyle,
      podSize = match.expectedPlayers.coerceIn(2, 4),
      rulesTemplate = tourney.rules,
    )
    val room = createRes.getOrElse {
      return onlineRepo.joinRoom(roomCodeCandidate, playerName, avatarId, tokenStyle)
    }

    val tourneyRef = db.collection("online_tournaments").document(tourney.tourneyId)
    db.runTransaction { tx ->
      val snap = tx.get(tourneyRef)
      val current = parseTournament(snap) ?: return@runTransaction
      if (current.status != "playing") return@runTransaction
      val latestMatch = current.matches.firstOrNull { it.matchId == matchId } ?: return@runTransaction
      if (latestMatch.winnerUid.isNotBlank()) return@runTransaction
      if (latestMatch.roomCode.isNotBlank() && latestMatch.roomCode != staleClosedCode) return@runTransaction
      val updatedMatches = current.matches.map {
        if (it.matchId == matchId) it.copy(roomCode = room.roomCode) else it
      }
      tx.update(
        tourneyRef,
        mapOf(
          "matches" to updatedMatches.map(::encodeMatch),
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
    }.await()

    return Result.success(room)
  }

  suspend fun syncMatchResultFromRoom(
    tourneyId: String,
    matchId: String,
  ): Result<OnlineTournament?> {
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      requireUserId()
      val tourneySnap = tourneyRef.get().await()
      val tourney = parseTournament(tourneySnap) ?: return Result.success(null)
      val match = tourney.matches.firstOrNull { it.matchId == matchId } ?: return Result.success(tourney)
      if (match.winnerUid.isNotBlank() || match.roomCode.isBlank()) {
        return Result.success(tourney)
      }

      val roomSnap = db.collection("online_rooms").document(match.roomCode).get().await()
      val room = OnlineMatchRepository.parseRoomStatic(roomSnap) ?: return Result.success(tourney)
      if (room.status != "finished" || room.winnerUids.isEmpty()) {
        return Result.success(tourney)
      }
      val winnerUid = room.winnerUids.first()
      val runnerUpOverride = room.standingsUids.getOrNull(1).orEmpty()

      val updated = db.runTransaction { tx ->
        val latestSnap = tx.get(tourneyRef)
        val latest = parseTournament(latestSnap) ?: return@runTransaction null
        val latestMatch = latest.matches.firstOrNull { it.matchId == matchId } ?: return@runTransaction latest
        if (latestMatch.winnerUid.isNotBlank()) return@runTransaction latest

        val advance = OnlineTournamentEngine.advanceMatchWinner(
          matches = latest.matches,
          matchId = matchId,
          winnerUid = winnerUid,
          runnerUpUidOverride = runnerUpOverride,
        )
        tx.update(
          tourneyRef,
          mapOf(
            "status" to if (advance.isFinished) "finished" else "playing",
            "matches" to advance.matches.map(::encodeMatch),
            "championUid" to advance.championUid,
            "runnerUpUid" to advance.runnerUpUid,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        latest.copy(
          status = if (advance.isFinished) "finished" else "playing",
          matches = advance.matches,
          championUid = advance.championUid,
          runnerUpUid = advance.runnerUpUid,
        )
      }.await()

      Result.success(updated)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, tourneyRef.path)
      Result.failure(e)
    }
  }

  suspend fun claimPayout(tourneyId: String): Result<Int> {
    val tourneyRef = db.collection("online_tournaments").document(tourneyId)
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val txId = "tourney_out_$tourneyId"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val awarded = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) return@runTransaction 0
        val tourneySnap = tx.get(tourneyRef)
        val tourney = parseTournament(tourneySnap)
          ?: throw IllegalStateException("Tournament not found.")
        if (tourney.status != "finished") {
          throw IllegalStateException("Finish the Grand Final match before claiming coins.")
        }
        val expectedPrize = when (uid) {
          tourney.championUid -> tourney.championPrizeCoins
          tourney.runnerUpUid -> tourney.runnerUpPrizeCoins
          else -> throw IllegalStateException("Only the Champion (75%) and Runner-Up (25%) win pot prizes.")
        }
        val userSnap = tx.get(userRef)
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = currentCoins + expectedPrize
        val nextClaimed = (tourney.payoutClaimedUids + uid).distinct()

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "TOURNAMENT_PAYOUT",
            "delta" to expectedPrize,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to tourneyId,
            "questId" to "",
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          tourneyRef,
          mapOf(
            "payoutClaimedUids" to nextClaimed,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        expectedPrize
      }.await()

      Result.success(awarded)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, tourneyRef.path)
      Result.failure(e)
    }
  }

  private fun parseTournament(doc: DocumentSnapshot): OnlineTournament? {
    val data = doc.data ?: return null
    val tourneyId = (data["tourneyId"] as? String) ?: doc.id
    val hostUid = (data["hostUid"] as? String) ?: return null
    val participants = (data["participants"] as? List<*>)?.mapNotNull { entry ->
      val m = entry as? Map<*, *> ?: return@mapNotNull null
      val uid = (m["uid"] as? String) ?: return@mapNotNull null
      OnlineTournamentParticipant(
        uid = uid,
        name = (m["name"] as? String) ?: "Player",
        avatarId = ((m["avatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
        seed = ((m["seed"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
      )
    }.orEmpty()

    val matches = (data["matches"] as? List<*>)?.mapNotNull { entry ->
      val m = entry as? Map<*, *> ?: return@mapNotNull null
      val podPlayers = (m["players"] as? List<*>)?.mapNotNull { pEntry ->
        val pm = pEntry as? Map<*, *> ?: return@mapNotNull null
        val pUid = (pm["uid"] as? String) ?: return@mapNotNull null
        OnlineTournamentParticipant(
          uid = pUid,
          name = (pm["name"] as? String) ?: "Player",
          avatarId = ((pm["avatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
          seed = ((pm["seed"] as? Number)?.toInt() ?: 1).coerceAtLeast(1),
        )
      }.orEmpty()
      OnlineTournamentMatch(
        matchId = (m["matchId"] as? String) ?: return@mapNotNull null,
        roundIndex = ((m["roundIndex"] as? Number)?.toInt() ?: 0),
        roundLabel = (m["roundLabel"] as? String) ?: "Round",
        slotIndex = ((m["slotIndex"] as? Number)?.toInt() ?: 0),
        expectedPlayers = ((m["expectedPlayers"] as? Number)?.toInt() ?: 2).coerceIn(1, 4),
        isBye = (m["isBye"] as? Boolean) ?: false,
        players = podPlayers,
        player1Uid = (m["player1Uid"] as? String).orEmpty(),
        player1Name = (m["player1Name"] as? String).orEmpty(),
        player1AvatarId = ((m["player1AvatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
        player2Uid = (m["player2Uid"] as? String).orEmpty(),
        player2Name = (m["player2Name"] as? String).orEmpty(),
        player2AvatarId = ((m["player2AvatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
        winnerUid = (m["winnerUid"] as? String).orEmpty(),
        roomCode = (m["roomCode"] as? String).orEmpty(),
        nextMatchId = (m["nextMatchId"] as? String).orEmpty(),
        nextSlot = ((m["nextSlot"] as? Number)?.toInt() ?: 0),
      )
    }.orEmpty()

    val bracketSize = ((data["bracketSize"] as? Number)?.toInt() ?: 4)
    val tokensPerPlayer = ((data["tokensPerPlayer"] as? Number)?.toInt() ?: 4).coerceIn(1, 4)
    val rules = decodeRules(data["rules"] as? Map<*, *>, tokensPerPlayer)

    return OnlineTournament(
      tourneyId = tourneyId,
      title = (data["title"] as? String) ?: "Coin Cup",
      hostUid = hostUid,
      hostName = (data["hostName"] as? String) ?: "Host",
      status = (data["status"] as? String) ?: "waiting",
      bracketSize = bracketSize,
      podSize = ((data["podSize"] as? Number)?.toInt() ?: 2).coerceIn(2, 4),
      simultaneousMatches = (data["simultaneousMatches"] as? Boolean) ?: true,
      hostFeeCoins = ((data["hostFeeCoins"] as? Number)?.toInt() ?: (bracketSize * 2)),
      entryFee = ((data["entryFee"] as? Number)?.toInt() ?: 100),
      tokensPerPlayer = tokensPerPlayer,
      rules = rules,
      publicListing = (data["publicListing"] as? Boolean) ?: false,
      participantUids = (data["participantUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
      participants = participants,
      refundedUids = (data["refundedUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
      payoutClaimedUids = (data["payoutClaimedUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty(),
      matches = matches,
      championUid = (data["championUid"] as? String).orEmpty(),
      runnerUpUid = (data["runnerUpUid"] as? String).orEmpty(),
    )
  }

  private fun encodeParticipant(p: OnlineTournamentParticipant): Map<String, Any> = mapOf(
    "uid" to p.uid,
    "name" to p.name.take(24),
    "avatarId" to p.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID),
    "seed" to p.seed,
  )

  private fun encodeMatch(m: OnlineTournamentMatch): Map<String, Any> = mapOf(
    "matchId" to m.matchId,
    "roundIndex" to m.roundIndex,
    "roundLabel" to m.roundLabel,
    "slotIndex" to m.slotIndex,
    "expectedPlayers" to m.expectedPlayers.coerceIn(1, 4),
    "isBye" to m.isBye,
    "players" to m.effectivePlayers.map(::encodeParticipant),
    "player1Uid" to (m.effectivePlayers.getOrNull(0)?.uid ?: m.player1Uid),
    "player1Name" to (m.effectivePlayers.getOrNull(0)?.name ?: m.player1Name),
    "player1AvatarId" to (m.effectivePlayers.getOrNull(0)?.avatarId ?: m.player1AvatarId),
    "player2Uid" to (m.effectivePlayers.getOrNull(1)?.uid ?: m.player2Uid),
    "player2Name" to (m.effectivePlayers.getOrNull(1)?.name ?: m.player2Name),
    "player2AvatarId" to (m.effectivePlayers.getOrNull(1)?.avatarId ?: m.player2AvatarId),
    "winnerUid" to m.winnerUid,
    "roomCode" to m.roomCode,
    "nextMatchId" to m.nextMatchId,
    "nextSlot" to m.nextSlot,
  )

  private fun encodeRules(r: LudoRules): Map<String, Any> = mapOf(
    "needSixToLeaveHome" to r.needSixToLeaveHome,
    "needOneOrSixToLeaveHome" to r.needOneOrSixToLeaveHome,
    "tokensPerPlayer" to r.tokensPerPlayer.coerceIn(1, 4),
    "captureMode" to r.captureMode.name,
    "needSixToCapture" to r.needSixToCapture,
    "capturePenalty" to r.capturePenalty.name,
    "safeStarSquares" to r.safeStarSquares,
    "extraTurnOnSix" to r.extraTurnOnSix,
    "extraTurnOnCapture" to r.extraTurnOnCapture,
    "extraTurnOnCenter" to r.extraTurnOnCenter,
    "threeSixesPenalty" to r.threeSixesPenalty.name,
    "diceCount" to r.diceCount.coerceIn(1, 2),
    "blockingEnabled" to r.blockingEnabled,
    "exactRollToCenter" to r.exactRollToCenter,
    "mustMoveIfAvailable" to r.mustMoveIfAvailable,
    "stackedTokensMoveTogether" to r.stackedTokensMoveTogether,
    "winCondition" to WinCondition.FIRST_TO_FINISH.name,
    "teamMode" to false,
    "turnTimerSeconds" to r.turnTimerSeconds,
  )

  private fun decodeRules(raw: Map<*, *>?, fallbackTokens: Int): LudoRules {
    val classic = LudoRules.classic().copy(tokensPerPlayer = fallbackTokens.coerceIn(1, 4))
    if (raw == null) return classic
    return LudoRules(
      needSixToLeaveHome = (raw["needSixToLeaveHome"] as? Boolean) ?: classic.needSixToLeaveHome,
      needOneOrSixToLeaveHome = (raw["needOneOrSixToLeaveHome"] as? Boolean) ?: classic.needOneOrSixToLeaveHome,
      tokensPerPlayer = ((raw["tokensPerPlayer"] as? Number)?.toInt() ?: classic.tokensPerPlayer).coerceIn(1, 4),
      captureMode = (raw["captureMode"] as? String)
        ?.let { n -> enumValues<CaptureMode>().firstOrNull { it.name == n } }
        ?: classic.captureMode,
      needSixToCapture = (raw["needSixToCapture"] as? Boolean) ?: classic.needSixToCapture,
      capturePenalty = (raw["capturePenalty"] as? String)
        ?.let { n -> enumValues<CapturePenalty>().firstOrNull { it.name == n } }
        ?: classic.capturePenalty,
      safeStarSquares = (raw["safeStarSquares"] as? Boolean) ?: classic.safeStarSquares,
      extraTurnOnSix = (raw["extraTurnOnSix"] as? Boolean) ?: classic.extraTurnOnSix,
      extraTurnOnCapture = (raw["extraTurnOnCapture"] as? Boolean) ?: classic.extraTurnOnCapture,
      extraTurnOnCenter = (raw["extraTurnOnCenter"] as? Boolean) ?: classic.extraTurnOnCenter,
      threeSixesPenalty = (raw["threeSixesPenalty"] as? String)
        ?.let { n -> enumValues<ThreeSixesPenalty>().firstOrNull { it.name == n } }
        ?: classic.threeSixesPenalty,
      diceCount = ((raw["diceCount"] as? Number)?.toInt() ?: classic.diceCount).coerceIn(1, 2),
      blockingEnabled = (raw["blockingEnabled"] as? Boolean) ?: classic.blockingEnabled,
      exactRollToCenter = (raw["exactRollToCenter"] as? Boolean) ?: classic.exactRollToCenter,
      mustMoveIfAvailable = (raw["mustMoveIfAvailable"] as? Boolean) ?: classic.mustMoveIfAvailable,
      stackedTokensMoveTogether = (raw["stackedTokensMoveTogether"] as? Boolean) ?: classic.stackedTokensMoveTogether,
      winCondition = WinCondition.FIRST_TO_FINISH,
      teamMode = false,
      turnTimerSeconds = ((raw["turnTimerSeconds"] as? Number)?.toInt() ?: classic.turnTimerSeconds).coerceAtLeast(0),
    )
  }

  companion object {
    private val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val TOURNEY_CODE_REGEX = Regex("^[A-Z0-9_\\-]{6,16}$")

    fun generateTourneyId(): String = "CUP" + buildString(5) {
      repeat(5) { append(ALPHABET[Random.nextInt(ALPHABET.length)]) }
    }
  }
}

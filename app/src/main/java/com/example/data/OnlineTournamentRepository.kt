package com.example.data

import android.content.Context
import com.example.R
import com.example.game.LudoRules
import com.example.game.PlayerColor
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
        .limit(25)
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
        .limit(15)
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
  ): Result<OnlineTournament> {
    val size = if (bracketSize >= 8) 8 else 4
    val fee = if (entryFee in CoinEconomyCatalog.TOURNAMENT_ENTRY_FEES) entryFee else 100
    val tokens = if (tokensPerPlayer in setOf(1, 2, 4)) tokensPerPlayer else 4
    val cleanTitle = title.trim().ifBlank { "$fee Coin Cup" }.take(36)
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
      val txId = "tourney_in_${tourneyId}_$uid"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)
      val hostParticipant = OnlineTournamentParticipant(
        uid = uid,
        name = cleanName,
        avatarId = safeAvatar,
        seed = 1,
      )

      db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Syncing player profile... retry in a moment.")
        }
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        if (currentCoins < fee) {
          throw IllegalStateException("Insufficient Coins: need $fee Coins to host this tournament.")
        }
        val afterCoins = currentCoins - fee

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "TOURNAMENT_ENTRY",
            "delta" to -fee,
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
        tx.set(
          tourneyRef,
          mapOf(
            "tourneyId" to tourneyId,
            "title" to cleanTitle,
            "hostUid" to uid,
            "hostName" to cleanName,
            "status" to "waiting",
            "bracketSize" to size,
            "entryFee" to fee,
            "tokensPerPlayer" to tokens,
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
          entryFee = fee,
          tokensPerPlayer = tokens,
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

      // If host cancelled above, claim host's atomic refund right away.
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
        if (tx.get(refLedgerRef).exists()) return@runTransaction 0
        val tourneySnap = tx.get(tourneyRef)
        val tourney = parseTournament(tourneySnap) ?: return@runTransaction 0
        if (tourney.status != "cancelled" || uid !in tourney.participantUids) {
          return@runTransaction 0
        }
        val userSnap = tx.get(userRef)
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = currentCoins + tourney.entryFee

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
        tourney.entryFee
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
    if (uid != match.player1Uid && uid != match.player2Uid) {
      return Result.failure(IllegalStateException("You are not assigned to this bracket match."))
    }
    if (match.winnerUid.isNotBlank()) {
      return Result.failure(IllegalStateException("This bracket duel has already finished."))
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
          return Result.failure(IllegalStateException("Duel finished — bracket updated."))
        }
        "closed" -> staleClosedCode = match.roomCode
        else -> if (existingSnap?.exists() != true) staleClosedCode = match.roomCode
      }
    }

    val duelRules = LudoRules.classic().copy(tokensPerPlayer = tourney.tokensPerPlayer)
    val roomCodeCandidate = if (staleClosedCode.isBlank()) {
      "TM${tourney.tourneyId.take(7)}$matchId".uppercase().take(16)
    } else {
      "TM${tourney.tourneyId.take(5)}$matchId${Random.nextInt(10, 99)}".uppercase().take(16)
    }

    // Attempt creation; if opponent created the fresh room simultaneously, join instead.
    val createRes = onlineRepo.createTournamentDuelRoom(
      roomCode = roomCodeCandidate,
      playerName = playerName,
      avatarId = avatarId,
      tokensPerPlayer = duelRules.tokensPerPlayer,
      tourneyId = tourney.tourneyId,
      matchId = matchId,
      tokenStyle = tokenStyle,
    )
    val room = createRes.getOrElse {
      return onlineRepo.joinRoom(roomCodeCandidate, playerName, avatarId, tokenStyle)
    }

    // Bind roomCode on the tournament match document if empty or replacing a closed room.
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

      val updated = db.runTransaction { tx ->
        val latestSnap = tx.get(tourneyRef)
        val latest = parseTournament(latestSnap) ?: return@runTransaction null
        val latestMatch = latest.matches.firstOrNull { it.matchId == matchId } ?: return@runTransaction latest
        if (latestMatch.winnerUid.isNotBlank()) return@runTransaction latest

        val advance = OnlineTournamentEngine.advanceMatchWinner(latest.matches, matchId, winnerUid)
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
      OnlineTournamentMatch(
        matchId = (m["matchId"] as? String) ?: return@mapNotNull null,
        roundIndex = ((m["roundIndex"] as? Number)?.toInt() ?: 0),
        roundLabel = (m["roundLabel"] as? String) ?: "Round",
        slotIndex = ((m["slotIndex"] as? Number)?.toInt() ?: 0),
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

    return OnlineTournament(
      tourneyId = tourneyId,
      title = (data["title"] as? String) ?: "Coin Cup",
      hostUid = hostUid,
      hostName = (data["hostName"] as? String) ?: "Host",
      status = (data["status"] as? String) ?: "waiting",
      bracketSize = ((data["bracketSize"] as? Number)?.toInt() ?: 4),
      entryFee = ((data["entryFee"] as? Number)?.toInt() ?: 100),
      tokensPerPlayer = ((data["tokensPerPlayer"] as? Number)?.toInt() ?: 4),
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
    "player1Uid" to m.player1Uid,
    "player1Name" to m.player1Name,
    "player1AvatarId" to m.player1AvatarId,
    "player2Uid" to m.player2Uid,
    "player2Name" to m.player2Name,
    "player2AvatarId" to m.player2AvatarId,
    "winnerUid" to m.winnerUid,
    "roomCode" to m.roomCode,
    "nextMatchId" to m.nextMatchId,
    "nextSlot" to m.nextSlot,
  )

  companion object {
    private val ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val TOURNEY_CODE_REGEX = Regex("^[A-Z0-9_\\-]{6,16}$")

    fun generateTourneyId(): String = "CUP" + buildString(5) {
      repeat(5) { append(ALPHABET[Random.nextInt(ALPHABET.length)]) }
    }
  }
}

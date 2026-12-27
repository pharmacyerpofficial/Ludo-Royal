package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.game.AiDifficulty
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import kotlin.random.Random

@Keep
@IgnoreExtraProperties
data class OnlineMember(
  val uid: String = "",
  val name: String = "Player",
  val avatarId: Int = 0,
  val color: PlayerColor = PlayerColor.RED,
  val tokenStyle: String = "token_classic",
)

@Keep
@IgnoreExtraProperties
data class OnlineRoom(
  val roomCode: String = "",
  val hostUid: String = "",
  val hostName: String = "Host",
  val status: String = "waiting",
  val matchMode: String = "friends",
  val publicRoom: Boolean = true,
  val publicListing: Boolean = true,
  val maxPlayers: Int = 4,
  val hostColor: PlayerColor = PlayerColor.RED,
  val memberUids: List<String> = emptyList(),
  val members: List<OnlineMember> = emptyList(),
  val rules: LudoRules = LudoRules.classic(),
  val winnerUids: List<String> = emptyList(),
  val standingsUids: List<String> = emptyList(),
  val firstOpeningUid: String = "",
  val firstHomeUid: String = "",
  val dayKey: String = "",
  val actionSummaryByUid: Map<String, OnlineActionSummary> = emptyMap(),
  val tournamentId: String = "",
  val tournamentMatchId: String = "",
  val seq: Int = 0,
  val botCount: Int = 0,
  val botBackfillUsed: Boolean = false,
  val rematchRoomCode: String = "",
  val createdAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
  val presenceByUid: Map<String, Long> = emptyMap(),
  val graceDeadlineByUid: Map<String, Long> = emptyMap(),
  val disconnectedUids: List<String> = emptyList(),
  val turnStartedAtMs: Long = 0L,
  val turnDeadlineMs: Long = 0L,
  val missedTurnsByUid: Map<String, Int> = emptyMap(),
  val afkConvertedUids: List<String> = emptyList(),
) {
  val isQuickMatch: Boolean
    get() = matchMode == "random" || matchMode == "quick"

  val isTournamentMatch: Boolean
    get() = matchMode == "tournament"

  val isCoinRankedMatch: Boolean
    get() = isQuickMatch || isTournamentMatch

  fun buildMatchConfig(): MatchConfig {
    val targetCount = maxPlayers.coerceIn(maxOf(2, members.size), 4)
    val usedColors = mutableSetOf<PlayerColor>()
    val seats = MutableList(4) { idx ->
      SeatConfig(
        seatIndex = idx,
        isBot = true,
        difficulty = AiDifficulty.MEDIUM,
        name = PlayerColor.ALL_COLORS[idx].botName,
        color = PlayerColor.ALL_COLORS[idx],
      )
    }

    members.take(4).forEachIndexed { idx, m ->
      val color = if (m.color !in usedColors) {
        m.color
      } else {
        PlayerColor.ALL_COLORS.first { it !in usedColors }
      }
      usedColors += color
      seats[idx] = SeatConfig(
        seatIndex = idx,
        isBot = false,
        difficulty = AiDifficulty.MEDIUM,
        name = m.name.ifBlank { "Player ${idx + 1}" },
        color = color,
        tokenStyleId = OnlineMatchRepository.sanitizeTokenStyle(m.tokenStyle),
      )
    }

    for (idx in members.size.coerceAtMost(4) until 4) {
      val color = PlayerColor.ALL_COLORS.first { it !in usedColors }
      usedColors += color
      seats[idx] = SeatConfig(
        seatIndex = idx,
        isBot = true,
        difficulty = AiDifficulty.MEDIUM,
        name = color.botName,
        color = color,
      )
    }

    val normalizedRules = rules.copy(
      teamMode = rules.teamMode && LudoRules.isTeamModeSupported(targetCount),
      tokensPerPlayer = rules.tokensPerPlayer.coerceIn(1, 4),
      diceCount = rules.diceCount.coerceIn(1, 2),
    )
    return MatchConfig(
      playerCount = targetCount,
      seats = seats,
      rules = normalizedRules,
    )
  }
}

@Keep
@IgnoreExtraProperties
data class OnlineEvent(
  val id: String = "",
  val roomId: String = "",
  val memberUids: List<String> = emptyList(),
  val senderUid: String = "",
  val kind: String = "",
  val playerColor: PlayerColor = PlayerColor.RED,
  val seq: Int = 0,
  val diceValues: List<Int> = emptyList(),
  val dieIndex: Int = 0,
  val tokenId: Int = 0,
  val promotionName: String = "",
  val createdAtMs: Long = 0L,
)

class OnlineMatchRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  val isTrustedBackendConfigured: Boolean
    get() = backendApi.isConfigured()

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google before accessing Online Multiplayer.")
  }

  fun observePublicWaitingRooms(): Flow<List<OnlineRoom>> = flow {
    val uid = requireUserId()
    val path = "online_rooms"
    emitAll(
      db.collection(path)
        .whereEqualTo("publicListing", true)
        .limit(20)
        .snapshots()
        .map { snapshot ->
          val nowMs = System.currentTimeMillis()
          snapshot.documents.mapNotNull(::parseRoomStatic)
            .filter { room ->
              room.status == "waiting" &&
                room.memberUids.size < room.maxPlayers &&
                (room.updatedAtMs == 0L || nowMs - room.updatedAtMs <= STALE_WAITING_ROOM_MS)
            }
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  fun observeRoom(roomId: String): Flow<OnlineRoom?> = flow {
    val uid = requireUserId()
    val docRef = db.collection("online_rooms").document(roomId)
    emitAll(
      docRef.snapshots()
        .map { snap -> if (snap.exists()) parseRoomStatic(snap) else null }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.GET, docRef.path)
          }
          throw error
        },
    )
  }

  fun observeRoomEvents(roomId: String): Flow<List<OnlineEvent>> = flow {
    val uid = requireUserId()
    val path = "online_rooms/$roomId/events"
    emitAll(
      db.collection("online_rooms")
        .document(roomId)
        .collection("events")
        .whereArrayContains("memberUids", uid)
        .snapshots(com.google.firebase.firestore.MetadataChanges.EXCLUDE)
        .map { snapshot ->
          snapshot.documents.mapNotNull(::parseEvent)
            .sortedWith(compareBy<OnlineEvent> { it.seq }.thenBy { it.createdAtMs }.thenBy { it.id })
        }
        .catch { error ->
          val firestoreError = generateSequence(error) { it.cause }
            .filterIsInstance<FirebaseFirestoreException>()
            .firstOrNull()
          if (firestoreError == null && error is CancellationException) throw error
          val exceptionToLog = firestoreError ?: (error as? Exception)
          if (exceptionToLog != null && auth.currentUser?.uid == uid) {
            handleFirestoreError(exceptionToLog, OperationType.LIST, path)
          }
          throw error
        },
    )
  }

  suspend fun createRoom(
    playerName: String,
    avatarId: Int,
    publicRoom: Boolean,
    config: MatchConfig,
    matchMode: String = "friends",
    explicitRoomCode: String? = null,
    tournamentId: String = "",
    tournamentMatchId: String = "",
    tokenStyle: String = "token_classic",
  ): Result<OnlineRoom> {
    var path = "online_rooms"
    return try {
      val uid = requireUserId()
      val safeName = playerName.trim().ifBlank { "Player 1" }.take(24)
      val safeAvatar = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val safeTokenStyle = sanitizeTokenStyle(tokenStyle)
      val normalizedMode = when (matchMode) {
        "random", "quick" -> "random"
        "tournament" -> "tournament"
        else -> "friends"
      }
      val effectivePublic = when (normalizedMode) {
        "random" -> true
        "tournament" -> false
        else -> publicRoom
      }
      val maxPlayers = config.playerCount.coerceIn(2, 4)
      val hostColor = if (normalizedMode == "random") {
        PlayerColor.CLASSIC_COLORS.random()
      } else {
        config.seats.firstOrNull()?.color ?: PlayerColor.RED
      }
      val normalizedRules = config.rules.copy(
        tokensPerPlayer = config.rules.tokensPerPlayer.coerceIn(1, 4),
        diceCount = config.rules.diceCount.coerceIn(1, 2),
        teamMode = config.rules.teamMode && LudoRules.isTeamModeSupported(maxPlayers),
      )

      var roomCode = explicitRoomCode?.trim()?.uppercase()?.take(16) ?: generateRoomCode()
      var docRef = db.collection("online_rooms").document(roomCode)
      if (explicitRoomCode == null) {
        repeat(3) {
          val snap = docRef.get().await()
          if (!snap.exists()) return@repeat
          roomCode = generateRoomCode()
          docRef = db.collection("online_rooms").document(roomCode)
        }
      }
      path = docRef.path

      val member = OnlineMember(
        uid = uid,
        name = safeName,
        avatarId = safeAvatar,
        color = hostColor,
        tokenStyle = safeTokenStyle,
      )
      val membersList = listOf(encodeMember(member))
      val payload = mapOf(
        "roomCode" to roomCode,
        "hostUid" to uid,
        "hostName" to safeName,
        "status" to "waiting",
        "matchMode" to normalizedMode,
        "publicRoom" to effectivePublic,
        "publicListing" to effectivePublic,
        "maxPlayers" to maxPlayers,
        "hostColor" to hostColor.name,
        "memberUids" to listOf(uid),
        "members" to membersList,
        "rules" to encodeRules(normalizedRules),
        "winnerUids" to emptyList<String>(),
        "standingsUids" to emptyList<String>(),
        "firstOpeningUid" to "",
        "firstHomeUid" to "",
        "dayKey" to "",
        "actionSummaryByUid" to emptyMap<String, Any>(),
        "tournamentId" to tournamentId.take(32),
        "tournamentMatchId" to tournamentMatchId.take(16),
        "seq" to 0,
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()

      Result.success(
        OnlineRoom(
          roomCode = roomCode,
          hostUid = uid,
          hostName = safeName,
          status = "waiting",
          matchMode = normalizedMode,
          publicRoom = effectivePublic,
          publicListing = effectivePublic,
          maxPlayers = maxPlayers,
          hostColor = hostColor,
          memberUids = listOf(uid),
          members = listOf(member),
          rules = normalizedRules,
          winnerUids = emptyList(),
          standingsUids = emptyList(),
          firstOpeningUid = "",
          firstHomeUid = "",
          dayKey = "",
          actionSummaryByUid = emptyMap(),
          tournamentId = tournamentId.take(32),
          tournamentMatchId = tournamentMatchId.take(16),
          seq = 0,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, path)
      Result.failure(e)
    }
  }

  suspend fun createTournamentDuelRoom(
    roomCode: String,
    playerName: String,
    avatarId: Int,
    tokensPerPlayer: Int,
    tourneyId: String,
    matchId: String,
    tokenStyle: String = "token_classic",
    podSize: Int = 2,
    rulesTemplate: LudoRules = LudoRules.classic(),
  ): Result<OnlineRoom> {
    val safePod = podSize.coerceIn(2, 4)
    val config = MatchConfig(
      playerCount = safePod,
      rules = rulesTemplate.copy(
        tokensPerPlayer = tokensPerPlayer.coerceIn(1, 4),
        teamMode = false,
        winCondition = WinCondition.FIRST_TO_FINISH,
      ),
    )
    return createRoom(
      playerName = playerName,
      avatarId = avatarId,
      publicRoom = false,
      config = config,
      matchMode = "tournament",
      explicitRoomCode = roomCode,
      tournamentId = tourneyId,
      tournamentMatchId = matchId,
      tokenStyle = tokenStyle,
    )
  }

  suspend fun joinRoom(
    rawCode: String,
    playerName: String,
    avatarId: Int,
    tokenStyle: String = "token_classic",
  ): Result<OnlineRoom> {
    val roomCode = rawCode.trim().uppercase()
    if (!ROOM_CODE_REGEX.matches(roomCode)) {
      return Result.failure(IllegalArgumentException("Enter a valid 4–16 character room code."))
    }
    val docRef = db.collection("online_rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      val safeName = playerName.trim().ifBlank { "Player" }.take(24)
      val safeAvatar = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val safeTokenStyle = sanitizeTokenStyle(tokenStyle)

      val joinedRoom = db.runTransaction { tx ->
        val snap = tx.get(docRef)
        if (!snap.exists()) {
          throw IllegalStateException("Room $roomCode not found.")
        }
        val room = parseRoomStatic(snap)
          ?: throw IllegalStateException("Room $roomCode data is invalid.")

        if (uid in room.memberUids) {
          return@runTransaction room
        }
        if (room.status != "waiting") {
          throw IllegalStateException("Match already started or room is closed.")
        }
        val nowMs = System.currentTimeMillis()
        if (room.isQuickMatch && room.updatedAtMs > 0L && nowMs - room.updatedAtMs > STALE_WAITING_ROOM_MS) {
          throw IllegalStateException("This matchmaking room expired. Searching again…")
        }
        if (room.memberUids.size >= room.maxPlayers) {
          throw IllegalStateException("Room $roomCode is already full.")
        }

        val usedColors = room.members.map { it.color }.toSet()
        val availableClassic = PlayerColor.CLASSIC_COLORS.filter { it !in usedColors }
        val assignedColor = if (room.isQuickMatch && availableClassic.isNotEmpty()) {
          availableClassic.random()
        } else {
          PlayerColor.ALL_COLORS.first { it !in usedColors }
        }
        val newMember = OnlineMember(
          uid = uid,
          name = safeName,
          avatarId = safeAvatar,
          color = assignedColor,
          tokenStyle = safeTokenStyle,
        )
        val updatedMembers = room.members + newMember
        val updatedUids = room.memberUids + uid

        tx.update(
          docRef,
          mapOf(
            "memberUids" to updatedUids,
            "members" to updatedMembers.map(::encodeMember),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        room.copy(memberUids = updatedUids, members = updatedMembers)
      }.await()

      Result.success(joinedRoom)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun randomMatch(
    playerName: String,
    avatarId: Int,
    fallbackConfig: MatchConfig,
    tokenStyle: String = "token_classic",
  ): Result<OnlineRoom> {
    return try {
      val uid = requireUserId()
      val nowMs = System.currentTimeMillis()

      // Prevent duplicate queue entries or simultaneous active random matches.
      val existingMemberRooms = db.collection("online_rooms")
        .whereArrayContains("memberUids", uid)
        .limit(10)
        .get()
        .await()
        .documents
        .mapNotNull(::parseRoomStatic)

      val targetPlayers = fallbackConfig.playerCount.coerceIn(2, 4)
      val targetTokens = fallbackConfig.rules.tokensPerPlayer.coerceIn(1, 4)

      var reusableWaitingRoom: OnlineRoom? = null
      for (room in existingMemberRooms) {
        val ageMs = if (room.updatedAtMs > 0L) nowMs - room.updatedAtMs else 0L
        when (room.status) {
          "waiting" -> {
            val matchesPrefs = room.isQuickMatch &&
              room.maxPlayers == targetPlayers &&
              room.rules.tokensPerPlayer == targetTokens
            if (ageMs > STALE_WAITING_ROOM_MS || !matchesPrefs) {
              if (room.hostUid == uid) {
                finishOrCloseRoom(room.roomCode, "closed")
              } else {
                leaveWaitingRoom(room.roomCode)
              }
            } else if (reusableWaitingRoom == null) {
              reusableWaitingRoom = room
            }
          }
          "playing" -> {
            if (!room.isTournamentMatch && ageMs <= STALE_ACTIVE_ROOM_MS) {
              return Result.failure(
                IllegalStateException("You already have an active match (${room.roomCode}) in progress."),
              )
            }
          }
        }
      }

      if (reusableWaitingRoom != null) {
        return Result.success(reusableWaitingRoom)
      }

      val candidates = db.collection("online_rooms")
        .whereEqualTo("publicListing", true)
        .limit(24)
        .get()
        .await()
        .documents
        .mapNotNull(::parseRoomStatic)
        .filter { room ->
          val ageMs = if (room.updatedAtMs > 0L) nowMs - room.updatedAtMs else 0L
          room.status == "waiting" &&
            room.isQuickMatch &&
            room.hostUid != uid &&
            uid !in room.memberUids &&
            room.maxPlayers == targetPlayers &&
            room.rules.tokensPerPlayer == targetTokens &&
            room.memberUids.size < room.maxPlayers &&
            ageMs <= STALE_WAITING_ROOM_MS
        }

      for (candidate in candidates) {
        val joined = joinRoom(candidate.roomCode, playerName, avatarId, tokenStyle)
        if (joined.isSuccess) return joined
      }

      val randomHostColor = PlayerColor.CLASSIC_COLORS.random()
      val randomSeats = fallbackConfig.seats.mapIndexed { idx, seat ->
        if (idx == 0) seat.copy(color = randomHostColor) else seat
      }
      val normalizedConfig = fallbackConfig.copy(
        playerCount = targetPlayers,
        seats = randomSeats,
        rules = fallbackConfig.rules.copy(
          tokensPerPlayer = targetTokens,
          teamMode = false,
        ),
      )
      createRoom(
        playerName = playerName,
        avatarId = avatarId,
        publicRoom = true,
        config = normalizedConfig,
        matchMode = "random",
        tokenStyle = tokenStyle,
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "online_rooms")
      Result.failure(e)
    }
  }

  suspend fun quickMatch(
    playerName: String,
    avatarId: Int,
    fallbackConfig: MatchConfig,
    tokenStyle: String = "token_classic",
  ): Result<OnlineRoom> = randomMatch(playerName, avatarId, fallbackConfig, tokenStyle)

  suspend fun updateHostLobbyConfig(
    roomCode: String,
    publicRoom: Boolean,
    maxPlayers: Int,
    hostColor: PlayerColor,
    rules: LudoRules,
    hostTokenStyle: String? = null,
  ): Result<Unit> {
    val docRef = db.collection("online_rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        val room = parseRoomStatic(snap) ?: throw IllegalStateException("Room no longer exists.")
        check(room.hostUid == uid) { "Only the host can modify room settings." }
        check(room.status == "waiting") { "Room has already started." }

        val clampedMax = maxPlayers.coerceIn(maxOf(2, room.memberUids.size), 4)
        val normalizedRules = rules.copy(
          tokensPerPlayer = rules.tokensPerPlayer.coerceIn(1, 4),
          diceCount = rules.diceCount.coerceIn(1, 2),
          teamMode = rules.teamMode && LudoRules.isTeamModeSupported(clampedMax),
        )

        val usedColors = mutableSetOf(hostColor)
        val updatedMembers = room.members.mapIndexed { idx, member ->
          if (idx == 0 && member.uid == uid) {
            member.copy(
              color = hostColor,
              tokenStyle = hostTokenStyle?.let(::sanitizeTokenStyle) ?: member.tokenStyle,
            )
          } else {
            val nextColor = if (member.color !in usedColors) {
              member.color
            } else {
              PlayerColor.ALL_COLORS.first { it !in usedColors }
            }
            usedColors += nextColor
            member.copy(color = nextColor)
          }
        }

        val effectivePublic = if (room.isQuickMatch) true else if (room.isTournamentMatch) false else publicRoom
        tx.update(
          docRef,
          mapOf(
            "publicRoom" to effectivePublic,
            "publicListing" to effectivePublic,
            "maxPlayers" to clampedMax,
            "hostColor" to hostColor.name,
            "rules" to encodeRules(normalizedRules),
            "members" to updatedMembers.map(::encodeMember),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun leaveWaitingRoom(roomCode: String): Result<Unit> {
    val docRef = db.collection("online_rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        if (!snap.exists()) return@runTransaction
        val room = parseRoomStatic(snap) ?: return@runTransaction
        if (room.status in setOf("finished", "closed")) return@runTransaction

        if (room.hostUid == uid) {
          if (room.status == "waiting") {
            tx.delete(docRef)
          } else {
            tx.update(
              docRef,
              mapOf(
                "status" to "closed",
                "publicListing" to false,
                "winnerUids" to emptyList<String>(),
                "standingsUids" to emptyList<String>(),
                "firstOpeningUid" to "",
                "firstHomeUid" to "",
                "dayKey" to "",
                "actionSummaryByUid" to emptyMap<String, Any>(),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        } else if (room.status == "waiting" && uid in room.memberUids) {
          val remainingMembers = room.members.filterNot { it.uid == uid }
          val remainingUids = room.memberUids.filterNot { it == uid }
          if (remainingUids.isNotEmpty()) {
            tx.update(
              docRef,
              mapOf(
                "memberUids" to remainingUids,
                "members" to remainingMembers.map(::encodeMember),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            )
          }
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun startMatch(
    room: OnlineRoom,
    hostTokenStyle: String? = null,
    backfillBots: Boolean = false,
  ): Result<MatchConfig> {
    val docRef = db.collection("online_rooms").document(room.roomCode)
    return try {
      val uid = requireUserId()
      check(room.hostUid == uid) { "Only host can start match." }
      if (backfillBots) {
        check(room.isQuickMatch && room.memberUids.isNotEmpty()) {
          "Bot backfill requires an active quick match room."
        }
      } else {
        check(room.memberUids.size >= 2) { "At least 2 online players are needed to start." }
      }

      val usedColors = mutableSetOf<PlayerColor>()
      val finalizedMembers = room.members.take(4).map { m ->
        val c = if (m.color !in usedColors) m.color else PlayerColor.ALL_COLORS.first { it !in usedColors }
        usedColors += c
        val updatedTokenStyle = if (m.uid == uid && hostTokenStyle != null) {
          sanitizeTokenStyle(hostTokenStyle)
        } else {
          sanitizeTokenStyle(m.tokenStyle)
        }
        m.copy(color = c, tokenStyle = updatedTokenStyle)
      }

      if (backendApi.isConfigured()) {
        if (hostTokenStyle != null) {
          runCatching {
            docRef.update(
              mapOf(
                "members" to finalizedMembers.map(::encodeMember),
                "updatedAt" to FieldValue.serverTimestamp(),
              ),
            ).await()
          }
        }
        backendApi.startMatch(room.roomCode, backfillBots = backfillBots).getOrThrow()
      } else {
        docRef.update(
          mapOf(
            "status" to "playing",
            "publicListing" to false,
            "members" to finalizedMembers.map(::encodeMember),
            "seq" to 0,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }

      Result.success(room.copy(status = "playing", publicListing = false, members = finalizedMembers).buildMatchConfig())
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun rollBackendDice(roomCode: String, expectedSeq: Int? = null): Result<BackendMatchActionResponse> =
    backendApi.rollDice(roomCode, expectedSeq)

  suspend fun selectBackendDie(roomCode: String, dieIndex: Int, expectedSeq: Int? = null): Result<BackendMatchActionResponse> =
    backendApi.selectDie(roomCode, dieIndex, expectedSeq)

  suspend fun moveBackendToken(
    roomCode: String,
    dieIndex: Int,
    tokenId: Int,
    promotionName: String = "",
    expectedSeq: Int? = null,
  ): Result<BackendMatchActionResponse> =
    backendApi.moveToken(roomCode, dieIndex, tokenId, promotionName, expectedSeq)

  suspend fun skipBackendTurn(roomCode: String, expectedSeq: Int? = null): Result<BackendMatchActionResponse> =
    backendApi.skipTurn(roomCode, expectedSeq)

  suspend fun forfeitBackendMatch(roomCode: String, expectedSeq: Int? = null): Result<BackendMatchActionResponse> =
    backendApi.forfeitMatch(roomCode, expectedSeq)

  suspend fun timeoutOnlineTurn(roomCode: String): Result<BackendMatchActionResponse> =
    backendApi.timeoutTurn(roomCode)

  suspend fun sendHeartbeat(roomCode: String): Result<Unit> =
    backendApi.heartbeatRoom(roomCode)

  suspend fun markDisconnected(roomCode: String, targetUid: String = ""): Result<Long> =
    backendApi.markPlayerDisconnected(roomCode, targetUid)

  suspend fun claimDisconnectForfeit(roomCode: String, targetUid: String): Result<BackendMatchActionResponse> =
    backendApi.claimDisconnectForfeit(roomCode, targetUid)

  suspend fun createOrJoinRematch(
    roomCode: String,
    playerName: String,
    avatarId: Int,
    tokenStyle: String,
  ): Result<String> = backendApi.createOrJoinRematch(roomCode, playerName, avatarId, tokenStyle)

  suspend fun findActiveRejoinableRoom(): OnlineRoom? {
    val uid = auth.currentUser?.uid ?: return null
    val nowMs = System.currentTimeMillis()
    return runCatching {
      db.collection("online_rooms")
        .whereArrayContains("memberUids", uid)
        .limit(10)
        .get()
        .await()
        .documents
        .mapNotNull(::parseRoomStatic)
        .firstOrNull { room ->
          room.status == "playing" && (room.updatedAtMs == 0L || nowMs - room.updatedAtMs <= STALE_ACTIVE_ROOM_MS)
        }
    }.getOrNull()
  }

  /**
   * Aborts/closes a waiting or abandoned room without declaring winners or stats.
   * Competitive settlement ("finished") is strictly backend-only.
   */
  suspend fun finishOrCloseRoom(
    roomCode: String,
    finishStatus: String = "closed",
    @Suppress("UNUSED_PARAMETER") winnerUids: List<String> = emptyList(),
    @Suppress("UNUSED_PARAMETER") standingsUids: List<String> = emptyList(),
    @Suppress("UNUSED_PARAMETER") firstOpeningUid: String = "",
    @Suppress("UNUSED_PARAMETER") firstHomeUid: String = "",
    @Suppress("UNUSED_PARAMETER") dayKey: String = MatchRewardCalculator.currentDayKey(),
    @Suppress("UNUSED_PARAMETER") actionSummaryByUid: Map<String, OnlineActionSummary> = emptyMap(),
  ): Result<Unit> {
    if (finishStatus == "finished") {
      return Result.failure(
        IllegalStateException("Online match results must be settled by the trusted backend."),
      )
    }
    val docRef = db.collection("online_rooms").document(roomCode)
    return try {
      val uid = requireUserId()
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        if (!snap.exists()) return@runTransaction
        val room = parseRoomStatic(snap) ?: return@runTransaction
        if (room.hostUid != uid) return@runTransaction
        if (room.status in setOf("finished", "closed")) return@runTransaction
        if (room.status == "waiting") {
          tx.delete(docRef)
          return@runTransaction
        }
        tx.update(
          docRef,
          mapOf(
            "status" to "closed",
            "publicListing" to false,
            "winnerUids" to emptyList<String>(),
            "standingsUids" to emptyList<String>(),
            "firstOpeningUid" to "",
            "firstHomeUid" to "",
            "dayKey" to "",
            "actionSummaryByUid" to emptyMap<String, Any>(),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun sendEvent(
    roomCode: String,
    memberUids: List<String>,
    eventId: String,
    kind: String,
    playerColor: PlayerColor,
    seq: Int = 0,
    diceValues: List<Int> = emptyList(),
    dieIndex: Int = 0,
    tokenId: Int = 0,
    promotionName: String = "",
  ): Result<Unit> {
    val docRef = db.collection("online_rooms")
      .document(roomCode)
      .collection("events")
      .document(eventId)
    return try {
      val uid = requireUserId()
      val payload = mapOf(
        "roomId" to roomCode,
        "memberUids" to memberUids,
        "senderUid" to uid,
        "kind" to kind,
        "playerColor" to playerColor.name,
        "seq" to seq.coerceIn(0, 100000),
        "diceValues" to diceValues.take(2),
        "dieIndex" to dieIndex.coerceIn(0, 1),
        "tokenId" to tokenId.coerceIn(0, 3),
        "promotionName" to promotionName.take(16),
        "createdAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  private fun parseEvent(doc: DocumentSnapshot): OnlineEvent? {
    val data = doc.data ?: return null
    val roomId = (data["roomId"] as? String) ?: return null
    val senderUid = (data["senderUid"] as? String) ?: return null
    val kind = (data["kind"] as? String) ?: return null
    val color = (data["playerColor"] as? String)?.let(::parseColorStatic) ?: PlayerColor.RED
    val memberUids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
    val seq = ((data["seq"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
    val diceValues = (data["diceValues"] as? List<*>)
      ?.mapNotNull { (it as? Number)?.toInt()?.coerceIn(1, 6) }
      .orEmpty()
    val dieIndex = ((data["dieIndex"] as? Number)?.toInt() ?: 0).coerceIn(0, 1)
    val tokenId = ((data["tokenId"] as? Number)?.toInt() ?: 0).coerceIn(0, 3)
    val promotionName = (data["promotionName"] as? String).orEmpty()
    val ts = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
    val createdAtMs = ts?.toDate()?.time ?: 0L

    return OnlineEvent(
      id = doc.id,
      roomId = roomId,
      memberUids = memberUids,
      senderUid = senderUid,
      kind = kind,
      playerColor = color,
      seq = seq,
      diceValues = diceValues,
      dieIndex = dieIndex,
      tokenId = tokenId,
      promotionName = promotionName,
      createdAtMs = createdAtMs,
    )
  }

  private fun encodeMember(m: OnlineMember): Map<String, Any> = mapOf(
    "uid" to m.uid,
    "name" to m.name.take(24),
    "avatarId" to m.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID),
    "color" to m.color.name,
    "tokenStyle" to sanitizeTokenStyle(m.tokenStyle),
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
    "winCondition" to r.winCondition.name,
    "teamMode" to r.teamMode,
    "turnTimerSeconds" to r.turnTimerSeconds,
  )

  companion object {
    private const val STALE_WAITING_ROOM_MS = 10 * 60_000L
    private const val STALE_ACTIVE_ROOM_MS = 2 * 60 * 60_000L
    private val ROOM_CODE_ALPHABET = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789"
    private val ROOM_CODE_REGEX = Regex("^[A-Z0-9_\\-]{4,16}$")

    fun generateRoomCode(): String = buildString(6) {
      repeat(6) {
        append(ROOM_CODE_ALPHABET[Random.nextInt(ROOM_CODE_ALPHABET.length)])
      }
    }

    internal fun sanitizeTokenStyle(raw: String?): String =
      raw?.trim()?.takeIf { it.isNotEmpty() && it.length <= 48 } ?: "token_classic"

    fun parseRoomStatic(doc: DocumentSnapshot): OnlineRoom? {
      val data = doc.data ?: return null
      val roomCode = (data["roomCode"] as? String) ?: doc.id
      val hostUid = (data["hostUid"] as? String) ?: return null
      val hostName = (data["hostName"] as? String) ?: "Host"
      val status = (data["status"] as? String) ?: "waiting"
      val matchMode = (data["matchMode"] as? String)
        ?.takeIf { it in setOf("random", "quick", "friends", "tournament") }
        ?: "friends"
      val publicRoom = (data["publicRoom"] as? Boolean) ?: true
      val publicListing = (data["publicListing"] as? Boolean) ?: (publicRoom && status == "waiting")
      val maxPlayers = ((data["maxPlayers"] as? Number)?.toInt() ?: 4).coerceIn(2, 4)
      val hostColor = (data["hostColor"] as? String)?.let(::parseColorStatic) ?: PlayerColor.RED
      val memberUids = (data["memberUids"] as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
      val rawMembers = (data["members"] as? List<*>) ?: emptyList<Any>()
      val members = rawMembers.mapNotNull { entry ->
        val m = entry as? Map<*, *> ?: return@mapNotNull null
        val uid = (m["uid"] as? String) ?: return@mapNotNull null
        OnlineMember(
          uid = uid,
          name = (m["name"] as? String) ?: "Player",
          avatarId = ((m["avatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
          color = (m["color"] as? String)?.let(::parseColorStatic) ?: PlayerColor.RED,
          tokenStyle = sanitizeTokenStyle(m["tokenStyle"] as? String),
        )
      }
      val rules = decodeRulesStatic(data["rules"] as? Map<*, *>)
      val winnerUids = (data["winnerUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val standingsUids = (data["standingsUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val firstOpeningUid = (data["firstOpeningUid"] as? String).orEmpty()
      val firstHomeUid = (data["firstHomeUid"] as? String).orEmpty()
      val dayKey = (data["dayKey"] as? String).orEmpty()
      val rawSummaryMap = (data["actionSummaryByUid"] as? Map<*, *>).orEmpty()
      val actionSummaryByUid = buildMap {
        rawSummaryMap.forEach { (k, v) ->
          val uid = k as? String ?: return@forEach
          val map = v as? Map<*, *> ?: return@forEach
          put(
            uid,
            OnlineActionSummary(
              sixes = ((map["sixes"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
              captures = ((map["captures"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
              homes = ((map["homes"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
            ),
          )
        }
      }
      val tournamentId = (data["tournamentId"] as? String).orEmpty()
      val tournamentMatchId = (data["tournamentMatchId"] as? String).orEmpty()
      val seq = ((data["seq"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val botCount = ((data["botCount"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val botBackfillUsed = (data["botBackfillUsed"] as? Boolean) == true
      val rematchRoomCode = (data["rematchRoomCode"] as? String).orEmpty()
      val createdAtMs = (data["createdAtMs"] as? Number)?.toLong()
        ?: doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: 0L
      val updatedAtMs = (data["updatedAtMs"] as? Number)?.toLong()
        ?: doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)?.toDate()?.time
        ?: 0L
      val presenceByUid = (data["presenceByUid"] as? Map<*, *>).orEmpty()
        .mapNotNull { (k, v) ->
          val key = k as? String ?: return@mapNotNull null
          val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
          key to ts
        }.toMap()
      val graceDeadlineByUid = (data["graceDeadlineByUid"] as? Map<*, *>).orEmpty()
        .mapNotNull { (k, v) ->
          val key = k as? String ?: return@mapNotNull null
          val ts = (v as? Number)?.toLong() ?: return@mapNotNull null
          key to ts
        }.toMap()
      val disconnectedUids = (data["disconnectedUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val turnStartedAtMs = (data["turnStartedAtMs"] as? Number)?.toLong() ?: 0L
      val turnDeadlineMs = (data["turnDeadlineMs"] as? Number)?.toLong() ?: 0L
      val missedTurnsByUid = (data["missedTurnsByUid"] as? Map<*, *>).orEmpty()
        .mapNotNull { (k, v) ->
          val key = k as? String ?: return@mapNotNull null
          val strikes = (v as? Number)?.toInt() ?: return@mapNotNull null
          key to strikes.coerceAtLeast(0)
        }.toMap()
      val afkConvertedUids = (data["afkConvertedUids"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()

      return OnlineRoom(
        roomCode = roomCode,
        hostUid = hostUid,
        hostName = hostName,
        status = status,
        matchMode = matchMode,
        publicRoom = publicRoom,
        publicListing = publicListing,
        maxPlayers = maxPlayers,
        hostColor = hostColor,
        memberUids = memberUids,
        members = members,
        rules = rules,
        winnerUids = winnerUids,
        standingsUids = standingsUids,
        firstOpeningUid = firstOpeningUid,
        firstHomeUid = firstHomeUid,
        dayKey = dayKey,
        actionSummaryByUid = actionSummaryByUid,
        tournamentId = tournamentId,
        tournamentMatchId = tournamentMatchId,
        seq = seq,
        botCount = botCount,
        botBackfillUsed = botBackfillUsed,
        rematchRoomCode = rematchRoomCode,
        createdAtMs = createdAtMs,
        updatedAtMs = updatedAtMs,
        presenceByUid = presenceByUid,
        graceDeadlineByUid = graceDeadlineByUid,
        disconnectedUids = disconnectedUids,
        turnStartedAtMs = turnStartedAtMs,
        turnDeadlineMs = turnDeadlineMs,
        missedTurnsByUid = missedTurnsByUid,
        afkConvertedUids = afkConvertedUids,
      )
    }

    private fun decodeRulesStatic(raw: Map<*, *>?): LudoRules {
      val classic = LudoRules.classic()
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
        winCondition = (raw["winCondition"] as? String)
          ?.let { n -> enumValues<WinCondition>().firstOrNull { it.name == n } }
          ?: classic.winCondition,
        teamMode = (raw["teamMode"] as? Boolean) ?: classic.teamMode,
        turnTimerSeconds = ((raw["turnTimerSeconds"] as? Number)?.toInt() ?: classic.turnTimerSeconds).coerceAtLeast(0),
      )
    }

    private fun parseColorStatic(raw: String): PlayerColor {
      return enumValues<PlayerColor>().firstOrNull { it.name == raw } ?: PlayerColor.RED
    }
  }
}

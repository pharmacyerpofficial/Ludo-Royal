package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.game.PlayerColor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
enum class PresenceState(val wireValue: String, val label: String) {
  IN_MATCH("in_match", "In Match"),
  ONLINE("online", "Online"),
  OFFLINE("offline", "Offline");

  companion object {
    fun fromWire(raw: String?): PresenceState = when (raw?.trim()?.lowercase()) {
      "in_match" -> IN_MATCH
      "online" -> ONLINE
      else -> OFFLINE
    }
  }
}

@Keep
data class FriendRecord(
  val uid: String = "",
  val displayName: String = "Player",
  val avatarId: Int = 0,
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val sinceMs: Long = 0L,
  val presenceStatus: PresenceState = PresenceState.OFFLINE,
  val lastSeenAtMs: Long = 0L,
  val currentRoomCode: String = "",
  val clubId: String = "",
  val clubName: String = "",
)

@Keep
data class PlayerSearchResult(
  val uid: String = "",
  val shortCode: String = "",
  val displayName: String = "Player",
  val avatarId: Int = 0,
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val isFriend: Boolean = false,
  val isPending: Boolean = false,
)

@Keep
data class ClubSummary(
  val id: String = "",
  val name: String = "",
  val tag: String = "",
  val description: String = "",
  val badgeId: String = "badge_royal_crest",
  val leaderUid: String = "",
  val leaderName: String = "",
  val minTrophies: Int = 0,
  val isOpen: Boolean = true,
  val memberCount: Int = 0,
  val totalTrophies: Int = 0,
  val createdAtMs: Long = 0L,
)

@Keep
data class ClubMemberRecord(
  val uid: String = "",
  val displayName: String = "Player",
  val avatarId: Int = 0,
  val role: String = "MEMBER",
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val playerValue: Int = 0,
  val presenceStatus: PresenceState = PresenceState.OFFLINE,
  val lastSeenAtMs: Long = 0L,
)

@Keep
data class ClubMessageRecord(
  val id: String = "",
  val clubId: String = "",
  val senderUid: String = "",
  val senderName: String = "Member",
  val senderRole: String = "MEMBER",
  val avatarId: Int = 0,
  val text: String = "",
  val createdAtMs: Long = 0L,
)

@Keep
data class ClubFeedSnapshot(
  val myClub: ClubSummary? = null,
  val myClubMembers: List<ClubMemberRecord> = emptyList(),
  val myClubMessages: List<ClubMessageRecord> = emptyList(),
  val openClubs: List<ClubSummary> = emptyList(),
  val loadedAtMs: Long = 0L,
)

@Keep
data class FriendRequestRecord(
  val id: String = "",
  val fromUid: String = "",
  val toUid: String = "",
  val fromName: String = "Player",
  val fromAvatarId: Int = 0,
  val toName: String = "Player",
  val toAvatarId: Int = 0,
  val status: String = "pending",
  val createdAtMs: Long = 0L,
)

@Keep
data class RoomInviteRecord(
  val id: String = "",
  val roomCode: String = "",
  val fromUid: String = "",
  val fromName: String = "Friend",
  val toUid: String = "",
  val matchMode: String = "friends",
  val maxPlayers: Int = 4,
  val status: String = "pending",
  val createdAtMs: Long = 0L,
  val expiresAtMs: Long = 0L,
)

@Keep
data class QuickChatPreset(
  val id: String,
  val kind: String,
  val label: String,
  val emoji: String,
)

@Keep
data class RoomChatEvent(
  val id: String = "",
  val roomId: String = "",
  val senderUid: String = "",
  val senderName: String = "Player",
  val playerColor: PlayerColor = PlayerColor.RED,
  val presetId: String = "",
  val kind: String = "CHAT",
  val label: String = "",
  val emoji: String = "",
  val createdAtMs: Long = 0L,
)

object QuickChatCatalog {
  val PRESETS: List<QuickChatPreset> = listOf(
    QuickChatPreset("nice_roll", "CHAT", "Nice roll!", "\uD83C\uDFB2"),
    QuickChatPreset("oops", "CHAT", "Oops!", "\uD83D\uDE05"),
    QuickChatPreset("good_game", "CHAT", "Good game!", "\uD83E\uDD1D"),
    QuickChatPreset("hurry_up", "CHAT", "Your turn!", "\u23F3"),
    QuickChatPreset("lucky", "CHAT", "So lucky!", "\u2728"),
    QuickChatPreset("watch_out", "CHAT", "Watch out!", "\u26A1"),
    QuickChatPreset("emote_laugh", "EMOTE", "Haha!", "\uD83D\uDE02"),
    QuickChatPreset("emote_crown", "EMOTE", "Royal Flex", "\uD83D\uDC51"),
    QuickChatPreset("emote_fire", "EMOTE", "On Fire!", "\uD83D\uDD25"),
    QuickChatPreset("emote_clap", "EMOTE", "Well Played!", "\uD83D\uDC4F"),
  )
}

class SocialRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  fun observeFriends(uid: String): Flow<List<FriendRecord>> = flow {
    emitAll(
      db.collection("users").document(uid).collection("friends")
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull(::parseFriend)
            .sortedByDescending { it.trophies }
        }
        .catch { emit(emptyList()) },
    )
  }

  fun observeFriendRequests(uid: String): Flow<List<FriendRequestRecord>> = flow {
    emitAll(
      db.collection("friend_requests")
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull(::parseFriendRequest)
            .filter { it.status == "pending" }
            .sortedByDescending { it.createdAtMs }
        }
        .catch { emit(emptyList()) },
    )
  }

  fun observeIncomingRoomInvites(uid: String): Flow<List<RoomInviteRecord>> = flow {
    emitAll(
      db.collection("room_invites")
        .whereArrayContains("participantUids", uid)
        .snapshots()
        .map { snap ->
          val nowMs = System.currentTimeMillis()
          snap.documents.mapNotNull(::parseRoomInvite)
            .filter { it.toUid == uid && it.status == "pending" && (it.expiresAtMs == 0L || it.expiresAtMs > nowMs) }
            .sortedByDescending { it.createdAtMs }
        }
        .catch { emit(emptyList()) },
    )
  }

  fun observeRoomChatEvents(roomCode: String): Flow<List<RoomChatEvent>> = flow {
    val uid = auth.currentUser?.uid ?: return@flow
    emitAll(
      db.collection("online_rooms").document(roomCode).collection("chat_events")
        .whereArrayContains("memberUids", uid)
        .snapshots()
        .map { snap ->
          snap.documents.mapNotNull(::parseChatEvent)
            .sortedBy { it.createdAtMs }
            .takeLast(30)
        }
        .catch { emit(emptyList()) },
    )
  }

  suspend fun searchPlayers(
    query: String,
    excludeUid: String? = auth.currentUser?.uid,
    friendUids: Set<String> = emptySet(),
    pendingUids: Set<String> = emptySet(),
  ): Result<List<PlayerSearchResult>> {
    val cleanQuery = query.trim().removePrefix("#").lowercase()
    if (backendApi.isConfigured()) {
      return backendApi.searchPlayers(cleanQuery)
    }
    return runCatching {
      val snap = db.collection("leaderboard").get().await()
      snap.documents.mapNotNull { doc ->
        val targetUid = doc.id.trim()
        if (targetUid.isBlank() || targetUid == excludeUid) return@mapNotNull null
        val displayName = (doc.getString("displayName") ?: "Player").take(24)
        if (displayName.equals("Deleted Player", ignoreCase = true)) return@mapNotNull null
        val shortCode = formatFriendCode(targetUid)
        if (cleanQuery.isNotBlank()) {
          val matchesName = displayName.lowercase().contains(cleanQuery)
          val matchesId = targetUid.lowercase().startsWith(cleanQuery) || shortCode.lowercase().contains(cleanQuery)
          if (!matchesName && !matchesId) return@mapNotNull null
        }
        PlayerSearchResult(
          uid = targetUid,
          shortCode = shortCode,
          displayName = displayName,
          avatarId = (doc.getLong("avatarId")?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
          trophies = (doc.getLong("trophies")?.toInt() ?: 0).coerceAtLeast(0),
          leagueTitle = doc.getString("leagueTitle").orEmpty().ifBlank { "Bronze III" },
          isFriend = targetUid in friendUids,
          isPending = targetUid in pendingUids,
        )
      }.sortedWith(compareByDescending<PlayerSearchResult> { it.trophies }.thenBy { it.displayName })
        .take(15)
    }
  }

  suspend fun sendFriendRequest(targetUid: String): Result<Unit> =
    backendApi.sendFriendRequest(targetUid)

  suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> =
    backendApi.respondFriendRequest(requestId, accept)

  suspend fun removeFriend(friendUid: String): Result<Unit> =
    backendApi.removeFriend(friendUid)

  suspend fun sendRoomInvite(targetUid: String, roomCode: String): Result<Unit> =
    backendApi.sendRoomInvite(targetUid, roomCode)

  suspend fun respondRoomInvite(
    inviteId: String,
    accept: Boolean,
    playerName: String,
    avatarId: Int,
    tokenStyle: String,
  ): Result<String> = backendApi.respondRoomInvite(inviteId, accept, playerName, avatarId, tokenStyle)

  suspend fun sendQuickChat(roomCode: String, presetId: String): Result<Unit> =
    backendApi.sendQuickChat(roomCode, presetId)

  suspend fun updatePresence(status: PresenceState, currentRoomCode: String = ""): Result<Unit> =
    backendApi.updatePresence(status.wireValue, currentRoomCode)

  suspend fun fetchFriendsPresence(): Result<List<FriendRecord>> =
    backendApi.fetchFriendsPresence()

  suspend fun listClubs(query: String = ""): Result<ClubFeedSnapshot> =
    backendApi.listClubs(query)

  suspend fun createClub(
    name: String,
    tag: String,
    description: String,
    badgeId: String = "badge_royal_crest",
    minTrophies: Int = 0,
    isOpen: Boolean = true,
  ): Result<ClubSummary> = backendApi.createClub(name, tag, description, badgeId, minTrophies, isOpen)

  suspend fun joinClub(clubId: String): Result<ClubSummary> =
    backendApi.joinClub(clubId)

  suspend fun leaveClub(): Result<Unit> =
    backendApi.leaveClub()

  suspend fun sendClubMessage(clubId: String, text: String): Result<ClubMessageRecord> =
    backendApi.sendClubMessage(clubId, text)

  private fun parseFriend(doc: DocumentSnapshot): FriendRecord? {
    val d = doc.data ?: return null
    val uid = (d["uid"] as? String) ?: doc.id
    return FriendRecord(
      uid = uid,
      displayName = (d["displayName"] as? String) ?: "Player",
      avatarId = (d["avatarId"] as? Number)?.toInt() ?: 0,
      trophies = (d["trophies"] as? Number)?.toInt() ?: 0,
      leagueTitle = (d["leagueTitle"] as? String) ?: "Bronze III",
      sinceMs = (d["sinceMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parseFriendRequest(doc: DocumentSnapshot): FriendRequestRecord? {
    val d = doc.data ?: return null
    return FriendRequestRecord(
      id = (d["id"] as? String) ?: doc.id,
      fromUid = (d["fromUid"] as? String) ?: return null,
      toUid = (d["toUid"] as? String) ?: return null,
      fromName = (d["fromName"] as? String) ?: "Player",
      fromAvatarId = (d["fromAvatarId"] as? Number)?.toInt() ?: 0,
      toName = (d["toName"] as? String) ?: "Player",
      toAvatarId = (d["toAvatarId"] as? Number)?.toInt() ?: 0,
      status = (d["status"] as? String) ?: "pending",
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parseRoomInvite(doc: DocumentSnapshot): RoomInviteRecord? {
    val d = doc.data ?: return null
    return RoomInviteRecord(
      id = (d["id"] as? String) ?: doc.id,
      roomCode = (d["roomCode"] as? String) ?: return null,
      fromUid = (d["fromUid"] as? String) ?: return null,
      fromName = (d["fromName"] as? String) ?: "Friend",
      toUid = (d["toUid"] as? String) ?: return null,
      matchMode = (d["matchMode"] as? String) ?: "friends",
      maxPlayers = (d["maxPlayers"] as? Number)?.toInt() ?: 4,
      status = (d["status"] as? String) ?: "pending",
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
      expiresAtMs = (d["expiresAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parseChatEvent(doc: DocumentSnapshot): RoomChatEvent? {
    val d = doc.data ?: return null
    val colorName = (d["playerColor"] as? String) ?: "RED"
    val color = enumValues<PlayerColor>().firstOrNull { it.name == colorName } ?: PlayerColor.RED
    return RoomChatEvent(
      id = (d["id"] as? String) ?: doc.id,
      roomId = (d["roomId"] as? String).orEmpty(),
      senderUid = (d["senderUid"] as? String).orEmpty(),
      senderName = (d["senderName"] as? String) ?: "Player",
      playerColor = color,
      presetId = (d["presetId"] as? String).orEmpty(),
      kind = (d["kind"] as? String) ?: "CHAT",
      label = (d["label"] as? String).orEmpty(),
      emoji = (d["emoji"] as? String).orEmpty(),
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  companion object {
    fun formatFriendCode(uid: String): String = uid.trim().take(8).uppercase()
  }
}

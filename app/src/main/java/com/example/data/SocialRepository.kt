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

@Keep
data class FriendRecord(
  val uid: String = "",
  val displayName: String = "Player",
  val avatarId: Int = 0,
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val sinceMs: Long = 0L,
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
}

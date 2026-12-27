package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.game.PlayerColor
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import java.util.UUID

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

  suspend fun listClubs(query: String = ""): Result<ClubFeedSnapshot> {
    if (backendApi.isConfigured()) {
      return backendApi.listClubs(query)
    }
    return listClubsViaFirestore(query)
  }

  suspend fun createClub(
    name: String,
    tag: String,
    description: String,
    badgeId: String = "badge_royal_crest",
    minTrophies: Int = 0,
    isOpen: Boolean = true,
  ): Result<ClubSummary> {
    if (backendApi.isConfigured()) {
      return backendApi.createClub(name, tag, description, badgeId, minTrophies, isOpen)
    }
    return createClubViaFirestore(name, tag, description, badgeId, minTrophies, isOpen)
  }

  suspend fun joinClub(clubId: String): Result<ClubSummary> {
    if (backendApi.isConfigured()) {
      return backendApi.joinClub(clubId)
    }
    return joinClubViaFirestore(clubId)
  }

  suspend fun leaveClub(): Result<Unit> {
    if (backendApi.isConfigured()) {
      return backendApi.leaveClub()
    }
    return leaveClubViaFirestore()
  }

  suspend fun sendClubMessage(clubId: String, text: String): Result<ClubMessageRecord> {
    if (backendApi.isConfigured()) {
      return backendApi.sendClubMessage(clubId, text)
    }
    return sendClubMessageViaFirestore(clubId, text)
  }

  private suspend fun listClubsViaFirestore(query: String): Result<ClubFeedSnapshot> = runCatching {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to view clubs.")
    val nowMs = System.currentTimeMillis()
    val cleanQuery = query.trim().lowercase()
    val userSnap = db.collection("users").document(uid).get().await()
    val userClubId = userSnap.getString("clubId").orEmpty().trim()
    val clubsSnap = db.collection("clubs").get().await()
    val allClubs = clubsSnap.documents.mapNotNull(::parseClubSummaryDoc)
    val openClubs = allClubs
      .filter { club ->
        cleanQuery.isBlank() ||
          club.name.lowercase().contains(cleanQuery) ||
          club.tag.lowercase().contains(cleanQuery)
      }
      .sortedByDescending { it.totalTrophies }
      .take(30)

    // Prefer user's recorded clubId, or discover any club listing uid in memberUids.
    val myClub = allClubs.firstOrNull { it.id == userClubId }
      ?: clubsSnap.documents
        .firstOrNull { doc ->
          @Suppress("UNCHECKED_CAST")
          val members = (doc.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
          uid in members
        }
        ?.let(::parseClubSummaryDoc)

    val members = if (myClub != null) {
      val membersSnap = db.collection("clubs").document(myClub.id).collection("members").get().await()
      membersSnap.documents.mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        val memberUid = (d["uid"] as? String).orEmpty().ifBlank { doc.id }
        val mUserSnap = if (memberUid == uid) {
          runCatching { db.collection("users").document(memberUid).get().await() }.getOrNull()
        } else {
          null
        }
        val mLbSnap = runCatching { db.collection("leaderboard").document(memberUid).get().await() }.getOrNull()
        val onlineNow = mUserSnap?.getBoolean("onlineNow") == true
        val lastActiveMs = mUserSnap?.getTimestamp("lastActiveAt")?.toDate()?.time ?: 0L
        val presence = if (onlineNow && lastActiveMs > 0L && nowMs - lastActiveMs <= 120_000L) {
          PresenceState.ONLINE
        } else {
          PresenceState.OFFLINE
        }
        val role = if (myClub.leaderUid == memberUid) "LEADER" else ((d["role"] as? String) ?: "MEMBER")
        ClubMemberRecord(
          uid = memberUid,
          displayName = mUserSnap?.getString("displayName").orEmpty().ifBlank { (d["displayName"] as? String) ?: "Player" },
          avatarId = (mUserSnap?.getLong("avatarId")?.toInt() ?: (d["avatarId"] as? Number)?.toInt() ?: 0)
            .coerceIn(0, LudoStats.MAX_AVATAR_ID),
          role = role,
          trophies = (mLbSnap?.getLong("trophies")?.toInt() ?: (d["trophies"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
          leagueTitle = mLbSnap?.getString("leagueTitle").orEmpty().ifBlank { (d["leagueTitle"] as? String) ?: "Bronze III" },
          playerValue = 0,
          presenceStatus = presence,
          lastSeenAtMs = lastActiveMs,
        )
      }.sortedWith(compareBy<ClubMemberRecord> { if (it.role == "LEADER") 0 else 1 }.thenByDescending { it.trophies })
    } else {
      emptyList()
    }

    val messages = if (myClub != null) {
      val msgsSnap = runCatching {
        db.collection("clubs").document(myClub.id).collection("messages").get().await()
      }.getOrNull()
      msgsSnap?.documents.orEmpty()
        .mapNotNull(::parseClubMessageDoc)
        .sortedBy { it.createdAtMs }
        .takeLast(25)
    } else {
      emptyList()
    }

    ClubFeedSnapshot(
      myClub = myClub,
      myClubMembers = members,
      myClubMessages = messages,
      openClubs = openClubs,
      loadedAtMs = nowMs,
    )
  }

  private suspend fun createClubViaFirestore(
    name: String,
    tag: String,
    description: String,
    badgeId: String,
    minTrophies: Int,
    isOpen: Boolean,
  ): Result<ClubSummary> = runCatching {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to create a club.")
    val cleanName = name.trim().replace(Regex("\\s+"), " ").take(28)
    val cleanTag = tag.trim().uppercase().replace(Regex("[^A-Z0-9]"), "").take(5)
    val cleanDesc = description.trim().replace(Regex("\\s+"), " ").take(140)
    val cleanBadge = badgeId.trim().take(48).ifBlank { "badge_royal_crest" }
    val minTrophyReq = minTrophies.coerceIn(0, 50_000)
    if (cleanName.length < 3) throw IllegalArgumentException("Club name must be at least 3 characters.")
    if (cleanTag.length < 2) throw IllegalArgumentException("Club tag must be 2 to 5 letters or numbers.")

    val nowMs = System.currentTimeMillis()
    val clubId = "clb_${UUID.randomUUID().toString().replace("-", "").take(16)}"
    val clubRef = db.collection("clubs").document(clubId)
    val memberRef = clubRef.collection("members").document(uid)
    val userRef = db.collection("users").document(uid)
    val lbRef = db.collection("leaderboard").document(uid)

    db.runTransaction { tx ->
      val uSnap = tx.get(userRef)
      if (!uSnap.exists()) throw IllegalStateException("Player profile not ready yet. Please try again.")
      if (uSnap.getString("clubId").orEmpty().isNotBlank()) {
        throw IllegalStateException("Leave your current club before creating a new one.")
      }
      val lbSnap = tx.get(lbRef)
      val trophies = (lbSnap.getLong("trophies")?.toInt() ?: 0).coerceAtLeast(0)
      val leagueTitle = lbSnap.getString("leagueTitle").orEmpty().ifBlank { "Bronze III" }
      val displayName = uSnap.getString("displayName").orEmpty().ifBlank { "Player" }.take(24)
      val avatarId = (uSnap.getLong("avatarId")?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID)

      val clubData = hashMapOf<String, Any>(
        "id" to clubId,
        "name" to cleanName,
        "tag" to cleanTag,
        "description" to cleanDesc,
        "badgeId" to cleanBadge,
        "leaderUid" to uid,
        "leaderName" to displayName,
        "minTrophies" to minTrophyReq,
        "isOpen" to isOpen,
        "memberCount" to 1,
        "memberUids" to listOf(uid),
        "totalTrophies" to trophies,
        "createdAtMs" to nowMs,
        "updatedAtMs" to nowMs,
      )
      val memberData = hashMapOf<String, Any>(
        "uid" to uid,
        "displayName" to displayName,
        "avatarId" to avatarId,
        "role" to "LEADER",
        "trophies" to trophies,
        "leagueTitle" to leagueTitle,
        "joinedAtMs" to nowMs,
      )
      tx.set(clubRef, clubData)
      tx.set(memberRef, memberData)
      tx.update(
        userRef,
        mapOf(
          "clubId" to clubId,
          "clubName" to cleanName,
          "clubTag" to cleanTag,
          "clubRole" to "LEADER",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      ClubSummary(
        id = clubId,
        name = cleanName,
        tag = cleanTag,
        description = cleanDesc,
        badgeId = cleanBadge,
        leaderUid = uid,
        leaderName = displayName,
        minTrophies = minTrophyReq,
        isOpen = isOpen,
        memberCount = 1,
        totalTrophies = trophies,
        createdAtMs = nowMs,
      )
    }.await()
  }

  private suspend fun joinClubViaFirestore(clubId: String): Result<ClubSummary> = runCatching {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to join a club.")
    val cleanId = clubId.trim()
    if (cleanId.isBlank()) throw IllegalArgumentException("Club ID is required.")
    val nowMs = System.currentTimeMillis()
    val clubRef = db.collection("clubs").document(cleanId)
    val memberRef = clubRef.collection("members").document(uid)
    val userRef = db.collection("users").document(uid)
    val lbRef = db.collection("leaderboard").document(uid)

    db.runTransaction { tx ->
      val clubSnap = tx.get(clubRef)
      val uSnap = tx.get(userRef)
      val lbSnap = tx.get(lbRef)
      if (!clubSnap.exists()) throw IllegalStateException("Club not found.")
      if (!uSnap.exists()) throw IllegalStateException("Player profile not ready yet. Please try again.")

      val existingClubId = uSnap.getString("clubId").orEmpty()
      if (existingClubId.isNotBlank() && existingClubId != cleanId) {
        throw IllegalStateException("Leave your current club before joining another club.")
      }
      @Suppress("UNCHECKED_CAST")
      val curMembers = (clubSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.distinct() ?: emptyList()
      if (uid in curMembers) throw IllegalStateException("You are already a member of this club.")
      if (clubSnap.getBoolean("isOpen") == false) throw IllegalStateException("This club is currently closed.")
      if (curMembers.size >= 30) throw IllegalStateException("This club is full (30/30 members).")

      val minReq = (clubSnap.getLong("minTrophies")?.toInt() ?: 0).coerceAtLeast(0)
      val trophies = (lbSnap.getLong("trophies")?.toInt() ?: 0).coerceAtLeast(0)
      if (trophies < minReq) {
        throw IllegalStateException("Requires at least $minReq trophies to join.")
      }
      val leagueTitle = lbSnap.getString("leagueTitle").orEmpty().ifBlank { "Bronze III" }
      val displayName = uSnap.getString("displayName").orEmpty().ifBlank { "Player" }.take(24)
      val avatarId = (uSnap.getLong("avatarId")?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val nextMembers = curMembers + uid
      val nextTotalTrophies = (clubSnap.getLong("totalTrophies")?.toInt() ?: 0).coerceAtLeast(0) + trophies
      val clubName = clubSnap.getString("name").orEmpty()
      val clubTag = clubSnap.getString("tag").orEmpty()

      tx.set(
        memberRef,
        hashMapOf<String, Any>(
          "uid" to uid,
          "displayName" to displayName,
          "avatarId" to avatarId,
          "role" to "MEMBER",
          "trophies" to trophies,
          "leagueTitle" to leagueTitle,
          "joinedAtMs" to nowMs,
        ),
      )
      tx.update(
        clubRef,
        mapOf(
          "memberUids" to nextMembers,
          "memberCount" to nextMembers.size,
          "totalTrophies" to nextTotalTrophies,
          "updatedAtMs" to nowMs,
        ),
      )
      tx.update(
        userRef,
        mapOf(
          "clubId" to cleanId,
          "clubName" to clubName,
          "clubTag" to clubTag,
          "clubRole" to "MEMBER",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )

      (parseClubSummaryDoc(clubSnap) ?: ClubSummary(id = cleanId, name = clubName, tag = clubTag)).copy(
        memberCount = nextMembers.size,
        totalTrophies = nextTotalTrophies,
      )
    }.await()
  }

  private suspend fun leaveClubViaFirestore(): Result<Unit> = runCatching {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google first.")
    val userRef = db.collection("users").document(uid)
    val userSnap = userRef.get().await()
    val clubId = userSnap.getString("clubId").orEmpty().trim()
    if (clubId.isBlank()) throw IllegalStateException("You are not currently in a club.")

    val nowMs = System.currentTimeMillis()
    val clubRef = db.collection("clubs").document(clubId)
    val membersSnap = clubRef.collection("members").get().await()
    val leavingMemberTrophies = membersSnap.documents.firstOrNull { it.id == uid }?.getLong("trophies")?.toInt() ?: 0
    val remainingDocs = membersSnap.documents
      .filter { it.id != uid }
      .sortedByDescending { it.getLong("trophies")?.toInt() ?: 0 }

    db.runTransaction { tx ->
      val clubSnap = tx.get(clubRef)
      tx.update(
        userRef,
        mapOf(
          "clubId" to "",
          "clubName" to "",
          "clubTag" to "",
          "clubRole" to "",
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      )
      if (!clubSnap.exists()) return@runTransaction

      @Suppress("UNCHECKED_CAST")
      val curMembers = (clubSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String }?.distinct() ?: emptyList()
      val nextMembers = curMembers.filter { it != uid }
      tx.delete(clubRef.collection("members").document(uid))

      if (nextMembers.isEmpty()) {
        tx.delete(clubRef)
        return@runTransaction
      }

      val curLeaderUid = clubSnap.getString("leaderUid").orEmpty()
      val nextTotalTrophies = ((clubSnap.getLong("totalTrophies")?.toInt() ?: 0) - leavingMemberTrophies).coerceAtLeast(0)
      if (curLeaderUid == uid) {
        val successorDoc = remainingDocs.firstOrNull { it.id in nextMembers }
        val nextLeaderUid = successorDoc?.id ?: nextMembers.first()
        val nextLeaderName = successorDoc?.getString("displayName").orEmpty().ifBlank { "Leader" }.take(24)
        if (successorDoc != null) {
          tx.update(clubRef.collection("members").document(nextLeaderUid), mapOf("role" to "LEADER"))
        }
        tx.update(
          clubRef,
          mapOf(
            "memberUids" to nextMembers,
            "memberCount" to nextMembers.size,
            "leaderUid" to nextLeaderUid,
            "leaderName" to nextLeaderName,
            "totalTrophies" to nextTotalTrophies,
            "updatedAtMs" to nowMs,
          ),
        )
      } else {
        tx.update(
          clubRef,
          mapOf(
            "memberUids" to nextMembers,
            "memberCount" to nextMembers.size,
            "totalTrophies" to nextTotalTrophies,
            "updatedAtMs" to nowMs,
          ),
        )
      }
    }.await()
  }

  private suspend fun sendClubMessageViaFirestore(clubId: String, text: String): Result<ClubMessageRecord> = runCatching {
    val uid = auth.currentUser?.uid ?: throw IllegalStateException("Sign in with Google to send messages.")
    val cleanId = clubId.trim()
    val cleanText = text.trim().replace(Regex("\\s+"), " ").take(160)
    if (cleanId.isBlank()) throw IllegalArgumentException("Club ID is required.")
    if (cleanText.isBlank()) throw IllegalArgumentException("Message cannot be empty.")

    val nowMs = System.currentTimeMillis()
    val msgId = "cmsg_${nowMs}_${UUID.randomUUID().toString().replace("-", "").take(6)}"
    val clubRef = db.collection("clubs").document(cleanId)
    val userRef = db.collection("users").document(uid)
    val msgRef = clubRef.collection("messages").document(msgId)

    db.runTransaction { tx ->
      val clubSnap = tx.get(clubRef)
      val uSnap = tx.get(userRef)
      if (!clubSnap.exists()) throw IllegalStateException("Club not found.")
      @Suppress("UNCHECKED_CAST")
      val members = (clubSnap.get("memberUids") as? List<*>)?.mapNotNull { it as? String } ?: emptyList()
      if (uid !in members) throw IllegalStateException("Only club members can post in club chat.")

      val senderName = uSnap.getString("displayName").orEmpty().ifBlank { "Member" }.take(24)
      val senderRole = if (clubSnap.getString("leaderUid") == uid) "LEADER" else "MEMBER"
      val avatarId = (uSnap.getLong("avatarId")?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID)
      tx.set(
        msgRef,
        hashMapOf<String, Any>(
          "id" to msgId,
          "clubId" to cleanId,
          "senderUid" to uid,
          "senderName" to senderName,
          "senderRole" to senderRole,
          "avatarId" to avatarId,
          "text" to cleanText,
          "createdAtMs" to nowMs,
        ),
      )
      ClubMessageRecord(
        id = msgId,
        clubId = cleanId,
        senderUid = uid,
        senderName = senderName,
        senderRole = senderRole,
        avatarId = avatarId,
        text = cleanText,
        createdAtMs = nowMs,
      )
    }.await()
  }

  private fun parseClubSummaryDoc(doc: DocumentSnapshot): ClubSummary? {
    val d = doc.data ?: return null
    val id = (d["id"] as? String).orEmpty().ifBlank { doc.id }
    val name = (d["name"] as? String).orEmpty()
    if (name.isBlank()) return null
    return ClubSummary(
      id = id,
      name = name,
      tag = (d["tag"] as? String).orEmpty(),
      description = (d["description"] as? String).orEmpty(),
      badgeId = (d["badgeId"] as? String).orEmpty().ifBlank { "badge_royal_crest" },
      leaderUid = (d["leaderUid"] as? String).orEmpty(),
      leaderName = (d["leaderName"] as? String).orEmpty(),
      minTrophies = (d["minTrophies"] as? Number)?.toInt() ?: 0,
      isOpen = (d["isOpen"] as? Boolean) ?: true,
      memberCount = (d["memberCount"] as? Number)?.toInt() ?: 0,
      totalTrophies = (d["totalTrophies"] as? Number)?.toInt() ?: 0,
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parseClubMessageDoc(doc: DocumentSnapshot): ClubMessageRecord? {
    val d = doc.data ?: return null
    val text = (d["text"] as? String).orEmpty()
    if (text.isBlank()) return null
    return ClubMessageRecord(
      id = (d["id"] as? String).orEmpty().ifBlank { doc.id },
      clubId = (d["clubId"] as? String).orEmpty(),
      senderUid = (d["senderUid"] as? String).orEmpty(),
      senderName = (d["senderName"] as? String).orEmpty().ifBlank { "Member" },
      senderRole = (d["senderRole"] as? String).orEmpty().ifBlank { "MEMBER" },
      avatarId = (d["avatarId"] as? Number)?.toInt() ?: 0,
      text = text,
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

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

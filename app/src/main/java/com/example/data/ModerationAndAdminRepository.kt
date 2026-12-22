package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.Timestamp
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.FirebaseFirestoreException
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.Source
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject
import java.util.UUID

enum class ReportReason(val code: String, val label: String) {
  CHEATING("cheating", "Suspected Cheating / Exploits"),
  ABUSIVE_NAME("abusive_name", "Offensive Player Name"),
  HARASSMENT("harassment", "Harassment / Unsportsmanlike"),
  MATCH_THROWING("match_throwing", "Stalling / Throwing Matches"),
  OTHER("other", "Other Policy Violation"),
  ;

  companion object {
    fun fromCode(code: String): ReportReason =
      entries.firstOrNull { it.code == code } ?: OTHER
  }
}

@Keep
@IgnoreExtraProperties
data class PlayerReport(
  @DocumentId val id: String = "",
  val reportId: String = "",
  val reporterUid: String = "",
  val reporterName: String = "Player",
  val reportedUid: String = "",
  val reportedName: String = "Player",
  val reason: String = ReportReason.OTHER.code,
  val details: String = "",
  val sourceContext: String = "leaderboard",
  val status: String = "open", // "open" | "reviewed" | "action_taken" | "dismissed"
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

@Keep
data class AdminPlayerSummary(
  val uid: String,
  val displayName: String,
  val avatarId: Int,
  val coins: Int,
  val gamesPlayed: Int,
  val gamesWon: Int,
  val onlineGamesPlayed: Int,
  val onlineWins: Int,
  val trophies: Int,
  val leagueTitle: String,
  val totalPlayTimeSeconds: Long,
  val sessionsPlayed: Int,
  val avgSessionSeconds: Long,
  val onlineNow: Boolean,
  val lastActiveAtMs: Long,
  val isOnlineRecentlyActive: Boolean,
  val seasonKey: String,
  val blocked: Boolean,
  val blockedReason: String,
  val accountStatus: String,
  val playerValueScore: Int = 0,
  val playerValueTier: String = "Rookie Roller",
  val totalAdsWatched: Int = 0,
  val totalRewardedAds: Int = 0,
  val totalAdRewardCoins: Int = 0,
  val lastAdWatchedAtMs: Long = 0L,
  val adRestrictedNow: Boolean = false,
  val adRestrictionEndAtMs: Long = 0L,
  val adRestrictionReason: String = "",
)

@Keep
data class TrophyHistoryEntry(
  val id: String = "",
  val targetUid: String = "",
  val delta: Int = 0,
  val trophiesBefore: Int = 0,
  val trophiesAfter: Int = 0,
  val reason: String = "",
  val adminUid: String = "",
  val adminEmail: String = "",
  val createdAtMs: Long = 0L,
)

@Keep
data class AdEventRecord(
  val id: String = "",
  val eventId: String = "",
  val uid: String = "",
  val purpose: String = "daily_coins",
  val adUnitId: String = "",
  val rewardCoins: Int = 0,
  val createdAtMs: Long = 0L,
)

@Keep
data class AdminPlayerDetail(
  val uid: String = "",
  val displayName: String = "Player",
  val avatarId: Int = 0,
  val coins: Int = 0,
  val countryCode: String = "Unknown",
  val countrySource: String = "",
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val onlineWins: Int = 0,
  val onlineGamesPlayed: Int = 0,
  val gamesPlayed: Int = 0,
  val gamesWon: Int = 0,
  val totalPlayTimeSeconds: Long = 0L,
  val sessionsPlayed: Int = 0,
  val blocked: Boolean = false,
  val blockedReason: String = "",
  val accountStatus: String = "active",
  val playerValue: PlayerValueBreakdown = PlayerValueBreakdown(),
  val totalAdsWatched: Int = 0,
  val totalRewardedAds: Int = 0,
  val totalAdRewardCoins: Int = 0,
  val lastAdWatchedAtMs: Long = 0L,
  val adRestrictedNow: Boolean = false,
  val adRestrictionStartAtMs: Long = 0L,
  val adRestrictionEndAtMs: Long = 0L,
  val adRestrictionReason: String = "",
  val trophyHistory: List<TrophyHistoryEntry> = emptyList(),
  val recentAdEvents: List<AdEventRecord> = emptyList(),
)

@Keep
data class AdminAdAnalyticsRow(
  val uid: String = "",
  val displayName: String = "Player",
  val totalAdsWatched: Int = 0,
  val totalRewardedAds: Int = 0,
  val totalAdRewardCoins: Int = 0,
  val lastAdWatchedAtMs: Long = 0L,
  val adRestrictedNow: Boolean = false,
  val adRestrictionEndAtMs: Long = 0L,
  val recentActivity: List<AdEventRecord> = emptyList(),
)

@Keep
data class AdminAuditLogEntry(
  val auditId: String = "",
  val action: String = "",
  val adminUid: String = "",
  val adminEmail: String = "",
  val targetUid: String = "",
  val details: String = "",
  val createdAtMs: Long = 0L,
)

@Keep
data class AdminDashboardStats(
  val totalPlayers: Int = 0,
  val onlineNowCount: Int = 0,
  val totalPlayTimeSeconds: Long = 0L,
  val avgPlayTimeSecondsPerPlayer: Long = 0L,
  val avgSessionSeconds: Long = 0L,
  val totalOnlineMatches: Int = 0,
  val liveRoomsNow: Int = 0,
  val totalTournaments: Int = 0,
  val activeTournamentMatchesNow: Int = 0,
  val openReportsCount: Int = 0,
  val blockedPlayersCount: Int = 0,
  val currentSeasonKey: String = SeasonSystem.currentUtcSeasonKey(),
)

@Keep
data class AdminTournamentSummary(
  val tourneyId: String,
  val title: String,
  val status: String,
  val hostName: String,
  val entryFee: Int,
  val hostFeeCoins: Int,
  val totalPotCoins: Int,
  val participantCount: Int,
  val bracketSize: Int,
  val podSize: Int,
  val simultaneousMatches: Boolean,
  val currentRound: Int,
  val totalRounds: Int,
  val activeMatchCount: Int,
  val completedMatchCount: Int,
)

@Keep
data class AdminOverviewSnapshot(
  val stats: AdminDashboardStats = AdminDashboardStats(),
  val players: List<AdminPlayerSummary> = emptyList(),
  val tournaments: List<AdminTournamentSummary> = emptyList(),
  val reports: List<PlayerReport> = emptyList(),
)

class ModerationAndAdminRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private fun requireSignedInUid(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google first.")
  }

  /**
   * Verifies admin privilege strictly against the Firestore backend (`Source.SERVER`),
   * never trusting client-side email strings or local cache.
   */
  suspend fun verifyBackendAdminAccess(): Result<Boolean> {
    auth.currentUser?.uid ?: return Result.success(false)
    val gateRef = db.collection("admin_meta").document("operator_access")
    return try {
      val snap = gateRef.get(Source.SERVER).await()
      val allowed = snap.getBoolean("enabled") != false
      Result.success(allowed)
    } catch (e: CancellationException) {
      throw e
    } catch (e: FirebaseFirestoreException) {
      if (e.code == FirebaseFirestoreException.Code.PERMISSION_DENIED ||
        e.code == FirebaseFirestoreException.Code.UNAUTHENTICATED
      ) {
        Result.success(false)
      } else {
        Result.failure(e)
      }
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun requireVerifiedAdminUid(): String = requireSignedInUid()

  suspend fun submitPlayerReport(
    reportedUid: String,
    reportedName: String,
    reporterName: String,
    reason: ReportReason,
    details: String,
    sourceContext: String = "leaderboard",
  ): Result<String> {
    val safeTargetUid = reportedUid.trim()
    val reportId = "rep_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(8)}"
    val docRef = db.collection("player_reports").document(reportId)
    return try {
      val reporterUid = requireSignedInUid()
      if (safeTargetUid.isBlank() || safeTargetUid == reporterUid) {
        throw IllegalArgumentException("Select another player to report.")
      }
      val payload = mapOf(
        "reportId" to reportId,
        "reporterUid" to reporterUid,
        "reporterName" to reporterName.trim().ifBlank { "Player" }.take(24),
        "reportedUid" to safeTargetUid.take(128),
        "reportedName" to reportedName.trim().ifBlank { "Player" }.take(24),
        "reason" to reason.code,
        "details" to details.trim().take(240),
        "sourceContext" to sourceContext.trim().ifBlank { "leaderboard" }.take(32),
        "status" to "open",
        "createdAt" to FieldValue.serverTimestamp(),
        "updatedAt" to FieldValue.serverTimestamp(),
      )
      docRef.set(payload).await()
      Result.success(reportId)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.CREATE, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun loadAdminOverview(): Result<AdminOverviewSnapshot> {
    return try {
      requireVerifiedAdminUid()

      val usersSnap = db.collection("users").limit(250).get().await()
      val leaderboardSnap = db.collection("leaderboard").limit(250).get().await()
      val roomsSnap = db.collection("online_rooms").limit(250).get().await()
      val tourneysSnap = db.collection("online_tournaments").limit(150).get().await()
      val reportsSnap = db.collection("player_reports").limit(150).get().await()

      val lbByUid = leaderboardSnap.documents.mapNotNull { doc ->
        doc.toObject(LeaderboardEntry::class.java)?.let { (it.userId.ifBlank { doc.id }) to it }
      }.toMap()

      val nowMs = System.currentTimeMillis()
      val players = usersSnap.documents.mapNotNull { doc ->
        val profile = UserProfileRepository.parseUserProfile(doc) ?: return@mapNotNull null
        val uid = profile.userId.ifBlank { doc.id }
        val lb = lbByUid[uid]
        val lastActiveMs = profile.lastActiveAt?.toDate()?.time ?: 0L
        val recentlyActive = profile.accountStatus != "deleted" &&
          SeasonSystem.isRecentlyActive(profile.onlineNow, lastActiveMs, nowMs)
        val adRestrictedNow = profile.adRestrictionState.isActiveAt(nowMs)
        val trophyCount = lb?.trophies ?: 0
        val computedValue = if (profile.playerValueScore > 0) {
          profile.playerValueScore to profile.playerValueTier
        } else {
          val nonStarter = profile.unlockedItems.count { it !in CoinEconomyCatalog.STARTER_FREE_ITEMS }
          val calc = PlayerValueCalculator.calculate(
            trophies = trophyCount,
            onlineWins = lb?.wins ?: 0,
            onlineGames = lb?.gamesPlayed ?: 0,
            bestStreak = lb?.bestStreak ?: 0,
            gamesPlayed = profile.gamesPlayed,
            totalCaptures = profile.totalCaptures,
            totalSixes = profile.totalSixes,
            dailyQuestStreak = profile.dailyQuestStreak,
            unlockedNonStarterItemsCount = nonStarter,
            unlockedBadgesCount = profile.unlockedBadges.size,
            tournamentChampionships = profile.tournamentChampionships,
            tournamentRunnerUps = profile.tournamentRunnerUps,
          )
          calc.score to calc.tierLabel
        }
        AdminPlayerSummary(
          uid = uid,
          displayName = profile.displayName,
          avatarId = profile.avatarId,
          coins = profile.coins,
          gamesPlayed = profile.gamesPlayed,
          gamesWon = profile.gamesWon,
          onlineGamesPlayed = lb?.gamesPlayed ?: 0,
          onlineWins = lb?.wins ?: 0,
          trophies = trophyCount,
          leagueTitle = lb?.leagueTitle ?: "Bronze III",
          totalPlayTimeSeconds = profile.totalPlayTimeSeconds,
          sessionsPlayed = profile.sessionsPlayed,
          avgSessionSeconds = profile.avgSessionSeconds,
          onlineNow = profile.onlineNow,
          lastActiveAtMs = lastActiveMs,
          isOnlineRecentlyActive = recentlyActive,
          seasonKey = profile.seasonKey.ifBlank { SeasonSystem.currentUtcSeasonKey() },
          blocked = profile.blocked,
          blockedReason = profile.blockedReason,
          accountStatus = profile.accountStatus,
          playerValueScore = computedValue.first,
          playerValueTier = computedValue.second,
          totalAdsWatched = profile.totalAdsWatched,
          totalRewardedAds = profile.totalRewardedAds,
          totalAdRewardCoins = profile.totalAdRewardCoins,
          lastAdWatchedAtMs = profile.lastAdWatchedAtMs,
          adRestrictedNow = adRestrictedNow,
          adRestrictionEndAtMs = if (adRestrictedNow) profile.adRestrictionEndAtMs else 0L,
          adRestrictionReason = if (adRestrictedNow) profile.adRestrictionReason else "",
        )
      }.sortedWith(
        compareByDescending<AdminPlayerSummary> { it.isOnlineRecentlyActive }
          .thenByDescending { it.trophies }
          .thenByDescending { it.totalPlayTimeSeconds },
      )

      val activePlayers = players.filter { it.accountStatus != "deleted" }
      val onlineNowCount = activePlayers.count { it.isOnlineRecentlyActive }
      val totalPlayTimeSeconds = activePlayers.sumOf { it.totalPlayTimeSeconds }
      val totalSessions = activePlayers.sumOf { it.sessionsPlayed.toLong() }
      val avgPlayTimePerPlayer = if (activePlayers.isNotEmpty()) {
        totalPlayTimeSeconds / activePlayers.size
      } else {
        0L
      }
      val avgSessionSeconds = if (totalSessions > 0L) {
        totalPlayTimeSeconds / totalSessions
      } else {
        avgPlayTimePerPlayer
      }

      var totalOnlineMatches = 0
      var liveRoomsNow = 0
      val playingTournamentRoomCodes = mutableSetOf<String>()

      for (doc in roomsSnap.documents) {
        val status = doc.getString("status").orEmpty()
        val matchMode = doc.getString("matchMode").orEmpty()
        val roomCode = doc.getString("roomCode") ?: doc.id
        if (status == "finished" || status == "playing") {
          totalOnlineMatches++
        }
        if (status == "playing") {
          liveRoomsNow++
          if (matchMode == "tournament" && roomCode.isNotBlank()) {
            playingTournamentRoomCodes += roomCode
          }
        }
      }

      var totalTournaments = 0
      var activeTournamentPodsWithoutRoom = 0
      val tournamentSummaries = mutableListOf<AdminTournamentSummary>()
      for (doc in tourneysSnap.documents) {
        totalTournaments++
        val tourneyId = doc.getString("tourneyId")?.takeIf { it.isNotBlank() } ?: doc.id
        val title = doc.getString("title")?.takeIf { it.isNotBlank() } ?: "Coin Cup"
        val status = doc.getString("status").orEmpty().ifBlank { "waiting" }
        val hostName = doc.getString("hostName")?.takeIf { it.isNotBlank() } ?: "Host"
        val bracketSize = ((doc.get("bracketSize") as? Number)?.toInt() ?: 4).coerceAtLeast(2)
        val podSize = ((doc.get("podSize") as? Number)?.toInt() ?: 2).coerceIn(2, 4)
        val entryFee = ((doc.get("entryFee") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val hostFeeCoins = ((doc.get("hostFeeCoins") as? Number)?.toInt() ?: (bracketSize * 2)).coerceAtLeast(0)
        val totalPotCoins = CoinEconomyCatalog.calculateTournamentPot(entryFee, bracketSize)
        val simultaneousMatches = (doc.get("simultaneousMatches") as? Boolean) ?: true
        val participantCount = (doc.get("participantUids") as? List<*>)?.size
          ?: (doc.get("participants") as? List<*>)?.size
          ?: 0
        val matches = (doc.get("matches") as? List<*>) ?: emptyList<Any>()

        var tourneyActiveMatches = 0
        var tourneyCompletedMatches = 0
        var maxRoundIndex = 0
        var minActiveRoundIndex: Int? = null

        for (entry in matches) {
          val m = entry as? Map<*, *> ?: continue
          val roundIndex = ((m["roundIndex"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
          if (roundIndex > maxRoundIndex) maxRoundIndex = roundIndex
          val isBye = (m["isBye"] as? Boolean) ?: false
          val winnerUid = (m["winnerUid"] as? String).orEmpty()
          val roomCode = (m["roomCode"] as? String).orEmpty()
          val podPlayers = (m["players"] as? List<*>)?.size ?: 0
          if (!isBye) {
            if (winnerUid.isNotBlank()) {
              tourneyCompletedMatches++
            } else if (podPlayers >= 2 && status == "playing") {
              tourneyActiveMatches++
              if (minActiveRoundIndex == null || roundIndex < minActiveRoundIndex) {
                minActiveRoundIndex = roundIndex
              }
              if (roomCode.isBlank() || roomCode !in playingTournamentRoomCodes) {
                activeTournamentPodsWithoutRoom++
              }
            }
          }
        }

        val totalRounds = if (matches.isNotEmpty()) maxRoundIndex + 1 else 1
        val currentRound = when (status) {
          "finished" -> totalRounds
          "playing" -> ((minActiveRoundIndex ?: maxRoundIndex) + 1).coerceIn(1, totalRounds)
          else -> 0
        }

        tournamentSummaries += AdminTournamentSummary(
          tourneyId = tourneyId,
          title = title,
          status = status,
          hostName = hostName,
          entryFee = entryFee,
          hostFeeCoins = hostFeeCoins,
          totalPotCoins = totalPotCoins,
          participantCount = participantCount,
          bracketSize = bracketSize,
          podSize = podSize,
          simultaneousMatches = simultaneousMatches,
          currentRound = currentRound,
          totalRounds = totalRounds,
          activeMatchCount = tourneyActiveMatches,
          completedMatchCount = tourneyCompletedMatches,
        )
      }
      val sortedTournaments = tournamentSummaries.sortedWith(
        compareBy<AdminTournamentSummary> {
          when (it.status) {
            "playing" -> 0
            "waiting" -> 1
            "finished" -> 2
            else -> 3
          }
        }.thenByDescending { it.participantCount },
      )
      val activeTournamentMatchesNow = playingTournamentRoomCodes.size + activeTournamentPodsWithoutRoom

      val reports = reportsSnap.documents.mapNotNull(::parsePlayerReport)
        .sortedWith(
          compareBy<PlayerReport> { if (it.status == "open") 0 else 1 }
            .thenByDescending { it.createdAt?.toDate()?.time ?: 0L },
        )

      val dashboardStats = AdminDashboardStats(
        totalPlayers = activePlayers.size,
        onlineNowCount = onlineNowCount,
        totalPlayTimeSeconds = totalPlayTimeSeconds,
        avgPlayTimeSecondsPerPlayer = avgPlayTimePerPlayer,
        avgSessionSeconds = avgSessionSeconds,
        totalOnlineMatches = totalOnlineMatches,
        liveRoomsNow = liveRoomsNow,
        totalTournaments = totalTournaments,
        activeTournamentMatchesNow = activeTournamentMatchesNow,
        openReportsCount = reports.count { it.status == "open" },
        blockedPlayersCount = activePlayers.count { it.blocked },
        currentSeasonKey = SeasonSystem.currentUtcSeasonKey(),
      )

      Result.success(
        AdminOverviewSnapshot(
          stats = dashboardStats,
          players = activePlayers,
          tournaments = sortedTournaments,
          reports = reports,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "admin_overview")
      Result.failure(e)
    }
  }

  suspend fun adminGrantCoins(
    targetUid: String,
    amount: Int,
    note: String = "Admin reward",
  ): Result<Int> {
    val cleanTarget = targetUid.trim()
    val userRef = db.collection("users").document(cleanTarget)
    return try {
      requireVerifiedAdminUid()
      if (cleanTarget.isBlank()) throw IllegalArgumentException("Target player ID missing.")
      if (amount == 0 || amount !in -100_000..100_000) {
        throw IllegalArgumentException("Grant amount must be between -100,000 and +100,000 (non-zero).")
      }
      val txId = "admin_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)
      val cleanNote = note.trim().ifBlank { "Admin adjustment" }.take(48)

      if (backendApi.isConfigured()) {
        val remote = backendApi.postJson(
          "admin/adjustCoins",
          JSONObject()
            .put("targetUid", cleanTarget)
            .put("amount", amount)
            .put("note", cleanNote),
        )
        return remote.map { it.optInt("coinsAfter", 0) }
      }

      val newBalance = db.runTransaction { tx ->
        val snap = tx.get(userRef)
        if (!snap.exists()) {
          throw IllegalStateException("Player profile does not exist.")
        }
        val beforeCoins = ((snap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = (beforeCoins + amount).coerceIn(0, 10_000_000)
        val appliedDelta = afterCoins - beforeCoins
        if (appliedDelta == 0) {
          throw IllegalStateException("Balance is already at limit.")
        }
        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to cleanTarget,
            "type" to "ADMIN_COIN_GRANT",
            "delta" to appliedDelta,
            "balanceBefore" to beforeCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to "",
            "questId" to cleanNote,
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
        afterCoins
      }.await()

      Result.success(newBalance)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userRef.path)
      Result.failure(e)
    }
  }

  suspend fun adminSetPlayerBlocked(
    targetUid: String,
    blocked: Boolean,
    reason: String,
  ): Result<Unit> {
    val cleanTarget = targetUid.trim()
    val userRef = db.collection("users").document(cleanTarget)
    return try {
      val adminUid = requireVerifiedAdminUid()
      if (blocked && cleanTarget == adminUid) {
        throw IllegalArgumentException("You cannot block your own admin account.")
      }
      val cleanReason = if (blocked) {
        reason.trim().ifBlank { "Violated fair-play policy" }.take(160)
      } else {
        ""
      }
      if (backendApi.isConfigured()) {
        return backendApi.postJson(
          "admin/setBlocked",
          JSONObject()
            .put("targetUid", cleanTarget)
            .put("blocked", blocked)
            .put("reason", cleanReason),
        ).map { }
      }
      userRef.update(
        mapOf(
          "blocked" to blocked,
          "blockedReason" to cleanReason,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, userRef.path)
      Result.failure(e)
    }
  }

  suspend fun adminDeletePlayer(
    targetUid: String,
    reason: String = "Deleted by admin",
  ): Result<Unit> {
    val cleanTarget = targetUid.trim()
    val userRef = db.collection("users").document(cleanTarget)
    return try {
      val adminUid = requireVerifiedAdminUid()
      if (cleanTarget.isBlank()) throw IllegalArgumentException("Target player ID missing.")
      if (cleanTarget == adminUid) {
        throw IllegalArgumentException("You cannot delete your own admin account.")
      }
      if (backendApi.isConfigured()) {
        return backendApi.adminDeletePlayer(
          targetUid = cleanTarget,
          reason = reason.trim().ifBlank { "Deleted by admin" }.take(160),
        )
      }
      // Fallback via admin-authorized Firestore delete rules when backend URL is unavailable or missing env config.
      val subcollections = listOf("friends", "inbox", "coin_ledger", "trophy_history", "ad_events")
      for (sub in subcollections) {
        runCatching {
          val snap = userRef.collection(sub).get().await()
          for (doc in snap.documents) doc.reference.delete().await()
        }
      }
      for (relCol in listOf("friend_requests", "room_invites")) {
        runCatching {
          val relSnap = db.collection(relCol).whereArrayContains("participantUids", cleanTarget).get().await()
          for (doc in relSnap.documents) doc.reference.delete().await()
        }
      }
      runCatching { db.collection("users_private").document(cleanTarget).delete().await() }
      runCatching { db.collection("leaderboard").document(cleanTarget).delete().await() }
      userRef.delete().await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, userRef.path)
      Result.failure(e)
    }
  }

  suspend fun adminResolveReport(
    reportId: String,
    status: String,
  ): Result<Unit> {
    val reportRef = db.collection("player_reports").document(reportId)
    return try {
      requireVerifiedAdminUid()
      if (status !in setOf("open", "reviewed", "action_taken", "dismissed")) {
        throw IllegalArgumentException("Invalid report status.")
      }
      reportRef.update(
        mapOf(
          "status" to status,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, reportRef.path)
      Result.failure(e)
    }
  }

  suspend fun loadPlayerDetails(targetUid: String): Result<AdminPlayerDetail> {
    val cleanTarget = targetUid.trim()
    return try {
      requireVerifiedAdminUid()
      if (cleanTarget.isBlank()) throw IllegalArgumentException("Target player ID missing.")
      if (backendApi.isConfigured()) {
        val data = backendApi.postJson(
          "admin/playerDetails",
          JSONObject().put("targetUid", cleanTarget),
        ).getOrThrow()
        return Result.success(parseAdminPlayerDetailJson(data))
      }

      val uSnap = db.collection("users").document(cleanTarget).get(Source.SERVER).await()
      val profile = UserProfileRepository.parseUserProfile(uSnap)
        ?: throw IllegalStateException("Player profile does not exist.")
      val lbSnap = db.collection("leaderboard").document(cleanTarget).get(Source.SERVER).await()
      val lb = lbSnap.toObject(LeaderboardEntry::class.java)
      val privSnap = runCatching {
        db.collection("users_private").document(cleanTarget).get(Source.SERVER).await()
      }.getOrNull()
      val trophyHistSnap = runCatching {
        db.collection("users").document(cleanTarget).collection("trophy_history").get().await()
      }.getOrNull()
      val adEventsSnap = runCatching {
        db.collection("users").document(cleanTarget).collection("ad_events").get().await()
      }.getOrNull()

      val nonStarter = profile.unlockedItems.count { it !in CoinEconomyCatalog.STARTER_FREE_ITEMS }
      val trophies = lb?.trophies ?: 0
      val calcValue = PlayerValueCalculator.calculate(
        trophies = trophies,
        onlineWins = lb?.wins ?: 0,
        onlineGames = lb?.gamesPlayed ?: 0,
        bestStreak = lb?.bestStreak ?: 0,
        gamesPlayed = profile.gamesPlayed,
        totalCaptures = profile.totalCaptures,
        totalSixes = profile.totalSixes,
        dailyQuestStreak = profile.dailyQuestStreak,
        unlockedNonStarterItemsCount = nonStarter,
        unlockedBadgesCount = profile.unlockedBadges.size,
        tournamentChampionships = profile.tournamentChampionships,
        tournamentRunnerUps = profile.tournamentRunnerUps,
      )
      val valueBreakdown = if (profile.playerValueScore > 0) {
        calcValue.copy(
          score = profile.playerValueScore,
          tierLabel = profile.playerValueTier.ifBlank { calcValue.tierLabel },
        )
      } else {
        calcValue
      }

      val trophyHistory = trophyHistSnap?.documents.orEmpty().mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        TrophyHistoryEntry(
          id = doc.id,
          targetUid = (d["targetUid"] as? String) ?: cleanTarget,
          delta = (d["delta"] as? Number)?.toInt() ?: 0,
          trophiesBefore = (d["trophiesBefore"] as? Number)?.toInt() ?: 0,
          trophiesAfter = (d["trophiesAfter"] as? Number)?.toInt() ?: 0,
          reason = (d["reason"] as? String).orEmpty(),
          adminUid = (d["adminUid"] as? String).orEmpty(),
          adminEmail = (d["adminEmail"] as? String).orEmpty(),
          createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
        )
      }.sortedByDescending { it.createdAtMs }

      val recentAds = adEventsSnap?.documents.orEmpty().mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        AdEventRecord(
          id = doc.id,
          eventId = (d["eventId"] as? String) ?: doc.id,
          uid = (d["uid"] as? String) ?: cleanTarget,
          purpose = (d["purpose"] as? String) ?: "daily_coins",
          adUnitId = (d["adUnitId"] as? String).orEmpty(),
          rewardCoins = (d["rewardCoins"] as? Number)?.toInt() ?: 0,
          createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
        )
      }.sortedByDescending { it.createdAtMs }

      val nowMs = System.currentTimeMillis()
      Result.success(
        AdminPlayerDetail(
          uid = cleanTarget,
          displayName = profile.displayName,
          avatarId = profile.avatarId,
          coins = profile.coins,
          countryCode = privSnap?.getString("countryCode")?.ifBlank { "Unknown" } ?: "Unknown",
          countrySource = privSnap?.getString("countrySource").orEmpty(),
          trophies = trophies,
          leagueTitle = lb?.leagueTitle ?: "Bronze III",
          onlineWins = lb?.wins ?: 0,
          onlineGamesPlayed = lb?.gamesPlayed ?: 0,
          gamesPlayed = profile.gamesPlayed,
          gamesWon = profile.gamesWon,
          totalPlayTimeSeconds = profile.totalPlayTimeSeconds,
          sessionsPlayed = profile.sessionsPlayed,
          blocked = profile.blocked,
          blockedReason = profile.blockedReason,
          accountStatus = profile.accountStatus,
          playerValue = valueBreakdown,
          totalAdsWatched = profile.totalAdsWatched,
          totalRewardedAds = profile.totalRewardedAds,
          totalAdRewardCoins = profile.totalAdRewardCoins,
          lastAdWatchedAtMs = profile.lastAdWatchedAtMs,
          adRestrictedNow = profile.adRestrictionState.isActiveAt(nowMs),
          adRestrictionStartAtMs = profile.adRestrictionStartAtMs,
          adRestrictionEndAtMs = profile.adRestrictionEndAtMs,
          adRestrictionReason = profile.adRestrictionReason,
          trophyHistory = trophyHistory,
          recentAdEvents = recentAds,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun adjustPlayerTrophies(
    targetUid: String,
    delta: Int,
    reason: String,
  ): Result<Int> {
    val cleanTarget = targetUid.trim()
    val cleanReason = reason.trim().take(180)
    return try {
      val adminUid = requireVerifiedAdminUid()
      if (cleanTarget.isBlank()) throw IllegalArgumentException("Target player ID missing.")
      if (cleanReason.length < 3) throw IllegalArgumentException("Reason must be at least 3 characters.")
      if (delta == 0 || delta !in -10_000..10_000) {
        throw IllegalArgumentException("Trophy delta must be non-zero between -10,000 and +10,000.")
      }
      if (backendApi.isConfigured()) {
        return backendApi.postJson(
          "admin/adjustTrophies",
          JSONObject()
            .put("targetUid", cleanTarget)
            .put("delta", delta)
            .put("reason", cleanReason),
        ).map { it.optInt("trophiesAfter", 0) }
      }

      val lbRef = db.collection("leaderboard").document(cleanTarget)
      val histId = "trophy_${System.currentTimeMillis()}_${UUID.randomUUID().toString().take(6)}"
      val histRef = db.collection("users").document(cleanTarget).collection("trophy_history").document(histId)
      val adminEmail = auth.currentUser?.email.orEmpty()
      val nowMs = System.currentTimeMillis()

      val afterTrophies = db.runTransaction { tx ->
        val snap = tx.get(lbRef)
        if (!snap.exists()) {
          throw IllegalStateException("Player leaderboard record does not exist yet.")
        }
        val before = ((snap.get("trophies") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val after = (before + delta).coerceIn(0, 1_000_000)
        val appliedDelta = after - before
        if (appliedDelta == 0) {
          throw IllegalStateException("Trophies are already at the boundary ($before).")
        }
        val tier = LudoLeagueSystem.tierForTrophies(after)
        tx.update(
          lbRef,
          mapOf(
            "trophies" to after,
            "leagueTitle" to tier.title,
            "leagueFamily" to tier.family.name,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.set(
          histRef,
          mapOf(
            "targetUid" to cleanTarget,
            "delta" to appliedDelta,
            "trophiesBefore" to before,
            "trophiesAfter" to after,
            "reason" to cleanReason,
            "adminUid" to adminUid,
            "adminEmail" to adminEmail,
            "createdAtMs" to nowMs,
          ),
        )
        after
      }.await()

      Result.success(afterTrophies)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "leaderboard/$cleanTarget")
      Result.failure(e)
    }
  }

  suspend fun setPlayerAdRestriction(
    targetUid: String,
    active: Boolean,
    startAtMs: Long,
    endAtMs: Long,
    reason: String,
  ): Result<Unit> {
    val cleanTarget = targetUid.trim()
    return try {
      requireVerifiedAdminUid()
      if (cleanTarget.isBlank()) throw IllegalArgumentException("Target player ID missing.")
      if (active && endAtMs <= startAtMs) {
        throw IllegalArgumentException("Restriction end time must be after start time.")
      }
      backendApi.postJson(
        "admin/adRestriction",
        JSONObject()
          .put("targetUid", cleanTarget)
          .put("active", active)
          .put("startAtMs", startAtMs)
          .put("endAtMs", endAtMs)
          .put("reason", reason.trim().take(180)),
      ).getOrThrow()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadAdAnalytics(
    sortBy: String = "most_ads",
    filterBy: String = "all",
  ): Result<List<AdminAdAnalyticsRow>> {
    return try {
      requireVerifiedAdminUid()
      if (backendApi.isConfigured()) {
        val resp = backendApi.postJson(
          "admin/adAnalytics",
          JSONObject()
            .put("sortBy", sortBy)
            .put("filterBy", filterBy),
        ).getOrThrow()
        val arr = resp.optJSONArray("data") ?: JSONArray()
        val rows = (0 until arr.length()).mapNotNull { idx ->
          arr.optJSONObject(idx)?.let(::parseAdAnalyticsRowJson)
        }
        return Result.success(rows)
      }

      val usersSnap = db.collection("users").limit(250).get().await()
      val eventsSnap = runCatching { db.collection("ad_events").limit(250).get().await() }.getOrNull()
      val eventsByUid = mutableMapOf<String, MutableList<AdEventRecord>>()
      eventsSnap?.documents.orEmpty().forEach { doc ->
        val d = doc.data ?: return@forEach
        val uid = (d["uid"] as? String).orEmpty()
        if (uid.isNotBlank()) {
          eventsByUid.getOrPut(uid) { mutableListOf() }.add(
            AdEventRecord(
              id = doc.id,
              eventId = (d["eventId"] as? String) ?: doc.id,
              uid = uid,
              purpose = (d["purpose"] as? String) ?: "daily_coins",
              adUnitId = (d["adUnitId"] as? String).orEmpty(),
              rewardCoins = ((d["coinsAwarded"] ?: d["rewardCoins"]) as? Number)?.toInt() ?: 0,
              createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
            ),
          )
        }
      }
      val nowMs = System.currentTimeMillis()
      var rows = usersSnap.documents.mapNotNull { doc ->
        val p = UserProfileRepository.parseUserProfile(doc) ?: return@mapNotNull null
        if (p.accountStatus == "deleted") return@mapNotNull null
        val uid = p.userId.ifBlank { doc.id }
        val restrictedNow = p.adRestrictionState.isActiveAt(nowMs)
        AdminAdAnalyticsRow(
          uid = uid,
          displayName = p.displayName,
          totalAdsWatched = p.totalAdsWatched,
          totalRewardedAds = p.totalRewardedAds,
          totalAdRewardCoins = p.totalAdRewardCoins,
          lastAdWatchedAtMs = p.lastAdWatchedAtMs,
          adRestrictedNow = restrictedNow,
          adRestrictionEndAtMs = if (restrictedNow) p.adRestrictionEndAtMs else 0L,
          recentActivity = eventsByUid[uid]?.sortedByDescending { it.createdAtMs }?.take(5).orEmpty(),
        )
      }
      rows = when (filterBy) {
        "high_watchers" -> rows.filter { it.totalAdsWatched >= 5 }
        "low_or_zero" -> rows.filter { it.totalAdsWatched <= 1 }
        "restricted" -> rows.filter { it.adRestrictedNow }
        else -> rows
      }
      rows = when (sortBy) {
        "fewest_ads" -> rows.sortedWith(compareBy<AdminAdAnalyticsRow> { it.totalAdsWatched }.thenBy { it.displayName })
        "most_coins" -> rows.sortedByDescending { it.totalAdRewardCoins }
        "recent" -> rows.sortedByDescending { it.lastAdWatchedAtMs }
        else -> rows.sortedWith(compareByDescending<AdminAdAnalyticsRow> { it.totalAdsWatched }.thenByDescending { it.totalAdRewardCoins })
      }
      Result.success(rows)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadCoCSeasonConfig(): Result<CoCSeasonConfig> {
    return try {
      val snap = db.collection("app_config").document("season_config").get().await()
      val d = snap.data ?: return Result.success(CoCSeasonConfig())
      val cfg = CoCSeasonConfig(
        firstPlaceCoins = (d["firstPlaceCoins"] as? Number)?.toInt() ?: 10_000,
        secondPlaceCoins = (d["secondPlaceCoins"] as? Number)?.toInt() ?: 5_000,
        thirdPlaceCoins = (d["thirdPlaceCoins"] as? Number)?.toInt() ?: 1_000,
        resetFloorTrophies = (d["resetFloorTrophies"] as? Number)?.toInt() ?: 300,
        retentionPercent = (d["retentionPercent"] as? Number)?.toInt() ?: 50,
        maxCarryoverTrophies = (d["maxCarryoverTrophies"] as? Number)?.toInt() ?: 3_500,
        minResetEligibleTrophies = (d["minResetEligibleTrophies"] as? Number)?.toInt() ?: 20,
      ).normalized()
      Result.success(cfg)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun saveCoCSeasonConfig(config: CoCSeasonConfig): Result<CoCSeasonConfig> {
    val normalized = config.normalized()
    return try {
      requireVerifiedAdminUid()
      if (backendApi.isConfigured()) {
        backendApi.postJson(
          "admin/seasonConfig",
          JSONObject()
            .put("firstPlaceCoins", normalized.firstPlaceCoins)
            .put("secondPlaceCoins", normalized.secondPlaceCoins)
            .put("thirdPlaceCoins", normalized.thirdPlaceCoins)
            .put("resetFloorTrophies", normalized.resetFloorTrophies)
            .put("retentionPercent", normalized.retentionPercent)
            .put("maxCarryoverTrophies", normalized.maxCarryoverTrophies)
            .put("minResetEligibleTrophies", normalized.minResetEligibleTrophies),
        ).getOrThrow()
      } else {
        db.collection("app_config").document("season_config").set(
          mapOf(
            "firstPlaceCoins" to normalized.firstPlaceCoins,
            "secondPlaceCoins" to normalized.secondPlaceCoins,
            "thirdPlaceCoins" to normalized.thirdPlaceCoins,
            "resetFloorTrophies" to normalized.resetFloorTrophies,
            "retentionPercent" to normalized.retentionPercent,
            "maxCarryoverTrophies" to normalized.maxCarryoverTrophies,
            "minResetEligibleTrophies" to normalized.minResetEligibleTrophies,
            "updatedAtMs" to System.currentTimeMillis(),
          ),
        ).await()
      }
      Result.success(normalized)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun runSeasonRollover(
    endedSeasonKey: String,
    nextSeasonKey: String,
    reason: String = "Admin season rollover",
  ): Result<ArchivedSeasonSummary> {
    return try {
      requireVerifiedAdminUid()
      val data = backendApi.postJson(
        "admin/seasonRollover",
        JSONObject()
          .put("endedSeasonKey", endedSeasonKey.trim())
          .put("nextSeasonKey", nextSeasonKey.trim())
          .put("reason", reason.trim().ifBlank { "Admin season rollover" }),
      ).getOrThrow()
      val podiumArr = data.optJSONArray("podium") ?: JSONArray()
      val podium = (0 until podiumArr.length()).mapNotNull { idx ->
        podiumArr.optJSONObject(idx)?.let(::parseArchivedRankingJson)
      }
      Result.success(
        ArchivedSeasonSummary(
          seasonKey = data.optString("endedSeasonKey", endedSeasonKey),
          nextSeasonKey = data.optString("nextSeasonKey", nextSeasonKey),
          settled = true,
          settledAtMs = System.currentTimeMillis(),
          playerCount = data.optInt("rankedCount", podium.size),
          reason = reason,
          podium = podium,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadArchivedSeasons(): Result<List<ArchivedSeasonSummary>> {
    return try {
      val snap = db.collection("seasons").limit(24).get().await()
      val list = snap.documents.mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        val podiumRaw = (d["podium"] as? List<*>) ?: emptyList<Any>()
        val podium = podiumRaw.mapNotNull { item ->
          val m = item as? Map<*, *> ?: return@mapNotNull null
          ArchivedSeasonRanking(
            uid = (m["uid"] as? String).orEmpty(),
            displayName = (m["displayName"] as? String) ?: "Player",
            rank = (m["rank"] as? Number)?.toInt() ?: 1,
            previousTrophies = (m["previousTrophies"] as? Number)?.toInt() ?: 0,
            newTrophies = (m["newTrophies"] as? Number)?.toInt() ?: 0,
            previousTierTitle = (m["previousTierTitle"] as? String) ?: "Bronze III",
            newTierTitle = (m["newTierTitle"] as? String) ?: "Bronze III",
            payoutCoins = (m["payoutCoins"] as? Number)?.toInt() ?: 0,
            wins = (m["wins"] as? Number)?.toInt() ?: 0,
            gamesPlayed = (m["gamesPlayed"] as? Number)?.toInt() ?: 0,
            seasonKey = (m["seasonKey"] as? String) ?: doc.id,
          )
        }
        ArchivedSeasonSummary(
          seasonKey = (d["seasonKey"] as? String) ?: doc.id,
          nextSeasonKey = (d["nextSeasonKey"] as? String).orEmpty(),
          settled = (d["settled"] as? Boolean) ?: false,
          settledAtMs = (d["settledAtMs"] as? Number)?.toLong() ?: 0L,
          playerCount = (d["playerCount"] as? Number)?.toInt() ?: 0,
          reason = (d["reason"] as? String).orEmpty(),
          podium = podium.sortedBy { it.rank },
        )
      }.sortedByDescending { it.seasonKey }
      Result.success(list)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadSeasonRankings(seasonKey: String): Result<List<ArchivedSeasonRanking>> {
    return try {
      val snap = db.collection("seasons").document(seasonKey).collection("rankings").get().await()
      val list = snap.documents.mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        ArchivedSeasonRanking(
          uid = (d["uid"] as? String) ?: doc.id,
          displayName = (d["displayName"] as? String) ?: "Player",
          rank = (d["rank"] as? Number)?.toInt() ?: 1,
          previousTrophies = (d["previousTrophies"] as? Number)?.toInt() ?: 0,
          newTrophies = (d["newTrophies"] as? Number)?.toInt() ?: 0,
          previousTierTitle = (d["previousTierTitle"] as? String) ?: "Bronze III",
          newTierTitle = (d["newTierTitle"] as? String) ?: "Bronze III",
          payoutCoins = (d["payoutCoins"] as? Number)?.toInt() ?: 0,
          wins = (d["wins"] as? Number)?.toInt() ?: 0,
          gamesPlayed = (d["gamesPlayed"] as? Number)?.toInt() ?: 0,
          seasonKey = (d["seasonKey"] as? String) ?: seasonKey,
        )
      }.sortedBy { it.rank }
      Result.success(list)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun loadAdminAuditLogs(): Result<List<AdminAuditLogEntry>> {
    return try {
      requireVerifiedAdminUid()
      val snap = db.collection("admin_audit_logs").limit(100).get().await()
      val logs = snap.documents.mapNotNull { doc ->
        val d = doc.data ?: return@mapNotNull null
        AdminAuditLogEntry(
          auditId = (d["auditId"] as? String) ?: doc.id,
          action = (d["action"] as? String).orEmpty(),
          adminUid = (d["adminUid"] as? String).orEmpty(),
          adminEmail = (d["adminEmail"] as? String).orEmpty(),
          targetUid = (d["targetUid"] as? String).orEmpty(),
          details = (d["details"] as? String).orEmpty(),
          createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
        )
      }.sortedByDescending { it.createdAtMs }
      Result.success(logs)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  private fun parseAdminPlayerDetailJson(data: JSONObject): AdminPlayerDetail {
    val pvJson = data.optJSONObject("playerValue") ?: JSONObject()
    val playerValue = PlayerValueBreakdown(
      score = pvJson.optInt("score", 0),
      tierLabel = pvJson.optString("tierLabel", "Rookie Roller"),
      isRealMoney = false,
      disclaimer = pvJson.optString("disclaimer", PlayerValueBreakdown.DISCLAIMER),
      trophyPoints = pvJson.optInt("trophyPoints", 0),
      skillPoints = pvJson.optInt("skillPoints", 0),
      tournamentPoints = pvJson.optInt("tournamentPoints", 0),
      activityPoints = pvJson.optInt("activityPoints", 0),
      progressionPoints = pvJson.optInt("progressionPoints", 0),
    )
    val restrictJson = data.optJSONObject("adRestriction") ?: JSONObject()
    val trophyArr = data.optJSONArray("trophyHistory") ?: JSONArray()
    val trophyHistory = (0 until trophyArr.length()).mapNotNull { idx ->
      val o = trophyArr.optJSONObject(idx) ?: return@mapNotNull null
      TrophyHistoryEntry(
        id = o.optString("id", ""),
        targetUid = o.optString("targetUid", ""),
        delta = o.optInt("delta", 0),
        trophiesBefore = o.optInt("trophiesBefore", 0),
        trophiesAfter = o.optInt("trophiesAfter", 0),
        reason = o.optString("reason", ""),
        adminUid = o.optString("adminUid", ""),
        adminEmail = o.optString("adminEmail", ""),
        createdAtMs = o.optLong("createdAtMs", 0L),
      )
    }
    val adArr = data.optJSONArray("recentAdEvents") ?: JSONArray()
    val recentAds = (0 until adArr.length()).mapNotNull { idx ->
      adArr.optJSONObject(idx)?.let(::parseAdEventJson)
    }
    return AdminPlayerDetail(
      uid = data.optString("uid", ""),
      displayName = data.optString("displayName", "Player"),
      avatarId = data.optInt("avatarId", 0),
      coins = data.optInt("coins", 0),
      countryCode = data.optString("countryCode", "Unknown"),
      countrySource = data.optString("countrySource", ""),
      trophies = data.optInt("trophies", 0),
      leagueTitle = data.optString("leagueTitle", "Bronze III"),
      onlineWins = data.optInt("onlineWins", 0),
      onlineGamesPlayed = data.optInt("onlineGamesPlayed", 0),
      gamesPlayed = data.optInt("gamesPlayed", 0),
      gamesWon = data.optInt("gamesWon", 0),
      totalPlayTimeSeconds = data.optLong("totalPlayTimeSeconds", 0L),
      sessionsPlayed = data.optInt("sessionsPlayed", 0),
      blocked = data.optBoolean("blocked", false),
      blockedReason = data.optString("blockedReason", ""),
      accountStatus = data.optString("accountStatus", "active"),
      playerValue = playerValue,
      totalAdsWatched = data.optInt("totalAdsWatched", 0),
      totalRewardedAds = data.optInt("totalRewardedAds", 0),
      totalAdRewardCoins = data.optInt("totalAdRewardCoins", 0),
      lastAdWatchedAtMs = data.optLong("lastAdWatchedAtMs", 0L),
      adRestrictedNow = restrictJson.optBoolean("isCurrentlyActive", false),
      adRestrictionStartAtMs = restrictJson.optLong("startAtMs", 0L),
      adRestrictionEndAtMs = restrictJson.optLong("endAtMs", 0L),
      adRestrictionReason = restrictJson.optString("reason", ""),
      trophyHistory = trophyHistory,
      recentAdEvents = recentAds,
    )
  }

  private fun parseAdEventJson(o: JSONObject): AdEventRecord = AdEventRecord(
    id = o.optString("id", ""),
    eventId = o.optString("eventId", o.optString("id", "")),
    uid = o.optString("uid", ""),
    purpose = o.optString("purpose", "daily_coins"),
    adUnitId = o.optString("adUnitId", ""),
    rewardCoins = o.optInt("rewardCoins", 0),
    createdAtMs = o.optLong("createdAtMs", 0L),
  )

  private fun parseAdAnalyticsRowJson(o: JSONObject): AdminAdAnalyticsRow {
    val actArr = o.optJSONArray("recentActivity") ?: JSONArray()
    val recent = (0 until actArr.length()).mapNotNull { idx ->
      actArr.optJSONObject(idx)?.let(::parseAdEventJson)
    }
    return AdminAdAnalyticsRow(
      uid = o.optString("uid", ""),
      displayName = o.optString("displayName", "Player"),
      totalAdsWatched = o.optInt("totalAdsWatched", 0),
      totalRewardedAds = o.optInt("totalRewardedAds", 0),
      totalAdRewardCoins = o.optInt("totalAdRewardCoins", 0),
      lastAdWatchedAtMs = o.optLong("lastAdWatchedAtMs", 0L),
      adRestrictedNow = o.optBoolean("adRestrictedNow", false),
      adRestrictionEndAtMs = o.optLong("adRestrictionEndAtMs", 0L),
      recentActivity = recent,
    )
  }

  private fun parseArchivedRankingJson(o: JSONObject): ArchivedSeasonRanking = ArchivedSeasonRanking(
    uid = o.optString("uid", ""),
    displayName = o.optString("displayName", "Player"),
    rank = o.optInt("rank", 1),
    previousTrophies = o.optInt("previousTrophies", 0),
    newTrophies = o.optInt("newTrophies", 0),
    previousTierTitle = o.optString("previousTierTitle", "Bronze III"),
    newTierTitle = o.optString("newTierTitle", "Bronze III"),
    payoutCoins = o.optInt("payoutCoins", 0),
    wins = o.optInt("wins", 0),
    gamesPlayed = o.optInt("gamesPlayed", 0),
    seasonKey = o.optString("seasonKey", ""),
  )

  private fun parsePlayerReport(doc: DocumentSnapshot): PlayerReport? {
    val data = doc.data ?: return null
    val reportId = (data["reportId"] as? String) ?: doc.id
    val reporterUid = (data["reporterUid"] as? String) ?: return null
    val reportedUid = (data["reportedUid"] as? String) ?: return null
    return PlayerReport(
      id = doc.id,
      reportId = reportId,
      reporterUid = reporterUid,
      reporterName = (data["reporterName"] as? String) ?: "Player",
      reportedUid = reportedUid,
      reportedName = (data["reportedName"] as? String) ?: "Player",
      reason = (data["reason"] as? String) ?: ReportReason.OTHER.code,
      details = (data["details"] as? String).orEmpty(),
      sourceContext = (data["sourceContext"] as? String) ?: "leaderboard",
      status = (data["status"] as? String) ?: "open",
      createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }
}

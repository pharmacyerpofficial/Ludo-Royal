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
        AdminPlayerSummary(
          uid = uid,
          displayName = profile.displayName,
          avatarId = profile.avatarId,
          coins = profile.coins,
          gamesPlayed = profile.gamesPlayed,
          gamesWon = profile.gamesWon,
          onlineGamesPlayed = lb?.gamesPlayed ?: 0,
          onlineWins = lb?.wins ?: 0,
          trophies = lb?.trophies ?: 0,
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

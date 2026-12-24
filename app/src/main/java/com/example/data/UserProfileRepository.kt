package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.example.ads.AdRestrictionState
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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
data class PurchasedItemRecord(
  val itemId: String = "",
  val title: String = "",
  val category: String = "",
  val priceCoins: Int = 0,
  val txId: String = "",
  val purchasedAtMs: Long = 0L,
)

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player 1",
  val avatarId: Int = 0,
  val coins: Int = CoinEconomyCatalog.INITIAL_STARTER_COINS,
  val gamesPlayed: Int = 0,
  val gamesWon: Int = 0,
  val totalCaptures: Int = 0,
  val totalSixes: Int = 0,
  val equippedBoardTheme: String = "board_classic",
  val equippedDiceTheme: String = "dice_ivory",
  val equippedTokenStyle: String = "token_classic",
  val equippedBadgeId: String = "",
  val unlockedItems: List<String> = emptyList(),
  val purchasedItems: List<PurchasedItemRecord> = emptyList(),
  val unlockedBadges: List<String> = emptyList(),
  val dailyQuestStreak: Int = 0,
  val dailyLoginStreak: Int = 0,
  val lastLoginRewardDayKey: String = "",
  val lastLedgerTxId: String = "",
  val totalPlayTimeSeconds: Long = 0L,
  val sessionsPlayed: Int = 0,
  val onlineNow: Boolean = false,
  val lastActiveAt: Timestamp? = null,
  val seasonKey: String = "",
  val seasonCarryoverTrophies: Int = 0,
  val blocked: Boolean = false,
  val blockedReason: String = "",
  val accountStatus: String = "active",
  // Server-authoritative player value, tournament honors & ad telemetry/restrictions
  val playerValueScore: Int = 0,
  val playerValueTier: String = "Rookie Roller",
  val totalAdsWatched: Int = 0,
  val totalRewardedAds: Int = 0,
  val totalAdRewardCoins: Int = 0,
  val lastAdWatchedAtMs: Long = 0L,
  val adRestrictionActive: Boolean = false,
  val adRestrictionStartAtMs: Long = 0L,
  val adRestrictionEndAtMs: Long = 0L,
  val adRestrictionReason: String = "",
  val tournamentChampionships: Int = 0,
  val tournamentRunnerUps: Int = 0,
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val avgSessionSeconds: Long
    get() = if (sessionsPlayed > 0) totalPlayTimeSeconds / sessionsPlayed else totalPlayTimeSeconds

  val adRestrictionState: AdRestrictionState
    get() = AdRestrictionState(
      active = adRestrictionActive,
      startAtMs = adRestrictionStartAtMs,
      endAtMs = adRestrictionEndAtMs,
      reason = adRestrictionReason,
    )
}

class UserProfileRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("User must be signed in with Google before accessing profile data.")
  }

  fun observeOwnProfile(currentUserId: String): Flow<UserProfile?> = flow {
    val uid = requireUserId()
    check(uid == currentUserId) { "Signed-in user changed; refusing cross-user profile listen." }
    val docRef = db.collection("users").document(uid)
    emitAll(
      docRef.snapshots()
        .map { snap -> if (snap.exists()) parseUserProfile(snap) else null }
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

  suspend fun readOwnProfile(currentUserId: String): Result<UserProfile?> {
    var docPath = "users/$currentUserId"
    return try {
      val uid = requireUserId()
      check(uid == currentUserId) { "Signed-in user changed; refusing cross-user profile read." }
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      val snap = docRef.get().await()
      if (!snap.exists()) {
        Result.success(null)
      } else {
        Result.success(parseUserProfile(snap))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docPath)
      Result.failure(e)
    }
  }

  /**
   * Ensures a newly registered user creates their `/users/{uid}` document with server-validated
   * 250 starter Coins and updates permitted non-economy profile/stat fields without touching
   * server-protected coins, unlocks, ad restrictions, ad stats, or playerValue.
   */
  suspend fun ensureAndSyncProfile(
    currentUserId: String,
    stats: LudoStats,
    googleFallbackName: String? = null,
  ): Result<UserProfile?> {
    var docPath = "users/$currentUserId"
    return try {
      val uid = requireUserId()
      check(uid == currentUserId) { "Signed-in user changed; refusing cross-user profile write." }

      val docRef = db.collection("users").document(uid)
      docPath = docRef.path

      val rawName = stats.profileName.trim()
      val effectiveName = if (rawName == "Player 1" && !googleFallbackName.isNullOrBlank()) {
        googleFallbackName.trim()
      } else {
        rawName
      }.ifBlank { "Player 1" }.take(24)

      val clampedAvatar = stats.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val createAvatar = clampedAvatar.takeIf { it <= LudoStats.MAX_FREE_AVATAR_ID } ?: 0
      val safeGamesPlayed = stats.gamesPlayed.coerceIn(0, 1_000_000)
      val safeGamesWon = stats.gamesWon.coerceIn(0, 1_000_000)
      val safeCaptures = stats.totalCaptures.coerceIn(0, 1_000_000)
      val safeSixes = stats.totalSixes.coerceIn(0, 1_000_000)

      val starterBoard = stats.equippedBoardTheme
        .takeIf { it in CoinEconomyCatalog.STARTER_BOARD_IDS } ?: "board_classic"
      val starterDice = stats.equippedDiceTheme
        .takeIf { it in CoinEconomyCatalog.STARTER_DICE_IDS } ?: "dice_ivory"
      val starterToken = stats.equippedTokenStyle
        .takeIf { it in CoinEconomyCatalog.STARTER_TOKEN_IDS } ?: "token_classic"

      val safePlayTime = stats.totalPlayTimeSeconds.coerceIn(0L, 100_000_000L)
      val safeSessions = stats.sessionsPlayed.coerceIn(0, 1_000_000)
      val safeSeasonKey = stats.seasonKey.takeIf { SeasonSystem.isValidSeasonKey(it) }
        ?: SeasonSystem.currentUtcSeasonKey()

      val resultingProfile = db.runTransaction { tx ->
        val existing = tx.get(docRef)
        if (!existing.exists()) {
          val createPayload = mapOf(
            "userId" to uid,
            "displayName" to effectiveName,
            "avatarId" to createAvatar,
            "coins" to CoinEconomyCatalog.INITIAL_STARTER_COINS,
            "gamesPlayed" to safeGamesPlayed,
            "gamesWon" to safeGamesWon,
            "totalCaptures" to safeCaptures,
            "totalSixes" to safeSixes,
            "equippedBoardTheme" to starterBoard,
            "equippedDiceTheme" to starterDice,
            "equippedTokenStyle" to starterToken,
            "equippedBadgeId" to "",
            "unlockedItems" to emptyList<String>(),
            "unlockedBadges" to emptyList<String>(),
            "dailyQuestStreak" to 0,
            "dailyLoginStreak" to 0,
            "lastLoginRewardDayKey" to "",
            "lastLedgerTxId" to "",
            "totalPlayTimeSeconds" to safePlayTime,
            "sessionsPlayed" to safeSessions,
            "onlineNow" to true,
            "lastActiveAt" to FieldValue.serverTimestamp(),
            "seasonKey" to safeSeasonKey,
            "seasonCarryoverTrophies" to 0,
            "blocked" to false,
            "blockedReason" to "",
            "accountStatus" to "active",
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.set(docRef, createPayload)
          UserProfile(
            id = uid,
            userId = uid,
            displayName = effectiveName,
            avatarId = createAvatar,
            coins = CoinEconomyCatalog.INITIAL_STARTER_COINS,
            gamesPlayed = safeGamesPlayed,
            gamesWon = safeGamesWon,
            totalCaptures = safeCaptures,
            totalSixes = safeSixes,
            equippedBoardTheme = starterBoard,
            equippedDiceTheme = starterDice,
            equippedTokenStyle = starterToken,
            onlineNow = true,
            seasonKey = safeSeasonKey,
            totalPlayTimeSeconds = safePlayTime,
            sessionsPlayed = safeSessions,
          )
        } else {
          val cloud = parseUserProfile(existing) ?: return@runTransaction null
          val allowedItems = CoinEconomyCatalog.STARTER_FREE_ITEMS + cloud.unlockedItems
          val allowedBadges = cloud.unlockedBadges.toSet()

          val safeBoard = stats.equippedBoardTheme
            .takeIf { it in allowedItems } ?: cloud.equippedBoardTheme.takeIf { it in allowedItems } ?: "board_classic"
          val safeDice = stats.equippedDiceTheme
            .takeIf { it in allowedItems } ?: cloud.equippedDiceTheme.takeIf { it in allowedItems } ?: "dice_ivory"
          val safeToken = stats.equippedTokenStyle
            .takeIf { it in allowedItems } ?: cloud.equippedTokenStyle.takeIf { it in allowedItems } ?: "token_classic"
          val safeBadge = stats.equippedBadgeId
            .takeIf { it.isEmpty() || it in allowedBadges }
            ?: cloud.equippedBadgeId.takeIf { it in allowedBadges }
            ?: ""

          val useCloudMeta = stats.gamesPlayed == 0 && cloud.gamesPlayed > 0
          val targetName = if (useCloudMeta && cloud.displayName.isNotBlank()) cloud.displayName.take(24) else effectiveName
          val safeRequestedAvatar = clampedAvatar.takeIf { CoinEconomyCatalog.isAvatarOwned(it, allowedItems) }
          val safeCloudAvatar = cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
            .takeIf { CoinEconomyCatalog.isAvatarOwned(it, allowedItems) } ?: 0
          val targetAvatar = if (useCloudMeta) safeCloudAvatar else (safeRequestedAvatar ?: safeCloudAvatar)
          val targetPlayed = maxOf(safeGamesPlayed, cloud.gamesPlayed).coerceIn(0, 1_000_000)
          val targetWon = maxOf(safeGamesWon, cloud.gamesWon).coerceIn(0, 1_000_000)
          val targetCaptures = maxOf(safeCaptures, cloud.totalCaptures).coerceIn(0, 1_000_000)
          val targetSixes = maxOf(safeSixes, cloud.totalSixes).coerceIn(0, 1_000_000)
          val targetPlayTime = maxOf(safePlayTime, cloud.totalPlayTimeSeconds).coerceIn(0L, 100_000_000L)
          val targetSessions = maxOf(safeSessions, cloud.sessionsPlayed).coerceIn(0, 1_000_000)
          val targetSeason = if (SeasonSystem.shouldRollOverSeason(cloud.seasonKey, safeSeasonKey) || cloud.seasonKey.isBlank()) {
            safeSeasonKey
          } else {
            cloud.seasonKey
          }

          val alreadyInSync = targetName == cloud.displayName &&
            targetAvatar == cloud.avatarId &&
            targetPlayed == cloud.gamesPlayed &&
            targetWon == cloud.gamesWon &&
            targetCaptures == cloud.totalCaptures &&
            targetSixes == cloud.totalSixes &&
            targetPlayTime == cloud.totalPlayTimeSeconds &&
            targetSessions == cloud.sessionsPlayed &&
            targetSeason == cloud.seasonKey &&
            cloud.accountStatus == "active" &&
            safeBoard == cloud.equippedBoardTheme &&
            safeDice == cloud.equippedDiceTheme &&
            safeToken == cloud.equippedTokenStyle &&
            safeBadge == cloud.equippedBadgeId
          if (alreadyInSync) {
            return@runTransaction cloud
          }

          // Strictly match Owner Update 1 allowed keys in firestore.rules (no server-protected keys!).
          val updatePayload = mapOf(
            "displayName" to targetName,
            "avatarId" to targetAvatar,
            "gamesPlayed" to targetPlayed,
            "gamesWon" to targetWon,
            "totalCaptures" to targetCaptures,
            "totalSixes" to targetSixes,
            "totalPlayTimeSeconds" to targetPlayTime,
            "sessionsPlayed" to targetSessions,
            "seasonKey" to targetSeason,
            "accountStatus" to "active",
            "equippedBoardTheme" to safeBoard,
            "equippedDiceTheme" to safeDice,
            "equippedTokenStyle" to safeToken,
            "equippedBadgeId" to safeBadge,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.update(docRef, updatePayload)
          cloud.copy(
            displayName = targetName,
            avatarId = targetAvatar,
            gamesPlayed = targetPlayed,
            gamesWon = targetWon,
            totalCaptures = targetCaptures,
            totalSixes = targetSixes,
            totalPlayTimeSeconds = targetPlayTime,
            sessionsPlayed = targetSessions,
            seasonKey = targetSeason,
            accountStatus = "active",
            equippedBoardTheme = safeBoard,
            equippedDiceTheme = safeDice,
            equippedTokenStyle = safeToken,
            equippedBadgeId = safeBadge,
          )
        }
      }.await()

      Result.success(resultingProfile)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docPath)
      Result.failure(e)
    }
  }

  suspend fun updatePresenceAndPlaytime(
    currentUserId: String,
    onlineNow: Boolean,
    totalPlayTimeSeconds: Long,
    sessionsPlayed: Int,
  ): Result<Unit> {
    var docPath = "users/$currentUserId"
    return try {
      val uid = auth.currentUser?.uid ?: return Result.success(Unit)
      if (uid != currentUserId) return Result.success(Unit)
      val docRef = db.collection("users").document(uid)
      docPath = docRef.path
      db.runTransaction { tx ->
        val snap = tx.get(docRef)
        if (!snap.exists()) return@runTransaction
        val cloudPlay = ((snap.get("totalPlayTimeSeconds") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
        val cloudSessions = ((snap.get("sessionsPlayed") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        tx.update(
          docRef,
          mapOf(
            "onlineNow" to onlineNow,
            "lastActiveAt" to FieldValue.serverTimestamp(),
            "totalPlayTimeSeconds" to maxOf(cloudPlay, totalPlayTimeSeconds.coerceIn(0L, 100_000_000L)),
            "sessionsPlayed" to maxOf(cloudSessions, sessionsPlayed.coerceIn(0, 1_000_000)),
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.UPDATE, docPath)
      Result.failure(e)
    }
  }

  /**
   * Google Play compliant in-app account data erasure:
   * - Redacts PII and resets profile fields on /users/{uid}
   * - Deletes public /leaderboard/{uid} entry
   */
  suspend fun eraseCloudAccountData(currentUserId: String): Result<Unit> {
    var docPath = "users/$currentUserId"
    return try {
      val uid = requireUserId()
      check(uid == currentUserId) { "Signed-in user changed; refusing cross-user erasure." }
      val userRef = db.collection("users").document(uid)
      val lbRef = db.collection("leaderboard").document(uid)
      docPath = userRef.path

      // Prefer backend hard-deletion so subcollections, reciprocal friends, clubs,
      // /users_private, /leaderboard, /users, and Firebase Auth record are all purged.
      if (backendApi.isConfigured()) {
        val backendRes = backendApi.deleteOwnAccount()
        if (backendRes.isSuccess) {
          return Result.success(Unit)
        }
      }

      // Direct Firestore hard-delete fallback using owner-scoped security rules so accounts
      // are truly removed (never left behind as ghost records) even if Cloud Functions is offline.
      val subcollections = listOf("friends", "inbox", "coin_ledger", "trophy_history", "ad_events")
      for (sub in subcollections) {
        runCatching {
          val snap = if (sub == "coin_ledger") {
            userRef.collection(sub).whereEqualTo("userId", uid).get().await()
          } else {
            userRef.collection(sub).get().await()
          }
          for (doc in snap.documents) doc.reference.delete().await()
        }
      }
      for (relCol in listOf("friend_requests", "room_invites")) {
        runCatching {
          val relSnap = db.collection(relCol).whereArrayContains("participantUids", uid).get().await()
          for (doc in relSnap.documents) doc.reference.delete().await()
        }
      }
      runCatching { db.collection("users_private").document(uid).delete().await() }
      runCatching { lbRef.delete().await() }
      userRef.delete().await()

      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.DELETE, docPath)
      Result.failure(e)
    }
  }

  companion object {
    fun parseUserProfile(doc: DocumentSnapshot): UserProfile? {
      val data = doc.data ?: return null
      val userId = (data["userId"] as? String) ?: doc.id
      val displayName = (data["displayName"] as? String) ?: "Player 1"
      val avatarId = ((data["avatarId"] as? Number)?.toInt() ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val coins = ((data["coins"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val gamesPlayed = ((data["gamesPlayed"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val gamesWon = ((data["gamesWon"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val totalCaptures = ((data["totalCaptures"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val totalSixes = ((data["totalSixes"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val equippedBoardTheme = (data["equippedBoardTheme"] as? String).orEmpty().ifBlank { "board_classic" }
      val equippedDiceTheme = (data["equippedDiceTheme"] as? String).orEmpty().ifBlank { "dice_ivory" }
      val equippedTokenStyle = (data["equippedTokenStyle"] as? String).orEmpty().ifBlank { "token_classic" }
      val equippedBadgeId = (data["equippedBadgeId"] as? String).orEmpty()
      val unlockedItems = (data["unlockedItems"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val purchasedItems = (data["purchasedItems"] as? List<*>)?.mapNotNull { raw ->
        val m = raw as? Map<*, *> ?: return@mapNotNull null
        val itemId = (m["itemId"] as? String).orEmpty()
        if (itemId.isBlank()) return@mapNotNull null
        PurchasedItemRecord(
          itemId = itemId,
          title = (m["title"] as? String).orEmpty().ifBlank { itemId },
          category = (m["category"] as? String).orEmpty(),
          priceCoins = ((m["priceCoins"] as? Number)?.toInt() ?: 0).coerceAtLeast(0),
          txId = (m["txId"] as? String).orEmpty(),
          purchasedAtMs = ((m["purchasedAtMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L),
        )
      }.orEmpty()
      val unlockedBadges = (data["unlockedBadges"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
      val dailyQuestStreak = ((data["dailyQuestStreak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val dailyLoginStreak = ((data["dailyLoginStreak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val lastLoginRewardDayKey = (data["lastLoginRewardDayKey"] as? String).orEmpty()
      val lastLedgerTxId = (data["lastLedgerTxId"] as? String).orEmpty()
      val totalPlayTimeSeconds = ((data["totalPlayTimeSeconds"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
      val sessionsPlayed = ((data["sessionsPlayed"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val onlineNow = (data["onlineNow"] as? Boolean) ?: false
      val lastActiveAt = doc.getTimestamp("lastActiveAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE)
      val seasonKey = (data["seasonKey"] as? String).orEmpty()
      val seasonCarryoverTrophies = ((data["seasonCarryoverTrophies"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val blocked = (data["blocked"] as? Boolean) ?: false
      val blockedReason = (data["blockedReason"] as? String).orEmpty()
      val accountStatus = (data["accountStatus"] as? String).orEmpty().ifBlank { "active" }

      val pvMap = data["playerValue"] as? Map<*, *>
      val playerValueScore = ((pvMap?.get("score") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val playerValueTier = (pvMap?.get("tierLabel") as? String).orEmpty()
        .ifBlank { PlayerValueCalculator.tierForScore(playerValueScore) }

      val totalAdsWatched = ((data["totalAdsWatched"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val totalRewardedAds = ((data["totalRewardedAds"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val totalAdRewardCoins = ((data["totalAdRewardCoins"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val lastAdWatchedAtMs = ((data["lastAdWatchedAtMs"] as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)

      val adRestrictMap = data["adRestriction"] as? Map<*, *>
      val adRestrictionActive = (adRestrictMap?.get("active") as? Boolean) ?: false
      val adRestrictionStartAtMs = ((adRestrictMap?.get("startAtMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
      val adRestrictionEndAtMs = ((adRestrictMap?.get("endAtMs") as? Number)?.toLong() ?: 0L).coerceAtLeast(0L)
      val adRestrictionReason = (adRestrictMap?.get("reason") as? String).orEmpty()

      val tournamentChampionships = ((data["tournamentChampionships"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      val tournamentRunnerUps = ((data["tournamentRunnerUps"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)

      return UserProfile(
        id = doc.id,
        userId = userId,
        displayName = displayName,
        avatarId = avatarId,
        coins = coins,
        gamesPlayed = gamesPlayed,
        gamesWon = gamesWon,
        totalCaptures = totalCaptures,
        totalSixes = totalSixes,
        equippedBoardTheme = equippedBoardTheme,
        equippedDiceTheme = equippedDiceTheme,
        equippedTokenStyle = equippedTokenStyle,
        equippedBadgeId = equippedBadgeId,
        unlockedItems = unlockedItems,
        purchasedItems = purchasedItems,
        unlockedBadges = unlockedBadges,
        dailyQuestStreak = dailyQuestStreak,
        dailyLoginStreak = dailyLoginStreak,
        lastLoginRewardDayKey = lastLoginRewardDayKey,
        lastLedgerTxId = lastLedgerTxId,
        totalPlayTimeSeconds = totalPlayTimeSeconds,
        sessionsPlayed = sessionsPlayed,
        onlineNow = onlineNow,
        lastActiveAt = lastActiveAt,
        seasonKey = seasonKey,
        seasonCarryoverTrophies = seasonCarryoverTrophies,
        blocked = blocked,
        blockedReason = blockedReason,
        accountStatus = accountStatus,
        playerValueScore = playerValueScore,
        playerValueTier = playerValueTier,
        totalAdsWatched = totalAdsWatched,
        totalRewardedAds = totalRewardedAds,
        totalAdRewardCoins = totalAdRewardCoins,
        lastAdWatchedAtMs = lastAdWatchedAtMs,
        adRestrictionActive = adRestrictionActive,
        adRestrictionStartAtMs = adRestrictionStartAtMs,
        adRestrictionEndAtMs = adRestrictionEndAtMs,
        adRestrictionReason = adRestrictionReason,
        tournamentChampionships = tournamentChampionships,
        tournamentRunnerUps = tournamentRunnerUps,
        createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
        updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      )
    }
  }
}

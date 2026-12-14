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
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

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
  val unlockedBadges: List<String> = emptyList(),
  val dailyQuestStreak: Int = 0,
  val dailyLoginStreak: Int = 0,
  val lastLoginRewardDayKey: String = "",
  val lastLedgerTxId: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
)

class UserProfileRepository(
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
   * 250 starter Coins and updates non-economy profile/stat fields without touching coins or unlocks.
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

      val resultingProfile = db.runTransaction { tx ->
        val existing = tx.get(docRef)
        if (!existing.exists()) {
          val createPayload = mapOf(
            "userId" to uid,
            "displayName" to effectiveName,
            "avatarId" to clampedAvatar,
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
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.set(docRef, createPayload)
          UserProfile(
            id = uid,
            userId = uid,
            displayName = effectiveName,
            avatarId = clampedAvatar,
            coins = CoinEconomyCatalog.INITIAL_STARTER_COINS,
            gamesPlayed = safeGamesPlayed,
            gamesWon = safeGamesWon,
            totalCaptures = safeCaptures,
            totalSixes = safeSixes,
            equippedBoardTheme = starterBoard,
            equippedDiceTheme = starterDice,
            equippedTokenStyle = starterToken,
            equippedBadgeId = "",
            unlockedItems = emptyList(),
            unlockedBadges = emptyList(),
            dailyQuestStreak = 0,
            dailyLoginStreak = 0,
            lastLoginRewardDayKey = "",
            lastLedgerTxId = "",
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
          val targetAvatar = if (useCloudMeta) cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID) else clampedAvatar
          val targetPlayed = maxOf(safeGamesPlayed, cloud.gamesPlayed).coerceIn(0, 1_000_000)
          val targetWon = maxOf(safeGamesWon, cloud.gamesWon).coerceIn(0, 1_000_000)
          val targetCaptures = maxOf(safeCaptures, cloud.totalCaptures).coerceIn(0, 1_000_000)
          val targetSixes = maxOf(safeSixes, cloud.totalSixes).coerceIn(0, 1_000_000)

          val alreadyInSync = targetName == cloud.displayName &&
            targetAvatar == cloud.avatarId &&
            targetPlayed == cloud.gamesPlayed &&
            targetWon == cloud.gamesWon &&
            targetCaptures == cloud.totalCaptures &&
            targetSixes == cloud.totalSixes &&
            safeBoard == cloud.equippedBoardTheme &&
            safeDice == cloud.equippedDiceTheme &&
            safeToken == cloud.equippedTokenStyle &&
            safeBadge == cloud.equippedBadgeId
          if (alreadyInSync) {
            return@runTransaction cloud
          }

          val updatePayload = mapOf(
            "displayName" to targetName,
            "avatarId" to targetAvatar,
            "gamesPlayed" to targetPlayed,
            "gamesWon" to targetWon,
            "totalCaptures" to targetCaptures,
            "totalSixes" to targetSixes,
            "equippedBoardTheme" to safeBoard,
            "equippedDiceTheme" to safeDice,
            "equippedTokenStyle" to safeToken,
            "equippedBadgeId" to safeBadge,
            "dailyQuestStreak" to cloud.dailyQuestStreak,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.update(docRef, updatePayload)
          cloud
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

  private fun parseUserProfile(doc: DocumentSnapshot): UserProfile? {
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
    val unlockedBadges = (data["unlockedBadges"] as? List<*>)?.mapNotNull { it as? String }.orEmpty()
    val dailyQuestStreak = ((data["dailyQuestStreak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
    val dailyLoginStreak = ((data["dailyLoginStreak"] as? Number)?.toInt() ?: 0).coerceAtLeast(0)
    val lastLoginRewardDayKey = (data["lastLoginRewardDayKey"] as? String).orEmpty()
    val lastLedgerTxId = (data["lastLedgerTxId"] as? String).orEmpty()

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
      unlockedBadges = unlockedBadges,
      dailyQuestStreak = dailyQuestStreak,
      dailyLoginStreak = dailyLoginStreak,
      lastLoginRewardDayKey = lastLoginRewardDayKey,
      lastLedgerTxId = lastLedgerTxId,
      createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }
}

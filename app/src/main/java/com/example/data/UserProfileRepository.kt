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
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await

@Keep
@IgnoreExtraProperties
data class UserProfile(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player 1",
  val avatarId: Int = 0,
  val coins: Int = 250,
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
   * Ensures a newly registered user creates their own `/users/{uid}` document cleanly and returns
   * any existing cloud profile if the user already had cloud data on another device or install.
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
      val safeCoins = stats.coins.coerceIn(0, 10_000_000)
      val safeGamesPlayed = stats.gamesPlayed.coerceIn(0, 1_000_000)
      val safeGamesWon = stats.gamesWon.coerceIn(0, 1_000_000)
      val safeCaptures = stats.totalCaptures.coerceIn(0, 1_000_000)
      val safeSixes = stats.totalSixes.coerceIn(0, 1_000_000)
      val safeBoard = stats.equippedBoardTheme.ifBlank { "board_classic" }.take(48)
      val safeDice = stats.equippedDiceTheme.ifBlank { "dice_ivory" }.take(48)
      val safeToken = stats.equippedTokenStyle.ifBlank { "token_classic" }.take(48)
      val safeBadge = stats.equippedBadgeId.take(48)
      val safeUnlockedItems = stats.unlockedItems.map { it.take(48) }.filter { it.isNotEmpty() }.distinct().take(64)
      val safeUnlockedBadges = stats.unlockedBadges.map { it.take(48) }.filter { it.isNotEmpty() }.distinct().take(32)
      val safeStreak = stats.dailyQuestStreak.coerceIn(0, 10_000)

      val existingCloudProfile = db.runTransaction { tx ->
        val existing = tx.get(docRef)
        if (!existing.exists()) {
          val createPayload = mapOf(
            "userId" to uid,
            "displayName" to effectiveName,
            "avatarId" to clampedAvatar,
            "coins" to safeCoins,
            "gamesPlayed" to safeGamesPlayed,
            "gamesWon" to safeGamesWon,
            "totalCaptures" to safeCaptures,
            "totalSixes" to safeSixes,
            "equippedBoardTheme" to safeBoard,
            "equippedDiceTheme" to safeDice,
            "equippedTokenStyle" to safeToken,
            "equippedBadgeId" to safeBadge,
            "unlockedItems" to safeUnlockedItems,
            "unlockedBadges" to safeUnlockedBadges,
            "dailyQuestStreak" to safeStreak,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.set(docRef, createPayload)
          null
        } else {
          val cloud = parseUserProfile(existing)
          // Merge cloud items & progress monotonically so fresh reinstalls retain purchases/progress
          val mergedItems = (safeUnlockedItems + cloud?.unlockedItems.orEmpty())
            .distinct()
            .take(64)
          val mergedBadges = (safeUnlockedBadges + cloud?.unlockedBadges.orEmpty())
            .distinct()
            .take(32)
          val useCloudProgress = stats.gamesPlayed == 0 && (cloud?.gamesPlayed ?: 0) > 0
          val updatePayload = mapOf(
            "displayName" to if (useCloudProgress && !cloud?.displayName.isNullOrBlank()) cloud!!.displayName.take(24) else effectiveName,
            "avatarId" to if (useCloudProgress) (cloud?.avatarId ?: clampedAvatar).coerceIn(0, LudoStats.MAX_AVATAR_ID) else clampedAvatar,
            "coins" to if (useCloudProgress) maxOf(safeCoins, cloud?.coins ?: safeCoins).coerceIn(0, 10_000_000) else safeCoins,
            "gamesPlayed" to maxOf(safeGamesPlayed, cloud?.gamesPlayed ?: 0).coerceIn(0, 1_000_000),
            "gamesWon" to maxOf(safeGamesWon, cloud?.gamesWon ?: 0).coerceIn(0, 1_000_000),
            "totalCaptures" to maxOf(safeCaptures, cloud?.totalCaptures ?: 0).coerceIn(0, 1_000_000),
            "totalSixes" to maxOf(safeSixes, cloud?.totalSixes ?: 0).coerceIn(0, 1_000_000),
            "equippedBoardTheme" to if (useCloudProgress && !cloud?.equippedBoardTheme.isNullOrBlank()) cloud!!.equippedBoardTheme.take(48) else safeBoard,
            "equippedDiceTheme" to if (useCloudProgress && !cloud?.equippedDiceTheme.isNullOrBlank()) cloud!!.equippedDiceTheme.take(48) else safeDice,
            "equippedTokenStyle" to if (useCloudProgress && !cloud?.equippedTokenStyle.isNullOrBlank()) cloud!!.equippedTokenStyle.take(48) else safeToken,
            "equippedBadgeId" to if (useCloudProgress && !cloud?.equippedBadgeId.isNullOrBlank()) cloud!!.equippedBadgeId.take(48) else safeBadge,
            "unlockedItems" to mergedItems,
            "unlockedBadges" to mergedBadges,
            "dailyQuestStreak" to maxOf(safeStreak, cloud?.dailyQuestStreak ?: 0).coerceIn(0, 10_000),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.update(docRef, updatePayload)
          cloud
        }
      }.await()

      Result.success(existingCloudProfile)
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
    val coins = ((data["coins"] as? Number)?.toInt() ?: 250).coerceAtLeast(0)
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
      createdAt = doc.getTimestamp("createdAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
      updatedAt = doc.getTimestamp("updatedAt", DocumentSnapshot.ServerTimestampBehavior.ESTIMATE),
    )
  }
}

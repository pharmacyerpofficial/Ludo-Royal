package com.example.data

import android.content.Context
import android.util.Log
import androidx.annotation.Keep
import com.example.BuildConfig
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
import com.google.firebase.firestore.Query
import com.google.firebase.firestore.ServerTimestamp
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await
import org.json.JSONArray
import org.json.JSONObject

sealed interface UiState<out T> {
  data object Loading : UiState<Nothing>
  data class Success<T>(val data: T) : UiState<T>
  data class Error(val message: String) : UiState<Nothing>
}

enum class OperationType(val value: String) {
  CREATE("create"),
  UPDATE("update"),
  DELETE("delete"),
  LIST("list"),
  GET("get"),
  WRITE("write"),
}

fun handleFirestoreError(
  exception: Throwable,
  operationType: OperationType,
  path: String?,
): String {
  val causes = generateSequence(exception) { it.cause }
  val rootError = causes.firstOrNull { it is FirebaseFirestoreException }
    ?: causes.firstOrNull { it !is CancellationException }
    ?: exception

  val currentUser = Firebase.auth.currentUser
  val sanitizedUid = currentUser?.uid?.let { uid ->
    if (uid.length > 6) "${uid.take(6)}..." else "redacted"
  }
  val providerInfoList = currentUser?.providerData?.map { provider ->
    JSONObject().apply {
      put("providerId", provider.providerId)
      put("hasEmail", !provider.email.isNullOrBlank())
    }
  } ?: emptyList()

  val authInfoJson = JSONObject().apply {
    put("signedIn", currentUser != null)
    put("userIdHint", sanitizedUid)
    put("emailVerified", currentUser?.isEmailVerified)
    put("providerInfo", JSONArray(providerInfoList))
  }

  val errorCode = (rootError as? FirebaseFirestoreException)?.code?.name ?: "UNKNOWN"
  val errorInfoJson = JSONObject().apply {
    put("code", errorCode)
    put("error", if (BuildConfig.DEBUG) (rootError.message ?: rootError.toString()) else errorCode)
    put("operationType", operationType.value)
    if (BuildConfig.DEBUG) {
      put("path", path)
      put("authInfo", authInfoJson)
    }
  }

  val jsonString = errorInfoJson.toString()
  if (BuildConfig.DEBUG) {
    Log.e("FirestoreError", "Firestore Error: $jsonString")
  }
  return jsonString
}

@Keep
@IgnoreExtraProperties
data class LeaderboardEntry(
  @DocumentId val id: String = "",
  val userId: String = "",
  val displayName: String = "Player 1",
  val avatarId: Int = 0,
  val trophies: Int = 0,
  val leagueTitle: String = "Bronze III",
  val leagueFamily: String = "BRONZE",
  val wins: Int = 0,
  val gamesPlayed: Int = 0,
  val totalCaptures: Int = 0,
  val bestStreak: Int = 0,
  val seasonKey: String = "",
  @ServerTimestamp val createdAt: Timestamp? = null,
  @ServerTimestamp val updatedAt: Timestamp? = null,
) {
  val winRatePercent: Int
    get() = if (gamesPlayed > 0) ((wins * 100f) / gamesPlayed).toInt().coerceIn(0, 100) else 0

  fun resolvedLeagueFamily(): LeagueFamily {
    return enumValues<LeagueFamily>().firstOrNull { it.name == leagueFamily } ?: LeagueFamily.BRONZE
  }
}

class LeaderboardRepository(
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
      ?: throw IllegalStateException("User must be signed in with Google before accessing Firestore.")
  }

  fun observeGlobalLeaderboard(limit: Long = 50L): Flow<List<LeaderboardEntry>> = flow {
    val uid = requireUserId()
    val path = "leaderboard"
    emitAll(
      db.collection(path)
        .whereGreaterThanOrEqualTo("trophies", 0)
        .orderBy("trophies", Query.Direction.DESCENDING)
        .limit(limit)
        .snapshots()
        .map { snapshot ->
          snapshot.toObjects(
            LeaderboardEntry::class.java,
            DocumentSnapshot.ServerTimestampBehavior.ESTIMATE,
          )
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

  suspend fun syncPlayerStats(
    currentUserId: String,
    stats: LudoStats,
    googleFallbackName: String? = null,
  ): Result<Unit> {
    var docPath = "leaderboard/$currentUserId"
    return try {
      val uid = requireUserId()
      check(uid == currentUserId) { "Signed-in user changed; refusing cross-user write." }

      val docRef = db.collection("leaderboard").document(uid)
      docPath = docRef.path

      val league = LudoLeagueSystem.evaluate(stats)
      val rawName = stats.profileName.trim()
      val effectiveName = if (rawName == "Player 1" && !googleFallbackName.isNullOrBlank()) {
        googleFallbackName.trim()
      } else {
        rawName
      }.ifBlank { "Player 1" }.take(24)

      val clampedAvatar = stats.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
      val clampedWins = stats.quickOnlineWins.coerceIn(0, 1_000_000)
      val clampedGames = maxOf(stats.quickOnlinePlayed.coerceIn(0, 1_000_000), clampedWins)
      val clampedCaptures = stats.quickOnlineCaptures.coerceIn(0, 1_000_000)
      val clampedStreak = stats.quickOnlineBestStreak.coerceIn(0, clampedWins)
      val maxAllowedTrophies = (clampedGames * 22L + clampedWins * 55L + clampedCaptures * 4L)
        .coerceAtMost(1_000_000L).toInt()
      val clampedTrophies = league.trophies.coerceIn(0, maxAllowedTrophies)
      val leagueTitle = league.currentTier.title.ifBlank { "Bronze III" }.take(32)
      val leagueFamily = league.currentTier.family.name
      val seasonKey = stats.seasonKey.takeIf { SeasonSystem.isValidSeasonKey(it) }
        ?: SeasonSystem.currentUtcSeasonKey()

      db.runTransaction { tx ->
        val existing = tx.get(docRef)
        if (!existing.exists()) {
          val createPayload = mapOf(
            "userId" to uid,
            "displayName" to effectiveName,
            "avatarId" to clampedAvatar,
            "trophies" to clampedTrophies,
            "leagueTitle" to leagueTitle,
            "leagueFamily" to leagueFamily,
            "wins" to clampedWins,
            "gamesPlayed" to clampedGames,
            "totalCaptures" to clampedCaptures,
            "bestStreak" to clampedStreak,
            "seasonKey" to seasonKey,
            "createdAt" to FieldValue.serverTimestamp(),
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.set(docRef, createPayload)
        } else {
          val existingName = existing.getString("displayName") ?: ""
          val existingAvatar = (existing.get("avatarId") as? Number)?.toInt() ?: -1
          val existingTrophies = (existing.get("trophies") as? Number)?.toInt() ?: -1
          val existingTitle = existing.getString("leagueTitle") ?: ""
          val existingFamily = existing.getString("leagueFamily") ?: ""
          val existingWins = (existing.get("wins") as? Number)?.toInt() ?: -1
          val existingGames = (existing.get("gamesPlayed") as? Number)?.toInt() ?: -1
          val existingCaptures = (existing.get("totalCaptures") as? Number)?.toInt() ?: -1
          val existingStreak = (existing.get("bestStreak") as? Number)?.toInt() ?: -1
          val existingSeason = existing.getString("seasonKey") ?: ""
          if (existingName == effectiveName &&
            existingAvatar == clampedAvatar &&
            existingTrophies == clampedTrophies &&
            existingTitle == leagueTitle &&
            existingFamily == leagueFamily &&
            existingWins == clampedWins &&
            existingGames == clampedGames &&
            existingCaptures == clampedCaptures &&
            existingStreak == clampedStreak &&
            existingSeason == seasonKey
          ) {
            return@runTransaction
          }
          val updatePayload = mapOf(
            "displayName" to effectiveName,
            "avatarId" to clampedAvatar,
            "trophies" to clampedTrophies,
            "leagueTitle" to leagueTitle,
            "leagueFamily" to leagueFamily,
            "wins" to clampedWins,
            "gamesPlayed" to clampedGames,
            "totalCaptures" to clampedCaptures,
            "bestStreak" to clampedStreak,
            "seasonKey" to seasonKey,
            "updatedAt" to FieldValue.serverTimestamp(),
          )
          tx.update(docRef, updatePayload)
        }
      }.await()
      Result.success(Unit)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      val op = OperationType.WRITE
      handleFirestoreError(e, op, docPath)
      Result.failure(e)
    }
  }
}

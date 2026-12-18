package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.R
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.snapshots
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.emitAll
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.tasks.await

@Keep
data class LiveOpsBannerConfig(
  val enabled: Boolean = false,
  val title: String = "",
  val message: String = "",
  val severity: String = "info",
  val ctaLabel: String = "",
  val ctaTarget: String = "none",
  val startsAtMs: Long = 0L,
  val endsAtMs: Long = 0L,
  val updatedAtMs: Long = 0L,
) {
  fun isActiveAt(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!enabled || title.isBlank() || message.isBlank()) return false
    if (startsAtMs > 0L && nowMs < startsAtMs) return false
    if (endsAtMs > 0L && nowMs > endsAtMs) return false
    return true
  }
}

@Keep
data class InboxNotificationItem(
  val id: String = "",
  val scope: String = "global",
  val title: String = "",
  val body: String = "",
  val category: String = "news",
  val read: Boolean = false,
  val createdAtMs: Long = 0L,
)

@Keep
data class SeasonRecapInfo(
  val hasRecap: Boolean = false,
  val currentSeasonKey: String = "",
  val seasonKey: String = "",
  val nextSeasonKey: String = "",
  val settledAtMs: Long = 0L,
  val playerCount: Int = 0,
  val podium: List<ArchivedSeasonRanking> = emptyList(),
  val myRanking: ArchivedSeasonRanking? = null,
)

class LiveOpsRepository(
  private val context: Context,
  private val db: FirebaseFirestore = FirebaseFirestore.getInstance(
    context.applicationContext.getString(R.string.firestore_database_id),
  ),
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  private val prefs by lazy {
    context.applicationContext.getSharedPreferences(PREFS_NAME, Context.MODE_PRIVATE)
  }

  private val dismissedGlobalIdsFlow = MutableStateFlow(loadDismissedGlobalIds())

  fun observeAnnouncementBanner(): Flow<LiveOpsBannerConfig?> = flow {
    emitAll(
      db.collection("app_config").document("liveops_banner")
        .snapshots()
        .map { snap -> parseBanner(snap) }
        .catch { emit(null) },
    )
  }

  fun observeMergedInbox(uid: String): Flow<List<InboxNotificationItem>> {
    val globalFlow = flow {
      emitAll(
        db.collection("global_notifications")
          .snapshots()
          .map { snap ->
            snap.documents.mapNotNull(::parseGlobalNotification)
          }
          .catch { emit(emptyList()) },
      )
    }
    val personalFlow = flow {
      emitAll(
        db.collection("users").document(uid).collection("inbox")
          .snapshots()
          .map { snap ->
            snap.documents.mapNotNull(::parsePersonalNotification)
          }
          .catch { emit(emptyList()) },
      )
    }
    return combine(globalFlow, personalFlow, dismissedGlobalIdsFlow) { globals, personals, readGlobals ->
      val merged = globals.map { g ->
        if (g.id in readGlobals) g.copy(read = true) else g
      } + personals
      merged.sortedByDescending { it.createdAtMs }
    }
  }

  suspend fun markNotificationRead(uid: String, item: InboxNotificationItem) {
    if (item.read) return
    if (item.scope == "global") {
      val updated = dismissedGlobalIdsFlow.value + item.id
      dismissedGlobalIdsFlow.value = updated
      prefs.edit().putStringSet(KEY_READ_GLOBAL_IDS, updated).apply()
    } else {
      runCatching {
        db.collection("users").document(uid).collection("inbox").document(item.id)
          .update(
            mapOf(
              "read" to true,
              "readAtMs" to System.currentTimeMillis(),
            ),
          )
          .await()
      }
    }
  }

  suspend fun fetchSeasonRecap(): Result<SeasonRecapInfo> = backendApi.fetchSeasonRecap()

  fun hasSeenSeasonRecap(seasonKey: String): Boolean {
    if (seasonKey.isBlank()) return true
    return prefs.getString(KEY_LAST_SEEN_RECAP, "").orEmpty() == seasonKey
  }

  fun markSeasonRecapSeen(seasonKey: String) {
    if (seasonKey.isNotBlank()) {
      prefs.edit().putString(KEY_LAST_SEEN_RECAP, seasonKey).apply()
    }
  }

  private fun loadDismissedGlobalIds(): Set<String> =
    prefs.getStringSet(KEY_READ_GLOBAL_IDS, emptySet()).orEmpty().toSet()

  private fun parseBanner(doc: DocumentSnapshot): LiveOpsBannerConfig? {
    if (!doc.exists()) return null
    val d = doc.data ?: return null
    return LiveOpsBannerConfig(
      enabled = (d["enabled"] as? Boolean) == true,
      title = (d["title"] as? String).orEmpty(),
      message = (d["message"] as? String).orEmpty(),
      severity = (d["severity"] as? String) ?: "info",
      ctaLabel = (d["ctaLabel"] as? String).orEmpty(),
      ctaTarget = (d["ctaTarget"] as? String) ?: "none",
      startsAtMs = (d["startsAtMs"] as? Number)?.toLong() ?: 0L,
      endsAtMs = (d["endsAtMs"] as? Number)?.toLong() ?: 0L,
      updatedAtMs = (d["updatedAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parseGlobalNotification(doc: DocumentSnapshot): InboxNotificationItem? {
    val d = doc.data ?: return null
    if ((d["active"] as? Boolean) == false) return null
    return InboxNotificationItem(
      id = (d["id"] as? String) ?: doc.id,
      scope = "global",
      title = (d["title"] as? String) ?: return null,
      body = (d["body"] as? String).orEmpty(),
      category = (d["category"] as? String) ?: "news",
      read = false,
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  private fun parsePersonalNotification(doc: DocumentSnapshot): InboxNotificationItem? {
    val d = doc.data ?: return null
    return InboxNotificationItem(
      id = (d["id"] as? String) ?: doc.id,
      scope = "targeted",
      title = (d["title"] as? String) ?: return null,
      body = (d["body"] as? String).orEmpty(),
      category = (d["category"] as? String) ?: "news",
      read = (d["read"] as? Boolean) == true,
      createdAtMs = (d["createdAtMs"] as? Number)?.toLong() ?: 0L,
    )
  }

  companion object {
    private const val PREFS_NAME = "ludo_royal_liveops_prefs"
    private const val KEY_READ_GLOBAL_IDS = "read_global_notif_ids"
    private const val KEY_LAST_SEEN_RECAP = "last_seen_season_recap_key"
  }
}

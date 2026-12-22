package com.example.data

import android.content.Context
import androidx.annotation.Keep
import com.example.BuildConfig
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.DocumentSnapshot
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import com.google.firebase.firestore.IgnoreExtraProperties
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.channels.awaitClose
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.callbackFlow
import kotlinx.coroutines.tasks.await
import org.json.JSONObject

@Keep
@IgnoreExtraProperties
data class AdPlacementConfig(
  val adsEnabled: Boolean = true,
  // Permanent banner placements are retired in favor of loaded interstitials & rewarded popups.
  val hubBannerEnabled: Boolean = false,
  val offlineBannerEnabled: Boolean = false,
  val shopBannerEnabled: Boolean = false,
  val rewardedCoinsEnabled: Boolean = true,
  val postMatchInterstitialEnabled: Boolean = true,
  val backNavInterstitialEnabled: Boolean = true,
  val winMultiplierPopupEnabled: Boolean = true,
  val offlineComebackEnabled: Boolean = true,
  val winRewardMultiplier: Double = 2.0,
  val bannerAdUnitId: String = DEFAULT_TEST_BANNER_ID,
  val rewardedAdUnitId: String = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID.ifBlank { DEFAULT_TEST_REWARDED_ID },
  val interstitialAdUnitId: String = BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID.ifBlank { DEFAULT_TEST_INTERSTITIAL_ID },
) {
  companion object {
    const val DEFAULT_TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val DEFAULT_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val DEFAULT_TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED_AD_COINS = 25
    const val MAX_REWARDED_ADS_PER_DAY = 3

    private val AD_UNIT_ID_REGEX = Regex("^ca-app-pub-\\d{16}/\\d{10}$")

    fun normalizeMultiplier(raw: Double): Double = if (raw == 1.5) 1.5 else 2.0

    fun sanitizeAdUnitId(raw: String, fallback: String): String {
      val trimmed = raw.trim().take(80)
      return if (AD_UNIT_ID_REGEX.matches(trimmed)) trimmed else fallback
    }
  }
}

class AdPlacementRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
  private val backendApi: BackendApiClient = BackendApiClient(),
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private val docRef
    get() = db.collection("app_config").document("ad_placements")

  fun observeAdPlacementConfig(): Flow<AdPlacementConfig> = callbackFlow {
    val registration = docRef.addSnapshotListener { snap, error ->
      if (error != null) {
        trySend(AdPlacementConfig())
        return@addSnapshotListener
      }
      trySend(parseConfig(snap))
    }
    awaitClose { registration.remove() }
  }

  suspend fun loadAdPlacementConfig(): Result<AdPlacementConfig> {
    return try {
      val snap = docRef.get().await()
      Result.success(parseConfig(snap))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, docRef.path)
      Result.failure(e)
    }
  }

  suspend fun saveAdPlacementConfig(config: AdPlacementConfig): Result<AdPlacementConfig> {
    return try {
      if (auth.currentUser?.uid == null) {
        throw IllegalStateException("Sign in as a backend-verified operator first.")
      }
      val normalized = config.copy(
        hubBannerEnabled = false,
        offlineBannerEnabled = false,
        shopBannerEnabled = false,
        winRewardMultiplier = AdPlacementConfig.normalizeMultiplier(config.winRewardMultiplier),
        rewardedAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          config.rewardedAdUnitId,
          BuildConfig.ADMOB_REWARDED_AD_UNIT_ID.ifBlank { AdPlacementConfig.DEFAULT_TEST_REWARDED_ID },
        ),
        interstitialAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          config.interstitialAdUnitId,
          BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID.ifBlank { AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID },
        ),
      )

      if (backendApi.isConfigured()) {
        val payload = JSONObject()
          .put("adsEnabled", normalized.adsEnabled)
          .put("rewardedCoinsEnabled", normalized.rewardedCoinsEnabled)
          .put("backNavInterstitialEnabled", normalized.backNavInterstitialEnabled)
          .put("winMultiplierPopupEnabled", normalized.winMultiplierPopupEnabled)
          .put("offlineComebackEnabled", normalized.offlineComebackEnabled)
          .put("winRewardMultiplier", normalized.winRewardMultiplier)
          .put("rewardedAdUnitId", normalized.rewardedAdUnitId)
          .put("interstitialAdUnitId", normalized.interstitialAdUnitId)
        backendApi.postJson("admin/adConfig", payload).getOrThrow()
      } else {
        docRef.set(
          mapOf(
            "adsEnabled" to normalized.adsEnabled,
            "hubBannerEnabled" to false,
            "offlineBannerEnabled" to false,
            "shopBannerEnabled" to false,
            "rewardedCoinsEnabled" to normalized.rewardedCoinsEnabled,
            "postMatchInterstitialEnabled" to normalized.postMatchInterstitialEnabled,
            "backNavInterstitialEnabled" to normalized.backNavInterstitialEnabled,
            "winMultiplierPopupEnabled" to normalized.winMultiplierPopupEnabled,
            "offlineComebackEnabled" to normalized.offlineComebackEnabled,
            "winRewardMultiplier" to normalized.winRewardMultiplier,
            "rewardedAdUnitId" to normalized.rewardedAdUnitId,
            "interstitialAdUnitId" to normalized.interstitialAdUnitId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        ).await()
      }
      Result.success(normalized)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, docRef.path)
      Result.failure(e)
    }
  }

  companion object {
    fun parseConfig(snap: DocumentSnapshot?): AdPlacementConfig {
      val data = snap?.data ?: return AdPlacementConfig()
      val defaultRewarded = BuildConfig.ADMOB_REWARDED_AD_UNIT_ID.ifBlank { AdPlacementConfig.DEFAULT_TEST_REWARDED_ID }
      val defaultInterstitial = BuildConfig.ADMOB_INTERSTITIAL_AD_UNIT_ID.ifBlank { AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID }
      val mult = ((data["winRewardMultiplier"] as? Number)?.toDouble() ?: 2.0)
      return AdPlacementConfig(
        adsEnabled = (data["adsEnabled"] as? Boolean) ?: true,
        hubBannerEnabled = false,
        offlineBannerEnabled = false,
        shopBannerEnabled = false,
        rewardedCoinsEnabled = (data["rewardedCoinsEnabled"] as? Boolean) ?: true,
        postMatchInterstitialEnabled = (data["postMatchInterstitialEnabled"] as? Boolean) ?: true,
        backNavInterstitialEnabled = (data["backNavInterstitialEnabled"] as? Boolean)
          ?: (data["postMatchInterstitialEnabled"] as? Boolean) ?: true,
        winMultiplierPopupEnabled = (data["winMultiplierPopupEnabled"] as? Boolean) ?: true,
        offlineComebackEnabled = (data["offlineComebackEnabled"] as? Boolean) ?: true,
        winRewardMultiplier = AdPlacementConfig.normalizeMultiplier(mult),
        bannerAdUnitId = AdPlacementConfig.DEFAULT_TEST_BANNER_ID,
        rewardedAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          (data["rewardedAdUnitId"] as? String).orEmpty(),
          defaultRewarded,
        ),
        interstitialAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          (data["interstitialAdUnitId"] as? String).orEmpty(),
          defaultInterstitial,
        ),
      )
    }
  }
}

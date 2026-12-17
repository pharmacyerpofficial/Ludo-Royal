package com.example.data

import android.content.Context
import androidx.annotation.Keep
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

@Keep
@IgnoreExtraProperties
data class AdPlacementConfig(
  val adsEnabled: Boolean = true,
  val hubBannerEnabled: Boolean = true,
  val offlineBannerEnabled: Boolean = true,
  val shopBannerEnabled: Boolean = true,
  val rewardedCoinsEnabled: Boolean = true,
  val postMatchInterstitialEnabled: Boolean = true,
  val bannerAdUnitId: String = DEFAULT_TEST_BANNER_ID,
  val rewardedAdUnitId: String = DEFAULT_TEST_REWARDED_ID,
  val interstitialAdUnitId: String = DEFAULT_TEST_INTERSTITIAL_ID,
) {
  companion object {
    const val DEFAULT_TEST_BANNER_ID = "ca-app-pub-3940256099942544/6300978111"
    const val DEFAULT_TEST_REWARDED_ID = "ca-app-pub-3940256099942544/5224354917"
    const val DEFAULT_TEST_INTERSTITIAL_ID = "ca-app-pub-3940256099942544/1033173712"
    const val REWARDED_AD_COINS = 25
    const val MAX_REWARDED_ADS_PER_DAY = 3

    fun sanitizeAdUnitId(raw: String, fallback: String): String {
      val trimmed = raw.trim().take(80)
      return trimmed.ifBlank { fallback }
    }
  }
}

class AdPlacementRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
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
        bannerAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          config.bannerAdUnitId,
          AdPlacementConfig.DEFAULT_TEST_BANNER_ID,
        ),
        rewardedAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          config.rewardedAdUnitId,
          AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
        ),
        interstitialAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          config.interstitialAdUnitId,
          AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
        ),
      )
      docRef.set(
        mapOf(
          "adsEnabled" to normalized.adsEnabled,
          "hubBannerEnabled" to normalized.hubBannerEnabled,
          "offlineBannerEnabled" to normalized.offlineBannerEnabled,
          "shopBannerEnabled" to normalized.shopBannerEnabled,
          "rewardedCoinsEnabled" to normalized.rewardedCoinsEnabled,
          "postMatchInterstitialEnabled" to normalized.postMatchInterstitialEnabled,
          "bannerAdUnitId" to normalized.bannerAdUnitId,
          "rewardedAdUnitId" to normalized.rewardedAdUnitId,
          "interstitialAdUnitId" to normalized.interstitialAdUnitId,
          "updatedAt" to FieldValue.serverTimestamp(),
        ),
      ).await()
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
      return AdPlacementConfig(
        adsEnabled = (data["adsEnabled"] as? Boolean) ?: true,
        hubBannerEnabled = (data["hubBannerEnabled"] as? Boolean) ?: true,
        offlineBannerEnabled = (data["offlineBannerEnabled"] as? Boolean) ?: true,
        shopBannerEnabled = (data["shopBannerEnabled"] as? Boolean) ?: true,
        rewardedCoinsEnabled = (data["rewardedCoinsEnabled"] as? Boolean) ?: true,
        postMatchInterstitialEnabled = (data["postMatchInterstitialEnabled"] as? Boolean) ?: true,
        bannerAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          (data["bannerAdUnitId"] as? String).orEmpty(),
          AdPlacementConfig.DEFAULT_TEST_BANNER_ID,
        ),
        rewardedAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          (data["rewardedAdUnitId"] as? String).orEmpty(),
          AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
        ),
        interstitialAdUnitId = AdPlacementConfig.sanitizeAdUnitId(
          (data["interstitialAdUnitId"] as? String).orEmpty(),
          AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
        ),
      )
    }
  }
}

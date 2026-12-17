package com.example.ads

import android.app.Activity
import android.content.Context
import android.os.Build
import android.os.SystemClock
import com.example.data.AdPlacementConfig
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.MobileAds
import com.google.android.gms.ads.interstitial.InterstitialAd
import com.google.android.gms.ads.interstitial.InterstitialAdLoadCallback
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import java.util.concurrent.atomic.AtomicBoolean

object AdMobManager {
  private val initialized = AtomicBoolean(false)
  private var cachedInterstitial: InterstitialAd? = null
  private var isLoadingInterstitial = false
  private var lastInterstitialShownAtMs = 0L
  private const val INTERSTITIAL_COOLDOWN_MS = 90_000L

  fun isRobolectricEnvironment(): Boolean {
    return Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
  }

  fun initialize(context: Context) {
    if (isRobolectricEnvironment()) return
    if (initialized.compareAndSet(false, true)) {
      runCatching {
        MobileAds.initialize(context.applicationContext) {}
      }
    }
  }

  fun preloadInterstitial(
    context: Context,
    adUnitId: String,
  ) {
    if (isRobolectricEnvironment()) return
    if (isLoadingInterstitial || cachedInterstitial != null) return
    initialize(context)
    val safeUnit = AdPlacementConfig.sanitizeAdUnitId(
      adUnitId,
      AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
    )
    isLoadingInterstitial = true
    runCatching {
      InterstitialAd.load(
        context.applicationContext,
        safeUnit,
        AdRequest.Builder().build(),
        object : InterstitialAdLoadCallback() {
          override fun onAdLoaded(ad: InterstitialAd) {
            isLoadingInterstitial = false
            cachedInterstitial = ad
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            isLoadingInterstitial = false
            cachedInterstitial = null
          }
        },
      )
    }.onFailure {
      isLoadingInterstitial = false
    }
  }

  fun showInterstitialIfReady(
    activity: Activity?,
    adUnitId: String,
  ): Boolean {
    if (activity == null || activity.isFinishing || activity.isDestroyed) return false
    if (isRobolectricEnvironment()) return false
    val now = SystemClock.elapsedRealtime()
    if (now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) return false

    val ad = cachedInterstitial
    if (ad == null) {
      preloadInterstitial(activity.applicationContext, adUnitId)
      return false
    }

    cachedInterstitial = null
    lastInterstitialShownAtMs = now
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        preloadInterstitial(activity.applicationContext, adUnitId)
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        preloadInterstitial(activity.applicationContext, adUnitId)
      }
    }
    return runCatching {
      ad.show(activity)
      true
    }.getOrDefault(false)
  }

  fun loadAndShowRewardedAd(
    activity: Activity?,
    adUnitId: String,
    onRewardEarned: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    if (isRobolectricEnvironment()) {
      onRewardEarned()
      return
    }
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
      onUnavailable("Unable to display video ad right now. Please try again.")
      return
    }
    initialize(activity)
    val safeUnit = AdPlacementConfig.sanitizeAdUnitId(
      adUnitId,
      AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
    )
    runCatching {
      RewardedAd.load(
        activity,
        safeUnit,
        AdRequest.Builder().build(),
        object : RewardedAdLoadCallback() {
          override fun onAdLoaded(rewardedAd: RewardedAd) {
            if (activity.isFinishing || activity.isDestroyed) {
              onUnavailable("Ad cancelled.")
              return
            }
            var rewardEarned = false
            rewardedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
              override fun onAdDismissedFullScreenContent() {
                if (!rewardEarned) {
                  onUnavailable("Watch the full video ad to claim +25 Coins.")
                }
              }

              override fun onAdFailedToShowFullScreenContent(error: AdError) {
                onUnavailable("Video ad could not be displayed. Please retry shortly.")
              }
            }
            rewardedAd.show(activity) {
              if (!rewardEarned) {
                rewardEarned = true
                onRewardEarned()
              }
            }
          }

          override fun onAdFailedToLoad(loadError: LoadAdError) {
            onUnavailable("Video ad is not ready yet. Check your connection and try again.")
          }
        },
      )
    }.onFailure {
      onUnavailable("Ad service unavailable on this device.")
    }
  }
}

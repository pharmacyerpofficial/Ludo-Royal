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
import com.google.android.gms.ads.rewarded.ServerSideVerificationOptions
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import org.json.JSONObject
import java.util.concurrent.atomic.AtomicBoolean

data class AdRestrictionState(
  val active: Boolean = false,
  val startAtMs: Long = 0L,
  val endAtMs: Long = 0L,
  val reason: String = "",
) {
  fun isActiveAt(nowMs: Long = System.currentTimeMillis()): Boolean {
    if (!active || endAtMs <= 0L) return false
    return nowMs >= startAtMs && nowMs < endAtMs
  }

  fun remainingMillisAt(nowMs: Long = System.currentTimeMillis()): Long {
    if (!isActiveAt(nowMs)) return 0L
    return (endAtMs - nowMs).coerceAtLeast(0L)
  }

  companion object {
    fun formatRemainingDuration(remainingMs: Long): String {
      if (remainingMs <= 0L) return "Expired"
      val totalMinutes = ((remainingMs + 59_999L) / 60_000L).coerceAtLeast(1L)
      val days = totalMinutes / (24 * 60)
      val hours = (totalMinutes % (24 * 60)) / 60
      val mins = totalMinutes % 60
      return when {
        days > 0L -> "${days}d ${hours}h"
        hours > 0L -> "${hours}h ${mins}m"
        else -> "${mins}m"
      }
    }
  }
}

object AdMobManager {
  private val initialized = AtomicBoolean(false)
  private var cachedInterstitial: InterstitialAd? = null
  private var cachedRewarded: RewardedAd? = null
  private var isLoadingInterstitial = false
  private var isLoadingRewarded = false
  private var lastInterstitialShownAtMs = 0L
  private const val INTERSTITIAL_COOLDOWN_MS = 90_000L

  private val _interstitialReady = MutableStateFlow(false)
  val interstitialReady: StateFlow<Boolean> = _interstitialReady.asStateFlow()

  private val _rewardedReady = MutableStateFlow(false)
  val rewardedReady: StateFlow<Boolean> = _rewardedReady.asStateFlow()

  fun isRobolectricEnvironment(): Boolean {
    return Build.FINGERPRINT.contains("robolectric", ignoreCase = true)
  }

  fun initialize(context: Context) {
    if (isRobolectricEnvironment()) {
      _rewardedReady.value = true
      return
    }
    if (initialized.compareAndSet(false, true)) {
      runCatching {
        MobileAds.initialize(context.applicationContext) {}
      }
    }
  }

  fun preloadInterstitial(
    context: Context,
    adUnitId: String,
    isAdRestricted: Boolean = false,
  ) {
    if (isAdRestricted) {
      cachedInterstitial = null
      _interstitialReady.value = false
      return
    }
    if (isRobolectricEnvironment()) {
      _interstitialReady.value = cachedInterstitial != null
      return
    }
    if (isLoadingInterstitial || cachedInterstitial != null) {
      _interstitialReady.value = cachedInterstitial != null
      return
    }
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
            _interstitialReady.value = true
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            isLoadingInterstitial = false
            cachedInterstitial = null
            _interstitialReady.value = false
          }
        },
      )
    }.onFailure {
      isLoadingInterstitial = false
      _interstitialReady.value = false
    }
  }

  fun preloadRewarded(
    context: Context,
    adUnitId: String,
    isAdRestricted: Boolean = false,
  ) {
    if (isAdRestricted) {
      cachedRewarded = null
      _rewardedReady.value = false
      return
    }
    if (isRobolectricEnvironment()) {
      _rewardedReady.value = true
      return
    }
    if (isLoadingRewarded || cachedRewarded != null) {
      _rewardedReady.value = cachedRewarded != null
      return
    }
    initialize(context)
    val safeUnit = AdPlacementConfig.sanitizeAdUnitId(
      adUnitId,
      AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
    )
    isLoadingRewarded = true
    runCatching {
      RewardedAd.load(
        context.applicationContext,
        safeUnit,
        AdRequest.Builder().build(),
        object : RewardedAdLoadCallback() {
          override fun onAdLoaded(ad: RewardedAd) {
            isLoadingRewarded = false
            cachedRewarded = ad
            _rewardedReady.value = true
          }

          override fun onAdFailedToLoad(error: LoadAdError) {
            isLoadingRewarded = false
            cachedRewarded = null
            _rewardedReady.value = false
          }
        },
      )
    }.onFailure {
      isLoadingRewarded = false
      _rewardedReady.value = false
    }
  }

  /**
   * Shows an interstitial ONLY if already loaded, cooldown passed, not restricted,
   * and NEVER while an active online match is running.
   */
  fun showInterstitialIfReady(
    activity: Activity?,
    adUnitId: String,
    isOnlineMatchActive: Boolean = false,
    isAdRestricted: Boolean = false,
  ): Boolean {
    if (isOnlineMatchActive || isAdRestricted) return false
    if (activity == null || activity.isFinishing || activity.isDestroyed) return false
    if (isRobolectricEnvironment()) return false
    val now = SystemClock.elapsedRealtime()
    if (lastInterstitialShownAtMs > 0L && now - lastInterstitialShownAtMs < INTERSTITIAL_COOLDOWN_MS) {
      return false
    }

    val ad = cachedInterstitial
    if (ad == null) {
      _interstitialReady.value = false
      preloadInterstitial(activity.applicationContext, adUnitId, isAdRestricted)
      return false
    }

    cachedInterstitial = null
    _interstitialReady.value = false
    lastInterstitialShownAtMs = now
    ad.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        preloadInterstitial(activity.applicationContext, adUnitId, isAdRestricted)
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        preloadInterstitial(activity.applicationContext, adUnitId, isAdRestricted)
      }
    }
    return runCatching {
      ad.show(activity)
      true
    }.getOrDefault(false)
  }

  fun showBackNavigationInterstitialIfReady(
    activity: Activity?,
    adUnitId: String,
    isOnlineMatchActive: Boolean,
    isAdRestricted: Boolean,
  ): Boolean {
    return showInterstitialIfReady(
      activity = activity,
      adUnitId = adUnitId,
      isOnlineMatchActive = isOnlineMatchActive,
      isAdRestricted = isAdRestricted,
    )
  }

  fun showLoadedRewardedAd(
    activity: Activity?,
    adUnitId: String,
    userId: String = "",
    purpose: String = "daily_coins",
    roomCode: String = "",
    multiplier: Double = 2.0,
    isAdRestricted: Boolean = false,
    onRewardEarned: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    if (isAdRestricted) {
      onUnavailable("Ad rewards are temporarily paused for your account.")
      return
    }
    if (isRobolectricEnvironment()) {
      onRewardEarned()
      return
    }
    if (activity == null || activity.isFinishing || activity.isDestroyed) {
      onUnavailable("Unable to display video ad right now. Please try again.")
      return
    }

    val preloaded = cachedRewarded
    if (preloaded != null) {
      cachedRewarded = null
      _rewardedReady.value = false
      presentRewardedAd(
        activity = activity,
        rewardedAd = preloaded,
        adUnitId = adUnitId,
        userId = userId,
        purpose = purpose,
        roomCode = roomCode,
        multiplier = multiplier,
        onRewardEarned = onRewardEarned,
        onUnavailable = onUnavailable,
      )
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
            presentRewardedAd(
              activity = activity,
              rewardedAd = rewardedAd,
              adUnitId = adUnitId,
              userId = userId,
              purpose = purpose,
              roomCode = roomCode,
              multiplier = multiplier,
              onRewardEarned = onRewardEarned,
              onUnavailable = onUnavailable,
            )
          }

          override fun onAdFailedToLoad(loadError: LoadAdError) {
            _rewardedReady.value = false
            onUnavailable("Video ad is not ready yet. Check your connection and try again.")
          }
        },
      )
    }.onFailure {
      onUnavailable("Ad service unavailable on this device.")
    }
  }

  private fun presentRewardedAd(
    activity: Activity,
    rewardedAd: RewardedAd,
    adUnitId: String,
    userId: String,
    purpose: String,
    roomCode: String,
    multiplier: Double,
    onRewardEarned: () -> Unit,
    onUnavailable: (String) -> Unit,
  ) {
    if (userId.isNotBlank()) {
      val customJson = JSONObject()
        .put("uid", userId)
        .put("purpose", purpose)
        .put("roomCode", roomCode)
        .put("multiplier", multiplier)
        .toString()
      val ssvOptions = ServerSideVerificationOptions.Builder()
        .setUserId(userId)
        .setCustomData(customJson)
        .build()
      rewardedAd.setServerSideVerificationOptions(ssvOptions)
    }

    var rewardEarned = false
    rewardedAd.fullScreenContentCallback = object : FullScreenContentCallback() {
      override fun onAdDismissedFullScreenContent() {
        preloadRewarded(activity.applicationContext, adUnitId, isAdRestricted = false)
        if (!rewardEarned) {
          onUnavailable("Watch the full video ad to earn this reward.")
        }
      }

      override fun onAdFailedToShowFullScreenContent(error: AdError) {
        preloadRewarded(activity.applicationContext, adUnitId, isAdRestricted = false)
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
}

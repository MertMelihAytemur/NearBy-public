package com.mermela.nearby.data.ads

import android.app.Activity
import android.content.Context
import com.google.android.gms.ads.AdError
import com.google.android.gms.ads.AdRequest
import com.google.android.gms.ads.FullScreenContentCallback
import com.google.android.gms.ads.LoadAdError
import com.google.android.gms.ads.rewarded.RewardedAd
import com.google.android.gms.ads.rewarded.RewardedAdLoadCallback
import dagger.hilt.android.qualifiers.ApplicationContext
import timber.log.Timber
import javax.inject.Inject
import javax.inject.Singleton

/**
 * Manages rewarded ad loading and showing.
 * Free users must watch a rewarded ad when server returns showAds=true.
 * Premium users never see ads.
 *
 * Usage:
 *   1. Call preload() early (e.g. on app start) to have an ad ready.
 *   2. Call show(activity) { onDismissed -> } when ShowInterstitialAd effect fires.
 *   3. After ad is shown (or fails), a new ad is automatically preloaded.
 */
@Singleton
class RewardedAdManager @Inject constructor(
    @ApplicationContext private val context: Context
) {
    companion object {
        // Production ad unit ID
        private const val AD_UNIT_ID = "PLACE_HOLDER"
        
        // Test ad unit ID — use this during development
        // private const val AD_UNIT_ID = "ca-app-pub-3940256099942544/5224354917"
    }

    private var rewardedAd: RewardedAd? = null
    private var isLoading = false

    /**
     * Preload a rewarded ad so it's ready when needed.
     * Safe to call multiple times — will skip if already loading or loaded.
     */
    fun preload() {
        if (rewardedAd != null || isLoading) return
        
        isLoading = true
        val adRequest = AdRequest.Builder().build()
        
        RewardedAd.load(context, AD_UNIT_ID, adRequest, object : RewardedAdLoadCallback() {
            override fun onAdLoaded(ad: RewardedAd) {
                Timber.d("Rewarded ad loaded successfully")
                rewardedAd = ad
                isLoading = false
            }

            override fun onAdFailedToLoad(error: LoadAdError) {
                Timber.w("Rewarded ad failed to load: ${error.message} (code=${error.code})")
                rewardedAd = null
                isLoading = false
            }
        })
    }

    /**
     * Show the rewarded ad to the user.
     * @param activity The current activity (needed for fullscreen ad).
     * @param onAdDismissed Called when the ad is dismissed (whether rewarded or not).
     *                      The boolean indicates if the user earned the reward.
     */
    fun show(activity: Activity, onAdDismissed: (rewarded: Boolean) -> Unit) {
        val ad = rewardedAd
        if (ad == null) {
            Timber.w("No rewarded ad available, skipping ad show")
            onAdDismissed(false)
            preload() // Try to load for next time
            return
        }

        var userEarnedReward = false

        ad.fullScreenContentCallback = object : FullScreenContentCallback() {
            override fun onAdDismissedFullScreenContent() {
                Timber.d("Rewarded ad dismissed, rewarded=$userEarnedReward")
                rewardedAd = null
                onAdDismissed(userEarnedReward)
                preload() // Preload next ad
            }

            override fun onAdFailedToShowFullScreenContent(error: AdError) {
                Timber.e("Rewarded ad failed to show: ${error.message}")
                rewardedAd = null
                onAdDismissed(false)
                preload()
            }

            override fun onAdShowedFullScreenContent() {
                Timber.d("Rewarded ad shown")
            }
        }

        ad.show(activity) { rewardItem ->
            Timber.d("User earned reward: ${rewardItem.amount} ${rewardItem.type}")
            userEarnedReward = true
        }
    }

    /**
     * Check if a rewarded ad is ready to show.
     */
    val isAdReady: Boolean get() = rewardedAd != null
}

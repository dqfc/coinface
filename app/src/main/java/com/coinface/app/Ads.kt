package com.coinface.app

import android.app.Activity
import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.unity3d.ads.AdExpiredListener
import com.unity3d.ads.InitializationConfiguration
import com.unity3d.ads.InitializationListener
import com.unity3d.ads.InterstitialAd
import com.unity3d.ads.InterstitialShowListener
import com.unity3d.ads.LoadConfiguration
import com.unity3d.ads.RewardedAd
import com.unity3d.ads.RewardedShowListener
import com.unity3d.ads.ShowConfiguration
import com.unity3d.ads.ShowFinishState
import com.unity3d.ads.UnityAds
import com.unity3d.ads.UnityAdsError

/**
 * Unity ads: a full-screen one after every few crashes, and rewarded ones that unlock shop icons.
 * Call from the main thread.
 */
object Ads {
    // Shows Unity's sample ads, which earn nothing. Set to false to go live.
    private const val TEST_MODE = true
    private const val GAME_ID = "800562661"
    private const val INTERSTITIAL = "BP_Interstitial_Android"
    private const val REWARDED = "BP_Rewarded_Android"
    private const val CRASHES_PER_AD = 4
    private const val RETRY_MS = 10_000L
    private const val TAG = "Ads"

    private val main = Handler(Looper.getMainLooper())
    private var initializing = false
    private var initialized = false
    private var wantInterstitial = false
    private var wantRewarded = false
    private var loadingInterstitial = false
    private var loadingRewarded = false
    private var interstitial: InterstitialAd? = null
    private var rewarded: RewardedAd? = null
    private var crashes = 0

    val isRewardedReady: Boolean get() = rewarded != null

    /** Set while the shop is open. Runs when a rewarded ad becomes ready or stops being ready. */
    var onRewardedChanged: (() -> Unit)? = null

    /** Fetches a full-screen ad if none is ready. */
    fun prepareInterstitial(context: Context) {
        wantInterstitial = true
        prepare(context)
    }

    /** Fetches a rewarded ad if none is ready. */
    fun prepareRewarded(context: Context) {
        wantRewarded = true
        prepare(context)
    }

    private fun prepare(context: Context) {
        if (initialized) {
            load(context.applicationContext)
            return
        }
        if (initializing) return
        initializing = true

        applyPrivacy()
        val config = InitializationConfiguration.Builder(GAME_ID)
            .withContext(context.applicationContext)
            .withTestMode(TEST_MODE)
            .build()
        UnityAds.initialize(config, InitializationListener { error ->
            main.post {
                initializing = false
                if (error == null) {
                    initialized = true
                    applyPrivacy()
                    load(context.applicationContext)
                } else {
                    Log.w(TAG, "Init failed: ${error.code} ${error.message}")
                    retryRewarded(context.applicationContext)
                }
            }
        })
    }

    /** Counts a crash. Runs [onDone] once, after the ad closes or right away if none is shown. */
    fun onCrash(activity: Activity, onDone: () -> Unit) {
        crashes++
        val ready = interstitial
        if (crashes < CRASHES_PER_AD || ready == null) {
            onDone()
            return
        }
        crashes = 0
        interstitial = null

        var finished = false
        fun finish() {
            main.post {
                if (!finished) {
                    finished = true
                    onDone()
                }
            }
        }
        ready.show(activity, ShowConfiguration.Builder().build(), object : InterstitialShowListener {
            override fun onStarted(ad: InterstitialAd) {}
            override fun onClicked(ad: InterstitialAd) {}
            override fun onCompleted(ad: InterstitialAd, state: ShowFinishState) = finish()
            override fun onFailed(ad: InterstitialAd, error: UnityAdsError) {
                Log.w(TAG, "Show failed: ${error.code} ${error.message}")
                finish()
            }
        })
    }

    /**
     * Shows a rewarded ad and runs [onReward] once if it is watched to the end, or [onFail] if it can't play.
     * Returns false if no ad is ready, and starts fetching one.
     */
    fun showRewarded(activity: Activity, onFail: () -> Unit, onReward: () -> Unit): Boolean {
        val app = activity.applicationContext
        val ready = rewarded
        if (ready == null) {
            prepareRewarded(app)
            return false
        }
        rewarded = null

        var paid = false
        ready.show(activity, ShowConfiguration.Builder().build(), object : RewardedShowListener {
            override fun onStarted(ad: RewardedAd) {}
            override fun onClicked(ad: RewardedAd) {}
            override fun onRewarded(ad: RewardedAd) {
                main.post {
                    if (!paid) {
                        paid = true
                        onReward()
                    }
                }
            }
            override fun onCompleted(ad: RewardedAd, state: ShowFinishState) {
                main.post { prepareRewarded(app) }
            }
            override fun onFailed(ad: RewardedAd, error: UnityAdsError) {
                Log.w(TAG, "Show failed: ${error.code} ${error.message}")
                main.post {
                    prepareRewarded(app)
                    onFail()
                }
            }
        })
        return true
    }

    /** Everyone gets non-personalized ads. */
    private fun applyPrivacy() {
        UnityAds.userConsent = false
        UnityAds.userOptOut = true
        UnityAds.nonBehavioral = true
    }

    private fun load(app: Context) {
        loadInterstitial()
        loadRewarded(app)
    }

    /** Keeps trying for as long as the shop is open. */
    private fun retryRewarded(app: Context) {
        main.postDelayed({ if (onRewardedChanged != null) prepareRewarded(app) }, RETRY_MS)
    }

    private fun loadInterstitial() {
        if (!wantInterstitial || loadingInterstitial || interstitial != null) return
        wantInterstitial = false
        loadingInterstitial = true
        InterstitialAd.load(LoadConfiguration.Builder(INTERSTITIAL).build(), { loaded, error ->
            main.post {
                loadingInterstitial = false
                interstitial = loaded
                if (loaded == null) {
                    Log.w(TAG, "Interstitial load failed: ${error?.code} ${error?.message}")
                } else {
                    loaded.onAdExpired = AdExpiredListener { expired ->
                        main.post { if (interstitial === expired) interstitial = null }
                    }
                }
            }
        })
    }

    private fun loadRewarded(app: Context) {
        if (!wantRewarded || loadingRewarded || rewarded != null) return
        wantRewarded = false
        loadingRewarded = true
        RewardedAd.load(LoadConfiguration.Builder(REWARDED).build(), { loaded, error ->
            main.post {
                loadingRewarded = false
                rewarded = loaded
                if (loaded == null) {
                    Log.w(TAG, "Rewarded load failed: ${error?.code} ${error?.message}")
                    retryRewarded(app)
                } else {
                    loaded.onAdExpired = AdExpiredListener { expired ->
                        main.post {
                            if (rewarded === expired) {
                                rewarded = null
                                onRewardedChanged?.invoke()
                                if (onRewardedChanged != null) prepareRewarded(app)
                            }
                        }
                    }
                }
                onRewardedChanged?.invoke()
            }
        })
    }
}

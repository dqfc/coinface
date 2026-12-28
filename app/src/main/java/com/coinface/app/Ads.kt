package com.coinface.app

import android.app.Activity
import android.util.Log
import com.broapp.ads.BroAds

/** Bro Ads: one after every few crashes, and ones the player chooses to watch in the shop. */
object Ads {
    private const val CRASHES_PER_AD = 4
    private const val TAG = "Ads"

    private var crashes = 0

    /** Counts a crash. Runs [onDone] once, after the ad ends or right away if none is due. */
    fun onCrash(activity: Activity, onDone: () -> Unit) {
        crashes++
        if (crashes < CRASHES_PER_AD) {
            onDone()
            return
        }
        crashes = 0
        BroAds.show(activity, object : BroAds.Listener {
            override fun onClosed() = onDone()
            override fun onFailed(reason: String) {
                Log.w(TAG, "Show failed: $reason")
                onDone()
            }
        })
    }

    /** Shows an ad, then runs [onReward] once it is closed, or [onFail] if it didn't play. */
    fun showRewarded(activity: Activity, onFail: () -> Unit, onReward: () -> Unit) {
        BroAds.show(activity, object : BroAds.Listener {
            private var shown = false

            override fun onShown() {
                shown = true
            }

            override fun onClosed() = if (shown) onReward() else onFail()

            override fun onFailed(reason: String) {
                Log.w(TAG, "Show failed: $reason")
                onFail()
            }
        })
    }
}

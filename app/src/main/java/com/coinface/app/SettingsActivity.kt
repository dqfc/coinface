package com.coinface.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.Toast

class SettingsActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_settings)
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }

        findViewById<Button>(R.id.musicButton).setOnClickListener {
            Music.setEnabled(this, !Music.isEnabled(this))
            Music.playMenu(this)
            refresh()
        }
        findViewById<Button>(R.id.watchAdButton).setOnClickListener { watchAd(1) }
        findViewById<Button>(R.id.adButton).setOnClickListener { watchAd(-Coins.AD_PRICE) }
    }

    override fun onResume() {
        super.onResume()
        refresh()
        Music.playMenu(this)
    }

    override fun onPause() {
        Music.stop()
        super.onPause()
    }

    /** Coins only change once the ad has played, so a failed ad costs nothing. */
    private fun watchAd(coins: Int) {
        val app = applicationContext
        val onFail = { Toast.makeText(app, R.string.ad_unavailable, Toast.LENGTH_SHORT).show() }
        Ads.showRewarded(this, onFail) {
            Coins.add(app, coins)
            refresh()
        }
    }

    private fun refresh() {
        Coins.showOn(this)
        findViewById<Button>(R.id.musicButton)
            .setText(if (Music.isEnabled(this)) R.string.music_on else R.string.music_off)
        findViewById<Button>(R.id.adButton).visibility =
            if (Coins.count(this) >= Coins.AD_PRICE) View.VISIBLE else View.GONE
    }
}

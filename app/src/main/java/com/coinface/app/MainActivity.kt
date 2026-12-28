package com.coinface.app

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Button
import android.widget.Toast

class MainActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_main)

        findViewById<Button>(R.id.playButton).setOnClickListener {
            startActivity(Intent(this, FlyActivity::class.java))
        }
        findViewById<Button>(R.id.badogButton).setOnClickListener {
            startActivity(Intent(this, GameActivity::class.java))
        }
        findViewById<Button>(R.id.shopButton).setOnClickListener {
            startActivity(Intent(this, ShopActivity::class.java))
        }
        findViewById<Button>(R.id.settingsButton).setOnClickListener {
            startActivity(Intent(this, SettingsActivity::class.java))
        }
        findViewById<Button>(R.id.privacyButton).setOnClickListener { openPrivacyPolicy() }
        findViewById<Button>(R.id.coinButton).setOnClickListener {
            startActivity(Intent(this, CoinActivity::class.java))
        }
    }

    override fun onResume() {
        super.onResume()
        Coins.showOn(this)
        Music.playMenu(this)
    }

    override fun onPause() {
        Music.stop()
        super.onPause()
    }

    private fun openPrivacyPolicy() {
        val url = getString(R.string.privacy_policy_url)
        try {
            startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(url)))
        } catch (e: ActivityNotFoundException) {
            Toast.makeText(this, url, Toast.LENGTH_LONG).show()
        }
    }
}

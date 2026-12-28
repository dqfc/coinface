package com.coinface.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button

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
        findViewById<Button>(R.id.privacyButton).setOnClickListener {
            startActivity(Intent(this, PrivacyActivity::class.java))
        }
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
}

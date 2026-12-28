package com.coinface.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.ImageView

/** Shows the equipped icon as large as it fits. */
class CoinActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_coin)
        findViewById<ImageView>(R.id.coinImage).setImageResource(Sprite.drawable(this))
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        Music.playMenu(this)
    }

    override fun onPause() {
        Music.stop()
        super.onPause()
    }
}

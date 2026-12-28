package com.coinface.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button

class FlyActivity : Activity() {
    private lateinit var flyView: FlyView
    private var pendingScore: Int? = null

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fly)

        flyView = findViewById(R.id.flyView)
        Ads.prepareInterstitial(this)
        flyView.onCrash = { score ->
            pendingScore = score
            Ads.onCrash(this) { showScore() }
        }

        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }

    private fun showScore() {
        val score = pendingScore ?: return
        pendingScore = null
        if (isFinishing || isDestroyed) return
        startActivity(
            Intent(this, ScoreActivity::class.java)
                .putExtra(ScoreActivity.EXTRA_SCORE, score)
        )
        finish()
    }

    override fun onResume() {
        super.onResume()
        // Back from an ad: move on even if the ad never reported that it closed.
        showScore()
        flyView.resume()
        if (!isFinishing) Music.play(this, Music.GAME)
    }

    override fun onPause() {
        flyView.pause()
        Music.stop()
        super.onPause()
    }
}

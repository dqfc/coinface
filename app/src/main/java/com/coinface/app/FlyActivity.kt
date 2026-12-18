package com.coinface.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button

class FlyActivity : Activity() {
    private lateinit var flyView: FlyView

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_fly)

        flyView = findViewById(R.id.flyView)
        flyView.onCrash = { score ->
            startActivity(
                Intent(this, ScoreActivity::class.java)
                    .putExtra(ScoreActivity.EXTRA_SCORE, score)
            )
            finish()
        }

        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }
    }

    override fun onResume() {
        super.onResume()
        flyView.resume()
    }

    override fun onPause() {
        flyView.pause()
        super.onPause()
    }
}

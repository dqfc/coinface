package com.coinface.app

import android.app.Activity
import android.content.Intent
import android.os.Bundle
import android.widget.Button
import android.widget.TextView

class ScoreActivity : Activity() {
    companion object {
        const val EXTRA_SCORE = "score"
    }

    private var score = 0

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_score)

        score = intent.getIntExtra(EXTRA_SCORE, 0)
        findViewById<TextView>(R.id.scoreText).text = score.toString()

        findViewById<Button>(R.id.shareButton).setOnClickListener { share() }
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }

        if (savedInstanceState == null) {
            window.decorView.post { share() }
        }
    }

    private fun share() {
        val send = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_TEXT, getString(R.string.share_text, score))
        }
        startActivity(Intent.createChooser(send, null))
    }
}

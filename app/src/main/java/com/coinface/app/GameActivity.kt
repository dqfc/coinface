package com.coinface.app

import android.app.Activity
import android.os.Bundle
import android.widget.Button
import android.widget.FrameLayout
import android.widget.ImageView
import kotlin.random.Random

class GameActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_game)

        val root = findViewById<FrameLayout>(R.id.gameRoot)
        val coin = findViewById<ImageView>(R.id.coinFace)
        coin.setImageResource(Sprite.drawable(this))

        coin.setOnClickListener {
            val minX = root.paddingLeft
            val minY = root.paddingTop
            val maxX = root.width - root.paddingRight - coin.width
            val maxY = root.height - root.paddingBottom - coin.height
            if (maxX > minX && maxY > minY) {
                coin.x = Random.nextInt(minX, maxX + 1).toFloat()
                coin.y = Random.nextInt(minY, maxY + 1).toFloat()
            }
        }

        findViewById<Button>(R.id.backButton).setOnClickListener {
            finish()
        }
    }

    override fun onResume() {
        super.onResume()
        Music.play(this, Music.MENU)
    }

    override fun onPause() {
        Music.stop()
        super.onPause()
    }
}

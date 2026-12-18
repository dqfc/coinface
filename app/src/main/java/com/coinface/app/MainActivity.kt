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
    }
}

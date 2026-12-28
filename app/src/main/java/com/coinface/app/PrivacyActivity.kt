package com.coinface.app

import android.app.Activity
import android.os.Bundle
import android.text.Html
import android.text.method.LinkMovementMethod
import android.widget.Button
import android.widget.TextView

/** Shows PRIVACY.md, which the build copies into the app. */
class PrivacyActivity : Activity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_privacy)
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }

        val policy = assets.open("PRIVACY.md").bufferedReader().use { it.readText() }
        findViewById<TextView>(R.id.privacyText).apply {
            text = Html.fromHtml(Markdown.toHtml(policy), Html.FROM_HTML_MODE_LEGACY)
            movementMethod = LinkMovementMethod.getInstance()
        }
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

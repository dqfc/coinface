package com.coinface.app

import android.app.Activity
import android.os.Bundle
import android.view.View
import android.widget.Button
import android.widget.ImageView
import android.widget.LinearLayout
import android.widget.TextView
import android.widget.Toast

class ShopActivity : Activity() {
    private val rows = LinkedHashMap<Icon, View>()

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContentView(R.layout.activity_shop)
        findViewById<Button>(R.id.backButton).setOnClickListener { finish() }

        val list = findViewById<LinearLayout>(R.id.iconList)
        for (icon in Icon.entries) {
            val row = layoutInflater.inflate(R.layout.item_icon, list, false)
            row.findViewById<ImageView>(R.id.iconImage).setImageResource(icon.image)
            row.findViewById<TextView>(R.id.iconName).setText(icon.label)
            if (icon.rarity != null) {
                row.findViewById<TextView>(R.id.iconRarity).apply {
                    setText(icon.rarity)
                    visibility = View.VISIBLE
                }
            }
            row.findViewById<Button>(R.id.iconButton).setOnClickListener { onTap(icon) }
            list.addView(row)
            rows[icon] = row
        }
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

    private fun onTap(icon: Icon) {
        if (Sprite.isUnlocked(this, icon)) {
            Sprite.equip(this, icon)
            refresh()
            return
        }
        val app = applicationContext
        val onFail = { Toast.makeText(app, R.string.ad_failed, Toast.LENGTH_LONG).show() }
        Ads.showRewarded(this, onFail) {
            if (Sprite.addAd(app, icon)) {
                Toast.makeText(app, app.getString(R.string.unlocked, app.getString(icon.label)), Toast.LENGTH_SHORT).show()
            }
            refresh()
        }
    }

    private fun refresh() {
        val equipped = Sprite.equipped(this)
        for ((icon, row) in rows) {
            val button = row.findViewById<Button>(R.id.iconButton)
            button.isEnabled = icon != equipped
            button.text = when {
                icon == equipped -> getString(R.string.equipped)
                Sprite.isUnlocked(this, icon) -> getString(R.string.equip)
                else -> getString(R.string.watch_ad, Sprite.adsWatched(this, icon), icon.price)
            }
        }
    }
}

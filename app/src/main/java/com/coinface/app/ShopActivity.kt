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
            row.findViewById<TextView>(R.id.iconRarity).apply {
                setText(icon.rarity)
                setTextColor(icon.color)
            }
            row.findViewById<Button>(R.id.iconButton).setOnClickListener { onTap(icon) }
            list.addView(row)
            rows[icon] = row
        }

        Ads.prepareRewarded(this)
    }

    override fun onResume() {
        super.onResume()
        refresh()
        Music.play(this, Music.MENU)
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
        val shown = Ads.showRewarded(this) {
            if (Sprite.addAd(app, icon)) {
                Toast.makeText(app, app.getString(R.string.unlocked, app.getString(icon.label)), Toast.LENGTH_SHORT).show()
            }
            refresh()
        }
        if (!shown) Toast.makeText(this, R.string.ad_not_ready, Toast.LENGTH_SHORT).show()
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

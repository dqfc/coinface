package com.coinface.app

import android.content.Context

/** The player icons, cheapest first. [price] is the number of ads to watch. Names are saved, so don't rename. */
enum class Icon(val label: Int, val image: Int, val price: Int, val rarity: Int? = null) {
    COIN(R.string.icon_coin, R.drawable.coinface, 0),
    DOOR(R.string.icon_door, R.drawable.doorface, 1),
    BRICK(R.string.icon_brick, R.drawable.brickface, 2),
    APPLE(R.string.icon_apple, R.drawable.appleface, 3),
    HAIR(R.string.icon_hair, R.drawable.hairface, 4),
    BOOK(R.string.icon_book, R.drawable.bookface, 5),
    BELARUS(R.string.icon_belarus, R.drawable.belarus, 6),
    PHONE(R.string.icon_phone, R.drawable.phone, 7),
    DOLLAR(R.string.icon_dollar, R.drawable.dollarface, 8),
    FOENEM(R.string.icon_foenem, R.drawable.foenemface, 9),
    CRAIG(R.string.icon_craig, R.drawable.craigface, 10, R.string.rarity_codly),
    CHATGPT(R.string.icon_chatgpt, R.drawable.chatgptattempt, 11),
    GOODLUCK(R.string.icon_goodluck, R.drawable.goodluckjonathan, 12),
    BADOG(R.string.icon_badog, R.drawable.mrbadog, 13),
    MICHAEL(R.string.icon_michael, R.drawable.michael, 14),
    SHELL(R.string.icon_shell, R.drawable.shellface, 15)
}

/** Remembers which icons are unlocked and which one is equipped. */
object Sprite {
    private const val PREFS = "settings"
    private const val KEY_EQUIPPED = "icon"
    private const val KEY_ADS = "ads_"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun adsWatched(context: Context, icon: Icon): Int = prefs(context).getInt(KEY_ADS + icon.name, 0)

    fun isUnlocked(context: Context, icon: Icon): Boolean = adsWatched(context, icon) >= icon.price

    /** Counts one ad towards [icon] and equips it once it is paid for. Returns true if that unlocked it. */
    fun addAd(context: Context, icon: Icon): Boolean {
        if (isUnlocked(context, icon)) return false
        prefs(context).edit().putInt(KEY_ADS + icon.name, adsWatched(context, icon) + 1).apply()
        if (!isUnlocked(context, icon)) return false
        equip(context, icon)
        return true
    }

    fun equip(context: Context, icon: Icon) {
        prefs(context).edit().putString(KEY_EQUIPPED, icon.name).apply()
    }

    fun equipped(context: Context): Icon {
        val name = prefs(context).getString(KEY_EQUIPPED, null)
        return Icon.entries.find { it.name == name && isUnlocked(context, it) } ?: Icon.COIN
    }

    fun drawable(context: Context): Int = equipped(context).image
}

package com.coinface.app

import android.content.Context

/** The player icons, cheapest first. [price] is the number of ads to watch. Names are saved, so don't rename. */
enum class Icon(val label: Int, val rarity: Int, val color: Int, val image: Int, val price: Int) {
    COIN(R.string.icon_coin, R.string.rarity_starter, 0xFF616161.toInt(), R.drawable.coinface, 0),
    DOOR(R.string.icon_door, R.string.rarity_common, 0xFF6D4C41.toInt(), R.drawable.doorface, 1),
    BRICK(R.string.icon_brick, R.string.rarity_uncommon, 0xFF2E7D32.toInt(), R.drawable.brickface, 2),
    APPLE(R.string.icon_apple, R.string.rarity_rare, 0xFF1565C0.toInt(), R.drawable.appleface, 3),
    HAIR(R.string.icon_hair, R.string.rarity_super_rare, 0xFF00838F.toInt(), R.drawable.hairface, 4),
    BOOK(R.string.icon_book, R.string.rarity_epic, 0xFF7B1FA2.toInt(), R.drawable.bookface, 5),
    BELARUS(R.string.icon_belarus, R.string.rarity_super_epic, 0xFFAD1457.toInt(), R.drawable.belarus, 6),
    PHONE(R.string.icon_phone, R.string.rarity_legendary, 0xFFBF5000.toInt(), R.drawable.phone, 7),
    DOLLAR(R.string.icon_dollar, R.string.rarity_exotic, 0xFF33691E.toInt(), R.drawable.dollarface, 8),
    FOENEM(R.string.icon_foenem, R.string.rarity_mythic, 0xFFC62828.toInt(), R.drawable.foenemface, 9),
    CRAIG(R.string.icon_craig, R.string.rarity_godly, 0xFF6A1B9A.toInt(), R.drawable.craigface, 10),
    CHATGPT(R.string.icon_chatgpt, R.string.rarity_celestial, 0xFF0277BD.toInt(), R.drawable.chatgptattempt, 11),
    GOODLUCK(R.string.icon_goodluck, R.string.rarity_cosmic, 0xFF283593.toInt(), R.drawable.goodluckjonathan, 12),
    BADOG(R.string.icon_badog, R.string.rarity_eternal, 0xFF00695C.toInt(), R.drawable.mrbadog, 13),
    MICHAEL(R.string.icon_michael, R.string.rarity_secret, 0xFF8D6E00.toInt(), R.drawable.michael, 14),
    SHELL(R.string.icon_shell, R.string.rarity_impossible, 0xFFB71C1C.toInt(), R.drawable.shellface, 15)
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

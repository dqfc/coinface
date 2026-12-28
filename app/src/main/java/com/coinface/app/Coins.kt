package com.coinface.app

import android.app.Activity
import android.content.Context
import android.widget.TextView

/** One coin per ad watched in the settings. The AD button there costs [AD_PRICE]. */
object Coins {
    const val AD_PRICE = 10
    private const val PREFS = "settings"
    private const val KEY_COINS = "coins"

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun count(context: Context): Int = prefs(context).getInt(KEY_COINS, 0)

    fun add(context: Context, amount: Int) {
        prefs(context).edit().putInt(KEY_COINS, maxOf(0, count(context) + amount)).apply()
    }

    /** Updates the counter on a screen that includes the coins layout. */
    fun showOn(activity: Activity) {
        activity.findViewById<TextView>(R.id.coinCount).text = count(activity).toString()
    }
}

package com.coinface.app

import android.content.Context

object Sprite {
    private const val PREFS = "settings"
    private const val KEY_DOOR_FACE = "door_face"

    fun isDoorFace(context: Context): Boolean =
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE).getBoolean(KEY_DOOR_FACE, false)

    fun setDoorFace(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)
            .edit().putBoolean(KEY_DOOR_FACE, enabled).apply()
    }

    fun drawable(context: Context): Int =
        if (isDoorFace(context)) R.drawable.doorface else R.drawable.coinface
}

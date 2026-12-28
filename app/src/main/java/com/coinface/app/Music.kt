package com.coinface.app

import android.content.Context
import android.media.AudioTrack
import android.media.MediaPlayer
import android.os.Handler
import android.os.Looper
import android.util.Log
import kotlin.concurrent.thread

/** Background music, which picks up where it stopped. Call from the main thread. */
object Music {
    private const val PREFS = "settings"
    private const val KEY_ENABLED = "music"
    private const val VOLUME = 0.5f

    // menu.ogg repeats every 10 seconds at 44.1 kHz. The file runs slightly longer, so its end is never heard.
    private const val MENU_FRAMES = 441_000
    private val gameTracks = intArrayOf(R.raw.bgm1, R.raw.bgm2, R.raw.bgm3)

    private val main = Handler(Looper.getMainLooper())

    private var menu: AudioTrack? = null
    private var menuLoading = false
    private var menuWanted = false

    private var game: MediaPlayer? = null
    private var gameTrack = 0
    private var gamePosition = 0

    private fun prefs(context: Context) = context.getSharedPreferences(PREFS, Context.MODE_PRIVATE)

    fun isEnabled(context: Context): Boolean = prefs(context).getBoolean(KEY_ENABLED, true)

    /** Turning music off stops it. Turning it on plays nothing until the next play call. */
    fun setEnabled(context: Context, enabled: Boolean) {
        prefs(context).edit().putBoolean(KEY_ENABLED, enabled).apply()
        if (!enabled) stop()
    }

    fun playMenu(context: Context) {
        stop()
        if (!isEnabled(context)) return
        menuWanted = true
        val ready = menu
        if (ready != null) {
            ready.play()
            return
        }
        if (menuLoading) return
        menuLoading = true
        val app = context.applicationContext
        thread(name = "menu-music") {
            val loaded = try {
                LoopTrack.load(app, R.raw.menu, MENU_FRAMES)
            } catch (e: Exception) {
                Log.w("Music", "Could not load the menu music", e)
                null
            }
            main.post {
                menuLoading = false
                menu = loaded
                loaded?.setVolume(VOLUME)
                if (menuWanted) loaded?.play()
            }
        }
    }

    fun playGame(context: Context) {
        stop()
        if (!isEnabled(context)) return
        val app = context.applicationContext
        val next = MediaPlayer.create(app, gameTracks[gameTrack]) ?: return
        game = next
        next.setVolume(VOLUME, VOLUME)
        next.setOnCompletionListener {
            stop()
            gameTrack = (gameTrack + 1) % gameTracks.size
            gamePosition = 0
            playGame(app)
        }
        next.seekTo(gamePosition)
        next.start()
    }

    fun stop() {
        menuWanted = false
        menu?.pause()
        game?.let {
            gamePosition = it.currentPosition
            it.release()
        }
        game = null
    }
}

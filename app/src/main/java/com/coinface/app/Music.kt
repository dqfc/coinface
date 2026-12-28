package com.coinface.app

import android.content.Context
import android.media.MediaPlayer

/** Background music. Each playlist loops and picks up where it stopped. Call from the main thread. */
object Music {
    class Playlist(vararg val tracks: Int) {
        var track = 0
        var position = 0
    }

    val MENU = Playlist(R.raw.menu)
    val GAME = Playlist(R.raw.bgm1, R.raw.bgm2, R.raw.bgm3)

    private const val VOLUME = 0.5f

    private var player: MediaPlayer? = null
    private var playing: Playlist? = null

    fun play(context: Context, playlist: Playlist) {
        if (playing === playlist) return
        stop()
        val app = context.applicationContext
        val next = MediaPlayer.create(app, playlist.tracks[playlist.track]) ?: return
        player = next
        playing = playlist
        next.setVolume(VOLUME, VOLUME)
        next.isLooping = playlist.tracks.size == 1
        next.setOnCompletionListener {
            stop()
            playlist.track = (playlist.track + 1) % playlist.tracks.size
            playlist.position = 0
            play(app, playlist)
        }
        next.seekTo(playlist.position)
        next.start()
    }

    fun stop() {
        val current = player ?: return
        playing?.position = current.currentPosition
        player = null
        playing = null
        current.release()
    }
}

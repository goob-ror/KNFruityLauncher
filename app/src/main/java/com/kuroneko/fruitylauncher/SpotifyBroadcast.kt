package com.kuroneko.fruitylauncher

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.media.AudioManager
import android.os.SystemClock
import android.view.KeyEvent
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.core.content.ContextCompat

/**
 * The song without notification access: Spotify announces it to other apps when the user turns on
 * "Device Broadcast Status" in Spotify's settings. There's no cover art this way. Any app could send
 * the same message, so it's only ever shown as text.
 */
object SpotifyBroadcast {
    private const val SONG = "com.spotify.music.metadatachanged"
    private const val STATE = "com.spotify.music.playbackstatechanged"

    /** Last song heard since KN started, or null. */
    var song by mutableStateOf<Song?>(null); private set
    private var started = false

    /** Listens for as long as KN runs, so the song is known when home is opened. */
    fun start(app: Context) {
        if (started) return
        started = true
        val filter = IntentFilter().apply { addAction(SONG); addAction(STATE) }
        ContextCompat.registerReceiver(app, object : BroadcastReceiver() {
            override fun onReceive(context: Context, intent: Intent) = try {
                hear(context, intent)
            } catch (e: RuntimeException) {
                // Broken extras from some other app.
            }
        }, filter, ContextCompat.RECEIVER_EXPORTED)
    }

    private fun hear(ctx: Context, i: Intent) {
        Prefs(ctx).spotifyHeard = true
        val now = SystemClock.elapsedRealtime()
        val old = song
        val title = i.getStringExtra("track")?.take(200) ?: old?.title.orEmpty()
        if (title.isBlank()) return
        val changed = title != old?.title
        val playing = if (i.hasExtra("playing")) i.getBooleanExtra("playing", false) else old?.playing ?: true
        song = Song(
            title = title,
            artist = i.getStringExtra("artist")?.take(200) ?: if (changed) "" else old?.artist.orEmpty(),
            art = null,
            playing = playing,
            length = if (i.hasExtra("length")) songLengthMs(i.getIntExtra("length", 0)) else if (changed) 0 else old?.length ?: 0,
            reported = when {
                i.hasExtra("playbackPosition") -> i.getIntExtra("playbackPosition", 0).toLong()
                changed || old == null -> 0
                else -> old.position(now)
            },
            reportedAt = now,
            speed = 1f,
        )
    }

    /** Same as pressing the button on a headset: it goes to the app that played last. */
    fun press(ctx: Context, key: Int) {
        val audio = ctx.getSystemService(AudioManager::class.java)
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_DOWN, key))
        audio.dispatchMediaKeyEvent(KeyEvent(KeyEvent.ACTION_UP, key))
    }
}

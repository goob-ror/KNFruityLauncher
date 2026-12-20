package com.kuroneko.fruitylauncher

import android.content.ComponentName
import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.net.Uri
import android.os.Handler
import android.os.Looper
import android.os.SystemClock
import android.provider.Settings
import android.service.notification.NotificationListenerService
import androidx.compose.ui.graphics.ImageBitmap
import androidx.compose.ui.graphics.asImageBitmap
import androidx.core.app.NotificationManagerCompat

/**
 * Android only tells an app what's playing if it has notification access, and that needs a listener
 * service. KN doesn't want the notifications themselves, so this disconnects as soon as it's
 * connected: the access stays on, but no notification is ever delivered to KN.
 */
class NowPlayingService : NotificationListenerService() {
    override fun onListenerConnected() = requestUnbind()
}

class Song(
    val title: String,
    val artist: String,
    val art: ImageBitmap?,
    val playing: Boolean,
    val length: Long,
    private val reported: Long,
    private val reportedAt: Long,
    private val speed: Float,
) {
    /** 0..1, or null when Spotify doesn't say how long the song is. */
    fun progress(now: Long = SystemClock.elapsedRealtime()): Float? =
        if (length <= 0) null
        else position(now).toFloat() / length

    fun position(now: Long): Long = songPosition(reported, reportedAt, now, speed, playing, length)
}

object Spotify {
    const val PACKAGE = "com.spotify.music"

    fun installed(ctx: Context) = ctx.packageManager.getLaunchIntentForPackage(PACKAGE) != null

    fun hasAccess(ctx: Context) = ctx.packageName in NotificationManagerCompat.getEnabledListenerPackages(ctx)

    fun open(ctx: Context) {
        ctx.packageManager.getLaunchIntentForPackage(PACKAGE)?.let { Apps.start(ctx, it) } ?: install(ctx)
    }

    fun install(ctx: Context) = Apps.startFirst(
        ctx,
        Intent(Intent.ACTION_VIEW, Uri.parse("market://details?id=$PACKAGE")),
        Intent(Intent.ACTION_VIEW, Uri.parse("https://play.google.com/store/apps/details?id=$PACKAGE")),
    )

    fun askAccess(ctx: Context) {
        val page = Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)
        if (android.os.Build.VERSION.SDK_INT >= 30) {
            val own = Intent(Settings.ACTION_NOTIFICATION_LISTENER_DETAIL_SETTINGS).putExtra(
                Settings.EXTRA_NOTIFICATION_LISTENER_COMPONENT_NAME, listener(ctx).flattenToString(),
            )
            Apps.startFirst(ctx, own, page)
        } else Apps.startFirst(ctx, page)
    }

    fun listener(ctx: Context) = ComponentName(ctx, NowPlayingService::class.java)
}

/** Follows Spotify's media session while the widget is on screen. Create, [start], then [stop]. */
class SpotifyWatcher(private val ctx: Context, private val onSong: (Song?) -> Unit) {
    private val manager = ctx.getSystemService(MediaSessionManager::class.java)
    private val main = Handler(Looper.getMainLooper())
    private var controller: MediaController? = null

    private val sessions = MediaSessionManager.OnActiveSessionsChangedListener { attach(it) }
    private val callback = object : MediaController.Callback() {
        override fun onMetadataChanged(metadata: MediaMetadata?) = publish()
        override fun onPlaybackStateChanged(state: PlaybackState?) = publish()
        override fun onSessionDestroyed() = attach(null)
    }

    fun start() {
        try {
            manager.addOnActiveSessionsChangedListener(sessions, Spotify.listener(ctx), main)
            attach(manager.getActiveSessions(Spotify.listener(ctx)))
        } catch (e: SecurityException) {
            onSong(null) // access was turned off
        }
    }

    fun stop() {
        manager.removeOnActiveSessionsChangedListener(sessions)
        controller?.unregisterCallback(callback)
        controller = null
    }

    private fun attach(list: List<MediaController>?) {
        controller?.unregisterCallback(callback)
        controller = list?.firstOrNull { it.packageName == Spotify.PACKAGE }
        controller?.registerCallback(callback, main)
        publish()
    }

    private fun publish() {
        val meta = controller?.metadata
        val title = meta?.getString(MediaMetadata.METADATA_KEY_TITLE).orEmpty()
        if (meta == null || title.isBlank()) { onSong(null); return }
        val state = controller?.playbackState
        onSong(
            Song(
                title = title,
                artist = meta.getString(MediaMetadata.METADATA_KEY_ARTIST).orEmpty(),
                art = (meta.getBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART)
                    ?: meta.getBitmap(MediaMetadata.METADATA_KEY_ART))?.asImageBitmap(),
                playing = state?.state == PlaybackState.STATE_PLAYING,
                length = meta.getLong(MediaMetadata.METADATA_KEY_DURATION),
                reported = state?.position ?: 0L,
                reportedAt = state?.lastPositionUpdateTime ?: 0L,
                speed = state?.playbackSpeed ?: 1f,
            ),
        )
    }

    fun togglePlay() {
        val c = controller ?: return
        if (c.playbackState?.state == PlaybackState.STATE_PLAYING) c.transportControls.pause()
        else c.transportControls.play()
    }

    fun previous() { controller?.transportControls?.skipToPrevious() }
    fun next() { controller?.transportControls?.skipToNext() }
}

package com.imtrinity94.pitch.data

import android.content.ComponentName
import android.content.Context
import android.media.MediaMetadata
import android.media.session.MediaController
import android.media.session.MediaSessionManager
import android.media.session.PlaybackState
import android.os.Handler
import android.os.Looper
import android.os.Process
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow

/** [owner] is the app that plays, as [AppItem.owner]. */
data class Playing(val owner: String, val title: String, val on: Boolean)

/** Follows whatever plays on the phone, in any app. Android allows this to apps with notification access. */
object Player {
    private const val KEEP_PAUSED = 30 * 60_000L
    private val state = MutableStateFlow<Playing?>(null)
    val now: StateFlow<Playing?> = state

    private val main = Handler(Looper.getMainLooper())
    private var manager: MediaSessionManager? = null
    private var apps: Apps? = null
    private var sessions: List<MediaController> = emptyList()
    private var current: MediaController? = null
    private var lastOn = 0L

    private val follow = object : MediaController.Callback() {
        override fun onPlaybackStateChanged(s: PlaybackState?) = refresh()
        override fun onMetadataChanged(m: MediaMetadata?) = refresh()
        override fun onSessionDestroyed() = refresh()
    }
    private val changed = MediaSessionManager.OnActiveSessionsChangedListener { take(it.orEmpty()) }

    fun start(c: Context) = main.post {
        runCatching {
            stopNow()
            apps = Apps(c.applicationContext)
            val me = ComponentName(c, NoteService::class.java)
            manager = c.getSystemService(MediaSessionManager::class.java).also {
                it.addOnActiveSessionsChangedListener(changed, me, main)
                take(it.getActiveSessions(me))
            }
        }
    }
    fun stop() = main.post { stopNow() }
    private fun stopNow() {
        runCatching { manager?.removeOnActiveSessionsChangedListener(changed) }
        manager = null; take(emptyList())
    }

    private fun take(l: List<MediaController>) {
        sessions.forEach { s -> runCatching { s.unregisterCallback(follow) } }
        sessions = l
        l.forEach { s -> runCatching { s.registerCallback(follow, main) } }
        refresh()
    }

    private fun on(c: MediaController) = c.playbackState?.state.let { it == PlaybackState.STATE_PLAYING || it == PlaybackState.STATE_BUFFERING }

    /** Keeps showing a paused player for half an hour, so it can be started again from home. */
    fun refresh() {
        val time = System.currentTimeMillis()
        val live = sessions.firstOrNull(::on)
        if (live != null) { current = live; lastOn = time }
        val c = current?.takeIf { x -> sessions.any { it.sessionToken == x.sessionToken } && time - lastOn < KEEP_PAUSED }
        current = c
        val a = apps
        state.value = if (c == null || a == null) null else {
            val m = c.metadata
            val title = (m?.getText(MediaMetadata.METADATA_KEY_TITLE) ?: m?.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE))?.toString().orEmpty()
            val who = m?.getText(MediaMetadata.METADATA_KEY_ARTIST)?.toString().orEmpty()
            Playing(a.ownerOf(c.packageName, Process.myUserHandle()), listOf(title, who).filter { it.isNotBlank() }.joinToString(", "), on(c))
        }
    }

    fun toggle() { current?.let { if (on(it)) it.transportControls.pause() else it.transportControls.play() } }
    fun next() { current?.transportControls?.skipToNext() }
}

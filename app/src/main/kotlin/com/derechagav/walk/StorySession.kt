package com.derechagav.walk

import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.view.KeyEvent
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.content.IntentCompat
import com.derechagav.R
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.Playback
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.portraitArt
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch
import kotlin.math.abs

/**
 * The walk's media session, which shows the story playing on the lock screen and in Android's
 * media controls, and takes their buttons and earbud and headphone buttons. It shows what's in
 * [playback], and calls [onChange] when the story, or whether it's playing, changes. It has
 * play, pause, Previous and Next, which work as in the full player, and a progress bar to drag.
 * Ending a walk asks first, in the app, so it isn't here. It calls [onUserInteraction] when you
 * press any of them.
 */
class StorySession(
    private val context: Context,
    private val playback: Playback,
    private val onChange: () -> Unit = {},
    private val onUserInteraction: () -> Unit = {},
) {
    private val session = MediaSession(context, "walk")
    private val scope = MainScope()

    /** What Android's media controls show of the story and its buttons. */
    var state: PlaybackState = PlaybackState.Builder().build()
        private set

    /** The street, the app's name, the length and the portrait Android's media controls show, once a story plays. */
    var metadata: MediaMetadata? = null
        private set

    /** Ties the walk's notification to this session. */
    val token: MediaSession.Token get() = session.sessionToken

    /** The same controls as the full player's, so Previous works the same way. */
    private val controls = PlayerControls(
        onPlayPause = playback::playPause,
        onPrevious = playback::previous,
        onNext = playback::next,
        onSeek = playback::seekTo,
    )

    internal val callback = object : MediaSession.Callback() {
        override fun onPlay() {
            onUserInteraction()
            if (playback.nowPlaying?.playing == false) playback.playPause()
        }

        override fun onPause() {
            onUserInteraction()
            playback.pause()
        }

        override fun onSkipToNext() {
            onUserInteraction()
            controls.pressNext(playback.nowPlaying ?: return)
        }

        override fun onSkipToPrevious() {
            onUserInteraction()
            controls.pressPrevious(playback.nowPlaying ?: return)
        }

        override fun onSeekTo(millis: Long) {
            onUserInteraction()
            val length = playback.nowPlaying?.story?.recording?.millis ?: return
            playback.seekTo(millis.toFloat() / length)
        }

        // Earbuds and headphones send play and pause, next and previous. Android's own handling
        // of a single button waits to see if it's pressed twice, so the buttons are handled here.
        override fun onMediaButtonEvent(intent: Intent): Boolean {
            val event = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                ?: return false
            val press = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> if (press) {
                    onUserInteraction()
                    playback.playPause()
                }
                KeyEvent.KEYCODE_MEDIA_PLAY -> if (press) onPlay()
                KeyEvent.KEYCODE_MEDIA_PAUSE -> if (press) onPause()
                KeyEvent.KEYCODE_MEDIA_NEXT -> if (press) onSkipToNext()
                KeyEvent.KEYCODE_MEDIA_PREVIOUS -> if (press) onSkipToPrevious()
                else -> return false
            }
            return true
        }
    }

    // Compose tells snapshotFlow about changes made outside a screen only once something sends
    // apply notifications, as its screens do. With the phone locked there may be no screen, so
    // the session sends them itself.
    private var sending = false
    private val writes = Snapshot.registerGlobalWriteObserver {
        if (!sending) {
            sending = true
            scope.launch {
                sending = false
                Snapshot.sendApplyNotifications()
            }
        }
    }

    init {
        session.setCallback(callback)
        session.setSessionActivity(openAppIntent(context))
        session.isActive = true
        scope.launch { snapshotFlow { playback.nowPlaying }.collect(::show) }
    }

    private fun show(nowPlaying: NowPlaying?) {
        val wasPlaying = state.state == PlaybackState.STATE_PLAYING
        val shown = metadata?.getString(MediaMetadata.METADATA_KEY_MEDIA_ID)
        val next = stateOf(nowPlaying)
        if (differs(next)) {
            state = next
            session.setPlaybackState(state)
        }
        if (nowPlaying?.story?.id?.toString() != shown) {
            metadata = nowPlaying?.let(::metadataOf)
            session.setMetadata(metadata)
        }
        val playing = nowPlaying?.playing == true
        if (playing != wasPlaying || nowPlaying?.story?.id?.toString() != shown) onChange()
    }

    /**
     * Whether [next] shows something other than [state] does. Android moves the progress bar on by
     * itself from the last state it was told, so telling it every time the player says how far in
     * it is would jump the bar back each time, in jerks. It's told again only when the story
     * starts, pauses, plays on or moves, or has drifted from where Android would have it.
     */
    private fun differs(next: PlaybackState): Boolean {
        if (next.state != state.state || next.actions != state.actions) return true
        val elapsed = next.lastPositionUpdateTime - state.lastPositionUpdateTime
        val expected = state.position + (elapsed * state.playbackSpeed).toLong()
        return abs(next.position - expected) > DRIFT_MILLIS
    }

    private fun stateOf(nowPlaying: NowPlaying?): PlaybackState {
        val builder = PlaybackState.Builder()
        if (nowPlaying == null) return builder.build()
        val playing = nowPlaying.playing
        return builder
            .setState(
                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                nowPlaying.elapsedMillis,
                if (playing) 1f else 0f,
            )
            .setActions(
                PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE or
                    PlaybackState.ACTION_SEEK_TO or PlaybackState.ACTION_SKIP_TO_PREVIOUS or PlaybackState.ACTION_SKIP_TO_NEXT,
            )
            .build()
    }

    private fun metadataOf(nowPlaying: NowPlaying): MediaMetadata = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, nowPlaying.story.id.toString())
        .putString(MediaMetadata.METADATA_KEY_TITLE, nowPlaying.street)
        // Phones fill an empty second line with "Unknown", so it names the app.
        .putString(MediaMetadata.METADATA_KEY_ARTIST, context.getString(R.string.app_name))
        .putLong(MediaMetadata.METADATA_KEY_DURATION, nowPlaying.durationSeconds * 1000L)
        .putBitmap(MediaMetadata.METADATA_KEY_ART, portraitArt(context, nowPlaying.story))
        .build()

    /** Takes the story off the lock screen, once the walk ends. */
    fun release() {
        writes.dispose()
        scope.cancel()
        session.release()
    }

    private companion object {
        /** How far the story can drift from where Android has the progress bar before it's told, in milliseconds. */
        const val DRIFT_MILLIS = 500L
    }
}

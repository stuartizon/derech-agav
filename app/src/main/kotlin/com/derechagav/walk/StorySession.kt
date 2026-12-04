package com.derechagav.walk

import android.content.Context
import android.content.Intent
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Bundle
import android.view.KeyEvent
import androidx.compose.runtime.snapshotFlow
import androidx.compose.runtime.snapshots.Snapshot
import androidx.core.content.IntentCompat
import com.derechagav.R
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.Playback
import com.derechagav.stories.portraitArt
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * The walk's media session, which shows the story playing on the lock screen and in Android's
 * media controls, and takes their buttons and earbud and headphone buttons. It shows what's in
 * [playback], and calls [onChange] when the story, or whether it's playing, changes. End walk
 * calls [onEndWalk].
 */
class StorySession(
    private val context: Context,
    private val playback: Playback,
    private val onEndWalk: () -> Unit,
    private val onChange: () -> Unit = {},
) {
    private val session = MediaSession(context, "walk")
    private val scope = MainScope()

    /** What Android's media controls show of the story and its buttons. */
    var state: PlaybackState = PlaybackState.Builder().build()
        private set

    /** The person, street, length and portrait Android's media controls show, once a story plays. */
    var metadata: MediaMetadata? = null
        private set

    /** Ties the walk's notification to this session. */
    val token: MediaSession.Token get() = session.sessionToken

    internal val callback = object : MediaSession.Callback() {
        override fun onPlay() {
            if (playback.nowPlaying?.playing == false) playback.playPause()
        }

        override fun onPause() = playback.pause()

        override fun onCustomAction(action: String, extras: Bundle?) {
            when (action) {
                ACTION_BACK -> playback.skipBack()
                ACTION_FORWARD -> playback.skipForward()
                ACTION_END_WALK -> onEndWalk()
            }
        }

        // Earbuds and headphones have one button, which plays and pauses. Android's own handling
        // of it waits to see if it's pressed twice, so it's handled here.
        override fun onMediaButtonEvent(intent: Intent): Boolean {
            val event = IntentCompat.getParcelableExtra(intent, Intent.EXTRA_KEY_EVENT, KeyEvent::class.java)
                ?: return false
            val press = event.action == KeyEvent.ACTION_DOWN && event.repeatCount == 0
            when (event.keyCode) {
                KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE, KeyEvent.KEYCODE_HEADSETHOOK -> if (press) playback.playPause()
                KeyEvent.KEYCODE_MEDIA_PLAY -> if (press) onPlay()
                KeyEvent.KEYCODE_MEDIA_PAUSE -> if (press) onPause()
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
        state = stateOf(nowPlaying)
        session.setPlaybackState(state)
        if (nowPlaying?.story?.entry != shown) {
            metadata = nowPlaying?.let(::metadataOf)
            session.setMetadata(metadata)
        }
        val playing = nowPlaying?.playing == true
        if (playing && !wasPlaying) playSilence()
        if (playing != wasPlaying || nowPlaying?.story?.entry != shown) onChange()
    }

    private fun stateOf(nowPlaying: NowPlaying?): PlaybackState {
        val builder = PlaybackState.Builder()
        if (nowPlaying == null) return builder.build()
        val playing = nowPlaying.playing
        return builder
            .setState(
                if (playing) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED,
                nowPlaying.elapsedSeconds * 1000L,
                if (playing) 1f else 0f,
            )
            .setActions(PlaybackState.ACTION_PLAY or PlaybackState.ACTION_PAUSE or PlaybackState.ACTION_PLAY_PAUSE)
            // Android 13 and later show these beside play/pause, as there's no previous or next.
            .addCustomAction(ACTION_BACK, context.getString(R.string.player_back_10), R.drawable.ic_replay_10)
            .addCustomAction(ACTION_FORWARD, context.getString(R.string.player_forward_10), R.drawable.ic_forward_10)
            .addCustomAction(ACTION_END_WALK, context.getString(R.string.walk_end), R.drawable.ic_stop)
            .build()
    }

    private fun metadataOf(nowPlaying: NowPlaying): MediaMetadata = MediaMetadata.Builder()
        .putString(MediaMetadata.METADATA_KEY_MEDIA_ID, nowPlaying.story.entry)
        .putString(MediaMetadata.METADATA_KEY_TITLE, nowPlaying.story.person)
        .putString(MediaMetadata.METADATA_KEY_ARTIST, nowPlaying.street)
        .putLong(MediaMetadata.METADATA_KEY_DURATION, nowPlaying.durationSeconds * 1000L)
        .putBitmap(MediaMetadata.METADATA_KEY_ART, portraitArt(context, nowPlaying.story.person))
        .build()

    /** Takes the story off the lock screen, once the walk ends. */
    fun release() {
        writes.dispose()
        scope.cancel()
        session.release()
    }

    companion object {
        const val ACTION_BACK = "com.derechagav.walk.BACK"
        const val ACTION_FORWARD = "com.derechagav.walk.FORWARD"
        const val ACTION_END_WALK = "com.derechagav.walk.END_WALK"
    }
}

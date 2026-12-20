package com.derechagav.stories

import android.content.Context
import android.os.Handler
import android.os.Looper
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.exoplayer.ExoPlayer

/**
 * Plays the stories' recordings, downloaded to the phone, with Media3's ExoPlayer. A recording
 * that can't play ends the story, so the walk carries on to the next one. The app keeps one for
 * as long as its process runs, made on first use, so stories carry on during a walk with the
 * screen off.
 */
class RecordingPlayer(context: Context) : Narrator {

    private val context = context.applicationContext
    private val main = Handler(Looper.getMainLooper())

    // Each play() starts a new generation, so callbacks for what played before are dropped.
    private var generation = 0
    private var onPosition: (Long) -> Unit = {}
    private var onDone: () -> Unit = {}

    private val player: ExoPlayer by lazy {
        val speech = AudioAttributes.Builder()
            .setUsage(C.USAGE_MEDIA)
            .setContentType(C.AUDIO_CONTENT_TYPE_SPEECH)
            .build()
        ExoPlayer.Builder(context)
            // It doesn't pause itself for other sounds: the walk's own controls and media
            // session pause it.
            .setAudioAttributes(speech, false)
            // Keeps the phone awake enough to play on with the screen off.
            .setWakeMode(C.WAKE_MODE_LOCAL)
            .build()
            .also { it.addListener(listener) }
    }

    private val listener = object : Player.Listener {
        override fun onPlaybackStateChanged(state: Int) {
            if (state == Player.STATE_ENDED) finish()
        }

        override fun onPlayerError(error: PlaybackException) = finish()
    }

    private val tick = object : Runnable {
        override fun run() {
            onPosition(player.currentPosition)
            main.postDelayed(this, TICK_MILLIS)
        }
    }

    override fun speak(
        story: Story,
        fromMillis: Long,
        onPosition: (Long) -> Unit,
        onPaused: () -> Unit,
        onDone: () -> Unit,
    ) {
        generation++
        this.onPosition = onPosition
        this.onDone = onDone
        player.setMediaItem(MediaItem.fromUri(story.recording.uri), fromMillis)
        player.prepare()
        player.play()
        main.removeCallbacks(tick)
        main.post(tick)
    }

    override fun stop() {
        generation++
        main.removeCallbacks(tick)
        player.stop()
    }

    /** Stops ticking and says it's done, once, if nothing else has played since. */
    private fun finish() {
        val playing = generation
        main.removeCallbacks(tick)
        main.post { if (playing == generation) onDone() }
    }

    private companion object {
        /** How often it says how far in it is, in milliseconds. */
        const val TICK_MILLIS = 250L
    }
}

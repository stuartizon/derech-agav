package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt
import kotlin.math.roundToLong

/** Tells stories aloud by playing their recordings. */
interface Narrator {
    /**
     * Stops anything it's playing and plays the [story]'s recording from [fromMillis]. It calls
     * [onPosition] with how far in it is, in milliseconds, as it goes, and [onDone] when it
     * reaches the end or can't play, but neither once it's been stopped or asked to play
     * something else.
     */
    fun speak(story: Story, fromMillis: Long, onPosition: (Long) -> Unit, onDone: () -> Unit)

    /** Stops playing. */
    fun stop()
}

/**
 * The story in the player: the [story], the name of the [street] it's playing for, whether it's
 * [playing], how far through it is from 0 to 1, and whether it has [finished]. [streetName] is
 * the street's Hebrew name, which tells it apart from others where its English name might not.
 */
data class NowPlaying(
    val story: Story,
    val street: String,
    val playing: Boolean,
    val progress: Float,
    val finished: Boolean = false,
    val streetName: String = street,
) {
    /** How long the story's recording is, in seconds. */
    val durationSeconds: Int get() = story.recording.seconds.roundToInt()

    /** How far into the story's recording it is, in milliseconds. */
    val elapsedMillis: Long get() = (progress * story.recording.millis).roundToLong()

    /** How far into the story's recording it is, in whole seconds. */
    val elapsedSeconds: Int get() = (elapsedMillis / 1000).toInt()
}

/** How far back and forward 10 seconds go, in milliseconds. */
private const val SKIP_MILLIS = 10_000L

/**
 * Plays the story of each street you walk onto during a walk, through a [narrator].
 * Each story's text opens by saying the street and who it's named after, so someone listening
 * with headphones knows who it's about.
 *
 * A story plays at once if nothing else is playing. A new street mid-story waits for the story to
 * finish, and then the story of the latest street you've walked onto plays. Each story plays only
 * once, so walking back down a street, or along another named after the same person, doesn't
 * repeat it.
 *
 * It has no screen of its own: the mini player and the full player both show its [nowPlaying]
 * and call it from their buttons.
 */
class Playback(private val narrator: Narrator) {

    /** What's in the player, or null before the first story. */
    var nowPlaying: NowPlaying? by mutableStateOf(null)
        private set

    /**
     * The Hebrew names of the streets whose stories have started since it was made, in order,
     * once each time one starts.
     */
    var started: List<String> by mutableStateOf(emptyList())
        private set

    /** Called with the Hebrew name of each street as its story starts. */
    var onStart: (streetName: String) -> Unit = {}

    private val played = mutableSetOf<String>()
    private var next: NowPlaying? = null
    /** How far into the story's recording it is, in milliseconds. */
    private var position = 0L

    /**
     * Tells the player you're on the street named [street], with the Hebrew name [streetName],
     * whose story is [story], if any.
     */
    fun onStreet(story: Story?, street: String, streetName: String = street) {
        if (story == null || story.entry in played) return
        val current = nowPlaying
        if (current == null || current.finished) {
            start(story, street, streetName)
        } else {
            next = NowPlaying(story, street, playing = true, progress = 0f, streetName = streetName)
        }
    }

    /**
     * Plays the story of the street named [street], with the Hebrew name [streetName], now, in
     * place of whatever's playing, even if it has played before.
     */
    fun play(story: Story, street: String, streetName: String = street) = start(story, street, streetName)

    /** Pauses the story, plays it on from where it paused, or plays it again once finished. */
    fun playPause() {
        val current = nowPlaying ?: return
        when {
            current.playing -> {
                narrator.stop()
                nowPlaying = current.copy(playing = false)
            }
            current.finished -> start(current.story, current.street, current.streetName)
            else -> {
                nowPlaying = current.copy(playing = true)
                speak(current.story, fromMillis = position)
            }
        }
    }

    /** Pauses the story, if it's playing. */
    fun pause() {
        val current = nowPlaying ?: return
        if (!current.playing) return
        narrator.stop()
        nowPlaying = current.copy(playing = false)
    }

    /** Stops the story and empties the player, forgetting any story waiting to play after it. */
    fun stop() {
        next = null
        if (nowPlaying?.playing == true) narrator.stop()
        nowPlaying = null
        position = 0
    }

    /** Goes back 10 seconds, or to the start. */
    fun skipBack() = skipTo(position - SKIP_MILLIS)

    /** Goes forward 10 seconds, or finishes the story. */
    fun skipForward() = skipTo(position + SKIP_MILLIS)

    /**
     * Moves to [progress], from 0 to 1, through the story, or finishes it at 1. Playing, it plays
     * on from there; paused, or finished, it waits there.
     */
    fun seekTo(progress: Float) {
        val length = nowPlaying?.story?.recording?.millis ?: return
        skipTo((progress.coerceIn(0f, 1f) * length).toLong())
    }

    /**
     * Moves to [millis] into the story's recording. Playing, it plays on from there; paused, or
     * finished, it waits there.
     */
    private fun skipTo(millis: Long) {
        val current = nowPlaying ?: return
        val length = current.story.recording.millis
        if (millis >= length) {
            narrator.stop()
            onDone()
            return
        }
        position = millis.coerceAtLeast(0)
        nowPlaying = current.copy(progress = position.toFloat() / length, finished = false)
        if (current.playing) speak(current.story, fromMillis = position)
    }

    private fun start(story: Story, street: String, streetName: String) {
        played += story.entry
        started = started + streetName
        onStart(streetName)
        position = 0
        nowPlaying = NowPlaying(story, street, playing = true, progress = 0f, streetName = streetName)
        speak(story, fromMillis = 0)
    }

    private fun speak(story: Story, fromMillis: Long) {
        narrator.speak(
            story = story,
            fromMillis = fromMillis,
            onPosition = { millis ->
                position = millis
                nowPlaying = nowPlaying?.copy(progress = millis.toFloat() / story.recording.millis)
            },
            onDone = ::onDone,
        )
    }

    private fun onDone() {
        val following = next
        next = null
        if (following != null && following.story.entry !in played) {
            start(following.story, following.street, following.streetName)
        } else {
            position = nowPlaying?.story?.recording?.millis ?: 0
            nowPlaying = nowPlaying?.copy(playing = false, progress = 1f, finished = true)
        }
    }
}

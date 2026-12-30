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
     * [onPosition] with how far in it is, in milliseconds, as it goes, [onPaused] when it pauses
     * because another app, such as a music app, has started playing, and [onDone] when it
     * reaches the end or can't play, but none of them once it's been stopped or asked to play
     * something else.
     */
    fun speak(
        story: Story,
        fromMillis: Long,
        onPosition: (Long) -> Unit,
        onPaused: () -> Unit,
        onDone: () -> Unit,
    )

    /** Stops playing. */
    fun stop()
}

/**
 * The story in the player: the [story], the name of the [street] it's playing for, whether it's
 * [playing], how far through it is from 0 to 1, and whether it has [finished]. [streetId] is
 * the street's ID, which tells it apart from others where its name might not.
 * It's at [playingAt] in [walkStories], the walk's stories in the order you first walked onto
 * their streets.
 */
data class NowPlaying(
    val story: Story,
    val street: String,
    val playing: Boolean,
    val progress: Float,
    val finished: Boolean = false,
    val streetId: Int? = null,
    val walkStories: List<WalkStory> = emptyList(),
    val playingAt: Int = 0,
) {
    /** Whether there's a story before this one in the walk's list. */
    val hasPrevious: Boolean get() = playingAt > 0

    /** Whether there's a story after this one in the walk's list. */
    val hasNext: Boolean get() = playingAt < walkStories.lastIndex

    /** How long the story's recording is, in seconds. */
    val durationSeconds: Int get() = story.recording.seconds.roundToInt()

    /** How far into the story's recording it is, in milliseconds. */
    val elapsedMillis: Long get() = (progress * story.recording.millis).roundToLong()

    /** How far into the story's recording it is, in whole seconds. */
    val elapsedSeconds: Int get() = (elapsedMillis / 1000).toInt()

    /** How many whole seconds in the finger that's [held] on the bar is, from 0 to 1, or the story if there's none. */
    fun secondsAt(held: Float?): Int = held?.let { (it * story.recording.seconds).toInt() } ?: elapsedSeconds

    /**
     * Whether a Previous button starts this story again, rather than going back a story, as in
     * music apps: more than 3 seconds in, or on the walk's first story.
     */
    val previousRestarts: Boolean get() = !hasPrevious || elapsedMillis > RESTART_AFTER_MILLIS
}

/** How far into a story, in milliseconds, Previous starts it again rather than going back a story. */
private const val RESTART_AFTER_MILLIS = 3_000L

/**
 * A story in the walk's list: the [story] and the name of the [street] it's for, with the
 * street's ID, [streetId].
 */
class WalkStory(val story: Story, val street: String, val streetId: Int?)

/**
 * Plays the story of each street you walk onto during a walk, through a [narrator].
 * Each story's text opens by saying the street and who it's named after, so someone listening
 * with headphones knows who it's about.
 *
 * The walk keeps a list of the stories of the streets you walk onto, in the order you first
 * walked onto them, each story once, so walking back down a street, or along another named after
 * the same person, neither adds it again nor plays it again. A story plays at once if nothing else
 * is playing. A new street mid-story waits for the story to finish, and then the story of the
 * latest street you've walked onto plays, if it hasn't yet, skipping those in between. They stay
 * in the list, and [previous] and [next] go back and forward through it. A paused story, whether
 * you paused it or another app did by starting to play, stays paused when you walk onto a new
 * street, which waits in the list until you press play.
 *
 * It has no screen of its own: the mini player and the full player both show its [nowPlaying]
 * and call it from their buttons.
 */
class Playback(private val narrator: Narrator) {

    /** What's in the player, or null before the first story. */
    var nowPlaying: NowPlaying? by mutableStateOf(null)
        private set

    /**
     * The stories that have started since it was made, with their streets, in order, once each
     * time one starts.
     */
    var started: List<WalkStory> by mutableStateOf(emptyList())
        private set

    /** Called with each story, and its street, as it starts. */
    var onStart: (WalkStory) -> Unit = {}

    /** Called when the audio stops, as the story pauses, or finishes with none to play after it. */
    var onStop: () -> Unit = {}

    /** The walk's stories, in the order you first walked onto their streets. */
    private var walkStories: List<WalkStory> = emptyList()
    private val played = mutableSetOf<Int>()
    /** Where the story in the player is in [walkStories], or -1 before the first. */
    private var playingAt = -1
    /** How far into the story's recording it is, in milliseconds. */
    private var position = 0L

    /**
     * Tells the player you're on the street named [street], with the ID [streetId], whose story
     * is [story], if any.
     */
    fun onStreet(story: Story?, street: String, streetId: Int? = null) {
        if (story == null || walkStories.any { it.story.id == story.id }) return
        walkStories = walkStories + WalkStory(story, street, streetId)
        val current = nowPlaying
        if (current == null || current.finished) {
            start(walkStories.lastIndex)
        } else {
            nowPlaying = current.copy(walkStories = walkStories)
        }
    }

    /**
     * Plays the story of the street named [street], with the ID [streetId], now, in place of
     * whatever's playing, even if it has played before. It joins the walk's list, if it isn't
     * there already.
     */
    fun play(story: Story, street: String, streetId: Int? = null) {
        if (walkStories.none { it.story.id == story.id }) {
            walkStories = walkStories + WalkStory(story, street, streetId)
        }
        start(walkStories.indexOfFirst { it.story.id == story.id })
    }

    /** Plays the next story in the walk's list from its start, if there is one. */
    fun next() {
        if (playingAt < walkStories.lastIndex) start(playingAt + 1)
    }

    /** Plays the story before this one in the walk's list from its start, if there is one. */
    fun previous() {
        if (playingAt > 0) start(playingAt - 1)
    }

    /** Pauses the story, plays it on from where it paused, or plays it again once finished. */
    fun playPause() {
        val current = nowPlaying ?: return
        when {
            current.playing -> pause()
            current.finished -> start(playingAt)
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
        onStop()
    }

    /** Stops the story and empties the player, forgetting the walk's list. */
    fun stop() {
        walkStories = emptyList()
        played.clear()
        playingAt = -1
        if (nowPlaying?.playing == true) narrator.stop()
        nowPlaying = null
        position = 0
    }

    /**
     * Moves to [progress], from 0 to 1, through the story, or finishes it at 1. Playing, it plays
     * on from there; paused, or finished, it waits there.
     */
    fun seekTo(progress: Float) {
        val current = nowPlaying ?: return
        val length = current.story.recording.millis
        if (progress >= 1f) {
            narrator.stop()
            onDone()
            return
        }
        position = (progress.coerceAtLeast(0f) * length).toLong()
        nowPlaying = current.copy(progress = position.toFloat() / length, finished = false)
        if (current.playing) speak(current.story, fromMillis = position)
    }

    /** Plays the story at [at] in the walk's list from its start. */
    private fun start(at: Int) {
        val listed = walkStories[at]
        playingAt = at
        played += listed.story.id
        started = started + listed
        onStart(listed)
        position = 0
        nowPlaying = NowPlaying(
            listed.story,
            listed.street,
            playing = true,
            progress = 0f,
            streetId = listed.streetId,
            walkStories = walkStories,
            playingAt = at,
        )
        speak(listed.story, fromMillis = 0)
    }

    private fun speak(story: Story, fromMillis: Long) {
        narrator.speak(
            story = story,
            fromMillis = fromMillis,
            onPosition = { millis ->
                position = millis
                nowPlaying = nowPlaying?.copy(progress = millis.toFloat() / story.recording.millis)
            },
            onPaused = ::pause,
            onDone = ::onDone,
        )
    }

    private fun onDone() {
        val newest = walkStories.lastOrNull()
        if (newest != null && newest.story.id !in played) {
            start(walkStories.lastIndex)
        } else {
            position = nowPlaying?.story?.recording?.millis ?: 0
            nowPlaying = nowPlaying?.copy(playing = false, progress = 1f, finished = true)
            onStop()
        }
    }
}

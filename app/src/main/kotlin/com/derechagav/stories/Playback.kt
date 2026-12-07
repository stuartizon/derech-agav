package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import kotlin.math.roundToInt

/** Reads text aloud. */
interface Narrator {
    /**
     * Stops anything it's saying and reads [text] aloud from the character at [from], after a
     * short [intro] and a pause when there is one. It calls
     * [onProgress] with the offset in [text] of each word as it reaches it, and [onDone] when it
     * reaches the end, but neither once it's been stopped or asked to say something else.
     */
    fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit)

    /** Stops reading. */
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
    /**
     * About how long the story takes to read at normal speed. Text to speech doesn't say how long
     * it will take, so it's worked out from the length of the text.
     */
    val durationSeconds: Int get() = (story.text.length / CHARACTERS_PER_SECOND).roundToInt()

    /** About how far into the story it is, in seconds at normal speed. */
    val elapsedSeconds: Int get() = (progress * story.text.length).roundToInt() / CHARACTERS_PER_SECOND.toInt()
}

/** About how many characters text to speech reads a second at normal speed. */
const val CHARACTERS_PER_SECOND = 15f

/** How far back and forward 10 seconds go. */
private const val SKIP_SECONDS = 10

/**
 * Plays the story of each street you walk onto during a walk, through a [narrator].
 * Each story starts by saying the street and who it's named after, so someone listening with
 * headphones knows who it's about.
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
    private var position = 0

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
                speak(current.story, current.street, from = position)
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

    /** Goes back about 10 seconds, to the start of a word. */
    fun skipBack() = skipTo { it - (SKIP_SECONDS * CHARACTERS_PER_SECOND).toInt() }

    /** Goes forward about 10 seconds, to the start of a word, or finishes the story. */
    fun skipForward() = skipTo { it + (SKIP_SECONDS * CHARACTERS_PER_SECOND).toInt() }

    /**
     * Moves to the start of the word at the offset [target] gives for where the story's got to.
     * Text to speech can only start at a character, not a time, so skips go by about as many
     * characters as it reads in that time, and start at a word so it doesn't read half of one.
     * Playing, it reads on from there; paused, or finished, it waits there.
     */
    private fun skipTo(target: (Int) -> Int) {
        val current = nowPlaying ?: return
        val text = current.story.text
        val offset = target(position)
        if (offset >= text.length) {
            narrator.stop()
            onDone()
            return
        }
        position = wordStart(text, offset.coerceAtLeast(0))
        nowPlaying = current.copy(progress = position.toFloat() / text.length, finished = false)
        if (current.playing) speak(current.story, current.street, from = position)
    }

    private fun start(story: Story, street: String, streetName: String) {
        played += story.entry
        started = started + streetName
        onStart(streetName)
        position = 0
        nowPlaying = NowPlaying(story, street, playing = true, progress = 0f, streetName = streetName)
        speak(story, street, from = 0)
    }

    // Paused before the text began, the story starts again with its intro.
    private fun speak(story: Story, street: String, from: Int) {
        narrator.speak(
            text = story.text,
            from = from,
            intro = if (from == 0) spokenIntro(street, story.person) else null,
            onProgress = { offset ->
                position = offset
                nowPlaying = nowPlaying?.copy(progress = offset.toFloat() / story.text.length)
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
            position = nowPlaying?.story?.text?.length ?: 0
            nowPlaying = nowPlaying?.copy(playing = false, progress = 1f, finished = true)
        }
    }
}

/** The start of the word in [text] that the character at [offset] is in. */
private fun wordStart(text: String, offset: Int): Int {
    var start = offset
    while (start > 0 && !text[start - 1].isWhitespace()) start--
    return start
}

/**
 * What's said before a story: the [street] and the [person] or thing it's named after. A street
 * with only a Hebrew name is left out, since the English voice can't read it, and the name is
 * said once when the street and the entry have the same name.
 */
fun spokenIntro(street: String, person: String): String = when {
    street.any { it in '\u0590'..'\u05FF' } -> "This street is named after $person."
    street.equals(person, ignoreCase = true) -> "You're on $street."
    else -> "You're on $street, named after $person."
}

package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue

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
 * [playing], how far through it is from 0 to 1, and whether it has [finished].
 */
data class NowPlaying(
    val story: Story,
    val street: String,
    val playing: Boolean,
    val progress: Float,
    val finished: Boolean = false,
)

/**
 * Plays the story of each street you walk onto, through a [narrator], as if a walk had started.
 * Each story starts by saying the street and who it's named after, so someone listening with
 * headphones knows who it's about. The person's name is spelled as in the street's name where the
 * two share it.
 *
 * A story plays at once if nothing else is playing. A new street mid-story waits for the story to
 * finish, and then the story of the latest street you've walked onto plays. Each story plays only
 * once, so walking back down a street, or along another named after the same person, doesn't
 * repeat it.
 */
class StoryPlayer(private val narrator: Narrator) {

    /** What's in the player, or null before the first story. */
    var nowPlaying: NowPlaying? by mutableStateOf(null)
        private set

    private val played = mutableSetOf<String>()
    private var next: NowPlaying? = null
    private var position = 0

    /** Tells the player you're on the street named [street], whose story is [story], if any. */
    fun onStreet(story: Story?, street: String) {
        if (story == null || story.entry in played) return
        val shown = story.copy(person = spelledLikeStreet(story.person, street))
        val current = nowPlaying
        if (current == null || current.finished) {
            start(shown, street)
        } else {
            next = NowPlaying(shown, street, playing = true, progress = 0f)
        }
    }

    /** Pauses the story, plays it on from where it paused, or plays it again once finished. */
    fun playPause() {
        val current = nowPlaying ?: return
        when {
            current.playing -> {
                narrator.stop()
                nowPlaying = current.copy(playing = false)
            }
            current.finished -> start(current.story, current.street)
            else -> {
                nowPlaying = current.copy(playing = true)
                speak(current.story, current.street, from = position)
            }
        }
    }

    private fun start(story: Story, street: String) {
        played += story.entry
        position = 0
        nowPlaying = NowPlaying(story, street, playing = true, progress = 0f)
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
            start(following.story, following.street)
        } else {
            nowPlaying = nowPlaying?.copy(playing = false, progress = 1f, finished = true)
        }
    }
}

/**
 * What's said before a story: the [street] and the [person] or thing it's named after. A street
 * with only a Hebrew name is left out, since the English voice can't read it, and the name is
 * said once when the street and the entry have the same name.
 */
fun spokenIntro(street: String, person: String): String = when {
    street.any { it in '\u0590'..'\u05FF' } -> "This street is named after $person."
    sameName(street, person) -> "You're on $street."
    else -> "You're on $street, named after $person."
}

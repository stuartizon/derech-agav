package com.derechagav.stories

import kotlin.math.roundToLong

/** Plays audio files. */
interface AudioPlayer {
    /**
     * Stops anything it's playing and plays the audio file at [uri] from [fromMillis]. It calls
     * [onPosition] with how far in it is, in milliseconds, as it goes, [onEnd] when it reaches the
     * end, and [onError] if it can't play it, but none of them once it's been stopped or asked to
     * play something else.
     */
    fun play(uri: String, fromMillis: Long, onPosition: (Long) -> Unit, onEnd: () -> Unit, onError: () -> Unit)

    /** Stops playing. */
    fun stop()
}

/**
 * Tells a story by playing its recording through the [player], if it has one, or else reads it
 * with the [fallback], the phone's text to speech. A recording that can't play, as with no
 * connection, is read on with text to speech from where it got to.
 *
 * Places in a story are characters of its text, as text to speech goes by, so a place in the
 * recording is as far through it as the character is through the text.
 */
class RecordedNarrator(private val player: AudioPlayer, private val fallback: Narrator) : Narrator {

    override fun speak(story: Story, from: Int, onProgress: (Int) -> Unit, onDone: () -> Unit) {
        player.stop()
        fallback.stop()
        val recording = story.recording ?: return fallback.speak(story, from, onProgress, onDone)
        val millisPerCharacter = recording.seconds * 1000 / story.text.length
        var reached = from
        player.play(
            uri = recording.uri,
            fromMillis = (from * millisPerCharacter).roundToLong(),
            onPosition = { millis ->
                reached = (millis / millisPerCharacter).toInt().coerceIn(0, story.text.length)
                onProgress(reached)
            },
            onEnd = onDone,
            onError = { fallback.speak(story, reached, onProgress, onDone) },
        )
    }

    override fun stop() {
        player.stop()
        fallback.stop()
    }
}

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
 * Tells a story by playing its recording through the [player]. A recording that can't play ends
 * the story, so the walk carries on to the next one.
 *
 * Places in a story are characters of its text, so a place in the recording is as far through it
 * as the character is through the text.
 */
class RecordedNarrator(private val player: AudioPlayer) : Narrator {

    override fun speak(story: Story, from: Int, onProgress: (Int) -> Unit, onDone: () -> Unit) {
        val recording = story.recording
        val millisPerCharacter = recording.seconds * 1000 / story.text.length
        player.play(
            uri = recording.uri,
            fromMillis = (from * millisPerCharacter).roundToLong(),
            onPosition = { millis -> onProgress((millis / millisPerCharacter).toInt().coerceIn(0, story.text.length)) },
            onEnd = onDone,
            onError = onDone,
        )
    }

    override fun stop() = player.stop()
}

package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordedNarratorTest {

    /** 419 characters, recorded in 30 seconds. */
    private val text = (1..60).joinToString(" ") { "word%02d".format(it) }
    private val recorded = Story("בוגרשוב", "Zvi Bograshov", text, Recording("file:///data/recordings/b.mp3", 30f))
    private val unrecorded = recorded.copy(recording = null)

    private val player = FakePlayer()
    private val fallback = FakeNarrator()
    private val narrator = RecordedNarrator(player, fallback)

    private val progress = mutableListOf<Int>()
    private var done = false

    private fun speak(story: Story, from: Int = 0) =
        narrator.speak(story, from, onProgress = { progress += it }, onDone = { done = true })

    @Test
    fun `plays a story's recording`() {
        speak(recorded)

        assertEquals(listOf("file:///data/recordings/b.mp3" to 0L), player.played)
        assertTrue(fallback.spoken.isEmpty())
    }

    @Test
    fun `reads a story with no recording with text to speech`() {
        speak(unrecorded, from = 8)

        assertEquals(listOf(unrecorded to 8), fallback.spoken)
        assertTrue(player.played.isEmpty())
    }

    @Test
    fun `starts the recording as far in as the character it starts from`() {
        speak(recorded, from = 210)

        // 210 of 419 characters is 15.04 of 30 seconds.
        assertEquals("file:///data/recordings/b.mp3" to 15_036L, player.played.single())
    }

    @Test
    fun `progress is as far through the text as it is through the recording`() {
        speak(recorded)

        player.reach(15_000L)

        assertEquals(listOf(209), progress)
    }

    @Test
    fun `finishes when the recording ends`() {
        speak(recorded)

        player.end()

        assertTrue(done)
    }

    @Test
    fun `reads on with text to speech from where the recording got to if it can't play`() {
        speak(recorded)
        player.reach(15_000L)

        player.fail()
        fallback.finish()

        assertEquals(listOf(recorded to 209), fallback.spoken)
        assertTrue(done)
    }

    @Test
    fun `stopping stops the recording and the text to speech`() {
        speak(recorded)

        narrator.stop()

        assertTrue(player.stopped)
        assertTrue(fallback.stopped)
    }

    private class FakePlayer : AudioPlayer {
        val played = mutableListOf<Pair<String, Long>>()
        var stopped = false
        private var onPosition: (Long) -> Unit = {}
        private var onEnd: () -> Unit = {}
        private var onError: () -> Unit = {}

        override fun play(uri: String, fromMillis: Long, onPosition: (Long) -> Unit, onEnd: () -> Unit, onError: () -> Unit) {
            played += uri to fromMillis
            this.onPosition = onPosition
            this.onEnd = onEnd
            this.onError = onError
        }

        override fun stop() {
            stopped = true
        }

        fun reach(millis: Long) = onPosition(millis)

        fun end() = onEnd()

        fun fail() = onError()
    }

    private class FakeNarrator : Narrator {
        val spoken = mutableListOf<Pair<Story, Int>>()
        var stopped = false
        private var onDone: () -> Unit = {}

        override fun speak(story: Story, from: Int, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spoken += story to from
            this.onDone = onDone
        }

        override fun stop() {
            stopped = true
        }

        fun finish() = onDone()
    }
}

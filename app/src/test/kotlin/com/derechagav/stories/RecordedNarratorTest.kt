package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test

class RecordedNarratorTest {

    /** 419 characters, recorded in 30 seconds. */
    private val text = (1..60).joinToString(" ") { "word%02d".format(it) }
    private val recorded = Story("בוגרשוב", "Zvi Bograshov", text, Recording("file:///data/recordings/b.mp3", 30f))

    private val player = FakePlayer()
    private val narrator = RecordedNarrator(player)

    private val progress = mutableListOf<Int>()
    private var done = false

    private fun speak(story: Story, from: Int = 0) =
        narrator.speak(story, from, onProgress = { progress += it }, onDone = { done = true })

    @Test
    fun `plays a story's recording`() {
        speak(recorded)

        assertEquals(listOf("file:///data/recordings/b.mp3" to 0L), player.played)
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
    fun `ends the story if its recording can't play`() {
        speak(recorded)
        player.reach(15_000L)

        player.fail()

        assertTrue(done)
    }

    @Test
    fun `stopping stops the recording`() {
        speak(recorded)

        narrator.stop()

        assertTrue(player.stopped)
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
}

package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTest {

    private val dizengoff = recordedStory("דיזנגוף, מאיר", "Meir Dizengoff", "The first mayor of Tel Aviv.", seconds = 2f)
    private val lassalle = recordedStory("לסל, פרדיננד", "Ferdinand Lassalle", "A German socialist.", seconds = 2f)
    private val benYehuda = recordedStory("בן יהודה אליעזר", "Eliezer Ben-Yehuda", "He revived Hebrew.", seconds = 2f)

    /** A story whose recording is 30 seconds long. */
    private val longStory = recordedStory("בוגרשוב", "Zvi Bograshov", "Zvi Bograshov built the street.", seconds = 30f)

    private val narrator = FakeNarrator()
    private val playback = Playback(narrator)

    @Test
    fun `plays nothing until you're on a street with a story`() {
        playback.onStreet(null, "1063")

        assertNull(playback.nowPlaying)
        assertTrue(narrator.spoken.isEmpty())
    }

    @Test
    fun `the first street with a story plays it straight away`() {
        playback.onStreet(dizengoff, "Dizengoff")

        assertEquals(listOf("The first mayor of Tel Aviv." to 0L), narrator.spoken)
        val nowPlaying = playback.nowPlaying!!
        assertEquals(dizengoff, nowPlaying.story)
        assertEquals("Dizengoff", nowPlaying.street)
        assertTrue(nowPlaying.playing)
        assertEquals(0f, nowPlaying.progress)
    }

    @Test
    fun `progress follows the recording`() {
        playback.onStreet(lassalle, "Lassalle")

        narrator.reach(500)

        assertEquals(0.25f, playback.nowPlaying!!.progress)
    }

    @Test
    fun `a finished story stays in the player, ready to play again`() {
        playback.onStreet(lassalle, "Lassalle")

        narrator.finish()

        val nowPlaying = playback.nowPlaying!!
        assertEquals(lassalle, nowPlaying.story)
        assertFalse(nowPlaying.playing)
        assertTrue(nowPlaying.finished)
        assertEquals(1f, nowPlaying.progress)
    }

    @Test
    fun `pause stops the narrator, and play carries on from where it got to`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.reach(900)

        playback.playPause()

        assertTrue(narrator.stopped)
        assertFalse(playback.nowPlaying!!.playing)

        playback.playPause()

        assertEquals(lassalle.text to 900L, narrator.spoken.last())
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `play on a finished story plays it again from the start`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()

        playback.playPause()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertTrue(playback.nowPlaying!!.playing)
        assertFalse(playback.nowPlaying!!.finished)
    }

    @Test
    fun `a new street mid-story waits for the story to finish`() {
        playback.onStreet(dizengoff, "Dizengoff")

        playback.onStreet(lassalle, "Lassalle")

        assertEquals(1, narrator.spoken.size)
        assertEquals(dizengoff, playback.nowPlaying!!.story)

        narrator.finish()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertEquals("Lassalle", playback.nowPlaying!!.street)
    }

    @Test
    fun `after a story, the street you're on now plays, not the ones you passed`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(benYehuda, "Ben Yehuda")

        narrator.finish()

        assertEquals(benYehuda, playback.nowPlaying!!.story)
        assertEquals(2, narrator.spoken.size)
    }

    @Test
    fun `a street with no story doesn't cancel the next story`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(null, "1063")

        narrator.finish()

        assertEquals(lassalle, playback.nowPlaying!!.story)
    }

    @Test
    fun `a new street while paused waits until you play and finish the story`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.playPause()

        playback.onStreet(lassalle, "Lassalle")

        assertEquals(dizengoff, playback.nowPlaying!!.story)
        assertFalse(playback.nowPlaying!!.playing)
    }

    @Test
    fun `a new street after a story has finished plays at once`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.finish()

        playback.onStreet(lassalle, "Lassalle")

        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `a story plays only once, even back on its street or on another named after the same person`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.finish()
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()

        playback.onStreet(dizengoff, "Dizengoff Square")

        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertEquals(2, narrator.spoken.size)
    }

    @Test
    fun `the story playing isn't queued again by its own street`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(dizengoff, "Dizengoff")

        narrator.finish()

        assertEquals(1, narrator.spoken.size)
        assertTrue(playback.nowPlaying!!.finished)
    }

    @Test
    fun `play after a pause at the very start plays from the beginning`() {
        playback.onStreet(lassalle, "Lassalle")
        playback.playPause()

        playback.playPause()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
    }

    @Test
    fun `playing a finished story again plays it from the beginning`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()

        playback.playPause()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
    }

    @Test
    fun `forward 10 seconds plays on 10 seconds further into the recording`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(4_321)

        playback.skipForward()

        assertEquals(longStory.text to 14_321L, narrator.spoken.last())
        assertEquals(14_321f / 30_000, playback.nowPlaying!!.progress)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `back 10 seconds plays again from 10 seconds earlier in the recording`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(20_500)

        playback.skipBack()

        assertEquals(longStory.text to 10_500L, narrator.spoken.last())
    }

    @Test
    fun `back 10 seconds near the start goes back to the beginning`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(4_000)

        playback.skipBack()

        assertEquals(longStory.text to 0L, narrator.spoken.last())
    }

    @Test
    fun `forward 10 seconds past the end finishes the story`() {
        playback.onStreet(lassalle, "Lassalle")

        playback.skipForward()

        assertTrue(narrator.stopped)
        assertTrue(playback.nowPlaying!!.finished)
        assertEquals(1f, playback.nowPlaying!!.progress)
    }

    @Test
    fun `forward 10 seconds past the end plays the next street's story`() {
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(dizengoff, "Dizengoff")

        playback.skipForward()

        assertEquals(dizengoff, playback.nowPlaying!!.story)
        assertEquals(dizengoff.text to 0L, narrator.spoken.last())
    }

    @Test
    fun `skipping while paused moves the place without reading, and play reads on from there`() {
        playback.onStreet(longStory, "Bograshov")
        playback.playPause()
        val spokenBefore = narrator.spoken.size

        playback.skipForward()

        assertEquals(spokenBefore, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.playing)
        assertEquals(10_000f / 30_000, playback.nowPlaying!!.progress)

        playback.playPause()

        assertEquals(longStory.text to 10_000L, narrator.spoken.last())
    }

    @Test
    fun `moving to a place in the story plays on from there`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(4_000)

        playback.seekTo(0.75f)

        assertEquals(longStory.text to 22_500L, narrator.spoken.last())
        assertEquals(0.75f, playback.nowPlaying!!.progress)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `moving to a place in a finished story leaves it paused there`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.finish()
        val spokenBefore = narrator.spoken.size

        playback.seekTo(0.5f)

        assertEquals(spokenBefore, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.finished)
        assertFalse(playback.nowPlaying!!.playing)
        assertEquals(0.5f, playback.nowPlaying!!.progress)
    }

    @Test
    fun `back 10 seconds on a finished story leaves it paused near the end`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.finish()

        playback.skipBack()

        val nowPlaying = playback.nowPlaying!!
        assertFalse(nowPlaying.finished)
        assertFalse(nowPlaying.playing)
        assertEquals(20_000f / 30_000, nowPlaying.progress)
    }

    @Test
    fun `the times are the recording's`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(15_900)

        val nowPlaying = playback.nowPlaying!!

        assertEquals(30, nowPlaying.durationSeconds)
        assertEquals(15, nowPlaying.elapsedSeconds)
    }

    @Test
    fun `playing a story now cuts in on the one that's playing`() {
        playback.onStreet(dizengoff, "Dizengoff")

        playback.play(lassalle, "Lassalle")

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertEquals("Lassalle", playback.nowPlaying!!.street)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `a story can be played now again after it has played`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.finish()

        playback.play(dizengoff, "Dizengoff")

        assertEquals(2, narrator.spoken.size)
        assertTrue(playback.nowPlaying!!.playing)
        assertFalse(playback.nowPlaying!!.finished)
    }

    @Test
    fun `a story played now while paused starts from the beginning`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.reach(900)
        playback.playPause()

        playback.play(dizengoff, "Dizengoff")
        narrator.reach(400)
        playback.playPause()
        playback.playPause()

        assertEquals(dizengoff.text to 400L, narrator.spoken.last())
    }

    /** Records which story it was asked to play from where, and lets a test move it along. */
    private class FakeNarrator : Narrator {
        val spoken = mutableListOf<Pair<String, Long>>()
        var stopped = false
        private var onPosition: (Long) -> Unit = {}
        private var onDone: () -> Unit = {}

        override fun speak(story: Story, fromMillis: Long, onPosition: (Long) -> Unit, onDone: () -> Unit) {
            spoken += story.text to fromMillis
            stopped = false
            this.onPosition = onPosition
            this.onDone = onDone
        }

        override fun stop() {
            stopped = true
        }

        fun reach(millis: Long) = onPosition(millis)

        fun finish() = onDone()
    }
}

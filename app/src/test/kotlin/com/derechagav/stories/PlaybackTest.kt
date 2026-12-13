package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTest {

    private val dizengoff = recordedStory(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv.")
    private val lassalle = recordedStory(entry = "לסל, פרדיננד", person = "Ferdinand Lassalle", text = "A German socialist.")
    private val benYehuda = recordedStory(entry = "בן יהודה אליעזר", person = "Eliezer Ben-Yehuda", text = "He revived Hebrew.")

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

        assertEquals(listOf("The first mayor of Tel Aviv." to 0), narrator.spoken)
        val nowPlaying = playback.nowPlaying!!
        assertEquals(dizengoff, nowPlaying.story)
        assertEquals("Dizengoff", nowPlaying.street)
        assertTrue(nowPlaying.playing)
        assertEquals(0f, nowPlaying.progress)
    }

    @Test
    fun `progress follows the narrator through the text`() {
        playback.onStreet(lassalle, "Lassalle")

        narrator.reach(10)

        assertEquals(10f / lassalle.text.length, playback.nowPlaying!!.progress)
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
        narrator.reach(9)

        playback.playPause()

        assertTrue(narrator.stopped)
        assertFalse(playback.nowPlaying!!.playing)

        playback.playPause()

        assertEquals(lassalle.text to 9, narrator.spoken.last())
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `play on a finished story plays it again from the start`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()

        playback.playPause()

        assertEquals(lassalle.text to 0, narrator.spoken.last())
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

        assertEquals(lassalle.text to 0, narrator.spoken.last())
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

        assertEquals(lassalle.text to 0, narrator.spoken.last())
    }

    @Test
    fun `playing a finished story again plays it from the beginning`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()

        playback.playPause()

        assertEquals(lassalle.text to 0, narrator.spoken.last())
    }

    // Sixty six-letter words: word n starts at 7 × (n - 1), and 10 seconds is about 150 characters.
    private val longStory = recordedStory(
        entry = "בוגרשוב",
        person = "Zvi Bograshov",
        text = (1..60).joinToString(" ") { "word%02d".format(it) },
    )

    @Test
    fun `forward 10 seconds reads on from the start of the word about 150 characters ahead`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(14)

        playback.skipForward()

        assertEquals(longStory.text to 161, narrator.spoken.last())
        assertEquals(161f / longStory.text.length, playback.nowPlaying!!.progress)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `back 10 seconds reads again from the start of the word about 150 characters back`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(203)

        playback.skipBack()

        assertEquals(longStory.text to 49, narrator.spoken.last())
    }

    @Test
    fun `back 10 seconds near the start goes back to the beginning`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(70)

        playback.skipBack()

        assertEquals(longStory.text to 0, narrator.spoken.last())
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
        assertEquals(dizengoff.text to 0, narrator.spoken.last())
    }

    @Test
    fun `skipping while paused moves the place without reading, and play reads on from there`() {
        playback.onStreet(longStory, "Bograshov")
        playback.playPause()
        val spokenBefore = narrator.spoken.size

        playback.skipForward()

        assertEquals(spokenBefore, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.playing)
        assertEquals(147f / longStory.text.length, playback.nowPlaying!!.progress)

        playback.playPause()

        assertEquals(longStory.text to 147, narrator.spoken.last())
    }

    @Test
    fun `back 10 seconds on a finished story leaves it paused near the end`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.finish()

        playback.skipBack()

        val nowPlaying = playback.nowPlaying!!
        assertFalse(nowPlaying.finished)
        assertFalse(nowPlaying.playing)
        assertEquals(266f / longStory.text.length, nowPlaying.progress)
    }

    @Test
    fun `the times are estimated from the length of the text, at about 15 characters a second`() {
        playback.onStreet(longStory, "Bograshov")
        narrator.reach(147)

        val nowPlaying = playback.nowPlaying!!

        assertEquals(28, nowPlaying.durationSeconds)
        assertEquals(9, nowPlaying.elapsedSeconds)
    }

    /** The long story, recorded: its 419 characters take 30 seconds, about 14 a second. */
    private val recordedStory = longStory.copy(recording = Recording("asset:///recordings/bograshov.mp3", 30f))

    @Test
    fun `the times of a recorded story are its recording's`() {
        playback.onStreet(recordedStory, "Bograshov")
        narrator.reach(210)

        val nowPlaying = playback.nowPlaying!!

        assertEquals(30, nowPlaying.durationSeconds)
        assertEquals(15, nowPlaying.elapsedSeconds)
    }

    @Test
    fun `forward 10 seconds in a recorded story goes 10 seconds of its recording`() {
        playback.onStreet(recordedStory, "Bograshov")

        playback.skipForward()

        // 10 of 30 seconds is 139.67 of the 419 characters, which is in the word that starts at 133.
        assertEquals(recordedStory.text to 133, narrator.spoken.last())
    }

    /** Records what it was asked to say, and lets a test move the speech along. */
    @Test
    fun `playing a story now cuts in on the one that's playing`() {
        playback.onStreet(dizengoff, "Dizengoff")

        playback.play(lassalle, "Lassalle")

        assertEquals(lassalle.text to 0, narrator.spoken.last())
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
        narrator.reach(9)
        playback.playPause()

        playback.play(dizengoff, "Dizengoff")
        narrator.reach(4)
        playback.playPause()
        playback.playPause()

        assertEquals(dizengoff.text to 4, narrator.spoken.last())
    }

    private class FakeNarrator : Narrator {
        val spoken = mutableListOf<Pair<String, Int>>()
        var stopped = false
        private var onProgress: (Int) -> Unit = {}
        private var onDone: () -> Unit = {}

        override fun speak(story: Story, from: Int, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spoken += story.text to from
            stopped = false
            this.onProgress = onProgress
            this.onDone = onDone
        }

        override fun stop() {
            stopped = true
        }

        fun reach(offset: Int) = onProgress(offset)

        fun finish() = onDone()
    }
}

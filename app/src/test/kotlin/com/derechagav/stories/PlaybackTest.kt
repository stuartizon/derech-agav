package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class PlaybackTest {

    private val dizengoff = recordedStory(456, "Meir Dizengoff", "The first mayor of Tel Aviv.", seconds = 2f)
    private val lassalle = recordedStory(1148, "Ferdinand Lassalle", "A German socialist.", seconds = 2f)
    private val benYehuda = recordedStory(262, "Eliezer Ben-Yehuda", "He revived Hebrew.", seconds = 2f)

    /** A story whose recording is 30 seconds long. */
    private val longStory = recordedStory(220, "Zvi Bograshov", "Zvi Bograshov built the street.", seconds = 30f)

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
    fun `next plays the next street's story from the start, without waiting for this one to finish`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        narrator.reach(1_000)

        playback.next()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `next is there only before the newest street`() {
        playback.onStreet(dizengoff, "Dizengoff")

        assertFalse(playback.nowPlaying!!.hasNext)

        playback.onStreet(lassalle, "Lassalle")

        assertTrue(playback.nowPlaying!!.hasNext)

        playback.next()

        assertFalse(playback.nowPlaying!!.hasNext)
    }

    @Test
    fun `next on the newest street does nothing`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.reach(1_000)

        playback.next()

        assertEquals(1, narrator.spoken.size)
        assertEquals(1_000f / 2_000, playback.nowPlaying!!.progress)
    }

    @Test
    fun `previous goes back through the streets you skipped, though their stories never played`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(benYehuda, "Ben Yehuda")
        narrator.finish()

        playback.previous()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertEquals("Lassalle", playback.nowPlaying!!.street)

        playback.previous()

        assertEquals(dizengoff.text to 0L, narrator.spoken.last())
        assertEquals("Dizengoff", playback.nowPlaying!!.street)
    }

    @Test
    fun `previous goes back a story, however far into this one`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(longStory, "Bograshov")
        playback.next()
        narrator.reach(20_000)

        playback.previous()

        assertEquals(dizengoff.text to 0L, narrator.spoken.last())
    }

    @Test
    fun `previous on the walk's first story does nothing`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.reach(500)

        playback.previous()

        assertEquals(1, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.hasPrevious)
    }

    @Test
    fun `the Previous button starts the story again more than 3 seconds in`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(longStory, "Bograshov")
        playback.next()
        narrator.reach(3_000)

        assertFalse(playback.nowPlaying!!.previousRestarts)

        narrator.reach(3_001)

        assertTrue(playback.nowPlaying!!.previousRestarts)
    }

    @Test
    fun `the Previous button starts the walk's first story again`() {
        playback.onStreet(dizengoff, "Dizengoff")

        assertTrue(playback.nowPlaying!!.previousRestarts)
    }

    @Test
    fun `a story you go to plays even if the player was paused`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.playPause()

        playback.next()

        assertEquals(lassalle.text to 0L, narrator.spoken.last())
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `a story you go back to plays again, though it has played`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.finish()
        playback.onStreet(lassalle, "Lassalle")

        playback.previous()

        assertEquals(listOf(dizengoff.text, lassalle.text, dizengoff.text), narrator.spoken.map { it.first })
    }

    @Test
    fun `walking back onto a street doesn't add it again`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(dizengoff, "Dizengoff")
        playback.next()

        assertFalse(playback.nowPlaying!!.hasNext)

        playback.previous()

        assertEquals(dizengoff, playback.nowPlaying!!.story)
    }

    @Test
    fun `streets that share a story are one story in the list`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(lassalle, "Lassalle Alley")
        playback.next()

        assertEquals("Lassalle", playback.nowPlaying!!.street)
        assertFalse(playback.nowPlaying!!.hasNext)
    }

    @Test
    fun `only streets whose story has started count as started, not the ones skipped`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(benYehuda, "Ben Yehuda")
        narrator.finish()

        assertEquals(listOf("Dizengoff", "Ben Yehuda"), playback.started.map { it.street })
    }

    @Test
    fun `after a story you went back to, the newest street plays if it hasn't yet`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(benYehuda, "Ben Yehuda")
        playback.next()

        narrator.finish()

        assertEquals(benYehuda, playback.nowPlaying!!.story)
        assertTrue(playback.nowPlaying!!.playing)
    }

    @Test
    fun `after a story you went back to, it rests there if the newest street has played`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()
        playback.previous()

        narrator.finish()

        assertEquals(dizengoff, playback.nowPlaying!!.story)
        assertTrue(playback.nowPlaying!!.finished)
    }

    @Test
    fun `stopping forgets the streets, so the next walk starts afresh`() {
        playback.onStreet(dizengoff, "Dizengoff")
        narrator.finish()

        playback.stop()
        playback.onStreet(dizengoff, "Dizengoff")

        assertEquals(dizengoff.text to 0L, narrator.spoken.last())
        assertEquals(2, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.hasNext)
    }

    @Test
    fun `a story played now joins the list`() {
        playback.play(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.next()

        playback.previous()

        assertEquals(dizengoff, playback.nowPlaying!!.story)
    }

    @Test
    fun `the walk's stories are listed in the order you first walked onto their streets`() {
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(lassalle, "Lassalle")
        playback.onStreet(dizengoff, "Dizengoff")
        playback.onStreet(benYehuda, "Ben Yehuda")

        assertEquals(listOf("Dizengoff", "Lassalle", "Ben Yehuda"), playback.nowPlaying!!.walkStories.map { it.street })
        assertEquals(0, playback.nowPlaying!!.playingAt)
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

    @Test
    fun `another app starting to play pauses the story where it was`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.reach(900)

        narrator.pauseForAnotherApp()

        val nowPlaying = playback.nowPlaying!!
        assertFalse(nowPlaying.playing)
        assertFalse(nowPlaying.finished)
        playback.playPause()
        assertEquals(lassalle.text to 900L, narrator.spoken.last())
    }

    @Test
    fun `a new street after another app paused the story waits for you to press play`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.pauseForAnotherApp()

        playback.onStreet(dizengoff, "Dizengoff")

        assertEquals(1, narrator.spoken.size)
        assertFalse(playback.nowPlaying!!.playing)
        assertEquals(lassalle, playback.nowPlaying!!.story)
    }

    @Test
    fun `a new street after the story finished waits while another app is playing`() {
        playback.onStreet(lassalle, "Lassalle")
        narrator.finish()
        narrator.anotherAppPlaying = true

        playback.onStreet(dizengoff, "Dizengoff")

        assertEquals(1, narrator.spoken.size)
        assertEquals(lassalle, playback.nowPlaying!!.story)
        assertTrue(playback.nowPlaying!!.hasNext)
        playback.next()
        assertEquals(dizengoff.text to 0L, narrator.spoken.last())
    }

    /** Records which story it was asked to play from where, and lets a test move it along. */
    private class FakeNarrator : Narrator {
        val spoken = mutableListOf<Pair<String, Long>>()
        var stopped = false
        override var anotherAppPlaying = false
        private var onPosition: (Long) -> Unit = {}
        private var onPaused: () -> Unit = {}
        private var onDone: () -> Unit = {}

        override fun speak(
            story: Story,
            fromMillis: Long,
            onPosition: (Long) -> Unit,
            onPaused: () -> Unit,
            onDone: () -> Unit,
        ) {
            spoken += story.text to fromMillis
            stopped = false
            this.onPosition = onPosition
            this.onPaused = onPaused
            this.onDone = onDone
        }

        override fun stop() {
            stopped = true
        }

        fun reach(millis: Long) = onPosition(millis)

        fun finish() = onDone()

        /** Pauses as it would when another app starts playing. */
        fun pauseForAnotherApp() = onPaused()
    }
}

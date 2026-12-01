package com.derechagav.stories

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class StoryPlayerTest {

    private val dizengoff = Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor of Tel Aviv.")
    private val lassalle = Story(entry = "לסל, פרדיננד", person = "Ferdinand Lassalle", text = "A German socialist.")
    private val benYehuda = Story(entry = "בן יהודה אליעזר", person = "Eliezer Ben-Yehuda", text = "He revived Hebrew.")

    private val narrator = FakeNarrator()
    private val player = StoryPlayer(narrator)

    @Test
    fun `plays nothing until you're on a street with a story`() {
        player.onStreet(null, "1063")

        assertNull(player.nowPlaying)
        assertTrue(narrator.spoken.isEmpty())
    }

    @Test
    fun `the first street with a story plays it straight away`() {
        player.onStreet(dizengoff, "Dizengoff")

        assertEquals(listOf("The first mayor of Tel Aviv." to 0), narrator.spoken)
        val nowPlaying = player.nowPlaying!!
        assertEquals(dizengoff, nowPlaying.story)
        assertEquals("Dizengoff", nowPlaying.street)
        assertTrue(nowPlaying.playing)
        assertEquals(0f, nowPlaying.progress)
    }

    @Test
    fun `progress follows the narrator through the text`() {
        player.onStreet(lassalle, "Lassalle")

        narrator.reach(10)

        assertEquals(10f / lassalle.text.length, player.nowPlaying!!.progress)
    }

    @Test
    fun `a finished story stays in the player, ready to play again`() {
        player.onStreet(lassalle, "Lassalle")

        narrator.finish()

        val nowPlaying = player.nowPlaying!!
        assertEquals(lassalle, nowPlaying.story)
        assertFalse(nowPlaying.playing)
        assertTrue(nowPlaying.finished)
        assertEquals(1f, nowPlaying.progress)
    }

    @Test
    fun `pause stops the narrator, and play carries on from where it got to`() {
        player.onStreet(lassalle, "Lassalle")
        narrator.reach(9)

        player.playPause()

        assertTrue(narrator.stopped)
        assertFalse(player.nowPlaying!!.playing)

        player.playPause()

        assertEquals(lassalle.text to 9, narrator.spoken.last())
        assertTrue(player.nowPlaying!!.playing)
    }

    @Test
    fun `play on a finished story plays it again from the start`() {
        player.onStreet(lassalle, "Lassalle")
        narrator.finish()

        player.playPause()

        assertEquals(lassalle.text to 0, narrator.spoken.last())
        assertTrue(player.nowPlaying!!.playing)
        assertFalse(player.nowPlaying!!.finished)
    }

    @Test
    fun `a new street mid-story waits for the story to finish`() {
        player.onStreet(dizengoff, "Dizengoff")

        player.onStreet(lassalle, "Lassalle")

        assertEquals(1, narrator.spoken.size)
        assertEquals(dizengoff, player.nowPlaying!!.story)

        narrator.finish()

        assertEquals(lassalle.text to 0, narrator.spoken.last())
        assertEquals(lassalle, player.nowPlaying!!.story)
        assertEquals("Lassalle", player.nowPlaying!!.street)
    }

    @Test
    fun `after a story, the street you're on now plays, not the ones you passed`() {
        player.onStreet(dizengoff, "Dizengoff")
        player.onStreet(lassalle, "Lassalle")
        player.onStreet(benYehuda, "Ben Yehuda")

        narrator.finish()

        assertEquals(benYehuda, player.nowPlaying!!.story)
        assertEquals(2, narrator.spoken.size)
    }

    @Test
    fun `a street with no story doesn't cancel the next story`() {
        player.onStreet(dizengoff, "Dizengoff")
        player.onStreet(lassalle, "Lassalle")
        player.onStreet(null, "1063")

        narrator.finish()

        assertEquals(lassalle, player.nowPlaying!!.story)
    }

    @Test
    fun `a new street while paused waits until you play and finish the story`() {
        player.onStreet(dizengoff, "Dizengoff")
        player.playPause()

        player.onStreet(lassalle, "Lassalle")

        assertEquals(dizengoff, player.nowPlaying!!.story)
        assertFalse(player.nowPlaying!!.playing)
    }

    @Test
    fun `a new street after a story has finished plays at once`() {
        player.onStreet(dizengoff, "Dizengoff")
        narrator.finish()

        player.onStreet(lassalle, "Lassalle")

        assertEquals(lassalle, player.nowPlaying!!.story)
        assertTrue(player.nowPlaying!!.playing)
    }

    @Test
    fun `a story plays only once, even back on its street or on another named after the same person`() {
        player.onStreet(dizengoff, "Dizengoff")
        narrator.finish()
        player.onStreet(lassalle, "Lassalle")
        narrator.finish()

        player.onStreet(dizengoff, "Dizengoff Square")

        assertEquals(lassalle, player.nowPlaying!!.story)
        assertEquals(2, narrator.spoken.size)
    }

    @Test
    fun `the story playing isn't queued again by its own street`() {
        player.onStreet(dizengoff, "Dizengoff")
        player.onStreet(dizengoff, "Dizengoff")

        narrator.finish()

        assertEquals(1, narrator.spoken.size)
        assertTrue(player.nowPlaying!!.finished)
    }

    @Test
    fun `a story starts by saying the street and who it's named after`() {
        player.onStreet(dizengoff, "Dizengoff")

        assertEquals(listOf("You're on Dizengoff, named after Meir Dizengoff."), narrator.intros)
    }

    @Test
    fun `a street with only a Hebrew name isn't named in the intro, since the voice can't read it`() {
        player.onStreet(lassalle, "לסל")

        assertEquals(listOf("This street is named after Ferdinand Lassalle."), narrator.intros)
    }

    @Test
    fun `a street named the same as its entry is only named once`() {
        val emunim = Story(entry = "אמונים", person = "Emunim", text = "From the Bible.")

        player.onStreet(emunim, "Emunim")

        assertEquals(listOf("You're on Emunim."), narrator.intros)
    }

    @Test
    fun `the player spells the person's name like the street`() {
        val schindler = Story(entry = "שינדלר, אוסקר", person = "Oskar Schindler", text = "He saved 1,200 Jews.")

        player.onStreet(schindler, "Oscar Schindler")

        assertEquals("Oscar Schindler", player.nowPlaying!!.story.person)
        assertEquals(listOf("You're on Oscar Schindler."), narrator.intros)
    }

    @Test
    fun `play after a pause part way through the story carries on without the intro`() {
        player.onStreet(lassalle, "Lassalle")
        narrator.reach(9)
        player.playPause()

        player.playPause()

        assertNull(narrator.intros.last())
    }

    @Test
    fun `play after a pause during the intro starts again with the intro`() {
        player.onStreet(lassalle, "Lassalle")
        player.playPause()

        player.playPause()

        assertEquals(lassalle.text to 0, narrator.spoken.last())
        assertEquals("You're on Lassalle, named after Ferdinand Lassalle.", narrator.intros.last())
    }

    @Test
    fun `playing a finished story again starts with the intro`() {
        player.onStreet(lassalle, "Lassalle")
        narrator.finish()

        player.playPause()

        assertEquals("You're on Lassalle, named after Ferdinand Lassalle.", narrator.intros.last())
    }

    /** Records what it was asked to say, and lets a test move the speech along. */
    private class FakeNarrator : Narrator {
        val spoken = mutableListOf<Pair<String, Int>>()
        val intros = mutableListOf<String?>()
        var stopped = false
        private var onProgress: (Int) -> Unit = {}
        private var onDone: () -> Unit = {}

        override fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spoken += text to from
            intros += intro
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

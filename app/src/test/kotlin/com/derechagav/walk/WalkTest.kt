package com.derechagav.walk

import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.streets.TestWalks
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Reading the street shapes needs Robolectric's org.json.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkTest {

    /** What a stand-in for text to speech was asked to say, and whether it's been stopped since. */
    private val spoken = mutableListOf<String>()
    private var stopped = false

    private val narrator = object : Narrator {
        override fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spoken += text
            stopped = false
        }

        override fun stop() {
            stopped = true
        }
    }

    /** Stories for the first two streets of the first walk. */
    private val stories = Stories.fromJson(
        matches = """{"streets": [
            {"street": "שדרות נורדאו", "entry": "נורדאו, מקס, ד\"ר", "match": "same name"},
            {"street": "דיזנגוף", "entry": "דיזנגוף, מאיר", "match": "checked"}
        ]}""",
        guide = """{"entries": [
            {"he_name": "נורדאו, מקס, ד\"ר", "name": "Max Nordau", "text": "A Zionist leader."},
            {"he_name": "דיזנגוף, מאיר", "name": "Meir Dizengoff", "text": "The first mayor."}
        ]}""",
    )

    /** The time now, for a stand-in clock, in milliseconds. */
    private var now = 1_000_000L

    private val walk = Walk(
        playback = Playback(narrator),
        loadStreets = { TestWalks.streetsAroundFirstWalk() },
        loadStories = { stories },
        clock = { now },
    )

    /** The first walk's fixes along Nordau, then down Dizengoff. */
    private val fixes = TestWalks.firstWalk()

    @Test
    fun `isn't in progress until it starts`() {
        assertFalse(walk.inProgress)

        runBlocking { walk.start() }

        assertTrue(walk.inProgress)
    }

    @Test
    fun `plays each street's story as you walk onto it`() {
        runBlocking { walk.start() }

        fixes.forEach(walk::onFix)

        assertEquals("A Zionist leader.", spoken.first())
        assertEquals("Max Nordau", walk.playback.nowPlaying?.story?.person)
    }

    @Test
    fun `plays nothing before it starts`() {
        fixes.forEach(walk::onFix)

        assertTrue(spoken.isEmpty())
        assertEquals(null, walk.playback.nowPlaying)
    }

    @Test
    fun `ending it stops the story, clears the player and plays nothing more`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        walk.end()
        fixes.drop(60).forEach(walk::onFix)

        assertFalse(walk.inProgress)
        assertTrue(stopped)
        assertEquals(null, walk.playback.nowPlaying)
        assertEquals(listOf("A Zionist leader."), spoken)
    }

    @Test
    fun `counts the whole minutes since it started`() {
        runBlocking { walk.start() }

        now += 12 * 60_000L + 59_000L

        assertEquals(12, walk.minutes())
    }

    @Test
    fun `counts the stories heard on this walk only`() {
        walk.playback.play(stories.forStreet("דיזנגוף")!!, "Dizengoff")
        walk.playback.skipForward()
        runBlocking { walk.start() }
        assertEquals(0, walk.storiesHeard)

        fixes.forEach(walk::onFix)

        assertEquals(1, walk.storiesHeard)
    }

    @Test
    fun `a new walk counts from nothing again`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)
        walk.end()
        now += 30 * 60_000L

        runBlocking { walk.start() }

        assertEquals(0, walk.storiesHeard)
        assertEquals(0, walk.minutes())
    }
}

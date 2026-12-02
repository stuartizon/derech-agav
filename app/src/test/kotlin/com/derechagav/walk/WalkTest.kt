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

    private val walk = Walk(
        playback = Playback(narrator),
        loadStreets = { TestWalks.streetsAroundFirstWalk() },
        loadStories = { stories },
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
    fun `ending it pauses the story and plays nothing more`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        walk.end()
        fixes.drop(60).forEach(walk::onFix)

        assertFalse(walk.inProgress)
        assertTrue(stopped)
        assertEquals(false, walk.playback.nowPlaying?.playing)
        assertEquals(listOf("A Zionist leader."), spoken)
    }
}

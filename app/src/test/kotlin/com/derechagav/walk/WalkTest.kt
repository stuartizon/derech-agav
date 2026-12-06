package com.derechagav.walk

import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.streets.Fix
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

    /** Stories for the first two streets of the first walk, and the two at the corner where it waits. */
    private val stories = Stories.fromJson(
        matches = """{"streets": [
            {"street": "שדרות נורדאו", "entry": "נורדאו, מקס, ד\"ר", "match": "same name"},
            {"street": "דיזנגוף", "entry": "דיזנגוף, מאיר", "match": "checked"},
            {"street": "שדרות דוד בן גוריון", "entry": "בן גוריון, דוד", "match": "checked"},
            {"street": "בן יהודה", "entry": "בן יהודה, אליעזר", "match": "checked"}
        ]}""",
        guide = """{"entries": [
            {"he_name": "נורדאו, מקס, ד\"ר", "name": "Max Nordau", "text": "A Zionist leader."},
            {"he_name": "דיזנגוף, מאיר", "name": "Meir Dizengoff", "text": "The first mayor."},
            {"he_name": "בן גוריון, דוד", "name": "David Ben-Gurion", "text": "The first prime minister."},
            {"he_name": "בן יהודה, אליעזר", "name": "Eliezer Ben-Yehuda", "text": "He revived Hebrew."}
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
    fun `counts no minutes before the first story`() {
        runBlocking { walk.start() }

        now += 5 * 60_000L

        assertEquals(0, walk.minutes())
    }

    @Test
    fun `counts the whole minutes since the first story started`() {
        runBlocking { walk.start() }
        now += 5 * 60_000L
        walkFixes(1000, 1012)
        walk.choose(walk.choices.first())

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
    fun `playing a story again doesn't count its street twice`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)
        val heard = walk.storiesHeard
        val story = walk.playback.nowPlaying!!

        walk.playback.play(story.story, story.street)
        walk.playback.play(story.story, story.street)

        assertEquals(heard, walk.storiesHeard)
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

    /** Feeds the walk the first walk's fixes from [from] up to [to], a second apart. */
    private fun walkFixes(from: Int, to: Int) = (from..to).forEach { i ->
        walk.onFix(fixes[i])
        now += 1_000L
    }

    @Test
    fun `started mid-block, it plays the street's story within seconds and takes the choices away`() {
        runBlocking { walk.start() }

        walkFixes(40, 55)

        assertEquals(listOf("A Zionist leader."), spoken)
        assertEquals(emptyList<StreetChoice>(), walk.choices)
    }

    @Test
    fun `started at a corner, it offers the streets there at once, and plays nothing`() {
        runBlocking { walk.start() }

        walkFixes(1000, 1000)

        assertEquals(
            setOf("Sderot David Ben Gurion", "Ben Yehuda"),
            walk.choices.map { it.street.nameEn }.toSet(),
        )
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun `the choices stay in the same order while you wait, so they don't move under your finger`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1000)
        val first = walk.choices

        (1001..1045).forEach { i ->
            walkFixes(i, i)
            assertEquals(first, walk.choices)
        }
    }

    @Test
    fun `offers only streets with a story`() {
        runBlocking { walk.start() }

        walkFixes(1000, 1012)

        assertTrue(walk.choices.all { stories.forStreet(it.street.name) == it.story })
    }

    @Test
    fun `choosing a street plays its story and takes the choices away`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1012)
        val benYehuda = walk.choices.first { it.street.nameEn == "Ben Yehuda" }

        walk.choose(benYehuda)

        assertEquals(listOf("He revived Hebrew."), spoken)
        assertEquals("Ben Yehuda", walk.playback.nowPlaying?.street)
        assertEquals(emptyList<StreetChoice>(), walk.choices)
    }

    @Test
    fun `once it's sure of the street, the choices go and its story plays`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1012)

        walkFixes(1013, 1070)

        assertEquals(emptyList<StreetChoice>(), walk.choices)
        assertEquals(listOf("He revived Hebrew."), spoken)
    }

    @Test
    fun `ending the walk takes the choices away`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1012)

        walk.end()

        assertEquals(emptyList<StreetChoice>(), walk.choices)
    }

    @Test
    fun `is finding where you are until the first fix`() {
        runBlocking { walk.start() }
        assertTrue(walk.finding)

        walkFixes(1000, 1000)

        assertFalse(walk.finding)
        assertFalse(walk.offStreet)
    }

    @Test
    fun `a fix far from any street says you're not on a street yet`() {
        runBlocking { walk.start() }

        walk.onFix(Fix(32.0, 34.0, accuracy = 5f, speed = 0f, bearing = null))

        assertFalse(walk.finding)
        assertTrue(walk.offStreet)
    }

    @Test
    fun `a fix too inaccurate to use is still finding where you are`() {
        runBlocking { walk.start() }

        walk.onFix(fixes[1000].copy(accuracy = 60f))

        assertTrue(walk.finding)
        assertFalse(walk.offStreet)
    }

    @Test
    fun `a fix too inaccurate to find the street still offers the streets around it`() {
        runBlocking { walk.start() }

        walk.onFix(fixes[1000].copy(accuracy = 60f))

        assertTrue(
            walk.choices.map { it.street.nameEn }.containsAll(listOf("Sderot David Ben Gurion", "Ben Yehuda")),
        )
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun `colors in each street as its story starts, with the one you're on as the current street`() {
        runBlocking { walk.start() }

        fixes.forEach(walk::onFix)

        assertEquals(setOf("שדרות נורדאו", "דיזנגוף"), walk.heardStreets)
        assertEquals("דיזנגוף", walk.currentStreet)
    }

    @Test
    fun `colors in a chosen street`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1000)

        walk.choose(walk.choices.first { it.street.nameEn == "Ben Yehuda" })

        assertEquals(setOf("בן יהודה"), walk.heardStreets)
        assertEquals("בן יהודה", walk.currentStreet)
    }

    @Test
    fun `heard streets stay colored in after the walk ends, with no current street`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)

        walk.end()

        assertEquals(setOf("שדרות נורדאו", "דיזנגוף"), walk.heardStreets)
        assertEquals(null, walk.currentStreet)
    }

    @Test
    fun `a street long-pressed on the map is colored in too`() {
        val street = TestWalks.streetsAroundFirstWalk().first { it.name == "דיזנגוף" }

        walk.playFromMap(street, stories.forStreet(street.name)!!)

        assertEquals("Meir Dizengoff", walk.playback.nowPlaying?.story?.person)
        assertEquals(setOf("דיזנגוף"), walk.heardStreets)
        assertEquals(null, walk.currentStreet)
    }

    @Test
    fun `says a street was added to your collection while its first story plays`() {
        runBlocking { walk.start() }
        assertFalse(walk.justAdded)

        walkFixes(40, 55)

        assertTrue(walk.justAdded)
    }

    @Test
    fun `doesn't say a street was added when its story plays again`() {
        val street = TestWalks.streetsAroundFirstWalk().first { it.name == "דיזנגוף" }
        val story = stories.forStreet(street.name)!!
        walk.playFromMap(street, story)

        walk.playFromMap(street, story)

        assertFalse(walk.justAdded)
    }

    @Test
    fun `stops saying a street was added once another story plays`() {
        val streets = TestWalks.streetsAroundFirstWalk()
        val dizengoff = streets.first { it.name == "דיזנגוף" }
        walk.playFromMap(dizengoff, stories.forStreet(dizengoff.name)!!)

        walk.playback.play(stories.forStreet("בן יהודה")!!, "Ben Yehuda")

        assertFalse(walk.justAdded)
    }
}

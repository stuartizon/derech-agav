package com.derechagav.walk

import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.stories.Story
import com.derechagav.stories.StoryImage
import com.derechagav.streets.Fix
import com.derechagav.streets.LatLon
import com.derechagav.streets.Street
import com.derechagav.streets.TestWalks
import com.derechagav.stories.recordedStories
import com.derechagav.stories.recordedStory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.joinAll
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate
import java.time.LocalDateTime
import java.time.ZoneId

// Reading the street shapes needs Robolectric's org.json.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkTest {

    /** What a fake narrator was asked to play, and whether it's been stopped since. */
    private val spoken = mutableListOf<String>()
    private var stopped = false

    private val narrator = object : Narrator {
        override fun speak(
            story: Story,
            fromMillis: Long,
            onPosition: (Long) -> Unit,
            onPaused: () -> Unit,
            onDone: () -> Unit,
        ) {
            spoken += story.text
            stopped = false
        }

        override fun stop() {
            stopped = true
        }
    }

    /** Stories for the first two streets of the first walk, and the two at the corner where it waits. */
    private val stories = recordedStories(
        """{"stories": [
            {"id": 1338, "name": "Max Nordau", "text": "A Zionist leader.", "streets": [425, 430]},
            {"id": 456, "name": "Meir Dizengoff", "text": "The first mayor.", "streets": [404]},
            {"id": 251, "name": "David Ben-Gurion", "text": "The first prime minister.", "streets": [537]},
            {"id": 262, "name": "Eliezer Ben-Yehuda", "text": "He revived Hebrew.", "streets": [510]}
        ]}""",
    )

    /** The time now, for a stand-in clock, in milliseconds. */
    private var now = 1_000_000L

    /** The file the walked streets are kept in, which a reopened app reads again. */
    private val walkedFile = File.createTempFile("walked-streets", ".json").also { it.delete() }

    /** The file the finished walks are kept in, which a reopened app reads again. */
    private val pastWalksFile = File.createTempFile("past-walks", ".json").also { it.delete() }

    private fun pastWalks() = PastWalks(pastWalksFile, CoroutineScope(Dispatchers.IO + storeJob))

    /** The walks saved on the phone, read as a reopened app would. */
    private fun savedWalks(): List<PastWalk> {
        closeApp()
        return runBlocking { pastWalks().all() }
    }

    /** Where the walked streets and finished walks are read and written, until the app closes. */
    private var storeJob = Job()

    /** Saving each walked street and finished walk, which the app finishes before it closes. */
    private val saves = Job()

    private fun newWalk() = Walk(
        playback = Playback(narrator),
        loadStreets = { TestWalks.streetsAroundFirstWalk() },
        loadStories = { stories },
        walked = WalkedStreets(walkedFile, CoroutineScope(Dispatchers.IO + storeJob)),
        pastWalks = pastWalks(),
        scope = CoroutineScope(Dispatchers.IO + saves),
        clock = { now },
        loadCityLimit = { TestWalks.cityAroundFirstWalk },
    )

    private val walk = newWalk()

    /** Closes the app once it has saved what it was saving, so another can read the same file. */
    private fun closeApp() = runBlocking {
        saves.children.toList().joinAll()
        storeJob.cancelAndJoin()
        storeJob = Job()
    }

    @After
    fun closeStore() = storeJob.cancel()

    /** The first walk's fixes along Nordau, then down Dizengoff. */
    private val fixes = TestWalks.firstWalk()

    @Test
    fun `loads the stories afresh for each walk, so updated stories play from the next walk`() {
        var loads = 0
        val counting = Walk(
            playback = Playback(narrator),
            loadStreets = { TestWalks.streetsAroundFirstWalk() },
            loadStories = { loads++; stories },
            walked = WalkedStreets(walkedFile, CoroutineScope(Dispatchers.IO + storeJob)),
            pastWalks = pastWalks(),
            scope = CoroutineScope(Dispatchers.IO + saves),
            clock = { now },
        )

        runBlocking { counting.start() }
        counting.end()
        runBlocking { counting.start() }

        assertEquals(2, loads)
    }

    /** A walk whose stories are whatever [current] says when it loads them, as if updated on the phone. */
    private fun walkTelling(current: () -> Stories) = Walk(
        playback = Playback(narrator),
        loadStreets = { TestWalks.streetsAroundFirstWalk() },
        loadStories = { current() },
        walked = WalkedStreets(walkedFile, CoroutineScope(Dispatchers.IO + storeJob)),
        pastWalks = pastWalks(),
        scope = CoroutineScope(Dispatchers.IO + saves),
        clock = { now },
    )

    private val newerStories = recordedStories(
        """{"stories": [{"id": 1338, "name": "Dr. Max Nordau", "text": "A Zionist leader.", "streets": [425, 430]}]}""",
    )

    @Test
    fun `between walks, switches to newer stories`() {
        var current = stories
        val walk = walkTelling { current }
        runBlocking { walk.refreshStories() }
        assertEquals(stories, walk.stories)

        current = newerStories
        runBlocking { walk.refreshStories() }

        assertEquals(newerStories, walk.stories)
    }

    @Test
    fun `never switches to newer stories during a walk, or while its summary shows`() {
        var current = stories
        val walk = walkTelling { current }
        runBlocking { walk.start() }
        current = newerStories

        runBlocking { walk.refreshStories() }
        assertEquals(stories, walk.stories)

        fixes.take(60).forEach(walk::onFix)
        walk.end()
        runBlocking { walk.refreshStories() }
        assertEquals(stories, walk.stories)

        walk.dismissSummary()
        runBlocking { walk.refreshStories() }
        assertEquals(newerStories, walk.stories)
    }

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
        assertEquals("Max Nordau", walk.playback.nowPlaying?.story?.name)
    }

    @Test
    fun `knows when you've walked out of the city, and when you're back`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        assertFalse(walk.outside)

        TestWalks.inRamatGan(seconds = 5).forEach(walk::onFix)
        assertTrue(walk.outside)

        fixes.drop(60).forEach(walk::onFix)
        assertFalse(walk.outside)
    }

    @Test
    fun `outside the city, the story you're hearing carries on and no new one starts`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        TestWalks.inRamatGan(seconds = 30).forEach(walk::onFix)

        assertEquals(listOf("A Zionist leader."), spoken)
        assertFalse(stopped)
        assertEquals(listOf("Max Nordau"), walkStoryNames())
    }

    @Test
    fun `back in the city, stories play again as you walk onto streets`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        TestWalks.inRamatGan(seconds = 30).forEach(walk::onFix)

        fixes.drop(60).forEach(walk::onFix)

        assertTrue("Meir Dizengoff" in walkStoryNames())
    }

    /** The names on the walk's list of stories, in the order you walked onto their streets. */
    private fun walkStoryNames() = walk.playback.nowPlaying?.walkStories.orEmpty().map { it.story.name }

    @Test
    fun `a sudden jump to another city counts as being outside, and doesn't move you there`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        // A wild fix in Haifa, between ones on Nordau.
        walk.onFix(Fix(32.7940, 34.9896, accuracy = 8f, speed = 1.2f, bearing = 90f))
        assertTrue(walk.outside)
        fixes.drop(60).forEach(walk::onFix)

        assertFalse(walk.outside)
        assertTrue("Meir Dizengoff" in walkStoryNames())
    }

    @Test
    fun `isn't outside the city before it starts or once it's ended`() {
        TestWalks.inRamatGan(seconds = 5).forEach(walk::onFix)
        assertFalse(walk.outside)

        runBlocking { walk.start() }
        TestWalks.inRamatGan(seconds = 5).forEach(walk::onFix)
        walk.end()

        assertFalse(walk.outside)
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
        walk.playback.play(stories.forStreet(TestWalks.streetsAroundFirstWalk().first { it.name == "דיזנגוף" })!!, "Dizengoff")
        walk.playback.seekTo(1f)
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

        walk.playback.play(story.story, story.street, story.streetId)
        walk.playback.play(story.story, story.street, story.streetId)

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

    @Test
    fun `ending a walk sums it up, with the minutes since the first story, streets walked and new stories`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.playback.play(stories.forStreet(street(510))!!, "Ben Yehuda", 510)
        now += 25 * 60_000L

        walk.end()

        val summary = walk.summary!!
        assertEquals(25, summary.minutes)
        assertEquals(2, summary.streets)
        assertEquals(listOf("Max Nordau", "Eliezer Ben-Yehuda"), summary.newStories.map { it.name })
    }

    @Test
    fun `the summary counts every street walked, even those whose story never started`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)

        walk.end()

        val summary = walk.summary!!
        assertEquals(5, summary.streets)
        assertEquals(listOf("Max Nordau"), summary.newStories.map { it.name })
    }

    @Test
    fun `a street walked on an earlier walk counts as walked, but adds no new story`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()
        walk.dismissSummary()

        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()

        val summary = walk.summary!!
        assertEquals(1, summary.streets)
        assertEquals(emptyList<Story>(), summary.newStories)
    }

    @Test
    fun `a new street whose story has another street walked before counts as walked, but adds no new story`() {
        runBlocking { WalkedStreets(walkedFile, CoroutineScope(Dispatchers.IO + storeJob)).add(430, LocalDate.of(2026, 12, 1)) }
        closeApp()
        val walk = newWalk()
        runBlocking { walk.loadWalked() }

        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()

        val summary = walk.summary!!
        assertEquals(1, summary.streets)
        assertEquals(emptyList<Story>(), summary.newStories)
    }

    @Test
    fun `ending a walk before its first story sums up nothing`() {
        runBlocking { walk.start() }

        walk.end()

        assertNull(walk.summary)
    }

    /** Walks along Nordau, whose story starts, and pauses it, as it would otherwise play on. */
    private fun walkAndPause() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.playback.pause()
    }

    @Test
    fun `times out once you've stayed in one place for 20 minutes`() {
        walkAndPause()

        now += 19 * MINUTE
        walk.onFix(fixes[59])
        assertFalse(walk.endIfTimedOut())
        assertTrue(walk.inProgress)

        now += MINUTE
        assertTrue(walk.endIfTimedOut())
        assertFalse(walk.inProgress)
        assertTrue(walk.summary!!.timedOut)
    }

    @Test
    fun `a walk that times out is saved like any other`() {
        walkAndPause()
        now += 20 * MINUTE

        assertTrue(walk.endIfTimedOut())

        assertEquals(20, savedWalks().single().minutes)
    }

    @Test
    fun `moving more than 100 m starts the 20 minutes again`() {
        walkAndPause()
        now += 15 * MINUTE

        walk.onFix(fixes[200])
        now += 15 * MINUTE

        assertFalse(walk.endIfTimedOut())
        assertEquals(5 * MINUTE, walk.millisUntilTimeout())
    }

    @Test
    fun `times out after 20 minutes without a usable fix`() {
        walkAndPause()
        now += 10 * MINUTE
        walk.onFix(fixes[200].copy(accuracy = 80f))
        now += 10 * MINUTE

        assertTrue(walk.endIfTimedOut())
    }

    @Test
    fun `moving outside the city still counts as moving`() {
        walkAndPause()
        now += 15 * MINUTE
        walk.onFix(TestWalks.inRamatGan(seconds = 1).single())
        now += 15 * MINUTE

        assertFalse(walk.endIfTimedOut())
    }

    @Test
    fun `the 20 minutes only start once a story stops playing`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        now += 25 * MINUTE

        assertFalse(walk.endIfTimedOut())
        assertEquals(20 * MINUTE, walk.millisUntilTimeout())

        walk.playback.pause()
        now += 19 * MINUTE
        assertFalse(walk.endIfTimedOut())

        now += MINUTE
        assertTrue(walk.endIfTimedOut())
    }

    @Test
    fun `playing a story on starts the 20 minutes again, though you haven't moved`() {
        walkAndPause()
        now += 15 * MINUTE
        walk.playback.playPause()
        walk.playback.pause()
        now += 15 * MINUTE

        assertFalse(walk.endIfTimedOut())
        assertEquals(5 * MINUTE, walk.millisUntilTimeout())

        now += 5 * MINUTE
        assertTrue(walk.endIfTimedOut())
    }

    @Test
    fun `a walk that timed out counts all its minutes, those standing still too`() {
        walkAndPause()
        now += 10 * MINUTE
        walk.onFix(fixes[200])
        now += 20 * MINUTE

        walk.endIfTimedOut()

        assertEquals(30, walk.summary!!.minutes)
    }

    @Test
    fun `a walk that timed out before any story sums up nothing`() {
        runBlocking { walk.start() }
        now += 20 * MINUTE

        assertTrue(walk.endIfTimedOut())

        assertNull(walk.summary)
    }

    @Test
    fun `ending a walk yourself doesn't say it timed out`() {
        walkAndPause()

        walk.end()

        assertFalse(walk.summary!!.timedOut)
    }

    @Test
    fun `ending a walk saves the day it started, its minutes, every street walked and the new stories`() {
        val evening = LocalDateTime.of(2026, 12, 29, 23, 50)
        now = evening.atZone(ZoneId.systemDefault()).toInstant().toEpochMilli()
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)
        now += 25 * 60_000L

        walk.end()

        val saved = savedWalks().single()
        assertEquals(LocalDate.of(2026, 12, 29), saved.day)
        assertEquals(25, saved.minutes)
        assertEquals(5, saved.streets.distinct().size)
        assertEquals(listOf(1338), saved.newStories)
    }

    @Test
    fun `saves a walk with no new stories too`() {
        repeat(2) {
            runBlocking { walk.start() }
            fixes.take(60).forEach(walk::onFix)
            walk.end()
            runBlocking { saves.children.toList().joinAll() }
        }

        assertEquals(listOf(listOf(1338), emptyList()), savedWalks().map { it.newStories })
    }

    @Test
    fun `ending a walk before its first story saves nothing`() {
        runBlocking { walk.start() }

        walk.end()

        assertEquals(emptyList<PastWalk>(), savedWalks())
    }

    @Test
    fun `resetting progress clears the saved walks, the one in progress included`() {
        repeat(2) {
            runBlocking { walk.start() }
            fixes.take(60).forEach(walk::onFix)
            if (it == 0) walk.end()
        }

        runBlocking { walk.resetProgress() }

        assertEquals(emptyList<PastWalk>(), savedWalks())
    }

    @Test
    fun `the summary goes once dismissed`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()

        walk.dismissSummary()

        assertNull(walk.summary)
    }

    @Test
    fun `starting a walk takes away the last one's summary`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()

        runBlocking { walk.start() }

        assertNull(walk.summary)
    }

    @Test
    fun `resetting progress during a walk ends it without a summary`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        runBlocking { walk.resetProgress() }

        assertNull(walk.summary)
    }

    @Test
    fun `the summary's faces put the stories with images first`() {
        val noImage = recordedStory(id = 1, name = "Moses ibn Ezra", text = "A poet.")
        val dizengoff = recordedStory(id = 2, name = "Meir Dizengoff", text = "The first mayor.").copy(image = StoryImage("file:///2.webp"))
        val bialik = recordedStory(id = 3, name = "Hayim Nahman Bialik", text = "A poet.").copy(image = StoryImage("file:///3.webp"))

        val summary = WalkSummary(minutes = 30, streets = 3, newStories = listOf(noImage, dizengoff, bialik))

        assertEquals(listOf(dizengoff, bialik, noImage), summary.faces)
    }

    /** The street of the first walk with this [id]. */
    private fun street(id: Int) = TestWalks.streetsAroundFirstWalk().first { it.id == id }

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

        assertTrue(walk.choices.all { stories.forStreet(it.street) == it.story })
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

        // In the city, but far from the streets around the first walk.
        walk.onFix(Fix(32.075, 34.795, accuracy = 5f, speed = 0f, bearing = null))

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
    fun `a fix too inaccurate to find the street offers no streets`() {
        runBlocking { walk.start() }

        walk.onFix(fixes[1000].copy(accuracy = 60f))

        assertTrue(walk.choices.isEmpty())
        assertTrue(spoken.isEmpty())
    }

    @Test
    fun `colors in a street as its story starts`() {
        runBlocking { walk.start() }

        fixes.take(60).forEach(walk::onFix)

        assertEquals(setOf(425), walk.visitedStreets)
    }

    @Test
    fun `colors in a chosen street`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1000)

        walk.choose(walk.choices.first { it.street.nameEn == "Ben Yehuda" })

        assertEquals(setOf(510), walk.visitedStreets)
    }

    @Test
    fun `visited streets stay colored in after the walk ends`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)

        walk.end()

        assertEquals(setOf(425), walk.visitedStreets)
    }

    @Test
    fun `walked streets stay colored in after the app closes and opens again`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        closeApp()

        val reopened = newWalk()
        runBlocking { reopened.loadWalked() }

        assertEquals(setOf(425), reopened.visitedStreets)
    }

    @Test
    fun `a chosen street stays colored in after the app closes and opens again`() {
        runBlocking { walk.start() }
        walkFixes(1000, 1000)
        walk.choose(walk.choices.first { it.street.nameEn == "Ben Yehuda" })
        closeApp()

        val reopened = newWalk()
        runBlocking { reopened.loadWalked() }

        assertEquals(setOf(510), reopened.visitedStreets)
    }

    @Test
    fun `resetting progress uncolors the streets walked since the app opened`() {
        runBlocking { walk.start() }
        fixes.forEach(walk::onFix)
        walk.end()

        runBlocking { walk.resetProgress() }

        assertEquals(emptySet<Int>(), walk.visitedStreets)
    }

    @Test
    fun `resetting progress uncolors the streets walked before, and they stay uncolored after the app opens again`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        closeApp()
        val reopened = newWalk()
        runBlocking { reopened.loadWalked() }

        runBlocking { reopened.resetProgress() }
        closeApp()
        val reopenedAgain = newWalk()
        runBlocking { reopenedAgain.loadWalked() }

        assertEquals(emptySet<Int>(), reopened.visitedStreets)
        assertEquals(emptySet<Int>(), reopenedAgain.visitedStreets)
    }

    @Test
    fun `resetting progress during a walk ends it and uncolors its streets`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)

        runBlocking { walk.resetProgress() }

        assertFalse(walk.inProgress)
        assertEquals(emptySet<Int>(), walk.visitedStreets)
    }

    @Test
    fun `a street walked after resetting progress is colored in again`() {
        runBlocking { walk.start() }
        fixes.take(60).forEach(walk::onFix)
        walk.end()
        runBlocking { walk.resetProgress() }

        runBlocking { walk.start() }
        walkFixes(1000, 1000)
        walk.choose(walk.choices.first { it.street.nameEn == "Ben Yehuda" })

        assertEquals(setOf(510), walk.visitedStreets)
    }

    @Test
    fun `walking one of two places with the same name colors in only that one, and it stays so`() {
        val bialik = Street("ביאליק", "Bialik", listOf(listOf(LatLon(32.0720, 34.7705), LatLon(32.0730, 34.7710))), id = 1137)
        val otherBialik = bialik.copy(lines = listOf(listOf(LatLon(32.0890, 34.8015), LatLon(32.0895, 34.8020))), id = 100500)
        val bialikStories = recordedStories(
            """{"stories": [{"id": 1, "name": "Chaim Nachman Bialik", "text": "A poet.", "streets": [1137, 100500]}]}""",
        )
        fun bialikWalk() = Walk(
            playback = Playback(narrator),
            loadStreets = { listOf(bialik, otherBialik) },
            loadStories = { bialikStories },
            walked = WalkedStreets(walkedFile, CoroutineScope(Dispatchers.IO + storeJob)),
            pastWalks = pastWalks(),
            scope = CoroutineScope(Dispatchers.IO + saves),
            clock = { now },
        )
        val walk = bialikWalk()
        runBlocking { walk.start() }

        walk.choose(StreetChoice(bialik, bialikStories.forStreet(bialik)!!))
        walk.end()
        closeApp()
        val reopened = bialikWalk()
        runBlocking { reopened.loadWalked() }

        assertEquals(setOf(1137), walk.visitedStreets)
        assertEquals(setOf(1137), reopened.visitedStreets)
    }

    private companion object {
        /** A minute, in milliseconds. */
        const val MINUTE = 60_000L
    }
}

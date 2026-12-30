package com.derechagav

import android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.app.NotificationManager
import android.content.pm.PackageManager
import android.location.Location
import android.location.LocationManager
import android.os.SystemClock
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.click
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsEnabled
import androidx.compose.ui.test.assertIsNotDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.assertIsOff
import androidx.compose.ui.test.assertIsOn
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performImeAction
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.isToggleable
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.test.swipeLeft
import androidx.compose.ui.test.swipeRight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.width
import androidx.core.view.WindowCompat
import androidx.lifecycle.Lifecycle
import com.derechagav.map.CentreOnMe
import android.Manifest.permission.POST_NOTIFICATIONS
import com.derechagav.stories.Narrator
import com.derechagav.stories.Story
import com.derechagav.stories.Playback
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryUpdate
import com.derechagav.stories.StoryDownloads
import com.derechagav.streets.CityLimit
import com.derechagav.streets.Fix
import com.derechagav.streets.LatLon
import com.derechagav.streets.Street
import com.derechagav.walk.PastWalks
import com.derechagav.walk.notifyWalkTimedOut
import com.derechagav.walk.Walk
import com.derechagav.walk.WalkService
import com.derechagav.walk.WalkedStreets
import com.derechagav.stories.recordedStories
import com.derechagav.stories.recordedStory
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotSame
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import org.robolectric.util.ReflectionHelpers
import java.io.File
import java.time.LocalDate

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppScreensTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Whether the map was last asked to show where the user is. */
    private var mapShowsLocation = false

    /** How many times the map has been asked to move to where the user is. */
    private var mapCentreRequests = 0

    /** The visited streets the map was last asked to color in. */
    private var mapVisited = emptySet<Int>()

    // MapLibre draws with OpenGL, which Robolectric can't run, so tests use a stand-in.
    private val standInMap = @Composable { modifier: Modifier, showMyLocation: Boolean, centreOnMe: CentreOnMe, visited: Set<Int> ->
        mapShowsLocation = showMyLocation
        mapVisited = visited
        LaunchedEffect(centreOnMe) { centreOnMe.requests.collect { mapCentreRequests++ } }
        Box(modifier.testTag("map"))
    }

    /** Dizengoff, running north from Dizengoff Square, and a street with no story beside it. */
    private val dizengoff = Street(
        name = "דיזנגוף",
        nameEn = "Dizengoff",
        lines = listOf(listOf(LatLon(32.0779, 34.7742), LatLon(32.0800, 34.7742))),
        id = 404,
        neighborhoods = listOf("Lev HaIr"),
    )
    private val noStory = Street(
        name = "1063",
        nameEn = null,
        lines = listOf(listOf(LatLon(32.0779, 34.7745), LatLon(32.0800, 34.7745))),
    )

    /** A stand-in for the city limit: a box around the middle of Tel Aviv, with Dizengoff inside. */
    private val centralTelAviv = CityLimit(
        listOf(listOf(listOf(LatLon(32.06, 34.76), LatLon(32.06, 34.79), LatLon(32.09, 34.79), LatLon(32.09, 34.76), LatLon(32.06, 34.76)))),
    )

    /** The stories, from a small stand-in for the guide. */
    private val standInStories = recordedStories(
        """{"stories": [{"id": 456, "name": "Meir Dizengoff", "text": "The first mayor.", "streets": [404]}]}""",
    )

    /** Newer stories, which name Dizengoff differently, so tests can tell which are showing. */
    private val newerStories = recordedStories(
        """{"stories": [{"id": 456, "name": "Mayor Dizengoff", "text": "The first mayor.", "streets": [404]}]}""",
    )

    /** The stories a walk or the app opening loads: the newest that have downloaded. */
    private var phoneStories = standInStories

    /** How long Dizengoff's fake recording is: its text, read at 15 characters a second. */
    private val dizengoffRecordingMillis = "The first mayor.".length * 1000 / 15.0

    /** What a fake narrator was asked to play. */
    private val spoken = mutableListOf<String>()

    /** Where in its recording, in milliseconds, the fake narrator was asked to play each from. */
    private val playedFrom = mutableListOf<Long>()

    private val standInNarrator = object : Narrator {
        override fun speak(
            story: Story,
            fromMillis: Long,
            onPosition: (Long) -> Unit,
            onPaused: () -> Unit,
            onDone: () -> Unit,
        ) {
            spoken += story.text
            playedFrom += fromMillis
        }

        override fun stop() {}
    }

    /** The time now, for a stand-in clock, in milliseconds. */
    private var now = 1_000_000L

    /** Where the walked streets are kept, in a file of the test's own. */
    private val storeJob = Job()
    private val walked = WalkedStreets(
        File.createTempFile("walked-streets", ".json").also { it.delete() },
        CoroutineScope(Dispatchers.IO + storeJob),
    )

    @After
    fun closeStore() = storeJob.cancel()

    /** The walk, with the stand-ins. */
    private val walk = Walk(
        playback = Playback(standInNarrator),
        loadStreets = { listOf(dizengoff, noStory) },
        loadStories = { phoneStories },
        walked = walked,
        pastWalks = PastWalks(File.createTempFile("past-walks", ".json").also { it.delete() }, CoroutineScope(Dispatchers.IO + storeJob)),
        scope = CoroutineScope(Dispatchers.IO + Job()),
        clock = { now },
        loadCityLimit = { centralTelAviv },
    )

    /** Plays stories opened from their cards, away from a walk. */
    private val replays = Playback(standInNarrator)

    /** The story download, a stand-in that's already done unless a test says otherwise. */
    private val downloads = StandInDownloads(StoryDownloadStatus.Done)

    private val activity get() = composeRule.activity
    private val app get() = activity.application

    private fun openMap() {
        composeRule.setContent {
            AppScreens(
                map = standInMap,
                walk = { walk },
                downloads = { downloads },
                replays = { replays },
            )
        }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.waitForIdle()
    }

    /**
     * Declines the location request. Android says it would show its prompt again after a first
     * refusal, and not after a second refusal, or once it has stopped showing the prompt and
     * answers by itself.
     */
    private fun decline(promptAgain: Boolean) {
        shadowOf(activity.packageManager).setShouldShowRequestPermissionRationale(ACCESS_FINE_LOCATION, promptAgain)
        answerLocationPrompt()
    }

    private fun leaveAndComeBack() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    private fun settingsOpened() = generateSequence { shadowOf(activity).nextStartedActivity }
        .any { it.action == Settings.ACTION_APPLICATION_DETAILS_SETTINGS }

    /** Answers the system's location prompt, as the user would. */
    private fun answerLocationPrompt(vararg granted: String) = answerPrompt(*granted)

    /** Answers the system's last permission prompt, granting [granted], as the user would. */
    private fun answerPrompt(vararg granted: String) {
        val request = shadowOf(activity).lastRequestedPermission
        shadowOf(app).grantPermissions(*granted)
        val results = request.requestedPermissions
            .map { if (it in granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED }
            .toIntArray()
        @Suppress("DEPRECATION")
        activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, results)
        // Android clears this when it delivers an answer itself. Left set, the next request is
        // answered at once with nothing, as if one were still showing.
        ReflectionHelpers.setField(activity, "mHasCurrentPermissionsRequest", false)
        composeRule.waitForIdle()
    }

    @Test
    fun `starts on onboarding`() {
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }

        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        composeRule.onAllNodesWithTag("map").assertCountEquals(0)
    }

    @Test
    fun `get started opens the map`() {
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }

        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithTag("map").assertIsDisplayed()
        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
    }

    @Test
    fun `once the stories have started downloading, the app opens on the map`() {
        downloads.started.value = true
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }

        composeRule.onNodeWithTag("map").assertIsDisplayed()
        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
    }

    @Test
    fun `shows neither onboarding nor the map until it knows whether the stories have started downloading`() {
        downloads.started.value = null
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }

        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
        composeRule.onAllNodesWithTag("map").assertCountEquals(0)
    }

    @Test
    fun `the map credits OpenStreetMap when it opens, then the credit fades`() {
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Map credits").assertCountEquals(0)

        composeRule.mainClock.advanceTimeBy(6_000)

        composeRule.onAllNodesWithText("© OpenStreetMap contributors").assertCountEquals(0)
    }

    @Test
    fun `touching the map fades the OpenStreetMap credit at once`() {
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed()

        composeRule.onNodeWithTag("map").performTouchInput { down(center); up() }
        composeRule.mainClock.advanceTimeBy(1_000)

        composeRule.onAllNodesWithText("© OpenStreetMap contributors").assertCountEquals(0)
    }

    @Test
    fun `the map asks for location behind a banner`() {
        openMap()

        composeRule.onNodeWithText("Allow precise location").assertIsDisplayed()
        composeRule.onNodeWithText("Show where you are on the map").assertIsDisplayed()
        assertNull(shadowOf(activity).lastRequestedPermission)
        assertFalse(mapShowsLocation)
    }

    @Test
    fun `allow asks for location while using the app, precise or approximate`() {
        openMap()

        composeRule.onNodeWithText("Allow").performClick()

        val requested = shadowOf(activity).lastRequestedPermission.requestedPermissions.toSet()
        assertEquals(setOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION), requested)
    }

    @Test
    fun `once allowed, the map shows where you are`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()

        answerLocationPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        assertTrue(mapShowsLocation)
        composeRule.onAllNodesWithText("Allow precise location").assertCountEquals(0)
    }

    @Test
    fun `approximate location shows no dot, because it could be in the wrong neighbourhood`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()

        answerLocationPrompt(ACCESS_COARSE_LOCATION)

        assertFalse(mapShowsLocation)
    }

    @Test
    fun `with approximate location from before, the banner asks again for precise`() {
        shadowOf(app).grantPermissions(ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Allow").performClick()
        answerLocationPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        assertTrue(mapShowsLocation)
    }

    @Test
    fun `the banner has only an allow button, with no way to dismiss it`() {
        openMap()

        composeRule.onAllNodesWithContentDescription("Not now").assertCountEquals(0)
    }

    @Test
    fun `declining in the system prompt keeps the banner, and shows no location`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()

        answerLocationPrompt()

        assertFalse(mapShowsLocation)
        composeRule.onNodeWithText("Allow precise location").assertIsDisplayed()
    }

    @Test
    fun `after declining once, allow asks again`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()
        decline(promptAgain = true)
        val firstRequest = shadowOf(activity).lastRequestedPermission

        composeRule.onNodeWithText("Allow").performClick()

        assertNotSame(firstRequest, shadowOf(activity).lastRequestedPermission)
        assertFalse(settingsOpened())
    }

    @Test
    fun `declining a second time doesn't open settings straight away`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()
        decline(promptAgain = true)
        composeRule.onNodeWithText("Allow").performClick()

        decline(promptAgain = false)

        assertFalse(settingsOpened())
    }

    @Test
    fun `after a one-time permission runs out, allow asks again rather than opening settings`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()
        answerLocationPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        shadowOf(app).denyPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        leaveAndComeBack()

        composeRule.onNodeWithText("Allow").performClick()
        answerLocationPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        assertFalse(settingsOpened())
        assertTrue(mapShowsLocation)
    }

    @Test
    fun `once Android stops showing its prompt, allow opens the app's settings`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()
        decline(promptAgain = true)
        composeRule.onNodeWithText("Allow").performClick()
        decline(promptAgain = false)
        composeRule.onNodeWithText("Allow").performClick()

        decline(promptAgain = false)

        val settings = shadowOf(activity).nextStartedActivity
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, settings.action)
        assertEquals("package:${activity.packageName}", settings.dataString)
    }

    @Test
    fun `if location is already allowed, the map shows where you are without asking`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        openMap()

        assertTrue(mapShowsLocation)
        composeRule.onAllNodesWithText("Allow precise location").assertCountEquals(0)
    }

    /** Starts a walk, hears Dizengoff's story on it, and minimizes the full player to the mini player. */
    private fun hearDizengoffAndMinimize() {
        startWalk()
        hearDizengoff()
        composeRule.onNodeWithContentDescription("Minimize").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `pause in the mini player pauses the story`() {
        hearDizengoffAndMinimize()

        composeRule.onNodeWithContentDescription("Pause").performClick()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    /** A second story, for a street the walk passes after Dizengoff. */
    private val lassalle = recordedStory(1148, "Ferdinand Lassalle", "A German socialist.")

    /** Hears Dizengoff's story on a walk, minimizes it, then walks onto Lassalle while it plays. */
    private fun hearDizengoffThenWalkOntoLassalle() {
        hearDizengoffAndMinimize()
        composeRule.runOnIdle { walk.playback.onStreet(lassalle, "Lassalle") }
        composeRule.waitForIdle()
    }

    @Test
    fun `swiping the mini player left plays the next story`() {
        hearDizengoffThenWalkOntoLassalle()

        composeRule.onNodeWithTag("mini player").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals("A German socialist.", spoken.last())
        composeRule.onNodeWithText("Ferdinand Lassalle").assertIsDisplayed()
    }

    @Test
    fun `swiping the mini player right plays the previous story`() {
        hearDizengoffThenWalkOntoLassalle()
        composeRule.runOnIdle { walk.playback.next() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mini player").performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        assertEquals("The first mayor.", spoken.last())
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `swiping the mini player past the newest story springs back`() {
        hearDizengoffAndMinimize()
        val spokenBefore = spoken.size

        composeRule.onNodeWithTag("mini player").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(spokenBefore, spoken.size)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `the mini player moves on to the next story when it starts by itself`() {
        hearDizengoffThenWalkOntoLassalle()

        composeRule.runOnIdle { walk.playback.next() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Ferdinand Lassalle").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsNotDisplayed()
    }

    /** Hears Dizengoff's story on a walk, minimizes it, then taps the mini player. */
    private fun openFullPlayer() {
        hearDizengoffAndMinimize()
        composeRule.onNodeWithText("Meir Dizengoff").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `tapping the mini player opens the story in the full player`() {
        openFullPlayer()

        composeRule.onNodeWithTag("full player").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Minimize").assertIsDisplayed()
        composeRule.onNodeWithText("The first mayor.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `the minimize button takes the story back to the mini player`() {
        openFullPlayer()

        composeRule.onNodeWithContentDescription("Minimize").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `back takes the full player back to the mini player`() {
        openFullPlayer()

        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `swiping the full player down takes it back to the mini player`() {
        openFullPlayer()

        composeRule.onNodeWithTag("full player").performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    /** Hears Dizengoff's story on a walk, walks onto Lassalle while it plays, and opens the full player. */
    private fun openFullPlayerWithLassalleNext() {
        hearDizengoffThenWalkOntoLassalle()
        composeRule.onNodeWithText("Meir Dizengoff").performClick()
        composeRule.waitForIdle()
    }

    /** The initials on the full player's portrait, while there are no portraits. */
    private fun portraitInitials(initials: String) =
        composeRule.onNode(hasText(initials) and hasAnyAncestor(hasTestTag("portrait")))

    @Test
    fun `swiping the portrait left plays the next story`() {
        openFullPlayerWithLassalleNext()

        composeRule.onNodeWithTag("portrait").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals("A German socialist.", spoken.last())
        portraitInitials("FL").assertIsDisplayed()
    }

    @Test
    fun `swiping the portrait right plays the previous story`() {
        openFullPlayerWithLassalleNext()
        composeRule.runOnIdle { walk.playback.next() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("portrait").performTouchInput { swipeRight() }
        composeRule.waitForIdle()

        assertEquals("The first mayor.", spoken.last())
        portraitInitials("MD").assertIsDisplayed()
    }

    @Test
    fun `swiping the portrait past the newest story springs back`() {
        openFullPlayer()
        val spokenBefore = spoken.size

        composeRule.onNodeWithTag("portrait").performTouchInput { swipeLeft() }
        composeRule.waitForIdle()

        assertEquals(spokenBefore, spoken.size)
        portraitInitials("MD").assertIsDisplayed()
    }

    @Test
    fun `the portrait slides on to the next story when it starts by itself`() {
        openFullPlayerWithLassalleNext()

        composeRule.runOnIdle { walk.playback.next() }
        composeRule.waitForIdle()

        portraitInitials("FL").assertIsDisplayed()
        portraitInitials("MD").assertIsNotDisplayed()
    }

    @Test
    fun `swiping down on the portrait still takes the full player back to the mini player`() {
        openFullPlayerWithLassalleNext()

        composeRule.onNodeWithTag("portrait").performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
    }

    @Test
    fun `the full player follows the finger down`() {
        openFullPlayer()

        composeRule.onNodeWithTag("full player").performTouchInput {
            down(center)
            moveBy(Offset(0f, 100f))
            moveBy(Offset(0f, 200f))
        }
        composeRule.waitForIdle()

        val top = composeRule.onNodeWithTag("full player").getBoundsInRoot().top
        assertTrue("full player top is $top", top > 50.dp)
    }

    private val statusBar get() = WindowCompat.getInsetsController(activity.window, activity.window.decorView)

    @Test
    fun `the status bar's icons are white only while the colored full player is behind them`() {
        activity.runOnUiThread { statusBar.isAppearanceLightStatusBars = true }
        startWalk()
        assertTrue("dark on sand, before the first story", statusBar.isAppearanceLightStatusBars)

        hearDizengoff()
        assertFalse("white on the full player's color", statusBar.isAppearanceLightStatusBars)

        composeRule.onNodeWithContentDescription("Minimize").performClick()
        composeRule.waitForIdle()
        assertTrue("dark on the map", statusBar.isAppearanceLightStatusBars)
    }

    @Test
    fun `the status bar's icons are dark on About opened over the full player`() {
        activity.runOnUiThread { statusBar.isAppearanceLightStatusBars = true }
        var askedToOpenAbout by mutableStateOf(false)
        composeRule.setContent {
            AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }, openAbout = askedToOpenAbout)
        }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.waitForIdle()
        runBlocking { walk.start() }
        composeRule.waitForIdle()
        hearDizengoff()

        askedToOpenAbout = true
        composeRule.waitForIdle()

        assertTrue(statusBar.isAppearanceLightStatusBars)
    }

    @Test
    fun `pause in the full player pauses the story`() {
        openFullPlayer()

        // Scrolled only as far as the button, End walk would cover it, so scroll on to the text.
        composeRule.onNodeWithText("The first mayor.").performScrollTo()
        composeRule.onNodeWithContentDescription("Pause").performClick()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    @Test
    fun `previous in the full player on the walk's first story starts it again`() {
        openFullPlayer()
        val spokenBefore = spoken.size

        composeRule.onNodeWithContentDescription("Previous").performScrollTo().performClick()

        assertEquals(spokenBefore + 1, spoken.size)
        assertEquals(0L, playedFrom.last())
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `previous in the full player starts a paused story playing again from the start`() {
        openFullPlayer()
        composeRule.onNodeWithText("The first mayor.").performScrollTo()
        composeRule.onNodeWithContentDescription("Pause").performClick()

        composeRule.onNodeWithContentDescription("Previous").performScrollTo().performClick()

        assertEquals(0L, playedFrom.last())
        composeRule.onNodeWithContentDescription("Pause").assertExists()
    }

    @Test
    fun `next on the newest story skips to its end`() {
        openFullPlayer()

        composeRule.onNodeWithContentDescription("Next").performScrollTo().performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    @Test
    fun `dragging along the progress bar moves the story only once you let go`() {
        openFullPlayer()
        // Scrolled only as far as the bar, End walk would cover it, so scroll on to the text.
        composeRule.onNodeWithText("The first mayor.").performScrollTo()
        val bar = composeRule.onNodeWithTag("story progress")

        bar.performTouchInput {
            down(centerLeft)
            moveTo(center)
            moveTo(center + Offset(width / 4f, 0f))
        }
        composeRule.waitForIdle()

        assertEquals("still playing from where it was", listOf(0L), playedFrom)

        bar.performTouchInput { up() }
        composeRule.waitForIdle()

        val length = dizengoffRecordingMillis
        assertEquals(2, playedFrom.size)
        assertEquals(0.75, playedFrom.last().toDouble() / length, 0.05)
    }

    @Test
    fun `once dragging along the progress bar, moving up or down neither scrolls nor minimizes`() {
        openFullPlayer()
        composeRule.onNodeWithText("The first mayor.").performScrollTo()
        val bar = composeRule.onNodeWithTag("story progress")
        val barTop = bar.getBoundsInRoot().top

        bar.performTouchInput {
            down(centerLeft)
            moveTo(center)
            moveBy(Offset(0f, 400f))
            moveBy(Offset(0f, 400f))
        }
        composeRule.waitForIdle()

        assertEquals(barTop, bar.getBoundsInRoot().top)

        bar.performTouchInput {
            moveBy(Offset(0f, -800f))
            moveBy(Offset(0f, -800f))
            up()
        }
        composeRule.waitForIdle()

        assertEquals(barTop, bar.getBoundsInRoot().top)
        assertEquals(2, playedFrom.size)
    }

    @Test
    fun `tapping the progress bar moves the story there`() {
        openFullPlayer()
        composeRule.onNodeWithText("The first mayor.").performScrollTo()

        composeRule.onNodeWithTag("story progress").performTouchInput { click(center) }
        composeRule.waitForIdle()

        val length = dizengoffRecordingMillis
        assertEquals(2, playedFrom.size)
        assertEquals(0.5, playedFrom.last().toDouble() / length, 0.05)
    }

    @Test
    fun `a story heard on a walk colors its street in on the map`() {
        startWalk()

        hearDizengoff()

        assertEquals(setOf(dizengoff.id), mapVisited)
    }

    @Test
    fun `streets walked before are colored in on the map when it opens`() {
        runBlocking { walked.add(404, LocalDate.of(2026, 12, 7)) }

        openMap()
        composeRule.waitUntil { mapVisited.isNotEmpty() }

        assertEquals(setOf(dizengoff.id), mapVisited)
    }

    private fun walkServiceAction(): String? {
        val intent = shadowOf(app).nextStartedService ?: return null
        assertEquals(WalkService::class.java.name, intent.component?.className)
        return intent.action
    }

    @Test
    fun `once location is allowed, the map has a Start a walk button`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Start a walk").assertIsDisplayed()
    }

    @Test
    fun `without location, Start a walk is there but greyed out, and does nothing`() {
        openMap()

        composeRule.onNodeWithText("Start a walk").assertIsDisplayed().assertIsNotEnabled().performClick()
        composeRule.waitForIdle()

        assertNull(walkServiceAction())
        composeRule.onNodeWithText("Allow").assertIsDisplayed()
    }

    @Test
    fun `once location is allowed, the map's My location button moves it to where you are`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithContentDescription("My location").performClick()
        composeRule.waitForIdle()

        assertEquals(1, mapCentreRequests)
    }

    @Test
    fun `without location, the My location button is there but greyed out, and does nothing`() {
        openMap()

        composeRule.onNodeWithContentDescription("My location").assertIsDisplayed().assertIsNotEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(0, mapCentreRequests)
    }

    @Test
    fun `My location sits at the bottom right, just above Start a walk, which spans the map`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        val map = composeRule.onNodeWithTag("map").getBoundsInRoot()
        val myLocation = composeRule.onNodeWithContentDescription("My location").getBoundsInRoot()
        val startWalk = composeRule.onNodeWithText("Start a walk").getBoundsInRoot()
        assertTrue(map.right - myLocation.right <= 24.dp)
        assertTrue(myLocation.bottom < startWalk.top)
        assertTrue(startWalk.top - myLocation.bottom <= 32.dp)
        assertTrue(startWalk.width >= map.width - 32.dp)
    }

    @Test
    fun `My location stays put when the mini player takes Start a walk's place`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()
        val beforeTheWalk = composeRule.onNodeWithContentDescription("My location").getBoundsInRoot()

        runBlocking { walk.start() }
        composeRule.waitForIdle()
        hearDizengoff()
        composeRule.onNodeWithContentDescription("Minimize").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("mini player").assertIsDisplayed()
        assertEquals(beforeTheWalk, composeRule.onNodeWithContentDescription("My location").getBoundsInRoot())
    }

    /** Turns the phone's location on or off, as from its quick settings. */
    private fun setLocationOn(on: Boolean) {
        shadowOf(activity.getSystemService(LocationManager::class.java)).setLocationEnabled(on)
        composeRule.waitForIdle()
    }

    @Test
    fun `with location turned off, a banner says so and Start a walk is greyed out`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        setLocationOn(false)
        openMap()

        composeRule.onNodeWithText("Location is turned off").assertIsDisplayed()
        composeRule.onNodeWithText("Walks need it to find your street").assertIsDisplayed()
        composeRule.onNodeWithText("Start a walk").assertIsDisplayed().assertIsNotEnabled()
        assertFalse(mapShowsLocation)
    }

    @Test
    fun `with location turned off, the My location button is there but greyed out, and does nothing`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        setLocationOn(false)
        openMap()

        composeRule.onNodeWithContentDescription("My location").assertIsDisplayed().assertIsNotEnabled().performClick()
        composeRule.waitForIdle()

        assertEquals(0, mapCentreRequests)
    }

    @Test
    fun `the location turned off banner's Turn on opens the phone's location setting`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        setLocationOn(false)
        openMap()

        composeRule.onNodeWithText("Turn on").performClick()

        assertEquals(Settings.ACTION_LOCATION_SOURCE_SETTINGS, shadowOf(activity).nextStartedActivity.action)
    }

    @Test
    fun `turning location off while the map is open shows the banner at once, and turning it on takes it away`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        setLocationOn(false)
        composeRule.onNodeWithText("Location is turned off").assertIsDisplayed()

        setLocationOn(true)
        composeRule.onAllNodesWithText("Location is turned off").assertCountEquals(0)
        composeRule.onNodeWithText("Start a walk").assertIsDisplayed()
        assertTrue(mapShowsLocation)
    }

    @Test
    fun `location turned on in the phone's settings takes the banner away on coming back`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        setLocationOn(false)
        openMap()

        shadowOf(activity.getSystemService(LocationManager::class.java)).setLocationEnabled(true)
        leaveAndComeBack()

        composeRule.onAllNodesWithText("Location is turned off").assertCountEquals(0)
    }

    @Test
    fun `without location allowed, only the location banner shows, even with location turned off`() {
        setLocationOn(false)
        openMap()

        composeRule.onNodeWithText("Allow precise location").assertIsDisplayed()
        composeRule.onAllNodesWithText("Location is turned off").assertCountEquals(0)
    }

    @Test
    fun `with location turned off, the notifications banner waits until it's back on`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        setLocationOn(false)
        openMap()

        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    /** The phone finds you at [latitude], [longitude], as its GPS would, a few seconds after the last time. */
    private fun findYouAt(latitude: Double, longitude: Double) {
        // The app asks for a fix every few seconds, and Android sends none sooner.
        SystemClock.setCurrentTimeMillis(SystemClock.uptimeMillis() + 5_000L)
        val location = Location(LocationManager.GPS_PROVIDER).apply {
            this.latitude = latitude
            this.longitude = longitude
            accuracy = 5f
            time = System.currentTimeMillis()
            elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
        }
        shadowOf(activity.getSystemService(LocationManager::class.java)).simulateLocation(location)
        composeRule.waitForIdle()
    }

    /** Ramat Gan, just east of the city. */
    private fun findYouInRamatGan() = findYouAt(32.0824, 34.8243)

    @Test
    fun `outside Tel Aviv, a banner says so, and Start a walk and My location are greyed out`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        findYouInRamatGan()

        composeRule.onNodeWithText("You're outside Tel Aviv").assertIsDisplayed()
        composeRule.onNodeWithText("Walks start inside the pink line").assertIsDisplayed()
        composeRule.onNodeWithText("Start a walk").assertIsDisplayed().assertIsNotEnabled()
        composeRule.onNodeWithContentDescription("My location").assertIsDisplayed().assertIsNotEnabled()
    }

    @Test
    fun `outside Tel Aviv, the map still shows where you are`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        findYouInRamatGan()

        assertTrue(mapShowsLocation)
    }

    @Test
    fun `coming back into Tel Aviv takes the banner away`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()
        findYouInRamatGan()

        findYouAt(32.0785, 34.7742)

        composeRule.onAllNodesWithText("You're outside Tel Aviv").assertCountEquals(0)
        composeRule.onNodeWithText("Start a walk").assertIsEnabled()
    }

    @Test
    fun `in Tel Aviv, there's no outside banner`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        findYouAt(32.0785, 34.7742)

        composeRule.onAllNodesWithText("You're outside Tel Aviv").assertCountEquals(0)
        composeRule.onNodeWithText("Start a walk").assertIsEnabled()
    }

    @Test
    fun `outside Tel Aviv, the notifications banner waits until you're back`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        findYouInRamatGan()

        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    @Test
    fun `walking out of Tel Aviv mid-walk, the map's banner says stories continue when you're back`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        hearDizengoffAndMinimize()

        repeat(3) { walk.onFix(Fix(32.0824, 34.8243, accuracy = 5f, speed = 1.2f, bearing = 90f)) }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("You're outside Tel Aviv").assertIsDisplayed()
        composeRule.onNodeWithText("Walks continue inside the pink line").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `the map has a My Tel Aviv button, with or without location`() {
        openMap()

        composeRule.onNodeWithContentDescription("My Tel Aviv").assertIsDisplayed()
    }

    @Test
    fun `My Tel Aviv opens its screen, and its back arrow goes back to the map`() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()

        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onAllNodesWithText("My Tel Aviv").assertCountEquals(0)
        composeRule.onNodeWithContentDescription("My Tel Aviv").assertIsDisplayed()
    }

    @Test
    fun `Back on My Tel Aviv goes back to the map`() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.waitForIdle()

        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("My Tel Aviv").assertCountEquals(0)
    }

    /** Opens My Tel Aviv, with Dizengoff walked before. */
    private fun openMyTelAvivWithDizengoff() {
        runBlocking { walked.add(404, LocalDate.of(2026, 12, 7)) }
        openMap()
        composeRule.waitUntil { mapVisited.isNotEmpty() }
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.waitForIdle()
    }

    /** Opens the group in My Tel Aviv that Dizengoff's card is in. */
    private fun openDizengoffsGroup() {
        openMyTelAvivWithDizengoff()
        composeRule.onNodeWithText("Zionists").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `newer stories that have downloaded show in My Tel Aviv once the app opens, without a walk`() {
        phoneStories = newerStories

        openDizengoffsGroup()

        composeRule.onNodeWithText("Mayor Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `Neighborhoods in My Tel Aviv shows the neighborhood of a street walked`() {
        openMyTelAvivWithDizengoff()

        composeRule.onNodeWithText("Neighborhoods").performClick()

        composeRule.onNodeWithText("Lev HaIr").assertIsDisplayed()
        composeRule.onNodeWithText("1 of 1 streets").assertIsDisplayed()
    }

    @Test
    fun `newer stories that finish downloading while the app is open show in My Tel Aviv`() {
        openDizengoffsGroup()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()

        phoneStories = newerStories
        downloads.newerReady.value = true
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mayor Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `newer stories that downloaded while the app was away show in My Tel Aviv on coming back`() {
        openDizengoffsGroup()

        phoneStories = newerStories
        leaveAndComeBack()

        composeRule.onNodeWithText("Mayor Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `newer stories that download during a walk wait until its summary is closed`() {
        startWalk()
        hearDizengoff()
        phoneStories = newerStories
        downloads.newerReady.value = true
        composeRule.waitForIdle()
        assertEquals(standInStories, walk.stories)

        walk.end()
        composeRule.waitForIdle()
        assertEquals(standInStories, walk.stories)

        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()
        assertEquals(newerStories, walk.stories)
    }

    @Test
    fun `during the walk that switches to newer stories, My Tel Aviv shows them too`() {
        openDizengoffsGroup()
        phoneStories = newerStories

        runBlocking { walk.start() }
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Mayor Dizengoff").assertIsDisplayed()
    }

    /** Opens Dizengoff's card in My Tel Aviv. */
    private fun openDizengoffsCard() {
        composeRule.onNodeWithText("Meir Dizengoff").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `tapping a card in My Tel Aviv opens its story, without the street, and Back closes it`() {
        openDizengoffsGroup()
        composeRule.onAllNodesWithText("The first mayor.").assertCountEquals(0)

        openDizengoffsCard()

        composeRule.onNodeWithText("The first mayor.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Dizengoff").assertCountEquals(0)

        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("The first mayor.").assertCountEquals(0)
        composeRule.onNodeWithText("Founders").assertIsDisplayed()
    }

    @Test
    fun `an opened card closes with its arrow, or by pulling it down`() {
        openDizengoffsGroup()
        openDizengoffsCard()

        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("The first mayor.").assertCountEquals(0)

        openDizengoffsCard()
        composeRule.onNodeWithTag("story page").performTouchInput { swipeDown() }
        composeRule.waitForIdle()
        composeRule.onAllNodesWithText("The first mayor.").assertCountEquals(0)
    }

    @Test
    fun `a card grows from its own place as it opens`() {
        openDizengoffsGroup()
        val card = composeRule.onNodeWithText("Meir Dizengoff").getBoundsInRoot()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("Meir Dizengoff").performClick()
        composeRule.mainClock.advanceTimeByFrame()
        composeRule.mainClock.advanceTimeByFrame()
        val starting = composeRule.onNodeWithTag("story page image").getBoundsInRoot()
        assertEquals(card.left.value, starting.left.value, 12f)
        assertEquals(card.top.value, starting.top.value, 40f)
        assertEquals(card.width.value, starting.width.value, 20f)

        composeRule.mainClock.advanceTimeBy(2_000)
        val screen = composeRule.onNodeWithTag("story page").getUnclippedBoundsInRoot()
        val open = composeRule.onNodeWithTag("story page image").getUnclippedBoundsInRoot()
        assertEquals((screen.width - 56.dp).value, open.width.value, 1f)
    }

    /** How many milliseconds Dizengoff's story takes to appear or go, once [started]. */
    private fun millisUntil(shown: Boolean, started: () -> Unit): Long {
        composeRule.mainClock.autoAdvance = false
        started()
        val from = composeRule.mainClock.currentTime
        composeRule.mainClock.advanceTimeUntil(5_000) {
            val page = composeRule.onAllNodesWithTag("story page").fetchSemanticsNodes().singleOrNull()
            val image = composeRule.onAllNodesWithTag("story page image").fetchSemanticsNodes().singleOrNull()
            if (shown) page != null && image != null && image.boundsInRoot.width >= page.size.width - with(composeRule.density) { 57.dp.toPx() } else page == null
        }
        val took = composeRule.mainClock.currentTime - from
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        return took
    }

    @Test
    fun `a card closes as fast as it opens, whether by its arrow, Back or pulling it down`() {
        openDizengoffsGroup()
        val open = { composeRule.onNodeWithText("Meir Dizengoff").performClick(); Unit }

        val opening = millisUntil(shown = true, open)
        val byArrow = millisUntil(shown = false) { composeRule.onNodeWithContentDescription("Close").performClick() }
        openDizengoffsCard()
        val byBack = millisUntil(shown = false) { composeRule.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() } }
        openDizengoffsCard()
        // Slowly, so letting go adds no speed of its own.
        composeRule.onNodeWithTag("story page").performTouchInput {
            down(topCenter)
            repeat(10) { moveBy(Offset(0f, height * 0.04f), delayMillis = 100) }
            advanceEventTime(500)
        }
        val byPulling = millisUntil(shown = false) { composeRule.onNodeWithTag("story page").performTouchInput { up() } }

        assertEquals("arrow", opening.toFloat(), byArrow.toFloat(), 100f)
        assertEquals("Back", opening.toFloat(), byBack.toFloat(), 100f)
        assertEquals("pulling", opening.toFloat(), byPulling.toFloat(), 100f)
    }

    @Test
    fun `an opened card plays its story only once asked, and stops as it closes`() {
        openDizengoffsGroup()
        openDizengoffsCard()
        assertEquals(emptyList<String>(), spoken)

        composeRule.onNodeWithText("Play story").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("The first mayor."), spoken)
        composeRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
        composeRule.onAllNodesWithText("Play story").assertCountEquals(0)

        composeRule.onNodeWithContentDescription("Close").performClick()
        composeRule.waitForIdle()
        assertNull(replays.nowPlaying)

        openDizengoffsCard()
        composeRule.onNodeWithText("Play story").assertIsDisplayed()
    }

    @Test
    fun `playing a card's story doesn't start a walk, count the street again or put a player on the map`() {
        openDizengoffsGroup()
        openDizengoffsCard()

        composeRule.onNodeWithText("Play story").performClick()
        composeRule.waitForIdle()

        assertFalse(walk.inProgress)
        assertNull(walk.playback.nowPlaying)
        assertEquals(0, walk.storiesHeard)
        assertEquals(setOf(404), walk.visitedStreets)
    }

    @Test
    fun `a card's story pauses when you leave the app, and waits for you`() {
        openDizengoffsGroup()
        openDizengoffsCard()
        composeRule.onNodeWithText("Play story").performClick()
        composeRule.waitForIdle()

        leaveAndComeBack()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
        assertFalse(replays.nowPlaying!!.playing)
    }

    @Test
    fun `during a walk, a card opens to read, with nothing to play it`() {
        openDizengoffsGroup()
        runBlocking { walk.start() }
        composeRule.waitForIdle()

        openDizengoffsCard()

        composeRule.onNodeWithText("The first mayor.").assertIsDisplayed()
        composeRule.onAllNodesWithText("Play story").assertCountEquals(0)
    }

    @Test
    fun `My Tel Aviv slides in from the right as it opens`() {
        openMap()
        val width = composeRule.onRoot().getBoundsInRoot().right
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.mainClock.advanceTimeBy(100)

        val sliding = composeRule.onNodeWithText("My Tel Aviv").getBoundsInRoot().left
        assertTrue(sliding > 0.dp && sliding < width)
        composeRule.mainClock.advanceTimeBy(1_000)
        assertTrue(composeRule.onNodeWithText("My Tel Aviv").getBoundsInRoot().left < sliding)
    }

    @Test
    fun `My Tel Aviv slides back out to the right as it closes`() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.waitForIdle()
        val open = composeRule.onNodeWithText("My Tel Aviv").getBoundsInRoot().left
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(100)

        assertTrue(composeRule.onNodeWithText("My Tel Aviv").getBoundsInRoot().left > open)
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.onAllNodesWithText("My Tel Aviv").assertCountEquals(0)
    }

    @Test
    fun `My Tel Aviv's settings button opens About, and Back goes back to My Tel Aviv`() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()

        composeRule.onNodeWithContentDescription("Settings and about").performClick()
        composeRule.onNodeWithText("Made by Stuart").assertIsDisplayed()
        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Made by Stuart").assertCountEquals(0)
        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
    }

    /** How far from the left About is, on its way in or out, even where it's off the screen. */
    private fun aboutLeft() = composeRule.onNodeWithText("Made by Stuart").getUnclippedBoundsInRoot().left

    @Test
    fun `About slides in from the right over My Tel Aviv as it opens`() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.waitForIdle()
        val width = composeRule.onRoot().getBoundsInRoot().right
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("Settings and about").performClick()
        composeRule.mainClock.advanceTimeBy(100)

        val sliding = aboutLeft()
        composeRule.mainClock.advanceTimeBy(1_000)
        assertTrue(sliding > aboutLeft() && sliding < width)
    }

    @Test
    fun `About slides back out to the right as it closes, uncovering My Tel Aviv`() {
        openAbout()
        composeRule.waitForIdle()
        val open = aboutLeft()
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithContentDescription("Back").performClick()
        composeRule.mainClock.advanceTimeBy(100)

        assertTrue(aboutLeft() > open)
        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
        composeRule.mainClock.advanceTimeBy(1_000)
        composeRule.onAllNodesWithText("Made by Stuart").assertCountEquals(0)
    }

    @Test
    fun `asked to open About while on the map, it shows at once without sliding`() {
        var askedToOpenAbout by mutableStateOf(false)
        composeRule.setContent {
            AppScreens(
                map = standInMap,
                walk = { walk },
                downloads = { downloads },
                openAbout = askedToOpenAbout,
                onAboutOpened = { askedToOpenAbout = false },
            )
        }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.waitForIdle()
        composeRule.mainClock.autoAdvance = false

        askedToOpenAbout = true
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(100)

        val shown = aboutLeft()
        composeRule.mainClock.advanceTimeBy(1_000)
        assertEquals(aboutLeft(), shown)
    }

    @Test
    fun `opening the app at About shows it at once, and Back goes to My Tel Aviv, then the map`() {
        composeRule.setContent {
            AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }, openAbout = true)
        }

        composeRule.onNodeWithText("Made by Stuart").assertIsDisplayed()
        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()
        composeRule.onNodeWithTag("map").assertIsDisplayed()
    }

    /** Presses Back, and again while the first press's animation is still running. */
    private fun pressBackTwiceQuickly() {
        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.mainClock.advanceTimeBy(100)
        composeRule.runOnUiThread { activity.onBackPressedDispatcher.onBackPressed() }
        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
    }

    @Test
    fun `Back pressed twice quickly in About goes past My Tel Aviv to the map`() {
        openAbout()
        composeRule.onNodeWithText("Made by Stuart").assertIsDisplayed()

        pressBackTwiceQuickly()

        composeRule.onAllNodesWithText("Made by Stuart").assertCountEquals(0)
        composeRule.onAllNodesWithText("My Tel Aviv").assertCountEquals(0)
        composeRule.onNodeWithTag("map").assertIsDisplayed()
    }

    @Test
    fun `Back pressed twice quickly in a story opened from a search goes past My Tel Aviv to the map`() {
        openMyTelAvivWithDizengoff()
        composeRule.onNodeWithText("Search your stories").performTextInput("meir")
        composeRule.onNodeWithText("meir").performImeAction()
        openDizengoffsCard()

        pressBackTwiceQuickly()

        composeRule.onAllNodesWithText("My Tel Aviv").assertCountEquals(0)
        composeRule.onNodeWithTag("map").assertIsDisplayed()
    }

    private fun openAbout() {
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()
        composeRule.onNodeWithContentDescription("Settings and about").performClick()
    }

    private fun mobileDataSwitch() = composeRule.onNode(hasText("Use mobile data") and isToggleable())

    @Test
    fun `About's mobile data switch is off until the stories may use mobile data`() {
        openAbout()

        mobileDataSwitch().performScrollTo().assertIsOff()
    }

    @Test
    fun `turning on About's mobile data switch lets the stories download on mobile data`() {
        openAbout()

        mobileDataSwitch().performScrollTo().performClick()

        assertTrue(downloads.usesMobileData.value)
        mobileDataSwitch().assertIsOn()
    }

    @Test
    fun `turning off About's mobile data switch has the stories wait for Wi-Fi again`() {
        downloads.usesMobileData.value = true
        openAbout()
        mobileDataSwitch().performScrollTo().assertIsOn()

        mobileDataSwitch().performClick()

        assertFalse(downloads.usesMobileData.value)
        mobileDataSwitch().assertIsOff()
    }

    @Test
    fun `About says how many stories are on the phone`() {
        downloads.storyCount = 1819
        openAbout()

        composeRule.onNodeWithText("1,819 stories on your phone").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Walks don't use mobile data. New recordings and images download by themselves.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `About shows an update's new recordings and images as they download`() {
        downloads.update.value = StoryUpdate(done = 3, total = 4)
        openAbout()

        composeRule.onNodeWithText("Updating, 3 of 4 new files").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `About says when an update's new files wait for Wi-Fi`() {
        downloads.update.value = StoryUpdate(done = 0, total = 4, waitingForWiFi = true)
        openAbout()

        composeRule.onNodeWithText("4 new files waiting for Wi-Fi").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `About shows how the first download is getting on`() {
        downloads.status.value = StoryDownloadStatus.WaitingForWiFi
        openAbout()

        composeRule.onNodeWithText("Waiting for Wi-Fi").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("The stories are about 350 MB. Or turn on Use mobile data below.").performScrollTo().assertIsDisplayed()
    }

    private fun resetProgressRow() = composeRule.onNodeWithText("Reset progress").performScrollTo()

    @Test
    fun `Reset progress in About, once confirmed, clears the walked streets from the map and the phone`() {
        runBlocking { walked.add(404, LocalDate.of(2026, 12, 7)) }
        openAbout()
        composeRule.waitUntil { mapVisited.isNotEmpty() }

        resetProgressRow().performClick()
        dialogButton("Reset").performClick()
        // The map clears first, then the phone's copy, so wait for both.
        composeRule.waitUntil { mapVisited.isEmpty() && runBlocking { walked.all() }.isEmpty() }

        assertEquals(emptySet<Int>(), mapVisited)
        assertTrue(runBlocking { walked.all() }.isEmpty())
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    @Test
    fun `cancelling Reset progress keeps the walked streets`() {
        runBlocking { walked.add(404, LocalDate.of(2026, 12, 7)) }
        openAbout()
        composeRule.waitUntil { mapVisited.isNotEmpty() }

        resetProgressRow().performClick()
        dialogButton("Cancel").performClick()
        composeRule.waitForIdle()

        assertEquals(setOf(dizengoff.id), mapVisited)
        assertEquals(setOf(404), runBlocking { walked.all() }.keys)
        composeRule.onAllNodes(isDialog()).assertCountEquals(0)
    }

    @Test
    fun `Reset progress during a walk says the walk will end, and confirming ends it`() {
        openAbout()
        runBlocking { walk.start() }
        composeRule.waitForIdle()

        resetProgressRow().performClick()
        composeRule.onNodeWithText("Your walk will end", substring = true).assertIsDisplayed()
        dialogButton("Reset").performClick()
        composeRule.waitForIdle()

        assertFalse(walk.inProgress)
        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `while My Tel Aviv is open, the map underneath can't be reached`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()
        composeRule.onNodeWithContentDescription("My Tel Aviv").performClick()

        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
    }

    @Test
    fun `Start a walk starts the walk`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        composeRule.onNodeWithText("Start a walk").performClick()

        assertEquals(WalkService.ACTION_START, walkServiceAction())
    }

    @Test
    fun `starting a walk doesn't ask for notifications`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Start a walk").performClick()

        assertNull(shadowOf(activity).lastRequestedPermission)
        assertEquals(WalkService.ACTION_START, walkServiceAction())
    }

    @Test
    fun `once location is allowed, a banner asks for notifications`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Turn on notifications").assertIsDisplayed()
    }

    @Test
    fun `until location is allowed, only the location banner shows`() {
        openMap()

        composeRule.onNodeWithText("Allow precise location").assertIsDisplayed()
        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    @Test
    fun `allowing notifications asks Android, and the banner goes whatever the answer`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Allow").performClick()

        assertEquals(listOf(POST_NOTIFICATIONS), shadowOf(activity).lastRequestedPermission.requestedPermissions.toList())
        answerPrompt()
        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    @Test
    fun `the notifications banner's close button hides it without asking`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithContentDescription("Not now").performClick()

        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
        assertNull(shadowOf(activity).lastRequestedPermission)
    }

    @Test
    fun `once notifications are allowed, there's no banner for them`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    @Test
    fun `notifications allowed in the phone's settings take the banner away on coming back`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        shadowOf(app).grantPermissions(POST_NOTIFICATIONS)
        leaveAndComeBack()

        composeRule.onAllNodesWithText("Turn on notifications").assertCountEquals(0)
    }

    /** Opens the map and starts a walk, as the walk service does once Start a walk asks it to. */
    private fun startWalk() {
        openMap()
        runBlocking { walk.start() }
        composeRule.waitForIdle()
    }

    /** The dialog's own button with [text], rather than the one under the dialog. */
    private fun dialogButton(text: String) = composeRule.onNode(hasText(text) and hasAnyAncestor(isDialog()))

    @Test
    fun `when a walk starts, the full player opens with the walk's header`() {
        startWalk()

        composeRule.onNodeWithTag("full player").assertIsDisplayed()
        composeRule.onNodeWithText("STARTING YOUR WALK").assertIsDisplayed()
        composeRule.onAllNodesWithText("0 min, 0 streets").assertCountEquals(0)
    }

    @Test
    fun `a walk that hasn't found you yet says it can't find you, with no street list`() {
        startWalk()

        composeRule.onNodeWithText("Can't find you yet").assertIsDisplayed()
        composeRule.onNodeWithText(
            "We can't pin down where you are yet. If you're indoors, step outside where your phone can see " +
                "the sky. Your first story starts as soon as we know your street.",
        ).assertIsDisplayed()
        composeRule.onAllNodesWithText("Which street are you on?").assertCountEquals(0)
    }

    @Test
    fun `the mini player stays hidden while the full player slides up as a walk starts`() {
        openMap()
        composeRule.mainClock.autoAdvance = false

        runBlocking { walk.start() }
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(200)

        composeRule.onNodeWithTag("full player").assertExists()
        composeRule.onAllNodesWithText("Walk in progress").assertCountEquals(0)
    }

    @Test
    fun `during a walk, the map has no Start a walk or End walk button`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        startWalk()
        hearDizengoff()

        composeRule.onNodeWithContentDescription("Minimize").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
        composeRule.onAllNodesWithText("End walk").assertCountEquals(0)
    }

    @Test
    fun `before the first story, the full player can't be minimized`() {
        startWalk()

        composeRule.onAllNodesWithContentDescription("Minimize").assertCountEquals(0)
        composeRule.onNodeWithTag("full player").performTouchInput { swipeDown() }
        composeRule.waitForIdle()

        composeRule.onNodeWithTag("full player").assertIsDisplayed()
        composeRule.onAllNodesWithText("Walk in progress").assertCountEquals(0)
    }

    @Test
    fun `once the first story starts, the full player can be minimized and has no words above the picture`() {
        startWalk()

        hearDizengoff()

        composeRule.onAllNodesWithText("STARTING YOUR WALK").assertCountEquals(0)
        composeRule.onAllNodesWithText("WALK IN PROGRESS").assertCountEquals(0)
        composeRule.onAllNodesWithText("0 min").assertCountEquals(0)
        composeRule.onNodeWithText("End walk").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Minimize").assertIsDisplayed()
    }

    @Test
    fun `Back before the first story cancels the walk`() {
        startWalk()

        activity.onBackPressedDispatcher.onBackPressed()
        composeRule.waitForIdle()

        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `Cancel before any story ends the walk at once`() {
        startWalk()

        composeRule.onAllNodesWithText("End walk").assertCountEquals(0)
        composeRule.onNodeWithText("Cancel").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("End this walk?").assertCountEquals(0)
        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `End walk after a story asks first`() {
        startWalk()
        hearDizengoff()

        composeRule.onNodeWithText("End walk").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("End this walk?").assertIsDisplayed()
        assertNull(walkServiceAction())
    }

    @Test
    fun `Keep walking carries on with the walk`() {
        startWalk()
        hearDizengoff()
        composeRule.onNodeWithText("End walk").performClick()

        dialogButton("Keep walking").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("End this walk?").assertCountEquals(0)
        assertNull(walkServiceAction())
        composeRule.onNodeWithTag("full player").assertIsDisplayed()
    }

    @Test
    fun `ending the walk in the dialog ends it`() {
        startWalk()
        hearDizengoff()
        composeRule.onNodeWithText("End walk").performClick()

        dialogButton("End walk").performClick()
        composeRule.waitForIdle()

        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `stop on the mini player asks first, over the map`() {
        hearDizengoffAndMinimize()

        composeRule.onNodeWithContentDescription("End walk").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("End this walk?").assertIsDisplayed()
        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        assertNull(walkServiceAction())
    }

    @Test
    fun `Keep walking after stop on the mini player carries on with the walk`() {
        hearDizengoffAndMinimize()
        composeRule.onNodeWithContentDescription("End walk").performClick()

        dialogButton("Keep walking").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("End this walk?").assertCountEquals(0)
        assertNull(walkServiceAction())
        composeRule.onNodeWithTag("mini player").assertIsDisplayed()
    }

    @Test
    fun `ending the walk after stop on the mini player ends it`() {
        hearDizengoffAndMinimize()
        composeRule.onNodeWithContentDescription("End walk").performClick()

        dialogButton("End walk").performClick()
        composeRule.waitForIdle()

        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `the question goes if the walk ends by itself`() {
        hearDizengoffAndMinimize()
        composeRule.onNodeWithContentDescription("End walk").performClick()

        walk.end()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("End this walk?").assertCountEquals(0)
    }

    @Test
    fun `once the walk ends, the player goes, leaving the map`() {
        startWalk()
        hearDizengoff()

        walk.end()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onAllNodesWithText("Walk in progress").assertCountEquals(0)
    }

    @Test
    fun `ending a walk after a story sums it up over the map, and Done closes it`() {
        startWalk()
        hearDizengoff()

        walk.end()
        composeRule.waitForIdle()
        composeRule.onNodeWithText("Walk finished").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()

        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Walk finished").assertCountEquals(0)
    }

    @Test
    fun `seeing the summary of a walk that timed out takes its notification away`() {
        val notifications = composeRule.activity.getSystemService(NotificationManager::class.java)
        startWalk()
        hearDizengoff()
        notifyWalkTimedOut(composeRule.activity)
        composeRule.waitForIdle()
        assertEquals(1, shadowOf(notifications).size())

        walk.end()
        composeRule.waitForIdle()

        assertEquals(0, shadowOf(notifications).size())
    }

    @Test
    fun `My Tel Aviv on the walk's summary opens My Tel Aviv`() {
        startWalk()
        hearDizengoff()
        walk.end()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("My Tel Aviv").performClick()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Walk finished").assertCountEquals(0)
        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
    }

    @Test
    fun `a walk ended before any story isn't summed up`() {
        startWalk()

        walk.end()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithText("Walk finished").assertCountEquals(0)
    }

    @Test
    fun `a walk ended before any story leaves nothing in the player`() {
        startWalk()

        walk.end()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onAllNodesWithText("Walk in progress").assertCountEquals(0)
    }

    /** Stands still on Dizengoff, beside the street with no story, for [seconds]. */
    private fun standOnDizengoff(seconds: Int) {
        repeat(seconds) {
            walk.onFix(Fix(32.0785, 34.7742, accuracy = 5f, speed = 0f, bearing = null))
            now += 1_000L
        }
        composeRule.waitForIdle()
    }

    /** Stands on Dizengoff and says so in the full player, which plays its story. */
    private fun hearDizengoff() {
        standOnDizengoff(seconds = 2)
        composeRule.onNodeWithText("Dizengoff").performClick()
        composeRule.waitForIdle()
    }

    @Test
    fun `when the walk can't tell which street you're on, the full player asks`() {
        startWalk()

        standOnDizengoff(seconds = 2)

        composeRule.onNodeWithText("Which street are you on?").assertIsDisplayed()
        composeRule.onNodeWithText("Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Your first story is on its way").assertCountEquals(0)
    }

    @Test
    fun `far from any street, the full player says to head for one`() {
        startWalk()

        // In the city, but far from Dizengoff.
        walk.onFix(Fix(32.065, 34.765, accuracy = 5f, speed = 0f, bearing = null))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Head for a street").assertIsDisplayed()
        composeRule.onNodeWithText("Stories play on Tel Aviv's streets. Walk onto one and your first story starts.")
            .assertIsDisplayed()
        composeRule.onAllNodesWithText("Which street are you on?").assertCountEquals(0)
    }

    @Test
    fun `on a street with no story, the full player says the first story is on its way`() {
        startWalk()

        walk.onFix(Fix(32.0785, 34.7747, accuracy = 5f, speed = 0f, bearing = null))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Your first story is on its way").assertIsDisplayed()
    }

    @Test
    fun `tapping a street to say you're on it plays its story`() {
        startWalk()
        standOnDizengoff(seconds = 2)

        composeRule.onNodeWithText("Dizengoff").performClick()
        composeRule.waitForIdle()

        assertEquals(listOf("The first mayor."), spoken)
        composeRule.onAllNodesWithText("Which street are you on?").assertCountEquals(0)
        composeRule.onNodeWithText("The first mayor.").assertExists()
    }

    @Test
    fun `the app never asks for background location`() {
        @Suppress("DEPRECATION")
        val requested = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_PERMISSIONS)
            .requestedPermissions.orEmpty().toSet()

        assertTrue(ACCESS_FINE_LOCATION in requested)
        assertTrue(ACCESS_COARSE_LOCATION in requested)
        assertFalse(ACCESS_BACKGROUND_LOCATION in requested)
    }

    @Test
    fun `get started starts downloading the stories`() {
        downloads.status.value = StoryDownloadStatus.Offline
        openMap()

        assertEquals(1, downloads.starts)
    }

    @Test
    fun `opening the app with the stories downloaded checks for newer ones`() {
        downloads.started.value = true
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.waitForIdle()

        assertEquals(1, downloads.starts)
    }

    @Test
    fun `opening the app before Get started leaves starting the download to it`() {
        downloads.status.value = StoryDownloadStatus.Offline
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.waitForIdle()

        assertEquals(0, downloads.starts)
    }

    @Test
    fun `opening the app after Get started carries on a download that stopped part way`() {
        downloads.started.value = true
        downloads.status.value = StoryDownloadStatus.Downloading(40)
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.waitForIdle()

        assertEquals(1, downloads.starts)
    }

    @Test
    fun `tapping Get started starts the download only once`() {
        downloads.status.value = StoryDownloadStatus.Offline
        composeRule.setContent { AppScreens(map = standInMap, walk = { walk }, downloads = { downloads }) }
        composeRule.onNodeWithText("Get started").performClick()
        downloads.started.value = true
        composeRule.waitForIdle()

        assertEquals(1, downloads.starts)
    }

    @Test
    fun `while the stories download, the map shows how far it has got in place of Start a walk`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.Downloading(40)
        openMap()

        composeRule.onNodeWithText("Downloading stories, 40%").assertIsDisplayed()
        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
    }

    @Test
    fun `on mobile data, the map says the stories are waiting for Wi-Fi`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.WaitingForWiFi
        openMap()

        composeRule.onNodeWithText("Waiting for Wi-Fi").assertIsDisplayed()
        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
    }

    @Test
    fun `waiting for Wi-Fi, the card offers to use mobile data, asking first`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.WaitingForWiFi
        openMap()

        composeRule.onNodeWithText("Use mobile data").performClick()

        composeRule.onNodeWithText("Use mobile data?").assertIsDisplayed()
        composeRule.onNodeWithText(
            "The stories are a one-time download of about 350 MB. Or wait, and they download by themselves on Wi-Fi.",
        ).assertIsDisplayed()
        assertEquals(0, downloads.mobileDataUses)
    }

    @Test
    fun `download now downloads the stories on mobile data`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.WaitingForWiFi
        openMap()

        composeRule.onNodeWithText("Use mobile data").performClick()
        composeRule.onNodeWithText("Download now").performClick()

        assertEquals(1, downloads.mobileDataUses)
        composeRule.onAllNodesWithText("Use mobile data?").assertCountEquals(0)
    }

    @Test
    fun `wait closes the question and keeps waiting for Wi-Fi`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.WaitingForWiFi
        openMap()

        composeRule.onNodeWithText("Use mobile data").performClick()
        composeRule.onNodeWithText("Wait").performClick()

        assertEquals(0, downloads.mobileDataUses)
        composeRule.onAllNodesWithText("Use mobile data?").assertCountEquals(0)
        composeRule.onNodeWithText("Waiting for Wi-Fi").assertIsDisplayed()
    }

    @Test
    fun `only the waiting card offers mobile data`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.Downloading(40)
        openMap()

        composeRule.onAllNodesWithText("Use mobile data").assertCountEquals(0)
    }

    @Test
    fun `offline, the map says the stories download later`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.Offline
        openMap()

        composeRule.onNodeWithText("Offline, stories download later").assertIsDisplayed()
        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
    }

    @Test
    fun `at first open, the location banner and the story download show together`() {
        downloads.status.value = StoryDownloadStatus.Downloading(0)
        openMap()

        composeRule.onNodeWithText("Allow").assertIsDisplayed()
        composeRule.onNodeWithText("Downloading stories, 0%").assertIsDisplayed()
    }

    @Test
    fun `once the stories have downloaded, Start a walk takes the download's place`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        downloads.status.value = StoryDownloadStatus.Downloading(99)
        openMap()

        downloads.status.value = StoryDownloadStatus.Done
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Start a walk").assertIsDisplayed()
        composeRule.onAllNodesWithText("Downloading stories, 99%").assertCountEquals(0)
    }
}

/** A stand-in story download, at [status] until a test changes it, counting its [starts] and [mobileDataUses]. */
private class StandInDownloads(status: StoryDownloadStatus) : StoryDownloads {
    override val status = MutableStateFlow(status)
    override val started = MutableStateFlow<Boolean?>(false)
    var starts = 0

    override fun start() {
        starts++
    }

    var mobileDataUses = 0

    override fun useMobileData() {
        mobileDataUses++
    }

    override val usesMobileData = MutableStateFlow(false)

    override val update = MutableStateFlow<StoryUpdate?>(null)

    var storyCount = 1

    override suspend fun storyCount() = storyCount

    override val newerReady = MutableStateFlow(false)

    override fun setUseMobileData(use: Boolean) {
        usesMobileData.value = use
    }
}

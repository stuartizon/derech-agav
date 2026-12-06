package com.derechagav

import android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onAllNodesWithContentDescription
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasAnyAncestor
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.isDialog
import androidx.compose.ui.test.swipeDown
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import com.derechagav.map.CentreOnMe
import com.derechagav.map.ColoredStreets
import com.derechagav.map.MapLongPress
import android.Manifest.permission.POST_NOTIFICATIONS
import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Stories
import com.derechagav.streets.Fix
import com.derechagav.streets.LatLon
import com.derechagav.streets.Street
import com.derechagav.walk.Walk
import com.derechagav.walk.WalkService
import kotlinx.coroutines.runBlocking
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AppScreensTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Whether the map was last asked to show where the user is. */
    private var mapShowsLocation = false

    /** How many times the map has been asked to move to where the user is. */
    private var mapCentreRequests = 0

    /** The streets the map was last asked to color in. */
    private var mapColored = ColoredStreets()

    /** What the map does with a long press. */
    private var mapLongPress: MapLongPress = { _, _ -> false }

    // MapLibre draws with OpenGL, which Robolectric can't run, so tests use a stand-in.
    private val standInMap = @Composable { modifier: Modifier, showMyLocation: Boolean, onLongPress: MapLongPress, centreOnMe: CentreOnMe, colored: ColoredStreets ->
        mapShowsLocation = showMyLocation
        mapColored = colored
        mapLongPress = onLongPress
        LaunchedEffect(centreOnMe) { centreOnMe.requests.collect { mapCentreRequests++ } }
        Box(modifier.testTag("map"))
    }

    /** Dizengoff, running north from Dizengoff Square, and a street with no story beside it. */
    private val dizengoff = Street(
        name = "דיזנגוף",
        nameEn = "Dizengoff",
        lines = listOf(listOf(LatLon(32.0779, 34.7742), LatLon(32.0800, 34.7742))),
    )
    private val noStory = Street(
        name = "1063",
        nameEn = null,
        lines = listOf(listOf(LatLon(32.0779, 34.7745), LatLon(32.0800, 34.7745))),
    )

    /** Whether streets can be played from the map. */
    private var playFromMap = true

    /** The stories, from a small stand-in for the guide. */
    private val standInStories = Stories.fromJson(
        matches = """{"streets": [{"street": "דיזנגוף", "entry": "דיזנגוף, מאיר", "match": "checked"}]}""",
        guide = """{"entries": [{"he_name": "דיזנגוף, מאיר", "name": "Meir Dizengoff", "text": "The first mayor."}]}""",
    )

    /** What a stand-in for text to speech was asked to say. */
    private val spoken = mutableListOf<String>()

    private val standInNarrator = object : Narrator {
        override fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit) {
            spoken += listOfNotNull(intro, text.substring(from)).joinToString(" ")
        }

        override fun stop() {}
    }

    /** The time now, for a stand-in clock, in milliseconds. */
    private var now = 1_000_000L

    /** The walk, with the stand-ins. */
    private val walk = Walk(
        playback = Playback(standInNarrator),
        loadStreets = { listOf(dizengoff, noStory) },
        loadStories = { standInStories },
        clock = { now },
    )

    private val activity get() = composeRule.activity
    private val app get() = activity.application

    private fun openMap() {
        composeRule.setContent {
            AppScreens(
                map = standInMap,
                streets = { listOf(dizengoff, noStory) },
                stories = { standInStories },
                walk = { walk },
                canPlayFromMap = { playFromMap },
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
        composeRule.setContent { AppScreens(map = standInMap, streets = { null }) }

        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        composeRule.onAllNodesWithTag("map").assertCountEquals(0)
    }

    @Test
    fun `get started opens the map`() {
        composeRule.setContent { AppScreens(map = standInMap, streets = { null }) }

        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithTag("map").assertIsDisplayed()
        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
    }

    @Test
    fun `the map credits OpenStreetMap when it opens, then the credit fades`() {
        composeRule.setContent { AppScreens(map = standInMap, streets = { null }) }
        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed()
        composeRule.onAllNodesWithContentDescription("Map credits").assertCountEquals(0)

        composeRule.mainClock.advanceTimeBy(6_000)

        composeRule.onAllNodesWithText("© OpenStreetMap contributors").assertCountEquals(0)
    }

    @Test
    fun `touching the map fades the OpenStreetMap credit at once`() {
        composeRule.setContent { AppScreens(map = standInMap, streets = { null }) }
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

    @Test
    fun `pause in the mini player pauses the story`() {
        openMap()
        longPressNearDizengoff()

        composeRule.onNodeWithContentDescription("Pause").performClick()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    /** Opens the map, plays Dizengoff's story from it, and taps the mini player. */
    private fun openFullPlayer() {
        openMap()
        longPressNearDizengoff()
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

    @Test
    fun `pause in the full player pauses the story`() {
        openFullPlayer()

        composeRule.onNodeWithContentDescription("Pause").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    @Test
    fun `forward 10 seconds past the end of a short story finishes it`() {
        openFullPlayer()

        composeRule.onNodeWithContentDescription("Forward 10 seconds").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription("Play again").assertIsDisplayed()
    }

    /** Long-presses the map about 19 m east of Dizengoff, nearer the street with no story beside it. */
    private fun longPressNearDizengoff(): Boolean {
        val handled = mapLongPress(LatLon(32.0790, 34.7744), 20.0)
        composeRule.waitForIdle()
        return handled
    }

    @Test
    fun `long-pressing a street on the map plays its story`() {
        openMap()

        assertTrue(longPressNearDizengoff())

        assertEquals(listOf("You're on Dizengoff, named after Meir Dizengoff. The first mayor."), spoken)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `a long-pressed street's story colors it in on the map`() {
        openMap()

        longPressNearDizengoff()

        assertEquals(ColoredStreets(heard = setOf(dizengoff.name)), mapColored)
    }

    @Test
    fun `long-pressing the map far from any street plays nothing`() {
        openMap()

        assertFalse(mapLongPress(LatLon(32.0900, 34.7900), 20.0))

        assertTrue(spoken.isEmpty())
    }

    @Test
    fun `streets can't be played from the map where they aren't allowed`() {
        playFromMap = false
        openMap()

        assertFalse(longPressNearDizengoff())

        assertTrue(spoken.isEmpty())
    }

    /** The walk service the app last asked to start, end or do something else, if any. */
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
    fun `without location, there's no Start a walk button, only the banner`() {
        openMap()

        composeRule.onAllNodesWithText("Start a walk").assertCountEquals(0)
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
    fun `without location, the map has no My location button`() {
        openMap()

        composeRule.onAllNodesWithContentDescription("My location").assertCountEquals(0)
    }

    @Test
    fun `Start a walk starts the walk`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)
        openMap()

        composeRule.onNodeWithText("Start a walk").performClick()

        assertEquals(WalkService.ACTION_START, walkServiceAction())
    }

    @Test
    fun `the first walk asks for notifications, and starts whatever the answer`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        composeRule.onNodeWithText("Start a walk").performClick()

        assertEquals(listOf(POST_NOTIFICATIONS), shadowOf(activity).lastRequestedPermission.requestedPermissions.toList())
        assertNull(walkServiceAction())
        answerPrompt()
        assertEquals(WalkService.ACTION_START, walkServiceAction())
    }

    @Test
    fun `a later walk asks once more for notifications, then never again`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()

        repeat(3) { walkNumber ->
            val before = shadowOf(activity).lastRequestedPermission
            composeRule.onNodeWithText("Start a walk").performClick()
            composeRule.waitForIdle()
            val asked = shadowOf(activity).lastRequestedPermission.takeIf { it !== before }
            if (walkNumber < 2) {
                assertEquals(listOf(POST_NOTIFICATIONS), asked?.requestedPermissions?.toList())
                answerPrompt()
            } else {
                assertNull(asked)
            }
            assertEquals(WalkService.ACTION_START, walkServiceAction())
        }
    }

    @Test
    fun `once notifications are allowed, a walk doesn't ask for them`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        openMap()
        composeRule.onNodeWithText("Start a walk").performClick()
        answerPrompt(POST_NOTIFICATIONS)
        walkServiceAction()
        val before = shadowOf(activity).lastRequestedPermission

        composeRule.onNodeWithText("Start a walk").performClick()

        assertTrue(shadowOf(activity).lastRequestedPermission === before)
        assertEquals(WalkService.ACTION_START, walkServiceAction())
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
        composeRule.onNodeWithText("Finding where you are. If you're outside, it only takes a moment.").assertIsDisplayed()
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
    fun `the walk's header shows the minutes walked`() {
        startWalk()

        longPressNearDizengoff()

        composeRule.onNodeWithText("0 min").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `during a walk, the map has no Start a walk or End walk button`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        startWalk()
        longPressNearDizengoff()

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
    fun `once the first story starts, the full player says the walk is in progress and can be minimized`() {
        startWalk()

        longPressNearDizengoff()

        composeRule.onNodeWithText("WALK IN PROGRESS").assertIsDisplayed()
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
        longPressNearDizengoff()

        composeRule.onNodeWithText("End walk").performClick()
        composeRule.waitForIdle()

        composeRule.onNodeWithText("End this walk?").assertIsDisplayed()
        assertNull(walkServiceAction())
    }

    @Test
    fun `Keep walking carries on with the walk`() {
        startWalk()
        longPressNearDizengoff()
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
        longPressNearDizengoff()
        composeRule.onNodeWithText("End walk").performClick()

        dialogButton("End walk").performClick()
        composeRule.waitForIdle()

        assertEquals(WalkService.ACTION_END, walkServiceAction())
    }

    @Test
    fun `once the walk ends, the player goes, leaving the map`() {
        startWalk()
        longPressNearDizengoff()

        walk.end()
        composeRule.waitForIdle()

        composeRule.onAllNodesWithTag("full player").assertCountEquals(0)
        composeRule.onAllNodesWithText("Meir Dizengoff").assertCountEquals(0)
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

    @Test
    fun `when the walk can't tell which street you're on, the full player asks`() {
        startWalk()

        standOnDizengoff(seconds = 2)

        composeRule.onNodeWithText("Which street are you on?").assertIsDisplayed()
        composeRule.onNodeWithText("Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Your first story is on its way").assertCountEquals(0)
    }

    @Test
    fun `far from any street, the full player says you're not on one yet`() {
        startWalk()

        walk.onFix(Fix(32.0, 34.0, accuracy = 5f, speed = 0f, bearing = null))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("Which street are you on?").assertIsDisplayed()
        composeRule.onNodeWithText("You're not on a street yet. Walk onto one and it'll show here.").assertIsDisplayed()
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

        assertEquals(listOf("You're on Dizengoff, named after Meir Dizengoff. The first mayor."), spoken)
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
}

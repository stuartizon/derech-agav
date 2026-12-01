package com.derechagav

import android.Manifest.permission.ACCESS_BACKGROUND_LOCATION
import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.pm.PackageManager
import androidx.activity.ComponentActivity
import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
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
import androidx.compose.ui.test.swipeDown
import com.derechagav.stories.Narrator
import com.derechagav.stories.Stories
import com.derechagav.streets.Street
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DerechAgavAppTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    /** Whether the map was last asked to show where the user is. */
    private var mapShowsLocation = false

    // MapLibre draws with OpenGL, which Robolectric can't run, so tests use a stand-in.
    private val standInMap = @Composable { modifier: Modifier, showMyLocation: Boolean ->
        mapShowsLocation = showMyLocation
        Box(modifier.testTag("map"))
    }

    /** Whether the app last asked for the street you're on. */
    private var streetAskedFor = false

    /** The street a stand-in for the street detector says you're on. */
    private var streetYoureOn: Street? = null

    private val standInStreet = @Composable { enabled: Boolean ->
        streetAskedFor = enabled
        streetYoureOn.takeIf { enabled }
    }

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

        override fun setSpeed(speed: Float) {}
    }

    private val activity get() = composeRule.activity
    private val app get() = activity.application

    private fun openMap() {
        composeRule.setContent {
            DerechAgavApp(
                map = standInMap,
                currentStreet = standInStreet,
                stories = { standInStories },
                narrator = { standInNarrator },
            )
        }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.waitForIdle()
    }

    /** Answers the system's location prompt, as the user would. */
    private fun answerLocationPrompt(vararg granted: String) {
        val request = shadowOf(activity).lastRequestedPermission
        shadowOf(app).grantPermissions(*granted)
        val results = request.requestedPermissions
            .map { if (it in granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED }
            .toIntArray()
        @Suppress("DEPRECATION")
        activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, results)
        composeRule.waitForIdle()
    }

    @Test
    fun `starts on onboarding`() {
        composeRule.setContent { DerechAgavApp(map = standInMap, currentStreet = standInStreet) }

        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        composeRule.onAllNodesWithTag("map").assertCountEquals(0)
    }

    @Test
    fun `get started opens the map`() {
        composeRule.setContent { DerechAgavApp(map = standInMap, currentStreet = standInStreet) }

        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithTag("map").assertIsDisplayed()
        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
    }

    @Test
    fun `the map credits OpenStreetMap behind an info button`() {
        composeRule.setContent { DerechAgavApp(map = standInMap, currentStreet = standInStreet) }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.onAllNodesWithText("© OpenStreetMap contributors").assertCountEquals(0)

        composeRule.onNodeWithContentDescription("Map credits").performClick()

        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed()
    }

    @Test
    fun `the map asks for location behind a banner`() {
        openMap()

        composeRule.onNodeWithText("Unlock stories as you walk").assertIsDisplayed()
        composeRule.onNodeWithText("Only while you're using the app").assertIsDisplayed()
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
        composeRule.onAllNodesWithText("Unlock stories as you walk").assertCountEquals(0)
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
    fun `declining in the system prompt hides the banner and shows no location`() {
        openMap()
        composeRule.onNodeWithText("Allow").performClick()

        answerLocationPrompt()

        assertFalse(mapShowsLocation)
        composeRule.onAllNodesWithText("Unlock stories as you walk").assertCountEquals(0)
    }

    @Test
    fun `not now hides the banner without using up the system prompt`() {
        openMap()

        composeRule.onNodeWithContentDescription("Not now").performClick()

        composeRule.onAllNodesWithText("Unlock stories as you walk").assertCountEquals(0)
        assertNull(shadowOf(activity).lastRequestedPermission)
        assertFalse(mapShowsLocation)
    }

    @Test
    fun `if location is already allowed, the map shows where you are without asking`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        openMap()

        assertTrue(mapShowsLocation)
        composeRule.onAllNodesWithText("Unlock stories as you walk").assertCountEquals(0)
    }

    @Test
    fun `once location is allowed, the map shows the street you're on`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "בן יהודה", nameEn = "Ben Yehuda", lines = emptyList())

        openMap()

        assertTrue(streetAskedFor)
        composeRule.onNodeWithText("Ben Yehuda").assertIsDisplayed()
    }

    @Test
    fun `a street with no English name shows its Hebrew name`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "1063", nameEn = null, lines = emptyList())

        openMap()

        composeRule.onNodeWithText("1063").assertIsDisplayed()
    }

    @Test
    fun `on a street with a story, the story plays in the mini player`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList())

        openMap()

        assertEquals(listOf("You're on Dizengoff, named after Meir Dizengoff. The first mayor."), spoken)
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onNodeWithContentDescription("Pause").assertIsDisplayed()
    }

    @Test
    fun `pause in the mini player pauses the story`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList())
        openMap()

        composeRule.onNodeWithContentDescription("Pause").performClick()

        composeRule.onNodeWithContentDescription("Play").assertIsDisplayed()
    }

    /** Opens the map on Dizengoff, whose story plays, and taps the mini player. */
    private fun openFullPlayer() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList())
        openMap()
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

    @Test
    fun `the speed button changes the reading speed`() {
        openFullPlayer()
        composeRule.onNodeWithText("1×").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Reading speed").performClick()

        composeRule.onNodeWithText("1.25×").assertIsDisplayed()
    }

    @Test
    fun `on a street with no story, there's no mini player`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        streetYoureOn = Street(name = "1063", nameEn = null, lines = emptyList())

        openMap()

        assertTrue(spoken.isEmpty())
        composeRule.onAllNodesWithContentDescription("Pause").assertCountEquals(0)
    }

    @Test
    fun `without location, the app doesn't look for the street you're on`() {
        streetYoureOn = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList())

        openMap()

        assertFalse(streetAskedFor)
        composeRule.onAllNodesWithText("Dizengoff").assertCountEquals(0)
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

package com.derechagav.about

import android.content.Intent
import android.provider.Settings
import androidx.activity.ComponentActivity
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsNotEnabled
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.hasClickAction
import androidx.compose.ui.test.hasScrollToNodeAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class AboutScreenTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val activity get() = composeRule.activity

    private var backs = 0

    @Before
    fun showAbout() {
        pretendVersion("1.0", build = 12)
        composeRule.setContent { DerechAgavTheme { AboutScreen(onBack = { backs++ }, useMobileData = false, onUseMobileDataChange = {}) } }
    }

    private fun startedIntent(): Intent = shadowOf(activity).nextStartedActivity

    @Test
    fun `shows the app's version and build`() {
        composeRule.onNodeWithText("Version 1.0 (build 12)").assertIsDisplayed()
    }

    @Test
    fun `a debug build shows its commit without a build number, so it fits beside the tower in the image`() {
        pretendVersion("1.0-1f1bec0", build = 1)

        assertEquals("Version 1.0-1f1bec0", activity.versionText())
    }

    @Test
    fun `opens with the beach image from onboarding`() {
        composeRule.onNodeWithTag("about image").assertIsDisplayed()
    }

    @Test
    fun `Made by Stuart goes straight to the app being free, with no bio before it`() {
        composeRule.onNodeWithText("Living in Tel Aviv", substring = true).assertDoesNotExist()
        composeRule.onNodeWithText("Derech Agav is free, with no ads.", substring = true).performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `doesn't ask for support while there's no way to give it`() {
        composeRule.onNodeWithText("Support the app").assertDoesNotExist()
        composeRule.onNodeWithText("help keep it going", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the back arrow goes back`() {
        composeRule.onNodeWithContentDescription("Back").performClick()

        assertEquals(1, backs)
    }

    @Test
    fun `Send feedback writes an email to the feedback address`() {
        composeRule.onNodeWithText("Send feedback").performScrollTo().performClick()

        val intent = startedIntent()
        assertEquals(Intent.ACTION_SENDTO, intent.action)
        assertEquals("mailto:feedback@derechagav.com", intent.dataString)
    }

    @Test
    fun `Rate the app is disabled until the app is on Google Play`() {
        composeRule.onNodeWithText("Rate the app").performScrollTo().assertIsNotEnabled()
    }

    @Test
    fun `a link row reaches the card's edges, so a tap's ripple fills the card, with its text in line with the card's title`() {
        val settings = composeRule.onNodeWithText("Settings").performScrollTo().getBoundsInRoot()
        val permissions = composeRule.onNodeWithText("Permissions", useUnmergedTree = true).performScrollTo().getBoundsInRoot()
        val row = composeRule.onNode(hasClickAction() and hasText("Permissions")).getBoundsInRoot()

        assertEquals(settings.left, permissions.left)
        assertEquals(settings.left - 16.dp, row.left)
    }

    @Test
    fun `Permissions opens the app's page in Android settings`() {
        composeRule.onNodeWithText("Permissions").performScrollTo().performClick()

        val intent = startedIntent()
        assertEquals(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, intent.action)
        assertEquals("package:${activity.packageName}", intent.dataString)
    }

    @Test
    fun `Privacy opens the privacy policy`() {
        composeRule.onNodeWithText("Privacy").performScrollTo().performClick()

        val intent = startedIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://files.derechagav.com/privacy", intent.dataString)
    }

    @Test
    fun `credits OpenStreetMap, with a link to its copyright page`() {
        composeRule.onNodeWithText("Map data").performScrollTo().assertIsDisplayed()

        composeRule.onNodeWithText("OpenStreetMap contributors", substring = true).performScrollTo().performClick()

        val intent = startedIntent()
        assertEquals(Intent.ACTION_VIEW, intent.action)
        assertEquals("https://www.openstreetmap.org/copyright", intent.dataString)
    }

    @Test
    fun `credits the street guide, the narration and the portraits`() {
        listOf("Street stories", "Narration", "Images").forEach {
            composeRule.onNodeWithText(it).performScrollTo().assertIsDisplayed()
        }
    }

    @Test
    fun `says the images are made with Gemini`() {
        composeRule.onNodeWithText("Artist's impressions, made with Google Gemini.").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `links to the source code on GitHub`() {
        composeRule.onNodeWithText("Source code on GitHub").performScrollTo().performClick()

        assertTrue(startedIntent().dataString == "https://github.com/stuartizon/derech-agav")
    }

    @Test
    fun `Licenses lists the libraries the app ships with`() {
        composeRule.onNodeWithText("Licenses").performScrollTo().performClick()

        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("MapLibre Android"))
        composeRule.onNodeWithText("MapLibre Android").assertIsDisplayed()
    }

    @Test
    fun `MapLibre's license includes the notices of the libraries inside its map engine`() {
        composeRule.onNodeWithText("Licenses").performScrollTo().performClick()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("MapLibre Android"))

        composeRule.onNodeWithText("MapLibre Android").performClick()

        composeRule.onNodeWithText("RapidJSON", substring = true).assertExists()
    }

    @Test
    fun `back from the licenses goes back to About`() {
        composeRule.onNodeWithText("Licenses").performScrollTo().performClick()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("Source code on GitHub").performScrollTo().assertIsDisplayed()
        assertEquals(0, backs)
    }

    @Test
    fun `back from a license goes back to the list of libraries`() {
        composeRule.onNodeWithText("Licenses").performScrollTo().performClick()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("MapLibre Android"))
        composeRule.onNodeWithText("MapLibre Android").performClick()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("MapLibre Android").assertIsDisplayed()
        composeRule.onNodeWithText("RapidJSON", substring = true).assertDoesNotExist()
    }

    @Test
    fun `the font is under Licenses, with its license, not in the credits`() {
        composeRule.onNodeWithText("Font").assertDoesNotExist()
        composeRule.onNodeWithText("Licenses").performScrollTo().performClick()
        composeRule.onNode(hasScrollToNodeAction()).performScrollToNode(hasText("Rubik"))

        composeRule.onNodeWithText("Rubik").performClick()

        composeRule.onNodeWithText("SIL OPEN FONT LICENSE", substring = true).assertExists()
    }
}

package com.derechagav.onboarding

import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class OnboardingScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    @Test
    fun `shows the pitch and what the app does`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }

        composeRule.onNodeWithText("Tel Aviv's streets are named after people. Meet them as you walk.")
            .performScrollTo()
            .assertIsDisplayed()
        composeRule.onNodeWithText("Auto-play while you walk, or tap to listen").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Your location never leaves your phone").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `shows the app's name over the beach illustration`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }

        composeRule.onNodeWithText("Derech Agav").assertIsDisplayed()
        composeRule.onNodeWithText("דרך אגב").assertIsDisplayed()
        composeRule.onNodeWithTag("onboarding illustration").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `says the stories download before tapping get started`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }

        composeRule.onNodeWithText("Over 1,800 stories work offline once downloaded").performScrollTo().assertIsDisplayed()
        composeRule.onNodeWithText("Get started downloads the stories, about 800 MB, on Wi-Fi.").assertIsDisplayed()
        composeRule.onNodeWithText("No account needed.").assertIsDisplayed()
    }

    @Test
    @Config(qualifiers = "w384dp-h740dp")
    fun `fits on a Galaxy-sized screen without scrolling`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }

        composeRule.onNodeWithText("Derech Agav").assertIsDisplayed()
        composeRule.onNodeWithText("Over 1,800 stories work offline once downloaded").assertIsDisplayed()
        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        composeRule.onNodeWithText("No account needed.").assertIsDisplayed()
    }

    @Test
    fun `get started calls back when tapped`() {
        var gotStarted = false
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = { gotStarted = true }) } }

        composeRule.onNodeWithText("Get started").assertHasClickAction().performClick()

        assertTrue(gotStarted)
    }
}

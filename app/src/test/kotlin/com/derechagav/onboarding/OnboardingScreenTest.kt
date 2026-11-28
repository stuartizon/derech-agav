package com.derechagav.onboarding

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertHasClickAction
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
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
        composeRule.onNodeWithText("Location is used only while you're using the app").performScrollTo().assertIsDisplayed()
    }

    @Test
    fun `leaves the top of the screen plain until the design is done`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }

        composeRule.onAllNodesWithText("BIALIK ST").assertCountEquals(0)
        composeRule.onAllNodesWithText("Derech Agav").assertCountEquals(0)
    }

    @Test
    fun `get started calls back when tapped`() {
        var gotStarted = false
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = { gotStarted = true }) } }

        composeRule.onNodeWithText("Get started").assertHasClickAction().performClick()

        assertTrue(gotStarted)
    }
}

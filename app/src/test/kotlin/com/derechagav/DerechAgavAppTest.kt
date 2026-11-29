package com.derechagav

import androidx.compose.foundation.layout.Box
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithTag
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class DerechAgavAppTest {

    @get:Rule
    val composeRule = createComposeRule()

    // MapLibre draws with OpenGL, which Robolectric can't run, so tests use a stand-in.
    private val standInMap = @androidx.compose.runtime.Composable { modifier: Modifier ->
        Box(modifier.testTag("map"))
    }

    @Test
    fun `starts on onboarding`() {
        composeRule.setContent { DerechAgavApp(map = standInMap) }

        composeRule.onNodeWithText("Get started").assertIsDisplayed()
        composeRule.onAllNodesWithTag("map").assertCountEquals(0)
    }

    @Test
    fun `get started opens the map`() {
        composeRule.setContent { DerechAgavApp(map = standInMap) }

        composeRule.onNodeWithText("Get started").performClick()

        composeRule.onNodeWithTag("map").assertIsDisplayed()
        composeRule.onAllNodesWithText("Get started").assertCountEquals(0)
    }

    @Test
    fun `the map credits OpenStreetMap behind an info button`() {
        composeRule.setContent { DerechAgavApp(map = standInMap) }
        composeRule.onNodeWithText("Get started").performClick()
        composeRule.onAllNodesWithText("© OpenStreetMap contributors").assertCountEquals(0)

        composeRule.onNodeWithContentDescription("Map credits").performClick()

        composeRule.onNodeWithText("© OpenStreetMap contributors").assertIsDisplayed()
    }
}

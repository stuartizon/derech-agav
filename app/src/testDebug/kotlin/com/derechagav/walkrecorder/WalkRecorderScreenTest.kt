package com.derechagav.walkrecorder

import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkRecorderScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var started = false
    private var stopped = false
    private var shared: File? = null

    private fun show(recording: Boolean = false, walks: List<WalkSummary> = emptyList(), needsPreciseLocation: Boolean = false) {
        composeRule.setContent {
            WalkRecorderScreen(
                recording = recording,
                walks = walks,
                needsPreciseLocation = needsPreciseLocation,
                onStart = { started = true },
                onStop = { stopped = true },
                onShare = { shared = it },
            )
        }
    }

    @Test
    fun `starts recording`() {
        show(recording = false)

        composeRule.onNodeWithText("Start recording").performClick()

        assertTrue(started)
        composeRule.onAllNodesWithText("Stop recording").assertCountEquals(0)
    }

    @Test
    fun `stops recording`() {
        show(recording = true)

        composeRule.onNodeWithText("Recording…", substring = true).assertExists()
        composeRule.onNodeWithText("Stop recording").performClick()

        assertTrue(stopped)
        composeRule.onAllNodesWithText("Start recording").assertCountEquals(0)
    }

    @Test
    fun `explains that recording needs precise location`() {
        show(needsPreciseLocation = true)

        composeRule.onNodeWithText("Recording a walk needs precise location.", substring = true).assertExists()
    }

    @Test
    fun `lists saved walks and shares one`() {
        val walks = listOf(
            WalkSummary(File("walk-20261129-170500.gpx"), points = 754, durationMillis = 754_000, sizeBytes = 120_000),
            WalkSummary(File("walk-20261129-160000.gpx"), points = 1, durationMillis = 0, sizeBytes = 600),
        )
        show(walks = walks)

        composeRule.onNodeWithText("walk-20261129-170500.gpx").assertExists()
        composeRule.onNodeWithText("754 points · 12 min 34 s · 118 KB").assertExists()
        composeRule.onNodeWithText("walk-20261129-160000.gpx").assertExists()
        composeRule.onNodeWithText("1 point · 0 min 0 s · 1 KB").assertExists()
        composeRule.onAllNodesWithText("Share")[1].performClick()

        assertEquals(walks[1].file, shared)
    }

    @Test
    fun `says when there are no walks yet`() {
        show(walks = emptyList())

        composeRule.onNodeWithText("No walks recorded yet").assertExists()
    }
}

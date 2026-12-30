package com.derechagav.walk

import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import com.derechagav.stories.recordedStory
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkSummarySheetTest {

    @get:Rule
    val composeRule = createComposeRule()

    private var dones = 0
    private var myTelAvivs = 0

    private fun show(summary: WalkSummary) {
        composeRule.setContent {
            DerechAgavTheme {
                WalkSummarySheet(summary, onMyTelAviv = { myTelAvivs++ }, onDone = { dones++ })
            }
        }
    }

    private fun stories(vararg names: String) = names.mapIndexed { i, name -> recordedStory(id = i, name = name, text = "A story.") }

    @Test
    fun `shows the time walked and the streets walked`() {
        show(WalkSummary(minutes = 25, streets = 5, newStories = stories("Meir Dizengoff")))

        composeRule.onNodeWithText("Walk finished").assertIsDisplayed()
        composeRule.onNodeWithText("Nice walk. Here's how it went.").assertIsDisplayed()
        composeRule.onNodeWithText("25 min").assertIsDisplayed()
        composeRule.onNodeWithText("5").assertIsDisplayed()
        composeRule.onNodeWithText("streets walked").assertIsDisplayed()
    }

    @Test
    fun `a walk along one street counts a street, not streets`() {
        show(WalkSummary(minutes = 25, streets = 1, newStories = stories("Meir Dizengoff")))

        composeRule.onNodeWithText("1").assertIsDisplayed()
        composeRule.onNodeWithText("street walked").assertIsDisplayed()
    }

    @Test
    fun `an hour or more shows as hours and minutes, to fit on one line`() {
        show(WalkSummary(minutes = 130, streets = 41, newStories = emptyList()))

        composeRule.onNodeWithText("2h 10m").assertIsDisplayed()
    }

    @Test
    fun `names each of up to four new stories`() {
        show(WalkSummary(minutes = 25, streets = 4, newStories = stories("Meir Dizengoff", "Moses ibn Ezra", "Ahad Ha'am", "Edmund Allenby")))

        composeRule.onNodeWithText("NEW STORIES HEARD").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onNodeWithText("Edmund Allenby").assertIsDisplayed()
    }

    @Test
    fun `more than four new stories names the first two and counts the others`() {
        show(WalkSummary(minutes = 130, streets = 41, newStories = stories("Meir Dizengoff", "Hayim Nahman Bialik", "Theodor Herzl", "Ahad Ha'am", "Edmund Allenby")))

        composeRule.onNodeWithText("Meir Dizengoff, Hayim Nahman Bialik and 3 others").assertIsDisplayed()
    }

    @Test
    fun `with no new stories, says so under the counts, where they'd be`() {
        show(WalkSummary(minutes = 40, streets = 6, newStories = emptyList()))

        composeRule.onNodeWithText("Nice walk. Here's how it went.").assertIsDisplayed()
        val counts = composeRule.onNodeWithText("streets walked").getBoundsInRoot()
        val message = composeRule.onNodeWithText("No new stories this time.").assertIsDisplayed().getBoundsInRoot()
        assertTrue(message.top > counts.bottom)
        composeRule.onNodeWithText("NEW STORIES HEARD").assertDoesNotExist()
    }

    @Test
    fun `a walk that timed out says why`() {
        show(WalkSummary(minutes = 48, streets = 5, newStories = emptyList(), timedOut = true))

        composeRule.onNodeWithText("Your walk ended").assertIsDisplayed()
        composeRule.onNodeWithText("You hadn't moved for 20 minutes, so we ended the walk to save your battery.").assertIsDisplayed()
        composeRule.onNodeWithText("48 min").assertIsDisplayed()
        composeRule.onNodeWithText("Walk finished").assertDoesNotExist()
    }

    @Test
    fun `Done closes it`() {
        show(WalkSummary(minutes = 25, streets = 1, newStories = stories("Meir Dizengoff")))

        composeRule.onNodeWithText("Done").performClick()
        composeRule.waitForIdle()

        assertEquals(1, dones)
    }

    @Test
    fun `Done slides it down before closing it`() {
        show(WalkSummary(minutes = 25, streets = 1, newStories = stories("Meir Dizengoff")))
        val title = composeRule.onNodeWithText("Walk finished")
        val open = title.getBoundsInRoot().top
        composeRule.mainClock.autoAdvance = false

        composeRule.onNodeWithText("Done").performClick()
        composeRule.mainClock.advanceTimeBy(100)

        assertTrue(title.getBoundsInRoot().top > open)
        assertEquals(0, dones)

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(1, dones)
    }

    @Test
    fun `My Tel Aviv opens My Tel Aviv`() {
        show(WalkSummary(minutes = 25, streets = 1, newStories = stories("Meir Dizengoff")))

        composeRule.onNodeWithText("My Tel Aviv").performClick()

        assertEquals(1, myTelAvivs)
    }
}

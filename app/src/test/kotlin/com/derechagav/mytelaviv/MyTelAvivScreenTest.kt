package com.derechagav.mytelaviv

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performTextInput
import com.derechagav.stories.recordedStory
import com.derechagav.ui.theme.DerechAgavTheme
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MyTelAvivScreenTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun show(collected: Collected?) {
        composeRule.setContent {
            DerechAgavTheme { MyTelAvivScreen(collected, onBack = {}, onAbout = {}) }
        }
    }

    @Test
    fun `shows the stories heard and the streets colored in, each of all there are`() {
        val stories = listOf(
            recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism."),
            recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."),
        )
        show(Collected(stories = stories, streets = 3, allStories = 1851, allStreets = 1930))

        composeRule.onNodeWithText("stories heard").assertIsDisplayed()
        composeRule.onNodeWithText("of 1,851").assertIsDisplayed()
        composeRule.onNodeWithText("streets colored in").assertIsDisplayed()
        composeRule.onNodeWithText("of 1,930").assertIsDisplayed()
        composeRule.onNodeWithText("Theodor Herzl").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `before the first walk, says the stories collect here`() {
        show(Collected(stories = emptyList(), streets = 0, allStories = 1851, allStreets = 1930))

        composeRule.onNodeWithText("Your stories collect here").assertIsDisplayed()
    }

    @Test
    fun `while the stories are being read, shows neither the counts nor the empty state`() {
        show(null)

        composeRule.onNodeWithText("My Tel Aviv").assertIsDisplayed()
        composeRule.onAllNodesWithText("stories heard").assertCountEquals(0)
        composeRule.onAllNodesWithText("Your stories collect here").assertCountEquals(0)
    }

    @Test
    fun `searching shows only the stories heard whose name matches`() {
        val stories = listOf(
            recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism."),
            recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."),
        )
        show(Collected(stories = stories, streets = 3, allStories = 1851, allStreets = 1930))

        composeRule.onNodeWithText("Search your stories").performTextInput("dizen")

        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Theodor Herzl").assertCountEquals(0)
    }

    @Test
    fun `searching for a name no story heard has says so`() {
        val stories = listOf(recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism."))
        show(Collected(stories = stories, streets = 1, allStories = 1851, allStreets = 1930))

        composeRule.onNodeWithText("Search your stories").performTextInput("allenby")

        composeRule.onNodeWithText("No stories you've heard match \u201callenby\u201d").assertIsDisplayed()
    }

    @Test
    fun `before the first walk, there's nothing to search`() {
        show(Collected(stories = emptyList(), streets = 0, allStories = 1851, allStreets = 1930))

        composeRule.onAllNodesWithText("Search your stories").assertCountEquals(0)
    }

    @Test
    fun `Back while typing a search leaves the field, and only the next Back leaves the screen`() {
        val stories = listOf(recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."))
        var backs = 0
        lateinit var dispatcher: OnBackPressedDispatcher
        composeRule.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            DerechAgavTheme {
                MyTelAvivScreen(
                    Collected(stories = stories, streets = 1, allStories = 1851, allStreets = 1930),
                    onBack = { backs++ },
                    onAbout = {},
                )
            }
        }
        composeRule.onNodeWithText("Search your stories").performTextInput("dizen")

        composeRule.runOnIdle { dispatcher.onBackPressed() }

        composeRule.onNodeWithText("dizen").assertIsNotFocused()
        assertEquals(0, backs)

        composeRule.runOnIdle { dispatcher.onBackPressed() }

        composeRule.runOnIdle { assertEquals(1, backs) }
    }

    private val someStories = listOf(recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."))

    @Test
    fun `Places shows how much of each neighborhood is colored in, in place of the stories`() {
        show(
            Collected(
                stories = someStories, streets = 15, allStories = 1851, allStreets = 1930,
                neighborhoods = listOf(Neighborhood("Lev HaIr", 15, 48), Neighborhood("Florentin", 0, 30), Neighborhood("Shapira", 0, 1)),
            ),
        )
        composeRule.onAllNodesWithText("Lev HaIr").assertCountEquals(0)

        composeRule.onNodeWithText("Places").performClick()

        composeRule.onNodeWithText("Lev HaIr").assertIsDisplayed()
        composeRule.onNodeWithText("15 of 48 streets").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 30 streets").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 1 street").assertIsDisplayed()
        composeRule.onNodeWithText("streets colored in").assertIsDisplayed()
        composeRule.onAllNodesWithText("Meir Dizengoff").assertCountEquals(0)

        composeRule.onNodeWithText("Stories").performClick()

        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Lev HaIr").assertCountEquals(0)
    }

    @Test
    fun `before the first walk, Places says streets count toward their neighborhoods`() {
        show(
            Collected(
                stories = emptyList(), streets = 0, allStories = 1851, allStreets = 1930,
                neighborhoods = listOf(Neighborhood("Florentin", 0, 30)),
            ),
        )

        composeRule.onNodeWithText("Places").performClick()

        composeRule.onNodeWithText("Color in Tel Aviv").assertIsDisplayed()
        composeRule.onAllNodesWithText("Florentin").assertCountEquals(0)
    }
}

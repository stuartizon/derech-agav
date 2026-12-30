package com.derechagav.mytelaviv

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.assertCountEquals
import androidx.compose.ui.test.assertIsNotFocused
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.hasScrollToIndexAction
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onAllNodesWithText
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollToNode
import androidx.compose.ui.test.performTextInput
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.size
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.derechagav.stories.StoryImage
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
    fun `shows the stories heard, without totals above the tabs`() {
        val stories = listOf(
            recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism."),
            recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor of Tel Aviv."),
        )
        show(Collected(stories = stories))

        composeRule.onAllNodesWithText("stories heard").assertCountEquals(0)
        composeRule.onAllNodesWithText("streets colored in").assertCountEquals(0)
        composeRule.onNodeWithText("Theodor Herzl").assertIsDisplayed()
        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
    }

    @Test
    fun `before the first story, says the stories collect here, without counts or tabs`() {
        show(Collected(stories = emptyList()))

        composeRule.onNodeWithText("Your stories collect here").assertIsDisplayed()
        composeRule.onAllNodesWithText("stories heard").assertCountEquals(0)
        composeRule.onAllNodesWithText("streets colored in").assertCountEquals(0)
        composeRule.onAllNodesWithText("Stories").assertCountEquals(0)
        composeRule.onAllNodesWithText("Neighborhoods").assertCountEquals(0)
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
        show(Collected(stories = stories))

        composeRule.onNodeWithText("Search your stories").performTextInput("dizen")

        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Theodor Herzl").assertCountEquals(0)
    }

    @Test
    fun `searching for a name no story heard has says so`() {
        val stories = listOf(recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism."))
        show(Collected(stories = stories))

        composeRule.onNodeWithText("Search your stories").performTextInput("allenby")

        composeRule.onNodeWithText("No stories you've heard match \u201callenby\u201d").assertIsDisplayed()
    }

    @Test
    fun `before the first walk, there's nothing to search`() {
        show(Collected(stories = emptyList()))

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
                    Collected(stories = stories),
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
    fun `Neighborhoods shows how much of each is colored in, in place of the stories`() {
        show(
            Collected(
                stories = someStories,
                neighborhoods = listOf(Neighborhood("Lev HaIr", 15, 48), Neighborhood("Florentin", 0, 30)),
            ),
        )
        composeRule.onAllNodesWithText("Lev HaIr").assertCountEquals(0)

        composeRule.onNodeWithText("Neighborhoods").performClick()

        composeRule.onNodeWithText("Lev HaIr").assertIsDisplayed()
        composeRule.onNodeWithText("15 of 48 streets").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 30 streets").assertIsDisplayed()
        composeRule.onAllNodesWithText("Meir Dizengoff").assertCountEquals(0)

        composeRule.onNodeWithText("Stories").performClick()

        composeRule.onNodeWithText("Meir Dizengoff").assertIsDisplayed()
        composeRule.onAllNodesWithText("Lev HaIr").assertCountEquals(0)
    }

    @Test
    fun `the last stories scroll clear of the phone's buttons`() {
        val stories = (1..30).map { recordedStory(id = it, name = "Story $it", text = "A story.") }
        val buttons = 48.dp
        val insets = WindowInsetsCompat.Builder()
            .setInsets(
                WindowInsetsCompat.Type.navigationBars(),
                Insets.of(0, 0, 0, with(composeRule.density) { buttons.roundToPx() }),
            )
            .build()
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                DerechAgavTheme {
                    MyTelAvivScreen(
                        Collected(stories = stories),
                        onBack = {},
                        onAbout = {},
                    )
                }
            }
        }

        val list = composeRule.onNode(hasScrollToIndexAction())
        list.performScrollToNode(hasText("Story 30"))
        list.performTouchInput { swipeUp() }

        val listBottom = list.getUnclippedBoundsInRoot().bottom
        val nameBottom = composeRule.onNodeWithText("Story 30").getUnclippedBoundsInRoot().bottom
        // The list's own space at the end stays, above the buttons.
        assertEquals((buttons + 32.dp).value, (listBottom - nameBottom).value, 1f)
    }

    private val herzl = recordedStory(id = 740, name = "Theodor Herzl", text = "The father of Zionism.")

    private fun scrollTo(text: String) {
        composeRule.onNode(hasScrollToIndexAction()).performScrollToNode(hasText(text))
    }

    /** Herzl's story heard, in one group, and none in the other. */
    private val grouped = Collected(
        stories = listOf(herzl),
        groups = listOf(
            CollectedGroup("Zionists", Color.Blue, StoryImage("file:///herzl.webp"), all = 286, listOf(CollectedSubgroup("Herzl's circle", listOf(herzl), all = 11))),
            CollectedGroup("Places", Color.Red, StoryImage("file:///jaffa.webp"), all = 201, listOf(CollectedSubgroup("Kibbutzim", emptyList(), all = 43))),
        ),
    )

    @Test
    fun `Back pressed twice quickly in a group leaves My Tel Aviv too`() {
        var backs = 0
        lateinit var dispatcher: OnBackPressedDispatcher
        composeRule.setContent {
            dispatcher = LocalOnBackPressedDispatcherOwner.current!!.onBackPressedDispatcher
            DerechAgavTheme { MyTelAvivScreen(grouped, onBack = { backs++ }, onAbout = {}) }
        }
        composeRule.onNodeWithText("Zionists").performClick()
        composeRule.waitForIdle()

        composeRule.mainClock.autoAdvance = false
        composeRule.runOnUiThread { dispatcher.onBackPressed() }
        composeRule.mainClock.advanceTimeBy(100)
        assertEquals(0, backs)
        composeRule.runOnUiThread { dispatcher.onBackPressed() }

        assertEquals(1, backs)
    }

    @Test
    fun `shows every group, with how many of its stories you've heard, in place of the stories`() {
        show(grouped)

        composeRule.onNodeWithText("Zionists").assertIsDisplayed()
        composeRule.onNodeWithText("1 of 286").assertIsDisplayed()
        scrollTo("Places")
        composeRule.onNodeWithText("Places").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 201").assertIsDisplayed()
        composeRule.onAllNodesWithText("Theodor Herzl").assertCountEquals(0)
    }

    @Test
    fun `tapping a group opens its stories, and the back arrow goes back to the groups`() {
        show(grouped)

        composeRule.onNodeWithText("Zionists").performClick()

        // The group's own count is only on its band.
        composeRule.onAllNodesWithText("1 of 286", substring = true).assertCountEquals(0)
        composeRule.onNodeWithText("Herzl's circle").assertIsDisplayed()
        composeRule.onNodeWithText("1 of 11").assertIsDisplayed()
        composeRule.onNodeWithText("Theodor Herzl").assertIsDisplayed()

        composeRule.onNodeWithContentDescription("Back").performClick()

        composeRule.onNodeWithText("Zionists").assertIsDisplayed()
        composeRule.onAllNodesWithText("Theodor Herzl").assertCountEquals(0)
    }

    @Test
    fun `a group with no story heard shows its subgroups`() {
        show(grouped)

        scrollTo("Places")
        composeRule.onNodeWithText("Places").performClick()

        composeRule.onNodeWithText("Kibbutzim").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 43").assertIsDisplayed()
        composeRule.onAllNodesWithText("Your stories collect here").assertCountEquals(0)
    }

    @Test
    fun `searching looks through the stories of every group`() {
        show(grouped)

        composeRule.onNodeWithText("Search your stories").performTextInput("herzl")

        composeRule.onNodeWithText("Theodor Herzl").assertIsDisplayed()
        composeRule.onAllNodesWithText("Places").assertCountEquals(0)
    }

    @Test
    fun `every card is the same size, however long its name`() {
        val names = listOf("Av", "The Righteous Among the Nations of Bulgaria")
        val stories = names.mapIndexed { i, name -> recordedStory(id = i, name = name, text = "A story.") }
        show(Collected(stories = stories))

        val sizes = names.map { composeRule.onNodeWithText(it).getUnclippedBoundsInRoot().size }

        assertEquals(1, sizes.distinct().size)
    }
}

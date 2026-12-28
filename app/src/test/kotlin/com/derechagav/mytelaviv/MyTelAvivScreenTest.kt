package com.derechagav.mytelaviv

import androidx.activity.OnBackPressedDispatcher
import androidx.activity.compose.LocalOnBackPressedDispatcherOwner
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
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
    fun `before the first walk, says the stories collect here, without tabs`() {
        show(Collected(stories = emptyList(), streets = 0, allStories = 1851, allStreets = 1930))

        composeRule.onNodeWithText("Your stories collect here").assertIsDisplayed()
        composeRule.onAllNodesWithText("Stories").assertCountEquals(0)
        composeRule.onAllNodesWithText("Neighborhoods").assertCountEquals(0)
    }

    @Test
    fun `leaves out how many there are until the stories have downloaded, without moving anything`() {
        var all by mutableStateOf(0)
        composeRule.setContent {
            DerechAgavTheme {
                val collected = Collected(stories = emptyList(), streets = 0, allStories = all, allStreets = all)
                MyTelAvivScreen(collected, onBack = {}, onAbout = {})
            }
        }
        val message = composeRule.onNodeWithText("Your stories collect here")
        val top = message.getUnclippedBoundsInRoot().top
        composeRule.onAllNodesWithText("of 0").assertCountEquals(0)

        all = 1851

        composeRule.onAllNodesWithText("of 1,851").assertCountEquals(2)
        assertEquals(top, message.getUnclippedBoundsInRoot().top)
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
    fun `Neighborhoods shows how much of each is colored in, in place of the stories`() {
        show(
            Collected(
                stories = someStories, streets = 15, allStories = 1851, allStreets = 1930,
                neighborhoods = listOf(Neighborhood("Lev HaIr", 15, 48), Neighborhood("Florentin", 0, 30)),
            ),
        )
        composeRule.onAllNodesWithText("Lev HaIr").assertCountEquals(0)

        composeRule.onNodeWithText("Neighborhoods").performClick()

        composeRule.onNodeWithText("Lev HaIr").assertIsDisplayed()
        composeRule.onNodeWithText("15 of 48 streets").assertIsDisplayed()
        composeRule.onNodeWithText("0 of 30 streets").assertIsDisplayed()
        composeRule.onNodeWithText("streets colored in").assertIsDisplayed()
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
                        Collected(stories = stories, streets = 30, allStories = 1851, allStreets = 1930),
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
        stories = listOf(herzl), streets = 1, allStories = 1851, allStreets = 1930,
        groups = listOf(
            CollectedGroup("Zionists", Color.Blue, StoryImage("file:///herzl.webp"), all = 286, listOf(CollectedSubgroup("Herzl's circle", listOf(herzl), all = 11))),
            CollectedGroup("Places", Color.Red, StoryImage("file:///jaffa.webp"), all = 201, subgroups = emptyList()),
        ),
    )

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
    fun `a group with no story heard says how to get some`() {
        show(grouped)

        scrollTo("Places")
        composeRule.onNodeWithText("Places").performClick()

        composeRule.onNodeWithText("Your stories collect here").assertIsDisplayed()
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
        show(Collected(stories = stories, streets = 2, allStories = 1851, allStreets = 1930))

        val sizes = names.map { composeRule.onNodeWithText(it).getUnclippedBoundsInRoot().size }

        assertEquals(1, sizes.distinct().size)
    }
}

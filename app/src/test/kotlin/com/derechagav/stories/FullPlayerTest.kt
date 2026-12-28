package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshots.Snapshot
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.click
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.getUnclippedBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.text.TextLayoutResult
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.Sand
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaLight
import com.derechagav.walk.WalkProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w384dp-h832dp")
// Native graphics measure text as a phone does, so a long name wraps where it would on one.
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class FullPlayerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private fun playing(name: String, street: String) = NowPlaying(
        story = recordedStory(id = 1, name = name, text = "A story."),
        street = street,
        playing = true,
        progress = 0f,
    )

    @Test
    fun `a long name keeps the controls where a short one has them`() {
        var nowPlaying by mutableStateOf(playing("Meir Dizengoff", "Dizengoff"))
        composeRule.setContent { FullPlayer(nowPlaying, PlayerControls(), onMinimize = {}) }
        val short = composeRule.onNodeWithContentDescription("Pause").getBoundsInRoot().top

        nowPlaying = playing("Dr. Micha Josef Berdyczewski", "Berdyczewski")
        composeRule.waitForIdle()

        assertEquals(short, composeRule.onNodeWithContentDescription("Pause").getBoundsInRoot().top)
    }

    @Test
    fun `the picture is as wide as the controls`() {
        composeRule.setContent { FullPlayer(playing("Meir Dizengoff", "Dizengoff"), PlayerControls(), onMinimize = {}) }

        val portrait = composeRule.onNodeWithTag("portrait").captureToImage().toPixelMap()
        val middle = portrait.width / 2
        // With no image, it's a square of light sea.
        assertEquals(SeaLight, portrait[29, middle])
        assertEquals(SeaLight, portrait[portrait.width - 30, middle])
    }

    @Test
    fun `the arrow is level with the handle`() {
        composeRule.setContent { FullPlayer(playing("Meir Dizengoff", "Dizengoff"), PlayerControls(), onMinimize = {}) }

        val arrow = composeRule.onNodeWithContentDescription("Minimize").getUnclippedBoundsInRoot()
        val handle = composeRule.onNodeWithTag("handle").getUnclippedBoundsInRoot()
        // To within the half pixel lost by drawing on whole ones.
        assertEquals((handle.top + handle.bottom).value / 2, (arrow.top + arrow.bottom).value / 2, 0.5f)
    }

    @Test
    fun `the arrow can be tapped just below it too`() {
        var minimized = false
        composeRule.setContent { FullPlayer(playing("Meir Dizengoff", "Dizengoff"), PlayerControls(), onMinimize = { minimized = true }) }

        composeRule.onNodeWithTag("full player").performTouchInput { click(Offset(36f, 32f)) }

        assertTrue(minimized)
    }

    private val blue = Color(0xFF1F4E86)
    private val burgundy = Color(0xFF701A2E)

    private val walkStories = listOf(
        WalkStory(recordedStory(id = 1, name = "Meir Dizengoff", text = "A mayor.").copy(color = blue), "Dizengoff", 404),
        WalkStory(recordedStory(id = 2, name = "Rabbi Akiva", text = "A sage.").copy(color = burgundy), "Rabbi Akiva", 405),
    )

    /** One of the two [walkStories], playing. */
    private fun walkStory(index: Int) = walkStories[index].let {
        NowPlaying(it.story, it.street, playing = true, progress = 0f, streetId = it.streetId, walkStories = walkStories, playingAt = index)
    }

    /** The player's color, just inside its left edge, beside the controls. */
    private fun background(): Color {
        val pixels = composeRule.onNodeWithTag("full player").captureToImage().toPixelMap()
        return pixels[3, pixels.height / 2]
    }

    @Test
    fun `it's in the color of its story's group`() {
        composeRule.setContent { FullPlayer(walkStory(1), PlayerControls(), onMinimize = {}) }

        assertEquals(burgundy, background())
    }

    @Test
    fun `it's sea blue if the stories file has no groups`() {
        composeRule.setContent { FullPlayer(playing("Meir Dizengoff", "Dizengoff"), PlayerControls(), onMinimize = {}) }

        assertEquals(Sea, background())
    }

    @Test
    fun `it's sand before a walk's first story`() {
        composeRule.setContent {
            FullPlayer(nowPlaying = null, PlayerControls(), onMinimize = {}, walk = WalkProgress(storiesHeard = 0))
        }

        assertEquals(Sand, background())
    }

    @Test
    fun `going on to the next story blends its color in as the picture slides`() {
        var nowPlaying by mutableStateOf(walkStory(0))
        composeRule.setContent { FullPlayer(nowPlaying, PlayerControls(), onMinimize = {}) }
        assertEquals(blue, background())

        composeRule.mainClock.autoAdvance = false
        nowPlaying = walkStory(1)
        Snapshot.sendApplyNotifications()
        composeRule.mainClock.advanceTimeBy(150)
        assertBetweenColors(background())

        composeRule.mainClock.autoAdvance = true
        composeRule.waitForIdle()
        assertEquals(burgundy, background())
    }

    @Test
    fun `swiping the picture blends the colors under the finger`() {
        composeRule.setContent { FullPlayer(walkStory(0), PlayerControls(), onMinimize = {}) }

        composeRule.onNodeWithTag("portrait").performTouchInput {
            down(center)
            repeat(4) { moveBy(Offset(-width / 10f, 0f)) }
        }

        assertBetweenColors(background())
    }

    @Test
    fun `End walk's words are in the color of its story's group`() {
        composeRule.setContent {
            FullPlayer(walkStory(1), PlayerControls(), onMinimize = {}, walk = WalkProgress(storiesHeard = 2))
        }

        assertEquals(burgundy, wordsColor("End walk"))
    }

    @Test
    fun `Cancel's words are ink before a walk's first story`() {
        composeRule.setContent {
            FullPlayer(nowPlaying = null, PlayerControls(), onMinimize = {}, walk = WalkProgress(storiesHeard = 0))
        }

        assertEquals(Ink, wordsColor("Cancel"))
    }

    /** The color the words [text] are drawn in. */
    private fun wordsColor(text: String): Color {
        val layouts = mutableListOf<TextLayoutResult>()
        composeRule.onNodeWithText(text, useUnmergedTree = true)
            .performSemanticsAction(SemanticsActions.GetTextLayoutResult) { it(layouts) }
        return layouts.single().layoutInput.style.color
    }

    /** Checks that a [color] is on the way from blue to burgundy, and neither of them. */
    private fun assertBetweenColors(color: Color) {
        assertTrue("$color isn't between the two", color.red > blue.red && color.red < burgundy.red)
        assertTrue("$color isn't between the two", color.blue < blue.blue && color.blue > burgundy.blue)
    }
}

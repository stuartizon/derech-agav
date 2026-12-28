package com.derechagav.stories

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.semantics.SemanticsProperties.ProgressBarRangeInfo
import androidx.compose.ui.test.SemanticsMatcher.Companion.keyIsDefined
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.onRoot
import androidx.compose.ui.unit.dp
import com.derechagav.ui.theme.Sea
import com.derechagav.ui.theme.SeaLight
import org.junit.Assert.assertEquals
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class MiniPlayerTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val burgundy = Color(0xFF701A2E)

    @Test
    fun `it's in the color of its story's group`() {
        assertEquals(burgundy, backgroundFor(burgundy))
    }

    @Test
    fun `it's sea blue if the stories file has no groups`() {
        assertEquals(Sea, backgroundFor(null))
    }

    @Test
    fun `the picture nearly fills the height, in line with the start of the progress line`() {
        composeRule.setContent {
            MiniPlayer(
                NowPlaying(recordedStory(id = 1, name = "Rabbi Akiva", text = "A sage."), street = "Akiva", playing = true, progress = 0.5f),
                onPlayPause = {},
                onOpen = {},
            )
        }

        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        // With no image, it's a square of light sea. This row is above its initials.
        val picture = (0 until pixels.width).filter { x -> pixels[x, 16] == SeaLight }
        assertEquals(8, picture.first())
        assertEquals(63, picture.last())
        val progressLine = composeRule.onNode(keyIsDefined(ProgressBarRangeInfo), useUnmergedTree = true).getBoundsInRoot()
        assertEquals(picture.first().dp, progressLine.left)
        assertEquals(73, pixels.height)
        assertEquals(72.dp, composeRule.onNodeWithText("Rabbi Akiva", useUnmergedTree = true).getBoundsInRoot().left)
    }

    /** The mini player's color for a story whose group has this [color], just inside its left edge. */
    private fun backgroundFor(color: Color?): Color {
        val story = recordedStory(id = 1, name = "Rabbi Akiva", text = "A sage.").copy(color = color)
        composeRule.setContent {
            MiniPlayer(NowPlaying(story, street = "Rabbi Akiva", playing = true, progress = 0.5f), onPlayPause = {}, onOpen = {})
        }
        val pixels = composeRule.onRoot().captureToImage().toPixelMap()
        return pixels[3, pixels.height / 2]
    }
}

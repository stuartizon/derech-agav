package com.derechagav.stories

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.derechagav.ui.theme.Sea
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

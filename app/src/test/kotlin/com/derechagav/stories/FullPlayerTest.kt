package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import org.junit.Assert.assertEquals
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
}

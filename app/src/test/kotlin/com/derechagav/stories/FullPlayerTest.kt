package com.derechagav.stories

import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.getBoundsInRoot
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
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

    @Test
    fun `a caption keeps the controls where a picture without one has them`() {
        val picture = dizengoffPicture()
        val plain = playing("Meir Dizengoff", "Dizengoff")
        var nowPlaying by mutableStateOf(plain.copy(story = plain.story.copy(picture = picture)))
        composeRule.setContent { FullPlayer(nowPlaying, PlayerControls(), onMinimize = {}) }
        val uncaptioned = composeRule.onNodeWithContentDescription("Pause").getBoundsInRoot().top

        val captioned = picture.copy(
            caption = "On his horse, on the way to the town hall",
            credit = Credit(author = "Artist's impression", licence = "made with Gemini"),
        )
        nowPlaying = plain.copy(story = plain.story.copy(picture = captioned))
        composeRule.waitForIdle()

        composeRule.onNodeWithText("On his horse, on the way to the town hall").assertIsDisplayed()
        composeRule.onNodeWithText("Artist's impression, made with Gemini").assertIsDisplayed()
        assertEquals(uncaptioned, composeRule.onNodeWithContentDescription("Pause").getBoundsInRoot().top)
    }
}

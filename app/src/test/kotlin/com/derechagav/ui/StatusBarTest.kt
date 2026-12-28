package com.derechagav.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performTouchInput
import androidx.compose.ui.test.swipeUp
import androidx.compose.ui.unit.dp
import androidx.core.graphics.Insets
import androidx.core.view.WindowInsetsCompat
import com.derechagav.about.AboutScreen
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.recordedStory
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Sand
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/** What shows behind the phone's clock and icons as each screen scrolls. */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34], qualifiers = "w384dp-h832dp")
@GraphicsMode(GraphicsMode.Mode.NATIVE)
class StatusBarTest {

    @get:Rule
    val composeRule = createComposeRule()

    private val statusBar = 40.dp

    private fun show(screen: @Composable () -> Unit) {
        val height = with(composeRule.density) { statusBar.roundToPx() }
        val insets = WindowInsetsCompat.Builder()
            .setInsets(WindowInsetsCompat.Type.statusBars(), Insets.of(0, height, 0, 0))
            .build()
        composeRule.setContent {
            DeviceConfigurationOverride(DeviceConfigurationOverride.WindowInsets(insets)) {
                DerechAgavTheme { Box(Modifier.testTag("screen")) { screen() } }
            }
        }
    }

    /** Swipes up from the middle, clear of onboarding's button, which doesn't scroll. */
    private fun scroll() {
        composeRule.onNodeWithTag("screen").performTouchInput { swipeUp(startY = centerY) }
        composeRule.waitForIdle()
    }

    /** Every color behind the status bar. */
    private fun behindStatusBar(): Set<Color> {
        val pixels = composeRule.onNodeWithTag("screen").captureToImage().toPixelMap()
        val height = with(composeRule.density) { statusBar.roundToPx() }
        return buildSet { for (y in 0 until height) for (x in 0 until pixels.width) add(pixels[x, y]) }
    }

    @Test
    fun `the full player's text stops under the status bar, which stays in the story's color`() {
        val burgundy = Color(0xFF701A2E)
        val story = recordedStory(id = 1, name = "Rabbi Akiva", text = "A sage who began to study at forty. ".repeat(100))
        show {
            FullPlayer(
                NowPlaying(story.copy(color = burgundy), "Rabbi Akiva", playing = true, progress = 0f),
                PlayerControls(),
                onMinimize = {},
            )
        }

        scroll()

        assertEquals(setOf(burgundy), behindStatusBar())
    }

    @Test
    fun `About's image is behind the status bar until the page scrolls under it`() {
        show { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}) }
        assertFalse(Sand in behindStatusBar())

        scroll()

        assertEquals(setOf(Sand), behindStatusBar())
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp")
    fun `onboarding's image is behind the status bar until the page scrolls under it`() {
        show { OnboardingScreen(onGetStarted = {}) }
        assertFalse(Sand in behindStatusBar())

        scroll()

        assertEquals(setOf(Sand), behindStatusBar())
    }
}

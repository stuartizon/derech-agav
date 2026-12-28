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
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.recordedStory
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Sand
import kotlin.math.abs
import org.junit.Assert.assertTrue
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

    private fun scroll() {
        composeRule.onNodeWithTag("screen").performTouchInput { swipeUp() }
        composeRule.waitForIdle()
    }

    /**
     * Checks no words or edges show behind the clock and icons, only soft patches near [color].
     * The bottom of the status bar is left out, as the blur fades away there.
     */
    private fun assertFrosted(color: Color) {
        val pixels = composeRule.onNodeWithTag("screen").captureToImage().toPixelMap()
        val height = with(composeRule.density) { 32.dp.roundToPx() }
        var sharpest = 0f
        var furthest = 0f
        for (y in 0 until height) for (x in 1 until pixels.width) {
            sharpest = maxOf(sharpest, difference(pixels[x, y], pixels[x - 1, y]))
            furthest = maxOf(furthest, difference(pixels[x, y], color))
        }
        assertTrue("edges of $sharpest show", sharpest < 0.04f)
        assertTrue("up to $furthest away from $color", furthest < 0.35f)
    }

    /** How far apart two colors are, where 1 is black to white. */
    private fun difference(a: Color, b: Color) = maxOf(abs(a.red - b.red), abs(a.green - b.green), abs(a.blue - b.blue))

    @Test
    fun `the full player's text is blurred behind the status bar, in the story's color`() {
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

        assertFrosted(burgundy)
    }

    @Test
    fun `About is blurred behind the status bar, in sand`() {
        show { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}) }

        scroll()

        assertFrosted(Sand)
    }
}

package com.derechagav.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.hasScrollAction
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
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
import com.derechagav.ui.theme.SkyTop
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

    /** Checks everything behind the status bar is nearly [color]: within [tolerance], where 1 is black to white. */
    private fun assertBehindStatusBar(color: Color, tolerance: Float) {
        val furthest = behindStatusBar().maxOf {
            maxOf(abs(it.red - color.red), abs(it.green - color.green), abs(it.blue - color.blue))
        }
        assertTrue("up to $furthest away from $color", furthest <= tolerance)
    }

    /** Checks the page shows behind the status bar, but faintly, through [color]. */
    private fun assertFaintThrough(color: Color) {
        assertTrue("the page shows", behindStatusBar().size > 1)
        assertBehindStatusBar(color, tolerance = 0.21f)
    }

    /** Checks an image's sky is behind the status bar, that nothing jumps as it starts to scroll, and that it ends up sand. */
    private fun assertBlendsFromSkyToSand() {
        // On a small screen the tops of the buildings reach it, faintly. Sand is over 0.5 away.
        assertBehindStatusBar(SkyTop, tolerance = 0.15f)

        val aLittle = with(composeRule.density) { 12.dp.toPx() }
        composeRule.onNode(hasScrollAction()).performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, aLittle) }
        composeRule.waitForIdle()
        assertBehindStatusBar(SkyTop, tolerance = 0.15f)

        scroll()
        scroll()
        assertFaintThrough(Sand)
    }

    @Test
    fun `the full player's text shows faintly behind the status bar, through the story's color`() {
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

        assertFaintThrough(burgundy)
    }

    @Test
    fun `About's sky blends into sand behind the status bar as the page scrolls`() {
        show { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}) }

        assertBlendsFromSkyToSand()
    }

    @Test
    @Config(qualifiers = "w320dp-h480dp")
    fun `onboarding's sky blends into sand behind the status bar as the page scrolls`() {
        show { OnboardingScreen(onGetStarted = {}) }

        assertBlendsFromSkyToSand()
    }
}

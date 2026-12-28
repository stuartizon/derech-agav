package com.derechagav.ui

import androidx.compose.foundation.layout.Box
import androidx.compose.runtime.Composable
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.toPixelMap
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.SemanticsActions
import androidx.compose.ui.semantics.SemanticsProperties
import androidx.compose.ui.test.DeviceConfigurationOverride
import androidx.compose.ui.test.SemanticsMatcher
import androidx.compose.ui.test.WindowInsets
import androidx.compose.ui.test.captureToImage
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performSemanticsAction
import androidx.compose.ui.unit.Dp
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
import com.derechagav.ui.theme.SkyTop
import kotlin.math.abs
import org.junit.Assert.assertEquals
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

    /** Scrolls the page by [distance], and lets anything it sets off finish. */
    private fun scroll(distance: Dp) {
        val pixels = with(composeRule.density) { distance.toPx() }
        composeRule.onNode(SemanticsMatcher.keyIsDefined(SemanticsProperties.VerticalScrollAxisRange))
            .performSemanticsAction(SemanticsActions.ScrollBy) { it(0f, pixels) }
        composeRule.waitForIdle()
    }

    /** How far the furthest color behind the status bar is from [color], where 1 is black to white. */
    private fun furthestFrom(color: Color): Float {
        val pixels = composeRule.onNodeWithTag("screen").captureToImage().toPixelMap()
        val height = with(composeRule.density) { statusBar.roundToPx() }
        var furthest = 0f
        for (y in 0 until height) for (x in 0 until pixels.width) {
            val shown = pixels[x, y]
            furthest = maxOf(furthest, abs(shown.red - color.red), abs(shown.green - color.green), abs(shown.blue - color.blue))
        }
        return furthest
    }

    @Test
    fun `the full player's text shows only faintly behind the status bar, through the story's color`() {
        val burgundy = Color(0xFF701A2E)
        val story = recordedStory(id = 1, name = "Rabbi Akiva", text = "A sage who began to study at forty. ".repeat(100))
        show {
            FullPlayer(
                NowPlaying(story.copy(color = burgundy), "Rabbi Akiva", playing = true, progress = 0f),
                PlayerControls(),
                onMinimize = {},
            )
        }

        scroll(800.dp)

        assertEquals(0.2f, furthestFrom(burgundy), 0.05f)
    }

    @Test
    fun `About has only its image behind the status bar at the top, and sand over it after a short scroll`() {
        show { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}) }
        assertEquals("sky at the top", 0f, furthestFrom(SkyTop), 0.03f)

        scroll(12.dp)
        assertEquals("sand after a short scroll", 0f, furthestFrom(Sand), 0.21f)

        scroll((-12).dp)
        assertEquals("sky back at the top", 0f, furthestFrom(SkyTop), 0.03f)
    }
}

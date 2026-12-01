package com.derechagav.screenshots

import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import com.derechagav.location.LocationPermission
import com.derechagav.map.MapScreen
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.Story
import com.derechagav.streets.Street
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.SeaMist
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.annotation.GraphicsMode

/**
 * Screenshots of the app's screens, committed in app/src/test/screenshots/ so a pull request
 * shows how it changes them without a phone. `./go app-screenshots` records them, and
 * `./go app-check` fails if a screen no longer matches its screenshot.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    // MapLibre draws with OpenGL, which Robolectric can't run, so the map is a plain stand-in.
    private val standInMap = @Composable { modifier: Modifier, _: Boolean ->
        Box(modifier.background(SeaMist), contentAlignment = Alignment.Center) {
            Text("The map is drawn on a phone only", color = Ink)
        }
    }

    @Test
    fun onboarding() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }
        capture("onboarding")
    }

    @Test
    fun `map asking for location`() {
        composeRule.setContent {
            DerechAgavTheme { MapScreen(map = standInMap, location = LocationPermission(granted = false) {}) }
        }
        capture("map-asking-for-location")
    }

    @Test
    fun `map showing the street you're on`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    street = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList()),
                )
            }
        }
        capture("map-street-card")
    }

    @Test
    fun `map playing a story in the mini player`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    street = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList()),
                    nowPlaying = NowPlaying(
                        story = Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor."),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                )
            }
        }
        capture("map-mini-player")
    }

    @Test
    fun `map with a finished story in the mini player`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    street = Street(name = "דיזנגוף", nameEn = "Dizengoff", lines = emptyList()),
                    nowPlaying = NowPlaying(
                        story = Story(entry = "דיזנגוף, מאיר", person = "Meir Dizengoff", text = "The first mayor."),
                        street = "Dizengoff",
                        playing = false,
                        progress = 1f,
                        finished = true,
                    ),
                )
            }
        }
        capture("map-mini-player-finished")
    }

    @Test
    fun `full player playing a story`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = Story(
                            entry = "דיזנגוף, מאיר",
                            person = "Meir Dizengoff",
                            // The start of Meir Dizengoff's entry in the street guide's translation.
                            text = "One of the founders of the Ahuzat Bayit society, the beginning of Tel Aviv, " +
                                "and the first mayor of \"the first Hebrew city.\" He was born in Romania and " +
                                "moved with his family to Kishinev. He served in the Russian army and was " +
                                "stationed in Zhitomir (where he met his future wife, Zina). He joined Hovevei " +
                                "Zion in Odessa.",
                        ),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                )
            }
        }
        capture("full-player")
    }

    private fun capture(name: String) {
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }
}

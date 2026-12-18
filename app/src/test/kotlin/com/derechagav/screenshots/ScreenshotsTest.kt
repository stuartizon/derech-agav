package com.derechagav.screenshots

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.drawable.AdaptiveIconDrawable
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Box
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import com.derechagav.R
import com.derechagav.about.AboutScreen
import com.derechagav.about.LicensesScreen
import com.derechagav.mytelaviv.MyTelAvivScreen
import com.derechagav.location.LocationPermission
import com.derechagav.map.CentreOnMe
import com.derechagav.map.MapScreen
import com.derechagav.notifications.NotificationsPermission
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryUpdate
import com.derechagav.stories.WalkStory
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.SeaMist
import com.derechagav.streets.Street
import com.derechagav.walk.StreetChoice
import com.derechagav.walk.WalkProgress
import com.derechagav.stories.dizengoffPicture
import com.derechagav.stories.recordedStory
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureScreenRoboImage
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
 * shows how it changes them without a phone. `./gradlew recordRoborazziDebug` records them, and
 * `./gradlew verifyRoborazziDebug` fails if a screen no longer matches its screenshot.
 */
@RunWith(RobolectricTestRunner::class)
@GraphicsMode(GraphicsMode.Mode.NATIVE)
@Config(sdk = [34], qualifiers = RobolectricDeviceQualifiers.Pixel7)
class ScreenshotsTest {

    @get:Rule
    val composeRule = createComposeRule()

    // MapLibre draws with OpenGL, which Robolectric can't run, so the map is a plain stand-in.
    private val standInMap = @Composable { modifier: Modifier, _: Boolean, _: CentreOnMe, _: Set<String> ->
        Box(modifier.background(SeaMist), contentAlignment = Alignment.Center) {
            Text("The map is drawn on a phone only", color = Ink)
        }
    }

    @Test
    fun onboarding() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }
        capture("onboarding")
    }

    // About a Galaxy S24 with its button bar showing: the top of the sky gives way so everything fits.
    @Test
    @Config(qualifiers = "w384dp-h740dp")
    fun `onboarding on a smaller phone`() {
        composeRule.setContent { DerechAgavTheme { OnboardingScreen(onGetStarted = {}) } }
        capture("onboarding-smaller-phone")
    }

    @Test
    fun `map asking for location`() {
        composeRule.setContent {
            DerechAgavTheme { MapScreen(map = standInMap, location = LocationPermission(granted = false) {}) }
        }
        capture("map-asking-for-location")
    }

    @Test
    fun `map once location is allowed`() {
        composeRule.setContent {
            DerechAgavTheme { MapScreen(map = standInMap, location = LocationPermission(granted = true) {}) }
        }
        capture("map-location-allowed")
    }

    @Test
    fun `map asking for notifications once location is allowed`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    storyDownload = StoryDownloadStatus.Downloading(40),
                    notifications = NotificationsPermission(ask = true, allow = {}, notNow = {}),
                )
            }
        }
        capture("map-asking-for-notifications")
    }

    @Test
    fun `map downloading the stories at first open`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = false) {},
                    storyDownload = StoryDownloadStatus.Downloading(40),
                )
            }
        }
        capture("map-downloading-stories")
    }

    @Test
    fun `map waiting for Wi-Fi to download the stories`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    storyDownload = StoryDownloadStatus.WaitingForWiFi,
                )
            }
        }
        capture("map-stories-waiting-for-wifi")
    }

    @Test
    fun `asking whether to download the stories on mobile data`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    storyDownload = StoryDownloadStatus.WaitingForWiFi,
                )
            }
        }
        composeRule.onNodeWithText("Use mobile data").performClick()
        captureScreen("map-stories-use-mobile-data")
    }

    @Test
    fun `map offline before the stories download`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    storyDownload = StoryDownloadStatus.Offline,
                )
            }
        }
        capture("map-stories-offline")
    }

    @Test
    fun `map during a walk, playing a story`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = "The first mayor.").copy(picture = dizengoffPicture()),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                    walk = WalkProgress(minutes = 12, storiesHeard = 5),
                )
            }
        }
        capture("map-walk-story-playing")
    }

    @Test
    fun `map during a walk, between stories`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = "The first mayor."),
                        street = "Dizengoff",
                        playing = false,
                        progress = 1f,
                        finished = true,
                    ),
                    walk = WalkProgress(minutes = 12, storiesHeard = 5),
                )
            }
        }
        capture("map-walk-story-finished")
    }

    @Test
    fun `full player playing a story`() {
        val dizengoff = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = DIZENGOFF_STORY).copy(picture = dizengoffPicture())
        val lassalle = recordedStory(id = "לסל, פרדיננד", name = "Ferdinand Lassalle", text = "A German socialist.")
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = dizengoff,
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                        // First of two on the walk, so Next is there to press.
                        walkStories = listOf(
                            WalkStory(dizengoff, "Dizengoff", "דיזנגוף"),
                            WalkStory(lassalle, "Lassalle", "לסל"),
                        ),
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                )
            }
        }
        capture("full-player")
    }

    @Test
    fun `full player crediting a picture whose licence asks for it`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        // A stand-in credit, as Dizengoff's picture is in the public domain and needs none.
                        story = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = DIZENGOFF_STORY)
                            .copy(picture = dizengoffPicture().let { it.copy(credit = it.credit.copy(author = "Photographer's name", licence = "CC BY-SA 4.0")) }),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                )
            }
        }
        capture("full-player-picture-credit")
    }

    @Test
    fun `full player during a walk`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = DIZENGOFF_STORY).copy(picture = dizengoffPicture()),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.18f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(minutes = 12, storiesHeard = 5),
                )
            }
        }
        capture("full-player-walk")
    }

    @Test
    fun `asking whether to end a walk`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = "דיזנגוף, מאיר", name = "Meir Dizengoff", text = DIZENGOFF_STORY),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.18f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(minutes = 12, storiesHeard = 5),
                )
            }
        }
        composeRule.onNodeWithText("End walk").performClick()
        captureScreen("full-player-end-walk")
    }

    @Test
    fun `full player at the start of a walk`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = null,
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(minutes = 0, storiesHeard = 0),
                )
            }
        }
        capture("full-player-walk-waiting")
    }

    @Test
    fun `full player can't find you yet`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = null,
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(minutes = 0, storiesHeard = 0, finding = true),
                )
            }
        }
        capture("full-player-walk-cant-find-you")
    }

    @Test
    fun `full player away from any street`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = null,
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(minutes = 0, storiesHeard = 0, offStreet = true),
                )
            }
        }
        capture("full-player-walk-head-for-a-street")
    }

    @Test
    fun `full player asking which street you're on`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = null,
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(
                        minutes = 0,
                        storiesHeard = 0,
                        choices = listOf(
                            choice("דיזנגוף", "Dizengoff", "Meir Dizengoff"),
                            choice("פרישמן", "Frishman", "David Frishman"),
                        ),
                    ),
                )
            }
        }
        capture("full-player-walk-pick")
    }

    private fun choice(name: String, nameEn: String, person: String) = StreetChoice(
        street = Street(name = name, nameEn = nameEn, lines = emptyList()),
        story = recordedStory(id = name, name = person, text = ""),
    )

    @Test
    fun appIcon() {
        val icon = ApplicationProvider.getApplicationContext<android.content.Context>()
            .getDrawable(R.mipmap.ic_launcher) as AdaptiveIconDrawable
        captureDrawable(icon, "app-icon")
        captureDrawable(icon.monochrome!!, "app-icon-themed")
    }

    /** Draws a drawable at 432 px, four times the launcher icon's 108 dp layer, mask and all. */
    @Test
    fun `my tel aviv`() {
        composeRule.setContent { DerechAgavTheme { MyTelAvivScreen(onBack = {}, onAbout = {}) } }
        capture("my-tel-aviv")
    }

    @Test
    fun about() {
        composeRule.setContent { DerechAgavTheme { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}, storyCount = 1819) } }
        capture("about")
    }

    @Test
    fun `about, scrolled to the end`() {
        composeRule.setContent { DerechAgavTheme { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}, storyCount = 1819) } }
        composeRule.onNodeWithText("Made in Tel Aviv").performScrollTo()
        capture("about-end")
    }

    @Test
    fun `about, asking to reset progress`() {
        composeRule.setContent { DerechAgavTheme { AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}, storyCount = 1819) } }
        composeRule.onNodeWithText("Reset progress").performScrollTo().performClick()
        captureScreen("about-reset-progress")
    }

    @Test
    fun `about, asking to reset progress during a walk`() {
        composeRule.setContent {
            DerechAgavTheme {
                AboutScreen(onBack = {}, useMobileData = false, onUseMobileDataChange = {}, storyCount = 1819, walking = true)
            }
        }
        composeRule.onNodeWithText("Reset progress").performScrollTo().performClick()
        captureScreen("about-reset-progress-walking")
    }

    @Test
    fun `open-source licenses`() {
        composeRule.setContent { DerechAgavTheme { LicensesScreen(onBack = {}) } }
        capture("open-source-licenses")
    }

    @Test
    fun `an open-source license`() {
        composeRule.setContent { DerechAgavTheme { LicensesScreen(onBack = {}) } }
        composeRule.onNodeWithText("Activity").performClick()
        capture("open-source-license")
    }

    @Test
    fun `about, while the stories update`() {
        composeRule.setContent {
            DerechAgavTheme {
                AboutScreen(
                    onBack = {},
                    useMobileData = false,
                    onUseMobileDataChange = {},
                    update = StoryUpdate(done = 3, total = 4),
                    storyCount = 1819,
                )
            }
        }
        composeRule.onNodeWithText("Permissions").performScrollTo()
        capture("about-stories-updating")
    }

    @Test
    fun `about, with an update waiting for Wi-Fi`() {
        composeRule.setContent {
            DerechAgavTheme {
                AboutScreen(
                    onBack = {},
                    useMobileData = false,
                    onUseMobileDataChange = {},
                    update = StoryUpdate(done = 0, total = 4, waitingForWiFi = true),
                    storyCount = 1819,
                )
            }
        }
        composeRule.onNodeWithText("Permissions").performScrollTo()
        capture("about-stories-update-waiting")
    }

    @Test
    fun `about, during the first download`() {
        composeRule.setContent {
            DerechAgavTheme {
                AboutScreen(
                    onBack = {},
                    useMobileData = false,
                    onUseMobileDataChange = {},
                    download = StoryDownloadStatus.Downloading(40),
                )
            }
        }
        composeRule.onNodeWithText("Permissions").performScrollTo()
        capture("about-stories-downloading")
    }

    private fun captureDrawable(drawable: android.graphics.drawable.Drawable, name: String) {
        val bitmap = Bitmap.createBitmap(432, 432, Bitmap.Config.ARGB_8888)
        drawable.setBounds(0, 0, 432, 432)
        drawable.draw(Canvas(bitmap))
        bitmap.captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    private fun capture(name: String) {
        composeRule.onRoot().captureRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }

    /** Captures every window on screen, so a dialog shows over the screen it opened on. */
    @OptIn(ExperimentalRoborazziApi::class)
    private fun captureScreen(name: String) {
        composeRule.waitForIdle()
        captureScreenRoboImage("${roborazziSystemPropertyOutputDirectory()}/$name.png")
    }
}

/** Meir Dizengoff's whole entry in the street guide's translation. */
private val DIZENGOFF_STORY = """
One of the founders of the Ahuzat Bayit society, the beginning of Tel Aviv, and the first mayor of "the first Hebrew city." He was born in Romania and moved with his family to Kishinev. He served in the Russian army and was stationed in Zhitomir (where he met his future wife, Zina). He joined Hovevei Zion in Odessa. He studied in Paris to become a chemical engineer, and in 1892 he undertook, on behalf of Baron Rothschild, to establish a glassware factory in the Land of Israel, at Tantura, which did not succeed. He returned to Europe, went into business in Odessa, and immigrated to the Land of Israel in 1905; he lived in Jaffa and was among the first to join the idea of founding a separate Jewish neighborhood, Ahuzat Bayit; he was elected to its committee and headed it from 1911 to 1921. As Tel Aviv grew, he was elected its first mayor in 1921; he resigned in late 1925 over a dispute about the budget, was elected again in 1928, and served until the year of his death. The street was named after him on his 73rd birthday. In 1926 he joined the Jewish National Council and was a member of the Zionist Executive as head of the Department of Trade and Industry. He wrote memoirs, With the People of Tel Aviv in Exile (about World War I). On his death he bequeathed his house to the Tel Aviv Museum.
""".trim()

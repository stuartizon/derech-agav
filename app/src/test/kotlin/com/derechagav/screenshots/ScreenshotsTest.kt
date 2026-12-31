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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.test.junit4.v2.createComposeRule
import androidx.compose.ui.test.onRoot
import androidx.test.core.app.ApplicationProvider
import androidx.compose.ui.test.onNodeWithContentDescription
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performTextInput
import coil3.ImageLoader
import coil3.SingletonImageLoader
import com.derechagav.R
import com.derechagav.about.AboutScreen
import com.derechagav.about.LicensesScreen
import com.derechagav.about.pretendVersion
import com.derechagav.mytelaviv.Collected
import com.derechagav.mytelaviv.CollectedGroup
import com.derechagav.mytelaviv.CollectedSubgroup
import com.derechagav.mytelaviv.MyTelAvivScreen
import com.derechagav.mytelaviv.Neighborhood
import com.derechagav.location.LocationPermission
import com.derechagav.location.LocationSetting
import com.derechagav.map.CentreOnMe
import com.derechagav.map.MapScreen
import com.derechagav.notifications.NotificationsPermission
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.FullPlayer
import com.derechagav.stories.Narrator
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.Playback
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.Story
import com.derechagav.stories.StoryDownloadStatus
import com.derechagav.stories.StoryImage
import com.derechagav.stories.StoryUpdate
import com.derechagav.stories.WalkStory
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.ui.theme.Ink
import com.derechagav.ui.theme.SeaMist
import com.derechagav.streets.Street
import com.derechagav.walk.StreetChoice
import com.derechagav.walk.WalkProgress
import com.derechagav.stories.dizengoffImage
import com.derechagav.stories.recordedStory
import com.github.takahirom.roborazzi.ExperimentalRoborazziApi
import com.github.takahirom.roborazzi.RobolectricDeviceQualifiers
import com.github.takahirom.roborazzi.captureScreenRoboImage
import com.github.takahirom.roborazzi.captureRoboImage
import com.github.takahirom.roborazzi.roborazziSystemPropertyOutputDirectory
import com.derechagav.walk.WalkSummary
import com.derechagav.walk.WalkSummarySheet
import com.derechagav.stories.testImage
import kotlinx.coroutines.Dispatchers
import org.junit.After
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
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

    // Reads images at once instead of in the background, so they're in the screenshots.
    @Before
    fun readImagesAtOnce() {
        SingletonImageLoader.setUnsafe(
            ImageLoader.Builder(RuntimeEnvironment.getApplication())
                .coroutineContext(Dispatchers.Unconfined)
                .build(),
        )
    }

    @Before
    fun setVersion() = pretendVersion("1.0", build = 12)

    @After
    fun forgetImageLoader() = SingletonImageLoader.reset()

    // MapLibre draws with OpenGL, which Robolectric can't run, so the map is a plain stand-in.
    private val standInMap = @Composable { modifier: Modifier, _: Boolean, _: CentreOnMe, _: Set<Int> ->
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
    fun `map with location turned off`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    locationSetting = LocationSetting(on = false) {},
                )
            }
        }
        capture("map-location-turned-off")
    }

    @Test
    fun `map outside Tel Aviv`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(map = standInMap, location = LocationPermission(granted = true) {}, outside = true)
            }
        }
        capture("map-outside-tel-aviv")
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
    fun `map during a walk, outside Tel Aviv`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    outside = true,
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor.").copy(image = dizengoffImage(), color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.7f,
                    ),
                    walk = WalkProgress(storiesHeard = 5),
                )
            }
        }
        capture("map-walk-outside-tel-aviv")
    }

    @Test
    fun `map during a walk, playing a story`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor.").copy(image = dizengoffImage(), color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                    walk = WalkProgress(storiesHeard = 5),
                )
            }
        }
        capture("map-walk-story-playing")
    }

    @Test
    fun `map during a walk, ending it from the mini player`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor.").copy(image = dizengoffImage(), color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.45f,
                    ),
                    walk = WalkProgress(storiesHeard = 5),
                )
            }
        }
        composeRule.onNodeWithContentDescription("End walk").performClick()
        captureScreen("map-walk-end-walk")
    }

    @Test
    fun `map during a walk, between stories`() {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(
                    map = standInMap,
                    location = LocationPermission(granted = true) {},
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = "The first mayor.").copy(color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = false,
                        progress = 1f,
                        finished = true,
                    ),
                    walk = WalkProgress(storiesHeard = 5),
                )
            }
        }
        capture("map-walk-story-finished")
    }

    @Test
    fun `full player playing a story`() {
        val dizengoff = recordedStory(id = 456, name = "Meir Dizengoff", text = DIZENGOFF_STORY).copy(image = dizengoffImage(), color = Color(0xFF1F4E86))
        val lassalle = recordedStory(id = 1148, name = "Ferdinand Lassalle", text = "A German socialist.").copy(color = Color(0xFF566673))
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
                            WalkStory(dizengoff, "Dizengoff", 404),
                            WalkStory(lassalle, "Lassalle", 1122),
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
    fun `full player saying what an image shows`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 111, name = "Alexander Jannaeus", text = "High priest and king of Judea (103–76 BCE).").copy(
                            image = testImage("alexander-jannaeus").copy(
                                caption = "Pelted with etrogs in the Temple at Sukkot",
                            ),
                            color = Color(0xFF5B3A7E),
                        ),
                        street = "Alexander Yanai",
                        playing = true,
                        progress = 0.45f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                )
            }
        }
        capture("full-player-image-caption")
    }

    @Test
    fun `full player with a name too long for one line`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 81, name = "Dr. Micha Josef Berdyczewski", text = "A Hebrew writer, critic and thinker.").copy(color = Color(0xFF1F7F80)),
                        street = "Berdyczewski",
                        playing = true,
                        progress = 0.45f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                )
            }
        }
        capture("full-player-long-name")
    }

    @Test
    fun `full player during a walk`() {
        composeRule.setContent {
            DerechAgavTheme {
                FullPlayer(
                    nowPlaying = NowPlaying(
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = DIZENGOFF_STORY).copy(image = dizengoffImage(), color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.18f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(storiesHeard = 5),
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
                        story = recordedStory(id = 456, name = "Meir Dizengoff", text = DIZENGOFF_STORY).copy(color = Color(0xFF1F4E86)),
                        street = "Dizengoff",
                        playing = true,
                        progress = 0.18f,
                    ),
                    controls = PlayerControls(),
                    onMinimize = {},
                    walk = WalkProgress(storiesHeard = 5),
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
                    walk = WalkProgress(storiesHeard = 0),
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
                    walk = WalkProgress(storiesHeard = 0, finding = true),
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
                    walk = WalkProgress(storiesHeard = 0, offStreet = true),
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
                        storiesHeard = 0,
                        choices = listOf(
                            choice(456, "דיזנגוף", "Dizengoff", "Meir Dizengoff"),
                            choice(593, "פרישמן", "Frishman", "David Frishman"),
                        ),
                    ),
                )
            }
        }
        capture("full-player-walk-pick")
    }

    private fun choice(id: Int, name: String, nameEn: String, person: String) = StreetChoice(
        street = Street(name = name, nameEn = nameEn, lines = emptyList()),
        story = recordedStory(id = id, name = person, text = ""),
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
        showMyTelAviv(collected)
        capture("my-tel-aviv")
    }

    @Test
    fun `my tel aviv, a group of stories`() {
        showMyTelAviv(collected)
        composeRule.onNodeWithText("Zionists and founders").performClick()
        capture("my-tel-aviv-group")
    }

    @Test
    fun `my tel aviv, a group with no stories heard`() {
        showMyTelAviv(collected)
        composeRule.onNodeWithText("Sages and rabbis").performClick()
        capture("my-tel-aviv-group-no-stories")
    }

    @Test
    fun `my tel aviv, searching the stories heard`() {
        val stories = listOf(
            card("Meir Dizengoff", "dizengoff", 0xFF1F4E86), card("Dr. Theodor Herzl", "herzl", 0xFF1F4E86),
            card("Zina Dizengoff", "zina-dizengoff", 0xFF1F4E86),
        )
        showMyTelAviv(Collected(stories = stories))
        composeRule.onNodeWithText("Search your stories").performTextInput("dizen")
        capture("my-tel-aviv-searching")
    }

    private val collected by lazy {
        val ahadHaam = card("Ahad Ha'am", "ahad-haam", 0xFF1F4E86)
        val allenby = card("Edmund Allenby", "allenby", 0xFF566673)
        val alterman = card("Nathan Alterman", "alterman", 0xFF1F7F80)
        val av = card("Av", "av", 0xFF4F7A3A)
        val benGurion = card("David Ben Gurion", "ben-gurion", 0xFF1F4E86)
        val benYehuda = card("Eliezer Ben Yehuda", "ben-yehuda", 0xFF566673)
        val bialik = card("Hayim Nahman Bialik", "bialik", 0xFF1F7F80)
        val meirDizengoff = card("Meir Dizengoff", "dizengoff", 0xFF1F4E86)
        val zinaDizengoff = card("Zina Dizengoff", "zina-dizengoff", 0xFF1F4E86)
        val herzl = card("Dr. Theodor Herzl", "herzl", 0xFF1F4E86)
        val weiss = card("Akiva Arieh Weiss", "weiss", 0xFF1F4E86)

        fun group(name: String, color: Long, image: StoryImage, all: Int, vararg subgroups: CollectedSubgroup) =
            CollectedGroup(name, Color(color), image, all, subgroups.toList())
        Collected(
            stories = listOf(ahadHaam, allenby, alterman, av, benGurion, benYehuda, bialik, meirDizengoff, zinaDizengoff, herzl, weiss),
            groups = listOf(
                group(
                    "Zionists and founders", 0xFF1F4E86, testImage("group-zionists"), 269,
                    CollectedSubgroup("Herzl and his successors", listOf(herzl), 12),
                    CollectedSubgroup("Zionist thinkers", listOf(ahadHaam), 13),
                    CollectedSubgroup("Tel Aviv's founders", listOf(zinaDizengoff, weiss), 35),
                    CollectedSubgroup("Mayors", listOf(meirDizengoff), 8),
                    CollectedSubgroup("Presidents and prime ministers", listOf(benGurion), 7),
                    CollectedSubgroup("Zionists around the world", emptyList(), 36),
                    CollectedSubgroup("Chovevei Tzion", emptyList(), 14),
                ),
                group(
                    "Sages and rabbis", 0xFF701A2E, testImage("group-sages"), 221,
                    CollectedSubgroup("Sages of the Mishnah", emptyList(), 40),
                    CollectedSubgroup("Sages of the Talmud", emptyList(), 14),
                    CollectedSubgroup("Sages of the Middle Ages", emptyList(), 31),
                    CollectedSubgroup("Later Torah scholars", emptyList(), 42),
                    CollectedSubgroup("Chief rabbis and city rabbis", emptyList(), 20),
                    CollectedSubgroup("Hasidism", emptyList(), 23),
                    CollectedSubgroup("Kabbalah", emptyList(), 19),
                    CollectedSubgroup("Talmud and Midrash", emptyList(), 12),
                    CollectedSubgroup("Books of Jewish law", emptyList(), 12),
                    CollectedSubgroup("Ethics and philosophy", emptyList(), 8),
                ),
                group("Nature and everyday life", 0xFF4F7A3A, testImage("group-nature"), 243, CollectedSubgroup("Hebrew months", listOf(av), 12)),
                group(
                    "Thinkers and world figures", 0xFF566673, testImage("group-thinkers"), 255,
                    CollectedSubgroup("British figures", listOf(allenby), 16),
                    CollectedSubgroup("Language and linguists", listOf(benYehuda), 10),
                ),
                group("Places", 0xFF8E5230, testImage("group-places"), 286),
                group("People of the Bible", 0xFF5B3A7E, testImage("group-bible"), 112),
                group(
                    "Artists and writers", 0xFF1F7F80, testImage("group-artists"), 298,
                    CollectedSubgroup("Hebrew poets", listOf(alterman, bialik), 35),
                    CollectedSubgroup("Storytellers and essayists", emptyList(), 44),
                ),
                group("War and remembrance", 0xFF2E3138, testImage("group-war"), 172),
            ),
        )
    }

    /** A story heard, named [name], with a test [image] and the [color] of its group. */
    private fun card(name: String, image: String, color: Long) =
        recordedStory(id = name.hashCode(), name = name, text = "A story.").copy(image = testImage(image), color = Color(color))

    @Test
    fun `my tel aviv before the first walk`() {
        showMyTelAviv(Collected(stories = emptyList()))
        capture("my-tel-aviv-before-the-first-walk")
    }

    @Test
    fun `my tel aviv, neighborhoods`() {
        val stories = List(48) { recordedStory(id = it, name = "A story", text = "A story.") }
        val neighborhoods = listOf(
            Neighborhood("Kerem HaTeimanim", 9, 18), Neighborhood("Lev HaIr", 15, 48), Neighborhood("Neve Tzedek", 6, 22),
            Neighborhood("Old North", 20, 197), Neighborhood("Florentin", 3, 30), Neighborhood("Ajami", 0, 41),
            Neighborhood("Bavli", 0, 14), Neighborhood("Bitzaron", 0, 17),
        )
        showMyTelAviv(Collected(stories = stories, neighborhoods = neighborhoods))
        composeRule.onNodeWithText("Neighborhoods").performClick()
        capture("my-tel-aviv-neighborhoods")
    }

    private fun showMyTelAviv(collected: Collected, replays: Playback? = null) {
        composeRule.setContent { DerechAgavTheme { MyTelAvivScreen(collected, onBack = {}, onAbout = {}, replays = replays) } }
    }

    private val jannaeus by lazy {
        val image = testImage("alexander-jannaeus").copy(caption = "Pelted with etrogs in the Temple at Sukkot")
        val text = "High priest and king of Judea (103–76 BCE). The first Jew to mint coins bearing the title of king. One of " +
            "the sons of John Hyrcanus, he ruled after the death of his brother Aristobulus. He is also known by his Hebrew " +
            "name, Jonathan. He considerably expanded the borders of the Hasmonean kingdom, almost to the size of King " +
            "David's kingdom. All his life he struggled against the Pharisees, the religious sages, but on his deathbed he " +
            "advised his wife, Salome Alexandra, to make peace with them."
        recordedStory(id = 111, name = "Alexander Jannaeus", text = text, seconds = 42.34f).copy(image = image, color = Color(0xFF5B3A7E))
    }

    /** Opens a story from its card, with [replays] to play it, or null as during a walk. */
    private fun openStoryPage(replays: Playback?) {
        showMyTelAviv(Collected(listOf(jannaeus)), replays)
        composeRule.onNodeWithText("Search your stories").performTextInput("alex")
        composeRule.onNodeWithText("Alexander Jannaeus").performClick()
        composeRule.waitForIdle()
    }

    /** Plays nothing, so a story stays where it's put. */
    private val silentNarrator = object : Narrator {
        override fun speak(story: Story, fromMillis: Long, onPosition: (Long) -> Unit, onPaused: () -> Unit, onDone: () -> Unit) = Unit

        override fun stop() = Unit
    }

    @Test
    fun `a story opened from its card`() {
        openStoryPage(Playback(silentNarrator))
        capture("story-page")
    }

    @Test
    fun `a story opened from its card, playing`() {
        val replays = Playback(silentNarrator)
        openStoryPage(replays)
        composeRule.onNodeWithText("Play story").performClick()
        composeRule.runOnIdle { replays.seekTo(0.35f) }
        capture("story-page-playing")
    }

    @Test
    fun `a story opened from its card during a walk`() {
        openStoryPage(replays = null)
        capture("story-page-walk")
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

    @Test
    fun `summing up a walk with many new stories`() {
        val illustrated = listOf(
            "Meir Dizengoff" to "dizengoff", "Hayim Nahman Bialik" to "bialik", "Theodor Herzl" to "herzl",
            "Ahad Ha'am" to "ahad-haam", "Edmund Allenby" to "allenby", "David Ben Gurion" to "ben-gurion",
            "Eliezer Ben Yehuda" to "ben-yehuda", "Nathan Alterman" to "alterman",
        ).mapIndexed { i, (name, image) ->
            recordedStory(id = i, name = name, text = "A story.").copy(image = testImage(image))
        }
        val others = (1..22).map { recordedStory(id = 100 + it, name = "Person $it", text = "A story.") }
        showWalkSummary(WalkSummary(minutes = 130, streets = 41, newStories = others.take(3) + illustrated + others.drop(3)))
        captureScreen("walk-summary")
    }

    @Test
    fun `summing up a walk with a few new stories`() {
        val stories = listOf(
            recordedStory(id = 1, name = "Meir Dizengoff", text = "A story.").copy(image = dizengoffImage()),
            recordedStory(id = 2, name = "Moses ibn Ezra", text = "A story."),
            recordedStory(id = 3, name = "Ahad Ha'am", text = "A story.").copy(image = testImage("ahad-haam")),
        )
        showWalkSummary(WalkSummary(minutes = 25, streets = 5, newStories = stories))
        captureScreen("walk-summary-few")
    }

    @Test
    fun `summing up a walk with no new stories`() {
        showWalkSummary(WalkSummary(minutes = 40, streets = 6, newStories = emptyList()))
        captureScreen("walk-summary-nothing-new")
    }

    @Test
    fun `summing up a walk that timed out`() {
        val stories = listOf(
            recordedStory(id = 1, name = "Meir Dizengoff", text = "A story.").copy(image = dizengoffImage()),
            recordedStory(id = 2, name = "Moses ibn Ezra", text = "A story."),
            recordedStory(id = 3, name = "Ahad Ha'am", text = "A story.").copy(image = testImage("ahad-haam")),
        )
        showWalkSummary(WalkSummary(minutes = 48, streets = 5, newStories = stories, timedOut = true))
        captureScreen("walk-summary-timed-out")
    }

    /** The map, with the [summary] of the walk just ended over it. */
    private fun showWalkSummary(summary: WalkSummary) {
        composeRule.setContent {
            DerechAgavTheme {
                MapScreen(map = standInMap, location = LocationPermission(granted = true) {})
                WalkSummarySheet(summary, onMyTelAviv = {}, onDone = {})
            }
        }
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

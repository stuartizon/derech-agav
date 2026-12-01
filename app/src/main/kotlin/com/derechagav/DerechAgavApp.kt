package com.derechagav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.derechagav.location.rememberLocationPermission
import com.derechagav.map.MapLongPress
import com.derechagav.map.MapScreen
import com.derechagav.map.TelAvivMap
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.Narrator
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.Stories
import com.derechagav.stories.Playback
import com.derechagav.stories.rememberStories
import com.derechagav.stories.rememberTextToSpeechNarrator
import com.derechagav.streets.NearestStreet
import com.derechagav.streets.Street
import com.derechagav.streets.rememberCurrentStreet
import com.derechagav.streets.rememberStreetShapes
import com.derechagav.ui.theme.DerechAgavTheme

/**
 * The app's screens. [map] draws the map itself, showing where the user is when asked to,
 * [streets] loads the street shapes, [currentStreet] works out which street the user is on among
 * them when enabled, [stories] loads the stories, and [narrator] reads them aloud, so tests can
 * swap in stand-ins for each.
 *
 * For now it's as if a walk starts by itself: each street's story plays as you walk onto it.
 * Long-pressing a street on the map plays its story at once, for the streets [canPlayFromMap]
 * allows. That's every street in debug builds, to try the players without walking, and none in
 * release builds until the app remembers which streets you've walked.
 *
 * Onboarding shows on every launch for now; remembering it has been seen comes later.
 */
@Composable
fun DerechAgavApp(
    map: @Composable (Modifier, showMyLocation: Boolean, onLongPress: MapLongPress) -> Unit =
        { modifier, showMyLocation, onLongPress -> TelAvivMap(modifier, showMyLocation, onLongPress) },
    streets: @Composable () -> List<Street>? = { rememberStreetShapes() },
    currentStreet: @Composable (enabled: Boolean, streets: List<Street>?) -> Street? = { enabled, streets ->
        rememberCurrentStreet(enabled, streets)
    },
    stories: @Composable () -> Stories? = { rememberStories() },
    narrator: @Composable () -> Narrator = { rememberTextToSpeechNarrator() },
    canPlayFromMap: (Street) -> Boolean = { BuildConfig.DEBUG },
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    DerechAgavTheme {
        if (showMap) {
            val location = rememberLocationPermission()
            val allStreets = streets()
            val street = currentStreet(location.granted, allStreets)
            val allStories = stories()
            val narratorNow = narrator()
            val playback = remember(narratorNow) { Playback(narratorNow) }
            val nearest = remember(allStreets) { allStreets?.let(::NearestStreet) }
            LaunchedEffect(street?.name, allStories, playback) {
                if (street != null && allStories != null) {
                    playback.onStreet(allStories.forStreet(street.name), street.nameEn ?: street.name)
                }
            }
            MapScreen(
                map = map,
                location = location,
                street = street,
                onMapLongPress = { at, reach ->
                    val picked = allStories?.let { stories ->
                        nearest?.to(at, within = reach) { canPlayFromMap(it) && stories.forStreet(it.name) != null }
                    }
                    if (picked != null) playback.play(allStories.forStreet(picked.name)!!, picked.nameEn ?: picked.name)
                    picked != null
                },
                nowPlaying = playback.nowPlaying,
                controls = remember(playback) {
                    PlayerControls(
                        onPlayPause = playback::playPause,
                        onSkipBack = playback::skipBack,
                        onSkipForward = playback::skipForward,
                    )
                },
            )
        } else {
            OnboardingScreen(onGetStarted = { showMap = true })
        }
    }
}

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
import com.derechagav.map.MapScreen
import com.derechagav.map.TelAvivMap
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.Narrator
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.Stories
import com.derechagav.stories.StoryPlayer
import com.derechagav.stories.rememberStories
import com.derechagav.stories.rememberTextToSpeechNarrator
import com.derechagav.streets.Street
import com.derechagav.streets.rememberCurrentStreet
import com.derechagav.streets.rememberStreetShapes
import com.derechagav.ui.theme.DerechAgavTheme

/**
 * The app's screens. [map] draws the map itself, showing where the user is when asked to,
 * [currentStreet] works out which street the user is on when enabled, [stories] loads the
 * stories, and [narrator] reads them aloud, so tests can swap in stand-ins for each.
 *
 * For now it's as if a walk starts by itself: each street's story plays as you walk onto it.
 *
 * Onboarding shows on every launch for now; remembering it has been seen comes later.
 */
@Composable
fun DerechAgavApp(
    map: @Composable (Modifier, showMyLocation: Boolean) -> Unit = { modifier, showMyLocation ->
        TelAvivMap(modifier, showMyLocation)
    },
    currentStreet: @Composable (enabled: Boolean) -> Street? = { enabled ->
        rememberCurrentStreet(enabled, rememberStreetShapes())
    },
    stories: @Composable () -> Stories? = { rememberStories() },
    narrator: @Composable () -> Narrator = { rememberTextToSpeechNarrator() },
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    DerechAgavTheme {
        if (showMap) {
            val location = rememberLocationPermission()
            val street = currentStreet(location.granted)
            val allStories = stories()
            val narratorNow = narrator()
            val player = remember(narratorNow) { StoryPlayer(narratorNow) }
            LaunchedEffect(street?.name, allStories, player) {
                if (street != null && allStories != null) {
                    player.onStreet(allStories.forStreet(street.name), street.nameEn ?: street.name)
                }
            }
            MapScreen(
                map = map,
                location = location,
                street = street,
                nowPlaying = player.nowPlaying,
                controls = remember(player) {
                    PlayerControls(
                        onPlayPause = player::playPause,
                        onSkipBack = player::skipBack,
                        onSkipForward = player::skipForward,
                        onChangeSpeed = player::changeSpeed,
                    )
                },
            )
        } else {
            OnboardingScreen(onGetStarted = { showMap = true })
        }
    }
}

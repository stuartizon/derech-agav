package com.derechagav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.derechagav.location.rememberLocationPermission
import com.derechagav.map.CentreOnMe
import com.derechagav.map.ColoredStreets
import com.derechagav.map.MapLongPress
import com.derechagav.map.MapScreen
import com.derechagav.map.TelAvivMap
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.stories.PlayerControls
import com.derechagav.stories.Stories
import com.derechagav.stories.rememberStories
import com.derechagav.streets.NearestStreet
import com.derechagav.streets.Street
import com.derechagav.streets.rememberStreetShapes
import com.derechagav.ui.theme.DerechAgavTheme
import com.derechagav.walk.Walk
import com.derechagav.walk.WalkService
import com.derechagav.walk.rememberStartWalk
import com.derechagav.walk.rememberWalkProgress
import com.derechagav.walk.rememberWalk

/**
 * The app's screens. [map] draws the map itself, showing where the user is when asked to,
 * [streets] loads the street shapes, for long-pressing a street on the map, [stories] loads the
 * stories, and [walk] is the walk, which plays them, so tests can swap in stand-ins for each.
 *
 * Start a walk on the map starts the walk service and opens the full player, and during a walk
 * each street's story plays as you walk onto it, with the phone locked too. Outside a walk nothing plays by itself.
 * Long-pressing a street on the map plays its story at once, for the streets [canPlayFromMap]
 * allows. For now that's every street; later it may be only the streets you've walked. A
 * street's story starting colors it in on the map, whether it played on a walk or not. Leaving
 * the app outside a walk pauses the story.
 *
 * Onboarding shows on every launch for now; remembering it has been seen comes later.
 */
@Composable
fun AppScreens(
    map: @Composable (Modifier, showMyLocation: Boolean, onLongPress: MapLongPress, centreOnMe: CentreOnMe, colored: ColoredStreets) -> Unit =
        { modifier, showMyLocation, onLongPress, centreOnMe, colored ->
            TelAvivMap(modifier, showMyLocation, onLongPress, centreOnMe, colored)
        },
    streets: @Composable () -> List<Street>? = { rememberStreetShapes() },
    stories: @Composable () -> Stories? = { rememberStories() },
    walk: @Composable () -> Walk = { rememberWalk() },
    canPlayFromMap: (Street) -> Boolean = { true },
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    DerechAgavTheme {
        if (showMap) {
            val location = rememberLocationPermission()
            val allStreets = streets()
            val allStories = stories()
            val theWalk = walk()
            val playback = theWalk.playback
            val nearest = remember(allStreets) { allStreets?.let(::NearestStreet) }
            DisposableEffect(theWalk) {
                onDispose { if (!theWalk.inProgress) playback.pause() }
            }
            val context = LocalContext.current
            val startWalk = rememberStartWalk()
            MapScreen(
                map = map,
                location = location,
                onMapLongPress = { at, reach ->
                    val picked = allStories?.let { stories ->
                        nearest?.to(at, within = reach) { canPlayFromMap(it) && stories.forStreet(it.name) != null }
                    }
                    if (picked != null) theWalk.playFromMap(picked, allStories.forStreet(picked.name)!!)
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
                walk = rememberWalkProgress(theWalk),
                onStartWalk = startWalk,
                onEndWalk = { WalkService.end(context) },
                onChooseStreet = theWalk::choose,
                colored = ColoredStreets(theWalk.heardStreets, theWalk.currentStreet),
            )
        } else {
            OnboardingScreen(onGetStarted = { showMap = true })
        }
    }
}

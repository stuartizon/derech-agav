package com.derechagav

import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import com.derechagav.location.rememberLocationPermission
import com.derechagav.map.MapScreen
import com.derechagav.map.TelAvivMap
import com.derechagav.onboarding.OnboardingScreen
import com.derechagav.streets.Street
import com.derechagav.streets.rememberCurrentStreet
import com.derechagav.streets.rememberStreetShapes
import com.derechagav.ui.theme.DerechAgavTheme

/**
 * The app's screens. [map] draws the map itself, showing where the user is when asked to, and
 * [currentStreet] works out which street the user is on when enabled, so tests can swap in
 * stand-ins for both.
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
) {
    var showMap by rememberSaveable { mutableStateOf(false) }
    DerechAgavTheme {
        if (showMap) {
            val location = rememberLocationPermission()
            MapScreen(map = map, location = location, street = currentStreet(location.granted))
        } else {
            OnboardingScreen(onGetStarted = { showMap = true })
        }
    }
}

package com.derechagav.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestMultiplePermissions
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Whether the app may use the phone's location, and a way to ask for it. The app only ever asks
 * for location while it's in use, never in the background (ADR 0011). Fine and coarse are asked
 * for together, so the user can choose approximate location.
 */
@Immutable
class LocationPermission(val granted: Boolean, val request: () -> Unit)

/** The location permission, checked again whenever the app comes back, in case it changed in Settings. */
@Composable
fun rememberLocationPermission(): LocationPermission {
    val context = LocalContext.current
    var granted by remember { mutableStateOf(context.hasLocationPermission()) }
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { results ->
        granted = results.values.any { it }
    }
    LifecycleResumeEffect(context) {
        granted = context.hasLocationPermission()
        onPauseOrDispose {}
    }
    return remember(granted, launcher) {
        LocationPermission(granted) { launcher.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)) }
    }
}

/** True if the app has precise or approximate location. */
fun Context.hasLocationPermission() =
    listOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)
        .any { ContextCompat.checkSelfPermission(this, it) == PERMISSION_GRANTED }

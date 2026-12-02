package com.derechagav.location

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.app.Activity
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.net.Uri
import android.provider.Settings
import androidx.activity.compose.LocalActivity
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
 * for together, so the user can choose approximate location. Once Android has stopped showing its
 * prompt, after the user has declined it twice, asking opens the app's settings instead.
 */
@Immutable
class LocationPermission(val granted: Boolean, val request: () -> Unit)

/** The location permission, checked again whenever the app comes back, in case it changed in Settings. */
@Composable
fun rememberLocationPermission(): LocationPermission {
    val context = LocalContext.current
    val activity = LocalActivity.current
    var granted by remember { mutableStateOf(context.hasLocationPermission()) }
    val launcher = rememberLauncherForActivityResult(RequestMultiplePermissions()) { results ->
        granted = results[ACCESS_FINE_LOCATION] == true
    }
    LifecycleResumeEffect(context) {
        granted = context.hasLocationPermission()
        onPauseOrDispose {}
    }
    return remember(granted, launcher, activity) {
        LocationPermission(granted) {
            if (activity != null && activity.promptUsedUp()) {
                activity.openAppSettings()
            } else {
                context.locationPrefs().edit().putBoolean(ASKED_BEFORE, true).apply()
                launcher.launch(arrayOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION))
            }
        }
    }
}

private const val ASKED_BEFORE = "asked_before"

private fun Context.locationPrefs() = getSharedPreferences("location", Context.MODE_PRIVATE)

/**
 * True once Android won't show its location prompt again. Before the first prompt Android gives no
 * rationale either, so it only counts once the app has asked before.
 */
private fun Activity.promptUsedUp() =
    locationPrefs().getBoolean(ASKED_BEFORE, false) && !shouldShowRequestPermissionRationale(ACCESS_FINE_LOCATION)

private fun Activity.openAppSettings() =
    startActivity(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.fromParts("package", packageName, null)))

/** True if the app has precise location. */
fun Context.hasLocationPermission() =
    ContextCompat.checkSelfPermission(this, ACCESS_FINE_LOCATION) == PERMISSION_GRANTED

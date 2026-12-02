package com.derechagav.streets

import android.annotation.SuppressLint
import android.content.Context
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleStartEffect
import com.derechagav.location.hasLocationPermission
import com.derechagav.map.MapAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/** The bundled street shapes, read in the background. Null until they've loaded. */
@Composable
fun rememberStreetShapes(): List<Street>? {
    val context = LocalContext.current
    return produceState<List<Street>?>(initialValue = null, context) { value = loadStreetShapes(context) }.value
}

/** Reads the bundled street shapes, in the background. */
suspend fun loadStreetShapes(context: Context): List<Street> = withContext(Dispatchers.Default) {
    val json = context.assets.open(MapAssets.STREET_SHAPES).bufferedReader().use { it.readText() }
    StreetShapes.fromGeoJson(json)
}

/**
 * The street you're on, worked out from the phone's GPS by a [StreetDetector] over [streets].
 * Null until a street has been found, while not [enabled], or while [streets] are still loading.
 *
 * Location is used only while the app is on screen and [enabled] (ADR 0011), and the street
 * never leaves the phone (ADR 0015).
 */
@Composable
fun rememberCurrentStreet(enabled: Boolean, streets: List<Street>?): Street? {
    val context = LocalContext.current
    val detector = remember(streets) { streets?.let(::StreetDetector) }
    var street by remember(detector) { mutableStateOf<Street?>(null) }

    LifecycleStartEffect(enabled, detector) {
        val locationManager = context.getSystemService(Context.LOCATION_SERVICE) as LocationManager
        val listener = LocationListener { location -> street = detector?.update(location.toFix()) }
        val listening = enabled && detector != null && context.hasLocationPermission()
        if (listening) locationManager.listen(listener)
        onStopOrDispose {
            if (listening) locationManager.removeUpdates(listener)
        }
    }
    return street.takeIf { enabled }
}

// The same raw GPS, once a second, that the walks the detector is tested on were recorded with.
@SuppressLint("MissingPermission") // Checked with hasLocationPermission() by the caller.
private fun LocationManager.listen(listener: LocationListener) =
    requestLocationUpdates(LocationManager.GPS_PROVIDER, 1_000L, 0f, listener, Looper.getMainLooper())

/** This location as a fix for the [StreetDetector]. */
fun Location.toFix() = Fix(
    latitude = latitude,
    longitude = longitude,
    accuracy = if (hasAccuracy()) accuracy else null,
    speed = if (hasSpeed()) speed else null,
    bearing = if (hasBearing()) bearing else null,
)

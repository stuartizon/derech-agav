package com.derechagav.location

import android.annotation.SuppressLint
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Looper
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect
import com.derechagav.streets.CityLimit
import com.derechagav.streets.LatLon

/**
 * Whether the phone finds you outside Tel Aviv, by the [city] limit, while the app is on screen
 * and it [canFindYou]. It listens to GPS and to the phone's network location, which finds you
 * sooner indoors, every few seconds, starting from where the phone last found you. Until it has
 * found you, and without a city limit, you count as inside, so nothing is greyed out for nothing.
 * The location never leaves the phone.
 */
@Composable
fun rememberOutsideTelAviv(canFindYou: Boolean, city: CityLimit?): Boolean {
    val context = LocalContext.current
    var outside by remember { mutableStateOf(false) }
    if (!canFindYou || city == null) return false
    LifecycleResumeEffect(city) {
        val manager = context.getSystemService(LocationManager::class.java)
        val listener = LocationListener { outside = city.isOutside(it) }
        val providers = PROVIDERS.filter { it in manager.allProviders }
        if (context.hasLocationPermission()) listen(manager, providers, listener)
        onPauseOrDispose { manager.removeUpdates(listener) }
    }
    return outside
}

@SuppressLint("MissingPermission") // Checked by the caller, as Lint can't see through hasLocationPermission().
private fun listen(manager: LocationManager, providers: List<String>, listener: LocationListener) {
    providers.mapNotNull(manager::getLastKnownLocation).maxByOrNull { it.elapsedRealtimeNanos }?.let(listener::onLocationChanged)
    providers.forEach { manager.requestLocationUpdates(it, INTERVAL_MILLIS, 0f, listener, Looper.getMainLooper()) }
}

private fun CityLimit.isOutside(location: Location) =
    isOutside(LatLon(location.latitude, location.longitude), if (location.hasAccuracy()) location.accuracy else null)

private val PROVIDERS = listOf(LocationManager.GPS_PROVIDER, LocationManager.NETWORK_PROVIDER)
private const val INTERVAL_MILLIS = 5_000L

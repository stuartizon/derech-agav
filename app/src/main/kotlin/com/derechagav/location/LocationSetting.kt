package com.derechagav.location

import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.location.LocationManager
import android.provider.Settings
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.location.LocationManagerCompat
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Whether location is turned on for the whole phone, as from its quick settings, and a way to
 * [turnOn] it, which opens the phone's location setting. With it off, the app can't find you even
 * when it's allowed to.
 */
@Immutable
class LocationSetting(val on: Boolean, val turnOn: () -> Unit)

/** The phone's location setting, followed as it changes, and checked again whenever the app comes back. */
@Composable
fun rememberLocationSetting(): LocationSetting {
    val context = LocalContext.current
    var on by remember { mutableStateOf(context.isLocationOn()) }
    DisposableEffect(context) {
        val changed = object : BroadcastReceiver() {
            override fun onReceive(receiverContext: Context, intent: Intent) {
                on = context.isLocationOn()
            }
        }
        val filter = IntentFilter().apply {
            addAction(LocationManager.MODE_CHANGED_ACTION)
            addAction(LocationManager.PROVIDERS_CHANGED_ACTION)
        }
        // Android sends these itself, so the app needn't let other apps send them.
        ContextCompat.registerReceiver(context, changed, filter, ContextCompat.RECEIVER_NOT_EXPORTED)
        onDispose { context.unregisterReceiver(changed) }
    }
    LifecycleResumeEffect(context) {
        on = context.isLocationOn()
        onPauseOrDispose {}
    }
    return remember(on, context) {
        LocationSetting(on) { context.startActivity(Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS)) }
    }
}

private fun Context.isLocationOn() =
    LocationManagerCompat.isLocationEnabled(getSystemService(LocationManager::class.java))

package com.derechagav.notifications

import android.Manifest.permission.POST_NOTIFICATIONS
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.Immutable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.platform.LocalContext
import androidx.lifecycle.compose.LifecycleResumeEffect

/**
 * Whether the app should [ask] for notifications, and its two answers: [allow], which asks
 * Android, and [notNow].
 */
@Immutable
class NotificationsPermission(val ask: Boolean, val allow: () -> Unit, val notNow: () -> Unit)

/** The notifications ask, checked again whenever the app comes back, in case they were allowed in Settings. */
@Composable
fun rememberNotificationsPermission(): NotificationsPermission {
    val context = LocalContext.current
    val asks = remember(context) { NotificationsAsk(context) }
    var ask by remember { mutableStateOf(asks.shouldAsk()) }
    val launcher = rememberLauncherForActivityResult(RequestPermission()) { ask = asks.shouldAsk() }
    LifecycleResumeEffect(asks) {
        ask = asks.shouldAsk()
        onPauseOrDispose {}
    }
    return remember(ask, asks, launcher) {
        NotificationsPermission(
            ask = ask,
            allow = {
                asks.answered()
                launcher.launch(POST_NOTIFICATIONS)
            },
            notNow = {
                asks.answered()
                ask = false
            },
        )
    }
}

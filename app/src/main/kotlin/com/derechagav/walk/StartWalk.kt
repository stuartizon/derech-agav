package com.derechagav.walk

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts.RequestPermission
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * What Start a walk does: it [start]s the walk, first asking for notifications when
 * [NotificationAsks] says to. The walk starts whatever the answer. The button only shows once
 * location is allowed, and the walk service checks it again.
 */
@Composable
fun rememberStartWalk(start: (Context) -> Unit = WalkService::start): () -> Unit {
    val context = LocalContext.current
    val asks = remember(context) { NotificationAsks(context) }
    val askForNotifications = rememberLauncherForActivityResult(RequestPermission()) { start(context) }
    return remember(asks, askForNotifications) {
        {
            when {
                asks.shouldAsk() -> {
                    asks.asked()
                    askForNotifications.launch(POST_NOTIFICATIONS)
                }
                else -> start(context)
            }
        }
    }
}

/**
 * When to ask for notification permission: on the first walk, and once more on a later walk if
 * it was refused, then never. Android 12 and earlier don't ask; notifications are allowed there.
 * The count is kept in the app's preferences, on the phone.
 */
class NotificationAsks(private val context: Context) {
    private val preferences = context.getSharedPreferences("walks", Context.MODE_PRIVATE)

    /** Whether starting a walk now should ask for notifications. */
    fun shouldAsk(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) != PERMISSION_GRANTED &&
            preferences.getInt(KEY, 0) < MAX_ASKS

    /** Notes that a walk has asked. */
    fun asked() {
        preferences.edit { putInt(KEY, preferences.getInt(KEY, 0) + 1) }
    }

    private companion object {
        const val KEY = "notification_asks"
        const val MAX_ASKS = 2
    }
}

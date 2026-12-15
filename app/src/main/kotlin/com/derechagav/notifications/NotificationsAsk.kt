package com.derechagav.notifications

import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Context
import android.content.pm.PackageManager.PERMISSION_GRANTED
import android.os.Build
import androidx.core.content.ContextCompat
import androidx.core.content.edit

/**
 * Whether to ask for notifications: until they're allowed, or the ask has been answered, by Not
 * now or by Android's own question, whatever the answer. Then never again; they can still be
 * turned on in the phone's settings. Android 12 and earlier allow notifications without asking.
 * The answer is kept in the app's preferences, on the phone.
 */
class NotificationsAsk(private val context: Context) {
    private val preferences = context.getSharedPreferences("notifications", Context.MODE_PRIVATE)

    fun shouldAsk(): Boolean =
        Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU &&
            ContextCompat.checkSelfPermission(context, POST_NOTIFICATIONS) != PERMISSION_GRANTED &&
            !preferences.getBoolean(ANSWERED, false)

    /** Notes that the ask has been answered, so it isn't asked again. */
    fun answered() {
        preferences.edit { putBoolean(ANSWERED, true) }
    }

    private companion object {
        const val ANSWERED = "ask_answered"
    }
}

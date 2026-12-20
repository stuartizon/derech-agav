package com.derechagav.walk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.provider.Settings
import com.derechagav.R

/**
 * Says that location was turned off during a walk, with Turn on, which opens the phone's location
 * setting, as tapping it does. The phone is likely in a pocket, so it has a channel of its own
 * that makes a sound or buzzes, unlike the walk's quiet one. The walk and its story carry on, but
 * no new story can start until location is back on.
 */
fun locationOffNotification(context: Context): Notification {
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(
            LOCATION_OFF_CHANNEL_ID,
            context.getString(R.string.location_off_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
    )
    val turnOn = PendingIntent.getActivity(
        context,
        0,
        Intent(Settings.ACTION_LOCATION_SOURCE_SETTINGS).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK),
        PendingIntent.FLAG_IMMUTABLE,
    )
    return Notification.Builder(context, LOCATION_OFF_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(R.string.location_off_banner_title))
        .setContentText(context.getString(R.string.location_off_notification_text))
        .setContentIntent(turnOn)
        .setAutoCancel(true)
        .addAction(
            Notification.Action.Builder(
                Icon.createWithResource(context, R.drawable.ic_location_disabled),
                context.getString(R.string.location_off_banner_turn_on),
                turnOn,
            ).build(),
        )
        .build()
}

private const val LOCATION_OFF_CHANNEL_ID = "location_off"

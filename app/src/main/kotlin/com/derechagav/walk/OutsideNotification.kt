package com.derechagav.walk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.derechagav.R

/**
 * Says that you've walked out of Tel Aviv during a walk, and that the walk continues once you're
 * back inside the pink line. The phone is likely in a pocket, so it has a channel of its own that makes a sound or
 * buzzes, unlike the walk's quiet one. Tapping it opens the app, where the map says the same.
 */
fun outsideNotification(context: Context): Notification {
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(
            OUTSIDE_CHANNEL_ID,
            context.getString(R.string.outside_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
    )
    return Notification.Builder(context, OUTSIDE_CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(R.string.outside_banner_title))
        .setContentText(context.getString(R.string.outside_walking_body))
        .setContentIntent(openAppIntent(context))
        .setAutoCancel(true)
        .build()
}

private const val OUTSIDE_CHANNEL_ID = "outside"

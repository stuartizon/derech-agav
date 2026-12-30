package com.derechagav.walk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.content.Context
import com.derechagav.R

/**
 * Says that the walk timed out, as you'd stopped moving. The phone is likely in a pocket,
 * so it has a channel of its own that makes a sound or buzzes, unlike the walk's quiet one.
 * Tapping it opens the app, where the walk's summary is waiting. Without permission to notify,
 * it does nothing.
 */
fun notifyWalkTimedOut(context: Context) {
    val notifications = context.getSystemService(NotificationManager::class.java)
    if (!notifications.areNotificationsEnabled()) return
    notifications.createNotificationChannel(
        NotificationChannel(
            WALK_TIMED_OUT_CHANNEL_ID,
            context.getString(R.string.walk_timed_out_channel),
            NotificationManager.IMPORTANCE_DEFAULT,
        ),
    )
    notifications.notify(
        WALK_TIMED_OUT_NOTIFICATION_ID,
        Notification.Builder(context, WALK_TIMED_OUT_CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_notification)
            .setContentTitle(context.getString(R.string.walk_timed_out_title))
            .setContentText(context.getString(R.string.walk_timed_out_notification_text))
            .setContentIntent(openAppIntent(context))
            .setAutoCancel(true)
            .build(),
    )
}

/** Takes away the notification that the walk timed out, once it's old news. */
fun cancelWalkTimedOut(context: Context) =
    context.getSystemService(NotificationManager::class.java).cancel(WALK_TIMED_OUT_NOTIFICATION_ID)

private const val WALK_TIMED_OUT_CHANNEL_ID = "walk_ended"
private const val WALK_TIMED_OUT_NOTIFICATION_ID = 6

package com.derechagav.stories

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.os.Build
import com.derechagav.R
import com.derechagav.openAboutIntent
import com.derechagav.walk.openAppIntent
import java.text.NumberFormat
import java.util.Locale
import kotlin.math.ceil

/**
 * The first story download's notification: "Downloading stories", how many files it has
 * of how many and about how long is left, with a progress bar. It can't be swiped away while the
 * download runs, and goes when it ends. Tapping it opens the app, where the map's card shows the
 * same progress.
 */
fun storyDownloadNotification(context: Context, done: Int, total: Int, minutesLeft: Int?): Notification =
    progressNotification(context, R.string.story_download_notification_title, done, total, minutesLeft)

/**
 * An update's notification, like the first download's but "Updating stories", counting only the
 * update's [total] new files, without a guess at how long is left, since updates are short.
 * Tapping it opens About, which says how the update is getting on, since the map doesn't.
 */
fun storyUpdateNotification(context: Context, done: Int, total: Int): Notification =
    progressNotification(context, R.string.story_update_notification_title, done, total, minutesLeft = null, openAboutIntent(context))

private fun progressNotification(
    context: Context,
    title: Int,
    done: Int,
    total: Int,
    minutesLeft: Int?,
    onTap: PendingIntent = openAppIntent(context),
): Notification {
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CHANNEL_ID, context.getString(R.string.story_download_channel), NotificationManager.IMPORTANCE_LOW),
    )
    val builder = Notification.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        .setContentTitle(context.getString(title))
        .setContentText(downloadProgressText(context, done, total, minutesLeft))
        .setProgress(total, done, false)
        .setContentIntent(onTap)
        .setOngoing(true)
        .setOnlyAlertOnce(true)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
    }
    return builder.build()
}

/**
 * Such as "312 of 1,819, about 4 minutes left", or only "312 of 1,819" while [minutesLeft] isn't
 * known yet.
 */
fun downloadProgressText(context: Context, done: Int, total: Int, minutesLeft: Int?): String {
    val numbers = NumberFormat.getIntegerInstance(Locale.US)
    val progress = context.getString(R.string.story_download_progress, numbers.format(done), numbers.format(total))
    return when {
        minutesLeft == null -> progress
        minutesLeft < 1 -> context.getString(R.string.story_download_under_a_minute_left, progress)
        else -> context.resources.getQuantityString(R.plurals.story_download_minutes_left, minutesLeft, progress, minutesLeft)
    }
}

/**
 * About how many minutes the [left] files take, rounded up, at the pace of the [doneSoFar]
 * files this try downloaded in [millisSoFar]. Not known until there's enough to go on.
 */
fun minutesLeft(doneSoFar: Int, millisSoFar: Long, left: Int): Int? {
    if (doneSoFar < ENOUGH_TO_GO_ON) return null
    val millisLeft = millisSoFar.toDouble() / doneSoFar * left
    return ceil(millisLeft / 60_000).toInt()
}

/** How many files to download before guessing how long the rest take. */
private const val ENOUGH_TO_GO_ON = 10

private const val CHANNEL_ID = "story-download"

/** The notification's ID, unique among the app's notifications. */
const val STORY_DOWNLOAD_NOTIFICATION_ID = 3

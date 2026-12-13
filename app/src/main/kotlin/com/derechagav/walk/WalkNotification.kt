package com.derechagav.walk

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.content.Context
import android.content.Intent
import android.graphics.drawable.Icon
import android.media.session.MediaSession
import android.os.Build
import androidx.compose.ui.graphics.toArgb
import com.derechagav.MainActivity
import com.derechagav.R
import com.derechagav.stories.NowPlaying
import com.derechagav.stories.portraitArt
import com.derechagav.ui.theme.Bougainvillea

/**
 * The walk's notification. Until the walk's first story it says "Starting your walk", with
 * Cancel. From then on it's a media notification for the story in [nowPlaying], tied to the
 * walk's media [session], with play/pause. Android shows media
 * notifications on the lock screen, and even if notifications aren't allowed. It has no End walk,
 * as ending a walk asks first, in the app.
 */
fun walkNotification(context: Context, started: Boolean, nowPlaying: NowPlaying?, session: MediaSession.Token): Notification {
    context.getSystemService(NotificationManager::class.java).createNotificationChannel(
        NotificationChannel(CHANNEL_ID, context.getString(R.string.walk_channel), NotificationManager.IMPORTANCE_LOW),
    )
    val builder = Notification.Builder(context, CHANNEL_ID)
        .setSmallIcon(R.drawable.ic_notification)
        // Tints the small icon and app name in the app's pink. The media player on the lock
        // screen takes its colors from the portrait instead.
        .setColor(Bougainvillea.toArgb())
        .setContentIntent(openAppIntent(context))
        .setOngoing(true)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        builder.setForegroundServiceBehavior(Notification.FOREGROUND_SERVICE_IMMEDIATE)
    }
    if (!started || nowPlaying == null) {
        return builder
            .setContentTitle(context.getString(R.string.walk_starting))
            .setContentText(context.getString(R.string.walk_starting_notification_text))
            .addAction(action(context, R.drawable.ic_stop, R.string.walk_cancel, WalkService.ACTION_END))
            .build()
    }
    // Android 13 and later take the button from the media session; earlier versions show this.
    return builder
        .setContentTitle(nowPlaying.street)
        .setLargeIcon(portraitArt(context, nowPlaying.story.person, size = 256))
        .setStyle(Notification.MediaStyle().setMediaSession(session).setShowActionsInCompactView(0))
        .addAction(
            if (nowPlaying.playing) {
                action(context, R.drawable.ic_pause, R.string.player_pause, WalkService.ACTION_PLAY_PAUSE)
            } else {
                action(context, R.drawable.ic_play, R.string.player_play, WalkService.ACTION_PLAY_PAUSE)
            },
        )
        .build()
}

/** A button that sends the walk service [serviceAction]. */
private fun action(context: Context, icon: Int, title: Int, serviceAction: String): Notification.Action {
    val intent = Intent(context, WalkService::class.java).setAction(serviceAction)
    val pending = PendingIntent.getService(context, 0, intent, PendingIntent.FLAG_IMMUTABLE)
    return Notification.Action.Builder(Icon.createWithResource(context, icon), context.getString(title), pending).build()
}

/** Opens the app as its launcher icon does, back where it was if it's still open. */
fun openAppIntent(context: Context): PendingIntent {
    val openApp = Intent(context, MainActivity::class.java)
        .setAction(Intent.ACTION_MAIN)
        .addCategory(Intent.CATEGORY_LAUNCHER)
        .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
    return PendingIntent.getActivity(context, 0, openApp, PendingIntent.FLAG_IMMUTABLE)
}

private const val CHANNEL_ID = "walk"

package com.derechagav.walk

import android.annotation.SuppressLint
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.derechagav.DerechAgavApplication
import com.derechagav.MainActivity
import com.derechagav.R
import com.derechagav.location.hasLocationPermission
import com.derechagav.streets.Fix
import kotlinx.coroutines.MainScope
import kotlinx.coroutines.cancel
import kotlinx.coroutines.launch

/**
 * Runs the app's [Walk] with the phone locked and in a pocket: it feeds the walk the phone's GPS,
 * once a second, and the walk plays each street's story as you walk onto it.
 *
 * It's a foreground service, of the `location` and `mediaPlayback` types, with a "Starting your
 * walk" notification that has a Cancel button, which become "Walk in progress" and End walk once
 * the first story starts. So it keeps going with the screen off
 * using only "while using the app" location: Android counts a foreground service the
 * user started from the app as the app being in use. The location never leaves the phone.
 */
class WalkService : Service(), LocationListener {

    private val scope = MainScope()
    private var listening = false

    private val walk get() = (application as DerechAgavApplication).walk

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_END -> end()
        }
        // If Android kills the service, don't restart it: a walk needs the user to start it.
        return START_NOT_STICKY
    }

    private fun start() {
        if (walk.inProgress) return
        if (!hasLocationPermission()) {
            stopSelf()
            return
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        scope.launch {
            walk.start()
            if (walk.inProgress) {
                lastFix()?.let(walk::onFix)
                listen()
            }
        }
    }

    private fun end() {
        stopListening()
        walk.end()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        stopListening()
        if (walk.inProgress) walk.end()
        super.onDestroy()
    }

    // The same raw GPS, once a second, that the street detector is tested on.
    @SuppressLint("MissingPermission") // Checked in start().
    private fun listen() {
        locationManager().requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            INTERVAL_MILLIS,
            0f,
            this,
            Looper.getMainLooper(),
        )
        listening = true
    }

    /**
     * Where the phone last found you, if that was within the last [LAST_FIX_MAX_AGE_MILLIS], as
     * it is while the map shows where you are. GPS takes a moment to find you once a walk starts,
     * so starting from here lets the walk offer your street at once.
     */
    @SuppressLint("MissingPermission") // Checked in start().
    private fun lastFix(): Fix? {
        val manager = locationManager()
        val now = SystemClock.elapsedRealtimeNanos()
        return manager.getProviders(true)
            .mapNotNull(manager::getLastKnownLocation)
            .filter { now - it.elapsedRealtimeNanos <= LAST_FIX_MAX_AGE_MILLIS * 1_000_000L }
            .maxByOrNull { it.elapsedRealtimeNanos }
            ?.toFix()
    }

    private fun stopListening() {
        locationManager().removeUpdates(this)
        listening = false
    }

    override fun onLocationChanged(location: Location) {
        walk.onFix(location.toFix())
        updateNotification()
    }

    private var notifiedStarted = false

    // The notification says the walk is starting until its first story, then that it's in
    // progress, with Cancel becoming End walk. A story chosen in the app shows here with the next
    // fix, a second later.
    private fun updateNotification() {
        val started = walk.storiesHeard > 0
        if (started == notifiedStarted) return
        notifiedStarted = started
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(started))
    }

    // Older Android versions call these, and crash if they aren't there.
    @Deprecated("Deprecated in Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    private fun locationManager() = getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** This location as a fix for the street detector. */
    private fun Location.toFix() = Fix(
        latitude = latitude,
        longitude = longitude,
        accuracy = if (hasAccuracy()) accuracy else null,
        speed = if (hasSpeed()) speed else null,
        bearing = if (hasBearing()) bearing else null,
    )

    private fun notification(started: Boolean = false): Notification {
        getSystemService(NotificationManager::class.java).createNotificationChannel(
            NotificationChannel(CHANNEL_ID, getString(R.string.walk_channel), NotificationManager.IMPORTANCE_LOW),
        )
        val end = PendingIntent.getService(this, 0, endIntent(this), PendingIntent.FLAG_IMMUTABLE)
        // Opens the app as its launcher icon does, back where it was if it's still open.
        val openApp = Intent(this, MainActivity::class.java)
            .setAction(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .addFlags(Intent.FLAG_ACTIVITY_NEW_TASK or Intent.FLAG_ACTIVITY_RESET_TASK_IF_NEEDED)
        val open = PendingIntent.getActivity(this, 0, openApp, PendingIntent.FLAG_IMMUTABLE)
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_walk)
            .setContentTitle(getString(if (started) R.string.walk_notification_title else R.string.walk_starting))
            .setContentText(getString(if (started) R.string.walk_notification_text else R.string.walk_starting_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(0, getString(if (started) R.string.walk_end else R.string.walk_cancel), end)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.derechagav.walk.START"
        const val ACTION_END = "com.derechagav.walk.END"
        private const val CHANNEL_ID = "walk"
        private const val NOTIFICATION_ID = 2
        private const val INTERVAL_MILLIS = 1_000L
        private const val LAST_FIX_MAX_AGE_MILLIS = 30_000L

        fun startIntent(context: Context) = Intent(context, WalkService::class.java).setAction(ACTION_START)

        fun endIntent(context: Context) = Intent(context, WalkService::class.java).setAction(ACTION_END)

        /** Starts a walk. Call it while the app is on screen, as Android requires. */
        fun start(context: Context) = ContextCompat.startForegroundService(context, startIntent(context))

        /** Ends the walk. */
        fun end(context: Context) {
            context.startService(endIntent(context))
        }
    }
}

package com.derechagav.walkrecorder

import android.annotation.SuppressLint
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
import android.os.IBinder
import android.os.Looper
import androidx.core.app.NotificationCompat
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.derechagav.R
import com.derechagav.location.hasLocationPermission
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow

/**
 * Records a walk to a GPX file, with a GPS fix every second. It runs as a foreground service, so
 * it keeps recording with the screen off using only "while using the app" location (ADR 0011):
 * Android counts a foreground service the user started from the app as the app being in use.
 *
 * Debug builds only. It reads the GPS directly rather than through Google Play services, so the
 * tracks show what the phone's GPS really reports on Tel Aviv's streets.
 */
class WalkRecorderService : Service(), LocationListener {

    private var track: GpxTrackFile? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_STOP -> stop()
        }
        // If Android kills the service, don't restart it: a recording needs the user to start it.
        return START_NOT_STICKY
    }

    @SuppressLint("MissingPermission") // Checked by hasLocationPermission.
    private fun start() {
        if (track != null) return
        if (!hasLocationPermission()) {
            stopSelf()
            return
        }
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION,
        )
        val file = Walks(this).newWalk()
        track = GpxTrackFile.create(file, name = file.nameWithoutExtension)
        locationManager().requestLocationUpdates(
            LocationManager.GPS_PROVIDER,
            INTERVAL_MILLIS,
            0f,
            this,
            Looper.getMainLooper(),
        )
        _recording.value = true
    }

    private fun stop() {
        finishTrack()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        finishTrack()
        super.onDestroy()
    }

    private fun finishTrack() {
        locationManager().removeUpdates(this)
        track?.close()
        track = null
        _recording.value = false
    }

    override fun onLocationChanged(location: Location) {
        track?.add(location.toTrackPoint())
    }

    // Older Android versions call these, and crash if they aren't there.
    @Deprecated("Deprecated in Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: android.os.Bundle?) = Unit
    override fun onProviderEnabled(provider: String) = Unit
    override fun onProviderDisabled(provider: String) = Unit

    private fun locationManager() = getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private fun notification(): android.app.Notification {
        val manager = getSystemService(NotificationManager::class.java)
        manager.createNotificationChannel(
            NotificationChannel(
                CHANNEL_ID,
                getString(R.string.walk_recorder_channel),
                NotificationManager.IMPORTANCE_LOW,
            ),
        )
        val stop = PendingIntent.getService(this, 0, stopIntent(this), PendingIntent.FLAG_IMMUTABLE)
        val open = PendingIntent.getActivity(
            this,
            0,
            Intent(this, WalkRecorderActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE,
        )
        return NotificationCompat.Builder(this, CHANNEL_ID)
            .setSmallIcon(R.drawable.ic_location)
            .setContentTitle(getString(R.string.walk_recorder_notification_title))
            .setContentText(getString(R.string.walk_recorder_notification_text))
            .setContentIntent(open)
            .setOngoing(true)
            .addAction(0, getString(R.string.walk_recorder_notification_stop), stop)
            .setForegroundServiceBehavior(NotificationCompat.FOREGROUND_SERVICE_IMMEDIATE)
            .build()
    }

    companion object {
        const val ACTION_START = "com.derechagav.walkrecorder.START"
        const val ACTION_STOP = "com.derechagav.walkrecorder.STOP"
        private const val CHANNEL_ID = "walk_recorder"
        private const val NOTIFICATION_ID = 1
        private const val INTERVAL_MILLIS = 1_000L

        private val _recording = MutableStateFlow(false)

        /** Whether a walk is being recorded. */
        val recording: StateFlow<Boolean> = _recording.asStateFlow()

        fun startIntent(context: Context) =
            Intent(context, WalkRecorderService::class.java).setAction(ACTION_START)

        fun stopIntent(context: Context) =
            Intent(context, WalkRecorderService::class.java).setAction(ACTION_STOP)

        /** Starts recording. Call it while the app is on screen, as Android requires. */
        fun start(context: Context) = ContextCompat.startForegroundService(context, startIntent(context))

        fun stop(context: Context) {
            context.startService(stopIntent(context))
        }
    }
}

private fun Location.toTrackPoint() = TrackPoint(
    timeMillis = time,
    latitude = latitude,
    longitude = longitude,
    altitude = if (hasAltitude()) altitude else null,
    accuracy = if (hasAccuracy()) accuracy else null,
    speed = if (hasSpeed()) speed else null,
    bearing = if (hasBearing()) bearing else null,
)

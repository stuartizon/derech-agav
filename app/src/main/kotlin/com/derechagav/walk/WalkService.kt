package com.derechagav.walk

import android.annotation.SuppressLint
import android.app.AlarmManager
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.BroadcastReceiver
import android.content.Context
import android.content.Intent
import android.content.IntentFilter
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationListener
import android.location.LocationManager
import android.media.AudioManager
import android.os.Bundle
import android.os.IBinder
import android.os.Looper
import android.os.SystemClock
import androidx.core.app.ServiceCompat
import androidx.core.content.ContextCompat
import com.derechagav.DerechAgavApplication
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
 * walk" notification that has a Cancel button. Once the first story starts, the notification
 * shows the story and its controls, on the lock screen too, through a
 * [StorySession] that also takes earbud and headphone buttons. Unplugging headphones or
 * disconnecting earbuds pauses the story, so it doesn't carry on out loud. It keeps going with
 * the screen off
 * using only "while using the app" location: Android counts a foreground service the
 * user started from the app as the app being in use. The location never leaves the phone. If
 * location is turned off during the walk, a notification of its own says so, until it's back on
 * or the walk ends, and so does another when you walk out of Tel Aviv, until you're back.
 *
 * An alarm checks whether you've stopped moving and using the app, as it goes off even while the
 * phone sleeps, and with no GPS to say so. If you have, the walk times out and ends, and a
 * notification says so if you'd heard a story.
 */
class WalkService : Service(), LocationListener {

    private val scope = MainScope()
    private var listening = false
    private var session: StorySession? = null

    private val unplugged = object : BroadcastReceiver() {
        override fun onReceive(context: Context, intent: Intent) = walk.playback.pause()
    }

    private val walk get() = (application as DerechAgavApplication).walk

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_START -> start()
            ACTION_END -> end()
            ACTION_PLAY_PAUSE -> {
                walk.onUserInteraction()
                walk.playback.playPause()
            }
            ACTION_END_IF_TIMED_OUT -> endIfTimedOut()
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
        cancelWalkTimedOut(this)
        val session = StorySession(this, walk.playback, onChange = ::updateNotification, onUserInteraction = walk::onUserInteraction)
        this.session = session
        ContextCompat.registerReceiver(
            this,
            unplugged,
            IntentFilter(AudioManager.ACTION_AUDIO_BECOMING_NOISY),
            ContextCompat.RECEIVER_NOT_EXPORTED,
        )
        ServiceCompat.startForeground(
            this,
            NOTIFICATION_ID,
            notification(session),
            ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK,
        )
        scope.launch {
            walk.start()
            if (walk.inProgress) checkTimeoutLater()
            if (walk.inProgress) {
                lastFix()?.let(::onFix)
                listen()
            }
        }
    }

    private fun end() {
        walk.end()
        finish()
    }

    /** Ends the walk if you've stopped moving, or checks again later if you haven't. */
    private fun endIfTimedOut() {
        if (walk.endIfTimedOut()) {
            finish()
            if (walk.summary != null) notifyWalkTimedOut(this)
        } else if (walk.inProgress) {
            checkTimeoutLater()
        } else {
            stopSelf()
        }
    }

    private fun checkTimeoutLater() = alarms().setAndAllowWhileIdle(
        AlarmManager.ELAPSED_REALTIME_WAKEUP,
        SystemClock.elapsedRealtime() + walk.millisUntilTimeout(),
        endIfTimedOutIntent(),
    )

    private fun endIfTimedOutIntent() = PendingIntent.getService(
        this,
        0,
        Intent(this, WalkService::class.java).setAction(ACTION_END_IF_TIMED_OUT),
        PendingIntent.FLAG_IMMUTABLE,
    )

    /** Stops the service, once the walk has ended. */
    private fun finish() {
        stopListening()
        release()
        ServiceCompat.stopForeground(this, ServiceCompat.STOP_FOREGROUND_REMOVE)
        stopSelf()
    }

    override fun onDestroy() {
        scope.cancel()
        stopListening()
        if (walk.inProgress) walk.end()
        release()
        super.onDestroy()
    }

    private fun release() {
        val session = session ?: return
        this.session = null
        alarms().cancel(endIfTimedOutIntent())
        unregisterReceiver(unplugged)
        session.release()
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
        notifications().cancel(LOCATION_OFF_NOTIFICATION_ID)
        notifications().cancel(OUTSIDE_NOTIFICATION_ID)
    }

    override fun onLocationChanged(location: Location) = onFix(location.toFix())

    /** Gives the walk [fix], and says so once when it finds you've left Tel Aviv, until you're back. */
    private fun onFix(fix: Fix) {
        val wasOutside = walk.outside
        walk.onFix(fix)
        if (walk.outside == wasOutside) return
        if (!walk.outside) {
            notifications().cancel(OUTSIDE_NOTIFICATION_ID)
        } else if (notifications().areNotificationsEnabled()) {
            // Without permission to notify, Android drops it, and the map's banner says so instead.
            notifications().notify(OUTSIDE_NOTIFICATION_ID, outsideNotification(this))
        }
    }

    private fun updateNotification() {
        val session = session ?: return
        getSystemService(NotificationManager::class.java).notify(NOTIFICATION_ID, notification(session))
    }

    private fun notification(session: StorySession) =
        walkNotification(this, walk.storiesHeard > 0, walk.playback.nowPlaying, session.token)

    // Older Android versions call these, and crash if they aren't there.
    @Deprecated("Deprecated in Android")
    override fun onStatusChanged(provider: String?, status: Int, extras: Bundle?) = Unit

    // The walk listens to GPS, which Android turns off and on with the phone's location.
    override fun onProviderEnabled(provider: String) = notifications().cancel(LOCATION_OFF_NOTIFICATION_ID)

    override fun onProviderDisabled(provider: String) {
        // Without permission to notify, Android drops it, and the map's banner says so instead.
        if (notifications().areNotificationsEnabled()) {
            notifications().notify(LOCATION_OFF_NOTIFICATION_ID, locationOffNotification(this))
        }
    }

    private fun notifications() = getSystemService(NotificationManager::class.java)

    private fun alarms() = getSystemService(AlarmManager::class.java)

    private fun locationManager() = getSystemService(Context.LOCATION_SERVICE) as LocationManager

    /** This location as a fix for the street detector. */
    private fun Location.toFix() = Fix(
        latitude = latitude,
        longitude = longitude,
        accuracy = if (hasAccuracy()) accuracy else null,
        speed = if (hasSpeed()) speed else null,
        bearing = if (hasBearing()) bearing else null,
    )

    companion object {
        const val ACTION_START = "com.derechagav.walk.START"
        const val ACTION_END = "com.derechagav.walk.END"
        const val ACTION_PLAY_PAUSE = "com.derechagav.walk.PLAY_PAUSE"
        private const val ACTION_END_IF_TIMED_OUT = "com.derechagav.walk.END_IF_TIMED_OUT"
        private const val NOTIFICATION_ID = 2
        private const val LOCATION_OFF_NOTIFICATION_ID = 4
        private const val OUTSIDE_NOTIFICATION_ID = 5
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

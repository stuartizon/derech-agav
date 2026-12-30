package com.derechagav.walk

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.ComponentName
import android.content.Context
import android.app.AlarmManager
import android.app.Notification
import android.app.NotificationManager
import android.content.Intent
import android.media.AudioManager
import android.media.session.MediaSession
import android.content.pm.ServiceInfo
import android.location.Location
import android.location.LocationManager
import android.location.LocationManager.GPS_PROVIDER
import android.location.LocationManager.NETWORK_PROVIDER
import android.os.Looper
import android.provider.Settings
import android.os.SystemClock
import com.derechagav.DerechAgavApplication
import com.derechagav.MainActivity
import com.derechagav.R
import com.derechagav.stories.Narrator
import com.derechagav.stories.Playback
import com.derechagav.stories.Story
import com.derechagav.streets.Fix
import com.derechagav.streets.TestWalks
import com.derechagav.stories.recordedStories
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.Robolectric
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.android.controller.ServiceController
import org.robolectric.annotation.Config
import java.io.File
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkServiceTest {

    private val app = RuntimeEnvironment.getApplication() as DerechAgavApplication
    private val locationManager get() = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private lateinit var service: ServiceController<WalkService>

    /** What a fake narrator was asked to play. */
    private val spoken = mutableListOf<String>()

    private val narrator = object : Narrator {
        override fun speak(
            story: Story,
            fromMillis: Long,
            onPosition: (Long) -> Unit,
            onPaused: () -> Unit,
            onDone: () -> Unit,
        ) {
            spoken += story.text
        }

        override fun stop() {}
    }

    private val stories = recordedStories(
        """{"stories": [{"id": 1338, "name": "Max Nordau", "text": "A Zionist leader.", "streets": [425, 430]}]}""",
    )

    /** Where the walk keeps its walked streets, in a file of the test's own. */
    private val storeJob = Job()

    private val walk = Walk(
        playback = Playback(narrator),
        loadStreets = { TestWalks.streetsAroundFirstWalk() },
        loadStories = { stories },
        walked = WalkedStreets(
            File.createTempFile("walked-streets", ".json").also { it.delete() },
            CoroutineScope(Dispatchers.IO + storeJob),
        ),
        scope = CoroutineScope(Dispatchers.IO + Job()),
        clock = SystemClock::elapsedRealtime,
        loadCityLimit = { TestWalks.cityAroundFirstWalk },
    )

    /** The start of the first walk, along Nordau. */
    private val alongNordau = TestWalks.firstWalk().take(60)

    @Before
    fun setUp() {
        app.walk = walk
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION)
        shadowOf(locationManager).setProviderEnabled(GPS_PROVIDER, true)
    }

    @After
    fun tearDown() {
        if (::service.isInitialized) service.destroy()
        storeJob.cancel()
    }

    private fun startWalk() {
        service = Robolectric.buildService(WalkService::class.java, WalkService.startIntent(app))
            .create()
            .startCommand(0, 1)
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** The walk's notification as it is now. */
    private fun notification(): Notification =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications.last()

    /** Taps the button on the notification with this [title]. */
    private fun tap(title: String) {
        val action = notification().actions.single { it.title == title }
        service.withIntent(shadowOf(action.actionIntent).savedIntent).startCommand(0, 2)
        shadowOf(Looper.getMainLooper()).idle()
    }

    /** Taps Cancel on the notification, which it has before the walk's first story. */
    private fun tapCancel() = tap("Cancel")

    /** Sends [fixes] as the phone's GPS would, one a second. */
    private fun walkAlong(fixes: List<Fix>) {
        for (fix in fixes) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            shadowOf(locationManager).simulateLocation(location(fix))
            shadowOf(Looper.getMainLooper()).idle()
        }
    }

    private fun location(fix: Fix, provider: String = GPS_PROVIDER) = Location(provider).apply {
        latitude = fix.latitude
        longitude = fix.longitude
        fix.accuracy?.let { accuracy = it }
        fix.speed?.let { speed = it }
        fix.bearing?.let { bearing = it }
        time = System.currentTimeMillis()
        elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
    }

    @Test
    fun `starting a walk shows a Starting your walk notification with a Cancel button`() {
        startWalk()

        val notification = shadowOf(service.get()).lastForegroundNotification
        assertNotNull(notification)
        assertEquals("Starting your walk", shadowOf(notification).contentTitle)
        assertEquals("Cancel", notification.actions.single().title)
        assertTrue(walk.inProgress)
    }

    @Test
    fun `the walk notification shows the app's dalet as its small icon`() {
        startWalk()
        assertEquals(R.drawable.ic_notification, shadowOf(service.get()).lastForegroundNotification.smallIcon.resId)

        walkAlong(alongNordau)
        assertEquals(R.drawable.ic_notification, notification().smallIcon.resId)
    }

    @Test
    fun `once a story plays, the notification is a media notification with the street and controls`() {
        startWalk()

        walkAlong(alongNordau)

        val notification = notification()
        assertEquals("Nordau Avenue", shadowOf(notification).contentTitle)
        assertNull(shadowOf(notification).contentText)
        assertNotNull(notification.extras.getParcelable(Notification.EXTRA_MEDIA_SESSION, MediaSession.Token::class.java))
        assertEquals(
            listOf("Pause"),
            notification.actions.map { it.title },
        )
    }

    @Test
    fun `Pause on the notification pauses the story, and Play carries on`() {
        startWalk()
        walkAlong(alongNordau)

        tap("Pause")

        assertFalse(walk.playback.nowPlaying!!.playing)
        tap("Play")
        assertTrue(walk.playback.nowPlaying!!.playing)
    }

    @Test
    fun `unplugging headphones or disconnecting earbuds pauses the story`() {
        startWalk()
        walkAlong(alongNordau)

        app.sendBroadcast(Intent(AudioManager.ACTION_AUDIO_BECOMING_NOISY))
        shadowOf(Looper.getMainLooper()).idle()

        assertFalse(walk.playback.nowPlaying!!.playing)
    }

    @Test
    fun `runs as a location and media playback foreground service`() {
        @Suppress("DEPRECATION")
        val info = app.packageManager.getServiceInfo(ComponentName(app, WalkService::class.java), 0)

        val types = ServiceInfo.FOREGROUND_SERVICE_TYPE_LOCATION or ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
        assertEquals(types, info.foregroundServiceType)
    }

    @Test
    fun `during a walk, a street's story plays as you walk onto it`() {
        startWalk()

        walkAlong(alongNordau)

        assertEquals(listOf("A Zionist leader."), spoken)
    }

    @Test
    fun `a walk starts from where the map last found you, so it can offer your street at once`() {
        shadowOf(locationManager).setProviderEnabled(NETWORK_PROVIDER, true)
        shadowOf(locationManager).simulateLocation(location(alongNordau[40], NETWORK_PROVIDER))

        startWalk()

        assertEquals(listOf("Nordau Avenue"), walk.choices.map { it.street.nameEn })
    }

    @Test
    fun `a walk doesn't start from a location found long ago`() {
        shadowOf(locationManager).simulateLocation(location(alongNordau[40]))
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(2))

        startWalk()

        assertEquals(emptyList<StreetChoice>(), walk.choices)
        assertTrue(walk.finding)
    }

    @Test
    fun `Cancel on the notification ends the walk and takes the notification away`() {
        startWalk()

        tapCancel()

        assertFalse(walk.inProgress)
        assertTrue(shadowOf(service.get()).isForegroundStopped)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun `once the walk ends, it uses no location and plays nothing`() {
        startWalk()

        tapCancel()
        walkAlong(alongNordau)

        assertTrue(shadowOf(locationManager).getLocationUpdateListeners(GPS_PROVIDER).isEmpty())
        assertTrue(spoken.isEmpty())
    }

    /** The notification that says location is turned off, if it's showing. */
    private fun locationOffNotification(): Notification? =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
            .singleOrNull { shadowOf(it).contentTitle == "Location is turned off" }

    /**
     * Turns the phone's location on or off, as from its quick settings, which turns GPS on or off
     * with it. Robolectric tells the walk's GPS listener only when GPS itself changes.
     */
    private fun setLocationOn(on: Boolean) {
        shadowOf(locationManager).setLocationEnabled(on)
        shadowOf(locationManager).setProviderEnabled(GPS_PROVIDER, on)
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `turning location off mid-walk says so in a notification of its own, and the story carries on`() {
        startWalk()
        walkAlong(alongNordau)

        setLocationOn(false)

        val notification = locationOffNotification()
        assertNotNull(notification)
        assertEquals("Turn it on to keep hearing stories on your walk", shadowOf(notification).contentText)
        assertTrue(walk.inProgress)
        assertTrue(walk.playback.nowPlaying?.playing == true)
    }

    @Test
    fun `the location turned off notification buzzes, since the phone is likely in a pocket`() {
        startWalk()

        setLocationOn(false)

        val channelId = locationOffNotification()!!.channelId
        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun `Turn on on the location turned off notification opens the phone's location setting`() {
        startWalk()
        setLocationOn(false)

        val turnOn = locationOffNotification()!!.actions.single { it.title == "Turn on" }

        assertEquals(Settings.ACTION_LOCATION_SOURCE_SETTINGS, shadowOf(turnOn.actionIntent).savedIntent.action)
        assertEquals(Settings.ACTION_LOCATION_SOURCE_SETTINGS, shadowOf(locationOffNotification()!!.contentIntent).savedIntent.action)
    }

    @Test
    fun `turning location back on takes the location turned off notification away`() {
        startWalk()
        setLocationOn(false)

        setLocationOn(true)

        assertNull(locationOffNotification())
    }

    @Test
    fun `ending the walk takes the location turned off notification away`() {
        startWalk()
        setLocationOn(false)

        service.withIntent(WalkService.endIntent(app)).startCommand(0, 2)
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(locationOffNotification())
    }

    /** The notification that says you're outside Tel Aviv, if it's showing. */
    private fun outsideNotification(): Notification? =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
            .singleOrNull { shadowOf(it).contentTitle == "You're outside Tel Aviv" }

    @Test
    fun `walking out of Tel Aviv mid-walk says so in a notification of its own, and the story carries on`() {
        startWalk()
        walkAlong(alongNordau)

        walkAlong(TestWalks.inRamatGan(seconds = 3))

        val notification = outsideNotification()
        assertNotNull(notification)
        assertEquals("Walks continue inside the pink line", shadowOf(notification).contentText)
        assertTrue(walk.inProgress)
        assertTrue(walk.playback.nowPlaying?.playing == true)
    }

    @Test
    fun `the outside Tel Aviv notification buzzes, since the phone is likely in a pocket`() {
        startWalk()
        walkAlong(alongNordau)

        walkAlong(TestWalks.inRamatGan(seconds = 3))

        val channelId = outsideNotification()!!.channelId
        val channel = app.getSystemService(NotificationManager::class.java).getNotificationChannel(channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun `tapping the outside Tel Aviv notification opens the app`() {
        startWalk()
        walkAlong(TestWalks.inRamatGan(seconds = 3))

        val opens = shadowOf(outsideNotification()!!.contentIntent).savedIntent

        assertEquals(MainActivity::class.java.name, opens.component?.className)
    }

    @Test
    fun `the outside Tel Aviv notification shows once, not with every fix`() {
        startWalk()
        walkAlong(TestWalks.inRamatGan(seconds = 3))
        val first = outsideNotification()!!.`when`

        walkAlong(TestWalks.inRamatGan(seconds = 3))

        assertEquals(first, outsideNotification()!!.`when`)
    }

    @Test
    fun `coming back into Tel Aviv takes the outside notification away`() {
        startWalk()
        walkAlong(alongNordau)
        walkAlong(TestWalks.inRamatGan(seconds = 3))

        walkAlong(TestWalks.firstWalk().drop(60).take(5))

        assertNull(outsideNotification())
    }

    @Test
    fun `ending the walk takes the outside Tel Aviv notification away`() {
        startWalk()
        walkAlong(TestWalks.inRamatGan(seconds = 3))

        service.withIntent(WalkService.endIntent(app)).startCommand(0, 2)
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(outsideNotification())
    }

    /** The notification that says the walk timed out, if it's showing. */
    private fun walkTimedOutNotification(): Notification? =
        shadowOf(app.getSystemService(NotificationManager::class.java)).allNotifications
            .singleOrNull { shadowOf(it).contentTitle == "Your walk ended" }

    /** Lets [minutes] pass with the phone in one place, and any alarm set for then go off. */
    private fun stayStill(minutes: Long) {
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(minutes))
        val alarms = shadowOf(app.getSystemService(AlarmManager::class.java))
        val due = alarms.scheduledAlarms.filter { it.triggerAtMs <= SystemClock.elapsedRealtime() }.map { it.operation!! }
        for (operation in due) {
            app.getSystemService(AlarmManager::class.java).cancel(operation)
            service.withIntent(shadowOf(operation).savedIntent).startCommand(0, 3)
        }
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `after 20 minutes in one place, the walk ends and a notification says so`() {
        startWalk()
        walkAlong(alongNordau)
        walk.playback.pause()

        stayStill(minutes = 21)

        assertFalse(walk.inProgress)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
        assertTrue(shadowOf(locationManager).getLocationUpdateListeners(GPS_PROVIDER).isEmpty())
        assertEquals("You hadn't moved for 20 minutes", shadowOf(walkTimedOutNotification()).contentText)
        assertEquals(
            MainActivity::class.java.name,
            shadowOf(walkTimedOutNotification()!!.contentIntent).savedIntent.component?.className,
        )
    }

    @Test
    fun `the walk ended notification buzzes, since the phone is likely in a pocket`() {
        startWalk()
        walkAlong(alongNordau)
        walk.playback.pause()

        stayStill(minutes = 21)

        val channel = app.getSystemService(NotificationManager::class.java)
            .getNotificationChannel(walkTimedOutNotification()!!.channelId)
        assertEquals(NotificationManager.IMPORTANCE_DEFAULT, channel.importance)
    }

    @Test
    fun `after 20 minutes in one place with no story heard, the walk ends silently`() {
        startWalk()

        stayStill(minutes = 21)

        assertFalse(walk.inProgress)
        assertNull(walkTimedOutNotification())
    }

    @Test
    fun `the walk goes on while a story is playing, and ends 20 minutes after it stops`() {
        startWalk()
        walkAlong(alongNordau)

        stayStill(minutes = 21)
        assertTrue(walk.inProgress)

        walk.playback.pause()
        stayStill(minutes = 2)
        assertTrue(walk.inProgress)

        stayStill(minutes = 19)
        assertFalse(walk.inProgress)
        assertNotNull(walkTimedOutNotification())
    }

    @Test
    fun `the walk goes on if you've moved by the time it checks`() {
        startWalk()
        walkAlong(alongNordau)
        walk.playback.pause()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(15))
        walkAlong(TestWalks.firstWalk().drop(200).take(1))

        stayStill(minutes = 6)
        assertTrue(walk.inProgress)

        stayStill(minutes = 15)
        assertFalse(walk.inProgress)
    }

    @Test
    fun `touching the app's screen keeps the walk going for another 20 minutes`() {
        startWalk()
        walkAlong(alongNordau)
        walk.playback.pause()
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(15))
        Robolectric.buildActivity(MainActivity::class.java).get().onUserInteraction()

        stayStill(minutes = 6)
        assertTrue(walk.inProgress)

        stayStill(minutes = 15)
        assertFalse(walk.inProgress)
    }

    @Test
    fun `Pause on the notification keeps the walk going for another 20 minutes`() {
        startWalk()
        walkAlong(alongNordau)
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofMinutes(15))
        tap("Pause")

        stayStill(minutes = 6)

        assertTrue(walk.inProgress)
    }

    @Test
    fun `ending the walk yourself leaves no alarm and says nothing`() {
        startWalk()
        walkAlong(alongNordau)

        service.withIntent(WalkService.endIntent(app)).startCommand(0, 2)
        shadowOf(Looper.getMainLooper()).idle()

        assertTrue(shadowOf(app.getSystemService(AlarmManager::class.java)).scheduledAlarms.isEmpty())
        assertNull(walkTimedOutNotification())
    }

    @Test
    fun `starting another walk takes the walk ended notification away`() {
        startWalk()
        walkAlong(alongNordau)
        walk.playback.pause()
        stayStill(minutes = 21)

        service.withIntent(WalkService.startIntent(app)).startCommand(0, 4)
        shadowOf(Looper.getMainLooper()).idle()

        assertNull(walkTimedOutNotification())
    }

    @Test
    fun `without location, no walk starts`() {
        shadowOf(app).denyPermissions(ACCESS_FINE_LOCATION)

        startWalk()

        assertFalse(walk.inProgress)
        assertNull(shadowOf(service.get()).lastForegroundNotification)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }
}

package com.derechagav.walkrecorder

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.app.Application
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.LocationManager.GPS_PROVIDER
import android.os.Looper
import android.os.SystemClock
import java.time.Duration
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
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

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkRecorderServiceTest {

    private val app: Application = RuntimeEnvironment.getApplication()
    private val locationManager get() = app.getSystemService(Context.LOCATION_SERVICE) as LocationManager
    private lateinit var service: ServiceController<WalkRecorderService>

    @Before
    fun setUp() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION)
        shadowOf(locationManager).setProviderEnabled(GPS_PROVIDER, true)
    }

    @After
    fun tearDown() {
        if (::service.isInitialized) service.destroy()
    }

    private fun startRecording() {
        service = Robolectric.buildService(WalkRecorderService::class.java, WalkRecorderService.startIntent(app))
            .create()
            .startCommand(0, 1)
    }

    private fun stopRecording() {
        service.withIntent(WalkRecorderService.stopIntent(app)).startCommand(0, 2)
    }

    private fun walkPast(latitude: Double, longitude: Double, timeMillis: Long) {
        // A second passes between fixes, as the recorder asks for.
        shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
        shadowOf(locationManager).simulateLocation(
            Location(GPS_PROVIDER).apply {
                this.latitude = latitude
                this.longitude = longitude
                time = timeMillis
                elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                accuracy = 5f
            },
        )
        shadowOf(Looper.getMainLooper()).idle()
    }

    @Test
    fun `records each GPS fix to a GPX file of its own`() {
        startRecording()
        walkPast(32.0779581, 34.7741264, timeMillis = 1_795_964_400_000)
        walkPast(32.0780000, 34.7741000, timeMillis = 1_795_964_401_000)
        stopRecording()

        val walk = Walks(app).list().single()
        assertTrue(walk.name.endsWith(".gpx"))
        val text = walk.readText()
        assertEquals(2, Regex("<trkpt ").findAll(text).count())
        assertTrue(text.contains("""lat="32.0779581" lon="34.7741264""""))
        assertTrue(text.trimEnd().endsWith("</gpx>"))
    }

    @Test
    fun `shows a notification with a Stop button while recording`() {
        startRecording()

        val notification = shadowOf(service.get()).lastForegroundNotification
        assertNotNull(notification)
        val stop = notification.actions.single()
        assertEquals("Stop", stop.title)
        assertEquals(WalkRecorderService.ACTION_STOP, shadowOf(stop.actionIntent).savedIntent.action)

        stopRecording()
        assertTrue(shadowOf(service.get()).isForegroundStopped)
        assertTrue(shadowOf(service.get()).isStoppedBySelf)
    }

    @Test
    fun `says whether it's recording`() {
        assertFalse(WalkRecorderService.recording.value)

        startRecording()
        assertTrue(WalkRecorderService.recording.value)

        stopRecording()
        assertFalse(WalkRecorderService.recording.value)
    }

    @Test
    fun `stops listening for location when it stops`() {
        startRecording()
        stopRecording()
        walkPast(32.0779581, 34.7741264, timeMillis = 1_795_964_400_000)

        assertFalse(Walks(app).list().single().readText().contains("<trkpt "))
    }
}

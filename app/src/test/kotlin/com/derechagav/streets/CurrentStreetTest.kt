package com.derechagav.streets

import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.content.Context
import android.location.Location
import android.location.LocationManager
import android.location.LocationManager.GPS_PROVIDER
import android.os.Looper
import android.os.SystemClock
import androidx.activity.ComponentActivity
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.setValue
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config
import java.time.Duration

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class CurrentStreetTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<ComponentActivity>()

    private val activity get() = composeRule.activity
    private val locationManager get() = activity.getSystemService(Context.LOCATION_SERVICE) as LocationManager

    private val streets = TestWalks.streetsAroundFirstWalk()

    /** The start of the first walk, along Nordau. */
    private val alongNordau = TestWalks.firstWalk().take(60)

    @Before
    fun allowLocation() {
        shadowOf(activity.application).grantPermissions(ACCESS_FINE_LOCATION)
    }

    /** Sends [fixes] as the phone's GPS would, one a second. */
    private fun walk(fixes: List<Fix>) {
        for (fix in fixes) {
            shadowOf(Looper.getMainLooper()).idleFor(Duration.ofSeconds(1))
            shadowOf(locationManager).simulateLocation(
                Location(GPS_PROVIDER).apply {
                    latitude = fix.latitude
                    longitude = fix.longitude
                    fix.accuracy?.let { accuracy = it }
                    fix.speed?.let { speed = it }
                    fix.bearing?.let { bearing = it }
                    time = System.currentTimeMillis()
                    elapsedRealtimeNanos = SystemClock.elapsedRealtimeNanos()
                },
            )
            shadowOf(Looper.getMainLooper()).idle()
        }
        composeRule.waitForIdle()
    }

    @Test
    fun `finds the street you're on from the phone's GPS`() {
        var street: Street? = null
        composeRule.setContent { street = rememberCurrentStreet(enabled = true, streets = streets) }

        walk(alongNordau)

        assertEquals("Nordau Avenue", street?.nameEn)
    }

    @Test
    fun `uses no location until enabled`() {
        var enabled by mutableStateOf(false)
        var street: Street? = null
        composeRule.setContent { street = rememberCurrentStreet(enabled = enabled, streets = streets) }

        walk(alongNordau)
        assertNull(street)
        assertTrue(shadowOf(locationManager).getLocationUpdateListeners(GPS_PROVIDER).isEmpty())

        enabled = true
        composeRule.waitForIdle()
        walk(alongNordau)
        assertEquals("Nordau Avenue", street?.nameEn)
    }

    @Test
    fun `finds no street until the street shapes have loaded`() {
        var street: Street? = null
        composeRule.setContent { street = rememberCurrentStreet(enabled = true, streets = null) }

        walk(alongNordau)

        assertNull(street)
    }

    @Test
    fun `stops using location when the app goes into the background`() {
        composeRule.setContent { rememberCurrentStreet(enabled = true, streets = streets) }
        composeRule.waitForIdle()
        assertTrue(shadowOf(locationManager).getLocationUpdateListeners(GPS_PROVIDER).isNotEmpty())

        composeRule.activityRule.scenario.moveToState(Lifecycle.State.CREATED)
        composeRule.waitForIdle()

        assertTrue(shadowOf(locationManager).getLocationUpdateListeners(GPS_PROVIDER).isEmpty())
    }

    @Test
    fun `loads the bundled street shapes`() {
        var loaded: List<Street>? = null
        composeRule.setContent { loaded = rememberStreetShapes() }

        composeRule.waitUntil(timeoutMillis = 10_000) { loaded != null }

        assertTrue(loaded!!.size > 2000)
        assertTrue(loaded!!.any { it.nameEn == "Dizengoff" })
    }
}

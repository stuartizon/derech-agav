package com.derechagav

import android.content.pm.ActivityInfo
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PortraitTest {

    // A walk is held upright in one hand and every screen is designed for portrait, so no
    // screen turns sideways, and Android doesn't offer its rotate button when the phone does.
    // Only the app's own activities: debug builds also merge in Compose's preview and test
    // hosts, which never ship.
    @Test
    fun `every screen stays in portrait`() {
        val app = RuntimeEnvironment.getApplication()
        val activities = app.packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES)
            .activities.orEmpty()
            .filter { it.name.startsWith(MainActivity::class.java.packageName + ".") }

        val notPortrait = activities
            .filter { it.screenOrientation != ActivityInfo.SCREEN_ORIENTATION_PORTRAIT }
            .map { it.name }

        assertEquals(emptyList<String>(), notPortrait)
    }
}

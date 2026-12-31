package com.derechagav

import android.content.Intent
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaunchTest {

    @Test
    fun `the main screen is the app's only launcher icon`() {
        val app = RuntimeEnvironment.getApplication()
        val launcher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(app.packageName)
        val launchers = app.packageManager.queryIntentActivities(launcher, 0).map { it.activityInfo.name }

        assertEquals(listOf(MainActivity::class.java.name), launchers)
    }

    @Test
    fun `a debug build is an app of its own, so it can be beside the one from Google Play`() {
        val app = RuntimeEnvironment.getApplication()

        assertEquals("com.derechagav.debug", app.packageName)
        assertEquals("Derech Agav debug", app.applicationInfo.loadLabel(app.packageManager))
    }
}

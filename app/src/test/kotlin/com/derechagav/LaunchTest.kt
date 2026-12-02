package com.derechagav

import android.content.Intent
import android.content.pm.PackageManager
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class LaunchTest {

    // The installer's "Open" button, and anything else that opens the app by its package name,
    // opens the first launcher activity in the manifest. Debug builds have a second launcher
    // icon, the walk recorder, so the main screen has to come before it. Robolectric doesn't keep
    // the manifest's order when resolving intents, so this takes the order from the package's
    // list of activities.
    @Test
    fun `the main screen is the first launcher activity in the manifest`() {
        val app = RuntimeEnvironment.getApplication()
        val packageManager = app.packageManager
        val launcher = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_LAUNCHER)
            .setPackage(app.packageName)
        val launchers = packageManager.queryIntentActivities(launcher, 0).map { it.activityInfo.name }.toSet()
        val activities = packageManager
            .getPackageInfo(app.packageName, PackageManager.GET_ACTIVITIES)
            .activities.orEmpty()
            .map { it.name }

        assertEquals(MainActivity::class.java.name, activities.first { it in launchers })
    }
}

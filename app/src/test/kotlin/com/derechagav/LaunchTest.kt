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

    // The installer's "Open" button, and anything else that opens the app by its package name,
    // takes the first activity in the "info" category, and only falls back to the first launcher
    // activity when there's none. Debug builds have a second launcher icon, the walk recorder,
    // which the manifest merger puts first, so the main screen has to be the info activity.
    // Robolectric doesn't keep the merged manifest's order, so this checks the declaration
    // rather than which launcher activity comes first.
    @Test
    fun `the main screen is the activity that opens the app by its package name`() {
        val app = RuntimeEnvironment.getApplication()
        val info = Intent(Intent.ACTION_MAIN)
            .addCategory(Intent.CATEGORY_INFO)
            .setPackage(app.packageName)

        val activities = app.packageManager.queryIntentActivities(info, 0)

        assertEquals(listOf(MainActivity::class.java.name), activities.map { it.activityInfo.name })
    }
}

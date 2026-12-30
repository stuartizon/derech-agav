package com.derechagav.stories

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoriesAfterAppUpdateTest {

    private val app = RuntimeEnvironment.getApplication()

    private fun putUnreadableStories() = storiesFile(app).writeText("""{"format": 2, "stories": [{"id": 1}]}""")

    private fun updateApp() {
        val info = app.packageManager.getPackageInfo(app.packageName, 0)
        info.lastUpdateTime += 1_000
        shadowOf(app.packageManager).installPackage(info)
    }

    @Test
    fun `an app that opens after an update forgets stories it can't read`() {
        putUnreadableStories()
        updateApp()

        app.onCreate()

        assertFalse(storiesFile(app).exists())
    }

    @Test
    fun `it checks once for each update, as reading them all takes a moment`() {
        updateApp()
        app.onCreate()
        putUnreadableStories()

        app.onCreate()

        assertTrue(storiesFile(app).exists())
    }
}

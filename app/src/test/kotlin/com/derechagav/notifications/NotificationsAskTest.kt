package com.derechagav.notifications

import android.Manifest.permission.POST_NOTIFICATIONS
import android.app.Application
import androidx.test.core.app.ApplicationProvider
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class NotificationsAskTest {

    private val app = ApplicationProvider.getApplicationContext<Application>()

    @Test
    fun `asks until notifications are allowed or the ask is answered`() {
        assertTrue(NotificationsAsk(app).shouldAsk())
    }

    @Test
    fun `once answered, never asks again, even after the app closes`() {
        NotificationsAsk(app).answered()

        assertFalse(NotificationsAsk(app).shouldAsk())
    }

    @Test
    fun `doesn't ask once notifications are allowed`() {
        shadowOf(app).grantPermissions(POST_NOTIFICATIONS)

        assertFalse(NotificationsAsk(app).shouldAsk())
    }

    @Test
    @Config(sdk = [32])
    fun `Android 12 and earlier allow notifications without asking, so it doesn't ask`() {
        assertFalse(NotificationsAsk(app).shouldAsk())
    }
}

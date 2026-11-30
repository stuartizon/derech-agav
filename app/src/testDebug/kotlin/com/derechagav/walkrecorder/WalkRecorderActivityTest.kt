package com.derechagav.walkrecorder

import android.Manifest.permission.ACCESS_COARSE_LOCATION
import android.Manifest.permission.ACCESS_FINE_LOCATION
import android.Manifest.permission.POST_NOTIFICATIONS
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import androidx.compose.ui.test.junit4.v2.createAndroidComposeRule
import androidx.compose.ui.test.onNodeWithText
import androidx.compose.ui.test.performClick
import androidx.lifecycle.Lifecycle
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.Shadows.shadowOf
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalkRecorderActivityTest {

    @get:Rule
    val composeRule = createAndroidComposeRule<WalkRecorderActivity>()

    private val activity get() = composeRule.activity
    private val app get() = activity.application

    /** Answers the system's permission prompt, as the user would. */
    private fun answerPermissionPrompt(vararg granted: String) {
        val request = shadowOf(activity).lastRequestedPermission
        shadowOf(app).grantPermissions(*granted)
        val results = request.requestedPermissions
            .map { if (it in granted) PackageManager.PERMISSION_GRANTED else PackageManager.PERMISSION_DENIED }
            .toIntArray()
        activity.onRequestPermissionsResult(request.requestCode, request.requestedPermissions, results)
        composeRule.waitForIdle()
    }

    private fun startedService(): Intent? = shadowOf(app).nextStartedService

    @Test
    fun `starts the recorder straight away when it may`() {
        shadowOf(app).grantPermissions(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)

        composeRule.onNodeWithText("Start recording").performClick()

        assertNull(shadowOf(activity).lastRequestedPermission)
        val started = startedService()
        assertEquals(WalkRecorderService::class.java.name, started?.component?.className)
        assertEquals(WalkRecorderService.ACTION_START, started?.action)
    }

    @Test
    fun `asks for precise location and notifications first`() {
        composeRule.onNodeWithText("Start recording").performClick()

        val requested = shadowOf(activity).lastRequestedPermission.requestedPermissions.toSet()
        assertEquals(setOf(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS), requested)
        assertNull(startedService())

        answerPermissionPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION, POST_NOTIFICATIONS)

        assertEquals(WalkRecorderService::class.java.name, startedService()?.component?.className)
    }

    @Test
    fun `records without notifications`() {
        composeRule.onNodeWithText("Start recording").performClick()
        answerPermissionPrompt(ACCESS_FINE_LOCATION, ACCESS_COARSE_LOCATION)

        assertEquals(WalkRecorderService::class.java.name, startedService()?.component?.className)
    }

    @Test
    fun `doesn't record with only approximate location`() {
        composeRule.onNodeWithText("Start recording").performClick()
        answerPermissionPrompt(ACCESS_COARSE_LOCATION)

        assertNull(startedService())
        composeRule.onNodeWithText("Recording a walk needs precise location.", substring = true).assertExists()
    }

    @Test
    fun `shows each walk's points as they grow`() {
        val file = Walks(activity).dir.resolve("walk-20261129-170000.gpx")
        val track = GpxTrackFile.create(file, name = "walk")
        showScreenAgain()
        composeRule.onNodeWithText("0 points", substring = true).assertExists()

        track.add(TrackPoint(timeMillis = 1_795_964_400_000, latitude = 32.0779581, longitude = 34.7741264))
        track.add(TrackPoint(timeMillis = 1_795_964_401_000, latitude = 32.0780000, longitude = 34.7741000))
        track.close()
        showScreenAgain()

        composeRule.onNodeWithText("2 points · 0 min 1 s", substring = true).assertExists()
    }

    /** The list is read when the screen comes back, as it would be after a recording. */
    private fun showScreenAgain() {
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.STARTED)
        composeRule.activityRule.scenario.moveToState(Lifecycle.State.RESUMED)
        composeRule.waitForIdle()
    }

    @Test
    fun `shares a walk's GPX file through the share sheet`() {
        val walk = Walks(activity).dir.resolve("walk-20261129-170000.gpx").apply {
            parentFile!!.mkdirs()
            writeText("<gpx/>")
        }
        showScreenAgain()

        composeRule.onNodeWithText("Share").performClick()

        val chooser = shadowOf(activity).nextStartedActivity
        assertEquals(Intent.ACTION_CHOOSER, chooser.action)
        @Suppress("DEPRECATION")
        val send = chooser.getParcelableExtra<Intent>(Intent.EXTRA_INTENT)!!
        assertEquals(Intent.ACTION_SEND, send.action)
        // text/xml rather than application/gpx+xml, which few apps, the Claude app among them, accept.
        assertEquals("text/xml", send.type)
        assertTrue(send.flags and Intent.FLAG_GRANT_READ_URI_PERMISSION != 0)
        @Suppress("DEPRECATION")
        val uri = send.getParcelableExtra<Uri>(Intent.EXTRA_STREAM)!!
        assertEquals("content", uri.scheme)
        assertEquals("<gpx/>", app.contentResolver.openInputStream(uri)!!.reader().readText())
        assertTrue(walk.exists())
    }
}

package com.derechagav.settings

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File

// Robolectric, for the org.json that Android has built in.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SettingsTest {

    private val file = File.createTempFile("settings", ".json").also { it.delete() }
    private var job = Job()

    private fun open() = Settings(file, CoroutineScope(Dispatchers.IO + job))

    /** Closes the file, so it can be opened again as it would be when the app next opens. */
    private fun reopen(): Settings {
        runBlocking { job.cancelAndJoin() }
        job = Job()
        return open()
    }

    @After
    fun close() = job.cancel()

    @Test
    fun `downloads only on Wi-Fi until told otherwise`() {
        assertFalse(runBlocking { open().useMobileData() })
    }

    @Test
    fun `remembers using mobile data after closing`() {
        runBlocking { open().setUseMobileData(true) }

        assertTrue(runBlocking { reopen().useMobileData() })
    }

    @Test
    fun `the stories haven't started downloading on a new phone`() {
        assertFalse(runBlocking { open().downloadStarted.first() })
    }

    @Test
    fun `remembers the stories started downloading after closing`() {
        runBlocking { open().setDownloadStarted() }

        assertTrue(runBlocking { reopen().downloadStarted.first() })
    }
}

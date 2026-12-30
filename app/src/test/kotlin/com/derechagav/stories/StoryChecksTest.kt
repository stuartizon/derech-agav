package com.derechagav.stories

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import androidx.work.ListenableWorker
import androidx.work.NetworkType
import androidx.work.WorkInfo
import androidx.work.WorkManager
import androidx.work.testing.TestListenableWorkerBuilder
import androidx.work.testing.WorkManagerTestInitHelper
import com.derechagav.settings.Settings
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.util.concurrent.TimeUnit

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StoryChecksTest {

    private val context: Context = ApplicationProvider.getApplicationContext()
    private val job = Job()
    private val scope = CoroutineScope(Dispatchers.IO + job)

    @Before
    fun startWorkManager() {
        WorkManagerTestInitHelper.initializeTestWorkManager(context)
    }

    @After
    fun close() = job.cancel()

    private fun work(name: String): List<WorkInfo> = WorkManager.getInstance(context).getWorkInfosForUniqueWork(name).get()

    /** Waits a moment for work that starts in the background to be enqueued. */
    private fun waitFor(name: String): List<WorkInfo> {
        repeat(50) {
            work(name).takeIf { it.isNotEmpty() }?.let { return it }
            Thread.sleep(20)
        }
        return work(name)
    }

    @Test
    fun `starting the download also checks for newer stories once a day`() {
        val settings = Settings(File.createTempFile("settings", ".json").also { it.delete() }, scope)

        WorkStoryDownloads(context, settings, scope).start()

        val checks = work(WorkStoryDownloads.CHECK_NAME)
        assertEquals(1, checks.size)
        assertEquals(TimeUnit.DAYS.toMillis(1), checks.single().periodicityInfo!!.repeatIntervalMillis)
    }

    @Test
    fun `the daily check downloads newer stories, as opening the app does`() {
        val check = TestListenableWorkerBuilder<StoryCheckWorker>(context).build()

        val result = runBlocking { check.doWork() }

        assertTrue(result is ListenableWorker.Result.Success)
        assertEquals(1, waitFor(WorkStoryDownloads.WORK_NAME).size)
    }

    @Test
    fun `once the stories are on the phone, looks for newer ones on any connection`() {
        storiesFile(context).writeText("""{"groups": [], "stories": []}""")
        val settings = Settings(File.createTempFile("settings", ".json").also { it.delete() }, scope)

        WorkStoryDownloads(context, settings, scope).start()

        assertEquals(NetworkType.CONNECTED, waitFor(WorkStoryDownloads.WORK_NAME).single().constraints.requiredNetworkType)
    }
}

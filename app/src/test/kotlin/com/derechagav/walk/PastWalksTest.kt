package com.derechagav.walk

import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.cancelAndJoin
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.File
import java.time.LocalDate

// Robolectric, for the org.json that Android has built in.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class PastWalksTest {

    private val file = File.createTempFile("past-walks", ".json").also { it.delete() }
    private var job = Job()

    private fun open() = PastWalks(file, CoroutineScope(Dispatchers.IO + job))

    /** Closes the file, so it can be opened again as it would be when the app next opens. */
    private fun reopen(): PastWalks {
        runBlocking { job.cancelAndJoin() }
        job = Job()
        return open()
    }

    @After
    fun close() = job.cancel()

    private val morning = PastWalk(LocalDate.of(2026, 12, 29), minutes = 45, streets = listOf(404, 1137), newStories = listOf(456, 207))
    private val evening = PastWalk(LocalDate.of(2026, 12, 29), minutes = 20, streets = listOf(404), newStories = emptyList())

    @Test
    fun `has no walks before any is finished`() {
        assertEquals(emptyList<PastWalk>(), runBlocking { open().all() })
    }

    @Test
    fun `remembers every walk, in the order they were walked, after closing`() {
        val walks = open()
        runBlocking {
            walks.add(morning)
            walks.add(evening)
        }

        assertEquals(listOf(morning, evening), runBlocking { reopen().all() })
    }

    @Test
    fun `forgets every walk once cleared, after closing too`() {
        val walks = open()
        runBlocking {
            walks.add(morning)
            walks.clear()
        }

        assertEquals(emptyList<PastWalk>(), runBlocking { reopen().all() })
    }
}

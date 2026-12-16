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
class WalkedStreetsTest {

    private val file = File.createTempFile("walked-streets", ".json").also { it.delete() }
    private var job = Job()

    private fun open() = WalkedStreets(file, CoroutineScope(Dispatchers.IO + job))

    /** Closes the file, so it can be opened again as it would be when the app next opens. */
    private fun reopen(): WalkedStreets {
        runBlocking { job.cancelAndJoin() }
        job = Job()
        return open()
    }

    @After
    fun close() = job.cancel()

    private val monday = LocalDate.of(2026, 12, 7)
    private val tuesday = LocalDate.of(2026, 12, 8)

    @Test
    fun `knows no streets before any is walked`() {
        assertEquals(emptyMap<Int, LocalDate>(), runBlocking { open().all() })
    }

    @Test
    fun `remembers each street walked by its ID, with the day it was first walked, after closing`() {
        val walked = open()
        runBlocking {
            walked.add(404, monday)
            walked.add(1063, tuesday)
            walked.add(404, tuesday)
        }

        assertEquals(mapOf(404 to monday, 1063 to tuesday), runBlocking { reopen().all() })
    }

    @Test
    fun `forgets every street walked once cleared, after closing too`() {
        val walked = open()
        runBlocking {
            walked.add(404, monday)
            walked.add(1063, tuesday)
            walked.clear()
        }

        assertEquals(emptyMap<Int, LocalDate>(), runBlocking { reopen().all() })
    }
}

package com.derechagav.stories

import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Test
import java.io.IOException
import kotlin.time.Duration.Companion.milliseconds

class RetryingTest {

    private var files = 0
    private var tries = 0

    /** Downloads this many files on each try, then fails, until the tries run out and it finishes. */
    private fun download(vararg filesPerTry: Int) = runBlocking {
        retryingWhileItGetsFurther(filesSoFar = { files }, pause = 1.milliseconds) {
            val more = filesPerTry.getOrNull(tries++) ?: return@retryingWhileItGetsFurther
            files += more
            throw IOException("The connection dropped")
        }
    }

    @Test
    fun `a download that fails after getting further tries again until it finishes`() {
        download(3, 2)

        assertEquals(3, tries)
    }

    @Test
    fun `a download that fails without getting any further gives up`() {
        assertThrows(IOException::class.java) { download(3, 0, 5) }

        assertEquals(2, tries)
    }
}

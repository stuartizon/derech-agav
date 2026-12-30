package com.derechagav.stories

import kotlinx.coroutines.delay
import java.io.IOException
import kotlin.time.Duration
import kotlin.time.Duration.Companion.seconds

/**
 * Runs [download], and when it fails, as when the connection drops for a moment, runs it again
 * after a short [pause], as long as [filesSoFar] says it got further than the time before. One
 * that gets no further throws its [IOException], so Android can try again later.
 */
suspend fun retryingWhileItGetsFurther(filesSoFar: () -> Int, pause: Duration = 5.seconds, download: () -> Unit) {
    while (true) {
        val before = filesSoFar()
        try {
            return download()
        } catch (e: IOException) {
            if (filesSoFar() <= before) throw e
            delay(pause)
        }
    }
}

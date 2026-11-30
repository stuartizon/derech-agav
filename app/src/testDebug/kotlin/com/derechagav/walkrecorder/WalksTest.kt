package com.derechagav.walkrecorder

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class WalksTest {

    private val walks = Walks(RuntimeEnvironment.getApplication())

    private fun point(secondsIn: Int) = TrackPoint(
        timeMillis = 1_795_964_400_000 + secondsIn * 1_000L,
        latitude = 32.0779581,
        longitude = 34.7741264,
        accuracy = 5f,
    )

    @Test
    fun `sums up each walk from its file, as it is now`() {
        val file = walks.dir.resolve("walk-20261129-170000.gpx")
        val track = GpxTrackFile.create(file, name = "walk-20261129-170000")
        assertEquals(WalkSummary(file, points = 0, durationMillis = 0, sizeBytes = file.length()), walks.summaries().single())

        track.add(point(0))
        track.add(point(1))
        track.add(point(125))
        // Still recording: the file has no closing tags yet.
        assertEquals(3, walks.summaries().single().points)

        track.close()
        val summary = walks.summaries().single()
        assertEquals(3, summary.points)
        assertEquals(125_000L, summary.durationMillis)
        assertEquals(file.length(), summary.sizeBytes)
    }

    @Test
    fun `lists the newest walk first`() {
        GpxTrackFile.create(walks.dir.resolve("walk-20261129-160000.gpx"), name = "a").close()
        GpxTrackFile.create(walks.dir.resolve("walk-20261129-170000.gpx"), name = "b").close()

        assertEquals(
            listOf("walk-20261129-170000.gpx", "walk-20261129-160000.gpx"),
            walks.summaries().map { it.file.name },
        )
    }
}

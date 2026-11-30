package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Replays the first real walk, recorded on a Samsung S24 on 30 November 2026: west along Nordau,
 * south down Dizengoff, west along Ben Gurion, two minutes waiting at the corner of Ben Yehuda,
 * a little way north up Ben Yehuda and west along Lassalle to Ulpan Gordon. The fixes are a
 * median 6 m from the middle of the street, and a plain nearest-street match flips to the cross
 * street at every junction.
 *
 * The track is trimmed so it doesn't show where the walk began. The street shapes are the ones
 * from streets.geojson near the walk.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirstWalkTest {

    @Test
    fun `finds each street walked with no other streets in between`() {
        val detector = StreetDetector(TestWalks.streetsAroundFirstWalk())

        val streets = TestWalks.firstWalk().mapNotNull { detector.update(it)?.nameEn }

        assertEquals(
            listOf("Nordau Avenue", "Dizengoff", "Sderot David Ben Gurion", "Ben Yehuda", "Lassalle"),
            streets.dedupe(),
        )
    }

    private fun List<String>.dedupe() = filterIndexed { i, name -> i == 0 || name != this[i - 1] }
}

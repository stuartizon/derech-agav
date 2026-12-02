package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Replays the second real walk, recorded on 1 December 2026 with street detection running in the
 * app, which named every street on time. It zigzags through six short side streets to Dizengoff,
 * turns into Ben Gurion and waits to cross there, stops twice on Ben Gurion (once for six minutes),
 * and crosses HaYarkon to Eliezer Peri and the promenade. A plain nearest-street match flips to
 * the cross street at Dizengoff, Emile Zola and HaYarkon.
 *
 * The track is trimmed so it doesn't show where the walk began. The street shapes are the ones
 * from streets.geojson near the walk.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class SecondWalkTest {

    @Test
    fun `finds each street walked with no other streets in between`() {
        val detector = StreetDetector(TestWalks.streetsAroundSecondWalk())

        val streets = TestWalks.secondWalk().mapNotNull { detector.update(it)?.nameEn }

        assertEquals(
            listOf(
                "Manger",
                "Rachel",
                "Masada",
                "Hulda",
                "Gush Halav",
                "Yodfat",
                "Dizengoff",
                "Sderot David Ben Gurion",
                "Eliezer Peri",
                "Shlomo (Cheech) Lahat Promenade",
            ),
            streets.dedupe(),
        )
    }

    private fun List<String>.dedupe() = filterIndexed { i, name -> i == 0 || name != this[i - 1] }
}

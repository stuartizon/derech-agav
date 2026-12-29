package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.cos

/**
 * Hand-made streets on a grid in metres: Main runs east to west along y = 0 and Cross runs north
 * to south along x = 0, meeting at a junction at the origin.
 */
class StreetDetectorTest {

    private val main = street("Main", -500.0 to 0.0, 500.0 to 0.0)
    private val cross = street("Cross", 0.0 to -500.0, 0.0 to 500.0)
    private val detector = StreetDetector(listOf(main, cross))

    @Test
    fun `knows no street before the first fix`() {
        assertNull(detector.current)
    }

    @Test
    fun `a street becomes current after walking about 10 m along it`() {
        val streets = walkEast(from = -200, to = -150, y = 3.0)

        assertNull(streets.first())
        assertEquals(main, streets.last())
        assertNear(10, streets.indexOfFirst { it != null }, 3)
    }

    @Test
    fun `walking straight over a junction doesn't switch to the cross street`() {
        val streets = walkEast(from = -100, to = 100, y = 3.0)

        assertEquals(listOf(main), streets.filterNotNull().distinct())
    }

    @Test
    fun `turning into the cross street switches after about 10 m`() {
        walkEast(from = -100, to = 0, y = 2.0)

        val streets = walkNorth(from = 0, to = 60, x = 2.0)

        assertEquals(cross, streets.last())
        assertNear(10, streets.indexOfFirst { it == cross }, 3)
    }

    @Test
    fun `standing still at a corner keeps the street`() {
        walkEast(from = -100, to = 0, y = 2.0)

        // Waiting to cross, closer to Cross than to Main, with the fix drifting a little.
        repeat(120) { second ->
            detector.update(fix(x = 1.0 + second % 3, y = 6.0 + second % 2, speed = 0f, bearing = null))
        }

        assertEquals(main, detector.current)
    }

    @Test
    fun `a jump to another street switches, though the phone says it's standing still`() {
        walkEast(from = -300, to = -200, y = 2.0)

        // As a fake GPS app moves you, or GPS coming back after a bus ride.
        repeat(5) { detector.update(fix(x = 2.0, y = 200.0, speed = 0f, bearing = 0f)) }

        assertEquals(cross, detector.current)
    }

    @Test
    fun `a jump while standing still goes by the nearest street, not the direction`() {
        walkNorth(from = -300, to = -200, x = 2.0)

        // Nearer Main, with a bearing along Cross that means nothing without walking.
        repeat(5) { detector.update(fix(x = 10.0, y = 2.0, speed = 0f, bearing = 0f)) }

        assertEquals(main, detector.current)
    }

    @Test
    fun `GPS drifting while you stand still doesn't count as a jump`() {
        walkEast(from = -100, to = 0, y = 2.0)

        repeat(60) { second ->
            detector.update(fix(x = 2.0, y = if (second % 2 == 0) 5.0 else 45.0, speed = 0f, bearing = null))
        }

        assertEquals(main, detector.current)
    }

    @Test
    fun `fixes with poor accuracy keep the last street`() {
        walkEast(from = -100, to = 0, y = 2.0)

        val streets = walkNorth(from = 0, to = 100, x = 2.0, accuracy = 40f)

        assertEquals(listOf(main), streets.distinct())
    }

    @Test
    fun `fixes far from any street keep the last street`() {
        walkEast(from = -200, to = -150, y = 2.0)

        // Off into a park, away from both streets.
        val streets = walkNorth(from = 0, to = 100, x = -150.0)

        assertEquals(listOf(main), streets.distinct())
    }

    @Test
    fun `fixes without speed or bearing still find the street`() {
        val streets = (-200..-150).map { x -> detector.update(fix(x.toDouble(), 3.0, speed = null, bearing = null)) }

        assertEquals(main, streets.last())
    }

    @Test
    fun `knows no streets nearby before the first fix`() {
        assertEquals(emptyList<Street>(), detector.nearby)
    }

    @Test
    fun `mid-block, the only street nearby is the one you're on`() {
        walkEast(from = -200, to = -190, y = 3.0)

        assertEquals(listOf(main), detector.nearby)
    }

    @Test
    fun `at a junction, the streets nearby are both, the likeliest first`() {
        walkEast(from = -30, to = -5, y = 3.0)

        assertEquals(listOf(main, cross), detector.nearby)
    }

    @Test
    fun `a fix with poor accuracy keeps the streets nearby as they were`() {
        walkEast(from = -30, to = -5, y = 3.0)

        detector.update(fix(x = -200.0, y = 3.0, bearing = 90f, accuracy = 40f))

        assertEquals(listOf(main, cross), detector.nearby)
    }

    @Test
    fun `a rough fix, as indoors, lists no streets, as it could be near too many`() {
        // 20 m from Cross and 40 m from Main, but only good to 60 m.
        detector.update(fix(x = -20.0, y = 40.0, bearing = null, speed = null, accuracy = 60f))

        assertEquals(emptyList<Street>(), detector.nearby)
    }

    @Test
    fun `rough fixes never make a street current`() {
        val streets = walkEast(from = -200, to = -100, y = 3.0, accuracy = 40f)

        assertEquals(listOf<Street?>(null), streets.distinct())
    }

    private fun walkEast(from: Int, to: Int, y: Double, accuracy: Float = 5f) =
        (from..to).map { x -> detector.update(fix(x.toDouble(), y, bearing = 90f, accuracy = accuracy)) }

    private fun walkNorth(from: Int, to: Int, x: Double, accuracy: Float = 5f) =
        (from..to).map { y -> detector.update(fix(x, y.toDouble(), bearing = 0f, accuracy = accuracy)) }

    private companion object {
        const val LATITUDE = 32.08
        const val LONGITUDE = 34.78
        const val METRES_PER_DEGREE = 111_320.0

        fun point(x: Double, y: Double) = LatLon(
            latitude = LATITUDE + y / METRES_PER_DEGREE,
            longitude = LONGITUDE + x / (METRES_PER_DEGREE * cos(Math.toRadians(LATITUDE))),
        )

        fun street(name: String, vararg points: Pair<Double, Double>) =
            Street(name = name, nameEn = name, lines = listOf(points.map { (x, y) -> point(x, y) }))

        /** A fix [x] metres east and [y] metres north of the junction, walking at 1.4 m/s. */
        fun fix(x: Double, y: Double, bearing: Float?, speed: Float? = 1.4f, accuracy: Float = 5f): Fix {
            val at = point(x, y)
            return Fix(at.latitude, at.longitude, accuracy = accuracy, speed = speed, bearing = bearing)
        }
    }
}

private fun assertNear(expected: Int, actual: Int, tolerance: Int) =
    assertTrue("Expected $expected ± $tolerance but was $actual", actual in expected - tolerance..expected + tolerance)

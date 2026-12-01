package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import kotlin.math.cos

/**
 * Hand-made streets on a grid in metres: Main runs east to west along y = 0 and Cross runs north
 * to south along x = 0, meeting at a junction at the origin.
 */
class NearestStreetTest {

    private val main = street("Main", -500.0 to 0.0, 500.0 to 0.0)
    private val cross = street("Cross", 0.0 to -500.0, 0.0 to 500.0)
    private val nearest = NearestStreet(listOf(main, cross))

    @Test
    fun `finds the street a point is on`() {
        assertEquals(main, nearest.to(point(200.0, 3.0), within = 20.0))
    }

    @Test
    fun `near a junction, finds the nearer street`() {
        assertEquals(cross, nearest.to(point(4.0, 10.0), within = 20.0))
    }

    @Test
    fun `finds nothing further away than it's asked to look`() {
        assertNull(nearest.to(point(200.0, 30.0), within = 20.0))
    }

    @Test
    fun `skips streets that don't match`() {
        assertEquals(main, nearest.to(point(4.0, 10.0), within = 20.0) { it == main })
    }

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
    }
}

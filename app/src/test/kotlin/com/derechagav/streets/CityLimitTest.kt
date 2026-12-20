package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CityLimitTest {

    /** A city about 1.1 km square, with a park about 110 m square in its middle that isn't part of it. */
    private val city = CityLimit(
        listOf(
            listOf(
                listOf(LatLon(32.07, 34.77), LatLon(32.07, 34.78), LatLon(32.08, 34.78), LatLon(32.08, 34.77), LatLon(32.07, 34.77)),
                listOf(LatLon(32.0745, 34.7745), LatLon(32.0745, 34.7755), LatLon(32.0755, 34.7755), LatLon(32.0755, 34.7745), LatLon(32.0745, 34.7745)),
            ),
        ),
    )

    @Test
    fun `nowhere inside the city is outside it`() {
        assertEquals(0.0, city.metresOutside(LatLon(32.072, 34.772)), 0.0)
        assertEquals(0.0, city.metresOutside(LatLon(32.079, 34.779)), 0.0)
    }

    @Test
    fun `says how far outside the city a place is`() {
        // 0.001 degrees of latitude is about 111 m.
        assertEquals(111.0, city.metresOutside(LatLon(32.081, 34.775)), 1.0)
        // 0.001 degrees of longitude, this far north, is about 94 m.
        assertEquals(94.0, city.metresOutside(LatLon(32.075, 34.769)), 1.0)
    }

    @Test
    fun `a hole in the city is outside it`() {
        assertEquals(47.0, city.metresOutside(LatLon(32.075, 34.775)), 1.0)
    }

    @Test
    fun `a city in pieces has each piece inside`() {
        val pieces = CityLimit(
            listOf(
                listOf(listOf(LatLon(32.0, 34.7), LatLon(32.0, 34.71), LatLon(32.01, 34.71), LatLon(32.0, 34.7))),
                listOf(listOf(LatLon(32.1, 34.8), LatLon(32.1, 34.81), LatLon(32.11, 34.81), LatLon(32.1, 34.8))),
            ),
        )

        assertEquals(0.0, pieces.metresOutside(LatLon(32.103, 34.808)), 0.0)
        assertTrue(pieces.metresOutside(LatLon(32.05, 34.75)) > 1000)
    }

    @Test
    fun `you're outside once even the edge of where GPS might put you is past the city limit`() {
        // About 111 m out.
        val near = LatLon(32.081, 34.775)

        assertTrue(city.isOutside(near, accuracy = 50f))
        assertFalse(city.isOutside(near, accuracy = 150f))
        assertTrue(city.isOutside(near, accuracy = null))
        assertFalse(city.isOutside(LatLon(32.075, 34.772), accuracy = 5f))
    }
}

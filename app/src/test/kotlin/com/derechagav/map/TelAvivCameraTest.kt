package com.derechagav.map

import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.PI
import kotlin.math.atan
import kotlin.math.exp
import kotlin.math.ln
import kotlin.math.pow
import kotlin.math.tan

class TelAvivCameraTest {

    private val phone = 411f to 891f
    private val landscapePhone = 891f to 411f
    private val tablet = 800f to 1280f

    @Test
    fun `at its widest the map shows no more than the map file covers`() {
        for ((width, height) in listOf(phone, landscapePhone, tablet)) {
            val limits = TelAvivCamera.limitsFor(width, height)
            val area = limits.targetArea
            val corners = listOf(
                area.south to area.west, area.south to area.east,
                area.north to area.west, area.north to area.east,
            )
            for ((lat, lon) in corners) {
                val seen = visibleArea(lat, lon, limits.minZoom, width, height)
                assertTrue("$width×$height at $lat,$lon shows $seen", TelAvivCamera.MAP_FILE_AREA.contains(seen))
            }
        }
    }

    @Test
    fun `a phone can't zoom out much further than the whole city`() {
        val limits = TelAvivCamera.limitsFor(phone.first, phone.second)

        assertTrue("min zoom ${limits.minZoom}", limits.minZoom >= 11.9)
    }

    @Test
    fun `the map opens on Dizengoff Square`() {
        val limits = TelAvivCamera.limitsFor(phone.first, phone.second)

        assertTrue(limits.targetArea.contains(MapArea.point(TelAvivCamera.START_LAT, TelAvivCamera.START_LON)))
        assertTrue(TelAvivCamera.START_ZOOM >= limits.minZoom)
    }

    // Web Mercator as MapLibre draws it: the world is 512 dp wide at zoom 0.
    private fun visibleArea(lat: Double, lon: Double, zoom: Double, width: Float, height: Float): MapArea {
        val world = 512 * 2.0.pow(zoom)
        val x = (lon + 180) / 360 * world
        val y = (1 - ln(tan(PI / 4 + Math.toRadians(lat) / 2)) / PI) / 2 * world
        fun lonAt(x: Double) = x / world * 360 - 180
        fun latAt(y: Double) = Math.toDegrees(2 * atan(exp(PI * (1 - 2 * y / world))) - PI / 2)
        return MapArea(
            west = lonAt(x - width / 2), east = lonAt(x + width / 2),
            south = latAt(y + height / 2), north = latAt(y - height / 2),
        )
    }
}

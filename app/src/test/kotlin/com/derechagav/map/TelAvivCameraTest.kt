package com.derechagav.map

import org.junit.Assert.assertEquals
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

    /** The southern tip of Tel Aviv-Yafo's municipal boundary, from the pipeline. */
    private val TEL_AVIV_SOUTH = 32.0293

    @Test
    fun `the map never shows past the edges of the map file`() {
        for ((width, height) in listOf(phone, landscapePhone, tablet)) {
            val minZoom = TelAvivCamera.minZoomFor(width, height)
            for (zoom in listOf(minZoom, 13.5, TelAvivCamera.MAX_ZOOM)) {
                val area = TelAvivCamera.targetAreaFor(width, height, zoom)
                val corners = listOf(
                    area.south to area.west, area.south to area.east,
                    area.north to area.west, area.north to area.east,
                )
                for ((lat, lon) in corners) {
                    val seen = visibleArea(lat, lon, zoom, width, height)
                    assertTrue("$width×$height at zoom $zoom, $lat,$lon shows $seen", insideMapFile(seen))
                }
            }
        }
    }

    @Test
    fun `zoomed in, the camera can reach the edges of the map file`() {
        val area = TelAvivCamera.targetAreaFor(phone.first, phone.second, TelAvivCamera.MAX_ZOOM)
        val file = TelAvivCamera.MAP_FILE_AREA

        assertEquals(file.north, area.north, 0.002)
        assertEquals(file.south, area.south, 0.002)
        assertEquals(file.west, area.west, 0.002)
        assertEquals(file.east, area.east, 0.002)
    }

    @Test
    fun `moved to the bottom, the south of the city clears the buttons at the bottom of the map`() {
        val (width, height) = phone
        val zoom = TelAvivCamera.minZoomFor(width, height)
        val area = TelAvivCamera.targetAreaFor(width, height, zoom)
        val seen = visibleArea(area.south, area.west, zoom, width, height)

        val belowCity = (mercatorY(seen.south) - mercatorY(TEL_AVIV_SOUTH)) * 512 * 2.0.pow(zoom)
        assertTrue("only $belowCity dp of map below the city", belowCity >= 150)
    }

    @Test
    fun `a phone can't zoom out much further than the whole city`() {
        assertTrue(TelAvivCamera.minZoomFor(phone.first, phone.second) >= 11.9)
    }

    @Test
    fun `the map opens on Dizengoff Square`() {
        val area = TelAvivCamera.targetAreaFor(phone.first, phone.second, TelAvivCamera.START_ZOOM)

        assertTrue(area.contains(MapArea.point(TelAvivCamera.START_LAT, TelAvivCamera.START_LON)))
    }

    private fun insideMapFile(area: MapArea): Boolean {
        val file = TelAvivCamera.MAP_FILE_AREA
        val slack = 1e-9
        return area.west >= file.west - slack && area.east <= file.east + slack &&
            area.south >= file.south - slack && area.north <= file.north + slack
    }

    // Web Mercator as MapLibre draws it, with y running from 0 at the top of the world to 1.
    private fun mercatorY(lat: Double) = (1 - ln(tan(PI / 4 + Math.toRadians(lat) / 2)) / PI) / 2

    // The world is 512 dp wide at zoom 0.
    private fun visibleArea(lat: Double, lon: Double, zoom: Double, width: Float, height: Float): MapArea {
        val world = 512 * 2.0.pow(zoom)
        val x = (lon + 180) / 360 * world
        val y = mercatorY(lat) * world
        fun lonAt(x: Double) = x / world * 360 - 180
        fun latAt(y: Double) = Math.toDegrees(2 * atan(exp(PI * (1 - 2 * y / world))) - PI / 2)
        return MapArea(
            west = lonAt(x - width / 2), east = lonAt(x + width / 2),
            south = latAt(y + height / 2), north = latAt(y - height / 2),
        )
    }
}

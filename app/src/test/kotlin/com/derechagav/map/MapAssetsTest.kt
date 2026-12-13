package com.derechagav.map

import com.derechagav.stories.Stories
import com.derechagav.streets.StreetShapes
import com.derechagav.stories.downloadedRecordings
import org.json.JSONObject
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.RuntimeEnvironment
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class MapAssetsTest {

    private val assets = RuntimeEnvironment.getApplication().assets

    private fun style() = JSONObject(assets.open(MapAssets.STYLE).bufferedReader().readText())

    @Test
    fun `the style is bundled`() {
        assertEquals(8, style().getInt("version"))
    }

    @Test
    fun `the style's map file is bundled`() {
        val url = style().getJSONObject("sources").getJSONObject("tel-aviv").getString("url")

        val path = url.removePrefix("pmtiles://asset://")
        assets.open(path).use { assertTrue(it.read() >= 0) }
    }

    @Test
    fun `the camera knows the area the map file covers`() {
        val header = ByteArray(127)
        assets.open("map/tel-aviv.pmtiles").use { it.read(header) }
        val bytes = java.nio.ByteBuffer.wrap(header).order(java.nio.ByteOrder.LITTLE_ENDIAN)
        // PMTiles v3 header: min lon, min lat, max lon, max lat as degrees × 10⁷ from byte 102.
        fun degrees(offset: Int) = bytes.getInt(offset) / 1e7

        val area = TelAvivCamera.MAP_FILE_AREA
        assertEquals(area.west, degrees(102), 1e-6)
        assertEquals(area.south, degrees(106), 1e-6)
        assertEquals(area.east, degrees(110), 1e-6)
        assertEquals(area.north, degrees(114), 1e-6)
    }

    @Test
    fun `the street shapes are bundled`() {
        val streets = StreetShapes.fromGeoJson(assets.open(MapAssets.STREET_SHAPES).bufferedReader().readText())

        assertTrue(streets.size > 2000)
        assertTrue(streets.any { it.name == "דיזנגוף" })
    }

    @Test
    fun `the street shapes point to the bundled stories`() {
        fun read(path: String) = assets.open(path).bufferedReader().readText()
        val dizengoff = StreetShapes.fromGeoJson(read(MapAssets.STREET_SHAPES)).first { it.name == "דיזנגוף" }
        val recordings = read(MapAssets.RECORDINGS)
        val stories = Stories.fromJson(read(MapAssets.STORIES), recordings, downloadedRecordings(recordings))

        assertEquals("Meir Dizengoff", stories.forStreet(dizengoff)?.person)
    }

    @Test
    fun `a font file is bundled for every font the style uses`() {
        val layers = style().getJSONArray("layers")
        val fonts = (0 until layers.length())
            .mapNotNull { layers.getJSONObject(it).optJSONObject("layout")?.optJSONArray("text-font") }
            .flatMap { fonts -> (0 until fonts.length()).map(fonts::getString) }
            .toSet()

        assertTrue(fonts.isNotEmpty())
        val fontFaces = style().getJSONObject("font-faces")
        for (font in fonts) {
            val path = fontFaces.getString(font).removePrefix("asset://")
            assets.open(path).use { assertTrue("$font has no font file", it.read() >= 0) }
        }
    }

    @Test
    fun `visited streets are drawn over the streets, under their names`() {
        val layers = style().getJSONArray("layers")
        val ids = (0 until layers.length()).map { layers.getJSONObject(it).getString("id") }

        assertEquals(
            listOf("streets", "visited-streets", "street-labels"),
            ids.filter { it in setOf("streets", "visited-streets", "street-labels") },
        )
        assertEquals(ids.indexOf("streets") + 1, ids.indexOf("visited-streets"))
    }
}

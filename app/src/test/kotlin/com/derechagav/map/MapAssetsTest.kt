package com.derechagav.map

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
    fun `glyphs are bundled for every font the style uses`() {
        val layers = style().getJSONArray("layers")
        val fonts = (0 until layers.length())
            .mapNotNull { layers.getJSONObject(it).optJSONObject("layout")?.optJSONArray("text-font") }
            .flatMap { fonts -> (0 until fonts.length()).map(fonts::getString) }
            .toSet()

        assertTrue(fonts.isNotEmpty())
        for (font in fonts) {
            val ranges = assets.list("glyphs/$font").orEmpty().toSet()
            assertTrue("$font has no Latin glyphs", "0-255.pbf" in ranges)
            assertTrue("$font has no Hebrew glyphs", "1280-1535.pbf" in ranges)
        }
    }
}

package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

// Robolectric, for the org.json that Android has built in.
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class StreetShapesTest {

    @Test
    fun `reads each street's ID, names, story and lines from GeoJSON`() {
        val streets = StreetShapes.fromGeoJson(
            """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"id":404,"story":"דיזנגוף, מאיר","name":"דיזנגוף","name_en":"Dizengoff","osm_way_ids":[1,2]},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.77,32.08],[34.78,32.09]],[[34.78,32.09],[34.79,32.1]]]}},
              {"type":"Feature","properties":{"id":1063,"story":null,"name":"1063","name_en":null,"osm_way_ids":[3]},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.8,32.05],[34.81,32.06]]]}}
            ]}
            """,
        )

        assertEquals(listOf(404, 1063), streets.map { it.id })
        assertEquals(listOf("דיזנגוף", "1063"), streets.map { it.name })
        assertEquals("Dizengoff", streets[0].nameEn)
        assertNull(streets[1].nameEn)
        assertEquals("דיזנגוף, מאיר", streets[0].story)
        assertNull(streets[1].story)
        assertEquals(
            listOf(
                listOf(LatLon(32.08, 34.77), LatLon(32.09, 34.78)),
                listOf(LatLon(32.09, 34.78), LatLon(32.1, 34.79)),
            ),
            streets[0].lines,
        )
    }
}

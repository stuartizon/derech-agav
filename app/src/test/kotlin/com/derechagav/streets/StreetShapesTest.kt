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
    fun `reads each street's ID, names and lines from GeoJSON`() {
        val streets = StreetShapes.fromGeoJson(
            """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"id":404,"name":"דיזנגוף","name_en":"Dizengoff","osm_way_ids":[1,2]},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.77,32.08],[34.78,32.09]],[[34.78,32.09],[34.79,32.1]]]}},
              {"type":"Feature","properties":{"id":1063,"name":"1063","name_en":null,"osm_way_ids":[3]},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.8,32.05],[34.81,32.06]]]}}
            ]}
            """,
        )

        assertEquals(listOf(404, 1063), streets.map { it.id })
        assertEquals(listOf("דיזנגוף", "1063"), streets.map { it.name })
        assertEquals("Dizengoff", streets[0].nameEn)
        assertNull(streets[1].nameEn)
        assertEquals(
            listOf(
                listOf(LatLon(32.08, 34.77), LatLon(32.09, 34.78)),
                listOf(LatLon(32.09, 34.78), LatLon(32.1, 34.79)),
            ),
            streets[0].lines,
        )
    }

    @Test
    fun `reads the neighborhoods each street is in, or none from street shapes without them`() {
        val streets = StreetShapes.fromGeoJson(
            """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","properties":{"id":404,"name":"דיזנגוף","name_en":"Dizengoff","neighborhoods":["Lev HaIr","Old North"]},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.77,32.08],[34.78,32.09]]]}},
              {"type":"Feature","properties":{"id":538,"name":"לסל","name_en":"Lassalle"},
               "geometry":{"type":"MultiLineString","coordinates":[[[34.77,32.08],[34.78,32.09]]]}}
            ]}
            """,
        )

        assertEquals(listOf(listOf("Lev HaIr", "Old North"), emptyList()), streets.map { it.neighborhoods })
    }

    @Test
    fun `reads the city limit from GeoJSON`() {
        val city = StreetShapes.cityLimitFromGeoJson(
            """
            {"type":"FeatureCollection","features":[],
             "city":{"type":"Polygon","coordinates":[[[34.77,32.07],[34.78,32.07],[34.78,32.08],[34.77,32.07]]]}}
            """,
        )

        assertEquals(
            listOf(listOf(listOf(LatLon(32.07, 34.77), LatLon(32.07, 34.78), LatLon(32.08, 34.78), LatLon(32.07, 34.77)))),
            city?.polygons,
        )
    }

    @Test
    fun `reads a city limit in pieces from GeoJSON`() {
        val city = StreetShapes.cityLimitFromGeoJson(
            """
            {"type":"FeatureCollection","features":[],
             "city":{"type":"MultiPolygon","coordinates":[
               [[[34.7,32.0],[34.71,32.0],[34.71,32.01],[34.7,32.0]]],
               [[[34.8,32.1],[34.81,32.1],[34.81,32.11],[34.8,32.1]]]]}}
            """,
        )

        assertEquals(2, city?.polygons?.size)
    }

    @Test
    fun `street shapes from before the city limit was added have none`() {
        assertNull(StreetShapes.cityLimitFromGeoJson("""{"type":"FeatureCollection","features":[]}"""))
    }
}

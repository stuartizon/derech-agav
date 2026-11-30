package com.derechagav.streets

import org.junit.Assert.assertEquals
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/**
 * Replays the first real walk, recorded on a Samsung S24 on 30 November 2026: west along Nordau,
 * south down Dizengoff, west along Ben Gurion, two minutes waiting at the corner of Ben Yehuda,
 * a little way north up Ben Yehuda and west along Lassalle to Ulpan Gordon. The fixes are a
 * median 6 m from the middle of the street, and a plain nearest-street match flips to the cross
 * street at every junction.
 *
 * The track is trimmed so it doesn't show where the walk began. The street shapes are the ones
 * from streets.geojson near the walk.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [34])
class FirstWalkTest {

    @Test
    fun `finds each street walked with no other streets in between`() {
        val detector = StreetDetector(StreetShapes.fromGeoJson(resource("around-first-walk.geojson")))

        val streets = readGpx(resource("first-walk.gpx")).mapNotNull { detector.update(it)?.nameEn }

        assertEquals(
            listOf("Nordau Avenue", "Dizengoff", "Sderot David Ben Gurion", "Ben Yehuda", "Lassalle"),
            streets.dedupe(),
        )
    }

    private fun resource(name: String) =
        checkNotNull(javaClass.getResource("/streets/$name")) { "No test resource $name" }.readText()

    private fun List<String>.dedupe() = filterIndexed { i, name -> i == 0 || name != this[i - 1] }

    /** The fixes in a GPX file from the walk recorder (ADR 0021). */
    private fun readGpx(gpx: String): List<Fix> {
        val factory = DocumentBuilderFactory.newInstance().apply { isNamespaceAware = true }
        val document = factory.newDocumentBuilder().parse(gpx.byteInputStream())
        val points = document.getElementsByTagNameNS("*", "trkpt")
        return (0 until points.length).map { i ->
            val point = points.item(i) as Element
            fun extension(name: String) =
                point.getElementsByTagNameNS(WALK_NAMESPACE, name).item(0)?.textContent?.toFloat()
            Fix(
                latitude = point.getAttribute("lat").toDouble(),
                longitude = point.getAttribute("lon").toDouble(),
                accuracy = extension("accuracy"),
                speed = extension("speed"),
                bearing = extension("bearing"),
            )
        }
    }

    private companion object {
        const val WALK_NAMESPACE = "urn:derechagav:walk:1"
    }
}

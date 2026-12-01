package com.derechagav.streets

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** Real walks recorded on a phone, and the street shapes around them, from the test resources. */
object TestWalks {

    /** The first real walk, from Nordau to Lassalle. See [FirstWalkTest]. */
    fun firstWalk(): List<Fix> = readGpx(resource("first-walk.gpx"))

    /** The streets from streets.geojson near the first walk. Reading them needs Robolectric's org.json. */
    fun streetsAroundFirstWalk(): List<Street> = StreetShapes.fromGeoJson(resource("around-first-walk.geojson"))

    /** The second real walk, from Manger to the promenade. See [SecondWalkTest]. */
    fun secondWalk(): List<Fix> = readGpx(resource("second-walk.gpx"))

    /** The streets from streets.geojson near the second walk. Reading them needs Robolectric's org.json. */
    fun streetsAroundSecondWalk(): List<Street> = StreetShapes.fromGeoJson(resource("around-second-walk.geojson"))

    private fun resource(name: String) =
        checkNotNull(javaClass.getResource("/streets/$name")) { "No test resource $name" }.readText()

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

    private const val WALK_NAMESPACE = "urn:derechagav:walk:1"
}

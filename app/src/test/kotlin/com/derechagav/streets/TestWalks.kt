package com.derechagav.streets

import org.w3c.dom.Element
import javax.xml.parsers.DocumentBuilderFactory

/** Real walks recorded on a phone, and the street shapes around them, from the test resources. */
object TestWalks {

    /** A stand-in for the city limit: a box around the first walk, which is all inside it. */
    val cityAroundFirstWalk = CityLimit(
        listOf(listOf(listOf(LatLon(32.07, 34.76), LatLon(32.07, 34.80), LatLon(32.10, 34.80), LatLon(32.10, 34.76), LatLon(32.07, 34.76)))),
    )

    /** [seconds] of GPS fixes in Ramat Gan, just east of the city, as if you'd walked out of it. */
    fun inRamatGan(seconds: Int): List<Fix> = List(seconds) { Fix(32.0824, 34.8243, accuracy = 5f, speed = 1.2f, bearing = 90f) }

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

    /** The fixes in a GPX file, with each one's accuracy, speed and bearing as extensions. */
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

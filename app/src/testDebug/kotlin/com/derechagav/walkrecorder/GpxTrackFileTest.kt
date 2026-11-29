package com.derechagav.walkrecorder

import java.io.File
import java.util.Locale
import javax.xml.parsers.DocumentBuilderFactory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.w3c.dom.Element

class GpxTrackFileTest {

    @get:Rule
    val folder = TemporaryFolder()

    private val gpx = "http://www.topografix.com/GPX/1/1"

    private val dizengoffSquare = TrackPoint(
        timeMillis = 1_795_964_400_250, // 2026-11-29T15:00:00.250Z
        latitude = 32.0779581,
        longitude = 34.7741264,
        altitude = 21.5,
        accuracy = 4.2f,
        speed = 1.35f,
        bearing = 271.5f,
    )

    private fun parse(file: File): Element =
        DocumentBuilderFactory.newInstance()
            .apply { isNamespaceAware = true }
            .newDocumentBuilder()
            .parse(file)
            .documentElement

    private fun Element.child(name: String, namespace: String = gpx): Element? =
        getElementsByTagNameNS(namespace, name).item(0) as Element?

    private fun Element.trackPoints(): List<Element> {
        val points = getElementsByTagNameNS(gpx, "trkpt")
        return (0 until points.length).map { points.item(it) as Element }
    }

    @Test
    fun `a finished track is a GPX 1_1 file with a point for each fix`() {
        val file = folder.root.resolve("walk.gpx")

        GpxTrackFile.create(file, name = "walk-20261129-170000").use { track ->
            track.add(dizengoffSquare)
            track.add(dizengoffSquare.copy(timeMillis = dizengoffSquare.timeMillis + 1_000, latitude = 32.0780000))
        }

        val root = parse(file)
        assertEquals("gpx", root.localName)
        assertEquals(gpx, root.namespaceURI)
        assertEquals("1.1", root.getAttribute("version"))
        assertEquals("walk-20261129-170000", root.child("name")!!.textContent)

        val points = root.trackPoints()
        assertEquals(2, points.size)
        val first = points[0]
        assertEquals("32.0779581", first.getAttribute("lat"))
        assertEquals("34.7741264", first.getAttribute("lon"))
        assertEquals("21.5", first.child("ele")!!.textContent)
        assertEquals("2026-11-29T15:00:00.250Z", first.child("time")!!.textContent)
        assertEquals("4.2", first.child("accuracy", GpxTrackFile.EXTENSIONS_NAMESPACE)!!.textContent)
        assertEquals("1.35", first.child("speed", GpxTrackFile.EXTENSIONS_NAMESPACE)!!.textContent)
        assertEquals("271.5", first.child("bearing", GpxTrackFile.EXTENSIONS_NAMESPACE)!!.textContent)
        assertEquals("32.0780000", points[1].getAttribute("lat"))
        assertEquals("2026-11-29T15:00:01.250Z", points[1].child("time")!!.textContent)
    }

    @Test
    fun `leaves out what a fix doesn't have`() {
        val file = folder.root.resolve("walk.gpx")

        GpxTrackFile.create(file, name = "walk").use { track ->
            track.add(dizengoffSquare.copy(altitude = null, accuracy = null, speed = null, bearing = null))
        }

        val point = parse(file).trackPoints().single()
        assertEquals(null, point.child("ele"))
        assertEquals(null, point.child("extensions"))
        assertEquals("2026-11-29T15:00:00.250Z", point.child("time")!!.textContent)
    }

    @Test
    fun `writes numbers with a decimal point whatever the phone's language`() {
        val file = folder.root.resolve("walk.gpx")
        val original = Locale.getDefault()
        Locale.setDefault(Locale.GERMANY)
        try {
            GpxTrackFile.create(file, name = "walk").use { it.add(dizengoffSquare) }
        } finally {
            Locale.setDefault(original)
        }

        val point = parse(file).trackPoints().single()
        assertEquals("32.0779581", point.getAttribute("lat"))
        assertEquals("4.2", point.child("accuracy", GpxTrackFile.EXTENSIONS_NAMESPACE)!!.textContent)
    }

    @Test
    fun `each fix is on disk as soon as it's added, so a crash loses at most the last one`() {
        val file = folder.root.resolve("walk.gpx")

        val track = GpxTrackFile.create(file, name = "walk")
        track.add(dizengoffSquare)

        assertTrue(file.readText().contains("""<trkpt lat="32.0779581" lon="34.7741264">"""))
        track.close()
    }
}

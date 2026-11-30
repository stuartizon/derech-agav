package com.derechagav.walkrecorder

import java.io.Closeable
import java.io.File
import java.io.Writer
import java.time.Instant
import java.time.format.DateTimeFormatter
import java.util.Locale

/** One GPS fix. Altitude is in metres, accuracy in metres, speed in m/s and bearing in degrees. */
data class TrackPoint(
    val timeMillis: Long,
    val latitude: Double,
    val longitude: Double,
    val altitude: Double? = null,
    val accuracy: Float? = null,
    val speed: Float? = null,
    val bearing: Float? = null,
)

/**
 * A walk written as a GPX 1.1 track (ADR 0021). Each point is flushed to disk as it's added, so
 * a crash loses at most the last fix and leaves a file that only lacks its closing tags.
 */
class GpxTrackFile private constructor(private val out: Writer) : Closeable {

    fun add(point: TrackPoint) {
        out.write("""      <trkpt lat="${point.latitude.format(7)}" lon="${point.longitude.format(7)}">""")
        point.altitude?.let { out.write("<ele>${it.format(1)}</ele>") }
        out.write("<time>${DateTimeFormatter.ISO_INSTANT.format(Instant.ofEpochMilli(point.timeMillis))}</time>")
        val extensions = listOfNotNull(
            point.accuracy?.let { "accuracy" to it },
            point.speed?.let { "speed" to it },
            point.bearing?.let { "bearing" to it },
        )
        if (extensions.isNotEmpty()) {
            out.write("<extensions>")
            extensions.forEach { (name, value) -> out.write("<walk:$name>$value</walk:$name>") }
            out.write("</extensions>")
        }
        out.write("</trkpt>\n")
        out.flush()
    }

    override fun close() {
        out.write("    </trkseg>\n  </trk>\n</gpx>\n")
        out.close()
    }

    companion object {
        /** The namespace of the accuracy, speed and bearing that GPX itself has no elements for. */
        const val EXTENSIONS_NAMESPACE = "urn:derechagav:walk:1"

        /** Starts a new track in [file], replacing anything already there. */
        fun create(file: File, name: String): GpxTrackFile {
            file.parentFile?.mkdirs()
            val out = file.bufferedWriter()
            out.write(
                """
                |<?xml version="1.0" encoding="UTF-8"?>
                |<gpx version="1.1" creator="Derech Agav walk recorder" xmlns="http://www.topografix.com/GPX/1/1" xmlns:walk="$EXTENSIONS_NAMESPACE">
                |  <metadata><name>${name.escapeXml()}</name></metadata>
                |  <trk>
                |    <name>${name.escapeXml()}</name>
                |    <trkseg>
                |
                """.trimMargin(),
            )
            out.flush()
            return GpxTrackFile(out)
        }

        // Locale.ROOT, so a phone set to, say, German doesn't write 32,07 with a comma.
        private fun Double.format(decimals: Int) = String.format(Locale.ROOT, "%.${decimals}f", this)

        private fun String.escapeXml() =
            replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
    }
}

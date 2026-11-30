package com.derechagav.walkrecorder

import android.content.Context
import java.io.File
import java.time.Instant
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

/**
 * The recorded walks, as GPX files in the app's private storage. They stay on the phone until
 * someone shares one (ADR 0015), and go when the app is uninstalled or its storage cleared.
 */
class Walks(context: Context) {
    val dir: File = context.filesDir.resolve("walks")

    /** The saved walks, newest first. */
    fun list(): List<File> =
        dir.listFiles { file -> file.extension == "gpx" }.orEmpty().sortedByDescending { it.name }

    /** The saved walks, newest first, each summed up from its file as it is now, even mid-recording. */
    fun summaries(): List<WalkSummary> = list().map(::summarise)

    private fun summarise(file: File): WalkSummary {
        var points = 0
        var first: Long? = null
        var last: Long? = null
        // GpxTrackFile writes one point per line, so this needn't parse the XML.
        file.forEachLine { line ->
            if (line.trimStart().startsWith("<trkpt ")) {
                points++
                val time = TIME.find(line)?.groupValues?.get(1)?.let { Instant.parse(it).toEpochMilli() }
                if (time != null) {
                    if (first == null) first = time
                    last = time
                }
            }
        }
        val start = first
        val end = last
        val duration = if (start != null && end != null) end - start else 0L
        return WalkSummary(file, points, duration, file.length())
    }

    /** A file for a walk that starts now, named by its local start time, such as walk-20261129-170000.gpx. */
    fun newWalk(now: Date = Date()): File {
        val name = "walk-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(now)
        return generateSequence(0) { it + 1 }
            .map { dir.resolve(if (it == 0) "$name.gpx" else "$name-$it.gpx") }
            .first { !it.exists() }
    }

    private companion object {
        val TIME = Regex("<time>([^<]+)</time>")
    }
}

/** What the walk list shows about a walk. A data class, so the list redraws when any of it changes. */
data class WalkSummary(val file: File, val points: Int, val durationMillis: Long, val sizeBytes: Long)

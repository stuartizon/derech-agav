package com.derechagav.walkrecorder

import android.content.Context
import java.io.File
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

    /** A file for a walk that starts now, named by its local start time, such as walk-20261129-170000.gpx. */
    fun newWalk(now: Date = Date()): File {
        val name = "walk-" + SimpleDateFormat("yyyyMMdd-HHmmss", Locale.ROOT).format(now)
        return generateSequence(0) { it + 1 }
            .map { dir.resolve(if (it == 0) "$name.gpx" else "$name-$it.gpx") }
            .first { !it.exists() }
    }
}

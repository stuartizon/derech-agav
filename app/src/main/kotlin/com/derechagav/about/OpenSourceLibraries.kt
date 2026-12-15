package com.derechagav.about

import android.content.Context
import com.derechagav.R
import org.json.JSONObject

/** An open-source library the app ships with, at its [version], under its [licenses]. */
data class OpenSourceLibrary(val name: String, val version: String?, val licenses: List<License>)

/** A license's [name] and its full [text]. */
data class License(val name: String, val text: String)

/**
 * The libraries the app ships with, sorted by name, from the list the build makes of the app's
 * dependencies and their licenses.
 */
fun Context.openSourceLibraries(): List<OpenSourceLibrary> =
    openSourceLibraries(resources.openRawResource(R.raw.aboutlibraries).bufferedReader().use { it.readText() })

/** The libraries in [json], in the format the build writes them. */
fun openSourceLibraries(json: String): List<OpenSourceLibrary> {
    val root = JSONObject(json)
    val licenses = root.getJSONObject("licenses")
    val libraries = root.getJSONArray("libraries")
    return (0 until libraries.length())
        .map { libraries.getJSONObject(it) }
        .map { library ->
            val ids = library.getJSONArray("licenses")
            OpenSourceLibrary(
                name = library.getString("name"),
                version = library.optString("artifactVersion").ifEmpty { null },
                // A license known only by its name, with no text, is left out: the library's own
                // license, which aboutlibraries/ adds, says the same with its copyright filled in.
                licenses = (0 until ids.length())
                    .mapNotNull { licenses.optJSONObject(ids.getString(it)) }
                    .map { License(name = it.getString("name"), text = it.optString("content")) }
                    .filter { it.text.isNotBlank() },
            )
        }
        .sortedBy { it.name.lowercase() }
}

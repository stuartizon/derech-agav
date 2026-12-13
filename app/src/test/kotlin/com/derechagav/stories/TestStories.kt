package com.derechagav.stories

import org.json.JSONObject
import java.io.File
import java.nio.file.Files

/**
 * A story for tests, with a stand-in recording [seconds] long, by default as long as reading
 * the text at 15 characters a second, a normal speaking pace.
 */
fun recordedStory(entry: String, person: String, text: String, seconds: Float = text.length / 15f) =
    Story(entry, person, text, Recording("file:///recordings/$entry.mp3", seconds))

/**
 * The stories in a stand-in [guide], each with a stand-in recording, downloaded, read at 15
 * characters a second.
 */
fun recordedStories(guide: String): Stories {
    val entries = JSONObject(guide).getJSONArray("entries")
    val recordings = JSONObject()
    for (i in 0 until entries.length()) {
        val entry = entries.getJSONObject(i)
        recordings.put(
            entry.getString("he_name"),
            JSONObject().put("sha256", "$i").put("seconds", entry.getString("text").length / 15.0),
        )
    }
    val json = JSONObject().put("recordings", recordings).toString()
    return Stories.fromJson(guide, json, downloadedRecordings(json))
}

/** A folder with an empty stand-in file for each of the [recordings], as if downloaded. */
fun downloadedRecordings(recordings: String): File {
    val dir = Files.createTempDirectory("recordings").toFile().apply { deleteOnExit() }
    val recorded = JSONObject(recordings).getJSONObject("recordings")
    for (name in recorded.keys()) {
        File(dir, "${recorded.getJSONObject(name).getString("sha256")}.mp3").apply { createNewFile(); deleteOnExit() }
    }
    return dir
}

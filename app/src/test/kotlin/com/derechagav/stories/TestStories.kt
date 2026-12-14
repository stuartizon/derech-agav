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
 * The stories in a stand-in stories file, [json], each with a stand-in recording, downloaded,
 * read at 15 characters a second.
 */
fun recordedStories(json: String): Stories {
    val stories = JSONObject(json).getJSONArray("stories")
    for (i in 0 until stories.length()) {
        val story = stories.getJSONObject(i)
        story.put(
            "recording",
            JSONObject().put("url", "https://example.com/$i.mp3").put("sha256", "$i")
                .put("seconds", story.getString("text").length / 15.0),
        )
    }
    val recorded = JSONObject().put("stories", stories).toString()
    return Stories.fromJson(recorded, downloadedRecordings(recorded))
}

/** A folder with an empty stand-in file for each recording in a stories file, as if downloaded. */
fun downloadedRecordings(stories: String): File {
    val dir = Files.createTempDirectory("recordings").toFile().apply { deleteOnExit() }
    val list = JSONObject(stories).getJSONArray("stories")
    for (i in 0 until list.length()) {
        val sha256 = list.getJSONObject(i).getJSONObject("recording").getString("sha256")
        File(dir, "$sha256.mp3").apply { createNewFile(); deleteOnExit() }
    }
    return dir
}

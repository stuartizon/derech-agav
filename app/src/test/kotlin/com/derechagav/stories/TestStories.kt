package com.derechagav.stories

import android.net.Uri
import androidx.compose.ui.graphics.Color
import org.json.JSONArray
import org.json.JSONObject
import java.io.File
import java.nio.file.Files

/**
 * A story for tests, with a stand-in recording [seconds] long, by default as long as reading
 * the text at 15 characters a second, a normal speaking pace.
 */
fun recordedStory(id: Int, name: String, text: String, seconds: Float = text.length / 15f, sortName: String = name) =
    Story(id, name, text, Recording("file:///recordings/$id.mp3", seconds), sortName = sortName, color = Color(0xFF1F4E86))

/**
 * The stories in a stand-in stories file, [json], each with a stand-in recording, downloaded,
 * read at 15 characters a second, sorted by its name, and all in one group.
 */
fun recordedStories(json: String): Stories {
    val stories = JSONObject(json).getJSONArray("stories")
    for (i in 0 until stories.length()) {
        val story = stories.getJSONObject(i)
        story.put(
            "recording",
            JSONObject().put("sha256", "$i")
                .put("seconds", story.getString("text").length / 15.0),
        )
        story.put("sort_name", story.getString("name")).put("subgroup", "founders")
    }
    val group = JSONObject().put("name", "Zionists").put("color", "#1F4E86").put("image", "fed")
        .put("subgroups", JSONArray().put(JSONObject().put("id", "founders").put("name", "Founders")))
    val recorded = JSONObject().put("groups", JSONArray().put(group)).put("stories", stories).toString()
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

/** The app's image of Meir Dizengoff, as if downloaded. */
fun dizengoffImage(): StoryImage = testImage("dizengoff")

/** One of the app's images, [name].webp in the test images, as if downloaded. */
fun testImage(name: String): StoryImage {
    val file = Files.createTempFile(name, ".webp").toFile().apply { deleteOnExit() }
    StoryImage::class.java.getResourceAsStream("/images/$name.webp")!!.use { input ->
        file.outputStream().use { input.copyTo(it) }
    }
    return StoryImage(uri = Uri.fromFile(file).toString())
}

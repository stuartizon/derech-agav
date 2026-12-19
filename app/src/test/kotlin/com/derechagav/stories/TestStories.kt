package com.derechagav.stories

import android.net.Uri
import org.json.JSONObject
import java.io.File
import java.nio.file.Files

/**
 * A story for tests, with a stand-in recording [seconds] long, by default as long as reading
 * the text at 15 characters a second, a normal speaking pace.
 */
fun recordedStory(id: Int, name: String, text: String, seconds: Float = text.length / 15f) =
    Story(id, name, text, Recording("file:///recordings/$id.mp3", seconds))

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
            JSONObject().put("sha256", "$i")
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

/**
 * Meir Dizengoff's picture, from Wikimedia Commons, cropped as the pipeline crops pictures, as if
 * downloaded.
 */
fun dizengoffPicture(): Picture {
    val file = Files.createTempFile("dizengoff", ".webp").toFile().apply { deleteOnExit() }
    Picture::class.java.getResourceAsStream("/pictures/dizengoff.webp")!!.use { input ->
        file.outputStream().use { input.copyTo(it) }
    }
    return Picture(
        uri = Uri.fromFile(file).toString(),
        credit = Credit(
            author = "Unknown author",
            licence = "Public domain",
            licenceUrl = null,
            source = "https://commons.wikimedia.org/wiki/File:Meir_Dizengoff.jpg",
        ),
    )
}

/**
 * A public-domain picture from Wikimedia Commons, [name].webp in the test pictures, small and
 * cropped as the pipeline crops pictures, as if downloaded.
 */
fun testPicture(name: String): Picture {
    val file = Files.createTempFile(name, ".webp").toFile().apply { deleteOnExit() }
    Picture::class.java.getResourceAsStream("/pictures/$name.webp")!!.use { input ->
        file.outputStream().use { input.copyTo(it) }
    }
    return Picture(
        uri = Uri.fromFile(file).toString(),
        credit = Credit(author = null, licence = "Public domain", licenceUrl = null, source = "https://commons.wikimedia.org/"),
    )
}

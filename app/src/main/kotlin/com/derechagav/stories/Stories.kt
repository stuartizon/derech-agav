package com.derechagav.stories

import android.content.Context
import android.net.Uri
import com.derechagav.streets.Street
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToLong

/**
 * The story of who or what a street is named after, from the street guide: its [id], the
 * entry's Hebrew heading, which is unique and rarely changes, the English [name] of who or what
 * it's about, its English [text] and its [recording].
 */
data class Story(val id: String, val name: String, val text: String, val recording: Recording)

/** A story's recording: the [uri] of its file, downloaded to the phone, and how long it is. */
data class Recording(val uri: String, val seconds: Float) {
    /** How long it is, in milliseconds. */
    val millis: Long get() = (seconds * 1000).roundToLong()
}

/** The stories, by the permanent IDs of the streets that tell them. */
class Stories(private val byStreetId: Map<Int, Story>) {

    /** The story for this [street], or null if it has none. */
    fun forStreet(street: Street): Story? = street.id?.let(byStreetId::get)

    companion object {
        /**
         * Reads the stories from the downloaded [storiesFile] whose recording is downloaded to
         * [recordingsDir], or none until it has downloaded.
         */
        fun read(storiesFile: File, recordingsDir: File): Stories =
            if (storiesFile.exists()) fromJson(storiesFile.readText(), recordingsDir) else Stories(emptyMap())

        /**
         * Reads the stories from the stories file, [json], whose recording is downloaded to
         * [recordingsDir]. A story whose recording isn't on the phone yet is left out, so its
         * streets wait until it is.
         */
        fun fromJson(json: String, recordingsDir: File): Stories {
            val stories = JSONObject(json).getJSONArray("stories")
            val byStreetId = mutableMapOf<Int, Story>()
            for (i in 0 until stories.length()) {
                val story = stories.getJSONObject(i)
                val recording = story.getJSONObject("recording")
                val file = File(recordingsDir, "${recording.getString("sha256")}.mp3")
                if (!file.exists()) continue
                val told = Story(
                    id = story.getString("id"),
                    name = story.getString("name"),
                    text = story.getString("text"),
                    recording = Recording(uri = Uri.fromFile(file).toString(), seconds = recording.getDouble("seconds").toFloat()),
                )
                val streets = story.getJSONArray("streets")
                for (j in 0 until streets.length()) byStreetId[streets.getInt(j)] = told
            }
            return Stories(byStreetId)
        }
    }
}

/**
 * Reads the downloaded stories, those whose recording has downloaded, in the background, first
 * switching to newer ones if they've downloaded. Call it only between walks.
 */
suspend fun loadStories(context: Context): Stories = withContext(Dispatchers.IO) {
    storyDownload(context).switchToNewer()
    Stories.read(storiesFile(context), recordingsDir(context))
}

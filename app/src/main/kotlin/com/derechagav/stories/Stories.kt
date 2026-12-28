package com.derechagav.stories

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import com.derechagav.streets.Street
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToLong

/**
 * The story of who or what a street is named after, from the street guide: its [id], the
 * entry's permanent number, the English [name] of who or what
 * it's about, its English [text], its [recording], its [image], if it has one, the name
 * it's sorted by in My Tel Aviv, [sortName], such as "Dizengoff, Meir", and the [color] of its
 * group there, if the stories file has groups.
 */
data class Story(
    val id: Int,
    val name: String,
    val text: String,
    val recording: Recording,
    val image: StoryImage? = null,
    val sortName: String = name,
    val color: Color? = null,
)

/** A story's recording: the [uri] of its file, downloaded to the phone, and how long it is. */
data class Recording(val uri: String, val seconds: Float) {
    /** How long it is, in milliseconds. */
    val millis: Long get() = (seconds * 1000).roundToLong()
}

/**
 * An image of who or what a story is about: the [uri] of its file, downloaded to the phone, and
 * its [caption], a few words on what it shows, if it has one.
 */
data class StoryImage(val uri: String, val caption: String? = null)

/**
 * The image a story in the stories file lists, or null if it has none. A file an older version of
 * the app downloaded calls it a picture, and is on the phone until the app switches to a newer one.
 */
internal fun JSONObject.imageJson(): JSONObject? = optJSONObject("image") ?: optJSONObject("picture")

/** The stories, by the permanent IDs of the streets that tell them. */
class Stories(private val byStreetId: Map<Int, Story>) {

    /** The story for this [street], or null if it has none. */
    fun forStreet(street: Street): Story? = street.id?.let(::forStreetId)

    /** The story for the street with this permanent [id], or null if it has none. */
    fun forStreetId(id: Int): Story? = byStreetId[id]

    /** How many stories there are. */
    val storyCount: Int get() = byStreetId.values.distinctBy { it.id }.size

    /** How many streets have a story. */
    val streetCount: Int get() = byStreetId.size

    /** The IDs of the streets that tell this [story]. */
    fun streetsOf(story: Story): Set<Int> = byStreetId.filterValues { it.id == story.id }.keys

    companion object {
        /**
         * Reads the stories from the downloaded [storiesFile] whose recording is downloaded to
         * [recordingsDir], with their images, or none until it has downloaded.
         */
        fun read(storiesFile: File, recordingsDir: File): Stories =
            if (storiesFile.exists()) fromJson(storiesFile.readText(), recordingsDir) else Stories(emptyMap())

        /**
         * Reads the stories from the stories file, [json], whose recording is downloaded to
         * [recordingsDir], beside their images. A story whose recording isn't on the phone yet is
         * left out, so its streets wait until it is. One whose image isn't is told without it.
         */
        fun fromJson(json: String, recordingsDir: File): Stories {
            val file = JSONObject(json)
            val colors = colors(file)
            val stories = file.getJSONArray("stories")
            val byStreetId = mutableMapOf<Int, Story>()
            for (i in 0 until stories.length()) {
                val story = stories.getJSONObject(i)
                val recording = story.getJSONObject("recording")
                val audio = File(recordingsDir, "${recording.getString("sha256")}.mp3")
                if (!audio.exists()) continue
                val name = story.getString("name")
                val id = story.getInt("id")
                val told = Story(
                    id = id,
                    name = name,
                    // Older stories files have no sort name.
                    sortName = story.optString("sort_name").ifEmpty { name },
                    text = story.getString("text"),
                    recording = Recording(uri = Uri.fromFile(audio).toString(), seconds = recording.getDouble("seconds").toFloat()),
                    image = story.imageJson()?.let { image(it, recordingsDir) },
                    color = colors[id],
                )
                val streets = story.getJSONArray("streets")
                for (j in 0 until streets.length()) byStreetId[streets.getInt(j)] = told
            }
            return Stories(byStreetId)
        }

        /** The color of each story's group, by the story's ID. Older stories [file]s have no groups. */
        private fun colors(file: JSONObject): Map<Int, Color> = buildMap {
            val groups = file.optJSONArray("groups") ?: return@buildMap
            for (i in 0 until groups.length()) {
                val group = groups.getJSONObject(i)
                val color = Color(group.getString("color").toColorInt())
                val subgroups = group.getJSONArray("subgroups")
                for (j in 0 until subgroups.length()) {
                    val stories = subgroups.getJSONObject(j).getJSONArray("stories")
                    for (k in 0 until stories.length()) put(stories.getInt(k), color)
                }
            }
        }

        /** The [image] a story lists, if it's downloaded to [dir]. */
        private fun image(image: JSONObject, dir: File): StoryImage? {
            val file = File(dir, "${image.getString("key")}.webp")
            if (!file.exists()) return null
            return StoryImage(
                uri = Uri.fromFile(file).toString(),
                caption = image.optStringOrNull("caption"),
            )
        }

        /** The string at [key], or null if it's missing, null or empty. */
        private fun JSONObject.optStringOrNull(key: String): String? =
            if (isNull(key)) null else optString(key).ifEmpty { null }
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

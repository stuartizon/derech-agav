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
 * entry's permanent number, the English [name] of who or what
 * it's about, its English [text], its [recording], its [picture], if it has one, and the name
 * it's sorted by in My Tel Aviv, [sortName], such as "Dizengoff, Meir".
 */
data class Story(
    val id: Int,
    val name: String,
    val text: String,
    val recording: Recording,
    val picture: Picture? = null,
    val sortName: String = name,
)

/** A story's recording: the [uri] of its file, downloaded to the phone, and how long it is. */
data class Recording(val uri: String, val seconds: Float) {
    /** How long it is, in milliseconds. */
    val millis: Long get() = (seconds * 1000).roundToLong()
}

/**
 * A picture of who or what a story is about: the [uri] of its file, downloaded to the phone, its
 * [credit], if it isn't one painted for the app, and its [caption], a few words on what it shows,
 * if it has one.
 */
data class Picture(val uri: String, val credit: Credit? = null, val caption: String? = null)

/** Who a picture is by, if that's known, and its [licence]. */
data class Credit(val author: String?, val licence: String)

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
         * [recordingsDir], with their pictures, or none until it has downloaded.
         */
        fun read(storiesFile: File, recordingsDir: File): Stories =
            if (storiesFile.exists()) fromJson(storiesFile.readText(), recordingsDir) else Stories(emptyMap())

        /**
         * Reads the stories from the stories file, [json], whose recording is downloaded to
         * [recordingsDir], beside their pictures. A story whose recording isn't on the phone yet is
         * left out, so its streets wait until it is. One whose picture isn't is told without it.
         */
        fun fromJson(json: String, recordingsDir: File): Stories {
            val stories = JSONObject(json).getJSONArray("stories")
            val byStreetId = mutableMapOf<Int, Story>()
            for (i in 0 until stories.length()) {
                val story = stories.getJSONObject(i)
                val recording = story.getJSONObject("recording")
                val file = File(recordingsDir, "${recording.getString("sha256")}.mp3")
                if (!file.exists()) continue
                val name = story.getString("name")
                val told = Story(
                    id = story.getInt("id"),
                    name = name,
                    // Older stories files have no sort name.
                    sortName = story.optString("sort_name").ifEmpty { name },
                    text = story.getString("text"),
                    recording = Recording(uri = Uri.fromFile(file).toString(), seconds = recording.getDouble("seconds").toFloat()),
                    picture = story.optJSONObject("picture")?.let { picture(it, recordingsDir) },
                )
                val streets = story.getJSONArray("streets")
                for (j in 0 until streets.length()) byStreetId[streets.getInt(j)] = told
            }
            return Stories(byStreetId)
        }

        /** The [picture] a story lists, if it's downloaded to [dir]. */
        private fun picture(picture: JSONObject, dir: File): Picture? {
            val file = File(dir, "${picture.getString("key")}.webp")
            if (!file.exists()) return null
            return Picture(
                uri = Uri.fromFile(file).toString(),
                credit = picture.optJSONObject("credit")?.let {
                    Credit(author = it.optStringOrNull("author"), licence = it.getString("licence"))
                },
                caption = picture.optStringOrNull("caption"),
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

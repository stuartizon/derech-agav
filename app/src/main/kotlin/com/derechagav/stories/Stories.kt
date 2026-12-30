package com.derechagav.stories

import android.content.Context
import android.net.Uri
import androidx.compose.ui.graphics.Color
import com.derechagav.streets.Street
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import kotlin.math.roundToLong

/**
 * The story of who or what a street is named after, from the street guide: its [id], the
 * entry's permanent number, the English [name] of who or what
 * it's about, its English [text], its [recording], its [image], if it has one, the name
 * it's sorted by in My Tel Aviv, [sortName], such as "Dizengoff, Meir", and the [color] of its
 * group there.
 */
data class Story(
    val id: Int,
    val name: String,
    val text: String,
    val recording: Recording,
    val image: StoryImage? = null,
    val sortName: String,
    val color: Color,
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
 * The stories, by the permanent IDs of the streets that tell them, and the [groups] My Tel Aviv
 * shows them in, in order.
 */
class Stories(private val byStreetId: Map<Int, Story>, val groups: List<StoryGroup> = emptyList()) {

    /** The story for this [street], or null if it has none. */
    fun forStreet(street: Street): Story? = street.id?.let(::forStreetId)

    /** The story for the street with this permanent [id], or null if it has none. */
    fun forStreetId(id: Int): Story? = byStreetId[id]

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
         * left out, so its streets wait until it is. One whose image isn't is told without it. It
         * throws a [JSONException] if the file is in a shape it doesn't know.
         */
        fun fromJson(json: String, recordingsDir: File): Stories {
            val file = JSONObject(json)
            val groups = file.getJSONArray("groups").objects().map(::GroupJson)
            val colors = groups.flatMap { group -> group.subgroups.keys.map { it to group.color } }.toMap()
            val stories = file.getJSONArray("stories")
            val byStreetId = mutableMapOf<Int, Story>()
            val bySubgroup = mutableMapOf<String, List<Story>>()
            for (i in 0 until stories.length()) {
                val story = stories.getJSONObject(i)
                val recording = story.getJSONObject("recording")
                val audio = File(recordingsDir, recordingFileName(recording))
                val subgroup = story.getString("subgroup")
                val told = Story(
                    id = story.getInt("id"),
                    name = story.getString("name"),
                    sortName = story.getString("sort_name"),
                    text = story.getString("text"),
                    recording = Recording(uri = Uri.fromFile(audio).toString(), seconds = recording.getDouble("seconds").toFloat()),
                    image = story.optJSONObject("image")?.let { image(it.getString("key"), recordingsDir, it.optStringOrNull("caption")) },
                    color = colors[subgroup] ?: throw JSONException("No group has the subgroup $subgroup"),
                )
                // Only now, so a story the app can't read is found before its recording downloads.
                if (!audio.exists()) continue
                bySubgroup.merge(subgroup, listOf(told), List<Story>::plus)
                val streets = story.getJSONArray("streets")
                for (j in 0 until streets.length()) byStreetId[streets.getInt(j)] = told
            }
            return Stories(byStreetId, groups.map { it.of(StoryImage(imageUri(it.image, recordingsDir)), bySubgroup) })
        }

        /** The image with this [key], if it's downloaded to [dir]. */
        private fun image(key: String, dir: File, caption: String? = null): StoryImage? {
            return if (imageFile(key, dir).exists()) StoryImage(imageUri(key, dir), caption) else null
        }

        private fun imageFile(key: String, dir: File) = File(dir, "$key.webp")

        private fun imageUri(key: String, dir: File) = Uri.fromFile(imageFile(key, dir)).toString()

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

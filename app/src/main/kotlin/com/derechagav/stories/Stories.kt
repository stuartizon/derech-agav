package com.derechagav.stories

import android.content.Context
import android.net.Uri
import com.derechagav.map.MapAssets
import com.derechagav.streets.Street
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject
import java.io.File

/**
 * The story of the person a street is named after: the street guide's [entry], keyed by its
 * Hebrew name, with its English translation, the [person]'s name and the [text], and its
 * [recording].
 */
data class Story(val entry: String, val person: String, val text: String, val recording: Recording) {
    /** About how many characters of the text are said a second in the recording. */
    val charactersPerSecond: Float get() = text.length / recording.seconds
}

/** A story's recording: the [uri] of its file, downloaded to the phone, and how long it is. */
data class Recording(val uri: String, val seconds: Float)

/** The stories, by the Hebrew name of their street guide entry. */
class Stories(private val byEntry: Map<String, Story>) {

    /** The story the street shapes give for this [street], or null if it has none. */
    fun forStreet(street: Street): Story? = street.story?.let(byEntry::get)

    companion object {
        /**
         * Reads the stories from the [guide]'s English translation
         * (pipeline/processed/street-guide.en.json) that have a recording
         * (pipeline/processed/recordings.json) downloaded to [recordingsDir]. A story whose
         * recording isn't on the phone yet is left out, so its street waits until it is.
         */
        fun fromJson(guide: String, recordings: String, recordingsDir: File): Stories {
            val recorded = JSONObject(recordings).getJSONObject("recordings")
            val entries = JSONObject(guide).getJSONArray("entries")
            val byEntry = (0 until entries.length()).map(entries::getJSONObject).mapNotNull { entry ->
                val name = entry.getString("he_name")
                val recording = recorded.optJSONObject(name) ?: return@mapNotNull null
                val file = File(recordingsDir, "${recording.getString("sha256")}.mp3")
                if (!file.exists()) return@mapNotNull null
                name to Story(
                    entry = name,
                    person = entry.getString("name"),
                    text = openedText(entry),
                    recording = Recording(uri = Uri.fromFile(file).toString(), seconds = recording.getDouble("seconds").toFloat()),
                )
            }.toMap()
            return Stories(byEntry)
        }
    }
}

/**
 * An [entry]'s text, starting with its opening, which says the street and who or what it's named
 * after, in place of the start of the text it replaces.
 */
private fun openedText(entry: JSONObject): String {
    val text = entry.getString("text")
    val opening = entry.optString("opening").ifEmpty { return text }
    val rest = text.removePrefix(entry.optString("replaces")).trimStart()
    return if (rest.isEmpty()) opening else "$opening $rest"
}

/** Reads the bundled stories and the list of their downloaded recordings, in the background. */
suspend fun loadStories(context: Context): Stories = withContext(Dispatchers.Default) {
    val read = { name: String -> context.assets.open(name).bufferedReader().use { it.readText() } }
    Stories.fromJson(read(MapAssets.STORIES), read(MapAssets.RECORDINGS), recordingsDir(context))
}

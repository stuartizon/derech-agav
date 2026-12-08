package com.derechagav.stories

import android.content.Context
import com.derechagav.map.MapAssets
import com.derechagav.streets.Street
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The story of the person a street is named after: the street guide's [entry], keyed by its
 * Hebrew name, with its English translation, the [person]'s name and the [text].
 */
data class Story(val entry: String, val person: String, val text: String)

/** The stories, by the Hebrew name of their street guide entry. */
class Stories(private val byEntry: Map<String, Story>) {

    /** The story the street shapes give for this [street], or null if it has none. */
    fun forStreet(street: Street): Story? = street.story?.let(byEntry::get)

    companion object {
        /** Reads the stories from the [guide]'s English translation (pipeline/processed/street-guide.en.json). */
        fun fromJson(guide: String): Stories {
            val entries = JSONObject(guide).getJSONArray("entries")
            val byEntry = (0 until entries.length()).map(entries::getJSONObject).associate { entry ->
                val name = entry.getString("he_name")
                name to Story(entry = name, person = entry.getString("name"), text = openedText(entry))
            }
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

/** Reads the bundled stories, in the background. */
suspend fun loadStories(context: Context): Stories = withContext(Dispatchers.Default) {
    Stories.fromJson(context.assets.open(MapAssets.STORIES).bufferedReader().use { it.readText() })
}

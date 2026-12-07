package com.derechagav.stories

import android.content.Context
import com.derechagav.map.MapAssets
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONObject

/**
 * The story of the person a street is named after: the street guide's [entry], keyed by its
 * Hebrew name, with its English translation, the [person]'s name and the [text].
 */
data class Story(val entry: String, val person: String, val text: String)

/** The stories, by the Hebrew name of the street, as in the street shapes. */
class Stories(private val byStreet: Map<String, Story>) {

    /** The story for the street with this Hebrew [name], or null if it has none. */
    fun forStreet(name: String): Story? = byStreet[name]

    companion object {
        /**
         * Reads the streets' [matches] to guide entries (pipeline/sources/processed/street-matches.json) and
         * the [guide]'s English translation (pipeline/sources/processed/street-guide.en.json).
         */
        fun fromJson(matches: String, guide: String): Stories {
            val entries = JSONObject(guide).getJSONArray("entries")
            val stories = (0 until entries.length()).map(entries::getJSONObject).associate { entry ->
                val name = entry.getString("he_name")
                name to Story(entry = name, person = entry.getString("name"), text = entry.getString("text"))
            }
            val streets = JSONObject(matches).getJSONArray("streets")
            val byStreet = (0 until streets.length()).map(streets::getJSONObject).mapNotNull { street ->
                if (street.isNull("entry")) return@mapNotNull null
                val story = stories[street.getString("entry")] ?: return@mapNotNull null
                street.getString("street") to story
            }.toMap()
            return Stories(byStreet)
        }
    }
}

/** Reads the bundled stories, in the background. */
suspend fun loadStories(context: Context): Stories = withContext(Dispatchers.Default) {
    fun read(path: String) = context.assets.open(path).bufferedReader().use { it.readText() }
    Stories.fromJson(matches = read(MapAssets.STREET_MATCHES), guide = read(MapAssets.STORIES))
}

package com.derechagav.stories

import androidx.compose.ui.graphics.Color
import androidx.core.graphics.toColorInt
import org.json.JSONArray
import org.json.JSONObject

/** A group in the stories file, which lists its subgroups. Each story names its own subgroup. */
internal class GroupJson(private val json: JSONObject) {

    val color = Color(json.getString("color").toColorInt())

    /** The names of its subgroups by ID, in order. */
    val subgroups: Map<String, String> =
        json.getJSONArray("subgroups").orEmpty().associate { it.getString("id") to it.getString("name") }

    /** The group itself, with the stories on the phone, listed [bySubgroup], by its ID. */
    fun of(bySubgroup: Map<String, List<Story>>): StoryGroup {
        val stories = subgroups.map { (id, name) -> StorySubgroup(name, bySubgroup[id].orEmpty()) }
        val cover = json.getInt("cover")
        return StoryGroup(
            name = json.getString("name"),
            color = color,
            cover = stories.flatMap { it.stories }.find { it.id == cover },
            subgroups = stories,
        )
    }
}

/** The objects in this array, or none if there's no array. */
internal fun JSONArray?.orEmpty(): List<JSONObject> = this?.let { List(length(), ::getJSONObject) } ?: emptyList()

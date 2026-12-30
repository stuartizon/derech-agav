package com.derechagav.walk

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.first
import org.json.JSONArray
import org.json.JSONException
import org.json.JSONObject
import java.io.InputStream
import java.io.OutputStream
import java.time.LocalDate
import java.time.format.DateTimeParseException

/**
 * The walks you've finished, oldest first. No screen shows them yet, but they're saved from now
 * on, as an old walk can't be brought back later. They're kept in a small [file] on the phone,
 * read and written in [scope], and never sent anywhere. Android's own backup carries the file to
 * a new phone.
 */
class PastWalks(file: java.io.File, scope: CoroutineScope) {

    private val store: DataStore<List<PastWalk>> = DataStoreFactory.create(
        serializer = PastWalksFile,
        scope = scope,
        produceFile = { file },
    )

    /** Every walk finished, oldest first. */
    suspend fun all(): List<PastWalk> = store.data.first()

    /** Saves [walk], which has just finished. */
    suspend fun add(walk: PastWalk) {
        store.updateData { it + walk }
    }

    /** Forgets every walk, to start over. */
    suspend fun clear() {
        store.updateData { emptyList() }
    }
}

/**
 * The finished walks as JSON, such as
 * `{"walks": [{"day": "2026-12-29", "minutes": 45, "streets": [404, 1137], "new_stories": [456]}]}`.
 */
private object PastWalksFile : Serializer<List<PastWalk>> {
    override val defaultValue: List<PastWalk> = emptyList()

    override suspend fun readFrom(input: InputStream): List<PastWalk> = try {
        val walks = JSONObject(input.bufferedReader().readText()).getJSONArray("walks")
        (0 until walks.length()).map { i ->
            val walk = walks.getJSONObject(i)
            PastWalk(
                day = LocalDate.parse(walk.getString("day")),
                minutes = walk.getInt("minutes"),
                streets = walk.getJSONArray("streets").ints(),
                newStories = walk.getJSONArray("new_stories").ints(),
            )
        }
    } catch (e: JSONException) {
        throw CorruptionException("The past walks file isn't the JSON it should be", e)
    } catch (e: DateTimeParseException) {
        throw CorruptionException("The past walks file isn't the JSON it should be", e)
    }

    override suspend fun writeTo(t: List<PastWalk>, output: OutputStream) {
        val walks = JSONArray()
        t.forEach { walk ->
            walks.put(
                JSONObject()
                    .put("day", walk.day.toString())
                    .put("minutes", walk.minutes)
                    .put("streets", JSONArray(walk.streets))
                    .put("new_stories", JSONArray(walk.newStories)),
            )
        }
        output.write(JSONObject().put("walks", walks).toString().toByteArray())
    }

    private fun JSONArray.ints(): List<Int> = (0 until length()).map(::getInt)
}

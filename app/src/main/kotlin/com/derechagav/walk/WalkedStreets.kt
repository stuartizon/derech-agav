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
 * The streets you've walked, by their permanent street ID, each with the day you first walked it.
 * They're kept in a small [file] on the phone, read and written in [scope], and never sent
 * anywhere. Android's own backup carries the file to a new phone.
 */
class WalkedStreets(file: java.io.File, scope: CoroutineScope) {

    private val store: DataStore<Map<Int, LocalDate>> = DataStoreFactory.create(
        serializer = WalkedStreetsFile,
        scope = scope,
        produceFile = { file },
    )

    /** Every street walked, by ID, with the day it was first walked. */
    suspend fun all(): Map<Int, LocalDate> = store.data.first()

    /** Notes that the street with this [id] was walked on [day], unless it was walked before. */
    suspend fun add(id: Int, day: LocalDate) {
        store.updateData { walked -> if (id in walked) walked else walked + (id to day) }
    }

    /** Forgets every street walked, to start over. */
    suspend fun clear() {
        store.updateData { emptyMap() }
    }
}

/**
 * The walked streets as JSON, one entry for each street with its ID and the day it was first
 * walked, such as `{"streets": [{"id": 404, "first_walked": "2026-12-07"}]}`.
 */
private object WalkedStreetsFile : Serializer<Map<Int, LocalDate>> {
    override val defaultValue: Map<Int, LocalDate> = emptyMap()

    override suspend fun readFrom(input: InputStream): Map<Int, LocalDate> = try {
        val streets = JSONObject(input.bufferedReader().readText()).getJSONArray("streets")
        (0 until streets.length()).associate { i ->
            val street = streets.getJSONObject(i)
            street.getInt("id") to LocalDate.parse(street.getString("first_walked"))
        }
    } catch (e: JSONException) {
        throw CorruptionException("The walked streets file isn't the JSON it should be", e)
    } catch (e: DateTimeParseException) {
        throw CorruptionException("The walked streets file isn't the JSON it should be", e)
    }

    override suspend fun writeTo(t: Map<Int, LocalDate>, output: OutputStream) {
        val streets = JSONArray()
        t.forEach { (id, day) -> streets.put(JSONObject().put("id", id).put("first_walked", day.toString())) }
        output.write(JSONObject().put("streets", streets).toString().toByteArray())
    }
}

package com.derechagav.settings

import androidx.datastore.core.CorruptionException
import androidx.datastore.core.DataStore
import androidx.datastore.core.DataStoreFactory
import androidx.datastore.core.Serializer
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.InputStream
import java.io.OutputStream

/** The app's settings, kept in a small [file] on the phone, read and written in [scope]. */
class Settings(file: File, scope: CoroutineScope) {

    private val store: DataStore<JSONObject> = DataStoreFactory.create(
        serializer = SettingsFile,
        scope = scope,
        produceFile = { file },
    )

    /** Whether the stories may download on mobile data, not only on Wi-Fi, as it changes. */
    val mobileData: Flow<Boolean> = store.data.map { it.optBoolean(USE_MOBILE_DATA, false) }

    /** Whether the stories may download on mobile data, not only on Wi-Fi. */
    suspend fun useMobileData(): Boolean = mobileData.first()

    suspend fun setUseMobileData(use: Boolean) {
        store.updateData { JSONObject(it.toString()).put(USE_MOBILE_DATA, use) }
    }

    /**
     * Whether the stories have started downloading, as Get started does once, as it changes.
     * Until they have, the app opens on onboarding.
     */
    val downloadStarted: Flow<Boolean> = store.data.map { it.optBoolean(DOWNLOAD_STARTED, false) }

    suspend fun setDownloadStarted() {
        // Left as it is once set, so later starts, such as the daily check, don't write the file again.
        store.updateData { if (it.optBoolean(DOWNLOAD_STARTED)) it else JSONObject(it.toString()).put(DOWNLOAD_STARTED, true) }
    }

    private companion object {
        const val USE_MOBILE_DATA = "use_mobile_data"
        const val DOWNLOAD_STARTED = "download_started"
    }
}

/** The settings as JSON, such as `{"use_mobile_data": true}`. A setting that isn't there is off. */
private object SettingsFile : Serializer<JSONObject> {
    override val defaultValue: JSONObject get() = JSONObject()

    override suspend fun readFrom(input: InputStream): JSONObject = try {
        JSONObject(input.bufferedReader().readText())
    } catch (e: JSONException) {
        throw CorruptionException("The settings file isn't the JSON it should be", e)
    }

    override suspend fun writeTo(t: JSONObject, output: OutputStream) {
        output.write(t.toString().toByteArray())
    }
}

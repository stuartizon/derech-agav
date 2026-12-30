package com.derechagav.stories

import okhttp3.OkHttpClient
import okhttp3.Request
import java.io.IOException
import java.io.InputStream
import java.time.Duration

/** One for the whole app, so files share its connections rather than each opening their own. */
private val client = OkHttpClient.Builder()
    .connectTimeout(Duration.ofSeconds(30))
    .readTimeout(Duration.ofSeconds(30))
    .build()

/** The bytes of the file at [url]. It throws an [IOException] if it can't be reached, or isn't there. */
fun fetchFile(url: String): InputStream {
    val response = client.newCall(Request.Builder().url(url).build()).execute()
    if (!response.isSuccessful) {
        response.close()
        throw IOException("$url gave ${response.code}")
    }
    return response.body!!.byteStream()
}

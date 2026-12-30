package com.derechagav.stories

import java.io.InputStream
import java.net.URL

/** The bytes of the file at [url]. It throws an [java.io.IOException] if it can't be reached, or isn't there. */
fun fetchFile(url: String): InputStream = URL(url).openConnection().apply {
    connectTimeout = 30_000
    readTimeout = 30_000
}.getInputStream()

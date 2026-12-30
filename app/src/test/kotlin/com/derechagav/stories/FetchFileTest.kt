package com.derechagav.stories

import okhttp3.mockwebserver.MockResponse
import okhttp3.mockwebserver.MockWebServer
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertThrows
import org.junit.Rule
import org.junit.Test
import java.io.IOException

class FetchFileTest {

    @get:Rule
    val server = MockWebServer()

    private fun fetch() = fetchFile(server.url("/app/manifest/v5.json").toString()).use { it.reader().readText() }

    @Test
    fun `gives the file's bytes`() {
        server.enqueue(MockResponse().setBody("The manifest"))

        assertEquals("The manifest", fetch())
    }

    @Test
    fun `fails when the file isn't there, rather than give the error page`() {
        server.enqueue(MockResponse().setResponseCode(404).setBody("Not found"))

        assertThrows(IOException::class.java) { fetch() }
    }

    @Test
    fun `says nothing about the phone`() {
        server.enqueue(MockResponse().setBody("The manifest"))

        fetch()

        val userAgent = server.takeRequest().getHeader("User-Agent").orEmpty()
        assertFalse(userAgent, "Android" in userAgent || "Java" in userAgent)
    }
}

package com.derechagav.stories

import org.junit.Assert.assertArrayEquals
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import java.io.ByteArrayInputStream
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

@RunWith(RobolectricTestRunner::class) // For org.json, which comes with Android.
@Config(sdk = [34])
class StoryDownloadTest {

    @get:Rule
    val folder = TemporaryFolder()

    private fun sha256(bytes: ByteArray) =
        MessageDigest.getInstance("SHA-256").digest(bytes).joinToString("") { "%02x".format(it) }

    private val dizengoff = "Dizengoff's recording".toByteArray()
    private val lassalle = "Lassalle's recording".toByteArray()
    private val herzl = "Herzl's recording".toByteArray()

    /** What the stand-in server holds, by URL. */
    private val server = mutableMapOf(
        "https://example.com/dizengoff.mp3" to dizengoff,
        "https://example.com/lassalle.mp3" to lassalle,
        "https://example.com/herzl.mp3" to herzl,
    )

    /** The URLs fetched, in order. */
    private val fetched = mutableListOf<String>()

    private val fetch: (String) -> InputStream = { url ->
        fetched += url
        ByteArrayInputStream(server[url] ?: throw IOException("No connection"))
    }

    private val files = listOf(
        RecordingFile(sha256(dizengoff), "https://example.com/dizengoff.mp3"),
        RecordingFile(sha256(lassalle), "https://example.com/lassalle.mp3"),
        RecordingFile(sha256(herzl), "https://example.com/herzl.mp3"),
    )

    private val dir by lazy { folder.newFolder("recordings") }
    private val download by lazy { StoryDownload(dir, fetch) }

    @Test
    fun `downloads every recording, named by its hash`() {
        download.download(files)

        assertArrayEquals(dizengoff, download.fileFor(sha256(dizengoff)).readBytes())
        assertArrayEquals(lassalle, download.fileFor(sha256(lassalle)).readBytes())
        assertArrayEquals(herzl, download.fileFor(sha256(herzl)).readBytes())
    }

    @Test
    fun `is complete once every recording has downloaded, and not before`() {
        assertFalse(download.isComplete)

        download.download(files)

        assertTrue(download.isComplete)
    }

    @Test
    fun `doesn't download a recording it already has`() {
        download.fileFor(sha256(lassalle)).writeBytes(lassalle)

        download.download(files)

        assertEquals(listOf("https://example.com/dizengoff.mp3", "https://example.com/herzl.mp3"), fetched)
    }

    @Test
    fun `says how far it has got, counting recordings it already has`() {
        download.fileFor(sha256(dizengoff)).writeBytes(dizengoff)
        val progress = mutableListOf<Int>()

        download.download(files) { progress += it }

        assertEquals(listOf(33, 66, 100), progress)
    }

    @Test
    fun `stops when the connection drops, keeping what it has, and carries on from there next time`() {
        server.remove("https://example.com/lassalle.mp3")

        try {
            download.download(files)
            fail("The download should have failed")
        } catch (expected: IOException) {
        }

        assertFalse(download.isComplete)
        assertTrue(download.fileFor(sha256(dizengoff)).exists())
        assertEquals(listOf(sha256(dizengoff) + ".mp3"), dir.list()?.toList())

        server["https://example.com/lassalle.mp3"] = lassalle
        fetched.clear()
        download.download(files)

        assertTrue(download.isComplete)
        assertEquals(listOf("https://example.com/lassalle.mp3", "https://example.com/herzl.mp3"), fetched)
    }

    @Test
    fun `stops when told to, before the next recording, so a stopped download doesn't run on beside its next try`() {
        var stopped = false
        val stoppingDownload = StoryDownload(dir) { url ->
            fetched += url
            stopped = true
            ByteArrayInputStream(server.getValue(url))
        }

        stoppingDownload.download(files, isStopped = { stopped })

        assertEquals(listOf("https://example.com/dizengoff.mp3"), fetched)
        assertFalse(stoppingDownload.isComplete)
        assertTrue(dir.list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun `doesn't keep a recording whose hash is wrong`() {
        server["https://example.com/lassalle.mp3"] = "Something else".toByteArray()

        try {
            download.download(files)
            fail("The download should have failed")
        } catch (expected: IOException) {
        }

        assertFalse(download.fileFor(sha256(lassalle)).exists())
        assertFalse(download.isComplete)
    }

    @Test
    fun `stays complete when a later list adds recordings, which download quietly`() {
        download.download(files.take(2))
        assertTrue(download.isComplete)

        assertFalse(download.fileFor(sha256(herzl)).exists())
        assertTrue(download.isComplete)
    }

    @Test
    fun `reads the recordings from the stories file`() {
        val json = """
            {"format": 1, "stories": [
              {"entry": "דיזנגוף, מאיר", "person": "Meir Dizengoff", "text": "T.", "streets": [404],
               "recording": {"url": "https://example.com/dizengoff.mp3", "sha256": "abc", "seconds": 47.5}},
              {"entry": "לסל, פרדיננד", "person": "Ferdinand Lassalle", "text": "T.", "streets": [538],
               "recording": {"url": "https://example.com/lassalle.mp3", "sha256": "def", "seconds": 30.0}}
            ]}
        """.trimIndent()

        assertEquals(
            listOf(
                RecordingFile("abc", "https://example.com/dizengoff.mp3"),
                RecordingFile("def", "https://example.com/lassalle.mp3"),
            ),
            RecordingFile.listFromJson(json),
        )
    }
}

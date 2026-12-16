package com.derechagav.stories

import org.json.JSONArray
import org.json.JSONObject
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
import java.io.File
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

    private val manifestUrl = "https://example.com/app/v2/manifest.json"

    /** Where the manifest says the files are, each under its hash. */
    private val baseUrl = "https://files.example.com"

    private fun audio(bytes: ByteArray) = "$baseUrl/app/audio/${sha256(bytes)}.mp3"

    private fun picture(bytes: ByteArray) = "$baseUrl/app/pictures/${sha256(bytes)}.webp"

    /** A stories file with a story for each of these recordings. */
    private fun storiesFile(vararg recordings: ByteArray): ByteArray {
        val stories = JSONArray()
        recordings.forEachIndexed { i, bytes ->
            stories.put(
                JSONObject().put("id", "$i").put("name", "Story $i").put("text", "T.")
                    .put("streets", JSONArray().put(i))
                    .put("recording", JSONObject().put("sha256", sha256(bytes)).put("seconds", 10.0)),
            )
        }
        return JSONObject().put("format", 2).put("stories", stories).toString().toByteArray()
    }

    private val stories = storiesFile(dizengoff, lassalle, herzl)

    /** What the stand-in server holds, by URL. */
    private val server = mutableMapOf(
        audio(dizengoff) to dizengoff,
        audio(lassalle) to lassalle,
        audio(herzl) to herzl,
    )

    /** Puts these [stories] on the stand-in server, hash-named, and points the manifest to them. */
    private fun publish(stories: ByteArray) {
        server["$baseUrl/app/stories/${sha256(stories)}.json"] = stories
        server[manifestUrl] = JSONObject().put("format", 2).put("base_url", baseUrl)
            .put("stories", JSONObject().put("sha256", sha256(stories)))
            .toString().toByteArray()
    }

    init {
        publish(stories)
    }

    /** The URLs fetched, in order. */
    private val fetched = mutableListOf<String>()

    private val fetch: (String) -> InputStream = { url ->
        fetched += url
        ByteArrayInputStream(server[url] ?: throw IOException("No connection"))
    }

    private val dir by lazy { folder.newFolder("recordings") }
    private val storiesFile by lazy { File(folder.root, "stories.json") }
    private val download by lazy { StoryDownload(dir, storiesFile, fetch) }

    private fun downloadExpectingFailure(download: StoryDownload = this.download) {
        try {
            download.download(manifestUrl)
            fail("The download should have failed")
        } catch (expected: IOException) {
        }
    }

    @Test
    fun `downloads the stories file the manifest points to, and every recording it lists, named by its hash`() {
        download.download(manifestUrl)

        assertArrayEquals(stories, storiesFile.readBytes())
        assertArrayEquals(dizengoff, download.fileFor(sha256(dizengoff)).readBytes())
        assertArrayEquals(lassalle, download.fileFor(sha256(lassalle)).readBytes())
        assertArrayEquals(herzl, download.fileFor(sha256(herzl)).readBytes())
    }

    private val dizengoffPicture = "Dizengoff's picture".toByteArray()

    /** The same stories, with a picture for Dizengoff's story. */
    private val pictured by lazy {
        val json = JSONObject(String(stories))
        json.getJSONArray("stories").getJSONObject(0).put(
            "picture",
            JSONObject().put("sha256", sha256(dizengoffPicture))
                .put("credit", JSONObject().put("author", "A").put("licence", "Public domain").put("source", "https://example.com")),
        )
        json.toString().toByteArray()
    }

    private val dizengoffPictureFile by lazy { File(dir, "${sha256(dizengoffPicture)}.webp") }

    @Test
    fun `downloads each story's picture with its recording, named by its hash`() {
        publish(pictured)
        server[picture(dizengoffPicture)] = dizengoffPicture

        download.download(manifestUrl)

        assertArrayEquals(dizengoffPicture, dizengoffPictureFile.readBytes())
    }

    @Test
    fun `isn't complete until every picture has downloaded too`() {
        publish(pictured)

        downloadExpectingFailure()

        assertFalse(download.isComplete)
    }

    @Test
    fun `counts pictures in how far it has got`() {
        publish(pictured)
        server[picture(dizengoffPicture)] = dizengoffPicture
        val progress = mutableListOf<Pair<Int, Int>>()

        download.download(manifestUrl) { done, total -> progress += done to total }

        assertEquals(4 to 4, progress.last())
    }

    @Test
    fun `switching deletes the pictures the newer stories don't show`() {
        publish(pictured)
        server[picture(dizengoffPicture)] = dizengoffPicture
        download.download(manifestUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(manifestUrl)

        download.switchToNewer()

        assertFalse(dizengoffPictureFile.exists())
    }

    @Test
    fun `is complete once every recording has downloaded, and not before`() {
        assertFalse(download.isComplete)

        download.download(manifestUrl)

        assertTrue(download.isComplete)
    }

    @Test
    fun `counts the stories on the phone, none before the first download is complete`() {
        assertEquals(0, download.storyCount())

        download.download(manifestUrl)

        assertEquals(3, download.storyCount())
    }

    @Test
    fun `keeps the stories file aside until every recording it lists has downloaded`() {
        server.remove(audio(herzl))

        downloadExpectingFailure()

        assertFalse(storiesFile.exists())
        assertFalse(download.isComplete)
    }

    @Test
    fun `doesn't download a recording it already has`() {
        download.fileFor(sha256(lassalle)).writeBytes(lassalle)

        download.download(manifestUrl)

        assertEquals(
            listOf(manifestUrl, "$baseUrl/app/stories/${sha256(stories)}.json", audio(dizengoff), audio(herzl)),
            fetched,
        )
    }

    @Test
    fun `says how far it has got, as recordings it has of how many, counting recordings it already has`() {
        download.fileFor(sha256(dizengoff)).writeBytes(dizengoff)
        val progress = mutableListOf<Pair<Int, Int>>()

        download.download(manifestUrl) { done, total -> progress += done to total }

        assertEquals(listOf(1 to 3, 2 to 3, 3 to 3), progress)
    }

    @Test
    fun `stops when the connection drops, keeping what it has, and carries on from there next time`() {
        server.remove(audio(lassalle))

        downloadExpectingFailure()

        assertFalse(download.isComplete)
        assertTrue(download.fileFor(sha256(dizengoff)).exists())
        assertTrue(dir.list()!!.none { it.endsWith(".part") })

        server[audio(lassalle)] = lassalle
        fetched.clear()
        download.download(manifestUrl)

        assertTrue(download.isComplete)
        assertEquals(listOf(manifestUrl, audio(lassalle), audio(herzl)), fetched)
    }

    @Test
    fun `knows how far it got between tries, from the files it has`() {
        assertEquals(0, download.percentDone())
        server.remove(audio(lassalle))

        downloadExpectingFailure()

        assertEquals(33, StoryDownload(dir, storiesFile, fetch).percentDone())
    }

    @Test
    fun `stops when told to, before the next recording, so a stopped download doesn't run on beside its next try`() {
        var stopped = false
        val stoppingDownload = StoryDownload(dir, storiesFile) { url ->
            fetched += url
            if (url.endsWith(".mp3")) stopped = true
            ByteArrayInputStream(server.getValue(url))
        }

        stoppingDownload.download(manifestUrl, isStopped = { stopped })

        assertEquals(audio(dizengoff), fetched.last())
        assertFalse(stoppingDownload.isComplete)
        assertTrue(dir.list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun `doesn't keep a recording whose hash is wrong`() {
        server[audio(lassalle)] = "Something else".toByteArray()

        downloadExpectingFailure()

        assertFalse(download.fileFor(sha256(lassalle)).exists())
        assertFalse(download.isComplete)
    }

    @Test
    fun `doesn't keep a stories file whose hash is wrong`() {
        server["$baseUrl/app/stories/${sha256(stories)}.json"] = "{}".toByteArray()

        downloadExpectingFailure()

        assertFalse(storiesFile.exists())
        assertTrue(dir.list()!!.none { it.endsWith(".json") })
    }

    @Test
    fun `fetches only the manifest when it points to the stories it has`() {
        download.download(manifestUrl)
        fetched.clear()

        download.download(manifestUrl)

        assertEquals(listOf(manifestUrl), fetched)
    }

    /** Newer stories, telling Dizengoff's story with a new take, published but not yet downloaded. */
    private val newTake = "A new take".toByteArray()
    private val newer by lazy {
        storiesFile(newTake, lassalle)
    }

    @Test
    fun `where it may not download recordings, finds newer stories, and says how many recordings wait`() {
        download.download(manifestUrl)
        publish(newer)
        server[audio(newTake)] = newTake

        download.download(manifestUrl, mayDownloadRecordings = { false })

        assertEquals(1, download.waitingRecordings())
        assertFalse(audio(newTake) in fetched)

        download.download(manifestUrl)

        assertEquals(0, download.waitingRecordings())
    }

    @Test
    fun `with nothing newer, no recordings wait`() {
        download.download(manifestUrl)

        assertEquals(0, download.waitingRecordings())
    }

    @Test
    fun `keeps the stories it has while newer ones download`() {
        download.download(manifestUrl)
        publish(newer)

        downloadExpectingFailure()

        assertTrue(download.isComplete)
        assertArrayEquals(stories, storiesFile.readBytes())
    }

    @Test
    fun `once newer stories have downloaded, keeps them aside until it switches to them`() {
        download.download(manifestUrl)
        publish(newer)
        server[audio(newTake)] = newTake

        download.download(manifestUrl)

        assertArrayEquals(stories, storiesFile.readBytes())

        download.switchToNewer()

        assertArrayEquals(newer, storiesFile.readBytes())
    }

    @Test
    fun `switching deletes the recordings the newer stories don't tell`() {
        download.download(manifestUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(manifestUrl)

        download.switchToNewer()

        assertEquals(
            setOf("${sha256(newTake)}.mp3", "${sha256(lassalle)}.mp3"),
            dir.list()!!.toSet(),
        )
    }

    @Test
    fun `switching with nothing newer changes nothing`() {
        download.download(manifestUrl)

        download.switchToNewer()

        assertArrayEquals(stories, storiesFile.readBytes())
        assertEquals(3, dir.list()!!.size)
    }

    @Test
    fun `fetches only the manifest when the stories it points to are waiting to be switched to`() {
        download.download(manifestUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(manifestUrl)
        fetched.clear()

        download.download(manifestUrl)

        assertEquals(listOf(manifestUrl), fetched)
    }

    @Test
    fun `reads the recordings and pictures from the stories file, as paths under the manifest's base address`() {
        val json = """
            {"format": 2, "stories": [
              {"id": "דיזנגוף, מאיר", "name": "Meir Dizengoff", "text": "T.", "streets": [404],
               "recording": {"sha256": "abc", "seconds": 47.5},
               "picture": {"sha256": "fed",
                           "credit": {"author": "A", "licence": "Public domain", "source": "https://example.com"}}},
              {"id": "לסל, פרדיננד", "name": "Ferdinand Lassalle", "text": "T.", "streets": [538],
               "recording": {"sha256": "def", "seconds": 30.0}}
            ]}
        """.trimIndent()

        assertEquals(
            listOf(
                StoryFile("abc.mp3", "abc", "app/audio/abc.mp3"),
                StoryFile("fed.webp", "fed", "app/pictures/fed.webp"),
                StoryFile("def.mp3", "def", "app/audio/def.mp3"),
            ),
            StoryFile.listFromJson(json),
        )
    }
}

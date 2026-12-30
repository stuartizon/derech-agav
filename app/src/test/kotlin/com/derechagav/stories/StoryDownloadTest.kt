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
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.concurrent.thread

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

    /** Where the app's files are: the manifest, and every other file under its hash. */
    private val baseUrl = "https://files.example.com"

    private val manifestUrl = "$baseUrl/app/manifest/v5.json"

    private fun audio(bytes: ByteArray) = "$baseUrl/app/audio/${sha256(bytes)}.mp3"

    /** Where the image with this [key] is: images are named by what they're made from, not their bytes. */
    private fun image(key: String) = "$baseUrl/app/images/$key.webp"

    private val groupImage = "The Zionists' image".toByteArray()

    private val groupImageKey = "2ion"

    /** The only group in the stories files, with its subgroup and image. */
    private val group get() = JSONObject().put("id", "zionists").put("name", "Zionists").put("color", "#1F4E86")
        .put("image", groupImageKey)
        .put("subgroups", JSONArray().put(JSONObject().put("id", "mayors").put("name", "Mayors")))

    /** A stories file with a story for each of these recordings, in one group. */
    private fun storiesFile(vararg recordings: ByteArray): ByteArray {
        val stories = JSONArray()
        recordings.forEachIndexed { i, bytes ->
            stories.put(
                JSONObject().put("id", i).put("name", "Story $i").put("sort_name", "Story $i")
                    .put("subgroup", "mayors").put("text", "T.")
                    .put("streets", JSONArray().put(i))
                    .put("recording", JSONObject().put("sha256", sha256(bytes)).put("seconds", 10.0)),
            )
        }
        return JSONObject().put("format", 5).put("groups", JSONArray().put(group)).put("stories", stories).toString().toByteArray()
    }

    private val stories = storiesFile(dizengoff, lassalle, herzl)

    /** What the stand-in server holds, by URL. */
    private val server = mutableMapOf(
        audio(dizengoff) to dizengoff,
        audio(lassalle) to lassalle,
        audio(herzl) to herzl,
        image(groupImageKey) to groupImage,
    )

    /** Puts these [stories] on the stand-in server, hash-named, and points the manifest to them. */
    private fun publish(stories: ByteArray) {
        server["$baseUrl/app/stories/${sha256(stories)}.json"] = stories
        server[manifestUrl] = JSONObject().put("format", 5)
            .put("stories", JSONObject().put("sha256", sha256(stories)))
            .toString().toByteArray()
    }

    init {
        publish(stories)
    }

    /** The URLs fetched, in order. */
    private val fetched = mutableListOf<String>()

    private fun serve(url: String): InputStream = ByteArrayInputStream(server[url] ?: throw IOException("No connection"))

    private val fetch: (String) -> InputStream = { url ->
        fetched += url
        serve(url)
    }

    private val dir by lazy { folder.newFolder("recordings") }
    private val storiesFile by lazy { File(folder.root, "stories.json") }

    /** One file at a time, so what it fetches comes in a known order. */
    private val download by lazy { StoryDownload(dir, storiesFile, atOnce = 1, fetch) }

    private fun downloadExpectingFailure(download: StoryDownload = this.download) {
        try {
            download.download(baseUrl)
            fail("The download should have failed")
        } catch (expected: IOException) {
        }
    }

    @Test
    fun `downloads the stories file the manifest points to, and every recording it lists, named by its hash`() {
        download.download(baseUrl)

        assertArrayEquals(stories, storiesFile.readBytes())
        assertArrayEquals(dizengoff, File(dir, "${sha256(dizengoff)}.mp3").readBytes())
        assertArrayEquals(lassalle, File(dir, "${sha256(lassalle)}.mp3").readBytes())
        assertArrayEquals(herzl, File(dir, "${sha256(herzl)}.mp3").readBytes())
    }

    private val dizengoffImage = "Dizengoff's image".toByteArray()

    private val dizengoffKey = "d1z"

    /** The same stories, with an image for Dizengoff's story. */
    private val illustrated by lazy {
        val json = JSONObject(String(stories))
        json.getJSONArray("stories").getJSONObject(0).put("image", JSONObject().put("key", dizengoffKey))
        json.toString().toByteArray()
    }

    private val dizengoffImageFile by lazy { File(dir, "$dizengoffKey.webp") }

    @Test
    fun `downloads each story's image with its recording, named by its key`() {
        publish(illustrated)
        server[image(dizengoffKey)] = dizengoffImage

        download.download(baseUrl)

        assertArrayEquals(dizengoffImage, dizengoffImageFile.readBytes())
    }

    @Test
    fun `isn't complete until every image has downloaded too`() {
        publish(illustrated)

        downloadExpectingFailure()

        assertFalse(download.isComplete)
    }

    @Test
    fun `counts images in how far it has got`() {
        publish(illustrated)
        server[image(dizengoffKey)] = dizengoffImage
        val progress = mutableListOf<Pair<Int, Int>>()

        download.download(baseUrl) { done, total -> progress += done to total }

        assertEquals(5 to 5, progress.last())
    }

    @Test
    fun `switching deletes the images the newer stories don't show`() {
        publish(illustrated)
        server[image(dizengoffKey)] = dizengoffImage
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(baseUrl)

        download.switchToNewer()

        assertFalse(dizengoffImageFile.exists())
    }

    @Test
    fun `is complete once every recording has downloaded, and not before`() {
        assertFalse(download.isComplete)

        download.download(baseUrl)

        assertTrue(download.isComplete)
    }

    @Test
    fun `counts the stories on the phone, none before the first download is complete`() {
        assertEquals(0, download.storyCount())

        download.download(baseUrl)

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
        File(dir, "${sha256(lassalle)}.mp3").writeBytes(lassalle)

        download.download(baseUrl)

        assertEquals(
            listOf(manifestUrl, "$baseUrl/app/stories/${sha256(stories)}.json", audio(dizengoff), audio(herzl), image(groupImageKey)),
            fetched,
        )
    }

    @Test
    fun `says how far it has got, as files it has of how many, counting recordings it already has`() {
        File(dir, "${sha256(dizengoff)}.mp3").writeBytes(dizengoff)
        val progress = mutableListOf<Pair<Int, Int>>()

        download.download(baseUrl) { done, total -> progress += done to total }

        assertEquals(listOf(1 to 4, 2 to 4, 3 to 4, 4 to 4), progress)
    }

    @Test
    fun `stops when the connection drops, keeping what it has, and carries on from there next time`() {
        server.remove(audio(lassalle))

        downloadExpectingFailure()

        assertFalse(download.isComplete)
        assertTrue(File(dir, "${sha256(dizengoff)}.mp3").exists())
        assertTrue(dir.list()!!.none { it.endsWith(".part") })

        server[audio(lassalle)] = lassalle
        fetched.clear()
        download.download(baseUrl)

        assertTrue(download.isComplete)
        assertEquals(listOf(manifestUrl, audio(lassalle), audio(herzl), image(groupImageKey)), fetched)
    }

    @Test
    fun `knows how far it got between tries, from the files it has`() {
        assertEquals(0, download.percentDone())
        server.remove(audio(lassalle))

        downloadExpectingFailure()

        assertEquals(25, StoryDownload(dir, storiesFile, atOnce = 1, fetch).percentDone())
    }

    @Test
    fun `stops when told to, before the next recording, so a stopped download doesn't run on beside its next try`() {
        var stopped = false
        val stoppingDownload = StoryDownload(dir, storiesFile, atOnce = 1) { url ->
            fetched += url
            if (url.endsWith(".mp3")) stopped = true
            serve(url)
        }

        stoppingDownload.download(baseUrl, isStopped = { stopped })

        assertEquals(audio(dizengoff), fetched.last())
        assertFalse(stoppingDownload.isComplete)
        assertTrue(dir.list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun `waits for a download that's stopping to end, so they never write the same file`() {
        val stopped = AtomicBoolean(false)
        val started = CountDownLatch(1)
        val mayEnd = CountDownLatch(1)
        val stopping = StoryDownload(dir, storiesFile) { url ->
            if (url == audio(dizengoff)) {
                started.countDown()
                mayEnd.await()
            }
            serve(url)
        }
        val first = thread { stopping.download(baseUrl, isStopped = stopped::get) }
        started.await()
        stopped.set(true)

        val next = thread { download.download(baseUrl) }
        while (next.state !in setOf(Thread.State.WAITING, Thread.State.TERMINATED)) Thread.sleep(1)
        val fetchedMeanwhile = fetched.toList()
        mayEnd.countDown()
        first.join()
        next.join()

        assertEquals(emptyList<String>(), fetchedMeanwhile)
        assertTrue(download.isComplete)
    }

    @Test
    fun `downloads several files at once`() {
        // Each recording arrives only once all three have been asked for.
        val asked = CountDownLatch(3)
        val severalAtOnce = StoryDownload(dir, storiesFile, atOnce = 3) { url ->
            if (url.endsWith(".mp3")) {
                asked.countDown()
                if (!asked.await(5, TimeUnit.SECONDS)) throw IOException("Asked for one at a time")
            }
            serve(url)
        }
        val progress = mutableListOf<Pair<Int, Int>>()

        severalAtOnce.download(baseUrl) { done, total -> progress += done to total }

        assertTrue(severalAtOnce.isComplete)
        assertEquals(listOf(0 to 4, 1 to 4, 2 to 4, 3 to 4, 4 to 4), progress)
    }

    @Test
    fun `when one file fails, keeps the others that were on their way, and fails`() {
        val dizengoffStarted = CountDownLatch(1)
        val lassalleFailed = CountDownLatch(1)
        val severalAtOnce = StoryDownload(dir, storiesFile, atOnce = 2) { url ->
            if (url == audio(lassalle)) {
                dizengoffStarted.await(5, TimeUnit.SECONDS)
                lassalleFailed.countDown()
                throw IOException("No connection")
            }
            if (url == audio(dizengoff)) {
                dizengoffStarted.countDown()
                lassalleFailed.await(5, TimeUnit.SECONDS)
            }
            serve(url)
        }

        downloadExpectingFailure(severalAtOnce)

        assertArrayEquals(dizengoff, File(dir, "${sha256(dizengoff)}.mp3").readBytes())
        assertFalse(severalAtOnce.isComplete)
        assertTrue(dir.list()!!.none { it.endsWith(".part") })
    }

    @Test
    fun `doesn't keep a recording whose hash is wrong`() {
        server[audio(lassalle)] = "Something else".toByteArray()

        downloadExpectingFailure()

        assertFalse(File(dir, "${sha256(lassalle)}.mp3").exists())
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
        download.download(baseUrl)
        fetched.clear()

        download.download(baseUrl)

        assertEquals(listOf(manifestUrl), fetched)
    }

    /** Newer stories, telling Dizengoff's story with a new take, published but not yet downloaded. */
    private val newTake = "A new take".toByteArray()
    private val newer by lazy {
        storiesFile(newTake, lassalle)
    }

    @Test
    fun `where it may not download recordings, finds newer stories, and says how many recordings wait`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake

        download.download(baseUrl, mayDownloadRecordings = { false })

        assertEquals(1, download.waitingRecordings())
        assertFalse(audio(newTake) in fetched)

        download.download(baseUrl)

        assertEquals(0, download.waitingRecordings())
    }

    @Test
    fun `an update counts only its own files, and carries on from the same count after stopping`() {
        download.download(baseUrl)
        val another = "Another new take".toByteArray()
        publish(storiesFile(newTake, another, lassalle))
        server[audio(newTake)] = newTake
        val progress = mutableListOf<Pair<Int, Int>>()
        try {
            download.download(baseUrl) { done, total -> progress += done to total }
            fail("The download should have failed")
        } catch (expected: IOException) {
        }
        assertEquals(listOf(0 to 2, 1 to 2), progress)
        assertEquals(1 to 2, download.updateProgress())

        server[audio(another)] = another
        progress.clear()
        download.download(baseUrl) { done, total -> progress += done to total }

        assertEquals(listOf(1 to 2, 2 to 2), progress)
    }

    @Test
    fun `with nothing newer, no recordings wait`() {
        download.download(baseUrl)

        assertEquals(0, download.waitingRecordings())
    }

    @Test
    fun `keeps the stories it has while newer ones download`() {
        download.download(baseUrl)
        publish(newer)

        downloadExpectingFailure()

        assertTrue(download.isComplete)
        assertArrayEquals(stories, storiesFile.readBytes())
    }

    @Test
    fun `once newer stories have downloaded, keeps them aside until it switches to them`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake

        download.download(baseUrl)

        assertArrayEquals(stories, storiesFile.readBytes())

        download.switchToNewer()

        assertArrayEquals(newer, storiesFile.readBytes())
    }

    @Test
    fun `switching deletes the recordings the newer stories don't tell`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(baseUrl)

        download.switchToNewer()

        assertEquals(
            setOf("${sha256(newTake)}.mp3", "${sha256(lassalle)}.mp3", "$groupImageKey.webp"),
            dir.list()!!.toSet(),
        )
    }

    @Test
    fun `switching to stories in Opus deletes the MP3s they had`() {
        download.download(baseUrl)
        val opus = "Dizengoff's recording, smaller".toByteArray()
        val json = JSONObject(String(storiesFile(opus)))
        json.getJSONArray("stories").getJSONObject(0).getJSONObject("recording").put("extension", "ogg")
        publish(json.toString().toByteArray())
        server["$baseUrl/app/audio/${sha256(opus)}.ogg"] = opus
        download.download(baseUrl)

        download.switchToNewer()

        assertEquals(setOf("${sha256(opus)}.ogg", "$groupImageKey.webp"), dir.list()!!.toSet())
    }

    @Test
    fun `going back to an MP3 deletes the Opus`() {
        val json = JSONObject(String(stories))
        val opus = "Dizengoff's recording, smaller".toByteArray()
        json.getJSONArray("stories").getJSONObject(0).getJSONObject("recording").put("sha256", sha256(opus)).put("extension", "ogg")
        publish(json.toString().toByteArray())
        server["$baseUrl/app/audio/${sha256(opus)}.ogg"] = opus
        download.download(baseUrl)
        publish(stories)
        download.download(baseUrl)

        download.switchToNewer()

        assertEquals(listOf(dizengoff, lassalle, herzl).map { "${sha256(it)}.mp3" }.toSet() + "$groupImageKey.webp", dir.list()!!.toSet())
    }

    @Test
    fun `switching while still newer stories download never leaves them without a recording`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(baseUrl)
        // These tell Dizengoff's first take again, which the ones waiting don't, so switching deletes it.
        val newest = "Newest".toByteArray()
        val newestStories = storiesFile(dizengoff, newest)
        publish(newestStories)
        server[audio(newest)] = newest
        val switching = StoryDownload(dir, storiesFile, atOnce = 1) { url ->
            if (url == audio(newest)) download.switchToNewer()
            serve(url)
        }

        downloadExpectingFailure(switching)
        assertArrayEquals(newer, storiesFile.readBytes())

        download.download(baseUrl)
        download.switchToNewer()

        assertArrayEquals(newestStories, storiesFile.readBytes())
        assertArrayEquals(dizengoff, File(dir, "${sha256(dizengoff)}.mp3").readBytes())
    }

    @Test
    fun `knows when newer stories are ready to switch to`() {
        download.download(baseUrl)
        assertFalse(download.newerReady)
        publish(newer)
        server[audio(newTake)] = newTake

        download.download(baseUrl)
        assertTrue(download.newerReady)

        download.switchToNewer()
        assertFalse(download.newerReady)
    }

    @Test
    fun `switching with nothing newer changes nothing`() {
        download.download(baseUrl)

        download.switchToNewer()

        assertArrayEquals(stories, storiesFile.readBytes())
        assertEquals(4, dir.list()!!.size)
    }

    @Test
    fun `fetches only the manifest when the stories it points to are waiting to be switched to`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(baseUrl)
        fetched.clear()

        download.download(baseUrl)

        assertEquals(listOf(manifestUrl), fetched)
    }

    /** Stories in a shape the app doesn't know: each story's name is under another word. */
    private val unreadable = String(newer).replace("\"name\"", "\"title\"").toByteArray()

    @Test
    fun `keeps the stories it has when it can't read the newer ones`() {
        download.download(baseUrl)
        publish(unreadable)
        server[audio(newTake)] = newTake

        download.download(baseUrl)

        assertFalse(download.newerReady)
        assertEquals(0, download.waitingRecordings())
        assertArrayEquals(stories, storiesFile.readBytes())
        assertFalse(audio(newTake) in fetched)
    }

    @Test
    fun `deletes stories it can't read, and downloads them again without the recordings it has`() {
        download.download(baseUrl)
        storiesFile.writeBytes(unreadable)
        fetched.clear()

        download.deleteUnreadable()
        assertFalse(download.isComplete)

        download.download(baseUrl)
        assertTrue(download.isComplete)
        assertEquals(listOf(manifestUrl, "$baseUrl/app/stories/${sha256(stories)}.json"), fetched)
    }

    @Test
    fun `switches to newer stories when it can read those and not the ones it has`() {
        download.download(baseUrl)
        publish(newer)
        server[audio(newTake)] = newTake
        download.download(baseUrl)
        storiesFile.writeBytes(unreadable)

        download.deleteUnreadable()

        assertArrayEquals(newer, storiesFile.readBytes())
    }

    @Test
    fun `deletes newer stories it can't read, whether waiting or still downloading`() {
        download.download(baseUrl)
        val waiting = File(folder.root, "stories.newer.json").apply { writeBytes(unreadable) }
        val downloading = File(dir, "${sha256(unreadable)}.json").apply { writeBytes(unreadable) }

        download.deleteUnreadable()

        assertFalse(waiting.exists())
        assertFalse(downloading.exists())
        assertArrayEquals(stories, storiesFile.readBytes())
    }

    @Test
    fun `keeps every stories file it can read`() {
        download.download(baseUrl)
        publish(newer)
        downloadExpectingFailure()

        download.deleteUnreadable()

        assertTrue(download.isComplete)
        assertEquals(1, download.waitingRecordings())
    }

    @Test
    fun `reads the recordings and images from the stories file, as paths under the manifest's base address`() {
        val json = """
            {"format": 5, "groups": [], "stories": [
              {"id": 456, "name": "Meir Dizengoff", "text": "T.", "streets": [404],
               "recording": {"sha256": "abc", "extension": "ogg", "seconds": 47.5},
               "image": {"key": "fed"}},
              {"id": 1148, "name": "Ferdinand Lassalle", "text": "T.", "streets": [538],
               "recording": {"sha256": "def", "seconds": 30.0}}
            ]}
        """.trimIndent()

        assertEquals(
            listOf(
                StoryFile("abc.ogg", "abc", "app/audio/abc.ogg"),
                StoryFile("fed.webp", null, "app/images/fed.webp"),
                StoryFile("def.mp3", "def", "app/audio/def.mp3"),
            ),
            StoryFile.listFromJson(json),
        )
    }

    @Test
    fun `reads the groups' images too, and one a story also has only once`() {
        val json = """
            {"format": 5,
             "groups": [{"id": "zionists", "image": "fed"}, {"id": "places", "image": "bed"}],
             "stories": [{"id": 456, "recording": {"sha256": "abc", "seconds": 47.5}, "image": {"key": "fed"}}]}
        """.trimIndent()

        assertEquals(listOf("abc.mp3", "fed.webp", "bed.webp"), StoryFile.listFromJson(json).map { it.name })
    }
}

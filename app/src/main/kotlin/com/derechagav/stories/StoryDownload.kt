package com.derechagav.stories

import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.runBlocking
import org.json.JSONException
import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

/** [done] of [total] as a percentage: 100 when there's nothing to download. */
fun percentOf(done: Int, total: Int) = if (total == 0) 100 else done * 100 / total

/**
 * A story's recording or image to download: the [name] it's kept under, the [sha256] its bytes
 * have, and its [path] under the manifest's base address. A recording is named by its SHA-256,
 * which it's checked against. An image is named by its key, and isn't checked, so its [sha256]
 * is null: HTTPS is enough for an image.
 */
data class StoryFile(val name: String, val sha256: String?, val path: String) {
    companion object {
        /** The stories' recordings and images, and their groups' images, from the stories file. */
        fun listFromJson(json: String): List<StoryFile> {
            val file = JSONObject(json)
            val groupImages = file.getJSONArray("groups").objects().map { image(it.getString("image")) }
            val files = file.getJSONArray("stories").objects().flatMap { story ->
                val recording = story.getJSONObject("recording")
                val name = recordingFileName(recording)
                listOfNotNull(
                    StoryFile(name, recording.getString("sha256"), "app/audio/$name"),
                    story.optJSONObject("image")?.getString("key")?.let(::image),
                )
            }
            // A group can share its image with a story.
            return (files + groupImages).distinct()
        }

        private fun image(key: String) = StoryFile("$key.webp", null, "app/images/$key.webp")
    }
}

/**
 * The name a [recording] in the stories file is kept under, on the internet and on the phone: its
 * SHA-256 and extension. Stories files before format 5, as a phone may still have, give no
 * extension, as every recording was an MP3.
 */
internal fun recordingFileName(recording: JSONObject): String =
    "${recording.getString("sha256")}.${recording.optString("extension", "mp3")}"

/**
 * The manifest's path. Its v5 is the manifest's format version, which changes only when a change
 * would break apps that already read it. Every other file is named by its hash, so only the
 * manifest has a version.
 */
const val MANIFEST = "app/manifest/v5.json"

/** Held while a download runs, so one that's stopping ends before the next starts. */
private val downloading = ReentrantLock()

/**
 * Downloads the stories: the stories file that a small manifest points to, and every recording
 * it lists, into [dir], each named by its SHA-256, getting each file's bytes from [fetch], up to
 * [atOnce] together, since most of the time a small file takes is spent waiting for it to start.
 * Every recording downloads, not only those near the user, and nothing is sent but the files'
 * addresses, so downloading says nothing about where anyone is or what they've heard.
 *
 * The first stories file goes to [storiesFile] once every file it lists is there, so the
 * download [isComplete] from then on. Newer stories, once all their files are there too, wait
 * beside it until the app [switchToNewer]s, between walks, so the stories never change mid-walk.
 */
class StoryDownload(
    private val dir: File,
    private val storiesFile: File,
    private val atOnce: Int = 8,
    private val fetch: (url: String) -> InputStream,
) {

    private fun fileFor(file: StoryFile) = File(dir, file.name)

    /** Whether every story, with its recording and image, has downloaded once. */
    val isComplete: Boolean get() = storiesFile.exists()

    /**
     * How many recordings and images newer stories, found but not yet downloaded, are waiting for, such as on
     * mobile data. 0 when there are none, and before the first download is complete.
     */
    fun waitingRecordings(): Int {
        if (!isComplete) return 0
        val next = nextFile() ?: return 0
        return StoryFile.listFromJson(next.readText()).count { !fileFor(it).exists() }
    }

    /**
     * How many of the newer stories' new recordings and images the phone has, of how many, from
     * the files on the phone, so it's known between tries too. 0 of 0 when there are none, and
     * before the first download is complete.
     */
    fun updateProgress(): Pair<Int, Int> {
        if (!isComplete) return 0 to 0
        val next = nextFile() ?: return 0 to 0
        val new = newIn(StoryFile.listFromJson(next.readText()))
        return new.count { fileFor(it).exists() } to new.size
    }

    /** The stories file being downloaded, if there is one. */
    private fun nextFile(): File? =
        dir.listFiles { file -> file.name.endsWith(".json") }?.maxByOrNull { it.lastModified() }

    /**
     * Those of the [files] that the stories on the phone don't have: all of them in the first
     * download. It goes by what the stories list, not which files have downloaded, so it stays
     * the same however often a download stops and starts.
     */
    private fun newIn(files: List<StoryFile>): Set<StoryFile> {
        val had = listOf(storiesFile, newerFile).filter { it.exists() }.flatMap { StoryFile.listFromJson(it.readText()) }
        return files.toSet() - had.toSet()
    }

    /** How many stories the phone has, 0 before the first download is complete. */
    fun storyCount(): Int =
        if (isComplete) JSONObject(storiesFile.readText()).getJSONArray("stories").length() else 0

    /**
     * How far the download has got, as a percentage of the recordings and images it has, from the files on
     * the phone, so it's known between tries too. 0 before it has the stories file.
     */
    fun percentDone(): Int {
        val next = nextFile() ?: return 0
        val files = StoryFile.listFromJson(next.readText())
        return percentOf(files.count { fileFor(it).exists() }, files.size)
    }

    /** Newer stories whose recordings have all downloaded, until the app switches to them. */
    private val newerFile = File(storiesFile.parentFile, "${storiesFile.nameWithoutExtension}.newer.json")

    /** Whether newer stories have downloaded, and are waiting for the app to [switchToNewer]. */
    val newerReady: Boolean get() = newerFile.exists()

    /**
     * Switches to the newer stories, if they've downloaded, and deletes the recordings they don't
     * tell. Call it only between walks, so a walk's stories keep playing.
     */
    fun switchToNewer() {
        // If it can't, it keeps the stories it has, rather than stop a walk starting.
        if (newerFile.exists() && newerFile.renameTo(storiesFile)) deleteUnused()
    }

    /**
     * Deletes the stories files on the phone that this version of the app can't read, such as ones
     * an older version downloaded, so they download again rather than crash the app. The
     * recordings and images stay, as the new stories use most of them. It switches to newer
     * stories if only those can be read. Call it before anything else reads the stories.
     */
    fun deleteUnreadable() {
        listOfNotNull(storiesFile, newerFile, nextFile()).filter { it.exists() && !canRead(it) }.forEach { it.delete() }
        if (!isComplete) switchToNewer()
    }

    /** Whether the app can read this stories [file]. */
    private fun canRead(file: File): Boolean = try {
        Stories.read(file, dir)
        true
    } catch (e: JSONException) {
        false
    }

    /** Deletes the recordings and images the stories don't use, such as old takes. */
    private fun deleteUnused() {
        val used = StoryFile.listFromJson(storiesFile.readText()).map { it.name }.toSet()
        dir.listFiles { file -> file.extension in setOf("mp3", "ogg", "webp") && file.name !in used }?.forEach { it.delete() }
    }

    /**
     * Fetches the manifest under [baseUrl], where every file is, and, unless it points to stories
     * the phone has,
     * downloads the stories file and the recordings and images it doesn't have yet, calling [onProgress] with
     * how many files it has, of how many, after each, counting only the new ones in an update. It
     * throws an [IOException] if a file can't download, as when the connection drops, or comes with the wrong hash, keeping those it has,
     * so the next try carries on from there.
     *
     * Where it [mayDownloadRecordings] not, such as on mobile data, it stops once it has the
     * stories file, so the phone knows how many recordings wait.
     *
     * It downloads nothing more if it can't read the stories file.
     *
     * It stops as soon as [isStopped] says so, without finishing, because Android stops a long
     * background download and starts it again later, and a stopped one that carried on would run
     * beside the new one. A new one waits for it to end.
     */
    fun download(
        baseUrl: String,
        isStopped: () -> Boolean = { false },
        mayDownloadRecordings: () -> Boolean = { true },
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ) = downloading.withLock { downloadAlone(baseUrl, isStopped, mayDownloadRecordings, onProgress) }

    private fun downloadAlone(
        baseUrl: String,
        isStopped: () -> Boolean,
        mayDownloadRecordings: () -> Boolean,
        onProgress: (done: Int, total: Int) -> Unit,
    ) {
        dir.mkdirs()
        val manifest = fetch("$baseUrl/$MANIFEST").use { JSONObject(it.reader().readText()) }
        val sha256 = manifest.getJSONObject("stories").getString("sha256")
        if (listOf(storiesFile, newerFile).any { it.exists() && sha256Of(it) == sha256 }) return

        // Hash-named beside the recordings until they've all downloaded, so a stopped download
        // doesn't fetch it again.
        val next = File(dir, "$sha256.json")
        if (!next.exists() && !downloadOne("$baseUrl/app/stories/$sha256.json", sha256, next, isStopped)) return
        // Stories published by mistake in a shape the app can't read. It keeps those it has, and
        // looks again the next time it checks.
        if (!canRead(next)) {
            next.delete()
            return
        }
        // Any other is from stories the manifest has moved on from.
        dir.listFiles { file -> file.name.endsWith(".json") && file != next }?.forEach { it.delete() }
        val files = StoryFile.listFromJson(next.readText())

        val missing = files.filterNot { fileFor(it).exists() }
        if (missing.isNotEmpty() && !mayDownloadRecordings()) return
        val new = newIn(files)
        var done = new.count { it !in missing }
        onProgress(done, new.size)
        // The first to fail stops those that haven't started, and this waits for the rest to end.
        runBlocking(Dispatchers.IO.limitedParallelism(atOnce)) {
            for (file in missing) launch {
                if (isStopped() || !downloadOne("$baseUrl/${file.path}", file.sha256, fileFor(file), isStopped)) return@launch
                synchronized(new) {
                    if (file in new) done++
                    onProgress(done, new.size)
                }
            }
        }
        if (isStopped()) return
        // Switching meanwhile to stories that were waiting deletes what those don't use, which these
        // may, so the next try downloads that again.
        if (files.any { !fileFor(it).exists() }) throw IOException("Some of the stories' files have gone")
        if (storiesFile.exists()) {
            if (!next.renameTo(newerFile)) throw IOException("Couldn't keep the newer stories")
        } else {
            if (!next.renameTo(storiesFile)) throw IOException("Couldn't keep the stories")
            deleteUnused()
        }
    }

    /**
     * Downloads [url] to [target], checking it has this [sha256], if it's given, through a .part
     * file first, so a failed or stopped download never leaves a file behind. Says whether it
     * finished, rather than being stopped.
     */
    private fun downloadOne(url: String, sha256: String?, target: File, isStopped: () -> Boolean): Boolean {
        val part = File(target.parentFile, "${target.name}.part")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            fetch(url).use { input ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (isStopped()) return false
                        val read = input.read(buffer)
                        if (read < 0) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
            }
            val actual = digest.hex()
            if (sha256 != null && actual != sha256) throw IOException("$url has SHA-256 $actual, not $sha256")
            if (!part.renameTo(target)) throw IOException("Couldn't keep $url")
            return true
        } finally {
            part.delete()
        }
    }

    private fun sha256Of(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        file.inputStream().use { input ->
            val buffer = ByteArray(64 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read < 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.hex()
    }

    private fun MessageDigest.hex() = digest().joinToString("") { "%02x".format(it) }
}

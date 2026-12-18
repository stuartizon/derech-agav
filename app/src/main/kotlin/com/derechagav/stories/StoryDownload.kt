package com.derechagav.stories

import org.json.JSONObject
import java.io.Closeable
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** [done] of [total] as a percentage: 100 when there's nothing to download. */
fun percentOf(done: Int, total: Int) = if (total == 0) 100 else done * 100 / total

/** A file as it downloads: its [body], and the [etag] the server sent with it, if any. */
class Fetched(val body: InputStream, val etag: String?) : Closeable {
    override fun close() = body.close()
}

/**
 * A story's recording or picture to download: the [name] it's kept under, the [sha256] its bytes
 * have, and its [path] under the manifest's base address. A recording is named by its SHA-256. A
 * picture is named by a key made from what it's cropped from, so its [sha256] is null and it's
 * checked against the MD5 of its bytes that the server sends as its ETag instead.
 */
data class StoryFile(val name: String, val sha256: String?, val path: String) {
    companion object {
        /** The stories' recordings and pictures, from the stories file. */
        fun listFromJson(json: String): List<StoryFile> {
            val stories = JSONObject(json).getJSONArray("stories")
            return (0 until stories.length()).flatMap { i ->
                val story = stories.getJSONObject(i)
                val sha256 = story.getJSONObject("recording").getString("sha256")
                listOfNotNull(
                    StoryFile("$sha256.mp3", sha256, "app/audio/$sha256.mp3"),
                    story.optJSONObject("picture")?.getString("key")?.let { key ->
                        StoryFile("$key.webp", null, "app/images/$key.webp")
                    },
                )
            }
        }
    }
}

/**
 * The manifest's path. Its v2 is the manifest's format version, which changes only when a change
 * would break apps that already read it. Every other file is named by its hash, so only the
 * manifest has a version.
 */
const val MANIFEST = "app/manifest/v2.json"

/**
 * Downloads the stories: the stories file that a small manifest points to, and every recording
 * it lists, into [dir], each named by its SHA-256, getting each file's bytes from [fetch]. Every
 * recording downloads, not only those near the user, and nothing is sent but the files' addresses,
 * so downloading says nothing about where anyone is or what they've heard.
 *
 * The first stories file goes to [storiesFile] once every file it lists is there, so the
 * download [isComplete] from then on. Newer stories, once all their files are there too, wait
 * beside it until the app [switchToNewer]s, between walks, so the stories never change mid-walk.
 */
class StoryDownload(
    private val dir: File,
    private val storiesFile: File,
    private val fetch: (url: String) -> Fetched,
) {

    /** Where the recording with this [sha256] is, once it has downloaded. */
    fun fileFor(sha256: String) = File(dir, "$sha256.mp3")

    private fun fileFor(file: StoryFile) = File(dir, file.name)

    /** Whether every story, with its recording and picture, has downloaded once. */
    val isComplete: Boolean get() = storiesFile.exists()

    /**
     * How many recordings and pictures newer stories, found but not yet downloaded, are waiting for, such as on
     * mobile data. 0 when there are none, and before the first download is complete.
     */
    fun waitingRecordings(): Int {
        if (!isComplete) return 0
        val next = dir.listFiles { file -> file.name.endsWith(".json") }?.maxByOrNull { it.lastModified() } ?: return 0
        return StoryFile.listFromJson(next.readText()).count { !fileFor(it).exists() }
    }

    /** How many stories the phone has, 0 before the first download is complete. */
    fun storyCount(): Int =
        if (isComplete) JSONObject(storiesFile.readText()).getJSONArray("stories").length() else 0

    /**
     * How far the download has got, as a percentage of the recordings and pictures it has, from the files on
     * the phone, so it's known between tries too. 0 before it has the stories file.
     */
    fun percentDone(): Int {
        val next = dir.listFiles { file -> file.name.endsWith(".json") }?.maxByOrNull { it.lastModified() } ?: return 0
        val files = StoryFile.listFromJson(next.readText())
        return percentOf(files.count { fileFor(it).exists() }, files.size)
    }

    /** Newer stories whose recordings have all downloaded, until the app switches to them. */
    private val newerFile = File(storiesFile.parentFile, "${storiesFile.nameWithoutExtension}.newer.json")

    /**
     * Switches to the newer stories, if they've downloaded, and deletes the recordings they don't
     * tell. Call it only between walks, so a walk's stories keep playing.
     */
    fun switchToNewer() {
        // If it can't, it keeps the stories it has, rather than stop a walk starting.
        if (newerFile.exists() && newerFile.renameTo(storiesFile)) deleteUnused()
    }

    /** Deletes the recordings and pictures the stories don't use, such as old takes. */
    private fun deleteUnused() {
        val used = StoryFile.listFromJson(storiesFile.readText()).map { it.name }.toSet()
        dir.listFiles { file -> file.extension in setOf("mp3", "webp") && file.name !in used }?.forEach { it.delete() }
        File(dir, ".complete").delete() // Left by an earlier version of the app.
    }

    /**
     * Fetches the manifest under [baseUrl], where every file is, and, unless it points to stories
     * the phone has,
     * downloads the stories file and the recordings and pictures it doesn't have yet, calling [onProgress] with
     * how many files it has, of how many, after each. It throws an [IOException] if a file can't
     * download, as when the connection drops, or comes with the wrong hash, keeping those it has,
     * so the next try carries on from there.
     *
     * Where it [mayDownloadRecordings] not, such as on mobile data, it stops once it has the
     * stories file, so the phone knows how many recordings wait.
     *
     * It stops as soon as [isStopped] says so, without finishing, because Android stops a long
     * background download and starts it again later, and a stopped one that carried on would run
     * beside the new one.
     */
    fun download(
        baseUrl: String,
        isStopped: () -> Boolean = { false },
        mayDownloadRecordings: () -> Boolean = { true },
        onProgress: (done: Int, total: Int) -> Unit = { _, _ -> },
    ) {
        dir.mkdirs()
        val manifest = fetch("$baseUrl/$MANIFEST").use { JSONObject(it.body.reader().readText()) }
        val sha256 = manifest.getJSONObject("stories").getString("sha256")
        if (listOf(storiesFile, newerFile).any { it.exists() && sha256Of(it) == sha256 }) return

        // Hash-named beside the recordings until they've all downloaded, so a stopped download
        // doesn't fetch it again.
        val next = File(dir, "$sha256.json")
        if (!next.exists() && !downloadOne("$baseUrl/app/stories/$sha256.json", sha256, next, isStopped)) return
        // Any other is from stories the manifest has moved on from.
        dir.listFiles { file -> file.name.endsWith(".json") && file != next }?.forEach { it.delete() }
        val files = StoryFile.listFromJson(next.readText())

        val missing = files.filterNot { fileFor(it).exists() }
        if (missing.isNotEmpty() && !mayDownloadRecordings()) return
        var done = files.size - missing.size
        onProgress(done, files.size)
        for (file in missing) {
            if (isStopped() || !downloadOne("$baseUrl/${file.path}", file.sha256, fileFor(file), isStopped)) return
            done++
            onProgress(done, files.size)
        }
        if (storiesFile.exists()) {
            if (!next.renameTo(newerFile)) throw IOException("Couldn't keep the newer stories")
        } else {
            if (!next.renameTo(storiesFile)) throw IOException("Couldn't keep the stories")
            deleteUnused()
        }
    }

    /**
     * Downloads [url] to [target], checking it has this [sha256], or, if that's null, the MD5 the
     * server sends as its ETag, through a .part file first, so a failed or stopped download never
     * leaves a file behind. Says whether it finished, rather than being stopped.
     */
    private fun downloadOne(url: String, sha256: String?, target: File, isStopped: () -> Boolean): Boolean {
        val part = File(target.parentFile, "${target.name}.part")
        val digest = MessageDigest.getInstance(if (sha256 != null) "SHA-256" else "MD5")
        try {
            val expected = fetch(url).use { fetched ->
                part.outputStream().use { output ->
                    val buffer = ByteArray(64 * 1024)
                    while (true) {
                        if (isStopped()) return false
                        val read = fetched.body.read(buffer)
                        if (read < 0) break
                        digest.update(buffer, 0, read)
                        output.write(buffer, 0, read)
                    }
                }
                sha256 ?: fetched.etag?.trim('"')?.ifEmpty { null } ?: throw IOException("$url came with no ETag to check")
            }
            val actual = digest.hex()
            if (actual != expected) throw IOException("$url has hash $actual, not $expected")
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

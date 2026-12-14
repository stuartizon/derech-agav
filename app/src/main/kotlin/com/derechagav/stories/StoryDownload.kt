package com.derechagav.stories

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** A story's recording to download: its file's SHA-256, which also names it, and where it is. */
data class RecordingFile(val sha256: String, val url: String) {
    companion object {
        /** The stories' recordings, from the stories file. */
        fun listFromJson(json: String): List<RecordingFile> {
            val stories = JSONObject(json).getJSONArray("stories")
            return (0 until stories.length()).map { i ->
                val recording = stories.getJSONObject(i).getJSONObject("recording")
                RecordingFile(recording.getString("sha256"), recording.getString("url"))
            }
        }
    }
}

/**
 * Downloads the stories: the stories file that a small manifest points to, and every recording
 * it lists, into [dir], each named by its SHA-256, getting each file's bytes from [fetch]. Every
 * recording downloads, not only those near the user, and nothing is sent but the files' addresses,
 * so downloading says nothing about where anyone is or what they've heard.
 *
 * The stories file goes to [storiesFile] only once every recording it lists is there, so the
 * download [isComplete] from then on. When the manifest points to a newer stories file, the
 * stories the phone has stay until the newer ones' recordings have all downloaded.
 */
class StoryDownload(
    private val dir: File,
    private val storiesFile: File,
    private val fetch: (url: String) -> InputStream,
) {

    /** Where the recording with this [sha256] is, once it has downloaded. */
    fun fileFor(sha256: String) = File(dir, "$sha256.mp3")

    /** Whether every story, with its recording, has downloaded once. */
    val isComplete: Boolean get() = storiesFile.exists()

    /**
     * Fetches the manifest at [manifestUrl] and, unless it points to the stories the phone has,
     * downloads the stories file and the recordings it doesn't have yet, calling [onProgress] with
     * the percentage of recordings it has after each. It throws an [IOException] if a file can't
     * download, as when the connection drops, or comes with the wrong hash, keeping those it has,
     * so the next try carries on from there.
     *
     * It stops as soon as [isStopped] says so, without finishing, because Android stops a long
     * background download and starts it again later, and a stopped one that carried on would run
     * beside the new one.
     */
    fun download(
        manifestUrl: String,
        isStopped: () -> Boolean = { false },
        onProgress: (percent: Int) -> Unit = {},
    ) {
        dir.mkdirs()
        val manifest = fetch(manifestUrl).use { JSONObject(it.reader().readText()) }.getJSONObject("stories")
        val sha256 = manifest.getString("sha256")
        if (storiesFile.exists() && sha256Of(storiesFile) == sha256) return

        // Hash-named beside the recordings until they've all downloaded, so a stopped download
        // doesn't fetch it again.
        val next = File(dir, "$sha256.json")
        if (!next.exists() && !downloadOne(manifest.getString("url"), sha256, next, isStopped)) return
        val files = RecordingFile.listFromJson(next.readText())

        val missing = files.filterNot { fileFor(it.sha256).exists() }
        var done = files.size - missing.size
        val percent = { if (files.isEmpty()) 100 else done * 100 / files.size }
        onProgress(percent())
        for (file in missing) {
            if (isStopped() || !downloadOne(file.url, file.sha256, fileFor(file.sha256), isStopped)) return
            done++
            onProgress(percent())
        }
        if (!next.renameTo(storiesFile)) throw IOException("Couldn't keep the stories")
    }

    /**
     * Downloads [url] to [target], checking it has this [sha256], through a .part file first, so a
     * failed or stopped download never leaves a file behind. Says whether it finished, rather than
     * being stopped.
     */
    private fun downloadOne(url: String, sha256: String, target: File, isStopped: () -> Boolean): Boolean {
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
            if (actual != sha256) throw IOException("$url has SHA-256 $actual, not $sha256")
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

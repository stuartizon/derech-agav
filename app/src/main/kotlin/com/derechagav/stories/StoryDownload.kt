package com.derechagav.stories

import org.json.JSONObject
import java.io.File
import java.io.IOException
import java.io.InputStream
import java.security.MessageDigest

/** A story's recording to download: its file's SHA-256, which also names it, and where it is. */
data class RecordingFile(val sha256: String, val url: String) {
    companion object {
        /** The recordings in the list that comes with the app (pipeline/processed/recordings.json). */
        fun listFromJson(json: String): List<RecordingFile> {
            val recordings = JSONObject(json).getJSONObject("recordings")
            return recordings.keys().asSequence().map { name ->
                val recording = recordings.getJSONObject(name)
                RecordingFile(recording.getString("sha256"), recording.getString("url"))
            }.toList()
        }
    }
}

/**
 * Downloads the stories' recordings into [dir], each named by its SHA-256, getting each file's
 * bytes from [fetch]. Every recording downloads, not only those near the user, so downloading
 * says nothing about where anyone is.
 *
 * Once every recording on a list has downloaded, the download [isComplete], and it stays
 * complete when a later list adds recordings, which download quietly as they come.
 */
class StoryDownload(private val dir: File, private val fetch: (url: String) -> InputStream) {

    /** Where the recording with this [sha256] is, once it has downloaded. */
    fun fileFor(sha256: String) = File(dir, "$sha256.mp3")

    private val completeMarker = File(dir, ".complete")

    /** Whether every recording has downloaded once. */
    val isComplete: Boolean get() = completeMarker.exists()

    /**
     * Downloads the [files] it doesn't have yet, calling [onProgress] with the percentage it has
     * after each. It throws an [IOException] if one can't download, as when the connection drops,
     * or comes with the wrong hash, keeping those it has, so the next try carries on from there.
     *
     * It stops as soon as [isStopped] says so, without finishing, because Android stops a long
     * background download and starts it again later, and a stopped one that carried on would run
     * beside the new one.
     */
    fun download(
        files: List<RecordingFile>,
        isStopped: () -> Boolean = { false },
        onProgress: (percent: Int) -> Unit = {},
    ) {
        dir.mkdirs()
        val missing = files.filterNot { fileFor(it.sha256).exists() }
        var done = files.size - missing.size
        val percent = { if (files.isEmpty()) 100 else done * 100 / files.size }
        onProgress(percent())
        for (file in missing) {
            if (isStopped() || !downloadOne(file, isStopped)) return
            done++
            onProgress(percent())
        }
        completeMarker.createNewFile()
    }

    /**
     * Downloads to a .part file first, so a failed or stopped download never leaves a file behind.
     * Says whether it finished, rather than being stopped.
     */
    private fun downloadOne(file: RecordingFile, isStopped: () -> Boolean): Boolean {
        val part = File(dir, "${file.sha256}.part")
        val digest = MessageDigest.getInstance("SHA-256")
        try {
            fetch(file.url).use { input ->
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
            val actual = digest.digest().joinToString("") { "%02x".format(it) }
            if (actual != file.sha256) throw IOException("${file.url} has SHA-256 $actual, not ${file.sha256}")
            if (!part.renameTo(fileFor(file.sha256))) throw IOException("Couldn't keep ${file.url}")
            return true
        } finally {
            part.delete()
        }
    }
}

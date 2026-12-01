package com.derechagav.stories

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.speech.tts.TextToSpeech
import android.speech.tts.UtteranceProgressListener
import android.speech.tts.Voice
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.remember
import androidx.compose.ui.platform.LocalContext
import java.util.Locale

/**
 * Reads stories aloud with the phone's own text to speech, in the best installed American
 * English voice. The first test
 * app does this before the pipeline makes audio.
 */
class TextToSpeechNarrator(context: Context) : Narrator {

    private val main = Handler(Looper.getMainLooper())
    private var ready = false
    private var pending: (() -> Unit)? = null
    private var speed = 1f

    // Each speak() starts a new generation, so callbacks for what was said before are dropped.
    private var generation = 0
    private var chunkStarts = emptyMap<String, Int>()
    private var lastChunk: String? = null
    private var onProgress: (Int) -> Unit = {}
    private var onDone: () -> Unit = {}

    private val tts: TextToSpeech = TextToSpeech(context.applicationContext) { status ->
        main.post {
            if (status != TextToSpeech.SUCCESS) return@post
            tts.language = Locale.US
            bestVoice(tts.voices.orEmpty())?.let { tts.voice = it }
            tts.setSpeechRate(speed)
            tts.setOnUtteranceProgressListener(listener)
            ready = true
            pending?.invoke()
            pending = null
        }
    }

    private val listener = object : UtteranceProgressListener() {
        override fun onStart(utteranceId: String) = onMain(utteranceId) { start -> onProgress(start) }

        override fun onRangeStart(utteranceId: String, start: Int, end: Int, frame: Int) =
            onMain(utteranceId) { chunkStart -> onProgress(chunkStart + start) }

        override fun onDone(utteranceId: String) = onMain(utteranceId) {
            if (utteranceId == lastChunk) onDone()
        }

        @Deprecated("Deprecated in Java")
        override fun onError(utteranceId: String) = onDone(utteranceId)
    }

    /** Runs [action] on the main thread with the chunk's offset, if it's from the latest speak(). */
    private fun onMain(utteranceId: String, action: (Int) -> Unit) {
        main.post { chunkStarts[utteranceId]?.let(action) }
    }

    override fun speak(text: String, from: Int, intro: String?, onProgress: (Int) -> Unit, onDone: () -> Unit) {
        generation++
        val chunks = speechChunks(text, maxLength = TextToSpeech.getMaxSpeechInputLength() - 1, from = from)
        chunkStarts = chunks.associate { (start, _) -> "$generation:$start" to start }
        lastChunk = chunks.lastOrNull()?.let { (start, _) -> "$generation:$start" }
        this.onProgress = onProgress
        this.onDone = onDone
        val say = {
            tts.stop()
            // The intro isn't part of the text, so its callbacks don't move the progress.
            if (intro != null) {
                tts.speak(intro, TextToSpeech.QUEUE_ADD, null, "$generation:intro")
                tts.playSilentUtterance(INTRO_PAUSE_MS, TextToSpeech.QUEUE_ADD, "$generation:pause")
            }
            for ((start, chunk) in chunks) {
                tts.speak(chunk, TextToSpeech.QUEUE_ADD, null, "$generation:$start")
            }
        }
        if (ready) say() else pending = say
    }

    override fun setSpeed(speed: Float) {
        this.speed = speed
        if (ready) tts.setSpeechRate(speed)
    }

    override fun stop() {
        generation++
        chunkStarts = emptyMap()
        lastChunk = null
        pending = null
        if (ready) tts.stop()
    }

    /** Frees the text to speech engine. The narrator can't be used after this. */
    fun shutdown() {
        stop()
        tts.shutdown()
    }
}

/** The pause between a story's intro and its text, in milliseconds. */
private const val INTRO_PAUSE_MS = 700L

/**
 * The best of the phone's [voices] for the stories: the highest quality American English voice
 * that's installed and works offline, or null to leave the engine's default.
 */
fun bestVoice(voices: Set<Voice>): Voice? = voices
    .filter { it.locale == Locale.US }
    .filter { !it.isNetworkConnectionRequired }
    .filter { TextToSpeech.Engine.KEY_FEATURE_NOT_INSTALLED !in it.features.orEmpty() }
    .maxByOrNull { it.quality }

/** A [TextToSpeechNarrator] for as long as the composition that remembers it. */
@Composable
fun rememberTextToSpeechNarrator(): Narrator {
    val context = LocalContext.current
    val narrator = remember(context) { TextToSpeechNarrator(context) }
    DisposableEffect(narrator) { onDispose { narrator.shutdown() } }
    return narrator
}

/**
 * Splits [text], from the character at [from], into chunks of at most [maxLength] characters for
 * text to speech, which limits how much it takes at once. Chunks end after a sentence where
 * possible, otherwise after a space. Each comes with its offset in [text].
 */
fun speechChunks(text: String, maxLength: Int, from: Int = 0): List<Pair<Int, String>> {
    val chunks = mutableListOf<Pair<Int, String>>()
    var start = from
    while (start < text.length) {
        var end = minOf(start + maxLength, text.length)
        if (end < text.length) {
            val window = text.substring(start, end + 1)
            val sentence = Regex("""[.!?]\s""").findAll(window).lastOrNull()?.let { it.range.last + 1 }
            val space = window.lastIndexOf(' ').takeIf { it > 0 }?.let { it + 1 }
            val cut = sentence ?: space
            if (cut != null) end = start + minOf(cut, maxLength)
        }
        chunks += start to text.substring(start, end)
        start = end
    }
    return chunks
}

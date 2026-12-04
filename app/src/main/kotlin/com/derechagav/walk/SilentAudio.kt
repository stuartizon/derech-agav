package com.derechagav.walk

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import android.os.Handler
import android.os.Looper

/**
 * Plays half a second of silence from the app itself, so that earbud and headphone buttons come
 * to the app. Android sends them to the app that last played audio, but the phone's text to
 * speech plays its audio from the speech engine, not from the app, so without this they'd go to
 * whichever music app played last. Stories recorded as audio files, played by the app, won't need
 * it.
 */
fun playSilence() {
    val samples = ShortArray(SAMPLE_RATE / 2)
    val track = AudioTrack.Builder()
        .setAudioAttributes(
            AudioAttributes.Builder()
                .setUsage(AudioAttributes.USAGE_MEDIA)
                .setContentType(AudioAttributes.CONTENT_TYPE_SPEECH)
                .build(),
        )
        .setAudioFormat(
            AudioFormat.Builder()
                .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                .setSampleRate(SAMPLE_RATE)
                .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                .build(),
        )
        .setTransferMode(AudioTrack.MODE_STATIC)
        .setBufferSizeInBytes(samples.size * 2)
        .build()
    // A phone that can't play it now just leaves the buttons where they were.
    if (track.state != AudioTrack.STATE_INITIALIZED) {
        track.release()
        return
    }
    track.write(samples, 0, samples.size)
    track.play()
    Handler(Looper.getMainLooper()).postDelayed(track::release, 1_000L)
}

private const val SAMPLE_RATE = 8_000

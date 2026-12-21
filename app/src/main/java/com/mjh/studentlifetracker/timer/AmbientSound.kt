package com.mjh.studentlifetracker.timer

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.random.Random

/** Generates soft brown noise on the fly — fully offline, no audio assets needed. */
object AmbientSound {
    @Volatile private var running = false

    fun start() {
        if (running) return
        running = true
        Thread {
            val sr = 22050
            val min = AudioTrack.getMinBufferSize(sr, AudioFormat.CHANNEL_OUT_MONO, AudioFormat.ENCODING_PCM_16BIT)
            val track = AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC).build()
                )
                .setAudioFormat(
                    AudioFormat.Builder().setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(sr).setChannelMask(AudioFormat.CHANNEL_OUT_MONO).build()
                )
                .setBufferSizeInBytes(maxOf(min, 8192))
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
            track.play()
            val buf = ShortArray(2048)
            var last = 0.0
            while (running) {
                for (i in buf.indices) {
                    val w = Random.nextDouble() * 2 - 1
                    last = (last + 0.02 * w) / 1.02
                    buf[i] = (last * 4.0 * 32767).toInt().coerceIn(-32768, 32767).toShort()
                }
                track.write(buf, 0, buf.size)
            }
            track.stop()
            track.release()
        }.start()
    }

    fun stop() { running = false }
}

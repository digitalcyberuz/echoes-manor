package com.example.echoesmanor.ui.game

import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioTrack
import kotlin.concurrent.thread
import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin

object SoundEffects {
  fun playSpawn(enabled: Boolean) {
    if (!enabled) return
    playNotes(listOf(523.25 to 55))
  }

  fun playMerge(enabled: Boolean) {
    if (!enabled) return
    playNotes(listOf(587.33 to 55, 783.99 to 80))
  }

  fun playSuccess(enabled: Boolean) {
    if (!enabled) return
    playNotes(listOf(523.25 to 60, 659.25 to 60, 783.99 to 75, 1046.50 to 120))
  }

  private fun playNotes(notes: List<Pair<Double, Int>>) {
    thread(isDaemon = true) {
      runCatching {
        val sampleRate = 22050
        val totalSamples = notes.sumOf { (sampleRate * it.second) / 1000 }
        val pcm = ShortArray(totalSamples)
        var cursor = 0
        for ((freq, durationMs) in notes) {
          val count = (sampleRate * durationMs) / 1000
          for (i in 0 until count) {
            val t = i.toDouble() / sampleRate
            val env = exp(-5.0 * i / count)
            val sample = sin(2.0 * PI * freq * t) * env * 0.35
            pcm[cursor++] = (sample * Short.MAX_VALUE).toInt().toShort()
          }
        }
        val minBuf = AudioTrack.getMinBufferSize(
          sampleRate,
          AudioFormat.CHANNEL_OUT_MONO,
          AudioFormat.ENCODING_PCM_16BIT,
        )
        val track = AudioTrack.Builder()
          .setAudioAttributes(
            AudioAttributes.Builder()
              .setUsage(AudioAttributes.USAGE_GAME)
              .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
              .build(),
          )
          .setAudioFormat(
            AudioFormat.Builder()
              .setSampleRate(sampleRate)
              .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
              .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
              .build(),
          )
          .setTransferMode(AudioTrack.MODE_STATIC)
          .setBufferSizeInBytes(maxOf(minBuf, pcm.size * 2))
          .build()
        track.write(pcm, 0, pcm.size)
        track.play()
        Thread.sleep(notes.sumOf { it.second }.toLong() + 40L)
        track.release()
      }
    }
  }
}

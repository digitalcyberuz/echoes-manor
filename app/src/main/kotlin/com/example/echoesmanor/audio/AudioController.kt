package com.example.echoesmanor.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFocusRequest
import android.media.AudioManager
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import androidx.annotation.RawRes
import androidx.lifecycle.DefaultLifecycleObserver
import androidx.lifecycle.LifecycleOwner
import com.example.echoesmanor.R
import java.util.concurrent.ConcurrentHashMap

enum class SoundEffect(@RawRes val rawResId: Int) {
  MERGE_POP(R.raw.sfx_merge_pop),
  MERGE_HIGH(R.raw.sfx_merge_high),
  CRATE_CRACK(R.raw.sfx_crate_crack),
  SPAWN_TAP(R.raw.sfx_spawn_tap),
  COOK_START(R.raw.sfx_cook_start),
  COOK_READY(R.raw.sfx_cook_ready),
  ORDER_SERVE(R.raw.sfx_order_serve),
  STAR_CHIME(R.raw.sfx_star_chime),
  CLUE_PIN(R.raw.sfx_clue_pin),
  BUTTON_TAP(R.raw.sfx_button_tap),
  LEVEL_UP(R.raw.sfx_level_up),
  COBWEB_CLEAR(R.raw.sfx_cobweb_clear),
  UI_DENIED(R.raw.sfx_ui_denied),
}

/**
 * Low-latency SoundPool SFX + lifecycle-safe looping MediaPlayer BGM controller.
 * Thread-safe, zero unmanaged daemon threads, respects AudioFocus & user volume toggles.
 */
class AudioController(
  context: Context,
) : DefaultLifecycleObserver {

  private val appContext = context.applicationContext
  private val audioManager = appContext.getSystemService(Context.AUDIO_SERVICE) as? AudioManager

  private val soundPool: SoundPool
  private val soundIds = ConcurrentHashMap<SoundEffect, Int>()
  private val loadedSampleIds = ConcurrentHashMap.newKeySet<Int>()

  private var mediaPlayer: MediaPlayer? = null
  private var bgmPrepared = false
  private var isForeground = false
  private var hasAudioFocus = false
  private var isReleased = false

  @Volatile var sfxEnabled: Boolean = true
  @Volatile var bgmEnabled: Boolean = true
    private set
  @Volatile var sfxVolume: Float = 0.85f
    private set
  @Volatile var bgmVolume: Float = 0.45f
    private set

  private val pentatonicPitches = floatArrayOf(1.00f, 1.06f, 1.12f, 1.20f, 1.26f, 1.34f, 1.42f)

  private val focusListener =
    AudioManager.OnAudioFocusChangeListener { focusChange ->
      when (focusChange) {
        AudioManager.AUDIOFOCUS_GAIN -> {
          hasAudioFocus = true
          applyBgmGain(bgmVolume)
          if (isForeground && bgmEnabled) startBgmInternal()
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK -> {
          applyBgmGain(bgmVolume * 0.35f)
        }
        AudioManager.AUDIOFOCUS_LOSS_TRANSIENT -> {
          hasAudioFocus = false
          pauseBgmInternal()
        }
        AudioManager.AUDIOFOCUS_LOSS -> {
          hasAudioFocus = false
          pauseBgmInternal()
        }
      }
    }

  private val focusRequest: AudioFocusRequest =
    AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
      .setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build(),
      )
      .setOnAudioFocusChangeListener(focusListener)
      .build()

  init {
    val attrs =
      AudioAttributes.Builder()
        .setUsage(AudioAttributes.USAGE_GAME)
        .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
        .build()

    soundPool =
      SoundPool.Builder()
        .setMaxStreams(8)
        .setAudioAttributes(attrs)
        .build()

    soundPool.setOnLoadCompleteListener { _, sampleId, status ->
      if (status == 0) {
        loadedSampleIds.add(sampleId)
      }
    }

    SoundEffect.entries.forEach { effect ->
      runCatching {
        val sampleId = soundPool.load(appContext, effect.rawResId, 1)
        if (sampleId != 0) {
          soundIds[effect] = sampleId
        }
      }
    }
  }

  fun play(effect: SoundEffect, rate: Float = 1.0f, volumeScale: Float = 1.0f) {
    if (isReleased || !sfxEnabled || sfxVolume <= 0.01f) return
    val sampleId = soundIds[effect] ?: return
    if (!loadedSampleIds.contains(sampleId)) return
    val vol = (sfxVolume * volumeScale).coerceIn(0f, 1f)
    val clampedRate = rate.coerceIn(0.5f, 2.0f)
    soundPool.play(sampleId, vol, vol, 1, 0, clampedRate)
  }

  fun playMerge(resultingLevel: Int) {
    val idx = (resultingLevel - 1).coerceIn(0, pentatonicPitches.lastIndex)
    val pitch = pentatonicPitches[idx]
    val effect = if (resultingLevel >= 5) SoundEffect.MERGE_HIGH else SoundEffect.MERGE_POP
    play(effect, rate = pitch)
  }

  fun playSpawn(jitterSeed: Int = 0) {
    val offset = ((jitterSeed and 7) - 3) * 0.015f
    play(SoundEffect.SPAWN_TAP, rate = 1.0f + offset)
  }

  fun playCrateCrack(broken: Boolean) {
    play(SoundEffect.CRATE_CRACK, rate = if (broken) 1.10f else 0.95f)
  }

  fun playCookStart() = play(SoundEffect.COOK_START)

  fun playCookReady() = play(SoundEffect.COOK_READY)

  fun playOrderServe() = play(SoundEffect.ORDER_SERVE)

  fun playStarChime() = play(SoundEffect.STAR_CHIME)

  fun playCluePin() = play(SoundEffect.CLUE_PIN)

  fun playButtonTap() = play(SoundEffect.BUTTON_TAP, volumeScale = 0.75f)

  fun playLevelUp() = play(SoundEffect.LEVEL_UP)

  fun playCobwebClear() = play(SoundEffect.COBWEB_CLEAR)

  fun playUiDenied() = play(SoundEffect.UI_DENIED, volumeScale = 0.85f)

  fun setSfxVolume(volume: Float) {
    sfxVolume = volume.coerceIn(0f, 1f)
  }

  fun setBgmVolume(volume: Float) {
    bgmVolume = volume.coerceIn(0f, 1f)
    applyBgmGain(bgmVolume)
  }

  fun setBgmEnabled(enabled: Boolean) {
    bgmEnabled = enabled
    if (enabled && isForeground) {
      startBgm()
    } else {
      pauseBgmInternal()
    }
  }

  fun startBgm() {
    if (isReleased || !bgmEnabled) return
    requestFocusIfNeeded()
    if (hasAudioFocus) {
      startBgmInternal()
    }
  }

  fun pauseBgm() {
    pauseBgmInternal()
  }

  override fun onStart(owner: LifecycleOwner) {
    isForeground = true
    if (bgmEnabled) startBgm()
  }

  override fun onStop(owner: LifecycleOwner) {
    isForeground = false
    pauseBgmInternal()
    abandonFocus()
  }

  override fun onDestroy(owner: LifecycleOwner) {
    release()
  }

  fun release() {
    if (isReleased) return
    isReleased = true
    abandonFocus()
    runCatching {
      mediaPlayer?.let { mp ->
        if (mp.isPlaying) mp.stop()
        mp.release()
      }
    }
    mediaPlayer = null
    bgmPrepared = false
    runCatching { soundPool.release() }
    soundIds.clear()
    loadedSampleIds.clear()
  }

  private fun requestFocusIfNeeded() {
    if (hasAudioFocus) return
    val result = audioManager?.requestAudioFocus(focusRequest)
    hasAudioFocus = (result == AudioManager.AUDIOFOCUS_REQUEST_GRANTED || audioManager == null)
  }

  private fun abandonFocus() {
    if (hasAudioFocus) {
      audioManager?.abandonAudioFocusRequest(focusRequest)
      hasAudioFocus = false
    }
  }

  private fun startBgmInternal() {
    if (isReleased || !bgmEnabled) return
    runCatching {
      val mp = ensureMediaPlayer() ?: return
      applyBgmGain(bgmVolume)
      if (bgmPrepared && !mp.isPlaying) {
        mp.start()
      }
    }
  }

  private fun pauseBgmInternal() {
    runCatching {
      mediaPlayer?.let { mp ->
        if (bgmPrepared && mp.isPlaying) {
          mp.pause()
        }
      }
    }
  }

  private fun applyBgmGain(volume: Float) {
    val v = volume.coerceIn(0f, 1f)
    runCatching {
      if (bgmPrepared) {
        mediaPlayer?.setVolume(v, v)
      }
    }
  }

  private fun ensureMediaPlayer(): MediaPlayer? {
    mediaPlayer?.let { return it }
    return runCatching {
      val mp = MediaPlayer.create(appContext, R.raw.bgm_courtyard) ?: return null
      mp.isLooping = true
      mp.setAudioAttributes(
        AudioAttributes.Builder()
          .setUsage(AudioAttributes.USAGE_GAME)
          .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
          .build(),
      )
      mp.setVolume(bgmVolume, bgmVolume)
      bgmPrepared = true
      mediaPlayer = mp
      mp
    }.getOrNull()
  }
}

/**
 * Tiered Android haptic feedback helper using VibrationEffect (API 26+).
 * Safe no-op on devices without vibrator hardware or when disabled by user.
 */
class HapticController(
  context: Context,
) {
  private val vibrator: Vibrator? =
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
      val vm = context.applicationContext.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
      vm?.defaultVibrator
    } else {
      @Suppress("DEPRECATION")
      context.applicationContext.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
    }

  @Volatile var enabled: Boolean = true

  fun tick() = vibrateOneShot(10L, 65)

  fun snap() = vibrateOneShot(12L, 105)

  fun merge(resultingLevel: Int) {
    if (resultingLevel >= 5) {
      vibrateWaveform(longArrayOf(0L, 18L, 30L, 28L), intArrayOf(0, 145, 0, 210))
    } else {
      vibrateOneShot(20L, 140)
    }
  }

  fun crateCrack() = vibrateWaveform(longArrayOf(0L, 18L, 28L, 26L), intArrayOf(0, 150, 0, 200))

  fun orderServe() = vibrateWaveform(longArrayOf(0L, 15L, 35L, 20L, 35L, 32L), intArrayOf(0, 90, 0, 150, 0, 220))

  fun celebrate() = orderServe()

  fun denied() = vibrateOneShot(16L, 55)

  private fun vibrateOneShot(durationMs: Long, amplitude: Int) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return
    runCatching {
      val safeAmp = if (vib.hasAmplitudeControl()) amplitude.coerceIn(1, 255) else VibrationEffect.DEFAULT_AMPLITUDE
      vib.vibrate(VibrationEffect.createOneShot(durationMs, safeAmp))
    }
  }

  private fun vibrateWaveform(timings: LongArray, amplitudes: IntArray) {
    if (!enabled) return
    val vib = vibrator ?: return
    if (!vib.hasVibrator()) return
    runCatching {
      if (vib.hasAmplitudeControl()) {
        vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
      } else {
        vib.vibrate(VibrationEffect.createWaveform(timings, -1))
      }
    }
  }
}

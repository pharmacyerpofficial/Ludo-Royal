package com.example.audio

import android.content.Context
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.media.SoundPool
import android.os.Build
import android.os.VibrationEffect
import android.os.Vibrator
import android.os.VibratorManager
import com.example.game.PlayerColor
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.Executors
import java.util.concurrent.atomic.AtomicBoolean
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.exp
import kotlin.math.sin

class SoundEngine(context: Context? = null) {

  private enum class SfxKey {
    TAP,
    HOP,
    DICE_ROLL,
    DICE_LAND,
    DICE_LAND_SIX,
    EXIT_YARD,
    SAFE_LAND,
    CAPTURE,
    PENALTY,
    GOAL_REACH,
    WIN_FANFARE,
    EMOTE_POP,
    REMATCH_READY,
    BUBBLE_POP,
  }

  @Volatile
  var isMuted: Boolean = false

  @Volatile
  var isMusicEnabled: Boolean = false
    set(value) {
      if (field == value) return
      field = value
      syncMusicPlayback()
    }

  @Volatile
  var isVibrationEnabled: Boolean = true

  val musicLoopDurationMs: Long = AMBIENT_NOTE_FREQS.size.toLong() * AMBIENT_STEP_MS.toLong()

  private val appContext = context?.applicationContext
  private val released = AtomicBoolean(false)

  private val vibrator: Vibrator? by lazy {
    val ctx = appContext ?: return@lazy null
    runCatching {
      if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) {
        val manager = ctx.getSystemService(Context.VIBRATOR_MANAGER_SERVICE) as? VibratorManager
        manager?.defaultVibrator
      } else {
        @Suppress("DEPRECATION")
        ctx.getSystemService(Context.VIBRATOR_SERVICE) as? Vibrator
      }
    }.getOrNull()
  }

  private val audioExecutor = Executors.newSingleThreadExecutor { runnable ->
    Thread(runnable, "LudoAudioEngine").apply { isDaemon = true }
  }

  private val sampleRate = 44100
  private val sfxDir: File? by lazy {
    appContext?.let { File(it.cacheDir, "ludo_sfx_v4").apply { mkdirs() } }
  }

  private var soundPool: SoundPool? = null
  private val soundIds = ConcurrentHashMap<SfxKey, Int>()
  private val loadedSampleIds = ConcurrentHashMap.newKeySet<Int>()
  private var mediaPlayer: MediaPlayer? = null
  private var musicPausedByApp = false

  @Volatile
  private var pendingInitialSeekMs: Int = 0

  init {
    if (appContext != null) {
      audioExecutor.execute {
        initializeSoundPool()
      }
    }
  }

  fun playDiceRoll() = playSfx(SfxKey.DICE_ROLL)

  fun playDiceLand(isSix: Boolean = false) {
    playSfx(if (isSix) SfxKey.DICE_LAND_SIX else SfxKey.DICE_LAND)
    if (isSix) {
      vibrate(durationMs = 38L, amplitude = 120)
    } else {
      vibrate(durationMs = 24L, amplitude = 85)
    }
  }

  fun playHop(step: Int = 0) {
    val pitchRate = (1.0f + step.coerceIn(0, 6) * 0.055f).coerceIn(0.8f, 1.5f)
    playSfx(SfxKey.HOP, rate = pitchRate)
  }

  fun playExitYard() {
    playSfx(SfxKey.EXIT_YARD)
    vibrate(durationMs = 22L, amplitude = 80)
  }

  fun playSafeLand() = playSfx(SfxKey.SAFE_LAND)

  fun playCapture(capturedCount: Int = 1) {
    val rate = if (capturedCount >= 2) 1.12f else 1.0f
    playSfx(SfxKey.CAPTURE, rate = rate)
    if (capturedCount >= 2) {
      playSfx(SfxKey.SAFE_LAND, rate = 1.24f)
    }
    vibrateWaveform(
      timings = longArrayOf(0L, 45L, 50L, 70L),
      amplitudes = intArrayOf(0, 180, 0, 235),
      fallbackDurationMs = 75L,
      fallbackAmplitude = 210,
    )
  }

  fun playPenalty() {
    playSfx(SfxKey.PENALTY)
    vibrate(durationMs = 60L, amplitude = 175)
  }

  fun playGoalReach() {
    playSfx(SfxKey.GOAL_REACH)
    vibrate(durationMs = 50L, amplitude = 150)
  }

  fun playWinFanfare() {
    playSfx(SfxKey.WIN_FANFARE)
    vibrate(durationMs = 120L, amplitude = 210)
  }

  fun playUiTap() {
    playSfx(SfxKey.BUBBLE_POP)
    vibrate(durationMs = 12L, amplitude = 45)
  }

  fun playBubblePop() {
    // Slight random pitch variation makes rapid toy-box taps feel lively and tactile.
    val rate = 0.94f + (System.nanoTime() % 13) * 0.012f
    playSfx(SfxKey.BUBBLE_POP, rate = rate)
    vibrate(durationMs = 10L, amplitude = 36)
  }

  @Suppress("UNUSED_PARAMETER")
  fun playTurnCue(color: PlayerColor) {
    playSfx(SfxKey.TAP)
  }

  fun playEmotePop() {
    playSfx(SfxKey.EMOTE_POP)
    vibrate(durationMs = 16L, amplitude = 60)
  }

  fun playRematchReady() {
    playSfx(SfxKey.REMATCH_READY)
    vibrate(durationMs = 30L, amplitude = 110)
  }

  /**
   * Aligns local MediaPlayer playback phase to a shared master clock timeline so two
   * Bluetooth-connected devices chime on the exact same beat and chord.
   */
  fun syncMusicToMasterTimeline(
    anchorMasterMs: Long,
    masterNowMs: Long,
    trackDurationMs: Long = musicLoopDurationMs,
    forceSnap: Boolean = false,
  ) {
    if (appContext == null || released.get() || audioExecutor.isShutdown) return
    val duration = trackDurationMs.coerceAtLeast(1000L)
    val callLocalMs = android.os.SystemClock.elapsedRealtime()
    pendingInitialSeekMs = computeSyncTargetPositionMs(anchorMasterMs, masterNowMs, duration)

    runCatching {
      audioExecutor.execute {
        if (released.get() || !isMusicEnabled) return@execute
        val compensatedMasterNow = masterNowMs + (android.os.SystemClock.elapsedRealtime() - callLocalMs).coerceAtLeast(0L)
        val initialTarget = computeSyncTargetPositionMs(anchorMasterMs, compensatedMasterNow, duration)
        pendingInitialSeekMs = initialTarget
        startOrResumeMusic(initialSeekMs = initialTarget)
        val player = mediaPlayer ?: return@execute
        runCatching {
          val settledMasterNow = masterNowMs + (android.os.SystemClock.elapsedRealtime() - callLocalMs).coerceAtLeast(0L)
          val exactTargetMs = computeSyncTargetPositionMs(anchorMasterMs, settledMasterNow, duration)
          val currentPos = player.currentPosition.toLong().coerceAtLeast(0L) % duration
          val circularDiff = computeCircularPhaseDriftMs(currentPos, exactTargetMs.toLong(), duration)
          if (forceSnap || circularDiff > 45L) {
            seekCompat(player, exactTargetMs)
          }
        }
      }
    }
  }

  fun release() {
    if (!released.compareAndSet(false, true)) return
    isMusicEnabled = false
    runCatching {
      audioExecutor.execute {
        runCatching { mediaPlayer?.stop() }
        runCatching { mediaPlayer?.release() }
        mediaPlayer = null
        runCatching { soundPool?.release() }
        soundPool = null
        soundIds.clear()
        loadedSampleIds.clear()
      }
      audioExecutor.shutdown()
    }
  }

  private fun vibrate(durationMs: Long, amplitude: Int) {
    if (!isVibrationEnabled) return
    val vib = vibrator ?: return
    if (audioExecutor.isShutdown) return
    runCatching {
      audioExecutor.execute {
        runCatching {
          if (!vib.hasVibrator()) return@execute
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createOneShot(durationMs, amplitude.coerceIn(1, 255)))
          } else {
            @Suppress("DEPRECATION")
            vib.vibrate(durationMs)
          }
        }
      }
    }
  }

  private fun vibrateWaveform(
    timings: LongArray,
    amplitudes: IntArray,
    fallbackDurationMs: Long,
    fallbackAmplitude: Int,
  ) {
    if (!isVibrationEnabled) return
    val vib = vibrator ?: return
    if (audioExecutor.isShutdown) return
    runCatching {
      audioExecutor.execute {
        runCatching {
          if (!vib.hasVibrator()) return@execute
          if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            vib.vibrate(VibrationEffect.createWaveform(timings, amplitudes, -1))
          } else {
            vibrate(fallbackDurationMs, fallbackAmplitude)
          }
        }
      }
    }
  }

  private fun initializeSoundPool() {
    if (released.get()) return
    val dir = sfxDir ?: return
    runCatching {
      val pool = SoundPool.Builder()
        .setMaxStreams(6)
        .setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
            .build(),
        )
        .build()

      pool.setOnLoadCompleteListener { _, sampleId, status ->
        if (status == 0) {
          loadedSampleIds.add(sampleId)
        }
      }
      soundPool = pool

      SfxKey.entries.forEach { key ->
        if (released.get()) return@forEach
        val file = ensureWavFile(dir, "${key.name.lowercase()}.wav") { synthForKey(key) }
        val id = pool.load(file.absolutePath, 1)
        if (id > 0) {
          soundIds[key] = id
        }
      }
    }
  }

  private fun playSfx(key: SfxKey, rate: Float = 1.0f) {
    if (isMuted || released.get() || appContext == null || audioExecutor.isShutdown) return
    val pool = soundPool ?: return
    val sampleId = soundIds[key] ?: return
    if (!loadedSampleIds.contains(sampleId)) return
    runCatching {
      audioExecutor.execute {
        if (!isMuted && !released.get()) {
          runCatching { pool.play(sampleId, 1f, 1f, 1, 0, rate) }
        }
      }
    }
  }

  private fun syncMusicPlayback() {
    if (appContext == null || audioExecutor.isShutdown) return
    runCatching {
      audioExecutor.execute {
        val shouldPlay = isMusicEnabled && !released.get()
        if (shouldPlay) {
          startOrResumeMusic(initialSeekMs = pendingInitialSeekMs)
        } else {
          pauseMusic()
        }
      }
    }
  }

  private fun seekCompat(player: MediaPlayer, posMs: Int) {
    val safePos = posMs.coerceAtLeast(0)
    if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
      player.seekTo(safePos.toLong(), MediaPlayer.SEEK_CLOSEST)
    } else {
      player.seekTo(safePos)
    }
  }

  private fun startOrResumeMusic(initialSeekMs: Int = 0) {
    val dir = sfxDir ?: return
    runCatching {
      val existing = mediaPlayer
      if (existing != null) {
        if (!existing.isPlaying) {
          if (initialSeekMs > 0) {
            seekCompat(existing, initialSeekMs)
          }
          existing.start()
          musicPausedByApp = false
        }
        return
      }

      val musicFile = ensureWavFile(dir, "ambient_loop.wav") { synthAmbientLoop() }
      val player = MediaPlayer().apply {
        setAudioAttributes(
          AudioAttributes.Builder()
            .setUsage(AudioAttributes.USAGE_GAME)
            .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
            .build(),
        )
        isLooping = true
        setDataSource(musicFile.absolutePath)
        setOnErrorListener { mp, _, _ ->
          runCatching { mp.release() }
          if (mediaPlayer === mp) {
            mediaPlayer = null
          }
          if (isMusicEnabled && !released.get()) {
            syncMusicPlayback()
          }
          true
        }
        prepare()
      }
      if (isMusicEnabled && !released.get()) {
        val targetSeek = pendingInitialSeekMs.takeIf { it > 0 } ?: initialSeekMs
        if (targetSeek > 0) {
          seekCompat(player, targetSeek)
        }
        player.start()
        mediaPlayer = player
        musicPausedByApp = false
      } else {
        player.release()
      }
    }
  }

  private fun pauseMusic() {
    val player = mediaPlayer ?: return
    runCatching {
      if (player.isPlaying) {
        player.pause()
        musicPausedByApp = true
      }
    }
  }

  private fun synthForKey(key: SfxKey): ShortArray = when (key) {
    SfxKey.TAP -> synthTone(freqStart = 420.0, freqEnd = 320.0, durationMs = 30, gain = 0.16)
    SfxKey.HOP -> synthTone(freqStart = 540.0, freqEnd = 680.0, durationMs = 55, gain = 0.25)
    SfxKey.DICE_ROLL -> synthDiceRattle()
    SfxKey.DICE_LAND -> synthDiceLand(isSix = false)
    SfxKey.DICE_LAND_SIX -> synthDiceLand(isSix = true)
    SfxKey.EXIT_YARD -> synthNotes(listOf(523.25 to 70, 783.99 to 110), gain = 0.30)
    SfxKey.SAFE_LAND -> synthNotes(listOf(659.25 to 65, 987.77 to 130), gain = 0.26)
    SfxKey.CAPTURE -> synthCaptureCelebration()
    SfxKey.PENALTY -> synthTone(freqStart = 520.0, freqEnd = 130.0, durationMs = 210, gain = 0.40)
    SfxKey.GOAL_REACH -> synthGoalCelebration()
    SfxKey.WIN_FANFARE -> synthVictoryFanfare()
    SfxKey.EMOTE_POP -> synthTone(freqStart = 660.0, freqEnd = 990.0, durationMs = 75, gain = 0.24)
    SfxKey.REMATCH_READY -> synthNotes(listOf(587.33 to 70, 880.0 to 130), gain = 0.28)
    SfxKey.BUBBLE_POP -> synthBubblePop()
  }

  private fun synthBubblePop(): ShortArray {
    // Playful cartoon bubble-pop: quick upward exponential sine chirp with soft glassy decay.
    val durationMs = 58
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = 300.0 + 760.0 * (1.0 - exp(-6.8 * t))
      phase += 2.0 * PI * freq / sampleRate
      val attack = (i / (sampleRate * 0.004)).coerceAtMost(1.0)
      val decay = exp(-7.2 * t)
      val wave = 0.88 * sin(phase) + 0.12 * sin(phase * 2.0)
      val sample = (wave * attack * decay * 0.24 * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun ensureWavFile(dir: File, fileName: String, pcmProvider: () -> ShortArray): File {
    val file = File(dir, fileName)
    if (file.exists() && file.length() > 44L) {
      return file
    }
    val pcm = pcmProvider()
    val wavBytes = encodeWav(pcm, sampleRate)
    val tmp = File(dir, "$fileName.tmp")
    FileOutputStream(tmp).use { fos ->
      fos.write(wavBytes)
    }
    if (!tmp.renameTo(file)) {
      file.writeBytes(wavBytes)
      tmp.delete()
    }
    return file
  }

  private fun encodeWav(pcm: ShortArray, rate: Int): ByteArray {
    val dataSize = pcm.size * 2
    val out = ByteArrayOutputStream(44 + dataSize)

    fun writeAscii(s: String) {
      s.forEach { out.write(it.code) }
    }

    fun writeIntLE(v: Int) {
      out.write(v and 0xFF)
      out.write((v ushr 8) and 0xFF)
      out.write((v ushr 16) and 0xFF)
      out.write((v ushr 24) and 0xFF)
    }

    fun writeShortLE(v: Int) {
      out.write(v and 0xFF)
      out.write((v ushr 8) and 0xFF)
    }

    writeAscii("RIFF")
    writeIntLE(36 + dataSize)
    writeAscii("WAVE")
    writeAscii("fmt ")
    writeIntLE(16) // PCM subchunk size
    writeShortLE(1) // PCM format
    writeShortLE(1) // Mono
    writeIntLE(rate)
    writeIntLE(rate * 2) // Byte rate
    writeShortLE(2) // Block align
    writeShortLE(16) // Bits per sample
    writeAscii("data")
    writeIntLE(dataSize)

    for (sample in pcm) {
      val s = sample.toInt()
      out.write(s and 0xFF)
      out.write((s ushr 8) and 0xFF)
    }
    return out.toByteArray()
  }

  private fun synthAmbientLoop(): ShortArray {
    // Gentle C-major pentatonic tabletop chime progression (8 bars, ~7.2s seamless loop)
    val pattern = AMBIENT_NOTE_FREQS
    val stepMs = AMBIENT_STEP_MS
    val stepSamples = (sampleRate * stepMs) / 1000
    val out = ShortArray(pattern.size * stepSamples)
    pattern.forEachIndexed { idx, freq ->
      val offset = idx * stepSamples
      var phase = 0.0
      for (i in 0 until stepSamples) {
        val t = i.toDouble() / stepSamples
        phase += 2.0 * PI * freq / sampleRate
        val attack = (i / (sampleRate * 0.03)).coerceAtMost(1.0)
        val decay = exp(-3.4 * t)
        val wave = 0.85 * sin(phase) + 0.15 * sin(phase * 0.5)
        val sample = (wave * attack * decay * 0.065 * Short.MAX_VALUE).toInt()
        out[offset + i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
      }
    }
    return out
  }

  private fun synthTone(
    freqStart: Double,
    freqEnd: Double,
    durationMs: Int,
    gain: Double,
  ): ShortArray {
    val count = (sampleRate * durationMs) / 1000
    val out = ShortArray(count)
    var phase = 0.0
    for (i in 0 until count) {
      val t = i.toDouble() / count
      val freq = freqStart + (freqEnd - freqStart) * t
      phase += 2.0 * PI * freq / sampleRate
      val attack = (i / (sampleRate * 0.005)).coerceAtMost(1.0)
      val decay = exp(-4.5 * t)
      val wave = 0.78 * sin(phase) + 0.22 * sin(phase * 2.0)
      val sample = (wave * attack * decay * gain * Short.MAX_VALUE).toInt()
      out[i] = sample.coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthNotes(notes: List<Pair<Double, Int>>, gain: Double): ShortArray {
    val segments = notes.map { (freq, ms) ->
      synthTone(freq, freq * 1.01, ms, gain)
    }
    val total = segments.sumOf { it.size }
    val out = ShortArray(total)
    var offset = 0
    for (seg in segments) {
      seg.copyInto(out, offset)
      offset += seg.size
    }
    return out
  }

  private fun synthDiceRattle(): ShortArray {
    // Decelerating tabletop tumble clicks over ~680ms
    val clicks = listOf(
      Triple(320.0, 20, 22),
      Triple(390.0, 20, 26),
      Triple(300.0, 22, 34),
      Triple(440.0, 24, 46),
      Triple(350.0, 24, 62),
      Triple(470.0, 26, 84),
      Triple(310.0, 28, 0),
    )
    val parts = clicks.map { (f, ms, gapMs) ->
      synthTone(f, f * 0.68, ms, 0.25) to ((sampleRate * gapMs) / 1000)
    }
    val total = parts.sumOf { it.first.size + it.second }
    val out = ShortArray(total)
    var offset = 0
    parts.forEach { (tone, gapSamples) ->
      tone.copyInto(out, offset)
      offset += tone.size + gapSamples
    }
    return out
  }

  private fun synthDiceLand(isSix: Boolean): ShortArray {
    val thud = synthTone(freqStart = 240.0, freqEnd = 95.0, durationMs = 58, gain = 0.36)
    if (!isSix) return thud
    val shimmer = synthNotes(listOf(659.25 to 60, 987.77 to 120), gain = 0.28)
    val out = ShortArray(thud.size + shimmer.size)
    thud.copyInto(out, 0)
    shimmer.copyInto(out, thud.size)
    return out
  }

  private fun synthCaptureCelebration(): ShortArray {
    // Punchy stomp impact followed by a bright celebratory ascending chime sparkle.
    val impact = synthTone(freqStart = 380.0, freqEnd = 115.0, durationMs = 72, gain = 0.40)
    val chime = synthNotes(
      listOf(
        523.25 to 58,
        659.25 to 60,
        783.99 to 65,
        1046.50 to 165,
      ),
      gain = 0.34,
    )
    val out = ShortArray(impact.size + chime.size)
    impact.copyInto(out, 0)
    chime.copyInto(out, impact.size)
    // Add crisp shimmering harmonic bloom over the top C6 note for extra celebration.
    val shimmerStart = impact.size + (sampleRate * 183) / 1000
    val shimmerLen = (sampleRate * 145) / 1000
    var phase = 0.0
    for (i in 0 until shimmerLen) {
      val idx = shimmerStart + i
      if (idx >= out.size) break
      val t = i.toDouble() / shimmerLen
      phase += 2.0 * PI * 1567.98 / sampleRate
      val env = (i / (sampleRate * 0.008)).coerceAtMost(1.0) * exp(-4.8 * t)
      val added = (sin(phase) * env * 0.14 * Short.MAX_VALUE).toInt()
      out[idx] = (out[idx].toInt() + added).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return out
  }

  private fun synthGoalCelebration(): ShortArray {
    // Ascending major chord arpeggio topped with a bright shimmering harmonic crown tone.
    val base = synthNotes(
      listOf(
        523.25 to 72,
        659.25 to 72,
        783.99 to 78,
        1046.50 to 120,
        1318.51 to 210,
      ),
      gain = 0.34,
    )
    val shimmerStart = (sampleRate * 222) / 1000
    val shimmerLen = (sampleRate * 240) / 1000
    var phase = 0.0
    for (i in 0 until shimmerLen) {
      val idx = shimmerStart + i
      if (idx >= base.size) break
      val t = i.toDouble() / shimmerLen
      phase += 2.0 * PI * 1567.98 / sampleRate
      val env = (i / (sampleRate * 0.01)).coerceAtMost(1.0) * exp(-3.8 * t)
      val added = (sin(phase) * env * 0.16 * Short.MAX_VALUE).toInt()
      base[idx] = (base[idx].toInt() + added).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return base
  }

  private fun synthVictoryFanfare(): ShortArray {
    // Triumphant royal brass-style fanfare resolving on a sustained sparkling C-major chord.
    val lead = synthNotes(
      listOf(
        523.25 to 105,
        659.25 to 105,
        783.99 to 105,
        1046.50 to 230,
        783.99 to 95,
        1046.50 to 420,
      ),
      gain = 0.35,
    )
    // Layer warm fifth + third harmony onto the final celebratory chord sustain.
    val chordStart = (sampleRate * 640) / 1000
    val chordLen = (sampleRate * 410) / 1000
    var pE = 0.0
    var pG = 0.0
    for (i in 0 until chordLen) {
      val idx = chordStart + i
      if (idx >= lead.size) break
      val t = i.toDouble() / chordLen
      pE += 2.0 * PI * 659.25 / sampleRate
      pG += 2.0 * PI * 783.99 / sampleRate
      val env = (i / (sampleRate * 0.012)).coerceAtMost(1.0) * exp(-2.9 * t)
      val added = ((0.55 * sin(pE) + 0.55 * sin(pG)) * env * 0.15 * Short.MAX_VALUE).toInt()
      lead[idx] = (lead[idx].toInt() + added).coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt()).toShort()
    }
    return lead
  }

  companion object {
    private val AMBIENT_NOTE_FREQS = listOf(
      261.63, 329.63, 392.00, 523.25,
      392.00, 329.63, 293.66, 392.00,
      220.00, 329.63, 392.00, 440.00,
      349.23, 329.63, 293.66, 261.63,
    )
    private const val AMBIENT_STEP_MS = 450

    fun computeSyncTargetPositionMs(
      anchorMasterMs: Long,
      masterNowMs: Long,
      trackDurationMs: Long,
    ): Int {
      val duration = trackDurationMs.coerceAtLeast(1000L)
      val rawElapsed = masterNowMs - anchorMasterMs
      val mod = ((rawElapsed % duration) + duration) % duration
      return mod.toInt().coerceIn(0, (duration - 1L).toInt())
    }

    fun computeCircularPhaseDriftMs(
      currentPosMs: Long,
      targetPosMs: Long,
      trackDurationMs: Long,
    ): Long {
      val duration = trackDurationMs.coerceAtLeast(1000L)
      val cur = ((currentPosMs % duration) + duration) % duration
      val tgt = ((targetPosMs % duration) + duration) % duration
      val diff = abs(cur - tgt)
      return minOf(diff, duration - diff)
    }
  }
}

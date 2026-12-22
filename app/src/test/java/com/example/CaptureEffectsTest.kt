package com.example

import com.example.audio.SoundEngine
import com.example.game.PlayerColor
import com.example.ui.CaptureBurstState
import com.example.ui.ParticleShape
import com.example.ui.buildCaptureParticles
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class CaptureEffectsTest {

  @Test
  fun `single opponent capture generates deterministic rich celebration particles`() {
    val first = buildCaptureParticles(seed = 42L, capturedCount = 1, isCelebration = true)
    val second = buildCaptureParticles(seed = 42L, capturedCount = 1, isCelebration = true)

    assertEquals(first, second)
    assertEquals(26, first.size)
    val shapes = first.map { it.shape }.toSet()
    assertTrue(shapes.contains(ParticleShape.STAR))
    assertTrue(shapes.contains(ParticleShape.CONFETTI))
    assertTrue(shapes.contains(ParticleShape.DIAMOND))
    assertTrue(first.all { it.sizeFactor > 0f && it.speedFactor > 0f && it.fadeStart in 0f..1f })
  }

  @Test
  fun `multi capture scales particle count and speed boost`() {
    val single = buildCaptureParticles(seed = 99L, capturedCount = 1, isCelebration = true)
    val multi = buildCaptureParticles(seed = 99L, capturedCount = 2, isCelebration = true)

    assertTrue(multi.size > single.size)
    assertEquals(38, multi.size)
    assertTrue(multi.map { it.speedFactor }.average() > single.map { it.speedFactor }.average())
  }

  @Test
  fun `non celebratory penalty produces minimal spark burst`() {
    val penalty = buildCaptureParticles(seed = 7L, capturedCount = 1, isCelebration = false)
    assertEquals(8, penalty.size)
    assertTrue(penalty.all { it.shape == ParticleShape.SPARK })
  }

  @Test
  fun `CaptureBurstState defaults preserve backwards compatibility`() {
    val state = CaptureBurstState(x = 0.5f, y = 0.5f, victimColor = PlayerColor.RED, id = 123L)
    assertEquals(PlayerColor.RED, state.attackerColor)
    assertEquals(1, state.capturedCount)
    assertTrue(state.isCelebration)

    val penalty = state.copy(isCelebration = false)
    assertFalse(penalty.isCelebration)
  }

  @Test
  fun `SoundEngine capture and penalty triggers are safe without Android context`() {
    val engine = SoundEngine(context = null)
    engine.playCapture()
    engine.playCapture(capturedCount = 2)
    engine.playPenalty()
    engine.isMuted = true
    engine.isVibrationEnabled = false
    engine.playCapture(capturedCount = 3)
    engine.playPenalty()
    engine.release()
  }
}

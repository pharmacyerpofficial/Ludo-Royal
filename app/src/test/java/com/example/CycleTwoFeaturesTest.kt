package com.example

import com.example.data.QuickChatCatalog
import com.example.ui.BotReactionEvent
import com.example.ui.BotReactionHelper
import com.example.ui.LudoGameUiState
import com.example.ui.formatReplayRelativeAge
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class CycleTwoFeaturesTest {

  @Test
  fun scaleDelayForSpeed_normalModeReturnsOriginal() {
    assertEquals(420L, BotReactionHelper.scaleDelayForSpeed(420L, isFastMode = false))
    assertEquals(55L, BotReactionHelper.scaleDelayForSpeed(55L, isFastMode = false))
  }

  @Test
  fun scaleDelayForSpeed_fastModeHalvesWithFloor() {
    assertEquals(210L, BotReactionHelper.scaleDelayForSpeed(420L, isFastMode = true))
    assertEquals(70L, BotReactionHelper.scaleDelayForSpeed(140L, isFastMode = true))
    assertEquals(35L, BotReactionHelper.scaleDelayForSpeed(55L, isFastMode = true))
    assertEquals(35L, BotReactionHelper.scaleDelayForSpeed(20L, isFastMode = true))
  }

  @Test
  fun chooseBotReaction_winEventAlwaysTriggersValidPreset() {
    val validIds = QuickChatCatalog.PRESETS.map { it.id }.toSet()
    val rng = Random(42)
    repeat(20) {
      val preset = BotReactionHelper.chooseBotReaction(BotReactionEvent.WON_MATCH, rng)
      assertNotNull(preset)
      assertTrue(preset!!.id in validIds)
    }
  }

  @Test
  fun chooseBotReaction_allEventsReturnValidPresetsWhenTriggered() {
    val validIds = QuickChatCatalog.PRESETS.map { it.id }.toSet()
    val rng = Random(7)
    var totalTriggered = 0
    BotReactionEvent.entries.forEach { event ->
      repeat(25) {
        val preset = BotReactionHelper.chooseBotReaction(event, rng)
        if (preset != null) {
          totalTriggered++
          assertTrue(preset.id in validIds)
        }
      }
    }
    assertTrue("Expected bots to react on some events", totalTriggered > 0)
  }

  @Test
  fun formatReplayRelativeAge_formatsRangesCleanly() {
    val now = 1_700_000_000_000L
    assertEquals("Recent", formatReplayRelativeAge(0L, now))
    assertEquals("Just now", formatReplayRelativeAge(now - 15_000L, now))
    assertEquals("3m ago", formatReplayRelativeAge(now - 3 * 60_000L, now))
    assertEquals("2h ago", formatReplayRelativeAge(now - 2 * 3_600_000L, now))
    assertEquals("4d ago", formatReplayRelativeAge(now - 4 * 86_400_000L, now))
  }

  @Test
  fun gameUiState_defaultsToNormalSpeed() {
    assertEquals(false, LudoGameUiState().isFastSpeed)
  }
}

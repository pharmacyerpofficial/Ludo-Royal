package com.example

import com.example.data.LudoStats
import com.example.data.MatchReplay
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.ui.MatchConfigBuilder
import com.example.ui.MatchStatsAnalytics
import com.example.ui.QuickPlayMode
import com.example.ui.QuickRulePreset
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class CycleThreeFeaturesTest {

  @Test
  fun matchConfigBuilder_buildsExpectedQuickPlayPresets() {
    val blitz = MatchConfigBuilder.buildQuickPlayConfig(QuickPlayMode.BOTS, QuickRulePreset.BLITZ, "Sam")
    assertNotNull(blitz)
    assertEquals(4, blitz!!.playerCount)
    assertEquals(2, blitz.rules.tokensPerPlayer)
    assertTrue(blitz.rules.needOneOrSixToLeaveHome)
    assertEquals("Sam", blitz.seats.first().name)

    val pnp = MatchConfigBuilder.buildQuickPlayConfig(QuickPlayMode.PASS_AND_PLAY, QuickRulePreset.CAPTURE_RUSH, "Alex")
    assertNotNull(pnp)
    assertEquals(2, pnp!!.playerCount)
    assertEquals(3, pnp.rules.tokensPerPlayer)
    assertEquals(false, pnp.rules.exactRollToCenter)

    assertNull(MatchConfigBuilder.buildQuickPlayConfig(QuickPlayMode.ONLINE, QuickRulePreset.CLASSIC, "Alex"))
    assertNull(MatchConfigBuilder.buildQuickPlayConfig(QuickPlayMode.BLUETOOTH, QuickRulePreset.CLASSIC, "Alex"))
  }

  @Test
  fun matchConfigBuilder_appliesEquippedTokenStyleToPrimaryHumanOnly() {
    val base = MatchConfig(
      playerCount = 3,
      seats = MatchConfig.defaultSeats().mapIndexed { idx, s ->
        if (idx == 0) s.copy(isBot = false) else s.copy(isBot = true)
      },
    )
    val styled = MatchConfigBuilder.applyPrimaryHumanTokenStyle(base, "token_crown_gold")
    assertEquals("token_crown_gold", styled.seats[0].tokenStyleId)
    assertEquals("token_classic", styled.seats[1].tokenStyleId)
  }

  @Test
  fun matchConfigBuilder_formatsReplayModeLabels() {
    assertEquals(
      "Coin Cup • Final",
      MatchConfigBuilder.buildReplayModeLabel(true, false, "Final", false, true, false),
    )
    assertEquals(
      "vs Bots",
      MatchConfigBuilder.buildReplayModeLabel(false, false, null, false, false, false, hasAi = true, hasHuman = true),
    )
    assertEquals(
      "Pass & Play",
      MatchConfigBuilder.buildReplayModeLabel(false, false, null, false, false, false, hasAi = false, hasHuman = true),
    )
  }

  @Test
  fun matchStatsAnalytics_computesStreaksAndRatesFromRealReplays() {
    val human = PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Sam", isAi = false)
    val bot = PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Bot", isAi = true)
    fun replay(id: String, turns: Int, winner: PlayerColor) = MatchReplay(
      matchId = id,
      recordedAtMillis = 1_700_000_000_000L,
      modeLabel = "4P Classic",
      players = listOf(human, bot),
      rules = LudoRules.classic(),
      winningColors = listOf(winner),
      standings = emptyList(),
      totalTurns = turns,
      frames = emptyList(),
    )

    val stats = LudoStats(gamesPlayed = 4, gamesWon = 3, totalCaptures = 6, profileName = "Sam")
    val replays = listOf(
      replay("m4", 20, PlayerColor.RED),   // W (newest)
      replay("m3", 24, PlayerColor.RED),   // W
      replay("m2", 30, PlayerColor.GREEN), // L
      replay("m1", 26, PlayerColor.RED),   // W
    )

    val trend = MatchStatsAnalytics.compute(stats, replays, "Sam")
    assertEquals(75, trend.winRatePercent)
    assertEquals(1.5f, trend.avgCapturesPerMatch, 0.01f)
    assertEquals(25, trend.avgTurnsPerReplay)
    assertEquals(2, trend.currentWinStreak)
    assertEquals(2, trend.bestWinStreak)
    assertEquals(listOf(true, true, false, true), trend.recentForm)
  }

  @Test
  fun matchStatsAnalytics_formatsDurationAndTopCapturer() {
    assertEquals("45s", MatchStatsAnalytics.formatMatchDuration(45))
    assertEquals("2m 5s", MatchStatsAnalytics.formatMatchDuration(125))
    assertNull(MatchStatsAnalytics.topCapturer(mapOf(PlayerColor.RED to 0, PlayerColor.BLUE to 0)))
    assertEquals(
      PlayerColor.YELLOW to 4,
      MatchStatsAnalytics.topCapturer(mapOf(PlayerColor.RED to 1, PlayerColor.YELLOW to 4)),
    )
  }
}

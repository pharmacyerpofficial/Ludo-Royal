package com.example

import androidx.compose.ui.Alignment
import com.example.data.AchievementsCatalog
import com.example.data.RankRewardProgress
import com.example.game.PlayerColor
import com.example.ui.BurstKind
import com.example.ui.CaptureBurstState
import com.example.ui.ClubChestGoals
import com.example.ui.ParticleShape
import com.example.ui.buildCaptureParticles
import com.example.ui.emoteAlignmentForSeat
import com.example.ui.nextTrophyRoadProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class UpgradeFeaturesTest {

  @Test
  fun `goal reach burst generates 32 rich star-heavy particles`() {
    val particles = buildCaptureParticles(
      seed = 101L,
      capturedCount = 1,
      isCelebration = true,
      kind = BurstKind.GOAL,
    )
    assertEquals(32, particles.size)
    assertTrue(particles.count { it.shape == ParticleShape.STAR } >= 10)
    assertTrue(particles.all { it.sizeFactor > 0f && it.speedFactor > 0f })

    val burst = CaptureBurstState(
      x = 0.5f,
      y = 0.5f,
      victimColor = PlayerColor.GREEN,
      id = 55L,
      kind = BurstKind.GOAL,
    )
    assertEquals(BurstKind.GOAL, burst.kind)
  }

  @Test
  fun `emote bubble alignment maps cleanly for 4-player and 6-player boards`() {
    assertEquals(Alignment.TopStart, emoteAlignmentForSeat(0, PlayerColor.RED, isHexBoard = false))
    assertEquals(Alignment.TopEnd, emoteAlignmentForSeat(1, PlayerColor.GREEN, isHexBoard = false))
    assertEquals(Alignment.BottomEnd, emoteAlignmentForSeat(2, PlayerColor.YELLOW, isHexBoard = false))
    assertEquals(Alignment.BottomStart, emoteAlignmentForSeat(3, PlayerColor.BLUE, isHexBoard = false))

    assertEquals(Alignment.TopStart, emoteAlignmentForSeat(0, PlayerColor.CYAN, isHexBoard = true))
    assertEquals(Alignment.BottomCenter, emoteAlignmentForSeat(4, PlayerColor.BLUE, isHexBoard = true))
    assertEquals(Alignment.BottomEnd, emoteAlignmentForSeat(5, PlayerColor.YELLOW, isHexBoard = true))
  }

  @Test
  fun `club chest goal progression evaluates tiers accurately`() {
    val start = ClubChestGoals.evaluate(0)
    assertNull(start.unlockedTier)
    assertEquals(500, start.nextTier?.targetTrophies)
    assertEquals(0f, start.progressFraction, 0.001f)
    assertFalse(start.isMaxed)

    val midSilver = ClubChestGoals.evaluate(1000)
    assertEquals(1, midSilver.unlockedTier?.level)
    assertEquals(2, midSilver.nextTier?.level)
    assertEquals(500, midSilver.trophiesToNext)
    assertEquals(0.5f, midSilver.progressFraction, 0.001f)

    val maxed = ClubChestGoals.evaluate(18000)
    assertTrue(maxed.isMaxed)
    assertNull(maxed.nextTier)
    assertEquals(1f, maxed.progressFraction, 0.001f)
  }

  @Test
  fun `trophy road prioritizes claimable milestone then next locked milestone`() {
    val specs = AchievementsCatalog.RANK_REWARDS
    val fresh = specs.map { spec ->
      RankRewardProgress(spec = spec, currentTrophies = 120, currentGames = 1, claimed = false)
    }
    val nextLocked = nextTrophyRoadProgress(fresh)
    assertNotNull(nextLocked)
    assertEquals("rank_silver_1", nextLocked?.spec?.id)

    val claimableList = specs.map { spec ->
      RankRewardProgress(spec = spec, currentTrophies = 400, currentGames = 5, claimed = false)
    }
    val claimable = nextTrophyRoadProgress(claimableList)
    assertTrue(claimable?.canClaim == true)
    assertEquals("rank_silver_1", claimable?.spec?.id)

    val afterClaimList = specs.map { spec ->
      RankRewardProgress(
        spec = spec,
        currentTrophies = 400,
        currentGames = 5,
        claimed = spec.id == "rank_silver_1",
      )
    }
    val afterClaim = nextTrophyRoadProgress(afterClaimList)
    assertEquals("rank_gold_1", afterClaim?.spec?.id)
  }
}

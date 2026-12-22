package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.AchievementsCatalog
import com.example.data.LudoStats
import com.example.data.RankRewardProgress
import com.example.data.RankRewardSpec
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.ToyboxAmberDropShadow
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.ToyboxSunnyGold
import com.example.ui.theme.ToyboxSunnyGoldFill
import com.example.ui.theme.ToyboxVanillaCream
import com.example.ui.theme.VibgyorProgressBar

data class ClubChestTier(
  val level: Int,
  val title: String,
  val targetTrophies: Int,
)

data class ClubChestStatus(
  val currentTrophies: Int,
  val unlockedTier: ClubChestTier?,
  val nextTier: ClubChestTier?,
  val progressFraction: Float,
  val trophiesToNext: Int,
  val isMaxed: Boolean,
)

object ClubChestGoals {
  val TIERS: List<ClubChestTier> = listOf(
    ClubChestTier(level = 1, title = "Bronze Chest", targetTrophies = 500),
    ClubChestTier(level = 2, title = "Silver Chest", targetTrophies = 1_500),
    ClubChestTier(level = 3, title = "Gold Chest", targetTrophies = 3_500),
    ClubChestTier(level = 4, title = "Emerald Chest", targetTrophies = 7_500),
    ClubChestTier(level = 5, title = "Royal Crown Chest", targetTrophies = 15_000),
  )

  fun evaluate(totalTrophies: Int): ClubChestStatus {
    val safeTrophies = totalTrophies.coerceAtLeast(0)
    val unlocked = TIERS.lastOrNull { safeTrophies >= it.targetTrophies }
    val next = TIERS.firstOrNull { safeTrophies < it.targetTrophies }
    if (next == null) {
      return ClubChestStatus(
        currentTrophies = safeTrophies,
        unlockedTier = unlocked,
        nextTier = null,
        progressFraction = 1f,
        trophiesToNext = 0,
        isMaxed = true,
      )
    }
    val prevTarget = unlocked?.targetTrophies ?: 0
    val span = (next.targetTrophies - prevTarget).coerceAtLeast(1)
    val fraction = ((safeTrophies - prevTarget).toFloat() / span.toFloat()).coerceIn(0f, 1f)
    return ClubChestStatus(
      currentTrophies = safeTrophies,
      unlockedTier = unlocked,
      nextTier = next,
      progressFraction = fraction,
      trophiesToNext = (next.targetTrophies - safeTrophies).coerceAtLeast(0),
      isMaxed = false,
    )
  }
}

fun nextTrophyRoadProgress(items: List<RankRewardProgress>): RankRewardProgress? {
  return items.firstOrNull { it.canClaim }
    ?: items.firstOrNull { !it.isUnlocked }
    ?: items.lastOrNull()
}

@Composable
internal fun TrophyRoadSection(
  stats: LudoStats,
  onClaimRankReward: (RankRewardSpec) -> Unit,
  modifier: Modifier = Modifier,
) {
  val items = remember(stats.leagueTrophies, stats.quickOnlinePlayed, stats.claimedRankRewardIds) {
    AchievementsCatalog.rankRewardProgressList(stats)
  }
  val focus = remember(items) { nextTrophyRoadProgress(items) }
  val claimableCount = remember(items) { items.count { it.canClaim } }
  val trophies = stats.leagueTrophies.coerceAtLeast(0)

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("hub_trophy_road_card"),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = ToyboxPuffyWhite),
    elevation = CardDefaults.cardElevation(defaultElevation = 4.dp),
    border = BorderStroke(4.dp, if (claimableCount > 0) MintSuccess else ToyboxSunnyGold),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(GoldAccent.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "Trophy road",
              tint = GoldAccent,
              modifier = Modifier.size(20.dp),
            )
          }
          Column {
            Text(
              text = "Trophy Road",
              style = MaterialTheme.typography.titleSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.ExtraBold,
            )
            val subtitle = when {
              claimableCount > 0 -> "$claimableCount reward${if (claimableCount == 1) "" else "s"} ready to claim!"
              focus != null && !focus.isUnlocked && trophies >= focus.spec.minTrophies ->
                "${focus.currentGames} / ${focus.spec.minGames} online games for ${focus.spec.tierTitle}"
              focus != null && !focus.isUnlocked -> "$trophies / ${focus.spec.minTrophies} to ${focus.spec.tierTitle}"
              else -> "All Trophy Road milestones reached!"
            }
            Text(
              text = subtitle,
              style = MaterialTheme.typography.labelSmall,
              color = if (claimableCount > 0) MintSuccess else ArenaTextSecondary,
              fontWeight = if (claimableCount > 0) FontWeight.Bold else FontWeight.Normal,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
        ) {
          Text(
            text = "$trophies",
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            fontWeight = FontWeight.ExtraBold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 5.dp),
          )
        }
      }

      if (focus != null) {
        val ratio = (trophies.toFloat() / focus.spec.minTrophies.coerceAtLeast(1).toFloat()).coerceIn(0f, 1f)
        VibgyorProgressBar(
          progress = ratio,
          height = 14.dp,
          segments = 7,
        )
      }

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        items.forEach { progress ->
          TrophyRoadMilestoneChip(
            progress = progress,
            onClaim = { onClaimRankReward(progress.spec) },
          )
        }
      }
    }
  }
}

@Composable
private fun TrophyRoadMilestoneChip(
  progress: RankRewardProgress,
  onClaim: () -> Unit,
) {
  val spec = progress.spec
  val borderColor = when {
    progress.canClaim -> MintSuccess
    progress.claimed -> GoldAccent.copy(alpha = 0.6f)
    else -> ArenaOutline
  }
  val bgColor = when {
    progress.canClaim -> MintSuccess.copy(alpha = 0.14f)
    progress.claimed -> GoldAccent.copy(alpha = 0.10f)
    else -> ArenaSurfaceElevated
  }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = bgColor,
    border = BorderStroke(1.dp, borderColor),
    modifier = Modifier
      .width(124.dp)
      .testTag("trophy_road_node_${spec.id}"),
  ) {
    Column(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        Icon(
          imageVector = when {
            progress.claimed -> Icons.Rounded.CheckCircle
            progress.canClaim -> Icons.Rounded.EmojiEvents
            else -> Icons.Rounded.Lock
          },
          contentDescription = null,
          tint = when {
            progress.claimed -> GoldAccent
            progress.canClaim -> MintSuccess
            else -> ArenaTextSecondary
          },
          modifier = Modifier.size(14.dp),
        )
        Text(
          text = spec.tierTitle,
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }

      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(3.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.MonetizationOn,
          contentDescription = null,
          tint = GoldAccent,
          modifier = Modifier.size(13.dp),
        )
        Text(
          text = "+${spec.rewardCoins}",
          style = MaterialTheme.typography.labelSmall,
          color = GoldAccent,
          fontWeight = FontWeight.ExtraBold,
        )
      }

      if (progress.canClaim) {
        Button(
          onClick = onClaim,
          shape = RoundedCornerShape(10.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = MintSuccess,
            contentColor = Color(0xFF06210E),
          ),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("trophy_road_claim_${spec.id}"),
        ) {
          Text(
            text = "CLAIM",
            style = MaterialTheme.typography.labelSmall,
            fontWeight = FontWeight.Black,
            maxLines = 1,
          )
        }
      } else {
        Text(
          text = when {
            progress.claimed -> "Claimed"
            progress.currentTrophies >= spec.minTrophies && progress.currentGames < spec.minGames ->
              "${progress.currentGames}/${spec.minGames} games"
            else -> "${spec.minTrophies} Trophies"
          },
          style = MaterialTheme.typography.labelSmall,
          color = if (progress.claimed) GoldAccent else ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }
  }
}

@Composable
internal fun ClubChestGoalCard(
  totalTrophies: Int,
  memberCount: Int,
  modifier: Modifier = Modifier,
) {
  val status = remember(totalTrophies) { ClubChestGoals.evaluate(totalTrophies) }
  val accentColor = if (status.isMaxed || (status.unlockedTier != null)) MintSuccess else GoldAccent

  Surface(
    shape = RoundedCornerShape(20.dp),
    color = ToyboxPuffyWhite,
    border = BorderStroke(3.dp, ToyboxSunnyGold),
    modifier = modifier
      .fillMaxWidth()
      .testTag("club_chest_goal_card"),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .background(
          Brush.horizontalGradient(
            colors = listOf(Color(0xFFFFFBEB), ToyboxVanillaCream),
          ),
        )
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Box(
            modifier = Modifier
              .size(34.dp)
              .clip(CircleShape)
              .background(accentColor.copy(alpha = 0.18f)),
            contentAlignment = Alignment.Center,
          ) {
            Icon(
              imageVector = Icons.Rounded.Shield,
              contentDescription = "Club chest goal",
              tint = accentColor,
              modifier = Modifier.size(19.dp),
            )
          }
          Column {
            Text(
              text = "Club Chest Goal",
              style = MaterialTheme.typography.titleSmall,
              color = GoldAccent,
              fontWeight = FontWeight.ExtraBold,
            )
            val statusLine = when {
              status.isMaxed -> "Max Tier Reached • Royal Crown Chest!"
              status.nextTier != null -> "${status.trophiesToNext} more trophies to ${status.nextTier.title}"
              else -> "Climb together with $memberCount members"
            }
            Text(
              text = statusLine,
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
          }
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = accentColor.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, accentColor.copy(alpha = 0.5f)),
        ) {
          Text(
            text = if (status.isMaxed) "MAX" else "LV ${status.nextTier?.level ?: 1}",
            style = MaterialTheme.typography.labelSmall,
            color = accentColor,
            fontWeight = FontWeight.Black,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          )
        }
      }

      VibgyorProgressBar(
        progress = status.progressFraction,
        height = 14.dp,
        segments = 7,
      )

      val pct = (status.progressFraction * 100f).toInt().coerceIn(0, 100)
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Text(
          text = "Club Total: ${status.currentTrophies} Trophies",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.SemiBold,
        )
        Text(
          text = if (status.nextTier != null) "$pct% • Goal ${status.nextTier.targetTrophies}" else "All 5 Tiers Unlocked",
          style = MaterialTheme.typography.labelSmall,
          color = accentColor,
          fontWeight = FontWeight.Bold,
        )
      }

      Spacer(modifier = Modifier.height(2.dp))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(4.dp),
      ) {
        ClubChestGoals.TIERS.forEach { tier ->
          val reached = status.currentTrophies >= tier.targetTrophies
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = if (reached) MintSuccess.copy(alpha = 0.25f) else Color.White.copy(alpha = 0.08f),
            border = BorderStroke(1.dp, if (reached) MintSuccess.copy(alpha = 0.8f) else Color.White.copy(alpha = 0.14f)),
            modifier = Modifier.weight(1f),
          ) {
            Box(
              contentAlignment = Alignment.Center,
              modifier = Modifier.padding(vertical = 3.dp),
            ) {
              Text(
                text = "T${tier.level}",
                style = MaterialTheme.typography.labelSmall,
                color = if (reached) MintSuccess else ArenaTextSecondary,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }
    }
  }
}

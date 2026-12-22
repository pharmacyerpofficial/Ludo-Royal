package com.example.ui

import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.tween
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.DeleteOutline
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.KeyboardArrowUp
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.clipPath
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.R
import com.example.data.LeagueFamily
import com.example.data.LudoLeagueSystem
import com.example.data.LudoStats
import com.example.data.MatchReplay
import com.example.data.RankRewardSpec
import com.example.game.PlayerColor
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GoldContainer
import com.example.ui.theme.GoldInk
import com.example.ui.theme.GoldInkDeep
import com.example.ui.theme.LeaguePalette
import com.example.ui.theme.LilitaOneFontFamily
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.ToyboxGoldHighlight
import com.example.ui.theme.ToyboxGoldLip
import com.example.ui.theme.ToyboxPanel
import com.example.ui.theme.ToyboxPanelBorder
import com.example.ui.theme.ToyboxPanelBottom
import com.example.ui.theme.ToyboxPanelTop
import com.example.ui.theme.ToyboxPuffyIceBlue
import com.example.ui.theme.ToyboxPuffyLip
import com.example.ui.theme.ToyboxPuffyWhite
import com.example.ui.theme.ToyboxShadowNavy
import com.example.ui.theme.ToyboxStickerInk
import com.example.ui.theme.darkenColor
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

@Composable
fun StatsContent(
  stats: LudoStats,
  onRequestResetStats: () -> Unit,
  onClaimRankReward: (RankRewardSpec) -> Unit = {},
  recentReplays: List<MatchReplay> = emptyList(),
  onOpenReplay: (MatchReplay) -> Unit = {},
  modifier: Modifier = Modifier,
) {
  Column(
    modifier = modifier.fillMaxWidth(),
    verticalArrangement = Arrangement.spacedBy(14.dp),
  ) {
    LeagueOverviewCard(stats = stats)

    StatsTrendsCard(
      stats = stats,
      recentReplays = recentReplays,
    )

    MatchHistorySection(
      replays = recentReplays,
      onOpenReplay = onOpenReplay,
    )

    RankRewardsSection(
      stats = stats,
      onClaimRankReward = onClaimRankReward,
    )

    if (stats.quickOnlinePlayed == 0) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurfaceElevated),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(12.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(32.dp),
          )
          Column(modifier = Modifier.weight(1f)) {
            Text(
              text = "Start Your Ranked Climb",
              style = MaterialTheme.typography.titleMedium,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "Play Online Random Match to earn Rank Trophies & Coins, or join Coin Cups for prize pots!",
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextSecondary,
            )
          }
        }
      }
    }

    Text(
      text = "Online Career Stats",
      style = MaterialTheme.typography.titleMedium,
      color = GoldAccent,
      fontWeight = FontWeight.Bold,
    )

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      StatMetricCard(
        label = "Online Matches",
        value = "${stats.gamesPlayed}",
        accent = ArenaTextPrimary,
        modifier = Modifier.weight(1f),
      )
      StatMetricCard(
        label = "Online Wins",
        value = "${stats.gamesWon}",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      StatMetricCard(
        label = "Online Captures",
        value = "${stats.totalCaptures}",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
      StatMetricCard(
        label = "Online Sixes",
        value = "${stats.totalSixes}",
        accent = PlayerColor.BLUE.palette().highlight,
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      StatMetricCard(
        label = "Best Win Streak",
        value = "${stats.bestWinStreak}",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
      StatMetricCard(
        label = "Fastest Online Win",
        value = if (stats.fastestWinTurns > 0) "${stats.fastestWinTurns} turns" else "—",
        accent = MintSuccess,
        modifier = Modifier.weight(1f),
      )
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, ArenaOutline),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Online Wins by Color",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
        val colorWins = listOf(
          PlayerColor.RED to stats.redWins,
          PlayerColor.GREEN to stats.greenWins,
          PlayerColor.YELLOW to stats.yellowWins,
          PlayerColor.BLUE to stats.blueWins,
          PlayerColor.PURPLE to stats.purpleWins,
          PlayerColor.CYAN to stats.cyanWins,
          PlayerColor.ORANGE to stats.orangeWins,
          PlayerColor.PINK to stats.pinkWins,
        )
        colorWins.chunked(2).forEach { pair ->
          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            pair.forEach { (color, wins) ->
              Surface(
                modifier = Modifier.weight(1f),
                shape = RoundedCornerShape(12.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, ArenaOutline),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(12.dp)
                        .clip(CircleShape)
                        .background(color.palette().primary),
                    )
                    Text(
                      text = color.displayName,
                      style = MaterialTheme.typography.bodyMedium,
                      color = ArenaTextPrimary,
                    )
                  }
                  Text(
                    text = "$wins",
                    style = MaterialTheme.typography.titleMedium,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
            }
          }
        }
      }
    }

    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "Random Match & Online Ranked",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Surface(
            shape = RoundedCornerShape(8.dp),
            color = GoldAccent.copy(alpha = 0.18f),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
          ) {
            Text(
              text = "${stats.quickOnlineWinRatePercent}% Win Rate",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
            )
          }
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DifficultyStatPill("Played", stats.quickOnlinePlayed, Modifier.weight(1f))
          DifficultyStatPill("Wins", stats.quickOnlineWins, Modifier.weight(1f))
          DifficultyStatPill("Top 3", stats.quickOnlinePodiums, Modifier.weight(1f))
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          DifficultyStatPill("Captures", stats.quickOnlineCaptures, Modifier.weight(1f))
          DifficultyStatPill("Sixes", stats.quickOnlineSixes, Modifier.weight(1f))
          DifficultyStatPill("Streak", stats.quickOnlineBestStreak, Modifier.weight(1f))
        }
        Text(
          text = "Payouts: 1st +100  •  2nd +40  •  3rd +10  •  4th 0  •  +15 1st Open  •  +25 1st Home",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }
    }

    if (stats.gamesPlayed > 0) {
      OutlinedButton(
        onClick = onRequestResetStats,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("reset_stats_button"),
        shape = RoundedCornerShape(16.dp),
        border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.5f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = RedPalette.primary.copy(alpha = 0.14f),
          contentColor = RedPalette.highlight,
        ),
      ) {
        Icon(imageVector = Icons.Rounded.DeleteOutline, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(text = stringResource(R.string.reset_stats), style = MaterialTheme.typography.labelLarge)
      }
    }
  }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun RankRewardsSection(
  stats: LudoStats,
  onClaimRankReward: (RankRewardSpec) -> Unit,
) {
  var expanded by remember(stats.unclaimedRankRewardCount) {
    mutableStateOf(stats.unclaimedRankRewardCount > 0)
  }
  val rewards = stats.rankRewardProgressList
  val claimedCount = rewards.count { it.claimed }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("rank_rewards_section"),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(
      width = if (stats.unclaimedRankRewardCount > 0) 1.6.dp else 1.dp,
      color = if (stats.unclaimedRankRewardCount > 0) GoldAccent else ArenaOutline,
    ),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable(role = Role.Button) { expanded = !expanded }
          .testTag("toggle_rank_rewards_button"),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Text(
              text = "Rank-Exclusive Unlocks",
              style = MaterialTheme.typography.titleMedium,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            if (stats.unclaimedRankRewardCount > 0) {
              Surface(
                shape = RoundedCornerShape(8.dp),
                color = GoldAccent,
              ) {
                Text(
                  text = "${stats.unclaimedRankRewardCount} Ready!",
                  style = MaterialTheme.typography.labelSmall,
                  color = Color(0xFF231900),
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp),
                )
              }
            }
          }
          Text(
            text = "Earned strictly by climbing Arena Rank ($claimedCount/${rewards.size} Claimed)",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }
        Icon(
          imageVector = if (expanded) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
          contentDescription = if (expanded) "Collapse rank rewards" else "Expand rank rewards",
          tint = GoldAccent,
        )
      }

      AnimatedVisibility(visible = expanded) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          rewards.forEach { progress ->
            val spec = progress.spec
            val pal = spec.family.palette()
            val canClaimNow = stats.isBackendEconomySynced && progress.canClaim

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("rank_reward_card_${spec.id}"),
              shape = RoundedCornerShape(16.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(
                width = if (canClaimNow) 1.5.dp else 1.dp,
                color = when {
                  canClaimNow -> GoldAccent
                  progress.claimed -> MintSuccess.copy(alpha = 0.55f)
                  else -> ArenaOutline
                },
              ),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(10.dp),
                ) {
                  LeagueShieldBadge(
                    family = spec.family,
                    division = "I",
                    size = 42.dp,
                  )
                  Column(modifier = Modifier.weight(1f)) {
                    Text(
                      text = "${spec.tierTitle} Milestone",
                      style = MaterialTheme.typography.titleSmall,
                      color = pal.deep,
                      fontWeight = FontWeight.Bold,
                    )
                    Text(
                      text = "${spec.minTrophies} Trophies • ${spec.minGames} Online Games",
                      style = MaterialTheme.typography.labelSmall,
                      color = ArenaTextSecondary,
                    )
                  }
                  Button(
                    onClick = { onClaimRankReward(spec) },
                    enabled = canClaimNow,
                    modifier = Modifier
                      .heightIn(min = 42.dp)
                      .testTag("claim_rank_reward_${spec.id}"),
                    shape = RoundedCornerShape(12.dp),
                    colors = ButtonDefaults.buttonColors(
                      containerColor = GoldAccent,
                      contentColor = Color(0xFF231900),
                      disabledContainerColor = if (progress.claimed) MintSuccess.copy(alpha = 0.2f) else ArenaSurface,
                      disabledContentColor = if (progress.claimed) MintSuccess else ArenaTextSecondary,
                    ),
                  ) {
                    when {
                      progress.claimed -> {
                        Icon(imageVector = Icons.Rounded.Check, contentDescription = null, modifier = Modifier.size(15.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Claimed", style = MaterialTheme.typography.labelMedium)
                      }
                      canClaimNow -> Text("Claim", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
                      else -> {
                        Icon(imageVector = Icons.Rounded.Lock, contentDescription = null, modifier = Modifier.size(14.dp))
                        Spacer(modifier = Modifier.width(4.dp))
                        Text("Locked", style = MaterialTheme.typography.labelMedium)
                      }
                    }
                  }
                }

                FlowRow(
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                  verticalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = pal.highlight,
                    border = BorderStroke(1.dp, pal.primary.copy(alpha = 0.7f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Palette,
                        contentDescription = null,
                        tint = pal.deep,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = spec.rewardItemTitle,
                        style = MaterialTheme.typography.labelSmall,
                        color = pal.deep,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  Surface(
                    shape = RoundedCornerShape(8.dp),
                    color = GoldContainer,
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
                  ) {
                    Row(
                      modifier = Modifier.padding(horizontal = 7.dp, vertical = 3.dp),
                      verticalAlignment = Alignment.CenterVertically,
                      horizontalArrangement = Arrangement.spacedBy(4.dp),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.MonetizationOn,
                        contentDescription = null,
                        tint = GoldInk,
                        modifier = Modifier.size(13.dp),
                      )
                      Text(
                        text = "+${spec.rewardCoins} Coins",
                        style = MaterialTheme.typography.labelSmall,
                        color = GoldInkDeep,
                        fontWeight = FontWeight.Bold,
                      )
                    }
                  }

                  ProfileBadgeChip(badge = spec.rewardBadge)
                }
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun StatMetricCard(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  ToyboxPanel(
    modifier = modifier,
    cornerRadius = 22.dp,
    borderWidth = 2.5.dp,
    borderColor = Color.White,
    topColor = ToyboxPuffyWhite,
    bottomColor = ToyboxPuffyIceBlue,
    shadowColor = ToyboxPuffyLip,
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(14.dp),
  ) {
    Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
      Text(
        text = value,
        style = MaterialTheme.typography.headlineMedium,
        color = if (accent == ArenaTextPrimary || accent == GoldAccent) Color(0xFF4F46E5) else darkenColor(accent, 0.72f),
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelMedium,
        color = ToyboxStickerInk,
      )
    }
  }
}

@Composable
private fun DifficultyStatPill(
  label: String,
  wins: Int,
  modifier: Modifier = Modifier,
) {
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(vertical = 10.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Text(
        text = "$wins",
        style = MaterialTheme.typography.titleLarge,
        color = GoldAccent,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
  }
}

@Composable
private fun LeagueOverviewCard(
  stats: LudoStats,
) {
  val league = stats.leagueProgress
  val current = league.currentTier
  val pal = current.family.palette()
  var showLadder by remember { mutableStateOf(false) }

  val animatedProgress by animateFloatAsState(
    targetValue = league.progressFraction,
    animationSpec = tween(durationMillis = 520, easing = FastOutSlowInEasing),
    label = "leagueProgress",
  )

  ToyboxPanel(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("stats_league_card"),
    cornerRadius = 24.dp,
    borderWidth = 2.dp,
    borderColor = pal.rim.copy(alpha = 0.85f),
    topColor = Color.composeBlend(pal.primary, ToyboxPanelTop, 0.24f),
    bottomColor = ToyboxPanelBottom,
    shadowColor = ToyboxShadowNavy,
    shadowDepth = 6.dp,
    contentPadding = PaddingValues(18.dp),
  ) {
    Column(
      modifier = Modifier.fillMaxWidth(),
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(14.dp),
      ) {
        LeagueShieldBadge(
          family = current.family,
          division = current.division,
          size = 76.dp,
        )

        Column(
          modifier = Modifier.weight(1f),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Text(
            text = "ARENA LEAGUE",
            style = MaterialTheme.typography.labelSmall,
            color = pal.deep,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = current.title,
            style = MaterialTheme.typography.headlineSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.ExtraBold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
          Text(
            text = current.family.subtitle,
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
          Surface(
            shape = RoundedCornerShape(10.dp),
            color = GoldContainer,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(5.dp),
            ) {
              Icon(
                imageVector = Icons.Rounded.EmojiEvents,
                contentDescription = "Trophies",
                tint = GoldInk,
                modifier = Modifier.size(15.dp),
              )
              Text(
                text = "${league.trophies} Trophies",
                style = MaterialTheme.typography.labelMedium,
                color = GoldInkDeep,
                fontWeight = FontWeight.ExtraBold,
              )
            }
          }
        }
      }

      // Trophy progress bar toward next tier
      Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(10.dp)
            .clip(RoundedCornerShape(5.dp))
            .background(ArenaSurfaceElevated),
        ) {
          Box(
            modifier = Modifier
              .fillMaxWidth(animatedProgress.coerceIn(0.04f, 1f))
              .fillMaxHeight()
              .clip(RoundedCornerShape(5.dp))
              .background(
                Brush.horizontalGradient(
                  colors = listOf(pal.primary, pal.rim),
                ),
              ),
          )
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (league.nextTier != null) {
              "Next: ${league.nextTier.title} (${league.nextTier.minTrophies})"
            } else {
              "Supreme League Unlocked!"
            },
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
          Text(
            text = if (league.nextTier != null) {
              "${league.trophiesNeededForNext} left"
            } else {
              "MAX"
            },
            style = MaterialTheme.typography.labelSmall,
            color = pal.deep,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Surface(
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceElevated.copy(alpha = 0.85f),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Text(
          text = "Random Match Only: +40 Win • +12 Top-3 • +10 Match • +4 KO • +15 Streak",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }

      Surface(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(14.dp))
          .clickable(role = Role.Button) { showLadder = !showLadder }
          .testTag("toggle_league_ladder_button"),
        shape = RoundedCornerShape(14.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, pal.rim.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp, vertical = 12.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = if (showLadder) "Hide League Ladder" else "View All Leagues (Bronze → Conqueror)",
            style = MaterialTheme.typography.labelLarge,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.SemiBold,
          )
          Icon(
            imageVector = if (showLadder) Icons.Rounded.KeyboardArrowUp else Icons.Rounded.KeyboardArrowDown,
            contentDescription = if (showLadder) "Collapse leagues" else "Expand leagues",
            tint = GoldAccent,
          )
        }
      }

      AnimatedVisibility(visible = showLadder) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
          val tiersByFamily = remember { LudoLeagueSystem.TIERS.groupBy { it.family } }
          LeagueFamily.entries.forEach { family ->
            val familyTiers = tiersByFamily[family].orEmpty()
            val minReq = familyTiers.firstOrNull()?.minTrophies ?: 0
            val maxDiv = familyTiers.lastOrNull()
            val isCurrent = family == current.family
            val isCleared = family.ordinal < current.family.ordinal ||
              (family == LeagueFamily.CONQUEROR && current.family == LeagueFamily.CONQUEROR)
            val famPal = family.palette()
            val divRange = when {
              familyTiers.size == 1 -> "${minReq}+ Trophies"
              else -> "${minReq}+ Trophies • ${familyTiers.joinToString("/") { it.division }}"
            }

            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .testTag("league_row_${family.name.lowercase()}"),
              shape = RoundedCornerShape(14.dp),
              color = if (isCurrent) famPal.primary.copy(alpha = 0.20f) else ArenaSurfaceElevated,
              border = BorderStroke(
                width = if (isCurrent) 1.6.dp else 1.dp,
                color = if (isCurrent) famPal.rim else ArenaOutline,
              ),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(12.dp),
              ) {
                LeagueShieldBadge(
                  family = family,
                  division = maxDiv?.division.orEmpty(),
                  size = 40.dp,
                )
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = family.displayName,
                    style = MaterialTheme.typography.titleSmall,
                    color = if (isCurrent) famPal.highlight else ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  Text(
                    text = divRange,
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
                when {
                  isCurrent -> {
                    Surface(
                      shape = RoundedCornerShape(8.dp),
                      color = famPal.rim.copy(alpha = 0.22f),
                      border = BorderStroke(1.dp, famPal.rim),
                    ) {
                      Text(
                        text = current.division.ifEmpty { "RANKED" },
                        style = MaterialTheme.typography.labelSmall,
                        color = famPal.highlight,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
                      )
                    }
                  }
                  isCleared -> {
                    Surface(
                      shape = CircleShape,
                      color = MintSuccess.copy(alpha = 0.20f),
                    ) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = "${family.displayName} unlocked",
                        tint = MintSuccess,
                        modifier = Modifier
                          .padding(5.dp)
                          .size(16.dp),
                      )
                    }
                  }
                  else -> {
                    Text(
                      text = "${minReq}+",
                      style = MaterialTheme.typography.labelMedium,
                      color = ArenaTextSecondary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }
  }
}

private fun Color.Companion.composeBlend(fg: Color, bg: Color, ratio: Float): Color {
  val t = ratio.coerceIn(0f, 1f)
  return Color(
    red = fg.red * t + bg.red * (1f - t),
    green = fg.green * t + bg.green * (1f - t),
    blue = fg.blue * t + bg.blue * (1f - t),
    alpha = 1f,
  )
}

@Composable
internal fun LeagueShieldBadge(
  family: LeagueFamily,
  division: String,
  size: Dp,
) {
  val pal = family.palette()
  val showRibbon = size >= 60.dp
  Box(
    modifier = Modifier
      .size(width = size + if (showRibbon) 10.dp else 0.dp, height = size + if (showRibbon) 10.dp else 0.dp),
    contentAlignment = Alignment.Center,
  ) {
    Box(
      modifier = Modifier
        .size(size)
        .offset(y = if (showRibbon) (-4).dp else 0.dp),
      contentAlignment = Alignment.Center,
    ) {
      Canvas(modifier = Modifier.matchParentSize()) {
        drawLeagueCrest(family = family, pal = pal)
      }
      val divLabel = when {
        family == LeagueFamily.CONQUEROR -> "★"
        division.isNotEmpty() -> division
        else -> ""
      }
      if (divLabel.isNotEmpty()) {
        Text(
          text = divLabel,
          fontFamily = LilitaOneFontFamily,
          fontSize = if (size >= 60.dp) 18.sp else 11.sp,
          color = pal.highlight,
          modifier = Modifier.offset(y = 1.dp),
        )
      }
    }

    if (showRibbon) {
      // Styled 3D folded ribbon banner beneath the metallic shield
      Box(
        modifier = Modifier
          .align(Alignment.BottomCenter)
          .drawBehind {
            val w = this.size.width
            val h = this.size.height
            val tailDrop = 4.dp.toPx()
            val tailWidth = 8.dp.toPx()
            val leftTail = Path().apply {
              moveTo(0f, tailDrop)
              lineTo(-tailWidth, tailDrop)
              lineTo(-tailWidth * 0.45f, tailDrop + h * 0.45f)
              lineTo(-tailWidth, h + tailDrop * 0.6f)
              lineTo(4.dp.toPx(), h + tailDrop * 0.6f)
              close()
            }
            val rightTail = Path().apply {
              moveTo(w, tailDrop)
              lineTo(w + tailWidth, tailDrop)
              lineTo(w + tailWidth * 0.45f, tailDrop + h * 0.45f)
              lineTo(w + tailWidth, h + tailDrop * 0.6f)
              lineTo(w - 4.dp.toPx(), h + tailDrop * 0.6f)
              close()
            }
            drawPath(leftTail, color = darkenColor(pal.deep, 0.72f))
            drawPath(rightTail, color = darkenColor(pal.deep, 0.72f))
            // Ribbon navy drop shadow
            drawRoundRect(
              color = ToyboxShadowNavy,
              topLeft = Offset(0f, 3.dp.toPx()),
              size = Size(w, h),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            // Metallic ribbon body
            drawRoundRect(
              brush = Brush.verticalGradient(
                colors = listOf(pal.rim, pal.primary, pal.deep),
              ),
              topLeft = Offset.Zero,
              size = Size(w, h),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
            )
            // Specular ribbon rim
            drawRoundRect(
              color = Color.White.copy(alpha = 0.55f),
              topLeft = Offset(0f, 0f),
              size = Size(w, h),
              cornerRadius = CornerRadius(6.dp.toPx(), 6.dp.toPx()),
              style = Stroke(width = 1.4.dp.toPx()),
            )
          }
          .padding(horizontal = 10.dp, vertical = 2.dp),
        contentAlignment = Alignment.Center,
      ) {
        Text(
          text = family.displayName.uppercase(),
          fontFamily = LilitaOneFontFamily,
          fontSize = 10.sp,
          color = Color.White,
          letterSpacing = 0.6.sp,
          maxLines = 1,
        )
      }
    }
  }
}

private fun DrawScope.drawLeagueCrest(
  family: LeagueFamily,
  pal: LeaguePalette,
) {
  val w = size.width
  val h = size.height
  val cx = w * 0.5f
  val cy = h * 0.48f

  // Soft outer aura
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.primary.copy(alpha = 0.34f), Color.Transparent),
      center = Offset(cx, cy),
      radius = w * 0.52f,
    ),
    radius = w * 0.52f,
    center = Offset(cx, cy),
  )

  // Royal side wings for Platinum+ tiers (PUBG/CoC prestige look)
  if (family.ordinal >= LeagueFamily.PLATINUM.ordinal) {
    val wingSpread = if (family.ordinal >= LeagueFamily.CHAMPION.ordinal) 0.48f else 0.43f
    listOf(-1f, 1f).forEach { dir ->
      val wing = Path().apply {
        moveTo(cx + dir * w * 0.22f, h * 0.32f)
        lineTo(cx + dir * w * wingSpread, h * 0.22f)
        lineTo(cx + dir * w * (wingSpread - 0.05f), h * 0.44f)
        lineTo(cx + dir * w * (wingSpread - 0.10f), h * 0.58f)
        lineTo(cx + dir * w * 0.20f, h * 0.56f)
        close()
      }
      drawPath(
        path = wing,
        brush = Brush.verticalGradient(
          colors = listOf(pal.highlight, pal.primary),
          startY = h * 0.22f,
          endY = h * 0.58f,
        ),
      )
      drawPath(
        path = wing,
        color = pal.deep,
        style = Stroke(width = w * 0.025f, join = StrokeJoin.Round),
      )
    }
  }

  // Main heraldic shield path
  val shield = Path().apply {
    moveTo(cx, h * 0.14f)
    lineTo(cx + w * 0.32f, h * 0.23f)
    quadraticTo(cx + w * 0.33f, h * 0.62f, cx, h * 0.88f)
    quadraticTo(cx - w * 0.33f, h * 0.62f, cx - w * 0.32f, h * 0.23f)
    close()
  }

  // Drop shadow & metallic outer rim
  drawPath(
    path = shield,
    color = ToyboxShadowNavy,
    style = Stroke(width = w * 0.115f, join = StrokeJoin.Round),
  )
  drawPath(
    path = shield,
    brush = Brush.verticalGradient(
      colors = listOf(pal.highlight, pal.rim, pal.deep),
      startY = h * 0.14f,
      endY = h * 0.88f,
    ),
    style = Stroke(width = w * 0.088f, cap = StrokeCap.Round, join = StrokeJoin.Round),
  )
  drawPath(
    path = shield,
    brush = Brush.linearGradient(
      colors = listOf(pal.highlight, pal.primary, darkenColor(pal.deep, 0.85f)),
      start = Offset(cx - w * 0.28f, h * 0.14f),
      end = Offset(cx + w * 0.28f, h * 0.88f),
    ),
  )

  // Diagonal metallic 3D specular sheen clipped inside the shield
  clipPath(shield) {
    val sheenPrimary = Path().apply {
      moveTo(cx - w * 0.36f, h * 0.44f)
      lineTo(cx + w * 0.16f, h * 0.06f)
      lineTo(cx + w * 0.34f, h * 0.16f)
      lineTo(cx - w * 0.20f, h * 0.58f)
      close()
    }
    drawPath(
      path = sheenPrimary,
      brush = Brush.linearGradient(
        colors = listOf(
          Color.White.copy(alpha = 0.0f),
          Color.White.copy(alpha = 0.42f),
          Color.White.copy(alpha = 0.08f),
        ),
        start = Offset(cx - w * 0.3f, h * 0.15f),
        end = Offset(cx + w * 0.25f, h * 0.58f),
      ),
    )
    // Secondary crisp gleam streak
    val sheenSlim = Path().apply {
      moveTo(cx - w * 0.10f, h * 0.68f)
      lineTo(cx + w * 0.36f, h * 0.30f)
      lineTo(cx + w * 0.40f, h * 0.35f)
      lineTo(cx - w * 0.04f, h * 0.74f)
      close()
    }
    drawPath(path = sheenSlim, color = Color.White.copy(alpha = 0.24f))
    // Right-half subtle bevel shade for sculpted 3D volume
    val bevelShade = Path().apply {
      moveTo(cx, h * 0.14f)
      lineTo(cx + w * 0.36f, h * 0.22f)
      lineTo(cx + w * 0.36f, h * 0.90f)
      lineTo(cx, h * 0.90f)
      close()
    }
    drawPath(path = bevelShade, color = Color.Black.copy(alpha = 0.14f))
  }

  // Inner dark recessed medallion with 3D metallic ring
  drawCircle(
    brush = Brush.radialGradient(
      colors = listOf(pal.primary.copy(alpha = 0.5f), pal.deep.copy(alpha = 0.94f)),
      center = Offset(cx - w * 0.05f, cy - h * 0.04f),
      radius = w * 0.22f,
    ),
    radius = w * 0.185f,
    center = Offset(cx, cy + h * 0.02f),
  )
  drawCircle(
    brush = Brush.verticalGradient(
      colors = listOf(Color.White.copy(alpha = 0.85f), pal.rim, pal.deep),
    ),
    radius = w * 0.185f,
    center = Offset(cx, cy + h * 0.02f),
    style = Stroke(width = w * 0.032f),
  )

  // Top crown spikes for Crown, Champion, and Conqueror
  if (family.ordinal >= LeagueFamily.CROWN.ordinal) {
    val crown = Path().apply {
      moveTo(cx - w * 0.18f, h * 0.17f)
      lineTo(cx - w * 0.21f, h * 0.05f)
      lineTo(cx - w * 0.08f, h * 0.12f)
      lineTo(cx, h * 0.02f)
      lineTo(cx + w * 0.08f, h * 0.12f)
      lineTo(cx + w * 0.21f, h * 0.05f)
      lineTo(cx + w * 0.18f, h * 0.17f)
      close()
    }
    drawPath(
      path = crown,
      brush = Brush.verticalGradient(colors = listOf(GoldAccent, pal.rim)),
    )
    drawPath(
      path = crown,
      color = pal.deep,
      style = Stroke(width = w * 0.022f, join = StrokeJoin.Round),
    )
  } else {
    // Small top crest star for Bronze through Diamond
    val starCenter = Offset(cx, h * 0.22f)
    val outer = w * 0.075f
    val inner = outer * 0.45f
    val starPath = Path()
    for (i in 0 until 10) {
      val r = if (i % 2 == 0) outer else inner
      val angle = -PI / 2.0 + i * (PI / 5.0)
      val sx = starCenter.x + (cos(angle) * r).toFloat()
      val sy = starCenter.y + (sin(angle) * r).toFloat()
      if (i == 0) starPath.moveTo(sx, sy) else starPath.lineTo(sx, sy)
    }
    starPath.close()
    drawPath(path = starPath, color = pal.highlight)
  }
}

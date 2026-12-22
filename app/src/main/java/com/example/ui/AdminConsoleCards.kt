package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.AdminPanelSettings
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.Groups
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Search
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.AdPlacementConfig
import com.example.data.AdminDashboardStats
import com.example.data.AdminPlayerSummary
import com.example.data.AdminTournamentSummary
import com.example.data.PlayerReport
import com.example.data.ReportReason
import com.example.data.SeasonSystem
import com.example.data.UiState
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import com.google.firebase.auth.FirebaseUser

@Composable
internal fun AdminMetricsSection(stats: AdminDashboardStats) {
  Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurfaceElevated,
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
    ) {
      Row(
        modifier = Modifier
          .fillMaxWidth()
          .padding(horizontal = 14.dp, vertical = 10.dp),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Column {
          Text(
            text = SeasonSystem.seasonDisplayTitle(stats.currentSeasonKey),
            style = MaterialTheme.typography.titleSmall,
            color = GoldAccent,
            fontWeight = FontWeight.ExtraBold,
          )
          Text(
            text = "Monthly UTC rank & trophy rollover active",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = ArenaSurface,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
        ) {
          Text(
            text = "${SeasonSystem.daysRemainingInSeason()}d left",
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 4.dp),
          )
        }
      }
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AdminKpiCard(
        icon = Icons.Rounded.Groups,
        title = "Players Online",
        value = "${stats.onlineNowCount}",
        subtitle = "${stats.totalPlayers} total • ${stats.blockedPlayersCount} blocked",
        accent = MintSuccess,
        modifier = Modifier.weight(1f),
      )
      AdminKpiCard(
        icon = Icons.Rounded.Schedule,
        title = "Avg Playtime",
        value = SeasonSystem.formatPlayTimeDuration(stats.avgPlayTimeSecondsPerPlayer),
        subtitle = "Session avg ${SeasonSystem.formatPlayTimeDuration(stats.avgSessionSeconds)}",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
    }

    Row(
      modifier = Modifier.fillMaxWidth(),
      horizontalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      AdminKpiCard(
        icon = Icons.Rounded.Public,
        title = "Online Matches",
        value = "${stats.totalOnlineMatches}",
        subtitle = "${stats.liveRoomsNow} live rooms now",
        accent = BluePalette.highlight,
        modifier = Modifier.weight(1f),
      )
      AdminKpiCard(
        icon = Icons.Rounded.EmojiEvents,
        title = "Tournaments",
        value = "${stats.totalTournaments}",
        subtitle = "${stats.activeTournamentMatchesNow} cup matches live",
        accent = GoldAccent,
        modifier = Modifier.weight(1f),
      )
    }
  }
}

@Composable
internal fun AdminKpiCard(
  icon: ImageVector,
  title: String,
  value: String,
  subtitle: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier,
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, accent.copy(alpha = 0.45f)),
  ) {
    Column(
      modifier = Modifier.padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Icon(
          imageVector = icon,
          contentDescription = null,
          tint = accent,
          modifier = Modifier.size(16.dp),
        )
        Text(
          text = title,
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Text(
        text = value,
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.ExtraBold,
        maxLines = 1,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = accent,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

@Composable
internal fun AdminPlayerCard(
  rank: Int,
  player: AdminPlayerSummary,
  isBusy: Boolean,
  isSelf: Boolean = false,
  onOpenDetails: () -> Unit,
  onGiveCoins: () -> Unit,
  onToggleBlock: () -> Unit,
  onDelete: () -> Unit,
) {
  val (avatarIcon, avatarColor) = AVATAR_ICONS[player.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .clickable(onClick = onOpenDetails)
      .testTag("admin_player_card_${player.uid}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (player.blocked) RedPalette.primary.copy(alpha = 0.14f) else ArenaSurface,
    ),
    border = BorderStroke(
      width = 1.dp,
      color = when {
        player.blocked -> RedPalette.highlight
        player.isOnlineRecentlyActive -> MintSuccess.copy(alpha = 0.7f)
        else -> ArenaOutline
      },
    ),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(40.dp)
            .clip(CircleShape)
            .background(avatarPal.primary)
            .border(1.5.dp, if (player.isOnlineRecentlyActive) MintSuccess else ArenaOutline, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = avatarIcon,
            contentDescription = null,
            tint = avatarPal.onPrimary,
            modifier = Modifier.size(20.dp),
          )
        }

        Column(modifier = Modifier.weight(1f)) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Text(
              text = "#$rank ${player.displayName}",
              style = MaterialTheme.typography.titleSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (player.isOnlineRecentlyActive) {
              StatusPill(text = "ONLINE", bg = MintSuccess.copy(alpha = 0.2f), fg = MintSuccess)
            }
            if (player.blocked) {
              StatusPill(text = "BLOCKED", bg = RedPalette.primary.copy(alpha = 0.28f), fg = RedPalette.highlight)
            }
          }
          Text(
            text = "${player.leagueTitle} • ${player.trophies} Trophies • ${player.coins} Coins • Value ${player.playerValueScore}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
          )
          Text(
            text = "Playtime: ${SeasonSystem.formatPlayTimeDuration(player.totalPlayTimeSeconds)} (${player.sessionsPlayed} sessions) • Ads: ${player.totalAdsWatched}",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
          Text(
            text = "Online: ${player.onlineWins}W/${player.onlineGamesPlayed}P • All: ${player.gamesWon}W/${player.gamesPlayed}P • ID ${player.uid.take(8)}",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
          if (player.adRestrictedNow) {
            Text(
              text = "Ad Watch Paused: ${player.adRestrictionReason.ifBlank { "Active cooldown" }}",
              style = MaterialTheme.typography.labelSmall,
              color = GoldAccent,
            )
          }
          if (player.blocked && player.blockedReason.isNotBlank()) {
            Text(
              text = "Reason: ${player.blockedReason}",
              style = MaterialTheme.typography.labelSmall,
              color = RedPalette.highlight,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        OutlinedButton(
          onClick = onOpenDetails,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_player_details_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Text(text = "Details", fontWeight = FontWeight.Bold)
        }

        Button(
          onClick = onGiveCoins,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_give_coins_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Icon(
            imageVector = Icons.Rounded.MonetizationOn,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(text = "Coins", fontWeight = FontWeight.Bold)
        }

        OutlinedButton(
          onClick = onToggleBlock,
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_block_toggle_${player.uid}"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(
            1.dp,
            if (player.blocked) MintSuccess else RedPalette.highlight.copy(alpha = 0.8f),
          ),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = if (player.blocked) MintSuccess else RedPalette.highlight,
          ),
        ) {
          Icon(
            imageVector = if (player.blocked) Icons.Rounded.CheckCircle else Icons.Rounded.Block,
            contentDescription = null,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text(
            text = if (player.blocked) "Unblock" else "Block",
            fontWeight = FontWeight.Bold,
          )
        }

        if (!isSelf) {
          IconButton(
            onClick = onDelete,
            enabled = !isBusy,
            modifier = Modifier
              .size(48.dp)
              .testTag("admin_delete_player_${player.uid}"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = RedPalette.primary.copy(alpha = 0.22f),
              contentColor = RedPalette.highlight,
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.DeleteForever,
              contentDescription = "Delete ${player.displayName}",
            )
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminReportCard(
  report: PlayerReport,
  isBusy: Boolean,
  onBlockAndResolve: () -> Unit,
  onMarkActionTaken: () -> Unit,
  onDismiss: () -> Unit,
) {
  val reasonLabel = ReportReason.fromCode(report.reason).label
  val isOpen = report.status == "open"
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_report_card_${report.id}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, if (isOpen) RedPalette.highlight.copy(alpha = 0.7f) else ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.Flag,
            contentDescription = null,
            tint = if (isOpen) RedPalette.highlight else ArenaTextSecondary,
            modifier = Modifier.size(16.dp),
          )
          Text(
            text = "Reported: ${report.reportedName}",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusPill(
          text = report.status.uppercase(),
          bg = if (isOpen) RedPalette.primary.copy(alpha = 0.25f) else ArenaSurfaceElevated,
          fg = if (isOpen) RedPalette.highlight else ArenaTextSecondary,
        )
      }

      Text(
        text = "Reason: $reasonLabel",
        style = MaterialTheme.typography.labelMedium,
        color = GoldAccent,
        fontWeight = FontWeight.SemiBold,
      )
      if (report.details.isNotBlank()) {
        Text(
          text = "\"${report.details}\"",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextPrimary,
        )
      }
      Text(
        text = "By ${report.reporterName} • Source: ${report.sourceContext} • Target ID ${report.reportedUid.take(8)}",
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )

      if (isOpen || report.status == "reviewed") {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Button(
            onClick = onBlockAndResolve,
            enabled = !isBusy,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = RedPalette.primary,
              contentColor = Color.White,
            ),
          ) {
            Text("Block Player", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onMarkActionTaken,
            enabled = !isBusy,
            modifier = Modifier
              .weight(1f)
              .height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.7f)),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = MintSuccess),
          ) {
            Text("Resolved", style = MaterialTheme.typography.labelSmall, fontWeight = FontWeight.Bold)
          }
          OutlinedButton(
            onClick = onDismiss,
            enabled = !isBusy,
            modifier = Modifier.height(48.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, ArenaOutline),
            colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaTextSecondary),
          ) {
            Text("Dismiss", style = MaterialTheme.typography.labelSmall)
          }
        }
      }
    }
  }
}

@Composable
internal fun AdminTournamentCard(tournament: AdminTournamentSummary) {
  val statusUpper = tournament.status.uppercase()
  val (pillBg, pillFg, borderAccent) = when (tournament.status) {
    "playing" -> Triple(MintSuccess.copy(alpha = 0.22f), MintSuccess, MintSuccess.copy(alpha = 0.7f))
    "waiting" -> Triple(GoldAccent.copy(alpha = 0.22f), GoldAccent, GoldAccent.copy(alpha = 0.65f))
    "finished" -> Triple(BluePalette.primary.copy(alpha = 0.22f), BluePalette.highlight, ArenaOutline)
    else -> Triple(RedPalette.primary.copy(alpha = 0.22f), RedPalette.highlight, RedPalette.highlight.copy(alpha = 0.6f))
  }
  val totalRoundsSafe = tournament.totalRounds.coerceAtLeast(1)
  val roundProgress = when (tournament.status) {
    "finished" -> 1f
    "playing" -> (tournament.currentRound.toFloat() / totalRoundsSafe.toFloat()).coerceIn(0.08f, 1f)
    else -> 0f
  }
  val scheduleMode = if (tournament.simultaneousMatches) "Simultaneous" else "Sequential"

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_tournament_card_${tournament.tourneyId}"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, borderAccent),
  ) {
    Column(
      modifier = Modifier.padding(14.dp),
      verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          modifier = Modifier.weight(1f),
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = tournament.title,
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
          )
        }
        StatusPill(text = statusUpper, bg = pillBg, fg = pillFg)
      }

      Text(
        text = "Host: ${tournament.hostName} • ${tournament.podSize}P Pods • $scheduleMode • ID ${tournament.tourneyId}",
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )

      Text(
        text = "Players ${tournament.participantCount}/${tournament.bracketSize} • Entry ${tournament.entryFee} • Host Fee ${tournament.hostFeeCoins} • Pot ${tournament.totalPotCoins} Coins",
        style = MaterialTheme.typography.labelSmall,
        color = GoldAccent,
        fontWeight = FontWeight.SemiBold,
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = when (tournament.status) {
            "playing" -> "Round ${tournament.currentRound}/$totalRoundsSafe • ${tournament.activeMatchCount} live • ${tournament.completedMatchCount} done"
            "finished" -> "Completed • $totalRoundsSafe/$totalRoundsSafe rounds (${tournament.completedMatchCount} matches)"
            "cancelled" -> "Cancelled & refunded"
            else -> "Waiting for ${tournament.bracketSize - tournament.participantCount} more players"
          },
          style = MaterialTheme.typography.labelSmall,
          color = if (tournament.status == "playing") MintSuccess else ArenaTextSecondary,
        )
      }

      LinearProgressIndicator(
        progress = { roundProgress },
        modifier = Modifier
          .fillMaxWidth()
          .height(6.dp)
          .clip(RoundedCornerShape(3.dp)),
        color = if (tournament.status == "playing") MintSuccess else GoldAccent,
        trackColor = ArenaSurfaceElevated,
        strokeCap = StrokeCap.Round,
      )
    }
  }
}

@Composable
internal fun StatusPill(text: String, bg: Color, fg: Color) {
  Surface(
    shape = RoundedCornerShape(6.dp),
    color = bg,
  ) {
    Text(
      text = text,
      style = MaterialTheme.typography.labelSmall,
      color = fg,
      fontWeight = FontWeight.ExtraBold,
      modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
    )
  }
}

@Composable
internal fun AdminEmptyCard(text: String) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Row(
      modifier = Modifier.padding(18.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Icon(
        imageVector = Icons.Rounded.SportsEsports,
        contentDescription = null,
        tint = GoldAccent,
      )
      Text(
        text = text,
        style = MaterialTheme.typography.bodyMedium,
        color = ArenaTextSecondary,
      )
    }
  }
}


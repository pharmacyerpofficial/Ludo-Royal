package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.MatchReplay
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.palette

internal fun formatReplayRelativeAge(finishedAtMs: Long, nowMs: Long = System.currentTimeMillis()): String {
  if (finishedAtMs <= 0L) return "Recent"
  val diffSec = ((nowMs - finishedAtMs).coerceAtLeast(0L)) / 1000L
  return when {
    diffSec < 60L -> "Just now"
    diffSec < 3600L -> "${diffSec / 60L}m ago"
    diffSec < 86_400L -> "${diffSec / 3600L}h ago"
    else -> "${diffSec / 86_400L}d ago"
  }
}

@Composable
internal fun MatchHistorySection(
  replays: List<MatchReplay>,
  onOpenReplay: (MatchReplay) -> Unit,
  modifier: Modifier = Modifier,
) {
  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("match_history_section"),
    shape = RoundedCornerShape(20.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(14.dp),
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
          Icon(
            imageVector = Icons.Rounded.History,
            contentDescription = "Recent matches",
            tint = GoldAccent,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Recent Matches",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        if (replays.isNotEmpty()) {
          Text(
            text = "${replays.size} saved",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
      }

      if (replays.isEmpty()) {
        Text(
          text = "Finish a match to save it here and watch instant board replays anytime.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      } else {
        replays.forEach { replay ->
          CompactMatchHistoryRow(
            replay = replay,
            onWatch = { onOpenReplay(replay) },
          )
        }
      }
    }
  }
}

@Composable
private fun CompactMatchHistoryRow(
  replay: MatchReplay,
  onWatch: () -> Unit,
) {
  val primaryWinnerColor = replay.winningColors.firstOrNull()
    ?: replay.players.firstOrNull()?.color
    ?: com.example.game.PlayerColor.RED
  val pal = primaryWinnerColor.palette()
  val winnerNames = replay.players
    .filter { it.color in replay.winningColors }
    .joinToString(" & ") { it.name }
    .ifBlank { primaryWinnerColor.displayName }

  Surface(
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
    modifier = Modifier
      .fillMaxWidth()
      .testTag("match_history_row_${replay.matchId}"),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Box(
        modifier = Modifier
          .size(14.dp)
          .clip(CircleShape)
          .background(pal.primary),
      )
      Column(modifier = Modifier.weight(1f)) {
        Text(
          text = "$winnerNames Won",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = "${replay.modeLabel} • ${replay.totalTurns} turns • ${formatReplayRelativeAge(replay.recordedAtMillis)}",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      OutlinedButton(
        onClick = onWatch,
        shape = RoundedCornerShape(12.dp),
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
        colors = ButtonDefaults.outlinedButtonColors(
          containerColor = ArenaSurface,
          contentColor = GoldAccent,
        ),
        modifier = Modifier
          .heightIn(min = 48.dp)
          .testTag("match_history_replay_${replay.matchId}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.PlayArrow,
          contentDescription = "Watch replay",
          modifier = Modifier.size(16.dp),
        )
        Spacer(modifier = Modifier.width(4.dp))
        Text(
          text = "Replay",
          style = MaterialTheme.typography.labelSmall,
          fontWeight = FontWeight.Bold,
          maxLines = 1,
        )
      }
    }
  }
}

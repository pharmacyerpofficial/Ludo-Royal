package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.TrendingUp
import androidx.compose.material.icons.rounded.LocalFireDepartment
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.data.LudoStats
import com.example.data.MatchReplay
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import java.util.Locale

@Composable
internal fun StatsTrendsCard(
  stats: LudoStats,
  recentReplays: List<MatchReplay>,
  modifier: Modifier = Modifier,
) {
  val trend = remember(stats.gamesPlayed, stats.gamesWon, stats.totalCaptures, stats.profileName, recentReplays) {
    MatchStatsAnalytics.compute(stats = stats, recentReplays = recentReplays, profileName = stats.profileName)
  }

  Card(
    modifier = modifier
      .fillMaxWidth()
      .testTag("stats_trends_card"),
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
            imageVector = Icons.AutoMirrored.Rounded.TrendingUp,
            contentDescription = "Form and win streaks",
            tint = GoldAccent,
            modifier = Modifier.size(20.dp),
          )
          Text(
            text = "Trends & Win Streak",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.ExtraBold,
          )
        }
        Surface(
          shape = RoundedCornerShape(10.dp),
          color = if (trend.currentWinStreak > 0) GoldAccent.copy(alpha = 0.2f) else ArenaSurfaceElevated,
          border = BorderStroke(1.dp, if (trend.currentWinStreak > 0) GoldAccent else ArenaOutline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.LocalFireDepartment,
              contentDescription = "Current win streak",
              tint = if (trend.currentWinStreak > 0) GoldAccent else ArenaTextSecondary,
              modifier = Modifier.size(14.dp),
            )
            Text(
              text = "${trend.currentWinStreak} Streak",
              style = MaterialTheme.typography.labelSmall,
              color = if (trend.currentWinStreak > 0) GoldAccent else ArenaTextSecondary,
              fontWeight = FontWeight.ExtraBold,
            )
          }
        }
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        TrendMiniStat(
          label = "Win Rate",
          value = "${trend.winRatePercent}%",
          accent = if (trend.winRatePercent >= 50) MintSuccess else ArenaTextPrimary,
          modifier = Modifier.weight(1f),
        )
        TrendMiniStat(
          label = "KO / Match",
          value = String.format(Locale.US, "%.1f", trend.avgCapturesPerMatch),
          accent = GoldAccent,
          modifier = Modifier.weight(1f),
        )
        TrendMiniStat(
          label = "Avg Turns",
          value = if (trend.avgTurnsPerReplay > 0) "${trend.avgTurnsPerReplay}" else "—",
          accent = ArenaTextPrimary,
          modifier = Modifier.weight(1f),
        )
      }

      if (trend.recentForm.isNotEmpty()) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Text(
            text = "Recent Form (Best ${trend.bestWinStreak}W)",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
            fontWeight = FontWeight.Bold,
          )
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            trend.recentForm.take(5).forEach { won ->
              Box(
                modifier = Modifier
                  .size(22.dp)
                  .clip(CircleShape)
                  .background(if (won) MintSuccess else RedPalette.primary.copy(alpha = 0.85f)),
                contentAlignment = Alignment.Center,
              ) {
                Text(
                  text = if (won) "W" else "L",
                  style = MaterialTheme.typography.labelSmall,
                  color = if (won) Color(0xFF06210E) else Color.White,
                  fontWeight = FontWeight.Black,
                )
              }
            }
          }
        }
      } else {
        Text(
          text = "Finish a few matches to track your win streak and recent form here.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }
    }
  }
}

@Composable
private fun TrendMiniStat(
  label: String,
  value: String,
  accent: Color,
  modifier: Modifier = Modifier,
) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
    modifier = modifier,
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 8.dp, vertical = 8.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(2.dp),
    ) {
      Text(
        text = value,
        style = MaterialTheme.typography.titleMedium,
        color = accent,
        fontWeight = FontWeight.ExtraBold,
      )
      Text(
        text = label,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
  }
}

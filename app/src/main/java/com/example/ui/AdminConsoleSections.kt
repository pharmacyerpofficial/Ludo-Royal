package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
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
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.Block
import androidx.compose.material.icons.rounded.Campaign
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Schedule
import androidx.compose.material.icons.rounded.Shield
import androidx.compose.material.icons.rounded.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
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
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.KeyboardType
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ads.AdRestrictionState
import com.example.data.AdminAdAnalyticsRow
import com.example.data.AdminAuditLogEntry
import com.example.data.AdminPlayerDetail
import com.example.data.AdminPlayerSummary
import com.example.data.ArchivedSeasonRanking
import com.example.data.ArchivedSeasonSummary
import com.example.data.CoCSeasonConfig
import com.example.data.LiveOpsBannerConfig
import com.example.data.SeasonSystem
import com.example.security.AppCheckStatusHolder
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private fun formatAdminTimestamp(ms: Long): String {
  if (ms <= 0L) return "Never"
  return runCatching {
    SimpleDateFormat("MMM d, HH:mm", Locale.US).format(Date(ms))
  }.getOrDefault("$ms")
}

@Composable
fun AdminPlayerDetailsDialog(
  detail: AdminPlayerDetail?,
  isLoading: Boolean,
  isBusy: Boolean,
  onAdjustTrophies: (targetUid: String, delta: Int, reason: String) -> Unit,
  onSetAdRestriction: (targetUid: String, active: Boolean, startAtMs: Long, endAtMs: Long, reason: String) -> Unit,
  onOpenCoinsGrant: (uid: String) -> Unit,
  onToggleBlock: (uid: String) -> Unit,
  onDeletePlayer: (uid: String) -> Unit = {},
  isSelf: Boolean = false,
  onDismiss: () -> Unit,
) {
  if (detail == null && !isLoading) return

  var trophyDeltaText by remember(detail?.uid) { mutableStateOf("100") }
  var trophyReasonText by remember(detail?.uid) { mutableStateOf("") }
  var adDurationHoursText by remember(detail?.uid) { mutableStateOf("24") }
  var adStartOffsetMinText by remember(detail?.uid) { mutableStateOf("0") }
  var adReasonText by remember(detail?.uid) { mutableStateOf("Excessive ad farming cooldown") }

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Shield,
          contentDescription = null,
          tint = GoldAccent,
        )
        Text(
          text = detail?.displayName ?: "Loading Player...",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    },
    text = {
      if (isLoading && detail == null) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .padding(24.dp),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(color = GoldAccent)
        }
      } else if (detail != null) {
        val (avatarIcon, avatarColor) = AVATAR_ICONS[detail.avatarId.coerceIn(AVATAR_ICONS.indices)]
        val avatarPal = avatarColor.palette()
        val nowMs = System.currentTimeMillis()
        val restrictionActiveNow = detail.adRestrictedNow && detail.adRestrictionEndAtMs > nowMs
        val parsedDelta = trophyDeltaText.trim().toIntOrNull()
        val parsedHours = adDurationHoursText.trim().toLongOrNull() ?: 24L
        val parsedOffsetMins = adStartOffsetMinText.trim().toLongOrNull() ?: 0L

        Column(
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(max = 460.dp)
            .verticalScroll(rememberScrollState())
            .testTag("admin_player_details_dialog"),
          verticalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          // Summary Header
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              Row(
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Box(
                  modifier = Modifier
                    .size(42.dp)
                    .clip(CircleShape)
                    .background(avatarPal.primary)
                    .border(1.5.dp, GoldAccent, CircleShape),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(
                    imageVector = avatarIcon,
                    contentDescription = null,
                    tint = avatarPal.onPrimary,
                    modifier = Modifier.size(22.dp),
                  )
                }
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "UID: ${detail.uid}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "Country (Admin-Only): ${detail.countryCode.ifBlank { "Unknown" }}",
                    style = MaterialTheme.typography.labelMedium,
                    color = GoldAccent,
                    fontWeight = FontWeight.Bold,
                    modifier = Modifier.testTag("admin_detail_country"),
                  )
                }
              }
              HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
              Text(
                text = "Coins: ${detail.coins}  •  Trophies: ${detail.trophies} (${detail.leagueTitle})",
                style = MaterialTheme.typography.labelMedium,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              Text(
                text = "Player Value: ${detail.playerValue.score} pts (${detail.playerValue.tierLabel})",
                style = MaterialTheme.typography.labelMedium,
                color = MintSuccess,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.testTag("admin_detail_player_value"),
              )
              Text(
                text = "Playtime (Admin-Only): ${SeasonSystem.formatPlayTimeDuration(detail.totalPlayTimeSeconds)} (${detail.sessionsPlayed} sessions)",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
              )
              Text(
                text = "Matches: ${detail.onlineWins}W/${detail.onlineGamesPlayed}P online  •  ${detail.gamesWon}W/${detail.gamesPlayed}P total",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
              )
              Text(
                text = "Ads Watched: ${detail.totalAdsWatched} (${detail.totalRewardedAds} rewarded, +${detail.totalAdRewardCoins} Coins)",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
              )
            }
          }

          Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Button(
              onClick = { onOpenCoinsGrant(detail.uid) },
              enabled = !isBusy,
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = GoldAccent,
                contentColor = Color(0xFF231900),
              ),
            ) {
              Text("Coins +/-", fontWeight = FontWeight.Bold)
            }
            OutlinedButton(
              onClick = { onToggleBlock(detail.uid) },
              enabled = !isBusy,
              modifier = Modifier
                .weight(1f)
                .height(48.dp),
              border = BorderStroke(1.dp, if (detail.blocked) MintSuccess else RedPalette.highlight),
              colors = ButtonDefaults.outlinedButtonColors(
                contentColor = if (detail.blocked) MintSuccess else RedPalette.highlight,
              ),
            ) {
              Text(if (detail.blocked) "Unblock" else "Block Account", fontWeight = FontWeight.Bold)
            }
          }

          if (!isSelf) {
            OutlinedButton(
              onClick = { onDeletePlayer(detail.uid) },
              enabled = !isBusy,
              modifier = Modifier
                .fillMaxWidth()
                .height(48.dp)
                .testTag("admin_detail_delete_button"),
              border = BorderStroke(1.dp, RedPalette.highlight),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = RedPalette.primary.copy(alpha = 0.16f),
                contentColor = RedPalette.highlight,
              ),
            ) {
              Icon(
                imageVector = Icons.Rounded.DeleteForever,
                contentDescription = null,
                modifier = Modifier.size(18.dp),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text("Delete Account Permanently", fontWeight = FontWeight.Bold)
            }
          }

          // Give / Take Trophies + History
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.45f)),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Trophy Controls (Current: ${detail.trophies})",
                style = MaterialTheme.typography.titleSmall,
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf(50, 200, -50, -200).forEach { preset ->
                  OutlinedButton(
                    onClick = { trophyDeltaText = preset.toString() },
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp),
                    contentPadding = PaddingValues(horizontal = 4.dp),
                    border = BorderStroke(1.dp, ArenaOutline),
                  ) {
                    Text(
                      text = if (preset > 0) "+$preset" else "$preset",
                      style = MaterialTheme.typography.labelSmall,
                      color = if (preset > 0) MintSuccess else RedPalette.highlight,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
              OutlinedTextField(
                value = trophyDeltaText,
                onValueChange = { trophyDeltaText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(6) },
                label = { Text("Trophy delta (+give / -take)") },
                singleLine = true,
                keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_trophy_delta_input"),
              )
              OutlinedTextField(
                value = trophyReasonText,
                onValueChange = { trophyReasonText = it.take(180) },
                label = { Text("Reason (mandatory audit log)") },
                singleLine = true,
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("admin_trophy_reason_input"),
              )
              Button(
                onClick = {
                  val d = parsedDelta ?: 0
                  if (d != 0 && trophyReasonText.trim().length >= 3) {
                    onAdjustTrophies(detail.uid, d, trophyReasonText.trim())
                  }
                },
                enabled = !isBusy && parsedDelta != null && parsedDelta != 0 &&
                  parsedDelta in -10_000..10_000 && trophyReasonText.trim().length >= 3,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(48.dp)
                  .testTag("admin_apply_trophy_button"),
                colors = ButtonDefaults.buttonColors(
                  containerColor = GoldAccent,
                  contentColor = Color(0xFF231900),
                ),
              ) {
                Text("Apply Trophy Adjustment", fontWeight = FontWeight.Bold)
              }

              HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
              Text(
                text = "Trophy Adjustment History (${detail.trophyHistory.size})",
                style = MaterialTheme.typography.labelMedium,
                color = ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              if (detail.trophyHistory.isEmpty()) {
                Text(
                  text = "No manual trophy adjustments recorded.",
                  style = MaterialTheme.typography.labelSmall,
                  color = ArenaTextSecondary,
                )
              } else {
                detail.trophyHistory.take(10).forEach { h ->
                  Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                  ) {
                    Column(modifier = Modifier.weight(1f)) {
                      Text(
                        text = "${if (h.delta >= 0) "+" else ""}${h.delta} (${h.trophiesBefore} -> ${h.trophiesAfter}) • ${h.reason}",
                        style = MaterialTheme.typography.labelSmall,
                        color = if (h.delta >= 0) MintSuccess else RedPalette.highlight,
                      )
                      Text(
                        text = "By ${h.adminEmail.ifBlank { h.adminUid.take(8) }} • ${formatAdminTimestamp(h.createdAtMs)}",
                        style = MaterialTheme.typography.labelSmall,
                        color = ArenaTextSecondary,
                      )
                    }
                  }
                }
              }
            }
          }

          // Temporary Ad Restriction
          Surface(
            shape = RoundedCornerShape(14.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(
              1.dp,
              if (restrictionActiveNow) RedPalette.highlight else BluePalette.highlight.copy(alpha = 0.55f),
            ),
          ) {
            Column(
              modifier = Modifier.padding(12.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              Text(
                text = "Temporary Ad Watch Restriction (Not Account Ban)",
                style = MaterialTheme.typography.titleSmall,
                color = if (restrictionActiveNow) RedPalette.highlight else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
              if (restrictionActiveNow) {
                val remText = AdRestrictionState.formatRemainingDuration(detail.adRestrictionEndAtMs - nowMs)
                Text(
                  text = "ACTIVE — Expires in $remText (${formatAdminTimestamp(detail.adRestrictionEndAtMs)}) • ${detail.adRestrictionReason}",
                  style = MaterialTheme.typography.labelSmall,
                  color = RedPalette.highlight,
                  fontWeight = FontWeight.Bold,
                )
              } else {
                Text(
                  text = "Ads currently allowed. Automatically restores once end time passes.",
                  style = MaterialTheme.typography.labelSmall,
                  color = MintSuccess,
                )
              }
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .horizontalScroll(rememberScrollState()),
                horizontalArrangement = Arrangement.spacedBy(6.dp),
              ) {
                listOf("1h" to "1", "6h" to "6", "24h" to "24", "72h" to "72", "7d" to "168").forEach { (label, hrs) ->
                  OutlinedButton(
                    onClick = { adDurationHoursText = hrs },
                    modifier = Modifier.height(48.dp),
                    border = BorderStroke(1.dp, ArenaOutline),
                  ) {
                    Text(label, color = GoldAccent)
                  }
                }
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                OutlinedTextField(
                  value = adStartOffsetMinText,
                  onValueChange = { adStartOffsetMinText = it.filter(Char::isDigit).take(4) },
                  label = { Text("Start delay (mins)") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.weight(1f),
                )
                OutlinedTextField(
                  value = adDurationHoursText,
                  onValueChange = { adDurationHoursText = it.filter(Char::isDigit).take(4) },
                  label = { Text("Duration (hrs)") },
                  singleLine = true,
                  keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
                  modifier = Modifier.weight(1f),
                )
              }
              OutlinedTextField(
                value = adReasonText,
                onValueChange = { adReasonText = it.take(180) },
                label = { Text("Ad restriction note") },
                singleLine = true,
                modifier = Modifier.fillMaxWidth(),
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                Button(
                  onClick = {
                    val startMs = System.currentTimeMillis() + (parsedOffsetMins.coerceAtLeast(0L) * 60_000L)
                    val endMs = startMs + (parsedHours.coerceIn(1L, 24L * 365L) * 3_600_000L)
                    onSetAdRestriction(detail.uid, true, startMs, endMs, adReasonText)
                  },
                  enabled = !isBusy && parsedHours in 1L..8760L,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("admin_apply_ad_restriction_button"),
                  colors = ButtonDefaults.buttonColors(
                    containerColor = RedPalette.primary,
                    contentColor = Color.White,
                  ),
                ) {
                  Text("Pause Ads", fontWeight = FontWeight.Bold)
                }
                if (restrictionActiveNow || detail.adRestrictionEndAtMs > 0L) {
                  OutlinedButton(
                    onClick = {
                      onSetAdRestriction(detail.uid, false, 0L, 0L, "")
                    },
                    enabled = !isBusy,
                    modifier = Modifier
                      .weight(1f)
                      .height(48.dp)
                      .testTag("admin_clear_ad_restriction_button"),
                    border = BorderStroke(1.dp, MintSuccess),
                    colors = ButtonDefaults.outlinedButtonColors(contentColor = MintSuccess),
                  ) {
                    Text("Restore Ads", fontWeight = FontWeight.Bold)
                  }
                }
              }
            }
          }

          // Recent Ad Events
          if (detail.recentAdEvents.isNotEmpty()) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Column(
                modifier = Modifier.padding(12.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Text(
                  text = "Recent Ad Activity (${detail.recentAdEvents.size})",
                  style = MaterialTheme.typography.labelMedium,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                detail.recentAdEvents.take(8).forEach { ev ->
                  Text(
                    text = "${ev.purpose} • +${ev.rewardCoins} Coins • ${formatAdminTimestamp(ev.createdAtMs)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
              }
            }
          }
        }
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.height(48.dp),
      ) {
        Text("Close", color = GoldAccent, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
fun AdminAdAnalyticsSection(
  rows: List<AdminAdAnalyticsRow>,
  sortBy: String,
  filterBy: String,
  onSelectSortAndFilter: (sortBy: String, filterBy: String) -> Unit,
  onOpenPlayerDetails: (uid: String) -> Unit,
) {
  Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, ArenaOutline),
    ) {
      Column(
        modifier = Modifier.padding(12.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Ad Analytics (Sort & Filter)",
          style = MaterialTheme.typography.titleSmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            "most_ads" to "Most Ads",
            "fewest_ads" to "Fewest / Zero",
            "most_coins" to "Most Coins",
            "recent" to "Recent",
          ).forEach { (key, label) ->
            FilterChip(
              selected = sortBy == key,
              onClick = { onSelectSortAndFilter(key, filterBy) },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldAccent,
                selectedLabelColor = Color(0xFF231900),
              ),
            )
          }
        }
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            "all" to "All Players",
            "high_watchers" to "5+ Ads",
            "low_or_zero" to "0–1 Ads",
            "restricted" to "Ad Restricted",
          ).forEach { (key, label) ->
            FilterChip(
              selected = filterBy == key,
              onClick = { onSelectSortAndFilter(sortBy, key) },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = MintSuccess,
                selectedLabelColor = Color(0xFF06210E),
              ),
            )
          }
        }
      }
    }

    if (rows.isEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Text(
          text = "No players match the current ad analytics filter.",
          style = MaterialTheme.typography.bodyMedium,
          color = ArenaTextSecondary,
          modifier = Modifier.padding(16.dp),
        )
      }
    } else {
      val nowMs = System.currentTimeMillis()
      rows.forEach { row ->
        Card(
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_ad_analytics_row_${row.uid}"),
          shape = RoundedCornerShape(16.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, if (row.adRestrictedNow) RedPalette.highlight else ArenaOutline),
        ) {
          Column(
            modifier = Modifier.padding(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp),
          ) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = row.displayName,
                  style = MaterialTheme.typography.titleSmall,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "${row.totalAdsWatched} Ads (${row.totalRewardedAds} Rewarded) • +${row.totalAdRewardCoins} Coins",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                )
                Text(
                  text = "Last activity: ${formatAdminTimestamp(row.lastAdWatchedAtMs)}",
                  style = MaterialTheme.typography.labelSmall,
                  color = ArenaTextSecondary,
                )
                if (row.adRestrictedNow && row.adRestrictionEndAtMs > nowMs) {
                  val rem = AdRestrictionState.formatRemainingDuration(row.adRestrictionEndAtMs - nowMs)
                  Text(
                    text = "Ad Paused ($rem left)",
                    style = MaterialTheme.typography.labelSmall,
                    color = RedPalette.highlight,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }
              OutlinedButton(
                onClick = { onOpenPlayerDetails(row.uid) },
                modifier = Modifier.height(48.dp),
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
              ) {
                Text("Inspect", color = GoldAccent)
              }
            }
            if (row.recentActivity.isNotEmpty()) {
              Text(
                text = "Recent: ${row.recentActivity.take(3).joinToString { "${it.purpose} (+${it.rewardCoins})" }}",
                style = MaterialTheme.typography.labelSmall,
                color = ArenaTextSecondary,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
fun AdminCoCSeasonSection(
  config: CoCSeasonConfig,
  archivedSeasons: List<ArchivedSeasonSummary>,
  selectedSeasonRankings: List<ArchivedSeasonRanking>,
  auditLogs: List<AdminAuditLogEntry>,
  isBusy: Boolean,
  onSaveConfig: (CoCSeasonConfig) -> Unit,
  onRunSeasonRollover: (endedSeasonKey: String, nextSeasonKey: String, reason: String) -> Unit,
  onLoadSeasonRankings: (seasonKey: String) -> Unit,
) {
  var firstCoins by remember(config) { mutableStateOf(config.firstPlaceCoins.toString()) }
  var secondCoins by remember(config) { mutableStateOf(config.secondPlaceCoins.toString()) }
  var thirdCoins by remember(config) { mutableStateOf(config.thirdPlaceCoins.toString()) }
  var floorTrophies by remember(config) { mutableStateOf(config.resetFloorTrophies.toString()) }
  var retentionPct by remember(config) { mutableStateOf(config.retentionPercent.toString()) }
  var maxCarry by remember(config) { mutableStateOf(config.maxCarryoverTrophies.toString()) }
  var minEligible by remember(config) { mutableStateOf(config.minResetEligibleTrophies.toString()) }

  var endedKey by remember { mutableStateOf(SeasonSystem.previousUtcSeasonKey()) }
  var nextKey by remember { mutableStateOf(SeasonSystem.currentUtcSeasonKey()) }
  var rolloverReason by remember { mutableStateOf("Monthly Clash-style season settlement") }
  var expandedArchiveKey by remember { mutableStateOf<String?>(null) }

  val draftConfig = CoCSeasonConfig(
    firstPlaceCoins = firstCoins.toIntOrNull() ?: config.firstPlaceCoins,
    secondPlaceCoins = secondCoins.toIntOrNull() ?: config.secondPlaceCoins,
    thirdPlaceCoins = thirdCoins.toIntOrNull() ?: config.thirdPlaceCoins,
    resetFloorTrophies = floorTrophies.toIntOrNull() ?: config.resetFloorTrophies,
    retentionPercent = retentionPct.toIntOrNull() ?: config.retentionPercent,
    maxCarryoverTrophies = maxCarry.toIntOrNull() ?: config.maxCarryoverTrophies,
    minResetEligibleTrophies = minEligible.toIntOrNull() ?: config.minResetEligibleTrophies,
  ).normalized()

  val appCheckStatus by AppCheckStatusHolder.status.collectAsStateWithLifecycle()

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("admin_coc_season_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Clash-Style Seasonal Trophy & Podium Config",
          style = MaterialTheme.typography.titleMedium,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Partial trophy reset keeps <= ${draftConfig.resetFloorTrophies} trophies untouched; above floor keeps ${draftConfig.retentionPercent}% up to ${draftConfig.maxCarryoverTrophies}.",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
        )
        Text(
          text = "Preview: 1,500->${SeasonSystem.computeCocPartialTrophyReset(1500, draftConfig)} • 3,000->${SeasonSystem.computeCocPartialTrophyReset(3000, draftConfig)} • 5,500->${SeasonSystem.computeCocPartialTrophyReset(5500, draftConfig)}",
          style = MaterialTheme.typography.labelSmall,
          color = MintSuccess,
          fontWeight = FontWeight.Bold,
        )

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = firstCoins,
            onValueChange = { firstCoins = it.filter(Char::isDigit).take(5) },
            label = { Text("1st Coins (<=10k)") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = secondCoins,
            onValueChange = { secondCoins = it.filter(Char::isDigit).take(5) },
            label = { Text("2nd Coins") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = thirdCoins,
            onValueChange = { thirdCoins = it.filter(Char::isDigit).take(5) },
            label = { Text("3rd Coins") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }

        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = floorTrophies,
            onValueChange = { floorTrophies = it.filter(Char::isDigit).take(4) },
            label = { Text("Reset Floor") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = retentionPct,
            onValueChange = { retentionPct = it.filter(Char::isDigit).take(3) },
            label = { Text("Retain %") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = maxCarry,
            onValueChange = { maxCarry = it.filter(Char::isDigit).take(5) },
            label = { Text("Max Carry") },
            singleLine = true,
            keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
            modifier = Modifier.weight(1f),
          )
        }

        OutlinedTextField(
          value = minEligible,
          onValueChange = { minEligible = it.filter(Char::isDigit).take(4) },
          label = { Text("Minimum Trophies Eligible for Podium Payout") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          modifier = Modifier.fillMaxWidth(),
        )

        Button(
          onClick = { onSaveConfig(draftConfig) },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("admin_save_season_config_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Text("Save Season Config", fontWeight = FontWeight.Bold)
        }

        HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

        Text(
          text = "Settle Season & Distribute Podium Rewards Once",
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          OutlinedTextField(
            value = endedKey,
            onValueChange = { endedKey = it.take(7) },
            label = { Text("Ended (YYYY-MM)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
          OutlinedTextField(
            value = nextKey,
            onValueChange = { nextKey = it.take(7) },
            label = { Text("Next (YYYY-MM)") },
            singleLine = true,
            modifier = Modifier.weight(1f),
          )
        }
        OutlinedTextField(
          value = rolloverReason,
          onValueChange = { rolloverReason = it.take(120) },
          label = { Text("Settlement Note") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Button(
          onClick = { onRunSeasonRollover(endedKey, nextKey, rolloverReason) },
          enabled = !isBusy && SeasonSystem.isValidSeasonKey(endedKey) &&
            SeasonSystem.isValidSeasonKey(nextKey) && nextKey > endedKey,
          modifier = Modifier
            .fillMaxWidth()
            .height(48.dp)
            .testTag("admin_run_season_rollover_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = MintSuccess,
            contentColor = Color(0xFF06210E),
          ),
        ) {
          Text("Run End-of-Season Settlement", fontWeight = FontWeight.Bold)
        }
      }
    }

    // Archived Previous Seasons
    if (archivedSeasons.isNotEmpty()) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(
          modifier = Modifier.padding(14.dp),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Previous Season Archives (${archivedSeasons.size})",
            style = MaterialTheme.typography.titleSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          archivedSeasons.forEach { archive ->
            Surface(
              shape = RoundedCornerShape(12.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Column(
                modifier = Modifier.padding(10.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp),
              ) {
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.SpaceBetween,
                  verticalAlignment = Alignment.CenterVertically,
                ) {
                  Text(
                    text = "${SeasonSystem.seasonDisplayTitle(archive.seasonKey)} (${archive.playerCount} ranked)",
                    style = MaterialTheme.typography.labelLarge,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.Bold,
                  )
                  OutlinedButton(
                    onClick = {
                      if (expandedArchiveKey == archive.seasonKey) {
                        expandedArchiveKey = null
                      } else {
                        expandedArchiveKey = archive.seasonKey
                        onLoadSeasonRankings(archive.seasonKey)
                      }
                    },
                    modifier = Modifier.height(48.dp),
                  ) {
                    Text(if (expandedArchiveKey == archive.seasonKey) "Hide" else "Rankings")
                  }
                }
                archive.podium.forEach { p ->
                  Text(
                    text = "#${p.rank} ${p.displayName} • ${p.previousTrophies} -> ${p.newTrophies} Trophies • +${p.payoutCoins} Coins",
                    style = MaterialTheme.typography.labelSmall,
                    color = GoldAccent,
                  )
                }
                if (expandedArchiveKey == archive.seasonKey && selectedSeasonRankings.isNotEmpty()) {
                  HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
                  selectedSeasonRankings.take(15).forEach { r ->
                    Text(
                      text = "#${r.rank} ${r.displayName}: ${r.previousTrophies} -> ${r.newTrophies} (${r.previousTierTitle} -> ${r.newTierTitle})",
                      style = MaterialTheme.typography.labelSmall,
                      color = ArenaTextSecondary,
                    )
                  }
                }
              }
            }
          }
        }
      }
    }

    // Security Diagnostics: App Check + Recent Admin Audit Trail
    val isAppCheckHealthy = appCheckStatus.initialized && appCheckStatus.lastTokenSuccess != false
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, if (isAppCheckHealthy) MintSuccess.copy(alpha = 0.6f) else RedPalette.highlight),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(6.dp),
      ) {
        Text(
          text = "Security Diagnostics & Admin Audit Trail",
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "App Check: ${appCheckStatus.providerName} • Status: ${if (isAppCheckHealthy) "Verified Healthy" else (appCheckStatus.lastError ?: "Not initialized")}",
          style = MaterialTheme.typography.labelSmall,
          color = if (isAppCheckHealthy) MintSuccess else RedPalette.highlight,
        )
        if (auditLogs.isNotEmpty()) {
          HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
          auditLogs.take(10).forEach { log ->
            Text(
              text = "[${log.action}] ${log.details} (${formatAdminTimestamp(log.createdAtMs)})",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
            )
          }
        }
      }
    }
  }
}

@Composable
fun AdminLiveOpsSection(
  bannerConfig: LiveOpsBannerConfig,
  players: List<AdminPlayerSummary>,
  isBusy: Boolean,
  onSaveBanner: (LiveOpsBannerConfig) -> Unit,
  onSendNotification: (scope: String, targetUid: String, title: String, body: String, category: String) -> Unit,
) {
  var bannerEnabled by remember(bannerConfig) { mutableStateOf(bannerConfig.enabled) }
  var bannerTitle by remember(bannerConfig) { mutableStateOf(bannerConfig.title) }
  var bannerMessage by remember(bannerConfig) { mutableStateOf(bannerConfig.message) }
  var bannerSeverity by remember(bannerConfig) { mutableStateOf(bannerConfig.severity.ifBlank { "info" }) }
  var bannerCtaLabel by remember(bannerConfig) { mutableStateOf(bannerConfig.ctaLabel) }
  var bannerCtaTarget by remember(bannerConfig) { mutableStateOf(bannerConfig.ctaTarget.ifBlank { "none" }) }

  var notifScope by remember { mutableStateOf("global") }
  var targetUid by remember { mutableStateOf("") }
  var notifTitle by remember { mutableStateOf("") }
  var notifBody by remember { mutableStateOf("") }
  var notifCategory by remember { mutableStateOf("news") }

  Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("admin_liveops_banner_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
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
            Icon(imageVector = Icons.Rounded.Campaign, contentDescription = null, tint = GoldAccent)
            Text(
              text = "Remote Announcement Banner",
              style = MaterialTheme.typography.titleMedium,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
          Switch(
            checked = bannerEnabled,
            onCheckedChange = { bannerEnabled = it },
            colors = SwitchDefaults.colors(checkedThumbColor = Color(0xFF231900), checkedTrackColor = GoldAccent),
            modifier = Modifier.testTag("admin_banner_enabled_switch"),
          )
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("info" to "Info", "event" to "Event", "warning" to "Warning").forEach { (key, label) ->
            FilterChip(
              selected = bannerSeverity == key,
              onClick = { bannerSeverity = key },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldAccent,
                selectedLabelColor = Color(0xFF231900),
              ),
            )
          }
        }

        OutlinedTextField(
          value = bannerTitle,
          onValueChange = { bannerTitle = it.take(64) },
          label = { Text("Banner Title (max 64)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_banner_title_input"),
        )
        OutlinedTextField(
          value = bannerMessage,
          onValueChange = { bannerMessage = it.take(240) },
          label = { Text("Banner Message") },
          modifier = Modifier.fillMaxWidth().testTag("admin_banner_message_input"),
        )
        OutlinedTextField(
          value = bannerCtaLabel,
          onValueChange = { bannerCtaLabel = it.take(28) },
          label = { Text("Button Label (opt, max 28)") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth(),
        )
        Text(
          text = "Button Action Target",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
        )
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(
            "none" to "None",
            "online_lobby" to "Online Lobby",
            "shop" to "Shop",
            "tournaments" to "Tournaments",
          ).forEach { (key, label) ->
            FilterChip(
              selected = bannerCtaTarget == key,
              onClick = { bannerCtaTarget = key },
              label = { Text(label) },
              colors = FilterChipDefaults.filterChipColors(
                selectedContainerColor = GoldAccent,
                selectedLabelColor = Color(0xFF231900),
              ),
            )
          }
        }

        Button(
          onClick = {
            val safeTarget = when (bannerCtaTarget.trim().lowercase()) {
              "online", "online_lobby" -> "online_lobby"
              "shop" -> "shop"
              "tournaments" -> "tournaments"
              else -> "none"
            }
            onSaveBanner(
              LiveOpsBannerConfig(
                enabled = bannerEnabled,
                title = bannerTitle.trim().take(64),
                message = bannerMessage.trim().take(240),
                severity = bannerSeverity,
                ctaLabel = bannerCtaLabel.trim().take(28),
                ctaTarget = safeTarget,
              ),
            )
          },
          enabled = !isBusy && (!bannerEnabled || (bannerTitle.isNotBlank() && bannerMessage.isNotBlank())),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("admin_save_banner_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Text("Save Announcement Banner", fontWeight = FontWeight.Bold)
        }
      }
    }

    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("admin_liveops_notifications_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, BluePalette.highlight.copy(alpha = 0.65f)),
    ) {
      Column(
        modifier = Modifier.padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "Broadcast / Targeted Inbox Notification",
          style = MaterialTheme.typography.titleMedium,
          color = BluePalette.highlight,
          fontWeight = FontWeight.Bold,
        )
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          FilterChip(
            selected = notifScope == "global",
            onClick = { notifScope = "global" },
            label = { Text("Broadcast All") },
            modifier = Modifier.testTag("admin_notif_scope_global"),
          )
          FilterChip(
            selected = notifScope == "targeted",
            onClick = { notifScope = "targeted" },
            label = { Text("Targeted Player") },
            modifier = Modifier.testTag("admin_notif_scope_targeted"),
          )
        }

        if (notifScope == "targeted") {
          OutlinedTextField(
            value = targetUid,
            onValueChange = { targetUid = it.trim().take(64) },
            label = { Text("Target Player UID") },
            singleLine = true,
            modifier = Modifier.fillMaxWidth().testTag("admin_notif_target_uid_input"),
          )
          if (players.isNotEmpty()) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .horizontalScroll(rememberScrollState()),
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              players.take(8).forEach { p ->
                FilterChip(
                  selected = targetUid == p.uid,
                  onClick = { targetUid = p.uid },
                  label = { Text(p.displayName, maxLines = 1, overflow = TextOverflow.Ellipsis) },
                )
              }
            }
          }
        }

        Row(
          modifier = Modifier
            .fillMaxWidth()
            .horizontalScroll(rememberScrollState()),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf("news" to "News", "event" to "Event", "reward" to "Reward", "alert" to "Alert").forEach { (key, label) ->
            FilterChip(
              selected = notifCategory == key,
              onClick = { notifCategory = key },
              label = { Text(label) },
            )
          }
        }

        OutlinedTextField(
          value = notifTitle,
          onValueChange = { notifTitle = it.take(80) },
          label = { Text("Notification Title") },
          singleLine = true,
          modifier = Modifier.fillMaxWidth().testTag("admin_notif_title_input"),
        )
        OutlinedTextField(
          value = notifBody,
          onValueChange = { notifBody = it.take(300) },
          label = { Text("Notification Body") },
          modifier = Modifier.fillMaxWidth().testTag("admin_notif_body_input"),
        )

        Button(
          onClick = {
            onSendNotification(notifScope, targetUid, notifTitle.trim(), notifBody.trim(), notifCategory)
            notifTitle = ""
            notifBody = ""
          },
          enabled = !isBusy && notifTitle.isNotBlank() && notifBody.isNotBlank() &&
            (notifScope == "global" || targetUid.isNotBlank()),
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("admin_send_notification_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = BluePalette.primary,
            contentColor = Color.White,
          ),
        ) {
          Text(
            text = if (notifScope == "global") "Broadcast to All Players" else "Send Targeted Inbox Message",
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}


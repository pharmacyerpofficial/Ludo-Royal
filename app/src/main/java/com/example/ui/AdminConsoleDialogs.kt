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
internal fun AdminCoinGrantDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (amount: Int, note: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var amountText by remember(player.uid) { mutableStateOf("500") }
  var noteText by remember(player.uid) { mutableStateOf("Admin reward") }
  val parsedAmount = amountText.trim().toIntOrNull()

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Text(
        text = "Give Coins to ${player.displayName}",
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
      )
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "Current Balance: ${player.coins} Coins",
          style = MaterialTheme.typography.bodySmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          listOf(100, 500, 1000, -100).forEach { preset ->
            OutlinedButton(
              onClick = { amountText = preset.toString() },
              modifier = Modifier
                .weight(1f)
                .height(42.dp),
              contentPadding = PaddingValues(horizontal = 4.dp),
              shape = RoundedCornerShape(10.dp),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.6f)),
            ) {
              Text(
                text = if (preset > 0) "+$preset" else "$preset",
                style = MaterialTheme.typography.labelSmall,
                color = if (preset > 0) GoldAccent else RedPalette.highlight,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
        OutlinedTextField(
          value = amountText,
          onValueChange = { amountText = it.filter { ch -> ch.isDigit() || ch == '-' }.take(7) },
          label = { Text("Coin adjustment (-100,000 to +100,000)") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(keyboardType = KeyboardType.Number),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_coin_amount_input"),
        )
        OutlinedTextField(
          value = noteText,
          onValueChange = { noteText = it.take(48) },
          label = { Text("Ledger Note") },
          singleLine = true,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier.fillMaxWidth(),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = {
          val amt = parsedAmount ?: 0
          if (amt != 0) onConfirm(amt, noteText)
        },
        enabled = !isBusy && parsedAmount != null && parsedAmount != 0 && parsedAmount in -100_000..100_000,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_coin_grant"),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
        ),
      ) {
        Text("Apply", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
internal fun AdminBlockConfirmDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (reason: String) -> Unit,
  onDismiss: () -> Unit,
) {
  val willBlock = !player.blocked
  var reasonText by remember(player.uid) {
    mutableStateOf(
      if (willBlock) "Fair-play policy violation" else "",
    )
  }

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
          tint = if (willBlock) RedPalette.highlight else MintSuccess,
        )
        Text(
          text = if (willBlock) "Block ${player.displayName}?" else "Unblock ${player.displayName}?",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = if (willBlock) {
            "Blocked players are prevented by Firestore security rules from joining or creating online rooms, Coin Cups, and submitting reports."
          } else {
            "Restores full online multiplayer and Coin Cup access for ${player.displayName}."
          },
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        if (willBlock) {
          OutlinedTextField(
            value = reasonText,
            onValueChange = { reasonText = it.take(160) },
            label = { Text("Suspension Reason") },
            colors = OutlinedTextFieldDefaults.colors(
              focusedBorderColor = GoldAccent,
              unfocusedBorderColor = ArenaOutline,
              focusedTextColor = ArenaTextPrimary,
              unfocusedTextColor = ArenaTextPrimary,
            ),
            modifier = Modifier
              .fillMaxWidth()
              .testTag("admin_block_reason_input"),
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reasonText) },
        enabled = !isBusy,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_block_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = if (willBlock) RedPalette.primary else MintSuccess,
          contentColor = Color.White,
        ),
      ) {
        Text(if (willBlock) "Block Player" else "Unblock Player", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
internal fun AdminDeleteConfirmDialog(
  player: AdminPlayerSummary,
  isBusy: Boolean,
  onConfirm: (reason: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var reasonText by remember(player.uid) { mutableStateOf("Deleted by admin") }

  LudoModalDialog(
    visible = true,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.DeleteForever,
          contentDescription = null,
          tint = RedPalette.highlight,
        )
        Text(
          text = "Delete ${player.displayName}?",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
        Text(
          text = "This permanently removes their profile, leaderboard entry, friends, and backend account data. This action cannot be undone.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        OutlinedTextField(
          value = reasonText,
          onValueChange = { reasonText = it.take(160) },
          label = { Text("Deletion Reason") },
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = RedPalette.highlight,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("admin_delete_reason_input"),
        )
      }
    },
    confirmButton = {
      Button(
        onClick = { onConfirm(reasonText) },
        enabled = !isBusy,
        modifier = Modifier
          .height(48.dp)
          .testTag("admin_confirm_delete_button"),
        colors = ButtonDefaults.buttonColors(
          containerColor = RedPalette.primary,
          contentColor = Color.White,
        ),
      ) {
        Text("Delete Forever", fontWeight = FontWeight.Bold)
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text("Cancel", color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
internal fun AdminAdsManagementCard(
  initialConfig: AdPlacementConfig,
  isBusy: Boolean,
  onSaveConfig: (AdPlacementConfig) -> Unit,
) {
  var draft by remember(initialConfig) { mutableStateOf(initialConfig) }

  Card(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("admin_ads_management_card"),
    shape = RoundedCornerShape(18.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Campaign,
          contentDescription = null,
          tint = GoldAccent,
        )
        Column {
          Text(
            text = "AdMob Ad Placement Slots",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Control where ads appear and update live Ad Unit IDs",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
      }

      AdminAdSwitchRow(
        title = "Master Ads Enabled",
        subtitle = "Global kill-switch for all popup & rewarded ad opportunities",
        checked = draft.adsEnabled,
        onCheckedChange = { draft = draft.copy(adsEnabled = it) },
        testTag = "admin_ad_toggle_master",
      )
      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))
      AdminAdSwitchRow(
        title = "Rewarded Video (+25 Coins)",
        subtitle = "Shown in Shop ONLY when a video ad is loaded & player not restricted",
        checked = draft.rewardedCoinsEnabled,
        onCheckedChange = { draft = draft.copy(rewardedCoinsEnabled = it) },
        testTag = "admin_ad_toggle_rewarded",
      )
      AdminAdSwitchRow(
        title = "Back-Navigation & Post-Match Interstitial",
        subtitle = "Shows loaded interstitial when navigating back (never interrupts active online matches)",
        checked = draft.backNavInterstitialEnabled,
        onCheckedChange = {
          draft = draft.copy(backNavInterstitialEnabled = it, postMatchInterstitialEnabled = it)
        },
        testTag = "admin_ad_toggle_interstitial",
      )
      AdminAdSwitchRow(
        title = "Online Win Reward Multiplier Popup",
        subtitle = "Winner chooses 1× skip or watches SSV ad for 2× / 1.5× Coins",
        checked = draft.winMultiplierPopupEnabled,
        onCheckedChange = { draft = draft.copy(winMultiplierPopupEnabled = it) },
        testTag = "admin_ad_toggle_win_multiplier",
      )
      AdminAdSwitchRow(
        title = "Offline Comeback Bonus Roll",
        subtitle = "Optional rewarded second-chance roll in offline vs-Bot matches only",
        checked = draft.offlineComebackEnabled,
        onCheckedChange = { draft = draft.copy(offlineComebackEnabled = it) },
        testTag = "admin_ad_toggle_offline_comeback",
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Win Multiplier:",
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextPrimary,
          modifier = Modifier.weight(1f),
        )
        listOf(1.5, 2.0).forEach { mult ->
          val selected = draft.winRewardMultiplier == mult
          FilterChip(
            selected = selected,
            onClick = { draft = draft.copy(winRewardMultiplier = mult) },
            label = { Text(if (mult == 1.5) "1.5×" else "2×", fontWeight = FontWeight.Bold) },
            colors = FilterChipDefaults.filterChipColors(
              selectedContainerColor = GoldAccent,
              selectedLabelColor = Color(0xFF231900),
            ),
          )
        }
      }

      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

      OutlinedTextField(
        value = draft.rewardedAdUnitId,
        onValueChange = { draft = draft.copy(rewardedAdUnitId = it.take(80)) },
        label = { Text("Rewarded Ad Unit ID") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = GoldAccent,
          unfocusedBorderColor = ArenaOutline,
          focusedTextColor = ArenaTextPrimary,
          unfocusedTextColor = ArenaTextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )
      OutlinedTextField(
        value = draft.interstitialAdUnitId,
        onValueChange = { draft = draft.copy(interstitialAdUnitId = it.take(80)) },
        label = { Text("Interstitial Ad Unit ID") },
        singleLine = true,
        colors = OutlinedTextFieldDefaults.colors(
          focusedBorderColor = GoldAccent,
          unfocusedBorderColor = ArenaOutline,
          focusedTextColor = ArenaTextPrimary,
          unfocusedTextColor = ArenaTextPrimary,
        ),
        modifier = Modifier.fillMaxWidth(),
      )

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedButton(
          onClick = {
            draft = draft.copy(
              rewardedAdUnitId = AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
              interstitialAdUnitId = AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
            )
          },
          enabled = !isBusy,
          modifier = Modifier.height(48.dp),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArenaOutline),
          colors = ButtonDefaults.outlinedButtonColors(contentColor = ArenaTextSecondary),
        ) {
          Text("Test IDs", fontWeight = FontWeight.SemiBold)
        }
        Button(
          onClick = { onSaveConfig(draft) },
          enabled = !isBusy,
          modifier = Modifier
            .weight(1f)
            .height(48.dp)
            .testTag("admin_save_ads_button"),
          shape = RoundedCornerShape(12.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Text("Save Ad Settings", fontWeight = FontWeight.Bold)
        }
      }
    }
  }
}

@Composable
internal fun AdminAdSwitchRow(
  title: String,
  subtitle: String,
  checked: Boolean,
  onCheckedChange: (Boolean) -> Unit,
  testTag: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
      Text(
        text = title,
        style = MaterialTheme.typography.labelLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.SemiBold,
      )
      Text(
        text = subtitle,
        style = MaterialTheme.typography.labelSmall,
        color = ArenaTextSecondary,
      )
    }
    Switch(
      checked = checked,
      onCheckedChange = onCheckedChange,
      modifier = Modifier.testTag(testTag),
      colors = SwitchDefaults.colors(
        checkedThumbColor = Color(0xFF231900),
        checkedTrackColor = GoldAccent,
      ),
    )
  }
}


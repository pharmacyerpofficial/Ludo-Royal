package com.example.ui

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.rounded.DeleteForever
import androidx.compose.material.icons.rounded.Flag
import androidx.compose.material.icons.rounded.PrivacyTip
import androidx.compose.material.icons.rounded.Warning
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.RadioButton
import androidx.compose.material3.RadioButtonDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import com.example.R
import com.example.data.ReportReason
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette

@Composable
fun PrivacyPolicyDialog(
  visible: Boolean,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
    onDismissRequest = onDismiss,
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.PrivacyTip,
          contentDescription = null,
          tint = GoldAccent,
        )
        Text(
          text = stringResource(R.string.privacy_policy_title),
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 360.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        PolicySection(
          heading = "1. Data We Collect & Why",
          body = "Ludo Royale uses Google Sign-In solely to authenticate your player account, sync your Coins, cosmetics, monthly League trophies, playtime totals, and global leaderboard standing. Offline and Pass & Play modes work without sign-in and store local match preferences only on your device.",
        )
        PolicySection(
          heading = "2. Online Multiplayer, Cups & Moderation",
          body = "When you join Online Rooms, Coin Cups, or submit a Fair-Play Report, your chosen nickname, emblem, match actions, and report reason are stored securely in Cloud Firestore so matches stay synchronized and abusive accounts can be reviewed.",
        )
        PolicySection(
          heading = "3. Permissions & Hardware",
          body = "Ludo Royale only requests Network access for online play and optional Bluetooth permissions when you choose Nearby Bluetooth play. We do not access your photos, contacts, SMS, or precise GPS location.",
        )
        PolicySection(
          heading = "4. Monthly Seasons & Account Deletion",
          body = "Competitive leaderboard trophies reset downward at the start of every UTC calendar month while preserving Coins and career win totals. You can permanently delete your cloud profile, leaderboard record, and local app data anytime via Profile -> Delete Account & Cloud Data.",
        )
      }
    },
    confirmButton = {
      TextButton(
        onClick = onDismiss,
        modifier = Modifier.testTag("privacy_policy_close_button"),
      ) {
        Text(text = stringResource(R.string.close_label), color = GoldAccent, fontWeight = FontWeight.Bold)
      }
    },
  )
}

@Composable
private fun PolicySection(heading: String, body: String) {
  Surface(
    shape = RoundedCornerShape(12.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier
        .fillMaxWidth()
        .padding(12.dp),
      verticalArrangement = Arrangement.spacedBy(4.dp),
    ) {
      Text(
        text = heading,
        style = MaterialTheme.typography.labelLarge,
        color = GoldAccent,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = body,
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )
    }
  }
}

@Composable
fun DeleteAccountConfirmDialog(
  visible: Boolean,
  isBusy: Boolean,
  errorMessage: String?,
  onConfirmDelete: () -> Unit,
  onDismiss: () -> Unit,
) {
  LudoModalDialog(
    visible = visible,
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
          text = stringResource(R.string.delete_account_title),
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier.fillMaxWidth(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Surface(
          shape = RoundedCornerShape(12.dp),
          color = RedPalette.primary.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, RedPalette.highlight.copy(alpha = 0.6f)),
        ) {
          Row(
            modifier = Modifier.padding(12.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            verticalAlignment = Alignment.Top,
          ) {
            Icon(
              imageVector = Icons.Rounded.Warning,
              contentDescription = null,
              tint = RedPalette.highlight,
              modifier = Modifier.size(18.dp),
            )
            Text(
              text = stringResource(R.string.delete_account_warning),
              style = MaterialTheme.typography.bodySmall,
              color = ArenaTextPrimary,
            )
          }
        }
        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = RedPalette.highlight,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = onConfirmDelete,
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(
          containerColor = RedPalette.primary,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .height(48.dp)
          .testTag("confirm_delete_account_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = Color.White,
            strokeWidth = 2.dp,
          )
        } else {
          Text(
            text = stringResource(R.string.delete_permanently),
            fontWeight = FontWeight.Bold,
          )
        }
      }
    },
    dismissButton = {
      TextButton(
        onClick = onDismiss,
        enabled = !isBusy,
      ) {
        Text(text = stringResource(R.string.cancel), color = ArenaTextPrimary)
      }
    },
  )
}

@Composable
fun ReportPlayerDialog(
  visible: Boolean,
  targetName: String,
  isBusy: Boolean,
  errorMessage: String?,
  onSubmit: (reason: ReportReason, details: String) -> Unit,
  onDismiss: () -> Unit,
) {
  var selectedReason by remember(visible, targetName) { mutableStateOf(ReportReason.CHEATING) }
  var details by remember(visible, targetName) { mutableStateOf("") }

  LudoModalDialog(
    visible = visible,
    onDismissRequest = { if (!isBusy) onDismiss() },
    title = {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.Flag,
          contentDescription = null,
          tint = RedPalette.highlight,
        )
        Text(
          text = "Report $targetName",
          style = MaterialTheme.typography.titleLarge,
          color = ArenaTextPrimary,
        )
      }
    },
    text = {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .heightIn(max = 380.dp)
          .verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Select a reason for moderation review:",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        ReportReason.entries.forEach { reason ->
          val selected = selectedReason == reason
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(12.dp))
              .clickable(enabled = !isBusy) { selectedReason = reason },
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
              verticalAlignment = Alignment.CenterVertically,
            ) {
              RadioButton(
                selected = selected,
                onClick = { selectedReason = reason },
                enabled = !isBusy,
                colors = RadioButtonDefaults.colors(
                  selectedColor = GoldAccent,
                  unselectedColor = ArenaTextSecondary,
                ),
              )
              Spacer(modifier = Modifier.width(6.dp))
              Text(
                text = reason.label,
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextPrimary,
                fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
              )
            }
          }
        }
        OutlinedTextField(
          value = details,
          onValueChange = { details = it.take(240) },
          label = { Text("Details (optional)") },
          enabled = !isBusy,
          maxLines = 3,
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
            focusedLabelColor = GoldAccent,
            unfocusedLabelColor = ArenaTextSecondary,
          ),
          modifier = Modifier
            .fillMaxWidth()
            .testTag("report_details_input"),
        )
        if (!errorMessage.isNullOrBlank()) {
          Text(
            text = errorMessage,
            style = MaterialTheme.typography.bodySmall,
            color = RedPalette.highlight,
          )
        }
      }
    },
    confirmButton = {
      Button(
        onClick = { onSubmit(selectedReason, details) },
        enabled = !isBusy,
        colors = ButtonDefaults.buttonColors(
          containerColor = RedPalette.primary,
          contentColor = Color.White,
        ),
        modifier = Modifier
          .height(48.dp)
          .testTag("report_submit_button"),
      ) {
        if (isBusy) {
          CircularProgressIndicator(
            modifier = Modifier.size(18.dp),
            color = Color.White,
            strokeWidth = 2.dp,
          )
        } else {
          Text(text = stringResource(R.string.submit_report), fontWeight = FontWeight.Bold)
        }
      }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, enabled = !isBusy) {
        Text(text = stringResource(R.string.cancel), color = MintSuccess)
      }
    },
  )
}

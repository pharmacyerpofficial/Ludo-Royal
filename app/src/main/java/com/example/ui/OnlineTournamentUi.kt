package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.CoinEconomyCatalog
import com.example.data.LudoStats
import com.example.data.OnlineTournament
import com.example.data.OnlineTournamentMatch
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

@Composable
fun OnlineTournamentTabContent(
  uid: String,
  stats: LudoStats,
  tourneyState: OnlineTournamentUiState,
  onSelectTourney: (String?) -> Unit,
  onJoinCodeChange: (String) -> Unit,
  onCreateTourney: (title: String, bracketSize: Int, entryFee: Int, tokensPerPlayer: Int) -> Unit,
  onJoinTourney: (String) -> Unit,
  onLeaveOrCancelTourney: (String) -> Unit,
  onClaimCancelledRefund: (String) -> Unit,
  onStartBracket: (String) -> Unit,
  onPlayMatch: (OnlineTournament, String) -> Unit,
  onSyncMatch: (tourneyId: String, matchId: String) -> Unit,
  onClaimPayout: (String) -> Unit,
  onDismissMessages: () -> Unit,
) {
  if (tourneyState.errorMessage != null || tourneyState.statusMessage != null) {
    val isErr = tourneyState.errorMessage != null
    Surface(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("tourney_feedback_banner"),
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurface,
      border = BorderStroke(1.dp, if (isErr) RedPalette.highlight else MintSuccess.copy(alpha = 0.7f)),
    ) {
      Row(
        modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = if (isErr) Icons.Rounded.Close else Icons.Rounded.EmojiEvents,
          contentDescription = null,
          tint = if (isErr) RedPalette.highlight else GoldAccent,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = tourneyState.errorMessage ?: tourneyState.statusMessage.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = if (isErr) RedPalette.highlight else ArenaTextPrimary,
          modifier = Modifier.weight(1f),
        )
        IconButton(
          onClick = onDismissMessages,
          modifier = Modifier.size(48.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Close,
            contentDescription = "Dismiss tournament message",
            tint = ArenaTextSecondary,
            modifier = Modifier.size(18.dp),
          )
        }
      }
    }
  }

  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(16.dp),
    color = ArenaSurface,
    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Icon(
          imageVector = Icons.Rounded.MonetizationOn,
          contentDescription = "Coins wallet",
          tint = GoldAccent,
          modifier = Modifier.size(22.dp),
        )
        Column {
          Text(
            text = "${stats.coins} Coins Available",
            style = MaterialTheme.typography.titleSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "Backend Verified • 75% Champion / 25% Runner-Up",
            style = MaterialTheme.typography.labelSmall,
            color = ArenaTextSecondary,
          )
        }
      }
    }
  }

  val selectedTourney = remember(
    tourneyState.selectedTourneyId,
    tourneyState.myTournaments,
    tourneyState.openTournaments,
  ) {
    val targetId = tourneyState.selectedTourneyId ?: return@remember null
    tourneyState.myTournaments.firstOrNull { it.tourneyId == targetId }
      ?: tourneyState.openTournaments.firstOrNull { it.tourneyId == targetId }
  }

  if (selectedTourney != null) {
    OnlineTournamentDetailView(
      uid = uid,
      tourney = selectedTourney,
      isBusy = tourneyState.isBusy,
      onBackToList = { onSelectTourney(null) },
      onJoinTourney = onJoinTourney,
      onLeaveOrCancel = { onLeaveOrCancelTourney(selectedTourney.tourneyId) },
      onClaimRefund = { onClaimCancelledRefund(selectedTourney.tourneyId) },
      onStartBracket = { onStartBracket(selectedTourney.tourneyId) },
      onPlayMatch = { matchId -> onPlayMatch(selectedTourney, matchId) },
      onSyncMatch = { matchId -> onSyncMatch(selectedTourney.tourneyId, matchId) },
      onClaimPayout = { onClaimPayout(selectedTourney.tourneyId) },
    )
    return
  }

  OnlineTournamentHubList(
    uid = uid,
    stats = stats,
    tourneyState = tourneyState,
    onSelectTourney = onSelectTourney,
    onJoinCodeChange = onJoinCodeChange,
    onCreateTourney = onCreateTourney,
    onJoinTourney = onJoinTourney,
  )
}

@Composable
private fun OnlineTournamentHubList(
  uid: String,
  stats: LudoStats,
  tourneyState: OnlineTournamentUiState,
  onSelectTourney: (String?) -> Unit,
  onJoinCodeChange: (String) -> Unit,
  onCreateTourney: (title: String, bracketSize: Int, entryFee: Int, tokensPerPlayer: Int) -> Unit,
  onJoinTourney: (String) -> Unit,
) {
  var titleDraft by remember { mutableStateOf("Royal Coin Cup") }
  var bracketSize by remember { mutableIntStateOf(4) }
  var entryFee by remember { mutableIntStateOf(CoinEconomyCatalog.TOURNAMENT_ENTRY_FEES[1]) }
  var tokensPerPlayer by remember { mutableIntStateOf(4) }
  val focusManager = LocalFocusManager.current

  val totalPot = CoinEconomyCatalog.calculateTournamentPot(entryFee, bracketSize)
  val champPrize = CoinEconomyCatalog.calculateChampionPrize(entryFee, bracketSize)
  val runnerPrize = CoinEconomyCatalog.calculateRunnerUpPrize(entryFee, bracketSize)
  val canAffordCreate = stats.coins >= entryFee

  // Create Online Coin Cup Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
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
          Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent)
          Text(
            text = "Create Coin Cup",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = GoldAccent.copy(alpha = 0.16f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
        ) {
          Text(
            text = "POT $totalPot COINS",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }

      OutlinedTextField(
        value = titleDraft,
        onValueChange = { titleDraft = it.take(28) },
        label = { Text("Cup Name") },
        singleLine = true,
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Words,
          imeAction = ImeAction.Done,
        ),
        keyboardActions = KeyboardActions(onDone = { focusManager.clearFocus() }),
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
          .testTag("tourney_create_title_input"),
      )

      Text(text = "Bracket Size", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(4 to "4P Knockout", 8 to "8P Championship").forEach { (size, label) ->
          val selected = bracketSize == size
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { bracketSize = size }
              .testTag("tourney_size_$size"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Box(contentAlignment = Alignment.Center, modifier = Modifier.padding(horizontal = 8.dp)) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Text(text = "Entry Stake (Coins)", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        CoinEconomyCatalog.TOURNAMENT_ENTRY_FEES.forEach { fee ->
          val selected = entryFee == fee
          val affordable = stats.coins >= fee
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { entryFee = fee }
              .testTag("tourney_fee_$fee"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "$fee",
                style = MaterialTheme.typography.labelLarge,
                color = when {
                  selected -> Color(0xFF231900)
                  !affordable -> ArenaTextSecondary.copy(alpha = 0.45f)
                  else -> ArenaTextPrimary
                },
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Text(text = "Tokens per Duel", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1 to "1 Blitz", 2 to "2 Fast", 4 to "4 Classic").forEach { (tokens, label) ->
          val selected = tokensPerPlayer == tokens
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { tokensPerPlayer = tokens }
              .testTag("tourney_tokens_$tokens"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = label,
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.4f)),
      ) {
        Row(
          modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 12.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "1st: +$champPrize Coins",
            style = MaterialTheme.typography.labelMedium,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = "2nd: +$runnerPrize Coins",
            style = MaterialTheme.typography.labelMedium,
            color = MintSuccess,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      Button(
        onClick = {
          focusManager.clearFocus()
          onCreateTourney(titleDraft.trim().ifEmpty { "Coin Cup" }, bracketSize, entryFee, tokensPerPlayer)
        },
        enabled = !tourneyState.isBusy && canAffordCreate,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("tourney_create_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
          disabledContainerColor = ArenaSurfaceElevated,
          disabledContentColor = ArenaTextSecondary,
        ),
      ) {
        if (tourneyState.isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = GoldAccent, strokeWidth = 2.dp)
        } else {
          Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = if (canAffordCreate) {
              "Stake $entryFee Coins & Create Cup"
            } else {
              "Need $entryFee Coins to Enter"
            },
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  // Join by Cup Code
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
        text = "Join Cup by Code",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        OutlinedTextField(
          value = tourneyState.joinCodeInput,
          onValueChange = onJoinCodeChange,
          label = { Text("Cup Code") },
          placeholder = { Text("e.g. CUP8A2") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = {
              focusManager.clearFocus()
              if (tourneyState.joinCodeInput.trim().length >= 4) onJoinTourney(tourneyState.joinCodeInput)
            },
          ),
          colors = OutlinedTextFieldDefaults.colors(
            focusedBorderColor = GoldAccent,
            unfocusedBorderColor = ArenaOutline,
            focusedTextColor = ArenaTextPrimary,
            unfocusedTextColor = ArenaTextPrimary,
            focusedLabelColor = GoldAccent,
            unfocusedLabelColor = ArenaTextSecondary,
          ),
          modifier = Modifier
            .weight(1f)
            .testTag("tourney_join_code_input"),
        )
        Button(
          onClick = {
            focusManager.clearFocus()
            onJoinTourney(tourneyState.joinCodeInput)
          },
          enabled = !tourneyState.isBusy && tourneyState.joinCodeInput.trim().length >= 4,
          modifier = Modifier
            .height(54.dp)
            .testTag("tourney_join_code_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = BluePalette.primary, contentColor = Color.White),
        ) {
          Text("Enter", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  // My Coin Cups
  if (tourneyState.myTournaments.isNotEmpty()) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.55f)),
    ) {
      Column(
        modifier = Modifier.padding(18.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Text(
          text = "My Coin Cups (${tourneyState.myTournaments.size})",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        tourneyState.myTournaments.forEach { tourney ->
          OnlineTournamentSummaryCard(
            uid = uid,
            tourney = tourney,
            actionLabel = "Open Bracket",
            enabled = true,
            onClick = { onSelectTourney(tourney.tourneyId) },
            testTag = "my_tourney_card_${tourney.tourneyId}",
          )
        }
      }
    }
  }

  // Open Coin Cups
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
        text = "Open Coin Cups",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      when {
        tourneyState.isLoadingOpen -> {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldAccent, strokeWidth = 2.dp)
            Text("Searching live Coin Cups…", style = MaterialTheme.typography.bodySmall, color = ArenaTextSecondary)
          }
        }
        tourneyState.openTournaments.isEmpty() -> {
          Text(
            text = "No open Coin Cups right now. Create one above to start staking!",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }
        else -> {
          tourneyState.openTournaments.forEach { tourney ->
            val alreadyIn = uid in tourney.participantUids
            val affordable = stats.coins >= tourney.entryFee
            OnlineTournamentSummaryCard(
              uid = uid,
              tourney = tourney,
              actionLabel = when {
                alreadyIn -> "Open"
                affordable -> "Stake ${tourney.entryFee}"
                else -> "${tourney.entryFee} Coins"
              },
              enabled = !tourneyState.isBusy && (alreadyIn || affordable),
              onClick = {
                if (alreadyIn) {
                  onSelectTourney(tourney.tourneyId)
                } else {
                  onJoinTourney(tourney.tourneyId)
                }
              },
              testTag = "open_tourney_card_${tourney.tourneyId}",
            )
          }
        }
      }
    }
  }
}

@Composable
private fun OnlineTournamentSummaryCard(
  uid: String,
  tourney: OnlineTournament,
  actionLabel: String,
  enabled: Boolean,
  onClick: () -> Unit,
  testTag: String,
) {
  val statusColor = when (tourney.status) {
    "playing" -> MintSuccess
    "finished" -> GoldAccent
    "cancelled" -> RedPalette.highlight
    else -> BluePalette.highlight
  }
  val needsClaim = (tourney.status == "finished" &&
    (tourney.championUid == uid || tourney.runnerUpUid == uid) &&
    uid !in tourney.payoutClaimedUids) ||
    (tourney.status == "cancelled" && uid in tourney.participantUids && uid !in tourney.refundedUids)

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 66.dp)
      .clip(RoundedCornerShape(14.dp))
      .clickable(enabled = enabled, onClick = onClick)
      .testTag(testTag),
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, if (needsClaim) GoldAccent else ArenaOutline),
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 14.dp, vertical = 12.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Column(
        modifier = Modifier.weight(1f),
        verticalArrangement = Arrangement.spacedBy(2.dp),
      ) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(6.dp),
        ) {
          Text(
            text = "${tourney.title} • ${tourney.tourneyId}",
            style = MaterialTheme.typography.titleSmall,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            modifier = Modifier.weight(1f, fill = false),
          )
          Surface(
            shape = RoundedCornerShape(6.dp),
            color = statusColor.copy(alpha = 0.16f),
          ) {
            Text(
              text = tourney.status.uppercase(),
              style = MaterialTheme.typography.labelSmall,
              color = statusColor,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp),
            )
          }
        }
        val openSeats = (tourney.bracketSize - tourney.participants.size).coerceAtLeast(0)
        val seatLabel = if (tourney.status == "waiting" && openSeats > 0) {
          "${tourney.participants.size}/${tourney.bracketSize} ($openSeats open)"
        } else {
          "${tourney.participants.size}/${tourney.bracketSize} Players"
        }
        Text(
          text = "$seatLabel  •  Entry ${tourney.entryFee}  •  Pot ${tourney.totalPotCoins} Coins",
          style = MaterialTheme.typography.labelSmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (needsClaim) "Claim!" else actionLabel,
        style = MaterialTheme.typography.labelLarge,
        color = if (enabled || needsClaim) GoldAccent else ArenaTextSecondary,
        fontWeight = FontWeight.Bold,
      )
    }
  }
}

@Composable
private fun OnlineTournamentDetailView(
  uid: String,
  tourney: OnlineTournament,
  isBusy: Boolean,
  onBackToList: () -> Unit,
  onJoinTourney: (String) -> Unit,
  onLeaveOrCancel: () -> Unit,
  onClaimRefund: () -> Unit,
  onStartBracket: () -> Unit,
  onPlayMatch: (String) -> Unit,
  onSyncMatch: (String) -> Unit,
  onClaimPayout: () -> Unit,
) {
  val context = LocalContext.current
  val isHost = tourney.hostUid == uid
  val isJoined = uid in tourney.participantUids
  val isFull = tourney.participantUids.size >= tourney.bracketSize

  // Header & Pot Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(10.dp),
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween,
      ) {
        OutlinedButton(
          onClick = onBackToList,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("tourney_back_to_list_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
            contentDescription = null,
            tint = ArenaTextPrimary,
            modifier = Modifier.size(16.dp),
          )
          Spacer(modifier = Modifier.width(4.dp))
          Text("Cups", color = ArenaTextPrimary, style = MaterialTheme.typography.labelLarge)
        }

        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(6.dp)) {
          Text(
            text = tourney.tourneyId,
            style = MaterialTheme.typography.titleMedium,
            color = GoldAccent,
            fontWeight = FontWeight.ExtraBold,
          )
          IconButton(
            onClick = {
              val cm = context.getSystemService(ClipboardManager::class.java)
              cm?.setPrimaryClip(ClipData.newPlainText("Cup Code", tourney.tourneyId))
            },
            modifier = Modifier
              .size(48.dp)
              .testTag("tourney_copy_code_button"),
            colors = IconButtonDefaults.iconButtonColors(
              containerColor = ArenaSurfaceElevated,
              contentColor = GoldAccent,
            ),
          ) {
            Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy Cup code")
          }
        }
      }

      Text(
        text = tourney.title,
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = "${tourney.bracketSize}P Knockout • Entry ${tourney.entryFee} Coins • ${tourney.tokensPerPlayer} Tokens • Status: ${tourney.status.uppercase()}",
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )

      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = GoldAccent.copy(alpha = 0.14f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("Total Pot", style = MaterialTheme.typography.labelSmall, color = ArenaTextSecondary)
            Text(
              "${tourney.totalPotCoins} Coins",
              style = MaterialTheme.typography.titleSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("1st (75%)", style = MaterialTheme.typography.labelSmall, color = ArenaTextSecondary)
            Text(
              "+${tourney.championPrizeCoins}",
              style = MaterialTheme.typography.titleSmall,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
        Surface(
          modifier = Modifier.weight(1f),
          shape = RoundedCornerShape(12.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Column(modifier = Modifier.padding(10.dp), horizontalAlignment = Alignment.CenterHorizontally) {
            Text("2nd (25%)", style = MaterialTheme.typography.labelSmall, color = ArenaTextSecondary)
            Text(
              "+${tourney.runnerUpPrizeCoins}",
              style = MaterialTheme.typography.titleSmall,
              color = MintSuccess,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(12.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        val scheduleText = when (tourney.status) {
          "waiting" -> {
            val openSeats = (tourney.bracketSize - tourney.participants.size).coerceAtLeast(0)
            if (openSeats > 0) {
              "Schedule: Starts live once $openSeats more player${if (openSeats == 1) "" else "s"} enter & host locks bracket • 100% entry fee refund on leave or cancel."
            } else {
              "Schedule: All ${tourney.bracketSize} seats filled — ready for ${tourney.hostName} to lock & start Round 1."
            }
          }
          "playing" -> {
            val stages = if (tourney.bracketSize == 8) "Quarterfinals -> Semifinals -> Grand Final" else "Semifinals -> Grand Final"
            "Schedule: Live Knockout ($stages) • Winner takes ${tourney.championPrizeCoins}, Runner-Up takes ${tourney.runnerUpPrizeCoins} Coins."
          }
          "cancelled" -> "Schedule: Cup cancelled before bracket lock — 100% entry fee refunded atomically."
          else -> "Completed Cup • Champion & Runner-Up verified prizes unlocked for claim."
        }
        Text(
          text = scheduleText,
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
        )
      }
    }
  }

  when (tourney.status) {
    "waiting" -> {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text(
            text = "Entrants (${tourney.participants.size}/${tourney.bracketSize})",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          tourney.participants.forEach { p ->
            val (avatarIcon, avatarColor) = AVATAR_ICONS[p.avatarId.coerceIn(AVATAR_ICONS.indices)]
            val pal = avatarColor.palette()
            Surface(
              modifier = Modifier.fillMaxWidth(),
              shape = RoundedCornerShape(12.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, if (p.uid == uid) GoldAccent.copy(alpha = 0.65f) else ArenaOutline),
            ) {
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                Text("#${p.seed}", style = MaterialTheme.typography.labelLarge, color = GoldAccent, fontWeight = FontWeight.Bold)
                Box(
                  modifier = Modifier
                    .size(30.dp)
                    .clip(CircleShape)
                    .background(pal.primary),
                  contentAlignment = Alignment.Center,
                ) {
                  Icon(imageVector = avatarIcon, contentDescription = null, tint = pal.onPrimary, modifier = Modifier.size(16.dp))
                }
                Text(
                  text = if (p.uid == uid) "${p.name} (You)" else p.name,
                  style = MaterialTheme.typography.titleSmall,
                  color = ArenaTextPrimary,
                  modifier = Modifier.weight(1f),
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                if (p.uid == tourney.hostUid) {
                  Text("Host", style = MaterialTheme.typography.labelSmall, color = GoldAccent, fontWeight = FontWeight.Bold)
                }
              }
            }
          }
        }
      }

      if (!isJoined && !isFull) {
        Button(
          onClick = { onJoinTourney(tourney.tourneyId) },
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("tourney_detail_join_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
        ) {
          Text("Stake ${tourney.entryFee} Coins & Enter Cup", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
      }

      if (isHost) {
        Button(
          onClick = onStartBracket,
          enabled = !isBusy && isFull,
          modifier = Modifier
            .fillMaxWidth()
            .height(54.dp)
            .testTag("tourney_start_bracket_button"),
          shape = RoundedCornerShape(16.dp),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
            disabledContainerColor = ArenaSurfaceElevated,
            disabledContentColor = ArenaTextSecondary,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text(
            text = if (isFull) "Lock & Start Bracket" else "Waiting for ${tourney.bracketSize - tourney.participants.size} More",
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }

      if (isJoined) {
        OutlinedButton(
          onClick = onLeaveOrCancel,
          enabled = !isBusy,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 50.dp)
            .testTag("tourney_leave_cancel_button"),
          shape = RoundedCornerShape(16.dp),
          border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.6f)),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = RedPalette.primary.copy(alpha = 0.14f),
            contentColor = RedPalette.highlight,
          ),
        ) {
          Text(
            text = if (isHost) "Cancel Cup & Refund Entry" else "Leave Cup & Refund (+${tourney.entryFee})",
            style = MaterialTheme.typography.labelLarge,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    "cancelled" -> {
      val needsRefund = uid in tourney.participantUids && uid !in tourney.refundedUids
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(20.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, RedPalette.highlight.copy(alpha = 0.6f)),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
          Text("Cup Cancelled", style = MaterialTheme.typography.titleMedium, color = RedPalette.highlight, fontWeight = FontWeight.Bold)
          Text(
            text = if (needsRefund) {
              "Claim your full ${tourney.entryFee}-Coin entry fee refund back to your account."
            } else {
              "All refunds for your seat have been processed."
            },
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
          if (needsRefund) {
            Button(
              onClick = onClaimRefund,
              enabled = !isBusy,
              modifier = Modifier
                .fillMaxWidth()
                .height(52.dp)
                .testTag("tourney_claim_refund_button"),
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
            ) {
              Text("Claim +${tourney.entryFee} Coin Refund", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    else -> {
      // "playing" or "finished"
      if (tourney.status == "finished") {
        val champName = tourney.participants.firstOrNull { it.uid == tourney.championUid }?.name ?: "Champion"
        val runnerName = tourney.participants.firstOrNull { it.uid == tourney.runnerUpUid }?.name ?: "Runner-Up"
        val myPrize = when (uid) {
          tourney.championUid -> tourney.championPrizeCoins
          tourney.runnerUpUid -> tourney.runnerUpPrizeCoins
          else -> 0
        }
        val canClaimPrize = myPrize > 0 && uid !in tourney.payoutClaimedUids

        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(22.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.5.dp, GoldAccent),
        ) {
          Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
              Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent)
              Text("Coin Cup Champions", style = MaterialTheme.typography.titleMedium, color = GoldAccent, fontWeight = FontWeight.Bold)
            }
            Text(
              text = "1st: $champName (+${tourney.championPrizeCoins} Coins)",
              style = MaterialTheme.typography.titleSmall,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
            Text(
              text = "2nd: $runnerName (+${tourney.runnerUpPrizeCoins} Coins)",
              style = MaterialTheme.typography.bodyMedium,
              color = MintSuccess,
              fontWeight = FontWeight.SemiBold,
            )
            if (canClaimPrize) {
              Button(
                onClick = onClaimPayout,
                enabled = !isBusy,
                modifier = Modifier
                  .fillMaxWidth()
                  .height(54.dp)
                  .testTag("tourney_claim_payout_button"),
                shape = RoundedCornerShape(16.dp),
                colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
              ) {
                Text("Claim +$myPrize Prize Coins", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
              }
            } else if (myPrize > 0) {
              Surface(
                shape = RoundedCornerShape(12.dp),
                color = MintSuccess.copy(alpha = 0.16f),
                border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.55f)),
              ) {
                Row(
                  modifier = Modifier
                    .fillMaxWidth()
                    .padding(10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(imageVector = Icons.Rounded.CheckCircle, contentDescription = null, tint = MintSuccess, modifier = Modifier.size(18.dp))
                  Text("Prize of +$myPrize Coins credited to your account", style = MaterialTheme.typography.labelMedium, color = MintSuccess)
                }
              }
            }
          }
        }
      }

      val rounds = tourney.matches.groupBy { it.roundIndex }.toSortedMap()
      rounds.forEach { (roundIdx, roundMatches) ->
        Card(
          modifier = Modifier.fillMaxWidth(),
          shape = RoundedCornerShape(20.dp),
          colors = CardDefaults.cardColors(containerColor = ArenaSurface),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Column(modifier = Modifier.padding(16.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            Text(
              text = tourney.roundTitle(roundIdx),
              style = MaterialTheme.typography.titleMedium,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
            roundMatches.forEachIndexed { idx, match ->
              OnlineTournamentMatchCard(
                uid = uid,
                match = match,
                isBusy = isBusy,
                onPlay = { onPlayMatch(match.matchId) },
                onSync = { onSyncMatch(match.matchId) },
              )
              if (idx < roundMatches.lastIndex) {
                HorizontalDivider(color = ArenaOutline.copy(alpha = 0.35f))
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OnlineTournamentMatchCard(
  uid: String,
  match: OnlineTournamentMatch,
  isBusy: Boolean,
  onPlay: () -> Unit,
  onSync: () -> Unit,
) {
  val isParticipant = uid == match.player1Uid || uid == match.player2Uid
  val p1Label = match.player1Name.ifBlank { "TBD" }
  val p2Label = match.player2Name.ifBlank { "TBD" }
  val winnerLabel = when (match.winnerUid) {
    match.player1Uid -> "$p1Label Wins"
    match.player2Uid -> "$p2Label Wins"
    else -> null
  }

  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("tourney_match_card_${match.matchId}"),
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, if (isParticipant && match.isReadyToPlay) GoldAccent else ArenaOutline),
  ) {
    Column(modifier = Modifier.padding(12.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = match.roundLabel,
          style = MaterialTheme.typography.labelLarge,
          color = ArenaTextSecondary,
        )
        if (winnerLabel != null) {
          Text(
            text = winnerLabel,
            style = MaterialTheme.typography.labelMedium,
            color = MintSuccess,
            fontWeight = FontWeight.Bold,
          )
        } else if (match.roomCode.isNotBlank()) {
          Text(
            text = "Room ${match.roomCode}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
          )
        }
      }

      Text(
        text = "$p1Label  vs  $p2Label",
        style = MaterialTheme.typography.titleSmall,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )

      if (match.isReadyToPlay && isParticipant) {
        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Button(
            onClick = onPlay,
            enabled = !isBusy,
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .testTag("tourney_play_match_${match.matchId}"),
            shape = RoundedCornerShape(12.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null, modifier = Modifier.size(18.dp))
            Spacer(modifier = Modifier.width(4.dp))
            Text(
              text = if (match.roomCode.isBlank()) "Enter Duel" else "Open Room",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }
          if (match.roomCode.isNotBlank()) {
            OutlinedButton(
              onClick = onSync,
              enabled = !isBusy,
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("tourney_sync_match_${match.matchId}"),
              shape = RoundedCornerShape(12.dp),
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Sync result", tint = GoldAccent, modifier = Modifier.size(18.dp))
            }
          }
        }
      }
    }
  }
}

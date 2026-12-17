package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.navigationBars
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.BasicTextField
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.History
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Shuffle
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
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
import androidx.compose.ui.focus.onFocusChanged
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.LudoStats
import com.example.game.AiDifficulty
import com.example.game.PlayerColor
import com.example.game.TournamentEngine
import com.example.game.TournamentMatchNode
import com.example.game.TournamentParticipant
import com.example.game.TournamentSetupState
import com.example.game.TournamentState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.palette

@Composable
fun TournamentScreen(
  setup: TournamentSetupState,
  activeTournament: TournamentState?,
  isSimulatingMatch: Boolean,
  hasReplay: Boolean,
  onBack: () -> Unit,
  onParticipantCountSelected: (Int) -> Unit,
  onTokensPerPlayerSelected: (Int) -> Unit,
  onParticipantNameChanged: (Int, String) -> Unit,
  onParticipantBotChanged: (Int, Boolean) -> Unit,
  onParticipantDifficultyChanged: (Int, AiDifficulty) -> Unit,
  onParticipantColorSelected: (Int, PlayerColor) -> Unit,
  onStartTournament: (shuffleSeeds: Boolean) -> Unit,
  onResetTournament: () -> Unit,
  onPlayMatch: (String) -> Unit,
  onSimulateMatch: (String) -> Unit,
  onOpenReplay: () -> Unit,
  stats: LudoStats = LudoStats(),
  onOpenOfflineSetup: () -> Unit = {},
) {
  BackHandler(onBack = onBack)
  var showModeDropdown by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      if (activeTournament == null) {
        Surface(
          color = ArenaSurface.copy(alpha = 0.94f),
          border = BorderStroke(1.dp, ArenaOutline),
        ) {
          Row(
            modifier = Modifier
              .fillMaxWidth()
              .windowInsetsPadding(WindowInsets.navigationBars)
              .padding(horizontal = 20.dp, vertical = 12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp),
            verticalAlignment = Alignment.CenterVertically,
          ) {
            OutlinedButton(
              onClick = { onStartTournament(true) },
              modifier = Modifier
                .height(54.dp)
                .testTag("tournament_shuffle_button"),
              shape = RoundedCornerShape(16.dp),
              border = BorderStroke(1.dp, ArenaOutline),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.Shuffle, contentDescription = null, tint = GoldAccent)
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "Shuffle", style = MaterialTheme.typography.labelLarge)
            }
            Button(
              onClick = { onStartTournament(false) },
              modifier = Modifier
                .weight(1f)
                .height(54.dp)
                .testTag("tournament_start_button"),
              shape = RoundedCornerShape(16.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = GoldAccent,
                contentColor = Color(0xFF231900),
              ),
            ) {
              Icon(imageVector = Icons.Rounded.EmojiEvents, contentDescription = null)
              Spacer(modifier = Modifier.width(8.dp))
              Text(text = "Start Bracket", style = MaterialTheme.typography.titleMedium)
            }
          }
        }
      }
    },
  ) { innerPadding ->
    LudoColorfulBackground(
      modifier = Modifier.testTag("tournament_screen"),
      contentModifier = Modifier.padding(innerPadding),
      boardThemeId = stats.equippedBoardTheme,
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 640.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Header
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(12.dp),
              modifier = Modifier.weight(1f),
            ) {
              IconButton(
                onClick = onBack,
                modifier = Modifier
                  .size(48.dp)
                  .testTag("tournament_back_button"),
                colors = IconButtonDefaults.iconButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = ArenaTextPrimary,
                ),
              ) {
                Icon(
                  imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                  contentDescription = "Back",
                )
              }
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = if (activeTournament == null) "Tournament Setup" else activeTournament.title,
                  style = MaterialTheme.typography.headlineSmall,
                  color = ArenaTextPrimary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                )
                Text(
                  text = if (activeTournament == null) {
                    "Offline Practice Cup (Pass & Play / Bots)"
                  } else {
                    "${activeTournament.participantCount} Contenders • ${activeTournament.completedMatchCount}/${activeTournament.totalRealMatchCount} Matches"
                  },
                  style = MaterialTheme.typography.bodySmall,
                  color = GoldAccent,
                )
              }
            }

            if (activeTournament == null) {
              Box {
                Surface(
                  modifier = Modifier
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { showModeDropdown = true }
                    .testTag("tournament_mode_selector_button"),
                  shape = RoundedCornerShape(14.dp),
                  color = GoldAccent,
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                  ) {
                    Text(
                      text = "Tournament",
                      style = MaterialTheme.typography.labelLarge,
                      color = Color(0xFF231900),
                      fontWeight = FontWeight.ExtraBold,
                    )
                    Icon(
                      imageVector = Icons.Rounded.KeyboardArrowDown,
                      contentDescription = "Switch between Offline Match and Tournament",
                      tint = Color(0xFF231900),
                      modifier = Modifier.size(18.dp),
                    )
                  }
                }

                DropdownMenu(
                  expanded = showModeDropdown,
                  onDismissRequest = { showModeDropdown = false },
                  containerColor = ArenaSurfaceElevated,
                ) {
                  DropdownMenuItem(
                    text = { Text("Offline Match", color = ArenaTextPrimary, fontWeight = FontWeight.SemiBold) },
                    leadingIcon = { Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = GoldAccent) },
                    onClick = {
                      showModeDropdown = false
                      onOpenOfflineSetup()
                    },
                    modifier = Modifier.testTag("tournament_switch_offline_option"),
                  )
                  DropdownMenuItem(
                    text = { Text("Tournament", color = GoldAccent, fontWeight = FontWeight.Bold) },
                    leadingIcon = { Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent) },
                    trailingIcon = { Icon(Icons.Rounded.Check, contentDescription = null, tint = GoldAccent) },
                    onClick = { showModeDropdown = false },
                  )
                }
              }
            } else {
              OutlinedButton(
                onClick = onResetTournament,
                modifier = Modifier
                  .height(44.dp)
                  .testTag("tournament_reset_button"),
                shape = RoundedCornerShape(12.dp),
                border = BorderStroke(1.dp, ArenaOutline),
                colors = ButtonDefaults.outlinedButtonColors(
                  containerColor = ArenaSurfaceElevated,
                  contentColor = ArenaTextPrimary,
                ),
              ) {
                Icon(imageVector = Icons.Rounded.Refresh, contentDescription = null, modifier = Modifier.size(16.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "New", style = MaterialTheme.typography.labelMedium)
              }
            }
          }

          if (activeTournament == null) {
            TournamentSetupContent(
              setup = setup,
              onParticipantCountSelected = onParticipantCountSelected,
              onTokensPerPlayerSelected = onTokensPerPlayerSelected,
              onParticipantNameChanged = onParticipantNameChanged,
              onParticipantBotChanged = onParticipantBotChanged,
              onParticipantDifficultyChanged = onParticipantDifficultyChanged,
              onParticipantColorSelected = onParticipantColorSelected,
            )
          } else {
            TournamentBracketContent(
              state = activeTournament,
              isSimulatingMatch = isSimulatingMatch,
              hasReplay = hasReplay,
              onPlayMatch = onPlayMatch,
              onSimulateMatch = onSimulateMatch,
              onResetTournament = onResetTournament,
              onOpenReplay = onOpenReplay,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun TournamentSetupContent(
  setup: TournamentSetupState,
  onParticipantCountSelected: (Int) -> Unit,
  onTokensPerPlayerSelected: (Int) -> Unit,
  onParticipantNameChanged: (Int, String) -> Unit,
  onParticipantBotChanged: (Int, Boolean) -> Unit,
  onParticipantDifficultyChanged: (Int, AiDifficulty) -> Unit,
  onParticipantColorSelected: (Int, PlayerColor) -> Unit,
) {
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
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
        Text(
          text = "Bracket Size",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
        Text(
          text = when (setup.participantCount) {
            4 -> "4 Players • Semis & Final"
            8 -> "8 Players • QF, Semis & Final"
            else -> "${setup.participantCount} Players • Top ${8 - setup.participantCount} Bye R1"
          },
          style = MaterialTheme.typography.labelMedium,
          color = GoldAccent,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(4, 5, 6, 7, 8).forEach { count ->
          val selected = setup.participantCount == count
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) GoldAccent else ArenaSurfaceElevated)
              .border(
                width = 1.dp,
                color = if (selected) GoldAccent else ArenaOutline,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onParticipantCountSelected(count) }
              .testTag("tournament_count_$count"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = "$count",
              style = MaterialTheme.typography.titleSmall,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
            )
          }
        }
      }

      HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Tokens per Duel",
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
        )
        Text(
          text = when (setup.tokensPerPlayer) {
            1 -> "1 Pawn (Blitz)"
            2 -> "2 Pawns (Fast)"
            else -> "4 Pawns (Classic)"
          },
          style = MaterialTheme.typography.labelMedium,
          color = MintSuccess,
        )
      }

      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        listOf(1 to "1 Blitz", 2 to "2 Fast", 4 to "4 Classic").forEach { (tokens, label) ->
          val selected = setup.tokensPerPlayer == tokens
          Box(
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .clip(RoundedCornerShape(14.dp))
              .background(if (selected) GoldAccent else ArenaSurfaceElevated)
              .border(
                width = 1.dp,
                color = if (selected) GoldAccent else ArenaOutline,
                shape = RoundedCornerShape(14.dp),
              )
              .clickable { onTokensPerPlayerSelected(tokens) }
              .testTag("tournament_tokens_$tokens"),
            contentAlignment = Alignment.Center,
          ) {
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
              color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
            )
          }
        }
      }
    }
  }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(16.dp),
      verticalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Text(
        text = "Contenders Roster",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
      )
      setup.participants.take(setup.participantCount).forEachIndexed { idx, p ->
        TournamentParticipantRow(
          index = idx,
          participant = p,
          onNameChanged = { onParticipantNameChanged(idx, it) },
          onBotChanged = { onParticipantBotChanged(idx, it) },
          onDifficultyChanged = { onParticipantDifficultyChanged(idx, it) },
          onColorSelected = { onParticipantColorSelected(idx, it) },
        )
        if (idx < setup.participantCount - 1) {
          HorizontalDivider(color = ArenaOutline.copy(alpha = 0.25f))
        }
      }
    }
  }
}

@Composable
private fun TournamentParticipantRow(
  index: Int,
  participant: TournamentParticipant,
  onNameChanged: (String) -> Unit,
  onBotChanged: (Boolean) -> Unit,
  onDifficultyChanged: (AiDifficulty) -> Unit,
  onColorSelected: (PlayerColor) -> Unit,
) {
  val pal = participant.preferredColor.palette()
  var showColorMenu by remember { mutableStateOf(false) }
  var showRoleMenu by remember { mutableStateOf(false) }
  var isFocused by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(52.dp),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    Text(
      text = "#${index + 1}",
      style = MaterialTheme.typography.labelMedium,
      color = GoldAccent,
      fontWeight = FontWeight.Bold,
      modifier = Modifier.width(24.dp),
    )

    Box {
      Box(
        modifier = Modifier
          .size(44.dp)
          .clip(CircleShape)
          .clickable { showColorMenu = true },
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(28.dp)
            .clip(CircleShape)
            .background(pal.primary)
            .border(1.8.dp, Color.White, CircleShape),
        )
      }
      DropdownMenu(
        expanded = showColorMenu,
        onDismissRequest = { showColorMenu = false },
        containerColor = ArenaSurfaceElevated,
      ) {
        PlayerColor.ALL_COLORS.forEach { color ->
          val swatch = color.palette()
          DropdownMenuItem(
            text = { Text(color.displayName, color = ArenaTextPrimary) },
            leadingIcon = {
              Box(
                modifier = Modifier
                  .size(16.dp)
                  .clip(CircleShape)
                  .background(swatch.primary)
                  .border(1.dp, Color.White, CircleShape),
              )
            },
            trailingIcon = {
              if (color == participant.preferredColor) {
                Icon(Icons.Rounded.Check, contentDescription = null, tint = GoldAccent)
              }
            },
            onClick = {
              showColorMenu = false
              onColorSelected(color)
            },
          )
        }
      }
    }

    Column(modifier = Modifier.weight(1f)) {
      BasicTextField(
        value = participant.name,
        onValueChange = onNameChanged,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyMedium.copy(
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Medium,
        ),
        cursorBrush = SolidColor(GoldAccent),
        keyboardOptions = KeyboardOptions(
          capitalization = KeyboardCapitalization.Words,
          imeAction = ImeAction.Done,
        ),
        modifier = Modifier
          .fillMaxWidth()
          .onFocusChanged { isFocused = it.isFocused }
          .testTag("tournament_seat_${index}_name"),
      )
      if (isFocused) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.5.dp)
            .background(GoldAccent),
        )
      }
    }

    Box {
      Surface(
        modifier = Modifier
          .height(44.dp)
          .clip(RoundedCornerShape(22.dp))
          .clickable { showRoleMenu = true }
          .testTag("tournament_seat_${index}_role"),
        shape = RoundedCornerShape(22.dp),
        color = if (!participant.isBot) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
        border = BorderStroke(
          width = 1.dp,
          color = if (!participant.isBot) GoldAccent.copy(alpha = 0.7f) else ArenaOutline,
        ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          Icon(
            imageVector = if (!participant.isBot) Icons.Rounded.Person else Icons.Rounded.SmartToy,
            contentDescription = null,
            tint = if (!participant.isBot) GoldAccent else ArenaTextSecondary,
            modifier = Modifier.size(14.dp),
          )
          Text(
            text = if (!participant.isBot) "Human" else "Bot • ${participant.difficulty.label}",
            style = MaterialTheme.typography.labelSmall,
            color = if (!participant.isBot) GoldAccent else ArenaTextPrimary,
          )
        }
      }
      DropdownMenu(
        expanded = showRoleMenu,
        onDismissRequest = { showRoleMenu = false },
        containerColor = ArenaSurfaceElevated,
      ) {
        DropdownMenuItem(
          text = { Text("Human", color = ArenaTextPrimary) },
          leadingIcon = { Icon(Icons.Rounded.Person, contentDescription = null, tint = GoldAccent) },
          onClick = {
            showRoleMenu = false
            onBotChanged(false)
          },
        )
        AiDifficulty.entries.forEach { diff ->
          DropdownMenuItem(
            text = { Text("Bot • ${diff.label}", color = ArenaTextPrimary) },
            leadingIcon = { Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = ArenaTextSecondary) },
            onClick = {
              showRoleMenu = false
              onBotChanged(true)
              onDifficultyChanged(diff)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun TournamentBracketContent(
  state: TournamentState,
  isSimulatingMatch: Boolean,
  hasReplay: Boolean,
  onPlayMatch: (String) -> Unit,
  onSimulateMatch: (String) -> Unit,
  onResetTournament: () -> Unit,
  onOpenReplay: () -> Unit,
) {
  val champion = state.champion
  val nextMatch = state.nextPlayableMatch

  if (champion != null) {
    val champPal = champion.preferredColor.palette()
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("tournament_champion_card"),
      shape = RoundedCornerShape(24.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(2.dp, GoldAccent),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(18.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(champPal.primary)
            .border(2.5.dp, GoldAccent, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(
            imageVector = Icons.Rounded.EmojiEvents,
            contentDescription = "Tournament champion",
            tint = GoldAccent,
            modifier = Modifier.size(34.dp),
          )
        }
        Text(
          text = "CHAMPION CROWNED",
          style = MaterialTheme.typography.labelSmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${champion.name} (#${champion.seed})",
          style = MaterialTheme.typography.headlineSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        state.runnerUp?.let { second ->
          Text(
            text = "Runner-Up: ${second.name} (#${second.seed})",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          if (hasReplay) {
            OutlinedButton(
              onClick = onOpenReplay,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("tournament_watch_replay_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = GoldAccent,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.History, contentDescription = null, modifier = Modifier.size(18.dp))
              Spacer(modifier = Modifier.width(6.dp))
              Text(text = "Final Replay", style = MaterialTheme.typography.labelLarge)
            }
          }
          Button(
            onClick = onResetTournament,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("tournament_new_cup_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Text(text = "New Cup", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  } else if (nextMatch != null) {
    val pA = nextMatch.playerA
    val pB = nextMatch.playerB
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("tournament_next_match_card"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurfaceElevated),
      border = BorderStroke(1.5.dp, GoldAccent),
    ) {
      Column(
        modifier = Modifier
          .fillMaxWidth()
          .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.SpaceBetween,
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Text(
            text = "UP NEXT • ${nextMatch.roundLabel.uppercase()}",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
          Text(
            text = if (nextMatch.isBotVsBot) "AI vs AI" else "Knockout Duel",
            style = MaterialTheme.typography.labelSmall,
            color = MintSuccess,
          )
        }

        if (pA != null && pB != null) {
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
          ) {
            ContenderPill(participant = pA, modifier = Modifier.weight(1f))
            Text(
              text = "VS",
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
              modifier = Modifier.padding(horizontal = 8.dp),
            )
            ContenderPill(participant = pB, modifier = Modifier.weight(1f))
          }
        }

        Row(
          modifier = Modifier.fillMaxWidth(),
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          Button(
            onClick = { onPlayMatch(nextMatch.matchId) },
            enabled = !isSimulatingMatch,
            modifier = Modifier
              .weight(1f)
              .height(48.dp)
              .testTag("tournament_play_next_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = if (nextMatch.isBotVsBot) "Watch Live" else "Play Match",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          if (nextMatch.isBotVsBot) {
            OutlinedButton(
              onClick = { onSimulateMatch(nextMatch.matchId) },
              enabled = !isSimulatingMatch,
              modifier = Modifier
                .weight(1f)
                .height(48.dp)
                .testTag("tournament_sim_next_button"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, MintSuccess.copy(alpha = 0.7f)),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurface,
                contentColor = MintSuccess,
              ),
            ) {
              if (isSimulatingMatch) {
                CircularProgressIndicator(
                  modifier = Modifier.size(16.dp),
                  strokeWidth = 2.dp,
                  color = MintSuccess,
                )
              } else {
                Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null, modifier = Modifier.size(18.dp))
                Spacer(modifier = Modifier.width(4.dp))
                Text(text = "Fast Sim", style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
              }
            }
          }
        }
      }
    }
  }

  // Visual Knockout Bracket Tree
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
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
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = "Knockout Bracket",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
        )
        if (hasReplay) {
          OutlinedButton(
            onClick = onOpenReplay,
            modifier = Modifier.height(36.dp),
            shape = RoundedCornerShape(10.dp),
            border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
          ) {
            Icon(Icons.Rounded.History, contentDescription = null, tint = GoldAccent, modifier = Modifier.size(14.dp))
            Spacer(Modifier.width(4.dp))
            Text("Last Replay", style = MaterialTheme.typography.labelSmall, color = GoldAccent)
          }
        }
      }

      val cardHeight = 96.dp
      val baseGap = 12.dp

      Row(
        modifier = Modifier
          .fillMaxWidth()
          .horizontalScroll(rememberScrollState()),
        verticalAlignment = Alignment.Top,
      ) {
        state.rounds.forEachIndexed { rIdx, nodes ->
          val slotHeightMultiplier = 1 shl rIdx
          val slotHeight: Dp = cardHeight * slotHeightMultiplier + baseGap * (slotHeightMultiplier - 1)

          Column(
            modifier = Modifier.width(196.dp),
            verticalArrangement = Arrangement.spacedBy(baseGap),
          ) {
            Text(
              text = TournamentEngine.roundTitle(rIdx, state.totalRounds),
              style = MaterialTheme.typography.labelMedium,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )

            nodes.forEach { node ->
              Box(
                modifier = Modifier
                  .fillMaxWidth()
                  .height(slotHeight),
                contentAlignment = Alignment.Center,
              ) {
                BracketMatchNodeCard(
                  node = node,
                  isUpNext = nextMatch?.matchId == node.matchId,
                  cardHeight = cardHeight,
                  onTapPlay = {
                    if (node.isReadyToPlay && !isSimulatingMatch) {
                      onPlayMatch(node.matchId)
                    }
                  },
                )
              }
            }
          }

          if (rIdx < state.rounds.lastIndex) {
            val leftSlotHeight = cardHeight * slotHeightMultiplier + baseGap * (slotHeightMultiplier - 1)
            val totalHeight = leftSlotHeight * nodes.size + baseGap * (nodes.size - 1)
            BracketConnectorColumn(
              leftNodeCount = nodes.size,
              leftSlotHeight = leftSlotHeight,
              baseGap = baseGap,
              totalHeight = totalHeight,
              topHeaderOffset = 28.dp,
            )
          }
        }
      }
    }
  }
}

@Composable
private fun BracketConnectorColumn(
  leftNodeCount: Int,
  leftSlotHeight: Dp,
  baseGap: Dp,
  totalHeight: Dp,
  topHeaderOffset: Dp,
) {
  Column(modifier = Modifier.width(24.dp)) {
    Spacer(modifier = Modifier.height(topHeaderOffset))
    Canvas(
      modifier = Modifier
        .width(24.dp)
        .height(totalHeight),
    ) {
      val strokePx = 2.dp.toPx()
      val slotPx = leftSlotHeight.toPx()
      val gapPx = baseGap.toPx()
      val lineColor = ArenaOutline.copy(alpha = 0.85f)
      for (pairIdx in 0 until (leftNodeCount / 2)) {
        val topIdx = pairIdx * 2
        val botIdx = topIdx + 1
        val yTop = topIdx * (slotPx + gapPx) + slotPx / 2f
        val yBot = botIdx * (slotPx + gapPx) + slotPx / 2f
        val yMid = (yTop + yBot) / 2f
        val midX = size.width / 2f
        drawLine(lineColor, Offset(0f, yTop), Offset(midX, yTop), strokeWidth = strokePx)
        drawLine(lineColor, Offset(0f, yBot), Offset(midX, yBot), strokeWidth = strokePx)
        drawLine(lineColor, Offset(midX, yTop), Offset(midX, yBot), strokeWidth = strokePx)
        drawLine(lineColor, Offset(midX, yMid), Offset(size.width, yMid), strokeWidth = strokePx)
      }
    }
  }
}

@Composable
private fun BracketMatchNodeCard(
  node: TournamentMatchNode,
  isUpNext: Boolean,
  cardHeight: Dp,
  onTapPlay: () -> Unit,
) {
  val borderColor = when {
    node.isCompleted && !node.isBye -> MintSuccess.copy(alpha = 0.65f)
    isUpNext -> GoldAccent
    else -> ArenaOutline
  }
  Card(
    modifier = Modifier
      .fillMaxWidth()
      .height(cardHeight)
      .clip(RoundedCornerShape(14.dp))
      .clickable(enabled = node.isReadyToPlay, onClick = onTapPlay)
      .testTag("bracket_node_${node.matchId}"),
    shape = RoundedCornerShape(14.dp),
    colors = CardDefaults.cardColors(
      containerColor = if (isUpNext) ArenaSurfaceElevated else ArenaSurface,
    ),
    border = BorderStroke(if (isUpNext) 1.8.dp else 1.dp, borderColor),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 10.dp, vertical = 8.dp),
      verticalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        modifier = Modifier.fillMaxWidth(),
        horizontalArrangement = Arrangement.SpaceBetween,
        verticalAlignment = Alignment.CenterVertically,
      ) {
        Text(
          text = node.roundLabel,
          style = MaterialTheme.typography.labelSmall,
          color = if (isUpNext) GoldAccent else ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = when {
            node.isBye -> "BYE"
            node.isCompleted && node.wasSimulated -> "SIM"
            node.isCompleted -> "DONE"
            isUpNext -> "NEXT"
            else -> "WAIT"
          },
          style = MaterialTheme.typography.labelSmall,
          color = when {
            node.isCompleted -> MintSuccess
            isUpNext -> GoldAccent
            else -> ArenaTextSecondary
          },
          fontWeight = FontWeight.Bold,
        )
      }

      BracketParticipantLine(
        participant = node.playerA,
        isWinner = node.winner != null && node.winner.id == node.playerA?.id,
        emptyText = if (node.isBye) "—" else "TBD",
      )
      BracketParticipantLine(
        participant = node.playerB,
        isWinner = node.winner != null && node.winner.id == node.playerB?.id,
        emptyText = if (node.isBye) "BYE Advance" else "TBD",
      )
    }
  }
}

@Composable
private fun BracketParticipantLine(
  participant: TournamentParticipant?,
  isWinner: Boolean,
  emptyText: String,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    val dotColor = participant?.preferredColor?.palette()?.primary ?: ArenaOutline
    Box(
      modifier = Modifier
        .size(9.dp)
        .clip(CircleShape)
        .background(dotColor),
    )
    Text(
      text = participant?.let { "#${it.seed} ${it.name}" } ?: emptyText,
      style = MaterialTheme.typography.labelMedium,
      color = when {
        isWinner -> GoldAccent
        participant != null -> ArenaTextPrimary
        else -> ArenaTextSecondary
      },
      fontWeight = if (isWinner) FontWeight.Bold else FontWeight.Medium,
      maxLines = 1,
      overflow = TextOverflow.Ellipsis,
      modifier = Modifier.weight(1f),
    )
    if (isWinner) {
      Icon(
        imageVector = Icons.Rounded.Check,
        contentDescription = "Winner",
        tint = MintSuccess,
        modifier = Modifier.size(14.dp),
      )
    }
  }
}

@Composable
private fun ContenderPill(
  participant: TournamentParticipant,
  modifier: Modifier = Modifier,
) {
  val pal = participant.preferredColor.palette()
  Surface(
    modifier = modifier,
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurface,
    border = BorderStroke(1.dp, pal.primary.copy(alpha = 0.65f)),
  ) {
    Row(
      modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      Box(
        modifier = Modifier
          .size(12.dp)
          .clip(CircleShape)
          .background(pal.primary)
          .border(1.dp, Color.White, CircleShape),
      )
      Text(
        text = "#${participant.seed} ${participant.name}",
        style = MaterialTheme.typography.labelMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
        maxLines = 1,
        overflow = TextOverflow.Ellipsis,
      )
    }
  }
}

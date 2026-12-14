package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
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
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.ChevronRight
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.Palette
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Tune
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.SolidColor
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.LudoStats
import com.example.game.AiDifficulty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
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
fun OfflineSetupScreen(
  config: MatchConfig,
  stats: LudoStats = LudoStats(),
  economyMessage: String? = null,
  onBack: () -> Unit,
  onPlayerCountSelected: (Int) -> Unit,
  onTokensPerPlayerSelected: (Int) -> Unit,
  onSeatIsBotChanged: (Int, Boolean) -> Unit,
  onSeatDifficultyChanged: (Int, AiDifficulty) -> Unit,
  onSeatNameChanged: (Int, String) -> Unit,
  onSeatColorSelected: (Int, PlayerColor) -> Unit,
  onSelectClassicPreset: () -> Unit,
  onOpenCustomRules: () -> Unit,
  onOpenTournament: () -> Unit = {},
  onOpenProfileCustomization: () -> Unit = {},
  onOpenTokenCustomization: (() -> Unit)? = null,
  onSelectOrPurchaseBoardTheme: ((String, Int, com.example.data.ShopCategory) -> Unit)? = null,
  onStartGame: () -> Unit,
) {
  BackHandler(onBack = onBack)
  var showBoardThemeMenu by remember { mutableStateOf(false) }

  Scaffold(
    containerColor = Color.Transparent,
    contentWindowInsets = WindowInsets.safeDrawing,
    bottomBar = {
      Surface(
        color = ArenaSurface.copy(alpha = 0.94f),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .windowInsetsPadding(WindowInsets.navigationBars)
            .padding(horizontal = 20.dp, vertical = 12.dp),
          contentAlignment = Alignment.Center,
        ) {
          Button(
            onClick = onStartGame,
            modifier = Modifier
              .fillMaxWidth()
              .widthIn(max = 560.dp)
              .height(58.dp)
              .testTag("start_game_button"),
            shape = RoundedCornerShape(18.dp),
            colors = ButtonDefaults.buttonColors(
              containerColor = GoldAccent,
              contentColor = Color(0xFF231900),
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.PlayArrow,
              contentDescription = null,
              modifier = Modifier.size(28.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Start Game",
              style = MaterialTheme.typography.titleLarge,
            )
          }
        }
      }
    },
  ) { innerPadding ->
    LudoColorfulBackground(
      boardThemeId = stats.equippedBoardTheme,
      contentModifier = Modifier.padding(innerPadding),
    ) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .verticalScroll(rememberScrollState())
          .padding(horizontal = 18.dp, vertical = 12.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
      ) {
        Column(
          modifier = Modifier.widthIn(max = 560.dp),
          verticalArrangement = Arrangement.spacedBy(14.dp),
        ) {
          // Top Bar
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(12.dp),
          ) {
            IconButton(
              onClick = onBack,
              modifier = Modifier
                .size(48.dp)
                .testTag("offline_back_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Icon(
                imageVector = Icons.AutoMirrored.Rounded.ArrowBack,
                contentDescription = "Back to main menu",
              )
            }
            Text(
              text = "Match Setup",
              style = MaterialTheme.typography.headlineMedium,
              color = ArenaTextPrimary,
            )
          }

          // Visible Offline Career Stats Strip
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("offline_stats_banner"),
            shape = RoundedCornerShape(18.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 14.dp, vertical = 10.dp),
              horizontalArrangement = Arrangement.SpaceBetween,
              verticalAlignment = Alignment.CenterVertically,
            ) {
              OfflineMiniStat("Played", "${stats.gamesPlayed}")
              OfflineMiniStat("Wins", "${stats.gamesWon}", highlight = true)
              OfflineMiniStat("vs AI", "${stats.vsAiWinRatePercent}%")
              OfflineMiniStat("Streak", "${stats.bestWinStreak}", highlight = true)
            }
          }

          PlayerLoadoutBannerCard(
            stats = stats,
            displayNameOverride = config.seats.firstOrNull()?.takeIf { !it.isBot }?.name,
            onClick = onOpenProfileCustomization,
            modifier = Modifier.testTag("offline_customize_profile_button"),
          )

          OutlinedButton(
            onClick = onOpenTournament,
            modifier = Modifier
              .fillMaxWidth()
              .height(52.dp)
              .testTag("offline_local_tournament_button"),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.8f)),
            colors = ButtonDefaults.outlinedButtonColors(
              containerColor = ArenaSurface,
              contentColor = GoldAccent,
            ),
          ) {
            Icon(
              imageVector = Icons.Rounded.EmojiEvents,
              contentDescription = "Local Tournament",
              modifier = Modifier.size(20.dp),
            )
            Spacer(modifier = Modifier.width(8.dp))
            Text(
              text = "Open Local Tournament (4P–8P Bracket)",
              style = MaterialTheme.typography.labelLarge,
              fontWeight = FontWeight.Bold,
            )
          }

          if (onOpenTokenCustomization != null || onSelectOrPurchaseBoardTheme != null) {
            Row(
              modifier = Modifier.fillMaxWidth(),
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              if (onSelectOrPurchaseBoardTheme != null) {
                OutlinedButton(
                  onClick = { showBoardThemeMenu = true },
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("offline_board_theme_menu_button"),
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
                  colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ArenaSurface,
                    contentColor = GoldAccent,
                  ),
                ) {
                  Icon(imageVector = Icons.Rounded.Palette, contentDescription = null, modifier = Modifier.size(18.dp))
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Theme: ${boardSkinTitle(stats.equippedBoardTheme)}",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
              if (onOpenTokenCustomization != null) {
                OutlinedButton(
                  onClick = onOpenTokenCustomization,
                  modifier = Modifier
                    .weight(1f)
                    .height(48.dp)
                    .testTag("offline_open_token_board_button"),
                  shape = RoundedCornerShape(16.dp),
                  border = BorderStroke(1.dp, ArenaOutline),
                  colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ArenaSurface,
                    contentColor = ArenaTextPrimary,
                  ),
                ) {
                  Text(
                    text = "Tokens & Dice",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                }
              }
            }
          }

          // Card 1: Players (count pills + clean inline rows)
          val showTeamBadges = config.rules.teamMode && LudoRules.isTeamModeSupported(config.playerCount)
          val availableColors = PlayerColor.availableForPlayerCount(config.playerCount)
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
              Text(
                text = "Players",
                style = MaterialTheme.typography.titleMedium,
                color = ArenaTextPrimary,
              )
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(2, 3, 4).forEach { count ->
                  val selected = config.playerCount == count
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
                      .clickable { onPlayerCountSelected(count) }
                      .semantics { contentDescription = "$count Players" }
                      .testTag("player_count_$count"),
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

              // Clean seat rows without heavy borders
              Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
                config.seats.take(config.playerCount).forEach { seat ->
                  SimpleSeatRow(
                    seat = seat,
                    availableColors = availableColors,
                    teamLabel = if (showTeamBadges) "T${(seat.seatIndex % 2) + 1}" else null,
                    onIsBotChanged = { isBot -> onSeatIsBotChanged(seat.seatIndex, isBot) },
                    onDifficultyChanged = { diff -> onSeatDifficultyChanged(seat.seatIndex, diff) },
                    onNameChanged = { name -> onSeatNameChanged(seat.seatIndex, name) },
                    onColorSelected = { color -> onSeatColorSelected(seat.seatIndex, color) },
                  )
                }
              }

              HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

              // Quick Tokens per Player selector (1, 2, 3, or 4 pawns)
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically,
              ) {
                Text(
                  text = "Tokens per Player",
                  style = MaterialTheme.typography.titleSmall,
                  color = ArenaTextPrimary,
                )
                Text(
                  text = if (config.rules.tokensPerPlayer == 1) "Quick 1 Pawn" else "${config.rules.tokensPerPlayer} Pawns",
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldAccent,
                )
              }
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp),
              ) {
                listOf(1, 2, 3, 4).forEach { tokenCount ->
                  val selected = config.rules.tokensPerPlayer == tokenCount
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
                      .clickable { onTokensPerPlayerSelected(tokenCount) }
                      .semantics { contentDescription = "$tokenCount Tokens per player" }
                      .testTag("token_count_$tokenCount"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = if (tokenCount == 1) "1 (Easy)" else "$tokenCount",
                      style = MaterialTheme.typography.titleSmall,
                      fontWeight = FontWeight.Bold,
                      color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                    )
                  }
                }
              }
            }
          }

          // Card 2: Compact Rules Bar (Classic / Custom toggle + concise 1-line summary)
          val isClassic = config.rules.isClassicPreset
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .clip(RoundedCornerShape(22.dp))
              .clickable { onOpenCustomRules() }
              .testTag("active_rules_summary_card"),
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
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Row(
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Tune,
                    contentDescription = null,
                    tint = GoldAccent,
                    modifier = Modifier.size(20.dp),
                  )
                  Text(
                    text = "Rules",
                    style = MaterialTheme.typography.titleMedium,
                    color = ArenaTextPrimary,
                  )
                }

                // Compact Classic | Custom segmented pill
                Row(
                  modifier = Modifier
                    .clip(RoundedCornerShape(12.dp))
                    .background(ArenaSurfaceElevated)
                    .border(1.dp, ArenaOutline, RoundedCornerShape(12.dp))
                    .padding(3.dp),
                  horizontalArrangement = Arrangement.spacedBy(2.dp),
                ) {
                  Box(
                    modifier = Modifier
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (isClassic) MintSuccess.copy(alpha = 0.22f) else Color.Transparent)
                      .clickable { onSelectClassicPreset() }
                      .padding(horizontal = 14.dp)
                      .testTag("preset_classic"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Classic",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (isClassic) MintSuccess else ArenaTextSecondary,
                    )
                  }
                  Box(
                    modifier = Modifier
                      .height(48.dp)
                      .clip(RoundedCornerShape(10.dp))
                      .background(if (!isClassic) GoldAccent.copy(alpha = 0.22f) else Color.Transparent)
                      .clickable { onOpenCustomRules() }
                      .padding(horizontal = 14.dp)
                      .testTag("preset_custom"),
                    contentAlignment = Alignment.Center,
                  ) {
                    Text(
                      text = "Custom",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (!isClassic) GoldAccent else ArenaTextSecondary,
                    )
                  }
                }
              }

              // Clean single-line rule summary + arrow to customize
              Row(
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("edit_rules_button"),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                val summaryLine = remember(config.rules, config.playerCount) {
                  if (config.rules.isClassicPreset) {
                    "Classic Board • 4 tokens • 1 die • 6 to start • Safe stars"
                  } else {
                    config.rules.summaryTags(config.playerCount).take(4).joinToString(" • ")
                  }
                }
                Text(
                  text = summaryLine,
                  style = MaterialTheme.typography.bodySmall,
                  color = ArenaTextSecondary,
                  maxLines = 1,
                  overflow = TextOverflow.Ellipsis,
                  modifier = Modifier.weight(1f),
                )
                Spacer(modifier = Modifier.width(6.dp))
                Icon(
                  imageVector = Icons.Rounded.ChevronRight,
                  contentDescription = "Customize rules",
                  tint = ArenaTextSecondary,
                  modifier = Modifier.size(18.dp),
                )
              }
            }
          }
        }
      }
    }

    if (onSelectOrPurchaseBoardTheme != null) {
      BoardThemeSelectorDialog(
        visible = showBoardThemeMenu,
        stats = stats,
        economyMessage = economyMessage,
        onSelectOrPurchaseBoardTheme = onSelectOrPurchaseBoardTheme,
        onOpenThemeStudio = onOpenTokenCustomization?.let { openStudio ->
          {
            showBoardThemeMenu = false
            openStudio()
          }
        },
        onDismiss = { showBoardThemeMenu = false },
      )
    }
  }
}

@Composable
private fun SimpleSeatRow(
  seat: SeatConfig,
  availableColors: List<PlayerColor>,
  teamLabel: String?,
  onIsBotChanged: (Boolean) -> Unit,
  onDifficultyChanged: (AiDifficulty) -> Unit,
  onNameChanged: (String) -> Unit,
  onColorSelected: (PlayerColor) -> Unit,
) {
  val pal = seat.color.palette()
  var showColorMenu by remember { mutableStateOf(false) }
  var showRoleMenu by remember { mutableStateOf(false) }
  var isNameFocused by remember { mutableStateOf(false) }

  Row(
    modifier = Modifier
      .fillMaxWidth()
      .height(52.dp)
      .testTag("seat_card_${seat.seatIndex}"),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.spacedBy(8.dp),
  ) {
    // 1. Tap circle to pick color (swaps if taken)
    Box {
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .clickable(
            role = Role.Button,
            onClick = { showColorMenu = true },
          )
          .semantics {
            contentDescription = "Change ${seat.color.displayName} color for Seat ${seat.seatIndex + 1}"
          }
          .testTag("seat_${seat.seatIndex}_color_picker"),
        contentAlignment = Alignment.Center,
      ) {
        Box(
          modifier = Modifier
            .size(30.dp)
            .clip(CircleShape)
            .background(pal.primary)
            .border(2.dp, Color.White, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          if (teamLabel != null) {
            Text(
              text = teamLabel,
              style = MaterialTheme.typography.labelSmall,
              color = pal.onPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      DropdownMenu(
        expanded = showColorMenu,
        onDismissRequest = { showColorMenu = false },
        containerColor = ArenaSurfaceElevated,
      ) {
        Column(
          modifier = Modifier.padding(horizontal = 8.dp, vertical = 4.dp),
          verticalArrangement = Arrangement.spacedBy(4.dp),
        ) {
          availableColors.chunked(2).forEach { rowColors ->
            Row(
              horizontalArrangement = Arrangement.spacedBy(6.dp),
            ) {
              rowColors.forEach { color ->
                val swatchPal = color.palette()
                val isCurrent = seat.color == color
                Surface(
                  modifier = Modifier
                    .width(126.dp)
                    .height(48.dp)
                    .clip(RoundedCornerShape(12.dp))
                    .clickable {
                      showColorMenu = false
                      onColorSelected(color)
                    }
                    .testTag("seat_${seat.seatIndex}_color_${color.name.lowercase()}"),
                  shape = RoundedCornerShape(12.dp),
                  color = if (isCurrent) swatchPal.primary.copy(alpha = 0.22f) else ArenaSurface,
                  border = BorderStroke(
                    width = if (isCurrent) 1.5.dp else 1.dp,
                    color = if (isCurrent) GoldAccent else ArenaOutline,
                  ),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(8.dp),
                  ) {
                    Box(
                      modifier = Modifier
                        .size(18.dp)
                        .clip(CircleShape)
                        .background(swatchPal.primary)
                        .border(1.dp, Color.White, CircleShape),
                    )
                    Text(
                      text = color.displayName,
                      color = ArenaTextPrimary,
                      style = MaterialTheme.typography.bodyMedium,
                      maxLines = 1,
                      modifier = Modifier.weight(1f),
                    )
                    if (isCurrent) {
                      Icon(
                        imageVector = Icons.Rounded.Check,
                        contentDescription = null,
                        tint = GoldAccent,
                        modifier = Modifier.size(16.dp),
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

    // 2. Clean borderless inline name (shows subtle underline only when focused)
    Column(
      modifier = Modifier
        .weight(1f)
        .padding(vertical = 4.dp),
      verticalArrangement = Arrangement.Center,
    ) {
      BasicTextField(
        value = seat.name,
        onValueChange = onNameChanged,
        singleLine = true,
        textStyle = MaterialTheme.typography.bodyLarge.copy(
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
          .onFocusChanged { isNameFocused = it.isFocused }
          .testTag("seat_${seat.seatIndex}_name_input"),
        decorationBox = { innerTextField ->
          if (seat.name.isEmpty()) {
            Text(
              text = if (seat.isBot) seat.color.botName else "Player ${seat.seatIndex + 1}",
              style = MaterialTheme.typography.bodyLarge,
              color = ArenaTextSecondary.copy(alpha = 0.55f),
            )
          }
          innerTextField()
        },
      )
      if (isNameFocused) {
        Spacer(modifier = Modifier.height(2.dp))
        Box(
          modifier = Modifier
            .fillMaxWidth()
            .height(1.5.dp)
            .background(GoldAccent),
        )
      }
    }

    // 3. Clean Role Pill (Human / Easy / Med / Hard)
    Box {
      val roleLabel = if (!seat.isBot) "Human" else "Bot • ${seat.difficulty.label}"
      Surface(
        modifier = Modifier
          .height(48.dp)
          .clip(RoundedCornerShape(24.dp))
          .clickable { showRoleMenu = true }
          .testTag("seat_${seat.seatIndex}_role_picker"),
        shape = RoundedCornerShape(24.dp),
        color = if (!seat.isBot) GoldAccent.copy(alpha = 0.16f) else ArenaSurfaceElevated,
        border = BorderStroke(
          width = 1.dp,
          color = if (!seat.isBot) GoldAccent.copy(alpha = 0.7f) else ArenaOutline,
        ),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(5.dp),
        ) {
          Icon(
            imageVector = if (!seat.isBot) Icons.Rounded.Person else Icons.Rounded.SmartToy,
            contentDescription = null,
            tint = if (!seat.isBot) GoldAccent else ArenaTextSecondary,
            modifier = Modifier.size(15.dp),
          )
          Text(
            text = roleLabel,
            style = MaterialTheme.typography.labelMedium,
            color = if (!seat.isBot) GoldAccent else ArenaTextPrimary,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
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
            onIsBotChanged(false)
          },
        )
        AiDifficulty.entries.forEach { diff ->
          DropdownMenuItem(
            text = { Text("Bot • ${diff.label}", color = ArenaTextPrimary) },
            leadingIcon = { Icon(Icons.Rounded.SmartToy, contentDescription = null, tint = ArenaTextSecondary) },
            onClick = {
              showRoleMenu = false
              onIsBotChanged(true)
              onDifficultyChanged(diff)
            },
          )
        }
      }
    }
  }
}

@Composable
private fun OfflineMiniStat(
  label: String,
  value: String,
  highlight: Boolean = false,
) {
  Column(horizontalAlignment = Alignment.CenterHorizontally) {
    Text(
      text = value,
      style = MaterialTheme.typography.titleMedium,
      color = if (highlight) GoldAccent else ArenaTextPrimary,
      fontWeight = FontWeight.Bold,
    )
    Text(
      text = label,
      style = MaterialTheme.typography.labelSmall,
      color = ArenaTextSecondary,
    )
  }
}

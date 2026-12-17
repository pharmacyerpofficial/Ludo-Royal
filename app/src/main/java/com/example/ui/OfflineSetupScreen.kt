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
import androidx.compose.material.icons.rounded.Add
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.KeyboardArrowDown
import androidx.compose.material.icons.rounded.Person
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.SportsEsports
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
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.onFocusChanged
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
import com.example.data.AdPlacementConfig
import com.example.data.LudoStats
import com.example.game.AiDifficulty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.palette

@Composable
fun OfflineSetupScreen(
  config: MatchConfig,
  stats: LudoStats = LudoStats(),
  adConfig: AdPlacementConfig = AdPlacementConfig(),
  onBack: () -> Unit,
  onPlayerCountSelected: (Int) -> Unit,
  onTokensPerPlayerSelected: (Int) -> Unit,
  onSeatIsBotChanged: (Int, Boolean) -> Unit,
  onSeatDifficultyChanged: (Int, AiDifficulty) -> Unit,
  onSeatNameChanged: (Int, String) -> Unit,
  onSeatColorSelected: (Int, PlayerColor) -> Unit,
  onOpenCustomRules: () -> Unit,
  onOpenTournament: () -> Unit = {},
  onStartGame: () -> Unit,
) {
  BackHandler(onBack = onBack)

  // Always begin cleanly showing 1 player + "+ Add Player" button (tapping Start adds Bot opponent automatically).
  var visiblePlayers by rememberSaveable { mutableIntStateOf(1) }
  var showModeDropdown by remember { mutableStateOf(false) }
  var showTokensMenu by remember { mutableStateOf(false) }

  val effectiveColorCount = visiblePlayers.coerceIn(2, 4)
  val showTeamBadges = config.rules.teamMode && LudoRules.isTeamModeSupported(effectiveColorCount)
  val availableColors = PlayerColor.availableForPlayerCount(effectiveColorCount)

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
            onClick = {
              onPlayerCountSelected(visiblePlayers.coerceIn(2, 4))
              onStartGame()
            },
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
              text = if (visiblePlayers == 1) "Start 1v1 vs Bot" else "Start Game ($visiblePlayers Players)",
              style = MaterialTheme.typography.titleLarge,
              fontWeight = FontWeight.Bold,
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
          // Top Bar: Back (left) | Fixed "Offline ▾" mode picker (center) | Rules button (top right)
          Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween,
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

            // Fixed top button showing "Offline" — clicking lets user choose Offline or Tournament
            Box {
              Surface(
                modifier = Modifier
                  .heightIn(min = 48.dp)
                  .clip(RoundedCornerShape(16.dp))
                  .clickable { showModeDropdown = true }
                  .testTag("offline_mode_selector_button"),
                shape = RoundedCornerShape(16.dp),
                color = GoldAccent,
                border = BorderStroke(1.dp, Color(0xFF231900).copy(alpha = 0.2f)),
              ) {
                Row(
                  modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
                  verticalAlignment = Alignment.CenterVertically,
                  horizontalArrangement = Arrangement.spacedBy(6.dp),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.SportsEsports,
                    contentDescription = null,
                    tint = Color(0xFF231900),
                    modifier = Modifier.size(18.dp),
                  )
                  Text(
                    text = "Offline",
                    style = MaterialTheme.typography.titleMedium,
                    color = Color(0xFF231900),
                    fontWeight = FontWeight.ExtraBold,
                  )
                  Icon(
                    imageVector = Icons.Rounded.KeyboardArrowDown,
                    contentDescription = "Choose offline or tournament mode",
                    tint = Color(0xFF231900),
                    modifier = Modifier.size(20.dp),
                  )
                }
              }

              DropdownMenu(
                expanded = showModeDropdown,
                onDismissRequest = { showModeDropdown = false },
                containerColor = ArenaSurfaceElevated,
              ) {
                DropdownMenuItem(
                  text = {
                    Text(
                      text = "Offline Match",
                      color = GoldAccent,
                      fontWeight = FontWeight.Bold,
                    )
                  },
                  leadingIcon = {
                    Icon(Icons.Rounded.SportsEsports, contentDescription = null, tint = GoldAccent)
                  },
                  trailingIcon = {
                    Icon(Icons.Rounded.Check, contentDescription = null, tint = GoldAccent)
                  },
                  onClick = { showModeDropdown = false },
                  modifier = Modifier.testTag("mode_option_offline"),
                )
                DropdownMenuItem(
                  text = {
                    Text(
                      text = "Tournament",
                      color = ArenaTextPrimary,
                      fontWeight = FontWeight.SemiBold,
                    )
                  },
                  leadingIcon = {
                    Icon(Icons.Rounded.EmojiEvents, contentDescription = null, tint = GoldAccent)
                  },
                  onClick = {
                    showModeDropdown = false
                    onOpenTournament()
                  },
                  modifier = Modifier.testTag("mode_option_tournament"),
                )
              }
            }

            // Rules button at Top Right
            Surface(
              modifier = Modifier
                .heightIn(min = 48.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable { onOpenCustomRules() }
                .testTag("offline_rules_top_button"),
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (config.rules.isClassicPreset) ArenaOutline else GoldAccent,
              ),
            ) {
              Row(
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.spacedBy(5.dp),
              ) {
                Icon(
                  imageVector = Icons.Rounded.Tune,
                  contentDescription = "Game rules",
                  tint = GoldAccent,
                  modifier = Modifier.size(18.dp),
                )
                Text(
                  text = "Rules",
                  style = MaterialTheme.typography.labelLarge,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }

          // Players Card: starts showing 1 player + "+ Add Player" button
          Card(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("offline_players_card"),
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
                  text = "Players",
                  style = MaterialTheme.typography.titleMedium,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = if (visiblePlayers == 1) "1 Added (Auto Bot 2)" else "$visiblePlayers / 4 Players",
                  style = MaterialTheme.typography.labelMedium,
                  color = GoldAccent,
                )
              }

              Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                config.seats.take(visiblePlayers).forEach { seat ->
                  SimpleSeatRow(
                    seat = seat,
                    availableColors = availableColors,
                    teamLabel = if (showTeamBadges) "T${(seat.seatIndex % 2) + 1}" else null,
                    canRemove = visiblePlayers > 1 && seat.seatIndex > 0,
                    onRemoveSeat = {
                      val nextCount = (visiblePlayers - 1).coerceAtLeast(1)
                      visiblePlayers = nextCount
                      onPlayerCountSelected(nextCount.coerceIn(2, 4))
                    },
                    onIsBotChanged = { isBot -> onSeatIsBotChanged(seat.seatIndex, isBot) },
                    onDifficultyChanged = { diff -> onSeatDifficultyChanged(seat.seatIndex, diff) },
                    onNameChanged = { name -> onSeatNameChanged(seat.seatIndex, name) },
                    onColorSelected = { color -> onSeatColorSelected(seat.seatIndex, color) },
                  )
                }
              }

              if (visiblePlayers < 4) {
                OutlinedButton(
                  onClick = {
                    val nextCount = (visiblePlayers + 1).coerceIn(2, 4)
                    visiblePlayers = nextCount
                    onPlayerCountSelected(nextCount)
                  },
                  modifier = Modifier
                    .fillMaxWidth()
                    .height(48.dp)
                    .testTag("offline_add_player_button"),
                  shape = RoundedCornerShape(14.dp),
                  border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                  colors = ButtonDefaults.outlinedButtonColors(
                    containerColor = ArenaSurfaceElevated,
                    contentColor = GoldAccent,
                  ),
                ) {
                  Icon(
                    imageVector = Icons.Rounded.Add,
                    contentDescription = "Add player",
                    modifier = Modifier.size(18.dp),
                  )
                  Spacer(modifier = Modifier.width(6.dp))
                  Text(
                    text = "Add Player (${visiblePlayers + 1}/4)",
                    style = MaterialTheme.typography.labelLarge,
                    fontWeight = FontWeight.Bold,
                  )
                }
              }

              HorizontalDivider(color = ArenaOutline.copy(alpha = 0.4f))

              // Tokens Button: clicking opens selector nav menu (1, 2, 3, or 4 tokens)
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

                Box {
                  OutlinedButton(
                    onClick = { showTokensMenu = true },
                    modifier = Modifier
                      .heightIn(min = 48.dp)
                      .testTag("offline_tokens_button"),
                    shape = RoundedCornerShape(14.dp),
                    border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
                    colors = ButtonDefaults.outlinedButtonColors(
                      containerColor = ArenaSurfaceElevated,
                      contentColor = GoldAccent,
                    ),
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Casino,
                      contentDescription = null,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "${config.rules.tokensPerPlayer} ${if (config.rules.tokensPerPlayer == 1) "Token" else "Tokens"}",
                      style = MaterialTheme.typography.labelLarge,
                      fontWeight = FontWeight.Bold,
                    )
                    Spacer(modifier = Modifier.width(4.dp))
                    Icon(
                      imageVector = Icons.Rounded.KeyboardArrowDown,
                      contentDescription = "Choose token count",
                      modifier = Modifier.size(18.dp),
                    )
                  }

                  DropdownMenu(
                    expanded = showTokensMenu,
                    onDismissRequest = { showTokensMenu = false },
                    containerColor = ArenaSurfaceElevated,
                  ) {
                    listOf(
                      1 to "1 Token (Quick)",
                      2 to "2 Tokens",
                      3 to "3 Tokens",
                      4 to "4 Tokens (Classic)",
                    ).forEach { (tokenCount, label) ->
                      val isSelected = config.rules.tokensPerPlayer == tokenCount
                      DropdownMenuItem(
                        text = {
                          Text(
                            text = label,
                            color = if (isSelected) GoldAccent else ArenaTextPrimary,
                            fontWeight = if (isSelected) FontWeight.Bold else FontWeight.Medium,
                          )
                        },
                        trailingIcon = if (isSelected) {
                          { Icon(Icons.Rounded.Check, contentDescription = null, tint = GoldAccent) }
                        } else {
                          null
                        },
                        onClick = {
                          showTokensMenu = false
                          onTokensPerPlayerSelected(tokenCount)
                        },
                        modifier = Modifier.testTag("token_count_$tokenCount"),
                      )
                    }
                  }
                }
              }
            }
          }

          AdBannerSection(
            placementLabel = "Match Setup",
            adUnitId = adConfig.bannerAdUnitId,
            visible = adConfig.adsEnabled && adConfig.offlineBannerEnabled,
            testTag = "offline_ad_banner",
          )
        }
      }
    }
  }
}

@Composable
private fun SimpleSeatRow(
  seat: SeatConfig,
  availableColors: List<PlayerColor>,
  teamLabel: String?,
  canRemove: Boolean,
  onRemoveSeat: () -> Unit,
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
    // 1. Tap circle to pick color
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

    // 2. Clean borderless inline name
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

    // 3. Clean Role Pill (Human / Bot)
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

    if (canRemove) {
      IconButton(
        onClick = onRemoveSeat,
        modifier = Modifier
          .size(48.dp)
          .testTag("offline_remove_player_${seat.seatIndex}"),
      ) {
        Icon(
          imageVector = Icons.Rounded.Close,
          contentDescription = "Remove player ${seat.seatIndex + 1}",
          tint = ArenaTextSecondary,
          modifier = Modifier.size(18.dp),
        )
      }
    }
  }
}

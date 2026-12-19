package com.example.ui

import androidx.activity.compose.BackHandler
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.slideInVertically
import androidx.compose.animation.slideOutVertically
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.LocalIndication
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.interaction.collectIsPressedAsState
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.Chat
import androidx.compose.material.icons.automirrored.rounded.HelpOutline
import androidx.compose.material.icons.automirrored.rounded.VolumeOff
import androidx.compose.material.icons.automirrored.rounded.VolumeUp
import androidx.compose.material.icons.rounded.Casino
import androidx.compose.material.icons.rounded.Pause
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material.icons.rounded.Timer
import androidx.compose.material.icons.rounded.WifiOff
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.IconButtonDefaults
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.minimumInteractiveComponentSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.data.AdPlacementConfig
import com.example.data.LudoStats
import com.example.data.OnlineMember
import com.example.data.QuickChatCatalog
import com.example.data.RoomChatEvent
import com.example.data.ShopCategory
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.TokenState
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin

@Composable
fun GameScreen(
  gameState: LudoGameUiState,
  isMuted: Boolean,
  boardThemeId: String = "board_classic",
  diceThemeId: String = "dice_ivory",
  tokenStyleId: String = "token_classic",
  stats: LudoStats = LudoStats(),
  adConfig: AdPlacementConfig = AdPlacementConfig(),
  rewardedAdReady: Boolean = false,
  isWatchingRewardedAd: Boolean = false,
  economyMessage: String? = null,
  hasLastReplay: Boolean = false,
  chatEvents: List<RoomChatEvent> = emptyList(),
  opponentGraceMap: Map<String, Long> = emptyMap(),
  roomMembers: List<OnlineMember> = emptyList(),
  localUid: String = "",
  isRematchLoading: Boolean = false,
  rematchRoomCode: String = "",
  onQuickRematch: (() -> Unit)? = null,
  onSendQuickChat: (String) -> Unit = {},
  onClaimDisconnectForfeit: (String) -> Unit = {},
  onWatchReplay: () -> Unit = {},
  onWatchWinMultiplierAd: () -> Unit = {},
  onWatchOfflineComebackAd: () -> Unit = {},
  onDismissOfflineComeback: () -> Unit = {},
  onSelectOrPurchaseBoardTheme: (String, Int, ShopCategory) -> Unit = { _, _, _ -> },
  onRollDice: () -> Unit,
  onSelectDie: (Int) -> Unit,
  onSkipMove: () -> Unit,
  onTokenTap: (Int) -> Unit,
  onPause: () -> Unit,
  onResume: () -> Unit,
  onRestart: () -> Unit,
  onExitToMenu: () -> Unit,
  onToggleMute: () -> Unit,
  onOpenRules: () -> Unit,
  onOfflineMatchCompleted: () -> Unit = {},
) {
  var showBoardThemesDialog by remember { mutableStateOf(false) }
  var showQuickChatDrawer by remember { mutableStateOf(false) }
  var visibleChatBubble by remember { mutableStateOf<RoomChatEvent?>(null) }
  val latestIncomingChat = chatEvents.lastOrNull()
  LaunchedEffect(latestIncomingChat?.id) {
    if (latestIncomingChat != null) {
      visibleChatBubble = latestIncomingChat
      kotlinx.coroutines.delay(3200L)
      if (visibleChatBubble?.id == latestIncomingChat.id) {
        visibleChatBubble = null
      }
    }
  }

  val activeOpponentGrace = opponentGraceMap.entries
    .firstOrNull { (uid, deadlineMs) -> uid != localUid && deadlineMs > 0L }
  var graceTickNowMs by remember { mutableLongStateOf(System.currentTimeMillis()) }
  LaunchedEffect(activeOpponentGrace?.key, activeOpponentGrace?.value) {
    if (activeOpponentGrace != null) {
      while (true) {
        graceTickNowMs = System.currentTimeMillis()
        if (graceTickNowMs >= activeOpponentGrace.value + 1000L) break
        kotlinx.coroutines.delay(1000L)
      }
    }
  }

  LaunchedEffect(gameState.phase) {
    if (gameState.phase == TurnPhase.GAME_OVER && !gameState.isRemoteMatch) {
      onOfflineMatchCompleted()
    }
  }

  BackHandler {
    when {
      showBoardThemesDialog -> showBoardThemesDialog = false
      gameState.phase == TurnPhase.GAME_OVER -> onExitToMenu()
      gameState.isPaused -> onResume()
      else -> onPause()
    }
  }

  val isTeamActive = gameState.config.rules.teamMode && LudoRules.isTeamModeSupported(gameState.players.size)
  val isHexBoard = gameState.players.size >= 5
  val (arenaTop, arenaBottom) = remember(boardThemeId) { boardThemeArenaColors(boardThemeId) }

  val activePlayer = gameState.currentPlayer
  val isHumanTurn = gameState.isLocalTurn
  val canRestartMatch = !gameState.isOnlineMatch && !gameState.isTournamentMatch &&
    !gameState.isOnlineTournamentMatch && !gameState.isBluetoothTournamentMatch &&
    (!gameState.isBluetoothMatch || gameState.localSeatColor == gameState.players.firstOrNull()?.color)
  val canHumanRoll = gameState.phase == TurnPhase.WAITING_FOR_ROLL && isHumanTurn
  val canHumanChoose = gameState.phase == TurnPhase.CHOOSING_TOKEN && isHumanTurn
  val displayDice = if ((canHumanChoose || gameState.phase == TurnPhase.ANIMATING_MOVE) && gameState.remainingDice.isNotEmpty()) {
    gameState.remainingDice
  } else {
    gameState.diceValues
  }
  val selectedDiceValueForPreview = if (canHumanChoose && displayDice.isNotEmpty()) {
    displayDice.getOrElse(gameState.selectedDieIndex) { displayDice.first() }
  } else {
    0
  }
  val kidTurnHint = when {
    canHumanRoll -> "Tap the glowing dice to roll!"
    canHumanChoose -> "Tap a glowing piece to move it!"
    else -> null
  }

  LudoColorfulBackground(
    boardThemeId = boardThemeId,
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    BoxWithConstraints(
      modifier = Modifier
        .fillMaxSize()
        .padding(horizontal = 12.dp, vertical = 8.dp),
    ) {
      val isWideLayout = maxWidth >= 720.dp || (maxWidth > maxHeight && maxWidth >= 600.dp)

      if (isWideLayout) {
        Row(
          modifier = Modifier.fillMaxSize(),
          horizontalArrangement = Arrangement.spacedBy(16.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          Box(
            modifier = Modifier
              .weight(1.15f)
              .fillMaxHeight(),
            contentAlignment = Alignment.Center,
          ) {
            LudoBoardCanvas(
              players = gameState.players,
              tokens = gameState.tokens,
              rules = gameState.config.rules,
              currentTurnColor = gameState.currentTurnColor,
              legalTokenIds = if (isHumanTurn) gameState.legalTokenIds else emptyList(),
              activeMovingTokens = gameState.activeMovingTokens,
              captureBurst = gameState.captureBurst,
              onTokenTap = onTokenTap,
              modifier = Modifier.fillMaxHeight(0.96f),
              boardThemeId = boardThemeId,
              tokenStyleId = tokenStyleId,
              selectedDiceValue = selectedDiceValueForPreview,
            )
          }

          Column(
            modifier = Modifier
              .weight(0.85f)
              .fillMaxHeight(),
            verticalArrangement = Arrangement.SpaceBetween,
          ) {
            GameTopBar(
              gameState = gameState,
              isMuted = isMuted,
              showQuickChatToggle = gameState.isOnlineMatch,
              onToggleQuickChat = { showQuickChatDrawer = !showQuickChatDrawer },
              onPause = onPause,
              onToggleMute = onToggleMute,
              onOpenRules = onOpenRules,
            )

            Column(
              modifier = Modifier
                .weight(1f, fill = false)
                .verticalScroll(rememberScrollState())
                .padding(vertical = 6.dp),
              verticalArrangement = Arrangement.spacedBy(8.dp),
            ) {
              gameState.players.chunked(2).forEach { rowPlayers ->
                Row(
                  modifier = Modifier.fillMaxWidth(),
                  horizontalArrangement = Arrangement.spacedBy(8.dp),
                ) {
                  rowPlayers.forEach { p ->
                    val memberUid = roomMembers.getOrNull(gameState.players.indexOf(p))?.uid
                    val strikes = if (gameState.isOnlineMatch && memberUid != null) {
                      gameState.missedTurnsByUid[memberUid] ?: 0
                    } else 0
                    val isAfkBot = gameState.isOnlineMatch && memberUid != null && memberUid in gameState.afkConvertedUids
                    PlayerHudCard(
                      player = p,
                      tokens = gameState.tokens[p.color].orEmpty(),
                      teamMode = isTeamActive,
                      compact = false,
                      isCurrentTurn = p.color == gameState.currentTurnColor,
                      captures = gameState.capturesByPlayer[p.color] ?: 0,
                      displayDice = displayDice,
                      diceCount = gameState.config.rules.diceCount,
                      isRolling = gameState.phase == TurnPhase.ROLLING,
                      canHumanRoll = canHumanRoll,
                      canHumanChoose = canHumanChoose,
                      selectedDieIndex = gameState.selectedDieIndex,
                      diceRollId = gameState.diceRollId,
                      sixCelebrationId = gameState.sixCelebrationId,
                      diceThemeId = diceThemeId,
                      diceBoxOnStart = false,
                      winChancePercent = gameState.winChancesByColor[p.color] ?: 0,
                      afkStrikes = strikes,
                      isAfkConverted = isAfkBot,
                      onRollDice = onRollDice,
                      onSelectDie = onSelectDie,
                      modifier = Modifier.weight(1f),
                    )
                  }
                  if (rowPlayers.size == 1) {
                    Spacer(modifier = Modifier.weight(1f))
                  }
                }
              }
            }

            if (kidTurnHint != null) {
              Surface(
                shape = RoundedCornerShape(14.dp),
                color = ArenaSurfaceElevated,
                border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.8f)),
                modifier = Modifier
                  .fillMaxWidth()
                  .testTag("game_turn_hint_pill"),
              ) {
                Text(
                  text = kidTurnHint,
                  style = MaterialTheme.typography.labelLarge,
                  color = GoldAccent,
                  fontWeight = FontWeight.Bold,
                  modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
                )
              }
            }

            if (canHumanChoose && (!gameState.config.rules.mustMoveIfAvailable || displayDice.size > 1)) {
              FloatingTurnChoiceBar(
                displayDice = displayDice,
                selectedDieIndex = gameState.selectedDieIndex,
                canSkip = !gameState.config.rules.mustMoveIfAvailable,
                onSelectDie = onSelectDie,
                onSkipMove = onSkipMove,
              )
            }
          }
        }
      } else {
        Column(
          modifier = Modifier
            .fillMaxSize()
            .widthIn(max = 560.dp)
            .align(Alignment.Center),
          verticalArrangement = Arrangement.SpaceBetween,
          horizontalAlignment = Alignment.CenterHorizontally,
        ) {
          GameTopBar(
            gameState = gameState,
            isMuted = isMuted,
            showQuickChatToggle = gameState.isOnlineMatch,
            onToggleQuickChat = { showQuickChatDrawer = !showQuickChatDrawer },
            onPause = onPause,
            onToggleMute = onToggleMute,
            onOpenRules = onOpenRules,
          )

          if (isHexBoard) {
            MultiPlayerHudRow(
              colors = listOf(PlayerColor.CYAN, PlayerColor.RED, PlayerColor.GREEN),
              gameState = gameState,
              roomMembers = roomMembers,
              teamMode = isTeamActive,
              displayDice = displayDice,
              canHumanRoll = canHumanRoll,
              canHumanChoose = canHumanChoose,
              diceThemeId = diceThemeId,
              onRollDice = onRollDice,
              onSelectDie = onSelectDie,
            )
          } else {
            TopBottomHudRow(
              leftSlot = 0,
              rightSlot = 1,
              gameState = gameState,
              roomMembers = roomMembers,
              teamMode = isTeamActive,
              displayDice = displayDice,
              canHumanRoll = canHumanRoll,
              canHumanChoose = canHumanChoose,
              diceThemeId = diceThemeId,
              onRollDice = onRollDice,
              onSelectDie = onSelectDie,
            )
          }

          Box(
            modifier = Modifier
              .weight(1f, fill = false)
              .padding(vertical = 6.dp),
            contentAlignment = Alignment.Center,
          ) {
            LudoBoardCanvas(
              players = gameState.players,
              tokens = gameState.tokens,
              rules = gameState.config.rules,
              currentTurnColor = gameState.currentTurnColor,
              legalTokenIds = if (isHumanTurn) gameState.legalTokenIds else emptyList(),
              activeMovingTokens = gameState.activeMovingTokens,
              captureBurst = gameState.captureBurst,
              onTokenTap = onTokenTap,
              modifier = Modifier.fillMaxWidth(),
              boardThemeId = boardThemeId,
              tokenStyleId = tokenStyleId,
              selectedDiceValue = selectedDiceValueForPreview,
            )
          }

          if (isHexBoard) {
            MultiPlayerHudRow(
              colors = listOf(PlayerColor.PURPLE, PlayerColor.BLUE, PlayerColor.YELLOW),
              gameState = gameState,
              roomMembers = roomMembers,
              teamMode = isTeamActive,
              displayDice = displayDice,
              canHumanRoll = canHumanRoll,
              canHumanChoose = canHumanChoose,
              diceThemeId = diceThemeId,
              onRollDice = onRollDice,
              onSelectDie = onSelectDie,
            )
          } else {
            TopBottomHudRow(
              leftSlot = 3,
              rightSlot = 2,
              gameState = gameState,
              roomMembers = roomMembers,
              teamMode = isTeamActive,
              displayDice = displayDice,
              canHumanRoll = canHumanRoll,
              canHumanChoose = canHumanChoose,
              diceThemeId = diceThemeId,
              onRollDice = onRollDice,
              onSelectDie = onSelectDie,
            )
          }

          if (kidTurnHint != null) {
            Surface(
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.8f)),
              modifier = Modifier
                .padding(top = 4.dp)
                .testTag("game_turn_hint_pill"),
            ) {
              Text(
                text = kidTurnHint,
                style = MaterialTheme.typography.labelMedium,
                color = GoldAccent,
                fontWeight = FontWeight.Bold,
                modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
              )
            }
          }

          if (canHumanChoose && (!gameState.config.rules.mustMoveIfAvailable || displayDice.size > 1)) {
            FloatingTurnChoiceBar(
              displayDice = displayDice,
              selectedDieIndex = gameState.selectedDieIndex,
              canSkip = !gameState.config.rules.mustMoveIfAvailable,
              onSelectDie = onSelectDie,
              onSkipMove = onSkipMove,
            )
          }
        }
      }
    }

    if (activeOpponentGrace != null && gameState.isOnlineMatch && gameState.phase != TurnPhase.GAME_OVER) {
      val targetUid = activeOpponentGrace.key
      val oppName = roomMembers.firstOrNull { it.uid == targetUid }?.name ?: "Opponent"
      val remainingSec = ((activeOpponentGrace.value - graceTickNowMs) / 1000L).coerceAtLeast(0L)
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurfaceElevated,
        shadowElevation = 8.dp,
        border = BorderStroke(1.dp, GoldAccent),
        modifier = Modifier
          .align(Alignment.TopCenter)
          .padding(top = 60.dp, start = 14.dp, end = 14.dp)
          .testTag("reconnect_grace_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.WifiOff,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = if (remainingSec > 0L) {
              "$oppName reconnecting… ${remainingSec}s grace"
            } else {
              "$oppName grace expired"
            },
            style = MaterialTheme.typography.labelMedium,
            color = ArenaTextPrimary,
            modifier = Modifier.weight(1f, fill = false),
          )
          if (remainingSec == 0L) {
            Button(
              onClick = { onClaimDisconnectForfeit(targetUid) },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("claim_disconnect_forfeit_button"),
              shape = RoundedCornerShape(12.dp),
              colors = ButtonDefaults.buttonColors(
                containerColor = GoldAccent,
                contentColor = Color(0xFF231900),
              ),
            ) {
              Text(text = "Claim Win", style = MaterialTheme.typography.labelMedium, fontWeight = FontWeight.Bold)
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = visibleChatBubble != null,
      enter = slideInVertically { -it / 2 } + fadeIn(),
      exit = fadeOut() + slideOutVertically { -it / 2 },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 104.dp, start = 16.dp, end = 16.dp),
    ) {
      val chat = visibleChatBubble
      if (chat != null) {
        val senderPal = chat.playerColor.palette()
        Surface(
          shape = RoundedCornerShape(20.dp),
          color = ArenaSurfaceElevated,
          shadowElevation = 10.dp,
          border = BorderStroke(1.5.dp, senderPal.primary),
          modifier = Modifier.testTag("floating_chat_bubble"),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 14.dp, vertical = 9.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(8.dp),
          ) {
            Box(
              modifier = Modifier
                .size(10.dp)
                .clip(CircleShape)
                .background(senderPal.primary),
            )
            Text(
              text = "${chat.senderName}: ${chat.emoji} ${chat.label}",
              style = MaterialTheme.typography.labelLarge,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }

    AnimatedVisibility(
      visible = showQuickChatDrawer && gameState.isOnlineMatch && gameState.phase != TurnPhase.GAME_OVER,
      enter = slideInVertically { it / 2 } + fadeIn(),
      exit = fadeOut() + slideOutVertically { it / 2 },
      modifier = Modifier
        .align(Alignment.BottomCenter)
        .padding(bottom = 12.dp, start = 12.dp, end = 12.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(20.dp),
        color = ArenaSurface.copy(alpha = 0.96f),
        shadowElevation = 12.dp,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.65f)),
        modifier = Modifier
          .fillMaxWidth()
          .testTag("quick_chat_bar"),
      ) {
        Row(
          modifier = Modifier
            .horizontalScroll(rememberScrollState())
            .padding(horizontal = 10.dp, vertical = 8.dp),
          horizontalArrangement = Arrangement.spacedBy(8.dp),
          verticalAlignment = Alignment.CenterVertically,
        ) {
          QuickChatCatalog.PRESETS.forEach { preset ->
            OutlinedButton(
              onClick = {
                onSendQuickChat(preset.id)
                showQuickChatDrawer = false
              },
              modifier = Modifier
                .heightIn(min = 48.dp)
                .testTag("quick_chat_preset_${preset.id}"),
              shape = RoundedCornerShape(14.dp),
              border = BorderStroke(1.dp, ArenaOutline),
              colors = ButtonDefaults.outlinedButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = ArenaTextPrimary,
              ),
            ) {
              Text(
                text = "${preset.emoji} ${preset.label}",
                style = MaterialTheme.typography.labelMedium,
                maxLines = 1,
              )
            }
          }
        }
      }
    }

    AnimatedVisibility(
      visible = gameState.liveBonusBanner != null,
      enter = slideInVertically { -it / 2 } + fadeIn(),
      exit = fadeOut() + slideOutVertically { -it / 2 },
      modifier = Modifier
        .align(Alignment.TopCenter)
        .padding(top = 64.dp, start = 16.dp, end = 16.dp),
    ) {
      Surface(
        shape = RoundedCornerShape(18.dp),
        color = ArenaSurfaceElevated,
        shadowElevation = 10.dp,
        border = BorderStroke(1.5.dp, GoldAccent),
        modifier = Modifier.testTag("live_bonus_banner"),
      ) {
        Row(
          modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = null,
            tint = GoldAccent,
            modifier = Modifier.size(18.dp),
          )
          Text(
            text = gameState.liveBonusBanner.orEmpty(),
            style = MaterialTheme.typography.labelLarge,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }

    if (gameState.isPaused) {
      PauseMenuOverlay(
        isMuted = isMuted,
        canRestart = canRestartMatch,
        isTournamentMatch = gameState.isTournamentMatch || gameState.isOnlineTournamentMatch || gameState.isBluetoothTournamentMatch,
        isOnlineTournamentMatch = gameState.isOnlineTournamentMatch,
        isBluetoothTournamentMatch = gameState.isBluetoothTournamentMatch,
        activeBoardThemeId = boardThemeId,
        onResume = onResume,
        onToggleMute = onToggleMute,
        onOpenBoardThemes = { showBoardThemesDialog = true },
        onOpenRules = onOpenRules,
        onRestart = onRestart,
        onExitToMenu = onExitToMenu,
      )
    }

    BoardThemeSelectorDialog(
      visible = showBoardThemesDialog,
      stats = stats,
      economyMessage = economyMessage,
      onSelectOrPurchaseBoardTheme = onSelectOrPurchaseBoardTheme,
      onDismiss = { showBoardThemesDialog = false },
    )

    val showOfflineComeback = gameState.showOfflineComebackOffer &&
      !gameState.isOnlineMatch &&
      !gameState.isBluetoothMatch &&
      !gameState.isTournamentMatch &&
      !gameState.isOnlineTournamentMatch &&
      !gameState.isBluetoothTournamentMatch &&
      adConfig.adsEnabled &&
      adConfig.offlineComebackEnabled &&
      rewardedAdReady &&
      !stats.isAdRestrictedAt()

    LudoModalDialog(
      visible = showOfflineComeback,
      onDismissRequest = onDismissOfflineComeback,
      title = {
        Text(
          text = "Comeback Bonus Roll",
          style = MaterialTheme.typography.headlineSmall,
        )
      },
      text = {
        Column(
          modifier = Modifier.testTag("offline_comeback_dialog"),
          verticalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "A Bot is leading this offline match! Watch an optional short video ad to claim a one-time Bonus Roll on your turn.",
            style = MaterialTheme.typography.bodyMedium,
            color = ArenaTextSecondary,
          )
          Text(
            text = "Note: Comeback ads are strictly limited to offline vs-Bot practice and are disabled in online or tournament games.",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
          )
        }
      },
      confirmButton = {
        Button(
          onClick = onWatchOfflineComebackAd,
          enabled = !isWatchingRewardedAd,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("offline_comeback_watch_button"),
          colors = ButtonDefaults.buttonColors(
            containerColor = GoldAccent,
            contentColor = Color(0xFF231900),
          ),
        ) {
          Text(
            text = if (isWatchingRewardedAd) "Loading Ad…" else "Watch Ad for Bonus Roll",
            fontWeight = FontWeight.Bold,
          )
        }
      },
      dismissButton = {
        TextButton(
          onClick = onDismissOfflineComeback,
          modifier = Modifier.testTag("offline_comeback_skip_button"),
        ) {
          Text(text = "No Thanks", color = ArenaTextPrimary)
        }
      },
    )

    if (gameState.phase == TurnPhase.GAME_OVER && gameState.winningColors.isNotEmpty()) {
      WinScreenOverlay(
        winningColors = gameState.winningColors,
        players = gameState.players,
        standings = gameState.standings,
        totalTurns = gameState.turnCount,
        earnedCoins = gameState.lastMatchEarnedCoins,
        placementCoins = gameState.lastMatchPlacementCoins,
        firstOpeningCoins = gameState.lastMatchFirstOpeningCoins,
        firstHomeCoins = gameState.lastMatchFirstHomeCoins,
        localPlayerRank = gameState.lastMatchRank,
        isOnlineMatch = gameState.isOnlineMatch,
        isQuickOnlineMatch = gameState.isQuickOnlineMatch,
        isTournamentMatch = gameState.isTournamentMatch,
        isOnlineTournamentMatch = gameState.isOnlineTournamentMatch,
        isBluetoothTournamentMatch = gameState.isBluetoothTournamentMatch,
        hasReplay = hasLastReplay,
        promotionAnnouncement = gameState.lastPromotionAnnouncement,
        canRestart = canRestartMatch,
        winMultiplierPopupEnabled = adConfig.adsEnabled && adConfig.winMultiplierPopupEnabled,
        winRewardMultiplier = adConfig.winRewardMultiplier,
        rewardedAdReady = rewardedAdReady,
        isAdRestricted = stats.isAdRestrictedAt(),
        winMultiplierClaimed = gameState.winMultiplierClaimed,
        isWatchingWinMultiplierAd = isWatchingRewardedAd,
        onWatchWinMultiplierAd = onWatchWinMultiplierAd,
        isRematchLoading = isRematchLoading,
        rematchRoomCode = rematchRoomCode,
        onQuickRematch = onQuickRematch,
        onWatchReplay = onWatchReplay,
        onPlayAgain = onRestart,
        onBackToMenu = onExitToMenu,
      )
    }
  }
}

@Composable
private fun GameTopBar(
  gameState: LudoGameUiState,
  isMuted: Boolean,
  showQuickChatToggle: Boolean = false,
  onToggleQuickChat: () -> Unit = {},
  onPause: () -> Unit,
  onToggleMute: () -> Unit,
  onOpenRules: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.SpaceBetween,
    verticalAlignment = Alignment.CenterVertically,
  ) {
    IconButton(
      onClick = onPause,
      modifier = Modifier
        .size(48.dp)
        .testTag("pause_button"),
      colors = IconButtonDefaults.iconButtonColors(
        containerColor = ArenaSurfaceElevated,
        contentColor = ArenaTextPrimary,
      ),
    ) {
      Icon(imageVector = Icons.Rounded.Pause, contentDescription = "Pause game")
    }

    Surface(
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurface,
      border = BorderStroke(
        width = 1.dp,
        color = if (gameState.isQuickOnlineMatch || gameState.isOnlineTournamentMatch) GoldAccent.copy(alpha = 0.65f) else ArenaOutline,
      ),
    ) {
      val humanCount = gameState.players.count { !it.isAi }
      val botCount = gameState.players.count { it.isAi }
      val modeLabel = when {
        gameState.isOnlineTournamentMatch && gameState.tournamentMatchLabel != null ->
          "Coin Cup • ${gameState.tournamentMatchLabel}"
        gameState.isBluetoothTournamentMatch && gameState.tournamentMatchLabel != null ->
          "BT Cup • ${gameState.tournamentMatchLabel}"
        gameState.isTournamentMatch && gameState.tournamentMatchLabel != null ->
          "Cup • ${gameState.tournamentMatchLabel}"
        gameState.isQuickOnlineMatch -> "Random Match"
        gameState.isOnlineMatch -> "Friends Room"
        gameState.isBluetoothMatch -> "Bluetooth"
        gameState.config.rules.teamMode && gameState.players.size == 4 -> "2v2 Teams"
        botCount == 0 -> "${humanCount}P Local"
        humanCount == 0 -> "${botCount} Bots"
        else -> "${humanCount}P + ${botCount} Bot"
      }
      Text(
        text = modeLabel,
        style = MaterialTheme.typography.labelLarge,
        color = if (gameState.isQuickOnlineMatch || gameState.isTournamentMatch || gameState.isOnlineTournamentMatch || gameState.isBluetoothTournamentMatch) GoldAccent else ArenaTextPrimary,
        modifier = Modifier
          .padding(horizontal = 14.dp, vertical = 8.dp)
          .testTag("game_mode_badge"),
      )
    }

    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
      if (showQuickChatToggle) {
        IconButton(
          onClick = onToggleQuickChat,
          modifier = Modifier
            .size(48.dp)
            .testTag("quick_chat_toggle_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Icon(
            imageVector = Icons.AutoMirrored.Rounded.Chat,
            contentDescription = "Quick chat and emotes",
          )
        }
      }
      IconButton(
        onClick = onOpenRules,
        modifier = Modifier
          .size(48.dp)
          .testTag("game_rules_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = ArenaSurfaceElevated,
          contentColor = ArenaTextPrimary,
        ),
      ) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.HelpOutline, contentDescription = "Rules")
      }
      IconButton(
        onClick = onToggleMute,
        modifier = Modifier
          .size(48.dp)
          .testTag("game_mute_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = ArenaSurfaceElevated,
          contentColor = if (isMuted) ArenaTextSecondary else GoldAccent,
        ),
      ) {
        Icon(
          imageVector = if (isMuted) {
            Icons.AutoMirrored.Rounded.VolumeOff
          } else {
            Icons.AutoMirrored.Rounded.VolumeUp
          },
          contentDescription = if (isMuted) "Unmute sound" else "Mute sound",
        )
      }
    }
  }
}

@Composable
private fun TopBottomHudRow(
  leftSlot: Int,
  rightSlot: Int,
  gameState: LudoGameUiState,
  roomMembers: List<OnlineMember> = emptyList(),
  teamMode: Boolean,
  displayDice: List<Int>,
  canHumanRoll: Boolean,
  canHumanChoose: Boolean,
  diceThemeId: String,
  onRollDice: () -> Unit,
  onSelectDie: (Int) -> Unit,
) {
  val leftPlayer = gameState.players.firstOrNull { it.boardSlot == leftSlot }
  val rightPlayer = gameState.players.firstOrNull { it.boardSlot == rightSlot }
  if (leftPlayer == null && rightPlayer == null) return

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(10.dp),
  ) {
    if (leftPlayer != null) {
      val leftUid = roomMembers.getOrNull(gameState.players.indexOf(leftPlayer))?.uid
      PlayerHudCard(
        player = leftPlayer,
        tokens = gameState.tokens[leftPlayer.color].orEmpty(),
        teamMode = teamMode,
        compact = false,
        isCurrentTurn = leftPlayer.color == gameState.currentTurnColor,
        captures = gameState.capturesByPlayer[leftPlayer.color] ?: 0,
        displayDice = displayDice,
        diceCount = gameState.config.rules.diceCount,
        isRolling = gameState.phase == TurnPhase.ROLLING,
        canHumanRoll = canHumanRoll,
        canHumanChoose = canHumanChoose,
        selectedDieIndex = gameState.selectedDieIndex,
        diceRollId = gameState.diceRollId,
        sixCelebrationId = gameState.sixCelebrationId,
        diceThemeId = diceThemeId,
        diceBoxOnStart = true,
        winChancePercent = gameState.winChancesByColor[leftPlayer.color] ?: 0,
        afkStrikes = if (gameState.isOnlineMatch && leftUid != null) gameState.missedTurnsByUid[leftUid] ?: 0 else 0,
        isAfkConverted = gameState.isOnlineMatch && leftUid != null && leftUid in gameState.afkConvertedUids,
        onRollDice = onRollDice,
        onSelectDie = onSelectDie,
        modifier = Modifier.weight(1f),
      )
    } else {
      Spacer(modifier = Modifier.weight(1f))
    }

    if (rightPlayer != null) {
      val rightUid = roomMembers.getOrNull(gameState.players.indexOf(rightPlayer))?.uid
      PlayerHudCard(
        player = rightPlayer,
        tokens = gameState.tokens[rightPlayer.color].orEmpty(),
        teamMode = teamMode,
        compact = false,
        isCurrentTurn = rightPlayer.color == gameState.currentTurnColor,
        captures = gameState.capturesByPlayer[rightPlayer.color] ?: 0,
        displayDice = displayDice,
        diceCount = gameState.config.rules.diceCount,
        isRolling = gameState.phase == TurnPhase.ROLLING,
        canHumanRoll = canHumanRoll,
        canHumanChoose = canHumanChoose,
        selectedDieIndex = gameState.selectedDieIndex,
        diceRollId = gameState.diceRollId,
        sixCelebrationId = gameState.sixCelebrationId,
        diceThemeId = diceThemeId,
        diceBoxOnStart = false,
        winChancePercent = gameState.winChancesByColor[rightPlayer.color] ?: 0,
        afkStrikes = if (gameState.isOnlineMatch && rightUid != null) gameState.missedTurnsByUid[rightUid] ?: 0 else 0,
        isAfkConverted = gameState.isOnlineMatch && rightUid != null && rightUid in gameState.afkConvertedUids,
        onRollDice = onRollDice,
        onSelectDie = onSelectDie,
        modifier = Modifier.weight(1f),
      )
    } else {
      Spacer(modifier = Modifier.weight(1f))
    }
  }
}

@Composable
private fun MultiPlayerHudRow(
  colors: List<PlayerColor>,
  gameState: LudoGameUiState,
  roomMembers: List<OnlineMember> = emptyList(),
  teamMode: Boolean,
  displayDice: List<Int>,
  canHumanRoll: Boolean,
  canHumanChoose: Boolean,
  diceThemeId: String,
  onRollDice: () -> Unit,
  onSelectDie: (Int) -> Unit,
) {
  val rowPlayers = colors.map { c -> gameState.players.firstOrNull { it.color == c } }
  if (rowPlayers.all { it == null }) return

  Row(
    modifier = Modifier.fillMaxWidth(),
    horizontalArrangement = Arrangement.spacedBy(6.dp),
  ) {
    rowPlayers.forEach { p ->
      if (p != null) {
        val pUid = roomMembers.getOrNull(gameState.players.indexOf(p))?.uid
        PlayerHudCard(
          player = p,
          tokens = gameState.tokens[p.color].orEmpty(),
          teamMode = teamMode,
          compact = true,
          isCurrentTurn = p.color == gameState.currentTurnColor,
          captures = gameState.capturesByPlayer[p.color] ?: 0,
          displayDice = displayDice,
          diceCount = gameState.config.rules.diceCount,
          isRolling = gameState.phase == TurnPhase.ROLLING,
          canHumanRoll = canHumanRoll,
          canHumanChoose = canHumanChoose,
          selectedDieIndex = gameState.selectedDieIndex,
          diceRollId = gameState.diceRollId,
          sixCelebrationId = gameState.sixCelebrationId,
          diceThemeId = diceThemeId,
          diceBoxOnStart = false,
          winChancePercent = gameState.winChancesByColor[p.color] ?: 0,
          afkStrikes = if (gameState.isOnlineMatch && pUid != null) gameState.missedTurnsByUid[pUid] ?: 0 else 0,
          isAfkConverted = gameState.isOnlineMatch && pUid != null && pUid in gameState.afkConvertedUids,
          onRollDice = onRollDice,
          onSelectDie = onSelectDie,
          modifier = Modifier.weight(1f),
        )
      } else {
        Spacer(modifier = Modifier.weight(1f))
      }
    }
  }
}

@Composable
private fun PlayerHudCard(
  player: PlayerConfig,
  tokens: List<TokenState>,
  teamMode: Boolean,
  compact: Boolean,
  isCurrentTurn: Boolean,
  captures: Int,
  displayDice: List<Int>,
  diceCount: Int,
  isRolling: Boolean,
  canHumanRoll: Boolean,
  canHumanChoose: Boolean,
  selectedDieIndex: Int,
  diceRollId: Long,
  sixCelebrationId: Long,
  diceThemeId: String,
  diceBoxOnStart: Boolean,
  winChancePercent: Int = 0,
  afkStrikes: Int = 0,
  isAfkConverted: Boolean = false,
  onRollDice: () -> Unit,
  onSelectDie: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pal = player.color.palette()
  val isDoubleDice = diceCount > 1
  val borderColor by animateColorAsState(
    targetValue = if (isCurrentTurn) GoldAccent else ArenaOutline,
    label = "hudBorder",
  )
  val containerColor by animateColorAsState(
    targetValue = if (isCurrentTurn) ArenaSurfaceElevated else ArenaSurface,
    label = "hudBg",
  )

  val homeCount = tokens.count { it.isFinished }
  val teamTag = if (teamMode) "T${player.teamId + 1} • " else ""

  Surface(
    modifier = modifier
      .height(
        when {
          isDoubleDice -> 94.dp
          compact -> 60.dp
          else -> 72.dp
        },
      ),
    shape = RoundedCornerShape(16.dp),
    color = containerColor,
    shadowElevation = if (isCurrentTurn) 6.dp else 2.dp,
    border = BorderStroke(if (isCurrentTurn) 2.dp else 1.dp, borderColor),
  ) {
    if (isDoubleDice) {
      Column(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = 8.dp, vertical = 6.dp),
        verticalArrangement = Arrangement.SpaceBetween,
      ) {
        Row(
          modifier = Modifier.fillMaxWidth(),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.SpaceBetween,
        ) {
          Row(
            modifier = Modifier.weight(1f),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Box(
              modifier = Modifier
                .size(11.dp)
                .clip(CircleShape)
                .background(pal.primary)
                .border(1.dp, Color.White, CircleShape),
            )
            Text(
              text = player.name,
              style = MaterialTheme.typography.labelMedium,
              color = ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (player.isAi) {
              Icon(
                imageVector = Icons.Rounded.SmartToy,
                contentDescription = "Bot player",
                tint = ArenaTextSecondary,
                modifier = Modifier.size(11.dp),
              )
            }
          }
          Text(
            text = "$teamTag$homeCount/${tokens.size} • $winChancePercent%",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            maxLines = 1,
            modifier = Modifier.testTag("player_win_chance_${player.color.name.lowercase()}"),
          )
        }

        PlayerDiceBox(
          playerColor = player.color,
          isCurrentTurn = isCurrentTurn,
          displayDice = displayDice,
          expectedDiceCount = diceCount,
          isRolling = isRolling,
          canHumanRoll = canHumanRoll,
          canHumanChoose = canHumanChoose,
          selectedDieIndex = selectedDieIndex,
          diceRollId = diceRollId,
          sixCelebrationId = sixCelebrationId,
          diceThemeId = diceThemeId,
          dieSize = 40.dp,
          onRollDice = onRollDice,
          onSelectDie = onSelectDie,
          modifier = Modifier
            .fillMaxWidth()
            .height(50.dp),
        )
      }
    } else {
      val infoContent: @Composable (Modifier) -> Unit = { infoModifier ->
        Column(
          modifier = infoModifier,
          verticalArrangement = Arrangement.Center,
        ) {
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Box(
              modifier = Modifier
                .size(if (compact) 10.dp else 12.dp)
                .clip(CircleShape)
                .background(pal.primary)
                .border(1.dp, Color.White, CircleShape),
            )
            Text(
              text = player.name,
              style = if (compact) MaterialTheme.typography.labelMedium else MaterialTheme.typography.labelLarge,
              color = ArenaTextPrimary,
              fontWeight = if (isCurrentTurn) FontWeight.Bold else FontWeight.SemiBold,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
              modifier = Modifier.weight(1f, fill = false),
            )
            if (player.isAi) {
              Icon(
                imageVector = Icons.Rounded.SmartToy,
                contentDescription = "Bot player",
                tint = ArenaTextSecondary,
                modifier = Modifier.size(12.dp),
              )
            }
          }
          Spacer(modifier = Modifier.height(2.dp))
          Row(
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(5.dp),
          ) {
            Text(
              text = if (compact) {
                "$teamTag$homeCount/${tokens.size}"
              } else {
                "$teamTag$homeCount/${tokens.size} Home"
              },
              style = MaterialTheme.typography.labelSmall,
              color = if (isCurrentTurn) pal.highlight else ArenaTextSecondary,
              maxLines = 1,
              overflow = TextOverflow.Ellipsis,
            )
            Surface(
              shape = RoundedCornerShape(6.dp),
              color = if (isCurrentTurn) GoldAccent.copy(alpha = 0.22f) else ArenaSurfaceElevated,
              border = BorderStroke(
                width = 1.dp,
                color = if (isCurrentTurn) GoldAccent.copy(alpha = 0.75f) else ArenaOutline,
              ),
              modifier = Modifier.testTag("player_win_chance_${player.color.name.lowercase()}"),
            ) {
              Text(
                text = "${winChancePercent}%",
                style = MaterialTheme.typography.labelSmall,
                color = if (isCurrentTurn) GoldAccent else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
                maxLines = 1,
                modifier = Modifier.padding(horizontal = 5.dp, vertical = 1.dp),
              )
            }
            if (isAfkConverted || afkStrikes > 0) {
              Surface(
                shape = RoundedCornerShape(6.dp),
                color = RedPalette.primary.copy(alpha = 0.22f),
                border = BorderStroke(1.dp, RedPalette.highlight),
                modifier = Modifier.testTag("player_afk_badge_${player.color.name.lowercase()}"),
              ) {
                Text(
                  text = if (isAfkConverted) "BOT" else "AFK $afkStrikes/2",
                  style = MaterialTheme.typography.labelSmall,
                  color = RedPalette.highlight,
                  fontWeight = FontWeight.Bold,
                  maxLines = 1,
                  modifier = Modifier.padding(horizontal = 4.dp, vertical = 1.dp),
                )
              }
            }
          }
          if (!compact) {
            Spacer(modifier = Modifier.height(4.dp))
            Row(
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(3.dp),
            ) {
              tokens.forEach { t ->
                val dotColor = when {
                  t.isFinished -> GoldAccent
                  t.isInYard -> ArenaOutline
                  else -> pal.primary
                }
                Box(
                  modifier = Modifier
                    .size(7.dp)
                    .clip(CircleShape)
                    .background(dotColor),
                )
              }
              if (captures > 0) {
                Spacer(modifier = Modifier.width(3.dp))
                Text(
                  text = "KO $captures",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                  maxLines = 1,
                )
              }
            }
          }
        }
      }

      Row(
        modifier = Modifier
          .fillMaxSize()
          .padding(horizontal = if (compact) 6.dp else 8.dp, vertical = 5.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(if (compact) 5.dp else 8.dp),
      ) {
        val boxDim = if (compact) 48.dp else 56.dp
        val dieDim = if (compact) 40.dp else 48.dp

        if (diceBoxOnStart) {
          PlayerDiceBox(
            playerColor = player.color,
            isCurrentTurn = isCurrentTurn,
            displayDice = displayDice,
            expectedDiceCount = 1,
            isRolling = isRolling,
            canHumanRoll = canHumanRoll,
            canHumanChoose = canHumanChoose,
            selectedDieIndex = selectedDieIndex,
            diceRollId = diceRollId,
            sixCelebrationId = sixCelebrationId,
            diceThemeId = diceThemeId,
            dieSize = dieDim,
            onRollDice = onRollDice,
            onSelectDie = onSelectDie,
            modifier = Modifier.size(boxDim),
          )
          infoContent(Modifier.weight(1f))
        } else {
          infoContent(Modifier.weight(1f))
          PlayerDiceBox(
            playerColor = player.color,
            isCurrentTurn = isCurrentTurn,
            displayDice = displayDice,
            expectedDiceCount = 1,
            isRolling = isRolling,
            canHumanRoll = canHumanRoll,
            canHumanChoose = canHumanChoose,
            selectedDieIndex = selectedDieIndex,
            diceRollId = diceRollId,
            sixCelebrationId = sixCelebrationId,
            diceThemeId = diceThemeId,
            dieSize = dieDim,
            onRollDice = onRollDice,
            onSelectDie = onSelectDie,
            modifier = Modifier.size(boxDim),
          )
        }
      }
    }
  }
}

/**
 * Fixed, non-movable dice box inside each player's HUD card.
 * Empty recessed tray on idle players; illuminates and renders the active 3D dice when this player's turn comes.
 */
@Composable
private fun PlayerDiceBox(
  playerColor: PlayerColor,
  isCurrentTurn: Boolean,
  displayDice: List<Int>,
  expectedDiceCount: Int,
  isRolling: Boolean,
  canHumanRoll: Boolean,
  canHumanChoose: Boolean,
  selectedDieIndex: Int,
  diceRollId: Long,
  sixCelebrationId: Long,
  diceThemeId: String,
  dieSize: Dp,
  onRollDice: () -> Unit,
  onSelectDie: (Int) -> Unit,
  modifier: Modifier = Modifier,
) {
  val pal = playerColor.palette()
  val boxShape = RoundedCornerShape(14.dp)
  val borderColor = when {
    isCurrentTurn && canHumanRoll && !isRolling -> GoldAccent
    isCurrentTurn -> pal.primary
    else -> ArenaOutline.copy(alpha = 0.85f)
  }
  val boxBg = when {
    isCurrentTurn -> ArenaSurfaceElevated.copy(alpha = 0.96f)
    else -> ArenaSurface.copy(alpha = 0.85f)
  }

  Box(
    modifier = modifier
      .widthIn(min = 48.dp)
      .heightIn(min = 48.dp)
      .clip(boxShape)
      .background(
        brush = if (isCurrentTurn) {
          Brush.radialGradient(
            colors = listOf(
              pal.primary.copy(alpha = 0.34f),
              boxBg,
            ),
          )
        } else {
          Brush.verticalGradient(colors = listOf(boxBg, boxBg))
        },
        shape = boxShape,
      )
      .border(
        width = if (isCurrentTurn) 1.8.dp else 1.dp,
        color = borderColor,
        shape = boxShape,
      )
      .testTag("dice_box_${playerColor.name.lowercase()}"),
    contentAlignment = Alignment.Center,
  ) {
    if (isCurrentTurn) {
      Row(
        horizontalArrangement = Arrangement.spacedBy(if (expectedDiceCount > 1) 6.dp else 0.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        displayDice.forEachIndexed { idx, value ->
          val isSelectedForChoice = canHumanChoose && idx == selectedDieIndex
          AnimatedDieButton(
            value = value,
            rollId = diceRollId,
            sixCelebrationId = sixCelebrationId,
            dieIndex = idx,
            isRolling = isRolling,
            isReadyToRoll = canHumanRoll,
            isSelected = isSelectedForChoice,
            isSelectableChoice = canHumanChoose && displayDice.size > 1,
            accentColor = pal.primary,
            onClick = {
              if (canHumanRoll) onRollDice() else if (canHumanChoose) onSelectDie(idx)
            },
            diceThemeId = diceThemeId,
            dieSize = dieSize,
            testTag = if (idx == 0) "dice_button" else "dice_button_$idx",
          )
        }
      }
    } else {
      Row(
        horizontalArrangement = Arrangement.spacedBy(4.dp),
        verticalAlignment = Alignment.CenterVertically,
      ) {
        repeat(expectedDiceCount.coerceIn(1, 2)) {
          Icon(
            imageVector = Icons.Rounded.Casino,
            contentDescription = "${playerColor.displayName} dice tray",
            tint = ArenaTextSecondary.copy(alpha = 0.24f),
            modifier = Modifier.size(if (expectedDiceCount > 1) 18.dp else 22.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun FloatingTurnChoiceBar(
  displayDice: List<Int>,
  selectedDieIndex: Int,
  canSkip: Boolean,
  onSelectDie: (Int) -> Unit,
  onSkipMove: () -> Unit,
) {
  Surface(
    modifier = Modifier
      .fillMaxWidth()
      .testTag("floating_turn_choice_bar"),
    shape = RoundedCornerShape(16.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.75f)),
    shadowElevation = 6.dp,
  ) {
    Row(
      modifier = Modifier
        .fillMaxWidth()
        .padding(horizontal = 12.dp, vertical = 8.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      if (displayDice.size > 1) {
        Row(
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Text(
            text = "Die:",
            style = MaterialTheme.typography.labelLarge,
            color = ArenaTextSecondary,
          )
          displayDice.forEachIndexed { idx, value ->
            val selected = idx == selectedDieIndex
            Surface(
              modifier = Modifier
                .size(48.dp)
                .clip(RoundedCornerShape(12.dp))
                .clickable(role = Role.Button) { onSelectDie(idx) }
                .testTag("die_choice_chip_$idx"),
              shape = RoundedCornerShape(12.dp),
              color = if (selected) GoldAccent else ArenaSurface,
              border = BorderStroke(1.5.dp, if (selected) GoldAccent else ArenaOutline),
            ) {
              Box(contentAlignment = Alignment.Center) {
                Text(
                  text = "$value",
                  style = MaterialTheme.typography.titleMedium,
                  color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      } else {
        Text(
          text = "Select a highlighted token or skip",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }

      if (canSkip) {
        OutlinedButton(
          onClick = onSkipMove,
          modifier = Modifier
            .heightIn(min = 48.dp)
            .testTag("skip_move_button"),
          shape = RoundedCornerShape(12.dp),
          border = BorderStroke(1.dp, ArenaOutline),
          colors = ButtonDefaults.outlinedButtonColors(
            containerColor = ArenaSurface,
            contentColor = ArenaTextPrimary,
          ),
        ) {
          Text(text = "Skip Move", style = MaterialTheme.typography.labelMedium)
        }
      }
    }
  }
}

@Composable
fun AnimatedDieButton(
  value: Int,
  rollId: Long = 0L,
  sixCelebrationId: Long = 0L,
  dieIndex: Int = 0,
  isRolling: Boolean,
  isReadyToRoll: Boolean,
  isSelected: Boolean = false,
  isSelectableChoice: Boolean = false,
  accentColor: Color,
  onClick: () -> Unit,
  diceThemeId: String = "dice_ivory",
  dieSize: Dp = 52.dp,
  testTag: String = "dice_button",
) {
  val infiniteTransition = rememberInfiniteTransition(label = "dieReady")
  val readyPulse by infiniteTransition.animateFloat(
    initialValue = 1f,
    targetValue = 1.07f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "dieScalePulse",
  )
  val glowPulse by infiniteTransition.animateFloat(
    initialValue = 0.35f,
    targetValue = 0.95f,
    animationSpec = infiniteRepeatable(
      animation = tween(durationMillis = 680, easing = FastOutSlowInEasing),
      repeatMode = RepeatMode.Reverse,
    ),
    label = "dieGlowPulse",
  )

  val rollProgress = remember { Animatable(1f) }
  val sixCelebration = remember { Animatable(0f) }
  var lastObservedRollId by remember { mutableLongStateOf(if (isRolling) -1L else rollId) }
  var lastObservedSixId by remember { mutableLongStateOf(sixCelebrationId) }
  var cubeFrontValue by remember { mutableIntStateOf(value.coerceIn(1, 6)) }

  LaunchedEffect(rollId) {
    if (rollId > lastObservedRollId && rollId > 0L) {
      lastObservedRollId = rollId
      sixCelebration.snapTo(0f)
      rollProgress.snapTo(0f)
      rollProgress.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 980, easing = LinearEasing),
      )
    }
  }

  LaunchedEffect(value, isRolling, rollProgress.value) {
    if (!isRolling || rollProgress.value >= 0.49f || rollProgress.value >= 1f) {
      cubeFrontValue = value.coerceIn(1, 6)
    }
  }

  LaunchedEffect(sixCelebrationId) {
    if (sixCelebrationId > lastObservedSixId && sixCelebrationId > 0L && value == 6) {
      lastObservedSixId = sixCelebrationId
      sixCelebration.snapTo(0f)
      sixCelebration.animateTo(
        targetValue = 1f,
        animationSpec = tween(durationMillis = 640, easing = FastOutSlowInEasing),
      )
    } else if (sixCelebrationId > lastObservedSixId) {
      lastObservedSixId = sixCelebrationId
    }
  }

  val dieInteraction = remember { MutableInteractionSource() }
  val isDiePressed by dieInteraction.collectIsPressedAsState()
  val pressScale by animateFloatAsState(
    targetValue = if (isDiePressed) 0.88f else 1f,
    animationSpec = spring(stiffness = Spring.StiffnessHigh),
    label = "diePressScale",
  )

  val idleScale by animateFloatAsState(
    targetValue = when {
      isReadyToRoll && !isRolling -> readyPulse
      isSelected -> 1.07f
      else -> 1f
    },
    animationSpec = spring(dampingRatio = 0.6f, stiffness = Spring.StiffnessMedium),
    label = "dieIdleScale",
  )

  val t = rollProgress.value
  val isAnimatingRoll = t < 1f
  val yawSign = if (dieIndex % 2 == 0) 1f else -1f
  val liftScale = (dieSize.value / 68f).coerceIn(0.55f, 1.1f)

  // Slight isometric resting pose so adjacent top & side cube faces remain visible at rest
  val restRotX = 14f
  val restRotY = -14f * yawSign

  // Phase 1 (0f..0.78f): weighty 3D cube tumble across all 3 axes landing smoothly on the board
  // Phase 2 (0.78f..1f): tabletop impact bounce + corner rock settle back into resting cube pose
  val tImpact = 0.78f
  val rotXDeg: Float
  val rotYDeg: Float
  val rotZDeg: Float
  val rollLiftDp: Float
  val rollScaleFactor: Float

  if (!isAnimatingRoll) {
    rotXDeg = restRotX
    rotYDeg = restRotY
    rotZDeg = 0f
    rollLiftDp = 0f
    rollScaleFactor = 1f
  } else if (t < tImpact) {
    val u = (t / tImpact).coerceIn(0f, 1f)
    val easeU = 1f - (1f - u).pow(1.65f)
    rotXDeg = restRotX - (1f - easeU) * 720f + sin(u * PI).toFloat() * 18f
    rotYDeg = restRotY - (1f - easeU) * 360f * yawSign + sin(u * PI * 2.0).toFloat() * 24f * yawSign
    rotZDeg = (1f - easeU) * 360f * yawSign
    rollLiftDp = sin(u * PI).toFloat() * 20f * liftScale
    rollScaleFactor = 1f + sin(u * PI).toFloat() * 0.14f
  } else {
    val b = ((t - tImpact) / (1f - tImpact)).coerceIn(0f, 1f)
    val damp = (1f - b)
    rotXDeg = restRotX + sin(b * PI * 2.0).toFloat() * damp * 16f
    rotYDeg = restRotY + cos(b * PI * 2.0).toFloat() * damp * 12f * yawSign
    rotZDeg = sin(b * PI * 2.5).toFloat() * damp * 10f * yawSign
    rollLiftDp = abs(sin(b * PI * 1.5)).toFloat() * damp * 7.5f * liftScale
    rollScaleFactor = 1f + sin(b * PI).toFloat() * 0.08f
  }

  val sixAnim = sixCelebration.value
  val isCelebratingSix = sixAnim > 0f && sixAnim < 1f
  val sixBounceScale = if (isCelebratingSix) 1f + sin(sixAnim * PI).toFloat() * 0.22f else 1f
  val sixLiftDp = if (isCelebratingSix) sin(sixAnim * PI).toFloat() * 9f * liftScale else 0f

  val totalLiftDp = rollLiftDp + sixLiftDp
  val totalScale = idleScale * rollScaleFactor * sixBounceScale * pressScale
  val clickable = (isReadyToRoll || isSelectableChoice) && !isRolling

  val dieColors = remember(diceThemeId) { diceThemeColors(diceThemeId) }

  Box(
    modifier = Modifier
      .minimumInteractiveComponentSize()
      .size(dieSize)
      .drawBehind {
        // Dynamic elliptical tabletop shadow directly underneath the 3D cube
        val heightRatio = (totalLiftDp / 24f).coerceIn(0f, 1f)
        val shadowWidth = size.width * (0.78f - heightRatio * 0.28f)
        val shadowHeight = size.height * (0.18f - heightRatio * 0.05f)
        val shadowAlpha = 0.45f - heightRatio * 0.22f
        drawOval(
          color = Color.Black.copy(alpha = shadowAlpha),
          topLeft = Offset(
            x = (size.width - shadowWidth) / 2f,
            y = size.height - shadowHeight * 0.85f,
          ),
          size = Size(shadowWidth, shadowHeight),
        )

        // Glowing turn highlight halo when ready for human tap or selected choice
        if ((isReadyToRoll && !isRolling) || isSelected) {
          val haloAlpha = if (isSelected) 0.42f else 0.30f * glowPulse
          val haloRadius = size.minDimension * (0.64f + 0.08f * glowPulse)
          drawCircle(
            color = accentColor.copy(alpha = 0.22f * glowPulse),
            radius = haloRadius * 1.2f,
            center = center,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = haloAlpha),
            radius = haloRadius * 0.84f,
            center = center,
          )
        }

        // Celebratory golden expanding burst & flash ring on rolling a 6
        if (isCelebratingSix) {
          val burstRadius = size.minDimension * (0.50f + 0.38f * sixAnim)
          val burstAlpha = (1f - sixAnim).coerceIn(0f, 1f)
          drawCircle(
            color = GoldAccent.copy(alpha = 0.28f * burstAlpha),
            radius = burstRadius,
            center = center,
          )
          drawCircle(
            color = GoldAccent.copy(alpha = 0.85f * burstAlpha),
            radius = burstRadius * 0.92f,
            center = center,
            style = Stroke(width = (3.5f * (1f - sixAnim * 0.5f)).dp.toPx()),
          )
        }
      }
      .clickable(
        enabled = clickable,
        interactionSource = dieInteraction,
        indication = null,
        role = Role.Button,
        onClick = onClick,
      )
      .graphicsLayer {
        translationY = -totalLiftDp.dp.toPx() - 1.dp.toPx()
        scaleX = totalScale
        scaleY = totalScale
      }
      .semantics {
        contentDescription = when {
          isRolling -> "Rolling dice"
          isReadyToRoll -> "Tap to roll dice, currently showing $value"
          else -> "Dice showing $value"
        }
      }
      .testTag(testTag),
    contentAlignment = Alignment.Center,
  ) {
    Canvas(modifier = Modifier.fillMaxSize()) {
      draw3DDiceCube(
        frontValue = cubeFrontValue,
        diceThemeId = diceThemeId,
        dieColors = dieColors,
        rotXDeg = rotXDeg,
        rotYDeg = rotYDeg,
        rotZDeg = rotZDeg,
        sixCelebration = if (isCelebratingSix) sin(sixAnim * PI).toFloat() else 0f,
      )
    }
  }
}

private data class CubeVec3(val x: Float, val y: Float, val z: Float)

private data class ProjectedCubeFace(
  val value: Int,
  val depthZ: Float,
  val normal: CubeVec3,
  val center: CubeVec3,
  val tangentU: CubeVec3,
  val tangentV: CubeVec3,
  val lightShade: Float,
)

private val CUBE_PIP_CIRCLE_COS = FloatArray(10) { i -> cos(2.0 * PI * i / 10.0).toFloat() }
private val CUBE_PIP_CIRCLE_SIN = FloatArray(10) { i -> sin(2.0 * PI * i / 10.0).toFloat() }

private fun cubeFaceValues(front: Int): IntArray = when (front) {
  1 -> intArrayOf(1, 6, 3, 4, 2, 5) // +Z, -Z, +X, -X, +Y, -Y
  2 -> intArrayOf(2, 5, 3, 4, 6, 1)
  3 -> intArrayOf(3, 4, 6, 1, 2, 5)
  4 -> intArrayOf(4, 3, 1, 6, 2, 5)
  5 -> intArrayOf(5, 2, 3, 4, 1, 6)
  else -> intArrayOf(6, 1, 4, 3, 2, 5)
}

internal fun DrawScope.drawDieFace(
  value: Int,
  diceThemeId: String,
  dieColors: DiceThemeColors = diceThemeColors(diceThemeId),
  shadeFactor: Float = 1f,
  rotXDeg: Float = 14f,
  rotYDeg: Float = -14f,
  sixCelebration: Float = 0f,
) {
  draw3DDiceCube(
    frontValue = value,
    diceThemeId = diceThemeId,
    dieColors = dieColors,
    rotXDeg = rotXDeg,
    rotYDeg = rotYDeg,
    rotZDeg = 0f,
    sixCelebration = sixCelebration,
    extraShade = shadeFactor,
  )
}

internal fun DrawScope.draw3DDiceCube(
  frontValue: Int,
  diceThemeId: String,
  dieColors: DiceThemeColors = diceThemeColors(diceThemeId),
  rotXDeg: Float = 14f,
  rotYDeg: Float = -14f,
  rotZDeg: Float = 0f,
  sixCelebration: Float = 0f,
  extraShade: Float = 1f,
) {
  val rx = (rotXDeg * PI / 180.0).toFloat()
  val ry = (rotYDeg * PI / 180.0).toFloat()
  val rz = (rotZDeg * PI / 180.0).toFloat()
  val cx = cos(rx)
  val sx = sin(rx)
  val cy = cos(ry)
  val sy = sin(ry)
  val cz = cos(rz)
  val sz = sin(rz)

  fun rot(v: CubeVec3): CubeVec3 {
    val y1 = v.y * cx - v.z * sx
    val z1 = v.y * sx + v.z * cx
    val x2 = v.x * cy + z1 * sy
    val z2 = -v.x * sy + z1 * cy
    val x3 = x2 * cz - y1 * sz
    val y3 = x2 * sz + y1 * cz
    return CubeVec3(x3, y3, z2)
  }

  val camZ = 4.8f
  val centerX = size.width * 0.5f
  val centerY = size.height * 0.5f
  val baseScale = size.minDimension * 0.315f

  fun project(v: CubeVec3): Offset {
    val depth = (camZ - v.z).coerceAtLeast(1.1f)
    val f = (camZ / depth) * baseScale
    return Offset(centerX + v.x * f, centerY - v.y * f)
  }

  val faceValues = cubeFaceValues(frontValue.coerceIn(1, 6))
  // Standard unit cube faces: (+Z Front, -Z Back, +X Right, -X Left, +Y Top, -Y Bottom)
  val basis = arrayOf(
    Triple(CubeVec3(0f, 0f, 1f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(0f, 0f, -1f), CubeVec3(-1f, 0f, 0f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, -1f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(-1f, 0f, 0f), CubeVec3(0f, 0f, 1f), CubeVec3(0f, 1f, 0f)),
    Triple(CubeVec3(0f, 1f, 0f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, -1f)),
    Triple(CubeVec3(0f, -1f, 0f), CubeVec3(1f, 0f, 0f), CubeVec3(0f, 0f, 1f)),
  )

  val visibleFaces = ArrayList<ProjectedCubeFace>(3)
  for (i in 0 until 6) {
    val nRot = rot(basis[i].first)
    // Back-face cull using true perspective view ray (camera at (0, 0, camZ) to face center nRot)
    val viewDot = nRot.x * (-nRot.x) + nRot.y * (-nRot.y) + nRot.z * (camZ - nRot.z)
    if (viewDot > 0.01f) {
      val uRot = rot(basis[i].second)
      val vRot = rot(basis[i].third)
      val lightDot = (nRot.x * -0.34f + nRot.y * 0.50f + nRot.z * 0.79f).coerceIn(0f, 1f)
      val shade = ((0.62f + 0.42f * lightDot) * extraShade).coerceIn(0.48f, 1.05f)
      visibleFaces.add(
        ProjectedCubeFace(
          value = faceValues[i],
          depthZ = nRot.z,
          normal = nRot,
          center = nRot,
          tangentU = uRot,
          tangentV = vRot,
          lightShade = shade,
        ),
      )
    }
  }
  visibleFaces.sortBy { it.depthZ }

  fun buildProjectedRoundedFacePath(
    faceCenter: CubeVec3,
    uVec: CubeVec3,
    vVec: CubeVec3,
    halfSpan: Float,
    cornerCut: Float,
  ): Path {
    fun pt(u: Float, v: Float): Offset = project(
      CubeVec3(
        faceCenter.x + u * uVec.x + v * vVec.x,
        faceCenter.y + u * uVec.y + v * vVec.y,
        faceCenter.z + u * uVec.z + v * vVec.z,
      ),
    )

    val s = halfSpan
    val c = (halfSpan - cornerCut).coerceAtLeast(0.1f)
    val cTL = pt(-s, s)
    val cTR = pt(s, s)
    val cBR = pt(s, -s)
    val cBL = pt(-s, -s)

    return Path().apply {
      moveTo(pt(-c, s).x, pt(-c, s).y)
      lineTo(pt(c, s).x, pt(c, s).y)
      quadraticTo(cTR.x, cTR.y, pt(s, c).x, pt(s, c).y)
      lineTo(pt(s, -c).x, pt(s, -c).y)
      quadraticTo(cBR.x, cBR.y, pt(c, -s).x, pt(c, -s).y)
      lineTo(pt(-c, -s).x, pt(-c, -s).y)
      quadraticTo(cBL.x, cBL.y, pt(-s, -c).x, pt(-s, -c).y)
      lineTo(pt(-s, c).x, pt(-s, c).y)
      quadraticTo(cTL.x, cTL.y, pt(-c, s).x, pt(-c, s).y)
      close()
    }
  }

  val baseFaceColor = dieColors.baseFace
  val lipColor = dieColors.lip

  for (face in visibleFaces) {
    val bodyShade = (face.lightShade * 0.78f).coerceIn(0.42f, 0.95f)
    val outerBodyColor = Color(
      red = (lipColor.red * bodyShade).coerceIn(0f, 1f),
      green = (lipColor.green * bodyShade).coerceIn(0f, 1f),
      blue = (lipColor.blue * bodyShade).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val edgeStrokeColor = Color(
      red = (lipColor.red * bodyShade * 0.65f).coerceIn(0f, 1f),
      green = (lipColor.green * bodyShade * 0.65f).coerceIn(0f, 1f),
      blue = (lipColor.blue * bodyShade * 0.65f).coerceIn(0f, 1f),
      alpha = 1f,
    )
    // Solid outer cube shell so adjacent faces meet cleanly at chamfered cube edges
    val shellPath = buildProjectedRoundedFacePath(
      faceCenter = face.center,
      uVec = face.tangentU,
      vVec = face.tangentV,
      halfSpan = 1.015f,
      cornerCut = 0.14f,
    )
    drawPath(path = shellPath, color = outerBodyColor)
    drawPath(
      path = shellPath,
      color = edgeStrokeColor,
      style = Stroke(width = (size.minDimension * 0.022f).coerceAtLeast(1f)),
    )

    // Inset curved face plate shaded by surface normal lighting
    val faceLightTop = (face.lightShade * 1.05f).coerceIn(0f, 1f)
    val faceLightBot = (face.lightShade * 0.88f).coerceIn(0f, 1f)
    val topColor = Color(
      red = (baseFaceColor.red * faceLightTop).coerceIn(0f, 1f),
      green = (baseFaceColor.green * faceLightTop).coerceIn(0f, 1f),
      blue = (baseFaceColor.blue * faceLightTop).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val botColor = Color(
      red = (baseFaceColor.red * faceLightBot).coerceIn(0f, 1f),
      green = (baseFaceColor.green * faceLightBot).coerceIn(0f, 1f),
      blue = (baseFaceColor.blue * faceLightBot).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val pTop = project(
      CubeVec3(
        face.center.x - 0.8f * face.tangentU.x + 0.8f * face.tangentV.x,
        face.center.y - 0.8f * face.tangentU.y + 0.8f * face.tangentV.y,
        face.center.z - 0.8f * face.tangentU.z + 0.8f * face.tangentV.z,
      ),
    )
    val pBot = project(
      CubeVec3(
        face.center.x + 0.8f * face.tangentU.x - 0.8f * face.tangentV.x,
        face.center.y + 0.8f * face.tangentU.y - 0.8f * face.tangentV.y,
        face.center.z + 0.8f * face.tangentU.z - 0.8f * face.tangentV.z,
      ),
    )
    val facePlatePath = buildProjectedRoundedFacePath(
      faceCenter = face.center,
      uVec = face.tangentU,
      vVec = face.tangentV,
      halfSpan = 0.89f,
      cornerCut = 0.22f,
    )
    drawPath(
      path = facePlatePath,
      brush = Brush.linearGradient(
        colors = listOf(topColor, botColor),
        start = pTop,
        end = pBot,
      ),
    )

    when (dieColors.materialStyle) {
      DiceMaterialStyle.WOOD_GRAIN -> {
        val grainBase = dieColors.grainColor ?: Color(0xFF2B1408)
        val grainColor = grainBase.copy(alpha = (0.34f * face.lightShade).coerceIn(0.14f, 0.44f))
        val grainHighlight = Color.White.copy(alpha = (0.10f * face.lightShade).coerceIn(0.04f, 0.14f))
        val grainWidth = (size.minDimension * 0.015f).coerceAtLeast(0.8f)
        for (g in -3..3) {
          val vBase = g * 0.21f
          val arch = if (g % 2 == 0) 0.06f else -0.05f
          val gPath = Path()
          for (s in 0..4) {
            val frac = -0.76f + (s / 4f) * 1.52f
            val vWave = vBase + arch * (1f - frac * frac) + 0.025f * sin(frac * 3.1f + g)
            val pt = project(
              CubeVec3(
                face.center.x + frac * face.tangentU.x + vWave * face.tangentV.x,
                face.center.y + frac * face.tangentU.y + vWave * face.tangentV.y,
                face.center.z + frac * face.tangentU.z + vWave * face.tangentV.z,
              ),
            )
            if (s == 0) gPath.moveTo(pt.x, pt.y) else gPath.lineTo(pt.x, pt.y)
          }
          drawPath(
            path = gPath,
            color = if (g == 0) grainHighlight else grainColor,
            style = Stroke(width = grainWidth, cap = StrokeCap.Round),
          )
        }
      }
      DiceMaterialStyle.NEON_CIRCUIT -> {
        val neon = dieColors.glowRim ?: dieColors.standardPip
        val tickStroke = (size.minDimension * 0.018f).coerceAtLeast(1f)
        val cornerPairs = listOf(-1f to 1f, 1f to 1f, 1f to -1f, -1f to -1f)
        for ((su, sv) in cornerPairs) {
          val cPt = project(
            CubeVec3(
              face.center.x + (su * 0.72f) * face.tangentU.x + (sv * 0.72f) * face.tangentV.x,
              face.center.y + (su * 0.72f) * face.tangentU.y + (sv * 0.72f) * face.tangentV.y,
              face.center.z + (su * 0.72f) * face.tangentU.z + (sv * 0.72f) * face.tangentV.z,
            ),
          )
          val uArm = project(
            CubeVec3(
              face.center.x + (su * 0.50f) * face.tangentU.x + (sv * 0.72f) * face.tangentV.x,
              face.center.y + (su * 0.50f) * face.tangentU.y + (sv * 0.72f) * face.tangentV.y,
              face.center.z + (su * 0.50f) * face.tangentU.z + (sv * 0.72f) * face.tangentV.z,
            ),
          )
          val vArm = project(
            CubeVec3(
              face.center.x + (su * 0.72f) * face.tangentU.x + (sv * 0.50f) * face.tangentV.x,
              face.center.y + (su * 0.72f) * face.tangentU.y + (sv * 0.50f) * face.tangentV.y,
              face.center.z + (su * 0.72f) * face.tangentU.z + (sv * 0.50f) * face.tangentV.z,
            ),
          )
          drawLine(neon.copy(alpha = 0.72f * face.lightShade), uArm, cPt, strokeWidth = tickStroke, cap = StrokeCap.Round)
          drawLine(neon.copy(alpha = 0.72f * face.lightShade), cPt, vArm, strokeWidth = tickStroke, cap = StrokeCap.Round)
        }
      }
      DiceMaterialStyle.METALLIC -> {
        val sheenColor = (dieColors.glowRim ?: Color.White).copy(alpha = 0.18f * face.lightShade)
        val sheenA = project(
          CubeVec3(
            face.center.x - 0.62f * face.tangentU.x + 0.62f * face.tangentV.x,
            face.center.y - 0.62f * face.tangentU.y + 0.62f * face.tangentV.y,
            face.center.z - 0.62f * face.tangentU.z + 0.62f * face.tangentV.z,
          ),
        )
        val sheenB = project(
          CubeVec3(
            face.center.x + 0.62f * face.tangentU.x - 0.62f * face.tangentV.x,
            face.center.y + 0.62f * face.tangentU.y - 0.62f * face.tangentV.y,
            face.center.z + 0.62f * face.tangentU.z - 0.62f * face.tangentV.z,
          ),
        )
        drawLine(
          color = sheenColor,
          start = sheenA,
          end = sheenB,
          strokeWidth = (size.minDimension * 0.08f).coerceAtLeast(2f),
          cap = StrokeCap.Round,
        )
      }
      DiceMaterialStyle.STANDARD -> Unit
    }

    val rimColor = if (dieColors.glowRim != null) {
      dieColors.glowRim.copy(alpha = (0.78f * face.lightShade).coerceIn(0.35f, 0.96f))
    } else if (dieColors.materialStyle == DiceMaterialStyle.WOOD_GRAIN) {
      Color(0xFFFFE0A3).copy(alpha = 0.24f * face.lightShade)
    } else {
      Color.White.copy(alpha = if (diceThemeId == "dice_dark") 0.14f else 0.40f * face.lightShade)
    }
    drawPath(
      path = facePlatePath,
      color = rimColor,
      style = Stroke(width = (size.minDimension * 0.020f).coerceAtLeast(1f)),
    )

    if (sixCelebration > 0f) {
      drawPath(
        path = facePlatePath,
        color = GoldAccent.copy(alpha = 0.34f * sixCelebration),
      )
    }

    // 3D perspective-foreshortened pips projected onto this face's (tangentU, tangentV) plane
    val pipBaseColor = if (face.value == 1) dieColors.onePip else dieColors.standardPip
    val pipShade = (0.72f + 0.28f * face.lightShade).coerceIn(0.55f, 1f)
    val pipColor = Color(
      red = (pipBaseColor.red * pipShade).coerceIn(0f, 1f),
      green = (pipBaseColor.green * pipShade).coerceIn(0f, 1f),
      blue = (pipBaseColor.blue * pipShade).coerceIn(0f, 1f),
      alpha = 1f,
    )
    val pDist = 0.47f
    val pipRadius = if (face.value == 1) 0.215f else 0.155f
    val pipOffsets = when (face.value) {
      1 -> arrayOf(0f to 0f)
      2 -> arrayOf(-pDist to pDist, pDist to -pDist)
      3 -> arrayOf(-pDist to pDist, 0f to 0f, pDist to -pDist)
      4 -> arrayOf(-pDist to pDist, pDist to pDist, -pDist to -pDist, pDist to -pDist)
      5 -> arrayOf(-pDist to pDist, pDist to pDist, 0f to 0f, -pDist to -pDist, pDist to -pDist)
      else -> arrayOf(
        -pDist to pDist,
        pDist to pDist,
        -pDist to 0f,
        pDist to 0f,
        -pDist to -pDist,
        pDist to -pDist,
      )
    }

    for ((pu, pv) in pipOffsets) {
      val pipPath = Path()
      val rimPath = Path()
      for (k in 0 until 10) {
        val u = pu + pipRadius * CUBE_PIP_CIRCLE_COS[k]
        val v = pv + pipRadius * CUBE_PIP_CIRCLE_SIN[k]
        val screenPt = project(
          CubeVec3(
            face.center.x + u * face.tangentU.x + v * face.tangentV.x,
            face.center.y + u * face.tangentU.y + v * face.tangentV.y,
            face.center.z + u * face.tangentU.z + v * face.tangentV.z,
          ),
        )
        val rimPt = project(
          CubeVec3(
            face.center.x + u * face.tangentU.x + (v - 0.036f) * face.tangentV.x,
            face.center.y + u * face.tangentU.y + (v - 0.036f) * face.tangentV.y,
            face.center.z + u * face.tangentU.z + (v - 0.036f) * face.tangentV.z,
          ),
        )
        if (k == 0) {
          pipPath.moveTo(screenPt.x, screenPt.y)
          rimPath.moveTo(rimPt.x, rimPt.y)
        } else {
          pipPath.lineTo(screenPt.x, screenPt.y)
          rimPath.lineTo(rimPt.x, rimPt.y)
        }
      }
      pipPath.close()
      rimPath.close()
      when (dieColors.materialStyle) {
        DiceMaterialStyle.WOOD_GRAIN -> {
          drawPath(path = rimPath, color = Color.Black.copy(alpha = 0.42f * face.lightShade))
        }
        DiceMaterialStyle.NEON_CIRCUIT -> {
          drawPath(
            path = pipPath,
            color = pipBaseColor.copy(alpha = 0.35f * face.lightShade),
            style = Stroke(width = (size.minDimension * 0.038f).coerceAtLeast(1.5f)),
          )
        }
        else -> {
          drawPath(path = rimPath, color = Color.White.copy(alpha = 0.24f * face.lightShade))
        }
      }
      drawPath(path = pipPath, color = pipColor)
    }
  }
}

internal enum class DiceMaterialStyle {
  STANDARD,
  WOOD_GRAIN,
  NEON_CIRCUIT,
  METALLIC,
}

internal data class DiceThemeColors(
  val baseFace: Color,
  val lip: Color,
  val standardPip: Color,
  val onePip: Color,
  val glowRim: Color? = null,
  val materialStyle: DiceMaterialStyle = DiceMaterialStyle.STANDARD,
  val grainColor: Color? = null,
)

internal fun diceThemeColors(diceThemeId: String): DiceThemeColors {
  return when (diceThemeId) {
    "dice_gold" -> DiceThemeColors(
      baseFace = Color(0xFFFFD54F),
      lip = Color(0xFFC79100),
      standardPip = Color(0xFF3E2723),
      onePip = Color(0xFFB71C1C),
      glowRim = Color(0xFFFFF3B0),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_dark" -> DiceThemeColors(
      baseFace = Color(0xFF1E2448),
      lip = Color(0xFF10142D),
      standardPip = Color(0xFFFFCA28),
      onePip = Color(0xFFFF5252),
      glowRim = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_ruby" -> DiceThemeColors(
      baseFace = Color(0xFFD32F2F),
      lip = Color(0xFF8E0000),
      standardPip = Color(0xFFFFF8E1),
      onePip = Color(0xFFFFD54F),
    )
    "dice_emerald" -> DiceThemeColors(
      baseFace = Color(0xFF1B8E5A),
      lip = Color(0xFF0D4E32),
      standardPip = Color(0xFFE8FFF4),
      onePip = Color(0xFFFFD54F),
    )
    "dice_sapphire" -> DiceThemeColors(
      baseFace = Color(0xFF1565C0),
      lip = Color(0xFF0A3875),
      standardPip = Color(0xFFE3F2FD),
      onePip = Color(0xFFFFCA28),
    )
    "dice_neon" -> DiceThemeColors(
      baseFace = Color(0xFF0D1224),
      lip = Color(0xFF00BFA5),
      standardPip = Color(0xFF00F5D4),
      onePip = Color(0xFFFF4081),
      glowRim = Color(0xFF00F5D4),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_cyber_pink" -> DiceThemeColors(
      baseFace = Color(0xFF1A092E),
      lip = Color(0xFFAA1461),
      standardPip = Color(0xFFFF4DA6),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFFFF2E93),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_plasma_volt" -> DiceThemeColors(
      baseFace = Color(0xFF110A2B),
      lip = Color(0xFF5D1FBF),
      standardPip = Color(0xFFB5FF2B),
      onePip = Color(0xFFFF4081),
      glowRim = Color(0xFFB5FF2B),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_rose" -> DiceThemeColors(
      baseFace = Color(0xFFF8BBD0),
      lip = Color(0xFFAD1457),
      standardPip = Color(0xFF560027),
      onePip = Color(0xFFD50000),
    )
    "dice_slate" -> DiceThemeColors(
      baseFace = Color(0xFF2D3958),
      lip = Color(0xFF192138),
      standardPip = Color(0xFFE3ECFF),
      onePip = Color(0xFFFFCA28),
    )
    "dice_walnut" -> DiceThemeColors(
      baseFace = Color(0xFF6D4023),
      lip = Color(0xFF422310),
      standardPip = Color(0xFFFFF4DC),
      onePip = Color(0xFFFFB300),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF341808),
    )
    "dice_bamboo_carved" -> DiceThemeColors(
      baseFace = Color(0xFFC89B54),
      lip = Color(0xFF8C6328),
      standardPip = Color(0xFF3A230C),
      onePip = Color(0xFFB71C1C),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF6E4716),
    )
    "dice_teak_amber" -> DiceThemeColors(
      baseFace = Color(0xFF945026),
      lip = Color(0xFF5A2B10),
      standardPip = Color(0xFFFFE7BE),
      onePip = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF471E09),
    )
    "dice_rosewood_gold" -> DiceThemeColors(
      baseFace = Color(0xFF5A1E1B),
      lip = Color(0xFF330D0B),
      standardPip = Color(0xFFFFD54F),
      onePip = Color(0xFFFF6E6E),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF260806),
    )
    "dice_ebony_inlay" -> DiceThemeColors(
      baseFace = Color(0xFF281B14),
      lip = Color(0xFF140C08),
      standardPip = Color(0xFFF7E7CE),
      onePip = Color(0xFFFFCA28),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF0A0604),
    )
    "dice_dragon_wood" -> DiceThemeColors(
      baseFace = Color(0xFF4A1610),
      lip = Color(0xFF270906),
      standardPip = Color(0xFFFFCA28),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFFFFB300),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF220503),
    )
    "dice_jade_carved" -> DiceThemeColors(
      baseFace = Color(0xFF1F6E4A),
      lip = Color(0xFF0E3B26),
      standardPip = Color(0xFFFFF5D6),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFF69F0AE),
      materialStyle = DiceMaterialStyle.WOOD_GRAIN,
      grainColor = Color(0xFF0B2E1E),
    )
    "dice_amethyst" -> DiceThemeColors(
      baseFace = Color(0xFF6A2C91),
      lip = Color(0xFF3E1459),
      standardPip = Color(0xFFF3E5F5),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFFE0B0FF),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_lava_ember" -> DiceThemeColors(
      baseFace = Color(0xFF29110D),
      lip = Color(0xFFB71C1C),
      standardPip = Color(0xFFFF8A50),
      onePip = Color(0xFFFFD54F),
      glowRim = Color(0xFFFF5722),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_obsidian_flame" -> DiceThemeColors(
      baseFace = Color(0xFF1C1014),
      lip = Color(0xFF7F1D1D),
      standardPip = Color(0xFFFF5252),
      onePip = Color(0xFFFFCA28),
      glowRim = Color(0xFFFF5252),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_cyber_holo" -> DiceThemeColors(
      baseFace = Color(0xFF0A1D38),
      lip = Color(0xFF0284C7),
      standardPip = Color(0xFF38BDF8),
      onePip = Color(0xFF00F5D4),
      glowRim = Color(0xFF38BDF8),
      materialStyle = DiceMaterialStyle.NEON_CIRCUIT,
    )
    "dice_pearl_gold" -> DiceThemeColors(
      baseFace = Color(0xFFF6EFE0),
      lip = Color(0xFFD4A338),
      standardPip = Color(0xFF7C5313),
      onePip = Color(0xFFB71C1C),
      glowRim = Color(0xFFFFD54F),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_jade_imperial" -> DiceThemeColors(
      baseFace = Color(0xFF0E4A39),
      lip = Color(0xFF062C22),
      standardPip = Color(0xFFFFE066),
      onePip = Color(0xFF5EEAD4),
      glowRim = Color(0xFF5EEAD4),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    "dice_starlight_prism" -> DiceThemeColors(
      baseFace = Color(0xFF20134D),
      lip = Color(0xFF4C1D95),
      standardPip = Color(0xFFE879F9),
      onePip = Color(0xFFFFE066),
      glowRim = Color(0xFFE879F9),
      materialStyle = DiceMaterialStyle.METALLIC,
    )
    else -> DiceThemeColors(
      baseFace = Color(0xFFFFFCF5),
      lip = Color(0xFFE0D7BF),
      standardPip = Color(0xFF1E2448),
      onePip = Color(0xFFE53935),
    )
  }
}

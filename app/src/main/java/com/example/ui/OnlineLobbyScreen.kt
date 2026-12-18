package com.example.ui

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Intent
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
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.rounded.ArrowBack
import androidx.compose.material.icons.automirrored.rounded.Login
import androidx.compose.material.icons.rounded.Bolt
import androidx.compose.material.icons.rounded.Check
import androidx.compose.material.icons.rounded.CheckCircle
import androidx.compose.material.icons.rounded.Close
import androidx.compose.material.icons.rounded.ContentCopy
import androidx.compose.material.icons.rounded.EmojiEvents
import androidx.compose.material.icons.rounded.GroupAdd
import androidx.compose.material.icons.rounded.HourglassTop
import androidx.compose.material.icons.rounded.Lock
import androidx.compose.material.icons.rounded.MonetizationOn
import androidx.compose.material.icons.rounded.PlayArrow
import androidx.compose.material.icons.rounded.Public
import androidx.compose.material.icons.rounded.Refresh
import androidx.compose.material.icons.rounded.Share
import androidx.compose.material.icons.rounded.SmartToy
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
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
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalFocusManager
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.credentials.CredentialManager
import com.example.R
import com.example.auth.onGoogleSignInClicked
import com.example.data.FriendRecord
import com.example.data.LudoStats
import com.example.data.OnlineMember
import com.example.data.OnlineRoom
import com.example.data.RoomInviteRecord
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.security.ProductionLockdownStatus
import com.example.ui.theme.ArenaBackground
import com.example.ui.theme.ArenaBackgroundDeep
import com.example.ui.theme.ArenaOutline
import com.example.ui.theme.ArenaSurface
import com.example.ui.theme.ArenaSurfaceElevated
import com.example.ui.theme.ArenaTextPrimary
import com.example.ui.theme.ArenaTextSecondary
import com.example.ui.theme.BluePalette
import com.example.ui.theme.GoldAccent
import com.example.ui.theme.GreenPalette
import com.example.ui.theme.LudoColorfulBackground
import com.example.ui.theme.MintSuccess
import com.example.ui.theme.RedPalette
import com.example.ui.theme.palette
import com.google.firebase.auth.FirebaseUser

@Composable
fun OnlineLobbyScreen(
  currentUser: FirebaseUser?,
  onlineState: OnlineUiState,
  setupConfig: MatchConfig,
  stats: LudoStats,
  onAuthChanged: (String?) -> Unit,
  onBack: () -> Unit,
  onRefreshPublicRooms: () -> Unit,
  onRoomCodeInputChange: (String) -> Unit,
  onFindRandomMatchWithPrefs: (Int, Int) -> Unit,
  onCreateRoom: (Boolean) -> Unit,
  onJoinRoomByCode: (String) -> Unit,
  onUpdateHostRoomConfig: (publicRoom: Boolean, maxPlayers: Int, tokensPerPlayer: Int, hostColor: PlayerColor) -> Unit,
  onLeaveRoom: () -> Unit,
  onStartMatch: () -> Unit,
  onPlayerCountChange: (Int) -> Unit,
  onTokensPerPlayerChange: (Int) -> Unit,
  onHostColorSelected: (PlayerColor) -> Unit,
  tourneyState: OnlineTournamentUiState = OnlineTournamentUiState(),
  economyMessage: String? = null,
  onClearEconomyMessage: () -> Unit = {},
  onSelectOnlineSubTab: (Boolean) -> Unit = {},
  onSelectTourney: (String?) -> Unit = {},
  onTourneyJoinCodeChange: (String) -> Unit = {},
  onCreateTourney: (String, Int, Int, Int, Int, Boolean, com.example.game.LudoRules) -> Unit = { _, _, _, _, _, _, _ -> },
  onJoinTourney: (String) -> Unit = {},
  onLeaveOrCancelTourney: (String) -> Unit = {},
  onClaimCancelledRefund: (String) -> Unit = {},
  onStartTourneyBracket: (String) -> Unit = {},
  onPlayTourneyMatch: (com.example.data.OnlineTournament, String) -> Unit = { _, _ -> },
  onSyncTourneyMatch: (String, String) -> Unit = { _, _ -> },
  onClaimTourneyPayout: (String) -> Unit = {},
  onDismissTourneyMessages: () -> Unit = {},
  productionLockdownStatus: ProductionLockdownStatus = ProductionLockdownStatus(),
  rejoinableRoom: OnlineRoom? = null,
  friends: List<FriendRecord> = emptyList(),
  incomingRoomInvites: List<RoomInviteRecord> = emptyList(),
  onStartMatchWithBots: () -> Unit = {},
  onRejoinRoom: (OnlineRoom) -> Unit = {},
  onRespondRoomInvite: (RoomInviteRecord, Boolean) -> Unit = { _, _ -> },
  onOpenFriendsDialog: () -> Unit = {},
) {
  BackHandler { onBack() }

  LaunchedEffect(currentUser?.uid) {
    onAuthChanged(currentUser?.uid)
  }

  LudoColorfulBackground(
    boardThemeId = stats.equippedBoardTheme,
    contentModifier = Modifier.windowInsetsPadding(WindowInsets.safeDrawing),
  ) {
    Column(
      modifier = Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(horizontal = 20.dp, vertical = 14.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
    ) {
      Column(
        modifier = Modifier.widthIn(max = 580.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp),
      ) {
        OnlineTopBar(
          currentUser = currentUser,
          coins = stats.coins,
          showRefresh = currentUser != null && onlineState.activeRoom == null,
          onBack = onBack,
          onRefresh = onRefreshPublicRooms,
        )

        if (!economyMessage.isNullOrBlank()) {
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("online_economy_banner"),
            shape = RoundedCornerShape(16.dp),
            color = ArenaSurface,
            border = BorderStroke(1.dp, GoldAccent),
          ) {
            Row(
              modifier = Modifier.padding(horizontal = 14.dp, vertical = 10.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.spacedBy(10.dp),
            ) {
              Icon(imageVector = Icons.Rounded.MonetizationOn, contentDescription = null, tint = GoldAccent)
              Text(
                text = economyMessage,
                style = MaterialTheme.typography.bodySmall,
                color = ArenaTextPrimary,
                modifier = Modifier.weight(1f),
              )
              IconButton(onClick = onClearEconomyMessage, modifier = Modifier.size(48.dp)) {
                Icon(imageVector = Icons.Rounded.Close, contentDescription = "Dismiss coin message", tint = ArenaTextSecondary)
              }
            }
          }
        }

        if (productionLockdownStatus.blocked) {
          ProductionLockdownCard(status = productionLockdownStatus)
        }

        if (currentUser == null) {
          OnlineGoogleSignInGate(stats = stats)
        } else if (productionLockdownStatus.blocked && onlineState.activeRoom == null) {
          OutlinedButton(
            onClick = onBack,
            modifier = Modifier.fillMaxWidth().heightIn(min = 48.dp),
            shape = RoundedCornerShape(16.dp),
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Text("Back to Offline & Bluetooth", color = ArenaTextPrimary, fontWeight = FontWeight.Bold)
          }
        } else {
          key(currentUser.uid) {
            if (onlineState.activeRoom == null) {
              Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp),
              ) {
                val isCupTab = tourneyState.showCoinTournamentsTab
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectOnlineSubTab(false) }
                    .testTag("online_tab_matches"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (!isCupTab) GoldAccent else ArenaSurfaceElevated,
                  border = BorderStroke(1.dp, if (!isCupTab) GoldAccent else ArenaOutline),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.Bolt,
                      contentDescription = null,
                      tint = if (!isCupTab) Color(0xFF231900) else GoldAccent,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Random & Rooms",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (!isCupTab) Color(0xFF231900) else ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
                Surface(
                  modifier = Modifier
                    .weight(1f)
                    .heightIn(min = 48.dp)
                    .clip(RoundedCornerShape(14.dp))
                    .clickable { onSelectOnlineSubTab(true) }
                    .testTag("online_tab_tournaments"),
                  shape = RoundedCornerShape(14.dp),
                  color = if (isCupTab) GoldAccent else ArenaSurfaceElevated,
                  border = BorderStroke(1.dp, if (isCupTab) GoldAccent else ArenaOutline),
                ) {
                  Row(
                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.Center,
                  ) {
                    Icon(
                      imageVector = Icons.Rounded.EmojiEvents,
                      contentDescription = null,
                      tint = if (isCupTab) Color(0xFF231900) else GoldAccent,
                      modifier = Modifier.size(18.dp),
                    )
                    Spacer(modifier = Modifier.width(6.dp))
                    Text(
                      text = "Coin Cups",
                      style = MaterialTheme.typography.labelLarge,
                      color = if (isCupTab) Color(0xFF231900) else ArenaTextPrimary,
                      fontWeight = FontWeight.Bold,
                    )
                  }
                }
              }
            }

            if (tourneyState.showCoinTournamentsTab && onlineState.activeRoom == null) {
              OnlineTournamentTabContent(
                uid = currentUser.uid,
                stats = stats,
                tourneyState = tourneyState,
                onSelectTourney = onSelectTourney,
                onJoinCodeChange = onTourneyJoinCodeChange,
                onCreateTourney = onCreateTourney,
                onJoinTourney = onJoinTourney,
                onLeaveOrCancelTourney = onLeaveOrCancelTourney,
                onClaimCancelledRefund = onClaimCancelledRefund,
                onStartBracket = onStartTourneyBracket,
                onPlayMatch = onPlayTourneyMatch,
                onSyncMatch = onSyncTourneyMatch,
                onClaimPayout = onClaimTourneyPayout,
                onDismissMessages = onDismissTourneyMessages,
              )
            } else {
              AuthenticatedOnlineLobby(
                uid = currentUser.uid,
                onlineState = onlineState,
                setupConfig = setupConfig,
                productionLockdownBlocked = productionLockdownStatus.blocked,
                rejoinableRoom = rejoinableRoom,
                friendsCount = friends.size,
                incomingRoomInvites = incomingRoomInvites,
                onRoomCodeInputChange = onRoomCodeInputChange,
                onFindRandomMatchWithPrefs = onFindRandomMatchWithPrefs,
                onCreateRoom = onCreateRoom,
                onJoinRoomByCode = onJoinRoomByCode,
                onUpdateHostRoomConfig = onUpdateHostRoomConfig,
                onLeaveRoom = onLeaveRoom,
                onStartMatch = onStartMatch,
                onStartMatchWithBots = onStartMatchWithBots,
                onRejoinRoom = onRejoinRoom,
                onRespondRoomInvite = onRespondRoomInvite,
                onOpenFriendsDialog = onOpenFriendsDialog,
                onPlayerCountChange = onPlayerCountChange,
                onTokensPerPlayerChange = onTokensPerPlayerChange,
                onHostColorSelected = onHostColorSelected,
              )
            }
          }
        }
      }
    }
  }
}

@Composable
private fun OnlineTopBar(
  currentUser: FirebaseUser?,
  coins: Int,
  showRefresh: Boolean,
  onBack: () -> Unit,
  onRefresh: () -> Unit,
) {
  Row(
    modifier = Modifier.fillMaxWidth(),
    verticalAlignment = Alignment.CenterVertically,
    horizontalArrangement = Arrangement.SpaceBetween,
  ) {
    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(10.dp),
      modifier = Modifier.weight(1f),
    ) {
      IconButton(
        onClick = onBack,
        modifier = Modifier.size(48.dp).testTag("online_back_button"),
        colors = IconButtonDefaults.iconButtonColors(
          containerColor = ArenaSurfaceElevated,
          contentColor = ArenaTextPrimary,
        ),
      ) {
        Icon(imageVector = Icons.AutoMirrored.Rounded.ArrowBack, contentDescription = "Back to Play Hub")
      }
      Column {
        Text(
          text = stringResource(R.string.online_lobby_title),
          style = MaterialTheme.typography.headlineSmall,
          color = ArenaTextPrimary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
        Text(
          text = if (currentUser != null) "Random Match & Coin Cup: Coins • Friends: 0 Coins" else "Sign in with Google to play",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
    }

    Row(
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.spacedBy(6.dp),
    ) {
      if (currentUser != null) {
        Surface(
          shape = RoundedCornerShape(14.dp),
          color = ArenaSurfaceElevated,
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.55f)),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(4.dp),
          ) {
            Icon(
              imageVector = Icons.Rounded.MonetizationOn,
              contentDescription = "Coins",
              tint = GoldAccent,
              modifier = Modifier.size(16.dp),
            )
            Text(
              text = "$coins",
              style = MaterialTheme.typography.labelLarge,
              color = GoldAccent,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }

      if (showRefresh) {
        IconButton(
          onClick = onRefresh,
          modifier = Modifier.size(48.dp).testTag("online_refresh_button"),
          colors = IconButtonDefaults.iconButtonColors(
            containerColor = ArenaSurfaceElevated,
            contentColor = GoldAccent,
          ),
        ) {
          Icon(imageVector = Icons.Rounded.Refresh, contentDescription = "Refresh public rooms")
        }
      }
    }
  }
}

@Composable
private fun OnlineGoogleSignInGate(stats: LudoStats) {
  val context = LocalContext.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }
  var isSigningIn by remember { mutableStateOf(false) }
  var authError by remember { mutableStateOf<String?>(null) }

  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(24.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, BluePalette.primary.copy(alpha = 0.7f)),
  ) {
    Column(
      modifier = Modifier.padding(22.dp),
      horizontalAlignment = Alignment.CenterHorizontally,
      verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
      Box(
        modifier = Modifier
          .size(68.dp)
          .clip(CircleShape)
          .background(BluePalette.primary.copy(alpha = 0.2f))
          .border(2.dp, BluePalette.primary, CircleShape),
        contentAlignment = Alignment.Center,
      ) {
        Icon(
          imageVector = Icons.Rounded.Public,
          contentDescription = null,
          tint = BluePalette.highlight,
          modifier = Modifier.size(34.dp),
        )
      }
      Text(
        text = stringResource(R.string.online_sign_in_title),
        style = MaterialTheme.typography.titleLarge,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      Text(
        text = stringResource(R.string.online_sign_in_subtitle),
        style = MaterialTheme.typography.bodyMedium,
        color = ArenaTextSecondary,
      )
      Surface(
        shape = RoundedCornerShape(10.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        val profileSummary = if (stats.isBackendEconomySynced) {
          "Profile: ${stats.profileName} • ${stats.coins} Coins"
        } else {
          "Profile: ${stats.profileName}"
        }
        Text(
          text = profileSummary,
          style = MaterialTheme.typography.labelLarge,
          color = GoldAccent,
          modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
        )
      }
      if (authError != null) {
        Text(
          text = authError.orEmpty(),
          style = MaterialTheme.typography.bodySmall,
          color = RedPalette.highlight,
        )
      }
      Button(
        onClick = {
          authError = null
          isSigningIn = true
          onGoogleSignInClicked(
            context = context,
            credentialManager = credentialManager,
            onAuthSuccess = { isSigningIn = false },
            onAuthError = { msg ->
              isSigningIn = false
              authError = msg
            },
            scope = scope,
            onAuthCancelled = { isSigningIn = false },
          )
        },
        enabled = !isSigningIn,
        modifier = Modifier
          .fillMaxWidth()
          .height(54.dp)
          .testTag("online_google_signin_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
        ),
      ) {
        if (isSigningIn) {
          CircularProgressIndicator(
            modifier = Modifier.size(22.dp),
            color = Color(0xFF231900),
            strokeWidth = 2.5.dp,
          )
        } else {
          Icon(imageVector = Icons.AutoMirrored.Rounded.Login, contentDescription = null)
          Spacer(modifier = Modifier.width(8.dp))
          Text(
            text = stringResource(R.string.sign_in_with_google),
            style = MaterialTheme.typography.titleSmall,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }
}

@Composable
internal fun AuthenticatedOnlineLobby(
  uid: String,
  onlineState: OnlineUiState,
  setupConfig: MatchConfig,
  productionLockdownBlocked: Boolean,
  rejoinableRoom: OnlineRoom?,
  friendsCount: Int,
  incomingRoomInvites: List<RoomInviteRecord>,
  onRoomCodeInputChange: (String) -> Unit,
  onFindRandomMatchWithPrefs: (Int, Int) -> Unit,
  onCreateRoom: (Boolean) -> Unit,
  onJoinRoomByCode: (String) -> Unit,
  onUpdateHostRoomConfig: (Boolean, Int, Int, PlayerColor) -> Unit,
  onLeaveRoom: () -> Unit,
  onStartMatch: () -> Unit,
  onStartMatchWithBots: () -> Unit,
  onRejoinRoom: (OnlineRoom) -> Unit,
  onRespondRoomInvite: (RoomInviteRecord, Boolean) -> Unit,
  onOpenFriendsDialog: () -> Unit,
  onPlayerCountChange: (Int) -> Unit,
  onTokensPerPlayerChange: (Int) -> Unit,
  onHostColorSelected: (PlayerColor) -> Unit,
) {
  if (onlineState.errorMessage != null || onlineState.statusMessage != null) {
    val isErr = onlineState.errorMessage != null
    Surface(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(16.dp),
      color = ArenaSurface,
      border = BorderStroke(1.dp, if (isErr) RedPalette.highlight else MintSuccess.copy(alpha = 0.7f)),
    ) {
      Row(
        modifier = Modifier.padding(14.dp),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
      ) {
        Icon(
          imageVector = if (isErr) Icons.Rounded.Close else Icons.Rounded.Public,
          contentDescription = null,
          tint = if (isErr) RedPalette.highlight else MintSuccess,
          modifier = Modifier.size(20.dp),
        )
        Text(
          text = onlineState.errorMessage ?: onlineState.statusMessage.orEmpty(),
          style = MaterialTheme.typography.bodyMedium,
          color = if (isErr) RedPalette.highlight else ArenaTextPrimary,
        )
      }
    }
  }

  val activeRoom = onlineState.activeRoom
  if (activeRoom != null) {
    ActiveOnlineRoomContent(
      uid = uid,
      room = activeRoom,
      isBusy = onlineState.isBusy,
      friendsCount = friendsCount,
      onUpdateHostRoomConfig = onUpdateHostRoomConfig,
      onStartMatch = onStartMatch,
      onStartMatchWithBots = onStartMatchWithBots,
      onOpenFriendsDialog = onOpenFriendsDialog,
      onLeaveRoom = onLeaveRoom,
    )
    return
  }

  if (rejoinableRoom != null) {
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("online_rejoin_room_card"),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.4.dp, MintSuccess.copy(alpha = 0.85f)),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Active Online Match in Progress (${rejoinableRoom.roomCode})",
          style = MaterialTheme.typography.titleSmall,
          color = MintSuccess,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Reconnect within the 60s grace window to resume your match without forfeiting.",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        Button(
          onClick = { onRejoinRoom(rejoinableRoom) },
          enabled = !onlineState.isBusy && !productionLockdownBlocked,
          modifier = Modifier
            .fillMaxWidth()
            .heightIn(min = 48.dp)
            .testTag("online_rejoin_room_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = MintSuccess, contentColor = Color(0xFF06210E)),
        ) {
          Text("Rejoin Match", fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  if (incomingRoomInvites.isNotEmpty()) {
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(18.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.2.dp, GoldAccent.copy(alpha = 0.8f)),
    ) {
      Column(
        modifier = Modifier.padding(14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
      ) {
        Text(
          text = "Friend Room Invites (${incomingRoomInvites.size})",
          style = MaterialTheme.typography.titleSmall,
          color = GoldAccent,
          fontWeight = FontWeight.Bold,
        )
        incomingRoomInvites.forEach { inv ->
          Surface(
            modifier = Modifier
              .fillMaxWidth()
              .testTag("online_room_invite_card_${inv.roomCode}"),
            shape = RoundedCornerShape(12.dp),
            color = ArenaSurfaceElevated,
            border = BorderStroke(1.dp, ArenaOutline),
          ) {
            Row(
              modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
              verticalAlignment = Alignment.CenterVertically,
              horizontalArrangement = Arrangement.SpaceBetween,
            ) {
              Column(modifier = Modifier.weight(1f)) {
                Text(
                  text = "${inv.fromName} invited you",
                  style = MaterialTheme.typography.labelLarge,
                  color = ArenaTextPrimary,
                  fontWeight = FontWeight.Bold,
                )
                Text(
                  text = "Room ${inv.roomCode} • ${inv.maxPlayers}P",
                  style = MaterialTheme.typography.labelSmall,
                  color = GoldAccent,
                )
              }
              Row(horizontalArrangement = Arrangement.spacedBy(4.dp)) {
                IconButton(
                  onClick = { onRespondRoomInvite(inv, false) },
                  enabled = !onlineState.isBusy,
                  modifier = Modifier.size(48.dp),
                ) {
                  Icon(imageVector = Icons.Rounded.Close, contentDescription = "Decline invite", tint = RedPalette.highlight)
                }
                IconButton(
                  onClick = { onRespondRoomInvite(inv, true) },
                  enabled = !onlineState.isBusy && !productionLockdownBlocked,
                  modifier = Modifier.size(48.dp),
                  colors = IconButtonDefaults.iconButtonColors(containerColor = MintSuccess, contentColor = Color(0xFF06210E)),
                ) {
                  Icon(imageVector = Icons.Rounded.Check, contentDescription = "Join invited room")
                }
              }
            }
          }
        }
      }
    }
  }

  var publicRoomToggle by remember { mutableStateOf(true) }
  var randomPrefPlayers by remember(setupConfig.playerCount) {
    mutableStateOf(setupConfig.playerCount.coerceIn(2, 4))
  }
  var randomPrefTokens by remember(setupConfig.rules.tokensPerPlayer) {
    mutableStateOf(setupConfig.rules.tokensPerPlayer.coerceIn(1, 4))
  }
  val focusManager = LocalFocusManager.current
  val hostColor = setupConfig.seats.firstOrNull()?.color ?: PlayerColor.RED

  // Random Matchmaking Card (Firebase-Hosted)
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.8f)),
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
        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
          Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null, tint = GoldAccent)
          Text(
            text = stringResource(R.string.online_quick_match),
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = GoldAccent.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
        ) {
          Text(
            text = "RANKED & COINS",
            style = MaterialTheme.typography.labelSmall,
            color = GoldAccent,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
      Text(
        text = "1st +100 • 2nd +40 • 3rd +10 • 4th 0 Coins\n+15 First Opening  •  +25 First Home  •  Earns Rank Trophies",
        style = MaterialTheme.typography.bodySmall,
        color = ArenaTextSecondary,
      )

      Text(text = "Match Size", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(2, 3, 4).forEach { count ->
          val selected = randomPrefPlayers == count
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { randomPrefPlayers = count }
              .testTag("random_pref_players_$count"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "${count}P",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Text(text = "Tokens Per Player", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
      Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        listOf(1, 2, 3, 4).forEach { tokens ->
          val selected = randomPrefTokens == tokens
          Surface(
            modifier = Modifier
              .weight(1f)
              .heightIn(min = 48.dp)
              .clip(RoundedCornerShape(12.dp))
              .clickable { randomPrefTokens = tokens }
              .testTag("random_pref_tokens_$tokens"),
            shape = RoundedCornerShape(12.dp),
            color = if (selected) GoldAccent else ArenaSurfaceElevated,
            border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
          ) {
            Box(contentAlignment = Alignment.Center) {
              Text(
                text = "$tokens",
                style = MaterialTheme.typography.labelLarge,
                color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
                fontWeight = FontWeight.Bold,
              )
            }
          }
        }
      }

      Text(
        text = "Colors assigned randomly on match start • Auto-connects via Firebase",
        style = MaterialTheme.typography.labelSmall,
        color = MintSuccess,
      )

      Button(
        onClick = { onFindRandomMatchWithPrefs(randomPrefPlayers, randomPrefTokens) },
        enabled = !onlineState.isBusy && !productionLockdownBlocked,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("online_quick_match_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
      ) {
        if (onlineState.isBusy) {
          CircularProgressIndicator(modifier = Modifier.size(20.dp), color = Color(0xFF231900), strokeWidth = 2.dp)
        } else {
          Icon(imageVector = Icons.Rounded.Bolt, contentDescription = null)
          Spacer(modifier = Modifier.width(6.dp))
          Text("Find Random Match", style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  // Create Room Card
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(
      modifier = Modifier.padding(18.dp),
      verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
      Column(verticalArrangement = Arrangement.spacedBy(2.dp)) {
        Text(
          text = "Host Friends Room",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "Casual / Unranked — Invite friends (No Coins or Rank Trophies)",
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
      }
      OnlineRoomSetupControls(
        publicRoom = publicRoomToggle,
        maxPlayers = setupConfig.playerCount,
        minPlayers = 2,
        tokensPerPlayer = setupConfig.rules.tokensPerPlayer,
        hostColor = hostColor,
        onPublicRoomChanged = { publicRoomToggle = it },
        onPlayerCountChanged = onPlayerCountChange,
        onTokensChanged = onTokensPerPlayerChange,
        onHostColorChanged = onHostColorSelected,
      )
      Button(
        onClick = { onCreateRoom(publicRoomToggle) },
        enabled = !onlineState.isBusy && !productionLockdownBlocked,
        modifier = Modifier
          .fillMaxWidth()
          .height(52.dp)
          .testTag("online_create_room_button"),
        shape = RoundedCornerShape(16.dp),
        colors = ButtonDefaults.buttonColors(containerColor = BluePalette.primary, contentColor = Color.White),
      ) {
        Icon(imageVector = Icons.Rounded.GroupAdd, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.online_create_room), style = MaterialTheme.typography.titleSmall, fontWeight = FontWeight.Bold)
      }
    }
  }

  // Join by Room Code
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
        text = "Join by Room Code",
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
          value = onlineState.roomCodeInput,
          onValueChange = onRoomCodeInputChange,
          label = { Text("Room Code") },
          placeholder = { Text("e.g. K7M9P2") },
          singleLine = true,
          keyboardOptions = KeyboardOptions(
            capitalization = KeyboardCapitalization.Characters,
            imeAction = ImeAction.Done,
          ),
          keyboardActions = KeyboardActions(
            onDone = {
              focusManager.clearFocus()
              if (onlineState.roomCodeInput.length >= 4) onJoinRoomByCode(onlineState.roomCodeInput)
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
          modifier = Modifier.weight(1f).testTag("online_room_code_input"),
        )
        Button(
          onClick = {
            focusManager.clearFocus()
            onJoinRoomByCode(onlineState.roomCodeInput)
          },
          enabled = !onlineState.isBusy && !productionLockdownBlocked && onlineState.roomCodeInput.trim().length >= 4,
          modifier = Modifier.height(54.dp).testTag("online_join_code_button"),
          shape = RoundedCornerShape(14.dp),
          colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
        ) {
          Text(stringResource(R.string.online_join_code), style = MaterialTheme.typography.labelLarge, fontWeight = FontWeight.Bold)
        }
      }
    }
  }

  // Open Public Rooms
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
        text = "Open Public Rooms",
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      when {
        onlineState.isLoadingPublicRooms -> {
          Row(
            modifier = Modifier.fillMaxWidth().padding(vertical = 8.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.spacedBy(10.dp),
          ) {
            CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldAccent, strokeWidth = 2.dp)
            Text("Searching live public rooms…", style = MaterialTheme.typography.bodySmall, color = ArenaTextSecondary)
          }
        }
        onlineState.publicRooms.isEmpty() -> {
          Text(
            text = "No open public rooms right now. Create a Public room or tap Random Match!",
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }
        else -> {
          onlineState.publicRooms.forEach { room ->
            Surface(
              modifier = Modifier
                .fillMaxWidth()
                .heightIn(min = 58.dp)
                .clip(RoundedCornerShape(14.dp))
                .clickable(enabled = !onlineState.isBusy) { onJoinRoomByCode(room.roomCode) }
                .testTag("online_public_room_${room.roomCode}"),
              shape = RoundedCornerShape(14.dp),
              color = ArenaSurfaceElevated,
              border = BorderStroke(1.dp, ArenaOutline),
            ) {
              Row(
                modifier = Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 10.dp),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween,
              ) {
                Column(modifier = Modifier.weight(1f)) {
                  Text(
                    text = "${room.hostName}  •  ${room.roomCode}",
                    style = MaterialTheme.typography.titleSmall,
                    color = ArenaTextPrimary,
                    fontWeight = FontWeight.SemiBold,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis,
                  )
                  Text(
                    text = "${room.members.size}/${room.maxPlayers} Players  •  ${room.rules.tokensPerPlayer} Tokens",
                    style = MaterialTheme.typography.labelSmall,
                    color = ArenaTextSecondary,
                  )
                }
                Text(
                  text = "Join",
                  style = MaterialTheme.typography.labelLarge,
                  color = GoldAccent,
                  fontWeight = FontWeight.Bold,
                )
              }
            }
          }
        }
      }
    }
  }
}

@Composable
private fun ActiveOnlineRoomContent(
  uid: String,
  room: OnlineRoom,
  isBusy: Boolean,
  friendsCount: Int,
  onUpdateHostRoomConfig: (Boolean, Int, Int, PlayerColor) -> Unit,
  onStartMatch: () -> Unit,
  onStartMatchWithBots: () -> Unit,
  onOpenFriendsDialog: () -> Unit,
  onLeaveRoom: () -> Unit,
) {
  val context = LocalContext.current
  val isHost = room.hostUid == uid

  val waitAnchorMs = remember(room.roomCode, room.createdAtMs) {
    if (room.createdAtMs > 0L) room.createdAtMs else System.currentTimeMillis()
  }
  var remainingBotWaitSec by remember(room.roomCode, waitAnchorMs) {
    val remMs = (waitAnchorMs + 20_000L - System.currentTimeMillis()).coerceAtLeast(0L)
    mutableLongStateOf((remMs + 999L) / 1000L)
  }
  var autoTriggeredBotsForCode by remember(room.roomCode) { mutableStateOf<String?>(null) }

  LaunchedEffect(room.roomCode, room.status, room.members.size, isHost, waitAnchorMs) {
    if (room.isQuickMatch && room.status == "waiting" && isHost && room.members.size < room.maxPlayers) {
      while (true) {
        val remMs = (waitAnchorMs + 20_000L - System.currentTimeMillis()).coerceAtLeast(0L)
        val sec = (remMs + 999L) / 1000L
        remainingBotWaitSec = sec
        if (sec <= 0L) {
          if (autoTriggeredBotsForCode != room.roomCode && !isBusy) {
            autoTriggeredBotsForCode = room.roomCode
            onStartMatchWithBots()
          }
          break
        }
        kotlinx.coroutines.delay(1000L)
      }
    }
  }

  if (room.isQuickMatch) {
    // Firebase-Hosted Random Matchmaking Radar (20s bot backfill enabled)
    Card(
      modifier = Modifier
        .fillMaxWidth()
        .testTag("random_matchmaking_radar"),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, GoldAccent.copy(alpha = 0.8f)),
    ) {
      Column(
        modifier = Modifier.padding(20.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
      ) {
        Box(
          modifier = Modifier
            .size(64.dp)
            .clip(CircleShape)
            .background(GoldAccent.copy(alpha = 0.16f))
            .border(2.dp, GoldAccent, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          CircularProgressIndicator(
            modifier = Modifier.size(46.dp),
            color = GoldAccent,
            strokeWidth = 3.dp,
          )
          Icon(
            imageVector = Icons.Rounded.Public,
            contentDescription = "Matchmaking radar",
            tint = GoldAccent,
            modifier = Modifier.size(22.dp),
          )
        }
        Text(
          text = "Searching for compatible players…",
          style = MaterialTheme.typography.titleMedium,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.Bold,
        )
        Text(
          text = "${room.members.size}/${room.maxPlayers} Matched  •  ${room.rules.tokensPerPlayer} Tokens  •  Ranked & Coins",
          style = MaterialTheme.typography.labelLarge,
          color = GoldAccent,
        )
        Text(
          text = if (isHost && room.members.size < room.maxPlayers) {
            if (remainingBotWaitSec > 0L) {
              "Bot backfill unlocks in ${remainingBotWaitSec}s if seats remain open."
            } else {
              "Matchmaking wait elapsed — ready to fill empty seats with Royal Bots."
            }
          } else {
            "Hosted automatically by Firebase. Colors are assigned randomly when players connect."
          },
          style = MaterialTheme.typography.bodySmall,
          color = ArenaTextSecondary,
        )
        if (isHost && room.members.size < room.maxPlayers && remainingBotWaitSec <= 0L) {
          Button(
            onClick = onStartMatchWithBots,
            enabled = !isBusy,
            modifier = Modifier
              .fillMaxWidth()
              .heightIn(min = 48.dp)
              .testTag("online_start_with_bots_button"),
            shape = RoundedCornerShape(14.dp),
            colors = ButtonDefaults.buttonColors(containerColor = GoldAccent, contentColor = Color(0xFF231900)),
          ) {
            Icon(imageVector = Icons.Rounded.SmartToy, contentDescription = null)
            Spacer(modifier = Modifier.width(8.dp))
            Text("Fill Empty Seats with Bots", fontWeight = FontWeight.Bold)
          }
        }
      }
    }
  } else {
    // Room Code Banner (Friends / Tournament Rooms only)
    Card(
      modifier = Modifier.fillMaxWidth(),
      shape = RoundedCornerShape(22.dp),
      colors = CardDefaults.cardColors(containerColor = ArenaSurface),
      border = BorderStroke(1.5.dp, MintSuccess.copy(alpha = 0.7f)),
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
          Column {
            Text(
              text = "ROOM CODE",
              style = MaterialTheme.typography.labelSmall,
              color = ArenaTextSecondary,
            )
            Text(
              text = room.roomCode,
              style = MaterialTheme.typography.headlineMedium,
              color = GoldAccent,
              fontWeight = FontWeight.ExtraBold,
            )
          }
          Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
            IconButton(
              onClick = {
                val cm = context.getSystemService(ClipboardManager::class.java)
                cm?.setPrimaryClip(ClipData.newPlainText("Room Code", room.roomCode))
              },
              modifier = Modifier.size(48.dp).testTag("online_copy_code_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = GoldAccent,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.ContentCopy, contentDescription = "Copy room code")
            }
            IconButton(
              onClick = {
                val share = Intent(Intent.ACTION_SEND).apply {
                  type = "text/plain"
                  putExtra(Intent.EXTRA_TEXT, "Join my Ludo Royale match! Room code: ${room.roomCode}")
                }
                context.startActivity(Intent.createChooser(share, "Invite Players"))
              },
              modifier = Modifier.size(48.dp).testTag("online_share_code_button"),
              colors = IconButtonDefaults.iconButtonColors(
                containerColor = ArenaSurfaceElevated,
                contentColor = BluePalette.highlight,
              ),
            ) {
              Icon(imageVector = Icons.Rounded.Share, contentDescription = "Share room code")
            }
          }
        }
        val modeBanner = when {
          room.isTournamentMatch ->
            "Coin Cup Duel • ${room.tournamentId} (${room.tournamentMatchId})  •  ${room.rules.tokensPerPlayer} Tokens"
          else ->
            "Friends Room (${if (room.publicRoom) "Public" else "Private"} • Unranked • 0 Coins)  •  ${room.maxPlayers}P  •  ${room.rules.tokensPerPlayer} Tokens"
        }
        Text(
          text = modeBanner,
          style = MaterialTheme.typography.labelMedium,
          color = if (room.isCoinRankedMatch) GoldAccent else ArenaTextSecondary,
        )
      }
    }

    if (isHost && !room.isTournamentMatch) {
      Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(22.dp),
        colors = CardDefaults.cardColors(containerColor = ArenaSurface),
        border = BorderStroke(1.dp, ArenaOutline),
      ) {
        Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(12.dp)) {
          Text(
            text = "Host Room Settings",
            style = MaterialTheme.typography.titleMedium,
            color = ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
          OnlineRoomSetupControls(
            publicRoom = room.publicRoom,
            maxPlayers = room.maxPlayers,
            minPlayers = maxOf(2, room.members.size),
            tokensPerPlayer = room.rules.tokensPerPlayer,
            hostColor = room.hostColor,
            showVisibilityToggle = !room.isTournamentMatch,
            onPublicRoomChanged = { onUpdateHostRoomConfig(it, room.maxPlayers, room.rules.tokensPerPlayer, room.hostColor) },
            onPlayerCountChanged = { onUpdateHostRoomConfig(room.publicRoom, it, room.rules.tokensPerPlayer, room.hostColor) },
            onTokensChanged = { onUpdateHostRoomConfig(room.publicRoom, room.maxPlayers, it, room.hostColor) },
            onHostColorChanged = { onUpdateHostRoomConfig(room.publicRoom, room.maxPlayers, room.rules.tokensPerPlayer, it) },
          )
        }
      }
    }
  }

  // Roster
  Card(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(22.dp),
    colors = CardDefaults.cardColors(containerColor = ArenaSurface),
    border = BorderStroke(1.dp, ArenaOutline),
  ) {
    Column(modifier = Modifier.padding(18.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
      Text(
        text = if (room.isQuickMatch) {
          "Matched Players (${room.members.size}/${room.maxPlayers})"
        } else {
          "Players in Lobby (${room.members.size}/${room.maxPlayers})"
        },
        style = MaterialTheme.typography.titleMedium,
        color = ArenaTextPrimary,
        fontWeight = FontWeight.Bold,
      )
      room.members.forEachIndexed { idx, member ->
        OnlineMemberRow(member = member, isHostSeat = !room.isQuickMatch && idx == 0, isSelf = member.uid == uid)
      }
      if (room.members.size < room.maxPlayers) {
        Row(
          modifier = Modifier.padding(top = 4.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(8.dp),
        ) {
          Icon(imageVector = Icons.Rounded.HourglassTop, contentDescription = null, tint = ArenaTextSecondary, modifier = Modifier.size(16.dp))
          Text(
            text = if (room.isQuickMatch) {
              "Waiting for ${room.maxPlayers - room.members.size} more player(s)… Match starts automatically once paired."
            } else if (room.members.size < 2) {
              "Waiting for at least 1 more player to join…"
            } else {
              val botsCount = room.maxPlayers - room.members.size
              "$botsCount open seat${if (botsCount == 1) "" else "s"} will be filled by Bots when started."
            },
            style = MaterialTheme.typography.bodySmall,
            color = ArenaTextSecondary,
          )
        }
      }
    }
  }

  if (!room.isQuickMatch && room.members.size < room.maxPlayers && !room.isTournamentMatch) {
    OutlinedButton(
      onClick = onOpenFriendsDialog,
      enabled = !isBusy,
      modifier = Modifier
        .fillMaxWidth()
        .heightIn(min = 48.dp)
        .testTag("online_invite_friend_button"),
      shape = RoundedCornerShape(14.dp),
      border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.7f)),
      colors = ButtonDefaults.outlinedButtonColors(contentColor = GoldAccent),
    ) {
      Icon(imageVector = Icons.Rounded.GroupAdd, contentDescription = null)
      Spacer(modifier = Modifier.width(8.dp))
      Text(
        text = if (friendsCount > 0) "Invite Friend ($friendsCount)" else "Add & Invite Friends",
        fontWeight = FontWeight.Bold,
      )
    }
  }

  if (!room.isQuickMatch) {
    if (isHost) {
      Button(
        onClick = onStartMatch,
        enabled = !isBusy && room.members.size >= 2,
        modifier = Modifier
          .fillMaxWidth()
          .height(56.dp)
          .testTag("online_start_match_button"),
        shape = RoundedCornerShape(18.dp),
        colors = ButtonDefaults.buttonColors(
          containerColor = GoldAccent,
          contentColor = Color(0xFF231900),
          disabledContainerColor = ArenaSurfaceElevated,
          disabledContentColor = ArenaTextSecondary,
        ),
      ) {
        Icon(imageVector = Icons.Rounded.PlayArrow, contentDescription = null)
        Spacer(modifier = Modifier.width(8.dp))
        Text(stringResource(R.string.online_start_match), style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold)
      }
    } else {
      Surface(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(16.dp),
        color = ArenaSurfaceElevated,
        border = BorderStroke(1.dp, GoldAccent.copy(alpha = 0.5f)),
      ) {
        Row(
          modifier = Modifier.padding(16.dp),
          verticalAlignment = Alignment.CenterVertically,
          horizontalArrangement = Arrangement.spacedBy(10.dp),
        ) {
          CircularProgressIndicator(modifier = Modifier.size(18.dp), color = GoldAccent, strokeWidth = 2.dp)
          Text(
            text = "Waiting for ${room.hostName} to press Start Online Match…",
            style = MaterialTheme.typography.bodyMedium,
            color = GoldAccent,
          )
        }
      }
    }
  }

  OutlinedButton(
    onClick = onLeaveRoom,
    modifier = Modifier
      .fillMaxWidth()
      .heightIn(min = 50.dp)
      .testTag("online_leave_room_button"),
    shape = RoundedCornerShape(16.dp),
    border = BorderStroke(1.dp, RedPalette.primary.copy(alpha = 0.6f)),
    colors = ButtonDefaults.outlinedButtonColors(
      containerColor = RedPalette.primary.copy(alpha = 0.14f),
      contentColor = RedPalette.highlight,
    ),
  ) {
    val leaveLabel = when {
      room.isQuickMatch -> "Cancel Search"
      isHost -> stringResource(R.string.online_close_room)
      else -> stringResource(R.string.online_leave_room)
    }
    Text(
      text = leaveLabel,
      style = MaterialTheme.typography.labelLarge,
      fontWeight = FontWeight.Bold,
    )
  }
}

@Composable
private fun OnlineRoomSetupControls(
  publicRoom: Boolean,
  maxPlayers: Int,
  minPlayers: Int,
  tokensPerPlayer: Int,
  hostColor: PlayerColor,
  showVisibilityToggle: Boolean = true,
  onPublicRoomChanged: (Boolean) -> Unit,
  onPlayerCountChanged: (Int) -> Unit,
  onTokensChanged: (Int) -> Unit,
  onHostColorChanged: (PlayerColor) -> Unit,
) {
  if (showVisibilityToggle) {
    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
      listOf(true to "Public", false to "Private").forEach { (isPub, label) ->
        val selected = publicRoom == isPub
        Surface(
          modifier = Modifier
            .weight(1f)
            .heightIn(min = 48.dp)
            .clip(RoundedCornerShape(12.dp))
            .clickable { onPublicRoomChanged(isPub) },
          shape = RoundedCornerShape(12.dp),
          color = if (selected) BluePalette.primary else ArenaSurfaceElevated,
          border = BorderStroke(1.dp, if (selected) BluePalette.highlight else ArenaOutline),
        ) {
          Row(
            modifier = Modifier.padding(horizontal = 10.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.Center,
            verticalAlignment = Alignment.CenterVertically,
          ) {
            Icon(
              imageVector = if (isPub) Icons.Rounded.Public else Icons.Rounded.Lock,
              contentDescription = null,
              tint = if (selected) Color.White else ArenaTextSecondary,
              modifier = Modifier.size(16.dp),
            )
            Spacer(modifier = Modifier.width(6.dp))
            Text(
              text = label,
              style = MaterialTheme.typography.labelLarge,
              color = if (selected) Color.White else ArenaTextPrimary,
              fontWeight = FontWeight.Bold,
            )
          }
        }
      }
    }
  }

  Text(text = "Players", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf(2, 3, 4).forEach { count ->
      val selected = maxPlayers == count
      val allowed = count >= minPlayers
      Surface(
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable(enabled = allowed) { onPlayerCountChanged(count) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) GoldAccent else ArenaSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "${count}P",
            style = MaterialTheme.typography.labelLarge,
            color = when {
              selected -> Color(0xFF231900)
              !allowed -> ArenaTextSecondary.copy(alpha = 0.4f)
              else -> ArenaTextPrimary
            },
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  Text(text = "Tokens Per Player", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    listOf(1, 2, 3, 4).forEach { count ->
      val selected = tokensPerPlayer == count
      Surface(
        modifier = Modifier
          .weight(1f)
          .heightIn(min = 48.dp)
          .clip(RoundedCornerShape(12.dp))
          .clickable { onTokensChanged(count) },
        shape = RoundedCornerShape(12.dp),
        color = if (selected) GoldAccent else ArenaSurfaceElevated,
        border = BorderStroke(1.dp, if (selected) GoldAccent else ArenaOutline),
      ) {
        Box(contentAlignment = Alignment.Center) {
          Text(
            text = "$count",
            style = MaterialTheme.typography.labelLarge,
            color = if (selected) Color(0xFF231900) else ArenaTextPrimary,
            fontWeight = FontWeight.Bold,
          )
        }
      }
    }
  }

  Text(text = "Host Color (${hostColor.displayName})", style = MaterialTheme.typography.labelLarge, color = ArenaTextSecondary)
  Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
    PlayerColor.ALL_COLORS.forEach { color ->
      val pal = color.palette()
      val selected = color == hostColor
      Box(
        modifier = Modifier
          .size(48.dp)
          .clip(CircleShape)
          .background(pal.primary)
          .border(
            width = if (selected) 3.dp else 1.dp,
            color = if (selected) GoldAccent else Color.White.copy(alpha = 0.35f),
            shape = CircleShape,
          )
          .clickable { onHostColorChanged(color) },
        contentAlignment = Alignment.Center,
      ) {
        if (selected) {
          Icon(
            imageVector = Icons.Rounded.CheckCircle,
            contentDescription = "${color.displayName} selected",
            tint = Color.White,
            modifier = Modifier.size(20.dp),
          )
        }
      }
    }
  }
}

@Composable
private fun OnlineMemberRow(
  member: OnlineMember,
  isHostSeat: Boolean,
  isSelf: Boolean,
) {
  val pal = member.color.palette()
  val (avatarIcon, avatarColor) = AVATAR_ICONS[member.avatarId.coerceIn(AVATAR_ICONS.indices)]
  val avatarPal = avatarColor.palette()
  Surface(
    modifier = Modifier.fillMaxWidth(),
    shape = RoundedCornerShape(14.dp),
    color = ArenaSurfaceElevated,
    border = BorderStroke(1.dp, pal.primary.copy(alpha = 0.55f)),
  ) {
    Row(
      modifier = Modifier.fillMaxWidth().padding(horizontal = 12.dp, vertical = 10.dp),
      verticalAlignment = Alignment.CenterVertically,
      horizontalArrangement = Arrangement.SpaceBetween,
    ) {
      Row(
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(10.dp),
        modifier = Modifier.weight(1f),
      ) {
        Box(
          modifier = Modifier
            .size(34.dp)
            .clip(CircleShape)
            .background(avatarPal.primary)
            .border(1.5.dp, pal.primary, CircleShape),
          contentAlignment = Alignment.Center,
        ) {
          Icon(imageVector = avatarIcon, contentDescription = null, tint = avatarPal.onPrimary, modifier = Modifier.size(18.dp))
        }
        Text(
          text = if (isSelf) "${member.name} (You)" else member.name,
          style = MaterialTheme.typography.titleSmall,
          color = ArenaTextPrimary,
          fontWeight = FontWeight.SemiBold,
          maxLines = 1,
          overflow = TextOverflow.Ellipsis,
        )
      }
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
        Box(
          modifier = Modifier
            .size(14.dp)
            .clip(CircleShape)
            .background(pal.primary)
            .border(1.dp, Color.White, CircleShape),
        )
        Surface(
          shape = RoundedCornerShape(8.dp),
          color = if (isHostSeat) GoldAccent.copy(alpha = 0.16f) else GreenPalette.primary.copy(alpha = 0.18f),
          border = BorderStroke(1.dp, if (isHostSeat) GoldAccent.copy(alpha = 0.6f) else MintSuccess.copy(alpha = 0.6f)),
        ) {
          Text(
            text = if (isHostSeat) "Host" else "Ready",
            style = MaterialTheme.typography.labelSmall,
            color = if (isHostSeat) GoldAccent else MintSuccess,
            fontWeight = FontWeight.Bold,
            modifier = Modifier.padding(horizontal = 8.dp, vertical = 3.dp),
          )
        }
      }
    }
  }
}

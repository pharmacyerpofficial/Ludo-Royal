package com.example

import android.app.Activity
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.SystemBarStyle
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.ads.AdMobManager
import com.example.auth.attemptAutoSignIn
import com.example.auth.authStateFlow
import com.example.data.LeaderboardRepository
import com.example.data.ShopCategory
import com.example.game.LudoRules
import com.example.security.configureAppCheck
import com.example.ui.AdminConsoleScreen
import com.example.ui.AppOpeningSplash
import com.example.ui.AppScreen
import com.example.ui.BluetoothLobbyScreen
import com.example.ui.CustomRulesScreen
import com.example.ui.FriendsAndInvitesDialog
import com.example.ui.GameScreen
import com.example.ui.HubTab
import com.example.ui.LudoViewModel
import com.example.ui.MatchReplayScreen
import com.example.ui.OfflineSetupScreen
import com.example.ui.OnlineLobbyScreen
import com.example.ui.PlayHubScreen
import com.example.ui.ProfileCustomizationScreen
import com.example.ui.RulesDialog
import com.example.ui.TokenCustomizationScreen
import com.example.ui.TournamentScreen
import com.example.ui.WelcomeScreen
import com.example.ui.rememberModalDismissGuard
import com.example.ui.theme.LocalUiBubblePop
import com.example.ui.theme.LudoRoyaleTheme
import com.google.firebase.Firebase
import com.google.firebase.auth.auth

class MainActivity : ComponentActivity() {
  override fun onCreate(savedInstanceState: Bundle?) {
    super.onCreate(savedInstanceState)
    configureAppCheck(this, intent)
    AdMobManager.initialize(this)
    enableEdgeToEdge(
      statusBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
      navigationBarStyle = SystemBarStyle.dark(android.graphics.Color.TRANSPARENT),
    )
    setContent {
      LudoRoyaleTheme {
        LudoRoyaleApp()
      }
    }
  }
}

@Composable
fun LudoRoyaleApp(
  viewModel: LudoViewModel = viewModel(),
) {
  val context = LocalContext.current
  val lifecycleOwner = LocalLifecycleOwner.current
  val scope = rememberCoroutineScope()
  val credentialManager = remember(context) { CredentialManager.create(context) }

  val auth = Firebase.auth
  val currentUser by remember(auth) { auth.authStateFlow() }
    .collectAsStateWithLifecycle(initialValue = auth.currentUser)

  val screen by viewModel.screen.collectAsStateWithLifecycle()
  val hubTab by viewModel.hubTab.collectAsStateWithLifecycle()
  val setupConfig by viewModel.setupConfig.collectAsStateWithLifecycle()
  val gameState by viewModel.gameState.collectAsStateWithLifecycle()
  val stats by viewModel.stats.collectAsStateWithLifecycle()
  val bluetoothState by viewModel.bluetoothState.collectAsStateWithLifecycle()
  val onlineState by viewModel.onlineState.collectAsStateWithLifecycle()
  val onlineTournamentState by viewModel.onlineTournamentState.collectAsStateWithLifecycle()
  val economyMessage by viewModel.economyMessage.collectAsStateWithLifecycle()
  val lastReplay by viewModel.lastReplay.collectAsStateWithLifecycle()
  val recentReplays by viewModel.recentReplays.collectAsStateWithLifecycle()
  val selectedReplay by viewModel.selectedReplay.collectAsStateWithLifecycle()
  val topLeaderboardEntries by viewModel.topLeaderboardEntries.collectAsStateWithLifecycle()
  val tournamentSetup by viewModel.tournamentSetup.collectAsStateWithLifecycle()
  val tournamentState by viewModel.tournamentState.collectAsStateWithLifecycle()
  val isSimulatingTournamentMatch by viewModel.isSimulatingTournamentMatch.collectAsStateWithLifecycle()
  val bluetoothTournamentSetup by viewModel.bluetoothTournamentSetup.collectAsStateWithLifecycle()
  val bluetoothTournamentState by viewModel.bluetoothTournamentState.collectAsStateWithLifecycle()
  val isSimulatingBluetoothTournamentMatch by viewModel.isSimulatingBluetoothTournamentMatch.collectAsStateWithLifecycle()
  val profileReturnScreen by viewModel.profileReturnScreen.collectAsStateWithLifecycle()
  val tokenReturnScreen by viewModel.tokenReturnScreen.collectAsStateWithLifecycle()
  val isBackendAdminVerified by viewModel.isBackendAdminVerified.collectAsStateWithLifecycle()
  val adConfig by viewModel.adConfig.collectAsStateWithLifecycle()
  val rewardedAdReady by viewModel.rewardedAdReady.collectAsStateWithLifecycle()
  val isWatchingRewardedAd by viewModel.isWatchingRewardedAd.collectAsStateWithLifecycle()
  val productionLockdownStatus by viewModel.productionLockdownStatus.collectAsStateWithLifecycle()
  val liveOpsBanner by viewModel.liveOpsBanner.collectAsStateWithLifecycle()
  val inboxItems by viewModel.inboxItems.collectAsStateWithLifecycle()
  val unreadInboxCount by viewModel.unreadInboxCount.collectAsStateWithLifecycle()
  val seasonRecap by viewModel.seasonRecap.collectAsStateWithLifecycle()
  val showSeasonRecapDialog by viewModel.showSeasonRecapDialog.collectAsStateWithLifecycle()
  val friends by viewModel.friends.collectAsStateWithLifecycle()
  val friendRequests by viewModel.friendRequests.collectAsStateWithLifecycle()
  val incomingRoomInvites by viewModel.incomingRoomInvites.collectAsStateWithLifecycle()
  val rejoinableRoom by viewModel.rejoinableRoom.collectAsStateWithLifecycle()
  val roomChatEvents by viewModel.roomChatEvents.collectAsStateWithLifecycle()
  val socialBusy by viewModel.socialBusy.collectAsStateWithLifecycle()
  val socialStatusMessage by viewModel.socialStatusMessage.collectAsStateWithLifecycle()
  val playerSearchResults by viewModel.playerSearchResults.collectAsStateWithLifecycle()
  val playerSearchBusy by viewModel.playerSearchBusy.collectAsStateWithLifecycle()
  val clubsSnapshot by viewModel.clubsSnapshot.collectAsStateWithLifecycle()
  val clubsBusy by viewModel.clubsBusy.collectAsStateWithLifecycle()
  val clubsStatusMessage by viewModel.clubsStatusMessage.collectAsStateWithLifecycle()
  val isRematchLoading by viewModel.isRematchLoading.collectAsStateWithLifecycle()
  var showOnlineFriendsDialog by remember { mutableStateOf(false) }

  LaunchedEffect(currentUser?.uid) {
    viewModel.onAuthUserChanged(currentUser?.uid)
  }

  LaunchedEffect(Unit) {
    attemptAutoSignIn(
      context = context,
      credentialManager = credentialManager,
      onAuthSuccess = {},
      onUnauthenticated = {},
      scope = scope,
    )
  }

  val signedInUser = currentUser
  if (signedInUser != null) {
    val leaderboardRepository = remember(signedInUser.uid) {
      LeaderboardRepository(context.applicationContext)
    }
    LaunchedEffect(
      signedInUser.uid,
      stats.profileName,
      stats.avatarId,
      stats.gamesPlayed,
      stats.gamesWon,
      stats.totalCaptures,
      stats.totalSixes,
      stats.equippedBoardTheme,
      stats.equippedDiceTheme,
      stats.equippedTokenStyle,
      stats.equippedBadgeId,
      stats.seasonKey,
      stats.seasonCarryoverTrophies,
    ) {
      viewModel.syncSignedInUserProfile(
        uid = signedInUser.uid,
        stats = stats,
        googleFallbackName = signedInUser.displayName,
      )
    }
    LaunchedEffect(
      signedInUser.uid,
      stats.quickOnlinePlayed,
      stats.quickOnlineWins,
      stats.quickOnlinePodiums,
      stats.quickOnlineCaptures,
      stats.quickOnlineBestStreak,
      stats.seasonKey,
      stats.seasonCarryoverTrophies,
      stats.profileName,
      stats.avatarId,
    ) {
      leaderboardRepository.syncPlayerStats(
        currentUserId = signedInUser.uid,
        stats = stats,
        googleFallbackName = signedInUser.displayName,
      )
    }
  }

  DisposableEffect(lifecycleOwner) {
    val observer = LifecycleEventObserver { _, event ->
      when (event) {
        Lifecycle.Event.ON_START -> viewModel.setAppForeground(true)
        Lifecycle.Event.ON_STOP -> viewModel.setAppForeground(false)
        else -> Unit
      }
    }
    lifecycleOwner.lifecycle.addObserver(observer)
    onDispose {
      lifecycleOwner.lifecycle.removeObserver(observer)
    }
  }

  val modalGuard = rememberModalDismissGuard()
  var showOpeningSplash by rememberSaveable { mutableStateOf(true) }

  val bubblePop = remember(viewModel) { { viewModel.soundEngine.playBubblePop() } }
  CompositionLocalProvider(LocalUiBubblePop provides bubblePop) {
  Box(modifier = Modifier.fillMaxSize()) {
      when (screen) {
        AppScreen.WELCOME -> {
          WelcomeScreen(
            stats = stats,
            onPlay = { viewModel.openPlayHub() },
            onToggleMusic = viewModel::setMusicEnabled,
            onToggleSound = viewModel::setSoundEnabled,
            onToggleVibration = viewModel::setVibrationEnabled,
            onExit = { (context as? Activity)?.finish() },
          )
        }

        AppScreen.PLAY_HUB -> {
          PlayHubScreen(
            activeTab = hubTab,
            stats = stats,
            onSelectTab = viewModel::selectHubTab,
            onBackToWelcome = viewModel::backToWelcome,
            onOpenOfflineSetup = viewModel::openOfflineSetup,
            onOpenOnline = { viewModel.openOnlineLobby(currentUser?.uid) },
            onOpenBluetooth = viewModel::openBluetoothLobby,
            onOpenRules = {
              if (modalGuard.canOpen()) viewModel.setRulesDialogVisible(true)
            },
            onToggleMusic = viewModel::setMusicEnabled,
            onToggleSound = viewModel::setSoundEnabled,
            onToggleVibration = viewModel::setVibrationEnabled,
            onPurchaseOrEquipShopItem = viewModel::purchaseOrEquipShopItem,
            onClaimDailyMission = viewModel::claimDailyMission,
            onClaimDailyGrandBonus = viewModel::claimDailyGrandBonus,
            onClaimAchievement = viewModel::claimAchievement,
            onClaimRankReward = viewModel::claimRankReward,
            onClaimDailyLoginReward = viewModel::claimDailyLoginReward,
            onResetStats = viewModel::resetStats,
            currentUser = currentUser,
            topLeaderboardEntries = topLeaderboardEntries,
            economyMessage = economyMessage,
            onClearEconomyMessage = viewModel::clearEconomyMessage,
            onOpenProfileCustomization = {
              viewModel.openProfileCustomization(AppScreen.PLAY_HUB)
            },
            onOpenTokenCustomization = {
              viewModel.openTokenCustomization(AppScreen.PLAY_HUB)
            },
            isBackendAdminVerified = isBackendAdminVerified,
            adConfig = adConfig,
            rewardedAdReady = rewardedAdReady,
            isWatchingRewardedAd = isWatchingRewardedAd,
            onWatchRewardedAd = {
              viewModel.watchRewardedAdForCoins(context as? Activity)
            },
            onOpenAdminConsole = viewModel::openAdminConsole,
            onEraseAccountData = { ctx, cm, cb ->
              viewModel.eraseAccountDataAndSignOut(ctx, cm, cb)
            },
            onReportPlayer = { reportedUid, reportedName, reason, details, cb ->
              viewModel.submitPlayerReport(
                reportedUid = reportedUid,
                reportedName = reportedName,
                reason = reason,
                details = details,
                sourceContext = "leaderboard",
                onResult = cb,
              )
            },
            productionLockdownStatus = productionLockdownStatus,
            liveOpsBanner = liveOpsBanner,
            inboxItems = inboxItems,
            unreadInboxCount = unreadInboxCount,
            seasonRecap = seasonRecap,
            showSeasonRecapDialog = showSeasonRecapDialog,
            friends = friends,
            friendRequests = friendRequests,
            roomInvites = incomingRoomInvites,
            activeWaitingRoomCode = onlineState.activeRoom?.takeIf { it.status == "waiting" && !it.isQuickMatch && !it.isTournamentMatch }?.roomCode,
            socialBusy = socialBusy,
            socialStatusMessage = socialStatusMessage,
            clubsSnapshot = clubsSnapshot,
            clubsBusy = clubsBusy,
            clubsStatusMessage = clubsStatusMessage,
            onMarkInboxItemRead = viewModel::markInboxItemRead,
            onDismissSeasonRecap = viewModel::dismissSeasonRecapDialog,
            onSendFriendRequest = viewModel::sendFriendRequest,
            onRespondFriendRequest = viewModel::respondFriendRequest,
            onRemoveFriend = viewModel::removeFriend,
            onSendRoomInvite = viewModel::sendRoomInvite,
            onRespondRoomInvite = viewModel::respondRoomInvite,
            onRefreshPresence = viewModel::refreshFriendsPresence,
            onRefreshClubs = viewModel::refreshClubs,
            onCreateClub = viewModel::createClub,
            onJoinClub = viewModel::joinClub,
            onLeaveClub = viewModel::leaveClub,
            onSendClubMessage = viewModel::sendClubMessage,
            playerSearchResults = playerSearchResults,
            playerSearchBusy = playerSearchBusy,
            onSearchPlayers = viewModel::searchPlayersForFriends,
            onClearPlayerSearch = viewModel::clearPlayerSearchResults,
            recentReplays = recentReplays,
            onOpenReplay = viewModel::openReplayFromHistory,
            onQuickStartMatch = viewModel::quickStartMatch,
            onOpenTournament = viewModel::openTournament,
            onChallengePlayer = viewModel::challengePlayer,
          )
        }

        AppScreen.TOKEN_CUSTOMIZATION -> {
          val returnLabel = when (tokenReturnScreen) {
            AppScreen.OFFLINE_SETUP -> "Done — Return to Match Setup"
            AppScreen.PROFILE_CUSTOMIZATION -> "Done — Return to Loadout"
            else -> "Done — Back to Hub"
          }
          TokenCustomizationScreen(
            stats = stats,
            returnLabel = returnLabel,
            economyMessage = economyMessage,
            onClearEconomyMessage = viewModel::clearEconomyMessage,
            onBack = {
              viewModel.closeTokenCustomization()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
            onUnlockOrEquipItem = viewModel::purchaseOrEquipShopItem,
            onOpenQuestsFromLockedToken = {
              viewModel.openPlayHub(HubTab.SHOP)
            },
            onClaimRankReward = viewModel::claimRankReward,
          )
        }

        AppScreen.PROFILE_CUSTOMIZATION -> {
          val returnLabel = when (profileReturnScreen) {
            AppScreen.OFFLINE_SETUP -> "Save & Return to Match Setup"
            AppScreen.ONLINE_LOBBY -> "Save & Return to Online Lobby"
            AppScreen.BLUETOOTH_LOBBY -> "Save & Return to Bluetooth"
            AppScreen.TOURNAMENT -> "Save & Return to Tournament"
            else -> "Save Loadout"
          }
          ProfileCustomizationScreen(
            stats = stats,
            returnLabel = returnLabel,
            showsPreGameSyncNote = true,
            economyMessage = economyMessage,
            onClearEconomyMessage = viewModel::clearEconomyMessage,
            onBack = {
              viewModel.closeProfileCustomization()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
            onSaveLoadout = viewModel::saveProfileLoadout,
            onUnlockAndEquipDice = { diceId, cost ->
              viewModel.purchaseOrEquipShopItem(diceId, cost, ShopCategory.DICE)
            },
            onUnlockAndEquipAvatar = { avatarShopId, cost ->
              viewModel.purchaseOrEquipShopItem(avatarShopId, cost, ShopCategory.AVATAR)
            },
            onEquipBadge = viewModel::equipProfileBadge,
            onOpenTokenCustomization = {
              viewModel.openTokenCustomization(AppScreen.PROFILE_CUSTOMIZATION)
            },
          )
        }

        AppScreen.OFFLINE_SETUP -> {
          OfflineSetupScreen(
            config = setupConfig,
            stats = stats,
            onBack = {
              viewModel.backToHome()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
            onPlayerCountSelected = viewModel::setPlayerCount,
            onTokensPerPlayerSelected = viewModel::setTokensPerPlayer,
            onSeatIsBotChanged = viewModel::setSeatIsBot,
            onSeatDifficultyChanged = viewModel::setSeatDifficulty,
            onSeatNameChanged = viewModel::setSeatName,
            onSeatColorSelected = viewModel::setSeatColor,
            onOpenCustomRules = viewModel::openCustomRules,
            onOpenTournament = viewModel::openTournament,
            onStartGame = { viewModel.startMatch() },
          )
        }

        AppScreen.TOURNAMENT -> {
          TournamentScreen(
            setup = tournamentSetup,
            activeTournament = tournamentState,
            isSimulatingMatch = isSimulatingTournamentMatch,
            hasReplay = lastReplay != null,
            onBack = {
              viewModel.leaveTournamentScreen()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
            onParticipantCountSelected = viewModel::setTournamentParticipantCount,
            onTokensPerPlayerSelected = viewModel::setTournamentTokensPerPlayer,
            onParticipantNameChanged = viewModel::setTournamentParticipantName,
            onParticipantBotChanged = viewModel::setTournamentParticipantBot,
            onParticipantDifficultyChanged = viewModel::setTournamentParticipantDifficulty,
            onParticipantColorSelected = viewModel::setTournamentParticipantColor,
            onStartTournament = viewModel::startTournamentBracket,
            onResetTournament = viewModel::resetTournamentBracket,
            onPlayMatch = viewModel::playTournamentMatch,
            onSimulateMatch = viewModel::simulateTournamentMatch,
            onOpenReplay = viewModel::openReplayViewer,
            stats = stats,
            onOpenOfflineSetup = viewModel::openOfflineSetup,
          )
        }

        AppScreen.MATCH_REPLAY -> {
          MatchReplayScreen(
            replay = selectedReplay ?: lastReplay,
            fallbackBoardThemeId = stats.equippedBoardTheme,
            fallbackDiceThemeId = stats.equippedDiceTheme,
            fallbackTokenStyleId = stats.equippedTokenStyle,
            onBack = {
              viewModel.closeReplayViewer()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
          )
        }

        AppScreen.BLUETOOTH_LOBBY -> {
          BluetoothLobbyScreen(
            btState = bluetoothState,
            setupConfig = setupConfig,
            stats = stats,
            onBack = {
              viewModel.leaveBluetoothLobby()
              viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
            },
            onRefreshBluetooth = viewModel::refreshBluetoothState,
            onStartHosting = viewModel::startBluetoothHosting,
            onStopHosting = viewModel::stopBluetoothHosting,
            onStartScan = viewModel::startBluetoothScan,
            onStopScan = viewModel::stopBluetoothScan,
            onConnectToDevice = viewModel::connectToBluetoothDevice,
            onPlayerCountChange = viewModel::updateBluetoothHostPlayerCount,
            onTokensPerPlayerChange = viewModel::updateBluetoothHostTokensPerPlayer,
            onHostColorSelected = viewModel::updateBluetoothHostColor,
            onStartMatch = viewModel::startBluetoothMatchAsHost,
            btTourneySetup = bluetoothTournamentSetup,
            btTourneyState = bluetoothTournamentState,
            isSimulatingBtTourneyMatch = isSimulatingBluetoothTournamentMatch,
            onSetBtTourneyParticipantCount = viewModel::setBluetoothTournamentParticipantCount,
            onSetBtTourneyTokensPerPlayer = viewModel::setBluetoothTournamentTokensPerPlayer,
            onStartBtTourney = viewModel::startBluetoothTournamentBracket,
            onResetBtTourney = viewModel::resetBluetoothTournamentBracket,
            onPlayBtTourneyMatch = viewModel::playBluetoothTournamentMatch,
            onSimulateBtTourneyMatch = viewModel::simulateBluetoothTournamentMatch,
          )
        }

        AppScreen.ONLINE_LOBBY -> {
          OnlineLobbyScreen(
            currentUser = currentUser,
            onlineState = onlineState,
            setupConfig = setupConfig,
            stats = stats,
            onAuthChanged = viewModel::onOnlineAuthChanged,
            onBack = viewModel::leaveOnlineLobby,
            onRefreshPublicRooms = viewModel::refreshOnlinePublicRooms,
            onRoomCodeInputChange = viewModel::updateOnlineRoomCodeInput,
            onFindRandomMatchWithPrefs = viewModel::startRandomMatchWithPrefs,
            onCreateRoom = viewModel::createOnlineRoom,
            onJoinRoomByCode = viewModel::joinOnlineRoomByCode,
            onUpdateHostRoomConfig = viewModel::updateOnlineRoomConfig,
            onLeaveRoom = viewModel::leaveActiveOnlineRoom,
            onStartMatch = viewModel::startOnlineMatchAsHost,
            onPlayerCountChange = viewModel::setPlayerCount,
            onTokensPerPlayerChange = viewModel::setTokensPerPlayer,
            onHostColorSelected = { viewModel.setSeatColor(0, it) },
            tourneyState = onlineTournamentState,
            economyMessage = economyMessage,
            onClearEconomyMessage = viewModel::clearEconomyMessage,
            onSelectOnlineSubTab = viewModel::setOnlineLobbySubTab,
            onSelectTourney = viewModel::selectOnlineTournament,
            onTourneyJoinCodeChange = viewModel::updateOnlineTournamentJoinCodeInput,
            onCreateTourney = viewModel::createOnlineTournament,
            onJoinTourney = viewModel::joinOnlineTournament,
            onLeaveOrCancelTourney = viewModel::leaveOrCancelOnlineTournament,
            onClaimCancelledRefund = viewModel::claimCancelledTournamentRefund,
            onStartTourneyBracket = viewModel::startOnlineTournamentBracket,
            onPlayTourneyMatch = viewModel::playOnlineTournamentMatch,
            onSyncTourneyMatch = viewModel::syncOnlineTournamentMatch,
            onClaimTourneyPayout = viewModel::claimOnlineTournamentPayout,
            onDismissTourneyMessages = viewModel::clearOnlineTournamentMessages,
            productionLockdownStatus = productionLockdownStatus,
            rejoinableRoom = rejoinableRoom,
            friends = friends,
            incomingRoomInvites = incomingRoomInvites,
            onStartMatchWithBots = viewModel::startOnlineMatchWithBots,
            onRejoinRoom = viewModel::rejoinActiveOnlineRoom,
            onRespondRoomInvite = viewModel::respondRoomInvite,
            onOpenFriendsDialog = {
              if (modalGuard.canOpen()) {
                viewModel.refreshFriendsPresence()
                showOnlineFriendsDialog = true
              }
            },
          )
        }

        AppScreen.CUSTOM_RULES -> {
          CustomRulesScreen(
            rules = setupConfig.rules,
            playerCount = setupConfig.playerCount,
            onRulesChanged = viewModel::updateRules,
            onDone = viewModel::openOfflineSetup,
          )
        }

        AppScreen.GAME -> {
          val activeRoom = onlineState.activeRoom
          GameScreen(
            gameState = gameState,
            isMuted = stats.isMuted,
            boardThemeId = stats.equippedBoardTheme,
            diceThemeId = stats.equippedDiceTheme,
            tokenStyleId = stats.equippedTokenStyle,
            stats = stats,
            adConfig = adConfig,
            rewardedAdReady = rewardedAdReady,
            isWatchingRewardedAd = isWatchingRewardedAd,
            economyMessage = economyMessage,
            hasLastReplay = lastReplay != null,
            chatEvents = roomChatEvents,
            opponentGraceMap = activeRoom?.graceDeadlineByUid.orEmpty(),
            roomMembers = activeRoom?.members.orEmpty(),
            localUid = currentUser?.uid.orEmpty(),
            isRematchLoading = isRematchLoading,
            rematchRoomCode = activeRoom?.rematchRoomCode.orEmpty(),
            onQuickRematch = if (gameState.isOnlineMatch && !gameState.isOnlineTournamentMatch) {
              viewModel::requestQuickRematch
            } else null,
            onSendQuickChat = viewModel::sendOnlineQuickChat,
            onClaimDisconnectForfeit = viewModel::claimOnlineDisconnectForfeit,
            onWatchWinMultiplierAd = {
              viewModel.watchWinMultiplierAd(context as? Activity)
            },
            onWatchOfflineComebackAd = {
              viewModel.watchOfflineComebackAd(context as? Activity)
            },
            onDismissOfflineComeback = viewModel::dismissOfflineComebackOffer,
            onSelectOrPurchaseBoardTheme = viewModel::purchaseOrEquipShopItem,
            onRollDice = viewModel::onDiceTapped,
            onSelectDie = viewModel::onSelectRemainingDie,
            onSkipMove = viewModel::onSkipMove,
            onTokenTap = viewModel::onTokenTapped,
            onPause = viewModel::pauseGame,
            onResume = viewModel::resumeGame,
            onRestart = viewModel::restartMatch,
            onExitToMenu = {
              val safeForBackInterstitial =
                !gameState.isOnlineMatch || gameState.phase == com.example.ui.TurnPhase.GAME_OVER
              when {
                gameState.isOnlineTournamentMatch -> viewModel.returnToOnlineTournamentFromGame()
                gameState.isBluetoothTournamentMatch -> viewModel.returnToBluetoothTournamentFromGame()
                gameState.isTournamentMatch -> viewModel.returnToTournamentFromGame()
                else -> viewModel.backToHome()
              }
              if (safeForBackInterstitial) {
                viewModel.maybeShowBackNavigationInterstitial(context as? Activity)
              }
            },
            onWatchReplay = viewModel::openReplayViewer,
            onToggleMute = viewModel::toggleMute,
            onToggleMatchSpeed = viewModel::toggleMatchSpeed,
            onOpenRules = {
              if (modalGuard.canOpen()) viewModel.setRulesDialogVisible(true)
            },
            onOfflineMatchCompleted = {
              viewModel.maybeShowPostMatchInterstitial(context as? Activity)
            },
          )
        }

        AppScreen.ADMIN_CONSOLE -> {
          AdminConsoleScreen(
            currentUser = currentUser,
            isBackendAdminVerified = isBackendAdminVerified,
            boardThemeId = stats.equippedBoardTheme,
            onBack = viewModel::closeAdminConsole,
          )
        }
      }

    val activeRules = if (screen == AppScreen.GAME) gameState.config.rules else setupConfig.rules
    val activeCount = if (screen == AppScreen.GAME) gameState.players.size else setupConfig.playerCount
    RulesDialog(
      visible = gameState.showRulesDialog,
      rules = activeRules,
      playerCount = activeCount,
      onDismiss = {
        modalGuard.markDismissed()
        viewModel.setRulesDialogVisible(false)
      },
    )

    val onlineSuggestedPlayers = remember(topLeaderboardEntries, currentUser?.uid) {
      topLeaderboardEntries
        .filter { it.userId.isNotBlank() && it.userId != currentUser?.uid && !it.displayName.equals("Deleted Player", ignoreCase = true) }
        .map { entry ->
          com.example.data.PlayerSearchResult(
            uid = entry.userId,
            shortCode = com.example.data.SocialRepository.formatFriendCode(entry.userId),
            displayName = entry.displayName,
            avatarId = entry.avatarId,
            trophies = entry.trophies,
            leagueTitle = entry.leagueTitle,
          )
        }
    }
    FriendsAndInvitesDialog(
      visible = showOnlineFriendsDialog && screen == AppScreen.ONLINE_LOBBY,
      myUid = currentUser?.uid,
      friends = friends,
      friendRequests = friendRequests,
      roomInvites = incomingRoomInvites,
      activeWaitingRoomCode = onlineState.activeRoom?.takeIf { it.status == "waiting" && !it.isQuickMatch && !it.isTournamentMatch }?.roomCode,
      isBusy = socialBusy,
      statusMessage = socialStatusMessage,
      suggestedPlayers = onlineSuggestedPlayers,
      searchResults = playerSearchResults,
      isSearching = playerSearchBusy,
      onSearchPlayers = viewModel::searchPlayersForFriends,
      onSendFriendRequest = viewModel::sendFriendRequest,
      onRespondFriendRequest = viewModel::respondFriendRequest,
      onRemoveFriend = viewModel::removeFriend,
      onSendRoomInvite = viewModel::sendRoomInvite,
      onChallengePlayer = viewModel::challengePlayer,
      onRespondRoomInvite = { inv, accept ->
        viewModel.respondRoomInvite(inv, accept)
        if (accept) showOnlineFriendsDialog = false
      },
      onDismiss = {
        modalGuard.markDismissed()
        showOnlineFriendsDialog = false
        viewModel.clearPlayerSearchResults()
      },
    )

    if (showOpeningSplash) {
      AppOpeningSplash(
        onFinished = { showOpeningSplash = false },
      )
    }
  }
  }
}

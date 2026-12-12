package com.example.ui

import android.app.Application
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.audio.SoundEngine
import com.example.bluetooth.BluetoothLudoManager
import com.example.bluetooth.BluetoothMessage
import com.example.bluetooth.BluetoothRole
import com.example.bluetooth.BluetoothUiState
import com.example.bluetooth.DiscoveredBluetoothDevice
import com.example.data.DailyMissionType
import com.example.data.LudoStats
import com.example.data.LudoStatsRepository
import com.example.data.MatchReplay
import com.example.data.MatchReplayCodec
import com.example.data.MatchReplayRepository
import com.example.data.MatchRewardCalculator
import com.example.data.OnlineEvent
import com.example.data.OnlineMatchRepository
import com.example.data.OnlineRoom
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import com.example.data.ShopCategory
import com.example.data.UserProfileRepository
import com.example.game.AiDifficulty
import com.example.game.BoardGeometry
import com.example.game.BoardLayout
import com.example.game.ChessPromotion
import com.example.game.LudoAi
import com.example.game.LudoEngine
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.ThreeSixesPenalty
import com.example.game.TokenState
import com.example.game.TournamentEngine
import com.example.game.TournamentSetupState
import com.example.game.TournamentState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.channels.Channel
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import kotlin.random.Random

enum class AppScreen {
  WELCOME,
  PLAY_HUB,
  PROFILE_CUSTOMIZATION,
  OFFLINE_SETUP,
  TOURNAMENT,
  MATCH_REPLAY,
  BLUETOOTH_LOBBY,
  ONLINE_LOBBY,
  CUSTOM_RULES,
  GAME,
}

enum class HubTab {
  PLAY,
  SHOP,
  STATS,
  RANK,
  PROFILE,
}

enum class TurnPhase {
  WAITING_FOR_ROLL,
  ROLLING,
  CHOOSING_TOKEN,
  ANIMATING_MOVE,
  GAME_OVER,
}

data class CaptureBurstState(
  val x: Float,
  val y: Float,
  val victimColor: PlayerColor,
  val id: Long,
)

enum class OnlineRole {
  NONE,
  HOST,
  GUEST,
}

data class OnlineUiState(
  val publicRooms: List<OnlineRoom> = emptyList(),
  val isLoadingPublicRooms: Boolean = false,
  val activeRoom: OnlineRoom? = null,
  val roomCodeInput: String = "",
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

data class LudoGameUiState(
  val config: MatchConfig = MatchConfig(),
  val players: List<PlayerConfig> = emptyList(),
  val tokens: Map<PlayerColor, List<TokenState>> = emptyMap(),
  val currentTurnColor: PlayerColor = PlayerColor.RED,
  val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
  val diceValues: List<Int> = listOf(6),
  val remainingDice: List<Int> = emptyList(),
  val selectedDieIndex: Int = 0,
  val diceRollId: Long = 0L,
  val sixCelebrationId: Long = 0L,
  val earnedBonusThisRoll: Boolean = false,
  val consecutiveSixes: Int = 0,
  val legalTokenIds: List<Int> = emptyList(),
  val activeMovingTokens: Pair<PlayerColor, List<Int>>? = null,
  val captureBurst: CaptureBurstState? = null,
  val statusMessage: String = "Tap to roll",
  val isPaused: Boolean = false,
  val showRulesDialog: Boolean = false,
  val finishedOrder: List<PlayerColor> = emptyList(),
  val winningColors: List<PlayerColor> = emptyList(),
  val standings: List<PlayerStanding> = emptyList(),
  val turnCount: Int = 1,
  val turnTimerRemainingSec: Int = 0,
  val capturesByPlayer: Map<PlayerColor, Int> = emptyMap(),
  val sixesByPlayer: Map<PlayerColor, Int> = emptyMap(),
  val lastMatchRank: Int = 0,
  val lastMatchPlacementCoins: Int = 0,
  val lastMatchFirstOpeningCoins: Int = 0,
  val lastMatchFirstHomeCoins: Int = 0,
  val lastMatchEarnedCoins: Int = 0,
  val lastPromotionAnnouncement: String? = null,
  val firstOpeningBonusOwner: PlayerColor? = null,
  val firstHomeBonusOwner: PlayerColor? = null,
  val liveBonusBanner: String? = null,
  val isBluetoothMatch: Boolean = false,
  val localBluetoothColor: PlayerColor? = null,
  val isOnlineMatch: Boolean = false,
  val isQuickOnlineMatch: Boolean = false,
  val localOnlineColor: PlayerColor? = null,
  val isTournamentMatch: Boolean = false,
  val tournamentMatchLabel: String? = null,
) {
  val currentPlayer: PlayerConfig?
    get() = players.firstOrNull { it.color == currentTurnColor }

  val localSeatColor: PlayerColor?
    get() = localBluetoothColor ?: localOnlineColor

  val isRemoteMatch: Boolean
    get() = isBluetoothMatch || isOnlineMatch

  val isLocalTurn: Boolean
    get() = currentPlayer?.isAi == false &&
      !isPaused &&
      (localSeatColor == null || currentTurnColor == localSeatColor)
}

class LudoViewModel(application: Application) : AndroidViewModel(application) {

  private val statsRepository = LudoStatsRepository(application.applicationContext)
  private val userProfileRepository = UserProfileRepository(application.applicationContext)
  private val onlineRepository = OnlineMatchRepository(application.applicationContext)
  private val replayRepository = MatchReplayRepository(application.applicationContext)
  val soundEngine = SoundEngine(application.applicationContext)
  val bluetoothManager = BluetoothLudoManager(application.applicationContext)
  private val cloudHydratedUids = mutableSetOf<String>()

  val stats: StateFlow<LudoStats> = statsRepository.statsFlow
    .stateIn(viewModelScope, SharingStarted.Eagerly, LudoStats())

  val lastReplay: StateFlow<MatchReplay?> = replayRepository.lastReplay

  val bluetoothState: StateFlow<BluetoothUiState> = bluetoothManager.uiState

  private val _onlineState = MutableStateFlow(OnlineUiState())
  val onlineState: StateFlow<OnlineUiState> = _onlineState.asStateFlow()

  private val _tournamentSetup = MutableStateFlow(TournamentSetupState())
  val tournamentSetup: StateFlow<TournamentSetupState> = _tournamentSetup.asStateFlow()

  private val _tournamentState = MutableStateFlow<TournamentState?>(null)
  val tournamentState: StateFlow<TournamentState?> = _tournamentState.asStateFlow()

  private val _isSimulatingTournamentMatch = MutableStateFlow(false)
  val isSimulatingTournamentMatch: StateFlow<Boolean> = _isSimulatingTournamentMatch.asStateFlow()

  private val _screen = MutableStateFlow(AppScreen.WELCOME)
  val screen: StateFlow<AppScreen> = _screen.asStateFlow()

  private val _hubTab = MutableStateFlow(HubTab.PLAY)
  val hubTab: StateFlow<HubTab> = _hubTab.asStateFlow()

  private val _setupConfig = MutableStateFlow(MatchConfig())
  val setupConfig: StateFlow<MatchConfig> = _setupConfig.asStateFlow()

  private val _gameState = MutableStateFlow(LudoGameUiState())
  val gameState: StateFlow<LudoGameUiState> = _gameState.asStateFlow()

  private var turnJob: Job? = null
  private var burstJob: Job? = null
  private var timerJob: Job? = null
  private var bonusBannerJob: Job? = null
  private var onlinePublicRoomsJob: Job? = null
  private var onlineRoomJob: Job? = null
  private var onlineEventsJob: Job? = null
  private var bluetoothGuestQueueJob: Job? = null
  private var bluetoothGuestResultQueue: Channel<BluetoothMessage> = Channel(Channel.UNLIMITED)
  private var bluetoothHostActionQueueJob: Job? = null
  private var bluetoothHostActionQueue: Channel<Pair<String, BluetoothMessage>> = Channel(Channel.UNLIMITED)
  private var bluetoothMusicHeartbeatJob: Job? = null
  private var onlineGuestQueueJob: Job? = null
  private var onlineGuestResultQueue: Channel<OnlineEvent> = Channel(Channel.UNLIMITED)
  private var userEditedSetupBeforeLoad = false
  private var appInForeground = true
  private var bluetoothMatchRole: BluetoothRole = BluetoothRole.NONE
  private var remoteGuestColors: Map<PlayerColor, String> = emptyMap()
  private var guestLocalColor: PlayerColor? = null
  private var bluetoothHostSeq: Long = 0L
  private var bluetoothGuestSentActionKey: String? = null
  private var bluetoothMusicAnchorHostMs: Long = 0L
  private var bluetoothLastMusicSync: BluetoothMessage.MusicSync? = null
  private var bluetoothHadConnectedGuests = false
  private var onlineMatchRole: OnlineRole = OnlineRole.NONE
  private var onlineMemberUidByColor: Map<PlayerColor, String> = emptyMap()
  private var onlineLocalUid: String? = null
  private var onlineLocalColor: PlayerColor? = null
  private var onlineHostSeq: Int = 0
  private var onlineGuestActionCounter: Int = 0
  private var onlineGuestSentActionKey: String? = null
  private val processedOnlineEventIds = mutableSetOf<String>()
  private var onlineMatchStartedForRoomCode: String? = null
  private val liveReplayFrames = mutableListOf<ReplayFrame>()
  private var activeReplayModeLabel: String = "Offline"
  private var replayReturnScreen: AppScreen = AppScreen.PLAY_HUB
  private val _profileReturnScreen = MutableStateFlow(AppScreen.PLAY_HUB)
  val profileReturnScreen: StateFlow<AppScreen> = _profileReturnScreen.asStateFlow()

  init {
    viewModelScope.launch {
      statsRepository.statsFlow.collect { currentStats ->
        soundEngine.isMuted = currentStats.isMuted
        soundEngine.isVibrationEnabled = currentStats.isVibrationEnabled
        soundEngine.isMusicEnabled = appInForeground && currentStats.isMusicEnabled
      }
    }
    viewModelScope.launch {
      val saved = statsRepository.savedMatchConfigFlow.first()
      if (!userEditedSetupBeforeLoad) {
        _setupConfig.value = saved
      }
    }
    viewModelScope.launch {
      bluetoothManager.incomingMessages.collect { event ->
        handleIncomingBluetoothMessage(event.peerId, event.message)
      }
    }
    viewModelScope.launch {
      bluetoothManager.peerDisconnected.collect { peerId ->
        handleBluetoothPeerDisconnected(peerId)
      }
    }
    viewModelScope.launch {
      bluetoothManager.clockSyncedEvent.collect {
        val lastSync = bluetoothLastMusicSync ?: return@collect
        if (bluetoothManager.uiState.value.role == BluetoothRole.GUEST &&
          lastSync.enabled &&
          appInForeground &&
          stats.value.isMusicEnabled
        ) {
          soundEngine.isMusicEnabled = true
          soundEngine.syncMusicToMasterTimeline(
            anchorMasterMs = lastSync.anchorHostMs,
            masterNowMs = bluetoothManager.estimateHostElapsedMs(),
            trackDurationMs = lastSync.trackDurationMs,
            forceSnap = true,
          )
        }
      }
    }
    viewModelScope.launch {
      bluetoothManager.uiState.collect { bt ->
        val hostConnected = bt.role == BluetoothRole.HOST && bt.connectedGuests.isNotEmpty()
        if (hostConnected && !bluetoothHadConnectedGuests) {
          bluetoothHadConnectedGuests = true
          startBluetoothHostMusicSync(forceSnap = true)
        } else if (!hostConnected && bluetoothHadConnectedGuests) {
          bluetoothHadConnectedGuests = false
          stopBluetoothMusicSyncHeartbeat()
        }
        if (bt.role != BluetoothRole.GUEST) {
          bluetoothLastMusicSync = null
        }
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    stopAllOnlineObservers()
    bluetoothManager.release()
    soundEngine.release()
  }

  fun setAppForeground(inForeground: Boolean) {
    appInForeground = inForeground
    soundEngine.isMusicEnabled = inForeground && stats.value.isMusicEnabled
    if (inForeground) {
      val bt = bluetoothManager.uiState.value
      if (bt.role == BluetoothRole.HOST && bt.connectedGuests.isNotEmpty() && stats.value.isMusicEnabled) {
        broadcastBluetoothMusicSync(forceSnap = true)
      } else if (bt.role == BluetoothRole.GUEST && _gameState.value.isBluetoothMatch) {
        bluetoothManager.sendToHost(BluetoothMessage.ActionRequestSync)
      }
    }
  }

  fun syncSignedInUserProfile(
    uid: String,
    stats: LudoStats,
    googleFallbackName: String?,
  ) {
    viewModelScope.launch {
      val result = userProfileRepository.ensureAndSyncProfile(
        currentUserId = uid,
        stats = stats,
        googleFallbackName = googleFallbackName,
      )
      val cloudProfile = result.getOrNull()
      if (cloudProfile != null && cloudHydratedUids.add(uid)) {
        statsRepository.mergeCloudProfile(cloudProfile)
      }
    }
  }

  fun toggleMute() {
    val nextMuted = !stats.value.isMuted
    soundEngine.isMuted = nextMuted
    if (!nextMuted) soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.setMuted(nextMuted)
    }
  }

  fun setSoundEnabled(enabled: Boolean) {
    soundEngine.isMuted = !enabled
    if (enabled) soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.setMuted(!enabled)
    }
  }

  fun setMusicEnabled(enabled: Boolean) {
    soundEngine.playUiTap()
    soundEngine.isMusicEnabled = appInForeground && enabled
    viewModelScope.launch {
      statsRepository.setMusicEnabled(enabled)
    }
    val bt = bluetoothManager.uiState.value
    if (bt.role == BluetoothRole.HOST && bt.connectedGuests.isNotEmpty()) {
      if (enabled) {
        bluetoothMusicAnchorHostMs = SystemClock.elapsedRealtime()
        soundEngine.syncMusicToMasterTimeline(
          anchorMasterMs = bluetoothMusicAnchorHostMs,
          masterNowMs = bluetoothMusicAnchorHostMs,
          forceSnap = true,
        )
      }
      broadcastBluetoothMusicSync(enabledOverride = enabled, forceSnap = true)
    }
  }

  fun setVibrationEnabled(enabled: Boolean) {
    soundEngine.isVibrationEnabled = enabled
    soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.setVibrationEnabled(enabled)
    }
  }

  fun updateProfile(name: String, avatarId: Int) {
    soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.updateProfile(name, avatarId)
    }
  }

  fun purchaseOrEquipShopItem(itemId: String, cost: Int, category: ShopCategory) {
    soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.purchaseOrEquipItem(itemId, cost, category)
    }
  }

  fun claimDailyMission(type: DailyMissionType) {
    viewModelScope.launch {
      val result = statsRepository.claimDailyMissionRewardWithDetails(type)
      if (result.coinsAwarded > 0) {
        soundEngine.playGoalReach()
      } else {
        soundEngine.playUiTap()
      }
    }
  }

  fun claimDailyGrandBonus() {
    viewModelScope.launch {
      val result = statsRepository.claimDailyGrandBonus()
      if (result.coinsAwarded > 0) {
        soundEngine.playGoalReach()
      } else {
        soundEngine.playUiTap()
      }
    }
  }

  fun equipProfileBadge(badgeId: String) {
    soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.equipProfileBadge(badgeId)
    }
  }

  fun openPlayHub(tab: HubTab = HubTab.PLAY) {
    soundEngine.playUiTap()
    _hubTab.value = tab
    _screen.value = AppScreen.PLAY_HUB
  }

  fun selectHubTab(tab: HubTab) {
    soundEngine.playUiTap()
    _hubTab.value = tab
  }

  fun backToWelcome() {
    soundEngine.playUiTap()
    _screen.value = AppScreen.WELCOME
  }

  fun openOfflineSetup() {
    soundEngine.playUiTap()
    _screen.value = AppScreen.OFFLINE_SETUP
  }

  fun openProfileCustomization(returnTo: AppScreen = _screen.value) {
    soundEngine.playUiTap()
    if (returnTo != AppScreen.PROFILE_CUSTOMIZATION) {
      _profileReturnScreen.value = returnTo
    }
    _screen.value = AppScreen.PROFILE_CUSTOMIZATION
  }

  fun closeProfileCustomization() {
    soundEngine.playUiTap()
    val dest = _profileReturnScreen.value
    _screen.value = if (dest == AppScreen.PROFILE_CUSTOMIZATION) AppScreen.PLAY_HUB else dest
  }

  fun saveProfileLoadout(
    name: String,
    avatarId: Int,
    diceThemeId: String,
  ) {
    soundEngine.playUiTap()
    val sanitized = name.trim().ifEmpty { "Player 1" }.take(16)
    val prevProfileName = stats.value.profileName
    val currentUnlocked = stats.value.unlockedItems
    val origin = _profileReturnScreen.value
    viewModelScope.launch {
      statsRepository.updateProfile(sanitized, avatarId)
      val diceOption = DICE_SKIN_OPTIONS.firstOrNull { it.id == diceThemeId }
      if (diceOption != null && diceThemeId != stats.value.equippedDiceTheme && (diceOption.cost == 0 || diceOption.id in currentUnlocked)) {
        statsRepository.purchaseOrEquipItem(diceOption.id, diceOption.cost, ShopCategory.DICE)
      }
    }
    _setupConfig.update { cfg ->
      val seat0 = cfg.seats.firstOrNull() ?: return@update cfg
      if (!seat0.isBot && (origin == AppScreen.OFFLINE_SETUP || seat0.name == prevProfileName || seat0.name == "Player 1")) {
        val nextSeats = cfg.seats.toMutableList()
        nextSeats[0] = seat0.copy(name = sanitized)
        cfg.copy(seats = nextSeats)
      } else {
        cfg
      }
    }
    _tournamentSetup.update { tourney ->
      val p0 = tourney.participants.firstOrNull() ?: return@update tourney
      if (!p0.isBot && (origin == AppScreen.TOURNAMENT || p0.name == prevProfileName || p0.name == "Player 1")) {
        val nextParticipants = tourney.participants.toMutableList()
        nextParticipants[0] = p0.copy(name = sanitized)
        tourney.copy(participants = nextParticipants)
      } else {
        tourney
      }
    }
    _screen.value = if (origin == AppScreen.PROFILE_CUSTOMIZATION) AppScreen.PLAY_HUB else origin
  }

  fun openReplayViewer() {
    if (lastReplay.value == null) return
    soundEngine.playUiTap()
    if (_screen.value != AppScreen.MATCH_REPLAY) {
      replayReturnScreen = if (_screen.value == AppScreen.GAME) {
        if (_gameState.value.isTournamentMatch && _tournamentState.value != null) {
          AppScreen.TOURNAMENT
        } else {
          AppScreen.PLAY_HUB
        }
      } else {
        _screen.value
      }
    }
    _screen.value = AppScreen.MATCH_REPLAY
  }

  fun closeReplayViewer() {
    soundEngine.playUiTap()
    _screen.value = if (replayReturnScreen == AppScreen.MATCH_REPLAY) {
      AppScreen.PLAY_HUB
    } else {
      replayReturnScreen
    }
  }

  fun openTournament() {
    soundEngine.playUiTap()
    _screen.value = AppScreen.TOURNAMENT
  }

  fun leaveTournamentScreen() {
    soundEngine.playUiTap()
    _hubTab.value = HubTab.PLAY
    _screen.value = AppScreen.PLAY_HUB
  }

  fun setTournamentParticipantCount(count: Int) {
    soundEngine.playUiTap()
    _tournamentSetup.update { it.copy(participantCount = count.coerceIn(4, 8)) }
  }

  fun setTournamentTokensPerPlayer(tokens: Int) {
    soundEngine.playUiTap()
    _tournamentSetup.update { it.copy(tokensPerPlayer = tokens.coerceIn(1, 4)) }
  }

  fun setTournamentParticipantName(index: Int, name: String) {
    val sanitized = name.take(16)
    _tournamentSetup.update { setup ->
      if (index !in setup.participants.indices) return@update setup
      val next = setup.participants.toMutableList()
      next[index] = next[index].copy(name = sanitized)
      setup.copy(participants = next)
    }
  }

  fun setTournamentParticipantBot(index: Int, isBot: Boolean) {
    soundEngine.playUiTap()
    _tournamentSetup.update { setup ->
      if (index !in setup.participants.indices) return@update setup
      val next = setup.participants.toMutableList()
      val cur = next[index]
      val updatedName = when {
        isBot && (cur.name.isBlank() || cur.name.startsWith("Player ")) -> cur.preferredColor.botName
        !isBot && (cur.name.isBlank() || cur.name == cur.preferredColor.botName) -> "Player ${index + 1}"
        else -> cur.name
      }
      next[index] = cur.copy(isBot = isBot, name = updatedName)
      setup.copy(participants = next)
    }
  }

  fun setTournamentParticipantDifficulty(index: Int, difficulty: AiDifficulty) {
    soundEngine.playUiTap()
    _tournamentSetup.update { setup ->
      if (index !in setup.participants.indices) return@update setup
      val next = setup.participants.toMutableList()
      next[index] = next[index].copy(difficulty = difficulty)
      setup.copy(participants = next)
    }
  }

  fun setTournamentParticipantColor(index: Int, color: PlayerColor) {
    soundEngine.playUiTap()
    _tournamentSetup.update { setup ->
      if (index !in setup.participants.indices) return@update setup
      val next = setup.participants.toMutableList()
      val cur = next[index]
      val updatedName = if (cur.isBot && cur.name == cur.preferredColor.botName) {
        color.botName
      } else {
        cur.name
      }
      next[index] = cur.copy(preferredColor = color, name = updatedName)
      setup.copy(participants = next)
    }
  }

  fun startTournamentBracket(shuffleSeeds: Boolean = false) {
    soundEngine.playUiTap()
    val created = TournamentEngine.createBracket(
      setup = _tournamentSetup.value,
      shuffleSeeds = shuffleSeeds,
    )
    _tournamentState.value = created
  }

  fun resetTournamentBracket() {
    soundEngine.playUiTap()
    _tournamentState.value = null
  }

  fun playTournamentMatch(matchId: String) {
    val tourney = _tournamentState.value ?: return
    val node = tourney.findMatch(matchId) ?: return
    if (!node.isReadyToPlay) return
    soundEngine.playUiTap()
    bluetoothMatchRole = BluetoothRole.NONE
    remoteGuestColors = emptyMap()
    guestLocalColor = null
    onlineMatchRole = OnlineRole.NONE
    onlineMemberUidByColor = emptyMap()
    onlineLocalColor = null
    onlineGuestSentActionKey = null

    val matchConfig = TournamentEngine.buildMatchConfigForNode(
      node = node,
      tokensPerPlayer = tourney.tokensPerPlayer,
      rulesTemplate = _setupConfig.value.rules,
    )
    _tournamentState.value = tourney.copy(activeMatchId = node.matchId)
    startMatchInternal(
      config = matchConfig,
      isBluetooth = false,
      isOnline = false,
      localColor = null,
      tournamentMatchLabel = node.roundLabel,
    )
  }

  fun simulateTournamentMatch(matchId: String) {
    val tourney = _tournamentState.value ?: return
    val node = tourney.findMatch(matchId) ?: return
    if (!node.isReadyToPlay || _isSimulatingTournamentMatch.value) return
    soundEngine.playUiTap()
    _isSimulatingTournamentMatch.value = true
    viewModelScope.launch {
      val curStats = stats.value
      val result = withContext(Dispatchers.Default) {
        TournamentEngine.simulateMatchToCompletion(
          node = node,
          tokensPerPlayer = tourney.tokensPerPlayer,
          rulesTemplate = _setupConfig.value.rules,
          boardThemeId = curStats.equippedBoardTheme,
          diceThemeId = curStats.equippedDiceTheme,
          tokenStyleId = curStats.equippedTokenStyle,
        )
      }
      replayRepository.saveLastReplay(result.replay)
      _tournamentState.update { latest ->
        if (latest == null || latest.tournamentId != tourney.tournamentId) {
          latest
        } else {
          TournamentEngine.recordMatchWinner(
            state = latest,
            matchId = node.matchId,
            winner = result.winner,
            wasSimulated = true,
            turnsPlayed = result.turnsPlayed,
            capturesCount = result.capturesCount,
          )
        }
      }
      soundEngine.playGoalReach()
      _isSimulatingTournamentMatch.value = false
    }
  }

  fun returnToTournamentFromGame() {
    soundEngine.playUiTap()
    turnJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()
    _tournamentState.update { it?.copy(activeMatchId = null) }
    _gameState.update { it.copy(isPaused = false) }
    _screen.value = AppScreen.TOURNAMENT
  }

  fun openBluetoothLobby() {
    soundEngine.playUiTap()
    bluetoothManager.refreshEnvironment()
    _screen.value = AppScreen.BLUETOOTH_LOBBY
  }

  fun leaveBluetoothLobby() {
    soundEngine.playUiTap()
    if (bluetoothManager.uiState.value.role == BluetoothRole.HOST) {
      bluetoothManager.broadcast(BluetoothMessage.RoomClosed("Host left the Bluetooth room."))
    }
    stopBluetoothMusicSyncHeartbeat()
    bluetoothHostActionQueueJob?.cancel()
    bluetoothHostActionQueueJob = null
    bluetoothGuestQueueJob?.cancel()
    bluetoothGuestQueueJob = null
    bluetoothMatchRole = BluetoothRole.NONE
    remoteGuestColors = emptyMap()
    guestLocalColor = null
    bluetoothGuestSentActionKey = null
    bluetoothLastMusicSync = null
    bluetoothManager.disconnectAll()
    _hubTab.value = HubTab.PLAY
    _screen.value = AppScreen.PLAY_HUB
  }

  fun refreshBluetoothState() {
    bluetoothManager.refreshEnvironment()
  }

  fun startBluetoothScan() {
    soundEngine.playUiTap()
    bluetoothManager.startScan()
  }

  fun stopBluetoothScan() {
    bluetoothManager.stopScan()
  }

  fun startBluetoothHosting() {
    soundEngine.playUiTap()
    val currentStats = stats.value
    bluetoothManager.startHosting(
      hostName = currentStats.profileName,
      hostAvatarId = currentStats.avatarId,
      currentConfig = _setupConfig.value,
    )
  }

  fun stopBluetoothHosting() {
    soundEngine.playUiTap()
    stopBluetoothMusicSyncHeartbeat()
    bluetoothManager.broadcast(BluetoothMessage.RoomClosed("Host closed the Bluetooth room."))
    bluetoothLastMusicSync = null
    bluetoothManager.disconnectAll()
  }

  fun connectToBluetoothDevice(device: DiscoveredBluetoothDevice) {
    soundEngine.playUiTap()
    val currentStats = stats.value
    bluetoothManager.connectToHost(
      device = device,
      localPlayerName = currentStats.profileName,
      localAvatarId = currentStats.avatarId,
    )
  }

  fun updateBluetoothHostPlayerCount(count: Int) {
    setPlayerCount(count)
    broadcastLobbyStateIfHost()
  }

  fun updateBluetoothHostTokensPerPlayer(tokens: Int) {
    setTokensPerPlayer(tokens)
    broadcastLobbyStateIfHost()
  }

  fun updateBluetoothHostColor(color: PlayerColor) {
    setSeatColor(0, color)
    broadcastLobbyStateIfHost()
  }

  fun startBluetoothMatchAsHost() {
    val bt = bluetoothManager.uiState.value
    if (bt.role != BluetoothRole.HOST || bt.connectedGuests.isEmpty()) return
    soundEngine.playUiTap()

    val hostConfig = buildBluetoothHostConfig()
    val guests = bt.connectedGuests
    bluetoothMatchRole = BluetoothRole.HOST
    remoteGuestColors = guests.associate { it.assignedColor to it.peerId }
    guestLocalColor = hostConfig.seats.first().color
    bluetoothHostSeq = 0L

    guests.forEach { guest ->
      bluetoothManager.sendToPeer(
        peerId = guest.peerId,
        message = BluetoothMessage.StartMatch(
          config = hostConfig,
          assignedColor = guest.assignedColor,
        ),
      )
    }
    bluetoothManager.markInMatch(true)
    launchBluetoothHostActionLoop()
    startMatchInternal(
      config = hostConfig,
      isBluetooth = true,
      localColor = hostConfig.seats.first().color,
    )
    broadcastBluetoothSnapshotIfHost()
    broadcastBluetoothMusicSync(forceSnap = true)
  }

  fun openOnlineLobby(uid: String?) {
    soundEngine.playUiTap()
    onlineLocalUid = uid
    _screen.value = AppScreen.ONLINE_LOBBY
    if (uid != null && _onlineState.value.activeRoom == null) {
      startObservingOnlinePublicRooms()
    } else if (uid == null) {
      stopAllOnlineObservers()
      _onlineState.value = OnlineUiState()
    }
  }

  fun onOnlineAuthChanged(uid: String?) {
    if (uid == null) {
      onlineLocalUid = null
      stopAllOnlineObservers()
      _onlineState.value = OnlineUiState()
      onlineMatchRole = OnlineRole.NONE
      onlineMemberUidByColor = emptyMap()
      onlineLocalColor = null
      return
    }
    val changed = onlineLocalUid != uid
    onlineLocalUid = uid
    if (_screen.value == AppScreen.ONLINE_LOBBY && _onlineState.value.activeRoom == null && (changed || onlinePublicRoomsJob == null)) {
      startObservingOnlinePublicRooms()
    }
  }

  fun refreshOnlinePublicRooms() {
    soundEngine.playUiTap()
    if (onlineLocalUid != null && _onlineState.value.activeRoom == null) {
      startObservingOnlinePublicRooms()
    }
  }

  fun updateOnlineRoomCodeInput(code: String) {
    val sanitized = code.uppercase().filter { it.isLetterOrDigit() }.take(16)
    _onlineState.update { it.copy(roomCodeInput = sanitized, errorMessage = null) }
  }

  fun createOnlineRoom(publicRoom: Boolean) {
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Creating online room…") }
      val curStats = stats.value
      val res = onlineRepository.createRoom(
        playerName = curStats.profileName,
        avatarId = curStats.avatarId,
        publicRoom = publicRoom,
        config = _setupConfig.value,
      )
      res.onSuccess { room ->
        enterOnlineRoom(room)
      }.onFailure { err ->
        _onlineState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Failed to create room.",
          )
        }
      }
    }
  }

  fun joinOnlineRoomByCode(rawCode: String = _onlineState.value.roomCodeInput) {
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Joining room…") }
      val curStats = stats.value
      val res = onlineRepository.joinRoom(
        rawCode = rawCode,
        playerName = curStats.profileName,
        avatarId = curStats.avatarId,
      )
      res.onSuccess { room ->
        enterOnlineRoom(room)
      }.onFailure { err ->
        _onlineState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Unable to join room.",
          )
        }
      }
    }
  }

  fun quickMatchOnline() {
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Finding an open match…") }
      val curStats = stats.value
      val res = onlineRepository.quickMatch(
        playerName = curStats.profileName,
        avatarId = curStats.avatarId,
        fallbackConfig = _setupConfig.value,
      )
      res.onSuccess { room ->
        enterOnlineRoom(room)
      }.onFailure { err ->
        _onlineState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Quick match failed.",
          )
        }
      }
    }
  }

  fun updateOnlineRoomConfig(
    publicRoom: Boolean,
    maxPlayers: Int,
    tokensPerPlayer: Int,
    hostColor: PlayerColor,
  ) {
    val room = _onlineState.value.activeRoom ?: return
    if (room.hostUid != onlineLocalUid) return
    setPlayerCount(maxPlayers)
    setTokensPerPlayer(tokensPerPlayer)
    setSeatColor(0, hostColor)
    val updatedRules = _setupConfig.value.rules.copy(
      tokensPerPlayer = tokensPerPlayer.coerceIn(1, 4),
      teamMode = _setupConfig.value.rules.teamMode && LudoRules.isTeamModeSupported(maxPlayers),
    )
    viewModelScope.launch {
      val res = onlineRepository.updateHostLobbyConfig(
        roomCode = room.roomCode,
        publicRoom = publicRoom,
        maxPlayers = maxPlayers,
        hostColor = hostColor,
        rules = updatedRules,
      )
      res.onFailure { err ->
        _onlineState.update { it.copy(errorMessage = err.localizedMessage ?: "Failed to update room settings.") }
      }
    }
  }

  fun leaveActiveOnlineRoom() {
    soundEngine.playUiTap()
    val room = _onlineState.value.activeRoom ?: return
    onlineRoomJob?.cancel()
    onlineRoomJob = null
    onlineEventsJob?.cancel()
    onlineEventsJob = null
    onlineGuestQueueJob?.cancel()
    onlineGuestQueueJob = null
    onlineMatchRole = OnlineRole.NONE
    onlineMemberUidByColor = emptyMap()
    onlineLocalColor = null
    onlineMatchStartedForRoomCode = null
    _onlineState.update { it.copy(activeRoom = null, isBusy = false, statusMessage = null, errorMessage = null) }
    viewModelScope.launch {
      onlineRepository.leaveWaitingRoom(room.roomCode)
      if (onlineLocalUid != null) {
        startObservingOnlinePublicRooms()
      }
    }
  }

  fun leaveOnlineLobby() {
    soundEngine.playUiTap()
    val room = _onlineState.value.activeRoom
    stopAllOnlineObservers()
    onlineMatchRole = OnlineRole.NONE
    onlineMemberUidByColor = emptyMap()
    onlineLocalColor = null
    onlineMatchStartedForRoomCode = null
    _onlineState.value = OnlineUiState()
    if (room != null) {
      viewModelScope.launch {
        onlineRepository.leaveWaitingRoom(room.roomCode)
      }
    }
    _hubTab.value = HubTab.PLAY
    _screen.value = AppScreen.PLAY_HUB
  }

  fun startOnlineMatchAsHost() {
    val room = _onlineState.value.activeRoom ?: return
    val uid = onlineLocalUid ?: return
    if (room.hostUid != uid || room.members.size < 2) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineRepository.startMatch(room)
      res.onSuccess { matchConfig ->
        val hostSeat = matchConfig.seats.firstOrNull { it.color == room.hostColor } ?: matchConfig.seats.first()
        val finalizedMembers = room.members.take(4)
        val memberColors = mutableMapOf<PlayerColor, String>()
        finalizedMembers.forEachIndexed { idx, member ->
          val seatColor = matchConfig.seats.getOrNull(idx)?.color ?: member.color
          if (member.uid != uid) {
            memberColors[seatColor] = member.uid
          }
        }
        onlineMatchStartedForRoomCode = room.roomCode
        onlineMatchRole = OnlineRole.HOST
        onlineMemberUidByColor = memberColors
        onlineLocalColor = hostSeat.color
        onlineHostSeq = 0
        onlineGuestSentActionKey = null
        processedOnlineEventIds.clear()

        _onlineState.update { it.copy(isBusy = false) }
        startObservingOnlineEvents(room.roomCode)
        startMatchInternal(
          config = matchConfig,
          isBluetooth = false,
          isOnline = true,
          localColor = hostSeat.color,
        )
      }.onFailure { err ->
        _onlineState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Unable to start online match.")
        }
      }
    }
  }

  fun openCustomRules() {
    soundEngine.playUiTap()
    _screen.value = AppScreen.CUSTOM_RULES
  }

  fun backToHome() {
    soundEngine.playUiTap()
    turnJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()
    if (_gameState.value.isBluetoothMatch || bluetoothManager.uiState.value.role != BluetoothRole.NONE) {
      if (bluetoothManager.uiState.value.role == BluetoothRole.HOST) {
        bluetoothManager.broadcast(BluetoothMessage.RoomClosed("Host ended the Bluetooth match."))
      }
      stopBluetoothMusicSyncHeartbeat()
      bluetoothHostActionQueueJob?.cancel()
      bluetoothHostActionQueueJob = null
      bluetoothGuestQueueJob?.cancel()
      bluetoothGuestQueueJob = null
      bluetoothMatchRole = BluetoothRole.NONE
      remoteGuestColors = emptyMap()
      guestLocalColor = null
      bluetoothGuestSentActionKey = null
      bluetoothLastMusicSync = null
      bluetoothManager.disconnectAll()
    }
    if (_gameState.value.isOnlineMatch || _onlineState.value.activeRoom != null) {
      val room = _onlineState.value.activeRoom
      val role = onlineMatchRole
      val localColor = onlineLocalColor
      val gameOver = _gameState.value.phase == TurnPhase.GAME_OVER
      stopAllOnlineObservers()
      onlineMatchRole = OnlineRole.NONE
      onlineMemberUidByColor = emptyMap()
      onlineLocalColor = null
      onlineGuestSentActionKey = null
      onlineMatchStartedForRoomCode = null
      _onlineState.value = OnlineUiState()
      if (room != null && !gameOver) {
        viewModelScope.launch {
          when {
            role == OnlineRole.HOST -> {
              onlineRepository.finishOrCloseRoom(room.roomCode, "closed")
            }
            role == OnlineRole.GUEST && localColor != null -> {
              val uidPrefix = (onlineLocalUid ?: "guest").replace(Regex("[^a-zA-Z0-9_-]"), "").take(8).ifEmpty { "guest" }
              onlineRepository.sendEvent(
                roomCode = room.roomCode,
                memberUids = room.memberUids,
                eventId = "left_${uidPrefix}_${System.currentTimeMillis()}",
                kind = "PLAYER_LEFT",
                playerColor = localColor,
              )
            }
            else -> {
              onlineRepository.leaveWaitingRoom(room.roomCode)
            }
          }
        }
      }
    }
    _gameState.update { it.copy(isPaused = false) }
    _hubTab.value = HubTab.PLAY
    _screen.value = AppScreen.PLAY_HUB
  }

  fun setPlayerCount(count: Int) {
    soundEngine.playUiTap()
    userEditedSetupBeforeLoad = true
    _setupConfig.update { cfg ->
      val nextCount = count.coerceIn(2, 4)
      val nextSeats = cfg.seats.toMutableList()
      val availablePool = PlayerColor.ALL_COLORS.toMutableList()
      val fixedFirstFour = MutableList<PlayerColor?>(4) { null }
      for (i in 0 until 4) {
        val c = nextSeats[i].color
        if (c in availablePool) {
          fixedFirstFour[i] = c
          availablePool.remove(c)
        }
      }
      for (i in 0 until 4) {
        if (fixedFirstFour[i] == null) {
          fixedFirstFour[i] = availablePool.removeAt(0)
        }
      }
      for (i in 0 until 4) {
        val seat = nextSeats[i]
        val targetColor = fixedFirstFour[i]!!
        if (seat.color != targetColor) {
          val updatedName = if (seat.isBot && seat.name == seat.color.botName) targetColor.botName else seat.name
          nextSeats[i] = seat.copy(color = targetColor, name = updatedName)
        }
      }
      val nextRules = if (!LudoRules.isTeamModeSupported(nextCount) && cfg.rules.teamMode) {
        cfg.rules.copy(teamMode = false)
      } else cfg.rules
      cfg.copy(playerCount = nextCount, seats = nextSeats, rules = nextRules)
    }
  }

  fun setSeatIsBot(seatIndex: Int, isBot: Boolean) {
    soundEngine.playUiTap()
    userEditedSetupBeforeLoad = true
    _setupConfig.update { cfg ->
      val seats = cfg.seats.toMutableList()
      val current = seats[seatIndex]
      val updatedName = when {
        isBot && (current.name.isBlank() || current.name.startsWith("Player ")) -> current.color.botName
        !isBot && (current.name.isBlank() || current.name == current.color.botName) -> "Player ${seatIndex + 1}"
        else -> current.name
      }
      seats[seatIndex] = current.copy(isBot = isBot, name = updatedName)
      cfg.copy(seats = seats)
    }
  }

  fun setSeatDifficulty(seatIndex: Int, difficulty: AiDifficulty) {
    soundEngine.playUiTap()
    userEditedSetupBeforeLoad = true
    _setupConfig.update { cfg ->
      val seats = cfg.seats.toMutableList()
      seats[seatIndex] = seats[seatIndex].copy(difficulty = difficulty)
      cfg.copy(seats = seats)
    }
  }

  fun setSeatName(seatIndex: Int, name: String) {
    userEditedSetupBeforeLoad = true
    val sanitized = name.take(16)
    _setupConfig.update { cfg ->
      val seats = cfg.seats.toMutableList()
      seats[seatIndex] = seats[seatIndex].copy(name = sanitized)
      cfg.copy(seats = seats)
    }
  }

  fun setSeatColor(seatIndex: Int, newColor: PlayerColor) {
    soundEngine.playUiTap()
    userEditedSetupBeforeLoad = true
    _setupConfig.update { cfg ->
      val seats = cfg.seats.toMutableList()
      val oldColor = seats[seatIndex].color
      if (oldColor == newColor) return@update cfg

      val otherIdx = seats.indexOfFirst { it.seatIndex != seatIndex && it.color == newColor }
      if (otherIdx >= 0) {
        val otherSeat = seats[otherIdx]
        val updatedOtherName = if (otherSeat.isBot && otherSeat.name == newColor.botName) {
          oldColor.botName
        } else otherSeat.name
        seats[otherIdx] = otherSeat.copy(color = oldColor, name = updatedOtherName)
      }
      val targetSeat = seats[seatIndex]
      val updatedTargetName = if (targetSeat.isBot && targetSeat.name == oldColor.botName) {
        newColor.botName
      } else targetSeat.name
      seats[seatIndex] = targetSeat.copy(color = newColor, name = updatedTargetName)
      cfg.copy(seats = seats)
    }
  }

  fun setTokensPerPlayer(count: Int) {
    updateRules { it.copy(tokensPerPlayer = count.coerceIn(1, 4)) }
  }

  fun updateRules(transform: (LudoRules) -> LudoRules) {
    soundEngine.playUiTap()
    userEditedSetupBeforeLoad = true
    _setupConfig.update { cfg ->
      val next = transform(cfg.rules)
      val normalized = next.copy(
        teamMode = next.teamMode && LudoRules.isTeamModeSupported(cfg.playerCount),
        tokensPerPlayer = next.tokensPerPlayer.coerceIn(1, 4),
        diceCount = next.diceCount.coerceIn(1, 2),
      )
      cfg.copy(rules = normalized)
    }
  }

  fun startMatch(config: MatchConfig = _setupConfig.value) {
    soundEngine.playUiTap()
    stopBluetoothMusicSyncHeartbeat()
    bluetoothHostActionQueueJob?.cancel()
    bluetoothHostActionQueueJob = null
    bluetoothGuestQueueJob?.cancel()
    bluetoothGuestQueueJob = null
    bluetoothMatchRole = BluetoothRole.NONE
    remoteGuestColors = emptyMap()
    guestLocalColor = null
    bluetoothGuestSentActionKey = null
    onlineMatchRole = OnlineRole.NONE
    onlineMemberUidByColor = emptyMap()
    onlineLocalColor = null
    onlineGuestSentActionKey = null
    _tournamentState.update { it?.copy(activeMatchId = null) }
    startMatchInternal(config = config, isBluetooth = false, isOnline = false, localColor = null)
  }

  private fun startMatchInternal(
    config: MatchConfig,
    isBluetooth: Boolean,
    isOnline: Boolean = false,
    localColor: PlayerColor?,
    tournamentMatchLabel: String? = null,
  ) {
    turnJob?.cancel()
    burstJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()

    val isTournament = tournamentMatchLabel != null
    if (!isBluetooth && !isOnline && !isTournament) {
      viewModelScope.launch {
        statsRepository.saveMatchConfig(config)
      }
    }

    val players = LudoEngine.buildPlayers(config)
    val boardLayout = BoardLayout.forPlayerCount(players.size)
    val initialTokens = LudoEngine.initialTokens(players, config.rules.tokensPerPlayer, boardLayout)
    val firstPlayer = players.first()
    val diceInit = List(config.rules.diceCount) { 6 }
    val isRemote = isBluetooth || isOnline
    val isQuickOnline = isOnline && (_onlineState.value.activeRoom?.isQuickMatch == true)

    activeReplayModeLabel = when {
      tournamentMatchLabel != null -> "Tournament • $tournamentMatchLabel"
      isQuickOnline -> "Quick Online"
      isOnline -> "Friends Online"
      isBluetooth -> "Bluetooth"
      players.any { it.isAi } && players.any { !it.isAi } -> "vs Bots"
      players.all { it.isAi } -> "Bots Arena"
      else -> "Pass & Play"
    }
    val initCaps = players.associate { it.color to 0 }
    liveReplayFrames.clear()
    liveReplayFrames += ReplayFrame(
      stepIndex = 0,
      turnNumber = 1,
      actorColor = firstPlayer.color,
      eventType = ReplayEventType.START,
      summary = "$activeReplayModeLabel started (${players.joinToString(" vs ") { it.name }})",
      tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(initialTokens),
      tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(initialTokens),
      capturesByPlayer = initCaps,
    )

    val initialStatus = when {
      firstPlayer.isAi -> "${firstPlayer.name}'s turn…"
      isRemote && localColor != null && firstPlayer.color != localColor -> "Waiting for ${firstPlayer.name}…"
      else -> "${firstPlayer.name}'s turn — Tap to roll"
    }

    _gameState.value = LudoGameUiState(
      config = config,
      players = players,
      tokens = initialTokens,
      currentTurnColor = firstPlayer.color,
      phase = TurnPhase.WAITING_FOR_ROLL,
      diceValues = diceInit,
      remainingDice = emptyList(),
      selectedDieIndex = 0,
      earnedBonusThisRoll = false,
      consecutiveSixes = 0,
      legalTokenIds = emptyList(),
      statusMessage = initialStatus,
      isPaused = false,
      finishedOrder = emptyList(),
      winningColors = emptyList(),
      turnCount = 1,
      turnTimerRemainingSec = config.rules.turnTimerSeconds,
      capturesByPlayer = initCaps,
      sixesByPlayer = initCaps,
      lastMatchRank = 0,
      lastMatchPlacementCoins = 0,
      lastMatchFirstOpeningCoins = 0,
      lastMatchFirstHomeCoins = 0,
      lastMatchEarnedCoins = 0,
      firstOpeningBonusOwner = null,
      firstHomeBonusOwner = null,
      liveBonusBanner = null,
      isBluetoothMatch = isBluetooth,
      localBluetoothColor = if (isBluetooth) localColor else null,
      isOnlineMatch = isOnline,
      isQuickOnlineMatch = isQuickOnline,
      localOnlineColor = if (isOnline) localColor else null,
      isTournamentMatch = isTournament,
      tournamentMatchLabel = tournamentMatchLabel,
    )
    _screen.value = AppScreen.GAME

    val isHostOrLocal = !isRemote ||
      (isBluetooth && bluetoothMatchRole == BluetoothRole.HOST) ||
      (isOnline && onlineMatchRole == OnlineRole.HOST)
    if (isHostOrLocal) {
      if (firstPlayer.isAi) {
        scheduleAiRoll()
      } else if (!isRemoteTurn(firstPlayer.color)) {
        startHumanTurnTimerIfNeeded()
      }
    }
  }

  fun restartMatch() {
    val state = _gameState.value
    if (state.isOnlineMatch || state.isTournamentMatch) return
    if (state.isBluetoothMatch) {
      if (bluetoothMatchRole == BluetoothRole.HOST) {
        startBluetoothMatchAsHost()
      }
      return
    }
    startMatch(state.config)
  }

  fun pauseGame() {
    if (_screen.value != AppScreen.GAME) return
    if (_gameState.value.phase == TurnPhase.GAME_OVER) return
    soundEngine.playUiTap()
    _gameState.update { it.copy(isPaused = true) }
  }

  fun resumeGame() {
    soundEngine.playUiTap()
    _gameState.update { it.copy(isPaused = false) }
    val state = _gameState.value
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      bluetoothManager.sendToHost(BluetoothMessage.ActionRequestSync)
    }
  }

  fun setRulesDialogVisible(visible: Boolean) {
    soundEngine.playUiTap()
    _gameState.update { it.copy(showRulesDialog = visible) }
  }

  fun resetStats() {
    soundEngine.playUiTap()
    viewModelScope.launch {
      statsRepository.resetStats()
    }
  }

  fun onDiceTapped() {
    val state = _gameState.value
    if (!state.isLocalTurn || state.phase != TurnPhase.WAITING_FOR_ROLL) return
    timerJob?.cancel()
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      val key = "BT_ROLL_${state.turnCount}_${state.currentTurnColor}_${state.diceRollId}"
      if (bluetoothGuestSentActionKey != key) {
        bluetoothGuestSentActionKey = key
        bluetoothManager.sendToHost(BluetoothMessage.ActionRoll)
      }
      return
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
      val key = "ROLL_${state.turnCount}_${state.currentTurnColor}_${state.diceRollId}"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        sendOnlineGuestAction("ACTION_ROLL", state.currentTurnColor)
      }
      return
    }
    launchDiceRoll(autoPlayOnComplete = false)
  }

  fun onSelectRemainingDie(index: Int) {
    val state = _gameState.value
    if (!state.isLocalTurn || state.phase != TurnPhase.CHOOSING_TOKEN) return
    if (index !in state.remainingDice.indices) return
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      soundEngine.playUiTap()
      bluetoothManager.sendToHost(BluetoothMessage.ActionSelectDie(index))
      return
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
      soundEngine.playUiTap()
      sendOnlineGuestAction("ACTION_SELECT_DIE", state.currentTurnColor, dieIndex = index)
      return
    }
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      bluetoothManager.broadcast(BluetoothMessage.SelectDieResult(state.currentTurnColor, index))
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
      broadcastOnlineHostResult("SELECT_DIE_RESULT", state.currentTurnColor, dieIndex = index)
    }
    applySelectRemainingDieLocal(index)
  }

  private fun applySelectRemainingDieLocal(index: Int) {
    val state = _gameState.value
    if (index !in state.remainingDice.indices) return
    soundEngine.playUiTap()
    val dieVal = state.remainingDice[index]
    val legal = LudoEngine.legalTokenIds(
      tokens = state.tokens,
      color = state.currentTurnColor,
      diceValue = dieVal,
      rules = state.config.rules,
      players = state.players,
    )
    val forcedCap = LudoEngine.isForcedCaptureActive(
      tokens = state.tokens,
      color = state.currentTurnColor,
      diceValue = dieVal,
      rules = state.config.rules,
      players = state.players,
    )
    val moverName = state.currentPlayer?.name ?: state.currentTurnColor.displayName
    _gameState.update {
      it.copy(
        selectedDieIndex = index,
        legalTokenIds = legal,
        statusMessage = when {
          legal.isEmpty() -> "No moves for $dieVal — pick the other die"
          forcedCap -> "Forced capture with $dieVal! Tap a glowing token"
          else -> "$moverName: tap a glowing token for $dieVal"
        },
      )
    }
  }

  fun onSkipMove() {
    val state = _gameState.value
    if (!state.isLocalTurn || state.phase != TurnPhase.CHOOSING_TOKEN) return
    if (state.config.rules.mustMoveIfAvailable) return
    timerJob?.cancel()
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      val key = "BT_SKIP_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}"
      if (bluetoothGuestSentActionKey != key) {
        bluetoothGuestSentActionKey = key
        soundEngine.playUiTap()
        bluetoothManager.sendToHost(BluetoothMessage.ActionSkip)
      }
      return
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
      val key = "SKIP_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        soundEngine.playUiTap()
        sendOnlineGuestAction("ACTION_SKIP", state.currentTurnColor)
      }
      return
    }
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      bluetoothManager.broadcast(BluetoothMessage.SkipResult(state.currentTurnColor))
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
      broadcastOnlineHostResult("SKIP_RESULT", state.currentTurnColor)
    }
    soundEngine.playUiTap()
    recordReplaySkipFrame(state.currentTurnColor, "${state.currentPlayer?.name ?: state.currentTurnColor.displayName} skipped move")
    turnJob?.cancel()
    turnJob = viewModelScope.launch {
      finishHumanTurnOrBonus()
    }
  }

  fun onTokenTapped(tokenId: Int) {
    val state = _gameState.value
    if (!state.isLocalTurn || state.phase != TurnPhase.CHOOSING_TOKEN) return
    if (tokenId !in state.legalTokenIds) return
    if (state.remainingDice.isEmpty()) return
    val dieIdx = state.selectedDieIndex.coerceIn(state.remainingDice.indices)
    val dieVal = state.remainingDice[dieIdx]

    timerJob?.cancel()
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      val key = "BT_MOVE_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}_$dieIdx"
      if (bluetoothGuestSentActionKey != key) {
        bluetoothGuestSentActionKey = key
        bluetoothManager.sendToHost(BluetoothMessage.ActionMove(tokenId = tokenId, dieIndex = dieIdx))
      }
      return
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
      val key = "MOVE_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}_$dieIdx"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        sendOnlineGuestAction("ACTION_MOVE", state.currentTurnColor, dieIndex = dieIdx, tokenId = tokenId)
      }
      return
    }
    turnJob?.cancel()
    turnJob = viewModelScope.launch {
      executeHumanSingleDieMove(state.currentTurnColor, tokenId, dieIdx, dieVal)
    }
  }

  private fun startHumanTurnTimerIfNeeded() {
    timerJob?.cancel()
    val state = _gameState.value
    val limit = state.config.rules.turnTimerSeconds
    if (limit <= 0) return
    if (state.currentPlayer?.isAi != false) return
    if (state.phase != TurnPhase.WAITING_FOR_ROLL && state.phase != TurnPhase.CHOOSING_TOKEN) return

    _gameState.update { it.copy(turnTimerRemainingSec = limit) }
    timerJob = viewModelScope.launch {
      var remaining = limit
      while (remaining > 0) {
        delay(1000)
        waitWhilePaused()
        val cur = _gameState.value
        if (cur.phase != TurnPhase.WAITING_FOR_ROLL && cur.phase != TurnPhase.CHOOSING_TOKEN) return@launch
        if (cur.currentPlayer?.isAi == true) return@launch
        remaining--
        _gameState.update { it.copy(turnTimerRemainingSec = remaining) }
      }
      // Time expired -> auto-play only on authoritative Host or local matches
      val expiredState = _gameState.value
      val isRemoteGuestClient = (expiredState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) ||
        (expiredState.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST)
      if (isRemoteGuestClient) return@launch
      if (expiredState.phase == TurnPhase.WAITING_FOR_ROLL) {
        launchDiceRoll(autoPlayOnComplete = true)
      } else if (expiredState.phase == TurnPhase.CHOOSING_TOKEN) {
        autoPlayRemainingHumanDice()
      }
    }
  }

  private fun autoPlayRemainingHumanDice() {
    turnJob?.cancel()
    turnJob = viewModelScope.launch {
      val state = _gameState.value
      val mover = state.currentPlayer ?: return@launch
      executeAiOrAutoDiceLoop(mover, isTimedOutAuto = true)
    }
  }

  private fun scheduleAiRoll() {
    timerJob?.cancel()
    turnJob?.cancel()
    turnJob = viewModelScope.launch {
      waitWhilePaused()
      delay(420)
      waitWhilePaused()
      launchDiceRollInternal(autoPlayOnComplete = true)
    }
  }

  private fun launchDiceRoll(autoPlayOnComplete: Boolean, fixedDice: List<Int>? = null) {
    turnJob?.cancel()
    turnJob = viewModelScope.launch {
      launchDiceRollInternal(autoPlayOnComplete = autoPlayOnComplete, fixedDice = fixedDice)
    }
  }

  private suspend fun launchDiceRollInternal(
    autoPlayOnComplete: Boolean,
    fixedDice: List<Int>? = null,
  ) {
    val startState = _gameState.value
    if (startState.phase != TurnPhase.WAITING_FOR_ROLL) return
    val mover = startState.currentPlayer ?: return
    val rules = startState.config.rules
    val diceCount = rules.diceCount.coerceIn(1, 2)

    // Decide the exact final result before animating so the 3D die lands on this face
    val finalRolled = fixedDice?.take(diceCount)?.takeIf { it.size == diceCount }
      ?: List(diceCount) { Random.nextInt(1, 7) }
    val sixCount = finalRolled.count { it == 6 }

    if (fixedDice == null && startState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      bluetoothManager.broadcast(BluetoothMessage.RollResult(mover.color, finalRolled))
    }
    if (fixedDice == null && startState.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
      broadcastOnlineHostResult("ROLL_RESULT", mover.color, diceValues = finalRolled)
    }

    soundEngine.playDiceRoll()
    _gameState.update {
      it.copy(
        phase = TurnPhase.ROLLING,
        diceRollId = it.diceRollId + 1L,
        legalTokenIds = emptyList(),
        statusMessage = if (autoPlayOnComplete && !mover.isAi) {
          "${mover.name} timed out — Rolling…"
        } else {
          "${mover.name} is rolling…"
        },
      )
    }

    // Fast mid-air tumble cycling random faces (~480ms), then reveal exact finalRolled before cube flattens (~260ms)
    val frameDelaysMs = listOf(55L, 65L, 75L, 85L, 95L, 105L)
    var prevDisplay = _gameState.value.diceValues
    for (stepDelay in frameDelaysMs) {
      waitWhilePaused()
      val nextDisplay = List(diceCount) { idx ->
        var face = Random.nextInt(1, 7)
        val prevFace = prevDisplay.getOrNull(idx)
        if (face == prevFace) {
          face = (face % 6) + 1
        }
        face
      }
      prevDisplay = nextDisplay
      _gameState.update { it.copy(diceValues = nextDisplay) }
      delay(stepDelay)
    }

    waitWhilePaused()
    _gameState.update { it.copy(diceValues = finalRolled) }
    delay(260)

    waitWhilePaused()
    val updatedSixes = _gameState.value.sixesByPlayer.toMutableMap()
    if (sixCount > 0) {
      updatedSixes[mover.color] = (updatedSixes[mover.color] ?: 0) + sixCount
      if (isLocalHumanEligibleForActionMissions(startState, mover.color)) {
        viewModelScope.launch {
          statsRepository.recordDailyMissionEvent(
            isEligibleForActionMissions = true,
            sixesDelta = sixCount,
          )
        }
      }
    }

    val nextConsecutiveSixes = if (sixCount > 0) _gameState.value.consecutiveSixes + 1 else 0
    val earnedSixBonus = sixCount > 0 && rules.extraTurnOnSix

    // Land on exact decided face with landing sound & light haptic feedback
    soundEngine.playDiceLand(isSix = sixCount > 0)
    _gameState.update {
      it.copy(
        diceValues = finalRolled,
        remainingDice = finalRolled,
        selectedDieIndex = 0,
        sixCelebrationId = if (sixCount > 0) it.sixCelebrationId + 1L else it.sixCelebrationId,
        earnedBonusThisRoll = earnedSixBonus,
        consecutiveSixes = nextConsecutiveSixes,
        sixesByPlayer = updatedSixes,
      )
    }

    val rolledSnapshot = _gameState.value
    liveReplayFrames += ReplayFrame(
      stepIndex = liveReplayFrames.size,
      turnNumber = rolledSnapshot.turnCount,
      actorColor = mover.color,
      eventType = ReplayEventType.DICE_ROLL,
      diceValues = finalRolled,
      summary = "${mover.name} rolled ${finalRolled.joinToString(" & ")}",
      tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(rolledSnapshot.tokens),
      tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(rolledSnapshot.tokens),
      capturesByPlayer = rolledSnapshot.capturesByPlayer,
    )

    // Settle beat on the landed face (brings total roll presentation to ~1 second)
    delay(260)
    waitWhilePaused()

    // Check three 6s in a row penalty
    if (nextConsecutiveSixes >= 3 && rules.threeSixesPenalty != ThreeSixesPenalty.NO_LIMIT) {
      when (rules.threeSixesPenalty) {
        ThreeSixesPenalty.LOSE_TURN -> {
          val msg = "${mover.name} rolled three 6s in a row — Turn lost!"
          _gameState.update {
            it.copy(statusMessage = msg)
          }
          val penaltySnap = _gameState.value
          liveReplayFrames += ReplayFrame(
            stepIndex = liveReplayFrames.size,
            turnNumber = penaltySnap.turnCount,
            actorColor = mover.color,
            eventType = ReplayEventType.PENALTY,
            diceValues = finalRolled,
            summary = msg,
            tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(penaltySnap.tokens),
            tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(penaltySnap.tokens),
            capturesByPlayer = penaltySnap.capturesByPlayer,
          )
          delay(850)
          waitWhilePaused()
          advanceTurn()
          return
        }
        ThreeSixesPenalty.TOKEN_GOES_HOME -> {
          val (updatedTokens, sentToken) = LudoEngine.sendLeadTokenHome(_gameState.value.tokens, mover.color)
          if (sentToken != null) {
            soundEngine.playCapture()
            val (bx, by) = BoardGeometry.tokenCenterNormalized(
              color = mover.color,
              tokenId = sentToken.id,
              progress = sentToken.progress,
              layout = sentToken.layout,
              tokensPerPlayer = rules.tokensPerPlayer,
              boardSlot = sentToken.boardSlot,
            )
            triggerCaptureBurst(bx, by, mover.color)
          }
          val msg = if (sentToken != null) {
            "${mover.name} rolled three 6s — Lead token sent home!"
          } else {
            "${mover.name} rolled three 6s — Turn lost!"
          }
          _gameState.update {
            it.copy(
              tokens = updatedTokens,
              statusMessage = msg,
            )
          }
          val penaltySnap = _gameState.value
          liveReplayFrames += ReplayFrame(
            stepIndex = liveReplayFrames.size,
            turnNumber = penaltySnap.turnCount,
            actorColor = mover.color,
            eventType = ReplayEventType.PENALTY,
            diceValues = finalRolled,
            summary = msg,
            tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(updatedTokens),
            tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(updatedTokens),
            capturesByPlayer = penaltySnap.capturesByPlayer,
          )
          delay(900)
          waitWhilePaused()
          advanceTurn()
          return
        }
        ThreeSixesPenalty.NO_LIMIT -> Unit
      }
    }

    val hasAnyLegal = finalRolled.any { d ->
      LudoEngine.legalTokenIds(_gameState.value.tokens, mover.color, d, rules, _gameState.value.players).isNotEmpty()
    }

    if (!hasAnyLegal) {
      val rolledText = finalRolled.joinToString(" & ")
      val msg = "${mover.name} rolled $rolledText — No legal moves"
      _gameState.update { it.copy(statusMessage = msg) }
      recordReplaySkipFrame(mover.color, msg)
      delay(680)
      waitWhilePaused()
      if (earnedSixBonus && _gameState.value.tokens[mover.color].orEmpty().any { !it.isFinished }) {
        grantBonusRoll(mover, "${mover.name} rolled a 6! Roll again!")
      } else {
        advanceTurn()
      }
      return
    }

    val curState = _gameState.value
    val isRemoteGuestClient = (curState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) ||
      (curState.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST)
    if (isRemoteGuestClient) {
      if (mover.color == curState.localSeatColor) {
        prepareHumanChoiceOrAutoSingleMove()
      } else {
        _gameState.update {
          it.copy(
            phase = TurnPhase.CHOOSING_TOKEN,
            legalTokenIds = emptyList(),
            statusMessage = "${mover.name} rolled ${finalRolled.joinToString(" & ")} — Choosing move…",
          )
        }
      }
    } else if (mover.isAi || autoPlayOnComplete) {
      _gameState.update { it.copy(statusMessage = "${mover.name} rolled ${finalRolled.joinToString(" & ")}!") }
      delay(250)
      waitWhilePaused()
      executeAiOrAutoDiceLoop(mover, isTimedOutAuto = autoPlayOnComplete && !mover.isAi)
    } else if (curState.isRemoteMatch && isRemoteTurn(mover.color)) {
      _gameState.update {
        it.copy(
          phase = TurnPhase.CHOOSING_TOKEN,
          legalTokenIds = emptyList(),
          statusMessage = "Waiting for ${mover.name} (${finalRolled.joinToString(" & ")})…",
        )
      }
    } else {
      prepareHumanChoiceOrAutoSingleMove()
    }
  }

  private suspend fun executeAiOrAutoDiceLoop(
    mover: PlayerConfig,
    isTimedOutAuto: Boolean,
  ) {
    while (_gameState.value.remainingDice.isNotEmpty() && _gameState.value.phase != TurnPhase.GAME_OVER) {
      waitWhilePaused()
      val state = _gameState.value
      val rules = state.config.rules
      val usable = state.remainingDice.any { d ->
        LudoEngine.legalTokenIds(state.tokens, mover.color, d, rules, state.players).isNotEmpty()
      }
      if (!usable) break

      val diff = if (isTimedOutAuto) AiDifficulty.MEDIUM else mover.difficulty
      val (dieIdx, tokenId) = LudoAi.chooseDieAndToken(
        difficulty = diff,
        tokens = state.tokens,
        players = state.players,
        aiColor = mover.color,
        remainingDice = state.remainingDice,
        rules = rules,
      )
      val dieVal = state.remainingDice[dieIdx]
      val decidedPromotion = pickPromotionIfReachingGoal(state.tokens, mover.color, tokenId, dieVal, rules)
      if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
        bluetoothManager.broadcast(
          BluetoothMessage.MoveResult(
            moverColor = mover.color,
            tokenId = tokenId,
            dieIndex = dieIdx,
            promotionName = decidedPromotion?.name,
          ),
        )
      }
      if (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
        broadcastOnlineHostResult(
          kind = "MOVE_RESULT",
          playerColor = mover.color,
          dieIndex = dieIdx,
          tokenId = tokenId,
          promotionName = decidedPromotion?.name.orEmpty(),
        )
      }
      val outcome = animateAndApplyMove(mover.color, tokenId, dieVal, decidedPromotion) ?: return

      val nextRemaining = _gameState.value.remainingDice.toMutableList()
      if (dieIdx in nextRemaining.indices) nextRemaining.removeAt(dieIdx)

      val moverDone = outcome.playerFinishedAllTokens
      _gameState.update {
        it.copy(
          remainingDice = if (moverDone) emptyList() else nextRemaining,
          earnedBonusThisRoll = it.earnedBonusThisRoll || outcome.earnedBonusTurn,
        )
      }
      if (outcome.winningColors.isNotEmpty() || moverDone) break
      if (nextRemaining.isNotEmpty()) delay(160)
    }

    val afterState = _gameState.value
    if (afterState.phase == TurnPhase.GAME_OVER) return
    val moverAllDone = afterState.tokens[mover.color].orEmpty().all { it.isFinished }
    if (!moverAllDone && afterState.earnedBonusThisRoll) {
      grantBonusRoll(mover, "${mover.name} earned a bonus roll!")
    } else {
      delay(160)
      waitWhilePaused()
      advanceTurn()
    }
  }

  private suspend fun executeHumanSingleDieMove(
    moverColor: PlayerColor,
    tokenId: Int,
    dieIdx: Int,
    dieVal: Int,
    fixedPromotion: ChessPromotion? = null,
  ) {
    val state = _gameState.value
    val decidedPromotion = if (fixedPromotion != null) {
      fixedPromotion
    } else {
      pickPromotionIfReachingGoal(state.tokens, moverColor, tokenId, dieVal, state.config.rules)
    }
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      bluetoothManager.broadcast(
        BluetoothMessage.MoveResult(
          moverColor = moverColor,
          tokenId = tokenId,
          dieIndex = dieIdx,
          promotionName = decidedPromotion?.name,
        ),
      )
    }
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
      broadcastOnlineHostResult(
        kind = "MOVE_RESULT",
        playerColor = moverColor,
        dieIndex = dieIdx,
        tokenId = tokenId,
        promotionName = decidedPromotion?.name.orEmpty(),
      )
    }
    val outcome = animateAndApplyMove(moverColor, tokenId, dieVal, decidedPromotion) ?: return
    if (_gameState.value.phase == TurnPhase.GAME_OVER) return

    val nextRemaining = _gameState.value.remainingDice.toMutableList()
    if (dieIdx in nextRemaining.indices) nextRemaining.removeAt(dieIdx)

    _gameState.update {
      it.copy(
        remainingDice = if (outcome.playerFinishedAllTokens) emptyList() else nextRemaining,
        earnedBonusThisRoll = it.earnedBonusThisRoll || outcome.earnedBonusTurn,
      )
    }

    val stateAfter = _gameState.value
    val hasMoreMoves = stateAfter.remainingDice.any { d ->
      LudoEngine.legalTokenIds(stateAfter.tokens, moverColor, d, stateAfter.config.rules, stateAfter.players).isNotEmpty()
    }

    if (!outcome.playerFinishedAllTokens && hasMoreMoves) {
      if (stateAfter.isRemoteMatch && isRemoteTurn(moverColor)) {
        _gameState.update {
          it.copy(
            phase = TurnPhase.CHOOSING_TOKEN,
            legalTokenIds = emptyList(),
            statusMessage = "Waiting for ${stateAfter.currentPlayer?.name ?: moverColor.displayName}…",
          )
        }
      } else {
        prepareHumanChoiceOrAutoSingleMove()
      }
    } else {
      finishHumanTurnOrBonus()
    }
  }

  private suspend fun finishHumanTurnOrBonus() {
    val state = _gameState.value
    val mover = state.currentPlayer ?: return
    val moverAllDone = state.tokens[mover.color].orEmpty().all { it.isFinished }
    if (!moverAllDone && state.earnedBonusThisRoll) {
      grantBonusRoll(mover, "${mover.name} earned a bonus roll!")
    } else {
      delay(140)
      waitWhilePaused()
      advanceTurn()
    }
  }

  private suspend fun prepareHumanChoiceOrAutoSingleMove() {
    val state = _gameState.value
    val mover = state.currentPlayer ?: return
    val rules = state.config.rules

    val firstUsableIdx = state.remainingDice.indexOfFirst { d ->
      LudoEngine.legalTokenIds(state.tokens, mover.color, d, rules, state.players).isNotEmpty()
    }
    if (firstUsableIdx < 0) {
      finishHumanTurnOrBonus()
      return
    }

    val dieVal = state.remainingDice[firstUsableIdx]
    val legalIds = LudoEngine.legalTokenIds(state.tokens, mover.color, dieVal, rules, state.players)
    val forcedCap = LudoEngine.isForcedCaptureActive(state.tokens, mover.color, dieVal, rules, state.players)

    // Auto-move only when there is 1 die left, 1 legal token, and movement is mandatory
    if (state.remainingDice.size == 1 && legalIds.size == 1 && rules.mustMoveIfAvailable) {
      _gameState.update {
        it.copy(
          phase = TurnPhase.ANIMATING_MOVE,
          selectedDieIndex = firstUsableIdx,
          legalTokenIds = emptyList(),
          statusMessage = if (forcedCap) "${mover.name} rolled $dieVal — Forced capture!" else "${mover.name} rolled $dieVal!",
        )
      }
      delay(200)
      waitWhilePaused()
      if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
        val key = "BT_AUTO_${state.turnCount}_${mover.color}_${state.remainingDice.size}_$firstUsableIdx"
        if (bluetoothGuestSentActionKey != key) {
          bluetoothGuestSentActionKey = key
          bluetoothManager.sendToHost(BluetoothMessage.ActionMove(tokenId = legalIds.first(), dieIndex = firstUsableIdx))
        }
      } else if (state.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
        val key = "AUTO_${state.turnCount}_${mover.color}_${state.remainingDice.size}_$firstUsableIdx"
        if (onlineGuestSentActionKey != key) {
          onlineGuestSentActionKey = key
          sendOnlineGuestAction("ACTION_MOVE", mover.color, dieIndex = firstUsableIdx, tokenId = legalIds.first())
        }
      } else {
        executeHumanSingleDieMove(mover.color, legalIds.first(), firstUsableIdx, dieVal)
      }
    } else {
      val diceText = state.remainingDice.joinToString(" & ")
      _gameState.update {
        it.copy(
          phase = TurnPhase.CHOOSING_TOKEN,
          selectedDieIndex = firstUsableIdx,
          legalTokenIds = legalIds,
          statusMessage = when {
            forcedCap -> "Forced capture with $dieVal! Tap a glowing token"
            state.remainingDice.size > 1 -> "Rolled $diceText — Tap a glowing token (using $dieVal)"
            else -> "${mover.name} rolled $dieVal — Tap a glowing token!"
          },
        )
      }
      startHumanTurnTimerIfNeeded()
    }
  }

  private fun pickPromotionIfReachingGoal(
    tokens: Map<PlayerColor, List<TokenState>>,
    moverColor: PlayerColor,
    tokenId: Int,
    diceValue: Int,
    rules: LudoRules,
  ): ChessPromotion? {
    val moverToken = tokens[moverColor]?.firstOrNull { it.id == tokenId } ?: return null
    val toProgress = LudoEngine.targetProgress(moverToken.progress, diceValue, rules, moverToken.layout)
    if (toProgress != moverToken.layout.goalProgress) return null
    val usedPromos = tokens[moverColor].orEmpty().mapNotNull { it.promotedPiece }.toSet()
    val unusedPromos = ChessPromotion.entries.filter { it !in usedPromos }
    return (unusedPromos.ifEmpty { ChessPromotion.entries.toList() }).random()
  }

  private suspend fun animateAndApplyMove(
    moverColor: PlayerColor,
    tokenId: Int,
    diceValue: Int,
    fixedPromotion: ChessPromotion? = null,
  ): com.example.game.MoveOutcome? {
    val stateSnapshot = _gameState.value
    val rules = stateSnapshot.config.rules
    val snapshotTokens = stateSnapshot.tokens
    val moverToken = snapshotTokens[moverColor]?.firstOrNull { it.id == tokenId } ?: return null
    val groupIds = LudoEngine.movingTokenGroupIds(snapshotTokens, moverColor, tokenId, rules)
    val fromProgress = moverToken.progress
    val toProgress = LudoEngine.targetProgress(fromProgress, diceValue, rules, moverToken.layout)

    _gameState.update {
      it.copy(
        phase = TurnPhase.ANIMATING_MOVE,
        legalTokenIds = emptyList(),
        activeMovingTokens = moverColor to groupIds,
      )
    }

    if (fromProgress == -1) {
      waitWhilePaused()
      soundEngine.playExitYard()
      setTokensProgress(moverColor, groupIds, 0)
      delay(230)
    } else {
      for (step in (fromProgress + 1)..toProgress) {
        waitWhilePaused()
        soundEngine.playHop(step - fromProgress - 1)
        setTokensProgress(moverColor, groupIds, step)
        delay(140)
      }
    }

    waitWhilePaused()
    val goalPromotion = fixedPromotion ?: pickPromotionIfReachingGoal(snapshotTokens, moverColor, tokenId, diceValue, rules)
    val (finalTokens, outcome) = LudoEngine.applyMove(
      tokens = snapshotTokens,
      moverColor = moverColor,
      tokenId = tokenId,
      diceValue = diceValue,
      rules = rules,
      players = stateSnapshot.players,
      finishedOrder = stateSnapshot.finishedOrder,
      goalPromotion = goalPromotion,
    )

    val moverName = stateSnapshot.players.firstOrNull { it.color == moverColor }?.name ?: moverColor.displayName
    val promotionNote = outcome.promotedPiece?.let { promo ->
      "Easter Egg! $moverName's pawn promoted to ${promo.title}!"
    }

    val updatedCaptures = _gameState.value.capturesByPlayer.toMutableMap()
    if (outcome.capturedTokens.isNotEmpty()) {
      updatedCaptures[moverColor] = (updatedCaptures[moverColor] ?: 0) + outcome.capturedTokens.size
      soundEngine.playCapture()
      val (cx, cy) = BoardGeometry.tokenCenterNormalized(
        color = moverColor,
        tokenId = tokenId,
        progress = outcome.toProgress,
        layout = moverToken.layout,
        tokensPerPlayer = rules.tokensPerPlayer,
        boardSlot = moverToken.boardSlot,
      )
      triggerCaptureBurst(cx, cy, outcome.capturedTokens.first().first)
    } else if (outcome.reachedGoal) {
      soundEngine.playGoalReach()
    } else if (outcome.landedOnSafeSquare && outcome.fromProgress >= 0) {
      soundEngine.playSafeLand()
    }

    val updatedFinishedOrder = if (outcome.playerFinishedAllTokens && moverColor !in _gameState.value.finishedOrder) {
      _gameState.value.finishedOrder + moverColor
    } else {
      _gameState.value.finishedOrder
    }

    liveReplayFrames += ReplayFrame(
      stepIndex = liveReplayFrames.size,
      turnNumber = stateSnapshot.turnCount,
      actorColor = moverColor,
      eventType = ReplayEventType.TOKEN_MOVE,
      diceValues = stateSnapshot.diceValues,
      usedDieValue = diceValue,
      movedTokenIds = outcome.movedTokenIds,
      fromProgress = fromProgress,
      toProgress = outcome.toProgress,
      capturedTokens = outcome.capturedTokens,
      reachedGoal = outcome.reachedGoal,
      promotedPiece = outcome.promotedPiece,
      summary = TournamentEngine.buildMoveSummary(moverName, tokenId, fromProgress, outcome, rules),
      tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(finalTokens),
      tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(finalTokens),
      capturesByPlayer = updatedCaptures.toMap(),
    )

    val currentBeforeBonus = _gameState.value
    val claimedFirstOpeningNow = outcome.fromProgress == -1 && currentBeforeBonus.firstOpeningBonusOwner == null
    val nextFirstOpeningOwner = if (claimedFirstOpeningNow) moverColor else currentBeforeBonus.firstOpeningBonusOwner
    val claimedFirstHomeNow = outcome.reachedGoal && currentBeforeBonus.firstHomeBonusOwner == null
    val nextFirstHomeOwner = if (claimedFirstHomeNow) moverColor else currentBeforeBonus.firstHomeBonusOwner

    if (claimedFirstHomeNow) {
      val bonusSuffix = if (stateSnapshot.isQuickOnlineMatch) " (+${MatchRewardCalculator.FIRST_HOME_BONUS_COINS} Coins)" else ""
      showLiveBonusBanner("First Home Bonus! $moverName$bonusSuffix")
    } else if (claimedFirstOpeningNow) {
      val bonusSuffix = if (stateSnapshot.isQuickOnlineMatch) " (+${MatchRewardCalculator.FIRST_OPENING_BONUS_COINS} Coins)" else ""
      showLiveBonusBanner("First Opening Bonus! $moverName$bonusSuffix")
      if (outcome.capturedTokens.isEmpty()) soundEngine.playSafeLand()
    }

    if ((outcome.capturedTokens.isNotEmpty() || outcome.reachedGoal) &&
      isLocalHumanEligibleForActionMissions(stateSnapshot, moverColor)
    ) {
      viewModelScope.launch {
        statsRepository.recordDailyMissionEvent(
          isEligibleForActionMissions = true,
          capturesDelta = outcome.capturedTokens.size,
          homeDelta = if (outcome.reachedGoal) 1 else 0,
        )
      }
    }

    if (outcome.winningColors.isNotEmpty()) {
      val finalState = _gameState.value
      val standings = LudoEngine.computeStandings(
        players = finalState.players,
        tokens = finalTokens,
        capturesByPlayer = updatedCaptures,
        finishedOrder = updatedFinishedOrder,
        winningColors = outcome.winningColors,
        rules = rules,
      )
      soundEngine.playWinFanfare()
      timerJob?.cancel()
      val winBanner = if (outcome.winningColors.size > 1) {
        val teamNum = (finalState.players.first { it.color == outcome.winningColors.first() }.teamId) + 1
        "Team $teamNum wins the match!"
      } else {
        val winnerName = finalState.players.firstOrNull { it.color == outcome.winningColors.first() }?.name ?: "Winner"
        "$winnerName wins the match!"
      }

      val localRank = finalState.localSeatColor?.let { seatColor ->
        standings.firstOrNull { it.player.color == seatColor }?.rank ?: 0
      } ?: 0
      val earnedFirstOpen = finalState.isQuickOnlineMatch &&
        finalState.localSeatColor != null &&
        nextFirstOpeningOwner == finalState.localSeatColor
      val earnedFirstHome = finalState.isQuickOnlineMatch &&
        finalState.localSeatColor != null &&
        nextFirstHomeOwner == finalState.localSeatColor

      val coinBreakdown = MatchRewardCalculator.calculate(
        isQuickOnline = finalState.isQuickOnlineMatch,
        rank = localRank,
        earnedFirstOpeningBonus = earnedFirstOpen,
        earnedFirstHomeBonus = earnedFirstHome,
      )

      _gameState.update {
        it.copy(
          tokens = finalTokens,
          activeMovingTokens = null,
          phase = TurnPhase.GAME_OVER,
          finishedOrder = updatedFinishedOrder,
          winningColors = outcome.winningColors,
          standings = standings,
          capturesByPlayer = updatedCaptures,
          firstOpeningBonusOwner = nextFirstOpeningOwner,
          firstHomeBonusOwner = nextFirstHomeOwner,
          lastMatchRank = localRank,
          lastMatchPlacementCoins = coinBreakdown.placementCoins,
          lastMatchFirstOpeningCoins = coinBreakdown.firstOpeningCoins,
          lastMatchFirstHomeCoins = coinBreakdown.firstHomeCoins,
          lastMatchEarnedCoins = coinBreakdown.totalCoins,
          lastPromotionAnnouncement = promotionNote ?: it.lastPromotionAnnouncement,
          statusMessage = winBanner,
        )
      }

      liveReplayFrames += ReplayFrame(
        stepIndex = liveReplayFrames.size,
        turnNumber = finalState.turnCount,
        actorColor = outcome.winningColors.first(),
        eventType = ReplayEventType.MATCH_END,
        summary = "$winBanner (${finalState.turnCount} turns)",
        tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(finalTokens),
        tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(finalTokens),
        capturesByPlayer = updatedCaptures.toMap(),
      )
      val curCosmetics = stats.value
      val finalizedReplay = MatchReplay(
        matchId = "replay_${System.currentTimeMillis()}",
        recordedAtMillis = System.currentTimeMillis(),
        modeLabel = activeReplayModeLabel,
        players = finalState.players,
        rules = rules,
        winningColors = outcome.winningColors,
        standings = standings,
        totalTurns = finalState.turnCount,
        boardThemeId = curCosmetics.equippedBoardTheme,
        diceThemeId = curCosmetics.equippedDiceTheme,
        tokenStyleId = curCosmetics.equippedTokenStyle,
        frames = liveReplayFrames.toList(),
      )
      viewModelScope.launch {
        replayRepository.saveLastReplay(finalizedReplay)
      }

      if (finalState.isTournamentMatch) {
        val tourney = _tournamentState.value
        val activeMatchId = tourney?.activeMatchId
        if (tourney != null && activeMatchId != null) {
          val node = tourney.findMatch(activeMatchId)
          val winnerSeatIndex = finalState.players
            .firstOrNull { it.color == outcome.winningColors.first() }
            ?.seatIndex ?: 0
          val winnerParticipant = if (winnerSeatIndex == 0) node?.playerA else node?.playerB
          if (winnerParticipant != null) {
            _tournamentState.value = TournamentEngine.recordMatchWinner(
              state = tourney,
              matchId = activeMatchId,
              winner = winnerParticipant,
              wasSimulated = false,
              turnsPlayed = finalState.turnCount,
              capturesCount = updatedCaptures.values.sum(),
            )
          }
        }
      }

      recordWinStats(
        players = finalState.players,
        winningColors = outcome.winningColors,
        totalTurns = finalState.turnCount,
        capturesByPlayer = updatedCaptures,
        sixesByPlayer = finalState.sixesByPlayer,
        isQuickOnlineMatch = finalState.isQuickOnlineMatch,
        localPlayerRank = localRank,
        earnedFirstOpeningBonus = earnedFirstOpen,
        earnedFirstHomeBonus = earnedFirstHome,
      )
      if (finalState.isOnlineMatch && onlineMatchRole == OnlineRole.HOST) {
        val room = _onlineState.value.activeRoom
        if (room != null) {
          val winnerUids = outcome.winningColors.mapNotNull { winColor ->
            onlineMemberUidByColor[winColor] ?: if (winColor == onlineLocalColor) onlineLocalUid else null
          }.distinct()
          viewModelScope.launch {
            onlineRepository.finishOrCloseRoom(room.roomCode, "finished", winnerUids)
          }
        }
      }
      if (finalState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
        broadcastBluetoothSnapshotIfHost()
      }
    } else {
      _gameState.update {
        it.copy(
          tokens = finalTokens,
          activeMovingTokens = null,
          finishedOrder = updatedFinishedOrder,
          capturesByPlayer = updatedCaptures,
          firstOpeningBonusOwner = nextFirstOpeningOwner,
          firstHomeBonusOwner = nextFirstHomeOwner,
          lastPromotionAnnouncement = promotionNote ?: it.lastPromotionAnnouncement,
          statusMessage = promotionNote ?: it.statusMessage,
        )
      }
      if (outcome.reachedGoal) {
        delay(650)
        waitWhilePaused()
      }
    }

    return outcome
  }

  private fun setTokensProgress(color: PlayerColor, tokenIds: List<Int>, progress: Int) {
    _gameState.update { state ->
      val updated = state.tokens.toMutableMap()
      val list = updated[color].orEmpty().map {
        if (it.id in tokenIds) it.copy(progress = progress) else it
      }
      updated[color] = list
      state.copy(tokens = updated)
    }
  }

  private suspend fun grantBonusRoll(mover: PlayerConfig, message: String) {
    onlineGuestSentActionKey = null
    bluetoothGuestSentActionKey = null
    val state = _gameState.value
    val displayMessage = if (state.isRemoteMatch && isRemoteTurn(mover.color)) {
      "${mover.name} earned a bonus roll!"
    } else {
      message
    }
    _gameState.update {
      it.copy(
        phase = TurnPhase.WAITING_FOR_ROLL,
        remainingDice = emptyList(),
        earnedBonusThisRoll = false,
        legalTokenIds = emptyList(),
        statusMessage = displayMessage,
      )
    }
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      broadcastBluetoothSnapshotIfHost()
    }
    val isHostOrLocal = !state.isRemoteMatch ||
      (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) ||
      (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST)
    if (isHostOrLocal) {
      if (mover.isAi) {
        delay(340)
        waitWhilePaused()
        launchDiceRollInternal(autoPlayOnComplete = true)
      } else if (!isRemoteTurn(mover.color)) {
        startHumanTurnTimerIfNeeded()
      }
    }
  }

  private fun advanceTurn() {
    timerJob?.cancel()
    onlineGuestSentActionKey = null
    bluetoothGuestSentActionKey = null
    val state = _gameState.value
    val nextColor = LudoEngine.nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens)
    val nextPlayer = state.players.firstOrNull { it.color == nextColor }
    val nextMessage = when {
      nextPlayer?.isAi == true -> "${nextPlayer.name}'s turn…"
      state.isRemoteMatch && isRemoteTurn(nextColor) -> "Waiting for ${nextPlayer?.name ?: nextColor.displayName}…"
      else -> "${nextPlayer?.name ?: nextColor.displayName}'s turn — Tap to roll"
    }
    _gameState.update {
      it.copy(
        currentTurnColor = nextColor,
        phase = TurnPhase.WAITING_FOR_ROLL,
        remainingDice = emptyList(),
        selectedDieIndex = 0,
        earnedBonusThisRoll = false,
        consecutiveSixes = 0,
        legalTokenIds = emptyList(),
        turnCount = it.turnCount + 1,
        turnTimerRemainingSec = it.config.rules.turnTimerSeconds,
        statusMessage = nextMessage,
      )
    }
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      broadcastBluetoothSnapshotIfHost()
    }
    val isHostOrLocal = !state.isRemoteMatch ||
      (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) ||
      (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST)
    if (isHostOrLocal) {
      if (nextPlayer?.isAi == true) {
        scheduleAiRoll()
      } else if (!isRemoteTurn(nextColor)) {
        startHumanTurnTimerIfNeeded()
      }
    }
  }

  private fun isRemoteTurn(color: PlayerColor): Boolean {
    val state = _gameState.value
    if (state.isBluetoothMatch) {
      return when (bluetoothMatchRole) {
        BluetoothRole.HOST -> color in remoteGuestColors
        BluetoothRole.GUEST -> color != guestLocalColor
        BluetoothRole.NONE -> false
      }
    }
    if (state.isOnlineMatch) {
      return when (onlineMatchRole) {
        OnlineRole.HOST -> color in onlineMemberUidByColor
        OnlineRole.GUEST -> color != onlineLocalColor
        OnlineRole.NONE -> false
      }
    }
    return false
  }

  private fun buildBluetoothHostConfig(): MatchConfig {
    val cfg = _setupConfig.value
    val guests = bluetoothManager.uiState.value.connectedGuests
    val targetCount = cfg.playerCount.coerceIn(maxOf(2, 1 + guests.size), 4)
    val hostName = stats.value.profileName.trim().ifBlank { "Host" }.take(16)
    val hostColor = cfg.seats.first().color

    val usedColors = mutableSetOf(hostColor)
    val seats = MutableList(4) { idx -> cfg.seats[idx] }
    seats[0] = seats[0].copy(
      seatIndex = 0,
      isBot = false,
      name = hostName,
      color = hostColor,
    )

    guests.forEachIndexed { idx, guest ->
      val seatIdx = idx + 1
      if (seatIdx < 4) {
        val color = if (guest.assignedColor !in usedColors) {
          guest.assignedColor
        } else {
          PlayerColor.ALL_COLORS.first { it !in usedColors }
        }
        usedColors += color
        bluetoothManager.updateGuestAssignedColor(guest.peerId, color)
        seats[seatIdx] = seats[seatIdx].copy(
          seatIndex = seatIdx,
          isBot = false,
          name = guest.playerName.ifBlank { "Guest ${idx + 1}" },
          color = color,
        )
      }
    }

    for (seatIdx in (1 + guests.size) until 4) {
      val existingColor = seats[seatIdx].color
      val color = if (existingColor !in usedColors) {
        existingColor
      } else {
        PlayerColor.ALL_COLORS.first { it !in usedColors }
      }
      usedColors += color
      seats[seatIdx] = seats[seatIdx].copy(
        seatIndex = seatIdx,
        isBot = true,
        name = color.botName,
        color = color,
      )
    }

    return cfg.copy(playerCount = targetCount, seats = seats)
  }

  private fun broadcastLobbyStateIfHost() {
    val bt = bluetoothManager.uiState.value
    if (bt.role != BluetoothRole.HOST) return
    val hostConfig = buildBluetoothHostConfig()
    val hostName = stats.value.profileName.trim().ifBlank { "Host" }.take(16)
    bt.connectedGuests.forEach { guest ->
      bluetoothManager.sendToPeer(
        peerId = guest.peerId,
        message = BluetoothMessage.LobbyUpdate(
          hostName = hostName,
          config = hostConfig,
          assignedColor = guest.assignedColor,
          connectedGuests = bt.connectedGuests.size,
        ),
      )
    }
  }

  private fun buildBluetoothSnapshot(): BluetoothMessage.StateSnapshot {
    val state = _gameState.value
    bluetoothHostSeq++
    return BluetoothMessage.StateSnapshot(
      seq = bluetoothHostSeq,
      turnCount = state.turnCount,
      currentTurnColor = state.currentTurnColor,
      phaseName = state.phase.name,
      diceValues = state.diceValues,
      remainingDice = state.remainingDice,
      selectedDieIndex = state.selectedDieIndex,
      earnedBonusThisRoll = state.earnedBonusThisRoll,
      consecutiveSixes = state.consecutiveSixes,
      tokensByColor = state.tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.progress } },
      promotionsByColor = state.tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.promotedPiece?.name } },
      finishedOrder = state.finishedOrder,
      winningColors = state.winningColors,
      capturesByPlayer = state.capturesByPlayer,
      sixesByPlayer = state.sixesByPlayer,
      aiColors = state.players.filter { it.isAi }.map { it.color },
      firstOpeningBonusOwner = state.firstOpeningBonusOwner,
      firstHomeBonusOwner = state.firstHomeBonusOwner,
      statusMessage = state.statusMessage,
    )
  }

  private fun broadcastBluetoothSnapshotIfHost() {
    if (bluetoothManager.uiState.value.role != BluetoothRole.HOST) return
    if (!_gameState.value.isBluetoothMatch) return
    bluetoothManager.broadcast(buildBluetoothSnapshot())
  }

  private fun startBluetoothHostMusicSync(forceSnap: Boolean) {
    if (bluetoothMusicAnchorHostMs == 0L || forceSnap) {
      bluetoothMusicAnchorHostMs = SystemClock.elapsedRealtime()
    }
    val shouldPlay = appInForeground && stats.value.isMusicEnabled
    if (shouldPlay) {
      soundEngine.isMusicEnabled = true
      soundEngine.syncMusicToMasterTimeline(
        anchorMasterMs = bluetoothMusicAnchorHostMs,
        masterNowMs = SystemClock.elapsedRealtime(),
        forceSnap = forceSnap,
      )
    }
    broadcastBluetoothMusicSync(forceSnap = forceSnap)

    bluetoothMusicHeartbeatJob?.cancel()
    bluetoothMusicHeartbeatJob = viewModelScope.launch {
      delay(400L)
      if (bluetoothManager.uiState.value.role == BluetoothRole.HOST &&
        bluetoothManager.uiState.value.connectedGuests.isNotEmpty()
      ) {
        broadcastBluetoothMusicSync(forceSnap = true)
      }
      while (bluetoothManager.uiState.value.role == BluetoothRole.HOST &&
        bluetoothManager.uiState.value.connectedGuests.isNotEmpty()
      ) {
        delay(4000L)
        broadcastBluetoothMusicSync(forceSnap = false)
      }
    }
  }

  private fun stopBluetoothMusicSyncHeartbeat() {
    bluetoothMusicHeartbeatJob?.cancel()
    bluetoothMusicHeartbeatJob = null
    bluetoothMusicAnchorHostMs = 0L
  }

  private fun broadcastBluetoothMusicSync(
    enabledOverride: Boolean? = null,
    forceSnap: Boolean = false,
  ) {
    val bt = bluetoothManager.uiState.value
    if (bt.role != BluetoothRole.HOST || bt.connectedGuests.isEmpty()) return
    val enabled = enabledOverride ?: (appInForeground && stats.value.isMusicEnabled)
    if (bluetoothMusicAnchorHostMs == 0L) {
      bluetoothMusicAnchorHostMs = SystemClock.elapsedRealtime()
    }
    bluetoothManager.broadcast(
      BluetoothMessage.MusicSync(
        enabled = enabled,
        anchorHostMs = bluetoothMusicAnchorHostMs,
        trackDurationMs = soundEngine.musicLoopDurationMs,
        hostSentMs = SystemClock.elapsedRealtime(),
        forceSnap = forceSnap,
      ),
    )
  }

  private fun launchBluetoothHostActionLoop() {
    bluetoothHostActionQueueJob?.cancel()
    bluetoothHostActionQueue.close()
    bluetoothHostActionQueue = Channel(Channel.UNLIMITED)
    bluetoothHostActionQueueJob = viewModelScope.launch {
      for ((peerId, message) in bluetoothHostActionQueue) {
        if (!_gameState.value.isBluetoothMatch || bluetoothMatchRole != BluetoothRole.HOST) continue
        turnJob?.join()
        val state = _gameState.value
        when (message) {
          BluetoothMessage.ActionRoll -> {
            if (state.phase == TurnPhase.WAITING_FOR_ROLL &&
              remoteGuestColors[state.currentTurnColor] == peerId
            ) {
              timerJob?.cancel()
              launchDiceRoll(autoPlayOnComplete = false)
            }
          }

          is BluetoothMessage.ActionSelectDie -> {
            if (state.phase == TurnPhase.CHOOSING_TOKEN &&
              remoteGuestColors[state.currentTurnColor] == peerId &&
              message.dieIndex in state.remainingDice.indices
            ) {
              bluetoothManager.broadcast(
                BluetoothMessage.SelectDieResult(state.currentTurnColor, message.dieIndex),
              )
              applySelectRemainingDieLocal(message.dieIndex)
            }
          }

          is BluetoothMessage.ActionMove -> {
            if (state.phase == TurnPhase.CHOOSING_TOKEN &&
              remoteGuestColors[state.currentTurnColor] == peerId &&
              message.dieIndex in state.remainingDice.indices
            ) {
              val dieVal = state.remainingDice[message.dieIndex]
              val legal = LudoEngine.legalTokenIds(
                tokens = state.tokens,
                color = state.currentTurnColor,
                diceValue = dieVal,
                rules = state.config.rules,
                players = state.players,
              )
              if (message.tokenId in legal) {
                timerJob?.cancel()
                turnJob = viewModelScope.launch {
                  executeHumanSingleDieMove(state.currentTurnColor, message.tokenId, message.dieIndex, dieVal)
                }
              }
            }
          }

          BluetoothMessage.ActionSkip -> {
            if (state.phase == TurnPhase.CHOOSING_TOKEN &&
              !state.config.rules.mustMoveIfAvailable &&
              remoteGuestColors[state.currentTurnColor] == peerId
            ) {
              timerJob?.cancel()
              bluetoothManager.broadcast(BluetoothMessage.SkipResult(state.currentTurnColor))
              soundEngine.playUiTap()
              recordReplaySkipFrame(
                state.currentTurnColor,
                "${state.currentPlayer?.name ?: state.currentTurnColor.displayName} skipped move",
              )
              turnJob = viewModelScope.launch {
                finishHumanTurnOrBonus()
              }
            }
          }

          else -> Unit
        }
      }
    }
  }

  private fun launchBluetoothGuestEventLoop() {
    bluetoothGuestQueueJob?.cancel()
    bluetoothGuestResultQueue.close()
    bluetoothGuestResultQueue = Channel(Channel.UNLIMITED)
    bluetoothGuestQueueJob = viewModelScope.launch {
      for (message in bluetoothGuestResultQueue) {
        if (!_gameState.value.isBluetoothMatch || bluetoothMatchRole != BluetoothRole.GUEST) continue
        when (message) {
          is BluetoothMessage.RollResult -> {
            turnJob?.join()
            val cur = _gameState.value
            if (cur.phase == TurnPhase.GAME_OVER) continue
            if (cur.phase != TurnPhase.WAITING_FOR_ROLL || cur.currentTurnColor != message.rollerColor) {
              _gameState.update {
                it.copy(
                  currentTurnColor = message.rollerColor,
                  phase = TurnPhase.WAITING_FOR_ROLL,
                  remainingDice = emptyList(),
                  legalTokenIds = emptyList(),
                )
              }
            }
            launchDiceRoll(autoPlayOnComplete = false, fixedDice = message.diceValues)
          }

          is BluetoothMessage.SelectDieResult -> {
            turnJob?.join()
            val cur = _gameState.value
            if (cur.phase == TurnPhase.CHOOSING_TOKEN &&
              cur.currentTurnColor == message.moverColor &&
              message.dieIndex in cur.remainingDice.indices
            ) {
              applySelectRemainingDieLocal(message.dieIndex)
            }
          }

          is BluetoothMessage.MoveResult -> {
            turnJob?.join()
            val cur = _gameState.value
            if (cur.currentTurnColor == message.moverColor &&
              message.dieIndex in cur.remainingDice.indices
            ) {
              val dieVal = cur.remainingDice[message.dieIndex]
              val promo = message.promotionName?.let { raw ->
                enumValues<ChessPromotion>().firstOrNull { it.name == raw }
              }
              turnJob = viewModelScope.launch {
                executeHumanSingleDieMove(message.moverColor, message.tokenId, message.dieIndex, dieVal, promo)
              }
            } else {
              bluetoothManager.sendToHost(BluetoothMessage.ActionRequestSync)
            }
          }

          is BluetoothMessage.SkipResult -> {
            turnJob?.join()
            val cur = _gameState.value
            if (cur.currentTurnColor == message.moverColor) {
              soundEngine.playUiTap()
              recordReplaySkipFrame(
                message.moverColor,
                "${cur.currentPlayer?.name ?: message.moverColor.displayName} skipped move",
              )
              turnJob = viewModelScope.launch {
                finishHumanTurnOrBonus()
              }
            }
          }

          is BluetoothMessage.StateSnapshot -> {
            turnJob?.join()
            applyBluetoothStateSnapshotOnGuest(message)
          }

          else -> Unit
        }
      }
    }
  }

  private fun applyBluetoothStateSnapshotOnGuest(snapshot: BluetoothMessage.StateSnapshot) {
    val cur = _gameState.value
    if (!cur.isBluetoothMatch || bluetoothMatchRole != BluetoothRole.GUEST) return

    val updatedPlayers = cur.players.map { p ->
      if (p.color in snapshot.aiColors && !p.isAi) {
        p.copy(isAi = true, difficulty = AiDifficulty.MEDIUM, name = if (p.name.endsWith("(AI)")) p.name else "${p.name} (AI)")
      } else {
        p
      }
    }
    val playersChanged = updatedPlayers != cur.players

    val localProgressByColor = cur.tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.progress } }
    val localPromosByColor = cur.tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.promotedPiece?.name } }

    val targetPhase = enumValues<TurnPhase>().firstOrNull { it.name == snapshot.phaseName }
      ?: TurnPhase.WAITING_FOR_ROLL

    val stateAlreadyMatches = !playersChanged &&
      cur.phase == targetPhase &&
      cur.currentTurnColor == snapshot.currentTurnColor &&
      cur.turnCount == snapshot.turnCount &&
      cur.remainingDice == snapshot.remainingDice &&
      cur.finishedOrder == snapshot.finishedOrder &&
      cur.winningColors == snapshot.winningColors &&
      localProgressByColor == snapshot.tokensByColor &&
      localPromosByColor == snapshot.promotionsByColor

    if (stateAlreadyMatches) {
      return
    }

    val rebuiltTokens = cur.tokens.mapValues { (color, existingList) ->
      val progresses = snapshot.tokensByColor[color]
      val promos = snapshot.promotionsByColor[color]
      existingList.sortedBy { it.id }.mapIndexed { idx, token ->
        val nextProg = progresses?.getOrNull(idx) ?: token.progress
        val nextPromoName = promos?.getOrNull(idx)
        val nextPromo = nextPromoName?.let { raw -> enumValues<ChessPromotion>().firstOrNull { it.name == raw } }
        token.copy(progress = nextProg, promotedPiece = nextPromo)
      }
    }

    val localColor = cur.localSeatColor
    val isMyChoosingTurn = targetPhase == TurnPhase.CHOOSING_TOKEN &&
      localColor != null &&
      snapshot.currentTurnColor == localColor &&
      snapshot.remainingDice.isNotEmpty()
    val safeSelectedIdx = if (snapshot.remainingDice.isNotEmpty()) {
      snapshot.selectedDieIndex.coerceIn(snapshot.remainingDice.indices)
    } else 0
    val legalIds = if (isMyChoosingTurn) {
      LudoEngine.legalTokenIds(
        tokens = rebuiltTokens,
        color = snapshot.currentTurnColor,
        diceValue = snapshot.remainingDice[safeSelectedIdx],
        rules = cur.config.rules,
        players = updatedPlayers,
      )
    } else emptyList()

    val standings = if (targetPhase == TurnPhase.GAME_OVER && snapshot.winningColors.isNotEmpty()) {
      LudoEngine.computeStandings(
        players = updatedPlayers,
        tokens = rebuiltTokens,
        capturesByPlayer = snapshot.capturesByPlayer,
        finishedOrder = snapshot.finishedOrder,
        winningColors = snapshot.winningColors,
        rules = cur.config.rules,
      )
    } else cur.standings

    bluetoothGuestSentActionKey = null
    _gameState.update {
      it.copy(
        players = updatedPlayers,
        tokens = rebuiltTokens,
        activeMovingTokens = null,
        currentTurnColor = snapshot.currentTurnColor,
        phase = targetPhase,
        diceValues = if (snapshot.diceValues.isNotEmpty()) snapshot.diceValues else it.diceValues,
        remainingDice = snapshot.remainingDice,
        selectedDieIndex = safeSelectedIdx,
        earnedBonusThisRoll = snapshot.earnedBonusThisRoll,
        consecutiveSixes = snapshot.consecutiveSixes,
        legalTokenIds = legalIds,
        finishedOrder = snapshot.finishedOrder,
        winningColors = snapshot.winningColors,
        standings = standings,
        turnCount = snapshot.turnCount,
        capturesByPlayer = if (snapshot.capturesByPlayer.isNotEmpty()) snapshot.capturesByPlayer else it.capturesByPlayer,
        sixesByPlayer = if (snapshot.sixesByPlayer.isNotEmpty()) snapshot.sixesByPlayer else it.sixesByPlayer,
        firstOpeningBonusOwner = snapshot.firstOpeningBonusOwner,
        firstHomeBonusOwner = snapshot.firstHomeBonusOwner,
        statusMessage = snapshot.statusMessage.ifBlank { it.statusMessage },
      )
    }
    if (targetPhase == TurnPhase.WAITING_FOR_ROLL || targetPhase == TurnPhase.CHOOSING_TOKEN) {
      startHumanTurnTimerIfNeeded()
    }
  }

  private fun handleIncomingBluetoothMessage(peerId: String, message: BluetoothMessage) {
    val bt = bluetoothManager.uiState.value
    when (message) {
      is BluetoothMessage.Hello -> {
        if (bt.role == BluetoothRole.HOST) {
          broadcastLobbyStateIfHost()
          broadcastBluetoothMusicSync(forceSnap = true)
        }
      }

      is BluetoothMessage.MusicSync -> {
        if (bt.role == BluetoothRole.GUEST) {
          bluetoothLastMusicSync = message
          if (message.enabled && appInForeground && stats.value.isMusicEnabled) {
            soundEngine.isMusicEnabled = true
            soundEngine.syncMusicToMasterTimeline(
              anchorMasterMs = message.anchorHostMs,
              masterNowMs = bluetoothManager.estimateHostElapsedMs(),
              trackDurationMs = message.trackDurationMs,
              forceSnap = message.forceSnap,
            )
          } else if (!message.enabled) {
            soundEngine.isMusicEnabled = false
          }
        }
      }

      is BluetoothMessage.StartMatch -> {
        if (bt.role == BluetoothRole.GUEST) {
          bluetoothMatchRole = BluetoothRole.GUEST
          guestLocalColor = message.assignedColor
          bluetoothGuestSentActionKey = null
          bluetoothManager.markInMatch(true)
          launchBluetoothGuestEventLoop()
          startMatchInternal(
            config = message.config,
            isBluetooth = true,
            localColor = message.assignedColor,
          )
        }
      }

      BluetoothMessage.ActionRoll,
      is BluetoothMessage.ActionSelectDie,
      is BluetoothMessage.ActionMove,
      BluetoothMessage.ActionSkip,
      -> {
        if (bluetoothMatchRole == BluetoothRole.HOST && _gameState.value.isBluetoothMatch) {
          bluetoothHostActionQueue.trySend(peerId to message)
        }
      }

      BluetoothMessage.ActionRequestSync -> {
        if (bluetoothMatchRole == BluetoothRole.HOST && _gameState.value.isBluetoothMatch) {
          bluetoothManager.sendToPeer(peerId, buildBluetoothSnapshot())
        }
      }

      is BluetoothMessage.RollResult,
      is BluetoothMessage.SelectDieResult,
      is BluetoothMessage.MoveResult,
      is BluetoothMessage.SkipResult,
      is BluetoothMessage.StateSnapshot,
      -> {
        if (bluetoothMatchRole == BluetoothRole.GUEST && _gameState.value.isBluetoothMatch) {
          bluetoothGuestResultQueue.trySend(message)
        }
      }

      is BluetoothMessage.RoomClosed -> {
        if (_gameState.value.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
          _gameState.update { it.copy(statusMessage = message.reason) }
        }
      }

      is BluetoothMessage.LobbyUpdate,
      is BluetoothMessage.ClockPing,
      is BluetoothMessage.ClockPong,
      -> Unit
    }
  }

  private fun handleBluetoothPeerDisconnected(peerId: String) {
    if (bluetoothManager.uiState.value.role == BluetoothRole.HOST) {
      if (_gameState.value.isBluetoothMatch) {
        val disconnectedColor = remoteGuestColors.entries.firstOrNull { it.value == peerId }?.key
        if (disconnectedColor != null) {
          remoteGuestColors = remoteGuestColors - disconnectedColor
          _gameState.update { state ->
            val updatedPlayers = state.players.map { p ->
              if (p.color == disconnectedColor) {
                p.copy(isAi = true, difficulty = AiDifficulty.MEDIUM, name = "${p.name} (AI)")
              } else {
                p
              }
            }
            state.copy(
              players = updatedPlayers,
              statusMessage = "${disconnectedColor.displayName} disconnected — AI took over",
            )
          }
          broadcastBluetoothSnapshotIfHost()
          val after = _gameState.value
          if (after.currentTurnColor == disconnectedColor && after.phase == TurnPhase.WAITING_FOR_ROLL) {
            scheduleAiRoll()
          } else if (after.currentTurnColor == disconnectedColor && after.phase == TurnPhase.CHOOSING_TOKEN) {
            autoPlayRemainingHumanDice()
          }
        }
      } else {
        broadcastLobbyStateIfHost()
      }
    } else if (_gameState.value.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      _gameState.update {
        it.copy(statusMessage = "Disconnected from Bluetooth host — Pause to exit")
      }
    }
  }

  private fun triggerCaptureBurst(x: Float, y: Float, victimColor: PlayerColor) {
    burstJob?.cancel()
    val burstId = System.currentTimeMillis()
    _gameState.update {
      it.copy(captureBurst = CaptureBurstState(x, y, victimColor, burstId))
    }
    burstJob = viewModelScope.launch {
      delay(550)
      _gameState.update {
        if (it.captureBurst?.id == burstId) it.copy(captureBurst = null) else it
      }
    }
  }

  private suspend fun waitWhilePaused() {
    while (_gameState.value.isPaused && !_gameState.value.isRemoteMatch) {
      delay(80)
    }
  }

  private fun showLiveBonusBanner(message: String) {
    bonusBannerJob?.cancel()
    _gameState.update { it.copy(liveBonusBanner = message) }
    bonusBannerJob = viewModelScope.launch {
      delay(2600)
      _gameState.update {
        if (it.liveBonusBanner == message) it.copy(liveBonusBanner = null) else it
      }
    }
  }

  private fun recordReplaySkipFrame(actorColor: PlayerColor, summary: String) {
    val snap = _gameState.value
    liveReplayFrames += ReplayFrame(
      stepIndex = liveReplayFrames.size,
      turnNumber = snap.turnCount,
      actorColor = actorColor,
      eventType = ReplayEventType.SKIP,
      diceValues = snap.diceValues,
      summary = summary,
      tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(snap.tokens),
      tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(snap.tokens),
      capturesByPlayer = snap.capturesByPlayer,
    )
  }

  private fun isLocalHumanEligibleForActionMissions(
    state: LudoGameUiState,
    actorColor: PlayerColor,
  ): Boolean {
    val actor = state.players.firstOrNull { it.color == actorColor } ?: return false
    if (actor.isAi) return false
    return when {
      state.isQuickOnlineMatch -> actorColor == state.localSeatColor
      state.isOnlineMatch || state.isBluetoothMatch -> false
      else -> state.players.any { it.isAi }
    }
  }

  private fun recordWinStats(
    players: List<PlayerConfig>,
    winningColors: List<PlayerColor>,
    totalTurns: Int,
    capturesByPlayer: Map<PlayerColor, Int>,
    sixesByPlayer: Map<PlayerColor, Int>,
    isQuickOnlineMatch: Boolean,
    localPlayerRank: Int,
    earnedFirstOpeningBonus: Boolean,
    earnedFirstHomeBonus: Boolean,
  ) {
    viewModelScope.launch {
      val localColor = _gameState.value.localSeatColor
      val isOnline = _gameState.value.isOnlineMatch
      val humanColors = if (localColor != null) {
        listOf(localColor)
      } else {
        players.filter { !it.isAi }.map { it.color }
      }
      val trackedColors = humanColors.ifEmpty { winningColors }
      val humanCaptures = trackedColors.sumOf { capturesByPlayer[it] ?: 0 }
      val humanSixes = trackedColors.sumOf { sixesByPlayer[it] ?: 0 }
      statsRepository.recordMatchResult(
        players = players,
        winningColors = winningColors,
        totalTurns = totalTurns,
        humanCaptures = humanCaptures,
        humanSixes = humanSixes,
        isOnlineMatch = isOnline,
        isQuickOnlineMatch = isQuickOnlineMatch,
        localPlayerColor = localColor,
        localPlayerRank = localPlayerRank,
        earnedFirstOpeningBonus = earnedFirstOpeningBonus,
        earnedFirstHomeBonus = earnedFirstHomeBonus,
      )
    }
  }

  private fun stopAllOnlineObservers() {
    onlinePublicRoomsJob?.cancel()
    onlinePublicRoomsJob = null
    onlineRoomJob?.cancel()
    onlineRoomJob = null
    onlineEventsJob?.cancel()
    onlineEventsJob = null
    onlineGuestQueueJob?.cancel()
    onlineGuestQueueJob = null
  }

  private fun startObservingOnlinePublicRooms() {
    onlinePublicRoomsJob?.cancel()
    _onlineState.update { it.copy(isLoadingPublicRooms = true, errorMessage = null) }
    onlinePublicRoomsJob = viewModelScope.launch {
      onlineRepository.observePublicWaitingRooms()
        .catch { err ->
          if (err is CancellationException) throw err
          _onlineState.update {
            it.copy(
              isLoadingPublicRooms = false,
              errorMessage = err.localizedMessage ?: "Failed to load online rooms.",
            )
          }
        }
        .collect { rooms ->
          _onlineState.update {
            it.copy(
              publicRooms = rooms,
              isLoadingPublicRooms = false,
            )
          }
        }
    }
  }

  private fun enterOnlineRoom(room: OnlineRoom) {
    onlinePublicRoomsJob?.cancel()
    onlinePublicRoomsJob = null
    processedOnlineEventIds.clear()
    onlineMatchStartedForRoomCode = null
    val isHost = room.hostUid == onlineLocalUid
    _onlineState.update {
      it.copy(
        activeRoom = room,
        isBusy = false,
        errorMessage = null,
        statusMessage = if (isHost) {
          "Room ${room.roomCode} ready — Share code or wait for players."
        } else {
          "Joined ${room.hostName}'s room — Waiting for host to start."
        },
      )
    }
    onlineRoomJob?.cancel()
    onlineRoomJob = viewModelScope.launch {
      onlineRepository.observeRoom(room.roomCode)
        .catch { err ->
          if (err is CancellationException) throw err
          _onlineState.update {
            it.copy(errorMessage = err.localizedMessage ?: "Lost connection to room.")
          }
        }
        .collect { latest ->
          if (latest == null || latest.status == "closed") {
            if (_screen.value == AppScreen.ONLINE_LOBBY) {
              onlineRoomJob?.cancel()
              onlineRoomJob = null
              onlineEventsJob?.cancel()
              onlineEventsJob = null
              _onlineState.update {
                it.copy(
                  activeRoom = null,
                  isBusy = false,
                  statusMessage = null,
                  errorMessage = "Host closed the online room.",
                )
              }
              if (onlineLocalUid != null) {
                startObservingOnlinePublicRooms()
              }
            } else if (_gameState.value.isOnlineMatch && onlineMatchRole == OnlineRole.GUEST) {
              _gameState.update {
                it.copy(statusMessage = "Host closed the online room — Pause to exit")
              }
            }
            return@collect
          }

          _onlineState.update { it.copy(activeRoom = latest) }

          val uid = onlineLocalUid
          if (latest.status == "playing" && uid != null && onlineMatchStartedForRoomCode != latest.roomCode) {
            if (latest.hostUid != uid && uid in latest.memberUids) {
              onlineMatchStartedForRoomCode = latest.roomCode
              val matchConfig = latest.buildMatchConfig()
              val myIdx = latest.members.indexOfFirst { it.uid == uid }.coerceAtLeast(0)
              val assignedColor = matchConfig.seats.getOrNull(myIdx)?.color ?: PlayerColor.RED
              onlineMatchRole = OnlineRole.GUEST
              onlineLocalColor = assignedColor
              onlineGuestSentActionKey = null
              processedOnlineEventIds.clear()
              launchOnlineGuestEventLoop()
              startObservingOnlineEvents(latest.roomCode)
              startMatchInternal(
                config = matchConfig,
                isBluetooth = false,
                isOnline = true,
                localColor = assignedColor,
              )
            }
          }
        }
    }
  }

  private fun launchOnlineGuestEventLoop() {
    onlineGuestQueueJob?.cancel()
    onlineGuestResultQueue.close()
    onlineGuestResultQueue = Channel(Channel.UNLIMITED)
    onlineGuestQueueJob = viewModelScope.launch {
      for (event in onlineGuestResultQueue) {
        if (!_gameState.value.isOnlineMatch || onlineMatchRole != OnlineRole.GUEST) continue
        when (event.kind) {
          "ROLL_RESULT" -> {
            turnJob?.join()
            val state = _gameState.value
            if (state.phase == TurnPhase.WAITING_FOR_ROLL &&
              state.currentTurnColor == event.playerColor &&
              event.diceValues.isNotEmpty()
            ) {
              launchDiceRoll(autoPlayOnComplete = false, fixedDice = event.diceValues)
            }
          }
          "SELECT_DIE_RESULT" -> {
            turnJob?.join()
            val state = _gameState.value
            if (state.phase == TurnPhase.CHOOSING_TOKEN &&
              state.currentTurnColor == event.playerColor
            ) {
              applySelectRemainingDieLocal(event.dieIndex)
            }
          }
          "MOVE_RESULT" -> {
            turnJob?.join()
            val state = _gameState.value
            if (state.currentTurnColor == event.playerColor &&
              event.dieIndex in state.remainingDice.indices
            ) {
              val dieVal = state.remainingDice[event.dieIndex]
              val promo = event.promotionName.takeIf { it.isNotBlank() }?.let { raw ->
                enumValues<ChessPromotion>().firstOrNull { it.name == raw }
              }
              turnJob = viewModelScope.launch {
                executeHumanSingleDieMove(event.playerColor, event.tokenId, event.dieIndex, dieVal, promo)
              }
            }
          }
          "SKIP_RESULT" -> {
            turnJob?.join()
            val state = _gameState.value
            if (state.currentTurnColor == event.playerColor) {
              soundEngine.playUiTap()
              turnJob = viewModelScope.launch {
                finishHumanTurnOrBonus()
              }
            }
          }
        }
      }
    }
  }

  private fun startObservingOnlineEvents(roomCode: String) {
    onlineEventsJob?.cancel()
    onlineEventsJob = viewModelScope.launch {
      onlineRepository.observeRoomEvents(roomCode)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { events ->
          for (event in events) {
            if (!processedOnlineEventIds.add(event.id)) continue
            if (onlineMatchRole == OnlineRole.HOST) {
              handleOnlineHostEvent(event)
            } else if (onlineMatchRole == OnlineRole.GUEST) {
              if (event.kind in setOf("ROLL_RESULT", "SELECT_DIE_RESULT", "MOVE_RESULT", "SKIP_RESULT")) {
                onlineGuestResultQueue.trySend(event)
              }
            }
          }
        }
    }
  }

  private fun handleOnlineHostEvent(event: OnlineEvent) {
    val state = _gameState.value
    if (!state.isOnlineMatch || onlineMatchRole != OnlineRole.HOST) return
    val expectedColor = onlineMemberUidByColor.entries.firstOrNull { it.value == event.senderUid }?.key
      ?: return

    when (event.kind) {
      "ACTION_ROLL" -> {
        if (state.phase == TurnPhase.WAITING_FOR_ROLL && state.currentTurnColor == expectedColor) {
          timerJob?.cancel()
          launchDiceRoll(autoPlayOnComplete = false)
        }
      }
      "ACTION_SELECT_DIE" -> {
        if (state.phase == TurnPhase.CHOOSING_TOKEN &&
          state.currentTurnColor == expectedColor &&
          event.dieIndex in state.remainingDice.indices
        ) {
          broadcastOnlineHostResult("SELECT_DIE_RESULT", expectedColor, dieIndex = event.dieIndex)
          applySelectRemainingDieLocal(event.dieIndex)
        }
      }
      "ACTION_MOVE" -> {
        if (state.phase == TurnPhase.CHOOSING_TOKEN &&
          state.currentTurnColor == expectedColor &&
          event.dieIndex in state.remainingDice.indices
        ) {
          val dieVal = state.remainingDice[event.dieIndex]
          val legal = LudoEngine.legalTokenIds(
            tokens = state.tokens,
            color = expectedColor,
            diceValue = dieVal,
            rules = state.config.rules,
            players = state.players,
          )
          if (event.tokenId in legal) {
            timerJob?.cancel()
            turnJob?.cancel()
            turnJob = viewModelScope.launch {
              executeHumanSingleDieMove(expectedColor, event.tokenId, event.dieIndex, dieVal)
            }
          }
        }
      }
      "ACTION_SKIP" -> {
        if (state.phase == TurnPhase.CHOOSING_TOKEN &&
          !state.config.rules.mustMoveIfAvailable &&
          state.currentTurnColor == expectedColor
        ) {
          timerJob?.cancel()
          broadcastOnlineHostResult("SKIP_RESULT", expectedColor)
          soundEngine.playUiTap()
          turnJob?.cancel()
          turnJob = viewModelScope.launch {
            finishHumanTurnOrBonus()
          }
        }
      }
      "PLAYER_LEFT" -> {
        onlineMemberUidByColor = onlineMemberUidByColor - expectedColor
        _gameState.update { cur ->
          val updatedPlayers = cur.players.map { p ->
            if (p.color == expectedColor) {
              p.copy(isAi = true, difficulty = AiDifficulty.MEDIUM, name = "${p.name} (AI)")
            } else {
              p
            }
          }
          cur.copy(
            players = updatedPlayers,
            statusMessage = "${expectedColor.displayName} left — AI took over",
          )
        }
        val after = _gameState.value
        if (after.currentTurnColor == expectedColor && after.phase == TurnPhase.WAITING_FOR_ROLL) {
          scheduleAiRoll()
        } else if (after.currentTurnColor == expectedColor && after.phase == TurnPhase.CHOOSING_TOKEN) {
          autoPlayRemainingHumanDice()
        }
      }
    }
  }

  private fun broadcastOnlineHostResult(
    kind: String,
    playerColor: PlayerColor,
    diceValues: List<Int> = emptyList(),
    dieIndex: Int = 0,
    tokenId: Int = 0,
    promotionName: String = "",
  ) {
    val room = _onlineState.value.activeRoom ?: return
    if (onlineMatchRole != OnlineRole.HOST) return
    val eventSeq = onlineHostSeq++
    val eventId = "evt_$eventSeq"
    viewModelScope.launch {
      onlineRepository.sendEvent(
        roomCode = room.roomCode,
        memberUids = room.memberUids,
        eventId = eventId,
        kind = kind,
        playerColor = playerColor,
        seq = eventSeq,
        diceValues = diceValues,
        dieIndex = dieIndex,
        tokenId = tokenId,
        promotionName = promotionName,
      )
    }
  }

  private fun sendOnlineGuestAction(
    kind: String,
    playerColor: PlayerColor,
    dieIndex: Int = 0,
    tokenId: Int = 0,
  ) {
    val room = _onlineState.value.activeRoom ?: return
    if (onlineMatchRole != OnlineRole.GUEST) return
    val uidPrefix = (onlineLocalUid ?: "guest").replace(Regex("[^a-zA-Z0-9_-]"), "").take(8).ifEmpty { "guest" }
    val actionNum = onlineGuestActionCounter++
    val eventId = "act_${uidPrefix}_${System.currentTimeMillis()}_$actionNum"
    viewModelScope.launch {
      onlineRepository.sendEvent(
        roomCode = room.roomCode,
        memberUids = room.memberUids,
        eventId = eventId,
        kind = kind,
        playerColor = playerColor,
        seq = actionNum,
        dieIndex = dieIndex,
        tokenId = tokenId,
      )
    }
  }
}

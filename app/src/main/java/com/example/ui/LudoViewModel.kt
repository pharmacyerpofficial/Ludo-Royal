package com.example.ui

import android.app.Activity
import android.app.Application
import android.content.Context
import android.os.SystemClock
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import androidx.credentials.CredentialManager
import com.example.ads.AdMobManager
import com.example.auth.deleteFirebaseAuthAccountAndClearCredentials
import com.example.auth.ensureFreshAuthForAccountDeletion
import com.example.audio.SoundEngine
import com.example.bluetooth.BluetoothLudoManager
import com.example.bluetooth.BluetoothMessage
import com.example.bluetooth.BluetoothRole
import com.example.bluetooth.BluetoothUiState
import com.example.bluetooth.DiscoveredBluetoothDevice
import com.example.data.AchievementMetric
import com.example.data.AchievementSpec
import com.example.data.AdPlacementConfig
import com.example.data.AdPlacementRepository
import com.example.data.BackendApiClient
import com.example.data.ClubFeedSnapshot
import com.example.data.CoinEconomyCatalog
import com.example.data.CoinEconomyRepository
import com.example.data.DailyLoginCatalog
import com.example.data.DailyMissionType
import com.example.data.FriendRecord
import com.example.data.FriendRequestRecord
import com.example.data.InboxNotificationItem
import com.example.data.LeaderboardEntry
import com.example.data.LeaderboardRepository
import com.example.data.LiveOpsBannerConfig
import com.example.data.LiveOpsRepository
import com.example.data.LudoStats
import com.example.data.LudoStatsRepository
import com.example.data.MatchReplay
import com.example.data.MatchReplayCodec
import com.example.data.MatchReplayRepository
import com.example.data.MatchRewardCalculator
import com.example.data.ModerationAndAdminRepository
import com.example.data.OnlineActionSummary
import com.example.data.OnlineDailyQuestSnapshot
import com.example.data.OnlineEvent
import com.example.data.OnlineMatchRepository
import com.example.data.OnlineRoom
import com.example.data.OnlineTournament
import com.example.data.OnlineTournamentRepository
import com.example.data.PresenceState
import com.example.data.RankRewardSpec
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import com.example.data.ReportReason
import com.example.data.RoomChatEvent
import com.example.data.RoomInviteRecord
import com.example.data.SeasonRecapInfo
import com.example.data.SeasonSystem
import com.example.data.ShopCategory
import com.example.data.PlayerSearchResult
import com.example.data.QuickChatCatalog
import com.example.data.SocialRepository
import com.example.data.UserProfile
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
import com.example.game.TournamentParticipant
import com.example.game.TournamentSetupState
import com.example.game.TournamentState
import com.example.security.AppCheckStatusHolder
import com.example.security.ProductionLockdownStatus
import com.example.security.ProductionSecurityGate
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
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch
import java.security.SecureRandom
import java.util.Locale
import kotlin.random.Random

class LudoViewModel(application: Application) : AndroidViewModel(application) {

  private val statsRepository = LudoStatsRepository(application.applicationContext)
  private val userProfileRepository = UserProfileRepository(application.applicationContext)
  private val coinEconomyRepository = CoinEconomyRepository(application.applicationContext)
  private val leaderboardRepository = LeaderboardRepository(application.applicationContext)
  private val onlineRepository = OnlineMatchRepository(application.applicationContext)
  private val onlineTournamentRepository = OnlineTournamentRepository(application.applicationContext)
  private val replayRepository = MatchReplayRepository(application.applicationContext)
  private val moderationRepository = ModerationAndAdminRepository(application.applicationContext)
  private val adPlacementRepository = AdPlacementRepository(application.applicationContext)
  private val socialRepository = SocialRepository(application.applicationContext)
  private val liveOpsRepository = LiveOpsRepository(application.applicationContext)
  private val backendApiClient = BackendApiClient()
  val soundEngine = SoundEngine(application.applicationContext)
  val bluetoothManager = BluetoothLudoManager(application.applicationContext)
  private val cloudHydratedUids = mutableSetOf<String>()

  private val _cloudProfile = MutableStateFlow<UserProfile?>(null)
  private val _ownLeaderboardEntry = MutableStateFlow<LeaderboardEntry?>(null)
  private val _onlineDailyQuests = MutableStateFlow<OnlineDailyQuestSnapshot?>(null)
  private val _economyMessage = MutableStateFlow<String?>(null)
  val economyMessage: StateFlow<String?> = _economyMessage.asStateFlow()

  val adConfig: StateFlow<AdPlacementConfig> = adPlacementRepository.observeAdPlacementConfig()
    .catch { emit(AdPlacementConfig()) }
    .stateIn(viewModelScope, SharingStarted.Eagerly, AdPlacementConfig())

  val liveOpsBanner: StateFlow<LiveOpsBannerConfig?> = liveOpsRepository.observeAnnouncementBanner()
    .catch { emit(null) }
    .stateIn(viewModelScope, SharingStarted.Eagerly, null)

  private val _productionLockdownStatus = MutableStateFlow(
    ProductionSecurityGate.evaluateStatus(
      backendUrlConfigured = backendApiClient.isConfigured(),
      appCheckStatus = AppCheckStatusHolder.status.value,
    ),
  )
  val productionLockdownStatus: StateFlow<ProductionLockdownStatus> = _productionLockdownStatus.asStateFlow()

  private val _inboxItems = MutableStateFlow<List<InboxNotificationItem>>(emptyList())
  val inboxItems: StateFlow<List<InboxNotificationItem>> = _inboxItems.asStateFlow()
  val unreadInboxCount: StateFlow<Int> = _inboxItems
    .map { list -> list.count { !it.read } }
    .stateIn(viewModelScope, SharingStarted.Eagerly, 0)

  private val _seasonRecap = MutableStateFlow<SeasonRecapInfo?>(null)
  val seasonRecap: StateFlow<SeasonRecapInfo?> = _seasonRecap.asStateFlow()

  private val _showSeasonRecapDialog = MutableStateFlow(false)
  val showSeasonRecapDialog: StateFlow<Boolean> = _showSeasonRecapDialog.asStateFlow()

  private val _friends = MutableStateFlow<List<FriendRecord>>(emptyList())
  val friends: StateFlow<List<FriendRecord>> = _friends.asStateFlow()

  private val _friendRequests = MutableStateFlow<List<FriendRequestRecord>>(emptyList())
  val friendRequests: StateFlow<List<FriendRequestRecord>> = _friendRequests.asStateFlow()

  private val _incomingRoomInvites = MutableStateFlow<List<RoomInviteRecord>>(emptyList())
  val incomingRoomInvites: StateFlow<List<RoomInviteRecord>> = _incomingRoomInvites.asStateFlow()

  private val _rejoinableRoom = MutableStateFlow<OnlineRoom?>(null)
  val rejoinableRoom: StateFlow<OnlineRoom?> = _rejoinableRoom.asStateFlow()

  private val _roomChatEvents = MutableStateFlow<List<RoomChatEvent>>(emptyList())
  val roomChatEvents: StateFlow<List<RoomChatEvent>> = _roomChatEvents.asStateFlow()

  private val _socialBusy = MutableStateFlow(false)
  val socialBusy: StateFlow<Boolean> = _socialBusy.asStateFlow()

  private val _socialStatusMessage = MutableStateFlow<String?>(null)
  val socialStatusMessage: StateFlow<String?> = _socialStatusMessage.asStateFlow()

  private val _playerSearchResults = MutableStateFlow<List<PlayerSearchResult>>(emptyList())
  val playerSearchResults: StateFlow<List<PlayerSearchResult>> = _playerSearchResults.asStateFlow()

  private val _playerSearchBusy = MutableStateFlow(false)
  val playerSearchBusy: StateFlow<Boolean> = _playerSearchBusy.asStateFlow()

  private val _clubsSnapshot = MutableStateFlow(ClubFeedSnapshot())
  val clubsSnapshot: StateFlow<ClubFeedSnapshot> = _clubsSnapshot.asStateFlow()

  private val _clubsBusy = MutableStateFlow(false)
  val clubsBusy: StateFlow<Boolean> = _clubsBusy.asStateFlow()

  private val _clubsStatusMessage = MutableStateFlow<String?>(null)
  val clubsStatusMessage: StateFlow<String?> = _clubsStatusMessage.asStateFlow()

  private val _isRematchLoading = MutableStateFlow(false)
  val isRematchLoading: StateFlow<Boolean> = _isRematchLoading.asStateFlow()

  val rewardedAdReady: StateFlow<Boolean> = AdMobManager.rewardedReady

  private val _isWatchingRewardedAd = MutableStateFlow(false)
  val isWatchingRewardedAd: StateFlow<Boolean> = _isWatchingRewardedAd.asStateFlow()

  private val _isBackendAdminVerified = MutableStateFlow(false)
  val isBackendAdminVerified: StateFlow<Boolean> = _isBackendAdminVerified.asStateFlow()
  private var adminVerificationJob: Job? = null
  private var adRestrictionExpiryJob: Job? = null
  private var syncedCountryForUid: String? = null

  private val _onlineTournamentState = MutableStateFlow(OnlineTournamentUiState())
  val onlineTournamentState: StateFlow<OnlineTournamentUiState> = _onlineTournamentState.asStateFlow()

  private val _topLeaderboardEntries = MutableStateFlow<List<LeaderboardEntry>>(emptyList())
  val topLeaderboardEntries: StateFlow<List<LeaderboardEntry>> = _topLeaderboardEntries.asStateFlow()

  private val _bluetoothTournamentSetup = MutableStateFlow(TournamentSetupState(participantCount = 4))
  val bluetoothTournamentSetup: StateFlow<TournamentSetupState> = _bluetoothTournamentSetup.asStateFlow()

  private val _bluetoothTournamentState = MutableStateFlow<TournamentState?>(null)
  val bluetoothTournamentState: StateFlow<TournamentState?> = _bluetoothTournamentState.asStateFlow()

  private val _isSimulatingBluetoothTournamentMatch = MutableStateFlow(false)
  val isSimulatingBluetoothTournamentMatch: StateFlow<Boolean> = _isSimulatingBluetoothTournamentMatch.asStateFlow()

  val stats: StateFlow<LudoStats> = combine(
    statsRepository.statsFlow,
    _cloudProfile,
    _onlineDailyQuests,
    _ownLeaderboardEntry,
    _topLeaderboardEntries,
  ) { local, cloud, quests, ownLb, topEntries ->
    val todayKey = MatchRewardCalculator.currentDayKey()
    if (cloud == null) {
      val safeBoard = if (local.equippedBoardTheme in LudoStats.DEFAULT_UNLOCKED_ITEMS) {
        local.equippedBoardTheme
      } else "board_classic"
      val safeDice = if (local.equippedDiceTheme in LudoStats.DEFAULT_UNLOCKED_ITEMS) {
        local.equippedDiceTheme
      } else "dice_ivory"
      val safeToken = if (local.equippedTokenStyle in LudoStats.DEFAULT_UNLOCKED_ITEMS) {
        local.equippedTokenStyle
      } else "token_classic"
      local.copy(
        isBackendEconomySynced = false,
        coins = 0,
        unlockedItems = LudoStats.DEFAULT_UNLOCKED_ITEMS,
        unlockedBadges = emptySet(),
        equippedBadgeId = "",
        equippedBoardTheme = safeBoard,
        equippedDiceTheme = safeDice,
        equippedTokenStyle = safeToken,
        dailyMissionDayKey = todayKey,
        dailyMissions = DailyMissionType.entries.map {
          com.example.data.DailyMissionProgress(type = it, current = 0, claimed = false)
        },
        dailyQuestStreak = 0,
        dailyGrandBonusClaimed = false,
        dailyLoginStreak = 0,
        lastLoginRewardDayKey = "",
        claimedAchievementIds = emptySet(),
        claimedRankRewardIds = emptySet(),
        isAccountBlocked = false,
        blockedReason = "",
        backendPlayerValueScore = 0,
        backendPlayerValueTier = "Rookie Roller",
        tournamentChampionships = 0,
        tournamentRunnerUps = 0,
        totalAdsWatched = 0,
        totalRewardedAds = 0,
        totalAdRewardCoins = 0,
        adRestrictionActive = false,
        adRestrictionStartAtMs = 0L,
        adRestrictionEndAtMs = 0L,
        adRestrictionReason = "",
        serverTrophies = null,
      )
    } else {
      val unlockedItems = LudoStats.DEFAULT_UNLOCKED_ITEMS + cloud.unlockedItems
      val unlockedBadges = cloud.unlockedBadges.toSet()
      val board = cloud.equippedBoardTheme.takeIf { it in unlockedItems }
        ?: local.equippedBoardTheme.takeIf { it in unlockedItems }
        ?: "board_classic"
      val dice = cloud.equippedDiceTheme.takeIf { it in unlockedItems }
        ?: local.equippedDiceTheme.takeIf { it in unlockedItems }
        ?: "dice_ivory"
      val token = cloud.equippedTokenStyle.takeIf { it in unlockedItems }
        ?: local.equippedTokenStyle.takeIf { it in unlockedItems }
        ?: "token_classic"
      val badge = cloud.equippedBadgeId.takeIf { it in unlockedBadges }
        ?: local.equippedBadgeId.takeIf { it in unlockedBadges }
        ?: ""
      val questMissions = if (quests != null && quests.dayKey == todayKey) {
        quests.missions
      } else {
        DailyMissionType.entries.map {
          com.example.data.DailyMissionProgress(type = it, current = 0, claimed = false)
        }
      }
      val targetUid = cloud.userId.ifBlank { activeObservedUid.orEmpty() }
      val fallbackTopLb = if (targetUid.isNotBlank()) {
        topEntries.firstOrNull { it.userId == targetUid || it.id == targetUid }
      } else null
      val matchedOwnLb = (ownLb ?: fallbackTopLb)?.takeIf {
        it.userId.isBlank() || it.userId == targetUid || it.id == targetUid || it.userId == activeObservedUid
      }
      val resolvedName = when {
        local.profileName.isNotBlank() && local.profileName != "Player 1" -> local.profileName
        !matchedOwnLb?.displayName.isNullOrBlank() && matchedOwnLb!!.displayName != "Player 1" -> matchedOwnLb.displayName.take(16)
        cloud.displayName.isNotBlank() -> cloud.displayName.take(16)
        else -> local.profileName.ifBlank { "Player 1" }
      }
      val resolvedQuickPlayed = maxOf(local.quickOnlinePlayed, matchedOwnLb?.gamesPlayed ?: 0)
      val resolvedQuickWins = maxOf(local.quickOnlineWins, matchedOwnLb?.wins ?: 0)
      val resolvedQuickCaptures = maxOf(local.quickOnlineCaptures, matchedOwnLb?.totalCaptures ?: 0)
      val resolvedQuickBestStreak = maxOf(local.quickOnlineBestStreak, matchedOwnLb?.bestStreak ?: 0)
      local.copy(
        isBackendEconomySynced = true,
        profileName = resolvedName,
        gamesPlayed = maxOf(local.gamesPlayed, cloud.gamesPlayed, resolvedQuickPlayed),
        gamesWon = maxOf(local.gamesWon, cloud.gamesWon, resolvedQuickWins),
        totalCaptures = maxOf(local.totalCaptures, cloud.totalCaptures, resolvedQuickCaptures),
        totalSixes = maxOf(local.totalSixes, cloud.totalSixes),
        bestWinStreak = maxOf(local.bestWinStreak, resolvedQuickBestStreak),
        quickOnlinePlayed = resolvedQuickPlayed,
        quickOnlineWins = resolvedQuickWins,
        quickOnlineCaptures = resolvedQuickCaptures,
        quickOnlineBestStreak = resolvedQuickBestStreak,
        coins = cloud.coins.coerceAtLeast(0),
        unlockedItems = unlockedItems,
        unlockedBadges = unlockedBadges,
        equippedBadgeId = badge,
        equippedBoardTheme = board,
        equippedDiceTheme = dice,
        equippedTokenStyle = token,
        dailyMissionDayKey = todayKey,
        dailyMissions = questMissions,
        dailyQuestStreak = cloud.dailyQuestStreak,
        dailyGrandBonusClaimed = quests?.dayKey == todayKey && quests.grandBonusClaimed,
        dailyLoginStreak = cloud.dailyLoginStreak,
        lastLoginRewardDayKey = cloud.lastLoginRewardDayKey,
        claimedAchievementIds = quests?.claimedAchievementIds ?: emptySet(),
        claimedRankRewardIds = quests?.claimedRankRewardIds ?: emptySet(),
        rewardedAdsClaimedToday = quests?.takeIf { it.dayKey == todayKey }?.rewardedAdsClaimedToday ?: 0,
        totalPlayTimeSeconds = maxOf(local.totalPlayTimeSeconds, cloud.totalPlayTimeSeconds),
        sessionsPlayed = maxOf(local.sessionsPlayed, cloud.sessionsPlayed),
        isAccountBlocked = cloud.blocked,
        blockedReason = cloud.blockedReason,
        backendPlayerValueScore = cloud.playerValueScore,
        backendPlayerValueTier = cloud.playerValueTier,
        tournamentChampionships = cloud.tournamentChampionships,
        tournamentRunnerUps = cloud.tournamentRunnerUps,
        totalAdsWatched = cloud.totalAdsWatched,
        totalRewardedAds = cloud.totalRewardedAds,
        totalAdRewardCoins = cloud.totalAdRewardCoins,
        adRestrictionActive = cloud.adRestrictionActive,
        adRestrictionStartAtMs = cloud.adRestrictionStartAtMs,
        adRestrictionEndAtMs = cloud.adRestrictionEndAtMs,
        adRestrictionReason = cloud.adRestrictionReason,
        serverTrophies = matchedOwnLb?.trophies?.coerceAtLeast(0),
      )
    }
  }.stateIn(viewModelScope, SharingStarted.Eagerly, LudoStats())

  val lastReplay: StateFlow<MatchReplay?> = replayRepository.lastReplay
  val recentReplays: StateFlow<List<MatchReplay>> = replayRepository.recentReplays

  private val _selectedReplay = MutableStateFlow<MatchReplay?>(null)
  val selectedReplay: StateFlow<MatchReplay?> = _selectedReplay.asStateFlow()

  private val secureRandom = SecureRandom()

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
  private var cloudProfileJob: Job? = null
  private var ownLeaderboardJob: Job? = null
  private var topLeaderboardJob: Job? = null
  private var onlinePublicRoomsJob: Job? = null
  private var onlineRoomJob: Job? = null
  private var onlineEventsJob: Job? = null
  private var onlineOpenTourneysJob: Job? = null
  private var onlineMyTourneysJob: Job? = null
  private var inboxJob: Job? = null
  private var friendsJob: Job? = null
  private var friendRequestsJob: Job? = null
  private var roomInvitesJob: Job? = null
  private var roomChatJob: Job? = null
  private var onlinePresenceHeartbeatJob: Job? = null
  private var onlineTurnCountdownJob: Job? = null
  private var lastTimeoutTriggeredSeq: Int = -1
  private val seenChatEventIds = mutableSetOf<String>()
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
  private var activeObservedUid: String? = null
  private var onlineLocalColor: PlayerColor? = null
  private var onlineHostSeq: Int = 0
  private var onlineGuestActionCounter: Int = 0
  private var onlineGuestLastSeq: Int = -1
  private val onlineHostLastSeqBySender = mutableMapOf<String, Int>()
  private var onlineGuestSentActionKey: String? = null
  private val processedOnlineEventIds = mutableSetOf<String>()
  private var onlineMatchStartedForRoomCode: String? = null
  private var claimedFinishedRoomCode: String? = null
  private val liveReplayFrames = mutableListOf<ReplayFrame>()
  private var activeReplayModeLabel: String = "Offline"
  private var replayReturnScreen: AppScreen = AppScreen.PLAY_HUB
  private val _profileReturnScreen = MutableStateFlow(AppScreen.PLAY_HUB)
  val profileReturnScreen: StateFlow<AppScreen> = _profileReturnScreen.asStateFlow()
  private val _tokenReturnScreen = MutableStateFlow(AppScreen.PLAY_HUB)
  val tokenReturnScreen: StateFlow<AppScreen> = _tokenReturnScreen.asStateFlow()

  init {
    viewModelScope.launch {
      _economyMessage.collectLatest { msg ->
        if (!msg.isNullOrBlank()) {
          delay(3800L)
          if (_economyMessage.value == msg) {
            _economyMessage.value = null
          }
        }
      }
    }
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
    AdMobManager.initialize(application.applicationContext)
    refreshProductionSecurityStatus()
    viewModelScope.launch {
      combine(adConfig, stats) { cfg, st -> cfg to st.adRestrictionState }
        .collect { (cfg, restriction) ->
          val nowMs = System.currentTimeMillis()
          val restricted = restriction.isActiveAt(nowMs)
          val ctx = application.applicationContext
          AdMobManager.preloadInterstitial(
            context = ctx,
            adUnitId = cfg.interstitialAdUnitId,
            isAdRestricted = restricted || !cfg.adsEnabled || (!cfg.backNavInterstitialEnabled && !cfg.postMatchInterstitialEnabled),
          )
          AdMobManager.preloadRewarded(
            context = ctx,
            adUnitId = cfg.rewardedAdUnitId,
            isAdRestricted = restricted || !cfg.adsEnabled || (!cfg.rewardedCoinsEnabled && !cfg.winMultiplierPopupEnabled && !cfg.offlineComebackEnabled),
          )
          adRestrictionExpiryJob?.cancel()
          if (restricted && restriction.endAtMs > nowMs) {
            val waitMs = ((restriction.endAtMs - nowMs) + 500L).coerceAtMost(7L * 24 * 60 * 60_000L)
            adRestrictionExpiryJob = viewModelScope.launch {
              delay(waitMs)
              val latestCfg = adConfig.value
              val stillRestricted = stats.value.isAdRestrictedAt(System.currentTimeMillis())
              if (!stillRestricted && latestCfg.adsEnabled) {
                AdMobManager.preloadInterstitial(
                  ctx,
                  latestCfg.interstitialAdUnitId,
                  isAdRestricted = !latestCfg.backNavInterstitialEnabled && !latestCfg.postMatchInterstitialEnabled,
                )
                AdMobManager.preloadRewarded(
                  ctx,
                  latestCfg.rewardedAdUnitId,
                  isAdRestricted = !latestCfg.rewardedCoinsEnabled && !latestCfg.winMultiplierPopupEnabled && !latestCfg.offlineComebackEnabled,
                )
              }
            }
          }
        }
    }
  }

  private var playtimeHeartbeatJob: Job? = null
  private var foregroundSessionStartedAtMs: Long = SystemClock.elapsedRealtime()
  private var isErasingAccount = false

  private fun startPlaytimeTracking(incrementSession: Boolean) {
    playtimeHeartbeatJob?.cancel()
    foregroundSessionStartedAtMs = SystemClock.elapsedRealtime()
    if (incrementSession) {
      viewModelScope.launch {
        flushElapsedPlaytime(markOnline = true, incrementSession = true)
      }
    }
    playtimeHeartbeatJob = viewModelScope.launch {
      while (true) {
        delay(90_000L)
        if (appInForeground && !isErasingAccount) {
          flushElapsedPlaytime(markOnline = true, incrementSession = false)
        }
      }
    }
  }

  private suspend fun flushElapsedPlaytime(
    markOnline: Boolean,
    incrementSession: Boolean,
  ) {
    if (isErasingAccount) return
    val nowMs = SystemClock.elapsedRealtime()
    val deltaSec = ((nowMs - foregroundSessionStartedAtMs) / 1000L).coerceIn(0L, 3600L)
    foregroundSessionStartedAtMs = nowMs
    statsRepository.addPlayTimeAndSession(deltaSeconds = deltaSec, incrementSession = incrementSession)
    val uid = onlineLocalUid
    if (uid != null && _cloudProfile.value?.accountStatus != "deleted") {
      val snapshot = statsRepository.statsFlow.first()
      userProfileRepository.updatePresenceAndPlaytime(
        currentUserId = uid,
        onlineNow = markOnline,
        totalPlayTimeSeconds = snapshot.totalPlayTimeSeconds,
        sessionsPlayed = snapshot.sessionsPlayed,
      )
    }
  }

  private fun checkMonthlySeasonRollover() {
    viewModelScope.launch {
      val rollover = statsRepository.ensureCurrentSeasonWithRollover()
      if (rollover.rolledOver) {
        val summary = if (rollover.bonusCoins > 0) {
          "New Monthly Season (${SeasonSystem.seasonDisplayTitle(rollover.newSeasonKey)})! " +
            "Trophies decayed 50% (${rollover.previousTrophies} → ${rollover.newTrophies}, ${rollover.newTierTitle}) " +
            "with +${rollover.bonusCoins} Season Bonus Coins queued!"
        } else {
          "New Monthly Season (${SeasonSystem.seasonDisplayTitle(rollover.newSeasonKey)})! Leaderboard trophies rolled over while Coins & Career Wins stayed safe."
        }
        _economyMessage.value = summary
        val uid = onlineLocalUid
        if (uid != null && _cloudProfile.value?.accountStatus != "deleted") {
          val updatedStats = statsRepository.statsFlow.first()
          userProfileRepository.ensureAndSyncProfile(uid, updatedStats)
          leaderboardRepository.syncPlayerStats(uid, updatedStats)
          claimPendingSeasonBonusIfSignedIn(uid)
        }
      } else {
        val uid = onlineLocalUid
        if (uid != null && _cloudProfile.value != null && _cloudProfile.value?.accountStatus != "deleted") {
          claimPendingSeasonBonusIfSignedIn(uid)
        }
      }
    }
  }

  private suspend fun claimPendingSeasonBonusIfSignedIn(uid: String) {
    val pending = statsRepository.getPendingSeasonBonus() ?: return
    val (endedSeasonKey, prevTrophies) = pending
    val claimRes = coinEconomyRepository.claimSeasonBonus(endedSeasonKey, prevTrophies)
    claimRes.onSuccess { awarded ->
      statsRepository.clearPendingSeasonBonus(endedSeasonKey)
      if (awarded > 0) {
        _cloudProfile.update { cp ->
          cp?.copy(coins = (cp.coins + awarded).coerceAtMost(10_000_000))
        }
        _economyMessage.value =
          "Season Reward Claimed! +$awarded Bonus Coins from ${SeasonSystem.seasonDisplayTitle(endedSeasonKey)} ($prevTrophies Trophies)."
      }
    }
  }

  override fun onCleared() {
    super.onCleared()
    playtimeHeartbeatJob?.cancel()
    stopAllOnlineObservers()
    bluetoothManager.release()
    soundEngine.release()
  }

  fun setAppForeground(inForeground: Boolean) {
    val wasForeground = appInForeground
    appInForeground = inForeground
    soundEngine.isMusicEnabled = inForeground && stats.value.isMusicEnabled
    val activeOnlineRoomCode = _onlineState.value.activeRoom?.roomCode
    val inActiveOnlineMatch = _screen.value == AppScreen.GAME &&
      _gameState.value.isOnlineMatch &&
      _gameState.value.phase != TurnPhase.GAME_OVER &&
      !activeOnlineRoomCode.isNullOrBlank()
    if (inForeground) {
      refreshProductionSecurityStatus()
      if (!wasForeground || playtimeHeartbeatJob == null) {
        startPlaytimeTracking(incrementSession = !wasForeground)
      }
      checkMonthlySeasonRollover()
      if (inActiveOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
        viewModelScope.launch {
          onlineRepository.sendHeartbeat(activeOnlineRoomCode)
        }
        pingPresence(PresenceState.IN_MATCH, activeOnlineRoomCode)
      } else if (onlineLocalUid != null && backendApiClient.isConfigured()) {
        pingPresence(PresenceState.ONLINE, "")
      }
      val bt = bluetoothManager.uiState.value
      if (bt.role == BluetoothRole.HOST && bt.connectedGuests.isNotEmpty() && stats.value.isMusicEnabled) {
        broadcastBluetoothMusicSync(forceSnap = true)
      } else if (bt.role == BluetoothRole.GUEST && _gameState.value.isBluetoothMatch) {
        bluetoothManager.sendToHost(BluetoothMessage.ActionRequestSync)
      }
    } else if (wasForeground) {
      playtimeHeartbeatJob?.cancel()
      playtimeHeartbeatJob = null
      if (inActiveOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
        viewModelScope.launch {
          onlineRepository.markDisconnected(activeOnlineRoomCode)
        }
      }
      if (onlineLocalUid != null && backendApiClient.isConfigured()) {
        pingPresence(PresenceState.OFFLINE, "")
      }
      viewModelScope.launch {
        flushElapsedPlaytime(markOnline = false, incrementSession = false)
      }
    }
  }

  private fun refreshProductionSecurityStatus() {
    viewModelScope.launch {
      _productionLockdownStatus.value = ProductionSecurityGate.verifyAndEvaluate(backendApiClient)
    }
  }

  private fun checkOnlineLockdownBlockMessage(): String? {
    val status = ProductionSecurityGate.evaluateStatus(
      backendUrlConfigured = backendApiClient.isConfigured(),
      appCheckStatus = AppCheckStatusHolder.status.value,
    )
    _productionLockdownStatus.value = status
    if (!status.blocked) return null
    return status.reasons.firstOrNull()
      ?: "Online play is locked in this release build until trusted backend & App Check are verified."
  }

  fun onAuthUserChanged(uid: String?) {
    if (uid == null) {
      activeObservedUid = null
      onlineLocalUid = null
      syncedCountryForUid = null
      adminVerificationJob?.cancel()
      adminVerificationJob = null
      _isBackendAdminVerified.value = false
      if (_screen.value == AppScreen.ADMIN_CONSOLE) {
        _screen.value = AppScreen.PLAY_HUB
      }
      cloudProfileJob?.cancel()
      cloudProfileJob = null
      ownLeaderboardJob?.cancel()
      ownLeaderboardJob = null
      _ownLeaderboardEntry.value = null
      topLeaderboardJob?.cancel()
      topLeaderboardJob = null
      _topLeaderboardEntries.value = emptyList()
      onlineOpenTourneysJob?.cancel()
      onlineOpenTourneysJob = null
      onlineMyTourneysJob?.cancel()
      onlineMyTourneysJob = null
      inboxJob?.cancel()
      inboxJob = null
      friendsJob?.cancel()
      friendsJob = null
      friendRequestsJob?.cancel()
      friendRequestsJob = null
      roomInvitesJob?.cancel()
      roomInvitesJob = null
      stopAllOnlineObservers()
      _cloudProfile.value = null
      _onlineDailyQuests.value = null
      _onlineTournamentState.value = OnlineTournamentUiState()
      _onlineState.value = OnlineUiState()
      _inboxItems.value = emptyList()
      _friends.value = emptyList()
      _friendRequests.value = emptyList()
      _incomingRoomInvites.value = emptyList()
      _clubsSnapshot.value = ClubFeedSnapshot()
      _clubsStatusMessage.value = null
      _rejoinableRoom.value = null
      _seasonRecap.value = null
      _showSeasonRecapDialog.value = false
      onlineMatchRole = OnlineRole.NONE
      onlineMemberUidByColor = emptyMap()
      onlineLocalColor = null
      return
    }
    val onlineChanged = onlineLocalUid != uid
    onlineLocalUid = uid
    if (activeObservedUid != uid) {
      activeObservedUid = uid
      refreshProductionSecurityStatus()
      _isBackendAdminVerified.value = false
      adminVerificationJob?.cancel()
      adminVerificationJob = viewModelScope.launch {
        val verified = moderationRepository.verifyBackendAdminAccess().getOrDefault(false)
        if (onlineLocalUid == uid) {
          _isBackendAdminVerified.value = verified
          if (!verified && _screen.value == AppScreen.ADMIN_CONSOLE) {
            _screen.value = AppScreen.PLAY_HUB
          }
        }
      }
      if (syncedCountryForUid != uid) {
        viewModelScope.launch {
          val cc = Locale.getDefault().country.trim().uppercase()
          if (cc.length == 2) {
            backendApiClient.syncCountry(cc).onSuccess {
              if (onlineLocalUid == uid) syncedCountryForUid = uid
            }
          }
        }
      }
      viewModelScope.launch {
        statsRepository.ensureQuickOnlineStatsOwner(uid)
      }
      startObservingCloudProfile(uid)
      startObservingOwnLeaderboardEntry(uid)
      startObservingTopLeaderboard()
      refreshOnlineDailyQuests()
      startObservingOnlineTournaments()
      startObservingSocialAndLiveOps(uid)
      checkRejoinableAndSeasonRecap(uid)
      if (backendApiClient.isConfigured()) {
        pingPresence(PresenceState.ONLINE, "")
      }
    }
    if (_screen.value == AppScreen.ONLINE_LOBBY && _onlineState.value.activeRoom == null) {
      if (onlineChanged || onlinePublicRoomsJob == null) {
        startObservingOnlinePublicRooms()
      }
      if (onlineChanged || onlineOpenTourneysJob == null) {
        startObservingOnlineTournaments()
      }
    }
  }

  private fun startObservingSocialAndLiveOps(uid: String) {
    inboxJob?.cancel()
    inboxJob = viewModelScope.launch {
      liveOpsRepository.observeMergedInbox(uid)
        .catch { err -> if (err is CancellationException) throw err }
        .collect { _inboxItems.value = it }
    }
    friendsJob?.cancel()
    friendsJob = viewModelScope.launch {
      socialRepository.observeFriends(uid)
        .catch { err -> if (err is CancellationException) throw err }
        .collect { _friends.value = it }
    }
    friendRequestsJob?.cancel()
    friendRequestsJob = viewModelScope.launch {
      socialRepository.observeFriendRequests(uid)
        .catch { err -> if (err is CancellationException) throw err }
        .collect { _friendRequests.value = it }
    }
    roomInvitesJob?.cancel()
    roomInvitesJob = viewModelScope.launch {
      socialRepository.observeIncomingRoomInvites(uid)
        .catch { err -> if (err is CancellationException) throw err }
        .collect { _incomingRoomInvites.value = it }
    }
    refreshClubs("")
  }

  private fun checkRejoinableAndSeasonRecap(uid: String) {
    viewModelScope.launch {
      val active = onlineRepository.findActiveRejoinableRoom()
      if (onlineLocalUid == uid) {
        _rejoinableRoom.value = active
      }
    }
    if (backendApiClient.isConfigured()) {
      viewModelScope.launch {
        liveOpsRepository.fetchSeasonRecap().onSuccess { recap ->
          if (onlineLocalUid == uid && recap.hasRecap && recap.seasonKey.isNotBlank()) {
            _seasonRecap.value = recap
            if (!liveOpsRepository.hasSeenSeasonRecap(recap.seasonKey)) {
              _showSeasonRecapDialog.value = true
            }
          }
        }
      }
    }
  }

  private fun startObservingTopLeaderboard() {
    topLeaderboardJob?.cancel()
    topLeaderboardJob = viewModelScope.launch {
      leaderboardRepository.observeGlobalLeaderboard(limit = 10L)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { list ->
          _topLeaderboardEntries.value = list
        }
    }
  }

  private fun startObservingOwnLeaderboardEntry(uid: String) {
    ownLeaderboardJob?.cancel()
    ownLeaderboardJob = viewModelScope.launch {
      leaderboardRepository.observeOwnEntry(uid)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { entry ->
          if (onlineLocalUid == uid) {
            _ownLeaderboardEntry.value = entry
          }
        }
    }
  }

  private fun startObservingCloudProfile(uid: String) {
    cloudProfileJob?.cancel()
    cloudProfileJob = viewModelScope.launch {
      userProfileRepository.observeOwnProfile(uid)
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { profile ->
          _cloudProfile.value = profile
          if (profile != null && cloudHydratedUids.add(uid)) {
            statsRepository.mergeCloudProfile(profile)
          }
        }
    }
  }

  fun refreshOnlineDailyQuests() {
    if (onlineLocalUid == null) {
      _onlineDailyQuests.value = null
      return
    }
    viewModelScope.launch {
      coinEconomyRepository.loadOnlineDailyQuestSnapshot().onSuccess { snapshot ->
        _onlineDailyQuests.value = snapshot
      }
    }
  }

  fun clearEconomyMessage() {
    _economyMessage.value = null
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
      if (cloudProfile != null) {
        if (_cloudProfile.value == null) {
          _cloudProfile.value = cloudProfile
        }
        if (cloudHydratedUids.add(uid)) {
          statsRepository.mergeCloudProfile(cloudProfile)
        }
        claimPendingSeasonBonusIfSignedIn(uid)
        refreshOnlineDailyQuests()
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
      val uid = onlineLocalUid
      if (uid != null) {
        val current = stats.value.copy(
          profileName = name.trim().ifEmpty { "Player 1" }.take(16),
          avatarId = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID),
        )
        userProfileRepository.ensureAndSyncProfile(uid, current)
      }
    }
  }

  fun purchaseOrEquipShopItem(itemId: String, cost: Int, category: ShopCategory) {
    soundEngine.playUiTap()
    val uid = onlineLocalUid
    val isStarterFree = itemId in CoinEconomyCatalog.STARTER_FREE_ITEMS
    if (isStarterFree && uid == null) {
      viewModelScope.launch {
        statsRepository.equipCosmeticLocally(itemId, category)
      }
      return
    }
    if (uid == null) {
      _economyMessage.value = "Sign in with Google to spend or sync Coins and unlock items."
      return
    }
    viewModelScope.launch {
      if (isStarterFree) {
        statsRepository.equipCosmeticLocally(itemId, category, stats.value.unlockedItems)
      }
      val res = coinEconomyRepository.purchaseOrEquipItem(itemId, category)
      res.onSuccess { outcome ->
        val updatedUnlocked = stats.value.unlockedItems + outcome.itemId
        statsRepository.equipCosmeticLocally(outcome.itemId, category, updatedUnlocked)
        _cloudProfile.update { cp ->
          cp?.copy(
            coins = outcome.newCoinBalance,
            unlockedItems = if (outcome.unlockedNow) (cp.unlockedItems + outcome.itemId).distinct() else cp.unlockedItems,
            equippedBoardTheme = if (category == ShopCategory.BOARD) outcome.itemId else cp.equippedBoardTheme,
            equippedDiceTheme = if (category == ShopCategory.DICE) outcome.itemId else cp.equippedDiceTheme,
            equippedTokenStyle = if (category == ShopCategory.TOKEN) outcome.itemId else cp.equippedTokenStyle,
            avatarId = if (category == ShopCategory.AVATAR) {
              CoinEconomyCatalog.avatarIdForShopItem(outcome.itemId) ?: cp.avatarId
            } else {
              cp.avatarId
            },
          )
        }
        if (outcome.unlockedNow) {
          soundEngine.playGoalReach()
          _economyMessage.value = "Unlocked! Remaining balance: ${outcome.newCoinBalance} Coins."
        }
      }.onFailure { err ->
        if (isStarterFree) {
          val msg = err.localizedMessage.orEmpty()
          if (msg.contains("PERMISSION_DENIED", ignoreCase = true)) {
            _economyMessage.value = "Default item equipped on this device. Cloud sync needs updated Firestore rules."
          } else {
            _economyMessage.value = "Default item equipped locally."
          }
        } else {
          _economyMessage.value = err.localizedMessage ?: "Unable to complete Coin purchase."
        }
      }
    }
  }

  fun claimDailyMission(type: DailyMissionType) {
    val uid = onlineLocalUid
    if (uid == null) {
      soundEngine.playUiTap()
      _economyMessage.value = "Sign in with Google and finish Random Match or Coin Cup games online to claim Daily Quest Coins."
      return
    }
    viewModelScope.launch {
      val res = coinEconomyRepository.claimDailyMission(type)
      res.onSuccess { claim ->
        soundEngine.playGoalReach()
        refreshOnlineDailyQuests()
        _economyMessage.value = buildString {
          append("Claimed +${claim.coinsAwarded} Coins")
          claim.unlockedSkinTitle?.let { append(" • Unlocked $it") }
          claim.unlockedBadge?.let { append(" • Badge: ${it.title}") }
          append("!")
        }
      }.onFailure { err ->
        soundEngine.playUiTap()
        _economyMessage.value = err.localizedMessage ?: "Complete this quest in Random Match or Coin Cup first."
      }
    }
  }

  fun claimDailyGrandBonus() {
    val uid = onlineLocalUid
    if (uid == null) {
      soundEngine.playUiTap()
      _economyMessage.value = "Sign in with Google to claim the Daily Grand Chest."
      return
    }
    viewModelScope.launch {
      val res = coinEconomyRepository.claimDailyGrandChest()
      res.onSuccess { claim ->
        soundEngine.playGoalReach()
        refreshOnlineDailyQuests()
        _economyMessage.value = "Daily Grand Chest opened! +${claim.coinsAwarded} Coins!"
      }.onFailure { err ->
        soundEngine.playUiTap()
        _economyMessage.value = err.localizedMessage ?: "Complete and claim all 5 daily quests first."
      }
    }
  }

  fun claimDailyLoginReward() {
    val uid = onlineLocalUid
    if (uid == null) {
      soundEngine.playUiTap()
      _economyMessage.value = "Sign in with Google to claim Daily Login Coins."
      return
    }
    viewModelScope.launch {
      if (_cloudProfile.value == null) {
        userProfileRepository.ensureAndSyncProfile(uid, stats.value).getOrNull()?.let { created ->
          _cloudProfile.value = created
        }
      }
      val res = coinEconomyRepository.claimDailyLoginReward()
      res.onSuccess { claim ->
        soundEngine.playGoalReach()
        _cloudProfile.update { cp ->
          cp?.copy(
            coins = claim.newCoinBalance,
            dailyLoginStreak = claim.streakDay,
            lastLoginRewardDayKey = claim.dayKey,
          )
        }
        _economyMessage.value = "Day ${claim.streakDay} Daily Reward claimed! ${claim.reward.summaryLabel()}"
      }.onFailure { err ->
        soundEngine.playUiTap()
        _economyMessage.value = err.localizedMessage ?: "Already claimed today's login reward."
      }
    }
  }

  fun claimAchievement(spec: AchievementSpec) {
    val uid = onlineLocalUid
    if (uid == null) {
      soundEngine.playUiTap()
      _economyMessage.value = "Sign in with Google and play Online Ranked games to claim Achievements."
      return
    }
    viewModelScope.launch {
      if (spec.metric != AchievementMetric.QUEST_STREAK && spec.metric != AchievementMetric.UNLOCKED_COSMETICS) {
        leaderboardRepository.syncPlayerStats(uid, stats.value)
      }
      val res = coinEconomyRepository.claimAchievement(spec)
      res.onSuccess { outcome ->
        soundEngine.playGoalReach()
        _onlineDailyQuests.update { q ->
          q?.copy(claimedAchievementIds = q.claimedAchievementIds + spec.id)
        }
        _cloudProfile.update { cp ->
          cp?.copy(
            coins = outcome.newCoinBalance,
            unlockedBadges = outcome.unlockedBadge?.let { (cp.unlockedBadges + it.id).distinct() } ?: cp.unlockedBadges,
            equippedBadgeId = cp.equippedBadgeId.ifEmpty { outcome.unlockedBadge?.id.orEmpty() },
          )
        }
        refreshOnlineDailyQuests()
        _economyMessage.value = buildString {
          append("Achievement unlocked: +${outcome.coinsAwarded} Coins")
          outcome.unlockedBadge?.let { append(" • Badge: ${it.title}") }
          append("!")
        }
      }.onFailure { err ->
        soundEngine.playUiTap()
        _economyMessage.value = err.localizedMessage ?: "Complete ${spec.title} online to claim."
      }
    }
  }

  fun claimRankReward(spec: RankRewardSpec) {
    val uid = onlineLocalUid
    if (uid == null) {
      soundEngine.playUiTap()
      _economyMessage.value = "Sign in with Google to claim League Rank exclusives."
      return
    }
    viewModelScope.launch {
      leaderboardRepository.syncPlayerStats(uid, stats.value)
      val res = coinEconomyRepository.claimRankReward(spec)
      res.onSuccess { outcome ->
        soundEngine.playGoalReach()
        _onlineDailyQuests.update { q ->
          q?.copy(claimedRankRewardIds = q.claimedRankRewardIds + spec.id)
        }
        _cloudProfile.update { cp ->
          cp?.copy(
            coins = outcome.newCoinBalance,
            unlockedItems = outcome.unlockedItemId?.let { (cp.unlockedItems + it).distinct() } ?: cp.unlockedItems,
            unlockedBadges = outcome.unlockedBadge?.let { (cp.unlockedBadges + it.id).distinct() } ?: cp.unlockedBadges,
            equippedBadgeId = cp.equippedBadgeId.ifEmpty { outcome.unlockedBadge?.id.orEmpty() },
          )
        }
        refreshOnlineDailyQuests()
        _economyMessage.value = buildString {
          append("${spec.tierTitle} Reward claimed: +${outcome.coinsAwarded} Coins")
          outcome.unlockedItemTitle?.let { append(" • $it") }
          outcome.unlockedBadge?.let { append(" • ${it.title} Badge") }
          append("!")
        }
      }.onFailure { err ->
        soundEngine.playUiTap()
        _economyMessage.value = err.localizedMessage ?: "Reach ${spec.tierTitle} online to claim this reward."
      }
    }
  }

  fun equipProfileBadge(badgeId: String) {
    soundEngine.playUiTap()
    val uid = onlineLocalUid
    if (uid == null) {
      _economyMessage.value = "Sign in with Google to equip earned Profile Badges."
      return
    }
    viewModelScope.launch {
      val allowedBadges = stats.value.unlockedBadges
      if (badgeId.isNotEmpty() && badgeId !in allowedBadges) {
        _economyMessage.value = "Earn this badge in Online Daily Quests first."
        return@launch
      }
      statsRepository.equipProfileBadgeLocally(badgeId, allowedBadges)
      _cloudProfile.update { cp -> cp?.copy(equippedBadgeId = badgeId) }
      userProfileRepository.ensureAndSyncProfile(uid, stats.value.copy(equippedBadgeId = badgeId))
    }
  }

  fun openPlayHub(tab: HubTab = HubTab.PLAY) {
    soundEngine.playUiTap()
    _economyMessage.value = null
    _hubTab.value = tab
    _screen.value = AppScreen.PLAY_HUB
    if (onlineLocalUid != null && (tab == HubTab.SHOP || tab == HubTab.PROFILE || tab == HubTab.STATS)) {
      refreshOnlineDailyQuests()
    }
  }

  fun selectHubTab(tab: HubTab) {
    soundEngine.playUiTap()
    _economyMessage.value = null
    _hubTab.value = tab
    if (onlineLocalUid != null && (tab == HubTab.SHOP || tab == HubTab.PROFILE || tab == HubTab.STATS)) {
      refreshOnlineDailyQuests()
    }
  }

  fun backToWelcome() {
    soundEngine.playUiTap()
    _economyMessage.value = null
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

  fun openTokenCustomization(returnTo: AppScreen = _screen.value) {
    soundEngine.playUiTap()
    if (returnTo != AppScreen.TOKEN_CUSTOMIZATION) {
      _tokenReturnScreen.value = returnTo
    }
    _screen.value = AppScreen.TOKEN_CUSTOMIZATION
  }

  fun closeTokenCustomization() {
    soundEngine.playUiTap()
    val dest = _tokenReturnScreen.value
    _screen.value = if (dest == AppScreen.TOKEN_CUSTOMIZATION) AppScreen.PLAY_HUB else dest
  }

  fun saveProfileLoadout(
    name: String,
    avatarId: Int,
    diceThemeId: String,
  ) {
    soundEngine.playUiTap()
    val sanitized = name.trim().ifEmpty { "Player 1" }.take(16)
    val prevProfileName = stats.value.profileName
    val currentUnlocked = CoinEconomyCatalog.STARTER_FREE_ITEMS + stats.value.unlockedItems
    val requestedAvatar = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
    val safeAvatarId = if (CoinEconomyCatalog.isAvatarOwned(requestedAvatar, currentUnlocked)) {
      requestedAvatar
    } else {
      stats.value.avatarId.takeIf { CoinEconomyCatalog.isAvatarOwned(it, currentUnlocked) } ?: 0
    }
    val origin = _profileReturnScreen.value
    viewModelScope.launch {
      statsRepository.updateProfile(sanitized, safeAvatarId)
      val diceOption = DICE_SKIN_OPTIONS.firstOrNull { it.id == diceThemeId }
      val uid = onlineLocalUid
      if (diceOption != null && diceThemeId != stats.value.equippedDiceTheme &&
        (diceOption.id in CoinEconomyCatalog.STARTER_FREE_ITEMS || diceOption.id in currentUnlocked)
      ) {
        statsRepository.equipCosmeticLocally(diceOption.id, ShopCategory.DICE, currentUnlocked)
        if (uid != null) {
          coinEconomyRepository.purchaseOrEquipItem(diceOption.id, ShopCategory.DICE)
        }
      }
      if (uid != null) {
        userProfileRepository.ensureAndSyncProfile(
          uid,
          stats.value.copy(
            profileName = sanitized,
            avatarId = safeAvatarId,
            equippedDiceTheme = if (diceOption != null && (diceOption.id in CoinEconomyCatalog.STARTER_FREE_ITEMS || diceOption.id in currentUnlocked)) diceOption.id else stats.value.equippedDiceTheme,
          ),
        )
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
    val replay = lastReplay.value ?: return
    openReplayInternal(replay)
  }

  fun openReplayFromHistory(replay: MatchReplay) {
    openReplayInternal(replay)
  }

  private fun openReplayInternal(replay: MatchReplay) {
    soundEngine.playUiTap()
    _selectedReplay.value = replay
    if (_screen.value != AppScreen.MATCH_REPLAY) {
      replayReturnScreen = if (_screen.value == AppScreen.GAME) {
        when {
          _gameState.value.isOnlineTournamentMatch -> AppScreen.ONLINE_LOBBY
          _gameState.value.isTournamentMatch && _tournamentState.value != null -> AppScreen.TOURNAMENT
          else -> AppScreen.PLAY_HUB
        }
      } else {
        _screen.value
      }
    }
    _screen.value = AppScreen.MATCH_REPLAY
  }

  fun closeReplayViewer() {
    soundEngine.playUiTap()
    _selectedReplay.value = null
    _screen.value = if (replayReturnScreen == AppScreen.MATCH_REPLAY) {
      AppScreen.PLAY_HUB
    } else {
      replayReturnScreen
    }
  }

  fun toggleMatchSpeed() {
    soundEngine.playUiTap()
    _gameState.update { it.copy(isFastSpeed = !it.isFastSpeed) }
  }

  private suspend fun speedDelay(baseMs: Long) {
    delay(BotReactionHelper.scaleDelayForSpeed(baseMs, _gameState.value.isFastSpeed))
  }

  private fun maybeTriggerBotReaction(color: PlayerColor, event: BotReactionEvent) {
    val player = _gameState.value.players.firstOrNull { it.color == color } ?: return
    if (!player.isAi) return
    val preset = BotReactionHelper.chooseBotReaction(event) ?: return
    showBoardEmoteBubble(
      id = "bot_${color.name}_${event.name}_${SystemClock.elapsedRealtime()}",
      playerColor = color,
      senderName = player.name,
      emoji = preset.emoji,
      label = preset.label,
    )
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

    val equippedToken = stats.value.equippedTokenStyle.ifBlank { "token_classic" }
    val onlyOneHuman = listOfNotNull(node.playerA, node.playerB).count { !it.isBot } == 1
    val styledNode = node.copy(
      playerA = node.playerA?.let { p ->
        if (!p.isBot && (p.id == "p_1" || onlyOneHuman)) p.copy(tokenStyleId = equippedToken) else p
      },
      playerB = node.playerB?.let { p ->
        if (!p.isBot && (p.id == "p_1" || onlyOneHuman)) p.copy(tokenStyleId = equippedToken) else p
      },
    )
    val matchConfig = TournamentEngine.buildMatchConfigForNode(
      node = styledNode,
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
      localTokenStyle = currentStats.equippedTokenStyle,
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

  fun setBluetoothTournamentParticipantCount(count: Int) {
    soundEngine.playUiTap()
    _bluetoothTournamentSetup.update { it.copy(participantCount = count.coerceIn(4, 8)) }
  }

  fun setBluetoothTournamentTokensPerPlayer(tokens: Int) {
    soundEngine.playUiTap()
    _bluetoothTournamentSetup.update { it.copy(tokensPerPlayer = tokens.coerceIn(1, 4)) }
  }

  fun startBluetoothTournamentBracket(shuffleSeeds: Boolean = false) {
    soundEngine.playUiTap()
    val bt = bluetoothManager.uiState.value
    val count = _bluetoothTournamentSetup.value.participantCount.coerceIn(4, 8)
    val tokens = _bluetoothTournamentSetup.value.tokensPerPlayer.coerceIn(1, 4)
    val curStats = stats.value
    val usedColors = mutableListOf(PlayerColor.RED)
    val hostParticipant = TournamentParticipant(
      id = "bt_host",
      seed = 1,
      name = curStats.profileName.ifBlank { "Host" }.take(16),
      isBot = false,
      preferredColor = PlayerColor.RED,
      tokenStyleId = curStats.equippedTokenStyle.ifBlank { "token_classic" },
    )
    val guestParticipants = bt.connectedGuests.take(count - 1).mapIndexed { idx, guest ->
      val color = if (guest.assignedColor !in usedColors) {
        guest.assignedColor
      } else {
        PlayerColor.ALL_COLORS.first { it !in usedColors }
      }
      usedColors += color
      TournamentParticipant(
        id = "bt_peer_${guest.peerId}",
        seed = idx + 2,
        name = guest.playerName.ifBlank { "Guest ${idx + 1}" }.take(16),
        isBot = false,
        preferredColor = color,
        tokenStyleId = guest.tokenStyle.ifBlank { "token_classic" },
      )
    }
    val fillDefaults = TournamentEngine.defaultParticipants()
    val filled = mutableListOf(hostParticipant)
    filled.addAll(guestParticipants)
    var botIdx = 1
    while (filled.size < count) {
      val template = fillDefaults.getOrNull(botIdx)
      val nextColor = PlayerColor.ALL_COLORS[filled.size % PlayerColor.ALL_COLORS.size]
      filled += TournamentParticipant(
        id = "bt_bot_${filled.size + 1}",
        seed = filled.size + 1,
        name = template?.name ?: nextColor.botName,
        isBot = true,
        difficulty = template?.difficulty ?: AiDifficulty.MEDIUM,
        preferredColor = nextColor,
      )
      botIdx++
    }

    val updatedSetup = _bluetoothTournamentSetup.value.copy(
      participantCount = count,
      tokensPerPlayer = tokens,
      participants = filled,
    )
    _bluetoothTournamentSetup.value = updatedSetup
    _bluetoothTournamentState.value = TournamentEngine.createBracket(
      setup = updatedSetup,
      shuffleSeeds = shuffleSeeds,
    ).copy(title = "Bluetooth Cup")
  }

  fun resetBluetoothTournamentBracket() {
    soundEngine.playUiTap()
    _bluetoothTournamentState.value = null
  }

  fun playBluetoothTournamentMatch(matchId: String) {
    val tourney = _bluetoothTournamentState.value ?: return
    val node = tourney.findMatch(matchId) ?: return
    if (!node.isReadyToPlay) return
    soundEngine.playUiTap()

    val matchConfig = TournamentEngine.buildMatchConfigForNode(
      node = node,
      tokensPerPlayer = tourney.tokensPerPlayer,
      rulesTemplate = _setupConfig.value.rules,
    )
    val bt = bluetoothManager.uiState.value
    val peerColorMap = mutableMapOf<PlayerColor, String>()
    var hostColorInMatch: PlayerColor? = null

    listOf(node.playerA to matchConfig.seats[0].color, node.playerB to matchConfig.seats[1].color)
      .forEach { (participant, seatColor) ->
        if (participant != null) {
          when {
            participant.id == "bt_host" -> hostColorInMatch = seatColor
            participant.id.startsWith("bt_peer_") -> {
              val peerId = participant.id.removePrefix("bt_peer_")
              if (bt.connectedGuests.any { it.peerId == peerId }) {
                peerColorMap[seatColor] = peerId
              }
            }
          }
        }
      }

    bluetoothHostSeq = 0L
    remoteGuestColors = peerColorMap
    bluetoothMatchRole = if (peerColorMap.isNotEmpty() && bt.role == BluetoothRole.HOST) {
      BluetoothRole.HOST
    } else {
      BluetoothRole.NONE
    }
    guestLocalColor = hostColorInMatch

    if (bluetoothMatchRole == BluetoothRole.HOST) {
      peerColorMap.forEach { (color, peerId) ->
        bluetoothManager.sendToPeer(
          peerId = peerId,
          message = BluetoothMessage.StartMatch(
            config = matchConfig,
            assignedColor = color,
            tournamentMatchLabel = node.roundLabel,
          ),
        )
      }
      bluetoothManager.markInMatch(true)
      launchBluetoothHostActionLoop()
    }

    _bluetoothTournamentState.value = tourney.copy(activeMatchId = node.matchId)
    startMatchInternal(
      config = matchConfig,
      isBluetooth = bluetoothMatchRole == BluetoothRole.HOST,
      localColor = if (bluetoothMatchRole == BluetoothRole.HOST) hostColorInMatch else null,
      tournamentMatchLabel = node.roundLabel,
      isBluetoothTournament = true,
    )
    if (bluetoothMatchRole == BluetoothRole.HOST) {
      broadcastBluetoothSnapshotIfHost()
      broadcastBluetoothMusicSync(forceSnap = true)
    }
  }

  fun simulateBluetoothTournamentMatch(matchId: String) {
    val tourney = _bluetoothTournamentState.value ?: return
    val node = tourney.findMatch(matchId) ?: return
    if (!node.isReadyToPlay || _isSimulatingBluetoothTournamentMatch.value) return
    soundEngine.playUiTap()
    _isSimulatingBluetoothTournamentMatch.value = true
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
      _bluetoothTournamentState.update { latest ->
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
      _isSimulatingBluetoothTournamentMatch.value = false
    }
  }

  fun returnToBluetoothTournamentFromGame() {
    soundEngine.playUiTap()
    turnJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()
    if (bluetoothManager.uiState.value.role == BluetoothRole.HOST) {
      bluetoothManager.markInMatch(false)
      broadcastLobbyStateIfHost()
    }
    bluetoothHostActionQueueJob?.cancel()
    bluetoothHostActionQueueJob = null
    bluetoothMatchRole = BluetoothRole.NONE
    remoteGuestColors = emptyMap()
    guestLocalColor = null
    _bluetoothTournamentState.update { it?.copy(activeMatchId = null) }
    _gameState.update { it.copy(isPaused = false) }
    _screen.value = AppScreen.BLUETOOTH_LOBBY
  }

  fun openOnlineLobby(uid: String?, openCoinTournaments: Boolean = false) {
    soundEngine.playUiTap()
    onlineLocalUid = uid
    _onlineTournamentState.update { it.copy(showCoinTournamentsTab = openCoinTournaments) }
    _screen.value = AppScreen.ONLINE_LOBBY
    if (uid != null && _onlineState.value.activeRoom == null) {
      startObservingOnlinePublicRooms()
      startObservingOnlineTournaments()
    } else if (uid == null) {
      stopAllOnlineObservers()
      _onlineState.value = OnlineUiState()
      _onlineTournamentState.value = OnlineTournamentUiState(showCoinTournamentsTab = openCoinTournaments)
    }
  }

  fun openOnlineTournaments(uid: String?) {
    openOnlineLobby(uid = uid, openCoinTournaments = true)
  }

  fun setOnlineLobbySubTab(showCoinTournaments: Boolean) {
    soundEngine.playUiTap()
    _onlineTournamentState.update {
      it.copy(showCoinTournamentsTab = showCoinTournaments, errorMessage = null, statusMessage = null)
    }
    if (showCoinTournaments && onlineLocalUid != null && onlineOpenTourneysJob == null) {
      startObservingOnlineTournaments()
    }
  }

  fun onOnlineAuthChanged(uid: String?) {
    onAuthUserChanged(uid)
  }

  fun refreshOnlinePublicRooms() {
    soundEngine.playUiTap()
    if (onlineLocalUid != null && _onlineState.value.activeRoom == null) {
      startObservingOnlinePublicRooms()
      startObservingOnlineTournaments()
    }
  }

  fun updateOnlineRoomCodeInput(code: String) {
    val sanitized = code.uppercase().filter { it.isLetterOrDigit() }.take(16)
    _onlineState.update { it.copy(roomCodeInput = sanitized, errorMessage = null) }
  }

  fun createOnlineRoom(publicRoom: Boolean) {
    if (_onlineState.value.isBusy || _onlineState.value.activeRoom != null) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineState.update { it.copy(errorMessage = reason) }
      return
    }
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    if (stats.value.isAccountBlocked) {
      _onlineState.update {
        it.copy(
          errorMessage = "Account restricted: ${stats.value.blockedReason.ifBlank { "Contact support." }}",
        )
      }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Creating Friends room…") }
      val curStats = stats.value
      val res = onlineRepository.createRoom(
        playerName = curStats.profileName,
        avatarId = curStats.avatarId,
        publicRoom = publicRoom,
        config = _setupConfig.value,
        tokenStyle = curStats.equippedTokenStyle,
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
    if (_onlineState.value.isBusy || _onlineState.value.activeRoom != null) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineState.update { it.copy(errorMessage = reason) }
      return
    }
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    if (stats.value.isAccountBlocked) {
      _onlineState.update {
        it.copy(
          errorMessage = "Account restricted: ${stats.value.blockedReason.ifBlank { "Contact support." }}",
        )
      }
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
        tokenStyle = curStats.equippedTokenStyle,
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

  fun startRandomMatchWithPrefs(
    playerCount: Int,
    tokensPerPlayer: Int,
  ) {
    setPlayerCount(playerCount.coerceIn(2, 4))
    setTokensPerPlayer(tokensPerPlayer.coerceIn(1, 4))
    randomMatchOnline()
  }

  fun randomMatchOnline() {
    if (_onlineState.value.isBusy || _onlineState.value.activeRoom != null) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineState.update { it.copy(errorMessage = reason) }
      return
    }
    if (onlineLocalUid == null) {
      _onlineState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    if (stats.value.isAccountBlocked) {
      _onlineState.update {
        it.copy(
          errorMessage = "Account restricted: ${stats.value.blockedReason.ifBlank { "Contact support." }}",
        )
      }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Searching for compatible players…") }
      val curStats = stats.value
      val res = onlineRepository.randomMatch(
        playerName = curStats.profileName,
        avatarId = curStats.avatarId,
        fallbackConfig = _setupConfig.value,
        tokenStyle = curStats.equippedTokenStyle,
      )
      res.onSuccess { room ->
        enterOnlineRoom(room)
      }.onFailure { err ->
        _onlineState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Random Match failed.",
          )
        }
      }
    }
  }

  fun quickMatchOnline() = randomMatchOnline()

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
        hostTokenStyle = stats.value.equippedTokenStyle,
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

  fun startOnlineMatchAsHost() = startOnlineMatchInternalAsHost(backfillBots = false)

  fun startOnlineMatchWithBots() = startOnlineMatchInternalAsHost(backfillBots = true)

  private fun startOnlineMatchInternalAsHost(backfillBots: Boolean) {
    val room = _onlineState.value.activeRoom ?: return
    val uid = onlineLocalUid ?: return
    if (room.hostUid != uid) return
    if (backfillBots) {
      if (!room.isQuickMatch || room.members.isEmpty()) return
    } else if (room.members.size < 2) {
      return
    }
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineState.update { it.copy(errorMessage = reason) }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineRepository.startMatch(
        room = room,
        hostTokenStyle = stats.value.equippedTokenStyle,
        backfillBots = backfillBots,
      )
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
        onlineGuestLastSeq = -1
        onlineHostLastSeqBySender.clear()
        onlineGuestActionCounter = 0
        onlineGuestSentActionKey = null
        claimedFinishedRoomCode = null
        processedOnlineEventIds.clear()

        val tourneyMatchLabel = resolveOnlineTournamentLabel(room)
        _onlineState.update { it.copy(isBusy = false) }
        if (onlineRepository.isTrustedBackendConfigured) {
          launchOnlineGuestEventLoop()
        }
        startObservingOnlineEvents(room.roomCode)
        startObservingRoomChat(room.roomCode)
        startOnlinePresenceHeartbeat(room.roomCode)
        startMatchInternal(
          config = matchConfig,
          isBluetooth = false,
          isOnline = true,
          localColor = hostSeat.color,
          tournamentMatchLabel = tourneyMatchLabel,
        )
      }.onFailure { err ->
        _onlineState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Unable to start online match.")
        }
      }
    }
  }

  fun selectOnlineTournament(tourneyId: String?) {
    soundEngine.playUiTap()
    _onlineTournamentState.update {
      it.copy(selectedTourneyId = tourneyId, errorMessage = null, statusMessage = null)
    }
  }

  fun updateOnlineTournamentJoinCodeInput(code: String) {
    val sanitized = code.uppercase().filter { it.isLetterOrDigit() || it == '_' || it == '-' }.take(16)
    _onlineTournamentState.update { it.copy(joinCodeInput = sanitized, errorMessage = null) }
  }

  fun clearOnlineTournamentMessages() {
    _onlineTournamentState.update { it.copy(errorMessage = null, statusMessage = null) }
  }

  fun createOnlineTournament(
    title: String,
    bracketSize: Int,
    entryFee: Int,
    tokensPerPlayer: Int,
    podSize: Int = 2,
    simultaneousMatches: Boolean = true,
    rulesTemplate: LudoRules = _setupConfig.value.rules,
  ) {
    if (_onlineTournamentState.value.isBusy) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineTournamentState.update { it.copy(errorMessage = reason) }
      return
    }
    if (onlineLocalUid == null) {
      _onlineTournamentState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    if (stats.value.isAccountBlocked) {
      _onlineTournamentState.update {
        it.copy(
          errorMessage = "Account restricted: ${stats.value.blockedReason.ifBlank { "Contact support." }}",
        )
      }
      return
    }
    soundEngine.playUiTap()
    val safeSize = bracketSize.coerceIn(
      CoinEconomyCatalog.MIN_TOURNAMENT_PLAYERS,
      CoinEconomyCatalog.MAX_TOURNAMENT_PLAYERS,
    )
    val hostFee = CoinEconomyCatalog.calculateTournamentHostFee(safeSize)
    viewModelScope.launch {
      _onlineTournamentState.update {
        it.copy(
          isBusy = true,
          errorMessage = null,
          statusMessage = "Staking $entryFee Entry + $hostFee Host Fee & creating Coin Cup…",
        )
      }
      val cur = stats.value
      val res = onlineTournamentRepository.createTournament(
        title = title,
        bracketSize = safeSize,
        entryFee = entryFee,
        tokensPerPlayer = tokensPerPlayer,
        playerName = cur.profileName,
        avatarId = cur.avatarId,
        podSize = podSize,
        simultaneousMatches = simultaneousMatches,
        rulesTemplate = rulesTemplate,
      )
      res.onSuccess { created ->
        soundEngine.playGoalReach()
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            selectedTourneyId = created.tourneyId,
            statusMessage = "Cup ${created.tourneyId} live! ($entryFee Entry + $hostFee Host Fee staked)",
          )
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Failed to create Coin Cup.",
          )
        }
      }
    }
  }

  fun joinOnlineTournament(tourneyId: String = _onlineTournamentState.value.joinCodeInput) {
    if (_onlineTournamentState.value.isBusy) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineTournamentState.update { it.copy(errorMessage = reason) }
      return
    }
    if (onlineLocalUid == null) {
      _onlineTournamentState.update { it.copy(errorMessage = "Please sign in with Google first.") }
      return
    }
    if (stats.value.isAccountBlocked) {
      _onlineTournamentState.update {
        it.copy(
          errorMessage = "Account restricted: ${stats.value.blockedReason.ifBlank { "Contact support." }}",
        )
      }
      return
    }
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update {
        it.copy(isBusy = true, errorMessage = null, statusMessage = "Staking entry Coins & joining bracket…")
      }
      val cur = stats.value
      val res = onlineTournamentRepository.joinTournament(
        rawCode = tourneyId,
        playerName = cur.profileName,
        avatarId = cur.avatarId,
      )
      res.onSuccess { joined ->
        soundEngine.playGoalReach()
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            selectedTourneyId = joined.tourneyId,
            joinCodeInput = "",
            statusMessage = "Joined ${joined.title}! Staked ${joined.entryFee} Coins.",
          )
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            statusMessage = null,
            errorMessage = err.localizedMessage ?: "Unable to join Coin Cup.",
          )
        }
      }
    }
  }

  fun leaveOrCancelOnlineTournament(tourneyId: String) {
    if (_onlineTournamentState.value.isBusy || onlineLocalUid == null) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update { it.copy(isBusy = true, errorMessage = null, statusMessage = "Processing Coin refund…") }
      val res = onlineTournamentRepository.leaveOrCancelWithRefund(tourneyId)
      res.onSuccess { refunded ->
        soundEngine.playUiTap()
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            selectedTourneyId = null,
            statusMessage = if (refunded > 0) "Refunded +$refunded Coins to your account." else "Cup updated.",
          )
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, statusMessage = null, errorMessage = err.localizedMessage ?: "Could not leave or refund Cup.")
        }
      }
    }
  }

  fun claimCancelledTournamentRefund(tourneyId: String) {
    if (_onlineTournamentState.value.isBusy || onlineLocalUid == null) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineTournamentRepository.claimCancelledRefund(tourneyId)
      res.onSuccess { refunded ->
        if (refunded > 0) soundEngine.playGoalReach()
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            statusMessage = if (refunded > 0) "Refunded +$refunded Coins." else "Refund already processed.",
          )
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Refund claim failed.")
        }
      }
    }
  }

  fun startOnlineTournamentBracket(tourneyId: String) {
    if (_onlineTournamentState.value.isBusy || onlineLocalUid == null) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineTournamentRepository.startBracket(tourneyId)
      res.onSuccess {
        soundEngine.playGoalReach()
        _onlineTournamentState.update {
          it.copy(isBusy = false, statusMessage = "Bracket locked! Play your Round 1 duel.")
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Unable to start bracket.")
        }
      }
    }
  }

  fun playOnlineTournamentMatch(tourney: OnlineTournament, matchId: String) {
    if (_onlineTournamentState.value.isBusy || _onlineState.value.isBusy || onlineLocalUid == null) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update {
        it.copy(
          isBusy = true,
          selectedTourneyId = tourney.tourneyId,
          errorMessage = null,
          statusMessage = "Connecting to bracket duel room…",
        )
      }
      val cur = stats.value
      val res = onlineTournamentRepository.bindOrJoinDuelRoom(
        tourney = tourney,
        matchId = matchId,
        playerName = cur.profileName,
        avatarId = cur.avatarId,
        onlineRepo = onlineRepository,
        tokenStyle = cur.equippedTokenStyle,
      )
      res.onSuccess { room ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, statusMessage = null, selectedTourneyId = tourney.tourneyId)
        }
        enterOnlineRoom(room)
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, statusMessage = null, errorMessage = err.localizedMessage ?: "Could not open duel room.")
        }
      }
    }
  }

  fun syncOnlineTournamentMatch(tourneyId: String, matchId: String) {
    if (_onlineTournamentState.value.isBusy) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineTournamentRepository.syncMatchResultFromRoom(tourneyId, matchId)
      res.onSuccess {
        _onlineTournamentState.update { it.copy(isBusy = false, statusMessage = "Bracket synced.") }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Failed to sync match.")
        }
      }
    }
  }

  fun claimOnlineTournamentPayout(tourneyId: String) {
    if (_onlineTournamentState.value.isBusy || onlineLocalUid == null) return
    soundEngine.playUiTap()
    viewModelScope.launch {
      _onlineTournamentState.update { it.copy(isBusy = true, errorMessage = null) }
      val res = onlineTournamentRepository.claimPayout(tourneyId)
      res.onSuccess { coins ->
        soundEngine.playGoalReach()
        refreshOnlineDailyQuests()
        _onlineTournamentState.update {
          it.copy(
            isBusy = false,
            statusMessage = if (coins > 0) "Claimed +$coins Prize Coins!" else "Prize already claimed.",
          )
        }
      }.onFailure { err ->
        _onlineTournamentState.update {
          it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Unable to claim prize payout.")
        }
      }
    }
  }

  fun returnToOnlineTournamentFromGame() {
    soundEngine.playUiTap()
    val room = _onlineState.value.activeRoom
    cleanupOnlineGameSession()
    _gameState.update { it.copy(isPaused = false) }
    if (room != null && room.isTournamentMatch && room.tournamentId.isNotBlank()) {
      _onlineTournamentState.update {
        it.copy(
          selectedTourneyId = room.tournamentId,
          showCoinTournamentsTab = true,
        )
      }
    } else {
      _onlineTournamentState.update { it.copy(showCoinTournamentsTab = true) }
    }
    _screen.value = AppScreen.ONLINE_LOBBY
    if (onlineLocalUid != null) {
      startObservingOnlinePublicRooms()
      startObservingOnlineTournaments()
    }
  }

  private fun resolveOnlineTournamentLabel(room: OnlineRoom): String? {
    if (!room.isTournamentMatch) return null
    val matchLabel = _onlineTournamentState.value.myTournaments
      .firstOrNull { it.tourneyId == room.tournamentId }
      ?.matches
      ?.firstOrNull { it.matchId == room.tournamentMatchId }
      ?.roundLabel
    return matchLabel ?: "Coin Cup ${room.tournamentMatchId}"
  }

  private fun cleanupOnlineGameSession() {
    turnJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()
    if (_gameState.value.isOnlineMatch || _onlineState.value.activeRoom != null) {
      val room = _onlineState.value.activeRoom
      val role = onlineMatchRole
      val localColor = onlineLocalColor
      val gameOver = _gameState.value.phase == TurnPhase.GAME_OVER
      onlineRoomJob?.cancel()
      onlineRoomJob = null
      onlineEventsJob?.cancel()
      onlineEventsJob = null
      onlineGuestQueueJob?.cancel()
      onlineGuestQueueJob = null
      onlineMatchRole = OnlineRole.NONE
      onlineMemberUidByColor = emptyMap()
      onlineLocalColor = null
      onlineGuestLastSeq = -1
      onlineHostLastSeqBySender.clear()
      onlineGuestActionCounter = 0
      onlineGuestSentActionKey = null
      onlineMatchStartedForRoomCode = null
      _onlineState.update { it.copy(activeRoom = null, isBusy = false, statusMessage = null, errorMessage = null) }
      if (room != null && !gameOver) {
        viewModelScope.launch {
          when {
            onlineRepository.isTrustedBackendConfigured && (role == OnlineRole.HOST || role == OnlineRole.GUEST) -> {
              onlineRepository.forfeitBackendMatch(room.roomCode)
            }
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
      cleanupOnlineGameSession()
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
    val styledConfig = MatchConfigBuilder.applyPrimaryHumanTokenStyle(
      config = config,
      equippedTokenStyle = stats.value.equippedTokenStyle,
    )
    startMatchInternal(config = styledConfig, isBluetooth = false, isOnline = false, localColor = null)
  }

  fun quickStartMatch(mode: QuickPlayMode, preset: QuickRulePreset) {
    when (mode) {
      QuickPlayMode.BOTS, QuickPlayMode.PASS_AND_PLAY -> {
        val cfg = MatchConfigBuilder.buildQuickPlayConfig(
          mode = mode,
          preset = preset,
          profileName = stats.value.profileName,
        ) ?: return
        _setupConfig.value = cfg
        startMatch(cfg)
      }
      QuickPlayMode.ONLINE -> openOnlineLobby(onlineLocalUid)
      QuickPlayMode.BLUETOOTH -> openBluetoothLobby()
    }
  }

  private fun startMatchInternal(
    config: MatchConfig,
    isBluetooth: Boolean,
    isOnline: Boolean = false,
    localColor: PlayerColor?,
    tournamentMatchLabel: String? = null,
    isBluetoothTournament: Boolean = false,
  ) {
    turnJob?.cancel()
    burstJob?.cancel()
    timerJob?.cancel()
    bonusBannerJob?.cancel()

    val isTournament = tournamentMatchLabel != null
    if (!isBluetooth && !isOnline && !isTournament && !isBluetoothTournament) {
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
    val activeRoom = _onlineState.value.activeRoom
    val isQuickOnline = isOnline && (activeRoom?.isQuickMatch == true)
    val isOnlineTournament = isOnline && (activeRoom?.isTournamentMatch == true)
    val isOfflineTournament = isTournament && !isOnline && !isBluetoothTournament
    val initialWinChances = LudoEngine.estimateWinChances(
      players = players,
      tokens = initialTokens,
      rules = config.rules,
      winningColors = emptyList(),
    )

    activeReplayModeLabel = MatchConfigBuilder.buildReplayModeLabel(
      isOnlineTournament = isOnlineTournament,
      isBluetoothTournament = isBluetoothTournament,
      tournamentMatchLabel = tournamentMatchLabel,
      isQuickOnline = isQuickOnline,
      isOnline = isOnline,
      isBluetooth = isBluetooth,
      hasAi = players.any { it.isAi },
      hasHuman = players.any { !it.isAi },
    )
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
      else -> "${firstPlayer.name}'s turn — Tap dice"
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
      isBluetoothTournamentMatch = isBluetoothTournament,
      localBluetoothColor = if (isBluetooth) localColor else null,
      isOnlineMatch = isOnline,
      isQuickOnlineMatch = isQuickOnline,
      localOnlineColor = if (isOnline) localColor else null,
      isTournamentMatch = isOfflineTournament,
      isOnlineTournamentMatch = isOnlineTournament,
      tournamentMatchLabel = tournamentMatchLabel,
      winChancesByColor = initialWinChances,
      winMultiplierClaimed = false,
      offlineComebackUsed = false,
      showOfflineComebackOffer = false,
      matchStartedAtMs = SystemClock.elapsedRealtime(),
      matchDurationSec = 0,
    )
    _screen.value = AppScreen.GAME

    val isBackendDrivenOnline = isOnline && onlineRepository.isTrustedBackendConfigured
    val isHostOrLocal = !isRemote ||
      (isBluetooth && bluetoothMatchRole == BluetoothRole.HOST) ||
      (!isBackendDrivenOnline && isOnline && onlineMatchRole == OnlineRole.HOST)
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
    if (state.isOnlineMatch || state.isTournamentMatch || state.isBluetoothTournamentMatch) return
    if (state.isBluetoothMatch) {
      if (bluetoothMatchRole == BluetoothRole.HOST) {
        startBluetoothMatchAsHost()
      }
      return
    }
    val preservedSpeed = state.isFastSpeed
    startMatch(state.config)
    if (preservedSpeed) {
      _gameState.update { it.copy(isFastSpeed = true) }
    }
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
    if (!state.isLocalTurn || state.phase != TurnPhase.WAITING_FOR_ROLL || state.showOfflineComebackOffer) return
    timerJob?.cancel()
    if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
      val key = "BT_ROLL_${state.turnCount}_${state.currentTurnColor}_${state.diceRollId}"
      if (bluetoothGuestSentActionKey != key) {
        bluetoothGuestSentActionKey = key
        bluetoothManager.sendToHost(BluetoothMessage.ActionRoll)
      }
      return
    }
    if (state.isOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
      val room = _onlineState.value.activeRoom ?: return
      val key = "BE_ROLL_${state.turnCount}_${state.currentTurnColor}_${state.diceRollId}"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        viewModelScope.launch {
          onlineRepository.rollBackendDice(room.roomCode).onFailure { err ->
            onlineGuestSentActionKey = null
            _economyMessage.value = err.localizedMessage ?: "Roll rejected by server."
          }
        }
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
    if (state.isOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
      val room = _onlineState.value.activeRoom ?: return
      soundEngine.playUiTap()
      viewModelScope.launch {
        onlineRepository.selectBackendDie(room.roomCode, index)
      }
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
    if (state.isOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
      val room = _onlineState.value.activeRoom ?: return
      val key = "BE_SKIP_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        soundEngine.playUiTap()
        viewModelScope.launch {
          onlineRepository.skipBackendTurn(room.roomCode).onFailure {
            onlineGuestSentActionKey = null
          }
        }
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
    if (state.isOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
      val room = _onlineState.value.activeRoom ?: return
      val key = "BE_MOVE_${state.turnCount}_${state.currentTurnColor}_${state.remainingDice.size}_$dieIdx"
      if (onlineGuestSentActionKey != key) {
        onlineGuestSentActionKey = key
        val promo = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(state.players, state.currentTurnColor))) {
          pickPromotionIfReachingGoal(state.tokens, state.players, state.currentTurnColor, tokenId, dieVal, state.config.rules)?.name.orEmpty()
        } else {
          ""
        }
        viewModelScope.launch {
          onlineRepository.moveBackendToken(room.roomCode, dieIdx, tokenId, promo).onFailure { err ->
            onlineGuestSentActionKey = null
            _economyMessage.value = err.localizedMessage ?: "Illegal move rejected."
          }
        }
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
      speedDelay(260)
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

    // Decide the exact final result before animating using SecureRandom so online & local dice cannot be predicted
    val finalRolled = fixedDice?.take(diceCount)?.takeIf { it.size == diceCount }
      ?: List(diceCount) { secureRandom.nextInt(6) + 1 }
    val sixCount = finalRolled.count { it == 6 }

    if (fixedDice == null && startState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) {
      bluetoothManager.broadcast(BluetoothMessage.RollResult(mover.color, finalRolled))
    }
    if (fixedDice == null && startState.isOnlineMatch && onlineMatchRole == OnlineRole.HOST && !onlineRepository.isTrustedBackendConfigured) {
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

    // Crisp mid-air tumble (~280ms), then reveal exact finalRolled (~130ms) for zero perceived lag
    val frameDelaysMs = listOf(40L, 45L, 50L, 55L, 90L)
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
      speedDelay(stepDelay)
    }

    waitWhilePaused()
    _gameState.update { it.copy(diceValues = finalRolled) }
    speedDelay(130)

    waitWhilePaused()
    val updatedSixes = _gameState.value.sixesByPlayer.toMutableMap()
    if (sixCount > 0) {
      updatedSixes[mover.color] = (updatedSixes[mover.color] ?: 0) + sixCount
    }

    val nextConsecutiveSixes = if (sixCount > 0) _gameState.value.consecutiveSixes + 1 else 0
    val earnedSixBonus = sixCount > 0 && rules.extraTurnOnSix

    // Land on exact decided face with landing sound & light haptic feedback
    soundEngine.playDiceLand(isSix = sixCount > 0)
    if (mover.isAi && sixCount > 0) {
      maybeTriggerBotReaction(mover.color, BotReactionEvent.ROLLED_SIX)
    }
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
            soundEngine.playPenalty()
            val (bx, by) = BoardGeometry.tokenCenterNormalized(
              color = mover.color,
              tokenId = sentToken.id,
              progress = sentToken.progress,
              layout = sentToken.layout,
              tokensPerPlayer = rules.tokensPerPlayer,
              boardSlot = sentToken.boardSlot,
            )
            triggerCaptureBurst(
              x = bx,
              y = by,
              victimColor = mover.color,
              attackerColor = mover.color,
              capturedCount = 1,
              isCelebration = false,
            )
          }
          val msg = if (sentToken != null) {
            "${mover.name} rolled three 6s — Lead token sent home!"
          } else {
            "${mover.name} rolled three 6s — Turn lost!"
          }
          _gameState.update {
            it.copy(
              tokens = updatedTokens,
              winChancesByColor = LudoEngine.estimateWinChances(
                players = it.players,
                tokens = updatedTokens,
                rules = it.config.rules,
                winningColors = it.winningColors,
              ),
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
      LudoEngine.legalTokenIds(
        tokens = _gameState.value.tokens,
        color = mover.color,
        diceValue = d,
        rules = rules,
        players = _gameState.value.players,
      ).isNotEmpty()
    }

    if (!hasAnyLegal) {
      val rolledText = finalRolled.joinToString(" & ")
      val msg = "${mover.name} rolled $rolledText — No legal moves"
      _gameState.update { it.copy(statusMessage = msg) }
      recordReplaySkipFrame(mover.color, msg)
      speedDelay(420)
      waitWhilePaused()
      if (earnedSixBonus && _gameState.value.tokens[mover.color].orEmpty().any { !it.isFinished }) {
        grantBonusRoll(mover, "${mover.name} rolled a 6! Roll again!")
      } else {
        advanceTurn()
      }
      return
    }

    val curState = _gameState.value
    val isBackendDrivenOnline = curState.isOnlineMatch && onlineRepository.isTrustedBackendConfigured
    val isRemoteGuestClient = isBackendDrivenOnline ||
      (curState.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) ||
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
      speedDelay(250)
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
      val decidedPromotion = pickPromotionIfReachingGoal(state.tokens, state.players, mover.color, tokenId, dieVal, rules)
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
    val decidedPromotion = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(state.players, moverColor))) {
      fixedPromotion ?: pickPromotionIfReachingGoal(state.tokens, state.players, moverColor, tokenId, dieVal, state.config.rules)
    } else {
      null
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
    if (state.isOnlineMatch && onlineMatchRole == OnlineRole.HOST && !onlineRepository.isTrustedBackendConfigured) {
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
      speedDelay(140)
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
      speedDelay(200)
      waitWhilePaused()
      if (state.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.GUEST) {
        val key = "BT_AUTO_${state.turnCount}_${mover.color}_${state.remainingDice.size}_$firstUsableIdx"
        if (bluetoothGuestSentActionKey != key) {
          bluetoothGuestSentActionKey = key
          bluetoothManager.sendToHost(BluetoothMessage.ActionMove(tokenId = legalIds.first(), dieIndex = firstUsableIdx))
        }
      } else if (state.isOnlineMatch && onlineRepository.isTrustedBackendConfigured) {
        val room = _onlineState.value.activeRoom
        val key = "BE_AUTO_${state.turnCount}_${mover.color}_${state.remainingDice.size}_$firstUsableIdx"
        if (room != null && onlineGuestSentActionKey != key) {
          onlineGuestSentActionKey = key
          val promo = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(state.players, mover.color))) {
            pickPromotionIfReachingGoal(state.tokens, state.players, mover.color, legalIds.first(), dieVal, rules)?.name.orEmpty()
          } else {
            ""
          }
          onlineRepository.moveBackendToken(room.roomCode, firstUsableIdx, legalIds.first(), promo)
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

  private fun tokenStyleForPlayer(players: List<PlayerConfig>, color: PlayerColor): String =
    players.firstOrNull { it.color == color }?.tokenStyleId?.ifBlank { "token_classic" } ?: "token_classic"

  private fun pickPromotionIfReachingGoal(
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    moverColor: PlayerColor,
    tokenId: Int,
    diceValue: Int,
    rules: LudoRules,
  ): ChessPromotion? {
    if (!CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(players, moverColor))) return null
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
      speedDelay(230)
    } else {
      for (step in (fromProgress + 1)..toProgress) {
        waitWhilePaused()
        soundEngine.playHop(step - fromProgress - 1)
        setTokensProgress(moverColor, groupIds, step)
        speedDelay(140)
      }
    }

    waitWhilePaused()
    val goalPromotion = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(stateSnapshot.players, moverColor))) {
      fixedPromotion ?: pickPromotionIfReachingGoal(snapshotTokens, stateSnapshot.players, moverColor, tokenId, diceValue, rules)
    } else {
      null
    }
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
      val captureCount = outcome.capturedTokens.size
      updatedCaptures[moverColor] = (updatedCaptures[moverColor] ?: 0) + captureCount
      soundEngine.playCapture(capturedCount = captureCount)
      val (cx, cy) = BoardGeometry.tokenCenterNormalized(
        color = moverColor,
        tokenId = tokenId,
        progress = outcome.toProgress,
        layout = moverToken.layout,
        tokensPerPlayer = rules.tokensPerPlayer,
        boardSlot = moverToken.boardSlot,
      )
      triggerCaptureBurst(
        x = cx,
        y = cy,
        victimColor = outcome.capturedTokens.first().first,
        attackerColor = moverColor,
        capturedCount = captureCount,
        isCelebration = true,
      )
      maybeTriggerBotReaction(moverColor, BotReactionEvent.CAPTURED_OPPONENT)
      outcome.capturedTokens.map { it.first }.distinct().forEach { victimColor ->
        maybeTriggerBotReaction(victimColor, BotReactionEvent.GOT_CAPTURED)
      }
    } else if (outcome.reachedGoal) {
      soundEngine.playGoalReach()
      val (gx, gy) = BoardGeometry.tokenCenterNormalized(
        color = moverColor,
        tokenId = tokenId,
        progress = outcome.toProgress,
        layout = moverToken.layout,
        tokensPerPlayer = rules.tokensPerPlayer,
        boardSlot = moverToken.boardSlot,
      )
      triggerCaptureBurst(
        x = gx,
        y = gy,
        victimColor = moverColor,
        attackerColor = moverColor,
        capturedCount = 1,
        isCelebration = true,
        kind = BurstKind.GOAL,
      )
      maybeTriggerBotReaction(moverColor, BotReactionEvent.REACHED_GOAL)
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
      outcome.winningColors.forEach { winColor ->
        maybeTriggerBotReaction(winColor, BotReactionEvent.WON_MATCH)
      }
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

      val elapsedSec = if (finalState.matchStartedAtMs > 0L) {
        ((SystemClock.elapsedRealtime() - finalState.matchStartedAtMs) / 1000L).toInt().coerceAtLeast(1)
      } else {
        0
      }
      _gameState.update {
        it.copy(
          tokens = finalTokens,
          activeMovingTokens = null,
          phase = TurnPhase.GAME_OVER,
          finishedOrder = updatedFinishedOrder,
          winningColors = outcome.winningColors,
          standings = standings,
          capturesByPlayer = updatedCaptures,
          matchDurationSec = elapsedSec,
          firstOpeningBonusOwner = nextFirstOpeningOwner,
          firstHomeBonusOwner = nextFirstHomeOwner,
          lastMatchRank = localRank,
          lastMatchPlacementCoins = coinBreakdown.placementCoins,
          lastMatchFirstOpeningCoins = coinBreakdown.firstOpeningCoins,
          lastMatchFirstHomeCoins = coinBreakdown.firstHomeCoins,
          lastMatchEarnedCoins = coinBreakdown.totalCoins,
          lastPromotionAnnouncement = promotionNote ?: it.lastPromotionAnnouncement,
          winChancesByColor = LudoEngine.estimateWinChances(
            players = finalState.players,
            tokens = finalTokens,
            rules = rules,
            winningColors = outcome.winningColors,
          ),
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

      if (finalState.isBluetoothTournamentMatch) {
        val btTourney = _bluetoothTournamentState.value
        val activeMatchId = btTourney?.activeMatchId
        if (btTourney != null && activeMatchId != null) {
          val node = btTourney.findMatch(activeMatchId)
          val winnerSeatIndex = finalState.players
            .firstOrNull { it.color == outcome.winningColors.first() }
            ?.seatIndex ?: 0
          val winnerParticipant = if (winnerSeatIndex == 0) node?.playerA else node?.playerB
          if (winnerParticipant != null) {
            _bluetoothTournamentState.value = TournamentEngine.recordMatchWinner(
              state = btTourney,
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
      if (finalState.isOnlineMatch) {
        val room = _onlineState.value.activeRoom
        if (room != null) {
          viewModelScope.launch {
            if (onlineRepository.isTrustedBackendConfigured) {
              // Trusted server settlement already ran on the finishing move; refresh quests & coin breakdown cleanly.
              if (room.isQuickMatch) {
                coinEconomyRepository.claimRandomMatchReward(room.roomCode)
                refreshOnlineDailyQuests()
              }
              if (room.isTournamentMatch && room.tournamentId.isNotBlank() && room.tournamentMatchId.isNotBlank()) {
                onlineTournamentRepository.syncMatchResultFromRoom(room.tournamentId, room.tournamentMatchId)
                refreshOnlineDailyQuests()
              }
            } else {
              _economyMessage.value = "Online match finished. Configure BACKEND_BASE_URL for server-verified Coins and ranked settlement."
            }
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
          winChancesByColor = LudoEngine.estimateWinChances(
            players = it.players,
            tokens = finalTokens,
            rules = rules,
            winningColors = it.winningColors,
          ),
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
      state.copy(
        tokens = updated,
        winChancesByColor = LudoEngine.estimateWinChances(
          players = state.players,
          tokens = updated,
          rules = state.config.rules,
          winningColors = state.winningColors,
        ),
      )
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
    val nextStateSnapshot = _gameState.value
    val isBackendDrivenOnline = nextStateSnapshot.isOnlineMatch && onlineRepository.isTrustedBackendConfigured
    val isHostOrLocal = !nextStateSnapshot.isRemoteMatch ||
      (nextStateSnapshot.isBluetoothMatch && bluetoothMatchRole == BluetoothRole.HOST) ||
      (!isBackendDrivenOnline && nextStateSnapshot.isOnlineMatch && onlineMatchRole == OnlineRole.HOST)
    if (isHostOrLocal) {
      if (nextPlayer?.isAi == true) {
        scheduleAiRoll()
      } else if (!isRemoteTurn(nextColor)) {
        maybeOfferOfflineComebackOnTurn(nextStateSnapshot)
        startHumanTurnTimerIfNeeded()
      }
    }
  }

  private fun maybeOfferOfflineComebackOnTurn(state: LudoGameUiState) {
    if (state.isOnlineMatch || state.isBluetoothMatch || state.isTournamentMatch ||
      state.isOnlineTournamentMatch || state.isBluetoothTournamentMatch
    ) return
    if (state.offlineComebackUsed || state.showOfflineComebackOffer) return
    if (state.turnCount < 6) return
    val mover = state.currentPlayer ?: return
    if (mover.isAi) return
    val bots = state.players.filter { it.isAi }
    if (bots.isEmpty()) return
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.offlineComebackEnabled || !AdMobManager.rewardedReady.value || stats.value.isAdRestrictedAt()) return

    val totalTarget = (state.config.rules.tokensPerPlayer * 57).coerceAtLeast(57)
    val humanScore = state.tokens[mover.color].orEmpty().sumOf { it.progress.coerceAtLeast(0) }
    val bestBotScore = bots.maxOf { bot -> state.tokens[bot.color].orEmpty().sumOf { it.progress.coerceAtLeast(0) } }
    if (bestBotScore - humanScore >= (totalTarget * 0.25f).toInt()) {
      _gameState.update { it.copy(showOfflineComebackOffer = true) }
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
      tokenStyleId = stats.value.equippedTokenStyle.ifBlank { "token_classic" },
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
          tokenStyleId = guest.tokenStyle.ifBlank { "token_classic" },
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
        tokenStyleId = "token_classic",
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
              val promo = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(cur.players, message.moverColor))) {
                message.promotionName?.let { raw ->
                  enumValues<ChessPromotion>().firstOrNull { it.name == raw }
                }
              } else {
                null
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
      val isPawnPlayer = CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(updatedPlayers, color))
      existingList.sortedBy { it.id }.mapIndexed { idx, token ->
        val nextProg = progresses?.getOrNull(idx) ?: token.progress
        val nextPromoName = promos?.getOrNull(idx)
        val nextPromo = if (isPawnPlayer) {
          nextPromoName?.let { raw -> enumValues<ChessPromotion>().firstOrNull { it.name == raw } }
        } else {
          null
        }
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
        winChancesByColor = LudoEngine.estimateWinChances(
          players = updatedPlayers,
          tokens = rebuiltTokens,
          rules = it.config.rules,
          winningColors = snapshot.winningColors,
        ),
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
            tournamentMatchLabel = message.tournamentMatchLabel,
            isBluetoothTournament = !message.tournamentMatchLabel.isNullOrBlank(),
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

  private fun triggerCaptureBurst(
    x: Float,
    y: Float,
    victimColor: PlayerColor,
    attackerColor: PlayerColor = victimColor,
    capturedCount: Int = 1,
    isCelebration: Boolean = true,
    kind: BurstKind = if (isCelebration) BurstKind.CAPTURE else BurstKind.PENALTY,
  ) {
    burstJob?.cancel()
    val burstId = System.currentTimeMillis()
    _gameState.update {
      it.copy(
        captureBurst = CaptureBurstState(
          x = x,
          y = y,
          victimColor = victimColor,
          id = burstId,
          attackerColor = attackerColor,
          capturedCount = capturedCount.coerceAtLeast(1),
          isCelebration = isCelebration,
          kind = kind,
        ),
      )
    }
    burstJob = viewModelScope.launch {
      val holdMs = when (kind) {
        BurstKind.GOAL -> 1120L
        BurstKind.CAPTURE -> 960L
        BurstKind.PENALTY -> 550L
      }
      delay(holdMs)
      _gameState.update {
        if (it.captureBurst?.id == burstId) it.copy(captureBurst = null) else it
      }
    }
  }

  private fun showBoardEmoteBubble(
    id: String,
    playerColor: PlayerColor,
    senderName: String,
    emoji: String,
    label: String,
  ) {
    val seatSlot = _gameState.value.players.indexOfFirst { it.color == playerColor }.coerceAtLeast(0)
    val bubble = BoardEmoteBubble(
      id = id,
      playerColor = playerColor,
      senderName = senderName,
      emoji = emoji,
      label = label,
      boardSlot = seatSlot,
      createdAtMs = System.currentTimeMillis(),
    )
    _gameState.update { state ->
      val filtered = state.activeEmoteBubbles.filterNot { it.playerColor == playerColor || it.id == id }
      state.copy(activeEmoteBubbles = (filtered + bubble).takeLast(4))
    }
    viewModelScope.launch {
      delay(2700L)
      _gameState.update { state ->
        state.copy(activeEmoteBubbles = state.activeEmoteBubbles.filterNot { it.id == id })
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
    roomChatJob?.cancel()
    roomChatJob = null
    onlinePresenceHeartbeatJob?.cancel()
    onlinePresenceHeartbeatJob = null
    onlineTurnCountdownJob?.cancel()
    onlineTurnCountdownJob = null
    lastTimeoutTriggeredSeq = -1
    seenChatEventIds.clear()
    _roomChatEvents.value = emptyList()
  }

  private fun startObservingRoomChat(roomCode: String) {
    roomChatJob?.cancel()
    seenChatEventIds.clear()
    _roomChatEvents.value = emptyList()
    roomChatJob = viewModelScope.launch {
      socialRepository.observeRoomChatEvents(roomCode)
        .catch { err -> if (err is CancellationException) throw err }
        .collect { list ->
          val isFirstBatch = seenChatEventIds.isEmpty()
          val newEvents = list.filter { seenChatEventIds.add(it.id) }
          _roomChatEvents.value = list
          if (!isFirstBatch) {
            newEvents.forEach { ev ->
              showBoardEmoteBubble(
                id = ev.id,
                playerColor = ev.playerColor,
                senderName = ev.senderName,
                emoji = ev.emoji,
                label = ev.label,
              )
            }
            if (newEvents.any { it.senderUid != onlineLocalUid }) {
              soundEngine.playEmotePop()
            }
          }
        }
    }
  }

  private fun startOnlinePresenceHeartbeat(roomCode: String) {
    onlinePresenceHeartbeatJob?.cancel()
    if (!onlineRepository.isTrustedBackendConfigured) return
    onlinePresenceHeartbeatJob = viewModelScope.launch {
      onlineRepository.sendHeartbeat(roomCode)
      while (true) {
        delay(15_000L)
        val g = _gameState.value
        if (!g.isOnlineMatch || g.phase == TurnPhase.GAME_OVER || _screen.value != AppScreen.GAME) {
          break
        }
        if (appInForeground) {
          onlineRepository.sendHeartbeat(roomCode)
        }
      }
    }
  }

  private fun startObservingOnlineTournaments() {
    if (onlineLocalUid == null) return
    onlineOpenTourneysJob?.cancel()
    _onlineTournamentState.update { it.copy(isLoadingOpen = true) }
    onlineOpenTourneysJob = viewModelScope.launch {
      onlineTournamentRepository.observeOpenTournaments()
        .catch { err ->
          if (err is CancellationException) throw err
          _onlineTournamentState.update {
            it.copy(isLoadingOpen = false, errorMessage = err.localizedMessage ?: "Failed to load Coin Cups.")
          }
        }
        .collect { list ->
          _onlineTournamentState.update { it.copy(openTournaments = list, isLoadingOpen = false) }
        }
    }
    onlineMyTourneysJob?.cancel()
    onlineMyTourneysJob = viewModelScope.launch {
      onlineTournamentRepository.observeMyTournaments()
        .catch { err ->
          if (err is CancellationException) throw err
        }
        .collect { mine ->
          _onlineTournamentState.update { it.copy(myTournaments = mine) }
        }
    }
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
    onlineGuestLastSeq = -1
    onlineHostLastSeqBySender.clear()
    onlineGuestActionCounter = 0
    onlineMatchStartedForRoomCode = null
    claimedFinishedRoomCode = null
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

          if (latest.status == "playing" && onlineMatchStartedForRoomCode == latest.roomCode && _gameState.value.isOnlineMatch) {
            val afkSet = latest.afkConvertedUids.toSet()
            _gameState.update { state ->
              val updatedPlayers = state.players.mapIndexed { idx, p ->
                val memberUid = latest.members.getOrNull(idx)?.uid
                if (memberUid != null && memberUid in afkSet && !p.isAi) {
                  p.copy(
                    isAi = true,
                    name = if (p.name.endsWith("(Bot)")) p.name else "${p.name} (Bot)",
                  )
                } else {
                  p
                }
              }
              val remSec = if (latest.turnDeadlineMs > 0L) {
                ((latest.turnDeadlineMs - System.currentTimeMillis()).coerceAtLeast(0L) / 1000L).toInt()
              } else {
                state.turnTimerRemainingSec
              }
              state.copy(
                players = updatedPlayers,
                turnDeadlineMs = latest.turnDeadlineMs,
                missedTurnsByUid = latest.missedTurnsByUid,
                afkConvertedUids = latest.afkConvertedUids,
                turnTimerRemainingSec = if (onlineRepository.isTrustedBackendConfigured && latest.turnDeadlineMs > 0L) remSec else state.turnTimerRemainingSec,
              )
            }
          }

          val uid = onlineLocalUid
          if (latest.isQuickMatch &&
            latest.status == "waiting" &&
            uid != null &&
            latest.hostUid == uid &&
            latest.members.size >= latest.maxPlayers &&
            onlineMatchStartedForRoomCode != latest.roomCode &&
            !_onlineState.value.isBusy
          ) {
            startOnlineMatchAsHost()
            return@collect
          }

          if (latest.status == "finished" &&
            uid != null &&
            latest.hostUid != uid &&
            uid in latest.memberUids &&
            claimedFinishedRoomCode != latest.roomCode
          ) {
            claimedFinishedRoomCode = latest.roomCode
            if (backendApiClient.isConfigured()) {
              pingPresence(PresenceState.ONLINE, "")
            }
            viewModelScope.launch {
              if (latest.isQuickMatch) {
                coinEconomyRepository.claimRandomMatchReward(latest.roomCode)
                refreshOnlineDailyQuests()
              }
              if (latest.isTournamentMatch && latest.tournamentId.isNotBlank() && latest.tournamentMatchId.isNotBlank()) {
                onlineTournamentRepository.syncMatchResultFromRoom(latest.tournamentId, latest.tournamentMatchId)
                refreshOnlineDailyQuests()
              }
            }
          }

          if (latest.status == "playing" && uid != null && onlineMatchStartedForRoomCode != latest.roomCode) {
            if (uid in latest.memberUids) {
              onlineMatchStartedForRoomCode = latest.roomCode
              lastTimeoutTriggeredSeq = -1
              val matchConfig = latest.buildMatchConfig()
              val myIdx = latest.members.indexOfFirst { it.uid == uid }.coerceAtLeast(0)
              val assignedColor = matchConfig.seats.getOrNull(myIdx)?.color ?: PlayerColor.RED
              onlineMatchRole = if (latest.hostUid == uid) OnlineRole.HOST else OnlineRole.GUEST
              onlineLocalColor = assignedColor
              onlineGuestSentActionKey = null
              onlineGuestLastSeq = -1
              onlineHostLastSeqBySender.clear()
              onlineGuestActionCounter = 0
              claimedFinishedRoomCode = null
              processedOnlineEventIds.clear()
              launchOnlineGuestEventLoop()
              startObservingOnlineEvents(latest.roomCode)
              startObservingRoomChat(latest.roomCode)
              startOnlinePresenceHeartbeat(latest.roomCode)
              startOnlineTurnDeadlineMonitor(latest.roomCode)
              if (backendApiClient.isConfigured()) {
                pingPresence(PresenceState.IN_MATCH, latest.roomCode)
              }
              _rejoinableRoom.value = null
              startMatchInternal(
                config = matchConfig,
                isBluetooth = false,
                isOnline = true,
                localColor = assignedColor,
                tournamentMatchLabel = resolveOnlineTournamentLabel(latest),
              )
              _gameState.update {
                it.copy(
                  turnDeadlineMs = latest.turnDeadlineMs,
                  missedTurnsByUid = latest.missedTurnsByUid,
                  afkConvertedUids = latest.afkConvertedUids,
                )
              }
            }
          }
        }
    }
  }

  private fun startOnlineTurnDeadlineMonitor(roomCode: String) {
    onlineTurnCountdownJob?.cancel()
    if (!onlineRepository.isTrustedBackendConfigured) return
    onlineTurnCountdownJob = viewModelScope.launch {
      while (true) {
        delay(1000L)
        val g = _gameState.value
        val room = _onlineState.value.activeRoom
        if (!g.isOnlineMatch || g.phase == TurnPhase.GAME_OVER || room == null || room.status != "playing") {
          break
        }
        val deadlineMs = g.turnDeadlineMs.takeIf { it > 0L } ?: room.turnDeadlineMs
        if (deadlineMs <= 0L) continue
        val nowMs = System.currentTimeMillis()
        val remSec = ((deadlineMs - nowMs).coerceAtLeast(0L) / 1000L).toInt()
        if (g.turnTimerRemainingSec != remSec) {
          _gameState.update { it.copy(turnTimerRemainingSec = remSec) }
        }
        if (nowMs >= deadlineMs + 500L && lastTimeoutTriggeredSeq != room.seq && appInForeground) {
          lastTimeoutTriggeredSeq = room.seq
          onlineRepository.timeoutOnlineTurn(roomCode)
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
        val stateNow = _gameState.value
        val allowServerLoop = onlineRepository.isTrustedBackendConfigured && stateNow.isOnlineMatch
        if (!stateNow.isOnlineMatch || (!allowServerLoop && onlineMatchRole != OnlineRole.GUEST)) continue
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
              val legal = LudoEngine.legalTokenIds(
                tokens = state.tokens,
                color = event.playerColor,
                diceValue = dieVal,
                rules = state.config.rules,
                players = state.players,
              )
              if (event.tokenId in legal) {
                val promo = if (CoinEconomyCatalog.isChessPawnToken(tokenStyleForPlayer(state.players, event.playerColor))) {
                  event.promotionName.takeIf { it.isNotBlank() }?.let { raw ->
                    enumValues<ChessPromotion>().firstOrNull { it.name == raw }
                  }
                } else {
                  null
                }
                turnJob = viewModelScope.launch {
                  executeHumanSingleDieMove(event.playerColor, event.tokenId, event.dieIndex, dieVal, promo)
                }
              }
            }
          }
          "SKIP_RESULT" -> {
            turnJob?.join()
            val state = _gameState.value
            val hasLegal = state.remainingDice.any { d ->
              LudoEngine.legalTokenIds(
                tokens = state.tokens,
                color = event.playerColor,
                diceValue = d,
                rules = state.config.rules,
                players = state.players,
              ).isNotEmpty()
            }
            if (state.currentTurnColor == event.playerColor &&
              (!state.config.rules.mustMoveIfAvailable || !hasLegal)
            ) {
              soundEngine.playUiTap()
              recordReplaySkipFrame(event.playerColor, "${state.currentPlayer?.name ?: event.playerColor.displayName} skipped move")
              turnJob = viewModelScope.launch {
                finishHumanTurnOrBonus()
              }
            }
          }
          "TURN_TIMEOUT_AUTOPLAY" -> {
            _gameState.update {
              it.copy(
                statusMessage = "${event.playerColor.displayName} timed out — auto-played turn.",
              )
            }
          }
          "PLAYER_CONVERTED_TO_BOT" -> {
            _gameState.update { state ->
              val updatedPlayers = state.players.map { p ->
                if (p.color == event.playerColor) {
                  p.copy(
                    isAi = true,
                    name = if (p.name.endsWith("(Bot)")) p.name else "${p.name} (Bot)",
                  )
                } else {
                  p
                }
              }
              state.copy(
                players = updatedPlayers,
                statusMessage = "${event.playerColor.displayName} missed 2 turns — converted to Bot.",
              )
            }
          }
          "PLAYER_LEFT" -> {
            turnJob?.join()
            if (onlineRepository.isTrustedBackendConfigured) {
              val latestRoom = _onlineState.value.activeRoom
              if (latestRoom?.status == "finished") {
                val standings = LudoEngine.computeStandings(
                  players = stateNow.players,
                  tokens = stateNow.tokens,
                  capturesByPlayer = stateNow.capturesByPlayer,
                  finishedOrder = stateNow.finishedOrder,
                  winningColors = latestRoom.winnerUids.mapNotNull { wUid ->
                    val idx = latestRoom.members.indexOfFirst { it.uid == wUid }
                    stateNow.players.getOrNull(idx)?.color
                  },
                  rules = stateNow.config.rules,
                )
                _gameState.update {
                  it.copy(
                    phase = TurnPhase.GAME_OVER,
                    standings = standings,
                    winningColors = standings.firstOrNull()?.let { s -> listOf(s.player.color) } ?: it.winningColors,
                    statusMessage = "Match settled after opponent forfeited.",
                  )
                }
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
          val activeHostUid = _onlineState.value.activeRoom?.hostUid
          val backendMode = onlineRepository.isTrustedBackendConfigured
          for (event in events) {
            if (!processedOnlineEventIds.add(event.id)) continue
            if (backendMode) {
              if (event.kind in setOf(
                  "ROLL_RESULT",
                  "SELECT_DIE_RESULT",
                  "MOVE_RESULT",
                  "SKIP_RESULT",
                  "TURN_TIMEOUT_AUTOPLAY",
                  "PLAYER_CONVERTED_TO_BOT",
                  "PLAYER_LEFT",
                ) &&
                event.seq > onlineGuestLastSeq
              ) {
                onlineGuestLastSeq = event.seq
                onlineGuestResultQueue.trySend(event)
              }
            } else if (onlineMatchRole == OnlineRole.HOST) {
              handleOnlineHostEvent(event)
            } else if (onlineMatchRole == OnlineRole.GUEST) {
              if (event.kind in setOf("ROLL_RESULT", "SELECT_DIE_RESULT", "MOVE_RESULT", "SKIP_RESULT") &&
                (activeHostUid == null || event.senderUid == activeHostUid) &&
                event.seq > onlineGuestLastSeq
              ) {
                onlineGuestLastSeq = event.seq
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
    if (event.kind != "PLAYER_LEFT") {
      if (event.playerColor != expectedColor) return
      val lastSeq = onlineHostLastSeqBySender[event.senderUid] ?: -1
      if (event.seq <= lastSeq) return
      onlineHostLastSeqBySender[event.senderUid] = event.seq
    }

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
          recordReplaySkipFrame(expectedColor, "${state.currentPlayer?.name ?: expectedColor.displayName} skipped move")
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

  fun openAdminConsole() {
    if (!_isBackendAdminVerified.value) {
      _economyMessage.value = "Admin console is restricted to backend-verified operator accounts."
      return
    }
    soundEngine.playUiTap()
    _screen.value = AppScreen.ADMIN_CONSOLE
  }

  fun watchRewardedAdForCoins(activity: Activity?) {
    if (_isWatchingRewardedAd.value) return
    val uid = onlineLocalUid
    if (uid == null) {
      _economyMessage.value = "Sign in with Google first to earn +${AdPlacementConfig.REWARDED_AD_COINS} Coins from video ads."
      return
    }
    val st = stats.value
    if (st.isAdRestrictedAt()) {
      val rem = com.example.ads.AdRestrictionState.formatRemainingDuration(st.adRestrictionState.remainingMillisAt())
      _economyMessage.value = "Video ad rewards are temporarily paused ($rem remaining)."
      return
    }
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.rewardedCoinsEnabled) {
      _economyMessage.value = "Rewarded video ads are currently turned off."
      return
    }
    if (st.rewardedAdsClaimedToday >= AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY) {
      _economyMessage.value = "Daily limit reached (${AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY}/${AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY} video ad rewards claimed today)."
      return
    }
    soundEngine.playUiTap()
    _isWatchingRewardedAd.value = true
    AdMobManager.showLoadedRewardedAd(
      activity = activity,
      adUnitId = cfg.rewardedAdUnitId,
      userId = uid,
      purpose = "daily_coins",
      isAdRestricted = st.isAdRestrictedAt(),
      onRewardEarned = {
        viewModelScope.launch {
          val res = coinEconomyRepository.awaitVerifiedRewardedAdCredit(purpose = "daily_coins")
          _isWatchingRewardedAd.value = false
          res.onSuccess { outcome ->
            soundEngine.playWinFanfare()
            _economyMessage.value = "+${outcome.coinsAwarded} SSV Coins verified! (${outcome.claimsUsedToday}/${outcome.maxClaimsPerDay} today)"
            refreshOnlineDailyQuests()
          }.onFailure { err ->
            _economyMessage.value = err.localizedMessage ?: "Waiting for AdMob server verification."
          }
        }
      },
      onUnavailable = { msg ->
        _isWatchingRewardedAd.value = false
        _economyMessage.value = msg
      },
    )
  }

  fun watchWinMultiplierAd(activity: Activity?) {
    if (_isWatchingRewardedAd.value) return
    val game = _gameState.value
    if (!game.isQuickOnlineMatch || game.lastMatchRank != 1 || game.lastMatchEarnedCoins <= 0 || game.winMultiplierClaimed) return
    val uid = onlineLocalUid ?: return
    val roomCode = _onlineState.value.activeRoom?.roomCode.orEmpty()
    val st = stats.value
    if (st.isAdRestrictedAt()) {
      _economyMessage.value = "Ad rewards are temporarily paused for your account."
      return
    }
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.winMultiplierPopupEnabled) return

    soundEngine.playUiTap()
    _isWatchingRewardedAd.value = true
    val mult = AdPlacementConfig.normalizeMultiplier(cfg.winRewardMultiplier)
    AdMobManager.showLoadedRewardedAd(
      activity = activity,
      adUnitId = cfg.rewardedAdUnitId,
      userId = uid,
      purpose = "win_multiplier",
      roomCode = roomCode,
      multiplier = mult,
      isAdRestricted = st.isAdRestrictedAt(),
      onRewardEarned = {
        viewModelScope.launch {
          val res = coinEconomyRepository.awaitVerifiedRewardedAdCredit(
            purpose = "win_multiplier",
            roomCode = roomCode,
          )
          _isWatchingRewardedAd.value = false
          res.onSuccess { outcome ->
            soundEngine.playWinFanfare()
            _gameState.update { it.copy(winMultiplierClaimed = true) }
            _economyMessage.value = "+${outcome.coinsAwarded} Bonus Coins verified (${if (mult == 1.5) "1.5×" else "2×"} Win Reward)!"
          }.onFailure { err ->
            _economyMessage.value = err.localizedMessage ?: "Ad bonus could not be verified yet."
          }
        }
      },
      onUnavailable = { msg ->
        _isWatchingRewardedAd.value = false
        _economyMessage.value = msg
      },
    )
  }

  fun dismissOfflineComebackOffer() {
    _gameState.update { it.copy(showOfflineComebackOffer = false) }
    startHumanTurnTimerIfNeeded()
  }

  fun watchOfflineComebackAd(activity: Activity?) {
    if (_isWatchingRewardedAd.value) return
    val game = _gameState.value
    if (game.isOnlineMatch || game.isBluetoothMatch || game.isTournamentMatch ||
      game.isOnlineTournamentMatch || game.isBluetoothTournamentMatch || game.offlineComebackUsed
    ) {
      _gameState.update { it.copy(showOfflineComebackOffer = false) }
      return
    }
    val st = stats.value
    if (st.isAdRestrictedAt()) {
      _gameState.update { it.copy(showOfflineComebackOffer = false) }
      _economyMessage.value = "Ad rewards are temporarily paused."
      return
    }
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.offlineComebackEnabled) return

    soundEngine.playUiTap()
    _isWatchingRewardedAd.value = true
    AdMobManager.showLoadedRewardedAd(
      activity = activity,
      adUnitId = cfg.rewardedAdUnitId,
      userId = onlineLocalUid.orEmpty(),
      purpose = "offline_comeback",
      isAdRestricted = st.isAdRestrictedAt(),
      onRewardEarned = {
        _isWatchingRewardedAd.value = false
        soundEngine.playWinFanfare()
        _gameState.update {
          it.copy(
            offlineComebackUsed = true,
            showOfflineComebackOffer = false,
            earnedBonusThisRoll = true,
            statusMessage = "Comeback Bonus Roll active! Tap to roll with a free extra turn!",
          )
        }
        startHumanTurnTimerIfNeeded()
      },
      onUnavailable = { msg ->
        _isWatchingRewardedAd.value = false
        _gameState.update { it.copy(showOfflineComebackOffer = false) }
        _economyMessage.value = msg
      },
    )
  }

  fun maybeShowPostMatchInterstitial(activity: Activity?) {
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.postMatchInterstitialEnabled) return
    val st = stats.value
    val isOnlineActive = _gameState.value.isOnlineMatch && _gameState.value.phase != TurnPhase.GAME_OVER
    AdMobManager.showInterstitialIfReady(
      activity = activity,
      adUnitId = cfg.interstitialAdUnitId,
      isOnlineMatchActive = isOnlineActive,
      isAdRestricted = st.isAdRestrictedAt(),
    )
  }

  fun maybeShowBackNavigationInterstitial(activity: Activity?) {
    val cfg = adConfig.value
    if (!cfg.adsEnabled || !cfg.backNavInterstitialEnabled) return
    val st = stats.value
    val isOnlineActive = _screen.value == AppScreen.GAME &&
      _gameState.value.isOnlineMatch &&
      _gameState.value.phase != TurnPhase.GAME_OVER
    AdMobManager.showBackNavigationInterstitialIfReady(
      activity = activity,
      adUnitId = cfg.interstitialAdUnitId,
      isOnlineMatchActive = isOnlineActive,
      isAdRestricted = st.isAdRestrictedAt(),
    )
  }

  fun closeAdminConsole() {
    soundEngine.playUiTap()
    _hubTab.value = HubTab.PROFILE
    _screen.value = AppScreen.PLAY_HUB
  }

  fun submitPlayerReport(
    reportedUid: String,
    reportedName: String,
    reason: ReportReason,
    details: String,
    sourceContext: String = "leaderboard",
    onResult: (Result<String>) -> Unit = {},
  ) {
    soundEngine.playUiTap()
    viewModelScope.launch {
      val result = moderationRepository.submitPlayerReport(
        reportedUid = reportedUid,
        reportedName = reportedName,
        reporterName = stats.value.profileName,
        reason = reason,
        details = details,
        sourceContext = sourceContext,
      )
      result.onSuccess {
        _economyMessage.value = "Report submitted for $reportedName. Thank you for keeping Ludo Royale fair."
      }
      onResult(result)
    }
  }

  fun eraseAccountDataAndSignOut(
    context: Context,
    credentialManager: CredentialManager,
    onResult: (Result<Boolean>) -> Unit = {},
  ) {
    soundEngine.playUiTap()
    viewModelScope.launch {
      isErasingAccount = true
      try {
        val uid = onlineLocalUid
        if (uid != null) {
          // Verify fresh Google authentication BEFORE deleting cloud/local records.
          val freshRes = ensureFreshAuthForAccountDeletion(context, credentialManager)
          if (freshRes.isFailure) {
            val err = freshRes.exceptionOrNull()
              ?: IllegalStateException("Please re-authenticate with Google to confirm account deletion.")
            onResult(Result.failure(err))
            return@launch
          }
        }

        playtimeHeartbeatJob?.cancel()
        playtimeHeartbeatJob = null
        cloudProfileJob?.cancel()
        cloudProfileJob = null
        ownLeaderboardJob?.cancel()
        ownLeaderboardJob = null
        topLeaderboardJob?.cancel()
        topLeaderboardJob = null
        onlineOpenTourneysJob?.cancel()
        onlineOpenTourneysJob = null
        onlineMyTourneysJob?.cancel()
        onlineMyTourneysJob = null
        stopAllOnlineObservers()
        _cloudProfile.value = null
        _ownLeaderboardEntry.value = null
        _onlineDailyQuests.value = null
        _topLeaderboardEntries.value = emptyList()
        _onlineTournamentState.value = OnlineTournamentUiState()
        _onlineState.value = OnlineUiState()

        if (uid != null) {
          cloudHydratedUids.remove(uid)
          val eraseRes = userProfileRepository.eraseCloudAccountData(uid)
          if (eraseRes.isFailure) {
            val err = eraseRes.exceptionOrNull() ?: IllegalStateException("Failed to erase cloud account data.")
            onResult(Result.failure(err))
            return@launch
          }
        }

        statsRepository.clearAllForAccountDeletion()
        val authRes = deleteFirebaseAuthAccountAndClearCredentials(credentialManager, context)
        onlineLocalUid = null
        activeObservedUid = null
        syncedCountryForUid = null
        _hubTab.value = HubTab.PLAY
        _screen.value = AppScreen.PLAY_HUB
        _economyMessage.value = if (authRes.isSuccess) {
          "Your account data has been permanently deleted."
        } else {
          "Cloud profile & leaderboard deleted, and signed out on this device."
        }
        onResult(Result.success(true))
      } finally {
        isErasingAccount = false
      }
    }
  }

  fun rejoinActiveOnlineRoom(room: OnlineRoom) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _onlineState.update { it.copy(errorMessage = reason) }
      return
    }
    soundEngine.playUiTap()
    _rejoinableRoom.value = null
    enterOnlineRoom(room)
  }

  fun sendOnlineQuickChat(presetId: String) {
    val preset = QuickChatCatalog.PRESETS.firstOrNull { it.id == presetId } ?: return
    val state = _gameState.value
    val senderColor = state.localSeatColor ?: state.currentTurnColor
    val senderName = state.players.firstOrNull { it.color == senderColor }?.name ?: "You"
    val bubbleId = "local_${presetId}_${System.currentTimeMillis()}"
    val roomCode = _onlineState.value.activeRoom?.roomCode

    // Pop an instant board emote bubble in every match mode (bots, pass & play, BT, online).
    showBoardEmoteBubble(
      id = bubbleId,
      playerColor = senderColor,
      senderName = senderName,
      emoji = preset.emoji,
      label = preset.label,
    )
    soundEngine.playEmotePop()

    if (state.isOnlineMatch && !roomCode.isNullOrBlank()) {
      viewModelScope.launch {
        socialRepository.sendQuickChat(roomCode, presetId).onFailure { err ->
          _economyMessage.value = err.localizedMessage ?: "Wait a moment before sending another message."
        }
      }
    }
  }

  fun claimOnlineDisconnectForfeit(targetUid: String) {
    val roomCode = _onlineState.value.activeRoom?.roomCode ?: return
    viewModelScope.launch {
      onlineRepository.claimDisconnectForfeit(roomCode, targetUid).onFailure { err ->
        _economyMessage.value = err.localizedMessage ?: "Opponent still has reconnect grace remaining."
      }
    }
  }

  fun requestQuickRematch() {
    val roomCode = _onlineState.value.activeRoom?.roomCode ?: return
    if (_isRematchLoading.value) return
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _economyMessage.value = reason
      return
    }
    soundEngine.playUiTap()
    _isRematchLoading.value = true
    viewModelScope.launch {
      val st = stats.value
      val res = onlineRepository.createOrJoinRematch(
        roomCode = roomCode,
        playerName = st.profileName,
        avatarId = st.avatarId,
        tokenStyle = st.equippedTokenStyle,
      )
      res.onSuccess { rematchCode ->
        soundEngine.playRematchReady()
        stopAllOnlineObservers()
        onlineMatchStartedForRoomCode = null
        onlineMatchRole = OnlineRole.NONE
        onlineLocalColor = null
        _gameState.update { it.copy(isPaused = false) }
        _screen.value = AppScreen.ONLINE_LOBBY
        _onlineState.update { it.copy(activeRoom = null, isBusy = true, statusMessage = "Joining rematch $rematchCode…") }
        val joined = onlineRepository.joinRoom(
          rawCode = rematchCode,
          playerName = st.profileName,
          avatarId = st.avatarId,
          tokenStyle = st.equippedTokenStyle,
        )
        _isRematchLoading.value = false
        joined.onSuccess { rematchRoom ->
          enterOnlineRoom(rematchRoom)
        }.onFailure { err ->
          _onlineState.update { it.copy(isBusy = false, errorMessage = err.localizedMessage ?: "Could not open rematch room.") }
        }
      }.onFailure { err ->
        _isRematchLoading.value = false
        _economyMessage.value = err.localizedMessage ?: "Rematch unavailable."
      }
    }
  }

  fun markInboxItemRead(item: InboxNotificationItem) {
    val uid = onlineLocalUid ?: return
    viewModelScope.launch {
      liveOpsRepository.markNotificationRead(uid, item)
    }
  }

  fun dismissSeasonRecapDialog() {
    soundEngine.playUiTap()
    _seasonRecap.value?.seasonKey?.let { key ->
      liveOpsRepository.markSeasonRecapSeen(key)
    }
    _showSeasonRecapDialog.value = false
  }

  fun searchPlayersForFriends(query: String) {
    val uid = onlineLocalUid
    val friendUids = _friends.value.map { it.uid }.toSet()
    val pendingUids = _friendRequests.value
      .filter { it.status == "pending" }
      .flatMap { listOf(it.fromUid, it.toUid) }
      .filter { it != uid }
      .toSet()
    _playerSearchBusy.value = true
    viewModelScope.launch {
      socialRepository.searchPlayers(
        query = query,
        excludeUid = uid,
        friendUids = friendUids,
        pendingUids = pendingUids,
      ).onSuccess { list ->
        _playerSearchResults.value = list
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Unable to search players right now."
      }
      _playerSearchBusy.value = false
    }
  }

  fun clearPlayerSearchResults() {
    _playerSearchResults.value = emptyList()
  }

  fun sendFriendRequest(targetUid: String) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _socialStatusMessage.value = reason
      return
    }
    _socialBusy.value = true
    _socialStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.sendFriendRequest(targetUid).onSuccess {
        _socialStatusMessage.value = "Friend request sent!"
        _playerSearchResults.update { list ->
          list.map { if (it.uid == targetUid) it.copy(isPending = true) else it }
        }
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Failed to send friend request."
      }
      _socialBusy.value = false
    }
  }

  fun respondFriendRequest(requestId: String, accept: Boolean) {
    _socialBusy.value = true
    _socialStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.respondFriendRequest(requestId, accept).onSuccess {
        _socialStatusMessage.value = if (accept) "Friend added!" else "Request declined."
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Failed to respond to request."
      }
      _socialBusy.value = false
    }
  }

  fun removeFriend(friendUid: String) {
    _socialBusy.value = true
    _socialStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.removeFriend(friendUid).onSuccess {
        _socialStatusMessage.value = "Friend removed."
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Failed to remove friend."
      }
      _socialBusy.value = false
    }
  }

  fun sendRoomInvite(targetUid: String, roomCode: String) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _socialStatusMessage.value = reason
      return
    }
    _socialBusy.value = true
    _socialStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.sendRoomInvite(targetUid, roomCode).onSuccess {
        _socialStatusMessage.value = "Room invite sent for $roomCode!"
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Failed to send room invite."
      }
      _socialBusy.value = false
    }
  }

  fun challengePlayer(targetUid: String, targetName: String) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _socialStatusMessage.value = reason
      _clubsStatusMessage.value = reason
      return
    }
    val waitingRoom = _onlineState.value.activeRoom?.takeIf {
      it.status == "waiting" && !it.isQuickMatch && !it.isTournamentMatch
    }
    if (waitingRoom != null) {
      sendRoomInvite(targetUid, waitingRoom.roomCode)
      _clubsStatusMessage.value = "Sent challenge to $targetName for room ${waitingRoom.roomCode}!"
    } else {
      val hint = "Create a private room to send your challenge to $targetName!"
      _socialStatusMessage.value = hint
      _clubsStatusMessage.value = hint
      _onlineState.update { it.copy(statusMessage = hint, errorMessage = null) }
      openOnlineLobby(onlineLocalUid)
    }
  }

  fun respondRoomInvite(invite: RoomInviteRecord, accept: Boolean) {
    if (accept) {
      checkOnlineLockdownBlockMessage()?.let { reason ->
        _socialStatusMessage.value = reason
        _onlineState.update { it.copy(errorMessage = reason) }
        return
      }
    }
    _socialBusy.value = true
    _socialStatusMessage.value = null
    viewModelScope.launch {
      val st = stats.value
      val res = socialRepository.respondRoomInvite(
        inviteId = invite.id,
        accept = accept,
        playerName = st.profileName,
        avatarId = st.avatarId,
        tokenStyle = st.equippedTokenStyle,
      )
      _socialBusy.value = false
      res.onSuccess { joinedCode ->
        if (accept && joinedCode.isNotBlank()) {
          _screen.value = AppScreen.ONLINE_LOBBY
          val roomRes = onlineRepository.joinRoom(
            rawCode = joinedCode,
            playerName = st.profileName,
            avatarId = st.avatarId,
            tokenStyle = st.equippedTokenStyle,
          )
          roomRes.onSuccess { enterOnlineRoom(it) }
            .onFailure { err -> _onlineState.update { it.copy(errorMessage = err.localizedMessage ?: "Could not open room.") } }
        } else {
          _socialStatusMessage.value = "Room invite declined."
        }
      }.onFailure { err ->
        _socialStatusMessage.value = err.localizedMessage ?: "Unable to respond to room invite."
      }
    }
  }

  fun pingPresence(status: PresenceState, currentRoomCode: String = "") {
    if (onlineLocalUid == null || !backendApiClient.isConfigured()) return
    viewModelScope.launch {
      socialRepository.updatePresence(status, currentRoomCode)
    }
  }

  fun refreshFriendsPresence() {
    if (onlineLocalUid == null || !backendApiClient.isConfigured()) return
    viewModelScope.launch {
      socialRepository.fetchFriendsPresence().onSuccess { enriched ->
        if (enriched.isNotEmpty() || _friends.value.isEmpty()) {
          _friends.value = enriched
        }
      }
    }
  }

  fun refreshClubs(query: String = "") {
    if (onlineLocalUid == null) {
      _clubsStatusMessage.value = "Sign in with Google to view and join clubs."
      return
    }
    _clubsBusy.value = true
    _clubsStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.listClubs(query).onSuccess { snap ->
        _clubsSnapshot.value = snap
      }.onFailure { err ->
        _clubsStatusMessage.value = err.localizedMessage ?: "Failed to load clubs."
      }
      _clubsBusy.value = false
    }
  }

  fun createClub(name: String, tag: String, description: String, minTrophies: Int) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _clubsStatusMessage.value = reason
      return
    }
    _clubsBusy.value = true
    _clubsStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.createClub(
        name = name.trim(),
        tag = tag.trim().uppercase(),
        description = description.trim(),
        minTrophies = minTrophies.coerceAtLeast(0),
      ).onSuccess { club ->
        _clubsStatusMessage.value = "Club ${club.name} created!"
        socialRepository.listClubs("").onSuccess { _clubsSnapshot.value = it }
      }.onFailure { err ->
        _clubsStatusMessage.value = err.localizedMessage ?: "Could not create club."
      }
      _clubsBusy.value = false
    }
  }

  fun joinClub(clubId: String) {
    checkOnlineLockdownBlockMessage()?.let { reason ->
      _clubsStatusMessage.value = reason
      return
    }
    _clubsBusy.value = true
    _clubsStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.joinClub(clubId).onSuccess { club ->
        _clubsStatusMessage.value = "Joined ${club.name}!"
        socialRepository.listClubs("").onSuccess { _clubsSnapshot.value = it }
      }.onFailure { err ->
        _clubsStatusMessage.value = err.localizedMessage ?: "Could not join club."
      }
      _clubsBusy.value = false
    }
  }

  fun leaveClub() {
    _clubsBusy.value = true
    _clubsStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.leaveClub().onSuccess {
        _clubsStatusMessage.value = "You left the club."
        socialRepository.listClubs("").onSuccess { _clubsSnapshot.value = it }
      }.onFailure { err ->
        _clubsStatusMessage.value = err.localizedMessage ?: "Could not leave club."
      }
      _clubsBusy.value = false
    }
  }

  fun sendClubMessage(clubId: String, text: String) {
    val clean = text.trim()
    if (clean.isEmpty()) return
    _clubsBusy.value = true
    _clubsStatusMessage.value = null
    viewModelScope.launch {
      socialRepository.sendClubMessage(clubId, clean).onSuccess { msg ->
        _clubsSnapshot.update { snap ->
          snap.copy(myClubMessages = snap.myClubMessages + msg)
        }
      }.onFailure { err ->
        _clubsStatusMessage.value = err.localizedMessage ?: "Could not send message."
      }
      _clubsBusy.value = false
    }
  }
}

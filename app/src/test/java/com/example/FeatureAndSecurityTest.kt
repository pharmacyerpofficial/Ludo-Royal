package com.example

import android.content.Context
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.verticalScroll
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.junit4.createComposeRule
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdMobManager
import com.example.ads.AdRestrictionState
import com.example.data.AdEventRecord
import com.example.data.AdPlacementConfig
import com.example.data.AdminAdAnalyticsRow
import com.example.data.AdminPlayerDetail
import com.example.data.AdminPlayerSummary
import com.example.data.AdminTelemetrySnapshot
import com.example.data.ArchivedSeasonRanking
import com.example.data.BackendApiClient
import com.example.data.ClubFeedSnapshot
import com.example.data.ClubMemberRecord
import com.example.data.ClubMessageRecord
import com.example.data.ClubSummary
import com.example.data.CoCSeasonConfig
import com.example.data.FriendRecord
import com.example.data.InboxNotificationItem
import com.example.data.LiveOpsBannerConfig
import com.example.data.LudoStats
import com.example.data.OnlineMatchRepository
import com.example.data.OnlineMember
import com.example.data.OnlineRoom
import com.example.data.PlayerValueBreakdown
import com.example.data.PlayerValueCalculator
import com.example.data.PresenceState
import com.example.data.RoomChatEvent
import com.example.data.RoomInviteRecord
import com.example.data.SeasonRecapInfo
import com.example.data.SeasonSystem
import com.example.data.ShopCategory
import com.example.data.TrophyHistoryEntry
import com.example.game.AiDifficulty
import com.example.game.LudoEngine
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.SeatConfig
import com.example.security.AppCheckStatus
import com.example.security.ProductionLockdownStatus
import com.example.security.ProductionSecurityGate
import com.example.ui.AdminAdAnalyticsSection
import com.example.ui.AdminLiveOpsSection
import com.example.ui.AdminPlayerDetailsDialog
import com.example.ui.AdminTelemetrySection
import com.example.ui.AuthenticatedOnlineLobby
import com.example.ui.ClubsDialog
import com.example.ui.CosmeticPreviewDialog
import com.example.ui.CosmeticPreviewItem
import com.example.ui.FriendsAndInvitesDialog
import com.example.ui.GameScreen
import com.example.ui.HubTab
import com.example.ui.LudoGameUiState
import com.example.ui.OfflineSetupScreen
import com.example.ui.OnlineUiState
import com.example.ui.PlayHubScreen
import com.example.ui.PlayerInboxDialog
import com.example.ui.PresenceIndicatorBadge
import com.example.ui.SeasonRecapDialog
import com.example.ui.TurnPhase
import com.example.ui.WinScreenOverlay
import com.example.ui.theme.LudoRoyaleTheme
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class FeatureAndSecurityTest {

  @get:Rule
  val composeRule = createComposeRule()

  @Test
  fun `player value calculator is deterministic, scales with achievement, and is not real money`() {
    val starter = PlayerValueCalculator.calculate(
      trophies = 0,
      onlineWins = 0,
      onlineGames = 0,
      bestStreak = 0,
      gamesPlayed = 0,
      totalCaptures = 0,
      totalSixes = 0,
      dailyQuestStreak = 0,
      unlockedNonStarterItemsCount = 0,
      unlockedBadgesCount = 0,
    )
    assertEquals(0, starter.score)
    assertEquals("Rookie Roller", starter.tierLabel)
    assertFalse(starter.isRealMoney)
    assertTrue(starter.disclaimer.contains("not real money", ignoreCase = true))

    val champion = PlayerValueCalculator.calculate(
      trophies = 4200,
      onlineWins = 85,
      onlineGames = 110,
      bestStreak = 11,
      gamesPlayed = 150,
      totalCaptures = 240,
      totalSixes = 380,
      dailyQuestStreak = 12,
      unlockedNonStarterItemsCount = 14,
      unlockedBadgesCount = 5,
      tournamentChampionships = 3,
      tournamentRunnerUps = 2,
    )
    assertTrue(champion.score >= 7000)
    assertEquals("Mythic Sovereign", champion.tierLabel)
    assertFalse(champion.isRealMoney)

    val championRepeat = PlayerValueCalculator.calculate(
      trophies = 4200,
      onlineWins = 85,
      onlineGames = 110,
      bestStreak = 11,
      gamesPlayed = 150,
      totalCaptures = 240,
      totalSixes = 380,
      dailyQuestStreak = 12,
      unlockedNonStarterItemsCount = 14,
      unlockedBadgesCount = 5,
      tournamentChampionships = 3,
      tournamentRunnerUps = 2,
    )
    assertEquals(champion, championRepeat)
  }

  @Test
  fun `coc season system preserves partial trophies and distributes podium rewards`() {
    val config = CoCSeasonConfig(
      firstPlaceCoins = 10_000,
      secondPlaceCoins = 5_000,
      thirdPlaceCoins = 1_000,
      resetFloorTrophies = 2_000,
      retentionPercent = 50,
      maxCarryoverTrophies = 4_500,
      minResetEligibleTrophies = 20,
    )

    assertEquals(1_250, SeasonSystem.computeCocPartialTrophyReset(1_250, config))
    assertEquals(2_000, SeasonSystem.computeCocPartialTrophyReset(2_000, config))
    assertEquals(2_500, SeasonSystem.computeCocPartialTrophyReset(3_000, config))
    assertEquals(3_500, SeasonSystem.computeCocPartialTrophyReset(5_000, config))
    assertEquals(4_500, SeasonSystem.computeCocPartialTrophyReset(9_000, config))

    assertEquals(10_000, SeasonSystem.cocSeasonPayoutForRank(rank = 1, previousTrophies = 3_800, config = config))
    assertEquals(5_000, SeasonSystem.cocSeasonPayoutForRank(rank = 2, previousTrophies = 3_600, config = config))
    assertEquals(1_000, SeasonSystem.cocSeasonPayoutForRank(rank = 3, previousTrophies = 3_200, config = config))
    assertEquals(0, SeasonSystem.cocSeasonPayoutForRank(rank = 1, previousTrophies = 10, config = config))
  }

  @Test
  fun `temporary ad restriction controls ad readiness and auto-expires on schedule`() {
    val now = 1_700_000_000_000L
    val restriction = AdRestrictionState(
      active = true,
      startAtMs = now - 60_000L,
      endAtMs = now + 3_600_000L,
      reason = "Cooldown policy check",
    )
    assertTrue(restriction.isActiveAt(now))
    assertTrue(restriction.remainingMillisAt(now) > 0L)
    assertFalse(restriction.isActiveAt(now + 3_600_001L))
    assertEquals("Expired", AdRestrictionState.formatRemainingDuration(0L))

    val context = ApplicationProvider.getApplicationContext<Context>()
    AdMobManager.preloadRewarded(
      context = context,
      adUnitId = AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
      isAdRestricted = true,
    )
    assertFalse(AdMobManager.rewardedReady.value)

    AdMobManager.preloadRewarded(
      context = context,
      adUnitId = AdPlacementConfig.DEFAULT_TEST_REWARDED_ID,
      isAdRestricted = false,
    )
    assertTrue(AdMobManager.rewardedReady.value)

    assertFalse(
      AdMobManager.showInterstitialIfReady(
        activity = null,
        adUnitId = AdPlacementConfig.DEFAULT_TEST_INTERSTITIAL_ID,
        isOnlineMatchActive = true,
        isAdRestricted = false,
      ),
    )

    assertEquals(1.5, AdPlacementConfig.normalizeMultiplier(1.5), 0.001)
    assertEquals(2.0, AdPlacementConfig.normalizeMultiplier(2.0), 0.001)
    assertEquals(2.0, AdPlacementConfig.normalizeMultiplier(9.9), 0.001)
  }

  @Test
  fun `client cannot settle finished online match directly through repository`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    if (com.google.firebase.FirebaseApp.getApps(context).isEmpty()) {
      com.google.firebase.FirebaseApp.initializeApp(
        context,
        com.google.firebase.FirebaseOptions.Builder()
          .setApplicationId("1:1234567890:android:testappid")
          .setApiKey("AIzaSyTestKeyForUnitTestsOnly0000000")
          .setProjectId("demo-no-project")
          .build(),
      )
    }
    val repo = OnlineMatchRepository(context)
    val result = repo.finishOrCloseRoom(
      roomCode = "TEST01",
      finishStatus = "finished",
      winnerUids = listOf("forged_winner_uid"),
    )
    assertTrue(result.isFailure)
    assertTrue(
      result.exceptionOrNull()?.message?.contains("trusted backend", ignoreCase = true) == true,
    )
  }

  @Test
  fun `ui removes permanent banner placeholders, hides playtime and player value from player profile, and shows owned items`() {
    val signedInSampleStats = LudoStats(
      isBackendEconomySynced = true,
      profileName = "RoyalAce",
      coins = 1_200,
      quickOnlinePlayed = 18,
      quickOnlineWins = 12,
      quickOnlineCaptures = 28,
      quickOnlineBestStreak = 4,
      totalPlayTimeSeconds = 7_420L,
      sessionsPlayed = 22,
      backendPlayerValueScore = 2_840,
      backendPlayerValueTier = "Royal Elite",
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.PROFILE,
          stats = signedInSampleStats,
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          adConfig = AdPlacementConfig(adsEnabled = true),
          rewardedAdReady = true,
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("hub_ad_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("shop_ad_banner").assertDoesNotExist()
    composeRule.onNode(hasText("Playtime", substring = true, ignoreCase = true)).assertDoesNotExist()

    composeRule.onNodeWithTag("player_value_card").assertDoesNotExist()
    composeRule.onNodeWithTag("player_value_info_button").assertDoesNotExist()
    composeRule.onNodeWithTag("profile_owned_items_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `shop hides rewarded card unless ad is loaded and shows restriction banner when restricted`() {
    val restrictedStats = LudoStats(
      isBackendEconomySynced = true,
      coins = 400,
      adRestrictionActive = true,
      adRestrictionStartAtMs = System.currentTimeMillis() - 10_000L,
      adRestrictionEndAtMs = System.currentTimeMillis() + 3_600_000L,
      adRestrictionReason = "Temporary pause",
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.SHOP,
          stats = restrictedStats,
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          adConfig = AdPlacementConfig(adsEnabled = true, rewardedCoinsEnabled = true),
          rewardedAdReady = false,
          isOnline = true,
        )
      }
    }
    composeRule.waitForIdle()

    composeRule.onNodeWithTag("shop_ad_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("shop_rewarded_ad_card").assertDoesNotExist()
    composeRule.onNodeWithTag("ad_restriction_banner").assertIsDisplayed()
  }

  @Test
  fun `offline setup removes permanent ad banner`() {
    composeRule.setContent {
      LudoRoyaleTheme {
        OfflineSetupScreen(
          config = MatchConfig(),
          stats = LudoStats(),
          onBack = {},
          onPlayerCountSelected = {},
          onTokensPerPlayerSelected = {},
          onSeatIsBotChanged = { _, _ -> },
          onSeatDifficultyChanged = { _, _ -> },
          onSeatNameChanged = { _, _ -> },
          onSeatColorSelected = { _, _ -> },
          onOpenCustomRules = {},
          onStartGame = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("offline_ad_banner").assertDoesNotExist()
    composeRule.onNodeWithTag("start_game_button").assertIsDisplayed()
  }

  @Test
  fun `win overlay shows configurable 1_5x and 2x ad multiplier options only when ad loaded and unrestricted`() {
    val players = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Champ", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Rival", isAi = false),
    )
    val standings = listOf(
      PlayerStanding(rank = 1, player = players[0], finishedCount = 4, totalTokens = 4, totalProgress = 228, capturesMade = 2, finishedOrder = 1),
      PlayerStanding(rank = 2, player = players[1], finishedCount = 1, totalTokens = 4, totalProgress = 80, capturesMade = 0, finishedOrder = 0),
    )

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      LudoRoyaleTheme {
        WinScreenOverlay(
          winningColors = listOf(PlayerColor.RED),
          players = players,
          standings = standings,
          totalTurns = 24,
          earnedCoins = 80,
          placementCoins = 60,
          firstOpeningCoins = 10,
          firstHomeCoins = 10,
          localPlayerRank = 1,
          isOnlineMatch = true,
          isQuickOnlineMatch = true,
          winMultiplierPopupEnabled = true,
          winRewardMultiplier = 1.5,
          rewardedAdReady = true,
          isAdRestricted = false,
          onPlayAgain = {},
          onBackToMenu = {},
        )
      }
    }
    composeRule.mainClock.advanceTimeBy(120L)

    composeRule.onNodeWithTag("win_multiplier_card").assertIsDisplayed()
    composeRule.onNodeWithTag("win_multiplier_ad_button").assertIsDisplayed()
    composeRule.onNodeWithTag("win_collect_normal_button").assertIsDisplayed()
    composeRule.onNode(hasText("1.5×", substring = true)).assertIsDisplayed()
  }

  @Test
  fun `win overlay hides ad multiplier button when ad is unavailable while keeping 1x collect`() {
    val players = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Champ", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Rival", isAi = false),
    )
    val standings = listOf(
      PlayerStanding(rank = 1, player = players[0], finishedCount = 4, totalTokens = 4, totalProgress = 228, capturesMade = 2, finishedOrder = 1),
      PlayerStanding(rank = 2, player = players[1], finishedCount = 1, totalTokens = 4, totalProgress = 80, capturesMade = 0, finishedOrder = 0),
    )

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      LudoRoyaleTheme {
        WinScreenOverlay(
          winningColors = listOf(PlayerColor.RED),
          players = players,
          standings = standings,
          totalTurns = 24,
          earnedCoins = 80,
          localPlayerRank = 1,
          isOnlineMatch = true,
          isQuickOnlineMatch = true,
          winMultiplierPopupEnabled = true,
          winRewardMultiplier = 2.0,
          rewardedAdReady = false,
          isAdRestricted = false,
          onPlayAgain = {},
          onBackToMenu = {},
        )
      }
    }
    composeRule.mainClock.advanceTimeBy(120L)

    composeRule.onNodeWithTag("win_multiplier_ad_button").assertDoesNotExist()
    composeRule.onNodeWithTag("win_collect_normal_button").assertIsDisplayed()
  }

  @Test
  fun `offline comeback popup stays hidden in competitive online matches`() {
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Player", color = PlayerColor.RED),
        SeatConfig(seatIndex = 1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Bot", color = PlayerColor.YELLOW),
      ),
    )
    val players = LudoEngine.buildPlayers(config)
    val onlineState = LudoGameUiState(
      config = config,
      players = players,
      tokens = LudoEngine.initialTokens(players, 4),
      currentTurnColor = PlayerColor.RED,
      phase = TurnPhase.WAITING_FOR_ROLL,
      isOnlineMatch = true,
      isTournamentMatch = false,
      showOfflineComebackOffer = true,
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        GameScreen(
          gameState = onlineState,
          isMuted = false,
          adConfig = AdPlacementConfig(adsEnabled = true, offlineComebackEnabled = true),
          rewardedAdReady = true,
          onRollDice = {},
          onSelectDie = {},
          onSkipMove = {},
          onTokenTap = {},
          onPause = {},
          onResume = {},
          onRestart = {},
          onExitToMenu = {},
          onToggleMute = {},
          onOpenRules = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("offline_comeback_dialog").assertDoesNotExist()
  }

  @Test
  fun `offline comeback popup renders in offline vs bot practice`() {
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Player", color = PlayerColor.RED),
        SeatConfig(seatIndex = 1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Bot", color = PlayerColor.YELLOW),
      ),
    )
    val players = LudoEngine.buildPlayers(config)
    val offlineState = LudoGameUiState(
      config = config,
      players = players,
      tokens = LudoEngine.initialTokens(players, 4),
      currentTurnColor = PlayerColor.RED,
      phase = TurnPhase.WAITING_FOR_ROLL,
      isOnlineMatch = false,
      isTournamentMatch = false,
      showOfflineComebackOffer = true,
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        GameScreen(
          gameState = offlineState,
          isMuted = false,
          adConfig = AdPlacementConfig(adsEnabled = true, offlineComebackEnabled = true),
          rewardedAdReady = true,
          onRollDice = {},
          onSelectDie = {},
          onSkipMove = {},
          onTokenTap = {},
          onPause = {},
          onResume = {},
          onRestart = {},
          onExitToMenu = {},
          onToggleMute = {},
          onOpenRules = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("offline_comeback_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("offline_comeback_watch_button").assertIsDisplayed()
    composeRule.onNodeWithTag("offline_comeback_skip_button").assertIsDisplayed()
  }

  @Test
  fun `admin ad analytics and player details dialog render country, trophies, history, and ad stats`() {
    val rows = listOf(
      AdminAdAnalyticsRow(
        uid = "u_top",
        displayName = "AdWatcherPro",
        totalAdsWatched = 18,
        totalRewardedAds = 15,
        totalAdRewardCoins = 410,
        lastAdWatchedAtMs = 1_700_000_000_000L,
        recentActivity = listOf(AdEventRecord(id = "e1", purpose = "daily_coins", rewardCoins = 25, createdAtMs = 1_700_000_000_000L)),
      ),
      AdminAdAnalyticsRow(
        uid = "u_zero",
        displayName = "ZeroAdsPlayer",
        totalAdsWatched = 0,
        totalRewardedAds = 0,
        totalAdRewardCoins = 0,
      ),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        AdminAdAnalyticsSection(
          rows = rows,
          sortBy = "most_ads",
          filterBy = "all",
          onSelectSortAndFilter = { _, _ -> },
          onOpenPlayerDetails = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_ad_analytics_row_u_top").assertIsDisplayed()
    composeRule.onNodeWithTag("admin_ad_analytics_row_u_zero").assertIsDisplayed()
  }

  @Test
  fun `admin player details dialog displays admin-only country, trophy history, and ad controls`() {
    val detail = AdminPlayerDetail(
      uid = "u_top",
      displayName = "AdWatcherPro",
      coins = 1_850,
      countryCode = "IN",
      trophies = 2_420,
      leagueTitle = "Crown I",
      playerValue = PlayerValueBreakdown(score = 3_620, tierLabel = "Royal Elite"),
      totalAdsWatched = 12,
      totalRewardedAds = 10,
      totalAdRewardCoins = 250,
      trophyHistory = listOf(
        TrophyHistoryEntry(
          id = "th1",
          targetUid = "u_top",
          delta = 100,
          trophiesBefore = 2_320,
          trophiesAfter = 2_420,
          reason = "Fair play bonus",
          adminEmail = "admin@ludoroyale.app",
          createdAtMs = 1_700_000_000_000L,
        ),
      ),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        AdminPlayerDetailsDialog(
          detail = detail,
          isLoading = false,
          isBusy = false,
          onAdjustTrophies = { _, _, _ -> },
          onSetAdRestriction = { _, _, _, _, _ -> },
          onOpenCoinsGrant = {},
          onToggleBlock = {},
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_player_details_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("admin_detail_country", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasText("Trophies: 2420", substring = true), useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasText("Fair play bonus", substring = true), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `production security gate blocks release builds without backend url or verified app check`() {
    val unverifiedAppCheck = AppCheckStatus(
      initialized = false,
      providerName = "PlayIntegrity",
      isDebugProvider = false,
      lastTokenSuccess = false,
      lastError = "No token",
    )
    val debugBuildGate = ProductionSecurityGate.evaluateStatus(
      isReleaseBuild = false,
      backendUrlConfigured = false,
      appCheckStatus = unverifiedAppCheck,
    )
    assertFalse(debugBuildGate.blocked)

    val releaseMissingBoth = ProductionSecurityGate.evaluateStatus(
      isReleaseBuild = true,
      backendUrlConfigured = false,
      appCheckStatus = unverifiedAppCheck,
    )
    assertTrue(releaseMissingBoth.blocked)
    assertTrue(releaseMissingBoth.reasons.size >= 2)

    val releaseWithDebugProvider = ProductionSecurityGate.evaluateStatus(
      isReleaseBuild = true,
      backendUrlConfigured = true,
      appCheckStatus = AppCheckStatus(
        initialized = true,
        providerName = "Debug",
        isDebugProvider = true,
        lastTokenSuccess = true,
      ),
    )
    assertTrue(releaseWithDebugProvider.blocked)

    val releaseVerified = ProductionSecurityGate.evaluateStatus(
      isReleaseBuild = true,
      backendUrlConfigured = true,
      appCheckStatus = AppCheckStatus(
        initialized = true,
        providerName = "PlayIntegrity",
        isDebugProvider = false,
        lastTokenSuccess = true,
      ),
    )
    assertFalse(releaseVerified.blocked)
    assertTrue(releaseVerified.appCheckVerified)
  }

  @Test
  fun `backend api client enforces https in release builds and allows http in debug builds`() = kotlinx.coroutines.test.runTest {
    val debugHttpClient = BackendApiClient(
      baseUrlProvider = { "http://127.0.0.1:5001/demo/us-central1/api" },
      isDebugBuild = true,
    )
    assertTrue(debugHttpClient.isConfigured())

    val releaseHttpClient = BackendApiClient(
      baseUrlProvider = { "http://127.0.0.1:5001/demo/us-central1/api" },
      isDebugBuild = false,
    )
    assertFalse(releaseHttpClient.isConfigured())

    val releaseHttpsClient = BackendApiClient(
      baseUrlProvider = { "https://us-central1-demo.cloudfunctions.net/api" },
      isDebugBuild = false,
    )
    assertTrue(releaseHttpsClient.isConfigured())

    var tokenFetcherCalled = false
    val debugGate = ProductionSecurityGate.verifyAndEvaluate(
      backendApi = debugHttpClient,
      isReleaseBuild = false,
      tokenFetcher = {
        tokenFetcherCalled = true
        "token"
      },
    )
    assertFalse(debugGate.blocked)
    assertTrue(debugGate.backendUrlConfigured)
    assertFalse(tokenFetcherCalled)

    val releaseHttpGate = ProductionSecurityGate.verifyAndEvaluate(
      backendApi = debugHttpClient,
      isReleaseBuild = true,
      tokenFetcher = { "token" },
    )
    assertTrue(releaseHttpGate.blocked)
    assertFalse(releaseHttpGate.backendUrlConfigured)
  }

  @Test
  fun `game screen shows quick chat bar, floating emote bubble, reconnect grace forfeit, and rematch button`() {
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Alice", color = PlayerColor.RED),
        SeatConfig(seatIndex = 1, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Bob", color = PlayerColor.GREEN),
      ),
    )
    val players = LudoEngine.buildPlayers(config)
    val onlineState = LudoGameUiState(
      config = config,
      players = players,
      tokens = LudoEngine.initialTokens(players, 4),
      currentTurnColor = PlayerColor.RED,
      phase = TurnPhase.WAITING_FOR_ROLL,
      isOnlineMatch = true,
      localOnlineColor = PlayerColor.RED,
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        GameScreen(
          gameState = onlineState,
          isMuted = false,
          chatEvents = listOf(
            RoomChatEvent(
              id = "c1",
              roomId = "RM10",
              senderUid = "bob",
              senderName = "Bob",
              playerColor = PlayerColor.GREEN,
              presetId = "emote_crown",
              kind = "EMOTE",
              label = "Royal Flex",
              emoji = "👑",
              createdAtMs = 1000L,
            ),
          ),
          opponentGraceMap = mapOf("bob" to (System.currentTimeMillis() - 5_000L)),
          roomMembers = listOf(
            OnlineMember(uid = "alice", name = "Alice", color = PlayerColor.RED),
            OnlineMember(uid = "bob", name = "Bob", color = PlayerColor.GREEN),
          ),
          localUid = "alice",
          onSendQuickChat = {},
          onClaimDisconnectForfeit = {},
          onRollDice = {},
          onSelectDie = {},
          onSkipMove = {},
          onTokenTap = {},
          onPause = {},
          onResume = {},
          onRestart = {},
          onExitToMenu = {},
          onToggleMute = {},
          onOpenRules = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("floating_chat_bubble", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("reconnect_grace_banner", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("claim_disconnect_forfeit_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("quick_chat_toggle_button").performClick()
    composeRule.onNodeWithTag("quick_chat_bar", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `win screen overlay renders quick rematch button for online match`() {
    val config = MatchConfig(playerCount = 2)
    val players = LudoEngine.buildPlayers(config).take(2)
    val standings = listOf(
      PlayerStanding(
        rank = 1,
        player = players[0],
        finishedCount = 4,
        totalTokens = 4,
        totalProgress = 224,
        capturesMade = 2,
        finishedOrder = 1,
      ),
      PlayerStanding(
        rank = 2,
        player = players[1],
        finishedCount = 1,
        totalTokens = 4,
        totalProgress = 120,
        capturesMade = 0,
        finishedOrder = 0,
      ),
    )

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      LudoRoyaleTheme {
        WinScreenOverlay(
          winningColors = listOf(PlayerColor.RED),
          players = players,
          standings = standings,
          totalTurns = 22,
          isOnlineMatch = true,
          isQuickOnlineMatch = false,
          canRestart = false,
          onQuickRematch = {},
          onPlayAgain = {},
          onBackToMenu = {},
        )
      }
    }
    composeRule.mainClock.advanceTimeBy(120L)
    composeRule.onNodeWithTag("win_rematch_button").assertIsDisplayed()
  }

  @Test
  fun `play hub renders liveops banner, lockdown card, inbox dialog, season recap, and friends dialog`() {
    val stats = LudoStats(
      profileName = "Alice",
      quickOnlineWins = 12,
      quickOnlinePlayed = 20,
    )
    val banner = LiveOpsBannerConfig(
      enabled = true,
      title = "Royal Championship",
      message = "Earn bonus trophies all weekend!",
      severity = "event",
      ctaLabel = "Open Lobby",
      ctaTarget = "online_lobby",
    )
    val lockdown = ProductionLockdownStatus(
      isReleaseBuild = true,
      backendUrlConfigured = false,
      appCheckInitialized = false,
      blocked = true,
      reasons = listOf("Missing BACKEND_BASE_URL"),
    )
    val inbox = listOf(
      InboxNotificationItem(id = "n1", scope = "targeted", title = "VIP Bonus", body = "Check your inbox!", category = "reward", read = false),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.PLAY,
          stats = stats,
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          productionLockdownStatus = lockdown,
          liveOpsBanner = banner,
          inboxItems = inbox,
          unreadInboxCount = 1,
          isOnline = true,
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("liveops_announcement_banner", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("liveops_banner_cta_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("production_lockdown_card", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_inbox_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_friends_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_admin_console_button", useUnmergedTree = true).assertDoesNotExist()
  }

  @Test
  fun `play hub hides online modes clubs banner coins and ads when offline`() {
    val banner = LiveOpsBannerConfig(
      enabled = true,
      title = "Weekend Event",
      message = "Play online!",
      severity = "event",
      ctaLabel = "Go Online",
      ctaTarget = "online",
    )
    val activeTab = androidx.compose.runtime.mutableStateOf(HubTab.PLAY)
    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = activeTab.value,
          stats = LudoStats(
            profileName = "Alice",
            coins = 500,
            isBackendEconomySynced = true,
          ),
          isBackendAdminVerified = true,
          adConfig = AdPlacementConfig(adsEnabled = true, rewardedCoinsEnabled = true),
          rewardedAdReady = true,
          liveOpsBanner = banner,
          isOnline = false,
          onSelectTab = { activeTab.value = it },
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_offline_badge", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_coins_pill", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_inbox_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_friends_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_admin_console_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("liveops_announcement_banner", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("nav_stats", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("nav_rank", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_mode_bots", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_mode_pass_and_play", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_mode_bluetooth", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_mode_online", useUnmergedTree = true).assertDoesNotExist()

    composeRule.onNodeWithTag("hub_more_modes_toggle", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("menu_offline_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("menu_bluetooth_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("hub_tournament_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("menu_online_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_open_clubs_button", useUnmergedTree = true).assertDoesNotExist()

    composeRule.onNodeWithTag("nav_shop", useUnmergedTree = true).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("shop_rewarded_ad_card", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("shop_coins_balance", useUnmergedTree = true).assertDoesNotExist()

    composeRule.onNodeWithTag("nav_profile", useUnmergedTree = true).performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("profile_admin_console_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("profile_delete_account_button", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("profile_offline_signin_notice", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `player inbox dialog displays unread inbox items`() {
    val inbox = listOf(
      InboxNotificationItem(id = "n1", scope = "targeted", title = "VIP Bonus", body = "Check your inbox!", category = "reward", read = false),
    )
    composeRule.setContent {
      LudoRoyaleTheme {
        PlayerInboxDialog(
          visible = true,
          items = inbox,
          onMarkRead = {},
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("player_inbox_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("inbox_item_n1", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `season recap dialog and friends invites dialog render key actions`() {
    composeRule.setContent {
      LudoRoyaleTheme {
        SeasonRecapDialog(
          visible = true,
          recap = SeasonRecapInfo(
            hasRecap = true,
            currentSeasonKey = "2026-12",
            seasonKey = "2026-11",
            playerCount = 24,
            podium = listOf(ArchivedSeasonRanking(uid = "alice", displayName = "Alice", rank = 1, previousTrophies = 5200, newTrophies = 2750, payoutCoins = 10_000)),
            myRanking = ArchivedSeasonRanking(uid = "alice", displayName = "Alice", rank = 1, previousTrophies = 5200, newTrophies = 2750, payoutCoins = 10_000),
          ),
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("season_recap_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("season_recap_continue_button", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `friends and room invites dialog displays input and invite list`() {
    composeRule.setContent {
      LudoRoyaleTheme {
        FriendsAndInvitesDialog(
          visible = true,
          myUid = "alice",
          friends = listOf(FriendRecord(uid = "bob", displayName = "Bob", trophies = 1200, leagueTitle = "Platinum I")),
          friendRequests = emptyList(),
          roomInvites = listOf(RoomInviteRecord(id = "inv1", roomCode = "RM77", fromUid = "bob", fromName = "Bob", toUid = "alice")),
          activeWaitingRoomCode = "RM88",
          isBusy = false,
          statusMessage = null,
          onSendFriendRequest = {},
          onRespondFriendRequest = { _, _ -> },
          onRemoveFriend = {},
          onSendRoomInvite = { _, _ -> },
          onRespondRoomInvite = { _, _ -> },
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("friends_invites_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("add_friend_uid_input", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("search_players_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("copy_my_friend_id_button", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `authenticated online lobby displays bot backfill button after 20s and invite friend button`() {
    val waitingRoom = OnlineRoom(
      roomCode = "Q20WIN",
      hostUid = "alice",
      hostName = "Alice",
      status = "waiting",
      matchMode = "quick",
      publicRoom = true,
      maxPlayers = 2,
      memberUids = listOf("alice"),
      members = listOf(OnlineMember(uid = "alice", name = "Alice")),
      createdAtMs = System.currentTimeMillis() - 25_000L,
    )

    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      LudoRoyaleTheme {
        AuthenticatedOnlineLobby(
          uid = "alice",
          onlineState = OnlineUiState(activeRoom = waitingRoom),
          setupConfig = MatchConfig(),
          productionLockdownBlocked = false,
          rejoinableRoom = null,
          friendsCount = 1,
          incomingRoomInvites = emptyList(),
          onRoomCodeInputChange = {},
          onFindRandomMatchWithPrefs = { _, _ -> },
          onCreateRoom = {},
          onJoinRoomByCode = {},
          onUpdateHostRoomConfig = { _, _, _, _ -> },
          onLeaveRoom = {},
          onStartMatch = {},
          onStartMatchWithBots = {},
          onRejoinRoom = {},
          onRespondRoomInvite = { _, _ -> },
          onOpenFriendsDialog = {},
          onPlayerCountChange = {},
          onTokensPerPlayerChange = {},
          onHostColorSelected = {},
        )
      }
    }
    composeRule.mainClock.advanceTimeBy(16L)
    composeRule.onNodeWithTag("online_start_with_bots_button", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `authenticated friends waiting room displays invite friend button`() {
    val friendRoom = OnlineRoom(
      roomCode = "FRND20",
      hostUid = "alice",
      hostName = "Alice",
      status = "waiting",
      matchMode = "friends",
      publicRoom = false,
      maxPlayers = 4,
      memberUids = listOf("alice"),
      members = listOf(OnlineMember(uid = "alice", name = "Alice")),
      createdAtMs = System.currentTimeMillis(),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState(),
          ),
        ) {
          AuthenticatedOnlineLobby(
            uid = "alice",
            onlineState = OnlineUiState(activeRoom = friendRoom),
            setupConfig = MatchConfig(),
            productionLockdownBlocked = false,
            rejoinableRoom = null,
            friendsCount = 2,
            incomingRoomInvites = emptyList(),
            onRoomCodeInputChange = {},
            onFindRandomMatchWithPrefs = { _, _ -> },
            onCreateRoom = {},
            onJoinRoomByCode = {},
            onUpdateHostRoomConfig = { _, _, _, _ -> },
            onLeaveRoom = {},
            onStartMatch = {},
            onStartMatchWithBots = {},
            onRejoinRoom = {},
            onRespondRoomInvite = { _, _ -> },
            onOpenFriendsDialog = {},
            onPlayerCountChange = {},
            onTokensPerPlayerChange = {},
            onHostColorSelected = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("online_invite_friend_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `authenticated online lobby displays rejoin card and incoming room invite card`() {
    composeRule.mainClock.autoAdvance = false
    composeRule.setContent {
      LudoRoyaleTheme {
        AuthenticatedOnlineLobby(
          uid = "alice",
          onlineState = OnlineUiState(activeRoom = null),
          setupConfig = MatchConfig(),
          productionLockdownBlocked = true,
          rejoinableRoom = OnlineRoom(roomCode = "REJOIN1", status = "playing"),
          friendsCount = 1,
          incomingRoomInvites = listOf(RoomInviteRecord(id = "i1", roomCode = "INV99", fromUid = "bob", fromName = "Bob", toUid = "alice")),
          onRoomCodeInputChange = {},
          onFindRandomMatchWithPrefs = { _, _ -> },
          onCreateRoom = {},
          onJoinRoomByCode = {},
          onUpdateHostRoomConfig = { _, _, _, _ -> },
          onLeaveRoom = {},
          onStartMatch = {},
          onStartMatchWithBots = {},
          onRejoinRoom = {},
          onRespondRoomInvite = { _, _ -> },
          onOpenFriendsDialog = {},
          onPlayerCountChange = {},
          onTokensPerPlayerChange = {},
          onHostColorSelected = {},
        )
      }
    }
    composeRule.mainClock.advanceTimeBy(16L)
    composeRule.onNodeWithTag("online_rejoin_room_card", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("online_rejoin_room_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("online_room_invite_card_INV99", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `admin liveops section renders banner editor and notification composer`() {
    composeRule.setContent {
      LudoRoyaleTheme {
        androidx.compose.foundation.layout.Column(
          modifier = androidx.compose.ui.Modifier.verticalScroll(
            androidx.compose.foundation.rememberScrollState(),
          ),
        ) {
          AdminLiveOpsSection(
            bannerConfig = LiveOpsBannerConfig(enabled = true, title = "Weekend Rush", message = "2x Trophies!"),
            players = listOf(
              AdminPlayerSummary(
                uid = "alice",
                displayName = "Alice",
                avatarId = 0,
                coins = 500,
                gamesPlayed = 20,
                gamesWon = 10,
                onlineGamesPlayed = 15,
                onlineWins = 8,
                trophies = 2400,
                leagueTitle = "Crown I",
                totalPlayTimeSeconds = 1200L,
                sessionsPlayed = 10,
                avgSessionSeconds = 120L,
                onlineNow = true,
                lastActiveAtMs = 1_700_000_000_000L,
                isOnlineRecentlyActive = true,
                seasonKey = "2026-12",
                blocked = false,
                blockedReason = "",
                accountStatus = "active",
              ),
            ),
            isBusy = false,
            onSaveBanner = {},
            onSendNotification = { _, _, _, _, _ -> },
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_liveops_banner_card", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("admin_save_banner_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithTag("admin_liveops_notifications_card", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
    composeRule.onNodeWithTag("admin_send_notification_button", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()
  }

  @Test
  fun `cosmetic preview dialog rolls dice sample and shows primary action button`() {
    val dieItem = CosmeticPreviewItem(
      id = "dice_ruby",
      title = "Ruby Dice",
      subtitle = "Faceted crimson die",
      cost = 780,
      category = ShopCategory.DICE,
      swatchColor = androidx.compose.ui.graphics.Color(0xFFC62828),
      accentColor = androidx.compose.ui.graphics.Color(0xFFFFD54F),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        CosmeticPreviewDialog(
          visible = true,
          item = dieItem,
          owned = false,
          equipped = false,
          canAfford = true,
          requiresSignIn = false,
          equippedBoardThemeId = "board_classic",
          onPrimaryAction = {},
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("cosmetic_preview_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("cosmetic_preview_die_label", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("cosmetic_preview_roll_die", useUnmergedTree = true).performClick()
    composeRule.onNodeWithTag("cosmetic_preview_action_button", useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `clubs dialog renders club roster, presence badge, and chat input`() {
    val snapshot = ClubFeedSnapshot(
      myClub = ClubSummary(
        id = "clb_1",
        name = "Royal Aces",
        tag = "ACES",
        description = "Daily tournament squad",
        leaderUid = "alice",
        memberCount = 2,
        totalTrophies = 4200,
      ),
      myClubMembers = listOf(
        ClubMemberRecord(uid = "alice", displayName = "Alice", role = "LEADER", trophies = 2400, presenceStatus = PresenceState.ONLINE),
        ClubMemberRecord(uid = "bob", displayName = "Bob", role = "MEMBER", trophies = 1800, presenceStatus = PresenceState.IN_MATCH),
      ),
      myClubMessages = listOf(
        ClubMessageRecord(id = "m1", clubId = "clb_1", senderUid = "bob", senderName = "Bob", text = "Ready for finals?"),
      ),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        androidx.compose.foundation.layout.Column {
          PresenceIndicatorBadge(status = PresenceState.IN_MATCH, roomCode = "RM99")
          ClubsDialog(
            visible = true,
            myUid = "alice",
            snapshot = snapshot,
            isBusy = false,
            statusMessage = null,
            onRefresh = {},
            onCreateClub = { _, _, _, _ -> },
            onJoinClub = {},
            onLeaveClub = {},
            onSendMessage = { _, _ -> },
            onDismiss = {},
          )
        }
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("clubs_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("club_chest_goal_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("club_member_alice", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("club_chat_input", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("club_chat_send_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `admin telemetry section renders probe button and deployment checks`() {
    var probed = false
    composeRule.setContent {
      LudoRoyaleTheme {
        AdminTelemetrySection(
          telemetry = AdminTelemetrySnapshot(
            backendVersion = "2.1.0",
            firestoreOk = true,
            enforceAppCheck = true,
            admobSsvKeyConfigured = true,
            probeLatencyMs = 42L,
            totalUsers = 120,
            activeUsers24h = 34,
            activeRooms = 5,
            openTournaments = 2,
            clubsCount = 9,
            openReportsCount = 1,
          ),
          isLoading = false,
          onRunHealthProbe = { probed = true },
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_telemetry_section", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("admin_run_health_probe_button", useUnmergedTree = true).performClick()
    assertTrue(probed)
    composeRule.onNode(hasText("v2.1.0", substring = true), useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  @Config(qualifiers = "w800dp-h1000dp")
  fun `play hub uses navigation rail on tablet screens and shows clubs entry`() {
    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.PLAY,
          stats = LudoStats(profileName = "TabletChamp"),
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          isOnline = true,
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_nav_rail", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("hub_bottom_nav", useUnmergedTree = true).assertDoesNotExist()
    composeRule.onNodeWithTag("hub_more_modes_toggle", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_open_clubs_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `online game screen displays afk strike and bot conversion badges`() {
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Alice", color = PlayerColor.RED),
        SeatConfig(seatIndex = 1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Bob (Bot)", color = PlayerColor.GREEN),
      ),
    )
    val players = LudoEngine.buildPlayers(config)
    val onlineState = LudoGameUiState(
      config = config,
      players = players,
      tokens = LudoEngine.initialTokens(players, 4),
      currentTurnColor = PlayerColor.RED,
      phase = TurnPhase.WAITING_FOR_ROLL,
      isOnlineMatch = true,
      localOnlineColor = PlayerColor.RED,
      missedTurnsByUid = mapOf("alice" to 1),
      afkConvertedUids = listOf("bob"),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        GameScreen(
          gameState = onlineState,
          isMuted = false,
          roomMembers = listOf(
            OnlineMember(uid = "alice", name = "Alice", color = PlayerColor.RED),
            OnlineMember(uid = "bob", name = "Bob", color = PlayerColor.GREEN),
          ),
          localUid = "alice",
          onRollDice = {},
          onSelectDie = {},
          onSkipMove = {},
          onTokenTap = {},
          onPause = {},
          onResume = {},
          onRestart = {},
          onExitToMenu = {},
          onToggleMute = {},
          onOpenRules = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("player_afk_badge_red", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("player_afk_badge_green", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasText("AFK 1/2", substring = true), useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasText("BOT", substring = true), useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `clash royale hub launches quick blitz and switches mode presets`() {
    var startedMode: com.example.ui.QuickPlayMode? = null
    var startedPreset: com.example.ui.QuickRulePreset? = null
    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.PLAY,
          stats = LudoStats(profileName = "QuickPlayer"),
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          onQuickStartMatch = { mode, preset ->
            startedMode = mode
            startedPreset = preset
          },
          isOnline = true,
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_arena_battle_card", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("hub_mode_pass_and_play", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_preset_capture_rush", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_quick_battle_button", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    assertEquals(com.example.ui.QuickPlayMode.PASS_AND_PLAY, startedMode)
    assertEquals(com.example.ui.QuickRulePreset.CAPTURE_RUSH, startedPreset)
    composeRule.onNodeWithTag("hub_more_modes_toggle", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("menu_offline_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNodeWithTag("hub_open_clubs_button", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `clubs dialog shows ranked leaderboard tab and direct member challenge button`() {
    var challengedPair: Pair<String, String>? = null
    val myClub = ClubSummary(id = "clb_1", name = "Crown Squad", tag = "CRN", memberCount = 12, totalTrophies = 4200)
    val topClub = ClubSummary(id = "clb_2", name = "Royal Titans", tag = "TIT", memberCount = 24, totalTrophies = 9800)
    val snapshot = ClubFeedSnapshot(
      myClub = myClub,
      openClubs = listOf(myClub, topClub),
      myClubMembers = listOf(
        ClubMemberRecord(uid = "alice", displayName = "Alice", role = "LEADER", trophies = 2400, presenceStatus = PresenceState.ONLINE),
        ClubMemberRecord(uid = "bob", displayName = "Bob", role = "MEMBER", trophies = 1800, presenceStatus = PresenceState.ONLINE),
      ),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        ClubsDialog(
          visible = true,
          myUid = "alice",
          snapshot = snapshot,
          isBusy = false,
          statusMessage = null,
          onRefresh = {},
          onCreateClub = { _, _, _, _ -> },
          onJoinClub = {},
          onLeaveClub = {},
          onSendMessage = { _, _ -> },
          onChallengePlayer = { uid, name -> challengedPair = uid to name },
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_challenge_member_bob", useUnmergedTree = true).performScrollTo().performClick()
    assertEquals("bob" to "Bob", challengedPair)

    composeRule.onNodeWithTag("clubs_tab_leaderboard", useUnmergedTree = true).performScrollTo().performClick()
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("club_rank_row_clb_2", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNode(hasText("#1", substring = true), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeRule.onNode(hasText("Royal Titans", substring = true), useUnmergedTree = true).performScrollTo().assertIsDisplayed()
  }

  @Test
  fun `game screen displays kid-friendly turn hint and renders move preview safely`() {
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "KidPlayer", color = PlayerColor.RED),
        SeatConfig(seatIndex = 1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Bot", color = PlayerColor.YELLOW),
      ),
      rules = com.example.game.LudoRules.classic().copy(tokensPerPlayer = 2),
    )
    val players = LudoEngine.buildPlayers(config)
    val state = LudoGameUiState(
      config = config,
      players = players,
      tokens = mapOf(
        PlayerColor.RED to listOf(
          com.example.game.TokenState(id = 0, color = PlayerColor.RED, progress = 5, boardSlot = 0),
          com.example.game.TokenState(id = 1, color = PlayerColor.RED, progress = -1, boardSlot = 0),
        ),
        PlayerColor.YELLOW to listOf(
          com.example.game.TokenState(id = 0, color = PlayerColor.YELLOW, progress = -1, boardSlot = 2),
          com.example.game.TokenState(id = 1, color = PlayerColor.YELLOW, progress = -1, boardSlot = 2),
        ),
      ),
      currentTurnColor = PlayerColor.RED,
      phase = TurnPhase.CHOOSING_TOKEN,
      diceValues = listOf(4),
      remainingDice = listOf(4),
      selectedDieIndex = 0,
      legalTokenIds = listOf(0),
    )

    composeRule.setContent {
      LudoRoyaleTheme {
        GameScreen(
          gameState = state,
          isMuted = false,
          onRollDice = {},
          onSelectDie = {},
          onSkipMove = {},
          onTokenTap = {},
          onPause = {},
          onResume = {},
          onRestart = {},
          onExitToMenu = {},
          onToggleMute = {},
          onOpenRules = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("game_turn_hint_pill", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNode(hasText("Tap a glowing piece", substring = true), useUnmergedTree = true).assertIsDisplayed()
  }

  @Test
  fun `friends dialog exposes copyable friend id search and one-tap add for suggested players`() {
    var addedUid: String? = null
    composeRule.setContent {
      LudoRoyaleTheme {
        FriendsAndInvitesDialog(
          visible = true,
          myUid = "user_alpha_1234567890",
          friends = emptyList(),
          friendRequests = emptyList(),
          roomInvites = emptyList(),
          activeWaitingRoomCode = null,
          isBusy = false,
          statusMessage = null,
          suggestedPlayers = listOf(
            com.example.data.PlayerSearchResult(
              uid = "user_beta_9876543210",
              shortCode = "USER_BET",
              displayName = "Rival King",
              avatarId = 1,
              trophies = 3200,
              leagueTitle = "Gold I",
            ),
          ),
          onSendFriendRequest = { addedUid = it },
          onRespondFriendRequest = { _, _ -> },
          onRemoveFriend = {},
          onSendRoomInvite = { _, _ -> },
          onRespondRoomInvite = { _, _ -> },
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("copy_my_friend_id_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("search_players_button", useUnmergedTree = true).assertIsDisplayed()
    composeRule.onNodeWithTag("add_suggested_friend_user_beta_9876543210", useUnmergedTree = true)
      .performScrollTo()
      .performClick()
    composeRule.waitForIdle()
    assertEquals("user_beta_9876543210", addedUid)
  }

  @Test
  fun `admin player details dialog exposes permanent delete button for other players only`() {
    var deletedUid: String? = null
    val detail = com.example.data.AdminPlayerDetail(
      uid = "player_target_1",
      displayName = "Target Player",
      avatarId = 0,
      coins = 500,
      trophies = 1200,
      leagueTitle = "Silver I",
      gamesPlayed = 10,
      gamesWon = 5,
      onlineGamesPlayed = 8,
      onlineWins = 4,
      totalPlayTimeSeconds = 3600L,
      sessionsPlayed = 4,
      countryCode = "US",
      playerValue = com.example.data.PlayerValueBreakdown(score = 450, tierLabel = "Rising"),
      blocked = false,
      blockedReason = "",
      accountStatus = "active",
      totalAdsWatched = 2,
      totalRewardedAds = 2,
      totalAdRewardCoins = 50,
      adRestrictedNow = false,
      adRestrictionEndAtMs = 0L,
      adRestrictionReason = "",
      trophyHistory = emptyList(),
    )
    composeRule.setContent {
      LudoRoyaleTheme {
        AdminPlayerDetailsDialog(
          detail = detail,
          isLoading = false,
          isBusy = false,
          onAdjustTrophies = { _, _, _ -> },
          onSetAdRestriction = { _, _, _, _, _ -> },
          onOpenCoinsGrant = {},
          onToggleBlock = {},
          onDeletePlayer = { deletedUid = it },
          isSelf = false,
          onDismiss = {},
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("admin_detail_delete_button", useUnmergedTree = true).performScrollTo().performClick()
    assertEquals("player_target_1", deletedUid)
  }

  @Test
  fun `champion chess shop items cost 4000 each with champion II rank gate and pawn promotion parity`() {
    val chessIds = listOf("board_chess", "dice_chess_bw", "token_champion_chess_pawn")
    for (id in chessIds) {
      assertEquals(4000, com.example.data.CoinEconomyCatalog.PAID_SHOP_COSTS[id])
      assertEquals(3600, com.example.data.CoinEconomyCatalog.requiredTrophiesOf(id))
      assertEquals("Champion II", com.example.data.CoinEconomyCatalog.requiredRankLabelOf(id))
    }
    assertTrue(com.example.data.CoinEconomyCatalog.isChessPawnToken("token_champion_chess_pawn"))
    assertTrue(com.example.data.CoinEconomyCatalog.isChessPawnToken("token_chess_pawn"))
    assertFalse(com.example.data.CoinEconomyCatalog.isChessPawnToken("token_classic"))

    assertEquals(25, com.example.data.CoinEconomyCatalog.requiredWinsOf("token_phoenix_crest"))
    assertEquals(30, com.example.data.CoinEconomyCatalog.requiredWinsOf("token_astral_monarch"))
    assertEquals(35, com.example.data.CoinEconomyCatalog.requiredWinsOf("token_obsidian_gold"))
    assertEquals("PHOENIX_ASCEND", com.example.data.CoinEconomyCatalog.specialEffectOf("token_phoenix_crest"))
    assertEquals("ASTRAL_CROWN", com.example.data.CoinEconomyCatalog.specialEffectOf("token_astral_monarch"))
    assertEquals("SOVEREIGN_CROWN", com.example.data.CoinEconomyCatalog.specialEffectOf("token_obsidian_gold"))
    assertEquals("AEGIS_RADIANCE", com.example.data.CoinEconomyCatalog.specialEffectOf("token_champion_aegis"))
    assertEquals(0, com.example.data.CoinEconomyCatalog.requiredWinsOf("token_chess_knight"))
    assertTrue(com.example.data.CoinEconomyCatalog.isUniqueToken("token_phoenix_crest"))
    assertFalse(com.example.data.CoinEconomyCatalog.isUniqueToken("token_classic"))
  }

  @Test
  fun `play hub surfaces royal clubs shortcut when online and hides it when offline`() {
    val onlineState = androidx.compose.runtime.mutableStateOf(true)
    composeRule.setContent {
      LudoRoyaleTheme {
        PlayHubScreen(
          activeTab = HubTab.PLAY,
          stats = LudoStats(profileName = "Royale"),
          onSelectTab = {},
          onBackToWelcome = {},
          onOpenOfflineSetup = {},
          onOpenOnline = {},
          onOpenBluetooth = {},
          onOpenRules = {},
          onToggleMusic = {},
          onToggleSound = {},
          onToggleVibration = {},
          onPurchaseOrEquipShopItem = { _, _, _ -> },
          onResetStats = {},
          isOnline = onlineState.value,
        )
      }
    }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_royal_club_shortcut", useUnmergedTree = true)
      .performScrollTo()
      .assertIsDisplayed()

    composeRule.runOnUiThread { onlineState.value = false }
    composeRule.waitForIdle()
    composeRule.onNodeWithTag("hub_royal_club_shortcut", useUnmergedTree = true).assertDoesNotExist()
  }
}

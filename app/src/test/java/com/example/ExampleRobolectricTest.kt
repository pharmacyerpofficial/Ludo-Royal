package com.example

import android.content.Context
import androidx.compose.ui.test.assertIsDisplayed
import androidx.compose.ui.test.assertIsSelected
import androidx.compose.ui.test.hasTestTag
import androidx.compose.ui.test.hasText
import androidx.compose.ui.test.onNodeWithTag
import androidx.compose.ui.test.performClick
import androidx.compose.ui.test.performScrollTo
import androidx.compose.ui.test.performScrollToNode
import androidx.test.core.app.ApplicationProvider
import com.example.ads.AdMobManager
import com.example.data.AchievementsCatalog
import com.example.data.AdPlacementConfig
import com.example.data.CoinEconomyCatalog
import com.example.data.DailyLoginCatalog
import com.example.data.DailyMissionType
import com.example.data.DailyQuestConstants
import com.example.data.LudoLeagueSystem
import com.example.data.LudoStats
import com.example.data.LudoStatsRepository
import com.example.data.MatchReplay
import com.example.data.MatchReplayCodec
import com.example.data.MatchReplayRepository
import com.example.data.MatchRewardCalculator
import com.example.data.OnlineActionSummary
import com.example.data.OnlineRoom
import com.example.data.OnlineTournament
import com.example.data.OnlineTournamentEngine
import com.example.data.OnlineTournamentParticipant
import com.example.data.ProfileBadge
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import com.example.data.ReportReason
import com.example.data.SeasonSystem
import com.example.data.ShopCategory
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.LudoEngine
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.TokenState
import com.example.game.TournamentEngine
import com.example.game.TournamentSetupState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
import java.time.LocalDate
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import kotlin.random.Random

@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36])
class ExampleRobolectricTest {

  @Test
  fun `read string from context`() {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val appName = context.getString(R.string.app_name)
    assertEquals("Ludo Royale", appName)
  }

  @get:org.junit.Rule
  val composeTestRule = androidx.compose.ui.test.junit4.createAndroidComposeRule<MainActivity>()

  @Test
  fun `main activity launches and renders home screen without throwing`() {
    composeTestRule.waitForIdle()
    assertFalse(composeTestRule.activity.isFinishing)
  }

  @Test
  fun `offline and friends matches earn zero coins locally and cannot unlock paid items`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()
    repo.equipCosmeticLocally("dice_ivory", ShopCategory.DICE)

    val offlinePlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.YELLOW, name = "Amber Bot", isAi = true, difficulty = AiDifficulty.MEDIUM),
    )

    // Unsynced offline stats always start at 0 Coins locally
    val before = repo.statsFlow.first()
    assertEquals(0, before.coins)
    assertFalse(before.isBackendEconomySynced)

    // Offline human win -> zero offline stats saved, 0 Coins, 0 trophies
    val offlineBreakdown = repo.recordMatchResult(
      players = offlinePlayers,
      winningColors = listOf(PlayerColor.RED),
      totalTurns = 24,
      humanCaptures = 1,
      humanSixes = 3,
      isOnlineMatch = false,
      isQuickOnlineMatch = false,
    )
    assertEquals(0, offlineBreakdown.totalCoins)
    val afterOfflineWin = repo.statsFlow.first()
    assertEquals(0, afterOfflineWin.coins)
    assertEquals(0, afterOfflineWin.leagueTrophies)
    assertEquals(0, afterOfflineWin.gamesPlayed)
    assertEquals(0, afterOfflineWin.gamesWon)
    assertEquals(0, afterOfflineWin.vsAiPlayed)
    assertEquals(0, afterOfflineWin.passAndPlayPlayed)

    // Friends / Private online room win -> 0 Coins, 0 trophies, 0 ranked stats
    val onlineTwoHumans = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Remote Friend", isAi = false),
    )
    val friendsBreakdown = repo.recordMatchResult(
      players = onlineTwoHumans,
      winningColors = listOf(PlayerColor.RED),
      totalTurns = 22,
      humanCaptures = 2,
      humanSixes = 4,
      isOnlineMatch = true,
      isQuickOnlineMatch = false,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 1,
      earnedFirstOpeningBonus = true,
      earnedFirstHomeBonus = true,
    )
    assertEquals(0, friendsBreakdown.totalCoins)
    val afterFriendsWin = repo.statsFlow.first()
    assertEquals(0, afterFriendsWin.coins)
    assertEquals(0, afterFriendsWin.leagueTrophies)
    assertEquals(0, afterFriendsWin.quickOnlinePlayed)
    assertEquals(0, afterFriendsWin.quickOnlineWins)

    // Random Match online result updates ranked trophies & calculates expected backend payout,
    // without minting client-side DataStore coins (coins remain 0 until synced from Firestore)
    val randomWinBreakdown = repo.recordMatchResult(
      players = onlineTwoHumans,
      winningColors = listOf(PlayerColor.RED),
      totalTurns = 20,
      humanCaptures = 2,
      humanSixes = 4,
      isOnlineMatch = true,
      isQuickOnlineMatch = true,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 1,
    )
    assertEquals(100, randomWinBreakdown.placementCoins)
    assertEquals(100, randomWinBreakdown.totalCoins)
    val afterRandomWin = repo.statsFlow.first()
    assertEquals(0, afterRandomWin.coins)
    assertEquals(1, afterRandomWin.quickOnlinePlayed)
    assertEquals(1, afterRandomWin.quickOnlineWins)
    assertTrue(afterRandomWin.leagueTrophies > 0)

    // Equipping unowned paid skin locally is strictly blocked
    assertFalse(repo.equipCosmeticLocally("dice_ruby", ShopCategory.DICE))
    assertEquals("dice_ivory", repo.statsFlow.first().equippedDiceTheme)
  }

  @Test
  fun `random match placement payouts first bonuses and tournament pot math calculate accurately`() {
    val members = listOf("u1", "u2", "u3", "u4")
    val room = OnlineRoom(
      roomCode = "RND100",
      hostUid = "u1",
      status = "finished",
      matchMode = "random",
      memberUids = members,
      winnerUids = listOf("u1"),
      standingsUids = listOf("u1", "u2", "u3", "u4"),
      firstOpeningUid = "u2",
      firstHomeUid = "u3",
      dayKey = "2026-12-11",
      actionSummaryByUid = mapOf("u1" to OnlineActionSummary(sixes = 5, captures = 2, homes = 4)),
    )

    val p1 = CoinEconomyCatalog.evaluateRandomMatchReward(room, "u1")
    assertEquals(100, p1.placementCoins)
    assertEquals(0, p1.firstOpeningCoins)
    assertEquals(0, p1.firstHomeCoins)
    assertEquals(100, p1.totalCoins)

    val p2 = CoinEconomyCatalog.evaluateRandomMatchReward(room, "u2")
    assertEquals(40, p2.placementCoins)
    assertEquals(15, p2.firstOpeningCoins)
    assertEquals(55, p2.totalCoins)

    val p3 = CoinEconomyCatalog.evaluateRandomMatchReward(room, "u3")
    assertEquals(10, p3.placementCoins)
    assertEquals(25, p3.firstHomeCoins)
    assertEquals(35, p3.totalCoins)

    val p4 = CoinEconomyCatalog.evaluateRandomMatchReward(room, "u4")
    assertEquals(0, p4.totalCoins)

    // Friends room ALWAYS evaluates to 0 Coins
    val friendsRoom = room.copy(matchMode = "friends")
    assertEquals(0, CoinEconomyCatalog.evaluateRandomMatchReward(friendsRoom, "u1").totalCoins)

    // Online Coin Tournament pot split: Champion 75%, Runner-Up 25%
    assertEquals(400, CoinEconomyCatalog.calculateTournamentPot(100, 4))
    assertEquals(300, CoinEconomyCatalog.calculateChampionPrize(100, 4))
    assertEquals(100, CoinEconomyCatalog.calculateRunnerUpPrize(100, 4))
    assertEquals(1600, CoinEconomyCatalog.calculateTournamentPot(200, 8))
    assertEquals(1200, CoinEconomyCatalog.calculateChampionPrize(200, 8))
    assertEquals(400, CoinEconomyCatalog.calculateRunnerUpPrize(200, 8))
    assertEquals(0, CoinEconomyCatalog.calculateTournamentPot(999, 4))

    // Shop pricing catalog integrity
    assertTrue("dice_ruby" in CoinEconomyCatalog.PAID_SHOP_COSTS)
    assertFalse(CoinEconomyCatalog.isPurchasableInShop("token_celestial_lotus"))
    assertEquals(0, CoinEconomyCatalog.costOf("board_futuristic_neon"))
    assertEquals(0, CoinEconomyCatalog.costOf("board_royal_marble"))
    assertEquals(DailyQuestConstants.GRAND_CHEST_BADGE, ProfileBadge.QUEST_LEGEND)
  }

  @Test
  fun `online tournament engine generates 4p and 8p brackets and advances champion and runner up`() {
    val fourPlayers = (1..4).map { idx ->
      OnlineTournamentParticipant(uid = "uid_$idx", name = "Player $idx", avatarId = idx, seed = idx)
    }
    val fourMatches = OnlineTournamentEngine.generateInitialMatches(fourPlayers, bracketSize = 4)
    assertEquals(3, fourMatches.size)
    assertEquals("M3", fourMatches[0].nextMatchId)
    assertEquals("M3", fourMatches[1].nextMatchId)

    val step1 = OnlineTournamentEngine.advanceMatchWinner(fourMatches, "M1", "uid_1")
    assertFalse(step1.isFinished)
    assertEquals("uid_1", step1.matches.first { it.matchId == "M3" }.player1Uid)

    val step2 = OnlineTournamentEngine.advanceMatchWinner(step1.matches, "M2", "uid_4")
    assertFalse(step2.isFinished)
    assertEquals("uid_4", step2.matches.first { it.matchId == "M3" }.player2Uid)

    val stepFinal = OnlineTournamentEngine.advanceMatchWinner(step2.matches, "M3", "uid_4")
    assertTrue(stepFinal.isFinished)
    assertEquals("uid_4", stepFinal.championUid)
    assertEquals("uid_1", stepFinal.runnerUpUid)

    // 8-player bracket generates 7 matches across Quarterfinals, Semifinals, Grand Final
    val eightPlayers = (1..8).map { idx ->
      OnlineTournamentParticipant(uid = "p_$idx", name = "Contender $idx", avatarId = idx, seed = idx)
    }
    val cup8 = OnlineTournament(
      tourneyId = "CUP8TEST",
      bracketSize = 8,
      entryFee = 100,
      participants = eightPlayers,
      participantUids = eightPlayers.map { it.uid },
      matches = OnlineTournamentEngine.generateInitialMatches(eightPlayers, bracketSize = 8),
    )
    assertEquals(7, cup8.matches.size)
    assertEquals(3, cup8.totalRounds)
    assertEquals("Quarterfinals", cup8.roundTitle(0))
    assertEquals("Semifinals", cup8.roundTitle(1))
    assertEquals("Grand Final", cup8.roundTitle(2))
    assertEquals(800, cup8.totalPotCoins)
    assertEquals(600, cup8.championPrizeCoins)
    assertEquals(200, cup8.runnerUpPrizeCoins)
  }

  @Test
  fun `match replay codec and repository persist rolls token moves and reconstruct board state`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val players = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Aryan", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Jade Bot", isAi = true, difficulty = AiDifficulty.MEDIUM),
    )
    val rules = LudoRules.classic().copy(tokensPerPlayer = 2)
    val frames = listOf(
      ReplayFrame(
        stepIndex = 0,
        turnNumber = 1,
        actorColor = PlayerColor.RED,
        eventType = ReplayEventType.START,
        summary = "Match started",
        tokenProgressByColor = mapOf(
          PlayerColor.RED to listOf(-1, -1),
          PlayerColor.GREEN to listOf(-1, -1),
        ),
      ),
      ReplayFrame(
        stepIndex = 1,
        turnNumber = 1,
        actorColor = PlayerColor.RED,
        eventType = ReplayEventType.DICE_ROLL,
        diceValues = listOf(6),
        summary = "Aryan rolled 6",
        tokenProgressByColor = mapOf(
          PlayerColor.RED to listOf(-1, -1),
          PlayerColor.GREEN to listOf(-1, -1),
        ),
      ),
      ReplayFrame(
        stepIndex = 2,
        turnNumber = 1,
        actorColor = PlayerColor.RED,
        eventType = ReplayEventType.TOKEN_MOVE,
        diceValues = listOf(6),
        usedDieValue = 6,
        movedTokenIds = listOf(0),
        fromProgress = -1,
        toProgress = 0,
        summary = "Aryan entered the board with #1",
        tokenProgressByColor = mapOf(
          PlayerColor.RED to listOf(0, -1),
          PlayerColor.GREEN to listOf(-1, -1),
        ),
      ),
      ReplayFrame(
        stepIndex = 3,
        turnNumber = 2,
        actorColor = PlayerColor.RED,
        eventType = ReplayEventType.TOKEN_MOVE,
        diceValues = listOf(4),
        usedDieValue = 4,
        movedTokenIds = listOf(0),
        fromProgress = 10,
        toProgress = 14,
        capturedTokens = listOf(PlayerColor.GREEN to 0),
        summary = "Aryan (#1) captured Green!",
        tokenProgressByColor = mapOf(
          PlayerColor.RED to listOf(14, -1),
          PlayerColor.GREEN to listOf(-1, 5),
        ),
        capturesByPlayer = mapOf(PlayerColor.RED to 1, PlayerColor.GREEN to 0),
      ),
      ReplayFrame(
        stepIndex = 4,
        turnNumber = 8,
        actorColor = PlayerColor.RED,
        eventType = ReplayEventType.MATCH_END,
        summary = "Aryan won the match!",
        tokenProgressByColor = mapOf(
          PlayerColor.RED to listOf(56, 56),
          PlayerColor.GREEN to listOf(12, 20),
        ),
        capturesByPlayer = mapOf(PlayerColor.RED to 1, PlayerColor.GREEN to 0),
      ),
    )
    val replay = MatchReplay(
      matchId = "test_replay_1",
      recordedAtMillis = 1_700_000_000_000L,
      modeLabel = "Offline",
      players = players,
      rules = rules,
      winningColors = listOf(PlayerColor.RED),
      standings = listOf(
        PlayerStanding(rank = 1, player = players[0], finishedCount = 2, totalTokens = 2, totalProgress = 112, capturesMade = 1, finishedOrder = 1),
        PlayerStanding(rank = 2, player = players[1], finishedCount = 0, totalTokens = 2, totalProgress = 32, capturesMade = 0, finishedOrder = 0),
      ),
      totalTurns = 8,
      boardThemeId = "board_futuristic_neon",
      diceThemeId = "dice_neon",
      tokenStyleId = "token_cyber_neon",
      frames = frames,
    )

    val repo = MatchReplayRepository(context)
    repo.clearLastReplay()
    repo.saveLastReplay(replay)

    val reloadedRepo = MatchReplayRepository(context)
    val loaded = reloadedRepo.lastReplay.value
    assertNotNull(loaded)
    loaded!!
    assertEquals("test_replay_1", loaded.matchId)
    assertEquals(1, loaded.totalRolls)
    assertEquals(2, loaded.totalMoves)
    assertEquals(1, loaded.totalCaptures)
    assertEquals("Aryan", loaded.winnerHeadline())
    assertEquals("board_futuristic_neon", loaded.boardThemeId)
    assertEquals(14, loaded.tokensAtFrame(3)[PlayerColor.RED]?.get(0)?.progress)
    assertEquals(-1, loaded.tokensAtFrame(3)[PlayerColor.GREEN]?.get(0)?.progress)
    assertEquals(56, loaded.tokensAtFrame(4)[PlayerColor.RED]?.get(1)?.progress)
  }

  @Test
  fun `tournament engine supports up to 8 contenders handles byes and completes knockout bracket`() {
    val sixSetup = TournamentSetupState(participantCount = 6, tokensPerPlayer = 1)
    val sixBracket = TournamentEngine.createBracket(sixSetup)
    assertEquals(8, sixBracket.bracketSize)
    assertEquals(3, sixBracket.totalRounds)
    assertEquals(2, sixBracket.rounds[0].count { it.isBye })
    assertEquals(2, sixBracket.rounds[0].count { !it.isBye })
    assertTrue(sixBracket.rounds[1].any { it.playerA != null || it.playerB != null })

    val eightSetup = TournamentSetupState(
      participantCount = 8,
      tokensPerPlayer = 1,
      participants = TournamentEngine.defaultParticipants().map { it.copy(isBot = true) },
    )
    var bracket = TournamentEngine.createBracket(eightSetup)
    assertEquals(8, bracket.bracketSize)
    assertEquals(4, bracket.rounds[0].size)
    assertEquals(0, bracket.rounds[0].count { it.isBye })
    assertEquals(7, bracket.totalRealMatchCount)

    var guard = 0
    while (!bracket.isFinished && guard < 15) {
      val nextMatch = bracket.nextPlayableMatch
      assertNotNull(nextMatch)
      val sim = TournamentEngine.simulateMatchToCompletion(
        node = nextMatch!!,
        tokensPerPlayer = bracket.tokensPerPlayer,
        rulesTemplate = LudoRules.classic(),
        random = Random(100 + guard),
      )
      assertTrue(sim.replay.frames.size >= 2)
      assertNotNull(MatchReplayCodec.decode(MatchReplayCodec.encode(sim.replay)))
      bracket = TournamentEngine.recordMatchWinner(
        state = bracket,
        matchId = nextMatch.matchId,
        winner = sim.winner,
        wasSimulated = true,
        turnsPlayed = sim.turnsPlayed,
        capturesCount = sim.capturesCount,
      )
      guard++
    }

    assertTrue(bracket.isFinished)
    assertEquals(7, bracket.completedMatchCount)
    assertNotNull(bracket.champion)
    assertNotNull(bracket.runnerUp)
    assertFalse(bracket.champion?.id == bracket.runnerUp?.id)
    assertEquals(bracket.rounds.last().first().winner?.id, bracket.champion?.id)
  }

  @Test
  fun `player profile customization equips free themes and merges cloud unlocked skins and badges`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    // Starter dice and board skins are switchable at 0 cost locally
    listOf("dice_slate", "dice_walnut", "dice_ivory").forEach { diceId ->
      assertTrue(repo.equipCosmeticLocally(diceId, ShopCategory.DICE))
      assertEquals(diceId, repo.statsFlow.first().equippedDiceTheme)
    }
    listOf("board_classic_wood", "board_futuristic_neon", "board_royal_marble", "board_candy").forEach { themeId ->
      assertTrue(repo.equipCosmeticLocally(themeId, ShopCategory.BOARD))
      assertEquals(themeId, repo.statsFlow.first().equippedBoardTheme)
    }

    // Extended custom avatar IDs (0..11) and custom player name persist cleanly
    repo.updateProfile(name = "  Grandmaster Aria  ", avatarId = 9)
    val afterProfile = repo.statsFlow.first()
    assertEquals("Grandmaster Aria", afterProfile.profileName)
    assertEquals(9, afterProfile.avatarId)

    repo.updateProfile(name = "Ace", avatarId = 99)
    assertEquals(LudoStats.MAX_AVATAR_ID, repo.statsFlow.first().avatarId)

    // Paid dice skin cannot be equipped unless present in cloud unlocks
    assertFalse(repo.equipCosmeticLocally("dice_ruby", ShopCategory.DICE, cloudUnlockedItems = emptySet()))
    assertTrue(repo.equipCosmeticLocally("dice_ruby", ShopCategory.DICE, cloudUnlockedItems = setOf("dice_ruby")))
    assertEquals("dice_ruby", repo.statsFlow.first().equippedDiceTheme)

    // Profile badge equipping respects cloud unlocked badges
    repo.equipProfileBadgeLocally("")
    repo.equipProfileBadgeLocally(ProfileBadge.LUCKY_SIX.id, cloudUnlockedBadges = emptySet())
    assertEquals("", repo.statsFlow.first().equippedBadgeId)
    repo.equipProfileBadgeLocally(ProfileBadge.LUCKY_SIX.id, cloudUnlockedBadges = setOf(ProfileBadge.LUCKY_SIX.id))
    assertEquals(ProfileBadge.LUCKY_SIX.id, repo.statsFlow.first().equippedBadgeId)
  }

  @Test
  fun `cloud profile merge restores fresh installs without mutating local coin balance`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()
    repo.updateProfile(name = "Player 1", avatarId = 0)

    val cloud = UserProfile(
      userId = "uid_cloud_1",
      displayName = "RoyaleStar",
      avatarId = 10,
      coins = 2750,
      gamesPlayed = 15,
      gamesWon = 9,
      totalCaptures = 33,
      totalSixes = 44,
      unlockedItems = listOf("dice_walnut", "token_cyber_neon"),
      unlockedBadges = listOf(ProfileBadge.LUCKY_SIX.id),
      equippedBoardTheme = "board_futuristic_neon",
      equippedDiceTheme = "dice_walnut",
      equippedTokenStyle = "token_cyber_neon",
      equippedBadgeId = ProfileBadge.LUCKY_SIX.id,
      dailyQuestStreak = 4,
    )

    // On a fresh device (gamesPlayed == 0), profile metadata, stats, & equipped cloud cosmetics restore
    repo.mergeCloudProfile(cloud)
    val restored = repo.statsFlow.first()
    assertEquals("RoyaleStar", restored.profileName)
    assertEquals(10, restored.avatarId)
    // Local DataStore statsFlow always keeps coins = 0; ViewModel combines authoritative cloud coins from Firestore
    assertEquals(0, restored.coins)
    assertEquals(15, restored.gamesPlayed)
    assertEquals(9, restored.gamesWon)
    assertEquals("board_futuristic_neon", restored.equippedBoardTheme)
    assertEquals("dice_walnut", restored.equippedDiceTheme)
    assertEquals("token_cyber_neon", restored.equippedTokenStyle)
    assertEquals(ProfileBadge.LUCKY_SIX.id, restored.equippedBadgeId)
  }

  @Test
  fun `daily login catalog UTC streak progression and 7 day coin rewards match server spec`() {
    val today = LocalDate.of(2026, 12, 12)
    val yesterday = today.minusDays(1).toString()

    // First-time claim or missed day resets to streak 1
    assertEquals(1, DailyLoginCatalog.computeNextStreak(0, "", today))
    assertEquals(1, DailyLoginCatalog.computeNextStreak(5, "2026-12-01", today))

    // Consecutive UTC day continues streak and wraps 7-day cycle cleanly
    assertEquals(7, DailyLoginCatalog.computeNextStreak(6, yesterday, today))
    assertEquals(8, DailyLoginCatalog.computeNextStreak(7, yesterday, today))

    val day1 = DailyLoginCatalog.rewardForStreakDay(1)
    assertEquals(25, day1.coins)

    val day7 = DailyLoginCatalog.rewardForStreakDay(7)
    assertEquals(200, day7.coins)

    val day8 = DailyLoginCatalog.rewardForStreakDay(8)
    assertEquals(1, day8.cycleDay)
    assertEquals(25, day8.coins)

    // LudoStats daily login eligibility & new studio cosmetics pricing checks
    val syncedStats = LudoStats(
      isBackendEconomySynced = true,
      dailyLoginStreak = 6,
      lastLoginRewardDayKey = yesterday,
    )
    assertTrue(syncedStats.canClaimDailyLoginReward)
    assertEquals(650, CoinEconomyCatalog.costOf("board_crimson"))
    assertEquals(950, CoinEconomyCatalog.costOf("board_ocean"))
    assertEquals(2500, CoinEconomyCatalog.costOf("token_royal_crown"))
    assertEquals(420, CoinEconomyCatalog.costOf("dice_bamboo_carved"))
    assertEquals(1350, CoinEconomyCatalog.costOf("board_cyber_magenta"))
    assertEquals(3500, CoinEconomyCatalog.costOf("token_obsidian_gold"))

    // Rank-exclusive items are excluded from coin shop purchase and return null cost
    assertTrue(CoinEconomyCatalog.isRankExclusive("dice_plasma_volt"))
    assertFalse(CoinEconomyCatalog.isPurchasableInShop("dice_plasma_volt"))
    assertEquals(null, CoinEconomyCatalog.costOf("dice_plasma_volt"))
    assertTrue(CoinEconomyCatalog.isRankExclusive("board_conqueror_palace"))
    assertFalse(CoinEconomyCatalog.isPurchasableInShop("board_conqueror_palace"))
    assertEquals(null, CoinEconomyCatalog.costOf("board_conqueror_palace"))
  }

  @Test
  fun `career achievements and rank rewards enforce online stats and exclude starter items`() {
    val offlineOnlyStats = LudoStats(
      isBackendEconomySynced = false,
      gamesPlayed = 40,
      gamesWon = 30,
      totalCaptures = 60,
      bestWinStreak = 8,
      quickOnlinePlayed = 0,
      quickOnlineWins = 0,
      quickOnlineCaptures = 0,
      quickOnlineBestStreak = 0,
      unlockedItems = CoinEconomyCatalog.STARTER_FREE_ITEMS + setOf("board_emerald", "dice_ruby"),
    )
    // Offline play does not unlock any online achievement or rank reward
    val offlineAch = AchievementsCatalog.achievementProgressList(offlineOnlyStats)
    assertTrue(offlineAch.none { it.isCompleted })
    val offlineRanks = AchievementsCatalog.rankRewardProgressList(offlineOnlyStats)
    assertTrue(offlineRanks.none { it.isUnlocked })

    // Online progression unlocks corresponding achievements & rank milestones, excluding starter items from collector count
    val onlineProStats = LudoStats(
      isBackendEconomySynced = true,
      quickOnlinePlayed = 28,
      quickOnlineWins = 25,
      quickOnlineCaptures = 30,
      quickOnlineBestStreak = 6,
      dailyQuestStreak = 3,
      unlockedItems = CoinEconomyCatalog.STARTER_FREE_ITEMS + setOf(
        "board_emerald",
        "board_crimson",
        "dice_bamboo_carved",
        "dice_ruby",
        "token_chess_knight",
        "token_royal_gem",
      ),
    )
    val onlineAch = AchievementsCatalog.achievementProgressList(onlineProStats).associateBy { it.spec.id }
    assertTrue(onlineAch.getValue("ach_first_victor").isCompleted)
    assertTrue(onlineAch.getValue("ach_win_10").isCompleted)
    assertTrue(onlineAch.getValue("ach_win_25").isCompleted)
    assertTrue(onlineAch.getValue("ach_captures_25").isCompleted)
    assertTrue(onlineAch.getValue("ach_streak_5").isCompleted)
    assertTrue(onlineAch.getValue("ach_quest_streak_3").isCompleted)
    assertTrue(onlineAch.getValue("ach_collector_6").isCompleted)
    assertEquals(6, onlineAch.getValue("ach_collector_6").current)
    assertFalse(onlineAch.getValue("ach_matches_30").isCompleted)

    // onlineProStats has 28 played, 25 wins, 30 captures, 6 streak -> well over 650 trophies (Gold I) and under 1180 (or let's verify Silver I & Gold I unlocked!)
    val onlineRanks = AchievementsCatalog.rankRewardProgressList(onlineProStats).associateBy { it.spec.id }
    assertTrue(onlineRanks.getValue("rank_silver_1").isUnlocked)
    assertTrue(onlineRanks.getValue("rank_gold_1").isUnlocked)
    assertFalse(onlineRanks.getValue("rank_conqueror").isUnlocked)
  }

  @Test
  fun `classic ludo safe star square protects pawns while non-safe squares capture opponent back to yard`() {
    val players = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Red", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Green", isAi = false),
    )
    val rules = LudoRules.classic()

    // On a safe star square (Red progress 8 == Green progress 47? Track index 8 is safe star; Red progress 8 is track 8, Green progress 47 is (13+47)%52 = 8):
    // Red landing on track 8 triggers 0 captures because track 8 is a safe star
    val safeTokens = mapOf(
      PlayerColor.RED to listOf(TokenState(id = 0, color = PlayerColor.RED, progress = 4)),
      PlayerColor.GREEN to listOf(TokenState(id = 0, color = PlayerColor.GREEN, progress = 47)),
    )
    val (tokensOnStar, starOutcome) = LudoEngine.applyMove(
      tokens = safeTokens,
      moverColor = PlayerColor.RED,
      tokenId = 0,
      diceValue = 4,
      rules = rules,
      players = players,
    )
    assertTrue(starOutcome.capturedTokens.isEmpty())
    assertEquals(47, tokensOnStar[PlayerColor.GREEN]?.first()?.progress)

    // On a normal non-safe square (Red 11 + 4 = 15, Green progress 2 is track (13+2)%52 = 15), Red captures Green back to yard (-1)
    val captureTokens = mapOf(
      PlayerColor.RED to listOf(TokenState(id = 0, color = PlayerColor.RED, progress = 11)),
      PlayerColor.GREEN to listOf(TokenState(id = 0, color = PlayerColor.GREEN, progress = 2)),
    )
    val (tokensAfterCapture, normalOutcome) = LudoEngine.applyMove(
      tokens = captureTokens,
      moverColor = PlayerColor.RED,
      tokenId = 0,
      diceValue = 4,
      rules = rules,
      players = players,
    )
    assertEquals(listOf(PlayerColor.GREEN to 0), normalOutcome.capturedTokens)
    assertEquals(-1, tokensAfterCapture[PlayerColor.GREEN]?.first()?.progress)
  }

  @Test
  fun `play hub hides unsigned coins shows top 3 hero and opens theme studio and quests from shop`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_play_button").performClick()
    composeTestRule.waitForIdle()

    // Unsigned / offline session hides Coins pill on Play Hub
    composeTestRule.onNodeWithTag("hub_coins_pill").assertDoesNotExist()

    // Play Hub no longer shows Top 3 Ranked Players board and hides online-only tabs/buttons when signed out or offline
    composeTestRule.onNodeWithTag("play_top_players_card").assertDoesNotExist()
    composeTestRule.onNodeWithTag("nav_stats").assertDoesNotExist()
    composeTestRule.onNodeWithTag("nav_rank").assertDoesNotExist()
    composeTestRule.onNodeWithTag("hub_offline_badge").assertIsDisplayed()
    composeTestRule.onNodeWithTag("hub_mode_online").assertDoesNotExist()
    composeTestRule.onNodeWithTag("hub_trophy_road_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("hub_more_modes_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("menu_offline_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("menu_online_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("hub_open_clubs_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("menu_bluetooth_button").performScrollTo().assertIsDisplayed()

    // Navigate to Shop tab -> Daily Quests & Achievements + Theme Studio
    composeTestRule.onNodeWithTag("nav_shop").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shop_coins_balance").assertDoesNotExist()
    composeTestRule.onNodeWithTag("shop_filter_all").assertDoesNotExist()
    composeTestRule.onNodeWithTag("shop_filter_avatars").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("shop_filter_rank").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("shop_lazy_list").performScrollToNode(hasTestTag("shop_default_only_notice"))
    composeTestRule.onNodeWithTag("shop_default_only_notice").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shop_lazy_list").performScrollToNode(hasTestTag("shop_daily_missions_button"))
    composeTestRule.onNodeWithTag("shop_daily_missions_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tab_daily_quests").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_career_achievements").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("achievement_card_ach_first_victor", useUnmergedTree = true).performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("close_daily_quests_button").performClick()
    composeTestRule.waitForIdle()
    org.robolectric.shadows.ShadowLooper.idleMainLooper(400, java.util.concurrent.TimeUnit.MILLISECONDS)
    composeTestRule.mainClock.advanceTimeBy(400L)
    composeTestRule.waitForIdle()

    // Open 3-tab Theme Customizer Studio from Shop
    composeTestRule.onNodeWithTag("shop_open_studio_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_dice_preview").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_token_pieces").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("tab_board_themes").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tab_dice_skins").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_filter_wood").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("token_custom_apply_button").assertIsDisplayed()
  }

  @Test
  fun `online room and match replay preserve each player token style independently`() {
    val room = OnlineRoom(
      roomCode = "MIXED1",
      hostUid = "u1",
      hostName = "PawnHost",
      status = "playing",
      maxPlayers = 2,
      hostColor = PlayerColor.RED,
      memberUids = listOf("u1", "u2"),
      members = listOf(
        com.example.data.OnlineMember(uid = "u1", name = "PawnHost", avatarId = 1, color = PlayerColor.RED, tokenStyle = "token_chess_pawn"),
        com.example.data.OnlineMember(uid = "u2", name = "RingGuest", avatarId = 2, color = PlayerColor.GREEN, tokenStyle = "token_classic"),
      ),
    )
    val config = room.buildMatchConfig()
    val players = LudoEngine.buildPlayers(config)
    assertEquals("token_chess_pawn", players[0].tokenStyleId)
    assertEquals("token_classic", players[1].tokenStyleId)

    val tokens = LudoEngine.initialTokens(players, tokensPerPlayer = 1)
    val replay = MatchReplay(
      matchId = "mixed_skins",
      recordedAtMillis = 1_700_000_000_000L,
      modeLabel = "Online",
      players = players,
      rules = config.rules,
      winningColors = listOf(PlayerColor.RED),
      standings = emptyList(),
      totalTurns = 5,
      frames = listOf(
        ReplayFrame(
          stepIndex = 0,
          turnNumber = 1,
          actorColor = PlayerColor.RED,
          eventType = ReplayEventType.START,
          summary = "Start",
          tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
          tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
        ),
      ),
    )
    val decoded = MatchReplayCodec.decode(MatchReplayCodec.encode(replay))
    assertNotNull(decoded)
    assertEquals("token_chess_pawn", decoded!!.players[0].tokenStyleId)
    assertEquals("token_classic", decoded.players[1].tokenStyleId)
  }

  @Test
  fun `board theme selection menu displays classic wood neon futuristic and royal marble and switches themes`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_play_button").performClick()
    composeTestRule.waitForIdle()

    // Also verify Shop tab switches smoothly and renders lazy Shop list
    composeTestRule.onNodeWithTag("nav_shop").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("shop_open_studio_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("nav_play").performClick()
    composeTestRule.waitForIdle()

    // Verify removed top-bar buttons stay hidden on Home (PLAY) tab
    composeTestRule.onNodeWithTag("hub_back_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("hub_board_themes_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("hub_rules_button").assertDoesNotExist()

    // Navigate to Theme Studio from the Shop tab
    composeTestRule.onNodeWithTag("nav_shop").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("hub_rules_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("shop_open_studio_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("tab_board_themes").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("studio_signature_boards_row").assertDoesNotExist()
    composeTestRule.onNodeWithTag("studio_lazy_list").performScrollToNode(hasTestTag("board_custom_option_board_classic"))
    composeTestRule.onNodeWithTag("board_custom_option_board_classic").assertIsDisplayed()
    composeTestRule.onNodeWithTag("board_custom_option_board_royal_marble").assertDoesNotExist()
  }

  @Test
  fun `online tournament engine supports up to 100 players 4p pods and 2 coins per player host fee`() {
    assertEquals(200, CoinEconomyCatalog.calculateTournamentHostFee(100))
    assertEquals(20, CoinEconomyCatalog.calculateTournamentHostFee(10))

    val hundredPlayers = (1..100).map { idx ->
      OnlineTournamentParticipant(uid = "p_$idx", name = "Player $idx", avatarId = idx % 8, seed = idx)
    }
    val matches100 = OnlineTournamentEngine.generateInitialMatches(
      participants = hundredPlayers,
      bracketSize = 100,
      podSize = 4,
    )
    // 100 players / 4 per pod = 25 Round 1 pods -> 25 advancers -> 7 Round 2 pods -> 2 Round 3 pods -> 1 Final
    val round1Matches = matches100.filter { it.roundIndex == 0 }
    assertEquals(25, round1Matches.size)
    assertEquals(4, round1Matches.first().effectivePlayers.size)

    val tourney100 = OnlineTournament(
      tourneyId = "CUP100",
      bracketSize = 100,
      podSize = 4,
      simultaneousMatches = true,
      hostFeeCoins = CoinEconomyCatalog.calculateTournamentHostFee(100),
      entryFee = 100,
      participants = hundredPlayers,
      participantUids = hundredPlayers.map { it.uid },
      matches = matches100,
    )
    // In simultaneous mode, all 25 Round 1 pods can run at once
    assertTrue(tourney100.isMatchPlayableNow(round1Matches[0]))
    assertTrue(tourney100.isMatchPlayableNow(round1Matches[24]))

    // In sequential mode, only the earliest pending match is playable
    val seqTourney = tourney100.copy(simultaneousMatches = false)
    assertTrue(seqTourney.isMatchPlayableNow(round1Matches[0]))
    assertFalse(seqTourney.isMatchPlayableNow(round1Matches[1]))
  }

  @Test
  fun `win chance estimator outputs valid percentages reflecting board progress`() {
    val players = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Leader", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Trailer", isAi = false),
    )
    val tokens = mapOf(
      PlayerColor.RED to listOf(
        TokenState(id = 0, color = PlayerColor.RED, progress = 50),
        TokenState(id = 1, color = PlayerColor.RED, progress = 40),
      ),
      PlayerColor.GREEN to listOf(
        TokenState(id = 0, color = PlayerColor.GREEN, progress = -1),
        TokenState(id = 1, color = PlayerColor.GREEN, progress = -1),
      ),
    )
    val chances = LudoEngine.estimateWinChances(players, tokens, LudoRules.classic())
    val redPct = chances[PlayerColor.RED] ?: 0
    val greenPct = chances[PlayerColor.GREEN] ?: 0
    assertEquals(100, redPct + greenPct)
    assertTrue(redPct > greenPct)
  }

  @Test
  fun `offline setup opens local tournament and game screen hides turn counter and bottom tap to roll`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_play_button").performClick()
    composeTestRule.waitForIdle()

    // Enter Offline Setup -> expand More Modes first since secondary mode cards are tucked cleanly away
    composeTestRule.onNodeWithTag("hub_more_modes_toggle").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("menu_offline_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("offline_stats_banner").assertDoesNotExist()
    composeTestRule.onNodeWithTag("offline_customize_profile_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("offline_mode_selector_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("offline_rules_top_button").assertIsDisplayed()

    // Switch Offline <-> Tournament from top mode button
    composeTestRule.onNodeWithTag("offline_mode_selector_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("mode_option_tournament").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tournament_screen").assertIsDisplayed()
    composeTestRule.onNodeWithTag("tournament_mode_selector_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("tournament_switch_offline_option").performClick()
    composeTestRule.waitForIdle()

    // Initially shows 1 player + "+ Add Player" button; tapping add reveals Player 2
    composeTestRule.onNodeWithTag("seat_card_0").assertIsDisplayed()
    composeTestRule.onNodeWithTag("seat_card_1").assertDoesNotExist()
    composeTestRule.onNodeWithTag("offline_add_player_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("seat_card_1").performScrollTo().assertIsDisplayed()

    // Tokens selector button opens navigation/dropdown choices
    composeTestRule.onNodeWithTag("offline_tokens_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("token_count_2").performClick()
    composeTestRule.waitForIdle()

    // Start offline match
    composeTestRule.onNodeWithTag("start_game_button").performClick()
    composeTestRule.waitForIdle()

    // Top bar omits Turn counter and bottom Tap to Roll dock is gone
    composeTestRule.onNodeWithTag("game_mode_badge").assertIsDisplayed()
    composeTestRule.onNode(hasText("Turn ", substring = true)).assertDoesNotExist()
    composeTestRule.onNodeWithTag("roll_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("player_win_chance_red", useUnmergedTree = true).assertIsDisplayed()

    // Open Pause Overlay -> verify 4 primary actions + Settings popup with Mute / Board Theme / Rules
    composeTestRule.onNodeWithTag("pause_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pause_overlay").assertIsDisplayed()
    composeTestRule.onNodeWithTag("resume_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("restart_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_settings_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("exit_menu_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_mute_button").assertDoesNotExist()

    composeTestRule.onNodeWithTag("pause_settings_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("pause_settings_dialog", useUnmergedTree = true).assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_mute_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_board_themes_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("pause_rules_button").assertIsDisplayed()
  }

  @Test
  fun `monthly season reset decays trophies and rank down while preserving career wins`() = runBlocking {
    assertEquals(0, SeasonSystem.decayTrophiesForNewMonth(15))
    assertEquals(50, SeasonSystem.decayTrophiesForNewMonth(100))
    assertEquals(750, SeasonSystem.decayTrophiesForNewMonth(1510))
    assertEquals(1500, SeasonSystem.decayTrophiesForNewMonth(6000))
    assertTrue(SeasonSystem.shouldRollOverSeason("2026-11", "2026-12"))
    assertFalse(SeasonSystem.shouldRollOverSeason("2026-12", "2026-12"))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val startSeason = repo.statsFlow.first().seasonKey.ifBlank { SeasonSystem.currentUtcSeasonKey() }
    val nextSeason = java.time.YearMonth.parse(startSeason).plusMonths(1).toString()

    // Current season does not roll over yet; earn high trophies via online matches
    assertFalse(repo.ensureCurrentSeason(startSeason))
    val onlineTwoHumans = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Champ", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Opponent", isAi = false),
    )
    repeat(10) {
      repo.recordMatchResult(
        players = onlineTwoHumans,
        winningColors = listOf(PlayerColor.RED),
        totalTurns = 18,
        humanCaptures = 3,
        humanSixes = 4,
        isOnlineMatch = true,
        isQuickOnlineMatch = true,
        localPlayerColor = PlayerColor.RED,
        localPlayerRank = 1,
      )
    }

    val beforeRollover = repo.statsFlow.first()
    val beforeTrophies = LudoLeagueSystem.computeTrophies(beforeRollover)
    assertTrue(beforeTrophies >= 500)
    assertEquals(10, beforeRollover.quickOnlineWins)

    // Rolling over into next UTC month resets trophies & rank down while preserving career online wins
    assertTrue(repo.ensureCurrentSeason(nextSeason))
    val afterRollover = repo.statsFlow.first()
    val afterTrophies = LudoLeagueSystem.computeTrophies(afterRollover)
    assertEquals(nextSeason, afterRollover.seasonKey)
    assertEquals(SeasonSystem.decayTrophiesForNewMonth(beforeTrophies), afterTrophies)
    assertTrue(afterTrophies < beforeTrophies)
    assertEquals(10, afterRollover.quickOnlineWins)
    assertEquals(10, afterRollover.gamesWon)
  }

  @Test
  fun `playtime accumulation formatting and local erasure for account deletion behave properly`() = runBlocking {
    assertEquals("45s", SeasonSystem.formatPlayTimeDuration(45))
    assertEquals("2m 5s", SeasonSystem.formatPlayTimeDuration(125))
    assertEquals("1h 1m", SeasonSystem.formatPlayTimeDuration(3660))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.clearAllForAccountDeletion()
    repo.updateProfile("Tester", 4)
    repo.addPlayTimeAndSession(deltaSeconds = 320L, incrementSession = true)
    repo.addPlayTimeAndSession(deltaSeconds = 80L, incrementSession = true)

    val recorded = repo.statsFlow.first()
    assertEquals(400L, recorded.totalPlayTimeSeconds)
    assertEquals(2, recorded.sessionsPlayed)
    assertEquals("Tester", recorded.profileName)

    repo.clearAllForAccountDeletion()
    val erased = repo.statsFlow.first()
    assertEquals(0L, erased.totalPlayTimeSeconds)
    assertEquals(0, erased.sessionsPlayed)
    assertEquals("Player 1", erased.profileName)
    assertEquals(0, erased.avatarId)
    assertEquals(0, erased.gamesPlayed)
  }

  @Test
  fun `profile displays play store privacy dialog and strictly hides admin console when unsigned`() {
    assertEquals(ReportReason.CHEATING, ReportReason.fromCode("cheating"))

    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_play_button").performClick()
    composeTestRule.waitForIdle()

    composeTestRule.onNodeWithTag("nav_profile").performClick()
    composeTestRule.waitForIdle()

    // Admin console & delete account remain hidden for unauthenticated sessions
    composeTestRule.onNodeWithTag("profile_admin_console_button").assertDoesNotExist()
    composeTestRule.onNodeWithTag("profile_delete_account_button").assertDoesNotExist()

    // Privacy Policy & Data Safety modal is always accessible
    composeTestRule.onNodeWithTag("profile_privacy_policy_button").performScrollTo().performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("privacy_policy_close_button").assertIsDisplayed().performClick()
    composeTestRule.waitForIdle()
  }

  @Test
  fun `season rollover computes end-of-season bonus coins and stores pending bonus until cleared`() = runBlocking {
    assertEquals(0, SeasonSystem.seasonEndBonusCoins(15))
    assertEquals(25, SeasonSystem.seasonEndBonusCoins(20))
    assertEquals(60, SeasonSystem.seasonEndBonusCoins(300))
    assertEquals(125, SeasonSystem.seasonEndBonusCoins(650))
    assertEquals(250, SeasonSystem.seasonEndBonusCoins(1180))
    assertEquals(400, SeasonSystem.seasonEndBonusCoins(1950))
    assertEquals(650, SeasonSystem.seasonEndBonusCoins(3150))
    assertEquals(900, SeasonSystem.seasonEndBonusCoins(4100))
    assertEquals(1500, SeasonSystem.seasonEndBonusCoins(4700))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val startSeason = repo.statsFlow.first().seasonKey.ifBlank { SeasonSystem.currentUtcSeasonKey() }
    val nextSeason = java.time.YearMonth.parse(startSeason).plusMonths(1).toString()

    val onlineTwoHumans = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "Champ", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Opponent", isAi = false),
    )
    repeat(6) {
      repo.recordMatchResult(
        players = onlineTwoHumans,
        winningColors = listOf(PlayerColor.RED),
        totalTurns = 16,
        humanCaptures = 3,
        humanSixes = 4,
        isOnlineMatch = true,
        isQuickOnlineMatch = true,
        localPlayerColor = PlayerColor.RED,
        localPlayerRank = 1,
      )
    }

    val beforeRolloverTrophies = LudoLeagueSystem.computeTrophies(repo.statsFlow.first())
    val rollover = repo.ensureCurrentSeasonWithRollover(nextSeason)
    assertTrue(rollover.rolledOver)
    assertEquals(startSeason, rollover.previousSeasonKey)
    assertEquals(nextSeason, rollover.newSeasonKey)
    assertEquals(beforeRolloverTrophies, rollover.previousTrophies)
    assertEquals(SeasonSystem.seasonEndBonusCoins(beforeRolloverTrophies), rollover.bonusCoins)

    val pending = repo.getPendingSeasonBonus()
    assertEquals(startSeason, pending?.first)
    assertEquals(beforeRolloverTrophies, pending?.second)

    repo.clearPendingSeasonBonus(startSeason)
    assertEquals(null, repo.getPendingSeasonBonus())
  }

  @Test
  fun `simplified hub and profile keep superficial equipped style strip visible with deep customizer buttons`() {
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("welcome_play_button").performClick()
    composeTestRule.waitForIdle()

    // Play tab no longer shows lobby customizer card and starts selected
    composeTestRule.onNodeWithTag("nav_play").assertIsSelected()
    composeTestRule.onNodeWithTag("play_customize_profile_card").assertDoesNotExist()

    // Stats and Rank tabs are hidden for signed-out users
    composeTestRule.onNodeWithTag("nav_stats").assertDoesNotExist()
    composeTestRule.onNodeWithTag("nav_rank").assertDoesNotExist()

    // Profile tab shows Sign Up Required card + Google Sign-In + simplified summary card + superficial style strip + deep studio buttons
    composeTestRule.onNodeWithTag("nav_profile").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("nav_profile").assertIsSelected()
    composeTestRule.onNodeWithTag("profile_signup_required_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_google_signin_button").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_summary_card").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_equipped_style_strip").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_open_customizer_button").performScrollTo().assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_open_studio_button").performScrollTo().assertIsDisplayed()

    // Opening deep customizer still works smoothly
    composeTestRule.onNodeWithTag("profile_open_customizer_button").performClick()
    composeTestRule.waitForIdle()
    composeTestRule.onNodeWithTag("profile_custom_preview_card").assertIsDisplayed()
    composeTestRule.onNodeWithTag("profile_custom_name_input").assertIsDisplayed()
  }

  @Test
  fun `paid skins across all categories paid avatars and ad placement config behave correctly`() = runBlocking {
    // New paid skins across boards, dice, tokens, and avatars are priced in CoinEconomyCatalog
    assertEquals(820, CoinEconomyCatalog.costOf("board_jade_dragon"))
    assertEquals(3250, CoinEconomyCatalog.costOf("board_celestial_gold"))
    assertEquals(720, CoinEconomyCatalog.costOf("dice_obsidian_flame"))
    assertEquals(2750, CoinEconomyCatalog.costOf("dice_starlight_prism"))
    assertEquals(620, CoinEconomyCatalog.costOf("token_samurai_helm"))
    assertEquals(3150, CoinEconomyCatalog.costOf("token_astral_monarch"))
    assertEquals(500, CoinEconomyCatalog.costOf("avatar_royal_dragon"))
    assertEquals(2800, CoinEconomyCatalog.costOf("avatar_mythic_emperor"))

    assertEquals(ShopCategory.AVATAR, CoinEconomyCatalog.categoryOf("avatar_royal_dragon"))
    assertEquals(12, CoinEconomyCatalog.avatarIdForShopItem("avatar_royal_dragon"))
    assertEquals("avatar_mythic_emperor", CoinEconomyCatalog.paidAvatarItemForId(19))

    // Free avatars 0..11 are always owned; paid avatars 12..19 require corresponding unlocked item
    assertTrue(CoinEconomyCatalog.isAvatarOwned(0, emptySet()))
    assertTrue(CoinEconomyCatalog.isAvatarOwned(11, emptySet()))
    assertFalse(CoinEconomyCatalog.isAvatarOwned(12, emptySet()))
    assertTrue(CoinEconomyCatalog.isAvatarOwned(12, setOf("avatar_royal_dragon")))

    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()
    assertFalse(repo.equipCosmeticLocally("avatar_royal_dragon", ShopCategory.AVATAR, cloudUnlockedItems = emptySet()))
    assertTrue(repo.equipCosmeticLocally("avatar_royal_dragon", ShopCategory.AVATAR, cloudUnlockedItems = setOf("avatar_royal_dragon")))
    assertEquals(12, repo.statsFlow.first().avatarId)

    // AdPlacementConfig defaults, unit ID sanitization, and Robolectric AdMob guard
    val defaultAds = AdPlacementConfig()
    assertTrue(defaultAds.adsEnabled)
    assertEquals(25, AdPlacementConfig.REWARDED_AD_COINS)
    assertEquals(3, AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY)
    assertEquals(
      AdPlacementConfig.DEFAULT_TEST_BANNER_ID,
      AdPlacementConfig.sanitizeAdUnitId("   ", AdPlacementConfig.DEFAULT_TEST_BANNER_ID),
    )
    assertTrue(AdMobManager.isRobolectricEnvironment())
  }

  @Test
  fun `authoritative server trophies upgrade league rank and player value without local clamping`() {
    val statsWithAdminTrophies = LudoStats(
      isBackendEconomySynced = true,
      seasonKey = "2026-12",
      quickOnlinePlayed = 0,
      quickOnlineWins = 0,
      backendPlayerValueScore = 0,
      serverTrophies = 1950,
    )
    assertEquals(1950, LudoLeagueSystem.computeTrophies(statsWithAdminTrophies))
    assertEquals("Diamond I", statsWithAdminTrophies.rankTitle)
    assertEquals(1950, statsWithAdminTrophies.leagueTrophies)
    assertEquals(2145, statsWithAdminTrophies.playerValueBreakdown.trophyPoints)

    val conquerorStats = statsWithAdminTrophies.copy(
      backendPlayerValueScore = 100, // stale pre-adjustment score must be superseded by live serverTrophies
      serverTrophies = 4700,
    )
    assertEquals("Conqueror", conquerorStats.rankTitle)
    assertEquals(4500, conquerorStats.playerValueBreakdown.trophyPoints)
    assertTrue(conquerorStats.playerValueBreakdown.score >= 4500)

    // Without serverTrophies, local calculation remains backward-compatible and clamped by online play
    val localOnlyStats = LudoStats(
      seasonKey = "2026-12",
      seasonCarryoverTrophies = 1000,
      quickOnlinePlayed = 0,
      serverTrophies = null,
    )
    assertEquals(0, LudoLeagueSystem.computeTrophies(localOnlyStats))
    assertEquals("Bronze III", localOnlyStats.rankTitle)
  }
}


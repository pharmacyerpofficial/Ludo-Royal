package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.DailyMissionType
import com.example.data.DailyQuestConstants
import com.example.data.LudoStatsRepository
import com.example.data.MatchReplay
import com.example.data.MatchReplayCodec
import com.example.data.MatchReplayRepository
import com.example.data.MatchRewardCalculator
import com.example.data.ProfileBadge
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import com.example.data.ShopCategory
import com.example.data.UserProfile
import com.example.game.AiDifficulty
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.TournamentEngine
import com.example.game.TournamentSetupState
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.runBlocking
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

  @Test
  fun `coins and trophies are awarded only in quick online matches`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val offlinePlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.YELLOW, name = "Amber Bot", isAi = true, difficulty = AiDifficulty.MEDIUM),
    )

    val before = repo.statsFlow.first()
    // Offline human win -> stats increment, 0 coins, 0 trophies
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
    assertEquals(before.coins, afterOfflineWin.coins)
    assertEquals(0, afterOfflineWin.leagueTrophies)
    assertEquals(1, afterOfflineWin.gamesPlayed)
    assertEquals(1, afterOfflineWin.gamesWon)

    // Friends / Private online room win -> 0 coins, 0 trophies, 0 quickOnline stats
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
    assertEquals(before.coins, afterFriendsWin.coins)
    assertEquals(0, afterFriendsWin.leagueTrophies)
    assertEquals(0, afterFriendsWin.quickOnlinePlayed)
    assertEquals(0, afterFriendsWin.quickOnlineWins)

    // Quick Online 1st place -> +100 coins and quickOnline stats + trophies increase
    val quickWinBreakdown = repo.recordMatchResult(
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
    assertEquals(100, quickWinBreakdown.placementCoins)
    assertEquals(100, quickWinBreakdown.totalCoins)
    val afterQuickWin = repo.statsFlow.first()
    assertEquals(before.coins + 100, afterQuickWin.coins)
    assertEquals(1, afterQuickWin.quickOnlinePlayed)
    assertEquals(1, afterQuickWin.quickOnlineWins)
    assertTrue(afterQuickWin.leagueTrophies > 0)

    // Quick Online loss (4th place) -> 0 coins, 0 wins increment
    val quickFourPlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Rival 1", isAi = false),
      PlayerConfig(seatIndex = 2, color = PlayerColor.YELLOW, name = "Rival 2", isAi = false),
      PlayerConfig(seatIndex = 3, color = PlayerColor.BLUE, name = "Rival 3", isAi = false),
    )
    val fourthBreakdown = repo.recordMatchResult(
      players = quickFourPlayers,
      winningColors = listOf(PlayerColor.GREEN),
      totalTurns = 26,
      humanCaptures = 1,
      humanSixes = 2,
      isOnlineMatch = true,
      isQuickOnlineMatch = true,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 4,
    )
    assertEquals(0, fourthBreakdown.totalCoins)
    val afterFourth = repo.statsFlow.first()
    assertEquals(before.coins + 100, afterFourth.coins)
    assertEquals(2, afterFourth.quickOnlinePlayed)
    assertEquals(1, afterFourth.quickOnlineWins)
  }

  @Test
  fun `quick online placement payouts and first bonuses calculate accurately`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val fourPlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "P2", isAi = false),
      PlayerConfig(seatIndex = 2, color = PlayerColor.YELLOW, name = "P3", isAi = false),
      PlayerConfig(seatIndex = 3, color = PlayerColor.BLUE, name = "P4", isAi = false),
    )

    val initialCoins = repo.statsFlow.first().coins

    // 2nd place = 40 coins + First Opening (+15)
    val second = repo.recordMatchResult(
      players = fourPlayers,
      winningColors = listOf(PlayerColor.GREEN),
      totalTurns = 25,
      humanCaptures = 1,
      humanSixes = 2,
      isOnlineMatch = true,
      isQuickOnlineMatch = true,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 2,
      earnedFirstOpeningBonus = true,
      earnedFirstHomeBonus = false,
    )
    assertEquals(40, second.placementCoins)
    assertEquals(15, second.firstOpeningCoins)
    assertEquals(0, second.firstHomeCoins)
    assertEquals(55, second.totalCoins)

    // 3rd place = 10 coins (10% of winner) + First Home (+25)
    val third = repo.recordMatchResult(
      players = fourPlayers,
      winningColors = listOf(PlayerColor.YELLOW),
      totalTurns = 28,
      humanCaptures = 1,
      humanSixes = 1,
      isOnlineMatch = true,
      isQuickOnlineMatch = true,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 3,
      earnedFirstOpeningBonus = false,
      earnedFirstHomeBonus = true,
    )
    assertEquals(10, third.placementCoins)
    assertEquals(0, third.firstOpeningCoins)
    assertEquals(25, third.firstHomeCoins)
    assertEquals(35, third.totalCoins)

    // 1st place = 100 coins + First Opening (+15) + First Home (+25) = 140
    val first = repo.recordMatchResult(
      players = fourPlayers,
      winningColors = listOf(PlayerColor.RED),
      totalTurns = 21,
      humanCaptures = 3,
      humanSixes = 5,
      isOnlineMatch = true,
      isQuickOnlineMatch = true,
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 1,
      earnedFirstOpeningBonus = true,
      earnedFirstHomeBonus = true,
    )
    assertEquals(100, first.placementCoins)
    assertEquals(15, first.firstOpeningCoins)
    assertEquals(25, first.firstHomeCoins)
    assertEquals(140, first.totalCoins)

    val finalStats = repo.statsFlow.first()
    assertEquals(initialCoins + 55 + 35 + 140, finalStats.coins)
    assertEquals(3, finalStats.quickOnlinePodiums)
  }

  @Test
  fun `daily missions track progress claim once and reset on new day`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val today = MatchRewardCalculator.currentDayKey()
    val yesterday = "2020-01-01"

    // Seed old day progress first to verify day-rollover resets it
    repo.recordDailyMissionEvent(
      dayKey = yesterday,
      isEligibleForActionMissions = true,
      sixesDelta = 5,
      capturesDelta = 4,
      homeDelta = 4,
    )

    // Now reading today's stats must show 0 progress across all missions
    val freshToday = repo.statsFlow.first()
    assertEquals(today, freshToday.dailyMissionDayKey)
    assertTrue(freshToday.dailyProgressForAll(today).all { it.current == 0 && !it.claimed })

    // Action mission events from Friends Online must be ignored when ineligible
    repo.recordDailyMissionEvent(
      dayKey = today,
      isEligibleForActionMissions = false,
      sixesDelta = 3,
      capturesDelta = 2,
      homeDelta = 2,
    )
    assertTrue(repo.statsFlow.first().dailyProgressForAll(today).all { it.current == 0 })

    // Eligible events increment ROLL_SIX_5, CAPTURE_OPPONENT_4, REACH_HOME_4
    repo.recordDailyMissionEvent(
      dayKey = today,
      isEligibleForActionMissions = true,
      sixesDelta = 5,
      capturesDelta = 2,
      homeDelta = 4,
    )
    val afterActions = repo.statsFlow.first()
    val rollSix = afterActions.dailyProgressForAll(today).first { it.type == DailyMissionType.ROLL_SIX_5 }
    val capture = afterActions.dailyProgressForAll(today).first { it.type == DailyMissionType.CAPTURE_OPPONENT_4 }
    val reachHome = afterActions.dailyProgressForAll(today).first { it.type == DailyMissionType.REACH_HOME_4 }
    assertTrue(rollSix.canClaim)
    assertFalse(capture.canClaim)
    assertTrue(reachHome.canClaim)

    // Claim ROLL_SIX_5 once; unlocks Lucky Six badge + base coins, duplicate claim yields 0
    val coinsBeforeClaim = afterActions.coins
    val claimResult = repo.claimDailyMissionRewardWithDetails(DailyMissionType.ROLL_SIX_5, dayKey = today)
    assertEquals(DailyMissionType.ROLL_SIX_5.rewardCoins, claimResult.coinsAwarded)
    assertEquals(ProfileBadge.LUCKY_SIX, claimResult.unlockedBadge)
    val duplicateReward = repo.claimDailyMissionReward(DailyMissionType.ROLL_SIX_5, dayKey = today)
    assertEquals(0, duplicateReward)
    val afterClaimStats = repo.statsFlow.first()
    assertEquals(coinsBeforeClaim + DailyMissionType.ROLL_SIX_5.rewardCoins, afterClaimStats.coins)
    assertTrue(ProfileBadge.LUCKY_SIX.id in afterClaimStats.unlockedBadges)
    assertEquals(ProfileBadge.LUCKY_SIX.id, afterClaimStats.equippedBadgeId)

    // Quick Online matches increment PLAY_QUICK_ONLINE_2 and WIN_ONLINE_3, whereas Friends does not
    val quickPlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Opponent", isAi = false),
    )
    repo.recordMatchResult(
      players = quickPlayers,
      winningColors = listOf(PlayerColor.RED),
      totalTurns = 18,
      humanCaptures = 1,
      humanSixes = 2,
      isOnlineMatch = true,
      isQuickOnlineMatch = false, // Friends room
      localPlayerColor = PlayerColor.RED,
      localPlayerRank = 1,
      dayKey = today,
    )
    val afterFriends = repo.statsFlow.first()
    assertEquals(0, afterFriends.dailyProgressForAll(today).first { it.type == DailyMissionType.WIN_ONLINE_3 }.current)
    assertEquals(0, afterFriends.dailyProgressForAll(today).first { it.type == DailyMissionType.PLAY_QUICK_ONLINE_2 }.current)

    repeat(2) {
      repo.recordMatchResult(
        players = quickPlayers,
        winningColors = listOf(PlayerColor.RED),
        totalTurns = 18,
        humanCaptures = 1,
        humanSixes = 2,
        isOnlineMatch = true,
        isQuickOnlineMatch = true,
        localPlayerColor = PlayerColor.RED,
        localPlayerRank = 1,
        dayKey = today,
      )
    }
    val afterQuickTwo = repo.statsFlow.first()
    val playQuick = afterQuickTwo.dailyProgressForAll(today).first { it.type == DailyMissionType.PLAY_QUICK_ONLINE_2 }
    val winOnline = afterQuickTwo.dailyProgressForAll(today).first { it.type == DailyMissionType.WIN_ONLINE_3 }
    assertEquals(2, playQuick.current)
    assertTrue(playQuick.canClaim)
    assertEquals(2, winOnline.current)
    assertFalse(winOnline.canClaim)

    // Spending coins in the new Dice/Token shop succeeds and equips the purchased style
    val purchased = repo.purchaseOrEquipItem("dice_neon", cost = 200, category = ShopCategory.DICE)
    assertTrue(purchased)
    assertEquals("dice_neon", repo.statsFlow.first().equippedDiceTheme)
  }

  @Test
  fun `daily quests unlock custom token skins, profile badges, grand chest, and board themes switch freely`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    val today = MatchRewardCalculator.currentDayKey()

    // Board Theme Selection Menu skins (Classic Wood, Futuristic Neon, Candy) are selectable at 0 cost
    val coinsBeforeThemes = repo.statsFlow.first().coins
    listOf("board_classic_wood", "board_futuristic_neon", "board_candy").forEach { themeId ->
      val ok = repo.purchaseOrEquipItem(themeId, cost = 0, category = ShopCategory.BOARD)
      assertTrue(ok)
      assertEquals(themeId, repo.statsFlow.first().equippedBoardTheme)
    }
    assertEquals(coinsBeforeThemes, repo.statsFlow.first().coins)

    // Complete all action quests & Quick Online quests today
    repo.recordDailyMissionEvent(
      dayKey = today,
      isEligibleForActionMissions = true,
      sixesDelta = 5,
      capturesDelta = 4,
      homeDelta = 4,
    )
    val quickPlayers = listOf(
      PlayerConfig(seatIndex = 0, color = PlayerColor.RED, name = "You", isAi = false),
      PlayerConfig(seatIndex = 1, color = PlayerColor.GREEN, name = "Opponent", isAi = false),
    )
    repeat(3) {
      repo.recordMatchResult(
        players = quickPlayers,
        winningColors = listOf(PlayerColor.RED),
        totalTurns = 16,
        humanCaptures = 1,
        humanSixes = 2,
        isOnlineMatch = true,
        isQuickOnlineMatch = true,
        localPlayerColor = PlayerColor.RED,
        localPlayerRank = 1,
        dayKey = today,
      )
    }

    // Cannot claim Grand Bonus before claiming all 5 quests
    assertEquals(0, repo.claimDailyGrandBonus(dayKey = today).coinsAwarded)

    val captureResult = repo.claimDailyMissionRewardWithDetails(DailyMissionType.CAPTURE_OPPONENT_4, dayKey = today)
    assertEquals("token_candy_swirl", captureResult.unlockedSkinId)

    val winResult = repo.claimDailyMissionRewardWithDetails(DailyMissionType.WIN_ONLINE_3, dayKey = today)
    assertEquals("token_celestial_lotus", winResult.unlockedSkinId)

    repo.claimDailyMissionRewardWithDetails(DailyMissionType.ROLL_SIX_5, dayKey = today)
    repo.claimDailyMissionRewardWithDetails(DailyMissionType.REACH_HOME_4, dayKey = today)
    repo.claimDailyMissionRewardWithDetails(DailyMissionType.PLAY_QUICK_ONLINE_2, dayKey = today)

    // All 5 quests claimed -> Daily Master Chest unlocks Quest Sovereign badge + coins
    assertTrue(repo.statsFlow.first().canClaimDailyGrandBonus)
    val grandResult = repo.claimDailyGrandBonus(dayKey = today)
    assertEquals(DailyQuestConstants.GRAND_CHEST_BASE_COINS, grandResult.coinsAwarded)
    assertEquals(ProfileBadge.QUEST_LEGEND, grandResult.unlockedBadge)

    val afterAll = repo.statsFlow.first()
    assertTrue("token_candy_swirl" in afterAll.unlockedItems)
    assertTrue("token_celestial_lotus" in afterAll.unlockedItems)
    assertTrue(ProfileBadge.LUCKY_SIX.id in afterAll.unlockedBadges)
    assertTrue(ProfileBadge.HOMEBOUND_ACE.id in afterAll.unlockedBadges)
    assertTrue(ProfileBadge.ARENA_VETERAN.id in afterAll.unlockedBadges)
    assertTrue(ProfileBadge.QUEST_LEGEND.id in afterAll.unlockedBadges)
    assertEquals(ProfileBadge.QUEST_LEGEND.id, afterAll.equippedBadgeId)
    assertTrue(afterAll.dailyQuestStreak >= 1)

    // Can equip any unlocked token skin & profile badge
    assertTrue(repo.purchaseOrEquipItem("token_celestial_lotus", cost = 0, category = ShopCategory.TOKEN))
    assertEquals("token_celestial_lotus", repo.statsFlow.first().equippedTokenStyle)
    repo.equipProfileBadge(ProfileBadge.ARENA_VETERAN.id)
    assertEquals(ProfileBadge.ARENA_VETERAN.id, repo.statsFlow.first().equippedBadgeId)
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

    // Reload from disk with a new repository instance to verify JSON round-trip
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
    // 6-player cup creates an 8-slot bracket with 2 BYEs advancing automatically to Semifinals
    val sixSetup = TournamentSetupState(participantCount = 6, tokensPerPlayer = 1)
    val sixBracket = TournamentEngine.createBracket(sixSetup)
    assertEquals(8, sixBracket.bracketSize)
    assertEquals(3, sixBracket.totalRounds)
    assertEquals(2, sixBracket.rounds[0].count { it.isBye })
    assertEquals(2, sixBracket.rounds[0].count { !it.isBye })
    // Both BYE winners already placed into Semifinal slots
    assertTrue(sixBracket.rounds[1].any { it.playerA != null || it.playerB != null })

    // Full 8-player knockout cup simulated end-to-end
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
  fun `player profile customization persists extended avatar icons player name and custom dice skins`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()

    // Verify all starter dice skins (Ivory, Slate, Walnut) are unlocked and switchable at 0 cost
    val initialCoins = repo.statsFlow.first().coins
    listOf("dice_slate", "dice_walnut", "dice_ivory").forEach { diceId ->
      assertTrue(repo.purchaseOrEquipItem(diceId, cost = 0, category = ShopCategory.DICE))
      assertEquals(diceId, repo.statsFlow.first().equippedDiceTheme)
    }
    assertEquals(initialCoins, repo.statsFlow.first().coins)

    // Verify extended custom avatar IDs (0..11) and custom player name persist cleanly
    repo.updateProfile(name = "  Grandmaster Aria  ", avatarId = 9)
    val afterProfile = repo.statsFlow.first()
    assertEquals("Grandmaster Aria", afterProfile.profileName)
    assertEquals(9, afterProfile.avatarId)

    // Verify out-of-range avatar ID clamps cleanly to MAX_AVATAR_ID (11)
    repo.updateProfile(name = "Ace", avatarId = 99)
    assertEquals(11, repo.statsFlow.first().avatarId)

    // Verify unlocking and equipping a paid custom dice skin deducts coins once and persists
    assertTrue(repo.purchaseOrEquipItem("dice_ruby", cost = 140, category = ShopCategory.DICE))
    val afterDice = repo.statsFlow.first()
    assertEquals("dice_ruby", afterDice.equippedDiceTheme)
    assertEquals(initialCoins - 140, afterDice.coins)
    assertTrue("dice_ruby" in afterDice.unlockedItems)
  }

  @Test
  fun `cloud profile merge restores fresh installs and preserves active local progress`() = runBlocking {
    val context = ApplicationProvider.getApplicationContext<Context>()
    val repo = LudoStatsRepository(context)
    repo.resetStats()
    repo.updateProfile(name = "Player 1", avatarId = 0)
    val localBefore = repo.statsFlow.first()
    val cloudCoins = localBefore.coins + 2500

    val cloud = UserProfile(
      userId = "uid_cloud_1",
      displayName = "RoyaleStar",
      avatarId = 10,
      coins = cloudCoins,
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

    // On a fresh device (gamesPlayed == 0), cloud stats, coins, profile, and cosmetics restore
    repo.mergeCloudProfile(cloud)
    val restored = repo.statsFlow.first()
    assertEquals("RoyaleStar", restored.profileName)
    assertEquals(10, restored.avatarId)
    assertEquals(cloudCoins, restored.coins)
    assertEquals(15, restored.gamesPlayed)
    assertEquals(9, restored.gamesWon)
    assertEquals("board_futuristic_neon", restored.equippedBoardTheme)
    assertEquals("dice_walnut", restored.equippedDiceTheme)
    assertEquals("token_cyber_neon", restored.equippedTokenStyle)
    assertEquals(ProfileBadge.LUCKY_SIX.id, restored.equippedBadgeId)
    assertEquals(4, restored.dailyQuestStreak)
    assertTrue("token_cyber_neon" in restored.unlockedItems)

    // Once local games exist (gamesPlayed > 0), only unlocked items/badges merge monotonically
    val staleCloud = cloud.copy(
      displayName = "OldName",
      coins = 100,
      gamesPlayed = 2,
      unlockedItems = listOf("token_candy_swirl"),
      unlockedBadges = listOf(ProfileBadge.ARENA_VETERAN.id),
    )
    repo.mergeCloudProfile(staleCloud)
    val afterSecondMerge = repo.statsFlow.first()
    assertEquals("RoyaleStar", afterSecondMerge.profileName)
    assertEquals(cloudCoins, afterSecondMerge.coins)
    assertEquals(15, afterSecondMerge.gamesPlayed)
    assertTrue("token_candy_swirl" in afterSecondMerge.unlockedItems)
    assertTrue(ProfileBadge.ARENA_VETERAN.id in afterSecondMerge.unlockedBadges)
  }
}

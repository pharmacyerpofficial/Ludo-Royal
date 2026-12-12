package com.example

import android.content.Context
import androidx.test.core.app.ApplicationProvider
import com.example.data.CoinEconomyCatalog
import com.example.data.DailyMissionType
import com.example.data.DailyQuestConstants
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

    // Offline human win -> local stats increment, 0 Coins, 0 trophies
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
    assertEquals(1, afterOfflineWin.gamesPlayed)
    assertEquals(1, afterOfflineWin.gamesWon)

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
    listOf("board_classic_wood", "board_futuristic_neon", "board_candy").forEach { themeId ->
      assertTrue(repo.equipCosmeticLocally(themeId, ShopCategory.BOARD))
      assertEquals(themeId, repo.statsFlow.first().equippedBoardTheme)
    }

    // Extended custom avatar IDs (0..11) and custom player name persist cleanly
    repo.updateProfile(name = "  Grandmaster Aria  ", avatarId = 9)
    val afterProfile = repo.statsFlow.first()
    assertEquals("Grandmaster Aria", afterProfile.profileName)
    assertEquals(9, afterProfile.avatarId)

    repo.updateProfile(name = "Ace", avatarId = 99)
    assertEquals(11, repo.statsFlow.first().avatarId)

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
}

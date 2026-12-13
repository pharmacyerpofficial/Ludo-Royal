package com.example

import com.example.game.AiDifficulty
import com.example.game.BoardGeometry
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoAi
import com.example.game.LudoEngine
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
import com.example.game.TokenState
import com.example.game.WinCondition
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.random.Random

class LudoEngineTest {

  @Test
  fun `board geometry has 52 unique main track cells and 8 safe indices`() {
    assertEquals(52, BoardGeometry.MAIN_TRACK_CELLS.size)
    assertEquals(52, BoardGeometry.MAIN_TRACK_CELLS.toSet().size)
    assertEquals(8, BoardGeometry.SAFE_TRACK_INDICES.size)
  }

  @Test
  fun `needOneOrSixToLeaveHome allows 1 and 6 and tokensPerPlayer scales token count`() {
    val rules = LudoRules(needSixToLeaveHome = false, needOneOrSixToLeaveHome = true, tokensPerPlayer = 2)
    val players = LudoEngine.buildPlayers(MatchConfig(playerCount = 2, rules = rules))
    val tokens = LudoEngine.initialTokens(players, rules.tokensPerPlayer)

    assertEquals(2, tokens[PlayerColor.RED]!!.size)
    assertEquals(listOf(0, 1), LudoEngine.legalTokenIds(tokens, PlayerColor.RED, 1, rules, players))
    assertEquals(listOf(0, 1), LudoEngine.legalTokenIds(tokens, PlayerColor.RED, 6, rules, players))
    assertTrue(LudoEngine.legalTokenIds(tokens, PlayerColor.RED, 3, rules, players).isEmpty())
  }

  @Test
  fun `needSixToCapture and back 10 steps capture penalty work accurately`() {
    val rules = LudoRules(
      captureMode = CaptureMode.NORMAL,
      needSixToCapture = true,
      capturePenalty = CapturePenalty.BACK_10_STEPS,
    )
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()

    // Yellow at progress 40 -> track (26+40)%52 = 14
    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 40),
      TokenState(1, PlayerColor.YELLOW, progress = -1),
      TokenState(2, PlayerColor.YELLOW, progress = -1),
      TokenState(3, PlayerColor.YELLOW, progress = -1),
    )
    // Red at progress 10 -> rolling 4 lands on 14 without a 6 (no capture)
    // Red at progress 8 -> rolling 6 lands on 14 with a 6 (captures, sending Yellow 40 -> 30)
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 10),
      TokenState(1, PlayerColor.RED, progress = 8),
      TokenState(2, PlayerColor.RED, progress = -1),
      TokenState(3, PlayerColor.RED, progress = -1),
    )

    val (afterFour, outcomeFour) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 4, rules, players)
    assertTrue(outcomeFour.capturedTokens.isEmpty())
    assertEquals(40, afterFour[PlayerColor.YELLOW]!![0].progress)

    val (afterSix, outcomeSix) = LudoEngine.applyMove(tokens, PlayerColor.RED, 1, 6, rules, players)
    assertEquals(1, outcomeSix.capturedTokens.size)
    assertEquals(30, afterSix[PlayerColor.YELLOW]!![0].progress)
  }

  @Test
  fun `forced capture and disabled capture behave as configured`() {
    val forcedRules = LudoRules(captureMode = CaptureMode.FORCED)
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(forcedRules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()

    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 28), // track 2
      TokenState(1, PlayerColor.YELLOW, -1),
      TokenState(2, PlayerColor.YELLOW, -1),
      TokenState(3, PlayerColor.YELLOW, -1),
    )
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 0), // +2 -> track 2 (capture!)
      TokenState(1, PlayerColor.RED, progress = 10),
      TokenState(2, PlayerColor.RED, -1),
      TokenState(3, PlayerColor.RED, -1),
    )

    assertEquals(listOf(0), LudoEngine.legalTokenIds(tokens, PlayerColor.RED, 2, forcedRules, players))

    val disabledRules = LudoRules(captureMode = CaptureMode.DISABLED)
    val (afterMove, outcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 2, disabledRules, players)
    assertTrue(outcome.capturedTokens.isEmpty())
    assertEquals(28, afterMove[PlayerColor.YELLOW]!![0].progress)
  }

  @Test
  fun `extra turn flags for six, capture, and center are respected independently`() {
    val rules = LudoRules(
      extraTurnOnSix = false,
      extraTurnOnCapture = false,
      extraTurnOnCenter = false,
    )
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()

    // Rolling 6 gives no bonus
    val (_, sixOutcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 6, rules, players)
    assertFalse(sixOutcome.earnedBonusTurn)

    // Reaching center gives no bonus
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 54),
      TokenState(1, PlayerColor.RED, -1),
      TokenState(2, PlayerColor.RED, -1),
      TokenState(3, PlayerColor.RED, -1),
    )
    val (_, goalOutcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 2, rules, players)
    assertTrue(goalOutcome.reachedGoal)
    assertFalse(goalOutcome.earnedBonusTurn)
  }

  @Test
  fun `stacked tokens move together when enabled`() {
    val rules = LudoRules(stackedTokensMoveTogether = true)
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()

    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 12),
      TokenState(1, PlayerColor.RED, progress = 12),
      TokenState(2, PlayerColor.RED, progress = 5),
      TokenState(3, PlayerColor.RED, progress = -1),
    )

    val (afterMove, outcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 4, rules, players)
    assertEquals(listOf(0, 1), outcome.movedTokenIds)
    assertEquals(16, afterMove[PlayerColor.RED]!![0].progress)
    assertEquals(16, afterMove[PlayerColor.RED]!![1].progress)
    assertEquals(5, afterMove[PlayerColor.RED]!![2].progress)
  }

  @Test
  fun `team mode 2v2 prevents friendly capture and blocking and wins only when both partners finish`() {
    val rules = LudoRules(teamMode = true, blockingEnabled = true, tokensPerPlayer = 2)
    val config = MatchConfig(playerCount = 4, rules = rules)
    val players = LudoEngine.buildPlayers(config)
    val tokens = LudoEngine.initialTokens(players, rules.tokensPerPlayer).toMutableMap()

    // Seat 0 (Red, team 0) & Seat 2 (Yellow, team 0) are partners!
    // Yellow puts both tokens at track 2 (progress 28). Red at progress 0 + 2 -> track 2.
    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 28),
      TokenState(1, PlayerColor.YELLOW, progress = 28),
    )
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 0),
      TokenState(1, PlayerColor.RED, progress = 54),
    )

    // Red is NOT blocked by teammate Yellow's 2 tokens and does NOT capture Yellow
    val (afterStep, stepOutcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 2, rules, players)
    assertTrue(stepOutcome.capturedTokens.isEmpty())
    assertEquals(28, afterStep[PlayerColor.YELLOW]!![0].progress)

    // Red finishing all tokens alone does NOT end team match while Yellow is unfinished
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 56),
      TokenState(1, PlayerColor.RED, progress = 54),
    )
    val (_, redFinishOnly) = LudoEngine.applyMove(tokens, PlayerColor.RED, 1, 2, rules, players)
    assertTrue(redFinishOnly.playerFinishedAllTokens)
    assertTrue(redFinishOnly.winningColors.isEmpty())

    // Now Yellow also finishes -> Team 0 (Red & Yellow) wins!
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 56),
      TokenState(1, PlayerColor.RED, progress = 56),
    )
    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 56),
      TokenState(1, PlayerColor.YELLOW, progress = 55),
    )
    val (_, teamWin) = LudoEngine.applyMove(
      tokens,
      PlayerColor.YELLOW,
      1,
      1,
      rules,
      players,
      finishedOrder = listOf(PlayerColor.RED),
    )
    assertEquals(listOf(PlayerColor.RED, PlayerColor.YELLOW), teamWin.winningColors)
  }

  @Test
  fun `last one standing continues until only one player remains unfinished`() {
    val rules = LudoRules(winCondition = WinCondition.LAST_ONE_STANDING, tokensPerPlayer = 2)
    val config = MatchConfig(playerCount = 3, rules = rules)
    val players = LudoEngine.buildPlayers(config)
    val tokens = LudoEngine.initialTokens(players, rules.tokensPerPlayer).toMutableMap()

    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 56),
      TokenState(1, PlayerColor.RED, progress = 55),
    )
    val (afterRed, redOut) = LudoEngine.applyMove(tokens, PlayerColor.RED, 1, 1, rules, players)
    assertTrue(redOut.playerFinishedAllTokens)
    assertTrue(redOut.winningColors.isEmpty()) // 2 players (Green, Yellow) still playing

    val updated = afterRed.toMutableMap()
    updated[PlayerColor.GREEN] = listOf(
      TokenState(0, PlayerColor.GREEN, progress = 56),
      TokenState(1, PlayerColor.GREEN, progress = 55),
    )
    val (_, greenOut) = LudoEngine.applyMove(
      updated,
      PlayerColor.GREEN,
      1,
      1,
      rules,
      players,
      finishedOrder = listOf(PlayerColor.RED),
    )
    assertEquals(listOf(PlayerColor.RED), greenOut.winningColors)
  }

  @Test
  fun `sendLeadTokenHome returns most advanced active token to yard`() {
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(LudoRules()))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 10),
      TokenState(1, PlayerColor.RED, progress = 42),
      TokenState(2, PlayerColor.RED, progress = 56),
      TokenState(3, PlayerColor.RED, progress = -1),
    )

    val (afterPenalty, sent) = LudoEngine.sendLeadTokenHome(tokens, PlayerColor.RED)
    assertEquals(1, sent?.id)
    assertEquals(-1, afterPenalty[PlayerColor.RED]!![1].progress)
    assertEquals(56, afterPenalty[PlayerColor.RED]!![2].progress)
  }

  @Test
  fun `blocking prevents opponent from passing two same-color tokens`() {
    val rules = LudoRules(blockingEnabled = true)
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()

    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 30), // track 4
      TokenState(1, PlayerColor.YELLOW, progress = 30), // track 4
      TokenState(2, PlayerColor.YELLOW, -1),
      TokenState(3, PlayerColor.YELLOW, -1),
    )
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 2),
      TokenState(1, PlayerColor.RED, progress = 10),
      TokenState(2, PlayerColor.RED, -1),
      TokenState(3, PlayerColor.RED, -1),
    )

    assertEquals(listOf(1), LudoEngine.legalTokenIds(tokens, PlayerColor.RED, 4, rules, players))
  }

  @Test
  fun `AI chooses valid die and token in two-dice mode`() {
    val rules = LudoRules(diceCount = 2)
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()
    tokens[PlayerColor.YELLOW] = listOf(
      TokenState(0, PlayerColor.YELLOW, progress = 54),
      TokenState(1, PlayerColor.YELLOW, progress = -1),
      TokenState(2, PlayerColor.YELLOW, progress = -1),
      TokenState(3, PlayerColor.YELLOW, progress = -1),
    )

    val (dieIdx, tokenId) = LudoAi.chooseDieAndToken(
      difficulty = AiDifficulty.HARD,
      tokens = tokens,
      players = players,
      aiColor = PlayerColor.YELLOW,
      remainingDice = listOf(3, 2),
      rules = rules,
      random = Random(1),
    )
    assertEquals(1, dieIdx)
    assertEquals(0, tokenId)
  }

  @Test
  fun `playerCount clamps to classic 2 to 4 players and uses classic board colors`() {
    val sixConfig = MatchConfig(playerCount = 6, rules = LudoRules())
    val players = LudoEngine.buildPlayers(sixConfig)
    assertEquals(4, players.size)
    assertEquals(PlayerColor.CLASSIC_COLORS.toSet(), players.map { it.color }.toSet())
    assertEquals(com.example.game.BoardLayout.CLASSIC_4, com.example.game.BoardLayout.forPlayerCount(4))
  }

  @Test
  fun `extended colors map cleanly to distinct board slots and track indices`() {
    val config = MatchConfig(
      playerCount = 4,
      seats = listOf(
        SeatConfig(0, isBot = false, name = "A", color = PlayerColor.PURPLE),
        SeatConfig(1, isBot = true, name = "B", color = PlayerColor.CYAN),
        SeatConfig(2, isBot = true, name = "C", color = PlayerColor.ORANGE),
        SeatConfig(3, isBot = true, name = "D", color = PlayerColor.PINK),
      ),
      rules = LudoRules(),
    )
    val players = LudoEngine.buildPlayers(config)
    val tokens = LudoEngine.initialTokens(players, tokensPerPlayer = 4)

    assertEquals(listOf(0, 1, 2, 3), players.map { it.boardSlot })
    assertEquals(listOf(PlayerColor.PURPLE, PlayerColor.CYAN, PlayerColor.ORANGE, PlayerColor.PINK), players.map { it.color })

    // Place each player's token 0 at progress 0 -> start track indices must be 0, 13, 26, 39
    val activeStarts = players.map { p ->
      tokens[p.color]!!.first().copy(progress = 0).mainTrackIndex()
    }
    assertEquals(listOf(0, 13, 26, 39), activeStarts)
  }

  @Test
  fun `single token mode wins when 1 pawn reaches home and promotes to chess piece`() {
    val rules = LudoRules(tokensPerPlayer = 1)
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(0, isBot = false, name = "You", color = PlayerColor.ORANGE),
        SeatConfig(1, isBot = true, name = "Bot", color = PlayerColor.PINK),
      ),
      rules = rules,
    )
    val players = LudoEngine.buildPlayers(config)
    assertEquals(listOf(0, 2), players.map { it.boardSlot })

    val tokens = LudoEngine.initialTokens(players, tokensPerPlayer = 1).toMutableMap()
    assertEquals(1, tokens[PlayerColor.ORANGE]!!.size)
    assertEquals(3.0f to 3.0f, BoardGeometry.yardTokenCenterForSlot(0, 0, tokensPerPlayer = 1))

    tokens[PlayerColor.ORANGE] = listOf(
      tokens[PlayerColor.ORANGE]!!.first().copy(progress = 54),
    )

    val (afterMove, outcome) = LudoEngine.applyMove(
      tokens = tokens,
      moverColor = PlayerColor.ORANGE,
      tokenId = 0,
      diceValue = 2,
      rules = rules,
      players = players,
      goalPromotion = com.example.game.ChessPromotion.QUEEN,
    )
    assertTrue(outcome.reachedGoal)
    assertTrue(outcome.playerFinishedAllTokens)
    assertEquals(listOf(PlayerColor.ORANGE), outcome.winningColors)
    assertEquals(com.example.game.ChessPromotion.QUEEN, outcome.promotedPiece)
    assertEquals(
      com.example.game.ChessPromotion.QUEEN,
      afterMove[PlayerColor.ORANGE]!!.first().promotedPiece,
    )
  }

  @Test
  fun `rolling 4 advances token by exactly 4 steps and 4 track cells`() {
    val rules = LudoRules()
    val players = LudoEngine.buildPlayers(twoPlayerRedYellow(rules))
    val tokens = LudoEngine.initialTokens(players).toMutableMap()
    tokens[PlayerColor.RED] = listOf(
      TokenState(0, PlayerColor.RED, progress = 0, boardSlot = 0),
      TokenState(1, PlayerColor.RED, progress = -1, boardSlot = 0),
      TokenState(2, PlayerColor.RED, progress = -1, boardSlot = 0),
      TokenState(3, PlayerColor.RED, progress = -1, boardSlot = 0),
    )

    val (afterFour, outcome) = LudoEngine.applyMove(tokens, PlayerColor.RED, 0, 4, rules, players)
    assertEquals(0, outcome.fromProgress)
    assertEquals(4, outcome.toProgress)
    assertEquals(4, afterFour[PlayerColor.RED]!!.first().progress)
    assertEquals(4, afterFour[PlayerColor.RED]!!.first().mainTrackIndex())
  }

  @Test
  fun `league system progresses from Bronze III through Conqueror based on quick online stats`() {
    val fresh = com.example.data.LudoStats()
    val freshLeague = fresh.leagueProgress
    assertEquals(0, freshLeague.trophies)
    assertEquals("Bronze III", freshLeague.currentTier.title)
    assertEquals("Bronze II", freshLeague.nextTier?.title)

    val offlineOnly = com.example.data.LudoStats(
      gamesPlayed = 25,
      gamesWon = 20,
      totalCaptures = 50,
      totalSixes = 80,
      bestWinStreak = 10,
      hardWins = 15,
    )
    assertEquals(0, offlineOnly.leagueTrophies)
    assertEquals("Bronze III", offlineOnly.leagueProgress.currentTier.title)

    val rising = com.example.data.LudoStats(
      quickOnlinePlayed = 4,
      quickOnlineWins = 3,
      quickOnlinePodiums = 4,
      quickOnlineCaptures = 8,
      quickOnlineBestStreak = 2,
    )
    // 3*40 + 4*12 + 4*10 + 8*4 + 2*15 = 120 + 48 + 40 + 32 + 30 = 270 -> Silver II (220..299)
    assertEquals(270, rising.leagueTrophies)
    assertEquals("Silver II", rising.leagueProgress.currentTier.title)

    val legend = com.example.data.LudoStats(
      quickOnlinePlayed = 100,
      quickOnlineWins = 80,
      quickOnlinePodiums = 90,
      quickOnlineCaptures = 300,
      quickOnlineBestStreak = 20,
    )
    assertEquals("Conqueror", legend.leagueProgress.currentTier.title)
    assertEquals(null, legend.leagueProgress.nextTier)
    assertEquals(1f, legend.leagueProgress.progressFraction)
  }

  @Test
  fun `reaching goal without explicit pawn promotion leaves promotedPiece null and preserves seat styles`() {
    val rules = LudoRules(tokensPerPlayer = 1)
    val config = MatchConfig(
      playerCount = 2,
      seats = listOf(
        SeatConfig(0, isBot = false, name = "PawnPlayer", color = PlayerColor.RED, tokenStyleId = "token_chess_pawn"),
        SeatConfig(1, isBot = false, name = "RingPlayer", color = PlayerColor.GREEN, tokenStyleId = "token_classic"),
      ),
      rules = rules,
    )
    val players = LudoEngine.buildPlayers(config)
    assertEquals("token_chess_pawn", players[0].tokenStyleId)
    assertEquals("token_classic", players[1].tokenStyleId)

    val tokens = LudoEngine.initialTokens(players, tokensPerPlayer = 1).toMutableMap()
    tokens[PlayerColor.GREEN] = listOf(tokens[PlayerColor.GREEN]!!.first().copy(progress = 54))

    val (afterGoal, outcome) = LudoEngine.applyMove(
      tokens = tokens,
      moverColor = PlayerColor.GREEN,
      tokenId = 0,
      diceValue = 2,
      rules = rules,
      players = players,
      goalPromotion = null,
    )
    assertTrue(outcome.reachedGoal)
    assertEquals(null, outcome.promotedPiece)
    assertEquals(null, afterGoal[PlayerColor.GREEN]!!.first().promotedPiece)
  }

  private fun twoPlayerRedYellow(rules: LudoRules) = MatchConfig(
    playerCount = 2,
    seats = listOf(
      SeatConfig(0, isBot = false, name = "You", color = PlayerColor.RED),
      SeatConfig(1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Bot", color = PlayerColor.YELLOW),
    ),
    rules = rules,
  )
}

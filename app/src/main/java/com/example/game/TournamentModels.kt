package com.example.game

import com.example.data.MatchReplay
import com.example.data.MatchReplayCodec
import com.example.data.ReplayEventType
import com.example.data.ReplayFrame
import kotlin.random.Random

data class TournamentParticipant(
  val id: String,
  val seed: Int,
  val name: String,
  val isBot: Boolean,
  val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
  val preferredColor: PlayerColor = PlayerColor.RED,
  val tokenStyleId: String = "token_classic",
)

data class TournamentMatchNode(
  val matchId: String,
  val roundIndex: Int,
  val slotInRound: Int,
  val roundLabel: String,
  val playerA: TournamentParticipant? = null,
  val playerB: TournamentParticipant? = null,
  val winner: TournamentParticipant? = null,
  val loser: TournamentParticipant? = null,
  val isBye: Boolean = false,
  val wasSimulated: Boolean = false,
  val turnsPlayed: Int = 0,
  val capturesCount: Int = 0,
) {
  val isReadyToPlay: Boolean
    get() = winner == null && !isBye && playerA != null && playerB != null

  val isBotVsBot: Boolean
    get() = playerA?.isBot == true && playerB?.isBot == true

  val isCompleted: Boolean
    get() = winner != null
}

data class TournamentSetupState(
  val participantCount: Int = 8,
  val tokensPerPlayer: Int = 2,
  val participants: List<TournamentParticipant> = TournamentEngine.defaultParticipants(),
)

data class TournamentState(
  val tournamentId: String,
  val title: String = "Royale Knockout Cup",
  val participantCount: Int,
  val tokensPerPlayer: Int,
  val bracketSize: Int,
  val totalRounds: Int,
  val participants: List<TournamentParticipant>,
  val rounds: List<List<TournamentMatchNode>>,
  val activeMatchId: String? = null,
  val champion: TournamentParticipant? = null,
  val runnerUp: TournamentParticipant? = null,
) {
  val isFinished: Boolean
    get() = champion != null

  val nextPlayableMatch: TournamentMatchNode?
    get() = rounds.flatten().firstOrNull { it.isReadyToPlay }

  val completedMatchCount: Int
    get() = rounds.flatten().count { it.isCompleted && !it.isBye }

  val totalRealMatchCount: Int
    get() = participantCount - 1

  fun findMatch(matchId: String): TournamentMatchNode? =
    rounds.flatten().firstOrNull { it.matchId == matchId }
}

data class SimulatedTournamentMatchResult(
  val winner: TournamentParticipant,
  val turnsPlayed: Int,
  val capturesCount: Int,
  val replay: MatchReplay,
)

object TournamentEngine {

  fun defaultParticipants(): List<TournamentParticipant> = listOf(
    TournamentParticipant("p_1", 1, "Player 1", isBot = false, AiDifficulty.MEDIUM, PlayerColor.RED),
    TournamentParticipant("p_2", 2, "Jade Bot", isBot = true, AiDifficulty.MEDIUM, PlayerColor.GREEN),
    TournamentParticipant("p_3", 3, "Amber Bot", isBot = true, AiDifficulty.MEDIUM, PlayerColor.YELLOW),
    TournamentParticipant("p_4", 4, "Cobalt Bot", isBot = true, AiDifficulty.HARD, PlayerColor.BLUE),
    TournamentParticipant("p_5", 5, "Violet Bot", isBot = true, AiDifficulty.MEDIUM, PlayerColor.PURPLE),
    TournamentParticipant("p_6", 6, "Aqua Bot", isBot = true, AiDifficulty.EASY, PlayerColor.CYAN),
    TournamentParticipant("p_7", 7, "Blaze Bot", isBot = true, AiDifficulty.HARD, PlayerColor.ORANGE),
    TournamentParticipant("p_8", 8, "Rose Bot", isBot = true, AiDifficulty.MEDIUM, PlayerColor.PINK),
  )

  fun roundTitle(roundIndex: Int, totalRounds: Int): String = when {
    roundIndex == totalRounds - 1 -> "Grand Final"
    roundIndex == totalRounds - 2 -> "Semifinals"
    else -> "Quarterfinals"
  }

  private fun matchLabel(roundIndex: Int, slotInRound: Int, totalRounds: Int): String = when {
    roundIndex == totalRounds - 1 -> "Grand Final"
    roundIndex == totalRounds - 2 -> "Semifinal ${slotInRound + 1}"
    else -> "Quarterfinal ${slotInRound + 1}"
  }

  fun createBracket(
    setup: TournamentSetupState,
    shuffleSeeds: Boolean = false,
  ): TournamentState {
    val count = setup.participantCount.coerceIn(4, 8)
    val bracketSize = if (count <= 4) 4 else 8
    val totalRounds = if (bracketSize == 4) 2 else 3

    val selected = setup.participants.take(count).let { list ->
      if (shuffleSeeds) list.shuffled() else list
    }.mapIndexed { idx, p ->
      val fallbackName = if (p.isBot) p.preferredColor.botName else "Player ${idx + 1}"
      p.copy(
        seed = idx + 1,
        name = p.name.trim().ifEmpty { fallbackName }.take(16),
      )
    }

    val seededPairs = if (bracketSize == 4) {
      listOf(0 to 3, 1 to 2)
    } else {
      listOf(0 to 7, 3 to 4, 1 to 6, 2 to 5)
    }

    val rounds = MutableList(totalRounds) { rIdx ->
      val matchesInRound = bracketSize shr (rIdx + 1)
      MutableList(matchesInRound) { slot ->
        TournamentMatchNode(
          matchId = "R${rIdx}_M$slot",
          roundIndex = rIdx,
          slotInRound = slot,
          roundLabel = matchLabel(rIdx, slot, totalRounds),
        )
      }
    }

    seededPairs.forEachIndexed { slot, (idxA, idxB) ->
      val pA = selected.getOrNull(idxA)
      val pB = selected.getOrNull(idxB)
      val isBye = pA == null || pB == null
      val byeWinner = if (isBye) (pA ?: pB) else null
      rounds[0][slot] = rounds[0][slot].copy(
        playerA = pA,
        playerB = pB,
        winner = byeWinner,
        isBye = isBye,
      )
    }

    // Propagate any Round 0 BYE winners into Round 1
    rounds[0].forEach { node ->
      val w = node.winner
      if (w != null && totalRounds > 1) {
        val nextSlot = node.slotInRound / 2
        val target = rounds[1][nextSlot]
        rounds[1][nextSlot] = if (node.slotInRound % 2 == 0) {
          target.copy(playerA = w)
        } else {
          target.copy(playerB = w)
        }
      }
    }

    return TournamentState(
      tournamentId = "tourney_${System.currentTimeMillis()}",
      participantCount = count,
      tokensPerPlayer = setup.tokensPerPlayer.coerceIn(1, 4),
      bracketSize = bracketSize,
      totalRounds = totalRounds,
      participants = selected,
      rounds = rounds.map { it.toList() },
    )
  }

  fun buildMatchConfigForNode(
    node: TournamentMatchNode,
    tokensPerPlayer: Int,
    rulesTemplate: LudoRules = LudoRules.classic(),
  ): MatchConfig {
    val a = node.playerA ?: error("Missing Player A for ${node.matchId}")
    val b = node.playerB ?: error("Missing Player B for ${node.matchId}")
    val colorA = a.preferredColor
    val colorB = if (b.preferredColor != colorA) {
      b.preferredColor
    } else {
      PlayerColor.ALL_COLORS.first { it != colorA }
    }
    val seatA = SeatConfig(
      seatIndex = 0,
      isBot = a.isBot,
      difficulty = a.difficulty,
      name = a.name,
      color = colorA,
      tokenStyleId = a.tokenStyleId.ifBlank { "token_classic" },
    )
    val seatB = SeatConfig(
      seatIndex = 1,
      isBot = b.isBot,
      difficulty = b.difficulty,
      name = b.name,
      color = colorB,
      tokenStyleId = b.tokenStyleId.ifBlank { "token_classic" },
    )
    val tournamentRules = rulesTemplate.copy(
      tokensPerPlayer = tokensPerPlayer.coerceIn(1, 4),
      teamMode = false,
      winCondition = WinCondition.FIRST_TO_FINISH,
    )
    return MatchConfig(
      playerCount = 2,
      seats = listOf(seatA, seatB) + MatchConfig.defaultSeats().drop(2),
      rules = tournamentRules,
    )
  }

  fun recordMatchWinner(
    state: TournamentState,
    matchId: String,
    winner: TournamentParticipant,
    wasSimulated: Boolean,
    turnsPlayed: Int,
    capturesCount: Int,
  ): TournamentState {
    val target = state.findMatch(matchId) ?: return state
    val loser = when (winner.id) {
      target.playerA?.id -> target.playerB
      target.playerB?.id -> target.playerA
      else -> null
    }
    val mutableRounds = state.rounds.map { it.toMutableList() }.toMutableList()
    mutableRounds[target.roundIndex][target.slotInRound] = target.copy(
      winner = winner,
      loser = loser,
      wasSimulated = wasSimulated,
      turnsPlayed = turnsPlayed,
      capturesCount = capturesCount,
    )

    val isFinal = target.roundIndex == state.totalRounds - 1
    if (!isFinal) {
      val nextRound = target.roundIndex + 1
      val nextSlot = target.slotInRound / 2
      val nextNode = mutableRounds[nextRound][nextSlot]
      mutableRounds[nextRound][nextSlot] = if (target.slotInRound % 2 == 0) {
        nextNode.copy(playerA = winner)
      } else {
        nextNode.copy(playerB = winner)
      }
    }

    return state.copy(
      rounds = mutableRounds.map { it.toList() },
      activeMatchId = null,
      champion = if (isFinal) winner else state.champion,
      runnerUp = if (isFinal) loser else state.runnerUp,
    )
  }

  fun simulateMatchToCompletion(
    node: TournamentMatchNode,
    tokensPerPlayer: Int,
    rulesTemplate: LudoRules = LudoRules.classic(),
    boardThemeId: String = "board_classic",
    diceThemeId: String = "dice_ivory",
    tokenStyleId: String = "token_classic",
    maxTurns: Int = 500,
    random: Random = Random.Default,
  ): SimulatedTournamentMatchResult {
    val effectiveNode = node.copy(
      playerA = node.playerA?.let { p ->
        if (!p.isBot && p.tokenStyleId == "token_classic") p.copy(tokenStyleId = tokenStyleId.ifBlank { "token_classic" }) else p
      },
      playerB = node.playerB?.let { p ->
        if (!p.isBot && p.tokenStyleId == "token_classic") p.copy(tokenStyleId = tokenStyleId.ifBlank { "token_classic" }) else p
      },
    )
    val config = buildMatchConfigForNode(effectiveNode, tokensPerPlayer, rulesTemplate)
    val players = LudoEngine.buildPlayers(config)
    val rules = config.rules
    val layout = BoardLayout.forPlayerCount(players.size)
    var tokens = LudoEngine.initialTokens(players, rules.tokensPerPlayer, layout)
    var currentColor = players.first().color
    var finishedOrder = emptyList<PlayerColor>()
    var winningColors = emptyList<PlayerColor>()
    var turnCount = 1
    val capturesByPlayer = players.associate { it.color to 0 }.toMutableMap()
    val frames = mutableListOf(
      ReplayFrame(
        stepIndex = 0,
        turnNumber = 1,
        actorColor = currentColor,
        eventType = ReplayEventType.START,
        summary = "Tournament ${node.roundLabel}: ${players[0].name} vs ${players[1].name}",
        tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
        tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
        capturesByPlayer = capturesByPlayer.toMap(),
      ),
    )

    val diceCount = rules.diceCount.coerceIn(1, 2)
    while (winningColors.isEmpty() && turnCount <= maxTurns) {
      val mover = players.first { it.color == currentColor }
      var consecutiveSixes = 0
      var keepRolling = true

      while (keepRolling && winningColors.isEmpty()) {
        keepRolling = false
        val rolled = List(diceCount) { random.nextInt(1, 7) }
        val sixCount = rolled.count { it == 6 }
        if (sixCount > 0) consecutiveSixes++ else consecutiveSixes = 0

        frames += ReplayFrame(
          stepIndex = frames.size,
          turnNumber = turnCount,
          actorColor = currentColor,
          eventType = ReplayEventType.DICE_ROLL,
          diceValues = rolled,
          summary = "${mover.name} rolled ${rolled.joinToString(" & ")}",
          tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
          tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
          capturesByPlayer = capturesByPlayer.toMap(),
        )

        if (consecutiveSixes >= 3 && rules.threeSixesPenalty != ThreeSixesPenalty.NO_LIMIT) {
          if (rules.threeSixesPenalty == ThreeSixesPenalty.TOKEN_GOES_HOME) {
            val (nextTokens, sentToken) = LudoEngine.sendLeadTokenHome(tokens, currentColor)
            tokens = nextTokens
            if (sentToken != null) {
              frames += ReplayFrame(
                stepIndex = frames.size,
                turnNumber = turnCount,
                actorColor = currentColor,
                eventType = ReplayEventType.PENALTY,
                summary = "${mover.name} rolled three 6s — Lead token sent home",
                tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
                tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
                capturesByPlayer = capturesByPlayer.toMap(),
              )
            }
          }
          break
        }

        val remaining = rolled.toMutableList()
        var earnedBonus = sixCount > 0 && rules.extraTurnOnSix
        while (remaining.isNotEmpty() && winningColors.isEmpty()) {
          val usable = remaining.any { d ->
            LudoEngine.legalTokenIds(tokens, currentColor, d, rules, players).isNotEmpty()
          }
          if (!usable) break
          val (dieIdx, tokenId) = LudoAi.chooseDieAndToken(
            difficulty = mover.difficulty,
            tokens = tokens,
            players = players,
            aiColor = currentColor,
            remainingDice = remaining,
            rules = rules,
          )
          val dieVal = remaining.removeAt(dieIdx)
          val movingTok = tokens[currentColor]?.firstOrNull { it.id == tokenId }
          val fromProgress = movingTok?.progress ?: -1
          val goalPromotion = if (com.example.data.CoinEconomyCatalog.isChessPawnToken(mover.tokenStyleId) && movingTok != null) {
            val toProg = LudoEngine.targetProgress(movingTok.progress, dieVal, rules, movingTok.layout)
            if (toProg == movingTok.layout.goalProgress) {
              val used = tokens[currentColor].orEmpty().mapNotNull { it.promotedPiece }.toSet()
              val unused = ChessPromotion.entries.filter { it !in used }
              (unused.ifEmpty { ChessPromotion.entries.toList() }).random(random)
            } else {
              null
            }
          } else {
            null
          }
          val (nextTokens, outcome) = LudoEngine.applyMove(
            tokens = tokens,
            moverColor = currentColor,
            tokenId = tokenId,
            diceValue = dieVal,
            rules = rules,
            players = players,
            finishedOrder = finishedOrder,
            goalPromotion = goalPromotion,
          )
          tokens = nextTokens
          if (outcome.capturedTokens.isNotEmpty()) {
            capturesByPlayer[currentColor] = (capturesByPlayer[currentColor] ?: 0) + outcome.capturedTokens.size
          }
          if (outcome.playerFinishedAllTokens && currentColor !in finishedOrder) {
            finishedOrder = finishedOrder + currentColor
          }
          if (outcome.earnedBonusTurn) {
            earnedBonus = true
          }
          winningColors = outcome.winningColors
          frames += ReplayFrame(
            stepIndex = frames.size,
            turnNumber = turnCount,
            actorColor = currentColor,
            eventType = ReplayEventType.TOKEN_MOVE,
            diceValues = rolled,
            usedDieValue = dieVal,
            movedTokenIds = outcome.movedTokenIds,
            fromProgress = fromProgress,
            toProgress = outcome.toProgress,
            capturedTokens = outcome.capturedTokens,
            reachedGoal = outcome.reachedGoal,
            promotedPiece = outcome.promotedPiece,
            summary = buildMoveSummary(mover.name, tokenId, fromProgress, outcome, rules),
            tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
            tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
            capturesByPlayer = capturesByPlayer.toMap(),
          )
          if (outcome.winningColors.isNotEmpty() || outcome.playerFinishedAllTokens) break
        }

        val allDone = tokens[currentColor].orEmpty().all { it.isFinished }
        if (winningColors.isEmpty() && !allDone && earnedBonus) {
          keepRolling = true
        }
      }

      if (winningColors.isEmpty()) {
        currentColor = LudoEngine.nextActivePlayerColor(players, currentColor, tokens)
        turnCount++
      }
    }

    val standings = LudoEngine.computeStandings(
      players = players,
      tokens = tokens,
      capturesByPlayer = capturesByPlayer,
      finishedOrder = finishedOrder,
      winningColors = winningColors.ifEmpty {
        // Fallback tie-break if maxTurns reached
        listOf(
          LudoEngine.computeStandings(
            players = players,
            tokens = tokens,
            capturesByPlayer = capturesByPlayer,
            finishedOrder = finishedOrder,
            winningColors = emptyList(),
            rules = rules,
          ).first().player.color,
        )
      },
      rules = rules,
    )
    val resolvedWinners = winningColors.ifEmpty { listOf(standings.first().player.color) }
    val winnerPlayer = players.first { it.color == resolvedWinners.first() }
    val winnerParticipant = if (winnerPlayer.seatIndex == 0) node.playerA!! else node.playerB!!

    frames += ReplayFrame(
      stepIndex = frames.size,
      turnNumber = turnCount,
      actorColor = winnerPlayer.color,
      eventType = ReplayEventType.MATCH_END,
      summary = "${winnerParticipant.name} wins ${node.roundLabel} in $turnCount turns!",
      tokenProgressByColor = MatchReplayCodec.snapshotTokenProgress(tokens),
      tokenPromotionsByColor = MatchReplayCodec.snapshotTokenPromotions(tokens),
      capturesByPlayer = capturesByPlayer.toMap(),
    )

    val replay = MatchReplay(
      matchId = "sim_${node.matchId}_${System.currentTimeMillis()}",
      recordedAtMillis = System.currentTimeMillis(),
      modeLabel = "Tournament • ${node.roundLabel}",
      players = players,
      rules = rules,
      winningColors = resolvedWinners,
      standings = standings,
      totalTurns = turnCount,
      boardThemeId = boardThemeId,
      diceThemeId = diceThemeId,
      tokenStyleId = tokenStyleId,
      frames = frames,
    )

    return SimulatedTournamentMatchResult(
      winner = winnerParticipant,
      turnsPlayed = turnCount,
      capturesCount = capturesByPlayer.values.sum(),
      replay = replay,
    )
  }

  fun buildMoveSummary(
    moverName: String,
    tokenId: Int,
    fromProgress: Int,
    outcome: MoveOutcome,
    rules: LudoRules,
  ): String {
    val pieceNum = tokenId + 1
    return when {
      outcome.capturedTokens.isNotEmpty() -> {
        val victims = outcome.capturedTokens.joinToString(", ") { it.first.displayName }
        "$moverName (#$pieceNum) captured $victims!"
      }
      outcome.reachedGoal -> "$moverName moved #$pieceNum into the Goal!"
      fromProgress == -1 -> "$moverName entered the board with #$pieceNum"
      outcome.landedOnSafeSquare -> "$moverName moved #$pieceNum to a safe star"
      else -> "$moverName advanced #$pieceNum (${fromProgress + 1} -> ${outcome.toProgress + 1})"
    }
  }
}

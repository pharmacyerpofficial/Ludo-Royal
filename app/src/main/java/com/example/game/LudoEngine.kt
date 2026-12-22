package com.example.game

object LudoEngine {

  fun boardSlotsForCount(playerCount: Int): List<Int> = when (playerCount.coerceIn(2, 4)) {
    2 -> listOf(0, 2)
    3 -> listOf(0, 1, 2)
    else -> listOf(0, 1, 2, 3)
  }

  fun buildPlayers(config: MatchConfig): List<PlayerConfig> {
    val count = config.playerCount.coerceIn(2, 4)
    val allowedColors = PlayerColor.ALL_COLORS
    val slots = boardSlotsForCount(count)
    val seats = config.seats.take(count)
    val usedColors = mutableSetOf<PlayerColor>()
    val teamActive = config.rules.teamMode && LudoRules.isTeamModeSupported(count)

    return seats.mapIndexed { idx, seat ->
      val color = if (seat.color in allowedColors && seat.color !in usedColors) {
        seat.color
      } else {
        allowedColors.first { it !in usedColors }
      }
      usedColors += color
      val trimmed = seat.name.trim()
      val resolvedName = when {
        trimmed.isNotEmpty() -> trimmed
        seat.isBot -> color.botName
        else -> "Player ${idx + 1}"
      }
      // Alternating seats form teams: 2v2 for 4 players
      val teamId = if (teamActive) (idx % 2) else idx
      PlayerConfig(
        seatIndex = idx,
        color = color,
        name = resolvedName,
        isAi = seat.isBot,
        difficulty = seat.difficulty,
        teamId = teamId,
        active = true,
        boardSlot = slots[idx],
        tokenStyleId = seat.tokenStyleId.ifBlank { "token_classic" },
      )
    }
  }

  fun initialTokens(
    players: List<PlayerConfig>,
    tokensPerPlayer: Int = 4,
    layout: BoardLayout = BoardLayout.forPlayerCount(players.size),
  ): Map<PlayerColor, List<TokenState>> {
    val count = tokensPerPlayer.coerceIn(1, 4)
    return players.associate { player ->
      player.color to List(count) { id ->
        TokenState(
          id = id,
          color = player.color,
          progress = -1,
          layout = layout,
          boardSlot = player.boardSlot,
        )
      }
    }
  }

  fun canLeaveHome(diceValue: Int, rules: LudoRules): Boolean {
    return when {
      rules.needOneOrSixToLeaveHome -> diceValue == 1 || diceValue == 6
      rules.needSixToLeaveHome -> diceValue == 6
      else -> diceValue in 1..6
    }
  }

  fun targetProgress(
    fromProgress: Int,
    diceValue: Int,
    rules: LudoRules = LudoRules(),
    layout: BoardLayout = BoardLayout.CLASSIC_4,
  ): Int {
    if (fromProgress == -1) return 0
    val raw = fromProgress + diceValue
    return if (rules.exactRollToCenter) raw else raw.coerceAtMost(layout.goalProgress)
  }

  fun isTeammate(
    players: List<PlayerConfig>,
    a: PlayerColor,
    b: PlayerColor,
    rules: LudoRules,
  ): Boolean {
    if (a == b) return true
    if (!rules.teamMode || !LudoRules.isTeamModeSupported(players.size)) return false
    val pa = players.firstOrNull { it.color == a } ?: return false
    val pb = players.firstOrNull { it.color == b } ?: return false
    return pa.teamId == pb.teamId
  }

  fun isSquareBlockedFor(
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    moverColor: PlayerColor,
    trackIndex: Int,
    rules: LudoRules,
  ): Boolean {
    for ((otherColor, list) in tokens) {
      if (isTeammate(players, moverColor, otherColor, rules)) continue
      val count = list.count { it.mainTrackIndex() == trackIndex }
      if (count >= 2) return true
    }
    return false
  }

  fun isSafeTrackIndex(
    trackIndex: Int,
    rules: LudoRules,
    layout: BoardLayout = BoardLayout.CLASSIC_4,
  ): Boolean {
    return rules.safeStarSquares && trackIndex in BoardGeometry.safeTrackIndices(layout)
  }

  fun canTokenMoveBase(
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    token: TokenState,
    diceValue: Int,
    rules: LudoRules = LudoRules(),
  ): Boolean {
    if (diceValue !in 1..6) return false
    if (token.isFinished) return false
    val layout = token.layout

    if (token.isInYard) {
      if (!canLeaveHome(diceValue, rules)) return false
      if (rules.blockingEnabled) {
        val entryTrack = token.effectiveStartTrackIndex()
        if (isSquareBlockedFor(tokens, players, token.color, entryTrack, rules)) return false
      }
      return true
    }

    val rawTarget = token.progress + diceValue
    if (rules.exactRollToCenter && rawTarget > layout.goalProgress) return false

    val effectiveTarget = rawTarget.coerceAtMost(layout.goalProgress)
    if (rules.blockingEnabled) {
      for (step in (token.progress + 1)..effectiveTarget) {
        if (step in 0..layout.maxMainTrackProgress) {
          val trackIdx = (token.effectiveStartTrackIndex() + step) % layout.trackLength
          if (isSquareBlockedFor(tokens, players, token.color, trackIdx, rules)) return false
        }
      }
    }
    return true
  }

  fun legalTokenIds(
    tokens: Map<PlayerColor, List<TokenState>>,
    color: PlayerColor,
    diceValue: Int,
    rules: LudoRules = LudoRules(),
    players: List<PlayerConfig> = emptyList(),
  ): List<Int> {
    val baseLegal = tokens[color].orEmpty()
      .filter { canTokenMoveBase(tokens, players, it, diceValue, rules) }
      .map { it.id }

    if (baseLegal.size <= 1 || rules.captureMode != CaptureMode.FORCED) {
      return baseLegal
    }

    val capturingMoves = baseLegal.filter { id ->
      val (_, outcome) = applyMove(tokens, color, id, diceValue, rules, players)
      outcome.capturedTokens.isNotEmpty()
    }
    return capturingMoves.ifEmpty { baseLegal }
  }

  fun isForcedCaptureActive(
    tokens: Map<PlayerColor, List<TokenState>>,
    color: PlayerColor,
    diceValue: Int,
    rules: LudoRules,
    players: List<PlayerConfig> = emptyList(),
  ): Boolean {
    if (rules.captureMode != CaptureMode.FORCED) return false
    if (rules.needSixToCapture && diceValue != 6) return false
    val baseLegal = tokens[color].orEmpty()
      .filter { canTokenMoveBase(tokens, players, it, diceValue, rules) }
      .map { it.id }
    return baseLegal.any { id ->
      applyMove(tokens, color, id, diceValue, rules, players).second.capturedTokens.isNotEmpty()
    }
  }

  fun movingTokenGroupIds(
    tokens: Map<PlayerColor, List<TokenState>>,
    moverColor: PlayerColor,
    tokenId: Int,
    rules: LudoRules,
  ): List<Int> {
    val list = tokens[moverColor].orEmpty()
    val chosen = list.firstOrNull { it.id == tokenId } ?: return listOf(tokenId)
    if (!rules.stackedTokensMoveTogether || chosen.progress < 0 || chosen.isFinished) {
      return listOf(tokenId)
    }
    return list.filter { it.progress == chosen.progress }.map { it.id }
  }

  fun applyMove(
    tokens: Map<PlayerColor, List<TokenState>>,
    moverColor: PlayerColor,
    tokenId: Int,
    diceValue: Int,
    rules: LudoRules = LudoRules(),
    players: List<PlayerConfig> = emptyList(),
    finishedOrder: List<PlayerColor> = emptyList(),
    goalPromotion: ChessPromotion? = null,
  ): Pair<Map<PlayerColor, List<TokenState>>, MoveOutcome> {
    val moverList = tokens[moverColor] ?: error("Unknown player $moverColor")
    val token = moverList.firstOrNull { it.id == tokenId } ?: error("Unknown token $tokenId")
    val layout = token.layout
    require(canTokenMoveBase(tokens, players, token, diceValue, rules)) {
      "Illegal move for $moverColor token $tokenId at progress ${token.progress} with dice $diceValue"
    }

    val fromProgress = token.progress
    val toProgress = targetProgress(fromProgress, diceValue, rules, layout)
    val reachedGoal = toProgress == layout.goalProgress
    val resolvedPromotion = if (reachedGoal) goalPromotion else null
    val groupIds = movingTokenGroupIds(tokens, moverColor, tokenId, rules)

    val updatedTokens = tokens.mapValues { (_, list) ->
      list.map { it }.toMutableList()
    }.toMutableMap()

    groupIds.forEach { gid ->
      val idx = updatedTokens[moverColor]!!.indexOfFirst { it.id == gid }
      if (idx >= 0) {
        val currentTok = updatedTokens[moverColor]!![idx]
        updatedTokens[moverColor]!![idx] = currentTok.copy(
          progress = toProgress,
          promotedPiece = resolvedPromotion ?: currentTok.promotedPiece,
        )
      }
    }

    val representativeMoved = updatedTokens[moverColor]!!.first { it.id == tokenId }
    val landedTrackIdx = representativeMoved.mainTrackIndex()
    val landedOnSafe = landedTrackIdx != null && isSafeTrackIndex(landedTrackIdx, rules, layout)

    val captured = mutableListOf<Pair<PlayerColor, Int>>()
    val canCaptureThisMove = rules.captureMode != CaptureMode.DISABLED &&
      (!rules.needSixToCapture || diceValue == 6)

    if (canCaptureThisMove && landedTrackIdx != null && !landedOnSafe) {
      for ((otherColor, list) in updatedTokens) {
        if (isTeammate(players, moverColor, otherColor, rules)) continue
        for (i in list.indices) {
          val opp = list[i]
          if (opp.mainTrackIndex() == landedTrackIdx) {
            val newOppProgress = when (rules.capturePenalty) {
              CapturePenalty.RETURN_HOME -> -1
              CapturePenalty.BACK_10_STEPS -> (opp.progress - 10).coerceAtLeast(0)
            }
            list[i] = opp.copy(progress = newOppProgress, promotedPiece = null)
            captured += otherColor to opp.id
          }
        }
      }
    }

    val moverFinished = updatedTokens[moverColor]!!.all { it.isFinished }

    val updatedFinished = if (moverFinished && moverColor !in finishedOrder) {
      finishedOrder + moverColor
    } else {
      finishedOrder
    }

    val winningColors = evaluateWinners(
      players = players,
      tokens = updatedTokens,
      finishedOrder = updatedFinished,
      rules = rules,
      justFinishedColor = if (moverFinished) moverColor else null,
    )

    val bonusSix = diceValue == 6 && rules.extraTurnOnSix
    val bonusCap = captured.isNotEmpty() && rules.extraTurnOnCapture
    val bonusGoal = reachedGoal && rules.extraTurnOnCenter
    val earnedBonusTurn = winningColors.isEmpty() && !moverFinished && (bonusSix || bonusCap || bonusGoal)

    val outcome = MoveOutcome(
      moverColor = moverColor,
      movedTokenIds = groupIds,
      fromProgress = fromProgress,
      toProgress = toProgress,
      capturedTokens = captured,
      landedOnSafeSquare = landedOnSafe,
      reachedGoal = reachedGoal,
      earnedBonusTurn = earnedBonusTurn,
      playerFinishedAllTokens = moverFinished,
      winningColors = winningColors,
      promotedPiece = resolvedPromotion,
    )
    return updatedTokens.mapValues { it.value.toList() } to outcome
  }

  fun evaluateWinners(
    players: List<PlayerConfig>,
    tokens: Map<PlayerColor, List<TokenState>>,
    finishedOrder: List<PlayerColor>,
    rules: LudoRules,
    justFinishedColor: PlayerColor?,
  ): List<PlayerColor> {
    if (players.isEmpty()) {
      return if (justFinishedColor != null) listOf(justFinishedColor) else emptyList()
    }

    if (rules.teamMode && LudoRules.isTeamModeSupported(players.size)) {
      for (teamId in 0..1) {
        val teamPlayers = players.filter { it.teamId == teamId }
        if (teamPlayers.isNotEmpty() && teamPlayers.all { p ->
            tokens[p.color].orEmpty().all { it.isFinished }
          }
        ) {
          return teamPlayers.map { it.color }
        }
      }
      return emptyList()
    }

    return when (rules.winCondition) {
      WinCondition.FIRST_TO_FINISH -> {
        val winner = finishedOrder.firstOrNull() ?: justFinishedColor
        if (winner != null && tokens[winner].orEmpty().all { it.isFinished }) listOf(winner) else emptyList()
      }
      WinCondition.LAST_ONE_STANDING -> {
        val unfinished = players.filter { p -> tokens[p.color].orEmpty().any { !it.isFinished } }
        if (unfinished.size <= 1 && finishedOrder.isNotEmpty()) {
          listOf(finishedOrder.first())
        } else {
          emptyList()
        }
      }
    }
  }

  /**
   * Sends the player's most advanced active token on the board back to home yard (-1).
   */
  fun sendLeadTokenHome(
    tokens: Map<PlayerColor, List<TokenState>>,
    color: PlayerColor,
  ): Pair<Map<PlayerColor, List<TokenState>>, TokenState?> {
    val list = tokens[color].orEmpty()
    val lead = list.filter { it.progress in 0 until it.layout.goalProgress }.maxByOrNull { it.progress }
      ?: return tokens to null
    val updated = tokens.toMutableMap()
    updated[color] = list.map { if (it.id == lead.id) it.copy(progress = -1, promotedPiece = null) else it }
    return updated to lead
  }

  fun nextActivePlayerColor(
    players: List<PlayerConfig>,
    current: PlayerColor,
    tokens: Map<PlayerColor, List<TokenState>>,
    forfeitedColors: Set<PlayerColor> = emptySet(),
  ): PlayerColor {
    if (players.isEmpty()) return current
    val startIdx = players.indexOfFirst { it.color == current }.coerceAtLeast(0)
    for (offset in 1..players.size) {
      val candidate = players[(startIdx + offset) % players.size]
      if (candidate.color in forfeitedColors) continue
      val finished = tokens[candidate.color].orEmpty().all { it.isFinished }
      if (!finished) return candidate.color
    }
    return current
  }

  fun computeStandings(
    players: List<PlayerConfig>,
    tokens: Map<PlayerColor, List<TokenState>>,
    capturesByPlayer: Map<PlayerColor, Int>,
    finishedOrder: List<PlayerColor>,
    winningColors: List<PlayerColor>,
    rules: LudoRules,
  ): List<PlayerStanding> {
    val sorted = players.sortedWith(
      compareByDescending<PlayerConfig> { it.color in winningColors }
        .thenBy { p ->
          val idx = finishedOrder.indexOf(p.color)
          if (idx >= 0) idx else Int.MAX_VALUE
        }
        .thenByDescending { p -> tokens[p.color].orEmpty().count { it.isFinished } }
        .thenByDescending { p ->
          tokens[p.color].orEmpty().sumOf { if (it.progress < 0) 0 else it.progress + 1 }
        }
        .thenByDescending { capturesByPlayer[it.color] ?: 0 },
    )
    return sorted.mapIndexed { index, player ->
      val list = tokens[player.color].orEmpty()
      val finIdx = finishedOrder.indexOf(player.color)
      PlayerStanding(
        rank = index + 1,
        player = player,
        finishedCount = list.count { it.isFinished },
        totalTokens = rules.tokensPerPlayer,
        totalProgress = list.sumOf { if (it.progress < 0) 0 else it.progress + 1 },
        capturesMade = capturesByPlayer[player.color] ?: 0,
        finishedOrder = if (finIdx >= 0) finIdx + 1 else 0,
      )
    }
  }

  fun estimateWinChances(
    players: List<PlayerConfig>,
    tokens: Map<PlayerColor, List<TokenState>>,
    rules: LudoRules,
    winningColors: List<PlayerColor> = emptyList(),
  ): Map<PlayerColor, Int> {
    if (players.isEmpty()) return emptyMap()
    if (winningColors.isNotEmpty()) {
      val share = 100 / winningColors.size
      val rem = 100 - share * winningColors.size
      return players.associate { p ->
        val idx = winningColors.indexOf(p.color)
        val pct = if (idx >= 0) share + if (idx == 0) rem else 0 else 0
        p.color to pct
      }
    }

    val rawScores = players.associate { p ->
      val list = tokens[p.color].orEmpty()
      val baseScore = if (list.isEmpty()) {
        4.0
      } else {
        list.sumOf { tok ->
          when {
            tok.isFinished -> 16.0 + tok.layout.goalProgress * 1.45
            tok.isOnHomeStretch -> 13.0 + tok.progress * 1.18
            tok.isOnMainTrack -> 10.0 + tok.progress * 0.96
            else -> 4.5
          }
        } / list.size.toDouble()
      }
      p.color to baseScore
    }

    val adjusted = players.associate { p ->
      val own = rawScores[p.color] ?: 4.5
      val combined = if (rules.teamMode && LudoRules.isTeamModeSupported(players.size)) {
        val mate = players.firstOrNull { it.color != p.color && it.teamId == p.teamId }
        val mateScore = mate?.let { rawScores[it.color] } ?: own
        own * 0.7 + mateScore * 0.3
      } else {
        own
      }
      p.color to Math.pow(combined.coerceAtLeast(1.0), 1.35)
    }

    val totalWeight = adjusted.values.sum().coerceAtLeast(1e-6)
    val floors = mutableMapOf<PlayerColor, Int>()
    val remainders = mutableListOf<Pair<PlayerColor, Double>>()
    var sumFloors = 0
    for (p in players) {
      val exact = (adjusted[p.color] ?: 0.0) * 100.0 / totalWeight
      val fl = exact.toInt()
      floors[p.color] = fl
      sumFloors += fl
      remainders += p.color to (exact - fl)
    }
    var leftover = (100 - sumFloors).coerceAtLeast(0)
    remainders.sortedByDescending { it.second }.forEach { (color, _) ->
      if (leftover > 0) {
        floors[color] = (floors[color] ?: 0) + 1
        leftover--
      }
    }
    return floors
  }
}

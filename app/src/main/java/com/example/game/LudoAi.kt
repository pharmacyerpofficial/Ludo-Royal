package com.example.game

import kotlin.random.Random

object LudoAi {

  /**
   * Picks (dieIndex, tokenId) across all currently remaining dice in the turn.
   */
  fun chooseDieAndToken(
    difficulty: AiDifficulty,
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    aiColor: PlayerColor,
    remainingDice: List<Int>,
    rules: LudoRules = LudoRules(),
    random: Random = Random,
    shieldedColors: Set<PlayerColor> = emptySet(),
  ): Pair<Int, Int> {
    val candidates = mutableListOf<Pair<Int, Int>>() // (dieIndex, tokenId)
    remainingDice.forEachIndexed { dieIdx, dieVal ->
      val legalIds = LudoEngine.legalTokenIds(tokens, aiColor, dieVal, rules, players, shieldedColors)
      legalIds.forEach { tid -> candidates += dieIdx to tid }
    }
    require(candidates.isNotEmpty()) { "No legal moves for $aiColor with dice $remainingDice" }
    if (candidates.size == 1) return candidates.first()

    if (difficulty == AiDifficulty.EASY) {
      val yardExit = candidates.firstOrNull { (_, tid) ->
        tokens[aiColor]?.firstOrNull { it.id == tid }?.isInYard == true
      }
      if (yardExit != null && random.nextFloat() < 0.45f) return yardExit
      return candidates[random.nextInt(candidates.size)]
    }

    val hardMode = difficulty == AiDifficulty.HARD
    val myTokens = tokens[aiColor].orEmpty()
    var bestChoice = candidates.first()
    var bestScore = Double.NEGATIVE_INFINITY

    for ((dieIdx, tokenId) in candidates) {
      val token = myTokens.first { it.id == tokenId }
      val dieVal = remainingDice[dieIdx]
      val score = evaluateMove(tokens, players, aiColor, token, dieVal, rules, hardMode, shieldedColors) +
        random.nextDouble(-0.5, 0.5)
      if (score > bestScore) {
        bestScore = score
        bestChoice = dieIdx to tokenId
      }
    }
    return bestChoice
  }

  fun chooseTokenId(
    difficulty: AiDifficulty,
    tokens: Map<PlayerColor, List<TokenState>>,
    aiColor: PlayerColor,
    diceValue: Int,
    rules: LudoRules = LudoRules(),
    players: List<PlayerConfig> = emptyList(),
    random: Random = Random,
  ): Int {
    return chooseDieAndToken(
      difficulty = difficulty,
      tokens = tokens,
      players = players,
      aiColor = aiColor,
      remainingDice = listOf(diceValue),
      rules = rules,
      random = random,
    ).second
  }

  private fun evaluateMove(
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    aiColor: PlayerColor,
    token: TokenState,
    diceValue: Int,
    rules: LudoRules,
    hardMode: Boolean,
    shieldedColors: Set<PlayerColor> = emptySet(),
  ): Double {
    val layout = token.layout
    val (_, outcome) = LudoEngine.applyMove(tokens, aiColor, token.id, diceValue, rules, players, shieldedColors = shieldedColors)
    var score = 0.0

    if (aiColor in outcome.winningColors || outcome.playerFinishedAllTokens) return 10_000.0

    if (outcome.reachedGoal) {
      score += (if (hardMode) 150.0 else 95.0) * outcome.movedTokenIds.size
    }

    if (outcome.capturedTokens.isNotEmpty()) {
      val maxVictimProgress = outcome.capturedTokens.maxOf { (oppColor, oppId) ->
        tokens[oppColor]?.firstOrNull { it.id == oppId }?.progress ?: 0
      }
      val penaltyMult = if (rules.capturePenalty == CapturePenalty.RETURN_HOME) 1.0 else 0.55
      score += if (hardMode) {
        (130.0 + maxVictimProgress * 1.8 + (outcome.capturedTokens.size - 1) * 60.0) * penaltyMult
      } else {
        (105.0 + maxVictimProgress * 0.6) * penaltyMult
      }
    }

    if (outcome.fromProgress == -1) {
      val activeOutCount = tokens[aiColor].orEmpty().count { !it.isInYard && !it.isFinished }
      score += if (hardMode) {
        if (activeOutCount == 0) 115.0 else 80.0
      } else {
        70.0
      }
    }

    if (outcome.fromProgress <= layout.maxMainTrackProgress &&
      outcome.toProgress in layout.homeStretchStart until layout.goalProgress
    ) {
      score += if (hardMode) 95.0 else 55.0
    }

    if (outcome.landedOnSafeSquare && outcome.fromProgress >= 0) {
      score += if (hardMode) 58.0 else 40.0
    }

    val capturePossible = rules.captureMode != CaptureMode.DISABLED
    val currentTrack = token.mainTrackIndex()
    val currentSafe = currentTrack == null ||
      !capturePossible ||
      LudoEngine.isSafeTrackIndex(currentTrack, rules, layout)
    val targetTrack = if (outcome.toProgress in 0..layout.maxMainTrackProgress) {
      (token.effectiveStartTrackIndex() + outcome.toProgress) % layout.trackLength
    } else null
    val targetSafe = targetTrack == null ||
      !capturePossible ||
      LudoEngine.isSafeTrackIndex(targetTrack, rules, layout)

    val alliesOnTarget = if (targetTrack != null) {
      tokens[aiColor].orEmpty().count { it.id != token.id && it.mainTrackIndex() == targetTrack }
    } else 0

    if (hardMode) {
      if (capturePossible) {
        val currentThreat = if (currentTrack != null && !LudoEngine.isSafeTrackIndex(currentTrack, rules, layout)) {
          countThreateningOpponents(tokens, players, aiColor, currentTrack, rules, layout)
        } else 0
        val targetThreat = if (targetTrack != null && !LudoEngine.isSafeTrackIndex(targetTrack, rules, layout)) {
          countThreateningOpponents(tokens, players, aiColor, targetTrack, rules, layout)
        } else 0

        if (currentThreat > 0 && (targetSafe || targetThreat == 0)) {
          score += 45.0 + outcome.fromProgress * 0.9
        }
        if (targetThreat > 0) {
          score -= targetThreat * (18.0 + outcome.toProgress * 0.75)
        }
        if (currentSafe && outcome.fromProgress >= 0 && !targetSafe && targetThreat > 0) {
          score -= 22.0
        }
      }

      if (alliesOnTarget > 0) {
        score += when {
          rules.blockingEnabled || rules.stackedTokensMoveTogether -> 42.0
          !targetSafe -> -10.0
          else -> 0.0
        }
      }

      score += outcome.toProgress * 0.65
    } else {
      if (!currentSafe && targetSafe) score += 24.0
      if (currentSafe && !targetSafe && outcome.fromProgress >= 0) score -= 12.0
      if (alliesOnTarget > 0 && (rules.blockingEnabled || rules.stackedTokensMoveTogether)) score += 20.0
      score += outcome.toProgress * 0.45
    }

    return score
  }

  private fun countThreateningOpponents(
    tokens: Map<PlayerColor, List<TokenState>>,
    players: List<PlayerConfig>,
    aiColor: PlayerColor,
    squareIndex: Int,
    rules: LudoRules,
    layout: BoardLayout,
  ): Int {
    var threats = 0
    for ((oppColor, list) in tokens) {
      if (LudoEngine.isTeammate(players, aiColor, oppColor, rules)) continue
      for (opp in list) {
        val oppTrack = opp.mainTrackIndex() ?: continue
        val dist = (squareIndex - oppTrack + layout.trackLength) % layout.trackLength
        if (dist in 1..6 && opp.progress + dist <= layout.maxMainTrackProgress) {
          if (!rules.needSixToCapture || dist == 6) {
            threats++
          }
        }
      }
    }
    return threats
  }
}

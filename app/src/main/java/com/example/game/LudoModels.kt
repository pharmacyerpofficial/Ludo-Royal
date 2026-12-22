package com.example.game

enum class PlayerColor(
  val displayName: String,
  val botName: String,
  val startTrackIndex: Int,
  val defaultBoardSlot: Int,
) {
  RED("Red", "Ruby Bot", 0, 0),
  GREEN("Green", "Jade Bot", 13, 1),
  YELLOW("Yellow", "Amber Bot", 26, 2),
  BLUE("Blue", "Cobalt Bot", 39, 3),
  PURPLE("Purple", "Violet Bot", 52, 0),
  CYAN("Cyan", "Aqua Bot", 65, 1),
  ORANGE("Orange", "Blaze Bot", 78, 2),
  PINK("Pink", "Rose Bot", 91, 3);

  companion object {
    val CLASSIC_COLORS: List<PlayerColor> = listOf(RED, GREEN, YELLOW, BLUE)
    val ALL_COLORS: List<PlayerColor> = entries.toList()

    fun availableForPlayerCount(playerCount: Int): List<PlayerColor> = ALL_COLORS
  }
}

enum class ChessPromotion(val title: String) {
  QUEEN("Queen"),
  KNIGHT("Knight"),
  BISHOP("Bishop"),
}

enum class BoardLayout(
  val armCount: Int,
  val trackLength: Int,
  val homeStretchLength: Int = 5,
) {
  CLASSIC_4(armCount = 4, trackLength = 52),
  HEX_6(armCount = 6, trackLength = 78);

  val maxMainTrackProgress: Int get() = trackLength - 2
  val homeStretchStart: Int get() = trackLength - 1
  val goalProgress: Int get() = trackLength - 1 + homeStretchLength

  companion object {
    fun forPlayerCount(playerCount: Int): BoardLayout = CLASSIC_4
  }
}

enum class AiDifficulty(val label: String, val subtitle: String) {
  EASY("Easy", "Relaxed & casual"),
  MEDIUM("Medium", "Balanced tactics"),
  HARD("Hard", "Smart threat tracking"),
}

enum class CaptureMode(val label: String, val description: String) {
  NORMAL("Normal", "Capture opponents when landing on them"),
  FORCED("Forced", "Must capture if a capture is possible"),
  DISABLED("Disabled", "No capturing at all"),
}

enum class CapturePenalty(val label: String) {
  RETURN_HOME("Return Home"),
  BACK_10_STEPS("Go Back 10 Steps"),
}

enum class ThreeSixesPenalty(val label: String) {
  LOSE_TURN("Lose the turn"),
  TOKEN_GOES_HOME("Token goes home"),
  NO_LIMIT("No limit"),
}

enum class WinCondition(val label: String) {
  FIRST_TO_FINISH("First to finish wins"),
  LAST_ONE_STANDING("Play until 1 player left"),
}

data class SeatConfig(
  val seatIndex: Int,
  val isBot: Boolean = seatIndex > 0,
  val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
  val name: String = "",
  val color: PlayerColor = PlayerColor.entries[seatIndex % PlayerColor.entries.size],
  val tokenStyleId: String = "token_classic",
)

data class LudoRules(
  // Starting
  val needSixToLeaveHome: Boolean = true,
  val needOneOrSixToLeaveHome: Boolean = false,
  val tokensPerPlayer: Int = 4,

  // Capturing
  val captureMode: CaptureMode = CaptureMode.NORMAL,
  val needSixToCapture: Boolean = false,
  val capturePenalty: CapturePenalty = CapturePenalty.RETURN_HOME,
  val safeStarSquares: Boolean = true,

  // Dice
  val extraTurnOnSix: Boolean = true,
  val extraTurnOnCapture: Boolean = true,
  val extraTurnOnCenter: Boolean = true,
  val threeSixesPenalty: ThreeSixesPenalty = ThreeSixesPenalty.LOSE_TURN,
  val diceCount: Int = 1,

  // Movement
  val blockingEnabled: Boolean = false,
  val exactRollToCenter: Boolean = true,
  val mustMoveIfAvailable: Boolean = true,
  val stackedTokensMoveTogether: Boolean = false,

  // Winning
  val winCondition: WinCondition = WinCondition.FIRST_TO_FINISH,
  val teamMode: Boolean = false,

  // Extras
  val turnTimerSeconds: Int = 0, // 0 = Off, 15, 30, 60
) {
  val isClassicPreset: Boolean
    get() = this == classic()

  fun summaryTags(playerCount: Int): List<String> {
    val tags = mutableListOf<String>()
    tags += "Classic Board"
    tags += if (tokensPerPlayer == 1) "1 Token" else "$tokensPerPlayer Tokens"
    tags += "$diceCount ${if (diceCount == 1) "Die" else "Dice"}"
    tags += when {
      needOneOrSixToLeaveHome -> "1 or 6 to Start"
      needSixToLeaveHome -> "6 to Start"
      else -> "Any Roll to Start"
    }
    tags += when (captureMode) {
      CaptureMode.NORMAL -> if (needSixToCapture) "Capture on 6" else "Normal Capture"
      CaptureMode.FORCED -> if (needSixToCapture) "Forced Capture (on 6)" else "Forced Capture"
      CaptureMode.DISABLED -> "No Captures"
    }
    if (captureMode != CaptureMode.DISABLED && capturePenalty == CapturePenalty.BACK_10_STEPS) {
      tags += "Capture: -10 Steps"
    }
    if (!safeStarSquares) tags += "No Safe Stars"
    if (!extraTurnOnSix) tags += "No 6 Bonus"
    if (!extraTurnOnCapture) tags += "No Capture Bonus"
    if (!extraTurnOnCenter) tags += "No Goal Bonus"
    when (threeSixesPenalty) {
      ThreeSixesPenalty.LOSE_TURN -> tags += "3×6: Lose Turn"
      ThreeSixesPenalty.TOKEN_GOES_HOME -> tags += "3×6: Token Home"
      ThreeSixesPenalty.NO_LIMIT -> tags += "3×6: No Limit"
    }
    if (blockingEnabled) tags += "Blocking On"
    if (!exactRollToCenter) tags += "Any Roll to Goal"
    if (!mustMoveIfAvailable) tags += "Optional Move"
    if (stackedTokensMoveTogether) tags += "Stacks Move Together"
    if (teamMode && playerCount == 4) {
      tags += "2v2 Teams"
    } else if (winCondition == WinCondition.LAST_ONE_STANDING) {
      tags += "Last Player Standing"
    }
    if (turnTimerSeconds > 0) tags += "${turnTimerSeconds}s Timer"
    return tags
  }

  companion object {
    fun classic(): LudoRules = LudoRules()
    fun isTeamModeSupported(playerCount: Int): Boolean = playerCount == 4
  }
}

data class MatchConfig(
  val playerCount: Int = 4,
  val seats: List<SeatConfig> = defaultSeats(),
  val rules: LudoRules = LudoRules.classic(),
) {
  companion object {
    fun defaultSeats(): List<SeatConfig> = listOf(
      SeatConfig(seatIndex = 0, isBot = false, difficulty = AiDifficulty.MEDIUM, name = "Player 1", color = PlayerColor.RED),
      SeatConfig(seatIndex = 1, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Jade Bot", color = PlayerColor.GREEN),
      SeatConfig(seatIndex = 2, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Amber Bot", color = PlayerColor.YELLOW),
      SeatConfig(seatIndex = 3, isBot = true, difficulty = AiDifficulty.MEDIUM, name = "Cobalt Bot", color = PlayerColor.BLUE),
    )
  }
}

data class PlayerConfig(
  val seatIndex: Int,
  val color: PlayerColor,
  val name: String,
  val isAi: Boolean,
  val difficulty: AiDifficulty = AiDifficulty.MEDIUM,
  val teamId: Int = 0, // 0 or 1 in 2v2 Team Mode
  val active: Boolean = true,
  val boardSlot: Int = color.defaultBoardSlot,
  val tokenStyleId: String = "token_classic",
)

/**
 * Token progress values:
 * CLASSIC_4: -1 (Yard), 0..50 (Main track, 52 cells), 51..55 (Home stretch), 56 (Goal)
 * HEX_6:     -1 (Yard), 0..76 (Main track, 78 cells), 77..81 (Home stretch), 82 (Goal)
 */
data class TokenState(
  val id: Int,
  val color: PlayerColor,
  val progress: Int = -1,
  val layout: BoardLayout = BoardLayout.CLASSIC_4,
  val boardSlot: Int = color.defaultBoardSlot,
  val promotedPiece: ChessPromotion? = null,
) {
  val isInYard: Boolean get() = progress == -1
  val isFinished: Boolean get() = progress == layout.goalProgress
  val isOnMainTrack: Boolean get() = progress in 0..layout.maxMainTrackProgress
  val isOnHomeStretch: Boolean get() = progress in layout.homeStretchStart until layout.goalProgress

  fun effectiveStartTrackIndex(): Int = when (layout) {
    BoardLayout.CLASSIC_4 -> BoardGeometry.classicStartTrackIndex(boardSlot)
    BoardLayout.HEX_6 -> color.startTrackIndex
  }

  fun mainTrackIndex(): Int? =
    if (progress in 0..layout.maxMainTrackProgress) {
      (effectiveStartTrackIndex() + progress) % layout.trackLength
    } else {
      null
    }
}

data class MoveOutcome(
  val moverColor: PlayerColor,
  val movedTokenIds: List<Int>,
  val fromProgress: Int,
  val toProgress: Int,
  val capturedTokens: List<Pair<PlayerColor, Int>>,
  val landedOnSafeSquare: Boolean,
  val reachedGoal: Boolean,
  val earnedBonusTurn: Boolean,
  val playerFinishedAllTokens: Boolean,
  val winningColors: List<PlayerColor>,
  val promotedPiece: ChessPromotion? = null,
)

data class PlayerStanding(
  val rank: Int,
  val player: PlayerConfig,
  val finishedCount: Int,
  val totalTokens: Int,
  val totalProgress: Int,
  val capturesMade: Int,
  val finishedOrder: Int, // 0 if unfinished, 1..N if finished
)

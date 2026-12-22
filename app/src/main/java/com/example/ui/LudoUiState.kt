package com.example.ui

import com.example.data.OnlineRoom
import com.example.data.OnlineTournament
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.TokenState

enum class AppScreen {
  WELCOME,
  PLAY_HUB,
  PROFILE_CUSTOMIZATION,
  TOKEN_CUSTOMIZATION,
  OFFLINE_SETUP,
  TOURNAMENT,
  MATCH_REPLAY,
  BLUETOOTH_LOBBY,
  ONLINE_LOBBY,
  CUSTOM_RULES,
  GAME,
  ADMIN_CONSOLE,
}

enum class HubTab {
  PLAY,
  SHOP,
  STATS,
  RANK,
  PROFILE,
}

enum class QuickPlayMode(val label: String) {
  BOTS("vs Bots"),
  PASS_AND_PLAY("Pass & Play"),
  ONLINE("Online"),
  BLUETOOTH("Bluetooth"),
}

enum class QuickRulePreset(val label: String, val badge: String) {
  BLITZ("Blitz", "2 pcs"),
  CLASSIC("Classic", "4 pcs"),
  CAPTURE_RUSH("Rush", "3 pcs"),
}

enum class TurnPhase {
  WAITING_FOR_ROLL,
  ROLLING,
  CHOOSING_TOKEN,
  ANIMATING_MOVE,
  GAME_OVER,
}

enum class BurstKind {
  CAPTURE,
  GOAL,
  PENALTY,
}

data class CaptureBurstState(
  val x: Float,
  val y: Float,
  val victimColor: PlayerColor,
  val id: Long,
  val attackerColor: PlayerColor = victimColor,
  val capturedCount: Int = 1,
  val isCelebration: Boolean = true,
  val kind: BurstKind = if (isCelebration) BurstKind.CAPTURE else BurstKind.PENALTY,
)

data class BoardEmoteBubble(
  val id: String,
  val playerColor: PlayerColor,
  val senderName: String,
  val emoji: String,
  val label: String,
  val boardSlot: Int = 0,
  val createdAtMs: Long = 0L,
)

enum class OnlineRole {
  NONE,
  HOST,
  GUEST,
}

data class OnlineUiState(
  val publicRooms: List<OnlineRoom> = emptyList(),
  val isLoadingPublicRooms: Boolean = false,
  val activeRoom: OnlineRoom? = null,
  val roomCodeInput: String = "",
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
)

data class OnlineTournamentUiState(
  val openTournaments: List<OnlineTournament> = emptyList(),
  val myTournaments: List<OnlineTournament> = emptyList(),
  val isLoadingOpen: Boolean = false,
  val selectedTourneyId: String? = null,
  val joinCodeInput: String = "",
  val isBusy: Boolean = false,
  val statusMessage: String? = null,
  val errorMessage: String? = null,
  val showCoinTournamentsTab: Boolean = false,
)

data class LudoGameUiState(
  val config: MatchConfig = MatchConfig(),
  val players: List<PlayerConfig> = emptyList(),
  val tokens: Map<PlayerColor, List<TokenState>> = emptyMap(),
  val currentTurnColor: PlayerColor = PlayerColor.RED,
  val phase: TurnPhase = TurnPhase.WAITING_FOR_ROLL,
  val diceValues: List<Int> = listOf(6),
  val remainingDice: List<Int> = emptyList(),
  val selectedDieIndex: Int = 0,
  val diceRollId: Long = 0L,
  val sixCelebrationId: Long = 0L,
  val earnedBonusThisRoll: Boolean = false,
  val consecutiveSixes: Int = 0,
  val legalTokenIds: List<Int> = emptyList(),
  val activeMovingTokens: Pair<PlayerColor, List<Int>>? = null,
  val captureBurst: CaptureBurstState? = null,
  val activeEmoteBubbles: List<BoardEmoteBubble> = emptyList(),
  val statusMessage: String = "Tap to roll",
  val isPaused: Boolean = false,
  val showRulesDialog: Boolean = false,
  val finishedOrder: List<PlayerColor> = emptyList(),
  val winningColors: List<PlayerColor> = emptyList(),
  val standings: List<PlayerStanding> = emptyList(),
  val turnCount: Int = 1,
  val turnTimerRemainingSec: Int = 0,
  val turnDeadlineMs: Long = 0L,
  val missedTurnsByUid: Map<String, Int> = emptyMap(),
  val afkConvertedUids: List<String> = emptyList(),
  val capturesByPlayer: Map<PlayerColor, Int> = emptyMap(),
  val sixesByPlayer: Map<PlayerColor, Int> = emptyMap(),
  val lastMatchRank: Int = 0,
  val lastMatchPlacementCoins: Int = 0,
  val lastMatchFirstOpeningCoins: Int = 0,
  val lastMatchFirstHomeCoins: Int = 0,
  val lastMatchEarnedCoins: Int = 0,
  val lastPromotionAnnouncement: String? = null,
  val firstOpeningBonusOwner: PlayerColor? = null,
  val firstHomeBonusOwner: PlayerColor? = null,
  val liveBonusBanner: String? = null,
  val isBluetoothMatch: Boolean = false,
  val isBluetoothTournamentMatch: Boolean = false,
  val localBluetoothColor: PlayerColor? = null,
  val isOnlineMatch: Boolean = false,
  val isQuickOnlineMatch: Boolean = false,
  val localOnlineColor: PlayerColor? = null,
  val isTournamentMatch: Boolean = false,
  val isOnlineTournamentMatch: Boolean = false,
  val tournamentMatchLabel: String? = null,
  val winChancesByColor: Map<PlayerColor, Int> = emptyMap(),
  val winMultiplierClaimed: Boolean = false,
  val offlineComebackUsed: Boolean = false,
  val showOfflineComebackOffer: Boolean = false,
  val isFastSpeed: Boolean = false,
  val matchStartedAtMs: Long = 0L,
  val matchDurationSec: Int = 0,
) {
  val currentPlayer: PlayerConfig?
    get() = players.firstOrNull { it.color == currentTurnColor }

  val localSeatColor: PlayerColor?
    get() = localBluetoothColor ?: localOnlineColor

  val isRemoteMatch: Boolean
    get() = isBluetoothMatch || isOnlineMatch

  val isLocalTurn: Boolean
    get() = currentPlayer?.isAi == false &&
      !isPaused &&
      (localSeatColor == null || currentTurnColor == localSeatColor)
}

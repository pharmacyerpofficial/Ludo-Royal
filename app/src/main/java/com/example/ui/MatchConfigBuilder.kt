package com.example.ui

import com.example.game.AiDifficulty
import com.example.game.LudoRules
import com.example.game.MatchConfig

internal object MatchConfigBuilder {

  fun buildQuickPlayRules(preset: QuickRulePreset): LudoRules = when (preset) {
    QuickRulePreset.BLITZ -> LudoRules.classic().copy(
      tokensPerPlayer = 2,
      needSixToLeaveHome = false,
      needOneOrSixToLeaveHome = true,
      turnTimerSeconds = 15,
    )
    QuickRulePreset.CLASSIC -> LudoRules.classic().copy(
      tokensPerPlayer = 4,
    )
    QuickRulePreset.CAPTURE_RUSH -> LudoRules.classic().copy(
      tokensPerPlayer = 3,
      needSixToLeaveHome = false,
      needOneOrSixToLeaveHome = true,
      extraTurnOnCapture = true,
      exactRollToCenter = false,
    )
  }

  fun buildQuickPlayConfig(
    mode: QuickPlayMode,
    preset: QuickRulePreset,
    profileName: String,
  ): MatchConfig? {
    val rules = buildQuickPlayRules(preset)
    val playerName = profileName.ifBlank { "Player 1" }
    return when (mode) {
      QuickPlayMode.BOTS -> {
        val baseSeats = MatchConfig.defaultSeats().mapIndexed { idx, seat ->
          if (idx == 0) seat.copy(isBot = false, name = playerName)
          else seat.copy(isBot = true, difficulty = AiDifficulty.MEDIUM)
        }
        MatchConfig(playerCount = 4, seats = baseSeats, rules = rules)
      }
      QuickPlayMode.PASS_AND_PLAY -> {
        val baseSeats = MatchConfig.defaultSeats().mapIndexed { idx, seat ->
          if (idx == 0) seat.copy(isBot = false, name = playerName)
          else seat.copy(isBot = false, name = "Player ${idx + 1}")
        }
        MatchConfig(playerCount = 2, seats = baseSeats, rules = rules)
      }
      QuickPlayMode.ONLINE, QuickPlayMode.BLUETOOTH -> null
    }
  }

  fun applyPrimaryHumanTokenStyle(
    config: MatchConfig,
    equippedTokenStyle: String,
  ): MatchConfig {
    val equippedToken = equippedTokenStyle.ifBlank { "token_classic" }
    val primaryHumanIdx = config.seats.take(config.playerCount).indexOfFirst { !it.isBot }
    if (primaryHumanIdx < 0) return config
    val updatedSeats = config.seats.mapIndexed { idx, seat ->
      if (idx == primaryHumanIdx) {
        seat.copy(tokenStyleId = equippedToken)
      } else {
        seat.copy(tokenStyleId = seat.tokenStyleId.ifBlank { "token_classic" })
      }
    }
    return config.copy(seats = updatedSeats)
  }

  fun buildReplayModeLabel(
    isOnlineTournament: Boolean,
    isBluetoothTournament: Boolean,
    tournamentMatchLabel: String?,
    isQuickOnline: Boolean,
    isOnline: Boolean,
    isBluetooth: Boolean,
    hasAi: Boolean = false,
    hasHuman: Boolean = true,
  ): String = when {
    isOnlineTournament -> "Coin Cup • ${tournamentMatchLabel ?: "Pod"}"
    isBluetoothTournament -> "Bluetooth Cup • ${tournamentMatchLabel ?: "Match"}"
    tournamentMatchLabel != null -> "Tournament • $tournamentMatchLabel"
    isQuickOnline -> "Random Match"
    isOnline -> "Friends Online"
    isBluetooth -> "Bluetooth"
    hasAi && hasHuman -> "vs Bots"
    hasAi -> "Bots Arena"
    else -> "Pass & Play"
  }
}

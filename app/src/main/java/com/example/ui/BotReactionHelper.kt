package com.example.ui

import com.example.data.QuickChatCatalog
import com.example.data.QuickChatPreset
import kotlin.random.Random

enum class BotReactionEvent {
  ROLLED_SIX,
  CAPTURED_OPPONENT,
  GOT_CAPTURED,
  REACHED_GOAL,
  WON_MATCH,
}

object BotReactionHelper {

  fun scaleDelayForSpeed(baseMs: Long, isFastMode: Boolean): Long {
    if (!isFastMode) return baseMs
    return (baseMs / 2L).coerceAtLeast(35L)
  }

  fun chooseBotReaction(
    event: BotReactionEvent,
    rng: Random = Random.Default,
  ): QuickChatPreset? {
    val chance = when (event) {
      BotReactionEvent.ROLLED_SIX -> 0.45f
      BotReactionEvent.CAPTURED_OPPONENT -> 0.85f
      BotReactionEvent.GOT_CAPTURED -> 0.75f
      BotReactionEvent.REACHED_GOAL -> 0.90f
      BotReactionEvent.WON_MATCH -> 1.0f
    }
    if (rng.nextFloat() > chance) return null

    val candidateIds = when (event) {
      BotReactionEvent.ROLLED_SIX -> listOf("lucky", "nice_roll", "emote_fire")
      BotReactionEvent.CAPTURED_OPPONENT -> listOf("emote_crown", "emote_fire", "emote_laugh", "watch_out")
      BotReactionEvent.GOT_CAPTURED -> listOf("oops", "lucky", "watch_out")
      BotReactionEvent.REACHED_GOAL -> listOf("emote_clap", "emote_fire", "emote_crown")
      BotReactionEvent.WON_MATCH -> listOf("good_game", "emote_crown", "emote_clap")
    }
    val chosenId = candidateIds[rng.nextInt(candidateIds.size)]
    return QuickChatCatalog.PRESETS.firstOrNull { it.id == chosenId }
      ?: QuickChatCatalog.PRESETS.firstOrNull()
  }
}

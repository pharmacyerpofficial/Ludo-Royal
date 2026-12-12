package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.MutablePreferences
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.example.game.AiDifficulty
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.SeatConfig
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_royale_prefs")

enum class ShopCategory {
  BOARD,
  DICE,
  TOKEN,
}

data class LudoStats(
  val gamesPlayed: Int = 0,
  val gamesWon: Int = 0,
  val vsAiPlayed: Int = 0,
  val vsAiWins: Int = 0,
  val easyWins: Int = 0,
  val mediumWins: Int = 0,
  val hardWins: Int = 0,
  val passAndPlayPlayed: Int = 0,
  val totalCaptures: Int = 0,
  val totalSixes: Int = 0,
  val fastestWinTurns: Int = 0,
  val currentWinStreak: Int = 0,
  val bestWinStreak: Int = 0,
  // Quick / Random Online exclusive ranked & coin-earning stats
  val quickOnlinePlayed: Int = 0,
  val quickOnlineWins: Int = 0,
  val quickOnlinePodiums: Int = 0,
  val quickOnlineCaptures: Int = 0,
  val quickOnlineSixes: Int = 0,
  val quickOnlineCurrentStreak: Int = 0,
  val quickOnlineBestStreak: Int = 0,
  // Daily missions & retention rewards state
  val dailyMissionDayKey: String = "",
  val dailyMissions: List<DailyMissionProgress> = emptyList(),
  val dailyQuestStreak: Int = 0,
  val lastQuestClaimDayKey: String = "",
  val dailyGrandBonusClaimed: Boolean = false,
  val unlockedBadges: Set<String> = emptySet(),
  val equippedBadgeId: String = "",
  val redWins: Int = 0,
  val greenWins: Int = 0,
  val yellowWins: Int = 0,
  val blueWins: Int = 0,
  val purpleWins: Int = 0,
  val cyanWins: Int = 0,
  val orangeWins: Int = 0,
  val pinkWins: Int = 0,
  val isMuted: Boolean = false,
  val isMusicEnabled: Boolean = true,
  val isVibrationEnabled: Boolean = true,
  val profileName: String = "Player 1",
  val avatarId: Int = 0,
  val coins: Int = 250,
  val unlockedItems: Set<String> = DEFAULT_UNLOCKED_ITEMS,
  val equippedBoardTheme: String = "board_classic",
  val equippedDiceTheme: String = "dice_ivory",
  val equippedTokenStyle: String = "token_classic",
) {
  companion object {
    const val MAX_AVATAR_ID = 11

    val DEFAULT_UNLOCKED_ITEMS = setOf(
      "board_classic",
      "board_classic_wood",
      "board_futuristic_neon",
      "board_candy",
      "dice_ivory",
      "dice_slate",
      "dice_walnut",
      "token_classic",
      "token_chess_pawn",
    )
  }

  val vsAiWinRatePercent: Int
    get() = if (vsAiPlayed == 0) 0 else ((vsAiWins * 100f) / vsAiPlayed).toInt()

  val quickOnlineWinRatePercent: Int
    get() = if (quickOnlinePlayed == 0) 0 else ((quickOnlineWins * 100f) / quickOnlinePlayed).toInt()

  val unclaimedMissionCount: Int
    get() = dailyMissions.count { it.canClaim } + if (canClaimDailyGrandBonus) 1 else 0

  val completedMissionCount: Int
    get() = dailyMissions.count { it.isCompleted }

  val allDailyQuestsClaimed: Boolean
    get() = dailyMissions.isNotEmpty() && dailyMissions.all { it.claimed }

  val canClaimDailyGrandBonus: Boolean
    get() = allDailyQuestsClaimed && !dailyGrandBonusClaimed

  val equippedBadge: ProfileBadge?
    get() = ProfileBadge.fromId(equippedBadgeId)?.takeIf { it.id in unlockedBadges }

  fun dailyProgressForAll(dayKey: String = MatchRewardCalculator.currentDayKey()): List<DailyMissionProgress> {
    if (dailyMissionDayKey != dayKey || dailyMissions.isEmpty()) {
      return DailyMissionType.entries.map { DailyMissionProgress(type = it, current = 0, claimed = false) }
    }
    return dailyMissions
  }

  val leagueTrophies: Int
    get() = LudoLeagueSystem.computeTrophies(this)

  val leagueProgress: LeagueProgress
    get() = LudoLeagueSystem.evaluate(this)

  val rankTitle: String
    get() = leagueProgress.currentTier.title
}

class LudoStatsRepository(private val context: Context) {

  private object Keys {
    val GAMES_PLAYED = intPreferencesKey("games_played")
    val GAMES_WON = intPreferencesKey("games_won")
    val VS_AI_PLAYED = intPreferencesKey("vs_ai_played")
    val VS_AI_WINS = intPreferencesKey("vs_ai_wins")
    val EASY_WINS = intPreferencesKey("easy_wins")
    val MEDIUM_WINS = intPreferencesKey("medium_wins")
    val HARD_WINS = intPreferencesKey("hard_wins")
    val PASS_AND_PLAY_PLAYED = intPreferencesKey("pass_and_play_played")
    val TOTAL_CAPTURES = intPreferencesKey("total_captures")
    val TOTAL_SIXES = intPreferencesKey("total_sixes")
    val FASTEST_WIN_TURNS = intPreferencesKey("fastest_win_turns")
    val CURRENT_STREAK = intPreferencesKey("current_streak")
    val BEST_STREAK = intPreferencesKey("best_streak")

    val QUICK_ONLINE_PLAYED = intPreferencesKey("quick_online_played")
    val QUICK_ONLINE_WINS = intPreferencesKey("quick_online_wins")
    val QUICK_ONLINE_PODIUMS = intPreferencesKey("quick_online_podiums")
    val QUICK_ONLINE_CAPTURES = intPreferencesKey("quick_online_captures")
    val QUICK_ONLINE_SIXES = intPreferencesKey("quick_online_sixes")
    val QUICK_ONLINE_CURRENT_STREAK = intPreferencesKey("quick_online_current_streak")
    val QUICK_ONLINE_BEST_STREAK = intPreferencesKey("quick_online_best_streak")

    val DAILY_DAY_KEY = stringPreferencesKey("daily_mission_day_key")
    val DAILY_CLAIMED_IDS = stringSetPreferencesKey("daily_mission_claimed_ids")
    val DAILY_QUEST_STREAK = intPreferencesKey("daily_quest_streak")
    val DAILY_LAST_CLAIM_DAY = stringPreferencesKey("daily_last_claim_day")
    val UNLOCKED_BADGES = stringSetPreferencesKey("unlocked_badges")
    val EQUIPPED_BADGE = stringPreferencesKey("equipped_badge")
    fun dailyMissionProgress(id: String) = intPreferencesKey("daily_mission_prog_$id")

    val RED_WINS = intPreferencesKey("red_wins")
    val GREEN_WINS = intPreferencesKey("green_wins")
    val YELLOW_WINS = intPreferencesKey("yellow_wins")
    val BLUE_WINS = intPreferencesKey("blue_wins")
    val PURPLE_WINS = intPreferencesKey("purple_wins")
    val CYAN_WINS = intPreferencesKey("cyan_wins")
    val ORANGE_WINS = intPreferencesKey("orange_wins")
    val PINK_WINS = intPreferencesKey("pink_wins")
    val IS_MUTED = booleanPreferencesKey("is_muted")
    val IS_MUSIC_ENABLED = booleanPreferencesKey("is_music_enabled")
    val IS_VIBRATION_ENABLED = booleanPreferencesKey("is_vibration_enabled")
    val PROFILE_NAME = stringPreferencesKey("profile_name")
    val AVATAR_ID = intPreferencesKey("avatar_id")
    val COINS = intPreferencesKey("coins")
    val UNLOCKED_ITEMS = stringSetPreferencesKey("unlocked_items")
    val EQUIPPED_BOARD = stringPreferencesKey("equipped_board")
    val EQUIPPED_DICE = stringPreferencesKey("equipped_dice")
    val EQUIPPED_TOKEN = stringPreferencesKey("equipped_token")

    // Saved Offline Match Setup
    val SETUP_PLAYER_COUNT = intPreferencesKey("setup_player_count")
    fun seatIsBot(i: Int) = booleanPreferencesKey("setup_seat_${i}_is_bot")
    fun seatDifficulty(i: Int) = stringPreferencesKey("setup_seat_${i}_diff")
    fun seatName(i: Int) = stringPreferencesKey("setup_seat_${i}_name")
    fun seatColor(i: Int) = stringPreferencesKey("setup_seat_${i}_color")

    // Expanded Rules
    val RULE_NEED_SIX = booleanPreferencesKey("rule_need_six")
    val RULE_NEED_ONE_OR_SIX = booleanPreferencesKey("rule_need_one_or_six")
    val RULE_TOKENS_PER_PLAYER = intPreferencesKey("rule_tokens_per_player")

    val RULE_CAPTURE_MODE = stringPreferencesKey("rule_capture_mode")
    val RULE_NEED_SIX_CAPTURE = booleanPreferencesKey("rule_need_six_capture")
    val RULE_CAPTURE_PENALTY = stringPreferencesKey("rule_capture_penalty")
    val RULE_SAFE_STARS = booleanPreferencesKey("rule_safe_stars")

    val RULE_EXTRA_TURN_SIX = booleanPreferencesKey("rule_extra_turn_six")
    val RULE_EXTRA_TURN_CAPTURE = booleanPreferencesKey("rule_extra_turn_capture")
    val RULE_EXTRA_TURN_CENTER = booleanPreferencesKey("rule_extra_turn_center")
    val RULE_THREE_SIXES_PENALTY = stringPreferencesKey("rule_three_sixes_penalty")
    val RULE_DICE_COUNT = intPreferencesKey("rule_dice_count")

    val RULE_BLOCKING = booleanPreferencesKey("rule_blocking")
    val RULE_EXACT_CENTER = booleanPreferencesKey("rule_exact_center")
    val RULE_MUST_MOVE = booleanPreferencesKey("rule_must_move")
    val RULE_STACKED_MOVE = booleanPreferencesKey("rule_stacked_move")

    val RULE_WIN_CONDITION = stringPreferencesKey("rule_win_condition")
    val RULE_TEAM_MODE = booleanPreferencesKey("rule_team_mode")
    val RULE_TURN_TIMER_SEC = intPreferencesKey("rule_turn_timer_sec")
  }

  val statsFlow: Flow<LudoStats> = context.dataStore.data.map { prefs ->
    val todayKey = MatchRewardCalculator.currentDayKey()
    val storedDayKey = prefs[Keys.DAILY_DAY_KEY] ?: ""
    val isSameDay = storedDayKey == todayKey
    val claimedIds = if (isSameDay) (prefs[Keys.DAILY_CLAIMED_IDS] ?: emptySet()) else emptySet()
    val missions = DailyMissionType.entries.map { type ->
      val current = if (isSameDay) (prefs[Keys.dailyMissionProgress(type.id)] ?: 0) else 0
      DailyMissionProgress(
        type = type,
        current = current.coerceIn(0, type.target),
        claimed = type.id in claimedIds,
      )
    }

    LudoStats(
      gamesPlayed = prefs[Keys.GAMES_PLAYED] ?: 0,
      gamesWon = prefs[Keys.GAMES_WON] ?: 0,
      vsAiPlayed = prefs[Keys.VS_AI_PLAYED] ?: 0,
      vsAiWins = prefs[Keys.VS_AI_WINS] ?: 0,
      easyWins = prefs[Keys.EASY_WINS] ?: 0,
      mediumWins = prefs[Keys.MEDIUM_WINS] ?: 0,
      hardWins = prefs[Keys.HARD_WINS] ?: 0,
      passAndPlayPlayed = prefs[Keys.PASS_AND_PLAY_PLAYED] ?: 0,
      totalCaptures = prefs[Keys.TOTAL_CAPTURES] ?: 0,
      totalSixes = prefs[Keys.TOTAL_SIXES] ?: 0,
      fastestWinTurns = prefs[Keys.FASTEST_WIN_TURNS] ?: 0,
      currentWinStreak = prefs[Keys.CURRENT_STREAK] ?: 0,
      bestWinStreak = prefs[Keys.BEST_STREAK] ?: 0,
      quickOnlinePlayed = prefs[Keys.QUICK_ONLINE_PLAYED] ?: 0,
      quickOnlineWins = prefs[Keys.QUICK_ONLINE_WINS] ?: 0,
      quickOnlinePodiums = prefs[Keys.QUICK_ONLINE_PODIUMS] ?: 0,
      quickOnlineCaptures = prefs[Keys.QUICK_ONLINE_CAPTURES] ?: 0,
      quickOnlineSixes = prefs[Keys.QUICK_ONLINE_SIXES] ?: 0,
      quickOnlineCurrentStreak = prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] ?: 0,
      quickOnlineBestStreak = prefs[Keys.QUICK_ONLINE_BEST_STREAK] ?: 0,
      dailyMissionDayKey = todayKey,
      dailyMissions = missions,
      dailyQuestStreak = prefs[Keys.DAILY_QUEST_STREAK] ?: 0,
      lastQuestClaimDayKey = prefs[Keys.DAILY_LAST_CLAIM_DAY] ?: "",
      dailyGrandBonusClaimed = DailyQuestConstants.GRAND_CHEST_CLAIM_ID in claimedIds,
      unlockedBadges = prefs[Keys.UNLOCKED_BADGES] ?: emptySet(),
      equippedBadgeId = prefs[Keys.EQUIPPED_BADGE] ?: "",
      redWins = prefs[Keys.RED_WINS] ?: 0,
      greenWins = prefs[Keys.GREEN_WINS] ?: 0,
      yellowWins = prefs[Keys.YELLOW_WINS] ?: 0,
      blueWins = prefs[Keys.BLUE_WINS] ?: 0,
      purpleWins = prefs[Keys.PURPLE_WINS] ?: 0,
      cyanWins = prefs[Keys.CYAN_WINS] ?: 0,
      orangeWins = prefs[Keys.ORANGE_WINS] ?: 0,
      pinkWins = prefs[Keys.PINK_WINS] ?: 0,
      isMuted = prefs[Keys.IS_MUTED] ?: false,
      isMusicEnabled = prefs[Keys.IS_MUSIC_ENABLED] ?: true,
      isVibrationEnabled = prefs[Keys.IS_VIBRATION_ENABLED] ?: true,
      profileName = prefs[Keys.PROFILE_NAME] ?: "Player 1",
      avatarId = (prefs[Keys.AVATAR_ID] ?: 0).coerceIn(0, LudoStats.MAX_AVATAR_ID),
      coins = prefs[Keys.COINS] ?: 250,
      unlockedItems = (prefs[Keys.UNLOCKED_ITEMS] ?: emptySet()) + LudoStats.DEFAULT_UNLOCKED_ITEMS,
      equippedBoardTheme = prefs[Keys.EQUIPPED_BOARD] ?: "board_classic",
      equippedDiceTheme = prefs[Keys.EQUIPPED_DICE] ?: "dice_ivory",
      equippedTokenStyle = prefs[Keys.EQUIPPED_TOKEN] ?: "token_classic",
    )
  }

  val savedMatchConfigFlow: Flow<MatchConfig> = context.dataStore.data.map { prefs ->
    val defaults = MatchConfig.defaultSeats()
    val count = (prefs[Keys.SETUP_PLAYER_COUNT] ?: 4).coerceIn(2, 4)
    val allowedPool = PlayerColor.ALL_COLORS
    val usedColors = mutableSetOf<PlayerColor>()
    val seats = (0 until 4).map { idx ->
      val def = defaults[idx]
      val isBot = prefs[Keys.seatIsBot(idx)] ?: def.isBot
      val diffName = prefs[Keys.seatDifficulty(idx)]
      val diff = diffName?.let { runCatching { AiDifficulty.valueOf(it) }.getOrNull() } ?: def.difficulty
      val name = prefs[Keys.seatName(idx)] ?: def.name
      val colorName = prefs[Keys.seatColor(idx)]
      val parsedColor = colorName?.let { runCatching { PlayerColor.valueOf(it) }.getOrNull() } ?: def.color
      val uniqueColor = if (parsedColor in allowedPool && parsedColor !in usedColors) {
        parsedColor
      } else {
        allowedPool.first { it !in usedColors }
      }
      usedColors += uniqueColor
      SeatConfig(
        seatIndex = idx,
        isBot = isBot,
        difficulty = diff,
        name = name,
        color = uniqueColor,
      )
    }

    val classic = LudoRules.classic()
    val rules = LudoRules(
      needSixToLeaveHome = prefs[Keys.RULE_NEED_SIX] ?: classic.needSixToLeaveHome,
      needOneOrSixToLeaveHome = prefs[Keys.RULE_NEED_ONE_OR_SIX] ?: classic.needOneOrSixToLeaveHome,
      tokensPerPlayer = (prefs[Keys.RULE_TOKENS_PER_PLAYER] ?: classic.tokensPerPlayer).coerceIn(1, 4),
      captureMode = prefs[Keys.RULE_CAPTURE_MODE]
        ?.let { runCatching { CaptureMode.valueOf(it) }.getOrNull() }
        ?: classic.captureMode,
      needSixToCapture = prefs[Keys.RULE_NEED_SIX_CAPTURE] ?: classic.needSixToCapture,
      capturePenalty = prefs[Keys.RULE_CAPTURE_PENALTY]
        ?.let { runCatching { CapturePenalty.valueOf(it) }.getOrNull() }
        ?: classic.capturePenalty,
      safeStarSquares = prefs[Keys.RULE_SAFE_STARS] ?: classic.safeStarSquares,
      extraTurnOnSix = prefs[Keys.RULE_EXTRA_TURN_SIX] ?: classic.extraTurnOnSix,
      extraTurnOnCapture = prefs[Keys.RULE_EXTRA_TURN_CAPTURE] ?: classic.extraTurnOnCapture,
      extraTurnOnCenter = prefs[Keys.RULE_EXTRA_TURN_CENTER] ?: classic.extraTurnOnCenter,
      threeSixesPenalty = prefs[Keys.RULE_THREE_SIXES_PENALTY]
        ?.let { runCatching { ThreeSixesPenalty.valueOf(it) }.getOrNull() }
        ?: classic.threeSixesPenalty,
      diceCount = (prefs[Keys.RULE_DICE_COUNT] ?: classic.diceCount).coerceIn(1, 2),
      blockingEnabled = prefs[Keys.RULE_BLOCKING] ?: classic.blockingEnabled,
      exactRollToCenter = prefs[Keys.RULE_EXACT_CENTER] ?: classic.exactRollToCenter,
      mustMoveIfAvailable = prefs[Keys.RULE_MUST_MOVE] ?: classic.mustMoveIfAvailable,
      stackedTokensMoveTogether = prefs[Keys.RULE_STACKED_MOVE] ?: classic.stackedTokensMoveTogether,
      winCondition = prefs[Keys.RULE_WIN_CONDITION]
        ?.let { runCatching { WinCondition.valueOf(it) }.getOrNull() }
        ?: classic.winCondition,
      teamMode = prefs[Keys.RULE_TEAM_MODE] ?: classic.teamMode,
      turnTimerSeconds = prefs[Keys.RULE_TURN_TIMER_SEC] ?: classic.turnTimerSeconds,
    )

    MatchConfig(playerCount = count, seats = seats, rules = rules)
  }

  private fun ensureCurrentDayInPrefs(prefs: MutablePreferences, dayKey: String) {
    if (prefs[Keys.DAILY_DAY_KEY] != dayKey) {
      prefs[Keys.DAILY_DAY_KEY] = dayKey
      prefs[Keys.DAILY_CLAIMED_IDS] = emptySet()
      DailyMissionType.entries.forEach { type ->
        prefs[Keys.dailyMissionProgress(type.id)] = 0
      }
    }
  }

  private fun incrementDailyMission(
    prefs: MutablePreferences,
    type: DailyMissionType,
    delta: Int,
  ) {
    if (delta <= 0) return
    val key = Keys.dailyMissionProgress(type.id)
    val updated = ((prefs[key] ?: 0) + delta).coerceIn(0, type.target)
    prefs[key] = updated
  }

  suspend fun saveMatchConfig(config: MatchConfig) {
    context.dataStore.edit { prefs ->
      prefs[Keys.SETUP_PLAYER_COUNT] = config.playerCount.coerceIn(2, 4)
      config.seats.take(4).forEachIndexed { idx, seat ->
        prefs[Keys.seatIsBot(idx)] = seat.isBot
        prefs[Keys.seatDifficulty(idx)] = seat.difficulty.name
        prefs[Keys.seatName(idx)] = seat.name
        prefs[Keys.seatColor(idx)] = seat.color.name
      }
      val r = config.rules
      prefs[Keys.RULE_NEED_SIX] = r.needSixToLeaveHome
      prefs[Keys.RULE_NEED_ONE_OR_SIX] = r.needOneOrSixToLeaveHome
      prefs[Keys.RULE_TOKENS_PER_PLAYER] = r.tokensPerPlayer.coerceIn(1, 4)
      prefs[Keys.RULE_CAPTURE_MODE] = r.captureMode.name
      prefs[Keys.RULE_NEED_SIX_CAPTURE] = r.needSixToCapture
      prefs[Keys.RULE_CAPTURE_PENALTY] = r.capturePenalty.name
      prefs[Keys.RULE_SAFE_STARS] = r.safeStarSquares
      prefs[Keys.RULE_EXTRA_TURN_SIX] = r.extraTurnOnSix
      prefs[Keys.RULE_EXTRA_TURN_CAPTURE] = r.extraTurnOnCapture
      prefs[Keys.RULE_EXTRA_TURN_CENTER] = r.extraTurnOnCenter
      prefs[Keys.RULE_THREE_SIXES_PENALTY] = r.threeSixesPenalty.name
      prefs[Keys.RULE_DICE_COUNT] = r.diceCount
      prefs[Keys.RULE_BLOCKING] = r.blockingEnabled
      prefs[Keys.RULE_EXACT_CENTER] = r.exactRollToCenter
      prefs[Keys.RULE_MUST_MOVE] = r.mustMoveIfAvailable
      prefs[Keys.RULE_STACKED_MOVE] = r.stackedTokensMoveTogether
      prefs[Keys.RULE_WIN_CONDITION] = r.winCondition.name
      prefs[Keys.RULE_TEAM_MODE] = r.teamMode
      prefs[Keys.RULE_TURN_TIMER_SEC] = r.turnTimerSeconds
    }
  }

  suspend fun setMuted(muted: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.IS_MUTED] = muted
    }
  }

  suspend fun setMusicEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.IS_MUSIC_ENABLED] = enabled
    }
  }

  suspend fun setVibrationEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs ->
      prefs[Keys.IS_VIBRATION_ENABLED] = enabled
    }
  }

  suspend fun updateProfile(name: String, avatarId: Int) {
    context.dataStore.edit { prefs ->
      prefs[Keys.PROFILE_NAME] = name.trim().ifEmpty { "Player 1" }.take(16)
      prefs[Keys.AVATAR_ID] = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
    }
  }

  suspend fun purchaseOrEquipItem(
    itemId: String,
    cost: Int,
    category: ShopCategory,
  ): Boolean {
    var succeeded = false
    context.dataStore.edit { prefs ->
      val unlocked = ((prefs[Keys.UNLOCKED_ITEMS] ?: emptySet()) + LudoStats.DEFAULT_UNLOCKED_ITEMS).toMutableSet()
      val currentCoins = prefs[Keys.COINS] ?: 250
      if (itemId !in unlocked) {
        if (currentCoins < cost) return@edit
        prefs[Keys.COINS] = currentCoins - cost
        unlocked += itemId
        prefs[Keys.UNLOCKED_ITEMS] = unlocked
      }
      when (category) {
        ShopCategory.BOARD -> prefs[Keys.EQUIPPED_BOARD] = itemId
        ShopCategory.DICE -> prefs[Keys.EQUIPPED_DICE] = itemId
        ShopCategory.TOKEN -> prefs[Keys.EQUIPPED_TOKEN] = itemId
      }
      succeeded = true
    }
    return succeeded
  }

  suspend fun recordDailyMissionEvent(
    dayKey: String = MatchRewardCalculator.currentDayKey(),
    isEligibleForActionMissions: Boolean,
    sixesDelta: Int = 0,
    capturesDelta: Int = 0,
    homeDelta: Int = 0,
  ) {
    if (!isEligibleForActionMissions) return
    if (sixesDelta <= 0 && capturesDelta <= 0 && homeDelta <= 0) return
    context.dataStore.edit { prefs ->
      ensureCurrentDayInPrefs(prefs, dayKey)
      incrementDailyMission(prefs, DailyMissionType.ROLL_SIX_5, sixesDelta)
      incrementDailyMission(prefs, DailyMissionType.CAPTURE_OPPONENT_4, capturesDelta)
      incrementDailyMission(prefs, DailyMissionType.REACH_HOME_4, homeDelta)
    }
  }

  suspend fun equipProfileBadge(badgeId: String) {
    context.dataStore.edit { prefs ->
      if (badgeId.isEmpty()) {
        prefs[Keys.EQUIPPED_BADGE] = ""
        return@edit
      }
      val unlocked = prefs[Keys.UNLOCKED_BADGES] ?: emptySet()
      if (badgeId in unlocked) {
        prefs[Keys.EQUIPPED_BADGE] = badgeId
      }
    }
  }

  private fun bumpDailyStreakIfNeeded(prefs: MutablePreferences, dayKey: String): Int {
    val lastDay = prefs[Keys.DAILY_LAST_CLAIM_DAY] ?: ""
    val currentStreak = prefs[Keys.DAILY_QUEST_STREAK] ?: 0
    if (lastDay == dayKey) return currentStreak
    val nextStreak = runCatching {
      val prev = java.time.LocalDate.parse(lastDay)
      val cur = java.time.LocalDate.parse(dayKey)
      if (prev.plusDays(1) == cur) currentStreak + 1 else 1
    }.getOrDefault(1)
    prefs[Keys.DAILY_QUEST_STREAK] = nextStreak
    prefs[Keys.DAILY_LAST_CLAIM_DAY] = dayKey
    return nextStreak
  }

  suspend fun claimDailyMissionRewardWithDetails(
    type: DailyMissionType,
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): DailyQuestClaimResult {
    var result = DailyQuestClaimResult()
    context.dataStore.edit { prefs ->
      ensureCurrentDayInPrefs(prefs, dayKey)
      val progress = prefs[Keys.dailyMissionProgress(type.id)] ?: 0
      val claimed = (prefs[Keys.DAILY_CLAIMED_IDS] ?: emptySet()).toMutableSet()
      if (progress >= type.target && type.id !in claimed) {
        claimed += type.id
        prefs[Keys.DAILY_CLAIMED_IDS] = claimed

        var unlockedSkinId: String? = null
        var unlockedSkinTitle: String? = null
        var unlockedBadge: ProfileBadge? = null
        var coinsToAdd = type.rewardCoins

        val targetSkinId = type.bonusTokenSkinId
        if (targetSkinId != null) {
          val unlockedItems = ((prefs[Keys.UNLOCKED_ITEMS] ?: emptySet()) + LudoStats.DEFAULT_UNLOCKED_ITEMS).toMutableSet()
          if (targetSkinId !in unlockedItems) {
            unlockedItems += targetSkinId
            prefs[Keys.UNLOCKED_ITEMS] = unlockedItems
            unlockedSkinId = targetSkinId
            unlockedSkinTitle = type.bonusTokenSkinTitle
          } else {
            coinsToAdd += type.repeatBonusCoins
          }
        }

        val targetBadge = type.bonusBadge
        if (targetBadge != null) {
          val unlockedBadges = (prefs[Keys.UNLOCKED_BADGES] ?: emptySet()).toMutableSet()
          if (targetBadge.id !in unlockedBadges) {
            unlockedBadges += targetBadge.id
            prefs[Keys.UNLOCKED_BADGES] = unlockedBadges
            if ((prefs[Keys.EQUIPPED_BADGE] ?: "").isEmpty()) {
              prefs[Keys.EQUIPPED_BADGE] = targetBadge.id
            }
            unlockedBadge = targetBadge
          } else {
            coinsToAdd += type.repeatBonusCoins
          }
        }

        prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 250) + coinsToAdd
        val newStreak = bumpDailyStreakIfNeeded(prefs, dayKey)
        result = DailyQuestClaimResult(
          coinsAwarded = coinsToAdd,
          unlockedSkinId = unlockedSkinId,
          unlockedSkinTitle = unlockedSkinTitle,
          unlockedBadge = unlockedBadge,
          dailyStreak = newStreak,
        )
      }
    }
    return result
  }

  suspend fun claimDailyMissionReward(
    type: DailyMissionType,
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): Int = claimDailyMissionRewardWithDetails(type, dayKey).coinsAwarded

  suspend fun claimDailyGrandBonus(
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): DailyQuestClaimResult {
    var result = DailyQuestClaimResult()
    context.dataStore.edit { prefs ->
      ensureCurrentDayInPrefs(prefs, dayKey)
      val claimed = (prefs[Keys.DAILY_CLAIMED_IDS] ?: emptySet()).toMutableSet()
      val allClaimed = DailyMissionType.entries.all { it.id in claimed }
      if (allClaimed && DailyQuestConstants.GRAND_CHEST_CLAIM_ID !in claimed) {
        claimed += DailyQuestConstants.GRAND_CHEST_CLAIM_ID
        prefs[Keys.DAILY_CLAIMED_IDS] = claimed

        val badge = DailyQuestConstants.GRAND_CHEST_BADGE
        val unlockedBadges = (prefs[Keys.UNLOCKED_BADGES] ?: emptySet()).toMutableSet()
        var coinsToAdd = DailyQuestConstants.GRAND_CHEST_BASE_COINS
        var newlyUnlockedBadge: ProfileBadge? = null
        if (badge.id !in unlockedBadges) {
          unlockedBadges += badge.id
          prefs[Keys.UNLOCKED_BADGES] = unlockedBadges
          prefs[Keys.EQUIPPED_BADGE] = badge.id
          newlyUnlockedBadge = badge
        } else {
          coinsToAdd += DailyQuestConstants.GRAND_CHEST_REPEAT_COINS
        }

        prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 250) + coinsToAdd
        val newStreak = bumpDailyStreakIfNeeded(prefs, dayKey)
        result = DailyQuestClaimResult(
          coinsAwarded = coinsToAdd,
          unlockedBadge = newlyUnlockedBadge,
          dailyStreak = newStreak,
        )
      }
    }
    return result
  }

  suspend fun recordMatchResult(
    players: List<PlayerConfig>,
    winningColors: List<PlayerColor>,
    totalTurns: Int,
    humanCaptures: Int,
    humanSixes: Int,
    isOnlineMatch: Boolean = false,
    isQuickOnlineMatch: Boolean = false,
    localPlayerColor: PlayerColor? = null,
    localPlayerRank: Int = 0,
    earnedFirstOpeningBonus: Boolean = false,
    earnedFirstHomeBonus: Boolean = false,
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): MatchCoinBreakdown {
    players.firstOrNull { it.color in winningColors } ?: return MatchCoinBreakdown()

    val localHumanWon = if (localPlayerColor != null) {
      localPlayerColor in winningColors
    } else {
      players.any { !it.isAi && it.color in winningColors }
    }
    val effectiveRank = when {
      localPlayerRank > 0 -> localPlayerRank
      localHumanWon -> 1
      else -> players.size.coerceAtLeast(2)
    }
    val isRankedQuickOnline = isOnlineMatch && isQuickOnlineMatch
    val coinBreakdown = MatchRewardCalculator.calculate(
      isQuickOnline = isRankedQuickOnline,
      rank = effectiveRank,
      earnedFirstOpeningBonus = earnedFirstOpeningBonus,
      earnedFirstHomeBonus = earnedFirstHomeBonus,
    )

    context.dataStore.edit { prefs ->
      prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
      prefs[Keys.TOTAL_CAPTURES] = (prefs[Keys.TOTAL_CAPTURES] ?: 0) + humanCaptures
      prefs[Keys.TOTAL_SIXES] = (prefs[Keys.TOTAL_SIXES] ?: 0) + humanSixes

      if (coinBreakdown.totalCoins > 0) {
        prefs[Keys.COINS] = (prefs[Keys.COINS] ?: 250) + coinBreakdown.totalCoins
      }

      winningColors.forEach { winColor ->
        when (winColor) {
          PlayerColor.RED -> prefs[Keys.RED_WINS] = (prefs[Keys.RED_WINS] ?: 0) + 1
          PlayerColor.GREEN -> prefs[Keys.GREEN_WINS] = (prefs[Keys.GREEN_WINS] ?: 0) + 1
          PlayerColor.YELLOW -> prefs[Keys.YELLOW_WINS] = (prefs[Keys.YELLOW_WINS] ?: 0) + 1
          PlayerColor.BLUE -> prefs[Keys.BLUE_WINS] = (prefs[Keys.BLUE_WINS] ?: 0) + 1
          PlayerColor.PURPLE -> prefs[Keys.PURPLE_WINS] = (prefs[Keys.PURPLE_WINS] ?: 0) + 1
          PlayerColor.CYAN -> prefs[Keys.CYAN_WINS] = (prefs[Keys.CYAN_WINS] ?: 0) + 1
          PlayerColor.ORANGE -> prefs[Keys.ORANGE_WINS] = (prefs[Keys.ORANGE_WINS] ?: 0) + 1
          PlayerColor.PINK -> prefs[Keys.PINK_WINS] = (prefs[Keys.PINK_WINS] ?: 0) + 1
        }
      }

      val hasBots = players.any { it.isAi }
      val hasHumans = players.any { !it.isAi }
      if (isRankedQuickOnline) {
        ensureCurrentDayInPrefs(prefs, dayKey)
        incrementDailyMission(prefs, DailyMissionType.PLAY_QUICK_ONLINE_2, 1)

        prefs[Keys.QUICK_ONLINE_PLAYED] = (prefs[Keys.QUICK_ONLINE_PLAYED] ?: 0) + 1
        prefs[Keys.QUICK_ONLINE_CAPTURES] = (prefs[Keys.QUICK_ONLINE_CAPTURES] ?: 0) + humanCaptures
        prefs[Keys.QUICK_ONLINE_SIXES] = (prefs[Keys.QUICK_ONLINE_SIXES] ?: 0) + humanSixes
        if (effectiveRank in 1..3) {
          prefs[Keys.QUICK_ONLINE_PODIUMS] = (prefs[Keys.QUICK_ONLINE_PODIUMS] ?: 0) + 1
        }

        if (localHumanWon) {
          incrementDailyMission(prefs, DailyMissionType.WIN_ONLINE_3, 1)
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          prefs[Keys.QUICK_ONLINE_WINS] = (prefs[Keys.QUICK_ONLINE_WINS] ?: 0) + 1

          val qStreak = (prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] = qStreak
          val qBest = prefs[Keys.QUICK_ONLINE_BEST_STREAK] ?: 0
          if (qStreak > qBest) prefs[Keys.QUICK_ONLINE_BEST_STREAK] = qStreak

          val streak = (prefs[Keys.CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.CURRENT_STREAK] = streak
          val best = prefs[Keys.BEST_STREAK] ?: 0
          if (streak > best) prefs[Keys.BEST_STREAK] = streak

          val fastest = prefs[Keys.FASTEST_WIN_TURNS] ?: 0
          if (fastest == 0 || totalTurns < fastest) {
            prefs[Keys.FASTEST_WIN_TURNS] = totalTurns
          }
        } else {
          prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] = 0
          prefs[Keys.CURRENT_STREAK] = 0
        }
      } else if (isOnlineMatch) {
        // Friends / Private online room: no coins, no ranking trophies, no online mission credit.
        if (localHumanWon) {
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          val fastest = prefs[Keys.FASTEST_WIN_TURNS] ?: 0
          if (fastest == 0 || totalTurns < fastest) {
            prefs[Keys.FASTEST_WIN_TURNS] = totalTurns
          }
        }
      } else if (hasBots && hasHumans) {
        prefs[Keys.VS_AI_PLAYED] = (prefs[Keys.VS_AI_PLAYED] ?: 0) + 1
        if (localHumanWon) {
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          prefs[Keys.VS_AI_WINS] = (prefs[Keys.VS_AI_WINS] ?: 0) + 1
          val topBotDiff = players.filter { it.isAi }.maxOfOrNull { it.difficulty } ?: AiDifficulty.MEDIUM
          when (topBotDiff) {
            AiDifficulty.EASY -> prefs[Keys.EASY_WINS] = (prefs[Keys.EASY_WINS] ?: 0) + 1
            AiDifficulty.MEDIUM -> prefs[Keys.MEDIUM_WINS] = (prefs[Keys.MEDIUM_WINS] ?: 0) + 1
            AiDifficulty.HARD -> prefs[Keys.HARD_WINS] = (prefs[Keys.HARD_WINS] ?: 0) + 1
          }
          val streak = (prefs[Keys.CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.CURRENT_STREAK] = streak
          val best = prefs[Keys.BEST_STREAK] ?: 0
          if (streak > best) prefs[Keys.BEST_STREAK] = streak

          val fastest = prefs[Keys.FASTEST_WIN_TURNS] ?: 0
          if (fastest == 0 || totalTurns < fastest) {
            prefs[Keys.FASTEST_WIN_TURNS] = totalTurns
          }
        } else {
          prefs[Keys.CURRENT_STREAK] = 0
        }
      } else if (hasHumans) {
        if (localPlayerColor == null) {
          prefs[Keys.PASS_AND_PLAY_PLAYED] = (prefs[Keys.PASS_AND_PLAY_PLAYED] ?: 0) + 1
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          val fastest = prefs[Keys.FASTEST_WIN_TURNS] ?: 0
          if (fastest == 0 || totalTurns < fastest) {
            prefs[Keys.FASTEST_WIN_TURNS] = totalTurns
          }
        } else if (localHumanWon) {
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          val streak = (prefs[Keys.CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.CURRENT_STREAK] = streak
          val best = prefs[Keys.BEST_STREAK] ?: 0
          if (streak > best) prefs[Keys.BEST_STREAK] = streak
          val fastest = prefs[Keys.FASTEST_WIN_TURNS] ?: 0
          if (fastest == 0 || totalTurns < fastest) {
            prefs[Keys.FASTEST_WIN_TURNS] = totalTurns
          }
        } else {
          prefs[Keys.CURRENT_STREAK] = 0
        }
      }
    }
    return coinBreakdown
  }

  suspend fun resetStats() {
    context.dataStore.edit { prefs ->
      prefs[Keys.GAMES_PLAYED] = 0
      prefs[Keys.GAMES_WON] = 0
      prefs[Keys.VS_AI_PLAYED] = 0
      prefs[Keys.VS_AI_WINS] = 0
      prefs[Keys.EASY_WINS] = 0
      prefs[Keys.MEDIUM_WINS] = 0
      prefs[Keys.HARD_WINS] = 0
      prefs[Keys.PASS_AND_PLAY_PLAYED] = 0
      prefs[Keys.TOTAL_CAPTURES] = 0
      prefs[Keys.TOTAL_SIXES] = 0
      prefs[Keys.FASTEST_WIN_TURNS] = 0
      prefs[Keys.CURRENT_STREAK] = 0
      prefs[Keys.BEST_STREAK] = 0
      prefs[Keys.QUICK_ONLINE_PLAYED] = 0
      prefs[Keys.QUICK_ONLINE_WINS] = 0
      prefs[Keys.QUICK_ONLINE_PODIUMS] = 0
      prefs[Keys.QUICK_ONLINE_CAPTURES] = 0
      prefs[Keys.QUICK_ONLINE_SIXES] = 0
      prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] = 0
      prefs[Keys.QUICK_ONLINE_BEST_STREAK] = 0
      prefs[Keys.RED_WINS] = 0
      prefs[Keys.GREEN_WINS] = 0
      prefs[Keys.YELLOW_WINS] = 0
      prefs[Keys.BLUE_WINS] = 0
      prefs[Keys.PURPLE_WINS] = 0
      prefs[Keys.CYAN_WINS] = 0
      prefs[Keys.ORANGE_WINS] = 0
      prefs[Keys.PINK_WINS] = 0
    }
  }

  suspend fun mergeCloudProfile(cloud: UserProfile) {
    context.dataStore.edit { prefs ->
      val localGames = prefs[Keys.GAMES_PLAYED] ?: 0
      val mergedItems = ((prefs[Keys.UNLOCKED_ITEMS] ?: emptySet()) +
        LudoStats.DEFAULT_UNLOCKED_ITEMS +
        cloud.unlockedItems).toSet()
      prefs[Keys.UNLOCKED_ITEMS] = mergedItems

      val mergedBadges = ((prefs[Keys.UNLOCKED_BADGES] ?: emptySet()) + cloud.unlockedBadges).toSet()
      if (mergedBadges.isNotEmpty()) {
        prefs[Keys.UNLOCKED_BADGES] = mergedBadges
      }

      if (localGames == 0 && cloud.gamesPlayed > 0) {
        if (cloud.displayName.isNotBlank() && (prefs[Keys.PROFILE_NAME] ?: "Player 1") == "Player 1") {
          prefs[Keys.PROFILE_NAME] = cloud.displayName.take(16)
        }
        prefs[Keys.AVATAR_ID] = cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
        prefs[Keys.COINS] = maxOf(prefs[Keys.COINS] ?: 250, cloud.coins)
        prefs[Keys.GAMES_PLAYED] = cloud.gamesPlayed
        prefs[Keys.GAMES_WON] = cloud.gamesWon
        prefs[Keys.TOTAL_CAPTURES] = cloud.totalCaptures
        prefs[Keys.TOTAL_SIXES] = cloud.totalSixes
        if (cloud.equippedBoardTheme.isNotBlank()) prefs[Keys.EQUIPPED_BOARD] = cloud.equippedBoardTheme
        if (cloud.equippedDiceTheme.isNotBlank()) prefs[Keys.EQUIPPED_DICE] = cloud.equippedDiceTheme
        if (cloud.equippedTokenStyle.isNotBlank()) prefs[Keys.EQUIPPED_TOKEN] = cloud.equippedTokenStyle
        if (cloud.equippedBadgeId.isNotBlank() && cloud.equippedBadgeId in mergedBadges) {
          prefs[Keys.EQUIPPED_BADGE] = cloud.equippedBadgeId
        }
        if (cloud.dailyQuestStreak > (prefs[Keys.DAILY_QUEST_STREAK] ?: 0)) {
          prefs[Keys.DAILY_QUEST_STREAK] = cloud.dailyQuestStreak
        }
      }
    }
  }
}

package com.example.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.intPreferencesKey
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.datastore.preferences.core.stringPreferencesKey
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
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "ludo_royale_prefs")

enum class ShopCategory {
  BOARD,
  DICE,
  TOKEN,
  AVATAR,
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
  // Random Match / Online Cup exclusive ranked & coin-earning stats
  val quickOnlinePlayed: Int = 0,
  val quickOnlineWins: Int = 0,
  val quickOnlinePodiums: Int = 0,
  val quickOnlineCaptures: Int = 0,
  val quickOnlineSixes: Int = 0,
  val quickOnlineCurrentStreak: Int = 0,
  val quickOnlineBestStreak: Int = 0,
  // Backend-synced online daily quests & economy state
  val isBackendEconomySynced: Boolean = false,
  val dailyMissionDayKey: String = "",
  val dailyMissions: List<DailyMissionProgress> = emptyList(),
  val dailyQuestStreak: Int = 0,
  val lastQuestClaimDayKey: String = "",
  val dailyGrandBonusClaimed: Boolean = false,
  // Backend-synced consecutive daily login rewards (0 when signed out)
  val dailyLoginStreak: Int = 0,
  val lastLoginRewardDayKey: String = "",
  val unlockedBadges: Set<String> = emptySet(),
  val equippedBadgeId: String = "",
  val claimedAchievementIds: Set<String> = emptySet(),
  val claimedRankRewardIds: Set<String> = emptySet(),
  val rewardedAdsClaimedToday: Int = 0,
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
  // Backend-only coin balance: 0 when signed out/offline; populated exclusively from Firestore /users/{uid}.
  val coins: Int = 0,
  val unlockedItems: Set<String> = DEFAULT_UNLOCKED_ITEMS,
  val equippedBoardTheme: String = "board_classic",
  val equippedDiceTheme: String = "dice_ivory",
  val equippedTokenStyle: String = "token_classic",
  // Playtime & monthly season tracking
  val totalPlayTimeSeconds: Long = 0L,
  val sessionsPlayed: Int = 0,
  val seasonKey: String = "",
  val seasonCarryoverTrophies: Int = 0,
  val seasonBaselinePlayed: Int = 0,
  val seasonBaselineWins: Int = 0,
  val seasonBaselinePodiums: Int = 0,
  val seasonBaselineCaptures: Int = 0,
  val seasonBaselineBestStreak: Int = 0,
  val seasonCurrentStreak: Int = 0,
  val seasonBestStreak: Int = 0,
  // Account moderation status synced from backend /users/{uid}
  val isAccountBlocked: Boolean = false,
  val blockedReason: String = "",
  // Backend-authoritative Player Value, tournament honors, and ad restriction / analytics
  val backendPlayerValueScore: Int = 0,
  val backendPlayerValueTier: String = "Rookie Roller",
  val tournamentChampionships: Int = 0,
  val tournamentRunnerUps: Int = 0,
  val totalAdsWatched: Int = 0,
  val totalRewardedAds: Int = 0,
  val totalAdRewardCoins: Int = 0,
  val adRestrictionActive: Boolean = false,
  val adRestrictionStartAtMs: Long = 0L,
  val adRestrictionEndAtMs: Long = 0L,
  val adRestrictionReason: String = "",
  // In-memory authoritative trophies synced from Firestore /leaderboard/{uid} (null when signed out/unloaded)
  val serverTrophies: Int? = null,
) {
  companion object {
    const val MAX_FREE_AVATAR_ID = 11
    const val MAX_AVATAR_ID = 19

    val DEFAULT_UNLOCKED_ITEMS = CoinEconomyCatalog.STARTER_FREE_ITEMS
  }

  val playerValueBreakdown: PlayerValueBreakdown
    get() = PlayerValueCalculator.fromStats(this)

  val adRestrictionState: com.example.ads.AdRestrictionState
    get() = com.example.ads.AdRestrictionState(
      active = adRestrictionActive,
      startAtMs = adRestrictionStartAtMs,
      endAtMs = adRestrictionEndAtMs,
      reason = adRestrictionReason,
    )

  fun isAdRestrictedAt(nowMs: Long = System.currentTimeMillis()): Boolean =
    adRestrictionState.isActiveAt(nowMs)

  val vsAiWinRatePercent: Int
    get() = if (vsAiPlayed == 0) 0 else ((vsAiWins * 100f) / vsAiPlayed).toInt()

  val quickOnlineWinRatePercent: Int
    get() = if (quickOnlinePlayed == 0) 0 else ((quickOnlineWins * 100f) / quickOnlinePlayed).toInt()

  val unclaimedMissionCount: Int
    get() = dailyMissions.count { it.canClaim } + if (canClaimDailyGrandBonus) 1 else 0

  val achievementProgressList: List<AchievementProgress>
    get() = AchievementsCatalog.achievementProgressList(this)

  val rankRewardProgressList: List<RankRewardProgress>
    get() = AchievementsCatalog.rankRewardProgressList(this)

  val unclaimedAchievementCount: Int
    get() = if (isBackendEconomySynced) achievementProgressList.count { it.canClaim } else 0

  val unclaimedRankRewardCount: Int
    get() = if (isBackendEconomySynced) rankRewardProgressList.count { it.canClaim } else 0

  val totalUnclaimedMissionAndAchievementCount: Int
    get() = unclaimedMissionCount + unclaimedAchievementCount

  val completedMissionCount: Int
    get() = dailyMissions.count { it.isCompleted }

  val allDailyQuestsClaimed: Boolean
    get() = dailyMissions.isNotEmpty() && dailyMissions.all { it.claimed }

  val canClaimDailyGrandBonus: Boolean
    get() = allDailyQuestsClaimed && !dailyGrandBonusClaimed

  val canClaimDailyLoginReward: Boolean
    get() = isBackendEconomySynced && lastLoginRewardDayKey != DailyLoginCatalog.currentUtcDayKey()

  val nextDailyLoginStreakDay: Int
    get() = if (!canClaimDailyLoginReward) {
      dailyLoginStreak.coerceAtLeast(1)
    } else {
      DailyLoginCatalog.computeNextStreak(dailyLoginStreak, lastLoginRewardDayKey)
    }

  val nextDailyLoginCycleDay: Int
    get() = ((nextDailyLoginStreakDay - 1) % DailyLoginCatalog.SEVEN_DAY_REWARDS.size) + 1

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
    val QUICK_ONLINE_OWNER_UID = stringPreferencesKey("quick_online_owner_uid")

    val TOTAL_PLAY_TIME_SECONDS = longPreferencesKey("total_play_time_seconds")
    val SESSIONS_PLAYED = intPreferencesKey("sessions_played")
    val SEASON_KEY = stringPreferencesKey("season_key")
    val SEASON_CARRYOVER_TROPHIES = intPreferencesKey("season_carryover_trophies")
    val SEASON_BASE_PLAYED = intPreferencesKey("season_base_played")
    val SEASON_BASE_WINS = intPreferencesKey("season_base_wins")
    val SEASON_BASE_PODIUMS = intPreferencesKey("season_base_podiums")
    val SEASON_BASE_CAPTURES = intPreferencesKey("season_base_captures")
    val SEASON_BASE_STREAK = intPreferencesKey("season_base_streak")
    val SEASON_CURRENT_STREAK = intPreferencesKey("season_current_streak")
    val SEASON_BEST_STREAK = intPreferencesKey("season_best_streak")
    val PENDING_SEASON_BONUS_KEY = stringPreferencesKey("pending_season_bonus_key")
    val PENDING_SEASON_BONUS_TROPHIES = intPreferencesKey("pending_season_bonus_trophies")

    val EQUIPPED_BADGE = stringPreferencesKey("equipped_badge")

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
    val emptyMissions = DailyMissionType.entries.map {
      DailyMissionProgress(type = it, current = 0, claimed = false)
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
      isBackendEconomySynced = false,
      dailyMissionDayKey = todayKey,
      dailyMissions = emptyMissions,
      dailyQuestStreak = 0,
      lastQuestClaimDayKey = "",
      dailyGrandBonusClaimed = false,
      unlockedBadges = emptySet(),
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
      coins = 0,
      unlockedItems = LudoStats.DEFAULT_UNLOCKED_ITEMS,
      equippedBoardTheme = prefs[Keys.EQUIPPED_BOARD] ?: "board_classic",
      equippedDiceTheme = prefs[Keys.EQUIPPED_DICE] ?: "dice_ivory",
      equippedTokenStyle = prefs[Keys.EQUIPPED_TOKEN] ?: "token_classic",
      totalPlayTimeSeconds = (prefs[Keys.TOTAL_PLAY_TIME_SECONDS] ?: 0L).coerceAtLeast(0L),
      sessionsPlayed = (prefs[Keys.SESSIONS_PLAYED] ?: 0).coerceAtLeast(0),
      seasonKey = prefs[Keys.SEASON_KEY] ?: "",
      seasonCarryoverTrophies = (prefs[Keys.SEASON_CARRYOVER_TROPHIES] ?: 0).coerceAtLeast(0),
      seasonBaselinePlayed = (prefs[Keys.SEASON_BASE_PLAYED] ?: 0).coerceAtLeast(0),
      seasonBaselineWins = (prefs[Keys.SEASON_BASE_WINS] ?: 0).coerceAtLeast(0),
      seasonBaselinePodiums = (prefs[Keys.SEASON_BASE_PODIUMS] ?: 0).coerceAtLeast(0),
      seasonBaselineCaptures = (prefs[Keys.SEASON_BASE_CAPTURES] ?: 0).coerceAtLeast(0),
      seasonBaselineBestStreak = (prefs[Keys.SEASON_BASE_STREAK] ?: 0).coerceAtLeast(0),
      seasonCurrentStreak = (prefs[Keys.SEASON_CURRENT_STREAK] ?: 0).coerceAtLeast(0),
      seasonBestStreak = (prefs[Keys.SEASON_BEST_STREAK] ?: 0).coerceAtLeast(0),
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
    context.dataStore.edit { prefs -> prefs[Keys.IS_MUTED] = muted }
  }

  suspend fun setMusicEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.IS_MUSIC_ENABLED] = enabled }
  }

  suspend fun setVibrationEnabled(enabled: Boolean) {
    context.dataStore.edit { prefs -> prefs[Keys.IS_VIBRATION_ENABLED] = enabled }
  }

  suspend fun updateProfile(name: String, avatarId: Int) {
    context.dataStore.edit { prefs ->
      prefs[Keys.PROFILE_NAME] = name.trim().ifEmpty { "Player 1" }.take(16)
      prefs[Keys.AVATAR_ID] = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
    }
  }

  /**
   * Equips an item only if it is a starter free item or unlocked on the backend profile.
   * Paid purchases never occur offline or in local DataStore.
   */
  suspend fun equipCosmeticLocally(
    itemId: String,
    category: ShopCategory,
    cloudUnlockedItems: Set<String> = emptySet(),
  ): Boolean {
    val allowed = LudoStats.DEFAULT_UNLOCKED_ITEMS + cloudUnlockedItems
    if (itemId !in allowed) return false
    context.dataStore.edit { prefs ->
      when (category) {
        ShopCategory.BOARD -> prefs[Keys.EQUIPPED_BOARD] = itemId
        ShopCategory.DICE -> prefs[Keys.EQUIPPED_DICE] = itemId
        ShopCategory.TOKEN -> prefs[Keys.EQUIPPED_TOKEN] = itemId
        ShopCategory.AVATAR -> {
          val avatarId = CoinEconomyCatalog.avatarIdForShopItem(itemId)
          if (avatarId != null) {
            prefs[Keys.AVATAR_ID] = avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
          }
        }
      }
    }
    return true
  }

  suspend fun equipProfileBadgeLocally(
    badgeId: String,
    cloudUnlockedBadges: Set<String> = emptySet(),
  ) {
    if (badgeId.isNotEmpty() && badgeId !in cloudUnlockedBadges) return
    context.dataStore.edit { prefs ->
      prefs[Keys.EQUIPPED_BADGE] = badgeId
    }
  }

  /**
   * Records match gameplay statistics only.
   * Offline, local, and Friends matches earn STRICTLY ZERO Coins (`MatchCoinBreakdown()`).
   * Online Random Match and Tournament Coins are minted and verified solely in Firestore.
   */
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
  ): MatchCoinBreakdown {
    players.firstOrNull { it.color in winningColors } ?: return MatchCoinBreakdown()
    // Offline/local matches never record stats or earn Coins — stats are strictly online-only.
    if (!isOnlineMatch) return MatchCoinBreakdown()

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
    val isRankedOnline = isQuickOnlineMatch

    // Ranked Random Match & Online Coin Cups yield verified Coins; Friends matches stay 0 Coins.
    val expectedOnlineBreakdown = MatchRewardCalculator.calculate(
      isQuickOnline = isRankedOnline,
      rank = effectiveRank,
      earnedFirstOpeningBonus = earnedFirstOpeningBonus,
      earnedFirstHomeBonus = earnedFirstHomeBonus,
    )

    context.dataStore.edit { prefs ->
      prefs[Keys.GAMES_PLAYED] = (prefs[Keys.GAMES_PLAYED] ?: 0) + 1
      prefs[Keys.TOTAL_CAPTURES] = (prefs[Keys.TOTAL_CAPTURES] ?: 0) + humanCaptures
      prefs[Keys.TOTAL_SIXES] = (prefs[Keys.TOTAL_SIXES] ?: 0) + humanSixes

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

      if (isRankedOnline) {
        prefs[Keys.QUICK_ONLINE_PLAYED] = (prefs[Keys.QUICK_ONLINE_PLAYED] ?: 0) + 1
        prefs[Keys.QUICK_ONLINE_CAPTURES] = (prefs[Keys.QUICK_ONLINE_CAPTURES] ?: 0) + humanCaptures
        prefs[Keys.QUICK_ONLINE_SIXES] = (prefs[Keys.QUICK_ONLINE_SIXES] ?: 0) + humanSixes
        if (effectiveRank in 1..3) {
          prefs[Keys.QUICK_ONLINE_PODIUMS] = (prefs[Keys.QUICK_ONLINE_PODIUMS] ?: 0) + 1
        }

        if (localHumanWon) {
          prefs[Keys.GAMES_WON] = (prefs[Keys.GAMES_WON] ?: 0) + 1
          prefs[Keys.QUICK_ONLINE_WINS] = (prefs[Keys.QUICK_ONLINE_WINS] ?: 0) + 1

          val qStreak = (prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] = qStreak
          val qBest = prefs[Keys.QUICK_ONLINE_BEST_STREAK] ?: 0
          if (qStreak > qBest) prefs[Keys.QUICK_ONLINE_BEST_STREAK] = qStreak

          val sStreak = (prefs[Keys.SEASON_CURRENT_STREAK] ?: 0) + 1
          prefs[Keys.SEASON_CURRENT_STREAK] = sStreak
          val sBest = prefs[Keys.SEASON_BEST_STREAK] ?: 0
          if (sStreak > sBest) prefs[Keys.SEASON_BEST_STREAK] = sStreak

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
          prefs[Keys.SEASON_CURRENT_STREAK] = 0
          prefs[Keys.CURRENT_STREAK] = 0
        }
      } else {
        if (localHumanWon) {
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
    return expectedOnlineBreakdown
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
      prefs[Keys.SEASON_KEY] = SeasonSystem.currentUtcSeasonKey()
      prefs[Keys.SEASON_CARRYOVER_TROPHIES] = 0
      prefs[Keys.SEASON_BASE_PLAYED] = 0
      prefs[Keys.SEASON_BASE_WINS] = 0
      prefs[Keys.SEASON_BASE_PODIUMS] = 0
      prefs[Keys.SEASON_BASE_CAPTURES] = 0
      prefs[Keys.SEASON_BASE_STREAK] = 0
      prefs[Keys.SEASON_CURRENT_STREAK] = 0
      prefs[Keys.SEASON_BEST_STREAK] = 0
    }
  }

  suspend fun clearAllForAccountDeletion() {
    resetStats()
    context.dataStore.edit { prefs ->
      prefs[Keys.PROFILE_NAME] = "Player 1"
      prefs[Keys.AVATAR_ID] = 0
      prefs[Keys.EQUIPPED_BOARD] = "board_classic"
      prefs[Keys.EQUIPPED_DICE] = "dice_ivory"
      prefs[Keys.EQUIPPED_TOKEN] = "token_classic"
      prefs[Keys.EQUIPPED_BADGE] = ""
      prefs[Keys.TOTAL_PLAY_TIME_SECONDS] = 0L
      prefs[Keys.SESSIONS_PLAYED] = 0
      prefs[Keys.QUICK_ONLINE_OWNER_UID] = ""
      prefs[Keys.PENDING_SEASON_BONUS_KEY] = ""
      prefs[Keys.PENDING_SEASON_BONUS_TROPHIES] = 0
    }
  }

  suspend fun addPlayTimeAndSession(deltaSeconds: Long, incrementSession: Boolean) {
    val safeDelta = deltaSeconds.coerceIn(0L, 7200L)
    if (safeDelta == 0L && !incrementSession) return
    context.dataStore.edit { prefs ->
      if (safeDelta > 0L) {
        prefs[Keys.TOTAL_PLAY_TIME_SECONDS] = (prefs[Keys.TOTAL_PLAY_TIME_SECONDS] ?: 0L) + safeDelta
      }
      if (incrementSession) {
        prefs[Keys.SESSIONS_PLAYED] = (prefs[Keys.SESSIONS_PLAYED] ?: 0) + 1
      }
    }
  }

  /**
   * Checks if the UTC calendar month rolled over since the player's last active season.
   * When a new month begins, applies trophy decay + rank down, records any earned
   * end-of-season bonus Coins reward to claim on cloud sync, and snapshots baselines.
   */
  suspend fun ensureCurrentSeason(
    currentSeasonKey: String = SeasonSystem.currentUtcSeasonKey(),
  ): Boolean {
    return ensureCurrentSeasonWithRollover(currentSeasonKey).rolledOver
  }

  suspend fun ensureCurrentSeasonWithRollover(
    currentSeasonKey: String = SeasonSystem.currentUtcSeasonKey(),
  ): SeasonRolloverResult {
    var result = SeasonRolloverResult(
      rolledOver = false,
      newSeasonKey = currentSeasonKey,
    )
    context.dataStore.edit { prefs ->
      val storedKey = prefs[Keys.SEASON_KEY] ?: ""
      val played = (prefs[Keys.QUICK_ONLINE_PLAYED] ?: 0).coerceAtLeast(0)
      val wins = (prefs[Keys.QUICK_ONLINE_WINS] ?: 0).coerceAtLeast(0)
      val podiums = (prefs[Keys.QUICK_ONLINE_PODIUMS] ?: 0).coerceAtLeast(0)
      val captures = (prefs[Keys.QUICK_ONLINE_CAPTURES] ?: 0).coerceAtLeast(0)
      val bestStreak = (prefs[Keys.QUICK_ONLINE_BEST_STREAK] ?: 0).coerceAtLeast(0)

      if (storedKey.isBlank()) {
        prefs[Keys.SEASON_KEY] = currentSeasonKey
        prefs[Keys.SEASON_CARRYOVER_TROPHIES] = 0
        prefs[Keys.SEASON_BASE_PLAYED] = 0
        prefs[Keys.SEASON_BASE_WINS] = 0
        prefs[Keys.SEASON_BASE_PODIUMS] = 0
        prefs[Keys.SEASON_BASE_CAPTURES] = 0
        prefs[Keys.SEASON_BASE_STREAK] = 0
        prefs[Keys.SEASON_CURRENT_STREAK] = (prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] ?: 0).coerceAtLeast(0)
        prefs[Keys.SEASON_BEST_STREAK] = bestStreak
        result = SeasonRolloverResult(
          rolledOver = false,
          previousSeasonKey = currentSeasonKey,
          newSeasonKey = currentSeasonKey,
        )
      } else if (SeasonSystem.shouldRollOverSeason(storedKey, currentSeasonKey)) {
        val currentStats = LudoStats(
          quickOnlinePlayed = played,
          quickOnlineWins = wins,
          quickOnlinePodiums = podiums,
          quickOnlineCaptures = captures,
          quickOnlineBestStreak = bestStreak,
          seasonKey = storedKey,
          seasonCarryoverTrophies = (prefs[Keys.SEASON_CARRYOVER_TROPHIES] ?: 0).coerceAtLeast(0),
          seasonBaselinePlayed = (prefs[Keys.SEASON_BASE_PLAYED] ?: 0).coerceAtLeast(0),
          seasonBaselineWins = (prefs[Keys.SEASON_BASE_WINS] ?: 0).coerceAtLeast(0),
          seasonBaselinePodiums = (prefs[Keys.SEASON_BASE_PODIUMS] ?: 0).coerceAtLeast(0),
          seasonBaselineCaptures = (prefs[Keys.SEASON_BASE_CAPTURES] ?: 0).coerceAtLeast(0),
          seasonBaselineBestStreak = (prefs[Keys.SEASON_BASE_STREAK] ?: 0).coerceAtLeast(0),
          seasonBestStreak = (prefs[Keys.SEASON_BEST_STREAK] ?: 0).coerceAtLeast(0),
        )
        val prevTrophies = LudoLeagueSystem.computeTrophies(currentStats)
        val decayedCarryover = SeasonSystem.decayTrophiesForNewMonth(prevTrophies)
        val bonusCoins = SeasonSystem.seasonEndBonusCoins(prevTrophies)
        val prevTier = LudoLeagueSystem.tierForTrophies(prevTrophies).title
        val newTier = LudoLeagueSystem.tierForTrophies(decayedCarryover).title

        prefs[Keys.SEASON_KEY] = currentSeasonKey
        prefs[Keys.SEASON_CARRYOVER_TROPHIES] = decayedCarryover
        prefs[Keys.SEASON_BASE_PLAYED] = played
        prefs[Keys.SEASON_BASE_WINS] = wins
        prefs[Keys.SEASON_BASE_PODIUMS] = podiums
        prefs[Keys.SEASON_BASE_CAPTURES] = captures
        prefs[Keys.SEASON_BASE_STREAK] = bestStreak
        prefs[Keys.SEASON_CURRENT_STREAK] = 0
        prefs[Keys.SEASON_BEST_STREAK] = 0
        if (bonusCoins > 0) {
          prefs[Keys.PENDING_SEASON_BONUS_KEY] = storedKey
          prefs[Keys.PENDING_SEASON_BONUS_TROPHIES] = prevTrophies
        }
        result = SeasonRolloverResult(
          rolledOver = true,
          previousSeasonKey = storedKey,
          newSeasonKey = currentSeasonKey,
          previousTrophies = prevTrophies,
          newTrophies = decayedCarryover,
          previousTierTitle = prevTier,
          newTierTitle = newTier,
          bonusCoins = bonusCoins,
        )
      } else {
        result = SeasonRolloverResult(
          rolledOver = false,
          previousSeasonKey = storedKey,
          newSeasonKey = currentSeasonKey,
        )
      }
    }
    return result
  }

  suspend fun getPendingSeasonBonus(): Pair<String, Int>? {
    val prefs = context.dataStore.data.first()
    val key = prefs[Keys.PENDING_SEASON_BONUS_KEY].orEmpty()
    val trophies = prefs[Keys.PENDING_SEASON_BONUS_TROPHIES] ?: 0
    return if (SeasonSystem.isValidSeasonKey(key) && SeasonSystem.seasonEndBonusCoins(trophies) > 0) {
      key to trophies
    } else {
      null
    }
  }

  suspend fun clearPendingSeasonBonus(seasonKey: String) {
    context.dataStore.edit { prefs ->
      if ((prefs[Keys.PENDING_SEASON_BONUS_KEY] ?: "") == seasonKey) {
        prefs[Keys.PENDING_SEASON_BONUS_KEY] = ""
        prefs[Keys.PENDING_SEASON_BONUS_TROPHIES] = 0
      }
    }
  }

  suspend fun mergeCloudProfile(cloud: UserProfile) {
    context.dataStore.edit { prefs ->
      val localGames = prefs[Keys.GAMES_PLAYED] ?: 0
      val cloudItems = LudoStats.DEFAULT_UNLOCKED_ITEMS + cloud.unlockedItems
      if (localGames == 0 && cloud.gamesPlayed > 0) {
        if (cloud.displayName.isNotBlank() && (prefs[Keys.PROFILE_NAME] ?: "Player 1") == "Player 1") {
          prefs[Keys.PROFILE_NAME] = cloud.displayName.take(16)
        }
        val safeCloudAvatar = if (CoinEconomyCatalog.isAvatarOwned(cloud.avatarId, cloudItems)) {
          cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
        } else {
          0
        }
        prefs[Keys.AVATAR_ID] = safeCloudAvatar
        prefs[Keys.GAMES_PLAYED] = cloud.gamesPlayed
        prefs[Keys.GAMES_WON] = cloud.gamesWon
        prefs[Keys.TOTAL_CAPTURES] = cloud.totalCaptures
        prefs[Keys.TOTAL_SIXES] = cloud.totalSixes
      } else {
        val currentLocalAvatar = prefs[Keys.AVATAR_ID] ?: 0
        if (!CoinEconomyCatalog.isAvatarOwned(currentLocalAvatar, cloudItems)) {
          prefs[Keys.AVATAR_ID] = if (CoinEconomyCatalog.isAvatarOwned(cloud.avatarId, cloudItems)) {
            cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
          } else {
            0
          }
        } else if (cloud.avatarId > LudoStats.MAX_FREE_AVATAR_ID && CoinEconomyCatalog.isAvatarOwned(cloud.avatarId, cloudItems)) {
          prefs[Keys.AVATAR_ID] = cloud.avatarId.coerceIn(0, LudoStats.MAX_AVATAR_ID)
        }
      }
      val localPlayTime = prefs[Keys.TOTAL_PLAY_TIME_SECONDS] ?: 0L
      if (cloud.totalPlayTimeSeconds > localPlayTime) {
        prefs[Keys.TOTAL_PLAY_TIME_SECONDS] = cloud.totalPlayTimeSeconds
      }
      val localSessions = prefs[Keys.SESSIONS_PLAYED] ?: 0
      if (cloud.sessionsPlayed > localSessions) {
        prefs[Keys.SESSIONS_PLAYED] = cloud.sessionsPlayed
      }
      val storedSeason = prefs[Keys.SEASON_KEY] ?: ""
      if (storedSeason.isBlank() && cloud.seasonKey.isNotBlank()) {
        prefs[Keys.SEASON_KEY] = cloud.seasonKey
        prefs[Keys.SEASON_CARRYOVER_TROPHIES] = cloud.seasonCarryoverTrophies.coerceAtLeast(0)
      }
      if (cloud.equippedBoardTheme in cloudItems) {
        prefs[Keys.EQUIPPED_BOARD] = cloud.equippedBoardTheme
      }
      if (cloud.equippedDiceTheme in cloudItems) {
        prefs[Keys.EQUIPPED_DICE] = cloud.equippedDiceTheme
      }
      if (cloud.equippedTokenStyle in cloudItems) {
        prefs[Keys.EQUIPPED_TOKEN] = cloud.equippedTokenStyle
      }
      if (cloud.equippedBadgeId.isNotBlank() && cloud.equippedBadgeId in cloud.unlockedBadges) {
        prefs[Keys.EQUIPPED_BADGE] = cloud.equippedBadgeId
      }
    }
  }

  suspend fun ensureQuickOnlineStatsOwner(uid: String) {
    context.dataStore.edit { prefs ->
      val previousOwner = prefs[Keys.QUICK_ONLINE_OWNER_UID]
      if (previousOwner != null && previousOwner != uid) {
        prefs[Keys.QUICK_ONLINE_PLAYED] = 0
        prefs[Keys.QUICK_ONLINE_WINS] = 0
        prefs[Keys.QUICK_ONLINE_PODIUMS] = 0
        prefs[Keys.QUICK_ONLINE_CAPTURES] = 0
        prefs[Keys.QUICK_ONLINE_SIXES] = 0
        prefs[Keys.QUICK_ONLINE_CURRENT_STREAK] = 0
        prefs[Keys.QUICK_ONLINE_BEST_STREAK] = 0
        prefs[Keys.SEASON_CARRYOVER_TROPHIES] = 0
        prefs[Keys.SEASON_BASE_PLAYED] = 0
        prefs[Keys.SEASON_BASE_WINS] = 0
        prefs[Keys.SEASON_BASE_PODIUMS] = 0
        prefs[Keys.SEASON_BASE_CAPTURES] = 0
        prefs[Keys.SEASON_BASE_STREAK] = 0
        prefs[Keys.SEASON_CURRENT_STREAK] = 0
        prefs[Keys.SEASON_BEST_STREAK] = 0
      }
      prefs[Keys.QUICK_ONLINE_OWNER_UID] = uid
    }
  }
}

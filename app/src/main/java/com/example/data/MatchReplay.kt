package com.example.data

import android.content.Context
import com.example.game.AiDifficulty
import com.example.game.BoardLayout
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.ChessPromotion
import com.example.game.LudoRules
import com.example.game.PlayerColor
import com.example.game.PlayerConfig
import com.example.game.PlayerStanding
import com.example.game.ThreeSixesPenalty
import com.example.game.TokenState
import com.example.game.WinCondition
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

enum class ReplayEventType(val badgeLabel: String) {
  START("Start"),
  DICE_ROLL("Roll"),
  TOKEN_MOVE("Move"),
  SKIP("Skip"),
  PENALTY("Penalty"),
  MATCH_END("Finish"),
}

data class ReplayFrame(
  val stepIndex: Int,
  val turnNumber: Int,
  val actorColor: PlayerColor,
  val eventType: ReplayEventType,
  val diceValues: List<Int> = emptyList(),
  val usedDieValue: Int? = null,
  val movedTokenIds: List<Int> = emptyList(),
  val fromProgress: Int? = null,
  val toProgress: Int? = null,
  val capturedTokens: List<Pair<PlayerColor, Int>> = emptyList(),
  val reachedGoal: Boolean = false,
  val promotedPiece: ChessPromotion? = null,
  val summary: String,
  val tokenProgressByColor: Map<PlayerColor, List<Int>>,
  val tokenPromotionsByColor: Map<PlayerColor, List<ChessPromotion?>> = emptyMap(),
  val capturesByPlayer: Map<PlayerColor, Int> = emptyMap(),
)

data class MatchReplay(
  val matchId: String,
  val recordedAtMillis: Long,
  val modeLabel: String,
  val players: List<PlayerConfig>,
  val rules: LudoRules,
  val winningColors: List<PlayerColor>,
  val standings: List<PlayerStanding>,
  val totalTurns: Int,
  val boardThemeId: String = "board_classic",
  val diceThemeId: String = "dice_ivory",
  val tokenStyleId: String = "token_classic",
  val frames: List<ReplayFrame>,
) {
  val totalRolls: Int
    get() = frames.count { it.eventType == ReplayEventType.DICE_ROLL }

  val totalMoves: Int
    get() = frames.count { it.eventType == ReplayEventType.TOKEN_MOVE }

  val totalCaptures: Int
    get() = frames.sumOf { it.capturedTokens.size }

  fun playerFor(color: PlayerColor): PlayerConfig? = players.firstOrNull { it.color == color }

  fun winnerHeadline(): String {
    val winners = players.filter { it.color in winningColors }
    return if (winners.size > 1) {
      val teamNum = winners.first().teamId + 1
      "Team $teamNum (${winners.joinToString(" & ") { it.name }})"
    } else {
      winners.firstOrNull()?.name ?: winningColors.firstOrNull()?.displayName ?: "Winner"
    }
  }

  fun tokensAtFrame(frameIndex: Int): Map<PlayerColor, List<TokenState>> {
    val frame = frames.getOrNull(frameIndex.coerceIn(0, (frames.size - 1).coerceAtLeast(0)))
    val layout = BoardLayout.forPlayerCount(players.size)
    val count = rules.tokensPerPlayer.coerceIn(1, 4)
    return players.associate { player ->
      val progresses = frame?.tokenProgressByColor?.get(player.color).orEmpty()
      val promos = frame?.tokenPromotionsByColor?.get(player.color).orEmpty()
      player.color to List(count) { idx ->
        TokenState(
          id = idx,
          color = player.color,
          progress = progresses.getOrElse(idx) { -1 },
          layout = layout,
          boardSlot = player.boardSlot,
          promotedPiece = promos.getOrNull(idx),
        )
      }
    }
  }
}

object MatchReplayCodec {

  fun snapshotTokenProgress(tokens: Map<PlayerColor, List<TokenState>>): Map<PlayerColor, List<Int>> =
    tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.progress } }

  fun snapshotTokenPromotions(
    tokens: Map<PlayerColor, List<TokenState>>,
  ): Map<PlayerColor, List<ChessPromotion?>> =
    tokens.mapValues { (_, list) -> list.sortedBy { it.id }.map { it.promotedPiece } }

  fun encode(replay: MatchReplay): String {
    val root = JSONObject()
    root.put("matchId", replay.matchId)
    root.put("recordedAtMillis", replay.recordedAtMillis)
    root.put("modeLabel", replay.modeLabel)
    root.put("totalTurns", replay.totalTurns)
    root.put("boardThemeId", replay.boardThemeId)
    root.put("diceThemeId", replay.diceThemeId)
    root.put("tokenStyleId", replay.tokenStyleId)

    root.put(
      "winningColors",
      JSONArray().apply { replay.winningColors.forEach { put(it.name) } },
    )
    root.put("rules", encodeRules(replay.rules))
    root.put(
      "players",
      JSONArray().apply { replay.players.forEach { put(encodePlayer(it)) } },
    )
    root.put(
      "standings",
      JSONArray().apply { replay.standings.forEach { put(encodeStanding(it)) } },
    )
    root.put(
      "frames",
      JSONArray().apply { replay.frames.forEach { put(encodeFrame(it)) } },
    )
    return root.toString()
  }

  fun decode(rawJson: String): MatchReplay? = runCatching {
    if (rawJson.isBlank()) return null
    val root = JSONObject(rawJson)
    val playersArr = root.getJSONArray("players")
    val players = List(playersArr.length()) { i -> decodePlayer(playersArr.getJSONObject(i)) }
    if (players.isEmpty()) return null

    val rules = decodeRules(root.getJSONObject("rules"))
    val winningArr = root.getJSONArray("winningColors")
    val winningColors = List(winningArr.length()) { i ->
      PlayerColor.valueOf(winningArr.getString(i))
    }

    val standingsArr = root.optJSONArray("standings")
    val standings = if (standingsArr != null) {
      List(standingsArr.length()) { i -> decodeStanding(standingsArr.getJSONObject(i), players) }
    } else {
      emptyList()
    }

    val framesArr = root.getJSONArray("frames")
    val frames = List(framesArr.length()) { i -> decodeFrame(framesArr.getJSONObject(i)) }
    if (frames.isEmpty()) return null

    MatchReplay(
      matchId = root.optString("matchId", "replay"),
      recordedAtMillis = root.optLong("recordedAtMillis", 0L),
      modeLabel = root.optString("modeLabel", "Match"),
      players = players,
      rules = rules,
      winningColors = winningColors,
      standings = standings,
      totalTurns = root.optInt("totalTurns", 1),
      boardThemeId = root.optString("boardThemeId", "board_classic"),
      diceThemeId = root.optString("diceThemeId", "dice_ivory"),
      tokenStyleId = root.optString("tokenStyleId", "token_classic"),
      frames = frames,
    )
  }.getOrNull()

  private fun encodePlayer(player: PlayerConfig): JSONObject = JSONObject().apply {
    put("seatIndex", player.seatIndex)
    put("color", player.color.name)
    put("name", player.name)
    put("isAi", player.isAi)
    put("difficulty", player.difficulty.name)
    put("teamId", player.teamId)
    put("active", player.active)
    put("boardSlot", player.boardSlot)
    put("tokenStyleId", player.tokenStyleId.ifBlank { "token_classic" })
  }

  private fun decodePlayer(obj: JSONObject): PlayerConfig {
    val color = PlayerColor.valueOf(obj.getString("color"))
    return PlayerConfig(
      seatIndex = obj.optInt("seatIndex", 0),
      color = color,
      name = obj.optString("name", color.displayName),
      isAi = obj.optBoolean("isAi", false),
      difficulty = runCatching { AiDifficulty.valueOf(obj.optString("difficulty")) }
        .getOrDefault(AiDifficulty.MEDIUM),
      teamId = obj.optInt("teamId", 0),
      active = obj.optBoolean("active", true),
      boardSlot = obj.optInt("boardSlot", color.defaultBoardSlot),
      tokenStyleId = obj.optString("tokenStyleId", "token_classic").ifBlank { "token_classic" },
    )
  }

  private fun encodeRules(rules: LudoRules): JSONObject = JSONObject().apply {
    put("needSixToLeaveHome", rules.needSixToLeaveHome)
    put("needOneOrSixToLeaveHome", rules.needOneOrSixToLeaveHome)
    put("tokensPerPlayer", rules.tokensPerPlayer)
    put("captureMode", rules.captureMode.name)
    put("needSixToCapture", rules.needSixToCapture)
    put("capturePenalty", rules.capturePenalty.name)
    put("safeStarSquares", rules.safeStarSquares)
    put("extraTurnOnSix", rules.extraTurnOnSix)
    put("extraTurnOnCapture", rules.extraTurnOnCapture)
    put("extraTurnOnCenter", rules.extraTurnOnCenter)
    put("threeSixesPenalty", rules.threeSixesPenalty.name)
    put("diceCount", rules.diceCount)
    put("blockingEnabled", rules.blockingEnabled)
    put("exactRollToCenter", rules.exactRollToCenter)
    put("mustMoveIfAvailable", rules.mustMoveIfAvailable)
    put("stackedTokensMoveTogether", rules.stackedTokensMoveTogether)
    put("winCondition", rules.winCondition.name)
    put("teamMode", rules.teamMode)
    put("turnTimerSeconds", rules.turnTimerSeconds)
  }

  private fun decodeRules(obj: JSONObject): LudoRules = LudoRules(
    needSixToLeaveHome = obj.optBoolean("needSixToLeaveHome", true),
    needOneOrSixToLeaveHome = obj.optBoolean("needOneOrSixToLeaveHome", false),
    tokensPerPlayer = obj.optInt("tokensPerPlayer", 4).coerceIn(1, 4),
    captureMode = runCatching { CaptureMode.valueOf(obj.optString("captureMode")) }
      .getOrDefault(CaptureMode.NORMAL),
    needSixToCapture = obj.optBoolean("needSixToCapture", false),
    capturePenalty = runCatching { CapturePenalty.valueOf(obj.optString("capturePenalty")) }
      .getOrDefault(CapturePenalty.RETURN_HOME),
    safeStarSquares = obj.optBoolean("safeStarSquares", true),
    extraTurnOnSix = obj.optBoolean("extraTurnOnSix", true),
    extraTurnOnCapture = obj.optBoolean("extraTurnOnCapture", true),
    extraTurnOnCenter = obj.optBoolean("extraTurnOnCenter", true),
    threeSixesPenalty = runCatching { ThreeSixesPenalty.valueOf(obj.optString("threeSixesPenalty")) }
      .getOrDefault(ThreeSixesPenalty.LOSE_TURN),
    diceCount = obj.optInt("diceCount", 1).coerceIn(1, 2),
    blockingEnabled = obj.optBoolean("blockingEnabled", false),
    exactRollToCenter = obj.optBoolean("exactRollToCenter", true),
    mustMoveIfAvailable = obj.optBoolean("mustMoveIfAvailable", true),
    stackedTokensMoveTogether = obj.optBoolean("stackedTokensMoveTogether", false),
    winCondition = runCatching { WinCondition.valueOf(obj.optString("winCondition")) }
      .getOrDefault(WinCondition.FIRST_TO_FINISH),
    teamMode = obj.optBoolean("teamMode", false),
    turnTimerSeconds = obj.optInt("turnTimerSeconds", 0),
  )

  private fun encodeStanding(s: PlayerStanding): JSONObject = JSONObject().apply {
    put("rank", s.rank)
    put("playerColor", s.player.color.name)
    put("finishedCount", s.finishedCount)
    put("totalTokens", s.totalTokens)
    put("totalProgress", s.totalProgress)
    put("capturesMade", s.capturesMade)
    put("finishedOrder", s.finishedOrder)
  }

  private fun decodeStanding(obj: JSONObject, players: List<PlayerConfig>): PlayerStanding {
    val color = PlayerColor.valueOf(obj.getString("playerColor"))
    val player = players.firstOrNull { it.color == color } ?: players.first()
    return PlayerStanding(
      rank = obj.optInt("rank", 1),
      player = player,
      finishedCount = obj.optInt("finishedCount", 0),
      totalTokens = obj.optInt("totalTokens", 4),
      totalProgress = obj.optInt("totalProgress", 0),
      capturesMade = obj.optInt("capturesMade", 0),
      finishedOrder = obj.optInt("finishedOrder", 0),
    )
  }

  private fun encodeFrame(frame: ReplayFrame): JSONObject = JSONObject().apply {
    put("stepIndex", frame.stepIndex)
    put("turnNumber", frame.turnNumber)
    put("actorColor", frame.actorColor.name)
    put("eventType", frame.eventType.name)
    put("diceValues", JSONArray().apply { frame.diceValues.forEach { put(it) } })
    if (frame.usedDieValue != null) put("usedDieValue", frame.usedDieValue)
    put("movedTokenIds", JSONArray().apply { frame.movedTokenIds.forEach { put(it) } })
    if (frame.fromProgress != null) put("fromProgress", frame.fromProgress)
    if (frame.toProgress != null) put("toProgress", frame.toProgress)
    put(
      "capturedTokens",
      JSONArray().apply {
        frame.capturedTokens.forEach { (c, id) ->
          put(JSONObject().apply {
            put("color", c.name)
            put("tokenId", id)
          })
        }
      },
    )
    put("reachedGoal", frame.reachedGoal)
    if (frame.promotedPiece != null) put("promotedPiece", frame.promotedPiece.name)
    put("summary", frame.summary)

    val progObj = JSONObject()
    frame.tokenProgressByColor.forEach { (color, list) ->
      progObj.put(color.name, JSONArray().apply { list.forEach { put(it) } })
    }
    put("tokenProgressByColor", progObj)

    val promoObj = JSONObject()
    frame.tokenPromotionsByColor.forEach { (color, list) ->
      if (list.any { it != null }) {
        promoObj.put(color.name, JSONArray().apply { list.forEach { put(it?.name ?: "") } })
      }
    }
    put("tokenPromotionsByColor", promoObj)

    val capObj = JSONObject()
    frame.capturesByPlayer.forEach { (color, count) ->
      capObj.put(color.name, count)
    }
    put("capturesByPlayer", capObj)
  }

  private fun decodeFrame(obj: JSONObject): ReplayFrame {
    val diceArr = obj.optJSONArray("diceValues")
    val diceValues = if (diceArr != null) List(diceArr.length()) { diceArr.getInt(it) } else emptyList()
    val movedArr = obj.optJSONArray("movedTokenIds")
    val movedIds = if (movedArr != null) List(movedArr.length()) { movedArr.getInt(it) } else emptyList()

    val capArr = obj.optJSONArray("capturedTokens")
    val captured = if (capArr != null) {
      List(capArr.length()) { idx ->
        val cObj = capArr.getJSONObject(idx)
        PlayerColor.valueOf(cObj.getString("color")) to cObj.getInt("tokenId")
      }
    } else {
      emptyList()
    }

    val progObj = obj.getJSONObject("tokenProgressByColor")
    val progMap = buildMap<PlayerColor, List<Int>> {
      val keys = progObj.keys()
      while (keys.hasNext()) {
        val k = keys.next()
        val color = PlayerColor.valueOf(k)
        val arr = progObj.getJSONArray(k)
        put(color, List(arr.length()) { arr.getInt(it) })
      }
    }

    val promoObj = obj.optJSONObject("tokenPromotionsByColor")
    val promoMap = if (promoObj != null) {
      buildMap<PlayerColor, List<ChessPromotion?>> {
        val keys = promoObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          val color = PlayerColor.valueOf(k)
          val arr = promoObj.getJSONArray(k)
          put(
            color,
            List(arr.length()) { idx ->
              arr.optString(idx).takeIf { it.isNotBlank() }?.let { raw ->
                runCatching { ChessPromotion.valueOf(raw) }.getOrNull()
              }
            },
          )
        }
      }
    } else {
      emptyMap()
    }

    val capsByObj = obj.optJSONObject("capturesByPlayer")
    val capsByMap = if (capsByObj != null) {
      buildMap<PlayerColor, Int> {
        val keys = capsByObj.keys()
        while (keys.hasNext()) {
          val k = keys.next()
          put(PlayerColor.valueOf(k), capsByObj.optInt(k, 0))
        }
      }
    } else {
      emptyMap()
    }

    return ReplayFrame(
      stepIndex = obj.getInt("stepIndex"),
      turnNumber = obj.optInt("turnNumber", 1),
      actorColor = PlayerColor.valueOf(obj.getString("actorColor")),
      eventType = ReplayEventType.valueOf(obj.getString("eventType")),
      diceValues = diceValues,
      usedDieValue = if (obj.has("usedDieValue")) obj.getInt("usedDieValue") else null,
      movedTokenIds = movedIds,
      fromProgress = if (obj.has("fromProgress")) obj.getInt("fromProgress") else null,
      toProgress = if (obj.has("toProgress")) obj.getInt("toProgress") else null,
      capturedTokens = captured,
      reachedGoal = obj.optBoolean("reachedGoal", false),
      promotedPiece = obj.optString("promotedPiece").takeIf { it.isNotBlank() }?.let { raw ->
        runCatching { ChessPromotion.valueOf(raw) }.getOrNull()
      },
      summary = obj.optString("summary", ""),
      tokenProgressByColor = progMap,
      tokenPromotionsByColor = promoMap,
      capturesByPlayer = capsByMap,
    )
  }
}

class MatchReplayRepository(private val context: Context) {

  private val maxHistorySize = 5

  private val replayFile: File
    get() = File(context.filesDir, "last_match_replay.json")

  private val historyFile: File
    get() = File(context.filesDir, "recent_match_replays.json")

  private val _recentReplays = MutableStateFlow(readHistoryFromDisk())
  val recentReplays: StateFlow<List<MatchReplay>> = _recentReplays.asStateFlow()

  private val _lastReplay = MutableStateFlow(_recentReplays.value.firstOrNull() ?: readFromDisk())
  val lastReplay: StateFlow<MatchReplay?> = _lastReplay.asStateFlow()

  private fun readFromDisk(): MatchReplay? {
    val file = replayFile
    if (!file.exists()) return null
    val raw = runCatching { file.readText() }.getOrNull() ?: return null
    return MatchReplayCodec.decode(raw)
  }

  private fun readHistoryFromDisk(): List<MatchReplay> {
    val file = historyFile
    if (!file.exists()) {
      val single = readFromDisk() ?: return emptyList()
      return listOf(single)
    }
    val raw = runCatching { file.readText() }.getOrNull() ?: return emptyList()
    return runCatching {
      val arr = JSONArray(raw)
      (0 until arr.length()).mapNotNull { idx ->
        MatchReplayCodec.decode(arr.getString(idx))
      }.take(maxHistorySize)
    }.getOrDefault(emptyList())
  }

  suspend fun saveLastReplay(replay: MatchReplay) {
    _lastReplay.value = replay
    val updatedHistory = (listOf(replay) + _recentReplays.value.filterNot { it.matchId == replay.matchId })
      .take(maxHistorySize)
    _recentReplays.value = updatedHistory
    withContext(Dispatchers.IO) {
      runCatching {
        val encoded = MatchReplayCodec.encode(replay)
        val tmp = File(context.filesDir, "last_match_replay.tmp")
        tmp.writeText(encoded)
        if (replayFile.exists()) replayFile.delete()
        tmp.renameTo(replayFile)
      }
      runCatching {
        val arr = JSONArray()
        updatedHistory.forEach { arr.put(MatchReplayCodec.encode(it)) }
        val tmpHist = File(context.filesDir, "recent_match_replays.tmp")
        tmpHist.writeText(arr.toString())
        if (historyFile.exists()) historyFile.delete()
        tmpHist.renameTo(historyFile)
      }
    }
  }

  suspend fun clearLastReplay() {
    _lastReplay.value = null
    _recentReplays.value = emptyList()
    withContext(Dispatchers.IO) {
      runCatching {
        if (replayFile.exists()) replayFile.delete()
        if (historyFile.exists()) historyFile.delete()
      }
    }
  }
}

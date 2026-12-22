package com.example.bluetooth

import com.example.game.AiDifficulty
import com.example.game.CaptureMode
import com.example.game.CapturePenalty
import com.example.game.LudoRules
import com.example.game.MatchConfig
import com.example.game.PlayerColor
import com.example.game.SeatConfig
import com.example.game.ThreeSixesPenalty
import com.example.game.WinCondition
import org.json.JSONArray
import org.json.JSONObject

sealed interface BluetoothMessage {
  data class Hello(
    val playerName: String,
    val avatarId: Int,
    val tokenStyle: String = "token_classic",
  ) : BluetoothMessage

  data class LobbyUpdate(
    val hostName: String,
    val config: MatchConfig,
    val assignedColor: PlayerColor,
    val connectedGuests: Int,
  ) : BluetoothMessage

  data class StartMatch(
    val config: MatchConfig,
    val assignedColor: PlayerColor,
    val tournamentMatchLabel: String? = null,
  ) : BluetoothMessage

  data object ActionRoll : BluetoothMessage

  data class RollResult(
    val rollerColor: PlayerColor,
    val diceValues: List<Int>,
  ) : BluetoothMessage

  data class ActionSelectDie(
    val dieIndex: Int,
  ) : BluetoothMessage

  data class SelectDieResult(
    val moverColor: PlayerColor,
    val dieIndex: Int,
  ) : BluetoothMessage

  data class ActionMove(
    val tokenId: Int,
    val dieIndex: Int,
  ) : BluetoothMessage

  data class MoveResult(
    val moverColor: PlayerColor,
    val tokenId: Int,
    val dieIndex: Int,
    val promotionName: String?,
  ) : BluetoothMessage

  data object ActionSkip : BluetoothMessage

  data class SkipResult(
    val moverColor: PlayerColor,
  ) : BluetoothMessage

  data class RoomClosed(
    val reason: String,
  ) : BluetoothMessage

  data class ClockPing(
    val pingId: Int,
    val t1ClientMs: Long,
  ) : BluetoothMessage

  data class ClockPong(
    val pingId: Int,
    val t1ClientMs: Long,
    val t2HostRxMs: Long,
    val t3HostTxMs: Long,
  ) : BluetoothMessage

  data class MusicSync(
    val enabled: Boolean,
    val anchorHostMs: Long,
    val trackDurationMs: Long,
    val hostSentMs: Long,
    val forceSnap: Boolean = false,
  ) : BluetoothMessage

  data class StateSnapshot(
    val seq: Long,
    val turnCount: Int,
    val currentTurnColor: PlayerColor,
    val phaseName: String,
    val diceValues: List<Int>,
    val remainingDice: List<Int>,
    val selectedDieIndex: Int,
    val earnedBonusThisRoll: Boolean,
    val consecutiveSixes: Int,
    val tokensByColor: Map<PlayerColor, List<Int>>,
    val promotionsByColor: Map<PlayerColor, List<String?>>,
    val finishedOrder: List<PlayerColor>,
    val winningColors: List<PlayerColor>,
    val capturesByPlayer: Map<PlayerColor, Int>,
    val sixesByPlayer: Map<PlayerColor, Int>,
    val aiColors: List<PlayerColor>,
    val firstOpeningBonusOwner: PlayerColor? = null,
    val firstHomeBonusOwner: PlayerColor? = null,
    val statusMessage: String = "",
  ) : BluetoothMessage

  data object ActionRequestSync : BluetoothMessage
}

object BluetoothProtocol {

  fun encode(msg: BluetoothMessage): String {
    val json = JSONObject()
    when (msg) {
      is BluetoothMessage.Hello -> {
        json.put("type", "HELLO")
        json.put("playerName", msg.playerName)
        json.put("avatarId", msg.avatarId)
        json.put("tokenStyle", msg.tokenStyle)
      }
      is BluetoothMessage.LobbyUpdate -> {
        json.put("type", "LOBBY_UPDATE")
        json.put("hostName", msg.hostName)
        json.put("config", encodeConfig(msg.config))
        json.put("assignedColor", msg.assignedColor.name)
        json.put("connectedGuests", msg.connectedGuests)
      }
      is BluetoothMessage.StartMatch -> {
        json.put("type", "START_MATCH")
        json.put("config", encodeConfig(msg.config))
        json.put("assignedColor", msg.assignedColor.name)
        if (!msg.tournamentMatchLabel.isNullOrBlank()) {
          json.put("tournamentMatchLabel", msg.tournamentMatchLabel)
        }
      }
      BluetoothMessage.ActionRoll -> {
        json.put("type", "ACTION_ROLL")
      }
      is BluetoothMessage.RollResult -> {
        json.put("type", "ROLL_RESULT")
        json.put("rollerColor", msg.rollerColor.name)
        json.put("diceValues", JSONArray(msg.diceValues))
      }
      is BluetoothMessage.ActionSelectDie -> {
        json.put("type", "ACTION_SELECT_DIE")
        json.put("dieIndex", msg.dieIndex)
      }
      is BluetoothMessage.SelectDieResult -> {
        json.put("type", "SELECT_DIE_RESULT")
        json.put("moverColor", msg.moverColor.name)
        json.put("dieIndex", msg.dieIndex)
      }
      is BluetoothMessage.ActionMove -> {
        json.put("type", "ACTION_MOVE")
        json.put("tokenId", msg.tokenId)
        json.put("dieIndex", msg.dieIndex)
      }
      is BluetoothMessage.MoveResult -> {
        json.put("type", "MOVE_RESULT")
        json.put("moverColor", msg.moverColor.name)
        json.put("tokenId", msg.tokenId)
        json.put("dieIndex", msg.dieIndex)
        if (msg.promotionName != null) {
          json.put("promotionName", msg.promotionName)
        }
      }
      BluetoothMessage.ActionSkip -> {
        json.put("type", "ACTION_SKIP")
      }
      is BluetoothMessage.SkipResult -> {
        json.put("type", "SKIP_RESULT")
        json.put("moverColor", msg.moverColor.name)
      }
      is BluetoothMessage.RoomClosed -> {
        json.put("type", "ROOM_CLOSED")
        json.put("reason", msg.reason)
      }
      is BluetoothMessage.ClockPing -> {
        json.put("type", "CLOCK_PING")
        json.put("pingId", msg.pingId)
        json.put("t1", msg.t1ClientMs)
      }
      is BluetoothMessage.ClockPong -> {
        json.put("type", "CLOCK_PONG")
        json.put("pingId", msg.pingId)
        json.put("t1", msg.t1ClientMs)
        json.put("t2", msg.t2HostRxMs)
        json.put("t3", msg.t3HostTxMs)
      }
      is BluetoothMessage.MusicSync -> {
        json.put("type", "MUSIC_SYNC")
        json.put("enabled", msg.enabled)
        json.put("anchorHostMs", msg.anchorHostMs)
        json.put("trackDurationMs", msg.trackDurationMs)
        json.put("hostSentMs", msg.hostSentMs)
        json.put("forceSnap", msg.forceSnap)
      }
      is BluetoothMessage.StateSnapshot -> {
        json.put("type", "STATE_SNAPSHOT")
        json.put("seq", msg.seq)
        json.put("turnCount", msg.turnCount)
        json.put("currentTurnColor", msg.currentTurnColor.name)
        json.put("phaseName", msg.phaseName)
        json.put("diceValues", JSONArray(msg.diceValues))
        json.put("remainingDice", JSONArray(msg.remainingDice))
        json.put("selectedDieIndex", msg.selectedDieIndex)
        json.put("earnedBonusThisRoll", msg.earnedBonusThisRoll)
        json.put("consecutiveSixes", msg.consecutiveSixes)

        val tokensObj = JSONObject()
        msg.tokensByColor.forEach { (color, list) ->
          tokensObj.put(color.name, JSONArray(list))
        }
        json.put("tokensByColor", tokensObj)

        val promoObj = JSONObject()
        msg.promotionsByColor.forEach { (color, list) ->
          promoObj.put(color.name, JSONArray(list.map { it ?: "" }))
        }
        json.put("promotionsByColor", promoObj)

        json.put("finishedOrder", JSONArray(msg.finishedOrder.map { it.name }))
        json.put("winningColors", JSONArray(msg.winningColors.map { it.name }))
        json.put("aiColors", JSONArray(msg.aiColors.map { it.name }))

        val capObj = JSONObject()
        msg.capturesByPlayer.forEach { (c, v) -> capObj.put(c.name, v) }
        json.put("capturesByPlayer", capObj)

        val sixObj = JSONObject()
        msg.sixesByPlayer.forEach { (c, v) -> sixObj.put(c.name, v) }
        json.put("sixesByPlayer", sixObj)

        if (msg.firstOpeningBonusOwner != null) {
          json.put("firstOpeningBonusOwner", msg.firstOpeningBonusOwner.name)
        }
        if (msg.firstHomeBonusOwner != null) {
          json.put("firstHomeBonusOwner", msg.firstHomeBonusOwner.name)
        }
        json.put("statusMessage", msg.statusMessage)
      }
      BluetoothMessage.ActionRequestSync -> {
        json.put("type", "ACTION_REQUEST_SYNC")
      }
    }
    return json.toString()
  }

  const val MAX_PAYLOAD_LENGTH = 65_536
  private const val MAX_DICE_COUNT = 2
  private const val MAX_TOKENS_PER_COLOR = 4
  private const val MIN_TOKEN_PROGRESS = -1
  private const val MAX_TOKEN_PROGRESS = 82
  private val ALLOWED_PHASES = setOf(
    "WAITING_FOR_ROLL",
    "ROLLING",
    "CHOOSING_DIE",
    "CHOOSING_TOKEN",
    "MOVING",
    "PROMOTING",
    "FINISHED",
  )
  private val ALLOWED_PROMOTIONS = setOf("QUEEN", "KNIGHT", "BISHOP")

  private fun sanitizePromotion(raw: String?): String? {
    val clean = raw?.trim()?.uppercase().orEmpty()
    return clean.takeIf { it in ALLOWED_PROMOTIONS }
  }

  fun decode(rawLine: String): BluetoothMessage? {
    if (rawLine.isBlank() || rawLine.length > MAX_PAYLOAD_LENGTH) return null
    return runCatching {
      val json = JSONObject(rawLine)
      when (json.getString("type")) {
        "HELLO" -> BluetoothMessage.Hello(
          playerName = json.optString("playerName", "Guest").ifBlank { "Guest" }.take(16),
          avatarId = json.optInt("avatarId", 0).coerceIn(0, com.example.data.LudoStats.MAX_AVATAR_ID),
          tokenStyle = json.optString("tokenStyle", "token_classic").ifBlank { "token_classic" }.take(48),
        )
        "LOBBY_UPDATE" -> BluetoothMessage.LobbyUpdate(
          hostName = json.optString("hostName", "Host").ifBlank { "Host" }.take(16),
          config = decodeConfig(json.getJSONObject("config")),
          assignedColor = parseColor(json.optString("assignedColor")) ?: PlayerColor.GREEN,
          connectedGuests = json.optInt("connectedGuests", 1).coerceIn(0, 3),
        )
        "START_MATCH" -> BluetoothMessage.StartMatch(
          config = decodeConfig(json.getJSONObject("config")),
          assignedColor = parseColor(json.optString("assignedColor")) ?: PlayerColor.GREEN,
          tournamentMatchLabel = json.optString("tournamentMatchLabel").takeIf { it.isNotBlank() }?.take(64),
        )
        "ACTION_ROLL" -> BluetoothMessage.ActionRoll
        "ROLL_RESULT" -> {
          val arr = json.getJSONArray("diceValues")
          if (arr.length() !in 1..MAX_DICE_COUNT) return null
          val dice = (0 until arr.length()).map { idx -> arr.getInt(idx).coerceIn(1, 6) }
          val color = parseColor(json.getString("rollerColor")) ?: return null
          BluetoothMessage.RollResult(color, dice)
        }
        "ACTION_SELECT_DIE" -> {
          val dieIndex = json.optInt("dieIndex", 0)
          if (dieIndex !in 0 until MAX_DICE_COUNT) return null
          BluetoothMessage.ActionSelectDie(dieIndex = dieIndex)
        }
        "SELECT_DIE_RESULT" -> {
          val dieIndex = json.optInt("dieIndex", 0)
          if (dieIndex !in 0 until MAX_DICE_COUNT) return null
          BluetoothMessage.SelectDieResult(
            moverColor = parseColor(json.getString("moverColor")) ?: return null,
            dieIndex = dieIndex,
          )
        }
        "ACTION_MOVE" -> {
          val tokenId = json.getInt("tokenId")
          val dieIndex = json.optInt("dieIndex", 0)
          if (tokenId !in 0 until MAX_TOKENS_PER_COLOR || dieIndex !in 0 until MAX_DICE_COUNT) return null
          BluetoothMessage.ActionMove(tokenId = tokenId, dieIndex = dieIndex)
        }
        "MOVE_RESULT" -> {
          val tokenId = json.getInt("tokenId")
          val dieIndex = json.optInt("dieIndex", 0)
          if (tokenId !in 0 until MAX_TOKENS_PER_COLOR || dieIndex !in 0 until MAX_DICE_COUNT) return null
          BluetoothMessage.MoveResult(
            moverColor = parseColor(json.getString("moverColor")) ?: return null,
            tokenId = tokenId,
            dieIndex = dieIndex,
            promotionName = sanitizePromotion(json.optString("promotionName")),
          )
        }
        "ACTION_SKIP" -> BluetoothMessage.ActionSkip
        "SKIP_RESULT" -> BluetoothMessage.SkipResult(
          moverColor = parseColor(json.getString("moverColor")) ?: return null,
        )
        "ROOM_CLOSED" -> BluetoothMessage.RoomClosed(
          reason = json.optString("reason", "Bluetooth host closed the room.").take(160),
        )
        "CLOCK_PING" -> BluetoothMessage.ClockPing(
          pingId = json.optInt("pingId", 0),
          t1ClientMs = json.getLong("t1"),
        )
        "CLOCK_PONG" -> BluetoothMessage.ClockPong(
          pingId = json.optInt("pingId", 0),
          t1ClientMs = json.getLong("t1"),
          t2HostRxMs = json.getLong("t2"),
          t3HostTxMs = json.getLong("t3"),
        )
        "MUSIC_SYNC" -> BluetoothMessage.MusicSync(
          enabled = json.optBoolean("enabled", true),
          anchorHostMs = json.getLong("anchorHostMs"),
          trackDurationMs = json.optLong("trackDurationMs", 7200L).coerceIn(1000L, 600_000L),
          hostSentMs = json.getLong("hostSentMs"),
          forceSnap = json.optBoolean("forceSnap", false),
        )
        "STATE_SNAPSHOT" -> {
          val turnColor = parseColor(json.optString("currentTurnColor")) ?: return null
          val phaseRaw = json.optString("phaseName", "WAITING_FOR_ROLL")
          if (phaseRaw !in ALLOWED_PHASES) return null

          val diceArr = json.optJSONArray("diceValues")
          if (diceArr != null && diceArr.length() > MAX_DICE_COUNT) return null
          val diceValues = if (diceArr != null) {
            (0 until diceArr.length()).map { diceArr.getInt(it).coerceIn(1, 6) }
          } else emptyList()

          val remArr = json.optJSONArray("remainingDice")
          if (remArr != null && remArr.length() > MAX_DICE_COUNT) return null
          val remainingDice = if (remArr != null) {
            (0 until remArr.length()).map { remArr.getInt(it).coerceIn(1, 6) }
          } else emptyList()

          val tokensByColor = mutableMapOf<PlayerColor, List<Int>>()
          val tokensObj = json.optJSONObject("tokensByColor")
          if (tokensObj != null) {
            tokensObj.keys().forEach { key ->
              val c = parseColor(key) ?: return@forEach
              val arr = tokensObj.optJSONArray(key) ?: return@forEach
              if (arr.length() > MAX_TOKENS_PER_COLOR) return null
              tokensByColor[c] = (0 until arr.length()).map {
                arr.getInt(it).coerceIn(MIN_TOKEN_PROGRESS, MAX_TOKEN_PROGRESS)
              }
            }
          }

          val promosByColor = mutableMapOf<PlayerColor, List<String?>>()
          val promoObj = json.optJSONObject("promotionsByColor")
          if (promoObj != null) {
            promoObj.keys().forEach { key ->
              val c = parseColor(key) ?: return@forEach
              val arr = promoObj.optJSONArray(key) ?: return@forEach
              if (arr.length() > MAX_TOKENS_PER_COLOR) return null
              promosByColor[c] = (0 until arr.length()).map { idx ->
                sanitizePromotion(arr.optString(idx, ""))
              }
            }
          }

          fun parseColorList(arrName: String): List<PlayerColor> {
            val arr = json.optJSONArray(arrName) ?: return emptyList()
            val capped = arr.length().coerceAtMost(4)
            return (0 until capped).mapNotNull { parseColor(arr.optString(it)) }
          }

          fun parseColorIntMap(objName: String): Map<PlayerColor, Int> {
            val obj = json.optJSONObject(objName) ?: return emptyMap()
            val out = mutableMapOf<PlayerColor, Int>()
            obj.keys().forEach { key ->
              val c = parseColor(key) ?: return@forEach
              out[c] = obj.optInt(key, 0).coerceIn(0, 10_000)
            }
            return out
          }

          BluetoothMessage.StateSnapshot(
            seq = json.optLong("seq", 0L).coerceAtLeast(0L),
            turnCount = json.optInt("turnCount", 1).coerceIn(1, 100_000),
            currentTurnColor = turnColor,
            phaseName = phaseRaw,
            diceValues = diceValues,
            remainingDice = remainingDice,
            selectedDieIndex = json.optInt("selectedDieIndex", 0).coerceIn(0, MAX_DICE_COUNT - 1),
            earnedBonusThisRoll = json.optBoolean("earnedBonusThisRoll", false),
            consecutiveSixes = json.optInt("consecutiveSixes", 0).coerceIn(0, 100),
            tokensByColor = tokensByColor,
            promotionsByColor = promosByColor,
            finishedOrder = parseColorList("finishedOrder"),
            winningColors = parseColorList("winningColors"),
            capturesByPlayer = parseColorIntMap("capturesByPlayer"),
            sixesByPlayer = parseColorIntMap("sixesByPlayer"),
            aiColors = parseColorList("aiColors"),
            firstOpeningBonusOwner = parseColor(json.optString("firstOpeningBonusOwner")),
            firstHomeBonusOwner = parseColor(json.optString("firstHomeBonusOwner")),
            statusMessage = json.optString("statusMessage", "").take(160),
          )
        }
        "ACTION_REQUEST_SYNC" -> BluetoothMessage.ActionRequestSync
        else -> null
      }
    }.getOrNull()
  }

  private fun encodeConfig(config: MatchConfig): JSONObject {
    val seatsArr = JSONArray()
    config.seats.forEach { seat ->
      seatsArr.put(
        JSONObject().apply {
          put("seatIndex", seat.seatIndex)
          put("isBot", seat.isBot)
          put("difficulty", seat.difficulty.name)
          put("name", seat.name)
          put("color", seat.color.name)
          put("tokenStyleId", seat.tokenStyleId.ifBlank { "token_classic" })
        },
      )
    }
    val r = config.rules
    val rulesJson = JSONObject().apply {
      put("needSixToLeaveHome", r.needSixToLeaveHome)
      put("needOneOrSixToLeaveHome", r.needOneOrSixToLeaveHome)
      put("tokensPerPlayer", r.tokensPerPlayer)
      put("captureMode", r.captureMode.name)
      put("needSixToCapture", r.needSixToCapture)
      put("capturePenalty", r.capturePenalty.name)
      put("safeStarSquares", r.safeStarSquares)
      put("extraTurnOnSix", r.extraTurnOnSix)
      put("extraTurnOnCapture", r.extraTurnOnCapture)
      put("extraTurnOnCenter", r.extraTurnOnCenter)
      put("threeSixesPenalty", r.threeSixesPenalty.name)
      put("diceCount", r.diceCount)
      put("blockingEnabled", r.blockingEnabled)
      put("exactRollToCenter", r.exactRollToCenter)
      put("mustMoveIfAvailable", r.mustMoveIfAvailable)
      put("stackedTokensMoveTogether", r.stackedTokensMoveTogether)
      put("winCondition", r.winCondition.name)
      put("teamMode", r.teamMode)
      put("turnTimerSeconds", r.turnTimerSeconds)
    }
    return JSONObject().apply {
      put("playerCount", config.playerCount)
      put("seats", seatsArr)
      put("rules", rulesJson)
    }
  }

  private fun decodeConfig(json: JSONObject): MatchConfig {
    val count = json.optInt("playerCount", 2).coerceIn(2, 4)
    val seatsArr = json.optJSONArray("seats")
    val defaults = MatchConfig.defaultSeats()
    val seats = (0 until 4).map { idx ->
      val obj = seatsArr?.optJSONObject(idx)
      val def = defaults[idx]
      if (obj == null) {
        def
      } else {
        SeatConfig(
          seatIndex = obj.optInt("seatIndex", idx),
          isBot = obj.optBoolean("isBot", def.isBot),
          difficulty = parseEnum<AiDifficulty>(obj.optString("difficulty")) ?: def.difficulty,
          name = obj.optString("name", def.name).ifBlank { def.name }.take(16),
          color = parseColor(obj.optString("color")) ?: def.color,
          tokenStyleId = obj.optString("tokenStyleId", "token_classic").ifBlank { "token_classic" }.take(48),
        )
      }
    }
    val rJson = json.optJSONObject("rules")
    val classic = LudoRules.classic()
    val rules = if (rJson == null) {
      classic
    } else {
      LudoRules(
        needSixToLeaveHome = rJson.optBoolean("needSixToLeaveHome", classic.needSixToLeaveHome),
        needOneOrSixToLeaveHome = rJson.optBoolean("needOneOrSixToLeaveHome", classic.needOneOrSixToLeaveHome),
        tokensPerPlayer = rJson.optInt("tokensPerPlayer", classic.tokensPerPlayer).coerceIn(1, 4),
        captureMode = parseEnum<CaptureMode>(rJson.optString("captureMode")) ?: classic.captureMode,
        needSixToCapture = rJson.optBoolean("needSixToCapture", classic.needSixToCapture),
        capturePenalty = parseEnum<CapturePenalty>(rJson.optString("capturePenalty")) ?: classic.capturePenalty,
        safeStarSquares = rJson.optBoolean("safeStarSquares", classic.safeStarSquares),
        extraTurnOnSix = rJson.optBoolean("extraTurnOnSix", classic.extraTurnOnSix),
        extraTurnOnCapture = rJson.optBoolean("extraTurnOnCapture", classic.extraTurnOnCapture),
        extraTurnOnCenter = rJson.optBoolean("extraTurnOnCenter", classic.extraTurnOnCenter),
        threeSixesPenalty = parseEnum<ThreeSixesPenalty>(rJson.optString("threeSixesPenalty")) ?: classic.threeSixesPenalty,
        diceCount = rJson.optInt("diceCount", classic.diceCount).coerceIn(1, 2),
        blockingEnabled = rJson.optBoolean("blockingEnabled", classic.blockingEnabled),
        exactRollToCenter = rJson.optBoolean("exactRollToCenter", classic.exactRollToCenter),
        mustMoveIfAvailable = rJson.optBoolean("mustMoveIfAvailable", classic.mustMoveIfAvailable),
        stackedTokensMoveTogether = rJson.optBoolean("stackedTokensMoveTogether", classic.stackedTokensMoveTogether),
        winCondition = parseEnum<WinCondition>(rJson.optString("winCondition")) ?: classic.winCondition,
        teamMode = rJson.optBoolean("teamMode", classic.teamMode),
        turnTimerSeconds = rJson.optInt("turnTimerSeconds", classic.turnTimerSeconds),
      )
    }
    return MatchConfig(playerCount = count, seats = seats, rules = rules)
  }

  private fun parseColor(raw: String?): PlayerColor? =
    enumValues<PlayerColor>().firstOrNull { it.name == raw }

  private inline fun <reified T : Enum<T>> parseEnum(raw: String?): T? =
    enumValues<T>().firstOrNull { it.name == raw }
}

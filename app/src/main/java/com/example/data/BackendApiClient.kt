package com.example.data

import com.example.BuildConfig
import com.example.security.AppCheckStatusHolder
import com.google.firebase.Firebase
import com.google.firebase.auth.auth
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.tasks.await
import kotlinx.coroutines.withContext
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.RequestBody.Companion.toRequestBody
import org.json.JSONArray
import org.json.JSONObject
import java.util.concurrent.TimeUnit

data class BackendRollOutcome(
  val diceValues: List<Int>,
  val loseTurnOnThreeSixes: Boolean,
)

data class BackendMatchActionResponse(
  val roomCode: String,
  val seq: Int,
  val phase: String,
  val currentTurnColor: String,
  val currentTurnUid: String,
  val diceValues: List<Int>,
  val selectedDieIndex: Int,
  val winnerUids: List<String>,
  val standingsUids: List<String>,
  val tokenProgressByColor: Map<String, List<Int>>,
  val rollOutcome: BackendRollOutcome? = null,
)

class BackendApiClient(
  private val baseUrlProvider: () -> String = { BuildConfig.BACKEND_BASE_URL },
) {
  private val client = OkHttpClient.Builder()
    .connectTimeout(12, TimeUnit.SECONDS)
    .readTimeout(20, TimeUnit.SECONDS)
    .writeTimeout(15, TimeUnit.SECONDS)
    .build()

  private val jsonMediaType = "application/json; charset=utf-8".toMediaType()

  fun normalizedBaseUrl(): String = baseUrlProvider().trim().trimEnd('/')

  fun isConfigured(): Boolean {
    val url = normalizedBaseUrl()
    return (url.startsWith("https://") || url.startsWith("http://")) &&
      !url.contains("unconfigured", ignoreCase = true)
  }

  private fun requireConfiguredUrl(): String {
    val url = normalizedBaseUrl()
    if (!isConfigured()) {
      throw IllegalStateException(
        "Trusted backend URL is not configured (set BACKEND_BASE_URL in Secrets). " +
          "Competitive settlement and server actions require the deployed Cloud Functions API.",
      )
    }
    return url
  }

  suspend fun postJson(route: String, body: JSONObject = JSONObject()): Result<JSONObject> {
    return try {
      val baseUrl = requireConfiguredUrl()
      val user = Firebase.auth.currentUser
        ?: throw IllegalStateException("Sign in with Google before calling trusted server endpoints.")
      val idToken = user.getIdToken(false).await().token
        ?: throw IllegalStateException("Unable to acquire Firebase Auth ID token.")
      val appCheckToken = runCatching { AppCheckStatusHolder.fetchAppCheckToken(forceRefresh = false) }
        .getOrNull()
        .orEmpty()

      val cleanRoute = route.trimStart('/')
      val reqBuilder = Request.Builder()
        .url("$baseUrl/$cleanRoute")
        .addHeader("Authorization", "Bearer $idToken")
        .addHeader("Content-Type", "application/json")
        .post(body.toString().toRequestBody(jsonMediaType))
      if (appCheckToken.isNotBlank()) {
        reqBuilder.addHeader("X-Firebase-AppCheck", appCheckToken)
      }

      val responsePair = withContext(Dispatchers.IO) {
        client.newCall(reqBuilder.build()).execute().use { resp ->
          resp.code to resp.body?.string().orEmpty()
        }
      }
      val (code, rawBody) = responsePair
      val json = runCatching { JSONObject(rawBody) }.getOrNull() ?: JSONObject()
      if (code in 200..299 && json.optBoolean("ok", true)) {
        val data = json.optJSONObject("data") ?: json
        Result.success(data)
      } else {
        val errMsg = json.optString("error").ifBlank { "Server returned HTTP $code" }
        Result.failure(IllegalStateException(errMsg))
      }
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun syncCountry(localeCountryCode: String): Result<String> {
    if (!isConfigured()) return Result.success("")
    val payload = JSONObject().put("countryCode", localeCountryCode.trim().uppercase().take(2))
    return postJson("profile/syncCountry", payload).map { it.optString("countryCode", "") }
  }

  suspend fun startMatch(roomCode: String, backfillBots: Boolean = false): Result<BackendMatchActionResponse> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("backfillBots", backfillBots)
    return postJson("match/start", payload).map(::parseMatchActionResponse)
  }

  suspend fun rollDice(roomCode: String): Result<BackendMatchActionResponse> {
    return postJson("match/roll", JSONObject().put("roomCode", roomCode.trim().uppercase()))
      .map(::parseMatchActionResponse)
  }

  suspend fun selectDie(roomCode: String, dieIndex: Int): Result<BackendMatchActionResponse> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("dieIndex", dieIndex)
    return postJson("match/selectDie", payload).map(::parseMatchActionResponse)
  }

  suspend fun moveToken(
    roomCode: String,
    dieIndex: Int,
    tokenId: Int,
    promotionName: String = "",
  ): Result<BackendMatchActionResponse> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("dieIndex", dieIndex)
      .put("tokenId", tokenId)
      .put("promotionName", promotionName)
    return postJson("match/move", payload).map(::parseMatchActionResponse)
  }

  suspend fun skipTurn(roomCode: String): Result<BackendMatchActionResponse> {
    return postJson("match/skip", JSONObject().put("roomCode", roomCode.trim().uppercase()))
      .map(::parseMatchActionResponse)
  }

  suspend fun forfeitMatch(roomCode: String): Result<BackendMatchActionResponse> {
    return postJson("match/forfeit", JSONObject().put("roomCode", roomCode.trim().uppercase()))
      .map(::parseMatchActionResponse)
  }

  suspend fun claimDailyMission(questId: String, dayKey: String): Result<DailyQuestClaimResult> {
    val payload = JSONObject()
      .put("questId", questId)
      .put("dayKey", dayKey)
    return postJson("economy/claimQuest", payload).map { json ->
      val badgeId = json.optString("unlockedBadge", "")
      DailyQuestClaimResult(
        coinsAwarded = json.optInt("coinsAwarded", 0),
        unlockedSkinId = json.optString("unlockedItem", "").takeIf { it.isNotBlank() },
        unlockedBadge = ProfileBadge.fromId(badgeId),
        dailyStreak = json.optInt("dailyStreak", 1),
      )
    }
  }

  suspend fun claimDailyGrandChest(dayKey: String): Result<DailyQuestClaimResult> {
    val payload = JSONObject().put("dayKey", dayKey)
    return postJson("economy/claimGrandChest", payload).map { json ->
      val badgeId = json.optString("unlockedBadge", "")
      DailyQuestClaimResult(
        coinsAwarded = json.optInt("coinsAwarded", 0),
        unlockedBadge = ProfileBadge.fromId(badgeId),
        dailyStreak = 1,
      )
    }
  }

  suspend fun claimAchievement(spec: AchievementSpec): Result<MilestoneClaimResult> {
    val payload = JSONObject().put("achievementId", spec.id)
    return postJson("economy/claimAchievement", payload).map { json ->
      val badgeId = json.optString("unlockedBadge", "")
      MilestoneClaimResult(
        milestoneId = spec.id,
        coinsAwarded = json.optInt("coinsAwarded", spec.rewardCoins),
        newCoinBalance = json.optInt("newCoinBalance", 0),
        unlockedBadge = ProfileBadge.fromId(badgeId),
      )
    }
  }

  suspend fun claimRankReward(spec: RankRewardSpec): Result<MilestoneClaimResult> {
    val payload = JSONObject().put("rankId", spec.id)
    return postJson("economy/claimRankReward", payload).map { json ->
      val itemId = json.optString("unlockedItem", "").takeIf { it.isNotBlank() }
      val badgeId = json.optString("unlockedBadge", "")
      MilestoneClaimResult(
        milestoneId = spec.id,
        coinsAwarded = json.optInt("coinsAwarded", spec.rewardCoins),
        newCoinBalance = json.optInt("newCoinBalance", 0),
        unlockedItemId = itemId,
        unlockedItemTitle = if (itemId != null) spec.rewardItemTitle else null,
        unlockedBadge = ProfileBadge.fromId(badgeId),
      )
    }
  }

  suspend fun claimTournamentPayout(tourneyId: String): Result<Int> {
    val payload = JSONObject().put("tourneyId", tourneyId.trim().uppercase())
    return postJson("tournament/claimPayout", payload).map { it.optInt("coinsAwarded", 0) }
  }

  suspend fun heartbeatRoom(roomCode: String): Result<Unit> {
    return postJson("match/heartbeat", JSONObject().put("roomCode", roomCode.trim().uppercase()))
      .map { Unit }
  }

  suspend fun markPlayerDisconnected(roomCode: String, targetUid: String = ""): Result<Long> {
    val payload = JSONObject().put("roomCode", roomCode.trim().uppercase())
    if (targetUid.isNotBlank()) payload.put("targetUid", targetUid.trim())
    return postJson("match/disconnect", payload).map { it.optLong("graceDeadlineMs", 0L) }
  }

  suspend fun claimDisconnectForfeit(roomCode: String, targetUid: String): Result<BackendMatchActionResponse> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("targetUid", targetUid.trim())
    return postJson("match/claimDisconnectForfeit", payload).map(::parseMatchActionResponse)
  }

  suspend fun createOrJoinRematch(
    roomCode: String,
    playerName: String,
    avatarId: Int,
    tokenStyle: String,
  ): Result<String> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("playerName", playerName.take(24))
      .put("avatarId", avatarId)
      .put("tokenStyle", tokenStyle)
    return postJson("match/createRematch", payload).map { json ->
      val code = json.optString("rematchRoomCode", "")
      if (code.isBlank()) throw IllegalStateException("Backend did not return a rematch room code.")
      code
    }
  }

  suspend fun sendQuickChat(roomCode: String, presetId: String): Result<Unit> {
    val payload = JSONObject()
      .put("roomCode", roomCode.trim().uppercase())
      .put("presetId", presetId.trim())
    return postJson("match/quickChat", payload).map { Unit }
  }

  suspend fun sendFriendRequest(targetUid: String): Result<Unit> {
    return postJson("social/sendFriendRequest", JSONObject().put("targetUid", targetUid.trim()))
      .map { Unit }
  }

  suspend fun respondFriendRequest(requestId: String, accept: Boolean): Result<Unit> {
    val payload = JSONObject()
      .put("requestId", requestId.trim())
      .put("accept", accept)
    return postJson("social/respondFriendRequest", payload).map { Unit }
  }

  suspend fun removeFriend(friendUid: String): Result<Unit> {
    return postJson("social/removeFriend", JSONObject().put("friendUid", friendUid.trim()))
      .map { Unit }
  }

  suspend fun sendRoomInvite(targetUid: String, roomCode: String): Result<Unit> {
    val payload = JSONObject()
      .put("targetUid", targetUid.trim())
      .put("roomCode", roomCode.trim().uppercase())
    return postJson("social/sendRoomInvite", payload).map { Unit }
  }

  suspend fun respondRoomInvite(
    inviteId: String,
    accept: Boolean,
    playerName: String,
    avatarId: Int,
    tokenStyle: String,
  ): Result<String> {
    val payload = JSONObject()
      .put("inviteId", inviteId.trim())
      .put("accept", accept)
      .put("playerName", playerName.take(24))
      .put("avatarId", avatarId)
      .put("tokenStyle", tokenStyle)
    return postJson("social/respondRoomInvite", payload).map { it.optString("roomCode", "") }
  }

  suspend fun fetchSeasonRecap(): Result<SeasonRecapInfo> {
    return postJson("season/recap", JSONObject()).map { data ->
      val podiumArr = data.optJSONArray("podium") ?: JSONArray()
      val podium = (0 until podiumArr.length()).mapNotNull { i ->
        podiumArr.optJSONObject(i)?.let(::parseArchivedRanking)
      }
      val myRankObj = data.optJSONObject("myRanking")?.let(::parseArchivedRanking)
      SeasonRecapInfo(
        hasRecap = data.optBoolean("hasRecap", false),
        currentSeasonKey = data.optString("currentSeasonKey", ""),
        seasonKey = data.optString("seasonKey", ""),
        nextSeasonKey = data.optString("nextSeasonKey", ""),
        settledAtMs = data.optLong("settledAtMs", 0L),
        playerCount = data.optInt("playerCount", 0),
        podium = podium,
        myRanking = myRankObj,
      )
    }
  }

  suspend fun updateLiveOpsBanner(banner: LiveOpsBannerConfig): Result<LiveOpsBannerConfig> {
    val payload = JSONObject()
      .put("enabled", banner.enabled)
      .put("title", banner.title)
      .put("message", banner.message)
      .put("severity", banner.severity)
      .put("ctaLabel", banner.ctaLabel)
      .put("ctaTarget", banner.ctaTarget)
      .put("startsAtMs", banner.startsAtMs)
      .put("endsAtMs", banner.endsAtMs)
    return postJson("admin/liveopsBanner", payload).map { d ->
      LiveOpsBannerConfig(
        enabled = d.optBoolean("enabled", false),
        title = d.optString("title", ""),
        message = d.optString("message", ""),
        severity = d.optString("severity", "info"),
        ctaLabel = d.optString("ctaLabel", ""),
        ctaTarget = d.optString("ctaTarget", "none"),
        startsAtMs = d.optLong("startsAtMs", 0L),
        endsAtMs = d.optLong("endsAtMs", 0L),
        updatedAtMs = d.optLong("updatedAtMs", 0L),
      )
    }
  }

  suspend fun sendLiveOpsNotification(
    scope: String,
    targetUid: String,
    title: String,
    body: String,
    category: String,
  ): Result<Unit> {
    val payload = JSONObject()
      .put("scope", scope)
      .put("targetUid", targetUid.trim())
      .put("title", title.trim())
      .put("body", body.trim())
      .put("category", category)
    return postJson("admin/sendNotification", payload).map { Unit }
  }

  private fun parseArchivedRanking(obj: JSONObject): ArchivedSeasonRanking = ArchivedSeasonRanking(
    uid = obj.optString("uid", ""),
    displayName = obj.optString("displayName", "Player"),
    rank = obj.optInt("rank", 1),
    previousTrophies = obj.optInt("previousTrophies", 0),
    newTrophies = obj.optInt("newTrophies", 0),
    previousTierTitle = obj.optString("previousTierTitle", "Bronze III"),
    newTierTitle = obj.optString("newTierTitle", "Bronze III"),
    payoutCoins = obj.optInt("payoutCoins", 0),
    wins = obj.optInt("wins", 0),
    gamesPlayed = obj.optInt("gamesPlayed", 0),
    seasonKey = obj.optString("seasonKey", ""),
  )

  private fun parseMatchActionResponse(data: JSONObject): BackendMatchActionResponse {
    val state = data.optJSONObject("state") ?: JSONObject()
    val diceArray = state.optJSONArray("diceValues") ?: JSONArray()
    val dice = (0 until diceArray.length()).mapNotNull { idx ->
      diceArray.optInt(idx, 0).takeIf { it in 1..6 }
    }
    val winnersArr = state.optJSONArray("winnerUids") ?: JSONArray()
    val winners = (0 until winnersArr.length()).mapNotNull { idx ->
      winnersArr.optString(idx).takeIf { it.isNotBlank() }
    }
    val standingsArr = state.optJSONArray("standingsUids") ?: JSONArray()
    val standings = (0 until standingsArr.length()).mapNotNull { idx ->
      standingsArr.optString(idx).takeIf { it.isNotBlank() }
    }
    val tokensJson = state.optJSONObject("tokens") ?: JSONObject()
    val tokenProgressMap = buildMap<String, List<Int>> {
      val keys = tokensJson.keys()
      while (keys.hasNext()) {
        val colorKey = keys.next()
        val arr = tokensJson.optJSONArray(colorKey) ?: continue
        put(colorKey, (0 until arr.length()).map { i -> arr.optInt(i, -1) })
      }
    }
    val outcomeJson = data.optJSONObject("outcome")
    val rollOutcome = outcomeJson?.let { out ->
      val rolled = out.optJSONArray("diceValues")
      val values = if (rolled != null) {
        (0 until rolled.length()).mapNotNull { i -> rolled.optInt(i, 0).takeIf { it in 1..6 } }
      } else {
        dice
      }
      BackendRollOutcome(
        diceValues = values,
        loseTurnOnThreeSixes = out.optBoolean("loseTurnOnThreeSixes", false),
      )
    }

    return BackendMatchActionResponse(
      roomCode = data.optString("roomCode", ""),
      seq = state.optInt("seq", 0),
      phase = state.optString("phase", "NEED_ROLL"),
      currentTurnColor = state.optString("currentTurnColor", "RED"),
      currentTurnUid = state.optString("currentTurnUid", ""),
      diceValues = dice,
      selectedDieIndex = state.optInt("selectedDieIndex", 0),
      winnerUids = winners,
      standingsUids = standings,
      tokenProgressByColor = tokenProgressMap,
      rollOutcome = rollOutcome,
    )
  }
}

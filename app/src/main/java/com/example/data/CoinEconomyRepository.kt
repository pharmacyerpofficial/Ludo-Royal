package com.example.data

import android.content.Context
import com.example.R
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import com.google.firebase.firestore.FieldValue
import com.google.firebase.firestore.FirebaseFirestore
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.tasks.await
import java.time.LocalDate
import java.time.ZoneOffset

data class ShopPurchaseOutcome(
  val itemId: String,
  val unlockedNow: Boolean,
  val newCoinBalance: Int,
)

data class RewardedAdClaimResult(
  val coinsAwarded: Int,
  val newCoinBalance: Int,
  val claimsUsedToday: Int,
  val maxClaimsPerDay: Int = AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY,
)

class CoinEconomyRepository(
  private val db: FirebaseFirestore,
  private val auth: FirebaseAuth = Firebase.auth,
) {
  constructor(context: Context) : this(
    FirebaseFirestore.getInstance(
      context.applicationContext.getString(R.string.firestore_database_id),
    ),
  )

  private fun requireUserId(): String {
    return auth.currentUser?.uid
      ?: throw IllegalStateException("Sign in with Google to use Coins, Shop purchases, or Online Rewards.")
  }

  private fun equipFieldForCategory(category: ShopCategory): String = when (category) {
    ShopCategory.BOARD -> "equippedBoardTheme"
    ShopCategory.DICE -> "equippedDiceTheme"
    ShopCategory.TOKEN -> "equippedTokenStyle"
    ShopCategory.AVATAR -> "avatarId"
  }

  suspend fun purchaseOrEquipItem(
    itemId: String,
    category: ShopCategory,
  ): Result<ShopPurchaseOutcome> {
    val userPath = "users/${auth.currentUser?.uid ?: "guest"}"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val equipField = equipFieldForCategory(category)
      val avatarIndexForItem = if (category == ShopCategory.AVATAR) {
        CoinEconomyCatalog.avatarIdForShopItem(itemId)
          ?: throw IllegalStateException("Unknown Avatar skin.")
      } else {
        null
      }

      val outcome = db.runTransaction { tx ->
        val snap = tx.get(userRef)
        if (!snap.exists()) {
          throw IllegalStateException("Syncing player account... please try again in a moment.")
        }
        val currentCoins = ((snap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val unlocked = (snap.get("unlockedItems") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()

        val alreadyOwned = itemId in CoinEconomyCatalog.STARTER_FREE_ITEMS || itemId in unlocked
        if (alreadyOwned) {
          if (avatarIndexForItem != null) {
            val currentAvatar = ((snap.get("avatarId") as? Number)?.toInt() ?: 0)
            if (currentAvatar != avatarIndexForItem) {
              tx.update(
                userRef,
                mapOf(
                  "avatarId" to avatarIndexForItem,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
          } else {
            val currentlyEquipped = snap.getString(equipField) ?: ""
            if (currentlyEquipped != itemId) {
              tx.update(
                userRef,
                mapOf(
                  equipField to itemId,
                  "updatedAt" to FieldValue.serverTimestamp(),
                ),
              )
            }
          }
          return@runTransaction ShopPurchaseOutcome(
            itemId = itemId,
            unlockedNow = false,
            newCoinBalance = currentCoins,
          )
        }

        val serverCost = CoinEconomyCatalog.PAID_SHOP_COSTS[itemId]
          ?: if (CoinEconomyCatalog.isRankExclusive(itemId)) {
            val rankSpec = AchievementsCatalog.rankSpecForItem(itemId)
            throw IllegalStateException(
              "Rank Exclusive! Reach ${rankSpec?.tierTitle ?: "higher Arena League"} and claim its Rank Reward.",
            )
          } else {
            throw IllegalStateException("This item cannot be purchased with Coins. Unlock it via Online Daily Quests.")
          }
        if (currentCoins < serverCost) {
          throw IllegalStateException("Need $serverCost Coins (you have $currentCoins). Win Random Match or Coin Cup games online!")
        }

        val txId = "shop_${itemId}_${System.currentTimeMillis()}"
        val ledgerRef = userRef.collection("coin_ledger").document(txId)
        val afterCoins = currentCoins - serverCost
        val nextUnlocked = (unlocked + itemId).distinct()

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "SHOP_PURCHASE",
            "delta" to -serverCost,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to itemId,
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to "",
            "questId" to "",
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "unlockedItems" to nextUnlocked,
            equipField to (avatarIndexForItem ?: itemId),
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        ShopPurchaseOutcome(
          itemId = itemId,
          unlockedNow = true,
          newCoinBalance = afterCoins,
        )
      }.await()

      Result.success(outcome)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, userPath)
      Result.failure(e)
    }
  }

  suspend fun claimRandomMatchReward(roomCode: String): Result<MatchCoinBreakdown> {
    val ledgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/match_$roomCode"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val roomRef = db.collection("online_rooms").document(roomCode)
      val txId = "match_$roomCode"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val breakdown = db.runTransaction { tx ->
        val existingLedger = tx.get(ledgerRef)
        val userSnap = tx.get(userRef)
        val roomSnap = tx.get(roomRef)
        val room = OnlineMatchRepository.parseRoomStatic(roomSnap)
          ?: throw IllegalStateException("Online match record not found.")

        val computed = CoinEconomyCatalog.evaluateRandomMatchReward(room, uid)
        if (existingLedger.exists()) {
          return@runTransaction computed
        }
        if (computed.totalCoins <= 0) {
          return@runTransaction computed
        }
        if (!userSnap.exists()) {
          throw IllegalStateException("Player account not ready for coin payout.")
        }

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = currentCoins + computed.totalCoins

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "RANDOM_MATCH_REWARD",
            "delta" to computed.totalCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to roomCode,
            "tourneyId" to "",
            "questId" to "",
            "dayKey" to room.dayKey,
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        computed
      }.await()

      Result.success(breakdown)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ledgerPath)
      Result.failure(e)
    }
  }

  suspend fun loadOnlineDailyQuestSnapshot(
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): Result<OnlineDailyQuestSnapshot> {
    val uid = auth.currentUser?.uid ?: return Result.success(
      OnlineDailyQuestSnapshot(
        dayKey = dayKey,
        missions = DailyMissionType.entries.map { DailyMissionProgress(it, 0, false) },
        proofRoomIdsByQuest = emptyMap(),
        grandBonusClaimed = false,
      ),
    )

    return try {
      val roomDocs = db.collection("online_rooms")
        .whereArrayContains("memberUids", uid)
        .limit(40)
        .get()
        .await()
        .documents
        .mapNotNull { OnlineMatchRepository.parseRoomStatic(it) }
        .filter { room ->
          room.status == "finished" &&
            room.matchMode in setOf("random", "quick", "tournament") &&
            room.dayKey == dayKey &&
            room.memberUids.size >= 2
        }

      val allLedgerDocs = db.collection("users")
        .document(uid)
        .collection("coin_ledger")
        .whereEqualTo("userId", uid)
        .limit(250)
        .get()
        .await()
        .documents

      val todayLedgerDocs = allLedgerDocs
        .filter { (it.getString("dayKey") ?: "") == dayKey }

      val claimedTxIds = todayLedgerDocs.map { it.id }.toSet()
      val claimedAchievementIds = allLedgerDocs
        .filter { it.getString("type") == "ACHIEVEMENT_CLAIM" || it.id.startsWith("ach_") }
        .mapNotNull { doc ->
          (doc.getString("questId")?.takeIf { it.isNotBlank() } ?: doc.id.removePrefix("ach_"))
            .takeIf { it.isNotBlank() }
        }
        .toSet()
      val claimedRankRewardIds = allLedgerDocs
        .filter { it.getString("type") == "RANK_REWARD_CLAIM" || it.id.startsWith("rank_") }
        .mapNotNull { doc ->
          (doc.getString("questId")?.takeIf { it.isNotBlank() } ?: doc.id.removePrefix("rank_"))
            .takeIf { it.isNotBlank() }
        }
        .toSet()

      val proofMap = mutableMapOf<String, List<String>>()
      val progressList = DailyMissionType.entries.map { mission ->
        val contributions = roomDocs.mapNotNull { room ->
          val contrib = when (mission) {
            DailyMissionType.WIN_ONLINE_3 ->
              if (room.standingsUids.firstOrNull() == uid) 1 else 0
            DailyMissionType.PLAY_QUICK_ONLINE_2 -> 1
            DailyMissionType.ROLL_SIX_5 ->
              (room.actionSummaryByUid[uid]?.sixes ?: 0).coerceIn(0, 50)
            DailyMissionType.CAPTURE_OPPONENT_4 ->
              (room.actionSummaryByUid[uid]?.captures ?: 0).coerceIn(0, 25)
            DailyMissionType.REACH_HOME_4 ->
              (room.actionSummaryByUid[uid]?.homes ?: 0).coerceIn(0, 8)
          }
          if (contrib > 0) room.roomCode to contrib else null
        }.sortedByDescending { it.second }

        val topFive = contributions.take(5)
        proofMap[mission.id] = topFive.map { it.first }
        val total = contributions.sumOf { it.second }.coerceIn(0, mission.target)
        val claimed = "quest_${dayKey}_${mission.id}" in claimedTxIds
        DailyMissionProgress(
          type = mission,
          current = total,
          claimed = claimed,
        )
      }

      val grandClaimed = "quest_${dayKey}_${DailyQuestConstants.GRAND_CHEST_CLAIM_ID}" in claimedTxIds
      val rewardedAdsToday = todayLedgerDocs.count {
        it.getString("type") == "AD_REWARD_CLAIM" || it.id.startsWith("ad_${dayKey}_")
      }.coerceIn(0, AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY)
      Result.success(
        OnlineDailyQuestSnapshot(
          dayKey = dayKey,
          missions = progressList,
          proofRoomIdsByQuest = proofMap,
          grandBonusClaimed = grandClaimed,
          claimedAchievementIds = claimedAchievementIds,
          claimedRankRewardIds = claimedRankRewardIds,
          rewardedAdsClaimedToday = rewardedAdsToday,
        ),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.LIST, "users/$uid/coin_ledger")
      Result.failure(e)
    }
  }

  suspend fun claimDailyMission(
    type: DailyMissionType,
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): Result<DailyQuestClaimResult> {
    return try {
      val uid = requireUserId()
      val snapshot = loadOnlineDailyQuestSnapshot(dayKey).getOrThrow()
      val progress = snapshot.missions.firstOrNull { it.type == type }
        ?: throw IllegalStateException("Quest not found.")
      if (progress.claimed) {
        throw IllegalStateException("Daily quest reward already claimed today.")
      }
      val proofRoomIds = snapshot.proofRoomIdsByQuest[type.id].orEmpty().distinct().take(5)
      if (!progress.isCompleted || proofRoomIds.isEmpty()) {
        throw IllegalStateException("Complete this quest in Random Match or Online Coin Cup first.")
      }

      val userRef = db.collection("users").document(uid)
      val txId = "quest_${dayKey}_${type.id}"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val claimResult = db.runTransaction { tx ->
        val existingLedger = tx.get(ledgerRef)
        if (existingLedger.exists()) {
          throw IllegalStateException("Daily quest already claimed.")
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player profile is syncing; please retry.")
        }

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val unlockedItems = (userSnap.get("unlockedItems") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()
        val unlockedBadges = (userSnap.get("unlockedBadges") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()
        val equippedBadge = (userSnap.getString("equippedBadgeId") ?: "")
        val currentStreak = ((userSnap.get("dailyQuestStreak") as? Number)?.toInt() ?: 0).coerceAtLeast(0)

        var unlockedSkin = ""
        var unlockedSkinTitle: String? = null
        var unlockedBadgeId = ""
        var unlockedBadgeObj: ProfileBadge? = null
        var deltaCoins = type.rewardCoins

        val targetSkin = type.bonusTokenSkinId
        if (targetSkin != null && targetSkin !in unlockedItems) {
          unlockedSkin = targetSkin
          unlockedSkinTitle = type.bonusTokenSkinTitle
          unlockedItems += targetSkin
        } else if (targetSkin != null) {
          deltaCoins += type.repeatBonusCoins
        }

        val targetBadge = type.bonusBadge
        if (targetBadge != null && targetBadge.id !in unlockedBadges) {
          unlockedBadgeId = targetBadge.id
          unlockedBadgeObj = targetBadge
          unlockedBadges += targetBadge.id
        } else if (targetBadge != null) {
          deltaCoins += type.repeatBonusCoins
        }

        val afterCoins = currentCoins + deltaCoins
        val nextStreak = computeNextStreak(currentStreak, userSnap.get("updatedAt"), dayKey)
        val nextEquippedBadge = if (equippedBadge.isEmpty() && unlockedBadgeId.isNotEmpty()) {
          unlockedBadgeId
        } else {
          equippedBadge
        }

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "DAILY_MISSION_CLAIM",
            "delta" to deltaCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to unlockedSkin,
            "unlockedBadge" to unlockedBadgeId,
            "roomId" to "",
            "tourneyId" to "",
            "questId" to type.id,
            "dayKey" to dayKey,
            "proofRoomIds" to proofRoomIds,
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "unlockedItems" to unlockedItems.distinct(),
            "unlockedBadges" to unlockedBadges.distinct(),
            "equippedBadgeId" to nextEquippedBadge,
            "dailyQuestStreak" to nextStreak,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        DailyQuestClaimResult(
          coinsAwarded = deltaCoins,
          unlockedSkinId = unlockedSkin.takeIf { it.isNotEmpty() },
          unlockedSkinTitle = unlockedSkinTitle,
          unlockedBadge = unlockedBadgeObj,
          dailyStreak = nextStreak,
        )
      }.await()

      Result.success(claimResult)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/coin_ledger")
      Result.failure(e)
    }
  }

  suspend fun claimDailyGrandChest(
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): Result<DailyQuestClaimResult> {
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val txId = "quest_${dayKey}_${DailyQuestConstants.GRAND_CHEST_CLAIM_ID}"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val result = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) {
          throw IllegalStateException("Daily Grand Chest already claimed today.")
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player profile not ready.")
        }

        DailyMissionType.entries.forEach { mission ->
          val missionDoc = userRef.collection("coin_ledger").document("quest_${dayKey}_${mission.id}")
          if (!tx.get(missionDoc).exists()) {
            throw IllegalStateException("Claim all 5 Daily Quests first to unlock the Grand Chest.")
          }
        }

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val unlockedBadges = (userSnap.get("unlockedBadges") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()
        val badge = DailyQuestConstants.GRAND_CHEST_BADGE
        var unlockedBadgeId = ""
        var unlockedBadgeObj: ProfileBadge? = null
        var deltaCoins = DailyQuestConstants.GRAND_CHEST_BASE_COINS
        if (badge.id !in unlockedBadges) {
          unlockedBadgeId = badge.id
          unlockedBadgeObj = badge
          unlockedBadges += badge.id
        } else {
          deltaCoins += DailyQuestConstants.GRAND_CHEST_REPEAT_COINS
        }

        val afterCoins = currentCoins + deltaCoins
        val currentStreak = ((userSnap.get("dailyQuestStreak") as? Number)?.toInt() ?: 0).coerceAtLeast(1)

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "DAILY_GRAND_CHEST",
            "delta" to deltaCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to unlockedBadgeId,
            "roomId" to "",
            "tourneyId" to "",
            "questId" to DailyQuestConstants.GRAND_CHEST_CLAIM_ID,
            "dayKey" to dayKey,
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "unlockedBadges" to unlockedBadges.distinct(),
            "equippedBadgeId" to if (unlockedBadgeId.isNotEmpty()) unlockedBadgeId else (userSnap.getString("equippedBadgeId") ?: ""),
            "dailyQuestStreak" to currentStreak.coerceAtLeast(1),
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        DailyQuestClaimResult(
          coinsAwarded = deltaCoins,
          unlockedBadge = unlockedBadgeObj,
          dailyStreak = currentStreak,
        )
      }.await()

      Result.success(result)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, "users/${auth.currentUser?.uid}/coin_ledger")
      Result.failure(e)
    }
  }

  private fun computeNextStreak(currentStreak: Int, lastUpdated: Any?, dayKey: String): Int {
    val today = runCatching { LocalDate.parse(dayKey) }.getOrNull() ?: return currentStreak.coerceAtLeast(1)
    val prevDate = when (lastUpdated) {
      is com.google.firebase.Timestamp -> lastUpdated.toDate().toInstant()
        .atZone(java.time.ZoneId.systemDefault()).toLocalDate()
      else -> null
    }
    return when {
      prevDate == null -> currentStreak.coerceAtLeast(1)
      prevDate == today -> currentStreak.coerceAtLeast(1)
      prevDate.plusDays(1) == today -> currentStreak + 1
      else -> 1
    }
  }

  suspend fun claimDailyLoginReward(
    todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC),
  ): Result<DailyLoginClaimResult> {
    val utcDayKey = DailyLoginCatalog.currentUtcDayKey(todayUtc)
    val ledgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/login_$utcDayKey"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val txId = "login_$utcDayKey"
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val result = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) {
          throw IllegalStateException("Today's Daily Login Reward has already been claimed!")
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player profile is syncing; please try again in a moment.")
        }

        val lastDayKey = (userSnap.getString("lastLoginRewardDayKey") ?: "")
        if (lastDayKey == utcDayKey) {
          throw IllegalStateException("Today's Daily Login Reward has already been claimed!")
        }

        val currentStreak = ((userSnap.get("dailyLoginStreak") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val nextStreak = DailyLoginCatalog.computeNextStreak(
          currentStreak = currentStreak,
          lastRewardDayKey = lastDayKey,
          todayUtc = todayUtc,
        )
        val reward = DailyLoginCatalog.rewardForStreakDay(nextStreak)

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = currentCoins + reward.coins

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "DAILY_LOGIN_REWARD",
            "delta" to reward.coins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to "",
            "questId" to "login_day_${reward.cycleDay}",
            "dayKey" to utcDayKey,
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "dailyLoginStreak" to nextStreak,
            "lastLoginRewardDayKey" to utcDayKey,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        DailyLoginClaimResult(
          streakDay = nextStreak,
          cycleDay = reward.cycleDay,
          dayKey = utcDayKey,
          reward = reward,
          newCoinBalance = afterCoins,
        )
      }.await()

      Result.success(result)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ledgerPath)
      Result.failure(e)
    }
  }

  suspend fun claimAchievement(spec: AchievementSpec): Result<MilestoneClaimResult> {
    val txId = "ach_${spec.id}"
    val ledgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/$txId"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val leaderboardRef = db.collection("leaderboard").document(uid)
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val outcome = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) {
          throw IllegalStateException("${spec.title} has already been claimed!")
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player account is syncing; please retry.")
        }

        val lbSnap = when (spec.metric) {
          AchievementMetric.ONLINE_WINS,
          AchievementMetric.ONLINE_GAMES,
          AchievementMetric.ONLINE_CAPTURES,
          AchievementMetric.ONLINE_STREAK -> tx.get(leaderboardRef)
          AchievementMetric.QUEST_STREAK,
          AchievementMetric.UNLOCKED_COSMETICS -> null
        }

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val unlockedItems = (userSnap.get("unlockedItems") as? List<*>)
          ?.mapNotNull { it as? String }
          ?: emptyList()
        val unlockedBadges = (userSnap.get("unlockedBadges") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()
        val questStreak = ((userSnap.get("dailyQuestStreak") as? Number)?.toInt() ?: 0).coerceAtLeast(0)

        val currentValue = when (spec.metric) {
          AchievementMetric.ONLINE_WINS -> ((lbSnap?.get("wins") as? Number)?.toInt() ?: 0)
          AchievementMetric.ONLINE_GAMES -> ((lbSnap?.get("gamesPlayed") as? Number)?.toInt() ?: 0)
          AchievementMetric.ONLINE_CAPTURES -> ((lbSnap?.get("totalCaptures") as? Number)?.toInt() ?: 0)
          AchievementMetric.ONLINE_STREAK -> ((lbSnap?.get("bestStreak") as? Number)?.toInt() ?: 0)
          AchievementMetric.QUEST_STREAK -> questStreak
          AchievementMetric.UNLOCKED_COSMETICS -> unlockedItems.distinct().size
        }
        if (currentValue < spec.target) {
          throw IllegalStateException("Reach ${spec.target} (${spec.subtitle}) to claim ${spec.title}.")
        }

        val badgeId = spec.rewardBadge.id
        val unlockedBadgeNow = if (badgeId !in unlockedBadges) {
          unlockedBadges += badgeId
          badgeId
        } else {
          ""
        }
        val equippedBadge = userSnap.getString("equippedBadgeId").orEmpty()
        val nextEquippedBadge = if (equippedBadge.isEmpty() && unlockedBadgeNow.isNotEmpty()) {
          unlockedBadgeNow
        } else {
          equippedBadge
        }

        val afterCoins = currentCoins + spec.rewardCoins
        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "ACHIEVEMENT_CLAIM",
            "delta" to spec.rewardCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to unlockedBadgeNow,
            "roomId" to "",
            "tourneyId" to "",
            "questId" to spec.id,
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "unlockedBadges" to unlockedBadges.distinct(),
            "equippedBadgeId" to nextEquippedBadge,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        MilestoneClaimResult(
          milestoneId = spec.id,
          coinsAwarded = spec.rewardCoins,
          newCoinBalance = afterCoins,
          unlockedBadge = if (unlockedBadgeNow.isNotEmpty()) spec.rewardBadge else null,
        )
      }.await()

      Result.success(outcome)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ledgerPath)
      Result.failure(e)
    }
  }

  suspend fun claimRankReward(spec: RankRewardSpec): Result<MilestoneClaimResult> {
    val txId = "rank_${spec.id}"
    val ledgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/$txId"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val leaderboardRef = db.collection("leaderboard").document(uid)
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val outcome = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) {
          throw IllegalStateException("${spec.tierTitle} Rank Reward has already been claimed!")
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player account is syncing; please retry.")
        }
        val lbSnap = tx.get(leaderboardRef)
        if (!lbSnap.exists()) {
          throw IllegalStateException("Syncing online rank stats... play Random Match online and retry.")
        }
        val trophies = ((lbSnap.get("trophies") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val games = ((lbSnap.get("gamesPlayed") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        if (trophies < spec.minTrophies || games < spec.minGames) {
          throw IllegalStateException(
            "Reach ${spec.minTrophies} Trophies & ${spec.minGames} online games for ${spec.tierTitle}!",
          )
        }

        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val unlockedItems = (userSnap.get("unlockedItems") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()
        val unlockedBadges = (userSnap.get("unlockedBadges") as? List<*>)
          ?.mapNotNull { it as? String }
          ?.toMutableList()
          ?: mutableListOf()

        val unlockedItemNow = if (spec.rewardItemId !in unlockedItems) {
          unlockedItems += spec.rewardItemId
          spec.rewardItemId
        } else {
          ""
        }
        val unlockedBadgeNow = if (spec.rewardBadge.id !in unlockedBadges) {
          unlockedBadges += spec.rewardBadge.id
          spec.rewardBadge.id
        } else {
          ""
        }
        val equippedBadge = userSnap.getString("equippedBadgeId").orEmpty()
        val nextEquippedBadge = if (equippedBadge.isEmpty() && unlockedBadgeNow.isNotEmpty()) {
          unlockedBadgeNow
        } else {
          equippedBadge
        }

        val afterCoins = currentCoins + spec.rewardCoins
        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "RANK_REWARD_CLAIM",
            "delta" to spec.rewardCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to unlockedItemNow,
            "unlockedBadge" to unlockedBadgeNow,
            "roomId" to "",
            "tourneyId" to "",
            "questId" to spec.id,
            "dayKey" to "",
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "unlockedItems" to unlockedItems.distinct(),
            "unlockedBadges" to unlockedBadges.distinct(),
            "equippedBadgeId" to nextEquippedBadge,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        MilestoneClaimResult(
          milestoneId = spec.id,
          coinsAwarded = spec.rewardCoins,
          newCoinBalance = afterCoins,
          unlockedItemId = unlockedItemNow.takeIf { it.isNotEmpty() },
          unlockedItemTitle = if (unlockedItemNow.isNotEmpty()) spec.rewardItemTitle else null,
          unlockedBadge = if (unlockedBadgeNow.isNotEmpty()) spec.rewardBadge else null,
        )
      }.await()

      Result.success(outcome)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ledgerPath)
      Result.failure(e)
    }
  }

  suspend fun claimSeasonBonus(
    endedSeasonKey: String,
    previousTrophies: Int,
  ): Result<Int> {
    val cleanSeasonKey = endedSeasonKey.trim()
    val bonusCoins = SeasonSystem.seasonEndBonusCoins(previousTrophies)
    if (!SeasonSystem.isValidSeasonKey(cleanSeasonKey) ||
      cleanSeasonKey >= SeasonSystem.currentUtcSeasonKey() ||
      bonusCoins <= 0
    ) {
      return Result.success(0)
    }

    val txId = "season_$cleanSeasonKey"
    val ledgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/$txId"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)
      val ledgerRef = userRef.collection("coin_ledger").document(txId)

      val awarded = db.runTransaction { tx ->
        if (tx.get(ledgerRef).exists()) {
          return@runTransaction 0
        }
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          return@runTransaction 0
        }
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = (currentCoins + bonusCoins).coerceAtMost(10_000_000)

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "SEASON_BONUS",
            "delta" to bonusCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to "",
            "questId" to "trophies_${previousTrophies.coerceIn(0, 9999999)}",
            "dayKey" to cleanSeasonKey,
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )
        bonusCoins
      }.await()

      Result.success(awarded)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, ledgerPath)
      Result.failure(e)
    }
  }

  suspend fun claimRewardedAdCoins(
    todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC),
  ): Result<RewardedAdClaimResult> {
    val utcDayKey = DailyLoginCatalog.currentUtcDayKey(todayUtc)
    val baseLedgerPath = "users/${auth.currentUser?.uid ?: "guest"}/coin_ledger/ad_${utcDayKey}_1"
    return try {
      val uid = requireUserId()
      val userRef = db.collection("users").document(uid)

      val outcome = db.runTransaction { tx ->
        val userSnap = tx.get(userRef)
        if (!userSnap.exists()) {
          throw IllegalStateException("Player profile is syncing; please try again in a moment.")
        }

        val slotRefs = (1..AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY).map { slot ->
          slot to userRef.collection("coin_ledger").document("ad_${utcDayKey}_$slot")
        }
        val availableSlot = slotRefs.firstOrNull { (_, ref) -> !tx.get(ref).exists() }
          ?: throw IllegalStateException(
            "Daily limit reached (${AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY}/${AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY} video ad rewards claimed today).",
          )

        val (slotNumber, ledgerRef) = availableSlot
        val txId = ledgerRef.id
        val rewardCoins = AdPlacementConfig.REWARDED_AD_COINS
        val currentCoins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        val afterCoins = (currentCoins + rewardCoins).coerceAtMost(10_000_000)

        tx.set(
          ledgerRef,
          mapOf(
            "txId" to txId,
            "userId" to uid,
            "type" to "AD_REWARD_CLAIM",
            "delta" to rewardCoins,
            "balanceBefore" to currentCoins,
            "balanceAfter" to afterCoins,
            "unlockedItem" to "",
            "unlockedBadge" to "",
            "roomId" to "",
            "tourneyId" to "",
            "questId" to "slot_$slotNumber",
            "dayKey" to utcDayKey,
            "proofRoomIds" to emptyList<String>(),
            "createdAt" to FieldValue.serverTimestamp(),
          ),
        )
        tx.update(
          userRef,
          mapOf(
            "coins" to afterCoins,
            "lastLedgerTxId" to txId,
            "updatedAt" to FieldValue.serverTimestamp(),
          ),
        )

        RewardedAdClaimResult(
          coinsAwarded = rewardCoins,
          newCoinBalance = afterCoins,
          claimsUsedToday = slotNumber,
          maxClaimsPerDay = AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY,
        )
      }.await()

      Result.success(outcome)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.WRITE, baseLedgerPath)
      Result.failure(e)
    }
  }
}

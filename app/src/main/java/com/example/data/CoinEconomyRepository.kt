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

data class ShopPurchaseOutcome(
  val itemId: String,
  val unlockedNow: Boolean,
  val newCoinBalance: Int,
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
          tx.update(
            userRef,
            mapOf(
              equipField to itemId,
              "updatedAt" to FieldValue.serverTimestamp(),
            ),
          )
          return@runTransaction ShopPurchaseOutcome(
            itemId = itemId,
            unlockedNow = false,
            newCoinBalance = currentCoins,
          )
        }

        val serverCost = CoinEconomyCatalog.PAID_SHOP_COSTS[itemId]
          ?: throw IllegalStateException("This item cannot be purchased with Coins. Unlock it via Online Daily Quests.")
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
            equipField to itemId,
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

      val ledgerDocs = db.collection("users")
        .document(uid)
        .collection("coin_ledger")
        .whereEqualTo("userId", uid)
        .limit(80)
        .get()
        .await()
        .documents
        .filter { (it.getString("dayKey") ?: "") == dayKey }

      val claimedTxIds = ledgerDocs.map { it.id }.toSet()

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
      Result.success(
        OnlineDailyQuestSnapshot(
          dayKey = dayKey,
          missions = progressList,
          proofRoomIdsByQuest = proofMap,
          grandBonusClaimed = grandClaimed,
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
}

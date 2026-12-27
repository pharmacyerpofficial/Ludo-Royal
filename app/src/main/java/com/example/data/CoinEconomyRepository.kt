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
  private val backendApi: BackendApiClient = BackendApiClient(),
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
      val isStarterFree = itemId in CoinEconomyCatalog.STARTER_FREE_ITEMS
      if (!isStarterFree && backendApi.isConfigured()) {
        return backendApi.purchaseShopItem(itemId)
      }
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

        val requiredTrophies = CoinEconomyCatalog.requiredTrophiesOf(itemId)
        val requiredWins = CoinEconomyCatalog.requiredWinsOf(itemId)
        val serverCost = CoinEconomyCatalog.PAID_SHOP_COSTS[itemId]
          ?: if (CoinEconomyCatalog.isRankExclusive(itemId)) {
            val rankSpec = AchievementsCatalog.rankSpecForItem(itemId)
            throw IllegalStateException(
              "Rank Exclusive! Reach ${rankSpec?.tierTitle ?: "higher Arena League"} and claim its Rank Reward.",
            )
          } else {
            throw IllegalStateException("This item cannot be purchased with Coins. Unlock it via Online Daily Quests.")
          }
        if (requiredTrophies > 0 || requiredWins > 0) {
          val lbSnap = tx.get(db.collection("leaderboard").document(uid))
          val playerTrophies = ((lbSnap.get("trophies") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
          val playerWins = ((lbSnap.get("wins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
          if (requiredTrophies > 0 && playerTrophies < requiredTrophies) {
            val rankLabel = CoinEconomyCatalog.requiredRankLabelOf(itemId) ?: "Champion II"
            throw IllegalStateException("Requires $rankLabel ($requiredTrophies+ Trophies). Current: $playerTrophies Trophies.")
          }
          if (requiredWins > 0 && playerWins < requiredWins) {
            throw IllegalStateException("Requires $requiredWins Online Wins milestone. Current: $playerWins Wins.")
          }
        }
        if (currentCoins < serverCost) {
          throw IllegalStateException("Need $serverCost Coins (you have $currentCoins). Win Random Match or Coin Cup games online!")
        }

        val txId = "shop_${itemId}_${System.currentTimeMillis()}"
        val ledgerRef = userRef.collection("coin_ledger").document(txId)
        val afterCoins = currentCoins - serverCost
        val nextUnlocked = (unlocked + itemId).distinct()
        val existingPurchased = (snap.get("purchasedItems") as? List<*>)
          ?.mapNotNull { it as? Map<*, *> }
          ?.filter { (it["itemId"] as? String) != itemId }
          ?: emptyList()
        val readableTitle = itemId
          .removePrefix("token_")
          .removePrefix("board_")
          .removePrefix("dice_")
          .removePrefix("avatar_")
          .split('_')
          .filter { it.isNotBlank() }
          .joinToString(" ") { part -> part.replaceFirstChar { it.uppercase() } }
          .ifBlank { itemId }
        val purchaseRecord = mapOf(
          "itemId" to itemId,
          "title" to readableTitle,
          "category" to category.name,
          "priceCoins" to serverCost,
          "txId" to txId,
          "purchasedAtMs" to System.currentTimeMillis(),
        )
        val nextPurchased = existingPurchased + purchaseRecord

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
            "purchasedItems" to nextPurchased,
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

  /**
   * Reads the backend-settled coin breakdown for a finished Quick/Random Online match.
   * Random match rewards are credited atomically on the server during match settlement.
   */
  suspend fun claimRandomMatchReward(roomCode: String): Result<MatchCoinBreakdown> {
    val roomPath = "online_rooms/$roomCode"
    return try {
      val uid = requireUserId()
      val roomSnap = db.collection("online_rooms").document(roomCode).get().await()
      val room = OnlineMatchRepository.parseRoomStatic(roomSnap)
        ?: return Result.success(MatchCoinBreakdown())
      Result.success(CoinEconomyCatalog.evaluateRandomMatchReward(room, uid))
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      handleFirestoreError(e, OperationType.GET, roomPath)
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
            (room.memberUids.size >= 2 || (room.botBackfillUsed && room.memberUids.size + room.botCount >= 2))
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
      requireUserId()
      backendApi.claimDailyMission(type.id, dayKey)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun claimDailyGrandChest(
    dayKey: String = MatchRewardCalculator.currentDayKey(),
  ): Result<DailyQuestClaimResult> {
    return try {
      requireUserId()
      backendApi.claimDailyGrandChest(dayKey)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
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
    return try {
      requireUserId()
      backendApi.claimAchievement(spec)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  suspend fun claimRankReward(spec: RankRewardSpec): Result<MilestoneClaimResult> {
    return try {
      requireUserId()
      backendApi.claimRankReward(spec)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Season bonuses are distributed once per season by the backend CoC rollover function.
   * Reads any settled season ledger bonus for display without client-side coin minting.
   */
  suspend fun claimSeasonBonus(
    endedSeasonKey: String,
    @Suppress("UNUSED_PARAMETER") previousTrophies: Int,
  ): Result<Int> {
    val cleanSeasonKey = endedSeasonKey.trim()
    if (!SeasonSystem.isValidSeasonKey(cleanSeasonKey)) return Result.success(0)
    return try {
      val uid = requireUserId()
      val snap = db.collection("users").document(uid)
        .collection("coin_ledger").document("season_$cleanSeasonKey")
        .get().await()
      val delta = ((snap.get("delta") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
      Result.success(delta)
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }

  /**
   * Rewarded ad coins (daily +25 Coins and 1.5x/2x win multipliers) are credited exclusively
   * after AdMob Server-Side Verification (`admobSsvCallback`) validates Google's ECDSA signature.
   * This helper polls briefly for the SSV ledger confirmation and never mints coins on the client.
   */
  suspend fun awaitVerifiedRewardedAdCredit(
    purpose: String,
    roomCode: String = "",
    todayUtc: LocalDate = LocalDate.now(ZoneOffset.UTC),
  ): Result<RewardedAdClaimResult> {
    val uid = auth.currentUser?.uid
      ?: return Result.failure(IllegalStateException("Sign in with Google to receive SSV ad rewards."))
    val utcDayKey = DailyLoginCatalog.currentUtcDayKey(todayUtc)
    val userRef = db.collection("users").document(uid)

    if (!backendApi.isConfigured()) {
      return Result.failure(
        IllegalStateException(
          "Ad watched. Configure BACKEND_BASE_URL & AdMob SSV callback to verify and credit rewarded coins.",
        ),
      )
    }

    return try {
      val targetPrefix = if (purpose == "win_multiplier" && roomCode.isNotBlank()) {
        "win_bonus_${roomCode.trim().uppercase()}"
      } else {
        null
      }

      val initialSnap = userRef.collection("coin_ledger").limit(200).get().await()
      val initialDailyCount = initialSnap.documents.count {
        (it.getString("dayKey") ?: "") == utcDayKey &&
          (it.getString("type") == "AD_REWARD_CLAIM" || it.id.startsWith("ad_${utcDayKey}_"))
      }

      repeat(8) { attempt ->
        if (attempt > 0) kotlinx.coroutines.delay(900L)
        val userSnap = userRef.get().await()
        val coins = ((userSnap.get("coins") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
        if (targetPrefix != null) {
          val winBonusDoc = userRef.collection("coin_ledger").document(targetPrefix).get().await()
          if (winBonusDoc.exists()) {
            val delta = ((winBonusDoc.get("delta") as? Number)?.toInt() ?: 0).coerceAtLeast(0)
            return Result.success(
              RewardedAdClaimResult(
                coinsAwarded = delta,
                newCoinBalance = coins,
                claimsUsedToday = initialDailyCount,
                maxClaimsPerDay = AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY,
              ),
            )
          }
        } else {
          val nextSnap = userRef.collection("coin_ledger").limit(200).get().await()
          val nextCount = nextSnap.documents.count {
            (it.getString("dayKey") ?: "") == utcDayKey &&
              (it.getString("type") == "AD_REWARD_CLAIM" || it.id.startsWith("ad_${utcDayKey}_"))
          }
          if (nextCount > initialDailyCount) {
            return Result.success(
              RewardedAdClaimResult(
                coinsAwarded = AdPlacementConfig.REWARDED_AD_COINS,
                newCoinBalance = coins,
                claimsUsedToday = nextCount,
                maxClaimsPerDay = AdPlacementConfig.MAX_REWARDED_ADS_PER_DAY,
              ),
            )
          }
        }
      }
      Result.failure(
        IllegalStateException("Ad completed — waiting for AdMob SSV verification callback to credit Coins."),
      )
    } catch (e: CancellationException) {
      throw e
    } catch (e: Exception) {
      Result.failure(e)
    }
  }
}

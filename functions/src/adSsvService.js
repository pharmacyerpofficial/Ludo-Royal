"use strict";

const crypto = require("node:crypto");
const {
  DEFAULT_REWARDED_AD_COINS,
  MAX_REWARDED_ADS_PER_DAY,
  currentUtcDayKey,
} = require("./constants");
const { calculatePlayerValue } = require("./playerValue");
const { evaluateQuickMatchCoins } = require("./ludoEngine");

const GOOGLE_SSV_KEYS_URL = "https://gstatic.com/admob/reward/verifier-keys.json";
let cachedGoogleKeys = null;
let cachedKeysFetchedAtMs = 0;
const KEYS_CACHE_TTL_MS = 60 * 60 * 1000;

function isAdRestrictionActive(adRestriction, nowMs = Date.now()) {
  if (!adRestriction || adRestriction.active !== true) return false;
  const startAtMs = Number(adRestriction.startAtMs || 0);
  const endAtMs = Number(adRestriction.endAtMs || 0);
  if (endAtMs <= 0) return false;
  return nowMs >= startAtMs && nowMs < endAtMs;
}

function decodeBase64UrlToBuffer(sig) {
  const normalized = String(sig || "").replace(/-/g, "+").replace(/_/g, "/");
  const pad = normalized.length % 4 === 0 ? "" : "=".repeat(4 - (normalized.length % 4));
  return Buffer.from(normalized + pad, "base64");
}

/**
 * Extracts canonical AdMob SSV verification payload.
 * AdMob signs the UTF-8 query string substring strictly before `&signature=`.
 */
function buildAdMobSsvSignedPayload(rawQueryString, params = {}) {
  if (typeof rawQueryString === "string" && rawQueryString.length > 0) {
    const cleaned = rawQueryString.startsWith("?") ? rawQueryString.slice(1) : rawQueryString;
    const sigIdx = cleaned.indexOf("&signature=");
    if (sigIdx > 0) {
      return cleaned.slice(0, sigIdx);
    }
  }
  const excluded = new Set(["signature", "key_id"]);
  return Object.keys(params)
    .filter((k) => !excluded.has(k) && params[k] !== undefined && params[k] !== null)
    .sort()
    .map((k) => `${k}=${encodeURIComponent(String(params[k]))}`)
    .join("&");
}

async function fetchGoogleSsvKeys() {
  const now = Date.now();
  if (cachedGoogleKeys && now - cachedKeysFetchedAtMs < KEYS_CACHE_TTL_MS) {
    return cachedGoogleKeys;
  }
  const resp = await fetch(GOOGLE_SSV_KEYS_URL);
  if (!resp.ok) {
    throw new Error(`Unable to fetch AdMob verifier keys (${resp.status}).`);
  }
  const json = await resp.json();
  const map = {};
  for (const entry of json.keys || []) {
    if (entry.keyId && entry.pem) {
      map[String(entry.keyId)] = String(entry.pem);
    }
  }
  cachedGoogleKeys = map;
  cachedKeysFetchedAtMs = now;
  return map;
}

async function verifyAdMobSsvSignature({
  rawQueryString = "",
  params = {},
  verifierKeys = null,
}) {
  const signature = String(params.signature || "");
  const keyId = String(params.key_id || "");
  const txId = String(params.transaction_id || "");
  if (!signature || !keyId || !txId) {
    return { valid: false, reason: "Missing signature, key_id, or transaction_id." };
  }

  const keys = verifierKeys || (await fetchGoogleSsvKeys());
  const publicKeyPem = keys[keyId];
  if (!publicKeyPem) {
    return { valid: false, reason: `Unknown AdMob verifier key_id: ${keyId}` };
  }

  const signedPayload = buildAdMobSsvSignedPayload(rawQueryString, params);
  const sigBuf = decodeBase64UrlToBuffer(signature);

  const verifier = crypto.createVerify("SHA256");
  verifier.update(signedPayload, "utf8");
  verifier.end();
  const ok = verifier.verify(publicKeyPem, sigBuf);
  if (!ok) {
    return { valid: false, reason: "Invalid AdMob ECDSA signature." };
  }
  return { valid: true };
}

function parseCustomData(rawCustomData, fallbackUserId = "") {
  if (!rawCustomData) {
    return { uid: fallbackUserId, purpose: "daily_coins", roomCode: "", multiplier: 2.0 };
  }
  try {
    const decoded = decodeURIComponent(String(rawCustomData));
    const obj = JSON.parse(decoded);
    const mult = Number(obj.multiplier || 2.0);
    return {
      uid: String(obj.uid || fallbackUserId).trim(),
      purpose: String(obj.purpose || "daily_coins"),
      roomCode: String(obj.roomCode || "").trim().toUpperCase(),
      multiplier: mult === 1.5 ? 1.5 : 2.0,
      claimId: String(obj.claimId || "").trim(),
    };
  } catch {
    return { uid: fallbackUserId, purpose: "daily_coins", roomCode: "", multiplier: 2.0 };
  }
}

/**
 * Verifies an AdMob SSV callback and atomically settles coins & ad analytics
 * while enforcing replay protection, ad restrictions, and daily caps.
 */
async function processVerifiedRewardedAdSsv({
  db,
  rawQueryString = "",
  params = {},
  verifierKeys = null,
  nowMs = Date.now(),
}) {
  const sigCheck = await verifyAdMobSsvSignature({ rawQueryString, params, verifierKeys });
  if (!sigCheck.valid) {
    throw new Error(sigCheck.reason);
  }

  const transactionId = String(params.transaction_id || "").trim();
  const custom = parseCustomData(params.custom_data, String(params.user_id || "").trim());
  const uid = custom.uid;
  if (!uid) {
    throw new Error("Missing target user UID in SSV custom_data / user_id.");
  }

  const dayKey = currentUtcDayKey(nowMs);
  const globalEventRef = db.collection("ad_events").document(transactionId);
  const userRef = db.collection("users").document(uid);
  const userEventRef = userRef.collection("ad_events").document(transactionId);
  const lbRef = db.collection("leaderboard").document(uid);
  const adConfigRef = db.collection("app_config").document("ad_placements");

  return db.runTransaction(async (tx) => {
    const existingEvent = await tx.get(globalEventRef);
    if (existingEvent.exists) {
      throw new Error(`Duplicate AdMob transaction_id ${transactionId}.`);
    }

    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) {
      throw new Error("Player account not found.");
    }
    const profile = userSnap.data() || {};
    if (profile.accountStatus === "deleted" || profile.blocked === true) {
      throw new Error("Account is blocked or deleted.");
    }

    if (isAdRestrictionActive(profile.adRestriction, nowMs)) {
      throw new Error(
        `Player is under temporary ad restriction until ${new Date(profile.adRestriction.endAtMs).toISOString()}.`
      );
    }

    const adConfigSnap = await tx.get(adConfigRef);
    const adConfig = adConfigSnap.exists ? adConfigSnap.data() : {};
    if (adConfig.adsEnabled === false || adConfig.rewardedCoinsEnabled === false) {
      throw new Error("Rewarded ads are currently disabled by administrator.");
    }

    const lbSnap = await tx.get(lbRef);
    const lbData = lbSnap.exists ? lbSnap.data() : {};

    let coinsAwarded = 0;
    let ledgerTxId = `ad_ssv_${transactionId}`;
    let ledgerType = "AD_REWARD_CLAIM";

    if (custom.purpose === "win_multiplier") {
      if (!custom.roomCode) {
        throw new Error("roomCode required for win_multiplier ad reward.");
      }
      const roomRef = db.collection("online_rooms").document(custom.roomCode);
      const roomSnap = await tx.get(roomRef);
      if (!roomSnap.exists) {
        throw new Error(`Room ${custom.roomCode} not found.`);
      }
      const room = roomSnap.data() || {};
      if (room.status !== "finished" || !Array.isArray(room.standingsUids) || room.standingsUids[0] !== uid) {
        throw new Error("Win multiplier requires a backend-verified online match victory.");
      }
      const bonusLedgerRef = userRef.collection("coin_ledger").document(`win_bonus_${custom.roomCode}`);
      if ((await tx.get(bonusLedgerRef)).exists) {
        throw new Error(`Win multiplier already claimed for match ${custom.roomCode}.`);
      }

      const configuredMult = Number(adConfig.winRewardMultiplier || custom.multiplier || 2.0);
      const allowedMult = configuredMult === 1.5 || custom.multiplier === 1.5
        ? Math.min(2.0, custom.multiplier === 1.5 ? 1.5 : configuredMult)
        : 2.0;

      const baseBreakdown = evaluateQuickMatchCoins(room, uid);
      const baseCoins = Math.max(0, baseBreakdown.totalCoins);
      coinsAwarded = Math.round(baseCoins * (allowedMult - 1.0));
      ledgerTxId = `win_bonus_${custom.roomCode}`;
      ledgerType = "AD_WIN_MULTIPLIER";
    } else if (custom.purpose === "offline_comeback") {
      // Comeback second-chance in offline bots does not mint currency; records verified telemetry only.
      coinsAwarded = 0;
      ledgerType = "AD_COMEBACK_VERIFIED";
    } else {
      // Daily rewarded coins (default), capped at 3/day per UTC day
      let usedSlot = 0;
      for (let slot = 1; slot <= MAX_REWARDED_ADS_PER_DAY; slot++) {
        const slotRef = userRef.collection("coin_ledger").document(`ad_${dayKey}_${slot}`);
        if (!(await tx.get(slotRef)).exists) {
          usedSlot = slot;
          ledgerTxId = `ad_${dayKey}_${slot}`;
          break;
        }
      }
      if (usedSlot === 0) {
        throw new Error(`Daily limit reached (${MAX_REWARDED_ADS_PER_DAY}/${MAX_REWARDED_ADS_PER_DAY}).`);
      }
      coinsAwarded = DEFAULT_REWARDED_AD_COINS;
    }

    const beforeCoins = Math.max(0, Number(profile.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + coinsAwarded);

    if (coinsAwarded > 0) {
      const ledgerRef = userRef.collection("coin_ledger").document(ledgerTxId);
      tx.set(ledgerRef, {
        txId: ledgerTxId,
        userId: uid,
        type: ledgerType,
        delta: coinsAwarded,
        balanceBefore: beforeCoins,
        balanceAfter: afterCoins,
        unlockedItem: "",
        unlockedBadge: "",
        roomId: custom.roomCode || "",
        tourneyId: "",
        questId: custom.purpose,
        dayKey,
        ssvTransactionId: transactionId,
        verifiedSsv: true,
        proofRoomIds: [],
        createdAtMs: nowMs,
      });
    }

    const nextTotalAds = Math.max(0, Number(profile.totalAdsWatched || 0)) + 1;
    const nextTotalRewarded = Math.max(0, Number(profile.totalRewardedAds || 0)) + 1;
    const nextTotalAdCoins = Math.max(0, Number(profile.totalAdRewardCoins || 0)) + coinsAwarded;
    const updatedValue = calculatePlayerValue({ ...profile, coins: afterCoins }, lbData);

    tx.update(userRef, {
      coins: afterCoins,
      totalAdsWatched: nextTotalAds,
      totalRewardedAds: nextTotalRewarded,
      totalAdRewardCoins: nextTotalAdCoins,
      lastAdWatchedAtMs: nowMs,
      ...(coinsAwarded > 0 ? { lastLedgerTxId: ledgerTxId } : {}),
      playerValue: updatedValue,
      updatedAtMs: nowMs,
    });

    const eventRecord = {
      transactionId,
      uid,
      adType: "rewarded",
      purpose: custom.purpose,
      roomCode: custom.roomCode || "",
      multiplier: custom.purpose === "win_multiplier" ? custom.multiplier : 1.0,
      coinsAwarded,
      adUnitId: String(params.ad_unit || ""),
      verifiedSsv: true,
      dayKey,
      createdAtMs: nowMs,
    };
    tx.set(globalEventRef, eventRecord);
    tx.set(userEventRef, eventRecord);

    return {
      verified: true,
      transactionId,
      uid,
      purpose: custom.purpose,
      coinsAwarded,
      newCoinBalance: afterCoins,
    };
  });
}

module.exports = {
  isAdRestrictionActive,
  buildAdMobSsvSignedPayload,
  verifyAdMobSsvSignature,
  parseCustomData,
  processVerifiedRewardedAdSsv,
};

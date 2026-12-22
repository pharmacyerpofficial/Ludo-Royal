"use strict";

const crypto = require("node:crypto");
const {
  DEFAULT_COC_SEASON_CONFIG,
  isValidSeasonKey,
  currentUtcSeasonKey,
  tierForTrophies,
} = require("./constants");
const { calculatePlayerValue } = require("./playerValue");

function normalizeSeasonConfig(raw = {}) {
  const first = Math.min(10000, Math.max(0, Math.round(Number(raw.firstPlaceCoins ?? DEFAULT_COC_SEASON_CONFIG.firstPlaceCoins))));
  const second = Math.min(10000, Math.max(0, Math.round(Number(raw.secondPlaceCoins ?? DEFAULT_COC_SEASON_CONFIG.secondPlaceCoins))));
  const third = Math.min(10000, Math.max(0, Math.round(Number(raw.thirdPlaceCoins ?? DEFAULT_COC_SEASON_CONFIG.thirdPlaceCoins))));
  const floor = Math.min(4000, Math.max(0, Math.round(Number(raw.resetFloorTrophies ?? DEFAULT_COC_SEASON_CONFIG.resetFloorTrophies))));
  const retentionPercent = Math.min(100, Math.max(0, Math.round(Number(raw.retentionPercent ?? DEFAULT_COC_SEASON_CONFIG.retentionPercent))));
  const maxCarryoverTrophies = Math.min(10000, Math.max(floor, Math.round(Number(raw.maxCarryoverTrophies ?? DEFAULT_COC_SEASON_CONFIG.maxCarryoverTrophies))));
  const minResetEligibleTrophies = Math.min(1000, Math.max(0, Math.round(Number(raw.minResetEligibleTrophies ?? DEFAULT_COC_SEASON_CONFIG.minResetEligibleTrophies))));

  return {
    firstPlaceCoins: first,
    secondPlaceCoins: second,
    thirdPlaceCoins: third,
    resetFloorTrophies: floor,
    retentionPercent,
    maxCarryoverTrophies,
    minResetEligibleTrophies,
  };
}

/**
 * Clash-of-Clans style partial trophy reset:
 * Players at or below the floor keep their trophies (never wiped to 0).
 * Players above the floor keep `floor + floor((trophies - floor) * retentionPercent / 100)`,
 * capped at `maxCarryoverTrophies`.
 */
function computeCocPartialTrophyReset(previousTrophies, config = DEFAULT_COC_SEASON_CONFIG) {
  const safe = Math.max(0, Math.round(Number(previousTrophies) || 0));
  const cfg = normalizeSeasonConfig(config);
  if (safe <= cfg.resetFloorTrophies) {
    return safe;
  }
  const excess = safe - cfg.resetFloorTrophies;
  const retainedExcess = Math.floor((excess * cfg.retentionPercent) / 100);
  const resetValue = cfg.resetFloorTrophies + retainedExcess;
  return Math.min(cfg.maxCarryoverTrophies, Math.max(cfg.resetFloorTrophies, resetValue));
}

function tierParticipationBonusCoins(previousTrophies) {
  const t = Math.max(0, Number(previousTrophies) || 0);
  if (t >= 4700) return 600;
  if (t >= 3150) return 400;
  if (t >= 1950) return 250;
  if (t >= 1180) return 150;
  if (t >= 650) return 90;
  if (t >= 300) return 50;
  if (t >= 20) return 25;
  return 0;
}

function payoutForSeasonRank(rank, previousTrophies, config = DEFAULT_COC_SEASON_CONFIG) {
  const cfg = normalizeSeasonConfig(config);
  const safeTrophies = Math.max(0, Number(previousTrophies) || 0);
  if (safeTrophies < cfg.minResetEligibleTrophies) return 0;
  if (rank === 1) return cfg.firstPlaceCoins;
  if (rank === 2) return cfg.secondPlaceCoins;
  if (rank === 3) return cfg.thirdPlaceCoins;
  return tierParticipationBonusCoins(safeTrophies);
}

/**
 * Atomically ends a season once: archives all ranked players into `/seasons/{endedSeasonKey}/rankings/{uid}`,
 * pays podium + tier rewards once into `/users/{uid}` + `coin_ledger`, and applies partial trophy decay
 * into `/leaderboard/{uid}` for the new season.
 */
async function runSeasonEndRollover({
  db,
  endedSeasonKey,
  nextSeasonKey = currentUtcSeasonKey(),
  adminUid = "system_scheduler",
  adminEmail = "",
  reason = "Monthly season reset",
  nowMs = Date.now(),
}) {
  if (!isValidSeasonKey(endedSeasonKey)) {
    throw new Error(`Invalid endedSeasonKey: ${endedSeasonKey}`);
  }
  if (!isValidSeasonKey(nextSeasonKey) || nextSeasonKey <= endedSeasonKey) {
    throw new Error(`nextSeasonKey (${nextSeasonKey}) must be strictly greater than endedSeasonKey (${endedSeasonKey}).`);
  }

  const seasonRef = db.collection("seasons").doc(endedSeasonKey);
  const configRef = db.collection("app_config").doc("season_config");
  const lbSnap = await db.collection("leaderboard").get();
  const rawEntries = lbSnap.docs.map((doc) => ({ uid: doc.id, ...doc.data() }));

  return db.runTransaction(async (tx) => {
    const existingSeasonSnap = await tx.get(seasonRef);
    if (existingSeasonSnap.exists && existingSeasonSnap.data()?.settled === true) {
      throw new Error(`Season ${endedSeasonKey} has already been settled and paid out.`);
    }

    const configSnap = await tx.get(configRef);
    const config = normalizeSeasonConfig(configSnap.exists ? configSnap.data() : {});

    // Read all user profiles + ledger markers before writing
    const userDataByUid = new Map();
    const sorted = [...rawEntries].sort((a, b) => {
      const tDiff = (Number(b.trophies || 0)) - (Number(a.trophies || 0));
      if (tDiff !== 0) return tDiff;
      const wDiff = (Number(b.wins || 0)) - (Number(a.wins || 0));
      if (wDiff !== 0) return wDiff;
      const cDiff = (Number(b.totalCaptures || 0)) - (Number(a.totalCaptures || 0));
      if (cDiff !== 0) return cDiff;
      return String(a.uid).localeCompare(String(b.uid));
    });

    const activeRanked = [];
    for (const entry of sorted) {
      const userRef = db.collection("users").doc(entry.uid);
      const uSnap = await tx.get(userRef);
      if (!uSnap.exists) continue;
      const uData = uSnap.data() || {};
      if (uData.accountStatus === "deleted") continue;
      const ledgerRef = userRef.collection("coin_ledger").doc(`season_${endedSeasonKey}`);
      const ledgerSnap = await tx.get(ledgerRef);
      userDataByUid.set(entry.uid, { uData, userRef, ledgerRef, alreadyPaid: ledgerSnap.exists });
      activeRanked.push({ entry, uData });
    }

    const podium = [];
    const results = [];

    for (let idx = 0; idx < activeRanked.length; idx++) {
      const rank = idx + 1;
      const { entry, uData } = activeRanked[idx];
      const uid = entry.uid;
      const prevTrophies = Math.max(0, Number(entry.trophies || 0));
      const newTrophies = computeCocPartialTrophyReset(prevTrophies, config);
      const newTier = tierForTrophies(newTrophies);
      const prevTier = tierForTrophies(prevTrophies);
      const payoutCoins = payoutForSeasonRank(rank, prevTrophies, config);

      const state = userDataByUid.get(uid);
      const beforeCoins = Math.max(0, Number(state.uData.coins || 0));
      const appliedCoins = !state.alreadyPaid && payoutCoins > 0 ? payoutCoins : 0;
      const afterCoins = Math.min(10_000_000, beforeCoins + appliedCoins);

      if (appliedCoins > 0) {
        tx.set(state.ledgerRef, {
          txId: `season_${endedSeasonKey}`,
          userId: uid,
          type: "SEASON_BONUS",
          delta: appliedCoins,
          balanceBefore: beforeCoins,
          balanceAfter: afterCoins,
          unlockedItem: "",
          unlockedBadge: "",
          roomId: "",
          tourneyId: "",
          questId: `rank_${rank}_trophies_${prevTrophies}`,
          dayKey: endedSeasonKey,
          proofRoomIds: [],
          createdAtMs: nowMs,
        });
      }

      const updatedLb = {
        ...entry,
        trophies: newTrophies,
        leagueTitle: newTier.title,
        leagueFamily: newTier.family,
        seasonKey: nextSeasonKey,
        updatedAtMs: nowMs,
      };
      const nextValue = calculatePlayerValue(
        { ...uData, coins: afterCoins, seasonCarryoverTrophies: newTrophies },
        updatedLb
      );

      tx.update(state.userRef, {
        coins: afterCoins,
        seasonKey: nextSeasonKey,
        seasonCarryoverTrophies: newTrophies,
        playerValue: nextValue,
        ...(appliedCoins > 0 ? { lastLedgerTxId: `season_${endedSeasonKey}` } : {}),
        updatedAtMs: nowMs,
      });

      const lbRef = db.collection("leaderboard").doc(uid);
      tx.set(lbRef, {
        trophies: newTrophies,
        leagueTitle: newTier.title,
        leagueFamily: newTier.family,
        seasonKey: nextSeasonKey,
        updatedAtMs: nowMs,
      }, { merge: true });

      const rankingRef = seasonRef.collection("rankings").doc(uid);
      const rankingRecord = {
        uid,
        displayName: String(entry.displayName || uData.displayName || "Player"),
        rank,
        previousTrophies: prevTrophies,
        newTrophies,
        previousTierTitle: prevTier.title,
        newTierTitle: newTier.title,
        payoutCoins: appliedCoins,
        wins: Number(entry.wins || 0),
        gamesPlayed: Number(entry.gamesPlayed || 0),
        seasonKey: endedSeasonKey,
        settledAtMs: nowMs,
      };
      tx.set(rankingRef, rankingRecord);

      if (rank <= 3) {
        podium.push(rankingRecord);
      }
      results.push(rankingRecord);
    }

    tx.set(seasonRef, {
      seasonKey: endedSeasonKey,
      nextSeasonKey,
      settled: true,
      settledAtMs: nowMs,
      settledByUid: adminUid,
      reason: String(reason || "Monthly season reset").slice(0, 160),
      playerCount: results.length,
      configSnapshot: config,
      podium,
    });

    const auditRef = db.collection("admin_audit_logs").doc(`season_${endedSeasonKey}_${nowMs}_${crypto.randomUUID().slice(0, 6)}`);
    tx.set(auditRef, {
      auditId: auditRef.id,
      action: "SEASON_ROLLOVER",
      adminUid,
      adminEmail,
      targetUid: "",
      details: `Settled ${endedSeasonKey} -> ${nextSeasonKey}; ranked=${results.length}; podium=${podium.map((p) => `#${p.rank}:${p.uid}(${p.payoutCoins})`).join(", ")}`,
      createdAtMs: nowMs,
    });

    return {
      endedSeasonKey,
      nextSeasonKey,
      rankedCount: results.length,
      podium,
      config,
    };
  });
}

async function ensureMonthlySeasonAutoSettledIfDue(db, nowMs = Date.now()) {
  const now = new Date(nowMs);
  const nextSeasonKey = currentUtcSeasonKey(nowMs);
  const prevMonthDate = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - 1, 1));
  const endedSeasonKey = currentUtcSeasonKey(prevMonthDate.getTime());
  const prevSeasonSnap = await db.collection("seasons").doc(endedSeasonKey).get();
  if (prevSeasonSnap.exists && prevSeasonSnap.data()?.settled === true) {
    return null;
  }
  const lbSnap = await db.collection("leaderboard").get();
  const hasPreviousSeasonEntries = lbSnap.docs.some((doc) => {
    const sk = String(doc.data()?.seasonKey || "");
    return sk === endedSeasonKey;
  });
  if (!hasPreviousSeasonEntries) {
    return null;
  }
  return runSeasonEndRollover({
    db,
    endedSeasonKey,
    nextSeasonKey,
    adminUid: "system_scheduler",
    reason: "Automated UTC monthly season rollover",
    nowMs,
  });
}

async function getPlayerSeasonRecap(db, uid, nowMs = Date.now()) {
  try {
    await ensureMonthlySeasonAutoSettledIfDue(db, nowMs);
  } catch (err) {
    if (!String(err?.message || "").includes("already been settled")) {
      // Non-fatal fallback: still read any existing settled seasons
    }
  }

  const seasonsSnap = await db.collection("seasons").get();
  const settled = seasonsSnap.docs
    .map((d) => ({ id: d.id, ...d.data() }))
    .filter((s) => s.settled === true)
    .sort((a, b) => Number(b.settledAtMs || 0) - Number(a.settledAtMs || 0));

  if (settled.length === 0) {
    return { hasRecap: false, currentSeasonKey: currentUtcSeasonKey(nowMs) };
  }

  const latest = settled[0];
  const rankSnap = await db
    .collection("seasons")
    .doc(latest.seasonKey || latest.id)
    .collection("rankings")
    .doc(uid)
    .get();

  const myRanking = rankSnap.exists ? rankSnap.data() || null : null;
  return {
    hasRecap: Boolean(myRanking),
    currentSeasonKey: currentUtcSeasonKey(nowMs),
    seasonKey: latest.seasonKey || latest.id,
    nextSeasonKey: latest.nextSeasonKey || currentUtcSeasonKey(nowMs),
    settledAtMs: Number(latest.settledAtMs || 0),
    playerCount: Number(latest.playerCount || 0),
    podium: Array.isArray(latest.podium) ? latest.podium : [],
    myRanking,
  };
}

module.exports = {
  normalizeSeasonConfig,
  computeCocPartialTrophyReset,
  tierParticipationBonusCoins,
  payoutForSeasonRank,
  runSeasonEndRollover,
  ensureMonthlySeasonAutoSettledIfDue,
  getPlayerSeasonRecap,
};

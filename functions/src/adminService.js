"use strict";

const crypto = require("node:crypto");
const { tierForTrophies, BACKEND_VERSION, PRESENCE_ONLINE_WINDOW_MS } = require("./constants");
const { calculatePlayerValue } = require("./playerValue");
const { isAdRestrictionActive } = require("./adSsvService");
const { normalizeSeasonConfig, runSeasonEndRollover } = require("./seasonService");

function getAdminOwnerEmail() {
  return String(process.env.ADMIN_OWNER_EMAIL || "").trim().toLowerCase();
}

async function assertBackendAdmin(db, uid, authCtx = {}) {
  if (!uid) throw new Error("UNAUTHENTICATED: Sign in required.");
  const email = String(authCtx.email || "").trim().toLowerCase();
  const emailVerified = authCtx.emailVerified === true;
  const ownerEmail = getAdminOwnerEmail();
  if (ownerEmail && emailVerified && email === ownerEmail) {
    return { enabled: true, active: true, source: "verified_owner_email" };
  }
  const opSnap = await db.collection("admin_operators").doc(uid).get();
  const data = opSnap.exists ? opSnap.data() || {} : null;
  const isEnabled = data !== null && (data.enabled === true || data.active === true);
  if (!isEnabled) {
    throw new Error("PERMISSION_DENIED: Admin operator privileges required.");
  }
  return data;
}

async function writeAuditLog(txOrDb, { action, adminUid, adminEmail = "", targetUid = "", details = "", nowMs = Date.now(), useTx = false, db = null }) {
  const id = `audit_${nowMs}_${crypto.randomUUID().slice(0, 6)}`;
  const rawDetails =
    typeof details === "object" && details !== null
      ? (() => {
          try {
            return JSON.stringify(details);
          } catch (_) {
            return String(details);
          }
        })()
      : String(details || "");
  const payload = {
    auditId: id,
    action: String(action || "ADMIN_ACTION"),
    adminUid: String(adminUid || ""),
    adminEmail: String(adminEmail || ""),
    targetUid: String(targetUid || ""),
    details: rawDetails.slice(0, 300),
    createdAtMs: nowMs,
  };
  if (useTx) {
    if (!db) {
      throw new Error("writeAuditLog requires explicit db when useTx is true.");
    }
    txOrDb.set(db.collection("admin_audit_logs").doc(id), payload);
  } else {
    await txOrDb.collection("admin_audit_logs").doc(id).set(payload);
  }
  return payload;
}

async function getAdminPlayerDetails(db, adminUid, { targetUid, nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, authCtx);
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");

  const [uSnap, lbSnap, privSnap, trophyHistSnap, adEventsSnap] = await Promise.all([
    db.collection("users").doc(cleanTarget).get(),
    db.collection("leaderboard").doc(cleanTarget).get(),
    db.collection("users_private").doc(cleanTarget).get(),
    db.collection("users").doc(cleanTarget).collection("trophy_history").get(),
    db.collection("users").doc(cleanTarget).collection("ad_events").get(),
  ]);

  if (!uSnap.exists) throw new Error("Player not found.");
  const profile = uSnap.data() || {};
  const lb = lbSnap.exists ? lbSnap.data() || {} : {};
  const priv = privSnap.exists ? privSnap.data() || {} : {};

  const trophyHistory = trophyHistSnap.docs
    .map((d) => ({ id: d.id, ...d.data() }))
    .sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0))
    .slice(0, 50);

  const recentAdEvents = adEventsSnap.docs
    .map((d) => ({ id: d.id, ...d.data() }))
    .sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0))
    .slice(0, 30);

  const computedValue = calculatePlayerValue(profile, lb);
  const adRestriction = profile.adRestriction || null;

  return {
    uid: cleanTarget,
    displayName: String(profile.displayName || "Player"),
    avatarId: Number(profile.avatarId || 0),
    coins: Number(profile.coins || 0),
    countryCode: String(priv.countryCode || "Unknown"),
    countrySource: String(priv.countrySource || ""),
    trophies: Number(lb.trophies || 0),
    leagueTitle: String(lb.leagueTitle || tierForTrophies(lb.trophies || 0).title),
    onlineWins: Number(lb.wins || 0),
    onlineGamesPlayed: Number(lb.gamesPlayed || 0),
    gamesPlayed: Number(profile.gamesPlayed || 0),
    gamesWon: Number(profile.gamesWon || 0),
    totalPlayTimeSeconds: Number(profile.totalPlayTimeSeconds || 0),
    sessionsPlayed: Number(profile.sessionsPlayed || 0),
    blocked: Boolean(profile.blocked),
    blockedReason: String(profile.blockedReason || ""),
    accountStatus: String(profile.accountStatus || "active"),
    playerValue: computedValue,
    totalAdsWatched: Number(profile.totalAdsWatched || 0),
    totalRewardedAds: Number(profile.totalRewardedAds || 0),
    totalAdRewardCoins: Number(profile.totalAdRewardCoins || 0),
    lastAdWatchedAtMs: Number(profile.lastAdWatchedAtMs || 0),
    adRestriction: adRestriction
      ? {
          ...adRestriction,
          isCurrentlyActive: isAdRestrictionActive(adRestriction, nowMs),
        }
      : { active: false, startAtMs: 0, endAtMs: 0, reason: "", isCurrentlyActive: false },
    trophyHistory,
    recentAdEvents,
  };
}

async function adjustPlayerTrophies(db, adminUid, adminEmail, { targetUid, delta, reason, nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTarget = String(targetUid || "").trim();
  const cleanReason = String(reason || "").trim();
  const numericDelta = Math.round(Number(delta || 0));
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (!cleanReason || cleanReason.length < 3) {
    throw new Error("A clear reason (at least 3 characters) is required for trophy adjustments.");
  }
  if (!Number.isFinite(numericDelta) || numericDelta === 0 || numericDelta < -10000 || numericDelta > 10000) {
    throw new Error("Trophy adjustment delta must be non-zero between -10,000 and +10,000.");
  }

  const userRef = db.collection("users").doc(cleanTarget);
  const lbRef = db.collection("leaderboard").doc(cleanTarget);
  const historyId = `tr_${nowMs}_${Math.random().toString(36).slice(2, 7)}`;
  const histRef = userRef.collection("trophy_history").doc(historyId);
  const auditRef = db.collection("admin_audit_logs").doc(`audit_trophy_${nowMs}_${crypto.randomUUID().slice(0, 6)}`);

  return db.runTransaction(async (tx) => {
    const uSnap = await tx.get(userRef);
    if (!uSnap.exists) throw new Error("Player account not found.");
    const uData = uSnap.data() || {};
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    const beforeTrophies = Math.max(0, Number(lData.trophies || 0));
    const afterTrophies = Math.max(0, beforeTrophies + numericDelta);
    const appliedDelta = afterTrophies - beforeTrophies;
    const tier = tierForTrophies(afterTrophies);

    const nextLb = {
      userId: cleanTarget,
      displayName: String(lData.displayName || uData.displayName || "Player"),
      avatarId: Number(lData.avatarId ?? uData.avatarId ?? 0),
      trophies: afterTrophies,
      leagueTitle: tier.title,
      leagueFamily: tier.family,
      wins: Number(lData.wins || 0),
      gamesPlayed: Number(lData.gamesPlayed || 0),
      totalCaptures: Number(lData.totalCaptures || 0),
      bestStreak: Number(lData.bestStreak || 0),
      updatedAtMs: nowMs,
    };
    const nextValue = calculatePlayerValue(uData, nextLb);

    tx.set(lbRef, nextLb, { merge: true });
    tx.set(histRef, {
      id: historyId,
      targetUid: cleanTarget,
      delta: appliedDelta,
      trophiesBefore: beforeTrophies,
      trophiesAfter: afterTrophies,
      reason: cleanReason.slice(0, 200),
      adminUid,
      adminEmail: String(adminEmail || ""),
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      playerValue: nextValue,
      updatedAtMs: nowMs,
    });
    tx.set(auditRef, {
      auditId: auditRef.id,
      action: "TROPHY_ADJUSTMENT",
      adminUid,
      adminEmail: String(adminEmail || ""),
      targetUid: cleanTarget,
      details: `${beforeTrophies} -> ${afterTrophies} (${appliedDelta >= 0 ? "+" : ""}${appliedDelta}): ${cleanReason.slice(0, 120)}`,
      createdAtMs: nowMs,
    });

    return {
      targetUid: cleanTarget,
      trophiesBefore: beforeTrophies,
      trophiesAfter: afterTrophies,
      appliedDelta,
      leagueTitle: tier.title,
      playerValue: nextValue,
    };
  });
}

async function adjustPlayerCoins(db, adminUid, adminEmail, { targetUid, amount, note = "Admin adjustment", nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTarget = String(targetUid || "").trim();
  const numericAmount = Math.round(Number(amount || 0));
  const cleanNote = String(note || "Admin adjustment").trim().slice(0, 48) || "Admin adjustment";
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (!Number.isFinite(numericAmount) || numericAmount === 0 || numericAmount < -100000 || numericAmount > 100000) {
    throw new Error("Coin adjustment amount must be non-zero between -100,000 and +100,000.");
  }

  const userRef = db.collection("users").doc(cleanTarget);
  const lbRef = db.collection("leaderboard").doc(cleanTarget);
  const txId = `admin_${nowMs}_${crypto.randomUUID().slice(0, 6)}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);
  const auditRef = db.collection("admin_audit_logs").doc(`audit_coins_${nowMs}_${crypto.randomUUID().slice(0, 6)}`);

  return db.runTransaction(async (tx) => {
    const uSnap = await tx.get(userRef);
    if (!uSnap.exists) throw new Error("Player account not found.");
    const uData = uSnap.data() || {};
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, Math.max(0, beforeCoins + numericAmount));
    const appliedDelta = afterCoins - beforeCoins;
    if (appliedDelta === 0) {
      throw new Error("Coin balance is already at the allowed limit.");
    }
    const nextValue = calculatePlayerValue({ ...uData, coins: afterCoins }, lData);

    tx.set(ledgerRef, {
      txId,
      userId: cleanTarget,
      type: "ADMIN_COIN_GRANT",
      delta: appliedDelta,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem: "",
      unlockedBadge: "",
      roomId: "",
      tourneyId: "",
      questId: cleanNote,
      dayKey: "",
      proofRoomIds: [],
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      lastLedgerTxId: txId,
      playerValue: nextValue,
      updatedAtMs: nowMs,
    });
    tx.set(auditRef, {
      auditId: auditRef.id,
      action: "ADMIN_COIN_GRANT",
      adminUid,
      adminEmail: String(adminEmail || ""),
      targetUid: cleanTarget,
      details: `${beforeCoins} -> ${afterCoins} (${appliedDelta >= 0 ? "+" : ""}${appliedDelta}): ${cleanNote}`,
      createdAtMs: nowMs,
    });

    return {
      targetUid: cleanTarget,
      txId,
      coinsBefore: beforeCoins,
      coinsAfter: afterCoins,
      appliedDelta,
    };
  });
}

async function setPlayerBlocked(db, adminUid, adminEmail, { targetUid, blocked, reason = "", nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTarget = String(targetUid || "").trim();
  const shouldBlock = blocked === true;
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (shouldBlock && cleanTarget === adminUid) {
    throw new Error("You cannot block your own admin account.");
  }
  const cleanReason = shouldBlock
    ? String(reason || "Violated fair-play policy").trim().slice(0, 160) || "Violated fair-play policy"
    : "";

  const userRef = db.collection("users").doc(cleanTarget);
  const auditRef = db.collection("admin_audit_logs").doc(`audit_block_${nowMs}_${crypto.randomUUID().slice(0, 6)}`);

  return db.runTransaction(async (tx) => {
    const uSnap = await tx.get(userRef);
    if (!uSnap.exists) throw new Error("Player account not found.");
    tx.update(userRef, {
      blocked: shouldBlock,
      blockedReason: cleanReason,
      updatedAtMs: nowMs,
    });
    tx.set(auditRef, {
      auditId: auditRef.id,
      action: shouldBlock ? "PLAYER_BLOCKED" : "PLAYER_UNBLOCKED",
      adminUid,
      adminEmail: String(adminEmail || ""),
      targetUid: cleanTarget,
      details: shouldBlock ? `Blocked: ${cleanReason}` : "Unblocked player account",
      createdAtMs: nowMs,
    });
    return { targetUid: cleanTarget, blocked: shouldBlock, blockedReason: cleanReason };
  });
}

async function setPlayerAdRestriction(
  db,
  adminUid,
  adminEmail,
  { targetUid, active, startAtMs, endAtMs, reason = "", nowMs = Date.now(), authCtx = {} }
) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");

  const userRef = db.collection("users").doc(cleanTarget);
  const auditRef = db.collection("admin_audit_logs").doc(`audit_ad_restrict_${nowMs}_${crypto.randomUUID().slice(0, 6)}`);

  const cleanStart = Math.max(0, Number(startAtMs || nowMs));
  const cleanEnd = Math.max(0, Number(endAtMs || 0));
  if (active && cleanEnd <= cleanStart) {
    throw new Error("Ad restriction end time must be strictly after start time.");
  }

  return db.runTransaction(async (tx) => {
    const uSnap = await tx.get(userRef);
    if (!uSnap.exists) throw new Error("Player not found.");

    const payload = active
      ? {
          active: true,
          startAtMs: cleanStart,
          endAtMs: cleanEnd,
          reason: String(reason || "Temporary ad privilege cooldown").trim().slice(0, 180),
          updatedByUid: adminUid,
          updatedByEmail: String(adminEmail || ""),
          updatedAtMs: nowMs,
        }
      : {
          active: false,
          startAtMs: 0,
          endAtMs: 0,
          reason: "",
          updatedByUid: adminUid,
          updatedByEmail: String(adminEmail || ""),
          updatedAtMs: nowMs,
        };

    tx.update(userRef, {
      adRestriction: payload,
      updatedAtMs: nowMs,
    });
    tx.set(auditRef, {
      auditId: auditRef.id,
      action: active ? "AD_RESTRICTION_SET" : "AD_RESTRICTION_CLEARED",
      adminUid,
      adminEmail: String(adminEmail || ""),
      targetUid: cleanTarget,
      details: active
        ? `Restricted ads from ${new Date(cleanStart).toISOString()} to ${new Date(cleanEnd).toISOString()} (${payload.reason})`
        : "Cleared temporary ad restriction",
      createdAtMs: nowMs,
    });

    return {
      targetUid: cleanTarget,
      adRestriction: {
        ...payload,
        isCurrentlyActive: isAdRestrictionActive(payload, nowMs),
      },
    };
  });
}

async function getAdminAdAnalytics(db, adminUid, { sortBy = "most_ads", filterBy = "all", nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, authCtx);
  const [usersSnap, recentEventsSnap] = await Promise.all([
    db.collection("users").get(),
    db.collection("ad_events").get(),
  ]);

  const eventsByUid = {};
  for (const doc of recentEventsSnap.docs) {
    const ev = doc.data() || {};
    if (!ev.uid) continue;
    eventsByUid[ev.uid] = eventsByUid[ev.uid] || [];
    eventsByUid[ev.uid].push(ev);
  }
  for (const list of Object.values(eventsByUid)) {
    list.sort((a, b) => Number(b.createdAtMs || 0) - Number(a.createdAtMs || 0));
  }

  let rows = usersSnap.docs
    .map((d) => ({ uid: d.id, ...d.data() }))
    .filter((u) => u.accountStatus !== "deleted")
    .map((u) => {
      const restrictedNow = isAdRestrictionActive(u.adRestriction, nowMs);
      return {
        uid: u.uid,
        displayName: String(u.displayName || "Player"),
        totalAdsWatched: Number(u.totalAdsWatched || 0),
        totalRewardedAds: Number(u.totalRewardedAds || 0),
        totalAdRewardCoins: Number(u.totalAdRewardCoins || 0),
        lastAdWatchedAtMs: Number(u.lastAdWatchedAtMs || 0),
        adRestrictedNow: restrictedNow,
        adRestrictionEndAtMs: restrictedNow ? Number(u.adRestriction?.endAtMs || 0) : 0,
        recentActivity: (eventsByUid[u.uid] || []).slice(0, 5),
      };
    });

  if (filterBy === "high_watchers") {
    rows = rows.filter((r) => r.totalAdsWatched >= 5);
  } else if (filterBy === "low_or_zero") {
    rows = rows.filter((r) => r.totalAdsWatched <= 1);
  } else if (filterBy === "restricted") {
    rows = rows.filter((r) => r.adRestrictedNow);
  }

  if (sortBy === "fewest_ads") {
    rows.sort((a, b) => a.totalAdsWatched - b.totalAdsWatched || a.displayName.localeCompare(b.displayName));
  } else if (sortBy === "most_coins") {
    rows.sort((a, b) => b.totalAdRewardCoins - a.totalAdRewardCoins);
  } else if (sortBy === "recent") {
    rows.sort((a, b) => b.lastAdWatchedAtMs - a.lastAdWatchedAtMs);
  } else {
    rows.sort((a, b) => b.totalAdsWatched - a.totalAdsWatched || b.totalAdRewardCoins - a.totalAdRewardCoins);
  }

  return rows;
}

async function updateSeasonConfig(db, adminUid, adminEmail, rawConfig, nowMs = Date.now()) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...(rawConfig && rawConfig.authCtx) });
  const normalized = normalizeSeasonConfig(rawConfig);
  await db.collection("app_config").doc("season_config").set({
    ...normalized,
    updatedByUid: adminUid,
    updatedAtMs: nowMs,
  });
  await writeAuditLog(db, {
    action: "UPDATE_SEASON_CONFIG",
    adminUid,
    adminEmail,
    details: JSON.stringify(normalized),
    nowMs,
  });
  return normalized;
}

async function adminRunSeasonReset(db, adminUid, adminEmail, { endedSeasonKey, nextSeasonKey, reason, nowMs = Date.now(), authCtx = {} }) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  return runSeasonEndRollover({
    db,
    endedSeasonKey,
    nextSeasonKey,
    adminUid,
    adminEmail,
    reason,
    nowMs,
  });
}

async function updateAdPlacementsConfig(db, adminUid, adminEmail, rawConfig, nowMs = Date.now()) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...(rawConfig && rawConfig.authCtx) });
  const mult = Number(rawConfig.winRewardMultiplier || 2.0) === 1.5 ? 1.5 : 2.0;
  const payload = {
    adsEnabled: rawConfig.adsEnabled !== false,
    rewardedCoinsEnabled: rawConfig.rewardedCoinsEnabled !== false,
    backNavInterstitialEnabled: rawConfig.backNavInterstitialEnabled !== false,
    winMultiplierPopupEnabled: rawConfig.winMultiplierPopupEnabled !== false,
    offlineComebackEnabled: rawConfig.offlineComebackEnabled !== false,
    winRewardMultiplier: mult,
    rewardedAdUnitId: String(rawConfig.rewardedAdUnitId || "").trim().slice(0, 80),
    interstitialAdUnitId: String(rawConfig.interstitialAdUnitId || "").trim().slice(0, 80),
    updatedByUid: adminUid,
    updatedAtMs: nowMs,
  };
  await db.collection("app_config").doc("ad_placements").set(payload, { merge: true });
  await writeAuditLog(db, {
    action: "UPDATE_AD_CONFIG",
    adminUid,
    adminEmail,
    details: `adsEnabled=${payload.adsEnabled}, mult=${payload.winRewardMultiplier}x, comeback=${payload.offlineComebackEnabled}`,
    nowMs,
  });
  return payload;
}

async function updateAnnouncementBanner(db, adminUid, adminEmail, rawBanner = {}, nowMs = Date.now()) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...(rawBanner && rawBanner.authCtx) });
  const title = String(rawBanner.title || "").trim().slice(0, 64);
  const message = String(rawBanner.message || "").trim().slice(0, 240);
  const enabled = rawBanner.enabled === true && title.length > 0 && message.length > 0;
  const severity = ["info", "event", "warning"].includes(rawBanner.severity) ? rawBanner.severity : "info";
  const ctaLabel = String(rawBanner.ctaLabel || "").trim().slice(0, 28);
  const ctaTarget = ["none", "online_lobby", "shop", "tournaments"].includes(rawBanner.ctaTarget)
    ? rawBanner.ctaTarget
    : "none";
  const startsAtMs = Math.max(0, Number(rawBanner.startsAtMs || 0));
  const endsAtMs = Math.max(0, Number(rawBanner.endsAtMs || 0));
  if (enabled && endsAtMs > 0 && endsAtMs <= startsAtMs) {
    throw new Error("Banner end time must be after start time.");
  }

  const payload = {
    enabled,
    title,
    message,
    severity,
    ctaLabel,
    ctaTarget,
    startsAtMs,
    endsAtMs,
    updatedByUid: adminUid,
    updatedByEmail: String(adminEmail || ""),
    updatedAtMs: nowMs,
  };
  await db.collection("app_config").doc("liveops_banner").set(payload, { merge: true });
  await writeAuditLog(db, {
    action: "UPDATE_LIVEOPS_BANNER",
    adminUid,
    adminEmail,
    details: `enabled=${enabled}, severity=${severity}, title=${title}`,
    nowMs,
  });
  return payload;
}

async function sendLiveOpsNotification(
  db,
  adminUid,
  adminEmail,
  { scope = "global", targetUid = "", title, body, category = "news", nowMs = Date.now(), authCtx = {} }
) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTitle = String(title || "").trim().slice(0, 80);
  const cleanBody = String(body || "").trim().slice(0, 320);
  if (!cleanTitle || !cleanBody) {
    throw new Error("Notification title and message body are required.");
  }
  const cleanCategory = ["news", "event", "reward", "maintenance"].includes(category) ? category : "news";
  const notifId = `notif_${nowMs}_${Math.random().toString(36).slice(2, 7)}`;

  if (scope === "targeted") {
    const cleanTarget = String(targetUid || "").trim();
    if (!cleanTarget) throw new Error("targetUid is required for targeted notifications.");
    const uSnap = await db.collection("users").doc(cleanTarget).get();
    if (!uSnap.exists) throw new Error("Target player not found.");

    const payload = {
      id: notifId,
      scope: "targeted",
      targetUid: cleanTarget,
      title: cleanTitle,
      body: cleanBody,
      category: cleanCategory,
      read: false,
      readAtMs: 0,
      senderUid: adminUid,
      senderEmail: String(adminEmail || ""),
      createdAtMs: nowMs,
    };
    await db.collection("users").doc(cleanTarget).collection("inbox").doc(notifId).set(payload);
    await writeAuditLog(db, {
      action: "SEND_TARGETED_NOTIFICATION",
      adminUid,
      adminEmail,
      targetUid: cleanTarget,
      details: `${cleanCategory}: ${cleanTitle}`,
      nowMs,
    });
    return payload;
  }

  const payload = {
    id: notifId,
    scope: "global",
    title: cleanTitle,
    body: cleanBody,
    category: cleanCategory,
    active: true,
    senderUid: adminUid,
    senderEmail: String(adminEmail || ""),
    createdAtMs: nowMs,
  };
  await db.collection("global_notifications").doc(notifId).set(payload);
  await writeAuditLog(db, {
    action: "SEND_GLOBAL_NOTIFICATION",
    adminUid,
    adminEmail,
    details: `${cleanCategory}: ${cleanTitle}`,
    nowMs,
  });
  return payload;
}

async function getSystemHealth(db, { nowMs = Date.now() } = {}) {
  const start = Date.now();
  let firestoreOk = false;
  try {
    await db.collection("app_config").doc("season_config").get();
    firestoreOk = true;
  } catch (_) {
    firestoreOk = false;
  }
  const latencyMs = Math.max(1, Date.now() - start);
  const enforceAppCheck = process.env.ENFORCE_APP_CHECK === "true";
  const admobSsvKeyConfigured = Boolean(
    process.env.ADMOB_SSV_KEYS_JSON || process.env.ADMOB_SSV_VERIFIER_URL
  );
  return {
    ok: firestoreOk,
    version: BACKEND_VERSION,
    firestoreOk,
    enforceAppCheck,
    admobSsvKeyConfigured,
    latencyMs,
    serverTimeMs: nowMs,
  };
}

async function deleteCollectionDocsInBatches(colRef, batchSize = 200) {
  if (!colRef || typeof colRef.get !== "function") return 0;
  let deleted = 0;
  const snap = await colRef.get();
  if (!snap || !snap.docs || snap.docs.length === 0) return 0;
  for (let i = 0; i < snap.docs.length; i += batchSize) {
    const chunk = snap.docs.slice(i, i + batchSize);
    for (const d of chunk) {
      await colRef.doc(d.id).delete();
      deleted++;
    }
  }
  return deleted;
}

async function hardDeleteUserRecords(db, authAdmin, targetUid) {
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");

  const userRef = db.collection("users").doc(cleanTarget);
  const userSnap = await userRef.get();
  const userData = userSnap.exists ? userSnap.data() || {} : {};
  const clubId = String(userData.clubId || "").trim();

  // Remove reciprocal friend docs before deleting user's own friends subcollection.
  try {
    const friendsSnap = await userRef.collection("friends").get();
    for (const fDoc of (friendsSnap && friendsSnap.docs) || []) {
      const friendUid = fDoc.id;
      if (friendUid && friendUid !== cleanTarget) {
        try {
          await db.collection("users").doc(friendUid).collection("friends").doc(cleanTarget).delete();
        } catch (_) {
          // Ignore missing reciprocal friend doc
        }
      }
    }
  } catch (_) {
    // Continue cleanup even if friends subcollection read fails
  }

  // Delete user subcollections
  const subcollections = ["friends", "inbox", "trophy_history", "ad_events", "coin_ledger"];
  for (const sub of subcollections) {
    try {
      await deleteCollectionDocsInBatches(userRef.collection(sub));
    } catch (_) {
      // Ignore missing/empty subcollection
    }
  }

  // Clean up friend_requests and room_invites involving the user
  for (const relCol of ["friend_requests", "room_invites"]) {
    try {
      const relColRef = db.collection(relCol);
      const relSnap = await relColRef.where("participantUids", "array-contains", cleanTarget).get();
      for (const rDoc of (relSnap && relSnap.docs) || []) {
        await relColRef.doc(rDoc.id).delete();
      }
    } catch (_) {
      // Continue cleanup even if query unsupported in mock
    }
  }

  // Clean up club membership if present
  if (clubId) {
    try {
      const clubRef = db.collection("clubs").doc(clubId);
      const memberRef = clubRef.collection("members").doc(cleanTarget);
      const leavingSnap = await memberRef.get();
      const leavingTrophies = leavingSnap.exists ? Math.max(0, Number((leavingSnap.data() || {}).trophies || 0)) : 0;
      await memberRef.delete();
      const clubSnap = await clubRef.get();
      if (clubSnap.exists) {
        const clubData = clubSnap.data() || {};
        const prevMemberUids = Array.isArray(clubData.memberUids) ? clubData.memberUids : [];
        const nextMemberUids = prevMemberUids.filter((m) => m !== cleanTarget);
        const remainingMembersSnap = await clubRef.collection("members").get();
        const remainingMembers = ((remainingMembersSnap && remainingMembersSnap.docs) || [])
          .filter((d) => d.id !== cleanTarget)
          .map((d) => ({ uid: d.id, ...(d.data() || {}) }))
          .sort((a, b) => Number(b.trophies || 0) - Number(a.trophies || 0));
        if (nextMemberUids.length === 0 || (prevMemberUids.length === 0 && remainingMembers.length === 0)) {
          await deleteCollectionDocsInBatches(clubRef.collection("members"));
          await deleteCollectionDocsInBatches(clubRef.collection("messages"));
          await clubRef.delete();
        } else {
          const updatePayload = {
            memberUids: nextMemberUids,
            memberCount: prevMemberUids.length > 0 ? nextMemberUids.length : remainingMembers.length,
            totalTrophies: Math.max(0, Number(clubData.totalTrophies || 0) - leavingTrophies),
          };
          if (clubData.leaderUid === cleanTarget && remainingMembers.length > 0) {
            const successor = remainingMembers[0];
            updatePayload.leaderUid = successor.uid;
            updatePayload.leaderName = String(successor.displayName || "Leader").slice(0, 24);
            await clubRef.collection("members").doc(successor.uid).update({ role: "LEADER" }).catch(() => {});
            await db.collection("users").doc(successor.uid).update({ clubRole: "LEADER" }).catch(() => {});
          }
          await clubRef.update(updatePayload);
        }
      }
    } catch (_) {
      // Continue cleanup even if club already deleted
    }
  }

  // Delete top-level user documents
  await Promise.all([
    db.collection("users_private").doc(cleanTarget).delete().catch(() => {}),
    db.collection("leaderboard").doc(cleanTarget).delete().catch(() => {}),
    userRef.delete().catch(() => {}),
  ]);

  let authDeleted = false;
  if (authAdmin && typeof authAdmin.deleteUser === "function") {
    try {
      await authAdmin.deleteUser(cleanTarget);
      authDeleted = true;
    } catch (err) {
      const code = err && err.code ? String(err.code) : "";
      if (code !== "auth/user-not-found") {
        // Record failure in return metadata without leaving ghost Firestore docs
        authDeleted = false;
      } else {
        authDeleted = true;
      }
    }
  }

  return {
    deleted: true,
    targetUid: cleanTarget,
    authDeleted,
  };
}

async function deletePlayerAccount(
  db,
  adminUid,
  adminEmail,
  { targetUid, reason = "Deleted by admin", authAdmin = null, nowMs = Date.now(), authCtx = {} } = {}
) {
  await assertBackendAdmin(db, adminUid, { email: adminEmail, ...authCtx });
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (cleanTarget === adminUid) {
    throw new Error("You cannot delete your own admin account from the player list.");
  }

  const userSnap = await db.collection("users").doc(cleanTarget).get();
  const targetName = userSnap.exists ? String((userSnap.data() || {}).displayName || "Player") : "Player";
  const result = await hardDeleteUserRecords(db, authAdmin, cleanTarget);

  await writeAuditLog(db, {
    action: "ADMIN_DELETE_PLAYER",
    adminUid,
    adminEmail,
    targetUid: cleanTarget,
    details: {
      targetName: targetName.slice(0, 40),
      reason: String(reason || "Deleted by admin").slice(0, 160),
      authDeleted: result.authDeleted,
    },
    nowMs,
  });

  return result;
}

async function deleteOwnAccount(db, uid, { authAdmin = null } = {}) {
  const cleanUid = String(uid || "").trim();
  if (!cleanUid) throw new Error("UNAUTHENTICATED: Missing user UID.");
  return hardDeleteUserRecords(db, authAdmin, cleanUid);
}

async function getAdminTelemetry(db, adminUid, { nowMs = Date.now(), authCtx = {} } = {}) {
  await assertBackendAdmin(db, adminUid, authCtx);
  const [health, usersSnap, roomsSnap, tourneysSnap, clubsSnap, reportsSnap, auditSnap] = await Promise.all([
    getSystemHealth(db, { nowMs }),
    db.collection("users").get(),
    db.collection("online_rooms").get(),
    db.collection("online_tournaments").get(),
    db.collection("clubs").get(),
    db.collection("player_reports").get(),
    db.collection("admin_audit_logs").get(),
  ]);

  const users = usersSnap.docs
    .map((d) => d.data() || {})
    .filter((u) => u.accountStatus !== "deleted");
  const rooms = roomsSnap.docs.map((d) => d.data() || {});
  const tourneys = tourneysSnap.docs.map((d) => d.data() || {});
  const reports = reportsSnap.docs.map((d) => d.data() || {});
  const audits = auditSnap.docs.map((d) => d.data() || {});

  const dayAgo = nowMs - 86_400_000;
  const activeUsers24h = users.filter((u) => {
    const seen = Number(u.lastSeenAtMs || u.updatedAtMs || 0);
    return seen >= dayAgo;
  }).length;
  const onlineNowCount = users.filter((u) => {
    const seen = Number(u.lastSeenAtMs || 0);
    return seen > 0 && nowMs - seen <= PRESENCE_ONLINE_WINDOW_MS && u.presenceStatus !== "offline";
  }).length;

  return {
    totalUsers: users.length,
    activeUsers24h,
    onlineNowCount,
    activeRooms: rooms.filter((r) => r.status === "playing").length,
    waitingRooms: rooms.filter((r) => r.status === "waiting").length,
    openTournaments: tourneys.filter((t) => t.status === "waiting" || t.status === "playing").length,
    clubsCount: clubsSnap.docs.length,
    openReportsCount: reports.filter((r) => r.status === "open").length,
    auditEvents24h: audits.filter((a) => Number(a.createdAtMs || 0) >= dayAgo).length,
    deploymentChecks: {
      firestoreOk: health.firestoreOk,
      enforceAppCheck: health.enforceAppCheck,
      admobSsvKeyConfigured: health.admobSsvKeyConfigured,
      backendVersion: health.version,
      probeLatencyMs: health.latencyMs,
    },
    measuredAtMs: nowMs,
  };
}

module.exports = {
  assertBackendAdmin,
  getAdminPlayerDetails,
  adjustPlayerTrophies,
  adjustPlayerCoins,
  setPlayerBlocked,
  setPlayerAdRestriction,
  getAdminAdAnalytics,
  updateSeasonConfig,
  adminRunSeasonReset,
  updateAdPlacementsConfig,
  updateAnnouncementBanner,
  sendLiveOpsNotification,
  getSystemHealth,
  getAdminTelemetry,
  hardDeleteUserRecords,
  deletePlayerAccount,
  deleteOwnAccount,
};

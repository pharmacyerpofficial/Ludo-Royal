"use strict";

const { tierForTrophies } = require("./constants");
const { calculatePlayerValue } = require("./playerValue");
const { isAdRestrictionActive } = require("./adSsvService");
const { normalizeSeasonConfig, runSeasonEndRollover } = require("./seasonService");

async function assertBackendAdmin(db, uid) {
  if (!uid) throw new Error("UNAUTHENTICATED: Sign in required.");
  const opSnap = await db.collection("admin_operators").document(uid).get();
  if (!opSnap.exists || opSnap.data()?.enabled === false) {
    throw new Error("PERMISSION_DENIED: Admin operator privileges required.");
  }
  return opSnap.data() || { enabled: true };
}

async function writeAuditLog(txOrDb, { action, adminUid, adminEmail = "", targetUid = "", details = "", nowMs = Date.now(), useTx = false }) {
  const id = `audit_${nowMs}_${Math.random().toString(36).slice(2, 8)}`;
  const payload = {
    auditId: id,
    action: String(action || "ADMIN_ACTION"),
    adminUid: String(adminUid || ""),
    adminEmail: String(adminEmail || ""),
    targetUid: String(targetUid || ""),
    details: String(details || "").slice(0, 300),
    createdAtMs: nowMs,
  };
  if (useTx) {
    txOrDb.set(txOrDb._db.collection("admin_audit_logs").document(id), payload);
  } else {
    await txOrDb.collection("admin_audit_logs").document(id).set(payload);
  }
  return payload;
}

async function getAdminPlayerDetails(db, adminUid, { targetUid, nowMs = Date.now() }) {
  await assertBackendAdmin(db, adminUid);
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");

  const [uSnap, lbSnap, privSnap, trophyHistSnap, adEventsSnap] = await Promise.all([
    db.collection("users").document(cleanTarget).get(),
    db.collection("leaderboard").document(cleanTarget).get(),
    db.collection("users_private").document(cleanTarget).get(),
    db.collection("users").document(cleanTarget).collection("trophy_history").get(),
    db.collection("users").document(cleanTarget).collection("ad_events").get(),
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

async function adjustPlayerTrophies(db, adminUid, adminEmail, { targetUid, delta, reason, nowMs = Date.now() }) {
  await assertBackendAdmin(db, adminUid);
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

  const userRef = db.collection("users").document(cleanTarget);
  const lbRef = db.collection("leaderboard").document(cleanTarget);
  const historyId = `tr_${nowMs}_${Math.random().toString(36).slice(2, 7)}`;
  const histRef = userRef.collection("trophy_history").document(historyId);
  const auditRef = db.collection("admin_audit_logs").document(`audit_trophy_${nowMs}`);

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

async function setPlayerAdRestriction(
  db,
  adminUid,
  adminEmail,
  { targetUid, active, startAtMs, endAtMs, reason = "", nowMs = Date.now() }
) {
  await assertBackendAdmin(db, adminUid);
  const cleanTarget = String(targetUid || "").trim();
  if (!cleanTarget) throw new Error("targetUid is required.");

  const userRef = db.collection("users").document(cleanTarget);
  const auditRef = db.collection("admin_audit_logs").document(`audit_ad_restrict_${nowMs}`);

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

async function getAdminAdAnalytics(db, adminUid, { sortBy = "most_ads", filterBy = "all", nowMs = Date.now() }) {
  await assertBackendAdmin(db, adminUid);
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
  await assertBackendAdmin(db, adminUid);
  const normalized = normalizeSeasonConfig(rawConfig);
  await db.collection("app_config").document("season_config").set({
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

async function adminRunSeasonReset(db, adminUid, adminEmail, { endedSeasonKey, nextSeasonKey, reason, nowMs = Date.now() }) {
  await assertBackendAdmin(db, adminUid);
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
  await assertBackendAdmin(db, adminUid);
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
  await db.collection("app_config").document("ad_placements").set(payload, { merge: true });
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
  await assertBackendAdmin(db, adminUid);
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
  await db.collection("app_config").document("liveops_banner").set(payload, { merge: true });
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
  { scope = "global", targetUid = "", title, body, category = "news", nowMs = Date.now() }
) {
  await assertBackendAdmin(db, adminUid);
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
    const uSnap = await db.collection("users").document(cleanTarget).get();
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
    await db.collection("users").document(cleanTarget).collection("inbox").document(notifId).set(payload);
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
  await db.collection("global_notifications").document(notifId).set(payload);
  await writeAuditLog(db, {
    action: "SEND_GLOBAL_NOTIFICATION",
    adminUid,
    adminEmail,
    details: `${cleanCategory}: ${cleanTitle}`,
    nowMs,
  });
  return payload;
}

module.exports = {
  assertBackendAdmin,
  getAdminPlayerDetails,
  adjustPlayerTrophies,
  setPlayerAdRestriction,
  getAdminAdAnalytics,
  updateSeasonConfig,
  adminRunSeasonReset,
  updateAdPlacementsConfig,
  updateAnnouncementBanner,
  sendLiveOpsNotification,
};

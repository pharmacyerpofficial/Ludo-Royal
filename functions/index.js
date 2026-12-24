"use strict";

const { onRequest } = require("firebase-functions/v2/https");
const { onSchedule } = require("firebase-functions/v2/scheduler");
const { initializeApp } = require("firebase-admin/app");
const { getFirestore } = require("firebase-admin/firestore");
const { getAuth } = require("firebase-admin/auth");
const { getAppCheck } = require("firebase-admin/app-check");

const { FIRESTORE_DATABASE_ID, currentUtcSeasonKey } = require("./src/constants");
const { processVerifiedRewardedAdSsv } = require("./src/adSsvService");
const { runSeasonEndRollover, getPlayerSeasonRecap } = require("./src/seasonService");
const matchService = require("./src/matchService");
const socialService = require("./src/socialService");
const adminService = require("./src/adminService");
const shopService = require("./src/shopCatalog");

const app = initializeApp();
const db = getFirestore(app, FIRESTORE_DATABASE_ID);

async function authenticateRequest(req) {
  const authHeader = String(req.headers.authorization || "");
  if (!authHeader.startsWith("Bearer ")) {
    throw new Error("UNAUTHENTICATED: Missing Firebase ID token.");
  }
  const idToken = authHeader.slice(7).trim();
  const decoded = await getAuth(app).verifyIdToken(idToken);

  if (process.env.ENFORCE_APP_CHECK === "true") {
    const appCheckToken = String(req.headers["x-firebase-appcheck"] || "").trim();
    if (!appCheckToken) {
      throw new Error("APP_CHECK_REQUIRED: Missing X-Firebase-AppCheck token.");
    }
    await getAppCheck(app).verifyToken(appCheckToken);
  }
  return decoded;
}

function sendJson(res, status, body) {
  res.status(status).set("Content-Type", "application/json").send(JSON.stringify(body));
}

exports.admobSsvCallback = onRequest(async (req, res) => {
  try {
    const rawQuery = req.originalUrl && req.originalUrl.includes("?")
      ? req.originalUrl.split("?")[1]
      : "";
    const result = await processVerifiedRewardedAdSsv({
      db,
      rawQueryString: rawQuery,
      params: req.query || {},
    });
    sendJson(res, 200, { status: "ok", ...result });
  } catch (err) {
    const msg = err && err.message ? String(err.message) : "";
    if (msg.includes("Duplicate")) {
      sendJson(res, 200, { status: "rejected", error: "Duplicate transaction" });
      return;
    }
    console.error("[admobSsvCallback] Verification failed:", err);
    sendJson(res, 400, { status: "rejected", error: "Request failed" });
  }
});

exports.api = onRequest(async (req, res) => {
  if (req.method === "OPTIONS") {
    res.status(204).send("");
    return;
  }
  try {
    const user = await authenticateRequest(req);
    const uid = user.uid;
    const email = user.email || "";
    const authCtx = { email, emailVerified: user.email_verified === true };
    const rawBody = typeof req.body === "object" && req.body ? req.body : {};
    const { authCtx: _a, nowMs: _n, rngIntFn: _r, ...body } = rawBody;
    const route = String(req.path || "").replace(/^\/+/, "");

    let data;
    switch (route) {
      case "match/start":
        data = await matchService.startOnlineMatch(db, uid, body);
        break;
      case "match/roll":
        data = await matchService.rollOnlineDice(db, uid, body);
        break;
      case "match/selectDie":
        data = await matchService.selectOnlineDie(db, uid, body);
        break;
      case "match/move":
        data = await matchService.moveOnlineToken(db, uid, body);
        break;
      case "match/skip":
        data = await matchService.skipOnlineTurn(db, uid, body);
        break;
      case "match/forfeit":
        data = await matchService.forfeitOnlineMatch(db, uid, body);
        break;
      case "match/timeoutTurn":
        data = await matchService.timeoutOnlineTurn(db, uid, body);
        break;
      case "match/heartbeat":
        data = await matchService.heartbeatRoom(db, uid, body);
        break;
      case "match/disconnect":
        data = await matchService.markPlayerDisconnected(db, uid, body);
        break;
      case "match/claimDisconnectForfeit":
        data = await matchService.claimDisconnectForfeit(db, uid, body);
        break;
      case "match/createRematch":
        data = await matchService.createOrJoinRematch(db, uid, body);
        break;
      case "match/quickChat":
        data = await matchService.sendRoomQuickChat(db, uid, body);
        break;
      case "social/searchPlayers":
        data = await socialService.searchPlayers(db, uid, body);
        break;
      case "social/sendFriendRequest":
        data = await socialService.sendFriendRequest(db, uid, body);
        break;
      case "social/respondFriendRequest":
        data = await socialService.respondFriendRequest(db, uid, body);
        break;
      case "social/removeFriend":
        data = await socialService.removeFriend(db, uid, body);
        break;
      case "social/sendRoomInvite":
        data = await socialService.sendRoomInvite(db, uid, body);
        break;
      case "social/respondRoomInvite":
        data = await socialService.respondRoomInvite(db, uid, body);
        break;
      case "social/presence":
        data = await socialService.updatePresence(db, uid, body);
        break;
      case "social/friendsPresence":
        data = await socialService.listFriendsWithPresence(db, uid, body);
        break;
      case "social/createClub":
        data = await socialService.createClub(db, uid, body);
        break;
      case "social/listClubs":
        data = await socialService.listClubs(db, uid, body);
        break;
      case "social/joinClub":
        data = await socialService.joinClub(db, uid, body);
        break;
      case "social/leaveClub":
        data = await socialService.leaveClub(db, uid, body);
        break;
      case "social/sendClubMessage":
        data = await socialService.sendClubMessage(db, uid, body);
        break;
      case "season/recap":
        data = await getPlayerSeasonRecap(db, uid);
        break;
      case "economy/claimQuest":
        data = await matchService.claimVerifiedDailyMission(db, uid, body);
        break;
      case "economy/claimGrandChest":
        data = await matchService.claimVerifiedDailyGrandChest(db, uid, body);
        break;
      case "economy/claimAchievement":
        data = await matchService.claimVerifiedAchievement(db, uid, body);
        break;
      case "economy/claimRankReward":
        data = await matchService.claimVerifiedRankReward(db, uid, body);
        break;
      case "economy/shopCatalog":
        data = await shopService.listShopCatalogForPlayer(db, uid);
        break;
      case "economy/purchaseItem":
        data = await shopService.purchaseShopItem(db, uid, body);
        break;
      case "tournament/claimPayout":
        data = await matchService.claimVerifiedTournamentPayout(db, uid, body);
        break;
      case "profile/syncCountry": {
        const headerCountry =
          req.headers["x-appengine-country"] ||
          req.headers["cf-ipcountry"] ||
          req.headers["x-country-code"] ||
          "";
        data = await matchService.syncPrivateCountry(db, uid, {
          countryCode: headerCountry || body.countryCode || "",
          source: headerCountry ? "header" : "device_locale",
        });
        break;
      }
      case "profile/deleteAccount":
        data = await adminService.deleteOwnAccount(db, uid, { authAdmin: getAuth(app) });
        break;
      case "admin/playerDetails":
        data = await adminService.getAdminPlayerDetails(db, uid, { ...body, authCtx });
        break;
      case "admin/deletePlayer":
        data = await adminService.deletePlayerAccount(db, uid, email, { ...body, authAdmin: getAuth(app), authCtx });
        break;
      case "admin/adjustTrophies":
        data = await adminService.adjustPlayerTrophies(db, uid, email, { ...body, authCtx });
        break;
      case "admin/adjustCoins":
        data = await adminService.adjustPlayerCoins(db, uid, email, { ...body, authCtx });
        break;
      case "admin/setBlocked":
        data = await adminService.setPlayerBlocked(db, uid, email, { ...body, authCtx });
        break;
      case "admin/adRestriction":
        data = await adminService.setPlayerAdRestriction(db, uid, email, { ...body, authCtx });
        break;
      case "admin/adAnalytics":
        data = await adminService.getAdminAdAnalytics(db, uid, { ...body, authCtx });
        break;
      case "admin/seasonConfig":
        data = await adminService.updateSeasonConfig(db, uid, email, { ...body, authCtx });
        break;
      case "admin/seasonRollover":
        data = await adminService.adminRunSeasonReset(db, uid, email, { ...body, authCtx });
        break;
      case "admin/adConfig":
        data = await adminService.updateAdPlacementsConfig(db, uid, email, { ...body, authCtx });
        break;
      case "admin/liveopsBanner":
        data = await adminService.updateAnnouncementBanner(db, uid, email, { ...body, authCtx });
        break;
      case "admin/sendNotification":
        data = await adminService.sendLiveOpsNotification(db, uid, email, { ...body, authCtx });
        break;
      case "system/health": {
        let isAdmin = false;
        try {
          await adminService.assertBackendAdmin(db, uid, authCtx);
          isAdmin = true;
        } catch (authErr) {
          if (!String(authErr && authErr.message ? authErr.message : "").startsWith("PERMISSION_DENIED")) {
            throw authErr;
          }
        }
        const health = await adminService.getSystemHealth(db);
        data = isAdmin ? health : { ok: health.ok };
        break;
      }
      case "admin/telemetry":
        data = await adminService.getAdminTelemetry(db, uid, { ...body, authCtx });
        break;
      default:
        sendJson(res, 404, { error: "Unknown endpoint" });
        return;
    }

    sendJson(res, 200, { ok: true, data });
  } catch (err) {
    const msg = err && err.message ? String(err.message) : "";
    const isKnownError =
      msg.startsWith("UNAUTHENTICATED") ||
      msg.startsWith("APP_CHECK") ||
      msg.startsWith("PERMISSION_DENIED") ||
      msg.startsWith("STALE_STATE");
    if (!isKnownError) {
      console.error("[api] Request failed:", err);
    }
    const status = msg.startsWith("UNAUTHENTICATED") || msg.startsWith("APP_CHECK")
      ? 401
      : msg.startsWith("PERMISSION_DENIED")
      ? 403
      : msg.startsWith("STALE_STATE")
      ? 409
      : 400;
    sendJson(res, status, { ok: false, error: isKnownError ? msg : "Request failed" });
  }
});

exports.monthlySeasonRollover = onSchedule("5 0 1 * *", async () => {
  const now = new Date();
  const nextSeasonKey = currentUtcSeasonKey(now.getTime());
  const prevMonthDate = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - 1, 1));
  const endedSeasonKey = currentUtcSeasonKey(prevMonthDate.getTime());
  await runSeasonEndRollover({
    db,
    endedSeasonKey,
    nextSeasonKey,
    adminUid: "system_scheduler",
    reason: "Automated UTC monthly season rollover",
  });
});

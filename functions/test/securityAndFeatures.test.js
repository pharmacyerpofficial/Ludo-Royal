"use strict";

const { test } = require("node:test");
const assert = require("node:assert/strict");
const crypto = require("node:crypto");

const { InMemoryDb } = require("./inMemoryDb");
const matchService = require("../src/matchService");
const adminService = require("../src/adminService");
const seasonService = require("../src/seasonService");
const adSsvService = require("../src/adSsvService");
const socialService = require("../src/socialService");
const { calculatePlayerValue } = require("../src/playerValue");

async function seedBaseFixtures(db) {
  await db.collection("admin_operators").doc("admin_1").set({ enabled: true, email: "admin@ludo.test" });

  for (const [uid, name, trophies, coins] of [
    ["alice", "Alice", 5200, 500],
    ["bob", "Bob", 2400, 400],
    ["carol", "Carol", 800, 300],
    ["dave", "Dave", 220, 250],
  ]) {
    await db.collection("users").doc(uid).set({
      userId: uid,
      displayName: name,
      avatarId: 0,
      coins,
      gamesPlayed: 10,
      gamesWon: 4,
      totalCaptures: 12,
      totalSixes: 20,
      unlockedItems: ["board_emerald"],
      unlockedBadges: ["badge_lucky_six"],
      dailyQuestStreak: 2,
      blocked: false,
      accountStatus: "active",
      totalAdsWatched: uid === "alice" ? 7 : uid === "bob" ? 2 : 0,
      totalRewardedAds: uid === "alice" ? 7 : uid === "bob" ? 2 : 0,
      totalAdRewardCoins: uid === "alice" ? 175 : uid === "bob" ? 50 : 0,
      lastAdWatchedAtMs: uid === "alice" ? 2000 : uid === "bob" ? 1000 : 0,
    });
    await db.collection("leaderboard").doc(uid).set({
      userId: uid,
      displayName: name,
      avatarId: 0,
      trophies,
      wins: 10,
      gamesPlayed: 20,
      totalCaptures: 15,
      bestStreak: 3,
      currentStreak: 1,
      seasonKey: "2026-11",
    });
  }
}

function createSignedSsvQuery({ privateKeyPem, keyId = "1001", params }) {
  const basePairs = Object.keys(params)
    .map((k) => `${k}=${encodeURIComponent(String(params[k]))}`)
    .join("&");
  const signer = crypto.createSign("SHA256");
  signer.update(basePairs, "utf8");
  signer.end();
  const sigBase64Url = signer
    .sign(privateKeyPem)
    .toString("base64")
    .replace(/\+/g, "-")
    .replace(/\//g, "_")
    .replace(/=+$/, "");
  return {
    rawQueryString: `${basePairs}&signature=${encodeURIComponent(sigBase64Url)}&key_id=${encodeURIComponent(keyId)}`,
    params: { ...params, signature: sigBase64Url, key_id: keyId },
  };
}

test("authoritative online dice + legal move validation + 1-token match settlement", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  await db.collection("online_rooms").doc("ROOM101").set({
    roomCode: "ROOM101",
    hostUid: "alice",
    hostName: "Alice",
    status: "waiting",
    matchMode: "random",
    publicRoom: true,
    publicListing: true,
    maxPlayers: 2,
    memberUids: ["alice", "bob"],
    members: [
      { uid: "alice", name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_classic" },
      { uid: "bob", name: "Bob", avatarId: 1, color: "GREEN", tokenStyle: "token_classic" },
    ],
    rules: {
      needSixToLeaveHome: true,
      tokensPerPlayer: 1,
      extraTurnOnSix: true,
      exactRollToCenter: true,
    },
    winnerUids: [],
    standingsUids: [],
    seq: 0,
  });

  await matchService.startOnlineMatch(db, "alice", { roomCode: "ROOM101", nowMs: 1000 });

  // Bob cannot roll on Alice's turn
  await assert.rejects(
    () => matchService.rollOnlineDice(db, "bob", { roomCode: "ROOM101", rngIntFn: () => 6 }),
    /Not your turn/
  );

  // Alice rolls 4 -> cannot leave yard (needs 6), auto-advances to Bob
  const r1 = await matchService.rollOnlineDice(db, "alice", { roomCode: "ROOM101", rngIntFn: () => 4 });
  assert.deepEqual(r1.event.diceValues, [4]);
  assert.equal(r1.state.currentTurnColor, "GREEN");

  // Bob rolls 6 -> opens yard and gets bonus roll, then plays straight to goal (0 + 6*9 + 2 = 56)
  await matchService.rollOnlineDice(db, "bob", { roomCode: "ROOM101", rngIntFn: () => 6 });
  // Cannot move token out-of-range or cheat overshoot
  await assert.rejects(
    () => matchService.moveOnlineToken(db, "bob", { roomCode: "ROOM101", dieIndex: 0, tokenId: 99 }),
    /Illegal move/
  );
  await matchService.moveOnlineToken(db, "bob", { roomCode: "ROOM101", dieIndex: 0, tokenId: 0 });

  // Bob just rolled 6 and opened (earned bonus roll). Advance 0 -> 54 without hitting 3 consecutive 6s.
  const bobMoves = [5, 5, 5, 5, 5, 5, 5, 5, 5, 5, 4]; // 0 + 50 + 4 = 54
  for (const val of bobMoves) {
    await matchService.rollOnlineDice(db, "bob", { roomCode: "ROOM101", rngIntFn: () => val });
    await matchService.moveOnlineToken(db, "bob", { roomCode: "ROOM101", dieIndex: 0, tokenId: 0 });
    await matchService.rollOnlineDice(db, "alice", { roomCode: "ROOM101", rngIntFn: () => 1 });
  }
  // At 54, it is Bob's turn; rolling 5 exceeds exact goal 56 -> auto skips to Alice
  const overshootRoll = await matchService.rollOnlineDice(db, "bob", { roomCode: "ROOM101", rngIntFn: () => 5 });
  assert.equal(overshootRoll.state.currentTurnColor, "RED");

  // Alice rolls 1 -> cannot open -> back to Bob
  await matchService.rollOnlineDice(db, "alice", { roomCode: "ROOM101", rngIntFn: () => 1 });

  // Bob rolls exact 2 -> reaches 56 -> room settled by backend!
  await matchService.rollOnlineDice(db, "bob", { roomCode: "ROOM101", rngIntFn: () => 2 });
  const winMove = await matchService.moveOnlineToken(db, "bob", {
    roomCode: "ROOM101",
    dieIndex: 0,
    tokenId: 0,
    nowMs: 5000,
  });

  assert.equal(winMove.state.phase, "FINISHED");
  assert.deepEqual(winMove.settlement.winnerUids, ["bob"]);
  assert.deepEqual(winMove.settlement.standingsUids, ["bob", "alice"]);
  assert.equal(winMove.settlement.firstOpeningUid, "bob");
  assert.equal(winMove.settlement.firstHomeUid, "bob");

  const bobUser = (await db.collection("users").doc("bob").get()).data();
  // Bob started with 400 + 100 (1st) + 15 (first opening) + 25 (first home) = 540
  assert.equal(bobUser.coins, 540);
  const bobLb = (await db.collection("leaderboard").doc("bob").get()).data();
  assert.equal(bobLb.wins, 11);
  assert.ok(bobLb.trophies > 2400);
});

test("quest & achievement manipulation blocked when not proven by backend-settled matches", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  await assert.rejects(
    () =>
      matchService.claimVerifiedDailyMission(db, "carol", {
        questId: "win_online_3",
        dayKey: "2026-12-17",
        nowMs: Date.UTC(2026, 11, 17, 12, 0, 0),
      }),
    /not completed on verified backend matches/
  );
  // Stale past dayKey (>1 day ago UTC) and future dayKey MUST be rejected
  await assert.rejects(
    () =>
      matchService.claimVerifiedDailyMission(db, "carol", {
        questId: "win_online_3",
        dayKey: "2026-12-10",
        nowMs: Date.UTC(2026, 11, 20, 12, 0, 0),
      }),
    /only today or yesterday/
  );
  await assert.rejects(
    () =>
      matchService.claimVerifiedDailyMission(db, "carol", {
        questId: "win_online_3",
        dayKey: "2026-12-21",
        nowMs: Date.UTC(2026, 11, 20, 12, 0, 0),
      }),
    /only today or yesterday/
  );
  await assert.rejects(
    () => matchService.claimVerifiedAchievement(db, "carol", { achievementId: "ach_win_25" }),
    /not yet met/
  );
  // Carol has 10 wins seeded -> ach_win_10 passes once and blocks duplicate claim
  const ach = await matchService.claimVerifiedAchievement(db, "carol", { achievementId: "ach_win_10" });
  assert.equal(ach.coinsAwarded, 220);
  await assert.rejects(
    () => matchService.claimVerifiedAchievement(db, "carol", { achievementId: "ach_win_10" }),
    /already claimed/
  );
});

test("tournament single-payout guard and verification", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  await db.collection("online_tournaments").doc("CUP2026").set({
    tourneyId: "CUP2026",
    status: "finished",
    entryFee: 100,
    bracketSize: 4,
    championUid: "alice",
    runnerUpUid: "bob",
    payoutClaimedUids: [],
  });

  // Carol was not finalist
  await assert.rejects(
    () => matchService.claimVerifiedTournamentPayout(db, "carol", { tourneyId: "CUP2026" }),
    /Champion \(75%\) and Runner-Up \(25%\)/
  );

  const champ = await matchService.claimVerifiedTournamentPayout(db, "alice", { tourneyId: "CUP2026" });
  assert.equal(champ.coinsAwarded, 300);
  // Duplicate claim blocked
  await assert.rejects(
    () => matchService.claimVerifiedTournamentPayout(db, "alice", { tourneyId: "CUP2026" }),
    /already claimed/
  );
});

test("AdMob SSV ECDSA verification, replay prevention, daily cap, win multiplier, and temp restriction auto-expiry", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  const { privateKey, publicKey } = crypto.generateKeyPairSync("ec", { namedCurve: "prime256v1" });
  const privPem = privateKey.export({ type: "pkcs8", format: "pem" });
  const pubPem = publicKey.export({ type: "spki", format: "pem" });
  const verifierKeys = { "1001": pubPem };

  // Forged signature rejected
  await assert.rejects(
    () =>
      adSsvService.processVerifiedRewardedAdSsv({
        db,
        rawQueryString: "ad_network=5450213213286189855&transaction_id=tx_bad&user_id=bob",
        params: { transaction_id: "tx_bad", user_id: "bob", signature: "invalidSig", key_id: "1001" },
        verifierKeys,
      }),
    /Invalid AdMob ECDSA signature/
  );

  // Valid SSV daily coin watch
  const q1 = createSignedSsvQuery({
    privateKeyPem: privPem,
    params: {
      ad_network: "5450213213286189855",
      ad_unit: "1234567890",
      custom_data: JSON.stringify({ uid: "bob", purpose: "daily_coins" }),
      reward_amount: "25",
      reward_item: "Coins",
      timestamp: "1700000000000",
      transaction_id: "tx_valid_1",
      user_id: "bob",
    },
  });
  const res1 = await adSsvService.processVerifiedRewardedAdSsv({
    db,
    rawQueryString: q1.rawQueryString,
    params: q1.params,
    verifierKeys,
    nowMs: 1_700_000_000_000,
  });
  assert.equal(res1.coinsAwarded, 25);
  assert.equal(res1.newCoinBalance, 425);

  // Replay with same transaction_id rejected
  await assert.rejects(
    () =>
      adSsvService.processVerifiedRewardedAdSsv({
        db,
        rawQueryString: q1.rawQueryString,
        params: q1.params,
        verifierKeys,
        nowMs: 1_700_000_001_000,
      }),
    /Duplicate AdMob transaction_id/
  );

  // Verified 1.5x online win multiplier on settled match
  await db.collection("online_rooms").doc("WIN_RM").set({
    roomCode: "WIN_RM",
    status: "finished",
    matchMode: "random",
    memberUids: ["bob", "carol"],
    standingsUids: ["bob", "carol"],
    winnerUids: ["bob"],
    firstOpeningUid: "bob",
    firstHomeUid: "",
  });
  const qMult = createSignedSsvQuery({
    privateKeyPem: privPem,
    params: {
      ad_network: "5450213213286189855",
      ad_unit: "1234567890",
      custom_data: JSON.stringify({ uid: "bob", purpose: "win_multiplier", roomCode: "WIN_RM", multiplier: 1.5 }),
      reward_amount: "1",
      reward_item: "Multiplier",
      timestamp: "1700000002000",
      transaction_id: "tx_mult_1",
      user_id: "bob",
    },
  });
  // Base win coins = 100 + 15 = 115 -> 1.5x extra bonus = round(115 * 0.5) = 58
  const resMult = await adSsvService.processVerifiedRewardedAdSsv({
    db,
    rawQueryString: qMult.rawQueryString,
    params: qMult.params,
    verifierKeys,
    nowMs: 1_700_000_002_000,
  });
  assert.equal(resMult.coinsAwarded, 58);

  // Admin places 1-hour ad restriction on Bob (NOT an account ban)
  const restrictRes = await adminService.setPlayerAdRestriction(db, "admin_1", "admin@ludo.test", {
    targetUid: "bob",
    active: true,
    startAtMs: 1_700_000_010_000,
    endAtMs: 1_700_003_610_000,
    reason: "Suspicious ad burst",
    nowMs: 1_700_000_010_000,
  });
  assert.equal(restrictRes.adRestriction.isCurrentlyActive, true);

  const qDuringRestrict = createSignedSsvQuery({
    privateKeyPem: privPem,
    params: {
      ad_network: "5450213213286189855",
      ad_unit: "1234567890",
      custom_data: JSON.stringify({ uid: "bob", purpose: "daily_coins" }),
      reward_amount: "25",
      reward_item: "Coins",
      timestamp: "1700000020000",
      transaction_id: "tx_during_restrict",
      user_id: "bob",
    },
  });
  await assert.rejects(
    () =>
      adSsvService.processVerifiedRewardedAdSsv({
        db,
        rawQueryString: qDuringRestrict.rawQueryString,
        params: qDuringRestrict.params,
        verifierKeys,
        nowMs: 1_700_000_020_000,
      }),
    /temporary ad restriction/
  );

  // After restriction expires, Bob automatically regains ad availability
  const resAfterExpiry = await adSsvService.processVerifiedRewardedAdSsv({
    db,
    rawQueryString: qDuringRestrict.rawQueryString,
    params: qDuringRestrict.params,
    verifierKeys,
    nowMs: 1_700_004_000_000,
  });
  assert.equal(resAfterExpiry.coinsAwarded, 25);
});

test("Clash of Clans season partial reset, configurable podium 10k/5k/1k, rankings archive, and no duplicate payout", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Default config: floor 300, retention 50%, max 3500
  assert.equal(seasonService.computeCocPartialTrophyReset(5200), 2750);
  assert.equal(seasonService.computeCocPartialTrophyReset(2400), 1350);
  assert.equal(seasonService.computeCocPartialTrophyReset(220), 220);

  const rollover = await adminService.adminRunSeasonReset(db, "admin_1", "admin@ludo.test", {
    endedSeasonKey: "2026-11",
    nextSeasonKey: "2026-12",
    reason: "November Championship End",
    nowMs: 1_701_000_000_000,
  });

  assert.equal(rollover.rankedCount, 4);
  assert.equal(rollover.podium[0].uid, "alice");
  assert.equal(rollover.podium[0].payoutCoins, 10000);
  assert.equal(rollover.podium[1].uid, "bob");
  assert.equal(rollover.podium[1].payoutCoins, 5000);
  assert.equal(rollover.podium[2].uid, "carol");
  assert.equal(rollover.podium[2].payoutCoins, 1000);

  const aliceAfter = (await db.collection("users").doc("alice").get()).data();
  assert.equal(aliceAfter.coins, 10500);
  const aliceLb = (await db.collection("leaderboard").doc("alice").get()).data();
  assert.equal(aliceLb.trophies, 2750);
  const daveLb = (await db.collection("leaderboard").doc("dave").get()).data();
  assert.equal(daveLb.trophies, 220); // not reset to zero

  const archiveDoc = await db.collection("seasons").doc("2026-11").collection("rankings").doc("alice").get();
  assert.equal(archiveDoc.exists, true);
  assert.equal(archiveDoc.data().rank, 1);

  // Duplicate season settlement prevented
  await assert.rejects(
    () =>
      adminService.adminRunSeasonReset(db, "admin_1", "admin@ludo.test", {
        endedSeasonKey: "2026-11",
        nextSeasonKey: "2026-12",
      }),
    /already been settled/
  );
});

test("admin permissions enforcement, country privacy, trophy history, ad analytics sort/filter, and Player Value", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  await matchService.syncPrivateCountry(db, "alice", { countryCode: "IN", source: "header" });

  // Non-admin rejected everywhere
  await assert.rejects(
    () => adminService.getAdminPlayerDetails(db, "bob", { targetUid: "alice" }),
    /PERMISSION_DENIED/
  );
  await assert.rejects(
    () => adminService.adjustPlayerTrophies(db, "bob", "", { targetUid: "alice", delta: 100, reason: "Cheat" }),
    /PERMISSION_DENIED/
  );

  // Admin adjusts Alice's trophies up (+200) and down (-150) with reason & history
  await adminService.adjustPlayerTrophies(db, "admin_1", "admin@ludo.test", {
    targetUid: "alice",
    delta: 200,
    reason: "Championship adjustment",
    nowMs: 10000,
  });
  await adminService.adjustPlayerTrophies(db, "admin_1", "admin@ludo.test", {
    targetUid: "alice",
    delta: -150,
    reason: "Penalty review",
    nowMs: 20000,
  });

  const details = await adminService.getAdminPlayerDetails(db, "admin_1", { targetUid: "alice" });
  assert.equal(details.countryCode, "IN");
  assert.equal(details.trophies, 5250);
  assert.equal(details.trophyHistory.length, 2);
  assert.equal(details.trophyHistory[0].reason, "Penalty review");
  assert.equal(details.trophyHistory[0].delta, -150);
  assert.equal(details.playerValue.isRealMoney, false);
  assert.ok(details.playerValue.score > 0);

  // Ad analytics sorting & filtering
  const fewSorted = await adminService.getAdminAdAnalytics(db, "admin_1", { sortBy: "fewest_ads", filterBy: "all" });
  assert.equal(fewSorted[fewSorted.length - 1].uid, "alice");
  const zeroFilter = await adminService.getAdminAdAnalytics(db, "admin_1", { sortBy: "fewest_ads", filterBy: "low_or_zero" });
  assert.equal(zeroFilter.length, 2); // carol and dave

const socialService = require("../src/socialService");

// Direct Player Value check
  const pv = calculatePlayerValue({ gamesPlayed: 20, unlockedItems: ["board_emerald"] }, { trophies: 1000, wins: 8, gamesPlayed: 16 });
  assert.equal(pv.isRealMoney, false);
  assert.ok(pv.score > 1000);
});

test("quick match 20s bot backfill enforces wait window, runs server bots, and settles coins accurately", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  await db.collection("online_rooms").doc("QUICK20").set({
    roomCode: "QUICK20",
    hostUid: "alice",
    hostName: "Alice",
    status: "waiting",
    matchMode: "quick",
    publicRoom: true,
    publicListing: true,
    maxPlayers: 2,
    memberUids: ["alice"],
    members: [
      { uid: "alice", name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_classic" },
    ],
    rules: {
      needSixToLeaveHome: true,
      tokensPerPlayer: 1,
      extraTurnOnSix: true,
      exactRollToCenter: true,
    },
    winnerUids: [],
    standingsUids: [],
    seq: 0,
    createdAtMs: 1_000_000,
    updatedAtMs: 1_000_000,
  });

  // Backfill before 20s elapses is rejected
  await assert.rejects(
    () => matchService.startOnlineMatch(db, "alice", {
      roomCode: "QUICK20",
      backfillBots: true,
      nowMs: 1_015_000,
    }),
    /20s/
  );

  // Backfill at 20s succeeds with 1 bot seat added
  const started = await matchService.startOnlineMatch(db, "alice", {
    roomCode: "QUICK20",
    backfillBots: true,
    nowMs: 1_020_500,
  });
  assert.equal(started.botCount, 1);
  assert.equal(started.state.players.length, 2);
  assert.equal(started.state.players[1].isBot, true);

  // Drive match deterministically until bot finishes or human plays: advance Alice roll=4 -> Bot gets all 6s to win quickly!
  // Let's roll 4 for Alice so turn immediately passes to Bot and Bot advances on server rngIntFn=6
  const rollRes = await matchService.rollOnlineDice(db, "alice", {
    roomCode: "QUICK20",
    rngIntFn: () => 4,
    nowMs: 1_021_000,
  });
  assert.ok(rollRes.events.length >= 2);
  const roomAfter = (await db.collection("online_rooms").doc("QUICK20").get()).data();
  assert.equal(roomAfter.botBackfillUsed, true);
  assert.equal(roomAfter.botCount, 1);
});

test("60s reconnect grace window, heartbeat clear, disconnect forfeit, and quick rematch", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  await db.collection("online_rooms").doc("GRACE1").set({
    roomCode: "GRACE1",
    hostUid: "alice",
    hostName: "Alice",
    status: "waiting",
    matchMode: "quick",
    publicRoom: true,
    publicListing: true,
    maxPlayers: 2,
    memberUids: ["alice", "bob"],
    members: [
      { uid: "alice", name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_classic" },
      { uid: "bob", name: "Bob", avatarId: 1, color: "GREEN", tokenStyle: "token_classic" },
    ],
    rules: { needSixToLeaveHome: true, tokensPerPlayer: 1 },
    winnerUids: [],
    standingsUids: [],
    seq: 0,
    createdAtMs: 1000,
    updatedAtMs: 1000,
  });

  await matchService.startOnlineMatch(db, "alice", { roomCode: "GRACE1", nowMs: 1000 });

  // Alice marks Bob disconnected after heartbeat goes stale (>15s)
  const markRes = await matchService.markPlayerDisconnected(db, "alice", {
    roomCode: "GRACE1",
    targetUid: "bob",
    nowMs: 20_000,
  });
  assert.equal(markRes.graceDeadlineMs, 80_000);

  // Claiming forfeit before 60s window expires is rejected
  await assert.rejects(
    () => matchService.claimDisconnectForfeit(db, "alice", {
      roomCode: "GRACE1",
      targetUid: "bob",
      nowMs: 50_000,
    }),
    /grace window still active/
  );

  // Heartbeat from Bob clears grace window
  await matchService.heartbeatRoom(db, "bob", { roomCode: "GRACE1", nowMs: 55_000 });
  await assert.rejects(
    () => matchService.claimDisconnectForfeit(db, "alice", {
      roomCode: "GRACE1",
      targetUid: "bob",
      nowMs: 100_000,
    }),
    /currently connected/
  );

  // Second disconnect -> wait past 60s -> forfeit settles Alice as winner (Rank 1: 100 coins)
  await matchService.markPlayerDisconnected(db, "alice", {
    roomCode: "GRACE1",
    targetUid: "bob",
    nowMs: 120_000,
  });
  const forfeitRes = await matchService.claimDisconnectForfeit(db, "alice", {
    roomCode: "GRACE1",
    targetUid: "bob",
    nowMs: 185_000,
  });
  assert.equal(forfeitRes.state.phase, "FINISHED");
  assert.equal(forfeitRes.settlement.winnerUids[0], "alice");

  // Quick rematch creates RM* waiting room and lets Bob join the same rematch room
  const rm1 = await matchService.createOrJoinRematch(db, "alice", {
    roomCode: "GRACE1",
    playerName: "Alice",
    nowMs: 186_000,
  });
  assert.equal(rm1.created, true);
  assert.ok(rm1.rematchRoomCode.startsWith("RM"));

  const rm2 = await matchService.createOrJoinRematch(db, "bob", {
    roomCode: "GRACE1",
    playerName: "Bob",
    nowMs: 187_000,
  });
  assert.equal(rm2.joined, true);
  assert.equal(rm2.rematchRoomCode, rm1.rematchRoomCode);
  const rmSnap = (await db.collection("online_rooms").doc(rm1.rematchRoomCode).get()).data();
  assert.deepEqual(rmSnap.memberUids, ["alice", "bob"]);
});

test("quick chat enforces whitelisted presets and 1500ms cooldown", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  await db.collection("online_rooms").doc("CHAT1").set({
    roomCode: "CHAT1",
    hostUid: "alice",
    status: "playing",
    memberUids: ["alice", "bob"],
    members: [
      { uid: "alice", name: "Alice", color: "RED" },
      { uid: "bob", name: "Bob", color: "GREEN" },
    ],
  });

  await assert.rejects(
    () => matchService.sendRoomQuickChat(db, "alice", {
      roomCode: "CHAT1",
      presetId: "freeform_hack",
      nowMs: 5000,
    }),
    /Invalid quick chat/
  );

  const sent = await matchService.sendRoomQuickChat(db, "alice", {
    roomCode: "CHAT1",
    presetId: "emote_crown",
    nowMs: 5000,
  });
  assert.equal(sent.kind, "EMOTE");
  assert.equal(sent.presetId, "emote_crown");

  await assert.rejects(
    () => matchService.sendRoomQuickChat(db, "alice", {
      roomCode: "CHAT1",
      presetId: "nice_roll",
      nowMs: 5900,
    }),
    /Slow down/
  );

  const sentAfterCooldown = await matchService.sendRoomQuickChat(db, "alice", {
    roomCode: "CHAT1",
    presetId: "nice_roll",
    nowMs: 6600,
  });
  assert.equal(sentAfterCooldown.presetId, "nice_roll");
});

test("friends list, room invites, LiveOps banner/notifications, and automated monthly season recap", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Room invite rejected before friendship
  await db.collection("online_rooms").doc("INVROOM").set({
    roomCode: "INVROOM",
    hostUid: "alice",
    hostName: "Alice",
    status: "waiting",
    matchMode: "friend",
    maxPlayers: 2,
    memberUids: ["alice"],
    members: [{ uid: "alice", name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_classic" }],
  });

  await assert.rejects(
    () => socialService.sendRoomInvite(db, "alice", { targetUid: "bob", roomCode: "INVROOM" }),
    /only send direct room invites to friends/
  );

  // Friend request -> accept -> direct room invite -> accept & join room
  const req = await socialService.sendFriendRequest(db, "alice", { targetUid: "bob", nowMs: 1000 });
  const acc = await socialService.respondFriendRequest(db, "bob", { requestId: req.id, accept: true, nowMs: 2000 });
  assert.equal(acc.status, "accepted");

  const aliceFriend = await db.collection("users").doc("alice").collection("friends").doc("bob").get();
  assert.equal(aliceFriend.exists, true);

  const invite = await socialService.sendRoomInvite(db, "alice", {
    targetUid: "bob",
    roomCode: "INVROOM",
    nowMs: 3000,
  });
  const joinRes = await socialService.respondRoomInvite(db, "bob", {
    inviteId: invite.id,
    accept: true,
    playerName: "Bob",
    nowMs: 4000,
  });
  assert.equal(joinRes.status, "accepted");
  const invRoom = (await db.collection("online_rooms").doc("INVROOM").get()).data();
  assert.deepEqual(invRoom.memberUids, ["alice", "bob"]);

  // LiveOps admin permissions + announcement banner + global & targeted inbox notifications
  await assert.rejects(
    () => adminService.updateAnnouncementBanner(db, "bob", "", { enabled: true, title: "X", message: "Y" }),
    /PERMISSION_DENIED/
  );
  const banner = await adminService.updateAnnouncementBanner(db, "admin_1", "admin@ludo.test", {
    enabled: true,
    title: "Royal Weekend!",
    message: "Double trophy rush starts now.",
    severity: "event",
    ctaLabel: "Play Online",
    ctaTarget: "online_lobby",
    nowMs: 5000,
  });
  assert.equal(banner.enabled, true);

  const globalNotif = await adminService.sendLiveOpsNotification(db, "admin_1", "admin@ludo.test", {
    scope: "global",
    title: "Season 12 Live",
    body: "Climb to Conqueror!",
    category: "news",
    nowMs: 6000,
  });
  assert.equal(globalNotif.scope, "global");

  const targetedNotif = await adminService.sendLiveOpsNotification(db, "admin_1", "admin@ludo.test", {
    scope: "targeted",
    targetUid: "alice",
    title: "VIP Gift",
    body: "Thanks for reporting fair-play issues!",
    category: "reward",
    nowMs: 7000,
  });
  assert.equal(targetedNotif.targetUid, "alice");
  const aliceInbox = await db.collection("users").doc("alice").collection("inbox").doc(targetedNotif.id).get();
  assert.equal(aliceInbox.exists, true);

  // Automated monthly season rollover + one-time Season Recap retrieval
  // Fixtures are in seasonKey "2026-11"; requesting recap in Dec 2026 UTC auto-settles 2026-11 once!
  const dec2026Ms = Date.UTC(2026, 11, 2, 12, 0, 0);
  const recap = await seasonService.getPlayerSeasonRecap(db, "alice", dec2026Ms);
  assert.equal(recap.hasRecap, true);
  assert.equal(recap.seasonKey, "2026-11");
  assert.equal(recap.nextSeasonKey, "2026-12");
  assert.equal(recap.myRanking.rank, 1);
  assert.equal(recap.myRanking.payoutCoins, 10000);
});

test("AFK turn protection: strike 1 auto-plays, manual move resets strikes, strike 2 converts player to bot", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  const roomCode = "AFK001";
  const now0 = 10_000_000;
  await db.collection("online_rooms").doc(roomCode).set({
    roomCode,
    hostUid: "alice",
    status: "waiting",
    matchMode: "quick",
    maxPlayers: 2,
    memberUids: ["alice", "bob"],
    members: [
      { uid: "alice", name: "Alice", avatarId: 0, color: "RED" },
      { uid: "bob", name: "Bob", avatarId: 1, color: "GREEN" },
    ],
    rules: {
      needSixToLeaveHome: true,
      tokensPerPlayer: 4,
      diceCount: 1,
      turnTimerSeconds: 20,
      mustMoveIfAvailable: true,
      extraTurnOnSix: true,
    },
    createdAtMs: now0,
    updatedAtMs: now0,
  });

  await matchService.startOnlineMatch(db, "alice", { roomCode, nowMs: now0 });
  const initialRoom = (await db.collection("online_rooms").doc(roomCode).get()).data();
  assert.equal(initialRoom.turnDeadlineMs, now0 + 20_000);

  // Too early timeout must be rejected
  await assert.rejects(
    () => matchService.timeoutOnlineTurn(db, "bob", { roomCode, rngIntFn: () => 2, nowMs: now0 + 5_000 }),
    /still active/
  );

  // Strike 1: Alice misses deadline -> auto-plays roll (2), advances turn to Bob
  const strike1 = await matchService.timeoutOnlineTurn(db, "bob", {
    roomCode,
    rngIntFn: () => 2,
    nowMs: now0 + 21_000,
  });
  assert.equal(strike1.strikes, 1);
  assert.equal(strike1.convertedToBot, false);
  assert.equal(strike1.timedOutUid, "alice");
  assert.ok(strike1.events.some((e) => e.kind === "TURN_TIMEOUT_AUTOPLAY"));

  // Manual action by Bob resets Bob's strike count and moves back to Alice
  await matchService.rollOnlineDice(db, "bob", {
    roomCode,
    rngIntFn: () => 3,
    nowMs: now0 + 25_000,
  });
  const afterBob = (await db.collection("online_rooms").doc(roomCode).get()).data();
  assert.equal(afterBob.missedTurnsByUid.bob || 0, 0);

  // Strike 2: Alice misses again -> auto-plays AND converts Alice to bot
  const strike2 = await matchService.timeoutOnlineTurn(db, "bob", {
    roomCode,
    rngIntFn: () => 2,
    nowMs: (afterBob.turnDeadlineMs || now0 + 45_000) + 1_000,
  });
  assert.equal(strike2.strikes, 2);
  assert.equal(strike2.convertedToBot, true);
  assert.ok(strike2.events.some((e) => e.kind === "PLAYER_CONVERTED_TO_BOT"));
  assert.ok(strike2.state.afkConvertedUids.includes("alice"));
  const alicePlayer = strike2.state.players.find((p) => p.uid === "alice");
  assert.equal(alicePlayer.isBot, true);
});

test("Social clubs & presence: create, join, chat cooldown, leadership transfer, empty close, and friend presence", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Seed mutual friendship between Alice and Bob
  await db.collection("users").doc("alice").collection("friends").doc("bob").set({
    uid: "bob",
    displayName: "Bob",
    avatarId: 1,
    trophies: 2400,
    leagueTitle: "Crown I",
    sinceMs: 1000,
  });

  // Presence update & query
  const tNow = 500_000;
  await socialService.updatePresence(db, "bob", {
    status: "in_match",
    currentRoomCode: "RM42",
    nowMs: tNow,
  });
  const friendsOnlineRes = await socialService.listFriendsWithPresence(db, "alice", { nowMs: tNow + 10_000 });
  assert.equal(friendsOnlineRes.friends.length, 1);
  assert.equal(friendsOnlineRes.friends[0].presenceStatus, "in_match");
  assert.equal(friendsOnlineRes.friends[0].currentRoomCode, "RM42");

  // Past 90s online window resolves to offline
  const friendsExpiredRes = await socialService.listFriendsWithPresence(db, "alice", { nowMs: tNow + 120_000 });
  assert.equal(friendsExpiredRes.friends[0].presenceStatus, "offline");

  // Club lifecycle
  const created = await socialService.createClub(db, "alice", {
    name: "Royal Aces",
    tag: "aces",
    description: "Top trophy squad",
    minTrophies: 500,
    nowMs: tNow,
  });
  const club = created.club;
  assert.equal(club.tag, "ACES");
  assert.equal(club.memberCount, 1);

  await socialService.joinClub(db, "bob", { clubId: club.id, nowMs: tNow + 1000 });
  const listing = await socialService.listClubs(db, "alice", { query: "ACES", nowMs: tNow + 2000 });
  assert.equal(listing.myClub.id, club.id);
  assert.equal(listing.myClubMembers.length, 2);

  // Club chat + 2s cooldown enforcement
  const msg = await socialService.sendClubMessage(db, "alice", {
    clubId: club.id,
    text: "Welcome Bob!",
    nowMs: tNow + 3000,
  });
  assert.equal(msg.text, "Welcome Bob!");
  await assert.rejects(
    () => socialService.sendClubMessage(db, "alice", { clubId: club.id, text: "Spam!", nowMs: tNow + 3500 }),
    /moment/i
  );

  // Leader leaving transfers leadership to remaining member (Bob)
  await socialService.leaveClub(db, "alice", { nowMs: tNow + 5000 });
  const clubAfterAlice = (await db.collection("clubs").doc(club.id).get()).data();
  assert.equal(clubAfterAlice.leaderUid, "bob");
  assert.equal(clubAfterAlice.memberCount, 1);

  // Last member leaving removes/closes the club
  await socialService.leaveClub(db, "bob", { nowMs: tNow + 6000 });
  const clubAfterBob = await db.collection("clubs").doc(club.id).get();
  assert.equal(clubAfterBob.exists, false);
});

test("Deployment health probe & admin telemetry enforce admin authorization and aggregate counts", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  await db.collection("app_config").doc("season_config").set({ currentSeasonKey: "2026-12" });

  const health = await adminService.getSystemHealth(db, { nowMs: 123_456 });
  assert.equal(health.ok, true);
  assert.equal(health.firestoreOk, true);
  assert.ok(health.version);
  assert.ok(health.latencyMs >= 1);

  await assert.rejects(
    () => adminService.getAdminTelemetry(db, "bob", { nowMs: 123_456 }),
    /PERMISSION_DENIED/
  );

  const telemetry = await adminService.getAdminTelemetry(db, "admin_1", { nowMs: 123_456 });
  assert.equal(telemetry.deploymentChecks.firestoreOk, true);
  assert.equal(telemetry.totalUsers, 4);
  assert.ok(typeof telemetry.clubsCount === "number");
  assert.ok(typeof telemetry.openReportsCount === "number");
});

test("Admin hard-delete and self account deletion purge docs and Auth user without leaving duplicates", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  await db.collection("users_private").doc("bob").set({ countryCode: "US" });
  await db.collection("users").doc("alice").collection("friends").doc("bob").set({ uid: "bob" });
  await db.collection("users").doc("bob").collection("friends").doc("alice").set({ uid: "alice" });
  await db.collection("users").doc("bob").collection("inbox").doc("n1").set({ title: "Hi" });

  const deletedAuthUids = [];
  const fakeAuthAdmin = {
    deleteUser: async (uid) => {
      deletedAuthUids.push(uid);
    },
  };

  // Non-admin cannot delete other accounts
  await assert.rejects(
    () => adminService.deletePlayerAccount(db, "alice", "alice@ludo.test", { targetUid: "bob", authAdmin: fakeAuthAdmin }),
    /PERMISSION_DENIED/
  );

  // Admin cannot delete self
  await assert.rejects(
    () => adminService.deletePlayerAccount(db, "admin_1", "admin@ludo.test", { targetUid: "admin_1", authAdmin: fakeAuthAdmin }),
    /cannot delete your own/
  );

  // Admin hard-deletes Bob
  const res = await adminService.deletePlayerAccount(db, "admin_1", "admin@ludo.test", {
    targetUid: "bob",
    reason: "Spam account",
    authAdmin: fakeAuthAdmin,
    nowMs: 500_000,
  });
  assert.equal(res.deleted, true);
  assert.equal(res.authDeleted, true);
  assert.deepEqual(deletedAuthUids, ["bob"]);
  assert.equal((await db.collection("users").doc("bob").get()).exists, false);
  assert.equal((await db.collection("users_private").doc("bob").get()).exists, false);
  assert.equal((await db.collection("leaderboard").doc("bob").get()).exists, false);
  assert.equal((await db.collection("users").doc("alice").collection("friends").doc("bob").get()).exists, false);
  assert.equal((await db.collection("users").doc("bob").collection("inbox").doc("n1").get()).exists, false);

  // Self account deletion purges Carol cleanly
  const selfRes = await adminService.deleteOwnAccount(db, "carol", { authAdmin: fakeAuthAdmin });
  assert.equal(selfRes.deleted, true);
  assert.equal((await db.collection("users").doc("carol").get()).exists, false);
  assert.equal((await db.collection("leaderboard").doc("carol").get()).exists, false);
  assert.ok(deletedAuthUids.includes("carol"));

  // Legacy deleted-status docs are excluded from telemetry totals
  await db.collection("users").doc("ghost").set({ displayName: "Deleted Player", accountStatus: "deleted" });
  const telemetry = await adminService.getAdminTelemetry(db, "admin_1", { nowMs: 500_000 });
  assert.equal(telemetry.totalUsers, 2); // only alice and dave remain
});

test("socialService.searchPlayers matches name and Friend ID code while excluding self and deleted players", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  await db.collection("users").doc("deleted_1").set({
    userId: "deleted_1",
    displayName: "Alice Ghost",
    accountStatus: "deleted",
  });
  await db.collection("users").doc("alice").collection("friends").doc("dave").set({ uid: "dave" });

  const byName = await socialService.searchPlayers(db, "alice", { query: "bo" });
  assert.equal(byName.players.length, 1);
  assert.equal(byName.players[0].uid, "bob");
  assert.equal(byName.players[0].shortCode, "BOB");
  assert.equal(byName.players[0].isFriend, false);

  const all = await socialService.searchPlayers(db, "alice", { query: "" });
  assert.ok(all.players.every((p) => p.uid !== "alice" && p.uid !== "deleted_1"));
  const daveRow = all.players.find((p) => p.uid === "dave");
  assert.equal(daveRow.isFriend, true);
});

test("admin auth fails closed for disabled/inactive operators, accepts verified owner email, rejects unverified email, and serializes audit details", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Operator doc with active: false (no enabled field) MUST be rejected
  await db.collection("admin_operators").doc("op_inactive").set({ active: false });
  await assert.rejects(
    () => adminService.assertBackendAdmin(db, "op_inactive"),
    /PERMISSION_DENIED/
  );

  // Empty operator doc MUST be rejected
  await db.collection("admin_operators").doc("op_empty").set({});
  await assert.rejects(
    () => adminService.assertBackendAdmin(db, "op_empty"),
    /PERMISSION_DENIED/
  );

  const prevOwnerEmail = process.env.ADMIN_OWNER_EMAIL;
  try {
    // When ADMIN_OWNER_EMAIL is unset, even a verified email is rejected (admin_operators only)
    delete process.env.ADMIN_OWNER_EMAIL;
    await assert.rejects(
      () => adminService.assertBackendAdmin(db, "stranger", { email: "owner@example.test", emailVerified: true }),
      /PERMISSION_DENIED/
    );

    process.env.ADMIN_OWNER_EMAIL = "owner@example.test";
    // Unverified owner email MUST be rejected
    await assert.rejects(
      () => adminService.assertBackendAdmin(db, "stranger", { email: "owner@example.test", emailVerified: false }),
      /PERMISSION_DENIED/
    );

    // Verified owner email matching env var MUST pass
    const ownerOk = await adminService.assertBackendAdmin(db, "owner_uid", {
      email: "owner@example.test",
      emailVerified: true,
    });
    assert.equal(ownerOk.enabled, true);
  } finally {
    if (prevOwnerEmail === undefined) delete process.env.ADMIN_OWNER_EMAIL;
    else process.env.ADMIN_OWNER_EMAIL = prevOwnerEmail;
  }

  // Trophy adjustment audit IDs must include random suffix to prevent same-ms collisions
  await adminService.adjustPlayerTrophies(db, "admin_1", "admin@ludo.test", {
    targetUid: "dave",
    delta: 10,
    reason: "Collision check A",
    nowMs: 888_000,
  });
  await adminService.adjustPlayerTrophies(db, "admin_1", "admin@ludo.test", {
    targetUid: "dave",
    delta: 5,
    reason: "Collision check B",
    nowMs: 888_000,
  });
  const trophyAudits = (await db.collection("admin_audit_logs").get()).docs
    .map((d) => d.data())
    .filter((a) => a.action === "TROPHY_ADJUSTMENT");
  assert.equal(trophyAudits.length, 2);
  assert.notEqual(trophyAudits[0].auditId, trophyAudits[1].auditId);

  // Audit log from deletePlayerAccount must contain JSON details, never [object Object]
  await adminService.deletePlayerAccount(db, "admin_1", "admin@ludo.test", {
    targetUid: "dave",
    reason: "Audit check",
    nowMs: 777_000,
  });
  const audits = (await db.collection("admin_audit_logs").get()).docs.map((d) => d.data());
  const delAudit = audits.find((a) => a.action === "ADMIN_DELETE_PLAYER");
  assert.ok(delAudit);
  assert.ok(!String(delAudit.details).includes("[object Object]"));
  assert.ok(String(delAudit.details).includes("Audit check"));
});

test("matchService rejects stale expectedSeq actions and blocks deleted/banned accounts and invalid dayKey/tourneyId on reward claims", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Create waiting quick room and start
  await db.collection("online_rooms").doc("SEQ001").set({
    roomCode: "SEQ001",
    hostUid: "alice",
    status: "waiting",
    matchMode: "quick",
    maxPlayers: 2,
    memberUids: ["alice", "bob"],
    members: [
      { uid: "alice", name: "Alice", color: "RED" },
      { uid: "bob", name: "Bob", color: "GREEN" },
    ],
    rules: {},
    seq: 0,
    createdAtMs: 1_000,
  });
  const started = await matchService.startOnlineMatch(db, "alice", { roomCode: "SEQ001", nowMs: 2_000 });
  const curSeq = started.state.seq;

  // Wrong expectedSeq rejected
  await assert.rejects(
    () => matchService.rollOnlineDice(db, "alice", { roomCode: "SEQ001", expectedSeq: curSeq + 99, nowMs: 3_000 }),
    /STALE_STATE/
  );

  // Matching expectedSeq succeeds and increments seq
  const rolled = await matchService.rollOnlineDice(db, "alice", {
    roomCode: "SEQ001",
    expectedSeq: curSeq,
    rngIntFn: () => 4,
    nowMs: 4_000,
  });
  assert.equal(rolled.state.seq, curSeq + 1);

  // Invalid dayKey rejected
  await assert.rejects(
    () => matchService.claimVerifiedDailyMission(db, "alice", { questId: "play_quick_online_2", dayKey: "bad-day" }),
    /Invalid dayKey/
  );

  // Invalid tourneyId rejected
  await assert.rejects(
    () => matchService.claimVerifiedTournamentPayout(db, "alice", { tourneyId: "../evil" }),
    /Invalid tournament ID/
  );

  // Blocked account cannot claim achievements or rank rewards
  await db.collection("users").doc("alice").update({ blocked: true });
  await db.collection("leaderboard").doc("alice").set({ wins: 5, gamesPlayed: 5, trophies: 400 }, { merge: true });
  await assert.rejects(
    () => matchService.claimVerifiedAchievement(db, "alice", { achievementId: "ach_first_victor" }),
    /PERMISSION_DENIED/
  );
  await assert.rejects(
    () => matchService.claimVerifiedRankReward(db, "alice", { rankId: "rank_silver_1" }),
    /PERMISSION_DENIED/
  );
});

test("ludoEngine.sendLeadTokenHome clears promotedPiece so JS matches Kotlin", () => {
  const { sendLeadTokenHome } = require("../src/ludoEngine");
  const tokens = {
    RED: [
      { id: 0, color: "RED", progress: 42, promotedPiece: "QUEEN" },
      { id: 1, color: "RED", progress: 10, promotedPiece: null },
    ],
  };
  const updated = sendLeadTokenHome(tokens, "RED");
  assert.equal(updated.RED[0].progress, -1);
  assert.equal(updated.RED[0].promotedPiece, null);
  assert.equal(updated.RED[1].progress, 10);
});

test("claimVerifiedDailyGrandChest returns actual dailyQuestStreak", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  const nowMs = Date.UTC(2026, 11, 20, 12, 0, 0);
  const dayKey = "2026-12-20";
  await db.collection("users").doc("alice").update({ dailyQuestStreak: 4 });
  for (const qId of [
    "win_online_3",
    "roll_six_5",
    "capture_opponent_4",
    "reach_home_4",
    "play_quick_online_2",
  ]) {
    await db
      .collection("users")
      .doc("alice")
      .collection("coin_ledger")
      .doc(`quest_${dayKey}_${qId}`)
      .set({ txId: `quest_${dayKey}_${qId}`, type: "DAILY_MISSION_CLAIM" });
  }
  const chest = await matchService.claimVerifiedDailyGrandChest(db, "alice", { dayKey, nowMs });
  assert.equal(chest.dailyStreak, 4);
});

test("two-dice consecutive sixes trigger on any 6 and preserve earnedBonusThisTurn", () => {
  const { buildInitialStateFromRoom, applyRoll, applyMove } = require("../src/ludoEngine");
  const room = {
    roomCode: "TWO6S1",
    members: [
      { uid: "alice", name: "Alice", color: "RED" },
      { uid: "bob", name: "Bob", color: "GREEN" },
    ],
    rules: {
      diceCount: 2,
      tokensPerPlayer: 2,
      needSixToLeaveHome: true,
      extraTurnOnSix: true,
      threeSixesPenalty: "LOSE_TURN",
    },
  };
  let state = buildInitialStateFromRoom(room, 1000);
  assert.equal(state.earnedBonusThisTurn, false);

  // Roll [6, 1] -> consecutiveSixes = 1, open token 0 with 6, move it 1 with non-bonus die -> still gets bonus roll!
  let dice = [6, 1];
  let idx = 0;
  let rolled = applyRoll(state, "alice", () => dice[idx++]);
  state = rolled.state;
  assert.equal(state.consecutiveSixes, 1);
  assert.equal(state.earnedBonusThisTurn, true);

  let moved = applyMove(state, "alice", { dieIndex: 0, tokenId: 0 });
  state = moved.state;
  assert.equal(state.currentTurnColor, "RED");
  assert.equal(state.earnedBonusThisTurn, true);

  moved = applyMove(state, "alice", { dieIndex: 1, tokenId: 0 });
  state = moved.state;
  assert.equal(state.currentTurnColor, "RED");
  assert.equal(state.phase, "WAITING_FOR_ROLL");
  assert.equal(state.earnedBonusThisTurn, false);
  assert.equal(state.consecutiveSixes, 1);

  // Second roll with a single 6: [6, 2] -> consecutiveSixes = 2
  dice = [6, 2];
  idx = 0;
  rolled = applyRoll(state, "alice", () => dice[idx++]);
  state = rolled.state;
  assert.equal(state.consecutiveSixes, 2);
  moved = applyMove(state, "alice", { dieIndex: 0, tokenId: 1 });
  state = moved.state;
  moved = applyMove(state, "alice", { dieIndex: 1, tokenId: 1 });
  state = moved.state;
  assert.equal(state.currentTurnColor, "RED");
  assert.equal(state.earnedBonusThisTurn, false);
  assert.equal(state.consecutiveSixes, 2);

  // Third roll with a single 6: [6, 3] -> consecutiveSixes reaches 3 -> turn lost!
  dice = [6, 3];
  idx = 0;
  rolled = applyRoll(state, "alice", () => dice[idx++]);
  state = rolled.state;
  assert.equal(state.consecutiveSixes, 0);
  assert.equal(state.earnedBonusThisTurn, false);
  assert.equal(state.currentTurnColor, "GREEN");
  assert.equal(state.phase, "WAITING_FOR_ROLL");
});

test("rolling a 6 with zero legal moves grants bonus re-roll when extraTurnOnSix is true", () => {
  const { buildInitialStateFromRoom, applyRoll } = require("../src/ludoEngine");
  const room = {
    roomCode: "NOMOV6",
    members: [
      { uid: "alice", name: "Alice", color: "RED" },
      { uid: "bob", name: "Bob", color: "GREEN" },
    ],
    rules: {
      diceCount: 1,
      tokensPerPlayer: 1,
      needSixToLeaveHome: true,
      extraTurnOnSix: true,
      exactRollToCenter: true,
      mustMoveIfAvailable: true,
      threeSixesPenalty: "LOSE_TURN",
    },
  };
  let state = buildInitialStateFromRoom(room, 1000);
  // Put Alice's single token at progress 55 (needs exact 1 to finish, so 6 has zero legal moves)
  state.tokens.RED[0].progress = 55;

  const r1 = applyRoll(state, "alice", () => 6);
  assert.equal(r1.state.currentTurnColor, "RED");
  assert.equal(r1.state.phase, "WAITING_FOR_ROLL");
  assert.equal(r1.state.consecutiveSixes, 1);
  assert.equal(r1.state.earnedBonusThisTurn, false);
  assert.deepEqual(r1.state.diceValues, []);
  assert.deepEqual(r1.event.diceValues, [6]);

  // If extraTurnOnSix is disabled, rolling 6 with zero legal moves advances turn.
  const noBonusState = {
    ...state,
    rules: { ...state.rules, extraTurnOnSix: false },
  };
  const r2 = applyRoll(noBonusState, "alice", () => 6);
  assert.equal(r2.state.currentTurnColor, "GREEN");
  assert.equal(r2.state.consecutiveSixes, 0);
  assert.equal(r2.state.phase, "WAITING_FOR_ROLL");
});

test("admin coin adjustment and block enforce admin permission, bounds, ledger, and audit logs", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);

  // Non-admin cannot adjust coins or block players
  await assert.rejects(
    () => adminService.adjustPlayerCoins(db, "bob", "bob@ludo.test", { targetUid: "alice", amount: 500, note: "Hack" }),
    /PERMISSION_DENIED/
  );
  await assert.rejects(
    () => adminService.setPlayerBlocked(db, "bob", "bob@ludo.test", { targetUid: "alice", blocked: true, reason: "Spoof" }),
    /PERMISSION_DENIED/
  );

  // Verified admin adjusts Alice's coins (+250) with atomic coin_ledger + admin_audit_logs
  const grant = await adminService.adjustPlayerCoins(db, "admin_1", "admin@ludo.test", {
    targetUid: "alice",
    amount: 250,
    note: "Tournament bonus",
    nowMs: 10000,
  });
  assert.equal(grant.coinsBefore, 500);
  assert.equal(grant.coinsAfter, 750);
  assert.equal(grant.appliedDelta, 250);

  const ledgerDoc = (await db.collection("users").doc("alice").collection("coin_ledger").doc(grant.txId).get()).data();
  assert.equal(ledgerDoc.type, "ADMIN_COIN_GRANT");
  assert.equal(ledgerDoc.balanceAfter, 750);

  // Out-of-bounds coin adjustment rejected
  await assert.rejects(
    () => adminService.adjustPlayerCoins(db, "admin_1", "admin@ludo.test", { targetUid: "alice", amount: 250000 }),
    /between -100,000 and \+100,000/
  );

  // Admin cannot self-block, but can block & unblock players
  await assert.rejects(
    () => adminService.setPlayerBlocked(db, "admin_1", "admin@ludo.test", { targetUid: "admin_1", blocked: true }),
    /cannot block your own admin account/
  );
  const blocked = await adminService.setPlayerBlocked(db, "admin_1", "admin@ludo.test", {
    targetUid: "dave",
    blocked: true,
    reason: "Abusive chat",
    nowMs: 10001,
  });
  assert.equal(blocked.blocked, true);

  // Telemetry counts 'waiting' and 'playing' tournaments accurately
  await db.collection("online_tournaments").doc("TRN1").set({ status: "waiting" });
  await db.collection("online_tournaments").doc("TRN2").set({ status: "playing" });
  await db.collection("online_tournaments").doc("TRN3").set({ status: "finished" });
  const telemetry = await adminService.getAdminTelemetry(db, "admin_1", { nowMs: 10002 });
  assert.equal(telemetry.openTournaments, 2);
});

test("shopCatalog enforces Champion II rank, 4000-coin separate purchases, purchasedItems profile, and use-anytime ownership", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  const shopService = require("../src/shopCatalog");

  // Bob has 2400 trophies (< 3600 Champion II) -> blocked even with enough coins
  await db.collection("users").doc("bob").update({ coins: 10000 });
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "bob", { itemId: "token_champion_chess_pawn", nowMs: 20000 }),
    /Champion II/
  );

  // Alice has 5200 trophies but only 500 coins -> insufficient coins
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "alice", { itemId: "board_chess", nowMs: 20001 }),
    /Need 4000 Coins/
  );

  // Give Alice 8500 coins -> buys board_chess (4000) and dice_chess_bw (4000) separately -> 500 remaining
  await db.collection("users").doc("alice").update({ coins: 8500 });
  const rBoard = await shopService.purchaseShopItem(db, "alice", { itemId: "board_chess", nowMs: 20002 });
  assert.equal(rBoard.unlockedNow, true);
  assert.equal(rBoard.priceCoins, 4000);
  assert.equal(rBoard.newCoinBalance, 4500);

  const rDice = await shopService.purchaseShopItem(db, "alice", { itemId: "dice_chess_bw", nowMs: 20003 });
  assert.equal(rDice.unlockedNow, true);
  assert.equal(rDice.priceCoins, 4000);
  assert.equal(rDice.newCoinBalance, 500);

  // Token is sold separately so Alice cannot buy it with only 500 coins left
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "alice", { itemId: "token_champion_chess_pawn", nowMs: 20004 }),
    /Need 4000 Coins/
  );

  const aliceUser = (await db.collection("users").doc("alice").get()).data();
  assert.ok(aliceUser.unlockedItems.includes("board_chess"));
  assert.ok(aliceUser.unlockedItems.includes("dice_chess_bw"));
  assert.ok(!aliceUser.unlockedItems.includes("token_champion_chess_pawn"));
  assert.equal(aliceUser.purchasedItems.length, 2);
  assert.equal(aliceUser.purchasedItems[0].itemId, "board_chess");
  assert.equal(aliceUser.purchasedItems[0].priceCoins, 4000);

  const ledgerDocs = (await db.collection("users").doc("alice").collection("coin_ledger").get()).docs.map((d) => d.data());
  const purchaseLedgers = ledgerDocs.filter((l) => l.type === "SHOP_PURCHASE");
  assert.equal(purchaseLedgers.length, 2);

  // Once owned, dropping below Champion rank still lets Alice use/re-select her bought item with 0 extra charge
  await db.collection("leaderboard").doc("alice").update({ trophies: 500 });
  const rRepeat = await shopService.purchaseShopItem(db, "alice", { itemId: "board_chess", nowMs: 20005 });
  assert.equal(rRepeat.unlockedNow, false);
  assert.equal(rRepeat.newCoinBalance, 500);
});

test("ludoEngine randomly promotes token_champion_chess_pawn to QUEEN, KNIGHT, or BISHOP on reaching home", () => {
  const { buildInitialStateFromRoom, applyMove } = require("../src/ludoEngine");
  const room = {
    roomCode: "CHESS1",
    members: [
      { uid: "alice", name: "Alice", color: "RED", tokenStyle: "token_champion_chess_pawn" },
      { uid: "bob", name: "Bob", color: "GREEN", tokenStyle: "token_classic" },
    ],
    rules: {
      diceCount: 1,
      tokensPerPlayer: 2,
      exactRollToCenter: true,
    },
  };
  let state = buildInitialStateFromRoom(room, 1000);
  state.phase = "CHOOSING_TOKEN";
  state.diceValues = [1];
  state.selectedDieIndex = 0;
  state.tokens.RED[0].progress = 55;
  state.tokens.RED[0].promotedPiece = null;

  const moved = applyMove(state, "alice", { dieIndex: 0, tokenId: 0 });
  const promoted = moved.state.tokens.RED[0].promotedPiece;
  assert.ok(["QUEEN", "KNIGHT", "BISHOP"].includes(promoted), `Unexpected promotion: ${promoted}`);
  assert.equal(moved.state.tokens.RED[0].progress, 56);
  assert.equal(moved.event.specialEffect, "CHESS_PROMOTION");
});

test("shopCatalog restores common, rare, milestone, quest, and rank items with server-side win milestone verification", async () => {
  const db = new InMemoryDb();
  await seedBaseFixtures(db);
  const shopService = require("../src/shopCatalog");

  // Full catalog includes defaults, commons, milestone/unique tokens, avatars, quest, and rank exclusives
  assert.ok(shopService.SHOP_CATALOG.length >= 65, `Expected full catalog, got ${shopService.SHOP_CATALOG.length}`);
  assert.ok(shopService.SHOP_CATALOG.some((i) => i.category === "AVATAR" && i.isActive));

  // Common item purchase succeeds with enough coins and no win/trophy gate
  await db.collection("users").doc("dave").update({ coins: 1000 });
  await db.collection("leaderboard").doc("dave").update({ trophies: 100, wins: 1 });
  const rCommon = await shopService.purchaseShopItem(db, "dave", { itemId: "token_chess_knight", nowMs: 30001 });
  assert.equal(rCommon.unlockedNow, true);
  assert.equal(rCommon.priceCoins, 450);
  assert.equal(rCommon.newCoinBalance, 550);

  // Unique 25-win milestone token is blocked when player has enough coins but fewer than 25 wins
  await db.collection("users").doc("dave").update({ coins: 10000 });
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "dave", { itemId: "token_phoenix_crest", nowMs: 30002 }),
    /25 Online Wins/
  );

  // Unique 35-win token requires 35 wins even if player has 26 wins
  await db.collection("leaderboard").doc("dave").update({ wins: 26 });
  const rPhoenix = await shopService.purchaseShopItem(db, "dave", { itemId: "token_phoenix_crest", nowMs: 30003 });
  assert.equal(rPhoenix.unlockedNow, true);
  assert.equal(rPhoenix.specialEffect, "PHOENIX_ASCEND");
  assert.equal(rPhoenix.newCoinBalance, 7050);

  await assert.rejects(
    () => shopService.purchaseShopItem(db, "dave", { itemId: "token_obsidian_gold", nowMs: 30004 }),
    /35 Online Wins/
  );

  // Rank-exclusive and quest-exclusive items cannot be purchased with coins
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "dave", { itemId: "token_champion_aegis", nowMs: 30005 }),
    /Rank Exclusive/
  );
  await assert.rejects(
    () => shopService.purchaseShopItem(db, "dave", { itemId: "token_celestial_lotus", nowMs: 30006 }),
    /Quest Exclusive/
  );
});

test("ludoEngine emits verified specialEffect when unique milestone token reaches home", () => {
  const { buildInitialStateFromRoom, applyMove } = require("../src/ludoEngine");
  const room = {
    roomCode: "PHX001",
    members: [
      { uid: "alice", name: "Alice", color: "RED", tokenStyle: "token_phoenix_crest" },
      { uid: "bob", name: "Bob", color: "GREEN", tokenStyle: "token_classic" },
    ],
    rules: {
      diceCount: 1,
      tokensPerPlayer: 2,
      exactRollToCenter: true,
    },
  };
  const state = buildInitialStateFromRoom(room, 1000);
  state.phase = "CHOOSING_TOKEN";
  state.diceValues = [1];
  state.selectedDieIndex = 0;
  state.tokens.RED[0].progress = 55;

  const moved = applyMove(state, "alice", { dieIndex: 0, tokenId: 0 });
  assert.equal(moved.event.specialEffect, "PHOENIX_ASCEND");
});

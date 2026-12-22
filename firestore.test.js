const {
  initializeTestEnvironment,
  assertFails,
  assertSucceeds,
} = require("@firebase/rules-unit-testing");
const { test, before, after, beforeEach } = require("node:test");
const fs = require("node:fs");

let testEnv;
const PROJECT_ID = process.env.GCP_PROJECT || "demo-no-project";
const ALICE_UID = "alice_123";
const BOB_UID = "bob_456";
const CHARLIE_UID = "charlie_789";
const DAVID_UID = "david_000";

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function todayDayKey() {
  const now = new Date();
  const y = now.getUTCFullYear();
  const m = String(now.getUTCMonth() + 1).padStart(2, "0");
  const d = String(now.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function yesterdayDayKey() {
  const yest = new Date(Date.now() - 24 * 60 * 60 * 1000);
  const y = yest.getUTCFullYear();
  const m = String(yest.getUTCMonth() + 1).padStart(2, "0");
  const d = String(yest.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

function validEntry(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Player 1",
    avatarId: 0,
    trophies: 0,
    leagueTitle: "Bronze III",
    leagueFamily: "BRONZE",
    wins: 0,
    gamesPlayed: 0,
    totalCaptures: 0,
    bestStreak: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validRoom(roomCode, hostUid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    roomCode,
    hostUid,
    hostName: "Alice",
    status: "waiting",
    matchMode: "random",
    publicRoom: true,
    publicListing: true,
    maxPlayers: 4,
    hostColor: "RED",
    memberUids: [hostUid],
    members: [{ uid: hostUid, name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_chess_pawn" }],
    rules: {
      needSixToLeaveHome: true,
      needOneOrSixToLeaveHome: false,
      tokensPerPlayer: 4,
      captureMode: "NORMAL",
      needSixToCapture: false,
      capturePenalty: "RETURN_HOME",
      safeStarSquares: true,
      extraTurnOnSix: true,
      extraTurnOnCapture: true,
      extraTurnOnCenter: true,
      threeSixesPenalty: "LOSE_TURN",
      diceCount: 1,
      blockingEnabled: false,
      exactRollToCenter: true,
      mustMoveIfAvailable: true,
      stackedTokensMoveTogether: false,
      winCondition: "FIRST_TO_FINISH",
      teamMode: false,
      turnTimerSeconds: 0,
    },
    winnerUids: [],
    standingsUids: [],
    firstOpeningUid: "",
    firstHomeUid: "",
    dayKey: "",
    actionSummaryByUid: {},
    tournamentId: "",
    tournamentMatchId: "",
    seq: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validEvent(roomId, memberUids, senderUid, kind, overrides = {}) {
  const now = new Date(Date.now() - 1000);
  return {
    roomId,
    memberUids,
    senderUid,
    kind,
    playerColor: "RED",
    seq: 0,
    diceValues: [],
    dieIndex: 0,
    tokenId: 0,
    promotionName: "",
    createdAt: now,
    ...overrides,
  };
}

function validUserProfile(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Player 1",
    avatarId: 0,
    coins: 250,
    gamesPlayed: 0,
    gamesWon: 0,
    totalCaptures: 0,
    totalSixes: 0,
    equippedBoardTheme: "board_classic",
    equippedDiceTheme: "dice_ivory",
    equippedTokenStyle: "token_classic",
    equippedBadgeId: "",
    unlockedItems: [],
    unlockedBadges: [],
    dailyQuestStreak: 0,
    dailyLoginStreak: 0,
    lastLoginRewardDayKey: "",
    lastLedgerTxId: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

function validLedgerDoc(uid, txId, type, delta, balanceBefore, overrides = {}) {
  return {
    txId,
    userId: uid,
    type,
    delta,
    balanceBefore,
    balanceAfter: balanceBefore + delta,
    unlockedItem: "",
    unlockedBadge: "",
    roomId: "",
    tourneyId: "",
    questId: "",
    dayKey: "",
    proofRoomIds: [],
    createdAt: new Date(Date.now() - 1000),
    ...overrides,
  };
}

function validTournament(tourneyId, hostUid, hostName = "Alice", overrides = {}) {
  const now = new Date(Date.now() - 2000);
  const bracketSize = overrides.bracketSize ?? 4;
  const tokensPerPlayer = overrides.tokensPerPlayer ?? 4;
  return {
    tourneyId,
    title: "100 Coin Cup",
    hostUid,
    hostName,
    status: "waiting",
    bracketSize,
    podSize: 2,
    simultaneousMatches: true,
    hostFeeCoins: bracketSize * 2,
    entryFee: 100,
    tokensPerPlayer,
    rules: {
      needSixToLeaveHome: true,
      needOneOrSixToLeaveHome: false,
      tokensPerPlayer,
      captureMode: "NORMAL",
      needSixToCapture: false,
      capturePenalty: "RETURN_HOME",
      safeStarSquares: true,
      extraTurnOnSix: true,
      extraTurnOnCapture: true,
      extraTurnOnCenter: true,
      threeSixesPenalty: "LOSE_TURN",
      diceCount: 1,
      blockingEnabled: false,
      exactRollToCenter: true,
      mustMoveIfAvailable: true,
      stackedTokensMoveTogether: false,
      winCondition: "FIRST_TO_FINISH",
      teamMode: false,
      turnTimerSeconds: 0,
    },
    publicListing: true,
    participantUids: [hostUid],
    participants: [{ uid: hostUid, name: hostName, avatarId: 0, seed: 1 }],
    refundedUids: [],
    payoutClaimedUids: [],
    matches: [],
    championUid: "",
    runnerUpUid: "",
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

async function seedFinishedRoom(roomCode, matchMode, dayKey, standingsUids, actionSummaryByUid = {}, extra = {}) {
  const adminDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  // Create via rules as Alice, have Bob join, start, finish
  const members = standingsUids.map((uid, idx) => ({
    uid,
    name: `P${idx + 1}`,
    avatarId: idx,
    color: ["RED", "GREEN", "YELLOW", "BLUE"][idx],
  }));
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("online_rooms").doc(roomCode).set(
      validRoom(roomCode, standingsUids[0], {
        matchMode,
        status: "finished",
        publicRoom: matchMode === "random" || matchMode === "quick",
        publicListing: false,
        memberUids: standingsUids,
        members,
        winnerUids: [standingsUids[0]],
        standingsUids,
        dayKey,
        actionSummaryByUid,
        ...extra,
      })
    );
  });
}

before(async () => {
  const rules = fs.readFileSync("./firestore.rules", "utf8");
  testEnv = await initializeTestEnvironment({
    projectId: PROJECT_ID,
    firestore: {
      rules,
      host: emulatorHost,
      port: emulatorPort,
    },
  });
});

after(async () => {
  if (testEnv) {
    await testEnv.cleanup();
  }
});

beforeEach(async () => {
  if (testEnv) {
    await testEnv.clearFirestore();
  }
});

test("Unauthenticated user: cannot read or write leaderboard, online_rooms, users, or online_tournaments", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("leaderboard").where("trophies", ">=", 0).orderBy("trophies", "desc").limit(50).get()
  );
  await assertFails(unauthDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID)));
  await assertFails(unauthDb.collection("online_rooms").where("publicListing", "==", true).get());
  await assertFails(unauthDb.collection("online_rooms").doc("LUDO7K").set(validRoom("LUDO7K", ALICE_UID)));
  await assertFails(unauthDb.collection("online_tournaments").where("publicListing", "==", true).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
});

test("Leaderboard: clean zero-stat create, cosmetic-only client update, admin stat update, and spoof blocks", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const adminDb = testEnv.authenticatedContext("admin_uid_lb", {
    email: "samirmallathakuriofficial@gmail.com",
    email_verified: true,
  }).firestore();

  // Client create MUST start at 0 trophies / Bronze III
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID)));

  // Client can update only displayName & avatarId
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Grandmaster",
      avatarId: 3,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Client CANNOT self-inflate trophies, wins, gamesPlayed, or captures
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      trophies: 420,
      leagueTitle: "Gold III",
      leagueFamily: "GOLD",
      wins: 8,
      gamesPlayed: 12,
      updatedAt: new Date(Date.now() - 900),
    })
  );

  // Admin CAN update leaderboard trophies & stats
  await assertSucceeds(
    adminDb.collection("leaderboard").doc(ALICE_UID).update({
      trophies: 420,
      leagueTitle: "Gold III",
      leagueFamily: "GOLD",
      wins: 8,
      gamesPlayed: 12,
      totalCaptures: 24,
      bestStreak: 5,
      updatedAt: new Date(Date.now() - 800),
    })
  );

  await assertSucceeds(
    aliceDb.collection("leaderboard").where("trophies", ">=", 0).orderBy("trophies", "desc").limit(50).get()
  );
  await assertFails(aliceDb.collection("leaderboard").get());
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID, { isAdmin: true }))
  );
  // Creating a leaderboard entry with pre-filled trophies/wins MUST fail
  await assertFails(
    aliceDb.collection("leaderboard").doc(BOB_UID).set(validEntry(BOB_UID, {
      trophies: 120, wins: 2, gamesPlayed: 4, totalCaptures: 8, bestStreak: 2,
    }))
  );
});

test("OnlineRoom: create, join, start, intent-only events, server_state lock, and client-finish rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const roomCode = "K7M9P2";
  await assertSucceeds(aliceDb.collection("online_rooms").doc(roomCode).set(validRoom(roomCode, ALICE_UID)));

  await assertSucceeds(bobDb.collection("online_rooms").where("publicListing", "==", true).get());
  await assertFails(bobDb.collection("online_rooms").get());

  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      members: [
        { uid: ALICE_UID, name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_chess_pawn" },
        { uid: BOB_UID, name: "Bob", avatarId: 2, color: "GREEN", tokenStyle: "token_classic" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "playing",
      publicListing: false,
      members: [
        { uid: ALICE_UID, name: "Alice", avatarId: 0, color: "RED", tokenStyle: "token_chess_pawn" },
        { uid: BOB_UID, name: "Bob", avatarId: 2, color: "GREEN", tokenStyle: "token_classic" },
      ],
      seq: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  await assertFails(charlieDb.collection("online_rooms").doc(roomCode).get());
  await assertFails(
    charlieDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_bad").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], CHARLIE_UID, "ACTION_ROLL")
    )
  );

  // server_state MUST be strictly inaccessible from any client
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("server_state").doc("engine").set({ turn: "RED" })
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("server_state").doc("engine").get()
  );

  // Intent event from member succeeds
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").doc("act_1").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], BOB_UID, "ACTION_ROLL", { playerColor: "GREEN" })
    )
  );

  // Authoritative dice/move events from ANY client (including host!) MUST FAIL
  await assertFails(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], BOB_UID, "ROLL_RESULT", { playerColor: "GREEN", diceValues: [6] })
    )
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], ALICE_UID, "ROLL_RESULT", { playerColor: "GREEN", diceValues: [6] })
    )
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_move_0").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], ALICE_UID, "MOVE_RESULT", { playerColor: "RED", tokenId: 0 })
    )
  );

  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(bobDb.collection("online_rooms").doc(roomCode).collection("events").get());

  // Host CANNOT declare winners or finish an online room from client
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "finished",
      publicListing: false,
      winnerUids: [ALICE_UID],
      standingsUids: [ALICE_UID, BOB_UID],
      dayKey: todayDayKey(),
      firstOpeningUid: ALICE_UID,
      firstHomeUid: BOB_UID,
      actionSummaryByUid: {
        [ALICE_UID]: { sixes: 3, captures: 1, homes: 4 },
        [BOB_UID]: { sixes: 2, captures: 0, homes: 2 },
      },
      updatedAt: new Date(Date.now() - 500),
    })
  );

  // Host CAN abort/close a playing room ONLY with empty winners/standings/summary
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "closed",
      publicListing: false,
      winnerUids: [],
      standingsUids: [],
      firstOpeningUid: "",
      firstHomeUid: "",
      dayKey: "",
      actionSummaryByUid: {},
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Terminal closed room cannot be reopened
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "playing",
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

test("Users profile & game data: sign-up starter state, non-economy updates, zero-trust coin lock & no delete", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Check missing docs on sign-up
  const emptyUserSnap = await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  if (emptyUserSnap.exists) throw new Error("Expected empty user snapshot");
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());

  // Creating with spoofed coins or non-empty unlocks must fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, { coins: 9999 }))
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, { unlockedItems: ["dice_ruby"] }))
  );

  // Valid sign-up create with 250 starter coins & empty unlocks
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, { avatarId: 11 }))
  );
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Valid Branch 1 non-economy update (can equip starter items only)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Royale Queen",
      gamesPlayed: 2,
      gamesWon: 1,
      equippedDiceTheme: "dice_slate",
      equippedBoardTheme: "board_royal_marble",
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Zero-trust checks: direct coin change, direct unlock grant, equipping unowned skin, or delete MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: 500,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      unlockedItems: ["dice_ruby"],
      equippedDiceTheme: "dice_ruby",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      equippedDiceTheme: "dice_ruby",
      updatedAt: new Date(Date.now() - 500),
    })
  );
  // Cross-user read/update/delete MUST fail (owner self-delete is tested in Play Store erasure test)
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(
    bobDb.collection("users").doc(ALICE_UID).update({ coins: 99999, updatedAt: new Date(Date.now() - 500) })
  );
});

test("Backend Coin Shop: atomic SHOP_PURCHASE succeeds, blocks tampered price, duplicate buy, quest-only & rank-only items", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  // Seed enough coins for shop verification (1500 coins)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).update({ coins: 1500 });
  });

  // Purchase dice_bamboo_carved (cost 420: 1500 -> 1080)
  const txBamboo = "shop_dice_bamboo_1";
  const bBamboo = aliceDb.batch();
  bBamboo.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(txBamboo),
    validLedgerDoc(ALICE_UID, txBamboo, "SHOP_PURCHASE", -420, 1500, { unlockedItem: "dice_bamboo_carved" })
  );
  bBamboo.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1080,
    unlockedItems: ["dice_bamboo_carved"],
    equippedDiceTheme: "dice_bamboo_carved",
    lastLedgerTxId: txBamboo,
    updatedAt: new Date(Date.now() - 550),
  });
  await assertSucceeds(bBamboo.commit());

  // Purchase dice_ruby (cost 780: 1080 -> 300)
  const txId = "shop_dice_ruby_1";
  const batch1 = aliceDb.batch();
  batch1.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(txId),
    validLedgerDoc(ALICE_UID, txId, "SHOP_PURCHASE", -780, 1080, { unlockedItem: "dice_ruby" })
  );
  batch1.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 300,
    unlockedItems: ["dice_bamboo_carved", "dice_ruby"],
    equippedDiceTheme: "dice_ruby",
    lastLedgerTxId: txId,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(batch1.commit());

  // Attempt spoofed price (dice_gold costs 2900, try -10) -> must fail
  const badPriceTx = "shop_dice_gold_bad";
  const batchBadPrice = aliceDb.batch();
  batchBadPrice.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(badPriceTx),
    validLedgerDoc(ALICE_UID, badPriceTx, "SHOP_PURCHASE", -10, 300, { unlockedItem: "dice_gold" })
  );
  batchBadPrice.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 290,
    unlockedItems: ["dice_bamboo_carved", "dice_ruby", "dice_gold"],
    lastLedgerTxId: badPriceTx,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertFails(batchBadPrice.commit());

  // Attempt buying dice_gold (2900) with only 300 coins -> must fail
  const brokeTx = "shop_dice_gold_broke";
  const batchBroke = aliceDb.batch();
  batchBroke.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(brokeTx),
    validLedgerDoc(ALICE_UID, brokeTx, "SHOP_PURCHASE", -2900, 300, { unlockedItem: "dice_gold" })
  );
  batchBroke.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: -2600,
    unlockedItems: ["dice_bamboo_carved", "dice_ruby", "dice_gold"],
    lastLedgerTxId: brokeTx,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertFails(batchBroke.commit());

  // Attempt buying quest-exclusive skin token_celestial_lotus -> must fail
  const questOnlyTx = "shop_token_celestial_lotus_1";
  const batchQuestOnly = aliceDb.batch();
  batchQuestOnly.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(questOnlyTx),
    validLedgerDoc(ALICE_UID, questOnlyTx, "SHOP_PURCHASE", -50, 300, { unlockedItem: "token_celestial_lotus" })
  );
  batchQuestOnly.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 250,
    unlockedItems: ["dice_bamboo_carved", "dice_ruby", "token_celestial_lotus"],
    lastLedgerTxId: questOnlyTx,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertFails(batchQuestOnly.commit());

  // Attempt buying rank-exclusive skin dice_plasma_volt via SHOP_PURCHASE -> must fail
  const rankOnlyTx = "shop_dice_plasma_volt_1";
  const batchRankOnly = aliceDb.batch();
  batchRankOnly.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(rankOnlyTx),
    validLedgerDoc(ALICE_UID, rankOnlyTx, "SHOP_PURCHASE", -100, 300, { unlockedItem: "dice_plasma_volt" })
  );
  batchRankOnly.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 200,
    unlockedItems: ["dice_bamboo_carved", "dice_ruby", "dice_plasma_volt"],
    lastLedgerTxId: rankOnlyTx,
    updatedAt: new Date(Date.now() - 350),
  });
  await assertFails(batchRankOnly.commit());
});

test("Zero-Trust Reward Lock: client self-claims for Random Match, Quests, and Grand Chest MUST FAIL", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  const day = todayDayKey();
  await seedFinishedRoom(
    "RND4P1",
    "random",
    day,
    [ALICE_UID, BOB_UID, CHARLIE_UID],
    { [ALICE_UID]: { sixes: 5, captures: 4, homes: 4 } },
    { firstOpeningUid: ALICE_UID, firstHomeUid: BOB_UID }
  );

  // Client direct claim of RANDOM_MATCH_REWARD MUST fail (backend-only)
  const bMatch = aliceDb.batch();
  bMatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("match_RND4P1"),
    validLedgerDoc(ALICE_UID, "match_RND4P1", "RANDOM_MATCH_REWARD", 115, 250, { roomId: "RND4P1", dayKey: day })
  );
  bMatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 365,
    lastLedgerTxId: "match_RND4P1",
    updatedAt: new Date(Date.now() - 400),
  });
  await assertFails(bMatch.commit());

  // Client direct claim of DAILY_MISSION_CLAIM MUST fail (backend-only)
  const questTx = `quest_${day}_roll_six_5`;
  const bQuest = aliceDb.batch();
  bQuest.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(questTx),
    validLedgerDoc(ALICE_UID, questTx, "DAILY_MISSION_CLAIM", 35, 250, {
      questId: "roll_six_5",
      dayKey: day,
      unlockedBadge: "badge_lucky_six",
      proofRoomIds: ["RND4P1"],
    })
  );
  bQuest.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 285,
    unlockedBadges: ["badge_lucky_six"],
    dailyQuestStreak: 1,
    lastLedgerTxId: questTx,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(bQuest.commit());

  // Client direct claim of DAILY_GRAND_CHEST MUST fail
  const chestTx = `quest_${day}_daily_grand_chest`;
  const bChest = aliceDb.batch();
  bChest.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(chestTx),
    validLedgerDoc(ALICE_UID, chestTx, "DAILY_GRAND_CHEST", 120, 250, {
      questId: "daily_grand_chest",
      dayKey: day,
      unlockedBadge: "badge_quest_legend",
    })
  );
  bChest.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 370,
    unlockedBadges: ["badge_quest_legend"],
    lastLedgerTxId: chestTx,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertFails(bChest.commit());
});

test("Online Coin Tournament: atomic entry stake, refund on leave/cancel, bracket play, & 75/25 verified payouts", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();
  const davidDb = testEnv.authenticatedContext(DAVID_UID).firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID)));
  await assertSucceeds(charlieDb.collection("users").doc(CHARLIE_UID).set(validUserProfile(CHARLIE_UID)));
  await assertSucceeds(davidDb.collection("users").doc(DAVID_UID).set(validUserProfile(DAVID_UID)));

  // 1. Leave refund flow on waiting cup (4P cup => entry 100 + hostFee 8 = 108 debit for host)
  const cancelCupId = "CUPCANC1";
  const createCancel = aliceDb.batch();
  createCancel.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_in_${cancelCupId}_${ALICE_UID}`),
    validLedgerDoc(ALICE_UID, `tourney_in_${cancelCupId}_${ALICE_UID}`, "TOURNAMENT_ENTRY", -108, 250, {
      tourneyId: cancelCupId,
    })
  );
  createCancel.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 142,
    lastLedgerTxId: `tourney_in_${cancelCupId}_${ALICE_UID}`,
    updatedAt: new Date(Date.now() - 500),
  });
  createCancel.set(
    aliceDb.collection("online_tournaments").doc(cancelCupId),
    validTournament(cancelCupId, ALICE_UID, "Alice")
  );
  await assertSucceeds(createCancel.commit());

  // Bob joins waiting cup (250 -> 150) then leaves with refund (150 -> 250)
  const bobJoin = bobDb.batch();
  bobJoin.set(
    bobDb.collection("users").doc(BOB_UID).collection("coin_ledger").doc(`tourney_in_${cancelCupId}_${BOB_UID}`),
    validLedgerDoc(BOB_UID, `tourney_in_${cancelCupId}_${BOB_UID}`, "TOURNAMENT_ENTRY", -100, 250, {
      tourneyId: cancelCupId,
    })
  );
  bobJoin.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 150,
    lastLedgerTxId: `tourney_in_${cancelCupId}_${BOB_UID}`,
    updatedAt: new Date(Date.now() - 450),
  });
  bobJoin.update(bobDb.collection("online_tournaments").doc(cancelCupId), {
    participantUids: [ALICE_UID, BOB_UID],
    participants: [
      { uid: ALICE_UID, name: "Alice", avatarId: 0, seed: 1 },
      { uid: BOB_UID, name: "Bob", avatarId: 1, seed: 2 },
    ],
    updatedAt: new Date(Date.now() - 450),
  });
  await assertSucceeds(bobJoin.commit());

  const bobLeave = bobDb.batch();
  bobLeave.set(
    bobDb.collection("users").doc(BOB_UID).collection("coin_ledger").doc(`tourney_ref_${cancelCupId}_${BOB_UID}`),
    validLedgerDoc(BOB_UID, `tourney_ref_${cancelCupId}_${BOB_UID}`, "TOURNAMENT_REFUND", 100, 150, {
      tourneyId: cancelCupId,
    })
  );
  bobLeave.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 250,
    lastLedgerTxId: `tourney_ref_${cancelCupId}_${BOB_UID}`,
    updatedAt: new Date(Date.now() - 400),
  });
  bobLeave.update(bobDb.collection("online_tournaments").doc(cancelCupId), {
    participantUids: [ALICE_UID],
    participants: [{ uid: ALICE_UID, name: "Alice", avatarId: 0, seed: 1 }],
    refundedUids: [BOB_UID],
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(bobLeave.commit());

  // Alice cancels waiting cup and claims full refund including hostFeeCoins (142 + 108 -> 250)
  await assertSucceeds(
    aliceDb.collection("online_tournaments").doc(cancelCupId).update({
      status: "cancelled",
      publicListing: false,
      updatedAt: new Date(Date.now() - 350),
    })
  );
  const aliceRefund = aliceDb.batch();
  aliceRefund.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_ref_${cancelCupId}_${ALICE_UID}`),
    validLedgerDoc(ALICE_UID, `tourney_ref_${cancelCupId}_${ALICE_UID}`, "TOURNAMENT_REFUND", 108, 142, {
      tourneyId: cancelCupId,
    })
  );
  aliceRefund.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 250,
    lastLedgerTxId: `tourney_ref_${cancelCupId}_${ALICE_UID}`,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(aliceRefund.commit());

  // 2. Full 4P Coin Cup: 100 entry each + 8 host fee (pot = 400, Champion = 300, Runner-Up = 100)
  const cupId = "CUPPLAY1";
  const cBatch = aliceDb.batch();
  cBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_in_${cupId}_${ALICE_UID}`),
    validLedgerDoc(ALICE_UID, `tourney_in_${cupId}_${ALICE_UID}`, "TOURNAMENT_ENTRY", -108, 250, { tourneyId: cupId })
  );
  cBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 142,
    lastLedgerTxId: `tourney_in_${cupId}_${ALICE_UID}`,
    updatedAt: new Date(Date.now() - 250),
  });
  cBatch.set(aliceDb.collection("online_tournaments").doc(cupId), validTournament(cupId, ALICE_UID, "Alice"));
  await assertSucceeds(cBatch.commit());

  async function joinCup(db, uid, name, seed, priorUids, priorMembers) {
    const nextUids = [...priorUids, uid];
    const nextMembers = [...priorMembers, { uid, name, avatarId: seed, seed }];
    const b = db.batch();
    b.set(
      db.collection("users").doc(uid).collection("coin_ledger").doc(`tourney_in_${cupId}_${uid}`),
      validLedgerDoc(uid, `tourney_in_${cupId}_${uid}`, "TOURNAMENT_ENTRY", -100, 250, { tourneyId: cupId })
    );
    b.update(db.collection("users").doc(uid), {
      coins: 150,
      lastLedgerTxId: `tourney_in_${cupId}_${uid}`,
      updatedAt: new Date(Date.now() - 200),
    });
    b.update(db.collection("online_tournaments").doc(cupId), {
      participantUids: nextUids,
      participants: nextMembers,
      updatedAt: new Date(Date.now() - 200),
    });
    await assertSucceeds(b.commit());
    return { nextUids, nextMembers };
  }

  let state = {
    nextUids: [ALICE_UID],
    nextMembers: [{ uid: ALICE_UID, name: "Alice", avatarId: 0, seed: 1 }],
  };
  state = await joinCup(bobDb, BOB_UID, "Bob", 2, state.nextUids, state.nextMembers);
  state = await joinCup(charlieDb, CHARLIE_UID, "Charlie", 3, state.nextUids, state.nextMembers);
  state = await joinCup(davidDb, DAVID_UID, "David", 4, state.nextUids, state.nextMembers);

  const initialMatches = [
    {
      matchId: "M1", roundIndex: 0, roundLabel: "Semifinal 1", slotIndex: 0,
      player1Uid: ALICE_UID, player1Name: "Alice", player1AvatarId: 0,
      player2Uid: BOB_UID, player2Name: "Bob", player2AvatarId: 2,
      winnerUid: "", roomCode: "", nextMatchId: "M3", nextSlot: 0,
    },
    {
      matchId: "M2", roundIndex: 0, roundLabel: "Semifinal 2", slotIndex: 1,
      player1Uid: CHARLIE_UID, player1Name: "Charlie", player1AvatarId: 3,
      player2Uid: DAVID_UID, player2Name: "David", player2AvatarId: 4,
      winnerUid: "", roomCode: "", nextMatchId: "M3", nextSlot: 1,
    },
    {
      matchId: "M3", roundIndex: 1, roundLabel: "Grand Final", slotIndex: 0,
      player1Uid: "", player1Name: "", player1AvatarId: 0,
      player2Uid: "", player2Name: "", player2AvatarId: 0,
      winnerUid: "", roomCode: "", nextMatchId: "", nextSlot: 0,
    },
  ];
  await assertSucceeds(
    aliceDb.collection("online_tournaments").doc(cupId).update({
      status: "playing",
      publicListing: false,
      matches: initialMatches,
      updatedAt: new Date(Date.now() - 150),
    })
  );

  // Client CANNOT advance/finish tournament bracket or claim TOURNAMENT_PAYOUT directly (backend-only)
  const finalRoom = "TMCUPFIN";
  await seedFinishedRoom(finalRoom, "tournament", todayDayKey(), [ALICE_UID, CHARLIE_UID], {}, {
    tournamentId: cupId,
    tournamentMatchId: "M3",
  });

  const finishedMatches = [
    { ...initialMatches[0], winnerUid: ALICE_UID, roomCode: "TMSEMI1" },
    { ...initialMatches[1], winnerUid: CHARLIE_UID, roomCode: "TMSEMI2" },
    {
      ...initialMatches[2],
      player1Uid: ALICE_UID, player1Name: "Alice", player1AvatarId: 0,
      player2Uid: CHARLIE_UID, player2Name: "Charlie", player2AvatarId: 3,
      winnerUid: ALICE_UID,
      roomCode: finalRoom,
    },
  ];
  await assertFails(
    aliceDb.collection("online_tournaments").doc(cupId).update({
      status: "finished",
      matches: finishedMatches,
      championUid: ALICE_UID,
      runnerUpUid: CHARLIE_UID,
      updatedAt: new Date(Date.now() - 100),
    })
  );

  // Even after admin/backend finishes the tournament, client direct TOURNAMENT_PAYOUT claim MUST fail
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("online_tournaments").doc(cupId).update({
      status: "finished",
      matches: finishedMatches,
      championUid: ALICE_UID,
      runnerUpUid: CHARLIE_UID,
      updatedAt: new Date(Date.now() - 80),
    });
  });

  const aliceWin = aliceDb.batch();
  aliceWin.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_out_${cupId}`),
    validLedgerDoc(ALICE_UID, `tourney_out_${cupId}`, "TOURNAMENT_PAYOUT", 300, 142, { tourneyId: cupId })
  );
  aliceWin.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 442,
    lastLedgerTxId: `tourney_out_${cupId}`,
    updatedAt: new Date(Date.now() - 50),
  });
  aliceWin.update(aliceDb.collection("online_tournaments").doc(cupId), {
    payoutClaimedUids: [ALICE_UID],
    updatedAt: new Date(Date.now() - 50),
  });
  await assertFails(aliceWin.commit());
});

test("Private room: hidden from public list query, direct code lookup allowed while waiting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const roomCode = "PRV88A";
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).set(
      validRoom(roomCode, ALICE_UID, { publicRoom: false, publicListing: false, matchMode: "friends" })
    )
  );

  await assertSucceeds(bobDb.collection("online_rooms").doc(roomCode).get());
  await assertFails(bobDb.collection("online_rooms").where("publicListing", "==", false).get());

  await assertFails(
    aliceDb.collection("online_rooms").doc("BADM01").set(
      validRoom("BADM01", ALICE_UID, { matchMode: "custom" })
    )
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      matchMode: "random",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

function tomorrowDayKey() {
  const tmr = new Date(Date.now() + 24 * 60 * 60 * 1000);
  const y = tmr.getUTCFullYear();
  const m = String(tmr.getUTCMonth() + 1).padStart(2, "0");
  const d = String(tmr.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${d}`;
}

test("Daily Login Rewards: UTC streak progression, Day 7 Jackpot, clock-skew tolerance, & duplicate/backdate rejection", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const today = todayDayKey();
  const yesterday = yesterdayDayKey();
  const tomorrow = tomorrowDayKey();

  // 1. Fresh user claims Day 1 (+25 Coins)
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  // Reject non-zero initial login streak on profile create
  await assertFails(
    davidCreateTest(testEnv.authenticatedContext(DAVID_UID).firestore())
  );

  // Reject future / forged dayKey login_2099-01-01
  const futureBatch = aliceDb.batch();
  futureBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("login_2099-01-01"),
    validLedgerDoc(ALICE_UID, "login_2099-01-01", "DAILY_LOGIN_REWARD", 200, 250, {
      questId: "login_day_7",
      dayKey: "2099-01-01",
    })
  );
  futureBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 450,
    dailyLoginStreak: 7,
    lastLoginRewardDayKey: "2099-01-01",
    lastLedgerTxId: "login_2099-01-01",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(futureBatch.commit());

  // Valid Day 1 claim
  const day1Tx = `login_${today}`;
  const day1Batch = aliceDb.batch();
  day1Batch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(ALICE_UID, day1Tx, "DAILY_LOGIN_REWARD", 25, 250, {
      questId: "login_day_1",
      dayKey: today,
    })
  );
  day1Batch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 275,
    dailyLoginStreak: 1,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(day1Batch.commit());

  // Duplicate same-day claim MUST fail
  const dupDay1 = aliceDb.batch();
  dupDay1.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(ALICE_UID, day1Tx, "DAILY_LOGIN_REWARD", 25, 275, {
      questId: "login_day_1",
      dayKey: today,
    })
  );
  dupDay1.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 300,
    dailyLoginStreak: 2,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 350),
  });
  await assertFails(dupDay1.commit());

  // Claiming yesterday AFTER already claiming today (non-monotonic dayKey) MUST fail
  const backdateTx = `login_${yesterday}`;
  const backdateBatch = aliceDb.batch();
  backdateBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(backdateTx),
    validLedgerDoc(ALICE_UID, backdateTx, "DAILY_LOGIN_REWARD", 25, 275, {
      questId: "login_day_1",
      dayKey: yesterday,
    })
  );
  backdateBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 300,
    dailyLoginStreak: 1,
    lastLoginRewardDayKey: yesterday,
    lastLedgerTxId: backdateTx,
    updatedAt: new Date(Date.now() - 320),
  });
  await assertFails(backdateBatch.commit());

  // UTC clock-skew (+1 day) consecutive claim from today -> tomorrow succeeds (streak 1 -> 2, +40 Coins)
  const tomorrowTx = `login_${tomorrow}`;
  const tomorrowBatch = aliceDb.batch();
  tomorrowBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(tomorrowTx),
    validLedgerDoc(ALICE_UID, tomorrowTx, "DAILY_LOGIN_REWARD", 40, 275, {
      questId: "login_day_2",
      dayKey: tomorrow,
    })
  );
  tomorrowBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 315,
    dailyLoginStreak: 2,
    lastLoginRewardDayKey: tomorrow,
    lastLedgerTxId: tomorrowTx,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(tomorrowBatch.commit());

  // 2. Seed Bob on Day 6 claimed yesterday -> Today unlocks Day 7 Royal Jackpot (+200 Coins)
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(BOB_UID).set(
      validUserProfile(BOB_UID, {
        coins: 400,
        dailyLoginStreak: 6,
        lastLoginRewardDayKey: yesterday,
      })
    );
  });

  // Inflated coin jackpot claim MUST fail
  const badJackpot = bobDb.batch();
  badJackpot.set(
    bobDb.collection("users").doc(BOB_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(BOB_UID, day1Tx, "DAILY_LOGIN_REWARD", 500, 400, {
      questId: "login_day_7",
      dayKey: today,
    })
  );
  badJackpot.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 900,
    dailyLoginStreak: 7,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 250),
  });
  await assertFails(badJackpot.commit());

  // Legitimate Day 7 claim succeeds (400 -> 600 Coins)
  const day7Batch = bobDb.batch();
  day7Batch.set(
    bobDb.collection("users").doc(BOB_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(BOB_UID, day1Tx, "DAILY_LOGIN_REWARD", 200, 400, {
      questId: "login_day_7",
      dayKey: today,
    })
  );
  day7Batch.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 600,
    dailyLoginStreak: 7,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(day7Batch.commit());

  // 3. Seed Charlie with a stale streak (2025-01-01): attempting to continue streak fails; reset to Day 1 succeeds
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(CHARLIE_UID).set(
      validUserProfile(CHARLIE_UID, {
        coins: 300,
        dailyLoginStreak: 5,
        lastLoginRewardDayKey: "2025-01-01",
      })
    );
  });
  const forgedContinue = charlieDb.batch();
  forgedContinue.set(
    charlieDb.collection("users").doc(CHARLIE_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(CHARLIE_UID, day1Tx, "DAILY_LOGIN_REWARD", 125, 300, {
      questId: "login_day_6",
      dayKey: today,
    })
  );
  forgedContinue.update(charlieDb.collection("users").doc(CHARLIE_UID), {
    coins: 425,
    dailyLoginStreak: 6,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 180),
  });
  await assertFails(forgedContinue.commit());

  const validResetBatch = charlieDb.batch();
  validResetBatch.set(
    charlieDb.collection("users").doc(CHARLIE_UID).collection("coin_ledger").doc(day1Tx),
    validLedgerDoc(CHARLIE_UID, day1Tx, "DAILY_LOGIN_REWARD", 25, 300, {
      questId: "login_day_1",
      dayKey: today,
    })
  );
  validResetBatch.update(charlieDb.collection("users").doc(CHARLIE_UID), {
    coins: 325,
    dailyLoginStreak: 1,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: day1Tx,
    updatedAt: new Date(Date.now() - 150),
  });
  await assertSucceeds(validResetBatch.commit());
});

async function davidCreateTest(davidDb) {
  return davidDb.collection("users").doc(DAVID_UID).set(
    validUserProfile(DAVID_UID, { dailyLoginStreak: 3 })
  );
}

test("Customization Studio Shop: tiered 650-3500 prices (board_crimson, board_cyber_magenta, token_royal_crown, token_obsidian_gold) enforce server prices", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      validUserProfile(ALICE_UID, { coins: 9000 })
    );
  });

  // Buy & equip board_crimson (650: 9000 -> 8350)
  const b1 = aliceDb.batch();
  b1.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_board_crimson_1"),
    validLedgerDoc(ALICE_UID, "shop_board_crimson_1", "SHOP_PURCHASE", -650, 9000, { unlockedItem: "board_crimson" })
  );
  b1.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 8350,
    unlockedItems: ["board_crimson"],
    equippedBoardTheme: "board_crimson",
    lastLedgerTxId: "shop_board_crimson_1",
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(b1.commit());

  // Buy & equip board_cyber_magenta (1350: 8350 -> 7000)
  const bCyber = aliceDb.batch();
  bCyber.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_board_cyber_1"),
    validLedgerDoc(ALICE_UID, "shop_board_cyber_1", "SHOP_PURCHASE", -1350, 8350, { unlockedItem: "board_cyber_magenta" })
  );
  bCyber.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 7000,
    unlockedItems: ["board_crimson", "board_cyber_magenta"],
    equippedBoardTheme: "board_cyber_magenta",
    lastLedgerTxId: "shop_board_cyber_1",
    updatedAt: new Date(Date.now() - 350),
  });
  await assertSucceeds(bCyber.commit());

  // Buy & equip token_royal_crown (2500: 7000 -> 4500)
  const b2 = aliceDb.batch();
  b2.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_token_royal_crown_1"),
    validLedgerDoc(ALICE_UID, "shop_token_royal_crown_1", "SHOP_PURCHASE", -2500, 7000, { unlockedItem: "token_royal_crown" })
  );
  b2.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 4500,
    unlockedItems: ["board_crimson", "board_cyber_magenta", "token_royal_crown"],
    equippedTokenStyle: "token_royal_crown",
    lastLedgerTxId: "shop_token_royal_crown_1",
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(b2.commit());

  // Buy & equip 35-win masterwork token_obsidian_gold (3500: 4500 -> 1000)
  const bObsidian = aliceDb.batch();
  bObsidian.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_token_obsidian_gold_1"),
    validLedgerDoc(ALICE_UID, "shop_token_obsidian_gold_1", "SHOP_PURCHASE", -3500, 4500, { unlockedItem: "token_obsidian_gold" })
  );
  bObsidian.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1000,
    unlockedItems: ["board_crimson", "board_cyber_magenta", "token_royal_crown", "token_obsidian_gold"],
    equippedTokenStyle: "token_obsidian_gold",
    lastLedgerTxId: "shop_token_obsidian_gold_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(bObsidian.commit());

  // Tampered discount on board_ocean (950 required, try -50) fails
  const bBad = aliceDb.batch();
  bBad.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_board_ocean_bad"),
    validLedgerDoc(ALICE_UID, "shop_board_ocean_bad", "SHOP_PURCHASE", -50, 1000, { unlockedItem: "board_ocean" })
  );
  bBad.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 950,
    unlockedItems: ["board_crimson", "board_cyber_magenta", "token_royal_crown", "token_obsidian_gold", "board_ocean"],
    equippedBoardTheme: "board_ocean",
    lastLedgerTxId: "shop_board_ocean_bad",
    updatedAt: new Date(Date.now() - 100),
  });
  await assertFails(bBad.commit());

  // Legacy pre-update user doc omitting optional fields (and/or carrying old powerUp* fields) still syncs & claims Day 1 cleanly
  const davidDb = testEnv.authenticatedContext(DAVID_UID).firestore();
  const legacyProfile = validUserProfile(DAVID_UID, { coins: 250, powerUpRerolls: 2 });
  delete legacyProfile.equippedBadgeId;
  delete legacyProfile.unlockedItems;
  delete legacyProfile.unlockedBadges;
  delete legacyProfile.dailyQuestStreak;
  delete legacyProfile.dailyLoginStreak;
  delete legacyProfile.lastLoginRewardDayKey;
  delete legacyProfile.lastLedgerTxId;
  delete legacyProfile.createdAt;
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(DAVID_UID).set(legacyProfile);
  });
  await assertSucceeds(
    davidDb.collection("users").doc(DAVID_UID).update({
      displayName: "Legacy King",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  const today = todayDayKey();
  const legacyClaim = davidDb.batch();
  legacyClaim.set(
    davidDb.collection("users").doc(DAVID_UID).collection("coin_ledger").doc(`login_${today}`),
    validLedgerDoc(DAVID_UID, `login_${today}`, "DAILY_LOGIN_REWARD", 25, 250, {
      questId: "login_day_1",
      dayKey: today,
    })
  );
  legacyClaim.update(davidDb.collection("users").doc(DAVID_UID), {
    coins: 275,
    dailyLoginStreak: 1,
    lastLoginRewardDayKey: today,
    lastLedgerTxId: `login_${today}`,
    updatedAt: new Date(Date.now() - 50),
  });
  await assertSucceeds(legacyClaim.commit());
});

test("Zero-Trust Progression Claims: client ACHIEVEMENT_CLAIM and RANK_REWARD_CLAIM MUST FAIL", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("leaderboard").doc(ALICE_UID).set(
      validEntry(ALICE_UID, {
        trophies: 320,
        leagueTitle: "Silver I",
        leagueFamily: "SILVER",
        wins: 4,
        gamesPlayed: 5,
        totalCaptures: 10,
        bestStreak: 2,
      })
    );
  });

  // Client self-minting ACHIEVEMENT_CLAIM MUST fail
  const achBatch = aliceDb.batch();
  achBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("ach_ach_first_victor"),
    validLedgerDoc(ALICE_UID, "ach_ach_first_victor", "ACHIEVEMENT_CLAIM", 75, 250, {
      questId: "ach_first_victor",
      unlockedBadge: "badge_first_victor",
    })
  );
  achBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 325,
    unlockedBadges: ["badge_first_victor"],
    lastLedgerTxId: "ach_ach_first_victor",
    updatedAt: new Date(Date.now() - 250),
  });
  await assertFails(achBatch.commit());

  // Client self-minting RANK_REWARD_CLAIM MUST fail
  const rankBatch = aliceDb.batch();
  rankBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("rank_rank_silver_1"),
    validLedgerDoc(ALICE_UID, "rank_rank_silver_1", "RANK_REWARD_CLAIM", 100, 250, {
      questId: "rank_silver_1",
      unlockedItem: "token_platinum_crest",
      unlockedBadge: "badge_silver_vanguard",
    })
  );
  rankBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 350,
    unlockedItems: ["token_platinum_crest"],
    unlockedBadges: ["badge_silver_vanguard"],
    lastLedgerTxId: "rank_rank_silver_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertFails(rankBatch.commit());
});

test("Expanded Shop Items & 100-Player Multi-Pod Coin Cup Rules", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      validUserProfile(ALICE_UID, { coins: 5000 })
    );
  });

  // Buy new board_sunset_amber (520) -> 4480
  const bBoard = aliceDb.batch();
  bBoard.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_sunset_1"),
    validLedgerDoc(ALICE_UID, "shop_sunset_1", "SHOP_PURCHASE", -520, 5000, { unlockedItem: "board_sunset_amber" })
  );
  bBoard.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 4480,
    unlockedItems: ["board_sunset_amber"],
    equippedBoardTheme: "board_sunset_amber",
    lastLedgerTxId: "shop_sunset_1",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(bBoard.commit());

  // Buy new token_phoenix_crest (2950) -> 1530
  const bToken = aliceDb.batch();
  bToken.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_phoenix_1"),
    validLedgerDoc(ALICE_UID, "shop_phoenix_1", "SHOP_PURCHASE", -2950, 4480, { unlockedItem: "token_phoenix_crest" })
  );
  bToken.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1530,
    unlockedItems: ["board_sunset_amber", "token_phoenix_crest"],
    equippedTokenStyle: "token_phoenix_crest",
    lastLedgerTxId: "shop_phoenix_1",
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(bToken.commit());

  // Create 100-player 4P-pod simultaneous cup (40 entry + 200 host fee = 240 total debit -> 1290)
  const bigCupId = "CUP100P4";
  const bigBatch = aliceDb.batch();
  bigBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_in_${bigCupId}_${ALICE_UID}`),
    validLedgerDoc(ALICE_UID, `tourney_in_${bigCupId}_${ALICE_UID}`, "TOURNAMENT_ENTRY", -240, 1530, { tourneyId: bigCupId })
  );
  bigBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1290,
    lastLedgerTxId: `tourney_in_${bigCupId}_${ALICE_UID}`,
    updatedAt: new Date(Date.now() - 300),
  });
  bigBatch.set(
    aliceDb.collection("online_tournaments").doc(bigCupId),
    validTournament(bigCupId, ALICE_UID, "Alice", {
      title: "100P Grand Cup",
      bracketSize: 100,
      podSize: 4,
      simultaneousMatches: true,
      hostFeeCoins: 200,
      entryFee: 40,
    })
  );
  await assertSucceeds(bigBatch.commit());

  // Forged hostFeeCoins (!= 2 * bracketSize) MUST fail
  const badFeeCupId = "CUPBADFE";
  const badFeeBatch = aliceDb.batch();
  badFeeBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(`tourney_in_${badFeeCupId}_${ALICE_UID}`),
    validLedgerDoc(ALICE_UID, `tourney_in_${badFeeCupId}_${ALICE_UID}`, "TOURNAMENT_ENTRY", -40, 1290, { tourneyId: badFeeCupId })
  );
  badFeeBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1250,
    lastLedgerTxId: `tourney_in_${badFeeCupId}_${ALICE_UID}`,
    updatedAt: new Date(Date.now() - 200),
  });
  badFeeBatch.set(
    aliceDb.collection("online_tournaments").doc(badFeeCupId),
    validTournament(badFeeCupId, ALICE_UID, "Alice", {
      bracketSize: 100,
      podSize: 4,
      hostFeeCoins: 0,
      entryFee: 40,
    })
  );
  await assertFails(badFeeBatch.commit());
});

test("Admin Console RBAC, Coin Grant, Block Enforcement, Player Reports, Monthly Season & Account Deletion", async () => {
  const adminDb = testEnv.authenticatedContext("admin_uid_1", {
    email: "samirmallathakuriofficial@gmail.com",
    email_verified: true,
  }).firestore();
  const unverifiedAdminDb = testEnv.authenticatedContext("admin_unverified", {
    email: "samirmallathakuriofficial@gmail.com",
    email_verified: false,
  }).firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();

  const now = new Date(Date.now() - 2000);
  // Create Alice & Bob profiles with new optional playtime/season fields
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(
      validUserProfile(ALICE_UID, {
        totalPlayTimeSeconds: 180,
        sessionsPlayed: 3,
        onlineNow: true,
        lastActiveAt: now,
        seasonKey: "2026-12",
        seasonCarryoverTrophies: 420,
        blocked: false,
        blockedReason: "",
        accountStatus: "active",
      })
    )
  );
  await assertSucceeds(bobDb.collection("users").doc(BOB_UID).set(validUserProfile(BOB_UID)));

  // Monthly seasonKey on leaderboard
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(
      validEntry(ALICE_UID, { seasonKey: "2026-12" })
    )
  );

  // Admin can list users, leaderboard, rooms, tournaments; normal user & unverified admin CANNOT list all users
  await assertSucceeds(adminDb.collection("users").get());
  await assertSucceeds(adminDb.collection("leaderboard").get());
  await assertFails(bobDb.collection("users").get());
  await assertFails(unverifiedAdminDb.collection("users").get());

  // Verified admin grants +500 coins via atomic ADMIN_COIN_GRANT ledger
  const adminTx = "admin_grant_1";
  const grantBatch = adminDb.batch();
  grantBatch.set(
    adminDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(adminTx),
    validLedgerDoc(ALICE_UID, adminTx, "ADMIN_COIN_GRANT", 500, 250, { questId: "Contest Winner Bonus" })
  );
  grantBatch.update(adminDb.collection("users").doc(ALICE_UID), {
    coins: 750,
    lastLedgerTxId: adminTx,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(grantBatch.commit());

  // Non-admin Bob CANNOT grant ADMIN_COIN_GRANT to himself
  const badGrantTx = "admin_hack_1";
  const badGrant = bobDb.batch();
  badGrant.set(
    bobDb.collection("users").doc(BOB_UID).collection("coin_ledger").doc(badGrantTx),
    validLedgerDoc(BOB_UID, badGrantTx, "ADMIN_COIN_GRANT", 500, 250, { questId: "Hack" })
  );
  badGrant.update(bobDb.collection("users").doc(BOB_UID), {
    coins: 750,
    lastLedgerTxId: badGrantTx,
    updatedAt: new Date(Date.now() - 500),
  });
  await assertFails(badGrant.commit());

  // Player report: Alice reports Bob; self-report MUST fail; Alice cannot read other reports or tamper status
  const repId = "rep_test_001";
  await assertSucceeds(
    aliceDb.collection("player_reports").doc(repId).set({
      reportId: repId,
      reporterUid: ALICE_UID,
      reporterName: "Alice",
      reportedUid: BOB_UID,
      reportedName: "Bob",
      reason: "cheating",
      details: "Suspicious behavior in room",
      sourceContext: "leaderboard",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(
    aliceDb.collection("player_reports").doc("rep_self_001").set({
      reportId: "rep_self_001",
      reporterUid: ALICE_UID,
      reporterName: "Alice",
      reportedUid: ALICE_UID,
      reportedName: "Alice",
      reason: "other",
      details: "",
      sourceContext: "leaderboard",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );
  await assertFails(bobDb.collection("player_reports").doc(repId).get());
  await assertFails(
    aliceDb.collection("player_reports").doc(repId).update({
      status: "action_taken",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Admin reads reports, resolves report, and blocks Bob
  await assertSucceeds(adminDb.collection("player_reports").get());
  await assertSucceeds(
    adminDb.collection("player_reports").doc(repId).update({
      status: "action_taken",
      updatedAt: new Date(Date.now() - 200),
    })
  );
  await assertSucceeds(
    adminDb.collection("users").doc(BOB_UID).update({
      blocked: true,
      blockedReason: "Confirmed fair-play violation",
      updatedAt: new Date(Date.now() - 200),
    })
  );

  // Blocked Bob CANNOT unblock himself, create a room, or submit reports
  await assertFails(
    bobDb.collection("users").doc(BOB_UID).update({
      blocked: false,
      blockedReason: "",
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertFails(
    bobDb.collection("online_rooms").doc("BLKRM1").set(validRoom("BLKRM1", BOB_UID))
  );
  await assertFails(
    bobDb.collection("player_reports").doc("rep_bob_001").set({
      reportId: "rep_bob_001",
      reporterUid: BOB_UID,
      reporterName: "Bob",
      reportedUid: ALICE_UID,
      reportedName: "Alice",
      reason: "other",
      details: "Retaliation",
      sourceContext: "leaderboard",
      status: "open",
      createdAt: now,
      updatedAt: now,
    })
  );

  // Play Store compliance: Owner can soft-erase OR hard-delete own account, leaderboard, private doc & subcollections.
  // Cross-user deletes remain strictly forbidden.
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      accountStatus: "deleted",
      displayName: "Deleted Player",
      avatarId: 0,
      coins: 0,
      onlineNow: false,
      gamesPlayed: 0,
      gamesWon: 0,
      totalCaptures: 0,
      totalSixes: 0,
      totalPlayTimeSeconds: 0,
      sessionsPlayed: 0,
      equippedBoardTheme: "board_classic",
      equippedDiceTheme: "dice_ivory",
      equippedTokenStyle: "token_classic",
      equippedBadgeId: "",
      unlockedItems: [],
      unlockedBadges: [],
      updatedAt: new Date(Date.now() - 100),
    })
  );
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users_private").doc(ALICE_UID).delete());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).delete());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).delete());
});

test("Zero-Trust Season & Rewarded Ad SSV Lock: client SEASON_BONUS and AD_REWARD_CLAIM MUST FAIL", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  const now = new Date();
  const prevMonthDate = new Date(Date.UTC(now.getUTCFullYear(), now.getUTCMonth() - 1, 1));
  const pastSeason = `${prevMonthDate.getUTCFullYear()}-${String(prevMonthDate.getUTCMonth() + 1).padStart(2, "0")}`;

  // Client self-minting SEASON_BONUS MUST fail (backend-only seasonal settlement)
  const seasonTx = `season_${pastSeason}`;
  const seasonBatch = aliceDb.batch();
  seasonBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(seasonTx),
    validLedgerDoc(ALICE_UID, seasonTx, "SEASON_BONUS", 250, 250, {
      dayKey: pastSeason,
      questId: "trophies_1240",
    })
  );
  seasonBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 500,
    lastLedgerTxId: seasonTx,
    updatedAt: new Date(Date.now() - 400),
  });
  await assertFails(seasonBatch.commit());

  // Client self-minting AD_REWARD_CLAIM MUST fail (requires AdMob SSV callback)
  const today = todayDayKey();
  const adTx = `ad_${today}_1`;
  const adBatch = aliceDb.batch();
  adBatch.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc(adTx),
    validLedgerDoc(ALICE_UID, adTx, "AD_REWARD_CLAIM", 25, 250, {
      questId: "slot_1",
      dayKey: today,
    })
  );
  adBatch.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 275,
    lastLedgerTxId: adTx,
    updatedAt: new Date(Date.now() - 300),
  });
  await assertFails(adBatch.commit());
});

test("Paid Avatars (12..19) & New Category Skins: atomic shop purchase, equip ownership check, and leaderboard sync", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    await ctx.firestore().collection("users").doc(ALICE_UID).set(
      validUserProfile(ALICE_UID, { coins: 4000 })
    );
  });

  // Equipping paid avatarId 12 before unlocking MUST fail
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      avatarId: 12,
      updatedAt: new Date(Date.now() - 600),
    })
  );

  // Buying paid board_jade_dragon (820 -> 3180)
  const bBoard = aliceDb.batch();
  bBoard.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_jade_dragon_1"),
    validLedgerDoc(ALICE_UID, "shop_jade_dragon_1", "SHOP_PURCHASE", -820, 4000, { unlockedItem: "board_jade_dragon" })
  );
  bBoard.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 3180,
    unlockedItems: ["board_jade_dragon"],
    equippedBoardTheme: "board_jade_dragon",
    lastLedgerTxId: "shop_jade_dragon_1",
    updatedAt: new Date(Date.now() - 500),
  });
  await assertSucceeds(bBoard.commit());

  // Buying paid dice_obsidian_flame (720 -> 2460)
  const bDice = aliceDb.batch();
  bDice.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_obsidian_flame_1"),
    validLedgerDoc(ALICE_UID, "shop_obsidian_flame_1", "SHOP_PURCHASE", -720, 3180, { unlockedItem: "dice_obsidian_flame" })
  );
  bDice.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 2460,
    unlockedItems: ["board_jade_dragon", "dice_obsidian_flame"],
    equippedDiceTheme: "dice_obsidian_flame",
    lastLedgerTxId: "shop_obsidian_flame_1",
    updatedAt: new Date(Date.now() - 400),
  });
  await assertSucceeds(bDice.commit());

  // Buying paid token_samurai_helm (620 -> 1840)
  const bToken = aliceDb.batch();
  bToken.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_samurai_helm_1"),
    validLedgerDoc(ALICE_UID, "shop_samurai_helm_1", "SHOP_PURCHASE", -620, 2460, { unlockedItem: "token_samurai_helm" })
  );
  bToken.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1840,
    unlockedItems: ["board_jade_dragon", "dice_obsidian_flame", "token_samurai_helm"],
    equippedTokenStyle: "token_samurai_helm",
    lastLedgerTxId: "shop_samurai_helm_1",
    updatedAt: new Date(Date.now() - 300),
  });
  await assertSucceeds(bToken.commit());

  // Buying & equipping paid avatar_royal_dragon (500 -> 1340, avatarId -> 12)
  const bAvatar = aliceDb.batch();
  bAvatar.set(
    aliceDb.collection("users").doc(ALICE_UID).collection("coin_ledger").doc("shop_avatar_dragon_1"),
    validLedgerDoc(ALICE_UID, "shop_avatar_dragon_1", "SHOP_PURCHASE", -500, 1840, { unlockedItem: "avatar_royal_dragon" })
  );
  bAvatar.update(aliceDb.collection("users").doc(ALICE_UID), {
    coins: 1340,
    unlockedItems: ["board_jade_dragon", "dice_obsidian_flame", "token_samurai_helm", "avatar_royal_dragon"],
    avatarId: 12,
    lastLedgerTxId: "shop_avatar_dragon_1",
    updatedAt: new Date(Date.now() - 200),
  });
  await assertSucceeds(bAvatar.commit());

  // Leaderboard entry also permits avatarId 12
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(
      validEntry(ALICE_UID, { avatarId: 12 })
    )
  );
});

test("Backend-Only Admin Verification, Private Country, Trophy History, Ad Analytics, CoC Seasons & Audit Logs", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID, {
    email: "alice@example.com",
    email_verified: true,
  }).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID, {
    email: "bob@example.com",
    email_verified: true,
  }).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID, {
    email: "charlie@example.com",
    email_verified: true,
  }).firestore();
  const operatorUid = "backend_operator_99";
  const operatorDb = testEnv.authenticatedContext(operatorUid, {
    email: "ops@example.com",
    email_verified: true,
  }).firestore();
  const unauthDb = testEnv.unauthenticatedContext().firestore();

  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  // Players CANNOT tamper with server-protected profile fields (playerValue, adRestriction, ad totals, country)
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      playerValue: { score: 99999 },
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      totalAdsWatched: 99,
      totalAdRewardCoins: 9999,
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      adRestriction: { active: false, startAtMs: 0, endAtMs: 0 },
      updatedAt: new Date(Date.now() - 400),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      country: "JP",
      updatedAt: new Date(Date.now() - 400),
    })
  );

  // Bob cannot self-grant operator status or probe /admin_meta/operator_access
  await assertFails(bobDb.collection("admin_operators").doc(BOB_UID).set({ active: true }));
  await assertFails(bobDb.collection("admin_meta").doc("operator_access").get());
  await assertFails(unauthDb.collection("admin_meta").doc("operator_access").get());

  const now = new Date(Date.now() - 1000);
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("admin_operators").doc(operatorUid).set({ active: true });
    await db.collection("admin_meta").doc("operator_access").set({ enabled: true, updatedAt: now });
    await db.collection("users_private").doc(ALICE_UID).set({
      countryCode: "NP",
      countryName: "Nepal",
      countrySource: "header",
      updatedAt: now,
    });
    await db.collection("users").doc(ALICE_UID).collection("trophy_history").doc("th_1").set({
      histId: "th_1",
      delta: 50,
      trophiesBefore: 100,
      trophiesAfter: 150,
      reason: "Tournament bonus",
      adminUid: operatorUid,
      createdAtMs: Date.now(),
    });
    await db.collection("users").doc(ALICE_UID).collection("ad_events").doc("tx_1").set({
      txId: "tx_1",
      placement: "shop_rewarded",
      coinsGranted: 25,
      createdAtMs: Date.now(),
    });
    await db.collection("ad_events").doc("tx_1").set({
      txId: "tx_1",
      uid: ALICE_UID,
      coinsGranted: 25,
      createdAtMs: Date.now(),
    });
    await db.collection("seasons").doc("2026-11").set({
      seasonKey: "2026-11",
      settled: true,
      top3: [{ uid: ALICE_UID, rank: 1, coins: 10000 }],
    });
    await db.collection("seasons").doc("2026-11").collection("rankings").doc(ALICE_UID).set({
      uid: ALICE_UID,
      rank: 1,
      trophiesBeforeReset: 4200,
      trophiesAfterReset: 3100,
      rewardCoins: 10000,
    });
    await db.collection("admin_audit_logs").doc("log_1").set({
      action: "ADJUST_TROPHIES",
      adminUid: operatorUid,
      targetUid: ALICE_UID,
      createdAtMs: Date.now(),
    });
  });

  // Backend-provisioned operator can read admin collections and private country
  await assertSucceeds(operatorDb.collection("admin_meta").doc("operator_access").get());
  await assertSucceeds(operatorDb.collection("users").get());
  await assertSucceeds(operatorDb.collection("users_private").doc(ALICE_UID).get());
  await assertSucceeds(operatorDb.collection("ad_events").get());
  await assertSucceeds(operatorDb.collection("admin_audit_logs").get());

  // Normal user (even owner Alice!) CANNOT read or write users_private/{uid}, ad_events, or admin_audit_logs
  await assertFails(aliceDb.collection("users_private").doc(ALICE_UID).get());
  await assertFails(aliceDb.collection("users_private").doc(ALICE_UID).set({ countryCode: "US" }));
  await assertFails(operatorDb.collection("users_private").doc(ALICE_UID).set({ countryCode: "US" }));
  await assertFails(aliceDb.collection("ad_events").doc("tx_1").get());
  await assertFails(aliceDb.collection("admin_audit_logs").doc("log_1").get());

  // Owner & Admin can read trophy_history and user ad_events; NO client can tamper/write them
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("trophy_history").get());
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("ad_events").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("trophy_history").get());
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("trophy_history").doc("th_fake").set({ delta: 999 })
  );

  // Seasons & archived rankings are readable by signed-in players, unwritable by any client
  await assertSucceeds(aliceDb.collection("seasons").doc("2026-11").get());
  await assertSucceeds(aliceDb.collection("seasons").doc("2026-11").collection("rankings").get());
  await assertFails(unauthDb.collection("seasons").doc("2026-11").get());
  await assertFails(operatorDb.collection("seasons").doc("2026-11").set({ settled: false }));

  // Ad placement config supports popup/multiplier toggles + rejects invalid multipliers
  const adPayload = {
    adsEnabled: true,
    rewardedCoinsEnabled: true,
    backNavInterstitialEnabled: true,
    winMultiplierPopupEnabled: true,
    offlineComebackEnabled: true,
    winRewardMultiplier: 1.5,
    rewardedAdUnitId: "ca-app-pub-3940256099942544/5224354917",
    interstitialAdUnitId: "ca-app-pub-3940256099942544/1033173712",
    updatedAt: new Date(Date.now() - 300),
  };
  await assertFails(bobDb.collection("app_config").doc("ad_placements").set(adPayload));
  await assertSucceeds(operatorDb.collection("app_config").doc("ad_placements").set(adPayload));
  await assertFails(
    operatorDb.collection("app_config").doc("ad_placements").set({ ...adPayload, winRewardMultiplier: 5.0 })
  );

  // CoC season_config validation (max 10,000 coins)
  const validSeasonCfg = {
    firstPlaceCoins: 10000,
    secondPlaceCoins: 5000,
    thirdPlaceCoins: 1000,
    resetFloorTrophies: 2000,
    retentionPercent: 50,
    maxCarryoverTrophies: 4500,
  };
  await assertFails(bobDb.collection("app_config").doc("season_config").set(validSeasonCfg));
  await assertSucceeds(operatorDb.collection("app_config").doc("season_config").set(validSeasonCfg));
  await assertFails(
    operatorDb.collection("app_config").doc("season_config").set({ ...validSeasonCfg, firstPlaceCoins: 50000 })
  );

  // Players & guests can read ad_placements & season_config
  await assertSucceeds(bobDb.collection("app_config").doc("ad_placements").get());
  await assertSucceeds(unauthDb.collection("app_config").doc("ad_placements").get());
  await assertSucceeds(bobDb.collection("app_config").doc("season_config").get());
  await assertFails(bobDb.collection("app_config").get());

  // LiveOps announcement banner: public readable, admin writable, non-admin denied
  const validBanner = {
    enabled: true,
    title: "Royal Weekend",
    message: "Double Coin Cup rewards all weekend!",
    severity: "event",
    ctaLabel: "Play Online",
    ctaTarget: "online_lobby",
  };
  await assertFails(bobDb.collection("app_config").doc("liveops_banner").set(validBanner));
  await assertSucceeds(operatorDb.collection("app_config").doc("liveops_banner").set(validBanner));
  await assertSucceeds(unauthDb.collection("app_config").doc("liveops_banner").get());
  await assertFails(
    operatorDb.collection("app_config").doc("liveops_banner").set({ ...validBanner, severity: "invalid_sev" })
  );

  // Seed LiveOps notifications, inbox, friends, requests, room invites, and room quick chat
  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("global_notifications").doc("gn_1").set({
      id: "gn_1",
      scope: "global",
      title: "Season 12 Live",
      body: "Compete for 10,000 coins!",
      category: "news",
      active: true,
      createdAtMs: Date.now(),
    });
    await db.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").set({
      id: "in_1",
      scope: "targeted",
      targetUid: ALICE_UID,
      title: "Welcome",
      body: "Enjoy Ludo Royale!",
      category: "news",
      read: false,
      readAtMs: 0,
      createdAtMs: Date.now(),
    });
    await db.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({
      uid: BOB_UID,
      displayName: "Bob",
      trophies: 1200,
    });
    await db.collection("friend_requests").doc(`${ALICE_UID}_${BOB_UID}`).set({
      id: `${ALICE_UID}_${BOB_UID}`,
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
    });
    await db.collection("room_invites").doc("inv_1").set({
      id: "inv_1",
      roomCode: "RM4455",
      fromUid: ALICE_UID,
      toUid: BOB_UID,
      participantUids: [ALICE_UID, BOB_UID],
      status: "pending",
    });
    await db.collection("online_rooms").doc("RM4455").set(validRoom("RM4455", ALICE_UID, {
      memberUids: [ALICE_UID, BOB_UID],
    }));
    await db.collection("online_rooms").doc("RM4455").collection("chat_events").doc("chat_1").set({
      id: "chat_1",
      roomId: "RM4455",
      memberUids: [ALICE_UID, BOB_UID],
      senderUid: ALICE_UID,
      presetId: "nice_roll",
      kind: "CHAT",
      label: "Nice roll!",
    });
  });

  // global_notifications: signed-in read allowed, client write denied
  await assertSucceeds(aliceDb.collection("global_notifications").doc("gn_1").get());
  await assertFails(unauthDb.collection("global_notifications").doc("gn_1").get());
  await assertFails(operatorDb.collection("global_notifications").doc("gn_2").set({ title: "Hack" }));

  // users/{uid}/inbox: owner read & mark read allowed; tampering or cross-user access denied
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").get());
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").update({ read: true, readAtMs: 123456 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inbox").doc("in_1").update({ title: "Tampered", read: true, readAtMs: 123456 })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).collection("inbox").doc("in_fake").set({ title: "Fake" })
  );

  // Friends, requests, room invites: participant/owner read only, zero direct client writes
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).get());
  await assertFails(charlieDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).get());
  await assertFails(aliceDb.collection("users").doc(ALICE_UID).collection("friends").doc(BOB_UID).set({ uid: BOB_UID }));

  await assertSucceeds(bobDb.collection("friend_requests").doc(`${ALICE_UID}_${BOB_UID}`).get());
  await assertFails(charlieDb.collection("friend_requests").doc(`${ALICE_UID}_${BOB_UID}`).get());
  await assertFails(aliceDb.collection("friend_requests").doc("fake_req").set({ fromUid: ALICE_UID }));

  await assertSucceeds(bobDb.collection("room_invites").doc("inv_1").get());
  await assertFails(charlieDb.collection("room_invites").doc("inv_1").get());
  await assertFails(aliceDb.collection("room_invites").doc("inv_fake").set({ roomCode: "RM4455" }));

  // Room chat_events: member read allowed, non-member read denied, client write denied
  await assertSucceeds(bobDb.collection("online_rooms").doc("RM4455").collection("chat_events").doc("chat_1").get());
  await assertFails(charlieDb.collection("online_rooms").doc("RM4455").collection("chat_events").doc("chat_1").get());
  await assertFails(
    aliceDb.collection("online_rooms").doc("RM4455").collection("chat_events").doc("chat_fake").set({ presetId: "nice_roll" })
  );
});

test("Clubs: signed-in read on club & members, member-only read on messages, zero direct client writes", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  await testEnv.withSecurityRulesDisabled(async (ctx) => {
    const db = ctx.firestore();
    await db.collection("clubs").doc("clb_test1").set({
      id: "clb_test1",
      name: "Royal Aces",
      tag: "ACES",
      leaderUid: ALICE_UID,
      memberUids: [ALICE_UID],
      memberCount: 1,
    });
    await db.collection("clubs").doc("clb_test1").collection("members").doc(ALICE_UID).set({
      uid: ALICE_UID,
      displayName: "Alice",
      role: "LEADER",
    });
    await db.collection("clubs").doc("clb_test1").collection("messages").doc("msg_1").set({
      id: "msg_1",
      clubId: "clb_test1",
      senderUid: ALICE_UID,
      text: "Hello club!",
      createdAtMs: Date.now(),
    });
  });

  // Unauthenticated reads denied
  await assertFails(unauthDb.collection("clubs").doc("clb_test1").get());
  await assertFails(unauthDb.collection("clubs").doc("clb_test1").collection("members").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("clubs").doc("clb_test1").collection("messages").doc("msg_1").get());

  // Signed-in reads allowed for club summary & roster; messages restricted to club members
  await assertSucceeds(aliceDb.collection("clubs").doc("clb_test1").get());
  await assertSucceeds(charlieDb.collection("clubs").doc("clb_test1").get());
  await assertSucceeds(charlieDb.collection("clubs").doc("clb_test1").collection("members").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("clubs").doc("clb_test1").collection("messages").doc("msg_1").get());
  await assertFails(charlieDb.collection("clubs").doc("clb_test1").collection("messages").doc("msg_1").get());

  // Direct client writes strictly denied
  await assertFails(aliceDb.collection("clubs").doc("clb_fake").set({ name: "Fake" }));
  await assertFails(aliceDb.collection("clubs").doc("clb_test1").collection("members").doc(CHARLIE_UID).set({ uid: CHARLIE_UID }));
  await assertFails(aliceDb.collection("clubs").doc("clb_test1").collection("messages").doc("msg_fake").set({ text: "Tamper" }));
});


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

const [emulatorHost, emulatorPortStr] = (process.env.FIRESTORE_EMULATOR_HOST || "127.0.0.1:8085").split(":");
const emulatorPort = parseInt(emulatorPortStr, 10);

function validEntry(uid, overrides = {}) {
  const now = new Date(Date.now() - 2000);
  return {
    userId: uid,
    displayName: "Player 1",
    avatarId: 0,
    trophies: 120,
    leagueTitle: "Bronze I",
    leagueFamily: "BRONZE",
    wins: 2,
    gamesPlayed: 4,
    totalCaptures: 8,
    bestStreak: 2,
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
    matchMode: "quick",
    publicRoom: true,
    publicListing: true,
    maxPlayers: 4,
    hostColor: "RED",
    memberUids: [hostUid],
    members: [{ uid: hostUid, name: "Alice", avatarId: 0, color: "RED" }],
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

test("Unauthenticated user: cannot read or write leaderboard or online_rooms", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  await assertFails(
    unauthDb.collection("leaderboard").where("trophies", ">=", 0).orderBy("trophies", "desc").limit(50).get()
  );
  await assertFails(
    unauthDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID))
  );
  await assertFails(
    unauthDb.collection("online_rooms").where("publicListing", "==", true).get()
  );
  await assertFails(
    unauthDb.collection("online_rooms").doc("LUDO7K").set(validRoom("LUDO7K", ALICE_UID))
  );
});

test("Leaderboard: valid create, partial update, filtered list, and security bounds", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID)));
  await assertSucceeds(
    aliceDb.collection("leaderboard").doc(ALICE_UID).update({
      displayName: "Grandmaster",
      avatarId: 3,
      trophies: 420,
      leagueTitle: "Gold III",
      leagueFamily: "GOLD",
      wins: 8,
      gamesPlayed: 12,
      totalCaptures: 24,
      bestStreak: 5,
      updatedAt: new Date(Date.now() - 1000),
    })
  );
  await assertSucceeds(
    aliceDb.collection("leaderboard").where("trophies", ">=", 0).orderBy("trophies", "desc").limit(50).get()
  );
  await assertFails(aliceDb.collection("leaderboard").get());
  await assertFails(
    aliceDb.collection("leaderboard").doc(ALICE_UID).set(validEntry(ALICE_UID, { isAdmin: true }))
  );
});

test("OnlineRoom: create, public list, join, host config, start, event sync, and terminal lock", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();
  const charlieDb = testEnv.authenticatedContext(CHARLIE_UID).firestore();

  const roomCode = "K7M9P2";
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).set(validRoom(roomCode, ALICE_UID))
  );

  // Public waiting room appears in filtered query; unfiltered list query must fail
  await assertSucceeds(
    bobDb.collection("online_rooms").where("publicListing", "==", true).get()
  );
  await assertFails(bobDb.collection("online_rooms").get());

  // Bob joins waiting room
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).update({
      memberUids: [ALICE_UID, BOB_UID],
      members: [
        { uid: ALICE_UID, name: "Alice", avatarId: 0, color: "RED" },
        { uid: BOB_UID, name: "Bob", avatarId: 2, color: "GREEN" },
      ],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Host starts the match (status playing, publicListing false)
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "playing",
      publicListing: false,
      members: [
        { uid: ALICE_UID, name: "Alice", avatarId: 0, color: "RED" },
        { uid: BOB_UID, name: "Bob", avatarId: 2, color: "GREEN" },
      ],
      seq: 0,
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Non-member Charlie cannot read playing room or write events
  await assertFails(charlieDb.collection("online_rooms").doc(roomCode).get());
  await assertFails(
    charlieDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_bad").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], CHARLIE_UID, "ACTION_ROLL")
    )
  );

  // Guest Bob can submit ACTION_ROLL, but CANNOT spoof ROLL_RESULT
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").doc("act_1").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], BOB_UID, "ACTION_ROLL", { playerColor: "GREEN" })
    )
  );
  await assertFails(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], BOB_UID, "ROLL_RESULT", { playerColor: "GREEN", diceValues: [6] })
    )
  );

  // Host Alice broadcasts authoritative ROLL_RESULT
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").set(
      validEvent(roomCode, [ALICE_UID, BOB_UID], ALICE_UID, "ROLL_RESULT", { playerColor: "GREEN", diceValues: [6] })
    )
  );

  // Members can list room events scoped by memberUids; unfiltered list must fail
  await assertSucceeds(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").where("memberUids", "array-contains", BOB_UID).get()
  );
  await assertFails(
    bobDb.collection("online_rooms").doc(roomCode).collection("events").get()
  );

  // Events are immutable (cannot update or delete)
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").update({ diceValues: [1] })
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).collection("events").doc("evt_0").delete()
  );

  // Host marks room finished (terminal state) -> subsequent updates must be rejected
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "finished",
      publicListing: false,
      winnerUids: [ALICE_UID],
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(roomCode).update({
      status: "playing",
      winnerUids: [BOB_UID],
      updatedAt: new Date(Date.now() - 200),
    })
  );
});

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
    unlockedItems: ["board_classic", "dice_ivory", "token_classic"],
    unlockedBadges: [],
    dailyQuestStreak: 0,
    createdAt: now,
    updatedAt: now,
    ...overrides,
  };
}

test("Users profile & game data: newly signed-up user can check, create, read, list own, and update; cross-user & escalation fail", async () => {
  const unauthDb = testEnv.unauthenticatedContext().firestore();
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  // Unauthenticated reads/writes must fail
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).get());
  await assertFails(unauthDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));

  // Newly signed-up Alice can check non-existent /users/{uid} and /leaderboard/{uid} before creating them
  const emptyUserSnap = await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  if (emptyUserSnap.exists) throw new Error("Expected empty user snapshot");
  const emptyRankSnap = await assertSucceeds(aliceDb.collection("leaderboard").doc(ALICE_UID).get());
  if (emptyRankSnap.exists) throw new Error("Expected empty leaderboard snapshot");
  const emptyRoomSnap = await assertSucceeds(aliceDb.collection("online_rooms").doc("NEW99A").get());
  if (emptyRoomSnap.exists) throw new Error("Expected empty room snapshot");

  // Alice creates her initial profile & game data on sign-up (including extended avatarId 11)
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID, { avatarId: 11 }))
  );

  // Alice reads back her own profile & queries her own filtered user doc
  await assertSucceeds(aliceDb.collection("users").doc(ALICE_UID).get());
  await assertSucceeds(aliceDb.collection("users").where("userId", "==", ALICE_UID).get());
  await assertFails(aliceDb.collection("users").get());

  // Alice updates mutable game data while preserving createdAt and userId
  await assertSucceeds(
    aliceDb.collection("users").doc(ALICE_UID).update({
      displayName: "Royale Queen",
      coins: 390,
      gamesPlayed: 2,
      gamesWon: 1,
      equippedDiceTheme: "dice_emerald_gem",
      unlockedItems: ["board_classic", "dice_ivory", "dice_emerald_gem", "token_classic"],
      updatedAt: new Date(Date.now() - 1000),
    })
  );

  // Reject ghost fields, immutable createdAt mutation, negative coins, or cross-user access
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      createdAt: new Date(Date.now() - 500),
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      coins: -10,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(
    aliceDb.collection("users").doc(ALICE_UID).update({
      isAdmin: true,
      updatedAt: new Date(Date.now() - 500),
    })
  );
  await assertFails(bobDb.collection("users").doc(ALICE_UID).get());
  await assertFails(bobDb.collection("users").doc(ALICE_UID).set(validUserProfile(ALICE_UID)));
  await assertFails(bobDb.collection("users").doc(ALICE_UID).update({ coins: 99999, updatedAt: new Date(Date.now() - 500) }));
});

test("Private room: hidden from public list query, direct code lookup allowed while waiting", async () => {
  const aliceDb = testEnv.authenticatedContext(ALICE_UID).firestore();
  const bobDb = testEnv.authenticatedContext(BOB_UID).firestore();

  const roomCode = "PRV88A";
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(roomCode).set(
      validRoom(roomCode, ALICE_UID, { publicRoom: false, publicListing: false })
    )
  );

  // Bob can directly look up waiting private room by code, but cannot spoof host listing query
  await assertSucceeds(bobDb.collection("online_rooms").doc(roomCode).get());
  await assertFails(
    bobDb.collection("online_rooms").where("publicListing", "==", false).get()
  );

  // Invalid matchMode or attempting to flip friends -> quick mid-lobby must fail
  await assertFails(
    aliceDb.collection("online_rooms").doc("BADM01").set(
      validRoom("BADM01", ALICE_UID, { matchMode: "custom" })
    )
  );
  const friendCode = "FRD99B";
  await assertSucceeds(
    aliceDb.collection("online_rooms").doc(friendCode).set(
      validRoom(friendCode, ALICE_UID, { matchMode: "friends" })
    )
  );
  await assertFails(
    aliceDb.collection("online_rooms").doc(friendCode).update({
      matchMode: "quick",
      updatedAt: new Date(Date.now() - 500),
    })
  );
});

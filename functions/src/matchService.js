"use strict";

const crypto = require("node:crypto");
const {
  DAILY_MISSIONS,
  GRAND_CHEST,
  ACHIEVEMENTS,
  RANK_REWARDS,
  STARTER_FREE_ITEMS,
  BOT_BACKFILL_WAIT_MS,
  RECONNECT_GRACE_WINDOW_MS,
  QUICK_CHAT_COOLDOWN_MS,
  QUICK_CHAT_PRESETS,
  currentUtcDayKey,
  currentUtcSeasonKey,
  tierForTrophies,
} = require("./constants");
const {
  buildInitialStateFromRoom,
  refreshTurnDeadline,
  applyRoll,
  applySelectDie,
  applyMove,
  applySkip,
  applyForfeitOrLeave,
  applyTurnTimeout,
  chooseBotMove,
  buildRoomSettlement,
  evaluateQuickMatchCoins,
} = require("./ludoEngine");
const { calculatePlayerValue } = require("./playerValue");

function randomUuid() {
  return crypto.randomUUID();
}

const VALID_DAY_KEY_RE = /^20[2-9][0-9]-(0[1-9]|1[0-2])-(0[1-9]|[12][0-9]|3[01])$/;
const VALID_TOURNEY_ID_RE = /^[A-Z0-9_-]{3,40}$/;

function assertActivePlayerProfile(uData) {
  if (!uData || uData.accountStatus === "deleted") {
    throw new Error("Player account not found or deleted.");
  }
  if (uData.blocked === true) {
    throw new Error("PERMISSION_DENIED: Account is blocked from claiming rewards.");
  }
}

function assertValidDayKey(dayKey, nowMs = Date.now()) {
  const clean = String(dayKey || "").trim();
  if (!VALID_DAY_KEY_RE.test(clean)) {
    throw new Error(`Invalid dayKey format: ${clean}`);
  }
  const todayUtc = currentUtcDayKey(nowMs);
  const yesterdayUtc = currentUtcDayKey(nowMs - 86_400_000);
  if (clean !== todayUtc && clean !== yesterdayUtc) {
    throw new Error(`Invalid dayKey (${clean}): only today or yesterday (UTC) is accepted.`);
  }
  return clean;
}

function advanceBotTurnsInTx({ state, events, rngIntFn }) {
  let current = state;
  let guard = 0;
  while (current.phase !== "FINISHED" && guard < 24) {
    guard += 1;
    const active = current.players.find((p) => p.color === current.currentTurnColor);
    if (!active || !active.isBot) break;

    if (current.phase === "WAITING_FOR_ROLL") {
      const res = applyRoll(current, "", rngIntFn, { allowBot: true });
      current = res.state;
      events.push(res.event);
    } else if (current.phase === "CHOOSING_DIE" || current.phase === "CHOOSING_TOKEN") {
      const move = chooseBotMove(current);
      if (move) {
        const res = applyMove(current, "", move, { allowBot: true });
        current = res.state;
        events.push(res.event);
      } else {
        const res = applySkip(current, "", { allowBot: true });
        current = res.state;
        events.push(res.event);
      }
    } else {
      break;
    }
  }
  return current;
}

/**
 * Transitions a waiting room to playing with initial authoritative engine state.
 * Quick/random rooms can optionally auto-fill empty seats with bots after 20s.
 */
async function startOnlineMatch(db, uid, { roomCode, backfillBots = false, rngIntFn, nowMs = Date.now() }) {
  const code = String(roomCode || "").trim().toUpperCase();
  const roomRef = db.collection("online_rooms").doc(code);
  const stateRef = roomRef.collection("server_state").doc("current");

  return db.runTransaction(async (tx) => {
    const snap = await tx.get(roomRef);
    if (!snap.exists) throw new Error("Room not found.");
    const room = snap.data() || {};
    if (room.hostUid !== uid) throw new Error("Only the host can start this room.");
    if (room.status !== "waiting") throw new Error(`Room is already ${room.status}.`);
    const memberUids = Array.isArray(room.memberUids) ? room.memberUids : [];
    const maxPlayers = Math.min(4, Math.max(2, Number(room.maxPlayers || 2)));
    const isQuickMatch = room.matchMode === "random" || room.matchMode === "quick";
    const createdMs = Number(
      room.createdAtMs ||
        (room.createdAt && typeof room.createdAt.toMillis === "function" ? room.createdAt.toMillis() : 0) ||
        nowMs
    );

    if (backfillBots) {
      if (!isQuickMatch) {
        throw new Error("Bot backfill is only enabled for quick matchmaking rooms.");
      }
      if (memberUids.length < 1) {
        throw new Error("At least 1 player is required in the room.");
      }
      const waitedMs = Math.max(0, nowMs - createdMs);
      if (waitedMs < BOT_BACKFILL_WAIT_MS) {
        const remainingSec = Math.ceil((BOT_BACKFILL_WAIT_MS - waitedMs) / 1000);
        throw new Error(`Quick match bot backfill unlocks after 20s (${remainingSec}s remaining).`);
      }
    } else if (memberUids.length < 2) {
      throw new Error("At least 2 players are required to start an online match.");
    }

    const botCount = Math.max(0, Math.max(memberUids.length, maxPlayers) - memberUids.length);
    const initialState = buildInitialStateFromRoom({ ...room, roomCode: code }, nowMs);
    const eventsToWrite = [
      {
        kind: "MATCH_STARTED",
        senderUid: uid,
        playerColor: initialState.currentTurnColor,
        seq: initialState.seq,
        diceValues: [],
        dieIndex: 0,
        tokenId: 0,
        promotionName: "",
      },
    ];
    const finalState = refreshTurnDeadline(
      advanceBotTurnsInTx({
        state: initialState,
        events: eventsToWrite,
        rngIntFn,
      }),
      nowMs
    );

    const presenceByUid = {};
    for (const mUid of memberUids) {
      presenceByUid[mUid] = nowMs;
    }

    tx.set(stateRef, finalState);
    tx.update(roomRef, {
      status: "playing",
      publicListing: false,
      seq: finalState.seq,
      botCount,
      botBackfillUsed: Boolean(backfillBots && botCount > 0),
      presenceByUid,
      graceDeadlineByUid: {},
      disconnectedUids: [],
      turnStartedAtMs: finalState.turnStartedAtMs || 0,
      turnDeadlineMs: finalState.turnDeadlineMs || 0,
      missedTurnsByUid: finalState.missedTurnsByUid || {},
      afkConvertedUids: finalState.afkConvertedUids || [],
      updatedAtMs: nowMs,
    });

    for (const ev of eventsToWrite) {
      const eventId = `ev_${String(ev.seq).padStart(4, "0")}_${randomUuid().slice(0, 6)}`;
      tx.set(roomRef.collection("events").doc(eventId), {
        roomId: code,
        memberUids,
        senderUid: ev.senderUid,
        kind: ev.kind,
        playerColor: ev.playerColor,
        seq: ev.seq,
        diceValues: ev.diceValues || [],
        dieIndex: ev.dieIndex ?? 0,
        tokenId: ev.tokenId ?? 0,
        promotionName: ev.promotionName || "",
        createdAtMs: nowMs,
      });
    }
    return { roomCode: code, state: finalState, botCount };
  });
}

async function applySettlementInTransaction({ tx, db, roomRef, room, nextState, nowMs }) {
  const settlement = buildRoomSettlement(room, nextState, nowMs);
  const memberUids = Array.isArray(room.memberUids) ? room.memberUids : [];
  const isRankedQuick = room.matchMode === "random" || room.matchMode === "quick";
  const seasonKey = currentUtcSeasonKey(nowMs);

  const userRefs = new Map();
  const lbRefs = new Map();
  const ledgerRefs = new Map();
  const userSnaps = new Map();
  const lbSnaps = new Map();
  const ledgerSnaps = new Map();

  for (const mUid of memberUids) {
    const uRef = db.collection("users").doc(mUid);
    const lRef = db.collection("leaderboard").doc(mUid);
    const cRef = uRef.collection("coin_ledger").doc(`match_${room.roomCode || roomRef.id}`);
    userRefs.set(mUid, uRef);
    lbRefs.set(mUid, lRef);
    ledgerRefs.set(mUid, cRef);
    userSnaps.set(mUid, await tx.get(uRef));
    lbSnaps.set(mUid, await tx.get(lRef));
    ledgerSnaps.set(mUid, await tx.get(cRef));
  }

  let tourneyRef = null;
  let tourneySnap = null;
  if (room.matchMode === "tournament" && room.tournamentId) {
    tourneyRef = db.collection("online_tournaments").doc(String(room.tournamentId));
    tourneySnap = await tx.get(tourneyRef);
  }

  tx.update(roomRef, {
    ...settlement,
    seq: nextState.seq,
    turnStartedAtMs: 0,
    turnDeadlineMs: 0,
    missedTurnsByUid: nextState.missedTurnsByUid || room.missedTurnsByUid || {},
    afkConvertedUids: nextState.afkConvertedUids || room.afkConvertedUids || [],
    updatedAtMs: nowMs,
  });

  const coinPayoutsByUid = {};

  for (const mUid of memberUids) {
    const uSnap = userSnaps.get(mUid);
    const lSnap = lbSnaps.get(mUid);
    const uData = uSnap && uSnap.exists ? uSnap.data() || {} : {};
    const lData = lSnap && lSnap.exists ? lSnap.data() || {} : {};
    const summary = settlement.actionSummaryByUid[mUid] || { sixes: 0, captures: 0, homes: 0 };
    const isWinner = settlement.winnerUids.includes(mUid);
    const rankIdx = settlement.standingsUids.indexOf(mUid);
    const rank = rankIdx >= 0 ? rankIdx + 1 : 4;
    const isPodium = rank === 2 || rank === 3;

    // Leaderboard trophy / streak update for ranked matches
    const prevTrophies = Math.max(0, Number(lData.trophies || 0));
    const prevWins = Math.max(0, Number(lData.wins || 0));
    const prevGames = Math.max(0, Number(lData.gamesPlayed || 0));
    const prevCaptures = Math.max(0, Number(lData.totalCaptures || 0));
    const prevBestStreak = Math.max(0, Number(lData.bestStreak || 0));
    const prevCurrentStreak = Math.max(0, Number(lData.currentStreak || 0));

    let nextTrophies = prevTrophies;
    let nextWins = prevWins;
    let nextGames = prevGames;
    let nextCaptures = prevCaptures;
    let nextCurrentStreak = prevCurrentStreak;
    let nextBestStreak = prevBestStreak;

    if (isRankedQuick) {
      const nextStreak = isWinner ? prevCurrentStreak + 1 : 0;
      nextCurrentStreak = nextStreak;
      nextBestStreak = Math.max(prevBestStreak, nextStreak);
      nextWins = prevWins + (isWinner ? 1 : 0);
      nextGames = prevGames + 1;
      nextCaptures = prevCaptures + Number(summary.captures || 0);
      const streakBonus = isWinner && nextStreak > prevBestStreak ? 15 : 0;
      const trophyDelta =
        10 +
        (isWinner ? 40 : 0) +
        (isPodium ? 12 : 0) +
        Number(summary.captures || 0) * 4 +
        streakBonus;
      nextTrophies = prevTrophies + trophyDelta;

      const tier = tierForTrophies(nextTrophies);
      const memberMeta = (room.members || []).find((m) => m.uid === mUid) || {};
      tx.set(
        lbRefs.get(mUid),
        {
          userId: mUid,
          displayName: String(uData.displayName || memberMeta.name || lData.displayName || "Player"),
          avatarId: Number(uData.avatarId ?? memberMeta.avatarId ?? lData.avatarId ?? 0),
          trophies: nextTrophies,
          leagueTitle: tier.title,
          leagueFamily: tier.family,
          wins: nextWins,
          gamesPlayed: nextGames,
          totalCaptures: nextCaptures,
          currentStreak: nextCurrentStreak,
          bestStreak: nextBestStreak,
          seasonKey,
          createdAtMs: lData.createdAtMs || nowMs,
          updatedAtMs: nowMs,
        },
        { merge: true }
      );
    }

    if (uSnap && uSnap.exists && uData.accountStatus !== "deleted") {
      const beforeCoins = Math.max(0, Number(uData.coins || 0));
      let addedCoins = 0;
      const breakdown = isRankedQuick ? evaluateQuickMatchCoins(settlement, mUid) : { totalCoins: 0 };
      const ledgerSnap = ledgerSnaps.get(mUid);
      if (isRankedQuick && breakdown.totalCoins > 0 && !(ledgerSnap && ledgerSnap.exists)) {
        addedCoins = breakdown.totalCoins;
        const afterCoins = Math.min(10_000_000, beforeCoins + addedCoins);
        const txId = `match_${room.roomCode || roomRef.id}`;
        tx.set(ledgerRefs.get(mUid), {
          txId,
          userId: mUid,
          type: "RANDOM_MATCH_REWARD",
          delta: addedCoins,
          balanceBefore: beforeCoins,
          balanceAfter: afterCoins,
          unlockedItem: "",
          unlockedBadge: "",
          roomId: room.roomCode || roomRef.id,
          tourneyId: "",
          questId: "",
          dayKey: settlement.dayKey,
          proofRoomIds: [room.roomCode || roomRef.id],
          createdAtMs: nowMs,
        });
      }
      coinPayoutsByUid[mUid] = breakdown;

      const updatedUserForValue = {
        ...uData,
        coins: Math.min(10_000_000, beforeCoins + addedCoins),
        gamesPlayed: Math.max(0, Number(uData.gamesPlayed || 0)) + 1,
        gamesWon: Math.max(0, Number(uData.gamesWon || 0)) + (isWinner ? 1 : 0),
        totalCaptures: Math.max(0, Number(uData.totalCaptures || 0)) + Number(summary.captures || 0),
        totalSixes: Math.max(0, Number(uData.totalSixes || 0)) + Number(summary.sixes || 0),
      };
      const updatedLbForValue = {
        trophies: nextTrophies,
        wins: nextWins,
        gamesPlayed: nextGames,
        totalCaptures: nextCaptures,
        bestStreak: nextBestStreak,
      };
      const playerValue = calculatePlayerValue(updatedUserForValue, updatedLbForValue);

      tx.update(userRefs.get(mUid), {
        coins: updatedUserForValue.coins,
        gamesPlayed: updatedUserForValue.gamesPlayed,
        gamesWon: updatedUserForValue.gamesWon,
        totalCaptures: updatedUserForValue.totalCaptures,
        totalSixes: updatedUserForValue.totalSixes,
        playerValue,
        ...(addedCoins > 0 ? { lastLedgerTxId: `match_${room.roomCode || roomRef.id}` } : {}),
        updatedAtMs: nowMs,
      });
    }
  }

  // Advance tournament bracket atomically when a tournament room finishes
  if (tourneyRef && tourneySnap && tourneySnap.exists && settlement.winnerUids.length > 0) {
    const tourney = tourneySnap.data() || {};
    const matchId = String(room.tournamentMatchId || "");
    const matches = Array.isArray(tourney.matches) ? structuredClone(tourney.matches) : [];
    const target = matches.find((m) => m.matchId === matchId);
    if (target && !target.winnerUid) {
      const winnerUid = settlement.winnerUids[0];
      const runnerUpUid = settlement.standingsUids.find((u) => u !== winnerUid) || "";
      target.winnerUid = winnerUid;
      if (target.nextMatchId) {
        const nextMatch = matches.find((m) => m.matchId === target.nextMatchId);
        const roster = Array.isArray(target.players) ? target.players : [];
        const winnerObj = roster.find((p) => p.uid === winnerUid) || { uid: winnerUid, name: "Winner", avatarId: 0, seed: 1 };
        if (nextMatch) {
          const curPlayers = Array.isArray(nextMatch.players) ? nextMatch.players.filter((p) => p.uid !== winnerUid) : [];
          const slot = Math.min(curPlayers.length, Math.max(0, Number(target.nextSlot || 0)));
          curPlayers.splice(slot, 0, winnerObj);
          nextMatch.players = curPlayers.slice(0, 4);
          if (nextMatch.players[0]) {
            nextMatch.player1Uid = nextMatch.players[0].uid;
            nextMatch.player1Name = nextMatch.players[0].name;
            nextMatch.player1AvatarId = nextMatch.players[0].avatarId || 0;
          }
          if (nextMatch.players[1]) {
            nextMatch.player2Uid = nextMatch.players[1].uid;
            nextMatch.player2Name = nextMatch.players[1].name;
            nextMatch.player2AvatarId = nextMatch.players[1].avatarId || 0;
          }
        }
        tx.update(tourneyRef, { matches, updatedAtMs: nowMs });
      } else {
        tx.update(tourneyRef, {
          status: "finished",
          matches,
          championUid: winnerUid,
          runnerUpUid,
          updatedAtMs: nowMs,
        });
      }
    }
  }

  return { settlement, coinPayoutsByUid };
}

async function executeMatchAction(db, uid, roomCode, actionFn, nowMs = Date.now(), { rngIntFn, expectedSeq = null } = {}) {
  const code = String(roomCode || "").trim().toUpperCase();
  if (!code || code.length > 20) throw new Error("Invalid room code.");
  const roomRef = db.collection("online_rooms").doc(code);
  const stateRef = roomRef.collection("server_state").doc("current");

  return db.runTransaction(async (tx) => {
    const roomSnap = await tx.get(roomRef);
    if (!roomSnap.exists) throw new Error("Online room not found.");
    const room = roomSnap.data() || {};
    if (room.status !== "playing") {
      throw new Error(`Match is ${room.status}, cannot perform action.`);
    }
    if (!Array.isArray(room.memberUids) || !room.memberUids.includes(uid)) {
      throw new Error("You are not a member of this room.");
    }

    const stateSnap = await tx.get(stateRef);
    const prevState = stateSnap.exists
      ? stateSnap.data()
      : buildInitialStateFromRoom({ ...room, roomCode: code }, nowMs);

    if (expectedSeq !== null && expectedSeq !== undefined && Number.isFinite(Number(expectedSeq))) {
      const currentSeq = Number(prevState.seq || 0);
      if (Number(expectedSeq) !== currentSeq) {
        throw new Error(`STALE_STATE: Expected seq ${expectedSeq}, but room is at seq ${currentSeq}. Please sync.`);
      }
    }

    const { state: afterHumanState, event, outcome } = actionFn(prevState, room);
    const eventsToWrite = [event];
    const nextState = refreshTurnDeadline(
      advanceBotTurnsInTx({
        state: afterHumanState,
        events: eventsToWrite,
        rngIntFn,
      }),
      nowMs
    );

    const nextPresence = { ...(room.presenceByUid || {}), [uid]: nowMs };
    const nextGrace = { ...(room.graceDeadlineByUid || {}), [uid]: 0 };
    const nextDisconnected = Array.isArray(room.disconnectedUids)
      ? room.disconnectedUids.filter((u) => u !== uid)
      : [];

    let settlementResult = null;
    if (nextState.phase === "FINISHED") {
      settlementResult = await applySettlementInTransaction({
        tx,
        db,
        roomRef,
        room: { ...room, roomCode: code },
        nextState,
        nowMs,
      });
    } else {
      tx.update(roomRef, {
        seq: nextState.seq,
        presenceByUid: nextPresence,
        graceDeadlineByUid: nextGrace,
        disconnectedUids: nextDisconnected,
        turnStartedAtMs: nextState.turnStartedAtMs || 0,
        turnDeadlineMs: nextState.turnDeadlineMs || 0,
        missedTurnsByUid: nextState.missedTurnsByUid || {},
        afkConvertedUids: nextState.afkConvertedUids || [],
        updatedAtMs: nowMs,
      });
    }

    tx.set(stateRef, nextState);
    for (const ev of eventsToWrite) {
      const eventId = `ev_${String(ev.seq).padStart(4, "0")}_${randomUuid().slice(0, 6)}`;
      tx.set(roomRef.collection("events").doc(eventId), {
        roomId: code,
        memberUids: room.memberUids,
        ...ev,
        diceValues: ev.diceValues || [],
        dieIndex: ev.dieIndex ?? 0,
        tokenId: ev.tokenId ?? 0,
        promotionName: ev.promotionName || "",
        createdAtMs: nowMs,
      });
    }

    return {
      roomCode: code,
      state: nextState,
      event,
      events: eventsToWrite,
      outcome: outcome || null,
      settlement: settlementResult?.settlement || null,
    };
  });
}

function rollOnlineDice(db, uid, { roomCode, rngIntFn, expectedSeq = null, nowMs = Date.now() }) {
  return executeMatchAction(
    db,
    uid,
    roomCode,
    (prev) => applyRoll(prev, uid, rngIntFn),
    nowMs,
    { rngIntFn, expectedSeq }
  );
}

function selectOnlineDie(db, uid, { roomCode, dieIndex, expectedSeq = null, nowMs = Date.now() }) {
  return executeMatchAction(
    db,
    uid,
    roomCode,
    (prev) => applySelectDie(prev, uid, dieIndex),
    nowMs,
    { expectedSeq }
  );
}

function moveOnlineToken(db, uid, { roomCode, dieIndex, tokenId, promotionName, rngIntFn, expectedSeq = null, nowMs = Date.now() }) {
  return executeMatchAction(
    db,
    uid,
    roomCode,
    (prev) => applyMove(prev, uid, { dieIndex, tokenId, promotionName }),
    nowMs,
    { rngIntFn, expectedSeq }
  );
}

function skipOnlineTurn(db, uid, { roomCode, rngIntFn, expectedSeq = null, nowMs = Date.now() }) {
  return executeMatchAction(db, uid, roomCode, (prev) => applySkip(prev, uid), nowMs, { rngIntFn, expectedSeq });
}

function forfeitOnlineMatch(db, uid, { roomCode, rngIntFn, expectedSeq = null, nowMs = Date.now() }) {
  return executeMatchAction(db, uid, roomCode, (prev) => applyForfeitOrLeave(prev, uid), nowMs, { rngIntFn, expectedSeq });
}

async function timeoutOnlineTurn(db, uid, { roomCode, rngIntFn, nowMs = Date.now() }) {
  const code = String(roomCode || "").trim().toUpperCase();
  const roomRef = db.collection("online_rooms").doc(code);
  const stateRef = roomRef.collection("server_state").doc("current");

  return db.runTransaction(async (tx) => {
    const roomSnap = await tx.get(roomRef);
    if (!roomSnap.exists) throw new Error("Online room not found.");
    const room = roomSnap.data() || {};
    if (room.status !== "playing") {
      throw new Error(`Match is ${room.status}, cannot timeout turn.`);
    }
    if (!Array.isArray(room.memberUids) || !room.memberUids.includes(uid)) {
      throw new Error("You are not a member of this room.");
    }

    const stateSnap = await tx.get(stateRef);
    const prevState = stateSnap.exists
      ? stateSnap.data()
      : buildInitialStateFromRoom({ ...room, roomCode: code }, nowMs);

    const deadlineMs = Number(prevState.turnDeadlineMs || room.turnDeadlineMs || 0);
    if (deadlineMs <= 0) {
      throw new Error("Turn deadline is not active.");
    }
    if (nowMs < deadlineMs) {
      const remSec = Math.ceil((deadlineMs - nowMs) / 1000);
      throw new Error(`Turn timer still active (${remSec}s remaining).`);
    }

    const timeoutRes = applyTurnTimeout(prevState, rngIntFn, nowMs);
    const eventsToWrite = [...timeoutRes.events];
    const nextState = refreshTurnDeadline(
      advanceBotTurnsInTx({
        state: timeoutRes.state,
        events: eventsToWrite,
        rngIntFn,
      }),
      nowMs
    );

    let settlementResult = null;
    if (nextState.phase === "FINISHED") {
      settlementResult = await applySettlementInTransaction({
        tx,
        db,
        roomRef,
        room: { ...room, roomCode: code },
        nextState,
        nowMs,
      });
    } else {
      tx.update(roomRef, {
        seq: nextState.seq,
        turnStartedAtMs: nextState.turnStartedAtMs || 0,
        turnDeadlineMs: nextState.turnDeadlineMs || 0,
        missedTurnsByUid: nextState.missedTurnsByUid || {},
        afkConvertedUids: nextState.afkConvertedUids || [],
        updatedAtMs: nowMs,
      });
    }

    tx.set(stateRef, nextState);
    for (const ev of eventsToWrite) {
      const eventId = `ev_${String(ev.seq).padStart(4, "0")}_${randomUuid().slice(0, 6)}`;
      tx.set(roomRef.collection("events").doc(eventId), {
        roomId: code,
        memberUids: room.memberUids,
        ...ev,
        diceValues: ev.diceValues || [],
        dieIndex: ev.dieIndex ?? 0,
        tokenId: ev.tokenId ?? 0,
        promotionName: ev.promotionName || "",
        createdAtMs: nowMs,
      });
    }

    return {
      roomCode: code,
      state: nextState,
      strikes: timeoutRes.strikes,
      convertedToBot: timeoutRes.convertedToBot,
      timedOutUid: timeoutRes.timedOutUid,
      timedOutColor: timeoutRes.timedOutColor,
      events: eventsToWrite,
      settlement: settlementResult?.settlement || null,
    };
  });
}

async function heartbeatRoom(db, uid, { roomCode, nowMs = Date.now() }) {
  const code = String(roomCode || "").trim().toUpperCase();
  const roomRef = db.collection("online_rooms").doc(code);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(roomRef);
    if (!snap.exists) throw new Error("Online room not found.");
    const room = snap.data() || {};
    if (!Array.isArray(room.memberUids) || !room.memberUids.includes(uid)) {
      throw new Error("You are not a member of this room.");
    }
    if (room.status === "finished") {
      return { roomCode: code, status: "finished", graceActive: false };
    }
    const nextPresence = { ...(room.presenceByUid || {}), [uid]: nowMs };
    const nextGrace = { ...(room.graceDeadlineByUid || {}), [uid]: 0 };
    const nextDisconnected = Array.isArray(room.disconnectedUids)
      ? room.disconnectedUids.filter((u) => u !== uid)
      : [];
    tx.update(roomRef, {
      presenceByUid: nextPresence,
      graceDeadlineByUid: nextGrace,
      disconnectedUids: nextDisconnected,
      updatedAtMs: nowMs,
    });
    return { roomCode: code, status: room.status, heartbeatAtMs: nowMs, graceCleared: true };
  });
}

async function markPlayerDisconnected(db, uid, { roomCode, targetUid, nowMs = Date.now() }) {
  const code = String(roomCode || "").trim().toUpperCase();
  const target = String(targetUid || uid).trim();
  const roomRef = db.collection("online_rooms").doc(code);
  return db.runTransaction(async (tx) => {
    const snap = await tx.get(roomRef);
    if (!snap.exists) throw new Error("Online room not found.");
    const room = snap.data() || {};
    if (room.status !== "playing") throw new Error("Disconnect grace only applies during active matches.");
    if (!Array.isArray(room.memberUids) || !room.memberUids.includes(uid) || !room.memberUids.includes(target)) {
      throw new Error("Player is not a member of this room.");
    }
    if (target !== uid) {
      const lastSeen = Number((room.presenceByUid || {})[target] || room.updatedAtMs || 0);
      if (nowMs - lastSeen < 15_000) {
        throw new Error("Opponent heartbeat is still recent.");
      }
    }
    const existingDeadline = Number((room.graceDeadlineByUid || {})[target] || 0);
    const deadlineMs = existingDeadline > 0 ? existingDeadline : nowMs + RECONNECT_GRACE_WINDOW_MS;
    const nextGrace = { ...(room.graceDeadlineByUid || {}), [target]: deadlineMs };
    const nextDisconnected = Array.from(
      new Set([...(Array.isArray(room.disconnectedUids) ? room.disconnectedUids : []), target])
    );
    tx.update(roomRef, {
      graceDeadlineByUid: nextGrace,
      disconnectedUids: nextDisconnected,
      updatedAtMs: nowMs,
    });
    return { roomCode: code, targetUid: target, graceDeadlineMs: deadlineMs };
  });
}

function claimDisconnectForfeit(db, uid, { roomCode, targetUid, rngIntFn, nowMs = Date.now() }) {
  const target = String(targetUid || "").trim();
  if (!target || target === uid) {
    throw new Error("A disconnected opponent targetUid is required.");
  }
  return executeMatchAction(
    db,
    uid,
    roomCode,
    (prev, room) => {
      const memberUids = Array.isArray(room.memberUids) ? room.memberUids : [];
      if (!memberUids.includes(target)) throw new Error("Target player is not in this room.");
      const deadline = Number((room.graceDeadlineByUid || {})[target] || 0);
      if (deadline <= 0) {
        throw new Error("Target player is currently connected.");
      }
      if (nowMs < deadline) {
        const remainingSec = Math.ceil((deadline - nowMs) / 1000);
        throw new Error(`Reconnect grace window still active (${remainingSec}s remaining).`);
      }
      return applyForfeitOrLeave(prev, target);
    },
    nowMs,
    { rngIntFn }
  );
}

async function createOrJoinRematch(
  db,
  uid,
  { roomCode, playerName = "Player", avatarId = 0, tokenStyle = "token_classic", nowMs = Date.now() }
) {
  const sourceCode = String(roomCode || "").trim().toUpperCase();
  const sourceRef = db.collection("online_rooms").doc(sourceCode);

  const generateCode = () => `RM${crypto.randomBytes(2).toString("hex").toUpperCase()}`;

  return db.runTransaction(async (tx) => {
    const sourceSnap = await tx.get(sourceRef);
    if (!sourceSnap.exists) throw new Error("Source match room not found.");
    const source = sourceSnap.data() || {};
    if (source.status !== "finished") {
      throw new Error("Rematch is only available after a match finishes.");
    }
    if (!Array.isArray(source.memberUids) || !source.memberUids.includes(uid)) {
      throw new Error("Only players in this match can request a rematch.");
    }

    const existingCode = String(source.rematchRoomCode || "").trim().toUpperCase();
    if (existingCode) {
      const existingRef = db.collection("online_rooms").doc(existingCode);
      const existingSnap = await tx.get(existingRef);
      if (existingSnap.exists) {
        const rmRoom = existingSnap.data() || {};
        if (rmRoom.status === "waiting") {
          const members = Array.isArray(rmRoom.members) ? [...rmRoom.members] : [];
          const memberUids = Array.isArray(rmRoom.memberUids) ? [...rmRoom.memberUids] : [];
          if (memberUids.includes(uid)) {
            return { rematchRoomCode: existingCode, joined: true, created: false };
          }
          const maxPlayers = Math.min(4, Math.max(2, Number(rmRoom.maxPlayers || 2)));
          if (memberUids.length < maxPlayers) {
            const usedColors = new Set(members.map((m) => m.color));
            const nextColor = ["RED", "GREEN", "BLUE", "YELLOW"].find((c) => !usedColors.has(c)) || "BLUE";
            members.push({
              uid,
              name: String(playerName || "Player").slice(0, 24),
              avatarId: Number(avatarId || 0),
              color: nextColor,
              tokenStyle: String(tokenStyle || "token_classic"),
            });
            memberUids.push(uid);
            tx.update(existingRef, {
              members,
              memberUids,
              updatedAtMs: nowMs,
            });
            return { rematchRoomCode: existingCode, joined: true, created: false };
          }
        }
      }
    }

    let newCode = generateCode();
    let newRef = db.collection("online_rooms").doc(newCode);
    for (let attempt = 0; attempt < 4; attempt++) {
      if (!(await tx.get(newRef)).exists) break;
      newCode = generateCode();
      newRef = db.collection("online_rooms").doc(newCode);
    }

    const matchMode = source.matchMode === "random" || source.matchMode === "quick" ? "quick" : "friend";
    const maxPlayers = Math.min(4, Math.max(2, Number(source.maxPlayers || 2)));
    const newRoom = {
      roomCode: newCode,
      hostUid: uid,
      hostName: String(playerName || "Player").slice(0, 24),
      status: "waiting",
      matchMode,
      maxPlayers,
      publicListing: false,
      memberUids: [uid],
      members: [
        {
          uid,
          name: String(playerName || "Player").slice(0, 24),
          avatarId: Number(avatarId || 0),
          color: "RED",
          tokenStyle: String(tokenStyle || "token_classic"),
        },
      ],
      rules: source.rules || {},
      seq: 0,
      winnerUids: [],
      standingsUids: [],
      firstOpeningUid: "",
      firstHomeUid: "",
      actionSummaryByUid: {},
      settledByBackend: false,
      rematchFromRoomCode: sourceCode,
      createdAtMs: nowMs,
      updatedAtMs: nowMs,
    };

    tx.set(newRef, newRoom);
    tx.update(sourceRef, {
      rematchRoomCode: newCode,
      updatedAtMs: nowMs,
    });
    return { rematchRoomCode: newCode, joined: false, created: true };
  });
}

async function sendRoomQuickChat(db, uid, { roomCode, presetId, nowMs = Date.now() }) {
  const code = String(roomCode || "").trim().toUpperCase();
  const preset = QUICK_CHAT_PRESETS[String(presetId || "").trim()];
  if (!preset) {
    throw new Error("Invalid quick chat or emote preset.");
  }
  const roomRef = db.collection("online_rooms").doc(code);

  return db.runTransaction(async (tx) => {
    const snap = await tx.get(roomRef);
    if (!snap.exists) throw new Error("Online room not found.");
    const room = snap.data() || {};
    if (!Array.isArray(room.memberUids) || !room.memberUids.includes(uid)) {
      throw new Error("Only room members can send quick chat.");
    }
    const lastSent = Number((room.lastChatAtByUid || {})[uid] || 0);
    if (nowMs - lastSent < QUICK_CHAT_COOLDOWN_MS) {
      throw new Error("Slow down! Please wait a moment before sending another emote.");
    }
    const member = (room.members || []).find((m) => m.uid === uid) || {};
    const chatId = `chat_${nowMs}_${randomUuid().slice(0, 6)}`;
    const payload = {
      id: chatId,
      roomId: code,
      memberUids: room.memberUids,
      senderUid: uid,
      senderName: String(member.name || "Player"),
      playerColor: String(member.color || "RED"),
      presetId: preset.id,
      kind: preset.kind,
      label: preset.label,
      emoji: preset.emoji,
      createdAtMs: nowMs,
    };
    tx.update(roomRef, {
      lastChatAtByUid: { ...(room.lastChatAtByUid || {}), [uid]: nowMs },
    });
    tx.set(roomRef.collection("chat_events").doc(chatId), payload);
    return payload;
  });
}

async function claimVerifiedDailyMission(db, uid, { questId, dayKey, nowMs = Date.now() }) {
  const cleanDayKey = assertValidDayKey(dayKey ?? currentUtcDayKey(nowMs), nowMs);
  const spec = DAILY_MISSIONS[questId];
  if (!spec) throw new Error(`Unknown daily quest: ${questId}`);

  const roomsSnap = await db.collection("online_rooms")
    .where("memberUids", "array-contains", uid)
    .get();

  const matchingRooms = roomsSnap.docs
    .map((d) => ({ id: d.id, ...d.data() }))
    .filter(
      (r) =>
        r.status === "finished" &&
        r.settledByBackend === true &&
        (r.matchMode === "random" || r.matchMode === "quick" || r.matchMode === "tournament") &&
        r.dayKey === cleanDayKey &&
        Array.isArray(r.memberUids) &&
        (r.memberUids.length >= 2 || (r.botBackfillUsed === true && r.memberUids.length + Number(r.botCount || 0) >= 2))
    );

  let progress = 0;
  const proofRoomIds = [];
  for (const r of matchingRooms) {
    const sum = (r.actionSummaryByUid && r.actionSummaryByUid[uid]) || {};
    let contrib = 0;
    if (questId === "win_online_3") {
      contrib = Array.isArray(r.standingsUids) && r.standingsUids[0] === uid ? 1 : 0;
    } else if (questId === "play_quick_online_2") {
      contrib = 1;
    } else if (questId === "roll_six_5") {
      contrib = Math.min(50, Math.max(0, Number(sum.sixes || 0)));
    } else if (questId === "capture_opponent_4") {
      contrib = Math.min(25, Math.max(0, Number(sum.captures || 0)));
    } else if (questId === "reach_home_4") {
      contrib = Math.min(8, Math.max(0, Number(sum.homes || 0)));
    }
    if (contrib > 0) {
      progress += contrib;
      proofRoomIds.push(r.roomCode || r.id);
    }
  }

  if (progress < spec.target || proofRoomIds.length === 0) {
    throw new Error(`Daily quest ${questId} is not completed on verified backend matches.`);
  }

  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);
  const txId = `quest_${cleanDayKey}_${questId}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);

  return db.runTransaction(async (tx) => {
    if ((await tx.get(ledgerRef)).exists) {
      throw new Error("Daily quest already claimed today.");
    }
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) throw new Error("Player account not found.");
    const uData = userSnap.data() || {};
    assertActivePlayerProfile(uData);
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    const unlockedItems = Array.isArray(uData.unlockedItems) ? [...uData.unlockedItems] : [];
    const unlockedBadges = Array.isArray(uData.unlockedBadges) ? [...uData.unlockedBadges] : [];
    let deltaCoins = spec.rewardCoins;
    let unlockedItem = "";
    let unlockedBadge = "";

    if (spec.bonusSkin) {
      if (!unlockedItems.includes(spec.bonusSkin)) {
        unlockedItems.push(spec.bonusSkin);
        unlockedItem = spec.bonusSkin;
      } else {
        deltaCoins += spec.repeatBonusCoins;
      }
    }
    if (spec.bonusBadge) {
      if (!unlockedBadges.includes(spec.bonusBadge)) {
        unlockedBadges.push(spec.bonusBadge);
        unlockedBadge = spec.bonusBadge;
      } else {
        deltaCoins += spec.repeatBonusCoins;
      }
    }

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + deltaCoins);
    const nextStreak = Math.max(1, Number(uData.dailyQuestStreak || 0) + (uData.lastQuestDayKey === cleanDayKey ? 0 : 1));
    const playerValue = calculatePlayerValue(
      { ...uData, coins: afterCoins, unlockedItems, unlockedBadges, dailyQuestStreak: nextStreak },
      lData
    );

    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "DAILY_MISSION_CLAIM",
      delta: deltaCoins,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem,
      unlockedBadge,
      roomId: "",
      tourneyId: "",
      questId,
      dayKey: cleanDayKey,
      proofRoomIds: proofRoomIds.slice(0, 5),
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      unlockedItems: Array.from(new Set(unlockedItems)),
      unlockedBadges: Array.from(new Set(unlockedBadges)),
      dailyQuestStreak: nextStreak,
      lastQuestDayKey: cleanDayKey,
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });
    return { coinsAwarded: deltaCoins, newCoinBalance: afterCoins, unlockedItem, unlockedBadge, dailyStreak: nextStreak };
  });
}

async function claimVerifiedDailyGrandChest(db, uid, { dayKey, nowMs = Date.now() }) {
  const cleanDayKey = assertValidDayKey(dayKey ?? currentUtcDayKey(nowMs), nowMs);
  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);
  const txId = `quest_${cleanDayKey}_${GRAND_CHEST.id}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);

  return db.runTransaction(async (tx) => {
    if ((await tx.get(ledgerRef)).exists) {
      throw new Error("Daily Grand Chest already claimed today.");
    }
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) throw new Error("Player account not found.");
    const uData = userSnap.data() || {};
    assertActivePlayerProfile(uData);
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    for (const qId of Object.keys(DAILY_MISSIONS)) {
      const mRef = userRef.collection("coin_ledger").doc(`quest_${cleanDayKey}_${qId}`);
      if (!(await tx.get(mRef)).exists) {
        throw new Error("All 5 verified daily quests must be claimed before opening the Grand Chest.");
      }
    }

    const unlockedBadges = Array.isArray(uData.unlockedBadges) ? [...uData.unlockedBadges] : [];
    let deltaCoins = GRAND_CHEST.baseCoins;
    let unlockedBadge = "";
    if (!unlockedBadges.includes(GRAND_CHEST.badgeId)) {
      unlockedBadges.push(GRAND_CHEST.badgeId);
      unlockedBadge = GRAND_CHEST.badgeId;
    } else {
      deltaCoins += GRAND_CHEST.repeatCoins;
    }

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + deltaCoins);
    const playerValue = calculatePlayerValue({ ...uData, coins: afterCoins, unlockedBadges }, lData);

    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "DAILY_GRAND_CHEST",
      delta: deltaCoins,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem: "",
      unlockedBadge,
      roomId: "",
      tourneyId: "",
      questId: GRAND_CHEST.id,
      dayKey: cleanDayKey,
      proofRoomIds: [],
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      unlockedBadges: Array.from(new Set(unlockedBadges)),
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });
    return {
      coinsAwarded: deltaCoins,
      newCoinBalance: afterCoins,
      unlockedBadge,
      dailyStreak: Number(uData.dailyQuestStreak || 0),
    };
  });
}

async function claimVerifiedAchievement(db, uid, { achievementId, nowMs = Date.now() }) {
  const spec = ACHIEVEMENTS[achievementId];
  if (!spec) throw new Error(`Unknown achievement: ${achievementId}`);
  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);
  const txId = `ach_${spec.id}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);

  return db.runTransaction(async (tx) => {
    if ((await tx.get(ledgerRef)).exists) {
      throw new Error("Achievement already claimed.");
    }
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) throw new Error("Player account not found.");
    const uData = userSnap.data() || {};
    assertActivePlayerProfile(uData);
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    const nonStarterUnlocked = Array.isArray(uData.unlockedItems)
      ? uData.unlockedItems.filter((x) => typeof x === "string" && !STARTER_FREE_ITEMS.has(x))
      : [];

    let metricVal = 0;
    if (spec.metric === "ONLINE_WINS") metricVal = Number(lData.wins || 0);
    else if (spec.metric === "ONLINE_GAMES") metricVal = Number(lData.gamesPlayed || 0);
    else if (spec.metric === "ONLINE_CAPTURES") metricVal = Number(lData.totalCaptures || 0);
    else if (spec.metric === "ONLINE_STREAK") metricVal = Number(lData.bestStreak || 0);
    else if (spec.metric === "QUEST_STREAK") metricVal = Number(uData.dailyQuestStreak || 0);
    else if (spec.metric === "UNLOCKED_COSMETICS") metricVal = nonStarterUnlocked.length;

    if (metricVal < spec.target) {
      throw new Error(`Achievement target ${spec.target} not yet met (${metricVal}).`);
    }

    const unlockedBadges = Array.isArray(uData.unlockedBadges) ? [...uData.unlockedBadges] : [];
    let unlockedBadge = "";
    if (!unlockedBadges.includes(spec.badgeId)) {
      unlockedBadges.push(spec.badgeId);
      unlockedBadge = spec.badgeId;
    }

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + spec.rewardCoins);
    const playerValue = calculatePlayerValue({ ...uData, coins: afterCoins, unlockedBadges }, lData);

    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "ACHIEVEMENT_CLAIM",
      delta: spec.rewardCoins,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem: "",
      unlockedBadge,
      roomId: "",
      tourneyId: "",
      questId: spec.id,
      dayKey: "",
      proofRoomIds: [],
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      unlockedBadges: Array.from(new Set(unlockedBadges)),
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });
    return { coinsAwarded: spec.rewardCoins, newCoinBalance: afterCoins, unlockedBadge };
  });
}

async function claimVerifiedRankReward(db, uid, { rankId, nowMs = Date.now() }) {
  const spec = RANK_REWARDS[rankId];
  if (!spec) throw new Error(`Unknown rank reward: ${rankId}`);
  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);
  const txId = `rank_${spec.id}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);

  return db.runTransaction(async (tx) => {
    if ((await tx.get(ledgerRef)).exists) {
      throw new Error("Rank reward already claimed.");
    }
    const userSnap = await tx.get(userRef);
    const lbSnap = await tx.get(lbRef);
    if (!userSnap.exists || !lbSnap.exists) {
      throw new Error("Player or leaderboard profile missing.");
    }
    const uData = userSnap.data() || {};
    assertActivePlayerProfile(uData);
    const lData = lbSnap.data() || {};
    const trophies = Number(lData.trophies || 0);
    const games = Number(lData.gamesPlayed || 0);
    if (trophies < spec.minTrophies || games < spec.minGames) {
      throw new Error(`Requires ${spec.minTrophies} trophies and ${spec.minGames} online games.`);
    }

    const unlockedItems = Array.isArray(uData.unlockedItems) ? [...uData.unlockedItems] : [];
    const unlockedBadges = Array.isArray(uData.unlockedBadges) ? [...uData.unlockedBadges] : [];
    const unlockedItem = unlockedItems.includes(spec.itemId) ? "" : spec.itemId;
    if (unlockedItem) unlockedItems.push(unlockedItem);
    const unlockedBadge = unlockedBadges.includes(spec.badgeId) ? "" : spec.badgeId;
    if (unlockedBadge) unlockedBadges.push(unlockedBadge);

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + spec.rewardCoins);
    const playerValue = calculatePlayerValue({ ...uData, coins: afterCoins, unlockedItems, unlockedBadges }, lData);

    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "RANK_REWARD_CLAIM",
      delta: spec.rewardCoins,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem,
      unlockedBadge,
      roomId: "",
      tourneyId: "",
      questId: spec.id,
      dayKey: "",
      proofRoomIds: [],
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      unlockedItems: Array.from(new Set(unlockedItems)),
      unlockedBadges: Array.from(new Set(unlockedBadges)),
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });
    return { coinsAwarded: spec.rewardCoins, newCoinBalance: afterCoins, unlockedItem, unlockedBadge };
  });
}

async function claimVerifiedTournamentPayout(db, uid, { tourneyId, nowMs = Date.now() }) {
  const cleanId = String(tourneyId || "").trim().toUpperCase();
  if (!VALID_TOURNEY_ID_RE.test(cleanId)) {
    throw new Error("Invalid tournament ID.");
  }
  const tourneyRef = db.collection("online_tournaments").doc(cleanId);
  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);
  const txId = `tourney_out_${cleanId}`;
  const ledgerRef = userRef.collection("coin_ledger").doc(txId);

  return db.runTransaction(async (tx) => {
    if ((await tx.get(ledgerRef)).exists) {
      throw new Error("Tournament prize already claimed.");
    }
    const tSnap = await tx.get(tourneyRef);
    if (!tSnap.exists) throw new Error("Tournament not found.");
    const tData = tSnap.data() || {};
    if (tData.status !== "finished") {
      throw new Error("Tournament has not finished.");
    }
    const claimed = Array.isArray(tData.payoutClaimedUids) ? [...tData.payoutClaimedUids] : [];
    if (claimed.includes(uid)) {
      throw new Error("Tournament prize already claimed by this player.");
    }

    const pot = Math.max(0, Number(tData.entryFee || 0)) * Math.max(0, Number(tData.bracketSize || 0));
    let prize = 0;
    let isChampion = false;
    let isRunnerUp = false;
    if (uid === tData.championUid) {
      prize = Math.floor((pot * 3) / 4);
      isChampion = true;
    } else if (uid === tData.runnerUpUid) {
      prize = Math.floor(pot / 4);
      isRunnerUp = true;
    } else {
      throw new Error("Only the Champion (75%) and Runner-Up (25%) earn tournament prizes.");
    }
    if (prize <= 0) {
      throw new Error("Tournament prize pool is empty.");
    }

    const uSnap = await tx.get(userRef);
    if (!uSnap.exists) throw new Error("Player account missing.");
    const uData = uSnap.data() || {};
    assertActivePlayerProfile(uData);
    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};

    const beforeCoins = Math.max(0, Number(uData.coins || 0));
    const afterCoins = Math.min(10_000_000, beforeCoins + prize);
    const champs = Math.max(0, Number(uData.tournamentChampionships || 0)) + (isChampion ? 1 : 0);
    const runners = Math.max(0, Number(uData.tournamentRunnerUps || 0)) + (isRunnerUp ? 1 : 0);
    const playerValue = calculatePlayerValue(
      { ...uData, coins: afterCoins, tournamentChampionships: champs, tournamentRunnerUps: runners },
      lData
    );

    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "TOURNAMENT_PAYOUT",
      delta: prize,
      balanceBefore: beforeCoins,
      balanceAfter: afterCoins,
      unlockedItem: "",
      unlockedBadge: "",
      roomId: "",
      tourneyId: cleanId,
      questId: isChampion ? "champion" : "runner_up",
      dayKey: "",
      proofRoomIds: [],
      createdAtMs: nowMs,
    });
    tx.update(userRef, {
      coins: afterCoins,
      tournamentChampionships: champs,
      tournamentRunnerUps: runners,
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });
    claimed.push(uid);
    tx.update(tourneyRef, {
      payoutClaimedUids: Array.from(new Set(claimed)),
      updatedAtMs: nowMs,
    });
    return { coinsAwarded: prize, newCoinBalance: afterCoins, isChampion };
  });
}

async function syncPrivateCountry(db, uid, { countryCode = "", source = "device_locale", nowMs = Date.now() }) {
  const normalized = String(countryCode || "").trim().toUpperCase();
  if (!/^[A-Z]{2}$/.test(normalized) || normalized === "ZZ" || normalized === "XX") {
    return { updated: false, countryCode: "" };
  }
  const privRef = db.collection("users_private").doc(uid);
  const existing = await privRef.get();
  const prev = existing.exists ? existing.data() || {} : {};
  // Header/IP geolocation can overwrite locale, or write on first capture; client cannot read/write users_private directly.
  if (prev.countryCode && source !== "header" && prev.countrySource === "header") {
    return { updated: false, countryCode: prev.countryCode };
  }
  await privRef.set(
    {
      uid,
      countryCode: normalized,
      countrySource: source,
      updatedAtMs: nowMs,
    },
    { merge: true }
  );
  return { updated: true, countryCode: normalized };
}

module.exports = {
  startOnlineMatch,
  rollOnlineDice,
  selectOnlineDie,
  moveOnlineToken,
  skipOnlineTurn,
  forfeitOnlineMatch,
  timeoutOnlineTurn,
  heartbeatRoom,
  markPlayerDisconnected,
  claimDisconnectForfeit,
  createOrJoinRematch,
  sendRoomQuickChat,
  claimVerifiedDailyMission,
  claimVerifiedDailyGrandChest,
  claimVerifiedAchievement,
  claimVerifiedRankReward,
  claimVerifiedTournamentPayout,
  syncPrivateCountry,
};

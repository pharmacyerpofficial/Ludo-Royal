"use strict";

const crypto = require("node:crypto");
const {
  PLAYER_COLORS,
  CLASSIC_START_TRACK_INDEX,
  CLASSIC_SAFE_INDICES,
  TRACK_LENGTH,
  MAX_MAIN_TRACK_PROGRESS,
  HOME_STRETCH_START,
  GOAL_PROGRESS,
  QUICK_1ST_COINS,
  QUICK_2ND_COINS,
  QUICK_3RD_COINS,
  QUICK_4TH_COINS,
  FIRST_OPENING_BONUS_COINS,
  FIRST_HOME_BONUS_COINS,
  DEFAULT_ONLINE_TURN_TIMER_SECONDS,
  AFK_STRIKES_TO_BOT,
  CHESS_PAWN_TOKEN_IDS,
  UNIQUE_TOKEN_EFFECTS,
  currentUtcDayKey,
} = require("./constants");

function defaultRngInt(min, maxExclusive) {
  return crypto.randomInt(min, maxExclusive);
}

function boardSlotsForCount(playerCount) {
  const count = Math.min(4, Math.max(2, Number(playerCount) || 4));
  if (count === 2) return [0, 2];
  if (count === 3) return [0, 1, 2];
  return [0, 1, 2, 3];
}

function normalizeRules(raw = {}) {
  const tokensPerPlayer = Math.min(4, Math.max(1, Number(raw.tokensPerPlayer ?? 4) || 4));
  const diceCount = Number(raw.diceCount ?? 1) === 2 ? 2 : 1;
  const captureMode = ["NORMAL", "FORCED", "DISABLED"].includes(raw.captureMode)
    ? raw.captureMode
    : "NORMAL";
  const capturePenalty = ["RETURN_HOME", "BACK_10_STEPS"].includes(raw.capturePenalty)
    ? raw.capturePenalty
    : "RETURN_HOME";
  const threeSixesPenalty = ["LOSE_TURN", "TOKEN_GOES_HOME", "NO_LIMIT"].includes(raw.threeSixesPenalty)
    ? raw.threeSixesPenalty
    : "LOSE_TURN";
  const winCondition = ["FIRST_TO_FINISH", "LAST_ONE_STANDING"].includes(raw.winCondition)
    ? raw.winCondition
    : "FIRST_TO_FINISH";

  return {
    needSixToLeaveHome: raw.needSixToLeaveHome !== false,
    needOneOrSixToLeaveHome: raw.needOneOrSixToLeaveHome === true,
    tokensPerPlayer,
    captureMode,
    needSixToCapture: raw.needSixToCapture === true,
    capturePenalty,
    safeStarSquares: raw.safeStarSquares !== false,
    extraTurnOnSix: raw.extraTurnOnSix !== false,
    extraTurnOnCapture: raw.extraTurnOnCapture !== false,
    extraTurnOnCenter: raw.extraTurnOnCenter !== false,
    threeSixesPenalty,
    diceCount,
    blockingEnabled: raw.blockingEnabled === true,
    exactRollToCenter: raw.exactRollToCenter !== false,
    mustMoveIfAvailable: raw.mustMoveIfAvailable !== false,
    stackedTokensMoveTogether: raw.stackedTokensMoveTogether === true,
    winCondition,
    teamMode: raw.teamMode === true,
    turnTimerSeconds: Math.max(0, Number(raw.turnTimerSeconds ?? 0) || 0),
  };
}

function buildPlayersFromRoom(room) {
  const members = Array.isArray(room.members) ? room.members.slice(0, 4) : [];
  const playerCount = Math.min(4, Math.max(2, Math.max(members.length, Number(room.maxPlayers || 2))));
  const rules = normalizeRules(room.rules);
  const slots = boardSlotsForCount(playerCount);
  const teamActive = rules.teamMode && playerCount === 4;
  const usedColors = new Set();
  const players = [];

  for (let i = 0; i < playerCount; i++) {
    const member = members[i];
    const requestedColor = member && PLAYER_COLORS.includes(member.color) ? member.color : null;
    const color = requestedColor && !usedColors.has(requestedColor)
      ? requestedColor
      : PLAYER_COLORS.find((c) => !usedColors.has(c));
    usedColors.add(color);
    players.push({
      seatIndex: i,
      uid: member ? String(member.uid || "") : "",
      name: member ? String(member.name || `Player ${i + 1}`) : `${color} Bot`,
      isBot: !member,
      color,
      boardSlot: slots[i],
      teamId: teamActive ? i % 2 : i,
      tokenStyle: member ? String(member.tokenStyle || member.tokenStyleId || "token_classic") : "token_classic",
      forfeited: false,
    });
  }
  return players;
}

function effectiveTurnTimerSeconds(rules = {}) {
  const configured = Math.round(Number(rules?.turnTimerSeconds || 0));
  if (configured >= 10) return Math.min(60, configured);
  return DEFAULT_ONLINE_TURN_TIMER_SECONDS;
}

function refreshTurnDeadline(state, nowMs = Date.now()) {
  if (!state || state.phase === "FINISHED") {
    state.turnStartedAtMs = 0;
    state.turnDeadlineMs = 0;
    return state;
  }
  const limitSec = effectiveTurnTimerSeconds(state.rules);
  state.turnStartedAtMs = nowMs;
  state.turnDeadlineMs = nowMs + limitSec * 1000;
  return state;
}

function buildInitialStateFromRoom(room, nowMs = Date.now()) {
  const rules = normalizeRules(room.rules);
  const players = buildPlayersFromRoom(room);
  const tokens = {};
  const capturesByColor = {};
  const actionSummaryByUid = {};
  const missedTurnsByUid = {};

  for (const p of players) {
    tokens[p.color] = Array.from({ length: rules.tokensPerPlayer }, (_, id) => ({
      id,
      color: p.color,
      progress: -1,
      boardSlot: p.boardSlot,
      promotedPiece: null,
    }));
    capturesByColor[p.color] = 0;
    if (p.uid) {
      actionSummaryByUid[p.uid] = { sixes: 0, captures: 0, homes: 0 };
      missedTurnsByUid[p.uid] = 0;
    }
  }

  const state = {
    rules,
    players,
    tokens,
    capturesByColor,
    actionSummaryByUid,
    missedTurnsByUid,
    afkConvertedUids: [],
    currentTurnColor: players[0]?.color || "RED",
    phase: "WAITING_FOR_ROLL",
    seq: Number(room.seq || 0),
    consecutiveSixes: 0,
    earnedBonusThisTurn: false,
    diceValues: [],
    usedDieIndices: [],
    selectedDieIndex: 0,
    finishedOrder: [],
    winningColors: [],
    firstOpeningUid: String(room.firstOpeningUid || ""),
    firstHomeUid: String(room.firstHomeUid || ""),
  };
  return refreshTurnDeadline(state, nowMs);
}

function effectiveStartTrackIndex(boardSlot) {
  return CLASSIC_START_TRACK_INDEX[Math.min(3, Math.max(0, Number(boardSlot) || 0))];
}

function tokenMainTrackIndex(token) {
  if (token.progress < 0 || token.progress > MAX_MAIN_TRACK_PROGRESS) return null;
  return (effectiveStartTrackIndex(token.boardSlot) + token.progress) % TRACK_LENGTH;
}

function isTeammate(players, colorA, colorB, rules) {
  if (colorA === colorB) return true;
  if (!rules.teamMode || players.length !== 4) return false;
  const pa = players.find((p) => p.color === colorA);
  const pb = players.find((p) => p.color === colorB);
  return Boolean(pa && pb && pa.teamId === pb.teamId);
}

function isSquareBlockedFor(tokens, players, moverColor, trackIndex, rules) {
  for (const [otherColor, list] of Object.entries(tokens)) {
    if (isTeammate(players, moverColor, otherColor, rules)) continue;
    let count = 0;
    for (const tok of list) {
      if (tokenMainTrackIndex(tok) === trackIndex) count++;
    }
    if (count >= 2) return true;
  }
  return false;
}

function isSafeTrackIndex(trackIndex, rules) {
  return rules.safeStarSquares && CLASSIC_SAFE_INDICES.has(trackIndex);
}

function canLeaveHome(diceValue, rules) {
  if (rules.needOneOrSixToLeaveHome) return diceValue === 1 || diceValue === 6;
  if (rules.needSixToLeaveHome) return diceValue === 6;
  return diceValue >= 1 && diceValue <= 6;
}

function canTokenMoveBase(tokens, players, token, diceValue, rules) {
  if (diceValue < 1 || diceValue > 6) return false;
  if (token.progress === GOAL_PROGRESS) return false;

  if (token.progress === -1) {
    if (!canLeaveHome(diceValue, rules)) return false;
    if (rules.blockingEnabled) {
      const entry = effectiveStartTrackIndex(token.boardSlot);
      if (isSquareBlockedFor(tokens, players, token.color, entry, rules)) return false;
    }
    return true;
  }

  const rawTarget = token.progress + diceValue;
  if (rules.exactRollToCenter && rawTarget > GOAL_PROGRESS) return false;

  const effectiveTarget = Math.min(GOAL_PROGRESS, rawTarget);
  if (rules.blockingEnabled) {
    for (let step = token.progress + 1; step <= effectiveTarget; step++) {
      if (step >= 0 && step <= MAX_MAIN_TRACK_PROGRESS) {
        const trackIdx = (effectiveStartTrackIndex(token.boardSlot) + step) % TRACK_LENGTH;
        if (isSquareBlockedFor(tokens, players, token.color, trackIdx, rules)) return false;
      }
    }
  }
  return true;
}

function targetProgress(fromProgress, diceValue, rules) {
  if (fromProgress === -1) return 0;
  const raw = fromProgress + diceValue;
  return rules.exactRollToCenter ? raw : Math.min(GOAL_PROGRESS, raw);
}

function cloneTokens(tokens) {
  const out = {};
  for (const [color, list] of Object.entries(tokens)) {
    out[color] = list.map((t) => ({ ...t }));
  }
  return out;
}

function evaluateWinners(players, tokens, finishedOrder, rules, justFinishedColor) {
  if (!players.length) return justFinishedColor ? [justFinishedColor] : [];
  if (rules.teamMode && players.length === 4) {
    for (const teamId of [0, 1]) {
      const teamPlayers = players.filter((p) => p.teamId === teamId);
      if (
        teamPlayers.length > 0 &&
        teamPlayers.every((p) => (tokens[p.color] || []).every((t) => t.progress === GOAL_PROGRESS))
      ) {
        return teamPlayers.map((p) => p.color);
      }
    }
    return [];
  }

  if (rules.winCondition === "LAST_ONE_STANDING") {
    const unfinished = players.filter((p) =>
      (tokens[p.color] || []).some((t) => t.progress !== GOAL_PROGRESS)
    );
    if (unfinished.length <= 1 && finishedOrder.length > 0) {
      return [finishedOrder[0]];
    }
    return [];
  }

  const winner = finishedOrder[0] || justFinishedColor;
  if (winner && (tokens[winner] || []).every((t) => t.progress === GOAL_PROGRESS)) {
    return [winner];
  }
  return [];
}

function simulateMove(tokens, moverColor, tokenId, diceValue, rules, players, finishedOrder = [], goalPromotion = null) {
  const moverList = tokens[moverColor];
  if (!moverList) throw new Error(`Unknown player ${moverColor}`);
  const token = moverList.find((t) => t.id === tokenId);
  if (!token) throw new Error(`Unknown token ${tokenId}`);
  if (!canTokenMoveBase(tokens, players, token, diceValue, rules)) {
    throw new Error(`Illegal move for ${moverColor} token ${tokenId} at progress ${token.progress} with dice ${diceValue}`);
  }

  const fromProgress = token.progress;
  const toProgress = targetProgress(fromProgress, diceValue, rules);
  const reachedGoal = toProgress === GOAL_PROGRESS;
  const groupIds =
    rules.stackedTokensMoveTogether && token.progress >= 0 && token.progress < GOAL_PROGRESS
      ? moverList.filter((t) => t.progress === token.progress).map((t) => t.id)
      : [tokenId];

  const updatedTokens = cloneTokens(tokens);
  for (const gid of groupIds) {
    const tok = updatedTokens[moverColor].find((t) => t.id === gid);
    if (tok) {
      tok.progress = toProgress;
      if (reachedGoal && goalPromotion) tok.promotedPiece = goalPromotion;
    }
  }

  const rep = updatedTokens[moverColor].find((t) => t.id === tokenId);
  const landedTrackIdx = tokenMainTrackIndex(rep);
  const landedOnSafe = landedTrackIdx !== null && isSafeTrackIndex(landedTrackIdx, rules);
  const captured = [];
  const canCaptureThisMove =
    rules.captureMode !== "DISABLED" && (!rules.needSixToCapture || diceValue === 6);

  if (canCaptureThisMove && landedTrackIdx !== null && !landedOnSafe) {
    for (const [otherColor, list] of Object.entries(updatedTokens)) {
      if (isTeammate(players, moverColor, otherColor, rules)) continue;
      for (const opp of list) {
        if (tokenMainTrackIndex(opp) === landedTrackIdx) {
          opp.progress =
            rules.capturePenalty === "BACK_10_STEPS"
              ? Math.max(0, opp.progress - 10)
              : -1;
          opp.promotedPiece = null;
          captured.push([otherColor, opp.id]);
        }
      }
    }
  }

  const moverFinished = updatedTokens[moverColor].every((t) => t.progress === GOAL_PROGRESS);
  const updatedFinished =
    moverFinished && !finishedOrder.includes(moverColor)
      ? [...finishedOrder, moverColor]
      : [...finishedOrder];

  const winningColors = evaluateWinners(
    players,
    updatedTokens,
    updatedFinished,
    rules,
    moverFinished ? moverColor : null
  );

  const bonusSix = diceValue === 6 && rules.extraTurnOnSix;
  const bonusCap = captured.length > 0 && rules.extraTurnOnCapture;
  const bonusGoal = reachedGoal && rules.extraTurnOnCenter;
  const earnedBonusTurn = winningColors.length === 0 && !moverFinished && (bonusSix || bonusCap || bonusGoal);

  return {
    updatedTokens,
    updatedFinished,
    outcome: {
      moverColor,
      movedTokenIds: groupIds,
      fromProgress,
      toProgress,
      captured,
      landedOnSafe,
      reachedGoal,
      earnedBonusTurn,
      moverFinished,
      winningColors,
    },
  };
}

function legalTokenIds(tokens, color, diceValue, rules, players) {
  const baseLegal = (tokens[color] || [])
    .filter((tok) => canTokenMoveBase(tokens, players, tok, diceValue, rules))
    .map((tok) => tok.id);

  if (baseLegal.length <= 1 || rules.captureMode !== "FORCED") {
    return baseLegal;
  }

  const capturing = baseLegal.filter((id) => {
    const { outcome } = simulateMove(tokens, color, id, diceValue, rules, players);
    return outcome.captured.length > 0;
  });
  return capturing.length > 0 ? capturing : baseLegal;
}

function nextActivePlayerColor(players, currentColor, tokens) {
  if (!players.length) return currentColor;
  const startIdx = Math.max(0, players.findIndex((p) => p.color === currentColor));
  for (let offset = 1; offset <= players.length; offset++) {
    const candidate = players[(startIdx + offset) % players.length];
    if (candidate.forfeited) continue;
    const finished = (tokens[candidate.color] || []).every((t) => t.progress === GOAL_PROGRESS);
    if (!finished) return candidate.color;
  }
  return currentColor;
}

function sendLeadTokenHome(tokens, color) {
  const updated = cloneTokens(tokens);
  const list = updated[color] || [];
  let lead = null;
  for (const tok of list) {
    if (tok.progress >= 0 && tok.progress < GOAL_PROGRESS) {
      if (!lead || tok.progress > lead.progress) lead = tok;
    }
  }
  if (lead) {
    lead.progress = -1;
    lead.promotedPiece = null;
  }
  return updated;
}

function assertActorTurn(state, uid, { allowBot = false, allowTimeoutAuto = false } = {}) {
  if (state.phase === "FINISHED") {
    throw new Error("Online match is already finished.");
  }
  const activePlayer = state.players.find((p) => p.color === state.currentTurnColor);
  if (!activePlayer) throw new Error("Active turn player missing.");
  if ((allowBot && activePlayer.isBot) || allowTimeoutAuto) {
    return activePlayer;
  }
  if (activePlayer.uid !== uid) {
    throw new Error(`Not your turn (waiting for ${activePlayer.color}).`);
  }
  return activePlayer;
}

function resetManualAfkStrike(state, actor, { allowBot = false, allowTimeoutAuto = false } = {}) {
  if (!allowBot && !allowTimeoutAuto && actor && actor.uid) {
    state.missedTurnsByUid = state.missedTurnsByUid || {};
    state.missedTurnsByUid[actor.uid] = 0;
  }
}

function findUnusedMovableDieIndices(state) {
  const out = [];
  for (let i = 0; i < state.diceValues.length; i++) {
    if (state.usedDieIndices.includes(i)) continue;
    if (legalTokenIds(state.tokens, state.currentTurnColor, state.diceValues[i], state.rules, state.players).length > 0) {
      out.push(i);
    }
  }
  return out;
}

function applyRoll(prevState, uid, rngIntFn = defaultRngInt, { allowBot = false, allowTimeoutAuto = false } = {}) {
  const state = structuredClone(prevState);
  const actor = assertActorTurn(state, uid, { allowBot, allowTimeoutAuto });
  resetManualAfkStrike(state, actor, { allowBot, allowTimeoutAuto });
  const senderUid = actor.uid || `BOT_${actor.color}`;
  if (state.phase !== "WAITING_FOR_ROLL") {
    throw new Error("Dice already rolled for this turn phase.");
  }

  const count = state.rules.diceCount === 2 ? 2 : 1;
  const diceValues = [];
  for (let i = 0; i < count; i++) {
    const val = rngIntFn(1, 7);
    if (!Number.isInteger(val) || val < 1 || val > 6) {
      throw new Error("Invalid RNG die value.");
    }
    diceValues.push(val);
  }

  state.seq += 1;
  if (actor.uid) {
    const sum = state.actionSummaryByUid[actor.uid] || { sixes: 0, captures: 0, homes: 0 };
    sum.sixes += diceValues.filter((d) => d === 6).length;
    state.actionSummaryByUid[actor.uid] = sum;
  }

  const rolledAnySix = diceValues.some((d) => d === 6);
  state.consecutiveSixes = rolledAnySix ? state.consecutiveSixes + 1 : 0;

  if (state.consecutiveSixes >= 3 && state.rules.threeSixesPenalty !== "NO_LIMIT") {
    if (state.rules.threeSixesPenalty === "TOKEN_GOES_HOME") {
      state.tokens = sendLeadTokenHome(state.tokens, state.currentTurnColor);
    }
    state.consecutiveSixes = 0;
    state.earnedBonusThisTurn = false;
    state.diceValues = diceValues;
    state.usedDieIndices = [];
    state.selectedDieIndex = 0;
    state.currentTurnColor = nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens);
    state.phase = "WAITING_FOR_ROLL";
    return {
      state,
      event: {
        kind: "ROLL_RESULT",
        senderUid,
        playerColor: actor.color,
        seq: state.seq,
        diceValues,
      },
    };
  }

  const earnedSixBonus = rolledAnySix && state.rules.extraTurnOnSix;
  state.earnedBonusThisTurn = earnedSixBonus;
  state.diceValues = diceValues;
  state.usedDieIndices = [];
  const movable = findUnusedMovableDieIndices(state);

  if (movable.length === 0) {
    const moverHasUnfinished = (state.tokens[actor.color] || []).some((t) => t.progress !== GOAL_PROGRESS);
    if (earnedSixBonus && moverHasUnfinished) {
      state.diceValues = [];
      state.usedDieIndices = [];
      state.selectedDieIndex = 0;
      state.earnedBonusThisTurn = false;
      state.phase = "WAITING_FOR_ROLL";
    } else if (state.rules.mustMoveIfAvailable) {
      state.consecutiveSixes = 0;
      state.earnedBonusThisTurn = false;
      state.currentTurnColor = nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens);
      state.phase = "WAITING_FOR_ROLL";
    } else {
      state.selectedDieIndex = 0;
      state.phase = "CHOOSING_TOKEN";
    }
  } else if (diceValues.length > 1) {
    state.selectedDieIndex = movable[0];
    state.phase = "CHOOSING_DIE";
  } else {
    state.selectedDieIndex = movable[0];
    state.phase = "CHOOSING_TOKEN";
  }

  return {
    state,
    event: {
      kind: "ROLL_RESULT",
      senderUid,
      playerColor: actor.color,
      seq: state.seq,
      diceValues,
    },
  };
}

function applySelectDie(prevState, uid, dieIndex, { allowBot = false, allowTimeoutAuto = false } = {}) {
  const state = structuredClone(prevState);
  const actor = assertActorTurn(state, uid, { allowBot, allowTimeoutAuto });
  resetManualAfkStrike(state, actor, { allowBot, allowTimeoutAuto });
  const senderUid = actor.uid || `BOT_${actor.color}`;
  if (state.phase !== "CHOOSING_DIE" && state.phase !== "CHOOSING_TOKEN") {
    throw new Error("Cannot select die in current phase.");
  }
  if (!Number.isInteger(dieIndex) || dieIndex < 0 || dieIndex >= state.diceValues.length) {
    throw new Error("Invalid dieIndex.");
  }
  if (state.usedDieIndices.includes(dieIndex)) {
    throw new Error("Selected die has already been used.");
  }
  state.selectedDieIndex = dieIndex;
  state.phase = "CHOOSING_TOKEN";
  state.seq += 1;
  return {
    state,
    event: {
      kind: "SELECT_DIE_RESULT",
      senderUid,
      playerColor: actor.color,
      seq: state.seq,
      dieIndex,
    },
  };
}

function applyMove(prevState, uid, { dieIndex = 0, tokenId, promotionName = "" }, { allowBot = false, allowTimeoutAuto = false } = {}) {
  const state = structuredClone(prevState);
  const actor = assertActorTurn(state, uid, { allowBot, allowTimeoutAuto });
  resetManualAfkStrike(state, actor, { allowBot, allowTimeoutAuto });
  const senderUid = actor.uid || `BOT_${actor.color}`;
  if (state.phase !== "CHOOSING_DIE" && state.phase !== "CHOOSING_TOKEN") {
    throw new Error("Must roll dice before moving a token.");
  }
  const idx = Number.isInteger(dieIndex) ? dieIndex : state.selectedDieIndex;
  if (idx < 0 || idx >= state.diceValues.length || state.usedDieIndices.includes(idx)) {
    throw new Error("Invalid or already used die index.");
  }
  const diceValue = state.diceValues[idx];
  const legal = legalTokenIds(state.tokens, state.currentTurnColor, diceValue, state.rules, state.players);
  if (!legal.includes(tokenId)) {
    throw new Error(`Illegal move: token ${tokenId} cannot move ${diceValue}.`);
  }

  const validPromotions = ["QUEEN", "KNIGHT", "BISHOP"];
  const validPromotionSet = new Set(validPromotions);
  let goalPromotion = validPromotionSet.has(promotionName) ? promotionName : null;
  if (!goalPromotion && CHESS_PAWN_TOKEN_IDS.has(actor.tokenStyle || actor.tokenStyleId || "")) {
    const movingTok = (state.tokens[state.currentTurnColor] || []).find((t) => t.id === tokenId);
    if (movingTok && movingTok.progress >= 0 && movingTok.progress + diceValue === GOAL_PROGRESS) {
      const usedPromos = new Set(
        (state.tokens[state.currentTurnColor] || []).map((t) => t.promotedPiece).filter(Boolean)
      );
      const pool = validPromotions.filter((p) => !usedPromos.has(p));
      const choices = pool.length > 0 ? pool : validPromotions;
      goalPromotion = choices[defaultRngInt(0, choices.length)];
    }
  }

  const { updatedTokens, updatedFinished, outcome } = simulateMove(
    state.tokens,
    state.currentTurnColor,
    tokenId,
    diceValue,
    state.rules,
    state.players,
    state.finishedOrder,
    goalPromotion
  );

  state.tokens = updatedTokens;
  state.finishedOrder = updatedFinished;
  state.usedDieIndices.push(idx);
  state.seq += 1;

  if (outcome.captured.length > 0) {
    state.capturesByColor[actor.color] = (state.capturesByColor[actor.color] || 0) + outcome.captured.length;
  }

  if (actor.uid) {
    const sum = state.actionSummaryByUid[actor.uid] || { sixes: 0, captures: 0, homes: 0 };
    sum.captures += outcome.captured.length;
    if (outcome.reachedGoal) sum.homes += outcome.movedTokenIds.length;
    state.actionSummaryByUid[actor.uid] = sum;

    if (!state.firstOpeningUid && outcome.fromProgress === -1 && outcome.toProgress >= 0) {
      state.firstOpeningUid = actor.uid;
    }
    if (!state.firstHomeUid && outcome.reachedGoal) {
      state.firstHomeUid = actor.uid;
    }
  }

  state.earnedBonusThisTurn = Boolean(state.earnedBonusThisTurn) || outcome.earnedBonusTurn;

  if (outcome.winningColors.length > 0) {
    state.winningColors = outcome.winningColors;
    state.earnedBonusThisTurn = false;
    state.phase = "FINISHED";
  } else {
    const remainingMovable = findUnusedMovableDieIndices(state);
    if (remainingMovable.length > 0) {
      state.selectedDieIndex = remainingMovable[0];
      state.phase = remainingMovable.length > 1 ? "CHOOSING_DIE" : "CHOOSING_TOKEN";
    } else if (!outcome.moverFinished && state.earnedBonusThisTurn) {
      state.diceValues = [];
      state.usedDieIndices = [];
      state.selectedDieIndex = 0;
      state.earnedBonusThisTurn = false;
      state.phase = "WAITING_FOR_ROLL";
    } else {
      state.diceValues = [];
      state.usedDieIndices = [];
      state.selectedDieIndex = 0;
      state.earnedBonusThisTurn = false;
      state.consecutiveSixes = 0;
      state.currentTurnColor = nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens);
      state.phase = "WAITING_FOR_ROLL";
    }
  }

  const actorTokenStyle = String(actor.tokenStyle || actor.tokenStyleId || "token_classic");
  const goalSpecialEffect = outcome.reachedGoal ? (UNIQUE_TOKEN_EFFECTS[actorTokenStyle] || "") : "";

  return {
    state,
    outcome,
    event: {
      kind: "MOVE_RESULT",
      senderUid,
      playerColor: actor.color,
      seq: state.seq,
      dieIndex: idx,
      tokenId,
      promotionName: goalPromotion || "",
      specialEffect: goalSpecialEffect,
    },
  };
}

function applySkip(prevState, uid, { allowBot = false, allowTimeoutAuto = false } = {}) {
  const state = structuredClone(prevState);
  const actor = assertActorTurn(state, uid, { allowBot, allowTimeoutAuto });
  resetManualAfkStrike(state, actor, { allowBot, allowTimeoutAuto });
  const senderUid = actor.uid || `BOT_${actor.color}`;
  if (state.phase === "WAITING_FOR_ROLL") {
    throw new Error("Roll the dice before skipping.");
  }
  const remainingMovable = findUnusedMovableDieIndices(state);
  if (state.rules.mustMoveIfAvailable && remainingMovable.length > 0) {
    throw new Error("Cannot skip turn while a legal move is available.");
  }
  state.seq += 1;
  state.diceValues = [];
  state.usedDieIndices = [];
  state.selectedDieIndex = 0;
  state.earnedBonusThisTurn = false;
  state.consecutiveSixes = 0;
  state.currentTurnColor = nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens);
  state.phase = "WAITING_FOR_ROLL";
  return {
    state,
    event: {
      kind: "SKIP_RESULT",
      senderUid,
      playerColor: actor.color,
      seq: state.seq,
    },
  };
}

function chooseBotMove(state) {
  const movableDice = findUnusedMovableDieIndices(state);
  if (movableDice.length === 0) return null;

  let best = null;
  let bestScore = -Infinity;
  const color = state.currentTurnColor;
  const colorTokens = state.tokens[color] || [];

  for (const dieIndex of movableDice) {
    const diceValue = state.diceValues[dieIndex];
    const legalIds = legalTokenIds(state.tokens, color, diceValue, state.rules, state.players);
    for (const tokenId of legalIds) {
      const tok = colorTokens.find((t) => t.id === tokenId);
      if (!tok) continue;
      const { outcome } = simulateMove(
        state.tokens,
        color,
        tokenId,
        diceValue,
        state.rules,
        state.players,
        state.finishedOrder
      );
      let score = 0;
      if (outcome.captured.length > 0) score += 120 * outcome.captured.length;
      if (outcome.reachedGoal) score += 100;
      if (outcome.fromProgress === -1 && outcome.toProgress >= 0) score += 65;
      if (outcome.landedOnSafe) score += 40;
      score += (outcome.toProgress + 1) * 0.6;

      const curTrack = tokenMainTrackIndex(tok);
      const wasSafe = curTrack !== null && isSafeTrackIndex(curTrack, state.rules);
      if (wasSafe && outcome.captured.length === 0 && !outcome.reachedGoal) {
        score -= 12;
      }

      if (score > bestScore) {
        bestScore = score;
        best = {
          dieIndex,
          tokenId,
          promotionName: outcome.reachedGoal ? "QUEEN" : "",
        };
      }
    }
  }
  return best;
}

function computeStandings(state) {
  const sorted = [...state.players].sort((a, b) => {
    const aWin = state.winningColors.includes(a.color) ? 1 : 0;
    const bWin = state.winningColors.includes(b.color) ? 1 : 0;
    if (aWin !== bWin) return bWin - aWin;

    if (Boolean(a.forfeited) !== Boolean(b.forfeited)) {
      return a.forfeited ? 1 : -1;
    }

    const aFinIdx = state.finishedOrder.indexOf(a.color);
    const bFinIdx = state.finishedOrder.indexOf(b.color);
    const aFinRank = aFinIdx >= 0 ? aFinIdx : Number.MAX_SAFE_INTEGER;
    const bFinRank = bFinIdx >= 0 ? bFinIdx : Number.MAX_SAFE_INTEGER;
    if (aFinRank !== bFinRank) return aFinRank - bFinRank;

    const aToks = state.tokens[a.color] || [];
    const bToks = state.tokens[b.color] || [];
    const aFinCount = aToks.filter((t) => t.progress === GOAL_PROGRESS).length;
    const bFinCount = bToks.filter((t) => t.progress === GOAL_PROGRESS).length;
    if (aFinCount !== bFinCount) return bFinCount - aFinCount;

    const aProg = aToks.reduce((acc, t) => acc + (t.progress < 0 ? 0 : t.progress + 1), 0);
    const bProg = bToks.reduce((acc, t) => acc + (t.progress < 0 ? 0 : t.progress + 1), 0);
    if (aProg !== bProg) return bProg - aProg;

    return (state.capturesByColor[b.color] || 0) - (state.capturesByColor[a.color] || 0);
  });
  return sorted;
}

function applyForfeitOrLeave(prevState, uid) {
  const state = structuredClone(prevState);
  const leaver = state.players.find((p) => p.uid === uid);
  if (!leaver) throw new Error("Player not in this room.");
  leaver.forfeited = true;
  state.seq += 1;

  const remainingHumans = state.players.filter((p) => p.uid && !p.forfeited);
  if (remainingHumans.length === 1) {
    state.winningColors = [remainingHumans[0].color];
    state.phase = "FINISHED";
  } else if (remainingHumans.length === 0) {
    state.winningColors = [];
    state.phase = "FINISHED";
  } else if (state.currentTurnColor === leaver.color) {
    state.diceValues = [];
    state.usedDieIndices = [];
    state.earnedBonusThisTurn = false;
    state.consecutiveSixes = 0;
    state.currentTurnColor = nextActivePlayerColor(state.players, state.currentTurnColor, state.tokens);
    state.phase = "WAITING_FOR_ROLL";
  }

  return {
    state,
    event: {
      kind: "PLAYER_LEFT",
      senderUid: uid,
      playerColor: leaver.color,
      seq: state.seq,
    },
  };
}

function buildRoomSettlement(room, state, settledAtMs = Date.now()) {
  const standings = computeStandings(state);
  const standingsUids = standings.map((p) => p.uid || `BOT_${p.color}`);
  const winnerUids = state.players
    .filter((p) => state.winningColors.includes(p.color) && p.uid)
    .map((p) => p.uid);

  const actionSummaryByUid = {};
  for (const uid of room.memberUids || []) {
    const raw = state.actionSummaryByUid[uid] || {};
    actionSummaryByUid[uid] = {
      sixes: Math.min(50, Math.max(0, Number(raw.sixes || 0))),
      captures: Math.min(25, Math.max(0, Number(raw.captures || 0))),
      homes: Math.min(8, Math.max(0, Number(raw.homes || 0))),
    };
  }

  return {
    status: "finished",
    publicListing: false,
    winnerUids,
    standingsUids,
    firstOpeningUid: state.firstOpeningUid && (room.memberUids || []).includes(state.firstOpeningUid)
      ? state.firstOpeningUid
      : "",
    firstHomeUid: state.firstHomeUid && (room.memberUids || []).includes(state.firstHomeUid)
      ? state.firstHomeUid
      : "",
    dayKey: currentUtcDayKey(settledAtMs),
    actionSummaryByUid,
    settledByBackend: true,
    settledAtMs,
  };
}

function evaluateQuickMatchCoins(settlement, uid) {
  if (!settlement || settlement.status !== "finished") return { placementCoins: 0, firstOpeningCoins: 0, firstHomeCoins: 0, totalCoins: 0, rank: 4 };
  const idx = (settlement.standingsUids || []).indexOf(uid);
  const rank = idx >= 0 ? idx + 1 : 4;
  const placementCoins =
    rank === 1 ? QUICK_1ST_COINS : rank === 2 ? QUICK_2ND_COINS : rank === 3 ? QUICK_3RD_COINS : QUICK_4TH_COINS;
  const firstOpeningCoins = settlement.firstOpeningUid === uid ? FIRST_OPENING_BONUS_COINS : 0;
  const firstHomeCoins = settlement.firstHomeUid === uid ? FIRST_HOME_BONUS_COINS : 0;
  return {
    rank,
    placementCoins,
    firstOpeningCoins,
    firstHomeCoins,
    totalCoins: placementCoins + firstOpeningCoins + firstHomeCoins,
  };
}

function applyTurnTimeout(prevState, rngIntFn = defaultRngInt, nowMs = Date.now()) {
  if (!prevState || prevState.phase === "FINISHED") {
    throw new Error("Online match is already finished.");
  }
  let state = structuredClone(prevState);
  const active = state.players.find((p) => p.color === state.currentTurnColor);
  if (!active || active.isBot || !active.uid) {
    throw new Error("Active turn does not belong to a human player.");
  }

  state.missedTurnsByUid = state.missedTurnsByUid || {};
  state.afkConvertedUids = Array.isArray(state.afkConvertedUids) ? [...state.afkConvertedUids] : [];
  const nextStrikes = Math.max(0, Number(state.missedTurnsByUid[active.uid] || 0)) + 1;
  state.missedTurnsByUid[active.uid] = nextStrikes;

  const events = [];
  const timedOutColor = active.color;
  const timedOutUid = active.uid;

  if (state.phase === "WAITING_FOR_ROLL") {
    const rolled = applyRoll(state, timedOutUid, rngIntFn, { allowTimeoutAuto: true });
    state = rolled.state;
    events.push(rolled.event);
  }

  let guard = 0;
  while (
    state.phase !== "FINISHED" &&
    state.currentTurnColor === timedOutColor &&
    (state.phase === "CHOOSING_DIE" || state.phase === "CHOOSING_TOKEN") &&
    guard < 4
  ) {
    guard += 1;
    const move = chooseBotMove(state);
    if (move) {
      const moved = applyMove(state, timedOutUid, move, { allowTimeoutAuto: true });
      state = moved.state;
      events.push(moved.event);
    } else {
      const skipped = applySkip(state, timedOutUid, { allowTimeoutAuto: true });
      state = skipped.state;
      events.push(skipped.event);
    }
  }

  const convertedToBot = nextStrikes >= AFK_STRIKES_TO_BOT;
  state.seq += 1;
  if (convertedToBot) {
    state.players = state.players.map((p) =>
      p.uid === timedOutUid ? { ...p, isBot: true, afkConverted: true } : p
    );
    if (!state.afkConvertedUids.includes(timedOutUid)) {
      state.afkConvertedUids.push(timedOutUid);
    }
    events.push({
      kind: "PLAYER_CONVERTED_TO_BOT",
      senderUid: timedOutUid,
      playerColor: timedOutColor,
      seq: state.seq,
      strikes: nextStrikes,
    });
  } else {
    events.push({
      kind: "TURN_TIMEOUT_AUTOPLAY",
      senderUid: timedOutUid,
      playerColor: timedOutColor,
      seq: state.seq,
      strikes: nextStrikes,
    });
  }

  refreshTurnDeadline(state, nowMs);
  return {
    state,
    events,
    strikes: nextStrikes,
    convertedToBot,
    timedOutUid,
    timedOutColor,
  };
}

module.exports = {
  normalizeRules,
  effectiveTurnTimerSeconds,
  refreshTurnDeadline,
  buildPlayersFromRoom,
  buildInitialStateFromRoom,
  canLeaveHome,
  canTokenMoveBase,
  legalTokenIds,
  simulateMove,
  applyRoll,
  applySelectDie,
  applyMove,
  applySkip,
  applyForfeitOrLeave,
  applyTurnTimeout,
  sendLeadTokenHome,
  chooseBotMove,
  computeStandings,
  buildRoomSettlement,
  evaluateQuickMatchCoins,
};

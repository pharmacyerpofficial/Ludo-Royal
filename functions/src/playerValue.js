"use strict";

const { STARTER_FREE_ITEMS } = require("./constants");

const PLAYER_VALUE_DISCLAIMER =
  "Player Value is an in-game performance and prestige index calculated on the backend. It is not real money, cryptocurrency, or a withdrawable currency.";

function tierForPlayerValue(score) {
  if (score >= 7000) return "Mythic Sovereign";
  if (score >= 4500) return "Grandmaster";
  if (score >= 2500) return "Royal Elite";
  if (score >= 1200) return "Arena Contender";
  if (score >= 400) return "Rising Tactician";
  return "Rookie Roller";
}

/**
 * Computes a deterministic, server-authoritative Player Value score from
 * verified profile + leaderboard performance metrics.
 */
function calculatePlayerValue(profile = {}, leaderboard = {}) {
  const trophies = Math.max(0, Number(leaderboard.trophies ?? 0) || 0);
  const onlineWins = Math.max(0, Number(leaderboard.wins ?? 0) || 0);
  const onlineGames = Math.max(0, Number(leaderboard.gamesPlayed ?? 0) || 0);
  const onlineCaptures = Math.max(0, Number(leaderboard.totalCaptures ?? 0) || 0);
  const bestStreak = Math.max(0, Number(leaderboard.bestStreak ?? 0) || 0);

  const gamesPlayed = Math.max(onlineGames, Math.max(0, Number(profile.gamesPlayed ?? 0) || 0));
  const totalCaptures = Math.max(onlineCaptures, Math.max(0, Number(profile.totalCaptures ?? 0) || 0));
  const totalSixes = Math.max(0, Number(profile.totalSixes ?? 0) || 0);
  const dailyQuestStreak = Math.max(0, Number(profile.dailyQuestStreak ?? 0) || 0);
  const tournamentChampionships = Math.max(0, Number(profile.tournamentChampionships ?? 0) || 0);
  const tournamentRunnerUps = Math.max(0, Number(profile.tournamentRunnerUps ?? 0) || 0);

  const unlockedItems = Array.isArray(profile.unlockedItems)
    ? Array.from(new Set(profile.unlockedItems.filter((x) => typeof x === "string" && !STARTER_FREE_ITEMS.has(x))))
    : [];
  const unlockedBadges = Array.isArray(profile.unlockedBadges)
    ? Array.from(new Set(profile.unlockedBadges.filter((x) => typeof x === "string" && x.length > 0)))
    : [];

  // 1. Trophies pillar (direct seasonal/ranked standing)
  const trophyPoints = Math.min(4500, Math.round(trophies * 1.1));

  // 2. Skill pillar (win rate weighted by sample size + win streak)
  const winRate = onlineGames > 0 ? Math.min(1, onlineWins / onlineGames) : 0;
  const sampleWeight = Math.min(1, onlineGames / 20);
  const skillPoints = Math.min(
    2200,
    Math.round(winRate * sampleWeight * 900 + Math.min(onlineWins, 120) * 8 + Math.min(bestStreak, 20) * 35)
  );

  // 3. Tournament achievements pillar
  const tournamentPoints = Math.min(
    2000,
    tournamentChampionships * 400 + tournamentRunnerUps * 200
  );

  // 4. Activity pillar (matches, captures, sixes rolled)
  const activityPoints = Math.min(
    1400,
    Math.round(
      Math.min(gamesPlayed, 400) * 2.5 +
        Math.min(totalCaptures, 800) * 0.8 +
        Math.min(totalSixes, 1500) * 0.15
    )
  );

  // 5. Progression & Mastery pillar (unlocked skins, badges, quest dedication)
  const progressionPoints = Math.min(
    1900,
    unlockedItems.length * 25 + unlockedBadges.length * 55 + Math.min(dailyQuestStreak, 30) * 20
  );

  const score = Math.max(0, trophyPoints + skillPoints + tournamentPoints + activityPoints + progressionPoints);

  return {
    score,
    tierLabel: tierForPlayerValue(score),
    isRealMoney: false,
    disclaimer: PLAYER_VALUE_DISCLAIMER,
    breakdown: {
      trophies: trophyPoints,
      skill: skillPoints,
      tournaments: tournamentPoints,
      activity: activityPoints,
      progression: progressionPoints,
    },
  };
}

module.exports = {
  PLAYER_VALUE_DISCLAIMER,
  tierForPlayerValue,
  calculatePlayerValue,
};

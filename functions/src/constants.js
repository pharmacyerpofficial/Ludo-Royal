"use strict";

const FIRESTORE_DATABASE_ID = "ai-studio-android-ludoroya-f6df6d47-fc1c-4ea2-9913-ff206da1818a";

const PLAYER_COLORS = ["RED", "GREEN", "YELLOW", "BLUE"];
const CLASSIC_START_TRACK_INDEX = {
  0: 0,
  1: 13,
  2: 26,
  3: 39,
};
const CLASSIC_STAR_INDICES = new Set([8, 21, 34, 47]);
const CLASSIC_SAFE_INDICES = new Set([0, 8, 13, 21, 26, 34, 39, 47]);
const TRACK_LENGTH = 52;
const MAX_MAIN_TRACK_PROGRESS = 50;
const HOME_STRETCH_START = 51;
const GOAL_PROGRESS = 56;

const STARTER_FREE_ITEMS = new Set([
  "board_classic",
  "board_classic_wood",
  "board_futuristic_neon",
  "board_royal_marble",
  "board_candy",
  "dice_ivory",
  "dice_slate",
  "dice_walnut",
  "token_classic",
  "token_chess_pawn",
]);

const CHESS_PAWN_TOKEN_IDS = new Set([
  "token_chess_pawn",
  "token_champion_chess_pawn",
]);

const UNIQUE_TOKEN_EFFECTS = Object.freeze({
  token_chess_pawn: "CHESS_PROMOTION",
  token_champion_chess_pawn: "CHESS_PROMOTION",
  token_phoenix_crest: "PHOENIX_ASCEND",
  token_astral_monarch: "ASTRAL_CROWN",
  token_obsidian_gold: "SOVEREIGN_CROWN",
  token_celestial_trident: "TRIDENT_CREST",
  token_royal_crown: "ROYAL_CORONATION",
  token_champion_aegis: "AEGIS_RADIANCE",
  token_dragon_orb: "DRAGON_AWAKEN",
});

const DEFAULT_REWARDED_AD_COINS = 25;
const MAX_REWARDED_ADS_PER_DAY = 3;
const QUICK_1ST_COINS = 100;
const QUICK_2ND_COINS = 40;
const QUICK_3RD_COINS = 10;
const QUICK_4TH_COINS = 0;
const FIRST_OPENING_BONUS_COINS = 15;
const FIRST_HOME_BONUS_COINS = 25;

const TOURNAMENT_ENTRY_FEES = new Set([40, 100, 200, 500]);
const MIN_TOURNAMENT_PLAYERS = 4;
const MAX_TOURNAMENT_PLAYERS = 100;
const HOST_COINS_PER_PLAYER = 2;

const LEAGUE_TIERS = [
  { id: "bronze_3", family: "BRONZE", title: "Bronze III", minTrophies: 0 },
  { id: "bronze_2", family: "BRONZE", title: "Bronze II", minTrophies: 40 },
  { id: "bronze_1", family: "BRONZE", title: "Bronze I", minTrophies: 90 },
  { id: "silver_3", family: "SILVER", title: "Silver III", minTrophies: 150 },
  { id: "silver_2", family: "SILVER", title: "Silver II", minTrophies: 220 },
  { id: "silver_1", family: "SILVER", title: "Silver I", minTrophies: 300 },
  { id: "gold_3", family: "GOLD", title: "Gold III", minTrophies: 400 },
  { id: "gold_2", family: "GOLD", title: "Gold II", minTrophies: 520 },
  { id: "gold_1", family: "GOLD", title: "Gold I", minTrophies: 650 },
  { id: "platinum_3", family: "PLATINUM", title: "Platinum III", minTrophies: 800 },
  { id: "platinum_2", family: "PLATINUM", title: "Platinum II", minTrophies: 980 },
  { id: "platinum_1", family: "PLATINUM", title: "Platinum I", minTrophies: 1180 },
  { id: "diamond_3", family: "DIAMOND", title: "Diamond III", minTrophies: 1400 },
  { id: "diamond_2", family: "DIAMOND", title: "Diamond II", minTrophies: 1650 },
  { id: "diamond_1", family: "DIAMOND", title: "Diamond I", minTrophies: 1950 },
  { id: "crown_3", family: "CROWN", title: "Crown III", minTrophies: 2300 },
  { id: "crown_2", family: "CROWN", title: "Crown II", minTrophies: 2700 },
  { id: "crown_1", family: "CROWN", title: "Crown I", minTrophies: 3150 },
  { id: "champion_2", family: "CHAMPION", title: "Champion II", minTrophies: 3600 },
  { id: "champion_1", family: "CHAMPION", title: "Champion I", minTrophies: 4100 },
  { id: "conqueror", family: "CONQUEROR", title: "Conqueror", minTrophies: 4700 },
];

function tierForTrophies(trophies) {
  const safe = Math.max(0, Number(trophies) || 0);
  let chosen = LEAGUE_TIERS[0];
  for (const tier of LEAGUE_TIERS) {
    if (safe >= tier.minTrophies) chosen = tier;
  }
  return chosen;
}

const DEFAULT_COC_SEASON_CONFIG = Object.freeze({
  firstPlaceCoins: 10000,
  secondPlaceCoins: 5000,
  thirdPlaceCoins: 1000,
  resetFloorTrophies: 300,
  retentionPercent: 50,
  maxCarryoverTrophies: 3500,
  minResetEligibleTrophies: 20,
});

const DAILY_MISSIONS = {
  win_online_3: { id: "win_online_3", target: 3, rewardCoins: 60, bonusSkin: "token_celestial_lotus", bonusBadge: "", repeatBonusCoins: 80 },
  roll_six_5: { id: "roll_six_5", target: 5, rewardCoins: 35, bonusSkin: "", bonusBadge: "badge_lucky_six", repeatBonusCoins: 50 },
  capture_opponent_4: { id: "capture_opponent_4", target: 4, rewardCoins: 40, bonusSkin: "token_candy_swirl", bonusBadge: "", repeatBonusCoins: 70 },
  reach_home_4: { id: "reach_home_4", target: 4, rewardCoins: 40, bonusSkin: "", bonusBadge: "badge_homebound_ace", repeatBonusCoins: 55 },
  play_quick_online_2: { id: "play_quick_online_2", target: 2, rewardCoins: 50, bonusSkin: "", bonusBadge: "badge_arena_veteran", repeatBonusCoins: 50 },
};

const GRAND_CHEST = {
  id: "daily_grand_chest",
  baseCoins: 120,
  repeatCoins: 80,
  badgeId: "badge_quest_legend",
};

const ACHIEVEMENTS = {
  ach_first_victor: { id: "ach_first_victor", metric: "ONLINE_WINS", target: 1, rewardCoins: 75, badgeId: "badge_first_victor" },
  ach_win_10: { id: "ach_win_10", metric: "ONLINE_WINS", target: 10, rewardCoins: 220, badgeId: "badge_decathlon_star" },
  ach_win_25: { id: "ach_win_25", metric: "ONLINE_WINS", target: 25, rewardCoins: 550, badgeId: "badge_twenty_five_master" },
  ach_captures_25: { id: "ach_captures_25", metric: "ONLINE_CAPTURES", target: 25, rewardCoins: 160, badgeId: "badge_tactical_hunter" },
  ach_streak_5: { id: "ach_streak_5", metric: "ONLINE_STREAK", target: 5, rewardCoins: 240, badgeId: "badge_unstoppable_streak" },
  ach_matches_30: { id: "ach_matches_30", metric: "ONLINE_GAMES", target: 30, rewardCoins: 260, badgeId: "badge_arena_marathon" },
  ach_quest_streak_3: { id: "ach_quest_streak_3", metric: "QUEST_STREAK", target: 3, rewardCoins: 180, badgeId: "badge_quest_devotee" },
  ach_collector_6: { id: "ach_collector_6", metric: "UNLOCKED_COSMETICS", target: 6, rewardCoins: 300, badgeId: "badge_royal_collector" },
};

const RANK_REWARDS = {
  rank_silver_1: { id: "rank_silver_1", minTrophies: 300, minGames: 3, rewardCoins: 100, itemId: "token_platinum_crest", badgeId: "badge_silver_vanguard" },
  rank_gold_1: { id: "rank_gold_1", minTrophies: 650, minGames: 6, rewardCoins: 180, itemId: "board_imperial_jade", badgeId: "badge_gold_challenger" },
  rank_platinum_1: { id: "rank_platinum_1", minTrophies: 1180, minGames: 10, rewardCoins: 260, itemId: "dice_plasma_volt", badgeId: "badge_platinum_elite" },
  rank_diamond_1: { id: "rank_diamond_1", minTrophies: 1950, minGames: 15, rewardCoins: 380, itemId: "token_diamond_prism", badgeId: "badge_diamond_master" },
  rank_crown_1: { id: "rank_crown_1", minTrophies: 3150, minGames: 22, rewardCoins: 520, itemId: "dice_dragon_wood", badgeId: "badge_crown_sovereign" },
  rank_champion_1: { id: "rank_champion_1", minTrophies: 4100, minGames: 28, rewardCoins: 700, itemId: "token_champion_aegis", badgeId: "badge_champion_legend" },
  rank_conqueror: { id: "rank_conqueror", minTrophies: 4700, minGames: 35, rewardCoins: 1000, itemId: "board_conqueror_palace", badgeId: "badge_conqueror_supreme" },
};

function currentUtcDayKey(nowMs = Date.now()) {
  const d = new Date(nowMs);
  const y = d.getUTCFullYear();
  const m = String(d.getUTCMonth() + 1).padStart(2, "0");
  const day = String(d.getUTCDate()).padStart(2, "0");
  return `${y}-${m}-${day}`;
}

function currentUtcSeasonKey(nowMs = Date.now()) {
  const d = new Date(nowMs);
  const y = d.getUTCFullYear();
  const m = String(d.getUTCMonth() + 1).padStart(2, "0");
  return `${y}-${m}`;
}

function isValidSeasonKey(key) {
  return typeof key === "string" && /^20[2-9][0-9]-(0[1-9]|1[0-2])$/.test(key);
}

const BOT_BACKFILL_WAIT_MS = 20_000;
const RECONNECT_GRACE_WINDOW_MS = 60_000;
const QUICK_CHAT_COOLDOWN_MS = 1_500;
const DEFAULT_ONLINE_TURN_TIMER_SECONDS = 20;
const AFK_STRIKES_TO_BOT = 2;
const CLUB_CHAT_COOLDOWN_MS = 2_000;
const PRESENCE_ONLINE_WINDOW_MS = 90_000;
const BACKEND_VERSION = "2.1.0";

const QUICK_CHAT_PRESETS = Object.freeze({
  nice_roll: { id: "nice_roll", kind: "CHAT", label: "Nice roll!", emoji: "🎲" },
  oops: { id: "oops", kind: "CHAT", label: "Oops!", emoji: "😅" },
  good_game: { id: "good_game", kind: "CHAT", label: "Good game!", emoji: "🤝" },
  hurry_up: { id: "hurry_up", kind: "CHAT", label: "Your turn!", emoji: "⏳" },
  lucky: { id: "lucky", kind: "CHAT", label: "So lucky!", emoji: "✨" },
  watch_out: { id: "watch_out", kind: "CHAT", label: "Watch out!", emoji: "⚡" },
  emote_laugh: { id: "emote_laugh", kind: "EMOTE", label: "Haha!", emoji: "😂" },
  emote_crown: { id: "emote_crown", kind: "EMOTE", label: "Royal Flex", emoji: "👑" },
  emote_fire: { id: "emote_fire", kind: "EMOTE", label: "On Fire!", emoji: "🔥" },
  emote_clap: { id: "emote_clap", kind: "EMOTE", label: "Well Played!", emoji: "👏" },
});

module.exports = {
  FIRESTORE_DATABASE_ID,
  PLAYER_COLORS,
  CLASSIC_START_TRACK_INDEX,
  CLASSIC_STAR_INDICES,
  CLASSIC_SAFE_INDICES,
  TRACK_LENGTH,
  MAX_MAIN_TRACK_PROGRESS,
  HOME_STRETCH_START,
  GOAL_PROGRESS,
  STARTER_FREE_ITEMS,
  CHESS_PAWN_TOKEN_IDS,
  UNIQUE_TOKEN_EFFECTS,
  DEFAULT_REWARDED_AD_COINS,
  MAX_REWARDED_ADS_PER_DAY,
  QUICK_1ST_COINS,
  QUICK_2ND_COINS,
  QUICK_3RD_COINS,
  QUICK_4TH_COINS,
  FIRST_OPENING_BONUS_COINS,
  FIRST_HOME_BONUS_COINS,
  TOURNAMENT_ENTRY_FEES,
  MIN_TOURNAMENT_PLAYERS,
  MAX_TOURNAMENT_PLAYERS,
  HOST_COINS_PER_PLAYER,
  LEAGUE_TIERS,
  DEFAULT_COC_SEASON_CONFIG,
  DAILY_MISSIONS,
  GRAND_CHEST,
  ACHIEVEMENTS,
  RANK_REWARDS,
  BOT_BACKFILL_WAIT_MS,
  RECONNECT_GRACE_WINDOW_MS,
  QUICK_CHAT_COOLDOWN_MS,
  DEFAULT_ONLINE_TURN_TIMER_SECONDS,
  AFK_STRIKES_TO_BOT,
  CLUB_CHAT_COOLDOWN_MS,
  PRESENCE_ONLINE_WINDOW_MS,
  BACKEND_VERSION,
  QUICK_CHAT_PRESETS,
  tierForTrophies,
  currentUtcDayKey,
  currentUtcSeasonKey,
  isValidSeasonKey,
};

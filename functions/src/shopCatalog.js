"use strict";

const crypto = require("node:crypto");
const {
  STARTER_FREE_ITEMS,
  DAILY_MISSIONS,
  RANK_REWARDS,
  UNIQUE_TOKEN_EFFECTS,
  tierForTrophies,
} = require("./constants");
const { calculatePlayerValue } = require("./playerValue");

const CHAMPION_MIN_TROPHIES = 3600;
const CHAMPION_RANK_LABEL = "Champion II";

/**
 * Helper to keep catalog entries concise, typed, and self-documenting.
 */
function item({
  itemId,
  title,
  category,
  priceCoins = 0,
  tier = "COMMON",
  minTrophies = 0,
  minWins = 0,
  minGames = 0,
  requiredRankLabel = "",
  milestoneLabel = "",
  questRewardHint = "",
  rankRewardId = "",
  specialEffect = "",
  isDefault = false,
  isActive = true,
}) {
  return Object.freeze({
    itemId,
    title,
    category,
    priceCoins,
    tier,
    minTrophies,
    minWins,
    minGames,
    requiredRankLabel,
    milestoneLabel,
    questRewardHint,
    rankRewardId,
    specialEffect: specialEffect || UNIQUE_TOKEN_EFFECTS[itemId] || "",
    isDefault,
    isActive,
  });
}

/**
 * Authoritative server-side shop catalog.
 *
 * Prices, trophy/rank gates, online win milestones, quest locks, and ownership
 * records are verified exclusively on the backend so clients can never tamper
 * with coin costs, milestone gates, or unlocked items. Once owned on a player's
 * profile (`unlockedItems` / `purchasedItems`), an item can be equipped anytime.
 */
const SHOP_CATALOG = Object.freeze([
  // ── Starter Defaults (0 Coins) ──────────────────────────────────────────────
  item({ itemId: "board_classic", title: "Classic Parchment", category: "BOARD", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "board_classic_wood", title: "Classic Wood", category: "BOARD", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "board_futuristic_neon", title: "Neon Futuristic", category: "BOARD", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "board_royal_marble", title: "Royal Marble", category: "BOARD", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "board_candy", title: "Candy Kingdom", category: "BOARD", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "dice_ivory", title: "Ivory Classic", category: "DICE", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "dice_slate", title: "Royal Slate", category: "DICE", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "dice_walnut", title: "Warm Walnut Wood", category: "DICE", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "token_classic", title: "Classic Disc", category: "TOKEN", tier: "DEFAULT", isDefault: true }),
  item({ itemId: "token_chess_pawn", title: "Chess Pawn", category: "TOKEN", tier: "DEFAULT", specialEffect: "CHESS_PROMOTION", isDefault: true }),

  // ── Boards (Common, Premium, Milestone & Champion) ──────────────────────────
  item({ itemId: "board_emerald", title: "Emerald Felt", category: "BOARD", priceCoins: 450, tier: "COMMON" }),
  item({ itemId: "board_sunset_amber", title: "Sunset Amber", category: "BOARD", priceCoins: 520, tier: "COMMON" }),
  item({ itemId: "board_crimson", title: "Crimson Velvet", category: "BOARD", priceCoins: 650, tier: "COMMON" }),
  item({ itemId: "board_jade_dragon", title: "Jade Dragon Court", category: "BOARD", priceCoins: 820, tier: "COMMON" }),
  item({ itemId: "board_ocean", title: "Ocean Sapphire", category: "BOARD", priceCoins: 950, tier: "COMMON" }),
  item({ itemId: "board_arctic_frost", title: "Arctic Frost", category: "BOARD", priceCoins: 1150, tier: "RARE" }),
  item({ itemId: "board_velvet_noir", title: "Velvet Noir Club", category: "BOARD", priceCoins: 1250, tier: "RARE" }),
  item({ itemId: "board_cyber_magenta", title: "Cyber Synthwave", category: "BOARD", priceCoins: 1350, tier: "RARE" }),
  item({ itemId: "board_cherry_blossom", title: "Sakura Blossom", category: "BOARD", priceCoins: 1550, tier: "RARE" }),
  item({ itemId: "board_cyber_circuit", title: "Cyber Circuit Grid", category: "BOARD", priceCoins: 1650, tier: "RARE" }),
  item({ itemId: "board_plasma_violet", title: "Plasma Volt Arena", category: "BOARD", priceCoins: 1750, tier: "EPIC" }),
  item({ itemId: "board_sakura_gold", title: "Sakura & Kintsugi", category: "BOARD", priceCoins: 2050, tier: "EPIC" }),
  item({ itemId: "board_royal_mahogany", title: "Royal Mahogany", category: "BOARD", priceCoins: 2200, tier: "EPIC" }),
  item({ itemId: "board_obsidian_marble", title: "Obsidian Marble", category: "BOARD", priceCoins: 2650, tier: "LEGENDARY", minWins: 25, milestoneLabel: "25 Wins" }),
  item({ itemId: "board_galaxy_nebula", title: "Galaxy Nebula", category: "BOARD", priceCoins: 2850, tier: "EPIC" }),
  item({ itemId: "board_midnight", title: "Midnight Sovereign", category: "BOARD", priceCoins: 3100, tier: "MYTHIC", minWins: 30, milestoneLabel: "30 Wins" }),
  item({ itemId: "board_celestial_gold", title: "Celestial Astral Palace", category: "BOARD", priceCoins: 3250, tier: "MYTHIC", minWins: 30, milestoneLabel: "30 Wins" }),
  item({ itemId: "board_chess", title: "Chess Arena", category: "BOARD", priceCoins: 4000, tier: "CHAMPION", minTrophies: CHAMPION_MIN_TROPHIES, requiredRankLabel: CHAMPION_RANK_LABEL, milestoneLabel: CHAMPION_RANK_LABEL }),
  // Rank-Exclusive Boards
  item({ itemId: "board_imperial_jade", title: "Imperial Jade", category: "BOARD", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 650, minGames: 6, requiredRankLabel: "Gold I", milestoneLabel: "Gold I", rankRewardId: "rank_gold_1", isActive: false }),
  item({ itemId: "board_conqueror_palace", title: "Conqueror Palace", category: "BOARD", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 4700, minGames: 35, requiredRankLabel: "Conqueror", milestoneLabel: "Conqueror", rankRewardId: "rank_conqueror", isActive: false }),

  // ── Dice (Common, Wood, Neon, Gem, Milestone & Champion) ────────────────────
  item({ itemId: "dice_bamboo_carved", title: "Carved Bamboo", category: "DICE", priceCoins: 420, tier: "COMMON" }),
  item({ itemId: "dice_teak_amber", title: "Teak Amber Wood", category: "DICE", priceCoins: 580, tier: "COMMON" }),
  item({ itemId: "dice_jade_carved", title: "Carved Jade Wood", category: "DICE", priceCoins: 640, tier: "COMMON" }),
  item({ itemId: "dice_obsidian_flame", title: "Obsidian Flame", category: "DICE", priceCoins: 720, tier: "COMMON" }),
  item({ itemId: "dice_ruby", title: "Ruby Crimson", category: "DICE", priceCoins: 780, tier: "COMMON" }),
  item({ itemId: "dice_emerald", title: "Emerald Jade", category: "DICE", priceCoins: 980, tier: "COMMON" }),
  item({ itemId: "dice_cyber_holo", title: "Cyber Holo Matrix", category: "DICE", priceCoins: 1080, tier: "RARE" }),
  item({ itemId: "dice_rose", title: "Rose Quartz", category: "DICE", priceCoins: 1150, tier: "RARE" }),
  item({ itemId: "dice_cyber_pink", title: "Cyber Magenta Neon", category: "DICE", priceCoins: 1350, tier: "RARE" }),
  item({ itemId: "dice_amethyst", title: "Amethyst Crystal", category: "DICE", priceCoins: 1480, tier: "RARE" }),
  item({ itemId: "dice_pearl_gold", title: "Mother of Pearl Gold", category: "DICE", priceCoins: 1520, tier: "RARE" }),
  item({ itemId: "dice_rosewood_gold", title: "Rosewood & Brass", category: "DICE", priceCoins: 1600, tier: "RARE" }),
  item({ itemId: "dice_sapphire", title: "Sapphire Frost", category: "DICE", priceCoins: 1850, tier: "EPIC" }),
  item({ itemId: "dice_jade_imperial", title: "Imperial Jade Stone", category: "DICE", priceCoins: 2050, tier: "EPIC" }),
  item({ itemId: "dice_neon", title: "Cyber Cyan Neon", category: "DICE", priceCoins: 2150, tier: "EPIC" }),
  item({ itemId: "dice_lava_ember", title: "Volcanic Ember", category: "DICE", priceCoins: 2350, tier: "EPIC" }),
  item({ itemId: "dice_ebony_inlay", title: "Ebony Pearl Inlay", category: "DICE", priceCoins: 2550, tier: "LEGENDARY", minWins: 25, milestoneLabel: "25 Wins" }),
  item({ itemId: "dice_starlight_prism", title: "Starlight Prism", category: "DICE", priceCoins: 2750, tier: "LEGENDARY", minWins: 25, milestoneLabel: "25 Wins" }),
  item({ itemId: "dice_gold", title: "Royal Bullion Gold", category: "DICE", priceCoins: 2900, tier: "LEGENDARY", minWins: 25, milestoneLabel: "25 Wins" }),
  item({ itemId: "dice_dark", title: "Obsidian Mythic", category: "DICE", priceCoins: 3300, tier: "MYTHIC", minWins: 30, milestoneLabel: "30 Wins" }),
  item({ itemId: "dice_chess_bw", title: "Chess Black & White", category: "DICE", priceCoins: 4000, tier: "CHAMPION", minTrophies: CHAMPION_MIN_TROPHIES, requiredRankLabel: CHAMPION_RANK_LABEL, milestoneLabel: CHAMPION_RANK_LABEL }),
  // Rank-Exclusive Dice
  item({ itemId: "dice_plasma_volt", title: "Plasma Volt Neon", category: "DICE", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 1180, minGames: 10, requiredRankLabel: "Platinum I", milestoneLabel: "Platinum I", rankRewardId: "rank_platinum_1", isActive: false }),
  item({ itemId: "dice_dragon_wood", title: "Imperial Dragonwood", category: "DICE", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 3150, minGames: 22, requiredRankLabel: "Crown I", milestoneLabel: "Crown I", rankRewardId: "rank_crown_1", isActive: false }),

  // ── Tokens (Common, Unique Effect, Milestone, Quest, Rank & Champion) ──────
  item({ itemId: "token_chess_knight", title: "Chess Knight", category: "TOKEN", priceCoins: 450, tier: "COMMON" }),
  item({ itemId: "token_samurai_helm", title: "Samurai Kabuto", category: "TOKEN", priceCoins: 620, tier: "COMMON" }),
  item({ itemId: "token_royal_gem", title: "Royal Diamond", category: "TOKEN", priceCoins: 700, tier: "COMMON" }),
  item({ itemId: "token_golden_shield", title: "Royal Shield", category: "TOKEN", priceCoins: 880, tier: "COMMON" }),
  item({ itemId: "token_star_emblem", title: "Star Medallion", category: "TOKEN", priceCoins: 1050, tier: "RARE" }),
  item({ itemId: "token_dragon_orb", title: "Dragon Spirit Orb", category: "TOKEN", priceCoins: 1200, tier: "RARE", specialEffect: "DRAGON_AWAKEN" }),
  item({ itemId: "token_chess_king", title: "Chess King", category: "TOKEN", priceCoins: 1450, tier: "RARE" }),
  item({ itemId: "token_emerald_orb", title: "Emerald Prism", category: "TOKEN", priceCoins: 1680, tier: "RARE" }),
  item({ itemId: "token_cyber_blade", title: "Cyber Pulse Blade", category: "TOKEN", priceCoins: 1750, tier: "EPIC" }),
  item({ itemId: "token_cyber_neon", title: "Cyber Neon", category: "TOKEN", priceCoins: 1950, tier: "EPIC" }),
  item({ itemId: "token_celestial_trident", title: "Celestial Trident", category: "TOKEN", priceCoins: 2250, tier: "UNIQUE", minWins: 25, milestoneLabel: "25 Wins", specialEffect: "TRIDENT_CREST" }),
  item({ itemId: "token_royal_crown", title: "Royal Crown", category: "TOKEN", priceCoins: 2500, tier: "UNIQUE", minWins: 25, milestoneLabel: "25 Wins", specialEffect: "ROYAL_CORONATION" }),
  item({ itemId: "token_phoenix_crest", title: "Phoenix Crest", category: "TOKEN", priceCoins: 2950, tier: "UNIQUE", minWins: 25, milestoneLabel: "25 Wins", specialEffect: "PHOENIX_ASCEND" }),
  item({ itemId: "token_astral_monarch", title: "Astral Monarch", category: "TOKEN", priceCoins: 3150, tier: "UNIQUE", minWins: 30, milestoneLabel: "30 Wins", specialEffect: "ASTRAL_CROWN" }),
  item({ itemId: "token_obsidian_gold", title: "Obsidian Crest", category: "TOKEN", priceCoins: 3500, tier: "UNIQUE", minWins: 35, milestoneLabel: "35 Wins", specialEffect: "SOVEREIGN_CROWN" }),
  item({ itemId: "token_champion_chess_pawn", title: "Chess Small Pawn", category: "TOKEN", priceCoins: 4000, tier: "CHAMPION", minTrophies: CHAMPION_MIN_TROPHIES, requiredRankLabel: CHAMPION_RANK_LABEL, milestoneLabel: CHAMPION_RANK_LABEL, specialEffect: "CHESS_PROMOTION" }),
  // Quest-Exclusive Tokens
  item({ itemId: "token_celestial_lotus", title: "Celestial Lotus", category: "TOKEN", priceCoins: 0, tier: "QUEST_EXCLUSIVE", questRewardHint: "Win 3 Online Quests", isActive: false }),
  item({ itemId: "token_candy_swirl", title: "Candy Swirl", category: "TOKEN", priceCoins: 0, tier: "QUEST_EXCLUSIVE", questRewardHint: "Capture 4 Quests", isActive: false }),
  // Rank-Exclusive Tokens
  item({ itemId: "token_platinum_crest", title: "Silver Vanguard", category: "TOKEN", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 300, minGames: 3, requiredRankLabel: "Silver I", milestoneLabel: "Silver I", rankRewardId: "rank_silver_1", isActive: false }),
  item({ itemId: "token_diamond_prism", title: "Diamond Prism", category: "TOKEN", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 1950, minGames: 15, requiredRankLabel: "Diamond I", milestoneLabel: "Diamond I", rankRewardId: "rank_diamond_1", isActive: false }),
  item({ itemId: "token_champion_aegis", title: "Champion Aegis", category: "TOKEN", priceCoins: 0, tier: "RANK_EXCLUSIVE", minTrophies: 4100, minGames: 28, requiredRankLabel: "Champion I", milestoneLabel: "Champion I", rankRewardId: "rank_champion_1", specialEffect: "AEGIS_RADIANCE", isActive: false }),

  // ── Paid Avatar Emblems (Indices 12..19) ────────────────────────────────────
  item({ itemId: "avatar_royal_dragon", title: "Royal Dragon", category: "AVATAR", priceCoins: 500, tier: "COMMON" }),
  item({ itemId: "avatar_cyber_fox", title: "Cyber Fox", category: "AVATAR", priceCoins: 680, tier: "COMMON" }),
  item({ itemId: "avatar_golden_pharaoh", title: "Golden Pharaoh", category: "AVATAR", priceCoins: 900, tier: "RARE" }),
  item({ itemId: "avatar_emerald_knight", title: "Emerald Knight", category: "AVATAR", priceCoins: 1150, tier: "RARE" }),
  item({ itemId: "avatar_galactic_wizard", title: "Galactic Wizard", category: "AVATAR", priceCoins: 1450, tier: "RARE" }),
  item({ itemId: "avatar_phoenix_lord", title: "Phoenix Lord", category: "AVATAR", priceCoins: 1800, tier: "EPIC" }),
  item({ itemId: "avatar_diamond_sovereign", title: "Diamond Sovereign", category: "AVATAR", priceCoins: 2300, tier: "EPIC" }),
  item({ itemId: "avatar_mythic_emperor", title: "Mythic Emperor", category: "AVATAR", priceCoins: 2800, tier: "LEGENDARY" }),
]);

const SHOP_ITEM_BY_ID = new Map(SHOP_CATALOG.map((entry) => [entry.itemId, entry]));

const LEGACY_SHOP_COSTS = Object.freeze(
  SHOP_CATALOG.reduce((acc, entry) => {
    if (entry.isActive && entry.priceCoins > 0) {
      acc[entry.itemId] = entry.priceCoins;
    }
    return acc;
  }, {})
);

const PAID_AVATAR_ID_BY_ITEM = Object.freeze({
  avatar_royal_dragon: 12,
  avatar_cyber_fox: 13,
  avatar_golden_pharaoh: 14,
  avatar_emerald_knight: 15,
  avatar_galactic_wizard: 16,
  avatar_phoenix_lord: 17,
  avatar_diamond_sovereign: 18,
  avatar_mythic_emperor: 19,
});

function inferCategory(itemId) {
  if (itemId.startsWith("board_")) return "BOARD";
  if (itemId.startsWith("dice_")) return "DICE";
  if (itemId.startsWith("token_")) return "TOKEN";
  if (itemId.startsWith("avatar_")) return "AVATAR";
  return null;
}

function equipFieldForCategory(category) {
  if (category === "BOARD") return "equippedBoardTheme";
  if (category === "DICE") return "equippedDiceTheme";
  if (category === "TOKEN") return "equippedTokenStyle";
  if (category === "AVATAR") return "avatarId";
  return null;
}

function resolveShopItem(itemId) {
  const clean = String(itemId || "").trim();
  if (!/^[a-z0-9_]{3,48}$/.test(clean)) return null;
  if (SHOP_ITEM_BY_ID.has(clean)) {
    return SHOP_ITEM_BY_ID.get(clean);
  }
  return null;
}

async function listShopCatalogForPlayer(db, uid) {
  if (!uid) throw new Error("UNAUTHENTICATED: Sign in required.");
  const userSnap = await db.collection("users").doc(uid).get();
  const lbSnap = await db.collection("leaderboard").doc(uid).get();
  const uData = userSnap.exists ? userSnap.data() || {} : {};
  const lData = lbSnap.exists ? lbSnap.data() || {} : {};
  const trophies = Math.max(0, Number(lData.trophies || 0));
  const wins = Math.max(0, Number(lData.wins || 0));
  const gamesPlayed = Math.max(0, Number(lData.gamesPlayed || 0));
  const tier = tierForTrophies(trophies);
  const coins = Math.max(0, Number(uData.coins || 0));
  const unlockedItems = Array.isArray(uData.unlockedItems)
    ? uData.unlockedItems.filter((x) => typeof x === "string")
    : [];
  const purchasedItems = Array.isArray(uData.purchasedItems)
    ? uData.purchasedItems
    : [];

  return {
    items: SHOP_CATALOG.map((entry) => {
      const owned = entry.isDefault || unlockedItems.includes(entry.itemId);
      const meetsTrophies = trophies >= entry.minTrophies;
      const meetsWins = wins >= entry.minWins;
      const meetsGames = gamesPlayed >= entry.minGames;
      return {
        ...entry,
        owned,
        rankEligible: meetsTrophies,
        milestoneEligible: meetsTrophies && meetsWins && meetsGames,
      };
    }),
    player: {
      coins,
      trophies,
      wins,
      gamesPlayed,
      leagueId: tier.id,
      leagueTitle: tier.title,
      leagueFamily: tier.family,
      unlockedItems,
      purchasedItems,
      equippedBoardTheme: String(uData.equippedBoardTheme || "board_classic"),
      equippedDiceTheme: String(uData.equippedDiceTheme || "dice_ivory"),
      equippedTokenStyle: String(uData.equippedTokenStyle || "token_classic"),
    },
  };
}

async function purchaseShopItem(db, uid, { itemId, nowMs = Date.now() }) {
  if (!uid) throw new Error("UNAUTHENTICATED: Sign in required.");
  const cleanItem = String(itemId || "").trim();
  const entry = resolveShopItem(cleanItem);
  if (!entry) {
    throw new Error("Unknown shop item.");
  }

  const equipField = equipFieldForCategory(entry.category);
  if (!equipField) {
    throw new Error("Unsupported shop item category.");
  }

  const userRef = db.collection("users").doc(uid);
  const lbRef = db.collection("leaderboard").doc(uid);

  return db.runTransaction(async (tx) => {
    const userSnap = await tx.get(userRef);
    if (!userSnap.exists) {
      throw new Error("Player account not found. Please wait for profile sync.");
    }
    const uData = userSnap.data() || {};
    if (uData.accountStatus === "deleted") {
      throw new Error("PERMISSION_DENIED: Account is deleted.");
    }
    if (uData.blocked === true) {
      throw new Error("PERMISSION_DENIED: Account is restricted from shop purchases.");
    }

    const lbSnap = await tx.get(lbRef);
    const lData = lbSnap.exists ? lbSnap.data() || {} : {};
    const trophies = Math.max(0, Number(lData.trophies || 0));
    const wins = Math.max(0, Number(lData.wins || 0));
    const currentCoins = Math.max(0, Number(uData.coins || 0));
    const unlockedItems = Array.isArray(uData.unlockedItems)
      ? uData.unlockedItems.filter((x) => typeof x === "string")
      : [];
    const purchasedItems = Array.isArray(uData.purchasedItems)
      ? [...uData.purchasedItems]
      : [];

    const alreadyOwned =
      STARTER_FREE_ITEMS.has(cleanItem) || unlockedItems.includes(cleanItem);
    const equipValue =
      entry.category === "AVATAR"
        ? PAID_AVATAR_ID_BY_ITEM[cleanItem]
        : cleanItem;

    if (alreadyOwned) {
      if (equipValue === undefined || equipValue === null) {
        throw new Error("Unknown avatar skin.");
      }
      tx.update(userRef, {
        [equipField]: equipValue,
        updatedAtMs: nowMs,
      });
      return {
        itemId: cleanItem,
        unlockedNow: false,
        newCoinBalance: currentCoins,
        unlockedItems,
        purchasedItems,
      };
    }

    if (entry.rankRewardId || Object.values(RANK_REWARDS).some((r) => r.itemId === cleanItem)) {
      throw new Error(
        `Rank Exclusive! Reach ${entry.requiredRankLabel || "the required Arena League"} and claim its Rank Reward.`
      );
    }
    if (entry.questRewardHint || Object.values(DAILY_MISSIONS).some((m) => m.bonusSkin === cleanItem)) {
      throw new Error(
        `Quest Exclusive! Unlock via Online Daily Quests (${entry.questRewardHint || "Complete the mission"}).`
      );
    }
    if (!entry.isActive || entry.priceCoins <= 0) {
      throw new Error("This item is currently unavailable in the shop.");
    }

    // Server-side rank gate (checked strictly against authoritative leaderboard trophies).
    if (entry.minTrophies > 0 && trophies < entry.minTrophies) {
      const tier = tierForTrophies(trophies);
      throw new Error(
        `Requires ${entry.requiredRankLabel || "Champion II"} (${entry.minTrophies}+ Trophies). Current rank: ${tier.title} (${trophies} Trophies).`
      );
    }

    // Server-side win milestone gate (checked strictly against authoritative leaderboard wins).
    if (entry.minWins > 0 && wins < entry.minWins) {
      throw new Error(
        `Requires ${entry.minWins} Online Wins milestone. Current wins: ${wins}.`
      );
    }

    if (currentCoins < entry.priceCoins) {
      throw new Error(
        `Need ${entry.priceCoins} Coins (you have ${currentCoins}).`
      );
    }

    const afterCoins = currentCoins - entry.priceCoins;
    const nextUnlocked = Array.from(new Set([...unlockedItems, cleanItem]));
    const txId = `shop_${cleanItem}_${nowMs}_${crypto.randomUUID().slice(0, 6)}`;
    const purchaseRecord = {
      itemId: cleanItem,
      title: entry.title,
      category: entry.category,
      tier: entry.tier,
      priceCoins: entry.priceCoins,
      specialEffect: entry.specialEffect || "",
      txId,
      purchasedAtMs: nowMs,
    };
    const nextPurchased = [
      ...purchasedItems.filter((p) => p && p.itemId !== cleanItem),
      purchaseRecord,
    ];
    const playerValue = calculatePlayerValue(
      { ...uData, coins: afterCoins, unlockedItems: nextUnlocked },
      lData
    );

    const ledgerRef = userRef.collection("coin_ledger").doc(txId);
    tx.set(ledgerRef, {
      txId,
      userId: uid,
      type: "SHOP_PURCHASE",
      delta: -entry.priceCoins,
      balanceBefore: currentCoins,
      balanceAfter: afterCoins,
      unlockedItem: cleanItem,
      unlockedBadge: "",
      roomId: "",
      tourneyId: "",
      questId: "",
      dayKey: "",
      proofRoomIds: [],
      createdAtMs: nowMs,
    });

    tx.update(userRef, {
      coins: afterCoins,
      unlockedItems: nextUnlocked,
      purchasedItems: nextPurchased,
      [equipField]: equipValue,
      lastLedgerTxId: txId,
      playerValue,
      updatedAtMs: nowMs,
    });

    return {
      itemId: cleanItem,
      title: entry.title,
      category: entry.category,
      tier: entry.tier,
      priceCoins: entry.priceCoins,
      specialEffect: entry.specialEffect || "",
      unlockedNow: true,
      newCoinBalance: afterCoins,
      txId,
      unlockedItems: nextUnlocked,
      purchasedItems: nextPurchased,
    };
  });
}

module.exports = {
  CHAMPION_MIN_TROPHIES,
  CHAMPION_RANK_LABEL,
  SHOP_CATALOG,
  LEGACY_SHOP_COSTS,
  UNIQUE_TOKEN_EFFECTS,
  resolveShopItem,
  listShopCatalogForPlayer,
  purchaseShopItem,
};

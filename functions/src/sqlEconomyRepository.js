"use strict";

const crypto = require("node:crypto");

/**
 * Parameterized PostgreSQL repository for server-authoritative coins, shop
 * purchases, inventory ownership, and audited admin balance adjustments.
 *
 * Accepts any node-postgres-compatible pool (`pool.connect()` returning a
 * client with `query(sql, params)` and `release()`). All SQL statements use
 * bound positional parameters ($1, $2, ...) — zero string interpolation.
 */

async function withTransaction(pool, fn) {
  const client = await pool.connect();
  try {
    await client.query("BEGIN");
    const result = await fn(client);
    await client.query("COMMIT");
    return result;
  } catch (err) {
    try {
      await client.query("ROLLBACK");
    } catch (_) {
      // Preserve original error
    }
    throw err;
  } finally {
    client.release();
  }
}

async function getPlayerEconomyState(pool, userId) {
  const cleanUid = String(userId || "").trim();
  if (!cleanUid) throw new Error("UNAUTHENTICATED: userId is required.");

  const playerRes = await pool.query(
    `SELECT user_id, display_name, avatar_id, coins, trophies, league_title,
            equipped_board_theme, equipped_dice_theme, equipped_token_style,
            equipped_badge_id, blocked, account_status
       FROM players
      WHERE user_id = $1`,
    [cleanUid]
  );
  if (playerRes.rows.length === 0) {
    return null;
  }
  const invRes = await pool.query(
    `SELECT item_id FROM player_inventory WHERE user_id = $1 ORDER BY item_id ASC`,
    [cleanUid]
  );
  const badgeRes = await pool.query(
    `SELECT badge_id FROM player_badges WHERE user_id = $1 ORDER BY badge_id ASC`,
    [cleanUid]
  );
  return {
    ...playerRes.rows[0],
    unlockedItems: invRes.rows.map((r) => r.item_id),
    unlockedBadges: badgeRes.rows.map((r) => r.badge_id),
  };
}

async function purchaseShopItemSql(pool, { userId, itemId }) {
  const cleanUid = String(userId || "").trim();
  const cleanItem = String(itemId || "").trim();
  if (!cleanUid) throw new Error("UNAUTHENTICATED: userId is required.");
  if (!/^[a-z0-9_]{3,48}$/.test(cleanItem)) throw new Error("Invalid shop item ID.");

  return withTransaction(pool, async (client) => {
    const playerRes = await client.query(
      `SELECT user_id, coins, trophies, online_wins, blocked, account_status
         FROM players
        WHERE user_id = $1
          FOR UPDATE`,
      [cleanUid]
    );
    if (playerRes.rows.length === 0) throw new Error("Player account not found.");
    const player = playerRes.rows[0];
    if (player.account_status !== "active" || player.blocked === true) {
      throw new Error("PERMISSION_DENIED: Account cannot make purchases.");
    }

    const ownedRes = await client.query(
      `SELECT 1 FROM player_inventory WHERE user_id = $1 AND item_id = $2`,
      [cleanUid, cleanItem]
    );
    if (ownedRes.rows.length > 0) {
      return { itemId: cleanItem, unlockedNow: false, newCoinBalance: Number(player.coins) };
    }

    const priceRes = await client.query(
      `SELECT item_id, title, category, price_coins, min_trophies, min_wins, required_rank_label, special_effect
         FROM shop_catalog
        WHERE item_id = $1 AND is_active = TRUE`,
      [cleanItem]
    );
    if (priceRes.rows.length === 0) {
      throw new Error("This item is not available for Coin purchase.");
    }
    const price = Number(priceRes.rows[0].price_coins);
    const minTrophies = Math.max(0, Number(priceRes.rows[0].min_trophies || 0));
    const minWins = Math.max(0, Number(priceRes.rows[0].min_wins || 0));
    const rankLabel = String(priceRes.rows[0].required_rank_label || "Champion II");
    const specialEffect = String(priceRes.rows[0].special_effect || "");
    const playerTrophies = Math.max(0, Number(player.trophies || 0));
    const playerWins = Math.max(0, Number(player.online_wins || 0));
    const beforeCoins = Number(player.coins);
    if (!Number.isInteger(price) || price <= 0) {
      throw new Error("Invalid server item price.");
    }
    if (minTrophies > 0 && playerTrophies < minTrophies) {
      throw new Error(`Requires ${rankLabel} (${minTrophies}+ Trophies).`);
    }
    if (minWins > 0 && playerWins < minWins) {
      throw new Error(`Requires ${minWins} Online Wins milestone.`);
    }
    if (beforeCoins < price) {
      throw new Error(`Need ${price} Coins (you have ${beforeCoins}).`);
    }

    const afterCoins = beforeCoins - price;
    const txId = `shop_${cleanItem}_${Date.now()}_${crypto.randomUUID().slice(0, 6)}`;

    await client.query(
      `INSERT INTO coin_ledger
         (tx_id, user_id, tx_type, delta, balance_before, balance_after, unlocked_item, unlocked_badge, reference_id)
       VALUES ($1, $2, 'SHOP_PURCHASE', $3, $4, $5, $6, '', '')`,
      [txId, cleanUid, -price, beforeCoins, afterCoins, cleanItem]
    );
    await client.query(
      `INSERT INTO player_inventory (user_id, item_id, source_tx_id)
       VALUES ($1, $2, $3)`,
      [cleanUid, cleanItem, txId]
    );
    await client.query(
      `UPDATE players
          SET coins = $1, last_ledger_tx_id = $2, updated_at = NOW()
        WHERE user_id = $3`,
      [afterCoins, txId, cleanUid]
    );

    return { itemId: cleanItem, unlockedNow: true, newCoinBalance: afterCoins, specialEffect, txId };
  });
}

async function adminAdjustCoinsSql(pool, { adminUid, adminEmail = "", emailVerified = false, targetUid, amount, note = "Admin adjustment" }) {
  const cleanAdmin = String(adminUid || "").trim();
  const cleanTarget = String(targetUid || "").trim();
  const numericAmount = Math.round(Number(amount || 0));
  const cleanNote = String(note || "Admin adjustment").trim().slice(0, 48) || "Admin adjustment";
  if (!cleanAdmin) throw new Error("UNAUTHENTICATED: Sign in required.");
  if (!cleanTarget) throw new Error("targetUid is required.");
  if (!Number.isFinite(numericAmount) || numericAmount === 0 || numericAmount < -100000 || numericAmount > 100000) {
    throw new Error("Coin adjustment amount must be non-zero between -100,000 and +100,000.");
  }

  return withTransaction(pool, async (client) => {
    const opRes = await client.query(
      `SELECT 1 FROM admin_operators WHERE user_id = $1 AND active = TRUE`,
      [cleanAdmin]
    );
    const ownerEmail = String(process.env.ADMIN_OWNER_EMAIL || "").trim().toLowerCase();
    const isOwner = ownerEmail && emailVerified === true && String(adminEmail || "").trim().toLowerCase() === ownerEmail;
    if (opRes.rows.length === 0 && !isOwner) {
      throw new Error("PERMISSION_DENIED: Admin operator privileges required.");
    }

    const playerRes = await client.query(
      `SELECT user_id, coins FROM players WHERE user_id = $1 FOR UPDATE`,
      [cleanTarget]
    );
    if (playerRes.rows.length === 0) throw new Error("Player account not found.");

    const beforeCoins = Math.max(0, Number(playerRes.rows[0].coins));
    const afterCoins = Math.min(10_000_000, Math.max(0, beforeCoins + numericAmount));
    const appliedDelta = afterCoins - beforeCoins;
    if (appliedDelta === 0) throw new Error("Coin balance is already at limit.");

    const txId = `admin_${Date.now()}_${crypto.randomUUID().slice(0, 6)}`;
    const auditId = `audit_coins_${Date.now()}_${crypto.randomUUID().slice(0, 6)}`;

    await client.query(
      `INSERT INTO coin_ledger
         (tx_id, user_id, tx_type, delta, balance_before, balance_after, unlocked_item, unlocked_badge, reference_id)
       VALUES ($1, $2, 'ADMIN_COIN_GRANT', $3, $4, $5, '', '', $6)`,
      [txId, cleanTarget, appliedDelta, beforeCoins, afterCoins, cleanNote]
    );
    await client.query(
      `UPDATE players
          SET coins = $1, last_ledger_tx_id = $2, updated_at = NOW()
        WHERE user_id = $3`,
      [afterCoins, txId, cleanTarget]
    );
    await client.query(
      `INSERT INTO admin_audit_logs (audit_id, action, admin_uid, admin_email, target_uid, details)
       VALUES ($1, 'ADMIN_COIN_GRANT', $2, $3, $4, $5)`,
      [auditId, cleanAdmin, String(adminEmail || ""), cleanTarget, `${beforeCoins} -> ${afterCoins} (${appliedDelta >= 0 ? "+" : ""}${appliedDelta}): ${cleanNote}`]
    );

    return { targetUid: cleanTarget, txId, coinsBefore: beforeCoins, coinsAfter: afterCoins, appliedDelta };
  });
}

module.exports = {
  getPlayerEconomyState,
  purchaseShopItemSql,
  adminAdjustCoinsSql,
};

-- Ludo Royale — Relational SQL Economy & Ownership Schema (PostgreSQL 15+)
--
-- Ready for Cloud SQL / PostgreSQL deployment when moving player coins, owned
-- items, badges, and audit ledgers off NoSQL Firestore. Every balance mutation
-- must execute inside a SERIALIZABLE / row-locked transaction with matching
-- append-only ledger records and strictly parameterized queries.

CREATE TABLE IF NOT EXISTS players (
  user_id                  VARCHAR(128) PRIMARY KEY,
  display_name             VARCHAR(24)  NOT NULL CHECK (char_length(display_name) >= 1),
  avatar_id                INTEGER      NOT NULL DEFAULT 0 CHECK (avatar_id BETWEEN 0 AND 19),
  coins                    INTEGER      NOT NULL DEFAULT 250 CHECK (coins BETWEEN 0 AND 10000000),
  trophies                 INTEGER      NOT NULL DEFAULT 0 CHECK (trophies BETWEEN 0 AND 1000000),
  league_title             VARCHAR(32)  NOT NULL DEFAULT 'Bronze III',
  league_family            VARCHAR(16)  NOT NULL DEFAULT 'BRONZE' CHECK (
    league_family IN ('BRONZE','SILVER','GOLD','PLATINUM','DIAMOND','CROWN','CHAMPION','CONQUEROR')
  ),
  equipped_board_theme     VARCHAR(48)  NOT NULL DEFAULT 'board_classic',
  equipped_dice_theme      VARCHAR(48)  NOT NULL DEFAULT 'dice_ivory',
  equipped_token_style     VARCHAR(48)  NOT NULL DEFAULT 'token_classic',
  equipped_badge_id        VARCHAR(48)  NOT NULL DEFAULT '',
  daily_login_streak       INTEGER      NOT NULL DEFAULT 0 CHECK (daily_login_streak >= 0),
  last_login_day_key       VARCHAR(10)  NOT NULL DEFAULT '',
  daily_quest_streak       INTEGER      NOT NULL DEFAULT 0 CHECK (daily_quest_streak >= 0),
  blocked                  BOOLEAN      NOT NULL DEFAULT FALSE,
  blocked_reason           VARCHAR(160) NOT NULL DEFAULT '',
  account_status           VARCHAR(16)  NOT NULL DEFAULT 'active' CHECK (account_status IN ('active', 'deleted')),
  last_ledger_tx_id        VARCHAR(128) NOT NULL DEFAULT '',
  created_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  updated_at               TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

-- Server-authoritative item prices (mirrors CoinEconomyCatalog.kt / shopCostMap)
CREATE TABLE IF NOT EXISTS shop_catalog (
  item_id      VARCHAR(48) PRIMARY KEY,
  category     VARCHAR(16) NOT NULL CHECK (category IN ('BOARD','DICE','TOKEN','AVATAR')),
  price_coins  INTEGER     NOT NULL CHECK (price_coins > 0 AND price_coins <= 1000000),
  is_active    BOOLEAN     NOT NULL DEFAULT TRUE,
  updated_at   TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Strict normalized player ownership (prevents duplicate unlocks)
CREATE TABLE IF NOT EXISTS player_inventory (
  user_id      VARCHAR(128) NOT NULL REFERENCES players(user_id) ON DELETE CASCADE,
  item_id      VARCHAR(48)  NOT NULL,
  source_tx_id VARCHAR(128) NOT NULL,
  acquired_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  PRIMARY KEY (user_id, item_id)
);

CREATE TABLE IF NOT EXISTS player_badges (
  user_id      VARCHAR(128) NOT NULL REFERENCES players(user_id) ON DELETE CASCADE,
  badge_id     VARCHAR(48)  NOT NULL,
  source_tx_id VARCHAR(128) NOT NULL,
  acquired_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  PRIMARY KEY (user_id, badge_id)
);

-- Append-only double-entry coin ledger
CREATE TABLE IF NOT EXISTS coin_ledger (
  tx_id          VARCHAR(128) PRIMARY KEY,
  user_id        VARCHAR(128) NOT NULL REFERENCES players(user_id) ON DELETE CASCADE,
  tx_type        VARCHAR(32)  NOT NULL CHECK (
    tx_type IN (
      'SHOP_PURCHASE','DAILY_LOGIN_REWARD','DAILY_MISSION_CLAIM','DAILY_GRAND_CHEST',
      'ACHIEVEMENT_CLAIM','RANK_REWARD_CLAIM','RANDOM_MATCH_REWARD',
      'TOURNAMENT_ENTRY','TOURNAMENT_REFUND','TOURNAMENT_PAYOUT',
      'SEASON_BONUS','AD_REWARD_CLAIM','AD_WIN_MULTIPLIER','ADMIN_COIN_GRANT'
    )
  ),
  delta          INTEGER      NOT NULL CHECK (delta <> 0),
  balance_before INTEGER      NOT NULL CHECK (balance_before >= 0),
  balance_after  INTEGER      NOT NULL CHECK (balance_after BETWEEN 0 AND 10000000),
  unlocked_item  VARCHAR(48)  NOT NULL DEFAULT '',
  unlocked_badge VARCHAR(48)  NOT NULL DEFAULT '',
  reference_id   VARCHAR(128) NOT NULL DEFAULT '',
  created_at     TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_ledger_math CHECK (balance_after = balance_before + delta)
);

CREATE INDEX IF NOT EXISTS idx_coin_ledger_user_created
  ON coin_ledger (user_id, created_at DESC);

CREATE TABLE IF NOT EXISTS trophy_history (
  history_id       VARCHAR(128) PRIMARY KEY,
  target_uid       VARCHAR(128) NOT NULL REFERENCES players(user_id) ON DELETE CASCADE,
  delta            INTEGER      NOT NULL CHECK (delta <> 0 AND delta BETWEEN -10000 AND 10000),
  trophies_before  INTEGER      NOT NULL CHECK (trophies_before >= 0),
  trophies_after   INTEGER      NOT NULL CHECK (trophies_after BETWEEN 0 AND 1000000),
  reason           VARCHAR(180) NOT NULL CHECK (char_length(reason) >= 3),
  admin_uid        VARCHAR(128) NOT NULL,
  created_at       TIMESTAMPTZ  NOT NULL DEFAULT NOW(),
  CONSTRAINT chk_trophy_math CHECK (trophies_after = trophies_before + delta)
);

CREATE TABLE IF NOT EXISTS admin_operators (
  user_id     VARCHAR(128) PRIMARY KEY,
  email       VARCHAR(256) NOT NULL DEFAULT '',
  active      BOOLEAN      NOT NULL DEFAULT TRUE,
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

CREATE TABLE IF NOT EXISTS admin_audit_logs (
  audit_id    VARCHAR(128) PRIMARY KEY,
  action      VARCHAR(48)  NOT NULL,
  admin_uid   VARCHAR(128) NOT NULL,
  admin_email VARCHAR(256) NOT NULL DEFAULT '',
  target_uid  VARCHAR(128) NOT NULL DEFAULT '',
  details     VARCHAR(300) NOT NULL DEFAULT '',
  created_at  TIMESTAMPTZ  NOT NULL DEFAULT NOW()
);

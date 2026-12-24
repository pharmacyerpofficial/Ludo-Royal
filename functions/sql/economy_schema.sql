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
  online_wins              INTEGER      NOT NULL DEFAULT 0 CHECK (online_wins BETWEEN 0 AND 1000000),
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

-- Server-authoritative item prices, milestones, & special effects (mirrors functions/src/shopCatalog.js & firestore.rules)
CREATE TABLE IF NOT EXISTS shop_catalog (
  item_id              VARCHAR(48) PRIMARY KEY,
  title                VARCHAR(64) NOT NULL DEFAULT '',
  category             VARCHAR(16) NOT NULL CHECK (category IN ('BOARD','DICE','TOKEN','AVATAR')),
  tier                 VARCHAR(24) NOT NULL DEFAULT 'COMMON',
  price_coins          INTEGER     NOT NULL CHECK (price_coins > 0 AND price_coins <= 1000000),
  min_trophies         INTEGER     NOT NULL DEFAULT 0 CHECK (min_trophies >= 0 AND min_trophies <= 1000000),
  min_wins             INTEGER     NOT NULL DEFAULT 0 CHECK (min_wins >= 0 AND min_wins <= 100000),
  required_rank_label  VARCHAR(32) NOT NULL DEFAULT '',
  special_effect       VARCHAR(32) NOT NULL DEFAULT '',
  is_active            BOOLEAN     NOT NULL DEFAULT TRUE,
  updated_at           TIMESTAMPTZ NOT NULL DEFAULT NOW()
);

-- Seed full authoritative catalog (Common, Rare, Epic, Milestone, Unique Effect & Champion II Chess)
INSERT INTO shop_catalog (item_id, title, category, tier, price_coins, min_trophies, min_wins, required_rank_label, special_effect, is_active)
VALUES
  -- Boards
  ('board_emerald', 'Emerald Felt', 'BOARD', 'COMMON', 450, 0, 0, '', '', TRUE),
  ('board_sunset_amber', 'Sunset Amber', 'BOARD', 'COMMON', 520, 0, 0, '', '', TRUE),
  ('board_crimson', 'Crimson Velvet', 'BOARD', 'COMMON', 650, 0, 0, '', '', TRUE),
  ('board_jade_dragon', 'Jade Dragon Court', 'BOARD', 'COMMON', 820, 0, 0, '', '', TRUE),
  ('board_ocean', 'Ocean Sapphire', 'BOARD', 'COMMON', 950, 0, 0, '', '', TRUE),
  ('board_arctic_frost', 'Arctic Frost', 'BOARD', 'RARE', 1150, 0, 0, '', '', TRUE),
  ('board_velvet_noir', 'Velvet Noir Club', 'BOARD', 'RARE', 1250, 0, 0, '', '', TRUE),
  ('board_cyber_magenta', 'Cyber Synthwave', 'BOARD', 'RARE', 1350, 0, 0, '', '', TRUE),
  ('board_cherry_blossom', 'Sakura Blossom', 'BOARD', 'RARE', 1550, 0, 0, '', '', TRUE),
  ('board_cyber_circuit', 'Cyber Circuit Grid', 'BOARD', 'RARE', 1650, 0, 0, '', '', TRUE),
  ('board_plasma_violet', 'Plasma Volt Arena', 'BOARD', 'EPIC', 1750, 0, 0, '', '', TRUE),
  ('board_sakura_gold', 'Sakura & Kintsugi', 'BOARD', 'EPIC', 2050, 0, 0, '', '', TRUE),
  ('board_royal_mahogany', 'Royal Mahogany', 'BOARD', 'EPIC', 2200, 0, 0, '', '', TRUE),
  ('board_obsidian_marble', 'Obsidian Marble', 'BOARD', 'LEGENDARY', 2650, 0, 25, '', '', TRUE),
  ('board_galaxy_nebula', 'Galaxy Nebula', 'BOARD', 'EPIC', 2850, 0, 0, '', '', TRUE),
  ('board_midnight', 'Midnight Sovereign', 'BOARD', 'MYTHIC', 3100, 0, 30, '', '', TRUE),
  ('board_celestial_gold', 'Celestial Astral Palace', 'BOARD', 'MYTHIC', 3250, 0, 30, '', '', TRUE),
  ('board_chess', 'Chess Arena', 'BOARD', 'CHAMPION', 4000, 3600, 0, 'Champion II', '', TRUE),
  -- Dice
  ('dice_bamboo_carved', 'Carved Bamboo', 'DICE', 'COMMON', 420, 0, 0, '', '', TRUE),
  ('dice_teak_amber', 'Teak Amber Wood', 'DICE', 'COMMON', 580, 0, 0, '', '', TRUE),
  ('dice_jade_carved', 'Carved Jade Wood', 'DICE', 'COMMON', 640, 0, 0, '', '', TRUE),
  ('dice_obsidian_flame', 'Obsidian Flame', 'DICE', 'COMMON', 720, 0, 0, '', '', TRUE),
  ('dice_ruby', 'Ruby Crimson', 'DICE', 'COMMON', 780, 0, 0, '', '', TRUE),
  ('dice_emerald', 'Emerald Jade', 'DICE', 'COMMON', 980, 0, 0, '', '', TRUE),
  ('dice_cyber_holo', 'Cyber Holo Matrix', 'DICE', 'RARE', 1080, 0, 0, '', '', TRUE),
  ('dice_rose', 'Rose Quartz', 'DICE', 'RARE', 1150, 0, 0, '', '', TRUE),
  ('dice_cyber_pink', 'Cyber Magenta Neon', 'DICE', 'RARE', 1350, 0, 0, '', '', TRUE),
  ('dice_amethyst', 'Amethyst Crystal', 'DICE', 'RARE', 1480, 0, 0, '', '', TRUE),
  ('dice_pearl_gold', 'Mother of Pearl Gold', 'DICE', 'RARE', 1520, 0, 0, '', '', TRUE),
  ('dice_rosewood_gold', 'Rosewood & Brass', 'DICE', 'RARE', 1600, 0, 0, '', '', TRUE),
  ('dice_sapphire', 'Sapphire Frost', 'DICE', 'EPIC', 1850, 0, 0, '', '', TRUE),
  ('dice_jade_imperial', 'Imperial Jade Stone', 'DICE', 'EPIC', 2050, 0, 0, '', '', TRUE),
  ('dice_neon', 'Cyber Cyan Neon', 'DICE', 'EPIC', 2150, 0, 0, '', '', TRUE),
  ('dice_lava_ember', 'Volcanic Ember', 'DICE', 'EPIC', 2350, 0, 0, '', '', TRUE),
  ('dice_ebony_inlay', 'Ebony Pearl Inlay', 'DICE', 'LEGENDARY', 2550, 0, 25, '', '', TRUE),
  ('dice_starlight_prism', 'Starlight Prism', 'DICE', 'LEGENDARY', 2750, 0, 25, '', '', TRUE),
  ('dice_gold', 'Royal Bullion Gold', 'DICE', 'LEGENDARY', 2900, 0, 25, '', '', TRUE),
  ('dice_dark', 'Obsidian Mythic', 'DICE', 'MYTHIC', 3300, 0, 30, '', '', TRUE),
  ('dice_chess_bw', 'Chess Black & White', 'DICE', 'CHAMPION', 4000, 3600, 0, 'Champion II', '', TRUE),
  -- Tokens
  ('token_chess_knight', 'Chess Knight', 'TOKEN', 'COMMON', 450, 0, 0, '', '', TRUE),
  ('token_samurai_helm', 'Samurai Kabuto', 'TOKEN', 'COMMON', 620, 0, 0, '', '', TRUE),
  ('token_royal_gem', 'Royal Diamond', 'TOKEN', 'COMMON', 700, 0, 0, '', '', TRUE),
  ('token_golden_shield', 'Royal Shield', 'TOKEN', 'COMMON', 880, 0, 0, '', '', TRUE),
  ('token_star_emblem', 'Star Medallion', 'TOKEN', 'RARE', 1050, 0, 0, '', '', TRUE),
  ('token_dragon_orb', 'Dragon Spirit Orb', 'TOKEN', 'RARE', 1200, 0, 0, '', 'DRAGON_AWAKEN', TRUE),
  ('token_chess_king', 'Chess King', 'TOKEN', 'RARE', 1450, 0, 0, '', '', TRUE),
  ('token_emerald_orb', 'Emerald Prism', 'TOKEN', 'RARE', 1680, 0, 0, '', '', TRUE),
  ('token_cyber_blade', 'Cyber Pulse Blade', 'TOKEN', 'EPIC', 1750, 0, 0, '', '', TRUE),
  ('token_cyber_neon', 'Cyber Neon', 'TOKEN', 'EPIC', 1950, 0, 0, '', '', TRUE),
  ('token_celestial_trident', 'Celestial Trident', 'TOKEN', 'UNIQUE', 2250, 0, 25, '', 'TRIDENT_CREST', TRUE),
  ('token_royal_crown', 'Royal Crown', 'TOKEN', 'UNIQUE', 2500, 0, 25, '', 'ROYAL_CORONATION', TRUE),
  ('token_phoenix_crest', 'Phoenix Crest', 'TOKEN', 'UNIQUE', 2950, 0, 25, '', 'PHOENIX_ASCEND', TRUE),
  ('token_astral_monarch', 'Astral Monarch', 'TOKEN', 'UNIQUE', 3150, 0, 30, '', 'ASTRAL_CROWN', TRUE),
  ('token_obsidian_gold', 'Obsidian Crest', 'TOKEN', 'UNIQUE', 3500, 0, 35, '', 'SOVEREIGN_CROWN', TRUE),
  ('token_champion_chess_pawn', 'Chess Small Pawn', 'TOKEN', 'CHAMPION', 4000, 3600, 0, 'Champion II', 'CHESS_PROMOTION', TRUE),
  -- Avatars
  ('avatar_royal_dragon', 'Royal Dragon', 'AVATAR', 'COMMON', 500, 0, 0, '', '', TRUE),
  ('avatar_cyber_fox', 'Cyber Fox', 'AVATAR', 'COMMON', 680, 0, 0, '', '', TRUE),
  ('avatar_golden_pharaoh', 'Golden Pharaoh', 'AVATAR', 'RARE', 900, 0, 0, '', '', TRUE),
  ('avatar_emerald_knight', 'Emerald Knight', 'AVATAR', 'RARE', 1150, 0, 0, '', '', TRUE),
  ('avatar_galactic_wizard', 'Galactic Wizard', 'AVATAR', 'RARE', 1450, 0, 0, '', '', TRUE),
  ('avatar_phoenix_lord', 'Phoenix Lord', 'AVATAR', 'EPIC', 1800, 0, 0, '', '', TRUE),
  ('avatar_diamond_sovereign', 'Diamond Sovereign', 'AVATAR', 'EPIC', 2300, 0, 0, '', '', TRUE),
  ('avatar_mythic_emperor', 'Mythic Emperor', 'AVATAR', 'LEGENDARY', 2800, 0, 0, '', '', TRUE)
ON CONFLICT (item_id) DO UPDATE SET
  title = EXCLUDED.title,
  category = EXCLUDED.category,
  tier = EXCLUDED.tier,
  price_coins = EXCLUDED.price_coins,
  min_trophies = EXCLUDED.min_trophies,
  min_wins = EXCLUDED.min_wins,
  required_rank_label = EXCLUDED.required_rank_label,
  special_effect = EXCLUDED.special_effect,
  is_active = EXCLUDED.is_active,
  updated_at = NOW();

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

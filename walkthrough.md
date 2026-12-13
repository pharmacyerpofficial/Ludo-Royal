# Security Summary

| Finding / Surface | Status | Scope & Remediation |
| :--- | :--- | :--- |
| PII email & raw diagnostic leaks in production logs | **Fixed** | Removed raw user email fields from `handleFirestoreError` (`LeaderboardRepository.kt`) and gated verbose error details/logs behind `BuildConfig.DEBUG` across `LeaderboardRepository.kt`, `GoogleAuthHelper.kt`, and `GlobalRankViewModel.kt`. |
| Unprotected local backup & DataStore extraction | **Fixed** | Set `android:allowBackup="false"` in `AndroidManifest.xml` and excluded `datastore/` and `sharedpref/` in `backup_rules.xml` and `data_extraction_rules.xml`. |
| Firebase App Check / Play Integrity wiring | **Fixed** | Wired `configureAppCheck(this, intent)` in `MainActivity.onCreate()` before Compose UI / Firebase operations, with `DebugAppCheckProviderFactory` (`.commit()`) in `src/debug` and `PlayIntegrityAppCheckProviderFactory` in `src/release`. Enabling strict enforcement requires linking Play Console and toggling App Check enforcement in Firebase Console. |
| Local cosmetic/badge/account override on signed-in accounts | **Fixed** | Updated `LudoViewModel.stats` and `equipProfileBadge` so signed-in sessions read coins, unlocked items/badges, and equipped board/dice/token/badge directly from the Firestore profile (`/users/{uid}`), and isolated `quickOnline*` DataStore stats per signed-in UID in `LudoStatsRepository.ensureQuickOnlineStatsOwner`. |
| Random matchmaking duplicate queues & stale rooms | **Fixed** | Added `updatedAtMs` staleness tracking (`10m` waiting expiry / `2h` active cap), pre-flight active/waiting room checks in `OnlineMatchRepository.randomMatch()`, stale queue cleanup, and transactional capacity guards on `joinRoom`. |
| Online multiplayer event replay, impersonation & illegal move acceptance | **Fixed** | Enforced `event.playerColor == expectedColor`, monotonic per-sender `seq` tracking on host and guest event loops, host `senderUid` verification on guests, and `LudoEngine.legalTokenIds` validation before applying `MOVE_RESULT` or `SKIP_RESULT`. |
| Firestore member-validated room outcomes & bracket integrity | **Fixed** | Tightened `firestore.rules` so `online_rooms` finished `winnerUids[0]` / `standingsUids[0]` must belong to `existing().memberUids`, alongside atomic ledger-coupled shop/quest/tournament transactions and leaderboard trophy consistency bounds. |
| Daily login streak, power-ups, 45-item Studio economy, 7 rank rewards & 8 achievements | **Fixed** | Added `DAILY_LOGIN_REWARD` server-time (`request.time` UTC `utcDayKey`) validation in `firestore.rules`, `-1` power-up decrement rules, `shopCostMap()` tiered progression (420–3,500 Coins across 27 paid cosmetics spanning Wood, Neon, and 25–35 Win Masterworks), `isRankRewardLedger` for 7 rank-exclusive unlocks (`Silver I`–`Conqueror`), and `isAchievementLedger` verifying 8 online Career Achievements (`ACHIEVEMENT_CLAIM`) and 19 server-validated `ProfileBadge`s. Power-ups remain blocked during online/Bluetooth matches. |
| Full backend server authority (Cloud Functions / Cloud Run RNG, payouts, trophies) | **Needs Follow-Up** | This AI Studio project provisions Firestore + Google Auth without a deployed Cloud Functions / Cloud Run server. Disabling client Firestore writes without a deployed server would break live gameplay (`PERMISSION_DENIED`). True server-side RNG dice, server-computed winners/trophies, and locking `/users`, `/coin_ledger`, `/leaderboard`, `/online_rooms`, and `/online_tournaments` to Admin SDK-only writes require deploying Firebase Cloud Functions / Cloud Run externally. |

## Safeguards Verified

- Authentication & Session Ownership: Google Sign-In via Jetpack `CredentialManager` only; zero anonymous or password auth calls; cross-user reads/writes rejected on `/users/{uid}` and `/users/{uid}/coin_ledger/{txId}`.
- Atomic Coin & Item Ledger Integrity: Shop prices (`shopCostMap()`, 420–3,500 Coins), rank-exclusive unlocks (`isRankRewardLedger`, `Silver I`–`Conqueror`), career achievement claims (`isAchievementLedger`), quest claims (`isDailyMissionLedger` + distinct proof rooms), UTC daily login streaks (`isDailyLoginLedger`), `-1` power-up consumption, tournament entry fees, single refunds, and Final-room-verified 75/25 payouts validated atomically in `/firestore.rules`.
- Offline vs. Online Isolation: Offline/Pass-and-Play/vs-Bots/Friends matches always yield 0 Coins and never increment `quickOnline*` ranked trophy, quest, achievement, or rank-reward metrics. Power-ups (`Lucky Re-Roll`, `Safe Shield`, `Lucky Six`) are restricted strictly to offline local play and disabled in remote matches.
- Build, Emulator & Unit Verification:
  - `firestore.rules` tested via `firebase emulators:exec --only firestore` against `firestore.test.js` (13/13 rule suites pass).
  - Android debug & release Kotlin compilation + JVM/Robolectric test suite verified.

## PoC Verification

1. **Non-Member Winner Injection on Online Match Room**:
   - *Attempt*: Host of finished/playing 2-player room `SPOOF9` (members `[alice_123, bob_456]`) updates `status: "finished"` with `winnerUids: ["charlie_789"], standingsUids: ["charlie_789", "alice_123"]`.
   - *Result*: Blocked (`PERMISSION_DENIED`) by `/firestore.rules` Action 5 check `incoming().winnerUids[0] in existing().memberUids && incoming().standingsUids[0] in existing().memberUids`.
2. **Spoofed Leaderboard Trophy Inflation**:
   - *Attempt*: Authenticated user writes `leaderboard/bob_456` with `trophies: 99999, wins: 1, gamesPlayed: 1, totalCaptures: 0`.
   - *Result*: Blocked (`PERMISSION_DENIED`) by `isValidLeaderboardEntry` metric consistency invariant (`trophies <= gamesPlayed * 22 + wins * 55 + totalCaptures * 4`).
3. **Zero-Trust Direct Coin Manipulation / Fake Quest or Daily Login Claim**:
   - *Attempt*: Signed-in user directly updates `/users/{uid}.coins = 500`, submits future `login_2099-01-01` or inflated jackpot claims, tries duplicate same-day login claim, or increments `powerUpShields` directly.
   - *Result*: Blocked (`PERMISSION_DENIED`) by `utcDayKey(request.time)`, `dailyLoginSpec`, atomic ledger checks, and `-1`-only power-up consume rules.
4. **Cross-Client Event Replay / Illegal Move Injection**:
   - *Attempt*: Guest or peer emits out-of-order `seq <= lastSeq`, mismatched `playerColor`, or an illegal `tokenId` in `MOVE_RESULT` / `ACTION_MOVE`.
   - *Result*: Rejected in `LudoViewModel.startObservingOnlineEvents`, `handleOnlineHostEvent`, and `launchOnlineGuestEventLoop` before state mutation.

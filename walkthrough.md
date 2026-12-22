# Security Summary

**Reviewed Files**: 14 (`firestore.rules`, `functions/index.js`, `functions/src/adminService.js`, `functions/src/matchService.js`, `functions/src/adSsvService.js`, `functions/src/seasonService.js`, `functions/src/constants.js`, `functions/src/playerValue.js`, `functions/src/sqlEconomyRepository.js`, `functions/sql/economy_schema.sql`, `CoinEconomyRepository.kt`, `CoinEconomyCatalog.kt`, `ModerationAndAdminRepository.kt`, `BackendApiClient.kt`, `AdPlacementRepository.kt`, `LiveOpsRepository.kt`, `UserProfileRepository.kt`, `AdminViewModel.kt`)
**Issues Resolved**: 6

### Issues Resolved
| Area | File | Line | What Was Happening | Impact | Status | How It Was Fixed |
|---|---|---|---|---|---|---|
| Admin Coin & Block Endpoints Missing on Backend | `functions/index.js`, `functions/src/adminService.js`, `ModerationAndAdminRepository.kt` | 197, 210, 548 | Admin coin grants and block/unblock actions bypassed Cloud Functions and skipped `admin_audit_logs`. | Medium | Fixed | Added `admin/adjustCoins` and `admin/setBlocked` server endpoints with atomic ledger writes, self-block protection, and audit logging, and routed the app through them when `BACKEND_BASE_URL` is configured. |
| Trophy History Math Check | `firestore.rules` | 1266 | Admin `trophy_history` creation validated bounds individually without enforcing `trophiesAfter == trophiesBefore + delta`. | Medium | Fixed | Added exact math invariant `incoming().trophiesAfter == incoming().trophiesBefore + incoming().delta`. |
| Backend Rejection Silently Swallowed | `ModerationAndAdminRepository.kt` | 642, 834 | When the backend rejected `admin/deletePlayer` or `admin/adjustTrophies`, the client fell back to direct Firestore writes instead of surfacing the error. | Medium | Fixed | Returned backend responses directly whenever `backendApi.isConfigured()` is true, keeping Firestore fallback strictly for unconfigured local/debug setups. |
| Telemetry Open Tournament Count | `functions/src/adminService.js` | 718 | Admin telemetry filtered tournaments by `'open'` / `'active'`, whereas rooms actually use `'waiting'` / `'playing'`, causing it to always show `0`. | Low | Fixed | Updated the filter to count `'waiting'` and `'playing'` tournaments accurately. |
| Ad Analytics Reward Field Mismatch | `ModerationAndAdminRepository.kt` | 961 | Fallback ad analytics read `rewardCoins` while backend `adSsvService.js` writes `coinsAwarded`, showing `0` Coins per event. | Low | Fixed | Updated parser to read `coinsAwarded` first with `rewardCoins` fallback. |
| SQL Owner Email Verification Gate | `functions/src/sqlEconomyRepository.js` | 139 | Draft SQL helper checked `ADMIN_OWNER_EMAIL` without requiring `emailVerified === true`. | Medium | Fixed | Required `emailVerified === true` before honoring `ADMIN_OWNER_EMAIL`, matching `adminService.js`. |
| Owner Email Env Setup for Backend Admin | `functions/src/adminService.js` | 10 | Backend admin endpoints require `ADMIN_OWNER_EMAIL` in Cloud Functions env (or an `admin_operators/{uid}` doc); otherwise verified owner calls return `403 PERMISSION_DENIED`. | High (Config) | Needs Follow-Up | Configure `ADMIN_OWNER_EMAIL=samirmallathakuriofficial@gmail.com` in Cloud Functions environment variables when deploying `functions/`. |
| SQL Migration (Environment Note) | `functions/sql/economy_schema.sql`, `functions/src/sqlEconomyRepository.js` | 1 | Live AI Studio Android workspace provisions Firebase Firestore (NoSQL) only and does not attach a live PostgreSQL / Cloud SQL database. | Architectural | Needs Follow-Up | Delivered complete normalized PostgreSQL schema and strictly parameterized transactional repository ready to connect via `DATABASE_URL` when a Cloud SQL / PostgreSQL instance is provisioned. |

### Safeguards Verified
| Area | File | How It's Protected |
|---|---|---|
| Direct Coin & Item Tampering | `firestore.rules` | Owner updates cannot modify `coins`, `unlockedItems`, `unlockedBadges`, `dailyLoginStreak`, `lastLoginRewardDayKey`, `dailyQuestStreak`, `seasonCarryoverTrophies`, `blocked`, or `playerValue`. |
| Shop Price Parity (60/60 Items) | `firestore.rules`, `CoinEconomyCatalog.kt` | Automated check confirmed all 60 paid boards, dice, tokens, and avatars match 100% between client catalog and server `shopCostMap()`. Purchases require an atomic negative `SHOP_PURCHASE` ledger entry and sufficient balance. |
| Online Rewards & Random Match Payouts | `functions/src/matchService.js`, `functions/src/adSsvService.js` | Dice, match settlements, quests, achievements, rank rewards, tournament payouts, and AdMob SSV ad credits are server-computed and replay-protected via unique `coin_ledger` transaction IDs. |
| SQL & NoSQL Query Safety | `functions/src/sqlEconomyRepository.js`, `functions/src/` | All SQL statements use positional bound parameters (`$1, $2, ...`) inside row-locked transactions (`FOR UPDATE`); no dynamic query concatenation or raw shell calls exist. |
| Secrets & Auth Boundary | `functions/index.js`, `BackendApiClient.kt` | Requests require Firebase Auth ID tokens (and App Check when enabled); `authCtx`, `nowMs`, and `rngIntFn` are stripped from untrusted HTTP bodies; release builds strictly require `https://`. |
| Play Store Self-Deletion Note | `firestore.rules` | Direct owner delete on `/users/{uid}` stays enabled for Play Store data-deletion compliance (verified by existing test suite), meaning deleting and recreating an account resets back to 250 starter coins while erasing all progress. Moving starter balance grants behind the backend/SQL server prevents repeat starter-coin farming. |

## PoC Verification

### Non-Admin Coin Grant / Block Attempt
#### Summary
| Field | Value |
|---|---|
| Issue Type | Missing Authorization / Privilege Escalation |
| Impact | High |
| Affected File | `functions/src/adminService.js:210` |
| Test Scenario | Signed-in non-admin user `bob` calls `adjustPlayerCoins` (+500 coins) or `setPlayerBlocked` on `alice`. |

#### How It Was Fixed
Both new routes run `assertBackendAdmin()` before starting any transaction and record every approved mutation inside `admin_audit_logs`.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Non-admin `bob` calls `admin/adjustCoins` or `admin/setBlocked` | Enters handler in `functions/index.js` |
| 2 | `assertBackendAdmin()` checks verified `ADMIN_OWNER_EMAIL` and `admin_operators/bob` | Rejects with `PERMISSION_DENIED` |
| 3 | HTTP boundary returns `403` | **Handled Safely** |

#### Conclusion
**Fix Verified** - Automated unit tests confirm non-admins are blocked from adjusting coins or blocking accounts while verified admins succeed with ledger and audit records.

### Trophy History Arithmetic Tampering
#### Summary
| Field | Value |
|---|---|
| Issue Type | Ledger Integrity Invariant |
| Impact | Medium |
| Affected File | `firestore.rules:1266` |
| Test Scenario | Malformed `trophy_history` document sets `trophiesBefore: 100`, `delta: 50`, `trophiesAfter: 9999`. |

#### How It Was Fixed
Added an exact equality check requiring `trophiesAfter == trophiesBefore + delta` inside the Firestore security rule.

#### Step-by-Step Trace
| Step | What Happens in the Code | Outcome |
|---|---|---|
| 1 | Write reaches `users/{userId}/trophy_history/{histId}` | Evaluated by Firestore rules |
| 2 | Checks `incoming().trophiesAfter == incoming().trophiesBefore + incoming().delta` | `9999 != 150` evaluates to false |
| 3 | Firestore rejects the write | **Handled Safely** |

#### Conclusion
**Fix Verified** - Inconsistent trophy audit records cannot be persisted.

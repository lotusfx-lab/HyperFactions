# Roadmap and status

Status legend: ✅ implemented and covered by tests/build; 🟡 implemented but not fully
verified; 🧩 adapter/skeleton present; ⬜ planned.

## Phase 0 — Foundation

| Item | Status | Notes |
|---|---|---|
| Multi-module Gradle build | 🟡 | api/core/storage/platform-bukkit; versioned loader builds under `platforms/`. |
| Java 8 compatibility rules | ✅ | `--release 8` for API/core/storage/Bukkit. |
| Dependency pinning | 🟡 | Version catalog; platform matrix documented. |
| MIT license and repository docs | ✅ | README, architecture, roadmap, platform docs. |
| CI workflows | ⬜ | GitHub Actions matrix. |

## Phase 1 — Core foundation

| Item | Status |
|---|---|
| Immutable API models and repository contracts | 🟡 |
| YAML config loader, validation and reload snapshot | ⬜ |
| Language manager + MiniMessage→legacy renderer | ⬜ |
| Command registry/dispatcher and YAML overrides | ⬜ |
| Data-driven GUI engine | ⬜ |
| SQLite/MySQL/PostgreSQL storage and migrations | ⬜ |
| Async executor, caches and lifecycle | ⬜ |

## Phase 2 — Factions gameplay

| Item | Status |
|---|---|
| Create/disband/rename/tag/description/color/open | ⬜ |
| Invite/join/leave/kick/ban | ⬜ |
| Roles and role permission matrix | ⬜ |
| Relations: ally, truce, enemy, neutral, requests | ⬜ |
| Homes, multiple homes, warmup teleports | ⬜ |
| Warps, password warps, costs | ⬜ |
| Power, regeneration, death/kill changes, overclaim | ⬜ |
| Claims, unclaim, unclaim-all, autoclaim, map | ⬜ |
| Claim flags and protection listeners | ⬜ |
| Faction chat channels and spy | ⬜ |
| Faction bank, taxes, transaction ledger | ⬜ |
| Vault bridge and internal fallback economy | ⬜ |
| PlaceholderAPI expansion | ⬜ |

## Phase 3 — Kitchen sink

| Item | Status |
|---|---|
| Quest engine, YAML quests, progress, rewards, GUI | ⬜ |
| Faction levels/XP and upgrades | ⬜ |
| Shields and new-faction protection | ⬜ |
| Wars, scores, rewards, war GUI | ⬜ |
| Sieges and territory capture | ⬜ |
| Faction chests | ⬜ |
| Territory taxes and upkeep | ⬜ |
| Leaderboards | ⬜ |
| Admin tools, audit log, backup | ⬜ |
| Custom YAML commands | ⬜ |

## Phase 4 — Languages and polish

| Item | Status |
|---|---|
| Complete English language file | ⬜ |
| 20 built-in languages + fallback | ⬜ |
| Player locale auto-selection | ⬜ |
| Config reference and command/permission docs | ⬜ |
| API Javadoc and examples | ⬜ |

## Phase 5 — Platforms

| Platform | Target | Status |
|---|---|---|
| Bukkit/Spigot/Paper/Purpur | 1.8.8–26.3, one Java 8 jar | 🟡 |
| Folia | 1.20+ / 26.x | ⬜ |
| Glowstone | Bukkit API subset | ⬜ |
| SpongeAPI 8 | 1.16.5 generation | ⬜ |
| SpongeAPI 21 | 26.x generation | ⬜ |
| Fabric 1.20.1 | Java 17 | ⬜ |
| Fabric 1.21.1 | Java 21 | ⬜ |
| Fabric 26.3 | Java 21 | ⬜ |
| Forge 1.20.1 | Java 17 | ⬜ |
| NeoForge 26.3 | Java 21 | ⬜ |

## Phase 6 — Release

| Item | Status |
|---|---|
| Unit tests for API/core | ⬜ |
| SQLite storage integration tests | ⬜ |
| MockBukkit adapter tests | ⬜ |
| GitHub Actions (core + platform matrix) | ⬜ |
| Reproducible shaded jars and checksums | ⬜ |
| First public release | ⬜ |

## Definition of done for 1.0

- Core + Bukkit jar builds reproducibly and passes unit/MockBukkit tests.
- Claims, factions, economy, quests, upgrades, wars, sieges, chests, taxes and GUIs are
  usable through commands and menus on Bukkit 1.8.8 and 26.3.
- SpongeAPI 21 and one Fabric/NeoForge version compile in CI; limitations documented.
- English is complete; 20 language files load with fallback.
- A new server can install the jar, run `/f`, and complete the first-run setup without
  reading source code.

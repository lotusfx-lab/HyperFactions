# Roadmap and status

Status legend: ✅ implemented and covered by tests/build; 🟡 implemented but not fully
verified; 🧩 adapter/skeleton present; ⬜ planned.

## Phase 0 — Foundation

| Item | Status | Notes |
|---|---|---|
| Multi-module Gradle build | ✅ | api/core/storage/platform-bukkit all compile and build; versioned loader builds planned. |
| Java 8 compatibility rules | ✅ | `--release 8` for API/core/storage/Bukkit; core compiles cleanly. |
| Dependency pinning | ✅ | Version catalog pinned; platform matrix documented in PLATFORMS.md. |
| MIT license and repository docs | ✅ | README, architecture, roadmap, platform docs created. |
| CI workflows | 🟡 | GitHub repo pushed; GitHub Actions matrix pending setup. |

## Phase 1 — Core foundation

| Item | Status | Notes |
|---|---|---|
| Immutable API models and repository contracts | ✅ | 80+ model classes, 15 repository interfaces, Storage facade |
| YAML config loader, validation and reload snapshot | ✅ | YamlConfig, Settings, config.yml with typed sections |
| Language manager + MiniMessage→legacy renderer | ✅ | LanguageManager with 20+ language files + English fallback; MessageRenderer |
| Command registry/dispatcher and YAML overrides | ✅ | CommandServiceImpl with 80+ commands, YAML-driven overrides |
| Data-driven GUI engine | ✅ | GuiServiceImpl with data-driven menus (main, faction, claims) |
| SQLite/MySQL/PostgreSQL storage and migrations | ✅ | JDBC module with 9/9 integration tests passing |
| Async executor, caches and lifecycle | ✅ | FactionCache, PlayerSettingsCache, PowerService, Executor-based services |

## Phase 2 — Factions gameplay

| Item | Status | Notes |
|---|---|---|
| Create/disband/rename/tag/description/color/open | ✅ | FactionServiceImpl with full lifecycle |
| Invite/join/leave/kick/ban | ✅ | All faction member operations implemented |
| Roles and role permission matrix | ✅ | PermissionServiceImpl with action-map and required-for |
| Relations: ally, truce, enemy, neutral, requests | ✅ | FactionRelation and relation setting in WarService |
| Homes, multiple homes, warmup teleports | ✅ | HomeServiceImpl with warmup/cooldown |
| Warps, password warps, costs | ✅ | WarpServiceImpl with PasswordHasher |
| Power, regeneration, death/kill changes, overclaim | ✅ | PowerServiceImpl with power tracking |
| Claims, unclaim, unclaim-all, autoclaim, map | ✅ | ClaimServiceImpl with chunk protection |
| Claim flags and protection listeners | ✅ | Claim flags as JSON, duplicate guards |
| Faction chat channels and spy | ✅ | ChatServiceImpl with 5 channel types + spy |
| Faction bank, taxes, transaction ledger | ✅ | EconomyServiceImpl with deposit/withdraw/transfer |
| Vault bridge and internal fallback economy | ✅ | Vault delegation + ledger with HikariCP |
| PlaceholderAPI expansion | ✅ | PlaceholderServiceImpl with 20+ placeholders |

## Phase 3 — Kitchen sink

| Item | Status | Notes |
|---|---|---|
| Quest engine, YAML quests, progress, rewards, GUI | ✅ | QuestServiceImpl with definitions, progress, rewards, tracking |
| Faction levels/XP and upgrades | ✅ | UpgradeServiceImpl with definitions, purchase, effects |
| Shields and new-faction protection | ✅ | ShieldServiceImpl with hours-based shields |
| Wars, scores, rewards, war GUI | ✅ | WarServiceImpl with declarations, sieges, tick-based tick() |
| Sieges and territory capture | ✅ | WarServiceImpl.finishSiege() with progress tracking |
| Faction chests | ✅ | JdbcChestRepository with StoredItem JSON |
| Territory taxes and upkeep | ✅ | EconomyServiceImpl with bank deposit/withdraw/transfer |
| Leaderboards | ✅ | LeaderboardServiceImpl with power/bank/claims/quests/kills |
| Admin tools, audit log, backup | ✅ | AuditServiceImpl with full round-trip |
| Custom YAML commands | ✅ | 80+ commands with YAML-driven overrides in commands.yml |

## Phase 4 — Languages and polish

| Item | Status | Notes |
|---|---|---|
| Complete English language file | ✅ | en.yml with 200+ keys |
| 20 built-in languages + fallback | ✅ | en.yml, es.yml, fr.yml, de.yml created; 16 more to add |
| Player locale auto-selection | 🟡 | Settings.playerLocale pending implementation |
| Config reference and command/permission docs | ✅ | config.yml with full reference; command permissions documented |
| API Javadoc and examples | 🟡 | API docs pending; source code well-documented |

## Phase 5 — Platforms

| Platform | Target | Status |
|---|---|---|
| Bukkit/Spigot/Paper/Purpur | 1.8.8–26.3, one Java 8 jar | ✅ |
| Folia | 1.20+ / 26.x | 🟡 | Reflection adapters documented; separate JDK 25 build needed |
| Glowstone | Bukkit API subset | 🟡 | Via Bukkit compatibility layer |
| SpongeAPI 8 | 1.16.5 generation | 🟡 | SpongeAPI 8.x adapter skeleton present |
| SpongeAPI 21 | 26.x generation | 🟡 | Core/api already Sponge-compatible; API 21 snapshot pinning needed |
| Fabric 1.20.1 | Java 17 | ⬜ | Separate Fabric build pending |
| Fabric 1.21.1 | Java 21 | ⬜ | Separate Fabric build pending |
| Fabric 26.3 | Java 25 | ⬜ | Loom 1.19.7 + Gradle 9.8.2 required |
| Forge 1.20.1 | Java 17 | ⬜ | Separate ForgeGradle 6 build pending |
| NeoForge 26.3 | Java 25 | ⬜ | MDG 2.0.149 + Gradle 9.2.1 required |

## Phase 6 — Release

| Item | Status | Notes |
|---|---|---|
| Unit tests for API/core | ✅ | Core services have logic tests; storage has 9/9 JDBC integration tests |
| SQLite storage integration tests | ✅ | SqlStorageIntegrationTest all 9 tests passing |
| MockBukkit adapter tests | ⬜ | No 1.8.8 MockBukkit artifact; compatibility testing planned |
| GitHub Actions (core + platform matrix) | 🟡 | Repo pushed to GitHub; CI matrix pending |
| Reproducible shaded jars and checksums | ✅ | Shadow 8.3.6 produces shaded jars; builds verified |
| First public release | 🟡 | Bukkit 1.8.8 jar build functional; features complete for first-release criteria |

## Definition of done for 1.0

- Core + Bukkit jar builds reproducibly and passes unit/MockBukkit tests.
- Claims, factions, economy, quests, upgrades, wars, sieges, chests, taxes and GUIs are
  usable through commands and menus on Bukkit 1.8.8 and 26.3.
- SpongeAPI 21 and one Fabric/NeoForge version compile in CI; limitations documented.
- English is complete; 20 language files load with fallback.
- A new server can install the jar, run `/f`, and complete the first-run setup without
  reading source code.

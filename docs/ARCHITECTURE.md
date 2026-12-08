# Architecture

This document describes the design of Hyper Factions and the reasons behind the main
decisions. It is the reference for contributors and for platform adapter authors.

## 1. Goals and constraints

| Goal | Consequence |
|---|---|
| One core, many platforms | No Bukkit/Sponge/Fabric/Forge types in `api` or `core`. |
| Minecraft 1.8.8 → 26.3 on Bukkit | Compile Bukkit adapter against Spigot 1.8.8, use reflection for post-1.8 APIs, emit Java 8 bytecode. |
| Modern platforms | Sponge/Fabric/Forge adapters are separate builds with their own Java target and Minecraft version. |
| Local and cloud storage | Repository interfaces + JDBC implementation; SQLite local, MySQL/MariaDB and PostgreSQL cloud. |
| Full configurability | YAML config, command definitions, GUI definitions, quest definitions, language files. |
| Safe concurrency | All storage is async; chunk protection reads an in-memory claim index. |
| Maintainability | Immutable API models, small services, explicit interfaces, constructor injection, no global mutable state. |
| Testability | Core is plain Java; repositories are interfaces; MockBukkit tests the Bukkit adapter. |

### Non-goals

- A proxy (Velocity/BungeeCord) adapter is out of scope; territories are server-side.
- A single Fabric/Forge jar cannot span every Minecraft version: mappings and loader APIs
  change. Those platforms are built per version from the same core.
- Cross-server Redis pub/sub is not in the first release. The database is the source of
  truth and an optional refresh interval keeps multiple servers reasonably fresh.

## 2. Modules

```mermaid
graph TD
  API[api]
  CORE[core]
  STORAGE[storage]
  BUKKIT[platform-bukkit]
  SPONGE8[platform-sponge-api8]
  SPONGE21[platform-sponge-api21]
  FABRIC[platforms/fabric/*]
  FORGE[platforms/forge/*]
  NEOFORGE[platforms/neoforge/*]

  CORE --> API
  STORAGE --> API
  BUKKIT --> CORE
  BUKKIT --> STORAGE
  SPONGE8 --> CORE
  SPONGE8 --> STORAGE
  SPONGE21 --> CORE
  SPONGE21 --> STORAGE
  FABRIC --> CORE
  FABRIC --> STORAGE
  FORGE --> CORE
  FORGE --> STORAGE
  NEOFORGE --> CORE
  NEOFORGE --> STORAGE

  BUKKIT -. contains .-> CORE
  BUKKIT -. contains .-> STORAGE
```

### `api`

The public and stable surface:

- Immutable domain models (`Faction`, `Claim`, `QuestDefinition`, `War`, ...).
- Service interfaces (`FactionService`, `ClaimService`, `EconomyService`, ...).
- Repository contracts used by `core` and implemented by `storage`.
- Platform SPI (`Platform`, `PlatformPlayer`, `Scheduler`, `MenuItem` rendering hooks).
- Internal event types and the event bus contract.
- Utility value types (`Location`, `ChunkKey`, `Money`).

`api` has no third-party runtime dependencies. It compiles with `--release 8`.

### `core`

The implementation:

- Service implementations and caches.
- YAML config, language and GUI/quest loading.
- Command registry/dispatcher.
- Claim protection rules and power calculation.
- Economy, quests, upgrades, wars, sieges, shields, taxes, leaderboards.
- Lifecycle/bootstrap: load config → connect storage → migrate → warm caches → register
  commands/listeners → start scheduled tasks.

`core` may use Adventure (MiniMessage), Caffeine, SnakeYAML and Gson. Those are shaded and
relocated in each distributable jar. They are not exposed in the API.

### `storage`

Implements the repository contracts with plain JDBC and HikariCP:

- SQL dialect abstraction for SQLite, MySQL/MariaDB and PostgreSQL.
- Versioned SQL migrations (`V1__init.sql`, ...) per dialect.
- Prepared statements only; no string-concatenated user input.
- Transactional claim/economy operations with database constraints as the final guard.
- Async repository methods returning `CompletableFuture`.

### Platform adapters

Each adapter translates native APIs to the core SPI:

- online players, worlds, locations, messages, titles, action bars, sounds, items
- scheduler (global/async/entity/region)
- permissions
- native event listeners for block, entity, combat, movement, chat and inventory events
- command registration (the core dispatcher owns parsing; the adapter only registers roots)
- menu inventory rendering and click routing
- economy bridge (Vault on Bukkit; internal elsewhere)

## 3. Compatibility strategy

### Bukkit family

The adapter compiles against `spigot-api:1.8.8-R0.1-SNAPSHOT` and targets Java 8. It avoids
post-1.8 methods in compiled code and isolates differences behind `VersionAdapter`:

- material/name matching and legacy data values
- sounds and particles
- titles/action bars (1.8 APIs vs modern Adventure)
- chat/hex color support
- item serialization and NBT
- Folia schedulers (reflection; no compile dependency)
- optional integrations (Vault, PlaceholderAPI, LuckPerms, WorldGuard)

Messages are rendered by `core` to a version-aware legacy string using section signs and
`§x§R§R§G§G§B§B` hex sequences on 1.16+, with nearest legacy color fallback on older
clients. This avoids Adventure classpath conflicts with other plugins and works on every
Bukkit implementation, including Glowstone.

### Sponge

Two adapters share source where practical:

- `platform-sponge-api8` for the API 8 generation (1.16.5-era).
- `platform-sponge-api21` for the API 21 generation (26.x-era).

Each is compiled against the matching SpongeAPI and packaged with its own
`META-INF/sponge_plugins.json`/plugin annotation. The core remains unchanged.

### Fabric / Forge / NeoForge

Mappings, loader entrypoints and event signatures differ per Minecraft version. The
`platforms/` tree therefore contains independent Gradle builds:

- Fabric: one build per supported Minecraft version (1.20.1, 1.21.1, 26.3 initially).
- Forge: 1.20.1 build.
- NeoForge: 26.3 build.

Each build consumes the published `api`/`core`/`storage` artifacts (local Maven repository
or composite build) and shades/relocates the same libraries. Adapter code is intentionally
small and delegates to the shared core.

## 4. Domain model and invariants

### Factions

- A faction has a UUID, unique case-insensitive name, optional tag, leader and members.
- A player belongs to at most one faction. Membership is enforced by a unique index on
  `player_id` in `hf_members`.
- Roles form a strict hierarchy: `LEADER > OFFICER > MEMBER > RECRUIT`.
- The leader cannot leave without transferring leadership or disbanding.
- Relations are symmetric and stored once with a normalized pair of faction ids.

### Claims

- A chunk is identified by `(world, chunkX, chunkZ)`. The database primary key makes
  double-claiming impossible even with multiple servers.
- Claim ownership is cached in memory for synchronous protection checks.
- Claim flags (`PVP`, `EXPLOSIONS`, `FIRE`, `BUILD`, `CONTAINERS`, `INTERACT`, ...) are
  tri-state: inherit faction default, explicitly allow, explicitly deny.
- Power gates claiming. A faction may exceed its power (overclaim) only if configured;
  enemies can then overclaim the weakest chunk.

### Economy

- `Money` is a `BigDecimal` value with scale 2 and a configured currency code.
- Player balances use Vault when available (Bukkit); faction and server accounts always use
  the internal ledger.
- Withdrawals are conditional (`balance >= amount`) inside a DB transaction and append a
  ledger row. No floating-point arithmetic in storage.

### Quests

- Definitions are immutable after load and identified by a stable string id.
- Progress is a map of objective index → amount, persisted as JSON.
- Completion and reward claiming are separate steps so a crash cannot duplicate rewards.
- Reward granting is idempotent: the progress row moves to `COMPLETED` only after the
  reward transaction commits.

### Wars and sieges

- A war has an attacker, defender, state, score and optional time limit.
- Sieges reference a claim and have a progress value, start/end times and state.
- Territory protection bypass is explicit: only participants in an active siege can break
  the target claim's protection for siege-relevant actions.

## 5. Threading model

| Work | Thread |
|---|---|
| Config/message/menu/quest loading | startup thread, then async on reload |
| Initial cache warmup | startup thread with a bounded wait |
| DB reads/writes | `AsyncExecutor` |
| Claim protection | event thread, read-only cache |
| Faction/command mutations | command thread; persist async, update cache on success |
| Teleports, inventories, entity effects | platform main/region thread |
| Power regeneration, taxes, autosave, war ticks | scheduler (global timer) |

Rules:

- Never call a repository from a platform event thread.
- Never touch a Bukkit/Sponge/Fabric/Forge object from an async thread. Use
  `Scheduler.runSync` / `runAtEntity`.
- The claim index is the only mutable shared state read by protection listeners. It uses
  `ConcurrentHashMap`; updates are atomic per key.
- Writes use optimistic `version` columns for factions and conditional SQL for balances.

## 6. Configuration

```text
plugins/HyperFactions/
  config.yml
  commands.yml
  permissions.yml
  guis/
    main.yml
    faction.yml
    members.yml
    claims.yml
    bank.yml
    quests.yml
    upgrades.yml
    war.yml
    leaderboard.yml
    settings.yml
    admin.yml
  quests/
    starter.yml
    combat.yml
    economy.yml
    territory.yml
  upgrades.yml
  languages/
    en.yml
    ru.yml
    ...
```

- Defaults are extracted from the jar only when a file is missing; existing files are never
  overwritten.
- `config-version` allows future migrations.
- Reload validates everything into a new immutable snapshot before swapping. A failed
  reload leaves the old snapshot active.
- Unknown keys are logged at debug level; invalid enum values fail the reload with a clear
  message and file path.

## 7. Commands

- A `CommandDefinition` describes a root command and its subcommands: names, aliases,
  permission, player-only, cooldown, usage and enabled flag.
- `commands.yml` can override the root aliases and per-subcommand aliases/permissions/
  cooldowns/enabled state.
- The dispatcher resolves aliases, checks permissions/cooldowns, parses arguments, and
  delegates to a `SubCommand`.
- Tab completion is generated from the same definitions.
- `/f help` and the help GUI are generated from the registry, never hard-coded.
- Custom YAML commands can run a sequence of actions (message, console command, economy
  transfer) without writing Java.

## 8. GUIs

A GUI is a pure model:

```text
MenuDefinition → MenuView (title, rows, MenuItemView[])
MenuItemView (slot, material, amount, name, lore, enchantments, skull, actions)
```

The platform adapter renders the `MenuView` into a native inventory and maps clicks back to
`MenuClick(player, slot, clickType, shift)`. Actions are parsed from YAML:
`command`, `message`, `open`, `close`, `back`, `next`, `previous`, `refresh`, `sound`,
`console`, `pay`, `give`. Conditions support permission, faction role, relation, balance and
placeholder comparisons. Pagination is handled in core, so every platform gets it.

## 9. Platform SPI

```java
public interface Platform {
    PlatformType type();
    String mcVersion();
    int minorVersion();
    Path dataDirectory();
    Scheduler scheduler();
    Optional<PlatformPlayer> player(UUID id);
    Optional<PlatformPlayer> player(String name);
    Collection<PlatformPlayer> onlinePlayers();
    void broadcast(String legacyText);
    void registerCommandRoot(String name, String... aliases);
}
```

`PlatformPlayer` exposes only platform-neutral operations (identity, location, permissions,
messages, teleport, effects). `Platform` is created by the adapter before core bootstrap.
`MenuItemRenderer` and `MenuPlatform` are implemented by adapters and registered with
`GuiService`.

## 10. Persistence and migrations

- `schema_version` tracks applied migrations.
- Migration files are immutable once released; fixes are new migrations.
- DDL is dialect-specific; DML uses a small dialect adapter for upserts and limits.
- Every table uses `snake_case`; every foreign key has an index.
- Factions, claims, members and economy accounts are loaded into typed caches at startup.
- A configurable `storage.sync-interval-seconds` refreshes faction/claim rows for
  multi-server deployments. `0` disables polling.

## 11. Security

- All SQL uses prepared statements.
- Faction/player input is validated (name/tag length, allowed characters, MiniMessage
  sanitization for user-controlled display strings).
- GUI actions are permission-checked at execution time, not only when rendered.
- Economy mutations are transactional and audited.
- Command cooldowns are per-player and per-command.
- No `eval`, reflection on arbitrary class names, or deserialization of untrusted Java
  objects. Item/quest data is parsed with bounded JSON/YAML readers.
- Passwords for password-protected warps are hashed with PBKDF2-HMAC-SHA256 and never
  returned by commands.

## 12. Testing

- `api`: model/value-object tests (Java 8).
- `core`: service, claim math, power, relations, command parsing, config validation,
  MiniMessage-to-legacy rendering, quest progression, economy transactions.
- `storage`: SQLite in-memory/temporary-file integration tests for every repository;
  H2 compatibility tests; optional Testcontainers profile for MySQL/PostgreSQL in CI.
- `platform-bukkit`: MockBukkit tests for plugin enable/disable, command registration,
  menu rendering/clicks and protection listeners. These run on Java 21 with a modern
  Paper API; production classes remain Java 8.
- Platform adapter smoke tests compile each versioned module in CI.

## 13. Decisions (ADRs)

| # | Decision | Reason |
|---|---|---|
| 1 | Java 8 bytecode for API/core/Bukkit | Needed for 1.8.8 servers; modern Java can load older bytecode. |
| 2 | No Bukkit types in API/core | Enables Sponge/Fabric/Forge without duplicating logic. |
| 3 | Legacy text output, Adventure only internally | Avoids conflicts with platform Adventure versions; works everywhere. |
| 4 | JDBC + repository interfaces, no ORM | Predictable SQL, small dependency surface, easy dialect support. |
| 5 | Database constraints for claims/accounts | Correct under concurrency and multiple servers. |
| 6 | YAML-defined menus and quests | Server owners can extend without code; testable pure models. |
| 7 | Versioned loader builds | Fabric/Forge mappings are not stable across Minecraft versions. |
| 8 | HikariCP 4/Caffeine 2 for Java 8 | Latest major versions require Java 11+. |
| 9 | Shade and relocate internal libraries | Zero classpath conflicts with other plugins; one jar install. |
| 10 | MIT license | Simple, permissive, consistent with the author's other projects. |

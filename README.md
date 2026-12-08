# HyperFactions

**A universal Factions plugin for Minecraft servers.**  
Single ~600 KB drop-in JAR for Bukkit / Spigot / Paper / Purpur / Folia / Glowstone and Fabric.  
Runtime dependencies are downloaded automatically at server start.

[![Release](https://img.shields.io/github/v/tag/lotusfx-lab/HyperFactions?include_prereleases&sort=semver&label=release)](https://github.com/lotusfx-lab/HyperFactions/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](LICENSE)
[![Minecraft](https://img.shields.io/badge/Minecraft-1.8.8%2B-brightgreen)](https://www.minecraft.net/)
[![Java](https://img.shields.io/badge/Java-8%2B-blue)](https://openjdk.org/)

**Repository:** https://github.com/lotusfx-lab/HyperFactions  
**Releases:** https://github.com/lotusfx-lab/HyperFactions/releases  
**Version:** `1.0.0`

---

## Features

### Factions & Claims
- Chunk territories with claim flags, safezones and warzones
- Overclaiming, protection rules and per-faction settings
- Faction roles: **leader, officer, member, recruit**
- Invites, alliances, truces, enemies, neutral relations
- Faction homes, warps, chat channels and leaderboards
- Disband, transfer, rename and admin tools

### Economy
- Faction bank, taxes, transaction ledger
- Upgrades and level system
- Internal economy + **Vault** bridge
- Optional economy provider integration

### Quests & Upgrades
- YAML-driven quests with objectives and rewards
- Faction upgrades configured in `upgrades.yml`
- Quest progress tracking per faction / player

### War, Sieges & Shields
- War declarations, siege tracking, shield timers
- Cooldowns, schedules, logs and rewards
- Protection bypass rules during sieges

### Configuration
- `config.yml`, `commands.yml`, `permissions.yml`
- 4 built-in languages: **English, Spanish, French, German**
- Data-driven menus, messages, quests, upgrades
- **Database:** `sqlite` *(default)* · `mysql` · `mariadb` · `postgresql` · `h2`
- **PlaceholderAPI** `%hyperfactions_*%` ready
- **LuckPerms** permission hooks + built-in fallback
- **Adventure MiniMessage** version-safe formatting
- **Update checker**: GitHub releases + config-version checks
- Config migration: detects newly added keys and can merge them safely
- Bootstrap runtime dependency download

### Platforms
- Bukkit · Spigot · Paper · Purpur · Folia · Glowstone
- Fabric *(bootstrap + shared core packaging)*
- One universal `plugin.yml` + `fabric.mod.json` JAR

---

## Installation

### Requirements
- **Java 8+** to run (built with JDK 21; output targets Java 8 bytecode on Bukkit)
- **Minecraft:** Bukkit-family 1.8.8+; Fabric per matching API version
- No external libraries to install yourself

### Quick Start

1. **Download** [`HyperFactions-1.0.0.jar`](https://github.com/lotusfx-lab/HyperFactions/releases/latest)
2. Put it in your server **`plugins/`** folder *(Bukkit family)* or **`mods/`** *(Fabric)*
3. **Start the server.** First start:
   - Copies default `config.yml`, `commands.yml`, `permissions.yml`, `languages/`, `menus/`
   - Downloads required runtime libraries into `plugins/HyperFactions/libs/`
   - Attempts to fetch optional **Vault** + **PlaceholderAPI** *(if not already installed and `bootstrap.download-optional-plugins: true`)*
4. **Optional** plugins:
   - **Vault** + any Vault economy provider for money features
   - **PlaceholderAPI** for `%hyperfactions_*%`
   - **LuckPerms** for advanced permissions
5. **Restart once** if optional plugins were just downloaded
6. Edit `plugins/HyperFactions/config.yml`
7. Reload with **`/hyperfactions reload`** or **`/f admin reload`**

### Minimal `config.yml`
```yaml
database:
  type: sqlite            # sqlite | mysql | mariadb | postgresql | h2
  file: hyperfactions.db

update-checker:
  enabled: false
  check-config-updates: true
  auto-update-config: false

language: en
```
*(All shipped keys are documented inside `config.yml`.)*

---

## Database

Server owners pick storage in `config.yml`:

```yaml
database:
  type: sqlite        # sqlite | mysql | mariadb | postgresql | h2
  file: hyperfactions.db

  host: 127.0.0.1
  port: 3306          # MySQL=3306 · PostgreSQL=5432
  database: hyperfactions
  username: root
  password: ""

  table-prefix: ""    # extra prefix after mandatory hf_
  pool-size: 8
  connection-timeout-ms: 10000
  use-ssl: false
  auto-migrate: true
```

- **sqlite:** `file` (relative to `plugins/HyperFactions/`) — no external server
- **mysql:** MySQL server · **mariadb:** MariaDB server (MySQL driver)
- **postgresql:** PostgreSQL server · alias `postgres`
- **h2:** embedded H2 database
- Drivers (SQLite, MySQL, MariaDB via MySQL connector, PostgreSQL, H2) are downloaded automatically at startup
- Migrations run automatically when `auto-migrate: true`

---

## Update Checker

### Plugin updates (GitHub)
```yaml
update-checker:
  enabled: true                 # check GitHub Releases
  repo: lotusfx-lab/HyperFactions
  notify-admins: true
  check-interval-hours: 24
```
When a newer `vX.Y.Z` release exists on GitHub, the console (and admins, if enabled) are notified with a download link.  
Checks run at startup, repeat every `check-interval-hours`, and re-run on `/hyperfactions reload`.

### Config updates
```yaml
update-checker:
  check-config-updates: true    # scan for newly added keys
  auto-update-config: false     # backup + merge missing keys (existing values preserved)
```
- Shipped `config-version` is compared against your file's `config-version`
- New keys added by plugin updates are listed in the console
- With `auto-update-config: true`, HyperFactions **backs up** `config.yml` → `config.bak-vN.yml`, **merges only missing keys**, and **never overwrites** server-owner values
- Reload anytime: `/hyperfactions reload`

### Bootstrap
```yaml
bootstrap:
  download-dependencies: true      # Adventure, JDBC drivers, etc.
  download-optional-plugins: true  # Vault + PlaceholderAPI if missing
```

---

## Commands

Main command: **`/factions`** · aliases **`/f` · `/hf` · `/faction`**

| Area | Examples |
|------|----------|
| Factions | `f create`, `f disband`, `f info`, `f members`, `f list`, `f rename`, `f tag`, `f leader`, `f invite`, `f join`, `f leave`, `f kick`, `f promote`, `f demote`, `f transfer`, `f motd`, `f description` |
| Claims | `f claim`, `f unclaim`, `f unclaimall`, `f map`, `f safezone`, `f warzone`, `f flag`, `f scan` |
| Homes & Warps | `f home`, `f sethome`, `f warp`, `f setwarp`, `f delwarp`, `f warps` |
| Chat | `f chat`, `f spy`, `f channel` |
| Economy | `f bank`, `f deposit`, `f withdraw`, `f pay`, `f ledger`, `f tax` |
| Quests | `f quests`, `f quest`, `f progress` |
| Upgrades | `f upgrades`, `f upgrade`, `f shield`, `f siege`, `f war` |
| Power | `f power`, `f top`, `f leaderboard` |
| Admin | `f admin`, `f reload`, `f version`, `f debug`, `f save` |
| Plugin | `/hyperfactions reload`, `/hyperfactions version` |

Full generated lists ship in **`commands.yml`** and `docs/COMMANDS.md`.  
Commands, aliases, permissions and messages are configurable.

### Permissions
- Per-node: `hyperfactions.*`, `hyperfactions.admin`, `hyperfactions.factions`, `hyperfactions.claim`, `hyperfactions.home`, `hyperfactions.economy`, `hyperfactions.war`, `hyperfactions.quests`, `hyperfactions.reload`, `hyperfactions.version`, `hyperfactions.chat`, `hyperfactions.spy`, `hyperfactions.upgrades`, `hyperfactions.info`, `hyperfactions.list`, `hyperfactions.members`, `hyperfactions.faction.*`, …
- Faction groups: **leader**, **officer**, **member**, **recruit** *(see `permissions.yml`)*
- **LuckPerms** recommended; built-in fallback checks faction role
- Op/`hyperfactions.*` grants everything

---

## Placeholders

With **PlaceholderAPI**, HyperFactions registers `%hyperfactions_*%`. Examples:

```
%hyperfactions_faction%        Faction name
%hyperfactions_power%          Player power
%hyperfactions_power_total%    Faction power
%hyperfactions_balance%        Faction bank
%hyperfactions_bank%           Faction bank (alias)
%hyperfactions_rank%           Faction role
%hyperfactions_tag%            Faction tag
%hyperfactions_online%         Online members
```

See `docs/API.md` + `PlaceholderService` for the full list.

---

## Build

Requires **JDK 21**.

```bash
git clone https://github.com/lotusfx-lab/HyperFactions.git
cd HyperFactions

./gradlew clean build          # Bukkit shadow JAR
./gradlew :platform-fabric:shadowJar   # Fabric shadow JAR
```

Outputs:
```text
platform-bukkit/build/libs/HyperFactions-1.0.0.jar     (Bukkit shadow; universal merged JAR on release)
platform-fabric/build/libs/HyperFactions-Fabric-1.0.0.jar
api/build/libs/api.jar
core/build/libs/core.jar
storage/build/libs/storage.jar
```

---

## Project Layout

```text
api/            Public API, immutable models, events, repository contracts
core/           Services, config, commands, GUIs, quests, economy, messages
storage/        SQLite / MySQL / MariaDB / PostgreSQL / H2 (HikariCP + JDBC + migrations)
platform-bukkit/   Bukkit adapter + Bootstrap + shaded JAR
platform-fabric/   Fabric adapter packaging
docs/           Architecture, commands, configuration, database, API, roadmap
```

---

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Commands & Permissions](docs/COMMANDS.md)
- [Configuration](docs/CONFIGURATION.md)
- [Features](docs/FEATURES.md)
- [Database](docs/DATABASE.md)
- [Platform Matrix](docs/PLATFORMS.md)
- [Developer API](docs/API.md)
- [Roadmap](docs/ROADMAP.md)

---

## License

**MIT.** See [LICENSE](LICENSE).

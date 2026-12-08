# Hyper Factions

A modular, platform-aware Factions plugin for Minecraft servers.

[![GitHub Release](https://img.shields.io/github/v/tag/lotusfx-lab/HyperFactions?include_prereleases&sort=semver)](https://github.com/lotusfx-lab/HyperFactions/releases)
[![License: MIT](https://img.shields.io/badge/License-MIT-yellow.svg)](https://opensource.org/licenses/MIT)
[![GitHub](https://img.shields.io/badge/github-%23181717.svg?logo=github&logoColor=white)](https://github.com/lotusfx-lab/HyperFactions)

## 📦 v1.0.0 Release

**Released:** Initial stable release with full feature set.

### ✨ Highlights
- **Full Fabric/Bukkit compatibility** with Adventure library integration
- **4 language files** (English, Spanish, French, German) with 90+ translatable strings each
- **Configurable commands.yml** - 30+ faction, chat, economy, war, admin, channel commands
- **Configurable permissions.yml** - 20+ permission nodes, 4 hierarchical groups (leader/officer/member/recruit)
- **Adventure MiniMessage** integration for version-safe message formatting
- **PlaceholderAPI support** ready for `%hyperfactions_*%` placeholders
- **Vault economy** integration ready
- **LuckPerms integration** hooks with fallback to built-in role-based permissions
- **5-module architecture**: `:api`, `:core`, `:storage`, `:platform-bukkit`, `:platform-fabric`
- **YAML-driven quests** with platform-independent objectives and rewards
- **Data-driven GUIs**, commands, permissions and messages
- **Internal economy** plus Vault bridge; faction banks, taxes, upgrades and transaction ledger
- **YAML-driven configuration** for commands, permissions, languages and menus
- **Local SQLite and cloud** MySQL/MariaDB/PostgreSQL storage through one repository API
- **Folia-aware scheduling** through reflection; no hard dependency on Folia
- **Javadoc generated** at docs/javadoc/

## 📦 Version 1.0.0 Features

### Core Features
- Chunk territories with claim flags, overclaiming, safezones and warzones
- Factions, roles, invites, relations, alliances, truces, enemies, homes, warps and chat
- Internal economy plus Vault bridge; faction banks, taxes, upgrades and transaction ledger
- Quests with platform-independent objectives and rewards
- GUIs, commands, permissions and messages driven by YAML configuration
- 4 built-in languages (English, Spanish, French, German) with community file support
- SQLite and cloud MySQL/MariaDB/PostgreSQL storage through one repository API
- Adventure MiniMessage input rendered to version-safe legacy text for every client
- PlaceholderAPI expansion on Bukkit
- Folia-aware scheduling through reflection

### Platform Support
- **Bukkit/Spigot/Paper/Purpur/Folia/Glowstone** adapter with shaded JAR
- **Fabric** API adapter
- **Java 8 bytecode** emission from JDK 21 source

### Modules
- `api/` - Public API, immutable models, repository contracts, events
- `core/` - Services, config, commands, GUIs, quests, economy, messages
- `storage/` - JDBC/SQL storage: SQLite, MySQL/MariaDB, PostgreSQL
- `platform-bukkit/` - Bukkit/Spigot/Paper/Purpur/Folia/Glowstone adapter + shaded jar
- `platform-fabric/` - Fabric API adapter

## 🛠️ Build

**Requirements:** JDK 21 for building. The Bukkit distribution is emitted as Java 8 bytecode.

```bash
./gradlew :platform-bukkit:shadowJar
```

**Output:**
```
platform-bukkit/build/libs/HyperFactions-Bukkit-1.0.0.jar
```

See [docs/PLATFORMS.md](docs/PLATFORMS.md) for the full build matrix.

### Release v1.0.0 Artifacts
- `HyperFactions-Bukkit-1.0.0.jar` - Bukkit/Spigot/Paper shaded JAR
- `HyperFactions-Fabric-1.0.0.jar` - Fabric shaded JAR
- `api-1.0.0.jar` - API module JAR
- `core-1.0.0.jar` - Core module JAR
- `storage-1.0.0.jar` - Storage module JAR

## 📦 Installation (Bukkit family)

1. Put the Bukkit jar into `plugins/`.
2. Install **Vault** and an economy provider if you want Vault-backed player balances.
3. Install **PlaceholderAPI** for `%hyperfactions_*%` placeholders.
4. Start the server once; edit `plugins/HyperFactions/config.yml`, `commands.yml`,
   `languages/`, and `menus/`.
5. Use `/f admin reload` after configuration changes.

## 📚 Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap and status](docs/ROADMAP.md)
- [Platform matrix](docs/PLATFORMS.md)
- [Features](docs/FEATURES.md)
- [Database](docs/DATABASE.md)
- [Commands and permissions](docs/COMMANDS.md)
- [Configuration](docs/CONFIGURATION.md)
- [Developer API](docs/API.md)

## 📄 License

MIT. See [LICENSE](LICENSE).
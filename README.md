# Hyper Factions

A modular, platform-aware Factions plugin for Minecraft servers.

Hyper Factions is built around a small platform SPI and a platform-independent core. The
Bukkit-family distribution is designed to run on Minecraft **1.8.8 through 26.3**; Sponge,
Fabric, Forge and NeoForge adapters use the same core and are built per API/Minecraft
generation. Glowstone is covered by the Bukkit adapter because Glowstone implements the
Bukkit API.

> **Status:** active development. See [docs/ROADMAP.md](docs/ROADMAP.md) for what is
> implemented, verified and planned. The project intentionally does not claim feature
> completeness until the matching tests and platform builds pass.

## Highlights

- Chunk territories with claim flags, overclaiming, safezones and warzones.
- Factions, roles, invites, relations, alliances, truces, enemies, homes, warps and chat.
- Internal economy plus Vault bridge; faction banks, taxes, upgrades and transaction ledger.
- YAML-driven quests with platform-independent objectives and rewards.
- Data-driven GUIs, commands, permissions and messages.
- 20 built-in languages, player-locale selection and community language files.
- Local SQLite and cloud MySQL/MariaDB/PostgreSQL storage through one repository API.
- Adventure MiniMessage input rendered to version-safe legacy text for every client.
- Optional PlaceholderAPI expansion on Bukkit.
- Folia-aware scheduling through reflection; no hard dependency on Folia.

## Project layout

```text
api/                    public API, immutable models, repository contracts, events
core/                   services, config, commands, GUIs, quests, economy, messages
storage/                JDBC/SQL storage: SQLite, MySQL/MariaDB, PostgreSQL
platform-bukkit/        Bukkit/Spigot/Paper/Purpur/Folia/Glowstone adapter + shaded jar
platform-sponge-api8/   SpongeAPI 8 adapter (legacy generation)
platform-sponge-api21/  SpongeAPI 21 adapter (modern generation)
platforms/               independent Fabric/Forge/NeoForge versioned builds
docs/                   architecture, feature, platform, database and user documentation
```

## Build

Requirements: JDK 21 for building. The Bukkit distribution is emitted as Java 8 bytecode.
Modern Sponge/Fabric/Forge builds require the Java version demanded by their platform.

```bash
./gradlew :platform-bukkit:build
```

Output:

```text
platform-bukkit/build/libs/HyperFactions-Bukkit-1.0.0.jar
```

See [docs/PLATFORMS.md](docs/PLATFORMS.md) for the full build matrix.

## Install (Bukkit family)

1. Put the Bukkit jar into `plugins/`.
2. Install Vault and an economy provider if you want Vault-backed player balances.
3. Install PlaceholderAPI for `%hyperfactions_*%` placeholders.
4. Start the server once; edit `plugins/HyperFactions/config.yml`, `commands.yml`,
   `guis/`, `quests/` and `languages/`.
5. Use `/f admin reload` after configuration changes.

## Documentation

- [Architecture](docs/ARCHITECTURE.md)
- [Roadmap and status](docs/ROADMAP.md)
- [Platform matrix](docs/PLATFORMS.md)
- [Features](docs/FEATURES.md)
- [Database](docs/DATABASE.md)
- [Commands and permissions](docs/COMMANDS.md)
- [Configuration](docs/CONFIGURATION.md)
- [Developer API](docs/API.md)

## License

MIT. See [LICENSE](LICENSE).

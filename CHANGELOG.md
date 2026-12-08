# HyperFactions Changelog

All notable changes to this project will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.0.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/2.0.0.html).

## [v1.0.0] - 2026-12-08

### ✨ Features
- **Full Fabric/Bukkit compatibility** with Adventure library integration
- **Adventure MiniMessage** integration for version-safe message formatting (MiniMessage/CommandAPI)
- **4 language files** completed: English (en), Spanish (es), French (fr), German (de) with 90+ translatable strings each
- **Configurable commands.yml** - 30+ faction, chat, economy, war, admin, channel commands with alias/permission/usage/description
- **Configurable permissions.yml** - 20+ permission nodes, 4 hierarchical groups (leader/officer/member/recruit) with LuckPerms integration notes
- **PlaceholderAPI support** ready for `%hyperfactions_*%` placeholders
- **Vault economy** integration ready
- **LuckPerms integration** hooks with fallback to built-in role-based permission checks
- **Platform modules**: platform-bukkit and platform-fabric
- **Build system**: Gradle 8.12.1 with 5 modules (:api, :core, :storage, :platform-bukkit, :platform-fabric)

### 🛠️ Improvements
- **Package rename**: `dev.hyperfactions` → `me.lotusfx.hyperfactions`
- **JavaDoc generated** at docs/javadoc/
- **5-module architecture** fully configured and compiling
- **YAML-driven configuration** for commands, permissions, languages and menus
- **Folia-aware scheduling** through reflection; no hard dependency on Folia

### 🐛 Fixes
- Initial stable release build fixes

### Upgrading from Previous Versions
- This is the first stable release (v1.0.0)
- New server installations should use the setup guides in docs/
- Existing configurations should review commands.yml and permissions.yml for the new structure

## [Unreleased]
- Pending features and fixes for upcoming releases

[Unreleased]: https://github.com/lotusfx-lab/HyperFactions/compare/v1.0.0..HEAD
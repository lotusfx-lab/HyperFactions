# Platform matrix

Hyper Factions is one core with several thin adapters. “Version agnostic” is honest only
inside a platform family. Bukkit-family servers can share one jar because the adapter
compiles against the oldest API and uses reflection for newer features. Fabric, Forge and
NeoForge change mappings and loader APIs between Minecraft versions, so they get one build
per supported version.

## Matrix

| Platform | Supported target | Java | Artifact | Verification |
|---|---|---|---|---|
| Bukkit / Spigot | 1.8.8 → 26.3 | 8+ | `HyperFactions-Bukkit-1.0.0.jar` | compile + unit + MockBukkit |
| Paper | 1.8.8 → 26.3 | 8+ | same jar | compile + MockBukkit (modern) |
| Purpur | 1.8.8 → 26.3 | 8+ | same jar | API compatibility |
| Folia | 1.20+ / 26.x | 21 | same jar | reflection scheduler tests |
| Glowstone | Bukkit API subset | 8+ | same jar | compile; feature subset noted |
| SpongeAPI 8 | 1.16.5 generation | 8+ | `HyperFactions-Sponge-API8-1.0.0.jar` | compile |
| SpongeAPI 21 | 26.x generation | 21 | `HyperFactions-Sponge-API21-1.0.0.jar` | compile |
| Fabric | 1.20.1 | 17 | `platforms/fabric/1.20.1` | compile in CI |
| Fabric | 1.21.1 | 21 | `platforms/fabric/1.21.1` | compile in CI |
| Fabric | 26.3 | 21 | `platforms/fabric/26.3` | compile in CI |
| Forge | 1.20.1 | 17 | `platforms/forge/1.20.1` | compile in CI |
| NeoForge | 26.3 | 21 | `platforms/neoforge/26.3` | compile in CI |

`26.3` refers to the Minecraft version generation used by the author’s other projects. The
adapter reports the detected version at startup and logs a warning for untested versions
rather than silently pretending to support them.

## Bukkit-family details

- Production compilation: Spigot API `1.8.8-R0.1-SNAPSHOT`, `--release 8`.
- Modern APIs are reached through reflection and isolated in `VersionAdapter`.
- `plugin.yml` declares `api-version: 1.13`? No: omitting it keeps 1.8 legacy loading; modern
  Paper logs a warning but loads. A modern-only manifest can be generated if desired.
- Folia detection: `io.papermc.paper.threadedregions.RegionizedServer`; scheduling uses
  `RegionScheduler`, `EntityScheduler` and `GlobalRegionScheduler` reflectively.
- Glowstone implements Bukkit but not every event/material. Unsupported features degrade
  with a startup warning; the core never crashes because an optional API is missing.

## Sponge details

- API 8 adapter: compiled against SpongeAPI 8.0.0, Java 8 bytecode.
- API 21 adapter: compiled against the API 21 generation, Java 21.
- Both use the same core jar sources and publish separate plugin metadata.
- Sponge uses Adventure natively; the adapter converts the core’s legacy text to Sponge
  text at the boundary so the core does not depend on Sponge’s Adventure version.

## Fabric / Forge / NeoForge details

Each versioned build lives in its own Gradle build because Loom/ForgeGradle/NeoGradle
require specific Gradle and Java versions.

```text
platforms/
  fabric/
    1.20.1/
    1.21.1/
    26.3/
  forge/
    1.20.1/
  neoforge/
    26.3/
```

Shared adapter logic is copied/generated from `platforms/templates` where mappings allow;
version-specific entrypoints and mixins stay tiny. The builds consume the published core:

```bash
./gradlew publishToMavenLocal
cd platforms/fabric/1.21.1
./gradlew build
```

Fabric/Forge are server-side mods. GUIs use vanilla chest menus, so no client mod is
required. Permissions fall back to OP levels unless LuckPerms’ platform API is present.

## Build commands

```bash
# Primary verified build
./gradlew :platform-bukkit:build

# Core tests only
./gradlew :core:test :storage:test

# Sponge adapters (when enabled)
./gradlew :platform-sponge-api8:build :platform-sponge-api21:build

# Versioned loader builds (separate wrappers)
cd platforms/fabric/1.21.1 && ./gradlew build
```

## Known limitations

- A single Fabric/Forge jar cannot run on every Minecraft version.
- ForgeGradle is memory-hungry; this phone may not complete a Forge build. CI is the
  supported environment for those artifacts.
- Glowstone lacks some Bukkit events and modern materials; advanced features may be
  disabled automatically.
- Cross-server live sync is poll-based, not push-based, in 1.0. The database remains
  authoritative and claims are race-safe.

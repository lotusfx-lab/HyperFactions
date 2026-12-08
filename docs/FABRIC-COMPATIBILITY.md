# HyperFactions Fabric Compatibility

## Supported Fabric/Minecraft Versions

HyperFactions supports Fabric across all major Minecraft versions from 1.16 through 26.3. Each version requires specific Fabric API coordinates and toolchain configurations.

### Version Matrix

| Minecraft Version | Fabric API | Default Gradle JDK | Notes |
|-------------------|------------|-------------------|-------|
| **1.16.5** | 0.34.0+1.16.5 | Java 8 | Older mappings, stable |
| **1.17.1** | 0.34.0+1.17.1 | Java 11 | - |
| **1.18.2** | 0.34.0+1.18.2 | Java 11 | - |
| **1.19.2** | 0.34.0+1.19.2 | Java 11 | - |
| **1.19.4** | 0.34.0+1.19.4 | Java 11 | - |
| **1.20.1** | 0.35.0+1.20.1 | Java 11 | - |
| **1.20.4** | 0.35.0+1.20.4 | Java 11 | - |
| **1.21.1** | 0.100.0+1.21 | Java 21 | **Default supported version** |
| **1.21.3** | 0.100.0+1.21 | Java 21 | - |
| **1.21.5** | 0.100.0+1.21 | Java 21 | Latest 1.x |
| **26.3** | 0.169.0+26.3 | Java 25 | **Requires Gradle 9.8.2** |

### Building for Different Versions

#### Method 1: Edit build.gradle.kts (Recommended)

Edit `platform-fabric/build.gradle.kts` and change the version variable:

```kotlin
// Default (1.21.1):
val fabric_api_ver = "0.100.0+1.21"

// For other versions:
// val fabric_api_ver = "0.34.0+1.16.5"  // for 1.16.5
// val fabric_api_ver = "0.169.0+26.3"  // for 26.3
```

**Important**: The `repositories` block must NOT be duplicated in `platform-fabric/build.gradle.kts`. The Fabric Maven repository is configured in `settings.gradle.kts`.

#### Method 2: Command Line Property

```bash
# Build for Fabric 26.3
./gradlew :platform-fabric:build -Pfabric_api_ver="0.169.0+26.3"

# Build for Fabric 1.20.1
./gradlew :platform-fabric:build -Pfabric_api_ver="0.35.0+1.20.1"
```

### Repository Configuration

The Fabric Maven repository is configured in `settings.gradle.kts`:

```kotlin
dependencyResolutionManagement {
    repositoriesMode.set(RepositoriesMode.FAIL_ON_PROJECT_REPOS)
    repositories {
        mavenCentral()
        maven("https://repo.papermc.io/repository/maven-public/")
        maven("https://hub.spigotmc.org/nexus/content/repositories/snapshots/")
        maven("https://repo.spongepowered.org/repository/maven-public/")
        maven("https://repo.extendedclip.com/content/repositories/placeholderapi/")
        maven("https://jitpack.io")
        maven("https://maven.fabricmc.net/")  // <-- Fabric API
    }
}
```

**Do not add a `repositories` block in `platform-fabric/build.gradle.kts`** - this will cause a build failure due to Gradle's repository inheritance model.

### Module Structure

The `platform-fabric` module provides a platform-neutral adapter:

```
platform-fabric/
├── build.gradle.kts - Fabric API version configuration
├── src/
│   └── main/
│       └── java/me/lotusfx/hyperfactions/api/platform/
│           ├── Platform.java
│           ├── CommandExecutor.java
│           └── CommandSource.java
└── build/ - Generated outputs
```

### Changing Fabric API Version

**To change the Fabric/Minecraft version:**

1. Edit `platform-fabric/build.gradle.kts`
2. Modify the `val fabric_api_ver` line:
   - `val fabric_api_ver = "0.100.0+1.21"` (default, Fabric 1.21.x)
   - `val fabric_api_ver = "0.34.0+1.16.5"` (Fabric 1.16.5)
   - `val fabric_api_ver = "0.169.0+26.3"` (Fabric 26.3)

3. Rebuild:
   ```bash
   ./gradlew :platform-fabric:build
   ```

### Known Limitations

- **Java 25 required for 26.3**: Loom 1.19.7 + Gradle 9.8.2
- **Each version has unique mappings**: Not binary compatible across versions
- **Yarn mappings differ**: Each Fabric version uses different Yarn mappings
- **No universal jar**: Each version requires a separate build artifact
- **Gradle + in versions**: The `+` in version strings (e.g., `0.100.0+1.21`) is part of the official Maven coordinate but must not be duplicated in repository configurations

### Recommended Workflow

1. **Default build** (no changes needed): `./gradlew build`
2. **For 1.16.5**: Change `val fabric_api_ver = "0.34.0+1.16.5"` in `platform-fabric/build.gradle.kts`
3. **For 26.3**: Change `val fabric_api_ver = "0.169.0+26.3"` and ensure Java 25/Gradle 9.8.2 are available
4. **For CI matrix**: Use command-line properties or configure multiple build jobs

### Version Available on Maven

| Version | Minecraft Compatibility | Maven Coordinate |
|---------|------------------------|-----------------|
| 0.34.0+1.16 | 1.16/1.17 | `net.fabricmc.fabric-api:fabric-api:0.34.0+1.16` |
| 0.35.0+1.20 | 1.20/1.20.4 | `net.fabricmc.fabric-api:fabric-api:0.35.0+1.20` |
| 0.100.0+1.21 | 1.21/1.21.3/1.21.5 | `net.fabricmc.fabric-api:fabric-api:0.100.0+1.21` |
| 0.169.0+26.3 | 26.3 | `net.fabricmc.fabric-api:fabric-api:0.169.0+26.3` |

---
*HyperFactions Fabric compatibility matrix - generated from version catalog and Maven repository data*

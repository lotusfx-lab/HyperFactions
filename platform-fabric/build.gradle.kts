// Fabric API version configuration
// Supported versions and coordinates:
//   1.16.5 -> 0.34.0+1.16.5
//   1.17.1 -> 0.34.0+1.17.1
//   1.18.2 -> 0.34.0+1.18.2
//   1.19.2 -> 0.34.0+1.19.2
//   1.19.4 -> 0.34.0+1.19.4
//   1.20.1 -> 0.35.0+1.20.1
//   1.20.4 -> 0.35.0+1.20.4
//   1.21.1 -> 0.100.0+1.21   (DEFAULT)
//   1.21.3 -> 0.100.0+1.21
//   1.21.5 -> 0.100.0+1.21
//   26.3   -> 0.169.0+26.3
//
// GRADLE RESOLUTION NOTE:
// The +mc_version suffix is the official Fabric API version format,
// but Gradle interprets + as a range operator.
// This build uses standard Gradle dependency resolution.
// Available versions: https://maven.fabricmc.net/
//
// To build for a different version, manually edit the compileOnly line below:
//   compileOnly("net.fabricmc.fabric-api:fabric-api:0.169.0+26.3")

plugins {
    `java-library`
    id("com.gradleup.shadow") version "8.3.6"
}

dependencies {
    implementation(project(":api"))
    implementation(project(":core"))
    implementation(project(":storage"))

    // Fabric API - change version coordinate below
    // Supported formats: 0.34.0+1.16.5, 0.35.0+1.20.1, 0.100.0+1.21, 0.169.0+26.3
    // NOTE: The + sign is part of the version string; Gradle may interpret it as a range.
    compileOnly("net.fabricmc.fabric-api:fabric-api:0.100.0+1.21")
    compileOnly("net.fabricmc:fabric-loader:0.14.21")

    testImplementation(libs.junit.modern)
}

tasks.shadowJar {
    archiveBaseName.set("HyperFactions-Fabric")
    archiveClassifier.set("")
    archiveVersion.set("1.0.0")
    mergeServiceFiles()

    // Keep shipped JAR tiny; runtime libraries are loaded separately.
    exclude("org/sqlite/**")
    exclude("com/mysql/**")
    exclude("com/google/protobuf/**")
    exclude("google/protobuf/**")
    exclude("org/postgresql/**")
    exclude("org/h2/**")
    exclude("com/h2database/**")
    exclude("net/kyori/**")
    exclude("com/github/benmanes/**")
    exclude("com/zaxxer/**")
    exclude("org/yaml/snakeyaml/**")
    exclude("com/google/gson/**")
    exclude("org/slf4j/**")
    exclude("org/jetbrains/**")
    exclude("org/intellij/**")
    exclude("org/checkerframework/**")
    exclude("com/google/errorprone/**")
}
// supported versions: 1.16.5, 1.17.1, 1.18.2, 1.19.2, 1.19.4, 1.20.1, 1.20.4, 1.21.1, 1.21.3, 1.21.5, 26.3
// To build for a different version, edit the compileOnly line above

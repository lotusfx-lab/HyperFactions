plugins {
    `java-library`
    id("com.gradleup.shadow") version "8.3.6"
}

dependencies {
    implementation(project(":api"))
    implementation(project(":core"))
    implementation(project(":storage"))

    compileOnly(libs.spigot.api)
    compileOnly("com.github.MilkBowl:VaultAPI:1.7")
    compileOnly(libs.placeholderapi)

    // Adventure components, MiniMessage, titles, action bar, serializers
    compileOnly(libs.bundles.adventure)

    testImplementation(libs.spigot.api)
    testImplementation(libs.junit.jupiter)
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
}

tasks.shadowJar {
    archiveBaseName.set("HyperFactions")
    archiveClassifier.set("")
    archiveVersion.set("1.0.0")
    mergeServiceFiles()

    // ---- Keep the shipped JAR tiny (target <= 7 MB) ----
    // External libraries are NOT shaded. Bootstrap downloads and injects them at server start.
    exclude("org/sqlite/**")          // SQLite JDBC + native binaries
    exclude("com/mysql/**")           // MySQL Connector/J
    exclude("com/google/protobuf/**") // MySQL transitive
    exclude("org/postgresql/**")      // PostgreSQL JDBC
    exclude("org/h2/**")              // H2 embedded database
    exclude("com/h2database/**")      // H2 embedded database

    exclude("net/kyori/**")           // Adventure library
    exclude("com/github/benmanes/**") // Caffeine cache
    exclude("com/zaxxer/**")          // HikariCP pool
    exclude("org/yaml/snakeyaml/**")  // SnakeYAML
    exclude("com/google/gson/**")     // Gson
    exclude("org/slf4j/**")           // SLF4J
    exclude("org/jetbrains/**")       // Annotations
    exclude("org/intellij/**")        // Annotations
    exclude("org/checkerframework/**") // Annotations
    exclude("com/google/errorprone/**") // Annotations
    exclude("com/google/protobuf/**")  // Protobuf leftovers
    exclude("google/protobuf/**")     // Protobuf resources

    // No relocation needed because external libs are loaded at runtime,
    // not shaded into this JAR.
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

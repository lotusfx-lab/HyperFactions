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

    testImplementation(libs.paper.api)
    testImplementation(libs.mockbukkit)
    testImplementation(libs.junit.modern)
}

tasks.shadowJar {
    archiveBaseName.set("HyperFactions-Bukkit")
    archiveClassifier.set("")
    archiveVersion.set(project.version.toString())
    mergeServiceFiles()

    // Keep our libraries private so they cannot clash with other plugins.
    relocate("net.kyori", "me.lotusfx.hyperfactions.libs.kyori")
    relocate("com.github.benmanes.caffeine", "me.lotusfx.hyperfactions.libs.caffeine")
    relocate("com.zaxxer.hikari", "me.lotusfx.hyperfactions.libs.hikari")
    relocate("org.yaml.snakeyaml", "me.lotusfx.hyperfactions.libs.snakeyaml")
    relocate("com.google.gson", "me.lotusfx.hyperfactions.libs.gson")

    // JDBC drivers stay at their real coordinates: native extraction and
    // DriverManager service lookup are safer that way.
}

tasks.build {
    dependsOn(tasks.shadowJar)
}

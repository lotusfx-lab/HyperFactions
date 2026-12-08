plugins {
    `java-library`
}

dependencies {
    api(project(":api"))

    implementation(libs.bundles.adventure)
    implementation(libs.caffeine)
    implementation(libs.snakeyaml)
    implementation(libs.gson)

    testImplementation(libs.junit.jupiter)
}

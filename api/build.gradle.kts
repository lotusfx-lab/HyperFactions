plugins {
    `java-library`
}

dependencies {
    compileOnly(libs.jetbrains.annotations)
    testImplementation(libs.junit.jupiter)
    implementation(libs.bundles.adventure)
}

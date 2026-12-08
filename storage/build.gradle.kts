plugins {
    `java-library`
}

dependencies {
    api(project(":api"))

    implementation(libs.hikari)
    implementation(libs.slf4j.api)
    implementation(libs.gson)
    runtimeOnly(libs.sqlite)
    runtimeOnly(libs.mysql)
    runtimeOnly(libs.postgresql)

    testImplementation(libs.junit.jupiter)
    testRuntimeOnly(libs.sqlite)
}

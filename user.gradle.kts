plugins {
    `java-library`
    id("com.github.johnrengelman.shadow") version "8.0.0"
}

repositories {
    mavenCentral()
}

dependencies {
    implementation(project(":api"))
    implementation(project(":core"))
    implementation(project(":storage"))
}

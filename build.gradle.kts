plugins {
    `java-library`
}

group = "me.lotusfx"
version = "1.0.0"


subprojects {
    tasks.withType<Test>().configureEach {
        useJUnitPlatform()
    }
}

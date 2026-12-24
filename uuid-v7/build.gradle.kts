plugins {
    id("common")
    `java-library`
}

dependencies {
    api("com.fasterxml.uuid:java-uuid-generator:5.2.1")
    testImplementation(libs.kotest.assertions.core)
}

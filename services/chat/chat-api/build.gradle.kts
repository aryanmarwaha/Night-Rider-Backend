plugins {
    `java-library`
}

// Contract other services may use: service interfaces, records, SPI. No Spring beans, no entities.
dependencies {
    api(project(":platform:platform-common"))
}

plugins {
    `java-library`
}

// Contract other services may use to create in-app notifications. No Spring beans, no entities.
dependencies {
    api(project(":platform:platform-common"))
}

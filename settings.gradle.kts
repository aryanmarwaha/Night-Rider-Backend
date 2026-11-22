rootProject.name = "TheRidersBackend"

// One repository list for every project (the root app and all subprojects).
dependencyResolutionManagement {
    repositories {
        mavenCentral()
    }
}

// The root project is the deployable app (bootJar). Everything else is a library:
//   platform/*            shared plumbing (errors, paging, request security)
//   services/<s>/<s>-api   what other services may use: interfaces, records, SPI
//   services/<s>/<s>-core  everything else: web, service impls, persistence, config
// Rules are enforced in build.gradle.kts (checkServiceBoundaries).
include(
    ":platform:platform-common",
    ":platform:platform-web",
    ":services:user:user-api",
    ":services:user:user-core",
    ":services:push-notification:push-notification-api",
    ":services:push-notification:push-notification-core",
    ":services:pull-notification:pull-notification-api",
    ":services:pull-notification:pull-notification-core",
    ":services:media:media-api",
    ":services:media:media-core",
    ":services:identity:identity-core",
    ":services:chat:chat-api",
    ":services:chat:chat-core",
    ":services:ride:ride-core",
    ":services:ratings-and-review:ratings-and-review-core",
)

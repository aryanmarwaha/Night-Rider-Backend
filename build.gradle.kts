plugins {
    java
    id("org.springframework.boot") version "4.1.1"
    id("io.spring.dependency-management") version "1.1.7"
    // Main code is Java. The Kotlin plugin is kept only because the existing test
    // (src/test/kotlin/...NightRiderBackendApplicationTests.kt) is still Kotlin.
    // Remove it, the kotlin {} block and the kotlin-test dependencies once that test is converted.
    kotlin("jvm") version "2.3.21"
}

group = "in.theriders"
version = "0.0.1-SNAPSHOT"
description = "TheRidersBackend"

java {
    toolchain {
        languageVersion = JavaLanguageVersion.of(21)
    }
}

repositories {
    mavenCentral()
}

// Only the existing test still pulls Spring Modulith (test dependencies are frozen); main code no longer uses it.
extra["springModulithVersion"] = "2.1.1"
// AWS SDK v2 (S3 API for media storage: MinIO locally, any S3-compatible store in production). Not managed by Boot.
extra["awsSdkVersion"] = "2.31.0"
// Google service-account credentials for FCM pushes (push-notification-core).
extra["googleAuthVersion"] = "1.43.0"

// The app: wires every service's core together into one bootJar (the "monolith" deployment). Services only ever
// see each other's -api projects; this is the one place that sees all cores.
val serviceCores = listOf(
    ":services:user:user-core",
    ":services:push-notification:push-notification-core",
    ":services:pull-notification:pull-notification-core",
    ":services:media:media-core",
    ":services:identity:identity-core",
    ":services:chat:chat-core",
    ":services:ride:ride-core",
    ":services:ratings-and-review:ratings-and-review-core",
)

dependencies {
    serviceCores.forEach { implementation(project(it)) }
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter")
    developmentOnly("org.springframework.boot:spring-boot-devtools")
    developmentOnly("org.springframework.boot:spring-boot-docker-compose")
    runtimeOnly("org.postgresql:postgresql")
    testImplementation("org.springframework.boot:spring-boot-starter-data-jpa-test")
    testImplementation("org.springframework.boot:spring-boot-starter-webmvc-test")
    testImplementation("org.jetbrains.kotlin:kotlin-test-junit5")
    testImplementation("org.springframework.modulith:spring-modulith-starter-test")
    testCompileOnly("org.projectlombok:lombok")
    testRuntimeOnly("org.junit.platform:junit-platform-launcher")
    testAnnotationProcessor("org.projectlombok:lombok")
    testImplementation(kotlin("test"))
}

dependencyManagement {
    imports {
        mavenBom("org.springframework.modulith:spring-modulith-bom:${property("springModulithVersion")}")
        mavenBom("software.amazon.awssdk:bom:${property("awsSdkVersion")}")
    }
}

kotlin {
    compilerOptions {
        freeCompilerArgs.addAll("-Xjsr305=strict")
    }
}

tasks.withType<JavaCompile> {
    // Keep parameter names for Spring (@PathVariable, record binding) and report unchecked/deprecation usage.
    options.compilerArgs.addAll(listOf("-parameters", "-Xlint:unchecked", "-Xlint:deprecation"))
}

tasks.withType<Test> {
    useJUnitPlatform()
}

// ---------------------------------------------------------------- platform/* and services/* (libraries)

// Fails the build when a project depends on something it must not see:
// - a service's -core may use the platform projects and any service's -api, never another -core;
// - a service's -api may use platform-common and other -api projects only (no Spring beans, no cores);
// - platform projects never depend on a service.
// (Line comments on purpose: Kotlin block comments nest, so a "platform/" + "*" inside one swallows the rest of the file.)
fun checkServiceBoundaries(project: Project) {
    val name = project.name
    project.configurations
        .filter { it.name in setOf("api", "implementation", "compileOnly", "runtimeOnly") }
        .flatMap { config -> config.dependencies.withType<ProjectDependency>().map { config.name to it.path } }
        .forEach { (config, path) ->
            val target = path.substringAfterLast(':')
            val allowed = when {
                name.endsWith("-core") -> path.startsWith(":platform:") || target.endsWith("-api")
                name.endsWith("-api") -> path == ":platform:platform-common" || target.endsWith("-api")
                path.startsWith(":platform:") -> true
                else -> !path.startsWith(":services:")
            }
            if (!allowed) {
                throw GradleException("${project.path} must not depend on $path ($config). See CLAUDE.md \"Service layout\".")
            }
        }
}

// Every library subproject. The intermediate folders (:platform, :services, :services:<s>) have no build file and
// are skipped. `subprojects {}` keeps the subproject as the receiver, so everything below configures IT (not root).
subprojects {
    if (!projectDir.resolve("build.gradle.kts").exists()) return@subprojects

    apply(plugin = "java-library")
    group = rootProject.group
    version = rootProject.version

    repositories {
        mavenCentral()
    }

    configure<JavaPluginExtension> {
        toolchain {
            languageVersion = JavaLanguageVersion.of(21)
        }
    }

    // Versions: Gradle-native platforms (Spring Boot's BOM + the AWS SDK BOM) instead of the dependency-management
    // plugin. Declared on `api` they also cover compileOnly/implementation/test classpaths and reach consumers.
    dependencies {
        val springBootBom = platform(org.springframework.boot.gradle.plugin.SpringBootPlugin.BOM_COORDINATES)
        val awsBom = platform("software.amazon.awssdk:bom:${rootProject.property("awsSdkVersion")}")
        "api"(springBootBom)
        "api"(awsBom)
        "annotationProcessor"(springBootBom)
        "compileOnly"("org.projectlombok:lombok")
        "annotationProcessor"("org.projectlombok:lombok")
        "annotationProcessor"("org.springframework.boot:spring-boot-configuration-processor")
    }

    tasks.withType<JavaCompile> {
        options.compilerArgs.addAll(listOf("-parameters", "-Xlint:unchecked", "-Xlint:deprecation"))
    }

    afterEvaluate { checkServiceBoundaries(this) }
}

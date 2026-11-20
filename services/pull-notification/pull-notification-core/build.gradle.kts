plugins {
    `java-library`
}

dependencies {
    api(project(":services:pull-notification:pull-notification-api"))
    implementation(project(":services:user:user-api"))
    implementation(project(":services:push-notification:push-notification-api"))
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
}

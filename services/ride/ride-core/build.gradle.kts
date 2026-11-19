plugins {
    `java-library`
}

dependencies {
    implementation(project(":services:chat:chat-api"))
    implementation(project(":services:user:user-api"))
    implementation(project(":services:media:media-api"))
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
}

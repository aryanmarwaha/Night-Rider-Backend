plugins {
    `java-library`
}

dependencies {
    api(project(":services:chat:chat-api"))
    implementation(project(":services:user:user-api"))
    implementation(project(":services:media:media-api"))
    implementation(project(":services:push-notification:push-notification-api"))
    // Realtime: STOMP over WebSocket (simple in-memory broker).
    implementation("org.springframework.boot:spring-boot-starter-websocket")
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
}

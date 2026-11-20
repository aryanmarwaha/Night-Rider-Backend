plugins {
    `java-library`
}

dependencies {
    api(project(":services:push-notification:push-notification-api"))
    implementation(project(":services:user:user-api"))
    implementation("org.springframework.boot:spring-boot-starter-mail")
    // Push: OAuth2 access tokens for the FCM HTTP v1 API (no full Firebase Admin SDK).
    implementation("com.google.auth:google-auth-library-oauth2-http:${rootProject.property("googleAuthVersion")}")
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
}

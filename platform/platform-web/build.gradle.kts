plugins {
    `java-library`
}

// Web plumbing every service runs with: error responses, Clock, public-endpoint contributions and
// resource-server security (access-token validation, CORS). Exposes the web + security starters to its users.
dependencies {
    api(project(":platform:platform-common"))
    api("org.springframework.boot:spring-boot-starter-webmvc")
    api("org.springframework.boot:spring-boot-starter-security")
    api("org.springframework.boot:spring-boot-starter-security-oauth2-resource-server")
    implementation("org.springframework:spring-tx") // DataAccessException handling
}

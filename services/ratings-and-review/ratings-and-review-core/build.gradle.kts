plugins {
    `java-library`
}

// Ratings & reviews of the app itself: star rating, bug reports and suggestions from riders.
dependencies {
    implementation(project(":services:user:user-api"))
    implementation(project(":platform:platform-web"))
    implementation("org.springframework.boot:spring-boot-starter-data-jpa")
    implementation("org.springframework.boot:spring-boot-starter-validation")
}

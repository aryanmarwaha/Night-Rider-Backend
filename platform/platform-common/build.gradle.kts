plugins {
    `java-library`
}

// Plain types every service shares (ApiException, paging, ids). No Spring beans here.
dependencies {
    api("org.springframework:spring-web") // HttpStatus in ApiException
}

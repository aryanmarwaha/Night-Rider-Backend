plugins {
    `java-library`
}

dependencies {
    api(project(":services:media:media-api"))
    implementation(project(":platform:platform-web"))
    implementation("org.springframework:spring-tx")
    // S3 API for media storage (MinIO locally, any S3-compatible store in production). Version from the AWS BOM.
    implementation("software.amazon.awssdk:s3") {
        // Only the blocking client is used; skip the Netty async HTTP client.
        exclude(group = "software.amazon.awssdk", module = "netty-nio-client")
    }
}

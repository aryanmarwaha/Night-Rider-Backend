# syntax=docker/dockerfile:1

# ---------- Build stage: compile the Spring Boot jar inside Docker (no local build needed) ----------
# Official Gradle image with the same Gradle version as gradle/wrapper/gradle-wrapper.properties, so the build
# does NOT download the ~130 MB Gradle distribution (./gradlew would). Keep the two versions in sync.
FROM gradle:9.8.2-jdk21 AS build
WORKDIR /workspace
ENV GRADLE_USER_HOME=/gradle-cache

COPY settings.gradle.kts build.gradle.kts ./
COPY platform platform
COPY services services
COPY src src

# BuildKit cache mount: downloaded dependencies are kept between builds (not in the image), so only the first
# build fetches them. Longer HTTP timeouts help on slow networks. Tests are not run here (they need a database).
RUN --mount=type=cache,target=/gradle-cache \
    gradle --no-daemon \
      -Dorg.gradle.internal.http.connectionTimeout=120000 \
      -Dorg.gradle.internal.http.socketTimeout=120000 \
      bootJar -x test \
 && find build/libs -name '*.jar' ! -name '*-plain.jar' -exec cp {} /workspace/app.jar \;

# ---------- Runtime stage: small JRE image, non-root user ----------
FROM eclipse-temurin:21-jre-alpine
RUN addgroup -S theriders && adduser -S -G theriders theriders
WORKDIR /app
COPY --from=build /workspace/app.jar app.jar
USER theriders

# Configuration is read from environment variables at RUNTIME; secrets are never baked into the image
# (no ARG/ENV for them, and .dockerignore keeps env/ out of the build context). Provide them when starting:
#   docker compose --profile app up --build   (compose passes env/*.env via env_file)
#   docker run --env-file env/database.env --env-file env/identity.env --env-file env/notifications.env \
#              --env-file env/media.env -e DB_HOST=<db host> -p 8081:8081 <image>   (plain Docker)
# Required: THERIDERS_ACCESS_TOKEN_SECRET, THERIDERS_STEP1_TOKEN_SECRET, THERIDERS_OTP_HMAC_SECRET,
#           POSTGRES_USER, POSTGRES_PASSWORD (+ DB_HOST or DB_URL), media keys. See env/*.env.example.
# Non-secret defaults only:
ENV SERVER_PORT=8081 \
    THERIDERS_LOGIN_FLOW_VARIANT=TWO_STEP

EXPOSE 8081
ENTRYPOINT ["java", "-XX:MaxRAMPercentage=75", "-jar", "/app/app.jar"]

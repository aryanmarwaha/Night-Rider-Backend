# CLAUDE.md

Guidance for Claude when working in this repository.

## Project

Backend for **The Riders** (Android app `the-riders-android`), a social riding platform where motorcyclists find routes, connect with other riders and ride together.

The backend is a **modular monolith split into Gradle subprojects** (one per service, so each can later become a microservice), built with **Java 21**, Spring Boot 4.1, Spring Security 7, Spring Data JPA (Hibernate) and PostgreSQL. It is deployed as one app (the root project's bootJar).

- Root package: `in.theriders` (same as the Gradle group). Write all new main code in **Java** (no Kotlin).
- The root project holds only `TheRidersBackendApplication`, `application.properties` and the existing test; all other code lives in `platform/*` and `services/*` (see "Service layout").
- Java 21 toolchain, Gradle 9.8 (Kotlin DSL build script). Lombok is available (used for entity getters/setters).
- The `kotlin("jvm")` Gradle plugin remains **only** because the existing test is a Kotlin file; it is not used for main code.
- JSON uses Jackson 3 (`tools.jackson.*`). Jackson *annotations* are still `com.fasterxml.jackson.annotation.*`.
- Server port: `8081`.

## Commands

```bash
for f in env/*.env.example; do cp -n "$f" "${f%.example}"; done   # first time only; fill in secrets (openssl rand -base64 48). env/*.env is git-ignored
./gradlew compileJava       # fastest check (compiles every subproject + runs the service boundary check)
./gradlew assemble          # build the jar without running tests
./gradlew bootRun           # run locally; reads env/*.env and auto-starts Postgres + MinIO via spring-boot-docker-compose
docker compose up -d                    # Postgres + MinIO (S3 API :9000, console http://localhost:9001) (+ Mailpit if uncommented)
docker compose --profile app up --build # Postgres + backend in Docker (multi-stage Dockerfile builds the jar)
```

- `compose.yaml`: `postgresDB` (postgres:17, named volume `postgres-data`), `minio` (S3-compatible media storage, named volume `minio-data`; root user/password = `MINIO_ROOT_USER`/`MINIO_ROOT_PASSWORD` from `env/media.env`), `mailpit` (local SMTP server on 1025 that catches all outgoing email; web inbox on 8025), `pgadmin` (profile `pgadmin`) and `theriders-backend`, which runs only under the `app` profile so Boot's dev-time compose support doesn't start a second copy of the app.
- All config/secrets come from **per-service env files** in `env/` (git-ignored; committed templates `env/*.env.example`):

  | File | Used by | Keys |
  |---|---|---|
  | `env/database.env` | `postgresDB` container, app datasource | `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` (official image names), optional `DB_URL` |
  | `env/identity.env` | identity, platform-web security | `THERIDERS_*_SECRET`, Google client IDs, login variant, TTLs, CORS |
  | `env/notifications.env` | push-notification | `MAIL_*`, `THERIDERS_FCM_*` |
  | `env/media.env` | `minio` container, media | `MINIO_ROOT_USER`/`_PASSWORD` (the app falls back to them), optional `THERIDERS_MEDIA_S3_*` |
  | `env/feedback.env` (optional) | ratings-and-review | `THERIDERS_FEEDBACK_DEVELOPER_LINKEDIN_URL` (no secrets; compose passes it with `required: false`) |

  Spring: `application.properties` imports `env/database.env`; each service's `config/<service>.properties` imports its own env file (`identity.env`, `notifications.env`, `media.env`) (all `optional:`, so the IDE needs no run-config env vars). Compose gives each container only the files it needs via `env_file` (required; compose.yaml interpolates nothing secret, only host ports). The image never contains them (`.dockerignore` excludes `env/`; no `ARG`/`ENV` for secrets). A new service with settings gets its own `env/<service>.env.example` and imports it from its config file. Never commit `env/*.env` or print their values.

## Hard rules

- **Do not add, modify, delete or reformat tests**, test fixtures, test dependencies or test configuration. Validate changes by compiling (`compileJava` / `assemble`), never by editing tests.
- **No database migrations.** The schema is managed by `spring.jpa.hibernate.ddl-auto=update`; do not add Flyway or Liquibase unless asked. If a column type changes incompatibly (e.g. id type), the dev DB has to be reset manually.
- **Never hardcode secrets**, OTPs, keys or provider credentials. Everything sensitive comes from environment variables (see `env/*.env.example`).
- **Never log** passwords, OTP codes, access tokens or Step 1 tokens. Mask emails and phone numbers with `NormalizedIdentifier.masked()`.
- Don't add new frameworks or dependencies without a clear need. Prefer what Spring Boot already manages.
- No asynchronous domain events for operations that need an immediate result (e.g. registration during login).

## API documentation

The client-facing API reference is `docs/API.md`. **Update it in the same change** whenever you add or modify an endpoint, request/response field, or error code. Keep the Postman collection `docs/postman/TheRiders.postman_collection.json` in sync too.

## Service layout (follow it for every new service)

```
settings.gradle.kts                 lists every subproject
build.gradle.kts                    the app (bootJar) + shared config for all subprojects + boundary check
src/                                TheRidersBackendApplication, application.properties, the existing test
platform/
  platform-common/                  in.theriders.platform.common: ApiException, Cursor, CursorPage, PageLimits, TimeOrderedIds
  platform-web/                     in.theriders.platform.web: CurrentUser, PublicEndpoint(sContributor),
                                    error/GlobalExceptionHandler, config/ClockConfig,
                                    security/ (SecurityConfig = filter chain + access-token JwtDecoder + CORS, JwtSupport)
services/<s>/
  <s>-api/   in.theriders.<s>.api   what OTHER services may use (no Spring beans, no entities)
    model/                          records, enums, public exceptions other services exchange
    service/                        service INTERFACES other services call
    spi/                            interfaces this service needs and another service implements
  <s>-core/  in.theriders.<s>.core  everything else, private to the service
    web/                            @RestController classes (XxxControllerV1)
    web/dto/                        HTTP request/response records (the app's contract, documented in docs/API.md)
    service/                        internal service interfaces
    service/impl/                   implementations (XxxServiceImpl) + package-private helpers
    persistence/entity/             JPA entities (+ enums they persist)
    persistence/repository/         Spring Data repositories (+ native-query projections)
    model/                          internal views, commands, results, events, the service's error holder
    config/                         @Configuration, @ConfigurationProperties, PublicEndpointsContributor
    resources/config/<s>.properties the service's settings (imported by application.properties)
```

Services: `user`, `push-notification`, `pull-notification`, `media`, `identity` (core only), `chat`, `ride` (core only), `ratings-and-review` (core only). Java packages drop the hyphen: `in.theriders.pushnotification.*`, `in.theriders.pullnotification.*`. A service gets an `-api` project only when another service needs it.

**Boundary rules (enforced by `checkServiceBoundaries` in build.gradle.kts — the build fails otherwise):**

- A `-core` may depend on `platform/*` and on any service's `-api`, **never on another `-core`**.
- An `-api` may depend only on `platform-common` and other `-api` projects. Keep it plain interfaces + records: these records are the future service-to-service wire format.
- `platform/*` never depends on a service. Only the root app depends on the cores (to assemble them).
- Two contracts, two places: the **app API** (`/api/v1/...`, controllers + `web/dto`) stays in `-core`; the **service API** other services call is `-api`. Services never call each other's app endpoints. In a microservice split, the extracted service adds `internal/v1` endpoints mirroring its `-api` interfaces and its `-api` gains an HTTP client implementing them; callers don't change.

Conventions:

- **Every service is an interface** in `service/` (core) or `api/service/` (public), with its implementation `XxxImpl` in `core/service/impl/`. Callers depend on the interface only.
- Controllers are versioned: `XxxControllerV1`, mapped under `/api/v1/...`.
- Entities: Lombok `@Getter @Setter @NoArgsConstructor(access = PROTECTED)` + an explicit constructor for required fields, an application-assigned `UUID` id and a nullable `@Version Long version`, so Spring Data treats new entities as new.
- Value types, commands, results and DTOs are Java `record`s (one public type per file). Service lookups return `Optional<T>`, never null.
- Group a service's client-facing exceptions as nested static classes in one holder in `core/model/` (e.g. `identity.core.model.AuthErrors`).
- Use the injected `java.time.Clock` (UTC) for timestamps in business logic, not `Instant.now()`.
- Throw subclasses of `platform.common.ApiException(status, code, message)` for client-facing errors. `GlobalExceptionHandler` turns them into RFC 9457 `ProblemDetail` responses with a stable `code` field.
- Request DTOs: records with Bean Validation annotations on the components (`@NotBlank`, `@Size`), `@Valid @RequestBody` in controllers.
- JSON field naming is **camelCase**. For boolean `isXxx` record components add `@JsonProperty("isXxx")`.
- For JWT claim checks that must handle a missing claim, use `platform.web.security.JwtSupport.claimValidator(claim, predicate)` (the predicate receives null for a missing claim).

### Services

| Service | Responsibility | `-api` |
|---|---|---|
| `user` | User profile persistence and lifecycle (owns `users`: username, bio, home city, avatar/cover keys; and the garage `user_vehicles`) | `UserAccount`, `UserStatus`, `UserLookupService`, `UserRegistrationService` (+`RegisterUserCommand`, `UserAlreadyExistsException`), `UserVerificationService`; **event** `UserDeactivatedEvent` |
| `identity` | Login flows, Step 1 token, issuing the access JWT, passwords, OTP, Google sign-in | none (nothing depends on it; contributes its login POSTs as public endpoints) |
| `push-notification` | Delivering messages **outside the app**: email, SMS and push (the name says push, but email and SMS live here too — don't add another service for them). Email over SMTP (`spring.mail.*`); SMS is a placeholder that fails until a gateway is added; push via FCM HTTP v1 to registered devices (`user_devices`, `PUT/DELETE /api/v1/users/me/devices`), honouring `notification_preferences` (chat push on/off, preview text) | `NotificationService`, `Notification` (+`email(...)`/`sms(...)` factories), `NotificationChannel`, `NotificationDeliveryException`, `PushNotificationService` + `PushMessage` |
| `pull-notification` | The **in-app** notification feed behind the bell: templates (`pull_notification_templates` + `pull_notification_template_texts`, seeded from `pull-notification-core/src/main/resources/notifications/templates.json` on start-up), notifications (`pull_notifications`), read state and the bell/tab dots (`showBadgeOn`). Sends a welcome on `UserRegisteredEvent`, nudges phones over FCM after commit | `PullNotificationService`, `PullNotificationType`, `BadgeTarget`, `PullNotificationTemplates` |
| `chat` | Conversations, members, messages (`PLAIN_TEXT`, `PLAIN_TEXT_WITH_IMAGES`, `RIDE`, `SYSTEM`), pins, read markers, realtime over STOMP (`/ws`) and chat push | `ConversationService`, `ConversationMembershipService`, `SystemMessageService` (+`CreateConversationCommand`, `ConversationSummary`, `ConversationRole`, `SystemMessageCommand`, `SystemEvent`); **SPI** `RideReferenceResolver` + `RideReference` |
| `ride` | Rides: route, images, lifecycle (start/complete/cancel), participants, bookmarks, link to a conversation; lists return `RideSummaryView`, detail `RideView` (both batch-load viewer participation, bookmarks and a 3-rider preview per page) | none (implements chat's SPI `RideReferenceResolver`, contributes public endpoints) |
| `ratings-and-review` | App feedback from riders (`app_feedback`): one updatable star rating per rider, bug reports and suggestions (10 per rider per day), and the developer contact link for the app (`GET /feedback/config`, from `THERIDERS_FEEDBACK_DEVELOPER_LINKEDIN_URL`). Deletes a rider's feedback on `UserDeactivatedEvent`; never logs feedback text | none |
| `media` | S3-compatible object storage (MinIO locally) via presigned URLs | `MediaStorageService`, `MediaPurpose`, `UploadTicket`, `StoredMedia`, `MediaErrors` |
| `platform-common` / `platform-web` | Tiny cross-cutting pieces only (not a service): `ApiException`, keyset paging, `TimeOrderedIds` (UUIDv7) / `GlobalExceptionHandler`, `Clock` bean, `CurrentUser`, `PublicEndpoint(sContributor)`, request security | those types |

Dependency direction (core → api): **identity → user, push-notification**; **chat → user, media, push-notification**; **ride → chat** (incl. SPI)**, user, media**; **user → media** (profile photos); **push-notification → user** (listens to `UserDeactivatedEvent`); **pull-notification → user, push-notification** (registration/deletion events, FCM nudge); **ratings-and-review → user** (deletion event). Any core may use `pull-notification-api` to create in-app notifications. Never the reverse, and no cycles (Gradle refuses project cycles). `media` depends on nothing but `platform`.

- **chat never depends on ride.** RIDE/SYSTEM messages store only `metadata.rideRefId`; ride details are resolved live through the chat-owned SPI `chat.api.spi.RideReferenceResolver` (implemented in ride-core, one batch call per page). No resolver bean → RIDE messages can't be sent and `ride` renders as null. In a service split that implementation becomes an HTTP client.
- **ride talks to chat only through `chat-api`**, synchronously in the same transaction: create/attach a conversation, sync members as riders join/leave (`addedToConversation` flag), post the `RIDE_LINKED` system message. Several rides may share one conversation (`rides.conversation_id` is not unique).
- **All image bytes go client ↔ storage directly** (presigned PUT/GET from `media.api.service.MediaStorageService`). Keys are namespaced per purpose and owner (`rides/{id}/images/`, `conversations/{id}/logo/`, `conversations/{id}/messages/`, `users/{id}/avatar/`, `users/{id}/cover/`) and `confirm(...)` checks the prefix, so a key can't be reused elsewhere. No other service may use the AWS SDK (only media-core depends on it).
- **Account deletion fans out by event.** `user-core` publishes `user.api.event.UserDeactivatedEvent` inside the deactivation transaction; ride-core (cancel organized upcoming rides, leave joined ones), chat-core (leave every chat), push-notification-core (delete devices and preferences) and pull-notification-core (delete the feed) clean up in `@TransactionalEventListener(AFTER_COMMIT)` listeners, one transaction per item. In a service split this becomes a broker topic.
- Message and new-entity ids are UUIDv7 (`TimeOrderedIds`); message paging uses the id as cursor. Keyset queries that compare UUIDs are native SQL.
- `conversations.last_message_id/last_activity_at` are written with a bulk update (no version bump) and `ConversationEntity` is `@DynamicUpdate`, so busy chats don't cause optimistic-lock conflicts. Ride seats (`participant_count`) deliberately use the `@Version` check.

- **Chat realtime:** STOMP over plain WebSocket at `/ws` (`ChatWebSocketConfig`, simple broker, heart-beats 10 s). `StompAuthInterceptor` validates the access token from the CONNECT `Authorization` header with platform-web's `accessTokenJwtDecoder` bean, allows SUBSCRIBE only to `/user/queue/chat` and SEND only to `/app/**`. Services publish `MessageChangedEvent` / `ConversationChangedEvent` / `MembersChangedEvent` / `ReadMarkerMovedEvent` inside their transaction; `ChatRealtimeDispatcher` fans them out `@TransactionalEventListener(AFTER_COMMIT)` (re-reading in a read-only `TransactionTemplate`) and sends FCM push to offline, unmuted members via `PushNotificationService` (async). Presence is in memory (`ChatPresenceTracker`), so it is per instance; a multi-instance deployment needs a broker relay.
- **Every notification, on every channel, goes through `pushnotification.api.service.NotificationService`** (email/SMS), **`PushNotificationService`** (push) **or `pullnotification.api.service.PullNotificationService`** (in-app feed). No other service may use `JavaMailSender` or an SMS SDK (only push-notification-core depends on mail). In-app text lives in templates, never in the calling service: add a template to `templates.json` and call `notify(recipients, key, params, actor, dedupeKey)`. The caller writes the content (e.g. identity's `OtpDispatcherImpl` writes the OTP email/SMS text); the notification service only delivers it.
- `NotificationService.send(...)` is synchronous and throws `NotificationDeliveryException` on failure, because callers such as OTP need the result immediately.
- `identity` talks to `user` only through `user-api` (the build enforces it).
- User creation happens only via `UserRegistrationService.register(...)`, called synchronously during login so the new user id is available to put in the JWT. There is no public "create user" endpoint.
- Auth-specific tables belong to identity: `password_credentials`, `otp_challenges`, `external_identities`. There are no cross-service JPA relations, foreign keys or SQL joins.
- Known blockers for a real split (documented in the project's plan-backend-restructure): ride → chat writes in one transaction, in-process batch user lookups, one HS256 secret for all services, one shared database.

## Authentication design

Two-step login for email or phone:

1. `POST /api/v1/auth/identify` `{identifierType: "email"|"phone", identifier}` returns `{isPasswordSet, step1Token, validTill}`.
   - The identifier is normalised first: email is trimmed and lower-cased (dots and `+tags` are kept), phone becomes E.164 with default country code 91.
   - Unknown and passwordless accounts both get `isPasswordSet=false`. No account is created at this step.
   - `step1Token` is an HS256 JWT signed with its own secret, with audience `the-riders-step1`, claim `purpose=tr_step1_auth`, a `jti` (the flow id), and claims `idt`/`idf` for the identifier type and value. It lives about 5 minutes.
2. The client then takes one of two paths:
   - **Password:** `POST /api/v1/auth/verify/password` `{step1Token, password}`. Passwords are BCrypt(12), 8–72 bytes.
   - **OTP:** `POST /api/v1/auth/otp/request` | `/otp/resend` `{step1Token}`, then `POST /api/v1/auth/otp/verify` `{step1Token, otp}`.
     - The account is created after a successful verify if it doesn't exist yet.
     - OTP is refused for accounts that have a password; it is never an implicit fallback.

OTP rules:

- Codes come from `SecureRandom`, 6 digits.
- Only an HMAC-SHA256 of challengeId|purpose|destination|code is stored, keyed with its own secret.
- Each challenge is bound to the Step 1 `jti`, the channel and the purpose.
- Defaults: 5-minute TTL, 5 attempts, 30-second resend cooldown, 5 sends per flow. A new send supersedes the previous code.
- Verification row-locks the challenge and consumes it in the same transaction.

Other flows:

- **Google:** `POST /api/v1/auth/google` `{idToken}`. The Android app sends a Google ID token, which is validated against Google's JWKS (issuer, audience = configured client IDs, expiry, subject).
  - Accounts are mapped by the stable Google `sub`.
  - If no mapping exists, the account is auto-linked to an existing user whose email Google reports as verified. Otherwise a new user is registered.
- **Set or change password (authenticated):** `POST /api/v1/auth/set-password` `{currentPassword?, newPassword}`.
- **Access token:** HS256 with its own secret, audience `the-riders-api`. `sub` and `x-user-id` both hold the user UUID, plus `token_use=access`. Default lifetime is 1 hour.

**Login-flow A/B variant:** `theriders.identity.login-flow.variant` (`THERIDERS_LOGIN_FLOW_VARIANT`, enum `LoginFlowVariant` with `LoginFlowVariantConverter`, so `1`/`2` or a name both work).
- `1`/`TWO_STEP` (default): existing flow only.
- `2`/`BOTH`: also enables `POST /api/v1/auth/identify/send-otp`, which identifies and, if the account has no password, sends the OTP straight away. A delivery failure returns `otpSent=false` instead of an error.
- Only `/identify/send-otp` is gated (404 `LOGIN_FLOW_DISABLED` in variant 1); the existing flow always works. Gating lives in `AuthenticationServiceImpl`.

Always read the identifier from the validated Step 1 token, never from the request body.

Users endpoints (all need a Bearer access token):

- `GET`, `PATCH`, `DELETE /api/v1/users/me`. `DELETE` is a soft delete that sets status `DEACTIVATED`.
- `GET /api/v1/users/search?q=&limit=` finds active riders by name (≥ 2 chars, excludes the caller).
- `GET /api/v1/users/{id}` returns only `id`, `displayName` and `memberSince`.

Request security lives in `platform-web` (`platform.web.security.SecurityConfig`), so every service validates tokens itself; identity only *issues* tokens (`AccessTokenServiceImpl`):

- Stateless, with CSRF disabled (bearer tokens only, no cookies).
- Public endpoints: whatever services declare by exposing a `platform.web.PublicEndpointsContributor` bean (identity's `IdentityPublicEndpoints`: the login POSTs; ride's `RidesPublicEndpoints`: `GET /api/v1/rides` and `GET /api/v1/rides/{uuid}`). Everything else requires authentication. A service never edits `SecurityConfig` to open its own paths.
- Access tokens are checked by the `accessTokenJwtDecoder` bean (HS256, issuer, audience, `token_use=access`), configured from `theriders.security.*` in `config/security.properties` (same `THERIDERS_ACCESS_TOKEN_SECRET`).
- Public endpoints take an optional viewer: `CurrentUser.optionalId(jwt)` (empty for guests); viewer-specific response fields are empty for guests. A token, when sent, is still validated (expired → 401).
- CORS is closed unless `THERIDERS_CORS_ALLOWED_ORIGINS` is set.

### OTP delivery (via the push-notification service)

`identity`'s `OtpDispatcherImpl` builds the OTP email (subject + text + HTML) or SMS text and calls `NotificationService.send(...)`. If delivery throws, `OtpServiceImpl` deletes the challenge and the API returns `503 OTP_DELIVERY_FAILED` (or `otpSent=false` on `/identify/send-otp`).

- **Email:** `SmtpEmailSender` (SMTP via `spring.mail.*`). Locally every email lands in Mailpit (http://localhost:8025).
- **SMS:** `PlaceholderSmsSender` always throws until a gateway is implemented, so phone OTP currently returns `503`. To add one, implement `pushnotification.core.service.SmsSender` and delete the placeholder. There must be no fake "success" sender.

## Configuration

Configuration is split per service. `src/main/resources/application.properties` holds only app-wide settings (name, port, datasource, JPA, error handling) and imports, via `spring.config.import`, `env/database.env` (optional) and one required `classpath:config/<file>` per service, shipped in that service's core jar (`services/<s>/<s>-core/src/main/resources/config/`):

| File | Prefixes | Bound to |
|---|---|---|
| `config/identity.properties` (identity-core) | `theriders.identity.*` | `IdentityProperties` |
| `config/security.properties` (platform-web) | `theriders.security.*` (access-token validation, CORS) | `SecurityProperties` |
| `config/push-notification.properties` (push-notification-core) | `spring.mail.*`, `theriders.notifications.*` (prefix kept from before the rename) | `NotificationProperties` |
| `config/pull-notification.properties` (pull-notification-core) | `theriders.pull-notifications.*` (default locale, page sizes, cleanup cron) | `PullNotificationProperties` |
| `config/media.properties` (media-core) | `theriders.media.*` | `MediaProperties` |
| `config/chat.properties` (chat-core) | `theriders.chat.*` | `ChatProperties` |
| `config/ride.properties` (ride-core) | `theriders.rides.*` | `RidesProperties` |
| `config/ratings-and-review.properties` (ratings-and-review-core) | `theriders.feedback.*` (developer LinkedIn URL, daily report limit, message lengths); imports optional `env/feedback.env` | `FeedbackProperties` |

Put a service's settings in its own file (add a new file to the import list for a new service); never put module settings in `application.properties`. Defaults live in the properties records via `@DefaultValue`; secrets stay `${VAR}` references without defaults.

Required environment variables (each at least 32 bytes and all different; generate with `openssl rand -base64 48`):

- `THERIDERS_ACCESS_TOKEN_SECRET`
- `THERIDERS_STEP1_TOKEN_SECRET`
- `THERIDERS_OTP_HMAC_SECRET`

Optional:

- `THERIDERS_GOOGLE_CLIENT_IDS` (comma-separated; needed for Google sign-in)
- `THERIDERS_ACCESS_TOKEN_TTL`, `THERIDERS_STEP1_TOKEN_TTL`
- `THERIDERS_CORS_ALLOWED_ORIGINS`
- `THERIDERS_LOGIN_FLOW_VARIANT` (`1`/`TWO_STEP` default, `2`/`BOTH`)
- `POSTGRES_DB`, `POSTGRES_USER`, `POSTGRES_PASSWORD` (`env/database.env`); `DB_URL`, or `DB_HOST`/`DB_PORT` (compose sets `DB_HOST=postgresDB` for the Docker backend)
- `MAIL_HOST` is the delivery switch: unset (commented out, not empty) = Mailpit catch-all (`localhost:1025`; nothing reaches real inboxes; in Docker set `MAIL_HOST` in `env/notifications.env`); set = real SMTP relay everywhere. Also `MAIL_PORT`, `MAIL_USERNAME`, `MAIL_PASSWORD`, `MAIL_SMTP_AUTH`, `MAIL_SMTP_STARTTLS` (587), `MAIL_SMTP_SSL` (465), `MAIL_FROM` (default `no-reply@theriders.in`), `MAIL_FROM_NAME`. Notification settings bind to `NotificationProperties` (`theriders.notifications.*`).

### Media, chat and rides

- Media credentials are **required** (`MediaConfig` refuses to start without them): `THERIDERS_MEDIA_S3_ACCESS_KEY`/`_SECRET_KEY` if set, else `MINIO_ROOT_USER`/`MINIO_ROOT_PASSWORD` from `env/media.env`. Optional: `THERIDERS_MEDIA_S3_ENDPOINT` (default `http://localhost:9000`), `THERIDERS_MEDIA_S3_PUBLIC_ENDPOINT` (host put into presigned URLs; Android emulator → `http://10.0.2.2:9000`), `_REGION`, `_BUCKET` (`theriders-media`), `THERIDERS_MEDIA_S3_CREATE_BUCKET` (create the bucket on startup; local only). Bound to `MediaProperties` (`theriders.media.*`).
- Limits live in `ChatProperties` (`theriders.chat.*`) and `RidesProperties` (`theriders.rides.*`; e.g. `start-window=60m`, `route-endpoint-tolerance-meters=500`).
- `POST /api/v1/rides` honours an `Idempotency-Key` header: stored in `rides.client_request_id` (unique per `organizer_id`); a repeat returns the existing ride with 200. The Android app sends its local draft id.
- `GET /api/v1/conversations?role=ADMIN` (`InboxRoleFilter`) lists only group chats where the caller is OWNER/ADMIN — the "attach a chat" picker in create-ride.
- Push: `THERIDERS_FCM_CREDENTIALS_FILE` (path to a Firebase service-account JSON; never commit it) and `THERIDERS_FCM_PROJECT_ID` in `env/notifications.env`. Unset → push is disabled (`DisabledPushSender` logs at debug). Uses `google-auth-library-oauth2-http` (`googleAuthVersion`) for the OAuth token, not the Firebase Admin SDK.
- `GET /api/v1/users/search?q=` (users) and `GET /api/v1/rides/co-riders?conversationId=` (ride; filters out members via `ConversationMembershipService.activeMemberIds`) feed the "Add members" screen.
- AWS SDK v2 `s3` is a media-core dependency (BOM version `awsSdkVersion` in build.gradle.kts; Netty client excluded).

## Known gaps / deliberate deferrals

- No rate limiting yet (only OTP attempt limits, cooldown and per-flow send cap).
- No cleanup job for expired `otp_challenges`.
- A deactivated user's access token stays valid until it expires; users endpoints return 404 for them.
- A Step 1 token can be reused within its lifetime (relevant for password attempts until rate limiting exists).
- The existing `contextLoads` test needs a running Postgres and the secret env vars.
- Chat realtime uses Spring's in-memory simple broker and in-memory presence: fine for one instance only. Events aren't replayed; clients catch up over REST after reconnecting.
- No cleanup of orphaned/unconfirmed uploads in the bucket; no auto-complete job for rides left ONGOING.
- "Near me" ride search is a bounding box on the start point (no PostGIS).
- Ride search (`GET /rides?q=…`, `GET /rides/count`): `RideQueries.appendDiscoveryWhere` is the one WHERE builder for both. `q` is plain `lower(...) like` per word over title, description and waypoint names (no pg_trgm yet); LIKE wildcards are escaped in `RideServiceImpl.wordPatterns`.
- `GET /rides/mine` `when`: `UPCOMING`/`PAST` (My rides) plus `ACTIVE` (ONGOING) and `NOT_STARTED` (SCHEDULED) for the Rides tab.

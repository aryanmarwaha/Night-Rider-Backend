# The Riders API — v1

Reference for the The Riders backend REST API, for the Android app and other clients.

- **Base URL (local):** `http://localhost:8081`
- **Content type:** `application/json` (UTF-8) for requests and responses
- **Field naming:** camelCase
- **Timestamps:** ISO-8601 in UTC, e.g. `2026-10-24T12:05:00Z`
- **IDs:** UUID strings

> **Postman:** import `docs/postman/TheRiders.postman_collection.json`. It saves the step 1 token, access token and user ID automatically as you go.

## Contents

1. [Authentication overview](#1-authentication-overview)
2. [Auth endpoints](#2-auth-endpoints)
3. [User endpoints](#3-user-endpoints)
4. [Pagination and uploads](#4-pagination-and-uploads)
5. [Conversation and message endpoints](#5-conversation-and-message-endpoints)
   - [5.13 Realtime (WebSocket / STOMP)](#513-realtime-websocket--stomp)
   - [5.14 Push devices (FCM)](#514-push-devices-fcm)
6. [Ride endpoints](#6-ride-endpoints)
6a. [In-app notifications](#6a-in-app-notifications)
6b. [App feedback](#6b-app-feedback)
7. [Errors](#7-errors)
8. [Client integration notes](#8-client-integration-notes)

---

## 1. Authentication overview

### Tokens

| Token | Where it comes from | What it's for | Lifetime |
|---|---|---|---|
| **Step 1 token** (`step1Token`) | `POST /auth/identify` | Carries the identified email or phone into step 2. **Not** accepted as an API credential. | about 5 min |
| **Access token** (`accessToken`) | Any successful login | `Authorization: Bearer <accessToken>` on protected endpoints | about 1 h (`expiresInSeconds`) |

Treat both tokens as opaque strings. Don't parse them in the app, and don't log them.

There is no refresh token yet. When the access token expires (any protected call returns `401 UNAUTHORIZED`), send the user through login again.

### Login flow

```
                    POST /api/v1/auth/identify
                  { identifierType, identifier }
                              │
                 { isPasswordSet, step1Token }
                              │
          ┌───────────────────┴───────────────────┐
  isPasswordSet = true                    isPasswordSet = false
          │                                        │
POST /auth/verify/password             POST /auth/otp/request
 { step1Token, password }                { step1Token }
          │                                        │   (optional) POST /auth/otp/resend
          │                              POST /auth/otp/verify
          │                              { step1Token, otp }
          └───────────────────┬────────────────────┘
                              ▼
           { accessToken, tokenType, expiresInSeconds, isNewUser, user }
```

- **New users** sign up through the OTP branch. Step 1 returns `isPasswordSet: false` for unknown identifiers, and the account is created when the OTP is verified (`isNewUser: true`).
- **Google sign-in** is a separate one-step flow: `POST /api/v1/auth/google`.
- **Adding a password:** a signed-in user who has no password can add one with `POST /api/v1/auth/set-password`. After that, the account must log in with the password; OTP login is refused for it.

### Login-flow variants (A/B test)

The server enables Step 1 routes according to `THERIDERS_LOGIN_FLOW_VARIANT` (`theriders.identity.login-flow.variant`):

| Variant | Value | `/identify` + `/otp/request` | `/identify/send-otp` |
|---|---|---|---|
| 1 | `TWO_STEP` (default) | ✅ | ❌ |
| 2 | `BOTH` | ✅ | ✅ |

- The app picks which flow to use (A/B bucketing happens on the client). The server only switches routes on and off.
- All other auth routes work in **every** variant, including `/identify` and `/otp/request`.
- A disabled route returns `404` with code `LOGIN_FLOW_DISABLED`.

**Variant B flow (`/identify/send-otp`):**

```
POST /api/v1/auth/identify/send-otp { identifierType, identifier }
  ├─ isPasswordSet = true  → POST /auth/verify/password (no code sent)
  └─ isPasswordSet = false → code already sent (otpSent = true) → POST /auth/otp/verify
                              (otpSent = false → delivery failed → POST /auth/otp/resend)
```

### Identifier rules

| Type | Accepted input | Normalised to |
|---|---|---|
| `email` | Any valid address, up to 254 chars | trimmed and lower-cased (dots and `+tags` are kept) |
| `phone` | `+<countrycode><number>`, `00<countrycode>…`, or a 10-digit national number (an optional leading `0` is ignored) | E.164, e.g. `+919876543210` (10-digit numbers get `+91`) |

Spaces, `-`, `(`, `)` and `.` are stripped from phone numbers.

---

## 2. Auth endpoints

Base path: `/api/v1/auth`. All of these are public except `set-password`.

### 2.1 Identify — `POST /api/v1/auth/identify`

Step 1. Checks the identifier and returns a short-lived Step 1 token. It never creates an account.

**Request**

```json
{
  "identifierType": "phone",
  "identifier": "+91 98765 43210"
}
```

| Field | Type | Required | Notes |
|---|---|---|---|
| `identifierType` | string | yes | `"email"` or `"phone"` (case-insensitive) |
| `identifier` | string | yes | max 320 chars |

**200 OK**

```json
{
  "isPasswordSet": false,
  "step1Token": "eyJhbGciOiJIUzI1NiJ9…",
  "validTill": "2026-10-24T12:05:00Z"
}
```

| Field | Notes |
|---|---|
| `isPasswordSet` | `true` → go to password login. `false` → go to OTP (returned for passwordless accounts **and** for unknown identifiers). |
| `step1Token` | Send it in every step-2 call. |
| `validTill` | After this time, restart from identify. |

**Errors:** `400 VALIDATION_FAILED`, `400 INVALID_IDENTIFIER_TYPE`, `400 INVALID_IDENTIFIER`

---

### 2.1b Identify and send OTP — `POST /api/v1/auth/identify/send-otp`

Available only in variant 2 (`BOTH`). Does Step 1 and, for passwordless or unknown identifiers, **sends the login code in the same call**.

**Request:** same as [Identify](#21-identify--post-apiv1authidentify).

```json
{ "identifierType": "email", "identifier": "rider@example.com" }
```

**200 OK** (code sent):

```json
{
  "isPasswordSet": false,
  "step1Token": "eyJhbGciOiJIUzI1NiJ9…",
  "validTill": "2026-10-24T12:05:00Z",
  "otpSent": true,
  "expiresInSeconds": 300,
  "resendAvailableInSeconds": 30
}
```

**200 OK** (password account; no code is sent):

```json
{
  "isPasswordSet": true,
  "step1Token": "eyJhbGciOiJIUzI1NiJ9…",
  "validTill": "2026-10-24T12:05:00Z",
  "otpSent": false,
  "expiresInSeconds": null,
  "resendAvailableInSeconds": null
}
```

| Field | Notes |
|---|---|
| `isPasswordSet` | `true`: go to password login. `false`: go to the OTP screen. |
| `otpSent` | `true`: a code was sent. `false` with `isPasswordSet: false`: delivery failed; show the OTP screen with a retry button that calls `/otp/resend`. |
| `expiresInSeconds` / `resendAvailableInSeconds` | Present only when `otpSent` is `true`. |

Then continue with [Verify OTP](#25-verify-otp--post-apiv1authotpverify) or [Resend OTP](#24-resend-otp--post-apiv1authotpresend). Don't call `/otp/request` in this flow: a code was just sent, so it would hit the 30 s resend cooldown.

**Errors:** `400 VALIDATION_FAILED`, `400 INVALID_IDENTIFIER_TYPE`, `400 INVALID_IDENTIFIER`, `404 LOGIN_FLOW_DISABLED` (variant 1). Delivery failures do **not** return an error here (see `otpSent`).

---

### 2.2 Password login — `POST /api/v1/auth/verify/password`

Use this when `isPasswordSet` was `true`.

**Request**

```json
{
  "step1Token": "eyJhbGciOiJIUzI1NiJ9…",
  "password": "my-secret-password"
}
```

| Field | Type | Required | Notes |
|---|---|---|---|
| `step1Token` | string | yes | from identify |
| `password` | string | yes | max 128 chars |

**200 OK:** [Auth response](#auth-response)

**Errors:**

| Status | Code | When |
|---|---|---|
| 400 | `VALIDATION_FAILED` | missing or invalid fields |
| 401 | `INVALID_STEP1_TOKEN` | token invalid or expired → restart from identify |
| 401 | `INVALID_CREDENTIALS` | wrong password or no usable account (deliberately generic) |
| 400 | `OTP_LOGIN_REQUIRED` | account has no password → use the OTP flow |

---

### 2.3 Request OTP — `POST /api/v1/auth/otp/request`

Sends a code to the email or phone inside the Step 1 token. The destination can't be changed by the client.

**Request**

```json
{ "step1Token": "eyJhbGciOiJIUzI1NiJ9…" }
```

**200 OK**

```json
{
  "message": "If the account is eligible, a verification code has been sent.",
  "expiresInSeconds": 300,
  "resendAvailableInSeconds": 30
}
```

| Field | Notes |
|---|---|
| `expiresInSeconds` | How long the code is valid. |
| `resendAvailableInSeconds` | Earliest time to call resend. Use it to drive the countdown timer. |

**Errors:**

| Status | Code | When |
|---|---|---|
| 401 | `INVALID_STEP1_TOKEN` | token invalid or expired |
| 400 | `PASSWORD_LOGIN_REQUIRED` | account has a password → use password login |
| 429 | `OTP_RESEND_COOLDOWN` | a code was sent less than 30 s ago in this flow (`Retry-After` header holds the seconds to wait) |
| 429 | `OTP_SEND_LIMIT` | too many codes in this flow (default 5) → restart from identify |
| 503 | `OTP_DELIVERY_FAILED` | The code could not be sent. Email is sent over SMTP (locally it shows up in Mailpit at http://localhost:8025). **Phone numbers currently always get this error**, because no SMS gateway is integrated yet. |

---

### 2.4 Resend OTP — `POST /api/v1/auth/otp/resend`

Same request, response and errors as [Request OTP](#23-request-otp--post-apiv1authotprequest), . It sends a new code and invalidates the previous one.

One extra error:

| Status | Code | When |
|---|---|---|
| 400 | `OTP_NOT_REQUESTED` | no code has been requested in this flow yet |

---

### 2.5 Verify OTP — `POST /api/v1/auth/otp/verify`

Verifies the code. On success it signs the user in, or creates the account if none exists.

**Request**

```json
{
  "step1Token": "eyJhbGciOiJIUzI1NiJ9…",
  "otp": "123456"
}
```

| Field | Type | Required | Notes |
|---|---|---|---|
| `step1Token` | string | yes | the same token used to request the code |
| `otp` | string | yes | 6 digits |

**200 OK:** [Auth response](#auth-response). `isNewUser: true` means the account was just created; the email or phone is marked verified.

**Errors:**

| Status | Code | When | Client action |
|---|---|---|---|
| 401 | `INVALID_STEP1_TOKEN` | token invalid or expired | restart from identify |
| 401 | `OTP_INVALID` | wrong code | let the user retry |
| 401 | `OTP_EXPIRED` | code older than 5 min | offer resend |
| 401 | `OTP_NOT_FOUND` | no active code (never sent, already used, or replaced) | offer resend |
| 429 | `OTP_ATTEMPTS_EXCEEDED` | 5 wrong attempts on this code | offer resend |
| 400 | `PASSWORD_LOGIN_REQUIRED` | account has a password | go to password login |
| 401 | `AUTHENTICATION_FAILED` | account deactivated or unavailable | show a generic error |

---

### 2.6 Google sign-in — `POST /api/v1/auth/google`

The app gets a Google **ID token**, using Credential Manager / Google Sign-In with the backend's **Web client ID** as the server client ID, and sends it here.

**Request**

```json
{ "idToken": "eyJhbGciOiJSUzI1NiIsImtpZCI6…" }
```

**200 OK:** [Auth response](#auth-response)

How the account is resolved:

1. If this Google account is already linked to a user, that user is signed in.
2. Otherwise, if Google reports a **verified** email that matches an existing user, the Google account is linked to that user.
3. Otherwise a new user is created from the Google profile (email, given and family name, display name), with `isNewUser: true`.

**Errors:**

| Status | Code | When |
|---|---|---|
| 401 | `INVALID_GOOGLE_TOKEN` | signature, issuer, audience or expiry check failed |
| 400 | `GOOGLE_EMAIL_NOT_VERIFIED` | new sign-up, but the Google account has no verified email |
| 401 | `AUTHENTICATION_FAILED` | linked account is deactivated |
| 503 | `GOOGLE_SIGN_IN_UNAVAILABLE` | Google sign-in isn't configured on the server, or Google's keys are unreachable |

---

### 2.6b Password status — `GET /api/v1/auth/password` 🔒

**200 OK** → `{ "isPasswordSet": true }`. Settings shows "Change password" or "Set a password".

### 2.7 Set or change password — `POST /api/v1/auth/set-password`

🔒 Requires `Authorization: Bearer <accessToken>`.

**Request**

```json
{
  "currentPassword": "old-password",
  "newPassword": "new-strong-password"
}
```

| Field | Type | Required | Notes |
|---|---|---|---|
| `currentPassword` | string | only if the account already has a password | max 128 chars |
| `newPassword` | string | yes | 8 chars minimum, 72 bytes maximum (UTF-8), not blank |

**204 No Content**

**Errors:**

| Status | Code | When |
|---|---|---|
| 400 | `WEAK_PASSWORD` | new password fails the policy |
| 400 | `INVALID_CURRENT_PASSWORD` | `currentPassword` missing or wrong (password already set) |
| 401 | `UNAUTHORIZED` | missing or invalid access token |
| 401 | `AUTHENTICATION_FAILED` | account deactivated |

---

### Auth response

Returned by every successful login (`verify/password`, `otp/verify`, `google`).

```json
{
  "accessToken": "eyJhbGciOiJIUzI1NiJ9…",
  "tokenType": "Bearer",
  "expiresInSeconds": 3600,
  "isNewUser": false,
  "user": {
    "id": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11",
    "email": "rider@example.com",
    "phoneNumber": "+919876543210",
    "displayName": "NightOwl",
    "profileComplete": true
  }
}
```

| Field | Notes |
|---|---|
| `accessToken` | Send it as `Authorization: Bearer <accessToken>`. |
| `expiresInSeconds` | Token lifetime from now. |
| `isNewUser` | `true` only when this login created the account. |
| `user.email` / `user.phoneNumber` | Either can be `null`, depending on how the user signed up. |
| `user.profileComplete` | `false` until `firstName` and `displayName` are set. Show profile setup and save it with `PATCH /users/me`. |

---

## 3. User endpoints

Base path: `/api/v1/users`. 🔒 **All** user endpoints require `Authorization: Bearer <accessToken>`.

### 3.1 Get my profile — `GET /api/v1/users/me`

**200 OK**

```json
{
  "id": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11",
  "email": "rider@example.com",
  "phoneNumber": "+919876543210",
  "emailVerified": true,
  "phoneVerified": true,
  "verified": true,
  "displayName": "NightOwl",
  "firstName": "Aryan",
  "middleName": null,
  "lastName": "M",
  "username": "nightowl",
  "bio": "Sunday sunrise rides.",
  "homeCity": "Bengaluru",
  "avatarKey": "users/5b0f…/avatar/3f2a….jpg",
  "avatarUrl": "https://…presigned…",
  "coverKey": null,
  "coverUrl": null,
  "profileComplete": true,
  "memberSince": "2026-10-24T11:58:12Z"
}
```

`verified` = email **or** phone verified. Photo URLs are short-lived; cache images by key.

**Errors:** `401 UNAUTHORIZED`, `404 USER_NOT_FOUND` (account deactivated)

---

### 3.2 Update my profile — `PATCH /api/v1/users/me`

Only these fields can be changed. Omitted or `null` fields are left as they are. Email, phone, verification status and account status can't be changed here.

**Request** (any subset)

```json
{
  "displayName": "NightOwl",
  "firstName": "Aryan",
  "middleName": "",
  "lastName": "M",
  "username": "nightowl",
  "bio": "Sunday sunrise rides.",
  "homeCity": "Bengaluru",
  "avatarKey": "users/5b0f…/avatar/3f2a….jpg"
}
```

| Field | Rules |
|---|---|
| `displayName` | 2–50 chars after trimming. Can't be cleared. |
| `firstName` | 1–50 chars after trimming. Can't be cleared. |
| `middleName` | up to 50 chars. Send `""` to clear. |
| `lastName` | up to 50 chars. Send `""` to clear. |
| `username` | 3–20 chars of `a-z 0-9 _ .`, starting and ending with a letter/digit, no `..`; stored lower-case (a leading `@` is dropped). Some names are reserved. Send `""` to clear. |
| `bio` | up to 160 chars. Send `""` to clear. |
| `homeCity` | up to 60 chars. Send `""` to clear. |
| `avatarKey`, `coverKey` | the `mediaKey` from [3.7](#37-profile-photos) after uploading; the old photo is deleted. Remove with `DELETE`. |

**200 OK:** the updated profile, same shape as [Get my profile](#31-get-my-profile--get-apiv1usersme)

**Errors:** `400 VALIDATION_FAILED`, `400 INVALID_PROFILE_FIELD`, `400 INVALID_USERNAME`, `409 USERNAME_TAKEN`, `400 INVALID_MEDIA_KEY` / `MEDIA_NOT_FOUND`, `401 UNAUTHORIZED`, `404 USER_NOT_FOUND`

---

### 3.3 Delete my account — `DELETE /api/v1/users/me`

Soft delete: the account is deactivated and can no longer sign in. Its email and phone stay reserved. Calling it again on an already deactivated account still returns 204.

After it commits, other services clean up (`UserDeactivatedEvent`): upcoming rides you organize are **cancelled**, upcoming rides you joined or requested are **left**, you **leave every chat** (owner hand-over as usual), and your push devices and notification settings are deleted.

**204 No Content**

**Errors:** `401 UNAUTHORIZED`, `404 USER_NOT_FOUND`

The current access token stays technically valid until it expires, but user endpoints return `404` for a deactivated account. The app should discard the token after deleting.

---

### 3.4 Get a rider's public profile — `GET /api/v1/users/{userId}`

Returns only the fields other riders are allowed to see.

**200 OK**

```json
{
  "id": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11",
  "displayName": "NightOwl",
  "username": "nightowl",
  "bio": "Sunday sunrise rides.",
  "homeCity": "Bengaluru",
  "avatarKey": "users/…/avatar/….jpg",
  "avatarUrl": "https://…",
  "coverUrl": null,
  "verified": true,
  "primaryVehicle": { "id": "…", "type": "MOTORCYCLE", "make": "Royal Enfield", "model": "Himalayan 450", "year": 2024, "colour": "Kaza Brown", "style": "ADVENTURE", "primary": true },
  "memberSince": "2026-10-24T11:58:12Z"
}
```

Never email or phone. `primaryVehicle` is null with an empty garage. Stats come from [6.13](#613-stats--get-apiv1ridesstatsuserid).

**Errors:** `400` (`userId` isn't a UUID), `401 UNAUTHORIZED`, `404 USER_NOT_FOUND` (missing or deactivated)

### 3.5 Search riders by name — `GET /api/v1/users/search?q=&limit=`

For "Add members". Matches active riders whose display, first or last name **contains** `q` (case-insensitive), shortest display names first. You are never in the results.

- `q`: at least 2 characters after trimming, otherwise the result is an empty list.
- `limit`: default 20, max 30.

**200 OK** → public profiles as 3.4, without `bio`, `coverUrl` and `primaryVehicle` (null).

### 3.6 Username check — `GET /api/v1/users/username-available?u=`

As-you-type check for Edit profile. **200 OK** → `{ "available": true }` or `{ "available": false, "reason": "INVALID" | "RESERVED" | "TAKEN" }`. Your own current username counts as available.

### 3.7 Profile photos

| Endpoint | Result |
|---|---|
| `POST /api/v1/users/me/avatar/upload-url` `{ contentType, sizeBytes }` | upload ticket (see [Image uploads](#image-uploads-presigned-urls)); then `PATCH /users/me { "avatarKey": mediaKey }` |
| `POST /api/v1/users/me/cover/upload-url` `{ contentType, sizeBytes }` | same, then `PATCH /users/me { "coverKey": mediaKey }` |
| `DELETE /api/v1/users/me/avatar` / `…/cover` | **200** updated profile |

The app resizes before uploading: avatar ≤ 1024 px, cover ≤ 2048 px.

### 3.8 Garage — `/api/v1/users/me/vehicles`

| Endpoint | Result |
|---|---|
| `GET` | **200** `[vehicle]`, primary first |
| `POST` `{ type, make, model, year?, colour?, style?, primary? }` | **201** vehicle. The first bike is always primary |
| `PATCH /{vehicleId}` (any subset; `colour: ""` clears; `primary: true` makes it primary) | **200** vehicle |
| `DELETE /{vehicleId}` | **204**. Removing the primary promotes the oldest remaining bike |

Vehicle: `{ id, type, make, model, year, colour, style, primary }`.

- `type`: `MOTORCYCLE` / `BICYCLE`. `make` ≤ 40, `model` ≤ 60, `colour` ≤ 30 chars; `year` 1950 – next year.
- `style` must match the type — motorcycle: `STREET`, `SPORT`, `TOURING`, `ADVENTURE`, `CRUISER`, `OFF_ROAD`; bicycle: `ROAD`, `GRAVEL`, `MOUNTAIN`, `CITY`, `E_BIKE`.
- At most 10 bikes.

**Errors:** `400 INVALID_PROFILE_FIELD`, `404 VEHICLE_NOT_FOUND`, `409 GARAGE_FULL`

### 3.9 Notification settings — `GET` / `PUT /api/v1/users/me/notification-settings`

`{ "chatPush": true, "showPreview": true }` (both default on). `PUT` takes any subset and returns the settings.

- `chatPush: false` → no chat pushes at all.
- `showPreview: false` → chat pushes say "New message" instead of the text.
- To silence one chat, mute it ([5.8](#58-members) `PATCH /conversations/{id}/me`).

---

## 4. Pagination and uploads

### Cursor pagination

List endpoints return one page plus an opaque cursor:

```json
{ "items": [ ... ], "nextCursor": "MTc5NDA0OTcxMzUwNTowOjAxOWE..." }
```

Pass `nextCursor` back as `cursor` (or, for messages, as `before`/`after`) to get the next page. `nextCursor` is `null` on the last page. `limit` is optional and clamped to the endpoint's maximum. An invalid cursor returns `400 INVALID_CURSOR`.

### Image uploads (presigned URLs)

Image bytes never go through the API. Uploads take three steps:

1. **Ask for an upload URL** with the exact type and size of the file: `POST …/upload-url` `{ "contentType": "image/jpeg", "sizeBytes": 482113 }`. Allowed types: `image/jpeg`, `image/png`, `image/webp`; at most 10 MB.

   **200 OK**
   ```json
   {
     "mediaKey": "rides/0193.../images/7f1c...jpg",
     "uploadUrl": "http://10.0.2.2:9000/theriders-media/rides/...&X-Amz-Signature=...",
     "method": "PUT",
     "headers": { "content-type": "image/jpeg", "content-length": "482113" },
     "expiresAt": "2026-11-07T12:10:00Z"
   }
   ```
2. **Upload the file** with `method` to `uploadUrl`, sending every header in `headers` exactly as given and **no** `Authorization` header. Do it before `expiresAt` (10 minutes).
3. **Attach it** by sending `mediaKey` to the endpoint that uses it (ride images, conversation logo, image message).

Responses contain short-lived download URLs (`url`, `displayPictureUrl`, `coverImageUrl`; valid about 1 hour). **Cache images by `mediaKey`**, not by URL, and re-fetch the resource when a URL expires.

Upload errors: `400 UNSUPPORTED_MEDIA_TYPE`, `400 MEDIA_TOO_LARGE`, `400 INVALID_MEDIA_KEY` (key from another resource or purpose), `400 MEDIA_NOT_FOUND` (nothing was uploaded under the key), `503 MEDIA_STORAGE_UNAVAILABLE`.

---

## 5. Conversation and message endpoints

Base path: `/api/v1/conversations`. 🔒 All endpoints require `Authorization: Bearer <accessToken>`.

- Only **active members** can see a conversation. Everyone else gets `404 CONVERSATION_NOT_FOUND` (the API never says whether a conversation exists).
- Roles: `OWNER` (one) > `ADMIN` > `MEMBER`.
- An **archived** conversation is read-only: changes return `409 CONVERSATION_ARCHIVED`.

### Conversation object

```json
{
  "id": "0193f0c2-9a7e-7b31-8f42-3c9d1e2a4b5c",
  "type": "GROUP",
  "title": "Sunday Nandi Hills run",
  "description": "Meet at the Hebbal flyover",
  "displayPictureKey": "conversations/0193.../logo/5d2e...jpg",
  "displayPictureUrl": "http://localhost:9000/theriders-media/...",
  "status": "ACTIVE",
  "createdBy": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11",
  "memberCount": 12,
  "myRole": "OWNER",
  "unreadCount": 3,
  "pinnedMessageIds": ["0193f0c3-..."],
  "lastMessage": { "...": "message object, or null" },
  "lastActivityAt": "2026-11-07T11:58:12Z",
  "createdAt": "2026-11-01T09:00:00Z",
  "updatedAt": "2026-11-07T10:00:00Z"
}
```

`unreadCount` counts messages from others newer than your read marker (`POST …/read`), excluding deleted and `SYSTEM` messages.

### 5.1 Create a conversation — `POST /api/v1/conversations`

```json
{ "title": "Sunday Nandi Hills run", "description": "optional", "memberIds": ["<userId>", "..."] }
```

`title` 1–80 characters, `description` ≤ 500, `memberIds` optional (≤ 100, existing active users). The caller becomes `OWNER`.

**201 Created** → conversation object. **Errors:** `400 VALIDATION_FAILED`, `400 INVALID_MEMBERS`, `409 MEMBER_LIMIT_REACHED`

### 5.2 Inbox — `GET /api/v1/conversations?role=&cursor=&limit=`

Your active conversations, most recent activity first (`limit` default 50, max 100). **200 OK** → `{ items: [conversation], nextCursor }`

- `role=ADMIN` (optional) keeps only **group** chats where you are `OWNER` or `ADMIN` — the chats a ride can attach to (create-ride "Use one of my chats"). Pass the same `role` with `cursor` for later pages.

### 5.3 Get one — `GET /api/v1/conversations/{conversationId}`

**200 OK** → conversation object. **Errors:** `404 CONVERSATION_NOT_FOUND`

### 5.4 Update — `PATCH /api/v1/conversations/{conversationId}` (owner/admin)

Any subset of `{ "title": "...", "description": "...", "displayPictureKey": "<mediaKey>" }`. An empty `description` clears it. To set the logo, upload it first with 5.5 and send its `mediaKey`.

**200 OK** → conversation object. **Errors:** `403 NOT_CONVERSATION_ADMIN`, media errors, `409 CONVERSATION_ARCHIVED`

### 5.5 Logo upload URL — `POST /api/v1/conversations/{conversationId}/display-picture/upload-url` (owner/admin)

Body `{ contentType, sizeBytes }`, response: upload ticket (see [Image uploads](#image-uploads-presigned-urls)).

`DELETE /api/v1/conversations/{conversationId}/display-picture` removes the logo → **200** conversation object.

### 5.6 Archive — `DELETE /api/v1/conversations/{conversationId}` (owner)

**204 No Content.** The conversation becomes read-only. **Errors:** `403 NOT_CONVERSATION_OWNER`

### 5.7 Pins — `PUT` / `DELETE /api/v1/conversations/{conversationId}/pins/{messageId}` (owner/admin)

Pins or unpins a message (at most 10 pins; pinning twice is a no-op). Deleting a message also unpins it.

**200 OK** → conversation object. **Errors:** `403 NOT_CONVERSATION_ADMIN`, `404 MESSAGE_NOT_FOUND`, `409 PIN_LIMIT_REACHED`

### 5.8 Members

| Endpoint | Who | Result |
|---|---|---|
| `GET /api/v1/conversations/{id}/members?cursor=&limit=` | any member | `{ items: [{ userId, displayName, role, joinedAt, lastReadMessageId }], nextCursor }`, oldest first |
| `POST /api/v1/conversations/{id}/members` `{ "userIds": [...] }` | owner/admin | **200** list of added members (already-active users are skipped) |
| `PATCH /api/v1/conversations/{id}/members/{userId}` `{ "role": "ADMIN" }` | owner | **200** member. `role: OWNER` transfers ownership; you become `ADMIN` |
| `DELETE /api/v1/conversations/{id}/members/{userId}` | owner removes admins/members; admins remove members | **204** |
| `POST /api/v1/conversations/{id}/leave` | any member | **204**. If the owner leaves, the oldest admin (else the oldest member) becomes owner; when the last member leaves, the conversation is archived |
| `POST /api/v1/conversations/{id}/read` `{ "lastReadMessageId": "..." }` | any member | **204**. Moves your read marker forward (never back) |
| `PATCH /api/v1/conversations/{id}/me` `{ "mutedUntil": "2026-12-01T00:00:00Z" }` | any member | **200** `{ mutedUntil }`. No pushes for this chat until then; `null` (or a past time) unmutes. Use a far-future time for "until I turn it on". The conversation object carries your `mutedUntil` |

**Errors:** `400 INVALID_MEMBERS`, `400 INVALID_MEMBER_OPERATION` (changing/removing yourself), `403 NOT_CONVERSATION_ADMIN`, `403 NOT_CONVERSATION_OWNER`, `404 MEMBER_NOT_FOUND`, `409 MEMBER_LIMIT_REACHED` (500 members)

### Message object

```json
{
  "id": "0193f0c3-1b2c-7d4e-9f00-112233445566",
  "conversationId": "0193f0c2-9a7e-7b31-8f42-3c9d1e2a4b5c",
  "senderId": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11",
  "sender": { "userId": "5b0f6a3e-2c1d-4f7e-9a51-0c6b2f9d8e11", "displayName": "Meera" },
  "messageType": "PLAIN_TEXT_WITH_IMAGES",
  "content": "Sunrise at the top!",
  "metadata": {
    "images": [
      { "mediaKey": "conversations/.../messages/...jpg", "url": "http://...", "width": 1080, "height": 1440, "contentType": "image/jpeg" }
    ]
  },
  "ride": null,
  "replyToMessageId": null,
  "clientMessageId": "c5a7e0b2-6f0d-4a8e-9a3b-6c1d2e3f4a5b",
  "createdAt": "2026-11-07T06:12:40Z",
  "editedAt": null,
  "isDeleted": false,
  "actor": null
}
```

- `sender` is `null` for `SYSTEM` messages (and `displayName` is `null` for deactivated users). `actor` is set on `SYSTEM` messages: the member who caused the event (`metadata.actorId`), so clients can render "*Aryan added the ride …*" without a lookup.

| `messageType` | Sent by | `content` | `metadata` |
|---|---|---|---|
| `PLAIN_TEXT` | members | required (≤ 4000) | none |
| `PLAIN_TEXT_WITH_IMAGES` | members | optional caption | `images`: 1–10 uploaded images |
| `RIDE` | members | optional comment | `rideRefId`: a ride you can see |
| `SYSTEM` | server only | `null` | `event` (`RIDE_LINKED`), `actorId`, `rideRefId` |

- **`ride`** holds **live** ride details for `metadata.rideRefId` (RIDE and SYSTEM messages), looked up when you read the message — the chat stores only the id:
  `{ id, title, startsAt, status, vehicleType, coverImageUrl, participantCount, maxParticipants }`.
  `ride` is `null` if the ride can't be shown; show "Ride unavailable".
- **`SYSTEM` / `RIDE_LINKED`:** posted when a ride is created with this chat or attached to it. Render e.g. "*<actor> added the ride <ride.title>*". One chat can serve several rides.
- Deleted messages keep their place: `isDeleted: true`, and `content`, `metadata` and `ride` are `null`.
- Message ids are time-ordered.

### 5.9 List messages — `GET /api/v1/conversations/{id}/messages`

| Query | Returns |
|---|---|
| (none) | latest messages, **newest first** |
| `before=<messageId>` | older messages, newest first (scrolling up) |
| `after=<messageId>` | newer messages, **oldest first** (polling for new ones) |

`limit` default 50, max 100. `nextCursor` is a message id: pass it again as the same parameter (`before` or `after`). Sending both returns `400 INVALID_PAGINATION`.

New messages arrive over the realtime channel (5.13). After a reconnect, catch up with `after=<newest id you have>`.

### 5.10 Send a message — `POST /api/v1/conversations/{id}/messages`

```json
{
  "clientMessageId": "c5a7e0b2-6f0d-4a8e-9a3b-6c1d2e3f4a5b",
  "messageType": "PLAIN_TEXT",
  "content": "On my way",
  "metadata": null,
  "replyToMessageId": null
}
```

- Images: upload each with `POST /api/v1/conversations/{id}/messages/upload-url` first, then send `"messageType": "PLAIN_TEXT_WITH_IMAGES", "metadata": { "images": [{ "mediaKey": "...", "width": 1080, "height": 1440 }] }`.
- Ride: `"messageType": "RIDE", "metadata": { "rideRefId": "<rideId>" }`.
- **`clientMessageId`** is generated by the app once per message. Retrying with the same id never creates a duplicate: the stored message comes back with **200** instead of **201**.

**201 Created** (new) / **200 OK** (retry) → message object.
**Errors:** `400 VALIDATION_FAILED`, `400 MESSAGE_TYPE_NOT_ALLOWED` (`SYSTEM`), `400 INVALID_MESSAGE_CONTENT`, `400 INVALID_MESSAGE_METADATA`, `400 INVALID_RIDE_REFERENCE`, `400 INVALID_REPLY_TARGET`, media errors, `409 CONVERSATION_ARCHIVED`, `503 RIDE_REFERENCES_UNAVAILABLE`

### 5.11 Edit — `PATCH /api/v1/conversations/{id}/messages/{messageId}`

`{ "content": "..." }`. Only your own, non-deleted, non-SYSTEM messages; only the text changes (images and rides stay). Sets `editedAt`.
**200 OK** → message object. **Errors:** `403 MESSAGE_NOT_EDITABLE`, `400 INVALID_MESSAGE_CONTENT`, `404 MESSAGE_NOT_FOUND`

### 5.12 Delete — `DELETE /api/v1/conversations/{id}/messages/{messageId}`

Your own messages; owners/admins can delete any message (including SYSTEM). Soft delete, idempotent.
**204 No Content.** **Errors:** `403 MESSAGE_DELETE_FORBIDDEN`, `404 MESSAGE_NOT_FOUND`

### 5.13 Realtime (WebSocket / STOMP)

One connection per app session carries every chat event for the signed-in user.

- **Endpoint:** `ws://<host>/ws` (plain WebSocket, STOMP 1.2; no SockJS). The HTTP upgrade itself needs no token.
- **CONNECT** frame header `Authorization: Bearer <accessToken>`. A missing or invalid token gets an `ERROR` frame and the socket closes. Heart-beats: the server offers `10000,10000`.
- **SUBSCRIBE** only to `/user/queue/chat`. Any other destination is refused.
- When the access token expires the server refuses further `SEND`s; reconnect with a fresh token.
- **Catch-up:** events are not replayed. After every (re)connect, refresh the inbox (`GET /api/v1/conversations`) and fetch `…/messages?after=<newest id>` for open chats.

Every event is a JSON envelope:

```json
{ "type": "message.created", "conversationId": "0193f0c2-...", "at": "2026-11-07T06:12:40Z", "payload": { } }
```

| `type` | `payload` |
|---|---|
| `message.created` / `message.updated` / `message.deleted` | message object (a deleted one has `isDeleted: true`) |
| `conversation.updated` | `{ id, type, title, description, displayPictureUrl, status, memberCount, pinnedMessageIds, lastActivityAt }` |
| `conversation.added` | same payload — you were added; fetch the full conversation (5.3) |
| `conversation.removed` | same payload — you left or were removed; drop the chat locally |
| `member.changed` | `{ upserted: [member], removed: [userId], memberCount }` (member as in 5.8) |
| `read.updated` | `{ userId, lastReadMessageId }` |
| `typing` | `{ userId, until }` — show "typing…" until `until` |

**Typing:** `SEND /app/conversations/{conversationId}/typing` with an empty body. Send at most every 3 s while the user types; other members get `typing` (not the sender). Non-members are ignored.

Your own sends also come back as `message.created`; match them by `clientMessageId`.

### 5.14 Push devices (FCM)

Members who aren't connected over 5.13 (and haven't muted the chat) get an FCM **data** message for each new message:

```json
{ "type": "chat.message", "title": "<chat title>", "body": "Meera: Leaving Hebbal in 10", "conversationId": "...", "messageId": "..." }
```

Messages for the same chat share a collapse key. The app builds the notification itself.

| Endpoint | Result |
|---|---|
| `PUT /api/v1/users/me/devices` `{ "token": "<fcm token>", "platform": "ANDROID", "appVersion": "1.0.0" }` | **204**. Registers or refreshes the token (a token moves to the latest user that registers it). Call after login and on every token refresh |
| `DELETE /api/v1/users/me/devices/{token}` | **204**. Call on logout. Removing an unknown token is a no-op |

`platform`: `ANDROID`, `IOS`, `WEB`. Tokens FCM reports as invalid are deleted automatically. **Errors:** `400 VALIDATION_FAILED`

Other FCM data message types (see [6a](#6a-in-app-notifications)): `notification.sync` (silent: refresh the bell) and `notification.new` (show it; carries `title`, `body`, `notificationId`, optional `deepLink`).

---

## 6. Ride endpoints

Base path: `/api/v1/rides`.

- 🌐 **Public (guests allowed):** `GET /api/v1/rides` (discovery) and `GET /api/v1/rides/{rideId}`. Without a token the viewer fields are empty: `isBookmarked: false`, `myParticipation`/`myParticipationStatus: null`, no `conversationId`. With a token they are filled in. An expired or invalid token still returns `401 UNAUTHORIZED`, so send one only when logged in.
- 🔒 Every other ride endpoint requires `Authorization: Bearer <accessToken>`.

- Anyone with a ride's id can read it. `PRIVATE` rides are only hidden from discovery (share them by link or in a chat).
- Only the **organizer** (creator) can change a ride, manage riders, link a chat and start/complete/cancel it (`403 NOT_RIDE_ORGANIZER` otherwise).

### Lifecycle

```
SCHEDULED ──start──► ONGOING ──complete──► COMPLETED
    └──cancel (DELETE)──► CANCELLED
```

| Action | Allowed when |
|---|---|
| Start | `SCHEDULED`, from 60 minutes before `startsAt` (else `409 RIDE_START_TOO_EARLY`) |
| Complete | `ONGOING` |
| Cancel | `SCHEDULED` |
| Edit details, route, images | `SCHEDULED` |
| Join, approve/reject requests, leave, remove riders, link/unlink chat | `SCHEDULED` or `ONGOING` (riders can join a ride that already started) |

Anything else returns `409 RIDE_INVALID_STATE`. `COMPLETED` and `CANCELLED` rides are read-only.

### Ride object

```json
{
  "id": "0193f0a1-...",
  "organizerId": "5b0f6a3e-...",
  "organizerDisplayName": "NightOwl",
  "title": "Sunday Nandi Hills run",
  "description": "Easy pace, breakfast at the top",
  "vehicleType": "MOTORCYCLE",
  "difficulty": "MODERATE",
  "visibility": "PUBLIC",
  "joinPolicy": "OPEN",
  "status": "SCHEDULED",
  "startsAt": "2026-11-09T00:30:00Z",
  "timeZone": "Asia/Kolkata",
  "estimatedDurationMinutes": 240,
  "startedAt": null,
  "completedAt": null,
  "cancelledAt": null,
  "maxParticipants": 15,
  "participantCount": 4,
  "spotsLeft": 11,
  "ridersPreview": [ { "userId": "5b0f6a3e-...", "displayName": "NightOwl" }, { "userId": "...", "displayName": "Jordan" } ],
  "isBookmarked": false,
  "route": {
    "encodedPolyline": "kxzlAs~oxM...",
    "distanceMeters": 61200,
    "durationSeconds": 5400,
    "waypoints": [
      { "position": 0, "kind": "START", "lat": 13.0358, "lng": 77.5970, "name": "Hebbal flyover", "placeId": "ChIJ..." },
      { "position": 1, "kind": "END", "lat": 13.3702, "lng": 77.6835, "name": "Nandi Hills", "placeId": null }
    ]
  },
  "images": [ { "id": "...", "mediaKey": "rides/.../images/...jpg", "url": "http://...", "width": 1600, "height": 900, "position": 0 } ],
  "coverImageUrl": "http://...",
  "conversationId": "0193f0c2-...",
  "myParticipation": { "role": "RIDER", "status": "JOINED", "joinedAt": "2026-11-07T08:00:00Z" },
  "distanceKm": null,
  "createdAt": "2026-11-07T07:00:00Z",
  "updatedAt": "2026-11-07T08:00:00Z"
}
```

- `participantCount` counts `JOINED` riders including the organizer. `maxParticipants: null` = unlimited.
- `spotsLeft` = `maxParticipants − participantCount`, `null` when unlimited.
- `ridersPreview`: the first 3 `JOINED` riders (organizer usually first), for avatar stacks. Initials are derived on the client from `displayName`.
- `conversationId` is shown only to the organizer and `JOINED` riders.
- `myParticipation` is your own participation, or `null`. Status: `PENDING`, `JOINED`, `REJECTED`, `LEFT` or `REMOVED`.
- The first image is the cover (`coverImageUrl`).
- `distanceKm` is set only in `near` searches (straight-line distance to the start).

### 6.1 Create — `POST /api/v1/rides`

Header (recommended): `Idempotency-Key: <1–64 letters, digits, - or _>`. The Android app sends its local draft id, so a publish retried after a timeout can't create the ride twice.

```json
{
  "title": "Sunday Nandi Hills run",
  "description": "optional",
  "vehicleType": "MOTORCYCLE",
  "difficulty": "MODERATE",
  "visibility": "PUBLIC",
  "joinPolicy": "OPEN",
  "startsAt": "2026-11-09T00:30:00Z",
  "timeZone": "Asia/Kolkata",
  "estimatedDurationMinutes": 240,
  "maxParticipants": 15,
  "route": {
    "encodedPolyline": "kxzlAs~oxM...",
    "distanceMeters": 61200,
    "durationSeconds": 5400,
    "waypoints": [
      { "kind": "START", "lat": 13.0358, "lng": 77.5970, "name": "Hebbal flyover", "placeId": "ChIJ..." },
      { "kind": "STOP",  "lat": 13.2000, "lng": 77.6500, "name": "Fuel stop" },
      { "kind": "END",   "lat": 13.3702, "lng": 77.6835, "name": "Nandi Hills" }
    ]
  },
  "conversation": { "mode": "CREATE" }
}
```

- Required: `title` (3–100), `vehicleType` (`BICYCLE`/`MOTORCYCLE`), `startsAt` (future), `timeZone` (IANA id), `route`. `visibility` defaults to `PUBLIC`, `joinPolicy` to `OPEN`. `maxParticipants` 2–500 or omitted.
- **Route:** the app builds it with Google Maps/Routes. 2–25 waypoints: one `START` first, `STOP`s, one `END` last. `encodedPolyline` is Google's encoded polyline (precision 5) and must begin/end within 500 m of `START`/`END`.
- **`conversation`** (optional):
  - `{ "mode": "CREATE" }` creates a new group chat named after the ride, with you as owner.
  - `{ "mode": "ATTACH", "conversationId": "<id>" }` uses an existing chat where you are owner/admin. One chat can serve several rides.
  - Either way a `SYSTEM` `RIDE_LINKED` message is posted in the chat.

The organizer is the first `JOINED` participant. **201 Created** → ride object.
If you already created a ride with the same `Idempotency-Key`, nothing new happens: **200 OK** → that ride object (the body of the repeat is ignored). Two identical requests racing each other: one wins, the other gets `409 CONFLICT`; retrying it returns 200.
**Errors:** `400 VALIDATION_FAILED`, `400 INVALID_RIDE` (also a malformed `Idempotency-Key`), `409 CONFLICT`, `400 INVALID_ROUTE`, `400 INVALID_CONVERSATION_LINK`, `403 NOT_CONVERSATION_ADMIN`, `404 CONVERSATION_NOT_FOUND`, `409 CONVERSATION_ARCHIVED`

### Ride summary object (lists)

`GET /rides`, `GET /rides/mine` and `GET /rides/bookmarked` return this lighter shape (no polyline or waypoint list). Open `GET /rides/{rideId}` for the full ride object.

```json
{
  "id": "0193f0a1-...",
  "title": "Midnight Coast Run",
  "status": "SCHEDULED",
  "vehicleType": "MOTORCYCLE",
  "difficulty": "EASY",
  "visibility": "PUBLIC",
  "joinPolicy": "OPEN",
  "startsAt": "2026-10-18T15:00:00Z",
  "timeZone": "Asia/Kolkata",
  "startName": "Ocean Beach",
  "endName": "Pacifica",
  "distanceMeters": 64000,
  "durationMinutes": 135,
  "coverImage": { "mediaKey": "rides/.../images/...jpg", "url": "http://...", "width": 1600, "height": 900 },
  "organizer": { "userId": "...", "displayName": "Jordan" },
  "participantCount": 11,
  "maxParticipants": 23,
  "spotsLeft": 12,
  "ridersPreview": [ { "userId": "...", "displayName": "Jordan" }, { "userId": "...", "displayName": "Meera K" }, { "userId": "...", "displayName": "Arjun S" } ],
  "isBookmarked": true,
  "myParticipationStatus": null,
  "distanceKm": null,
  "startedAt": null,
  "conversationId": null
}
```

| Field | Notes |
|---|---|
| `startName` / `endName` | names of the `START` / `END` waypoints (nullable) → "Ocean Beach → Pacifica" |
| `distanceMeters` | route distance (nullable) |
| `durationMinutes` | organizer's estimate, else the route's driving time (nullable) |
| `coverImage` | first image, or `null` |
| `spotsLeft` | `null` = unlimited; `0` = full |
| `ridersPreview` | first 3 `JOINED` riders → "Jordan + 10 riders" = first name + (`participantCount` − 1) |
| `difficulty` | the app shows it as a pace: `EASY` Chill, `MODERATE` Steady, `HARD` Fast |
| `isBookmarked`, `myParticipationStatus` | viewer-specific; `false` / `null` for guests |
| `distanceKm` | only in `near` searches |
| `startedAt` | when the organizer started the ride (`ONGOING` / `COMPLETED`), else `null` → "Started 40 min ago" |
| `conversationId` | the crew chat, only when the caller has `JOINED` the ride or organizes it (the Rides tab's "Crew chat" button) |

### 6.2 Discover / search — `GET /api/v1/rides` 🌐 public

| Query | Meaning |
|---|---|
| `near=lat,lng` & `radiusKm` | rides starting within the radius (default 25 km, max 200; a bounding box, so corners are slightly wider) |
| `from`, `to` | `startsAt` range (ISO-8601). For `SCHEDULED` discovery `from` defaults to **now**, so rides whose start already passed are hidden |
| `vehicleType` | `BICYCLE` / `MOTORCYCLE` |
| `status` | default `SCHEDULED` |
| `conversationId` | all rides linked to that chat, any visibility and status (needs login and membership) |
| `organizerId` | only that rider's rides (public profile: "Upcoming rides by …") |
| `q` | search text (max 100 chars). Every word (up to 5) must appear, case-insensitive, in the title, the description or any waypoint name (start / stops / end) |
| `minKm`, `maxKm` | route distance range in km (inclusive) |
| `minDurationMin`, `maxDurationMin` | duration range in minutes (organizer's estimate, else the route's driving time) |
| `difficulty` | `EASY` / `MODERATE` / `HARD`; repeat for several (`difficulty=EASY&difficulty=MODERATE`) |
| `hasSpots=true` | only rides with no rider cap or a free spot |
| `cursor`, `limit` | paging (default 20, max 50) |

Without `conversationId` only `PUBLIC` rides are returned. Sorted by `startsAt`, soonest first. The app's **Explore routes** screen uses this endpoint. A negative range or `min > max` is `400 INVALID_SEARCH`. **200 OK** → `{ items: [ride summary], nextCursor }`. **Errors:** `400 INVALID_SEARCH`, `401 LOGIN_REQUIRED` (`conversationId` without a token), `404 CONVERSATION_NOT_FOUND`

### 6.2a Count — `GET /api/v1/rides/count` 🌐 public

Same filters as 6.2 except `conversationId`, `cursor` and `limit`. **200 OK** → `{ "count": 12, "capped": false }`. The count stops at 999 (`capped: true` means "999+"). Used for the "Show N rides" button.

### 6.3 My rides — `GET /api/v1/rides/mine?role=RIDER&when=UPCOMING`

`role`: `ORGANIZER` (rides you created), `RIDER` (rides you joined or asked to join; default) or `ALL` (both, merged in one order — "My rides → All"). `when`: `UPCOMING` (`SCHEDULED`/`ONGOING`, soonest first; default), `PAST` (`COMPLETED`/`CANCELLED`, latest first), `ACTIVE` (`ONGOING` only — the Rides tab's "Active now") or `NOT_STARTED` (`SCHEDULED` only — "Your upcoming rides"). **200 OK** → `{ items: [ride summary], nextCursor }`.

### 6.4 Get — `GET /api/v1/rides/{rideId}` 🌐 public

**200 OK** → ride object. **Errors:** `404 RIDE_NOT_FOUND`

### 6.5 Update — `PATCH /api/v1/rides/{rideId}` (organizer, `SCHEDULED`)

Any subset of `title`, `description`, `vehicleType`, `difficulty`, `visibility`, `joinPolicy`, `startsAt`, `timeZone`, `estimatedDurationMinutes`, `maxParticipants`. An empty `description` clears it. `maxParticipants: 0` removes the limit; otherwise it can't go below `participantCount`.
**200 OK** → ride object. **Errors:** `400 INVALID_RIDE`, `403 NOT_RIDE_ORGANIZER`, `409 RIDE_INVALID_STATE`

### 6.6 Replace route — `PUT /api/v1/rides/{rideId}/route` (organizer, `SCHEDULED`)

Body: the `route` object from 6.1. **200 OK** → ride object. **Errors:** `400 INVALID_ROUTE`

### 6.7 Lifecycle (organizer)

| Endpoint | Effect |
|---|---|
| `POST /api/v1/rides/{rideId}/start` | `SCHEDULED` → `ONGOING`, sets `startedAt` |
| `POST /api/v1/rides/{rideId}/complete` | `ONGOING` → `COMPLETED`, sets `completedAt` |
| `DELETE /api/v1/rides/{rideId}` | `SCHEDULED` → `CANCELLED`, sets `cancelledAt` |

**200 OK** → ride object. **Errors:** `403 NOT_RIDE_ORGANIZER`, `409 RIDE_INVALID_STATE`, `409 RIDE_START_TOO_EARLY`

### 6.8 Images (organizer, `SCHEDULED`; max 10)

| Endpoint | Body | Result |
|---|---|---|
| `POST /api/v1/rides/{rideId}/images/upload-url` | `{ contentType, sizeBytes }` | upload ticket |
| `POST /api/v1/rides/{rideId}/images` | `{ "mediaKey": "...", "width": 1600, "height": 900 }` | ride object (adding the same key twice is a no-op) |
| `PUT /api/v1/rides/{rideId}/images/order` | `{ "imageIds": [...] }` (every image once; first = cover) | ride object |
| `DELETE /api/v1/rides/{rideId}/images/{imageId}` | — | ride object |

**Errors:** media errors, `400 INVALID_IMAGE_ORDER`, `404 RIDE_IMAGE_NOT_FOUND`, `409 RIDE_IMAGE_LIMIT_REACHED`

### 6.9 Joining and riders

| Endpoint | Who | Result |
|---|---|---|
| `POST /api/v1/rides/{rideId}/join` | anyone | `OPEN` → `JOINED`; `APPROVAL_REQUIRED` → `PENDING`. Idempotent. **200** ride object |
| `POST /api/v1/rides/{rideId}/leave` | rider | → `LEFT` (also cancels a pending request). **200** ride object |
| `GET /api/v1/rides/{rideId}/participants?status=JOINED&cursor=&limit=` | anyone for `JOINED` (default); organizer for other statuses | `{ items: [{ userId, displayName, role, status, requestedAt, joinedAt }], nextCursor }` |
| `POST /api/v1/rides/{rideId}/participants/{userId}/approve` | organizer | `PENDING` → `JOINED`. **200** participant |
| `POST /api/v1/rides/{rideId}/participants/{userId}/reject` | organizer | `PENDING` → `REJECTED` (they may ask again). **200** participant |
| `DELETE /api/v1/rides/{rideId}/participants/{userId}` | organizer | → `REMOVED` (can't re-join). **204** |

- Seats are enforced atomically. If two riders race for the last seat, one gets `409 RIDE_FULL`, or `409 CONCURRENT_MODIFICATION` (retry the request).
- **Chat sync:** when the ride has a chat, joining riders become chat members. Leaving or being removed takes them out of the chat only if all of these hold:
  - a ride added them to it;
  - they aren't riding another ride of the same chat;
  - they aren't the chat's owner/admin.

**Errors:** `403 RIDE_PARTICIPANT_REMOVED`, `404 PARTICIPANT_NOT_FOUND`, `409 PARTICIPANT_NOT_PENDING`, `409 ORGANIZER_CANNOT_LEAVE`, `409 RIDE_FULL`, `409 RIDE_INVALID_STATE`

### 6.10 Chat link — `PUT` / `DELETE /api/v1/rides/{rideId}/conversation` (organizer)

- `PUT` with `{ "mode": "CREATE" }` or `{ "mode": "ATTACH", "conversationId": "..." }` (same rules as 6.1) replaces any current link, adds all `JOINED` riders to the chat and posts `RIDE_LINKED`.
- `DELETE` unlinks: the chat and its members stay, except riders the ride had added (same rule as above).

**200 OK** → ride object.

### 6.11 Bookmarks (saved rides)

| Endpoint | Result |
|---|---|
| `PUT /api/v1/rides/{rideId}/bookmark` | **204**. Saves the ride; saving twice is a no-op |
| `DELETE /api/v1/rides/{rideId}/bookmark` | **204**. Removes it; removing a missing bookmark is a no-op |
| `GET /api/v1/rides/bookmarked?cursor=&limit=` | `{ items: [ride summary], nextCursor }`, most recently saved first |

Login required (guests get `401 UNAUTHORIZED`; the app should open login). Any ride can be saved, whatever its status. `isBookmarked` on ride objects and summaries reflects it.
**Errors:** `404 RIDE_NOT_FOUND`

### 6.12 Co-riders — `GET /api/v1/rides/co-riders?conversationId=&limit=`

Riders you were `JOINED` with on a ride that wasn't cancelled — suggestions for "Add members". One entry per rider, most recent shared ride first.

- `conversationId` (optional): you must be an active member (else `404 CONVERSATION_NOT_FOUND`); its active members are left out.
- `limit`: default 20, max 50.

**200 OK**

```json
[
  {
    "userId": "…",
    "displayName": "Rohan Iyer",
    "ride": { "id": "…", "title": "Hosur breakfast loop", "startsAt": "2026-11-02T00:30:00Z", "status": "COMPLETED" }
  }
]
```

Show "Rode *title* with you" for `COMPLETED` rides and "Going on *title*" otherwise.

### 6.13 Stats — `GET /api/v1/rides/stats?userId=`

Profile numbers. Without `userId` you get your own. Only `COMPLETED` rides count, where the rider was `JOINED` (as rider or organizer).

```json
{
  "userId": "…",
  "completedRides": 24,
  "distanceMeters": 1482000,
  "crewCount": 31,
  "upcomingCount": 2,
  "savedCount": 5,
  "topCoRider": { "userId": "…", "displayName": "Meera Kapoor", "ridesTogether": 4 }
}
```

- `distanceMeters`: sum of those rides' planned route distance.
- `crewCount`: **different** riders who were `JOINED` on at least one of those completed rides with you. Requested, left or removed riders don't count; riding with someone again doesn't count twice.
- Your own stats add `upcomingCount` (joined/requested upcoming rides), `savedCount` and `topCoRider` (null when none).
- Someone else's stats add `ridesTogether` (completed rides you both rode) and omit the own-only fields.

---

## 6a. In-app notifications

Base path `/api/v1/notifications`. 🔒 Login required. The feed behind the bell; text comes from server templates, rendered in the `Accept-Language` language when available (else English).

### Notification object

```json
{
  "id": "0193…",
  "type": "GENERIC",
  "templateKey": "generic.welcome",
  "title": "Welcome to The Riders",
  "body": "Set up your profile and add your bike so your crew knows what you ride.",
  "actionLabel": "Set up profile",
  "icon": "BELL",
  "deepLink": "theriders://profile/edit",
  "actor": null,
  "createdAt": "2026-11-20T10:00:00Z",
  "read": false
}
```

- `type`: `GENERIC` for now; treat unknown values like `GENERIC`.
- `actionLabel`, `deepLink`, `actor` (`{ userId, displayName }`) may be null. Without a `deepLink`, tapping only marks it read.
- Deep links: `theriders://profile/edit`, `theriders://garage`, `theriders://ride/{rideId}`, `theriders://chat/{conversationId}`, `theriders://notifications`. Ignore unknown ones.

### Badges: `showBadgeOn`

`["BELL", "HOME", "EXPLORE", "RIDES", "CHAT", "PROFILE"]` subset. Show a **dot** (never a number) on each place listed. `BELL` is present whenever something is unread. A tab's dot goes away when the rider opens that tab (call *clear badge*); the bell's only when everything is read.

### Endpoints

| Endpoint | Result |
|---|---|
| `GET /notifications?cursor=&limit=` | `{ items: [notification], nextCursor, unreadCount, showBadgeOn }`, newest first (limit default 20, max 50). Expired notifications (after ~90 days) are gone |
| `GET /notifications/summary` | `{ unreadCount, showBadgeOn }`. Cheap: poll it (app start, every minute in the foreground, on `notification.sync`) |
| `POST /notifications/{id}/read` | **204**. Idempotent; ids that aren't yours are ignored |
| `POST /notifications/read-all` | **204** |
| `POST /notifications/badges/{target}/clear` | **204**. `target` is `HOME`, `EXPLORE`, `RIDES`, `CHAT` or `PROFILE` |

**Errors:** `400 INVALID_CURSOR`, `400 INVALID_BADGE_TARGET` (unknown target or `BELL`), `401 UNAUTHORIZED`

A new rider gets `generic.welcome` right after registering.

---

## 6b. App feedback

The app's **Feedback** screen: rate the app, report a bug, share a suggestion, contact the developer. Stored by the `ratings-and-review` module in `app_feedback`. Everything except `/config` needs a login.

| Endpoint | Notes |
|---|---|
| `GET /api/v1/feedback/config` 🌐 public | **200** `{ "developerLinkedinUrl": "https://www.linkedin.com/in/…" }`; `null` = hide "Contact the developer". Set by `THERIDERS_FEEDBACK_DEVELOPER_LINKEDIN_URL` (`env/feedback.env`, optional) |
| `GET /api/v1/feedback/rating` | **200** the caller's rating `{ "stars": 4, "comment": "…", "updatedAt": "…" }`, or all `null` before the first rating |
| `PUT /api/v1/feedback/rating` | Body `{ "stars": 1–5, "comment"?: "≤ 1000 chars", "appVersion"?, "osVersion"?, "deviceModel"? }`. Creates or updates the caller's single rating. **200** same shape as GET |
| `POST /api/v1/feedback/reports` | Body `{ "type": "BUG" \| "SUGGESTION", "message": "10–2000 chars", "appVersion"?, "osVersion"?, "deviceModel"? }`. **201** `{ "id", "type", "createdAt" }`. At most 10 reports per rider per 24 h |

Device fields are optional (≤ 40 / 40 / 80 chars) and only help reproduce bugs. Feedback text is never logged. Deleting the account deletes the rider's feedback.

**Errors:** `400 VALIDATION_FAILED` / `400 INVALID_FEEDBACK` (stars out of range, message too short or long, `type` = `RATING`), `401 UNAUTHORIZED`, `429 FEEDBACK_LIMIT`

---

## 7. Errors

All errors use [RFC 9457 Problem Details](https://www.rfc-editor.org/rfc/rfc9457) (`application/problem+json`) with an extra machine-readable `code` field. **Branch on `code`**; `detail` is human-readable and may change.

```json
{
  "type": "about:blank",
  "title": "Unauthorized",
  "status": 401,
  "detail": "The verification code is incorrect.",
  "instance": "/api/v1/auth/otp/verify",
  "code": "OTP_INVALID"
}
```

Validation errors also include an `errors` array:

```json
{
  "type": "about:blank",
  "title": "Bad Request",
  "status": 400,
  "detail": "One or more fields are invalid.",
  "code": "VALIDATION_FAILED",
  "errors": [
    { "field": "identifier", "message": "must not be blank" }
  ]
}
```

### Error code reference

| HTTP | Code | Meaning |
|---|---|---|
| 400 | `VALIDATION_FAILED` | Request fields missing or invalid (see `errors`) |
| 400 | — (no `code`) | Malformed JSON body or wrong parameter type |
| 400 | `INVALID_IDENTIFIER_TYPE` | `identifierType` isn't `email` or `phone` |
| 400 | `INVALID_IDENTIFIER` | Email or phone number isn't valid |
| 400 | `PASSWORD_LOGIN_REQUIRED` | Account uses a password; OTP not allowed |
| 400 | `OTP_LOGIN_REQUIRED` | Account has no password; use OTP |
| 400 | `OTP_NOT_REQUESTED` | Resend called before any code was requested |
| 400 | `GOOGLE_EMAIL_NOT_VERIFIED` | Google account has no verified email (new sign-up) |
| 400 | `WEAK_PASSWORD` | New password violates the policy |
| 400 | `INVALID_USERNAME` | Username format or reserved word |
| 409 | `USERNAME_TAKEN` | Another rider has that username |
| 404 | `VEHICLE_NOT_FOUND` | Bike isn't in your garage |
| 409 | `GARAGE_FULL` | Already 10 bikes |
| 400 | `INVALID_BADGE_TARGET` | Badge target isn't HOME, EXPLORE, RIDES, CHAT or PROFILE |
| 400 | `INVALID_CURRENT_PASSWORD` | Current password missing or wrong |
| 400 | `INVALID_PROFILE_FIELD` | Profile field too short or too long |
| 400 | `INVALID_CURSOR` | Pagination cursor is malformed |
| 400 | `UNSUPPORTED_MEDIA_TYPE` | Upload type isn't JPEG, PNG or WebP |
| 400 | `MEDIA_TOO_LARGE` | Upload is larger than 10 MB |
| 400 | `INVALID_MEDIA_KEY` | Media key doesn't belong to this resource |
| 400 | `MEDIA_NOT_FOUND` | Nothing was uploaded under the media key |
| 400 | `INVALID_MEMBERS` | Some user ids don't exist or are deactivated |
| 400 | `INVALID_MEMBER_OPERATION` | E.g. changing your own role or removing yourself |
| 400 | `INVALID_PAGINATION` | Both `before` and `after` given |
| 400 | `MESSAGE_TYPE_NOT_ALLOWED` | Clients can't send `SYSTEM` messages |
| 400 | `INVALID_MESSAGE_CONTENT` | Text missing where required |
| 400 | `INVALID_MESSAGE_METADATA` | Metadata doesn't fit the message type |
| 400 | `INVALID_RIDE_REFERENCE` | Shared ride doesn't exist or isn't visible |
| 400 | `INVALID_REPLY_TARGET` | Replied-to message isn't in this conversation |
| 400 | `INVALID_RIDE` | Ride field invalid (past `startsAt`, unknown `timeZone`, bad `maxParticipants`) |
| 400 | `INVALID_ROUTE` | Waypoint order/count, coordinates or polyline invalid |
| 400 | `INVALID_IMAGE_ORDER` | `imageIds` isn't a permutation of the ride's images |
| 400 | `INVALID_CONVERSATION_LINK` | `mode`/`conversationId` combination invalid |
| 400 | `INVALID_SEARCH` | Bad `near`/`radiusKm` |
| 401 | `LOGIN_REQUIRED` | Public endpoint used in a way that needs a logged-in user (e.g. `GET /rides?conversationId=` as a guest) |
| 401 | `UNAUTHORIZED` | Missing, invalid or expired access token (response also has `WWW-Authenticate: Bearer`) |
| 401 | `INVALID_STEP1_TOKEN` | Step 1 token invalid or expired; restart login |
| 401 | `INVALID_CREDENTIALS` | Login failed (generic) |
| 401 | `AUTHENTICATION_FAILED` | Login failed: account unavailable or deactivated (generic) |
| 401 | `OTP_INVALID` | Wrong verification code |
| 401 | `OTP_EXPIRED` | Verification code expired |
| 401 | `OTP_NOT_FOUND` | No active verification code |
| 401 | `INVALID_GOOGLE_TOKEN` | Google ID token rejected |
| 403 | `FORBIDDEN` | Authenticated but not allowed |
| 403 | `NOT_CONVERSATION_ADMIN` | Needs conversation owner/admin |
| 403 | `NOT_CONVERSATION_OWNER` | Needs conversation owner |
| 403 | `MESSAGE_NOT_EDITABLE` | Not your message, deleted, or SYSTEM |
| 403 | `MESSAGE_DELETE_FORBIDDEN` | Not your message and you're not owner/admin |
| 403 | `NOT_RIDE_ORGANIZER` | Needs the ride's organizer |
| 403 | `RIDE_PARTICIPANT_REMOVED` | You were removed from this ride and can't re-join |
| 404 | `LOGIN_FLOW_DISABLED` | `/identify/send-otp` called while the server runs variant 1 (`TWO_STEP`) |
| 404 | `USER_NOT_FOUND` | User doesn't exist or is deactivated |
| 404 | `CONVERSATION_NOT_FOUND` | Conversation doesn't exist or you aren't a member |
| 404 | `MEMBER_NOT_FOUND` | User isn't an active member |
| 404 | `MESSAGE_NOT_FOUND` | Message isn't in this conversation |
| 404 | `RIDE_NOT_FOUND` | Ride doesn't exist |
| 404 | `RIDE_IMAGE_NOT_FOUND` | Image isn't part of this ride |
| 404 | `PARTICIPANT_NOT_FOUND` | User hasn't joined/requested this ride |
| 409 | `USER_ALREADY_EXISTS` | Identifier already registered |
| 409 | `CONCURRENT_MODIFICATION` | Someone changed the same resource at the same time; reload and retry |
| 409 | `CONVERSATION_ARCHIVED` | Conversation is read-only |
| 409 | `MEMBER_LIMIT_REACHED` | Conversation has 500 members |
| 409 | `PIN_LIMIT_REACHED` | 10 messages already pinned |
| 409 | `RIDE_INVALID_STATE` | Not allowed in the ride's current status |
| 409 | `RIDE_START_TOO_EARLY` | More than 60 minutes before `startsAt` |
| 409 | `RIDE_FULL` | No seats left |
| 409 | `RIDE_IMAGE_LIMIT_REACHED` | Ride already has 10 images |
| 409 | `ORGANIZER_CANNOT_LEAVE` | Organizer must cancel/complete instead |
| 409 | `PARTICIPANT_NOT_PENDING` | No pending request to approve/reject |
| 409 | `CONFLICT` | Request conflicts with existing data |
| 429 | `OTP_RESEND_COOLDOWN` | Wait before resending (see the `Retry-After` header) |
| 429 | `OTP_SEND_LIMIT` | Too many codes for this login attempt; restart |
| 429 | `OTP_ATTEMPTS_EXCEEDED` | Too many wrong codes; request a new one |
| 500 | `INTERNAL_ERROR` | Unexpected server error |
| 503 | `OTP_DELIVERY_FAILED` | SMS or email could not be sent |
| 503 | `GOOGLE_SIGN_IN_UNAVAILABLE` | Google sign-in not configured or temporarily unavailable |
| 503 | `MEDIA_STORAGE_UNAVAILABLE` | Image storage unreachable |
| 503 | `RIDE_REFERENCES_UNAVAILABLE` | Rides can't be shared right now |

---

## 8. Client integration notes

- **Keep the Step 1 token in memory only**, for the current login screen. When it expires (`INVALID_STEP1_TOKEN`), go back to the identifier screen.
- **Store the access token securely**, e.g. in EncryptedSharedPreferences or DataStore with Android Keystore. Never log it.
- **Resend timer:** start the countdown from `resendAvailableInSeconds`. On `429 OTP_RESEND_COOLDOWN`, use `Retry-After`.
- **After login:** if `user.profileComplete` is `false`, show profile setup, then `PATCH /api/v1/users/me`.
- **Google:** request the ID token with the backend's **Web client ID**. The server only accepts tokens whose audience is in `THERIDERS_GOOGLE_CLIENT_IDS`.
- **Session expiry:** any `401 UNAUTHORIZED` on a protected endpoint means the access token is missing or expired. Clear it and send the user to login.
- **Images:** cache by `mediaKey`; presigned URLs expire after about an hour. On the emulator the server must sign URLs for `http://10.0.2.2:9000` (`THERIDERS_MEDIA_S3_PUBLIC_ENDPOINT`).
- **Chat:** generate `clientMessageId` once per message and reuse it on retries. Keep one STOMP connection (5.13) while the app is in the foreground; after each reconnect catch up with `…/messages?after=<newest id>`. `POST …/read` with the newest id you displayed.
- **Push:** register the FCM token with `PUT /api/v1/users/me/devices` after login and on refresh; delete it on logout.
- **Ride cards:** for `RIDE` and `SYSTEM` messages render from `message.ride`; show "Ride unavailable" when it's `null`.
- **Home feed / guests:** `GET /api/v1/rides` works without a token, so guests can browse "Upcoming rides". Send the access token only when logged in (an expired token gets `401`). Bookmarking, joining and chat need login.
- **Unknown error codes:** fall back to showing `detail`, or a generic message.

- **A/B login flow:** when the server runs variant 2 (`BOTH`), the app can bucket users between `/identify` + `/otp/request` (A) and `/identify/send-otp` (B). If `/identify/send-otp` returns `404 LOGIN_FLOW_DISABLED`, fall back to `/identify` + `/otp/request`.

### Quick test with curl

```bash
# 1. Identify
curl -s -X POST localhost:8081/api/v1/auth/identify \
  -H 'Content-Type: application/json' \
  -d '{"identifierType":"email","identifier":"rider@example.com"}'

# 2a. Password login
curl -s -X POST localhost:8081/api/v1/auth/verify/password \
  -H 'Content-Type: application/json' \
  -d '{"step1Token":"<step1Token>","password":"<password>"}'

# 2b. OTP: email codes arrive in Mailpit locally (http://localhost:8025); SMS isn't integrated yet (503)
curl -s -X POST localhost:8081/api/v1/auth/otp/request \
  -H 'Content-Type: application/json' -d '{"step1Token":"<step1Token>"}'
curl -s -X POST localhost:8081/api/v1/auth/otp/verify \
  -H 'Content-Type: application/json' -d '{"step1Token":"<step1Token>","otp":"123456"}'

# 3. Call a protected endpoint
curl -s localhost:8081/api/v1/users/me -H 'Authorization: Bearer <accessToken>'
```

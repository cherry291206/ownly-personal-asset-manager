# OWNLY System Architecture

## 1. High-Level Topology

OWNLY enforces a strict three-tier boundary:
1. **Android Client (`android/`)**: Never holds database URIs, MongoDB drivers, JWT signing keys, or file encryption keys. Communicates exclusively with the authenticated Spring Boot REST API over HTTPS (with debug-only loopback allowance for `10.0.2.2` / `127.0.0.1` emulator testing).
2. **Backend API (`backend/`)**: Stateless Spring Boot 4.2.0 service running on Java 25 virtual threads. Authenticates requests via HMAC-SHA256 JWTs, enforces per-user ownership on every query, validates file magic bytes (`%PDF-`, JPEG, PNG, WEBP), and encrypts/decrypts binary payloads and sensitive fields using an environment-supplied 256-bit AES-GCM key (`OWNLY_ENCRYPTION_KEY`).
3. **Database & Blob Store**: MongoDB (Atlas M0 or MongoDB 8.2+) storing 14 collections plus GridFS (`fs.files` / `fs.chunks`) for encrypted documents.

## 2. Android Client Architecture (MVVM + Offline-First)

- **DI Container (`AppContainer`)**: Explicit constructor-wired dependencies in `OwnlyApplication`.
- **Secure Storage (`SecureTokenStore`)**: Uses `AndroidKeyStore` AES-256-GCM key to encrypt access tokens, refresh tokens, and user session JSON inside Preferences DataStore. Re-authentication tokens live in volatile memory only with a 5-minute TTL.
- **Networking (`NetworkModule`)**: Retrofit + OkHttp with `DynamicBaseUrlInterceptor`, `AuthInterceptor`, and synchronized `TokenAuthenticator` that automatically rotates expired JWTs via `/api/v1/auth/refresh`.
- **Local Cache & Sync Queue (`OwnlyDatabase`)**: Room caches assets, asset documents, personal documents, reminders, and dashboard summaries per `userId`. Offline asset creations and interrupted PDF uploads are staged locally with a unique `idempotencyKey` in `pending_sync_actions` and flushed by `SyncWorker` once connectivity returns.
- **UI Layer**: Jetpack Compose + Material 3 custom palette (`RoyalNavy`, `DeepBlue`, `AntiqueGold`, `Ivory`, `MutedEmerald`), responsive `NavigationBar` / `NavigationRail`, Canvas analytics charts, and native `PdfRenderer` document viewer.

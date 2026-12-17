# Security, Privacy & Keystore Backup Guide

## 1. Security Controls Implemented

- **Credential Isolation:** Android APK contains zero MongoDB connection strings, backend secrets, or encryption keys.
- **Password Hashing:** `BCryptPasswordEncoder(12)` on the Spring Boot backend; brute-force lockout after 5 failed login attempts (15-min lock) + IP/endpoint sliding-window rate limiting (`429 Too Many Requests`).
- **Session & Token Handling:**
  - Short-lived JWT access tokens (15 min) + opaque rotating refresh tokens stored as SHA-256 hashes in `refresh_tokens`.
  - On Android, tokens are encrypted using a hardware/OS-backed `AndroidKeyStore` AES-256-GCM key before storage in DataStore.
  - `android:allowBackup="false"` and `data_extraction_rules.xml` prevent Android cloud/ADB backups of local tokens and Room cache.
- **Strict Per-User Isolation (IDOR Protection):** Every repository query and GridFS retrieval filters strictly by `userId` extracted from the verified server-side JWT principal—never from client-supplied IDs.
- **Encryption at Rest:** PDFs, asset images, and personal identity numbers are encrypted with **AES-256-GCM** using `OWNLY_ENCRYPTION_KEY` (kept outside MongoDB and outside the APK) with a fresh 12-byte random IV per item.
- **Sensitive Identity Vault Protections:**
  - Document numbers (Aadhaar, PAN, Driving Licence, Passport, etc.) are masked by default (`XXXX-XXXX-2222`), never logged, and never included in analytics.
  - Password re-authentication (`POST /api/v1/auth/reauthenticate` -> 5-minute `X-Reauth-Token`) is mandatory to reveal unmasked numbers, download personal vault PDFs/images, or permanently delete the account.
  - OWNLY clearly informs users that uploaded documents are private user copies and are **not** government-verified.

## 2. Backup & Keystore Recovery

- **Release Signing Keystore (`.jks`)**: Always store your `.jks` keystore and passwords in an encrypted password manager / offline encrypted backup outside Git. Losing the keystore prevents publishing updates under the same Android signing identity.
- **Encryption Key (`OWNLY_ENCRYPTION_KEY`)**: Back up `OWNLY_ENCRYPTION_KEY` securely in a vault/secret manager. Rotating or losing this key without migrating existing GridFS blobs will make previously encrypted documents unreadable.
- **MongoDB Atlas Backups**: Atlas M0 does not include automated continuous cloud backups; periodically run `mongodump --uri="$MONGODB_URI"` into an encrypted offline archive if storing critical records.

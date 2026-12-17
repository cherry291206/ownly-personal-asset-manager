# Testing Guide

## 1. Backend Integration Tests (Real MongoDB)

Requires a running MongoDB instance on `127.0.0.1:27017` (uses isolated `ownly_test` database).

```bash
cd backend
mvn test
```

### Covered Scenarios
- `AuthAndIsolationIntegrationTest`:
  - User registration, email & username login, invalid credentials, unauthenticated rejection (`401`).
  - Refresh token rotation and replay rejection.
  - Forgot password + 6-digit code reset + login with new password.
  - Re-authentication requirement (`403` without `X-Reauth-Token`) and full account deletion cleanup.
  - **User A vs User B Isolation**: User B cannot list, view, edit, or delete User A's assets.
- `AssetAndValuationIntegrationTest`:
  - Asset CRUD, multiple valuations (`USER_ESTIMATE` vs `EXTERNAL_APPRAISAL`), ownership transfer/sale status preservation (`SOLD` while keeping history), deletion.
- `DocumentVaultIntegrationTest`:
  - Invalid/malicious non-PDF file rejection (`%PDF-` signature validation).
  - Encrypted GridFS storage verification (asserts stored GridFS bytes do not contain plaintext `%PDF-`).
  - Decrypted PDF retrieval matching original bytes, deletion, and User A vs User B document isolation.
  - Personal Vault ID masking (`XXXX-XXXX-2222`), `X-Reauth-Token` enforcement for reveal & PDF download, and cross-user isolation even when User B uses User B's valid re-auth token.
- `LifecycleModulesIntegrationTest`:
  - Warranties (`EXPIRING` status), Insurance policies + claims, Maintenance spend, Recurring reminders + notification sync, Dashboard real-database calculations, Global Search.

## 2. Android Unit & Instrumentation Tests

```bash
cd android
./gradlew testDebugUnitTest
./gradlew connectedDebugAndroidTest   # requires running emulator or USB device
```

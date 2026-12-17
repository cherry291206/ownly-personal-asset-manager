# OWNLY MongoDB Database Design

## Collections (14 Collections + GridFS)

| Collection | Purpose | Key Indexes |
|---|---|---|
| `users` | Account credentials (`BCrypt(12)`), lockout state, reset code hash | `username` (unique), `email` (unique) |
| `user_profiles` | Currency, theme, notification lead days, preferences | `userId` (unique) |
| `refresh_tokens` | Hashed opaque refresh tokens with TTL auto-expiry | `tokenHash` (unique), `userId`, `expiresAt` (TTL) |
| `assets` | 15 asset categories, values, serial/reg numbers, status | `{userId, category}`, `{userId, name}`, `{userId, status}` |
| `asset_documents` | Metadata for encrypted asset PDFs in GridFS | `{userId, assetId}`, `{userId, category}`, `{userId, expiryDate}`, `{userId, uploadDate}` |
| `personal_documents` | Independent identity vault with masked + AES-GCM numbers & upload history | `{userId, category}`, `{userId, expiryDate}`, `{userId, createdAt}` |
| `warranties` | Asset warranty coverage and expiration tracking | `{userId, expirationDate}`, `assetId` |
| `insurance_policies` | Asset policies, embedded `premiumHistory` & `claims` | `{userId, expiryDate}`, `assetId` |
| `maintenance_records` | Service history, spend, and next scheduled service | `{userId, assetId, serviceDate}` |
| `valuation_history` | Time-series asset valuations (`PURCHASE_BASELINE`, `USER_ESTIMATE`, `EXTERNAL_APPRAISAL`) | `{userId, assetId, valuationDate}` |
| `ownership_history` | Immutable event log (`PURCHASE`, `GIFT`, `SALE`, `TRANSFER`, `INHERITANCE`, `DISPOSAL`) | `{userId, assetId, eventDate}` |
| `reminders` | Custom and auto-generated reminders with snooze/recurrence | `{userId, dueDate}` |
| `notifications` | Synced reminder notification history | `{userId, createdAt}` |
| `activity_logs` | Audit trail for registrations, logins, uploads, reveals, deletions | `{userId, createdAt}` |
| `fs.files` / `fs.chunks` | MongoDB GridFS storing `AES-256-GCM` ciphertext blobs | `metadata.userId` |

## Free-Tier Storage Considerations (MongoDB Atlas M0)

- Atlas M0 provides **512 MB** total uncompressed BSON + index size (not unlimited).
- GridFS chunks consume this quota, so OWNLY caps individual uploads at **15 MB** and supports permanent deletion of documents & associated GridFS blobs.

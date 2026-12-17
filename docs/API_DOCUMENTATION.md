# OWNLY REST API Documentation

Base Path: `/api/v1`  
Interactive Swagger UI (when backend is running): `/swagger-ui.html` | OpenAPI JSON: `/v3/api-docs`

All endpoints except `/auth/register`, `/auth/login`, `/auth/refresh`, `/auth/forgot-password`, `/auth/reset-password`, `/actuator/health`, and Swagger endpoints require `Authorization: Bearer <accessToken>`.

## Authentication & Account (`/auth`, `/account`)
- `POST /auth/register` — Create isolated user account & profile (requires `acceptedTerms=true`).
- `POST /auth/login` — Login via email or username; rate-limited with temporary lockout after 5 failures.
- `POST /auth/refresh` — Rotate refresh token and obtain fresh access + refresh tokens.
- `POST /auth/logout` — Revoke current refresh token (or all active tokens for user).
- `POST /auth/forgot-password` / `POST /auth/reset-password` — 6-digit hashed verification code flow (15-min expiry).
- `POST /auth/change-password` — Verify current password, update hash, revoke active refresh tokens.
- `POST /auth/reauthenticate` — Verify password and issue 5-minute `X-Reauth-Token` for high-risk actions.
- `GET / PUT /account/profile` — Manage profile and preferences (`currency`, `preferredTheme`, `notificationLeadDays`).
- `GET /account/activity` — Paginated security & activity audit logs.
- `DELETE /account` *(requires `X-Reauth-Token`)* — Permanently deletes user, all 13 collections' records, and GridFS blobs.

## Assets, Valuations & Ownership (`/assets`)
- `GET /assets?search=&category=&sortBy=&sortDir=`
- `POST /assets`
- `GET /assets/{assetId}` — Full bundle (asset, documents, warranties, insurance, maintenance, valuations, ownership).
- `PUT /assets/{assetId}` / `DELETE /assets/{assetId}`
- `POST /assets/{assetId}/valuations` / `GET /assets/{assetId}/valuations`
- `POST /assets/{assetId}/ownership-events` — Records `PURCHASE`, `GIFT`, `SALE`, `TRANSFER`, `INHERITANCE`, `DISPOSAL` and updates asset status without deleting history.
- `POST /assets/{assetId}/photos` (multipart) / `GET /assets/{assetId}/photos/{fileId}`

## Asset Documents (`/asset-documents`)
- `GET /asset-documents?assetId=&category=&search=&expiryStatus=`
- `POST /asset-documents` (multipart `file` + metadata; validates `%PDF-` magic header & max 15 MB)
- `PUT /asset-documents/{documentId}` (replace file and/or metadata)
- `GET /asset-documents/{documentId}/download` (decrypts GridFS payload for owner)
- `DELETE /asset-documents/{documentId}`

## Personal Document Vault (`/personal-documents`)
- `GET /personal-documents?category=&search=&expiryStatus=` (returns masked ID numbers)
- `POST /personal-documents` (multipart `pdfFile` / `imageFile` + encrypted `documentNumber`)
- `PUT /personal-documents/{documentId}` (replace/update + appends upload history)
- `GET /personal-documents/{documentId}/download-pdf` *(requires `X-Reauth-Token`)*
- `GET /personal-documents/{documentId}/download-image` *(requires `X-Reauth-Token`)*
- `GET /personal-documents/{documentId}/reveal-number` *(requires `X-Reauth-Token`)*
- `DELETE /personal-documents/{documentId}`

## Lifecycle, Reminders, Dashboard & Search
- Warranties: `GET/POST /warranties`, `PUT/DELETE /warranties/{id}`
- Insurance: `GET/POST /insurance`, `POST /insurance/{id}/premiums`, `POST /insurance/{id}/claims`, `PUT/DELETE /insurance/{id}`
- Maintenance: `GET/POST /maintenance`, `PUT/DELETE /maintenance/{id}`
- Reminders & Notifications: `GET/POST /reminders`, `POST /reminders/{id}/snooze`, `POST /reminders/{id}/complete`, `DELETE /reminders/{id}`, `GET /notifications`, `POST /notifications/{id}/read`
- Dashboard & Search: `GET /dashboard`, `GET /search?q=`

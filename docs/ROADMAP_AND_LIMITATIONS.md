# Known Limitations & Roadmap

## Current Honest Limitations

1. **Pre-Deployed Cloud Backend**: Because no external MongoDB Atlas or Render/Koyeb account credentials exist in this local build environment, a live public cloud URL could not be provisioned automatically. The repository includes `backend/Dockerfile`, `render.yaml`, and step-by-step setup guides so you can deploy to MongoDB Atlas M0 + Render in ~10 minutes and point the release APK directly to your HTTPS URL (either via `-POWNLY_API_BASE_URL=...` at build time or via the in-app **Backend Server URL** settings dialog).
2. **Email Delivery for Password Reset**: SMTP delivery is supported via Spring Mail (`OWNLY_MAIL_ENABLED=true`). Without configured SMTP credentials, reset codes are generated and hashed securely in MongoDB, and `OWNLY_DEV_RETURN_RESET_CODE=true` is strictly for local dev/testing.
3. **Free-Tier Constraints**: Render Free Tier sleeps after 15 minutes of inactivity (~60s cold start), and MongoDB Atlas M0 caps total data + index size at 512 MB.
4. **No Live Market Pricing Feed**: Asset valuations rely on user-entered estimates or externally recorded appraisals—OWNLY intentionally avoids fabricating market prices.
5. **Emulator vs Physical Device**: Release & debug APKs are verified on the Android Emulator (`Medium_Phone_API_37.0`) when a physical handset is not attached.

## Roadmap

- BiometricPrompt hardware unlock wrapper before revealing Personal Vault documents.
- Multi-key envelope encryption (per-user DEK wrapped by KMS/KMS-managed KEK) for zero-downtime key rotation.
- CSV/PDF portfolio export bundle for estate & tax reporting.
- Automated OCR suggestion helper (on-device ML Kit) for pre-filling invoice dates and totals.

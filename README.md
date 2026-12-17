# OWNLY — Personal Asset & Document Management Platform

**OWNLY** is a production-structured Android (Jetpack Compose + Material 3 + Room + WorkManager) and Spring Boot (Java 25 + Spring Security + MongoDB + GridFS) platform for organizing personal assets, ownership records, encrypted PDFs, personal identity documents, warranties, insurance policies, maintenance histories, valuations, and reminders.

---

## Architecture Overview

```mermaid
flowchart LR
    A["OWNLY Android App<br/>(Kotlin, Compose, MVVM, Room, Keystore)"] -->|"HTTPS + JWT + X-Reauth-Token"| B["OWNLY Spring Boot API<br/>(Java 25, Spring Security, BCrypt, Rate Limiter)"]
    B -->|"AES-256-GCM Encrypted Fields & Metadata"| C[("MongoDB Atlas / MongoDB<br/>(14 Collections)")]
    B -->|"AES-256-GCM Encrypted PDF & Image Blobs"| D[("MongoDB GridFS<br/>(fs.files + fs.chunks)")]
    A -.->|"Offline Cache & Idempotent Queue"| E[("Room SQLite + Keystore DataStore")]
```

## Key Capabilities

- **Individual Accounts & Strict User Isolation**: BCrypt(12) password hashing, short-lived JWT access tokens (15m), rotating opaque refresh tokens, per-user rate limiting, password reset codes, and mandatory `userId` ownership verification on every endpoint and GridFS file.
- **Asset Management (15 Categories)**: Residential/commercial property, land, cars, motorcycles, scooters, electronics, mobile phones, laptops, home appliances, furniture, gold & jewellery, watches, collectibles, and other belongings. Includes valuation history (distinguishing user estimates from external appraisals) and ownership transfer/sale/disposal history preservation.
- **Encrypted Asset Document Storage**: Android `OpenDocument` PDF picker, size/magic-byte validation (`%PDF-`), AES-256-GCM encryption at rest in MongoDB GridFS, in-app multi-page `PdfRenderer` preview, replace, and delete.
- **Personal Document Vault (14 Identity Categories)**: Independent vault for Aadhaar, PAN, Driving Licence, Passport, Voter ID, Birth/Educational/Caste/Income/Residence Certificates, Ration Card, Bank & Insurance docs. Document numbers are encrypted at rest, masked by default, and require password re-authentication (`X-Reauth-Token`) before revealing or downloading.
- **Warranty, Insurance & Maintenance**: Active/expiring/expired warranties, insurance policies with premium & claim tracking, chronological maintenance logs with recurrence schedules.
- **Reminders, Notifications & Offline Sync**: WorkManager background sync and local notifications, Room offline cache, and idempotent retry queue for interrupted uploads.
- **Premium Design System**: Custom Light (Ivory `#F4F0E7` & Royal Navy `#111B33`) and Dark (Royal Navy & Deep Blue `#1C2D50`) themes accented with Antique Gold (`#C5A15B`) and Muted Emerald (`#168C80`).

## Screenshots

| Onboarding (Dark Navy) | Sign In & Server Config (Light Ivory) |
|---|---|
| ![OWNLY Onboarding](docs/screenshots/ownly-release-onboarding.png) | ![OWNLY Sign In](docs/screenshots/ownly-auth-screen.png) |

## Repository Structure

```text
ownly/
├── android/            # Importable Android Studio project (AGP 9.5.0, Gradle 9.6.0, Compose)
├── backend/            # Spring Boot 4.2.0 REST API + MongoDB GridFS + Integration Tests
├── docs/               # Architecture, DB Schema, API, Atlas Setup, Deployment, Security, Testing
├── release/            # Signed release APK, debug APK, ZIP source package, checksums
├── render.yaml         # Free-tier Render Docker deployment blueprint
└── LICENSE
```

## Documentation Index

- [Architecture Guide](docs/ARCHITECTURE.md)
- [MongoDB Database Design](docs/DATABASE_DESIGN.md)
- [REST API Documentation](docs/API_DOCUMENTATION.md)
- [MongoDB Atlas Setup Guide](docs/MONGODB_ATLAS_SETUP.md)
- [Cloud Deployment Guide (Free-Tier Limits)](docs/DEPLOYMENT_GUIDE.md)
- [Security, Privacy & Keystore Backup](docs/SECURITY_AND_PRIVACY.md)
- [Testing Guide](docs/TESTING_GUIDE.md)
- [Known Limitations & Roadmap](docs/ROADMAP_AND_LIMITATIONS.md)

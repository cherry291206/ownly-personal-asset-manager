# OWNLY Android Studio Project

Open `android/` directly in **Android Studio (2025+ / AGP 9.5+)**.

## Requirements
- Android Studio with JDK 17–25 (uses Gradle 9.6.0 & AGP 9.5.0 with built-in Kotlin + KSP).
- Android SDK Platform 35.

## Quick Commands
- Run unit tests: `.\gradlew.bat testDebugUnitTest`
- Build debug APK (defaults to `http://10.0.2.2:8080/api/v1/` for emulator testing): `.\gradlew.bat assembleDebug`
- Build signed release APK for cloud HTTPS endpoint:
  `.\gradlew.bat assembleRelease -POWNLY_API_BASE_URL=https://your-api.onrender.com/api/v1/ -POWNLY_KEYSTORE_PATH=... -POWNLY_KEYSTORE_PASSWORD=... -POWNLY_KEY_ALIAS=ownly -POWNLY_KEY_PASSWORD=...`

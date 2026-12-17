OWNLY — Personal Asset & Document Management Platform
Installation & Server Connection Guide (v1.0.0)
=========================================================

Files in this release package:
1. OWNLY-release.apk   — Signed, R8-minified release build (HTTPS-enforced for cloud backends)
2. OWNLY-debug.apk     — Debug build (supports local emulator 10.0.2.2 / loopback HTTP for testing)
3. OWNLY-android-studio-project.zip — Complete importable Android Studio project source
4. SHA256-CHECKSUM.txt — SHA-256 verification hashes for all release artifacts
5. RELEASE-NOTES.txt   — Version details, verified tests, and known limitations

Installing the APK on an Android Device (Android 8.0+ / API 26+):
1. Transfer OWNLY-release.apk to your Android device (USB, Drive, or ADB).
2. Enable "Install unknown apps" for your file manager when prompted by Android.
3. Tap OWNLY-release.apk and confirm installation.
4. Or install via ADB from a PC:
   adb install -r OWNLY-release.apk

Connecting to Your Cloud Backend:
1. Deploy the Spring Boot backend (see docs/MONGODB_ATLAS_SETUP.md and docs/DEPLOYMENT_GUIDE.md).
2. Open OWNLY -> tap the Server Icon (top-right on the Sign-In screen) or go to
   Profile & Settings -> Configure Backend Server URL.
3. Enter your deployed HTTPS backend API URL (e.g., https://your-ownly-api.onrender.com/api/v1/).
4. Note: OWNLY-release.apk enforces HTTPS-only network security. For local emulator testing
   against http://10.0.2.2:8080/api/v1/, use OWNLY-debug.apk.

Keystore Backup Warning:
The release signing keystore is NEVER included in GitHub or this release package. Keep your
signing keystore (.jks) and passwords backed up securely outside version control.

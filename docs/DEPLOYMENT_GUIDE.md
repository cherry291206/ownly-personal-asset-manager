# Cloud Deployment Guide (Backend + Signed Android Release)

## 1. Free-Tier Cloud Hosting Reality & Limits

This repository includes a Docker blueprint (`render.yaml` and `backend/Dockerfile`) ready for Render, Koyeb, or Railway.

**Render Free Tier Limits to Note:**
- **RAM / CPU:** 512 MB RAM, 0.1 shared vCPU (`backend/Dockerfile` configures `-XX:MaxRAMPercentage=72.0` to prevent Linux OOM kills).
- **Instance Hours:** 750 free hours per workspace per month.
- **Spin-Down:** Free web services spin down after **15 minutes of inactivity**; the first request after sleep incurs a **~60-second Java cold start**.
- **Filesystem:** Ephemeral (do not store files on local container disk; OWNLY stores all PDFs & data persistently in MongoDB Atlas + GridFS).

## 2. Deploying the Spring Boot Backend to Render

1. Push this repository (without `.env`, `.jks`, or `.local-mongodb`) to GitHub.
2. In Render Dashboard, select **New -> Blueprint** and connect your repository (`render.yaml` is detected automatically).
3. Configure the required secret environment variables in Render:
   - `MONGODB_URI`: Your MongoDB Atlas M0 connection string.
   - `OWNLY_ENCRYPTION_KEY`: Output of `openssl rand -base64 32` (exact 32-byte AES-256 key).
   - `OWNLY_JWT_SECRET`: Auto-generated or output of `openssl rand -base64 48`.
   - `OWNLY_DEV_RETURN_RESET_CODE=false`
4. Verify deployment health at `https://<your-service>.onrender.com/actuator/health` and Swagger at `/swagger-ui.html`.

## 3. Building the Android Release APK for Your Deployed Backend

The Android app supports configuring the HTTPS endpoint both at build time and inside the app's **Backend Server URL** dialog (accessible from the Login screen and Profile -> Settings):

```bash
cd android
./gradlew assembleRelease \
  -POWNLY_API_BASE_URL=https://<your-service>.onrender.com/api/v1/ \
  -POWNLY_KEYSTORE_PATH=/path/to/ownly-release.jks \
  -POWNLY_KEYSTORE_PASSWORD=... \
  -POWNLY_KEY_ALIAS=ownly \
  -POWNLY_KEY_PASSWORD=...
```

Release builds enforce **HTTPS-only** communication via `res/xml/network_security_config.xml`.

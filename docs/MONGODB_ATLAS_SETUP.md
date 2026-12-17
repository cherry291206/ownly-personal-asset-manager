# MongoDB Atlas Setup Guide (M0 Free Tier)

> **Free-Tier Limits (Important):** MongoDB Atlas Free Tier (`M0`) provides **512 MB** total uncompressed BSON + index storage, up to **500 concurrent connections**, **100 CRUD operations/sec**, **10 GB in / 10 GB out** per rolling 7 days, and **auto-pauses after 30 days of inactivity**. It is neither unlimited nor guaranteed permanently free; monitor your Atlas metrics as your document vault grows.

## Step-by-Step Setup

1. Create an account at [MongoDB Atlas](https://www.mongodb.com/atlas) and create a new Project (e.g., `ownly-prod`).
2. Click **Create Deployment** -> select **M0 Free** -> choose a cloud region close to your backend host (e.g., AWS `us-east-1` or `ap-south-1`).
3. Under **Security -> Database Access**, create a dedicated database user (e.g., `ownly_api_user`) with a strong generated password and role **Read and write to any database** (or scoped to `ownly`).
4. Under **Security -> Network Access**, allow your cloud backend host egress IPs (or `0.0.0.0/0` only when using dynamic-IP PaaS like Render/Koyeb free tiers, paired with strong credentials and TLS).
5. Click **Connect -> Drivers -> Java** and copy the SRV URI:
   ```text
   mongodb+srv://ownly_api_user:<PASSWORD>@<cluster>.mongodb.net/ownly?retryWrites=true&w=majority&appName=ownly
   ```
6. Set `MONGODB_URI` and `MONGODB_DATABASE=ownly` in your backend deployment environment variables (never in `application.yml` or Android source code).

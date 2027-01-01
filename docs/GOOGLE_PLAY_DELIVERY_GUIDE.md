# Google Play Automated Delivery Guide — «دوائي» (`com.dawai.app`)

Every push to `main` automatically builds and verifies `Dawai.apk`, `Dawai.aab`, and R8 `mapping.txt`, publishes them to GitHub Releases (`v<N>`), and optionally uploads `Dawai.aab` straight to **Google Play Internal Testing**.

## Optional GitHub Actions Secrets

Add these in **GitHub Repository → Settings → Secrets and variables → Actions**:

| Secret Name | Required? | Purpose |
| :--- | :--- | :--- |
| `PLAY_SERVICE_ACCOUNT_JSON` | Optional (for Play auto-upload & promote) | Full JSON contents of your Google Play Console API Service Account key (`Release Manager` / `Manage testing tracks` + `Manage production releases`). |
| `PLAY_UPLOAD_KEYSTORE_BASE64` | Optional (for custom Play upload key) | Base64-encoded `.keystore` file used when building `bundleRelease -PusePlayUploadKey=true`. If omitted, `app/release.keystore` is used consistently. |
| `PLAY_UPLOAD_STORE_PASSWORD` | Optional | Store password for `PLAY_UPLOAD_KEYSTORE_BASE64`. |
| `PLAY_UPLOAD_KEY_ALIAS` | Optional | Key alias inside `PLAY_UPLOAD_KEYSTORE_BASE64`. |
| `PLAY_UPLOAD_KEY_PASSWORD` | Optional | Key password inside `PLAY_UPLOAD_KEYSTORE_BASE64`. |
| `GEMINI_API_KEY` | Optional | Optional build-time default Gemini API key (users can always set their own key inside the Arabic Settings screen). |

## Promoting a Tested Build
1. Test the APK from GitHub Releases or the Internal Testing track on your device.
2. Promote the exact tested `v<N>` bundle (zero rebuild) via CLI or GitHub Actions UI:
   ```bash
   node scripts/promote_release.mjs --dry-run
   node scripts/promote_release.mjs --percent 25
   node scripts/promote_release.mjs --complete
   node scripts/promote_release.mjs --halt
   ```

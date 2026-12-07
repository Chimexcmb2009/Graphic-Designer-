# FolioCraft

Mobile graphic design studio built with Kotlin, Jetpack Compose, and Material 3 for creating CVs, banners, flyers, and social graphics, browsing curated online templates, removing image backgrounds on-device, and exporting high-resolution PNG/JPEG files to local storage.

## Building with GitHub Actions

This repository includes `.github/workflows/android-build.yml`, `app/google-services.json`, the Gradle wrapper (`gradlew`, `gradle/wrapper/gradle-wrapper.jar`, and `gradle/wrapper/gradle-wrapper.properties`), and `debug.keystore.base64`.

1. Push the repository to GitHub (including `.github/`, `app/google-services.json`, and `gradle/wrapper/gradle-wrapper.jar`).
2. Open the **Actions** tab in GitHub — the **Android CI Build** workflow runs automatically on `push` / `pull_request` to `main`/`master` or manually via **Run workflow**.
3. Download **FolioCraft-debug-apk** from the workflow run's **Artifacts** section to install `app-debug.apk` on an Android device.

### Optional Release APK Signing

To also produce a signed `app-release.apk` in GitHub Actions, add three repository secrets in **Settings → Secrets and variables → Actions**:
- `RELEASE_KEYSTORE_BASE64` (base64-encoded `.jks` keystore with alias `upload`)
- `STORE_PASSWORD`
- `KEY_PASSWORD`

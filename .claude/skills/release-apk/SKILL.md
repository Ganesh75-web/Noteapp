---
name: release-apk
description: Build a signed release APK for QuickNotes, report size, verify signing, and summarize ProGuard output.
---

# Release APK Builder

Build a production release APK for QuickNotes.

## Prerequisites

- `keystore.properties` must exist in project root with valid signing config
- The keystore file at the `storeFile` path must exist
- JDK 17 must be available

## Steps

1. **Verify signing configuration:**
   - Read `keystore.properties` and confirm all four properties exist: `storeFile`, `storePassword`, `keyAlias`, `keyPassword`
   - Verify the keystore file exists
   - If missing, inform the user and stop

2. **Clean and build:**
   ```bash
   ./gradlew clean assembleRelease
   ```

3. **Locate the APK:**
   `app/build/outputs/apk/release/app-release.apk`
   (or `app-release-unsigned.apk` if signing failed)

4. **Report APK information:**
   - File path
   - File size (MB, rounded to 2 decimal places)
   - Version info if `aapt` or `apkanalyzer` is available

5. **Verify signing:**
   ```bash
   $ANDROID_HOME/build-tools/<version>/apksigner verify --print-certs app/build/outputs/apk/release/app-release.apk
   ```
   Report whether signed and certificate details.

6. **Check ProGuard output:**
   - Read `app/build/outputs/mapping/release/mapping.txt` size
   - Report number of ProGuard warnings from build output

7. **Summary:**
   ```
   Release Build Complete
   ======================
   APK: [path]
   Size: X.XX MB
   Signed: Yes/No
   ProGuard: mapping.txt X KB
   Warnings: N
   ```

## Rules

- Do NOT expose keystore passwords in any output
- If build fails, show relevant error output and suggest fixes
- If ProGuard errors occur, suggest adding keep rules to `app/proguard-rules.pro`

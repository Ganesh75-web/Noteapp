# QuickNotes Release Process

This document covers the local beta signing setup, signed APK build, tester install, and physical-device backup/restore gate for QuickNotes.

## Local Signing Files

The release signing setup uses local-only files that must not be committed:

| File | Purpose | Git status |
|------|---------|------------|
| `keystores/quicknotes-beta-release.jks` | Local beta release key | Ignored |
| `keystore.properties` | Store/key passwords and alias | Ignored |

`app/build.gradle` reads `keystore.properties` when it exists. With the file present, `assembleRelease` produces a signed `app-release.apk`. Without it, Gradle can still produce an unsigned release build for CI or compile checks.

Keep a private backup of the keystore and passwords. Losing the keystore means a future beta APK cannot update over an earlier APK signed by this key.

## Create Or Recreate Local Signing

Use JDK 17 `keytool` to create the keystore:

```powershell
New-Item -ItemType Directory -Force -Path keystores
keytool -genkeypair -v `
  -keystore keystores/quicknotes-beta-release.jks `
  -storetype JKS `
  -alias quicknotes-beta `
  -keyalg RSA `
  -keysize 2048 `
  -validity 10000 `
  -dname "CN=QuickNotes Beta, OU=Beta, O=QuickNotes, L=Local, S=Local, C=US"
```

Then create `keystore.properties` in the repo root:

```properties
storeFile=keystores/quicknotes-beta-release.jks
storePassword=<store password>
keyAlias=quicknotes-beta
keyPassword=<key password>
```

Do not print, paste, or commit real passwords in docs, issues, commits, or chat.

## Build Signed APK

From the repo root:

```powershell
.\gradlew.bat clean assembleRelease
```

Expected signed artifact:

```text
app/build/outputs/apk/release/app-release.apk
```

## Verify The APK

Use the newest Android SDK build-tools on the machine:

```powershell
$sdk = (Select-String -LiteralPath local.properties -Pattern '^sdk.dir=').Line -replace '^sdk.dir=',''
$sdk = $sdk -replace '\\:', ':' -replace '\\\\', '\'
$buildTools = Get-ChildItem -LiteralPath (Join-Path $sdk 'build-tools') -Directory | Sort-Object Name -Descending | Select-Object -First 1
& (Join-Path $buildTools.FullName 'apksigner.bat') verify --verbose --print-certs app\build\outputs\apk\release\app-release.apk
& (Join-Path $buildTools.FullName 'zipalign.exe') -c -p 4 app\build\outputs\apk\release\app-release.apk
Get-FileHash -Algorithm SHA256 app\build\outputs\apk\release\app-release.apk
```

Passing evidence should include:

- `apksigner` prints `Verifies`.
- APK Signature Scheme v2 is `true`.
- `zipalign` exits with code 0.
- APK SHA-256 hash is recorded in the release notes or checklist.

## Install On A Tester Device

Connect a physical Android device with USB debugging enabled:

```powershell
adb devices -l
adb install -r app\build\outputs\apk\release\app-release.apk
```

If the device already has a debug build signed with a different key, reinstall will fail with `INSTALL_FAILED_UPDATE_INCOMPATIBLE`. For beta validation, uninstall the old build first:

```powershell
adb uninstall com.example.quicknotes
adb install app\build\outputs\apk\release\app-release.apk
```

## Physical-Device SAF Backup/Restore Gate

This is the remaining beta gate that must run on real hardware because it requires Android's Storage Access Framework file picker.

Record this evidence before marking the gate passed:

- Device model, Android version, and `adb devices -l` entry.
- APK path, APK SHA-256, and signer certificate SHA-256.
- Screenshot or note showing seed data before export.
- Exported backup filename and file size.
- Screenshot or note showing the app empty after clearing data.
- Screenshot or note showing restored sections/notes after import.
- Any error dialogs, crashes, or logcat snippets if the flow fails.

Manual test steps:

1. Install `app/build/outputs/apk/release/app-release.apk` on a physical device.
2. Launch QuickNotes.
3. Create at least two root sections: `Work` and `Personal`.
4. Create one nested section under `Work`, for example `Projects`.
5. Add at least five notes total:
   - Two notes in `Work` with different ratings.
   - One note in `Projects`.
   - One note in `Personal`.
   - One unfiled note on the main page.
6. Tap Export backup and save the JSON through the Android file picker.
7. Confirm the backup file exists and has non-zero size.
8. Clear app data using Settings or `adb shell pm clear com.example.quicknotes`.
9. Relaunch QuickNotes and confirm the app starts empty.
10. Tap Import backup and select the exported JSON through the Android file picker.
11. Verify all sections, hierarchy, notes, and ratings are restored.
12. Record pass/fail in `BETA_RELEASE_CHECKLIST.md`.

## Current Local Release Evidence

Recorded on 2026-05-17:

| Check | Result |
|-------|--------|
| Build command | `.\gradlew.bat clean assembleRelease` |
| Build result | `BUILD SUCCESSFUL in 5m 11s` |
| Unit tests | `testDebugUnitTest`: 54 tests, 0 failures, 0 errors, 0 skipped |
| Signed APK | `app/build/outputs/apk/release/app-release.apk` |
| APK size | 3,263,161 bytes |
| APK SHA-256 | `FFA6371352B46BCB9B164582511B69C56F260824992E4A558513FB7E9DF988CC` |
| Signer DN | `CN=QuickNotes Beta, OU=Beta, O=QuickNotes, L=Local, ST=Local, C=US` |
| Signer certificate SHA-256 | `8cf60785f588a0356f2e603a5a53d1fdfe14b808d539bc59c4d7e1d46e819ce9` |
| APK Signature Scheme v2 | Verified |
| Zip alignment | Verified with `zipalign -c -p 4` |
| Connected physical device | None attached (`adb devices -l` returned no devices) |
| Physical-device SAF backup/restore | Not run; only remaining pre-beta blocker |

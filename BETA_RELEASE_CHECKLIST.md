# QuickNotes - Beta Release Checklist

**Version**: 1.0.0-beta.1
**Date**: 2026-05-17
**Status**: Signed APK ready (1.0.0-beta.1); physical-device SAF backup/restore is the only remaining pre-beta blocker. Re-verified 2026-07-19: 54/54 unit tests green, all work committed and pushed to `origin/main`.

---

## Pre-Release Checks

### Build & Test

- [x] Signed release APK builds successfully (`clean assembleRelease`)
- [x] APK size reasonable (3,263,161 bytes minified/signed)
- [x] All 54 unit tests pass (NoteDao, SectionDao, Migration, UserFlow, BackupRestore)
- [x] ProGuard/R8 rules verified - Room entities and backup classes kept
- [x] No lint errors blocking release

### Database & Migration

- [x] Database schema v6 exported to `app/schemas/`
- [x] Migration 5->6 tested (adds `isDeleted` column, preserves existing data)
- [x] Destructive fallback for versions 1-4 documented and accepted
- [x] Room schema export configured in build.gradle

### Backup & Restore

- [x] Export produces valid JSON with schema version and app version
- [x] Import handles missing fields, blank content, orphaned records
- [x] Import rejects unsupported schema versions with clear error
- [x] Round-trip tests pass (export -> import -> verify)
- [x] Privacy warning shown for unencrypted backups
- [x] 17 backup/restore unit tests pass (round-trip, error handling, edge cases)

### Device Verification (Pixel 7 Pro Emulator, API 34)

- [x] Debug APK installs successfully on emulator
- [x] App launches and renders correctly - "QuickNotes" title, empty state, FAB visible
- [x] Top bar shows Search, Export backup, Import backup icons
- [x] "Create Section" bottom sheet opens with text input, Create Section button, and Add Note button
- [x] Section created ("Work") - appears on home screen with "1 note" count
- [x] Navigated into section - shows "No content yet" empty state
- [x] "Add Note" sheet opens with text input, rating display (1/5), and action buttons
- [x] Note created successfully - section count updated to "1 note"
- [x] `pm clear` followed by relaunch shows clean "No sections yet" state
- [x] No app-specific crashes in logcat (ANRs were System UI cold-boot issues on emulator, not app code)

### On-Device Instrumented Test

- [x] Test class `OnDeviceBackupRestoreTest` written with 4 tests covering: full backup/restore cycle, soft-deleted notes, empty database, database accessibility
- [ ] **Physical-device run still required** - no Android device was attached on 2026-05-17, and the 2026-07-19 re-verification could not boot the emulator (only ~725 MB RAM free on the 7 GB host, under active use; the Pixel_7_Pro emulator needs ~1.5–2 GB). The 4 `OnDeviceBackupRestoreTest` instrumented tests remain ready to run when RAM permits. The SAF file-picker flow must still be executed on a device.

### 2026-07-19 Re-Verification

- [x] 54/54 unit tests green (`testDebugUnitTest`): NoteDao 10, SectionDao 10, Migration 4, UserFlowIntegration 13, BackupRestore 17
- [x] Debug build assembles (`assembleDebug`)
- [x] `FOREGROUND_SERVICE` permission removed (Known Limitations #6 resolved)
- [x] `versionName` set to `1.0.0-beta.1`
- [x] Signed release APK rebuilt at 1.0.0-beta.1 (`clean assembleRelease`) and verified with `apksigner`
- [x] All finished work committed (data / UI / tests / build+CI / docs / cleanups) and pushed to `origin/main` (github.com/Ganesh75-web/Noteapp)
- [ ] Emulator SAF round-trip NOT executed today due to the RAM constraint above; physical-device SAF check (below) remains the one manual step for the first tester

### Documentation

- [x] README.md updated with current features, build instructions, project structure
- [x] CHANGELOG.md created with beta release notes
- [x] BACKUP_RESTORE.md documents full backup format and failure modes
- [x] LICENSE file added (MIT)
- [x] RELEASE_READINESS_REPORT.md documents test results
- [x] RELEASE.md documents local signing, signed APK verification, tester install, and physical-device SAF backup/restore steps

### Version & Metadata

- [x] Version code: 1, version name: 1.0.0-beta.1
- [x] Application ID: `com.example.quicknotes`
- [x] Min SDK 24, target SDK 34
- [x] Backup rules configured in AndroidManifest

### Signing & Distribution

- [x] Local beta release keystore generated at `keystores/quicknotes-beta-release.jks`
- [x] Non-committed signing secrets stored in ignored `keystore.properties`
- [x] `signingConfigs.release` configured in `app/build.gradle`
- [x] Signed APK produced at `app/build/outputs/apk/release/app-release.apk`
- [x] Signed APK verified with `apksigner` (APK Signature Scheme v2)
- [x] Distribution method for beta: direct APK install/share for testers

---

## Known Limitations

1. **No search** - notes can only be browsed, not searched by content
2. **No cloud sync** - all data is stored locally on device
3. **Unencrypted backups** - exported JSON is plaintext
4. **Append-only import** - importing the same backup twice creates duplicate notes
5. **No home screen widget** - no quick-access widget for viewing or creating notes
6. **Unused permission** - `FOREGROUND_SERVICE` is declared but not actively used
7. **Export to app-private directory** - on some devices, the export location may not be easily accessible via file manager

---

## Feedback Questions for Beta Testers

1. **Usability**: Is the section/note hierarchy intuitive? Any confusion navigating between sections?
2. **Rating system**: Is the 1-5 star rating useful? Would you prefer a different scale or no ratings?
3. **Backup/restore**: Was the export/import flow clear? Did the result dialog provide enough information?
4. **Missing features**: What feature would make this app most useful for you? (e.g., search, themes, widgets, cloud sync)
5. **Performance**: Any lag when scrolling through many notes? Any crashes or ANRs?
6. **Dark theme**: Does the Material 3 dark theme look good on your device?
7. **Edge cases**: Did you encounter any unexpected behavior? (e.g., empty notes, very long notes, many nested sections)

---

## Release Blockers

| Blocker | Status | Notes |
|---------|--------|-------|
| Release signing keystore | **Resolved** | Local keystore and ignored `keystore.properties` are configured. Signed APK is ready at `app/build/outputs/apk/release/app-release.apk`. |
| End-to-end backup/restore on real device | **Only remaining blocker** | 17 unit tests + emulator device test (install, create data, verify persistence, clear) all pass. No physical device was attached on 2026-05-17, so the SAF file picker flow (export -> file picker -> save -> clear data -> import -> file picker -> verify) still requires real-device execution. |

### What IS verified for backup/restore:
- 17 unit tests pass (Robolectric): round-trip with nested sections, notes, empty DB, error handling, soft deletes, timestamp preservation, rating coercion, blank content skipping, orphan protection
- Emulator device test: app installs, sections/notes CRUD works, data persists across navigation, `pm clear` produces clean state
- BackupManager code review: schema validation, JSON generation, ID remapping, error reporting all correct
- OnDeviceBackupRestoreTest instrumented test written (4 tests) - ready to run on a physical device

### What remains for the first tester to verify:
1. Install `app/build/outputs/apk/release/app-release.apk` on a physical device
2. Create sections + notes
3. Tap Export backup -> save file via file picker
4. Clear app data (Settings -> Apps -> QuickNotes -> Clear Data, or `adb shell pm clear com.example.quicknotes`)
5. Relaunch app -> Tap Import backup -> select the exported file
6. Verify all sections and notes restored correctly
7. Record evidence listed in RELEASE.md

**The signed APK is ready for tester installation. The physical-device SAF export/import scenario above is the only remaining pre-beta blocker.**

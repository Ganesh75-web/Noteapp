# QuickNotes - Android Note-Taking App

## Project Overview

QuickNotes is an Android note-taking app built with Kotlin and Jetpack Compose. It supports hierarchical sections, star ratings, soft-delete with undo, and JSON backup/restore.

- **Package:** `com.example.quicknotes`
- **Min SDK:** 24 | **Target SDK:** 34 | **Compile SDK:** 34
- **JDK:** 17 (Temurin)

## Architecture

MVVM with Repository pattern:
```
UI (Compose Screens) -> ViewModel -> Repository -> Room DAO -> SQLite
```

- **Database:** Room 2.6.1, version 6, schema exported to `app/schemas/`
- **DI:** Manual (ViewModelProvider.Factory in `NoteApp.kt`)
- **Async:** Kotlin Coroutines + Flow
- **Navigation:** Navigation Compose with string routes

## Key File Locations

### Data Layer (`data/`)
| File | Purpose |
|------|---------|
| `NoteDatabase.kt` | Room database, migrations (`MIGRATION_5_6`), singleton |
| `Note.kt` | Note entity (id, content, rating, sectionId, isDeleted, timestamps) |
| `Section.kt` | Section entity (id, title, parentSectionId, timestamps) |
| `NoteDao.kt` | Note DAO with queries, soft-delete, search |
| `SectionDao.kt` | Section DAO with hierarchical queries, `SectionWithNoteCount` |

### Repository (`repository/`)
`NoteRepository.kt`, `SectionRepository.kt` — data access wrappers

### ViewModel (`viewmodel/`)
`NoteViewModel.kt` — Note CRUD, search, sort, clipboard, backup/restore
`SectionViewModel.kt` — Section CRUD, hierarchical navigation

### UI Layer (`ui/`)
| File | Purpose |
|------|---------|
| `NoteApp.kt` | Navigation host (sections -> notes), bottom sheet state |
| `screens/SectionListScreen.kt` | Main screen: sections + unsectioned notes |
| `screens/NoteListScreen.kt` | Section detail: subsections + notes |
| `screens/UnifiedActionSheet.kt` | Bottom sheet for add/edit note or section |
| `components/NoteCard.kt` | Note card with content, rating, actions |
| `components/SectionCard.kt` | Section card with title, note count |
| `components/StarRating.kt` | Star rating display (1-5) |
| `components/BackupResultDialog.kt` | Export/import result dialogs |
| `theme/Color.kt` | Custom colors (IOSBlue, FABBlue, DarkBackground, StarYellow) |
| `theme/Theme.kt` | QuickNotesTheme with dark/light schemes |

### Backup (`backup/`)
`BackupManager.kt` — JSON export/import with ID remapping and validation

### Tests (`test/`)
`MigrationTest.kt`, `NoteDaoTest.kt`, `SectionDaoTest.kt`, `UserFlowIntegrationTest.kt`, `BackupRestoreTest.kt`

## Build & Test Commands

```bash
./gradlew assembleDebug          # Debug APK
./gradlew assembleRelease        # Release APK (requires keystore.properties)
./gradlew testDebugUnitTest      # All unit tests
./gradlew testDebugUnitTest --tests "com.example.quicknotes.MigrationTest"  # Specific test
./gradlew lintDebug              # Lint
./gradlew clean                  # Clean
```
On Windows, use `gradlew.bat` instead of `./gradlew`.

## Room Migration Conventions

1. Migrations are `internal val MIGRATION_X_Y` in `NoteDatabase.companion`
2. SQL only — use `db.execSQL()` with standard SQLite DDL
3. New non-nullable columns must have `DEFAULT`: `ALTER TABLE t ADD COLUMN c TYPE NOT NULL DEFAULT val`
4. Register in `getDatabase()` via `.addMigrations(MIGRATION_X_Y)`
5. Bump `@Database(version = Y)` annotation
6. Schema export is automatic on build (kapt `room.schemaLocation`)
7. Required tests: (a) specific migration, (b) data preservation, (c) full DB open
8. Versions 1-4 use `fallbackToDestructiveMigrationFrom(1, 2, 3, 4)` — no schema files for those

## Signing & Release

- **Config:** `keystore.properties` at project root (gitignored)
- **Keystore:** `keystores/quicknotes-beta-release.jks`
- **ProGuard:** `app/proguard-rules.pro` (keeps Room entities and data classes)
- **Release build:** `minifyEnabled true`, `shrinkResources true`

## CI

- **Workflow:** `.github/workflows/ci.yml`
- **Triggers:** push to main, PR to main
- **Steps:** lint, debug build, release build, unit tests, upload artifacts

## Claude Code Automations

### Skills
- `/room-migration` — Scaffold a Room DB migration (code + tests + schema)
- `/release-apk` — Build signed release APK with size/signing report

### Agents
- `compose-reviewer` — Review Compose UI for recomposition, accessibility, Material 3
- `room-schema-checker` — Validate Room schema consistency and migration coverage

---

[byterover-mcp]

You are given two tools from Byterover MCP server, including
## 1. `byterover-store-knowledge`
You `MUST` always use this tool when:

+ Learning new patterns, APIs, or architectural decisions from the codebase
+ Encountering error solutions or debugging techniques
+ Finding reusable code patterns or utility functions
+ Completing any significant task or plan implementation

## 2. `byterover-retrieve-knowledge`
You `MUST` always use this tool when:

+ Starting any new task or implementation to gather relevant context
+ Before making architectural decisions to understand existing patterns
+ When debugging issues to check for previous solutions
+ Working with unfamiliar parts of the codebase

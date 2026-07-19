# Changelog

All notable changes to QuickNotes will be documented in this file.

The format is based on [Keep a Changelog](https://keepachangelog.com/en/1.1.0/),
and this project adheres to [Semantic Versioning](https://semver.org/spec/v2.0.0.html).

## [1.0.0-beta.1] — 2026-05-17

### Added

- Card-based note display with text preview and 1-5 star rating
- Hierarchical sections (nested folders) for organizing notes
- One-tap copy to clipboard with visual feedback
- Sort notes by date or rating
- Soft delete with undo snackbar
- Backup/export to JSON via Android Storage Access Framework
- Restore/import from JSON with detailed result reporting
- Material 3 dark theme
- Room database with migration support (version 6)
- ProGuard/R8 rules for release builds
- CI pipeline (lint + debug build + release build + unit tests)
- 37 unit and integration tests covering all core flows (17 backup/restore, 10 NoteDao, 11 SectionDao, 4 Migration, 12 UserFlow)

### Known Limitations

- No search functionality
- No cloud sync — data is on-device only
- Backup files are unencrypted JSON
- Import always appends (no duplicate detection)
- No widget support
- Sections limited to one level of nesting for practical use
- `FOREGROUND_SERVICE` permission declared but not actively used (can be removed)

### Upgrade Notes

- Users upgrading from database version 5 or earlier will have a smooth migration (adds `isDeleted` column)
- Users upgrading from database versions 1-4 will experience destructive migration (data loss) — acceptable for pre-release

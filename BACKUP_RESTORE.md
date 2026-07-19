# QuickNotes Backup & Restore

## File Format

Backup files are JSON with `.json` extension. Structure:

```json
{
  "schemaVersion": 1,
  "appVersion": "1.0",
  "exportedAt": 1700000000000,
  "sections": [
    {
      "id": 1,
      "title": "Work",
      "parentSectionId": null,
      "createdAt": 1700000000000,
      "updatedAt": 1700000000000
    }
  ],
  "notes": [
    {
      "id": 1,
      "content": "Meeting notes",
      "rating": 4,
      "sectionId": 1,
      "isDeleted": false,
      "createdAt": 1700000000000,
      "updatedAt": 1700000000000
    }
  ]
}
```

### Fields

| Field | Type | Description |
|-------|------|-------------|
| `schemaVersion` | int | Backup format version. Currently `1`. |
| `appVersion` | string | App version that created the backup. |
| `exportedAt` | long | Unix timestamp (milliseconds) of export time. |
| `sections` | array | All sections, including nested hierarchy. |
| `notes` | array | All non-deleted notes. Soft-deleted notes are excluded. |

### Section fields

| Field | Type | Description |
|-------|------|-------------|
| `id` | long | Original ID (used for import ID mapping, not preserved). |
| `title` | string | Section name. Blank titles are skipped during import. |
| `parentSectionId` | long? | Parent section ID. `null` for root sections. |
| `createdAt` | long | Unix timestamp (milliseconds). |
| `updatedAt` | long | Unix timestamp (milliseconds). |

### Note fields

| Field | Type | Description |
|-------|------|-------------|
| `id` | long | Original ID (not preserved). |
| `content` | string | Note text. Blank content is skipped during import. |
| `rating` | int | Star rating 1-5. Values outside range are coerced. |
| `sectionId` | long? | Section this note belongs to. `null` for unfiled notes. |
| `isDeleted` | boolean | Always `false` in exports. If manually set `true`, skipped on import. |
| `createdAt` | long | Unix timestamp (milliseconds). |
| `updatedAt` | long | Unix timestamp (milliseconds). |

---

## Supported Versions

| Schema Version | App Version | Notes |
|---------------|-------------|-------|
| 1 | 1.0 | Initial format. Sections + notes with hierarchy. |

Importing a backup with an unsupported `schemaVersion` will fail with a clear error message.

---

## Privacy Warning

**Backup files are unencrypted plaintext JSON.** Anyone with access to the file can read every note, section title, rating, and timestamp. Treat backup files as sensitive data:

- Do not store backups on shared drives or cloud folders without encryption.
- Do not email or message backup files as-is over unencrypted channels.
- Delete backup files when no longer needed.
- Consider encrypting the file (e.g., zip with password) before storing or sharing.

---

## Result Reporting

### Export result

After a successful export, the app shows a durable dialog with:

| Field | Description |
|-------|-------------|
| Sections | Number of sections exported |
| Notes | Number of non-deleted notes exported |
| File size | Size of the JSON file |
| Format version | Schema version (currently 1) |
| App version | App version that created the backup |
| Privacy notice | Reminder that the file is unencrypted |

### Import result

After import, the app shows a durable dialog with:

| Field | Description |
|-------|-------------|
| Imported | Sections and notes successfully imported |
| Skipped | Records skipped with reason breakdown |
| Rating adjustments | Notes whose ratings were outside 1-5, clamped to valid range |
| Conflict mode | Always "append" — imported data is added alongside existing data |
| Source info | Schema version and app version from the backup file |

#### Skip reasons reported

| Reason | When |
|--------|------|
| Blank section title | Section title is empty or whitespace |
| Orphaned section | Parent section was skipped, so child cannot be imported |
| Blank note content | Note content is empty or whitespace |
| Orphaned note | Note references a section that doesn't exist in the backup |
| Already deleted | Note has `isDeleted: true` in the backup |

---

1. User taps **Export backup** (share icon) in the top bar.
2. Android's Storage Access Framework opens a file picker.
3. User chooses save location. File is named `quicknotes_backup_YYYYMMDD_HHmmss.json`.
4. Export includes all sections and all non-deleted notes.
5. Timestamps are preserved exactly.

## Import Behavior

1. User taps **Import backup** (file open icon) in the top bar.
2. Android's file picker opens, filtered to `.json` files.
3. App reads and validates the file (schema version check).
4. Sections are imported first (root sections, then children), then notes.
5. **IDs are not preserved** — sections and notes get new auto-generated IDs.
6. Section hierarchy is preserved via ID mapping.
7. A toast shows the result: "Imported X sections, Y notes".

### Conflict Behavior

Import **always appends**. It does not check for duplicates. Running import twice will create two copies of everything. This is intentional — it prevents accidental data loss from overwriting.

---

## Failure Modes

| Scenario | Behavior |
|----------|----------|
| Corrupted/invalid JSON | Import fails with toast "Import failed. Check file format." |
| Wrong schema version | Import fails with error message specifying expected vs actual version. |
| Missing `sections` or `notes` array | Treated as empty — no data imported for that type. |
| Blank section title | Section is skipped, its children are also skipped. |
| Blank note content | Note is skipped. |
| Note references missing section | Note is skipped (orphaned note protection). |
| Rating outside 1-5 | Coerced to 1 (minimum) or 5 (maximum). |
| File too large | Android handles memory; very large files may cause OOM. |
| Storage permission denied | SAF handles this — user must grant access in picker. |

---

## Manual Verification Steps

After importing a backup:

1. **Check section count** — compare sections on home screen with expected count.
2. **Check note count** — open each section and verify notes are present.
3. **Check hierarchy** — verify nested subsections appear under correct parents.
4. **Check note content** — open a few notes and verify text, rating, and timestamps.
5. **Check unfiled notes** — "Quick Notes" section on home screen should contain notes without a section.

To verify export:

1. Export backup.
2. Open the `.json` file in a text editor.
3. Verify it contains `schemaVersion: 1` and expected data.
4. Count sections and notes match the app.

---

## Round-Trip Test Coverage

The `BackupRestoreTest` suite verifies:

- Empty database round-trip
- Notes without sections
- Sections with notes
- Nested section hierarchy (3 levels deep)
- Wrong schema version rejection
- Corrupted JSON handling
- Soft-deleted notes excluded from export
- Blank title sections skipped
- Blank content notes skipped
- Timestamps preserved through round-trip
- Rating coercion to valid 1-5 range

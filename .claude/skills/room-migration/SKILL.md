---
name: room-migration
description: Scaffold a Room database migration for QuickNotes, including migration code, database version bump, schema export, and migration test stubs.
args:
  - name: from-version
    description: Source database version (e.g., 6)
    required: false
  - name: to-version
    description: Target database version (e.g., 7)
    required: false
---

# Room Migration Scaffolder

You are scaffolding a Room database migration for the QuickNotes Android project.

## Context

- **Database class:** `app/src/main/java/com/example/quicknotes/data/NoteDatabase.kt`
- **Current DB version:** Read from the `@Database(version = N)` annotation
- **Schema export dir:** `app/schemas/com.example.quicknotes.data.NoteDatabase/`
- **Migration test file:** `app/src/test/java/com/example/quicknotes/MigrationTest.kt`
- **Entities:** `Note` (`data/Note.kt`) and `Section` (`data/Section.kt`)

## Migration Pattern

The project follows this pattern (from `MIGRATION_5_6`):

```kotlin
internal val MIGRATION_X_Y = object : Migration(X, Y) {
    override fun migrate(db: SupportSQLiteDatabase) {
        db.execSQL("ALTER TABLE notes ADD COLUMN newColumn TYPE NOT NULL DEFAULT value")
    }
}
```

Migrations are registered in `getDatabase()` via `.addMigrations(MIGRATION_X_Y)`.

## Steps

1. **Determine versions:**
   - If `--from-version` and `--to-version` args are provided, use those.
   - Otherwise, read the current `@Database` version from `NoteDatabase.kt` and set `from-version` = current, `to-version` = current + 1.

2. **Ask the user what schema change they need:**
   - Adding a column to an existing table? (most common)
   - Adding a new table?
   - Renaming a column?
   - Changing a column type?
   - Something else?

   Generate the appropriate SQL statements based on their answer.

3. **Update `NoteDatabase.kt`:**
   - Change `@Database(entities = [...], version = Y, exportSchema = true)` to the new version
   - Add the `internal val MIGRATION_X_Y` object in the companion object, before `getDatabase()`
   - Add `.addMigrations(MIGRATION_X_Y)` to the Room builder chain

4. **Update entity classes if adding columns:**
   - Update the corresponding data class (`Note.kt` or `Section.kt`) with the new field
   - Ensure Room annotations are correct (`@ColumnInfo`, defaults, etc.)

5. **Generate migration test stubs in `MigrationTest.kt`:**

   Follow the existing test pattern and generate three tests:

   - `migrateXToY_[description]()` — exercises the specific migration SQL
   - `migrateXToY_preservesExistingData()` — verifies existing data survives migration
   - `fullDatabaseOpensAfterMigrationXToY()` — opens full Room DB and verifies DAO operations

6. **Build and verify:**
   ```bash
   ./gradlew compileDebugKotlin
   ./gradlew testDebugUnitTest --tests "com.example.quicknotes.MigrationTest"
   ```

## Rules

- NEVER use `fallbackToDestructiveMigration()` for the new version range
- All `ALTER TABLE` statements must include `NOT NULL DEFAULT` for new non-nullable columns
- Foreign key constraints must be maintained
- Always generate tests for: (a) specific migration, (b) data preservation, (c) full DB open
- Run the build after changes to catch annotation processor errors early

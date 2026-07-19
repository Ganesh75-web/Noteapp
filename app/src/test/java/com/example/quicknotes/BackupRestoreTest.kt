package com.example.quicknotes

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quicknotes.backup.BackupException
import com.example.quicknotes.backup.BackupManager
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDatabase
import com.example.quicknotes.data.Section
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config

@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class BackupRestoreTest {

    private lateinit var database: NoteDatabase
    private lateinit var sectionRepository: SectionRepository
    private lateinit var noteRepository: NoteRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NoteDatabase::class.java
        ).allowMainThreadQueries().build()

        sectionRepository = SectionRepository(database.sectionDao())
        noteRepository = NoteRepository(database.noteDao())
        backupManager = BackupManager(sectionRepository, noteRepository)
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun roundTrip_emptyDatabase() = runTest {
        val exportData = backupManager.export()
        assertTrue(exportData.json.contains("\"schemaVersion\": 1"))
        assertEquals(0, exportData.sections)
        assertEquals(0, exportData.notes)

        // Import empty backup is a no-op
        val result = backupManager.import(exportData.json)
        assertEquals(0, result.sectionsImported)
        assertEquals(0, result.notesImported)
        assertEquals(0, result.sectionsSkipped)
        assertEquals(0, result.notesSkipped)
    }

    @Test
    fun roundTrip_notesWithoutSections() = runTest {
        noteRepository.insertNote(Note(content = "Note A", rating = 5, sectionId = null))
        noteRepository.insertNote(Note(content = "Note B", rating = 3, sectionId = null))
        noteRepository.insertNote(Note(content = "Note C", rating = 1, sectionId = null))

        val exportData = backupManager.export()
        assertEquals(0, exportData.sections)
        assertEquals(3, exportData.notes)

        // Clear database and re-import
        database.noteDao().deleteNote(
            noteRepository.getAllNotesForExport()[0].copy(isDeleted = false)
        )
        // Just delete all notes
        for (note in noteRepository.getAllNotesForExport()) {
            noteRepository.deleteNote(note)
        }

        val result = backupManager.import(exportData.json)
        assertEquals(0, result.sectionsImported)
        assertEquals(3, result.notesImported)
        assertEquals(0, result.notesSkipped)

        // Verify data restored
        val restored = noteRepository.getAllNotesForExport()
        assertEquals(3, restored.size)
        assertTrue(restored.any { it.content == "Note A" && it.rating == 5 })
        assertTrue(restored.any { it.content == "Note B" && it.rating == 3 })
        assertTrue(restored.any { it.content == "Note C" && it.rating == 1 })
    }

    @Test
    fun roundTrip_sectionsAndNotes() = runTest {
        val sectionId = sectionRepository.insertSection(Section(title = "Work"))
        noteRepository.insertNote(Note(content = "Task 1", rating = 5, sectionId = sectionId))
        noteRepository.insertNote(Note(content = "Task 2", rating = 3, sectionId = sectionId))
        noteRepository.insertNote(Note(content = "Quick note", rating = 1, sectionId = null))

        val exportData = backupManager.export()
        assertEquals(1, exportData.sections)
        assertEquals(3, exportData.notes)

        // Verify export structure
        val json = exportData.json
        assertTrue(json.contains("\"schemaVersion\": 1"))
        assertTrue(json.contains("\"appVersion\": \"1.0\""))
        assertTrue(json.contains("\"exportedAt\":"))
        assertTrue(json.contains("Work"))
        assertTrue(json.contains("Task 1"))
        assertTrue(json.contains("Quick note"))

        // Import (appends — notes get new IDs, sections get new IDs)
        val result = backupManager.import(exportData.json)
        assertEquals(1, result.sectionsImported)
        assertEquals(3, result.notesImported)

        // Verify total counts
        val allSections = sectionRepository.getAllSectionsForExport()
        assertEquals(2, allSections.size) // Original + imported

        val allNotes = noteRepository.getAllNotesForExport()
        assertEquals(6, allNotes.size) // Original 3 + imported 3
    }

    @Test
    fun roundTrip_nestedSections() = runTest {
        val parentId = sectionRepository.insertSection(Section(title = "Parent"))
        val childId = sectionRepository.insertSection(Section(title = "Child", parentSectionId = parentId))
        val grandchildId = sectionRepository.insertSection(Section(title = "Grandchild", parentSectionId = childId))
        noteRepository.insertNote(Note(content = "Deep note", rating = 5, sectionId = grandchildId))

        val exportData = backupManager.export()
        assertEquals(3, exportData.sections)
        assertEquals(1, exportData.notes)

        val result = backupManager.import(exportData.json)
        assertEquals(3, result.sectionsImported)
        assertEquals(1, result.notesImported)
        assertEquals(0, result.sectionsSkipped)
        assertEquals(0, result.notesSkipped)

        // Verify hierarchy restored — find the imported parent
        val allSections = sectionRepository.getAllSectionsForExport()
        val importedParent = allSections.find { it.title == "Parent" && it.id != parentId }
        assertNotNull(importedParent)
        val importedChild = allSections.find { it.title == "Child" && it.id != childId }
        assertNotNull(importedChild)
        assertEquals(importedParent!!.id, importedChild!!.parentSectionId)

        val importedGrandchild = allSections.find { it.title == "Grandchild" && it.id != grandchildId }
        assertNotNull(importedGrandchild)
        assertEquals(importedChild.id, importedGrandchild!!.parentSectionId)

        // Note should be in the imported grandchild section
        val notesInImportedGrandchild = noteRepository.getNotesBySection(importedGrandchild.id).first()
        assertEquals(1, notesInImportedGrandchild.size)
        assertEquals("Deep note", notesInImportedGrandchild[0].content)
    }

    @Test
    fun import_rejectsWrongSchemaVersion() = runTest {
        val badJson = """
            {
              "schemaVersion": 99,
              "appVersion": "0.1",
              "exportedAt": 1000000,
              "sections": [],
              "notes": []
            }
        """.trimIndent()

        try {
            backupManager.import(badJson)
            fail("Should have thrown BackupException")
        } catch (e: BackupException) {
            assertTrue(e.message!!.contains("Unsupported schema version"))
        }
    }

    @Test
    fun import_handlesCorruptedJson() = runTest {
        try {
            backupManager.import("this is not json at all {{{")
            fail("Should have thrown an exception")
        } catch (e: Exception) {
            // Expected — any exception is fine
        }
    }

    @Test
    fun import_skipsSoftDeletedNotes() = runTest {
        val sectionId = sectionRepository.insertSection(Section(title = "Work"))
        noteRepository.insertNote(Note(content = "Active note", rating = 5, sectionId = sectionId))
        val deletedNote = Note(content = "Deleted note", rating = 1, sectionId = sectionId, isDeleted = true)
        noteRepository.insertNote(deletedNote)

        val exportData = backupManager.export()
        // Export includes isDeleted=false notes only
        assertEquals(1, exportData.notes) // Only active note exported

        val result = backupManager.import(exportData.json)
        assertEquals(1, result.notesImported)
        assertEquals(0, result.notesSkipped)
    }

    @Test
    fun import_skipsBlankTitleSections() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [
                {"id": 1, "title": "", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "title": "Valid", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000}
              ],
              "notes": []
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(1, result.sectionsImported)
        assertEquals(1, result.sectionsSkipped)
        assertEquals(1, result.sectionsSkippedBlankTitle)
        assertEquals(0, result.sectionsSkippedOrphaned)

        val sections = sectionRepository.getAllSectionsForExport()
        assertEquals(1, sections.size)
        assertEquals("Valid", sections[0].title)
    }

    @Test
    fun import_skipsBlankContentNotes() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [],
              "notes": [
                {"id": 1, "content": "", "rating": 1, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "content": "Valid note", "rating": 3, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000}
              ]
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(1, result.notesImported)
        assertEquals(1, result.notesSkipped)
        assertEquals(1, result.notesSkippedBlankContent)
    }

    @Test
    fun export_preservesTimestamps() = runTest {
        val createdAt = 1700000000000L
        val updatedAt = 1700000099999L
        sectionRepository.insertSection(
            Section(title = "Timestamped", createdAt = createdAt, updatedAt = updatedAt)
        )

        val exportData = backupManager.export()
        assertTrue(exportData.json.contains(createdAt.toString()))
        assertTrue(exportData.json.contains(updatedAt.toString()))

        backupManager.import(exportData.json)
        val sections = sectionRepository.getAllSectionsForExport()
        val imported = sections.find { it.title == "Timestamped" && it.id != 1L }
        assertNotNull(imported)
        assertEquals(createdAt, imported!!.createdAt)
        assertEquals(updatedAt, imported.updatedAt)
    }

    @Test
    fun import_coercesRatingToValidRange() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [],
              "notes": [
                {"id": 1, "content": "High", "rating": 99, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "content": "Low", "rating": -5, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000}
              ]
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(2, result.notesImported)
        assertEquals(2, result.ratingsCoerced)

        val notes = noteRepository.getAllNotesForExport()
        val high = notes.find { it.content == "High" }!!
        assertEquals(5, high.rating) // Coerced from 99 to 5
        val low = notes.find { it.content == "Low" }!!
        assertEquals(1, low.rating) // Coerced from -5 to 1
    }

    // --- Partial-success reporting tests ---

    @Test
    fun import_reportsRatingCoercionCount() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [],
              "notes": [
                {"id": 1, "content": "Normal", "rating": 3, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "content": "Too high", "rating": 99, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 3, "content": "Too low", "rating": -1, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 4, "content": "Also high", "rating": 10, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000}
              ]
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(4, result.notesImported)
        assertEquals(3, result.ratingsCoerced)
    }

    @Test
    fun import_reportsSkipReasonBreakdown() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [
                {"id": 1, "title": "", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "title": "Valid", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000}
              ],
              "notes": [
                {"id": 1, "content": "", "rating": 3, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "content": "Good note", "rating": 5, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 3, "content": "Deleted", "rating": 1, "sectionId": null, "isDeleted": true, "createdAt": 1000, "updatedAt": 1000},
                {"id": 4, "content": "Orphan note", "rating": 2, "sectionId": 999, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000}
              ]
            }
        """.trimIndent()

        val result = backupManager.import(json)
        // Sections: 1 imported (Valid), 1 skipped (blank title)
        assertEquals(1, result.sectionsImported)
        assertEquals(1, result.sectionsSkipped)
        assertEquals(1, result.sectionsSkippedBlankTitle)
        assertEquals(0, result.sectionsSkippedOrphaned)

        // Notes: 1 imported (Good note), 3 skipped
        assertEquals(1, result.notesImported)
        assertEquals(3, result.notesSkipped)
        assertEquals(1, result.notesSkippedBlankContent)
        assertEquals(1, result.notesSkippedDeleted)
        assertEquals(1, result.notesSkippedOrphaned)
    }

    @Test
    fun import_reportsOrphanedSectionsWhenParentSkipped() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [
                {"id": 1, "title": "", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "title": "Child of blank", "parentSectionId": 1, "createdAt": 1000, "updatedAt": 1000}
              ],
              "notes": []
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(0, result.sectionsImported)
        assertEquals(1, result.sectionsSkippedBlankTitle)
        assertEquals(1, result.sectionsSkippedOrphaned)
        assertTrue(result.hasSkipped)
    }

    @Test
    fun import_reportsSchemaVersionAndAppVersion() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "2.5",
              "exportedAt": 1000000,
              "sections": [],
              "notes": []
            }
        """.trimIndent()

        val result = backupManager.import(json)
        assertEquals(1, result.schemaVersion)
        assertEquals("2.5", result.appVersion)
        assertEquals("append", result.conflictBehavior)
    }

    @Test
    fun export_reportsFileSizeAndVersion() = runTest {
        noteRepository.insertNote(Note(content = "A note with some content", rating = 5, sectionId = null))

        val exportData = backupManager.export()
        assertTrue(exportData.fileSizeBytes > 0)
        assertTrue(exportData.fileSizeFormatted.isNotEmpty())
        assertEquals(1, exportData.schemaVersion)
        assertEquals("1.0", exportData.appVersion)
        assertTrue(exportData.exportedAt > 0)
    }

    @Test
    fun import_mixedPartialSuccess_allFieldsReported() = runTest {
        val json = """
            {
              "schemaVersion": 1,
              "appVersion": "1.0",
              "exportedAt": 1000000,
              "sections": [
                {"id": 1, "title": "Keep", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "title": "", "parentSectionId": null, "createdAt": 1000, "updatedAt": 1000}
              ],
              "notes": [
                {"id": 1, "content": "Import me", "rating": 5, "sectionId": 1, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 2, "content": "", "rating": 1, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000},
                {"id": 3, "content": "Gone", "rating": 1, "sectionId": null, "isDeleted": true, "createdAt": 1000, "updatedAt": 1000},
                {"id": 4, "content": "High rating", "rating": 100, "sectionId": null, "isDeleted": false, "createdAt": 1000, "updatedAt": 1000}
              ]
            }
        """.trimIndent()

        val result = backupManager.import(json)
        // 1 section imported, 1 skipped (blank)
        assertEquals(1, result.sectionsImported)
        assertEquals(1, result.sectionsSkippedBlankTitle)

        // 2 notes imported (Import me, High rating), 2 skipped
        assertEquals(2, result.notesImported)
        assertEquals(1, result.notesSkippedBlankContent)
        assertEquals(1, result.notesSkippedDeleted)

        // 1 rating coerced
        assertEquals(1, result.ratingsCoerced)

        // Totals match
        assertEquals(result.sectionsSkipped, result.sectionsSkippedBlankTitle + result.sectionsSkippedOrphaned)
        assertEquals(result.notesSkipped, result.notesSkippedBlankContent + result.notesSkippedOrphaned + result.notesSkippedDeleted)
    }
}

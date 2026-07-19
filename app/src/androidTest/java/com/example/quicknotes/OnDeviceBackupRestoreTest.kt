package com.example.quicknotes

import androidx.room.Room
import androidx.test.ext.junit.runners.AndroidJUnit4
import androidx.test.platform.app.InstrumentationRegistry
import com.example.quicknotes.backup.BackupManager
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDatabase
import com.example.quicknotes.data.Section
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import kotlinx.coroutines.runBlocking
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith

/**
 * On-device instrumented test for the complete backup/restore flow.
 * Runs on a real Android emulator/device with actual Room + SQLite.
 * This is the manual backup/restore scenario executed programmatically.
 */
@RunWith(AndroidJUnit4::class)
class OnDeviceBackupRestoreTest {

    private lateinit var db: NoteDatabase
    private lateinit var sectionRepo: SectionRepository
    private lateinit var noteRepo: NoteRepository
    private lateinit var backupManager: BackupManager

    @Before
    fun setup() {
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        db = Room.inMemoryDatabaseBuilder(context, NoteDatabase::class.java)
            .allowMainThreadQueries()
            .build()
        sectionRepo = SectionRepository(db.sectionDao())
        noteRepo = NoteRepository(db.noteDao())
        backupManager = BackupManager(sectionRepo, noteRepo)
    }

    @After
    fun teardown() {
        db.close()
    }

    @Test
    fun fullBackupRestoreCycle_multipleSectionsAndNotes() = runBlocking {
        // === STEP 1: Create test data (simulating user creating sections and notes) ===
        val workSectionId = sectionRepo.insertSection(Section(
            title = "Work", parentSectionId = null,
            createdAt = 1747497600000, updatedAt = 1747497600000
        ))
        val personalSectionId = sectionRepo.insertSection(Section(
            title = "Personal", parentSectionId = null,
            createdAt = 1747497700000, updatedAt = 1747497700000
        ))
        val projectsSectionId = sectionRepo.insertSection(Section(
            title = "Projects", parentSectionId = personalSectionId,
            createdAt = 1747497800000, updatedAt = 1747497800000
        ))

        noteRepo.insertNote(Note(
            content = "Team meeting at 3pm", rating = 4, sectionId = workSectionId,
            createdAt = 1747497900000, updatedAt = 1747497900000
        ))
        noteRepo.insertNote(Note(
            content = "Review PR for v2 release", rating = 5, sectionId = workSectionId,
            createdAt = 1747498100000, updatedAt = 1747498100000
        ))
        noteRepo.insertNote(Note(
            content = "Buy groceries", rating = 2, sectionId = personalSectionId,
            createdAt = 1747498000000, updatedAt = 1747498000000
        ))
        noteRepo.insertNote(Note(
            content = "Build new dashboard feature", rating = 3, sectionId = projectsSectionId,
            createdAt = 1747498200000, updatedAt = 1747498200000
        ))
        // Unfiled note (no section)
        noteRepo.insertNote(Note(
            content = "Quick reminder", rating = 1, sectionId = null,
            createdAt = 1747498300000, updatedAt = 1747498300000
        ))

        // === STEP 2: Export backup (simulating user tapping Export) ===
        val exportData = backupManager.export()

        // Verify export contents
        assertEquals("Should export 3 sections", 3, exportData.sections)
        assertEquals("Should export 5 notes", 5, exportData.notes)
        assertEquals("Schema version should be 1", BackupManager.SCHEMA_VERSION, exportData.schemaVersion)
        assertEquals("App version should be 1.0", BackupManager.APP_VERSION, exportData.appVersion)
        assertTrue("JSON should not be empty", exportData.json.isNotEmpty())
        assertTrue("File size should be > 0", exportData.fileSizeBytes > 0)

        val exportedJson = exportData.json
        println("=== EXPORTED BACKUP (${exportData.fileSizeFormatted}) ===")
        println(exportedJson.take(500))
        println("...\n")

        // === STEP 3: Clear database (simulating fresh install / app data cleared) ===
        db.clearAllTables()

        // Verify database is empty
        val emptySections = sectionRepo.getAllSectionsForExport()
        val emptyNotes = noteRepo.getAllNotesForExport()
        assertTrue("Database should have no sections after clear", emptySections.isEmpty())
        assertTrue("Database should have no notes after clear", emptyNotes.isEmpty())
        println("Database cleared. Sections: ${emptySections.size}, Notes: ${emptyNotes.size}")

        // === STEP 4: Import backup (simulating user tapping Import and selecting the file) ===
        val result = backupManager.import(exportedJson)

        // Verify import results
        assertEquals("Should import 3 sections", 3, result.sectionsImported)
        assertEquals("Should import 5 notes", 5, result.notesImported)
        assertEquals("Should have 0 sections skipped", 0, result.sectionsSkipped)
        assertEquals("Should have 0 notes skipped", 0, result.notesSkipped)
        assertFalse("Should have no skipped items", result.hasSkipped)

        println("=== IMPORT RESULT ===")
        println("Sections imported: ${result.sectionsImported}")
        println("Notes imported: ${result.notesImported}")
        println("Skipped: sections=${result.sectionsSkipped}, notes=${result.notesSkipped}")

        // === STEP 5: Verify data integrity after import ===
        val restoredSections = sectionRepo.getAllSectionsForExport()
        val restoredNotes = noteRepo.getAllNotesForExport()

        assertEquals("Should have 3 sections after restore", 3, restoredSections.size)
        assertEquals("Should have 5 notes after restore", 5, restoredNotes.size)

        // Verify section names survived round-trip
        val sectionTitles = restoredSections.map { it.title }.sorted()
        assertTrue("Should have 'Work' section", sectionTitles.contains("Work"))
        assertTrue("Should have 'Personal' section", sectionTitles.contains("Personal"))
        assertTrue("Should have 'Projects' section", sectionTitles.contains("Projects"))

        // Verify note content survived round-trip
        val noteContents = restoredNotes.map { it.content }.sorted()
        assertTrue("Should have 'Team meeting at 3pm'", noteContents.contains("Team meeting at 3pm"))
        assertTrue("Should have 'Buy groceries'", noteContents.contains("Buy groceries"))
        assertTrue("Should have 'Quick reminder'", noteContents.contains("Quick reminder"))

        // Verify hierarchy survived (Projects should be a child of Personal)
        val personalSection = restoredSections.find { it.title == "Personal" }
        assertNotNull("Personal section should exist", personalSection)
        val projectsSection = restoredSections.find { it.title == "Projects" }
        assertNotNull("Projects section should exist", projectsSection)
        assertNotNull("Projects should have a parent section", projectsSection!!.parentSectionId)
        assertEquals("Projects parent should be Personal", personalSection!!.id, projectsSection.parentSectionId)

        // Verify ratings survived
        val restoredWorkNotes = restoredNotes.filter {
            it.sectionId == restoredSections.find { s -> s.title == "Work" }!!.id
        }
        assertEquals("Work section should have 2 notes", 2, restoredWorkNotes.size)
        val ratings = restoredWorkNotes.map { it.rating }.sorted()
        assertEquals("Work notes should have ratings 4 and 5", listOf(4, 5), ratings)

        // Verify unfiled note survived
        val unfiledNotes = restoredNotes.filter { it.sectionId == null }
        assertEquals("Should have 1 unfiled note", 1, unfiledNotes.size)
        assertEquals("Unfiled note content", "Quick reminder", unfiledNotes[0].content)

        println("=== DATA INTEGRITY VERIFIED ===")
        println("All sections, notes, hierarchy, ratings, and unfiled notes match.")
    }

    @Test
    fun backupRestore_withSoftDeletedNotes() = runBlocking {
        // Create a section and two notes
        val sectionId = sectionRepo.insertSection(Section(title = "Test Section"))
        noteRepo.insertNote(Note(content = "Active note", rating = 3, sectionId = sectionId))
        val deletedNoteId = noteRepo.insertNote(Note(content = "Deleted note", rating = 2, sectionId = sectionId))

        // Soft delete one note
        noteRepo.softDeleteNote(deletedNoteId)

        // Export - should only include non-deleted notes
        val exportData = backupManager.export()
        assertEquals("Should export 1 section", 1, exportData.sections)
        assertEquals("Should export 1 non-deleted note", 1, exportData.notes)

        // Verify exported JSON doesn't contain the deleted note
        assertFalse("JSON should not contain 'Deleted note'", exportData.json.contains("Deleted note"))
        assertTrue("JSON should contain 'Active note'", exportData.json.contains("Active note"))

        // Clear and import
        db.clearAllTables()
        val result = backupManager.import(exportData.json)

        assertEquals("Should import 1 section", 1, result.sectionsImported)
        assertEquals("Should import 1 note", 1, result.notesImported)

        // Verify only active note was restored
        val restoredNotes = noteRepo.getAllNotesForExport()
        assertEquals("Should have 1 note after restore", 1, restoredNotes.size)
        assertEquals("Note should be 'Active note'", "Active note", restoredNotes[0].content)

        println("=== SOFT DELETE VERIFIED ===")
        println("Deleted notes excluded from export and not restored on import.")
    }

    @Test
    fun backupRestore_emptyDatabase() = runBlocking {
        // Export empty database
        val exportData = backupManager.export()
        assertEquals("Should export 0 sections", 0, exportData.sections)
        assertEquals("Should export 0 notes", 0, exportData.notes)
        assertTrue("JSON should still be valid", exportData.json.isNotEmpty())

        // Clear (already empty) and import
        db.clearAllTables()
        val result = backupManager.import(exportData.json)
        assertEquals("Should import 0 sections", 0, result.sectionsImported)
        assertEquals("Should import 0 notes", 0, result.notesImported)

        println("=== EMPTY DATABASE ROUND-TRIP VERIFIED ===")
    }

    @Test
    fun appLaunchesAndDatabaseAccessible() = runBlocking {
        // Verify the database is accessible on device
        val context = InstrumentationRegistry.getInstrumentation().targetContext
        assertNotNull("Context should be available", context)
        assertEquals("App package", "com.example.quicknotes", context.packageName)

        // Verify Room database works
        val sectionId = sectionRepo.insertSection(Section(title = "Test"))
        assertTrue("Section ID should be > 0", sectionId > 0)

        val noteId = noteRepo.insertNote(Note(content = "Test note", rating = 3, sectionId = sectionId))
        assertTrue("Note ID should be > 0", noteId > 0)

        // Verify data is queryable
        val sections = sectionRepo.getAllSectionsForExport()
        assertEquals("Should have 1 section", 1, sections.size)
        assertEquals("Section title", "Test", sections[0].title)

        val notes = noteRepo.getAllNotesForExport()
        assertEquals("Should have 1 note", 1, notes.size)
        assertEquals("Note content", "Test note", notes[0].content)

        println("=== ON-DEVICE DATABASE VERIFIED ===")
        println("Room database accessible, CRUD operations work on real device/emulator.")
    }
}

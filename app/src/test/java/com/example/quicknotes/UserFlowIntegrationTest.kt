package com.example.quicknotes

import android.app.Application
import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDatabase
import com.example.quicknotes.data.Section
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.viewmodel.SectionViewModel
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.UnconfinedTestDispatcher
import kotlinx.coroutines.test.resetMain
import kotlinx.coroutines.test.runTest
import kotlinx.coroutines.test.setMain
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.io.File

@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class UserFlowIntegrationTest {

    private lateinit var database: NoteDatabase
    private lateinit var noteRepository: NoteRepository
    private lateinit var sectionRepository: SectionRepository
    private lateinit var noteViewModel: NoteViewModel
    private lateinit var sectionViewModel: SectionViewModel

    @Before
    fun setup() {
        Dispatchers.setMain(UnconfinedTestDispatcher())

        val context = ApplicationProvider.getApplicationContext<Application>()
        database = Room.inMemoryDatabaseBuilder(
            context,
            NoteDatabase::class.java
        ).allowMainThreadQueries().build()

        noteRepository = NoteRepository(database.noteDao())
        sectionRepository = SectionRepository(database.sectionDao())
        noteViewModel = NoteViewModel(context, noteRepository, sectionRepository)
        sectionViewModel = SectionViewModel(sectionRepository)
    }

    @After
    fun teardown() {
        Dispatchers.resetMain()
        database.close()
    }

    // --- Flow 1: Create Note ---
    @Test
    fun createNote_withoutSection_appearsInNotesWithoutSection() = runTest {
        noteViewModel.addNoteToMainPage("My first note", 3)

        val notes = noteViewModel.notesWithoutSection.first()
        assertEquals(1, notes.size)
        assertEquals("My first note", notes[0].content)
        assertEquals(3, notes[0].rating)
    }

    @Test
    fun createNote_inSection_appearsInSection() = runTest {
        val sectionId = database.sectionDao().insertSection(Section(title = "Work"))
        noteViewModel.setCurrentSection(sectionId)
        noteViewModel.addNote("Work task", 5)

        val notes = noteViewModel.notes.first()
        assertEquals(1, notes.size)
        assertEquals("Work task", notes[0].content)
        assertEquals(5, notes[0].rating)
    }

    @Test
    fun editNote_updatesContentAndRating() = runTest {
        noteViewModel.addNoteToMainPage("Original", 2)

        val original = noteViewModel.notesWithoutSection.first().first()
        noteViewModel.updateNote(original.copy(content = "Updated", rating = 5))

        val updated = noteViewModel.notesWithoutSection.first().first()
        assertEquals("Updated", updated.content)
        assertEquals(5, updated.rating)
    }

    // --- Flow 2: Search ---
    @Test
    fun searchNotes_filtersByContent() = runTest {
        noteRepository.insertNote(Note(content = "Buy groceries", rating = 3, sectionId = null))
        noteRepository.insertNote(Note(content = "Meeting notes", rating = 2, sectionId = null))
        noteRepository.insertNote(Note(content = "Buy milk", rating = 1, sectionId = null))

        val results = noteRepository.searchNotes("buy").first()
        assertEquals(2, results.size)
        assertTrue(results.all { it.content.contains("Buy", ignoreCase = true) })
    }

    @Test
    fun searchNotesInSection_filtersCorrectly() = runTest {
        val sectionId = database.sectionDao().insertSection(Section(title = "Work"))
        noteViewModel.addNote("Work task", 3, sectionId)
        noteViewModel.addNote("Work meeting", 2, sectionId)
        noteViewModel.addNoteToMainPage("Personal task", 1)

        noteViewModel.setCurrentSection(sectionId)
        noteViewModel.setSearchQuery("task")

        val results = noteViewModel.notes.first()
        assertEquals(1, results.size)
        assertEquals("Work task", results[0].content)
    }

    @Test
    fun clearSearchQuery_showsAllNotesInSection() = runTest {
        val sectionId = database.sectionDao().insertSection(Section(title = "Work"))
        noteRepository.insertNote(Note(content = "Meeting agenda", rating = 3, sectionId = sectionId))
        noteRepository.insertNote(Note(content = "Weekly report", rating = 2, sectionId = sectionId))

        // Search via DAO directly — "agenda" only matches first note
        val searchResults = noteRepository.searchNotesBySection(sectionId, "agenda").first()
        assertEquals(1, searchResults.size)
        assertEquals("Meeting agenda", searchResults[0].content)

        // All notes visible without search filter
        val allNotes = noteRepository.getNotesBySection(sectionId).first()
        assertEquals(2, allNotes.size)
    }

    // --- Flow 3: Delete + Undo ---
    @Test
    fun softDeleteNote_hidesFromList() = runTest {
        noteViewModel.addNoteToMainPage("To delete", 3)

        val note = noteViewModel.notesWithoutSection.first().first()
        noteViewModel.deleteNote(note)

        val afterDelete = noteViewModel.notesWithoutSection.first()
        assertEquals(0, afterDelete.size)
    }

    @Test
    fun restoreNote_bringsNoteBack() = runTest {
        noteViewModel.addNoteToMainPage("Will restore", 4)

        val note = noteViewModel.notesWithoutSection.first().first()
        noteViewModel.deleteNote(note)
        assertEquals(0, noteViewModel.notesWithoutSection.first().size)

        noteViewModel.restoreNote(note.id)
        val restored = noteViewModel.notesWithoutSection.first()
        assertEquals(1, restored.size)
        assertEquals("Will restore", restored[0].content)
    }

    @Test
    fun permanentDelete_removesForever() = runTest {
        noteViewModel.addNoteToMainPage("Gone forever", 1)

        val note = noteViewModel.notesWithoutSection.first().first()
        noteViewModel.deleteNote(note)
        noteViewModel.permanentDelete(note)

        val dbNote = database.noteDao().getNoteById(note.id)
        assertNull(dbNote)
    }

    // --- Flow 4: JSON Export ---
    @Test
    fun exportNotesToJson_producesValidJson() = runTest {
        noteRepository.insertNote(Note(content = "Export me", rating = 5, sectionId = null))
        noteRepository.insertNote(Note(content = "Me too", rating = 3, sectionId = null))

        val backupManager = com.example.quicknotes.backup.BackupManager(sectionRepository, noteRepository)
        val exportData = backupManager.export()
        assertEquals(2, exportData.notes)

        val content = exportData.json
        assertTrue(content.contains("\"schemaVersion\": 1"))
        assertTrue(content.contains("Export me"))
        assertTrue(content.contains("Me too"))
        assertTrue(content.contains("\"rating\": 5"))
        assertTrue(content.contains("\"rating\": 3"))
    }

    @Test
    fun exportNotesToJson_excludesDeletedNotes() = runTest {
        noteRepository.insertNote(Note(content = "Keep me", rating = 5, sectionId = null))
        noteRepository.insertNote(Note(content = "Delete me", rating = 1, sectionId = null))

        val toDelete = noteRepository.getNoteById(
            noteRepository.getAllNotesForExport().find { it.content == "Delete me" }!!.id
        )!!
        noteRepository.softDeleteNote(toDelete.id)

        val backupManager = com.example.quicknotes.backup.BackupManager(sectionRepository, noteRepository)
        val exportData = backupManager.export()
        assertEquals(1, exportData.notes)
        assertTrue(exportData.json.contains("Keep me"))
        assertFalse(exportData.json.contains("Delete me"))
    }

    // --- Flow 5: Section lifecycle ---
    @Test
    fun createSectionAndNavigate_flow() = runTest {
        sectionViewModel.addSection("Personal")

        val sections = sectionViewModel.sectionsWithNoteCountByParent.first()
        assertEquals(1, sections.size)
        assertEquals("Personal", sections[0].title)
        assertEquals(0, sections[0].noteCount)

        val section = sections[0]
        noteViewModel.setCurrentSection(section.id)
        noteViewModel.addNote("Personal note", 4)

        val notes = noteViewModel.notes.first()
        assertEquals(1, notes.size)

        val updatedSections = sectionViewModel.sectionsWithNoteCountByParent.first()
        assertEquals(1, updatedSections[0].noteCount)
    }

    @Test
    fun deleteSection_cascadesDeletesNotes() = runTest {
        sectionViewModel.addSection("ToDelete")

        val section = sectionViewModel.sectionsWithNoteCountByParent.first().first()
        val sectionEntity = database.sectionDao().getSectionById(section.id)!!

        noteViewModel.setCurrentSection(section.id)
        noteViewModel.addNote("Will be deleted", 3)

        assertEquals(1, noteViewModel.notes.first().size)

        sectionViewModel.deleteSection(sectionEntity)

        val notesAfterDelete = database.noteDao().getNotesBySection(section.id).first()
        assertEquals(0, notesAfterDelete.size)

        val sectionsAfterDelete = sectionViewModel.sectionsWithNoteCountByParent.first()
        assertEquals(0, sectionsAfterDelete.size)
    }
}

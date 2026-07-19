package com.example.quicknotes

import androidx.room.Room
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quicknotes.data.*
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
class NoteDaoTest {
    private lateinit var database: NoteDatabase
    private lateinit var noteDao: NoteDao
    private lateinit var sectionDao: SectionDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NoteDatabase::class.java
        ).allowMainThreadQueries().build()
        noteDao = database.noteDao()
        sectionDao = database.sectionDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertAndGetNoteById() = runTest {
        val note = Note(content = "Test note", rating = 3, sectionId = null)
        val id = noteDao.insertNote(note)
        val retrieved = noteDao.getNoteById(id)
        assertNotNull(retrieved)
        assertEquals("Test note", retrieved?.content)
        assertEquals(3, retrieved?.rating)
    }

    @Test
    fun getNotesWithoutSection() = runTest {
        noteDao.insertNote(Note(content = "Note 1", rating = 2, sectionId = null))
        noteDao.insertNote(Note(content = "Note 2", rating = 4, sectionId = null))
        val notes = noteDao.getNotesWithoutSection().first()
        assertEquals(2, notes.size)
    }

    @Test
    fun getNotesBySection() = runTest {
        val sectionId = sectionDao.insertSection(Section(title = "Test Section"))
        noteDao.insertNote(Note(content = "InSection", rating = 3, sectionId = sectionId))
        noteDao.insertNote(Note(content = "NoSection", rating = 1, sectionId = null))

        val sectionNotes = noteDao.getNotesBySection(sectionId).first()
        assertEquals(1, sectionNotes.size)
        assertEquals("InSection", sectionNotes[0].content)
    }

    @Test
    fun getNotesSortedByRating() = runTest {
        noteDao.insertNote(Note(content = "Low", rating = 1, sectionId = null))
        noteDao.insertNote(Note(content = "High", rating = 5, sectionId = null))
        noteDao.insertNote(Note(content = "Mid", rating = 3, sectionId = null))

        val sorted = noteDao.getNotesWithoutSectionSortedByRating().first()
        assertEquals(5, sorted[0].rating)
        assertEquals(3, sorted[1].rating)
        assertEquals(1, sorted[2].rating)
    }

    @Test
    fun updateNote() = runTest {
        val id = noteDao.insertNote(Note(content = "Original", rating = 1, sectionId = null))
        val note = noteDao.getNoteById(id)!!
        noteDao.updateNote(note.copy(content = "Updated", rating = 5))

        val updated = noteDao.getNoteById(id)!!
        assertEquals("Updated", updated.content)
        assertEquals(5, updated.rating)
    }

    @Test
    fun deleteNote() = runTest {
        val id = noteDao.insertNote(Note(content = "ToDelete", rating = 1, sectionId = null))
        val note = noteDao.getNoteById(id)!!
        noteDao.deleteNote(note)

        assertNull(noteDao.getNoteById(id))
    }

    @Test
    fun softDeleteAndRestore() = runTest {
        val id = noteDao.insertNote(Note(content = "SoftDelete", rating = 2, sectionId = null))

        noteDao.softDeleteNote(id)
        val afterSoftDelete = noteDao.getNotesWithoutSection().first()
        assertEquals(0, afterSoftDelete.size)

        noteDao.restoreNote(id)
        val afterRestore = noteDao.getNotesWithoutSection().first()
        assertEquals(1, afterRestore.size)
    }

    @Test
    fun searchNotes() = runTest {
        noteDao.insertNote(Note(content = "Buy groceries", rating = 3, sectionId = null))
        noteDao.insertNote(Note(content = "Meeting notes", rating = 2, sectionId = null))
        noteDao.insertNote(Note(content = "Buy milk", rating = 1, sectionId = null))

        val results = noteDao.searchNotes("buy").first()
        assertEquals(2, results.size)
        assertTrue(results.all { it.content.contains("Buy", ignoreCase = true) })
    }

    @Test
    fun searchNotesBySection() = runTest {
        val sectionId = sectionDao.insertSection(Section(title = "Work"))
        noteDao.insertNote(Note(content = "Work task", rating = 3, sectionId = sectionId))
        noteDao.insertNote(Note(content = "Work meeting", rating = 2, sectionId = sectionId))
        noteDao.insertNote(Note(content = "Personal task", rating = 1, sectionId = null))

        val results = noteDao.searchNotesBySection(sectionId, "task").first()
        assertEquals(1, results.size)
        assertEquals("Work task", results[0].content)
    }

    @Test
    fun notesCascadeDeletedWithSection() = runTest {
        val sectionId = sectionDao.insertSection(Section(title = "ToDelete"))
        noteDao.insertNote(Note(content = "Note1", rating = 1, sectionId = sectionId))
        noteDao.insertNote(Note(content = "Note2", rating = 2, sectionId = sectionId))

        val section = sectionDao.getSectionById(sectionId)!!
        sectionDao.deleteSection(section)

        val notes = noteDao.getNotesBySection(sectionId).first()
        assertEquals(0, notes.size)
    }
}

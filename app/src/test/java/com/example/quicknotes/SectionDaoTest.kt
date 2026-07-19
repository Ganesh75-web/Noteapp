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
class SectionDaoTest {
    private lateinit var database: NoteDatabase
    private lateinit var sectionDao: SectionDao
    private lateinit var noteDao: NoteDao

    @Before
    fun setup() {
        database = Room.inMemoryDatabaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NoteDatabase::class.java
        ).allowMainThreadQueries().build()
        sectionDao = database.sectionDao()
        noteDao = database.noteDao()
    }

    @After
    fun teardown() {
        database.close()
    }

    @Test
    fun insertAndGetSection() = runTest {
        val id = sectionDao.insertSection(Section(title = "Test"))
        val section = sectionDao.getSectionById(id)
        assertNotNull(section)
        assertEquals("Test", section?.title)
    }

    @Test
    fun getRootSections() = runTest {
        sectionDao.insertSection(Section(title = "Root 1", parentSectionId = null))
        sectionDao.insertSection(Section(title = "Root 2", parentSectionId = null))
        val parentId = sectionDao.insertSection(Section(title = "Parent"))
        sectionDao.insertSection(Section(title = "Child", parentSectionId = parentId))

        val rootSections = sectionDao.getSectionsByParent(null).first()
        assertEquals(3, rootSections.size) // Root 1, Root 2, and Parent are all root-level
    }

    @Test
    fun getChildSections() = runTest {
        val parentId = sectionDao.insertSection(Section(title = "Parent"))
        sectionDao.insertSection(Section(title = "Child 1", parentSectionId = parentId))
        sectionDao.insertSection(Section(title = "Child 2", parentSectionId = parentId))

        val children = sectionDao.getSectionsByParent(parentId).first()
        assertEquals(2, children.size)
    }

    @Test
    fun getSectionsWithNoteCount() = runTest {
        val sectionId = sectionDao.insertSection(Section(title = "With Notes"))
        noteDao.insertNote(Note(content = "Note 1", rating = 1, sectionId = sectionId))
        noteDao.insertNote(Note(content = "Note 2", rating = 2, sectionId = sectionId))
        sectionDao.insertSection(Section(title = "Empty"))

        val sections = sectionDao.getSectionsWithNoteCount().first()
        assertEquals(2, sections.size)

        val withNotes = sections.find { it.title == "With Notes" }
        assertEquals(2, withNotes?.noteCount)

        val empty = sections.find { it.title == "Empty" }
        assertEquals(0, empty?.noteCount)
    }

    @Test
    fun updateSection() = runTest {
        val id = sectionDao.insertSection(Section(title = "Original"))
        val section = sectionDao.getSectionById(id)!!
        sectionDao.updateSection(section.copy(title = "Updated"))

        val updated = sectionDao.getSectionById(id)!!
        assertEquals("Updated", updated.title)
    }

    @Test
    fun deleteSection() = runTest {
        val id = sectionDao.insertSection(Section(title = "ToDelete"))
        val section = sectionDao.getSectionById(id)!!
        sectionDao.deleteSection(section)

        assertNull(sectionDao.getSectionById(id))
    }

    @Test
    fun cascadeDeleteRemovesChildSections() = runTest {
        val parentId = sectionDao.insertSection(Section(title = "Parent"))
        sectionDao.insertSection(Section(title = "Child", parentSectionId = parentId))

        val parent = sectionDao.getSectionById(parentId)!!
        sectionDao.deleteSection(parent)

        val allSections = sectionDao.getAllSections().first()
        assertEquals(0, allSections.size)
    }

    @Test
    fun getChildSectionCount() = runTest {
        val parentId = sectionDao.insertSection(Section(title = "Parent"))
        sectionDao.insertSection(Section(title = "Child 1", parentSectionId = parentId))
        sectionDao.insertSection(Section(title = "Child 2", parentSectionId = parentId))

        val count = sectionDao.getChildSectionCount(parentId)
        assertEquals(2, count)
    }

    @Test
    fun getNoteCountInSection() = runTest {
        val sectionId = sectionDao.insertSection(Section(title = "Section"))
        noteDao.insertNote(Note(content = "1", rating = 1, sectionId = sectionId))
        noteDao.insertNote(Note(content = "2", rating = 2, sectionId = sectionId))
        noteDao.insertNote(Note(content = "3", rating = 3, sectionId = sectionId))

        val count = sectionDao.getNoteCountInSection(sectionId)
        assertEquals(3, count)
    }

    @Test
    fun emptyTitleValidation() = runTest {
        val id = sectionDao.insertSection(Section(title = ""))
        val section = sectionDao.getSectionById(id)
        assertNotNull(section)
        assertEquals("", section?.title)
    }
}

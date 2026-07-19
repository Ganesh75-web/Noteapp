package com.example.quicknotes.repository

import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionDao
import com.example.quicknotes.data.SectionWithNoteCount
import kotlinx.coroutines.flow.Flow

class SectionRepository(private val sectionDao: SectionDao) {

    fun getAllSections(): Flow<List<Section>> {
        return sectionDao.getAllSections()
    }

    fun getSectionsByParent(parentSectionId: Long?): Flow<List<Section>> {
        return sectionDao.getSectionsByParent(parentSectionId)
    }

    suspend fun getSectionById(id: Long): Section? {
        return sectionDao.getSectionById(id)
    }

    fun getSectionsWithNoteCountByParent(parentSectionId: Long?): Flow<List<SectionWithNoteCount>> {
        return sectionDao.getSectionsWithNoteCountByParent(parentSectionId)
    }

    fun getSectionsWithNoteCount(): Flow<List<SectionWithNoteCount>> {
        return sectionDao.getSectionsWithNoteCount()
    }

    suspend fun insertSection(section: Section): Long {
        return sectionDao.insertSection(section)
    }

    suspend fun updateSection(section: Section) {
        sectionDao.updateSection(section)
    }

    suspend fun deleteSection(section: Section) {
        sectionDao.deleteSection(section)
    }

    suspend fun getChildSectionCount(sectionId: Long): Int {
        return sectionDao.getChildSectionCount(sectionId)
    }

    suspend fun getNoteCountInSection(sectionId: Long): Int {
        return sectionDao.getNoteCountInSection(sectionId)
    }

    suspend fun getAllSectionsForExport(): List<Section> {
        return sectionDao.getAllSectionsForExport()
    }
}

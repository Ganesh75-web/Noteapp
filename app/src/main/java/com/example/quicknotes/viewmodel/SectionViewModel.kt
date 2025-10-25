package com.example.quicknotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.launch

class SectionViewModel(
    private val sectionDao: SectionDao
) : ViewModel() {
    
    val sections: Flow<List<Section>> = sectionDao.getAllSections()
    val sectionsWithNoteCount: Flow<List<com.example.quicknotes.data.SectionWithNoteCount>> = sectionDao.getSectionsWithNoteCount()
    
    fun addSection(title: String) {
        viewModelScope.launch {
            val section = Section(
                title = title,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            sectionDao.insertSection(section)
        }
    }
    
    fun updateSection(section: Section) {
        viewModelScope.launch {
            val updatedSection = section.copy(
                updatedAt = System.currentTimeMillis()
            )
            sectionDao.updateSection(updatedSection)
        }
    }
    
    fun deleteSection(section: Section) {
        viewModelScope.launch {
            sectionDao.deleteSection(section)
        }
    }
}

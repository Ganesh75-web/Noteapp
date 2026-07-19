package com.example.quicknotes.viewmodel

import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionWithNoteCount
import com.example.quicknotes.repository.SectionRepository
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi

class SectionViewModel(
    private val repository: SectionRepository
) : ViewModel() {

    private val _currentParentSectionId = MutableStateFlow<Long?>(null)
    val currentParentSectionId: StateFlow<Long?> = _currentParentSectionId.asStateFlow()

    val sections: Flow<List<Section>> = repository.getAllSections()

    @OptIn(ExperimentalCoroutinesApi::class)
    val sectionsByParent: Flow<List<Section>> = _currentParentSectionId.flatMapLatest { parentSectionId ->
        repository.getSectionsByParent(parentSectionId)
    }

    val sectionsWithNoteCount: Flow<List<SectionWithNoteCount>> = repository.getSectionsWithNoteCount()

    @OptIn(ExperimentalCoroutinesApi::class)
    val sectionsWithNoteCountByParent: Flow<List<SectionWithNoteCount>> = _currentParentSectionId.flatMapLatest { parentSectionId ->
        repository.getSectionsWithNoteCountByParent(parentSectionId)
    }

    fun setCurrentParentSection(parentSectionId: Long?) {
        _currentParentSectionId.value = parentSectionId
    }

    fun addSection(title: String, parentSectionId: Long? = null) {
        viewModelScope.launch {
            if (title.trim().isEmpty()) return@launch

            parentSectionId?.let { parentId ->
                val parentSection = repository.getSectionById(parentId)
                if (parentSection == null) return@launch
            }

            val section = Section(
                title = title.trim(),
                parentSectionId = parentSectionId,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.insertSection(section)
        }
    }

    fun updateSection(section: Section) {
        viewModelScope.launch {
            val updatedSection = section.copy(
                updatedAt = System.currentTimeMillis()
            )
            repository.updateSection(updatedSection)
        }
    }

    fun deleteSection(section: Section) {
        viewModelScope.launch {
            repository.deleteSection(section)
        }
    }
}

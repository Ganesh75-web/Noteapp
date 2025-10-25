package com.example.quicknotes.viewmodel

import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import androidx.lifecycle.ViewModel
import androidx.lifecycle.viewModelScope
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch

class NoteViewModel(
    private val noteDao: NoteDao,
    private val context: Context
) : ViewModel() {
    
    private val _currentSectionId = MutableStateFlow<Long?>(null)
    val currentSectionId: StateFlow<Long?> = _currentSectionId.asStateFlow()
    
    private val _sortByRating = MutableStateFlow(false)
    val sortByRating: StateFlow<Boolean> = _sortByRating.asStateFlow()
    
    // Notes list that changes based on current section and sort preference
    val notes: Flow<List<Note>> = _currentSectionId.flatMapLatest { sectionId ->
        if (sectionId == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            _sortByRating.flatMapLatest { sortByRating ->
                if (sortByRating) {
                    noteDao.getNotesBySectionSortedByRating(sectionId)
                } else {
                    noteDao.getNotesBySection(sectionId)
                }
            }
        }
    }
    
    fun setCurrentSection(sectionId: Long?) {
        _currentSectionId.value = sectionId
    }
    
    fun addNote(content: String, rating: Int = 1) {
        viewModelScope.launch {
            val currentSection = _currentSectionId.value
            if (currentSection != null) {
                val note = Note(
                    content = content,
                    rating = rating,
                    sectionId = currentSection,
                    createdAt = System.currentTimeMillis(),
                    updatedAt = System.currentTimeMillis()
                )
                noteDao.insertNote(note)
            }
        }
    }
    
    fun updateNote(note: Note) {
        viewModelScope.launch {
            val updatedNote = note.copy(
                updatedAt = System.currentTimeMillis()
            )
            noteDao.updateNote(updatedNote)
        }
    }
    
    fun updateNoteRating(noteId: Long, rating: Int) {
        viewModelScope.launch {
            noteDao.getNoteById(noteId)?.let { note ->
                val updatedNote = note.copy(
                    rating = rating,
                    updatedAt = System.currentTimeMillis()
                )
                noteDao.updateNote(updatedNote)
            }
        }
    }
    
    fun deleteNote(note: Note) {
        viewModelScope.launch {
            noteDao.deleteNote(note)
        }
    }
    
    fun toggleSortByRating() {
        _sortByRating.value = !_sortByRating.value
    }
    
    fun copyToClipboard(text: String): Boolean {
        return try {
            val clipboard = context.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Note", text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            false
        }
    }
}

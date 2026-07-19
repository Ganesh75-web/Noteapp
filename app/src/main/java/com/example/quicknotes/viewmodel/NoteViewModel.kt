package com.example.quicknotes.viewmodel

import android.app.Application
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.net.Uri
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.example.quicknotes.backup.BackupManager
import com.example.quicknotes.backup.BackupResult
import com.example.quicknotes.backup.ExportData
import com.example.quicknotes.data.Note
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.launch
import kotlinx.coroutines.ExperimentalCoroutinesApi
import org.json.JSONArray
import org.json.JSONObject
import java.io.File

class NoteViewModel(
    application: Application,
    private val repository: NoteRepository,
    private val sectionRepository: SectionRepository
) : AndroidViewModel(application) {

    private val backupManager = BackupManager(sectionRepository, repository)

    private val _currentSectionId = MutableStateFlow<Long?>(null)
    val currentSectionId: StateFlow<Long?> = _currentSectionId.asStateFlow()

    private val _sortByRating = MutableStateFlow(false)
    val sortByRating: StateFlow<Boolean> = _sortByRating.asStateFlow()

    private val _searchQuery = MutableStateFlow("")
    val searchQuery: StateFlow<String> = _searchQuery.asStateFlow()

    @OptIn(ExperimentalCoroutinesApi::class)
    val notes: Flow<List<Note>> = combine(
        _currentSectionId,
        _sortByRating,
        _searchQuery
    ) { sectionId, sortByRating, query ->
        Triple(sectionId, sortByRating, query)
    }.flatMapLatest { (sectionId, sortByRating, query) ->
        if (query.isNotBlank()) {
            if (sectionId != null) {
                repository.searchNotesBySection(sectionId, query.trim())
            } else {
                repository.searchNotes(query.trim())
            }
        } else if (sectionId == null) {
            kotlinx.coroutines.flow.flowOf(emptyList())
        } else {
            if (sortByRating) {
                repository.getNotesBySectionSortedByRating(sectionId)
            } else {
                repository.getNotesBySection(sectionId)
            }
        }
    }

    @OptIn(ExperimentalCoroutinesApi::class)
    val notesWithoutSection: Flow<List<Note>> = _sortByRating.flatMapLatest { sortByRating ->
        if (sortByRating) {
            repository.getNotesWithoutSectionSortedByRating()
        } else {
            repository.getNotesWithoutSection()
        }
    }

    fun setCurrentSection(sectionId: Long?) {
        _currentSectionId.value = sectionId
    }

    fun addNote(content: String, rating: Int = 1, sectionId: Long? = null) {
        viewModelScope.launch {
            val note = Note(
                content = content,
                rating = rating,
                sectionId = sectionId ?: _currentSectionId.value,
                createdAt = System.currentTimeMillis(),
                updatedAt = System.currentTimeMillis()
            )
            repository.insertNote(note)
        }
    }

    fun addNoteToMainPage(content: String, rating: Int = 1) {
        addNote(content, rating, null)
    }

    fun updateNote(note: Note) {
        viewModelScope.launch {
            val updatedNote = note.copy(
                updatedAt = System.currentTimeMillis()
            )
            repository.updateNote(updatedNote)
        }
    }

    fun updateNoteRating(noteId: Long, rating: Int) {
        viewModelScope.launch {
            repository.getNoteById(noteId)?.let { note ->
                val updatedNote = note.copy(
                    rating = rating,
                    updatedAt = System.currentTimeMillis()
                )
                repository.updateNote(updatedNote)
            }
        }
    }

    fun deleteNote(note: Note) {
        viewModelScope.launch {
            repository.softDeleteNote(note.id)
        }
    }

    fun restoreNote(noteId: Long) {
        viewModelScope.launch {
            repository.restoreNote(noteId)
        }
    }

    fun permanentDelete(note: Note) {
        viewModelScope.launch {
            repository.deleteNote(note)
        }
    }

    fun purgeOldDeletedNotes() {
        viewModelScope.launch {
            val cutoff = System.currentTimeMillis() - (7 * 24 * 60 * 60 * 1000L)
            repository.purgeDeletedNotes(cutoff)
        }
    }

    fun toggleSortByRating() {
        _sortByRating.value = !_sortByRating.value
    }

    fun setSearchQuery(query: String) {
        _searchQuery.value = query
    }

    fun exportToJson(callback: (ExportData?) -> Unit) {
        viewModelScope.launch {
            try {
                val exportData = backupManager.export()
                callback(exportData)
            } catch (e: Exception) {
                callback(null)
            }
        }
    }

    fun writeExportToUri(uri: Uri, json: String, callback: (Boolean) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                getApplication<Application>().contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(json.toByteArray(Charsets.UTF_8))
                }
                callback(true)
            } catch (e: Exception) {
                callback(false)
            }
        }
    }

    fun importFromUri(uri: Uri, callback: (result: BackupResult?) -> Unit) {
        viewModelScope.launch(Dispatchers.IO) {
            try {
                val json = getApplication<Application>().contentResolver.openInputStream(uri)?.use { ist ->
                    String(ist.readBytes(), Charsets.UTF_8)
                } ?: throw Exception("Cannot read file")

                val result = backupManager.import(json)
                callback(result)
            } catch (e: Exception) {
                callback(null)
            }
        }
    }

    fun copyToClipboard(text: String): Boolean {
        return try {
            val clipboard = getApplication<Application>().getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
            val clip = ClipData.newPlainText("Note", text)
            clipboard.setPrimaryClip(clip)
            true
        } catch (e: Exception) {
            false
        }
    }
}

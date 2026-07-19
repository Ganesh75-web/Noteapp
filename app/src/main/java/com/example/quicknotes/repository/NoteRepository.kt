package com.example.quicknotes.repository

import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDao
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first

class NoteRepository(private val noteDao: NoteDao) {

    fun getNotesBySection(sectionId: Long): Flow<List<Note>> {
        return noteDao.getNotesBySection(sectionId)
    }

    fun getNotesBySectionSortedByRating(sectionId: Long): Flow<List<Note>> {
        return noteDao.getNotesBySectionSortedByRating(sectionId)
    }

    fun getNotesWithoutSection(): Flow<List<Note>> {
        return noteDao.getNotesWithoutSection()
    }

    fun getNotesWithoutSectionSortedByRating(): Flow<List<Note>> {
        return noteDao.getNotesWithoutSectionSortedByRating()
    }

    suspend fun getNoteById(id: Long): Note? {
        return noteDao.getNoteById(id)
    }

    suspend fun insertNote(note: Note): Long {
        return noteDao.insertNote(note)
    }

    suspend fun updateNote(note: Note) {
        noteDao.updateNote(note)
    }

    suspend fun deleteNote(note: Note) {
        noteDao.deleteNote(note)
    }

    suspend fun softDeleteNote(noteId: Long) {
        noteDao.softDeleteNote(noteId)
    }

    suspend fun restoreNote(noteId: Long) {
        noteDao.restoreNote(noteId)
    }

    suspend fun purgeDeletedNotes(cutoffTimestamp: Long) {
        noteDao.purgeDeletedNotes(cutoffTimestamp)
    }

    fun searchNotes(query: String): Flow<List<Note>> {
        return noteDao.searchNotes(query)
    }

    fun searchNotesBySection(sectionId: Long, query: String): Flow<List<Note>> {
        return noteDao.searchNotesBySection(sectionId, query)
    }

    suspend fun getAllNotesForExport(): List<Note> {
        return noteDao.getAllNotesForExport()
    }
}

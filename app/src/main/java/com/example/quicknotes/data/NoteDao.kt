package com.example.quicknotes.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE sectionId = :sectionId AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getNotesBySection(sectionId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE sectionId = :sectionId AND isDeleted = 0 ORDER BY rating DESC")
    fun getNotesBySectionSortedByRating(sectionId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE sectionId IS NULL AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun getNotesWithoutSection(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE sectionId IS NULL AND isDeleted = 0 ORDER BY rating DESC")
    fun getNotesWithoutSectionSortedByRating(): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)

    @Query("SELECT * FROM notes WHERE content LIKE '%' || :query || '%' AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun searchNotes(query: String): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE sectionId = :sectionId AND content LIKE '%' || :query || '%' AND isDeleted = 0 ORDER BY updatedAt DESC")
    fun searchNotesBySection(sectionId: Long, query: String): Flow<List<Note>>

    @Query("UPDATE notes SET isDeleted = 1, updatedAt = :timestamp WHERE id = :noteId")
    suspend fun softDeleteNote(noteId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("UPDATE notes SET isDeleted = 0, updatedAt = :timestamp WHERE id = :noteId")
    suspend fun restoreNote(noteId: Long, timestamp: Long = System.currentTimeMillis())

    @Query("DELETE FROM notes WHERE isDeleted = 1 AND updatedAt < :cutoffTimestamp")
    suspend fun purgeDeletedNotes(cutoffTimestamp: Long)

    @Query("SELECT * FROM notes WHERE isDeleted = 0 ORDER BY updatedAt DESC")
    suspend fun getAllNotesForExport(): List<Note>
}

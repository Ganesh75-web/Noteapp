package com.example.quicknotes.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface NoteDao {
    @Query("SELECT * FROM notes WHERE sectionId = :sectionId ORDER BY updatedAt DESC")
    fun getNotesBySection(sectionId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE sectionId = :sectionId ORDER BY rating DESC")
    fun getNotesBySectionSortedByRating(sectionId: Long): Flow<List<Note>>

    @Query("SELECT * FROM notes WHERE id = :id")
    suspend fun getNoteById(id: Long): Note?

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertNote(note: Note): Long

    @Update
    suspend fun updateNote(note: Note)

    @Delete
    suspend fun deleteNote(note: Note)
}

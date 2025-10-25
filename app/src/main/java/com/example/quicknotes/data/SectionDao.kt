package com.example.quicknotes.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections ORDER BY updatedAt DESC")
    fun getAllSections(): Flow<List<Section>>

    @Query("SELECT * FROM sections WHERE id = :id")
    suspend fun getSectionById(id: Long): Section?

    @Query("""
        SELECT s.*, COUNT(n.id) as noteCount 
        FROM sections s 
        LEFT JOIN notes n ON s.id = n.sectionId 
        GROUP BY s.id 
        ORDER BY s.updatedAt DESC
    """)
    fun getSectionsWithNoteCount(): Flow<List<SectionWithNoteCount>>

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    suspend fun insertSection(section: Section): Long

    @Update
    suspend fun updateSection(section: Section)

    @Delete
    suspend fun deleteSection(section: Section)
}

data class SectionWithNoteCount(
    val id: Long,
    val title: String,
    val createdAt: Long,
    val updatedAt: Long,
    val noteCount: Int
)

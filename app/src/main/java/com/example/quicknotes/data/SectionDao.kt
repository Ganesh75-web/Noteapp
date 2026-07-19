package com.example.quicknotes.data

import androidx.room.*
import kotlinx.coroutines.flow.Flow

@Dao
interface SectionDao {
    @Query("SELECT * FROM sections ORDER BY updatedAt DESC")
    fun getAllSections(): Flow<List<Section>>

    @Query("""
        SELECT * FROM sections
        WHERE CASE
            WHEN :parentSectionId IS NULL THEN parentSectionId IS NULL
            ELSE parentSectionId = :parentSectionId
        END
        ORDER BY updatedAt DESC
    """)
    fun getSectionsByParent(parentSectionId: Long?): Flow<List<Section>>

    @Query("SELECT * FROM sections WHERE id = :id")
    suspend fun getSectionById(id: Long): Section?

    @Query("""
        SELECT s.*, COUNT(n.id) as noteCount
        FROM sections s
        LEFT JOIN notes n ON s.id = n.sectionId
        WHERE CASE
            WHEN :parentSectionId IS NULL THEN s.parentSectionId IS NULL
            ELSE s.parentSectionId = :parentSectionId
        END
        GROUP BY s.id
        ORDER BY s.updatedAt DESC
    """)
    fun getSectionsWithNoteCountByParent(parentSectionId: Long?): Flow<List<SectionWithNoteCount>>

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

    @Query("DELETE FROM sections WHERE id = :sectionId")
    suspend fun deleteSectionById(sectionId: Long)
    
    @Query("SELECT COUNT(*) FROM sections WHERE parentSectionId = :sectionId")
    suspend fun getChildSectionCount(sectionId: Long): Int
    
    @Query("SELECT COUNT(*) FROM notes WHERE sectionId = :sectionId")
    suspend fun getNoteCountInSection(sectionId: Long): Int
    
    @Delete
    suspend fun deleteSection(section: Section)

    @Query("SELECT * FROM sections ORDER BY id ASC")
    suspend fun getAllSectionsForExport(): List<Section>
}

data class SectionWithNoteCount(
    val id: Long,
    val title: String,
    val parentSectionId: Long?,
    val createdAt: Long,
    val updatedAt: Long,
    val noteCount: Int
)

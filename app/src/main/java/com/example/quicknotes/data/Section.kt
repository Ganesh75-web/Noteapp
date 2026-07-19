package com.example.quicknotes.data

import androidx.room.Entity
import androidx.room.ForeignKey
import androidx.room.PrimaryKey

@Entity(
    tableName = "sections",
    foreignKeys = [
        ForeignKey(
            entity = Section::class,
            parentColumns = ["id"],
            childColumns = ["parentSectionId"],
            onDelete = ForeignKey.CASCADE
        )
    ]
)
data class Section(
    @PrimaryKey(autoGenerate = true)
    val id: Long = 0,
    val title: String,
    val parentSectionId: Long? = null,  // Foreign key to parent section (nullable for root sections)
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)

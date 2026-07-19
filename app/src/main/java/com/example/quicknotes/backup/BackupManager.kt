package com.example.quicknotes.backup

import com.example.quicknotes.data.Note
import com.example.quicknotes.data.Section
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import org.json.JSONArray
import org.json.JSONObject

data class BackupResult(
    val sectionsImported: Int,
    val notesImported: Int,
    val sectionsSkipped: Int,
    val notesSkipped: Int,
    val sectionsSkippedBlankTitle: Int = 0,
    val sectionsSkippedOrphaned: Int = 0,
    val notesSkippedBlankContent: Int = 0,
    val notesSkippedOrphaned: Int = 0,
    val notesSkippedDeleted: Int = 0,
    val ratingsCoerced: Int = 0,
    val schemaVersion: Int = BackupManager.SCHEMA_VERSION,
    val appVersion: String = BackupManager.APP_VERSION,
    val conflictBehavior: String = "append"
) {
    val hasSkipped: Boolean get() = sectionsSkipped > 0 || notesSkipped > 0
}

data class ExportData(
    val json: String,
    val sections: Int,
    val notes: Int,
    val schemaVersion: Int = BackupManager.SCHEMA_VERSION,
    val appVersion: String = BackupManager.APP_VERSION,
    val exportedAt: Long = System.currentTimeMillis()
) {
    val fileSizeBytes: Int get() = json.toByteArray(Charsets.UTF_8).size
    val fileSizeFormatted: String get() {
        val kb = fileSizeBytes / 1024.0
        return if (kb < 1.0) "$fileSizeBytes B" else "%.1f KB".format(kb)
    }
}

class BackupManager(
    private val sectionRepository: SectionRepository,
    private val noteRepository: NoteRepository
) {
    companion object {
        const val SCHEMA_VERSION = 1
        const val APP_VERSION = "1.0"
    }

    suspend fun export(): ExportData {
        val sections = sectionRepository.getAllSectionsForExport()
        val notes = noteRepository.getAllNotesForExport()

        val sectionsArray = JSONArray()
        for (section in sections) {
            sectionsArray.put(JSONObject().apply {
                put("id", section.id)
                put("title", section.title)
                put("parentSectionId", section.parentSectionId ?: JSONObject.NULL)
                put("createdAt", section.createdAt)
                put("updatedAt", section.updatedAt)
            })
        }

        val notesArray = JSONArray()
        for (note in notes) {
            notesArray.put(JSONObject().apply {
                put("id", note.id)
                put("content", note.content)
                put("rating", note.rating)
                put("sectionId", note.sectionId ?: JSONObject.NULL)
                put("isDeleted", note.isDeleted)
                put("createdAt", note.createdAt)
                put("updatedAt", note.updatedAt)
            })
        }

        val exportedAt = System.currentTimeMillis()
        val root = JSONObject().apply {
            put("schemaVersion", SCHEMA_VERSION)
            put("appVersion", APP_VERSION)
            put("exportedAt", exportedAt)
            put("sections", sectionsArray)
            put("notes", notesArray)
        }

        return ExportData(
            json = root.toString(2),
            sections = sections.size,
            notes = notes.size,
            schemaVersion = SCHEMA_VERSION,
            appVersion = APP_VERSION,
            exportedAt = exportedAt
        )
    }

    suspend fun import(jsonString: String): BackupResult {
        val root = JSONObject(jsonString)

        val schemaVersion = root.optInt("schemaVersion", -1)
        if (schemaVersion != SCHEMA_VERSION) {
            throw BackupException("Unsupported schema version: $schemaVersion. Expected: $SCHEMA_VERSION")
        }

        val sectionsArray = root.optJSONArray("sections") ?: JSONArray()
        val notesArray = root.optJSONArray("notes") ?: JSONArray()

        // Build ID mapping: old ID -> new ID
        val sectionIdMap = mutableMapOf<Long, Long>()
        var sectionsImported = 0
        var sectionsSkippedBlankTitle = 0
        var sectionsSkippedOrphaned = 0

        // Import sections (parents first, then children)
        val sortedSections = (0 until sectionsArray.length()).map { sectionsArray.getJSONObject(it) }
            .sortedWith(compareByDescending { it.isNull("parentSectionId") })

        for (sectionJson in sortedSections) {
            val oldId = sectionJson.getLong("id")
            val title = sectionJson.getString("title")
            val oldParentId = if (sectionJson.isNull("parentSectionId")) null else sectionJson.getLong("parentSectionId")
            val createdAt = sectionJson.getLong("createdAt")
            val updatedAt = sectionJson.getLong("updatedAt")

            if (title.isBlank()) {
                sectionsSkippedBlankTitle++
                sectionIdMap[oldId] = -1L
                continue
            }

            val newParentId = oldParentId?.let { sectionIdMap[it] }
            if (oldParentId != null && (newParentId == null || newParentId == -1L)) {
                sectionsSkippedOrphaned++
                sectionIdMap[oldId] = -1L
                continue
            }

            val section = Section(
                title = title,
                parentSectionId = newParentId,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            val newId = sectionRepository.insertSection(section)
            sectionIdMap[oldId] = newId
            sectionsImported++
        }

        // Import notes
        var notesImported = 0
        var notesSkippedBlankContent = 0
        var notesSkippedOrphaned = 0
        var notesSkippedDeleted = 0
        var ratingsCoerced = 0

        for (i in 0 until notesArray.length()) {
            val noteJson = notesArray.getJSONObject(i)
            val content = noteJson.optString("content", "")
            val rating = noteJson.optInt("rating", 1)
            val oldSectionId = if (noteJson.isNull("sectionId")) null else noteJson.getLong("sectionId")
            val isDeleted = noteJson.optBoolean("isDeleted", false)
            val createdAt = noteJson.optLong("createdAt", System.currentTimeMillis())
            val updatedAt = noteJson.optLong("updatedAt", System.currentTimeMillis())

            if (content.isBlank()) {
                notesSkippedBlankContent++
                continue
            }

            val newSectionId = oldSectionId?.let { sectionIdMap[it] }
            if (oldSectionId != null && (newSectionId == null || newSectionId == -1L)) {
                notesSkippedOrphaned++
                continue
            }

            if (isDeleted) {
                notesSkippedDeleted++
                continue
            }

            val coercedRating = rating.coerceIn(1, 5)
            if (coercedRating != rating) {
                ratingsCoerced++
            }

            val note = Note(
                content = content,
                rating = coercedRating,
                sectionId = newSectionId,
                isDeleted = false,
                createdAt = createdAt,
                updatedAt = updatedAt
            )
            noteRepository.insertNote(note)
            notesImported++
        }

        return BackupResult(
            sectionsImported = sectionsImported,
            notesImported = notesImported,
            sectionsSkipped = sectionsSkippedBlankTitle + sectionsSkippedOrphaned,
            notesSkipped = notesSkippedBlankContent + notesSkippedOrphaned + notesSkippedDeleted,
            sectionsSkippedBlankTitle = sectionsSkippedBlankTitle,
            sectionsSkippedOrphaned = sectionsSkippedOrphaned,
            notesSkippedBlankContent = notesSkippedBlankContent,
            notesSkippedOrphaned = notesSkippedOrphaned,
            notesSkippedDeleted = notesSkippedDeleted,
            ratingsCoerced = ratingsCoerced,
            schemaVersion = schemaVersion,
            appVersion = root.optString("appVersion", APP_VERSION)
        )
    }
}

class BackupException(message: String) : Exception(message)

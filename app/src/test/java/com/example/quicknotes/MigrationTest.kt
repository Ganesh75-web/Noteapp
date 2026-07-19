package com.example.quicknotes

import android.content.ContentValues
import android.database.sqlite.SQLiteDatabase
import androidx.room.Room
import androidx.sqlite.db.framework.FrameworkSQLiteOpenHelperFactory
import androidx.test.core.app.ApplicationProvider
import androidx.test.ext.junit.runners.AndroidJUnit4
import com.example.quicknotes.data.NoteDatabase
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.test.runTest
import org.junit.After
import org.junit.Assert.*
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.annotation.Config
import java.util.concurrent.atomic.AtomicInteger

@RunWith(AndroidJUnit4::class)
@Config(sdk = [28])
class MigrationTest {

    private val counter = AtomicInteger(0)
    private var dbName: String = ""
    private var openHelper: androidx.sqlite.db.SupportSQLiteOpenHelper? = null

    @Before
    fun setup() {
        dbName = "migration-test-${counter.incrementAndGet()}"
    }

    @After
    fun teardown() {
        openHelper?.close()
        ApplicationProvider.getApplicationContext<android.content.Context>()
            .deleteDatabase(dbName)
    }

    private fun createOpenHelper(): androidx.sqlite.db.SupportSQLiteOpenHelper {
        return FrameworkSQLiteOpenHelperFactory().create(
            androidx.sqlite.db.SupportSQLiteOpenHelper.Configuration.builder(
                ApplicationProvider.getApplicationContext()
            ).name(dbName).callback(
                object : androidx.sqlite.db.SupportSQLiteOpenHelper.Callback(5) {
                    override fun onCreate(db: androidx.sqlite.db.SupportSQLiteDatabase) {}
                    override fun onUpgrade(db: androidx.sqlite.db.SupportSQLiteDatabase, oldVersion: Int, newVersion: Int) {}
                }
            ).build()
        ).also { openHelper = it }
    }

    private fun createV5Database(helper: androidx.sqlite.db.SupportSQLiteOpenHelper): androidx.sqlite.db.SupportSQLiteDatabase {
        val db = helper.writableDatabase

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `sections` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `title` TEXT NOT NULL,
                `parentSectionId` INTEGER,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`parentSectionId`) REFERENCES `sections`(`id`) ON DELETE CASCADE
            )
        """)

        db.execSQL("""
            CREATE TABLE IF NOT EXISTS `notes` (
                `id` INTEGER PRIMARY KEY AUTOINCREMENT NOT NULL,
                `content` TEXT NOT NULL,
                `rating` INTEGER NOT NULL,
                `sectionId` INTEGER,
                `createdAt` INTEGER NOT NULL,
                `updatedAt` INTEGER NOT NULL,
                FOREIGN KEY(`sectionId`) REFERENCES `sections`(`id`) ON DELETE CASCADE
            )
        """)
        db.execSQL("CREATE INDEX IF NOT EXISTS `index_notes_sectionId` ON `notes` (`sectionId`)")

        db.execSQL("CREATE TABLE IF NOT EXISTS room_master_table (id INTEGER PRIMARY KEY,identity_hash TEXT)")
        db.execSQL("INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'b5f1c2d3e4f5a6b7c8d9e0f1a2b3c4d5')")

        return db
    }

    @Test
    fun migrate5To6_addsIsDeletedColumn() {
        val helper = createOpenHelper()
        val db = createV5Database(helper)

        val noteValues = ContentValues().apply {
            put("content", "Test note content")
            put("rating", 3)
            putNull("sectionId")
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }
        val noteId = db.insert("notes", SQLiteDatabase.CONFLICT_REPLACE, noteValues)
        assertTrue(noteId > 0)
        db.close()

        NoteDatabase.MIGRATION_5_6.migrate(helper.writableDatabase)

        val cursor = helper.readableDatabase.query(
            "SELECT id, content, isDeleted FROM notes WHERE id = ?",
            arrayOf(noteId)
        )
        assertTrue(cursor.moveToFirst())
        assertEquals("Test note content", cursor.getString(cursor.getColumnIndexOrThrow("content")))
        assertEquals(0, cursor.getInt(cursor.getColumnIndexOrThrow("isDeleted")))
        cursor.close()
    }

    @Test
    fun migrate5To6_preservesExistingData() {
        val helper = createOpenHelper()
        val db = createV5Database(helper)

        for (i in 1..5) {
            val values = ContentValues().apply {
                put("content", "Note $i")
                put("rating", i)
                putNull("sectionId")
                put("createdAt", System.currentTimeMillis())
                put("updatedAt", System.currentTimeMillis())
            }
            db.insert("notes", SQLiteDatabase.CONFLICT_REPLACE, values)
        }

        var cursor = db.query("SELECT COUNT(*) FROM notes")
        cursor.moveToFirst()
        assertEquals(5, cursor.getInt(0))
        cursor.close()
        db.close()

        NoteDatabase.MIGRATION_5_6.migrate(helper.writableDatabase)

        cursor = helper.readableDatabase.query("SELECT COUNT(*) FROM notes")
        cursor.moveToFirst()
        assertEquals(5, cursor.getInt(0))
        cursor.close()

        cursor = helper.readableDatabase.query("SELECT COUNT(*) FROM notes WHERE isDeleted = 0")
        cursor.moveToFirst()
        assertEquals(5, cursor.getInt(0))
        cursor.close()
    }

    @Test
    fun migrate5To6_sectionsUnchanged() {
        val helper = createOpenHelper()
        val db = createV5Database(helper)

        val parentValues = ContentValues().apply {
            put("title", "Parent")
            putNull("parentSectionId")
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }
        val parentId = db.insert("sections", SQLiteDatabase.CONFLICT_REPLACE, parentValues)

        val childValues = ContentValues().apply {
            put("title", "Child")
            put("parentSectionId", parentId)
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }
        val childId = db.insert("sections", SQLiteDatabase.CONFLICT_REPLACE, childValues)
        db.close()

        NoteDatabase.MIGRATION_5_6.migrate(helper.writableDatabase)

        val cursor = helper.readableDatabase.query(
            "SELECT title FROM sections WHERE id = ?",
            arrayOf(childId)
        )
        assertTrue(cursor.moveToFirst())
        assertEquals("Child", cursor.getString(0))
        cursor.close()
    }

    @Test
    fun fullDatabaseOpensAfterMigration() = runTest {
        val helper = createOpenHelper()
        val db = createV5Database(helper)

        val sectionValues = ContentValues().apply {
            put("title", "Work")
            putNull("parentSectionId")
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }
        val sectionId = db.insert("sections", SQLiteDatabase.CONFLICT_REPLACE, sectionValues)

        val noteValues = ContentValues().apply {
            put("content", "Meeting notes")
            put("rating", 4)
            put("sectionId", sectionId)
            put("createdAt", System.currentTimeMillis())
            put("updatedAt", System.currentTimeMillis())
        }
        db.insert("notes", SQLiteDatabase.CONFLICT_REPLACE, noteValues)
        db.close()

        NoteDatabase.MIGRATION_5_6.migrate(helper.writableDatabase)

        // Update version and identity hash so Room doesn't re-run migration
        helper.writableDatabase.execSQL("PRAGMA user_version = 6")
        helper.writableDatabase.execSQL(
            "INSERT OR REPLACE INTO room_master_table (id,identity_hash) VALUES(42, 'adafd4e132f8e72c45a27c1954745910')"
        )
        helper.close()

        // Open with Room and verify DAO operations
        val roomDb = Room.databaseBuilder(
            ApplicationProvider.getApplicationContext(),
            NoteDatabase::class.java,
            dbName
        )
            .addMigrations(NoteDatabase.MIGRATION_5_6)
            .allowMainThreadQueries()
            .fallbackToDestructiveMigration()
            .build()

        val noteDao = roomDb.noteDao()
        val sectionDao = roomDb.sectionDao()

        val section = sectionDao.getSectionById(sectionId)
        assertNotNull(section)
        assertEquals("Work", section?.title)

        val notes = noteDao.getNotesBySection(sectionId).first()
        assertEquals(1, notes.size)
        assertEquals("Meeting notes", notes[0].content)

        noteDao.softDeleteNote(notes[0].id)
        val afterDelete = noteDao.getNotesBySection(sectionId).first()
        assertEquals(0, afterDelete.size)

        noteDao.restoreNote(notes[0].id)
        val afterRestore = noteDao.getNotesBySection(sectionId).first()
        assertEquals(1, afterRestore.size)

        roomDb.close()
    }
}

# Room
-keep class * extends androidx.room.RoomDatabase
-keep @androidx.room.Entity class *
-dontwarn androidx.room.paging.**

# Kotlin Coroutines
-dontwarn kotlinx.coroutines.**

# Compose
-dontwarn androidx.compose.**

# Keep data classes used by Room
-keep class com.example.quicknotes.data.Note { *; }
-keep class com.example.quicknotes.data.Section { *; }
-keep class com.example.quicknotes.data.SectionWithNoteCount { *; }

# Keep backup data classes
-keep class com.example.quicknotes.backup.BackupResult { *; }

# QuickNotes Android App

A lightweight Android note-taking app that displays notes as cards with first few lines preview, star rating system (0-10), and one-tap copy functionality.

## 📱 Features

- **Card-based note display** - Shows first 3 lines of each note with ellipsis
- **Star rating system** - Rate notes 0-10 with visual star display
- **One-tap copy** - Copy entire note content to clipboard with visual feedback
- **Sort by rating** - Toggle between chronological and rating-based sorting
- **Add/Edit notes** - Bottom sheet modal for note input with rating selector
- **Dark theme** - Material 3 dark theme matching design specifications

## 🛠️ Technology Stack

- **Platform**: Native Android
- **Language**: Kotlin
- **UI Framework**: Jetpack Compose
- **Architecture**: MVVM (Model-View-ViewModel)
- **Database**: Room (SQLite wrapper)
- **Theme**: Material 3 Design System

## 📁 Project Structure

```
app/
├── src/main/java/com/example/quicknotes/
│   ├── data/
│   │   ├── Note.kt              # Data class with Room annotations
│   │   ├── NoteDao.kt           # Database access object
│   │   └── NoteDatabase.kt      # Room database instance
│   ├── ui/
│   │   ├── theme/
│   │   │   ├── Color.kt         # Design system colors
│   │   │   ├── Theme.kt         # Material 3 theme configuration
│   │   │   └── Type.kt          # Typography definitions
│   │   ├── components/
│   │   │   ├── NoteCard.kt      # Individual note card component
│   │   │   └── StarRating.kt    # Star rating display component
│   │   ├── screens/
│   │   │   ├── NoteListScreen.kt # Main screen with note grid
│   │   │   └── AddNoteSheet.kt  # Bottom sheet for adding/editing
│   │   └── NoteApp.kt           # Main app composable
│   ├── viewmodel/
│   │   └── NoteViewModel.kt     # Business logic & state management
│   └── MainActivity.kt          # Single activity entry point
└── src/main/res/
    ├── values/                  # Light theme resources
    ├── values-night/            # Dark theme resources
    └── xml/                     # Backup rules
```

## 🏗️ Architecture

### MVVM Pattern
- **Model**: Room database with Note entity
- **View**: Jetpack Compose UI components
- **ViewModel**: NoteViewModel managing state and business logic

### Database Schema
```kotlin
@Entity(tableName = "notes")
data class Note(
    @PrimaryKey(autoGenerate = true) val id: Long = 0,
    val content: String,
    val rating: Int = 0,  // 0-10 scale
    val createdAt: Long = System.currentTimeMillis(),
    val updatedAt: Long = System.currentTimeMillis()
)
```

## 🎨 Design System

### Colors
- **Background**: #121212 (dark)
- **Surface (Cards)**: #1E1E1E
- **Primary**: #4285F4
- **OnSurface**: #E6E1E5
- **Rating Stars**: #FFD700 (gold)

### Typography
- System fonts matching Material 3 guidelines
- Hierarchical text styles for consistency

## 🚀 Build Instructions

### Prerequisites
- Android Studio Hedgehog (2023.1.1) or newer
- Android SDK API 24+ (Android 7.0)
- JDK 8 or higher

### Steps

1. **Clone or download** the project to your local machine

2. **Open in Android Studio**
   - File → Open → Navigate to project directory
   - Wait for Gradle sync to complete

3. **Build the app**
   - Build → Make Project (Ctrl+F9 / Cmd+F9)
   - Or use the build button in the toolbar

4. **Run on emulator or device**
   - Connect Android device or start emulator
   - Select the device from the dropdown
   - Click the Run button (Shift+F10 / Ctrl+R)

5. **Generate APK**
   - Build → Build Bundle(s) / APK(s) → Build APK(s)
   - Find APK in `app/build/outputs/apk/debug/`

## 📊 Key Features Implementation

### Rating System
- 0-10 integer scale stored in database
- Displayed as 5 stars (each star = 2 points)
- Gold color (#FFD700) for filled stars
- Interactive rating selector in add/edit sheet

### Copy Functionality
- Uses Android ClipboardManager
- Visual feedback via Snackbar ("Copied!")
- One-tap copy button on each note card

### Sorting
- Toggle between chronological (newest first) and rating-based
- Persistent sort preference during app session
- Visual indicator in TopAppBar when sort is active

### Text Preview
- Maximum 3 lines with ellipsis overflow
- Maintains original text formatting
- Full text available when viewing/editing

## 📱 Screenshots

*(Screenshots would be added here after building the app)*

## 🔧 Dependencies

### Core
- `androidx.core:core-ktx:1.12.0`
- `androidx.lifecycle:lifecycle-runtime-ktx:2.7.0`

### Compose
- `androidx.compose:compose-bom:2024.02.00`
- `androidx.compose.material3:material3`
- `androidx.compose.material:material-icons-extended`

### Database
- `androidx.room:room-runtime:2.6.1`
- `androidx.room:room-ktx:2.6.1`
- `androidx.room:room-compiler:2.6.1`

### Architecture
- `androidx.lifecycle:lifecycle-viewmodel-compose:2.7.0`
- `androidx.navigation:navigation-compose:2.7.6`

## 🎯 Performance

- **APK Size**: ~8-12 MB (minimal dependencies)
- **Memory Usage**: Lightweight with efficient RecyclerView/Column
- **Database**: Local SQLite with Room for optimal performance
- **UI**: Jetpack Compose with intelligent recomposition

## 🔮 Future Enhancements

- Search functionality
- Categories/tags
- Swipe to delete
- Export/import notes
- Widget support
- Cloud sync integration
- Text formatting options

## 📄 License

This project is for demonstration purposes. Feel free to use and modify according to your needs.

## 🐛 Troubleshooting

### Common Issues

1. **Build fails with Room errors**
   - Clean and rebuild: Build → Clean Project → Build → Rebuild Project
   - Check kapt annotation processing is enabled

2. **Compose preview not showing**
   - Make sure @Preview annotation is present
   - Try rebuilding the project

3. **Dark theme not applying**
   - Check device's dark mode settings
   - Verify colors.xml values are correct

### Support

For technical issues or questions, please refer to the Android documentation or create an issue in the project repository.

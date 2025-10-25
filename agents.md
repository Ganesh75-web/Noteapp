# AI Agent Guidelines for Note App

## Project Overview

This is an Android Note App built with Kotlin, Jetpack Compose, and Room database. The app allows users to create, organize, and rate notes within different sections. It follows MVVM architecture with reactive state management using StateFlow and Flow.

**Key Features:**
- Note creation and management with 1-5 star ratings
- Section-based organization
- Real-time UI updates with reactive data binding
- Material 3 design system with dark/light themes
- Clipboard integration for easy text copying

## Development Commands

### Build and Run
```bash
# Build debug APK
./gradlew assembleDebug

# Install and run on connected device
./gradlew installDebug

# Run tests
./gradlew test

# Clean build
./gradlew clean
```

### Database Operations
```bash
# Generate Room database classes
./gradlew kaptDebugKotlin

# View database schema
# Check app/build/generated/source/kapt/debug/ for generated files
```

## Architecture Guidelines

### Project Structure
- **Database Layer**: Room entities and DAOs in `app/src/main/java/com/[package]/data/`
- **Business Logic**: ViewModels in `app/src/main/java/com/[package]/viewmodel/`
- **UI Layer**: Compose screens and components in `app/src/main/java/com/[package]/ui/`
- **Resources**: Layouts, strings, and themes in `app/src/main/res/`

### Code Style Guidelines

**Kotlin Standards:**
- Use camelCase for variables and functions
- Use PascalCase for classes and interfaces
- Prefer `val` over `var` when possible
- Use data classes for simple data containers
- Follow Android Kotlin coding conventions

**Compose Guidelines:**
- Use `@Composable` functions for UI components
- Prefer `remember` and `mutableStateOf` for local state
- Use `LaunchedEffect` for side effects
- Follow Material 3 design principles

**Database Guidelines:**
- Use `@Entity` annotations for Room entities
- Implement proper foreign key relationships
- Use `@Dao` interfaces for database operations
- Always use suspend functions for database operations

## Data Model Reference

**CRITICAL**: Always refer to `@datamodel.md` when making any changes related to:
- Database schema modifications
- Entity relationship changes
- Service model updates
- UI data structure modifications

The `@datamodel.md` file contains comprehensive Entity Relationship Diagrams and architectural patterns that must be followed. Before modifying any data-related code, review the relevant sections in `@datamodel.md` to ensure consistency with the established architecture.

### Key Data Structures
- **Section**: Organizes notes into categories (id, title, timestamps)
- **Note**: Individual note entries (id, content, rating, sectionId, timestamps)
- **SectionWithNoteCount**: Aggregated view for section lists
- **NoteViewModelState**: Reactive state management for notes

## Testing Instructions

### Unit Tests
- Write tests for ViewModels in `test/` directory
- Test database operations with in-memory Room database
- Mock external dependencies using Mockito
- Aim for 80%+ test coverage on business logic

### UI Tests
- Write Compose UI tests for critical user flows
- Test note creation, editing, and deletion
- Test section switching and sorting functionality
- Use `createComposeRule()` for Compose testing

### Test Commands
```bash
# Run unit tests
./gradlew testDebugUnitTest

# Run UI tests
./gradlew connectedDebugAndroidTest
```

## Security Considerations

### Data Protection
- Validate all user inputs before database operations
- Sanitize note content to prevent XSS attacks
- Use parameterized queries to prevent SQL injection
- Implement proper error handling without exposing sensitive information

### Permissions
- Request only necessary permissions
- Handle permission denials gracefully
- Use scoped storage for file operations

## Performance Guidelines

### Database Optimization
- Use proper indexing on frequently queried columns
- Implement pagination for large note lists
- Use `Flow` for reactive data updates
- Avoid blocking the main thread with database operations

### UI Performance
- Use `LazyColumn`/`LazyRow` for large lists
- Implement proper `remember` usage to avoid recomposition
- Use `derivedStateOf` for expensive computations
- Optimize image loading and caching

## Error Handling

### Database Errors
- Handle Room database exceptions gracefully
- Provide user-friendly error messages
- Log errors for debugging purposes
- Implement retry mechanisms for transient failures

### UI Error States
- Show loading states during async operations
- Display error messages with retry options
- Handle network connectivity issues
- Provide fallback UI for error scenarios

## Maintenance Guidelines

### Code Updates
- Update `@datamodel.md` after any data model changes
- Maintain backward compatibility when possible
- Document breaking changes in commit messages
- Update tests when modifying business logic

### Dependencies
- Keep Android SDK and Compose versions up to date
- Regularly update Room and other dependencies
- Test thoroughly after dependency updates
- Use stable versions in production

## Common Patterns

### State Management
```kotlin
// Use StateFlow for UI state
private val _currentSectionId = MutableStateFlow<Long?>(null)
val currentSectionId: StateFlow<Long?> = _currentSectionId.asStateFlow()

// Use Flow for reactive data
val notes: Flow<List<Note>> = noteDao.getNotesBySection(currentSectionId)
```

### Database Operations
```kotlin
// Always use suspend functions
@Query("SELECT * FROM notes WHERE sectionId = :sectionId")
fun getNotesBySection(sectionId: Long): Flow<List<Note>>

// Use transactions for multiple operations
@Transaction
suspend fun deleteSectionWithNotes(sectionId: Long) {
    deleteNotesBySection(sectionId)
    deleteSection(sectionId)
}
```

### Compose UI
```kotlin
@Composable
fun NoteCard(
    note: Note,
    onRatingChange: (Int) -> Unit,
    modifier: Modifier = Modifier
) {
    Card(modifier = modifier) {
        // Card content
    }
}
```

## Important Notes

- **Always check `@datamodel.md`** before making data-related changes
- Follow the established MVVM architecture pattern
- Maintain consistency with existing code style
- Test all changes thoroughly before committing
- Update documentation when adding new features

## Resources

- [Android Developer Documentation](https://developer.android.com/)
- [Jetpack Compose Documentation](https://developer.android.com/jetpack/compose)
- [Room Database Guide](https://developer.android.com/training/data-storage/room)
- [Material 3 Design System](https://m3.material.io/)
- Project Data Model: `@datamodel.md`


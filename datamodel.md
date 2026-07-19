# Note App Data Model Documentation

## Entity Relationship Diagrams

### 1. Database Schema Entity Relationship Diagram

```mermaid
erDiagram
    SECTION {
        Long id PK "Primary Key, Auto-generated"
        String title "Section name/title"
        Long parentSectionId FK "Foreign Key to self (hierarchical)"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
    }
    
    NOTE {
        Long id PK "Primary Key, Auto-generated"
        String content "Note text content"
        Int rating "Star rating (1-5)"
        Long sectionId FK "Foreign Key to Section (nullable)"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
    }
    
    SECTION ||--o{ NOTE : "has many"
    SECTION ||--o{ SECTION : "has many (hierarchical)"
    SECTION {
        String tableName "sections"
        String selfReference "parentSectionId → id"
    }
    NOTE {
        String tableName "notes"
        String foreignKey "CASCADE delete"
        String nullableSectionId "sectionId can be NULL for main page notes"
    }
```

### 2. Service Models & ViewModels Entity Relationship Diagram

```mermaid
erDiagram
    SECTION_WITH_NOTE_COUNT {
        Long id "Section ID"
        String title "Section title"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
        Int noteCount "Aggregated note count"
    }
    
    NOTE_VIEW_MODEL_STATE {
        Long currentSectionId "Currently selected section"
        Boolean sortByRating "Sort preference flag"
        Flow notes "Reactive notes list"
    }
    
    SECTION_DAO {
        Flow getAllSections "Get all sections"
        Flow getSectionsByParent "Get sections by parent ID"
        suspend getSectionById "Get section by ID"
        Flow getSectionsWithNoteCount "Get sections with note counts"
        Flow getSectionsWithNoteCountByParent "Get sections with note counts by parent"
        suspend insertSection "Create new section"
        suspend updateSection "Update section"
        suspend deleteSection "Delete section"
    }
    
    NOTE_DAO {
        Flow getNotesBySection "Get notes by section"
        Flow getNotesBySectionSortedByRating "Get notes sorted by rating"
        Flow getNotesWithoutSection "Get notes without section (main page)"
        Flow getNotesWithoutSectionSortedByRating "Get main page notes sorted by rating"
        suspend getNoteById "Get note by ID"
        suspend insertNote "Create new note"
        suspend updateNote "Update note"
        suspend deleteNote "Delete note"
    }
    
    SECTION_VIEW_MODEL {
        StateFlow currentParentSectionId "Current parent section state"
        Flow sections "All sections"
        Flow sectionsByParent "Sections by parent ID"
        Flow sectionsWithNoteCount "Sections with note counts"
        Flow sectionsWithNoteCountByParent "Sections with note counts by parent"
        fun setCurrentParentSection "Set current parent section"
        fun addSection "Add new section"
        fun updateSection "Update section"
        fun deleteSection "Delete section"
    }
    
    NOTE_VIEW_MODEL {
        StateFlow currentSectionId "Current section state"
        StateFlow sortByRating "Sort preference state"
        Flow notes "Reactive notes data"
        Flow notesWithoutSection "Main page notes"
        fun setCurrentSection "Set active section"
        fun addNote "Add new note"
        fun addNoteToMainPage "Add note to main page"
        fun updateNote "Update existing note"
        fun updateNoteRating "Update note rating"
        fun deleteNote "Delete note"
        fun toggleSortByRating "Toggle sort mode"
        fun copyToClipboard "Copy text to clipboard"
    }
    
    SECTION_WITH_NOTE_COUNT ||--|| SECTION_DAO : "aggregated by"
    NOTE_VIEW_MODEL_STATE ||--|| NOTE_VIEW_MODEL : "managed by"
    SECTION_DAO ||--|| NOTE_DAO : "coordinates with"
    NOTE_VIEW_MODEL ||--|| SECTION_DAO : "uses"
    NOTE_VIEW_MODEL ||--|| NOTE_DAO : "uses"
```

### 3. UI Data Structures & Components Entity Relationship Diagram

```mermaid
erDiagram
    UI_THEME_DATA {
        Color background "App background color"
        Color surface "Card surface color"
        Color onSurface "Text on surface color"
        Color primary "Primary accent color"
        Color rating "Star rating color"
        String typography "Font styles"
    }
    
    NOTE_CARD_DATA {
        String content "Note text content"
        Int rating "Star rating (1-5)"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
        String preview "First 3 lines preview"
        Boolean isExpanded "Card expansion state"
    }
    
    STAR_RATING_DATA {
        Int currentRating "Current rating value"
        Int maxRating "Maximum rating (5)"
        Boolean isInteractive "Can user interact"
        Color activeColor "Active star color"
        Color inactiveColor "Inactive star color"
    }
    
    ADD_NOTE_SHEET_DATA {
        String content "Note content input"
        Int selectedRating "Selected rating"
        Boolean isVisible "Sheet visibility"
        String placeholder "Input placeholder text"
    }
    
    UNIFIED_ACTION_SHEET_DATA {
        String noteContent "Note content input"
        Int noteRating "Note rating selection"
        String sectionTitle "Section title input"
        Boolean isMainPage "Context flag (main page vs section)"
        Boolean isEditing "Edit mode flag"
        Boolean isVisible "Sheet visibility"
    }
    
    NOTE_LIST_SCREEN_DATA {
        List notes "Notes list"
        Long currentSectionId "Active section"
        Boolean sortByRating "Sort preference"
        Boolean isLoading "Loading state"
        String searchQuery "Search filter"
    }
    
    SECTION_LIST_DATA {
        List sections "Sections list"
        Long selectedSectionId "Currently selected"
        Map sectionNoteCounts "Note counts per section"
    }
    
    UI_THEME_DATA ||--|| NOTE_CARD_DATA : "styles"
    UI_THEME_DATA ||--|| STAR_RATING_DATA : "styles"
    UI_THEME_DATA ||--|| ADD_NOTE_SHEET_DATA : "styles"
    UI_THEME_DATA ||--|| UNIFIED_ACTION_SHEET_DATA : "styles"
    NOTE_CARD_DATA ||--|| STAR_RATING_DATA : "contains"
    NOTE_LIST_SCREEN_DATA ||--o{ NOTE_CARD_DATA : "displays"
    NOTE_LIST_SCREEN_DATA ||--|| UNIFIED_ACTION_SHEET_DATA : "manages"
    SECTION_LIST_DATA ||--|| NOTE_LIST_SCREEN_DATA : "feeds"
    SECTION_LIST_DATA ||--|| UNIFIED_ACTION_SHEET_DATA : "manages"
```

### 4. Complete Data Flow Architecture Diagram

```mermaid
graph TB
    subgraph "Database Layer"
        DB[(Room Database)]
        SECTION_TBL[(Sections Table)]
        NOTE_TBL[(Notes Table)]
        DB --> SECTION_TBL
        DB --> NOTE_TBL
    end
    
    subgraph "Data Access Layer"
        SECTION_DAO[SectionDao]
        NOTE_DAO[NoteDao]
        SECTION_TBL --> SECTION_DAO
        NOTE_TBL --> NOTE_DAO
    end
    
    subgraph "Business Logic Layer"
        NOTE_VM[NoteViewModel]
        SECTION_VM[SectionViewModel]
        SECTION_DAO --> NOTE_VM
        NOTE_DAO --> NOTE_VM
        SECTION_DAO --> SECTION_VM
    end
    
    subgraph "UI Layer"
        NOTE_LIST[NoteListScreen]
        SECTION_LIST[SectionList]
        NOTE_CARD[NoteCard]
        STAR_RATING[StarRating]
        UNIFIED_SHEET[UnifiedActionSheet]
        
        NOTE_VM --> NOTE_LIST
        NOTE_VM --> UNIFIED_SHEET
        SECTION_VM --> SECTION_LIST
        SECTION_VM --> UNIFIED_SHEET
        NOTE_LIST --> NOTE_CARD
        NOTE_CARD --> STAR_RATING
    end
    
    subgraph "State Management"
        STATE_FLOW[StateFlow]
        FLOW[Flow]
        MUTABLE_STATE[MutableStateFlow]
        
        NOTE_VM --> STATE_FLOW
        NOTE_VM --> FLOW
        NOTE_VM --> MUTABLE_STATE
    end
```

## Data Model Documentation

### Database Schema Summary

**Core Entities:**
1. **Section** - Organizes notes into hierarchical categories
   - Primary Key: `id` (Long, auto-generated)
   - Attributes: `title`, `parentSectionId` (nullable), `createdAt`, `updatedAt`
   - Self-referential: `parentSectionId` → Section.id for hierarchical organization
   - Relationship: One-to-Many with Notes and Child Sections

2. **Note** - Individual note entries
   - Primary Key: `id` (Long, auto-generated)
   - Attributes: `content`, `rating` (1-5), `sectionId` (nullable), `createdAt`, `updatedAt`
   - Foreign Key: `sectionId` → Section.id (CASCADE delete, nullable for main page notes)

### Service Layer Architecture

**Data Access Objects (DAOs):**
- **SectionDao**: CRUD operations for sections with hierarchical support and aggregated note counts
  - `getSectionsByParent()` - Retrieves child sections by parent ID
  - `getSectionsWithNoteCountByParent()` - Aggregated queries with parent filtering
- **NoteDao**: CRUD operations for notes with sorting and main page support
  - `getNotesWithoutSection()` - Retrieves notes for main page display
  - `getNotesWithoutSectionSortedByRating()` - Main page notes sorted by rating

**ViewModels:**
- **SectionViewModel**: Manages section hierarchy and navigation
  - `currentParentSectionId` - Tracks current parent for hierarchical navigation
  - Supports both flat and hierarchical section views
- **NoteViewModel**: Manages note state, sorting, and clipboard operations
  - `notesWithoutSection` - Flow for main page notes
  - `addNoteToMainPage()` - Creates notes without section assignment
- Uses StateFlow for reactive state management
- Implements MVVM pattern with Room database

### UI Data Structures

**Theme System:**
- Material 3 design system with dark/light themes
- Custom color palette for consistent branding
- Typography hierarchy for readability

**Component Data Models:**
- **NoteCard**: Displays note preview with rating
- **StarRating**: Interactive rating component (1-5 stars)
- **UnifiedActionSheet**: Context-aware modal for note/section creation/editing
- **NoteListScreen**: Section detail screen with grid layout and sorting
- **SectionListScreen**: Main screen showing sections and main page notes

### Key Features Implementation

1. **Rating System**: 1-5 star scale stored as integer
2. **Hierarchical Section Organization**: Nested sections with parent-child relationships
3. **Main Page Notes**: Notes without section assignment displayed on main page
4. **Reactive UI**: Flow-based data binding for real-time updates
5. **Sorting**: Toggle between chronological and rating-based sorting
6. **Clipboard Integration**: One-tap copy functionality
7. **Navigation System**: Two-screen navigation with back button support

## Architecture Summary

The Note App follows a well-structured Android architecture with:

- **Room database** (v4) with hierarchical foreign key relationships
- **MVVM architecture** with reactive state management using StateFlow
- **Material 3 design system** with custom theming
- **Component-based UI** using Jetpack Compose
- **Two-screen navigation** system with hierarchical section support
- **Clean separation of concerns** across all layers
- **Unified Action Sheet** for streamlined user interactions

The data model supports features like hierarchical section organization, main page notes, rating systems, and real-time UI updates while maintaining scalability and following Android best practices.

**Database Schema**: Version 4 with destructive migration support for development


# Note App Data Model Documentation

## Entity Relationship Diagrams

### 1. Database Schema Entity Relationship Diagram

```mermaid
erDiagram
    SECTION {
        Long id PK "Primary Key, Auto-generated"
        String title "Section name/title"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
    }
    
    NOTE {
        Long id PK "Primary Key, Auto-generated"
        String content "Note text content"
        Int rating "Star rating (1-5)"
        Long sectionId FK "Foreign Key to Section"
        Long createdAt "Creation timestamp"
        Long updatedAt "Last modification timestamp"
    }
    
    SECTION ||--o{ NOTE : "has many"
    SECTION {
        String tableName "sections"
    }
    NOTE {
        String tableName "notes"
        String foreignKey "CASCADE delete"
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
        suspend getSectionById "Get section by ID"
        Flow getSectionsWithNoteCount "Get sections with note counts"
        suspend insertSection "Create new section"
        suspend updateSection "Update section"
        suspend deleteSection "Delete section"
    }
    
    NOTE_DAO {
        Flow getNotesBySection "Get notes by section"
        Flow getNotesBySectionSortedByRating "Get notes sorted by rating"
        suspend getNoteById "Get note by ID"
        suspend insertNote "Create new note"
        suspend updateNote "Update note"
        suspend deleteNote "Delete note"
    }
    
    NOTE_VIEW_MODEL {
        StateFlow currentSectionId "Current section state"
        StateFlow sortByRating "Sort preference state"
        Flow notes "Reactive notes data"
        fun setCurrentSection "Set active section"
        fun addNote "Add new note"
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
    NOTE_CARD_DATA ||--|| STAR_RATING_DATA : "contains"
    NOTE_LIST_SCREEN_DATA ||--o{ NOTE_CARD_DATA : "displays"
    NOTE_LIST_SCREEN_DATA ||--|| ADD_NOTE_SHEET_DATA : "manages"
    SECTION_LIST_DATA ||--|| NOTE_LIST_SCREEN_DATA : "feeds"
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
        ADD_NOTE[AddNoteSheet]
        NOTE_CARD[NoteCard]
        STAR_RATING[StarRating]
        SECTION_LIST[SectionList]
        
        NOTE_VM --> NOTE_LIST
        NOTE_VM --> ADD_NOTE
        NOTE_LIST --> NOTE_CARD
        NOTE_CARD --> STAR_RATING
        SECTION_VM --> SECTION_LIST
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
1. **Section** - Organizes notes into categories
   - Primary Key: `id` (Long, auto-generated)
   - Attributes: `title`, `createdAt`, `updatedAt`
   - Relationship: One-to-Many with Notes

2. **Note** - Individual note entries
   - Primary Key: `id` (Long, auto-generated)
   - Attributes: `content`, `rating` (1-5), `sectionId`, `createdAt`, `updatedAt`
   - Foreign Key: `sectionId` → Section.id (CASCADE delete)

### Service Layer Architecture

**Data Access Objects (DAOs):**
- **SectionDao**: CRUD operations for sections with aggregated note counts
- **NoteDao**: CRUD operations for notes with sorting capabilities

**ViewModels:**
- **NoteViewModel**: Manages note state, sorting, and clipboard operations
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
- **AddNoteSheet**: Modal for note creation/editing
- **NoteListScreen**: Main screen with grid layout and sorting

### Key Features Implementation

1. **Rating System**: 1-5 star scale stored as integer
2. **Section Organization**: Hierarchical note organization
3. **Reactive UI**: Flow-based data binding for real-time updates
4. **Sorting**: Toggle between chronological and rating-based sorting
5. **Clipboard Integration**: One-tap copy functionality

## Architecture Summary

The Note App follows a well-structured Android architecture with:

- **Room database** with proper foreign key relationships
- **MVVM architecture** with reactive state management
- **Material 3 design system** with custom theming
- **Component-based UI** using Jetpack Compose
- **Clean separation of concerns** across all layers

The data model supports features like note organization, rating systems, and real-time UI updates while maintaining scalability and following Android best practices.


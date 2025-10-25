package com.example.quicknotes.ui

import androidx.activity.compose.BackHandler
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDatabase
import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionWithNoteCount
import com.example.quicknotes.ui.screens.AddNoteSheet
import com.example.quicknotes.ui.screens.AddSectionSheet
import com.example.quicknotes.ui.screens.NoteListScreen
import com.example.quicknotes.ui.screens.SectionListScreen
import com.example.quicknotes.ui.theme.QuickNotesTheme
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.viewmodel.SectionViewModel
import android.app.Application

@Composable
fun NoteApp(
    application: Application,
    modifier: Modifier = Modifier
) {
    // Initialize database and view models
    val database = NoteDatabase.getDatabase(application)
    val noteViewModel: NoteViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return NoteViewModel(database.noteDao(), application) as T
            }
        }
    )
    val sectionViewModel: SectionViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return SectionViewModel(database.sectionDao()) as T
            }
        }
    )
    
    QuickNotesTheme {
        // Navigation state
        var currentScreen by remember { mutableStateOf("sections") } // "sections" or "notes"
        var currentSection by remember { mutableStateOf<SectionWithNoteCount?>(null) }
        
        // Sheet states
        var showAddNoteSheet by remember { mutableStateOf(false) }
        var showAddSectionSheet by remember { mutableStateOf(false) }
        var editingNote by remember { mutableStateOf<Note?>(null) }
        var editingSection by remember { mutableStateOf<Section?>(null) }
        
        // Debug logging
        LaunchedEffect(showAddNoteSheet) {
            android.util.Log.d("QuickNotes", "showAddNoteSheet state changed: $showAddNoteSheet")
        }
        LaunchedEffect(showAddSectionSheet) {
            android.util.Log.d("QuickNotes", "showAddSectionSheet state changed: $showAddSectionSheet")
        }
        
        when (currentScreen) {
            "sections" -> {
                SectionListScreen(
                    viewModel = sectionViewModel,
                    onSectionClick = { section ->
                        currentSection = section
                        noteViewModel.setCurrentSection(section.id)
                        currentScreen = "notes"
                    },
                    onAddSectionClick = {
                        editingSection = null
                        showAddSectionSheet = true
                    },
                    onEditSectionClick = { section ->
                        editingSection = section
                        showAddSectionSheet = true
                    },
                    modifier = modifier
                )
                
                if (showAddSectionSheet) {
                    AddSectionSheet(
                        section = editingSection,
                        onDismiss = { showAddSectionSheet = false },
                        onSave = { title ->
                            if (editingSection != null) {
                                val updatedSection = editingSection!!.copy(
                                    title = title,
                                    updatedAt = System.currentTimeMillis()
                                )
                                sectionViewModel.updateSection(updatedSection)
                            } else {
                                sectionViewModel.addSection(title)
                            }
                            showAddSectionSheet = false
                        }
                    )
                }
            }
            
            "notes" -> {
                // Intercept system back button/gesture (Samsung edge swipe)
                BackHandler {
                    currentScreen = "sections"
                    currentSection = null
                    noteViewModel.setCurrentSection(null)
                }
                
                currentSection?.let { section ->
                    NoteListScreen(
                        viewModel = noteViewModel,
                        sectionTitle = section.title,
                        onAddNote = { 
                            editingNote = null
                            showAddNoteSheet = true 
                        },
                        onEditNote = { note ->
                            editingNote = note
                            showAddNoteSheet = true
                        },
                        onBackClick = {
                            currentScreen = "sections"
                            currentSection = null
                            noteViewModel.setCurrentSection(null)
                        },
                        modifier = modifier
                    )
                    
                    if (showAddNoteSheet) {
                        AddNoteSheet(
                            note = editingNote,
                            onDismiss = { showAddNoteSheet = false },
                            onSave = { content, rating ->
                                if (editingNote != null) {
                                    val updatedNote = editingNote!!.copy(
                                        content = content,
                                        rating = rating,
                                        updatedAt = System.currentTimeMillis()
                                    )
                                    noteViewModel.updateNote(updatedNote)
                                } else {
                                    noteViewModel.addNote(content, rating)
                                }
                                showAddNoteSheet = false
                            }
                        )
                    }
                }
            }
        }
    }
}

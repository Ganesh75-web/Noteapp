package com.example.quicknotes.ui

import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import java.net.URLEncoder
import java.net.URLDecoder
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.NoteDatabase
import com.example.quicknotes.data.Section
import com.example.quicknotes.ui.screens.NoteListScreen
import com.example.quicknotes.ui.screens.SectionListScreen
import com.example.quicknotes.ui.screens.UnifiedActionSheet
import com.example.quicknotes.ui.theme.QuickNotesTheme
import com.example.quicknotes.backup.ExportData
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.viewmodel.SectionViewModel
import com.example.quicknotes.repository.NoteRepository
import com.example.quicknotes.repository.SectionRepository
import android.app.Application

@Composable
fun NoteApp(
    application: Application,
    onViewModelCreated: ((NoteViewModel) -> Unit)? = null,
    onExportRequest: ((ExportData) -> Unit)? = null,
    onImportRequest: (() -> Unit)? = null,
    modifier: Modifier = Modifier
) {
    val database = NoteDatabase.getDatabase(application)
    val noteRepository = NoteRepository(database.noteDao())
    val sectionRepository = SectionRepository(database.sectionDao())
    val noteViewModel: NoteViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return NoteViewModel(application, noteRepository, sectionRepository) as T
            }
        }
    )
    val sectionViewModel: SectionViewModel = viewModel(
        factory = object : androidx.lifecycle.ViewModelProvider.Factory {
            override fun <T : androidx.lifecycle.ViewModel> create(modelClass: Class<T>): T {
                @Suppress("UNCHECKED_CAST")
                return SectionViewModel(sectionRepository) as T
            }
        }
    )

    LaunchedEffect(noteViewModel) {
        onViewModelCreated?.invoke(noteViewModel)
    }

    QuickNotesTheme {
        val navController = rememberNavController()

        var showUnifiedActionSheet by remember { mutableStateOf(false) }
        var editingNote by remember { mutableStateOf<Note?>(null) }
        var editingSection by remember { mutableStateOf<Section?>(null) }
        var currentSectionIdForSheet by remember { mutableStateOf<Long?>(null) }

        NavHost(
            navController = navController,
            startDestination = "sections",
            modifier = modifier
        ) {
            composable("sections") {
                LaunchedEffect(Unit) {
                    sectionViewModel.setCurrentParentSection(null)
                }

                SectionListScreen(
                    sectionViewModel = sectionViewModel,
                    noteViewModel = noteViewModel,
                    onSectionClick = { section ->
                        noteViewModel.setCurrentSection(section.id)
                        val encoded = URLEncoder.encode(section.title, "UTF-8")
                        navController.navigate("notes/${section.id}?title=$encoded")
                    },
                    onAddSectionClick = {
                        editingSection = null
                        currentSectionIdForSheet = null
                        showUnifiedActionSheet = true
                    },
                    onEditSectionClick = { section ->
                        editingSection = section
                        currentSectionIdForSheet = null
                        showUnifiedActionSheet = true
                    },
                    onEditNoteClick = { note ->
                        editingNote = note
                        currentSectionIdForSheet = null
                        showUnifiedActionSheet = true
                    },
                    onExportClick = {
                        noteViewModel.exportToJson { exportData ->
                            if (exportData != null) {
                                onExportRequest?.invoke(exportData)
                            }
                        }
                    },
                    onImportClick = {
                        onImportRequest?.invoke()
                    },
                    modifier = modifier
                )

                if (showUnifiedActionSheet && currentSectionIdForSheet == null) {
                    UnifiedActionSheet(
                        isMainPage = true,
                        note = editingNote,
                        section = editingSection,
                        onDismiss = {
                            showUnifiedActionSheet = false
                            editingNote = null
                            editingSection = null
                        },
                        onSaveNote = { content, rating ->
                            noteViewModel.addNoteToMainPage(content, rating)
                            showUnifiedActionSheet = false
                            editingNote = null
                        },
                        onSaveSection = { title ->
                            if (editingSection != null) {
                                val updatedSection = editingSection!!.copy(
                                    title = title,
                                    updatedAt = System.currentTimeMillis()
                                )
                                sectionViewModel.updateSection(updatedSection)
                            } else {
                                sectionViewModel.addSection(title)
                            }
                            showUnifiedActionSheet = false
                            editingSection = null
                        }
                    )
                }
            }

            composable(
                route = "notes/{sectionId}?title={sectionTitle}",
                arguments = listOf(
                    navArgument("sectionId") { type = NavType.LongType },
                    navArgument("sectionTitle") { type = NavType.StringType; defaultValue = "Notes" }
                )
            ) { backStackEntry ->
                val sectionId = backStackEntry.arguments?.getLong("sectionId") ?: return@composable
                val encodedTitle = backStackEntry.arguments?.getString("sectionTitle") ?: "Notes"
                val sectionTitle = URLDecoder.decode(encodedTitle, "UTF-8")

                noteViewModel.setCurrentSection(sectionId)

                NoteListScreen(
                    viewModel = noteViewModel,
                    sectionViewModel = sectionViewModel,
                    currentSectionId = sectionId,
                    sectionTitle = sectionTitle,
                    onAddNote = {
                        editingNote = null
                        currentSectionIdForSheet = sectionId
                        showUnifiedActionSheet = true
                    },
                    onEditNote = { note ->
                        editingNote = note
                        currentSectionIdForSheet = sectionId
                        showUnifiedActionSheet = true
                    },
                    onBackClick = {
                        navController.popBackStack()
                    },
                    onSubsectionClick = { subsection ->
                        noteViewModel.setCurrentSection(subsection.id)
                        val encoded = URLEncoder.encode(subsection.title, "UTF-8")
                        navController.navigate("notes/${subsection.id}?title=$encoded")
                    },
                    onSubsectionEditClick = { subsectionToEdit: Section ->
                        editingSection = subsectionToEdit
                        currentSectionIdForSheet = sectionId
                        showUnifiedActionSheet = true
                    },
                    onSubsectionDeleteClick = { subsectionToDelete: Section ->
                        sectionViewModel.deleteSection(subsectionToDelete)
                    },
                    modifier = modifier
                )

                if (showUnifiedActionSheet && currentSectionIdForSheet == sectionId) {
                    UnifiedActionSheet(
                        isMainPage = false,
                        note = editingNote,
                        section = editingSection,
                        onDismiss = {
                            showUnifiedActionSheet = false
                            editingNote = null
                            editingSection = null
                        },
                        onSaveNote = { content, rating ->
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
                            showUnifiedActionSheet = false
                            editingNote = null
                        },
                        onSaveSection = { title ->
                            if (editingSection != null) {
                                val updatedSection = editingSection!!.copy(
                                    title = title,
                                    updatedAt = System.currentTimeMillis()
                                )
                                sectionViewModel.updateSection(updatedSection)
                            } else {
                                sectionViewModel.addSection(title, sectionId)
                            }
                            showUnifiedActionSheet = false
                            editingSection = null
                        }
                    )
                }
            }
        }
    }
}

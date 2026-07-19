package com.example.quicknotes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Close
import androidx.compose.material.icons.filled.IosShare
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import kotlinx.coroutines.launch
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.graphics.Color
import com.example.quicknotes.ui.theme.FABBlue
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionWithNoteCount
import com.example.quicknotes.ui.components.NoteCard
import com.example.quicknotes.ui.components.SectionCard
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.viewmodel.SectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun SectionListScreen(
    sectionViewModel: SectionViewModel,
    noteViewModel: NoteViewModel,
    onSectionClick: (SectionWithNoteCount) -> Unit,
    onAddSectionClick: () -> Unit,
    onEditSectionClick: (Section) -> Unit,
    onEditNoteClick: (Note) -> Unit,
    onExportClick: () -> Unit = {},
    onImportClick: () -> Unit = {},
    modifier: Modifier = Modifier
) {
    val sectionsWithNoteCount by sectionViewModel.sectionsWithNoteCountByParent.collectAsState(initial = emptyList())
    val notesWithoutSection by noteViewModel.notesWithoutSection.collectAsState(initial = emptyList())
    val snackbarHostState = remember { SnackbarHostState() }
    
    var sectionToDelete by remember { mutableStateOf<SectionWithNoteCount?>(null) }
    var showCopiedMessage by remember { mutableStateOf(false) }
    var showSearch by remember { mutableStateOf(false) }
    val searchQuery by noteViewModel.searchQuery.collectAsState()
    val coroutineScope = rememberCoroutineScope()
    
    val scrollBehavior = TopAppBarDefaults.pinnedScrollBehavior()
    
    Scaffold(
        modifier = modifier
            .fillMaxSize()
            .nestedScroll(scrollBehavior.nestedScrollConnection),
        topBar = {
            TopAppBar(
                title = {
                    if (showSearch) {
                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = { noteViewModel.setSearchQuery(it) },
                            placeholder = { Text("Search notes...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = "QuickNotes",
                            style = MaterialTheme.typography.headlineMedium.copy(
                                fontWeight = FontWeight.Bold
                            ),
                            modifier = Modifier.padding(start = 8.dp)
                        )
                    }
                },
                actions = {
                    if (showSearch) {
                        IconButton(onClick = {
                            showSearch = false
                            noteViewModel.setSearchQuery("")
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close search"
                            )
                        }
                    } else {
                        IconButton(onClick = { showSearch = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search notes"
                            )
                        }
                        IconButton(onClick = onExportClick) {
                            Icon(
                                imageVector = Icons.Default.IosShare,
                                contentDescription = "Export backup"
                            )
                        }
                        IconButton(onClick = onImportClick) {
                            Icon(
                                imageVector = Icons.Default.FileOpen,
                                contentDescription = "Import backup"
                            )
                        }
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background,
                    titleContentColor = MaterialTheme.colorScheme.onSurface
                ),
                scrollBehavior = scrollBehavior
            )
        },
        floatingActionButton = {
            FloatingActionButton(
                onClick = onAddSectionClick,
                containerColor = com.example.quicknotes.ui.theme.FABBlue,
                contentColor = MaterialTheme.colorScheme.onPrimary,
                modifier = Modifier.size(64.dp)
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add section",
                    modifier = Modifier.size(32.dp),
                    tint = Color.White
                )
            }
        },
        snackbarHost = {
            SnackbarHost(hostState = snackbarHostState)
        }
    ) { paddingValues ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(paddingValues)
        ) {
            if (sectionsWithNoteCount.isEmpty() && notesWithoutSection.isEmpty()) {
                // Empty state (Redesigned to match Stitch)
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.Default.Folder,
                        contentDescription = null,
                        modifier = Modifier.size(128.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.9f)
                    )
                    Spacer(modifier = Modifier.size(20.dp))
                    Text(
                        text = "No sections yet",
                        style = MaterialTheme.typography.headlineSmall.copy(
                            fontWeight = FontWeight.Bold
                        ),
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Spacer(modifier = Modifier.size(10.dp))
                    Text(
                        text = "Tap the '+' button to create your first section!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = Color(0xFFCCCCCC),
                        modifier = Modifier.padding(horizontal = 40.dp)
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    // Notes without section (if any)
                    if (notesWithoutSection.isNotEmpty()) {
                        item {
                            Text(
                                text = "Quick Notes",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        
                        items(
                            items = notesWithoutSection,
                            key = { "note_${it.id}" }
                        ) { note ->
                            NoteCard(
                                note = note,
                                onCopyClick = { content ->
                                    if (noteViewModel.copyToClipboard(content)) {
                                        showCopiedMessage = true
                                    }
                                },
                                onEditClick = onEditNoteClick,
                                onDeleteClick = { noteItem ->
                                    val deletedId = noteItem.id
                                    noteViewModel.deleteNote(noteItem)
                                    coroutineScope.launch {
                                        val result = snackbarHostState.showSnackbar(
                                            message = "Note deleted",
                                            actionLabel = "Undo"
                                        )
                                        if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                            noteViewModel.restoreNote(deletedId)
                                        } else {
                                            noteViewModel.permanentDelete(noteItem)
                                        }
                                    }
                                },
                                modifier = Modifier
                            )
                        }
                        
                        // Separator between notes and sections
                        if (sectionsWithNoteCount.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Sections",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                    
                    // Sections
                    items(
                        items = sectionsWithNoteCount,
                        key = { "section_${it.id}" }
                    ) { section ->
                        SectionCard(
                            section = section,
                            onSectionClick = onSectionClick,
                            onEditClick = { 
                                val sectionEntity = Section(section.id, section.title, section.parentSectionId, section.createdAt, section.updatedAt)
                                onEditSectionClick(sectionEntity)
                            },
                            onDeleteClick = { sectionToDelete = section },
                            modifier = Modifier
                        )
                    }
                }
            }
        }
    }
    
    // Delete confirmation dialogs
    sectionToDelete?.let { section ->
        AlertDialog(
            onDismissRequest = { sectionToDelete = null },
            title = { Text("Delete Section") },
            text = { Text("Are you sure you want to delete '${section.title}'? This will also delete all notes in this section. This action cannot be undone.") },
            confirmButton = {
                Button(
                    onClick = {
                        val sectionToDeleteEntity = Section(section.id, section.title, section.parentSectionId, section.createdAt, section.updatedAt)
                        sectionViewModel.deleteSection(sectionToDeleteEntity)
                        sectionToDelete = null
                    }
                ) {
                    Text("Delete")
                }
            },
            dismissButton = {
                Button(
                    onClick = { sectionToDelete = null }
                ) {
                    Text("Cancel")
                }
            }
        )
    }
}
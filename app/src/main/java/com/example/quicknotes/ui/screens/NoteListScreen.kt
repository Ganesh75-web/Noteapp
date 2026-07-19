package com.example.quicknotes.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.automirrored.filled.Sort
import androidx.compose.material.icons.filled.Close
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.nestedscroll.nestedScroll
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.Section
import com.example.quicknotes.data.SectionWithNoteCount
import com.example.quicknotes.ui.components.NoteCard
import com.example.quicknotes.ui.components.SectionCard
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.viewmodel.SectionViewModel

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun NoteListScreen(
    viewModel: NoteViewModel,
    sectionViewModel: SectionViewModel,
    currentSectionId: Long,
    sectionTitle: String,
    onAddNote: () -> Unit,
    onEditNote: (Note) -> Unit,
    onBackClick: () -> Unit,
    onSubsectionClick: (SectionWithNoteCount) -> Unit,
onSubsectionEditClick: (Section) -> Unit,
onSubsectionDeleteClick: (Section) -> Unit,
    modifier: Modifier = Modifier
) {
    val notes by viewModel.notes.collectAsState(initial = emptyList())
    val subsections by sectionViewModel.sectionsWithNoteCountByParent.collectAsState(initial = emptyList())
    val sortByRating by viewModel.sortByRating.collectAsState()
    val snackbarHostState = remember { SnackbarHostState() }

    LaunchedEffect(currentSectionId) {
        sectionViewModel.setCurrentParentSection(currentSectionId)
    }
    
    var showCopiedMessage by remember { mutableStateOf(false) }
    var sectionToDelete by remember { mutableStateOf<SectionWithNoteCount?>(null) }
    var showSearch by remember { mutableStateOf(false) }
    val searchQuery by viewModel.searchQuery.collectAsState()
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
                            onValueChange = { viewModel.setSearchQuery(it) },
                            placeholder = { Text("Search notes...") },
                            singleLine = true,
                            modifier = Modifier.fillMaxWidth()
                        )
                    } else {
                        Text(
                            text = sectionTitle,
                            style = MaterialTheme.typography.titleLarge.copy(
                                fontWeight = FontWeight.Medium
                            )
                        )
                    }
                },
                navigationIcon = {
                    if (showSearch) {
                        IconButton(onClick = {
                            showSearch = false
                            viewModel.setSearchQuery("")
                        }) {
                            Icon(
                                imageVector = Icons.Default.Close,
                                contentDescription = "Close search"
                            )
                        }
                    } else {
                        IconButton(onClick = onBackClick) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.ArrowBack,
                                contentDescription = "Back to sections"
                            )
                        }
                    }
                },
                actions = {
                    if (!showSearch) {
                        IconButton(onClick = { showSearch = true }) {
                            Icon(
                                imageVector = Icons.Default.Search,
                                contentDescription = "Search notes"
                            )
                        }
                        IconButton(
                            onClick = { viewModel.toggleSortByRating() }
                        ) {
                            Icon(
                                imageVector = Icons.AutoMirrored.Filled.Sort,
                                contentDescription = "Sort notes",
                                tint = if (sortByRating) MaterialTheme.colorScheme.primary else MaterialTheme.colorScheme.onSurfaceVariant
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
                onClick = onAddNote,
                containerColor = MaterialTheme.colorScheme.primary,
                contentColor = MaterialTheme.colorScheme.onPrimary
            ) {
                Icon(
                    imageVector = Icons.Default.Add,
                    contentDescription = "Add note",
                    modifier = Modifier.size(24.dp)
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
            if (notes.isEmpty() && subsections.isEmpty()) {
                // Empty state - no notes AND no subsections
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(16.dp),
                    horizontalAlignment = Alignment.CenterHorizontally,
                    verticalArrangement = Arrangement.Center
                ) {
                    Icon(
                        imageVector = Icons.AutoMirrored.Filled.Sort,
                        contentDescription = null,
                        modifier = Modifier.size(64.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant.copy(alpha = 0.6f)
                    )
                    Spacer(modifier = Modifier.size(16.dp))
                    Text(
                        text = "No content yet",
                        style = MaterialTheme.typography.titleLarge,
                        color = MaterialTheme.colorScheme.onSurface
                    )
                    Text(
                        text = "Tap the '+' button to add notes or create subsections!",
                        style = MaterialTheme.typography.bodyMedium,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            } else {
                LazyColumn(
                    modifier = Modifier.fillMaxSize(),
                    verticalArrangement = Arrangement.spacedBy(16.dp),
                    contentPadding = androidx.compose.foundation.layout.PaddingValues(16.dp)
                ) {
                    // Subsections (if any)
                    if (subsections.isNotEmpty()) {
                        item {
                            Text(
                                text = "Subsections",
                                style = MaterialTheme.typography.titleMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = MaterialTheme.colorScheme.onSurface,
                                modifier = Modifier.padding(bottom = 8.dp)
                            )
                        }
                        
                        items(
                            items = subsections,
                            key = { "subsection_${it.id}" }
                        ) { section ->
                            SectionCard(
                                section = section,
                                onSectionClick = onSubsectionClick,
                                onEditClick = { 
                                    // Convert SectionWithNoteCount to Section for editing
                                    val sectionEntity = Section(section.id, section.title, section.parentSectionId, section.createdAt, section.updatedAt)
                                    onSubsectionEditClick(sectionEntity)
                                },
                                onDeleteClick = { 
                                    sectionToDelete = section
                                },
                                modifier = Modifier
                            )
                        }
                        
                        // Separator between subsections and notes
                        if (notes.isNotEmpty()) {
                            item {
                                Spacer(modifier = Modifier.size(16.dp))
                                Text(
                                    text = "Notes",
                                    style = MaterialTheme.typography.titleMedium.copy(
                                        fontWeight = FontWeight.Medium
                                    ),
                                    color = MaterialTheme.colorScheme.onSurface,
                                    modifier = Modifier.padding(bottom = 8.dp)
                                )
                            }
                        }
                    }
                    
                    // Notes
                    items(
                        items = notes,
                        key = { it.id }
                    ) { note ->
                        NoteCard(
                            note = note,
                            onCopyClick = { content ->
                                if (viewModel.copyToClipboard(content)) {
                                    showCopiedMessage = true
                                }
                            },
                            onEditClick = onEditNote,
                            onDeleteClick = { noteItem ->
                                val deletedId = noteItem.id
                                viewModel.deleteNote(noteItem)
                                coroutineScope.launch {
                                    val result = snackbarHostState.showSnackbar(
                                        message = "Note deleted",
                                        actionLabel = "Undo"
                                    )
                                    if (result == androidx.compose.material3.SnackbarResult.ActionPerformed) {
                                        viewModel.restoreNote(deletedId)
                                    } else {
                                        viewModel.permanentDelete(noteItem)
                                    }
                                }
                            },
                            modifier = Modifier
                        )
                    }
                }
            }
            
        }
    }
    
    // Show copied message
    if (showCopiedMessage) {
        LaunchedEffect(showCopiedMessage) {
            snackbarHostState.showSnackbar("Copied!")
            showCopiedMessage = false
        }
    }
    
    // Delete confirmation dialog for subsections
    sectionToDelete?.let { section ->
        AlertDialog(
            onDismissRequest = { sectionToDelete = null },
            title = { Text("Delete Subsection") },
            text = { 
                if (section.noteCount > 0) {
                    Text("Are you sure you want to delete '${section.title}'? This will also delete all ${section.noteCount} note(s) in this subsection. This action cannot be undone.")
                } else {
                    Text("Are you sure you want to delete '${section.title}'? This action cannot be undone.")
                }
            },
            confirmButton = {
                Button(
                    onClick = {
                        val sectionEntity = Section(section.id, section.title, section.parentSectionId, section.createdAt, section.updatedAt)
                        onSubsectionDeleteClick(sectionEntity)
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

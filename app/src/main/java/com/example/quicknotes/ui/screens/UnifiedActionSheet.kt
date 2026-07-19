package com.example.quicknotes.ui.screens

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.quicknotes.ui.theme.IOSBlue
import com.example.quicknotes.ui.theme.InputBackground
import com.example.quicknotes.ui.theme.InputBorder
import com.example.quicknotes.ui.theme.InputBorderDark
import com.example.quicknotes.ui.theme.StarYellow
import com.example.quicknotes.ui.theme.HandleGray
import com.example.quicknotes.ui.theme.TextGray
import com.example.quicknotes.data.Note
import com.example.quicknotes.data.Section

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun UnifiedActionSheet(
    isMainPage: Boolean,
    note: Note? = null,
    section: Section? = null,
    onDismiss: () -> Unit,
    onSaveNote: (String, Int) -> Unit,
    onSaveSection: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val sheetState = rememberModalBottomSheetState(
        skipPartiallyExpanded = true
    )
    
    // Form states
    var noteContent by remember(note?.content) { mutableStateOf(note?.content ?: "") }
    var noteRating by remember(note?.rating) { mutableStateOf(note?.rating ?: 1) }
    var sectionTitle by remember(section?.title) { mutableStateOf(section?.title ?: "") }
    
    // State to track which form is currently shown
    var showNoteForm by remember { mutableStateOf(false) }
    var showSectionForm by remember { mutableStateOf(false) }
    
    // Initialize form visibility based on context and existing data
    LaunchedEffect(isMainPage, note, section) {
        if (note != null) {
            showNoteForm = true
            showSectionForm = false
        } else if (section != null) {
            showNoteForm = false
            showSectionForm = true
        } else {
            // Default based on page context
            if (isMainPage) {
                showSectionForm = true
                showNoteForm = false
            } else {
                showNoteForm = true
                showSectionForm = false
            }
        }
    }
    
    ModalBottomSheet(
        onDismissRequest = onDismiss,
        sheetState = sheetState,
        modifier = modifier,
        containerColor = com.example.quicknotes.ui.theme.SheetBackground,
        shape = RoundedCornerShape(topStart = 30.dp, topEnd = 30.dp),
        dragHandle = {
            Box(
                modifier = Modifier
                    .width(40.dp)
                    .height(5.dp)
                    .background(
                        color = HandleGray.copy(alpha = 0.6f),
                        shape = RoundedCornerShape(2.5.dp)
                    )
            )
        }
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 24.dp)
                .padding(top = 12.dp)
                .padding(bottom = 40.dp)
                .verticalScroll(rememberScrollState()),
            verticalArrangement = Arrangement.spacedBy(24.dp),
            horizontalAlignment = Alignment.CenterHorizontally
        ) {
            
            if (isMainPage) {
                if (showSectionForm) {
                    // Main Page: Show Create Section form directly (Redesigned)
                    Text(
                        text = if (section == null) "Create Section" else "Edit Section",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    TextField(
                        value = sectionTitle,
                        onValueChange = { sectionTitle = it },
                        placeholder = { 
                            Text(
                                "New Section...",
                                color = TextGray
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = IOSBlue,
                            unfocusedIndicatorColor = InputBorderDark,
                            disabledIndicatorColor = InputBorderDark,
                            cursorColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = false,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            color = Color.White
                        )
                    )
                    
                    Button(
                        onClick = {
                            if (sectionTitle.isNotBlank()) {
                                onSaveSection(sectionTitle.trim())
                            }
                        },
                        enabled = sectionTitle.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Create Section",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        )
                    }
                    
                    // Secondary action: Add Note (with icon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = IOSBlue,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                showNoteForm = true
                                showSectionForm = false
                                noteContent = ""
                                noteRating = 1
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = IOSBlue
                            )
                        ) {
                            Text(
                                "Add Note",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp
                                )
                            )
                        }
                    }
                }
                
                if (showNoteForm) {
                    // Note form (Redesigned)
                    Text(
                        text = if (note == null) "Add Note" else "Edit Note",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    TextField(
                        value = noteContent,
                        onValueChange = { noteContent = it },
                        placeholder = { 
                            Text(
                                "New Note...",
                                color = TextGray
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = InputBackground,
                            unfocusedContainerColor = InputBackground,
                            disabledContainerColor = InputBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            color = Color.White
                        )
                    )
                    
                    // Rating selector (Updated styling)
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Rating",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Stars (1-5 rating)
                            for (i in 1..5) {
                                val isFilled = i <= noteRating
                                
                                IconButton(
                                    onClick = { noteRating = i },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (isFilled) StarYellow else HandleGray,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            
                            Text(
                                text = "$noteRating/5",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextGray,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    
                    Button(
                        onClick = {
                            if (noteContent.isNotBlank()) {
                                onSaveNote(noteContent.trim(), noteRating)
                            }
                        },
                        enabled = noteContent.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Add Note",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            )
                        )
                    }
                    
                    // Secondary action: Create Section (with icon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = IOSBlue,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                showSectionForm = true
                                showNoteForm = false
                                sectionTitle = ""
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = IOSBlue
                            )
                        ) {
                            Text(
                                "Create Section",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp
                                )
                            )
                        }
                    }
                }
                
            } else {
                if (showNoteForm) {
                    // Section Detail Page: Show Add Note form directly (Redesigned)
                    Text(
                        text = if (note == null) "Add Note" else "Edit Note",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    TextField(
                        value = noteContent,
                        onValueChange = { noteContent = it },
                        placeholder = { 
                            Text(
                                "New Note...",
                                color = TextGray
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = InputBackground,
                            unfocusedContainerColor = InputBackground,
                            disabledContainerColor = InputBackground,
                            focusedIndicatorColor = Color.Transparent,
                            unfocusedIndicatorColor = Color.Transparent,
                            disabledIndicatorColor = Color.Transparent,
                            cursorColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(10.dp),
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Default
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            color = Color.White
                        )
                    )
                    
                    // Rating selector (Updated styling)
                    Column(
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = "Rating",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            ),
                            color = Color.White,
                            modifier = Modifier.padding(bottom = 8.dp)
                        )
                        
                        Row(
                            horizontalArrangement = Arrangement.spacedBy(4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            // Stars (1-5 rating)
                            for (i in 1..5) {
                                val isFilled = i <= noteRating
                                
                                IconButton(
                                    onClick = { noteRating = i },
                                    modifier = Modifier.size(36.dp)
                                ) {
                                    Icon(
                                        imageVector = Icons.Filled.Star,
                                        contentDescription = null,
                                        tint = if (isFilled) StarYellow else HandleGray,
                                        modifier = Modifier.size(36.dp)
                                    )
                                }
                            }
                            
                            Text(
                                text = "$noteRating/5",
                                style = MaterialTheme.typography.bodyMedium.copy(
                                    fontWeight = FontWeight.Medium
                                ),
                                color = TextGray,
                                modifier = Modifier.padding(start = 8.dp)
                            )
                        }
                    }
                    
                    Button(
                        onClick = {
                            if (noteContent.isNotBlank()) {
                                onSaveNote(noteContent.trim(), noteRating)
                            }
                        },
                        enabled = noteContent.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Add Note",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.SemiBold,
                                fontSize = 17.sp
                            )
                        )
                    }
                    
                    // Secondary action: Create Section (with icon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = IOSBlue,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                showSectionForm = true
                                showNoteForm = false
                                sectionTitle = ""
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = IOSBlue
                            )
                        ) {
                            Text(
                                "Create Section",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp
                                )
                            )
                        }
                    }
                }
                
                if (showSectionForm) {
                    // Section form (Redesigned)
                    Text(
                        text = if (section == null) "Create Section" else "Edit Section",
                        style = MaterialTheme.typography.titleLarge.copy(
                            fontWeight = FontWeight.SemiBold,
                            fontSize = 17.sp
                        ),
                        textAlign = TextAlign.Center,
                        modifier = Modifier.fillMaxWidth()
                    )
                    
                    TextField(
                        value = sectionTitle,
                        onValueChange = { sectionTitle = it },
                        placeholder = { 
                            Text(
                                "New Section...",
                                color = TextGray
                            ) 
                        },
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(150.dp),
                        colors = TextFieldDefaults.colors(
                            focusedContainerColor = Color.Transparent,
                            unfocusedContainerColor = Color.Transparent,
                            disabledContainerColor = Color.Transparent,
                            focusedIndicatorColor = IOSBlue,
                            unfocusedIndicatorColor = InputBorderDark,
                            disabledIndicatorColor = InputBorderDark,
                            cursorColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp),
                        singleLine = false,
                        maxLines = 8,
                        keyboardOptions = KeyboardOptions(
                            capitalization = KeyboardCapitalization.Sentences,
                            imeAction = ImeAction.Done
                        ),
                        textStyle = MaterialTheme.typography.bodyLarge.copy(
                            fontSize = 17.sp,
                            color = Color.White
                        )
                    )
                    
                    Button(
                        onClick = {
                            if (sectionTitle.isNotBlank()) {
                                onSaveSection(sectionTitle.trim())
                            }
                        },
                        enabled = sectionTitle.isNotBlank(),
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(52.dp),
                        colors = ButtonDefaults.buttonColors(
                            containerColor = IOSBlue
                        ),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Text(
                            "Create Section",
                            style = MaterialTheme.typography.bodyLarge.copy(
                                fontWeight = FontWeight.Bold,
                                fontSize = 17.sp
                            )
                        )
                    }
                    
                    // Secondary action: Add Note (with icon)
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.Center,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Box(
                            modifier = Modifier
                                .size(24.dp)
                                .background(
                                    color = IOSBlue,
                                    shape = CircleShape
                                ),
                            contentAlignment = Alignment.Center
                        ) {
                            Icon(
                                imageVector = Icons.Default.Add,
                                contentDescription = null,
                                tint = Color.White,
                                modifier = Modifier.size(16.dp)
                            )
                        }
                        Spacer(modifier = Modifier.width(8.dp))
                        TextButton(
                            onClick = {
                                showNoteForm = true
                                showSectionForm = false
                                noteContent = ""
                                noteRating = 1
                            },
                            colors = ButtonDefaults.textButtonColors(
                                contentColor = IOSBlue
                            )
                        ) {
                            Text(
                                "Add Note",
                                style = MaterialTheme.typography.bodyLarge.copy(
                                    fontWeight = FontWeight.Medium,
                                    fontSize = 17.sp
                                )
                            )
                        }
                    }
                }
            }
        }
    }
}

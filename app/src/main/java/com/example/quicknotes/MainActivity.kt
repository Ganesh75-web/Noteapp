package com.example.quicknotes

import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.platform.LocalContext
import com.example.quicknotes.backup.BackupResult
import com.example.quicknotes.backup.ExportData
import com.example.quicknotes.ui.NoteApp
import com.example.quicknotes.ui.theme.QuickNotesTheme
import com.example.quicknotes.viewmodel.NoteViewModel
import com.example.quicknotes.ui.components.ExportResultDialog
import com.example.quicknotes.ui.components.ImportResultDialog
import com.example.quicknotes.ui.components.ImportErrorDialog

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        setContent {
            QuickNotesTheme {
                Surface(
                    modifier = Modifier.fillMaxSize(),
                    color = MaterialTheme.colorScheme.background
                ) {
                    MainScreen(application = application)
                }
            }
        }
    }
}

@Composable
fun MainScreen(application: android.app.Application) {
    val context = LocalContext.current
    var pendingExportData by remember { mutableStateOf<ExportData?>(null) }
    var noteViewModel by remember { mutableStateOf<NoteViewModel?>(null) }

    // Result dialog state
    var exportResultToShow by remember { mutableStateOf<ExportData?>(null) }
    var importResultToShow by remember { mutableStateOf<BackupResult?>(null) }
    var importErrorToShow by remember { mutableStateOf<String?>(null) }

    val exportLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/json")
    ) { uri: Uri? ->
        val exportData = pendingExportData
        if (uri != null && exportData != null) {
            try {
                context.contentResolver.openOutputStream(uri)?.use { os ->
                    os.write(exportData.json.toByteArray(Charsets.UTF_8))
                }
                exportResultToShow = exportData
            } catch (e: Exception) {
                Toast.makeText(context, "Failed to save backup", Toast.LENGTH_SHORT).show()
            }
        }
        pendingExportData = null
    }

    val importLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri: Uri? ->
        if (uri != null) {
            val vm = noteViewModel ?: return@rememberLauncherForActivityResult
            vm.importFromUri(uri) { result ->
                if (result != null) {
                    importResultToShow = result
                } else {
                    importErrorToShow = "Import failed. Check file format."
                }
            }
        }
    }

    NoteApp(
        application = application,
        onViewModelCreated = { vm -> noteViewModel = vm },
        onExportRequest = { exportData ->
            pendingExportData = exportData
            val timestamp = java.text.SimpleDateFormat("yyyyMMdd_HHmmss", java.util.Locale.US).format(java.util.Date())
            exportLauncher.launch("quicknotes_backup_$timestamp.json")
        },
        onImportRequest = {
            importLauncher.launch(arrayOf("application/json"))
        }
    )

    // Durable result dialogs
    exportResultToShow?.let { data ->
        ExportResultDialog(
            exportData = data,
            onDismiss = { exportResultToShow = null }
        )
    }

    importResultToShow?.let { result ->
        ImportResultDialog(
            result = result,
            onDismiss = { importResultToShow = null }
        )
    }

    importErrorToShow?.let { error ->
        ImportErrorDialog(
            message = error,
            onDismiss = { importErrorToShow = null }
        )
    }
}

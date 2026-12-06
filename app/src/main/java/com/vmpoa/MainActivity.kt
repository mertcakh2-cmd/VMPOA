package com.vmpoa

import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.CloudUpload
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val Ink = Color(0xFF17233A)
private val Blue = Color(0xFF315FEA)
private val PaleBlue = Color(0xFFEEF3FF)
private val Muted = Color(0xFF667085)
private val Canvas = Color(0xFFF7F8FC)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = lightColorScheme(
                primary = Blue,
                onPrimary = Color.White,
                background = Canvas,
                surface = Color.White,
                onSurface = Ink,
                secondary = Color(0xFF536B9B)
            )) {
                VmpoaApp(
                    onPickFile = { /* handled by Compose launcher */ }
                )
            }
        }
    }
}

private data class ConsoleLine(val time: String, val message: String)

@OptIn(ExperimentalMaterial3Api::class)
@Composable
private fun VmpoaApp(onPickFile: () -> Unit) {
    val context = androidx.compose.ui.platform.LocalContext.current
    var selectedName by remember { mutableStateOf<String?>(null) }
    var selectedUri by remember { mutableStateOf<Uri?>(null) }
    var isArchive by remember { mutableStateOf(false) }
    var showTutorial by remember {
        mutableStateOf(!context.getSharedPreferences("vmpoa", 0).getBoolean("tutorial_seen", false))
    }
    val console = remember { mutableStateListOf<ConsoleLine>() }

    fun log(message: String) {
        console.add(0, ConsoleLine(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()), message))
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) {
                // Some document providers do not offer persistable permissions.
            }
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Selected file"
            val lower = name.lowercase(Locale.ROOT)
            val archive = lower.endsWith(".tar.gz") || lower.endsWith(".tgz")
            val bootable = listOf(".iso", ".img", ".qcow2", ".vhd", ".vhdx", ".raw").any(lower::endsWith)
            selectedName = name
            selectedUri = uri
            isArchive = archive
            log(if (archive) "Archive selected: $name (extract before booting)" else if (bootable) "Disk image selected: $name" else "File selected: $name (format may not be supported)")
        }
    }

    Scaffold(containerColor = Canvas) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(16.dp)
        ) {
            item {
                Row(
                    modifier = Modifier.fillMaxWidth().padding(top = 22.dp, bottom = 2.dp),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Column {
                        Text("VMPOA", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
                        Text("Your virtual machine workspace", style = MaterialTheme.typography.bodyMedium, color = Muted)
                    }
                    Surface(shape = CircleShape, color = PaleBlue, modifier = Modifier.size(48.dp)) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Computer, contentDescription = null, tint = Blue)
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(24.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Column(Modifier.fillMaxWidth().padding(20.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Surface(shape = RoundedCornerShape(12.dp), color = PaleBlue, modifier = Modifier.size(44.dp)) {
                                Box(contentAlignment = Alignment.Center) {
                                    Icon(Icons.Default.CloudUpload, contentDescription = null, tint = Blue)
                                }
                            }
                            Column(Modifier.padding(start = 12.dp)) {
                                Text("Get started", style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
                                Text("Choose a disk image or archive", color = Muted, style = MaterialTheme.typography.bodySmall)
                            }
                        }
                        Spacer(Modifier.height(18.dp))
                        OutlinedButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                            Icon(Icons.Default.Description, contentDescription = null)
                            Text("  Browse files")
                        }
                        if (selectedName != null) {
                            Spacer(Modifier.height(12.dp))
                            Surface(color = PaleBlue, shape = RoundedCornerShape(14.dp), modifier = Modifier.fillMaxWidth()) {
                                Row(Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Default.CheckCircle, contentDescription = null, tint = Blue, modifier = Modifier.size(20.dp))
                                    Text(selectedName!!, modifier = Modifier.padding(start = 9.dp).weight(1f), maxLines = 1, overflow = TextOverflow.Ellipsis, color = Ink)
                                }
                            }
                            Spacer(Modifier.height(12.dp))
                            Button(
                                onClick = {
                                    val message = if (isArchive) "Archives are not bootable. Extract the .tar.gz contents first." else "Image is ready to configure. A VM runtime engine is not bundled in this starter yet."
                                    log(message)
                                },
                                enabled = selectedUri != null && !isArchive,
                                modifier = Modifier.fillMaxWidth()
                            ) {
                                Icon(Icons.Default.PlayArrow, contentDescription = null)
                                Text("  Prepare virtual machine")
                            }
                        }
                        Text("ISO · IMG · QCOW2 · VHDX · TAR.GZ", modifier = Modifier.padding(top = 12.dp), color = Muted, style = MaterialTheme.typography.labelSmall)
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = PaleBlue)) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Blue, modifier = Modifier.padding(top = 2.dp))
                        Column(Modifier.padding(start = 12.dp)) {
                            Text("Runtime status", fontWeight = FontWeight.SemiBold, color = Ink)
                            Text("This starter includes the Android interface and file picker. Booting guest operating systems requires a compatible VM engine, which is not included yet.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = Blue)
                    Text("  Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                    Spacer(Modifier.weight(1f))
                    Text("LIVE LOG", style = MaterialTheme.typography.labelSmall, color = Muted)
                }
            }
            if (console.isEmpty()) {
                item {
                    Card(shape = RoundedCornerShape(18.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Text("Waiting for activity…\nChoose a file to see events here.", modifier = Modifier.fillMaxWidth().padding(18.dp), color = Muted, style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else {
                items(console) { line ->
                    Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                        Row(Modifier.fillMaxWidth().padding(horizontal = 14.dp, vertical = 11.dp), verticalAlignment = Alignment.Top) {
                            Text(line.time, color = Blue, style = MaterialTheme.typography.labelSmall)
                            Text(line.message, modifier = Modifier.padding(start = 10.dp).weight(1f), color = Ink, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item { Spacer(Modifier.height(12.dp)) }
        }
    }

    if (showTutorial) {
        AlertDialog(
            onDismissRequest = {
                showTutorial = false
                context.getSharedPreferences("vmpoa", 0).edit().putBoolean("tutorial_seen", true).apply()
            },
            icon = { Icon(Icons.Default.Computer, contentDescription = null, tint = Blue) },
            title = { Text("Welcome to VMPOA") },
            text = {
                Column {
                    Text("A simple place to prepare virtual machine files.")
                    Spacer(Modifier.height(12.dp))
                    Text("1. Browse and select an image from your device.\n2. Review file status and console messages.\n3. Prepare the image when a supported runtime is available.")
                    Spacer(Modifier.height(10.dp))
                    Text("ISO and disk images can be boot media. TAR.GZ files are archives and must be extracted first.", color = Muted, style = MaterialTheme.typography.bodySmall)
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    showTutorial = false
                    context.getSharedPreferences("vmpoa", 0).edit().putBoolean("tutorial_seen", true).apply()
                    log("Welcome tutorial completed")
                }) { Text("Let’s go") }
            }
        )
    }
}

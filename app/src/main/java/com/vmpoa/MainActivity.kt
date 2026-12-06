package com.vmpoa

import android.app.DownloadManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.os.Environment
import android.provider.OpenableColumns
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.layout.Arrangement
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
import androidx.compose.material.icons.filled.Android
import androidx.compose.material.icons.filled.CloudDownload
import androidx.compose.material.icons.filled.Computer
import androidx.compose.material.icons.filled.Description
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.PlayArrow
import androidx.compose.material.icons.filled.Terminal
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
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
import kotlinx.coroutines.delay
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
                primary = Blue, onPrimary = Color.White, background = Canvas,
                surface = Color.White, onSurface = Ink, secondary = Color(0xFF536B9B)
            )) { VmpoaApp() }
        }
    }
}

private data class ConsoleLine(val time: String, val message: String)
private data class ImageItem(
    val name: String,
    val family: String,
    val description: String,
    val url: String? = null,
    val fileName: String? = null,
    val officialPage: String? = null
)

private val imageCatalog = listOf(
    ImageItem(
        "Ubuntu Desktop", "Linux · PC",
        "A popular Linux desktop installer for 64-bit PCs. This is a large installer ISO; check available storage and the official checksum before use.",
        "https://releases.ubuntu.com/24.04/ubuntu-24.04.5.1-desktop-amd64.iso",
        "ubuntu-desktop-amd64.iso", "https://ubuntu.com/download/desktop"
    ),
    ImageItem(
        "Debian netinst", "Linux · PC",
        "A compact 64-bit Debian network installer. Internet access is needed during installation to download most packages.",
        "https://cdimage.debian.org/debian-cd/current/amd64/iso-cd/debian-13.8.0-amd64-netinst.iso",
        "debian-amd64-netinst.iso", "https://www.debian.org/download"
    ),
    ImageItem(
        "Fedora Workstation", "Linux · PC",
        "Fedora's live desktop installer for 64-bit PCs. Review Fedora's official download page for the latest image and verification information.",
        "https://download.fedoraproject.org/pub/fedora/linux/releases/45/Workstation/x86_64/iso/Fedora-Workstation-Live-x86_64-45-1.0.iso",
        "fedora-workstation.iso", "https://fedoraproject.org/workstation/download"
    ),
    ImageItem(
        "Android-x86", "Android · PC image",
        "An Android-x86 project image intended for compatible PC hardware/emulators. It is not an Android phone partition and does not install Android onto this phone.",
        "https://sourceforge.net/projects/android-x86/files/Release%209.0/android-x86_64-9.0-r2.iso/download",
        "android-x86.iso", "https://www.android-x86.org/download.html"
    ),
    ImageItem(
        "Windows 11", "Windows · PC",
        "Get Windows installation media from Microsoft. Download availability and requirements are managed on Microsoft's official page.",
        officialPage = "https://www.microsoft.com/software-download/windows11"
    ),
    ImageItem(
        "macOS", "macOS · Mac",
        "macOS virtualization is limited to supported Apple hardware and Apple's licensing terms. VMPOA does not provide macOS images; use Apple's official Mac App Store and documentation.",
        officialPage = "https://support.apple.com/macos"
    )
)

@Composable
private fun VmpoaApp() {
    val context = androidx.compose.ui.platform.LocalContext.current
    var tab by remember { mutableStateOf("Android") }
    var selectedImage by remember { mutableStateOf<ImageItem?>(null) }
    var pickedFile by remember { mutableStateOf<String?>(null) }
    var pickedUri by remember { mutableStateOf<Uri?>(null) }
    var downloadId by remember { mutableLongStateOf(-1L) }
    var downloadStatus by remember { mutableStateOf<String?>(null) }
    var tutorial by remember { mutableStateOf(!context.getSharedPreferences("vmpoa", 0).getBoolean("tutorial_seen", false)) }
    val console = remember { mutableStateListOf<ConsoleLine>() }

    fun log(message: String) {
        console.add(0, ConsoleLine(SimpleDateFormat("HH:mm:ss", Locale.getDefault()).format(Date()), message))
        if (console.size > 60) console.removeAt(console.lastIndex)
    }

    val filePicker = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            try {
                context.contentResolver.takePersistableUriPermission(uri, Intent.FLAG_GRANT_READ_URI_PERMISSION)
            } catch (_: SecurityException) { }
            val name = context.contentResolver.query(uri, arrayOf(OpenableColumns.DISPLAY_NAME), null, null, null)
                ?.use { cursor -> if (cursor.moveToFirst()) cursor.getString(0) else null }
                ?: uri.lastPathSegment?.substringAfterLast('/') ?: "Selected file"
            pickedFile = name
            pickedUri = uri
            log("Selected $name. VM boot is not available until an emulator runtime is integrated.")
        }
    }

    LaunchedEffect(downloadId) {
        if (downloadId < 0L) return@LaunchedEffect
        val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
        while (true) {
            val query = DownloadManager.Query().setFilterById(downloadId)
            manager.query(query)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    when (cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_STATUS))) {
                        DownloadManager.STATUS_SUCCESSFUL -> {
                            downloadStatus = "Download complete · Downloads/VMPOA"
                            log("Download completed. Find the image in Downloads/VMPOA.")
                            return@LaunchedEffect
                        }
                        DownloadManager.STATUS_FAILED -> {
                            val reason = cursor.getInt(cursor.getColumnIndexOrThrow(DownloadManager.COLUMN_REASON))
                            downloadStatus = "Download failed (code $reason). Check the official page."
                            log("Download failed (code $reason).")
                            return@LaunchedEffect
                        }
                        DownloadManager.STATUS_RUNNING -> downloadStatus = "Downloading image…"
                        DownloadManager.STATUS_PENDING, DownloadManager.STATUS_PAUSED -> downloadStatus = "Download queued…"
                    }
                } else {
                    downloadStatus = "Download not found"
                    return@LaunchedEffect
                }
            }
            delay(1200)
        }
    }

    fun fetchImage(item: ImageItem) {
        val directUrl = item.url
        if (directUrl == null) {
            item.officialPage?.let { page ->
                runCatching { context.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(page))) }
                    .onSuccess { log("Opened official ${item.name} download page.") }
                    .onFailure { log("Could not open official page: ${it.message}") }
            }
            return
        }
        try {
            val request = DownloadManager.Request(Uri.parse(directUrl))
                .setTitle(item.name)
                .setDescription("VMPOA image download · verify it using the publisher's official checksum")
                .setNotificationVisibility(DownloadManager.Request.VISIBILITY_VISIBLE_NOTIFY_COMPLETED)
                .setAllowedOverMetered(true)
                .setAllowedOverRoaming(false)
                .setDestinationInExternalFilesDir(context, Environment.DIRECTORY_DOWNLOADS, "VMPOA/${item.fileName}")
            val manager = context.getSystemService(Context.DOWNLOAD_SERVICE) as DownloadManager
            downloadId = manager.enqueue(request)
            downloadStatus = "Download queued…"
            log("Queued ${item.name}. Large ISO downloads use mobile data unless disabled in Android settings.")
        } catch (error: Exception) {
            downloadStatus = "Could not start download"
            log("Could not start ${item.name} download: ${error.message}")
        }
    }

    val tabItems = when (tab) {
        "Android" -> imageCatalog.filter { it.family.startsWith("Android") }
        "PC" -> imageCatalog.filter { !it.family.startsWith("Android") }
        else -> imageCatalog
    }

    Scaffold(
        containerColor = Canvas,
        bottomBar = {
            NavigationBar(containerColor = Color.White) {
                listOf("Android", "PC", "Fetcher").forEach { label ->
                    val icon = when (label) { "Android" -> Icons.Default.Android; "PC" -> Icons.Default.Computer; else -> Icons.Default.CloudDownload }
                    NavigationBarItem(selected = tab == label, onClick = { tab = label }, icon = { Icon(icon, contentDescription = null) }, label = { Text(label) })
                }
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier.fillMaxSize().padding(padding).padding(horizontal = 20.dp),
            verticalArrangement = Arrangement.spacedBy(14.dp)
        ) {
            item {
                Row(Modifier.fillMaxWidth().padding(top = 20.dp), verticalAlignment = Alignment.CenterVertically) {
                    Column(Modifier.weight(1f)) {
                        Text("VMPOA", style = MaterialTheme.typography.headlineSmall, fontWeight = FontWeight.Bold, color = Ink)
                        Text("Images, downloads & virtual machines", color = Muted)
                    }
                    Surface(shape = CircleShape, color = PaleBlue, modifier = Modifier.size(46.dp)) {
                        androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                            Icon(Icons.Default.Computer, contentDescription = null, tint = Blue)
                        }
                    }
                }
            }
            item {
                Card(shape = RoundedCornerShape(20.dp), colors = CardDefaults.cardColors(containerColor = PaleBlue)) {
                    Row(Modifier.fillMaxWidth().padding(15.dp), verticalAlignment = Alignment.Top) {
                        Icon(Icons.Default.Info, contentDescription = null, tint = Blue)
                        Column(Modifier.padding(start = 10.dp)) {
                            Text("Downloads work; booting does not yet", fontWeight = FontWeight.SemiBold, color = Ink)
                            Text("VMPOA can fetch selected images and open local files. Running Android, Linux, Windows, or macOS still needs a compatible VM engine, which is not included. No phone partitions are changed.", color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
            item {
                Text(when (tab) {
                    "Android" -> "Android images"
                    "PC" -> "PC operating systems"
                    else -> "Image fetcher"
                }, style = MaterialTheme.typography.titleLarge, fontWeight = FontWeight.Bold, color = Ink)
                Text(when (tab) {
                    "Android" -> "Android-x86 is for compatible PCs, not a phone install."
                    "PC" -> "Browse Linux, Windows, and macOS information."
                    else -> "Choose an image to review details and fetch it from its publisher."
                }, color = Muted, style = MaterialTheme.typography.bodySmall)
            }
            if (tab == "Fetcher") {
                item {
                    OutlinedButton(onClick = { filePicker.launch(arrayOf("*/*")) }, modifier = Modifier.fillMaxWidth()) {
                        Icon(Icons.Default.Description, contentDescription = null)
                        Text("  Select an image from this device")
                    }
                    pickedFile?.let { name -> Text("Selected: $name", modifier = Modifier.padding(top = 6.dp), color = Ink, maxLines = 1, overflow = TextOverflow.Ellipsis) }
                }
                if (downloadStatus != null) item { Text(downloadStatus!!, color = Blue, style = MaterialTheme.typography.bodyMedium) }
            }
            items(tabItems, key = { it.name }) { item ->
                Card(
                    onClick = { selectedImage = item },
                    shape = RoundedCornerShape(18.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White)
                ) {
                    Row(Modifier.fillMaxWidth().padding(16.dp), verticalAlignment = Alignment.CenterVertically) {
                        Surface(shape = RoundedCornerShape(12.dp), color = PaleBlue, modifier = Modifier.size(44.dp)) {
                            androidx.compose.foundation.layout.Box(contentAlignment = Alignment.Center) {
                                Icon(if (item.family.startsWith("Android")) Icons.Default.Android else Icons.Default.Computer, contentDescription = null, tint = Blue)
                            }
                        }
                        Column(Modifier.weight(1f).padding(horizontal = 12.dp)) {
                            Text(item.name, fontWeight = FontWeight.SemiBold, color = Ink)
                            Text(item.family, color = Muted, style = MaterialTheme.typography.bodySmall)
                        }
                        Text("Details", color = Blue, style = MaterialTheme.typography.labelLarge)
                    }
                }
            }
            item {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Default.Terminal, contentDescription = null, tint = Blue)
                    Text("  Console", style = MaterialTheme.typography.titleMedium, fontWeight = FontWeight.Bold, color = Ink)
                }
            }
            if (console.isEmpty()) item {
                Card(shape = RoundedCornerShape(16.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Text("Waiting for activity…", modifier = Modifier.fillMaxWidth().padding(16.dp), color = Muted)
                }
            } else items(console) { line ->
                Card(shape = RoundedCornerShape(14.dp), colors = CardDefaults.cardColors(containerColor = Color.White)) {
                    Row(Modifier.fillMaxWidth().padding(12.dp)) {
                        Text(line.time, color = Blue, style = MaterialTheme.typography.labelSmall)
                        Text(line.message, modifier = Modifier.padding(start = 10.dp).weight(1f), color = Ink, style = MaterialTheme.typography.bodySmall)
                    }
                }
            }
            item { Spacer(Modifier.height(8.dp)) }
        }
    }

    selectedImage?.let { item ->
        AlertDialog(
            onDismissRequest = { selectedImage = null },
            icon = { Icon(if (item.family.startsWith("Android")) Icons.Default.Android else Icons.Default.Computer, contentDescription = null, tint = Blue) },
            title = { Text(item.name) },
            text = { Column {
                Text(item.family, fontWeight = FontWeight.SemiBold, color = Blue)
                Spacer(Modifier.height(10.dp))
                Text(item.description)
                Spacer(Modifier.height(12.dp))
                Text(if (item.url != null) "Fetch downloads the ISO into VMPOA's app-specific Downloads folder. These images may be several gigabytes." else "This opens the publisher's official page; VMPOA does not download this image directly.", color = Muted, style = MaterialTheme.typography.bodySmall)
                Spacer(Modifier.height(8.dp))
                Text("Important: fetching an ISO does not boot it. A VM runtime is not integrated yet.", color = Muted, style = MaterialTheme.typography.bodySmall)
            } },
            confirmButton = {
                Button(onClick = { fetchImage(item); selectedImage = null }) {
                    Icon(if (item.url != null) Icons.Default.CloudDownload else Icons.Default.PlayArrow, contentDescription = null)
                    Text(if (item.url != null) "  Fetch" else "  Open official page")
                }
            },
            dismissButton = { TextButton(onClick = { selectedImage = null }) { Text("Close") } }
        )
    }

    if (tutorial) {
        AlertDialog(
            onDismissRequest = { tutorial = false; context.getSharedPreferences("vmpoa", 0).edit().putBoolean("tutorial_seen", true).apply() },
            icon = { Icon(Icons.Default.Computer, contentDescription = null, tint = Blue) },
            title = { Text("Welcome to VMPOA") },
            text = { Text("Browse Android and PC categories, open Fetcher to choose a catalog image or local file, then review download messages in the console. Fetching is implemented; booting guest systems needs a VM engine that this version does not include. Android images here are for PC virtualization—not phone partitions.") },
            confirmButton = { TextButton(onClick = { tutorial = false; context.getSharedPreferences("vmpoa", 0).edit().putBoolean("tutorial_seen", true).apply() }) { Text("Got it") } }
        )
    }
}

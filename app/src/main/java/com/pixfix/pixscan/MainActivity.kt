package com.pixfix.pixscan

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.Intent
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Add
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Share
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.lightColorScheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val BrandBlue = Color(0xFF2563EB)
private val BgSlate = Color(0xFFF8FAFC)
private val InkDark = Color(0xFF0F172A)
private val MutedSlate = Color(0xFF64748B)
private val MintSoft = Color(0xFFECFDF5)
private val MintText = Color(0xFF059669)

private val PixScanColors = lightColorScheme(
    primary = BrandBlue,
    onPrimary = Color.White,
    background = BgSlate,
    surface = Color.White,
    onBackground = InkDark,
    onSurface = InkDark
)

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            MaterialTheme(colorScheme = PixScanColors) {
                PixScanApp(activity = this)
            }
        }
    }
}

@Composable
private fun PixScanApp(activity: Activity) {
    var scans by remember { mutableStateOf(ScanStorage.loadAll(activity)) }
    var selectedMode by remember { mutableIntStateOf(GmsDocumentScannerOptions.SCANNER_MODE_FULL) }
    var renameTarget by remember { mutableStateOf<ScanRecord?>(null) }
    var renameText by remember { mutableStateOf("") }

    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode == Activity.RESULT_OK) {
            val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
            val pdf = scanResult?.pdf
            if (pdf != null) {
                val saved = ScanStorage.importPdf(activity, pdf.uri, pdf.pageCount)
                if (saved != null) {
                    scans = ScanStorage.loadAll(activity)
                    Toast.makeText(activity, "Saved PDF (${saved.pageCount} pg)", Toast.LENGTH_SHORT).show()
                } else {
                    Toast.makeText(activity, "Could not save scanned PDF", Toast.LENGTH_SHORT).show()
                }
            } else {
                Toast.makeText(activity, "Scan completed without PDF output", Toast.LENGTH_SHORT).show()
            }
        }
    }

    fun launchScanner() {
        val options = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(100)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(selectedMode)
            .build()

        GmsDocumentScanning.getClient(options)
            .getStartScanIntent(activity)
            .addOnSuccessListener { intentSender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(intentSender).build())
            }
            .addOnFailureListener { e ->
                Toast.makeText(
                    activity,
                    "Scanner unavailable: ${e.localizedMessage ?: "Check Google Play Services"}",
                    Toast.LENGTH_LONG
                ).show()
            }
    }

    fun openPdf(record: ScanRecord) {
        val file = ScanStorage.pdfFile(activity, record)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            Toast.makeText(activity, "Install a PDF viewer app to preview", Toast.LENGTH_SHORT).show()
        }
    }

    fun sharePdf(record: ScanRecord) {
        val file = ScanStorage.pdfFile(activity, record)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "application/pdf"
            putExtra(Intent.EXTRA_STREAM, uri)
            putExtra(Intent.EXTRA_SUBJECT, record.title)
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        activity.startActivity(Intent.createChooser(intent, "Share PDF"))
    }

    Scaffold(
        containerColor = BgSlate,
        floatingActionButton = {
            FloatingActionButton(
                onClick = { launchScanner() },
                containerColor = BrandBlue,
                contentColor = Color.White,
                shape = RoundedCornerShape(18.dp)
            ) {
                Icon(Icons.Default.Add, contentDescription = "Scan Document")
            }
        }
    ) { padding ->
        LazyColumn(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .padding(horizontal = 16.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            item {
                Spacer(Modifier.height(10.dp))
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column {
                        Text(
                            text = "PixScan",
                            fontSize = 26.sp,
                            fontWeight = FontWeight.ExtraBold,
                            color = InkDark
                        )
                        Text(
                            text = "Zero watermark · 100% offline vault",
                            fontSize = 12.sp,
                            color = MintText,
                            fontWeight = FontWeight.SemiBold
                        )
                    }
                    Surface(
                        color = MintSoft,
                        shape = RoundedCornerShape(999.dp)
                    ) {
                        Text(
                            text = "${scans.size} PDF${if (scans.size == 1) "" else "s"}",
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp),
                            color = MintText,
                            fontSize = 12.sp,
                            fontWeight = FontWeight.Bold
                        )
                    }
                }
            }

            item {
                Card(
                    modifier = Modifier.fillMaxWidth(),
                    shape = RoundedCornerShape(22.dp),
                    colors = CardDefaults.cardColors(containerColor = Color.White),
                    elevation = CardDefaults.cardElevation(defaultElevation = 2.dp)
                ) {
                    Column(modifier = Modifier.padding(18.dp)) {
                        Text(
                            text = "Scan to Crisp PDF",
                            fontSize = 18.sp,
                            fontWeight = FontWeight.Bold,
                            color = InkDark
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Auto-detect edges, remove shadows, import gallery photos & merge up to 100 pages into one PDF.",
                            fontSize = 13.sp,
                            color = MutedSlate
                        )
                        Spacer(Modifier.height(12.dp))
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                            FilterChip(
                                selected = selectedMode == GmsDocumentScannerOptions.SCANNER_MODE_FULL,
                                onClick = { selectedMode = GmsDocumentScannerOptions.SCANNER_MODE_FULL },
                                label = { Text("Full ML") }
                            )
                            FilterChip(
                                selected = selectedMode == GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER,
                                onClick = { selectedMode = GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER },
                                label = { Text("Filter") }
                            )
                            FilterChip(
                                selected = selectedMode == GmsDocumentScannerOptions.SCANNER_MODE_BASE,
                                onClick = { selectedMode = GmsDocumentScannerOptions.SCANNER_MODE_BASE },
                                label = { Text("Crop") }
                            )
                        }
                        Spacer(Modifier.height(12.dp))
                        Button(
                            onClick = { launchScanner() },
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(50.dp),
                            shape = RoundedCornerShape(14.dp),
                            colors = ButtonDefaults.buttonColors(containerColor = BrandBlue)
                        ) {
                            Icon(Icons.Default.Add, contentDescription = null, modifier = Modifier.size(20.dp))
                            Spacer(Modifier.width(8.dp))
                            Text("Start Document Scan", fontWeight = FontWeight.Bold, fontSize = 15.sp)
                        }
                    }
                }
            }

            item {
                Text(
                    text = "Saved Scans",
                    fontSize = 14.sp,
                    fontWeight = FontWeight.Bold,
                    color = MutedSlate,
                    modifier = Modifier.padding(top = 6.dp)
                )
            }

            if (scans.isEmpty()) {
                item {
                    Card(
                        modifier = Modifier.fillMaxWidth(),
                        shape = RoundedCornerShape(18.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White)
                    ) {
                        Column(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(28.dp),
                            horizontalAlignment = Alignment.CenterHorizontally
                        ) {
                            Text(
                                text = "No scans yet",
                                fontSize = 16.sp,
                                fontWeight = FontWeight.Bold,
                                color = InkDark
                            )
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = "Tap Start Document Scan above to create your first clean PDF.",
                                fontSize = 13.sp,
                                color = MutedSlate
                            )
                        }
                    }
                }
            } else {
                items(scans, key = { it.id }) { record ->
                    ScanRowCard(
                        record = record,
                        onOpen = { openPdf(record) },
                        onShare = { sharePdf(record) },
                        onRename = {
                            renameTarget = record
                            renameText = record.title
                        },
                        onDelete = {
                            ScanStorage.delete(activity, record)
                            scans = ScanStorage.loadAll(activity)
                            Toast.makeText(activity, "Deleted", Toast.LENGTH_SHORT).show()
                        }
                    )
                }
            }

            item { Spacer(Modifier.height(84.dp)) }
        }
    }

    val activeRename = renameTarget
    if (activeRename != null) {
        AlertDialog(
            onDismissRequest = { renameTarget = null },
            title = { Text("Rename Document") },
            text = {
                OutlinedTextField(
                    value = renameText,
                    onValueChange = { renameText = it },
                    singleLine = true,
                    label = { Text("Document name") }
                )
            },
            confirmButton = {
                Button(onClick = {
                    ScanStorage.rename(activity, activeRename.id, renameText)
                    scans = ScanStorage.loadAll(activity)
                    renameTarget = null
                }) {
                    Text("Save")
                }
            },
            dismissButton = {
                TextButton(onClick = { renameTarget = null }) {
                    Text("Cancel")
                }
            }
        )
    }
}

@Composable
private fun ScanRowCard(
    record: ScanRecord,
    onOpen: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onDelete: () -> Unit
) {
    val dateText = remember(record.createdAt) {
        SimpleDateFormat("dd MMM yyyy, hh:mm a", Locale.getDefault()).format(Date(record.createdAt))
    }
    val sizeText = remember(record.sizeBytes) {
        if (record.sizeBytes < 1024 * 1024) {
            String.format(Locale.US, "%.1f KB", record.sizeBytes / 1024f)
        } else {
            String.format(Locale.US, "%.2f MB", record.sizeBytes / (1024f * 1024f))
        }
    }

    Card(
        modifier = Modifier.fillMaxWidth(),
        shape = RoundedCornerShape(18.dp),
        colors = CardDefaults.cardColors(containerColor = Color.White),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column(modifier = Modifier.padding(14.dp)) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                Box(
                    modifier = Modifier
                        .size(46.dp)
                        .clip(RoundedCornerShape(12.dp))
                        .background(Color(0xFFEFF6FF)),
                    contentAlignment = Alignment.Center
                ) {
                    Text(
                        text = "PDF",
                        fontSize = 12.sp,
                        fontWeight = FontWeight.ExtraBold,
                        color = BrandBlue
                    )
                }
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        fontSize = 15.sp,
                        fontWeight = FontWeight.Bold,
                        color = InkDark,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${record.pageCount} pg · $sizeText · $dateText",
                        fontSize = 11.5.sp,
                        color = MutedSlate,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                IconButton(onClick = onRename) {
                    Icon(Icons.Default.Edit, contentDescription = "Rename", tint = MutedSlate)
                }
            }
            Spacer(Modifier.height(10.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                OutlinedButton(
                    onClick = onOpen,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp)
                ) {
                    Text("Open PDF", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                Button(
                    onClick = onShare,
                    modifier = Modifier.weight(1f),
                    shape = RoundedCornerShape(10.dp),
                    colors = ButtonDefaults.buttonColors(containerColor = InkDark)
                ) {
                    Icon(Icons.Default.Share, contentDescription = null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(6.dp))
                    Text("Share", fontSize = 13.sp, fontWeight = FontWeight.SemiBold)
                }
                IconButton(onClick = onDelete) {
                    Icon(Icons.Default.Delete, contentDescription = "Delete", tint = Color(0xFFDC2626))
                }
            }
        }
    }
}

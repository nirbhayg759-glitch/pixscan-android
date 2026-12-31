package com.pixfix.pixscan

import android.app.Activity
import android.content.ActivityNotFoundException
import android.content.ClipData
import android.content.ClipboardManager
import android.content.Context
import android.content.Intent
import android.net.Uri
import android.os.Bundle
import android.widget.Toast
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.result.IntentSenderRequest
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Build
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Folder
import androidx.compose.material.icons.filled.Home
import androidx.compose.material.icons.filled.Person
import androidx.compose.material.icons.filled.PhotoCamera
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.FloatingActionButton
import androidx.compose.material3.FloatingActionButtonDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.content.FileProvider
import com.google.mlkit.vision.codescanner.GmsBarcodeScannerOptions
import com.google.mlkit.vision.codescanner.GmsBarcodeScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions
import com.google.mlkit.vision.documentscanner.GmsDocumentScanning
import com.google.mlkit.vision.documentscanner.GmsDocumentScanningResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext
import java.io.File
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        setContent {
            PixScanTheme {
                PixScanRoot(activity = this)
            }
        }
    }
}

private enum class DocPickerReason {
    COMPRESS, SIGN, WATERMARK, OCR
}

@Composable
private fun PixScanRoot(activity: Activity) {
    val scope = rememberCoroutineScope()

    var scans by remember { mutableStateOf(ScanStorage.loadAll(activity)) }
    var folders by remember { mutableStateOf(ScanStorage.loadFolders(activity)) }
    var signatures by remember { mutableStateOf(ScanStorage.loadSignatures(activity)) }
    var settings by remember { mutableStateOf(ScanStorage.loadSettings(activity)) }
    var cacheBytes by remember { mutableStateOf(ScanStorage.cacheSizeBytes(activity)) }

    var activeTab by remember { mutableStateOf(MainTab.HOME) }
    var screen by remember { mutableStateOf<AppScreen>(AppScreen.Main) }
    var busyMessage by remember { mutableStateOf<String?>(null) }

    // Files tab filter state
    var selectedFolder by remember { mutableStateOf(ScanRecord.DEFAULT_FOLDER) }
    var searchQuery by remember { mutableStateOf("") }
    var sortOption by remember { mutableStateOf(SortOption.NEWEST) }
    var starredOnly by remember { mutableStateOf(false) }

    // Pending operation targets
    var pendingScanPurpose by remember { mutableStateOf(ScanPurpose.SMART_SCAN) }
    var pendingDocId by remember { mutableStateOf<String?>(null) }
    var pendingImagesForPdf by remember { mutableStateOf<List<Uri>?>(null) }
    var pendingImagesAppend by remember { mutableStateOf(false) }

    // Dialog states
    var renameTarget by remember { mutableStateOf<ScanRecord?>(null) }
    var renameText by remember { mutableStateOf("") }
    var moveFolderTarget by remember { mutableStateOf<ScanRecord?>(null) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var newFolderText by remember { mutableStateOf("") }
    var compressTarget by remember { mutableStateOf<ScanRecord?>(null) }
    var watermarkTarget by remember { mutableStateOf<ScanRecord?>(null) }
    var watermarkText by remember { mutableStateOf(settings.defaultWatermark) }
    var showMergeDialog by remember { mutableStateOf(false) }
    var mergeSelection by remember { mutableStateOf(setOf<String>()) }
    var docPickerReason by remember { mutableStateOf<DocPickerReason?>(null) }
    var qrResultText by remember { mutableStateOf<String?>(null) }

    fun refreshAll() {
        scans = ScanStorage.loadAll(activity)
        folders = ScanStorage.loadFolders(activity)
        signatures = ScanStorage.loadSignatures(activity)
        cacheBytes = ScanStorage.cacheSizeBytes(activity)
    }

    fun toast(msg: String, long: Boolean = false) {
        Toast.makeText(activity, msg, if (long) Toast.LENGTH_LONG else Toast.LENGTH_SHORT).show()
    }

    fun copyToClipboard(label: String, text: String) {
        val cm = activity.getSystemService(Context.CLIPBOARD_SERVICE) as ClipboardManager
        cm.setPrimaryClip(ClipData.newPlainText(label, text))
        toast("Copied to clipboard")
    }

    fun openExternalPdf(record: ScanRecord) {
        val file = ScanStorage.pdfFile(activity, record)
        val uri = FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", file)
        val intent = Intent(Intent.ACTION_VIEW).apply {
            setDataAndType(uri, "application/pdf")
            addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
        }
        try {
            activity.startActivity(intent)
        } catch (_: ActivityNotFoundException) {
            toast("Install a PDF viewer app to open externally")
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

    fun sharePlainText(title: String, text: String) {
        val intent = Intent(Intent.ACTION_SEND).apply {
            type = "text/plain"
            putExtra(Intent.EXTRA_SUBJECT, title)
            putExtra(Intent.EXTRA_TEXT, text)
        }
        activity.startActivity(Intent.createChooser(intent, "Share Extracted Text"))
    }

    fun shareAsJpgs(record: ScanRecord) {
        scope.launch {
            busyMessage = "Exporting JPG images…"
            val files = withContext(Dispatchers.IO) { PdfEngine.exportPagesAsJpgs(activity, record) }
            busyMessage = null
            if (files.isEmpty()) {
                toast("Could not export images")
                return@launch
            }
            val uris = ArrayList(files.map { FileProvider.getUriForFile(activity, "${activity.packageName}.fileprovider", it) })
            val intent = Intent(Intent.ACTION_SEND_MULTIPLE).apply {
                type = "image/jpeg"
                putParcelableArrayListExtra(Intent.EXTRA_STREAM, uris)
                addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION)
            }
            activity.startActivity(Intent.createChooser(intent, "Share ${files.size} Image(s)"))
        }
    }

    fun runOcrOnDocPage(record: ScanRecord, pageIndex: Int) {
        scope.launch {
            busyMessage = "Reading text (ML Kit OCR)…"
            val result = withContext(Dispatchers.IO) {
                val bmp = PdfEngine.renderPage(ScanStorage.pdfFile(activity, record), pageIndex, 1600)
                    ?: return@withContext Result.failure<String>(IllegalStateException("Could not render page"))
                val ocr = PdfEngine.extractTextFromBitmap(bmp)
                bmp.recycle()
                ocr
            }
            busyMessage = null
            result.onSuccess { extracted ->
                ScanStorage.saveOcrText(activity, record.id, extracted)
                refreshAll()
                screen = AppScreen.OcrResult(record.id, "${record.title} (p${pageIndex + 1})", extracted)
            }.onFailure { e ->
                toast("OCR failed: ${e.localizedMessage ?: "Ensure Play Services is updated"}", long = true)
            }
        }
    }

    fun mergeDocs(selectedDocs: List<ScanRecord>) {
        if (selectedDocs.size < 2) {
            toast("Select at least 2 documents to merge")
            return
        }
        scope.launch {
            busyMessage = "Merging ${selectedDocs.size} PDFs…"
            val saved = withContext(Dispatchers.IO) {
                val temp = ScanStorage.newTempPdfFile(activity, "merged")
                val files = selectedDocs.map { ScanStorage.pdfFile(activity, it) }
                val ok = PdfEngine.mergePdfs(files, temp, settings.defaultCompress.maxDim, settings.defaultCompress.quality)
                if (!ok) return@withContext null
                val stamp = SimpleDateFormat("dd MMM HHmm", Locale.getDefault()).format(Date())
                ScanStorage.saveGeneratedPdf(activity, temp, "Merged $stamp")
            }
            busyMessage = null
            if (saved != null) {
                refreshAll()
                toast("Merged into ${saved.pageCount} pages")
                screen = AppScreen.DocDetail(saved.id)
            } else {
                toast("Could not merge selected PDFs")
            }
        }
    }

    // SAF Save to Downloads launcher
    val createPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.CreateDocument("application/pdf")
    ) { destUri ->
        val docId = pendingDocId ?: return@rememberLauncherForActivityResult
        if (destUri == null) return@rememberLauncherForActivityResult
        val record = scans.firstOrNull { it.id == docId } ?: return@rememberLauncherForActivityResult
        scope.launch {
            busyMessage = "Saving PDF to device…"
            val ok = withContext(Dispatchers.IO) {
                runCatching {
                    val src = ScanStorage.pdfFile(activity, record)
                    activity.contentResolver.openOutputStream(destUri)?.use { out ->
                        src.inputStream().use { inp -> inp.copyTo(out) }
                    } != null
                }.getOrDefault(false)
            }
            busyMessage = null
            toast(if (ok) "Saved to Downloads!" else "Save failed")
        }
    }

    // Import External PDF launcher
    val importPdfLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.OpenDocument()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busyMessage = "Importing PDF…"
            val imported = withContext(Dispatchers.IO) {
                ScanStorage.importPdf(activity, uri, titlePrefix = "Imported")
            }
            busyMessage = null
            if (imported != null) {
                refreshAll()
                toast("Imported (${imported.pageCount} pg)")
                screen = AppScreen.DocDetail(imported.id)
            } else {
                toast("Could not read this PDF")
            }
        }
    }

    // Multi-photo Gallery → PDF launcher
    val pickPhotosLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickMultipleVisualMedia(30)
    ) { uris ->
        if (uris.isNotEmpty()) {
            pendingImagesForPdf = uris
        }
    }

    // Single photo OCR launcher
    val pickOcrPhotoLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.PickVisualMedia()
    ) { uri ->
        if (uri == null) return@rememberLauncherForActivityResult
        scope.launch {
            busyMessage = "Reading text from photo…"
            val result = withContext(Dispatchers.IO) {
                val bmp = PdfEngine.decodeUriBitmap(activity, uri, 1600)
                    ?: return@withContext Result.failure<String>(IllegalStateException("Cannot load photo"))
                val ocr = PdfEngine.extractTextFromBitmap(bmp)
                bmp.recycle()
                ocr
            }
            busyMessage = null
            result.onSuccess { extracted ->
                screen = AppScreen.OcrResult(null, "Photo OCR", extracted)
            }.onFailure { e ->
                toast("OCR failed: ${e.localizedMessage ?: "Check Play Services"}", long = true)
            }
        }
    }

    // ML Kit Document Scanner launcher
    val scannerLauncher = rememberLauncherForActivityResult(
        contract = ActivityResultContracts.StartIntentSenderForResult()
    ) { result ->
        if (result.resultCode != Activity.RESULT_OK) return@rememberLauncherForActivityResult
        val scanResult = GmsDocumentScanningResult.fromActivityResultIntent(result.data)
        val pdf = scanResult?.pdf
        if (pdf == null) {
            toast("No PDF output from scanner")
            return@rememberLauncherForActivityResult
        }

        when (pendingScanPurpose) {
            ScanPurpose.SMART_SCAN -> {
                scope.launch {
                    busyMessage = "Saving crisp PDF…"
                    val saved = withContext(Dispatchers.IO) {
                        ScanStorage.importPdf(activity, pdf.uri, pdf.pageCount, titlePrefix = "PixScan")
                    }
                    busyMessage = null
                    if (saved != null) {
                        refreshAll()
                        toast("Saved PDF (${saved.pageCount} pg)")
                        screen = AppScreen.DocDetail(saved.id)
                    } else toast("Failed to save scan")
                }
            }

            ScanPurpose.ID_CARD -> {
                scope.launch {
                    busyMessage = "Creating 2-in-1 A4 ID PDF…"
                    val saved = withContext(Dispatchers.IO) {
                        val rawTemp = ScanStorage.newTempPdfFile(activity, "idraw")
                        val copied = runCatching {
                            activity.contentResolver.openInputStream(pdf.uri)?.use { inp ->
                                rawTemp.outputStream().use { out -> inp.copyTo(out) }
                            } != null
                        }.getOrDefault(false)
                        if (!copied) return@withContext null
                        val outTemp = ScanStorage.newTempPdfFile(activity, "idcard")
                        val ok = PdfEngine.idCardPdfToA4(rawTemp, outTemp)
                        rawTemp.delete()
                        if (!ok) return@withContext null
                        val stamp = SimpleDateFormat("dd MMM HHmm", Locale.getDefault()).format(Date())
                        ScanStorage.saveGeneratedPdf(activity, outTemp, "ID Card $stamp", folder = "ID Cards")
                    }
                    busyMessage = null
                    if (saved != null) {
                        refreshAll()
                        toast("ID Card saved on 1 A4 page!")
                        screen = AppScreen.DocDetail(saved.id)
                    } else toast("Could not build ID Card PDF")
                }
            }

            ScanPurpose.APPEND_TO_DOC -> {
                val targetId = pendingDocId ?: return@rememberLauncherForActivityResult
                val target = scans.firstOrNull { it.id == targetId } ?: return@rememberLauncherForActivityResult
                scope.launch {
                    busyMessage = "Adding page(s)…"
                    val updated = withContext(Dispatchers.IO) {
                        val extraTemp = ScanStorage.newTempPdfFile(activity, "extra")
                        val copied = runCatching {
                            activity.contentResolver.openInputStream(pdf.uri)?.use { inp ->
                                extraTemp.outputStream().use { out -> inp.copyTo(out) }
                            } != null
                        }.getOrDefault(false)
                        if (!copied) return@withContext null
                        val mergedTemp = ScanStorage.newTempPdfFile(activity, "appended")
                        val ok = PdfEngine.mergePdfs(
                            listOf(ScanStorage.pdfFile(activity, target), extraTemp),
                            mergedTemp,
                            maxDim = 1450,
                            jpegQuality = 80
                        )
                        extraTemp.delete()
                        if (!ok) return@withContext null
                        ScanStorage.replaceRecordPdf(activity, target.id, mergedTemp)
                    }
                    busyMessage = null
                    if (updated != null) {
                        refreshAll()
                        toast("Added! Now ${updated.pageCount} pages")
                    } else toast("Could not append pages")
                }
            }

            ScanPurpose.DIRECT_OCR -> {
                scope.launch {
                    busyMessage = "Extracting text…"
                    val result = withContext(Dispatchers.IO) {
                        val rawTemp = ScanStorage.newTempPdfFile(activity, "ocrtmp")
                        runCatching {
                            activity.contentResolver.openInputStream(pdf.uri)?.use { inp ->
                                rawTemp.outputStream().use { out -> inp.copyTo(out) }
                            }
                        }
                        val bmp = PdfEngine.renderPage(rawTemp, 0, 1600)
                        rawTemp.delete()
                        if (bmp == null) return@withContext Result.failure<String>(IllegalStateException("Render failed"))
                        val ocr = PdfEngine.extractTextFromBitmap(bmp)
                        bmp.recycle()
                        ocr
                    }
                    busyMessage = null
                    result.onSuccess { text ->
                        screen = AppScreen.OcrResult(null, "Scanned OCR", text)
                    }.onFailure {
                        toast("OCR unavailable on this device right now", long = true)
                    }
                }
            }
        }
    }

    fun launchDocumentScanner(purpose: ScanPurpose, targetDocId: String? = null, pageLimit: Int = 100) {
        pendingScanPurpose = purpose
        pendingDocId = targetDocId
        val opts = GmsDocumentScannerOptions.Builder()
            .setGalleryImportAllowed(true)
            .setPageLimit(pageLimit)
            .setResultFormats(
                GmsDocumentScannerOptions.RESULT_FORMAT_JPEG,
                GmsDocumentScannerOptions.RESULT_FORMAT_PDF
            )
            .setScannerMode(settings.scannerMode)
            .build()

        GmsDocumentScanning.getClient(opts)
            .getStartScanIntent(activity)
            .addOnSuccessListener { sender ->
                scannerLauncher.launch(IntentSenderRequest.Builder(sender).build())
            }
            .addOnFailureListener { e ->
                toast("Scanner unavailable: ${e.localizedMessage ?: "Check Google Play Services"}", long = true)
            }
    }

    fun launchQrScanner() {
        val opts = GmsBarcodeScannerOptions.Builder()
            .enableAutoZoom()
            .build()
        GmsBarcodeScanning.getClient(activity, opts)
            .startScan()
            .addOnSuccessListener { barcode ->
                val value = barcode.rawValue ?: "(Empty code)"
                qrResultText = value
            }
            .addOnFailureListener { e ->
                toast("QR scanner unavailable: ${e.localizedMessage ?: "Check Google Play Services"}", long = true)
            }
    }

    fun saveToDownloads(record: ScanRecord) {
        pendingDocId = record.id
        val safeName = record.title.replace(Regex("[^a-zA-Z0-9_-]+"), "_").ifEmpty { "PixScan" }
        createPdfLauncher.launch("$safeName.pdf")
    }

    // Back navigation across sub-screens
    BackHandler(enabled = screen !is AppScreen.Main) {
        screen = when (val cur = screen) {
            is AppScreen.PageEditor -> AppScreen.DocDetail(cur.docId)
            is AppScreen.SignaturePad -> AppScreen.DocDetail(cur.docId)
            is AppScreen.OcrResult -> if (cur.docId != null) AppScreen.DocDetail(cur.docId) else AppScreen.Main
            is AppScreen.DocDetail -> AppScreen.Main
            AppScreen.Main -> AppScreen.Main
        }
    }

    Box(modifier = Modifier.fillMaxSize()) {
        when (val cur = screen) {
            AppScreen.Main -> {
                Box(modifier = Modifier.fillMaxSize()) {
                    Scaffold(
                        containerColor = CsBg,
                        bottomBar = {
                            CamScannerBottomBar(
                                activeTab = activeTab,
                                onSelectTab = { activeTab = it }
                            )
                        }
                    ) { padding ->
                        Box(
                            modifier = Modifier
                                .fillMaxSize()
                                .padding(bottom = padding.calculateBottomPadding())
                        ) {
                            when (activeTab) {
                                MainTab.HOME -> HomeTab(
                                    scans = scans,
                                    isGridView = settings.isGridView,
                                    onToggleView = {
                                        settings = settings.copy(isGridView = !settings.isGridView)
                                        ScanStorage.saveSettings(activity, settings)
                                    },
                                    onSearchClick = { activeTab = MainTab.FILES },
                                    onSmartScan = { launchDocumentScanner(ScanPurpose.SMART_SCAN) },
                                    onIdCardScan = {
                                        toast("Scan Front side, then Back side!")
                                        launchDocumentScanner(ScanPurpose.ID_CARD, pageLimit = 2)
                                    },
                                    onOcrTool = { pickOcrPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    onImageToPdf = {
                                        pendingImagesAppend = false
                                        pickPhotosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onSignTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.SIGN
                                    },
                                    onCompressTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.COMPRESS
                                    },
                                    onWatermarkTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.WATERMARK
                                    },
                                    onQrScan = { launchQrScanner() },
                                    onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                    onMergeTool = {
                                        if (scans.size < 2) toast("Add at least 2 PDFs to merge") else {
                                            mergeSelection = emptySet()
                                            showMergeDialog = true
                                        }
                                    },
                                    onSeeAllFiles = { activeTab = MainTab.FILES },
                                    onOpenDoc = { screen = AppScreen.DocDetail(it.id) },
                                    onShareDoc = { sharePdf(it) },
                                    onRenameDoc = { renameTarget = it; renameText = it.title },
                                    onMoveFolderDoc = { moveFolderTarget = it },
                                    onToggleStar = { ScanStorage.toggleStar(activity, it.id); refreshAll() },
                                    onSaveToDevice = { saveToDownloads(it) },
                                    onDeleteDoc = { ScanStorage.delete(activity, it); refreshAll(); toast("Deleted") }
                                )

                                MainTab.FILES -> FilesTab(
                                    scans = scans,
                                    folders = folders,
                                    selectedFolder = selectedFolder,
                                    searchQuery = searchQuery,
                                    sortOption = sortOption,
                                    starredOnly = starredOnly,
                                    isGridView = settings.isGridView,
                                    onSearchChange = { searchQuery = it },
                                    onSelectFolder = { selectedFolder = it },
                                    onAddFolder = { newFolderText = ""; showNewFolderDialog = true },
                                    onSortChange = { sortOption = it },
                                    onToggleStarredOnly = { starredOnly = !starredOnly },
                                    onToggleView = {
                                        settings = settings.copy(isGridView = !settings.isGridView)
                                        ScanStorage.saveSettings(activity, settings)
                                    },
                                    onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                    onMergeSelected = { mergeDocs(it) },
                                    onOpenDoc = { screen = AppScreen.DocDetail(it.id) },
                                    onShareDoc = { sharePdf(it) },
                                    onRenameDoc = { renameTarget = it; renameText = it.title },
                                    onMoveFolderDoc = { moveFolderTarget = it },
                                    onToggleStar = { ScanStorage.toggleStar(activity, it.id); refreshAll() },
                                    onSaveToDevice = { saveToDownloads(it) },
                                    onDeleteDoc = { ScanStorage.delete(activity, it); refreshAll(); toast("Deleted") }
                                )

                                MainTab.TOOLS -> ToolsTab(
                                    onSmartScan = { launchDocumentScanner(ScanPurpose.SMART_SCAN) },
                                    onIdCardScan = {
                                        toast("Scan Front side, then Back side!")
                                        launchDocumentScanner(ScanPurpose.ID_CARD, pageLimit = 2)
                                    },
                                    onImageToPdf = {
                                        pendingImagesAppend = false
                                        pickPhotosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                                    },
                                    onQrScan = { launchQrScanner() },
                                    onMergeTool = {
                                        if (scans.size < 2) toast("Add at least 2 PDFs to merge") else {
                                            mergeSelection = emptySet()
                                            showMergeDialog = true
                                        }
                                    },
                                    onCompressTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.COMPRESS
                                    },
                                    onImportPdf = { importPdfLauncher.launch(arrayOf("application/pdf")) },
                                    onOcrTool = { pickOcrPhotoLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                    onSignTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.SIGN
                                    },
                                    onWatermarkTool = {
                                        if (scans.isEmpty()) toast("Scan or import a PDF first") else docPickerReason = DocPickerReason.WATERMARK
                                    }
                                )

                                MainTab.ME -> MeTab(
                                    scans = scans,
                                    signatures = signatures,
                                    settings = settings,
                                    cacheBytes = cacheBytes,
                                    onUpdateSettings = {
                                        settings = it
                                        ScanStorage.saveSettings(activity, it)
                                    },
                                    onDeleteSignature = {
                                        ScanStorage.deleteSignature(activity, it)
                                        refreshAll()
                                    },
                                    onClearCache = {
                                        ScanStorage.clearCache(activity)
                                        refreshAll()
                                        toast("Cache cleared!")
                                    }
                                )
                            }
                        }
                    }

                    // Classic CamScanner Raised Center Teal Camera FAB
                    FloatingActionButton(
                        onClick = { launchDocumentScanner(ScanPurpose.SMART_SCAN) },
                        shape = CircleShape,
                        containerColor = CsTeal,
                        contentColor = Color.White,
                        elevation = FloatingActionButtonDefaults.elevation(defaultElevation = 8.dp),
                        modifier = Modifier
                            .align(Alignment.BottomCenter)
                            .offset(y = (-24).dp)
                            .size(62.dp)
                            .border(4.dp, CsCard, CircleShape)
                    ) {
                        Icon(Icons.Default.PhotoCamera, contentDescription = "Scan Document", modifier = Modifier.size(28.dp))
                    }
                }
            }

            is AppScreen.DocDetail -> {
                val record = scans.firstOrNull { it.id == cur.docId }
                if (record == null) {
                    screen = AppScreen.Main
                } else {
                    DocDetailScreen(
                        record = record,
                        onBack = { screen = AppScreen.Main },
                        onRename = { renameTarget = record; renameText = record.title },
                        onToggleStar = { ScanStorage.toggleStar(activity, record.id); refreshAll() },
                        onMoveFolder = { moveFolderTarget = record },
                        onOpenExternal = { openExternalPdf(record) },
                        onSharePdf = { sharePdf(record) },
                        onShareJpgs = { shareAsJpgs(record) },
                        onSaveToDownloads = { saveToDownloads(record) },
                        onCompress = { compressTarget = record },
                        onWatermark = { watermarkText = settings.defaultWatermark; watermarkTarget = record },
                        onFilterAll = { mode ->
                            scope.launch {
                                busyMessage = "Applying ${mode.label}…"
                                val ok = withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "filter")
                                    val done = PdfEngine.applyFilterToAll(ScanStorage.pdfFile(activity, record), mode, temp)
                                    done && ScanStorage.replaceRecordPdf(activity, record.id, temp) != null
                                }
                                busyMessage = null
                                refreshAll()
                                toast(if (ok) "Applied ${mode.label} to all pages" else "Failed to filter")
                            }
                        },
                        onAddPageCamera = { launchDocumentScanner(ScanPurpose.APPEND_TO_DOC, targetDocId = record.id) },
                        onAddPageGallery = {
                            pendingDocId = record.id
                            pendingImagesAppend = true
                            pickPhotosLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly))
                        },
                        onOpenPage = { pageIdx -> screen = AppScreen.PageEditor(record.id, pageIdx) },
                        onSignPage = { pageIdx -> screen = AppScreen.SignaturePad(record.id, pageIdx) },
                        onOcrPage = { pageIdx -> runOcrOnDocPage(record, pageIdx) },
                        onRotatePage = { pageIdx ->
                            scope.launch {
                                busyMessage = "Rotating page…"
                                withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "rot")
                                    if (PdfEngine.rotatePage(ScanStorage.pdfFile(activity, record), pageIdx, 90f, temp)) {
                                        ScanStorage.replaceRecordPdf(activity, record.id, temp)
                                    }
                                }
                                busyMessage = null
                                refreshAll()
                            }
                        },
                        onMovePage = { fromIdx, toIdx ->
                            scope.launch {
                                busyMessage = "Reordering…"
                                withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "move")
                                    if (PdfEngine.movePage(ScanStorage.pdfFile(activity, record), fromIdx, toIdx, temp)) {
                                        ScanStorage.replaceRecordPdf(activity, record.id, temp)
                                    }
                                }
                                busyMessage = null
                                refreshAll()
                            }
                        },
                        onDeletePage = { pageIdx ->
                            scope.launch {
                                busyMessage = "Removing page…"
                                val ok = withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "delp")
                                    PdfEngine.deletePage(ScanStorage.pdfFile(activity, record), pageIdx, temp) &&
                                        ScanStorage.replaceRecordPdf(activity, record.id, temp) != null
                                }
                                busyMessage = null
                                refreshAll()
                                if (!ok) toast("Keep at least 1 page")
                            }
                        },
                        onDeleteDoc = {
                            ScanStorage.delete(activity, record)
                            refreshAll()
                            screen = AppScreen.Main
                            toast("Document deleted")
                        }
                    )
                }
            }

            is AppScreen.PageEditor -> {
                val record = scans.firstOrNull { it.id == cur.docId }
                if (record == null) {
                    screen = AppScreen.Main
                } else {
                    PageEditorScreen(
                        record = record,
                        pageIndex = cur.pageIndex.coerceIn(0, (record.pageCount - 1).coerceAtLeast(0)),
                        onBack = { screen = AppScreen.DocDetail(record.id) },
                        onApplyFilter = { mode ->
                            scope.launch {
                                busyMessage = "Saving ${mode.label}…"
                                val ok = withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "pfilt")
                                    PdfEngine.applyFilterToPage(ScanStorage.pdfFile(activity, record), cur.pageIndex, mode, temp) &&
                                        ScanStorage.replaceRecordPdf(activity, record.id, temp) != null
                                }
                                busyMessage = null
                                refreshAll()
                                toast(if (ok) "Saved!" else "Filter failed")
                                screen = AppScreen.DocDetail(record.id)
                            }
                        },
                        onRotate = {
                            scope.launch {
                                busyMessage = "Rotating…"
                                withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "prot")
                                    if (PdfEngine.rotatePage(ScanStorage.pdfFile(activity, record), cur.pageIndex, 90f, temp)) {
                                        ScanStorage.replaceRecordPdf(activity, record.id, temp)
                                    }
                                }
                                busyMessage = null
                                refreshAll()
                            }
                        },
                        onOcr = { runOcrOnDocPage(record, cur.pageIndex) },
                        onSign = { screen = AppScreen.SignaturePad(record.id, cur.pageIndex) }
                    )
                }
            }

            is AppScreen.SignaturePad -> {
                val record = scans.firstOrNull { it.id == cur.docId }
                if (record == null) {
                    screen = AppScreen.Main
                } else {
                    SignaturePadScreen(
                        record = record,
                        pageIndex = cur.pageIndex.coerceIn(0, (record.pageCount - 1).coerceAtLeast(0)),
                        savedSignatures = signatures,
                        onBack = { screen = AppScreen.DocDetail(record.id) },
                        onSaveReusableSignature = { bmp ->
                            ScanStorage.saveSignature(activity, bmp, "Sig ${signatures.size + 1}")
                            refreshAll()
                        },
                        onStampSignature = { sigBmp, normX, normY, normWidth ->
                            scope.launch {
                                busyMessage = "Stamping signature…"
                                val ok = withContext(Dispatchers.IO) {
                                    val temp = ScanStorage.newTempPdfFile(activity, "signed")
                                    PdfEngine.stampSignatureOnPage(
                                        ScanStorage.pdfFile(activity, record),
                                        cur.pageIndex,
                                        sigBmp,
                                        normX,
                                        normY,
                                        normWidth,
                                        temp
                                    ) && ScanStorage.replaceRecordPdf(activity, record.id, temp) != null
                                }
                                busyMessage = null
                                refreshAll()
                                toast(if (ok) "Signature stamped!" else "Could not stamp signature")
                                screen = AppScreen.DocDetail(record.id)
                            }
                        }
                    )
                }
            }

            is AppScreen.OcrResult -> {
                OcrResultScreen(
                    title = cur.title,
                    initialText = cur.text,
                    onBack = {
                        screen = if (cur.docId != null) AppScreen.DocDetail(cur.docId) else AppScreen.Main
                    },
                    onCopy = { copyToClipboard("PixScan OCR", it) },
                    onShare = { sharePlainText(cur.title, it) },
                    onSaveSnippet = {
                        if (cur.docId != null) {
                            ScanStorage.saveOcrText(activity, cur.docId, it)
                            refreshAll()
                        }
                    }
                )
            }
        }

        // Global Loading Overlay
        if (busyMessage != null) {
            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .background(Color.Black.copy(alpha = 0.45f))
                    .clickable(enabled = false) {},
                contentAlignment = Alignment.Center
            ) {
                Surface(shape = RoundedCornerShape(16.dp), color = CsCard, shadowElevation = 10.dp) {
                    Row(
                        modifier = Modifier.padding(horizontal = 24.dp, vertical = 18.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        CircularProgressIndicator(color = CsTeal, modifier = Modifier.size(24.dp), strokeWidth = 2.6.dp)
                        Spacer(Modifier.width(14.dp))
                        Text(busyMessage ?: "Working…", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                    }
                }
            }
        }
    }

    // ---- DIALOGS ----

    // 1. Choose filter for Gallery Photos → PDF
    val pendingUris = pendingImagesForPdf
    if (pendingUris != null) {
        var chosenFilter by remember { mutableStateOf(FilterMode.MAGIC_COLOR) }
        AlertDialog(
            onDismissRequest = { pendingImagesForPdf = null },
            title = { Text(if (pendingImagesAppend) "Add ${pendingUris.size} Photo(s)" else "Convert ${pendingUris.size} Photo(s) to PDF") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Pick enhancement filter:", fontSize = 13.sp, color = CsMuted)
                    FilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = chosenFilter == mode,
                            onClick = { chosenFilter = mode },
                            label = { Text(mode.label) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CsTealSoft,
                                selectedLabelColor = CsTealDark
                            ),
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    onClick = {
                        val urisToProcess = pendingUris
                        val appendMode = pendingImagesAppend
                        val targetId = pendingDocId
                        pendingImagesForPdf = null
                        scope.launch {
                            busyMessage = "Building PDF…"
                            val outDoc = withContext(Dispatchers.IO) {
                                val temp = ScanStorage.newTempPdfFile(activity, "imgpdf")
                                val built = PdfEngine.imagesToPdf(activity, urisToProcess, temp, chosenFilter, settings.defaultCompress.quality)
                                if (!built) return@withContext null
                                if (appendMode && targetId != null) {
                                    val existing = scans.firstOrNull { it.id == targetId } ?: return@withContext null
                                    val merged = ScanStorage.newTempPdfFile(activity, "appimg")
                                    val ok = PdfEngine.mergePdfs(listOf(ScanStorage.pdfFile(activity, existing), temp), merged)
                                    temp.delete()
                                    if (!ok) null else ScanStorage.replaceRecordPdf(activity, targetId, merged)
                                } else {
                                    val stamp = SimpleDateFormat("dd MMM HHmm", Locale.getDefault()).format(Date())
                                    ScanStorage.saveGeneratedPdf(activity, temp, "Photos $stamp")
                                }
                            }
                            busyMessage = null
                            if (outDoc != null) {
                                refreshAll()
                                toast(if (appendMode) "Added! Now ${outDoc.pageCount} pg" else "Saved PDF (${outDoc.pageCount} pg)")
                                if (!appendMode) screen = AppScreen.DocDetail(outDoc.id)
                            } else toast("Failed to convert images")
                        }
                    }
                ) { Text("Create PDF", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { pendingImagesForPdf = null }) { Text("Cancel") } }
        )
    }

    // 2. Rename dialog
    val rTarget = renameTarget
    if (rTarget != null) {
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
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    onClick = {
                        ScanStorage.rename(activity, rTarget.id, renameText)
                        refreshAll()
                        renameTarget = null
                    }
                ) { Text("Save") }
            },
            dismissButton = { TextButton(onClick = { renameTarget = null }) { Text("Cancel") } }
        )
    }

    // 3. Move to folder dialog
    val mTarget = moveFolderTarget
    if (mTarget != null) {
        AlertDialog(
            onDismissRequest = { moveFolderTarget = null },
            title = { Text("Move to Folder") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    folders.forEach { folder ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    ScanStorage.moveToFolder(activity, mTarget.id, folder)
                                    refreshAll()
                                    moveFolderTarget = null
                                    toast("Moved to $folder")
                                },
                            color = if (mTarget.folder == folder) CsTealSoft else CsBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Text(
                                text = folder,
                                modifier = Modifier.padding(14.dp),
                                fontWeight = if (mTarget.folder == folder) FontWeight.Bold else FontWeight.Medium,
                                color = if (mTarget.folder == folder) CsTealDark else CsInk
                            )
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { moveFolderTarget = null }) { Text("Close") } }
        )
    }

    // 4. Create new folder dialog
    if (showNewFolderDialog) {
        AlertDialog(
            onDismissRequest = { showNewFolderDialog = false },
            title = { Text("New Folder") },
            text = {
                OutlinedTextField(
                    value = newFolderText,
                    onValueChange = { newFolderText = it },
                    singleLine = true,
                    label = { Text("Folder name (e.g. College, Tax)") }
                )
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    onClick = {
                        val updated = ScanStorage.addFolder(activity, newFolderText)
                        folders = updated
                        if (newFolderText.trim().isNotEmpty()) selectedFolder = newFolderText.trim()
                        showNewFolderDialog = false
                    }
                ) { Text("Create") }
            },
            dismissButton = { TextButton(onClick = { showNewFolderDialog = false }) { Text("Cancel") } }
        )
    }

    // 5. Compress PDF dialog
    val cTarget = compressTarget
    if (cTarget != null) {
        AlertDialog(
            onDismissRequest = { compressTarget = null },
            title = { Text("Compress PDF (${formatFileSize(cTarget.sizeBytes)})") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    CompressPreset.entries.forEach { preset ->
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clickable {
                                    compressTarget = null
                                    val beforeBytes = cTarget.sizeBytes
                                    scope.launch {
                                        busyMessage = "Compressing (${preset.label})…"
                                        val saved = withContext(Dispatchers.IO) {
                                            val temp = ScanStorage.newTempPdfFile(activity, "cmp")
                                            if (!PdfEngine.compressPdf(ScanStorage.pdfFile(activity, cTarget), temp, preset)) {
                                                return@withContext null
                                            }
                                            ScanStorage.saveGeneratedPdf(
                                                activity,
                                                temp,
                                                "${cTarget.title} (${preset.label})",
                                                folder = cTarget.folder
                                            )
                                        }
                                        busyMessage = null
                                        if (saved != null) {
                                            refreshAll()
                                            toast("${formatFileSize(beforeBytes)} → ${formatFileSize(saved.sizeBytes)}", long = true)
                                            screen = AppScreen.DocDetail(saved.id)
                                        } else toast("Compression failed")
                                    }
                                },
                            shape = RoundedCornerShape(12.dp),
                            colors = CardDefaults.cardColors(containerColor = CsBg),
                            border = BorderStroke(0.8.dp, CsDivider)
                        ) {
                            Column(modifier = Modifier.padding(14.dp)) {
                                Text(preset.label, fontWeight = FontWeight.Bold, color = CsInk)
                                Text(preset.subtitle, fontSize = 12.sp, color = CsMuted)
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { compressTarget = null }) { Text("Cancel") } }
        )
    }

    // 6. KYC Security Watermark dialog
    val wTarget = watermarkTarget
    if (wTarget != null) {
        AlertDialog(
            onDismissRequest = { watermarkTarget = null },
            title = { Text("KYC Security Watermark") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Prevents Aadhaar/PAN copy misuse by stamping a translucent diagonal mark across every page.", fontSize = 12.sp, color = CsMuted)
                    OutlinedTextField(
                        value = watermarkText,
                        onValueChange = { watermarkText = it },
                        singleLine = true,
                        label = { Text("Watermark text") }
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        listOf("FOR KYC ONLY", "BANK ONLY", "COPY ONLY").forEach { preset ->
                            FilterChip(
                                selected = watermarkText == preset,
                                onClick = { watermarkText = preset },
                                label = { Text(preset, fontSize = 11.sp) }
                            )
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    enabled = watermarkText.trim().isNotEmpty(),
                    onClick = {
                        val stampText = watermarkText.trim()
                        watermarkTarget = null
                        settings = settings.copy(defaultWatermark = stampText)
                        ScanStorage.saveSettings(activity, settings)
                        scope.launch {
                            busyMessage = "Stamping watermark…"
                            val saved = withContext(Dispatchers.IO) {
                                val temp = ScanStorage.newTempPdfFile(activity, "wm")
                                if (!PdfEngine.applyWatermark(ScanStorage.pdfFile(activity, wTarget), stampText, temp)) {
                                    return@withContext null
                                }
                                ScanStorage.saveGeneratedPdf(
                                    activity,
                                    temp,
                                    "${wTarget.title} (KYC)",
                                    folder = wTarget.folder
                                )
                            }
                            busyMessage = null
                            if (saved != null) {
                                refreshAll()
                                toast("Watermarked copy created!")
                                screen = AppScreen.DocDetail(saved.id)
                            } else toast("Failed to apply watermark")
                        }
                    }
                ) { Text("Stamp Copy", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { watermarkTarget = null }) { Text("Cancel") } }
        )
    }

    // 7. Merge PDFs picker dialog
    if (showMergeDialog) {
        AlertDialog(
            onDismissRequest = { showMergeDialog = false },
            title = { Text("Select 2+ Docs to Merge") },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scans, key = { it.id }) { doc ->
                        val checked = doc.id in mergeSelection
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    mergeSelection = if (checked) mergeSelection - doc.id else mergeSelection + doc.id
                                },
                            color = if (checked) CsTealSoft else CsBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(12.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(
                                    Icons.Default.CheckCircle,
                                    null,
                                    tint = if (checked) CsTeal else CsDivider,
                                    modifier = Modifier.size(22.dp)
                                )
                                Spacer(Modifier.width(10.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(doc.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${doc.pageCount} pg · ${formatFileSize(doc.sizeBytes)}", fontSize = 11.sp, color = CsMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    enabled = mergeSelection.size >= 2,
                    onClick = {
                        val chosen = scans.filter { it.id in mergeSelection }
                        showMergeDialog = false
                        mergeDocs(chosen)
                    }
                ) { Text("Merge (${mergeSelection.size})", fontWeight = FontWeight.Bold) }
            },
            dismissButton = { TextButton(onClick = { showMergeDialog = false }) { Text("Cancel") } }
        )
    }

    // 8. Generic Doc Picker (for Compress / Sign / Watermark from Home or Tools)
    val picker = docPickerReason
    if (picker != null) {
        AlertDialog(
            onDismissRequest = { docPickerReason = null },
            title = {
                Text(
                    when (picker) {
                        DocPickerReason.COMPRESS -> "Choose PDF to Compress"
                        DocPickerReason.SIGN -> "Choose PDF to Sign"
                        DocPickerReason.WATERMARK -> "Choose PDF for Watermark"
                        DocPickerReason.OCR -> "Choose PDF for OCR"
                    }
                )
            },
            text = {
                LazyColumn(modifier = Modifier.height(280.dp), verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(scans, key = { it.id }) { doc ->
                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .clip(RoundedCornerShape(10.dp))
                                .clickable {
                                    docPickerReason = null
                                    when (picker) {
                                        DocPickerReason.COMPRESS -> compressTarget = doc
                                        DocPickerReason.SIGN -> screen = AppScreen.SignaturePad(doc.id, 0)
                                        DocPickerReason.WATERMARK -> {
                                            watermarkText = settings.defaultWatermark
                                            watermarkTarget = doc
                                        }
                                        DocPickerReason.OCR -> runOcrOnDocPage(doc, 0)
                                    }
                                },
                            color = CsBg,
                            shape = RoundedCornerShape(10.dp)
                        ) {
                            Row(modifier = Modifier.padding(12.dp), verticalAlignment = Alignment.CenterVertically) {
                                PdfThumbnail(doc, Modifier.size(width = 36.dp, height = 46.dp).clip(RoundedCornerShape(6.dp)))
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(doc.title, fontSize = 13.5.sp, fontWeight = FontWeight.SemiBold, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${doc.pageCount} pg · ${formatFileSize(doc.sizeBytes)}", fontSize = 11.sp, color = CsMuted)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = { TextButton(onClick = { docPickerReason = null }) { Text("Cancel") } }
        )
    }

    // 9. QR / Barcode Result dialog
    val qr = qrResultText
    if (qr != null) {
        val isUrl = qr.startsWith("http://", ignoreCase = true) || qr.startsWith("https://", ignoreCase = true)
        AlertDialog(
            onDismissRequest = { qrResultText = null },
            title = { Text("QR / Barcode Scanned") },
            text = { Text(qr, fontSize = 13.5.sp, color = CsInk) },
            confirmButton = {
                Button(
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    onClick = {
                        if (isUrl) {
                            runCatching { activity.startActivity(Intent(Intent.ACTION_VIEW, Uri.parse(qr))) }
                        } else {
                            copyToClipboard("QR Result", qr)
                        }
                        qrResultText = null
                    }
                ) { Text(if (isUrl) "Open Link" else "Copy") }
            },
            dismissButton = {
                Row {
                    if (isUrl) {
                        TextButton(onClick = { copyToClipboard("QR URL", qr); qrResultText = null }) { Text("Copy") }
                    }
                    TextButton(onClick = { qrResultText = null }) { Text("Close") }
                }
            }
        )
    }
}

@Composable
private fun CamScannerBottomBar(
    activeTab: MainTab,
    onSelectTab: (MainTab) -> Unit
) {
    Surface(
        color = CsCard,
        shadowElevation = 10.dp
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .height(64.dp)
                .padding(horizontal = 6.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceAround
        ) {
            BottomNavItem(MainTab.HOME, Icons.Default.Home, activeTab == MainTab.HOME) { onSelectTab(MainTab.HOME) }
            BottomNavItem(MainTab.FILES, Icons.Default.Folder, activeTab == MainTab.FILES) { onSelectTab(MainTab.FILES) }
            // Space reserved for the raised circular Teal Camera FAB
            Spacer(modifier = Modifier.width(68.dp))
            BottomNavItem(MainTab.TOOLS, Icons.Default.Build, activeTab == MainTab.TOOLS) { onSelectTab(MainTab.TOOLS) }
            BottomNavItem(MainTab.ME, Icons.Default.Person, activeTab == MainTab.ME) { onSelectTab(MainTab.ME) }
        }
    }
}

@Composable
private fun BottomNavItem(
    tab: MainTab,
    icon: ImageVector,
    selected: Boolean,
    onClick: () -> Unit
) {
    val tint = if (selected) CsTealDark else CsMuted
    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 12.dp, vertical = 6.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, contentDescription = tab.label, tint = tint, modifier = Modifier.size(23.dp))
        Spacer(Modifier.height(2.dp))
        Text(
            text = tab.label,
            fontSize = 10.5.sp,
            fontWeight = if (selected) FontWeight.Bold else FontWeight.Medium,
            color = tint
        )
    }
}

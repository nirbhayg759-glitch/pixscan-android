package com.scanveda.app

import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.Paint as AndroidPaint
import android.graphics.Path as AndroidPath
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectDragGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.WindowInsetsSides
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.only
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.ArrowBack
import androidx.compose.material.icons.filled.AddAPhoto
import androidx.compose.material.icons.filled.ArrowDownward
import androidx.compose.material.icons.filled.ArrowUpward
import androidx.compose.material.icons.filled.AutoAwesome
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.ContentCopy
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.Image
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.OpenInNew
import androidx.compose.material.icons.filled.RotateRight
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.Undo
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateListOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.toArgb
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntOffset
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

@Composable
fun DocDetailScreen(
    record: ScanRecord,
    onBack: () -> Unit,
    onRename: () -> Unit,
    onToggleStar: () -> Unit,
    onMoveFolder: () -> Unit,
    onOpenExternal: () -> Unit,
    onSharePdf: () -> Unit,
    onShareJpgs: () -> Unit,
    onSaveToDownloads: () -> Unit,
    onCompress: () -> Unit,
    onWatermark: () -> Unit,
    onFilterAll: (FilterMode) -> Unit,
    onAddPageCamera: () -> Unit,
    onAddPageGallery: () -> Unit,
    onOpenPage: (Int) -> Unit,
    onSignPage: (Int) -> Unit,
    onOcrPage: (Int) -> Unit,
    onRotatePage: (Int) -> Unit,
    onMovePage: (Int, Int) -> Unit,
    onDeletePage: (Int) -> Unit,
    onDeleteDoc: () -> Unit
) {
    val context = LocalContext.current
    var menuOpen by remember { mutableStateOf(false) }
    var filterMenuOpen by remember { mutableStateOf(false) }
    val pageIndices = (0 until record.pageCount).toList()

    Scaffold(
        containerColor = CsBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = CsCard, shadowElevation = 2.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CsInk)
                    }
                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .clickable(onClick = onRename)
                            .padding(horizontal = 4.dp)
                    ) {
                        Text(
                            text = record.title,
                            fontSize = 16.sp,
                            fontWeight = FontWeight.Bold,
                            color = CsInk,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                        Text(
                            text = "${record.pageCount} pg · ${formatFileSize(record.sizeBytes)} · ${record.folder}",
                            fontSize = 11.sp,
                            color = CsMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    IconButton(onClick = onToggleStar) {
                        Icon(
                            if (record.starred) Icons.Default.Star else Icons.Default.StarBorder,
                            "Star",
                            tint = if (record.starred) CsGold else CsMuted
                        )
                    }
                    Box {
                        IconButton(onClick = { menuOpen = true }) {
                            Icon(Icons.Default.MoreVert, "More", tint = CsInk)
                        }
                        DropdownMenu(expanded = menuOpen, onDismissRequest = { menuOpen = false }) {
                            DropdownMenuItem(text = { Text("Rename") }, leadingIcon = { Icon(Icons.Default.Edit, null) }, onClick = { menuOpen = false; onRename() })
                            DropdownMenuItem(text = { Text("Open in PDF Viewer") }, leadingIcon = { Icon(Icons.Default.OpenInNew, null) }, onClick = { menuOpen = false; onOpenExternal() })
                            DropdownMenuItem(text = { Text("Share as JPG Images") }, leadingIcon = { Icon(Icons.Default.Image, null) }, onClick = { menuOpen = false; onShareJpgs() })
                            DropdownMenuItem(text = { Text("Save to Downloads") }, leadingIcon = { Icon(Icons.Default.Download, null) }, onClick = { menuOpen = false; onSaveToDownloads() })
                            DropdownMenuItem(text = { Text("Move to Folder") }, leadingIcon = { Icon(Icons.Default.DriveFileMove, null) }, onClick = { menuOpen = false; onMoveFolder() })
                            DropdownMenuItem(text = { Text("Compress PDF") }, leadingIcon = { Icon(Icons.Default.Compress, null) }, onClick = { menuOpen = false; onCompress() })
                            DropdownMenuItem(text = { Text("KYC Watermark") }, leadingIcon = { Icon(Icons.Default.Security, null) }, onClick = { menuOpen = false; onWatermark() })
                            DropdownMenuItem(text = { Text("Delete Document", color = CsDanger) }, leadingIcon = { Icon(Icons.Default.Delete, null, tint = CsDanger) }, onClick = { menuOpen = false; onDeleteDoc() })
                        }
                    }
                }
            }
        },
        bottomBar = {
            Surface(color = CsCard, shadowElevation = 8.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 4.dp, vertical = 6.dp),
                    horizontalArrangement = Arrangement.SpaceEvenly
                ) {
                    BottomAction("Share", Icons.Default.Share, Modifier.weight(1f), onSharePdf)
                    BottomAction("OCR", Icons.Default.TextFields, Modifier.weight(1f)) { onOcrPage(0) }
                    BottomAction("Sign", Icons.Default.Draw, Modifier.weight(1f)) { onSignPage(0) }
                    Box(modifier = Modifier.weight(1f), contentAlignment = Alignment.Center) {
                        BottomAction("Filters", Icons.Default.AutoAwesome) { filterMenuOpen = true }
                        DropdownMenu(expanded = filterMenuOpen, onDismissRequest = { filterMenuOpen = false }) {
                            FilterMode.entries.forEach { mode ->
                                DropdownMenuItem(
                                    text = { Text("Apply ${mode.label} to all") },
                                    onClick = { filterMenuOpen = false; onFilterAll(mode) }
                                )
                            }
                        }
                    }
                    BottomAction("Save", Icons.Default.Download, Modifier.weight(1f), onSaveToDownloads)
                }
            }
        }
    ) { padding ->
        BoxWithConstraints(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            val cols = when {
                maxWidth >= 840.dp -> 4
                maxWidth >= 600.dp -> 3
                else -> 2
            }

            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(14.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                        OutlinedButton(
                            onClick = onAddPageCamera,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, CsTeal)
                        ) {
                            Icon(Icons.Default.AddAPhoto, null, tint = CsTealDark, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Scan", color = CsTealDark, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                        OutlinedButton(
                            onClick = onAddPageGallery,
                            modifier = Modifier.weight(1f),
                            shape = RoundedCornerShape(12.dp),
                            border = BorderStroke(1.2.dp, CsDivider)
                        ) {
                            Icon(Icons.Default.Collections, null, tint = CsInk, modifier = Modifier.size(18.dp))
                            Spacer(Modifier.width(6.dp))
                            Text("Add Photos", color = CsInk, fontWeight = FontWeight.SemiBold, fontSize = 13.sp, maxLines = 1)
                        }
                    }
                }

                items(pageIndices.chunked(cols)) { rowItems ->
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        rowItems.forEach { pageIdx ->
                            Box(modifier = Modifier.weight(1f)) {
                                PageThumbCard(
                                    record = record,
                                    pageIndex = pageIdx,
                                    totalPages = record.pageCount,
                                    onOpen = { onOpenPage(pageIdx) },
                                    onRotate = { onRotatePage(pageIdx) },
                                    onMoveUp = { onMovePage(pageIdx, pageIdx - 1) },
                                    onMoveDown = { onMovePage(pageIdx, pageIdx + 1) },
                                    onDelete = { onDeletePage(pageIdx) },
                                    pdfFilePath = ScanStorage.pdfFile(context, record).absolutePath
                                )
                            }
                        }
                        repeat(cols - rowItems.size) { Spacer(Modifier.weight(1f)) }
                    }
                }
            }
        }
    }
}

@Composable
private fun PageThumbCard(
    record: ScanRecord,
    pageIndex: Int,
    totalPages: Int,
    pdfFilePath: String,
    onOpen: () -> Unit,
    onRotate: () -> Unit,
    onMoveUp: () -> Unit,
    onMoveDown: () -> Unit,
    onDelete: () -> Unit
) {
    val context = LocalContext.current
    val bmp by produceState<Bitmap?>(initialValue = null, record.id, record.sizeBytes, pageIndex, pdfFilePath) {
        value = withContext(Dispatchers.IO) {
            PdfEngine.renderPage(ScanStorage.pdfFile(context, record), pageIndex, 600)
        }
    }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onOpen),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CsCard),
        border = BorderStroke(0.6.dp, CsDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.76f)
                    .background(Color(0xFFF1F5F9)),
                contentAlignment = Alignment.Center
            ) {
                val image = bmp
                if (image != null) {
                    Image(
                        bitmap = image.asImageBitmap(),
                        contentDescription = "Page ${pageIndex + 1}",
                        modifier = Modifier.fillMaxSize(),
                        contentScale = ContentScale.Crop
                    )
                } else {
                    CircularProgressIndicator(modifier = Modifier.size(22.dp), color = CsTeal, strokeWidth = 2.dp)
                }
                Surface(
                    color = CsTealDark,
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .padding(7.dp)
                ) {
                    Text(
                        text = String.format("%02d", pageIndex + 1),
                        color = Color.White,
                        fontSize = 11.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 7.dp, vertical = 2.dp)
                    )
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 4.dp, vertical = 2.dp),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onRotate, modifier = Modifier.size(30.dp)) {
                    Icon(Icons.Default.RotateRight, "Rotate", tint = CsMuted, modifier = Modifier.size(17.dp))
                }
                if (totalPages > 1) {
                    IconButton(onClick = onMoveUp, enabled = pageIndex > 0, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ArrowUpward, "Move earlier", tint = if (pageIndex > 0) CsInk else CsDivider, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onMoveDown, enabled = pageIndex < totalPages - 1, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.ArrowDownward, "Move later", tint = if (pageIndex < totalPages - 1) CsInk else CsDivider, modifier = Modifier.size(15.dp))
                    }
                    IconButton(onClick = onDelete, modifier = Modifier.size(28.dp)) {
                        Icon(Icons.Default.Delete, "Delete page", tint = CsDanger, modifier = Modifier.size(15.dp))
                    }
                } else {
                    Text("Tap to edit", fontSize = 10.sp, color = CsMuted, modifier = Modifier.padding(end = 6.dp), maxLines = 1)
                }
            }
        }
    }
}

@Composable
private fun BottomAction(label: String, icon: ImageVector, modifier: Modifier = Modifier, onClick: () -> Unit) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(10.dp))
            .clickable(onClick = onClick)
            .padding(horizontal = 4.dp, vertical = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Icon(icon, label, tint = CsInk, modifier = Modifier.size(21.dp))
        Spacer(Modifier.height(2.dp))
        Text(label, fontSize = 10.sp, fontWeight = FontWeight.Medium, color = CsInk, maxLines = 1)
    }
}

@Composable
fun PageEditorScreen(
    record: ScanRecord,
    pageIndex: Int,
    onBack: () -> Unit,
    onApplyFilter: (FilterMode) -> Unit,
    onRotate: () -> Unit,
    onOcr: () -> Unit,
    onSign: () -> Unit
) {
    val context = LocalContext.current
    var selectedFilter by remember { mutableStateOf(FilterMode.ORIGINAL) }

    val baseBitmap by produceState<Bitmap?>(initialValue = null, record.id, record.sizeBytes, pageIndex) {
        value = withContext(Dispatchers.IO) {
            PdfEngine.renderPage(ScanStorage.pdfFile(context, record), pageIndex, 1300)
        }
    }
    val previewBitmap by produceState<Bitmap?>(initialValue = null, baseBitmap, selectedFilter) {
        val base = baseBitmap
        value = if (base == null) null else withContext(Dispatchers.IO) {
            PdfEngine.applyFilter(base, selectedFilter)
        }
    }

    Scaffold(
        containerColor = Color(0xFF0F172A),
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF0F172A))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                    .padding(horizontal = 6.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = Color.White)
                }
                Text(
                    text = "Page ${pageIndex + 1}/${record.pageCount}",
                    color = Color.White,
                    fontSize = 15.5.sp,
                    fontWeight = FontWeight.Bold,
                    maxLines = 1,
                    modifier = Modifier.weight(1f)
                )
                IconButton(onClick = onRotate) { Icon(Icons.Default.RotateRight, "Rotate", tint = Color.White) }
                IconButton(onClick = onOcr) { Icon(Icons.Default.TextFields, "OCR", tint = Color.White) }
                IconButton(onClick = onSign) { Icon(Icons.Default.Draw, "Sign", tint = Color.White) }
                Button(
                    onClick = { onApplyFilter(selectedFilter) },
                    enabled = selectedFilter != FilterMode.ORIGINAL,
                    colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                    contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                    modifier = Modifier
                        .padding(end = 6.dp)
                        .height(34.dp)
                ) {
                    Icon(Icons.Default.Check, null, modifier = Modifier.size(16.dp))
                    Spacer(Modifier.width(3.dp))
                    Text("Save", fontSize = 12.sp, fontWeight = FontWeight.Bold)
                }
            }
        },
        bottomBar = {
            Column(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color(0xFF1E293B))
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                    .padding(vertical = 10.dp)
            ) {
                Text(
                    text = "Document Filter Preset",
                    color = Color(0xFF94A3B8),
                    fontSize = 11.sp,
                    fontWeight = FontWeight.SemiBold,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 4.dp)
                )
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState())
                        .padding(horizontal = 12.dp),
                    horizontalArrangement = Arrangement.spacedBy(8.dp)
                ) {
                    FilterMode.entries.forEach { mode ->
                        FilterChip(
                            selected = selectedFilter == mode,
                            onClick = { selectedFilter = mode },
                            label = { Text(mode.label, fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold) },
                            colors = FilterChipDefaults.filterChipColors(
                                selectedContainerColor = CsTeal,
                                selectedLabelColor = Color.White,
                                containerColor = Color(0xFF334155),
                                labelColor = Color(0xFFE2E8F0)
                            )
                        )
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .padding(14.dp),
            contentAlignment = Alignment.Center
        ) {
            val bmp = previewBitmap ?: baseBitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "Page Preview",
                    modifier = Modifier
                        .fillMaxSize()
                        .clip(RoundedCornerShape(8.dp))
                        .background(Color.White),
                    contentScale = ContentScale.Fit
                )
            } else {
                CircularProgressIndicator(color = CsTeal)
            }
        }
    }
}

private data class DrawStroke(
    val color: Color,
    val width: Float,
    val points: List<Offset>
)

@Composable
fun SignaturePadScreen(
    record: ScanRecord,
    pageIndex: Int,
    savedSignatures: List<SignatureRecord>,
    onBack: () -> Unit,
    onSaveReusableSignature: (Bitmap) -> Unit,
    onStampSignature: (sigBitmap: Bitmap, normX: Float, normY: Float, normWidth: Float) -> Unit
) {
    val context = LocalContext.current
    var step by remember { mutableIntStateOf(0) }
    var inkColor by remember { mutableStateOf(Color(0xFF0F172A)) }
    val strokes = remember { mutableStateListOf<DrawStroke>() }
    var activePoints by remember { mutableStateOf<List<Offset>>(emptyList()) }
    var canvasSize by remember { mutableStateOf(IntSize(1, 1)) }
    var preparedSig by remember { mutableStateOf<Bitmap?>(null) }

    var normX by remember { mutableFloatStateOf(0.68f) }
    var normY by remember { mutableFloatStateOf(0.80f) }
    var normWidth by remember { mutableFloatStateOf(0.32f) }
    var pageBoxSize by remember { mutableStateOf(IntSize(1, 1)) }

    val pageBitmap by produceState<Bitmap?>(initialValue = null, record.id, pageIndex) {
        value = withContext(Dispatchers.IO) {
            PdfEngine.renderPage(ScanStorage.pdfFile(context, record), pageIndex, 1000)
        }
    }

    fun renderStrokesToBitmap(): Bitmap? {
        if (strokes.isEmpty() || canvasSize.width <= 1 || canvasSize.height <= 1) return null
        val out = Bitmap.createBitmap(canvasSize.width, canvasSize.height, Bitmap.Config.ARGB_8888)
        val c = android.graphics.Canvas(out)
        strokes.forEach { st ->
            if (st.points.size < 2) return@forEach
            val p = AndroidPaint(AndroidPaint.ANTI_ALIAS_FLAG).apply {
                color = st.color.toArgb()
                strokeWidth = st.width
                style = AndroidPaint.Style.STROKE
                strokeCap = AndroidPaint.Cap.ROUND
                strokeJoin = AndroidPaint.Join.ROUND
            }
            val path = AndroidPath().apply {
                moveTo(st.points.first().x, st.points.first().y)
                for (i in 1 until st.points.size) lineTo(st.points[i].x, st.points[i].y)
            }
            c.drawPath(path, p)
        }
        return out
    }

    Scaffold(
        containerColor = CsBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = CsCard, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { if (step == 1) step = 0 else onBack() }) {
                        Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CsInk)
                    }
                    Text(
                        text = if (step == 0) "Draw E-Signature" else "Place on Page ${pageIndex + 1}",
                        fontSize = 16.sp,
                        fontWeight = FontWeight.Bold,
                        color = CsInk,
                        maxLines = 1,
                        modifier = Modifier.weight(1f)
                    )
                    if (step == 0) {
                        Button(
                            onClick = {
                                val bmp = renderStrokesToBitmap() ?: return@Button
                                preparedSig = bmp
                                onSaveReusableSignature(bmp)
                                step = 1
                            },
                            enabled = strokes.isNotEmpty(),
                            colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("Next", fontWeight = FontWeight.Bold) }
                    } else {
                        Button(
                            onClick = {
                                val sig = preparedSig ?: return@Button
                                onStampSignature(sig, normX, normY, normWidth)
                            },
                            colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                            modifier = Modifier.padding(end = 6.dp)
                        ) { Text("Stamp PDF", fontWeight = FontWeight.Bold) }
                    }
                }
            }
        }
    ) { padding ->
        Box(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            if (step == 0) {
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(12.dp)
                ) {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(250.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = Color.White),
                        border = BorderStroke(1.5.dp, CsTeal.copy(alpha = 0.6f))
                    ) {
                        Box(modifier = Modifier.fillMaxSize()) {
                            Canvas(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .onSizeChanged { canvasSize = it }
                                    .pointerInput(inkColor) {
                                        detectDragGestures(
                                            onDragStart = { start -> activePoints = listOf(start) },
                                            onDrag = { change, _ ->
                                                change.consume()
                                                activePoints = activePoints + change.position
                                            },
                                            onDragEnd = {
                                                if (activePoints.size >= 2) {
                                                    strokes.add(DrawStroke(inkColor, 8.5f, activePoints))
                                                }
                                                activePoints = emptyList()
                                            },
                                            onDragCancel = { activePoints = emptyList() }
                                        )
                                    }
                            ) {
                                fun drawOne(color: Color, width: Float, pts: List<Offset>) {
                                    if (pts.size < 2) return
                                    val path = Path().apply {
                                        moveTo(pts.first().x, pts.first().y)
                                        for (i in 1 until pts.size) lineTo(pts[i].x, pts[i].y)
                                    }
                                    drawPath(
                                        path = path,
                                        color = color,
                                        style = Stroke(width = width, cap = StrokeCap.Round, join = StrokeJoin.Round)
                                    )
                                }
                                strokes.forEach { drawOne(it.color, it.width, it.points) }
                                if (activePoints.size >= 2) drawOne(inkColor, 8.5f, activePoints)
                            }
                            if (strokes.isEmpty() && activePoints.isEmpty()) {
                                Text(
                                    text = "Sign here with your finger",
                                    color = CsMuted.copy(alpha = 0.5f),
                                    fontSize = 15.sp,
                                    modifier = Modifier.align(Alignment.Center)
                                )
                            }
                        }
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Row(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                            listOf(Color(0xFF0F172A), Color(0xFF1D4ED8), Color(0xFFB91C1C)).forEach { col ->
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(CircleShape)
                                        .background(col)
                                        .border(
                                            width = if (inkColor == col) 3.dp else 1.dp,
                                            color = if (inkColor == col) CsTeal else CsDivider,
                                            shape = CircleShape
                                        )
                                        .clickable { inkColor = col }
                                )
                            }
                        }
                        Row {
                            OutlinedButton(
                                onClick = { if (strokes.isNotEmpty()) strokes.removeAt(strokes.lastIndex) },
                                enabled = strokes.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) {
                                Icon(Icons.Default.Undo, null, modifier = Modifier.size(16.dp))
                                Spacer(Modifier.width(4.dp))
                                Text("Undo", fontSize = 12.sp)
                            }
                            Spacer(Modifier.width(8.dp))
                            OutlinedButton(
                                onClick = { strokes.clear() },
                                enabled = strokes.isNotEmpty(),
                                contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                modifier = Modifier.height(36.dp)
                            ) { Text("Clear", fontSize = 12.sp) }
                        }
                    }

                    if (savedSignatures.isNotEmpty()) {
                        Text("Or tap a saved signature:", fontSize = 13.sp, fontWeight = FontWeight.Bold, color = CsMuted)
                        Row(
                            modifier = Modifier.horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(10.dp)
                        ) {
                            savedSignatures.forEach { sig ->
                                val bmp = remember(sig.id) {
                                    BitmapFactory.decodeFile(ScanStorage.sigFile(context, sig).absolutePath)
                                }
                                if (bmp != null) {
                                    Card(
                                        modifier = Modifier
                                            .size(width = 130.dp, height = 64.dp)
                                            .clickable {
                                                preparedSig = bmp
                                                step = 1
                                            },
                                        shape = RoundedCornerShape(10.dp),
                                        colors = CardDefaults.cardColors(containerColor = Color.White),
                                        border = BorderStroke(1.dp, CsDivider)
                                    ) {
                                        Image(
                                            bitmap = bmp.asImageBitmap(),
                                            contentDescription = sig.name,
                                            modifier = Modifier.fillMaxSize().padding(6.dp),
                                            contentScale = ContentScale.Fit
                                        )
                                    }
                                }
                            }
                        }
                    }
                }
            } else {
                val sig = preparedSig
                val pg = pageBitmap
                Column(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 720.dp)
                        .padding(14.dp),
                    verticalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    Text("Drag your signature into place and adjust size:", fontSize = 12.5.sp, color = CsMuted)
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxWidth()
                            .clip(RoundedCornerShape(12.dp))
                            .background(Color(0xFFCBD5E1)),
                        contentAlignment = Alignment.Center
                    ) {
                        if (pg != null && sig != null) {
                            val pageAspect = pg.width.toFloat() / pg.height.coerceAtLeast(1).toFloat()
                            Box(
                                modifier = Modifier
                                    .aspectRatio(pageAspect)
                                    .fillMaxSize()
                                    .background(Color.White)
                                    .onSizeChanged { pageBoxSize = it }
                            ) {
                                Image(
                                    bitmap = pg.asImageBitmap(),
                                    contentDescription = "Target Page",
                                    modifier = Modifier.fillMaxSize(),
                                    contentScale = ContentScale.FillBounds
                                )
                                val sigWpx = (pageBoxSize.width * normWidth).coerceAtLeast(40f)
                                val sigAspect = sig.height.toFloat() / sig.width.coerceAtLeast(1).toFloat()
                                val sigHpx = sigWpx * sigAspect
                                Box(
                                    modifier = Modifier
                                        .offset {
                                            IntOffset(
                                                (pageBoxSize.width * normX - sigWpx / 2f).roundToInt(),
                                                (pageBoxSize.height * normY - sigHpx / 2f).roundToInt()
                                            )
                                        }
                                        .size(
                                            width = (sigWpx / context.resources.displayMetrics.density).dp,
                                            height = (sigHpx / context.resources.displayMetrics.density).dp
                                        )
                                        .border(1.5.dp, CsTeal, RoundedCornerShape(6.dp))
                                        .pointerInput(pageBoxSize) {
                                            detectDragGestures { change, drag ->
                                                change.consume()
                                                if (pageBoxSize.width > 0 && pageBoxSize.height > 0) {
                                                    normX = (normX + drag.x / pageBoxSize.width).coerceIn(0.12f, 0.88f)
                                                    normY = (normY + drag.y / pageBoxSize.height).coerceIn(0.08f, 0.92f)
                                                }
                                            }
                                        }
                                ) {
                                    Image(
                                        bitmap = sig.asImageBitmap(),
                                        contentDescription = "Draggable signature",
                                        modifier = Modifier.fillMaxSize(),
                                        contentScale = ContentScale.Fit
                                    )
                                }
                            }
                        } else {
                            CircularProgressIndicator(color = CsTeal)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("Size", fontSize = 12.5.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                        Spacer(Modifier.width(10.dp))
                        Slider(
                            value = normWidth,
                            onValueChange = { normWidth = it },
                            valueRange = 0.16f..0.68f,
                            colors = SliderDefaults.colors(thumbColor = CsTeal, activeTrackColor = CsTeal),
                            modifier = Modifier.weight(1f)
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun OcrResultScreen(
    title: String,
    initialText: String,
    onBack: () -> Unit,
    onCopy: (String) -> Unit,
    onShare: (String) -> Unit,
    onSaveSnippet: (String) -> Unit
) {
    var text by remember(initialText) { mutableStateOf(initialText) }
    val wordCount = remember(text) {
        if (text.isBlank()) 0 else text.trim().split(Regex("\\s+")).size
    }

    Scaffold(
        containerColor = CsBg,
        contentWindowInsets = WindowInsets(0, 0, 0, 0),
        topBar = {
            Surface(color = CsCard, shadowElevation = 1.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 6.dp, vertical = 6.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = onBack) { Icon(Icons.AutoMirrored.Filled.ArrowBack, "Back", tint = CsInk) }
                    Column(modifier = Modifier.weight(1f)) {
                        Text("OCR Extracted Text", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CsInk)
                        Text("$title · $wordCount words · ${text.length} chars", fontSize = 11.sp, color = CsMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    IconButton(onClick = { onCopy(text) }) { Icon(Icons.Default.ContentCopy, "Copy", tint = CsTealDark) }
                    IconButton(onClick = { onShare(text) }) { Icon(Icons.Default.Share, "Share", tint = CsInk) }
                }
            }
        },
        bottomBar = {
            Surface(color = CsCard, shadowElevation = 6.dp) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Bottom + WindowInsetsSides.Horizontal))
                        .padding(horizontal = 14.dp, vertical = 10.dp),
                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                ) {
                    OutlinedButton(
                        onClick = { onCopy(text) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp)
                    ) {
                        Icon(Icons.Default.ContentCopy, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Copy All", fontWeight = FontWeight.SemiBold)
                    }
                    Button(
                        onClick = { onSaveSnippet(text); onShare(text) },
                        modifier = Modifier.weight(1f),
                        shape = RoundedCornerShape(12.dp),
                        colors = ButtonDefaults.buttonColors(containerColor = CsTeal)
                    ) {
                        Icon(Icons.Default.Share, null, modifier = Modifier.size(16.dp))
                        Spacer(Modifier.width(6.dp))
                        Text("Share Text", fontWeight = FontWeight.Bold)
                    }
                }
            }
        }
    ) { padding ->
        OutlinedTextField(
            value = text,
            onValueChange = { text = it },
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal))
                .imePadding()
                .padding(14.dp),
            placeholder = { Text("No text detected in this page. Try Magic Color or brighter lighting.") },
            shape = RoundedCornerShape(14.dp)
        )
    }
}

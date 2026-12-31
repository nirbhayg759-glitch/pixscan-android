package com.scanveda.app

import android.graphics.BitmapFactory
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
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
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.imePadding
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
import androidx.compose.material.icons.filled.Badge
import androidx.compose.material.icons.filled.ChevronRight
import androidx.compose.material.icons.filled.CleaningServices
import androidx.compose.material.icons.filled.Collections
import androidx.compose.material.icons.filled.Compress
import androidx.compose.material.icons.filled.CreateNewFolder
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.DocumentScanner
import androidx.compose.material.icons.filled.Draw
import androidx.compose.material.icons.filled.FileOpen
import androidx.compose.material.icons.filled.GridView
import androidx.compose.material.icons.filled.Info
import androidx.compose.material.icons.filled.Lock
import androidx.compose.material.icons.filled.MergeType
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Policy
import androidx.compose.material.icons.filled.QrCodeScanner
import androidx.compose.material.icons.filled.Search
import androidx.compose.material.icons.filled.Security
import androidx.compose.material.icons.filled.Sort
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.TextFields
import androidx.compose.material.icons.filled.ViewList
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.FilterChip
import androidx.compose.material3.FilterChipDefaults
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.OutlinedButton
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.OutlinedTextFieldDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.google.mlkit.vision.documentscanner.GmsDocumentScannerOptions

private fun responsiveColumns(width: Dp): Int = when {
    width >= 840.dp -> 4
    width >= 600.dp -> 3
    else -> 2
}

@Composable
fun HomeTab(
    scans: List<ScanRecord>,
    isGridView: Boolean,
    bottomListPadding: Dp,
    onToggleView: () -> Unit,
    onSearchClick: () -> Unit,
    onSmartScan: () -> Unit,
    onIdCardScan: () -> Unit,
    onOcrTool: () -> Unit,
    onImageToPdf: () -> Unit,
    onSignTool: () -> Unit,
    onCompressTool: () -> Unit,
    onWatermarkTool: () -> Unit,
    onQrScan: () -> Unit,
    onImportPdf: () -> Unit,
    onMergeTool: () -> Unit,
    onSeeAllFiles: () -> Unit,
    onOpenDoc: (ScanRecord) -> Unit,
    onShareDoc: (ScanRecord) -> Unit,
    onRenameDoc: (ScanRecord) -> Unit,
    onMoveFolderDoc: (ScanRecord) -> Unit,
    onToggleStar: (ScanRecord) -> Unit,
    onSaveToDevice: (ScanRecord) -> Unit,
    onDeleteDoc: (ScanRecord) -> Unit
) {
    val recent = scans.take(12)

    BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
        val screenW = maxWidth
        val columns = responsiveColumns(screenW)
        val isCompact = screenW < 365.dp
        val toolBadgeSize = when {
            isCompact -> 42.dp
            screenW >= 600.dp -> 54.dp
            else -> 48.dp
        }
        val toolLabelSize = when {
            isCompact -> 9.8.sp
            screenW >= 600.dp -> 12.sp
            else -> 11.sp
        }

        Column(modifier = Modifier.fillMaxSize()) {
            // Sticky edge-to-edge white top header with safe status bar & punch-hole padding
            Surface(color = CsCard, shadowElevation = 1.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier.weight(1f)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(34.dp)
                                        .clip(RoundedCornerShape(10.dp))
                                        .background(CsTeal),
                                    contentAlignment = Alignment.Center
                                ) {
                                    Icon(
                                        Icons.Default.DocumentScanner,
                                        contentDescription = null,
                                        tint = Color.White,
                                        modifier = Modifier.size(20.dp)
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Column {
                                    Text(
                                        "ScanVeda",
                                        fontSize = if (isCompact) 18.sp else 20.sp,
                                        fontWeight = FontWeight.ExtraBold,
                                        color = CsInk,
                                        maxLines = 1
                                    )
                                    Text(
                                        "PDF Scanner & OCR",
                                        fontSize = 10.sp,
                                        fontWeight = FontWeight.Medium,
                                        color = CsTealDark,
                                        maxLines = 1
                                    )
                                }
                            }
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                IconButton(onClick = onImportPdf) {
                                    Icon(Icons.Default.FileOpen, contentDescription = "Import PDF", tint = CsInk)
                                }
                                IconButton(onClick = onToggleView) {
                                    Icon(
                                        if (isGridView) Icons.Default.ViewList else Icons.Default.GridView,
                                        contentDescription = "Toggle View",
                                        tint = CsInk
                                    )
                                }
                            }
                        }

                        Spacer(Modifier.height(8.dp))

                        Surface(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(42.dp)
                                .clip(RoundedCornerShape(12.dp))
                                .clickable(onClick = onSearchClick),
                            color = CsBg,
                            shape = RoundedCornerShape(12.dp)
                        ) {
                            Row(
                                modifier = Modifier
                                    .fillMaxSize()
                                    .padding(horizontal = 14.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Search, contentDescription = null, tint = CsMuted, modifier = Modifier.size(19.dp))
                                Spacer(Modifier.width(8.dp))
                                Text(
                                    "Search scans, folders or OCR text…",
                                    fontSize = if (isCompact) 12.5.sp else 13.5.sp,
                                    color = CsMuted,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                LazyColumn(
                    modifier = Modifier
                        .fillMaxSize()
                        .widthIn(max = 960.dp),
                    contentPadding = PaddingValues(top = 12.dp, bottom = bottomListPadding)
                ) {
                    // Quick Tool Grid (auto-scales smoothly from 320dp phone to tablet!)
                    item {
                        Card(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp),
                            shape = RoundedCornerShape(18.dp),
                            colors = CardDefaults.cardColors(containerColor = CsCard),
                            elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
                        ) {
                            Column(modifier = Modifier.padding(horizontal = 6.dp, vertical = 10.dp)) {
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    QuickToolTile("Smart Scan", Icons.Default.DocumentScanner, ToolTeal, ToolTealBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onSmartScan)
                                    QuickToolTile("ID Card", Icons.Default.Badge, ToolBlue, ToolBlueBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onIdCardScan)
                                    QuickToolTile("To Text", Icons.Default.TextFields, ToolPurple, ToolPurpleBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onOcrTool)
                                    QuickToolTile("Img → PDF", Icons.Default.Collections, ToolAmber, ToolAmberBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onImageToPdf)
                                }
                                Spacer(Modifier.height(4.dp))
                                Row(modifier = Modifier.fillMaxWidth()) {
                                    QuickToolTile("Sign PDF", Icons.Default.Draw, ToolIndigo, ToolIndigoBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onSignTool)
                                    QuickToolTile("Compress", Icons.Default.Compress, ToolCoral, ToolCoralBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onCompressTool)
                                    QuickToolTile("Watermark", Icons.Default.Security, ToolRose, ToolRoseBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onWatermarkTool)
                                    QuickToolTile("QR Scan", Icons.Default.QrCodeScanner, ToolEmerald, ToolEmeraldBg, toolBadgeSize, toolLabelSize, Modifier.weight(1f), onQrScan)
                                }
                            }
                        }
                        Spacer(Modifier.height(12.dp))
                    }

                    // Offline Guarantee Banner
                    item {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 14.dp)
                                .clip(RoundedCornerShape(14.dp))
                                .background(Brush.horizontalGradient(listOf(CsTealDark, CsTeal)))
                                .clickable(onClick = onMergeTool)
                                .padding(horizontal = 16.dp, vertical = 12.dp)
                        ) {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.SpaceBetween
                            ) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = "No Watermark · 100% Offline Vault",
                                        color = Color.White,
                                        fontSize = if (isCompact) 13.sp else 14.sp,
                                        fontWeight = FontWeight.Bold,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "Auto crop, OCR, E-Sign, Merge & KYC watermark free.",
                                        color = Color.White.copy(alpha = 0.9f),
                                        fontSize = 11.sp,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                }
                                Spacer(Modifier.width(10.dp))
                                Surface(color = Color.White, shape = RoundedCornerShape(999.dp)) {
                                    Text(
                                        text = "Merge",
                                        color = CsTealDark,
                                        fontWeight = FontWeight.Bold,
                                        fontSize = 11.5.sp,
                                        modifier = Modifier.padding(horizontal = 12.dp, vertical = 6.dp)
                                    )
                                }
                            }
                        }
                        Spacer(Modifier.height(14.dp))
                    }

                    // Recent Documents Header
                    item {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 16.dp, vertical = 4.dp),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Text("Recent Documents", fontSize = 16.sp, fontWeight = FontWeight.Bold, color = CsInk)
                            Text(
                                text = "See all (${scans.size}) ›",
                                fontSize = 12.5.sp,
                                fontWeight = FontWeight.SemiBold,
                                color = CsTealDark,
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onSeeAllFiles)
                                    .padding(horizontal = 6.dp, vertical = 4.dp)
                            )
                        }
                        Spacer(Modifier.height(6.dp))
                    }

                    if (recent.isEmpty()) {
                        item {
                            Card(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp),
                                shape = RoundedCornerShape(16.dp),
                                colors = CardDefaults.cardColors(containerColor = CsCard),
                                border = BorderStroke(0.5.dp, CsDivider)
                            ) {
                                Column(
                                    modifier = Modifier
                                        .fillMaxWidth()
                                        .padding(26.dp),
                                    horizontalAlignment = Alignment.CenterHorizontally
                                ) {
                                    Box(
                                        modifier = Modifier
                                            .size(56.dp)
                                            .clip(CircleShape)
                                            .background(CsTealSoft),
                                        contentAlignment = Alignment.Center
                                    ) {
                                        Icon(Icons.Default.DocumentScanner, null, tint = CsTealDark, modifier = Modifier.size(28.dp))
                                    }
                                    Spacer(Modifier.height(12.dp))
                                    Text("No documents yet", fontSize = 15.5.sp, fontWeight = FontWeight.Bold, color = CsInk)
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        "Tap the teal camera button below to scan bills, notes, forms or ID cards into crisp PDFs.",
                                        fontSize = 12.5.sp,
                                        color = CsMuted
                                    )
                                    Spacer(Modifier.height(14.dp))
                                    Button(
                                        onClick = onSmartScan,
                                        shape = RoundedCornerShape(12.dp),
                                        colors = ButtonDefaults.buttonColors(containerColor = CsTeal)
                                    ) {
                                        Text("Start First Scan", fontWeight = FontWeight.Bold)
                                    }
                                }
                            }
                        }
                    } else if (isGridView) {
                        items(recent.chunked(columns)) { rowItems ->
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(horizontal = 14.dp, vertical = 5.dp),
                                horizontalArrangement = Arrangement.spacedBy(10.dp)
                            ) {
                                rowItems.forEach { rec ->
                                    Box(modifier = Modifier.weight(1f)) {
                                        DocGridCard(
                                            record = rec,
                                            onClick = { onOpenDoc(rec) },
                                            onShare = { onShareDoc(rec) },
                                            onRename = { onRenameDoc(rec) },
                                            onMoveFolder = { onMoveFolderDoc(rec) },
                                            onToggleStar = { onToggleStar(rec) },
                                            onSaveToDevice = { onSaveToDevice(rec) },
                                            onDelete = { onDeleteDoc(rec) }
                                        )
                                    }
                                }
                                repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                            }
                        }
                    } else {
                        items(recent, key = { it.id }) { rec ->
                            Box(modifier = Modifier.padding(horizontal = 14.dp, vertical = 4.dp)) {
                                DocListRow(
                                    record = rec,
                                    onClick = { onOpenDoc(rec) },
                                    onShare = { onShareDoc(rec) },
                                    onRename = { onRenameDoc(rec) },
                                    onMoveFolder = { onMoveFolderDoc(rec) },
                                    onToggleStar = { onToggleStar(rec) },
                                    onSaveToDevice = { onSaveToDevice(rec) },
                                    onDelete = { onDeleteDoc(rec) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun FilesTab(
    scans: List<ScanRecord>,
    folders: List<String>,
    selectedFolder: String,
    searchQuery: String,
    sortOption: SortOption,
    starredOnly: Boolean,
    isGridView: Boolean,
    bottomListPadding: Dp,
    onSearchChange: (String) -> Unit,
    onSelectFolder: (String) -> Unit,
    onAddFolder: () -> Unit,
    onSortChange: (SortOption) -> Unit,
    onToggleStarredOnly: () -> Unit,
    onToggleView: () -> Unit,
    onImportPdf: () -> Unit,
    onMergeSelected: (List<ScanRecord>) -> Unit,
    onOpenDoc: (ScanRecord) -> Unit,
    onShareDoc: (ScanRecord) -> Unit,
    onRenameDoc: (ScanRecord) -> Unit,
    onMoveFolderDoc: (ScanRecord) -> Unit,
    onToggleStar: (ScanRecord) -> Unit,
    onSaveToDevice: (ScanRecord) -> Unit,
    onDeleteDoc: (ScanRecord) -> Unit
) {
    var sortMenuOpen by remember { mutableStateOf(false) }
    var selectionMode by remember { mutableStateOf(false) }
    var selectedIds by remember { mutableStateOf(setOf<String>()) }

    val filtered = remember(scans, selectedFolder, searchQuery, sortOption, starredOnly) {
        scans.filter { doc ->
            val folderMatch = selectedFolder == ScanRecord.DEFAULT_FOLDER || doc.folder == selectedFolder
            val starMatch = !starredOnly || doc.starred
            val q = searchQuery.trim().lowercase()
            val queryMatch = q.isEmpty() ||
                doc.title.lowercase().contains(q) ||
                doc.folder.lowercase().contains(q) ||
                doc.ocrSnippet.lowercase().contains(q)
            folderMatch && starMatch && queryMatch
        }.let { list ->
            when (sortOption) {
                SortOption.NEWEST -> list.sortedByDescending { it.createdAt }
                SortOption.OLDEST -> list.sortedBy { it.createdAt }
                SortOption.NAME -> list.sortedBy { it.title.lowercase() }
                SortOption.SIZE -> list.sortedByDescending { it.sizeBytes }
            }
        }
    }

    BoxWithConstraints(modifier = Modifier.fillMaxSize().imePadding()) {
        val columns = responsiveColumns(maxWidth)

        Column(modifier = Modifier.fillMaxSize()) {
            Surface(color = CsCard, shadowElevation = 1.dp) {
                Box(
                    modifier = Modifier
                        .fillMaxWidth()
                        .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                    contentAlignment = Alignment.Center
                ) {
                    Column(
                        modifier = Modifier
                            .fillMaxWidth()
                            .widthIn(max = 960.dp)
                            .padding(horizontal = 14.dp, vertical = 10.dp)
                    ) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            verticalAlignment = Alignment.CenterVertically,
                            horizontalArrangement = Arrangement.SpaceBetween
                        ) {
                            Text("My Docs", fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CsInk)
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                if (selectionMode) {
                                    OutlinedButton(
                                        onClick = { selectionMode = false; selectedIds = emptySet() },
                                        contentPadding = PaddingValues(horizontal = 10.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) { Text("Cancel", fontSize = 12.sp) }
                                    Spacer(Modifier.width(6.dp))
                                    Button(
                                        onClick = {
                                            val chosen = scans.filter { it.id in selectedIds }
                                            selectionMode = false
                                            selectedIds = emptySet()
                                            onMergeSelected(chosen)
                                        },
                                        enabled = selectedIds.size >= 2,
                                        colors = ButtonDefaults.buttonColors(containerColor = CsTeal),
                                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 0.dp),
                                        modifier = Modifier.height(34.dp)
                                    ) { Text("Merge (${selectedIds.size})", fontSize = 12.sp, fontWeight = FontWeight.Bold) }
                                } else {
                                    IconButton(onClick = onImportPdf) { Icon(Icons.Default.FileOpen, "Import PDF", tint = CsInk) }
                                    IconButton(onClick = { selectionMode = true }) { Icon(Icons.Default.MergeType, "Batch Merge", tint = CsInk) }
                                    Box {
                                        IconButton(onClick = { sortMenuOpen = true }) { Icon(Icons.Default.Sort, "Sort", tint = CsInk) }
                                        DropdownMenu(expanded = sortMenuOpen, onDismissRequest = { sortMenuOpen = false }) {
                                            SortOption.entries.forEach { opt ->
                                                DropdownMenuItem(
                                                    text = {
                                                        Text(
                                                            opt.label,
                                                            fontWeight = if (opt == sortOption) FontWeight.Bold else FontWeight.Normal,
                                                            color = if (opt == sortOption) CsTealDark else CsInk
                                                        )
                                                    },
                                                    onClick = { sortMenuOpen = false; onSortChange(opt) }
                                                )
                                            }
                                        }
                                    }
                                    IconButton(onClick = onToggleView) {
                                        Icon(if (isGridView) Icons.Default.ViewList else Icons.Default.GridView, "Toggle View", tint = CsInk)
                                    }
                                }
                            }
                        }

                        Spacer(Modifier.height(6.dp))

                        OutlinedTextField(
                            value = searchQuery,
                            onValueChange = onSearchChange,
                            placeholder = { Text("Search file name, folder, OCR text…", fontSize = 13.sp, maxLines = 1) },
                            leadingIcon = { Icon(Icons.Default.Search, null, tint = CsMuted) },
                            singleLine = true,
                            shape = RoundedCornerShape(12.dp),
                            modifier = Modifier.fillMaxWidth(),
                            colors = OutlinedTextFieldDefaults.colors(
                                unfocusedContainerColor = CsBg,
                                focusedContainerColor = CsBg,
                                unfocusedBorderColor = Color.Transparent,
                                focusedBorderColor = CsTeal
                            )
                        )

                        Spacer(Modifier.height(6.dp))

                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .horizontalScroll(rememberScrollState()),
                            horizontalArrangement = Arrangement.spacedBy(8.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            FilterChip(
                                selected = starredOnly,
                                onClick = onToggleStarredOnly,
                                label = { Text("Starred", fontSize = 12.sp) },
                                leadingIcon = { Icon(Icons.Default.Star, null, modifier = Modifier.size(15.dp), tint = CsGold) },
                                colors = FilterChipDefaults.filterChipColors(selectedContainerColor = Color(0xFFFEF3C7))
                            )
                            folders.forEach { folder ->
                                FilterChip(
                                    selected = selectedFolder == folder,
                                    onClick = { onSelectFolder(folder) },
                                    label = { Text(folder, fontSize = 12.sp) },
                                    colors = FilterChipDefaults.filterChipColors(
                                        selectedContainerColor = CsTealSoft,
                                        selectedLabelColor = CsTealDark
                                    )
                                )
                            }
                            Surface(
                                color = CsBg,
                                shape = RoundedCornerShape(8.dp),
                                modifier = Modifier
                                    .clip(RoundedCornerShape(8.dp))
                                    .clickable(onClick = onAddFolder)
                            ) {
                                Row(
                                    modifier = Modifier.padding(horizontal = 10.dp, vertical = 7.dp),
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Icon(Icons.Default.CreateNewFolder, null, tint = CsTealDark, modifier = Modifier.size(16.dp))
                                    Spacer(Modifier.width(4.dp))
                                    Text("New", fontSize = 12.sp, fontWeight = FontWeight.SemiBold, color = CsTealDark)
                                }
                            }
                        }
                    }
                }
            }

            Box(
                modifier = Modifier
                    .fillMaxSize()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.TopCenter
            ) {
                if (filtered.isEmpty()) {
                    Box(modifier = Modifier.fillMaxSize().padding(bottom = bottomListPadding), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, modifier = Modifier.padding(32.dp)) {
                            Icon(Icons.Default.PictureAsPdf, null, tint = CsDivider, modifier = Modifier.size(56.dp))
                            Spacer(Modifier.height(8.dp))
                            Text("No matching documents", fontWeight = FontWeight.Bold, color = CsInk)
                            Text("Try another folder or tap the camera button to scan.", fontSize = 12.5.sp, color = CsMuted)
                        }
                    }
                } else {
                    LazyColumn(
                        modifier = Modifier
                            .fillMaxSize()
                            .widthIn(max = 960.dp),
                        contentPadding = PaddingValues(start = 14.dp, end = 14.dp, top = 12.dp, bottom = bottomListPadding),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        if (isGridView) {
                            items(filtered.chunked(columns)) { rowItems ->
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.spacedBy(10.dp)
                                ) {
                                    rowItems.forEach { rec ->
                                        val isSel = rec.id in selectedIds
                                        Box(modifier = Modifier.weight(1f)) {
                                            DocGridCard(
                                                record = rec,
                                                selected = isSel,
                                                selectionMode = selectionMode,
                                                onClick = {
                                                    if (selectionMode) {
                                                        selectedIds = if (isSel) selectedIds - rec.id else selectedIds + rec.id
                                                    } else onOpenDoc(rec)
                                                },
                                                onShare = { onShareDoc(rec) },
                                                onRename = { onRenameDoc(rec) },
                                                onMoveFolder = { onMoveFolderDoc(rec) },
                                                onToggleStar = { onToggleStar(rec) },
                                                onSaveToDevice = { onSaveToDevice(rec) },
                                                onDelete = { onDeleteDoc(rec) }
                                            )
                                        }
                                    }
                                    repeat(columns - rowItems.size) { Spacer(Modifier.weight(1f)) }
                                }
                            }
                        } else {
                            items(filtered, key = { it.id }) { rec ->
                                val isSel = rec.id in selectedIds
                                DocListRow(
                                    record = rec,
                                    selected = isSel,
                                    selectionMode = selectionMode,
                                    onClick = {
                                        if (selectionMode) {
                                            selectedIds = if (isSel) selectedIds - rec.id else selectedIds + rec.id
                                        } else onOpenDoc(rec)
                                    },
                                    onShare = { onShareDoc(rec) },
                                    onRename = { onRenameDoc(rec) },
                                    onMoveFolder = { onMoveFolderDoc(rec) },
                                    onToggleStar = { onToggleStar(rec) },
                                    onSaveToDevice = { onSaveToDevice(rec) },
                                    onDelete = { onDeleteDoc(rec) }
                                )
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun ToolsTab(
    bottomListPadding: Dp,
    onSmartScan: () -> Unit,
    onIdCardScan: () -> Unit,
    onImageToPdf: () -> Unit,
    onQrScan: () -> Unit,
    onMergeTool: () -> Unit,
    onCompressTool: () -> Unit,
    onImportPdf: () -> Unit,
    onOcrTool: () -> Unit,
    onSignTool: () -> Unit,
    onWatermarkTool: () -> Unit
) {
    Column(modifier = Modifier.fillMaxSize()) {
        Surface(color = CsCard, shadowElevation = 1.dp) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
                contentAlignment = Alignment.Center
            ) {
                Column(
                    modifier = Modifier
                        .fillMaxWidth()
                        .widthIn(max = 960.dp)
                        .padding(horizontal = 16.dp, vertical = 14.dp)
                ) {
                    Text("Toolbox", fontSize = 21.sp, fontWeight = FontWeight.ExtraBold, color = CsInk)
                    Text("Every pro document tool, 100% free & offline", fontSize = 12.sp, color = CsMuted)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = bottomListPadding)
            ) {
                item {
                    ToolSectionCard(
                        title = "Scan & Capture",
                        items = listOf(
                            ToolRowData("Smart Document Scan", "Auto crop, shadow removal, Magic Color & batch", Icons.Default.DocumentScanner, ToolTeal, ToolTealBg, onSmartScan),
                            ToolRowData("ID Card (2-in-1 A4)", "Scan front & back onto one crisp A4 PDF page", Icons.Default.Badge, ToolBlue, ToolBlueBg, onIdCardScan),
                            ToolRowData("Gallery Photos → PDF", "Select multiple photos & convert with filters", Icons.Default.Collections, ToolAmber, ToolAmberBg, onImageToPdf),
                            ToolRowData("QR & Barcode Scanner", "Instant Google ML scanner (UPI, URLs, codes)", Icons.Default.QrCodeScanner, ToolEmerald, ToolEmeraldBg, onQrScan)
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                }
                item {
                    ToolSectionCard(
                        title = "PDF Power Tools",
                        items = listOf(
                            ToolRowData("Merge PDFs", "Combine 2 or more documents into one PDF", Icons.Default.MergeType, ToolIndigo, ToolIndigoBg, onMergeTool),
                            ToolRowData("Compress PDF", "Shrink MBs for WhatsApp, email & govt portals", Icons.Default.Compress, ToolCoral, ToolCoralBg, onCompressTool),
                            ToolRowData("Import External PDF", "Open PDFs from WhatsApp / Downloads to edit", Icons.Default.FileOpen, ToolBlue, ToolBlueBg, onImportPdf)
                        )
                    )
                    Spacer(Modifier.height(12.dp))
                }
                item {
                    ToolSectionCard(
                        title = "Extract, Sign & Protect",
                        items = listOf(
                            ToolRowData("Image / Scan to Text (OCR)", "Extract editable text on-device & copy/share", Icons.Default.TextFields, ToolPurple, ToolPurpleBg, onOcrTool),
                            ToolRowData("E-Signature Stamp", "Draw signature once & stamp cleanly onto PDF", Icons.Default.Draw, ToolTeal, ToolTealBg, onSignTool),
                            ToolRowData("KYC Security Watermark", "Stamp 'FOR KYC ONLY' across Aadhaar / PAN PDF", Icons.Default.Security, ToolRose, ToolRoseBg, onWatermarkTool)
                        )
                    )
                }
            }
        }
    }
}

private data class ToolRowData(
    val title: String,
    val subtitle: String,
    val icon: ImageVector,
    val tint: Color,
    val bg: Color,
    val onClick: () -> Unit
)

@Composable
private fun ToolSectionCard(title: String, items: List<ToolRowData>) {
    Card(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 14.dp),
        shape = RoundedCornerShape(16.dp),
        colors = CardDefaults.cardColors(containerColor = CsCard),
        border = BorderStroke(0.5.dp, CsDivider)
    ) {
        Column(modifier = Modifier.padding(vertical = 8.dp)) {
            Text(
                text = title,
                fontSize = 13.sp,
                fontWeight = FontWeight.Bold,
                color = CsTealDark,
                modifier = Modifier.padding(horizontal = 16.dp, vertical = 8.dp)
            )
            items.forEachIndexed { idx, row ->
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .clickable(onClick = row.onClick)
                        .padding(horizontal = 16.dp, vertical = 12.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Box(
                        modifier = Modifier
                            .size(42.dp)
                            .clip(RoundedCornerShape(12.dp))
                            .background(row.bg),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(row.icon, null, tint = row.tint, modifier = Modifier.size(22.dp))
                    }
                    Spacer(Modifier.width(12.dp))
                    Column(modifier = Modifier.weight(1f)) {
                        Text(row.title, fontSize = 14.5.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                        Text(row.subtitle, fontSize = 11.5.sp, color = CsMuted, maxLines = 1, overflow = TextOverflow.Ellipsis)
                    }
                    Icon(Icons.Default.ChevronRight, null, tint = CsMuted)
                }
                if (idx < items.lastIndex) {
                    HorizontalDivider(modifier = Modifier.padding(start = 70.dp), color = CsDivider)
                }
            }
        }
    }
}

@Composable
fun MeTab(
    scans: List<ScanRecord>,
    signatures: List<SignatureRecord>,
    settings: AppSettings,
    cacheBytes: Long,
    bottomListPadding: Dp,
    onUpdateSettings: (AppSettings) -> Unit,
    onDeleteSignature: (SignatureRecord) -> Unit,
    onClearCache: () -> Unit,
    onOpenPrivacyPolicy: () -> Unit
) {
    val context = LocalContext.current
    val totalPages = scans.sumOf { it.pageCount }
    val totalBytes = scans.sumOf { it.sizeBytes }

    Column(modifier = Modifier.fillMaxSize()) {
        // Teal gradient bleeds seamlessly behind status bar & punch-hole!
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .background(Brush.verticalGradient(listOf(CsTealDark, CsTeal)))
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Top + WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.Center
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .widthIn(max = 960.dp)
                    .padding(horizontal = 18.dp, vertical = 22.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(56.dp)
                        .clip(CircleShape)
                        .background(Color.White.copy(alpha = 0.22f)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(Icons.Default.Lock, null, tint = Color.White, modifier = Modifier.size(28.dp))
                }
                Spacer(Modifier.width(14.dp))
                Column {
                    Text("ScanVeda Local Vault", color = Color.White, fontSize = 19.sp, fontWeight = FontWeight.ExtraBold)
                    Text("100% On-Device · Zero Watermark · Free", color = Color.White.copy(alpha = 0.92f), fontSize = 12.sp)
                }
            }
        }

        Box(
            modifier = Modifier
                .fillMaxSize()
                .windowInsetsPadding(WindowInsets.safeDrawing.only(WindowInsetsSides.Horizontal)),
            contentAlignment = Alignment.TopCenter
        ) {
            LazyColumn(
                modifier = Modifier
                    .fillMaxSize()
                    .widthIn(max = 960.dp),
                contentPadding = PaddingValues(top = 14.dp, bottom = bottomListPadding)
            ) {
                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CsCard),
                        border = BorderStroke(0.5.dp, CsDivider)
                    ) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(18.dp),
                            horizontalArrangement = Arrangement.SpaceEvenly
                        ) {
                            StatColumn("${scans.size}", "Documents")
                            StatColumn("$totalPages", "Pages")
                            StatColumn(formatFileSize(totalBytes), "Storage Used")
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CsCard),
                        border = BorderStroke(0.5.dp, CsDivider)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Default Camera Scan Mode", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CsInk)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                listOf(
                                    GmsDocumentScannerOptions.SCANNER_MODE_FULL to "Full ML",
                                    GmsDocumentScannerOptions.SCANNER_MODE_BASE_WITH_FILTER to "Filter",
                                    GmsDocumentScannerOptions.SCANNER_MODE_BASE to "Crop Only"
                                ).forEach { (mode, label) ->
                                    FilterChip(
                                        selected = settings.scannerMode == mode,
                                        onClick = { onUpdateSettings(settings.copy(scannerMode = mode)) },
                                        label = { Text(label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CsTealSoft,
                                            selectedLabelColor = CsTealDark
                                        )
                                    )
                                }
                            }

                            Spacer(Modifier.height(14.dp))
                            Text("Default PDF Compress Preset", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CsInk)
                            Spacer(Modifier.height(8.dp))
                            Row(
                                modifier = Modifier.horizontalScroll(rememberScrollState()),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                CompressPreset.entries.forEach { preset ->
                                    FilterChip(
                                        selected = settings.defaultCompress == preset,
                                        onClick = { onUpdateSettings(settings.copy(defaultCompress = preset)) },
                                        label = { Text(preset.label, fontSize = 12.sp) },
                                        colors = FilterChipDefaults.filterChipColors(
                                            selectedContainerColor = CsTealSoft,
                                            selectedLabelColor = CsTealDark
                                        )
                                    )
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CsCard),
                        border = BorderStroke(0.5.dp, CsDivider)
                    ) {
                        Column(modifier = Modifier.padding(16.dp)) {
                            Text("Saved Signatures (${signatures.size})", fontSize = 14.sp, fontWeight = FontWeight.Bold, color = CsInk)
                            Spacer(Modifier.height(8.dp))
                            if (signatures.isEmpty()) {
                                Text("No saved signatures yet. Open any document → Sign to draw and save one.", fontSize = 12.sp, color = CsMuted)
                            } else {
                                signatures.forEach { sig ->
                                    val bmp = remember(sig.id) {
                                        BitmapFactory.decodeFile(ScanStorage.sigFile(context, sig).absolutePath)
                                    }
                                    Row(
                                        modifier = Modifier
                                            .fillMaxWidth()
                                            .padding(vertical = 6.dp),
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        Surface(
                                            color = CsBg,
                                            shape = RoundedCornerShape(8.dp),
                                            modifier = Modifier.size(width = 110.dp, height = 44.dp)
                                        ) {
                                            if (bmp != null) {
                                                Image(bmp.asImageBitmap(), sig.name, contentScale = ContentScale.Fit, modifier = Modifier.padding(4.dp))
                                            }
                                        }
                                        Spacer(Modifier.width(12.dp))
                                        Text(sig.name, fontSize = 13.5.sp, fontWeight = FontWeight.Medium, color = CsInk, modifier = Modifier.weight(1f))
                                        IconButton(onClick = { onDeleteSignature(sig) }) {
                                            Icon(Icons.Default.Delete, "Delete signature", tint = CsDanger)
                                        }
                                    }
                                }
                            }
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                }

                item {
                    Card(
                        modifier = Modifier
                            .fillMaxWidth()
                            .padding(horizontal = 14.dp),
                        shape = RoundedCornerShape(16.dp),
                        colors = CardDefaults.cardColors(containerColor = CsCard),
                        border = BorderStroke(0.5.dp, CsDivider)
                    ) {
                        Column {
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onClearCache)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.CleaningServices, null, tint = CsTealDark)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Clear Thumbnail & Export Cache", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                                    Text("Currently ${formatFileSize(cacheBytes)} cached (keeps your PDFs safe)", fontSize = 11.5.sp, color = CsMuted)
                                }
                            }
                            HorizontalDivider(color = CsDivider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .clickable(onClick = onOpenPrivacyPolicy)
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Policy, null, tint = CsTealDark)
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text("Privacy Policy", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                                    Text("Documents stay 100% on your device", fontSize = 11.5.sp, color = CsMuted)
                                }
                                Icon(Icons.Default.ChevronRight, null, tint = CsMuted)
                            }
                            HorizontalDivider(color = CsDivider)
                            Row(
                                modifier = Modifier
                                    .fillMaxWidth()
                                    .padding(16.dp),
                                verticalAlignment = Alignment.CenterVertically
                            ) {
                                Icon(Icons.Default.Info, null, tint = CsMuted)
                                Spacer(Modifier.width(12.dp))
                                Column {
                                    Text("ScanVeda v3.0.0", fontSize = 14.sp, fontWeight = FontWeight.SemiBold, color = CsInk)
                                    Text("Support: ${AdConfig.SUPPORT_EMAIL}", fontSize = 11.5.sp, color = CsMuted)
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun StatColumn(value: String, label: String) {
    Column(horizontalAlignment = Alignment.CenterHorizontally) {
        Text(value, fontSize = 20.sp, fontWeight = FontWeight.ExtraBold, color = CsTealDark)
        Text(label, fontSize = 11.5.sp, color = CsMuted)
    }
}

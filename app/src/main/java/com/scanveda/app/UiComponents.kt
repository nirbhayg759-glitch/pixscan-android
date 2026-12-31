package com.scanveda.app

import android.graphics.Bitmap
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.CheckCircle
import androidx.compose.material.icons.filled.Delete
import androidx.compose.material.icons.filled.Download
import androidx.compose.material.icons.filled.DriveFileMove
import androidx.compose.material.icons.filled.Edit
import androidx.compose.material.icons.filled.MoreVert
import androidx.compose.material.icons.filled.PictureAsPdf
import androidx.compose.material.icons.filled.Share
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.filled.StarBorder
import androidx.compose.material3.Card
import androidx.compose.material3.CardDefaults
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.TextUnit
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

fun formatFileSize(bytes: Long): String {
    return when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> String.format(Locale.US, "%.0f KB", bytes / 1024f)
        else -> String.format(Locale.US, "%.2f MB", bytes / (1024f * 1024f))
    }
}

fun formatDocDate(millis: Long): String {
    return SimpleDateFormat("dd MMM, hh:mm a", Locale.getDefault()).format(Date(millis))
}

@Composable
fun PdfThumbnail(
    record: ScanRecord,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val bitmap by produceState<Bitmap?>(initialValue = null, record.id, record.sizeBytes, record.pageCount) {
        value = withContext(Dispatchers.IO) {
            PdfEngine.renderThumbnailIfMissing(
                ScanStorage.pdfFile(context, record),
                ScanStorage.thumbFile(context, record),
                maxDim = 420
            )
        }
    }

    Box(
        modifier = modifier.background(Color(0xFFF1F5F9)),
        contentAlignment = Alignment.Center
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = record.title,
                modifier = Modifier.fillMaxSize(),
                contentScale = ContentScale.Crop
            )
        } else {
            Icon(
                imageVector = Icons.Default.PictureAsPdf,
                contentDescription = null,
                tint = CsTeal,
                modifier = Modifier.size(30.dp)
            )
        }
    }
}

@Composable
fun QuickToolTile(
    label: String,
    icon: ImageVector,
    tint: Color,
    bgColor: Color,
    badgeSize: Dp = 48.dp,
    labelSize: TextUnit = 11.sp,
    modifier: Modifier = Modifier,
    onClick: () -> Unit
) {
    Column(
        modifier = modifier
            .clip(RoundedCornerShape(14.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 2.dp),
        horizontalAlignment = Alignment.CenterHorizontally
    ) {
        Box(
            modifier = Modifier
                .size(badgeSize)
                .clip(RoundedCornerShape(badgeSize * 0.34f))
                .background(bgColor),
            contentAlignment = Alignment.Center
        ) {
            Icon(
                imageVector = icon,
                contentDescription = label,
                tint = tint,
                modifier = Modifier.size(badgeSize * 0.5f)
            )
        }
        Spacer(Modifier.height(6.dp))
        Text(
            text = label,
            fontSize = labelSize,
            fontWeight = FontWeight.Medium,
            color = CsInk,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            textAlign = TextAlign.Center
        )
    }
}

@Composable
fun DocGridCard(
    record: ScanRecord,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onToggleStar: () -> Unit,
    onSaveToDevice: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CsCard),
        border = if (selected) BorderStroke(2.dp, CsTeal) else BorderStroke(0.5.dp, CsDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 1.dp)
    ) {
        Column {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.82f)
            ) {
                PdfThumbnail(record = record, modifier = Modifier.fillMaxSize())
                Surface(
                    color = Color.Black.copy(alpha = 0.65f),
                    shape = RoundedCornerShape(6.dp),
                    modifier = Modifier
                        .align(Alignment.BottomStart)
                        .padding(8.dp)
                ) {
                    Text(
                        text = "${record.pageCount} pg",
                        color = Color.White,
                        fontSize = 10.sp,
                        fontWeight = FontWeight.Bold,
                        modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                    )
                }
                if (selectionMode) {
                    Icon(
                        imageVector = Icons.Default.CheckCircle,
                        contentDescription = null,
                        tint = if (selected) CsTeal else Color.White.copy(alpha = 0.85f),
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(8.dp)
                            .size(24.dp)
                    )
                } else if (record.starred) {
                    Box(
                        modifier = Modifier
                            .align(Alignment.TopEnd)
                            .padding(7.dp)
                            .size(24.dp)
                            .clip(CircleShape)
                            .background(Color.White.copy(alpha = 0.92f)),
                        contentAlignment = Alignment.Center
                    ) {
                        Icon(
                            imageVector = Icons.Default.Star,
                            contentDescription = "Starred",
                            tint = CsGold,
                            modifier = Modifier.size(15.dp)
                        )
                    }
                }
            }
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(start = 10.dp, top = 8.dp, bottom = 8.dp, end = 2.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = record.title,
                        fontSize = 13.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CsInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${formatFileSize(record.sizeBytes)} · ${formatDocDate(record.createdAt)}",
                        fontSize = 10.sp,
                        color = CsMuted,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                if (!selectionMode) {
                    Box {
                        IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(32.dp)) {
                            Icon(Icons.Default.MoreVert, contentDescription = "More", tint = CsMuted, modifier = Modifier.size(18.dp))
                        }
                        DocActionMenu(
                            expanded = menuOpen,
                            starred = record.starred,
                            onDismiss = { menuOpen = false },
                            onShare = { menuOpen = false; onShare() },
                            onRename = { menuOpen = false; onRename() },
                            onMoveFolder = { menuOpen = false; onMoveFolder() },
                            onToggleStar = { menuOpen = false; onToggleStar() },
                            onSaveToDevice = { menuOpen = false; onSaveToDevice() },
                            onDelete = { menuOpen = false; onDelete() }
                        )
                    }
                }
            }
        }
    }
}

@Composable
fun DocListRow(
    record: ScanRecord,
    selected: Boolean = false,
    selectionMode: Boolean = false,
    onClick: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onToggleStar: () -> Unit,
    onSaveToDevice: () -> Unit,
    onDelete: () -> Unit
) {
    var menuOpen by remember { mutableStateOf(false) }

    Card(
        modifier = Modifier
            .fillMaxWidth()
            .clickable(onClick = onClick),
        shape = RoundedCornerShape(14.dp),
        colors = CardDefaults.cardColors(containerColor = CsCard),
        border = if (selected) BorderStroke(1.8.dp, CsTeal) else BorderStroke(0.5.dp, CsDivider),
        elevation = CardDefaults.cardElevation(defaultElevation = 0.5.dp)
    ) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(10.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            PdfThumbnail(
                record = record,
                modifier = Modifier
                    .size(width = 56.dp, height = 72.dp)
                    .clip(RoundedCornerShape(8.dp))
            )
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Text(
                        text = record.title,
                        fontSize = 14.5.sp,
                        fontWeight = FontWeight.SemiBold,
                        color = CsInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f, fill = false)
                    )
                    if (record.starred) {
                        Spacer(Modifier.width(4.dp))
                        Icon(Icons.Default.Star, contentDescription = null, tint = CsGold, modifier = Modifier.size(14.dp))
                    }
                }
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${formatDocDate(record.createdAt)} · ${formatFileSize(record.sizeBytes)}",
                    fontSize = 11.5.sp,
                    color = CsMuted,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Spacer(Modifier.height(6.dp))
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    Surface(color = CsTealSoft, shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = "${record.pageCount} pg",
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Bold,
                            color = CsTealDark,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                    Surface(color = Color(0xFFF3F4F6), shape = RoundedCornerShape(6.dp)) {
                        Text(
                            text = record.folder,
                            fontSize = 10.sp,
                            fontWeight = FontWeight.Medium,
                            color = CsMuted,
                            maxLines = 1,
                            overflow = TextOverflow.Ellipsis,
                            modifier = Modifier.padding(horizontal = 6.dp, vertical = 2.dp)
                        )
                    }
                }
            }
            if (selectionMode) {
                Icon(
                    imageVector = Icons.Default.CheckCircle,
                    contentDescription = null,
                    tint = if (selected) CsTeal else CsDivider,
                    modifier = Modifier
                        .padding(horizontal = 6.dp)
                        .size(26.dp)
                )
            } else {
                IconButton(onClick = onShare, modifier = Modifier.size(36.dp)) {
                    Icon(Icons.Default.Share, contentDescription = "Share", tint = CsTealDark, modifier = Modifier.size(20.dp))
                }
                Box {
                    IconButton(onClick = { menuOpen = true }, modifier = Modifier.size(36.dp)) {
                        Icon(Icons.Default.MoreVert, contentDescription = "More", tint = CsMuted, modifier = Modifier.size(20.dp))
                    }
                    DocActionMenu(
                        expanded = menuOpen,
                        starred = record.starred,
                        onDismiss = { menuOpen = false },
                        onShare = { menuOpen = false; onShare() },
                        onRename = { menuOpen = false; onRename() },
                        onMoveFolder = { menuOpen = false; onMoveFolder() },
                        onToggleStar = { menuOpen = false; onToggleStar() },
                        onSaveToDevice = { menuOpen = false; onSaveToDevice() },
                        onDelete = { menuOpen = false; onDelete() }
                    )
                }
            }
        }
    }
}

@Composable
private fun DocActionMenu(
    expanded: Boolean,
    starred: Boolean,
    onDismiss: () -> Unit,
    onShare: () -> Unit,
    onRename: () -> Unit,
    onMoveFolder: () -> Unit,
    onToggleStar: () -> Unit,
    onSaveToDevice: () -> Unit,
    onDelete: () -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text("Share PDF") },
            leadingIcon = { Icon(Icons.Default.Share, null) },
            onClick = onShare
        )
        DropdownMenuItem(
            text = { Text("Save to Downloads") },
            leadingIcon = { Icon(Icons.Default.Download, null) },
            onClick = onSaveToDevice
        )
        DropdownMenuItem(
            text = { Text("Rename") },
            leadingIcon = { Icon(Icons.Default.Edit, null) },
            onClick = onRename
        )
        DropdownMenuItem(
            text = { Text("Move to Folder") },
            leadingIcon = { Icon(Icons.Default.DriveFileMove, null) },
            onClick = onMoveFolder
        )
        DropdownMenuItem(
            text = { Text(if (starred) "Remove Star" else "Add Star") },
            leadingIcon = { Icon(if (starred) Icons.Default.Star else Icons.Default.StarBorder, null, tint = CsGold) },
            onClick = onToggleStar
        )
        DropdownMenuItem(
            text = { Text("Delete", color = CsDanger) },
            leadingIcon = { Icon(Icons.Default.Delete, null, tint = CsDanger) },
            onClick = onDelete
        )
    }
}

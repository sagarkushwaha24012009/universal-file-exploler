package com.example.ui.screens

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FileCopy
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Radar
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.engine.FileEntryItem
import com.example.engine.StorageStats
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisLoadingCard
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.viewmodel.StorageScanUiState

@Composable
fun StorageAnalyzerScreen(
    hasAllFilesAccess: Boolean,
    storageStats: StorageStats,
    savedRootCount: Int,
    scanState: StorageScanUiState,
    onStartScan: (Long) -> Unit,
    onCancelScan: () -> Unit,
    onOpenFile: (Uri) -> Unit,
    onDeleteFile: (FileEntryItem, Long) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    var thresholdBytes by remember { mutableLongStateOf(50L * 1024L * 1024L) }
    var deleteCandidate by remember { mutableStateOf<FileEntryItem?>(null) }

    val usedRatio = (storageStats.usedBytes.toFloat() / storageStats.totalBytes.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)
    val thresholds = listOf(
        "10 MB" to 10L * 1024L * 1024L,
        "50 MB" to 50L * 1024L * 1024L,
        "100 MB" to 100L * 1024L * 1024L
    )

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.yellowSoft, showShadow = true) {
                Column(modifier = Modifier.fillMaxWidth()) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(Icons.Outlined.Storage, tokens.teal, size = 44.dp)
                        Spacer(Modifier.width(12.dp))
                        Column {
                            Text("Device Storage", style = MaterialTheme.typography.titleLarge, color = tokens.ink)
                            Text(
                                "${Formatter.formatShortFileSize(context, storageStats.usedBytes)} used • ${Formatter.formatShortFileSize(context, storageStats.freeBytes)} free",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                    }
                    Spacer(Modifier.height(12.dp))
                    LinearProgressIndicator(
                        progress = { usedRatio },
                        color = if (usedRatio > 0.85f) tokens.coral else tokens.teal,
                        trackColor = tokens.cardSurface,
                        modifier = Modifier
                            .fillMaxWidth()
                            .height(12.dp)
                            .clip(RoundedCornerShape(6.dp))
                            .border(2.dp, tokens.borderColor, RoundedCornerShape(6.dp))
                    )
                    Spacer(Modifier.height(6.dp))
                    Text(
                        "Total capacity: ${Formatter.formatShortFileSize(context, storageStats.totalBytes)} • ${(usedRatio * 100).toInt()}% used",
                        style = MaterialTheme.typography.labelMedium,
                        color = tokens.ink
                    )
                }
            }
        }

        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Large File Threshold", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        thresholds.forEach { (label, bytes) ->
                            MemphisChip(
                                label = label,
                                selected = thresholdBytes == bytes,
                                selectedColor = tokens.coral,
                                onClick = { thresholdBytes = bytes }
                            )
                        }
                    }
                    Text(
                        text = if (hasAllFilesAccess) {
                            "Scans all readable shared storage on your device for large files and exact SHA-256 duplicates."
                        } else {
                            "Scans your $savedRootCount saved SAF folder(s) for large files and exact SHA-256 duplicates."
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText
                    )
                    if (scanState is StorageScanUiState.Scanning) {
                        MemphisButton(
                            text = "Cancel Scan",
                            icon = Icons.Outlined.Close,
                            containerColor = tokens.ink,
                            onClick = onCancelScan,
                            testTag = "cancel_scan_button"
                        )
                    } else {
                        MemphisButton(
                            text = "Scan Saved Folders",
                            icon = Icons.Outlined.Radar,
                            containerColor = tokens.coral,
                            onClick = { onStartScan(thresholdBytes) },
                            testTag = "start_storage_scan_button"
                        )
                    }
                }
            }
        }

        when (scanState) {
            is StorageScanUiState.Idle -> {
                item {
                    MemphisEmptyState(
                        icon = Icons.Outlined.Radar,
                        title = "Ready to analyze",
                        message = "Tap Scan Saved Folders to find oversized files and identical duplicates safely using SHA-256."
                    )
                }
            }
            is StorageScanUiState.Scanning -> {
                item {
                    MemphisLoadingCard(
                        title = "Scanning ${scanState.scannedCount} files…",
                        subtitle = scanState.currentLabel
                    )
                }
            }
            is StorageScanUiState.Error -> {
                item {
                    MemphisErrorCard(
                        message = scanState.message,
                        retryLabel = "Retry",
                        onRetry = { onStartScan(thresholdBytes) }
                    )
                }
            }
            is StorageScanUiState.Done -> {
                val result = scanState.result
                item {
                    MemphisCard(containerColor = tokens.tealSoft) {
                        Row(
                            modifier = Modifier.fillMaxWidth(),
                            horizontalArrangement = Arrangement.SpaceBetween,
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            Column {
                                Text("Scan Complete", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                Text(
                                    "${result.scannedFileCount} files • ${Formatter.formatShortFileSize(context, result.scannedBytes)}",
                                    style = MaterialTheme.typography.bodySmall,
                                    color = tokens.ink
                                )
                            }
                            MemphisBadge(
                                "${result.largeFiles.size} large / ${result.duplicateGroups.size} dup groups",
                                tokens.yellow,
                                monospace = true
                            )
                        }
                    }
                }

                item {
                    MemphisSectionHeader("Large Files", subtitle = "${result.largeFiles.size} above threshold")
                }
                if (result.largeFiles.isEmpty()) {
                    item {
                        MemphisCard(containerColor = tokens.cardSurface) {
                            Text("No files exceeded the selected threshold.", style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
                        }
                    }
                } else {
                    items(result.largeFiles, key = { "large_${it.uriString}" }) { file ->
                        ScannedFileRow(
                            file = file,
                            onOpen = { onOpenFile(Uri.parse(file.uriString)) },
                            onDelete = { deleteCandidate = file }
                        )
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    MemphisSectionHeader("Exact Duplicates (SHA-256)", subtitle = "${result.duplicateGroups.size} matching group(s)")
                }
                if (result.duplicateGroups.isEmpty()) {
                    item {
                        MemphisCard(containerColor = tokens.cardSurface) {
                            Text("No exact SHA-256 duplicate files detected in your saved folders.", style = MaterialTheme.typography.bodyMedium, color = tokens.mutedText)
                        }
                    }
                } else {
                    items(result.duplicateGroups, key = { it.sha256Hex }) { group ->
                        MemphisCard(containerColor = tokens.coralSoft) {
                            Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.FileCopy, contentDescription = null, tint = tokens.ink)
                                        Spacer(Modifier.width(6.dp))
                                        Text("${group.files.size} identical copies", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                    }
                                    MemphisBadge(
                                        Formatter.formatShortFileSize(context, group.sizeBytes),
                                        tokens.yellow,
                                        monospace = true
                                    )
                                }
                                Text(
                                    "SHA-256: ${group.sha256Hex.take(20)}…",
                                    style = MaterialTheme.typography.labelSmall,
                                    color = tokens.mutedText
                                )
                                group.files.forEach { f ->
                                    ScannedFileRow(
                                        file = f,
                                        onOpen = { onOpenFile(Uri.parse(f.uriString)) },
                                        onDelete = { deleteCandidate = f }
                                    )
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    deleteCandidate?.let { file ->
        AlertDialog(
            onDismissRequest = { deleteCandidate = null },
            title = { Text("Delete file?") },
            text = { Text("Permanently remove '${file.name}' (${Formatter.formatShortFileSize(context, file.sizeBytes)})?") },
            confirmButton = {
                TextButton(onClick = {
                    val target = file
                    deleteCandidate = null
                    onDeleteFile(target, thresholdBytes)
                }) { Text("Delete", color = tokens.coral) }
            },
            dismissButton = {
                TextButton(onClick = { deleteCandidate = null }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ScannedFileRow(
    file: FileEntryItem,
    onOpen: () -> Unit,
    onDelete: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    MemphisCard(
        containerColor = tokens.cardSurface,
        contentPadding = PaddingValues(10.dp),
        onClick = onOpen
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            Icon(Icons.Outlined.InsertDriveFile, contentDescription = null, tint = tokens.ink)
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(file.name, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                Text(
                    "${file.extension.uppercase().ifBlank { "FILE" }} • ${Formatter.formatShortFileSize(context, file.sizeBytes)}",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
            }
            if (file.canDelete) {
                IconButton(onClick = onDelete) {
                    Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete ${file.name}", tint = tokens.coral)
                }
            }
        }
    }
}

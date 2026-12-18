package com.example.ui.screens

import android.net.Uri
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
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.ViewList
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentFileEntity
import com.example.data.model.FileBookmark
import com.example.engine.FileIntelligenceEngine
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens

private enum class FilesFilter(val label: String) {
    RECENT("Recent"),
    FAVORITES("Favorites")
}

@Composable
fun FilesScreen(
    recentFiles: List<RecentFileEntity>,
    bookmarks: List<FileBookmark>,
    defaultGridMode: Boolean,
    onPickDocument: () -> Unit,
    onPickPhoto: () -> Unit,
    onCreateZip: () -> Unit,
    onOpenUri: (Uri) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var filter by remember { mutableStateOf(FilesFilter.RECENT) }
    var isGrid by remember(defaultGridMode) { mutableStateOf(defaultGridMode) }
    val favorites = remember(bookmarks) { bookmarks.filter { it.favorite } }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth(),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                MemphisButton(
                    text = "Open File",
                    onClick = onPickDocument,
                    containerColor = tokens.coral,
                    icon = Icons.Outlined.FolderOpen,
                    modifier = Modifier.weight(1f),
                    testTag = "files_open_doc_button"
                )
                MemphisButton(
                    text = "Photos",
                    onClick = onPickPhoto,
                    containerColor = tokens.teal,
                    contentColor = tokens.ink,
                    icon = Icons.Outlined.PhotoLibrary,
                    modifier = Modifier.weight(1f),
                    testTag = "files_pick_photo_button"
                )
            }
            Row(
                modifier = Modifier.fillMaxWidth(),
                verticalAlignment = Alignment.CenterVertically,
                horizontalArrangement = Arrangement.SpaceBetween
            ) {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    items(FilesFilter.entries) { item ->
                        MemphisChip(
                            label = if (item == FilesFilter.FAVORITES) "${item.label} (${favorites.size})" else "${item.label} (${recentFiles.size})",
                            selected = filter == item,
                            onClick = { filter = item },
                            selectedColor = tokens.yellow,
                            selectedTextColor = tokens.ink,
                            testTag = "files_filter_${item.name.lowercase()}"
                        )
                    }
                    item {
                        MemphisChip(
                            label = "New ZIP",
                            selected = false,
                            onClick = onCreateZip,
                            icon = Icons.Outlined.Archive,
                            testTag = "files_create_zip_chip"
                        )
                    }
                }
                IconButton(onClick = { isGrid = !isGrid }) {
                    Icon(
                        imageVector = if (isGrid) Icons.Outlined.ViewList else Icons.Outlined.GridView,
                        contentDescription = if (isGrid) "Switch to list view" else "Switch to grid view",
                        tint = tokens.ink
                    )
                }
            }
        }

        Spacer(Modifier.height(10.dp))

        when (filter) {
            FilesFilter.RECENT -> {
                if (recentFiles.isEmpty()) {
                    MemphisEmptyState(
                        icon = Icons.Outlined.FolderOpen,
                        title = "Your workspace is clean",
                        message = "Use Open File (SAF) or Photos (zero-permission Photo Picker) to inspect, view, or convert files.",
                        actionLabel = "Browse Storage",
                        onAction = onPickDocument
                    )
                } else if (isGrid) {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 156.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(recentFiles, key = { it.uriString }) { file ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onOpenUri(Uri.parse(file.uriString)) }
                            ) {
                                Column {
                                    Row(
                                        modifier = Modifier.fillMaxWidth(),
                                        horizontalArrangement = Arrangement.SpaceBetween,
                                        verticalAlignment = Alignment.CenterVertically
                                    ) {
                                        MemphisBadge(
                                            text = file.extension.uppercase().ifBlank { "BIN" },
                                            containerColor = tokens.tealSoft,
                                            monospace = true
                                        )
                                        IconButton(onClick = { onDeleteRecent(file.uriString) }) {
                                            Icon(Icons.Outlined.DeleteOutline, "Remove from recents", tint = tokens.mutedText)
                                        }
                                    }
                                    Spacer(Modifier.height(8.dp))
                                    Text(
                                        text = file.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.ink,
                                        maxLines = 2,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Spacer(Modifier.height(4.dp))
                                    Text(
                                        text = FileIntelligenceEngine.formatBytes(file.sizeBytes),
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.mutedText
                                    )
                                }
                            }
                        }
                    }
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        items(recentFiles, key = { it.uriString }) { file ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onOpenUri(Uri.parse(file.uriString)) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MemphisIconBox(Icons.Outlined.InsertDriveFile, tokens.yellowSoft, size = 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(file.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${file.extension.uppercase().ifBlank { "BIN" }} • ${FileIntelligenceEngine.formatBytes(file.sizeBytes)} • ${file.departmentId}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText
                                        )
                                    }
                                    IconButton(onClick = { onDeleteRecent(file.uriString) }) {
                                        Icon(Icons.Outlined.DeleteOutline, "Remove recent", tint = tokens.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
            }

            FilesFilter.FAVORITES -> {
                if (favorites.isEmpty()) {
                    MemphisEmptyState(
                        icon = Icons.Outlined.Star,
                        title = "No cloud favorites yet",
                        message = "Open any file in the Universal Viewer and tap the star icon to sync it across devices."
                    )
                } else {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        modifier = Modifier.weight(1f)
                    ) {
                        item {
                            MemphisSectionHeader("Starred Files", subtitle = "Synced with Firestore")
                        }
                        items(favorites, key = { it.id }) { bm ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = { onOpenUri(Uri.parse(bm.uriString)) }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    MemphisIconBox(Icons.Outlined.Star, tokens.yellow, size = 40.dp)
                                    Spacer(Modifier.width(12.dp))
                                    Column(modifier = Modifier.weight(1f)) {
                                        Text(bm.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                        Text(
                                            "${bm.extension.uppercase().ifBlank { "BIN" }} • ${FileIntelligenceEngine.formatBytes(bm.sizeBytes)}",
                                            style = MaterialTheme.typography.labelSmall,
                                            color = tokens.mutedText
                                        )
                                    }
                                    IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                        Icon(Icons.Outlined.DeleteOutline, "Remove favorite", tint = tokens.mutedText)
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }
}

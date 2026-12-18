package com.example.ui.screens

import android.net.Uri
import android.text.format.Formatter
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.border
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items as gridItems
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.automirrored.outlined.ViewList
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.Archive
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.CheckBox
import androidx.compose.material.icons.outlined.CheckBoxOutlineBlank
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Code
import androidx.compose.material.icons.outlined.ContentCopy
import androidx.compose.material.icons.outlined.CreateNewFolder
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Download
import androidx.compose.material.icons.outlined.DriveFileMove
import androidx.compose.material.icons.outlined.DriveFileRenameOutline
import androidx.compose.material.icons.outlined.Favorite
import androidx.compose.material.icons.outlined.FavoriteBorder
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.FolderSpecial
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Movie
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.PhoneAndroid
import androidx.compose.material.icons.outlined.PhotoCamera
import androidx.compose.material.icons.outlined.PhotoLibrary
import androidx.compose.material.icons.outlined.PlayCircleOutline
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Refresh
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.SelectAll
import androidx.compose.material.icons.outlined.Sort
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material.icons.outlined.Visibility
import androidx.compose.material.icons.outlined.VisibilityOff
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentFileEntity
import com.example.data.local.SavedFolderRootEntity
import com.example.data.model.FileBookmark
import com.example.data.model.Workspace
import com.example.engine.DeviceQuickFolder
import com.example.engine.FileEntryItem
import com.example.engine.FileSortMode
import com.example.engine.FolderCrumb
import com.example.engine.SmartCategory
import com.example.engine.StorageStats
import com.example.engine.isLocalFile
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisLoadingCard
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

private val MEDIA_EXTENSIONS = setOf(
    "mp3", "wav", "flac", "m4a", "ogg", "aac", "opus",
    "mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v"
)

@Composable
fun FileManagerScreen(
    hasAllFilesAccess: Boolean,
    quickFolders: List<DeviceQuickFolder>,
    deviceSearchQuery: String,
    deviceFiles: List<FileEntryItem>,
    isLoadingDeviceFiles: Boolean,
    showHiddenFiles: Boolean,
    storageStats: StorageStats,
    savedRoots: List<SavedFolderRootEntity>,
    breadcrumbs: List<FolderCrumb>,
    folderEntries: List<FileEntryItem>,
    isLoadingFolder: Boolean,
    folderError: String?,
    sortMode: FileSortMode,
    smartCategory: SmartCategory,
    selectedUris: Set<String>,
    recentFiles: List<RecentFileEntity>,
    bookmarks: List<FileBookmark>,
    workspaces: List<Workspace>,
    defaultGridMode: Boolean,
    onRequestAllFilesAccess: () -> Unit,
    onOpenQuickFolder: (DeviceQuickFolder) -> Unit,
    onDeviceSearchChange: (String) -> Unit,
    onToggleShowHidden: () -> Unit,
    onRefreshDeviceFiles: () -> Unit,
    onAddFolderRoot: () -> Unit,
    onRemoveFolderRoot: (String) -> Unit,
    onOpenRoot: (SavedFolderRootEntity) -> Unit,
    onOpenSubfolder: (FileEntryItem) -> Unit,
    onNavigateBreadcrumb: (Int) -> Unit,
    onCloseFolderView: () -> Unit,
    onRefreshFolder: () -> Unit,
    onSetSortMode: (FileSortMode) -> Unit,
    onSetSmartCategory: (SmartCategory) -> Unit,
    onToggleSelect: (String) -> Unit,
    onSelectAllVisible: (List<FileEntryItem>) -> Unit,
    onClearSelection: () -> Unit,
    onCreateFolder: (String) -> Unit,
    onRenameEntry: (FileEntryItem, String) -> Unit,
    onDeleteEntries: (List<FileEntryItem>) -> Unit,
    onCopyOrMoveEntries: (List<FileEntryItem>, SavedFolderRootEntity, Boolean) -> Unit,
    onCopyOrMoveToLocalPath: (List<FileEntryItem>, String, String, Boolean) -> Unit,
    onCompressEntriesToZip: (List<FileEntryItem>) -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onPickDocument: () -> Unit,
    onPickPhoto: () -> Unit,
    onOpenUriInspect: (Uri) -> Unit,
    onOpenEntry: (FileEntryItem, List<FileEntryItem>) -> Unit,
    onOpenUriSmart: (Uri, String, String) -> Unit,
    onPlayEntry: (FileEntryItem, List<FileEntryItem>) -> Unit,
    onOpenConverterForEntry: (Uri) -> Unit,
    onSendEntryToAi: (Uri) -> Unit,
    onToggleFavoriteEntry: (FileEntryItem) -> Unit,
    onPinUriToWorkspace: (Workspace, String) -> Unit,
    onDeleteRecent: (String) -> Unit,
    onDeleteBookmark: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current

    var isGridMode by remember(defaultGridMode) { mutableStateOf(defaultGridMode) }
    var sortMenuExpanded by remember { mutableStateOf(false) }
    var showNewFolderDialog by remember { mutableStateOf(false) }
    var renameTarget by remember { mutableStateOf<FileEntryItem?>(null) }
    var deleteTargets by remember { mutableStateOf<List<FileEntryItem>>(emptyList()) }
    var moveOrCopyRequest by remember { mutableStateOf<Pair<List<FileEntryItem>, Boolean>?>(null) }
    var pinUriTarget by remember { mutableStateOf<String?>(null) }

    val inFolder = breadcrumbs.isNotEmpty()
    val filteredEntries = remember(folderEntries, smartCategory) {
        folderEntries.filter { smartCategory.matches(it) }
    }
    val activeEntries = if (inFolder) folderEntries else deviceFiles
    val selectedEntries = remember(activeEntries, selectedUris) {
        activeEntries.filter { it.uriString in selectedUris }
    }
    val isSelectionMode = selectedUris.isNotEmpty()

    val filteredRecents = remember(recentFiles, smartCategory) {
        recentFiles.filter { rec -> matchesRecentCategory(rec, smartCategory) }
    }
    val usedRatio = (storageStats.usedBytes.toFloat() / storageStats.totalBytes.toFloat().coerceAtLeast(1f)).coerceIn(0f, 1f)

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))

        // 1. Live StatFs Storage Bar
        MemphisCard(
            containerColor = tokens.yellowSoft,
            showShadow = false,
            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 10.dp),
            onClick = onOpenStorageAnalyzer,
            modifier = Modifier.testTag("storage_summary_card")
        ) {
            Column(modifier = Modifier.fillMaxWidth()) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Storage, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(18.dp))
                        Spacer(Modifier.width(8.dp))
                        Text("Internal Storage", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                        if (hasAllFilesAccess) {
                            Spacer(Modifier.width(8.dp))
                            MemphisBadge("ALL FILES", tokens.teal, monospace = true)
                        }
                    }
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text(
                            text = "${Formatter.formatShortFileSize(context, storageStats.freeBytes)} free",
                            style = MaterialTheme.typography.labelMedium,
                            color = tokens.ink
                        )
                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = "Open storage analyzer", tint = tokens.ink, modifier = Modifier.size(18.dp))
                    }
                }
                Spacer(Modifier.height(6.dp))
                LinearProgressIndicator(
                    progress = { usedRatio },
                    color = if (usedRatio > 0.85f) tokens.coral else tokens.teal,
                    trackColor = tokens.cardSurface,
                    modifier = Modifier
                        .fillMaxWidth()
                        .height(8.dp)
                        .clip(RoundedCornerShape(4.dp))
                        .border(1.5.dp, tokens.borderColor, RoundedCornerShape(4.dp))
                )
                Spacer(Modifier.height(4.dp))
                Text(
                    text = "${Formatter.formatShortFileSize(context, storageStats.usedBytes)} used of ${Formatter.formatShortFileSize(context, storageStats.totalBytes)} • Tap for Large & Duplicate Finder",
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 2. Smart Category Shortcuts Strip
        LazyRow(
            horizontalArrangement = Arrangement.spacedBy(8.dp),
            modifier = Modifier.fillMaxWidth()
        ) {
            items(SmartCategory.entries, key = { it.name }) { cat ->
                MemphisChip(
                    label = cat.label,
                    selected = smartCategory == cat,
                    selectedColor = tokens.coral,
                    icon = categoryIcon(cat),
                    onClick = { onSetSmartCategory(cat) },
                    testTag = "smart_cat_${cat.name.lowercase()}"
                )
            }
        }

        Spacer(Modifier.height(10.dp))

        // 3. Batch Selection Bar OR Folder Breadcrumb Toolbar
        if (isSelectionMode) {
            MemphisCard(
                containerColor = tokens.tealSoft,
                contentPadding = PaddingValues(horizontal = 8.dp, vertical = 4.dp),
                modifier = Modifier.testTag("batch_action_bar")
            ) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp)
                ) {
                    IconButton(onClick = onClearSelection) {
                        Icon(Icons.Outlined.Close, contentDescription = "Clear selection", tint = tokens.ink)
                    }
                    Text(
                        text = "${selectedUris.size} selected",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.ink,
                        modifier = Modifier.padding(end = 6.dp)
                    )
                    IconButton(onClick = { onSelectAllVisible(if (inFolder) filteredEntries else deviceFiles) }) {
                        Icon(Icons.Outlined.SelectAll, contentDescription = "Select all", tint = tokens.ink)
                    }
                    if (selectedEntries.size == 1 && selectedEntries.first().canRename) {
                        IconButton(onClick = { renameTarget = selectedEntries.first() }) {
                            Icon(Icons.Outlined.DriveFileRenameOutline, contentDescription = "Rename", tint = tokens.ink)
                        }
                    }
                    val fileOnlySelection = selectedEntries.filter { !it.isDirectory }
                    val canMoveCopy = selectedEntries.isNotEmpty() && (quickFolders.isNotEmpty() || savedRoots.isNotEmpty())
                    if (canMoveCopy) {
                        IconButton(onClick = { moveOrCopyRequest = selectedEntries to false }) {
                            Icon(Icons.Outlined.ContentCopy, contentDescription = "Copy", tint = tokens.ink)
                        }
                        IconButton(onClick = { moveOrCopyRequest = selectedEntries to true }) {
                            Icon(Icons.Outlined.DriveFileMove, contentDescription = "Move", tint = tokens.ink)
                        }
                    }
                    if (fileOnlySelection.isNotEmpty()) {
                        IconButton(onClick = { onCompressEntriesToZip(fileOnlySelection) }) {
                            Icon(Icons.Outlined.Archive, contentDescription = "Compress to ZIP", tint = tokens.ink)
                        }
                    }
                    IconButton(onClick = { deleteTargets = selectedEntries }) {
                        Icon(Icons.Outlined.DeleteOutline, contentDescription = "Delete selected", tint = tokens.coral)
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
        } else if (inFolder) {
            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                Row(
                    modifier = Modifier
                        .fillMaxWidth()
                        .horizontalScroll(rememberScrollState()),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Surface(
                        onClick = onCloseFolderView,
                        shape = RoundedCornerShape(8.dp),
                        color = tokens.cardSurface,
                        border = BorderStroke(1.5.dp, tokens.borderColor),
                        modifier = Modifier.heightIn(min = 48.dp)
                    ) {
                        Row(
                            verticalAlignment = Alignment.CenterVertically,
                            modifier = Modifier.padding(horizontal = 10.dp)
                        ) {
                            Icon(Icons.Outlined.PhoneAndroid, contentDescription = "Device home", tint = tokens.ink, modifier = Modifier.size(16.dp))
                            Spacer(Modifier.width(4.dp))
                            Text("Home", style = MaterialTheme.typography.labelMedium, color = tokens.ink)
                        }
                    }
                    breadcrumbs.forEachIndexed { idx, crumb ->
                        Icon(
                            Icons.AutoMirrored.Outlined.KeyboardArrowRight,
                            contentDescription = null,
                            tint = tokens.mutedText,
                            modifier = Modifier.size(18.dp)
                        )
                        val isLast = idx == breadcrumbs.lastIndex
                        Surface(
                            onClick = { onNavigateBreadcrumb(idx) },
                            shape = RoundedCornerShape(8.dp),
                            color = if (isLast) tokens.coral else tokens.cardSurface,
                            border = BorderStroke(1.5.dp, tokens.borderColor),
                            modifier = Modifier.heightIn(min = 48.dp)
                        ) {
                            Box(
                                contentAlignment = Alignment.Center,
                                modifier = Modifier.padding(horizontal = 12.dp)
                            ) {
                                Text(
                                    text = crumb.label,
                                    style = MaterialTheme.typography.labelMedium,
                                    color = if (isLast) Color.White else tokens.ink,
                                    maxLines = 1,
                                    overflow = TextOverflow.Ellipsis
                                )
                            }
                        }
                    }
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.SpaceBetween
                ) {
                    Text(
                        text = "${filteredEntries.size} item(s) • ${sortMode.label}",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis,
                        modifier = Modifier.weight(1f)
                    )
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        IconButton(onClick = { showNewFolderDialog = true }, modifier = Modifier.testTag("new_folder_button")) {
                            Icon(Icons.Outlined.CreateNewFolder, contentDescription = "New folder", tint = tokens.ink)
                        }
                        IconButton(onClick = onToggleShowHidden, modifier = Modifier.testTag("toggle_hidden_button")) {
                            Icon(
                                imageVector = if (showHiddenFiles) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                contentDescription = if (showHiddenFiles) "Hide dotfiles" else "Show hidden files",
                                tint = if (showHiddenFiles) tokens.coral else tokens.ink
                            )
                        }
                        Box {
                            IconButton(onClick = { sortMenuExpanded = true }, modifier = Modifier.testTag("sort_mode_button")) {
                                Icon(Icons.Outlined.Sort, contentDescription = "Sort files", tint = tokens.ink)
                            }
                            DropdownMenu(expanded = sortMenuExpanded, onDismissRequest = { sortMenuExpanded = false }) {
                                FileSortMode.entries.forEach { mode ->
                                    DropdownMenuItem(
                                        text = {
                                            Text(
                                                mode.label,
                                                fontWeight = if (mode == sortMode) FontWeight.Bold else FontWeight.Normal
                                            )
                                        },
                                        onClick = {
                                            onSetSortMode(mode)
                                            sortMenuExpanded = false
                                        }
                                    )
                                }
                            }
                        }
                        IconButton(onClick = { isGridMode = !isGridMode }) {
                            Icon(
                                imageVector = if (isGridMode) Icons.AutoMirrored.Outlined.ViewList else Icons.Outlined.GridView,
                                contentDescription = if (isGridMode) "Switch to list view" else "Switch to grid view",
                                tint = tokens.ink
                            )
                        }
                        IconButton(onClick = onRefreshFolder) {
                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh folder", tint = tokens.ink)
                        }
                    }
                }
            }
            Spacer(Modifier.height(6.dp))
        }

        // 4. Main Content Area
        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when {
                inFolder && isLoadingFolder -> {
                    MemphisLoadingCard("Reading folder…", "Listing directory contents")
                }
                inFolder && folderError != null -> {
                    MemphisErrorCard(
                        message = folderError,
                        retryLabel = "Retry",
                        onRetry = onRefreshFolder
                    )
                }
                inFolder && filteredEntries.isEmpty() -> {
                    MemphisEmptyState(
                        icon = Icons.Outlined.FolderOpen,
                        title = "No matching items",
                        message = if (smartCategory == SmartCategory.ALL) {
                            "This folder is empty. Create a subfolder or add files."
                        } else {
                            "No ${smartCategory.label.lowercase()} found in this folder."
                        },
                        actionLabel = if (smartCategory == SmartCategory.ALL) "New Folder" else "Show All",
                        onAction = {
                            if (smartCategory == SmartCategory.ALL) showNewFolderDialog = true
                            else onSetSmartCategory(SmartCategory.ALL)
                        }
                    )
                }
                inFolder && isGridMode -> {
                    LazyVerticalGrid(
                        columns = GridCells.Adaptive(minSize = 148.dp),
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        gridItems(filteredEntries, key = { it.uriString }) { entry ->
                            FileEntryGridCard(
                                entry = entry,
                                selected = entry.uriString in selectedUris,
                                selectionMode = isSelectionMode,
                                isFavorite = bookmarks.any { it.uriString == entry.uriString && it.favorite },
                                onClick = {
                                    when {
                                        isSelectionMode -> onToggleSelect(entry.uriString)
                                        entry.isDirectory -> onOpenSubfolder(entry)
                                        else -> onOpenEntry(entry, filteredEntries)
                                    }
                                },
                                onToggleSelect = { onToggleSelect(entry.uriString) },
                                onAction = { action ->
                                    handleEntryAction(
                                        action, entry, filteredEntries, onOpenSubfolder, onOpenEntry, onOpenUriInspect,
                                        onPlayEntry, onOpenConverterForEntry, onSendEntryToAi, onToggleFavoriteEntry,
                                        { pinUriTarget = entry.uriString },
                                        { renameTarget = entry },
                                        { moveOrCopyRequest = listOf(entry) to false },
                                        { moveOrCopyRequest = listOf(entry) to true },
                                        { deleteTargets = listOf(entry) }
                                    )
                                }
                            )
                        }
                    }
                }
                inFolder -> {
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        items(filteredEntries, key = { it.uriString }) { entry ->
                            FileEntryListRow(
                                entry = entry,
                                selected = entry.uriString in selectedUris,
                                selectionMode = isSelectionMode,
                                isFavorite = bookmarks.any { it.uriString == entry.uriString && it.favorite },
                                onClick = {
                                    when {
                                        isSelectionMode -> onToggleSelect(entry.uriString)
                                        entry.isDirectory -> onOpenSubfolder(entry)
                                        else -> onOpenEntry(entry, filteredEntries)
                                    }
                                },
                                onToggleSelect = { onToggleSelect(entry.uriString) },
                                onAction = { action ->
                                    handleEntryAction(
                                        action, entry, filteredEntries, onOpenSubfolder, onOpenEntry, onOpenUriInspect,
                                        onPlayEntry, onOpenConverterForEntry, onSendEntryToAi, onToggleFavoriteEntry,
                                        { pinUriTarget = entry.uriString },
                                        { renameTarget = entry },
                                        { moveOrCopyRequest = listOf(entry) to false },
                                        { moveOrCopyRequest = listOf(entry) to true },
                                        { deleteTargets = listOf(entry) }
                                    )
                                }
                            )
                        }
                    }
                }
                else -> {
                    // Root Overview: All Files Access banner OR Full-Device File Manager!
                    LazyColumn(
                        contentPadding = PaddingValues(bottom = 24.dp),
                        verticalArrangement = Arrangement.spacedBy(12.dp)
                    ) {
                        if (!hasAllFilesAccess) {
                            item {
                                MemphisCard(containerColor = tokens.coralSoft, showShadow = true) {
                                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MemphisIconBox(Icons.Outlined.PhoneAndroid, tokens.yellow, size = 44.dp)
                                            Spacer(Modifier.width(12.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text("Show All Files on Device", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                                Text(
                                                    "Grant All Files Access so File Studio can display Internal Storage, Downloads, Photos, Videos, Docs, APKs, and search everything.",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.ink
                                                )
                                            }
                                        }
                                        MemphisButton(
                                            text = "Allow All Files Access",
                                            icon = Icons.Outlined.FolderSpecial,
                                            containerColor = tokens.coral,
                                            onClick = onRequestAllFilesAccess,
                                            testTag = "grant_all_files_access_button"
                                        )
                                    }
                                }
                            }
                        } else {
                            // Inline full-device file search bar
                            item {
                                OutlinedTextField(
                                    value = deviceSearchQuery,
                                    onValueChange = onDeviceSearchChange,
                                    placeholder = { Text("Search all files on device…") },
                                    leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
                                    trailingIcon = {
                                        if (deviceSearchQuery.isNotEmpty()) {
                                            IconButton(onClick = { onDeviceSearchChange("") }) {
                                                Icon(Icons.Outlined.Close, contentDescription = "Clear search")
                                            }
                                        }
                                    },
                                    singleLine = true,
                                    modifier = Modifier.fillMaxWidth().testTag("device_file_search_input")
                                )
                            }

                            // Quick Device Folders horizontal strip
                            item {
                                MemphisSectionHeader(
                                    title = "Device Folders",
                                    subtitle = "Tap any folder to browse Internal Storage directly",
                                    trailing = {
                                        IconButton(onClick = onRefreshDeviceFiles) {
                                            Icon(Icons.Outlined.Refresh, contentDescription = "Refresh device files", tint = tokens.ink)
                                        }
                                    }
                                )
                            }
                            item {
                                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                                    items(quickFolders, key = { it.id }) { folder ->
                                        MemphisCard(
                                            containerColor = if (folder.id == "root") tokens.yellow else tokens.cardSurface,
                                            contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                                            onClick = { onOpenQuickFolder(folder) },
                                            modifier = Modifier.width(142.dp).testTag("quick_folder_${folder.id}")
                                        ) {
                                            Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                                                Icon(
                                                    imageVector = quickFolderIcon(folder.id),
                                                    contentDescription = null,
                                                    tint = tokens.ink,
                                                    modifier = Modifier.size(24.dp)
                                                )
                                                Text(
                                                    text = folder.label,
                                                    style = MaterialTheme.typography.titleSmall,
                                                    color = tokens.ink,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                                Text(
                                                    text = folder.subtitle,
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.mutedText,
                                                    maxLines = 1,
                                                    overflow = TextOverflow.Ellipsis
                                                )
                                            }
                                        }
                                    }
                                }
                            }
                        }

                        // Quick actions row (always keep SAF + Photo Picker working too!)
                        item {
                            Row(
                                modifier = Modifier.fillMaxWidth(),
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                MemphisCompactButton(
                                    text = "Add SAF Folder",
                                    icon = Icons.Outlined.CreateNewFolder,
                                    containerColor = tokens.teal,
                                    contentColor = tokens.ink,
                                    onClick = onAddFolderRoot,
                                    modifier = Modifier.weight(1f),
                                    testTag = "add_folder_root_button"
                                )
                                MemphisCompactButton(
                                    text = "Open File",
                                    icon = Icons.Outlined.FolderOpen,
                                    containerColor = tokens.cardSurface,
                                    onClick = onPickDocument,
                                    testTag = "quick_pick_file_button"
                                )
                                MemphisCompactButton(
                                    text = "Photos",
                                    icon = Icons.Outlined.PhotoLibrary,
                                    containerColor = tokens.cardSurface,
                                    onClick = onPickPhoto,
                                    testTag = "quick_pick_photo_button"
                                )
                            }
                        }

                        // Full-Device Files Feed (when All Files Access is granted!)
                        if (hasAllFilesAccess) {
                            item {
                                MemphisSectionHeader(
                                    title = when {
                                        deviceSearchQuery.isNotBlank() -> "Search Results"
                                        smartCategory == SmartCategory.ALL -> "All Device Files"
                                        else -> "All ${smartCategory.label}"
                                    },
                                    subtitle = if (isLoadingDeviceFiles) "Scanning device…" else "${deviceFiles.size} file(s) found",
                                    trailing = {
                                        IconButton(onClick = onToggleShowHidden) {
                                            Icon(
                                                if (showHiddenFiles) Icons.Outlined.Visibility else Icons.Outlined.VisibilityOff,
                                                contentDescription = "Toggle hidden files",
                                                tint = if (showHiddenFiles) tokens.coral else tokens.ink
                                            )
                                        }
                                    }
                                )
                            }
                            if (isLoadingDeviceFiles) {
                                item { MemphisLoadingCard("Loading device files…", "Querying MediaStore & Internal Storage") }
                            } else if (deviceFiles.isEmpty()) {
                                item {
                                    MemphisCard(containerColor = tokens.cardSurface) {
                                        Text(
                                            text = if (deviceSearchQuery.isNotBlank()) "No files match '$deviceSearchQuery'." else "No ${smartCategory.label.lowercase()} found on shared storage.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.mutedText
                                        )
                                    }
                                }
                            } else {
                                items(deviceFiles, key = { it.uriString }) { entry ->
                                    FileEntryListRow(
                                        entry = entry,
                                        selected = entry.uriString in selectedUris,
                                        selectionMode = isSelectionMode,
                                        isFavorite = bookmarks.any { it.uriString == entry.uriString && it.favorite },
                                        onClick = {
                                            when {
                                                isSelectionMode -> onToggleSelect(entry.uriString)
                                                entry.isDirectory -> onOpenSubfolder(entry)
                                                else -> onOpenEntry(entry, deviceFiles)
                                            }
                                        },
                                        onToggleSelect = { onToggleSelect(entry.uriString) },
                                        onAction = { action ->
                                            handleEntryAction(
                                                action, entry, deviceFiles, onOpenSubfolder, onOpenEntry, onOpenUriInspect,
                                                onPlayEntry, onOpenConverterForEntry, onSendEntryToAi, onToggleFavoriteEntry,
                                                { pinUriTarget = entry.uriString },
                                                { renameTarget = entry },
                                                { moveOrCopyRequest = listOf(entry) to false },
                                                { moveOrCopyRequest = listOf(entry) to true },
                                                { deleteTargets = listOf(entry) }
                                            )
                                        }
                                    )
                                }
                            }
                        }

                        // Saved SAF Folders (for SD cards / USB OTG / extra trees)
                        if (savedRoots.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(4.dp))
                                MemphisSectionHeader("Saved SAF Folders", subtitle = "SD cards, OTG & picked folder trees")
                            }
                            items(savedRoots, key = { it.treeUriString }) { root ->
                                MemphisCard(
                                    containerColor = tokens.cardSurface,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { onOpenRoot(root) },
                                    modifier = Modifier.testTag("root_folder_card")
                                ) {
                                    Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                                        MemphisIconBox(Icons.Outlined.Folder, tokens.yellow, size = 42.dp)
                                        Spacer(Modifier.width(12.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(root.displayLabel, style = MaterialTheme.typography.titleMedium, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text("SAF folder tree", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                        }
                                        IconButton(onClick = { onRemoveFolderRoot(root.treeUriString) }) {
                                            Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove saved folder", tint = tokens.mutedText)
                                        }
                                        Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.ink)
                                    }
                                }
                            }
                        }

                        if (bookmarks.any { it.favorite }) {
                            item {
                                Spacer(Modifier.height(4.dp))
                                MemphisSectionHeader("Favorites", subtitle = "Synced across devices")
                            }
                            items(bookmarks.filter { it.favorite }.take(6), key = { it.id }) { bm ->
                                MemphisCard(
                                    containerColor = tokens.coralSoft,
                                    contentPadding = PaddingValues(12.dp),
                                    onClick = { onOpenUriSmart(Uri.parse(bm.uriString), bm.displayName, bm.mimeType) }
                                ) {
                                    Row(verticalAlignment = Alignment.CenterVertically) {
                                        Icon(Icons.Outlined.Favorite, contentDescription = null, tint = tokens.coral, modifier = Modifier.size(20.dp))
                                        Spacer(Modifier.width(10.dp))
                                        Column(modifier = Modifier.weight(1f)) {
                                            Text(bm.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                            Text(bm.extension.uppercase().ifBlank { "FILE" }, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                        }
                                        IconButton(onClick = { onDeleteBookmark(bm.id) }) {
                                            Icon(Icons.Outlined.Close, contentDescription = "Remove favorite", tint = tokens.ink)
                                        }
                                    }
                                }
                            }
                        }

                        if (!hasAllFilesAccess || filteredRecents.isNotEmpty()) {
                            item {
                                Spacer(Modifier.height(4.dp))
                                MemphisSectionHeader(
                                    title = "Recent Files",
                                    subtitle = if (smartCategory == SmartCategory.ALL) "${recentFiles.size} opened locally" else "Filtered by ${smartCategory.label}"
                                )
                            }
                            if (filteredRecents.isEmpty()) {
                                item {
                                    MemphisCard(containerColor = tokens.cardSurface) {
                                        Text(
                                            text = "Files you open or inspect will show up here.",
                                            style = MaterialTheme.typography.bodyMedium,
                                            color = tokens.mutedText
                                        )
                                    }
                                }
                            } else {
                                items(filteredRecents, key = { it.uriString }) { recent ->
                                    MemphisCard(
                                        containerColor = tokens.cardSurface,
                                        contentPadding = PaddingValues(12.dp),
                                        onClick = { onOpenUriSmart(Uri.parse(recent.uriString), recent.displayName, recent.mimeType) }
                                    ) {
                                        Row(verticalAlignment = Alignment.CenterVertically) {
                                            MemphisIconBox(
                                                icon = fileIconForExt(recent.extension, recent.mimeType, false),
                                                containerColor = tokens.tealSoft,
                                                size = 40.dp,
                                                iconSize = 20.dp
                                            )
                                            Spacer(Modifier.width(10.dp))
                                            Column(modifier = Modifier.weight(1f)) {
                                                Text(recent.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                                Text(
                                                    "${recent.extension.uppercase().ifBlank { "FILE" }} • ${Formatter.formatShortFileSize(context, recent.sizeBytes)}",
                                                    style = MaterialTheme.typography.bodySmall,
                                                    color = tokens.mutedText
                                                )
                                            }
                                            IconButton(onClick = { onDeleteRecent(recent.uriString) }) {
                                                Icon(Icons.Outlined.DeleteOutline, contentDescription = "Remove recent", tint = tokens.mutedText)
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
    }

    // --- Dialogs ---
    if (showNewFolderDialog) {
        TextInputDialog(
            title = "New Folder",
            label = "Folder name",
            initialValue = "",
            confirmLabel = "Create",
            onDismiss = { showNewFolderDialog = false },
            onConfirm = {
                onCreateFolder(it)
                showNewFolderDialog = false
            }
        )
    }

    renameTarget?.let { target ->
        TextInputDialog(
            title = "Rename",
            label = "New name",
            initialValue = target.name,
            confirmLabel = "Rename",
            onDismiss = { renameTarget = null },
            onConfirm = {
                onRenameEntry(target, it)
                renameTarget = null
            }
        )
    }

    if (deleteTargets.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = { deleteTargets = emptyList() },
            title = { Text("Delete ${deleteTargets.size} item(s)?") },
            text = {
                Text(
                    if (deleteTargets.size == 1) "Delete '${deleteTargets.first().name}' permanently?"
                    else "Delete ${deleteTargets.size} selected items permanently?"
                )
            },
            confirmButton = {
                TextButton(onClick = {
                    val list = deleteTargets
                    deleteTargets = emptyList()
                    onDeleteEntries(list)
                }) { Text("Delete", color = tokens.coral) }
            },
            dismissButton = {
                TextButton(onClick = { deleteTargets = emptyList() }) { Text("Cancel") }
            }
        )
    }

    moveOrCopyRequest?.let { (entries, isMove) ->
        val hasLocal = entries.any { it.isLocalFile }
        AlertDialog(
            onDismissRequest = { moveOrCopyRequest = null },
            title = { Text(if (isMove) "Move ${entries.size} item(s) to…" else "Copy ${entries.size} item(s) to…") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (hasLocal && quickFolders.isNotEmpty()) {
                        Text("Device Folders", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                        quickFolders.take(6).forEach { folder ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(10.dp),
                                onClick = {
                                    onCopyOrMoveToLocalPath(entries, folder.path, folder.label, isMove)
                                    moveOrCopyRequest = null
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(quickFolderIcon(folder.id), contentDescription = null, tint = tokens.ink)
                                    Spacer(Modifier.width(10.dp))
                                    Text(folder.label, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                }
                            }
                        }
                    }
                    if (!hasLocal && savedRoots.isNotEmpty()) {
                        Text("Saved SAF Folders", style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                        savedRoots.forEach { root ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(10.dp),
                                onClick = {
                                    onCopyOrMoveEntries(entries, root, isMove)
                                    moveOrCopyRequest = null
                                }
                            ) {
                                Row(verticalAlignment = Alignment.CenterVertically) {
                                    Icon(Icons.Outlined.Folder, contentDescription = null, tint = tokens.ink)
                                    Spacer(Modifier.width(10.dp))
                                    Text(root.displayLabel, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                }
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { moveOrCopyRequest = null }) { Text("Cancel") }
            }
        )
    }

    pinUriTarget?.let { uriStr ->
        AlertDialog(
            onDismissRequest = { pinUriTarget = null },
            title = { Text("Pin to Workspace") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    if (workspaces.isEmpty()) {
                        Text("Create a workspace under Tools → Workspaces first.")
                    } else {
                        workspaces.forEach { ws ->
                            MemphisCard(
                                containerColor = tokens.cardSurface,
                                contentPadding = PaddingValues(12.dp),
                                onClick = {
                                    onPinUriToWorkspace(ws, uriStr)
                                    pinUriTarget = null
                                }
                            ) {
                                Text(ws.name, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            }
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = { pinUriTarget = null }) { Text("Close") }
            }
        )
    }
}

private enum class EntryMenuAction {
    OPEN, PLAY, INSPECT, CONVERT, AI, FAVORITE, PIN, RENAME, COPY, MOVE, DELETE
}

private fun handleEntryAction(
    action: EntryMenuAction,
    entry: FileEntryItem,
    visibleEntries: List<FileEntryItem>,
    onOpenSubfolder: (FileEntryItem) -> Unit,
    onOpenEntry: (FileEntryItem, List<FileEntryItem>) -> Unit,
    onOpenUriInspect: (Uri) -> Unit,
    onPlayEntry: (FileEntryItem, List<FileEntryItem>) -> Unit,
    onOpenConverterForEntry: (Uri) -> Unit,
    onSendEntryToAi: (Uri) -> Unit,
    onToggleFavoriteEntry: (FileEntryItem) -> Unit,
    onPinRequest: () -> Unit,
    onRenameRequest: () -> Unit,
    onCopyRequest: () -> Unit,
    onMoveRequest: () -> Unit,
    onDeleteRequest: () -> Unit
) {
    val uri = Uri.parse(entry.uriString)
    when (action) {
        EntryMenuAction.OPEN -> if (entry.isDirectory) onOpenSubfolder(entry) else onOpenEntry(entry, visibleEntries)
        EntryMenuAction.PLAY -> onPlayEntry(entry, visibleEntries)
        EntryMenuAction.INSPECT -> onOpenUriInspect(uri)
        EntryMenuAction.CONVERT -> onOpenConverterForEntry(uri)
        EntryMenuAction.AI -> onSendEntryToAi(uri)
        EntryMenuAction.FAVORITE -> onToggleFavoriteEntry(entry)
        EntryMenuAction.PIN -> onPinRequest()
        EntryMenuAction.RENAME -> onRenameRequest()
        EntryMenuAction.COPY -> onCopyRequest()
        EntryMenuAction.MOVE -> onMoveRequest()
        EntryMenuAction.DELETE -> onDeleteRequest()
    }
}

@Composable
private fun FileEntryListRow(
    entry: FileEntryItem,
    selected: Boolean,
    selectionMode: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onAction: (EntryMenuAction) -> Unit
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    MemphisCard(
        containerColor = if (selected) tokens.tealSoft else tokens.cardSurface,
        contentPadding = PaddingValues(start = 4.dp, end = 4.dp, top = 6.dp, bottom = 6.dp),
        onClick = onClick
    ) {
        Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onToggleSelect) {
                Icon(
                    imageVector = if (selected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                    contentDescription = if (selected) "Deselect ${entry.name}" else "Select ${entry.name}",
                    tint = if (selected) tokens.coral else tokens.mutedText
                )
            }
            MemphisIconBox(
                icon = fileIconForExt(entry.extension, entry.mimeType, entry.isDirectory),
                containerColor = if (entry.isDirectory) tokens.yellow else if (isMediaEntry(entry)) tokens.coralSoft else tokens.tealSoft,
                size = 40.dp,
                iconSize = 20.dp
            )
            Spacer(Modifier.width(10.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = entry.name,
                    style = MaterialTheme.typography.titleSmall,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                val meta = if (entry.isDirectory) {
                    "Folder • ${formatDate(entry.lastModifiedMillis)}"
                } else {
                    "${entry.extension.uppercase().ifBlank { "FILE" }} • ${Formatter.formatShortFileSize(context, entry.sizeBytes)} • ${formatDate(entry.lastModifiedMillis)}"
                }
                Text(meta, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText, maxLines = 1, overflow = TextOverflow.Ellipsis)
            }
            if (isFavorite) {
                Icon(Icons.Outlined.Favorite, contentDescription = "Favorite", tint = tokens.coral, modifier = Modifier.size(16.dp).padding(end = 2.dp))
            }
            if (!selectionMode) {
                Box {
                    IconButton(onClick = { menuExpanded = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "File options for ${entry.name}", tint = tokens.ink)
                    }
                    EntryDropdownMenu(
                        expanded = menuExpanded,
                        entry = entry,
                        isFavorite = isFavorite,
                        onDismiss = { menuExpanded = false },
                        onAction = {
                            menuExpanded = false
                            onAction(it)
                        }
                    )
                }
            }
        }
    }
}

@Composable
private fun FileEntryGridCard(
    entry: FileEntryItem,
    selected: Boolean,
    selectionMode: Boolean,
    isFavorite: Boolean,
    onClick: () -> Unit,
    onToggleSelect: () -> Unit,
    onAction: (EntryMenuAction) -> Unit
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    var menuExpanded by remember { mutableStateOf(false) }

    MemphisCard(
        containerColor = if (selected) tokens.tealSoft else tokens.cardSurface,
        contentPadding = PaddingValues(10.dp),
        onClick = onClick
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                MemphisIconBox(
                    icon = fileIconForExt(entry.extension, entry.mimeType, entry.isDirectory),
                    containerColor = if (entry.isDirectory) tokens.yellow else if (isMediaEntry(entry)) tokens.coralSoft else tokens.tealSoft,
                    size = 38.dp,
                    iconSize = 20.dp
                )
                if (selectionMode) {
                    IconButton(onClick = onToggleSelect) {
                        Icon(
                            if (selected) Icons.Outlined.CheckBox else Icons.Outlined.CheckBoxOutlineBlank,
                            contentDescription = "Select ${entry.name}",
                            tint = if (selected) tokens.coral else tokens.mutedText
                        )
                    }
                } else {
                    Box {
                        IconButton(onClick = { menuExpanded = true }) {
                            Icon(Icons.Outlined.MoreVert, contentDescription = "Options for ${entry.name}", tint = tokens.ink)
                        }
                        EntryDropdownMenu(
                            expanded = menuExpanded,
                            entry = entry,
                            isFavorite = isFavorite,
                            onDismiss = { menuExpanded = false },
                            onAction = {
                                menuExpanded = false
                                onAction(it)
                            }
                        )
                    }
                }
            }
            Spacer(Modifier.height(8.dp))
            Text(
                text = entry.name,
                style = MaterialTheme.typography.titleSmall,
                color = tokens.ink,
                maxLines = 2,
                overflow = TextOverflow.Ellipsis
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Text(
                    text = if (entry.isDirectory) "Folder" else Formatter.formatShortFileSize(context, entry.sizeBytes),
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.mutedText
                )
                if (!entry.isDirectory && entry.extension.isNotBlank()) {
                    MemphisBadge(entry.extension.uppercase().take(5), tokens.yellowSoft, monospace = true)
                }
            }
        }
    }
}

@Composable
private fun EntryDropdownMenu(
    expanded: Boolean,
    entry: FileEntryItem,
    isFavorite: Boolean,
    onDismiss: () -> Unit,
    onAction: (EntryMenuAction) -> Unit
) {
    DropdownMenu(expanded = expanded, onDismissRequest = onDismiss) {
        DropdownMenuItem(
            text = { Text(if (entry.isDirectory) "Open Folder" else "Open / View") },
            leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) },
            onClick = { onAction(EntryMenuAction.OPEN) }
        )
        if (!entry.isDirectory && isMediaEntry(entry)) {
            DropdownMenuItem(
                text = { Text("Play in Media Player") },
                leadingIcon = { Icon(Icons.Outlined.PlayCircleOutline, null) },
                onClick = { onAction(EntryMenuAction.PLAY) }
            )
        }
        if (!entry.isDirectory) {
            DropdownMenuItem(
                text = { Text("Inspect (Hex / Hash)") },
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                onClick = { onAction(EntryMenuAction.INSPECT) }
            )
            DropdownMenuItem(
                text = { Text("Convert Format") },
                leadingIcon = { Icon(Icons.Outlined.Transform, null) },
                onClick = { onAction(EntryMenuAction.CONVERT) }
            )
            DropdownMenuItem(
                text = { Text("Ask AI Studio") },
                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                onClick = { onAction(EntryMenuAction.AI) }
            )
        }
        HorizontalDivider()
        DropdownMenuItem(
            text = { Text(if (isFavorite) "Remove Favorite" else "Add Favorite") },
            leadingIcon = { Icon(if (isFavorite) Icons.Outlined.Favorite else Icons.Outlined.FavoriteBorder, null) },
            onClick = { onAction(EntryMenuAction.FAVORITE) }
        )
        DropdownMenuItem(
            text = { Text("Pin to Workspace") },
            leadingIcon = { Icon(Icons.Outlined.PushPin, null) },
            onClick = { onAction(EntryMenuAction.PIN) }
        )
        if (entry.canRename) {
            DropdownMenuItem(
                text = { Text("Rename") },
                leadingIcon = { Icon(Icons.Outlined.DriveFileRenameOutline, null) },
                onClick = { onAction(EntryMenuAction.RENAME) }
            )
        }
        if (!entry.isDirectory || entry.isLocalFile) {
            DropdownMenuItem(
                text = { Text("Copy to Folder") },
                leadingIcon = { Icon(Icons.Outlined.ContentCopy, null) },
                onClick = { onAction(EntryMenuAction.COPY) }
            )
            DropdownMenuItem(
                text = { Text("Move to Folder") },
                leadingIcon = { Icon(Icons.Outlined.DriveFileMove, null) },
                onClick = { onAction(EntryMenuAction.MOVE) }
            )
        }
        if (entry.canDelete) {
            DropdownMenuItem(
                text = { Text("Delete") },
                leadingIcon = { Icon(Icons.Outlined.DeleteOutline, null) },
                onClick = { onAction(EntryMenuAction.DELETE) }
            )
        }
    }
}

@Composable
private fun TextInputDialog(
    title: String,
    label: String,
    initialValue: String,
    confirmLabel: String,
    onDismiss: () -> Unit,
    onConfirm: (String) -> Unit
) {
    var value by remember { mutableStateOf(initialValue) }
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(title) },
        text = {
            OutlinedTextField(
                value = value,
                onValueChange = { value = it },
                label = { Text(label) },
                singleLine = true,
                modifier = Modifier.fillMaxWidth()
            )
        },
        confirmButton = {
            TextButton(
                enabled = value.trim().isNotEmpty(),
                onClick = { onConfirm(value.trim()) }
            ) { Text(confirmLabel) }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Cancel") }
        }
    )
}

private fun isMediaEntry(entry: FileEntryItem): Boolean =
    !entry.isDirectory && (entry.mimeType.startsWith("audio/") || entry.mimeType.startsWith("video/") || entry.extension in MEDIA_EXTENSIONS)

private fun quickFolderIcon(id: String): ImageVector = when (id) {
    "root" -> Icons.Outlined.PhoneAndroid
    "downloads" -> Icons.Outlined.Download
    "dcim" -> Icons.Outlined.PhotoCamera
    "pictures" -> Icons.Outlined.PhotoLibrary
    "documents" -> Icons.Outlined.Description
    "music" -> Icons.Outlined.MusicNote
    "movies" -> Icons.Outlined.Movie
    else -> Icons.Outlined.Folder
}

private fun categoryIcon(cat: SmartCategory): ImageVector = when (cat) {
    SmartCategory.ALL -> Icons.Outlined.FolderOpen
    SmartCategory.FOLDERS -> Icons.Outlined.Folder
    SmartCategory.IMAGES -> Icons.Outlined.Image
    SmartCategory.VIDEO -> Icons.Outlined.VideoFile
    SmartCategory.AUDIO -> Icons.Outlined.AudioFile
    SmartCategory.DOCS -> Icons.Outlined.Description
    SmartCategory.ARCHIVES -> Icons.Outlined.Archive
    SmartCategory.CODE -> Icons.Outlined.Code
    SmartCategory.APKS -> Icons.Outlined.Android
}

private fun fileIconForExt(ext: String, mime: String, isDir: Boolean): ImageVector {
    if (isDir) return Icons.Outlined.Folder
    val e = ext.lowercase()
    return when {
        mime.startsWith("image/") || e in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "heic") -> Icons.Outlined.Image
        mime.startsWith("video/") || e in setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v") -> Icons.Outlined.VideoFile
        mime.startsWith("audio/") || e in setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus") -> Icons.Outlined.AudioFile
        e in setOf("zip", "gz", "tar", "7z", "rar") -> Icons.Outlined.Archive
        e in setOf("apk", "aab", "jar") -> Icons.Outlined.Android
        e in setOf("kt", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "html", "css", "sql") -> Icons.Outlined.Code
        e in setOf("pdf", "txt", "md", "csv", "docx", "xlsx", "pptx") -> Icons.Outlined.Description
        else -> Icons.Outlined.InsertDriveFile
    }
}

private fun matchesRecentCategory(rec: RecentFileEntity, cat: SmartCategory): Boolean {
    val ext = rec.extension.lowercase()
    return when (cat) {
        SmartCategory.ALL -> true
        SmartCategory.FOLDERS -> false
        SmartCategory.IMAGES -> rec.mimeType.startsWith("image/") || ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "svg", "heic")
        SmartCategory.VIDEO -> rec.mimeType.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v")
        SmartCategory.AUDIO -> rec.mimeType.startsWith("audio/") || ext in setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus")
        SmartCategory.DOCS -> ext in setOf("pdf", "txt", "md", "docx", "doc", "xlsx", "xls", "pptx", "ppt", "csv", "tsv", "epub", "rtf")
        SmartCategory.ARCHIVES -> ext in setOf("zip", "gz", "tar", "7z", "rar", "bz2", "xz")
        SmartCategory.CODE -> ext in setOf("kt", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "toml", "html", "css", "sql", "sh", "c", "cpp", "rs", "go")
        SmartCategory.APKS -> ext in setOf("apk", "aab", "apkm", "jar")
    }
}

private fun formatDate(millis: Long): String {
    if (millis <= 0L) return "—"
    return runCatching {
        SimpleDateFormat("MMM d", Locale.getDefault()).format(Date(millis))
    }.getOrDefault("—")
}

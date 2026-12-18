package com.example.ui.viewmodel

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.lifecycle.ViewModel
import androidx.lifecycle.ViewModelProvider
import androidx.lifecycle.viewModelScope
import androidx.lifecycle.viewmodel.initializer
import androidx.lifecycle.viewmodel.viewModelFactory
import com.example.data.local.LocalRecentDatabase
import com.example.data.local.RecentFileEntity
import com.example.data.local.SavedFolderRootEntity
import com.example.data.model.ActiveJob
import com.example.data.model.AiSession
import com.example.data.model.ConversionPreset
import com.example.data.model.FileBookmark
import com.example.data.model.InspectedFile
import com.example.data.model.JobStatus
import com.example.data.model.UserPreferences
import com.example.data.model.Workspace
import com.example.data.repository.StudioRepository
import com.example.engine.DeviceFileEngine
import com.example.engine.DeviceQuickFolder
import com.example.engine.FileConverterEngine
import com.example.engine.FileEntryItem
import com.example.engine.FileIntelligenceEngine
import com.example.engine.FileSortMode
import com.example.engine.FolderCrumb
import com.example.engine.LOCAL_TREE_MARKER
import com.example.engine.SafFileManagerEngine
import com.example.engine.SmartCategory
import com.example.engine.StorageScanResult
import com.example.engine.StorageStats
import com.example.engine.isLocalFile
import com.example.media.MediaPlaybackController
import com.example.media.MediaTrack
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.SharingStarted
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.catch
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.flow.stateIn
import kotlinx.coroutines.launch
import java.io.File
import java.util.UUID

sealed interface CloudState<out T> {
    data object Loading : CloudState<Nothing>
    data class Success<T>(val data: T) : CloudState<T>
    data class Error(val message: String) : CloudState<Nothing>
}

sealed interface FileInspectState {
    data object Idle : FileInspectState
    data class Loading(val fileName: String) : FileInspectState
    data class Loaded(val file: InspectedFile) : FileInspectState
    data class Error(val message: String) : FileInspectState
}

sealed interface StorageScanUiState {
    data object Idle : StorageScanUiState
    data class Scanning(val scannedCount: Int, val currentLabel: String) : StorageScanUiState
    data class Done(val result: StorageScanResult) : StorageScanUiState
    data class Error(val message: String) : StorageScanUiState
}

class MainViewModel(
    private val appContext: Context,
    private val currentUserId: String,
    private val repository: StudioRepository,
    private val recentDb: LocalRecentDatabase
) : ViewModel() {

    private fun <T> unwrapFirestoreFlow(
        source: kotlinx.coroutines.flow.Flow<T>,
        fallbackMessage: String
    ): StateFlow<CloudState<T>> = source
        .map<T, CloudState<T>> { CloudState.Success(it) }
        .catch { error ->
            val fsError = generateSequence(error) { it.cause }
                .filterIsInstance<FirebaseFirestoreException>()
                .firstOrNull()
            if (fsError == null && error is CancellationException) throw error
            val root = fsError ?: error
            emit(CloudState.Error(root.message ?: fallbackMessage))
        }
        .stateIn(
            scope = viewModelScope,
            started = SharingStarted.WhileSubscribed(5000L),
            initialValue = CloudState.Loading
        )

    val workspacesState: StateFlow<CloudState<List<Workspace>>> =
        unwrapFirestoreFlow(repository.observeWorkspaces(), "Unable to load workspaces.")

    val bookmarksState: StateFlow<CloudState<List<FileBookmark>>> =
        unwrapFirestoreFlow(repository.observeBookmarks(), "Unable to load bookmarks.")

    val aiSessionsState: StateFlow<CloudState<List<AiSession>>> =
        unwrapFirestoreFlow(repository.observeAiSessions(), "Unable to load AI history.")

    val presetsState: StateFlow<CloudState<List<ConversionPreset>>> =
        unwrapFirestoreFlow(repository.observePresets(), "Unable to load conversion presets.")

    val preferencesState: StateFlow<CloudState<UserPreferences?>> =
        unwrapFirestoreFlow(repository.observePreferences(), "Unable to load preferences.")

    val recentFiles: StateFlow<List<RecentFileEntity>> =
        recentDb.recentFileDao().observeRecent()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    val savedRoots: StateFlow<List<SavedFolderRootEntity>> =
        recentDb.savedFolderRootDao().observeRoots()
            .stateIn(viewModelScope, SharingStarted.WhileSubscribed(5000L), emptyList())

    // --- All Files Access & Full Device File Manager state ---
    private val _hasAllFilesAccess = MutableStateFlow(DeviceFileEngine.hasAllFilesAccess(appContext))
    val hasAllFilesAccess: StateFlow<Boolean> = _hasAllFilesAccess.asStateFlow()

    private val _quickFolders = MutableStateFlow<List<DeviceQuickFolder>>(
        if (DeviceFileEngine.hasAllFilesAccess(appContext)) DeviceFileEngine.getQuickFolders() else emptyList()
    )
    val quickFolders: StateFlow<List<DeviceQuickFolder>> = _quickFolders.asStateFlow()

    private val _deviceSearchQuery = MutableStateFlow("")
    val deviceSearchQuery: StateFlow<String> = _deviceSearchQuery.asStateFlow()

    private val _deviceFiles = MutableStateFlow<List<FileEntryItem>>(emptyList())
    val deviceFiles: StateFlow<List<FileEntryItem>> = _deviceFiles.asStateFlow()

    private val _isLoadingDeviceFiles = MutableStateFlow(false)
    val isLoadingDeviceFiles: StateFlow<Boolean> = _isLoadingDeviceFiles.asStateFlow()

    private val _showHiddenFiles = MutableStateFlow(false)
    val showHiddenFiles: StateFlow<Boolean> = _showHiddenFiles.asStateFlow()

    private var deviceQueryJob: Job? = null

    // --- File Manager browser state ---
    private val _breadcrumbs = MutableStateFlow<List<FolderCrumb>>(emptyList())
    val breadcrumbs: StateFlow<List<FolderCrumb>> = _breadcrumbs.asStateFlow()

    private val _folderEntries = MutableStateFlow<List<FileEntryItem>>(emptyList())
    val folderEntries: StateFlow<List<FileEntryItem>> = _folderEntries.asStateFlow()

    private val _isLoadingFolder = MutableStateFlow(false)
    val isLoadingFolder: StateFlow<Boolean> = _isLoadingFolder.asStateFlow()

    private val _folderError = MutableStateFlow<String?>(null)
    val folderError: StateFlow<String?> = _folderError.asStateFlow()

    private val _sortMode = MutableStateFlow(FileSortMode.NAME_ASC)
    val sortMode: StateFlow<FileSortMode> = _sortMode.asStateFlow()

    private val _smartCategory = MutableStateFlow(SmartCategory.ALL)
    val smartCategory: StateFlow<SmartCategory> = _smartCategory.asStateFlow()

    private val _selectedUris = MutableStateFlow<Set<String>>(emptySet())
    val selectedUris: StateFlow<Set<String>> = _selectedUris.asStateFlow()

    private val _storageStats = MutableStateFlow(SafFileManagerEngine.readDeviceStorageStats())
    val storageStats: StateFlow<StorageStats> = _storageStats.asStateFlow()

    private val _scanState = MutableStateFlow<StorageScanUiState>(StorageScanUiState.Idle)
    val scanState: StateFlow<StorageScanUiState> = _scanState.asStateFlow()

    private var scanJob: Job? = null

    init {
        if (_hasAllFilesAccess.value) {
            refreshDeviceFiles()
        }
    }

    private val _inspectState = MutableStateFlow<FileInspectState>(FileInspectState.Idle)
    val inspectState: StateFlow<FileInspectState> = _inspectState.asStateFlow()

    private val _activeJobs = MutableStateFlow<List<ActiveJob>>(emptyList())
    val activeJobs: StateFlow<List<ActiveJob>> = _activeJobs.asStateFlow()

    private val _selectedDepartmentId = MutableStateFlow<String?>(null)
    val selectedDepartmentId: StateFlow<String?> = _selectedDepartmentId.asStateFlow()

    private val _statusBanner = MutableStateFlow<String?>(null)
    val statusBanner: StateFlow<String?> = _statusBanner.asStateFlow()

    private val _editorHasUnsavedChanges = MutableStateFlow(false)
    val editorHasUnsavedChanges: StateFlow<Boolean> = _editorHasUnsavedChanges.asStateFlow()

    private val _activeMediaUri = MutableStateFlow<Uri?>(null)
    val activeMediaUri: StateFlow<Uri?> = _activeMediaUri.asStateFlow()

    private val _activeMediaTitle = MutableStateFlow<String?>(null)
    val activeMediaTitle: StateFlow<String?> = _activeMediaTitle.asStateFlow()

    private val _pendingAiContext = MutableStateFlow<Pair<String, String>?>(null)
    val pendingAiContext: StateFlow<Pair<String, String>?> = _pendingAiContext.asStateFlow()

    fun selectDepartment(id: String?) {
        _selectedDepartmentId.value = id
    }

    fun setEditorDirty(dirty: Boolean) {
        _editorHasUnsavedChanges.value = dirty
    }

    fun setActiveMedia(uri: Uri, title: String, mimeType: String? = null) {
        _activeMediaUri.value = uri
        _activeMediaTitle.value = title
        MediaPlaybackController.playSingle(appContext, uri, title, mimeType)
    }

    fun playMediaFromFolder(entry: FileEntryItem, visibleEntries: List<FileEntryItem>) {
        val mediaItems = visibleEntries.filter {
            !it.isDirectory && (
                it.mimeType.startsWith("audio/") ||
                    it.mimeType.startsWith("video/") ||
                    it.extension in setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus", "mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v")
                )
        }
        val tracks = (if (mediaItems.any { it.uriString == entry.uriString }) mediaItems else listOf(entry)).map { item ->
            val inferredMime = item.mimeType.takeIf { it.startsWith("audio/") || it.startsWith("video/") }
                ?: MediaPlaybackController.inferMimeFromName(item.name)
            MediaTrack(
                uriString = item.uriString,
                title = item.name,
                mimeType = inferredMime,
                isVideo = inferredMime.startsWith("video/"),
                folderLabel = _breadcrumbs.value.lastOrNull()?.label ?: "Folder"
            )
        }
        val startIndex = tracks.indexOfFirst { it.uriString == entry.uriString }.coerceAtLeast(0)
        _activeMediaUri.value = Uri.parse(entry.uriString)
        _activeMediaTitle.value = entry.name
        MediaPlaybackController.playQueue(appContext, tracks, startIndex)
    }

    fun refreshStorageStats() {
        _storageStats.value = SafFileManagerEngine.readDeviceStorageStats()
    }

    fun refreshAllFilesAccess() {
        val granted = DeviceFileEngine.hasAllFilesAccess(appContext)
        val changed = granted != _hasAllFilesAccess.value
        _hasAllFilesAccess.value = granted
        if (granted) {
            _quickFolders.value = DeviceFileEngine.getQuickFolders()
            if (changed || _deviceFiles.value.isEmpty()) {
                refreshDeviceFiles()
            }
            if (changed) {
                _statusBanner.value = "All files access granted! Showing device files."
            }
        } else {
            _quickFolders.value = emptyList()
            _deviceFiles.value = emptyList()
        }
        refreshStorageStats()
    }

    fun setDeviceSearchQuery(query: String) {
        _deviceSearchQuery.value = query
        if (_hasAllFilesAccess.value) {
            refreshDeviceFiles()
        }
    }

    fun toggleShowHiddenFiles() {
        _showHiddenFiles.value = !_showHiddenFiles.value
        if (_breadcrumbs.value.isNotEmpty()) {
            refreshCurrentFolder()
        } else if (_hasAllFilesAccess.value) {
            refreshDeviceFiles()
        }
    }

    fun refreshDeviceFiles() {
        if (!_hasAllFilesAccess.value) return
        deviceQueryJob?.cancel()
        deviceQueryJob = viewModelScope.launch {
            _isLoadingDeviceFiles.value = true
            DeviceFileEngine.queryAllDeviceFiles(
                context = appContext,
                category = _smartCategory.value,
                searchQuery = _deviceSearchQuery.value,
                showHidden = _showHiddenFiles.value
            ).onSuccess { list ->
                _deviceFiles.value = SafFileManagerEngine.sortEntries(list, _sortMode.value)
                _isLoadingDeviceFiles.value = false
            }.onFailure {
                _isLoadingDeviceFiles.value = false
            }
        }
    }

    fun openQuickFolder(folder: DeviceQuickFolder) {
        if (!_hasAllFilesAccess.value) return
        val localMarkerUri = Uri.parse(LOCAL_TREE_MARKER)
        val rootFile = DeviceFileEngine.getPrimaryStorageRoot()
        val targetFile = File(folder.path)
        val crumbs = if (targetFile.absolutePath == rootFile.absolutePath) {
            listOf(FolderCrumb("Internal Storage", localMarkerUri, rootFile.absolutePath))
        } else {
            listOf(
                FolderCrumb("Internal Storage", localMarkerUri, rootFile.absolutePath),
                FolderCrumb(folder.label, localMarkerUri, targetFile.absolutePath)
            )
        }
        _breadcrumbs.value = crumbs
        _selectedUris.value = emptySet()
        loadFolderChildren(localMarkerUri, targetFile.absolutePath)
    }

    fun openLocalPath(path: String) {
        if (!_hasAllFilesAccess.value) return
        val file = File(path)
        val dir = if (file.isDirectory) file else file.parentFile ?: return
        val localMarkerUri = Uri.parse(LOCAL_TREE_MARKER)
        val rootFile = DeviceFileEngine.getPrimaryStorageRoot()
        val crumbs = mutableListOf(FolderCrumb("Internal Storage", localMarkerUri, rootFile.absolutePath))
        if (dir.absolutePath.startsWith(rootFile.absolutePath) && dir.absolutePath != rootFile.absolutePath) {
            val rel = dir.absolutePath.removePrefix(rootFile.absolutePath).trimStart('/')
            var running = rootFile
            rel.split('/').filter { it.isNotEmpty() }.forEach { part ->
                running = File(running, part)
                crumbs.add(FolderCrumb(part, localMarkerUri, running.absolutePath))
            }
        } else if (dir.absolutePath != rootFile.absolutePath) {
            crumbs.add(FolderCrumb(dir.name.ifBlank { dir.absolutePath }, localMarkerUri, dir.absolutePath))
        }
        _breadcrumbs.value = crumbs
        _selectedUris.value = emptySet()
        loadFolderChildren(localMarkerUri, dir.absolutePath)
    }

    fun addFolderRoot(treeUri: Uri) {
        try {
            appContext.contentResolver.takePersistableUriPermission(
                treeUri,
                Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_GRANT_WRITE_URI_PERMISSION
            )
        } catch (_: SecurityException) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    treeUri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider may limit persistence
            }
        }
        viewModelScope.launch {
            val now = System.currentTimeMillis()
            val label = SafFileManagerEngine.deriveRootLabel(appContext, treeUri)
            val entity = SavedFolderRootEntity(
                treeUriString = treeUri.toString(),
                displayLabel = label,
                addedAt = now,
                lastOpenedAt = now
            )
            recentDb.savedFolderRootDao().upsert(entity)
            openRoot(entity)
            refreshStorageStats()
            _statusBanner.value = "Added folder '$label'."
        }
    }

    fun removeFolderRoot(treeUriString: String) {
        viewModelScope.launch {
            recentDb.savedFolderRootDao().delete(treeUriString)
            if (_breadcrumbs.value.firstOrNull()?.treeUri?.toString() == treeUriString) {
                closeFolderView()
            }
            _statusBanner.value = "Removed saved folder."
        }
    }

    fun openRoot(root: SavedFolderRootEntity) {
        val treeUri = Uri.parse(root.treeUriString)
        val rootDocId = runCatching { SafFileManagerEngine.getRootDocumentId(treeUri) }.getOrNull()
        if (rootDocId == null) {
            _folderError.value = "Folder permission is no longer valid. Remove and re-add this folder."
            return
        }
        viewModelScope.launch {
            recentDb.savedFolderRootDao().touch(root.treeUriString, System.currentTimeMillis())
        }
        _breadcrumbs.value = listOf(FolderCrumb(root.displayLabel, treeUri, rootDocId))
        _selectedUris.value = emptySet()
        loadFolderChildren(treeUri, rootDocId)
    }

    fun openSubfolder(entry: FileEntryItem) {
        if (!entry.isDirectory) return
        val treeUri = Uri.parse(entry.treeUriString)
        _breadcrumbs.value = _breadcrumbs.value + FolderCrumb(entry.name, treeUri, entry.documentId)
        _selectedUris.value = emptySet()
        loadFolderChildren(treeUri, entry.documentId)
    }

    fun navigateToBreadcrumb(index: Int) {
        val current = _breadcrumbs.value
        if (index !in current.indices) return
        val trimmed = current.take(index + 1)
        _breadcrumbs.value = trimmed
        _selectedUris.value = emptySet()
        val target = trimmed.last()
        loadFolderChildren(target.treeUri, target.documentId)
    }

    fun navigateUpFolder(): Boolean {
        val current = _breadcrumbs.value
        if (current.isEmpty()) return false
        if (current.size == 1) {
            closeFolderView()
            return true
        }
        navigateToBreadcrumb(current.lastIndex - 1)
        return true
    }

    fun closeFolderView() {
        _breadcrumbs.value = emptyList()
        _folderEntries.value = emptyList()
        _folderError.value = null
        _selectedUris.value = emptySet()
    }

    fun refreshCurrentFolder() {
        val target = _breadcrumbs.value.lastOrNull() ?: return
        loadFolderChildren(target.treeUri, target.documentId)
        refreshStorageStats()
    }

    private fun loadFolderChildren(treeUri: Uri, parentDocId: String) {
        viewModelScope.launch {
            _isLoadingFolder.value = true
            _folderError.value = null
            val result = if (treeUri.toString() == LOCAL_TREE_MARKER) {
                DeviceFileEngine.listDirectory(parentDocId, showHidden = _showHiddenFiles.value)
            } else {
                SafFileManagerEngine.listChildren(appContext, treeUri, parentDocId)
            }
            result
                .onSuccess { entries ->
                    _folderEntries.value = SafFileManagerEngine.sortEntries(entries, _sortMode.value)
                    _isLoadingFolder.value = false
                }
                .onFailure { err ->
                    _folderEntries.value = emptyList()
                    _folderError.value = err.localizedMessage ?: "Unable to read folder contents."
                    _isLoadingFolder.value = false
                }
        }
    }

    fun setSortMode(mode: FileSortMode) {
        _sortMode.value = mode
        _folderEntries.value = SafFileManagerEngine.sortEntries(_folderEntries.value, mode)
        _deviceFiles.value = SafFileManagerEngine.sortEntries(_deviceFiles.value, mode)
    }

    fun setSmartCategory(category: SmartCategory) {
        _smartCategory.value = category
        if (_hasAllFilesAccess.value && _breadcrumbs.value.isEmpty()) {
            refreshDeviceFiles()
        }
    }

    fun toggleSelection(uriString: String) {
        val current = _selectedUris.value
        _selectedUris.value = if (uriString in current) current - uriString else current + uriString
    }

    fun selectAllVisible(entries: List<FileEntryItem>) {
        _selectedUris.value = entries.map { it.uriString }.toSet()
    }

    fun clearSelection() {
        _selectedUris.value = emptySet()
    }

    fun createNewFolder(name: String) {
        val crumb = _breadcrumbs.value.lastOrNull() ?: return
        viewModelScope.launch {
            val result = if (crumb.treeUri.toString() == LOCAL_TREE_MARKER) {
                DeviceFileEngine.createFolder(crumb.documentId, name).map { Uri.fromFile(it) }
            } else {
                SafFileManagerEngine.createFolder(appContext, crumb.treeUri, crumb.documentId, name)
            }
            result
                .onSuccess {
                    _statusBanner.value = "Created folder '$name'."
                    refreshCurrentFolder()
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Could not create folder."
                }
        }
    }

    fun renameEntry(entry: FileEntryItem, newName: String) {
        viewModelScope.launch {
            val result = if (entry.isLocalFile) {
                DeviceFileEngine.renameEntry(entry, newName).map { Uri.fromFile(it) }
            } else {
                SafFileManagerEngine.renameEntry(appContext, entry, newName)
            }
            result
                .onSuccess {
                    _selectedUris.value = emptySet()
                    _statusBanner.value = "Renamed to '$newName'."
                    if (_breadcrumbs.value.isNotEmpty()) refreshCurrentFolder() else refreshDeviceFiles()
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Rename failed."
                }
        }
    }

    fun deleteEntries(entries: List<FileEntryItem>) {
        if (entries.isEmpty()) return
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "Delete ${entries.size} item(s)", "Removing files", 0.3f, JobStatus.RUNNING))
        viewModelScope.launch {
            var deletedCount = 0
            var lastError: String? = null
            for (entry in entries) {
                val res = if (entry.isLocalFile) {
                    DeviceFileEngine.deleteEntry(entry)
                } else {
                    SafFileManagerEngine.deleteEntry(appContext, entry)
                }
                res.onSuccess { deletedCount++ }
                    .onFailure { lastError = it.localizedMessage }
            }
            _selectedUris.value = emptySet()
            if (deletedCount == entries.size) {
                updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "Deleted $deletedCount item(s).")
                _statusBanner.value = "Deleted $deletedCount item(s)."
            } else {
                updateJob(jobId, 1f, JobStatus.FAILED, subtitle = "Deleted $deletedCount/${entries.size}", error = lastError)
                _statusBanner.value = lastError ?: "Some items could not be deleted."
            }
            if (_breadcrumbs.value.isNotEmpty()) refreshCurrentFolder() else refreshDeviceFiles()
        }
    }

    fun copyOrMoveEntries(entries: List<FileEntryItem>, targetRoot: SavedFolderRootEntity, move: Boolean) {
        if (entries.isEmpty()) return
        val isLocalDest = targetRoot.treeUriString == LOCAL_TREE_MARKER
        val actionLabel = if (move) "Move" else "Copy"
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "$actionLabel ${entries.size} file(s)", "To ${targetRoot.displayLabel}", 0.2f, JobStatus.RUNNING))
        viewModelScope.launch {
            var successCount = 0
            var lastErr: String? = null
            if (isLocalDest) {
                val destDirPath = targetRoot.addedAt.let {
                    DeviceFileEngine.getQuickFolders().firstOrNull { f -> f.label == targetRoot.displayLabel }?.path
                        ?: DeviceFileEngine.getPrimaryStorageRoot().absolutePath
                }
                for (entry in entries) {
                    if (entry.isLocalFile) {
                        DeviceFileEngine.copyOrMoveFile(entry, destDirPath, move)
                            .onSuccess { successCount++ }
                            .onFailure { lastErr = it.localizedMessage }
                    } else {
                        lastErr = "Copy/move between SAF and local folder directly isn't supported; use identical storage type."
                    }
                }
            } else {
                val targetTreeUri = Uri.parse(targetRoot.treeUriString)
                val targetDocId = runCatching { SafFileManagerEngine.getRootDocumentId(targetTreeUri) }.getOrNull()
                if (targetDocId == null) {
                    _statusBanner.value = "Destination folder permission expired."
                    updateJob(jobId, 1f, JobStatus.FAILED, error = "Permission expired")
                    return@launch
                }
                for (entry in entries) {
                    SafFileManagerEngine.copyOrMoveFile(appContext, entry, targetTreeUri, targetDocId, move)
                        .onSuccess { successCount++ }
                        .onFailure { lastErr = it.localizedMessage }
                }
            }
            _selectedUris.value = emptySet()
            if (successCount == entries.size) {
                updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "$actionLabel finished for $successCount file(s).")
                _statusBanner.value = "${actionLabel}d $successCount file(s) to ${targetRoot.displayLabel}."
            } else {
                updateJob(jobId, 1f, JobStatus.FAILED, subtitle = "$successCount/${entries.size} done", error = lastErr)
                _statusBanner.value = lastErr ?: "$actionLabel partially failed."
            }
            if (_breadcrumbs.value.isNotEmpty()) refreshCurrentFolder() else refreshDeviceFiles()
        }
    }

    fun copyOrMoveEntriesToLocalPath(entries: List<FileEntryItem>, destDirPath: String, destLabel: String, move: Boolean) {
        if (entries.isEmpty()) return
        val actionLabel = if (move) "Move" else "Copy"
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "$actionLabel ${entries.size} item(s)", "To $destLabel", 0.2f, JobStatus.RUNNING))
        viewModelScope.launch {
            var successCount = 0
            var lastErr: String? = null
            for (entry in entries) {
                DeviceFileEngine.copyOrMoveFile(entry, destDirPath, move)
                    .onSuccess { successCount++ }
                    .onFailure { lastErr = it.localizedMessage }
            }
            _selectedUris.value = emptySet()
            if (successCount == entries.size) {
                updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "$actionLabel finished for $successCount item(s).")
                _statusBanner.value = "${actionLabel}d $successCount item(s) to $destLabel."
            } else {
                updateJob(jobId, 1f, JobStatus.FAILED, subtitle = "$successCount/${entries.size} done", error = lastErr)
                _statusBanner.value = lastErr ?: "$actionLabel partially failed."
            }
            if (_breadcrumbs.value.isNotEmpty()) refreshCurrentFolder() else refreshDeviceFiles()
        }
    }

    fun startStorageScan(thresholdBytes: Long) {
        scanJob?.cancel()
        if (_hasAllFilesAccess.value) {
            _scanState.value = StorageScanUiState.Scanning(0, "Scanning device storage…")
            scanJob = viewModelScope.launch {
                DeviceFileEngine.scanDeviceForLargeAndDuplicates(
                    largeThresholdBytes = thresholdBytes,
                    onProgress = { count, label ->
                        _scanState.value = StorageScanUiState.Scanning(count, label)
                    }
                ).onSuccess { result ->
                    _scanState.value = StorageScanUiState.Done(result)
                    refreshStorageStats()
                }.onFailure { err ->
                    if (err is CancellationException) {
                        _scanState.value = StorageScanUiState.Idle
                    } else {
                        _scanState.value = StorageScanUiState.Error(err.localizedMessage ?: "Scan failed.")
                    }
                }
            }
            return
        }

        val roots = savedRoots.value.map { Uri.parse(it.treeUriString) }
        if (roots.isEmpty()) {
            _scanState.value = StorageScanUiState.Error("Allow All Files Access or add at least one folder in the Files tab before scanning.")
            return
        }
        _scanState.value = StorageScanUiState.Scanning(0, "Starting SAF scan…")
        scanJob = viewModelScope.launch {
            SafFileManagerEngine.scanRootsForLargeAndDuplicates(
                context = appContext,
                rootTreeUris = roots,
                largeThresholdBytes = thresholdBytes,
                onProgress = { count, label ->
                    _scanState.value = StorageScanUiState.Scanning(count, label)
                }
            ).onSuccess { result ->
                _scanState.value = StorageScanUiState.Done(result)
                refreshStorageStats()
            }.onFailure { err ->
                if (err is CancellationException) {
                    _scanState.value = StorageScanUiState.Idle
                } else {
                    _scanState.value = StorageScanUiState.Error(err.localizedMessage ?: "Scan failed.")
                }
            }
        }
    }

    fun cancelStorageScan() {
        scanJob?.cancel()
        scanJob = null
        _scanState.value = StorageScanUiState.Idle
    }

    fun deleteScannedFile(entry: FileEntryItem, thresholdBytes: Long) {
        viewModelScope.launch {
            val res = if (entry.isLocalFile) {
                DeviceFileEngine.deleteEntry(entry)
            } else {
                SafFileManagerEngine.deleteEntry(appContext, entry)
            }
            res
                .onSuccess {
                    _statusBanner.value = "Deleted ${entry.name}."
                    refreshStorageStats()
                    // Re-update current scan result in place
                    val current = _scanState.value
                    if (current is StorageScanUiState.Done) {
                        val updatedLarge = current.result.largeFiles.filterNot { it.uriString == entry.uriString }
                        val updatedDups = current.result.duplicateGroups
                            .map { g -> g.copy(files = g.files.filterNot { it.uriString == entry.uriString }) }
                            .filter { it.files.size > 1 }
                        _scanState.value = StorageScanUiState.Done(
                            current.result.copy(
                                largeFiles = updatedLarge,
                                duplicateGroups = updatedDups
                            )
                        )
                    } else {
                        startStorageScan(thresholdBytes)
                    }
                }
                .onFailure { err ->
                    _statusBanner.value = err.localizedMessage ?: "Delete failed."
                }
        }
    }

    fun toggleFavoriteFromEntry(entry: FileEntryItem, currentBookmarks: List<FileBookmark>) {
        viewModelScope.launch {
            val existing = currentBookmarks.firstOrNull { it.uriString == entry.uriString }
            val bookmark = existing?.copy(favorite = !existing.favorite) ?: FileBookmark(
                userId = currentUserId,
                displayName = entry.name,
                extension = entry.extension,
                mimeType = entry.mimeType,
                departmentId = "general",
                uriString = entry.uriString,
                sizeBytes = entry.sizeBytes,
                sha256Hex = "",
                tags = listOf(entry.extension.ifBlank { if (entry.isDirectory) "folder" else "file" }),
                note = "",
                favorite = true
            )
            repository.saveBookmark(bookmark)
                .onSuccess {
                    _statusBanner.value = if (bookmark.favorite) "Added to Favorites" else "Removed from Favorites"
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Unable to update favorite."
                }
        }
    }

    fun queueAiContext(fileName: String, contentSnippet: String) {
        _pendingAiContext.value = fileName to contentSnippet.take(12_000)
    }

    fun consumeAiContext(): Pair<String, String>? {
        val current = _pendingAiContext.value
        _pendingAiContext.value = null
        return current
    }

    fun clearBanner() {
        _statusBanner.value = null
    }

    fun showBanner(message: String) {
        _statusBanner.value = message
    }

    fun openAndInspectUri(uri: Uri, persistPermission: Boolean = true) {
        if (persistPermission) {
            try {
                appContext.contentResolver.takePersistableUriPermission(
                    uri,
                    Intent.FLAG_GRANT_READ_URI_PERMISSION
                )
            } catch (_: SecurityException) {
                // Provider may only grant temporary access; proceed safely
            }
        }
        viewModelScope.launch {
            val roughName = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            _inspectState.value = FileInspectState.Loading(roughName)
            val result = FileIntelligenceEngine.inspectUri(appContext, uri)
            result.onSuccess { inspected ->
                _inspectState.value = FileInspectState.Loaded(inspected)
                _editorHasUnsavedChanges.value = false
                recentDb.recentFileDao().upsert(
                    RecentFileEntity(
                        uriString = inspected.uriString,
                        displayName = inspected.displayName,
                        extension = inspected.extension,
                        mimeType = inspected.magicResult.detectedMimeType,
                        departmentId = inspected.departmentId,
                        sizeBytes = inspected.sizeBytes,
                        sha256Hex = inspected.sha256Hex,
                        lastOpenedAt = System.currentTimeMillis()
                    )
                )
            }.onFailure { err ->
                _inspectState.value = FileInspectState.Error(
                    err.localizedMessage ?: "Failed to inspect selected file."
                )
            }
        }
    }

    fun clearRecentFile(uriString: String) {
        viewModelScope.launch { recentDb.recentFileDao().deleteByUri(uriString) }
    }

    fun clearAllRecents() {
        viewModelScope.launch {
            recentDb.recentFileDao().clearAll()
            _statusBanner.value = "Recent files cleared locally."
        }
    }

    fun toggleBookmarkFavorite(file: InspectedFile, currentBookmarks: List<FileBookmark>) {
        viewModelScope.launch {
            val existing = currentBookmarks.firstOrNull { it.uriString == file.uriString }
            val bookmark = existing?.copy(favorite = !existing.favorite) ?: FileBookmark(
                userId = currentUserId,
                displayName = file.displayName,
                extension = file.extension,
                mimeType = file.magicResult.detectedMimeType,
                departmentId = file.departmentId,
                uriString = file.uriString,
                sizeBytes = file.sizeBytes,
                sha256Hex = file.sha256Hex.take(64),
                tags = listOf(file.extension.ifBlank { "file" }),
                note = "",
                favorite = true
            )
            repository.saveBookmark(bookmark)
                .onSuccess {
                    _statusBanner.value = if (bookmark.favorite) "Added to Favorites" else "Removed from Favorites"
                }
                .onFailure {
                    _statusBanner.value = it.localizedMessage ?: "Unable to update favorite."
                }
        }
    }

    fun deleteBookmark(bookmarkId: String) {
        viewModelScope.launch {
            repository.deleteBookmark(bookmarkId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Delete failed." }
        }
    }

    fun createWorkspace(name: String, colorToken: String, description: String) {
        viewModelScope.launch {
            repository.createWorkspace(name, colorToken, description)
                .onSuccess { _statusBanner.value = "Workspace '$name' created." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Workspace creation failed." }
        }
    }

    fun pinActiveFileToWorkspace(workspace: Workspace, uriString: String) {
        viewModelScope.launch {
            repository.pinUriToWorkspace(workspace, uriString)
                .onSuccess { _statusBanner.value = "Pinned to ${workspace.name}." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Pin failed." }
        }
    }

    fun deleteWorkspace(workspaceId: String) {
        viewModelScope.launch {
            repository.deleteWorkspace(workspaceId)
                .onSuccess { _statusBanner.value = "Workspace removed." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Remove failed." }
        }
    }

    fun savePreset(
        name: String,
        sourceCategory: String,
        targetFormat: String,
        quality: Int,
        maxDimensionPx: Int,
        stripMetadata: Boolean
    ) {
        viewModelScope.launch {
            repository.createPreset(name, sourceCategory, targetFormat, quality, maxDimensionPx, stripMetadata)
                .onSuccess { _statusBanner.value = "Preset '$name' saved." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Preset save failed." }
        }
    }

    fun deletePreset(presetId: String) {
        viewModelScope.launch {
            repository.deletePreset(presetId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete preset." }
        }
    }

    fun deleteAiSession(sessionId: String) {
        viewModelScope.launch {
            repository.deleteAiSession(sessionId)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to delete session." }
        }
    }

    fun saveAiSessionSummary(
        title: String,
        contextFileName: String,
        mode: String,
        lastPrompt: String,
        lastResponse: String,
        messageCount: Long
    ) {
        viewModelScope.launch {
            repository.saveAiSession(title, contextFileName, mode, lastPrompt, lastResponse, messageCount)
                .onSuccess { _statusBanner.value = "AI session saved to cloud history." }
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to save AI session." }
        }
    }

    fun updatePreferences(updated: UserPreferences) {
        viewModelScope.launch {
            repository.savePreferences(updated)
                .onFailure { _statusBanner.value = it.localizedMessage ?: "Failed to sync preferences." }
        }
    }

    fun saveEditedTextCopy(destUri: Uri, content: String) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "Save Edited Copy", "Writing UTF-8 text", 0.35f, JobStatus.RUNNING))
        viewModelScope.launch {
            FileConverterEngine.writeTextToUri(appContext, destUri, content)
                .onSuccess {
                    _editorHasUnsavedChanges.value = false
                    updateJob(jobId, 1f, JobStatus.COMPLETED, outputUri = destUri.toString())
                    _statusBanner.value = "Saved edited copy successfully."
                }
                .onFailure { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "Save failed."
                }
        }
    }

    fun runImageConversion(
        sourceUri: Uri,
        destUri: Uri,
        targetFormat: String,
        quality: Int,
        maxDimensionPx: Int
    ) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "Convert Image -> ${targetFormat.uppercase()}", "Quality $quality%", 0.25f, JobStatus.RUNNING))
        viewModelScope.launch {
            val result = if (targetFormat.equals("pdf", ignoreCase = true)) {
                FileConverterEngine.convertImageToPdf(appContext, sourceUri, destUri)
            } else {
                FileConverterEngine.convertImageToImage(appContext, sourceUri, destUri, targetFormat, quality, maxDimensionPx)
            }
            result.onSuccess { msg ->
                updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = msg, outputUri = destUri.toString())
                _statusBanner.value = msg
            }.onFailure { err ->
                updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                _statusBanner.value = err.localizedMessage ?: "Conversion failed."
            }
        }
    }

    fun runPdfPageToPng(sourceUri: Uri, destUri: Uri, pageIndex: Int = 0) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "PDF Page ${pageIndex + 1} -> PNG", "Rendering via PdfRenderer", 0.3f, JobStatus.RUNNING))
        viewModelScope.launch {
            FileConverterEngine.convertPdfPageToPng(appContext, sourceUri, destUri, pageIndex)
                .onSuccess { msg ->
                    updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = msg, outputUri = destUri.toString())
                    _statusBanner.value = msg
                }
                .onFailure { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "PDF export failed."
                }
        }
    }

    fun runTextToPdf(text: String, destUri: Uri, title: String) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "Text -> PDF", title, 0.3f, JobStatus.RUNNING))
        viewModelScope.launch {
            FileConverterEngine.convertTextToPdf(appContext, text, destUri, title)
                .onSuccess { msg ->
                    updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = msg, outputUri = destUri.toString())
                    _statusBanner.value = msg
                }
                .onFailure { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "PDF creation failed."
                }
        }
    }

    fun runTextConversion(
        sourceContent: String,
        destUri: Uri,
        mode: String,
        title: String
    ) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, mode, title, 0.4f, JobStatus.RUNNING))
        viewModelScope.launch {
            val converted = when (mode) {
                "JSON -> CSV" -> FileConverterEngine.jsonToCsv(sourceContent)
                "CSV -> JSON" -> FileConverterEngine.csvToJson(sourceContent)
                "Format JSON" -> FileConverterEngine.prettyPrintJson(sourceContent, 2)
                "Minify JSON" -> FileConverterEngine.prettyPrintJson(sourceContent, 0)
                "Markdown -> HTML" -> Result.success(FileConverterEngine.markdownToHtml(sourceContent, title))
                else -> Result.failure(IllegalArgumentException("Unsupported conversion mode: $mode"))
            }
            converted.fold(
                onSuccess = { out ->
                    FileConverterEngine.writeTextToUri(appContext, destUri, out)
                        .onSuccess {
                            updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "Saved converted output.", outputUri = destUri.toString())
                            _statusBanner.value = "$mode complete."
                        }
                        .onFailure { err ->
                            updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                            _statusBanner.value = err.localizedMessage ?: "Write failed."
                        }
                },
                onFailure = { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "Conversion failed."
                }
            )
        }
    }

    fun extractArchive(zipUri: Uri, onlyEntryName: String? = null) {
        val jobId = UUID.randomUUID().toString()
        val label = onlyEntryName?.substringAfterLast('/') ?: "Extract Archive"
        addJob(ActiveJob(jobId, label, "Checking zip-slip safety", 0.25f, JobStatus.RUNNING))
        viewModelScope.launch {
            val destDir = File(appContext.filesDir, "extracted_${System.currentTimeMillis()}")
            FileIntelligenceEngine.extractZipSafely(appContext, zipUri, destDir, onlyEntryName)
                .onSuccess { count ->
                    updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "Extracted $count item(s) to app sandbox.")
                    _statusBanner.value = "Extracted $count file(s) safely."
                }
                .onFailure { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "Extraction blocked or failed."
                }
        }
    }

    fun createArchiveFromUris(uris: List<Pair<String, Uri>>, outputUri: Uri) {
        val jobId = UUID.randomUUID().toString()
        addJob(ActiveJob(jobId, "Create ZIP", "${uris.size} file(s)", 0.2f, JobStatus.RUNNING))
        viewModelScope.launch {
            FileIntelligenceEngine.createZipFromUris(appContext, uris, outputUri)
                .onSuccess { count ->
                    updateJob(jobId, 1f, JobStatus.COMPLETED, subtitle = "Archived $count file(s).", outputUri = outputUri.toString())
                    _statusBanner.value = "Created ZIP with $count file(s)."
                }
                .onFailure { err ->
                    updateJob(jobId, 1f, JobStatus.FAILED, error = err.localizedMessage)
                    _statusBanner.value = err.localizedMessage ?: "ZIP creation failed."
                }
        }
    }

    private fun addJob(job: ActiveJob) {
        _activeJobs.value = listOf(job) + _activeJobs.value.take(24)
    }

    private fun updateJob(
        id: String,
        progress: Float,
        status: JobStatus,
        subtitle: String? = null,
        outputUri: String? = null,
        error: String? = null
    ) {
        _activeJobs.value = _activeJobs.value.map { job ->
            if (job.id == id) {
                job.copy(
                    progress = progress,
                    status = status,
                    subtitle = subtitle ?: job.subtitle,
                    outputUriString = outputUri ?: job.outputUriString,
                    errorMessage = error
                )
            } else job
        }
    }

    companion object {
        fun provideFactory(
            context: Context,
            userId: String
        ): ViewModelProvider.Factory = viewModelFactory {
            initializer {
                val appCtx = context.applicationContext
                MainViewModel(
                    appContext = appCtx,
                    currentUserId = userId,
                    repository = StudioRepository(appCtx),
                    recentDb = LocalRecentDatabase.getInstance(appCtx)
                )
            }
        }
    }
}

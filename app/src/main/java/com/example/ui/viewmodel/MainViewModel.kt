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
import com.example.data.model.ActiveJob
import com.example.data.model.AiSession
import com.example.data.model.ConversionPreset
import com.example.data.model.FileBookmark
import com.example.data.model.InspectedFile
import com.example.data.model.JobStatus
import com.example.data.model.UserPreferences
import com.example.data.model.Workspace
import com.example.data.repository.StudioRepository
import com.example.engine.FileConverterEngine
import com.example.engine.FileIntelligenceEngine
import com.google.firebase.firestore.FirebaseFirestoreException
import kotlinx.coroutines.CancellationException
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

    fun setActiveMedia(uri: Uri, title: String) {
        _activeMediaUri.value = uri
        _activeMediaTitle.value = title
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

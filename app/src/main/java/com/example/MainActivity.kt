package com.example

import android.Manifest
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.activity.result.PickVisualMediaRequest
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.WindowInsets
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.safeDrawing
import androidx.compose.foundation.layout.width
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Build
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Folder
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.PlayCircle
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.DrawerValue
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalDrawerSheet
import androidx.compose.material3.ModalNavigationDrawer
import androidx.compose.material3.NavigationBar
import androidx.compose.material3.NavigationBarItem
import androidx.compose.material3.NavigationBarItemDefaults
import androidx.compose.material3.NavigationDrawerItem
import androidx.compose.material3.NavigationRail
import androidx.compose.material3.NavigationRailItem
import androidx.compose.material3.Scaffold
import androidx.compose.material3.SnackbarHost
import androidx.compose.material3.SnackbarHostState
import androidx.compose.material3.Text
import androidx.compose.material3.rememberDrawerState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.key
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import androidx.core.content.ContextCompat
import androidx.credentials.CredentialManager
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.compose.LocalLifecycleOwner
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.local.PlayerPreferencesStore
import com.example.data.local.PlayerStylePrefs
import com.example.data.model.DefaultViewMode
import com.example.data.model.UserPreferences
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.signOut
import com.example.engine.DeviceFileEngine
import com.example.engine.FileEntryItem
import com.example.media.MediaPlaybackController
import com.example.ui.components.MiniPlayerBar
import com.example.ui.components.UserAvatarDot
import com.example.ui.navigation.PrimaryTab
import com.example.ui.navigation.StudioRoutes
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.CleanFileReaderScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.FileManagerScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HelpAboutScreen
import com.example.ui.screens.JobsQueueScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PdfReaderScreen
import com.example.ui.screens.PhotoGalleryScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
import com.example.ui.screens.StorageAnalyzerScreen
import com.example.ui.screens.ToolsHubScreen
import com.example.ui.screens.ViewerInspectorScreen
import com.example.ui.screens.WorkspacesScreen
import com.example.ui.theme.FileStudioTheme
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.viewmodel.AiViewModel
import com.example.ui.viewmodel.CloudState
import com.example.ui.viewmodel.FileInspectState
import com.example.ui.viewmodel.MainViewModel
import com.example.util.configureAppCheck
import com.google.firebase.Firebase
import com.google.firebase.auth.FirebaseAuth
import com.google.firebase.auth.auth
import kotlinx.coroutines.launch

class MainActivity : ComponentActivity() {

    private val incomingUriState = mutableStateOf<Uri?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)

        // STEP 1: Configure App Check with launch intent before any UI or Firebase operations
        configureAppCheck(this, intent)
        MediaPlaybackController.ensureContext(this)

        enableEdgeToEdge()
        handleViewIntent(intent)

        setContent {
            FileStudioRoot(
                incomingUri = incomingUriState.value,
                onConsumeIncomingUri = { incomingUriState.value = null }
            )
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        handleViewIntent(intent)
    }

    private fun handleViewIntent(intent: Intent?) {
        if (intent?.action == Intent.ACTION_VIEW) {
            intent.data?.let { incomingUriState.value = it }
        }
    }
}

@Composable
private fun FileStudioRoot(
    incomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit
) {
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val credentialManager = remember(context) { CredentialManager.create(context) }

    var currentUser by remember { mutableStateOf(Firebase.auth.currentUser) }

    DisposableEffect(Unit) {
        val listener = FirebaseAuth.AuthStateListener { auth ->
            currentUser = auth.currentUser
        }
        Firebase.auth.addAuthStateListener(listener)
        onDispose { Firebase.auth.removeAuthStateListener(listener) }
    }

    LaunchedEffect(Unit) {
        if (currentUser == null) {
            attemptAutoSignIn(
                context = context,
                credentialManager = credentialManager,
                scope = scope,
                onAuthSuccess = { currentUser = Firebase.auth.currentUser },
                onUnauthenticated = {}
            )
        }
    }

    val user = currentUser
    if (user == null) {
        FileStudioTheme(darkTheme = false) {
            AuthScreen(onAuthSuccess = { currentUser = Firebase.auth.currentUser })
        }
    } else {
        val uid = user.uid
        key(uid) {
            val mainViewModel: MainViewModel = viewModel(
                key = "main_$uid",
                factory = MainViewModel.provideFactory(context, uid)
            )
            val aiViewModel: AiViewModel = viewModel(
                key = "ai_$uid",
                factory = AiViewModel.provideFactory()
            )
            val prefsState by mainViewModel.preferencesState.collectAsStateWithLifecycle()
            val prefs = (prefsState as? CloudState.Success)?.data ?: UserPreferences(userId = uid)

            FileStudioTheme(
                darkTheme = prefs.darkModeEnabled,
                highContrastBorders = prefs.highContrastBorders
            ) {
                FileStudioAppShell(
                    userEmail = user.email.orEmpty(),
                    userInitial = user.displayName?.firstOrNull()?.toString() ?: user.email?.firstOrNull()?.toString() ?: "U",
                    mainViewModel = mainViewModel,
                    aiViewModel = aiViewModel,
                    preferences = prefs,
                    incomingUri = incomingUri,
                    onConsumeIncomingUri = onConsumeIncomingUri,
                    onSignOut = {
                        MediaPlaybackController.stopAndClear(context)
                        signOut(credentialManager, scope) {
                            currentUser = null
                        }
                    }
                )
            }
        }
    }
}

@Composable
private fun FileStudioAppShell(
    userEmail: String,
    userInitial: String,
    mainViewModel: MainViewModel,
    aiViewModel: AiViewModel,
    preferences: UserPreferences,
    incomingUri: Uri?,
    onConsumeIncomingUri: () -> Unit,
    onSignOut: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }
    val playerPrefsStore = remember(context) { PlayerPreferencesStore(context) }
    val playerStylePrefs by playerPrefsStore.prefsFlow.collectAsStateWithLifecycle(initialValue = PlayerStylePrefs())

    // Default landing screen: File Manager browser first!
    var currentRoute by remember { mutableStateOf(StudioRoutes.FILES) }
    var previousRoute by remember { mutableStateOf(StudioRoutes.FILES) }

    var galleryEntries by remember { mutableStateOf<List<FileEntryItem>>(emptyList()) }
    var galleryInitialIndex by remember { mutableIntStateOf(0) }
    var activePdfUri by remember { mutableStateOf<Uri?>(null) }
    var activePdfTitle by remember { mutableStateOf("") }

    val primaryRoutes = remember { PrimaryTab.entries.map { it.route } }
    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            if (currentRoute in primaryRoutes) {
                previousRoute = currentRoute
            }
            currentRoute = route
        }
    }

    val hasAllFilesAccess by mainViewModel.hasAllFilesAccess.collectAsStateWithLifecycle()
    val quickFolders by mainViewModel.quickFolders.collectAsStateWithLifecycle()
    val deviceSearchQuery by mainViewModel.deviceSearchQuery.collectAsStateWithLifecycle()
    val deviceFiles by mainViewModel.deviceFiles.collectAsStateWithLifecycle()
    val isLoadingDeviceFiles by mainViewModel.isLoadingDeviceFiles.collectAsStateWithLifecycle()
    val showHiddenFiles by mainViewModel.showHiddenFiles.collectAsStateWithLifecycle()

    val recentFiles by mainViewModel.recentFiles.collectAsStateWithLifecycle()
    val savedRoots by mainViewModel.savedRoots.collectAsStateWithLifecycle()
    val breadcrumbs by mainViewModel.breadcrumbs.collectAsStateWithLifecycle()
    val folderEntries by mainViewModel.folderEntries.collectAsStateWithLifecycle()
    val isLoadingFolder by mainViewModel.isLoadingFolder.collectAsStateWithLifecycle()
    val folderError by mainViewModel.folderError.collectAsStateWithLifecycle()
    val sortMode by mainViewModel.sortMode.collectAsStateWithLifecycle()
    val smartCategory by mainViewModel.smartCategory.collectAsStateWithLifecycle()
    val selectedUris by mainViewModel.selectedUris.collectAsStateWithLifecycle()
    val storageStats by mainViewModel.storageStats.collectAsStateWithLifecycle()
    val scanState by mainViewModel.scanState.collectAsStateWithLifecycle()

    // Re-check All Files Access automatically when returning from Android Settings
    val lifecycleOwner = LocalLifecycleOwner.current
    DisposableEffect(lifecycleOwner) {
        val observer = LifecycleEventObserver { _, event ->
            if (event == Lifecycle.Event.ON_RESUME) {
                mainViewModel.refreshAllFilesAccess()
            }
        }
        lifecycleOwner.lifecycle.addObserver(observer)
        onDispose { lifecycleOwner.lifecycle.removeObserver(observer) }
    }

    val legacyStoragePermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestMultiplePermissions()
    ) {
        mainViewModel.refreshAllFilesAccess()
    }

    val requestAllFilesAccess: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            runCatching {
                context.startActivity(DeviceFileEngine.buildAllFilesAccessIntent(context))
            }.onFailure {
                mainViewModel.showBanner("Open Android Settings → Apps → File Studio → Allow access to manage all files.")
            }
        } else {
            legacyStoragePermLauncher.launch(
                arrayOf(
                    Manifest.permission.READ_EXTERNAL_STORAGE,
                    Manifest.permission.WRITE_EXTERNAL_STORAGE
                )
            )
        }
    }

    val workspacesState by mainViewModel.workspacesState.collectAsStateWithLifecycle()
    val bookmarksState by mainViewModel.bookmarksState.collectAsStateWithLifecycle()
    val aiSessionsState by mainViewModel.aiSessionsState.collectAsStateWithLifecycle()
    val presetsState by mainViewModel.presetsState.collectAsStateWithLifecycle()
    val inspectState by mainViewModel.inspectState.collectAsStateWithLifecycle()
    val activeJobs by mainViewModel.activeJobs.collectAsStateWithLifecycle()
    val selectedDeptId by mainViewModel.selectedDepartmentId.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val hasUnsavedChanges by mainViewModel.editorHasUnsavedChanges.collectAsStateWithLifecycle()
    val playbackSnapshot by MediaPlaybackController.state.collectAsStateWithLifecycle()

    val workspaces = (workspacesState as? CloudState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? CloudState.Success)?.data.orEmpty()
    val aiSessions = (aiSessionsState as? CloudState.Success)?.data.orEmpty()
    val presets = (presetsState as? CloudState.Success)?.data.orEmpty()
    val activeFile = (inspectState as? FileInspectState.Loaded)?.file

    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearBanner()
        }
    }

    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            val mime = context.contentResolver.getType(incomingUri).orEmpty()
            val name = incomingUri.lastPathSegment?.substringAfterLast('/') ?: "file"
            val ext = name.substringAfterLast('.', "").lowercase()
            when {
                isMediaFile(mime, ext) -> {
                    mainViewModel.setActiveMedia(incomingUri, name, mime.takeIf { it.isNotBlank() })
                    navigateTo(StudioRoutes.PLAYER)
                }
                isImageFile(mime, ext) -> {
                    galleryEntries = listOf(singleImageEntry(incomingUri, name, mime, ext))
                    galleryInitialIndex = 0
                    navigateTo(StudioRoutes.PHOTO_GALLERY)
                }
                isPdfFile(mime, ext) -> {
                    activePdfUri = incomingUri
                    activePdfTitle = name
                    navigateTo(StudioRoutes.PDF_READER)
                }
                else -> {
                    mainViewModel.openAndInspectUri(incomingUri, persistPermission = false)
                    navigateTo(StudioRoutes.CLEAN_READER)
                }
            }
            onConsumeIncomingUri()
        }
    }

    // Pending SAF export actions
    var pendingSaveText by remember { mutableStateOf<String?>(null) }
    var pendingImageExport by remember { mutableStateOf<Triple<Uri, String, Pair<Int, Int>>?>(null) }
    var pendingPdfPageExport by remember { mutableStateOf<Pair<Uri, Int>?>(null) }
    var pendingTextToPdf by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingTextConvert by remember { mutableStateOf<Triple<String, String, String>?>(null) }
    var pendingZipSourceUris by remember { mutableStateOf<List<Pair<String, Uri>>?>(null) }
    var pendingAttachAiUri by remember { mutableStateOf<String?>(null) }
    var notificationPrompted by remember { mutableStateOf(false) }

    LaunchedEffect(inspectState, pendingAttachAiUri) {
        val target = pendingAttachAiUri ?: return@LaunchedEffect
        val loaded = (inspectState as? FileInspectState.Loaded)?.file ?: return@LaunchedEffect
        if (loaded.uriString == target) {
            val snippet = loaded.textContent.ifBlank {
                "File: ${loaded.displayName} (${loaded.sizeBytes} bytes, MIME: ${loaded.magicResult.detectedMimeType}, SHA-256: ${loaded.sha256Hex})"
            }
            aiViewModel.attachTextContext(loaded.displayName, snippet)
            pendingAttachAiUri = null
        }
    }

    val notificationPermLauncher = rememberLauncherForActivityResult(
        ActivityResultContracts.RequestPermission()
    ) { granted ->
        if (!granted) {
            mainViewModel.showBanner("Enable notifications to see media playback controls on lock screen.")
        }
    }

    val ensureNotificationPermissionIfNeeded: () -> Unit = {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU && !notificationPrompted) {
            val granted = ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.POST_NOTIFICATIONS
            ) == PackageManager.PERMISSION_GRANTED
            if (!granted) {
                notificationPrompted = true
                notificationPermLauncher.launch(Manifest.permission.POST_NOTIFICATIONS)
            }
        }
    }

    val addFolderTreeLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocumentTree()) { treeUri ->
        if (treeUri != null) {
            mainViewModel.addFolderRoot(treeUri)
        }
    }
    val openUriSmart: (Uri, String, String, Boolean) -> Unit = { uri, name, mime, persist ->
        val resolvedMime = mime.ifBlank { context.contentResolver.getType(uri).orEmpty() }
        val ext = name.substringAfterLast('.', "").lowercase()
        when {
            isMediaFile(resolvedMime, ext) -> {
                ensureNotificationPermissionIfNeeded()
                mainViewModel.setActiveMedia(uri, name, resolvedMime.takeIf { it.isNotBlank() })
                navigateTo(StudioRoutes.PLAYER)
            }
            isImageFile(resolvedMime, ext) -> {
                galleryEntries = listOf(singleImageEntry(uri, name, resolvedMime, ext))
                galleryInitialIndex = 0
                navigateTo(StudioRoutes.PHOTO_GALLERY)
            }
            isPdfFile(resolvedMime, ext) -> {
                activePdfUri = uri
                activePdfTitle = name
                navigateTo(StudioRoutes.PDF_READER)
            }
            else -> {
                mainViewModel.openAndInspectUri(uri, persistPermission = persist)
                navigateTo(StudioRoutes.CLEAN_READER)
            }
        }
    }

    val openEntrySmart: (FileEntryItem, List<FileEntryItem>) -> Unit = { entry, siblings ->
        val uri = Uri.parse(entry.uriString)
        when {
            entry.isDirectory -> mainViewModel.openSubfolder(entry)
            isMediaFile(entry.mimeType, entry.extension) -> {
                ensureNotificationPermissionIfNeeded()
                mainViewModel.playMediaFromFolder(entry, siblings)
                navigateTo(StudioRoutes.PLAYER)
            }
            isImageFile(entry.mimeType, entry.extension) -> {
                val imgs = siblings.filter { !it.isDirectory && isImageFile(it.mimeType, it.extension) }
                    .ifEmpty { listOf(entry) }
                galleryEntries = imgs
                galleryInitialIndex = imgs.indexOfFirst { it.uriString == entry.uriString }.coerceAtLeast(0)
                navigateTo(StudioRoutes.PHOTO_GALLERY)
            }
            isPdfFile(entry.mimeType, entry.extension) -> {
                activePdfUri = uri
                activePdfTitle = entry.name
                navigateTo(StudioRoutes.PDF_READER)
            }
            else -> {
                mainViewModel.openAndInspectUri(uri)
                navigateTo(StudioRoutes.CLEAN_READER)
            }
        }
    }

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            openUriSmart(uri, name, context.contentResolver.getType(uri).orEmpty(), true)
        }
    }
    val openMediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            ensureNotificationPermissionIfNeeded()
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Media"
            mainViewModel.setActiveMedia(uri, name)
            navigateTo(StudioRoutes.PLAYER)
        }
    }
    val openSubtitleLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            val label = uri.lastPathSegment?.substringAfterLast('/') ?: "subtitles.srt"
            MediaPlaybackController.loadSubtitles(context, uri, label)
            mainViewModel.showBanner("Loading subtitles from $label…")
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            val name = uri.lastPathSegment?.substringAfterLast('/') ?: "Photo"
            galleryEntries = listOf(singleImageEntry(uri, name, "image/*", "jpg"))
            galleryInitialIndex = 0
            navigateTo(StudioRoutes.PHOTO_GALLERY)
        }
    }
    val createDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.CreateDocument("*/*")) { destUri ->
        if (destUri != null) {
            pendingSaveText?.let { mainViewModel.saveEditedTextCopy(destUri, it); pendingSaveText = null }
            pendingImageExport?.let { (src, fmt, qd) ->
                mainViewModel.runImageConversion(src, destUri, fmt, qd.first, qd.second)
                pendingImageExport = null
            }
            pendingPdfPageExport?.let { (src, page) ->
                mainViewModel.runPdfPageToPng(src, destUri, page)
                pendingPdfPageExport = null
            }
            pendingTextToPdf?.let { (text, title) ->
                mainViewModel.runTextToPdf(text, destUri, title)
                pendingTextToPdf = null
            }
            pendingTextConvert?.let { (content, mode, title) ->
                mainViewModel.runTextConversion(content, destUri, mode, title)
                pendingTextConvert = null
            }
            pendingZipSourceUris?.let { list ->
                mainViewModel.createArchiveFromUris(list, destUri)
                pendingZipSourceUris = null
            }
        }
    }

    val isFullScreenVideo = currentRoute == StudioRoutes.PLAYER && playbackSnapshot.currentTrack?.isVideo == true
    val isImmersiveViewer = currentRoute == StudioRoutes.VIEWER_INSPECTOR ||
        currentRoute == StudioRoutes.PHOTO_GALLERY ||
        currentRoute == StudioRoutes.PDF_READER ||
        currentRoute == StudioRoutes.CLEAN_READER ||
        isFullScreenVideo

    val isSecondaryScreen = currentRoute !in primaryRoutes
    val showMiniPlayer = playbackSnapshot.currentTrack != null &&
        currentRoute != StudioRoutes.PLAYER &&
        !isImmersiveViewer

    // Hierarchical back handling: selection -> folder breadcrumbs -> secondary screen -> full-screen video
    BackHandler(enabled = selectedUris.isNotEmpty() && currentRoute == StudioRoutes.FILES) {
        mainViewModel.clearSelection()
    }
    BackHandler(enabled = selectedUris.isEmpty() && breadcrumbs.isNotEmpty() && currentRoute == StudioRoutes.FILES) {
        mainViewModel.navigateUpFolder()
    }
    if (isSecondaryScreen && currentRoute != StudioRoutes.VIEWER_INSPECTOR) {
        BackHandler { currentRoute = previousRoute }
    }
    BackHandler(enabled = isFullScreenVideo && previousRoute != StudioRoutes.PLAYER) {
        currentRoute = previousRoute
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(drawerContainerColor = MaterialTheme.colorScheme.background) {
                Column(
                    modifier = Modifier
                        .fillMaxHeight()
                        .padding(16.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp)
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.padding(vertical = 10.dp)) {
                        UserAvatarDot(userInitial, color = tokens.coral)
                        Spacer(Modifier.width(10.dp))
                        Column {
                            Text("File Studio", style = MaterialTheme.typography.titleLarge, color = tokens.ink)
                            Text(userEmail, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }
                    HorizontalDivider(color = tokens.borderColor, thickness = 2.dp)
                    Spacer(Modifier.height(6.dp))
                    NavigationDrawerItem(
                        label = { Text("Files Browser") },
                        icon = { Icon(Icons.Outlined.Folder, null) },
                        selected = currentRoute == StudioRoutes.FILES,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.FILES) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Media Player") },
                        icon = { Icon(Icons.Outlined.PlayCircle, null) },
                        selected = currentRoute == StudioRoutes.PLAYER,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.PLAYER) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Storage Analyzer") },
                        icon = { Icon(Icons.Outlined.Storage, null) },
                        selected = currentRoute == StudioRoutes.STORAGE_ANALYZER,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.STORAGE_ANALYZER) }
                    )
                    HorizontalDivider(modifier = Modifier.padding(vertical = 4.dp), color = tokens.borderColor)
                    NavigationDrawerItem(
                        label = { Text("Tools Hub") },
                        icon = { Icon(Icons.Outlined.Build, null) },
                        selected = currentRoute == StudioRoutes.TOOLS,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.TOOLS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Categories (25 Depts)") },
                        icon = { Icon(Icons.Outlined.Category, null) },
                        selected = currentRoute == StudioRoutes.CATEGORIES,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.CATEGORIES) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Conversion Center") },
                        icon = { Icon(Icons.Outlined.Transform, null) },
                        selected = currentRoute == StudioRoutes.CONVERTER,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.CONVERTER) }
                    )
                    NavigationDrawerItem(
                        label = { Text("AI File Studio") },
                        icon = { Icon(Icons.Outlined.AutoAwesome, null) },
                        selected = currentRoute == StudioRoutes.AI_ASSISTANT,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.AI_ASSISTANT) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Workspaces") },
                        icon = { Icon(Icons.Outlined.Workspaces, null) },
                        selected = currentRoute == StudioRoutes.WORKSPACES,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.WORKSPACES) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Active Jobs") },
                        icon = { Icon(Icons.Outlined.History, null) },
                        selected = currentRoute == StudioRoutes.JOBS,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.JOBS) }
                    )
                    Spacer(Modifier.weight(1f))
                    NavigationDrawerItem(
                        label = { Text("Settings") },
                        icon = { Icon(Icons.Outlined.Settings, null) },
                        selected = currentRoute == StudioRoutes.SETTINGS,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.SETTINGS) }
                    )
                    NavigationDrawerItem(
                        label = { Text("Help & Honesty") },
                        icon = { Icon(Icons.Outlined.HelpOutline, null) },
                        selected = currentRoute == StudioRoutes.HELP_ABOUT,
                        onClick = { scope.launch { drawerState.close() }; navigateTo(StudioRoutes.HELP_ABOUT) }
                    )
                }
            }
        }
    ) {
        BoxWithConstraints(modifier = Modifier.fillMaxSize()) {
            val useRail = maxWidth >= 600.dp

            Scaffold(
                contentWindowInsets = WindowInsets.safeDrawing,
                containerColor = MaterialTheme.colorScheme.background,
                snackbarHost = { SnackbarHost(snackbarHostState) },
                topBar = {
                    if (!isImmersiveViewer) {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .padding(horizontal = 8.dp, vertical = 4.dp),
                            verticalAlignment = Alignment.CenterVertically
                        ) {
                            if (isSecondaryScreen) {
                                IconButton(onClick = { currentRoute = previousRoute }) {
                                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = tokens.ink)
                                }
                            } else {
                                IconButton(
                                    onClick = { scope.launch { drawerState.open() } },
                                    modifier = Modifier.testTag("drawer_menu_button")
                                ) {
                                    Icon(Icons.Outlined.Menu, "Open navigation menu", tint = tokens.ink)
                                }
                            }
                            Text(
                                text = when (currentRoute) {
                                    StudioRoutes.FILES -> "Files"
                                    StudioRoutes.PLAYER -> "Player"
                                    StudioRoutes.TOOLS -> "Tools"
                                    StudioRoutes.MORE -> "More"
                                    StudioRoutes.STORAGE_ANALYZER -> "Storage"
                                    StudioRoutes.CATEGORIES -> "Departments"
                                    StudioRoutes.SEARCH -> "Search"
                                    StudioRoutes.CONVERTER -> "Converter"
                                    StudioRoutes.AI_ASSISTANT -> "AI Studio"
                                    StudioRoutes.WORKSPACES -> "Workspaces"
                                    StudioRoutes.JOBS -> "Jobs Queue"
                                    StudioRoutes.SETTINGS -> "Settings"
                                    StudioRoutes.HELP_ABOUT -> "Help & About"
                                    else -> "File Studio"
                                },
                                style = MaterialTheme.typography.headlineSmall,
                                color = tokens.ink,
                                modifier = Modifier.weight(1f).padding(start = 4.dp)
                            )
                            IconButton(
                                onClick = { navigateTo(StudioRoutes.SEARCH) },
                                modifier = Modifier.testTag("topbar_search_button")
                            ) {
                                Icon(Icons.Outlined.Search, "Global search", tint = tokens.ink)
                            }
                            IconButton(
                                onClick = { navigateTo(StudioRoutes.AI_ASSISTANT) },
                                modifier = Modifier.testTag("topbar_ai_button")
                            ) {
                                Icon(Icons.Outlined.AutoAwesome, "AI Studio", tint = tokens.coral)
                            }
                        }
                    }
                },
                bottomBar = {
                    if (!useRail && !isImmersiveViewer) {
                        Column {
                            if (showMiniPlayer) {
                                MiniPlayerBar(
                                    snapshot = playbackSnapshot,
                                    onOpenPlayer = { navigateTo(StudioRoutes.PLAYER) },
                                    onTogglePlayPause = { MediaPlaybackController.togglePlayPause() },
                                    onNext = { MediaPlaybackController.playNext() },
                                    onPrevious = { MediaPlaybackController.playPrevious() },
                                    onClose = { MediaPlaybackController.stopAndClear(context) }
                                )
                            }
                            HorizontalDivider(color = tokens.borderColor, thickness = 2.dp)
                            NavigationBar(containerColor = tokens.cardSurface) {
                                PrimaryTab.entries.forEach { tab ->
                                    val selected = currentRoute == tab.route
                                    NavigationBarItem(
                                        selected = selected,
                                        onClick = { navigateTo(tab.route) },
                                        icon = {
                                            Icon(
                                                imageVector = if (selected) tab.selectedIcon else tab.unselectedIcon,
                                                contentDescription = tab.label
                                            )
                                        },
                                        label = { Text(tab.label, style = MaterialTheme.typography.labelMedium) },
                                        colors = NavigationBarItemDefaults.colors(
                                            selectedIconColor = Color.White,
                                            selectedTextColor = tokens.coral,
                                            indicatorColor = tokens.coral,
                                            unselectedIconColor = tokens.ink,
                                            unselectedTextColor = tokens.mutedText
                                        ),
                                        modifier = Modifier.testTag("nav_${tab.route}")
                                    )
                                }
                            }
                        }
                    }
                }
            ) { innerPadding ->
                Row(
                    modifier = Modifier
                        .fillMaxSize()
                        .padding(if (isImmersiveViewer) PaddingValues(0.dp) else innerPadding)
                ) {
                    if (useRail && !isImmersiveViewer) {
                        NavigationRail(
                            containerColor = tokens.cardSurface,
                            modifier = Modifier.border(width = 2.dp, color = tokens.borderColor)
                        ) {
                            Spacer(Modifier.height(12.dp))
                            PrimaryTab.entries.forEach { tab ->
                                val selected = currentRoute == tab.route
                                NavigationRailItem(
                                    selected = selected,
                                    onClick = { navigateTo(tab.route) },
                                    icon = { Icon(if (selected) tab.selectedIcon else tab.unselectedIcon, tab.label) },
                                    label = { Text(tab.label) }
                                )
                            }
                        }
                    }

                    Column(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        horizontalAlignment = Alignment.CenterHorizontally
                    ) {
                        Box(
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            contentAlignment = Alignment.TopCenter
                        ) {
                            when (currentRoute) {
                                StudioRoutes.FILES -> FileManagerScreen(
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    quickFolders = quickFolders,
                                    deviceSearchQuery = deviceSearchQuery,
                                    deviceFiles = deviceFiles,
                                    isLoadingDeviceFiles = isLoadingDeviceFiles,
                                    showHiddenFiles = showHiddenFiles,
                                    storageStats = storageStats,
                                    savedRoots = savedRoots,
                                    breadcrumbs = breadcrumbs,
                                    folderEntries = folderEntries,
                                    isLoadingFolder = isLoadingFolder,
                                    folderError = folderError,
                                    sortMode = sortMode,
                                    smartCategory = smartCategory,
                                    selectedUris = selectedUris,
                                    recentFiles = recentFiles,
                                    bookmarks = bookmarks,
                                    workspaces = workspaces,
                                    defaultGridMode = preferences.defaultViewMode == DefaultViewMode.GRID.token,
                                    onRequestAllFilesAccess = requestAllFilesAccess,
                                    onOpenQuickFolder = { mainViewModel.openQuickFolder(it) },
                                    onDeviceSearchChange = { mainViewModel.setDeviceSearchQuery(it) },
                                    onToggleShowHidden = { mainViewModel.toggleShowHiddenFiles() },
                                    onRefreshDeviceFiles = { mainViewModel.refreshDeviceFiles() },
                                    onAddFolderRoot = { addFolderTreeLauncher.launch(null) },
                                    onRemoveFolderRoot = { mainViewModel.removeFolderRoot(it) },
                                    onOpenRoot = { mainViewModel.openRoot(it) },
                                    onOpenSubfolder = { mainViewModel.openSubfolder(it) },
                                    onNavigateBreadcrumb = { mainViewModel.navigateToBreadcrumb(it) },
                                    onCloseFolderView = { mainViewModel.closeFolderView() },
                                    onRefreshFolder = { mainViewModel.refreshCurrentFolder() },
                                    onSetSortMode = { mainViewModel.setSortMode(it) },
                                    onSetSmartCategory = { mainViewModel.setSmartCategory(it) },
                                    onToggleSelect = { mainViewModel.toggleSelection(it) },
                                    onSelectAllVisible = { mainViewModel.selectAllVisible(it) },
                                    onClearSelection = { mainViewModel.clearSelection() },
                                    onCreateFolder = { mainViewModel.createNewFolder(it) },
                                    onRenameEntry = { entry, newName -> mainViewModel.renameEntry(entry, newName) },
                                    onDeleteEntries = { mainViewModel.deleteEntries(it) },
                                    onCopyOrMoveEntries = { entries, root, move ->
                                        mainViewModel.copyOrMoveEntries(entries, root, move)
                                    },
                                    onCopyOrMoveToLocalPath = { entries, destPath, destLabel, move ->
                                        mainViewModel.copyOrMoveEntriesToLocalPath(entries, destPath, destLabel, move)
                                    },
                                    onCompressEntriesToZip = { entries ->
                                        pendingZipSourceUris = entries.map { it.name to Uri.parse(it.uriString) }
                                        createDocLauncher.launch("studio_archive.zip")
                                    },
                                    onOpenStorageAnalyzer = {
                                        mainViewModel.refreshStorageStats()
                                        navigateTo(StudioRoutes.STORAGE_ANALYZER)
                                    },
                                    onPickDocument = { openDocLauncher.launch(arrayOf("*/*")) },
                                    onPickPhoto = {
                                        photoPickerLauncher.launch(
                                            PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)
                                        )
                                    },
                                    onOpenUriInspect = { uri ->
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.VIEWER_INSPECTOR)
                                    },
                                    onOpenEntry = openEntrySmart,
                                    onOpenUriSmart = { uri, name, mime ->
                                        openUriSmart(uri, name, mime, false)
                                    },
                                    onPlayEntry = { entry, visible ->
                                        ensureNotificationPermissionIfNeeded()
                                        mainViewModel.playMediaFromFolder(entry, visible)
                                        navigateTo(StudioRoutes.PLAYER)
                                    },
                                    onOpenConverterForEntry = { uri ->
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.CONVERTER)
                                    },
                                    onSendEntryToAi = { uri ->
                                        pendingAttachAiUri = uri.toString()
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.AI_ASSISTANT)
                                    },
                                    onToggleFavoriteEntry = { entry ->
                                        mainViewModel.toggleFavoriteFromEntry(entry, bookmarks)
                                    },
                                    onPinUriToWorkspace = { ws, uriStr ->
                                        mainViewModel.pinActiveFileToWorkspace(ws, uriStr)
                                    },
                                    onDeleteRecent = { mainViewModel.clearRecentFile(it) },
                                    onDeleteBookmark = { mainViewModel.deleteBookmark(it) }
                                )
                                StudioRoutes.PLAYER -> PlayerScreen(
                                    stylePrefs = playerStylePrefs,
                                    onUpdateSubtitleSize = { opt -> scope.launch { playerPrefsStore.updateSubtitleSize(opt) } },
                                    onUpdateSubtitleColor = { opt -> scope.launch { playerPrefsStore.updateSubtitleColor(opt) } },
                                    onUpdateSubtitleOpacity = { alpha -> scope.launch { playerPrefsStore.updateSubtitleBgOpacity(alpha) } },
                                    onUpdateAspectRatio = { mode -> scope.launch { playerPrefsStore.updateDefaultAspectRatio(mode) } },
                                    onPickMedia = { openMediaLauncher.launch(arrayOf("audio/*", "video/*")) },
                                    onPickSubtitle = { openSubtitleLauncher.launch(arrayOf("*/*")) },
                                    onInspectCurrent = { uri ->
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.VIEWER_INSPECTOR)
                                    },
                                    onBack = { currentRoute = previousRoute }
                                )
                                StudioRoutes.PHOTO_GALLERY -> PhotoGalleryScreen(
                                    images = galleryEntries,
                                    initialIndex = galleryInitialIndex,
                                    favoriteUris = bookmarks.filter { it.favorite }.map { it.uriString }.toSet(),
                                    onBack = { currentRoute = previousRoute },
                                    onToggleFavorite = { entry -> mainViewModel.toggleFavoriteFromEntry(entry, bookmarks) },
                                    onInspect = { uri ->
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.VIEWER_INSPECTOR)
                                    },
                                    onConvert = { uri ->
                                        mainViewModel.openAndInspectUri(uri)
                                        navigateTo(StudioRoutes.CONVERTER)
                                    },
                                    onDelete = { entry ->
                                        mainViewModel.deleteEntries(listOf(entry))
                                        val remaining = galleryEntries.filterNot { it.uriString == entry.uriString }
                                        galleryEntries = remaining
                                        if (remaining.isEmpty()) currentRoute = previousRoute
                                    },
                                    onShowMessage = { mainViewModel.showBanner(it) }
                                )
                                StudioRoutes.PDF_READER -> {
                                    val pdfUri = activePdfUri
                                    if (pdfUri != null) {
                                        PdfReaderScreen(
                                            uri = pdfUri,
                                            title = activePdfTitle,
                                            onBack = { currentRoute = previousRoute },
                                            onExportPagePng = { uri, page ->
                                                pendingPdfPageExport = uri to page
                                                createDocLauncher.launch("page_${page + 1}.png")
                                            },
                                            onInspect = { uri ->
                                                mainViewModel.openAndInspectUri(uri)
                                                navigateTo(StudioRoutes.VIEWER_INSPECTOR)
                                            },
                                            onShowMessage = { mainViewModel.showBanner(it) }
                                        )
                                    } else {
                                        LaunchedEffect(Unit) { currentRoute = previousRoute }
                                    }
                                }
                                StudioRoutes.CLEAN_READER -> CleanFileReaderScreen(
                                    inspectState = inspectState,
                                    isFavorite = activeFile != null && bookmarks.any { it.uriString == activeFile.uriString && it.favorite },
                                    onBack = { currentRoute = previousRoute },
                                    onToggleFavorite = { mainViewModel.toggleBookmarkFavorite(it, bookmarks) },
                                    onOpenHexInspector = { navigateTo(StudioRoutes.VIEWER_INSPECTOR) },
                                    onOpenConverter = { navigateTo(StudioRoutes.CONVERTER) },
                                    onSendToAi = { fileName, snippet ->
                                        aiViewModel.attachTextContext(fileName, snippet)
                                        navigateTo(StudioRoutes.AI_ASSISTANT)
                                    },
                                    onSaveEditedCopy = { suggestedName, content ->
                                        pendingSaveText = content
                                        createDocLauncher.launch(suggestedName)
                                    },
                                    onExtractArchive = { uri, entry -> mainViewModel.extractArchive(uri, entry) },
                                    onShowMessage = { mainViewModel.showBanner(it) }
                                )
                                StudioRoutes.TOOLS -> ToolsHubScreen(
                                    activeJobCount = activeJobs.size,
                                    onOpenInspectorPicker = { openDocLauncher.launch(arrayOf("*/*")) },
                                    onOpenConverter = { navigateTo(StudioRoutes.CONVERTER) },
                                    onOpenCategories = { mainViewModel.selectDepartment(null); navigateTo(StudioRoutes.CATEGORIES) },
                                    onOpenAiStudio = { navigateTo(StudioRoutes.AI_ASSISTANT) },
                                    onOpenStorageAnalyzer = {
                                        mainViewModel.refreshStorageStats()
                                        navigateTo(StudioRoutes.STORAGE_ANALYZER)
                                    },
                                    onOpenWorkspaces = { navigateTo(StudioRoutes.WORKSPACES) },
                                    onOpenJobs = { navigateTo(StudioRoutes.JOBS) },
                                    onOpenSearch = { navigateTo(StudioRoutes.SEARCH) }
                                )
                                StudioRoutes.STORAGE_ANALYZER -> StorageAnalyzerScreen(
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    storageStats = storageStats,
                                    savedRootCount = savedRoots.size,
                                    scanState = scanState,
                                    onStartScan = { threshold -> mainViewModel.startStorageScan(threshold) },
                                    onCancelScan = { mainViewModel.cancelStorageScan() },
                                    onOpenFile = { uri ->
                                        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                                        openUriSmart(uri, name, context.contentResolver.getType(uri).orEmpty(), false)
                                    },
                                    onDeleteFile = { file, threshold ->
                                        mainViewModel.deleteScannedFile(file, threshold)
                                    }
                                )
                                StudioRoutes.CATEGORIES -> CategoriesScreen(
                                    selectedDepartmentId = selectedDeptId,
                                    onSelectDepartment = { mainViewModel.selectDepartment(it) }
                                )
                                StudioRoutes.MORE -> MoreHubScreen(
                                    userEmail = userEmail,
                                    activeJobCount = activeJobs.size,
                                    onOpenWorkspaces = { navigateTo(StudioRoutes.WORKSPACES) },
                                    onOpenConverter = { navigateTo(StudioRoutes.CONVERTER) },
                                    onOpenAiStudio = { navigateTo(StudioRoutes.AI_ASSISTANT) },
                                    onOpenJobs = { navigateTo(StudioRoutes.JOBS) },
                                    onOpenSearch = { navigateTo(StudioRoutes.SEARCH) },
                                    onOpenSettings = { navigateTo(StudioRoutes.SETTINGS) },
                                    onOpenHelp = { navigateTo(StudioRoutes.HELP_ABOUT) },
                                    onSignOut = onSignOut
                                )
                                StudioRoutes.VIEWER_INSPECTOR -> ViewerInspectorScreen(
                                    inspectState = inspectState,
                                    isFavorite = activeFile != null && bookmarks.any { it.uriString == activeFile.uriString && it.favorite },
                                    hasUnsavedChanges = hasUnsavedChanges,
                                    onSetDirty = { mainViewModel.setEditorDirty(it) },
                                    onBack = { currentRoute = previousRoute },
                                    onToggleFavorite = { mainViewModel.toggleBookmarkFavorite(it, bookmarks) },
                                    onOpenInPlayer = { uri, title ->
                                        ensureNotificationPermissionIfNeeded()
                                        mainViewModel.setActiveMedia(uri, title)
                                        navigateTo(StudioRoutes.PLAYER)
                                    },
                                    onOpenConverter = { navigateTo(StudioRoutes.CONVERTER) },
                                    onSaveEditedCopy = { suggestedName, content ->
                                        pendingSaveText = content
                                        createDocLauncher.launch(suggestedName)
                                    },
                                    onExtractArchive = { uri, entry -> mainViewModel.extractArchive(uri, entry) },
                                    onExportPdfPage = { uri, page ->
                                        pendingPdfPageExport = uri to page
                                        createDocLauncher.launch("page_${page + 1}.png")
                                    },
                                    onSendToAi = { fileName, snippet ->
                                        aiViewModel.attachTextContext(fileName, snippet)
                                        navigateTo(StudioRoutes.AI_ASSISTANT)
                                    },
                                    onRetryPick = { openDocLauncher.launch(arrayOf("*/*")) }
                                )
                                StudioRoutes.CONVERTER -> ConverterScreen(
                                    activeFile = activeFile,
                                    presets = presets,
                                    onPickSourceFile = { openDocLauncher.launch(arrayOf("*/*")) },
                                    onExportImage = { src, fmt, q, maxDim ->
                                        pendingImageExport = Triple(src, fmt, q to maxDim)
                                        val base = activeFile?.displayName?.substringBeforeLast('.') ?: "converted"
                                        createDocLauncher.launch("$base.$fmt")
                                    },
                                    onExportPdfToPng = { src, page ->
                                        pendingPdfPageExport = src to page
                                        createDocLauncher.launch("exported_page.png")
                                    },
                                    onExportTextToPdf = { text, title ->
                                        pendingTextToPdf = text to title
                                        createDocLauncher.launch("${title.substringBeforeLast('.')}.pdf")
                                    },
                                    onExportTextConvert = { content, mode, title ->
                                        pendingTextConvert = Triple(content, mode, title)
                                        val ext = when (mode) {
                                            "JSON -> CSV" -> "csv"
                                            "CSV -> JSON", "Format JSON", "Minify JSON" -> "json"
                                            "Markdown -> HTML" -> "html"
                                            else -> "txt"
                                        }
                                        createDocLauncher.launch("${title.substringBeforeLast('.')}.$ext")
                                    },
                                    onSavePreset = { n, cat, fmt, q, dim, strip ->
                                        mainViewModel.savePreset(n, cat, fmt, q, dim, strip)
                                    },
                                    onDeletePreset = { mainViewModel.deletePreset(it) }
                                )
                                StudioRoutes.AI_ASSISTANT -> AiAssistantScreen(
                                    aiViewModel = aiViewModel,
                                    aiConsentGranted = preferences.aiConsentGranted,
                                    savedSessions = aiSessions,
                                    onGrantAiConsent = {
                                        mainViewModel.updatePreferences(preferences.copy(aiConsentGranted = true))
                                    },
                                    onSaveSession = { title, ctx, mode, p, r, c ->
                                        mainViewModel.saveAiSessionSummary(title, ctx, mode, p, r, c)
                                    },
                                    onDeleteSession = { mainViewModel.deleteAiSession(it) }
                                )
                                StudioRoutes.WORKSPACES -> WorkspacesScreen(
                                    workspaces = workspaces,
                                    activeFile = activeFile,
                                    onCreateWorkspace = { n, c, d -> mainViewModel.createWorkspace(n, c, d) },
                                    onPinActiveFile = { ws, uri -> mainViewModel.pinActiveFileToWorkspace(ws, uri) },
                                    onDeleteWorkspace = { mainViewModel.deleteWorkspace(it) }
                                )
                                StudioRoutes.JOBS -> JobsQueueScreen(jobs = activeJobs)
                                StudioRoutes.SEARCH -> GlobalSearchScreen(
                                    recentFiles = recentFiles,
                                    hasAllFilesAccess = hasAllFilesAccess,
                                    deviceFiles = deviceFiles,
                                    onQueryDeviceFiles = { mainViewModel.setDeviceSearchQuery(it) },
                                    onOpenRecent = { uri ->
                                        val name = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
                                        openUriSmart(uri, name, context.contentResolver.getType(uri).orEmpty(), false)
                                    },
                                    onSelectDepartment = { dept -> mainViewModel.selectDepartment(dept); navigateTo(StudioRoutes.CATEGORIES) }
                                )
                                StudioRoutes.SETTINGS -> SettingsScreen(
                                    preferences = preferences,
                                    onUpdatePreferences = { mainViewModel.updatePreferences(it) },
                                    onClearRecents = { mainViewModel.clearAllRecents() }
                                )
                                StudioRoutes.HELP_ABOUT -> HelpAboutScreen()
                            }
                        }
                        if (useRail && showMiniPlayer) {
                            MiniPlayerBar(
                                snapshot = playbackSnapshot,
                                onOpenPlayer = { navigateTo(StudioRoutes.PLAYER) },
                                onTogglePlayPause = { MediaPlaybackController.togglePlayPause() },
                                onNext = { MediaPlaybackController.playNext() },
                                onPrevious = { MediaPlaybackController.playPrevious() },
                                onClose = { MediaPlaybackController.stopAndClear(context) }
                            )
                        }
                    }
                }
            }
        }
    }
}

private val MEDIA_EXTS = setOf(
    "mp3", "wav", "flac", "m4a", "ogg", "aac", "opus",
    "mp4", "mkv", "webm", "mov", "3gp", "avi", "m4v"
)

private val IMAGE_EXTS = setOf(
    "jpg", "jpeg", "png", "webp", "gif", "bmp", "heic", "heif", "avif"
)

private fun isMediaFile(mime: String, ext: String): Boolean =
    mime.startsWith("audio/") || mime.startsWith("video/") || ext.lowercase() in MEDIA_EXTS

private fun isImageFile(mime: String, ext: String): Boolean =
    mime.startsWith("image/") || ext.lowercase() in IMAGE_EXTS

private fun isPdfFile(mime: String, ext: String): Boolean =
    mime.equals("application/pdf", ignoreCase = true) || ext.equals("pdf", ignoreCase = true)

private fun singleImageEntry(uri: Uri, name: String, mime: String, ext: String): FileEntryItem =
    FileEntryItem(
        uriString = uri.toString(),
        documentId = uri.path ?: uri.toString(),
        treeUriString = "",
        name = name,
        mimeType = mime.ifBlank { "image/*" },
        extension = ext,
        sizeBytes = 0L,
        lastModifiedMillis = 0L,
        isDirectory = false
    )

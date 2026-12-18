package com.example

import android.content.Intent
import android.net.Uri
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
import androidx.compose.foundation.layout.windowInsetsPadding
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Menu
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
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
import androidx.credentials.CredentialManager
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.example.data.model.DefaultViewMode
import com.example.data.model.UserPreferences
import com.example.data.repository.attemptAutoSignIn
import com.example.data.repository.signOut
import com.example.ui.components.UserAvatarDot
import com.example.ui.navigation.PrimaryTab
import com.example.ui.navigation.StudioRoutes
import com.example.ui.screens.AiAssistantScreen
import com.example.ui.screens.AuthScreen
import com.example.ui.screens.CategoriesScreen
import com.example.ui.screens.ConverterScreen
import com.example.ui.screens.FilesScreen
import com.example.ui.screens.GlobalSearchScreen
import com.example.ui.screens.HelpAboutScreen
import com.example.ui.screens.HomeScreen
import com.example.ui.screens.JobsQueueScreen
import com.example.ui.screens.MoreHubScreen
import com.example.ui.screens.PlayerScreen
import com.example.ui.screens.SettingsScreen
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

        enableEdgeToEdge()
        handleViewIntent(intent)

        setContent {
            FileStudioRoot(incomingUri = incomingUriState.value, onConsumeIncomingUri = { incomingUriState.value = null })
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
    val scope = rememberCoroutineScope()
    val drawerState = rememberDrawerState(DrawerValue.Closed)
    val snackbarHostState = remember { SnackbarHostState() }

    var currentRoute by remember { mutableStateOf(StudioRoutes.HOME) }
    var previousRoute by remember { mutableStateOf(StudioRoutes.HOME) }

    val navigateTo: (String) -> Unit = { route ->
        if (route != currentRoute) {
            if (currentRoute in PrimaryTab.entries.map { it.route }) {
                previousRoute = currentRoute
            }
            currentRoute = route
        }
    }

    val recentFiles by mainViewModel.recentFiles.collectAsStateWithLifecycle()
    val workspacesState by mainViewModel.workspacesState.collectAsStateWithLifecycle()
    val bookmarksState by mainViewModel.bookmarksState.collectAsStateWithLifecycle()
    val aiSessionsState by mainViewModel.aiSessionsState.collectAsStateWithLifecycle()
    val presetsState by mainViewModel.presetsState.collectAsStateWithLifecycle()
    val inspectState by mainViewModel.inspectState.collectAsStateWithLifecycle()
    val activeJobs by mainViewModel.activeJobs.collectAsStateWithLifecycle()
    val selectedDeptId by mainViewModel.selectedDepartmentId.collectAsStateWithLifecycle()
    val statusBanner by mainViewModel.statusBanner.collectAsStateWithLifecycle()
    val hasUnsavedChanges by mainViewModel.editorHasUnsavedChanges.collectAsStateWithLifecycle()
    val activeMediaUri by mainViewModel.activeMediaUri.collectAsStateWithLifecycle()
    val activeMediaTitle by mainViewModel.activeMediaTitle.collectAsStateWithLifecycle()

    val workspaces = (workspacesState as? CloudState.Success)?.data.orEmpty()
    val bookmarks = (bookmarksState as? CloudState.Success)?.data.orEmpty()
    val aiSessions = (aiSessionsState as? CloudState.Success)?.data.orEmpty()
    val presets = (presetsState as? CloudState.Success)?.data.orEmpty()
    val activeFile = (inspectState as? FileInspectState.Loaded)?.file

    // Handle snackbar banners
    LaunchedEffect(statusBanner) {
        statusBanner?.let {
            snackbarHostState.showSnackbar(it)
            mainViewModel.clearBanner()
        }
    }

    // Handle ACTION_VIEW incoming URI
    LaunchedEffect(incomingUri) {
        if (incomingUri != null) {
            mainViewModel.openAndInspectUri(incomingUri, persistPermission = false)
            navigateTo(StudioRoutes.VIEWER_INSPECTOR)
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

    val openDocLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainViewModel.openAndInspectUri(uri)
            navigateTo(StudioRoutes.VIEWER_INSPECTOR)
        }
    }
    val openMediaLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenDocument()) { uri ->
        if (uri != null) {
            mainViewModel.setActiveMedia(uri, uri.lastPathSegment?.substringAfterLast('/') ?: "Media")
            navigateTo(StudioRoutes.PLAYER)
        }
    }
    val photoPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.PickVisualMedia()) { uri ->
        if (uri != null) {
            mainViewModel.openAndInspectUri(uri, persistPermission = false)
            navigateTo(StudioRoutes.VIEWER_INSPECTOR)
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
    val multiZipPickerLauncher = rememberLauncherForActivityResult(ActivityResultContracts.OpenMultipleDocuments()) { uris ->
        if (uris.isNotEmpty()) {
            pendingZipSourceUris = uris.map { (it.lastPathSegment?.substringAfterLast('/') ?: "file") to it }
            createDocLauncher.launch("studio_archive.zip")
        }
    }

    val isSecondaryScreen = currentRoute !in PrimaryTab.entries.map { it.route }
    if (isSecondaryScreen && currentRoute != StudioRoutes.VIEWER_INSPECTOR) {
        BackHandler { currentRoute = previousRoute }
    }

    ModalNavigationDrawer(
        drawerState = drawerState,
        drawerContent = {
            ModalDrawerSheet(
                drawerContainerColor = MaterialTheme.colorScheme.background
            ) {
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
                    if (currentRoute != StudioRoutes.VIEWER_INSPECTOR) {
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
                                    StudioRoutes.HOME -> "File Studio"
                                    StudioRoutes.FILES -> "Files"
                                    StudioRoutes.CATEGORIES -> "Departments"
                                    StudioRoutes.PLAYER -> "Player"
                                    StudioRoutes.MORE -> "More"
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
                    if (!useRail && currentRoute != StudioRoutes.VIEWER_INSPECTOR) {
                        Column {
                            HorizontalDivider(color = tokens.borderColor, thickness = 2.dp)
                            NavigationBar(
                                containerColor = tokens.cardSurface
                            ) {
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
                        .padding(innerPadding)
                ) {
                    if (useRail && currentRoute != StudioRoutes.VIEWER_INSPECTOR) {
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

                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .fillMaxSize()
                            .background(MaterialTheme.colorScheme.background),
                        contentAlignment = Alignment.TopCenter
                    ) {
                        when (currentRoute) {
                            StudioRoutes.HOME -> HomeScreen(
                                recentFiles = recentFiles,
                                workspaces = workspaces,
                                bookmarks = bookmarks,
                                activeJobs = activeJobs,
                                onPickFile = { openDocLauncher.launch(arrayOf("*/*")) },
                                onOpenRecent = { uri -> mainViewModel.openAndInspectUri(uri); navigateTo(StudioRoutes.VIEWER_INSPECTOR) },
                                onOpenCategories = { mainViewModel.selectDepartment(null); navigateTo(StudioRoutes.CATEGORIES) },
                                onSelectDepartment = { dept -> mainViewModel.selectDepartment(dept); navigateTo(StudioRoutes.CATEGORIES) },
                                onOpenConverter = { navigateTo(StudioRoutes.CONVERTER) },
                                onOpenAiStudio = { navigateTo(StudioRoutes.AI_ASSISTANT) },
                                onOpenWorkspaces = { navigateTo(StudioRoutes.WORKSPACES) },
                                onOpenJobs = { navigateTo(StudioRoutes.JOBS) }
                            )
                            StudioRoutes.FILES -> FilesScreen(
                                recentFiles = recentFiles,
                                bookmarks = bookmarks,
                                defaultGridMode = preferences.defaultViewMode == DefaultViewMode.GRID.token,
                                onPickDocument = { openDocLauncher.launch(arrayOf("*/*")) },
                                onPickPhoto = { photoPickerLauncher.launch(PickVisualMediaRequest(ActivityResultContracts.PickVisualMedia.ImageOnly)) },
                                onCreateZip = { multiZipPickerLauncher.launch(arrayOf("*/*")) },
                                onOpenUri = { uri -> mainViewModel.openAndInspectUri(uri); navigateTo(StudioRoutes.VIEWER_INSPECTOR) },
                                onDeleteRecent = { mainViewModel.clearRecentFile(it) },
                                onDeleteBookmark = { mainViewModel.deleteBookmark(it) }
                            )
                            StudioRoutes.CATEGORIES -> CategoriesScreen(
                                selectedDepartmentId = selectedDeptId,
                                onSelectDepartment = { mainViewModel.selectDepartment(it) }
                            )
                            StudioRoutes.PLAYER -> PlayerScreen(
                                mediaUri = activeMediaUri,
                                mediaTitle = activeMediaTitle,
                                onPickMedia = { openMediaLauncher.launch(arrayOf("audio/*", "video/*")) }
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
                                onOpenRecent = { uri -> mainViewModel.openAndInspectUri(uri); navigateTo(StudioRoutes.VIEWER_INSPECTOR) },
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
                }
            }
        }
    }
}

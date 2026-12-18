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
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.Logout
import androidx.compose.material.icons.outlined.Add
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.HelpOutline
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.PushPin
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Settings
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentFileEntity
import com.example.data.model.ActiveJob
import com.example.data.model.DefaultAiMode
import com.example.data.model.DefaultViewMode
import com.example.data.model.InspectedFile
import com.example.data.model.JobStatus
import com.example.data.model.UserPreferences
import com.example.data.model.Workspace
import com.example.data.model.WorkspaceColor
import com.example.engine.FileIntelligenceEngine
import com.example.engine.FormatRegistry
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens

@Composable
fun MoreHubScreen(
    userEmail: String,
    activeJobCount: Int,
    onOpenWorkspaces: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenJobs: () -> Unit,
    onOpenSearch: () -> Unit,
    onOpenSettings: () -> Unit,
    onOpenHelp: () -> Unit,
    onSignOut: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.yellowSoft, showShadow = true) {
                Column {
                    MemphisBadge("SIGNED IN", tokens.teal, monospace = true)
                    Spacer(Modifier.height(6.dp))
                    Text(userEmail.ifBlank { "Google Account" }, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                    Text("Workspaces, favorites, presets & AI history sync automatically.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
        }
        item {
            MoreMenuRow("Workspaces & Pins", "Organize related files across boards", Icons.Outlined.Workspaces, tokens.coralSoft, onOpenWorkspaces)
        }
        item {
            MoreMenuRow("Conversion Center", "Image, PDF, JSON, CSV & Markdown tools", Icons.Outlined.Transform, tokens.tealSoft, onOpenConverter)
        }
        item {
            MoreMenuRow("AI File Studio", "Gemini analysis, summaries & image gen", Icons.Outlined.AutoAwesome, tokens.yellowSoft, onOpenAiStudio)
        }
        item {
            MoreMenuRow("Active Jobs Queue ($activeJobCount)", "Track hashes, archives & conversions", Icons.Outlined.History, tokens.elevatedSurface, onOpenJobs)
        }
        item {
            MoreMenuRow("Global Search", "Find departments, formats & recent files", Icons.Outlined.Search, tokens.tealSoft, onOpenSearch)
        }
        item {
            MoreMenuRow("Settings", "Theme, borders, AI consent & defaults", Icons.Outlined.Settings, tokens.cardSurface, onOpenSettings)
        }
        item {
            MoreMenuRow("Help & Honesty Pledge", "Capability legend and privacy info", Icons.Outlined.HelpOutline, tokens.cardSurface, onOpenHelp)
        }
        item {
            Spacer(Modifier.height(6.dp))
            MemphisButton(
                text = "Sign out",
                onClick = onSignOut,
                containerColor = tokens.ink,
                contentColor = Color.White,
                icon = Icons.AutoMirrored.Outlined.Logout,
                testTag = "sign_out_button"
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun MoreMenuRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    color: Color,
    onClick: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(containerColor = tokens.cardSurface, onClick = onClick, contentPadding = PaddingValues(14.dp)) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            MemphisIconBox(icon, color, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
        }
    }
}

@Composable
fun WorkspacesScreen(
    workspaces: List<Workspace>,
    activeFile: InspectedFile?,
    onCreateWorkspace: (String, String, String) -> Unit,
    onPinActiveFile: (Workspace, String) -> Unit,
    onDeleteWorkspace: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var name by remember { mutableStateOf("") }
    var desc by remember { mutableStateOf("") }
    var colorToken by remember { mutableStateOf(WorkspaceColor.CORAL.token) }

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MemphisSectionHeader("New Workspace", subtitle = "Cloud-synced via Firestore")
                    OutlinedTextField(
                        value = name,
                        onValueChange = { name = it },
                        placeholder = { Text("Workspace name (e.g. App Redesign)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    OutlinedTextField(
                        value = desc,
                        onValueChange = { desc = it },
                        placeholder = { Text("Optional description") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        WorkspaceColor.entries.forEach { wc ->
                            MemphisChip(wc.label, colorToken == wc.token, { colorToken = wc.token }, selectedColor = tokens.yellow, selectedTextColor = tokens.ink)
                        }
                    }
                    MemphisButton(
                        text = "Create Workspace",
                        onClick = {
                            if (name.isNotBlank()) {
                                onCreateWorkspace(name, colorToken, desc)
                                name = ""; desc = ""
                            }
                        },
                        containerColor = tokens.coral,
                        icon = Icons.Outlined.Add,
                        testTag = "create_workspace_button"
                    )
                }
            }
        }

        if (workspaces.isEmpty()) {
            item {
                MemphisEmptyState(
                    icon = Icons.Outlined.Workspaces,
                    title = "No workspaces yet",
                    message = "Create a workspace above to pin related file URIs and organize projects."
                )
            }
        } else {
            items(workspaces, key = { it.id }) { ws ->
                val bg = when (WorkspaceColor.fromRaw(ws.colorToken)) {
                    WorkspaceColor.CORAL -> tokens.coralSoft
                    WorkspaceColor.TEAL -> tokens.tealSoft
                    WorkspaceColor.YELLOW -> tokens.yellowSoft
                    WorkspaceColor.INK -> tokens.elevatedSurface
                }
                MemphisCard(containerColor = bg) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            Column(modifier = Modifier.weight(1f)) {
                                Text(ws.name, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                if (ws.description.isNotBlank()) {
                                    Text(ws.description, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                }
                                Text("${ws.pinnedCount} pinned item(s)", style = MaterialTheme.typography.labelSmall, color = tokens.ink)
                            }
                            IconButton(onClick = { onDeleteWorkspace(ws.id) }) {
                                Icon(Icons.Outlined.DeleteOutline, "Delete workspace", tint = tokens.ink)
                            }
                        }
                        if (activeFile != null) {
                            MemphisCompactButton(
                                text = "Pin ${activeFile.displayName.take(18)}",
                                onClick = { onPinActiveFile(ws, activeFile.uriString) },
                                containerColor = tokens.cardSurface,
                                icon = Icons.Outlined.PushPin
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun JobsQueueScreen(
    jobs: List<ActiveJob>,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        item { MemphisSectionHeader("Active Jobs & History", subtitle = "Background archive, export & conversion tasks") }
        if (jobs.isEmpty()) {
            item {
                MemphisEmptyState(
                    icon = Icons.Outlined.History,
                    title = "Queue is idle",
                    message = "Run a conversion, ZIP extraction, or text export to monitor live task progress here."
                )
            }
        } else {
            items(jobs, key = { it.id }) { job ->
                val badgeColor = when (job.status) {
                    JobStatus.COMPLETED -> tokens.teal
                    JobStatus.RUNNING -> tokens.yellow
                    JobStatus.FAILED -> tokens.coral
                    JobStatus.CANCELLED -> tokens.elevatedSurface
                }
                MemphisCard(containerColor = tokens.cardSurface) {
                    Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                            Text(job.title, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            MemphisBadge(job.status.label.uppercase(), badgeColor, monospace = true)
                        }
                        Text(job.subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        if (job.status == JobStatus.RUNNING) {
                            LinearProgressIndicator(progress = { job.progress }, modifier = Modifier.fillMaxWidth())
                        }
                        if (job.errorMessage != null) {
                            Text(job.errorMessage, style = MaterialTheme.typography.labelSmall, color = tokens.coral)
                        }
                    }
                }
            }
        }
    }
}

@Composable
fun GlobalSearchScreen(
    recentFiles: List<RecentFileEntity>,
    hasAllFilesAccess: Boolean = false,
    deviceFiles: List<com.example.engine.FileEntryItem> = emptyList(),
    onQueryDeviceFiles: (String) -> Unit = {},
    onOpenRecent: (Uri) -> Unit,
    onSelectDepartment: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var query by remember { mutableStateOf("") }
    val q = query.trim().lowercase()

    val matchedDepts = remember(q) {
        if (q.isEmpty()) FormatRegistry.departments.take(5)
        else FormatRegistry.departments.filter { it.title.lowercase().contains(q) || it.summary.lowercase().contains(q) }
    }
    val matchedFormats = remember(q) {
        if (q.isEmpty()) FormatRegistry.formats.take(6)
        else FormatRegistry.formats.filter { it.extension.contains(q) || it.formatName.lowercase().contains(q) || it.mimeType.lowercase().contains(q) }
    }
    val matchedRecents = remember(q, recentFiles) {
        if (q.isEmpty()) recentFiles.take(5)
        else recentFiles.filter { it.displayName.lowercase().contains(q) || it.extension.lowercase().contains(q) }
    }
    val matchedDeviceFiles = remember(q, deviceFiles) {
        if (!hasAllFilesAccess) emptyList()
        else if (q.isEmpty()) deviceFiles.take(8)
        else deviceFiles.filter { it.name.lowercase().contains(q) || it.documentId.lowercase().contains(q) }.take(40)
    }

    Column(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp).padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = {
                query = it
                if (hasAllFilesAccess) onQueryDeviceFiles(it)
            },
            placeholder = { Text(if (hasAllFilesAccess) "Search ALL device files, formats & MIME types..." else "Search files, formats, extensions, MIME types...") },
            leadingIcon = { Icon(Icons.Outlined.Search, null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(verticalArrangement = Arrangement.spacedBy(10.dp), contentPadding = PaddingValues(bottom = 24.dp)) {
            if (matchedDeviceFiles.isNotEmpty()) {
                item { MemphisSectionHeader("Device Files (${matchedDeviceFiles.size})") }
                items(matchedDeviceFiles, key = { "dev_${it.uriString}" }) { file ->
                    MemphisCard(containerColor = tokens.yellowSoft, onClick = { onOpenRecent(Uri.parse(file.uriString)) }) {
                        Column {
                            Text(file.name, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text(file.documentId, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText, maxLines = 1)
                        }
                    }
                }
            }
            if (matchedRecents.isNotEmpty()) {
                item { MemphisSectionHeader("Recent Files") }
                items(matchedRecents, key = { it.uriString }) { r ->
                    MemphisCard(containerColor = tokens.cardSurface, onClick = { onOpenRecent(Uri.parse(r.uriString)) }) {
                        Text(r.displayName, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    }
                }
            }
            if (matchedFormats.isNotEmpty()) {
                item { MemphisSectionHeader("Formats") }
                items(matchedFormats, key = { it.extension }) { f ->
                    MemphisCard(containerColor = tokens.tealSoft, onClick = { onSelectDepartment(f.departmentId) }) {
                        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalAlignment = Alignment.CenterVertically) {
                            MemphisBadge(".${f.extension.uppercase()}", tokens.cardSurface, monospace = true)
                            Column {
                                Text(f.formatName, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                Text(f.mimeType, style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                        }
                    }
                }
            }
            if (matchedDepts.isNotEmpty()) {
                item { MemphisSectionHeader("Departments") }
                items(matchedDepts, key = { it.id }) { d ->
                    MemphisCard(containerColor = tokens.yellowSoft, onClick = { onSelectDepartment(d.id) }) {
                        Text("${d.number}. ${d.title}", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    }
                }
            }
        }
    }
}

@Composable
fun SettingsScreen(
    preferences: UserPreferences,
    onUpdatePreferences: (UserPreferences) -> Unit,
    onClearRecents: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item { MemphisSectionHeader("Appearance & Ergonomics", subtitle = "Preferences sync across devices via Firestore") }
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingToggle("Obsidian Dark Theme", "High-contrast dark canvas for media viewing", preferences.darkModeEnabled) {
                        onUpdatePreferences(preferences.copy(darkModeEnabled = it))
                    }
                    SettingToggle("Extra Bold 3dp Borders", "Boost Neo-Brutalist outline weight", preferences.highContrastBorders) {
                        onUpdatePreferences(preferences.copy(highContrastBorders = it))
                    }
                    Text("Default Files Layout", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultViewMode.entries.forEach { vm ->
                            MemphisChip(vm.label, preferences.defaultViewMode == vm.token, {
                                onUpdatePreferences(preferences.copy(defaultViewMode = vm.token))
                            }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                        }
                    }
                }
            }
        }
        item { MemphisSectionHeader("Privacy & AI Studio") }
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    SettingToggle("Cloud AI Consent", "Allow sending user-selected snippets to Gemini", preferences.aiConsentGranted) {
                        onUpdatePreferences(preferences.copy(aiConsentGranted = it))
                    }
                    SettingToggle("Strip EXIF on Export", "Remove GPS & camera metadata during image conversions", preferences.stripExifOnExport) {
                        onUpdatePreferences(preferences.copy(stripExifOnExport = it))
                    }
                    Text("Default AI Reasoning Mode", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        DefaultAiMode.entries.forEach { am ->
                            MemphisChip(am.label, preferences.defaultAiMode == am.token, {
                                onUpdatePreferences(preferences.copy(defaultAiMode = am.token))
                            }, selectedColor = tokens.yellow, selectedTextColor = tokens.ink)
                        }
                    }
                }
            }
        }
        item {
            MemphisButton(
                text = "Clear Local Recent History",
                onClick = onClearRecents,
                containerColor = tokens.coralSoft,
                contentColor = tokens.ink
            )
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun SettingToggle(
    title: String,
    subtitle: String,
    checked: Boolean,
    onCheckedChange: (Boolean) -> Unit
) {
    val tokens = LocalStudioTokens.current
    Row(
        modifier = Modifier.fillMaxWidth(),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.SpaceBetween
    ) {
        Column(modifier = Modifier.weight(1f)) {
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
            Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
        Switch(checked = checked, onCheckedChange = onCheckedChange)
    }
}

@Composable
fun HelpAboutScreen(modifier: Modifier = Modifier) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.yellowSoft, showShadow = true) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Info, null, tint = tokens.ink)
                        Spacer(Modifier.width(8.dp))
                        Text("Our Honesty Pledge", style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
                    }
                    Text(
                        "File Studio never fakes support for proprietary formats. Every entry across all 25 departments explicitly distinguishes between Full Support, Partial, View Only, Inspect Only, and Unsupported.",
                        style = MaterialTheme.typography.bodyMedium,
                        color = tokens.ink
                    )
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text("Local-First Privacy", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                    Text("• Zero broad storage permissions — uses Android SAF and Photo Picker.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    Text("• Magic-byte ID, hashes (MD5/SHA-1/SHA-256/CRC-32), entropy, hex, strings, ZIP & PDF stay on-device.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    Text("• Cloud AI features only transmit snippets or images after you explicitly consent.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    Text("• Workspaces, favorites, presets, and AI summaries sync privately under your Google account.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
            }
        }
    }
}

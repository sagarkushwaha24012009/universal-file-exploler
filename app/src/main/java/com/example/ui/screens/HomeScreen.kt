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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.GridView
import androidx.compose.material.icons.outlined.InsertDriveFile
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.RecentFileEntity
import com.example.data.model.ActiveJob
import com.example.data.model.FileBookmark
import com.example.data.model.Workspace
import com.example.data.model.WorkspaceColor
import com.example.engine.FileIntelligenceEngine
import com.example.engine.FormatRegistry
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisHeroEmblem
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens

@Composable
fun HomeScreen(
    recentFiles: List<RecentFileEntity>,
    workspaces: List<Workspace>,
    bookmarks: List<FileBookmark>,
    activeJobs: List<ActiveJob>,
    onPickFile: () -> Unit,
    onOpenRecent: (Uri) -> Unit,
    onOpenCategories: () -> Unit,
    onSelectDepartment: (String) -> Unit,
    onOpenConverter: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenJobs: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val favCount = bookmarks.count { it.favorite }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(16.dp)
    ) {
        // Hero Banner Card
        item {
            MemphisCard(
                containerColor = tokens.yellowSoft,
                showShadow = true,
                contentPadding = PaddingValues(18.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Column(modifier = Modifier.weight(1f)) {
                        MemphisBadge(
                            text = "25 DEPARTMENTS",
                            containerColor = tokens.coral,
                            contentColor = Color.White,
                            monospace = true
                        )
                        Spacer(Modifier.height(10.dp))
                        Text(
                            text = "Universal File Studio",
                            style = MaterialTheme.typography.headlineMedium,
                            color = tokens.ink
                        )
                        Spacer(Modifier.height(4.dp))
                        Text(
                            text = "Open any file via Android SAF for magic-byte ID, viewers, hashes, archives & conversions.",
                            style = MaterialTheme.typography.bodySmall,
                            color = tokens.ink
                        )
                        Spacer(Modifier.height(12.dp))
                        MemphisButton(
                            text = "Open File",
                            onClick = onPickFile,
                            containerColor = tokens.coral,
                            icon = Icons.Outlined.FolderOpen,
                            testTag = "home_open_file_button"
                        )
                    }
                    Spacer(Modifier.width(12.dp))
                    MemphisHeroEmblem(modifier = Modifier.size(96.dp))
                }
            }
        }

        // Quick Actions Row
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                QuickActionTile(
                    title = "Convert",
                    subtitle = "Local",
                    icon = Icons.Outlined.Transform,
                    color = tokens.teal,
                    onClick = onOpenConverter,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "AI Studio",
                    subtitle = "Gemini",
                    icon = Icons.Outlined.AutoAwesome,
                    color = tokens.yellow,
                    onClick = onOpenAiStudio,
                    modifier = Modifier.weight(1f)
                )
                QuickActionTile(
                    title = "Inspect",
                    subtitle = "Hex/Hash",
                    icon = Icons.Outlined.Security,
                    color = tokens.coralSoft,
                    onClick = onPickFile,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Honest Studio Snapshot Card
        item {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                StatPillCard(
                    label = "Formats",
                    value = "${FormatRegistry.formats.size}+",
                    color = tokens.cardSurface,
                    onClick = onOpenCategories,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Favorites",
                    value = "$favCount",
                    color = tokens.tealSoft,
                    onClick = onOpenWorkspaces,
                    modifier = Modifier.weight(1f)
                )
                StatPillCard(
                    label = "Jobs",
                    value = "${activeJobs.size}",
                    color = tokens.yellowSoft,
                    onClick = onOpenJobs,
                    modifier = Modifier.weight(1f)
                )
            }
        }

        // Quick Categories Strip
        item {
            MemphisSectionHeader(
                title = "Browse Departments",
                subtitle = "Honest 8-capability matrix per format"
            )
            Spacer(Modifier.height(10.dp))
            LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                items(FormatRegistry.departments.take(10), key = { it.id }) { dept ->
                    val chipColor = when (dept.accentToken) {
                        "CORAL" -> tokens.coralSoft
                        "TEAL" -> tokens.tealSoft
                        "YELLOW" -> tokens.yellowSoft
                        else -> tokens.elevatedSurface
                    }
                    MemphisCard(
                        containerColor = chipColor,
                        contentPadding = PaddingValues(horizontal = 14.dp, vertical = 12.dp),
                        onClick = { onSelectDepartment(dept.id) },
                        modifier = Modifier.width(164.dp)
                    ) {
                        Column {
                            MemphisBadge(
                                text = "DEPT ${dept.number.toString().padStart(2, '0')}",
                                containerColor = tokens.cardSurface,
                                monospace = true
                            )
                            Spacer(Modifier.height(8.dp))
                            Text(
                                text = dept.title,
                                style = MaterialTheme.typography.titleSmall,
                                color = tokens.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                            Text(
                                text = dept.sampleExtensions.joinToString(" • ") { ".$it" },
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis
                            )
                        }
                    }
                }
            }
        }

        // Recent Files Section
        item {
            MemphisSectionHeader(
                title = "Recent Files",
                subtitle = "Cached locally from your SAF picks"
            )
            Spacer(Modifier.height(10.dp))
            if (recentFiles.isEmpty()) {
                MemphisEmptyState(
                    icon = Icons.Outlined.InsertDriveFile,
                    title = "No files inspected yet",
                    message = "Pick any image, PDF, audio, video, ZIP, JSON, CSV, or code file to launch the universal studio.",
                    actionLabel = "Pick First File",
                    onAction = onPickFile
                )
            } else {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    recentFiles.take(5).forEach { file ->
                        MemphisCard(
                            containerColor = tokens.cardSurface,
                            contentPadding = PaddingValues(12.dp),
                            onClick = { onOpenRecent(Uri.parse(file.uriString)) }
                        ) {
                            Row(verticalAlignment = Alignment.CenterVertically) {
                                MemphisIconBox(
                                    icon = Icons.Outlined.InsertDriveFile,
                                    containerColor = tokens.tealSoft,
                                    size = 42.dp
                                )
                                Spacer(Modifier.width(12.dp))
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(
                                        text = file.displayName,
                                        style = MaterialTheme.typography.titleSmall,
                                        color = tokens.ink,
                                        maxLines = 1,
                                        overflow = TextOverflow.Ellipsis
                                    )
                                    Text(
                                        text = "${file.extension.uppercase().ifBlank { "BIN" }} • ${FileIntelligenceEngine.formatBytes(file.sizeBytes)}",
                                        style = MaterialTheme.typography.labelSmall,
                                        color = tokens.mutedText
                                    )
                                }
                                MemphisBadge(
                                    text = file.departmentId.uppercase(),
                                    containerColor = tokens.yellowSoft,
                                    monospace = true
                                )
                            }
                        }
                    }
                }
            }
        }

        // Pinned Workspaces
        item {
            MemphisSectionHeader(
                title = "Cloud Workspaces",
                subtitle = "Synced across devices via Firestore"
            )
            Spacer(Modifier.height(10.dp))
            if (workspaces.isEmpty()) {
                MemphisCard(
                    containerColor = tokens.cardSurface,
                    onClick = onOpenWorkspaces
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(Icons.Outlined.Workspaces, tokens.yellow, size = 42.dp)
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Text("Create your first workspace", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text("Group related files, URIs, and notes into color-coded boards.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                    }
                }
            } else {
                LazyRow(horizontalArrangement = Arrangement.spacedBy(10.dp)) {
                    items(workspaces, key = { it.id }) { ws ->
                        val bg = when (WorkspaceColor.fromRaw(ws.colorToken)) {
                            WorkspaceColor.CORAL -> tokens.coralSoft
                            WorkspaceColor.TEAL -> tokens.tealSoft
                            WorkspaceColor.YELLOW -> tokens.yellowSoft
                            WorkspaceColor.INK -> tokens.elevatedSurface
                        }
                        MemphisCard(
                            containerColor = bg,
                            onClick = onOpenWorkspaces,
                            modifier = Modifier.width(180.dp)
                        ) {
                            Column {
                                MemphisIconBox(Icons.Outlined.GridView, tokens.cardSurface, size = 34.dp, iconSize = 18.dp)
                                Spacer(Modifier.height(8.dp))
                                Text(ws.name, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                Text("${ws.pinnedCount} pinned", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                            }
                        }
                    }
                }
            }
            Spacer(Modifier.height(24.dp))
        }
    }
}

@Composable
private fun QuickActionTile(
    title: String,
    subtitle: String,
    icon: androidx.compose.ui.graphics.vector.ImageVector,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier,
        containerColor = color,
        contentPadding = PaddingValues(12.dp),
        showShadow = true,
        shadowOffset = 3.dp,
        onClick = onClick
    ) {
        Column(horizontalAlignment = Alignment.Start) {
            MemphisIconBox(icon, tokens.cardSurface, size = 36.dp, iconSize = 18.dp)
            Spacer(Modifier.height(8.dp))
            Text(title, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1)
            Text(subtitle, style = MaterialTheme.typography.labelSmall, color = tokens.ink)
        }
    }
}

@Composable
private fun StatPillCard(
    label: String,
    value: String,
    color: Color,
    onClick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        modifier = modifier,
        containerColor = color,
        contentPadding = PaddingValues(12.dp),
        onClick = onClick
    ) {
        Column {
            Text(value, style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
            Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        }
    }
}

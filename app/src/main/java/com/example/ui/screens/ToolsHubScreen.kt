package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.KeyboardArrowRight
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.History
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Security
import androidx.compose.material.icons.outlined.Storage
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Workspaces
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.unit.dp
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens

@Composable
fun ToolsHubScreen(
    activeJobCount: Int,
    onOpenInspectorPicker: () -> Unit,
    onOpenConverter: () -> Unit,
    onOpenCategories: () -> Unit,
    onOpenAiStudio: () -> Unit,
    onOpenStorageAnalyzer: () -> Unit,
    onOpenWorkspaces: () -> Unit,
    onOpenJobs: () -> Unit,
    onOpenSearch: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.tealSoft, showShadow = true) {
                Column {
                    MemphisBadge("EXTRA TOOLS", tokens.yellow, monospace = true)
                    Spacer(Modifier.height(6.dp))
                    Text("Studio Toolkit", style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
                    Text(
                        "Inspect bytes & hashes, convert formats locally, browse 25 file departments, or analyze files with AI.",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.ink
                    )
                }
            }
        }

        item { MemphisSectionHeader("Power Utilities") }

        item {
            ToolHubRow(
                title = "Security & Hex Inspector",
                subtitle = "Magic-byte detection, SHA-256 hash, hex dump, EXIF & strings",
                icon = Icons.Outlined.Security,
                accentColor = tokens.coralSoft,
                tag = "LOCAL",
                testTag = "tool_inspector",
                onClick = onOpenInspectorPicker
            )
        }
        item {
            ToolHubRow(
                title = "Conversion Center",
                subtitle = "Image resize/format, PDF export, JSON/CSV/Markdown transforms",
                icon = Icons.Outlined.Transform,
                accentColor = tokens.tealSoft,
                tag = "LOCAL",
                testTag = "tool_converter",
                onClick = onOpenConverter
            )
        }
        item {
            ToolHubRow(
                title = "Storage Analyzer",
                subtitle = "Live StatFs breakdown, large files & SHA-256 duplicate finder",
                icon = Icons.Outlined.Storage,
                accentColor = tokens.yellowSoft,
                tag = "SAF",
                testTag = "tool_storage_analyzer",
                onClick = onOpenStorageAnalyzer
            )
        }
        item {
            ToolHubRow(
                title = "25-Department Format Matrix",
                subtitle = "Honest capability ledger across 25 file categories",
                icon = Icons.Outlined.Category,
                accentColor = tokens.cardSurface,
                tag = "MATRIX",
                testTag = "tool_categories",
                onClick = onOpenCategories
            )
        }

        item {
            Spacer(Modifier.height(4.dp))
            MemphisSectionHeader("Cloud & Intelligence")
        }

        item {
            ToolHubRow(
                title = "AI File Studio",
                subtitle = "Summaries, Q&A, structured JSON & image generation (opt-in)",
                icon = Icons.Outlined.AutoAwesome,
                accentColor = tokens.yellowSoft,
                tag = "AI",
                testTag = "tool_ai_studio",
                onClick = onOpenAiStudio
            )
        }
        item {
            ToolHubRow(
                title = "Workspaces & Pins",
                subtitle = "Organize pinned files into synced boards",
                icon = Icons.Outlined.Workspaces,
                accentColor = tokens.coralSoft,
                tag = "SYNC",
                testTag = "tool_workspaces",
                onClick = onOpenWorkspaces
            )
        }
        item {
            ToolHubRow(
                title = "Active Jobs Queue ($activeJobCount)",
                subtitle = "Monitor conversions, file ops & archives",
                icon = Icons.Outlined.History,
                accentColor = tokens.elevatedSurface,
                tag = "$activeJobCount",
                testTag = "tool_jobs",
                onClick = onOpenJobs
            )
        }
        item {
            ToolHubRow(
                title = "Global Search",
                subtitle = "Search recent files, formats & departments",
                icon = Icons.Outlined.Search,
                accentColor = tokens.tealSoft,
                tag = "FIND",
                testTag = "tool_search",
                onClick = onOpenSearch
            )
        }
    }
}

@Composable
private fun ToolHubRow(
    title: String,
    subtitle: String,
    icon: ImageVector,
    accentColor: Color,
    tag: String,
    testTag: String,
    onClick: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        containerColor = accentColor,
        contentPadding = PaddingValues(14.dp),
        onClick = onClick,
        modifier = Modifier.testTag(testTag)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            MemphisIconBox(icon = icon, containerColor = tokens.cardSurface, size = 44.dp)
            Spacer(Modifier.width(12.dp))
            Column(modifier = Modifier.weight(1f)) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text(title, style = MaterialTheme.typography.titleMedium, color = tokens.ink, modifier = Modifier.weight(1f, fill = false))
                    MemphisBadge(tag, tokens.yellow, monospace = true)
                }
                Spacer(Modifier.height(2.dp))
                Text(subtitle, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
            Icon(Icons.AutoMirrored.Outlined.KeyboardArrowRight, contentDescription = null, tint = tokens.ink)
        }
    }
}

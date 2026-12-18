package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ExperimentalLayoutApi
import androidx.compose.foundation.layout.FlowRow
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
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.Category
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.FileCapability
import com.example.data.model.FormatEntry
import com.example.data.model.SupportLevel
import com.example.engine.FormatRegistry
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisIconBox
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.theme.StatusFull
import com.example.ui.theme.StatusPartial
import com.example.ui.theme.StatusReadOnly
import com.example.ui.theme.StatusUnsupported

@Composable
fun CategoriesScreen(
    selectedDepartmentId: String?,
    onSelectDepartment: (String?) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var query by remember { mutableStateOf("") }

    if (selectedDepartmentId != null) {
        FormatMatrixView(
            departmentId = selectedDepartmentId,
            onBack = { onSelectDepartment(null) },
            modifier = modifier
        )
        return
    }

    val filtered = remember(query) {
        val q = query.trim().lowercase()
        if (q.isEmpty()) FormatRegistry.departments
        else FormatRegistry.departments.filter {
            it.title.lowercase().contains(q) ||
                it.summary.lowercase().contains(q) ||
                it.sampleExtensions.any { ext -> ext.contains(q) }
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .padding(horizontal = 16.dp)
    ) {
        Spacer(Modifier.height(8.dp))
        OutlinedTextField(
            value = query,
            onValueChange = { query = it },
            placeholder = { Text("Search 25 departments or extension (e.g. pdf, elf, zip)") },
            leadingIcon = { Icon(Icons.Outlined.Search, contentDescription = null) },
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        Spacer(Modifier.height(12.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(10.dp)
        ) {
            item {
                MemphisSectionHeader(
                    title = "All 25 File Departments",
                    subtitle = "Tap any department to inspect its honest 8-capability matrix"
                )
            }
            items(filtered, key = { it.id }) { dept ->
                val accent = when (dept.accentToken) {
                    "CORAL" -> tokens.coralSoft
                    "TEAL" -> tokens.tealSoft
                    "YELLOW" -> tokens.yellowSoft
                    else -> tokens.elevatedSurface
                }
                val formatCount = FormatRegistry.formatsForDepartment(dept.id).size
                MemphisCard(
                    containerColor = tokens.cardSurface,
                    contentPadding = PaddingValues(14.dp),
                    onClick = { onSelectDepartment(dept.id) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        MemphisIconBox(
                            icon = Icons.Outlined.Category,
                            containerColor = accent,
                            size = 46.dp
                        )
                        Spacer(Modifier.width(12.dp))
                        Column(modifier = Modifier.weight(1f)) {
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(6.dp)
                            ) {
                                MemphisBadge(
                                    text = "#${dept.number.toString().padStart(2, '0')}",
                                    containerColor = accent,
                                    monospace = true
                                )
                                Text(
                                    text = dept.title,
                                    style = MaterialTheme.typography.titleSmall,
                                    color = tokens.ink
                                )
                            }
                            Spacer(Modifier.height(4.dp))
                            Text(
                                text = dept.summary,
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        MemphisBadge(
                            text = if (formatCount > 0) "$formatCount fmt" else "ID",
                            containerColor = tokens.yellowSoft,
                            monospace = true
                        )
                    }
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatMatrixView(
    departmentId: String,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val dept = FormatRegistry.findDepartment(departmentId)
    val formats = FormatRegistry.formatsForDepartment(departmentId)

    androidx.activity.compose.BackHandler { onBack() }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .padding(horizontal = 16.dp)
    ) {
        Row(verticalAlignment = Alignment.CenterVertically) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back to departments", tint = tokens.ink)
            }
            Column {
                Text(dept.title, style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
                Text("Department ${dept.number} • Honest Capability Matrix", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
            }
        }
        Spacer(Modifier.height(10.dp))
        LazyColumn(
            contentPadding = PaddingValues(bottom = 24.dp),
            verticalArrangement = Arrangement.spacedBy(12.dp)
        ) {
            if (formats.isEmpty()) {
                item {
                    MemphisCard(containerColor = tokens.yellowSoft) {
                        Column {
                            Text("Inspection-first department", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                            Spacer(Modifier.height(4.dp))
                            Text(
                                "Files in ${dept.title} (${dept.sampleExtensions.joinToString(", ") { ".$it" }}) currently support magic-byte identification, size/MIME metadata, MD5/SHA-1/SHA-256/CRC-32 hashing, entropy, hex dump, and printable strings. Specialized rendering or editing is honestly marked unsupported.",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.ink
                            )
                        }
                    }
                }
            } else {
                items(formats, key = { it.extension }) { fmt ->
                    FormatMatrixCard(fmt)
                }
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun FormatMatrixCard(format: FormatEntry) {
    val tokens = LocalStudioTokens.current
    MemphisCard(
        containerColor = tokens.cardSurface,
        showShadow = true,
        shadowOffset = 3.dp
    ) {
        Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                    MemphisBadge(
                        text = ".${format.extension.uppercase()}",
                        containerColor = tokens.coral,
                        contentColor = Color.White,
                        monospace = true
                    )
                    Text(format.formatName, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                }
            }
            Text(
                text = "MIME: ${format.mimeType}  •  Magic: ${format.magicSignatureHex}",
                style = MaterialTheme.typography.labelSmall,
                color = tokens.mutedText
            )
            FlowRow(
                horizontalArrangement = Arrangement.spacedBy(6.dp),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                FileCapability.entries.forEach { cap ->
                    val level = format.supports(cap)
                    val bg = when (level) {
                        SupportLevel.FULL -> StatusFull
                        SupportLevel.PARTIAL -> StatusPartial
                        SupportLevel.VIEW_ONLY -> StatusReadOnly
                        SupportLevel.INSPECT_ONLY -> tokens.ink
                        SupportLevel.UNSUPPORTED -> StatusUnsupported
                    }
                    MemphisBadge(
                        text = "${cap.shortLabel}: ${level.label.take(4).uppercase()}",
                        containerColor = bg,
                        contentColor = Color.White,
                        monospace = true
                    )
                }
            }
            if (format.honestyNote.isNotBlank()) {
                Text(
                    text = format.honestyNote,
                    style = MaterialTheme.typography.bodySmall,
                    color = tokens.ink
                )
            }
        }
    }
}

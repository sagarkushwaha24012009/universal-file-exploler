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
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.BookmarkAdd
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Switch
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.data.model.ConversionPreset
import com.example.data.model.InspectedFile
import com.example.data.model.ViewerKind
import com.example.engine.FormatRegistry
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.components.MemphisUnsupportedBanner
import com.example.ui.theme.LocalStudioTokens

@Composable
fun ConverterScreen(
    activeFile: InspectedFile?,
    presets: List<ConversionPreset>,
    onPickSourceFile: () -> Unit,
    onExportImage: (Uri, String, Int, Int) -> Unit,
    onExportPdfToPng: (Uri, Int) -> Unit,
    onExportTextToPdf: (String, String) -> Unit,
    onExportTextConvert: (String, String, String) -> Unit,
    onSavePreset: (String, String, String, Int, Int, Boolean) -> Unit,
    onDeletePreset: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var targetImageFormat by remember { mutableStateOf("webp") }
    var quality by remember { mutableIntStateOf(82) }
    var maxDim by remember { mutableIntStateOf(1920) }
    var stripMeta by remember { mutableStateOf(true) }
    var presetName by remember { mutableStateOf("") }

    LazyColumn(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        item {
            MemphisSectionHeader(
                title = "Local Conversion Center",
                subtitle = "100% on-device conversions via Android encoders & PdfDocument"
            )
        }

        if (activeFile == null) {
            item {
                MemphisEmptyState(
                    icon = Icons.Outlined.Transform,
                    title = "Select a source file",
                    message = "Supported real conversions: Images (PNG/JPG/WebP/PDF), PDF->PNG, Text/MD->PDF, Markdown->HTML, JSON<->CSV.",
                    actionLabel = "Pick File to Convert",
                    onAction = onPickSourceFile
                )
            }
        } else {
            val viewerKind = FormatRegistry.chooseViewerKind(activeFile.extension, activeFile.magicResult.detectedMimeType)
            item {
                MemphisCard(containerColor = tokens.yellowSoft) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Column(modifier = Modifier.weight(1f)) {
                            MemphisBadge(
                                text = activeFile.extension.uppercase().ifBlank { "BIN" },
                                containerColor = tokens.coral,
                                contentColor = Color.White,
                                monospace = true
                            )
                            Spacer(Modifier.height(6.dp))
                            Text(activeFile.displayName, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                            Text(activeFile.magicResult.detectedLabel, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                        }
                        MemphisCompactButton(
                            text = "Change",
                            onClick = onPickSourceFile,
                            icon = Icons.Outlined.FolderOpen
                        )
                    }
                }
            }

            when (viewerKind) {
                ViewerKind.IMAGE -> {
                    item {
                        MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                                Text("Output Format", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf("webp", "jpg", "png", "pdf").forEach { fmt ->
                                        MemphisChip(
                                            label = fmt.uppercase(),
                                            selected = targetImageFormat == fmt,
                                            onClick = { targetImageFormat = fmt },
                                            selectedColor = tokens.teal,
                                            selectedTextColor = tokens.ink
                                        )
                                    }
                                }
                                Text("Quality: $quality%", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                Slider(
                                    value = quality.toFloat(),
                                    onValueChange = { quality = it.toInt() },
                                    valueRange = 20f..100f
                                )
                                Text("Max Dimension", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                                Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    listOf(0 to "Orig", 1024 to "1024", 1920 to "1920", 2560 to "2560").forEach { (px, label) ->
                                        MemphisChip(
                                            label = label,
                                            selected = maxDim == px,
                                            onClick = { maxDim = px },
                                            selectedColor = tokens.yellow,
                                            selectedTextColor = tokens.ink
                                        )
                                    }
                                }
                                Row(
                                    modifier = Modifier.fillMaxWidth(),
                                    horizontalArrangement = Arrangement.SpaceBetween,
                                    verticalAlignment = Alignment.CenterVertically
                                ) {
                                    Text("Strip EXIF metadata (re-encode)", style = MaterialTheme.typography.bodySmall, color = tokens.ink)
                                    Switch(checked = stripMeta, onCheckedChange = { stripMeta = it })
                                }
                                MemphisButton(
                                    text = "Convert & Save ${targetImageFormat.uppercase()}",
                                    onClick = {
                                        onExportImage(Uri.parse(activeFile.uriString), targetImageFormat, quality, maxDim)
                                    },
                                    containerColor = tokens.coral,
                                    icon = Icons.Outlined.Transform,
                                    testTag = "convert_image_button"
                                )
                            }
                        }
                    }
                }
                ViewerKind.PDF -> {
                    item {
                        MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("PDF Export", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                Text("Render page 1 of ${activeFile.pdfPageCount.coerceAtLeast(1)} to a high-res PNG image locally.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                MemphisButton(
                                    text = "Export Page 1 as PNG",
                                    onClick = { onExportPdfToPng(Uri.parse(activeFile.uriString), 0) },
                                    containerColor = tokens.coral
                                )
                            }
                        }
                    }
                }
                ViewerKind.TEXT_CODE -> {
                    item {
                        MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                            Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                                Text("Document & Data Conversions", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                                MemphisButton(
                                    text = "Export as PDF Document",
                                    onClick = { onExportTextToPdf(activeFile.textContent, activeFile.displayName) },
                                    containerColor = tokens.coral
                                )
                                when (activeFile.extension.lowercase()) {
                                    "json" -> {
                                        MemphisButton("Convert JSON -> CSV", { onExportTextConvert(activeFile.textContent, "JSON -> CSV", activeFile.displayName) }, containerColor = tokens.teal, contentColor = tokens.ink)
                                        MemphisButton("Pretty-Print JSON", { onExportTextConvert(activeFile.textContent, "Format JSON", activeFile.displayName) }, containerColor = tokens.yellow, contentColor = tokens.ink)
                                    }
                                    "csv" -> {
                                        MemphisButton("Convert CSV -> JSON", { onExportTextConvert(activeFile.textContent, "CSV -> JSON", activeFile.displayName) }, containerColor = tokens.teal, contentColor = tokens.ink)
                                    }
                                    "md" -> {
                                        MemphisButton("Export Markdown -> HTML", { onExportTextConvert(activeFile.textContent, "Markdown -> HTML", activeFile.displayName) }, containerColor = tokens.teal, contentColor = tokens.ink)
                                    }
                                }
                            }
                        }
                    }
                }
                else -> {
                    item {
                        MemphisUnsupportedBanner(
                            title = "Conversion unavailable for .${activeFile.extension.ifBlank { "bin" }}",
                            explanation = "File Studio honestly restricts conversions to formats supported natively on-device (images, PDFs, text, Markdown, JSON, CSV). Proprietary formats remain inspect-only."
                        )
                    }
                }
            }
        }

        // Save Preset Card (Cloud Firestore)
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    MemphisSectionHeader("Save Conversion Preset", subtitle = "Synced with your Google account")
                    OutlinedTextField(
                        value = presetName,
                        onValueChange = { presetName = it },
                        placeholder = { Text("Preset name (e.g. WebP Blog 80%)") },
                        singleLine = true,
                        modifier = Modifier.fillMaxWidth()
                    )
                    MemphisCompactButton(
                        text = "Save Preset",
                        onClick = {
                            if (presetName.isNotBlank()) {
                                onSavePreset(presetName, "Images", targetImageFormat, quality, maxDim, stripMeta)
                                presetName = ""
                            }
                        },
                        containerColor = tokens.teal,
                        icon = Icons.Outlined.BookmarkAdd
                    )
                }
            }
        }

        if (presets.isNotEmpty()) {
            item {
                MemphisSectionHeader("Saved Presets (${presets.size})")
            }
            items(presets, key = { it.id }) { preset ->
                MemphisCard(
                    containerColor = tokens.cardSurface,
                    contentPadding = PaddingValues(12.dp),
                    onClick = {
                        targetImageFormat = preset.targetFormat
                        quality = preset.quality.toInt()
                        maxDim = preset.maxDimensionPx.toInt()
                        stripMeta = preset.stripMetadata
                    }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(preset.name, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                            Text("${preset.targetFormat.uppercase()} • Q${preset.quality} • Max ${preset.maxDimensionPx}px", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                        }
                        IconButton(onClick = { onDeletePreset(preset.id) }) {
                            Icon(Icons.Outlined.DeleteOutline, "Delete preset", tint = tokens.mutedText)
                        }
                    }
                }
            }
        }

        item { Spacer(Modifier.height(24.dp)) }
    }
}

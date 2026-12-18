package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import androidx.activity.compose.BackHandler
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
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
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.ChevronLeft
import androidx.compose.material.icons.outlined.ChevronRight
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Star
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.WarningAmber
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.model.InspectedFile
import com.example.data.model.ViewerKind
import com.example.engine.FileConverterEngine
import com.example.engine.FileIntelligenceEngine
import com.example.engine.FormatRegistry
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisLoadingCard
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.components.MemphisUnsupportedBanner
import com.example.ui.theme.AlertBannerRed
import com.example.ui.theme.CheckerDark
import com.example.ui.theme.CheckerLight
import com.example.ui.theme.JetBrainsMonoFont
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.theme.ObsidianBg
import com.example.ui.viewmodel.FileInspectState
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

private enum class InspectorTab(val label: String) {
    VIEWER("View"),
    METADATA("Meta & Hash"),
    HEX("Hex"),
    STRINGS("Strings")
}

@Composable
fun ViewerInspectorScreen(
    inspectState: FileInspectState,
    isFavorite: Boolean,
    hasUnsavedChanges: Boolean,
    onSetDirty: (Boolean) -> Unit,
    onBack: () -> Unit,
    onToggleFavorite: (InspectedFile) -> Unit,
    onOpenInPlayer: (Uri, String) -> Unit,
    onOpenConverter: () -> Unit,
    onSaveEditedCopy: (String, String) -> Unit,
    onExtractArchive: (Uri, String?) -> Unit,
    onExportPdfPage: (Uri, Int) -> Unit,
    onSendToAi: (String, String) -> Unit,
    onRetryPick: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var showUnsavedDialog by remember { mutableStateOf(false) }

    val handleBack: () -> Unit = {
        if (hasUnsavedChanges) showUnsavedDialog = true else onBack()
    }
    BackHandler { handleBack() }

    if (showUnsavedDialog) {
        AlertDialog(
            onDismissRequest = { showUnsavedDialog = false },
            title = { Text("Unsaved edits", style = MaterialTheme.typography.titleLarge) },
            text = { Text("You have unsaved changes in the text editor. Leave without saving a copy?") },
            confirmButton = {
                TextButton(onClick = {
                    showUnsavedDialog = false
                    onSetDirty(false)
                    onBack()
                }) { Text("Discard") }
            },
            dismissButton = {
                TextButton(onClick = { showUnsavedDialog = false }) { Text("Keep Editing") }
            }
        )
    }

    when (inspectState) {
        is FileInspectState.Idle -> {
            Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                MemphisUnsupportedBanner(
                    title = "No active file selected",
                    explanation = "Pick a file from Home or Files to open it inside the Universal Viewer & Inspector."
                )
                Spacer(Modifier.height(12.dp))
                MemphisButton("Pick File", onRetryPick, containerColor = tokens.coral)
            }
        }
        is FileInspectState.Loading -> {
            Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                MemphisLoadingCard(
                    title = "Analyzing ${inspectState.fileName}",
                    subtitle = "Reading magic bytes, computing SHA-256/MD5/CRC-32, entropy & metadata..."
                )
            }
        }
        is FileInspectState.Error -> {
            Column(modifier = modifier.fillMaxSize().padding(16.dp), verticalArrangement = Arrangement.Center) {
                MemphisErrorCard(
                    message = inspectState.message,
                    retryLabel = "Pick Another File",
                    onRetry = onRetryPick
                )
            }
        }
        is FileInspectState.Loaded -> {
            LoadedInspectorContent(
                file = inspectState.file,
                isFavorite = isFavorite,
                onBack = handleBack,
                onToggleFavorite = { onToggleFavorite(inspectState.file) },
                onSetDirty = onSetDirty,
                onOpenInPlayer = onOpenInPlayer,
                onOpenConverter = onOpenConverter,
                onSaveEditedCopy = onSaveEditedCopy,
                onExtractArchive = onExtractArchive,
                onExportPdfPage = onExportPdfPage,
                onSendToAi = onSendToAi,
                modifier = modifier
            )
        }
    }
}

@Composable
private fun LoadedInspectorContent(
    file: InspectedFile,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: () -> Unit,
    onSetDirty: (Boolean) -> Unit,
    onOpenInPlayer: (Uri, String) -> Unit,
    onOpenConverter: () -> Unit,
    onSaveEditedCopy: (String, String) -> Unit,
    onExtractArchive: (Uri, String?) -> Unit,
    onExportPdfPage: (Uri, Int) -> Unit,
    onSendToAi: (String, String) -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    var activeTab by remember(file.uriString) { mutableStateOf(InspectorTab.VIEWER) }
    val viewerKind = remember(file) {
        FormatRegistry.chooseViewerKind(file.extension, file.magicResult.detectedMimeType)
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 960.dp)
            .padding(horizontal = 12.dp)
    ) {
        // Header bar
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically
        ) {
            IconButton(onClick = onBack) {
                Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = tokens.ink)
            }
            Column(modifier = Modifier.weight(1f)) {
                Text(
                    text = file.displayName,
                    style = MaterialTheme.typography.titleMedium,
                    color = tokens.ink,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
                Text(
                    text = "${file.magicResult.detectedLabel} • ${FileIntelligenceEngine.formatBytes(file.sizeBytes)}",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.mutedText,
                    maxLines = 1,
                    overflow = TextOverflow.Ellipsis
                )
            }
            IconButton(onClick = onToggleFavorite) {
                Icon(
                    imageVector = if (isFavorite) Icons.Outlined.Star else Icons.Outlined.StarBorder,
                    contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                    tint = if (isFavorite) tokens.yellow else tokens.ink
                )
            }
        }

        // Magic byte mismatch alert
        if (!file.magicResult.matchesExtension && file.magicResult.mismatchWarning != null) {
            Spacer(Modifier.height(6.dp))
            MemphisCard(
                containerColor = AlertBannerRed,
                contentPadding = PaddingValues(12.dp)
            ) {
                Row(verticalAlignment = Alignment.CenterVertically) {
                    Icon(Icons.Outlined.WarningAmber, "Mismatch warning", tint = Color.White)
                    Spacer(Modifier.width(8.dp))
                    Text(
                        text = file.magicResult.mismatchWarning,
                        style = MaterialTheme.typography.bodySmall,
                        color = Color.White
                    )
                }
            }
        }

        // Quick actions row
        Spacer(Modifier.height(8.dp))
        LazyRow(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            items(InspectorTab.entries) { tab ->
                MemphisChip(
                    label = tab.label,
                    selected = activeTab == tab,
                    onClick = { activeTab = tab },
                    selectedColor = tokens.coral,
                    testTag = "inspector_tab_${tab.name.lowercase()}"
                )
            }
            item {
                MemphisChip(
                    label = "Convert",
                    selected = false,
                    onClick = onOpenConverter,
                    icon = Icons.Outlined.Transform
                )
            }
            item {
                MemphisChip(
                    label = "Ask AI",
                    selected = false,
                    onClick = {
                        val snippet = if (file.textContent.isNotBlank()) file.textContent
                        else buildString {
                            appendLine("File: ${file.displayName}")
                            appendLine("Type: ${file.magicResult.detectedLabel} (${file.magicResult.detectedMimeType})")
                            appendLine("Size: ${file.sizeBytes} bytes")
                            appendLine("SHA-256: ${file.sha256Hex}")
                            appendLine("Entropy: ${"%.2f".format(file.entropyBits)} bits/byte")
                            if (file.extractedStrings.isNotEmpty()) {
                                appendLine("Sample strings: ${file.extractedStrings.take(25).joinToString(", ")}")
                            }
                        }
                        onSendToAi(file.displayName, snippet)
                    },
                    icon = Icons.Outlined.AutoAwesome
                )
            }
        }
        Spacer(Modifier.height(10.dp))

        Box(modifier = Modifier.weight(1f).fillMaxWidth()) {
            when (activeTab) {
                InspectorTab.VIEWER -> when (viewerKind) {
                    ViewerKind.IMAGE -> ImageViewerPane(file)
                    ViewerKind.PDF -> PdfViewerPane(file, onExportPage = onExportPdfPage)
                    ViewerKind.TEXT_CODE -> TextCodeEditorPane(
                        file = file,
                        onSetDirty = onSetDirty,
                        onSaveCopy = { content ->
                            onSaveEditedCopy("edited_${file.displayName}", content)
                        }
                    )
                    ViewerKind.ARCHIVE -> ArchiveBrowserPane(
                        file = file,
                        onExtract = onExtractArchive
                    )
                    ViewerKind.AUDIO_VIDEO -> AudioVideoLauncherPane(
                        file = file,
                        onOpenPlayer = { onOpenInPlayer(Uri.parse(file.uriString), file.displayName) }
                    )
                    ViewerKind.BINARY_INSPECTOR -> BinaryInspectorSummaryPane(file)
                }
                InspectorTab.METADATA -> MetadataHashPane(file)
                InspectorTab.HEX -> HexDumpPane(file)
                InspectorTab.STRINGS -> StringsPane(file)
            }
        }
    }
}

@OptIn(ExperimentalLayoutApi::class)
@Composable
private fun ImageViewerPane(file: InspectedFile) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var bitmap by remember(file.uriString) { mutableStateOf<Bitmap?>(null) }
    var palette by remember(file.uriString) { mutableStateOf<List<String>>(emptyList()) }
    var checkerboard by remember { mutableStateOf(true) }
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }

    LaunchedEffect(file.uriString) {
        val loaded = FileIntelligenceEngine.loadSampledBitmap(context, Uri.parse(file.uriString), 1600)
        bitmap = loaded
        if (loaded != null) {
            palette = FileIntelligenceEngine.extractPaletteHex(loaded)
        }
    }

    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
            MemphisChip(
                label = if (checkerboard) "Alpha Grid: ON" else "Alpha Grid: OFF",
                selected = checkerboard,
                onClick = { checkerboard = !checkerboard },
                selectedColor = tokens.teal,
                selectedTextColor = tokens.ink
            )
            MemphisChip(
                label = "Reset Zoom",
                selected = false,
                onClick = { scale = 1f; offset = Offset.Zero }
            )
        }
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .height(340.dp)
                .clip(RoundedCornerShape(12.dp))
                .border(BorderStroke(2.dp, tokens.borderColor), RoundedCornerShape(12.dp))
                .pointerInput(Unit) {
                    detectTransformGestures { _, pan, zoom, _ ->
                        scale = (scale * zoom).coerceIn(1f, 5f)
                        offset = if (scale > 1f) offset + pan else Offset.Zero
                    }
                },
            contentAlignment = Alignment.Center
        ) {
            if (checkerboard) {
                Canvas(modifier = Modifier.fillMaxSize()) {
                    val cell = 18.dp.toPx()
                    val cols = (size.width / cell).toInt() + 1
                    val rows = (size.height / cell).toInt() + 1
                    for (r in 0..rows) {
                        for (c in 0..cols) {
                            drawRect(
                                color = if ((r + c) % 2 == 0) CheckerLight else CheckerDark,
                                topLeft = Offset(c * cell, r * cell),
                                size = Size(cell, cell)
                            )
                        }
                    }
                }
            } else {
                Box(modifier = Modifier.fillMaxSize().background(ObsidianBg))
            }
            val bmp = bitmap
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = file.displayName,
                    contentScale = ContentScale.Fit,
                    modifier = Modifier
                        .fillMaxSize()
                        .graphicsLayer {
                            scaleX = scale
                            scaleY = scale
                            translationX = offset.x
                            translationY = offset.y
                        }
                )
            } else {
                Text("Decoding image...", color = tokens.ink)
            }
        }
        if (palette.isNotEmpty()) {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Extracted Dominant Palette", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    FlowRow(horizontalArrangement = Arrangement.spacedBy(8.dp), verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        palette.forEach { hex ->
                            val parsed = runCatching { Color(AndroidColor.parseColor(hex)) }.getOrDefault(tokens.teal)
                            Row(
                                verticalAlignment = Alignment.CenterVertically,
                                modifier = Modifier
                                    .background(tokens.elevatedSurface, RoundedCornerShape(8.dp))
                                    .border(1.5.dp, tokens.borderColor, RoundedCornerShape(8.dp))
                                    .padding(horizontal = 8.dp, vertical = 4.dp)
                            ) {
                                Box(
                                    modifier = Modifier
                                        .size(16.dp)
                                        .background(parsed, RoundedCornerShape(4.dp))
                                        .border(1.dp, tokens.borderColor, RoundedCornerShape(4.dp))
                                )
                                Spacer(Modifier.width(6.dp))
                                Text(hex, style = MaterialTheme.typography.labelSmall, color = tokens.ink)
                            }
                        }
                    }
                }
            }
        }
        if (file.exifSummary.isNotEmpty()) {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(4.dp)) {
                    Text("EXIF Metadata", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    file.exifSummary.forEach { (k, v) ->
                        Text("$k: $v", style = MaterialTheme.typography.labelSmall, color = tokens.mutedText)
                    }
                }
            }
        }
        Spacer(Modifier.height(24.dp))
    }
}

@Composable
private fun PdfViewerPane(
    file: InspectedFile,
    onExportPage: (Uri, Int) -> Unit
) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var pageIndex by remember(file.uriString) { mutableIntStateOf(0) }
    var pageCount by remember(file.uriString) { mutableIntStateOf(file.pdfPageCount) }
    var rendered by remember(file.uriString, pageIndex) { mutableStateOf<Bitmap?>(null) }
    var invertTheme by remember { mutableStateOf(false) }

    LaunchedEffect(file.uriString, pageIndex) {
        rendered = withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openFileDescriptor(Uri.parse(file.uriString), "r")?.use { pfd ->
                    PdfRenderer(pfd).use { renderer ->
                        pageCount = renderer.pageCount
                        if (renderer.pageCount == 0) return@use null
                        val safe = pageIndex.coerceIn(0, renderer.pageCount - 1)
                        renderer.openPage(safe).use { page ->
                            val bmp = Bitmap.createBitmap(
                                (page.width * 2).coerceAtMost(1800),
                                (page.height * 2).coerceAtMost(2400),
                                Bitmap.Config.ARGB_8888
                            )
                            val canvas = Canvas(bmp)
                            canvas.drawColor(AndroidColor.WHITE)
                            page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                            bmp
                        }
                    }
                }
            } catch (_: Exception) {
                null
            }
        }
    }

    val invertMatrix = remember {
        ColorMatrix(
            floatArrayOf(
                -1f, 0f, 0f, 0f, 255f,
                0f, -1f, 0f, 0f, 255f,
                0f, 0f, -1f, 0f, 255f,
                0f, 0f, 0f, 1f, 0f
            )
        )
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically) {
                IconButton(onClick = { if (pageIndex > 0) pageIndex-- }, enabled = pageIndex > 0) {
                    Icon(Icons.Outlined.ChevronLeft, "Previous page")
                }
                Text("Page ${if (pageCount == 0) 0 else pageIndex + 1} / $pageCount", style = MaterialTheme.typography.titleSmall)
                IconButton(onClick = { if (pageIndex < pageCount - 1) pageIndex++ }, enabled = pageIndex < pageCount - 1) {
                    Icon(Icons.Outlined.ChevronRight, "Next page")
                }
            }
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemphisChip(
                    label = if (invertTheme) "Night" else "Day",
                    selected = invertTheme,
                    onClick = { invertTheme = !invertTheme },
                    selectedColor = tokens.ink,
                    selectedTextColor = Color.White
                )
                MemphisCompactButton(
                    text = "PNG",
                    onClick = { onExportPage(Uri.parse(file.uriString), pageIndex) },
                    containerColor = tokens.teal
                )
            }
        }

        Box(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .clip(RoundedCornerShape(12.dp))
                .background(if (invertTheme) ObsidianBg else Color.White)
                .border(BorderStroke(2.dp, tokens.borderColor), RoundedCornerShape(12.dp)),
            contentAlignment = Alignment.Center
        ) {
            val bmp = rendered
            if (bmp != null) {
                Image(
                    bitmap = bmp.asImageBitmap(),
                    contentDescription = "PDF page ${pageIndex + 1}",
                    contentScale = ContentScale.Fit,
                    colorFilter = if (invertTheme) ColorFilter.colorMatrix(invertMatrix) else null,
                    modifier = Modifier.fillMaxSize().padding(6.dp)
                )
            } else {
                Text("Rendering page...", color = if (invertTheme) Color.White else tokens.ink)
            }
        }
        Spacer(Modifier.height(12.dp))
    }
}

@Composable
private fun TextCodeEditorPane(
    file: InspectedFile,
    onSetDirty: (Boolean) -> Unit,
    onSaveCopy: (String) -> Unit
) {
    val tokens = LocalStudioTokens.current
    var editableText by remember(file.uriString) { mutableStateOf(file.textContent) }
    var searchTerm by remember { mutableStateOf("") }
    var viewMode by remember(file.uriString) { mutableStateOf("Edit") }
    val matchCount = remember(editableText, searchTerm) {
        if (searchTerm.isBlank()) 0
        else Regex(Regex.escape(searchTerm), RegexOption.IGNORE_CASE).findAll(editableText).count()
    }

    Column(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(8.dp)
    ) {
        Row(
            modifier = Modifier.fillMaxWidth(),
            horizontalArrangement = Arrangement.SpaceBetween,
            verticalAlignment = Alignment.CenterVertically
        ) {
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                MemphisChip("Edit", viewMode == "Edit", { viewMode = "Edit" }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                if (file.extension.lowercase() == "csv") {
                    MemphisChip("Grid", viewMode == "Grid", { viewMode = "Grid" }, selectedColor = tokens.yellow, selectedTextColor = tokens.ink)
                }
                if (file.extension.lowercase() == "json") {
                    MemphisChip("Pretty", false, {
                        FileConverterEngine.prettyPrintJson(editableText, 2).onSuccess {
                            editableText = it
                            onSetDirty(true)
                        }
                    })
                }
            }
            MemphisCompactButton(
                text = "Save Copy",
                onClick = { onSaveCopy(editableText) },
                containerColor = tokens.coral,
                contentColor = Color.White,
                icon = Icons.Outlined.Save
            )
        }
        OutlinedTextField(
            value = searchTerm,
            onValueChange = { searchTerm = it },
            placeholder = { Text("Find in file...") },
            supportingText = if (searchTerm.isNotBlank()) {
                { Text("$matchCount match(es)") }
            } else null,
            singleLine = true,
            modifier = Modifier.fillMaxWidth()
        )
        if (file.textTruncated) {
            MemphisUnsupportedBanner(
                title = "Preview truncated at 200 KB",
                explanation = "Saving edits writes the loaded preview buffer to a new copy without altering your original file."
            )
        }
        if (viewMode == "Grid" && file.extension.lowercase() == "csv") {
            val rows = remember(editableText) {
                editableText.lines().filter { it.isNotBlank() }.take(100).map { FileConverterEngine.parseCsvLine(it) }
            }
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .border(2.dp, tokens.borderColor, RoundedCornerShape(10.dp))
                    .background(tokens.cardSurface, RoundedCornerShape(10.dp))
                    .horizontalScroll(rememberScrollState()),
                contentPadding = PaddingValues(8.dp)
            ) {
                items(rows.size) { rowIdx ->
                    val cols = rows[rowIdx]
                    Row(
                        modifier = Modifier
                            .background(if (rowIdx == 0) tokens.yellowSoft else if (rowIdx % 2 == 0) tokens.elevatedSurface else tokens.cardSurface)
                            .padding(vertical = 6.dp, horizontal = 4.dp)
                    ) {
                        cols.forEach { cell ->
                            Text(
                                text = cell,
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.ink,
                                maxLines = 1,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.width(120.dp).padding(horizontal = 4.dp)
                            )
                        }
                    }
                }
            }
        } else {
            OutlinedTextField(
                value = editableText,
                onValueChange = {
                    editableText = it
                    onSetDirty(it != file.textContent)
                },
                textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = JetBrainsMonoFont),
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
            )
        }
        Spacer(Modifier.height(8.dp))
    }
}

@Composable
private fun ArchiveBrowserPane(
    file: InspectedFile,
    onExtract: (Uri, String?) -> Unit
) {
    val tokens = LocalStudioTokens.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.spacedBy(10.dp)) {
        MemphisCard(containerColor = tokens.tealSoft) {
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceBetween,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Column(modifier = Modifier.weight(1f)) {
                    Text("${file.archiveEntries.size} archive entry(s)", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                    Text("Zip-slip & 128 MB extraction guard active.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                }
                MemphisCompactButton(
                    text = "Extract All",
                    onClick = { onExtract(Uri.parse(file.uriString), null) },
                    containerColor = tokens.coral,
                    contentColor = Color.White,
                    icon = Icons.Outlined.FolderZip
                )
            }
        }
        LazyColumn(
            modifier = Modifier.weight(1f),
            verticalArrangement = Arrangement.spacedBy(8.dp),
            contentPadding = PaddingValues(bottom = 24.dp)
        ) {
            items(file.archiveEntries, key = { it.name }) { entry ->
                MemphisCard(containerColor = tokens.cardSurface, contentPadding = PaddingValues(12.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Column(modifier = Modifier.weight(1f)) {
                            Text(entry.name, style = MaterialTheme.typography.labelSmall, color = tokens.ink, maxLines = 2)
                            Text(
                                text = "CRC ${entry.crcHex} • ${FileIntelligenceEngine.formatBytes(entry.uncompressedSize)}",
                                style = MaterialTheme.typography.bodySmall,
                                color = tokens.mutedText
                            )
                        }
                        if (!entry.isDirectory) {
                            MemphisCompactButton(
                                text = "Extract",
                                onClick = { onExtract(Uri.parse(file.uriString), entry.name) },
                                containerColor = tokens.yellow
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun AudioVideoLauncherPane(
    file: InspectedFile,
    onOpenPlayer: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    Column(modifier = Modifier.fillMaxSize(), verticalArrangement = Arrangement.Center) {
        MemphisCard(containerColor = tokens.yellowSoft, showShadow = true) {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                MemphisBadge(text = file.magicResult.detectedLabel, containerColor = tokens.teal, monospace = true)
                Text("Ready for playback", style = MaterialTheme.typography.headlineSmall, color = tokens.ink)
                Text("Open ${file.displayName} in the dedicated Player tab for real Android playback, speed control, and A-B looping.", style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                MemphisButton("Launch in Player", onOpenPlayer, containerColor = tokens.coral)
            }
        }
    }
}

@Composable
private fun BinaryInspectorSummaryPane(file: InspectedFile) {
    Column(
        modifier = Modifier.fillMaxSize().verticalScroll(rememberScrollState()),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        MemphisUnsupportedBanner(
            title = "Static inspection only",
            explanation = file.matchedFormat?.honestyNote
                ?: "No native renderer/editor exists for .${file.extension.ifBlank { "bin" }}. You can safely inspect magic bytes, hashes, entropy, hex dump, and printable strings."
        )
        MetadataHashPane(file)
    }
}

@Composable
private fun MetadataHashPane(file: InspectedFile) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(10.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemphisSectionHeader("Identity & Magic Bytes")
                    KeyValueRow("File Name", file.displayName)
                    KeyValueRow("Extension", ".${file.extension.ifBlank { "none" }}")
                    KeyValueRow("Reported MIME", file.reportedMimeType)
                    KeyValueRow("Magic Detected", file.magicResult.detectedLabel)
                    KeyValueRow("Header Hex", file.magicResult.signatureHex.ifBlank { "--" })
                    KeyValueRow("Size", "${FileIntelligenceEngine.formatBytes(file.sizeBytes)} (${file.sizeBytes} B)")
                    KeyValueRow("Department", FormatRegistry.findDepartment(file.departmentId).title)
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.tealSoft) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    MemphisSectionHeader("Shannon Entropy")
                    Text(
                        text = "${"%.2f".format(file.entropyBits)} / 8.00 bits/byte  (${if (file.entropyBits > 7.2) "High — likely compressed or encrypted" else if (file.entropyBits > 4.5) "Medium — structured / mixed" else "Low — plain text or sparse"})",
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.ink
                    )
                    LinearProgressIndicator(
                        progress = { (file.entropyBits / 8.0).toFloat().coerceIn(0f, 1f) },
                        modifier = Modifier.fillMaxWidth().height(10.dp).clip(RoundedCornerShape(6.dp)),
                        color = if (file.entropyBits > 7.2) tokens.coral else tokens.ink,
                        trackColor = tokens.cardSurface
                    )
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemphisSectionHeader("Cryptographic Hashes")
                    KeyValueRow("SHA-256", file.sha256Hex)
                    KeyValueRow("SHA-1", file.sha1Hex)
                    KeyValueRow("MD5", file.md5Hex)
                    KeyValueRow("CRC-32", file.crc32Hex)
                }
            }
        }
    }
}

@Composable
private fun HexDumpPane(file: InspectedFile) {
    val tokens = LocalStudioTokens.current
    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .horizontalScroll(rememberScrollState())
            .background(ObsidianBg, RoundedCornerShape(12.dp))
            .border(2.dp, tokens.borderColor, RoundedCornerShape(12.dp))
            .padding(12.dp)
    ) {
        Text(
            text = "HEX PREVIEW (first 2 KB)",
            style = MaterialTheme.typography.labelSmall,
            color = tokens.yellow
        )
        Spacer(Modifier.height(8.dp))
        Text(
            text = file.hexPreview.ifBlank { "(empty file)" },
            fontFamily = FontFamily.Monospace,
            style = MaterialTheme.typography.labelSmall,
            color = Color(0xFFFFF6E9)
        )
    }
}

@Composable
private fun StringsPane(file: InspectedFile) {
    val tokens = LocalStudioTokens.current
    LazyColumn(
        modifier = Modifier.fillMaxSize(),
        verticalArrangement = Arrangement.spacedBy(6.dp),
        contentPadding = PaddingValues(bottom = 24.dp)
    ) {
        item {
            MemphisSectionHeader("Printable ASCII Strings", subtitle = "${file.extractedStrings.size} found (min length 4)")
        }
        if (file.extractedStrings.isEmpty()) {
            item {
                MemphisUnsupportedBanner("No ASCII strings found", "The preview header appears to contain purely binary bytes.")
            }
        } else {
            items(file.extractedStrings) { s ->
                MemphisCard(containerColor = tokens.cardSurface, contentPadding = PaddingValues(10.dp)) {
                    Text(s, style = MaterialTheme.typography.labelSmall, color = tokens.ink)
                }
            }
        }
    }
}

@Composable
private fun KeyValueRow(label: String, value: String) {
    val tokens = LocalStudioTokens.current
    Column {
        Text(label, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
        Text(value, style = MaterialTheme.typography.labelSmall, color = tokens.ink)
    }
}

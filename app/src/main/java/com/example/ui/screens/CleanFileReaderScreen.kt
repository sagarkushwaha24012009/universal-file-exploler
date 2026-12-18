package com.example.ui.screens

import android.graphics.Typeface
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.selection.SelectionContainer
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.Android
import androidx.compose.material.icons.outlined.AutoAwesome
import androidx.compose.material.icons.outlined.Description
import androidx.compose.material.icons.outlined.Edit
import androidx.compose.material.icons.outlined.FolderZip
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Save
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material.icons.outlined.Unarchive
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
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
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontFamily
import androidx.compose.ui.text.font.FontStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.InspectedFile
import com.example.engine.ApkInfo
import com.example.engine.FileConverterEngine
import com.example.engine.FileIntelligenceEngine
import com.example.engine.RichPreviewEngine
import com.example.engine.XlsxSheet
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.components.MemphisErrorCard
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.viewmodel.FileInspectState
import com.example.util.ShareHelper

@Composable
fun CleanFileReaderScreen(
    inspectState: FileInspectState,
    isFavorite: Boolean,
    onBack: () -> Unit,
    onToggleFavorite: (InspectedFile) -> Unit,
    onOpenHexInspector: () -> Unit,
    onOpenConverter: () -> Unit,
    onSendToAi: (String, String) -> Unit,
    onSaveEditedCopy: (String, String) -> Unit,
    onExtractArchive: (Uri, String?) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    val file = (inspectState as? FileInspectState.Loaded)?.file

    var overflowExpanded by remember { mutableStateOf(false) }
    var isEditing by remember(file?.uriString) { mutableStateOf(false) }
    var editableText by remember(file?.uriString) { mutableStateOf(file?.textContent.orEmpty()) }
    var showSearchBar by remember { mutableStateOf(false) }
    var searchQuery by remember { mutableStateOf("") }

    val ext = file?.extension?.lowercase().orEmpty()
    val canEditText = file != null && file.textContent.isNotEmpty() && ext !in setOf("docx", "xlsx", "apk", "ttf", "otf", "zip")

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(MaterialTheme.colorScheme.background)
            .navigationBarsPadding()
    ) {
        // Clean Top Bar
        Surface(color = tokens.cardSurface, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("reader_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = tokens.ink)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = file?.displayName ?: "File Reader",
                        style = MaterialTheme.typography.titleMedium,
                        color = tokens.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (file != null) {
                        Text(
                            text = "${ext.uppercase().ifBlank { "FILE" }} • ${FileIntelligenceEngine.formatBytes(file.sizeBytes)}",
                            style = MaterialTheme.typography.labelSmall,
                            color = tokens.mutedText
                        )
                    }
                }
                if (file != null) {
                    if (canEditText && !isEditing) {
                        IconButton(onClick = { showSearchBar = !showSearchBar }) {
                            Icon(Icons.Outlined.Search, "Find in file", tint = tokens.ink)
                        }
                    }
                    IconButton(onClick = { onToggleFavorite(file) }) {
                        Icon(
                            imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                            contentDescription = "Favorite",
                            tint = if (isFavorite) tokens.yellow else tokens.ink
                        )
                    }
                    IconButton(onClick = {
                        val ok = ShareHelper.shareFile(
                            context,
                            file.uriString,
                            file.reportedMimeType.ifBlank { "*/*" },
                            "Share ${file.displayName}"
                        )
                        if (!ok) onShowMessage("Unable to share this file.")
                    }) {
                        Icon(Icons.Outlined.Share, "Share", tint = tokens.ink)
                    }
                    Box {
                        IconButton(
                            onClick = { overflowExpanded = true },
                            modifier = Modifier.testTag("reader_more_button")
                        ) {
                            Icon(Icons.Outlined.MoreVert, "More actions", tint = tokens.ink)
                        }
                        DropdownMenu(
                            expanded = overflowExpanded,
                            onDismissRequest = { overflowExpanded = false }
                        ) {
                            if (canEditText) {
                                DropdownMenuItem(
                                    text = { Text(if (isEditing) "Back to Read View" else "Edit Copy") },
                                    leadingIcon = { Icon(Icons.Outlined.Edit, null) },
                                    onClick = {
                                        overflowExpanded = false
                                        isEditing = !isEditing
                                    }
                                )
                            }
                            DropdownMenuItem(
                                text = { Text("Inspect (Meta / Hash / Hex)") },
                                leadingIcon = { Icon(Icons.Outlined.Hexagon, null) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenHexInspector()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Convert File") },
                                leadingIcon = { Icon(Icons.Outlined.Transform, null) },
                                onClick = {
                                    overflowExpanded = false
                                    onOpenConverter()
                                }
                            )
                            DropdownMenuItem(
                                text = { Text("Ask AI Studio") },
                                leadingIcon = { Icon(Icons.Outlined.AutoAwesome, null) },
                                onClick = {
                                    overflowExpanded = false
                                    val snippet = file.textContent.ifBlank {
                                        "File: ${file.displayName} (${file.sizeBytes} bytes, MIME: ${file.magicResult.detectedMimeType})"
                                    }
                                    onSendToAi(file.displayName, snippet)
                                }
                            )
                        }
                    }
                }
            }
        }
        HorizontalDivider(color = tokens.borderColor, thickness = 1.5.dp)

        if (showSearchBar && canEditText && !isEditing) {
            OutlinedTextField(
                value = searchQuery,
                onValueChange = { searchQuery = it },
                placeholder = { Text("Find text in file…") },
                singleLine = true,
                leadingIcon = { Icon(Icons.Outlined.Search, null) },
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(horizontal = 12.dp, vertical = 8.dp)
            )
        }

        when (inspectState) {
            is FileInspectState.Idle -> {
                Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                    Text("Select a file from Files to view it here.", color = tokens.mutedText)
                }
            }
            is FileInspectState.Loading -> {
                Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                        CircularProgressIndicator(color = tokens.coral)
                        Text("Opening ${inspectState.fileName}…", color = tokens.ink)
                    }
                }
            }
            is FileInspectState.Error -> {
                Box(Modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
                    MemphisErrorCard(message = inspectState.message)
                }
            }
            is FileInspectState.Loaded -> {
                val loaded = inspectState.file
                if (isEditing && canEditText) {
                    Column(
                        modifier = Modifier
                            .fillMaxSize()
                            .padding(12.dp),
                        verticalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        OutlinedTextField(
                            value = editableText,
                            onValueChange = { editableText = it },
                            modifier = Modifier.weight(1f).fillMaxWidth(),
                            textStyle = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace)
                        )
                        MemphisButton(
                            text = "Save Edited Copy",
                            icon = Icons.Outlined.Save,
                            onClick = { onSaveEditedCopy("edited_${loaded.displayName}", editableText) },
                            modifier = Modifier.fillMaxWidth()
                        )
                    }
                } else {
                    when (ext) {
                        "docx" -> DocxReaderBody(uri = Uri.parse(loaded.uriString))
                        "xlsx" -> XlsxReaderBody(uri = Uri.parse(loaded.uriString))
                        "ttf", "otf" -> FontSpecimenBody(uri = Uri.parse(loaded.uriString), fileName = loaded.displayName)
                        "apk" -> ApkInfoBody(uri = Uri.parse(loaded.uriString))
                        "zip" -> ZipBrowserBody(
                            uri = Uri.parse(loaded.uriString),
                            entries = loaded.archiveEntries,
                            onExtractAll = { onExtractArchive(Uri.parse(loaded.uriString), null) },
                            onExtractOne = { name -> onExtractArchive(Uri.parse(loaded.uriString), name) }
                        )
                        "md", "markdown" -> MarkdownReaderBody(loaded.textContent)
                        "csv" -> DelimitedTableBody(loaded.textContent, delimiter = ',')
                        "tsv" -> DelimitedTableBody(loaded.textContent, delimiter = '\t')
                        "json" -> JsonReaderBody(loaded.textContent)
                        else -> if (loaded.textContent.isNotEmpty()) {
                            LineNumberedTextBody(
                                content = loaded.textContent,
                                searchQuery = searchQuery,
                                truncated = loaded.textTruncated
                            )
                        } else {
                            BinaryFallbackBody(
                                file = loaded,
                                onOpenInspector = onOpenHexInspector
                            )
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun DocxReaderBody(uri: Uri) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var paragraphs by remember(uri) { mutableStateOf<List<String>?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        RichPreviewEngine.parseDocxParagraphs(context, uri)
            .onSuccess { paragraphs = it }
            .onFailure { error = it.localizedMessage ?: "Failed to parse DOCX." }
    }

    when {
        error != null -> Box(Modifier.fillMaxSize().padding(16.dp)) { MemphisErrorCard(error!!) }
        paragraphs == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = tokens.coral)
        }
        paragraphs!!.isEmpty() -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("No readable paragraphs found in this DOCX file.", color = tokens.mutedText)
        }
        else -> SelectionContainer {
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(10.dp)
            ) {
                items(paragraphs!!) { p ->
                    Text(
                        text = p,
                        style = MaterialTheme.typography.bodyLarge,
                        color = tokens.ink
                    )
                }
            }
        }
    }
}

@Composable
private fun XlsxReaderBody(uri: Uri) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var sheets by remember(uri) { mutableStateOf<List<XlsxSheet>?>(null) }
    var selectedSheetIdx by remember(uri) { mutableIntStateOf(0) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        RichPreviewEngine.parseXlsxSheets(context, uri)
            .onSuccess { sheets = it }
            .onFailure { error = it.localizedMessage ?: "Failed to parse XLSX." }
    }

    when {
        error != null -> Box(Modifier.fillMaxSize().padding(16.dp)) { MemphisErrorCard(error!!) }
        sheets == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = tokens.coral)
        }
        else -> {
            val allSheets = sheets!!
            val current = allSheets.getOrNull(selectedSheetIdx) ?: allSheets.first()
            Column(modifier = Modifier.fillMaxSize()) {
                if (allSheets.size > 1) {
                    LazyRow(
                        contentPadding = PaddingValues(horizontal = 12.dp, vertical = 8.dp),
                        horizontalArrangement = Arrangement.spacedBy(8.dp)
                    ) {
                        itemsIndexed(allSheets) { idx, sheet ->
                            MemphisChip(
                                label = sheet.name,
                                selected = idx == selectedSheetIdx,
                                onClick = { selectedSheetIdx = idx }
                            )
                        }
                    }
                }
                DataGridView(rows = current.rows)
            }
        }
    }
}

@Composable
private fun DelimitedTableBody(raw: String, delimiter: Char) {
    val rows = remember(raw, delimiter) {
        raw.lines()
            .filter { it.isNotBlank() }
            .take(300)
            .map { parseDelimitedLine(it, delimiter) }
    }
    DataGridView(rows = rows)
}

@Composable
private fun DataGridView(rows: List<List<String>>) {
    val tokens = LocalStudioTokens.current
    if (rows.isEmpty()) {
        Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            Text("Spreadsheet is empty.", color = tokens.mutedText)
        }
        return
    }
    val hScroll = rememberScrollState()
    Box(
        modifier = Modifier
            .fillMaxSize()
            .horizontalScroll(hScroll)
    ) {
        LazyColumn(contentPadding = PaddingValues(12.dp)) {
            itemsIndexed(rows) { rowIdx, cols ->
                val isHeader = rowIdx == 0
                Row(
                    modifier = Modifier.background(
                        if (isHeader) tokens.tealSoft else if (rowIdx % 2 == 0) tokens.cardSurface else Color.Transparent
                    )
                ) {
                    cols.forEach { cell ->
                        Surface(
                            color = Color.Transparent,
                            border = BorderStroke(1.dp, tokens.borderColor.copy(alpha = 0.25f)),
                            modifier = Modifier.width(132.dp)
                        ) {
                            Text(
                                text = cell,
                                style = if (isHeader) MaterialTheme.typography.labelMedium else MaterialTheme.typography.bodySmall,
                                fontWeight = if (isHeader) FontWeight.Bold else FontWeight.Normal,
                                color = tokens.ink,
                                maxLines = 2,
                                overflow = TextOverflow.Ellipsis,
                                modifier = Modifier.padding(horizontal = 8.dp, vertical = 6.dp)
                            )
                        }
                    }
                }
            }
        }
    }
}

private fun parseDelimitedLine(line: String, delimiter: Char): List<String> {
    if (delimiter == '\t') return line.split('\t')
    val out = mutableListOf<String>()
    val cur = StringBuilder()
    var inQuotes = false
    for (ch in line) {
        when {
            ch == '"' -> inQuotes = !inQuotes
            ch == delimiter && !inQuotes -> {
                out.add(cur.toString().trim())
                cur.setLength(0)
            }
            else -> cur.append(ch)
        }
    }
    out.add(cur.toString().trim())
    return out
}

@Composable
private fun MarkdownReaderBody(content: String) {
    val tokens = LocalStudioTokens.current
    val blocks = remember(content) { content.lines() }
    var inCodeBlock by remember { mutableStateOf(false) }

    SelectionContainer {
        LazyColumn(
            modifier = Modifier.fillMaxSize(),
            contentPadding = PaddingValues(16.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(blocks) { rawLine ->
                val trimmed = rawLine.trim()
                if (trimmed.startsWith("```")) {
                    inCodeBlock = !inCodeBlock
                    return@items
                }
                when {
                    inCodeBlock -> {
                        Surface(
                            color = tokens.elevatedSurface,
                            shape = RoundedCornerShape(4.dp),
                            modifier = Modifier.fillMaxWidth()
                        ) {
                            Text(
                                text = rawLine,
                                style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                                color = tokens.ink,
                                modifier = Modifier.padding(horizontal = 10.dp, vertical = 2.dp)
                            )
                        }
                    }
                    trimmed.startsWith("# ") -> Text(trimmed.removePrefix("# "), style = MaterialTheme.typography.headlineMedium, color = tokens.ink)
                    trimmed.startsWith("## ") -> Text(trimmed.removePrefix("## "), style = MaterialTheme.typography.titleLarge, color = tokens.ink)
                    trimmed.startsWith("### ") -> Text(trimmed.removePrefix("### "), style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                    trimmed.startsWith("- ") || trimmed.startsWith("* ") -> Text("• ${trimmed.drop(2)}", style = MaterialTheme.typography.bodyLarge, color = tokens.ink, modifier = Modifier.padding(start = 8.dp))
                    trimmed.startsWith("> ") -> {
                        Row(
                            modifier = Modifier
                                .fillMaxWidth()
                                .background(tokens.yellowSoft.copy(alpha = 0.6f))
                                .padding(horizontal = 10.dp, vertical = 6.dp)
                        ) {
                            Text(trimmed.removePrefix("> "), style = MaterialTheme.typography.bodyMedium, fontStyle = FontStyle.Italic, color = tokens.ink)
                        }
                    }
                    trimmed == "---" || trimmed == "***" -> HorizontalDivider(color = tokens.borderColor.copy(alpha = 0.4f), modifier = Modifier.padding(vertical = 6.dp))
                    trimmed.isBlank() -> Spacer(Modifier.height(4.dp))
                    else -> Text(rawLine, style = MaterialTheme.typography.bodyLarge, color = tokens.ink)
                }
            }
        }
    }
}

@Composable
private fun JsonReaderBody(raw: String) {
    val tokens = LocalStudioTokens.current
    var pretty by remember { mutableStateOf(true) }
    val displayText = remember(raw, pretty) {
        if (pretty) {
            FileConverterEngine.prettyPrintJson(raw, 2).getOrDefault(raw)
        } else {
            FileConverterEngine.prettyPrintJson(raw, 0).getOrDefault(raw)
        }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalArrangement = Arrangement.spacedBy(8.dp)
        ) {
            MemphisChip(label = "Pretty", selected = pretty, onClick = { pretty = true })
            MemphisChip(label = "Minify", selected = !pretty, onClick = { pretty = false })
        }
        LineNumberedTextBody(content = displayText, searchQuery = "", truncated = false)
    }
}

@Composable
private fun LineNumberedTextBody(
    content: String,
    searchQuery: String,
    truncated: Boolean
) {
    val tokens = LocalStudioTokens.current
    val lines = remember(content, searchQuery) {
        val all = content.lines()
        if (searchQuery.isBlank()) all
        else all.filter { it.contains(searchQuery, ignoreCase = true) }
    }

    Column(modifier = Modifier.fillMaxSize()) {
        if (truncated) {
            Surface(color = tokens.yellowSoft, modifier = Modifier.fillMaxWidth()) {
                Text(
                    "Showing first 200 KB of this large file.",
                    style = MaterialTheme.typography.labelSmall,
                    color = tokens.ink,
                    modifier = Modifier.padding(horizontal = 12.dp, vertical = 4.dp)
                )
            }
        }
        SelectionContainer {
            LazyColumn(
                modifier = Modifier
                    .weight(1f)
                    .fillMaxWidth()
                    .horizontalScroll(rememberScrollState()),
                contentPadding = PaddingValues(12.dp),
                verticalArrangement = Arrangement.spacedBy(1.dp)
            ) {
                itemsIndexed(lines) { idx, line ->
                    Row(verticalAlignment = Alignment.Top) {
                        Text(
                            text = "%4d  ".format(idx + 1),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = tokens.mutedText
                        )
                        Text(
                            text = line,
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = tokens.ink
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun FontSpecimenBody(uri: Uri, fileName: String) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var loadedTypeface by remember(uri) { mutableStateOf<Typeface?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }
    var sampleText by remember { mutableStateOf("The quick brown fox jumps over the lazy dog.\n0123456789 !@#\$%^&*()") }
    var fontSizeSp by remember { mutableFloatStateOf(26f) }

    LaunchedEffect(uri) {
        RichPreviewEngine.loadFontTypeface(context, uri)
            .onSuccess { loadedTypeface = it }
            .onFailure { error = it.localizedMessage ?: "Failed to load font file." }
    }

    Column(
        modifier = Modifier
            .fillMaxSize()
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        when {
            error != null -> MemphisErrorCard(error!!)
            loadedTypeface == null -> Box(Modifier.fillMaxWidth().padding(32.dp), contentAlignment = Alignment.Center) {
                CircularProgressIndicator(color = tokens.coral)
            }
            else -> {
                MemphisCard(containerColor = tokens.cardSurface) {
                    Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                        Text(fileName, style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                        Text(
                            text = sampleText,
                            fontFamily = FontFamily(loadedTypeface!!),
                            fontSize = fontSizeSp.sp,
                            lineHeight = (fontSizeSp * 1.3f).sp,
                            color = tokens.ink
                        )
                    }
                }
                Text("Size: ${fontSizeSp.toInt()} sp", style = MaterialTheme.typography.labelMedium, color = tokens.ink)
                Slider(value = fontSizeSp, onValueChange = { fontSizeSp = it }, valueRange = 12f..64f)
                OutlinedTextField(
                    value = sampleText,
                    onValueChange = { sampleText = it },
                    label = { Text("Sample text") },
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

@Composable
private fun ApkInfoBody(uri: Uri) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    var info by remember(uri) { mutableStateOf<ApkInfo?>(null) }
    var error by remember(uri) { mutableStateOf<String?>(null) }

    LaunchedEffect(uri) {
        RichPreviewEngine.parseApkInfo(context, uri)
            .onSuccess { info = it }
            .onFailure { error = it.localizedMessage ?: "Failed to read APK metadata." }
    }

    when {
        error != null -> Box(Modifier.fillMaxSize().padding(16.dp)) { MemphisErrorCard(error!!) }
        info == null -> Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
            CircularProgressIndicator(color = tokens.coral)
        }
        else -> {
            val apk = info!!
            LazyColumn(
                modifier = Modifier.fillMaxSize(),
                contentPadding = PaddingValues(16.dp),
                verticalArrangement = Arrangement.spacedBy(12.dp)
            ) {
                item {
                    MemphisCard(containerColor = tokens.tealSoft) {
                        Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
                            Icon(Icons.Outlined.Android, null, tint = tokens.ink, modifier = Modifier.size(40.dp))
                            Column {
                                Text(apk.appLabel, style = MaterialTheme.typography.titleLarge, color = tokens.ink)
                                Text(apk.packageName, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                            }
                        }
                    }
                }
                item {
                    MemphisCard(containerColor = tokens.cardSurface) {
                        Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                            Text("Version: ${apk.versionName} (${apk.versionCode})", style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                            Text("SDK Range: Min API ${apk.minSdk} → Target API ${apk.targetSdk}", style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                            Text("Requested Permissions: ${apk.permissions.size}", style = MaterialTheme.typography.labelLarge, color = tokens.ink)
                        }
                    }
                }
                items(apk.permissions) { perm ->
                    Surface(
                        color = tokens.cardSurface,
                        shape = RoundedCornerShape(8.dp),
                        border = BorderStroke(1.dp, tokens.borderColor.copy(alpha = 0.25f)),
                        modifier = Modifier.fillMaxWidth()
                    ) {
                        Text(
                            text = perm.removePrefix("android.permission."),
                            style = MaterialTheme.typography.bodySmall.copy(fontFamily = FontFamily.Monospace),
                            color = tokens.ink,
                            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp)
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun ZipBrowserBody(
    uri: Uri,
    entries: List<ArchiveEntryItem>,
    onExtractAll: () -> Unit,
    onExtractOne: (String) -> Unit
) {
    val tokens = LocalStudioTokens.current
    Column(modifier = Modifier.fillMaxSize()) {
        Row(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 10.dp),
            verticalAlignment = Alignment.CenterVertically,
            horizontalArrangement = Arrangement.SpaceBetween
        ) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Icon(Icons.Outlined.FolderZip, null, tint = tokens.ink)
                Text("${entries.size} item(s)", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
            }
            MemphisCompactButton(text = "Extract All", onClick = onExtractAll)
        }
        HorizontalDivider(color = tokens.borderColor.copy(alpha = 0.3f))
        LazyColumn(
            modifier = Modifier.weight(1f),
            contentPadding = PaddingValues(12.dp),
            verticalArrangement = Arrangement.spacedBy(6.dp)
        ) {
            items(entries) { entry ->
                MemphisCard(containerColor = tokens.cardSurface) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        verticalAlignment = Alignment.CenterVertically,
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Column(modifier = Modifier.weight(1f).padding(end = 8.dp)) {
                            Text(entry.name, style = MaterialTheme.typography.bodyMedium, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                            Text(
                                text = if (entry.isDirectory) "Folder" else "${FileIntelligenceEngine.formatBytes(entry.uncompressedSize)} (compressed ${FileIntelligenceEngine.formatBytes(entry.compressedSize)})",
                                style = MaterialTheme.typography.labelSmall,
                                color = tokens.mutedText
                            )
                        }
                        if (!entry.isDirectory) {
                            IconButton(onClick = { onExtractOne(entry.name) }) {
                                Icon(Icons.Outlined.Unarchive, "Extract ${entry.name}", tint = tokens.coral)
                            }
                        }
                    }
                }
            }
        }
    }
}

@Composable
private fun BinaryFallbackBody(
    file: InspectedFile,
    onOpenInspector: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    Box(modifier = Modifier.fillMaxSize().padding(20.dp), contentAlignment = Alignment.Center) {
        MemphisCard(containerColor = tokens.cardSurface) {
            Column(
                horizontalAlignment = Alignment.CenterHorizontally,
                verticalArrangement = Arrangement.spacedBy(12.dp),
                modifier = Modifier.fillMaxWidth()
            ) {
                Icon(Icons.Outlined.Description, null, tint = tokens.coral, modifier = Modifier.size(48.dp))
                Text("No clean reader for .${file.extension.ifBlank { "bin" }}", style = MaterialTheme.typography.titleMedium, color = tokens.ink)
                MemphisBadge(text = file.magicResult.detectedLabel, containerColor = tokens.yellowSoft)
                Text(
                    text = "Size: ${FileIntelligenceEngine.formatBytes(file.sizeBytes)}\nMIME: ${file.magicResult.detectedMimeType}",
                    style = MaterialTheme.typography.bodyMedium,
                    color = tokens.mutedText
                )
                MemphisButton(
                    text = "Open in Hex Inspector",
                    icon = Icons.Outlined.Hexagon,
                    onClick = onOpenInspector,
                    modifier = Modifier.fillMaxWidth()
                )
            }
        }
    }
}

package com.example.ui.screens

import android.graphics.Bitmap
import android.graphics.Canvas as AndroidCanvas
import android.graphics.Color as AndroidColor
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.ParcelFileDescriptor
import android.util.LruCache
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.outlined.DarkMode
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.Image
import androidx.compose.material.icons.outlined.LightMode
import androidx.compose.material.icons.outlined.MenuBook
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Pages
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.WbSunny
import androidx.compose.material.icons.outlined.ZoomOutMap
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.derivedStateOf
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableIntStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.ColorFilter
import androidx.compose.ui.graphics.ColorMatrix
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.theme.ObsidianBg
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import kotlinx.coroutines.sync.Mutex
import kotlinx.coroutines.sync.withLock
import kotlinx.coroutines.withContext
import kotlin.math.roundToInt

enum class PdfThemeMode(val label: String) {
    DAY("Day"),
    SEPIA("Sepia"),
    NIGHT("Night")
}

private val SepiaColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            0.96f, 0.04f, 0f, 0f, 6f,
            0.03f, 0.90f, 0.02f, 0f, 2f,
            0.01f, 0.04f, 0.78f, 0f, -8f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private val NightInvertColorFilter = ColorFilter.colorMatrix(
    ColorMatrix(
        floatArrayOf(
            -1f, 0f, 0f, 0f, 240f,
            0f, -1f, 0f, 0f, 236f,
            0f, 0f, -1f, 0f, 228f,
            0f, 0f, 0f, 1f, 0f
        )
    )
)

private class PdfSessionHolder(
    val pfd: ParcelFileDescriptor,
    val renderer: PdfRenderer,
    val mutex: Mutex = Mutex(),
    val cache: LruCache<Int, Bitmap> = object : LruCache<Int, Bitmap>(10) {}
) {
    fun close() {
        runCatching { renderer.close() }
        runCatching { pfd.close() }
        runCatching { cache.evictAll() }
    }
}

@Composable
fun PdfReaderScreen(
    uri: Uri,
    title: String,
    onBack: () -> Unit,
    onExportPagePng: (Uri, Int) -> Unit,
    onInspect: (Uri) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val tokens = LocalStudioTokens.current
    val scope = rememberCoroutineScope()

    var holder by remember(uri) { mutableStateOf<PdfSessionHolder?>(null) }
    var pageCount by remember(uri) { mutableIntStateOf(0) }
    var loadError by remember(uri) { mutableStateOf<String?>(null) }
    var isLoading by remember(uri) { mutableStateOf(true) }

    var themeMode by remember { mutableStateOf(PdfThemeMode.DAY) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showJumpDialog by remember { mutableStateOf(false) }
    var scale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }

    val listState = rememberLazyListState()
    val currentPageIndex by remember {
        derivedStateOf { listState.firstVisibleItemIndex.coerceIn(0, (pageCount - 1).coerceAtLeast(0)) }
    }

    LaunchedEffect(uri) {
        isLoading = true
        loadError = null
        val opened = withContext(Dispatchers.IO) {
            runCatching {
                val pfd = context.contentResolver.openFileDescriptor(uri, "r")
                    ?: error("Unable to open PDF file descriptor.")
                val renderer = PdfRenderer(pfd)
                PdfSessionHolder(pfd, renderer)
            }
        }
        opened.onSuccess { session ->
            holder = session
            pageCount = session.renderer.pageCount
            isLoading = false
        }.onFailure { err ->
            loadError = err.localizedMessage ?: "Failed to open PDF document."
            isLoading = false
        }
    }

    DisposableEffect(holder) {
        val current = holder
        onDispose { current?.close() }
    }

    val canvasBg = when (themeMode) {
        PdfThemeMode.DAY -> MaterialTheme.colorScheme.background
        PdfThemeMode.SEPIA -> Color(0xFFE7DAC0)
        PdfThemeMode.NIGHT -> ObsidianBg
    }
    val chromeBg = if (themeMode == PdfThemeMode.NIGHT) Color(0xFF1F1F1F) else tokens.cardSurface
    val chromeInk = if (themeMode == PdfThemeMode.NIGHT) Color.White else tokens.ink
    val colorFilter = when (themeMode) {
        PdfThemeMode.DAY -> null
        PdfThemeMode.SEPIA -> SepiaColorFilter
        PdfThemeMode.NIGHT -> NightInvertColorFilter
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .background(canvasBg)
    ) {
        // Top Bar
        Surface(color = chromeBg, shadowElevation = 2.dp) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("pdf_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = chromeInk)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = title.ifBlank { "PDF Document" },
                        style = MaterialTheme.typography.titleMedium,
                        color = chromeInk,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    if (pageCount > 0) {
                        Text(
                            text = "Page ${currentPageIndex + 1} of $pageCount • ${themeMode.label}",
                            style = MaterialTheme.typography.labelSmall,
                            color = chromeInk.copy(alpha = 0.68f)
                        )
                    }
                }
                IconButton(
                    onClick = {
                        themeMode = when (themeMode) {
                            PdfThemeMode.DAY -> PdfThemeMode.SEPIA
                            PdfThemeMode.SEPIA -> PdfThemeMode.NIGHT
                            PdfThemeMode.NIGHT -> PdfThemeMode.DAY
                        }
                    },
                    modifier = Modifier.testTag("pdf_theme_button")
                ) {
                    Icon(
                        imageVector = when (themeMode) {
                            PdfThemeMode.DAY -> Icons.Outlined.WbSunny
                            PdfThemeMode.SEPIA -> Icons.Outlined.LightMode
                            PdfThemeMode.NIGHT -> Icons.Outlined.DarkMode
                        },
                        contentDescription = "Cycle reading theme",
                        tint = chromeInk
                    )
                }
                if (pageCount > 1) {
                    IconButton(
                        onClick = { showJumpDialog = true },
                        modifier = Modifier.testTag("pdf_jump_button")
                    ) {
                        Icon(Icons.Outlined.Pages, "Jump to page", tint = chromeInk)
                    }
                }
                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier.testTag("pdf_more_button")
                    ) {
                        Icon(Icons.Outlined.MoreVert, "More options", tint = chromeInk)
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Export Page ${currentPageIndex + 1} as PNG") },
                            leadingIcon = { Icon(Icons.Outlined.Image, null) },
                            enabled = pageCount > 0,
                            onClick = {
                                overflowExpanded = false
                                onExportPagePng(uri, currentPageIndex)
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Share PDF") },
                            leadingIcon = { Icon(Icons.Outlined.Share, null) },
                            onClick = {
                                overflowExpanded = false
                                val ok = ShareHelper.shareFile(context, uri.toString(), "application/pdf", "Share $title")
                                if (!ok) onShowMessage("Unable to share PDF file.")
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Inspect (Meta / Hash / Hex)") },
                            leadingIcon = { Icon(Icons.Outlined.Hexagon, null) },
                            onClick = {
                                overflowExpanded = false
                                onInspect(uri)
                            }
                        )
                    }
                }
            }
        }

        // Body
        BoxWithConstraints(
            modifier = Modifier
                .weight(1f)
                .fillMaxWidth()
                .navigationBarsPadding()
        ) {
            val containerWidthPx = constraints.maxWidth.coerceAtLeast(360)

            when {
                isLoading -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            CircularProgressIndicator(color = tokens.coral)
                            Text("Opening PDF…", color = chromeInk, style = MaterialTheme.typography.bodyMedium)
                        }
                    }
                }
                loadError != null -> {
                    Box(Modifier.fillMaxSize().padding(24.dp), contentAlignment = Alignment.Center) {
                        Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(10.dp)) {
                            Icon(Icons.Outlined.MenuBook, null, tint = tokens.coral, modifier = Modifier.size(48.dp))
                            Text(loadError!!, color = chromeInk, style = MaterialTheme.typography.bodyLarge)
                            TextButton(onClick = { onInspect(uri) }) { Text("Open in Inspector") }
                        }
                    }
                }
                pageCount == 0 -> {
                    Box(Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                        Text("This PDF has 0 readable pages.", color = chromeInk)
                    }
                }
                else -> {
                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .pointerInput(pageCount) {
                                awaitEachGesture {
                                    awaitFirstDown(requireUnconsumed = false)
                                    do {
                                        val event = awaitPointerEvent()
                                        val zoom = event.calculateZoom()
                                        val pan = event.calculatePan()
                                        if (event.changes.size > 1 || (scale > 1.02f && kotlin.math.abs(pan.x) > kotlin.math.abs(pan.y))) {
                                            val nextScale = (scale * zoom).coerceIn(1f, 3.5f)
                                            val maxX = ((nextScale - 1f) * size.width) / 2f
                                            val maxY = ((nextScale - 1f) * size.height) / 4f
                                            scale = nextScale
                                            panOffset = if (nextScale > 1.02f) {
                                                Offset(
                                                    (panOffset.x + pan.x).coerceIn(-maxX, maxX),
                                                    (panOffset.y + pan.y).coerceIn(-maxY, maxY)
                                                )
                                            } else Offset.Zero
                                            event.changes.forEach { if (it.positionChanged()) it.consume() }
                                        }
                                    } while (event.changes.any { it.pressed })
                                }
                            }
                    ) {
                        LazyColumn(
                            state = listState,
                            modifier = Modifier
                                .fillMaxSize()
                                .graphicsLayer {
                                    scaleX = scale
                                    scaleY = scale
                                    translationX = panOffset.x
                                    translationY = panOffset.y
                                },
                            contentPadding = PaddingValues(horizontal = 12.dp, vertical = 12.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            items(pageCount, key = { it }) { pageIdx ->
                                val session = holder ?: return@items
                                PdfPageTile(
                                    holder = session,
                                    pageIndex = pageIdx,
                                    targetWidthPx = minOf(containerWidthPx, 1440),
                                    colorFilter = colorFilter,
                                    paperBg = if (themeMode == PdfThemeMode.NIGHT) Color(0xFF1A1A1A) else Color.White
                                )
                            }
                        }

                        // Floating page pill
                        Surface(
                            color = Color.Black.copy(alpha = 0.72f),
                            shape = RoundedCornerShape(20.dp),
                            modifier = Modifier
                                .align(Alignment.BottomCenter)
                                .padding(bottom = 14.dp)
                        ) {
                            Row(
                                modifier = Modifier.padding(horizontal = 14.dp, vertical = 6.dp),
                                verticalAlignment = Alignment.CenterVertically,
                                horizontalArrangement = Arrangement.spacedBy(8.dp)
                            ) {
                                Text(
                                    text = "Page ${currentPageIndex + 1} / $pageCount",
                                    color = Color.White,
                                    style = MaterialTheme.typography.labelMedium
                                )
                                if (scale > 1.05f) {
                                    IconButton(
                                        onClick = { scale = 1f; panOffset = Offset.Zero },
                                        modifier = Modifier.size(32.dp)
                                    ) {
                                        Icon(Icons.Outlined.ZoomOutMap, "Reset zoom", tint = Color.White, modifier = Modifier.size(18.dp))
                                    }
                                }
                            }
                        }
                    }
                }
            }
        }
    }

    if (showJumpDialog && pageCount > 1) {
        var sliderValue by remember { mutableFloatStateOf((currentPageIndex + 1).toFloat()) }
        AlertDialog(
            onDismissRequest = { showJumpDialog = false },
            title = { Text("Jump to Page") },
            text = {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Text("Page ${sliderValue.roundToInt()} of $pageCount", fontWeight = FontWeight.Bold)
                    Slider(
                        value = sliderValue,
                        onValueChange = { sliderValue = it },
                        valueRange = 1f..pageCount.toFloat()
                    )
                }
            },
            confirmButton = {
                TextButton(onClick = {
                    val target = (sliderValue.roundToInt() - 1).coerceIn(0, pageCount - 1)
                    showJumpDialog = false
                    scope.launch { listState.scrollToItem(target) }
                }) { Text("Go") }
            },
            dismissButton = {
                TextButton(onClick = { showJumpDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun PdfPageTile(
    holder: PdfSessionHolder,
    pageIndex: Int,
    targetWidthPx: Int,
    colorFilter: ColorFilter?,
    paperBg: Color
) {
    var bitmap by remember(holder, pageIndex) { mutableStateOf(holder.cache.get(pageIndex)) }

    LaunchedEffect(holder, pageIndex, targetWidthPx) {
        if (bitmap != null) return@LaunchedEffect
        val rendered = withContext(Dispatchers.IO) {
            holder.mutex.withLock {
                holder.cache.get(pageIndex)?.let { return@withLock it }
                runCatching {
                    val page = holder.renderer.openPage(pageIndex)
                    try {
                        val width = targetWidthPx.coerceIn(480, 1440)
                        val ratio = page.height.toFloat() / page.width.toFloat().coerceAtLeast(1f)
                        val height = (width * ratio).toInt().coerceIn(320, 2400)
                        val bmp = Bitmap.createBitmap(width, height, Bitmap.Config.ARGB_8888)
                        AndroidCanvas(bmp).drawColor(AndroidColor.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        holder.cache.put(pageIndex, bmp)
                        bmp
                    } finally {
                        page.close()
                    }
                }.getOrNull()
            }
        }
        bitmap = rendered
    }

    Surface(
        shape = RoundedCornerShape(6.dp),
        color = paperBg,
        border = BorderStroke(1.dp, Color.Black.copy(alpha = 0.14f)),
        shadowElevation = 2.dp,
        modifier = Modifier.fillMaxWidth()
    ) {
        val bmp = bitmap
        if (bmp != null) {
            Image(
                bitmap = bmp.asImageBitmap(),
                contentDescription = "PDF page ${pageIndex + 1}",
                contentScale = ContentScale.FillWidth,
                colorFilter = colorFilter,
                modifier = Modifier.fillMaxWidth()
            )
        } else {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .aspectRatio(0.75f),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    CircularProgressIndicator(modifier = Modifier.size(24.dp), strokeWidth = 2.dp)
                    Text("Page ${pageIndex + 1}", style = MaterialTheme.typography.labelSmall, color = Color.Gray)
                }
            }
        }
    }
}

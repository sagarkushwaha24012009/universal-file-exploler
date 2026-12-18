package com.example.ui.screens

import android.content.Context
import android.media.ExifInterface
import android.net.Uri
import androidx.compose.animation.AnimatedVisibility
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.awaitEachGesture
import androidx.compose.foundation.gestures.awaitFirstDown
import androidx.compose.foundation.gestures.calculatePan
import androidx.compose.foundation.gestures.calculateZoom
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.pager.HorizontalPager
import androidx.compose.foundation.pager.rememberPagerState
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.RotateRight
import androidx.compose.material.icons.filled.Star
import androidx.compose.material.icons.outlined.BrokenImage
import androidx.compose.material.icons.outlined.DeleteOutline
import androidx.compose.material.icons.outlined.Hexagon
import androidx.compose.material.icons.outlined.Info
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.Share
import androidx.compose.material.icons.outlined.StarBorder
import androidx.compose.material.icons.outlined.Transform
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.HorizontalDivider
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.graphics.vector.ImageVector
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.input.pointer.positionChanged
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.layout.onSizeChanged
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.IntSize
import androidx.compose.ui.unit.dp
import coil.compose.SubcomposeAsyncImage
import coil.request.ImageRequest
import com.example.engine.FileEntryItem
import com.example.engine.FileIntelligenceEngine
import com.example.ui.theme.ObsidianBg
import com.example.util.ShareHelper
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale

@Composable
fun PhotoGalleryScreen(
    images: List<FileEntryItem>,
    initialIndex: Int,
    favoriteUris: Set<String>,
    onBack: () -> Unit,
    onToggleFavorite: (FileEntryItem) -> Unit,
    onInspect: (Uri) -> Unit,
    onConvert: (Uri) -> Unit,
    onDelete: (FileEntryItem) -> Unit,
    onShowMessage: (String) -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current

    if (images.isEmpty()) {
        Box(
            modifier = modifier.fillMaxSize().background(ObsidianBg),
            contentAlignment = Alignment.Center
        ) {
            Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Icon(Icons.Outlined.BrokenImage, null, tint = Color.White.copy(alpha = 0.7f), modifier = Modifier.size(48.dp))
                Text("No images to display", color = Color.White, style = MaterialTheme.typography.titleMedium)
                TextButton(onClick = onBack) { Text("Back", color = Color.White) }
            }
        }
        return
    }

    val safeInitial = initialIndex.coerceIn(0, images.lastIndex)
    val pagerState = rememberPagerState(initialPage = safeInitial, pageCount = { images.size })
    val currentEntry = images.getOrNull(pagerState.currentPage) ?: images.first()
    val isFavorite = currentEntry.uriString in favoriteUris

    var showChrome by remember { mutableStateOf(true) }
    var activeZoom by remember { mutableFloatStateOf(1f) }
    var rotationDeg by remember { mutableFloatStateOf(0f) }
    var overflowExpanded by remember { mutableStateOf(false) }
    var showInfoDialog by remember { mutableStateOf(false) }
    var showDeleteDialog by remember { mutableStateOf(false) }

    LaunchedEffect(pagerState.currentPage) {
        activeZoom = 1f
        rotationDeg = 0f
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        HorizontalPager(
            state = pagerState,
            userScrollEnabled = activeZoom <= 1.02f,
            modifier = Modifier.fillMaxSize()
        ) { page ->
            val entry = images[page]
            val pageRotation = if (page == pagerState.currentPage) rotationDeg else 0f
            ZoomablePhotoPage(
                uriString = entry.uriString,
                name = entry.name,
                rotationDeg = pageRotation,
                isActivePage = page == pagerState.currentPage,
                onZoomChanged = { z ->
                    if (page == pagerState.currentPage) activeZoom = z
                },
                onSingleTap = { showChrome = !showChrome }
            )
        }

        // Top Bar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.TopCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(
                    onClick = onBack,
                    modifier = Modifier.testTag("photo_back_button")
                ) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f).padding(horizontal = 4.dp)) {
                    Text(
                        text = currentEntry.name,
                        color = Color.White,
                        style = MaterialTheme.typography.titleMedium,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = "${pagerState.currentPage + 1} / ${images.size} • ${FileIntelligenceEngine.formatBytes(currentEntry.sizeBytes)}",
                        color = Color.White.copy(alpha = 0.72f),
                        style = MaterialTheme.typography.labelSmall
                    )
                }
                IconButton(
                    onClick = { onToggleFavorite(currentEntry) },
                    modifier = Modifier.testTag("photo_favorite_button")
                ) {
                    Icon(
                        imageVector = if (isFavorite) Icons.Filled.Star else Icons.Outlined.StarBorder,
                        contentDescription = if (isFavorite) "Remove favorite" else "Add favorite",
                        tint = if (isFavorite) Color(0xFFFFD54F) else Color.White
                    )
                }
                Box {
                    IconButton(
                        onClick = { overflowExpanded = true },
                        modifier = Modifier.testTag("photo_more_button")
                    ) {
                        Icon(Icons.Outlined.MoreVert, "More actions", tint = Color.White)
                    }
                    DropdownMenu(
                        expanded = overflowExpanded,
                        onDismissRequest = { overflowExpanded = false }
                    ) {
                        DropdownMenuItem(
                            text = { Text("Inspect (Meta / Hash / Hex)") },
                            leadingIcon = { Icon(Icons.Outlined.Hexagon, null) },
                            onClick = {
                                overflowExpanded = false
                                onInspect(Uri.parse(currentEntry.uriString))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Convert Image") },
                            leadingIcon = { Icon(Icons.Outlined.Transform, null) },
                            onClick = {
                                overflowExpanded = false
                                onConvert(Uri.parse(currentEntry.uriString))
                            }
                        )
                        DropdownMenuItem(
                            text = { Text("Photo Info & EXIF") },
                            leadingIcon = { Icon(Icons.Outlined.Info, null) },
                            onClick = {
                                overflowExpanded = false
                                showInfoDialog = true
                            }
                        )
                    }
                }
            }
        }

        // Bottom Action Bar
        AnimatedVisibility(
            visible = showChrome,
            enter = fadeIn(),
            exit = fadeOut(),
            modifier = Modifier.align(Alignment.BottomCenter)
        ) {
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .navigationBarsPadding()
                    .padding(horizontal = 8.dp, vertical = 6.dp),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                GalleryBottomAction(
                    icon = Icons.Outlined.Share,
                    label = "Share",
                    testTag = "photo_share_button",
                    onClick = {
                        val ok = ShareHelper.shareFile(
                            context = context,
                            uriString = currentEntry.uriString,
                            mimeType = currentEntry.mimeType.ifBlank { "image/*" },
                            title = "Share ${currentEntry.name}"
                        )
                        if (!ok) onShowMessage("Unable to share this image.")
                    }
                )
                GalleryBottomAction(
                    icon = Icons.AutoMirrored.Outlined.RotateRight,
                    label = "Rotate",
                    testTag = "photo_rotate_button",
                    onClick = { rotationDeg = (rotationDeg + 90f) % 360f }
                )
                GalleryBottomAction(
                    icon = Icons.Outlined.Info,
                    label = "Info",
                    testTag = "photo_info_button",
                    onClick = { showInfoDialog = true }
                )
                GalleryBottomAction(
                    icon = Icons.Outlined.Transform,
                    label = "Convert",
                    testTag = "photo_convert_button",
                    onClick = { onConvert(Uri.parse(currentEntry.uriString)) }
                )
                if (currentEntry.canDelete) {
                    GalleryBottomAction(
                        icon = Icons.Outlined.DeleteOutline,
                        label = "Delete",
                        testTag = "photo_delete_button",
                        tint = Color(0xFFFF8A80),
                        onClick = { showDeleteDialog = true }
                    )
                }
            }
        }
    }

    if (showInfoDialog) {
        PhotoExifDialog(
            entry = currentEntry,
            onInspect = {
                showInfoDialog = false
                onInspect(Uri.parse(currentEntry.uriString))
            },
            onDismiss = { showInfoDialog = false }
        )
    }

    if (showDeleteDialog) {
        AlertDialog(
            onDismissRequest = { showDeleteDialog = false },
            title = { Text("Delete Photo?") },
            text = { Text("Permanently remove \"${currentEntry.name}\" from storage?") },
            confirmButton = {
                TextButton(onClick = {
                    showDeleteDialog = false
                    onDelete(currentEntry)
                }) {
                    Text("Delete", color = MaterialTheme.colorScheme.error)
                }
            },
            dismissButton = {
                TextButton(onClick = { showDeleteDialog = false }) { Text("Cancel") }
            }
        )
    }
}

@Composable
private fun ZoomablePhotoPage(
    uriString: String,
    name: String,
    rotationDeg: Float,
    isActivePage: Boolean,
    onZoomChanged: (Float) -> Unit,
    onSingleTap: () -> Unit
) {
    val context = LocalContext.current
    var scale by remember { mutableFloatStateOf(1f) }
    var offset by remember { mutableStateOf(Offset.Zero) }
    var containerSize by remember { mutableStateOf(IntSize.Zero) }

    LaunchedEffect(isActivePage) {
        if (!isActivePage) {
            scale = 1f
            offset = Offset.Zero
        }
    }

    fun clampOffset(raw: Offset, targetScale: Float): Offset {
        if (targetScale <= 1f || containerSize.width == 0 || containerSize.height == 0) return Offset.Zero
        val maxX = ((targetScale - 1f) * containerSize.width) / 2f
        val maxY = ((targetScale - 1f) * containerSize.height) / 2f
        return Offset(raw.x.coerceIn(-maxX, maxX), raw.y.coerceIn(-maxY, maxY))
    }

    Box(
        modifier = Modifier
            .fillMaxSize()
            .onSizeChanged { containerSize = it }
            .pointerInput(uriString) {
                detectTapGestures(
                    onTap = { onSingleTap() },
                    onDoubleTap = {
                        if (scale > 1.2f) {
                            scale = 1f
                            offset = Offset.Zero
                        } else {
                            scale = 2.5f
                        }
                        onZoomChanged(scale)
                    }
                )
            }
            .pointerInput(uriString) {
                // Only consume multi-touch pinch or single-finger pan while zoomed so HorizontalPager can swipe at 1x
                awaitEachGesture {
                    awaitFirstDown(requireUnconsumed = false)
                    do {
                        val event = awaitPointerEvent()
                        val zoomChange = event.calculateZoom()
                        val panChange = event.calculatePan()
                        val multiTouch = event.changes.size > 1
                        if (multiTouch || scale > 1.02f) {
                            val newScale = (scale * zoomChange).coerceIn(1f, 5f)
                            val newOffset = if (newScale > 1.02f) {
                                clampOffset(offset + panChange, newScale)
                            } else Offset.Zero
                            if (newScale != scale || newOffset != offset) {
                                scale = newScale
                                offset = newOffset
                                onZoomChanged(scale)
                                event.changes.forEach { if (it.positionChanged()) it.consume() }
                            }
                        }
                    } while (event.changes.any { it.pressed })
                }
            },
        contentAlignment = Alignment.Center
    ) {
        SubcomposeAsyncImage(
            model = remember(uriString) {
                ImageRequest.Builder(context)
                    .data(Uri.parse(uriString))
                    .crossfade(true)
                    .build()
            },
            contentDescription = name,
            contentScale = ContentScale.Fit,
            modifier = Modifier
                .fillMaxSize()
                .graphicsLayer {
                    scaleX = scale
                    scaleY = scale
                    translationX = offset.x
                    translationY = offset.y
                    rotationZ = rotationDeg
                },
            error = {
                Column(horizontalAlignment = Alignment.CenterHorizontally, verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Icon(Icons.Outlined.BrokenImage, null, tint = Color.White.copy(alpha = 0.6f), modifier = Modifier.size(48.dp))
                    Text("Unable to decode image preview", color = Color.White.copy(alpha = 0.75f))
                }
            }
        )
    }
}

@Composable
private fun GalleryBottomAction(
    icon: ImageVector,
    label: String,
    testTag: String,
    tint: Color = Color.White,
    onClick: () -> Unit
) {
    Surface(
        onClick = onClick,
        color = Color.Transparent,
        shape = RoundedCornerShape(10.dp),
        modifier = Modifier.testTag(testTag)
    ) {
        Column(
            modifier = Modifier.padding(horizontal = 12.dp, vertical = 8.dp),
            horizontalAlignment = Alignment.CenterHorizontally,
            verticalArrangement = Arrangement.spacedBy(2.dp)
        ) {
            Icon(icon, contentDescription = label, tint = tint, modifier = Modifier.size(22.dp))
            Text(label, color = tint, style = MaterialTheme.typography.labelSmall)
        }
    }
}

@Composable
private fun PhotoExifDialog(
    entry: FileEntryItem,
    onInspect: () -> Unit,
    onDismiss: () -> Unit
) {
    val context = LocalContext.current
    var exifPairs by remember(entry.uriString) { mutableStateOf<List<Pair<String, String>>>(emptyList()) }

    LaunchedEffect(entry.uriString) {
        exifPairs = readPhotoMetadata(context, entry)
    }

    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Photo Info", fontWeight = FontWeight.Bold) },
        text = {
            Column(
                modifier = Modifier.verticalScroll(rememberScrollState()),
                verticalArrangement = Arrangement.spacedBy(6.dp)
            ) {
                exifPairs.forEach { (k, v) ->
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(k, style = MaterialTheme.typography.labelMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
                        Spacer(Modifier.size(12.dp))
                        Text(
                            v,
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurface,
                            maxLines = 2,
                            overflow = TextOverflow.Ellipsis
                        )
                    }
                    HorizontalDivider(color = MaterialTheme.colorScheme.outlineVariant.copy(alpha = 0.4f))
                }
                Spacer(Modifier.height(4.dp))
            }
        },
        confirmButton = {
            TextButton(onClick = onInspect) { Text("Inspect Hex / Hash") }
        },
        dismissButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

private suspend fun readPhotoMetadata(context: Context, entry: FileEntryItem): List<Pair<String, String>> =
    withContext(Dispatchers.IO) {
        val list = mutableListOf<Pair<String, String>>()
        list.add("Name" to entry.name)
        list.add("Size" to FileIntelligenceEngine.formatBytes(entry.sizeBytes))
        list.add("MIME" to entry.mimeType.ifBlank { "image/*" })
        if (entry.lastModifiedMillis > 0L) {
            val fmt = SimpleDateFormat("yyyy-MM-dd HH:mm", Locale.getDefault())
            list.add("Modified" to fmt.format(Date(entry.lastModifiedMillis)))
        }
        val uri = Uri.parse(entry.uriString)
        if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
            list.add("Path" to uri.path!!)
        }
        runCatching {
            context.contentResolver.openInputStream(uri)?.use { stream ->
                val exif = ExifInterface(stream)
                fun add(label: String, tag: String) {
                    val value = exif.getAttribute(tag)
                    if (!value.isNullOrBlank()) list.add(label to value)
                }
                val w = exif.getAttribute(ExifInterface.TAG_IMAGE_WIDTH)
                val h = exif.getAttribute(ExifInterface.TAG_IMAGE_LENGTH)
                if (!w.isNullOrBlank() && !h.isNullOrBlank()) list.add("Dimensions" to "${w} × ${h}")
                add("Camera Make", ExifInterface.TAG_MAKE)
                add("Camera Model", ExifInterface.TAG_MODEL)
                add("Captured", ExifInterface.TAG_DATETIME_ORIGINAL)
                add("Aperture", ExifInterface.TAG_F_NUMBER)
                add("Exposure", ExifInterface.TAG_EXPOSURE_TIME)
                add("ISO", ExifInterface.TAG_ISO_SPEED_RATINGS)
                add("Orientation", ExifInterface.TAG_ORIENTATION)
                add("GPS Lat", ExifInterface.TAG_GPS_LATITUDE)
                add("GPS Lon", ExifInterface.TAG_GPS_LONGITUDE)
            }
        }
        list
    }

package com.example.ui.screens

import android.app.Activity
import android.content.Context
import android.content.pm.ActivityInfo
import android.media.AudioManager
import android.net.Uri
import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.gestures.detectHorizontalDragGestures
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.gestures.detectTransformGestures
import androidx.compose.foundation.gestures.detectVerticalDragGestures
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.aspectRatio
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.statusBarsPadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.outlined.ArrowBack
import androidx.compose.material.icons.automirrored.outlined.QueueMusic
import androidx.compose.material.icons.outlined.AspectRatio
import androidx.compose.material.icons.outlined.Bedtime
import androidx.compose.material.icons.outlined.BrightnessMedium
import androidx.compose.material.icons.outlined.FastForward
import androidx.compose.material.icons.outlined.FastRewind
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Lock
import androidx.compose.material.icons.outlined.LockOpen
import androidx.compose.material.icons.outlined.MoreVert
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Repeat
import androidx.compose.material.icons.outlined.RepeatOne
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material.icons.outlined.Search
import androidx.compose.material.icons.outlined.Shuffle
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Speed
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material.icons.outlined.Tune
import androidx.compose.material.icons.outlined.VolumeUp
import androidx.compose.material.icons.outlined.ZoomIn
import androidx.compose.material3.DropdownMenu
import androidx.compose.material3.DropdownMenuItem
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.SliderDefaults
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableFloatStateOf
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.compose.ui.viewinterop.AndroidView
import androidx.core.view.WindowCompat
import androidx.core.view.WindowInsetsCompat
import androidx.core.view.WindowInsetsControllerCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.media3.common.util.UnstableApi
import androidx.media3.ui.AspectRatioFrameLayout
import androidx.media3.ui.PlayerView
import com.example.data.local.AspectRatioMode
import com.example.data.local.PlayerStylePrefs
import com.example.data.local.SubtitleColorOption
import com.example.data.local.SubtitleSizeOption
import com.example.engine.SubtitleParser
import com.example.media.MediaPlaybackController
import com.example.media.RepeatMode
import com.example.media.SleepTimerOption
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisErrorCard
import com.example.ui.components.MemphisSectionHeader
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlin.math.abs

@Composable
fun PlayerScreen(
    stylePrefs: PlayerStylePrefs,
    onUpdateSubtitleSize: (SubtitleSizeOption) -> Unit,
    onUpdateSubtitleColor: (SubtitleColorOption) -> Unit,
    onUpdateSubtitleOpacity: (Float) -> Unit,
    onUpdateAspectRatio: (AspectRatioMode) -> Unit,
    onPickMedia: () -> Unit,
    onPickSubtitle: () -> Unit,
    onInspectCurrent: (Uri) -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val snapshot by MediaPlaybackController.state.collectAsStateWithLifecycle()
    val currentTrack = snapshot.currentTrack

    if (currentTrack == null) {
        Box(modifier = modifier.fillMaxSize().padding(16.dp), contentAlignment = Alignment.Center) {
            MemphisEmptyState(
                icon = Icons.Outlined.MusicNote,
                title = "MX Media Studio",
                message = "Tap any video or audio file in Files to launch the full-screen Media3 ExoPlayer with gestures, subtitles, track switching, and resume memory.",
                actionLabel = "Open Media File",
                onAction = onPickMedia
            )
        }
        return
    }

    if (currentTrack.isVideo) {
        MxFullScreenVideoPlayer(
            stylePrefs = stylePrefs,
            onUpdateSubtitleSize = onUpdateSubtitleSize,
            onUpdateSubtitleColor = onUpdateSubtitleColor,
            onUpdateSubtitleOpacity = onUpdateSubtitleOpacity,
            onUpdateAspectRatio = onUpdateAspectRatio,
            onPickMedia = onPickMedia,
            onPickSubtitle = onPickSubtitle,
            onInspectCurrent = { onInspectCurrent(Uri.parse(currentTrack.uriString)) },
            onBack = onBack,
            modifier = modifier
        )
    } else {
        AudioNowPlayingView(
            onPickMedia = onPickMedia,
            onInspectCurrent = { onInspectCurrent(Uri.parse(currentTrack.uriString)) },
            modifier = modifier
        )
    }
}

@androidx.annotation.OptIn(UnstableApi::class)
@Composable
private fun MxFullScreenVideoPlayer(
    stylePrefs: PlayerStylePrefs,
    onUpdateSubtitleSize: (SubtitleSizeOption) -> Unit,
    onUpdateSubtitleColor: (SubtitleColorOption) -> Unit,
    onUpdateSubtitleOpacity: (Float) -> Unit,
    onUpdateAspectRatio: (AspectRatioMode) -> Unit,
    onPickMedia: () -> Unit,
    onPickSubtitle: () -> Unit,
    onInspectCurrent: () -> Unit,
    onBack: () -> Unit,
    modifier: Modifier = Modifier
) {
    val context = LocalContext.current
    val activity = context as? Activity
    val tokens = LocalStudioTokens.current
    val audioManager = remember(context) { context.getSystemService(Context.AUDIO_SERVICE) as AudioManager }
    val snapshot by MediaPlaybackController.state.collectAsStateWithLifecycle()
    val player = remember(context) { MediaPlaybackController.getOrCreatePlayer(context) }
    val track = snapshot.currentTrack ?: return

    var hudVisible by remember { mutableStateOf(true) }
    var controlsLocked by remember { mutableStateOf(false) }
    var isLandscapeLocked by remember { mutableStateOf(false) }
    var zoomScale by remember { mutableFloatStateOf(1f) }
    var panOffset by remember { mutableStateOf(Offset.Zero) }
    var brightnessLevel by remember { mutableFloatStateOf(0.5f) }
    var gestureHud by remember { mutableStateOf<Pair<String, String>?>(null) }
    var pendingSeekAccumMs by remember { mutableLongStateOf(0L) }
    var showTracksDialog by remember { mutableStateOf(false) }
    var showSubStyleDialog by remember { mutableStateOf(false) }
    var showSpeedSleepDialog by remember { mutableStateOf(false) }
    var showQueueDialog by remember { mutableStateOf(false) }
    var showMoreMenu by remember { mutableStateOf(false) }

    val activeCueText = remember(snapshot.subtitles, snapshot.positionMs, snapshot.subtitleOffsetMs) {
        SubtitleParser.activeCueText(snapshot.subtitles, snapshot.positionMs - snapshot.subtitleOffsetMs)
    }

    // Immersive full-screen system bars toggle + safe restore on exit
    DisposableEffect(activity) {
        val window = activity?.window
        val controller = if (window != null) WindowCompat.getInsetsController(window, window.decorView) else null
        controller?.systemBarsBehavior = WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
        controller?.hide(WindowInsetsCompat.Type.systemBars())
        onDispose {
            controller?.show(WindowInsetsCompat.Type.systemBars())
            activity?.requestedOrientation = ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(isLandscapeLocked) {
        activity?.requestedOrientation = if (isLandscapeLocked) {
            ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
        } else {
            ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
        }
    }

    LaunchedEffect(hudVisible, snapshot.isPlaying, controlsLocked) {
        if (hudVisible && snapshot.isPlaying && !controlsLocked) {
            delay(3_500L)
            hudVisible = false
        }
    }

    LaunchedEffect(gestureHud) {
        if (gestureHud != null) {
            delay(950L)
            gestureHud = null
        }
    }

    LaunchedEffect(snapshot.resumedFromMs) {
        val resumed = snapshot.resumedFromMs ?: return@LaunchedEffect
        gestureHud = "seek" to "Resumed at ${formatMs(resumed)}"
        MediaPlaybackController.clearResumedToast()
    }

    val resizeMode = when (snapshot.aspectRatioMode) {
        AspectRatioMode.FIT -> AspectRatioFrameLayout.RESIZE_MODE_FIT
        AspectRatioMode.CROP -> AspectRatioFrameLayout.RESIZE_MODE_ZOOM
        AspectRatioMode.STRETCH -> AspectRatioFrameLayout.RESIZE_MODE_FILL
        AspectRatioMode.RATIO_16_9, AspectRatioMode.RATIO_4_3 -> AspectRatioFrameLayout.RESIZE_MODE_FILL
    }
    val surfaceBoxModifier = when (snapshot.aspectRatioMode) {
        AspectRatioMode.RATIO_16_9 -> Modifier.fillMaxWidth().aspectRatio(16f / 9f)
        AspectRatioMode.RATIO_4_3 -> Modifier.fillMaxWidth().aspectRatio(4f / 3f)
        else -> Modifier.fillMaxSize()
    }

    Box(
        modifier = modifier
            .fillMaxSize()
            .background(ObsidianBg)
    ) {
        // Video Surface
        Box(
            modifier = surfaceBoxModifier
                .align(Alignment.Center)
                .graphicsLayer {
                    scaleX = zoomScale
                    scaleY = zoomScale
                    translationX = panOffset.x
                    translationY = panOffset.y
                }
        ) {
            AndroidView(
                factory = { ctx ->
                    PlayerView(ctx).apply {
                        useController = false
                        keepScreenOn = true
                        this.player = player
                        this.resizeMode = resizeMode
                    }
                },
                update = { view ->
                    if (view.player !== player) view.player = player
                    view.resizeMode = resizeMode
                },
                modifier = Modifier.fillMaxSize()
            )
        }

        // Gesture Interceptor Layer
        Box(
            modifier = Modifier
                .fillMaxSize()
                .pointerInput(controlsLocked) {
                    detectTapGestures(
                        onTap = { hudVisible = !hudVisible },
                        onDoubleTap = { offset ->
                            if (controlsLocked) return@detectTapGestures
                            val isLeft = offset.x < size.width / 2f
                            if (isLeft) {
                                MediaPlaybackController.seekBy(-10_000L)
                                gestureHud = "rewind" to "-10s"
                            } else {
                                MediaPlaybackController.seekBy(10_000L)
                                gestureHud = "seek" to "+10s"
                            }
                        }
                    )
                }
                .pointerInput(controlsLocked) {
                    if (controlsLocked) return@pointerInput
                    detectTransformGestures { _, pan, zoom, _ ->
                        if (zoom != 1f || zoomScale > 1.02f) {
                            val next = (zoomScale * zoom).coerceIn(1f, 4f)
                            zoomScale = next
                            panOffset = if (next > 1.02f) panOffset + pan else Offset.Zero
                            gestureHud = "zoom" to "Zoom ${"%.1f".format(next)}x"
                        }
                    }
                }
                .pointerInput(controlsLocked, zoomScale) {
                    if (controlsLocked || zoomScale > 1.05f) return@pointerInput
                    detectVerticalDragGestures { change, dragAmount ->
                        change.consume()
                        val isLeft = change.position.x < size.width / 2f
                        val delta = -dragAmount / size.height.coerceAtLeast(1)
                        if (isLeft) {
                            val lp = activity?.window?.attributes
                            val cur = if (lp != null && lp.screenBrightness >= 0f) lp.screenBrightness else brightnessLevel
                            val next = (cur + delta).coerceIn(0.05f, 1f)
                            brightnessLevel = next
                            if (activity != null && lp != null) {
                                lp.screenBrightness = next
                                activity.window.attributes = lp
                            }
                            gestureHud = "brightness" to "Brightness ${(next * 100).toInt()}%"
                        } else {
                            val maxVol = audioManager.getStreamMaxVolume(AudioManager.STREAM_MUSIC).coerceAtLeast(1)
                            val curVol = audioManager.getStreamVolume(AudioManager.STREAM_MUSIC)
                            val step = if (abs(delta) > 0.03f) (if (delta > 0) 1 else -1) else 0
                            if (step != 0) {
                                val nextVol = (curVol + step).coerceIn(0, maxVol)
                                audioManager.setStreamVolume(AudioManager.STREAM_MUSIC, nextVol, 0)
                                gestureHud = "volume" to "Volume ${(nextVol * 100 / maxVol)}%"
                            }
                        }
                    }
                }
                .pointerInput(controlsLocked, zoomScale) {
                    if (controlsLocked || zoomScale > 1.05f) return@pointerInput
                    detectHorizontalDragGestures(
                        onDragStart = { pendingSeekAccumMs = 0L },
                        onHorizontalDrag = { change, dragAmount ->
                            change.consume()
                            pendingSeekAccumMs += (dragAmount * 55L).toLong()
                            val secs = pendingSeekAccumMs / 1000L
                            val target = (snapshot.positionMs + pendingSeekAccumMs).coerceIn(0L, snapshot.durationMs.coerceAtLeast(0L))
                            val sign = if (secs >= 0) "+" else ""
                            gestureHud = "seek" to "${formatMs(target)} ($sign${secs}s)"
                        },
                        onDragEnd = {
                            if (abs(pendingSeekAccumMs) > 400L) {
                                MediaPlaybackController.seekBy(pendingSeekAccumMs)
                            }
                            pendingSeekAccumMs = 0L
                        }
                    )
                }
        )

        // External Time-Synced Subtitle Caption Overlay (with user size, color & bg opacity!)
        activeCueText?.let { cue ->
            Box(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .padding(horizontal = 24.dp, vertical = if (hudVisible && !controlsLocked) 128.dp else 32.dp)
                    .background(
                        Color.Black.copy(alpha = stylePrefs.subtitleBgOpacity),
                        RoundedCornerShape(8.dp)
                    )
                    .padding(horizontal = 12.dp, vertical = 6.dp)
            ) {
                Text(
                    text = cue,
                    color = Color(stylePrefs.subtitleColor.argb),
                    fontSize = stylePrefs.subtitleSize.sp.sp,
                    textAlign = TextAlign.Center
                )
            }
        }

        // Error Overlay
        snapshot.errorMessage?.let { err ->
            Box(modifier = Modifier.align(Alignment.Center).padding(24.dp)) {
                MemphisErrorCard(message = err, retryLabel = "Inspect File", onRetry = onInspectCurrent)
            }
        }

        // Gesture Feedback Pill
        gestureHud?.let { (iconKey, text) ->
            Surface(
                shape = RoundedCornerShape(12.dp),
                color = tokens.yellow,
                border = BorderStroke(2.dp, tokens.borderColor),
                modifier = Modifier.align(Alignment.Center)
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    modifier = Modifier.padding(horizontal = 16.dp, vertical = 10.dp)
                ) {
                    val icon = when (iconKey) {
                        "brightness" -> Icons.Outlined.BrightnessMedium
                        "volume" -> Icons.Outlined.VolumeUp
                        "rewind" -> Icons.Outlined.FastRewind
                        "zoom" -> Icons.Outlined.ZoomIn
                        "aspect" -> Icons.Outlined.AspectRatio
                        else -> Icons.Outlined.FastForward
                    }
                    Icon(icon, contentDescription = null, tint = tokens.ink, modifier = Modifier.size(20.dp))
                    Spacer(Modifier.width(8.dp))
                    Text(text, style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                }
            }
        }

        // When locked: show only Unlock floating pill
        if (controlsLocked) {
            if (hudVisible) {
                Surface(
                    onClick = { controlsLocked = false },
                    shape = RoundedCornerShape(12.dp),
                    color = tokens.coral,
                    border = BorderStroke(2.dp, tokens.borderColor),
                    modifier = Modifier
                        .align(Alignment.TopStart)
                        .statusBarsPadding()
                        .padding(16.dp)
                        .size(48.dp)
                        .testTag("mx_unlock_button")
                ) {
                    Box(contentAlignment = Alignment.Center) {
                        Icon(Icons.Outlined.Lock, contentDescription = "Unlock screen controls", tint = Color.White)
                    }
                }
            }
        } else if (hudVisible) {
            // Top Floating HUD Bar
            Row(
                modifier = Modifier
                    .align(Alignment.TopCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.65f))
                    .statusBarsPadding()
                    .padding(horizontal = 4.dp, vertical = 6.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                IconButton(onClick = onBack) {
                    Icon(Icons.AutoMirrored.Outlined.ArrowBack, contentDescription = "Back", tint = Color.White)
                }
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.titleMedium,
                        color = Color.White,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(snapshot.aspectRatioMode.label)
                            if (snapshot.playbackSpeed != 1.0f) append(" • ${snapshot.playbackSpeed}x")
                            if (snapshot.subtitleLabel != null) append(" • SRT/VTT")
                        },
                        style = MaterialTheme.typography.labelSmall,
                        color = tokens.yellow
                    )
                }
                IconButton(onClick = { showTracksDialog = true }, modifier = Modifier.testTag("mx_tracks_button")) {
                    Icon(Icons.Outlined.Subtitles, contentDescription = "Audio & subtitle tracks", tint = Color.White)
                }
                IconButton(onClick = { showSubStyleDialog = true }, modifier = Modifier.testTag("mx_sub_style_button")) {
                    Icon(Icons.Outlined.Tune, contentDescription = "Subtitle style & sync", tint = Color.White)
                }
                IconButton(onClick = { isLandscapeLocked = !isLandscapeLocked }, modifier = Modifier.testTag("mx_rotate_button")) {
                    Icon(
                        Icons.Outlined.ScreenRotation,
                        contentDescription = "Toggle landscape lock",
                        tint = if (isLandscapeLocked) tokens.yellow else Color.White
                    )
                }
                Box {
                    IconButton(onClick = { showMoreMenu = true }) {
                        Icon(Icons.Outlined.MoreVert, contentDescription = "More video options", tint = Color.White)
                    }
                    DropdownMenu(expanded = showMoreMenu, onDismissRequest = { showMoreMenu = false }) {
                        DropdownMenuItem(
                            text = { Text("Inspect (Meta / Hex / Hash)") },
                            leadingIcon = { Icon(Icons.Outlined.Search, null) },
                            onClick = { showMoreMenu = false; onInspectCurrent() }
                        )
                        DropdownMenuItem(
                            text = { Text("Open Another Media File") },
                            leadingIcon = { Icon(Icons.Outlined.FolderOpen, null) },
                            onClick = { showMoreMenu = false; onPickMedia() }
                        )
                    }
                }
            }

            // Bottom Floating HUD Bar
            Column(
                modifier = Modifier
                    .align(Alignment.BottomCenter)
                    .fillMaxWidth()
                    .background(Color.Black.copy(alpha = 0.7f))
                    .navigationBarsPadding()
                    .padding(horizontal = 12.dp, vertical = 8.dp),
                verticalArrangement = Arrangement.spacedBy(4.dp)
            ) {
                Row(
                    modifier = Modifier.fillMaxWidth(),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    Text(formatMs(snapshot.positionMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                    Slider(
                        value = if (snapshot.durationMs > 0L) (snapshot.positionMs.toFloat() / snapshot.durationMs).coerceIn(0f, 1f) else 0f,
                        onValueChange = { MediaPlaybackController.seekTo((it * snapshot.durationMs).toLong()) },
                        colors = SliderDefaults.colors(
                            thumbColor = tokens.coral,
                            activeTrackColor = tokens.coral,
                            inactiveTrackColor = Color.White.copy(alpha = 0.35f)
                        ),
                        modifier = Modifier.weight(1f).padding(horizontal = 8.dp)
                    )
                    Text(formatMs(snapshot.durationMs), style = MaterialTheme.typography.labelSmall, color = Color.White)
                }

                Row(
                    modifier = Modifier.fillMaxWidth(),
                    horizontalArrangement = Arrangement.SpaceBetween,
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    IconButton(onClick = { controlsLocked = true }, modifier = Modifier.testTag("mx_lock_button")) {
                        Icon(Icons.Outlined.LockOpen, contentDescription = "Lock screen controls", tint = Color.White)
                    }
                    IconButton(onClick = { MediaPlaybackController.playPrevious() }) {
                        Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous", tint = Color.White)
                    }
                    Surface(
                        onClick = { MediaPlaybackController.togglePlayPause() },
                        shape = RoundedCornerShape(14.dp),
                        color = tokens.coral,
                        border = BorderStroke(2.dp, tokens.borderColor),
                        modifier = Modifier.size(52.dp).testTag("player_play_pause_button")
                    ) {
                        Box(contentAlignment = Alignment.Center) {
                            Icon(
                                imageVector = if (snapshot.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                                contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                                tint = Color.White,
                                modifier = Modifier.size(28.dp)
                            )
                        }
                    }
                    IconButton(onClick = { MediaPlaybackController.playNext() }) {
                        Icon(Icons.Outlined.SkipNext, contentDescription = "Next", tint = Color.White)
                    }
                    IconButton(onClick = {
                        val next = MediaPlaybackController.cycleAspectRatio()
                        onUpdateAspectRatio(next)
                        gestureHud = "aspect" to "Aspect: ${next.label}"
                    }, modifier = Modifier.testTag("mx_aspect_button")) {
                        Icon(Icons.Outlined.AspectRatio, contentDescription = "Cycle aspect ratio", tint = Color.White)
                    }
                    IconButton(onClick = { showSpeedSleepDialog = true }, modifier = Modifier.testTag("mx_speed_button")) {
                        Icon(Icons.Outlined.Speed, contentDescription = "Speed, loop and sleep timer", tint = Color.White)
                    }
                    if (snapshot.queue.size > 1) {
                        IconButton(onClick = { showQueueDialog = true }) {
                            Icon(Icons.AutoMirrored.Outlined.QueueMusic, contentDescription = "Playlist queue", tint = Color.White)
                        }
                    }
                }
            }
        }
    }

    if (showTracksDialog) {
        MxTracksDialog(
            snapshot = snapshot,
            onPickExternalSubtitle = onPickSubtitle,
            onDismiss = { showTracksDialog = false }
        )
    }
    if (showSubStyleDialog) {
        MxSubtitleStyleDialog(
            stylePrefs = stylePrefs,
            subtitleOffsetMs = snapshot.subtitleOffsetMs,
            onUpdateSize = onUpdateSubtitleSize,
            onUpdateColor = onUpdateSubtitleColor,
            onUpdateOpacity = onUpdateSubtitleOpacity,
            onDismiss = { showSubStyleDialog = false }
        )
    }
    if (showSpeedSleepDialog) {
        MxSpeedSleepDialog(snapshot = snapshot, onDismiss = { showSpeedSleepDialog = false })
    }
    if (showQueueDialog) {
        MxQueueDialog(
            snapshot = snapshot,
            onSelectIndex = { MediaPlaybackController.playTrackAt(context, it) },
            onDismiss = { showQueueDialog = false }
        )
    }
}

@Composable
private fun AudioNowPlayingView(
    onPickMedia: () -> Unit,
    onInspectCurrent: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current
    val snapshot by MediaPlaybackController.state.collectAsStateWithLifecycle()
    val track = snapshot.currentTrack ?: return

    LazyColumn(
        modifier = modifier.fillMaxSize().widthIn(max = 900.dp),
        contentPadding = PaddingValues(16.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp)
    ) {
        item {
            MemphisCard(containerColor = tokens.cardSurface, showShadow = true) {
                Row(modifier = Modifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    Column(modifier = Modifier.weight(1f)) {
                        MemphisBadge("AUDIO • MEDIA3 BACKGROUND", tokens.teal, monospace = true)
                        Spacer(Modifier.height(6.dp))
                        Text(track.title, style = MaterialTheme.typography.titleLarge, color = tokens.ink, maxLines = 2, overflow = TextOverflow.Ellipsis)
                        Text(track.folderLabel, style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                    }
                    IconButton(onClick = onInspectCurrent) {
                        Icon(Icons.Outlined.Search, contentDescription = "Inspect audio file", tint = tokens.ink)
                    }
                    IconButton(onClick = onPickMedia) {
                        Icon(Icons.Outlined.FolderOpen, contentDescription = "Open media file", tint = tokens.ink)
                    }
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.tealSoft, showShadow = true) {
                Canvas(modifier = Modifier.fillMaxWidth().height(110.dp)) {
                    val bars = 30
                    val gap = 4.dp.toPx()
                    val bw = (size.width - gap * (bars - 1)) / bars
                    val ratio = if (snapshot.durationMs > 0L) snapshot.positionMs.toFloat() / snapshot.durationMs else 0f
                    for (i in 0 until bars) {
                        val hFrac = (kotlin.math.sin(i * 0.7 + snapshot.positionMs / 360.0) * 0.35 + 0.55).toFloat()
                        val bh = size.height * hFrac.coerceIn(0.16f, 0.92f)
                        drawRoundRect(
                            color = if (i.toFloat() / bars <= ratio) tokens.coral else tokens.cardSurface,
                            topLeft = Offset(i * (bw + gap), (size.height - bh) / 2f),
                            size = Size(bw, bh),
                            cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                        )
                    }
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween) {
                        Text(formatMs(snapshot.positionMs), style = MaterialTheme.typography.labelMedium, color = tokens.ink)
                        Text(formatMs(snapshot.durationMs), style = MaterialTheme.typography.labelMedium, color = tokens.mutedText)
                    }
                    Slider(
                        value = if (snapshot.durationMs > 0L) (snapshot.positionMs.toFloat() / snapshot.durationMs).coerceIn(0f, 1f) else 0f,
                        onValueChange = { MediaPlaybackController.seekTo((it * snapshot.durationMs).toLong()) }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceEvenly,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        IconButton(onClick = { MediaPlaybackController.toggleShuffle() }) {
                            Icon(Icons.Outlined.Shuffle, "Shuffle", tint = if (snapshot.shuffleEnabled) tokens.coral else tokens.mutedText)
                        }
                        IconButton(onClick = { MediaPlaybackController.playPrevious() }) {
                            Icon(Icons.Outlined.SkipPrevious, "Previous", tint = tokens.ink)
                        }
                        Surface(
                            onClick = { MediaPlaybackController.togglePlayPause() },
                            shape = RoundedCornerShape(14.dp),
                            color = tokens.coral,
                            border = BorderStroke(2.dp, tokens.borderColor),
                            modifier = Modifier.size(56.dp)
                        ) {
                            Box(contentAlignment = Alignment.Center) {
                                Icon(if (snapshot.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow, "Play or pause", tint = Color.White, modifier = Modifier.size(28.dp))
                            }
                        }
                        IconButton(onClick = { MediaPlaybackController.playNext() }) {
                            Icon(Icons.Outlined.SkipNext, "Next", tint = tokens.ink)
                        }
                        IconButton(onClick = { MediaPlaybackController.cycleRepeatMode() }) {
                            Icon(
                                if (snapshot.repeatMode == RepeatMode.ONE) Icons.Outlined.RepeatOne else Icons.Outlined.Repeat,
                                "Repeat",
                                tint = if (snapshot.repeatMode != RepeatMode.OFF) tokens.coral else tokens.mutedText
                            )
                        }
                    }
                }
            }
        }
        item {
            MemphisCard(containerColor = tokens.yellowSoft) {
                Column(verticalArrangement = Arrangement.spacedBy(8.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Icon(Icons.Outlined.Bedtime, null, tint = tokens.ink)
                        Spacer(Modifier.width(8.dp))
                        Text("Speed (${snapshot.playbackSpeed}x) & Sleep Timer", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 2.0f)) { spd ->
                            MemphisChip("${spd}x", snapshot.playbackSpeed == spd, { MediaPlaybackController.setPlaybackSpeed(spd) }, selectedColor = tokens.coral)
                        }
                    }
                    LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        items(SleepTimerOption.entries) { opt ->
                            MemphisChip(opt.label, snapshot.sleepTimerOption == opt, { MediaPlaybackController.setSleepTimer(opt) }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                        }
                    }
                }
            }
        }
        if (snapshot.queue.isNotEmpty()) {
            item { MemphisSectionHeader(title = "Playlist Queue", subtitle = "${snapshot.queue.size} tracks") }
            itemsIndexed(snapshot.queue, key = { idx, t -> "${idx}_${t.uriString}" }) { idx, qTrack ->
                val cur = idx == snapshot.currentIndex
                MemphisCard(
                    containerColor = if (cur) tokens.tealSoft else tokens.cardSurface,
                    contentPadding = PaddingValues(12.dp),
                    onClick = { MediaPlaybackController.playTrackAt(context, idx) }
                ) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        Text("${idx + 1}.", style = MaterialTheme.typography.labelLarge, color = tokens.ink, modifier = Modifier.width(26.dp))
                        Text(qTrack.title, style = MaterialTheme.typography.titleSmall, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f))
                        if (cur) MemphisBadge("PLAYING", tokens.coral, contentColor = Color.White, monospace = true)
                    }
                }
            }
        }
    }
}

private fun formatMs(ms: Long): String {
    val totalSec = (ms / 1000L).coerceAtLeast(0L)
    val hrs = totalSec / 3600L
    val mins = (totalSec % 3600L) / 60L
    val secs = totalSec % 60L
    return if (hrs > 0) "%d:%02d:%02d".format(hrs, mins, secs) else "%02d:%02d".format(mins, secs)
}

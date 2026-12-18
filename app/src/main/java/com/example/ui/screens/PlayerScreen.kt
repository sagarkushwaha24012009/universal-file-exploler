package com.example.ui.screens

import android.media.MediaPlayer
import android.net.Uri
import android.os.Build
import android.widget.VideoView
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.widthIn
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.AudioFile
import androidx.compose.material.icons.outlined.FolderOpen
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.Replay
import androidx.compose.material.icons.outlined.VideoFile
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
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
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisButton
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisEmptyState
import com.example.ui.components.MemphisErrorCard
import com.example.ui.theme.LocalStudioTokens
import com.example.ui.theme.ObsidianBg
import kotlinx.coroutines.delay
import kotlin.math.abs
import kotlin.math.sin

@Composable
fun PlayerScreen(
    mediaUri: Uri?,
    mediaTitle: String?,
    onPickMedia: () -> Unit,
    modifier: Modifier = Modifier
) {
    val tokens = LocalStudioTokens.current
    val context = LocalContext.current

    val isVideo = remember(mediaUri, mediaTitle) {
        val ext = (mediaTitle ?: mediaUri?.lastPathSegment.orEmpty()).substringAfterLast('.', "").lowercase()
        val mime = mediaUri?.let { runCatching { context.contentResolver.getType(it) }.getOrNull() }.orEmpty()
        mime.startsWith("video/") || ext in setOf("mp4", "mkv", "webm", "mov", "3gp")
    }

    var isPlaying by remember(mediaUri) { mutableStateOf(false) }
    var durationMs by remember(mediaUri) { mutableIntStateOf(0) }
    var positionMs by remember(mediaUri) { mutableIntStateOf(0) }
    var playbackSpeed by remember { mutableFloatStateOf(1.0f) }
    var loopPointA by remember(mediaUri) { mutableStateOf<Int?>(null) }
    var loopPointB by remember(mediaUri) { mutableStateOf<Int?>(null) }
    var errorMsg by remember(mediaUri) { mutableStateOf<String?>(null) }
    var mediaPlayerRef by remember(mediaUri) { mutableStateOf<MediaPlayer?>(null) }
    var videoViewRef by remember(mediaUri) { mutableStateOf<VideoView?>(null) }

    DisposableEffect(mediaUri, isVideo) {
        if (mediaUri != null && !isVideo) {
            try {
                val mp = MediaPlayer().apply {
                    setDataSource(context, mediaUri)
                    setOnPreparedListener { prepared ->
                        durationMs = prepared.duration.coerceAtLeast(0)
                        errorMsg = null
                    }
                    setOnCompletionListener {
                        isPlaying = false
                        positionMs = 0
                    }
                    setOnErrorListener { _, what, extra ->
                        errorMsg = "Audio decoder error ($what / $extra). Codec may not be supported on this device."
                        isPlaying = false
                        true
                    }
                    prepareAsync()
                }
                mediaPlayerRef = mp
            } catch (e: Exception) {
                errorMsg = e.localizedMessage ?: "Unable to open audio URI."
            }
        }
        onDispose {
            mediaPlayerRef?.release()
            mediaPlayerRef = null
        }
    }

    LaunchedEffect(isPlaying, mediaUri, loopPointA, loopPointB) {
        while (isPlaying) {
            val pos = if (isVideo) videoViewRef?.currentPosition ?: positionMs else mediaPlayerRef?.currentPosition ?: positionMs
            positionMs = pos
            val a = loopPointA
            val b = loopPointB
            if (a != null && b != null && b > a && pos >= b) {
                if (isVideo) videoViewRef?.seekTo(a) else mediaPlayerRef?.seekTo(a)
                positionMs = a
            }
            delay(180)
        }
    }

    Column(
        modifier = modifier
            .fillMaxSize()
            .widthIn(max = 900.dp)
            .verticalScroll(rememberScrollState())
            .padding(16.dp),
        verticalArrangement = Arrangement.spacedBy(14.dp)
    ) {
        if (mediaUri == null) {
            MemphisEmptyState(
                icon = Icons.Outlined.AudioFile,
                title = "Universal Media Player",
                message = "Open an audio (MP3, WAV, FLAC, M4A, OGG) or video (MP4, WebM, MOV) file with real Android playback, speed control, and A-B looping.",
                actionLabel = "Open Media File",
                onAction = onPickMedia
            )
        } else {
            MemphisCard(
                containerColor = ObsidianBg,
                showShadow = true,
                contentPadding = PaddingValues(16.dp)
            ) {
                Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween,
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        MemphisBadge(
                            text = if (isVideo) "VIDEO" else "AUDIO",
                            containerColor = if (isVideo) tokens.coral else tokens.teal,
                            contentColor = Color.White,
                            monospace = true
                        )
                        MemphisBadge(
                            text = "${playbackSpeed}x",
                            containerColor = tokens.yellow,
                            monospace = true
                        )
                    }
                    Text(
                        text = mediaTitle ?: mediaUri.lastPathSegment ?: "Media Track",
                        style = MaterialTheme.typography.titleLarge,
                        color = Color(0xFFFFF6E9)
                    )

                    if (isVideo) {
                        Box(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(220.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color.Black),
                            contentAlignment = Alignment.Center
                        ) {
                            AndroidView(
                                factory = { ctx ->
                                    VideoView(ctx).apply {
                                        videoViewRef = this
                                        setVideoURI(mediaUri)
                                        setOnPreparedListener { mp ->
                                            durationMs = mp.duration.coerceAtLeast(0)
                                            errorMsg = null
                                        }
                                        setOnCompletionListener { isPlaying = false }
                                        setOnErrorListener { _, what, extra ->
                                            errorMsg = "Video decoder error ($what/$extra)."
                                            isPlaying = false
                                            true
                                        }
                                    }
                                },
                                modifier = Modifier.fillMaxSize()
                            )
                        }
                    } else {
                        // Crisp Memphis bar waveform preview driven by live playback progress
                        Canvas(
                            modifier = Modifier
                                .fillMaxWidth()
                                .height(100.dp)
                                .clip(RoundedCornerShape(10.dp))
                                .background(Color(0xFF1F1F1F))
                                .padding(horizontal = 8.dp, vertical = 12.dp)
                        ) {
                            val barCount = 34
                            val gap = 4.dp.toPx()
                            val barW = ((size.width - gap * (barCount - 1)) / barCount).coerceAtLeast(2f)
                            val progress = if (durationMs > 0) positionMs.toFloat() / durationMs else 0f
                            for (i in 0 until barCount) {
                                val phase = i * 0.42f + if (isPlaying) positionMs * 0.008f else 0f
                                val amp = (0.25f + 0.7f * abs(sin(phase))).coerceIn(0.15f, 0.95f)
                                val h = size.height * amp
                                val frac = i.toFloat() / barCount
                                val color = if (frac <= progress) tokens.teal else Color(0xFF4B4742)
                                drawRoundRect(
                                    color = color,
                                    topLeft = Offset(i * (barW + gap), (size.height - h) / 2f),
                                    size = Size(barW, h),
                                    cornerRadius = CornerRadius(4.dp.toPx(), 4.dp.toPx())
                                )
                            }
                        }
                    }

                    // Scrubber
                    val sliderVal = if (durationMs > 0) positionMs.toFloat() / durationMs.toFloat() else 0f
                    Slider(
                        value = sliderVal.coerceIn(0f, 1f),
                        onValueChange = { frac ->
                            val target = (frac * durationMs).toInt()
                            positionMs = target
                            if (isVideo) videoViewRef?.seekTo(target) else mediaPlayerRef?.seekTo(target)
                        }
                    )
                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.SpaceBetween
                    ) {
                        Text(formatTime(positionMs), style = MaterialTheme.typography.labelSmall, color = Color(0xFFFFF6E9))
                        Text(formatTime(durationMs), style = MaterialTheme.typography.labelSmall, color = Color(0xFFC5BCB0))
                    }

                    Row(
                        modifier = Modifier.fillMaxWidth(),
                        horizontalArrangement = Arrangement.spacedBy(10.dp)
                    ) {
                        MemphisButton(
                            text = if (isPlaying) "Pause" else "Play",
                            onClick = {
                                if (isVideo) {
                                    val vv = videoViewRef ?: return@MemphisButton
                                    if (isPlaying) { vv.pause(); isPlaying = false }
                                    else { vv.start(); isPlaying = true }
                                } else {
                                    val mp = mediaPlayerRef ?: return@MemphisButton
                                    if (isPlaying) { mp.pause(); isPlaying = false }
                                    else {
                                        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(playbackSpeed) }
                                        }
                                        mp.start()
                                        isPlaying = true
                                    }
                                }
                            },
                            containerColor = tokens.coral,
                            icon = if (isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            modifier = Modifier.weight(1f),
                            testTag = "player_play_pause_button"
                        )
                        MemphisButton(
                            text = "Restart",
                            onClick = {
                                positionMs = 0
                                if (isVideo) videoViewRef?.seekTo(0) else mediaPlayerRef?.seekTo(0)
                            },
                            containerColor = tokens.yellow,
                            contentColor = Color(0xFF1D1D1D),
                            icon = Icons.Outlined.Replay,
                            modifier = Modifier.weight(0.75f),
                            testTag = "player_restart_button"
                        )
                    }
                }
            }

            if (errorMsg != null) {
                MemphisErrorCard(message = errorMsg!!)
            }

            // Playback Speed & A-B Loop controls
            MemphisCard(containerColor = tokens.cardSurface) {
                Column(verticalArrangement = Arrangement.spacedBy(10.dp)) {
                    Text("Speed Control", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        listOf(0.75f, 1.0f, 1.25f, 1.5f, 2.0f).forEach { speed ->
                            MemphisChip(
                                label = "${speed}x",
                                selected = playbackSpeed == speed,
                                onClick = {
                                    playbackSpeed = speed
                                    if (!isVideo && Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) {
                                        mediaPlayerRef?.let { mp ->
                                            runCatching { mp.playbackParams = mp.playbackParams.setSpeed(speed) }
                                        }
                                    }
                                },
                                selectedColor = tokens.teal,
                                selectedTextColor = tokens.ink
                            )
                        }
                    }
                    Text("A-B Loop", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MemphisChip(
                            label = if (loopPointA != null) "A: ${formatTime(loopPointA!!)}" else "Set A",
                            selected = loopPointA != null,
                            onClick = { loopPointA = positionMs },
                            selectedColor = tokens.yellow,
                            selectedTextColor = tokens.ink
                        )
                        MemphisChip(
                            label = if (loopPointB != null) "B: ${formatTime(loopPointB!!)}" else "Set B",
                            selected = loopPointB != null,
                            onClick = { loopPointB = positionMs },
                            selectedColor = tokens.yellow,
                            selectedTextColor = tokens.ink
                        )
                        MemphisChip(
                            label = "Clear",
                            selected = false,
                            onClick = { loopPointA = null; loopPointB = null }
                        )
                    }
                }
            }

            MemphisButton(
                text = "Choose Different Media File",
                onClick = onPickMedia,
                containerColor = tokens.teal,
                contentColor = tokens.ink,
                icon = Icons.Outlined.FolderOpen
            )
        }
    }
}

private fun formatTime(ms: Int): String {
    val totalSec = (ms / 1000).coerceAtLeast(0)
    val m = totalSec / 60
    val s = totalSec % 60
    return "%d:%02d".format(m, s)
}

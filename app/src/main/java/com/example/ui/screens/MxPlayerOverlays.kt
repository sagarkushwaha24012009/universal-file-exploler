package com.example.ui.screens

import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyRow
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.itemsIndexed
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Check
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.Subtitles
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Slider
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.data.local.PlayerStylePrefs
import com.example.data.local.SubtitleColorOption
import com.example.data.local.SubtitleSizeOption
import com.example.media.MediaPlaybackController
import com.example.media.PlaybackSnapshot
import com.example.media.SleepTimerOption
import com.example.ui.components.MemphisBadge
import com.example.ui.components.MemphisCard
import com.example.ui.components.MemphisChip
import com.example.ui.components.MemphisCompactButton
import com.example.ui.theme.LocalStudioTokens

@Composable
fun MxTracksDialog(
    snapshot: PlaybackSnapshot,
    onPickExternalSubtitle: () -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Audio & Subtitle Tracks") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                item { Text("Audio Tracks", style = MaterialTheme.typography.titleSmall, color = tokens.ink) }
                if (snapshot.audioTracks.isEmpty()) {
                    item { Text("Default audio stream active.", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText) }
                } else {
                    items(snapshot.audioTracks, key = { it.id }) { track ->
                        MemphisCard(
                            containerColor = if (track.isSelected) tokens.tealSoft else tokens.cardSurface,
                            contentPadding = PaddingValues(10.dp),
                            onClick = { MediaPlaybackController.selectAudioTrack(track) }
                        ) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Text(track.label, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                                if (track.isSelected) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = tokens.ink)
                            }
                        }
                    }
                }

                item {
                    Spacer(Modifier.height(4.dp))
                    Text("Subtitles", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                }
                item {
                    Row(horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                        MemphisCompactButton(
                            text = "Load .SRT / .VTT",
                            icon = Icons.Outlined.Subtitles,
                            containerColor = tokens.yellow,
                            onClick = {
                                onDismiss()
                                onPickExternalSubtitle()
                            }
                        )
                        if (snapshot.subtitles.isNotEmpty() || !snapshot.embeddedSubtitlesDisabled) {
                            MemphisCompactButton(
                                text = "Disable",
                                containerColor = tokens.coralSoft,
                                onClick = {
                                    MediaPlaybackController.clearSubtitles()
                                    MediaPlaybackController.selectEmbeddedSubtitleTrack(null)
                                }
                            )
                        }
                    }
                }
                if (snapshot.subtitleLabel != null) {
                    item {
                        MemphisCard(containerColor = tokens.tealSoft, contentPadding = PaddingValues(10.dp)) {
                            Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                                Column(modifier = Modifier.weight(1f)) {
                                    Text(snapshot.subtitleLabel, style = MaterialTheme.typography.bodyMedium, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis)
                                    Text("${snapshot.subtitles.size} cues (external)", style = MaterialTheme.typography.bodySmall, color = tokens.mutedText)
                                }
                                IconButton(onClick = { MediaPlaybackController.clearSubtitles() }) {
                                    Icon(Icons.Outlined.Close, contentDescription = "Clear external subtitles", tint = tokens.ink)
                                }
                            }
                        }
                    }
                }
                items(snapshot.embeddedSubtitleTracks, key = { it.id }) { sub ->
                    val selected = !snapshot.embeddedSubtitlesDisabled && sub.isSelected
                    MemphisCard(
                        containerColor = if (selected) tokens.tealSoft else tokens.cardSurface,
                        contentPadding = PaddingValues(10.dp),
                        onClick = { MediaPlaybackController.selectEmbeddedSubtitleTrack(sub) }
                    ) {
                        Row(modifier = Modifier.fillMaxWidth(), horizontalArrangement = Arrangement.SpaceBetween, verticalAlignment = Alignment.CenterVertically) {
                            Text(sub.label, style = MaterialTheme.typography.bodyMedium, color = tokens.ink)
                            if (selected) Icon(Icons.Outlined.Check, contentDescription = "Selected", tint = tokens.ink)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun MxSubtitleStyleDialog(
    stylePrefs: PlayerStylePrefs,
    subtitleOffsetMs: Long,
    onUpdateSize: (SubtitleSizeOption) -> Unit,
    onUpdateColor: (SubtitleColorOption) -> Unit,
    onUpdateOpacity: (Float) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Subtitle Style & Sync") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Font Size", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SubtitleSizeOption.entries) { opt ->
                        MemphisChip(opt.label, stylePrefs.subtitleSize == opt, { onUpdateSize(opt) }, selectedColor = tokens.coral)
                    }
                }
                Text("Text Color", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SubtitleColorOption.entries) { opt ->
                        MemphisChip(opt.label, stylePrefs.subtitleColor == opt, { onUpdateColor(opt) }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                    }
                }
                Column {
                    Text("Background Opacity (${(stylePrefs.subtitleBgOpacity * 100).toInt()}%)", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                    Slider(
                        value = stylePrefs.subtitleBgOpacity,
                        onValueChange = onUpdateOpacity,
                        valueRange = 0f..0.9f
                    )
                }
                Column(verticalArrangement = Arrangement.spacedBy(6.dp)) {
                    Text(
                        "Sync Offset: ${if (subtitleOffsetMs >= 0) "+" else ""}${subtitleOffsetMs / 1000.0}s",
                        style = MaterialTheme.typography.titleSmall,
                        color = tokens.ink
                    )
                    Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                        MemphisCompactButton("-0.5s", { MediaPlaybackController.adjustSubtitleOffsetMs(-500L) })
                        MemphisCompactButton("Reset", { MediaPlaybackController.resetSubtitleOffset() })
                        MemphisCompactButton("+0.5s", { MediaPlaybackController.adjustSubtitleOffsetMs(500L) })
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun MxSpeedSleepDialog(
    snapshot: PlaybackSnapshot,
    onDismiss: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Speed, Loop & Sleep Timer") },
        text = {
            Column(verticalArrangement = Arrangement.spacedBy(12.dp)) {
                Text("Playback Speed (${snapshot.playbackSpeed}x)", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(listOf(0.5f, 0.75f, 1.0f, 1.25f, 1.5f, 1.75f, 2.0f)) { spd ->
                        MemphisChip("${spd}x", snapshot.playbackSpeed == spd, { MediaPlaybackController.setPlaybackSpeed(spd) }, selectedColor = tokens.coral)
                    }
                }
                Text("A–B Loop", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                Row(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    MemphisCompactButton(if (snapshot.loopAMs == null) "Set A" else "A set", { MediaPlaybackController.setLoopA() })
                    MemphisCompactButton(if (snapshot.loopBMs == null) "Set B" else "B set", { MediaPlaybackController.setLoopB() })
                    if (snapshot.loopAMs != null || snapshot.loopBMs != null) {
                        MemphisCompactButton("Clear", { MediaPlaybackController.clearLoop() }, containerColor = tokens.coralSoft)
                    }
                }
                Text("Sleep Timer", style = MaterialTheme.typography.titleSmall, color = tokens.ink)
                LazyRow(horizontalArrangement = Arrangement.spacedBy(6.dp)) {
                    items(SleepTimerOption.entries) { opt ->
                        MemphisChip(opt.label, snapshot.sleepTimerOption == opt, { MediaPlaybackController.setSleepTimer(opt) }, selectedColor = tokens.teal, selectedTextColor = tokens.ink)
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Done") }
        }
    )
}

@Composable
fun MxQueueDialog(
    snapshot: PlaybackSnapshot,
    onSelectIndex: (Int) -> Unit,
    onDismiss: () -> Unit
) {
    val tokens = LocalStudioTokens.current
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text("Playlist Queue (${snapshot.queue.size})") },
        text = {
            LazyColumn(
                modifier = Modifier.heightIn(max = 360.dp),
                verticalArrangement = Arrangement.spacedBy(8.dp)
            ) {
                itemsIndexed(snapshot.queue, key = { idx, t -> "${idx}_${t.uriString}" }) { idx, track ->
                    val current = idx == snapshot.currentIndex
                    MemphisCard(
                        containerColor = if (current) tokens.tealSoft else tokens.cardSurface,
                        contentPadding = PaddingValues(10.dp),
                        onClick = {
                            onSelectIndex(idx)
                            onDismiss()
                        }
                    ) {
                        Row(verticalAlignment = Alignment.CenterVertically, modifier = Modifier.fillMaxWidth()) {
                            Text("${idx + 1}.", style = MaterialTheme.typography.labelLarge, color = tokens.ink, modifier = Modifier.width(26.dp))
                            Text(track.title, style = MaterialTheme.typography.bodyMedium, color = tokens.ink, maxLines = 1, overflow = TextOverflow.Ellipsis, modifier = Modifier.weight(1f).padding(end = 6.dp))
                            if (current) MemphisBadge("NOW", tokens.coral, contentColor = Color.White, monospace = true)
                        }
                    }
                }
            }
        },
        confirmButton = {
            TextButton(onClick = onDismiss) { Text("Close") }
        }
    )
}

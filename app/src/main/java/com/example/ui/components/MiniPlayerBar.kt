package com.example.ui.components

import androidx.compose.foundation.BorderStroke
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.outlined.Close
import androidx.compose.material.icons.outlined.MusicNote
import androidx.compose.material.icons.outlined.Pause
import androidx.compose.material.icons.outlined.PlayArrow
import androidx.compose.material.icons.outlined.SkipNext
import androidx.compose.material.icons.outlined.SkipPrevious
import androidx.compose.material.icons.outlined.Videocam
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.platform.testTag
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import com.example.media.PlaybackSnapshot
import com.example.ui.theme.LocalStudioTokens

@Composable
fun MiniPlayerBar(
    snapshot: PlaybackSnapshot,
    onOpenPlayer: () -> Unit,
    onTogglePlayPause: () -> Unit,
    onNext: () -> Unit,
    onPrevious: () -> Unit,
    onClose: () -> Unit,
    modifier: Modifier = Modifier
) {
    val track = snapshot.currentTrack ?: return
    val tokens = LocalStudioTokens.current
    val progress = if (snapshot.durationMs > 0L) {
        (snapshot.positionMs.toFloat() / snapshot.durationMs.toFloat()).coerceIn(0f, 1f)
    } else 0f

    Surface(
        color = tokens.yellowSoft,
        border = BorderStroke(2.dp, tokens.borderColor),
        shape = RoundedCornerShape(topStart = 12.dp, topEnd = 12.dp),
        modifier = modifier
            .fillMaxWidth()
            .testTag("mini_player_bar")
    ) {
        Column(modifier = Modifier.fillMaxWidth()) {
            LinearProgressIndicator(
                progress = { progress },
                color = tokens.coral,
                trackColor = tokens.cardSurface,
                modifier = Modifier.fillMaxWidth().height(4.dp)
            )
            Row(
                modifier = Modifier
                    .fillMaxWidth()
                    .clickable(onClick = onOpenPlayer)
                    .padding(start = 12.dp, end = 4.dp, top = 4.dp, bottom = 4.dp),
                verticalAlignment = Alignment.CenterVertically
            ) {
                Box(
                    modifier = Modifier
                        .size(38.dp)
                        .clip(RoundedCornerShape(8.dp))
                        .background(if (track.isVideo) tokens.coral else tokens.teal)
                        .border(BorderStroke(2.dp, tokens.borderColor), RoundedCornerShape(8.dp)),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        imageVector = if (track.isVideo) Icons.Outlined.Videocam else Icons.Outlined.MusicNote,
                        contentDescription = null,
                        tint = tokens.ink,
                        modifier = Modifier.size(20.dp)
                    )
                }
                Spacer(Modifier.width(10.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(
                        text = track.title,
                        style = MaterialTheme.typography.labelLarge,
                        color = tokens.ink,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                    Text(
                        text = buildString {
                            append(if (track.isVideo) "Video" else "Audio")
                            if (snapshot.queue.size > 1) {
                                append(" • ${snapshot.currentIndex + 1}/${snapshot.queue.size}")
                            }
                            if (snapshot.sleepTimerRemainingSec != null) {
                                val mins = (snapshot.sleepTimerRemainingSec / 60).coerceAtLeast(1)
                                append(" • Sleep ${mins}m")
                            }
                        },
                        style = MaterialTheme.typography.bodySmall,
                        color = tokens.mutedText,
                        maxLines = 1,
                        overflow = TextOverflow.Ellipsis
                    )
                }
                Row(
                    horizontalArrangement = Arrangement.spacedBy(0.dp),
                    verticalAlignment = Alignment.CenterVertically
                ) {
                    if (snapshot.queue.size > 1) {
                        IconButton(onClick = onPrevious, modifier = Modifier.testTag("mini_prev")) {
                            Icon(Icons.Outlined.SkipPrevious, contentDescription = "Previous track", tint = tokens.ink)
                        }
                    }
                    IconButton(onClick = onTogglePlayPause, modifier = Modifier.testTag("mini_play_pause")) {
                        Icon(
                            imageVector = if (snapshot.isPlaying) Icons.Outlined.Pause else Icons.Outlined.PlayArrow,
                            contentDescription = if (snapshot.isPlaying) "Pause" else "Play",
                            tint = tokens.ink
                        )
                    }
                    if (snapshot.queue.size > 1) {
                        IconButton(onClick = onNext, modifier = Modifier.testTag("mini_next")) {
                            Icon(Icons.Outlined.SkipNext, contentDescription = "Next track", tint = tokens.ink)
                        }
                    }
                    IconButton(onClick = onClose, modifier = Modifier.testTag("mini_close")) {
                        Icon(Icons.Outlined.Close, contentDescription = "Close mini player", tint = tokens.ink)
                    }
                }
            }
        }
    }
}

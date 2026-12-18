package com.example.media

import android.content.Context
import android.content.Intent
import android.net.Uri
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import androidx.media3.common.AudioAttributes
import androidx.media3.common.C
import androidx.media3.common.MediaItem
import androidx.media3.common.PlaybackException
import androidx.media3.common.Player
import androidx.media3.common.TrackSelectionOverride
import androidx.media3.common.Tracks
import androidx.media3.exoplayer.ExoPlayer
import com.example.data.local.AspectRatioMode
import com.example.data.local.LocalRecentDatabase
import com.example.data.local.PlaybackResumeDao
import com.example.data.local.PlaybackResumeEntity
import com.example.engine.SubtitleCue
import com.example.engine.SubtitleParser
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.flow.update
import kotlinx.coroutines.launch

@Immutable
data class MediaTrack(
    val uriString: String,
    val title: String,
    val mimeType: String,
    val isVideo: Boolean,
    val folderLabel: String = "Picked Media"
)

@Immutable
data class MediaStreamTrack(
    val id: String,
    val label: String,
    val language: String,
    val groupIndex: Int,
    val trackIndex: Int,
    val isSelected: Boolean,
    val isText: Boolean
)

enum class RepeatMode(val label: String) {
    OFF("Off"),
    ALL("All"),
    ONE("One")
}

enum class SleepTimerOption(val label: String, val durationSeconds: Long?) {
    OFF("Off", null),
    MIN_15("15m", 15 * 60L),
    MIN_30("30m", 30 * 60L),
    MIN_45("45m", 45 * 60L),
    MIN_60("60m", 60 * 60L),
    END_OF_TRACK("End of Track", -1L)
}

@Immutable
data class PlaybackSnapshot(
    val queue: List<MediaTrack> = emptyList(),
    val currentIndex: Int = -1,
    val isPlaying: Boolean = false,
    val isPreparing: Boolean = false,
    val positionMs: Long = 0L,
    val durationMs: Long = 0L,
    val playbackSpeed: Float = 1.0f,
    val shuffleEnabled: Boolean = false,
    val repeatMode: RepeatMode = RepeatMode.OFF,
    val loopAMs: Long? = null,
    val loopBMs: Long? = null,
    val sleepTimerOption: SleepTimerOption = SleepTimerOption.OFF,
    val sleepTimerRemainingSec: Long? = null,
    val subtitles: List<SubtitleCue> = emptyList(),
    val subtitleLabel: String? = null,
    val subtitleOffsetMs: Long = 0L,
    val audioTracks: List<MediaStreamTrack> = emptyList(),
    val embeddedSubtitleTracks: List<MediaStreamTrack> = emptyList(),
    val embeddedSubtitlesDisabled: Boolean = false,
    val aspectRatioMode: AspectRatioMode = AspectRatioMode.FIT,
    val resumedFromMs: Long? = null,
    val errorMessage: String? = null
) {
    val currentTrack: MediaTrack?
        get() = queue.getOrNull(currentIndex)
}

object MediaPlaybackController {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.Main.immediate)
    private val _state = MutableStateFlow(PlaybackSnapshot())
    val state: StateFlow<PlaybackSnapshot> = _state.asStateFlow()

    private var appContext: Context? = null
    private var resumeDao: PlaybackResumeDao? = null
    private var exoPlayer: ExoPlayer? = null
    private var tickerJob: Job? = null
    private var sleepJob: Job? = null
    private var lastSavedAtMs = 0L

    fun ensureContext(context: Context) {
        if (appContext == null) {
            appContext = context.applicationContext
            resumeDao = LocalRecentDatabase.getInstance(context.applicationContext).playbackResumeDao()
        }
    }

    fun getOrCreatePlayer(context: Context): ExoPlayer {
        ensureContext(context)
        exoPlayer?.let { return it }
        val player = ExoPlayer.Builder(context.applicationContext).build().apply {
            setAudioAttributes(
                AudioAttributes.Builder()
                    .setUsage(C.USAGE_MEDIA)
                    .setContentType(C.AUDIO_CONTENT_TYPE_MOVIE)
                    .build(),
                true
            )
            setHandleAudioBecomingNoisy(true)
            addListener(object : Player.Listener {
                override fun onIsPlayingChanged(isPlaying: Boolean) {
                    _state.update { it.copy(isPlaying = isPlaying) }
                    if (!isPlaying) saveResumePositionNow()
                    notifyServiceIfAudio()
                }

                override fun onPlaybackStateChanged(playbackState: Int) {
                    when (playbackState) {
                        Player.STATE_BUFFERING -> _state.update { it.copy(isPreparing = true) }
                        Player.STATE_READY -> {
                            _state.update {
                                it.copy(
                                    isPreparing = false,
                                    durationMs = duration.coerceAtLeast(0L),
                                    errorMessage = null
                                )
                            }
                            notifyServiceIfAudio()
                        }
                        Player.STATE_ENDED -> handleTrackCompleted()
                        Player.STATE_IDLE -> _state.update { it.copy(isPreparing = false) }
                    }
                }

                override fun onTracksChanged(tracks: Tracks) {
                    parseAvailableTracks(tracks)
                }

                override fun onPlayerError(error: PlaybackException) {
                    _state.update {
                        it.copy(
                            isPreparing = false,
                            isPlaying = false,
                            errorMessage = error.localizedMessage ?: "Unsupported format or playback error."
                        )
                    }
                    notifyServiceIfAudio()
                }
            })
        }
        exoPlayer = player
        return player
    }

    fun playSingle(context: Context, uri: Uri, title: String, mimeType: String?) {
        val guessedMime = mimeType?.takeIf { it.isNotBlank() && it != "*/*" }
            ?: context.contentResolver.getType(uri)
            ?: inferMimeFromName(title)
        val isVideo = guessedMime.startsWith("video/")
        val track = MediaTrack(
            uriString = uri.toString(),
            title = title,
            mimeType = guessedMime,
            isVideo = isVideo
        )
        playQueue(context, listOf(track), 0)
    }

    fun playQueue(context: Context, tracks: List<MediaTrack>, startIndex: Int) {
        ensureContext(context)
        if (tracks.isEmpty()) return
        val safeIndex = startIndex.coerceIn(tracks.indices)
        _state.update {
            it.copy(
                queue = tracks,
                currentIndex = safeIndex,
                positionMs = 0L,
                durationMs = 0L,
                loopAMs = null,
                loopBMs = null,
                subtitles = emptyList(),
                subtitleLabel = null,
                subtitleOffsetMs = 0L,
                resumedFromMs = null,
                errorMessage = null
            )
        }
        loadCurrentTrack(tracks[safeIndex])
    }

    fun playTrackAt(context: Context, index: Int) {
        ensureContext(context)
        saveResumePositionNow()
        val target = _state.value.queue.getOrNull(index) ?: return
        _state.update {
            it.copy(
                currentIndex = index,
                positionMs = 0L,
                durationMs = 0L,
                loopAMs = null,
                loopBMs = null,
                subtitles = emptyList(),
                subtitleLabel = null,
                subtitleOffsetMs = 0L,
                resumedFromMs = null,
                errorMessage = null
            )
        }
        loadCurrentTrack(target)
    }

    private fun loadCurrentTrack(track: MediaTrack) {
        val ctx = appContext ?: return
        val player = getOrCreatePlayer(ctx)
        _state.update { it.copy(isPreparing = true, errorMessage = null, audioTracks = emptyList(), embeddedSubtitleTracks = emptyList()) }

        scope.launch {
            val saved = runCatching { resumeDao?.getByUri(track.uriString) }.getOrNull()
            val shouldResume = saved != null &&
                saved.durationMs > 30_000L &&
                saved.positionMs > 5_000L &&
                saved.positionMs < (saved.durationMs * 0.95f).toLong()

            val mediaItem = MediaItem.fromUri(Uri.parse(track.uriString))
            player.setMediaItem(mediaItem)
            player.setPlaybackSpeed(_state.value.playbackSpeed)
            player.prepare()
            if (shouldResume && saved != null) {
                player.seekTo(saved.positionMs)
                _state.update { it.copy(positionMs = saved.positionMs, resumedFromMs = saved.positionMs) }
            }
            player.playWhenReady = true
            startTickerIfNeeded()
            if (track.isVideo) {
                stopServiceInternal()
            } else {
                notifyServiceIfAudio()
            }
        }
    }

    fun clearResumedToast() {
        _state.update { it.copy(resumedFromMs = null) }
    }

    fun togglePlayPause() {
        val player = exoPlayer ?: return
        if (player.isPlaying) {
            player.pause()
        } else {
            if (player.playbackState == Player.STATE_ENDED) {
                player.seekTo(0L)
            }
            player.play()
        }
    }

    fun seekTo(positionMs: Long) {
        val player = exoPlayer ?: return
        val dur = player.duration.takeIf { it > 0L } ?: _state.value.durationMs
        val clamped = if (dur > 0L) positionMs.coerceIn(0L, dur) else positionMs.coerceAtLeast(0L)
        player.seekTo(clamped)
        _state.update { it.copy(positionMs = clamped) }
    }

    fun seekBy(deltaMs: Long) {
        val player = exoPlayer ?: return
        seekTo(player.currentPosition + deltaMs)
    }

    private fun handleTrackCompleted() {
        val snapshot = _state.value
        val track = snapshot.currentTrack
        if (track != null) {
            scope.launch { runCatching { resumeDao?.delete(track.uriString) } }
        }
        if (snapshot.sleepTimerOption == SleepTimerOption.END_OF_TRACK) {
            clearSleepTimer()
            exoPlayer?.pause()
            _state.update { it.copy(isPlaying = false, positionMs = 0L) }
            notifyServiceIfAudio()
            return
        }
        if (snapshot.repeatMode == RepeatMode.ONE) {
            seekTo(0L)
            exoPlayer?.play()
            return
        }
        val nextIdx = computeNextIndex(snapshot, forceAdvance = false)
        if (nextIdx != null) {
            val ctx = appContext ?: return
            playTrackAt(ctx, nextIdx)
        } else {
            _state.update { it.copy(isPlaying = false) }
            notifyServiceIfAudio()
        }
    }

    fun playNext() {
        val ctx = appContext ?: return
        val nextIdx = computeNextIndex(_state.value, forceAdvance = true) ?: return
        playTrackAt(ctx, nextIdx)
    }

    fun playPrevious() {
        val snapshot = _state.value
        val ctx = appContext ?: return
        if (snapshot.positionMs > 4_000L) {
            seekTo(0L)
            return
        }
        if (snapshot.queue.isEmpty()) return
        val prevIdx = if (snapshot.currentIndex > 0) snapshot.currentIndex - 1 else snapshot.queue.lastIndex
        playTrackAt(ctx, prevIdx)
    }

    private fun computeNextIndex(snapshot: PlaybackSnapshot, forceAdvance: Boolean): Int? {
        if (snapshot.queue.isEmpty()) return null
        if (snapshot.queue.size == 1) {
            return if (snapshot.repeatMode == RepeatMode.ALL || forceAdvance) 0 else null
        }
        if (snapshot.shuffleEnabled) {
            val candidates = snapshot.queue.indices.filter { it != snapshot.currentIndex }
            return candidates.randomOrNull()
        }
        val next = snapshot.currentIndex + 1
        return when {
            next < snapshot.queue.size -> next
            snapshot.repeatMode == RepeatMode.ALL || forceAdvance -> 0
            else -> null
        }
    }

    fun setPlaybackSpeed(speed: Float) {
        val clamped = speed.coerceIn(0.25f, 3.0f)
        _state.update { it.copy(playbackSpeed = clamped) }
        exoPlayer?.setPlaybackSpeed(clamped)
    }

    fun toggleShuffle() {
        _state.update { it.copy(shuffleEnabled = !it.shuffleEnabled) }
    }

    fun cycleRepeatMode() {
        _state.update {
            val next = when (it.repeatMode) {
                RepeatMode.OFF -> RepeatMode.ALL
                RepeatMode.ALL -> RepeatMode.ONE
                RepeatMode.ONE -> RepeatMode.OFF
            }
            it.copy(repeatMode = next)
        }
    }

    fun cycleAspectRatio(): AspectRatioMode {
        val entries = AspectRatioMode.entries
        val nextIdx = (entries.indexOf(_state.value.aspectRatioMode) + 1) % entries.size
        val next = entries[nextIdx]
        _state.update { it.copy(aspectRatioMode = next) }
        return next
    }

    fun setAspectRatio(mode: AspectRatioMode) {
        _state.update { it.copy(aspectRatioMode = mode) }
    }

    fun setLoopA() {
        _state.update { it.copy(loopAMs = it.positionMs) }
    }

    fun setLoopB() {
        val pos = _state.value.positionMs
        val a = _state.value.loopAMs ?: 0L
        if (pos > a) _state.update { it.copy(loopAMs = a, loopBMs = pos) }
    }

    fun clearLoop() {
        _state.update { it.copy(loopAMs = null, loopBMs = null) }
    }

    fun setSleepTimer(option: SleepTimerOption) {
        sleepJob?.cancel()
        if (option == SleepTimerOption.OFF) {
            _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = null) }
            return
        }
        if (option == SleepTimerOption.END_OF_TRACK) {
            _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = null) }
            return
        }
        val totalSec = option.durationSeconds ?: return
        _state.update { it.copy(sleepTimerOption = option, sleepTimerRemainingSec = totalSec) }
        sleepJob = scope.launch {
            var remaining = totalSec
            while (remaining > 0L) {
                delay(1_000L)
                remaining -= 1L
                _state.update { it.copy(sleepTimerRemainingSec = remaining) }
            }
            clearSleepTimer()
            exoPlayer?.pause()
            _state.update { it.copy(isPlaying = false) }
            notifyServiceIfAudio()
        }
    }

    private fun clearSleepTimer() {
        sleepJob?.cancel()
        _state.update { it.copy(sleepTimerOption = SleepTimerOption.OFF, sleepTimerRemainingSec = null) }
    }

    fun selectAudioTrack(track: MediaStreamTrack) {
        val player = exoPlayer ?: return
        val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
        player.trackSelectionParameters = player.trackSelectionParameters
            .buildUpon()
            .setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            .build()
        parseAvailableTracks(player.currentTracks)
    }

    fun selectEmbeddedSubtitleTrack(track: MediaStreamTrack?) {
        val player = exoPlayer ?: return
        val builder = player.trackSelectionParameters.buildUpon()
        if (track == null) {
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
            _state.update { it.copy(embeddedSubtitlesDisabled = true) }
        } else {
            val group = player.currentTracks.groups.getOrNull(track.groupIndex) ?: return
            builder.setTrackTypeDisabled(C.TRACK_TYPE_TEXT, false)
            builder.setOverrideForType(TrackSelectionOverride(group.mediaTrackGroup, track.trackIndex))
            _state.update { it.copy(embeddedSubtitlesDisabled = false, subtitles = emptyList(), subtitleLabel = null) }
        }
        player.trackSelectionParameters = builder.build()
        parseAvailableTracks(player.currentTracks)
    }

    fun loadSubtitles(context: Context, uri: Uri, label: String) {
        scope.launch {
            SubtitleParser.loadFromUri(context, uri)
                .onSuccess { cues ->
                    exoPlayer?.let { p ->
                        p.trackSelectionParameters = p.trackSelectionParameters
                            .buildUpon()
                            .setTrackTypeDisabled(C.TRACK_TYPE_TEXT, true)
                            .build()
                    }
                    _state.update {
                        it.copy(
                            subtitles = cues,
                            subtitleLabel = label,
                            subtitleOffsetMs = 0L,
                            embeddedSubtitlesDisabled = true,
                            errorMessage = null
                        )
                    }
                }
                .onFailure { err ->
                    _state.update { it.copy(errorMessage = err.localizedMessage ?: "Subtitle load failed.") }
                }
        }
    }

    fun adjustSubtitleOffsetMs(deltaMs: Long) {
        _state.update { it.copy(subtitleOffsetMs = (it.subtitleOffsetMs + deltaMs).coerceIn(-15_000L, 15_000L)) }
    }

    fun resetSubtitleOffset() {
        _state.update { it.copy(subtitleOffsetMs = 0L) }
    }

    fun clearSubtitles() {
        _state.update { it.copy(subtitles = emptyList(), subtitleLabel = null, subtitleOffsetMs = 0L) }
    }

    private fun parseAvailableTracks(tracks: Tracks) {
        val audio = mutableListOf<MediaStreamTrack>()
        val text = mutableListOf<MediaStreamTrack>()
        tracks.groups.forEachIndexed { gIdx, group ->
            if (group.type == C.TRACK_TYPE_AUDIO || group.type == C.TRACK_TYPE_TEXT) {
                for (tIdx in 0 until group.length) {
                    val fmt = group.getTrackFormat(tIdx)
                    val lang = fmt.language?.uppercase()?.ifBlank { "UND" } ?: "UND"
                    val label = fmt.label?.takeIf { it.isNotBlank() }
                        ?: if (group.type == C.TRACK_TYPE_AUDIO) "Audio ${audio.size + 1} ($lang)"
                        else "Subtitle ${text.size + 1} ($lang)"
                    val item = MediaStreamTrack(
                        id = "${group.type}_${gIdx}_$tIdx",
                        label = label,
                        language = lang,
                        groupIndex = gIdx,
                        trackIndex = tIdx,
                        isSelected = group.isTrackSelected(tIdx),
                        isText = group.type == C.TRACK_TYPE_TEXT
                    )
                    if (group.type == C.TRACK_TYPE_AUDIO) audio.add(item) else text.add(item)
                }
            }
        }
        _state.update { it.copy(audioTracks = audio, embeddedSubtitleTracks = text) }
    }

    fun stopAndClear(context: Context? = null) {
        context?.let { ensureContext(it) }
        saveResumePositionNow()
        clearSleepTimer()
        tickerJob?.cancel()
        exoPlayer?.release()
        exoPlayer = null
        _state.value = PlaybackSnapshot()
        stopServiceInternal()
    }

    private fun saveResumePositionNow() {
        val snap = _state.value
        val track = snap.currentTrack ?: return
        val player = exoPlayer ?: return
        val pos = player.currentPosition.coerceAtLeast(0L)
        val dur = player.duration.coerceAtLeast(0L)
        if (dur <= 30_000L || pos <= 3_000L) return
        val dao = resumeDao ?: return
        scope.launch {
            runCatching {
                dao.upsert(
                    PlaybackResumeEntity(
                        uriString = track.uriString,
                        positionMs = pos,
                        durationMs = dur,
                        updatedAt = System.currentTimeMillis()
                    )
                )
            }
        }
    }

    private fun startTickerIfNeeded() {
        if (tickerJob?.isActive == true) return
        tickerJob = scope.launch {
            while (true) {
                delay(200L)
                val player = exoPlayer ?: break
                val snap = _state.value
                val track = snap.currentTrack ?: break
                val pos = player.currentPosition.coerceAtLeast(0L)
                val dur = player.duration.takeIf { it > 0L } ?: snap.durationMs
                val loopA = snap.loopAMs
                val loopB = snap.loopBMs
                if (loopA != null && loopB != null && loopB > loopA && pos >= loopB) {
                    player.seekTo(loopA)
                    _state.update { it.copy(positionMs = loopA, durationMs = dur) }
                } else {
                    _state.update { it.copy(positionMs = pos, durationMs = dur, isPlaying = player.isPlaying) }
                }
                val now = System.currentTimeMillis()
                if (player.isPlaying && now - lastSavedAtMs > 4_000L) {
                    lastSavedAtMs = now
                    saveResumePositionNow()
                }
                if (track.isVideo && !player.isPlaying) {
                    // Keep checking for resume without heavy work
                }
            }
        }
    }

    private fun notifyServiceIfAudio() {
        val ctx = appContext ?: return
        val snap = _state.value
        val track = snap.currentTrack ?: return
        if (track.isVideo) return

        val intent = Intent(ctx, MediaPlaybackService::class.java).apply {
            action = MediaPlaybackService.ACTION_UPDATE
        }
        runCatching {
            if (snap.isPlaying) {
                ContextCompat.startForegroundService(ctx, intent)
            } else {
                ctx.startService(intent)
            }
        }
    }

    private fun stopServiceInternal() {
        val ctx = appContext ?: return
        runCatching {
            ctx.stopService(Intent(ctx, MediaPlaybackService::class.java))
        }
    }

    fun inferMimeFromName(name: String): String {
        return when (name.substringAfterLast('.', "").lowercase()) {
            "mp4", "m4v" -> "video/mp4"
            "mkv" -> "video/x-matroska"
            "webm" -> "video/webm"
            "mov" -> "video/quicktime"
            "3gp" -> "video/3gpp"
            "avi" -> "video/x-msvideo"
            "ts" -> "video/mp2t"
            "mp3" -> "audio/mpeg"
            "wav" -> "audio/wav"
            "flac" -> "audio/flac"
            "m4a", "aac" -> "audio/mp4"
            "ogg", "opus" -> "audio/ogg"
            else -> "audio/*"
        }
    }
}

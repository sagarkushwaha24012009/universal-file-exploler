package com.example.media

import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Intent
import android.content.pm.ServiceInfo
import android.media.MediaMetadata
import android.media.session.MediaSession
import android.media.session.PlaybackState
import android.os.Build
import android.os.IBinder
import com.example.MainActivity
import com.example.R

class MediaPlaybackService : Service() {

    private var mediaSession: MediaSession? = null

    override fun onCreate() {
        super.onCreate()
        MediaPlaybackController.ensureContext(this)
        createChannelIfNeeded()
        mediaSession = MediaSession(this, "FileStudioMediaSession").apply {
            setCallback(object : MediaSession.Callback() {
                override fun onPlay() = MediaPlaybackController.togglePlayPause()
                override fun onPause() = MediaPlaybackController.togglePlayPause()
                override fun onSkipToNext() = MediaPlaybackController.playNext()
                override fun onSkipToPrevious() = MediaPlaybackController.playPrevious()
                override fun onStop() {
                    MediaPlaybackController.stopAndClear(this@MediaPlaybackService)
                    stopSelf()
                }
            })
            isActive = true
        }
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        when (intent?.action) {
            ACTION_PLAY_PAUSE -> MediaPlaybackController.togglePlayPause()
            ACTION_NEXT -> MediaPlaybackController.playNext()
            ACTION_PREV -> MediaPlaybackController.playPrevious()
            ACTION_STOP -> {
                MediaPlaybackController.stopAndClear(this)
                stopForeground(STOP_FOREGROUND_REMOVE)
                stopSelf()
                return START_NOT_STICKY
            }
            ACTION_UPDATE, null -> Unit
        }

        val snap = MediaPlaybackController.state.value
        val track = snap.currentTrack
        if (track == null || track.isVideo) {
            stopForeground(STOP_FOREGROUND_REMOVE)
            stopSelf()
            return START_NOT_STICKY
        }

        updateSession(track, snap)
        val notification = buildNotification(track, snap)
        if (snap.isPlaying) {
            try {
                if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                    startForeground(
                        NOTIF_ID,
                        notification,
                        ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK
                    )
                } else {
                    startForeground(NOTIF_ID, notification)
                }
            } catch (_: Exception) {
                // Fallback safely if OS blocks foreground launch under background restrictions
                getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, notification)
            }
        } else {
            stopForeground(STOP_FOREGROUND_DETACH)
            getSystemService(NotificationManager::class.java)?.notify(NOTIF_ID, notification)
        }
        return START_NOT_STICKY
    }

    private fun updateSession(track: MediaTrack, snap: PlaybackSnapshot) {
        val session = mediaSession ?: return
        session.setMetadata(
            MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, track.title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, track.folderLabel)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, snap.durationMs)
                .build()
        )
        val stateCode = if (snap.isPlaying) PlaybackState.STATE_PLAYING else PlaybackState.STATE_PAUSED
        val actions = PlaybackState.ACTION_PLAY or
            PlaybackState.ACTION_PAUSE or
            PlaybackState.ACTION_PLAY_PAUSE or
            PlaybackState.ACTION_SKIP_TO_NEXT or
            PlaybackState.ACTION_SKIP_TO_PREVIOUS or
            PlaybackState.ACTION_STOP
        session.setPlaybackState(
            PlaybackState.Builder()
                .setActions(actions)
                .setState(stateCode, snap.positionMs, snap.playbackSpeed)
                .build()
        )
    }

    private fun buildNotification(track: MediaTrack, snap: PlaybackSnapshot): Notification {
        val openIntent = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP or Intent.FLAG_ACTIVITY_CLEAR_TOP
        }
        val contentPending = PendingIntent.getActivity(
            this,
            10,
            openIntent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )

        val prevPending = serviceActionPendingIntent(ACTION_PREV, 11)
        val playPausePending = serviceActionPendingIntent(ACTION_PLAY_PAUSE, 12)
        val nextPending = serviceActionPendingIntent(ACTION_NEXT, 13)
        val stopPending = serviceActionPendingIntent(ACTION_STOP, 14)

        val playPauseLabel = if (snap.isPlaying) "Pause" else "Play"
        val playPauseIcon = if (snap.isPlaying) android.R.drawable.ic_media_pause else android.R.drawable.ic_media_play
        val subtitle = "${track.folderLabel} • ${snap.currentIndex + 1}/${snap.queue.size.coerceAtLeast(1)}"

        val builder = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            Notification.Builder(this, CHANNEL_ID)
        } else {
            @Suppress("DEPRECATION")
            Notification.Builder(this)
        }

        val mediaStyle = Notification.MediaStyle()
            .setMediaSession(mediaSession?.sessionToken)
            .setShowActionsInCompactView(0, 1, 2)

        return builder
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setContentTitle(track.title)
            .setContentText(subtitle)
            .setContentIntent(contentPending)
            .setOngoing(snap.isPlaying)
            .setOnlyAlertOnce(true)
            .setVisibility(Notification.VISIBILITY_PUBLIC)
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_previous, "Previous", prevPending).build())
            .addAction(Notification.Action.Builder(playPauseIcon, playPauseLabel, playPausePending).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_media_next, "Next", nextPending).build())
            .addAction(Notification.Action.Builder(android.R.drawable.ic_menu_close_clear_cancel, "Close", stopPending).build())
            .setStyle(mediaStyle)
            .build()
    }

    private fun serviceActionPendingIntent(action: String, requestCode: Int): PendingIntent {
        val intent = Intent(this, MediaPlaybackService::class.java).apply { this.action = action }
        return PendingIntent.getService(
            this,
            requestCode,
            intent,
            PendingIntent.FLAG_UPDATE_CURRENT or PendingIntent.FLAG_IMMUTABLE
        )
    }

    private fun createChannelIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val manager = getSystemService(NotificationManager::class.java) ?: return
            val channel = NotificationChannel(
                CHANNEL_ID,
                "Media Playback",
                NotificationManager.IMPORTANCE_LOW
            ).apply {
                description = "Background audio playback controls for File Studio"
                setShowBadge(false)
            }
            manager.createNotificationChannel(channel)
        }
    }

    override fun onDestroy() {
        mediaSession?.isActive = false
        mediaSession?.release()
        mediaSession = null
        super.onDestroy()
    }

    override fun onBind(intent: Intent?): IBinder? = null

    companion object {
        const val CHANNEL_ID = "file_studio_media"
        const val NOTIF_ID = 4102
        const val ACTION_UPDATE = "com.example.media.UPDATE"
        const val ACTION_PLAY_PAUSE = "com.example.media.PLAY_PAUSE"
        const val ACTION_NEXT = "com.example.media.NEXT"
        const val ACTION_PREV = "com.example.media.PREV"
        const val ACTION_STOP = "com.example.media.STOP"
    }
}

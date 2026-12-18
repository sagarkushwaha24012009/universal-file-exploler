package com.example.engine

import android.content.Context
import android.net.Uri
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

@Immutable
data class SubtitleCue(
    val startMs: Long,
    val endMs: Long,
    val text: String
)

object SubtitleParser {

    private val TIME_LINE_REGEX = Regex(
        """(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})\s*-->\s*(\d{1,2}:)?(\d{2}):(\d{2})[,.](\d{3})"""
    )

    suspend fun loadFromUri(context: Context, uri: Uri): Result<List<SubtitleCue>> =
        withContext(Dispatchers.IO) {
            try {
                val raw = context.contentResolver.openInputStream(uri)?.use { stream ->
                    stream.bufferedReader(Charsets.UTF_8).readText()
                } ?: return@withContext Result.failure(IllegalStateException("Could not open subtitle file."))
                val cues = parse(raw)
                if (cues.isEmpty()) {
                    Result.failure(IllegalArgumentException("No valid SRT or VTT subtitle cues found."))
                } else {
                    Result.success(cues)
                }
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    fun parse(content: String): List<SubtitleCue> {
        val normalized = content.replace("\r\n", "\n").replace("\r", "\n")
        val blocks = normalized.split(Regex("\n\\s*\n"))
        val cues = mutableListOf<SubtitleCue>()

        for (block in blocks) {
            val lines = block.lines().map { it.trim() }.filter { it.isNotEmpty() }
            if (lines.isEmpty()) continue
            val timeIdx = lines.indexOfFirst { TIME_LINE_REGEX.containsMatchIn(it) }
            if (timeIdx < 0) continue
            val match = TIME_LINE_REGEX.find(lines[timeIdx]) ?: continue
            val startMs = toMillis(
                match.groupValues[1],
                match.groupValues[2],
                match.groupValues[3],
                match.groupValues[4]
            )
            val endMs = toMillis(
                match.groupValues[5],
                match.groupValues[6],
                match.groupValues[7],
                match.groupValues[8]
            )
            val textLines = lines.drop(timeIdx + 1)
                .map { it.replace(Regex("<[^>]+>"), "").trim() }
                .filter { it.isNotEmpty() }
            if (textLines.isNotEmpty() && endMs >= startMs) {
                cues.add(SubtitleCue(startMs, endMs, textLines.joinToString("\n")))
            }
        }
        return cues.sortedBy { it.startMs }
    }

    fun activeCueText(cues: List<SubtitleCue>, positionMs: Long): String? {
        if (cues.isEmpty()) return null
        return cues.firstOrNull { positionMs in it.startMs..it.endMs }?.text
    }

    private fun toMillis(hoursGroup: String, mins: String, secs: String, millis: String): Long {
        val h = hoursGroup.trimEnd(':').toLongOrNull() ?: 0L
        val m = mins.toLongOrNull() ?: 0L
        val s = secs.toLongOrNull() ?: 0L
        val ms = millis.toLongOrNull() ?: 0L
        return ((h * 3600L) + (m * 60L) + s) * 1000L + ms
    }
}

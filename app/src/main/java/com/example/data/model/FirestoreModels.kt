package com.example.data.model

import androidx.annotation.Keep
import com.google.firebase.Timestamp
import com.google.firebase.firestore.DocumentId
import com.google.firebase.firestore.IgnoreExtraProperties
import com.google.firebase.firestore.ServerTimestamp

enum class WorkspaceColor(val token: String, val label: String) {
    CORAL("CORAL", "Coral"),
    TEAL("TEAL", "Teal"),
    YELLOW("YELLOW", "Yellow"),
    INK("INK", "Ink");

    companion object {
        fun fromRaw(raw: String): WorkspaceColor =
            entries.firstOrNull { it.token == raw } ?: CORAL
    }
}

enum class AiMode(val token: String, val label: String) {
    CHAT("CHAT", "Balanced"),
    QUICK("QUICK", "Quick"),
    DEEP("DEEP", "Deep Think"),
    SUMMARIZE("SUMMARIZE", "Summarize"),
    CODE("CODE", "Code Expert"),
    VISION("VISION", "Vision"),
    IMAGE_GEN("IMAGE_GEN", "Image Studio");

    companion object {
        fun fromRaw(raw: String): AiMode =
            entries.firstOrNull { it.token == raw } ?: CHAT
    }
}

enum class DefaultViewMode(val token: String, val label: String) {
    GRID("GRID", "Grid"),
    LIST("LIST", "List");

    companion object {
        fun fromRaw(raw: String): DefaultViewMode =
            entries.firstOrNull { it.token == raw } ?: GRID
    }
}

enum class DefaultAiMode(val token: String, val label: String) {
    BALANCED("BALANCED", "Balanced"),
    QUICK("QUICK", "Quick"),
    DEEP("DEEP", "Deep");

    companion object {
        fun fromRaw(raw: String): DefaultAiMode =
            entries.firstOrNull { it.token == raw } ?: BALANCED
    }
}

@Keep
@IgnoreExtraProperties
data class Workspace(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val colorToken: String = WorkspaceColor.CORAL.token,
    val description: String = "",
    val pinnedCount: Long = 0L,
    val itemUris: List<String> = emptyList(),
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class FileBookmark(
    @DocumentId val id: String = "",
    val userId: String = "",
    val displayName: String = "",
    val extension: String = "",
    val mimeType: String = "",
    val departmentId: String = "other",
    val uriString: String = "",
    val sizeBytes: Long = 0L,
    val sha256Hex: String = "",
    val tags: List<String> = emptyList(),
    val note: String = "",
    val favorite: Boolean = false,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class AiSession(
    @DocumentId val id: String = "",
    val userId: String = "",
    val title: String = "",
    val contextFileName: String = "",
    val mode: String = AiMode.CHAT.token,
    val lastPrompt: String = "",
    val lastResponse: String = "",
    val messageCount: Long = 0L,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class ConversionPreset(
    @DocumentId val id: String = "",
    val userId: String = "",
    val name: String = "",
    val sourceCategory: String = "Images",
    val targetFormat: String = "webp",
    val quality: Long = 80L,
    val maxDimensionPx: Long = 1920L,
    val stripMetadata: Boolean = true,
    @ServerTimestamp val createdAt: Timestamp? = null,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

@Keep
@IgnoreExtraProperties
data class UserPreferences(
    @DocumentId val id: String = "default",
    val userId: String = "",
    val darkModeEnabled: Boolean = false,
    val highContrastBorders: Boolean = false,
    val defaultViewMode: String = DefaultViewMode.GRID.token,
    val aiConsentGranted: Boolean = false,
    val defaultAiMode: String = DefaultAiMode.BALANCED.token,
    val stripExifOnExport: Boolean = true,
    @ServerTimestamp val updatedAt: Timestamp? = null
)

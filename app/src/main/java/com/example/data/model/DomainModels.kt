package com.example.data.model

import androidx.compose.runtime.Immutable

enum class FileCapability(val shortLabel: String, val fullLabel: String) {
    IDENTIFY("ID", "Identify"),
    METADATA("META", "Metadata"),
    PREVIEW("PREV", "Preview"),
    VIEW_PLAY("VIEW", "View / Play"),
    INSPECT("INSP", "Inspect"),
    EDIT("EDIT", "Edit"),
    CONVERT("CONV", "Convert"),
    EXPORT("EXP", "Export")
}

enum class SupportLevel(val label: String) {
    FULL("Supported"),
    PARTIAL("Partial"),
    VIEW_ONLY("View Only"),
    INSPECT_ONLY("Inspect Only"),
    UNSUPPORTED("Unsupported")
}

@Immutable
data class DepartmentInfo(
    val id: String,
    val number: Int,
    val title: String,
    val summary: String,
    val sampleExtensions: List<String>,
    val accentToken: String
)

@Immutable
data class FormatEntry(
    val extension: String,
    val formatName: String,
    val departmentId: String,
    val mimeType: String,
    val magicSignatureHex: String,
    val capabilities: Map<FileCapability, SupportLevel>,
    val convertibleTo: List<String> = emptyList(),
    val honestyNote: String = ""
) {
    fun supports(capability: FileCapability): SupportLevel =
        capabilities[capability] ?: SupportLevel.UNSUPPORTED
}

@Immutable
data class MagicDetectionResult(
    val detectedLabel: String,
    val detectedExtension: String,
    val detectedMimeType: String,
    val signatureHex: String,
    val matchesExtension: Boolean,
    val mismatchWarning: String? = null
)

@Immutable
data class ArchiveEntryItem(
    val name: String,
    val compressedSize: Long,
    val uncompressedSize: Long,
    val crcHex: String,
    val isDirectory: Boolean
)

@Immutable
data class InspectedFile(
    val uriString: String,
    val displayName: String,
    val extension: String,
    val reportedMimeType: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long?,
    val magicResult: MagicDetectionResult,
    val departmentId: String,
    val matchedFormat: FormatEntry?,
    val md5Hex: String = "",
    val sha1Hex: String = "",
    val sha256Hex: String = "",
    val crc32Hex: String = "",
    val entropyBits: Double = 0.0,
    val hexPreview: String = "",
    val extractedStrings: List<String> = emptyList(),
    val textContent: String = "",
    val textTruncated: Boolean = false,
    val exifSummary: Map<String, String> = emptyMap(),
    val archiveEntries: List<ArchiveEntryItem> = emptyList(),
    val pdfPageCount: Int = 0
)

enum class JobStatus(val label: String) {
    RUNNING("Running"),
    COMPLETED("Done"),
    FAILED("Failed"),
    CANCELLED("Cancelled")
}

@Immutable
data class ActiveJob(
    val id: String,
    val title: String,
    val subtitle: String,
    val progress: Float,
    val status: JobStatus,
    val outputUriString: String? = null,
    val errorMessage: String? = null,
    val createdAtMillis: Long = System.currentTimeMillis()
)

enum class ViewerKind {
    IMAGE,
    PDF,
    TEXT_CODE,
    AUDIO_VIDEO,
    ARCHIVE,
    BINARY_INSPECTOR
}

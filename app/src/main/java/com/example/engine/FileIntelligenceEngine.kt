package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.BitmapFactory
import android.graphics.pdf.PdfRenderer
import android.media.ExifInterface
import android.net.Uri
import android.provider.OpenableColumns
import com.example.data.model.ArchiveEntryItem
import com.example.data.model.InspectedFile
import com.example.data.model.MagicDetectionResult
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.security.MessageDigest
import java.util.zip.CRC32
import java.util.zip.ZipEntry
import java.util.zip.ZipInputStream
import java.util.zip.ZipOutputStream
import kotlin.math.ln

object FileIntelligenceEngine {

    private const val MAX_TEXT_PREVIEW_BYTES = 200_000
    private const val MAX_HEX_PREVIEW_BYTES = 2_048
    private const val MAX_HASH_BYTES = 64L * 1024L * 1024L // 64MB safety cap for instant interactive inspection
    private const val MAX_ARCHIVE_ENTRIES = 300
    private const val MAX_EXTRACT_TOTAL_BYTES = 128L * 1024L * 1024L // zip-bomb guard

    suspend fun inspectUri(context: Context, uri: Uri): Result<InspectedFile> = withContext(Dispatchers.IO) {
        try {
            val resolver = context.contentResolver
            var displayName = uri.lastPathSegment?.substringAfterLast('/') ?: "file"
            var sizeBytes = 0L
            var lastModified: Long? = null

            resolver.query(uri, null, null, null, null)?.use { cursor ->
                if (cursor.moveToFirst()) {
                    val nameIdx = cursor.getColumnIndex(OpenableColumns.DISPLAY_NAME)
                    if (nameIdx >= 0 && !cursor.isNull(nameIdx)) {
                        displayName = cursor.getString(nameIdx)
                    }
                    val sizeIdx = cursor.getColumnIndex(OpenableColumns.SIZE)
                    if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) {
                        sizeBytes = cursor.getLong(sizeIdx)
                    }
                    val modIdx = cursor.getColumnIndex("last_modified")
                    if (modIdx >= 0 && !cursor.isNull(modIdx)) {
                        lastModified = cursor.getLong(modIdx)
                    }
                }
            }

            if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                val f = File(uri.path!!)
                if (f.exists()) {
                    displayName = f.name
                    sizeBytes = f.length()
                    lastModified = f.lastModified()
                }
            }

            val rawMime = resolver.getType(uri)
            val extension = displayName.substringAfterLast('.', "").lowercase()
            val reportedMime = rawMime?.takeIf { it.isNotBlank() }
                ?: android.webkit.MimeTypeMap.getSingleton().getMimeTypeFromExtension(extension)
                ?: "application/octet-stream"

            // Read header bytes for magic detection, hex preview, strings & text preview
            val headerBytes = ByteArrayOutputStream()
            val previewBuffer = ByteArray(8192)
            val md5 = MessageDigest.getInstance("MD5")
            val sha1 = MessageDigest.getInstance("SHA-1")
            val sha256 = MessageDigest.getInstance("SHA-256")
            val crc32 = CRC32()
            val byteFreq = LongArray(256)
            var totalRead = 0L
            var truncatedHash = false

            resolver.openInputStream(uri)?.use { raw ->
                BufferedInputStream(raw).use { input ->
                    while (true) {
                        val read = input.read(previewBuffer)
                        if (read <= 0) break
                        if (headerBytes.size() < MAX_TEXT_PREVIEW_BYTES) {
                            val toCopy = minOf(read, MAX_TEXT_PREVIEW_BYTES - headerBytes.size())
                            headerBytes.write(previewBuffer, 0, toCopy)
                        }
                        if (totalRead + read <= MAX_HASH_BYTES) {
                            md5.update(previewBuffer, 0, read)
                            sha1.update(previewBuffer, 0, read)
                            sha256.update(previewBuffer, 0, read)
                            crc32.update(previewBuffer, 0, read)
                            for (i in 0 until read) {
                                byteFreq[previewBuffer[i].toInt() and 0xFF]++
                            }
                            totalRead += read
                        } else {
                            truncatedHash = true
                            break
                        }
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open file stream for reading."))

            if (sizeBytes == 0L && totalRead > 0L) sizeBytes = totalRead

            val sample = headerBytes.toByteArray()
            val magicResult = detectMagic(sample, extension, reportedMime)
            val effectiveExt = if (extension.isNotBlank()) extension else magicResult.detectedExtension
            val matchedFormat = FormatRegistry.findByExtension(effectiveExt)
                ?: FormatRegistry.findByExtension(magicResult.detectedExtension)
            val departmentId = matchedFormat?.departmentId
                ?: guessDepartment(effectiveExt, magicResult.detectedMimeType)

            val entropy = calculateEntropy(byteFreq, totalRead)
            val hexPreview = buildHexDump(sample.copyOf(minOf(sample.size, MAX_HEX_PREVIEW_BYTES)))
            val strings = extractPrintableStrings(sample, minLen = 4, limit = 80)

            val viewerKind = FormatRegistry.chooseViewerKind(effectiveExt, reportedMime)
            val isLikelyText = viewerKind == com.example.data.model.ViewerKind.TEXT_CODE || looksLikeUtf8Text(sample)
            val textContent = if (isLikelyText) String(sample, Charsets.UTF_8) else ""
            val textTruncated = isLikelyText && sizeBytes > MAX_TEXT_PREVIEW_BYTES

            val exifSummary = if (viewerKind == com.example.data.model.ViewerKind.IMAGE) {
                readExifSummary(context, uri)
            } else {
                emptyMap()
            }

            val archiveEntries = if (viewerKind == com.example.data.model.ViewerKind.ARCHIVE) {
                readZipEntries(context, uri)
            } else {
                emptyList()
            }

            val pdfPages = if (viewerKind == com.example.data.model.ViewerKind.PDF) {
                readPdfPageCount(context, uri)
            } else {
                0
            }

            val suffix = if (truncatedHash) " (first 64MB)" else ""
            Result.success(
                InspectedFile(
                    uriString = uri.toString(),
                    displayName = displayName,
                    extension = effectiveExt,
                    reportedMimeType = reportedMime,
                    sizeBytes = sizeBytes,
                    lastModifiedMillis = lastModified,
                    magicResult = magicResult,
                    departmentId = departmentId,
                    matchedFormat = matchedFormat,
                    md5Hex = md5.digest().toHex() + suffix,
                    sha1Hex = sha1.digest().toHex() + suffix,
                    sha256Hex = sha256.digest().toHex() + suffix,
                    crc32Hex = "%08X".format(crc32.value) + suffix,
                    entropyBits = entropy,
                    hexPreview = hexPreview,
                    extractedStrings = strings,
                    textContent = textContent,
                    textTruncated = textTruncated,
                    exifSummary = exifSummary,
                    archiveEntries = archiveEntries,
                    pdfPageCount = pdfPages
                )
            )
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun detectMagic(bytes: ByteArray, extension: String, reportedMime: String): MagicDetectionResult {
        val hexHeader = bytes.take(12).joinToString(" ") { "%02X".format(it) }
        fun startsWith(vararg sig: Int): Boolean =
            bytes.size >= sig.size && sig.indices.all { (bytes[it].toInt() and 0xFF) == sig[it] }
        fun asciiAt(offset: Int, value: String): Boolean {
            if (bytes.size < offset + value.length) return false
            return value.indices.all { bytes[offset + it].toInt().toChar() == value[it] }
        }

        val (label, detExt, detMime) = when {
            startsWith(0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A) -> Triple("PNG Image", "png", "image/png")
            startsWith(0xFF, 0xD8, 0xFF) -> Triple("JPEG Image", "jpg", "image/jpeg")
            startsWith(0x47, 0x49, 0x46, 0x38) -> Triple("GIF Image", "gif", "image/gif")
            asciiAt(0, "RIFF") && asciiAt(8, "WEBP") -> Triple("WebP Image", "webp", "image/webp")
            asciiAt(0, "RIFF") && asciiAt(8, "WAVE") -> Triple("WAVE Audio", "wav", "audio/wav")
            startsWith(0x42, 0x4D) -> Triple("BMP Image", "bmp", "image/bmp")
            startsWith(0x25, 0x50, 0x44, 0x46) -> Triple("PDF Document", "pdf", "application/pdf")
            startsWith(0x50, 0x4B, 0x03, 0x04) || startsWith(0x50, 0x4B, 0x05, 0x06) -> {
                when (extension) {
                    "apk" -> Triple("Android Package (ZIP)", "apk", "application/vnd.android.package-archive")
                    "jar" -> Triple("Java Archive (ZIP)", "jar", "application/java-archive")
                    "docx" -> Triple("Word OOXML (ZIP)", "docx", "application/vnd.openxmlformats-officedocument.wordprocessingml.document")
                    "xlsx" -> Triple("Excel OOXML (ZIP)", "xlsx", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet")
                    "pptx" -> Triple("PowerPoint OOXML (ZIP)", "pptx", "application/vnd.openxmlformats-officedocument.presentationml.presentation")
                    "epub" -> Triple("EPUB eBook (ZIP)", "epub", "application/epub+zip")
                    else -> Triple("ZIP Archive", "zip", "application/zip")
                }
            }
            startsWith(0x1F, 0x8B) -> Triple("GZIP Archive", "gz", "application/gzip")
            startsWith(0x37, 0x7A, 0xBC, 0xAF, 0x27, 0x1C) -> Triple("7-Zip Archive", "7z", "application/x-7z-compressed")
            startsWith(0x52, 0x61, 0x72, 0x21, 0x1A, 0x07) -> Triple("RAR Archive", "rar", "application/vnd.rar")
            asciiAt(0, "SQLite format 3") -> Triple("SQLite Database", "sqlite", "application/vnd.sqlite3")
            startsWith(0x7F, 0x45, 0x4C, 0x46) -> Triple("ELF Binary", "elf", "application/x-elf")
            startsWith(0x4D, 0x5A) -> Triple("PE/MZ Executable", "exe", "application/vnd.microsoft.portable-executable")
            startsWith(0x64, 0x65, 0x78, 0x0A) -> Triple("Dalvik DEX", "dex", "application/octet-stream")
            startsWith(0x00, 0x61, 0x73, 0x6D) -> Triple("WebAssembly", "wasm", "application/wasm")
            asciiAt(0, "fLaC") -> Triple("FLAC Audio", "flac", "audio/flac")
            asciiAt(0, "OggS") -> Triple("Ogg Container", "ogg", "audio/ogg")
            asciiAt(0, "ID3") || startsWith(0xFF, 0xFB) || startsWith(0xFF, 0xF3) -> Triple("MP3 Audio", "mp3", "audio/mpeg")
            asciiAt(4, "ftyp") -> {
                val brand = if (bytes.size >= 12) String(bytes, 8, 4, Charsets.US_ASCII) else ""
                when {
                    brand.startsWith("heic") || brand.startsWith("heix") -> Triple("HEIC Image", "heic", "image/heic")
                    brand.startsWith("M4A") -> Triple("M4A Audio", "m4a", "audio/mp4")
                    brand.startsWith("qt") -> Triple("QuickTime MOV", "mov", "video/quicktime")
                    else -> Triple("MP4 Media", "mp4", "video/mp4")
                }
            }
            startsWith(0x1A, 0x45, 0xDF, 0xA3) -> Triple("Matroska / WebM", if (extension == "webm") "webm" else "mkv", if (extension == "webm") "video/webm" else "video/x-matroska")
            startsWith(0x38, 0x42, 0x50, 0x53) -> Triple("Photoshop PSD", "psd", "image/vnd.adobe.photoshop")
            startsWith(0x4F, 0x54, 0x54, 0x4F) -> Triple("OpenType Font", "otf", "font/otf")
            startsWith(0x00, 0x01, 0x00, 0x00) -> Triple("TrueType Font", "ttf", "font/ttf")
            looksLikeUtf8Text(bytes) -> {
                val prefix = String(bytes.copyOf(minOf(bytes.size, 256)), Charsets.UTF_8).trimStart()
                when {
                    prefix.startsWith("{") || prefix.startsWith("[") -> Triple("JSON Text", "json", "application/json")
                    prefix.startsWith("<svg", ignoreCase = true) || (prefix.startsWith("<?xml") && prefix.contains("<svg", ignoreCase = true)) -> Triple("SVG Vector XML", "svg", "image/svg+xml")
                    prefix.startsWith("<?xml") -> Triple("XML Document", "xml", "application/xml")
                    prefix.startsWith("<!DOCTYPE html", ignoreCase = true) || prefix.startsWith("<html", ignoreCase = true) -> Triple("HTML Document", "html", "text/html")
                    prefix.startsWith("WEBVTT") -> Triple("WebVTT Subtitles", "vtt", "text/vtt")
                    prefix.startsWith("BEGIN:VCARD") -> Triple("vCard Contact", "vcf", "text/vcard")
                    prefix.startsWith("-----BEGIN") -> Triple("PEM Security Block", "pem", "application/x-pem-file")
                    else -> Triple("UTF-8 Plain Text", extension.ifBlank { "txt" }, reportedMime.ifBlank { "text/plain" })
                }
            }
            else -> Triple("Binary / Unknown Signature", extension.ifBlank { "bin" }, reportedMime)
        }

        val normalizedExt = extension.lowercase()
        val compatible = normalizedExt.isBlank() ||
            normalizedExt == detExt ||
            (normalizedExt == "jpeg" && detExt == "jpg") ||
            (normalizedExt == "jpg" && detExt == "jpeg") ||
            (normalizedExt in setOf("txt", "md", "kt", "java", "py", "js", "ts", "css", "sql", "csv", "tsv", "log", "yaml", "yml", "toml", "ini", "cfg", "obj", "srt", "eml", "geojson") && detMime.startsWith("text/")) ||
            (normalizedExt == "geojson" && detExt == "json") ||
            (normalizedExt in setOf("gpx", "kml") && detExt == "xml") ||
            (normalizedExt in setOf("db", "sqlite3") && detExt == "sqlite") ||
            (normalizedExt == "so" && detExt == "elf") ||
            (detExt == "bin")

        val warning = if (!compatible) {
            "Extension .$normalizedExt does not match detected magic signature ($label)."
        } else null

        return MagicDetectionResult(
            detectedLabel = label,
            detectedExtension = detExt,
            detectedMimeType = detMime,
            signatureHex = hexHeader,
            matchesExtension = compatible,
            mismatchWarning = warning
        )
    }

    private fun guessDepartment(ext: String, mime: String): String = when {
        mime.startsWith("image/") -> "images"
        mime.startsWith("audio/") -> "audio"
        mime.startsWith("video/") -> "video"
        mime.startsWith("text/") -> if (ext in setOf("kt", "java", "py", "js", "ts")) "code" else "documents"
        else -> "system"
    }

    private fun calculateEntropy(freq: LongArray, total: Long): Double {
        if (total <= 0L) return 0.0
        var entropy = 0.0
        for (count in freq) {
            if (count > 0L) {
                val p = count.toDouble() / total.toDouble()
                entropy -= p * (ln(p) / ln(2.0))
            }
        }
        return entropy.coerceIn(0.0, 8.0)
    }

    private fun buildHexDump(bytes: ByteArray): String {
        val sb = StringBuilder()
        var offset = 0
        while (offset < bytes.size) {
            sb.append("%04X: ".format(offset))
            val end = minOf(offset + 12, bytes.size)
            for (i in offset until offset + 12) {
                if (i < end) sb.append("%02X ".format(bytes[i]))
                else sb.append("   ")
            }
            sb.append(" ")
            for (i in offset until end) {
                val b = bytes[i].toInt() and 0xFF
                sb.append(if (b in 32..126) b.toChar() else '.')
            }
            sb.append('\n')
            offset += 12
        }
        return sb.toString().trimEnd()
    }

    private fun extractPrintableStrings(bytes: ByteArray, minLen: Int, limit: Int): List<String> {
        val results = mutableListOf<String>()
        val current = StringBuilder()
        for (raw in bytes) {
            val b = raw.toInt() and 0xFF
            if (b in 32..126) {
                current.append(b.toChar())
            } else {
                if (current.length >= minLen) {
                    results.add(current.toString().take(96))
                    if (results.size >= limit) return results
                }
                current.setLength(0)
            }
        }
        if (current.length >= minLen && results.size < limit) {
            results.add(current.toString().take(96))
        }
        return results
    }

    private fun looksLikeUtf8Text(bytes: ByteArray): Boolean {
        if (bytes.isEmpty()) return false
        var controlCount = 0
        val checkLen = minOf(bytes.size, 1024)
        for (i in 0 until checkLen) {
            val b = bytes[i].toInt() and 0xFF
            if (b == 0) return false
            if (b < 0x09 || (b in 0x0E..0x1F)) controlCount++
        }
        return controlCount.toDouble() / checkLen.toDouble() < 0.05
    }

    private fun readExifSummary(context: Context, uri: Uri): Map<String, String> = try {
        val map = linkedMapOf<String, String>()
        context.contentResolver.openInputStream(uri)?.use { stream ->
            val exif = ExifInterface(stream)
            fun putIfPresent(label: String, tag: String) {
                val value = exif.getAttribute(tag)
                if (!value.isNullOrBlank()) map[label] = value
            }
            putIfPresent("Camera Make", ExifInterface.TAG_MAKE)
            putIfPresent("Camera Model", ExifInterface.TAG_MODEL)
            putIfPresent("Captured", ExifInterface.TAG_DATETIME_ORIGINAL)
            putIfPresent("Exposure", ExifInterface.TAG_EXPOSURE_TIME)
            putIfPresent("Aperture", ExifInterface.TAG_F_NUMBER)
            putIfPresent("ISO", ExifInterface.TAG_ISO_SPEED_RATINGS)
            putIfPresent("Orientation", ExifInterface.TAG_ORIENTATION)
            putIfPresent("Width", ExifInterface.TAG_IMAGE_WIDTH)
            putIfPresent("Height", ExifInterface.TAG_IMAGE_LENGTH)
            putIfPresent("GPS Lat", ExifInterface.TAG_GPS_LATITUDE)
            putIfPresent("GPS Lon", ExifInterface.TAG_GPS_LONGITUDE)
        }
        map
    } catch (_: Exception) {
        emptyMap()
    }

    private fun readZipEntries(context: Context, uri: Uri): List<ArchiveEntryItem> = try {
        val entries = mutableListOf<ArchiveEntryItem>()
        context.contentResolver.openInputStream(uri)?.use { raw ->
            ZipInputStream(BufferedInputStream(raw)).use { zis ->
                while (entries.size < MAX_ARCHIVE_ENTRIES) {
                    val entry = zis.nextEntry ?: break
                    entries.add(
                        ArchiveEntryItem(
                            name = entry.name,
                            compressedSize = entry.compressedSize.coerceAtLeast(0L),
                            uncompressedSize = entry.size.coerceAtLeast(0L),
                            crcHex = if (entry.crc >= 0L) "%08X".format(entry.crc) else "--",
                            isDirectory = entry.isDirectory
                        )
                    )
                    zis.closeEntry()
                }
            }
        }
        entries
    } catch (_: Exception) {
        emptyList()
    }

    suspend fun extractZipSafely(
        context: Context,
        zipUri: Uri,
        destDir: File,
        onlyEntryName: String? = null
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            if (!destDir.exists()) destDir.mkdirs()
            val canonicalDest = destDir.canonicalPath + File.separator
            var extractedCount = 0
            var totalBytes = 0L
            val buffer = ByteArray(8192)

            context.contentResolver.openInputStream(zipUri)?.use { raw ->
                ZipInputStream(BufferedInputStream(raw)).use { zis ->
                    while (true) {
                        val entry = zis.nextEntry ?: break
                        if (onlyEntryName != null && entry.name != onlyEntryName) {
                            zis.closeEntry()
                            continue
                        }
                        val targetFile = File(destDir, entry.name)
                        // Zip-slip guard
                        if (!targetFile.canonicalPath.startsWith(canonicalDest)) {
                            zis.closeEntry()
                            return@withContext Result.failure(SecurityException("Blocked unsafe archive entry path: ${entry.name}"))
                        }
                        if (entry.isDirectory) {
                            targetFile.mkdirs()
                        } else {
                            targetFile.parentFile?.mkdirs()
                            FileOutputStream(targetFile).use { fos ->
                                while (true) {
                                    val count = zis.read(buffer)
                                    if (count <= 0) break
                                    totalBytes += count
                                    if (totalBytes > MAX_EXTRACT_TOTAL_BYTES) {
                                        return@withContext Result.failure(SecurityException("Archive exceeds safe 128MB extraction guard."))
                                    }
                                    fos.write(buffer, 0, count)
                                }
                            }
                            extractedCount++
                        }
                        zis.closeEntry()
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Unable to open ZIP stream."))
            Result.success(extractedCount)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createZipFromUris(
        context: Context,
        uris: List<Pair<String, Uri>>,
        outputUri: Uri
    ): Result<Int> = withContext(Dispatchers.IO) {
        try {
            var count = 0
            val buffer = ByteArray(8192)
            context.contentResolver.openOutputStream(outputUri)?.use { rawOut ->
                ZipOutputStream(rawOut).use { zos ->
                    for ((name, uri) in uris) {
                        val safeName = name.substringAfterLast('/').substringAfterLast('\\').ifBlank { "item_$count" }
                        context.contentResolver.openInputStream(uri)?.use { input ->
                            zos.putNextEntry(ZipEntry(safeName))
                            while (true) {
                                val read = input.read(buffer)
                                if (read <= 0) break
                                zos.write(buffer, 0, read)
                            }
                            zos.closeEntry()
                            count++
                        }
                    }
                }
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination ZIP URI."))
            Result.success(count)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun readPdfPageCount(context: Context, uri: Uri): Int = try {
        context.contentResolver.openFileDescriptor(uri, "r")?.use { pfd ->
            PdfRenderer(pfd).use { renderer ->
                renderer.pageCount
            }
        } ?: 0
    } catch (_: Exception) {
        0
    }

    suspend fun loadSampledBitmap(context: Context, uri: Uri, maxDim: Int = 1280): Bitmap? =
        withContext(Dispatchers.IO) {
            try {
                val bounds = BitmapFactory.Options().apply { inJustDecodeBounds = true }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, bounds)
                }
                if (bounds.outWidth <= 0 || bounds.outHeight <= 0) return@withContext null
                var sample = 1
                while (bounds.outWidth / sample > maxDim || bounds.outHeight / sample > maxDim) {
                    sample *= 2
                }
                val opts = BitmapFactory.Options().apply { inSampleSize = sample }
                context.contentResolver.openInputStream(uri)?.use {
                    BitmapFactory.decodeStream(it, null, opts)
                }
            } catch (_: Exception) {
                null
            }
        }

    suspend fun extractPaletteHex(bitmap: Bitmap): List<String> = withContext(Dispatchers.Default) {
        val scaled = Bitmap.createScaledBitmap(bitmap, 24, 24, true)
        val buckets = mutableMapOf<Int, Int>()
        for (y in 0 until scaled.height) {
            for (x in 0 until scaled.width) {
                val px = scaled.getPixel(x, y)
                val alpha = (px ushr 24) and 0xFF
                if (alpha < 128) continue
                val r = ((px ushr 16) and 0xFF) / 32 * 32
                val g = ((px ushr 8) and 0xFF) / 32 * 32
                val b = (px and 0xFF) / 32 * 32
                val quantized = (r shl 16) or (g shl 8) or b
                buckets[quantized] = (buckets[quantized] ?: 0) + 1
            }
        }
        buckets.entries
            .sortedByDescending { it.value }
            .take(5)
            .map { "#%06X".format(it.key) }
    }

    private fun ByteArray.toHex(): String = joinToString("") { "%02x".format(it) }

    fun formatBytes(bytes: Long): String = when {
        bytes < 1024L -> "$bytes B"
        bytes < 1024L * 1024L -> "%.1f KB".format(bytes / 1024.0)
        bytes < 1024L * 1024L * 1024L -> "%.2f MB".format(bytes / (1024.0 * 1024.0))
        else -> "%.2f GB".format(bytes / (1024.0 * 1024.0 * 1024.0))
    }
}

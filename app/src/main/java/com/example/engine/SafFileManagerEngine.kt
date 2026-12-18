package com.example.engine

import android.content.Context
import android.net.Uri
import android.os.Environment
import android.os.StatFs
import android.provider.DocumentsContract
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

@Immutable
data class StorageStats(
    val totalBytes: Long,
    val freeBytes: Long,
    val usedBytes: Long
)

@Immutable
data class FolderCrumb(
    val label: String,
    val treeUri: Uri,
    val documentId: String
)

@Immutable
data class FileEntryItem(
    val uriString: String,
    val documentId: String,
    val treeUriString: String,
    val name: String,
    val mimeType: String,
    val extension: String,
    val sizeBytes: Long,
    val lastModifiedMillis: Long,
    val isDirectory: Boolean,
    val flags: Int = 0
) {
    val canDelete: Boolean
        get() = isLocalFile || (flags and DocumentsContract.Document.FLAG_SUPPORTS_DELETE) != 0
    val canRename: Boolean
        get() = isLocalFile || (flags and DocumentsContract.Document.FLAG_SUPPORTS_RENAME) != 0
    val canWrite: Boolean
        get() = isLocalFile ||
            (flags and DocumentsContract.Document.FLAG_SUPPORTS_WRITE) != 0 ||
            (flags and DocumentsContract.Document.FLAG_DIR_SUPPORTS_CREATE) != 0
}

enum class SmartCategory(val label: String) {
    ALL("All"),
    FOLDERS("Folders"),
    IMAGES("Images"),
    VIDEO("Video"),
    AUDIO("Audio"),
    DOCS("Docs"),
    ARCHIVES("Archives"),
    CODE("Code"),
    APKS("APKs");

    fun matches(entry: FileEntryItem): Boolean = when (this) {
        ALL -> true
        FOLDERS -> entry.isDirectory
        IMAGES -> !entry.isDirectory && (entry.mimeType.startsWith("image/") || entry.extension in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic", "svg"))
        VIDEO -> !entry.isDirectory && (entry.mimeType.startsWith("video/") || entry.extension in setOf("mp4", "mkv", "webm", "mov", "3gp", "avi"))
        AUDIO -> !entry.isDirectory && (entry.mimeType.startsWith("audio/") || entry.extension in setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "opus"))
        DOCS -> !entry.isDirectory && (entry.extension in setOf("pdf", "txt", "md", "docx", "doc", "xlsx", "xls", "pptx", "ppt", "csv", "tsv", "epub", "rtf"))
        ARCHIVES -> !entry.isDirectory && (entry.extension in setOf("zip", "gz", "tar", "7z", "rar", "bz2", "xz"))
        CODE -> !entry.isDirectory && (entry.extension in setOf("kt", "java", "py", "js", "ts", "json", "xml", "yaml", "yml", "toml", "html", "css", "sql", "sh", "c", "cpp", "rs", "go"))
        APKS -> !entry.isDirectory && (entry.extension in setOf("apk", "aab", "apkm", "jar"))
    }
}

enum class FileSortMode(val label: String) {
    NAME_ASC("Name (A-Z)"),
    NAME_DESC("Name (Z-A)"),
    SIZE_DESC("Largest first"),
    DATE_DESC("Newest first"),
    TYPE("Type")
}

@Immutable
data class DuplicateGroup(
    val sha256Hex: String,
    val sizeBytes: Long,
    val files: List<FileEntryItem>
)

@Immutable
data class StorageScanResult(
    val scannedFileCount: Int,
    val scannedBytes: Long,
    val largeFiles: List<FileEntryItem>,
    val duplicateGroups: List<DuplicateGroup>
)

object SafFileManagerEngine {

    private val PROJECTION = arrayOf(
        DocumentsContract.Document.COLUMN_DOCUMENT_ID,
        DocumentsContract.Document.COLUMN_DISPLAY_NAME,
        DocumentsContract.Document.COLUMN_MIME_TYPE,
        DocumentsContract.Document.COLUMN_SIZE,
        DocumentsContract.Document.COLUMN_LAST_MODIFIED,
        DocumentsContract.Document.COLUMN_FLAGS
    )

    fun readDeviceStorageStats(): StorageStats = try {
        val path = Environment.getDataDirectory().path
        val stat = StatFs(path)
        val total = stat.totalBytes.coerceAtLeast(1L)
        val free = stat.availableBytes.coerceIn(0L, total)
        StorageStats(
            totalBytes = total,
            freeBytes = free,
            usedBytes = (total - free).coerceAtLeast(0L)
        )
    } catch (_: Exception) {
        StorageStats(totalBytes = 1L, freeBytes = 0L, usedBytes = 0L)
    }

    fun getRootDocumentId(treeUri: Uri): String =
        DocumentsContract.getTreeDocumentId(treeUri)

    fun deriveRootLabel(context: Context, treeUri: Uri): String {
        return try {
            val docId = getRootDocumentId(treeUri)
            val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
            context.contentResolver.query(docUri, arrayOf(DocumentsContract.Document.COLUMN_DISPLAY_NAME), null, null, null)?.use { c ->
                if (c.moveToFirst() && !c.isNull(0)) return c.getString(0)
            }
            docId.substringAfterLast(':').substringAfterLast('/').ifBlank { "Folder" }
        } catch (_: Exception) {
            treeUri.lastPathSegment?.substringAfterLast(':')?.substringAfterLast('/')?.ifBlank { "Folder" } ?: "Folder"
        }
    }

    suspend fun listChildren(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String
    ): Result<List<FileEntryItem>> = withContext(Dispatchers.IO) {
        try {
            val childrenUri = DocumentsContract.buildChildDocumentsUriUsingTree(treeUri, parentDocumentId)
            val results = mutableListOf<FileEntryItem>()
            context.contentResolver.query(childrenUri, PROJECTION, null, null, null)?.use { cursor ->
                val idIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DOCUMENT_ID)
                val nameIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_DISPLAY_NAME)
                val mimeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_MIME_TYPE)
                val sizeIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_SIZE)
                val modIdx = cursor.getColumnIndexOrThrow(DocumentsContract.Document.COLUMN_LAST_MODIFIED)
                val flagsIdx = cursor.getColumnIndex(DocumentsContract.Document.COLUMN_FLAGS)

                while (cursor.moveToNext()) {
                    coroutineContext.ensureActive()
                    val docId = cursor.getString(idIdx) ?: continue
                    val name = cursor.getString(nameIdx) ?: "unnamed"
                    val mime = cursor.getString(mimeIdx) ?: "application/octet-stream"
                    val size = if (cursor.isNull(sizeIdx)) 0L else cursor.getLong(sizeIdx)
                    val modified = if (cursor.isNull(modIdx)) 0L else cursor.getLong(modIdx)
                    val flags = if (flagsIdx >= 0 && !cursor.isNull(flagsIdx)) cursor.getInt(flagsIdx) else 0
                    val isDir = mime == DocumentsContract.Document.MIME_TYPE_DIR
                    val docUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, docId)
                    val ext = if (isDir) "" else name.substringAfterLast('.', "").lowercase()
                    results.add(
                        FileEntryItem(
                            uriString = docUri.toString(),
                            documentId = docId,
                            treeUriString = treeUri.toString(),
                            name = name,
                            mimeType = mime,
                            extension = ext,
                            sizeBytes = size,
                            lastModifiedMillis = modified,
                            isDirectory = isDir,
                            flags = flags
                        )
                    )
                }
            }
            Result.success(results)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun sortEntries(entries: List<FileEntryItem>, sortMode: FileSortMode): List<FileEntryItem> {
        val comparator = when (sortMode) {
            FileSortMode.NAME_ASC -> compareBy<FileEntryItem> { !it.isDirectory }.thenBy { it.name.lowercase() }
            FileSortMode.NAME_DESC -> compareBy<FileEntryItem> { !it.isDirectory }.thenByDescending { it.name.lowercase() }
            FileSortMode.SIZE_DESC -> compareBy<FileEntryItem> { !it.isDirectory }.thenByDescending { it.sizeBytes }.thenBy { it.name.lowercase() }
            FileSortMode.DATE_DESC -> compareBy<FileEntryItem> { !it.isDirectory }.thenByDescending { it.lastModifiedMillis }.thenBy { it.name.lowercase() }
            FileSortMode.TYPE -> compareBy<FileEntryItem> { !it.isDirectory }.thenBy { it.extension.lowercase() }.thenBy { it.name.lowercase() }
        }
        return entries.sortedWith(comparator)
    }

    suspend fun createFolder(
        context: Context,
        treeUri: Uri,
        parentDocumentId: String,
        folderName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val clean = folderName.trim()
            require(clean.isNotEmpty() && !clean.contains('/') && !clean.contains('\\')) { "Enter a valid folder name." }
            val parentUri = DocumentsContract.buildDocumentUriUsingTree(treeUri, parentDocumentId)
            val created = DocumentsContract.createDocument(
                context.contentResolver,
                parentUri,
                DocumentsContract.Document.MIME_TYPE_DIR,
                clean
            ) ?: return@withContext Result.failure(IllegalStateException("Provider did not allow creating a folder here."))
            Result.success(created)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameEntry(
        context: Context,
        entry: FileEntryItem,
        newName: String
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            val clean = newName.trim()
            require(clean.isNotEmpty() && !clean.contains('/') && !clean.contains('\\')) { "Enter a valid file name." }
            val renamed = DocumentsContract.renameDocument(
                context.contentResolver,
                Uri.parse(entry.uriString),
                clean
            ) ?: return@withContext Result.failure(IllegalStateException("Rename was rejected by the storage provider."))
            Result.success(renamed)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(
        context: Context,
        entry: FileEntryItem
    ): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val deleted = DocumentsContract.deleteDocument(context.contentResolver, Uri.parse(entry.uriString))
            if (deleted) Result.success(true)
            else Result.failure(IllegalStateException("Could not delete ${entry.name}."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyOrMoveFile(
        context: Context,
        entry: FileEntryItem,
        targetTreeUri: Uri,
        targetParentDocId: String,
        move: Boolean
    ): Result<Uri> = withContext(Dispatchers.IO) {
        try {
            if (entry.isDirectory) {
                return@withContext Result.failure(IllegalArgumentException("Folder copy/move is not supported across providers yet; select individual files."))
            }
            val resolver = context.contentResolver
            val targetParentUri = DocumentsContract.buildDocumentUriUsingTree(targetTreeUri, targetParentDocId)
            val createdUri = DocumentsContract.createDocument(
                resolver,
                targetParentUri,
                entry.mimeType.ifBlank { "application/octet-stream" },
                entry.name
            ) ?: return@withContext Result.failure(IllegalStateException("Destination folder does not allow creating files."))

            val sourceUri = Uri.parse(entry.uriString)
            resolver.openInputStream(sourceUri)?.use { input ->
                resolver.openOutputStream(createdUri)?.use { output ->
                    input.copyTo(output, bufferSize = 16 * 1024)
                } ?: return@withContext Result.failure(IllegalStateException("Cannot write to destination file."))
            } ?: return@withContext Result.failure(IllegalStateException("Cannot read source file."))

            if (move) {
                runCatching { DocumentsContract.deleteDocument(resolver, sourceUri) }
            }
            Result.success(createdUri)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun scanRootsForLargeAndDuplicates(
        context: Context,
        rootTreeUris: List<Uri>,
        largeThresholdBytes: Long,
        maxFiles: Int = 600,
        maxDepth: Int = 4,
        onProgress: (scannedCount: Int, currentName: String) -> Unit
    ): Result<StorageScanResult> = withContext(Dispatchers.IO) {
        try {
            val allFiles = mutableListOf<FileEntryItem>()
            var scannedBytes = 0L

            suspend fun walk(treeUri: Uri, docId: String, depth: Int) {
                if (depth > maxDepth || allFiles.size >= maxFiles) return
                coroutineContext.ensureActive()
                val children = listChildren(context, treeUri, docId).getOrNull().orEmpty()
                for (child in children) {
                    if (allFiles.size >= maxFiles) return
                    coroutineContext.ensureActive()
                    if (child.isDirectory) {
                        walk(treeUri, child.documentId, depth + 1)
                    } else {
                        allFiles.add(child)
                        scannedBytes += child.sizeBytes
                        if (allFiles.size % 5 == 0) {
                            onProgress(allFiles.size, child.name)
                        }
                    }
                }
            }

            for (treeUri in rootTreeUris) {
                val rootId = runCatching { getRootDocumentId(treeUri) }.getOrNull() ?: continue
                walk(treeUri, rootId, 0)
            }

            val largeFiles = allFiles
                .filter { it.sizeBytes >= largeThresholdBytes }
                .sortedByDescending { it.sizeBytes }

            // Pre-group by exact file size (>0 bytes) before hashing to avoid unnecessary I/O
            val sizeBuckets = allFiles
                .filter { it.sizeBytes > 0L && it.sizeBytes <= 64L * 1024L * 1024L }
                .groupBy { it.sizeBytes }
                .filterValues { it.size > 1 }

            val hashBuckets = mutableMapOf<String, MutableList<FileEntryItem>>()
            var hashedCount = 0
            for ((_, candidates) in sizeBuckets) {
                for (file in candidates) {
                    coroutineContext.ensureActive()
                    onProgress(++hashedCount, "Hashing ${file.name}")
                    val digest = computeSha256(context, Uri.parse(file.uriString)) ?: continue
                    hashBuckets.getOrPut(digest) { mutableListOf() }.add(file)
                }
            }

            val duplicateGroups = hashBuckets
                .filterValues { it.size > 1 }
                .map { (hash, list) ->
                    DuplicateGroup(
                        sha256Hex = hash,
                        sizeBytes = list.first().sizeBytes,
                        files = list.sortedBy { it.name.lowercase() }
                    )
                }
                .sortedByDescending { it.sizeBytes * it.files.size }

            Result.success(
                StorageScanResult(
                    scannedFileCount = allFiles.size,
                    scannedBytes = scannedBytes,
                    largeFiles = largeFiles,
                    duplicateGroups = duplicateGroups
                )
            )
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    private fun computeSha256(context: Context, uri: Uri): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(16 * 1024)
        context.contentResolver.openInputStream(uri)?.use { raw ->
            BufferedInputStream(raw).use { input ->
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    md.update(buf, 0, r)
                }
            }
        } ?: return null
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) {
        null
    }
}

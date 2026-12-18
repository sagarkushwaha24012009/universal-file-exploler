package com.example.engine

import android.Manifest
import android.content.Context
import android.content.Intent
import android.content.pm.PackageManager
import android.net.Uri
import android.os.Build
import android.os.Environment
import android.provider.MediaStore
import android.provider.Settings
import android.webkit.MimeTypeMap
import androidx.compose.runtime.Immutable
import androidx.core.content.ContextCompat
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ensureActive
import kotlinx.coroutines.withContext
import java.io.BufferedInputStream
import java.io.File
import java.security.MessageDigest
import kotlin.coroutines.coroutineContext

const val LOCAL_TREE_MARKER = "local://device"

val FileEntryItem.isLocalFile: Boolean
    get() = treeUriString == LOCAL_TREE_MARKER

@Immutable
data class DeviceQuickFolder(
    val id: String,
    val label: String,
    val path: String,
    val subtitle: String
)

object DeviceFileEngine {

    private val RESTRICTED_SUBPATHS = setOf("Android/data", "Android/obb")

    fun hasAllFilesAccess(context: Context): Boolean {
        return if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            Environment.isExternalStorageManager()
        } else {
            ContextCompat.checkSelfPermission(
                context,
                Manifest.permission.READ_EXTERNAL_STORAGE
            ) == PackageManager.PERMISSION_GRANTED
        }
    }

    fun buildAllFilesAccessIntent(context: Context): Intent {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
            val appIntent = Intent(Settings.ACTION_MANAGE_APP_ALL_FILES_ACCESS_PERMISSION).apply {
                data = Uri.parse("package:${context.packageName}")
            }
            if (appIntent.resolveActivity(context.packageManager) != null) {
                return appIntent
            }
            return Intent(Settings.ACTION_MANAGE_ALL_FILES_ACCESS_PERMISSION)
        }
        return Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS).apply {
            data = Uri.parse("package:${context.packageName}")
        }
    }

    fun getPrimaryStorageRoot(): File = Environment.getExternalStorageDirectory()

    fun getQuickFolders(): List<DeviceQuickFolder> {
        val root = getPrimaryStorageRoot()
        val candidates = listOf(
            DeviceQuickFolder("root", "Internal Storage", root.absolutePath, "Browse all folders"),
            DeviceQuickFolder("downloads", "Downloads", File(root, Environment.DIRECTORY_DOWNLOADS).absolutePath, "Downloads"),
            DeviceQuickFolder("dcim", "DCIM / Camera", File(root, Environment.DIRECTORY_DCIM).absolutePath, "Camera & photos"),
            DeviceQuickFolder("pictures", "Pictures", File(root, Environment.DIRECTORY_PICTURES).absolutePath, "Images & screenshots"),
            DeviceQuickFolder("documents", "Documents", File(root, Environment.DIRECTORY_DOCUMENTS).absolutePath, "PDFs & docs"),
            DeviceQuickFolder("music", "Music", File(root, Environment.DIRECTORY_MUSIC).absolutePath, "Audio tracks"),
            DeviceQuickFolder("movies", "Movies", File(root, Environment.DIRECTORY_MOVIES).absolutePath, "Videos"),
            DeviceQuickFolder("android_media", "App Media", File(root, "Android/media").absolutePath, "Shared media")
        )
        return candidates.filterIndexed { index, folder ->
            index == 0 || File(folder.path).let { it.exists() && it.isDirectory }
        }
    }

    suspend fun listDirectory(
        dirPath: String,
        showHidden: Boolean = false
    ): Result<List<FileEntryItem>> = withContext(Dispatchers.IO) {
        try {
            val dir = File(dirPath)
            if (!dir.exists() || !dir.isDirectory) {
                return@withContext Result.failure(IllegalArgumentException("Folder does not exist or cannot be opened."))
            }
            val children = dir.listFiles()
                ?: return@withContext Result.failure(IllegalStateException("Restricted folder or missing permission."))

            val items = children.mapNotNull { file ->
                coroutineContext.ensureActive()
                if (!showHidden && file.name.startsWith(".")) return@mapNotNull null
                fileToEntry(file)
            }
            Result.success(items)
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun queryAllDeviceFiles(
        context: Context,
        category: SmartCategory = SmartCategory.ALL,
        searchQuery: String = "",
        showHidden: Boolean = false,
        maxResults: Int = 500
    ): Result<List<FileEntryItem>> = withContext(Dispatchers.IO) {
        try {
            val trimmed = searchQuery.trim().lowercase()
            val resultsByPath = LinkedHashMap<String, FileEntryItem>()

            // 1. Fast MediaStore.Files query across shared storage
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.Q) {
                val collection = MediaStore.Files.getContentUri(MediaStore.VOLUME_EXTERNAL)
                val projection = arrayOf(
                    MediaStore.Files.FileColumns.DATA,
                    MediaStore.Files.FileColumns.DISPLAY_NAME,
                    MediaStore.Files.FileColumns.MIME_TYPE,
                    MediaStore.Files.FileColumns.SIZE,
                    MediaStore.Files.FileColumns.DATE_MODIFIED
                )
                val sortOrder = "${MediaStore.Files.FileColumns.DATE_MODIFIED} DESC"
                runCatching {
                    context.contentResolver.query(collection, projection, null, null, sortOrder)?.use { cursor ->
                        val dataIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATA)
                        val nameIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DISPLAY_NAME)
                        val mimeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.MIME_TYPE)
                        val sizeIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.SIZE)
                        val modIdx = cursor.getColumnIndex(MediaStore.Files.FileColumns.DATE_MODIFIED)

                        while (cursor.moveToNext() && resultsByPath.size < maxResults) {
                            coroutineContext.ensureActive()
                            val path = if (dataIdx >= 0 && !cursor.isNull(dataIdx)) cursor.getString(dataIdx) else continue
                            if (path.isBlank() || isRestrictedPath(path)) continue
                            val file = File(path)
                            if (!file.exists() || !file.isFile) continue
                            if (!showHidden && file.name.startsWith(".")) continue
                            val name = (if (nameIdx >= 0 && !cursor.isNull(nameIdx)) cursor.getString(nameIdx) else null) ?: file.name
                            if (trimmed.isNotEmpty() && !name.lowercase().contains(trimmed) && !path.lowercase().contains(trimmed)) {
                                continue
                            }
                            val rawMime = if (mimeIdx >= 0 && !cursor.isNull(mimeIdx)) cursor.getString(mimeIdx) else ""
                            val ext = name.substringAfterLast('.', "").lowercase()
                            val mime = rawMime.ifBlank { guessMime(ext) }
                            val size = if (sizeIdx >= 0 && !cursor.isNull(sizeIdx)) cursor.getLong(sizeIdx) else file.length()
                            val modified = if (modIdx >= 0 && !cursor.isNull(modIdx)) cursor.getLong(modIdx) * 1000L else file.lastModified()
                            val entry = FileEntryItem(
                                uriString = Uri.fromFile(file).toString(),
                                documentId = file.absolutePath,
                                treeUriString = LOCAL_TREE_MARKER,
                                name = name,
                                mimeType = mime,
                                extension = ext,
                                sizeBytes = size,
                                lastModifiedMillis = modified,
                                isDirectory = false,
                                flags = 0
                            )
                            if (category.matches(entry)) {
                                resultsByPath[file.absolutePath] = entry
                            }
                        }
                    }
                }
            }

            // 2. Supplement via bounded direct walk for unindexed files (e.g., .kt, .py, .apk, .zip, folders)
            val needsWalk = resultsByPath.size < maxResults && (
                category in setOf(SmartCategory.FOLDERS, SmartCategory.CODE, SmartCategory.ARCHIVES, SmartCategory.APKS, SmartCategory.DOCS) ||
                    trimmed.isNotEmpty() ||
                    resultsByPath.isEmpty()
                )
            if (needsWalk) {
                val root = getPrimaryStorageRoot()
                suspend fun walk(dir: File, depth: Int) {
                    if (depth > 6 || resultsByPath.size >= maxResults) return
                    if (isRestrictedPath(dir.absolutePath)) return
                    coroutineContext.ensureActive()
                    val children = dir.listFiles() ?: return
                    for (child in children) {
                        if (resultsByPath.size >= maxResults) return
                        coroutineContext.ensureActive()
                        if (!showHidden && child.name.startsWith(".")) continue
                        if (child.isDirectory) {
                            if (category == SmartCategory.FOLDERS && (trimmed.isEmpty() || child.name.lowercase().contains(trimmed))) {
                                resultsByPath.putIfAbsent(child.absolutePath, fileToEntry(child))
                            }
                            walk(child, depth + 1)
                        } else if (!resultsByPath.containsKey(child.absolutePath)) {
                            if (trimmed.isNotEmpty() && !child.name.lowercase().contains(trimmed) && !child.absolutePath.lowercase().contains(trimmed)) {
                                continue
                            }
                            val entry = fileToEntry(child)
                            if (category.matches(entry)) {
                                resultsByPath[child.absolutePath] = entry
                            }
                        }
                    }
                }
                walk(root, 0)
            }

            Result.success(resultsByPath.values.toList())
        } catch (e: kotlinx.coroutines.CancellationException) {
            throw e
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun createFolder(parentPath: String, folderName: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val clean = folderName.trim()
            require(clean.isNotEmpty() && !clean.contains('/') && !clean.contains('\\')) { "Enter a valid folder name." }
            val target = File(parentPath, clean)
            if (target.exists()) return@withContext Result.failure(IllegalStateException("A folder or file named '$clean' already exists."))
            if (target.mkdirs()) Result.success(target)
            else Result.failure(IllegalStateException("Could not create folder '$clean'."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun renameEntry(entry: FileEntryItem, newName: String): Result<File> = withContext(Dispatchers.IO) {
        try {
            val clean = newName.trim()
            require(clean.isNotEmpty() && !clean.contains('/') && !clean.contains('\\')) { "Enter a valid name." }
            val src = File(entry.documentId)
            val parent = src.parentFile ?: return@withContext Result.failure(IllegalStateException("Cannot determine parent folder."))
            val dest = File(parent, clean)
            if (dest.exists()) return@withContext Result.failure(IllegalStateException("'$clean' already exists in this folder."))
            if (src.renameTo(dest)) Result.success(dest)
            else Result.failure(IllegalStateException("Rename failed for '${entry.name}'."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun deleteEntry(entry: FileEntryItem): Result<Boolean> = withContext(Dispatchers.IO) {
        try {
            val target = File(entry.documentId)
            if (!target.exists()) return@withContext Result.success(true)
            val ok = if (target.isDirectory) target.deleteRecursively() else target.delete()
            if (ok) Result.success(true)
            else Result.failure(IllegalStateException("Could not delete '${entry.name}'."))
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun copyOrMoveFile(
        entry: FileEntryItem,
        destDirPath: String,
        move: Boolean
    ): Result<File> = withContext(Dispatchers.IO) {
        try {
            val src = File(entry.documentId)
            val destDir = File(destDirPath)
            if (!destDir.exists() || !destDir.isDirectory) {
                return@withContext Result.failure(IllegalArgumentException("Destination folder does not exist."))
            }
            var dest = File(destDir, src.name)
            if (dest.exists() && dest.canonicalPath != src.canonicalPath) {
                val base = src.nameWithoutExtension
                val ext = if (src.extension.isNotEmpty()) ".${src.extension}" else ""
                dest = File(destDir, "${base}_copy_${System.currentTimeMillis() % 10000}$ext")
            }
            if (dest.canonicalPath == src.canonicalPath) {
                return@withContext Result.success(dest)
            }
            if (move && src.renameTo(dest)) {
                return@withContext Result.success(dest)
            }
            if (src.isDirectory) {
                src.copyRecursively(dest, overwrite = false)
                if (move) src.deleteRecursively()
            } else {
                src.inputStream().use { input ->
                    dest.outputStream().use { output ->
                        input.copyTo(output, bufferSize = 32 * 1024)
                    }
                }
                if (move) src.delete()
            }
            Result.success(dest)
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun scanDeviceForLargeAndDuplicates(
        largeThresholdBytes: Long,
        maxFiles: Int = 2000,
        maxDepth: Int = 7,
        onProgress: (scannedCount: Int, currentName: String) -> Unit
    ): Result<StorageScanResult> = withContext(Dispatchers.IO) {
        try {
            val allFiles = mutableListOf<FileEntryItem>()
            var scannedBytes = 0L

            suspend fun walk(dir: File, depth: Int) {
                if (depth > maxDepth || allFiles.size >= maxFiles) return
                if (isRestrictedPath(dir.absolutePath)) return
                coroutineContext.ensureActive()
                val children = dir.listFiles() ?: return
                for (child in children) {
                    if (allFiles.size >= maxFiles) return
                    coroutineContext.ensureActive()
                    if (child.isDirectory) {
                        walk(child, depth + 1)
                    } else {
                        val entry = fileToEntry(child)
                        allFiles.add(entry)
                        scannedBytes += entry.sizeBytes
                        if (allFiles.size % 12 == 0) {
                            onProgress(allFiles.size, child.name)
                        }
                    }
                }
            }

            walk(getPrimaryStorageRoot(), 0)

            val largeFiles = allFiles
                .filter { it.sizeBytes >= largeThresholdBytes }
                .sortedByDescending { it.sizeBytes }

            val sizeBuckets = allFiles
                .filter { it.sizeBytes > 0L && it.sizeBytes <= 64L * 1024L * 1024L }
                .groupBy { it.sizeBytes }
                .filterValues { it.size > 1 }

            val hashBuckets = mutableMapOf<String, MutableList<FileEntryItem>>()
            var hashedCount = 0
            for ((_, candidates) in sizeBuckets) {
                for (entry in candidates) {
                    coroutineContext.ensureActive()
                    onProgress(++hashedCount, "Hashing ${entry.name}")
                    val digest = computeSha256(File(entry.documentId)) ?: continue
                    hashBuckets.getOrPut(digest) { mutableListOf() }.add(entry)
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

    fun fileToEntry(file: File): FileEntryItem {
        val isDir = file.isDirectory
        val ext = if (isDir) "" else file.extension.lowercase()
        val mime = if (isDir) "vnd.android.document/directory" else guessMime(ext)
        return FileEntryItem(
            uriString = Uri.fromFile(file).toString(),
            documentId = file.absolutePath,
            treeUriString = LOCAL_TREE_MARKER,
            name = file.name,
            mimeType = mime,
            extension = ext,
            sizeBytes = if (isDir) 0L else file.length(),
            lastModifiedMillis = file.lastModified(),
            isDirectory = isDir,
            flags = 0
        )
    }

    private fun isRestrictedPath(path: String): Boolean {
        val normalized = path.replace('\\', '/')
        return RESTRICTED_SUBPATHS.any { sub ->
            normalized.contains("/$sub")
        }
    }

    private fun guessMime(ext: String): String {
        if (ext.isBlank()) return "application/octet-stream"
        val fromMap = MimeTypeMap.getSingleton().getMimeTypeFromExtension(ext)
        if (!fromMap.isNullOrBlank()) return fromMap
        return when (ext) {
            "md" -> "text/markdown"
            "kt" -> "text/x-kotlin"
            "py" -> "text/x-python"
            "json" -> "application/json"
            "apk" -> "application/vnd.android.package-archive"
            "mkv" -> "video/x-matroska"
            else -> "application/octet-stream"
        }
    }

    private fun computeSha256(file: File): String? = try {
        val md = MessageDigest.getInstance("SHA-256")
        val buf = ByteArray(32 * 1024)
        file.inputStream().use { raw ->
            BufferedInputStream(raw).use { input ->
                while (true) {
                    val r = input.read(buf)
                    if (r <= 0) break
                    md.update(buf, 0, r)
                }
            }
        }
        md.digest().joinToString("") { "%02x".format(it) }
    } catch (_: Exception) {
        null
    }
}

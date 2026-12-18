package com.example.engine

import android.content.Context
import android.content.pm.PackageManager
import android.graphics.Typeface
import android.net.Uri
import android.os.Build
import android.util.Xml
import androidx.compose.runtime.Immutable
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.xmlpull.v1.XmlPullParser
import java.io.BufferedInputStream
import java.io.ByteArrayInputStream
import java.io.ByteArrayOutputStream
import java.io.File
import java.io.FileOutputStream
import java.util.zip.ZipInputStream

@Immutable
data class XlsxSheet(
    val name: String,
    val rows: List<List<String>>
)

@Immutable
data class ApkInfo(
    val appLabel: String,
    val packageName: String,
    val versionName: String,
    val versionCode: Long,
    val minSdk: Int,
    val targetSdk: Int,
    val permissions: List<String>
)

object RichPreviewEngine {

    private const val MAX_ENTRY_BYTES = 4 * 1024 * 1024 // 4MB cap per OOXML XML part
    private const val MAX_DOCX_PARAGRAPHS = 2_000
    private const val MAX_XLSX_SHEETS = 12
    private const val MAX_XLSX_ROWS = 200
    private const val MAX_XLSX_COLS = 20

    suspend fun parseDocxParagraphs(context: Context, uri: Uri): Result<List<String>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var documentXml: ByteArray? = null
                context.contentResolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(BufferedInputStream(raw)).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            if (entry.name.equals("word/document.xml", ignoreCase = true)) {
                                documentXml = readBounded(zis, MAX_ENTRY_BYTES)
                                zis.closeEntry()
                                break
                            }
                            zis.closeEntry()
                        }
                    }
                } ?: error("Unable to open DOCX stream.")

                val xmlBytes = documentXml ?: error("word/document.xml not found in this DOCX file.")
                val paragraphs = mutableListOf<String>()
                val current = StringBuilder()
                var inText = false

                val parser = Xml.newPullParser()
                parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
                parser.setInput(ByteArrayInputStream(xmlBytes), "UTF-8")
                var event = parser.eventType
                while (event != XmlPullParser.END_DOCUMENT && paragraphs.size < MAX_DOCX_PARAGRAPHS) {
                    when (event) {
                        XmlPullParser.START_TAG -> {
                            val name = parser.name
                            when {
                                name == "w:p" || name == "p" -> current.setLength(0)
                                name == "w:t" || name == "t" -> inText = true
                                name == "w:tab" || name == "tab" -> current.append('\t')
                                name == "w:br" || name == "br" -> current.append('\n')
                            }
                        }
                        XmlPullParser.TEXT -> {
                            if (inText) current.append(parser.text.orEmpty())
                        }
                        XmlPullParser.END_TAG -> {
                            val name = parser.name
                            when {
                                name == "w:t" || name == "t" -> inText = false
                                name == "w:p" || name == "p" -> {
                                    val line = current.toString().trimEnd()
                                    if (line.isNotBlank()) paragraphs.add(line)
                                    current.setLength(0)
                                }
                            }
                        }
                    }
                    event = parser.next()
                }
                paragraphs
            }
        }

    suspend fun parseXlsxSheets(context: Context, uri: Uri): Result<List<XlsxSheet>> =
        withContext(Dispatchers.IO) {
            runCatching {
                var sharedStringsXml: ByteArray? = null
                var workbookXml: ByteArray? = null
                val sheetParts = mutableMapOf<String, ByteArray>()

                context.contentResolver.openInputStream(uri)?.use { raw ->
                    ZipInputStream(BufferedInputStream(raw)).use { zis ->
                        while (true) {
                            val entry = zis.nextEntry ?: break
                            val entryName = entry.name.lowercase()
                            when {
                                entryName == "xl/sharedstrings.xml" -> {
                                    sharedStringsXml = readBounded(zis, MAX_ENTRY_BYTES)
                                }
                                entryName == "xl/workbook.xml" -> {
                                    workbookXml = readBounded(zis, MAX_ENTRY_BYTES)
                                }
                                entryName.startsWith("xl/worksheets/sheet") && entryName.endsWith(".xml") && sheetParts.size < MAX_XLSX_SHEETS -> {
                                    sheetParts[entryName] = readBounded(zis, MAX_ENTRY_BYTES)
                                }
                            }
                            zis.closeEntry()
                        }
                    }
                } ?: error("Unable to open XLSX stream.")

                if (sheetParts.isEmpty()) {
                    error("No worksheet XML entries found in this XLSX file.")
                }

                val sharedStrings = sharedStringsXml?.let { parseSharedStrings(it) }.orEmpty()
                val sheetNames = workbookXml?.let { parseWorkbookSheetNames(it) }.orEmpty()

                val sortedKeys = sheetParts.keys.sortedBy { key ->
                    key.substringAfter("sheet").substringBefore(".xml").toIntOrNull() ?: Int.MAX_VALUE
                }

                sortedKeys.mapIndexed { idx, key ->
                    val label = sheetNames.getOrNull(idx) ?: "Sheet ${idx + 1}"
                    val rows = parseWorksheetRows(sheetParts[key]!!, sharedStrings)
                    XlsxSheet(name = label, rows = rows)
                }
            }
        }

    private fun parseSharedStrings(bytes: ByteArray): List<String> {
        val result = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        val current = StringBuilder()
        var inSi = false
        var inT = false
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "si" -> {
                        inSi = true
                        current.setLength(0)
                    }
                    "t" -> if (inSi) inT = true
                }
                XmlPullParser.TEXT -> if (inSi && inT) current.append(parser.text.orEmpty())
                XmlPullParser.END_TAG -> when (parser.name) {
                    "t" -> inT = false
                    "si" -> {
                        result.add(current.toString())
                        inSi = false
                    }
                }
            }
            event = parser.next()
        }
        return result
    }

    private fun parseWorkbookSheetNames(bytes: ByteArray): List<String> {
        val names = mutableListOf<String>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")
        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT) {
            if (event == XmlPullParser.START_TAG && parser.name == "sheet") {
                val n = parser.getAttributeValue(null, "name")
                if (!n.isNullOrBlank()) names.add(n)
            }
            event = parser.next()
        }
        return names
    }

    private fun parseWorksheetRows(bytes: ByteArray, sharedStrings: List<String>): List<List<String>> {
        val rows = mutableListOf<List<String>>()
        val parser = Xml.newPullParser()
        parser.setFeature(XmlPullParser.FEATURE_PROCESS_NAMESPACES, false)
        parser.setInput(ByteArrayInputStream(bytes), "UTF-8")

        var currentRow = mutableListOf<String>()
        var currentCellType: String? = null
        var currentColIndex = -1
        var inValue = false
        var inInlineText = false
        val valueBuilder = StringBuilder()

        var event = parser.eventType
        while (event != XmlPullParser.END_DOCUMENT && rows.size < MAX_XLSX_ROWS) {
            when (event) {
                XmlPullParser.START_TAG -> when (parser.name) {
                    "row" -> currentRow = mutableListOf()
                    "c" -> {
                        currentCellType = parser.getAttributeValue(null, "t")
                        val cellRef = parser.getAttributeValue(null, "r")
                        currentColIndex = parseColumnIndex(cellRef)
                        valueBuilder.setLength(0)
                    }
                    "v" -> inValue = true
                    "t" -> if (currentCellType == "inlineStr") inInlineText = true
                }
                XmlPullParser.TEXT -> {
                    if (inValue || inInlineText) {
                        valueBuilder.append(parser.text.orEmpty())
                    }
                }
                XmlPullParser.END_TAG -> when (parser.name) {
                    "v" -> inValue = false
                    "t" -> inInlineText = false
                    "c" -> {
                        val rawVal = valueBuilder.toString()
                        val display = when (currentCellType) {
                            "s" -> rawVal.toIntOrNull()?.let { sharedStrings.getOrNull(it) } ?: rawVal
                            "b" -> if (rawVal == "1") "TRUE" else "FALSE"
                            else -> rawVal
                        }
                        val targetCol = if (currentColIndex >= 0) currentColIndex else currentRow.size
                        if (targetCol < MAX_XLSX_COLS) {
                            while (currentRow.size <= targetCol) currentRow.add("")
                            currentRow[targetCol] = display
                        }
                    }
                    "row" -> {
                        if (currentRow.any { it.isNotBlank() }) {
                            rows.add(currentRow.toList())
                        }
                    }
                }
            }
            event = parser.next()
        }

        val maxCols = rows.maxOfOrNull { it.size }?.coerceAtMost(MAX_XLSX_COLS) ?: 0
        return rows.map { row ->
            if (row.size >= maxCols) row.take(maxCols)
            else row + List(maxCols - row.size) { "" }
        }
    }

    private fun parseColumnIndex(cellRef: String?): Int {
        if (cellRef.isNullOrBlank()) return -1
        var col = 0
        var seenLetter = false
        for (ch in cellRef) {
            if (ch in 'A'..'Z') {
                col = col * 26 + (ch - 'A' + 1)
                seenLetter = true
            } else if (ch in 'a'..'z') {
                col = col * 26 + (ch - 'a' + 1)
                seenLetter = true
            } else break
        }
        return if (seenLetter) col - 1 else -1
    }

    @Suppress("DEPRECATION")
    suspend fun parseApkInfo(context: Context, uri: Uri): Result<ApkInfo> =
        withContext(Dispatchers.IO) {
            var tempCopy: File? = null
            try {
                val apkFile = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    File(uri.path!!)
                } else {
                    val tmp = File(context.cacheDir, "inspect_${System.currentTimeMillis()}.apk")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(tmp).use { output -> input.copyTo(output) }
                    } ?: error("Unable to read APK stream.")
                    tempCopy = tmp
                    tmp
                }
                if (!apkFile.exists()) error("APK file not accessible.")

                val pm = context.packageManager
                val pkgInfo = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
                    pm.getPackageArchiveInfo(
                        apkFile.absolutePath,
                        PackageManager.PackageInfoFlags.of(PackageManager.GET_PERMISSIONS.toLong())
                    )
                } else {
                    pm.getPackageArchiveInfo(apkFile.absolutePath, PackageManager.GET_PERMISSIONS)
                } ?: error("Could not parse Android package metadata.")

                pkgInfo.applicationInfo?.apply {
                    sourceDir = apkFile.absolutePath
                    publicSourceDir = apkFile.absolutePath
                }

                val label = runCatching { pkgInfo.applicationInfo?.loadLabel(pm)?.toString() }.getOrNull()
                    ?.takeIf { it.isNotBlank() }
                    ?: apkFile.nameWithoutExtension

                val versionCode = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.P) {
                    pkgInfo.longVersionCode
                } else {
                    pkgInfo.versionCode.toLong()
                }
                val minSdk = if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.N) {
                    pkgInfo.applicationInfo?.minSdkVersion ?: 0
                } else 0
                val targetSdk = pkgInfo.applicationInfo?.targetSdkVersion ?: 0
                val permissions = pkgInfo.requestedPermissions?.toList().orEmpty()

                Result.success(
                    ApkInfo(
                        appLabel = label,
                        packageName = pkgInfo.packageName.orEmpty(),
                        versionName = pkgInfo.versionName ?: "Unknown",
                        versionCode = versionCode,
                        minSdk = minSdk,
                        targetSdk = targetSdk,
                        permissions = permissions
                    )
                )
            } catch (e: Exception) {
                Result.failure(e)
            } finally {
                tempCopy?.delete()
            }
        }

    suspend fun loadFontTypeface(context: Context, uri: Uri): Result<Typeface> =
        withContext(Dispatchers.IO) {
            runCatching {
                val fontFile = if (uri.scheme == "file" && !uri.path.isNullOrBlank()) {
                    File(uri.path!!)
                } else {
                    val dir = File(context.cacheDir, "font_preview").apply { mkdirs() }
                    dir.listFiles()?.forEach { it.delete() }
                    val ext = uri.lastPathSegment?.substringAfterLast('.', "ttf")?.take(6) ?: "ttf"
                    val target = File(dir, "sample_${System.currentTimeMillis()}.$ext")
                    context.contentResolver.openInputStream(uri)?.use { input ->
                        FileOutputStream(target).use { output -> input.copyTo(output) }
                    } ?: error("Unable to open font stream.")
                    target
                }
                Typeface.createFromFile(fontFile)
            }
        }

    private fun readBounded(input: ZipInputStream, maxBytes: Int): ByteArray {
        val out = ByteArrayOutputStream()
        val buf = ByteArray(8192)
        var total = 0
        while (total < maxBytes) {
            val read = input.read(buf, 0, minOf(buf.size, maxBytes - total))
            if (read <= 0) break
            out.write(buf, 0, read)
            total += read
        }
        return out.toByteArray()
    }
}

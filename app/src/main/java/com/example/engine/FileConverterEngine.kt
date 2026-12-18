package com.example.engine

import android.content.Context
import android.graphics.Bitmap
import android.graphics.Canvas
import android.graphics.Color
import android.graphics.Paint
import android.graphics.pdf.PdfDocument
import android.graphics.pdf.PdfRenderer
import android.net.Uri
import android.os.Build
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext
import org.json.JSONArray
import org.json.JSONObject
import java.io.OutputStream

object FileConverterEngine {

    suspend fun convertImageToImage(
        context: Context,
        sourceUri: Uri,
        destUri: Uri,
        targetFormat: String,
        quality: Int,
        maxDimensionPx: Int
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = FileIntelligenceEngine.loadSampledBitmap(
                context,
                sourceUri,
                maxDim = if (maxDimensionPx > 0) maxDimensionPx else 2048
            ) ?: return@withContext Result.failure(IllegalStateException("Unable to decode source image."))

            val resized = if (maxDimensionPx > 0 && (bitmap.width > maxDimensionPx || bitmap.height > maxDimensionPx)) {
                val scale = maxDimensionPx.toFloat() / maxOf(bitmap.width, bitmap.height).toFloat()
                Bitmap.createScaledBitmap(
                    bitmap,
                    (bitmap.width * scale).toInt().coerceAtLeast(1),
                    (bitmap.height * scale).toInt().coerceAtLeast(1),
                    true
                )
            } else {
                bitmap
            }

            val compressFormat = when (targetFormat.lowercase()) {
                "png" -> Bitmap.CompressFormat.PNG
                "webp" -> if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.R) {
                    Bitmap.CompressFormat.WEBP_LOSSY
                } else {
                    @Suppress("DEPRECATION")
                    Bitmap.CompressFormat.WEBP
                }
                else -> Bitmap.CompressFormat.JPEG
            }

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                val ok = resized.compress(compressFormat, quality.coerceIn(1, 100), out)
                if (!ok) return@withContext Result.failure(IllegalStateException("Image encoding failed."))
            } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination URI."))

            Result.success("Exported ${resized.width}x${resized.height} ${targetFormat.uppercase()} (metadata stripped).")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertImageToPdf(
        context: Context,
        sourceUri: Uri,
        destUri: Uri
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val bitmap = FileIntelligenceEngine.loadSampledBitmap(context, sourceUri, maxDim = 2048)
                ?: return@withContext Result.failure(IllegalStateException("Unable to decode image for PDF export."))
            val doc = PdfDocument()
            val pageInfo = PdfDocument.PageInfo.Builder(bitmap.width, bitmap.height, 1).create()
            val page = doc.startPage(pageInfo)
            page.canvas.drawColor(Color.WHITE)
            page.canvas.drawBitmap(bitmap, 0f, 0f, null)
            doc.finishPage(page)

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                doc.writeTo(out)
            } ?: run {
                doc.close()
                return@withContext Result.failure(IllegalStateException("Cannot open destination PDF URI."))
            }
            doc.close()
            Result.success("Converted image (${bitmap.width}x${bitmap.height}) to 1-page PDF.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertPdfPageToPng(
        context: Context,
        sourceUri: Uri,
        destUri: Uri,
        pageIndex: Int = 0
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val pfd = context.contentResolver.openFileDescriptor(sourceUri, "r")
                ?: return@withContext Result.failure(IllegalStateException("Cannot open PDF file descriptor."))
            pfd.use {
                PdfRenderer(it).use { renderer ->
                    if (renderer.pageCount == 0) {
                        return@withContext Result.failure(IllegalStateException("PDF has zero pages."))
                    }
                    val safeIndex = pageIndex.coerceIn(0, renderer.pageCount - 1)
                    renderer.openPage(safeIndex).use { page ->
                        val scale = 2
                        val bmp = Bitmap.createBitmap(
                            (page.width * scale).coerceAtMost(2400),
                            (page.height * scale).coerceAtMost(3200),
                            Bitmap.Config.ARGB_8888
                        )
                        val canvas = Canvas(bmp)
                        canvas.drawColor(Color.WHITE)
                        page.render(bmp, null, null, PdfRenderer.Page.RENDER_MODE_FOR_DISPLAY)
                        context.contentResolver.openOutputStream(destUri)?.use { out ->
                            bmp.compress(Bitmap.CompressFormat.PNG, 100, out)
                        } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination PNG URI."))
                        Result.success("Rendered PDF page ${safeIndex + 1} of ${renderer.pageCount} to PNG.")
                    }
                }
            }
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    suspend fun convertTextToPdf(
        context: Context,
        text: String,
        destUri: Uri,
        title: String
    ): Result<String> = withContext(Dispatchers.IO) {
        try {
            val pageWidth = 595
            val pageHeight = 842
            val margin = 42f
            val doc = PdfDocument()
            val paint = Paint().apply {
                color = Color.rgb(29, 29, 29)
                textSize = 10.5f
                isAntiAlias = true
            }
            val titlePaint = Paint().apply {
                color = Color.rgb(29, 29, 29)
                textSize = 15f
                isFakeBoldText = true
                isAntiAlias = true
            }

            val wrappedLines = mutableListOf<String>()
            val maxChars = 76
            for (paragraph in text.lines()) {
                if (paragraph.length <= maxChars) {
                    wrappedLines.add(paragraph)
                } else {
                    var idx = 0
                    while (idx < paragraph.length) {
                        val end = minOf(idx + maxChars, paragraph.length)
                        wrappedLines.add(paragraph.substring(idx, end))
                        idx = end
                    }
                }
            }

            var pageNum = 1
            var lineIdx = 0
            while (lineIdx < wrappedLines.size || pageNum == 1) {
                val pageInfo = PdfDocument.PageInfo.Builder(pageWidth, pageHeight, pageNum).create()
                val page = doc.startPage(pageInfo)
                val canvas = page.canvas
                canvas.drawColor(Color.WHITE)
                var y = margin + 12f
                if (pageNum == 1) {
                    canvas.drawText(title.take(60), margin, y, titlePaint)
                    y += 26f
                }
                while (lineIdx < wrappedLines.size && y < pageHeight - margin) {
                    canvas.drawText(wrappedLines[lineIdx], margin, y, paint)
                    y += 14.5f
                    lineIdx++
                }
                doc.finishPage(page)
                if (lineIdx >= wrappedLines.size) break
                pageNum++
                if (pageNum > 30) break // safety cap
            }

            context.contentResolver.openOutputStream(destUri)?.use { out ->
                doc.writeTo(out)
            } ?: run {
                doc.close()
                return@withContext Result.failure(IllegalStateException("Cannot write destination PDF."))
            }
            doc.close()
            Result.success("Exported text to $pageNum-page PDF.")
        } catch (e: Exception) {
            Result.failure(e)
        }
    }

    fun jsonToCsv(jsonText: String): Result<String> = try {
        val trimmed = jsonText.trim()
        val array = if (trimmed.startsWith("[")) {
            JSONArray(trimmed)
        } else {
            JSONArray().put(JSONObject(trimmed))
        }
        val headers = linkedSetOf<String>()
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            obj.keys().forEach { headers.add(it) }
        }
        val headerList = headers.toList()
        if (headerList.isEmpty()) {
            return Result.failure(IllegalArgumentException("JSON array contains no object keys to tabulate."))
        }
        val sb = StringBuilder()
        sb.appendLine(headerList.joinToString(",") { escapeCsv(it) })
        for (i in 0 until array.length()) {
            val obj = array.optJSONObject(i) ?: continue
            sb.appendLine(headerList.joinToString(",") { key ->
                escapeCsv(if (obj.isNull(key)) "" else obj.opt(key)?.toString().orEmpty())
            })
        }
        Result.success(sb.toString().trimEnd())
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun csvToJson(csvText: String): Result<String> = try {
        val lines = csvText.lines().filter { it.isNotBlank() }
        if (lines.isEmpty()) return Result.failure(IllegalArgumentException("CSV input is empty."))
        val headers = parseCsvLine(lines.first())
        val array = JSONArray()
        for (i in 1 until lines.size) {
            val values = parseCsvLine(lines[i])
            val obj = JSONObject()
            headers.forEachIndexed { idx, key ->
                obj.put(key.ifBlank { "col_$idx" }, values.getOrElse(idx) { "" })
            }
            array.put(obj)
        }
        Result.success(array.toString(2))
    } catch (e: Exception) {
        Result.failure(e)
    }

    fun markdownToHtml(md: String, title: String = "Exported Document"): String {
        val escapedTitle = title.replace("<", "&lt;").replace(">", "&gt;")
        val body = buildString {
            for (raw in md.lines()) {
                val line = raw.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;")
                when {
                    line.startsWith("### ") -> appendLine("<h3>${line.drop(4)}</h3>")
                    line.startsWith("## ") -> appendLine("<h2>${line.drop(3)}</h2>")
                    line.startsWith("# ") -> appendLine("<h1>${line.drop(2)}</h1>")
                    line.startsWith("- ") || line.startsWith("* ") -> appendLine("<li>${line.drop(2)}</li>")
                    line.isBlank() -> appendLine("<br/>")
                    else -> appendLine("<p>$line</p>")
                }
            }
        }
        return """<!DOCTYPE html>
<html lang="en">
<head><meta charset="UTF-8"><title>$escapedTitle</title>
<style>body{font-family:sans-serif;max-width:760px;margin:2rem auto;padding:0 1rem;background:#FFF6E9;color:#1D1D1D;line-height:1.5;}</style>
</head>
<body>
$body
</body>
</html>"""
    }

    fun prettyPrintJson(raw: String, indent: Int = 2): Result<String> = try {
        val t = raw.trim()
        val formatted = if (t.startsWith("[")) JSONArray(t).toString(indent) else JSONObject(t).toString(indent)
        Result.success(formatted)
    } catch (e: Exception) {
        Result.failure(e)
    }

    suspend fun writeTextToUri(context: Context, destUri: Uri, content: String): Result<Unit> =
        withContext(Dispatchers.IO) {
            try {
                context.contentResolver.openOutputStream(destUri)?.use { out: OutputStream ->
                    out.write(content.toByteArray(Charsets.UTF_8))
                } ?: return@withContext Result.failure(IllegalStateException("Cannot open destination URI."))
                Result.success(Unit)
            } catch (e: Exception) {
                Result.failure(e)
            }
        }

    private fun escapeCsv(value: String): String =
        if (value.contains(',') || value.contains('"') || value.contains('\n')) {
            "\"${value.replace("\"", "\"\"")}\""
        } else {
            value
        }

    fun parseCsvLine(line: String): List<String> {
        val result = mutableListOf<String>()
        val cur = StringBuilder()
        var inQuotes = false
        var i = 0
        while (i < line.length) {
            val ch = line[i]
            when {
                ch == '"' && inQuotes && i + 1 < line.length && line[i + 1] == '"' -> {
                    cur.append('"')
                    i++
                }
                ch == '"' -> inQuotes = !inQuotes
                ch == ',' && !inQuotes -> {
                    result.add(cur.toString().trim())
                    cur.setLength(0)
                }
                else -> cur.append(ch)
            }
            i++
        }
        result.add(cur.toString().trim())
        return result
    }
}

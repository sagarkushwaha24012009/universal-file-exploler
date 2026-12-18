package com.example.engine

import com.example.data.model.DepartmentInfo
import com.example.data.model.FileCapability
import com.example.data.model.FileCapability.CONVERT
import com.example.data.model.FileCapability.EDIT
import com.example.data.model.FileCapability.EXPORT
import com.example.data.model.FileCapability.IDENTIFY
import com.example.data.model.FileCapability.INSPECT
import com.example.data.model.FileCapability.METADATA
import com.example.data.model.FileCapability.PREVIEW
import com.example.data.model.FileCapability.VIEW_PLAY
import com.example.data.model.FormatEntry
import com.example.data.model.SupportLevel
import com.example.data.model.SupportLevel.FULL
import com.example.data.model.SupportLevel.INSPECT_ONLY
import com.example.data.model.SupportLevel.PARTIAL
import com.example.data.model.SupportLevel.UNSUPPORTED
import com.example.data.model.SupportLevel.VIEW_ONLY
import com.example.data.model.ViewerKind

object FormatRegistry {

    val departments: List<DepartmentInfo> = listOf(
        DepartmentInfo("documents", 1, "Documents & Books", "PDF, TXT, RTF, Markdown, DOCX, ODT, EPUB", listOf("pdf", "txt", "md", "docx", "epub"), "CORAL"),
        DepartmentInfo("spreadsheets", 2, "Spreadsheets & Tables", "CSV, TSV, XLSX, ODS, Parquet metadata", listOf("csv", "tsv", "xlsx", "ods"), "TEAL"),
        DepartmentInfo("presentations", 3, "Presentations & Slides", "PPTX, ODP, Key inspection", listOf("pptx", "odp", "key"), "YELLOW"),
        DepartmentInfo("images", 4, "Raster Images", "PNG, JPG, WebP, GIF, BMP, HEIC, TIFF", listOf("png", "jpg", "webp", "gif", "bmp"), "CORAL"),
        DepartmentInfo("vectors", 5, "Vectors & Graphics", "SVG, XML Vector, AI/EPS/PSD inspection", listOf("svg", "xml", "eps", "psd"), "TEAL"),
        DepartmentInfo("audio", 6, "Audio & Music", "MP3, WAV, FLAC, M4A, OGG, AAC, MIDI", listOf("mp3", "wav", "flac", "m4a", "ogg"), "YELLOW"),
        DepartmentInfo("video", 7, "Video & Motion", "MP4, MKV, WebM, MOV, 3GP, AVI", listOf("mp4", "mkv", "webm", "mov"), "CORAL"),
        DepartmentInfo("archives", 8, "Archives & Packages", "ZIP, GZ, 7Z, RAR, TAR, JAR, APKG", listOf("zip", "gz", "7z", "rar", "tar"), "TEAL"),
        DepartmentInfo("code", 9, "Source Code", "Kotlin, Java, Python, JS, TS, C/C++, Rust, Go", listOf("kt", "java", "py", "js", "ts", "rs"), "INK"),
        DepartmentInfo("data", 10, "Structured Data", "JSON, YAML, TOML, XML, INI, Properties", listOf("json", "yaml", "toml", "xml", "ini"), "TEAL"),
        DepartmentInfo("web", 11, "Web & Markup", "HTML, CSS, JS, WASM, HAR, MHTML", listOf("html", "css", "wasm", "har"), "CORAL"),
        DepartmentInfo("databases", 12, "Databases & Logs", "SQLite, DB, SQL, LOG, NDJSON", listOf("db", "sqlite", "sql", "log"), "YELLOW"),
        DepartmentInfo("android", 13, "Android & Apps", "APK, AAB, DEX, ARSC, Manifest inspection", listOf("apk", "aab", "dex"), "TEAL"),
        DepartmentInfo("executables", 14, "Binaries & Executables", "ELF, PE/EXE, DLL, SO, Mach-O inspection", listOf("elf", "exe", "dll", "so"), "INK"),
        DepartmentInfo("fonts", 15, "Fonts & Typography", "TTF, OTF, WOFF, WOFF2 inspection", listOf("ttf", "otf", "woff", "woff2"), "YELLOW"),
        DepartmentInfo("models_3d", 16, "3D & CAD", "OBJ, STL, GLTF, GLB, FBX, DXF", listOf("obj", "stl", "gltf", "glb", "dxf"), "CORAL"),
        DepartmentInfo("maps", 17, "GIS & Maps", "GeoJSON, GPX, KML, KMZ, SHP", listOf("geojson", "gpx", "kml"), "TEAL"),
        DepartmentInfo("science", 18, "Scientific & Medical", "FASTA, FASTQ, VCF, DICOM, MAT", listOf("fasta", "vcf", "dcm"), "YELLOW"),
        DepartmentInfo("finance", 19, "Finance & Records", "OFX, QIF, MT940, Invoice XML", listOf("ofx", "qif"), "TEAL"),
        DepartmentInfo("email", 20, "Email & Contacts", "EML, MBOX, MSG, VCF, ICS", listOf("eml", "vcf", "ics", "msg"), "CORAL"),
        DepartmentInfo("security", 21, "Security & Keys", "PEM, CRT, CER, P12, PGP, SIG", listOf("pem", "crt", "cer", "gpg"), "INK"),
        DepartmentInfo("design_raw", 22, "Camera RAW & Film", "DNG, CR2, NEF, ARW, LUT, CUBE", listOf("dng", "cr2", "nef", "cube"), "YELLOW"),
        DepartmentInfo("subtitles", 23, "Subtitles & Captions", "SRT, VTT, ASS, SSA, LRC", listOf("srt", "vtt", "ass", "lrc"), "TEAL"),
        DepartmentInfo("games", 24, "Game Assets & ROMs", "Unity, PAK, ROM, ISO, SAV inspection", listOf("pak", "iso", "rom", "sav"), "CORAL"),
        DepartmentInfo("system", 25, "System & Unknown", "CFG, BIN, TMP, unknown magic bytes", listOf("bin", "cfg", "dat", "unknown"), "INK")
    )

    private fun caps(
        id: SupportLevel = FULL,
        meta: SupportLevel = FULL,
        prev: SupportLevel = PARTIAL,
        view: SupportLevel = VIEW_ONLY,
        insp: SupportLevel = FULL,
        edit: SupportLevel = UNSUPPORTED,
        conv: SupportLevel = UNSUPPORTED,
        exp: SupportLevel = FULL
    ): Map<FileCapability, SupportLevel> = mapOf(
        IDENTIFY to id,
        METADATA to meta,
        PREVIEW to prev,
        VIEW_PLAY to view,
        INSPECT to insp,
        EDIT to edit,
        CONVERT to conv,
        EXPORT to exp
    )

    val formats: List<FormatEntry> = listOf(
        // Images
        FormatEntry("png", "PNG Raster Image", "images", "image/png", "89 50 4E 47 0D 0A 1A 0A",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = FULL), listOf("jpg", "webp", "pdf"),
            "Full zoom/pan, alpha checkerboard, palette & metadata extraction, resize/compress/export."),
        FormatEntry("jpg", "JPEG Photo", "images", "image/jpeg", "FF D8 FF",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = FULL), listOf("png", "webp", "pdf"),
            "EXIF reader included; optional metadata stripping when exporting a clean copy."),
        FormatEntry("jpeg", "JPEG Photo", "images", "image/jpeg", "FF D8 FF",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = FULL), listOf("png", "webp", "pdf"),
            "EXIF reader included; optional metadata stripping when exporting a clean copy."),
        FormatEntry("webp", "WebP Image", "images", "image/webp", "52 49 46 46 .. 57 45 42 50",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = FULL), listOf("png", "jpg", "pdf"),
            "Native Android decoding and encoding with quality control."),
        FormatEntry("gif", "GIF Image", "images", "image/gif", "47 49 46 38",
            caps(prev = FULL, view = PARTIAL, edit = UNSUPPORTED, conv = PARTIAL), listOf("png", "jpg", "webp"),
            "Displays frame preview and converts first frame locally; GIF animation editing unsupported."),
        FormatEntry("bmp", "Bitmap Image", "images", "image/bmp", "42 4D",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = FULL), listOf("png", "jpg", "webp", "pdf"),
            "Full local viewing and conversion."),
        FormatEntry("heic", "HEIF/HEIC Photo", "images", "image/heic", "66 74 79 70 68 65 69 63",
            caps(prev = PARTIAL, view = PARTIAL, conv = PARTIAL), listOf("jpg", "png"),
            "Depends on Android device codec support (Android 9+ recommended)."),
        FormatEntry("svg", "Scalable Vector Graphics", "vectors", "image/svg+xml", "3C 73 76 67",
            caps(prev = PARTIAL, view = FULL, edit = FULL, conv = UNSUPPORTED), emptyList(),
            "Editable as XML text source with syntax highlighting; full vector CAD raster editing unsupported."),
        FormatEntry("psd", "Adobe Photoshop Document", "vectors", "image/vnd.adobe.photoshop", "38 42 50 53",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY, conv = UNSUPPORTED, exp = PARTIAL), emptyList(),
            "Proprietary format: magic-byte, hash, strings, and hex inspection only."),

        // Documents & Books
        FormatEntry("pdf", "Portable Document Format", "documents", "application/pdf", "25 50 44 46",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = FULL), listOf("png"),
            "Native PdfRenderer paging with reading themes and page-to-PNG export. PDF text editing not supported."),
        FormatEntry("txt", "Plain Text", "documents", "text/plain", "UTF-8 / ASCII",
            caps(prev = FULL, view = FULL, edit = FULL, conv = FULL), listOf("pdf", "html"),
            "Full viewer, live search, lightweight editor with unsaved-changes guard, and PDF export."),
        FormatEntry("md", "Markdown Document", "documents", "text/markdown", "UTF-8 / ASCII",
            caps(prev = FULL, view = FULL, edit = FULL, conv = FULL), listOf("html", "pdf", "txt"),
            "Edit raw Markdown, toggle rendered preview, and export clean HTML or PDF."),
        FormatEntry("docx", "Word OOXML Package", "documents", "application/vnd.openxmlformats-officedocument.wordprocessingml.document", "50 4B 03 04",
            caps(meta = PARTIAL, prev = PARTIAL, view = INSPECT_ONLY, conv = UNSUPPORTED), emptyList(),
            "Detected as ZIP/OOXML container: inspect internal XML entries safely. Native paginated layout editing unsupported."),
        FormatEntry("epub", "EPUB eBook", "documents", "application/epub+zip", "50 4B 03 04",
            caps(meta = PARTIAL, prev = PARTIAL, view = INSPECT_ONLY, conv = UNSUPPORTED), emptyList(),
            "Browse internal archive entries and manifest metadata honestly."),
        FormatEntry("rtf", "Rich Text Format", "documents", "application/rtf", "7B 5C 72 74 66",
            caps(prev = PARTIAL, view = VIEW_ONLY, edit = PARTIAL), emptyList(),
            "Readable as raw RTF markup; styled layout editing unsupported."),

        // Spreadsheets & Presentations
        FormatEntry("csv", "Comma-Separated Values", "spreadsheets", "text/csv", "UTF-8 / ASCII",
            caps(prev = FULL, view = FULL, edit = FULL, conv = FULL), listOf("json", "txt"),
            "Table grid view, raw text edit, and real local CSV-to-JSON conversion."),
        FormatEntry("tsv", "Tab-Separated Values", "spreadsheets", "text/tab-separated-values", "UTF-8 / ASCII",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("json", "csv"),
            "Tabular view and raw editing."),
        FormatEntry("xlsx", "Excel OOXML Workbook", "spreadsheets", "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet", "50 4B 03 04",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Container inspection via ZIP browser. Formula evaluation and spreadsheet editing unsupported."),
        FormatEntry("pptx", "PowerPoint OOXML Deck", "presentations", "application/vnd.openxmlformats-officedocument.presentationml.presentation", "50 4B 03 04",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Inspect slide XML package entries; native slide playback/editing unsupported."),

        // Audio & Video
        FormatEntry("mp3", "MP3 Audio", "audio", "audio/mpeg", "49 44 33 / FF FB",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Real Android MediaPlayer playback with seek, speed, A-B loop, and metadata inspection."),
        FormatEntry("wav", "WAVE Audio", "audio", "audio/wav", "52 49 46 46 .. 57 41 56 45",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Real playback and RIFF header inspection."),
        FormatEntry("flac", "FLAC Lossless Audio", "audio", "audio/flac", "66 4C 61 43",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Real playback where device supports FLAC decoding."),
        FormatEntry("m4a", "AAC/M4A Audio", "audio", "audio/mp4", "66 74 79 70 4D 34 41",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Real playback with speed and A-B looping."),
        FormatEntry("ogg", "Ogg Vorbis/Opus", "audio", "audio/ogg", "4F 67 67 53",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Real playback using platform codecs."),
        FormatEntry("mp4", "MPEG-4 Video", "video", "video/mp4", "66 74 79 70",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Native VideoView playback and container header inspection."),
        FormatEntry("mkv", "Matroska Video", "video", "video/x-matroska", "1A 45 DF A3",
            caps(prev = PARTIAL, view = PARTIAL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Playback depends on codec profile inside MKV container; EBML magic signature verified."),
        FormatEntry("webm", "WebM Video", "video", "video/webm", "1A 45 DF A3",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Native VP8/VP9/Opus playback on supported Android devices."),
        FormatEntry("mov", "QuickTime Movie", "video", "video/quicktime", "66 74 79 70 71 74",
            caps(prev = PARTIAL, view = PARTIAL, edit = UNSUPPORTED, conv = UNSUPPORTED), emptyList(),
            "Header inspection full; playback depends on device codec support."),

        // Archives & Packages
        FormatEntry("zip", "ZIP Archive", "archives", "application/zip", "50 4B 03 04",
            caps(prev = FULL, view = FULL, edit = PARTIAL, conv = PARTIAL), listOf("extract"),
            "Real entry browser, CRC-32 integrity verify, zip-slip protected extraction, and ZIP creation."),
        FormatEntry("gz", "GZIP Compressed File", "archives", "application/gzip", "1F 8B",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Magic signature, hash, and entropy inspection supported."),
        FormatEntry("7z", "7-Zip Archive", "archives", "application/x-7z-compressed", "37 7A BC AF 27 1C",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Identification and binary inspection only; 7z LZMA2 extraction not bundled."),
        FormatEntry("rar", "RAR Archive", "archives", "application/vnd.rar", "52 61 72 21 1A 07",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Proprietary compression: inspect signature, hashes, and hex safely."),
        FormatEntry("apk", "Android Package", "android", "application/vnd.android.package-archive", "50 4B 03 04",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED), emptyList(),
            "Browse APK ZIP entries, check signatures, inspect DEX/resources inside safely."),
        FormatEntry("jar", "Java Archive", "android", "application/java-archive", "50 4B 03 04",
            caps(prev = FULL, view = FULL, edit = UNSUPPORTED), emptyList(),
            "Browse JAR classes, manifest, and CRC integrity."),

        // Code & Structured Data & Web
        FormatEntry("json", "JSON Data", "data", "application/json", "{ or [",
            caps(prev = FULL, view = FULL, edit = FULL, conv = FULL), listOf("csv", "txt"),
            "Pretty-print, minify, validate syntax, edit raw JSON, and convert arrays to CSV."),
        FormatEntry("xml", "XML Markup", "data", "application/xml", "3C 3F 78 6D 6C",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "Syntax-tinted viewer, live search, and safe raw editing."),
        FormatEntry("yaml", "YAML Config", "data", "application/x-yaml", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "View and edit structured YAML configurations."),
        FormatEntry("toml", "TOML Config", "data", "application/toml", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "View and edit TOML files with monospace precision."),
        FormatEntry("kt", "Kotlin Source", "code", "text/x-kotlin", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Line numbers, keyword tinting, search, AI explanation, and edit/save copy."),
        FormatEntry("java", "Java Source", "code", "text/x-java-source", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Line numbers, keyword tinting, and AI explanation."),
        FormatEntry("py", "Python Script", "code", "text/x-python", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Inspect, search, edit, and summarize Python code."),
        FormatEntry("js", "JavaScript Source", "code", "text/javascript", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Syntax-tinted view and lightweight editing."),
        FormatEntry("ts", "TypeScript Source", "code", "text/typescript", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Syntax-tinted view and lightweight editing."),
        FormatEntry("html", "HTML Document", "web", "text/html", "3C 21 44 4F 43",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Inspect and edit raw HTML source safely without executing untrusted scripts."),
        FormatEntry("css", "Stylesheet", "web", "text/css", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL), emptyList(),
            "Clean monospace viewer and editor."),
        FormatEntry("wasm", "WebAssembly Module", "web", "application/wasm", "00 61 73 6D",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Header, hash, entropy, strings, and hex inspection."),

        // Databases, Logs, Binaries, Security, Subtitles, Fonts, 3D
        FormatEntry("db", "SQLite Database", "databases", "application/vnd.sqlite3", "53 51 4C 69 74 65 20 66 6F 72 6D 61 74 20 33",
            caps(meta = FULL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Identifies SQLite header, computes hashes, entropy, hex & strings safely without modifying DB."),
        FormatEntry("sqlite", "SQLite Database", "databases", "application/vnd.sqlite3", "53 51 4C 69 74 65 20 66 6F 72 6D 61 74 20 33",
            caps(meta = FULL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Read-only binary header & strings inspection."),
        FormatEntry("sql", "SQL Script", "databases", "application/sql", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL), listOf("txt"),
            "Inspect, search, and edit SQL statements."),
        FormatEntry("log", "Text Log File", "databases", "text/plain", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt", "pdf"),
            "Searchable log viewer with line numbers and AI summarization."),
        FormatEntry("dex", "Dalvik Executable", "android", "application/octet-stream", "64 65 78 0A",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Hex, entropy, hashes, and printable strings inspection."),
        FormatEntry("elf", "Linux/Android ELF Binary", "executables", "application/x-elf", "7F 45 4C 46",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Safe static inspection only (never executes binary)."),
        FormatEntry("exe", "Windows PE Executable", "executables", "application/vnd.microsoft.portable-executable", "4D 5A",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Safe static inspection only (magic, hashes, entropy, hex, strings)."),
        FormatEntry("so", "Shared Native Library", "executables", "application/x-sharedlib", "7F 45 4C 46",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Static ELF inspection only."),
        FormatEntry("ttf", "TrueType Font", "fonts", "font/ttf", "00 01 00 00",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Header, signature, and metadata inspection."),
        FormatEntry("otf", "OpenType Font", "fonts", "font/otf", "4F 54 54 4F",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Header and binary inspection."),
        FormatEntry("obj", "Wavefront 3D OBJ", "models_3d", "model/obj", "UTF-8",
            caps(prev = PARTIAL, view = VIEW_ONLY, edit = FULL), emptyList(),
            "Inspect and edit vertex/face text geometry; 3D shaded viewport planned separately."),
        FormatEntry("stl", "3D STL Mesh", "models_3d", "model/stl", "solid / binary",
            caps(meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY), emptyList(),
            "Binary/ASCII detection and hex inspection."),
        FormatEntry("geojson", "GeoJSON Spatial Data", "maps", "application/geo+json", "{",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "Readable/editable JSON with formatting tools."),
        FormatEntry("gpx", "GPS Exchange XML", "maps", "application/gpx+xml", "3C 3F 78 6D 6C",
            caps(prev = FULL, view = FULL, edit = FULL), emptyList(),
            "Track XML viewer and editor."),
        FormatEntry("pem", "PEM Certificate/Key", "security", "application/x-pem-file", "2D 2D 2D 2D 2D 42 45 47 49 4E",
            caps(meta = PARTIAL, prev = FULL, view = VIEW_ONLY, edit = UNSUPPORTED), emptyList(),
            "Read-only text view with warning never to share private keys with cloud AI."),
        FormatEntry("srt", "SubRip Subtitles", "subtitles", "application/x-subrip", "UTF-8",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "Timestamp subtitle viewer and editor."),
        FormatEntry("vtt", "WebVTT Captions", "subtitles", "text/vtt", "57 45 42 56 54 54",
            caps(prev = FULL, view = FULL, edit = FULL, conv = PARTIAL), listOf("txt"),
            "Caption viewer and editor."),
        FormatEntry("eml", "Email Message", "email", "message/rfc822", "UTF-8",
            caps(prev = FULL, view = VIEW_ONLY, edit = UNSUPPORTED), emptyList(),
            "Inspect raw email headers and body safely."),
        FormatEntry("vcf", "vCard Contact", "email", "text/vcard", "42 45 47 49 4E 3A 56 43 41 52 44",
            caps(prev = FULL, view = FULL, edit = FULL), emptyList(),
            "View and edit vCard contact entries."),
        FormatEntry("bin", "Generic Binary Data", "system", "application/octet-stream", "Variable",
            caps(id = PARTIAL, meta = PARTIAL, prev = UNSUPPORTED, view = INSPECT_ONLY, insp = FULL), emptyList(),
            "Raw binary: hash, entropy, hex dump, and printable strings inspection.")
    )

    private val formatsByExt: Map<String, FormatEntry> = formats.associateBy { it.extension.lowercase() }

    fun findByExtension(extension: String): FormatEntry? =
        formatsByExt[extension.lowercase().trimStart('.')]

    fun findDepartment(id: String): DepartmentInfo =
        departments.firstOrNull { it.id == id } ?: departments.last()

    fun formatsForDepartment(departmentId: String): List<FormatEntry> =
        formats.filter { it.departmentId == departmentId }

    fun chooseViewerKind(extension: String, mimeType: String): ViewerKind {
        val ext = extension.lowercase()
        val mime = mimeType.lowercase()
        return when {
            ext in setOf("png", "jpg", "jpeg", "webp", "gif", "bmp", "heic") || mime.startsWith("image/") && ext != "svg" -> ViewerKind.IMAGE
            ext == "pdf" || mime == "application/pdf" -> ViewerKind.PDF
            ext in setOf("zip", "apk", "jar", "docx", "xlsx", "pptx", "epub") || mime == "application/zip" -> ViewerKind.ARCHIVE
            ext in setOf("mp3", "wav", "flac", "m4a", "ogg", "aac", "mp4", "mkv", "webm", "mov", "3gp") ||
                mime.startsWith("audio/") || mime.startsWith("video/") -> ViewerKind.AUDIO_VIDEO
            ext in setOf("txt", "md", "json", "xml", "yaml", "yml", "toml", "ini", "cfg", "csv", "tsv", "log",
                "kt", "java", "py", "js", "ts", "tsx", "jsx", "c", "cpp", "h", "rs", "go", "sh", "sql",
                "html", "css", "svg", "geojson", "gpx", "kml", "srt", "vtt", "lrc", "eml", "vcf", "ics", "pem", "crt", "obj", "rtf") ||
                mime.startsWith("text/") || mime.contains("json") || mime.contains("xml") -> ViewerKind.TEXT_CODE
            else -> ViewerKind.BINARY_INSPECTOR
        }
    }
}

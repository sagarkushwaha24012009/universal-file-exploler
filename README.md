<div align="center">

<img src="docs/hero-banner.jpg" alt="File Studio — Refined Memphis Neo-Brutalism illustration showing folders, media player, document card, photo frame, archive badge, and magnifying glass" width="100%" />

# File Studio

**Inspect, view, play, convert, and organize every file honestly.**

A modern, full-device Android **File Manager**, **MX Player-style Media3 Studio**, **Clean Everyday File Viewer**, and **Intelligent Format Toolkit** built with Kotlin, Jetpack Compose, and Material 3.

[![Platform](https://img.shields.io/badge/Android-API%2024--37-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://developer.android.com/)
[![Kotlin](https://img.shields.io/badge/Kotlin-2.4.21-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://kotlinlang.org/)
[![Jetpack Compose](https://img.shields.io/badge/Jetpack%20Compose-BOM%202026.06.01-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://developer.android.com/compose)
[![Media3](https://img.shields.io/badge/Media3%20ExoPlayer-1.11.1-FFBF00?style=for-the-badge&logo=googleplay&logoColor=1D1D1D)](https://developer.android.com/media/media3)
[![Firebase](https://img.shields.io/badge/Firebase%20BOM-35.1.0-FFCA28?style=for-the-badge&logo=firebase&logoColor=1D1D1D)](https://firebase.google.com/)
[![License: MIT](https://img.shields.io/badge/License-MIT-2EC4B6?style=for-the-badge)](LICENSE)
[![PRs Welcome](https://img.shields.io/badge/PRs-Welcome-FF5D73?style=for-the-badge)](CONTRIBUTING.md)

[Features](#-features) · [Screenshots](#-screenshots) · [Architecture](#-architecture) · [Tech Stack](#-tech-stack) · [Setup](#-getting-started) · [Testing](#-testing--verification) · [Permissions & Privacy](#-permissions-privacy--honest-scope) · [Contributing](#-contributing)

</div>

---

## 🏷️ Repository Topics & Tags

Copy and paste these into **GitHub → About → Topics** to improve discoverability:

```text
android kotlin jetpack-compose material3 file-manager media3 exoplayer
video-player pdf-viewer docx-viewer xlsx-viewer file-inspector hex-viewer
room-database datastore firebase firestore app-check gemini-ai neo-brutalism
```

---

## ✨ Why File Studio?

Most Android file utilities fall into one of two extremes: bloated ad-supported explorers or bare developer tools that show raw hex dumps when you just want to read a PDF or view a photo.

**File Studio** enforces a clear, ergonomic hierarchy:

1. **File Manager First** — Fast, full-device browsing across internal storage, quick folders, search, categories, batch operations, and storage analysis.
2. **MX-Style Media Player Second** — Full-screen Jetpack Media3 ExoPlayer with pro gesture controls, track/subtitle switching, custom styling, and resume memory.
3. **Clean Everyday Viewers Third** — Tapping photos, PDFs, Office docs, code, fonts, APKs, or ZIPs opens a distraction-free reader first—with the deep **Hex/Hash/Metadata Inspector** always one tap away.
4. **Honest Power Tools & Opt-In AI** — Magic-byte verification, cryptographic hashes, safe on-device conversions, and Gemini assistance gated behind explicit user consent.

---

## 🚀 Features

### 1. Full-Device File Manager (`Files` Tab)
- **All Files Access + SAF Fallback**: Browse primary storage (`Internal Storage`, `Downloads`, `DCIM / Camera`, `Pictures`, `Documents`, `Music`, `Movies`, `App Media`) with Android `MANAGE_EXTERNAL_STORAGE`, plus persistent **Storage Access Framework (SAF)** folder trees for SD cards and USB OTG.
- **Global Live Search & Smart Categories**: Filter instantly across `All`, `Folders`, `Images`, `Video`, `Audio`, `Docs`, and `Archives`.
- **View Controls**: Toggle Grid / List layout, show/hide dotfiles (`.hidden`), and sort by name, date, size, or type.
- **Batch File Operations**: Multi-select copy, move, rename, delete, create folder, and compress selected items into a `.zip` archive.
- **Favorites & Workspaces**: Star important files and pin URIs into color-coded cloud-synced Workspaces.
- **Storage Analyzer**: Live `StatFs` capacity overview, configurable large-file finder, and **SHA-256 duplicate detector**.

### 2. MX Player-Style Media Studio (`Player` Tab)
Powered by **Jetpack Media3 ExoPlayer `1.11.1`** + foreground **`MediaSession` Service** with persistent mini-player bar:
- **Immersive Gestures**: Left-edge vertical drag for brightness, right-edge drag for volume, horizontal scrub-to-seek, pinch-to-zoom & pan, and double-tap `±10s` skip.
- **Display & Locking**: Cycle aspect ratios (`Fit`, `Crop`, `Stretch`, `16:9`, `4:3`), rotation lock, and touch screen lock.
- **Playback Controls**: Variable speed (`0.25x–3.0x`), A–B loop, shuffle/repeat, sleep timer, and interactive playlist queue.
- **Audio & Subtitle Switching**: Switch embedded audio tracks, embedded subtitle tracks, or load external `.srt`/`.vtt` files with sync offset adjustment.
- **Custom Subtitle Styling**: DataStore-persisted font size (`Small`, `Normal`, `Large`, `XL`), color (`White`, `Yellow`, `Cyan`), and background opacity.
- **Auto-Resume Memory**: Room-backed position saving (every 4 seconds) that restores playback automatically for videos between >30s and <95% completion.

### 3. Clean Everyday File Viewers (Inspector 1-Tap Away)
| Format | Dedicated Clean Experience |
| :--- | :--- |
| **Photos** (`JPG`, `PNG`, `WebP`, `GIF`, `BMP`, `HEIC`, `AVIF`) | Swipeable full-screen gallery (`HorizontalPager`), pinch & double-tap zoom, pan, 90° rotate, auto-hiding chrome, EXIF info sheet, Favorite, Share (`FileProvider`), Convert, Delete |
| **PDF** (`PDF`) | Continuous vertical scroll (`PdfRenderer` + LRU bitmap cache), pinch-to-zoom, Jump-to-Page slider, `Day` / `Sepia` / `Night` reading modes, Export current page as PNG, Share |
| **Office Docs** (`DOCX`, `XLSX`) | Pure-Kotlin OOXML parsers: clean paragraph reader for DOCX and multi-sheet tabbed grid table for XLSX (capped safely for smooth scrolling) |
| **Markdown & Data** (`MD`, `CSV`, `TSV`, `JSON`) | Styled Markdown blocks, bordered scrollable CSV/TSV tables, JSON Pretty / Minify toggle |
| **Code & Plain Text** (`KT`, `JAVA`, `PY`, `JS`, `TS`, `XML`, `SQL`, `LOG`, `SRT`, `VTT`, etc.) | Line-numbered monospace viewer, live in-file search, and toggleable **Edit Copy** mode |
| **Fonts** (`TTF`, `OTF`) | Live custom typeface specimen with editable preview text and `12sp–64sp` size slider |
| **Android Packages** (`APK`) | Package metadata summary (label, package ID, version, min/target SDK, requested permissions) |
| **Archives** (`ZIP`) | Folder-style entry list with compressed/uncompressed sizes and zip-slip–guarded extraction |
| **Unknown Binaries** | Honest summary card with detected magic signature and one-tap **Open in Hex Inspector** |

### 4. Power Tools & AI File Studio (`Tools` & `More` Tabs)
- **File Inspector**: Header magic-byte detection with extension mismatch warnings, `MD5` / `SHA-1` / `SHA-256` / `CRC32` hashes, Shannon entropy estimate, hex dump, printable string extractor, EXIF summary, and dominant image color palette.
- **On-Device Conversion Center**: Image-to-Image (`PNG`/`JPEG`/`WebP` resize & quality), Image-to-PDF, PDF Page-to-PNG, Text-to-PDF, JSON↔CSV, Pretty/Minify JSON, Markdown→HTML, plus cloud-synced reusable conversion presets.
- **25-Department Format Matrix**: Honest capability directory categorizing formats as full, partial, read-only, or unsupported.
- **AI File Studio (Gemini via Firebase AI Logic)**: Opt-in assistant supporting `Balanced`, `Quick`, `Deep Think`, `Summarize`, `Code Expert`, `Vision`, and `Image Studio` modes with cloud-saved session summaries.

---

## 📸 Screenshots

> **Note:** This repository ships with honest Neo-Brutalist placeholder cards because no live Android emulator/ADB is available in the automated build environment. See [`docs/screenshots/README.md`](docs/screenshots/README.md) for drop-in `1080 × 2400` PNG replacement instructions.

| Files Browser | MX Media Player | Photos Gallery |
| :---: | :---: | :---: |
| <img src="docs/screenshots/files-browser.svg" alt="Files Browser screenshot placeholder" width="230" /> | <img src="docs/screenshots/mx-video-player.svg" alt="MX Media Player screenshot placeholder" width="230" /> | <img src="docs/screenshots/photos-gallery.svg" alt="Photos Gallery screenshot placeholder" width="230" /> |
| *Quick folders, search & batch ops* | *ExoPlayer, gestures & subtitles* | *Swipe, zoom, rotate & EXIF* |

| PDF Reader | Clean File Reader | Inspector & AI Studio |
| :---: | :---: | :---: |
| <img src="docs/screenshots/pdf-reader.svg" alt="PDF Reader screenshot placeholder" width="230" /> | <img src="docs/screenshots/clean-reader.svg" alt="Clean File Reader screenshot placeholder" width="230" /> | <img src="docs/screenshots/inspector-ai-studio.svg" alt="Inspector and AI Studio screenshot placeholder" width="230" /> |
| *Day / Sepia / Night & PNG export* | *DOCX, XLSX, MD, Code, APK & ZIP* | *Magic bytes, hashes, hex & Gemini* |

---

## 🏗 Architecture

File Studio uses **Clean MVVM** with unidirectional `StateFlow` updates, Kotlin Coroutines, and adaptive Material 3 layouts (`NavigationBar` on compact phones `<600dp`, `NavigationRail` on tablets/foldables `>=600dp`).

```text
┌──────────────────────────────────────────────────────────────────────┐
│                   Jetpack Compose UI (Material 3)                    │
│  Adaptive NavigationBar (<600dp) / NavigationRail (>=600dp)          │
│                                                                      │
│  [Files Browser]  [MX Media Player]  [Tools Hub]  [More & Settings]  │
│         │                 │               │               │          │
│         └────► Clean Viewers (Photos · PDF · Docs · Code · ZIP)      │
│         └────► 1-Tap File Inspector (Meta · Hashes · Hex · Strings)  │
└───────────────────────────────┬──────────────────────────────────────┘
                                │ StateFlow / Coroutines (MVVM)
┌───────────────────────────────▼──────────────────────────────────────┐
│                 ViewModels & Media Playback Layer                    │
│    MainViewModel  ·  AiViewModel  ·  MediaPlaybackController         │
│                  + Foreground MediaPlaybackService                   │
└──────┬──────────────────────────┬───────────────────────────┬────────┘
       │                          │                           │
┌──────▼──────────────┐  ┌────────▼──────────────┐  ┌─────────▼────────┐
│   On-Device Engines │  │   Local Persistence   │  │  Firebase Cloud  │
│ • DeviceFileEngine  │  │ • Room DB (v3):       │  │ • Auth (Google   │
│ • SafFileManager    │  │   Recents, SAF Roots, │  │   Credential Mgr)│
│ • FileIntelligence  │  │   Playback Resume     │  │ • Firestore:     │
│ • RichPreviewEngine │  │ • DataStore:          │  │   Workspaces,    │
│ • FileConverter     │  │   Subtitle & Aspect   │  │   Bookmarks,     │
│ • SubtitleParser    │  │   Style Preferences   │  │   AI Sessions,   │
│ • FormatRegistry    │  │ • FileProvider Share  │  │   Presets, Prefs │
│ • Media3 ExoPlayer  │  │                       │  │ • App Check      │
│ • PdfRenderer       │  │                       │  │ • AI Logic       │
└─────────────────────┘  └───────────────────────┘  └──────────────────┘
```

### Data & Storage Boundary

| Domain | Storage / Service | Scope & Access |
| :--- | :--- | :--- |
| Recent files, saved SAF folder roots, video resume positions | **Room (SQLite, v3)** | Strictly on-device |
| Subtitle size/color/background opacity & default aspect ratio | **Preferences DataStore** | Strictly on-device |
| Workspaces, bookmarks, presets, AI session summaries, synced UI prefs | **Cloud Firestore** (`/users/{uid}/…`) | Scoped to `request.auth.uid` |
| File inspection, hashes, hex, conversion, playback, PDF/DOCX/XLSX/ZIP | **Local CPU / Android SDK** | Never uploaded unless user opts into AI |

---

## 🎨 Visual Design System

Built around **Refined Memphis Neo-Brutalism** for high visual clarity and joyful tactile controls, paired with a distraction-free **Obsidian** canvas for video and photography.

| Token | Hex | Usage |
| :--- | :--- | :--- |
| Cream Canvas | `#FFF6E9` | Light-mode background |
| Coral Punch | `#FF5D73` | Primary actions, active nav indicator, accents |
| Teal Bright | `#2EC4B6` | Secondary highlights, reader & media accents |
| Sun Yellow | `#FFBF00` | Badges, play accent, highlights |
| Ink Black | `#1D1D1D` | Crisp `2dp`–`3dp` borders, offset shadows, text |
| Obsidian Canvas | `#141414` | Full-screen MX video player & Photos gallery |

**Typography**: `Baloo 2` (display & headlines) · `Nunito` (body & controls) · `JetBrains Mono` (hex dumps, hashes, code, paths) — bundled locally as `.ttf` resources.

---

## 🛠 Tech Stack

| Layer | Technology | Version |
| :--- | :--- | :--- |
| Build & Language | Android Gradle Plugin · Kotlin · KSP | `9.1.1` · `2.4.21` · `2.3.14` |
| Target SDKs | `minSdk` / `targetSdk` / `compileSdk` (Java 11) | `24` / `37` / `37` |
| UI & Navigation | Jetpack Compose BOM · Material 3 · Navigation Compose | `2026.06.01` · `2.8.9` |
| Media & Imaging | Media3 ExoPlayer / UI / Session · Coil Compose | `1.11.1` · `2.7.0` |
| Local Persistence | Room (Runtime + KTX) · DataStore Preferences | `2.7.0` · `1.1.7` |
| Cloud & AI | Firebase BOM (Auth, Firestore, App Check, AI Logic) | `35.1.0` |
| Authentication | Jetpack Credential Manager · Google Identity | `1.5.0` · `1.1.1` |
| Testing | JUnit 4 · Robolectric · Kotlin Coroutines Test | `4.13.2` · `4.16.1` · `1.10.2` |

---

## ⚡ Getting Started

### Prerequisites
- **Android Studio** (latest stable supporting AGP `9.1+` & API `37`)
- **JDK 17+** (Gradle compiles bytecode targeting Java 11)
- **Android SDK** with Platform `37` installed
- A **Firebase project** (for Google Sign-In, Firestore sync, App Check, and Firebase AI Logic)

### 1. Clone the Repository
```bash
git clone https://github.com/YOUR_USERNAME/file-studio.git
cd file-studio
```

### 2. Configure Firebase
1. Create a project in the [Firebase Console](https://console.firebase.google.com/).
2. Register an Android app using package name `com.aistudio.universalfilestudio.kxmprq` (or update `applicationId` in `app/build.gradle.kts` to match your own).
3. Add your debug/release **SHA-1** and **SHA-256** signing fingerprints (required for Google Sign-In via Credential Manager).
4. Download `google-services.json` and place it at `app/google-services.json` (never commit private keys or production secrets).
5. Enable:
   - **Authentication** → Google Sign-In provider *(anonymous auth is intentionally not used)*.
   - **Cloud Firestore** → Deploy rules from `firestore.rules` (enforces per-user `request.auth.uid` isolation across `workspaces`, `bookmarks`, `aiSessions`, `presets`, and `preferences`).
   - **Firebase App Check** → Debug provider for local development; Play Integrity / reCAPTCHA for production.
   - **Firebase AI Logic** → Required for the optional AI File Studio *(no client-side Gemini API key is required or embedded in the APK)*.

### 3. Environment Config
Copy `.env.example` to `.env` if you customize build-time properties managed by the Secrets Gradle Plugin. Do **not** hardcode API keys in Kotlin or commit `.env`.

### 4. Build & Run
```bash
# Assemble debug APK
./gradlew :app:assembleDebug

# Or open the project in Android Studio and press Run ▶
```

> **Runtime Tip:** On Android 11+ (API 30+), tap **Allow All Files Access** in the banner at the top of the **Files** tab to browse the entire shared storage tree. Without it, SAF folder picking still works for user-selected directories.

---

## 🧪 Testing & Verification

This project favors fast **local JVM unit and Robolectric tests** (no emulator required for CI verification):

```bash
# Run unit & Robolectric tests
./gradlew :app:testDebugUnitTest

# Run Android Lint checks
./gradlew :app:lintDebug

# Build debug APK to verify full compilation & resource linking
./gradlew :app:assembleDebug

# Optional: Run Firestore security rules tests (requires Firebase Emulator Suite)
firebase emulators:exec --only firestore "node firestore.test.js"
```

---

## 🔐 Permissions, Privacy & Honest Scope

### Android Permissions Audit

| Permission | API Scope | Exact Purpose |
| :--- | :--- | :--- |
| `MANAGE_EXTERNAL_STORAGE` | API 30+ | Core full-device file manager browsing, search, copy/move/rename/delete, and duplicate scanning |
| `READ_EXTERNAL_STORAGE` / `WRITE_EXTERNAL_STORAGE` | `maxSdkVersion="29"` | Legacy storage access on Android 7–10 only |
| `INTERNET` / `ACCESS_NETWORK_STATE` | All | Firebase Auth, Firestore sync, App Check, and opt-in AI Studio requests |
| `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_MEDIA_PLAYBACK` | All | Background audio playback with `MediaSession` controls |
| `POST_NOTIFICATIONS` | API 33+ | Lock-screen and shade media playback notification controls |
| `WAKE_LOCK` | All | Prevents CPU sleep during active background playback |
| `RECORD_AUDIO` | All | Optional voice input support where enabled |

> **Zero Broad Gallery Permissions:** File Studio does **not** request `READ_MEDIA_IMAGES` or `READ_MEDIA_VIDEO`. Quick photo picks use the zero-permission Android Photo Picker (`PickVisualMedia`), and outgoing file shares route through `FileProvider` with temporary scoped URI grants.

### Honest Format Scope

- **Full Local Support**: Directory ops, Media3 audio/video playback & `.srt`/`.vtt` subtitles, Photos gallery + EXIF, PDF vertical reader + PNG export, ZIP inspection & safe zip-slip–guarded extraction, plain text/code/Markdown/JSON/CSV/TSV viewers & safe copy editing, hashes/entropy/hex/strings, and on-device image/PDF/text conversions.
- **Read-Only Structured Previews**: `DOCX` paragraphs, `XLSX` sheet tables (capped at 200 rows × 20 cols per sheet), `APK` archive metadata & permissions, `TTF`/`OTF` font specimens.
- **Out of Scope (No Fake Stubs)**: Writing/editing binary Office documents (`DOCX`/`XLSX`/`PPTX`), password-protected/encrypted `RAR`/`7Z` extraction, installing APKs directly from the viewer, or lossless video transcoding.

### Security & Privacy Principles
- **Explicit AI Consent Gate**: Local file content never leaves your device unless you allow it in the AI Studio consent dialog.
- **Strict Per-User Firestore Rules**: Every cloud document is scoped to the authenticated Google UID (`request.auth.uid`).
- **Safe Extraction & Sharing**: Archive extraction guards against zip-slip path traversal and caps total extracted bytes (128 MB guard).

---

## 🗺 Roadmap

- [ ] Replace placeholder SVGs with real device screenshots across light, dark, and tablet widths
- [ ] Add Picture-in-Picture (PiP) mode for Media3 video playback
- [ ] Support `.ass`/`.ssa` stylized subtitles and audio equalizer presets
- [ ] Add incremental SAF↔Local cross-storage copy/move progress notifications
- [ ] Add automated GitHub Actions CI workflow (unit tests, lint, debug build)
- [ ] Expand Robolectric CUJ coverage for viewers, converters, and file operations

---

## ❓ FAQ

<details>
<summary><strong>Does File Studio require a Gemini API key in <code>.env</code>?</strong></summary>

No. AI Studio uses **Firebase AI Logic** (`Firebase.ai`) backed by **Firebase App Check**, so no raw Gemini API key needs to be bundled inside the client APK.
</details>

<details>
<summary><strong>Why is Google Sign-In required?</strong></summary>

Cloud-synced features (Workspaces, Favorites, Conversion Presets, AI Session History, and UI Preferences) are stored in per-user Firestore subcollections secured by `request.auth.uid` via Jetpack Credential Manager. Anonymous authentication is intentionally disabled.
</details>

<details>
<summary><strong>Can I browse files without granting All Files Access?</strong></summary>

Yes. You can add folders via Android's Storage Access Framework (`OpenDocumentTree`), open single files via `OpenDocument`, or pick photos via the zero-permission Photo Picker.
</details>

<details>
<summary><strong>Why are screenshots currently SVG cards?</strong></summary>

This project was authored in a cloud build environment without a live Android emulator/ADB. Rather than faking screenshots, clean labeled placeholders are included in `docs/screenshots/` for real device captures.
</details>

---

## 📋 Changelog

### `v1.0.0`
- Tiered navigation architecture: **Files**, **Player**, **Tools**, **More**.
- Full-device file manager with All Files Access, SAF trees, quick folders, search, smart categories, hidden toggle, batch ops, and SHA-256 duplicate scanner.
- Full-screen MX Player-style **Media3 ExoPlayer** with gestures, aspect ratios, rotation/screen lock, speed, A–B loop, sleep timer, multi-track audio/subtitles, custom subtitle styling, background `MediaSession` service, and Room v3 auto-resume.
- Clean everyday viewers: swipeable Photos gallery, continuous-scroll PDF reader (`Day`/`Sepia`/`Night`, PNG export), DOCX/XLSX/Markdown/CSV/TSV/JSON/Code/Font/APK/ZIP readers.
- Inspector (magic bytes, MD5/SHA-1/SHA-256/CRC32, entropy, hex, strings), on-device Conversion Center, 25-department Format Matrix, Workspaces, and opt-in Gemini AI File Studio.

---

## 🤝 Contributing

Contributions, bug reports, and feature ideas are warmly welcome! Please read **[CONTRIBUTING.md](CONTRIBUTING.md)** for branch naming, code style guidelines, and verification steps before opening a pull request.

## 📄 License

This project is licensed under the **MIT License** — see the [LICENSE](LICENSE) file for full details.

---

<div align="center">
  <sub>Built with Kotlin, Jetpack Compose, Material 3, and Media3 · Designed for clarity and honesty.</sub>
</div>

# Screenshot Capture Guide

The `.svg` files in this folder are honest placeholder frames matching File Studio's visual theme. Replace them with real captures from a physical Android device or emulator whenever you're ready!

## Recommended Specs

- **Dimensions**: `1080 × 2400` px (`9:16` portrait) or matching aspect ratio
- **Format**: `.png` (compressed, under 1 MB each recommended)
- **Privacy**: Blur or exclude personal photos, emails, file paths, or real tokens before committing

## Slot Mapping

| Current Placeholder | Target Capture Filename | What to Show |
| :--- | :--- | :--- |
| `files-browser.svg` | `files-browser.png` | Main Files tab with quick folders, search bar, and storage bar |
| `mx-video-player.svg` | `mx-video-player.png` | Full-screen MX-style ExoPlayer with HUD controls and subtitle overlay |
| `photos-gallery.svg` | `photos-gallery.png` | Swipeable Photos viewer on Obsidian canvas with bottom actions |
| `pdf-reader.svg` | `pdf-reader.png` | Multi-page PDF reader showing Day/Sepia/Night pill |
| `clean-reader.svg` | `clean-reader.png` | Clean reader rendering DOCX, XLSX, Markdown, JSON, or code |
| `inspector-ai-studio.svg` | `inspector-ai-studio.png` | File Inspector (magic bytes / hashes / hex) or AI File Studio |

After adding your `.png` files, update the `src="..."` extensions in the root `README.md` screenshot table from `.svg` to `.png` and remove the unused placeholder SVGs.

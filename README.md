<div align="center">

![MKV Studio Ultimate Banner](screenshots/banner.png)

# 🎬 MKV Studio Ultimate

**Android Matroska (`arm64-v8a`) multiplexer, batch episode processor, chapter & tag editor, stream extractor, cutter/merger, and FFprobe inspector.**

[![Platform](https://img.shields.io/badge/Platform-Android%20(arm64--v8a)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![FFmpeg Kit](https://img.shields.io/badge/Engine-FFmpeg%20Kit-007808?style=for-the-badge&logo=ffmpeg&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Built With](https://img.shields.io/badge/IDE-Code%20on%20the%20Go-1E88E5?style=for-the-badge)](https://github.com/unseenphoton/MKV-Studio-Ultimate)

[![Latest Release](https://img.shields.io/github/v/release/unseenphoton/MKV-Studio-Ultimate?style=for-the-badge&color=FF6F00&label=Release)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Downloads](https://img.shields.io/github/downloads/unseenphoton/MKV-Studio-Ultimate/total?style=for-the-badge&color=00ACC1&label=APK%20Downloads)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Repo Size](https://img.shields.io/github/repo-size/unseenphoton/MKV-Studio-Ultimate?style=for-the-badge&color=5C6BC0)](https://github.com/unseenphoton/MKV-Studio-Ultimate)

[⬇️ Download APK (`1.12.17`)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) · [🐛 Report Issue](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) · [💡 Request Feature](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues)

</div>

---


### 🚀 What\'s new in 1.12.17 — Made for Every Screen, Every File

> 📱 **Phone or tablet, portrait or landscape** — MKV Studio Ultimate adapts beautifully: centred layouts, zoomed-out landscape density so you see more at once, and touch-friendly controls everywhere.  
> ✨ **Modern Glass UI** — frosted translucent cards, 24 accents + custom hue/saturation/brightness, Dynamic Colour, true-black AMOLED, animated tabs, haptics, and a random splash on every launch.  
> 🎬 **Any file in, any edit out** — mux/tag/split/extract/merge any video, audio, subtitle, image, font, or data file (single, grouped, or full queue) with modern FFmpeg under the hood. Standalone SRT is repaired on import and **stays SRT** in MKV output.  
> ⚡ **Copy stays copy** — no video re-encode unless you change codec or use crop/mirror, original FPS preserved, fastest available encoder on this build.

## ✨ What You Can Do

| Feature Area | Key Capabilities |
| :--- | :--- |
| **🎛️ Mux** | Load multiple source files, reorder tracks, toggle flags (`Default`, `Forced`, `HI / SDH`, `Commentary`, `Original`, `Visual Imp.`, `Descriptions`), pick languages/dialects, set per-track codecs or `copy`, adjust delay/pitch/stretch/video geometry, and preview the `ffmpeg` command. |
| **🏷️ Tags** | Edit **General**, **Cast & Crew**, and **Series & IDs** metadata, optionally wipe old tags, update per-stream tags, and add/edit custom `global` or stream-targeted tags. |
| **📦 Batch** | Queue multiple episodes, filter optional audio (`jpn`) and subtitle (`eng`) language codes, pick an output folder, and run batch multiplexing with live percentage progress. |
| **🖼️ Attach** | Add or remove cover/album art and attachments/fonts, toggle cover art status, strip existing attachments, and embed Matroska attachments, `attached_pic`, or Ogg cover tags. |
| **📑 Chapters** | Add, reorder, auto-generate, import, export, and inject chapters into media files. |
| **✂️ Tools** | Split/cut segments (`HH:MM:SS`) with optional frame-accurate re-encoding, extract single/multiple tracks or a **Combined MKV**, merge/append loaded files, and save via folder picker or `Downloads/MKVStudio`. |
| **🔍 MediaInfo & Logs** | Inspect streams, formats, and chapters via **FFprobe** (formatted view or **Raw JSON**), retain session state, copy/export task logs, and switch between **System**, **Light**, **Dark**, and **AMOLED** themes. |

---

## 📸 App Showcase

| Multiplexing (`Mux`) | Split, Extract & Merge (`Tools`) | MediaInfo & Theme (`MediaInfo`) |
| :---: | :---: | :---: |
| ![Mux Screen](screenshots/mux.png) | ![Tools Screen](screenshots/tools.png) | ![MediaInfo Screen](screenshots/inspect.png) |

---

## 📥 Installation (`arm64-v8a` Only)

1. Open [**Releases**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) and download **`MKV Studio_1.12.17`**
2. Allow **Install from unknown apps** when prompted by Android and install the app.
3. Grant media/storage permissions when asked.

> ⚠️ **Architecture Note:** This build targets **`arm64-v8a` (64-bit ARM Android)** only.

---

<details>
<summary><strong>📂 Project Structure (Click to Expand)</strong></summary>

```text
MKV-Studio-Ultimate/
├── screenshots/
│   ├── banner.png
│   ├── mux.png
│   ├── tools.png
│   └── inspect.png
├── MainActivity.kt
├── MkvStudioViewModel.kt
├── MkvModels.kt
├── MkvCommands.kt
├── MkvProbes.kt
├── Theme.kt
├── LanguageDropdown.kt
├── UriPermissions.kt
├── MuxTab.kt
├── MetaCreditsTab.kt
├── MetaStreamCustomTab.kt
├── BatchAttachTab.kt
├── ChaptersTab.kt
├── ToolsSplitExtractTab.kt
└── ToolsInspectTab.kt

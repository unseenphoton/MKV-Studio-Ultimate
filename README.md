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

<br/>

[⬇️ **Download APK (`v1.20.2701`)**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) · [✨ **What's New**](#-whats-new-in-v1202701) · [🐛 **Report Issue**](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) · [💡 **Request Feature**](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues)

</div>

---

## ✨ What's New in `v1.20.2701`

> **Stable Long-Term Release** · `versionName`: **`1.20.2701`** · `versionCode`: **`2701`**

- 🔄 **Fixed In-App Update Checker** — Switched to the official GitHub Releases REST API (`api.github.com`) with 4-part version comparison (`1.20.2701`) and graceful `404` handling.
- 🧊 **Enhanced Modern Glass UI** — Upgraded `GlassCard` with a diagonal frosted sheen gradient, refined translucency for better readability, and a crisp multi-stop accent hairline border.
- 🎨 **4 New Curated Accent Themes** — Added **Ocean**, **Lavender**, **Sunset**, and **Neon Mint** alongside all existing presets, dynamic wallpaper colors, and custom HSV picker.
- ℹ️ **About & Features Showcase** — Access logo, version & channel info, GitHub / Releases / Developer links, and the full feature list from the `ⓘ` button in the top bar.
- 📱 **Compact Phone Portrait Mode** — Tuned density scaling and tighter `52 dp` top bar for real phones (`<450 dp`) while keeping the spacious tablet layout intact.

<details>
<summary><strong>📜 Previous Release Notes (v1.12.17)</strong></summary>

- Universal imports: standalone subtitles/audio and other files route to tracks or attachments automatically; nothing is silently dropped.
- Standalone SRT is repaired on import (BOM/encoding/timestamps/cues) and stays SRT in MKV output; MP4 uses `mov_text` automatically.
- No video re-encode unless the target codec is changed or crop/mirror is used; original frame rate is preserved on re-encodes.
- Website-style language picker with type-to-replace search, scrollable results, pinned/recent/common groups.
- Drag-to-reorder tracks/chapters, swipe/handle delete with confirmation, per-file queue removal, and long-press icon tooltips.
- Premium UI polish, optional Modern Glass style, random icon/wordmark splash, improved phone/tablet and landscape layouts.
- Log search/filter, selectable logs, copy selected/all, and filtered export.

</details>

---

## 🚀 Feature Overview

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

1. Open [**Releases**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) and download the **`v1.20.2701`** APK (e.g., `MKV Studio_1.20.2701.apk`).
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
└── app/src/main/java/com/rahul/mkvstudioapp/
    ├── MainActivity.kt
    ├── MkvStudioViewModel.kt
    ├── MkvModels.kt
    ├── MkvCommands.kt
    ├── MkvProbes.kt
    ├── AboutSheet.kt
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
```

</details>

---

<div align="center">

<sub>Built with Kotlin, Jetpack Compose & FFmpeg Kit · Maintained by <a href="https://github.com/unseenphoton">@unseenphoton</a></sub>

</div>

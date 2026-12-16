<div align="center">

![MKV Studio Ultimate Banner](screenshots/banner.png)

# 🎬 MKV Studio Ultimate

### 🚀 The Android media studio that does it all — mux, tag, split, extract, merge & inspect, with modern FFmpeg in your pocket.

**Multiplex anything · Edit every track · Repair subtitles · Batch process · Customise your look**

[![Platform](https://img.shields.io/badge/Platform-Android%20(arm64--v8a)-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Kotlin](https://img.shields.io/badge/Language-Kotlin-7F52FF?style=for-the-badge&logo=kotlin&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Jetpack Compose](https://img.shields.io/badge/UI-Jetpack%20Compose-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![FFmpeg Kit](https://img.shields.io/badge/Engine-FFmpeg%20Kit%20n7.1.5-007808?style=for-the-badge&logo=ffmpeg&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Built With](https://img.shields.io/badge/Built%20With-Code%20on%20the%20Go-1E88E5?style=for-the-badge)](https://github.com/unseenphoton/MKV-Studio-Ultimate)

[![Latest Release](https://img.shields.io/github/v/release/unseenphoton/MKV-Studio-Ultimate?style=for-the-badge&color=FF6F00&label=Release)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Downloads](https://img.shields.io/github/downloads/unseenphoton/MKV-Studio-Ultimate/total?style=for-the-badge&color=00ACC1&label=APK%20Downloads)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)
[![Version](https://img.shields.io/badge/Version-1.12.17-blue?style=for-the-badge)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases/tag/v1.12.17)

[**⬇️ Download APK (`1.12.17`)**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases/tag/v1.12.17) · [🐛 Report Issue](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) · [💡 Request Feature](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues)

> 📱 **Phone or tablet. Portrait or landscape. One app, every screen.**  
> Rotate freely — layouts adapt, density zooms out in landscape so you see more at once, and nothing stretches or squashes.  
> ✨ **Make it yours** — Modern Glass or Classic, 24 accent presets + full custom colour, Dynamic Wallpaper colour, true-black AMOLED, animated tabs, haptics, and a random splash on every launch.  
> 🎬 **Any file in. Any edit you want. Any track out.** — video, audio, subtitles, images, fonts, and data files flow through import → mux → extract with zero forced re-encodes.

</div>

---

## ✨ Feature Tour — Everything, Everywhere

### 🎛️ Mux — Multiplex Like a Pro, Copy Like a Purist

* **Universal import:** load any combination of video, audio, standalone subtitles (`.srt` / `.ass` / `.ssa` / `.vtt`), images, fonts, and data files — single, grouped, or full queue. Nothing is silently dropped.
* **No-re-encode guarantee:** video re-encodes **only** when you change the target codec or enable crop/mirror. Language, titles, flags, delays, and metadata stay stream-copy — with a live **`Copy (no re-encode)` / `Re-encode`** badge on every track.
* **Original FPS preserved** on every re-encode (passthrough timestamps / explicit fps pin) — no more silent 30 fps flattening.
* **Fastest encoder wins:** hardware MediaCodec / OpenH264 first on this FFmpeg build (no libx264/libx265), VP9/AV1 realtime presets as fallback.
* Per-track control: selection (**All / None / Invert**), titles, custom IDs, handler names, languages/dialects (~150 searchable), dispositions (`Default`, `Forced`, `Original`, `Commentary`, `HI / SDH`, `Visual Imp.`, `Descriptions`), delay (ms), pitch (semitones), stretch, mirror/crop, aspect/dimensions/rotation/stereo, per-track codecs — plus a live `ffmpeg` command preview.
* **Queue management:** remove any source file (and its tracks) with ×, delete tracks by trash button or **swipe the handle sideways** (always confirmed), drag to reorder with live lift/slide + haptics, or nudge with ↑/↓.

### 🌍 Language Picker — Website-Style, Truly Searchable

* Tap and type — the old language is **fully replaced at any cursor position**; results filter live, ranked by label, dialect, category, or code (`hin`, `eng-us`, `jpn`, `Indian English`…).
* Browse everything in a smooth scrollable list, grouped **Default → Pinned ★ → Recent 🕘 → Common → All languages**.
* Pin your favourites (persisted), recently used languages surface automatically, custom codes still work — no more eaten letters, even for accented long-press input.

### 🏷️ Tags — Metadata, Fully Editable

* **General**, **Cast & Crew**, and **Series & IDs** fields; wipe-old-tags toggle; per-stream tags (title/language/handler/flags); custom `global` or stream-targeted tags.
* **More Info is fully editable** (target/key/value inline, Save/Cancel) — and every field in the app has a consistent **× clear button** that blanks it in one tap.

### 📦 Batch — Episode Processor, Queue-Safe

* Queue any files (including audio-only and subtitle-only batches), see the queue with filenames, remove items or **Clear Queue**, filter kept audio/subtitle languages, pick an output folder, and run with live percentage progress.
* Clearing or editing the queue mid-scan is crash-safe — stale results are dropped by generation guards instead of resurrecting deleted files.

### 🖼️ Attach — Cover Art, Fonts & Files

* Add/remove cover/album art and attachments/fonts, toggle cover status, strip existing attachments, and embed Matroska attachments, `attached_pic`, or Ogg cover tags.
* Subtitle files added here become **real subtitle tracks** (not ignored attachments) — and play everywhere.

### 📑 Chapters — Editor & Generator

* Add, drag-reorder, swipe-delete (confirmed), **Sort by Start**, **Reverse**, auto-generate by interval/count, import (FFMetadata/OGM/text formats), export, and inject into media.
* Stable identities throughout — reordering, deleting, and editing never lose your place.

### ✂️ Tools — Split, Cut, Extract & Merge Anything

* Cut any segment (`HH:MM:SS`) with stream-copy or frame-accurate re-encoding at the **original FPS**, with chapter preservation.
* Extract **single tracks, groups, or all tracks** — individual files or a **Combined MKV** — across audio, video, subtitle, image, and data formats.
* Append-merge loaded files in order; save via folder picker or `Downloads/MKVStudio`.
* One unreadable input no longer kills the job: mux retries without it and logs exactly what was skipped.

### 🔍 MediaInfo & Logs — Inspect Everything, Read Everything

* FFprobe inspection of streams, formats, and chapters (formatted view or **Raw JSON**), session persistence, and per-file More Info editing.
* **Task Logs supercharged:** search box + **All / Success / Failed** filters with live counts, **selectable log text** (long-press & drag), **Copy Selected / Copy All**, **Export Filtered** to file, auto-export toggle, and full copy/export/clear controls.

### 🎨 Appearance — Your Studio, Your Look

* **System / Light / Dark / AMOLED** (true-black surfaces that switch OLED pixels fully off).
* **Dynamic Colour** from your wallpaper, or **Accent Color**: 24 presets (Blue → Jade) plus **Custom** with hue + saturation + brightness sliders — persisted.
* **Modern Glass** (opt-in): frosted translucent cards with a soft accent sheen — or Classic solid surfaces. One toggle, zero behaviour change.
* Refined premium typography, animated icon tabs, haptic feedback, long-press icon tooltips (Windows-hover style), and a **random splash** on every launch (icon or wordmark, always theme-aware).

### 📱📲 Phone & Tablet, Portrait & Landscape

* Centred, capped content width on tablets (840dp) so cards never stretch edge-to-edge; full-width comfort on phones.
* Landscape zooms out density (tighter padding) so more tracks/tags/tools fit at once — rotate mid-task without losing your place.
* Keyboard-aware pickers that open **above** the keyboard, touch-friendly targets, and dialogs that confirm every destructive swipe.

---

## 🧭 Quick Start

1. **Add File(s)** (`Mux`) — pick any mix of media/subtitle/audio files. Everything routes itself: tracks for streams, attachments for files.
2. **Arrange & configure** tracks (drag, flags, languages, codecs — badge tells you Copy vs Re-encode).
3. **Tags / Chapters / Attach** as needed.
4. Preview the command (⌨️), tap **Start Multiplexing**, and save the output.
5. Need pieces instead? **Tools** to cut/extract/merge; **Batch** for episode queues; **MediaInfo** to inspect and read logs.

> 💡 **Subtitle tip:** standalone `.srt` files are repaired on import (BOM/encoding/timestamps/cues) and **stay SRT** in MKV output; MP4/MOV output auto-converts to `mov_text` (a container rule). Re-import older queued files once so they pick up the repair.

---

## 📥 Installation (`arm64-v8a` Only)

1. Open [**Releases**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) and download **`MKV Studio_1.12.17`**
2. Ensure the file ends with **`.apk`** (`MKV Studio_1.12.17.apk`), allow **Install from unknown apps** if prompted, and install over the previous build.
3. Grant media/storage permissions when asked, then launch **MKV Studio Ultimate**.

> ⚠️ **Architecture Note:** This build targets **`arm64-v8a` (64-bit ARM Android)** only and may not install on 32-bit, `x86`, or `x86_64` devices.

---

## 🛠️ Tech Stack

| Layer | Choice |
| :--- | :--- |
| Language / UI | Kotlin · Jetpack Compose (Material 3) |
| Media engine | FFmpegKit (FFmpeg n7.1.5) + FFprobeKit |
| Min SDK / Target | 24 / 35 |
| Application ID | `com.rahul.mkvstudioapp` |

---

<details>
<summary><strong>📂 Project Structure (Click to Expand)</strong></summary>

```text
MKV-Studio-Ultimate/
├── app/
│   ├── build.gradle.kts          # versionCode 166 · versionName 1.12.17
│   ├── libs/                     # ffmpeg-kit AAR
│   └── src/main/
│       ├── AndroidManifest.xml
│       ├── res/values/            # app_name = MKV Studio Ultimate
│       └── java/com/rahul/mkvstudioapp/
│           ├── MainActivity.kt          # app shell, splash, tabs, logs sheet
│           ├── MkvStudioViewModel.kt    # state, persistence, queue safety
│           ├── MkvModels.kt             # tracks, chapters, metadata models
│           ├── MkvCommands.kt           # ffmpeg command builders + encoders
│           ├── MkvProbes.kt             # ffprobe, imports, subtitle repair
│           ├── Theme.kt                 # themes, accents, glass, splash support
│           ├── LanguageDropdown.kt      # searchable language picker
│           ├── MuxTab.kt                # multiplex UI (drag/swipe/queue)
│           ├── MetaCreditsTab.kt        # Tags + More Info editor
│           ├── MetaStreamCustomTab.kt   # stream/custom tags
│           ├── BatchAttachTab.kt        # Batch queue + Attachments
│           ├── ChaptersTab.kt           # chapter editor/generator
│           ├── ToolsSplitExtractTab.kt  # split / extract / merge tools
│           ├── ToolsInspectTab.kt       # MediaInfo inspector
│           └── UriPermissions.kt
├── CHANGELOG.md
└── README.md
```

</details>

---

<div align="center">

**🎬 MKV Studio Ultimate `1.12.17` — Mux it. Tag it. Split it. Ship it. ✨**

[⬇️ Download Latest Release](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases/tag/v1.12.17) · [🐛 Report Issue](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) · [💡 Request Feature](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues)

</div>

<div align="center">

![MKV Studio Ultimate Banner](screenshots/banner.png)

# 🎬 MKV Studio Ultimate

**An Android media multiplexing, metadata & chapter editor, batch episode processor, stream extractor, cutter/merger, and FFprobe inspector built with Kotlin, Jetpack Compose, and FFmpeg Kit.**

[![Platform](https://img.shields.io/badge/Platform-Android-3DDC84?style=for-the-badge&logo=android&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![UI](https://img.shields.io/badge/UI-Jetpack%20Compose%20%2F%20M3-4285F4?style=for-the-badge&logo=jetpackcompose&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Engine](https://img.shields.io/badge/Engine-FFmpegKit%20%26%20FFprobe-007808?style=for-the-badge&logo=ffmpeg&logoColor=white)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![IDE](https://img.shields.io/badge/Built%20With-Code%20on%20the%20Go-1E88E5?style=for-the-badge)](https://github.com/unseenphoton/MKV-Studio-Ultimate)
[![Latest Release](https://img.shields.io/github/v/release/unseenphoton/MKV-Studio-Ultimate?style=for-the-badge&color=FF6F00)](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases)

[Download APK](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) · [Report a Bug](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) · [Request a Feature](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues)

</div>

---

## ✨ Overview

**MKV Studio Ultimate** (`com.rahul.mkvstudioapp`) is a mobile-built Android media workstation created in **Code on the Go**. Using **Jetpack Compose (Material 3)**, **AndroidViewModel** session persistence, **Storage Access Framework (SAF)** URI helpers, and **FFmpeg Kit (`FFmpegKit` / `FFprobeKit`)**, it lets you probe container internals, multiplex streams, edit global and custom tags, manage chapters and cover art/fonts, batch-process episodes, cut/extract/merge media, and export task logs directly on your phone.

---

## 🚀 Key Features

### 1. Track Multiplexing (`Mux`)
- **Multi-File Source Loading & Track Management:** Add multiple source files, inspect discovered video/audio/subtitle/data tracks across source indices, select/deselect tracks, and reorder tracks up or down.
- **Stream Flags & Disposition:** Toggle **Default** (exclusive per track type), **Forced**, **Original**, **Commentary**, **HI / SDH**, **Visual Imp.**, and **Descriptions**.
- **Searchable Language & Dialect Picker:** Includes presets across Indic, Dravidian, English, East/Southeast Asian, European, Middle Eastern, and African languages/dialects, plus custom language code entry (`und` default).
- **Per-Track Codec, Delay, Pitch & Video Geometry:** Choose stream `copy` or re-encode codecs (`libx264`, `libx265`, `libvpx-vp9`, `aac`, `libopus`, `ac3`, `eac3`, `flac`, `libmp3lame`, `srt`, `ass`, `webvtt`, `mov_text`), apply delay (`ms`), audio pitch shifting (semitones), stream stretch factor, video mirroring (`None`, `Horizontal`, `Vertical`, `Both`), cropping (`W:H:X:Y`), aspect ratio (`16:9`, `4:3`, `2.39:1`), display dimensions, rotation (`0°`, `90°`, `180°`, `270°`), and stereo mode.
- **Containers, Toggles & Live CLI Preview:** Export to `.mkv`, `.mp4`, `.webm`, `.mov`, `.ts`, `.mka`, `.m4a`, `.ogg`, `.opus`, or `.flac`, toggle chapters/tag wiping/attachment stripping, and inspect the generated `ffmpeg` command.

### 2. Metadata & Stream Tags (`Tags`)
- **Organized Tag Editors:** Edit **General** tags (`Title`, `Artist`, `Album`, `Album Artist`, `Genre`, `Year / Date`, `Description`, `Comment` plus optional tag wiping), **Cast & Crew** (`Director`, `Producer`, `Composer`, `Writer / Lyricist`, `Actor / Lead Cast`, `Copyright`, `License`), and **Series & IDs** (`TV Show / Series`, `Season #`, `Episode ID`, `Track #`, `Disc #`, `Publisher`, `ISRC / Catalog ID`, `Encoder`, `Muxing App`).
- **Stream & Custom Tags:** Update per-stream titles, IDs, languages, handler names, and default/forced flags, or add/edit/delete custom key-value tags targeted at `global` or specific stream selectors (`v:0`, `a:0`, `s:0`).

### 3. Batch Episode Processor (`Batch`)
- **Multi-Episode Queue:** Select multiple media files at once, filter optional audio and subtitle language codes (such as `jpn` and `eng`), pick a destination folder via SAF, and batch-mux episodes with real-time progress percentage and per-item status notes.

### 4. Attachments & Cover Art (`Attach`)
- **Cover Art, Thumbnails & Fonts:** Import and normalize cover/album art images or attach general files/fonts (`.ttf`, `.otf`, images, etc.), mark/unmark cover art, strip existing attachments, and embed Matroska attachments, MP4/MOV/M4A `attached_pic` streams, or Ogg/Opus `METADATA_BLOCK_PICTURE` tags.

### 5. Chapter Editor & Generator (`Chapters`)
- **Create, Generate, Import & Export:** Add chapters manually, auto-generate chapters by interval (minutes) and count, reorder or edit start/end timestamps and titles, import chapters from text/FFMETADATA/OGM/timestamp files, export FFMETADATA, or inject chapters directly into the primary media file.

### 6. Split, Extract & Merge Tools (`Tools`)
- **Split / Cut Media:** Cut segments between `Start` and `End` (`HH:MM:SS`) times with optional frame-accurate re-encoding and chapter retention (`.mkv`, `.mp4`, `.webm`).
- **Track & Stream Extraction:** Extract single tracks, multiple individual tracks, or bundle multiple selected tracks into a **Combined MKV**. Supports raw/codec copy as well as `AAC`, `M4A`, `EAC3`, `FLAC`, `Opus`, `MP3`, `SRT`, `ASS`, `VTT`, bitmap subtitles (`SUP`/`SUB`/`MKS`), cover/image frames, and data streams.
- **Merge / Append & Quick Downloads:** Append multiple loaded source files in sequence into `.mkv` or `.mp4`, and save recent outputs either via folder picker or directly into `Downloads/MKVStudio`.

### 7. MediaInfo Inspector, Task Logs & Expressive Theme (`MediaInfo` & Top Bar)
- **FFprobe Inspection:** View structured MediaInfo summaries or **Raw JSON** (`format`, `streams`, `chapters`, `private_data`) for any loaded source file, with one-tap copy.
- **Persistent Session & Task Logs:** Automatically saves session state and task logs across app restarts/backgrounding, supports optional auto-log file writing, clipboard log copying, and `.txt` log export.
- **Material 3 Theme & Colors:** Supports **System**, **Light**, **Dark**, and **AMOLED** modes, Android **Dynamic Color**, curated accent swatches, and a `0°–360°` custom hue slider.

---

## 📥 Installation

1. Go to the [**Releases**](https://github.com/unseenphoton/MKV-Studio-Ultimate/releases) tab and download the latest APK.
2. Enable **Install from unknown apps** if prompted by Android, install the APK, and open **MKV Studio Ultimate**.
3. Grant media/storage permissions when prompted so files can be read from storage and saved to your chosen folder or `Downloads/MKVStudio`.

---

## 🛠️ Built With

- **Language & UI:** Kotlin, Jetpack Compose, Material 3 (`ExpressiveShapes`, dynamic/AMOLED schemes)
- **Media Engine:** FFmpeg Kit (`FFmpegKit`, `FFprobeKit`) & Android `MediaStore` / SAF
- **IDE:** [Code on the Go](https://github.com/AndroidIDEOfficial/CodeOnTheGo)

---

## 🗺️ Roadmap

- [x] Core Jetpack Compose UI, ViewModel state persistence, and Material 3 theme engine
- [x] Multiplexing, metadata/custom tags, batch queue, attachments/cover art, and chapter tools
- [x] Split/cut, individual/combined track extraction, media append, and FFprobe MediaInfo/JSON inspection
- [ ] Publish first APK release (`v1.0.0`) and add additional batch presets

---

## 🤝 Contributing & Feedback

Found a bug or want to suggest an improvement? Open an issue on the [**Issues**](https://github.com/unseenphoton/MKV-Studio-Ultimate/issues) tab!

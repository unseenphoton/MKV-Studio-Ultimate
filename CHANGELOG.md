# Changelog

## 1.20 (stable, long-term)

### Added
- **About section** (ⓘ in the top bar): professional app identity with logo, name, version & channel, GitHub / Releases / Developer links.
- **Features section** in About: full highlight of every capability (muxing, tags, split/cut, extraction, chapters, attachments, smart encoding, safe queue, premium UI, multilingual).
- **In-app update checker**: silently checks GitHub's latest release on open; shows a "New version available" card with a direct link when a newer version exists, plus retry/re-check controls.

### Changed
- **Phone portrait compact mode (major)**: compact detection widened to <450 dp so common phones actually trigger it; ~15% density scaling on phones (text stays readable, spacing shrinks), tighter list/card paddings, and a 52 dp top app bar. Tablet layout unchanged.
- Version bumped to **1.20 (versionCode 198)** — stable long-term update.

### Fixed
- Previous build errors from the density-scaling implementation (interface-based `Density` from `androidx.compose.ui.unit`).
- Adaptive launcher-icon crash risk in the About sheet (safe branded fallback instead of `painterResource`).

---

## 1.12.17

### Added
- Universal file import routing for media, standalone subtitles, standalone audio, and other files via tracks or attachments.
- SRT repair on import (encoding/BOM, timestamp normalization, cue renumbering) while keeping SRT as SRT in MKV output.
- Pinned/recent/common language groups in the searchable language picker.
- Long-press drag reorder, swipe/handle delete confirmation, per-source queue removal, batch queue item removal/clear queue.
- Log search, status filters, selectable log text, copy selected/all, and filtered log export.
- Optional Modern Glass appearance, premium typography, animated tab indicators, haptics, and random splash variants.
- Improved tablet/landscape content sizing and density.

### Changed
- App display name updated to **MKV Studio Ultimate**.
- Video is not re-encoded unless the user changes codec or uses crop/mirror filters.
- Re-encodes preserve the original frame rate instead of defaulting to 30 fps.
- Fastest available encoder selection for builds without libx264/libx265.

### Fixed
- Standalone `.srt` files failing import/mux due to strict demuxer rejection.
- Language picker cursor/type-to-replace behavior and letters being eaten during search.
- Clear-queue crashes/races from asynchronous import callbacks and stale indices.
- Scroll blocking from card/header gesture detectors.
- Dead move up/down buttons and missing long-press icon tooltips.
- Multi-file import filename collisions and one failed file blocking the batch UI.

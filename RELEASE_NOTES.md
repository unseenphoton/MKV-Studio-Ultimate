# MKV Studio Ultimate v1.12.17

## Highlights
- Universal import for video, audio, subtitles, and attachments — standalone `.srt` now imports, repairs, and muxes correctly (stays SRT in MKV).
- No forced video re-encode: stream copy stays copy unless you change codec or use crop/mirror; original FPS is preserved on re-encodes.
- Faster encodes on this FFmpeg build (no libx264/libx265): fastest available encoder with realtime/fast presets.
- Website-style language picker: type to replace/search, scroll everything, pinned + recent + common languages.
- Queue controls everywhere: remove one source/track/batch item, swipe/handle delete with confirmation, drag-to-reorder.
- Premium feel: refined type, animated tabs, haptics, random splash, optional Modern Glass, long-press icon tooltips.
- Logs: search/filter, select partial text, copy selected/all, export filtered logs.
- Better phone/tablet/landscape layouts.

## Fixed
- Standalone SRT “Invalid data” failures killing whole muxes.
- Language-search letters disappearing.
- Clear-queue crashes and stale async import results.
- Scroll dead zones caused by card gesture detectors.
- Dead move up/down buttons.

## Install
Download the arm64-v8a APK below, allow installs from unknown apps if prompted, and install over the previous build.

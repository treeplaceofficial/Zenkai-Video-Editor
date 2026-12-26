# Zenkai Video Editor

Professional mobile video editing studio for Android — part of the **Zenkai** ecosystem alongside [Zenkai Screen Recorder](https://github.com/treeplaceofficial/Zenkai).

> **Current Version:** `0.1.0-alpha.1` (Stage 1–2 Foundation Release)
> Version `1.0.0` is reserved until 90%+ of the master specification features are implemented, tested on real Android devices, and stable.

## Core Principles

- **Mobile-first** — designed specifically for touch workflows on Android smartphones.
- **Offline-first** — full local editing without mandatory accounts, subscriptions, or cloud uploads.
- **Non-destructive editing** — original media files are never modified; projects store edit state and media references.
- **Maximum quality** — final export always renders from original source media, never proxies, with post-export integrity verification.
- **Adaptive performance** — real hardware capability probing (`MediaCodecList`, RAM, storage, thermal state) rather than guessing by SoC name.
- **Privacy by default** — zero ads, zero hidden analytics, zero telemetry, zero background media uploads.

## Implemented in v0.1.0-alpha.1

- **Multi-module Gradle architecture** (`app`, `core:project`, `core:timeline`, `core:media`, `core:ingest`, `core:decode`, `core:preview`, `core:render`, `core:recovery`, `platform:android`, `integrations:zenkai-ecosystem`).
- **Non-destructive Project Core** (`:core:project`) — versioned JSON schema, immutable state, media asset registry, relink tracking.
- **Multi-track Timeline Engine** (`:core:timeline`) — unlimited tracks (`VIDEO`, `AUDIO`, `IMAGE`, `TEXT`, `GRAPHICS`, `EFFECTS`, `ADJUSTMENT`), trim, split, move, delete, ripple delete, magnetic snapping, markers, keyframes, and full Undo/Redo command history.
- **Atomic Storage & Crash Recovery** (`:core:recovery`) — atomic temp-file writes, autosave snapshots, recovery detection, project integrity validation.
- **Non-destructive Media Ingest** (`:core:ingest`, `:core:media`) — imports via Android `Content URI` / `MediaStore`, probes container/video/audio/color metadata without touching source files.
- **Device Capability Profiler & Thermal Monitor** (`:platform:android`) — real `MediaCodecList` hardware/software codec probing (H.264, H.265/HEVC, AV1, VP9), 10-bit/HDR capability check, RAM/storage/thermal status reporting.
- **Timeline Preview Engine** (`:core:preview`) — Media3 ExoPlayer-backed playback of edited timeline segments with `Auto` / `Smooth` / `Sharp` preview modes.
- **Render & Export Engine** (`:core:render`) — Media3 Transformer hardware export from original sources (720p / 1080p / 1440p / 4K, H.264 / H.265, bitrate & FPS selection) with post-export container/duration/track verification before publishing to `MediaStore`.
- **Zenkai Ecosystem Integration** (`:integrations:zenkai-ecosystem`) — receives recordings directly via `ACTION_EDIT` / `ACTION_SEND` (`Content URI`) from Zenkai Screen Recorder or any Android app without hard coupling.

## Building

```bash
./gradlew test testDebugUnitTest
./gradlew :app:assembleDebug
```

## Documentation

- [Architecture Overview](docs/architecture/OVERVIEW.md)
- [ADR-001: Modular Architecture](docs/decisions/ADR-001-modular-architecture.md)
- [ADR-002: Hybrid Media Pipeline](docs/decisions/ADR-002-hybrid-media-pipeline.md)
- [ADR-003: Non-destructive Project Format](docs/decisions/ADR-003-nondestructive-project-format.md)
- [ADR-004: Zenkai Ecosystem Handoff](docs/decisions/ADR-004-zenkai-ecosystem-handoff.md)

## License

GNU General Public License v3.0 — see [LICENSE](LICENSE).

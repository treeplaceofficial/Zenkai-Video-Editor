# ZENKAI VIDEO EDITOR — Master Specification

- **Version:** 0.1
- **Date:** 2026-12-26
- **Platform:** Android
- **Status:** Base Product Specification
- **Product Type:** Professional Mobile Video Editing Studio
- **Ecosystem:** Zenkai (independent companion to [Zenkai Screen Recorder](https://github.com/treeplaceofficial/Zenkai))

## 1. Core Principles

1. **Mobile-first** — designed primarily for Android smartphones.
2. **Offline-first** — core editing works completely offline.
3. **Maximum Quality** — final export prioritizes source fidelity and always renders from original media.
4. **Non-destructive Editing** — original files are never modified.
5. **Modular Architecture** — independent, extensible modules with clear interfaces.
6. **Adaptive Performance** — real hardware capability probing rather than guessing by SoC name.
7. **AI Creative Studio** — local-first and optional opt-in cloud AI tools.
8. **Professional Workflow** — deep control without an overloaded phone UI.

## 2. Release Policy

- Pre-1.0 versions (`0.1.0-alpha.1`, `0.2.0`, etc.) track incremental milestones across Stages 1–8.
- **Version `1.0.0`** will only be released once **90%+ of all specification features** are implemented, verified on real Android hardware, and stable.

## 3. Development Stages

1. **Stage 1 — Research & Foundation:** Android API & codec analysis, multi-module architecture, ADRs, project model, device capability profiler. *(Implemented in `0.1.0-alpha.1`)*
2. **Stage 2 — Core Engine:** Project Core, Media Import, Timeline Engine, Preview Engine, Basic Render Engine, Autosave & Crash Recovery. *(Implemented in `0.1.0-alpha.1`)*
3. **Stage 3 — Full Editing:** Multi-track compositing, text, music, transitions, 2D transforms, basic GPU effects.
4. **Stage 4 — Mobile Performance Engine:** Smart Proxy Manager, segmented Cache Manager, Adaptive Preview, Thermal & Memory Controllers, Dynamic Timeline Scheduler.
5. **Stage 5 — Professional Studios:** Color Science (RGB Curves, HSL, Wheels, LUTs, Scopes, HDR10), Audio Production (Oboe multitrack mixer, EQ, Compressor, Limiter, LUFS, Stems), VFX & Animation Studio (Keyframes, Bezier Graph Editor, Masks, Rotoscoping, Chroma Key, Node Compositing).
6. **Stage 6 — AI Creative Studio:** Local AI Runtime (ONNX/LiteRT), transcription/subtitles, silence removal, background/object isolation, voice cleanup, opt-in Cloud AI Assistant.
7. **Stage 7 — Professional Compatibility:** Extended containers/codecs (LGPL FFmpeg), OpenTimelineIO/FCPXML/EDL project importers, compatibility reports.
8. **Stage 8 — Stabilization & Release:** Stress/memory/thermal/recovery/audio-sync testing across entry, mid-range, and flagship Android devices, security audit, and `1.0.0` release.

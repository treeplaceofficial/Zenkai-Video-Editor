# ADR-002: Hybrid Media Pipeline

- **Status:** Accepted
- **Date:** 2026-12-26

## Context

No single Android media library covers all requirements of a professional video editor: hardware zero-copy decode/encode, custom multi-layer GPU compositing, wide container/codec support, and reliable final export.

## Decision

Adopt a phased hybrid media pipeline:
1. **Stage 1–2 (v0.1.0):** Use Android `MediaCodec` / `MediaExtractor` for hardware capability probing and frame decoding, paired with **AndroidX Media3 (`ExoPlayer` + `Transformer`)** for reliable hardware-accelerated timeline preview and original-source MP4 export.
2. **Stage 4–5:** Introduce a native C++ (NDK) OpenGL ES 3.2 / Vulkan GPU render graph, Oboe/AAudio multitrack DSP audio engine, and an optional LGPL-only FFmpeg demux/fallback-decode module for intermediate codecs (ProRes, DNxHR, MXF).

## Consequences

- v0.1.0 delivers real, working hardware preview and export on Android 8.0+ (API 26+) immediately.
- All render and preview interfaces (`PreviewEngine`, `RenderEngine`) abstract the underlying backend so native GPU/audio engines can replace or augment Media3 incrementally without breaking `:core:project`, `:core:timeline`, or `:app`.

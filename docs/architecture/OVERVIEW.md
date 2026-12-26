# Architecture Overview

Zenkai Video Editor uses a strict multi-module architecture separating pure domain logic from Android framework APIs and media pipelines.

## Module Graph

```mermaid
flowchart TD
    app[":app (Compose UI & Navigation)"]
    project[":core:project (Pure Kotlin)"]
    timeline[":core:timeline (Pure Kotlin)"]
    recovery[":core:recovery (Pure Kotlin)"]
    media[":core:media (Pure Kotlin)"]
    ingest[":core:ingest (Android)"]
    decode[":core:decode (Android)"]
    preview[":core:preview (Android / Media3)"]
    render[":core:render (Android / Media3)"]
    platform[":platform:android (Device Profiler / Thermal)"]
    zenkai[":integrations:zenkai-ecosystem (Android Intents)"]

    app --> project
    app --> timeline
    app --> media
    app --> ingest
    app --> decode
    app --> preview
    app --> render
    app --> recovery
    app --> platform
    app --> zenkai

    project --> timeline
    project --> media
    recovery --> project
    ingest --> media
    decode --> media
    preview --> project
    preview --> timeline
    render --> project
    render --> timeline
    render --> media
```

## Planned Future Modules

As development progresses through Stages 4–7:
- `:core:proxy` — Smart Proxy Manager
- `:core:cache` — Segmented Thumbnail/Waveform/Frame/Effect Cache Manager
- `:core:audio` — Oboe/AAudio multitrack DSP mixer & loudness metering
- `:core:effects` — Native C++ / OpenGL ES 3.2 (and Vulkan) GPU effects, Color Science, VFX, and Node Compositor
- `:core:ai` — Offline-first ONNX Runtime / LiteRT local AI engine and optional cloud assistant
- `:integrations:project-importers` — OpenTimelineIO (OTIO), FCPXML, EDL, and subtitle importers

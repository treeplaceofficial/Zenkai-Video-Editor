# ADR-001: Multi-Module Architecture

- **Status:** Accepted
- **Date:** 2026-12-26

## Context

Zenkai Video Editor must scale from an initial v0.1.0 editing foundation to a full mobile studio (timeline, color science, audio DSP, VFX, local AI, proxy/cache management) without becoming an unmaintainable monolith.

## Decision

Split the codebase into focused Gradle modules with strict dependency boundaries:
- Pure Kotlin JVM modules (`:core:project`, `:core:timeline`, `:core:media`, `:core:recovery`) have zero Android framework dependencies so core editing math, serialization, Undo/Redo, and atomic crash recovery can be exhaustively verified with fast JVM unit tests.
- Android platform modules (`:core:ingest`, `:core:decode`, `:core:preview`, `:core:render`, `:platform:android`, `:integrations:zenkai-ecosystem`) encapsulate `MediaCodec`, `Media3`, `ContentResolver`, `PowerManager`, and system intents.
- `:app` contains only Compose UI, navigation, state holders, and dependency wiring.

## Consequences

- Fast iteration and high unit-test coverage on core editing invariants.
- Clean seam for introducing native C++ / NDK engines in `:core:effects` and `:core:audio` in later stages without rewriting project or timeline logic.

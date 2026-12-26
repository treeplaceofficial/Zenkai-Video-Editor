# ADR-004: Zenkai Ecosystem Handoff

- **Status:** Accepted
- **Date:** 2026-12-26

## Context

Zenkai Screen Recorder (`com.zenkai.recorder`) and Zenkai Video Editor (`com.zenkai.editor`) must remain independent apps with separate repositories, APKs, and release cycles, while feeling like one cohesive ecosystem.

## Decision

- Use standard Android `ACTION_EDIT`, `ACTION_SEND`, and `ACTION_SEND_MULTIPLE` intents with `video/*` MIME types and `Content URI` read permissions (`FLAG_GRANT_READ_URI_PERMISSION`).
- Do not require modifications to Zenkai Screen Recorder for v0.1.0; users can already send recordings via standard Share / Open With flows.
- Reserve optional Zenkai metadata extras (`com.zenkai.extra.SOURCE_APP`, `com.zenkai.extra.RECORDING_FPS`, `com.zenkai.extra.GAME_TITLE`) for future one-tap "Edit in Zenkai Video Editor" integration.

## Consequences

- Zero coupling between repositories.
- Works immediately with Zenkai Screen Recorder, Android Gallery, and file managers.

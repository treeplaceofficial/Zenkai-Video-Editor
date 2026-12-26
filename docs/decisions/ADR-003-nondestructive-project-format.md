# ADR-003: Non-Destructive Project Format & Atomic Recovery

- **Status:** Accepted
- **Date:** 2026-12-26

## Context

Editing must never modify original recordings or user media, and projects must survive app kills, thermal shutdowns, and storage errors without corruption.

## Decision

- Store projects as versioned, human-inspectable JSON (`schemaVersion = 1`) using `kotlinx.serialization`.
- Reference original media exclusively via `MediaAsset` records storing `Content URI`, display name, duration, resolution, and file size (supporting Relink Media when a source moves).
- Persist project files atomically: write to a temporary file in the same directory, flush, and atomically move over the target file, while maintaining a separate autosave snapshot for crash recovery.

## Consequences

- Original files are never altered.
- Interrupted writes cannot corrupt the last known-good project file.
- Schema migrations can be tested deterministically in JVM unit tests.

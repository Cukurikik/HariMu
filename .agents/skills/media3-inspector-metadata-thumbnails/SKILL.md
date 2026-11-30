---
name: media3-inspector-metadata-thumbnails
description: "Compact skill for Media3 inspector metadata, thumbnail/frame extraction, and container sample inspection without playback."
license: Apache-2.0
metadata:
  author: Shunnek Labs
  version: "1.2"
  target_media3_version: "1.6.1"
  last_reviewed: "2026-11-30"
  keywords:
    - android
    - media3
    - inspector
    - metadata
    - thumbnail
    - frameextractor
    - mediaextractor
---

# Media3 Inspector — Metadata & Thumbnails

## Trigger

Use for metadata reads, thumbnails, frame extraction, and media inspection that should not instantiate ExoPlayer.

## Rules

- There is no `streaming-media-architecture` skill in this repo — do not start from it. This skill stands alone; ownership, preload, and telemetry guidance must come from the task at hand and the in-repo code, not from a prerequisite skill.
- Pin Media3 to `1.6.1` via `gradle/libs.versions.toml` (`media3 = "1.6.1"`); do not hard-code the version in build files.
- Keep Media3 APIs in Android source sets. This repo is a single Android app, not KMP — there is no `commonMain` or multiplatform plugin, so there is no shared layer to expose state upward to.
- Run extraction off main thread.
- Prefer server thumbnails or manifest thumbnail tracks for feeds.
- Close extractor resources.
- Do not decode frames during scroll unless cached and bounded.
- **Version gate — read this before following the inspector APIs:** the `androidx.media3.inspector` module (`MetadataRetriever`, `MediaExtractorCompat`) was introduced in Media3 1.9.0, and `FrameExtractor` moved to the separate `media3-inspector-frame` module (`androidx.media3.inspector.frame.FrameExtractor`) in 1.10.0. **None of these exist at the repo pin 1.6.1 — do not use them as written.** At 1.6.1, use the platform `android.media.MediaMetadataRetriever` / `android.media.MediaExtractor` (this is what HariMu already does in `app/src/main/java/com/harimu/app/core/media/` and `core/design/video/`), or the 1.6.0-era `androidx.media3.exoplayer.MediaExtractorCompat`. The inspector-module rules below apply only after a Media3 upgrade decision (≥1.9.0 for `media3-inspector`, ≥1.10.0 for `media3-inspector-frame`).
- **MUST (Media3 ≥1.9.0 only, not at the repo pin):** read metadata via `androidx.media3.inspector.MetadataRetriever` and `androidx.media3.inspector.MediaExtractorCompat`. The `androidx.media3.exoplayer.*` variants are deprecated in 1.9.0 and removed in 1.11.
- **MUST (Media3 ≥1.10.0 only, not at the repo pin):** extract frames via the `media3-inspector-frame` module (`androidx.media3.inspector.frame.FrameExtractor`). Media3 1.10.0 removed `FrameExtractor` from `media3-inspector`.

## Example

> Not in the repo catalog: `media3-inspector` and `media3-inspector-frame` are **not** in `gradle/libs.versions.toml` and are not dependencies of this repo at Media3 1.6.1. Do not copy the snippet below as-is. Add the entries to the catalog first, and only after a Media3 upgrade to ≥1.9.0 (inspector) / ≥1.10.0 (inspector-frame).

```toml
media3-inspector = { module = "androidx.media3:media3-inspector", version.ref = "media3" }
media3-inspector-frame = { module = "androidx.media3:media3-inspector-frame", version.ref = "media3" }
```

## Related

- `media3-transformer-editing`
- `media3-video-effects-lottie-muxer`

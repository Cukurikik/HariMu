---
name: media3-video-effects-lottie-muxer
description: "Compact skill for Media3 video effects, Lottie effects, muxer/export decisions, and Transformer-adjacent processing boundaries."
license: Apache-2.0
metadata:
  author: Shunnek Labs
  version: "1.0"
  target_media3_version: "1.6.1"
  last_reviewed: "2026-11-30"
  keywords:
    - android
    - media3
    - effect
    - lottie
    - muxer
    - export
---

# Media3 Video Effects — Lottie & Muxer

## Trigger

Use for `media3-effect`, visual processing, overlays, effect export, or muxed output.

> **Scope — Lottie is not a ready-to-run capability in this repo.** No Lottie dependency exists in HariMu (no `lottie` in `gradle/libs.versions.toml`, `app/build.gradle.kts`, or `app/src`). Lottie-dependent parts of this skill (any `LottieOverlay` / `media3-effect-lottie` work) require that dependency to be added first — an adoption decision, not done here. Do not present them as ready-to-run. What *is* ready at the repo pin is `media3-effect` (in the catalog at `1.6.1`); note also that the separate `media3-effect-lottie` module only split out of `media3-effect` in Media3 1.10.0 — at 1.6.1 the class was `androidx.media3.effect.LottieOverlay` inside `media3-effect`.

## Rules

- Start with `media3-transformer-editing` when the task includes export.
- Pin Media3 to `1.6.1` via `gradle/libs.versions.toml` (`media3 = "1.6.1"`); do not hard-code the version in build files.
- Keep effects/export code in Android source sets.
- Separate preview playback from final export; they can have different performance and fidelity constraints.
- Validate input/output container, audio preservation, frame rate, color, and device codec limits.
- If/when a Lottie dependency is added (see Scope note above): keep Lottie asset loading deterministic and bundled or cached.
- Track effect pipeline failures separately from playback failures.

## Example

> Only `media3-effect` is in the repo catalog (`gradle/libs.versions.toml`). `media3-effect-lottie` and `media3-muxer` are **not** in the catalog and are not dependencies of this repo — they have been removed from the example below. Do not copy them as-is; add the entries to the catalog first (at the `1.6.1` pin) if the work genuinely needs them, and for Lottie also add the Lottie dependency first (see Scope note above).

```toml
media3-effect = { module = "androidx.media3:media3-effect", version.ref = "media3" }
```

## Do Not

- Do not apply expensive export effects directly inside Compose state updates.
- Do not assume preview output exactly matches final muxed output without validation.
- Do not mix processing errors into generic player analytics.

## Related

- `media3-transformer-editing`
- `media3-inspector-metadata-thumbnails`

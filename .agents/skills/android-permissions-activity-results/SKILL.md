---
name: "android-permissions-activity-results"
description: "Use modern permission requests, Activity Result APIs, and capability-gated UX in Android flows."
metadata:
  version: "0.1.0"
  category: "product"
  tags: ["android", "permissions", "activity-result", "capabilities"]
  triggers:
    include: ["android permission request flow", "activity result api android", "camera permission in android app", "photo picker or permission android", "permission denied recovery"]
    exclude: ["deeplink back stack only", "release signing only", "room transaction only"]
  test_targets: ["app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt", "app/src/main/java/com/harimu/app/core/design/ToolInputComponents.kt", "app/src/main/AndroidManifest.xml"]
---
# Android Permissions Activity Results

## When To Use
- Use this skill when the request is about: android permission request flow, activity result api android, camera permission in android app.
- Primary outcome: Use modern permission requests, Activity Result APIs, and capability-gated UX in Android flows.
- Read `references/patterns.md` when you need the picker-vs-permission matrix or API-level behavior checklist.
- Read `references/scenarios.md` for photo picker, notification permission, and limited media access examples.
- Handoff skills when the scope expands:
- `android-media-files-sharing`
- `android-testing`

## Boundaries — related skills

- **This skill** owns the *request flow*: choosing the Activity Result contract, modelling the permission state space (granted / denied / permanently denied / limited / one-time / settings recovery), and handling denial and return-from-settings. Start here when the question is "how do we ask, and what happens when the user says no?"
- **`android-permissions-security`** owns the *audit and hardening* of the permission surface: whether an exported component needs a permission at all, custom/signature permissions, Binder caller verification, and URI-grant scoping. Hand off there when the question is "is this permission surface secure?" — not when it is "how do we request it?"
- **`android-media-files-sharing`** owns what happens after a picker returns a URI: FileProvider sharing, chooser flows, and temporary URI grants.

## HariMu surfaces

The app's real permissions are declared in `app/src/main/AndroidManifest.xml`: `RECORD_AUDIO` (voice/screen recording — `VoiceRecorderScreen`, `ScreenRecorderScreen`), `POST_NOTIFICATIONS` (requested from `ToolScreen`), `SYSTEM_ALERT_WINDOW`, and `FOREGROUND_SERVICE` / `FOREGROUND_SERVICE_DATA_SYNC` / `FOREGROUND_SERVICE_MICROPHONE` / `FOREGROUND_SERVICE_MEDIA_PROJECTION` (WorkManager and the recording services). Picker contracts live in `core/design/ToolFileComponents.kt` (`PickVisualMedia` / `OpenDocument` helpers); launchers are created with `rememberLauncherForActivityResult` in the parent composable (see `core/design/ToolInputComponents.kt` and the studio screens). The app follows just-in-time rationale: ask at the point of use, never up front.

## Workflow
1. Start with the capability the user needs, not the permission name: photo picker, document picker, camera capture, or notification opt-in often avoids broader runtime permissions.
2. Choose the right Activity Result contract and keep the launcher in a stable lifecycle owner such as an activity, fragment, or remembered Compose launcher.
3. Model the full permission state space explicitly: granted, denied, permanently denied, limited/selected access, one-time access, and settings-based recovery.
4. Account for API-level differences such as `POST_NOTIFICATIONS` on Android 13+, approximate vs precise location, background location as a separate flow, and Android 14 selected-photos access.
5. Re-check capability on return from settings or picker flows, then validate rotation, process death, and denial recovery instead of assuming the happy path.

## Guardrails
- Treat loading, empty, error, offline, and permission-denied states as first-class UI states.
- Do not launch permission or picker contracts directly from composition without a user action or explicit side effect.
- Prefer the narrowest capability surface available, such as Photo Picker or SAF, over broad storage permissions.
- Keep permission recovery testable: rationale, settings redirect, denied state, and post-return revalidation.

## Anti-Patterns
- Assuming the happy path is enough for product flows.
- Repeatedly re-prompting after denial instead of offering a clear settings or alternate-path recovery.
- Requesting media or storage access when the Photo Picker or document contracts are enough.
- Treating Android 14 selected-photos access as full media-library access.

## Review Focus
- Can the feature use a picker or contract instead of a runtime permission?
- Does the flow handle denial, limited access, and return-from-settings correctly?
- Are permission launches owned by the right lifecycle scope and initiated at the right time?
- Are platform-specific behaviors called out for Android 13+ and Android 14+ where relevant?

## Examples
### Happy path
- Scenario: Find the repo's Activity Result and permission surfaces before proposing a flow change.
- Command: `rg -n "rememberLauncherForActivityResult|RequestPermission|RequestMultiplePermissions|PickVisualMedia|OpenDocument|TakePicture" app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt app/src/main/java/com/harimu/app/core/design/ToolInputComponents.kt`

### Edge case
- Scenario: Review notification and media access paths for API-level-specific behavior.
- Command: `rg -n "POST_NOTIFICATIONS|READ_MEDIA_|READ_EXTERNAL_STORAGE|PickVisualMedia" app/src/main/AndroidManifest.xml app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt`

### Failure recovery
- Scenario: Differentiate permission prompts from media-sharing and testing requests.
- Command: `rg -n "ActivityResultContracts.RequestPermission|ActivityResultContracts.RequestMultiplePermissions" app/src/main/java`

## Done Checklist
- The chosen contract or picker is narrower than a broad permission where possible.
- Denied, permanently denied, limited, and settings-return states are all modeled.
- API-level differences are called out for the affected Android versions.
- Recovery UI and observability are explicit instead of implied.

## Official References
- [https://developer.android.com/training/permissions/requesting](https://developer.android.com/training/permissions/requesting)
- [https://developer.android.com/training/basics/intents/result](https://developer.android.com/training/basics/intents/result)
- [https://developer.android.com/training/data-storage/shared/photopicker](https://developer.android.com/training/data-storage/shared/photopicker)
- [https://developer.android.com/about/versions/14/changes/partial-photo-video-access](https://developer.android.com/about/versions/14/changes/partial-photo-video-access)
- [https://developer.android.com/develop/ui/views/notifications/notification-permission](https://developer.android.com/develop/ui/views/notifications/notification-permission)
- [https://developer.android.com/privacy-and-security/minimize-permission-requests](https://developer.android.com/privacy-and-security/minimize-permission-requests)

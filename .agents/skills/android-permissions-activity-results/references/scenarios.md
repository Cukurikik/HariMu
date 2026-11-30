# Android Permissions Activity Results Runnable Scenarios

## Happy path
- Goal: Inspect the repo for Activity Result contracts and permission launch points before changing a flow.
- Command: `rg -n "rememberLauncherForActivityResult|RequestPermission|RequestMultiplePermissions|PickVisualMedia|OpenDocument|TakePicture" app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt app/src/main/java/com/harimu/app/core/design/ToolInputComponents.kt`

## Edge case
- Goal: Review API-level-sensitive media and notification permission code paths.
- Command: `rg -n "POST_NOTIFICATIONS|READ_MEDIA_|READ_EXTERNAL_STORAGE|PickVisualMedia" app/src/main/AndroidManifest.xml app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt`

## Failure recovery
- Goal: Differentiate permission prompts from media-sharing and testing requests.
- Command: `rg -n "ActivityResultContracts.RequestPermission|ActivityResultContracts.RequestMultiplePermissions" app/src/main/java`

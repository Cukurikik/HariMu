# Android Media Files Sharing Runnable Scenarios

## Happy path
- Goal: Attach and share a file using a chooser flow and least-privilege URI grants (`FileProvider` + `FLAG_GRANT_READ_URI_PERMISSION`).
- Command: `rg -n "getUriForFile|buildShareIntent|PickVisualMedia|OpenDocument" app/src/main/java/com/harimu/app/core/files/FileStorageManager.kt app/src/main/java/com/harimu/app/core/design/ToolFileComponents.kt`

## Edge case
- Goal: Verify the FileProvider authority and shared paths declared in the manifest and `file_paths.xml`.
- Command: `rg -n "fileprovider|file_paths" app/src/main/AndroidManifest.xml app/src/main/res/xml/file_paths.xml`

## Failure recovery
- Goal: Confirm share/open intents carry a temporary read grant instead of a raw file path.
- Command: `rg -n "FLAG_GRANT_READ_URI_PERMISSION" app/src/main/java/com/harimu/app/core/files/FileStorageManager.kt`

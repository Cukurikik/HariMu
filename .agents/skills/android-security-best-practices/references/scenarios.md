# Android Security Best Practices Runnable Scenarios

## Happy path
- Goal: Inspect the manifest and sharing surfaces for explicit exports, permissions, and `FileProvider` usage.
- Command: `rg -n "android:exported|android:permission|FileProvider|grantUriPermissions" app/src/main/AndroidManifest.xml app/src/main/res/xml/file_paths.xml`

## Edge case
- Goal: Catch release-risky manifest defaults such as cleartext traffic, backups, or missing data extraction rules.
- Command: `rg -n "networkSecurityConfig|usesCleartextTraffic|allowBackup|fullBackupContent|dataExtractionRules" app/src/main/AndroidManifest.xml app/src/main/res/xml/network_security_config.xml`

## Failure recovery
- Goal: Separate app hardening work from modernization or release automation prompts.
- Command: `rg -n "android:exported=\"true\"" app/src/main/AndroidManifest.xml`

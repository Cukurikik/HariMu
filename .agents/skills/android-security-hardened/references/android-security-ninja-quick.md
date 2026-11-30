# Android security (quick)

Full guide: [android-security-ninja.md](android-security-ninja.md) (~1850 lines). Section anchors: the Table of Contents at the top of the full guide (there is no separate index file).

Required before security-sensitive work:

- Server is the trust boundary; client never makes the final authorization decision.
- Play Integrity Cloud project + Play Console linking are **human/Console steps** - ask the engineer before client wiring.
- High-value actions: Play Integrity (server-decoded) with `requestHash` (Standard) or `nonce` (Classic) + tiered backend policy.
- Local root/emulator checks are supplementary only - not authoritative.

## Section routing

| Task | Open |
|------|------|
| Trust model, abuse resistance | [Device trust and abuse resistance](android-security-ninja.md#device-trust-and-abuse-resistance) |
| Cleartext, network config | [Network Security](android-security-ninja.md#network-security) |
| OkHttp / certificate pins | [Certificate Pinning](android-security-ninja.md#certificate-pinning) |
| Encrypted files, DataStore, keys | [Data Encryption at Rest](android-security-ninja.md#data-encryption-at-rest) |
| TEE, StrongBox, key specs | [Android Keystore, TEE & StrongBox](android-security-ninja.md#android-keystore-tee--strongbox) |
| BiometricPrompt, crypto auth | [Biometric Authentication](android-security-ninja.md#biometric-authentication) |
| Passkeys, Credential Manager | [Credential Manager and Sign-In](android-security-ninja.md#credential-manager-and-sign-in) |
| Advertising ID, privacy signals | [Device Identifiers and Privacy](android-security-ninja.md#device-identifiers-and-privacy) |
| API 35+ privacy platform | [Android 15+ Platform Privacy](android-security-ninja.md#android-15-platform-privacy) |
| Play Console declarations | [Play Console Data Safety](android-security-ninja.md#play-console-data-safety) |
| Integrity Standard/Classic, decode | [Play Integrity API](android-security-ninja.md#play-integrity-api) |
| Root/emulator heuristics | [Root & Emulator Detection](android-security-ninja.md#root--emulator-detection) |
| FLAG_SECURE, screenshots | [Screenshot & Screen Recording Prevention](android-security-ninja.md#screenshot--screen-recording-prevention) |
| Hide fields from a11y services | [Hiding sensitive content from accessibility services](android-security-ninja.md#hiding-sensitive-content-from-accessibility-services) |
| Cross-profile loopback (Android 17 — forward-looking) | [Cross-profile loopback (Android 17)](android-security-ninja.md#cross-profile-loopback-android-17) |
| SQLCipher / Room encryption (Room 3 — forward-looking) | [Secure Database (Room 3)](android-security-ninja.md#secure-database-room-3) |
| Clipboard sensitivity | [Secure Clipboard](android-security-ninja.md#secure-clipboard) |
| WebView hardening | [WebView Security](android-security-ninja.md#webview-security) |
| `exported`, URI permissions | [Content Provider Security](android-security-ninja.md#content-provider-security) |
| R8 obfuscation | [ProGuard / R8 Hardening](android-security-ninja.md#proguard--r8-hardening) |
| GitHub Actions secrets | [CI/CD Security](android-security-ninja.md#cicd-security) |
| Pre-release checklist | [Security Checklist](android-security-ninja.md#security-checklist) |
| Catalog aliases | [Dependencies](android-security-ninja.md#dependencies) |

## Hard rules (summary)

**Required:**

- Layer controls; fail closed on errors; minimum permissions.
- Android Keystore over software-managed keys; StrongBox when available.
- Assert key placement with `KeyInfo.getSecurityLevel()` (API 31+); `isInsideSecureHardware()` is deprecated.
- Track CVEs in dependencies; run security checks in CI.

**Forbidden:**

- Logging tokens, PII, or sensitive payloads.
- Hardcoding API keys, signing material, or secrets in source.
- Caching integrity verdicts to authorize unrelated later actions on the client.
- Inferring hardware-backed keys from "key generation did not throw".
- Treating **absent** Play Integrity verdict fields as a pass - a replayed token returns cleared verdicts.
- Declaring a `USE_LOOPBACK_INTERFACE` permission; it does not exist (LAN access is `ACCESS_LOCAL_NETWORK`).
- Minting a Keystore key per session/record. A 50,000-key cap (`ERROR_TOO_MANY_KEYS`) applies at target SDK 37 — forward-looking for this repo, which targets SDK 36; use a fixed key set and derive per-item material instead.

Open the full file for Standard/Classic code samples, `requestHash`/`nonce` examples, and checklist tables.

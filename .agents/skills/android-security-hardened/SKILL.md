---
name: android-security-hardened
description: "Use when securing Android applications, implementing Biometric auth, or encrypting sensitive data locally."
category: security
risk: high
source: community
date_added: "2026-03-31"
metadata:
  triggers:
    - "@android-security"
    - "biometric-auth"
    - "keystore"
    - "encrypted-prefs"
    - "root-detection"
---

# Android Security Hardening 🛡️🔐

Professional security practices for protecting sensitive user data, identity, and application integrity on Android devices.

## Guides

Read the quick guide first, then one section of the full guide only:

- [Quick guide: routing + hard rules](references/android-security-ninja-quick.md)
- [Full guide (~1850 lines)](references/android-security-ninja.md) — open one section at a time; do not load the whole file when the quick guide plus one section covers the task.

## Workflow

1. **Inventory** the attack surface (exported components, intents, WebViews, network, storage, logs).
2. **Prioritize** by risk: server-verifiable trust first, then data at rest, then device heuristics.
3. **Implement** one control at a time from the full guide section the quick guide routes to.
4. **Verify** with MobSF and the OWASP MSTG checks named in Testing and Verification below, and re-run the security checklist in the full guide.
5. **Stop** when the checklist passes and residual risks are written down — do not keep hardening past the checklist without a named threat.

Boundary: attack-surface review belongs to `android-security-best-practices`; this skill owns the deep hardening patterns (Keystore/StrongBox, pinning, Play Integrity, R8).

## ⚡ When to Use
- **Biometric Authentication**: Fingerprint/Face ID for app lock.
- **Local Encryption**: Securing login tokens or user profiles.
- **Keystore Management**: Safe storage of cryptographic keys.
- **Root/Emulator Detection**: Verifying device integrity for high-risk apps.
- **Certificate Pinning**: Hardening HTTPS via network security config.

## 🏗️ The 5 Pillars of Security

1.  **Identity**: Strong authentication (OIDC, Biometrics).
2.  **Confidentiality**: Encrypting data at rest and in transit.
3.  **Integrity**: Preventing tampering (App signing, Root check).
4.  **Available**: Ensuring resilience (DDoS protection, Offline access control).
5.  **Audit**: Logging security-relevant events safely.

## 🔑 KeyStore & Cryptography

### 1. Android Keystore System
- **Rule**: NEVER store encryption keys in resources or hardcoded.
- Use `KeyGenerator` with `purpose(PURPOSE_ENCRYPT | PURPOSE_DECRYPT)` and `blockMode(BLOCK_MODE_GCM)`.
- Use **GCM (Galois/Counter Mode)** for authenticated encryption.

### 2. EncryptedSharedPreferences
- **Rule**: Use `Jetpack Security` to encrypt standard `SharedPreferences`.
  > `androidx-security-crypto` is **not** in this repo's version catalog
  > (`gradle/libs.versions.toml`) — add it deliberately first (license/size
  > review per the root skill §2 rules 8–9), or use the platform Keystore
  > directly as in §1 above.
  ```kotlin
  val masterKey = MasterKey.Builder(context).setKeyScheme(AES256_GCM).build()
  val sharedPrefs = EncryptedSharedPreferences.create(
      context, "secret_prefs", masterKey, AES256_SIV, AES256_GCM
  )
  ```

## 🔐 Biometric Auth (BiometricPrompt)

- Use the **androidx.biometric** library for consistent UI across devices.
- **Class 3 (Strong)**: Highest security, requires biological match.
- **Class 2 (Weak)**: Fallback for older devices.

## 🛡️ Device Integrity & Hardening

- [ ] **Root Detection**: Use libraries like `RootBeer` or `Google Play Integrity API`.
- [ ] **Emulator Detection**: Verify system properties (`ro.product.model`, `ro.hardware`).
- [ ] **Certificate Pinning**: Use the `network-security-config.xml` to limit trusted CAs.
- [ ] **ProGuard/R8**: Obfuscate sensitive classes and strings. **CRITICAL WARNING**: Misconfigured R8 rules *will* crash the app if reflection relies on stripped classes. (See the [r8-analyzer skill](../r8-analyzer/SKILL.md) for R8 configuration guidelines).
- [ ] **No Backup**: Use `android:allowBackup="false"` for sensitive data.

## 📐 Networking Best Practices

- Always use **HTTPS** (TLS 1.2+).
- Use `android:usesCleartextTraffic="false"` in the manifest.
- Sanitize all external inputs (Intents, WebViews).

## 🧪 Testing and Verification

- **MobSF**: Use Mobile Security Framework to scan for vulnerabilities.
- **Runtime Checks**: Use ADB to verify private data is NOT accessible to other apps.
- **OWASP MSTG**: Follow the Mobile Security Testing Guide.

## 🔗 Related Resources
- [Android Security Best Practices](https://developer.android.com/topic/security/best-practices)
- [Jetpack Security (Crypto)](https://developer.android.com/topic/security/data)
- [Play Integrity API](https://developer.android.com/google/play/integrity)

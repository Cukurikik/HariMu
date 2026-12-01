#!/usr/bin/env bash
# scripts/check-secrets.sh — Fase 11, S-7: guard pola secret + host terlarang + cleartext.
#
# Tujuan: mencegah kunci/API token/secret ter-commit dan mencegah bypass keamanan
# (validasi sertifikat, fallback cuaca Open-Meteo langsung) masuk ke repo.
# Dipasang ke CI oleh Agent 17 (Fase 17); bisa dijalankan lokal:
#   ./scripts/check-secrets.sh
# Keluar 0 bila bersih, 1 bila ada temuan. Skrip ini TIDAK mengubah apa pun.
#
# Cakupan:
#   1. Pola secret di kode yang dikirim (app/src/main, backend/ai-gateway/src,
#      app/src/main/res, gradle/, build.gradle.kts, settings.gradle.kts).
#   2. Pola bypass validasi sertifikat di app/src/main.
#   3. Host terlarang di app/src/main: api.open-meteo.com (guard C-06 / K1 —
#      Open-Meteo gratis non-komersial; HariMu komersial, cuaca hanya via gateway).
#      Catatan: default GEOCODE_BASE_URL gateway (geocoding.ts) memakai host yang
#      sama dan TIDAK dicek di sini — itu konfigurasi server, ditandai sebagai
#      tindak lanjut K1 di 11-SECURITY-REVIEW.md.
#   4. Literal endpoint cleartext "http://..." di app/src/main, dengan allowlist
#      untuk URI fitur/namespace XML (bukan endpoint jaringan) dan logika validasi
#      CloudModels.kt (membandingkan prefix, bukan memanggil endpoint).
set -euo pipefail

ROOT="$(cd "$(dirname "${BASH_SOURCE[0]}")/.." && pwd)"
cd "$ROOT"

FAIL=0
fail() { printf 'FAIL: %s\n' "$*"; FAIL=1; }

# --- 1) Pola secret -----------------------------------------------------------
SECRET_RE='(sk-[A-Za-z0-9]{10,}|AKIA[0-9A-Z]{16}|ghp_[A-Za-z0-9]{20,}|gho_[A-Za-z0-9]{20,}|-----BEGIN (RSA |EC |OPENSSH )?PRIVATE KEY-----|api[_-]?key[[:space:]]*=[[:space:]]*"[^"]{8,}"|client[_-]?secret[[:space:]]*=[[:space:]]*"[^"]{8,}")'
SECRET_HITS="$(grep -rInE "$SECRET_RE" app/src/main backend/ai-gateway/src app/src/main/res gradle app/build.gradle.kts settings.gradle.kts 2>/dev/null || true)"
if [ -n "$SECRET_HITS" ]; then
    printf '%s\n' "$SECRET_HITS"
    fail "pola secret ditemukan (kunci/token/private key literal)"
fi

# --- 2) Bypass validasi sertifikat --------------------------------------------
BYPASS_RE='(TrustManager|HostnameVerifier|X509TrustManager|checkServerTrusted|ALLOW_ALL_HOSTNAME_VERIFIER)'
BYPASS_HITS="$(grep -rInE "$BYPASS_RE" app/src/main --include='*.kt' 2>/dev/null || true)"
if [ -n "$BYPASS_HITS" ]; then
    printf '%s\n' "$BYPASS_HITS"
    fail "pola bypass validasi sertifikat ditemukan"
fi

# --- 3) Host terlarang (guard C-06 / K1) ---------------------------------------
FORBIDDEN_HITS="$(grep -rIn 'api.open-meteo.com' app/src/main 2>/dev/null || true)"
if [ -n "$FORBIDDEN_HITS" ]; then
    printf '%s\n' "$FORBIDDEN_HITS"
    fail "host terlarang api.open-meteo.com di kode aplikasi (guard C-06/K1)"
fi

# --- 4) Literal endpoint cleartext --------------------------------------------
# Pola: "http://<alnum..." — literal string kosong "http://" (validasi prefix)
# tidak cocok. URI fitur/namespace XML dan validasi localhost dikeluarkan via
# allowlist di bawah (semua ini BUKAN endpoint jaringan).
CLEARTEXT_HITS="$(grep -rInE '"http://[A-Za-z0-9]' app/src/main --include='*.kt' 2>/dev/null \
    | grep -v 'apache\.org/xml' \
    | grep -v 'xml\.org/sax' \
    | grep -v 'opengis\.net' \
    | grep -v 'w3\.org' \
    | grep -v 'idpf\.org' \
    | grep -v 'schemas\.android\.com' \
    | grep -v 'schemas\.openxmlformats\.org' \
    | grep -v 'purl\.org' \
    | grep -v '10\.0\.2\.2' \
    | grep -v '127\.0\.0\.1' \
    | grep -v 'localhost' \
    || true)"
if [ -n "$CLEARTEXT_HITS" ]; then
    printf '%s\n' "$CLEARTEXT_HITS"
    fail "literal endpoint cleartext http:// ditemukan di kode aplikasi"
fi

if [ "$FAIL" -eq 0 ]; then
    echo "check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)"
fi
exit "$FAIL"

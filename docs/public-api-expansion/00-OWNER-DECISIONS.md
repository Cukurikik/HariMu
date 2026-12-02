# KEPUTUSAN PEMILIK (OWNER DECISIONS) — HariMu Public API Expansion

Catatan keputusan K1–K5 yang hanya pemilik (ANDIKA) yang boleh memutuskan.
Agen dilarang memutuskan item-item ini. Agent 14 (Fase 14) menyalin
keputusan yang sudah final ke `docs/DECISIONS.md`.

## K1 — Monetisasi / komersial

- **Status: DIPUTUSKAN — YA, KOMERSIAL**
- Diputuskan oleh ANDIKA, 2026-12-01 11:24 WIB (jawaban di main chat).
- **Konsekuensi:**
  - E-16 (fallback cuaca Open-Meteo langsung) TETAP DITAHAN — lisensi
    gratis Open-Meteo non-komersial (CC BY 4.0).
  - B-06 (prakiraan cuaca per jam/harian) TETAP DITAHAN.
  - Cuaca (CORE-12) tetap lewat AI Gateway / kunci berbayar.
  - D-01 (penggantian provider cuaca komersial) tetap tertahan K1 —
    kini terbuka untuk diputuskan di fase berikutnya, bukan oleh agen.
  - **Tindak lanjut geocoding — DIPUTUSKAN: DITUNDA (2026-12-02 11:15 WIB,
    jawaban di main chat):** harga Open-Meteo Standard $29/bulan (1 juta
    panggilan/bulan, lisensi komersial) sudah dicek live dari halaman
    pricing resmi; owner memilih tunda — gateway default
    `geocoding-api.open-meteo.com` TETAP dipakai seperti sekarang
    (gratis, non-komersial, belum berlisensi untuk pemakaian komersial
    HariMu). Jangan langganan, ganti provider, atau self-host tanpa
    keputusan owner baru.

## K2 — Kunci API berbayar (P2)

- **Status: MENUNGGU** — belum ditanyakan / belum dijawab.
- Ruang lingkup: kunci API berbayar untuk kandidat P2 (Berita,
  kualitas udara, dan sejenisnya).

## K3 — Uji POST ke Worker produksi

- **Status: DIPUTUSKAN — YA, DIIZINKAN**
- Diputuskan oleh ANDIKA, 2026-12-01 11:25 WIB (jawaban di main chat).
- Ruang lingkup: uji POST ke Worker produksi
  (LibreTranslate `/translate`, LanguageTool `/v2/check`,
  route gateway ber-auth).
- **Konsekuensi:** fallback Terjemah langsung (E-15) bisa diuji di
  Fase 13 lalu diaktifkan; Terjemah (CORE-11) tidak lagi tertahan K3.
- **Tindak lanjut E-15 — DIPUTUSKAN: DITUNDA (2026-12-02 08:13 WIB,
  jawaban di main chat):** uji POST Fase 13 membuktikan LibreTranslate
  publik kini wajib API key dan gateway `/v1/translate` produksi 501
  (`provider_not_configured`) — translate TETAP MATI. Langkah (A)
  (setel `TRANSLATE_API_KEY` + pindah `TRANSLATE_BASE_URL` ke
  `de.libretranslate.com`) TIDAK dilakukan sekarang. Fase berikutnya
  boleh memverifikasi pengganti tanpa-key; jangan aktifkan fallback
  langsung apa pun tanpa keputusan owner baru.

## K4 — Hak cipta lirik

- **Status: DIPUTUSKAN — D, TERAPKAN APA ADANYA (azharimm / Lyrics.ovh)**
- Diputuskan oleh ANDIKA, 2026-12-01 20:12 WIB (jawaban di main chat).
- **Rekomendasi Fase 11 (2026-12-01, lengkap di `11-SECURITY-REVIEW.md` §K4) adalah A (jangan implementasikan)** — pemilik memilih D dengan sadar setelah diberi tahu risikonya.
- **Risiko yang diterima pemilik:** lirik penuh tanpa lisensi di aplikasi komersial = risiko takedown / klaim penerbit; Lyrics.ovh terdokumentasi men-scrape lirik tanpa hak reproduksi; sumber data dan lisensi azharimm tidak terverifikasi.
- **Konsekuensi:** A-02 (Lirik Lagu, azharimm primer) dan E-12 (fallback Lyrics.ovh) kini DIIZINKAN untuk diimplementasikan — penjadwalan implementasi diserahkan ke keputusan gelombang Agent 0 / fase berikutnya (bukan Fase 11). Syarat minimum H-08 tetap berlaku: atribusi provider + judul + artis di setiap tampilan; lirik tidak pernah disimpan ke berkas output; tanpa redistribusi.

## K5 — Komponen peta

- **Status: MENUNGGU** — belum ditanyakan / belum dijawab.
- Ruang lingkup: keputusan komponen peta (A-13, A-12 versi peta).

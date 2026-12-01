# 00 — Implementation Roadmap Phase 0–18 (Fase 0, Agent 0)

> **Sumber:** Master Directive "HariMu Public API Intelligence, Feature Expansion &
> Multi-Agent Engineering" (Bagian Execution Order + per-fase).
> **Konvensi penamaan:** "Phase N" = fase direktif inisiatif ini. "Fase Pxx" = riwayat
> internal repo (P0–K8, Fase 15–17). Jangan campur keduanya.
> **Prinsip:** tidak ada implementasi sebelum rencana disetujui (Phase 7 adalah fase
> implementasi pertama). Setiap fase punya kriteria masuk dan keluar yang dapat diperiksa.

---

## 1. Peta fase

| Phase | Nama | Agent | Output utama | Bergantung pada |
|---|---|---|---|---|
| 0 | Repository Baseline | 0 | `00-BASELINE.md`, `00-AGENT-COORDINATION.md`, `00-IMPLEMENTATION-ROADMAP.md`, `00-OWNERSHIP-MATRIX.md` | — |
| 1 | Public API Catalog Intelligence | 1 | `01-API-INVENTORY.md`, `01-API-CATEGORY-MATRIX.md`, `01-API-DUPLICATE-ANALYSIS.md`, `01-API-QUALITY-ANALYSIS.md`, `01-API-EXCLUSION-LIST.md` | 0 |
| 2 | API Verification | 2 | `02-API-VERIFICATION.md`, `02-API-VERIFICATION-RESULTS.json`, `02-API-VERIFICATION-FAILURES.md` | 1 (shortlist prioritas) |
| 3 | Feature Opportunity Discovery | 3 | `03-FEATURE-OPPORTUNITIES.md`, `03-FEATURE-PRIORITY.md`, `03-EXISTING-FEATURE-IMPROVEMENTS.md`, `03-REPAIR-OPPORTUNITIES.md`, `03-PROVIDER-REPLACEMENTS.md`, `03-PROVIDER-FALLBACKS.md`, `03-UX-OPPORTUNITIES.md` | 1, 2, 5* |
| 4 | Feature Prioritization | 4 | `04-PRIORITY-SCORE.md`, `04-QUICK-WINS.md`, `04-LARGE-PROJECTS.md`, `04-REJECTED-PROPOSALS.md` | 3 |
| 5 | Existing Feature Audit | 5 | `05-EXISTING-FEATURE-AUDIT.md`, `05-BUGS-AND-DEFECTS.md`, `05-TECHNICAL-DEBT.md`, `05-REPAIR-PLAN.md` | 0 (boleh paralel dengan 1) |
| 6 | API Architecture Design | 6 | `06-API-ARCHITECTURE.md`, `06-ARCHITECTURE-DECISIONS.md`, `06-INTEGRATION-CONTRACTS.md`, `06-API-SECURITY.md` | 2, 3, 4, 5 |
| 7 | New Feature Implementation | 7A/7B/7C | Fitur baru (batch prioritas) + test + dokumentasi | 6 disetujui Agent 0 |
| 8 | Existing Feature Improvement | 8 | Perbaikan fitur existing yang disetujui | 4, 6 |
| 9 | Bug Repair | 9 | Perbaikan bug (reproduksi → root cause → fix → regression test) | 5, 4 |
| 10 | Network & API Reliability | 10 | `10-NETWORK-RELIABILITY.md` + perbaikan network | 6, 7 |
| 11 | Security & Privacy | 11 | `11-SECURITY-REVIEW.md`, `11-PRIVACY-REVIEW.md` | 6, 7, 8, 9, 10 |
| 12 | UI/UX Design & Integration | 12 | `12-UX-INTEGRATION-REVIEW.md` | 7, 8 |
| 13 | Testing | 13 | `13-TESTING-REPORT.md`, `13-TEST-COVERAGE-AND-GAPS.md` | 7–12 |
| 14 | Documentation & Registry Consistency | 14 | `14-DOCUMENTATION-REVIEW.md` + pembaruan katalog/keputusan/lisensi | 7–13 |
| 15 | Integration Review | 15 | `15-INTEGRATION-REPORT.md` | 7–14 |
| 16 | Independent Code Review | 16 | `16-INDEPENDENT-REVIEW.md` (CRITICAL/HIGH/MEDIUM/LOW/INFO) | 15 |
| 17 | Build & Release Validation | 17 | `17-BUILD-VALIDATION.md` | 16 (temuan CRITICAL/HIGH selesai) |
| 18 | Final Project Report | 0 | Laporan akhir 12 bagian (direktif §Phase 18) | 17 |

\* Phase 3 memakai hasil Phase 5 bila tersedia; bila Phase 5 belum selesai, Phase 3 memakai
baseline Fase 0 + temuan awal dan direvisi setelah Phase 5 (catat sebagai asumsi).

---

## 2. Kriteria masuk & keluar per fase

### Phase 0 — Repository Baseline (Agent 0) ✅ SELESAI

- **Masuk:** direktif + akses repo working tree.
- **Keluar:** keempat dokumen `00-*` ditulis; baseline terverifikasi dari kode; drift
  dokumentasi dicatat; ownership + roadmap ditetapkan. **Tidak ada kode yang diubah.**
- **Status:** selesai 2026-12-01.

### Phase 1 — Public API Catalog Intelligence (Agent 1)

- **Masuk:** `00-BASELINE.md` dibaca; dataset `DATA_PUBLIC_API*.json` dapat dibaca.
- **Keluar:** seluruh 3.542 + 2.100 + 102 entri terinventaris (tanpa dilewati diam-diam);
  duplikat ternormalisasi; kategori dipetakan ke grup HariMu; daftar eksklusi beralasan;
  **cacat data 1.703 entri `publicapis.dev` tanpa auth/https/cors ditangani eksplisit**
  (bukan dianggap "tanpa auth"). Setiap kandidat API mendokumentasikan 19 field yang
  diminta direktif (nama, provider, sumber, kategori, deskripsi, endpoint doc, auth,
  key, free-tier, rate limit, CORS, HTTPS, lisensi, status, verifikasi, kompatibilitas
  Android, potensi, overlap, fitur baru, risiko reliabilitas/privasi, kesulitan, prioritas,
  rekomendasi).
- **Blokir bila:** dataset tidak dapat dibaca seluruhnya → laporkan ke Agent 0 segera.

### Phase 2 — API Verification (Agent 2)

- **Masuk:** shortlist prioritas Agent 1 (jangan uji 3.542 API tanpa pandang bulu).
- **Keluar:** setiap kandidat shortlist punya status verifikasi
  (VERIFIED / VERIFIED_WITH_LIMITATIONS / DOCUMENTATION_ONLY / AUTH_REQUIRED / UNAVAILABLE /
  SELF_HOSTED / UNVERIFIED / REJECTED) + bukti (tanggal, endpoint, metode, kondisi request,
  status respons, format, limitasi, strategi integrasi). Hanya permintaan read-only; tanpa
  request destruktif; tanpa volume berlebihan; tanpa menguji endpoint berkredensial kecuali
  terkonfigurasi benar. **Dokumentasi HTTP 200 bukan bukti endpoint dapat dipakai.**
- **Blokir bila:** tidak ada kandidat yang lolos VERIFIED → Phase 3 tetap berjalan dengan
  kandidat VERIFIED_WITH_LIMITATIONS + perbaikan provider existing; laporkan ke Agent 0.

### Phase 3 — Feature Opportunity Discovery (Agent 3)

- **Masuk:** inventaris (1) + verifikasi (2) [+ audit (5) bila tersedia].
- **Keluar:** proposal terbagi A–I (baru / perbaikan / repair / ganti provider / fallback /
  arsitektur / UX / keamanan-privasi / performa), masing-masing dengan nilai pengguna,
  provider, dan batas yang jujur. Tidak ada proposal tanpa provider terverifikasi atau
  tanpa alasan arsitektur.

### Phase 4 — Feature Prioritization (Agent 4)

- **Masuk:** proposal Phase 3.
- **Keluar:** skor berbobot (nilai pengguna 25%, kelayakan teknis 20%, reliabilitas 15%,
  kualitas API 15%, dampak UX 10%, maintainability 10%, privasi-keamanan 5%) + klasifikasi
  (high-impact, quick wins, medium, large, infrastruktur, high-risk, low-value, ditolak,
  ditunda). **Tidak semua API harus masuk aplikasi** — daftar ditolak wajib ada alasannya.

### Phase 5 — Existing Feature Audit (Agent 5)

- **Masuk:** `00-BASELINE.md` (boleh mulai paralel dengan Phase 1).
- **Keluar:** audit implementasi (bukan dokumentasi saja): perilaku salah, workflow rusak,
  UI tidak lengkap, kegagalan API, error handling, loading/empty state, network failure,
  retry, cache, performa, memori, izin, keamanan, aksesibilitas, duplikasi, dead code,
  sisa mock, dokumentasi fitur yang salah. Diprioritaskan berdasarkan severity, dampak
  pengguna, frekuensi, risiko, utang teknis, biaya perbaikan. Termasuk verifikasi ulang
  klaim "Ditulis, belum diuji di perangkat" di katalog.

### Phase 6 — API Architecture Design (Agent 6) — GATE ARSITEKTUR

- **Masuk:** verifikasi (2) + peluang (3) + prioritas (4) + audit (5).
- **Keluar:** `06-API-ARCHITECTURE.md` (provider interface/registry, kapabilitas,
  konfigurasi, auth, seleksi, fallback, health tracking, cache, pagination, rate limit,
  retry/backoff, error mapping, monitoring, validasi respons, serialisasi, logging,
  diagnostik, UI konfigurasi, testing), `06-ARCHITECTURE-DECISIONS.md` (setiap keputusan
  + alasan + alternatif yang ditolak), `06-INTEGRATION-CONTRACTS.md`,
  `06-API-SECURITY.md`. **Wajib menjawab:** apakah lapisan HTTP bersama diperlukan
  (baseline: 4 klien terpisah, tanpa cache/retry — lihat `00-BASELINE.md` §5);
  apakah `Tool`/`ToolRegistry` perlu diperluas; bagaimana kredensial pengguna disimpan;
  bagaimana provider fallback dipilih; bagaimana migrasi Room ditangani.
- **Gate:** **Agent 0 harus menyetujui tertulis** sebelum Phase 7 dimulai. Tanpa
  persetujuan, tidak ada implementasi. Bila Agent 6 menilai abstraksi baru tidak
  dibutuhkan ("do not build an API framework without measurable benefit"), itu juga
  keputusan yang sah — catat alasannya.

### Phase 7 — New Feature Implementation (Agent 7A/7B/7C)

- **Masuk:** arsitektur Phase 6 disetujui + batch fitur dari Phase 4 + provider VERIFIED.
- **Keluar (per fitur):** implementasi nyata mengikuti arsitektur + design system; loading/
  error/empty state; validasi; pagination bila relevan; caching/retry bila dibenarkan;
  test; dokumentasi limitasi; terdaftar di `ToolRegistry` + katalog diperbarui.
  **Dilarang:** fitur di luar ownership; provider belum terverifikasi; mock sebagai fitur.
- **Pembagian batch:** 7A = prioritas tertinggi; 7B = batch berikut; 7C = fitur dengan
  ownership teknis/kategori berbeda, konflik minimal. Pembagian pasti ditetapkan Agent 0
  setelah Phase 4 (dicatat di matriks ownership).

### Phase 8 — Existing Feature Improvement (Agent 8)

- **Masuk:** prioritas (4) + arsitektur (6); boleh mulai setelah batch pertama Phase 7.
- **Keluar:** perbaikan reliabilitas/UX/akurasi API/performa/error handling/caching/fallback/
  offline/keamanan/aksesibilitas pada fitur existing; setiap perubahan didokumentasikan;
  tanpa mengubah perilaku fitur tanpa alasan.

### Phase 9 — Bug Repair (Agent 9)

- **Masuk:** daftar bug Phase 5 (+ temuan Phase 13/15/16 yang masuk belakangan).
- **Keluar (per bug):** reproduksi → root cause → perbaikan → regression test → validasi
  fitur sekitar → dokumentasi limitasi. Tanpa workaround yang menciptakan masalah
  arsitektur baru; tanpa rewrite seluruh fitur bila perbaikan tertarget cukup.

### Phase 10 — Network & API Reliability (Agent 10)

- **Masuk:** arsitektur (6) + hasil implementasi (7).
- **Keluar:** `10-NETWORK-RELIABILITY.md` + perbaikan: timeout, retry/backoff, cancel,
  HTTP error, parsing JSON, validasi respons, network state, offline, rate limit,
  pagination, cache + invalidasi, fallback, diagnostik. **Larangan:** retry request tidak
  aman tanpa pandang bulu; retry auth gagal tanpa batas; retry 429 tanpa menghormati
  batas provider; loop retry tak berhingga.

### Phase 11 — Security & Privacy (Agent 11)

- **Masuk:** arsitektur (6) + implementasi (7–10).
- **Keluar:** `11-SECURITY-REVIEW.md`, `11-PRIVACY-REVIEW.md` — audit kredensial, OAuth,
  token storage, Keystore, SecretBox, HTTPS, logging, data sensitif, izin, privasi request,
  retensi data, privasi provider pihak ketiga, exposure kredensial, WebView, injeksi,
  respons malformed, DoS, rate limit. **Larangan mutlak:** menonaktifkan validasi
  sertifikat; hardcode kredensial; expose secret backend; log kredensial; izin baru yang
  tidak perlu; kumpulkan data pengguna yang tidak perlu.

### Phase 12 — UI/UX Design & Integration (Agent 12)

- **Masuk:** implementasi (7, 8).
- **Keluar:** `12-UX-INTEGRATION-REVIEW.md` — navigasi, discovery tool, grup tool, struktur
  layar, pola UI, token desain, tipografi, warna, spacing, kartu, dialog, sheet, form,
  loading/error/empty state, layout responsif, aksesibilitas, TalkBack, dark mode, reuse
  komponen. **Larangan:** bahasa desain baru yang berbeda; UI yang terputus; overload
  navigasi; kategori tool tanpa justifikasi; duplikasi tool.

### Phase 13 — Testing (Agent 13)

- **Masuk:** implementasi + perbaikan (7–12).
- **Keluar:** `13-TESTING-REPORT.md`, `13-TEST-COVERAGE-AND-GAPS.md` — unit, repository,
  adapter API, serialisasi, ViewModel, UI bila relevan, integrasi, error handling, network
  failure, respons kosong/malformed, auth failure, rate limit, pagination, cancel, cache,
  fallback, offline, regression. Mock hanya untuk test terisolasi; **jangan klaim live
  integration test bila hanya mock yang dijalankan.** Termasuk menjelaskan selisih
  44 `test()` vs run 42/42 di gateway (baseline §9.1).

### Phase 14 — Documentation & Registry Consistency (Agent 14)

- **Masuk:** semua hasil 7–13.
- **Keluar:** `14-DOCUMENTATION-REVIEW.md` + pembaruan: `02-KATALOG-FITUR.md`,
  `docs/DECISIONS.md`, `docs/LICENSES.md`, dokumentasi API/fitur/arsitektur/test, changelog,
  dokumentasi fitur baru + provider. **Termasuk memperbaiki drift D1–D7, D10–D11**
  (`00-BASELINE.md` §13). Larangan: menandai fitur belum selesai sebagai selesai; API
  belum terverifikasi sebagai terverifikasi; mengarang limit/kapabilitas/test.

### Phase 15 — Integration Review (Agent 15)

- **Masuk:** hasil 7–14.
- **Keluar:** `15-INTEGRATION-REPORT.md` — kompatibilitas arsitektur, konsistensi registry,
  ID tool, kontrak, navigasi, integrasi UI, konflik dependency, migrasi Room, perilaku
  WorkManager, konfigurasi provider/network, manajemen kredensial, duplikasi, file bersama,
  konfigurasi build/test, konsistensi dokumentasi. Menyelesaikan konflik integrasi; tidak
  menggabungkan implementasi yang tidak kompatibel; tidak membuang pekerjaan agent lain
  diam-diam.

### Phase 16 — Independent Code Review (Agent 16)

- **Masuk:** laporan integrasi (15) + diff aktual (bukan hanya ringkasan agent).
- **Keluar:** `16-INDEPENDENT-REVIEW.md` — temuan CRITICAL/HIGH/MEDIUM/LOW/INFORMATIONAL
  atas: kesalahan arsitektur, kode Kotlin buruk, penanganan API salah, kerentanan keamanan,
  cacat UX, performa, memori, navigasi rusak, duplikasi, data salah, test hilang,
  implementasi tidak lengkap, dependency tidak perlu, penyalahgunaan API, penanganan
  kredensial/error yang salah, risiko regresi, dokumentasi tidak akurat.
- **Gate:** temuan CRITICAL/HIGH harus selesai (atau diterima tertulis oleh Agent 0 +
  pemilik) sebelum Phase 17.

### Phase 17 — Build & Release Validation (Agent 17)

- **Masuk:** review independen selesai (16); temuan CRITICAL/HIGH tertangani.
- **Keluar:** `17-BUILD-VALIDATION.md` — build Gradle, resolusi dependency, kompilasi,
  unit test, lint, analisis statis, APK, konfigurasi build, kompatibilitas Android,
  manifest, izin, konflik dependency, migrasi Room, packaging. Memakai workflow repo yang
  ada (`.github/workflows/android-ci.yml`, Harness). **Catatan khusus:** langkah keystore
  di `android-ci.yml` hanya ada di working tree lokal (bukan remote — baseline §9.2);
  Agent 17 harus memverifikasi dari remote/CI, bukan dari file lokal. Tanpa mengubah versi
  toolchain tanpa justifikasi; tanpa menyembunyikan kegagalan lewat konfigurasi build.

### Phase 18 — Final Project Report (Agent 0)

- **Masuk:** seluruh fase 0–17.
- **Keluar:** laporan akhir 12 bagian sesuai direktif (ringkasan eksekutif; ringkasan
  discovery API; fitur baru; perbaikan; repair; perubahan arsitektur; keamanan & privasi;
  testing; dokumentasi; isu tersisa; rekomendasi; status akhir). **Jangan deklarasikan
  selesai bila pekerjaan kritis tersisa.**

---

## 3. Milestone & titik keputusan pemilik

| Milestone | Setelah fase | Keputusan pemilik yang mungkin dibutuhkan |
|---|---|---|
| M1 — Baseline disetujui | 0 | Lanjutkan ke investigasi katalog |
| M2 — Kandidat API terverifikasi | 2 | Pilih provider yang butuh kunci berbayar / akun |
| M3 — Prioritas disetujui | 4 | Setujui batch implementasi; tolak/tunda proposal |
| M4 — Arsitektur disetujui | 6 | Setujui lapisan HTTP/cache/auth; setujui dependency baru |
| M5 — Batch pertama selesai | 7 (parsial) | Review fitur pertama sebelum lanjut batch berikut |
| M6 — Review independen lolos | 16 | Terima risiko tersisa / minta perbaikan |
| M7 — Build valid | 17 | Siap rilis / uji perangkat |
| M8 — Laporan akhir | 18 | Penutup inisiatif |

Keputusan pemilik dicatat di `docs/DECISIONS.md` (butir bernomor lanjut) + dirujuk dari dokumen
fase terkait.

---

## 4. Risiko jadwal (diketahui sejak Fase 0)

1. **Provider komunitas mati** selama inisiatif berjalan → Phase 2 harus menyapu ulang
   menjelang implementasi; jangan mengandalkan status 2026-11-26.
2. **Gateway belum terverifikasi deploy** → bila gateway tidak dapat di-deploy, seluruh
   fitur cloud (26 tool) tidak dapat diuji live; Phase 7 harus punya rencana cadangan
   (mock jujur + dokumentasi, bukan klaim live).
3. **Approval kartu (±30 menit)** untuk push — seluruh pekerjaan fase implementasi harus
   direncanakan agar tidak menggantung pada satu kartu persetujuan.
4. **Workflow file tidak dapat di-push** (GitHub App tanpa izin Workflows) — perubahan
   `.github/workflows/*` tetap lokal sampai pemilik memberikan izin/mengunggah manual.
5. **Suite unit lambat** (`forkEvery = 1`, ~13 menit CI) — Phase 13/17 harus menganggarkan
   waktu ini; jangan memotong suite untuk kecepatan.

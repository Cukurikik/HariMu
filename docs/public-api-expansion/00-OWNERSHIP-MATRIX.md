# 00 — Ownership Matrix (Fase 0, Agent 0)

> **Aturan:** satu pemilik per file/fitur dalam satu fase. File bertanda 🔒 hanya diubah
> pemilik yang ditunjuk atau lewat proposal tertulis yang disetujui Agent 0
> (`00-AGENT-COORDINATION.md` §5). Matriks ini diperbarui Agent 0 bila ownership berubah;
> perubahan dicatat di "Riwayat perubahan" di bawah.
> **Cakupan:** file dan area yang relevan dengan inisiatif ini. File di luar daftar
> mengikuti aturan umum: pemiliknya adalah agent yang fasenya menyentuh area itu, dengan
> persetujuan Agent 0 bila file dipakai bersama.

---

## 1. File bersama (🔒 — koordinasi wajib)

| File / area | Pemilik utama | Yang boleh menyentuh (dengan persetujuan) | Catatan |
|---|---|---|---|
| `core/toolapi/ToolRegistry.kt` 🔒 | Agent 0 (koordinasi) / Agent 7 (implementasi) | Agent 14 (koreksi registry), Agent 15 (review) | Satu titik pendaftaran 182 tool; perubahan ID harus lewat Agent 0 |
| `core/toolapi/ToolModels.kt` 🔒 | Agent 6 (desain) | Agent 7 (pakai kontrak), Agent 16 (review) | Perubahan kontrak merambat ke semua tool |
| `core/toolapi/ToolInputCodec.kt` 🔒 | Agent 6 | Agent 7, Agent 9 | Serialisasi input job |
| `core/data/AppDatabase.kt` 🔒 | Agent 6 | Agent 7 (bila butuh entitas baru), Agent 15/17 | Kenaikan versi = Migration wajib |
| `core/data/Entities.kt` 🔒 | Agent 6 | Agent 7, Agent 15 | Skema Room |
| `core/data/Daos.kt` 🔒 | Agent 6 | Agent 7 | Query Room |
| `core/data/SettingsRepository.kt` 🔒 | Agent 6 | Agent 7 (pengaturan baru), Agent 11 (review kredensial) | Kunci DataStore baru wajib dicatat di sini + baseline §7 |
| `app/build.gradle.kts` 🔒 | Agent 17 | Agent 6/7 (proposal dependency), Agent 0 | Dependency & konfigurasi build |
| `gradle/libs.versions.toml` 🔒 | Agent 17 | Agent 6/7 (proposal versi) | Satu-satunya sumber versi |
| `core/design/Theme.kt` 🔒 | Agent 12 | Agent 7 (pakai token, jangan ubah) | Token dipakai semua layar |
| `core/design/Tokens.kt` 🔒 | Agent 12 | Agent 7 (pakai token) | Token desain |
| `feature/toolscreen/ToolScreen.kt` 🔒 | Agent 12 | Agent 7 (pakai), Agent 8 | Renderer generik semua tool |
| `feature/toolscreen/ToolViewModel.kt` 🔒 | Agent 6/10 | Agent 8, Agent 9 | Routing worker vs in-process |
| `core/jobs/JobManager.kt` 🔒 | Agent 10 | Agent 6, Agent 9 | Antrean + eksekusi job |
| `core/jobs/ToolJobWorker.kt` 🔒 | Agent 10 | Agent 6, Agent 9 | Worker + foreground service |
| `core/jobs/JobQueuePolicy.kt` | Agent 10 | Agent 6 | Kebijakan antrean (maks 2) |
| `core/network/*` 🔒 (BARU Fase 7) | Agent 6 (desain) / Agent 7A (F-1…F-4, F-8b) | Agent 7B (F-6/F-7), Agent 7C (F-11/F-13/F-14), Agent 10 | `HarimuHttp`, factory, `NetworkPolicy`, `ApiError`, `ProviderChain`, `ApiCache`, `ProviderHealth`, `UserAgent`; perubahan struktur butuh ADR baru |
| `core/cloud/UploadQueue.kt` | Agent 9 (F-9 penahan) → Agent 10 (F-12 migrasi) | Agent 6 | Antrean unggah; status `queue.json` → WorkManager/Room (adendum C-15 sebelum F-12) |
| `backend/ai-gateway/src/providers/dictionary.ts` | Agent 7B (F-10 kamus v2) | Agent 6, Agent 10, Agent 17 | Kontrak kamus v2 (C-09); rilis bersamaan gateway + APK (gate G-4) |
| `core/ai/AiClient.kt` 🔒 | Agent 10 | Agent 6, Agent 11 | Satu klien gateway, 26 tool cloud |
| `core/nusantara/NusantaraHttp.kt` 🔒 | Agent 10 | Agent 6, Agent 7 | Satu klien HTTP 12 tool NUS |
| `core/prayer/PrayerTimesApi.kt` | Agent 7 (bila diubah) | Agent 10 | CORE-15 |
| `core/area/AreaLookupApi.kt` | Agent 7 (bila diubah) | Agent 10 | CORE-16 |
| `backend/ai-gateway/src/index.ts` 🔒 | Agent 6/10 | Agent 7 (route baru), Agent 11 | Routing Worker |
| `backend/ai-gateway/src/providers/index.ts` 🔒 | Agent 6 | Agent 7, Agent 10, Agent 11 | Resolusi provider |
| `backend/ai-gateway/wrangler.toml` 🔒 | Agent 0/17 | Agent 6, Agent 11 | Konfigurasi + secret (tanpa secret di repo) |
| `backend/ai-gateway/src/providers/*.ts` | Agent 6/7 | Agent 10, Agent 11 | Satu provider per file |
| `02-KATALOG-FITUR.md` 🔒 | Agent 14 | Agent 0 | Sumber kebenaran jumlah tool |
| `docs/DECISIONS.md` 🔒 | Agent 0 | Agent 14 (pencatatan) | Keputusan bernomor lanjut |
| `docs/LICENSES.md` 🔒 | Agent 14 | Agent 11 (review lisensi) | Lisensi library + sumber data |
| `docs/DATA_PUBLIC_API*.json` 🔒 | Agent 1 | — (jangan diubah tanpa keputusan Agent 0 + Agent 1) | Dataset referensi |
| `.github/workflows/*.yml` 🔒 | Agent 17 | Agent 0 | **Tidak dapat di-push** (App tanpa izin Workflows); perubahan tetap lokal |
| `.harness/.../pipeline_*.yaml` | Agent 17 | Agent 0 | Pipeline Harness (manual trigger) |
| `app/src/main/AndroidManifest.xml` 🔒 | Agent 17 | Agent 11 (izin baru), Agent 0 | Izin baru wajib eskalasi pemilik |
| `app/src/main/res/xml/network_security_config.xml` | Agent 11 | Agent 10, Agent 17 | Kebijakan cleartext |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | Agent 14 | Semua agent (tambah string via Agent 14) | String UI id+en |

---

## 2. Ownership per area fitur

### 2.1 Grup tool existing (audit/perbaikan — Agent 5, 8, 9)

| Area | File utama | Pemilik audit (5) | Pemilik perbaikan (8/9) |
|---|---|---|---|
| CORE (16) | `feature/tools/CoreAndVideoTools.kt`, `AiCloudTools.kt`, `AiLocalTools.kt` | Agent 5 | Agent 8 (improvement) / Agent 9 (bug) |
| VIDEO (30) | `feature/tools/VideoForgeBatch*.kt`, `core/media/*` | Agent 5 | Agent 8 / 9 |
| AUDIO (28) | `feature/tools/AudioForgeBatch*.kt`, `core/media/*` | Agent 5 | Agent 8 / 9 |
| IMAGE (47) | `feature/tools/ImageForgeBatch*.kt`, `ImageTools.kt`, `core/engines/Image*.kt` | Agent 5 | Agent 8 / 9 |
| PDF (21) | `feature/tools/PdfVaultTools.kt`, `core/pdf/*` | Agent 5 | Agent 8 / 9 |
| CONVERTER (28) | `feature/tools/ConverterTools.kt`, `ConverterSuiteTools.kt`, `core/engines/ArchiveEngine.kt`, `FontEngine.kt`, dsb. | Agent 5 | Agent 8 / 9 |
| NUSANTARA (12) | `feature/tools/NusantaraTools.kt`, `core/nusantara/*`, `feature/nusantara/*` | Agent 5 | Agent 8 / 9 (+ Agent 2 untuk verifikasi provider) |

### 2.2 Area infrastruktur

| Area | File utama | Pemilik |
|---|---|---|
| Registry/kontrak tool | `core/toolapi/*` | Agent 6 (desain), Agent 0 (koordinasi) |
| Job/WorkManager | `core/jobs/*` | Agent 10 |
| Network/HTTP | `core/nusantara/NusantaraHttp.kt`, `core/ai/AiClient.kt`, `core/prayer/*`, `core/area/*` | Agent 10 (dengan Agent 6) |
| AI Gateway (server) | `backend/ai-gateway/*` | Agent 6 (arsitektur), Agent 10 (reliabilitas), Agent 11 (keamanan) |
| Cloud upload/OAuth | `core/cloud/*` | Agent 11 (keamanan), Agent 10 (reliabilitas) |
| Keamanan/kripto | `core/security/*` | Agent 11 |
| Storage Room/DataStore | `core/data/*` | Agent 6 |
| File/backup | `core/files/*`, `core/backup/*` | Agent 8/9 (bila ada perbaikan), Agent 6 (bila ada entitas baru) |
| Engine media | `core/media/*`, `core/engines/*` | Agent 5 (audit), Agent 8/9 (perbaikan) |
| Design system | `core/design/*` | Agent 12 |
| Navigasi/shell | `navigation/*`, `MainActivity.kt`, `HariMuApp.kt` | Agent 12 (UX), Agent 6 (rute baru) |
| Pengaturan | `feature/settings/*` | Agent 12 (UX), Agent 6 (pengaturan API baru) |
| Test | `app/src/test/*`, `app/src/androidTest/*`, `backend/ai-gateway/test/*` | Agent 13 (dengan pemilik fitur terkait) |
| CI/Harness | `.github/workflows/*`, `.harness/*` | Agent 17 |
| Dokumen inisiatif | `docs/public-api-expansion/*` | Pemilik fase masing-masing; Agent 0 mengoordinasi |

### 2.3 Fitur baru (Phase 7) — ditetapkan setelah Phase 4

Pembagian batch 7A/7B/7C dan ownership file per fitur **belum dapat ditetapkan di Fase 0**
(kandidat fitur belum ada). Aturan penetapannya (Agent 0, setelah Phase 4):

1. Satu fitur = satu tim (7A/7B/7C); satu file implementasi tidak dimiliki dua tim.
2. Fitur yang menyentuh file bersama (§1) dikoordinasikan lewat proposal (§5 koordinasi).
3. Fitur satu kategori API (mis. semua tool cuaca) sedapat mungkin satu tim agar provider
   abstraction konsisten.
4. Matriks ini diperbarui dengan tabel batch sebelum Phase 7 dimulai (adendum Agent 0).

### 2.4 Pembagian batch Phase 7 — adendum Agent 0 (2026-12-01, gate review)

Sumber: `00-PHASE7-BATCHES.md` (keputusan gate G-1…G-8 + putusan P-03…P-07).
Aturan tambahan untuk Fase 7: batch berjalan berurutan 7A → 7B → 7C (7B mulai
sesudah F-1…F-4; 7C sesudah 7B); `ToolRegistry.kt` 🔒 hanya diubah lewat
koordinasi Agent 0; rantai fallback adalah data di repository yang memakainya
(`ProviderChain.kt` hanya berisi struktur + eksekutor, milik 7A).

| Batch | Tim | Isi | File utama |
|---|---|---|---|
| 7A | Agent 7A | Fondasi F-1…F-4 + F-5 (Room v6) + F-8b (transport CloudUploader/ModelManager) + F-9 (UploadQueue penahan) + quick wins Gelombang 0 client-side (B-04, B-08, C-03, C-01 sesudah F-2) + R-01…R-11, R-22, R-23 (paralel) | `core/network/*` (baru), `core/nusantara/NusantaraHttp.kt`, `core/prayer/*`, `core/area/*`, `core/data/*` (v6), `core/cloud/UploadQueue.kt` (F-9), `core/cloud/CloudUploader.kt`, `core/files/ModelManager.kt` |
| 7B | Agent 7B | F-6 (cache) + F-7 (fallback E-01/E-03/E-05) + F-8 (`AiClient` factory) + F-10 (kamus v2) + fitur baru Gelombang 1: A-01, A-03, A-04, A-05, A-06, A-14 + lintas-fitur G-02/G-03/G-07/G-08/I-04/I-07/H-02/H-07 | `core/network/ApiCache.kt`, `ProviderChain.kt`, `core/ai/AiClient.kt`, `backend/ai-gateway/src/providers/dictionary.ts`, file tool baru (satu tool = satu file), `ToolRegistry.kt` 🔒 (pendaftaran) |
| 7C | Agent 7C | F-11 (diagnostik) + F-12 (UploadQueue → WorkManager) + F-13 (fallback E-10/E-11/E-08/E-13) + F-14 (pembersihan) + fallback lapis kedua E-02/E-04/E-06/E-07/E-09 + perbaikan Gelombang 2 (B-03, B-05, C-06, C-07-bertahap, R-14, R-18, G-04/G-05/G-06) + A-07/A-08/A-09 (Gelombang 3 ditarik maju) | `feature/settings/*` (diagnostik), `core/cloud/UploadQueue.kt` (F-12), repository fallback terkait, file tool baru A-07/A-08/A-09 |

**Dilarang di semua batch Fase 7:** E-15/E-16 (K3/K1), seluruh P2 (K2),
A-02 (K4), A-10/A-13/D-01/B-06 (K1), A-11 (K3), A-12 versi peta (K5),
R-20/R-21 token/SecretBox/SQLCipher (P-05, Fase 11), kontrak dorman
`requiresModel`/`heavyBackground`/`downloadUrls` (G-7), B-07/QW-18 (P-01,
ditutup), E-14 (ditolak Fase 4). Rincian lengkap: `00-PHASE7-BATCHES.md` §7.

---

## 3. Ownership dokumen inisiatif

| Dokumen | Pemilik |
|---|---|
| `00-BASELINE.md`, `00-AGENT-COORDINATION.md`, `00-IMPLEMENTATION-ROADMAP.md`, `00-OWNERSHIP-MATRIX.md` | Agent 0 (perubahan hanya oleh Agent 0) |
| `01-API-*.md` | Agent 1 |
| `02-API-VERIFICATION*.md/json` | Agent 2 |
| `03-*.md` | Agent 3 |
| `04-*.md` | Agent 4 |
| `05-*.md` | Agent 5 |
| `06-*.md` | Agent 6 |
| Dokumen implementasi Phase 7 (per fitur) | Tim 7A/7B/7C |
| `10-NETWORK-RELIABILITY.md` | Agent 10 |
| `11-SECURITY-REVIEW.md`, `11-PRIVACY-REVIEW.md` | Agent 11 |
| `12-UX-INTEGRATION-REVIEW.md` | Agent 12 |
| `13-*.md` | Agent 13 |
| `14-DOCUMENTATION-REVIEW.md` | Agent 14 |
| `15-INTEGRATION-REPORT.md` | Agent 15 |
| `16-INDEPENDENT-REVIEW.md` | Agent 16 |
| `17-BUILD-VALIDATION.md` | Agent 17 |
| Laporan akhir Phase 18 | Agent 0 |

Dokumen fase lain hanya boleh **dirujuk**, tidak diedit, oleh agent lain. Koreksi terhadap
dokumen fase sebelumnya dilakukan lewat adendum di dokumen fase berjalan + pemberitahuan
ke Agent 0 (bukan edit diam-diam).

---

## 4. Area di luar inisiatif (jangan sentuh)

| Area | Alasan |
|---|---|
| `Docs/AgentSkills/` | Inisiatif audit skills terpisah (84 skills, lock 84/84) |
| `workspace/goals/harimu-ci-fix/` (di luar repo) | Arsip CI-fix (selesai 2026-11-30) |
| `skills-lock.json` | Milik inisiatif skills |
| `.agents/`, `.kilo/` | Konfigurasi tooling agent |
| `debug.keystore` (repo root) | Keystore debug lokal, tidak di-commit (gitignored di remote; ada di working tree untuk build lokal) |

---

## 5. Riwayat perubahan matriks

| Tanggal | Perubahan | Oleh |
|---|---|---|
| 2026-12-01 | Matriks awal (Fase 0) | Agent 0 |
| 2026-12-01 | Adendum gate review: `core/network/*` 🔒, `core/cloud/UploadQueue.kt`, `backend/ai-gateway/src/providers/dictionary.ts` ditambahkan ke §1; §2.4 pembagian batch 7A/7B/7C + daftar larangan Fase 7 ditambahkan (`00-PHASE7-BATCHES.md`) | Agent 0 |

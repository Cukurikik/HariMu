# Fase 14 — Implementation: Documentation & Registry Consistency

> **Tanggal:** 2026-12-02 · **Agent:** 14 · **Ruang lingkup:** `Big_Task.md` Fase 14 (dokumentasi + konsistensi registry; tanpa perubahan kode produksi, tanpa push)
> **Dokumen pendamping:** `14-DOCUMENTATION-REVIEW.md` (review lengkap dengan tabel verifikasi silang)

## 1. Ringkasan

Fase 14 menyinkronkan dokumen dengan kode setelah 7 fase implementasi (7A–13) menggeser nomor baris, menambah 9 tool, dan mengubah doktrin consent. **Tidak ada kode produksi yang diubah** (0 file `.kt`); **tidak ada push** (koordinator yang menangani). Semua klaim file:line di bawah dicek ulang di disk pada 2026-12-02.

**Berkas yang diubah (8):**

| Berkas | Perubahan |
|---|---|
| `docs/DECISIONS.md` | Koreksi butir 5/16/18 + butir baru 32–37 |
| `docs/DESIGN-SYSTEM.md` | 182→191 (6 tempat); §3.3, §7.1, §9, §11 disinkronkan |
| `docs/LICENSES.md` | Tabel provider Fase 7B/7C + versi ML Kit + catatan K1/E-15 |
| `02-KATALOG-FITUR.md` | Ringkasan Core 21→24, total 188→191, 180 implementasi unik; catatan CORE-11/CORE-12 |
| `SKILL.md` | §1: Core 21→24 + 3 tool gelombang 2 |
| `docs/public-api-expansion/12-IMPLEMENTATION.md` | 4 nomor baris basi diperbaiki |
| `docs/public-api-expansion/09-IMPLEMENTATION.md` | 4 nomor baris basi diperbaiki |
| `docs/public-api-expansion/14-DOCUMENTATION-REVIEW.md` | Baru (review lengkap) |
| `docs/public-api-expansion/14-IMPLEMENTATION.md` | Baru (dokumen ini) |

## 2. Keputusan yang dicatat (`docs/DECISIONS.md`, butir 32–37)

- **Butir 32 — Gate G-1…G-8 + P-03…P-07** (sumber `00-PHASE7-BATCHES.md`, gate review 2026-12-01 02:56 WIB). Termasuk syarat mengikat **G-2** (adendum C-15 sebelum F-12; adendum ditulis Fase 7C: QUEUED lama **dimigrasi**, bukan drain-first), **G-4** (kamus v2 rilis hanya bersamaan gateway + APK; Agent 17 konfirmasi tidak ada APK lama), amandemen **G-3** (tahap baru F-8b), **G-5** (Room v6 + uji migrasi wajib), **G-6/G-7/G-8** (larangan + pagar), **P-03** (gateway LIVE), **P-05** (token/SQLCipher ke Fase 11), **P-07** (C04 cadangan luring saja + penanda "data bulan lalu"), dan larangan L-1…L-15.
- **Butir 33 — `requiresUploadConsent` default-true + doktrin S-6.** Properti `Tool.requiresUploadConsent` default `true` (`ToolModels.kt:293`, `consentDestination` `:302`); gate `ToolWorkspaceValidator.kt:491`. Keadaan kini: **13 opt-out** (CORE-18, CORE-21, NUS-13, CORE-22, CORE-23 + NUS-01/02/03/04/05/10/11/12) dan **10 wajib consent + destinasi** (CORE-17/19/20/24, NUS-06/07/08/09, CORE-15/16); penegakan `SecurityConsentPolicyTest.kt`. Snapshot Fase 7B (5 opt-out) dinyatakan tidak berlaku — Fase 11 S-6 mengubah CORE-17/19/20 menjadi wajib consent. Juga dicatat S-1…S-7 Fase 11 (S-1 token→SecretBox diterapkan, S-2 SQLCipher ditolak terukur, S-3 pinning ditolak, S-5 ditegakkan, S-7 `check-secrets.sh`).
- **Butir 34 — K1/K3/K4 + K2/K5 menunggu.** K1 "Ya, komersial" (2026-12-01 11:24 WIB); K3 "Ya, uji POST" (11:25 WIB) + **E-15 DITUNDA** owner 2026-12-02 08:13 WIB ("Tunda dulu, translate tetap mati"); K4 "D — terapkan lirik apa adanya" (20:12 WIB). K2 dan K5 dicatat **menunggu**.
- **Butir 35 — Registry 191.** Rantai 163→168→176→182→188→191; komposisi 24/30/28/47/21/28/13; **180 implementasi unik** (11 alias); kamus v2 rilis ditahan (G-4).
- **Butir 36 — Temuan Fase 13.** KSP NPE non-fatal (AWT thread, 7× di CI, tetap Success); JobQueue TOCTOU (bukan root hilang); `recoverStaleRunning()` dipertahankan via `claimStale`; C-16 idempotensi; U-06 selesai; hijau CI 579/579 (`daa12ce`).
- **Butir 37 — Sinkronisasi Fase 14 ini.**
- **Koreksi butir lama (catatan ditambahkan, sejarah tidak ditulis ulang):** butir 5 (163 tool — basi, kini 191), butir 16 ("Total tetap 163" — basi; daftar `AliasTool` masih akurat), butir 18 ("instrumented tetap belum ada" — basi, kini hijau di CI).

## 3. Sinkronisasi yang dilakukan

### 3.1 `SKILL.md` §1 + `02-KATALOG-FITUR.md` (registry 191)

- `SKILL.md` §1: "Core (21 tool)" → **"Core (24 tool)"** + CORE-22 Sepak Bola Jerman (OpenLigaDB), CORE-23 Formula 1 (Jolpica), CORE-24 Radio Internet (Radio Browser).
- Katalog ringkasan: Core 21→24 (fase 7B, 7C); Total **188→191**; "±162 implementasi unik" → **180 implementasi unik** (dihitung ulang dari kode: 10 `AliasTool` CNV-01/02/04/05/07/08/09/11/12/15 di `ConverterSuiteTools.kt` + IMG-46 alias VID-22 di `ImageForgeBatch2Tools.kt:897`).
- CORE-11: catatan **DIBLOKIR** (LibreTranslate wajib API key, gateway 501, langkah A ditunda 2026-12-02, K3).
- CORE-12: catatan lisensi (gratis Open-Meteo non-komersial; K1 = komersial → geocoding default tidak berlisensi; tindak lanjut menunggu owner).

### 3.2 `docs/DESIGN-SYSTEM.md` (7 dari 7 defect sudah diperbaiki di kode)

Audit Fase 5 §4.2 menemukan 7 defect; verifikasi Fase 14 membuktikan **ketujuhnya sudah diperbaiki di kode** (bukti file:line di `14-DOCUMENTATION-REVIEW.md` §2.2): `contrastSafeAccent` di `HomeScreen.kt:460,543,697` dan `ToolResultComponents.kt:798-799`; TopBar kontekstual `MainActivity.kt:335-342`; `TextResultPreview` asinkron (R-10); `SettingsScreen` scan di `Dispatchers.IO` (`:135-142`); playhead `AudioStudioScreen.kt:679-685` (px eksplisit ke overlay Canvas); **0** `.collectAsState()` di `app/src/main`. Dokumen diperbarui: 182→191 (6 tempat), §3.3/§7.1/§9 ditulis ulang ke keadaan kini, §11 butir selesai ditandai ✅ (butir terbuka dibiarkan: key/contentType LazyColumn, `heightIn` FilterChip, string hardcoded studio, Two-Pane ≥840dp, shortcut "Semua 191 Alat", refactor `HariMuSearchBar`).

### 3.3 `docs/LICENSES.md` (provider Fase 7B/7C)

Tabel baru 9 baris: Wikipedia (CC BY-SA), Open Trivia DB (CC BY-SA 4.0), Open Food Facts (ODbL), OpenLigaDB (ODbL), USGS (domain publik), Sunrise-Sunset / Radio Browser / Jolpica / 6 provider CORE-21 (lisensi **belum terverifikasi (Fase 2)** — ditulis jujur, bukan dikarang). Lisensi dari `02-API-VERIFICATION-RESULTS.json`; provider CORE-21 dikonfirmasi dari kode (`DiscoveryApis.kt:600-653`). ML Kit Subject Segmentation: versi → **`16.0.0-beta1`** (`gradle/libs.versions.toml:16`). Open-Meteo + LibreTranslate: catatan K1 dan E-15 (lihat §3.1).

## 4. Drift yang ditemukan & diperbaiki

### 4.1 Nomor baris basi (8 perbaikan)

- `12-IMPLEMENTATION.md` (4): `MainActivity.kt:249`→`:250`; `:313`→`:308-314` (kondisi `:308`, penugasan `:314`); `:635-648`→`:636-645`; `TriviaScreen.kt:317`→`:316`.
- `09-IMPLEMENTATION.md` (4): `ApiCache.kt:166`→`:167`; `UploadQueue.kt:118`→`:170` (+ catatan Fase 13 menulis ulang); `ToolResultComponents.kt:800-801`→`:798-799`; `SettingsRepository.kt:58`→`:62` (+ catatan Fase 11 menyegel token).

### 4.2 Dicek dan TIDAK perlu diperbaiki (terverifikasi persis)

- `13-IMPLEMENTATION.md`: 17/17 klaim file:line persis (AiClient, UploadQueue, UploadWorker, FileStorageManager, ToolWorkspaceSections, ToolScreen, MainActivity, strings).
- `08-IMPLEMENTATION.md`: 6/6 persis (`AiCloudTools.kt:783,792,939,948,530,581`).
- `09-IMPLEMENTATION.md` sisanya: `ProviderChain.kt:67`, `DiscoveryTools.kt:81`, `AreaLookupRepository.kt:62`, `GempaRepository.kt:42,51`, `PrayerTimesRepository.kt:103,203`, `AiCloudTools.kt:894`, `FootballViewModel.kt:43`, `SchoolViewModel.kt:64`, `BmkgGempaApi.kt:25` — persis.
- `12-IMPLEMENTATION.md` sisanya: `ToolModels.kt:302`, `HomeScreen.kt:643`, `RadioScreen.kt:294`, `DiscoveryTools.kt:554,556,828,87`, `NusantaraTools.kt:28,41,54,67,80,145,158,171`, `CoreAndVideoTools.kt:270`, `ToolScreen.kt:637-650` — persis.
- `06-INTEGRATION-CONTRACTS.md` §16: tabel versi 1.0–1.3 lengkap. `06-ARCHITECTURE-DECISIONS.md`: 14 ADR dibaca; putusan Fase 11 atas ADR 06-08/06-14 dicatat di `DECISIONS.md` butir 33 (dokumen ADR dibiarkan historis).
- `ToolModels.kt:257` untuk `requiresUploadConsent` (muncul di handover Fase 7B) **tidak ada di dokumen 07B itu sendiri**; properti kini di `:293` — dicatat di butir 33, tidak ada dokumen yang diperbaiki.

## 5. Keputusan `_work/` (diputuskan, BELUM di-push)

`docs/public-api-expansion/_work/` — **110 file, 5,1 MB, 0 file terlacak git.**

- **PUSH (10 file, ±157 KB):** 6 skrip (99 KB: `build_inventory.py`, `generate_inventory_md.py`, `build_results_json.py`, `probe_phase2.py`, `probe_phase2b.py`, `04-scoring.py`) + `04-scoring.json` (23 KB) + 2 tabel `04-PRIORITY-SCORE-table*.md` (22 KB) + `02-p2-docs.json` (14 KB). Alasan: metodologi yang dapat direproduksi.
- **JANGAN PUSH:** `01-merged-inventory.json` (2,3 MB — dapat diregenerasi dari `docs/DATA_PUBLIC_API*.json` yang sudah di repo, lewat `build_inventory.py`); `02-raw/` (1,9 MB, 74 file — bukti mentah probe Fase 2, sudah disuling ke `02-API-VERIFICATION-RESULTS.json` yang di-commit, tiap baris membawa `http_status` + `evidence`); `02-docs/` (772 KB, 25 HTML — sudah disuling ke `02-API-VERIFICATION.md`). Salinan lokal tetap di workspace (persisten) sehingga bukti mentah tidak hilang.

## 6. Verifikasi

- `scripts/check-secrets.sh` — **dijalankan 2026-12-02 setelah semua edit; hasil: `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)`, exit 0.**
- ktlint — tidak berlaku (0 file `.kt` disentuh; seluruh panggilan edit/tulis Fase 14 hanya menyasar file `.md`. Modifikasi `.kt` yang tampak di `git status` adalah pekerjaan Fase 7A–13 yang sudah di-push lewat MCP — local git HEAD memang basi di `6092ac6`, remote HEAD `daa12ce`).
- Tidak ada test yang disentuh (tidak ada yang dilemahkan/dihapus/`@Ignore`).
- Tidak ada kode produksi yang diubah; tidak ada push; tidak ada pembacaan log CI.

## 7. Handover ke Fase 15 (integration review)

1. **Keputusan owner yang masih menunggu — jangan diputuskan agent:** K2 (kunci P2 berbayar), K5 (komponen peta), tindak lanjut **geocoding** (ditanyakan 2026-12-01 21:12 WIB, belum dijawab; jangan sebut harga tanpa cek live halaman pricing Open-Meteo), pengganti translate tanpa-key (langkah A ditunda; jangan aktifkan fallback langsung).
2. **Kamus v2 (G-4) masih DITAHAN** — Agent 17 wajib konfirmasi tidak ada APK lama sebelum rilis bersamaan gateway + APK.
3. **A5-B23** (queue.json → Room) dan **A5-B29** (protokol resumable/multipart penuh) tetap terbuka untuk Fase 15; **U-07** (deep-link cuaca bypass `openTool`) tetap terbuka, dicatat.
4. **Butir terbuka di `DESIGN-SYSTEM.md` §11** (key/contentType LazyColumn, `heightIn` FilterChip, string hardcoded studio, Two-Pane ≥840dp) adalah kandidat perbaikan Fase 15/16 — bukan blokir.
5. **Dependency locking** (`.lockfile`, disepakati 2026-12-01, jatuh tempo setelah Fase 10) masih belum dikerjakan — bukan tugas Fase 14.
6. **Dokumen yang kini menjadi sumber kebenaran sinkron:** `02-KATALOG-FITUR.md` (191 tool), `SKILL.md` §1, `docs/DECISIONS.md` butir 32–37, `docs/LICENSES.md` (tabel 7B/7C). Bila Fase 15 mengubah registry/kontrak, sinkronkan keempatnya sekaligus.
7. **Bukti mentah `_work/`:** 10 file diputuskan di-push (koordinator yang push bersama dokumen Fase 14); `02-raw/` + `02-docs/` tetap lokal di workspace.

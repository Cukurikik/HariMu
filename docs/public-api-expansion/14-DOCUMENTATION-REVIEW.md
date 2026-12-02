# Fase 14 — Documentation Review

> **Tanggal:** 2026-12-02 · **Agent:** 14 · **Ruang lingkup:** `Big_Task.md` Fase 14 (dokumentasi + konsistensi registry; tanpa perubahan kode produksi, tanpa push — koordinator yang menangani CI)
> **Dokumen pendamping:** `14-IMPLEMENTATION.md` (keputusan yang dicatat + handover ke Fase 15)

## 1. Metode

Setiap klaim dicek terhadap kode/dokumen di disk pada 2026-12-02 (bukan dari ingatan):

- `grep -c` / `grep -n` untuk keberadaan dan nomor baris (`docs/DECISIONS.md`, `02-KATALOG-FITUR.md`, `SKILL.md` §1, `docs/DESIGN-SYSTEM.md`, `docs/LICENSES.md`).
- `ToolRegistryTest.kt` (`app/src/test/java/com/harimu/app/ToolRegistryTest.kt:13-16`) sebagai penegak jumlah registry.
- Hitung ulang alias dari kode (`AliasTool` di `ConverterSuiteTools.kt` + `aliasOfId` di `ImageForgeBatch2Tools.kt:897`).
- `du` + `git ls-files` untuk keputusan `_work/`.
- Baca baris demi baris (`sed -n`) untuk setiap klaim file:line yang dicek ulang.

Aturan yang dipakai: jangan menandai fitur belum selesai sebagai selesai; jangan menandai API belum terverifikasi sebagai terverifikasi; jangan mengarang batas API, kapabilitas provider, atau hasil test.

## 2. Temuan per area

### 2.1 `docs/DECISIONS.md` — keputusan yang belum tercatat (SELESAI dicatat)

| Keputusan | Status sebelum Fase 14 | Tindakan |
|---|---|---|
| Gate G-1…G-8 + P-03…P-07 | Hanya ada di `00-PHASE7-BATCHES.md` (gate review 2026-12-01 02:56 WIB); 0 kemunculan di `DECISIONS.md` | Dicatat sebagai butir **32** (termasuk syarat mengikat G-2/C-15-A dan G-4/F-10, amandemen G-3/F-8b, G-5/Room v6, G-6/G-7/G-8, P-03/P-05/P-07) |
| `requiresUploadConsent` default-true + doktrin S-6 | 0 kemunculan `"S-6"` / `"requiresUploadConsent"` di `DECISIONS.md` (terverifikasi `grep -c` = 0 sebelum edit) | Dicatat sebagai butir **33** — keadaan saat ini: 13 opt-out, 10 wajib consent + destinasi, penegakan `SecurityConsentPolicyTest.kt`; snapshot Fase 7B (5 opt-out) dinyatakan tidak berlaku lagi |
| K1 (Ya komersial), K3 (Ya, uji POST) + E-15 DITUNDA, K4 (D, lirik apa adanya) | Hanya ada di `00-OWNER-DECISIONS.md` | Dicatat sebagai butir **34**; K2/K5 dicatat sebagai **menunggu** (belum ditanyakan, jangan diputuskan agent) |
| Registry 191 | Tidak ada butir yang mencatat rantai 163→191 | Dicatat sebagai butir **35** |
| Temuan Fase 13 (KSP NPE non-fatal, JobQueue TOCTOU, `recoverStaleRunning` dipertahankan, C-16, U-06, hijau 579/579) | Hanya ada di `13-IMPLEMENTATION.md` | Dicatat sebagai butir **36** |
| Sinkronisasi Fase 14 ini | — | Dicatat sebagai butir **37** |

**Koreksi butir lama (catatan ditambahkan, sejarah tidak ditulis ulang):**

- Butir 5 "Katalog Penuh 163 Tool" (9/30/28/47/21/28) — **basi**; registry kini 191 (24/30/28/47/21/28/13).
- Butir 16 "Total tetap 163 tool / 163 ID unik" — **basi** (total); daftar `AliasTool` CNV-01/02/04/05/07/08/09/11/12/15 di butir itu masih akurat; grup Converter tetap 28.
- Butir 18 "instrumented test tetap belum ada (butuh emulator di CI)" — **basi**; instrumented kini hijau di CI (run Fase 12 `46753646982`, Fase 13 `46785000415`). Detekt tetap belum diaktifkan.
- Butir 26/27/28 (168/176/182) adalah catatan historis yang benar pada masanya — **dibiarkan**, rantai lengkap kini ada di butir 35.

### 2.2 Dokumen design-system — drift 5 dari 7 defect (SELESAI disinkronkan)

Audit Fase 5 §4.2 menemukan 7 defect; **ketujuhnya kini sudah diperbaiki di kode** (bukan 5 dari 7 seperti temuan awal — 2 sisanya juga selesai di fase-fase berikutnya). Bukti file:line (semua terverifikasi 2026-12-02):

| # | Defect (Fase 5) | Keadaan kode kini |
|---|---|---|
| 1 | `GroupGridCard` warna grup mentah | **SELESAI** — `contrastSafeAccent` di `HomeScreen.kt:460,543,697` |
| 2 | `ResultItemRow` warna grup mentah | **SELESAI** — `contrastSafeAccent` di `ToolResultComponents.kt:798-799` (R-04, Fase 7A). Warna mentah tersisa di `:792-795` hanya warna sumber badge; `:377` tint latar — bukan pelanggaran |
| 3 | `HariMuTopBar` judul statis | **SELESAI** — `topBarTitleRes` per destinasi di `MainActivity.kt:335-342` |
| 4 | `TextResultPreview` `readText()` sinkron | **SELESAI** — baca asinkron `Dispatchers.IO` via `produceState`, batas ≤ 64 KB (R-10, Fase 7A); 0 panggilan `exists()`/`length()`/`readText()` di `ToolResultComponents.kt` (hanya penyebutan di KDoc `:112`) |
| 5 | `SettingsScreen` scan disk sinkron di `remember` | **SELESAI** — `refreshStorageAndModels()` memakai `withContext(Dispatchers.IO)` (`SettingsScreen.kt:135-142`) |
| 6 | `AudioStudioScreen` campur px/dp playhead | **SELESAI** — scroll dibaca sebagai piksel eksplisit (`horizontalScrollPx`, `:683`) dan dikonsumsi di ruang piksel oleh overlay Canvas (`AudioPlayheadOverlay`, `:679-685`) |
| 7 | `.collectAsState()` (bukan `WithLifecycle`) | **SELESAI** — **0 kemunculan** `.collectAsState()` di seluruh `app/src/main` |

**Perubahan `docs/DESIGN-SYSTEM.md`:** angka 182→191 di 6 tempat (§1, prinsip 4, judul §7, §7.2, intro §11, Fase B); §3.3 ditulis ulang (klaim "masih memakai warna grup mentah" dihapus, diganti keadaan kini + bukti); §7.1 "Target Upgrade P14+" → "sudah diterapkan"; §9 butir 1–2 ditandai SELESAI dengan bukti; §11 Fase A/B/C — butir yang selesai ditandai ✅ dengan bukti, butir yang masih terbuka dibiarkan apa adanya (key/contentType LazyColumn, `heightIn` FilterChip, string hardcoded studio, Two-Pane ≥840dp, shortcut "Semua 191 Alat", refactor `HariMuSearchBar`).

### 2.3 Konsistensi registry & katalog (SELESAI diperbaiki)

| Sumber | Sebelum | Sesudah (terverifikasi) |
|---|---|---|
| `ToolRegistryTest.kt:13-16` | — | Menegaskan **191 tool, 191 ID unik** (tidak diubah) |
| `02-KATALOG-FITUR.md` ringkasan | Core 21; Total **188** (±162 implementasi unik) | Core **24** (fase 7B, 7C); Total **191** (**180 implementasi unik** = 191 − 11 alias: 10 `AliasTool` CNV-01/02/04/05/07/08/09/11/12/15 + IMG-46 alias VID-22) |
| `SKILL.md` §1 | "Core (21 tool)", daftar berhenti di Inspirasi Harian | **Core (24 tool)** + CORE-22 Sepak Bola Jerman, CORE-23 Formula 1, CORE-24 Radio Internet. Total header 191 sudah benar |
| `02-KATALOG-FITUR.md` CORE-11 | "Provider: LibreTranslate-compatible/LLM di gateway" + ✅ "(butuh gateway)" | Ditambah catatan **DIBLOKIR** Fase 13: LibreTranslate publik wajib API key (400), gateway `/v1/translate` 501, translate tetap mati, langkah (A) ditunda owner 2026-12-02 (K3) |
| `02-KATALOG-FITUR.md` CORE-12 | Geocoding Open-Meteo, atribusi CC BY 4.0 | Ditambah catatan lisensi: API gratis non-komersial; K1 = komersial → geocoding default gateway **tidak berlisensi** sampai owner memilih (langganan / ganti provider / self-host) — masih menunggu |

**Catatan koreksi hitung:** angka lama "±162 implementasi unik" salah bahkan pada masanya (191 − 11 alias = 180; 10 alias CNV + 1 IMG-46 dihitung dari kode, bukan dari ingatan). `IMG-46` adalah implementasi nyata (`VideoEngine.extractFramesZip`, sama seperti VID-22) yang tetap menyimpan `aliasOfId = "VID-22"` supaya UI menandai duplikasi (`docs/DECISIONS.md` butir 13).

### 2.4 `docs/LICENSES.md` — provider Fase 7B/7C belum tercatat (SELESAI ditambah)

- Tabel baru "Sumber Data Pihak Ketiga — Fase 7B/7C": Wikipedia (CC BY-SA, atribusi wajib), Open Trivia DB (CC BY-SA 4.0), Open Food Facts (ODbL), OpenLigaDB (ODbL), USGS (domain publik, lembaga federal AS), Sunrise-Sunset / Radio Browser / Jolpica / 6 provider CORE-21 (Advice Slip, Zen Quotes, JokeAPI, icanhazdadjoke, Cat Facts, Dog Facts — **lisensi belum terverifikasi (Fase 2)**, ditulis jujur sebagai UNVERIFIED, bukan dikarang). Lisensi diambil dari `02-API-VERIFICATION-RESULTS.json` (Fase 2), provider CORE-21 dikonfirmasi dari kode (`DiscoveryApis.kt:600-653`).
- ML Kit Subject Segmentation: "versi belum diverifikasi — bergantung hasil CI" → **`16.0.0-beta1`** (`gradle/libs.versions.toml:16`).
- Open-Meteo: ditambah catatan K1 (owner memutuskan komersial; tindak lanjut masih menunggu).
- LibreTranslate: ditambah catatan E-15 DIBLOKIR (400 tanpa key, gateway 501, langkah A ditunda 2026-12-02).

### 2.5 Keputusan `_work/` — push sebagian (diputuskan, BELUM di-push; koordinator yang push)

`docs/public-api-expansion/_work/` — **110 file, 5,1 MB, 0 file terlacak git** (`git ls-files` = 0). Keputusan per kelompok (bukti ukuran + regenerabilitas):

| Kelompok | Ukuran | Keputusan | Alasan |
|---|---|---|---|
| 6 skrip (`build_inventory.py`, `generate_inventory_md.py`, `build_results_json.py`, `probe_phase2.py`, `probe_phase2b.py`, `04-scoring.py`) | 99 KB | **PUSH** | Metodologi yang dapat direproduksi; skrip adalah sumber kebenaran cara inventaris/hasil dibangun |
| `04-scoring.json` + 2 tabel `04-PRIORITY-SCORE-table*.md` | 44 KB | **PUSH** | Artefak scoring Fase 4 (kecil, bagian dari metodologi) |
| `02-p2-docs.json` | 14 KB | **PUSH** | Data pendukung kecil |
| `01-merged-inventory.json` | 2,3 MB | **JANGAN PUSH** | Artefak hasil yang **dapat diregenerasi** dari `docs/DATA_PUBLIC_API*.json` (sudah di repo) lewat `build_inventory.py` (terverifikasi: skrip membaca ketiga file katalog itu) |
| `02-raw/` (74 file, `.body`) | 1,9 MB | **JANGAN PUSH** | Bukti mentah respons probe Fase 2 — unik dan tidak dapat diregenerasi, TETAPI sudah **disuling** ke `02-API-VERIFICATION-RESULTS.json` yang sudah di-commit (tiap baris membawa `http_status` + `evidence`); nilai audit marginal tidak sebanding dengan 1,9 MB blob (mayoritas HTML) di riwayat git selamanya |
| `02-docs/` (25 file HTML) | 772 KB | **JANGAN PUSH** | Snapshot dokumentasi provider — sudah disuling ke `02-API-VERIFICATION.md`; alasan yang sama |

**Total yang di-push: 10 file, ±157 KB.** Salinan lokal `_work/` tetap di `~/workspace/harimu/docs/public-api-expansion/_work/` (workspace persisten) sehingga bukti mentah tidak hilang. Bila Fase 15/16 memerlukan bukti mentah untuk memverifikasi ulang satu klaim VERIFIED, jalankan ulang probe atau baca salinan lokal ini — jangan mengarang status dari ingatan.

### 2.6 Verifikasi silang dokumen vs kode (file:line)

**`13-IMPLEMENTATION.md` — 17/17 klaim terverifikasi persis (tidak ada perbaikan):**
`AiClient.kt:341` (`blockingCall`), `:358` (`authed`), `:369` (idempotencyKey); `UploadQueue.kt:119` (`activeUploads`), `:137` (`claimStale`), `:170` (`recoverStaleRunning`), `:329` (`processPending`); `UploadWorker.kt:36` (`doWork`); `FileStorageManager.kt:29` (`tempLock`), `:191` (`clearTempCache`); `ToolWorkspaceSections.kt:607/620/641`; `ToolScreen.kt:653`; `MainActivity.kt:652`; `strings.xml:608`, `values-en:857`.

**`12-IMPLEMENTATION.md` — 4 basi, diperbaiki di tempat:**
| Klaim lama | Keadaan kini | Perbaikan |
|---|---|---|
| `MainActivity.kt:249` (`pendingDedicatedTool`) | Deklarasi di **:250** | → `:250` |
| `MainActivity.kt:313` (gate `openTool`) | Kondisi di **:308**, penugasan di **:314** | → `:308-314` |
| `MainActivity.kt:635-648` (blok dialog) | Blok di **:636-645** | → `:636-645` |
| `TriviaScreen.kt:317` (`categoryLabel`/`difficultyLabel`) | `categoryLabel` di **:316**, `difficultyLabel` di **:330** | → `:316` dst. |
| `ToolModels.kt:302` (`consentDestination`), `HomeScreen.kt:643` (`NEW_TOOL_IDS`), `RadioScreen.kt:294` (plurals), `DiscoveryTools.kt:554,556` (USGS), `DiscoveryTools.kt:828` (Radio), `NusantaraTools.kt:28,41,54,67,80,145,158,171` (opt-out), `CoreAndVideoTools.kt:270`, `DiscoveryTools.kt:87` (`sourceLine`), `ToolScreen.kt:637-650` (gate) | Semua **masih persis** | Tidak diubah |

Catatan: nomor `ToolModels.kt:257` untuk `requiresUploadConsent` yang muncul di handover Fase 7B **tidak ada di dokumen 07B itu sendiri** (grep tidak menemukan) — properti kini di `ToolModels.kt:293` (bergeser karena edit Fase 11/12/13); tidak ada dokumen yang perlu diperbaiki untuk itu, keadaan kini dicatat di `docs/DECISIONS.md` butir 33.

**`09-IMPLEMENTATION.md` — 4 basi, diperbaiki di tempat:**
| Klaim lama | Keadaan kini | Perbaikan |
|---|---|---|
| `ApiCache.kt:166` (catch CancellationException) | Catch di **:167** | → `:167` + catatan Fase 14 |
| `UploadQueue.kt:118` (`recoverStaleRunning`) | Fungsi di **:170** | → `:170` + catatan (Fase 13 menulis ulang, dipertahankan via `claimStale`) |
| `ToolResultComponents.kt:800-801` (`contrastSafeAccent`) | Di **:798-799** | → `:798-799` |
| `SettingsRepository.kt:58` (token plaintext) | Kunci lama di **:62**; sejak Fase 11 hanya dibaca untuk migrasi ke `ai_install_token_sealed` (`:65,164-177`) | → `:62` + catatan Fase 14 |
| `ProviderChain.kt:67`, `DiscoveryTools.kt:81`, `AreaLookupRepository.kt:62`, `GempaRepository.kt:42,51`, `PrayerTimesRepository.kt:103,203`, `AiCloudTools.kt:894`, `FootballViewModel.kt:43`, `SchoolViewModel.kt:64`, `BmkgGempaApi.kt:25` | Semua **masih persis** | Tidak diubah |

**`08-IMPLEMENTATION.md` — 6/6 terverifikasi persis:** `AiCloudTools.kt:783,792` (sumber kurs), `:939,948` (sumber kamus), `:530,581` (`aiOrFail()`). Tidak ada perbaikan.

**`07B/07C/10/11-IMPLEMENTATION.md`:** tidak ditemukan klaim `file:line` berisiko basi di luar yang sudah dicek di atas (07B mengutip nama file tanpa nomor baris untuk `ToolModels.kt`; 07C mengutip `ToolRegistryTest` dan `CatalogMediaStubs.kt` yang sudah terhapus sesuai F-14; 10 mengutip `ProviderChain.kt:67` — masih persis; 11 tidak mengutip nomor baris `.kt`).

**`06-INTEGRATION-CONTRACTS.md`:** tabel versi §16 lengkap (1.0, 1.1, 1.2, 1.3) — v1.2 di `:614` (bukan `:612` seperti perkiraan awal; tidak ada klaim yang salah). Tidak ada perbaikan.

**`06-ARCHITECTURE-DECISIONS.md`:** 14 ADR dibaca; ADR 06-08 (token→SecretBox) dan 06-14 (SQLCipher) yang "diusulkan ke Fase 11" kini diputuskan (S-1 diterapkan, S-2 ditolak) — dicatat di `DECISIONS.md` butir 33, bukan di dokumen ADR (dokumen ADR adalah catatan desain Fase 6, dibiarkan historis).

## 3. Yang TIDAK dilakukan (sesuai lingkup)

- **Tidak ada perubahan kode produksi** (0 file `.kt` disentuh; `git status` hanya menunjukkan file `.md` — diverifikasi sebelum laporan).
- **Tidak ada push** — koordinator yang menangani push + CI (termasuk 10 file `_work/` yang diputuskan di-push).
- **Tidak ada pembacaan log CI** (tidak ada token pada agent ini).
- **Tidak ada test yang dilemahkan/dihapus/`@Ignore`** — tidak ada test yang disentuh.
- **Tidak ada keputusan owner yang diputuskan**: K2, K5, tindak lanjut geocoding, dan pengganti translate tanpa-key tetap menunggu (lihat §4).

## 4. Keputusan yang masih menunggu owner (untuk Fase 15, jangan diputuskan agent)

| Keputusan | Status | Dampak bila tidak diputuskan |
|---|---|---|
| **K2** — kunci API berbayar P2 (berita, kualitas udara) | Belum ditanyakan | P2 tetap ditahan; tidak ada tool P2 baru |
| **K5** — komponen peta | Belum ditanyakan | A-13 / A-12-map tetap ditahan |
| **Geocoding** — langganan Open-Meteo berbayar / ganti provider / self-host (AGPLv3) | Ditanyakan 2026-12-01 21:12 WIB, **belum dijawab**. Jangan sebut harga tanpa cek live halaman pricing Open-Meteo | Geocoding default gateway tetap tidak berlisensi untuk pemakaian komersial (K1); CORE-12 tetap lewat gateway sementara |
| **E-15 pengganti tanpa-key** | Langkah (A) ditunda owner 2026-12-02; pengganti tanpa-key belum diverifikasi | Translate tetap mati; jangan aktifkan fallback langsung tanpa keputusan owner baru |
| **Kamus v2 (G-4)** | Kode selesai, rilis ditahan | Agent 17 wajib konfirmasi tidak ada APK lama sebelum rilis bersamaan gateway + APK |
| **Dependency locking** (`.lockfile`, disepakati 2026-12-01, jatuh tempo setelah Fase 10) | Belum dikerjakan | Bukan tugas Fase 14; dicatat untuk koordinator/fase berikutnya |

## 5. Verifikasi akhir Fase 14

- `scripts/check-secrets.sh` — dijalankan atas repo setelah semua edit (lihat `14-IMPLEMENTATION.md` §5 untuk hasil).
- ktlint — tidak berlaku: tidak ada file Kotlin yang disentuh (0 file `.kt` di `git status`).
- Semua nomor baris yang dikutip di dokumen ini dicek ulang dengan `sed -n`/`grep -n` pada 2026-12-02 sebelum laporan ditulis.

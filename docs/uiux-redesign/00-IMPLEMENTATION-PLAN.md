# 00 — Rencana Implementasi UI/UX HariMu (8 Arah)

> **Status:** Fase 0 — Rencana (belum ada kode yang diubah)
> **Tanggal rencana:** 2026-12-03
> **Persetujuan owner:** "OKE BAGUS, KERJAKAN SEMUANYA" — 2026-12-03 ~03:49 WIB, untuk kedelapan arah di bawah
> **Goal:** `goal_37b7363b4ed8` — "Implementasi UI/UX HariMu — 8 Arah"
> **Dokumen riset:** `~/workspace/research_notes/harimu-uiux-directions-v8/report.md` (4 arah v8 + "Sudah TERKUNCI"),
> `.../harimu-uiux-directions-v3/report.md` (CapCut), `...-v4/report.md` (Analog Tape Deck, Pipeline Factory),
> `...-v5/report.md` (Vault Cabinet)
> **Fondasi resmi:** `docs/DESIGN-SYSTEM.md` (Precision Pocket Workshop), repo-root `SKILL.md` (`harimu-android-dev`)
>
> **Batasan Fase 0:** dokumen ini hanya rencana. Tidak ada kode aplikasi yang diubah, tidak ada push,
> tidak ada Gradle/CI yang dijalankan. Setiap fase implementasi (Fase 1–10 di §3) dieksekusi oleh agen
> terpisah, satu fase = satu lingkup, dan setiap fase berakhir dengan build + test hijau (SKILL.md §2 no. 4–5).

## 0.1 Aturan yang mengikat seluruh implementasi (dibaca dulu, dilanggar berarti fase gagal)

1. **ToolRegistry / ToolContract TIDAK BOLEH berubah.** Tidak ada penambahan/penghapusan/perubahan ID tool,
   grup, `Tool` interface, `ToolProgress`, atau perilaku `run()` tool mana pun. Redesign ini murni
   presentasi (layar + komponen), bukan perilaku tool. (SKILL.md §5; `docs/DECISIONS.md` — registry 191
   dikunci `ToolRegistryTest.registryContainsAll191CatalogEntriesAcrossSevenGroups`.)
2. **Tidak ada angka/progres/status palsu.** Setiap indikator yang bergerak (progress bar job, jarum VU,
   "kotak" di ban berjalan, angka KPI, status gateway, hitung mundur sholat) WAJIB dibaca dari sumber
   data nyata yang sudah ada atau yang dibuat di fase terkait. Animasi dekoratif tanpa data = cacat,
   bukan fitur (DESIGN-SYSTEM.md §2; pemilik pernah menghapus satu workspace utuh karena progres
   simulasi — jangan ulangi).
3. **Tidak ada hardcode** warna hex, ukuran font non-`sp`, atau string UI mentah di luar `strings.xml`
   (ID + EN). Semua warna baru lewat `HariMuThemeTokens` / `HariMuColors` di `core/design/Tokens.kt`.
4. **Tidak ada dependensi baru tanpa keputusan tercatat.** Library baru (peta, font tidak berlaku —
   font adalah aset, bukan dependensi) butuh cek lisensi + pencatatan di `docs/LICENSES.md` +
   `docs/DECISIONS.md` sebelum dipakai (SKILL.md §2 no. 7–9).
5. **Tidak ada perubahan struktur proyek/format file** tanpa instruksi eksplisit (SKILL.md §2 no. 3).
   File baru mengikuti paket yang sudah ada (`core/design/<area>/`, `feature/<area>/`).
6. **Performa Compose adalah DoD, bukan bonus** (DESIGN-SYSTEM.md §9): tanpa I/O sinkron di komposisi,
   `collectAsStateWithLifecycle()` saja (0 kemunculan `.collectAsState()` di `app/src/main` hari ini —
   pertahankan), `key` + `contentType` di semua `Lazy*`, state frekuensi tinggi dibaca di fase
   Layout/Draw, bukan Composition.
7. **Aksesibilitas adalah DoD** (DESIGN-SYSTEM.md §10): semua kontrol interaktif ≥ 48 dp (semantics),
   lolos `fontScale = 1.5f`, Light/Dark/AMOLED, TalkBack/contentDescription dari `strings.xml`.
8. **Satu fase = satu lingkup; build hijau di akhir tiap fase.** Perintah verifikasi per fase: `gradle
   :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` + `ktlint` + `scripts/check-secrets.sh`
   (CI `.github/workflows/android-ci.yml` adalah verifikasi utama; verifikasi lokal diizinkan/diharapkan
   per `docs/DECISIONS.md` butir 31). Baseline saat rencana ditulis: **606 unit test + 22 instrumented
   test, 0 gagal**; tidak ada fase yang boleh menurunkan angka ini.
9. **JANGAN PERNAH pakai skill `api-endpoint-creator`** (dikarantina, `Docs/AgentSkills/INDEX.md`).
10. **Navigasi tidak berubah** kecuali dinyatakan eksplisit di fase terkait: 5 tab
    (`HOME`, `CATALOG`, `FAVORITES`, `HISTORY`, `SETTINGS`) + `NUSANTARA` tanpa tab tetap. Jobs tetap
    di `HistoryRoute` (tab Riwayat & Job) — tidak ada tab ke-6. Bila suatu saat owner meminta tab Jobs
    sendiri, itu keputusan terpisah, bukan bagian rencana ini.

---

## 1. Ringkasan 8 arah + patokan

| # | Area (jumlah tool) | Arah (asal) | Inti UI dalam satu kalimat |
|---|---|---|---|
| 1 | VIDEO (30) | **CapCut Mobile Studio** (v3 #03) | Preview besar 55%, toolbar ikon horizontal, timeline mini dengan playhead + handle trim, tombol Ekspor pill hijau. |
| 2 | AUDIO (28) | **Analog Tape Deck** (v4 #01) | VU meter berjarum + rol pita berputar + kenop chunky + tombol transport fisik (REC merah). |
| 3 | CONVERTER + CORE (28 + 24) | **Pipeline Factory** (v4 #04) | 3 stasiun Input → Mesin (ban berjalan) → Output + antrean batch di bawah mesin. |
| 4 | PDF (21) | **Vault Cabinet** (v5 #02) | Lemari baja: laci berlabel kuningan, folder bertab, dokumen berstempel status. |
| 5 | HOME | **Pusat Kendali / Dashboard** (v8) | Grid KPI + sparkline, strip status sistem (gateway LIVE), Akses Cepat, Aktivitas Terbaru; job berjalan hanya satu chip status. |
| 6 | JOBS | **Ruang Job** (v8) | Latar lebih gelap, ringkasan per status, filter chip, daftar job padat + progress/ETA + aksi per job, riwayat per tanggal. |
| 7 | NUSANTARA (13) | **Peta Nusantara** (v8) | Peta kepulauan hidup: pin gempa BMKG berdenyut, chip cuaca per kota, kartu kota dengan 8 waktu sholat + hitung mundur. |
| 8 | IMAGE (47) | **Tumpukan Lapisan** (v8) | Tumpukan kartu operasi yang bisa diseret urutannya dan dimatikan per lapisan; pratinjau + badge ukuran hasil mengikuti tumpukan. |

### Patokan pemilik (mengikat, 2026-12-03 ~03:42 WIB)

- **HOME itu DASHBOARD.** Beranda menjawab "bagaimana keadaan aplikasi saya": angka, status, jalan
  pintas, aktivitas. Bukan umpan tugas, bukan denah, bukan papan, bukan pegboard.
- **UI/UX JOBS BERBEDA DENGAN DASHBOARD — jangan campur.** Jobs menjawab "apa yang sedang dikerjakan
  dan apa yang bermasalah": antrean per status, progress per job, aksi Batal/Ulangi, riwayat. Jobs
  TIDAK menampilkan KPI, sapaan, atau Akses Cepat; dashboard TIDAK menampilkan progress bar job —
  hanya satu chip "N job berjalan" yang menaut ke layar Jobs (`HistoryRoute`).
- **Palet fondasi semua arah** (DESIGN-SYSTEM.md §3 + riset v8): Vermilion `#FF6B2C` (CTA primer),
  TealEmerald `#00BFA5` (sukses), PlusJakartaSans (niat) + JetBrainsMono `tnum` (telemetri),
  permukaan tonal bertingkat tanpa shadow/glassmorphism/gradien aurora, sentuh ≥ 48 dp, WCAG AA,
  motion 150/220/280 ms. Setiap arah memberi dirinya aksen sendiri DI ATAS fondasi ini (lihat §2.9).

### Yang TIDAK termasuk dalam rencana ini

- `PdfStudioScreen` (1.870 baris, workbench PDF lengkap): TIDAK di-restlye di rencana ini; hanya
  `PdfVaultScreen` (hub) yang mendapat bahasa Vault Cabinet. Restyle PdfStudio adalah tindak lanjut
  terpisah bila owner memintanya.
- Tool generik (`ToolScreen`, 664 baris): TIDAK di-fork. Bahasa per area masuk lewat komponen
  presentasi yang sudah ada (slot `ToolWorkspaceSections`, kartu launcher, header) — bukan salinan
  ToolScreen per area.
- CORE (24 tool) sebagai grup: TIDAK mendapat layar sendiri; bahasa Pipeline Factory berlaku untuk
  `UniversalConverterScreen` + kartu launcher converter. Tool CORE tetap memakai `ToolScreen` generik.

---

## 2. Peta file per arah

Konvensi jalur: semua jalur relatif terhadap `~/workspace/harimu/`. Status tiap file:
**U** = ubah (file ada), **B** = baru, **T** = tetap (tidak disentuh fase itu).

### 2.1 Bersama — fondasi (dipakai semua arah; dikerjakan di Fase 1)

| File | Status | Peran dalam redesign |
|---|---|---|
| `app/src/main/java/com/harimu/app/core/design/Tokens.kt` | U | Tambah token aksen per area (lihat §2.9) + token status job + token dashboard (KPI). `HariMuColors` sudah berisi `ElectricOrange`, `TealEmerald`, `DeepObsidian #11141C`, `SlateSurface #171C26`, `AmoledCard #0B0E14`, `AlabasterBg #F6F7FB`, dan `Group*` per grup. |
| `app/src/main/java/com/harimu/app/core/design/Theme.kt` | U (bila perlu) | Hanya bila token baru butuh pemetaan tema Light/Dark/AMOLED (mis. warna Jobs `#0B0E14` = `AmoledCard` yang sudah ada → kemungkinan besar TIDAK perlu diubah). |
| `app/src/main/java/com/harimu/app/core/design/KpiComponents.kt` | B | `KpiCard` (angka besar + delta + sparkline Canvas 24 dp) + `Sparkline` — dipakai Fase 2 (dan hanya Fase 2). |
| `app/src/main/java/com/harimu/app/core/design/StatusComponents.kt` | B | `SystemStatusStrip` (gateway LIVE, penyimpanan, tema) + `JobStatusChip` — dipakai Fase 2 + 3. |
| `app/src/main/res/font/*.ttf` | B (bila diputuskan) | Font display per area, lihat §8.1. Hari ini hanya ada `plus_jakarta_sans.ttf` + `jetbrains_mono.ttf`. |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | U (setiap fase) | 1.240 string masing-masing hari ini; semua string baru masuk keduanya, tanpa kecuali. |
| `docs/DESIGN-SYSTEM.md` | U | §7.2 (urutan HomeScreen berubah total) + §3 (token baru) + §8 (komponen baru) — diperbarui di fase yang mengubahnya. |
| `docs/DECISIONS.md` | U | Semua keputusan §8 dicatat di sini, per fase. |
| `docs/LICENSES.md` | U (bila perlu) | Lisensi font baru (OFL) dan/atau data peta — lihat §8.1 dan §8.2. |

### 2.2 HOME — Pusat Kendali / Dashboard (Fase 2)

Keadaan sekarang (terverifikasi dari kode): `feature/home/HomeScreen.kt` (826 baris) **tidak punya
ViewModel** — `MainActivity.kt:362-390` memanggilnya dengan parameter (`favoriteIds`,
`recentToolIds` dari `historyItems`, `activeJobCount`, `attentionJobCount`,
`gatewayUrl = settings.aiGatewayUrl`, `onOpenJobCenter` → tab `HISTORY`). Bagiannya hari ini:
`HomeDiscoveryHeader`, `HariMuSearchBar`, `HomeJobCenterBanner` (`testTag("home_job_center_banner")`),
`HomeFavoritesSection`, `HomeRecentToolsSection`, `HomeNewToolsSection`, `HomeInlineStatusRow`,
`GroupGridCard`. Urutan ini diatur DESIGN-SYSTEM.md §7.2 — §7.2 harus diperbarui di fase ini.

| File | Status | Perubahan |
|---|---|---|
| `feature/home/HomeScreen.kt` | U | Restruktur total: sapaan + tanggal + strip status sistem → grid KPI 2×2 (HP) / 4 kolom (tablet, `dashboardMaxWidth` 1040 dp sudah ada di token) → Akses Cepat (grid 4×2 dari favorit) → Aktivitas Terbaru (5 item dari riwayat, aksi Buka/Bagikan) → grid 7 grup ringkas (tetap sebagai pintu discovery; `GroupGridCard` dipakai ulang, di-restlye ringan). `HomeJobCenterBanner` diganti satu chip "N job berjalan" → `HistoryRoute`. Pencarian (`HariMuSearchBar`) tetap di atas. |
| `feature/home/HomeViewModel.kt` | B | **Baru — wajib.** HomeScreen hari ini tanpa VM; KPI butuh I/O (Room + disk + gateway) yang DILARANG di komposisi (DESIGN-SYSTEM.md §9.1). VM memuat: KPI (lihat §2.2.1), status gateway, penyimpanan; diekspos sebagai `StateFlow` + `collectAsStateWithLifecycle()`. |
| `core/design/home/DashboardComponents.kt` | B | `DashboardKpiGrid`, `QuickAccessGrid`, `RecentActivityList` (+ `RecentActivityRow` dengan thumbnail 40 dp + jam mono). `KpiCard`/`Sparkline`/`SystemStatusStrip` dari Fase 1 dipakai ulang di sini. |
| `MainActivity.kt` | U | `composable<HomeRoute>`: ganti pemanggilan `HomeScreen(...)` ke versi baru (parameter KPI diganti VM; `onOpenJobCenter` tetap → tab `HISTORY`). |
| `app/src/test/.../HomeCatalogDiscoveryTest.kt` | U | TestTag lama (`home_discovery_header`, `home_job_center_banner`, `group_card_*`, `home_fav_*`, `home_recent_*`, `home_new_*`) yang dihapus/diganti harus diperbarui; testTag baru untuk KPI/strip/aktivitas ditambahkan. |
| `app/src/test/.../HomeDashboardViewModelTest.kt` | B | Unit test VM: agregasi KPI dari DAO palsu, pemuatan gateway, penyimpanan (IO dipisah, bukan di komposisi). |

#### 2.2.1 Sumber data KPI (sudah ada — TIDAK ada sumber baru)

| KPI riset | Sumber data nyata (terverifikasi) | Catatan |
|---|---|---|
| Tool Dipakai Minggu Ini | `HistoryDao.observeAll()` → hitung `toolId` distinct dengan `createdAt` 7 hari terakhir (di VM, `Dispatchers.IO`). `HistoryEntity` punya `toolId` + `createdAt`. | Tanpa query DAO baru (agregasi di VM atas daftar yang sudah diobservasi; daftar riwayat terbatas — bila tumbuh besar, tambah query `COUNT` di Fase 2, tanpa migrasi). |
| Job Selesai | `JobDao.observeAll()` → hitung `status == STATUS_SUCCEEDED` (konstanta di `ToolJobWorker`). | Sama seperti di atas; query `COUNT` adalah opsional Fase 2. |
| Penyimpanan Terpakai | `FileStorageManager.tempCacheSizeBytes()` (+ `availableDiskSpaceBytes()`) — **IO, wajib di VM**, pola sudah ada di `SettingsScreen.refreshStorageAndModels()`. | Tampilkan "2,1 GB / 8 GB" dari angka nyata; jangan hardcode kapasitas. |
| Kuota AI | `AiClient.quota(): AiQuota` (`GET /v1/quota` → `used`/`limit`/`resetsInSec`) — **sudah ada** (`core/ai/AiClient.kt:95,408`). | Bila gateway tidak terjangkau / URL kosong: kartu KPI menampilkan status jujur ("Kuota tidak tersedia — gateway belum diatur"), BUKAN angka palsu. |
| Strip status: Gateway LIVE | Jalur baca yang sama dengan `ApiDiagnosticsCard` (Settings) + `ProviderHealthRecorder`/`ProviderHealthDao`. | **Catatan:** `ProviderHealthDao` hari ini hanya `suspend getById/getAll` (tanpa `Flow`). Fase 2 memilih salah satu: (a) tambah query `observeById` (Flow, aditif, tanpa migrasi), atau (b) muat sekali saat resume di VM. Putuskan di Fase 2, catat di DECISIONS.md. |
| Aktivitas Terbaru (5 item) | `WorkspaceRepository.historyFlow` (`HistoryDao.observeAll()`, sudah ada) → 5 terbaru, aksi Buka/Bagikan memakai `ToolResultComponents` yang sudah ada. | — |
| Akses Cepat | `FavoriteDao.observeFavoriteIds()` (sudah dipakai HomeScreen hari ini). | — |

### 2.3 JOBS — Ruang Job (Fase 3)

Keadaan sekarang (terverifikasi): `feature/history/HistoryScreen.kt` (938 baris) **SUDAH** menjadi Job
Center: `JobCenterFilter` (`ALL`, `ACTIVE`, `ATTENTION`, `HISTORY`, `UPLOADS`),
`JobCenterOverviewRow` + `OverviewStatTile`, `FilterChip`, dan aksi sudah terhubung
(`onCancel` → `jobManager.cancelJob`, `onRetry` → `jobManager.retryJob`,
`onDelete` → `jobManager.deleteJob`, upload → `retryCloudUpload` / `uploadQueue.retryFailed()`).
`core/jobs/JobManager.kt` menyediakan `observeAllJobs()`, `cancelJob()`, `retryJob()`,
`deleteJob()`; status di `ToolJobWorker`: `QUEUED`, `PREPARING`, `RUNNING`, `SUCCEEDED`,
`FAILED`, `CANCELLED`, `INTERRUPTED`. **Fase ini adalah restyle + pendensaan, bukan layar baru.**

| File | Status | Perubahan |
|---|---|---|
| `feature/history/HistoryScreen.kt` | U | Bahasa Ruang Job: latar `#0B0E14` (token `AmoledCard` yang sudah ada) di mode gelap / `#FFFFFF` terang; ringkasan 4 angka (Berjalan · Menunggu · Selesai · Gagal) di atas; filter chip status; daftar job padat (ikon 36 dp, nama job + nama file mono, progress bar penuh lebar di bawah nama, persen + ETA mono di kanan); baris gagal (tint merah + pesan error 1 baris + tombol Ulangi); riwayat dikelompokkan per tanggal; empty state jujur ("Tidak ada job berjalan"). |
| `core/design/jobs/JobCenterComponents.kt` (628 baris) | U | Perluas: `JobRow` padat (progress + aksi Batal/Ulangi/Buka/Bagikan sebagai ikon 48 dp), `JobStatusSummary`, `JobFilterChips`. Bila file membengkak, pecah `JobRowComponents.kt` baru — putuskan di Fase 3. |
| `core/data/Daos.kt` | U (opsional) | Tambah query `COUNT` per status BILA agregasi di VM terbukti berat; aditif, tanpa migrasi. Default: agregasi dari `observeAll()` di layar (sudah mengalir). |
| `app/src/test/.../JobCenterAndMigrationTest.kt` + `JobQueueAndManagerTest.kt` | U | Perbarui asersi tampilan bila testTag berubah; perilaku batal/ulangi/hapus TIDAK boleh berubah. |
| `MainActivity.kt` | T | `HistoryRoute` + tab `HISTORY` tetap; tidak ada rute baru. |

**Pemetaan filter (riset → status nyata):** Semua = `ALL`; Berjalan = `RUNNING` + `PREPARING`;
Menunggu = `QUEUED`; Selesai = `SUCCEEDED`; Gagal = `FAILED` + `INTERRUPTED` (perlu perhatian).
`ATTENTION` lama dipetakan ke Gagal. Bagian `UPLOADS` tetap apa adanya (di luar bahasa Ruang Job,
tetapi tidak dihapus — upload adalah pekerjaan juga).

### 2.4 VIDEO — CapCut Mobile Studio (Fase 4)

Keadaan sekarang (terverifikasi): `feature/studios/VideoEditorScreen.kt` (751 baris) dengan
`PortraitLayout` + `LandscapeLayout`, `VideoPreview` (550 baris), `TimelineTrack` (592),
`ClipInspector` (510), `ExportDialog` (302), `SavedProjectsDialog`; proyek tersimpan di
`VideoProjectDao` (Room); ekspor lewat `Media3TransformerEngine` (`core/media/`, skill
`media3-transformer-editing`). `feature/studios/VideoForgeScreen.kt` adalah hub 30 tool VID dengan
`core/design/video/ToolLauncherCard.kt` (465).

| File | Status | Perubahan |
|---|---|---|
| `feature/studios/VideoEditorScreen.kt` | U | Layout CapCut: preview 55% atas → toolbar ikon horizontal yang bisa di-scroll (Potong, Teks, Stiker, Efek, Audio, Filter — **hanya sebagai pintasan ke aksi `ClipInspector`/parameter yang sudah ada; TIDAK ada operasi edit baru**) → timeline mini bawah dengan playhead + handle trim → tombol Ekspor pill hijau besar di kanan atas (membuka `ExportDialog` yang sudah ada; alur ekspor tidak berubah). |
| `core/design/video/VideoToolToolbar.kt` | B | Toolbar ikon bulat + label kecil + slider besar ramah jempol + chip template (chip hanya tampil bila template/preset-nya memang ada — jangan tampilkan chip mati). |
| `core/design/video/TimelineTrack.kt` | U | Restyle ke timeline mini CapCut: thumbnail klip + playhead kuning + handle trim. Thumbnail diekstrak asinkron (skill `media3-inspector-metadata-thumbnails`, cache, `Dispatchers.IO`); bila ekstraksi gagal/lambat → blok warna + timecode (fallback jujur, bukan placeholder palsu). |
| `core/design/video/VideoPreview.kt` | U | Chrome preview CapCut (tombol play di tengah, timecode mono besar); pemutar tetap ExoPlayer yang sama, `release()` di `DisposableEffect.onDispose`. |
| `core/design/video/ClipInspector.kt` | U | Panel inspector mengikuti bahasa CapCut (slider besar, field angka mono); parameter & validasi tidak berubah. |
| `core/design/video/ExportDialog.kt` | U | Restyle tombol/panel saja; logika ekspor (Media3 Transformer, progress, cancel, cleanup) tidak berubah. |
| `core/design/video/ToolLauncherCard.kt` | U | Kartu launcher hub VideoForge memakai aksen video (lihat §2.9). |
| `feature/studios/VideoForgeScreen.kt` | U | Header hub mengikuti bahasa video; daftar tool tetap dari `ToolRegistry`. |
| `app/src/test/.../VideoEditorComponentsTest.kt`, `VideoForgeScreenTest.kt`, `VideoForgeBatch1Test.kt`, `VideoForgeBatch2AndEditorTest.kt`, `VideoAuditB6Test.kt` | U | Perbarui testTag/asersi tampilan; perilaku trim/ekspor/proyek tidak berubah. |

### 2.5 AUDIO — Analog Tape Deck (Fase 5)

Keadaan sekarang (terverifikasi): `feature/studios/AudioStudioScreen.kt` (1.120 baris) dengan
`AudioTimelineTrackRow` (441), `AudioClipInspector` (416), `AudioStudioExportDialog` (276),
`AudioTimelineModels.kt` (175, `WaveformOverlaySpec`), `AudioForgeVisualPreviews.kt` (658),
`clipWaveforms` via `vm.ensureClipWaveforms()`; playback via `AudioStudioPlaybackController`.
**TIDAK ADA** VU meter, rol pita, atau kenop putar di kode hari ini (grep 0 hasil) — ketiganya
komponen BARU. Layar hari ini adalah timeline multi-track ala DAW; bahasa Tape Deck adalah
reskin + komponen baru di atas ViewModel/engine yang sama.

| File | Status | Perubahan |
|---|---|---|
| `feature/studios/AudioStudioScreen.kt` | U | Atas: panel VU meter ganda; tengah: "kaset"/rol pita (label track = judul klip/proyek aktif); bawah: deretan kenop (Volume, Kecepatan, Pitch — terikat ke parameter playback yang sudah ada) + tombol transport fisik (REC merah, PLAY, STOP — memanggil `AudioStudioPlaybackController` yang sudah ada). Timeline multi-track tetap ada di bawah/belakang panel Tape Deck (jangan hapus — itu alat kerja yang sudah ada; Tape Deck adalah kulit + panel, bukan pengganti timeline). |
| `core/design/audio/AnalogTapeComponents.kt` | B | `VuMeter` (Canvas: jarum + zona merah + skala dB), `TapeReel` (Canvas: 2 rol berputar saat play/record), `RotaryKnob` (drag melingkar → nilai; semantics progress + dukungan keyboard), `TransportButton` (tombol timbul, translate 2 px saat ditekan). |
| `core/design/audio/AudioTimelineTrack.kt` | U | Aksen Tape Deck pada track (warna waveform per track tetap; header track memakai bahasa panel kayu/krem sesuai tema). |
| `core/design/audio/AudioClipInspector.kt` | U | Inspector mengikuti bahasa panel (kenop menggantikan sebagian slider vertikal di mana cocok; validasi tidak berubah). |
| `core/design/audio/AudioToolLauncherCard.kt` | U | Kartu launcher hub AudioForge memakai aksen audio. |
| `feature/studios/AudioForgeScreen.kt` | U | Header hub mengikuti bahasa audio; daftar rekaman tampil sebagai "rak kaset" (label per rekaman dari metadata yang sudah ada). |
| `app/src/test/.../AudioForgeAndStudioTest.kt`, `AudioAuditB7Test.kt` | U | Perbarui asersi tampilan. |
| `app/src/test/.../AnalogTapeComponentsTest.kt` | B | Unit test: pemetaan level→sudut jarum, nilai knob (drag→nilai), state transport. |

**Sumber level jarum VU (risiko — lihat §5.2):** jarum WAJIB digerakkan data nyata. Opsi berurutan:
(a) amplitudo waveform klip pada posisi playhead (`clipWaveforms` sudah ada di VM — tersedia, jujur);
(b) level playback ExoPlayer bila API-nya tersedia (perlu verifikasi di Fase 5).
Bila keduanya tidak memungkinkan, jarum TIDAK bergerak mengikuti musik — tampilkan level statis
dari puncak waveform klip (jujur) dan catat di DECISIONS.md. Jangan pernah menggerakkan jarum
dengan angka acak/sinus palsu.

### 2.6 CONVERTER + CORE — Pipeline Factory (Fase 6)

Keadaan sekarang (terverifikasi): `feature/studios/UniversalConverterScreen.kt` (740 baris) dengan
`ConverterModeSwitcher`, `ConverterWorkbenchPane`, `ConverterWorkflowsPane`,
`ConverterWorkflowSection`, `ConverterJobQueueSection` (dari `core/design/converter/`),
`uploadQueue.tasksFlow`; `core/design/converter/ConverterComponents.kt` (881) +
`ConverterQueueComponents.kt` (652). Tool CNV (28) sebagian ToolScreen, sebagian workbench ini.

| File | Status | Perubahan |
|---|---|---|
| `feature/studios/UniversalConverterScreen.kt` | U | Layout 3 stasiun: 01 Input (daftar file masuk + format asal + tombol "Tambah File") → 02 Mesin (kartu proses besar; progress sebagai "ban berjalan" yang digerakkan progress nyata `ToolProgress`/JobManager) → 03 Output (file selesai + format tujuan + aksi Bagikan/Simpan/Konversi Lagi). HP: vertikal dengan panah ke bawah. Antrean batch di bawah mesin (memakai `ConverterJobQueueSection` yang sudah ada). |
| `core/design/converter/PipelineStationComponents.kt` | B | `StationCard` (nomor 01/02/03 + nama stasiun), `ConveyorProgress` (progress bar ban berjalan + "kotak" file yang bergerak mengikuti persen nyata), `FormatChip` (mono `MP4 → MP3`). |
| `core/design/converter/ConverterComponents.kt` | U | Komponen workbench memakai bahasa pabrik (aksen safety yellow/steel blue — lihat §2.9); logika konversi tidak berubah. |
| `core/design/converter/ConverterQueueComponents.kt` | U | Antrean batch sebagai daftar di bawah mesin; status per file dari `JobManager`/antrean yang sudah ada. |
| `app/src/test/.../UniversalConverterTest.kt`, `ConverterSuiteTest.kt`, `ConverterCoreTest.kt`, `ConverterAndRegistryTest.kt` | U | Perbarui asersi tampilan; perilaku konversi tidak berubah. |

**Batas cakupan:** tool CORE (24) TIDAK mendapat reskin per-tool; `ToolScreen` generik tetap.
"Stasiun-stasiun pabrik" untuk CORE dicatat sebagai tindak lanjut, bukan fase ini.

### 2.7 PDF — Vault Cabinet (Fase 7)

Keadaan sekarang (terverifikasi): `feature/studios/PdfVaultScreen.kt` (279 baris) dengan enum
`PdfVaultCategory` (5 kategori: `PAGES_ORGANIZE`, `SECURITY_PRIVACY`, `OCR_AI`,
`CONVERT_COMPRESS`, `FORMS_FINISHING`), `categorizePdfTool()` (pemetaan PDF-01..PDF-21),
`PdfVaultHeroCard`, `launchStudio(PdfStudioTab, toolId)`; `core/design/pdf/PdfVaultLauncherCard.kt`
(464), `PdfDocumentPreview.kt` (692), `PdfPageOrganizerComponents.kt` (667).
`PdfStudioScreen.kt` (1.870 baris) adalah workbench — **TIDAK disentuh fase ini**.

| File | Status | Perubahan |
|---|---|---|
| `feature/studios/PdfVaultScreen.kt` | U | Bahasa Vault Cabinet: header brankas (dial kombinasi dekoratif kecil — statis, BUKAN kontrol fungsional palsu) → lemari dengan laci berlabel kuningan → dalam laci terbuka: folder bertab (tool kategori itu, routing ke `PdfStudioRoute` yang sudah ada) → daftar dokumen di laci dengan stempel status. |
| `core/design/pdf/VaultDrawerComponents.kt` | B | `VaultDrawer` (laci + pegangan + pelat kuningan), `FolderTabRow`, `StampBadge` (cap miring: DITANDATANGANI/TERENKRIPSI/TERKOMPRES/ASLI), `VaultDocumentRow` (dokumen + stempel + ukuran mono). |
| `core/design/pdf/PdfVaultLauncherCard.kt` | U | Kartu launcher hub PDF memakai aksen brankas/kuningan. |
| `app/src/test/.../PdfVaultTest.kt`, `PdfVaultAndStudioTest.kt` | U | Perbarui asersi tampilan; routing kategori→studio tidak berubah. |
| `app/src/test/.../VaultStampMappingTest.kt` | B | Unit test murni: pemetaan `toolId` → stempel (lihat di bawah). |

**Dua keputusan yang harus dicatat di DECISIONS.md pada Fase 7:**
1. **Jumlah laci:** riset v5 menggambarkan 3 laci (Dokumen Aktif, Ditandatangani, Arsip), tetapi kode
   punya 5 kategori yang menggerakkan routing. **Keputusan rencana: 5 laci = 5 kategori yang sudah
   ada** (enum tidak diubah; label laci = nama kategori). Mengubah enum menjadi 3 laci akan mengubah
   routing tool — dilarang §0.1 no. 1.
2. **Sumber daftar dokumen + stempel:** tidak ada tabel "dokumen PDF" di Room. Daftar dokumen =
   `JobDao.observeAll()` difilter `groupName == "PDF"` + `status == SUCCEEDED` (hasil job PDF yang
   masih ada di disk; bila file output terhapus → tampilkan banner `R.string.job_file_missing`
   sesuai DESIGN-SYSTEM.md §8.2, tanpa tombol mati). Stempel diturunkan dari `toolId` job:
   PDF-11/12 → DITANDATANGANI; PDF-13/14 → TERENKRIPSI; PDF-09 → TERKOMPRES (dengan ukuran
   sebelum→sesudah bila `summary` menyediakannya); lainnya → ASLI. **Pemetaan ini harus diverifikasi
   terhadap `feature/tools/PdfVaultTools.kt` di Fase 7** — bila satu tool ternyata tidak melakukan
   apa yang diklaim stempelnya, stempel itu tidak dipakai untuk tool tersebut.

### 2.8 NUSANTARA — Peta Nusantara (Fase 8)

Keadaan sekarang (terverifikasi): `feature/nusantara/NusantaraHubScreen.kt` (529 baris):
`LazyColumn` + `LazyRow`, `QuickAccessChipCard`, `LiveQuakeBanner` (loading/error via
`UtilityLoadingCard`/`UtilityErrorCard`), `UtilityDirectoryCard`; data dari `AppContainer`:
`earthquakes` (`EarthquakeRepository`, cache `ApiCache`), `weather` (`WeatherRepository`),
`prayerTimes` (`PrayerTimesRepository`). Layar turunan tetap ada: `EarthquakeScreen`,
`WeatherScreen` (`BmkgWeatherRoute`), `PrayerTimesScreen`, `RegionsScreen`, dll.
Model data (terverifikasi): `Earthquake` (`magnitude`, `depth`, `region`, `date`, `time`,
`dateTime`, `coordinates: String`, `potential`, `felt`, `shakemap`) — koordinat berupa string
"lat,lon" BMKG; `PrayerSchedule` (8 waktu sebagai string: `imsak`, `subuh`, `terbit`, `dhuha`,
`dzuhur`, `ashar`, `maghrib`, `isya`); `PrayerTimesViewModel` punya `schedule`, `cityQuery`,
`selectPresetCity()` — **tetapi TIDAK punya logika "sholat berikutnya + hitung mundur"**.

| File | Status | Perubahan |
|---|---|---|
| `feature/nusantara/NusantaraHubScreen.kt` | U | Bagian atas hub menjadi peta: peta memenuhi ~70% tinggi + pin gempa (lingkaran merah berangka magnitudo; cincin berdenyut untuk gempa < 1 jam) + chip cuaca kota besar + penanda kota terpilih → kartu kota di bawah peta (jadwal sholat 8 waktu grid 4×2 + berikutnya disorot + hitung mundur + cuaca + gempa terdekat) + chip kota (Jakarta, Bandung, Surabaya, Medan, Makassar). Tombol lapisan (Gempa, Cuaca, Sholat). Kartu direktori (`UtilityDirectoryCard`) TETAP di bawah peta — tidak ada tool yang kehilangan pintu masuk. |
| `feature/nusantara/NusantaraHubViewModel.kt` | U | State baru: kota terpilih, lapisan aktif, pin gempa terpilih; memuat `recent()` gempa + cuaca per kota preset + jadwal kota terpilih (memakai repository yang sudah ada; tanpa endpoint baru). |
| `core/design/nusantara/NusantaraMap.kt` | B | Peta skematik Indonesia (Canvas + `Path`, `drawWithCache`): garis pantai sederhana dari data aset (lihat §8.2), proyeksi equirectangular pada bbox Indonesia (~95°BT–141°BT, 6°LU–11°LS), zoom/pan (gestur; baca posisi hanya di fase Layout/Draw), pin gempa + chip cuaca sebagai node dengan semantics (bukan sekadar gambar). |
| `core/design/nusantara/NusantaraCityCard.kt` | B | Kartu kota: grid 8 waktu sholat + sorotan berikutnya + hitung mundur (teks mono, diperbarui tiap menit) + cuaca + gempa terdekat. |
| `core/prayer/NextPrayer.kt` | B | **Fungsi murni** `nextPrayer(schedule: PrayerSchedule, now: LocalTime): NextPrayer?` + `countdownMinutes(...)`: parse string "HH:mm" → `LocalTime`; bila jadwal hari ini sudah lewat semua → kembalikan sholat pertama besok (Subuh) dengan penanda "besok". Tanpa Android framework → unit test murni. |
| `app/src/main/assets/nusantara_map.json` | B | Garis pantai Indonesia yang disederhanakan (lihat §8.2 untuk sumber + lisensi). Bila aset ini tidak bisa dibuat dengan lisensi yang jelas, fallback = bentuk kepulauan abstrak (tanpa klaim geografis) — lihat §5.8. |
| `app/src/test/.../NusantaraMapProjectionTest.kt` | B | Unit test: lat/lon → titik peta (batas bbox, kota preset, gempa contoh), parsing string koordinat BMKG (valid/tidak valid → pin dilewati, bukan crash). |
| `app/src/test/.../NextPrayerTest.kt` | B | Unit test: berikutnya sebelum/sesudah tiap waktu, tengah malam, jadwal kosong. |
| `app/src/test/.../NusantaraTest.kt`, `NusantaraAndUtilitiesUiTest.kt`, `NusantaraPhase2Test.kt`, `PrayerTimesTest.kt`, `PrayerTimesLastCityTest.kt` | U | Perbarui asersi tampilan hub; `LiveQuakeBanner` dan layar turunan tidak berubah perilakunya. |

### 2.9 IMAGE — Tumpukan Lapisan (Fase 9)

Keadaan sekarang (terverifikasi — DUA sistem lapisan yang berbeda, jangan dicampur):
- **(a) Lapisan komposisi — SUDAH ADA.** `feature/studios/ImageMatrixScreen.kt` (621 baris,
  IMG-47 Image Matrix Studio): `state.layers`, `moveLayer(id, delta)` (ubah urutan z),
  `toggleVisibility(id)` (flag `visible`), `ImageMatrixLayerRow`, tab `LAYERS`, undo/redo,
  checkerboard transparansi, zoom, drag-to-move. Komponen di
  `core/design/image/ImageMatrixComponents.kt` (934) + `ImagePreviewComponents.kt` (1.158).
- **(b) Lapisan operasi — BELUM ADA.** Riset v8 ("tiap langkah edit adalah kartu lapisan:
  Potong → Ubah Ukuran → Kompres → Watermark; susun ulang, matikan, pratinjau mengikuti
  tumpukan") adalah **model baru**: urutan operasi pada SATU gambar dengan pratinjau +
  badge ukuran hasil. Tidak ada model ini di kode hari ini; IMG tool (47) hari ini adalah
  `ToolScreen` parameter-driven + `ImageMatrixScreen` komposisi.

| File | Status | Perubahan |
|---|---|---|
| `feature/studios/ImageMatrixScreen.kt` | U | Panel LAYERS di-restlye ke bahasa Tumpukan Lapisan: kartu lapisan dengan handle seret (6 titik), saklar mata (memakai `toggleVisibility` yang sudah ada), indikator urutan (memakai `moveLayer` yang sudah ada), kartu yang dimatikan redup 40%. Engine/VM tidak berubah. |
| `core/design/image/ImageMatrixComponents.kt` | U | `ImageMatrixLayerRow` → kartu tumpukan (handle + saklar + urutan); pratinjau tetap Coil `AsyncImage`. |
| `core/image/ImageOperationStack.kt` | B | **Model murni baru** (tanpa Compose/Android): `ImageOperation` (sealed: `Crop`, `Resize`, `Compress`, `Watermark`, `Rotate`, `Filter` — parameter memakai tipe yang sudah dipakai IMG tool), `ImageOperationStack` (daftar terurut + `move(id, delta)` + `toggle(id)` + `remove(id)` + `add(op)` + `applyOrder()`), dan aturan: lapisan yang dimatikan dilewati; urutan atas→bawah = urutan penerapan. Unit test murni. |
| `core/design/image/OperationStackPanel.kt` | B | Panel tumpukan operasi: kartu lapisan (handle seret 1:1 + spring 220 ms saat dilepas, saklar visibilitas 150 ms), tombol "+ Tambah Langkah" (sheet daftar operasi), tombol Ekspor Vermilion, toggle cepat "tumpukan hidup/mati" (lihat asli), badge ukuran hasil mono. |
| `feature/studios/ImageOperationStackScreen.kt` | B | Alur baru dari `ImageForgeScreen`: pilih gambar → tumpukan operasi → pratinjau → Ekspor (memakai engine gambar yang sudah ada per operasi; TIDAK ada engine baru). Daftarkan rute di `MainActivity.kt` (`@Serializable data object ImageOperationStackRoute` + `composable<>`). |
| `feature/studios/ImageForgeScreen.kt` | U | Tambah pintu masuk "Tumpukan Operasi" + header hub mengikuti bahasa lapisan. |
| `core/design/image/ImageToolLauncherCard.kt` | U | Kartu launcher hub Image memakai aksen lapisan. |
| `MainActivity.kt` | U | Satu rute baru (`ImageOperationStackRoute`) — satu-satunya rute baru di seluruh rencana. |
| `app/src/test/.../ImageOperationStackTest.kt` | B | Unit test model: urutan penerapan, toggle dilewati, move, hapus, tambah, stack kosong. |
| `app/src/test/.../ImageForgeAndMatrixTest.kt`, `ImageAuditB8Test.kt`, `ImageGeometryGoldenTest.kt` | U | Perbarui asersi tampilan panel LAYERS; perilaku komposisi tidak berubah. |

**Aturan pratinjau operasi (risiko — lihat §5.9):** pratinjau dihitung ulang dari tumpukan dengan
debounce (±300 ms) di `Dispatchers.Default`, memakai decode subsampling (jangan pernah memuat
bitmap penuh ke memori — SKILL.md §8), cache hasil antara; badge ukuran hasil = hasil encode nyata
(JPEG/PNG/WebP sesuai format) bila biayanya wajar, ATAU estimasi jujur berlabel "perkiraan" bila
encode penuh terlalu berat — putuskan di Fase 9, catat di DECISIONS.md. Jangan tampilkan angka
ukuran yang ditebak tanpa label.

### 2.10 Token aksen per area (Fase 1 — nilai dari riset, dipetakan ke Light/Dark)

Nilai hex di bawah disalin dari riset v3/v4/v5/v8. Token disimpan sebagai pasangan
Light/Dark di `Tokens.kt` (seperti `ElectricOrange`/`ElectricOrangeDark` yang sudah ada) dan
selalu dirender lewat `contrastSafeAccent()` untuk teks/ikon kecil (DESIGN-SYSTEM.md §3.3).

| Area | Token baru (nama yang diusulkan) | Nilai riset | Catatan |
|---|---|---|---|
| VIDEO | `CapCutPurple #7C5CFF`, `CapCutPink #FF2E63`, `CapCutExportGreen #00D26A` | v3 #03 | Sama di Light/Dark (riset: "aksen sama"). Latar editor `#000000` = `PureBlack` (sudah ada). |
| AUDIO | `TapeVuOrange #E86A33`, `TapeRecordRed #C1272D`, `TapeNeedleCream #FFF3D6`, `TapeWood #8B5E3C` | v4 #01 | Latar krem `#F5EFE6` / cokelat `#1C1712` sebagai varian tema area (bukan tema global). |
| CONVERTER | `PipelineSafetyYellow #FACC15`, `PipelineSteelBlue #2563EB` | v4 #04 | Latar `#F1F5F9` / `#0F172A`. |
| PDF | `VaultBrass #B7791F`, `VaultStampRed #DC2626`, `VaultSealGreen #16A34A` | v5 #02 | Latar baja `#EDF1F5` / `#0F172A`. |
| HOME | (tidak ada token baru) | v8 | Memakai `ElectricOrange` + `TealEmerald` + `info #38BDF8` (sudah ada sebagai `semantic.info`? — verifikasi di Fase 1; bila belum ada, tambah). |
| JOBS | (tidak ada token baru) | v8 | Latar gelap `#0B0E14` = `AmoledCard` (sudah ada); status: berjalan `#38BDF8`, menunggu abu, selesai `TealEmerald`, gagal `#F04438` — tambah sebagai `JobStatusColors` bila belum ada di `semantic`. |
| NUSANTARA | `MapSeaDark #0E1A24`, `MapLandDark #1E3A2F`, `MapQuakeRed #F04438`, `MapPrayerGold #E8B84B` (+ varian terang `#DCE9F2` / `#BFE3C6`) | v8 | Warna peta adalah data (laut/darat), bukan hiasan — disimpan sebagai token peta, bukan token umum. |
| IMAGE | (tidak ada token baru) | v8 | Memakai `ElectricOrange` (lapisan aktif) + `TealEmerald` (pratinjau) + amber peringatan (sudah ada `semantic.warning`). |

---

## 3. Urutan fase implementasi

Fase 0 = dokumen ini. **Fase 1 adalah gerbang: tidak ada fase area yang dimulai sebelum Fase 1
hijau.** Setelah Fase 1, Fase 2–7 (restyle, risiko rendah) dapat dikerjakan berurutan oleh satu
agen — atau paralel oleh agen berbeda karena menyentuh file yang hampir tidak bertumpang tindih
(kecuali `strings.xml` + `MainActivity.kt`; bila paralel, koordinasikan kedua file itu).
Fase 8 dan 9 (model baru, risiko tertinggi) dikerjakan SETELAH Fase 2–7, satu per satu, dengan
gerbang keputusan di awal masing-masing (lihat §3.8, §3.9).

| Fase | Nama | Cakupan (1 kalimat) | Dependensi |
|---|---|---|---|
| **1** | **Fondasi: token, komponen bersama & keputusan font** | Tambah token aksen/status per area + `KpiComponents` + `StatusComponents` + putuskan font display (tambah file font OFL atau pakai PlusJakartaSans) + catat semua keputusan. | — (gerbang untuk semua) |
| **2** | **HOME — Pusat Kendali (Dashboard)** | Restruktur `HomeScreen` jadi dashboard (KPI + strip status + Akses Cepat + Aktivitas Terbaru) dengan `HomeViewModel` baru; perbarui DESIGN-SYSTEM.md §7.2. | Fase 1 |
| **3** | **JOBS — Ruang Job** | Restyle `HistoryScreen` jadi Ruang Job (latar gelap, ringkasan status, filter, baris job padat + aksi, riwayat per tanggal); rute/tab tidak berubah. | Fase 1 |
| **4** | **VIDEO — CapCut Mobile Studio** | Restyle `VideoEditorScreen` (preview 55% + toolbar ikon + timeline mini + Ekspor pill) + kartu launcher hub video. | Fase 1 |
| **5** | **AUDIO — Analog Tape Deck** | Komponen baru `VuMeter`/`TapeReel`/`RotaryKnob`/`TransportButton` + restyle `AudioStudioScreen` dan hub audio. | Fase 1 |
| **6** | **CONVERTER+CORE — Pipeline Factory** | Restyle `UniversalConverterScreen` jadi 3 stasiun + ban berjalan (progress nyata) + antrean batch. | Fase 1 |
| **7** | **PDF — Vault Cabinet** | Restyle `PdfVaultScreen` jadi lemari (5 laci = 5 kategori) + folder bertab + daftar dokumen berstempel (pemetaan toolId→stempel terverifikasi). | Fase 1 |
| **8** | **NUSANTARA — Peta Nusantara** | Peta skematik Canvas + pin gempa + chip cuaca + kartu kota (8 waktu sholat + hitung mundur via fungsi murni baru); gerbang peta di awal fase. | Fase 1; (disarankan setelah Fase 2–7) |
| **9** | **IMAGE — Tumpukan Lapisan** | Restyle panel LAYERS `ImageMatrixScreen` + model baru `ImageOperationStack` + layar alur operasi baru (1 rute baru). | Fase 1; (disarankan setelah Fase 2–7) |
| **10** | **Finalisasi: aksesibilitas, performa & rilis internal** | Sapuan aksesibilitas (fontScale 1.5, TalkBack, 3 tema) + audit performa + paritas string ID/EN + pembaruan DESIGN-SYSTEM.md/DECISIONS.md + CI hijau penuh + cek ukuran APK. | Fase 1–9 |

### 3.1 Fase 1 — Fondasi (gerbang)

**Tujuan:** semua fase area memakai token/komponen/keputusan yang sama; tidak ada fase yang
menemukan sendiri warna/font/stringnya.
**Cakupan:**
- Tambah token §2.10 ke `Tokens.kt` (+ `JobStatusColors` bila belum ada; verifikasi `semantic.info`
  `#38BDF8`).
- Buat `core/design/KpiComponents.kt` (`KpiCard` + `Sparkline` Canvas + `drawWithCache`) dan
  `core/design/StatusComponents.kt` (`SystemStatusStrip`, `JobStatusChip`) dengan `@Preview`
  tiap state (skill `compose-component-design` §8: preview tiap state + tiap slot opsional kosong).
- **Keputusan font (§8.1):** per area display font riset (Poppins 700 video, Fraunces 600 audio,
  Archivo 700 converter, Barlow 700 PDF) — (a) tambah 4 file TTF OFL ke `res/font/` + entri
  `FontFamily` di `Tokens.kt` + catat di `LICENSES.md` + ukur dampak APK; ATAU (b) pakai
  `PlusJakartaSans` Bold/ExtraBold sebagai display di semua area (nol biaya, karakter lebih lemah).
  Putuskan di Fase 1, catat di DECISIONS.md; JANGAN menunda ke fase area.
- Tambah string batch 1 (nama komponen bersama) ID + EN.
- Perbarui DESIGN-SYSTEM.md §3 (token baru) + §8 (komponen baru).
- **DoD:** ktlint 0; `DesignSystemComponentTest` hijau; preview komponen baru lolos di Light/Dark/
  AMOLED + `fontScale 1.5f`; tidak ada perubahan visual pada layar yang sudah ada (komponen baru
  belum dipakai layar mana pun — kecuali token yang ditambahkan tidak dipakai di mana pun).

### 3.2 Fase 2 — HOME Dashboard

**Cakupan:** §2.2. **Dependensi:** Fase 1. **Urutan di dalam fase:** (a) `HomeViewModel` + sumber
data KPI (agregasi DAO di IO; `AiClient.quota()`; `tempCacheSizeBytes()`; status gateway —
pilih (a)/(b) §2.2.1); (b) komponen dashboard (`DashboardComponents.kt`); (c) restruktur
`HomeScreen` (hapus `HomeJobCenterBanner` → chip; `HomeDiscoveryHeader` tetap; grid grup tetap
di bawah); (d) `MainActivity` wiring; (e) perbarui `HomeCatalogDiscoveryTest` + test VM baru;
(f) perbarui DESIGN-SYSTEM.md §7.2 (urutan Home baru).
**DoD:** KPI menampilkan angka nyata (uji dengan data palsu di VM test); gateway kosong → status
jujur; 0 string hardcode; `HomeCatalogDiscoveryTest` hijau; layar lolos fontScale 1.5 + 3 tema.

### 3.3 Fase 3 — JOBS Ruang Job

**Cakupan:** §2.3. **Dependensi:** Fase 1. **Urutan:** (a) komponen `JobRow`/`JobStatusSummary`/
`JobFilterChips` (isolasi rekomposisi: progress dibaca di Draw — DESIGN-SYSTEM.md §9.2);
(b) restyle `HistoryScreen` (pemetaan filter §2.3; riwayat per tanggal); (c) perbarui
`JobCenterAndMigrationTest` + `JobQueueAndManagerTest`.
**DoD:** batal/ulangi/hapus job tetap berfungsi (test yang sama seperti sebelum fase);
progress bergerak mengikuti `JobDao.observeAll()` (bukan animasi); filter memfilter daftar
(uji); empty state jujur; latar gelap memakai token `AmoledCard`, bukan hex hardcode.

### 3.4 Fase 4 — VIDEO CapCut

**Cakupan:** §2.4. **Dependensi:** Fase 1. **Urutan:** (a) `VideoToolToolbar` + pemetaan tiap tombol
ke aksi `ClipInspector` yang sudah ada (daftar pemetaan ditulis di laporan fase — tombol tanpa
aksi nyata TIDAK dibuat); (b) restyle `TimelineTrack` (thumbnail asinkron + fallback blok warna);
(c) restyle `VideoPreview`/`ClipInspector`/`ExportDialog`; (d) kartu launcher hub;
(e) perbarui test video.
**DoD:** trim/play/export/proyek tersimpan tetap berfungsi (test video hijau); scrub timeline
menggerakkan preview (sinkron nyata, bukan simulasi); thumbnail gagal → blok warna + timecode;
tidak ada operasi edit baru yang diklaim.

### 3.5 Fase 5 — AUDIO Tape Deck

**Cakupan:** §2.5. **Dependensi:** Fase 1. **Urutan:** (a) verifikasi sumber level jarum VU
(§2.5 opsi a/b) dan catat; (b) `AnalogTapeComponents.kt` (VU + rol + kenop + transport) dengan
unit test; (c) restyle `AudioStudioScreen` (panel VU atas, kaset tengah, kenop + transport bawah;
timeline tetap); (d) hub audio + rak kaset; (e) perbarui test audio.
**DoD:** jarum digerakkan data nyata (atau statis jujur + catatan); kenop memenuhi semantics
progress + keyboard + 48 dp; transport memanggil playback controller yang sama; timeline dan
ekspor tidak berubah.

### 3.6 Fase 6 — CONVERTER Pipeline Factory

**Cakupan:** §2.6. **Dependensi:** Fase 1. **Urutan:** (a) `PipelineStationComponents.kt`
(`StationCard`, `ConveyorProgress`, `FormatChip`); (b) restyle `UniversalConverterScreen`
(3 stasiun; HP vertikal); (c) antrean batch di bawah mesin; (d) perbarui test converter.
**DoD:** "kotak" di ban berjalan bergerak mengikuti persen nyata (`ToolProgress`/JobManager);
tidak ada gerakan conveyor saat tidak ada job berjalan; hasil konversi + aksi lanjutan
(Bagikan/Simpan/Konversi Lagi) tetap berfungsi.

### 3.7 Fase 7 — PDF Vault Cabinet

**Cakupan:** §2.7. **Dependensi:** Fase 1. **Urutan:** (a) verifikasi pemetaan `toolId`→stempel
terhadap `PdfVaultTools.kt` + tulis `VaultStampMappingTest`; (b) `VaultDrawerComponents.kt`;
(c) restyle `PdfVaultScreen` (5 laci = 5 kategori; folder bertab; daftar dokumen);
(d) perbarui test PDF; (e) catat keputusan laci + stempel di DECISIONS.md.
**DoD:** routing kategori→`PdfStudioRoute` tidak berubah; stempel hanya untuk klaim yang
terverifikasi; dokumen yang file-nya hilang menampilkan banner `job_file_missing` tanpa tombol
mati; `PdfStudioScreen` tidak disentuh.

### 3.8 Fase 8 — NUSANTARA Peta Nusantara (gerbang peta di awal fase)

**Cakupan:** §2.8. **Dependensi:** Fase 1. **Gerbang di awal fase (sebelum menulis UI peta):**
buktikan dengan prototipe kecil bahwa (i) aset garis pantai bisa dibuat/dilisensikan (§8.2),
(ii) proyeksi lat/lon→titik bekerja untuk 5 kota preset + 3 gempa contoh (tulis
`NusantaraMapProjectionTest` DULU — RED-GREEN), (iii) parsing string koordinat BMKG
("lat,lon") terverifikasi pada data nyata. **Bila gerbang gagal:** fallback = hub tetap seperti
sekarang + kartu kota baru + daftar gempa (tanpa peta); keputusan dicatat dan fase dilanjutkan
tanpa peta — JANGAN memaksakan peta yang salah.
**Urutan setelah gerbang lolos:** (a) `NextPrayer.kt` + test; (b) `NusantaraMap.kt` (Canvas +
`drawWithCache`, pin sebagai node semantics); (c) `NusantaraCityCard.kt`; (d) restyle hub
(peta + lapisan + kartu kota; direktori tetap); (e) perbarui test Nusantara/Prayer.
**DoD:** pin gempa muncul hanya bila koordinat ter-parse (yang gagal terdaftar di bawah peta,
bukan hilang diam-diam); hitung mundur benar (test); peta punya alternatif aksesibel (daftar
gempa + direktori di bawah peta; pin punya `contentDescription`); tanpa dependensi peta baru.

### 3.9 Fase 9 — IMAGE Tumpukan Lapisan (model dulu, UI kemudian)

**Cakupan:** §2.9. **Dependensi:** Fase 1. **Urutan:** (a) `ImageOperationStack.kt` (model murni)
+ `ImageOperationStackTest` DULU (RED-GREEN: urutan, toggle, move, hapus, tambah, kosong);
(b) `OperationStackPanel.kt` (kartu lapisan + drag 1:1 + spring 220 ms + saklar 150 ms);
(c) restyle panel LAYERS `ImageMatrixScreen` (memakai `moveLayer`/`toggleVisibility` yang
sudah ada); (d) `ImageOperationStackScreen.kt` + 1 rute baru di `MainActivity`;
(e) pintu masuk di `ImageForgeScreen`; (f) perbarui test image.
**DoD:** pratinjau dihitung di `Dispatchers.Default` + debounce, tanpa bitmap penuh di memori;
badge ukuran = hasil encode nyata ATAU berlabel "perkiraan" (keputusan tercatat); ekspor
memakai engine gambar yang sudah ada; tidak ada engine/operasi baru yang diklaim.

### 3.10 Fase 10 — Finalisasi

**Cakupan:** (a) sapuan aksesibilitas semua layar yang diubah (TalkBack, `fontScale 1.5f`,
Light/Dark/AMOLED, keyboard/D-pad pada kenop + slider); (b) audit performa (isolasi rekomposisi
pada VU/playhead/progress; `key`+`contentType` di semua `Lazy*` baru; tanpa
`rememberInfiniteTransition` kecuali indikator rekaman fungsional); (c) paritas string ID/EN
(1.240 + semua string baru — hitung ulang, tidak boleh ada string yang hanya ada di satu file);
(d) pembaruan akhir DESIGN-SYSTEM.md + DECISIONS.md; (e) CI hijau penuh
(`assembleDebug`, `testDebugUnitTest`, `lintDebug`, `assembleRelease`, ktlint, check-secrets)
+ cek ukuran APK (font + aset peta) + `R8` (skill `r8-analyzer` bila APK membengkak > 2 MB).
**DoD:** seluruh §4 global terpenuhi; 606+ test unit hijau (angka akhir dicatat); 22 test
instrumented hijau; tidak ada `TODO`/string hardcode baru; laporan akhir fase mengikuti format
SKILL.md §9.

> **Catatan penutup Fase 10 (2026-12-04; laporan `docs/uiux-redesign/10-FINAL.md`, DECISIONS butir 47).**
> (a) Sapuan aksesibilitas selesai dengan perbaikan + 3 test baru (`FinalisasiAccessibilityTest`);
> (b) audit performa selesai — `key`+`contentType` kini lengkap di semua `items`/`itemsIndexed`
> berulang layar redesign (13 situs ditambah/diperbaiki Fase 10, termasuk 1 yang terlewat Fase 3);
> `item` tunggal (header/seksi sekali) sengaja tanpa `contentType` mengikuti konvensi fase-fase
> sebelumnya; (c) paritas strings **1362/1362, diff 0**; (d) DESIGN-SYSTEM.md §8.11 +
> DECISIONS butir 47 ditambahkan; (e) **CI hijau penuh + ukuran APK masih menunggu push
> koordinator** — kompilasi lokal TIDAK dapat berjalan di VM sesi ini (handshake daemon Gradle
> gagal 6× berturut-turut, bahkan `gradle help`; penyebab infrastruktur, bukan kode — lihat
> laporan §7). Analisis R8 Path B TIDAK dipicu (tanpa dependensi/font baru; satu-satunya aset
> baru seluruh redesign adalah `nusantara_map.json` 35.689 B — jauh di bawah ambang 2 MB);
> ukuran APK dicatat dari CI. **Penyimpangan yang dicatat:** (i) §0.1 no. 6 — 1 pengecualian
> `collectAsState()` tetap ada (`MainActivity.kt:288`, pra-ada, pengecualian sadar fix Fase 2 #4);
> (ii) §0.1 no. 7 — preview + test font besar memakai `fontScale = 1.4f` mengikuti konvensi repo
> (semua `@Preview` + test B14), bukan harfiah 1.5f; (iii) semantics `heading()` belum ditambahkan
> ke judul layar redesign (item terbuka, butuh pass khusus + verifikasi TalkBack).

---

## 4. Definition of Done (DoD)

### 4.1 DoD global (berlaku SETIAP fase — bila satu butir gagal, fase belum selesai)

- [ ] `ToolRegistry` 191 tool tidak berubah (test `ToolRegistryTest` hijau, termasuk kunci 191).
- [ ] Tidak ada perubahan perilaku tool: parameter, validasi, progres, batal, hasil, riwayat.
- [ ] Tidak ada angka/progres/status palsu di layar yang diubah (lihat §0.1 no. 2).
- [ ] Tidak ada hex warna / string mentah / ukuran font non-`sp` di luar token & `strings.xml`.
- [ ] Semua string baru ada di `values/strings.xml` DAN `values-en/strings.xml`.
- [ ] Semua kontrol interaktif ≥ 48 dp (semantics); lolos `fontScale = 1.5f`; Light/Dark/AMOLED.
- [ ] Tanpa I/O sinkron di komposisi/callback; hanya `collectAsStateWithLifecycle()`;
      `key` + `contentType` di semua `Lazy*` baru/diubah.
- [ ] `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` hijau + ktlint 0 +
      `bash scripts/check-secrets.sh` OK (dan CI hijau setelah push).
- [ ] Test yang menyentuh layar yang diubah diperbarui DAN hijau; tidak ada test yang
      dilemahkan/dihapus/`@Ignore` untuk membuat hijau.
- [ ] `@Preview` untuk setiap komponen baru (tiap state + tiap slot opsional kosong) —
      skill `compose-component-design` §8.
- [ ] `docs/DECISIONS.md` diperbarui untuk setiap keputusan fase; `docs/DESIGN-SYSTEM.md`
      diperbarui bila struktur/token berubah.
- [ ] Laporan akhir fase mengikuti format SKILL.md §9 (selesai, file, build/test, keputusan,
      belum selesai/risiko, rekomendasi berikutnya).

### 4.2 DoD per fase (tambahan di atas §4.1)

| Fase | DoD khusus |
|---|---|
| 1 | Token baru terpakai di preview komponen baru; keputusan font TERCATAT (bukan ditunda); kontras aksen baru lolos WCAG AA (`contrastSafeAccent` dipakai untuk teks/ikon kecil). |
| 2 | KPI = angka nyata dari sumber §2.2.1 (bukti: VM test dengan data palsu); gateway kosong → status jujur; DESIGN-SYSTEM.md §7.2 diperbarui. |
| 3 | Batal/Ulangi/Hapus job berfungsi seperti sebelum fase; filter memfilter (uji); progress dari `JobDao.observeAll()`. |
| 4 | Scrub timeline ↔ preview sinkron nyata; thumbnail gagal → fallback blok warna; tidak ada operasi edit baru. |
| 5 | Jarum VU dari data nyata ATAU statis jujur + catatan; kenop lolos semantics + keyboard; timeline + ekspor tidak berubah. |
| 6 | Conveyor bergerak hanya mengikuti persen nyata; tidak ada gerakan saat antrean kosong. |
| 7 | Pemetaan stempel terverifikasi vs `PdfVaultTools.kt`; routing kategori tidak berubah; `PdfStudioScreen` tidak disentuh. |
| 8 | Gerbang peta lolos (atau fallback tercatat); pin hanya dari koordinat ter-parse; hitung mundur diuji; alternatif aksesibel ada. |
| 9 | Model `ImageOperationStack` diuji murni DULU; pratinjau off-main-thread + debounce; badge ukuran nyata atau berlabel "perkiraan". |
| 10 | Paritas string ID/EN terhitung; audit performa + aksesibilitas selesai; ukuran APK dicatat; CI hijau penuh. |

### 4.3 Yang TIDAK boleh berubah (ringkas — rujuk §0.1)

`ToolRegistry`/`Tool`/`ToolProgress`/`ToolContract`; perilaku 191 tool; `JobManager`/
`ToolJobWorker`/WorkManager (kecuali query DAO aditif di Fase 2/3); skema Room (tanpa migrasi
— tidak ada fase yang menambah tabel/kolom; bila ternyata perlu, fase itu WAJIB menambah
migrasi + schema export + migration test, dan melaporkannya sebagai perubahan lingkup);
rute/navigasi (kecuali 1 rute baru Fase 9); `PdfStudioScreen`; `ToolScreen` generik.

---

## 5. Risiko utama per arah + alternatif

### 5.1 Risiko umum semua arah

| Risiko | Dampak | Mitigasi / alternatif |
|---|---|---|
| String baru ±150 butir, ID/EN harus paripurna | String hilang di satu bahasa → fallback mentah | Fase 10 menghitung ulang paritas; tiap fase menambah string berpasangan (cek otomatis: jumlah `<string>` kedua file harus sama). |
| TestTag lama dihapus saat restyle | Test UI lama gagal | Tiap fase memperbarui test di fase yang sama; testTag baru didaftarkan di laporan fase. |
| Restyle menyentuh layar yang dipakai test instrumented | Flaky/pecah di emulator | Test instrumented hanya di CI (job opsional); bila pecah, perbaiki test-nya, jangan lewati. |

### 5.2 AUDIO — sumber level jarum VU (risiko SEDANG)

Tidak ada API level audio yang terhubung ke Compose hari ini. Alternatif berurutan (§2.5):
(a) amplitudo waveform klip pada posisi playhead (data sudah ada di VM) — direkomendasikan;
(b) level playback ExoPlayer bila tersedia — verifikasi di Fase 5. **Yang dilarang:** jarum
bergerak dari angka acak/sinus. Fallback: jarum statis dari puncak waveform + catatan.

### 5.3 VIDEO — thumbnail timeline (risiko RENDAH–SEDANG)

Ekstraksi thumbnail per klip bisa lambat di perangkat menengah. Mitigasi: asinkron +
cache + batas ukuran (skill `media3-inspector-metadata-thumbnails`); fallback blok warna +
timecode. Jangan blokir UI menunggu thumbnail.

### 5.4 CONVERTER — conveyor palsu (risiko KEJUJURAN, tinggi bila ceroboh)

"Ban berjalan" yang bergerak tanpa progress nyata = progres simulasi (dilarang §0.1 no. 2;
pemilik pernah menghapus workspace karena ini). Mitigasi: gerakan kotak HANYA dari persen
nyata; saat tidak ada job berjalan, ban diam. DoD Fase 6 menguji ini.

### 5.5 PDF — stempel yang salah (risiko KEJUJURAN, sedang)

Stempel diturunkan dari `toolId` (heuristik). Bila pemetaan salah, aplikasi mengklaim dokumen
"Ditandatangani" padahal tidak. Mitigasi: verifikasi vs `PdfVaultTools.kt` + unit test
pemetaan (Fase 7); stempel yang tidak terverifikasi tidak dipakai.

### 5.6 HOME — KPI tanpa sumber (risiko SEDANG)

Tiga dari empat KPI punya sumber terverifikasi (§2.2.1); status gateway butuh pilihan baca
(Flow baru vs muat-saat-resume). Bila `AiClient.quota()` gagal (gateway mati/URL kosong),
KPI menampilkan status jujur, bukan angka lama yang disajikan sebagai angka baru
(tampilkan `resetsInSec`/waktu ambil, atau "tidak tersedia").

### 5.7 JOBS — rekomposisi progress (risiko PERFORMA, sedang)

Daftar job padat + progress yang berubah tiap detik dapat memicu rekomposisi seluruh layar.
Mitigasi: baca progress di fase Draw (`Modifier.graphicsLayer`/`drawBehind`), isolasi per
baris (lambda provider `() -> Float`), `key` + `contentType` stabil (DESIGN-SYSTEM.md §9.2–9.3;
skill `jetpack-compose-performance`).

### 5.8 NUSANTARA — peta skematik (risiko TERBESAR di rencana ini)

1. **Tidak ada library peta** di katalog versi — dan rencana ini TIDAK menambahkannya
   (keputusan sadar: tanpa dependensi peta, tanpa unduhan tile, tanpa kunci API, offline).
2. **Data garis pantai:** butuh poligon Indonesia yang disederhanakan. Sumber yang
   dipertimbangkan: data publik Natural Earth (domain publik) yang disederhanakan manual
   menjadi ±50–100 titik per pulau besar, disimpan sebagai aset JSON; lisensi dicatat di
   `LICENSES.md`. Bila tidak ada sumber yang jelas lisensinya → fallback bentuk kepulauan
   abstrak tanpa klaim geografis (lihat §3.8).
3. **Proyeksi + pin:** equirectangular pada bbox Indonesia; pin dari string koordinat BMKG
   ("lat,lon") yang harus di-parse dengan aman (gagal parse → pin dilewati + tercatat di
   daftar bawah peta, bukan hilang diam-diam).
4. **Aksesibilitas peta:** peta Canvas bukan daftar — sediakan alternatif (daftar gempa +
   direktori di bawah peta; tiap pin punya `contentDescription` + aksi).
5. **Kualitas visual:** peta skematik yang jelek lebih buruk daripada tanpa peta — gerbang
   Fase 8 (§3.8) adalah penentunya; fallback sudah disiapkan.

### 5.9 IMAGE — model operasi + pratinjau (risiko TERTINGGI KEDUA)

1. **Model baru:** `ImageOperationStack` adalah satu-satunya model domain baru di rencana ini
   (selain `NextPrayer` murni). Risiko: semantik urutan penerapan + toggle + pratinjau tidak
   konsisten dengan engine gambar yang sudah ada. Mitigasi: model murni + unit test DULU
   (Fase 9, RED-GREEN), UI kemudian; tiap operasi memanggil engine yang sudah ada (tidak ada
   engine baru).
2. **Pratinjau:** recompute per perubahan tumpukan bisa berat (bitmap besar). Mitigasi:
   debounce ±300 ms, `Dispatchers.Default`, decode subsampling, cache hasil antara, jangan
   pernah memuat bitmap penuh (SKILL.md §8).
3. **Badge ukuran hasil:** encode nyata vs estimasi — putuskan di Fase 9 dengan pengukuran,
   beri label "perkiraan" bila estimasi.
4. **Kebingungan dua sistem lapisan:** komposisi (ImageMatrix, sudah ada) vs operasi
   (baru). Dokumentasikan perbedaan di `ImageOperationStack.kt` (KDoc) + laporan Fase 9 agar
   agen berikutnya tidak mencampurnya.

### 5.10 JOBS vs HOME — batas yang bocor (risiko DESAIN, rendah bila dijaga)

Godaan terbesar: menampilkan progress job di dashboard ("biar informatif") atau KPI di Ruang
Job ("biar lengkap"). Keduanya dilarang patokan pemilik. Mitigasi: DoD Fase 2 + 3 memeriksa
secara eksplisit (dashboard: 0 progress bar job; Jobs: 0 KPI/sapaan/Akses Cepat).

---

## 6. Perkiraan file yang disentuh per fase

Angka = jumlah FILE (bukan baris). "U" = ubah, "B" = baru. `strings.xml` ID + EN dihitung 2 file
dan muncul di hampir tiap fase. Total dihitung tanpa duplikasi antar fase pada baris total.

| Fase | Ubah (U) | Baru (B) | Total fase | File utama |
|---|---|---|---|---|
| 1 Fondasi | 6 | 3–7 (2 komponen + 1 test + 0–4 font) | **9–13** | `Tokens.kt`, `Theme.kt`?, `KpiComponents.kt`, `StatusComponents.kt`, font, strings ×2, DESIGN-SYSTEM.md, DECISIONS.md, LICENSES.md? |
| 2 HOME | 5 | 3 | **8** | `HomeScreen.kt`, `HomeViewModel.kt`, `DashboardComponents.kt`, `MainActivity.kt`, strings ×2, test ×2 |
| 3 JOBS | 6 | 1–2 | **7–8** | `HistoryScreen.kt`, `JobCenterComponents.kt`, `Daos.kt`?, strings ×2, test ×2 |
| 4 VIDEO | 11 | 1 | **12** | `VideoEditorScreen.kt`, `TimelineTrack.kt`, `VideoPreview.kt`, `ClipInspector.kt`, `ExportDialog.kt`, `ToolLauncherCard.kt`, `VideoForgeScreen.kt`, `VideoToolToolbar.kt`, strings ×2, test ×2 |
| 5 AUDIO | 8 | 2 | **10** | `AudioStudioScreen.kt`, `AudioTimelineTrack.kt`, `AudioClipInspector.kt`, `AudioToolLauncherCard.kt`, `AudioForgeScreen.kt`, `AnalogTapeComponents.kt`, strings ×2, test ×2 |
| 6 CONVERTER | 6 | 1 | **7** | `UniversalConverterScreen.kt`, `ConverterComponents.kt`, `ConverterQueueComponents.kt`, `PipelineStationComponents.kt`, strings ×2, test ×1 |
| 7 PDF | 5 | 2 | **7** | `PdfVaultScreen.kt`, `PdfVaultLauncherCard.kt`, `VaultDrawerComponents.kt`, strings ×2, test ×2 |
| 8 NUSANTARA | 8 | 6 | **14** | `NusantaraHubScreen.kt`, `NusantaraHubViewModel.kt`, `NextPrayer.kt`, `NusantaraMap.kt`, `NusantaraCityCard.kt`, aset peta, strings ×2, test ×4 |
| 9 IMAGE | 8 | 4 | **12** | `ImageMatrixScreen.kt`, `ImageMatrixComponents.kt`, `ImageForgeScreen.kt`, `ImageToolLauncherCard.kt`, `MainActivity.kt`, `ImageOperationStack.kt`, `OperationStackPanel.kt`, `ImageOperationStackScreen.kt`, strings ×2, test ×2 |
| 10 Finalisasi | ~10 | 0 | **~10** | DESIGN-SYSTEM.md, DECISIONS.md, strings ×2, test a11y ×3, perbaikan kecil ±4–6 layar |
| **TOTAL (tanpa duplikasi)** | — | — | **~90 sentuhan file, ±60 file unik** | — |

Catatan: `strings.xml` + `strings-en.xml` disentuh di Fase 1–9 (dihitung tiap fase, 1× di total
unik). `MainActivity.kt` disentuh Fase 2 dan 9. `Tokens.kt` hanya Fase 1 (fase area TIDAK
menambah token sendiri — bila butuh token baru, kembali ke Fase 1 dan catat).

---

## 7. Skill repo yang dipakai per fase

Selalu berlaku (semua fase): **`harimu-android-dev`** (root, otoritas arsitektur),
**`design-system`** (repo — arsitektur token; catatan: bagian slide-nya tidak berlaku untuk
aplikasi Android), **`antislop`** + **`antislop-ui`** + **`antislop-layoutmobile`** +
**`antislop-human`** (guardrail anti-slop), **`android-accessibility`**,
**`compose-component-design`**, **`compose-animations`**, **`compose-state-and-effects`**,
**`compose-ui-testing-patterns`**, **`jetpack-compose-performance`**,
**`android-ui-states-validation`**, **`android-testing`**, **`mobile-design`**,
**`ux-usability-foundations`**, **`ui-visual-composition`**, **`ux-writing-content-design`**,
**`design-intelligence`**, **`design-workflow`**, **`source-driven-development`**,
**`systematic-debugging`** (bila gagal), **`requesting-code-review`** (di tiap gerbang fase),
**`writing-plans`** (rencana ini). **JANGAN PERNAH: `api-endpoint-creator` (dikarantina).**

| Fase | Skill tambahan yang relevan |
|---|---|
| 1 | `design-system` (token 3 lapis: primitif→semantik→komponen), `design-intelligence` (generasi token), `r8-analyzer` (bila font menambah APK). |
| 2 | `android-data-persistence` (agregasi DAO, Flow), `android-kotlin-coroutines` (Flow di VM), `api-and-interface-design` (kontrak VM↔UI). |
| 3 | `android-background-work` (semantik WorkManager/JobManager — tanpa worker baru), `android-kotlin-coroutines`. |
| 4 | `media3-transformer-editing` (ekspor), `media3-inspector-metadata-thumbnails` (thumbnail timeline), `media3-test-utils-robolectric` (test video), `ffmpeg` (batas engine video). |
| 5 | `ffmpeg` (batas engine audio), `media3-inspector-metadata-thumbnails` (bila waveform/thumbnail dipakai), `android-accessibility` (kenop sebagai kontrol progress). |
| 6 | `android-background-work` (antrean batch), `android-media-files-sharing` (aksi Bagikan/Simpan output). |
| 7 | `android-security-best-practices` (dokumen terenkripsi — baca saja, tanpa perubahan kripto), `android-media-files-sharing`. |
| 8 | `android-data-persistence` (cache `ApiCache` yang sudah ada), `android-accessibility` (alternatif peta), `android-ui-states-validation` (loading/error/offline feed BMKG). |
| 9 | `android-coil-compose` (pratinjau `AsyncImage`), `android-media-files-sharing` (ekspor), `android-testing` (model murni). |
| 10 | `android-e2e-verification` (sapuan akhir), `android-performance-observability` (audit), `release-pipeline` + `kotlin-android-ci` (CI hijau penuh), `r8-analyzer` (ukuran APK). |

---

## 8. Keputusan yang harus dicatat (open items — putuskan di fase yang ditunjuk)

### 8.1 Font display per area (PUTUSKAN DI FASE 1 — jangan ditunda)

Riset memakai font display yang **tidak ada** di aplikasi (hanya `PlusJakartaSans` +
`JetBrainsMono` di `res/font/`): Poppins 700 (video), Fraunces 600 (audio), Archivo 700
(converter), Barlow 700 (PDF). Opsi:
- **(a) Tambah 4 file TTF OFL** (Google Fonts — verifikasi tiap lisensi di `LICENSES.md`):
  +karakter kuat, +ukuran APK ±0,5–1,5 MB (ukur di Fase 1), +4 file aset.
- **(b) PlusJakartaSans Bold sebagai display di semua area:** nol biaya, karakter lebih lemah,
  tetapi konsisten dengan DESIGN-SYSTEM.md §4 (dua typeface saja).
Putuskan di Fase 1 dan catat di `docs/DECISIONS.md`. Bila (a): tiap font hanya bobot yang
dipakai (jangan tambah seluruh keluarga).

### 8.2 Data garis pantai peta Nusantara (PUTUSKAN DI GERBANG FASE 8)

Sumber yang dipertimbangkan: Natural Earth (domain publik) yang disederhanakan manual
(±50–100 titik/pulau besar) → `app/src/main/assets/nusantara_map.json`; lisensi dicatat di
`LICENSES.md`. Alternatif bila tidak ada sumber yang jelas: bentuk kepulauan abstrak tanpa
klaim geografis. Keputusan dicatat di `docs/DECISIONS.md` pada gerbang Fase 8.

### 8.3 Jumlah laci Vault (SUDAH DIPUTUSKAN DI RENCANA — catat ulang di Fase 7)

5 laci = 5 kategori `PdfVaultCategory` yang sudah ada (bukan 3 laci di riset v5). Alasan:
enum menggerakkan routing; mengubahnya = mengubah perilaku (dilarang §0.1 no. 1).

### 8.4 Pemetaan stempel Vault (VERIFIKASI DI FASE 7)

Pemetaan `toolId` → stempel (§2.7) harus diverifikasi terhadap
`feature/tools/PdfVaultTools.kt`; stempel yang tidak terverifikasi tidak dipakai.

### 8.5 Sumber level jarum VU (VERIFIKASI DI FASE 5)

Opsi (a) amplitudo waveform pada posisi playhead, (b) level ExoPlayer — putuskan setelah
verifikasi; fallback statis jujur + catatan bila keduanya tidak memungkinkan.

### 8.6 Badge ukuran hasil operasi gambar (PUTUSKAN DI FASE 9)

Encode nyata vs estimasi berlabel "perkiraan" — putuskan setelah pengukuran biaya encode.

### 8.7 Cara baca status gateway di dashboard (PUTUSKAN DI FASE 2)

Tambah query `observeById` (Flow) di `ProviderHealthDao` vs muat-saat-resume di
`HomeViewModel` — putuskan di Fase 2; keduanya aditif, tanpa migrasi.

### 8.8 Koordinat BMKG (VERIFIKASI DI FASE 8)

Format string `coordinates` ("lat,lon") diverifikasi pada data nyata feed
`autogempa.json`/`gempaterkini.json`; aturan gagal-parse dicatat (pin dilewati + tercatat
di daftar, bukan hilang diam-diam).

---

## 9. Catatan verifikasi & baseline

- **Baseline test (saat rencana ditulis):** 606 `@Test` unit (`app/src/test`, 87 file) +
  22 `@Test` instrumented (`app/src/androidTest`). Setiap fase mencatat angka akhir
  (harus ≥ baseline + test baru fase itu).
- **Perintah verifikasi per fase (lokal, lalu CI):**
  `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug` + ktlint (sesuai
  `.github/workflows/android-ci.yml`) + `bash scripts/check-secrets.sh`.
  CI juga menjalankan `assembleRelease` + job gateway + instrumented (opsional).
- **Stack yang mengikat:** Kotlin 2.2.10, AGP 9.1.1, Gradle 9.3.1 (tanpa wrapper), Java 17,
  compile/targetSdk 36, minSdk 26, Compose BOM 2025.05.00 (Compose 1.8.x — `computedStateOf`
  (1.13+) dan `SideEffect` ber-key (1.12+) **TIDAK tersedia**; pakai `derivedStateOf` dan
  pola yang sesuai), Room 2.7.0 (skema v6), Navigation Compose 2.8.9, WorkManager,
  Coil 2.7.0, Media3 1.6.1.
- **Dokumen yang diperbarui oleh rencana ini:** hanya file ini
  (`docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md`). Fase-fase berikutnya menulis dokumennya
  sendiri di `docs/uiux-redesign/` (`01-FOUNDATION.md`, `02-HOME-DASHBOARD.md`, dst. —
  penamaan mengikuti pola `docs/public-api-expansion/`).
- **Yang tidak diputuskan rencana ini:** tanggal rilis, urutan rilis per area ke pengguna,
  dan apakah ada tab Jobs sendiri di masa depan (lihat §0.1 no. 10) — ketiganya keputusan
  owner, bukan agen.

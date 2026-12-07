# HariMu Design System & Product UI Architecture Specification

> **Status:** Master UI/UX Specification for Next Implementation Agent  
> **Package:** `com.harimu.app.core.design`  
> **Core Files:** `Tokens.kt`, `Theme.kt`, `DesignSurfaces.kt`, `DesignChrome.kt`, `DesignInputsAndActions.kt`, `DesignStatusAndCards.kt`, `DesignFeedback.kt`, `ToolFileComponents.kt`, `ToolInputComponents.kt`, `ToolParameterComponents.kt`, `ToolProgressComponents.kt`, `ToolResultComponents.kt`, `ComponentPreviews.kt`  
> **Shell & Entry:** `MainActivity.kt`, `navigation/HariMuAppShell.kt`, `navigation/TopLevelDestination.kt`  
> **Anchor Directive:** `/ui_agent.md` + `/docs/FRONTEND-AUDIT.md`

---

## 1. Filosofi Desain: *Studio Precision — Precision Pocket Workshop*

HariMu mengelola **202 alat** di **8 `ToolGroup`** (`CORE`, `VIDEO`, `AUDIO`, `IMAGE`, `PDF`, `CONVERTER`, `NUSANTARA`, `PRODUKTIVITAS`) serta belasan Studio interaktif (*Pro Video Editor*, *Audio Studio Pro*, *Image Matrix*, *PDF Studio*, *Universal Converter*, *Recorder*, *Key Vault*, *Nusantara Hub*). Skala sebesar ini akan terasa seperti gudang berantakan jika memakai UI generik.

Identitas visual HariMu adalah **Precision Pocket Workshop**: gabungan ketenangan instrumen studio profesional (presisi garis, angka monospasi sejajar, permukaan matte bertingkat) dengan kecepatan utilitas Android modern.

### Lima Prinsip Non-Negotiable
1. **Calibrated Craft Over Decorative Noise:** Setiap garis border, sudut, warna aksen, dan angka harus membawa informasi atau *affordance* nyata—bukan hiasan.
2. **Surface Tonal Hierarchy Over Shadows:** Kedalaman UI dibentuk oleh tangga warna `surfaceContainerLowest` → `surfaceContainerHighest` + border `1.dp` (`HariMuElevationTokens.card = 0.dp`), bukan drop shadow tebal atau *glassmorphism*.
3. **Typography Splits Intent From Telemetry:** `PlusJakartaSans` untuk niat & keterbacaan manusia; `JetBrainsMono` (`fontFeatureSettings = "tnum"`) untuk telemetri teknis (ID tool, durasi, bitrate, resolusi, ukuran byte, progres `%`) agar angka tidak bergetar saat diperbarui.
4. **Frictionless Tool Invocation:** Menemukan dan menjalankan salah satu dari 202 alat harus terasa maksimal **2–3 tap** (Cari/Pintas → Pilih Input/Parameter → Eksekusi + Rantai Aksi Lanjutan).
5. **60/120fps Budget First:** Desain yang memaksa main-thread I/O, overdraw blur, atau rekomposisi seluruh layar saat playhead/slider bergerak dianggap **cacat desain**.

---

## 2. Hukum Anti-AI-Slop (Zero-Tolerance Checklist)

Agent berikutnya **DILARANG** menghasilkan pola berikut pada layar mana pun:

| Pola Terlarang (AI Slop) | Pengganti Wajib di HariMu |
|---|---|
| Gradien aurora ungu/biru-putih atau latar dekoratif tanpa fungsi | Kanvas netral terkalibrasi (`AlabasterBg` / `DeepObsidian` / `PureBlack`) dengan scrim terarah hanya di atas foto (`HeroStudioBanner`) |
| Kartu di dalam kartu (*nested cards* dengan border ganda) | Gunakan `HariMuSectionCard` sebagai kontainer luar dan `HariMuInsetPanel` (`surfaceContainerLow`, **tanpa border**) untuk sub-grup di dalamnya |
| `Modifier.blur()` / glassmorphism pada daftar scroll atau top bar | Latar solid/tonal `surfaceContainerLow` dengan `HariMuDivider` atau hairline border `1.dp` (menjaga *GPU fill-rate* di Android kelas menengah) |
| Emoji acak di judul tool, badge, atau tombol aksi profesional | Ikon Material terkurasi (`ToolGroup.icon()`, `Icons.Filled.*` untuk aksi aktif/utama, `Icons.Outlined.*` untuk nav tak terpilih) |
| Angka/status palsu, progres dummy, atau tombol tanpa engine nyata | Hubungkan selalu ke `ToolProgress`, `JobManager`, `WorkspaceRepository`, atau tampilkan status/limitasi jujur |
| `Text` / `Box` klik tanpa feedback visual atau target `< 48.dp` | Selalu pakai ripple M3 (`clickable` / komponen button M3) dan `.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` / `.heightIn(min = 48.dp)` |
| Hardcode warna hex, ukuran teks, atau string bahasa di file fitur | Wajib lewat `HariMuThemeTokens`, `MaterialTheme.colorScheme`, dan `stringResource(...)` (`values/` + `values-en/`) |

---

## 3. Sistem Warna, Kontras & Polaritas Studio (`Theme.kt` & `Tokens.kt`)

### 3.1 Aturan Proporsi 60–30–10
- **65–75% Kanvas & Permukaan Netral:** Memberi ruang napas agar video, foto, waveform, dan halaman PDF pengguna menjadi fokus visual utama.
- **20–25% Struktur & Tipografi Sekunder:** `onSurfaceVariant`, `outline`, `outlineVariant`, dan `surfaceContainer*` untuk hierarki panel tanpa kebisingan visual.
- **5–10% Polaritas Aksen Fungsional:**
  - **Primary Focal — Studio Vermilion (`ElectricOrange #FF6B2C` Dark/AMOLED, `ElectricOrangeDark #C8430C` Light):** Khusus CTA eksekusi primer (*Jalankan Tool*, *Ekspor*, *Rekam*), indikator navigasi aktif, dan *playhead* aktif.
  - **Secondary Success Anchor (`TealEmerald #00BFA5` Dark/AMOLED, `TealEmeraldDark #007A6A` Light):** Aksi simpan/ekspor selesai, validasi sukses, status selesai.
  - **10 Group Accents (`HariMuColors.Group*`):** Hanya dipakai pada `ToolIdBadge`, ikon tile `44.dp`, dan aksen halus header grup—**jangan** membanjiri seluruh kartu dengan warna grup.

### 3.2 Empat Mode Tema & Tangga Surface Container

| Mode | Kanvas (`background`) | Kartu Utama (`surface`) | Inset (`surfaceContainerLow`) | Border (`outline`) | Catatan Khusus |
|---|---|---|---|---|---|
| `ThemeMode.SYSTEM` | Mengikuti OS | — | — | — | Default |
| `ThemeMode.LIGHT` | `AlabasterBg #F6F7FB` | `CrispWhite #FFFFFF` | `LightSurfaceLow #F0F2F8` | `#C5CCE0` (`cardBorderAlpha = 0.55f`) | Wajib pakai `contrastSafeAccent` |
| `ThemeMode.DARK` | `DeepObsidian #11141C` | `SlateSurface #171C26` | `#151923` | `#333D52` | Default studio nyaman di ruang redup |
| `ThemeMode.AMOLED` | `PureBlack #000000` | `AmoledCard #0B0E14` | `#080B10` | `#2A3346` | Tetap menjaga `#000000` walau `dynamicColor = true` |

### 3.3 Hukum Kontras WCAG AA & `contrastSafeAccent`
Warna aksen cerah seperti `GroupImage (#06B6D4)`, `GroupConverter (#10B981)`, dan `GroupCore (#FF6B2C)` memiliki rasio kontras rendah (`< 3.0:1`) jika dipakai langsung sebagai warna teks/ikon kecil di atas latar terang (`CrispWhite` atau tint `0.12f`).
- **Aturan Keras:** Setiap rendering teks kecil, badge, atau ikon berbasis `ToolGroup.accentColor()` **WAJIB** memanggil:
  ```kotlin
  val safeAccent = HariMuThemeTokens.semantic.contrastSafeAccent(accent)
  ```
- Saat ini `GroupGridCard` di `HomeScreen.kt` dan `ResultItemRow` di `ToolResultComponents.kt` **sudah memakai `contrastSafeAccent`** (Fase 14, terverifikasi di kode): `GroupGridCard` memakai `contrastSafeAccent` di `HomeScreen.kt:460,543,697`; `ResultItemRow` di `ToolResultComponents.kt:798-799`. Warna grup mentah yang tersisa di `ToolResultComponents.kt:792-795` hanya warna sumber untuk badge (bukan teks/ikon kecil) dan tint latar kontainer di `:377` — keduanya bukan pelanggaran aturan ini. Aturan keras di atas tetap berlaku untuk kode baru.

### 3.4 Dynamic Color Guardrail
- `dynamicColor` bersifat opt-in (`settings.dynamicColor = false` secara default) pada Android 12+ (`Build.VERSION_CODES.S`).
- Ketika `dynamicColor = true` dan `ThemeMode.AMOLED` aktif, `Theme.kt` mempertahankan `PureBlack` & `AmoledCard` serta menjaga `HariMuSemanticColors` (`success`, `warning`, `info`) tetap kontras dan terpisah dari seed wallpaper pengguna.

### 3.5 Token Aksen Area & Status Job (Fase 1 — UI/UX Redesign)
Token aksen per area (riset v3/v4/v5/v8) disimpan sebagai primitif di `HariMuColors` (`Tokens.kt`); warna status job disimpan sebagai semantik di `HariMuSemanticColors` (dipetakan per tema di `Theme.kt#semanticColorsFor`). Fase area **dilarang** menambah token sendiri — bila butuh token baru, kembali ke Fase 1 dan catat di `docs/DECISIONS.md`.

| Area | Token | Nilai |
|---|---|---|
| VIDEO (CapCut) | `CapCutPurple`, `CapCutPink`, `CapCutExportGreen` | `#7C5CFF`, `#FF2E63`, `#00D26A` (sama Light/Dark) |
| AUDIO (Tape Deck) | `TapeVuOrange`, `TapeRecordRed`, `TapeNeedleCream`, `TapeWood` | `#E86A33`, `#C1272D`, `#FFF3D6`, `#8B5E3C` |
| AUDIO latar area | `TapeCreamBg` (terang), `TapeDarkBg` (gelap) | `#F5EFE6`, `#1C1712` |
| CONVERTER (Pipeline) | `PipelineSafetyYellow`, `PipelineSteelBlue` | `#FACC15`, `#2563EB` |
| CONVERTER latar area | `PipelineLightBg`, `PipelineDarkBg` | `#F1F5F9`, `#0F172A` |
| PDF (Vault) | `VaultBrass`, `VaultStampRed`, `VaultSealGreen` | `#B7791F`, `#DC2626`, `#16A34A` |
| PDF latar area | `VaultLightBg`, `VaultDarkBg` | `#EDF1F5`, `#0F172A` |
| NUSANTARA (Peta) | `MapSeaDark/Light`, `MapLandDark/Light`, `MapCoastDark/Light`, `MapQuakeRed`, `MapPrayerGold` | Laut `#0E1A24`/`#DCE9F2`, darat `#1E3A2F`/`#BFE3C6`, pantai `#2E5A46`/`#8FC7A0`, gempa `#F04438`, sholat `#E8B84B` |
| HOME / IMAGE | (tidak ada token baru) | Memakai `ElectricOrange` + `TealEmerald` + `semantic.*` |
| JOBS latar gelap | `AmoledCard` (sudah ada) | `#0B0E14` |

**Warna status job** (`semantic.jobRunning/jobWaiting/jobSucceeded/jobFailed`): riset v8 memakai berjalan `#38BDF8`, menunggu `#8B95A7`, selesai TealEmerald, gagal `#F04438`. Di tema **gelap/AMOLED** dipakai nilai riset persis; di tema **terang** digelapkan agar lolos WCAG AA di atas permukaan terang (riset: "status sama dengan versi gelap yang digelapkan"): berjalan `#0284C7`, menunggu `#64748B`, selesai `TealEmeraldDark #007A6A`, gagal `#DC2626`.

**Verifikasi Fase 1:** `semantic.info` yang sudah ada adalah `#1D4ED8` (terang) / `#60A5FA` (gelap) — **bukan** `#38BDF8` seperti yang diduga rencana §2.10. Nilai `#38BDF8` kini hidup sebagai `jobRunning` (gelap) / `#0284C7` (terang); strip status Home memakai `semantic.info` yang sudah ada untuk butir info.

**Keputusan font (Fase 1, opsi (b) rencana §8.1):** PlusJakartaSans Bold dipakai sebagai display di semua area; TIDAK ada font baru yang ditambahkan (lihat `docs/DECISIONS.md` butir 38). Dua typeface (`PlusJakartaSans` + `JetBrainsMono`) tetap seperti §4.

---

## 4. Tipografi Presisi & Skala Aksesibilitas (`Tokens.kt`)

Semua slot `AppTypography` diisi oleh dua typeface lokal di `res/font/`:

1. **`PlusJakartaSans` (`plus_jakarta_sans.ttf`) — UI & Hierarki Konten:**
   - `displayLarge` (`34.sp`, `-0.6.sp`) s/d `displaySmall` (`26.sp`, `-0.4.sp`) → Angka statistik hero/studio saja (bukan judul biasa).
   - `headlineLarge` (`24.sp`) s/d `headlineSmall` (`19.sp`) → Header utama hub/dialog.
   - `titleLarge` (`17.sp` Bold) → Judul `HariMuTopBar` dan section utama.
   - `titleMedium` (`15.sp` SemiBold) → Judul `ToolCard`, `GroupGridCard`, sub-bagian.
   - `titleSmall` (`13.sp` SemiBold) → Header panel/inspector (`HariMuSectionCard`).
   - `bodyLarge` (`15.sp`), `bodyMedium` (`13.5.sp`), `bodySmall` (`12.sp`) → Deskripsi, pesan error, petunjuk.
   - `labelLarge` (`14.sp` SemiBold) & `labelMedium` (`12.sp` SemiBold) → Label tombol dan `FilterChip`.
2. **`JetBrainsMono` (`jetbrains_mono.ttf` + `tnum`) — Telemetri & Identitas:**
   - `labelSmall` (`10.5.sp` Medium) → `EngineBadge`, `CapabilityBadge`, metadata mikro.
   - `MonoTextStyle` (`12.sp` Medium) → `ToolIdBadge` (`VID-01`), timer rekaman, persen progres (`78%`), path/nama file, ukuran byte, hash SHA-256.

### Aturan Ketahanan `fontScale >= 1.5f`
- Jangan pernah memberi `height(dp)` tetap pada baris tombol, chip, atau kartu berisi teks; gunakan `heightIn(min = ...)` dan `widthIn(min = ...)`.
- Gunakan `FlowRow` untuk barisan tombol hasil (`ResultCard`, `ResultActionBar`), chip filter yang membungkus, dan barisan badge (`ToolCard`).
- Gunakan `maxLines` + `TextOverflow.Ellipsis` pada elemen grid padat (`GroupGridCard`), tetapi bebaskan multiline pada deskripsi parameter dan pesan error.

---

## 5. Token Sistem Terpadu (`HariMuThemeTokens`)

Seluruh screen fitur wajib mengambil token melalui `HariMuThemeTokens.*`:

| Kelompok Token | Accessor | Nilai Resmi |
|---|---|---|
| **Spacing** | `HariMuThemeTokens.spacing` | `xxs=4.dp`, `xs=8.dp`, `sm=12.dp`, `md=16.dp`, `lg=24.dp`, `xl=32.dp`, `xxl=40.dp` |
| **Layout** | `HariMuThemeTokens.layout` | `formMaxWidth=640.dp`, `catalogMaxWidth=760.dp`, `dashboardMaxWidth=1040.dp`, `compactScreenPadding=16.dp`, `mediumScreenPadding=24.dp`, `cardBorderAlpha=0.55f`, `dividerAlpha=0.25f` |
| **Elevation** | `HariMuThemeTokens.elevation` | `none=0.dp`, `card=0.dp`, `subtle=1.dp`, `bar=2.dp`, `dialog=6.dp`, `sheet=6.dp` |
| **Borders** | `HariMuThemeTokens.borders` | `hairline=1.dp`, `focused=1.5.dp`, `selected=2.dp`, `subtleAlpha=0.42f`, `defaultAlpha=0.62f`, `strongAlpha=0.85f` |
| **Icons** | `HariMuThemeTokens.icons` | `xs=16.dp`, `sm=18.dp`, `md=20.dp`, `lg=24.dp`, `xl=28.dp`, `tile=44.dp`, `emptyContainer=56.dp` |
| **Shapes** | `HariMuThemeTokens.shapes` | `badge=6.dp`, `chip=10.dp`, `iconTile=12.dp`, `control=12.dp`, `card=16.dp`, `container=20.dp`, `dialog=24.dp`, `sheet=24.dp` (top corners) |
| **Controls** | `HariMuThemeTokens.controls` | `minTouchTarget=48.dp`, `buttonMinHeight=48.dp`, `compactButtonMinHeight=40.dp`, `inputMinHeight=52.dp`, `searchBarHeight=52.dp`, `topBarHeight=64.dp` |
| **Motion** | `HariMuThemeTokens.motion` | `fastMs=150`, `standardMs=220`, `emphasizedMs=280` |
| **Semantic** | `HariMuThemeTokens.semantic` | `success*`, `warning*`, `info*`, `favoriteAccent`, `contrastSafeAccent(accent)` |

---

## 6. Arsitektur Layout, Grid & Adaptivitas Multi-Layar

### 6.1 Breakpoints & Canonical Layouts (`WindowSizeClass`)

| Kelas Layar | Chrome Navigasi (`HariMuAppShell`) | Pola Konten Utama | Batas Lebar (`widthIn`) |
|---|---|---|---|
| **Compact Portrait** (`width < 600.dp`, `height >= 480.dp`) | Bottom `NavigationBar` (`SHELL_BOTTOM_NAVIGATION_TAG`) | Single-column (`ToolScreen`, `Catalog`, `History`, `Settings`); Grid 2 kolom di `Home` jika `maxWidth >= 320.dp && fontScale < 1.5f` | `formMaxWidth` (`640.dp`) / `catalogMaxWidth` (`760.dp`) |
| **Compact Landscape** (`heightSizeClass == Compact`) | Left `NavigationRail` **icon-only** (`showLabels = false`, `contentDescription` wajib terisi) | Kontainer **wajib scrollable** (`.verticalScroll` / `LazyColumn`) + tombol aksi tetap terjangkau tanpa kepotong | `catalogMaxWidth` (`760.dp`) |
| **Medium** (`600.dp..839.dp` Foldable/Small Tablet) | Left `NavigationRail` berlabel (`showLabels = true`) | Grid 2 kolom di `Home` & `Catalog`/`Forge`; split-pane opsional untuk `AudioStudio`/`ImageMatrix` | `dashboardMaxWidth` (`1040.dp`) |
| **Expanded** (`width >= 840.dp` Tablet/Desktop/ChromeOS) | Left `NavigationRail` permanen | **Canonical Two-Pane Studio/Tool Layout**: Kiri `0.44f` (Input + Parameter + Run CTA), Kanan `0.56f` (Live Canvas / Media Preview + Progress + ResultCard) | `dashboardMaxWidth` (`1040.dp`) untuk hub; full fluid split-pane untuk editor/studio |

### 6.2 Disiplin `WindowInsets` & `Scaffold`
- `HariMuAppShell` menerapkan `contentWindowInsets = WindowInsets.safeDrawing` dan meneruskan `innerPadding` ke `NavHost` melalui `.padding(innerPadding).consumeWindowInsets(innerPadding)`.
- **Aturan Sub-Screen:** Setiap sub-screen (`ToolScreen`, `CatalogScreen`, Studio screens, Nusantara screens) yang merender `Scaffold` internal **WAJIB** memakai `contentWindowInsets` eksplisit — konvensi codebase: `WindowInsets.safeDrawing`, sama seperti shell dan 11 layar studio lain — supaya tidak terjadi celah kosong ganda di atas/bawah layar. Di dalam shell, `safeDrawing` eksplisit setara dengan `WindowInsets(0)`: shell meneruskan `innerPadding` ke `NavHost` lewat `.padding(innerPadding).consumeWindowInsets(innerPadding)` (`MainActivity.kt`), sehingga insets yang dilihat Scaffold dalam sudah terkonsumsi (= 0); keduanya boleh dipakai, yang dilarang adalah mengandalkan default Scaffold tanpa verifikasi. (Koreksi 2026-12-08, arah ke-9: bunyi lama di sini mewajibkan `WindowInsets(0)`.) Sheet/modal terpisah hanya menambahkan `imePadding()` / `navigationBarsPadding()`.
- **Layar Non-Scrollable Dilarang:** Form atau studio seperti `BackupScreen`, `ScreenRecorderScreen`, dan `VoiceRecorderScreen` harus selalu bisa di-scroll pada tinggi layar kecil/landscape.

---

## 7. Arsitektur Navigasi & Tata Kelola Pemanggilan Alat (202 Tools)

Kelemahan aplikasi multi-tool besar adalah pengguna tersesat di antara "Katalog Daftar Panjang" vs "Studio Khusus". HariMu menyelesaikannya dengan **3 Lapisan Navigasi & Pemanggilan Alat yang Jelas**:

### 7.1 Lapisan 1 — Shell Persisten & Top Bar Kontekstual
`TopLevelDestination` memiliki 5 tab utama (`HOME`, `CATALOG`, `FAVORITES`, `HISTORY`, `SETTINGS`) + hub sekunder `NUSANTARA` (`showInNavigationBar = false`, dibuka dari kartu Home).
- **Aturan Top Bar Kontekstual (sudah diterapkan — terverifikasi Fase 14):** `HariMuTopBar` di shell top-level menampilkan **judul destinasi aktif** (`Beranda` / `Katalog` / `Favorit` / `Riwayat & Job` / `Pengaturan`), bukan statis `"HariMu"` di semua tab, serta menyediakan aksi kontekstual di slot `actions` (mis. tombol pintas *Job Center* atau *Bersihkan Riwayat*). Implementasi: `MainActivity.kt:335-342` (`topBarTitleRes` per `TopLevelDestination`). Aturan ini tetap berlaku untuk tab/destinasi baru.
- **Deep Navigation Hygiene:** Rute top-level (`SettingsRoute`, dll.) dari dalam tool selalu memakai `navController.navigateToTopLevel(...)` agar backstack tidak menumpuk duplikat tab di atas detail screen.

### 7.2 Lapisan 2 — Hierarki `HomeScreen` (Pusat Kendali / Dashboard — Fase 2 UI/UX)
Urutan vertikal `HomeScreen` harus ketat menjaga *scannability* dan *above-the-fold clarity*. Patokan pemilik: **HOME itu DASHBOARD** (v8 "Pusat Kendali"; laporan `docs/uiux-redesign/02-HOME-DASHBOARD.md`).
1. **Sapaan + Tanggal (`HomeDiscoveryHeader`):** Sapaan menurut jam (`Selamat pagi/siang/sore/malam`) + tanggal `EEEE, d MMM yyyy` (ID/EN) + tombol Buka Katalog. Jumlah tool/grup tidak lagi di header — total tampil di "Lihat semua" kartu grup.
2. **Unified Instant Search (`HariMuSearchBar`):**
   - Menyatukan pengalaman pencarian dengan `CatalogScreen`.
   - Saat `searchQuery` kosong: tampilkan tombol/chip pintas ke **Semua 202 Alat (`CatalogRoute`)** dan shortcut studio populer agar pengguna tidak bingung mana pintu ke seluruh katalog.
   - Saat `searchQuery` terisi: tampilkan hasil instan per `ToolRowCard` dengan pencocokan **ID (`VID-01`), judul ID/EN, nama engine (`FFmpeg`, `Media3`, `PdfBox`), dan sinonim intent**; sertakan tombol *"Filter lanjut di Katalog"* saat hasil `> 8`.
3. **Strip Status Sistem (`SystemStatusStrip`, Fase 1):** Gateway (LIVE / Belum diatur / Tidak terjangkau) + Penyimpanan (cache sementara) + Tema. Satu panggilan `AiClient.quota()` yang berhasil membuktikan gateway LIVE; gagal = tidak terjangkau, bukan angka palsu.
4. **Chip Job Berjalan (`RunningJobsChip`):** Hanya dirender ketika `activeJobCount > 0 || attentionJobCount > 0`. SATU baris status ("N job berjalan" / "N job perlu perhatian") yang menaut ke Jobs (`HistoryRoute`) — progress per job **TIDAK** ditampilkan di Home (wilayah Fase 3 / Ruang Job).
5. **Grid KPI (`DashboardKpiGrid` + `KpiCard` Fase 1):** 2 kolom di HP, 4 kolom di tablet (`≥ 840.dp`). Tool Dipakai Minggu Ini (count-up + sparkline 7 hari + delta vs minggu lalu), Job Selesai (count-up + sparkline + "+N minggu ini"), Penyimpanan (cache + ruang tersisa), Kuota AI (persen + `used/limit`; "—" + alasan jujur bila gateway belum diatur/tidak terjangkau). Semua angka dari `HomeViewModel` (sumber data nyata); tidak ada angka simulasi.
6. **Akses Cepat (`QuickAccessGrid`):** Grid tool favorit — 2 kolom di HP (tile cukup lebar untuk judul + toggle favorit `≥ 48.dp`), 4 kolom di tablet; kartu favorit lama (`ToolIdBadge` + toggle bintang) dipindah ke `DashboardComponents.kt` tanpa perubahan perilaku.
7. **Aktivitas Terbaru (`RecentActivityList`):** 5 riwayat terakhir dari `HistoryDao` — ikon grup + judul tool + ringkasan mono (jam · nama berkas · ukuran) + aksi Buka + Bagikan (Bagikan hanya bila berkas keluaran masih ada di disk, dicek di ViewModel, bukan di komposisi).
8. **Baru (`HomeNewToolsSection`):** `LazyRow` horizontal dengan kartu `196.dp`, menampilkan `ToolIdBadge` + judul 1 baris + deskripsi 2 baris. Tap langsung melompat ke tool terkait.
9. **Onboarding Gateway (`GatewayOnboardingCard`, G-05):** Hanya bila gateway belum diatur.
10. **10 Domain Cards (`GroupGridCard`):**
   - Konsisten menampilkan: `iconTile` (`40–44.dp`, sudut `12.dp`) + badge jumlah tool (`ToolRegistry.countByGroup`) + judul grup + subjudul + chevron.
   - Bedakan secara visual/aksesibilitas apakah kartu membuka **Dedicated Workbench Hub** (`AUDIO` → `AudioForge`, `PDF` → `PdfVault`, `CONVERTER` → `UniversalConverter`, `NUSANTARA` → `NusantaraHub`) atau **Domain Catalog + Studio Shortcuts** (`CORE`, `VIDEO` → dengan pintas langsung ke `VideoForge` & `VideoEditor`, `IMAGE` → dengan pintas langsung ke `ImageForge` & `ImageMatrix`).

### 7.3 Lapisan 3 — Tiga Pola Eksekusi Pemanggilan Alat
Setiap pemanggilan alat mengikuti salah satu dari 3 grammar berikut (satu sumber implementasi di `ToolRegistry`, tanpa duplikasi logika):

| Pola Eksekusi | Kapan Dipakai | Alur Interaksi Standar |
|---|---|---|
| **Pola A — Quick Deterministic Tool (`ToolScreen`)** | Tool parameter-driven (`VID-01`..`VID-30`, `IMG-*`, `PDF-*`, `CNV-*`, dll.) | **4-Step Vertical / 2-Pane Flow:** (1) Header Badge + Favorit + Deskripsi 1 kalimat → (2) `FilePickerField` / Input Zone + Pratinjau Input Kontekstual → (3) `ToolParameterPanel` tervalidasi real-time (`ParamValidators`) → (4) `HariMuPrimaryButton` penuh + `ProgressSheet` / `ToolResultCard` |
| **Pola B — Interactive Workbench Studio** | `VideoEditorScreen`, `AudioStudioScreen`, `EqualizerScreen`, `ImageMatrixScreen`, `PdfStudioScreen`, `VoiceRecorderScreen`, `ScreenRecorderScreen`, `KeyVaultScreen` | **Canvas-First Workbench:** Area kanvas/timeline/waveform mendominasi bagian atas (`40–55%` tinggi viewport portrait atau pane kanan di tablet), dikelilingi kontrol presisi berjarak aman (`>= 48.dp`) tanpa scroll horisontal yang bertabrakan dengan gestur sistem |
| **Pola C — Asynchronous Job & Result Chaining** | Job media/ML berat (`> 3 detik`) lewat `WorkManager` | Menampilkan `ProgressSheet` dengan persentase `MonoTextStyle`, pesan tahapan nyata, tombol `Batalkan` (`CancellationException` + cleanup temp), dan notifikasi foreground. Saat selesai, `ToolResultCard` menawarkan **Rantai Aksi Next-Step**: `Buka`, `Bagikan`, `Simpan (SAF/MediaStore)`, `Unggah Cloud`, serta *Lihat di Job Center* (`HistoryRoute`). |

### 7.4 Lapisan 2b — Hierarki `HistoryScreen` (Ruang Job — Fase 3 UI/UX)
Urutan vertikal `HistoryScreen` harus ketat membedakan Ruang Job dari dashboard. Patokan pemilik: **UI/UX JOBS BERBEDA DENGAN DASHBOARD** (v8 "Ruang Job"; laporan `docs/uiux-redesign/03-JOBS.md`).
1. **Tidak ada KPI, sapaan, atau Akses Cepat di sini** — itu wilayah Home (Fase 2, §7.2). Ruang Job hanya menampilkan: ringkasan status → chip filter → daftar job → riwayat.
2. **Latar lebih gelap (`jobsScreenBackground`):** gelap/AMOLED `#0B0E14` (token `AmoledCard`), terang `#FFFFFF`; baris job gelap `#131824` (token `JobsRowDark`), terang `#F6F7FB` (token `AlabasterBg`). Warna status dari `semantic.job*` (Fase 1, §3.5).
3. **Ringkasan Status (`JobStatusSummary`):** 4 angka dari `computeJobStatusSummary(jobs)` — Berjalan (`RUNNING` + `PREPARING`) · Menunggu (`QUEUED`) · Selesai (`SUCCEEDED`) · Gagal (`FAILED` + `INTERRUPTED` + `CANCELLED`). Ketuk ubin memilih filter; ketuk ubin aktif kembali ke Semua. Angka dari `JobDao` apa adanya — tanpa query baru.
4. **Chip Filter (`JobFilterChips`):** Semua, Berjalan, Menunggu, Selesai, Gagal, Unggahan — jumlah dihitung dari data nyata; chip Unggahan memakai `uploadCount` dari `UploadQueue`/`CloudUploader`.
5. **Daftar Job Padat (`JobRow`):** Ikon tool 36 dp + nama job Bold + label status jujur (`JobStatusBadgeRow`) + baris meta mono (tanggal · #id · input · berkas output · durasi · ukuran) + progress bar 4 dp warna status. Berjalan: `"<pct>% · sisa ±<eta>"` mono; ETA diturunkan dari waktu berjalan + persen (`estimateRemainingMillis`, hanya `RUNNING` + persen 1..99 + `startedAt > 0`) — bila tidak dapat dihitung, **tidak ada ETA yang ditampilkan** (bukan angka palsu). Menunggu/Menyiapkan: bar indeterminate + pesan tahapan. Gagal: baris merah + 1 baris error + tombol Ulangi bila dapat diulang. Selesai: ringkasan + peringatan bila output hilang dari disk.
6. **Riwayat per Tanggal (`groupHistoryByDate`):** Entri `HistoryDao` dikelompokkan per tanggal kalender zona perangkat (Hari ini / Kemarin / `dd MMM yyyy`), terbaru dulu; tiap kelompok berisi `HistoryItemCard` (perilaku lama dipertahankan: Buka / Bagikan / Simpan / Unggah / Hapus + guard berkas hilang).
7. **Aksi per job (teks + ikon, `>= 48.dp`, testTag dipertahankan):** Batal (`cancel_job_*`), Ulangi (`retry_job_*`), Buka Tool (`open_tool_job_*`), Detail (`details_job_*`), Hapus (`delete_job_*`). **Tanpa tombol bulk** ("Jeda Semua" / "Ulangi yang Gagal" dari riset v8 tidak diimplementasikan — `JobManager` tidak punya mekanisme bulk; menambahnya keluar dari cakupan Fase 3).
8. **Performa (§9.2):** Progress dibaca lewat lambda `progress = { ... }` (fase Draw) agar bar bergerak tanpa rekomposisi seluruh layar; `key(jobId)` + `contentType` di semua `items()`.

---

## 8. Blueprint Komponen & Visual Craft Anti-Slop

### 8.1 Hierarki Permukaan (`DesignSurfaces.kt`)
- **`HariMuResponsiveContainer`:** Pembungkus luar berpusat dengan `widthIn(max = maxWidth)`. Gunakan `formMaxWidth` (`640.dp`) untuk `ToolScreen`/`Settings`/`Recorder`/`Backup`, `catalogMaxWidth` (`760.dp`) untuk `Catalog`/`History`/`Favorites`, dan `dashboardMaxWidth` (`1040.dp`) untuk `HomeScreen`.
- **`HariMuSectionCard`:** Kontainer grup utama (`surface`, border `hairline 1.dp` `outline @ 0.55f`, radius `20.dp`, padding internal `16.dp`, jarak anak `12.dp`).
- **`HariMuInsetPanel`:** Sub-kontainer di dalam `HariMuSectionCard` (`surfaceContainerLow`, **tanpa border**, radius `16.dp`, padding `12.dp`). Contoh: daftar file terpilih di `FilePickerField`, detail ringkas hasil, atau preview teks read-only.
- **`HariMuDivider`:** Pembatas internal tipis (`1.dp`, `outline @ 0.25f`).

### 8.2 Precision Instrument Details (Sentuhan Khas $700M Tanpa Bloat)
- **Custom Vector/Canvas Studio Guides (Ringan, 0 Bitmap Overhead):** Pada studio visual (`AudioStudioScreen`, `VoiceRecorderScreen`, `VideoEditorScreen`, `ImageMatrixScreen`, `PerspectivePointsCard`), gunakan `Canvas` / `Modifier.drawBehind` untuk *precision tick marks*, *waveform amplitude bars*, *db meter scale*, dan *aspect-ratio safe guides* dengan warna `outlineVariant @ 0.35f`. Ini menghadirkan aura perangkat lunak kreatif kelas atas dengan biaya GPU mendekati nol.
- **Unified Action Bar (`ResultCard` & `ResultActionBar`):**
  - Aksi sekunder (`Open`, `Share`, `Details`) memakai `HariMuSecondaryButton` (`OutlinedButton`, `>= 48.dp`).
  - Aksi final (`Save`) memakai `HariMuPrimaryButton` berwarna `semantic.success` + `semantic.onSuccess`.
  - Aksi destruktif (`Delete`) memakai `HariMuDestructiveButton` atau dialog konfirmasi `HariMuAlertDialog(isDestructive = true)`—**jangan** memakai dialog konfirmasi untuk aksi non-destruktif seperti membuka tool atau menyalin teks.
- **Standar State UI (Tidak Boleh Kosong/Polos):**
  - *Loading:* `ProgressSheet` determinate (`0–100%` dalam `MonoTextStyle`) bila engine melaporkan progres, atau indeterminate bersih dengan tombol batal yang langsung responsif.
  - *Empty:* `EmptyState` (ikon `56.dp` container + judul singkat + subjudul + 1 tombol aksi opsional bila relevan).
  - *Error:* `ErrorState` (`errorContainer` + border `error` + pesan manusiawi yang dapat dipahami + tombol `Coba Lagi` bila dapat diulang).
  - *Missing File Guard:* Jika output riwayat terhapus dari disk, tampilkan banner peringatan `R.string.job_file_missing` tanpa tombol aksi file yang rusak (*no dead-end UI*).

### 8.3 Komponen Bersama Fase 1 — UI/UX Redesign (`KpiComponents.kt`, `StatusComponents.kt`)
- **`KpiCard` (label + angka + delta + sparkline):** Kartu KPI dashboard (Fase 2 `HomeScreen`). Angka memakai `displaySmall` (26 sp Bold) — bukan 34 sp riset — agar nilai tetap muat tanpa elipsis pada `fontScale = 1.5f` di grid 2 kolom. Delta memakai warna `StatusTone` (sukses/peringatan/error/info); `null` = `onSurfaceVariant`. Sparkline digambar `drawWithCache` (tanpa alokasi `Path` per frame); butuh ≥ 2 titik berhingga, bila kurang tidak digambar (bukan error). Bila `onClick` diisi, kartu menjadi tombol (`Role.Button`, tinggi min 48 dp); bila `null`, kartu informatif. Nilai/delta dihitung ViewModel (Fase 2) — komponen tidak menghitung apa pun.
- **`Sparkline` (garis + isi, 24 dp):** Nilai dinormalisasi ke tinggi canvas; nilai non-finite dibuang; min == max → garis datar di tengah. `contentDescription` opsional: bila `null`, sparkline dekoratif tanpa node semantics.
- **`JobStatusChip` (dot + label):** Empat status tampilan (`JobDisplayStatus`: `RUNNING`, `QUEUED`, `SUCCEEDED`, `FAILED`) dengan warna dari `semantic.job*` dan teks lewat `contrastSafeAccent` (§3.3). `percent` hanya berlaku untuk `RUNNING` ("Berjalan (62%)" via `R.string.job_status_running` yang sudah ada); tanpa persen, label "Berjalan" via `R.string.job_status_running_plain` (baru, Fase 1). Chip adalah indikator, bukan kontrol — tidak bisa diklik, tanpa target 48 dp.
- **`SystemStatusStrip` (label + nilai mono + dot nada):** Strip horizontal (mis. "Gateway LIVE · Penyimpanan 2,1 GB / 8 GB · Tema Gelap"); bisa di-scroll horizontal bila tidak muat. Nada memakai `StatusTone` (`INFO` → `semantic.info`, `SUCCESS` → `semantic.success`, `WARNING` → `semantic.warning`, `ERROR` → `colorScheme.error`). Butir tampil sebagai teks; tanpa klik di Fase 1.

### 8.4 Komponen Ruang Job Fase 3 — UI/UX Redesign (`JobRowComponents.kt`)
- **`JobStatusSummary` (4 ubin + ketuk):** Ringkasan status dari `JobStatusCounts` (`computeJobStatusSummary`) — Berjalan / Menunggu / Selesai / Gagal. Ubin memakai `Role.Button` (`onClick` memilih filter, ketuk ubin aktif kembali ke Semua) dan `testTag` `job_overview_card` + `job_stat_<running|queued|succeeded|failed>`.
- **`JobFilterChips` (chip + jumlah):** Filter `JobCenterFilter` (`ALL`, `RUNNING`, `QUEUED`, `SUCCEEDED`, `FAILED`, `UPLOADS`) dengan jumlah nyata per filter; `testTag` `job_filter_<all|running|queued|completed|failed|uploads>`. Enum dipindah dari `HistoryScreen` ke `core/design/jobs/` (layering: `feature` bergantung ke `core`, bukan sebaliknya); nilai lama `ACTIVE`/`ATTENTION`/`HISTORY` dihapus — nama tersimpan di `rememberSaveable` jatuh ke filter awal lewat fallback yang sudah ada.
- **`JobRow` (baris job padat):** `Surface` (`testTag` `job_card_<jobId>`) + `ToolIdBadge` + judul Bold + `JobStatusBadgeRow` + meta mono + progress bar 4 dp warna status + aksi teks+ikon `>= 48.dp`. Progress dibaca lewat lambda (fase Draw, §9.2). ETA hanya bila dapat diturunkan dari data job (`estimateRemainingMillis`); tanpa ETA, baris meta tidak menampilkan sisa waktu. Kartu eksekusi lama `JobExecutionCard` (628 baris) **dihapus** — `JobRow` menggantikannya; `JobStatusBadgeRow` dipertahankan (juga dipakai `JobResultDetailSheet`).
- **Fungsi murni (diuji `JobCenterLogicTest`, tanpa Robolectric):** `toJobDisplayStatus` (7 status worker → 4 status tampilan; `CANCELLED` + status tak dikenal → Gagal), `computeJobStatusSummary`, `filterJobsByDisplayStatus`, `estimateRemainingMillis`, `formatJobEta`, `groupHistoryByDate` (zona perangkat; Hari ini / Kemarin / tanggal).
- **`@Preview` Ruang Job (`ComponentPreviews.kt`):** `PreviewJobRoom` (gelap + `fontScale = 1.4f`) — ringkasan + chip + 2 `JobRow` contoh (Berjalan 62% dengan ETA, Gagal dengan error).

### 8.5 Komponen Video Fase 4 — UI/UX Redesign (`VideoToolToolbar.kt`, `TimelineTrack.kt`, `VideoPreview.kt`)
- **Urutan layar `VideoEditorScreen` (CapCut Mobile Studio, v3 #03; laporan `docs/uiux-redesign/04-VIDEO.md`):** preview 55% tinggi viewport portrait → toolbar ikon → timeline mini → inspector → kontrol proyek (judul + tambah klip + resolusi) di bawah. Landscape: preview + toolbar di panel kiri (60%), timeline + inspector di panel kanan (40%). Kontrol proyek pindah dari atas ke bawah — perilaku tidak berubah; semua `testTag` lama dipertahankan (`editor_preview`, `editor_timeline`, `editor_inspector`, `editor_title_input`, `editor_add_clips_button`, `editor_res_*`, `editor_export_button`).
- **`VideoToolToolbar` (6 tombol bulat 56 dp + label kecil, `LazyRow` horizontal):** Potong, Teks, Stiker, Efek, Audio, Filter — semuanya pintasan ke aksi yang sudah ada, **tidak ada operasi edit baru**. Pemetaan ditulis sebagai data murni (`buildVideoToolbarItems(clip)`): Potong → fokus seksi Trim di inspector (scroll + sorot border ungu); Teks → VID-15; Stiker → VID-17; Efek → VID-28 Green Screen; Audio → VID-16 Tambah Audio; Filter → VID-26 Color Grading (preset "Manual"). Parameter trim VID-15/VID-17 disalin persis dari tombol "Open in Tool" inspector (`endSec = 0f` bila trim akhir mencapai akhir klip). **Tanpa chip template** — tidak ada template/preset video yang benar-benar ada di kode (hanya preset resolusi ekspor + "Manual"); chip mati dilarang rencana §2.4. Tombol terfokus memakai cincin + latar ungu 20% alpha; `testTag` `video_tool_toolbar` + `video_toolbar_<trim|text|sticker|effects|audio|filter>`.
- **Playhead timeline (`TimelineTrack`):** garis vertikal 2 dp `CapCutPink` + chip timecode mono di atasnya, menumpang di atas `LazyRow` klip. Posisi dari data nyata: posisi preview klip terpilih (sumber, ms) → ms global timeline (`VideoEditorMath.timelinePositionMs`, dibagi kecepatan klip) → offset-x dp (`playheadOffsetDp`, rumus lebar item yang sama dengan render). Offset dibaca di fase Layout/Draw (`Modifier.offset {}` + `LazyListState`), bukan komposisi (§9.2). **Scrub nyata:** ketuk strip ruler (48 dp, `testTag` `timeline_ruler`) → fraksi yang sama dengan posisi tick → ms global → klip + posisi sumber (`seekTargetForTimelineMs`, dikali kecepatan) → `VideoPreview` seek via `seekRequestMs` → `onPositionChanged` menggerakkan playhead. Tidak ada simulasi.
- **Fallback thumbnail jujur:** ekstraksi tetap asinkron (`MediaMetadataRetriever`, `Dispatchers.IO`, skill `media3-inspector-metadata-thumbnails` — modul inspector Media3 ≥ 1.9.0 **tidak** dipakai; pin repo 1.6.1). Bila gagal/lambat → blok warna dari `HariMuColors.TimelineClipPalette` (dipindah dari `getClipColor` lokal) + chip durasi nyata (teks putih mono di atas hitam 55% alpha). Bukan ikon placeholder.
- **Handle trim:** dua bar `CapCutPink` 4 dp di tepi thumbnail klip terpilih — **visual saja**. Drag-to-trim tidak diimplementasikan: gestur drag horizontal di item `LazyRow` bertabrakan dengan scroll timeline; kontrol trim tetap `RangeSlider` inspector (48 dp) + tombol Potong (fokus seksi Trim). Keputusan tercatat di `docs/DECISIONS.md` butir 41.
- **Chrome preview (`VideoPreview`):** tombol play tengah 72 dp ungu (tampil saat dijeda + tidak buffering, `testTag` `video_preview_center_play`, logika putar/jeda yang sama dengan tombol bawah 56 dp); timecode kini mono tebal 16 sp (total tetap 12 sp); slider seek, marker trim, buffering, dan label kecepatan memakai `CapCutPurple`. Pemutar tetap ExoPlayer yang sama, `release()` di `DisposableEffect.onDispose`; logika ekspor tidak berubah.
- **Tombol ekspor pill hijau:** tombol ekspor TopAppBar + tombol konfirmasi `ExportDialog` memakai `CapCutExportGreen` dengan teks `DeepObsidian` (bukan putih — kontras tinggi, lolos AA); bentuk pill 100 dp. Chip resolusi terpilih memakai `CapCutPurple` 20% alpha.
- **Kartu launcher hub (`ToolLauncherCard`, hanya dipakai `VideoForgeScreen`):** ikon + teks "Buka" + badge jumlah memakai `CapCutPurple` lewat `contrastSafeAccent` (§3.3). Header hub menampilkan jumlah tool nyata dari `ToolRegistry` (`tool_count_badge`, "30 tool") — bukan angka tetap; disembunyikan saat mencari.
- **Fungsi murni (diuji `VideoToolbarAndTimelineTest`, tanpa Compose):** `buildVideoToolbarItems`, `timelineItemWidthsDp`, `playheadOffsetDp`, `timelinePositionMs`, `seekTargetForTimelineMs`, `seekMsFromFraction`. Tanpa Compose UI test — repo ini nol `createComposeRule` (pola repo: Robolectric + test murni); kontrak toolbar dibuktikan pada data pemetaannya.
- **`@Preview` video (`ComponentPreviews.kt`):** `PreviewVideoToolToolbar` (terang + gelap) — toolbar tanpa fokus dan dengan Potong terfokus.

### 8.6 Komponen Audio Fase 5 — UI/UX Redesign (`AnalogTapeComponents.kt`, `AudioStudioScreen.kt`, `AudioTimelineTrack.kt`, `AudioClipInspector.kt`, `AudioToolLauncherCard.kt`)
- **Analog Tape Deck (v4 #01; laporan `docs/uiux-redesign/05-AUDIO.md`):** VU meter berjarum, rol pita berputar, kenop chunky, tombol transport fisik. Token sudah ada sejak Fase 1 (`TapeVuOrange #E86A33`, `TapeRecordRed #C1272D`, `TapeNeedleCream #FFF3D6`, `TapeWood #8B5E3C`, `TapeCreamBg #F5EFE6`, `TapeDarkBg #1C1712`); panel memakai latar krem (terang) / cokelat gelap (gelap) dengan strip kayu 6 dp di atas dan label kaset di bawah (judul proyek + klip aktif + timecode, semua data nyata).
- **Jarum VU HANYA dari data nyata (`TapeDeckMath.vuStereoLevelsAtPlayhead`, diuji murni):** puncak waveform klip yang menutupi playhead (72 puncak per klip dari `AudioWaveformExtractor`, sudah ada di state) × gain efektif nyata (gain klip × volume track × volume master, aturan mute/solo sama dengan engine preview `computeClipEffectivePlaybackGain`) → dipisah kiri/kanan dengan hukum pan constant-power dari `pan` track yang sebenarnya. Dijeda / tanpa klip pada playhead → level 0, jarum diam di kiri (perilaku deck sungguhan). **TIDAK ada level dari ExoPlayer** — tidak ada API level audio di jalur preview (`AudioProcessor`/`Visualizer`/`audioSessionId` tidak ada di kode preview; hanya `SonicAudioProcessor` di engine ekspor) — dan tidak ada angka acak/sinus. Skala −20..+3 dB, sapuan jarum −42°..+42°, zona merah ≥ 0 dB, dibaca di fase Draw (`rotate` Canvas + `testTag` `tape_vu_meter_<left|right>` + `contentDescription` "Meter VU Kiri, +3 dB").
- **Rol pita HANYA dari playhead nyata (`TapeDeckMath.reelAngleDegrees`):** sudut = fungsi murni `playheadPositionMs` (supply 0,4 rps, take-up 0,55 rps — stilasi tetap yang terdokumentasi; yang dijaga adalah gerakannya 1:1 dengan progres playback: dijeda membeku, seek melonjak konsisten). Digambar Canvas 3 jari-jari + hub kayu, diputar lewat `graphicsLayer rotationZ` (`testTag` `tape_reel_<left|right>`).
- **Kenop putar 64 dp (`RotaryKnob`):** seret vertikal (ke atas = naik, 180 px = satu rentang penuh), semantics `progressBarRangeInfo` + aksi `setProgress` (TalkBack) + tombol panah keyboard (langkah = rentang/20). Terikat pada parameter yang **benar-benar ada**: Volume master (0..2), Pan track terpilih (−1..1), Gain klip terpilih (−24..+24 dB). **Tidak ada kenop Kecepatan/Pitch** — tidak ada parameter playback-speed/pitch di studio (hanya `VideoPreview` yang punya); menambahnya berarti perilaku engine baru, di luar restyle. Slider inspector dipertahankan (tidak ada slider vertikal yang digantikan — rencana salah mengira ada). `testTag` `tape_knob_<volume|pan|gain>`.
- **Transport deck (bottom bar `AudioStudioScreen`):** REC merah 56 dp → `VoiceRecorderRoute` (CORE-06) lewat callback opsional `onOpenVoiceRecorder` (disambung di `MainActivity` `AudioStudioRoute`; tersembunyi bila callback null, mis. jalur fallback `AudioForgeScreen`); rewind + play/pause (tag lama `audio_studio_play_pause_btn` dipertahankan) + **STOP baru** (ke awal + `setPlaying(false)` + `pauseAll()` + seek — perilaku akhir-timeline yang sama); toggle mixer dipertahankan; Slider volume master diganti kenop Volume. Tombol timbul 2 px saat ditekan (translate fase Draw).
- **Aksen Tape Deck di komponen lama:** playhead + waktu ruler `ElectricOrange` → `TapeVuOrange` (`AudioTimelineTrack.kt`); slider gain inspector → `TapeVuOrange`; strip kayu 3–4 dp di header track, kartu inspector, kartu hero hub, dan header kategori (`AudioToolLauncherCard.kt`); baris proyek di dialog proyek mendapat strip kayu. Hub audio mendapat subtitle jumlah tool nyata (`tool_count_badge`, cerminan header VideoForge), disembunyikan saat mencari. **Tanpa "rak kaset":** tidak ada daftar rekaman di `AudioForgeScreen` (tidak ada sumber datanya); proyek tersimpan tetap di dialog proyek studio.
- **Fungsi murni (diuji `AnalogTapeComponentsTest`, tanpa Compose):** `vuStereoLevelsAtPlayhead`, `vuLevelToDb`, `vuDbToAngle`, `vuLevelToAngle`, `reelAngleDegrees`, `knobFraction`, `knobValue`, `knobAngleDegrees`, `knobValueAfterDrag`. Tanpa Compose UI test — repo ini nol `createComposeRule` (pola repo: Robolectric + test murni); kontrak deck dibuktikan pada data dan matematikanya.
- **`@Preview` audio (`ComponentPreviews.kt`):** `PreviewAnalogTapeDeck` (terang + gelap) — panel deck + tiga kenop.

### 8.7 Komponen Converter Fase 6 — UI/UX Redesign (`PipelineStationComponents.kt`, `UniversalConverterScreen.kt`, `ConverterQueueComponents.kt`)
- **Pipeline Factory (v4 #04; laporan `docs/uiux-redesign/06-CONVERTER.md`):** tiga stasiun bernomor vertikal (01 Input → 02 Mesin → 03 Output, dipisah panah bawah) + ban berjalan di dalam stasiun Mesin + antrean batch di bawah mesin. Token sudah ada sejak Fase 1 (`PipelineSafetyYellow #FACC15`, `PipelineSteelBlue #2563EB`, `PipelineLightBg #F1F5F9`, `PipelineDarkBg #0F172A`); kartu stasiun memakai latar steel (terang) / biru gelap (gelap) dengan lencana nomor biru baja dan judul mono.
- **Ban berjalan HANYA dari progres nyata (`PipelineMath`, diuji murni):** `activeJob` memilih job aktif dengan prioritas RUNNING > PREPARING > QUEUED (null bila tidak ada job aktif); fraksi kotak = `progressPercent` job aktif dijepit 0..100; `latestFinishedJob` = job SUCCEEDED dengan `updatedAt` terbaru untuk stasiun Output. **Tanpa animasi** — posisi kotak adalah fungsi murni persen (fase Layout, `offset` + `progressBarRangeInfo`); idle / QUEUED / PREPARING → kotak parkir di ujung awal (fraksi 0), sabuk kosong, teks status idle. Status teks memakai status job nyata (`job_status_running(percent)`, `progress_preparing`, `converter_queue_status_queued`) — tidak ada angka simulasi.
- **Stasiun 01 Input** membungkus `ConverterSourceCard` yang sudah ada (mode file/teks, tombol "Tambah File", daftar sumber) + `PipelineInputFormatRow`: `FormatChip` "MP4 → MP3" per ekstensi sumber yang berbeda (huruf besar, deduplikasi) dengan ekstensi target terpilih; baris kosong bila tidak ada sumber (tidak ada chip palsu). **Stasiun 02 Mesin** berisi matriks target + banner batas + parameter + banner batch + validasi + status antrean + tombol Jalankan yang sudah ada (hijau `GroupConverter` dipertahankan — aksen grup, bukan biru baja) + `ConveyorProgress` selalu tampil di bawahnya; tanpa masukan apa pun, stasiun menampilkan teks idle `pipeline_machine_idle` (bukan kartu kosong). **Stasiun 03 Output** berisi `PipelineOutputStation`: job selesai terbaru + nama berkas + ukuran + chip ekstensi output + aksi Buka / Bagikan / Simpan / **Konversi Lagi**; banner `job_file_missing` bila berkas output sudah tidak ada (pola yang sama dengan kartu antrean); teks `pipeline_output_empty` bila belum ada yang selesai.
- **"Konversi Lagi" = output file ditambahkan sebagai input baru** lewat `vm.addFiles(listOf(container.storage.contentUriForFile(out.file)))` + Toast `pipeline_convert_again_added`; tanpa auto-scroll ke Input (perubahan state terlihat saat pengguna menggulir ke atas — dicatat di laporan). **Antrean batch:** border + `LinearProgressIndicator` kartu job RUNNING/PREPARING memakai `PipelineSteelBlue` (sebelumnya `GroupConverter`); progres tetap `progressPercent` nyata dari `JobManager`.
- **Fungsi murni (diuji `PipelineStationComponentsTest`, tanpa Compose):** `activeJob`, `latestFinishedJob`, `conveyorBoxFraction`, `boxFractionForJob`, `formatChipLabel`, `sourceFormatLabels`. Tanpa Compose UI test — repo ini nol `createComposeRule` (pola repo: Robolectric + test murni); kontrak pipeline dibuktikan pada data dan matematikanya.
- **`@Preview` converter (`ComponentPreviews.kt`):** `PreviewPipelineFactory` (terang + gelap) — tiga stasiun + conveyor pada 42% + chip format (data palsu hanya untuk preview, seperti Fase 4/5).

### 8.8 Komponen PDF Fase 7 — UI/UX Redesign (`VaultDrawerComponents.kt`, `PdfVaultScreen.kt`, `PdfVaultLauncherCard.kt`)
- **Vault Cabinet (v5 #02; laporan `docs/uiux-redesign/07-PDF.md`):** `PdfVaultScreen` sebagai lemari baja: header brankas dengan `VaultDial` (dial kombinasi dekoratif kecil — statis, bukan kontrol) → 5 laci = 5 kategori `PdfVaultCategory` (`VaultDrawer`: latar baja `VaultLightBg #EDF1F5` / `VaultDarkBg #0F172A`, pelat kuningan `VaultBrass #B7791F` dengan teks `DeepObsidian`, pegangan 3 garis, lencana jumlah alat) → dalam laci terbuka: `FolderTabRow` (satu folder per tool kategori itu; ketuk folder = routing yang sama dengan kartu launcher) + kartu launcher yang sudah ada + `VaultDocumentSection` (dokumen hasil job PDF SUCCEEDED per laci). Token sudah ada sejak Fase 1 (`VaultBrass`, `VaultStampRed #DC2626`, `VaultSealGreen #16A34A`, `VaultLightBg`, `VaultDarkBg`); tombol CTA hero tetap hijau grup (`GroupPdf`, preseden Fase 6).
- **Stempel HANYA dari klaim yang terverifikasi (`VaultStamp`, `stampForPdfTool`, diuji murni di `VaultStampMappingTest`):** PDF-09 "Kompres PDF" → TERKOMPRES (hijau `VaultSealGreen`); PDF-10 "Enkripsi PDF" → TERENKRIPSI (merah `VaultStampRed`); semua tool lain → ASLI (netral). **DITANDATANGANI tidak pernah dipakai** — tidak ada satu pun dari 21 tool PDF yang menandatangani dokumen (PDF-12 hanya menambah watermark, bukan tanda tangan; PDF-11 mendekripsi, hasilnya justru tanpa enkripsi; PDF-13/14 bukan enkripsi). Pemetaan rencana §2.7 (PDF-11/12 → DITANDATANGANI, PDF-13/14 → TERENKRIPSI) terbukti SALAH terhadap `PdfVaultTools.kt` dan dikoreksi di Fase 7 (DECISIONS butir 44). Ukuran sebelum→sesudah PDF-09 tidak di-parse dari teks — `summary` job ditampilkan apa adanya bila tersedia (tidak ada regex atas teks ringkasan).
- **Daftar dokumen = data job nyata, bukan tabel dokumen:** `JobDao.observeAll()` via `container.jobManager.observeAllJobs()` difilter `groupName == "PDF"` + `status == SUCCEEDED`, dikelompokkan per laci lewat `categorizePdfTool(toolId)` (`vaultDocumentsByCategory`, murni, `updatedAt` terbaru dulu; maks. 5 per laci + teks "+N dokumen lainnya"). Nama berkas dari `decodeJobOutputs(job)` (fallback `outputPath`, lalu `toolTitle`); keberadaan + ukuran dibaca di IO lewat `filesInfoState` (pola A5-B10), bukan saat komposisi; sebelum baca pertama selesai ukuran dikosongkan. Berkas yang hilang → baris menampilkan `job_file_missing` (tanpa tombol mati — baris dokumen memang tidak bisa diklik). `PdfStudioScreen` tidak disentuh.
- **Fungsi murni (diuji `VaultStampMappingTest`, tanpa Compose):** `stampForPdfTool`, `vaultDocumentsByCategory`. Tanpa Compose UI test — repo ini nol `createComposeRule` (pola repo: Robolectric + test murni); kontrak vault dibuktikan pada pemetaan + pengelompokan. `testTag` lama dipertahankan (`pdf_vault_screen`, `pdf_vault_open_studio_btn`, `pdf_vault_search_input`, `pdf_filter_*`, `pdf_tool_card_*` — ditegaskan `PdfVaultAndStudioTest.pdfVaultScreenFiltersCategoriesAndNavigatesToStudio`); tag baru: `vault_drawer_*`, `vault_folder_tab_*`, `vault_documents_*`, `vault_doc_*`.
- **`@Preview` vault (`ComponentPreviews.kt`):** `PreviewVaultCabinet` (terang + gelap) — dial + laci Keamanan terbuka + folder PDF-10/11/14 + tiga stempel (data palsu hanya untuk preview, seperti Fase 4–6).

### 8.9 Komponen NUSANTARA Fase 8 — UI/UX Redesign (`NusantaraMap.kt`, `NusantaraCityCard.kt`, `NusantaraHubScreen.kt`, `NusantaraHubViewModel.kt`)
- **Peta Nusantara (v8; laporan `docs/uiux-redesign/08-NUSANTARA.md`):** seksi peta di hub Nusantara (di bawah banner gempa, cabang default): judul + tombol lapisan (Gempa/Cuaca/Sholat, `FilterChip`) → `NusantaraMapView` (Canvas `drawWithCache`: laut + daratan dari aset `nusantara_map.json`, path dibangun sekali per ukuran/aset; pin gempa + penanda kota sebagai node Compose dengan semantics/`contentDescription`/klik, bukan gambar) → detail pin terpilih → daftar gempa yang tidak bisa dipetakan → chip kota → `NusantaraCityCard` (grid 8 waktu sholat 4×2 + sorotan berikutnya + hitung mundur ticker 1 menit + cuaca + gempa terdekat + tombol buka jadwal/prakiraan lengkap). Direktori tool tetap di bawah peta (alternatif aksesibel peta). Token sudah ada sejak Fase 1 (`MapSeaDark #0E1A24`, `MapLandDark #1E3A2F`, `MapCoastDark #2E5A46`, `MapQuakeRed #F04438`, `MapPrayerGold #E8B84B`, `MapSeaLight #DCE9F2`, `MapLandLight #BFE3C6`, `MapCoastLight #8FC7A0`); warna peta adalah data (laut/darat), bukan hiasan — dipilih per tema via `isSystemInDarkTheme()`.
- **Proyeksi + data murni (diuji `NusantaraMapProjectionTest`, tanpa Compose):** `NusantaraMapProjection` (equirectangular bbox 95°BT–141°BT / 6°LU–11°LS; `project`/`unproject`/`isInside`/`parseBmkgCoordinates`), `parseMapAsset`, `mapPins` (pin hanya dari koordinat ter-parse + magnitudo ter-parse + di dalam bbox; `unmapped` untuk sisanya; `isRecent` = < 1 jam), `nearestQuakePin`, `PRESET_CITIES` (5 kota; adm4 terverifikasi dari data wilayah emsifa — lihat DECISIONS butir 45). Aset garis pantai Natural Earth 50m (domain publik, `docs/LICENSES.md`); gerbang peta LOLOS (RED terbukti exit=1 `unresolved reference`, lalu hijau).
- **Hitung mundur sholat dari fungsi murni (`core/prayer/NextPrayer.kt`, diuji `NextPrayerTest`):** `nextPrayer`/`countdownMinutes`/`formatCountdownMinutes`; `PrayerTimesViewModel` kini hanya delegasi (perilaku lama dipertahankan). "Sholat pertama besok" = slot pertama yang ter-parse (Imsak), bukan Subuh — lihat DECISIONS butir 45.
- **Denyut pin terbaru tanpa `rememberInfiniteTransition`:** loop `LaunchedEffect` + `animateFloatAsState` (siklus 800 ms, hanya bila ada pin < 1 jam). Aset peta dimuat sekali di `Dispatchers.IO` dari `LaunchedEffect` layar (bukan I/O sinkron di komposisi).
- **`testTag` baru:** `nusantara_map_section`, `nusantara_map`, `nusantara_map_layer_quake/weather/prayer`, `nusantara_map_pin_<magnitudo>`, `nusantara_map_marker_<kota>`, `nusantara_map_weather_<kota>`, `nusantara_map_selected_pin`, `nusantara_map_pin_close`, `nusantara_map_cities`, `nusantara_map_city_<kota>`, `nusantara_city_card`, `nusantara_city_countdown`, `nusantara_city_weather`, `nusantara_city_nearest_quake`, `nusantara_city_open_prayer`, `nusantara_city_open_weather`. `testTag` hub lama dipertahankan (`nusantara_quick_*`, `nusantara_quake_card`, `nusantara_hub_search`, `nusantara_hub_reset`, `nusantara_tool_*`).
- **`@Preview` Nusantara (`ComponentPreviews.kt`):** `PreviewNusantaraMap` + `PreviewNusantaraCityCard` (data palsu hanya untuk preview, seperti Fase 4–7; aset contoh 2 poligon kasar).

### 8.10 Komponen IMAGE Fase 9 — UI/UX Redesign (`ImageOperationStack.kt`, `ImageOperationApplier.kt`, `OperationStackPanel.kt`, `ImageOperationStackViewModel.kt`, `ImageOperationStackScreen.kt`)
- **Tumpukan Operasi (v8; laporan `docs/uiux-redesign/09-IMAGE.md`):** layar baru `ImageOperationStackScreen` (route `ImageOperationStackRoute`; pintu masuk kedua di `ImageMatrixHeroCard` — tombol sekunder `image_forge_open_stack_btn` — + fallback `"STACK"` di `ImageForgeScreen`): pemilih gambar (Photo Picker) → pratinjau 280 dp di atas papan catur Canvas → lencana ukuran hasil → saklar cepat tumpukan → daftar langkah → tombol Tambah Langkah (`ModalBottomSheet`, 6 operasi) → tombol Ekspor (Vermilion `ElectricOrange`). Pratinjau = bitmap nyata hasil penerapan operasi aktif pada salinan sumber yang diperkecil (sisi terpanjang 1080 px, `Dispatchers.Default`, debounce 300 ms, pratinjau pensiun di-recycle); lencana = estimasi dari encode nyata pratinjau yang diskalakan rasio piksel, SELALU berlabel "Perkiraan" — ukuran pasti hanya setelah ekspor (berkas nyata + `formatBytes`). Ekspor memakai engine yang sama (`ImageEngine` + `ImageIO.encode` + `createOutputFile("STACK", …)`) pada resolusi penuh + dialog format/kualitas + aksi Buka/Bagikan/Simpan (SAF); TANPA pencatatan riwayat (tidak ada id tool untuk alur ini) dan tanpa unggah cloud.
- **Model murni (diuji `ImageOperationStackTest`, tanpa Compose/Android):** `core/image/ImageOperationStack.kt` — sealed `ImageOperation` (Crop/Resize/Compress/Watermark/Rotate/Filter, masing-masing `id` + `enabled` + `withEnabled`) + `ImageOperationStack` immutable (add/remove/toggle/update/move per-id atau per-indeks, `applyOrder()` = aktif saja bila `stackEnabled`, `effectiveFormat()`/`effectiveQuality()` dari `Compress` aktif TERAKHIR, default JPG/85) + `resultDimensionsAfter` (cerminan matematika `ImageEngine`: potong rasio, skala/maksEdge dijepit 0,1–2,0, putar 90/270 menukar sisi) + `estimateResultBytes` (skala linear piksel, penjaga nol → 0). `ImageOperationApplier` memetakan tiap operasi ke `ImageEngine` (`cropAspect`/`resizeBitmap`/`rotateBitmap`/`applyFilter`/`addWatermark`; Compress = pengaturan encode saja; Watermark kosong = no-op; bitmap antara di-recycle, sumber milik pemanggil tidak disentuh).
- **Dua sistem lapisan TETAP TERPISAH (lihat DECISIONS butir 46):** (a) lapisan komposisi matriks (`ImageMatrixScreen`: `MatrixLayer`, `moveLayer`/`toggleVisibility`, kanvas multi-gambar) TIDAK ditulis ulang — Fase 9 hanya me-restyling `ImageMatrixLayerRow` (pegangan susun motif + kartu redup alpha 0.6 saat `!visible`; semua `testTag` + callback dipertahankan, engine/VM tidak disentuh); (b) lapisan operasi model ini (satu gambar + urutan operasi). Dialog ekspor stack sengaja BUKAN `ImageMatrixExportDialog` (dialog itu menerima `List<MatrixLayer>`).
- **Tanpa drag-reorder (lihat DECISIONS butir 46):** `detectReorder`/`detectReorderAfterLongPress` TIDAK ADA di Compose Foundation 1.8.1 (terverifikasi dari AAR di cache Gradle — 0 kecocokan; yang ada hanya `animateItem()` pada `LazyItemScope`). Urutan diubah lewat tombol Naik/Turun 48 dp (aksesibel keyboard/TalkBack) + `animateItem()`; pegangan susun hanya motif visual (tanpa semantics klik) — preseden Fase 4 (trim handle visual saja).
- **`testTag` baru:** `op_stack_preview`, `op_stack_badge`, `op_stack_toggle`, `op_stack_card_<id>`, `op_stack_vis_<id>`, `op_stack_up_<id>`, `op_stack_down_<id>`, `op_stack_del_<id>`, `op_stack_add_btn`, `op_stack_pick_image_btn`, `op_stack_pick_btn`, `op_stack_back_btn`, `op_stack_export_btn`, `image_forge_open_stack_btn`. `testTag` matriks lama dipertahankan (`matrix_layer_card_*`, `matrix_layer_vis_*`, `matrix_layer_del_*`, `image_forge_open_matrix_btn`).
- **`@Preview` stack (`ComponentPreviews.kt`):** `PreviewOperationStackPanel` (4 langkah contoh: Potong 16:9, Ubah Ukuran 50%, Kompres dimatikan, Watermark "HariMu"; tanpa bitmap — placeholder "Pratinjau").

### 8.11 Finalisasi Fase 10 — UI/UX Redesign (`docs/uiux-redesign/10-FINAL.md`, DECISIONS butir 47)

- **Sapuan aksesibilitas (laporan §3):** label + `Slider` editor parameter (`OperationStackPanel`: Skala/Kualitas/Opasitas) + slider dialog ekspor tumpukan digabung satu node semantics (`semantics(mergeDescendants = true)`) — TalkBack mengumumkan label beserta nilai dalam satu kontrol; chip M/S `TrackMixerCard` mengumumkan aksi (`audio_track_mute`/`audio_track_solo`, baru, ID+EN) bukan huruf "M"/"S"; chip cuaca peta + baris tambah-langkah `ModalBottomSheet` (`AddStepRow`, `TextButton` M3 default 40 dp) kini memenuhi target sentuh 48 dp; `@Preview` dashboard ditambahkan (`PreviewDashboard` Light + `PreviewDashboardLargeFont` `fontScale = 1.4f` — mengikuti konvensi repo, bukan harfiah 1.5f rencana §0.1 no. 7).
- **Audit performa (laporan §4):** `key` + `contentType` kini lengkap di semua `items`/`itemsIndexed` berulang layar redesign (13 situs; `item` tunggal sengaja tanpa `contentType` mengikuti konvensi fase-fase sebelumnya); playhead dibaca di fase Layout, progres job diisolasi per-baris, pratinjau image debounce 300 ms + `Dispatchers.Default`; daur hidup bitmap terverifikasi (`ImageOperationStackViewModel` me-recycle sumber lama, pratinjau pensiun, dan semua bitmap di `onCleared`); `rememberInfiniteTransition` 0 pemakaian nyata; `collectAsState()` 1 pengecualian sadar (`MainActivity.kt:288`). Tidak ada Baseline Profile / macrobenchmark / JankStats di repo.
- **Paritas akhir:** strings **1362/1362** nama unik, diff 0; @Test **695** (692 + 3 baru `FinalisasiAccessibilityTest`); tidak ada dependensi/font baru; satu-satunya aset baru seluruh redesign adalah `nusantara_map.json` 35.689 B (R8 Path B tidak dipicu; ukuran APK dicatat dari CI).

---

## 9. Standar Performa Jetpack Compose ("Perfect 60/120fps" Engineering Contract)

Setiap layar atau komponen baru maupun hasil refaktor **WAJIB** lulus audit performa berikut:

1. **Zero Main-Thread I/O During Composition or Callbacks:**
   - **Dilarang** memanggil `File.exists()`, `File.length()`, `File.readText()`, `File.readBytes()`, `storage.copyFileToUri()`, `storage.tempCacheSizeBytes()`, atau `modelManager.listStatuses()` di dalam `remember { ... }`, body `@Composable`, atau lambda `ActivityResultLauncher`.
   - **Wajib** memindahkan semua I/O ke `Dispatchers.IO` melalui `ViewModel` (`viewModelScope`) atau `produceState` dengan batas baca aman untuk preview teks (mis. maks `64 KB` pertama + indikator terpotong untuk file log/teks besar).
   - *Target Fix Teridentifikasi di Repo (SELESAI — terverifikasi Fase 14):* `TextResultPreview` di `ToolResultComponents.kt` sudah membaca file secara asinkron di `Dispatchers.IO` via `produceState` (batas `<= 64 KB`, perbaikan R-10 Fase 7A); `SettingsScreen.kt` sudah memindahkan scan disk/model ke `refreshStorageAndModels()` dengan `withContext(Dispatchers.IO)` (`SettingsScreen.kt:135-142`). Tidak ada lagi panggilan `File.exists()`/`length()`/`readText()` sinkron di ketiga berkas yang diaudit (`ToolResultComponents.kt` hanya menyisakan penyebutan di KDoc `:112`). Aturan larangan di atas tetap berlaku untuk kode baru; audit `KeyVaultScreen`/`BackupScreen`/`EqualizerScreen` SAF callbacks tetap dianjurkan pada perubahan berikutnya.
2. **Isolasi Rekomposisi untuk Tick Frekuensi Tinggi:**
   - Pada pemutar media (`AudioResultPreview`, `VideoEditorScreen`, `AudioStudioScreen`, `VoiceRecorderScreen`) dan drag handle (`PerspectivePointsCard`): **jangan** mengoper nilai float posisi yang berubah tiap 16–120ms ke root layar.
   - Bungkus komponen pembaca ke composable kecil tersendiri, atau baca state posisi hanya di fase Layout/Draw via `Modifier.offset { IntOffset(...) }`, `Modifier.graphicsLayer { ... }`, atau `Canvas { ... }` dengan `State<Float>` / lambda getter `() -> Float`.
   - *Target Fix Teridentifikasi di Repo (SELESAI — terverifikasi Fase 14):* `AudioStudioScreen.kt` sudah memisahkan satuan scroll: nilai scroll dibaca sebagai piksel eksplisit (`horizontalScrollPx = horizontalScrollState.value`, `:683`) dan dikonsumsi di ruang piksel oleh overlay playhead berbasis Canvas (`AudioPlayheadOverlay`, `:679-685`), bukan dicampur ke `.dp` layout. Seluruh `app/src/main` juga sudah **0 kemunculan `.collectAsState()`** (hanya `.collectAsStateWithLifecycle()`). Aturan isolasi rekomposisi di atas tetap berlaku untuk kode baru.
3. **Compose Stability & Immutable Models:**
   - Beri anotasi `@Immutable` pada seluruh model state UI, parameter presentasi, dan objek token; hindari mengirim `List` / `Map` mutable mentah tanpa pembungkus stabil ke composable list item.
   - Selalu gunakan `.collectAsStateWithLifecycle()` (bukan `.collectAsState()`) pada `AudioStudioScreen`, `ImageMatrixScreen`, dan seluruh layar berbasis Flow.
4. **Lazy List & Media Memory Hygiene:**
   - Setiap `LazyColumn`, `LazyRow`, dan `LazyVerticalGrid` **wajib** mendefinisikan `key = { ... }` deterministik **dan** `contentType = { ... }` untuk memaksimalkan reuse slot Compose (termasuk pada `HomeScreen`, `CatalogScreen`, `HistoryScreen`, `FavoritesScreen`, `SettingsScreen`).
   - Dilarang melakukan alokasi `Brush`, `Path`, `Paint`, `SimpleDateFormat`, atau `ColorFilter` berulang di dalam loop `LazyColumn` atau `onDraw`; cache dengan `remember(...)` atau `drawWithCache`.
   - Gambar/thumbnail memakai Coil `AsyncImage` dengan batas ukuran kontainer & `ContentScale`; `PdfRenderer` dikelola di `Dispatchers.IO` dengan cache halaman terbatas; `ExoPlayer` wajib di-`release()` dalam `DisposableEffect.onDispose`.
5. **Motion & Hardware Acceleration Budget:**
   - Durasi transisi terkunci di `fastMs=150`, `standardMs=220`, `emphasizedMs=280`.
   - Hindari `animateContentSize()` di dalam item `LazyColumn` yang di-scroll cepat; gunakan hanya pada ekspansi detail terfokus atau dialog/sheet.
   - Hormati preferensi aksesibilitas animasi rendah dan hindari animasi infinite (`rememberInfiniteTransition`) kecuali pada indikator rekaman aktif yang memiliki makna fungsional (*live mic/screen capture*).

---

## 10. Standar Aksesibilitas & Ergonomi Sentuh (Verified Rules)

1. **Aturan Ukuran Sentuh `>= 48.dp` (Compose Semantics Safe):**
   - Material 3 `IconButton` atau `FilterChip` bila diberi `.minimumInteractiveComponentSize().testTag(...)` dapat mengekspos node `testTag` dengan tinggi intrinsik `32–40.dp` di Compose semantics tree.
   - **Standar Kode Wajib HariMu:**
     - Pada `IconButton`: `.sizeIn(minWidth = 48.dp, minHeight = 48.dp)`
     - Pada `FilterChip` / `Button` / `OutlinedButton` / `TextButton`: `.heightIn(min = 48.dp)`
     - Letakkan `.testTag(...)` pada modifier yang sama atau setelah modifier dimensi agar test aksesibilitas & TalkBack melihat bounds `>= 48.dp`.
2. **Semantics Atomik & Content Descriptions:**
   - `ToolCard`: `Modifier.clickable(role = Role.Button)` + label tombol favorit terpisah `R.string.cd_toggle_favorite`.
   - `ParamToggle`: `Modifier.toggleable(role = Role.Switch)` pada satu baris penuh (`Switch(onCheckedChange = null)`) agar TalkBack membacakan label + status switch sebagai satu kontrol atomik.
   - Semua `IconButton` dan `Image` non-dekoratif wajib punya `contentDescription` dari `strings.xml` (`values/` + `values-en/`). Ikon dekoratif wajib `contentDescription = null`.
3. **Navigasi Keyboard & Urutan Fokus:**
   - `HariMuSearchBar` memakai `ImeAction.Search`; form input memakai `ImeAction.Next`/`Done`.
   - Screen sekunder atau modal custom wajib mendukung tombol Back sistem (`BackHandler`) menuju induk yang wajar.

---

## 11. Peta Eksekusi & Prioritas Upgrade untuk Agent Berikutnya

Untuk membawa seluruh frontend HariMu ke standar spesifikasi di atas secara bertahap dan aman (tanpa regresi pada 204 tool), ikuti urutan prioritas berikut:

1. **Fase A — Polish Kontras, Token & Performa `core/design` + `HomeScreen` + `HistoryScreen`:**
   - ✅ SELESAI (Fase 14): Migrasi `GroupGridCard` (`HomeScreen.kt:460,543,697`) dan `ResultItemRow` (`ToolResultComponents.kt:798-799`) ke `HariMuThemeTokens.semantic.contrastSafeAccent(accent)` — terverifikasi di kode.
   - ✅ SELESAI (Fase 7A, R-10; terverifikasi Fase 14): `TextResultPreview` (`ToolResultComponents.kt`) membaca file secara asinkron di `Dispatchers.IO` via `produceState` dengan batas aman `<= 64 KB`.
   - ✅ SELESAI (Fase 10, 2026-12-04; `docs/uiux-redesign/10-FINAL.md` §4): `key` + `contentType` lengkap di seluruh item `items`/`itemsIndexed` berulang di `HomeScreen.kt` (3 situs) dan `HistoryScreen.kt` (daftar job + riwayat + unggahan cloud — termasuk 1 situs unggahan yang terlewat audit Fase 3). `FavoritesScreen.kt` dan `CatalogScreen.kt` kini SUDAH punya `contentType` (Fase 10 tindak lanjut butir 3, `10-FINAL.md` §12.3: `FavoritesScreen.kt:170/:243`, `CatalogScreen.kt:203/:234/:362/:373`) — kalimat lama di bullet ini ("tetap tanpa `contentType`") dikoreksi 2026-12-08.
   - Terapkan `.heightIn(min = 48.dp)` pada `FilterChip` di `HistoryScreen.kt` dan `.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` pada `ResultItemRow` action buttons.
2. **Fase B — Penyatuan Shell, Search & Discovery:**
   - ✅ SELESAI (terverifikasi Fase 14): Judul & aksi kontekstual pada `HariMuTopBar` untuk 5 tab `TopLevelDestination` (`MainActivity.kt:335-342`).
   - Tambahkan shortcut jelas dari `HomeScreen` ke *"Semua 202 Alat"* (`CatalogRoute()`) dan filter engine di hasil pencarian Home.
   - Refactor `HomeScreen` agar memakai `HariMuSearchBar` (tetap mempertahankan `testTag("home_search_input")`).
3. **Fase C — Hardening Performa & Lokalitas Studio + Settings:**
   - ✅ SELESAI (terverifikasi Fase 14): Scan disk `SettingsScreen.kt` sudah di `refreshStorageAndModels()` pada `Dispatchers.IO` (`:135-142`), bukan `remember` sinkron.
   - ✅ SELESAI (terverifikasi Fase 14): Kalkulasi koordinat playhead `AudioStudioScreen.kt` sudah memakai `horizontalScrollPx` eksplisit ke overlay Canvas (`:679-685`); `.collectAsState()` sudah 0 kemunculan di `app/src/main` (hanya `.collectAsStateWithLifecycle()`).
   - Gantikan sisa string hardcoded di `ImageMatrixScreen`, `AudioStudioScreen`, `BackupScreen`, `CloudConnectionsCard`, `FilterPreviewCard`, dan `PdfPagePickerCard` ke `res/values/strings.xml` + `res/values-en/strings.xml`.
   - Terapkan *Canonical Two-Pane Layout* pada `Width >= 840.dp` di `ToolScreen` dan Studio utama.

### Definition of Done (DoD) per Perubahan UI
- [ ] Tidak ada hardcode hex warna, ukuran font non-`sp`, atau string UI mentah di luar `strings.xml`.
- [ ] Seluruh kontrol interaktif memiliki bounds semantics `>= 48.dp` dan lolos inspeksi `fontScale = 1.5f` + `Light/Dark/AMOLED`.
- [ ] Zero I/O sinkron di dalam komposisi atau callback SAF main-thread.
- [ ] `LazyColumn`/`LazyRow` memakai `key` stabil dan `contentType`.
- [ ] Build & test hijau: `gradle :app:assembleDebug :app:testDebugUnitTest :app:lintDebug`.

# 11 — Katalog: Indeks Bengkel (Arah Desain ke-9)

> **Status:** Implementasi di disk (branch `fix/qr-ocr-mlkit-errors`, di atas perbaikan QR/OCR/ML Kit yang belum commit); belum push — push + CI urusan main agent setelah owner setuju.
> **Tanggal:** 2026-12-08
> **Perintah owner:** "Desain Ulang Katalog Dulu" — 2026-12-08 05:15 WIB, setelah investigasi 04:47 WIB membuktikan layar Katalog tidak pernah di-redesign v8.
> **Fondasi resmi:** `docs/DESIGN-SYSTEM.md` (Precision Pocket Workshop), repo-root `SKILL.md` (`harimu-android-dev`), `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §0.1 (aturan mengikat), `docs/uiux-redesign/10-FINAL.md` §12.3.

## 1. Arah ke-9 — "Indeks Bengkel" (Workshop Index)

Katalog menjawab **"alat apa yang ada dan di mana"** — seperti indeks bengkel: grup sebagai
laci berlabel, alat sebagai kartu perkakas, angka sebagai telemetri mono. Katalog **bukan**
dashboard (itu Home — KPI, sapaan, Akses Cepat) dan **bukan** ruang job (itu History — status,
progres, aksi). Tidak ada KPI, sapaan, atau strip status di layar ini; tidak ada progress bar job.

Bahasa visual yang diterapkan adalah bahasa v8 yang sudah ada — bukan gaya baru:

- Fondasi `DESIGN-SYSTEM.md` §3: Vermilion `#FF6B2C` (fokal primer) + TealEmerald (sukses),
  PlusJakartaSans (niat) + JetBrainsMono `tnum` (telemetri), permukaan tonal bertingkat tanpa
  shadow/glassmorphism/gradien aurora.
- Bahasa kartu grup v8 (`GroupGridCard` di `HomeScreen.kt:611`, `GroupHeader` di
  `DesignStatusAndCards.kt:425`): ubin ikon 44 dp aksen grup + judul grup + subjudul +
  lencana jumlah mono + chevron — diterapkan ke header seksi Katalog.
- Aksen grup (`ToolGroup.accentColor()`) hanya pada ubin ikon, lencana, dan aksen header —
  tidak membanjiri kartu (§3.1).

## 2. Keadaan sebelum perubahan (terverifikasi dari disk, bukan ingatan)

- 8 arah v8 (VIDEO, AUDIO, CONVERTER+CORE, PDF, HOME, JOBS, NUSANTARA, IMAGE) tidak mencakup
  Katalog; Katalog eksplisit di luar lingkup (`DESIGN-SYSTEM.md` §11, `10-FINAL.md` §12.3).
  Satu-satunya perubahan era v8 pada Katalog adalah `contentType` tak kasat mata (Fase 10
  tindak lanjut butir 3, `CatalogScreen.kt:203/:234/:362/:373`).
- Struktur layar pra-v8 yang dipertahankan: `TopAppBar` "Katalog" (`CatalogScreen.kt:141`),
  `HariMuSearchBar`, 2 baris `FilterChip` grup + kapabilitas, ringkasan hasil + "Atur Ulang
  Filter", `LazyColumn` seksi grup + `ToolRowCard`, `CatalogSectionHeader` dengan satu-satunya
  target ketuk berupa teks "Aksi".
- `ToolCard`/`ToolRowCard`/`GroupHeader`/`ToolIdBadge`/`EngineBadge`
  (`DesignStatusAndCards.kt`) sudah memakai token v8 (surface, border hairline, ubin ikon,
  `contrastSafeAccent`, `titleMedium`/`bodySmall`, target sentuh 48 dp) — **tidak diubah**.
- `CATALOG` punya `providesOwnTopBar = true` (`TopLevelDestination.kt`): shell tidak menampilkan
  top bar-nya sendiri di tab ini, jadi `TopAppBar` layar adalah satu-satunya header — tidak
  ada bar ganda, dan tidak ada yang dihapus di sini.
- Klaim dokumen yang terbukti basi (diperbaiki di sini, lihat §5): `DESIGN-SYSTEM.md` §11 dan
  `10-FINAL.md` §2 (baris 68) masih menulis `FavoritesScreen`/`CatalogScreen` "tetap tanpa
  `contentType`" — padahal keduanya sudah punya sejak Fase 10 tindak lanjut butir 3
  (`FavoritesScreen.kt:170/:243`, `CatalogScreen.kt:203/:234/:362/:373`).

## 3. Yang diubah

### 3.1 `CatalogScreen.kt` — Scaffold: insets eksplisit, tanpa perubahan visual

- `Scaffold` kini memakai `contentWindowInsets = WindowInsets.safeDrawing` eksplisit —
  konvensi yang sama dengan 11 layar studio lain (`AudioForgeScreen.kt:167`,
  `PdfVaultScreen.kt:208`, dst.) + shell, bukan mengandalkan default Scaffold.
- **Tanpa perubahan visual yang diharapkan:** shell (`HariMuAppShell.kt:70`) memakai
  `safeDrawing` dan meneruskan `innerPadding` ke `NavHost` lewat
  `.padding(innerPadding).consumeWindowInsets(innerPadding)` (`MainActivity.kt`), sehingga
  insets yang dilihat Scaffold dalam sudah terkonsumsi (= 0). Default Scaffold maupun
  `safeDrawing` eksplisit menghasilkan layout yang sama di sini. Klaim "celah ganda" dari
  investigasi tidak terbukti di screenshot maupun dari rantai insets ini — yang diperbaiki
  adalah keeksplisitan, bukan celah yang terlihat. Catatan yang sama berlaku untuk bunyi
  `DESIGN-SYSTEM.md` §6.2 ("WAJIB `WindowInsets(0)`"): di dalam shell yang mengonsumsi
  insets, `WindowInsets(0)` dan `safeDrawing` eksplisit setara; kode memilih konvensi
  codebase (`safeDrawing`).

### 3.2 `CatalogSectionHeader` — dari baris teks menjadi baris grup ala v8

Sebelumnya: ikon 20 dp + judul tebal + lencana angka polos + teks "Aksi" sebagai satu-satunya
target ketuk (lebar teks saja, di bawah 48 dp).

Sesudahnya (mengikuti `GroupGridCard`/`GroupHeader`):

- Seluruh baris bisa diklik (`clickable(role = Role.Button)`, `heightIn(min = 48.dp)`,
  `testTag("catalog_section_<GROUP>")` dipertahankan) — memilih grup, perilaku sama dengan
  ketuk "Aksi" sebelumnya.
- Ubin ikon 44 dp (`icons.tile`, radius `iconTile`, latar aksen 0.14f, tint `safeAccent`) —
  sama seperti `ToolCard`/`GroupHeader`.
- Judul `titleMedium` + **subjudul grup** (`group.subtitle(isEnglish)`, `bodySmall`,
  `onSurfaceVariant`, 1 baris) — baris ini kini membawa identitas grup yang sama seperti
  kartu grup di Home. Konsekuensi: tiap header seksi tumbuh ~1 baris (daftar 10 seksi
  memanjang); diterima karena header kini sejajar bahasa kartu grup v8.
- Lencana jumlah memakai `tool_count_label` ("%1$d tool" / "%1$d tools") dengan gaya yang
  sama seperti `GroupHeader` (mono tebal, `safeAccent`, border aksen) — sebelumnya angka
  polos tanpa satuan. Nilai dari data nyata (`section.tools.size`).
- ChevronRight di ujung (`cd_open_group`, "Buka Grup") sebagai affordance standar —
  menggantikan teks "Aksi".
- Perbedaan yang disengaja terhadap `GroupHeader` (dicatat, bukan kelalaian): judul
  `titleMedium` (bukan `titleLarge` seperti `GroupHeader` — mengikuti `GroupGridCard`,
  analog yang lebih dekat untuk baris daftar), subjudul `maxLines = 1` (bukan 2), latar
  ubin aksen 0.14f (bukan 0.16f), lencana di atas aksen 0.12f + border 0.34f (bukan
  `surface` + border 0.45f). Tinggi minimum efektif baris adalah 56 dp (ubin 44 dp +
  padding atas 8 dp + bawah 4 dp) — klaim "min 48 dp" terpenuhi lewat ubin + padding,
  bukan hanya lewat modifier `heightIn`.
- String `catalog_filter_group_action` ("Aksi"/"Action") tidak lagi dipakai di mana pun
  (satu-satunya pemakaian adalah di sini) — **dihapus dari `strings.xml` + `strings-en.xml`**
  (paritas terjaga, lihat §4).

### 3.3 Ringkasan hasil — angka menjadi telemetri mono

- Teks `catalog_results_summary` ("%1$d / %2$d tool") kini memakai `MonoTextStyle`
  (JetBrainsMono, tebal) — prinsip §1 DESIGN-SYSTEM butir 3: angka/telemetri memakai mono
  agar tidak bergetar. Teks dan `testTag("catalog_result_count")` tidak berubah.

### 3.4 Chip kapabilitas + urutkan — status terpilih memakai fokal Vermilion

- Chip kapabilitas (Semua/On-Device/Online/Model) dan chip urutkan (Default/A-Z) yang
  terpilih kini memakai `primaryContainer` + `onPrimaryContainer` (terang `#FFE5DA`/`#5D1900`,
  gelap `#4B1E0B`/`#FFDBCC` — tint Vermilion dari `Theme.kt`, tanpa hex baru).
- Chip "Semua" (`filter_all`, baris grup) juga memakai warna terpilih yang sama — chip ini
  tidak punya aksen grup, jadi fokal Vermilion adalah warna yang tepat; yang tetap memakai
  aksen grup + `contrastSafeAccent` hanyalah chip grup bernama (pola yang sudah benar).

### 3.5 Peluncur studio — `OutlinedButton` mentah menjadi `HariMuSecondaryButton`

- Kelima peluncur studio (`CatalogStudioLaunchers`: Video/Audio/Image/PDF/Converter) kini
  memakai `HariMuSecondaryButton` (`DesignInputsAndActions.kt:92`) — bentuk `control` 12 dp,
  tinggi min 48 dp — menggantikan `OutlinedButton` M3 mentah (bentuk stadium). Ikon,
  teks, dan semua `testTag` (`catalog_open_*_btn`) dipertahankan.

### 3.6 Yang TIDAK diubah (perilaku dipertahankan)

- `ToolCard`/`ToolRowCard`/`GroupHeader`/`ToolIdBadge`/`EngineBadge` — sudah sesuai token v8.
- `HariMuSearchBar`, logika filter/pencarian/favorit/urut (`CatalogDiscovery.kt`), navigasi
  5 tab, `TopAppBar` "Katalog", `EmptyState`, `key` + `contentType` di semua `Lazy*`.
- Tidak ada string baru, tidak ada dependensi baru, tidak ada token baru (Fase 1 melarang
  token per-area baru — tidak ada yang ditambahkan).

## 4. Angka

- @Test: **1056 → 1057** (+1, lihat §6). Kualifikasi baseline: 1056 adalah total worktree
  pra-Katalog yang belum commit (sudah termasuk 9 test QR/OCR/ML Kit); terhadap HEAD
  `a179aee0` (= 1047) totalnya +10.
- Strings: **1617/1617 → 1616/1616** (−1 `catalog_filter_group_action` id+en, paritas
  terjaga). Metode hitung: nama unik termasuk 1 `<plurals>` — metode baku repo sejak
  DECISIONS butir 66 (metode `<string>` saja: 1615/1615 di kedua sisi). Terhadap HEAD
  (`a179aee0`, 1616/1616) net-nya 0: +1 `qr_camera_error` dari perbaikan QR yang belum
  commit, −1 dari penghapusan di sini.
- Registry: tetap **206** (`ToolRegistry.kt` tidak tersentuh).
- ktlint 1.5.0: **0** pada berkas yang diubah (jejak run: `~/workspace/harimu-local-logs/catalog-redesign-ktlint.log`).

## 5. Dokumen yang diperbaiki

- `docs/DECISIONS.md` butir **67** — arah desain ke-9 + keputusan di atas.
- `docs/DESIGN-SYSTEM.md` §11 — bullet `contentType`: `FavoritesScreen`/`CatalogScreen`
  kini tercatat **SELESAI** (Fase 10 tindak lanjut butir 3), bukan "tetap tanpa contentType".
- `docs/uiux-redesign/10-FINAL.md` §2 baris 68 — kalimat yang sama dikoreksi (bertentangan
  dengan §12.3 di dokumen yang sama).

## 6. Test

- Test baru di `HomeCatalogDiscoveryTest.kt`: `catalogSectionHeaderClickSelectsGroup` — dari
  tampilan berkelompok, ketuk baris `catalog_section_CORE` (bukan teks "Aksi") → tampilan
  berubah ke grup terpilih: `catalog_section_CORE` hilang, `catalog_clear_filters_inline`
  muncul (filter aktif). Di test yang sama, lencana jumlah CORE terassert "32 tools"
  (`ToolRegistry.countByGroup(CORE) == 32`, `ToolRegistryTest:20`) dari teks yang terkumpul.
  Kualifikasi bukti: klik dibuktikan lewat aksi semantics (`OnClick` pada node ber-tag),
  bukan tap koordinat piksel — klaim "di mana saja" bersandar pada `clickable` di Row yang
  mencakup seluruh bounds baris (modifier `clickable` di luar `padding`, sehingga padding
  ikut terklik); assert "32 tools" bersifat se-layar (`collectAllText(...).any`), dan
  keunikannya (hanya CORE = 32) yang membuatnya sah, bukan penempatan badge-nya.
- Test lama yang menutup layar ini tetap berlaku tanpa perubahan:
  `HariMuUiAndNavigationTest` (navigasi + back), `HomeCatalogDiscoveryTest` (pencarian,
  filter kapabilitas, urutkan, empty + reset, buka tool).

## 7. Batas jujur

- Kompilasi Gradle penuh + eksekusi test belum terverifikasi lokal (Gradle lokal tidak bisa
  diandalkan — CI adalah verdict; preseden G2-I §6.3, PDF-visual, QR/OCR/ML Kit).
- Perubahan visual (warna chip terpilih, header seksi baru, ringkasan mono) hanya dibuktikan
  lewat struktur komposisi + testTag di Robolectric — **belum pernah dilihat di layar
  perangkat**. Verifikasi visual akhir dari screenshot perangkat owner.
- `fontScale = 1.5f` + Light/Dark/AMOLED tidak dijalankan lokal; header seksi memakai
  `heightIn(min = controls.minTouchTarget)` + `maxLines`/ellipsis mengikuti aturan §4
  DESIGN-SYSTEM, tetapi bukti lolosnya hanya dari CI + perangkat. Catatan khusus: tombol peluncur converter
  berubah dari `maxLines = 2` menjadi `maxLines = 1` (ikut `HariMuSecondaryButton`) —
  labelnya pendek ("Buka Studio", full-width) sehingga risikonya kecil; label peluncur PDF
  setengah-lebar sudah `maxLines = 1` sebelumnya (bukan regresi), tetapi pada
  `fontScale = 1.5f` berpotensi elipsis — perlu cek visual.
- `tool_count_label` berbentuk singular/plural yang tidak sempurna (bawaan, bukan dari
  perubahan ini): id selalu `"%1$d tool"`, en selalu `"%1$d tools"` — grup 1-tool tampil
  "1 tools" di EN. Memperbaikinya butuh `plurals` dan di luar lingkup ini.
- Tindak lanjut yang tidak dikerjakan di sini: `FavoritesScreen` (masih pra-v8 seperti
  Katalog dulu — kandidat arah ke-10 bila owner meminta); konten `contentType` di
  `FavoritesScreen` sudah ada (bukan bagian redesign ini).

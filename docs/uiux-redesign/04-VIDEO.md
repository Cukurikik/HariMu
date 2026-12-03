# Fase 4 — VIDEO CapCut Mobile Studio (UI/UX Redesign)

## 1. Ringkasan hasil

Arah VIDEO yang disetujui pemilik (v3 #03, di-keep 2026-12-03): **CapCut Mobile Studio** — preview besar, toolbar bawah, timeline jempol, ungu `#7C5CFF` / pink `#FF2E63`, ekspor hijau `#00D26A`. Target rencana §2.4/§3.4 tercapai sebagai restyle murni di atas engine yang sama: `VideoEditorScreen` disusun ulang (preview 55% → toolbar → timeline mini → inspector → kontrol proyek), toolbar baru `VideoToolToolbar` (6 tombol, semuanya pintasan ke aksi yang sudah ada), timeline mendapat playhead nyata + scrub lewat ruler + fallback thumbnail blok warna, preview mendapat tombol play tengah besar + timecode mono besar, ekspor menjadi pill hijau, kartu launcher hub + header VideoForge memakai aksen video.

**Tidak ada operasi edit baru. Tidak ada perubahan perilaku tool. ToolRegistry/ToolContract tidak disentuh. Tidak ada dependensi baru.**

## 2. File yang diubah / dibuat

| File | Status | Perubahan |
|---|---|---|
| `core/design/video/VideoToolToolbar.kt` | B | Baru (196 baris): `VideoToolbarActionId`, `VideoToolbarTarget` (`FocusSection`/`OpenTool`), `VideoToolbarItem`, `buildVideoToolbarItems(clip)` (murni), composable `VideoToolToolbar` (tombol bulat 56 dp + label, `LazyRow`, `key` + `contentType`, `testTag` `video_tool_toolbar` + `video_toolbar_*`). |
| `core/media/VideoEditorEngine.kt` (`VideoEditorMath`) | U | +5 fungsi murni + 1 data class: `timelineItemWidthsDp`, `playheadOffsetDp`, `timelinePositionMs`, `seekTargetForTimelineMs` (+ `TimelineSeekTarget`), `seekMsFromFraction`. |
| `core/design/video/TimelineTrack.kt` | U | Playhead overlay (garis `CapCutPink` 2 dp + chip timecode, offset fase layout, `testTag` `timeline_playhead`); ruler ketuk-untuk-seek (`testTag` `timeline_ruler`, tinggi 48 dp); fallback thumbnail blok warna + chip durasi; handle trim visual di klip terpilih; lebar item via `timelineItemWidthsDp`; slider zoom + indeks + border terpilih ungu; `getClipColor` dihapus (palet pindah ke Tokens). |
| `core/design/video/VideoPreview.kt` | U | Param `seekRequestMs` + `onSeekRequestConsumed`; tombol play tengah 72 dp (`testTag` `video_preview_center_play`, logika sama dengan tombol bawah); timecode kini mono tebal 16 sp; slider/marker/buffering/label kecepatan ungu. ExoPlayer + `release()` tidak berubah. |
| `core/design/video/ClipInspector.kt` | U | `enum InspectorSection` + param `highlightSection` (border ungu 2 dp pada seksi terfokus); slider 48 dp; semua aksen `ElectricOrange` → `CapCutPurple` (ikon via `contrastSafeAccent`); seksi Advanced kini dibungkus `InspectorSection` (judul sama). Parameter & validasi tidak berubah. |
| `core/design/video/ExportDialog.kt` | U | Chip resolusi terpilih ungu; ukuran estimasi ungu aman-kontras; tombol konfirmasi pill hijau (`CapCutExportGreen` + teks `DeepObsidian`, radius 100 dp). Logika ekspor tidak berubah. |
| `core/design/video/ToolLauncherCard.kt` | U | Ikon + teks "Buka" + badge memakai `CapCutPurple` (ikon/teks via `contrastSafeAccent`). Hanya dipakai `VideoForgeScreen` — tidak bocor ke area lain. |
| `feature/studios/VideoEditorScreen.kt` | U | Layout CapCut portrait + landscape; tombol ekspor TopAppBar pill hijau; state `seekRequestMs`/`focusedSection`/`focusRequest`; wiring toolbar → fokus/scroll inspector; wiring ruler → seek preview; playhead timeline dari posisi preview. Kontrol proyek pindah ke bawah (perilaku sama, semua `testTag` lama dipertahankan). |
| `feature/studios/VideoForgeScreen.kt` | U | Header jumlah tool nyata dari `ToolRegistry` (`tool_count_badge`, "30 tool", ikon ungu); disembunyikan saat mencari. Daftar tool tetap dari `ToolRegistry`. |
| `core/design/Tokens.kt` | U | +`TimelineClipPalette` (8 warna, dipindah dari `TimelineTrack.getClipColor`; §0.1 no. 3). Tidak ada token baru lain — teks di atas hijau memakai `DeepObsidian` yang sudah ada. |
| `core/design/ComponentPreviews.kt` | U | +`PreviewVideoToolToolbar` (terang + gelap; tanpa fokus + Potong terfokus). |
| `app/src/test/.../VideoToolbarAndTimelineTest.kt` | B | Baru: 7 test murni (lihat §5). |
| `app/src/main/res/values/strings.xml` + `values-en/strings.xml` | U | +6 string toolbar (lihat §4). Paritas 1267 → 1273. |
| `docs/DESIGN-SYSTEM.md` | U | +§8.5 (komponen video Fase 4). |
| `docs/DECISIONS.md` | U | +butir 41. |
| `docs/uiux-redesign/04-VIDEO.md` | B | Laporan ini. |

File Fase 3 (`daa509d`) tidak disentuh kecuali yang memang masuk lingkup Fase 4 di atas.

## 3. Pemetaan tombol toolbar → aksi nyata (rencana §3.4 (a))

| Tombol | Target | Bukti nyata |
|---|---|---|
| Potong | Fokus seksi Trim inspector (scroll + sorot border ungu) | Navigasi; kontrol trim tetap `RangeSlider` inspector |
| Teks | VID-15 Teks Overlay | Parameter rentang trim klip aktif (rumus sama dengan tombol inspector) |
| Stiker | VID-17 Overlay Gambar | Parameter rentang trim klip aktif |
| Efek | VID-28 Green Screen | Tanpa parameter (sama dengan tombol inspector) |
| Audio | VID-16 Tambah Audio | Tanpa parameter (sama dengan tombol inspector) |
| Filter | VID-26 Color Grading | `preset = "Manual"` (sama dengan tombol inspector) |

Pemetaan diuji murni (`VideoToolbarAndTimelineTest.toolbarItemsMapToRealActions`): 6 butir, urutan, target, parameter — dan setiap ID tool dibuktikan ada lewat `ToolRegistry.findById`. **Tanpa chip template:** tidak ada template/preset video yang benar-benar ada di kode (hanya preset resolusi ekspor + "Manual") — chip mati dilarang rencana §2.4; ini penyimpangan dari riset v3 yang disengaja dan sesuai rencana.

## 4. String (batch 4)

6 butir baru, ID + EN: `video_toolbar_trim` (Potong/Trim), `video_toolbar_text` (Teks/Text), `video_toolbar_sticker` (Stiker/Sticker), `video_toolbar_effects` (Efek/Effects), `video_toolbar_audio` (Audio/Audio), `video_toolbar_filter` (Filter/Filter). Tidak ada string yatim yang dihapus. Paritas ID/EN: **1267 → 1273** (terverifikasi dari disk).

String lain dipakai ulang: `tool_count_badge` ("%1$d tool") untuk header VideoForge, `action_resume`/`action_pause` untuk tombol play tengah, `editor_export_btn_short` untuk pill ekspor TopAppBar.

## 5. Test

Baru: `VideoToolbarAndTimelineTest` — **7 test murni** (Robolectric runner seperti `VideoEditorComponentsTest`, tanpa Compose):

1. `toolbarItemsMapToRealActions` — 6 butir + urutan + target + parameter + semua ID tool ada di registry.
2. `toolbarTrimRangeEndsAtClipEnd` — `endSec = 0f` bila trim akhir mencapai akhir klip (rumus sama dengan inspector).
3. `timelineItemWidthsMirrorRenderRules` — jepit [80, 300] dp; klip terpilih minimal 212 dp.
4. `playheadOffsetFollowsRealGeometry` — offset di tengah/akhir/batas klip + `null` di luar rentang dan tanpa klip.
5. `timelinePositionAccountsForSpeed` — posisi sumber → timeline dibagi kecepatan (2×: 4.000 ms sumber = 2.000 ms timeline); klip tak dikenal → 0.
6. `seekTargetForTimelineMsIsInverseOfPosition` — kebalikan posisi (termasuk jepit di luar rentang dan tanpa klip).
7. `seekMsFromFractionClamps` — fraksi → ms dengan jepit [0, total].

Total @Test: **622 → 629**. Test lama yang diperbarui: **tidak ada** — tidak satu pun test video lama menyentuh layout/tag yang diubah (semuanya logika murni `VideoEditorMath`/registry); semua `testTag` lama dipertahankan dan tidak ada asersi tampilan yang berubah.

**Tanpa Compose UI test — keputusan sadar:** repo ini nol `createComposeRule` (pola repo: Robolectric + test murni / ActivityController). Kontrak toolbar dibuktikan pada data pemetaannya (`buildVideoToolbarItems`); composable hanya me-render data itu dan meneruskan target yang dipilih. Menambah infrastruktur Compose-test pertama di repo (mode grafis Robolectric, risiko flaky) di luar lingkup restyle ini.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 41)

- **Handle trim visual saja, bukan drag.** Dua bar pink 4 dp di tepi thumbnail klip terpilih. Drag-to-trim tidak diimplementasikan: gestur drag horizontal di item `LazyRow` bertabrakan dengan scroll timeline (pemenang gestur ambigu); kontrol trim tetap `RangeSlider` inspector + tombol Potong (fokus seksi Trim). Bila owner meminta drag, itu butuh API ViewModel + disambiguasi gestur — pekerjaan terpisah.
- **Playhead dihitung dari posisi sumber preview, dibagi kecepatan.** `onPositionChanged` melaporkan posisi sumber absolut klip terpilih (dijepit [trimStart, trimEnd]); `timelinePositionMs` membaginya dengan kecepatan klip — tanpa ini playhead meleset 2× pada klip 2×. Arah sebaliknya (`seekTargetForTimelineMs`) mengalikan kembali.
- **Scrub lewat ruler, bukan lewat kartu klip.** Kartu klip sudah punya tap = pilih klip; ruler adalah strip statis berfraksi atas total durasi, jadi ketuk di sana memetakan jujur ke ms global. Ruler dibuat 48 dp agar memenuhi target sentuh (§0.1 no. 7); pemetaan memakai `usableWidth` yang sama dengan posisi tick (bukan lebar penuh) agar ketuk sejajar dengan label waktu.
- **Seek lintas klip: pilih klip dulu, lalu seek.** `onTimelineSeek` memanggil `vm.selectClip` bila posisi jatuh di klip lain, lalu mengisi `seekRequestMs`; efek seek di `VideoPreview` dideklarasikan SETELAH efek muat klip agar pada ganti klip seek diterapkan ke media baru, bukan klip lama.
- **Teks di atas hijau ekspor memakai `DeepObsidian`, bukan putih.** Putih di atas `#00D26A` gagal AA; `DeepObsidian` (`#11141C`, token yang sudah ada) kontras tinggi. Ikon putih di atas ungu (`CapCutPurple`) lolos ambang ikon 3:1 (~4,0:1).
- **Font tetap PlusJakartaSans Bold + JetBrainsMono** (keputusan Fase 1, opsi b) — riset v3 mengusulkan Poppins/Inter untuk video, ditolak oleh fondasi yang sama seperti Fase 1 (2 typeface, tanpa aset baru).
- **Media3 tetap 1.6.1; modul inspector tidak dipakai.** Skill `media3-inspector-metadata-thumbnails` menegaskan modul inspector baru ada di ≥ 1.9.0 — ekstraksi thumbnail tetap `MediaMetadataRetriever` platform seperti sebelumnya. Tidak ada perubahan dependensi; `LICENSES.md` tidak berubah.
- **Preview 55% hanya portrait.** Landscape memakai split 60/40 yang sudah ada (preview `weight(1f)` di panel kiri + toolbar di bawahnya); 55% viewport adalah patokan portrait.
- **Kontrol proyek pindah ke bawah di portrait** (judul + tambah klip + resolusi). Agar preview benar-benar 55% di atas; perilaku dan `testTag` tidak berubah. Saat proyek kosong, tombol tambah klip berada tepat di bawah status kosong timeline — tetap terjangkau.

## 7. Verifikasi lokal

- **ktlint 0** pada 12 file yang diubah/ditambah (setelah `--format` satu kali: re-indentasi isi seksi Advanced `ClipInspector` yang kini terbungkus `InspectorSection` + urutan import `ExportDialog`).
- **check-secrets OK** (`check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)`).
- **Kompilasi lokal: BUILD SUCCESSFUL dalam 6m 59s** (`:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`, log `~/workspace/harimu-local-logs/uiux-f4-compile2.txt`). Percobaan pertama gagal dalam 4m 8s karena 3 import kurang (`pointerInput` paket salah, `Icon` di toolbar, `Row` di forge screen) — diperbaiki, ktlint 0 lagi, kompilasi kedua hijau. 0 unresolved reference.
- **Eksekusi test lokal: tidak dijalankan** (pola Fase 1–3: Gradle Test Executor timeout di VM; verifikasi penuh lewat CI setelah push).
- **Paritas string:** 1273/1273 (dihitung dari disk). **@Test:** 629 (622 + 7 baru, dihitung dari disk).
- **Tidak ada angka palsu baru:** playhead + timecode + chip durasi + hitungan tool semuanya dari data nyata (`VideoEditorMath`, `ToolRegistry`, posisi ExoPlayer). Tidak ada `collectAsState()` telanjang yang ditambahkan (layar tetap `collectAsStateWithLifecycle`).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Full suite hijau (ekspektasi TOTAL=629 FAILURES=0), termasuk 7 test baru dan 5 file test video lama.
- `android-ci` hijau (ktlint + check-secrets + lint + instrumented + gateway).
- Perilaku runtime yang hanya bisa dibuktikan di perangkat/CI: tombol play tengah, scrub ruler → preview, playhead mengikuti playback, fallback thumbnail saat berkas tidak punya frame, sorot seksi Trim saat Potong diketuk (scroll ke inspector).

## 9. Catatan untuk koordinator (push)

- Basis: remote HEAD `daa509d` (Fase 3). Manifest harus dibangun dengan compare script terhadap `daa509d` — file Fase 4 saja (11 file main — 10 diubah + 1 baru — + 1 file test baru + 2 strings + 3 dokumen, lihat §2; total 17 file). Perhatian: working tree berisi banyak perubahan fase-fase sebelumnya yang belum ter-commit di git lokal (HEAD lokal basi) — JANGAN push delta compare mentah; hanya file di §2.
- File baru (untracked, wajib masuk manifest): `core/design/video/VideoToolToolbar.kt`, `app/src/test/.../VideoToolbarAndTimelineTest.kt`.
- Pesan push yang disarankan: `UI/UX Fase 4: VIDEO CapCut Mobile Studio (toolbar + playhead + scrub + pill ekspor)`.
- Setelah push: spawn monitor CI (ekspektasi TOTAL=629 FAILURES=0). **Jangan push file Fase 5 sebelum Fase 4 hijau** (pola Fase 2–3).
- Risiko yang diketahui: (1) `LaunchedEffect(seekRequestMs)` vs efek muat klip — urutan deklarasi menjamin seek diterapkan setelah muat; bila CI menunjukkan seek lintas klip gagal, itu tempat pertama yang diperiksa. (2) Playhead overlay memakai `LazyListState` + `clipWidths` — bila lebar item berubah (zoom), `remember` menghitung ulang; playhead ikut. (3) `VideoPreviewPlaceholder` internal memaksa tinggi 200 dp (sudah ada sebelum fase ini) — placeholder tetap 200 dp meski preview 280→55%; bukan regresi Fase 4.

## 10. Rekomendasi fase berikutnya (Fase 5 — AUDIO Analog Tape Deck)

- Rencana §2.5/§3.5: verifikasi dulu sumber level jarum VU (§2.5 opsi a/b) dan catat — itu gerbang Fase 5, seperti gerbang peta Fase 8.
- Pola yang terbukti di Fase 4 dan bisa dipakai ulang: fungsi murni dulu + test murni dulu (`VideoEditorMath` + `VideoToolbarAndTimelineTest`), baru composable; pemetaan tombol→aksi sebagai data (bukan lambda tersebar) agar dapat diuji.
- Perhatian: `AudioStudioScreen` 1.120 baris dengan timeline multi-track — restyle di sana lebih berat dari `VideoEditorScreen`; alokasikan waktu kompilasi main ~11 menit seperti Fase 3.

# Fase 9 — IMAGE Tumpukan Lapisan (UI/UX Redesign)

## 1. Ringkasan hasil

Arah IMAGE v8 (Tumpukan Lapisan) selesai diimplementasikan di disk. Satu gambar
dapat disusun sebagai tumpukan operasi (Potong, Ubah Ukuran, Kompres, Watermark,
Putar, Filter) yang bisa diurutkan ulang dan dinyalakan/dimatikan per langkah;
pratinjau + lencana ukuran hasil mengikuti tumpukan — keduanya dari data nyata
(lihat §3). Layar baru `ImageOperationStackScreen` (route
`ImageOperationStackRoute`) dengan pintu masuk kedua di hero card Image Forge
(tombol sekunder) + fallback `"STACK"`.

- **File:** 7 baru + 6 diubah + laporan ini + DESIGN-SYSTEM §8.10 + DECISIONS
  butir 46 (lihat §2).
- **@Test: 669 → 692 (+23 baru)** — 13 model murni + 7 VM + 3 UI.
- **Strings: 1360/1360, paritas exact** (batch 9: 40 butir/sisi; lihat §4
  untuk catatan selisih baseline 1 butir).
- **ktlint: 0** pada 14 berkas yang diubah (32 pelanggaran diperbaiki `ktlint -F`).
- **check-secrets: exit 0.**
- **Kompilasi lokal: main + test LOLOS** (0 `error:` di log; lihat §7).
- **Eksekusi test lokal: TIDAK TERBUKTI** — Gradle Test Executor timeout 120 dtk
  (infrastruktur, 0 test berjalan; lihat §7). **CI adalah verdict penuh.**

## 2. File yang diubah / dibuat

Baru (7):

| Berkas | Isi |
|---|---|
| `app/src/main/java/com/harimu/app/core/image/ImageOperationStack.kt` | Model murni: sealed `ImageOperation` (6 operasi) + `ImageOperationStack` immutable + `resultDimensionsAfter` + `estimateResultBytes` |
| `app/src/main/java/com/harimu/app/core/image/ImageOperationApplier.kt` | Pemetaan operasi → `ImageEngine` (tanpa engine baru) |
| `app/src/main/java/com/harimu/app/core/design/image/OperationStackPanel.kt` | Panel: pratinjau + lencana + saklar tumpukan + daftar langkah + editor parameter per operasi |
| `app/src/main/java/com/harimu/app/feature/studios/ImageOperationStackViewModel.kt` | VM: sumber, mutasi tumpukan (sinkron), render pratinjau (debounce 300 ms), ekspor |
| `app/src/main/java/com/harimu/app/feature/studios/ImageOperationStackScreen.kt` | Layar: pemilih gambar, panel, sheet tambah langkah, dialog ekspor |
| `app/src/test/java/com/harimu/app/ImageOperationStackTest.kt` | 13 test model murni (gerbang) |
| `app/src/test/java/com/harimu/app/ImageOperationStackViewModelTest.kt` | 7 test VM (Robolectric) |

Diubah (6 + dokumen):

| Berkas | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/design/image/ImageMatrixComponents.kt` | Restyle `ImageMatrixLayerRow`: pegangan susun motif + kartu redup alpha 0.6 saat `!visible`; semua `testTag` + callback dipertahankan; engine/VM matriks tidak disentuh |
| `app/src/main/java/com/harimu/app/core/design/image/ImageToolLauncherCard.kt` | `ImageMatrixHeroCard` mendapat param `onOpenOperationStack` + tombol sekunder `image_forge_open_stack_btn` |
| `app/src/main/java/com/harimu/app/feature/studios/ImageForgeScreen.kt` | Param `onOpenOperationStack` + fallback `"STACK"` |
| `app/src/main/java/com/harimu/app/MainActivity.kt` | Route `ImageOperationStackRoute` + composable + lambda ke `ImageForgeScreen` |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | `PreviewOperationStackPanel` |
| `app/src/test/java/com/harimu/app/ImageForgeAndMatrixTest.kt` | +3 test UI (hub, empty state, restyle matriks) + helper `findByTagPrefix` |
| `app/src/main/res/values/strings.xml`, `values-en/strings.xml` | Batch 9: 40 butir/sisi |
| `docs/DESIGN-SYSTEM.md` | §8.10 |
| `docs/DECISIONS.md` | Butir 46 |

Tidak diubah: `ToolRegistry` / `ToolContract`, `ImageMatrixScreen.kt`,
`ImageMatrixViewModel.kt`, `ImageEngine.kt`, `ImageIO.kt`, `ImageFormatMatrix.kt`
(0 dependensi baru; 0 perubahan `docs/LICENSES.md` — tidak ada aset/data baru).

## 3. Kontrak kejujuran — apa yang bergerak dan dari data apa

| Indikator | Sumber data nyata |
|---|---|
| Pratinjau | Bitmap hasil penerapan operasi aktif pada salinan sumber yang diperkecil (sisi terpanjang 1080 px, `Dispatchers.Default`, debounce 300 ms, pratinjau pensiun di-recycle). Bukan gambar palsu: tanpa sumber, pratinjau kosong. |
| Lencana ukuran hasil | Estimasi dari encode nyata pratinjau (`ImageIO.encodeToBytes` pada pratinjau) yang diskalakan rasio piksel hasil vs pratinjau (`estimateResultBytes`); SELALU berlabel "Perkiraan". Angka pasti hanya setelah ekspor. |
| Dimensi hasil (WxH) | `resultDimensionsAfter` dari dimensi sumber nyata + operasi geometri aktif (cerminan matematika `ImageEngine`). |
| Urutan lapisan | Urutan penerapan = urutan daftar atas→bawah; kartu yang dimatikan dilewati (`applyOrder()`); saklar tumpukan mati = pratinjau gambar asli, operasi tetap tersimpan. |
| Format/kualitas ekspor | `Compress` aktif TERAKHIR di tumpukan (default JPG/85); dialog ekspor memakai nilai itu sebagai awal. |
| Pesan selesai ekspor | Nama + ukuran berkas nyata yang ditulis (`dest.length()` + `formatBytes`). |
| Ekspor | Engine yang sama dengan tool IMG (`ImageEngine` + `ImageIO.encode` + `createOutputFile("STACK", …)`) pada resolusi penuh. **Tanpa pencatatan riwayat** (tidak ada id tool untuk alur ini — lihat §6) dan tanpa unggah cloud. |

## 4. String (batch 9)

40 butir baru per sisi, tanpa penghapusan yatim: `op_stack_*` (33: title,
subtitle, meta, pick_image, no_image_*, add_step(_title), export(_ing/_done/
_failed), stack_enabled, estimate, dimensions, empty, watermark_hint,
quality, scale, opacity, tiled, no_limit, preview, ratio_original,
choose_format/ratio/preset/position/degrees, msg_export_need_image/
cancelled/rendering/saving) + `op_crop/resize/compress/watermark/rotate/
filter` (6) + `image_forge_open_stack` (1).

**Paritas ID/EN: 1360/1360, terverifikasi dari disk** (nama unik, tanpa duplikat,
himpunan identik). Catatan akuntansi: laporan Fase 8 mencatat baseline 1319,
tetapi disk sebelum Fase 9 berisi 1320 nama unik — selisih 1 butir berasal dari
fase sebelum Fase 9 (batch Fase 8 di disk tepat 17: 16 `nusantara_map_*` +
`utility_close`); batch 9 sendiri tepat 40 per sisi, dihitung dari blok yang
disisipkan.

String yang dipakai ulang (bukan batch 9): `cd_image_layer_up/down/delete/
visible` (tombol kartu operasi), `action_open/share/save/cancel/close`
(dialog ekspor), `toast_saved/save_failed` (SAF), `cd_back`.

## 5. Test

**Baru: 23 (total 669 → 692).**

- `ImageOperationStackTest` (13, murni, tanpa Robolectric): default tumpukan
  kosong (JPG/85), tambah + urutan, toggle (dilewati `applyOrder`, tetap
  tersimpan), geser + jepit di ujung + id tak dikenal (no-op), pindah indeks,
  hapus, update parameter, tumpukan mati (menyembunyikan tapi menyimpan operasi),
  format/kualitas efektif dari `Compress` aktif terakhir, dimensi hasil
  (potong 1:1 pada 1600×900 → 900×900; 16:9 tidak berubah; "Asli" tidak berubah;
  9:16 → 506×900; ubah ukuran 50% → 500×400; maxEdge 400 pada 1000×800 →
  400×320; skala 500% dijepit ke 2× → 2000×1600; putar 90 menukar sisi, 180
  tidak; kombinasi potong+ubah ukuran+putar → 400×400), estimasi byte
  (100.000 B @ 1 jt px → 400.000 B @ 4 jt px; penjaga nol → 0).
- `ImageOperationStackViewModelTest` (7, Robolectric): tambah/urutan, toggle,
  geser, hapus, format efektif, tumpukan mati, ekspor tanpa sumber gagal jujur
  (`ToolProgress.Failed`). Mutasi tumpukan mengubah state secara sinkron;
  render pratinjau asinkron (debounce 300 ms) tidak diuji di sini — CI yang
  memverifikasi jalur asinkronnya.
- `ImageForgeAndMatrixTest` (+3, Robolectric): tombol stack ada di hub +
  klik memanggil callback (matriks tetap ada sebagai pintu masuk pertama);
  layar stack menampilkan empty state tanpa gambar (`op_stack_pick_image_btn`);
  kartu matriks tetap ter-render setelah restyle (`matrix_layer_card_*` /
  `vis_*` / `del_*` via `findByTagPrefix`).

**Test lama yang diperbarui: tidak ada.** Semua `testTag` IMAGE lama
dipertahankan. `@Ignore`: 0.

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 46)

- **Dua sistem lapisan dipisahkan dengan tegas (§4 laporan ini).** (a) Lapisan
  komposisi matriks — SUDAH ADA, tidak ditulis ulang; Fase 9 hanya me-restyling
  barisnya. (b) Lapisan operasi — model BARU fase ini. Dialog ekspor stack
  sengaja BUKAN `ImageMatrixExportDialog` (dialog itu menerima
  `List<MatrixLayer>`).
- **Tanpa drag-reorder (keputusan dengan bukti).** Rencana §2.9 meminta "handle
  seret 1:1 + spring 220 ms". Verifikasi dari AAR `foundation-android 1.8.1` di
  cache Gradle (ekstrak `classes.jar`, `javap` + `grep` atas seluruh kelas
  `lazy/`): `detectReorder`/`detectReorderAfterLongPress` TIDAK ADA
  (0 kecocokan; 5 berkas yang disebut grep awal adalah kecocokan `animateItem`,
  bukan reorder). Yang tersedia hanya `animateItem()` pada `LazyItemScope`.
  Menambah library `reorderable` hanya demi drag melanggar scope minimal +
  butuh pemeriksaan lisensi. Yang dipakai: pegangan susun sebagai motif visual
  (tanpa semantics klik) + tombol Naik/Turun 48 dp (aksesibel keyboard/TalkBack)
  + `animateItem()`. Preseden: Fase 4 trim handle visual saja.
- **Ekspor tanpa riwayat / tanpa cloud.** Tidak ada id tool untuk alur tumpukan;
  mengaitkannya ke IMG-47 akan memalsukan asal berkas di Riwayat.
- **Editor parameter per operasi:** Potong = chip rasio; Ubah Ukuran = slider
  skala 25–200% (maxEdge hanya di model, tidak diekspos di UI v1); Kompres =
  chip format + slider kualitas; Watermark = teks + opasitas + posisi + ubin;
  Putar = chip 90/180/270; Filter = chip 6 preset. Label posisi watermark
  adalah nilai data `ImageEngine` (ditampilkan apa adanya, seperti label blend
  di matriks).
- **Saklar cepat tumpukan** (`stackEnabled = false`) = pratinjau gambar asli;
  operasi tetap tersimpan.
- **Tidak ada Compose UI test** (repo nol `createComposeRule`; kontrak dibuktikan
  lewat test murni + Robolectric semantics, pola Fase 1–8).

## 7. Verifikasi lokal

- **Gerbang model — RED terbukti.** Test ditulis dulu; run
  `:app:testDebugUnitTest --tests "com.harimu.app.ImageOperationStackTest"`
  exit=1, `unresolved reference 'image'` di 3 baris import test (log
  `~/workspace/harimu-local-logs/uiux-f9-gate-red.txt`).
- **Run GREEN gerbang — terpotong.** Run yang sama setelah model ditulis sempat
  berjalan (persetujuan diketuk ~20 menit kemudian; log
  `uiux-f9-gate-green.txt` mencatat 0 `error:` dan `:app:compileDebugKotlin` +
  `:app:compileDebugUnitTestKotlin` lolos) tetapi terpotong SIGTERM koordinator
  saat fase eksekusi test — hasil 13 test model TIDAK tercatat dari run itu.
- **ktlint: 0** pada 14 berkas (log `uiux-f9-ktlint2.txt`; 32 pelanggaran
  diperbaiki `ktlint -F`, log `uiux-f9-ktlint-format.txt`).
- **check-secrets: exit 0** (`check-secrets: OK (tidak ada pola secret /
  bypass / host terlarang / cleartext)`, log `uiux-f9-check-secrets.txt`).
- **Kompilasi lokal: LOLOS.** Run gabungan
  `:app:compileDebugKotlin :app:compileDebugUnitTestKotlin
  :app:testDebugUnitTest --tests "com.harimu.app.ImageOperationStackTest"
  --tests "com.harimu.app.ImageOperationStackViewModelTest"` (log
  `uiux-f9-compile-test.txt`, 21 mnt 28 dtk, 18 task executed): **0 `error:`** —
  kedua task kompilasi selesai; kegagalan terjadi di task test (lihat bawah).
- **Eksekusi test lokal: GAGAL INFRASTRUKTUR, 0 test berjalan.** `:app:testDebugUnitTest`
  FAILED dengan `Test process encountered an unexpected problem. Unable to
  connect to the child process 'Gradle Test Executor 1'... connection attempt
  hit a timeout after 120.0 seconds... build machine is extremely loaded.`
  Tidak ada XML hasil untuk kedua kelas test baru. Ini batasan lokal yang sama
  seperti fase-fase sebelumnya (bukan kegagalan kode/test). NPE KSP di log
  adalah yang non-fatal yang sudah didokumentasikan Fase 13 (muncul juga di run
  sukses).
- **Persetujuan run validasi gabungan tercatat `timed_out`** di sisi runtime —
  run TIDAK diulang (menunggu persetujuan baru bila koordinator meminta;
  lagipula CI adalah verdict yang berlaku setelah push).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Eksekusi 23 test baru (13 model + 7 VM + 3 UI) — 0 yang berjalan lokal.
- Total suite yang diharapkan: **TOTAL=692 FAILURES=0**.
- Jalur asinkron VM (render pratinjau debounce + ekspor) hanya terverifikasi
  lewat CI; mutasi tumpukan sinkron sudah diuji di VM test.
- Tidak ada perubahan perilaku matriks yang diharapkan (restyle hanya visual);
  test matriks lama + 3 test baru adalah penjaganya.

## 9. Catatan untuk koordinator (push)

- **Remote HEAD saat laporan ini ditulis: `da4bf1f`** (bukan `fa43802` — koordinator
  sudah mendorong fix Fase 8 `NusantaraMapProjectionTest` sebagai `da4bf1f`,
  parent `fa43802`, 1 berkas). Push Fase 9 memakai parent `da4bf1f`.
- **HANYA 17 berkas Fase 9** (7 baru + 6 diubah + strings ID/EN + DESIGN-SYSTEM
  + DECISIONS + laporan ini) — jangan sertakan berkas fase lain dari working
  tree. Perhatian: `docs/LICENSES.md` tampak termodifikasi di `git status`
  tetapi BUKAN dari Fase 9 (tidak ada aset/data baru fase ini) — jangan ikut
  push kecuali koordinator memverifikasi asalnya.
- **JANGAN push `.github/workflows/*`** (403, seperti biasa).
- Setelah push: monitor CI, harapkan **TOTAL=692 FAILURES=0**; bila MERAH,
  diagnosis dari log — pertama periksa apakah kegagalan ada di 23 test baru
  atau flaky lama (pola Fase 2/5: fixture-vs-guard produksi dulu, bukan
  melemahkan assertion).
- Tidak ada dependensi baru, tidak ada secret, tidak ada perubahan
  ToolRegistry/ToolContract.

## 10. Rekomendasi fase berikutnya (Fase 10 — Finalisasi)

- Sweep aksesibilitas: tombol Naik/Turun + Switch per kartu sudah 48 dp dan
  berlabel; yang belum diaudit — slider editor parameter (apakah TalkBack
  mengumumkan nilai skala/kualitas/opasitas dengan benar) dan `ModalBottomSheet`
  tambah langkah.
- Audit performa: pratinjau 1080 px + debounce 300 ms sudah sesuai rencana;
  periksa daur hidup bitmap saat gambar sumber diganti berulang kali (recycle
  sumber lama sudah ada di `setSource`; pratinjau pensiun di-recycle di
  `scheduleRender`).
- Bila pemilik meminta: ekspos `maxEdge` di editor Ubah Ukuran (model sudah
  mendukung; UI v1 hanya slider skala) dan/atau tambah operasi Filter
  brightness/contrast/saturation (model `Filter` saat ini hanya preset —
  `ImageEngine.applyFilter` punya parameter tersebut, tetapi preset yang
  dipakai fase ini tidak mengeksposnya).
- Hitung ulang paritas strings + @Test total dari disk sebelum laporan akhir
  Fase 10 (catatan selisih baseline 1 butir di §4 agar tidak terulang).

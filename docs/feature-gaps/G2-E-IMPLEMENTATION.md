# Fase G2-E — Pencari Duplikat + Analisis Penyimpanan (CORE-28, S-5)

**Tanggal:** 2026-12-05 · **Sumber:** `~/workspace/research_notes/harimu-feature-gaps/report.md` §S-5
(baris 127-129) + daftar Gelombang 2 (:244) · **Skill pendukung:**
`~/workspace/skills-all/openclaw-easy/learned/file-manager` (operasi batch, klasifikasi
cerdas, **pembersihan berkas duplikat**, rename batch, sinkronisasi direktori) —
SKILL.md-nya dibaca dulu sebelum membangun.
**Status:** implementasi selesai di disk, menunggu verifikasi parent + push + CI.

## 1. Verifikasi dari kode dulu (bukan dari dokumen)

S-5 ternyata **BENAR-BENAR BARU** — kebalikan dari G1-B/G2-D yang sebagian besar sudah ada.
Yang dicek dari kode (grep `duplikat|duplicate|hash|penyimpanan|storage` di `app/src/main`
+ katalog):

1. **Tidak ada pencari duplikat.** `grep duplikat|duplicate` di `app/src/main` hanya
   menemukan dedup ID di `ToolRegistry` + duplikasi layer/track di editor — bukan duplikat
   berkas. Tidak ada hashing berkas, tidak ada kelompok duplikat, tidak ada ringkasan
   per grup tool di mana pun.
2. **`FileStorageManager` internal memang sudah ada — tapi hanya itu.** Yang dimilikinya:
   ukuran direktori, bersihkan temp-cache, ruang disk. Tidak ada hash, tidak ada analisis
   per grup, tidak ada UI.
3. **Tidak ada layar analisis penyimpanan.** Tidak ada screen, ViewModel, atau tool yang
   menampilkan pemakaian penyimpanan per grup tool.

Aturan dari skill file-manager yang dipakai: symlink dilewati saat pemindaian; **jangan
hapus otomatis tanpa konfirmasi** (skill menekankan konfirmasi pengguna sebelum hapus
batch).

## 2. Yang dikerjakan

### 2.1 Engine murni — `core/files/DuplicateFinderEngine.kt` (262 baris)

Pure JVM, tanpa dependensi Android — bisa dibuktikan dengan kotlinc langsung (§5):

- **SHA-256 streaming** (buffer 8 KB) — berkas besar tidak pernah dimuat sekaligus ke
  memori.
- **Dua fase:** kelompokkan dulu berdasarkan ukuran; hash hanya dihitung untuk ukuran yang
  bertabrakan. Berkas berukuran unik tidak pernah di-hash.
- **Symlink dilewati** (aturan skill file-manager) — baik di root maupun di anak direktori.
- **`toolIdOf()`** mem-parsing nama `HariMu_<TAG>_<yyyyMMdd_HHmmss>.<ext>`, berjangkar pada
  suffix stamp `_\d{8}_\d{6}` karena TAG boleh mengandung `_` (mis. `MY_TAG`).
- **`deleteFiles()` menolak di level canonical-path:** path yang dilindungi, berkas di luar
  root yang diizinkan, direktori, dan berkas yang hilang — semuanya masuk `failedPaths`,
  bukan terhapus diam-diam.
- **`defaultDeletePaths()`** = semua berkas per kelompok kecuali yang tertua.
- `StorageSummary`: total berkas/byte, `byGroup` (jumlah berkas + byte per grup tool),
  `tempBytes`, `freeBytes`. `DuplicateGroup.reclaimableBytes` = ukuran × (n − 1).

### 2.2 Tool baru CORE-28 — `feature/tools/GapWave2Tools.kt` (35 baris)

`DedicatedTool`, `requiresUploadConsent = false` (S-6, on-device, tanpa jaringan).
Tool interface **TIDAK diubah**; tool baru ditambahkan sesuai kontrak yang ada.

### 2.3 ViewModel — `feature/studios/DuplicateFinderViewModel.kt` (252 baris)

- StateFlow `UiState`; `scanNow()` / `deleteSelectedNow()` / `clearTempCacheNow()` adalah
  `suspend fun` agar test bisa memanggil langsung lewat `runBlocking`, plus wrapper
  `startScan()` / `deleteSelected()` / `clearTempCache()` di `viewModelScope` untuk UI.
- **Seleksi default** = semua kecuali tertua, minus berkas yang dilindungi.
- **Path dilindungi dibaca dua kali:** saat scan DAN dibaca ulang tepat sebelum hapus
  (job aktif/antrean upload yang muncul di tengah scan tetap terlindungi).
- **Guard salinan terakhir:** berkas tertua dikeluarkan dari seleksi hapus bila semua
  berkas satu grup terpilih — satu grup tidak pernah kehabisan salinan.
- Hasil diperbarui in-memory setelah hapus, tanpa rescan ulang.

### 2.4 Layar — `feature/studios/DuplicateFinderScreen.kt` (441 baris)

`UtilityScreenScaffold` + `LazyColumn`: kartu ringkasan (per-grup + temp cache + tombol
bersihkan cache), kartu grup dengan checkbox — checkbox berkas tertua **dinonaktifkan**,
berkas dilindungi **dinonaktifkan + badge "Dilindungi"**; tombol hapus → `AlertDialog`
konfirmasi (tidak ada hapus otomatis). Test tag: `dup_scan_button`, `dup_group_<i>`,
`dup_file_checkbox_<g>_<f>`, `dup_delete_button`, `dup_confirm_dialog`, dst.

### 2.5 Registrasi + navigasi

- `ToolModels.kt`: `DUPLICATE_FINDER` di `DedicatedScreenRoute`.
- `ToolRegistry.kt`: `gapWave2Tools()` baru.
- `MainActivity.kt`: `DuplicateFinderRoute`, cabang `navigateToStudio`, composable +
  import (import diletakkan sebelum `EqualizerScreen` — urutan leksikografis).

### 2.6 Strings + dokumen

- `values/strings.xml` + `values-en/strings.xml`: **+27 kunci `dup_*` tiap locale**.
- `02-KATALOG-FITUR.md`: baris CORE-28; Core 27→28; total **198**, 187 unik; catatan
  widget diubah kata-katanya menjadi "registry tidak berubah oleh G2-C" agar tidak
  menyisakan angka 197 yang basi.
- `SKILL.md` (§1 + frontmatter): 198 tools, Core 28.
- `docs/DESIGN-SYSTEM.md`: 6 tempat 197→198, termasuk "Semua 198 Alat".
- `docs/DECISIONS.md`: item **56**.
- `ComponentPreviews.kt:117`: "198 tools • On-device".
- **Count lock 197→198 di 9 berkas test** (ToolRegistryTest — termasuk rename fungsi +
  `(1..27)`→`(1..28)` + CORE 27→28; VideoForgeBatch2AndEditorTest 140/141;
  NusantaraPhase2Test 271; AudioForgeBatch1Test 90; AudioForgeBatch2Test 90;
  MediaEngineTest 416; VideoForgeBatch1Test 193; HomeCatalogDiscoveryTest 64/68/301/305 —
  asersi teks "197" dihitung dari `ToolRegistry.allTools.size` lewat `catalog_all_count`
  di `CatalogScreen.kt:196`, jadi mengikuti registry; VideoToolbarAndTimelineTest
  komentar).

## 3. Test baru — 25 test

| Berkas | Jumlah | Jenis |
|---|---|---|
| `DuplicateFinderEngineTest.kt` | 15 | JUnit murni |
| `DuplicateFinderViewModelTest.kt` | 7 | Robolectric + `runBlocking` |
| `GapWave2ScreensTest.kt` | 3 | Harness UI Robolectric (disalin dari `GapWave1ScreensTest`) + asersi registry |
| **Total** | **25** | |

Tidak ada test lama yang diubah/dihapus/di-`@Ignore`.

## 4. Angka

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 197 | **198** (CORE-28 Pencari Duplikat; 187 implementasi unik) |
| @Test | 819 | **844** (+25: 15 + 7 + 3) |
| Strings ID / EN | 1451 / 1451 | **1478 / 1478** (paritas exact, dihitung dari atribut `name="..."` unik) |
| Dependensi baru | — | **0** (SHA-256 + `java.io`/`java.nio` bawaan JDK saja) |

## 5. Validasi

- **ktlint 0** pada 20 berkas yang diubah (setelah memperbaiki 16 pelanggaran: signature
  satu baris ≤120 karakter, braces pada if/else multilinea, urutan import, indent).
  Pola benar: `--relative <daftar berkas eksplisit>`, `$?` dibaca langsung tanpa pipe.
- **check-secrets OK.**
- **Bukti kotlinc RUNTIME atas engine asli — LOLOS.** Engine asli
  (`core/files/DuplicateFinderEngine.kt`) + `ProofMain.kt` dikompilasi dengan
  `kotlin-compiler-embeddable-2.2.21` + `kotlinx-coroutines-core-jvm 1.10.2` +
  `kotlin-stdlib 2.2.21`, lalu **dieksekusi**: **18 checks PASS, exit 0**, termasuk:
  - Positif: 3 berkas identik → 1 kelompok isi 3, tertua pertama, reclaimable = 2× ukuran,
    summary totalFiles=4 / CORE=3 berkas / freeBytes, `defaultDeletePaths` = 2 berkas
    termuda, hapus 1 berkas membebaskan tepat ukurannya.
  - **NEG1:** ukuran sama isi beda → TIDAK dikelompokkan (bukti dua fase ukuran→hash
    benar-benar membedakan isi, bukan hanya ukuran).
  - **NEG2:** berkas dilindungi + berkas di luar root TIDAK terhapus (dilindungi masih
    ada, outsider masih ada, `failedPaths` berisi outsider).
  - **NEG3:** `toolIdOf("foto.jpg") == null`; `toolIdOf` parsing tag bergaris bawah
    (`MY_TAG`).
  - Bukti tersimpan persisten di `~/workspace/harimu-local-logs/kotlinc-proof-g2e/`
    (`ProofMain.kt`, `compile.log` exit 0, `run.log` 18 PASS).
  - Perjalanan bukti (dicatat jujur): percobaan 1 gagal karena launcher kotlinc butuh
    stdlib+reflect+script-runtime+annotations di `java -cp` (`NoClassDefFoundError:
    KMappedMarker`); percobaan 2 gagal karena compiler mencari `kotlin-stdlib.jar`
    tanpa versi di kotlin-home — diatasi dengan `-no-stdlib -no-reflect` + stdlib
    eksplisit di `-cp`; percobaan 3 mati SIGTERM saat restart runtime dan `/tmp`
    terhapus — `ProofMain.kt` dipindah ke lokasi persisten, kompilasi lolos 27 detik
    di VM yang baru restart.

## 6. Risiko jujur / yang TIDAK dilakukan

1. **Eksekusi test Robolectric/Compose TIDAK pernah jalan lokal** — CI adalah verdict.
   Yang terbukti lokal: ktlint, check-secrets, dan eksekusi runtime engine murni (§5).
2. **Cakupan scan:** hanya output internal + rekaman (bukan MediaStore / SAF / berkas yang
   sudah diekspor). Memperluas cakupan butuh izin SAF — di luar S-5.
3. **Tanpa cache hash antar scan** — setiap scan meng-hash ulang berkas yang ukurannya
   bertabrakan. Cache hash adalah optimasi lanjutan, bukan bagian S-5.
4. **ToolRegistry/ToolContract:** interface `Tool` TIDAK diubah; hanya satu tool baru
   ditambahkan lewat jalur registrasi yang sudah ada.
5. **Tidak ada implementasi palsu:** hash benar-benar dihitung dari isi berkas (SHA-256
   streaming), ukuran benar-benar dibaca dari disk, ruang bebas benar-benar dari
   `File.usableSpace` — tidak ada angka hardcode di UI.

## 7. Berkas baru / diubah

**Baru (7 berkas, 1.653 baris):**

- `app/src/main/java/com/harimu/app/core/files/DuplicateFinderEngine.kt` (262)
- `app/src/main/java/com/harimu/app/feature/tools/GapWave2Tools.kt` (35)
- `app/src/main/java/com/harimu/app/feature/studios/DuplicateFinderViewModel.kt` (252)
- `app/src/main/java/com/harimu/app/feature/studios/DuplicateFinderScreen.kt` (441)
- `app/src/test/java/com/harimu/app/DuplicateFinderEngineTest.kt` (261)
- `app/src/test/java/com/harimu/app/DuplicateFinderViewModelTest.kt` (164)
- `app/src/test/java/com/harimu/app/GapWave2ScreensTest.kt` (238)

**Diubah:** `ToolModels.kt`, `ToolRegistry.kt`, `MainActivity.kt`,
`values/strings.xml`, `values-en/strings.xml`, `02-KATALOG-FITUR.md`, `SKILL.md`,
`docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`, `ComponentPreviews.kt`, + 9 berkas test
count-lock (§2.6). Laporan ini: `docs/feature-gaps/G2-E-IMPLEMENTATION.md`.

## 8. Fix #1 — fungsi lokal `groupTitle` tanpa `@Composable`

**CI MERAH pada head `e4e0eefa` (unit-tests run 47508347928, android-ci run
47508347977): TOTAL=0 FAILURES=0 — 0 test jalan; kompilasi main GAGAL; gateway
hijau, check-secrets OK. 2 error, deterministik, identik di ketiga job
(unit-tests, android-ci build, instrumented), bukan flake, bukan regresi —
keduanya di `DuplicateFinderScreen.kt`, tidak ada error di berkas lain:**

- `:93:9` — "Functions which invoke @Composable functions must be marked
  with the @Composable annotation"
- `:94:17` — "@Composable invocations can only happen from the context of a
  @Composable function"

**Akar masalah (dari kode; nomor baris = berkas sebelum fix, sama dengan log
CI — setelah fix semuanya bergeser +5 baris):** `groupTitle` dideklarasikan sebagai fungsi
lokal biasa di dalam `DuplicateFinderScreen` (:93) tetapi memanggil
`stringResource(R.string.dup_group_other)` (:94) — sebuah fungsi @Composable.
Fungsi lokal di dalam @Composable TIDAK otomatis composable; compiler
menuntut anotasi `@Composable` sendiri pada fungsi yang memanggil @Composable.
Satu-satunya fungsi lokal yang memanggil @Composable di berkas ini
(`isProtected` :100 murni logika, tanpa pemanggilan composable; semua
`stringResource` lain sudah langsung di badan @Composable atau lambda
@Composable; `SummaryRow`/`DuplicateGroupCard` sudah beranotasi @Composable
sebagai fungsi top-level).

**Perbaikan (1 berkas, +5/−0, tanpa perubahan logika):**
`DuplicateFinderScreen.kt` — tambah anotasi `@Composable` (+ komentar bukti
4 baris) di atas `fun groupTitle(...)`. `groupTitle` tetap fungsi lokal,
dipanggil sekali di :208 dari konteks composable. Tidak ada kode produksi lain
yang disentuh; tidak ada test yang dilemahkan/dihapus/di-`@Ignore`.

**Bukti kotlinc — WAJIB mencakup berkas UI yang gagal (pelajaran G2-C).**
Bukti tersimpan persisten di `~/workspace/harimu-local-logs/kotlinc-proof-g2e-fix1/`
(`compile.sh`, `compile-old.log`, `compile-new.log`, `old/` = berkas persis
sebelum fix, `new/` = berkas sesudah fix, `real/` = `DuplicateFinderEngine.kt` +
`DuplicateFinderViewModel.kt` asli, `stubs/` = 10 stub bertanda STUB untuk
simbol proyek lain):

- Compiler `kotlin-compiler-embeddable-2.2.10` + plugin Compose
  `kotlin-compose-compiler-plugin-embeddable-2.2.10` (pasangan cocok, sesuai
  Kotlin 2.2.10 proyek) + Compose 1.8.1 / Material3 1.3.2 / lifecycle 2.8.7
  asli dari Gradle cache + `android.jar` 36. Launcher butuh
  `kotlinx-coroutines-core-jvm` di `java -cp` (tanpa itu compiler mati
  `NoClassDefFoundError: kotlinx/coroutines/CoroutineScope`).
- **Kontrol negatif (varian `old`): exit 1, TEPAT 2 error CI** — `:93:9` dan
  `:94:17`, pesan identik dengan log CI (beda hanya kapital huruf pertama
  "functions" vs "Functions" di rendering Gradle vs kotlinc CLI — framing,
  bukan isi). Tidak ada error lain: seluruh closure (stub + engine +
  ViewModel + layar) ter-resolve.
- **Varian `new`: exit 0, 0 error, 0 warning**, kelas ter-emit
  (`DuplicateFinderScreenKt.class`, `ComposableSingletons$...`); `javap`
  memastikan `DuplicateFinderScreen$groupTitle(boolean, String, Composer,
  int)` — fungsi lokal terkompilasi sebagai @Composable yang benar.
- **ktlint 0** pada berkas yang diubah; **check-secrets OK.**
- Angka tetap: registry 198, @Test 844, strings 1478/1478 (fix ini tidak
  menambah/menghapus tool, test, atau string).

**Sisa risiko (jujur):** eksekusi test Robolectric/Compose tetap tidak pernah
jalan lokal — CI adalah verdict, target TOTAL=844.

# Laporan Fase 10 — Finalisasi

> **Rencana:** `00-IMPLEMENTATION-PLAN.md` §3.10 + §4 (DoD global) · **Basis:** remote HEAD `694cc5a` (Fase 9 IMAGE) · **Tanggal:** 2026-12-04 · **Status kode:** selesai di disk, belum ter-push (koordinator yang push) · **Status verifikasi:** ktlint 0 + check-secrets OK; **kompilasi lokal GAGAL infrastruktur** (handshake daemon Gradle — lihat §7, bukan kode); verdict penuh lewat CI setelah push.

## 1. Ringkasan hasil

Fase 10 menutup redesign 8 arah dengan tiga sapuan akhir — aksesibilitas, performa, paritas string — tanpa mengubah satu pun perilaku tool, tanpa dependensi baru, tanpa perubahan ToolRegistry/ToolContract.

| Butir rencana §3.10 | Hasil |
|---|---|
| (a) Sapuan aksesibilitas | 4 perbaikan + 3 test baru (`FinalisasiAccessibilityTest`); 2 celah 48 dp ditutup; `PreviewDashboard` menutup celah DoD §4.1 |
| (b) Audit performa | `contentType` lengkap di semua `items` berulang layar redesign (13 situs); tidak ada temuan lain yang mengubah kode |
| (c) Paritas string ID/EN | **1362/1362 nama unik, diff 0** (1360 → 1362, +2 string M/S) |
| (d) DESIGN-SYSTEM.md + DECISIONS.md | §8.11 + §11 ditambahkan; DECISIONS butir 47 |
| (e) CI hijau + APK + R8 | **Menunggu push koordinator** — kompilasi lokal tidak dapat berjalan di VM sesi ini (infra, §7); R8 Path B tidak dipicu |

**Angka akhir:** @Test unit **695** (692 + 3 baru), instrumented **22**, @Ignore **0**. Ekspektasi setelah push: **TOTAL=695 FAILURES=0**.

## 2. File yang diubah / dibuat (17 file: 1 baru + 16 diubah)

| File | Perubahan |
|---|---|
| `app/src/test/java/com/harimu/app/FinalisasiAccessibilityTest.kt` | **BARU** — 3 test aksesibilitas (lihat §6) |
| `feature/home/HomeScreen.kt` | `contentType` ×3 (`"tool"` pencarian, `"group_row"`, `"tool"` alat baru) |
| `core/design/video/TimelineTrack.kt` | `contentType` ×1 (`"clip"`, `itemsIndexed`) |
| `feature/studios/AudioStudioScreen.kt` | `contentType` ×2 (`"track"`, `"project"`) + semantics chip M/S (§3) |
| `core/design/pdf/VaultDrawerComponents.kt` | `contentType` ×1 (`"tool"`) |
| `feature/nusantara/NusantaraHubScreen.kt` | `contentType` ×4 (`"tool"` ×3, `"tool_row"`, `"city"`) |
| `core/design/image/OperationStackPanel.kt` | `contentType` ×1 (`op::class.simpleName`) + semantics slider ×3 (§3) |
| `feature/studios/ImageOperationStackScreen.kt` | Semantics slider dialog ekspor (§3) + `AddStepRow` 48 dp (§3) |
| `core/design/nusantara/NusantaraMap.kt` | `minimumInteractiveComponentSize()` chip cuaca (§3) |
| `core/design/ComponentPreviews.kt` | `PreviewDashboard` + `PreviewDashboardLargeFont` (§3) |
| `feature/history/HistoryScreen.kt` | `contentType` ×1 (`"upload"` — situs yang terlewat audit Fase 3, §4) |
| `app/src/main/res/values/strings.xml` | +2 string (`audio_track_mute`, `audio_track_solo`) |
| `app/src/main/res/values-en/strings.xml` | +2 string (pasangan EN) |
| `docs/DESIGN-SYSTEM.md` | §8.11 (Finalisasi) + §11 Fase A diperbarui |
| `docs/DECISIONS.md` | Butir 47 |
| `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` | Catatan penutup + penyimpangan di §3.10 |
| `docs/uiux-redesign/10-FINAL.md` | Laporan ini |

**Tidak disentuh:** `ToolRegistry`/`ToolContract`, `app/build.gradle.kts`, `gradle/libs.versions.toml`, `docs/LICENSES.md`, `.github/workflows/*`, dan semua file Fase 9 (sudah ter-push sebagai `694cc5a`).

## 3. Sapuan aksesibilitas

Audit dilakukan dengan membaca tiap layar redesign + memeriksa pohon semantics yang diharapkan TalkBack. Temuan yang sudah benar dari fasenya masing-masing (diverifikasi ulang, tanpa perubahan): semua `Icon` di file baru punya `contentDescription` (null untuk dekoratif); VU meter + RotaryKnob punya semantics lengkap (progress + `setProgress` + keyboard); pin peta 48 dp + deskripsi; folder tab vault + kartu KPI + chip cuaca sudah/di bawah 48 dp — kecuali dua celah di bawah.

### 3.1 Perbaikan

1. **Slider editor parameter menjadi satu kontrol.** Label + `Slider` di `OperationStackPanel` (Skala/Kualitas/Opasitas) dan slider dialog ekspor tumpukan (`ImageOperationStackScreen`) dibungkus `semantics(mergeDescendants = true)`. Sebelumnya TalkBack mengumumkan label sebagai teks terpisah lalu slider tanpa nama; kini satu node mengumumkan label beserta nilai ("Skala 50%, slider, 50 persen"). Tanpa string baru — label `Text` yang sudah ada dipakai sebagai nama.
2. **Chip M/S mixer mengumumkan aksi.** Chip "M"/"S" di `TrackMixerCard` dibungkus `Box` semantics dengan `contentDescription` dari 2 string baru + `toggleableState` mengikuti `mute`/`solo`:
   - `audio_track_mute` — "Bisukan trek" / "Mute track"
   - `audio_track_solo` — "Solo trek" / "Solo track"
3. **Chip cuaca peta 48 dp.** Chip cuaca per kota di `NusantaraMap.kt` sebelumnya ~24 dp (tinggi intrinsik konten); kini `.minimumInteractiveComponentSize()` — bounds semantics ≥ 48 dp. Pin peta sudah 48 dp dari Fase 8.
4. **Baris tambah-langkah 48 dp.** `AddStepRow` di `ModalBottomSheet` tambah langkah memakai `TextButton` M3 yang tinggi defaultnya 40 dp; kini `.heightIn(min = 48.dp)` sesuai DESIGN-SYSTEM.md §10.1. Ikon di baris ini dekoratif (`contentDescription = null`); nama kontrol berasal dari label teks (`op_crop`, `op_resize`, dst. — semua dari `strings.xml`).
5. **`PreviewDashboard` (celah DoD §4.1).** `ComponentPreviews.kt` tidak punya `@Preview` dashboard padahal komponen dashboard Fase 2 adalah komponen baru. Kini ada `PreviewDashboard` (Light) + `PreviewDashboardLargeFont` (`fontScale = 1.4f`): grid KPI + chip job + `QuickAccessGrid` + `RecentActivityList` dengan data contoh, tanpa I/O.

### 3.2 Keputusan yang dicatat (bukan diperbaiki)

- **Label posisi watermark & preset filter** adalah nilai data `ImageEngine` yang ditampilkan apa adanya (pola yang sama dengan label blend matriks) — keputusan, bukan cacat.
- **`fontScale = 1.4f`, bukan harfiah 1.5f.** Rencana §0.1 no. 7 menulis "lolos `fontScale = 1.5f`", tetapi konvensi repo yang dipakai semua `@Preview` dan test B14 yang sudah ada adalah 1.4f. Preview baru mengikuti konvensi repo; mengubah konvensi di fase finalisasi akan menyentuh 8 preview lain tanpa manfaat. Dicatat sebagai penyimpangan di rencana §3.10.
- **Semantics `heading()` tidak ditambahkan.** Tidak ada satu pun judul layar redesign yang memakai `heading()` (hanya 3 di `DesignChrome.kt` pra-ada). Menambahkannya ke semua judul 8 arah adalah perubahan semantics lintas layar yang butuh verifikasi TalkBack khusus — dicatat sebagai item terbuka (§10), bukan dikerjakan setengah-setengah di fase ini.
- **Satu `TODO` pra-ada tetap ada** — KDoc `HarimuHttpClientFactory.kt:51` (Big Task Fase 6, bukan redesign). Tidak ada `TODO` baru dari fase ini.

## 4. Audit performa

| Pemeriksaan (§3.10 b + §0.1 no. 6) | Hasil |
|---|---|
| `key` + `contentType` di semua `Lazy*` baru/diubah | **Lengkap setelah Fase 10: 13 situs** (lihat §2). Audit baris-per-baris atas seluruh `items`/`itemsIndexed`/`item` di file redesign menemukan **1 situs yang terlewat audit Fase 3**: `HistoryScreen.kt` daftar unggahan cloud — `items(filteredUploads, key = { "upload_${it.id}" })` punya `key` tetapi tanpa `contentType`. Sudah diperbaiki (`contentType = { "upload" }`). `item` tunggal (header/seksi sekali pakai) sengaja tanpa `contentType` mengikuti konvensi Fase 2–9 — `contentType` hanya bermakna untuk item berulang. `FavoritesScreen`/`CatalogScreen` sudah punya `contentType` sejak tindak lanjut butir 3 (§12.3) — kalimat lama di baris ini ("tetap tanpa `contentType`") dikoreksi 2026-12-08. |
| Playhead timeline | Dibaca di fase Layout (lambda offset) — sudah benar, tanpa perubahan |
| Progres job | Dibaca per-baris, diisolasi per `JobRowItem` — sudah benar, tanpa perubahan |
| Pratinjau image | Debounce 300 ms + `Dispatchers.Default` — sudah benar, tanpa perubahan |
| Daur hidup bitmap (rekomendasi Fase 9 §10) | **Terverifikasi dari kode** `ImageOperationStackViewModel`: sumber lama di-recycle saat diganti (`:108`), pratinjau pensiun di-recycle (`:197`), bitmap antara/encode di-recycle (`:181`, `:275`, `:301`), `onCleared` me-recycle semua (`:311-315`). Tidak ada kebocoran yang ditemukan; tanpa perubahan kode |
| `rememberInfiniteTransition` | **0 pemakaian nyata** — hanya komentar penjelas di `NusantaraMap.kt:262` (denyut pin memakai loop `LaunchedEffect` + `animateFloatAsState`, sesuai rencana) |
| `collectAsState()` | **Tetap 1 pengecualian sadar** — `MainActivity.kt:288` (fix Fase 2 #4). Dicatat sebagai penyimpangan dari §0.1 no. 6 di rencana §3.10. Tidak ada kemunculan baru |
| Baseline Profile / macrobenchmark / JankStats | **Tidak ada di repo** — jangan diklaim ada (skill `android-performance-observability` dibaca; tidak ada yang dipasang) |

## 5. Strings — paritas akhir

| Metrik | Nilai |
|---|---|
| Nama unik ID (`values/strings.xml`) | **1362** |
| Nama unik EN (`values-en/strings.xml`) | **1362** |
| Paritas diff (`comm -3` atas nama unik) | **0** |
| String baru Fase 10 | 2 (`audio_track_mute`, `audio_track_solo`) + pasangan EN |
| String yatim dihapus | 0 (tidak ada yang ditemukan yatim) |

Catatan akuntansi (agar tidak terulang seperti selisih 1 butir di Fase 9 §4): hitungan `<string name=` per baris adalah 1361 di kedua file, sedangkan nama unik 1362 — selisihnya adalah `radio_votes` yang didefinisikan sebagai `<plurals>`, bukan `<string>`. Metode hitung yang benar adalah **nama unik** (dipakai sejak Fase 9) dan kedua file identik di kedua metode. Tidak ada duplikat nama di kedua file.

## 6. Test

**Baru — `FinalisasiAccessibilityTest` (3 test, Robolectric + `ActivityController` + `getAllSemanticsNodes(mergingEnabled = true)`, pola harness B14):**

| Test | Yang dijepit |
|---|---|
| `operationStackSlidersAnnounceLabelAndValueAsOneNode` | Label + progres slider tumpukan adalah satu node semantics, nilai 50/85/60 (Resize/Compress/Watermark). Render satu langkah per pengujian — `LazyColumn` hanya me-compose item di viewport, jadi tumpukan 3 langkah tidak deterministik tanpa scroll |
| `mapWeatherChipMeetsMinimumTouchTarget` | Chip cuaca Jakarta (`nusantara_map_weather_Jakarta`) ≥ 48 dp (toleransi −0,5 dp, pola B14) |
| `trackMixerMuteSoloChipsAnnounceTheirActions` | Chip M/S mengumumkan "Bisukan trek"/"Solo trek", punya `OnClick`, `Selected = false` |

**Total: @Test unit 692 → 695, instrumented 22, @Ignore 0.** Test lama yang diperbarui: tidak ada. Tidak ada test yang dilemahkan/dihapus/`@Ignore`.

## 7. Verifikasi lokal

| Pemeriksaan | Hasil |
|---|---|
| ktlint (11 berkas Kotlin yang diubah: 10 main + 1 test) | **0 pelanggaran** — 2 putaran: putaran pertama menemukan pelanggaran format dari tambahan `contentType` (baris > 120 karakter, 29 `function-literal` + 20 `argument-list-wrapping` + 4 `max-line-length`) — diperbaiki `ktlint -F`, cek ulang 0; putaran kedua menemukan 1 `import-ordering` (`heightIn` di `ImageOperationStackScreen.kt`) — diperbaiki `ktlint -F`, cek ulang 0 |
| `bash scripts/check-secrets.sh` | **OK** (tidak ada pola secret / bypass / host terlarang / cleartext) |
| `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` | **TIDAK DAPAT BERJALAN — gagal infrastruktur (bukan kode), 6 percobaan** (detail di bawah) |
| Eksekusi test lokal | Tidak dicoba (pola Fase 2/3/9: Gradle Test Executor timeout di RAM VM; CI adalah verdict) |
| `assembleDebug` / ukuran APK | Tidak dapat diukur lokal (tidak ada APK debug di `app/build/outputs/apk/debug/`); ukuran APK dicatat dari CI |

### 7.1 Diagnosis kegagalan kompilasi lokal (infrastruktur, bukan kode)

Enam percobaan gagal pada titik yang sama — handshake daemon Gradle — termasuk perintah paling ringan (`gradle help`):

1. `:app:compileDebugKotlin` — 30 dtk → `FAILURE: A new daemon was started but could not be connected to` (daemon pid 12788).
2. Ulang — 28 dtk → gagal sama (daemon pid 13619).
3. Setelah membersihkan `registry.bin` (4 entri daemon basi dari sebelum restart VM — PID tidak berjalan) — 38 dtk → gagal sama (daemon pid 14463).
4. `gradle help --info` — menggantung 120 dtk (dimatikan `timeout`) tepat setelah `An attempt to start the daemon took 3.855 secs.`
5. `gradle help` — gagal sama (daemon pid 16318); `gradle --no-daemon help` — `The first result from the daemon was empty` (single-use daemon tetap di-fork untuk menghormati JVM settings).
6. `gradle help` — gagal sama (daemon pid 17863).

Bukti-bukti yang dikumpulkan (bukan spekulasi):

- **Daemon sehat.** Log daemon (`daemon-*.out.log`) menunjukkan daemon start + listen + menulis greeting + health check tiap 10 dtk lolos; daemon pid 15047 tetap hidup 6+ menit. Satu-satunya baris `ERROR` di log daemon adalah probe soket Java saya sendiri (preamble timeout 10 dtk — tidak berbahaya).
- **Jaringan loopback sehat.** Koneksi TCP dari bash (`/dev/tcp`) dan dari JVM uji ke port daemon (45247) berhasil; `localhost` resolve ke `127.0.0.1` + `::1`.
- **`jstack` membuktikan titik macet.** Klien (pid 18178) macet di `DaemonClient.executeBuild → DaemonClientConnection.receive → SocketConnection.receive → EPoll.wait` — sudah terhubung dan menunggu respons daemon. Daemon (pid 18237) pada saat yang sama **tidak punya thread worker build sama sekali**; thread accept-nya idle di `ServerSocketChannelImpl.accept` pada port 43211 dan `main` menunggu di `DaemonStateCoordinator.awaitStop` — daemon tidak pernah menerima koneksi itu.
- **Konteks VM.** VM baru saja restart (~00:07 WIB, uptime 32 menit saat percobaan pertama); kompilasi Fase 6/7/9 berhasil sebelum restart. Memori 7.934 MB total, ~935 MB tersedia, load 2,67 — banyak worker Python skills-learning berjalan (batch02/batch04). Proxy MITM sempat mati saat sesi dimulai dan sudah dihidupkan ulang (supervisor loop, `127.0.0.1:18080` LISTEN) — bukan penyebab (kegagalan terjadi sebelum resolusi dependensi apa pun).

**Kesimpulan:** eksekusi Gradle lokal rusak di level lingkungan pada sesi VM ini; tidak ada indikasi masalah pada kode Fase 10 (ktlint mem-parse semua berkas tanpa error sintaks, dan semua simbol yang dipakai test baru diverifikasi keberadaannya dari disk: `ImageOperationStackUiState`, `OperationStackPanel`, `ImageOperationStack`, `TrackMixerCard`, `NusantaraMapView`, `PRESET_CITIES`, `parseMapAsset`, `WeatherForecast`/`WeatherSlot`/`WeatherLocation`, `AudioTrackSpec`). **CI setelah push adalah verdict penuh** — CI berjalan di runner GitHub, tidak terpengaruh daemon VM ini.

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Eksekusi 3 test baru (`FinalisasiAccessibilityTest`) — 0 yang berjalan lokal.
- Total suite yang diharapkan: **TOTAL=695 FAILURES=0** (unit) + 22 instrumented.
- `assembleDebug`, `assembleRelease`, `lintDebug`, ktlint CI, check-secrets CI — hanya lewat CI.
- Ukuran APK (debug + release) — dicatat dari artefak CI; R8 Path B tidak dipicu (lihat §7 + DECISIONS butir 47).

## 9. Catatan untuk koordinator (push)

- **Remote HEAD saat laporan ini ditulis: `694cc5a`** (Fase 9). Push Fase 10 memakai parent `694cc5a`.
- **HANYA 17 berkas Fase 10** (lihat §2: 1 baru + 10 Kotlin diubah + 2 strings + 4 dokumen) — verifikasi ulang dengan `compare_remote_13.py` sebelum push. Perhatian: `git status` lokal menampilkan 229 berkas termodifikasi karena HEAD lokal basi (`6092ac6`) — JANGAN push delta mentah; hanya 17 berkas di §2. `docs/LICENSES.md` tampak termodifikasi di `git status` tetapi BUKAN dari Fase 10 (sudah dicatat di Fase 9 §9) — jangan ikut push kecuali koordinator memverifikasi asalnya.
- **JANGAN push `.github/workflows/*`** (403, seperti biasa).
- Setelah push: monitor CI, harapkan **TOTAL=695 FAILURES=0**; bila MERAH, diagnosis dari log — pertama periksa apakah kegagalan ada di 3 test baru atau flaky lama (pola Fase 2/5: fixture-vs-guard produksi dulu, bukan melemahkan assertion). Bila CI merah pada `:app:compileDebugKotlin`, ingat kompilasi lokal tidak pernah berjalan di sesi ini — baca error kompilasi dari log CI, bukan dari percobaan lokal.
- Tidak ada dependensi baru, tidak ada secret, tidak ada perubahan ToolRegistry/ToolContract, tidak ada perubahan perilaku tool.
- **Setelah Fase 10 hijau, redesign 8 arah selesai.** Tidak ada Fase 11 yang direncanakan; item terbuka di §10 adalah tindak lanjut terpisah (butuh keputusan pemilik bila menyangkut fitur baru).

## 10. Item terbuka

### Ditutup oleh Fase 10 (dengan bukti)

| Item (sumber) | Bukti penutup |
|---|---|
| Slider editor parameter belum diaudit TalkBack (Fase 9 §10) | §3.1 butir 1 + test slider (nilai 50/85/60 satu node) |
| `ModalBottomSheet` tambah langkah belum diaudit (Fase 9 §10) | §3.1 butir 4 — `AddStepRow` 40 dp → 48 dp; ikon dekoratif + label dari strings |
| Daur hidup bitmap saat sumber diganti berulang (Fase 9 §10) | §4 — recycle terverifikasi dari kode (`:108`, `:181`, `:197`, `:275`, `:301`, `:311-315`) |
| Hitung ulang paritas strings + @Test total (Fase 9 §10) | §5 (1362/1362 diff 0) + §6 (695) |
| `key` + `contentType` di `HomeScreen`/`HistoryScreen` (DESIGN-SYSTEM §11 Fase A) | §4 — lengkap, termasuk 1 situs unggahan yang terlewat Fase 3 |
| `@Preview` untuk setiap komponen baru — dashboard belum punya (DoD §4.1) | §3.1 butir 5 — `PreviewDashboard` + `PreviewDashboardLargeFont` |

### Tetap terbuka (dengan alasan)

| Item | Alasan / tindak lanjut |
|---|---|
| CI hijau penuh + ukuran APK | Menunggu push koordinator (§8); kompilasi lokal tidak dapat berjalan (§7.1) |
| Semantics `heading()` di judul layar redesign | Butuh pass khusus + verifikasi TalkBack; bukan pelanggaran DoD §4.1 |
| Ekspos `maxEdge` di editor Ubah Ukuran; Filter brightness/contrast/saturation | Hanya bila pemilik meminta (Fase 9 §10) — model sudah mendukung, UI belum |
| `contentType` di `FavoritesScreen`/`CatalogScreen` | Di luar lingkup redesign (layar pra-ada, bukan 8 arah); DESIGN-SYSTEM §11 tetap mencatatnya |
| Baseline Profile / macrobenchmark / JankStats | Tidak ada di repo; butuh pekerjaan terpisah bila pemilik meminta pengukuran performa formal |
| `collectAsState()` di `MainActivity.kt:288` | Pengecualian sadar pra-ada (fix Fase 2 #4); dicatat di rencana §3.10 |
| `TODO` KDoc `HarimuHttpClientFactory.kt:51` | Pra-ada, milik Big Task Fase 6 — bukan redesign |

## 11. Perbaikan pasca-push (fix CI)

### 11.1 Fix #1 — kompilasi gagal (commit `75c83e8`, oleh koordinator)

CI pada `933a745` MERAH dengan TOTAL=0 — 2 error kompilasi di `AudioStudioScreen.kt:1143/:1159` (`@Composable invocations can only happen from the context of a @Composable function`): perbaikan Fase 10 memanggil `stringResource` di dalam lambda `Modifier.semantics`. Perbaikan: kedua panggilan di-hoist menjadi `val muteDescription` / `val soloDescription` di awal `Column` `TrackMixerCard` (pola yang sama dengan `panCenterLabel` yang sudah ada di fungsi itu). ktlint 0; kompilasi lokal tidak dapat diverifikasi (Gradle OOM-killed setelah 8 mnt 51 dtk — infrastruktur). Push: 1 berkas (`AudioStudioScreen.kt`).

### 11.2 Fix #2 — 3 test aksesibilitas baru gagal (oleh Fix Agent, belum di-push)

CI pada `75c83e8` membuktikan fix #1 (0 error kompilasi di kedua log; `BUILD SUCCESSFUL` 2 mnt 33 dtk di android-ci; ktlint + check-secrets OK). Yang tersisa: **3 kegagalan metode-test, semuanya di `FinalisasiAccessibilityTest`, semuanya test baru Fase 10** (job android-ci run 47244737120, log `uiux-f10fix1-androidci-log.txt` baris 437–444; 692 test lama lolos di job itu). Job unit-tests terpisah (TOTAL=320 FAILURES=68, run 47244737066) adalah infrastruktur — 68× `classMethod` "Failed to fetch maven artifact org.robolectric:android-all-instrumented" (pola yang sama dengan Big Task Fase 17 ronde 4) — bukan bagian fix ini.

| # | Test | Diagnosis (dengan bukti) | Perbaikan |
|---|---|---|---|
| 1 | `trackMixerMuteSoloChipsAnnounceTheirActions` (`:198`) | **Premis test salah — locale, bukan semantics.** Chip memakai `Box` `semantics(mergeDescendants = true)` + `contentDescription` dari string yang benar; FilterChip M3 1.3.2 tidak menghalangi penggabungan (bytecode `ChipKt`: `mergeDescendants=false`, `SelectableChip` hanya set `role = Checkbox`). Penyebab sebenarnya: Robolectric default en-US sehingga `stringResource` mengambil values-en ("Mute track"), padahal test meng-assert "Bisukan trek". `createConfigurationContext` di harness TIDAK mengubah resolusi string di setup ini. Preseden repo: `ConsentDestinationUiTest.kt:42–46` — "Locale ID dipaksa ... @Config qualifiers bahasa ... locale default en-rUS bila tak disebut" + `@Config(qualifiers = "in-rID-w360dp-h640dp")`, 4 test hijau di CI. | Test saja: `@Config(qualifiers = "w360dp-h640dp")` → `"in-rID-w360dp-h640dp"` pada test ini (+ komentar preseden). Assertion tidak berubah. |
| 2 | `mapWeatherChipMeetsMinimumTouchTarget` (`:169`) | **Produksi — `minimumInteractiveComponentSize()` tidak terbukti menghasilkan 48 dp terukur pada chip ini.** Chip `Surface` (teks 11 sp, padding h6/v3 → tinggi alami ~24 dp) memakai `.minimumInteractiveComponentSize()` (M3 1.3.2: `MinimumInteractiveModifierNode` mengukur child lalu me-layout di `max(placeable, 48 dp)`; default `LocalMinimumInteractiveComponentSize` = 48 dp, enforcement = true — keduanya terverifikasi dari bytecode + HariMuTheme tidak meng-override). Mekanisme persis mengapa terukur < 47,5 dp TIDAK terbukti dari kode/log (kandidat: interaksi modifier dengan rantai Surface/offset, atau pengukuran `boundsInRoot` — B14 memakai pola ukur yang sama dan hijau, jadi matematika ukurnya benar). | Produksi: `.minimumInteractiveComponentSize()` → `.sizeIn(minWidth = 48.dp, minHeight = 48.dp)` di chip cuaca (`NusantaraMap.kt:437`) — mematok minimum 48 dp secara konstruksi, tidak bergantung pada perilaku modifier M3. Import `sizeIn` ditambah; import `minimumInteractiveComponentSize` dihapus (tidak lagi dipakai di berkas itu). Assertion test tidak berubah. **Caveat jujur:** bila node terukur bukan Surface atau penyebabnya di sisi pengukuran, fix ini tidak akan menolong — CI adalah verdict. |
| 3 | `operationStackSlidersAnnounceLabelAndValueAsOneNode` (`:222`) | **Dua premis test salah.** (a) Locale — sama seperti #1: label "Skala 50%"/"Kualitas 85"/"Opasitas 60%" adalah string Indonesia; tanpa qualifier locale, yang ter-render "Scale 50%" dst. sehingga predikat tunggu tidak pernah cocok. (b) `ProgressBarRangeInfo` — M3 1.3.2 `Slider` TIDAK PERNAH menerbitkannya: `javap` atas seluruh keluarga `SliderKt` = 0 referensi; `sliderSemantics` hanya set `disabled()` + `setProgress(action)`; properti itu hanya ada di `LinearProgressIndicator`/`CircularProgressIndicator` + `PullToRefresh`. Tidak ada `mergeDescendants` yang bisa menggabungkan properti yang tidak ada. | Test saja: qualifier → `"in-rID-w360dp-h640dp"` (sama seperti #1) + helper `assertSliderLabelNode` kini menegaskan Text + `SemanticsActions.SetProgress` pada node yang sama (aksi yang benar-benar diterbitkan slider) — bukan `ProgressBarRangeInfo`. Nilai tetap dijepit: label memuat angka eksaknya ("Skala 50%" dst.) dan dicocokkan dengan `expectedValue` (delta 0,01). Bukan pelemahan: yang diuji tetap "satu node membawa label + slider", dengan bukti yang benar-benar ada di pohon semantics. |

**Berkas fix #2 (4 berkas):** `app/src/test/java/com/harimu/app/FinalisasiAccessibilityTest.kt` (2 qualifier + helper `assertSliderLabelNode`), `app/src/main/java/com/harimu/app/core/design/nusantara/NusantaraMap.kt` (`sizeIn` chip cuaca), `docs/uiux-redesign/10-FINAL.md` (§11.2 ini), `docs/DECISIONS.md` (butir 47, bullet "Fix pasca-push"). **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada assertion yang dilemahkan/dihapus/@Ignore.** ktlint 0 pada 2 berkas yang diubah + `check-secrets.sh` OK (jalankan Fix Agent). Kompilasi lokal **TIDAK DAPAT BERJALAN — gagal infrastruktur (bukan kode), 2 percobaan**: `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` gagal "Not enough memory to run compilation" (percobaan 1: 10 mnt 45 dtk, log `uiux-f10fix2-compile.txt`; percobaan 2 setelah `gradle --stop`: 15 mnt 42 dtk, log `uiux-f10fix2-compile2.txt`) — Kotlin daemon tidak dapat terhubung ("Using fallback strategy: Compile without Kotlin daemon") sehingga kompilasi in-process kehabisan memori (load VM 12–24, RAM bebas ~700 MB). Pola yang sama dengan kompilasi lokal Fase 10 (§7.1) + fix #1 (OOM-killed). **Target CI setelah push: TOTAL=695 FAILURES=0.**

**File diagnostik sementara:** `FinalisasiDiagTest.kt` (dibuat Fix Agent untuk menyelidiki pohon semantics + locale) **DIHAPUS sebelum push** — tidak pernah dimaksudkan untuk di-commit.

### 11.3 Fix #3 — 2 test aksesibilitas tersisa gagal (oleh Fix Agent #3, belum di-push)

CI pada `f86b417` MERAH dengan **TOTAL=695 FAILURES=2** (unit-tests run 47277475044, log `uiux-f10fix2-ci-log.txt` baris 862–876; android-ci identik). Kemajuan vs fix #2: `mapWeatherChipMeetsMinimumTouchTarget` **LOLOS** (fix produksi `sizeIn` 48 dp terbukti) dan 0 `classMethod` (infra Robolectric hilang). Tersisa 2 kegagalan metode-test, keduanya `FinalisasiAccessibilityTest`, keduanya soal properti yang tidak mendarat di node semantics tergabung. **Akar penyebab keduanya SAMA — dan bukan yang diduga fix #2.**

| # | Test | Diagnosis (dengan bukti bytecode) | Perbaikan |
|---|---|---|---|
| 1 | `trackMixerMuteSoloChipsAnnounceTheirActions` (`:206`) | **Produksi — anak kontrol adalah merge boundary sendiri, parent `mergeDescendants` tidak pernah bisa menarik propertinya.** Node tergabung `Box` membawa `contentDescription` "Bisukan trek" (`:198` lolos) tetapi tanpa `OnClick`. Rantai bukti (AAR persis yang dipakai build, dari cache Gradle): (a) `SemanticsNode.mergeConfig` (compose-ui 1.8.1) MELEWATI anak yang `isMergingSemanticsOfDescendants() == true` (`ifne` → lewati `mergeChild` + rekursi); (b) `AbstractClickableNode.getShouldMergeDescendantSemantics()` (foundation 1.8.1) mengembalikan `true` (`iconst_1`) dan `SemanticsNodeKt.getOuterMergingSemantics` menemukannya — Surface `FilterChip` (varian clickable `Surface$2`, `clickable$default` → `CombinedClickableNode` yang menerbitkan `OnClick`) ADALAH merging node; (c) `getAllSemanticsNodes(mergingEnabled=true)` TIDAK memancarkan fake node (`emitFakeNodes=false` di seluruh jalur traversal) — node yang ditemukan test adalah node tergabung Box yang asli, bukan fake node; (d) `mergeChild` + merge policy aksi (`ActionPropertyKey`) memang menggabungkan aksi — bukan penyebab. Jadi `OnClick` tinggal di node tergabung Surface, tidak pernah naik ke Box. **Temuan kedua:** `Selected` juga tidak pernah diterbitkan `FilterChip` — `SelectableChip$1` hanya set `Role = Checkbox`, `Chip$1` hanya `Role = Button`, tidak ada `setSelected` di keluarga `ChipKt`, dan Surface yang dipakai adalah varian clickable (bukan toggleable `Surface$4`/selectable `Surface$3`); klaim "`toggleableState` mengikuti `mute`/`solo`" di DECISIONS butir 47 **keliru** (tidak pernah ada di kode). | Produksi: kedua pembungkus `Box` dihapus; `contentDescription` + `selected = track.mute/track.solo` ditempel LANGSUNG pada modifier `FilterChip` (node yang sama dengan `OnClick`) — TalkBack kini satu hentian ("Bisukan trek", Checkbox, bisa diklik, tidak terpilih) menggantikan dua hentian sebelumnya (Box tanpa aksi + chip "M"). Test TIDAK berubah (assert yang sama kini benar). |
| 2 | `operationStackSlidersAnnounceLabelAndValueAsOneNode` (`:239`, helper `assertSliderLabelNode` dari `:113`) | **Produksi — akar penyebab yang sama pada Slider.** `Column` merge hanya mendapat `Text` label; `SetProgress`/`ProgressBarRangeInfo` tinggal di node Slider. Rantai bukti: `sliderSemantics` (material3 1.3.2) merangkai `.then(getIncreaseHorizontalSemanticsBounds())`, dan fungsi itu menerapkan `semantics(mergeDescendants = true)` (`iconst_1`) pada node akar Slider — Slider ADALAH merging node, `mergeConfig` parent melewatinya. **Koreksi atas fix #2:** `ProgressBarRangeInfo` MEMANG diterbitkan Slider — bukan oleh `SliderKt`, melainkan oleh foundation `ProgressSemanticsKt.progressSemantics` yang dipanggil `sliderSemantics` (bytecode: `ProgressBarRangeInfo.<init>` + `setProgressBarRangeInfo`); klaim fix #2 "0 referensi → properti tidak ada" keliru karena hanya menggeledah `SliderKt`. | Produksi: merge `Column` dihapus di 3 editor (Resize/Kualitas/Opasitas, `OperationStackPanel.kt`) + 1 dialog ekspor (`ImageOperationStackScreen.kt`, pola identik tanpa test yang menutupinya — dicatat jujur); label di-hoist ke `val` (stringResource tidak boleh di lambda semantics — pelajaran fix #1) lalu ditempel sebagai `contentDescription` PADA `Slider`. Test: helper kini menegaskan **satu node** dengan `contentDescription` == label + `SetProgress` + `ProgressBarRangeInfo.current` == nilai eksak (delta 0,01) — nilai kembali dijepit eksak dari properti, bukan dari angka di dalam label — PLUS keberadaan label `Text` visual tetap dijepit (pengguna yang melihat tetap butuh label di layar). |

**Bukan pelemahan:** tidak ada assertion yang dilemahkan/dihapus/@Ignore. Assert M/S tidak berubah sama sekali; helper slider justru LEBIH ketat (nilai eksak dari `ProgressBarRangeInfo.current` menggantikan parse digit dari label; satu assert keberadaan label visual ditambahkan). Yang dikoreksi adalah premis yang terbukti salah oleh bytecode: (a) "mergeDescendants parent menggabungkan properti anak" — salah bila anak itu sendiri merging node; (b) "Slider tidak menerbitkan ProgressBarRangeInfo" — salah (fix #2); (c) "FilterChip menerbitkan toggleableState/Selected" — salah (butir 47 DECISIONS).

**Keterbatasan yang dicatat jujur:** label slider kini diumumkan TalkBack 2× (sekali sebagai `Text` visual, sekali sebagai `contentDescription` slider). `invisibleToUser()` pada `Text` tidak dipakai — perilaku merge properti itu tidak dapat diverifikasi tanpa menjalankan test, dan duplikasi label adalah pola standar (label terlihat + kontrol berlabel). Bila pemilik menginginkan satu hentian penuh, itu perbaikan lanjutan dengan verifikasi CI.

**Dump pohon semantics:** TIDAK dijalankan lokal. RAM bebas 298 MB (tersedia 1.584 MB) di bawah kebutuhan minimum daemon Kotlin 2 GB — kompilasi lokal fix #1 OOM-killed dan fix #2 gagal 2× "Not enough memory to run compilation" dalam kondisi yang sama; komit file diagnostik ke main dilarang brief. Diagnosis dibuktikan dari bytecode AAR persis yang dipakai build (compose-ui 1.8.1, material3 1.3.2, foundation 1.8.1, ekstrak `classes.jar` + `javap -c -p`): `SemanticsNode.mergeConfig`/`getConfig`/`mergeChild`, `SemanticsNodeKt.getOuterMergingSemantics`, `SemanticsOwnerKt.getAllSemanticsNodesToMap`, `AbstractClickableNode.applySemantics`/`getShouldMergeDescendantSemantics`, `SurfaceKt$Surface$1/$2`, `ChipKt$SelectableChip$1`/`Chip$1`, `SliderKt.sliderSemantics`, `AccessibilityUtilKt.getIncreaseHorizontalSemanticsBounds`, `ProgressSemanticsKt.progressSemantics`.

**Berkas fix #3 (6 berkas):** `app/src/main/java/com/harimu/app/feature/studios/AudioStudioScreen.kt` (Box dihapus, `contentDescription` + `selected` pada chip; import `selected`), `app/src/main/java/com/harimu/app/core/design/image/OperationStackPanel.kt` (3 situs slider; import `contentDescription`), `app/src/main/java/com/harimu/app/feature/studios/ImageOperationStackScreen.kt` (1 situs dialog ekspor; import `contentDescription`), `app/src/test/java/com/harimu/app/FinalisasiAccessibilityTest.kt` (predikat tunggu + helper `assertSliderLabelNode` + KDoc), `docs/uiux-redesign/10-FINAL.md` (§11.3 ini), `docs/DECISIONS.md` (butir baru di bawah 47). **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru.** ktlint 0 pada 4 berkas Kotlin yang diubah + `check-secrets.sh` OK (jalankan Fix Agent #3). Kompilasi lokal **TIDAK DICOBA — gagal infrastruktur yang sudah terbukti, bukan kode**: RAM tersedia 1.584 MB < 2 GB minimum heap daemon Kotlin (pola yang sama dengan fix #1 OOM-killed + fix #2 "Not enough memory" 2×); ktlint (yang mem-parse penuh keempat berkas) adalah validasi lokal yang tersedia. **Target CI setelah push: TOTAL=695 FAILURES=0** — bila hijau, seluruh 10 fase UI/UX hijau.

## 12. Tindak lanjut pasca-Fase 10 (5 item §10 + caveat §11.3)

Dikerjakan 2026-12-04 oleh Follow-up Agent, **belum di-push** (koordinator yang push). **Target CI setelah push: TOTAL=704 FAILURES=0** (695 + 9 test baru: 3 model + 5 applier + 1 heading). Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru (benchmark/profileinstaller TIDAK ditambahkan — Item 5 hanya rencana, lihat §12.5), tidak ada assertion yang dilemahkan/dihapus/@Ignore.

### 12.1 Item 1 — `heading()` pada judul layar redesign (SELESAI)

6 situs produksi, pola yang sama seperti fix aksesibilitas Fase 10 (`Modifier.semantics { heading() }` pada `Text` judul):

| Layar | Berkas:baris | Keterangan |
|---|---|---|
| Home Dashboard | `HomeScreen.kt:500` | Sapaan di `HomeDiscoveryHeader` |
| Video CapCut | `VideoForgeScreen.kt:130` | Judul TopAppBar |
| Audio Tape Deck | `AudioForgeScreen.kt:178` | Judul TopAppBar |
| Converter Pipeline | `UniversalConverterScreen.kt:237` | Judul TopAppBar (+ `testTag("converter_screen_title")`, lihat §12.8 — teks judul diduplikasi hero header) |
| Image Layer Stack | `ImageForgeScreen.kt:191` | Judul TopAppBar |
| Jobs Ruang Job | `HistoryScreen.kt:471` | **Bukan judul layar** — Jobs tidak punya judul layar; yang ditandai adalah judul jumlah riwayat (`history_count_title`) |

PDF Vault dan Nusantara **tanpa perubahan**: keduanya memakai `HariMuTopBar` (`DesignChrome.kt:112`), yang sudah menerapkan `heading()` — Nusantara lewat `UtilityScreenScaffold` → `HariMuTopBar`.

**Test baru** — `redesignedScreenTitlesCarryHeadingSemantics` di `FinalisasiAccessibilityTest.kt` (locale ID via `@Config(qualifiers = "in-rID-w360dp-h640dp")`, harness `withMainActivity` + `waitUntilMergedNodes` yang sama): (a) 4 layar TopAppBar di-render langsung (hanya butuh `container` + callback kosong), judul string ID di-assert `SemanticsProperties.Heading != null`; (b) `HariMuTopBar(title = "PDF Vault")` di-render langsung — menutup mekanisme PDF Vault + Nusantara; (c) Home: sapaan ekspektasi dihitung dari jam saat ini dengan rentang yang sama seperti `HomeScreen.kt:148` (5–10 pagi, 11–14 siang, 15–18 sore, sisanya malam), ViewModel lewat `HomeViewModel.Factory(container, "")` (init-nya hanya collect flow Room, tanpa jaringan); (d) Jobs: DB dibersihkan dulu (`runBlocking(Dispatchers.IO) { container.database.clearAllTables() }`, pola `JobCenterAndMigrationTest`), satu baris riwayat di-seed via `recordHistory` (`IMG-02`/`Smart Resizer`/`IMAGE`, `outputFile = null`), lalu judul `"1 item"` di-assert heading-nya; DB dibersihkan lagi di akhir test. `Heading` adalah `SemanticsPropertyKey<Unit>` — assert hanya memeriksa keberadaan properti.

### 12.2 Item 2 — Expose `maxEdge` + Filter brightness/contrast/saturation (SELESAI)

**Temuan awal (terbukti dari kode, bukan asumsi):** `Resize.maxEdge: Int = 0` SUDAH ADA di model dan dipakai applier + `resultDimensionsAfter` — hanya UI yang belum mengeksposnya. `ImageEngine.applyFilter(src, preset, brightness = 0f, contrast = 1f, saturation = 1f)` SUDAH ADA — brightness/contrast diterapkan pasca-preset untuk semua preset, tetapi `saturation` hanya dihormati di cabang `else` (preset tak dikenal); untuk 6 preset yang ditawarkan UI, saturasi diabaikan.

**Produksi (5 berkas):**
- `ImageOperationStack.kt` — `ImageOperation.Filter` mendapat `brightnessPercent: Int = 0, contrastPercent: Int = 100, saturationPercent: Int = 100` (default = netral engine; tumpukan lama tidak berubah keluarannya).
- `ImageOperationApplier.kt` — Filter kini meneruskan ketiganya (`brightnessPercent.toFloat()`, `contrastPercent / 100f`, `saturationPercent / 100f`).
- `ImageEngine.kt` — **perubahan perilaku engine, satu-satunya yang disengaja:** cabang `else -> cm.setSaturation(saturation)` menjadi `else -> Unit`, lalu `if (saturation != 1f) cm.postConcat(ColorMatrix().apply { setSaturation(saturation) })` SETELAH `when`. Bukti ekuivalensi untuk perilaku lama: (a) preset bernama + saturasi default 1f → `postConcat` dilewati → matriks identik; (b) preset tak dikenal + saturasi s → dulu `cm = S`, kini `cm = I` lalu `postConcat(S)` = S → identik. Yang berubah hanya yang memang bug: preset bernama + saturasi ≠ 1f kini benar-benar menyesuaikan saturasi. Catatan: preset "grayscale" + saturasi apa pun tetap abu-abu (matriks saturasi mempertahankan piksel abu-abu) — makna preset tidak rusak. Satu-satunya pemanggil `applyFilter` di codebase adalah applier — tidak ada pemanggil lain yang bergantung pada perilaku lama.
- `OperationStackPanel.kt` — editor Resize mendapat slider maxEdge (0–4096, `steps = 15` → interval 256 px; label `op_stack_max_edge`, nilai 0 → string yatim `op_stack_no_limit` "Tanpa batas", sisanya "N px"; slider Skala `enabled = op.maxEdge == 0` karena engine mengabaikan skala bila maxEdge > 0) dan editor Filter mendapat 3 slider (kecerahan −100..100, kontras 0..200, saturasi 0..200; label + nilai, `contentDescription` PADA Slider — Slider adalah merge boundary, pelajaran fix #3). Label visual ketujuh slider memakai `invisibleToUser()` (lihat §12.4).
- `strings.xml` + `strings.xml` (en): 4 nama baru × ID/EN — `op_stack_max_edge`, `op_stack_brightness`, `op_stack_contrast`, `op_stack_saturation`. **Paritas 1362 → 1366/1366** (dihitung dari disk, nama unik).

**Test baru (8 test):**
- `ImageOperationStackTest.kt` (+3, murni): `filterDefaultsAreNeutral`, `filterUpdatePreservesAdjustments`, `resizeMaxEdgeDefaultIsZeroAndUpdateKeepsIt` (dimensi maxEdge sudah dijepit test lama `resultDimensionsResizeFollowsScaleAndMaxEdge` — tidak diduplikasi).
- `ImageOperationApplierTest.kt` (baru, 5 test Robolectric `@Config(sdk = [36])`, bitmap solid 8×8, baca piksel tengah): `filterDefaultsPreserveLegacyOutput` (Filter default vs `applyFilter(src, "warm")` langsung — piksel identik di 9 titik), `filterBrightnessBrightensAfterPreset` ((100,100,100) → warm (110,102,88) → +50 → (160,152,138), plus kontrol tanpa kecerahan), `filterContrastSpreadsFromMidGray` (preset "none" = matriks identitas, jadi kontras murni: 100 → 72, 200 → 255 dijepit), `filterSaturationZeroDesaturatesNamedPreset` (**test kunci perbaikan engine**: warm pada (200,100,50) lalu saturasi 0 → abu-abu ~131 di semua kanal; sebelum perbaikan hasilnya tetap (220,102,44)), `resizeMaxEdgeCapsLongestEdgeViaApplier` (100×50 → maxEdge 50 → 50×25; maxEdge menang atas skala 200%; tanpa maxEdge skala 50% → 50×25).
- Urutan matriks yang dipakai menghitung nilai eksak **terverifikasi dari referensi API `ColorMatrix`, bukan asumsi**: `postConcat(x)` = `setConcat(x, this)` = terapkan matriks lama dulu, lalu x — jadi urutan aplikasi adalah preset → saturasi → kecerahan/kontras. Toleransi ±2 menutup pembulatan Skia. **KOREKSI (fix #2, lihat §12.8):** kalimat lama di sini — "Piksel di bawah Robolectric 4.16.1 dikerjakan runtime native sungguhan (`nativeruntime` …)" — **SALAH**. Dalam mode grafis LEGACY (default Robolectric), `ShadowLegacyCanvas.drawBitmap` hanya mencatat deskripsi + menyalin piksel sumber apa adanya; `ColorMatrixColorFilter` TIDAK PERNAH diterapkan, jadi nilai piksel `applyFilter` tidak dapat diamati sama sekali tanpa `@GraphicsMode(NATIVE)`. Yang membuat `BackgroundSegmenterTest` hijau bukan Canvas, melainkan flood-fill yang memanipulasi piksel langsung (`setPixel`). Akibatnya `filterDefaultsPreserveLegacyOutput` lolos secara VACUOUS di CI fix #1 (kedua sisi sama-sama identitas) — bukan bukti ekuivalensi perilaku lama. Ekuivalensi MATRIKS-nya sendiri tetap benar (bukti (a)/(b) di atas), tetapi bukti pikselnya tidak ada sampai mode NATIVE dipakai.
- `FinalisasiAccessibilityTest.kt`: 4 kasus slider baru di test yang sama — Resize maxEdge 2048 ("Sisi terpanjang 2048 px", 2048f), Filter brightness −20, kontras 120%, saturasi 80%.

### 12.3 Item 3 — `contentType` di `FavoritesScreen` dan `CatalogScreen` (SELESAI)

6 situs, pola yang sama seperti Fase 10 §2, tanpa perubahan perilaku lain:

| Layar | Berkas:baris | `contentType` |
|---|---|---|
| Favorites | `FavoritesScreen.kt:170` | `items(availableGroups, …)` → `"group"` |
| Favorites | `FavoritesScreen.kt:243` | `items(filteredFavorites, …)` → `"tool"` |
| Catalog | `CatalogScreen.kt:203` | `items(ToolGroup.entries, …)` → `"group"` |
| Catalog | `CatalogScreen.kt:234` | `items(CatalogCapabilityFilter.entries, …)` → `"capability"` |
| Catalog | `CatalogScreen.kt:362` | `items(section.tools, …)` → `"tool"` |
| Catalog | `CatalogScreen.kt:373` | `items(filtered, …)` → `"tool"` |

**Test: tidak ada test baru.** `contentType` netral terhadap komposisi (tidak mengubah node, teks, atau aksi), dan kedua layar sudah tertutup test navigasi/render yang ada (`HariMuUiAndNavigationTest`, `HomeCatalogDiscoveryTest`, `ImageForgeAndMatrixTest`, `P13UxAndAccessibilityTest`, `PdfVaultAndStudioTest`, `UniversalConverterTest` — semuanya mereferensikan `FavoritesScreen`/`CatalogScreen`). Bila CI merah di salah satu dari itu, penyebabnya bukan `contentType` — laporkan apa adanya.

### 12.4 Item 4 — Label slider diumumkan TalkBack 2× (SELESAI)

**Produksi — `invisibleToUser()` pada `Text` label visual, 4 situs fix #3** (3 di `OperationStackPanel.kt`: Skala `:401`, Kualitas `:466`, Opasitas `:495`) + 1 dialog ekspor di `ImageOperationStackScreen.kt:426`) — **ditambah** label 4 slider baru Item 2 (`:425` maxEdge, `:586` kecerahan, `:601` kontras, `:616` saturasi). Label kini hanya diumumkan sekali, lewat `contentDescription` slider.

**Bukti bytecode (bukan asumsi):** dari AAR `compose-ui 1.8.1` persis yang dipakai build, `javap -c -p`: `getAllSemanticsNodesToMap$findAllSemanticNodesRecursive` memasukkan SEMUA node ke map tanpa cek visibilitas, dan `SemanticsNode.getChildren` tidak mengandung satu pun referensi `InvisibleToUser` — jadi node `invisibleToUser` **tetap muncul** di `getAllSemanticsNodes(mergingEnabled = true)`.

**Test — helper `assertSliderLabelNode` DIPERKETAT, bukan dilemahkan:** assert lama "label visual harus tetap ada di layar" dipertahankan (dan tetap lolos berkat bukti bytecode di atas); ditambah (a) assert node pembawa `Text` itu memiliki `SemanticsProperties.InvisibleToUser != null` (`SemanticsPropertyKey<Unit>` — cek keberadaan saja), dan (b) assert tepat SATU node tergabung yang membawa label sebagai `contentDescription` — membuktikan pengumuman tunggal. Tidak ada assertion yang dilemahkan/dihapus/@Ignore. Slider dialog ekspor tidak tertutup test (sama seperti fix #3 — dicatat jujur).

### 12.5 Item 5 — Baseline Profile / macrobenchmark (RENCANA SAJA — TERBLOKIR konkret)

**Tidak diimplementasikan; tidak ada file modul yang ditulis dan tidak ada profil yang di-commit.** Keputusan sadar, dengan 3 blocker konkret:

1. **Gradle lokal mati (terbukti lagi di tugas ini, §12.7):** `:app:compileDebugKotlin` gagal handshake daemon — modul baru tidak dapat dikompilasi/diverifikasi lokal sama sekali.
2. **Generator butuh emulator/device — tidak ada yang bisa menjalankannya di sini.** `/dev/kvm` TIDAK ADA di VM ini (emulator lokal tidak viable). Job `instrumented` CI (`.github/workflows/android-ci.yml:119`, emulator API 34 via `reactivecircus/android-emulator-runner@v2.38.0`, `continue-on-error: true`) secara prinsip bisa menjalankan macrobenchmark — tetapi alur generate → artefak → salin profil ke `src/main/baselineProfiles/` → push lagi butuh **2 siklus CI** dan tidak dapat selesai dalam satu tugas ini.
3. **Versi plugin Baseline Profile terbaru yang stabil TIDAK terverifikasi.** Fetch langsung metadata Maven Central ditolak 403; yang terverifikasi dari dokumen resmi Android Developers (per 2026-12-04): AGP minimum 8.0.0 (repo 9.1.1 ✓), `androidx.benchmark:benchmark-macro-junit4:1.5.0`, `androidx.profileinstaller:profileinstaller:1.4.1`, plugin Baseline Profile minimum 1.2.3. Versi stabil terbaru plugin harus dipin dari AndroidX release notes saat implementasi — jangan tebak.

Menulis file modul tanpa verifikasi akan berbahaya: `gradle assembleDebug` di root membangun SEMUA modul, jadi modul `:benchmark` yang belum terkompilasi bisa memerahkan pipeline utama yang sedang hijau. **Rencana konkret (untuk dikerjakan saat blocker 1–2 teratasi):**

- **Layout modul** — `benchmark/` (baru, `settings.gradle.kts` tambah `include(":benchmark")`): `benchmark/build.gradle.kts` (plugin `com.android.test` + `androidx.baselineprofile`; `namespace = "com.harimu.app.benchmark"`; `targetProjectPath = ":app"`; `experimentalProperties["android.experimental.self-instrumenting"] = true`; `buildTypes { create("benchmark") { isDebuggable = false; signingConfig = debug } }`; dependensi `androidTestImplementation(libs.androidx.benchmark.macro.junit4)` + `androidTestImplementation(libs.androidx.test.uiautomator)` bila perlu; **TANPA** blok `dependencyLocking` — repo mengunci hanya `:app`, jangan tambah blok baru), `benchmark/src/main/AndroidManifest.xml` (package benchmark, tanpa activity), `benchmark/src/main/java/com/harimu/app/benchmark/BaselineProfileGenerator.kt` (lihat di bawah).
- **Katalog** (`gradle/libs.versions.toml`): versi `benchmarkMacroJunit4 = "1.5.0"`, `profileinstaller = "1.4.1"`, `baselineprofile = "<stabil terbaru ≥ 1.2.3, pin saat implementasi>"`; library `androidx-benchmark-macro-junit4`, `androidx-profileinstaller`; plugin `baselineprofile = { id = "androidx.baselineprofile", version.ref = "baselineprofile" }`.
- **App** (`app/build.gradle.kts`): plugin `androidx.baselineprofile` + `dependencies { implementation(libs.androidx.profileinstaller) }`; profil hasil generate masuk `app/src/main/baselineProfiles/baseline-prof.txt` (AGP 9.1 mendukung direktori source set penuh; jangan commit profil palsu/kosong — hanya hasil generator).
- **Generator** (`BaselineProfileGenerator.kt`, pola resmi `androidx.benchmark.macro`):
  ```kotlin
  @RunWith(AndroidJUnit4::class)
  class BaselineProfileGenerator {
      @get:Rule val rule = BaselineProfileRule()
      @Test fun generate() = rule.collect("com.harimu.app") {
          pressHome()
          startActivityAndWait() // cold startup
          // Perjalanan utama: Home → buka Video Forge → kembali →
          // buka Image Forge → kembali → buka Jobs. Selector UI via
          // By.text / By.res — sesuaikan dengan testTag yang ada.
          device.waitForIdle()
      }
  }
  ```
  Perintah generate (di emulator): `./gradlew :benchmark:generateBaselineProfile` (atau `:app:generateBaselineProfile` bila plugin dipasang di `:app` — pilih `:benchmark` agar build app tidak tergantung modul test); keluaran di `benchmark/build/outputs/managed_device_android_test_additional_output/…/baseline-prof.txt`, disalin ke `app/src/main/baselineProfiles/`.
- **CI** (workflow BARU `.github/workflows/baseline-profile.yml`, `workflow_dispatch` saja — manual, bukan tiap push): job `generate` di `macos-latest` atau `ubuntu-latest` + emulator API 34 (KVM; reuse `reactivecircus/android-emulator-runner@v2.38.0`), langkah `gradle :benchmark:generateBaselineProfile`, upload `baseline-prof.txt` sebagai artefak (nama `baseline-profile`); **profil TIDAK auto-commit** — maintainer mengunduh artefak, meninjau isinya (harus berisi aturan `H…`/`L…` nyata dari paket `com.harimu.app`, bukan kosong), lalu commit manual + push; job `instrumented` yang ada TIDAK diubah (tetap `connectedDebugAndroidTest`, tetap `continue-on-error`).
- **LICENSES.md**: tambah baris `androidx.benchmark:benchmark-macro-junit4:1.5.0` + `androidx.baselineprofile` plugin + `androidx.profileinstaller:profileinstaller:1.4.1` — ketiganya **Apache-2.0** (AndroidX).
- **Langkah berikutnya (berurutan):** (1) pin versi plugin stabil dari AndroidX release notes; (2) tulis file modul + katalog + workflow di atas; (3) push via koordinator, tunggu CI hijau (modul harus kompilasi bersih); (4) jalankan workflow `baseline-profile` manual, unduh artefak, verifikasi isi profil; (5) commit profil ke `app/src/main/baselineProfiles/` + push lagi, verifikasi CI hijau + ukur dampak startup (bandingkan sebelum/sesudah via macrobenchmark `StartupTimingMetric` bila diinginkan).

### 12.6 Bonus — ukuran APK (TIDAK TERUKUR)

Tidak ada APK debug lokal (`app/build/outputs/apk/debug/` kosong) dan `assembleDebug` lokal tidak mungkin (daemon Gradle mati, §12.7). CI workflow hanya mengunggah laporan, bukan APK — ukuran tidak dapat diambil dari artefak CI terakhir. **Angka terakhir yang tercatat tetap Fase 7: 179.759.233 B.** Jangan klaim angka baru sampai ada APK (lokal atau artefak CI) yang benar-benar ditimbang.

### 12.7 Validasi lokal

- **ktlint 0** pada 16 berkas yang diubah (CLI 1.5.0; `-F` dipakai sekali untuk merapikan baris panjang di 2 berkas test baru/editan, lalu cek ulang 0).
- **`bash scripts/check-secrets.sh`: OK.**
- **String: 1366/1366** (ID/EN, nama unik; +4 dari 1362).
- **`:app:compileDebugKotlin` GAGAL infrastruktur (bukan kode)** — 1 percobaan, 5 mnt 35 dtk: `FAILURE: Build failed with an exception. * What went wrong: The first result from the daemon was empty. The daemon process may have died or a non-daemon process is reusing the same port.` (pola yang sama dengan Fase 10 §7.1 + fix #1/#2 — handshake daemon tidak pernah selesai; proxy MITM hidup `LISTEN 127.0.0.1:18080`, RAM tersedia ~2,3 GB). `:app:compileDebugUnitTestKotlin` tidak dicoba terpisah — gagal pada titik yang sama. **CI adalah verdict penuh.**
- **Tidak ada push.** Seluruh perubahan ada di working tree (139 berkas berubah vs HEAD lokal yang sudah basi — itu akumulasi Fase 1–10 + tindak lanjut ini, bukan hanya tugas ini).

### 12.8 Fix #2 tindak lanjut — 4 kegagalan CI pada `2edccd9` (oleh Fix Agent #2, belum di-push)

CI pada `2edccd9` MERAH dengan **TOTAL=704 FAILURES=4** (unit-tests run, log `uiux-f10followup-fix1-ci-log.txt` baris 640–663; fix #1 `@OptIn` memperbaiki kompilasi — semua 704 test berjalan, 0 `classMethod`, ktlint + check-secrets OK). Keempatnya kegagalan metode-test nyata. **Koreksi atas premis brief fix #2:** tidak ada wiring yang rusak — applier → engine → piksel sudah benar; yang rusak adalah (a) pemilihan simpul test (1 kegagalan) dan (b) premis lingkungan test (3 kegagalan). Tidak ada assertion yang dilemahkan/dihapus/@Ignore; tidak ada string baru.

| # | Test | Akar masalah (dengan bukti) | Perbaikan |
|---|---|---|---|
| 1 | `FinalisasiAccessibilityTest#redesignedScreenTitlesCarryHeadingSemantics` (`:186` → assert `:250`) — hanya "Universal Converter" gagal, 5 layar lain lolos | **Test menemukan simpul yang salah, bukan judul tanpa `heading()`.** Judul TopAppBar `UniversalConverterScreen.kt:237` MEMANG membawa `heading()` (pola identik dengan 3 layar TopAppBar lain yang lolos). Tetapi teks yang sama — `converter_hub_title` = "Universal Converter" (ID/EN) — dirender KEDUA kalinya di badan layar oleh `ConverterHeroHeader` (`ConverterComponents.kt:116`, `Text` polos tanpa `heading()`). `assertHeadingNode` memakai `nodes.firstOrNull { nodeHasText(...) }`, dan simpul pertama yang cocok adalah duplikat hero, bukan judul layar. | Test saja (presisi pemilihan simpul, assertion tidak berubah): judul TopAppBar diberi `.testTag("converter_screen_title")` (`UniversalConverterScreen.kt:236`, tanpa perilaku — `testTag` sudah dipakai di berkas itu); loop test kini membawa tag opsional per layar dan untuk Universal Converter mencari simpul lewat `findByTag` (helper yang sudah ada di berkas itu) lalu meng-assert `Heading` pada simpul ITU. 3 layar lain tidak berubah (pola teks tetap). Alternatif yang DITOLAK: menempel `heading()` juga pada hero (dua heading berteks identik di satu layar = TalkBack membingungkan; dan test akan lolos karena simpul yang salah). |
| 2–4 | `ImageOperationApplierTest#filterContrastSpreadsFromMidGray` (`:105`, `R: expected 72 ±2, got 100`), `#filterSaturationZeroDesaturatesNamedPreset` (`:129`, `R≈G, got 200 vs 100`), `#filterBrightnessBrightensAfterPreset` (`:86`, `R: expected 160 ±2, got 100`) | **BUKAN wiring rusak — lingkungan test tidak dapat mengamati `ColorMatrixColorFilter` sama sekali.** Rantai model → applier → engine terverifikasi benar baris per baris: `ImageOperationStack.Filter` menyimpan ketiganya (default 0/100/100); `ImageOperationApplier.kt:42-49` meneruskan `brightnessPercent.toFloat()`, `contrastPercent / 100f`, `saturationPercent / 100f` ke `applyFilter(src, preset, brightness, contrast, saturation)`; `ImageEngine.applyFilter` (`ImageEngine.kt:184-260`) menyusun matriks dengan benar — preset → `if (saturation != 1f) postConcat(setSaturation)` → `if (contrast != 1f \|\| brightness != 0f) postConcat(kontras + t = (1-contrast)*128 + brightness)` — lalu `Paint.colorFilter = ColorMatrixColorFilter(cm)` + `canvas.drawBitmap(src, 0f, 0f, paint)`. Hitungan tangan membenarkan ekspektasi test: warm(100)=(110,102,88) +50 → (160,152,138); kontras 2×100−128 = 72; warm(200,100,50)=(220,102,44) → luminansi 0,299×220+0,587×102+0,114×44 ≈ 131. Bukti lingkungan (bytecode Robolectric 4.16.1, `shadows-framework-4.16.1.jar`): `ShadowLegacyCanvas.drawBitmap(Bitmap, float, float, Paint)` HANYA memanggil `describeBitmap(bitmap, paint)` (mencatat deskripsi) lalu `Shadow.extract(targetBitmap).drawBitmap(src, x, y)` — **`ShadowLegacyBitmap.drawBitmap` TIDAK menerima `Paint`, jadi `ColorMatrixColorFilter` MUSTAHIL diterapkan**; piksel disalin apa adanya. Repo tidak memakai `@GraphicsMode` di mana pun dan tidak ada `robolectric.properties`/`graphicsMode` — mode default LEGACY berlaku. Pola keluarannya konsisten: ketiga hasil = nilai input mentah (100 / 200-vs-100), bahkan preset warm pun tidak tampak. **Koreksi atas klaim §12.2/DECISIONS 48:** saturasi "terbukti" diterapkan — TIDAK PERNAH terbukti oleh test piksel; test-test itu buta di mode legacy. Perubahan engine-nya sendiri tetap benar (matriksnya benar), tetapi bukti pikselnya tidak ada. | Test saja: `@GraphicsMode(GraphicsMode.Mode.NATIVE)` pada `ImageOperationApplierTest` (+ import; KDoc kelas menjelaskan kenapa anotasi ini WAJIB dan tidak boleh dihapus, dengan rantai bukti bytecode). Mode NATIVE memakai raster Skia sungguhan sehingga filter warna benar-benar diterapkan dan nilai eksak di atas dapat diamati; `filterDefaultsPreserveLegacyOutput` yang tadinya vacuous kini membandingkan piksel warm NYATA di kedua sisi. Produksi TIDAK berubah — tidak ada baris engine/applier/model yang disentuh untuk 3 kegagalan ini. **Risiko yang dicatat jujur:** ini test Robolectric PERTAMA di repo yang memakai mode NATIVE; CI harus mengunduh/menjalankan native runtime untuk SDK 36 (`org.robolectric:nativeruntime:4.16.1` + `nativeruntime-dist-compat:1.0.18` sudah ada di cache Gradle lokal — indikasi resolusi berhasil, bukan jaminan jalan di CI). Bila CI gagal dengan error infrastruktur native runtime (bukan kegagalan metode-test), fallback fix #3: cabut anotasi NATIVE dan uji komposisi matriks lewat fungsi murni `filterColorMatrix()` + assert `Paint` lewat riwayat `ShadowCanvas` (pola preseden Fase 13: uji fakta yang dapat diuji). |

**Kenapa 2 test piksel lain + 3 test model LOLOS (penjelasan lengkap, bukan asumsi):** (a) `filterDefaultsPreserveLegacyOutput` — lolos VACUOUS: di mode legacy kedua sisi (`viaStack` maupun `applyFilter` langsung) sama-sama identitas (input tidak berubah), jadi 9 titik piksel sama — test ini tidak membuktikan apa pun sampai mode NATIVE; (b) `resizeMaxEdgeCapsLongestEdgeViaApplier` — lolos NYATA: `resizeBitmap` memakai `Bitmap.createScaledBitmap`, yang `ShadowBitmap` implementasikan dengan skala piksel sungguhan (bukan lewat `Canvas`); (c) 3 test model `ImageOperationStackTest` — murni Kotlin, tanpa framework Android sama sekali. Jadi dari 8 test Item 2, hanya test yang jalurnya `Canvas.drawBitmap` + `ColorMatrixColorFilter` yang buta — dan hanya `applyFilter` yang memakai jalur itu (satu-satunya pemanggilnya applier; `cropAspect`/`resizeBitmap`/`rotateBitmap`/`addWatermark` memakai `Bitmap.create*`/manipulasi piksel langsung).

**Berkas fix #2 (5 berkas):** `app/src/main/java/com/harimu/app/feature/studios/UniversalConverterScreen.kt` (testTag judul), `app/src/test/java/com/harimu/app/FinalisasiAccessibilityTest.kt` (lookup judul lewat tag untuk Universal Converter + komentar duplikat), `app/src/test/java/com/harimu/app/ImageOperationApplierTest.kt` (`@GraphicsMode(NATIVE)` + KDoc bukti), `docs/uiux-redesign/10-FINAL.md` (§12.1 baris judul diperbarui 232 → 237, koreksi §12.2, §12.8 ini), `docs/DECISIONS.md` (butir 50). **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada string baru, tidak ada assertion yang dilemahkan/dihapus/@Ignore.** Target CI setelah push: **TOTAL=704 FAILURES=0**.

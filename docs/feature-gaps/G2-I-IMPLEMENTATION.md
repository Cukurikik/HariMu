# G2-I — Catatan & Todo Lokal (S-2): PRD-01 "Catatan & Todo" — GRUP BARU "Produktivitas"

> Item **sisa Gelombang 2** setelah G2-H (Gelombang 2 kini lengkap: G1-A, G1-B,
> G2-A…G2-I). Implementasi selesai di disk 2026-12-06 ~10:30 WIB.
> **BELUM push** — koordinator memverifikasi + push. **BELUM ada verdict CI.**

## 1. Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 201 tool | **202 tool** |
| Grup | 7 | **8** (PRODUKTIVITAS baru, 1 tool) |
| Implementasi unik | 190 | **191** |
| @Test unit | 892 | **923** (+31) |
| strings ID / EN | 1478 / 1478 | **1507 / 1507** (+29, paritas persis) |
| Gateway vitest | 69 | **69** (tidak berubah — tanpa rute gateway) |
| Dependensi baru | — | **0** (Room + WorkManager sudah ada) |

Tool baru **PRD-01 "Catatan & Todo"**: catatan + daftar tugas yang tersimpan
**100% lokal** (Room v7) dengan pengingat WorkManager — tanpa akun, tanpa
kunci, tanpa jaringan wajib. Satu tool dengan layar dua tab (Catatan / Todo),
bukan dua tool: sematkan catatan, prioritas 0–2, tenggat + pengingat, hapus
hanya lewat dialog konfirmasi.

Keputusan owner yang membuka fase ini (2026-12-06 10:15 WIB): **BUAT GRUP
BARU (Produktivitas / Belajar / Keuangan)** — menjawab pertanyaan F3-G-01
yang tertunda sejak 5 Des dan **MENGESAMPINGKAN catatan Fase 4 yang melarang
grup baru**. Flashcard (Belajar) dan Keuangan Pribadi (Keuangan) adalah fase
TERPISAH sesudah ini — tidak dikerjakan di sini.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan gap §S-2 (baris 112-115) meminta: bangun **lokal dulu** (Room +
WorkManager untuk pengingat; tanpa akun, tanpa kunci); **JANGAN jadikan
sekadar "Todoist client"** (integrasi Todoist/Habitica hanya ekspor/opsional
bila owner meminta); usaha sedang (entitas Room + UI daftar + pengingat +
widget — widget Glance sudah ada dari G2-C).

Yang dibangun persis itu, dengan tiga perbedaan yang dicatat:

1. **Satu tool, bukan dua.** PRD-01 adalah satu `DedicatedTool` dengan layar
   dua tab, bukan tool "Catatan" + tool "Todo" terpisah. Alasannya: satu
   mesin data (Room v7), satu alur pengingat, satu titik masuk katalog —
   konsisten dengan pola satu-tool-satu-layar (CORE-28) dan menjaga registry
   tetap +1.
2. **Widget catatan TIDAK dikerjakan.** Widget Glance (G2-C) ada, tetapi
   widget catatan menambah permukaan (RemoteViews + sinkronisasi data +
   test) dengan risiko regresi yang tidak sebanding di fase ini. Dicatat
   sebagai tindak lanjut di §7, bukan dipaksakan.
3. **Integrasi Todoist/Habitica TIDAK dibangun.** Sesuai brief ("hanya
   ekspor/opsional bila owner meminta") — tidak ada kode integrasi, tidak
   ada kunci, tidak ada akun. Skill pendukung di laporan (todoist-automation,
   mcp-todoist, habitica-automation) hanya wrapper layanan pihak ketiga dan
   tidak dibaca penuh / tidak dijadikan dasar implementasi.

## 3. GATE LISENSI — lokal, tanpa provider

Tidak ada gate lisensi yang perlu diputuskan: **tidak ada provider, tidak
ada API pihak ketiga, tidak ada library baru**. Semua yang dipakai sudah ada
di katalog dan sudah terverifikasi lisensinya di fase-fase sebelumnya:

- Room 2.7.0 (Apache-2.0) + WorkManager 2.10.0 (Apache-2.0) — sudah
  dideklarasi di `gradle/libs.versions.toml`, sudah dipakai sejak Fase 7.
- Ikon `Icons.Filled.Description` (material-icons-extended 1.7.8) — dipakai
  8× di repo; `Icons.Filled.EventNote` sempat dipakai di draf pertama
  tetapi **diganti** karena keberadaannya di AAR tidak dapat diverifikasi
  dari disk (hanya `.pom`/`.module` di cache Gradle lokal, AAR tidak
  terunduh di `gradle-home`; pencarian latar menemukannya belakangan di
  `material-icons-extended-android`, tetapi penggantian ke `Description`
  sudah dilakukan dan terbukti — tidak di-revert tanpa alasan).

## 4. Sudah ada vs benar-benar baru (bukti kode)

**S-2 BENAR-BENAR baru — tidak ada yang sudah jadi.** Grep
`notes|todo|catatan` di `app/src/main` sebelum implementasi hanya menemukan
istilah generik (todo di komentar, "notes" di dok) — tanpa entitas, tanpa
DAO, tanpa layar, tanpa pengingat:

- `ToolGroup` hanya punya 7 entri (`CORE`, `VIDEO`, `AUDIO`, `IMAGE`, `PDF`,
  `CONVERTER`, `NUSANTARA`) — `ToolModels.kt:23`.
- `AppDatabase` v6 dengan 8 entitas; tidak ada tabel `notes`/`todos`.
- `NetworkPolicy.kt` tidak punya aturan apa pun untuk catatan/todo (tidak
  ada jaringan yang dipakai).
- Pola yang **dipakai ulang** (bukan dibangun baru): `DedicatedTool`
  (G2-E CORE-28), `UtilityScreenScaffold` + `UtilitySectionCard`
  (`DuplicateFinderScreen.kt`), pola notifikasi `ToolJobWorker.CHANNEL_ID`,
  pola test migrasi `Phase13RoomMigrationTest.kt`, pola `WorkManager`
  (`UploadWorker` / `ToolJobWorker`).

## 5. Yang dikerjakan

### 5.1 Data lokal — Room v7 (`core/notes/` + `core/data/AppDatabase.kt`)

- `NotesData.kt` (109 baris): `NoteEntity` (id, title, body, pinned,
  createdAt, updatedAt; indeks `index_notes_pinned_updatedAt`) +
  `TodoEntity` (id, title, detail, dueAt nullable, remind, done, priority
  0–2, createdAt, updatedAt, completedAt nullable; indeks
  `index_todos_done_dueAt`, `index_todos_createdAt`) + `NotesDao` /
  `TodosDao` (observe Flow terurut, getById, insert, update, deleteById,
  count; `TodosDao.countUndone` untuk pemakaian mendatang).
- `AppDatabase.kt`: version 6→7, 8→10 entitas, `MIGRATION_6_7` aditif
  (2 tabel + 3 indeks, tanpa perubahan 8 tabel lama), `addMigrations`
  ditambah `MIGRATION_6_7`. SQL migrasi sama persis dengan skema Room
  (dibuktikan §6.2 — Room tidak menghasilkan klausa DEFAULT dari default
  Kotlin; `detail: String` non-null → `TEXT NOT NULL`).
- `NotesRepository.kt` (159 baris): repository + interface
  `NotesReminderScheduler` (agar test memakai fake pencatat, tanpa
  WorkManager sungguhan) + `WorkManagerNotesReminderScheduler` (satu
  `OneTimeWorkRequest` unik `notes-reminder-<id>`, `ExistingWorkPolicy.REPLACE`)
  + fungsi murni `reminderDelayMillis`. **Aturan pengingat ditegakkan di
  repository, bukan di layar** (`syncReminder`): jadwal hanya bila belum
  selesai + `remind` true + `dueAt` terisi + `dueAt` di masa depan; selesai /
  hapus / matikan pengingat / tenggat lewat → batalkan work unik. Judul
  kosong → `IllegalArgumentException` ("Judul tidak boleh kosong").
- `NotesReminderWorker.kt` (94 baris): `CoroutineWorker` idempotent —
  sebelum notifikasi, baris todo dibaca ulang dari Room; diam (sukses tanpa
  notifikasi) bila todo selesai / dihapus / pengingat mati / tenggat berubah.
  Channel `harimu_notes` (`IMPORTANCE_DEFAULT`), ID notifikasi
  `40_000 + todoId`, tap notifikasi membuka aplikasi
  (`getLaunchIntentForPackage`). Fungsi murni `shouldNotify(todo, now)` di
  companion (diuji tanpa WorkManager).

### 5.2 UI (`feature/studios/NotesTodosScreen.kt` 592 baris + `NotesTodosViewModel.kt` 127 baris)

- ViewModel: Flow Room via `stateIn(WhileSubscribed(5_000))`;
  `suspend fun …Now()` untuk test (pola `DuplicateFinderViewModel`) +
  pembungkus `viewModelScope` untuk layar (error → `UiState.errorMessage`).
- Layar: `TabRow` Catatan/Todo; tombol tambah **lebar-penuh di atas daftar**
  (bukan FAB — FAB di dalam `content` scaffold menumpuk konten; diganti
  saat implementasi, §9.2); `LazyColumn` + `UtilitySectionCard`; dialog
  tambah/ubah catatan dan todo; `DatePickerDialog` + `TimePicker` untuk
  tenggat; `Switch` pengingat (nonaktif bila tanpa tenggat); `FilterChip`
  prioritas (Rendah/Normal/Tinggi); dialog konfirmasi hapus; label tenggat
  + "Terlambat"/"Overdue" merah; state kosong jujur.
  Izin `POST_NOTIFICATIONS` (API 33+) diminta just-in-time lewat
  `rememberLauncherForActivityResult` tepat saat pengingat dinyalakan; bila
  ditolak, todo tetap tersimpan dan layar menampilkan
  `notes_notification_needed` dengan jujur.
- Navigasi: `NotesTodosRoute` serializable + pemetaan
  `DedicatedScreenRoute.NOTES_TODOS` + composable
  `NotesTodosScreen(container, settings.isEnglish) { popBackStack() }`
  (`MainActivity.kt`). Grup tampil otomatis di Home/Katalog/Favorit via
  `ToolGroup.entries`; `when (group)` di `MainActivity:459` punya `else` →
  grup baru jatuh ke `CatalogRoute(group.name)` tanpa studio khusus.

### 5.3 Count-lock (201→202, 7→8 grup)

| Berkas | Perubahan |
|---|---|
| `ToolRegistryTest.kt` | nama test + assert 201→202, `PRODUKTIVITAS` = 1, `expectedIds` + `"PRD-01"` |
| `VideoForgeBatch2AndEditorTest.kt:140`, `NusantaraPhase2Test.kt:271`, `AudioForgeBatch1Test.kt:90`, `AudioForgeBatch2Test.kt:90`, `MediaEngineTest.kt:416`, `VideoForgeBatch1Test.kt:193` | `assertEquals(201, …)` → 202 |
| `HomeCatalogDiscoveryTest.kt` | 201→202 (2 assert), `sections.size` 7→8, komentar + teks "201"→"202" (teks dihitung dinamis dari `allTools.size`) |
| `VideoToolbarAndTimelineTest.kt:100` | komentar "(201 tool)"→"(202 tool)" |
| `ComponentPreviews.kt:117` | subtitle preview "201 tools"→"202 tools" |
| `SecurityConsentPolicyTest.kt` | `"PRD-01"` masuk daftar opt-out (lokal, tanpa data keluar) |
| `ConverterAndRegistryTest.kt` | nama test `registryContainsAllSixGroups`→`registryContainsAllGroups` (iterasi `ToolGroup.entries` sudah dinamis) |

### 5.4 Dokumen

- `02-KATALOG-FITUR.md`: §8 Produktivitas baru + baris PRD-01 + Ringkasan
  beban (Produktivitas 1, Total **202** — 191 unik; 11 alias).
- `SKILL.md`: frontmatter 201→202, §1 (8 grup, 202 entri, Produktivitas 1).
- `docs/DESIGN-SYSTEM.md`: 6 situs 201→202, 7→8 `ToolGroup`.
- `docs/DECISIONS.md`: butir **60**.
- Laporan ini: `docs/feature-gaps/G2-I-IMPLEMENTATION.md`.

## 6. Validasi

### 6.1 Test baru (31)

| Berkas | @Test | Isi |
|---|---|---|
| `NotesTodosTest.kt` | 28 | CRUD repository (catatan + todo, judul kosong, urutan semat, toggle selesai/hapus), aturan pengingat (jadwal/batal/reschedule/tenggat-lewat), `reminderDelayMillis`, `shouldNotify` (5 kasus via `NotesReminderWorker.shouldNotify`), `doWork` worker nyata (DB file `harimu.db` + `TestListenableWorkerBuilder` + `ShadowNotificationManager`: due → 1 notifikasi berisi judul; selesai → 0; hilang → 0), ViewModel `…Now()`, registrasi PRD-01 (grup, rute, tanpa consent, unik) |
| `NotesRoomMigrationTest.kt` | 3 | migrasi 6→7 (indeks baru + data legacy `history` utuh + DAO baru bisa dipakai), `7.json` cocok (versi 7, 10 entitas, field + indeks notes/todos), fresh v7 in-memory |
| **Total** | **31** | @Test 892 → **923** (dihitung dari disk: `grep -rho '@Test' app/src/test --include='*.kt' \| wc -l`) |

Strings: ID **1507** / EN **1507** — paritas persis (hitung atribut
`name="..."` unik, bukan `grep -c "<string "`). 29 kunci baru:
`group_productivity` + 28 `notes_*`.

### 6.2 Bukti `7.json` + verifikasi API silang (bukan sekadar klaim)

- **Kompilasi Gradle lokal GAGAL 2×** (infra, bukan kode — §6.3), jadi
  `7.json` ditulis tangan dari `6.json` + definisi entitas, lalu
  **diverifikasi script Python terhadap sumber Kotlin** (tidak disimpan
  persisten — dijalankan inline, hasilnya di bawah):
  - 5 pernyataan SQL `MIGRATION_6_7` == `createSql` + indeks di `7.json`
    (setelah perbaikan §9.1);
  - field `notes` (6 kolom) + `todos` (10 kolom) == deklarasi
    `NoteEntity`/`TodoEntity` (nama, affinity, nullability);
  - indeks == anotasi `@Entity(indices = …)`.
  - `identityHash` di `7.json` adalah **placeholder deterministik**
    (SHA-1 atas serialisasi database tanpa hash/setupQueries — 4 hipotesis
    replikasi algoritma Room 2.7.0 diuji pada `6.json`, tidak ada yang
    cocok dengan hash asli `1a87acb5…`, jadi hash Room tidak dapat
    direproduksi dari luar). Annotation processor Room **menimpa file ini**
    saat kompilasi CI; test migrasi tidak mengasert hash; validasi runtime
    Room memakai hash dari kode yang digenerate, bukan dari file ini.
    Dicatat jujur di sini agar koordinator tahu file ini akan berubah di
    kompilasi CI pertama.
- **Verifikasi API silang** (script Python, semua pemanggilan
  `repository.*` / `vm.*` / `NotesReminderWorker.*` / `scheduler.*` /
  `*Dao().*` di kedua file test dicocokkan dengan metode yang ada di
  sumber + semua `R.string.notes_*`/`group_*` dicocokkan dengan
  `strings.xml`): **OK** setelah perbaikan §9.3. Verifikasi ini juga
  memakai sumber nyata: `getAllNotifications()` di
  `shadows-framework-4.16.1.jar` (`javap`) mengembalikan
  `List<Notification>` langsung — bukan wrapper — sehingga
  `.notification.extras` diperbaiki menjadi `.extras`.

### 6.3 Kompilasi lokal — GAGAL infra (bukan kode)

Dua percobaan `gradle :app:compileDebugKotlin --no-daemon` (toolchain
JDK 21 + Gradle 9.3.1 + proxy MITM 127.0.0.1:18080 yang di-restart dulu,
log `~/workspace/harimu-local-logs/g2i-compile.log` /
`g2i-compile2.log`) sama-sama `BUILD FAILED` dalam 54 dtk / 43 dtk di
`:app:processDebugNavigationResources`:

```
Could not resolve androidx.glance:glance-appwidget:1.2.0.
  > Could not download com.android.application.gradle.plugin-9.1.1.jar
    > Could not get resource 'https://dl.google.com/.../com.android.application.gradle.plugin-9.1.1.jar'
      > Could not HEAD '...'
        > Got socket exception during request. It might be caused by SSL misconfiguration
          > Connection reset
```

Kegagalan terjadi **sebelum kompilasi Kotlin dimulai** (resolusi
dependensi) — pola yang sama dengan kegagalan Gradle lokal di fase-fase
sebelumnya. **CI adalah verdict** (koordinator push + pantau). ktlint
parses semua berkas yang diubah (0 error) — itu membuktikan sintaks,
bukan tipe; risiko tipe residual dicatat di §7.

## 7. Batas & risiko — jujur

- **Tanpa verifikasi runtime di device/emulator.** Tidak ada `/dev/kvm`,
  Gradle lokal mati (lihat §6.3). Layar, pengingat, dan notifikasi belum
  pernah dilihat/didengar di perangkat nyata.
- **Pengingat WorkManager BUKAN exact.** `OneTimeWorkRequest` dengan
  `setInitialDelay` bisa ditunda Doze / battery optimization. Sengaja
  tidak memakai exact alarm (`setExactAndAllowWhileIdle` butuh
  `SCHEDULE_EXACT_ALARM` + UX izin tambahan) — sesuai skill
  `android-background-work` (exact alarm hanya untuk pengingat
  user-facing; trade-off ini dicatat, bukan disembunyikan). Bila owner
  butuh tepat-waktu, itu keputusan terpisah.
- **Notifikasi butuh izin API 33+.** Bila pengguna menolak, pengingat
  tetap tersimpan tetapi tidak muncul — layar mengatakannya, tetapi
  pengguna yang menolak izin tidak akan pernah tahu pengingatnya diam.
- **Tanpa widget.** Tindak lanjut (lihat §2.2).
- **Tanpa sinkronisasi/ekspor.** Data hanya di `harimu.db` perangkat;
  ganti perangkat = hilang (kecuali Workspace Backup, yang tidak
  mencakup tabel notes/todos — backup tidak diperluas di fase ini).
- **Tanpa cache hash / tanpa dedup antar pindai** — tidak relevan di sini
  (bukan pencari duplikat); disebut agar tidak dikira tertinggal.
- **Urutan catatan** memakai `updatedAt` (ms) — dua operasi dalam
  milidetik yang sama bisa seri; test memaksa urutan deterministik dengan
  menyentuh satu catatan sesudah pin (§9.3).
- **`7.json` akan berubah di CI** (identityHash placeholder, §6.2) —
  perubahan itu diharapkan dan bukan regresi.
- **Risiko tipe residual:** kompilasi penuh belum pernah jalan lokal
  (§6.3). Yang sudah diverifikasi: sintaks (ktlint), semua nama
  metode/properti/kunci strings (verifikasi silang §6.2), SQL migrasi
  (verifikasi §6.2), dan pola API yang sama dengan kode yang sudah hijau
  di CI (DedicatedTool, scaffold, WorkManager, Room). Sisa risiko adalah
  kesalahan tipe yang hanya compiler yang menangkap (mis. overload
  Compose yang ambigu) — CI yang akan memastikannya.

## 8. Berkas diubah

Baru (8):

| Berkas | Baris |
|---|---|
| `app/src/main/java/com/harimu/app/core/notes/NotesData.kt` | 109 |
| `app/src/main/java/com/harimu/app/core/notes/NotesRepository.kt` | 159 |
| `app/src/main/java/com/harimu/app/core/notes/NotesReminderWorker.kt` | 94 |
| `app/src/main/java/com/harimu/app/feature/studios/NotesTodosViewModel.kt` | 127 |
| `app/src/main/java/com/harimu/app/feature/studios/NotesTodosScreen.kt` | 592 |
| `app/src/test/java/com/harimu/app/NotesTodosTest.kt` | 428 |
| `app/src/test/java/com/harimu/app/NotesRoomMigrationTest.kt` | 217 |
| `app/schemas/com.harimu.app.core.data.AppDatabase/7.json` | 759 |
| `docs/feature-gaps/G2-I-IMPLEMENTATION.md` | (laporan ini) |

Diubah (main + test + dokumen):

| Berkas | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` | entri enum `PRODUKTIVITAS` + rute `NOTES_TODOS` |
| `app/src/main/java/com/harimu/app/core/data/AppDatabase.kt` | version 6→7, entitas + DAO baru, `MIGRATION_6_7` |
| `app/src/main/java/com/harimu/app/HariMuApp.kt` | `container.notes` (lazy) + 2 import |
| `app/src/main/java/com/harimu/app/feature/tools/GapWave2Tools.kt` | entri PRD-01 + header dokumen G2-I |
| `app/src/main/java/com/harimu/app/MainActivity.kt` | import + `NotesTodosRoute` + pemetaan rute + composable |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | "201 tools"→"202 tools" |
| `app/src/main/res/values/strings.xml` | `group_productivity` + 28 kunci `notes_*` |
| `app/src/main/res/values-en/strings.xml` | sama, EN |
| `app/src/test/java/com/harimu/app/ToolRegistryTest.kt` | count-lock 201→202 + `expectedIds` PRD-01 |
| `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/MediaEngineTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt` | count-lock + sections 7→8 |
| `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt` | komentar count |
| `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt` | PRD-01 di daftar opt-out |
| `app/src/test/java/com/harimu/app/ConverterAndRegistryTest.kt` | nama test (iterasi grup sudah dinamis) |
| `02-KATALOG-FITUR.md` | §8 Produktivitas + PRD-01 + total 201→202 |
| `SKILL.md` | frontmatter + §1 (8 grup, 202 entri) |
| `docs/DESIGN-SYSTEM.md` | 6 situs 201→202, 7→8 ToolGroup |
| `docs/DECISIONS.md` | butir 60 |

**Tidak disentuh:** Gelombang 3 (HELD), Flashcard + Keuangan Pribadi
(fase terpisah), `~/MEMORY.md`, CI (koordinator yang push + pantau),
gateway (`backend/ai-gateway/` — tanpa rute baru, vitest tetap 69).

## 9. Perbaikan saat implementasi (pra-push, tanpa CI)

### 9.1 Verifikasi `7.json` menangkap mismatch `detail` NOT NULL

Script verifikasi §6.2 membandingkan SQL `MIGRATION_6_7` dengan
`createSql` di `7.json`: migrasi menulis `` `detail` TEXT NOT NULL ``
sedangkan draf pertama `7.json` menulis `` `detail` TEXT `` (nullable).
Pemeriksaan sumber membuktikan **migrasi yang benar**: `TodoEntity.detail`
dideklarasi `val detail: String = ""` (non-null). Yang salah adalah
`7.json` — diperbaiki (field `notNull: true` + `createSql` NOT NULL),
lalu hash placeholder dihitung ulang. Tanpa verifikasi ini, validasi
skema Room pasca-migrasi di CI akan gagal (`Migration didn't properly
handle…`). Pelajaran yang dicatat: verifikasi skema harus membandingkan
tiga sumber (migrasi, entitas, JSON) — bukan dua.

### 9.2 FAB diganti tombol tambah lebar-penuh

Draf pertama layar memakai `FloatingActionButton` di dalam lambda
`content` scaffold — FAB menumpuk konten daftar (scaffold ini tidak
punya slot FAB). Diganti tombol tambah lebar-penuh di atas daftar
(`notes_add_button`), label mengikuti tab aktif. Sekalian dibersihkan:
import `kotlinx.coroutines.flow.first` yang tak terpakai, `!!` di
`onSave` (diganti `val current = editingNote`), parameter `isEnglish`
yang tak terpakai di kedua dialog, dan label tenggat kosong (kini hanya
dirender bila `dueAt != null`).

### 9.3 Verifikasi API silang menemukan 11 kesalahan panggil di test

Test ditulis dari ingatan atas API repository/worker — verifikasi silang
§6.2 terhadap sumber asli menemukan dan memperbaiki semuanya **sebelum**
selesai (tanpa CI):

1. `repository.notes()` / `repository.todos()` tidak ada — ditambah helper
   `suspend fun notes()/todos()` di repository (`observe…().first()`).
2. `repository.updateNote(id, …)` / `updateTodo(id, …)` tidak ada —
   repository memakai bentuk entitas (`updateNote(note)`,
   `updateTodo(todo)`); test diubah memakai `copy(…)`.
3. `repository.setNotePinned(…)` tidak ada — nama sebenarnya
   `toggleNotePin(…)`; test diubah.
4. `RecordingScheduler.schedule` 2-param tidak meng-override interface
   3-param (`nowMillis` default) — fake dilengkapi param ketiga.
5. `shouldNotify(done, remind, dueAt, storedDueAt)` tidak ada — fungsi
   sebenarnya `NotesReminderWorker.shouldNotify(todo, now)`; 5 test
   ditulis ulang dengan `TodoEntity` + kasus "tenggat di masa depan →
   false" menggantikan "tenggat berubah".
6. `NotesReminderWorker.KEY_DUE_AT` tidak ada — worker hanya membaca
   `KEY_TODO_ID` lalu baris DB; 3 pemakaian dihapus dari test.
7. `vm.toggleTodoDoneNow` tidak ada — nama sebenarnya
   `setTodoDoneNow`; test diubah.
8. `prd01.dedicatedScreen` tidak ada — properti sebenarnya
   `dedicatedRoute` (bukti: `GapWave2ScreensTest:56`); test diubah.
9. `posted.first().notification.extras` tidak ada —
   `getAllNotifications()` mengembalikan `List<Notification>` langsung
   (dibuktikan `javap` pada `shadows-framework-4.16.1.jar`); diubah
   menjadi `.extras`.
10. `notesDao().getAll()` / `todosDao().getAll()` tidak ada di DAO —
    migration test diubah memakai `count()`.
11. `detail = null` di 2 konstruksi `TodoEntity` test — `detail`
    non-null (`String = ""`); diubah menjadi `""`. (Juga semua pemanggilan
    `addTodo(…, null, …)` — detail null → `""`.)

### 9.4 ktlint — 34 pelanggaran di kode baru, diperbaiki sebelum selesai

Lint pertama pada 25 berkas: exit 1 (12 function-signature,
8 class-signature, 7 argument-list-wrapping, 3 statement-wrapping,
2 max-line-length, 1 unused-import, 1 spacing-between-declarations).
`ktlint --format` memperbaiki semuanya kecuali 1 baris panjang
(SQL INSERT legacy di `NotesRoomMigrationTest.kt:85`) yang dipecah manual.
Lint ulang setelah perbaikan §9.3: **exit 0** pada semua berkas yang
diubah. `bash scripts/check-secrets.sh`: **OK**.

## 10. Fix #1 — CI merah: `when` exhaustive di `DesignStatusAndCards.kt`

**Verdict CI (parent, dari log):** Unit Tests run 47635712523 FAILURE +
android-ci run 47635712607 FAILURE — keduanya gagal cepat di kompilasi
(~6 menit, 0 test jalan). Gateway SUCCESS, check-secrets OK. BUKAN flake.

**Log:** `g2i-job-146038269502.log:283` dan `:287` (log CI build `:342/:344`,
instrumented `:643/:644`):

```text
e: DesignStatusAndCards.kt:62:38 'when' expression must be exhaustive. Add the 'PRODUKTIVITAS' branch or an 'else' branch.
e: DesignStatusAndCards.kt:72:37 'when' expression must be exhaustive. Add the 'PRODUKTIVITAS' branch or an 'else' branch.
```

**Akar:** `app/src/main/java/com/harimu/app/core/design/DesignStatusAndCards.kt`
punya dua `when (this)` atas `ToolGroup` — `accentColor()` (:62) dan
`icon()` (:72) — hanya 7 grup lama, tanpa `else`, tanpa `PRODUKTIVITAS`.
Menambah nilai enum `ToolGroup.PRODUKTIVITAS` (G2-I) mematahkan
exhaustiveness. File ini TIDAK ada di manifest push G2-I — implementor
tidak menyentuhnya; klaimnya soal "`when (group)` punya `else`" merujuk
ke `when` lain (`MainActivity.kt:459`, sudah punya `else` — aman).

**Perbaikan (fix agent):**

1. `Tokens.kt:213-228` — token baru `HariMuColors.GroupProduktivitas =
   Color(0xFFF59E0B)` (Amber). Berbeda dari ketujuh aksen grup lain
   (Vermilion `#FF6B2C`, Rose `#F43F5E`, Violet `#8B5CF6`, Cyan `#06B6D4`,
   Red `#EF4444`, Emerald `#10B981`, Orange `#F97316`). TealEmerald
   `#00BFA5` sempat dipertimbangkan (warna identitas kedua) tapi ditolak:
   terjepit di antara Cyan Grup Image dan Emerald Grup Converter sehingga
   sulit dibedakan di grid 8 kartu grup. Amber yang sama sudah dipakai di
   `TimelineClipPalette`. Bukan hardcode di luar token.
2. `DesignStatusAndCards.kt:62` — cabang `ToolGroup.PRODUKTIVITAS ->
   HariMuColors.GroupProduktivitas` di `accentColor()`.
3. `DesignStatusAndCards.kt:72` — cabang `ToolGroup.PRODUKTIVITAS ->
   Icons.Filled.EditNote` di `icon()`. Ikon terbukti ada DUA cara:
   dipakai `PdfStudioScreen.kt:1447` (lolos kompilasi CI di head
   sebelumnya) DAN `EditNoteKt.class` ada di
   `material-icons-extended-release.aar` 1.7.8 (dicek `unzip -l`
   langsung dari Gradle cache). `EventNote` TIDAK dipakai — sama seperti
   G2-I, keberadaannya di AAR tidak terverifikasi.
4. `ToolRegistryTest.kt` — test baru `everyGroupHasDistinctAccentColorAndIcon`:
   semua `ToolGroup.entries` dipetakan ke `accentColor()` + `icon()`;
   menegaskan warna dan ikon tiap grup BERBEDA (menjaga agar perbaikan
   berikutnya tidak menambal dengan `else` yang mengembalikan warna/ikon
   grup lain) + `assertNotNull` per grup. `@Test` 923 → **924**.

**Sweep `when` exhaustive lain atas `ToolGroup` (seluruh repo, `main` +
`test`):** TIDAK ADA yang pecah selain dua di atas.
- `MainActivity.kt:459` `when (group)` — punya `else` → CatalogRoute. Aman.
- `CloudModels.kt:23` `when (this)` — atas `CloudProvider`, bukan ToolGroup.
- `DuplicateFinderScreen.kt:98` `when (groupName)` — atas String.
- `HomeScreen.kt:452` memakai `ToolGroup.entries.chunked(columns)` —
  PRODUKTIVITAS tampil otomatis.
- `ToolWorkspaceSections.kt` / `CatalogScreen.kt` — `when` atas
  readiness/spec/tool.id, bukan ToolGroup.
- Tidak ada `when` atas ToolGroup di `app/src/test`.

**Dokumen:** `docs/DESIGN-SYSTEM.md` — "7 Group Accents" → "8 Group
Accents" (:50), "7 Domain Cards" → "8 Domain Cards" (:179). Keduanya
kadaluwarsa sejak G2-I menambah grup ke-8.

**Validasi fix (fix agent, dari disk):** ktlint exit 0 pada berkas yang
diubah; `bash scripts/check-secrets.sh` OK; @Test 924; strings ID/EN
1507/1507 (tidak berubah — fix ini tidak menambah string). Kompilasi
lokal tidak dicoba (infra Gradle lokal rusak, preseden §6.3) — **CI
adalah verdict**.

## 11. Fix #2 — CI merah: `detail = null` di `NotesRoomMigrationTest.kt:139`

**Gejala (verifikasi parent dari log CI, BUKAN flake):** Unit Tests run
47636696766 FAILURE + android-ci run 47636696677 FAILURE. TOTAL=0
FAILURES=0 di keduanya — 0 test jalan karena `:app:compileDebugUnitTestKotlin`
FAILED. Satu-satunya error (identik di kedua log):
`e: NotesRoomMigrationTest.kt:139:54 Null cannot be a value of a non-null type 'String'.`
Berkas gagal adalah berkas G2-I asli, TIDAK disentuh fix #1. Delta fix #1
sendiri kompilasi bersih; main code kompilasi bersih (compileDebugKotlin
sukses, debug APK terbangun, instrumented success, gateway success).

**Penyebab:** `TodoEntity(title = "Migrasi todo", detail = null, ...)` —
`detail` non-null (`String = ""`, `NotesData.kt:49`), sementara penulis
test menganalogikan dengan `dueAt`/`completedAt` yang memang nullable
(`Long?`). **Koreksi atas klaim §9.3 butir 11:** laporan G2-I mengklaim
"`detail = null` di 2 konstruksi `TodoEntity` test — diubah menjadi `""`"
— ternyata konstruksi di migration test ini MASIH lolos dengan
`detail = null`. Hanya konstruksi di `NotesTodosTest` yang benar-benar
sudah diperbaiki. §9.3 butir 11 TIDAK akurat untuk berkas ini.

**Keputusan parent (sudah diputuskan, tidak dibuka lagi):** perbaiki
TEST-nya, jangan ubah entitas. Kontrak produksi SELURUHNYA non-null "":
`NotesRepository.kt:96`, `NotesTodosViewModel.kt:66` dan `:106`
(`detail: String = ""`). Menjadikan `detail` nullable akan melawan
kontrak ini dan memaksa ubahan 7.json + migrasi — TIDAK DIBENARKAN.

**Perbaikan:** `NotesRoomMigrationTest.kt:139` `detail = null` →
`detail = ""` (1 baris). **Sweep kedua berkas test G2-I** (`grep '= null'`
+ cocokkan tipe parameter di `NotesData.kt`): `dueAt = null`
(`NotesRoomMigrationTest.kt:139`, `NotesTodosTest.kt:292`) dan
`completedAt = null` (`NotesRoomMigrationTest.kt:140`,
`NotesTodosTest.kt:318`) semuanya LEGAL (`Long?`). Tidak ada
pemanggilan null-ke-non-null lain. Entitas, repository, ViewModel,
migrasi, dan 7.json TIDAK disentuh. Tidak ada test yang dilemahkan /
dihapus / di-@Ignore.

**Validasi fix (fix agent, dari disk):** ktlint exit 0 pada berkas yang
diubah; `bash scripts/check-secrets.sh` OK; @Test 924 (tidak berubah);
strings ID/EN 1507/1507 (tidak berubah — fix ini tidak menambah string).
Kompilasi lokal tidak dicoba (infra Gradle lokal rusak, preseden §6.3) —
**CI adalah verdict**.

## 12. Fix #3 — CI merah deterministik: rantai migrasi test berhenti di v6 (3 test) + ekspektasi cancel salah (1 test)

**Konteks CI (parent, dari log):** Unit Tests run 47638133059 FAILURE —
log `:817` TOTAL=924 FAILURES=4 ERRORS=0 SKIPPED=0; android-ci run
47638133098 FAILURE — log `:893` "924 tests completed, 4 failed". Set
gagal IDENTIK di kedua workflow — deterministik, bukan flake, jangan
re-run. **Fix ini TEST-ONLY (4 titik). Tidak ada indikasi perbaikan kode
produksi.**

**Penyebab 1–3 — rantai migrasi test tidak lengkap sampai v7:** log Unit
`:819/:833/:840`: `IllegalStateException: A migration from 4 to 7 was
required but not found` (JobCenterAndMigrationTest) dan `from 5 to 7`
(Phase13 + Phase7). Ketiga test membangun AppDatabase dengan rantai
migrasi parsial yang berhenti di v6 — sejak G2-I menaikkan DB ke v7, Room
menuntut jalur penuh sampai 7. Migrasi produksinya lengkap dan benar
(`AppDatabase.kt:159` sudah `.addMigrations(MIGRATION_4_5,
MIGRATION_5_6, MIGRATION_6_7)`); yang kurang hanya daftar di test.
Sweep `grep addMigrations` di seluruh `app/src/test`: tepat 4 situs —
ketiga ini + `NotesRoomMigrationTest.kt:117` yang sudah memakai
`MIGRATION_6_7` (dan lolos). Tidak ada rantai parsial lain.

**Perbaikan 1–3:**
- `JobCenterAndMigrationTest.kt:155`:
  `.addMigrations(MIGRATION_4_5, MIGRATION_5_6)` →
  `.addMigrations(MIGRATION_4_5, MIGRATION_5_6, MIGRATION_6_7)`.
- `Phase13RoomMigrationTest.kt:99`:
  `.addMigrations(MIGRATION_5_6)` →
  `.addMigrations(MIGRATION_5_6, MIGRATION_6_7)`.
- `Phase7RoomMigrationTest.kt:68`:
  `.addMigrations(MIGRATION_5_6)` →
  `.addMigrations(MIGRATION_5_6, MIGRATION_6_7)`.

**Kecocokan asersi setelah rantai lengkap (diperiksa, bukan diasumsikan):**
`MIGRATION_6_7` (`AppDatabase.kt:115-`) hanya menambah tabel `notes` +
`todos` beserta indeksnya sendiri (`index_notes_pinned_updatedAt`,
indeks `todos` di `NotesData.kt:20,42-43`) — tidak menyentuh tabel atau
indeks lain. JobCenter: asersi hanya baris history/job + upsert job baru
— tidak ada asersi daftar tabel/versi. Phase13
`migration5To6CreatesDeclaredIndices`: `indexNames` dipanggil per tabel
(`api_cache`, `provider_health`) — indeks notes/todos tidak masuk
hitungan. Phase7: preservasi baris legacy + DAO apiCache/providerHealth
— tidak tersentuh. Tidak ada asersi yang perlu dikoreksi; nama test
(`migration5To6…`) dibiarkan apa adanya (perubahan nama = churn tanpa
nilai; rantai kini 5→7, nama tetap menandai asal migrasi yang diuji).

**Penyebab 4 — ekspektasi test bertentangan dengan aturan produksi yang
terdokumentasi:** `NotesTodosTest.kt:207`
(`todo_addWithPastDueAndRemind_doesNotSchedule`, log Unit `:826/:830`):
test mengasert `assertTrue(scheduler.cancelled.isEmpty())` — SALAH
secara faktual. Bukti produksi: `NotesRepository.kt:141-149`
`syncReminder` — bila syarat pengingat tidak terpenuhi (termasuk `dueAt`
sudah lewat) jalurnya `else { scheduler.cancel(todoId) }`, dan `addTodo`
memanggil `syncReminder(id)` di `:114`. Dokumen kelas `:51-55`
menegaskan: "tenggat lewat membatalkan work unik terkait — tidak pernah
ada pengingat basi." Cancel memang dipanggil (ke work yang belum ada —
no-op yang terlihat di fake scheduler). Baris 206
(`scheduled.isEmpty()` LOLOS) sudah benar — tidak ada penjadwalan untuk
todo yang sudah lewat tenggat.

**Perbaikan 4:** `NotesTodosTest.kt:203-211` — tangkap `id` yang
dikembalikan `addTodo`, ganti `assertTrue(scheduler.cancelled.isEmpty())`
menjadi `assertEquals(listOf(id), scheduler.cancelled)` + komentar yang
merujuk `syncReminder` cabang else. Bentuk asersi ini identik dengan tiga
test saudara yang sudah benar (`todo_toggleDone…` `:176`,
`todo_deleteCancelsReminder` `:189`, `todo_updateToNoReminder_cancels`
`:222`). Ini preseden "koreksi ekspektasi test yang terbukti salah secara
faktual dengan bukti kode" — BUKAN pelemahan (aturan CI-fix HariMu).
Tidak ada asersi yang dihapus tanpa pengganti; tidak ada test yang
dilemahkan / dihapus / di-@Ignore.

**Penutupan risiko 7.json (terverifikasi parent dari log fix #2):**
`NotesRoomMigrationTest` (migrasi 6→7) LOLOS di kedua workflow fix #2 —
0 baris FAILED; 0 penyebutan identityHash/schema-mismatch di kedua log.
`identityHash` placeholder di `7.json` TIDAK menimbulkan kegagalan apa
pun — risiko §6.2/§7 **TERTUTUP**. Fix #3 tidak menyentuh `7.json`,
entitas, repository, ViewModel, atau migrasi produksi.

**Validasi fix (fix agent, dari disk):** ktlint exit 0 pada 4 berkas yang
diubah; `bash scripts/check-secrets.sh` OK; @Test 924 (tidak berubah);
strings ID/EN 1507/1507 (tidak berubah — fix ini tidak menambah string).
Kompilasi lokal tidak dicoba (infra Gradle lokal rusak, preseden §6.3) —
**CI adalah verdict**.

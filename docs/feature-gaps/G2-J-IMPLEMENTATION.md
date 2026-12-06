# G2-J — Flashcard + Belajar Bahasa (S-6): BEL-01 "Flashcard" — GRUP BARU "Belajar"

> Item **sisa Gelombang 2** setelah G2-I (Gelombang 2 kini lengkap: G1-A, G1-B,
> G2-A…G2-J). Implementasi selesai di disk 2026-12-06 ~19:00 WIB.
> **BELUM push** — koordinator memverifikasi + push. **BELUM ada verdict CI.**

## 1. Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 202 tool | **203 tool** |
| Grup | 8 | **9** (BELAJAR baru, 1 tool) |
| Implementasi unik | 191 | **192** |
| @Test unit | 924 | **961** (+37) |
| strings ID / EN | 1507 / 1507 | **1551 / 1551** (+44, paritas persis) |
| Gateway vitest | 69 | **69** (tidak berubah — tanpa rute gateway) |
| Dependensi baru | — | **0** (Room sudah ada) |

Tool baru **BEL-01 "Flashcard"**: deck flashcard dengan algoritma
pengulangan berjeda **SM-2** + **impor/ekspor CSV Anki** (Q&A Basic dan
cloze), tersimpan **100% lokal** (Room v8) — tanpa akun, tanpa kunci,
tanpa jaringan wajib. Satu tool dengan layar tiga mode (daftar deck /
isi deck / sesi belajar), bukan dua tool: sesi belajar mengambil kartu
yang jatuh tempo dengan yang tersulit dulu.

Keputusan owner yang membuka fase ini (2026-12-06 10:15 WIB): **BUAT GRUP
BARU (Produktivitas / Belajar / Keuangan)** — menjawab pertanyaan F3-G-01
yang tertunda sejak 5 Des dan **MENGESAMPINGKAN catatan Fase 4 yang melarang
grup baru**. Keuangan Pribadi (Keuangan) adalah fase TERPISAH sesudah ini
— tidak dikerjakan di sini.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan gap §S-6 (baris 132-135) meminta: deck flashcard + algoritma SM-2
+ impor/ekspor Anki CSV yang layak dibangun on-device; teks sumber bisa
datang dari OCR (PDF-15) / kamus (CORE-14) yang sudah ada — sambungkan
bila murah; tutor percakapan AI (skill language-learning) butuh LLM/gateway
— jadikan fase kedua, bukan inti; usaha sedang (deck + SM-2 + UI belajar;
impor Anki CSV gratis dari skill).

Yang dibangun persis itu, dengan tiga perbedaan yang dicatat:

1. **Satu tool, bukan deck-per-tool.** BEL-01 adalah satu `DedicatedTool`
   dengan layar tiga mode, bukan satu tool per deck. Alasannya: satu mesin
   data (Room v8), satu algoritma SM-2, satu titik masuk katalog —
   konsisten dengan pola satu-tool-satu-layar (PRD-01) dan menjaga registry
   tetap +1.
2. **Tautan OCR/kamus TIDAK dikerjakan.** Mengambil teks dari PDF-15 /
   CORE-14 ke kartu butuh alur lintas-tool (navigasi + passing data +
   pemilihan teks) yang menambah permukaan dan risiko regresi di fase ini.
   Dicatat sebagai tindak lanjut di §7, bukan dipaksakan.
3. **Tutor percakapan AI TIDAK dibangun.** Sesuai brief ("fase kedua,
   bukan inti") — tidak ada rute gateway baru, tidak ada panggilan LLM,
   tidak ada kode tutor. Skill `language-learning` tidak dibaca penuh /
   tidak dijadikan dasar implementasi; hanya dicatat sebagai referensi
   fase kedua.

## 3. GATE LISENSI — lokal, tanpa provider

Tidak ada gate lisensi yang perlu diputuskan: **tidak ada provider, tidak
ada API pihak ketiga, tidak ada library baru**. Semua yang dipakai sudah ada
di katalog dan sudah terverifikasi lisensinya di fase-fase sebelumnya:

- Room 2.7.0 (Apache-2.0) — sudah dideklarasi di
  `gradle/libs.versions.toml`, sudah dipakai sejak Fase 7.
- Algoritma SM-2 (SuperMemo 2, Wozniak 1987) — algoritma publik, bukan
  library; diimplementasikan murni dari rumusnya di `FlashcardsSm2.kt`.
- Format CSV Anki (titik-koma, field dikutip, header `Front;Back` /
  `Text;Extra`, sintaks cloze `{{c1::...}}`) — format dari skill
  `flashcard-forge` (MIT, Denis Voronin),
  `references/anki-import.md`, diverifikasi dari file skill; parser dan
  builder ditulis sendiri (bukan salinan `scripts/flashcard_forge.py` —
  skill itu alat Python, bukan library).
- Ikon `Icons.Filled.Style` (tool) dan `Icons.Filled.School` (grup) —
  keduanya **terbukti ada** di `material-icons-extended-release.aar`
  1.7.8 (dicek `unzip -l classes.jar` langsung dari Gradle cache:
  `filled/StyleKt.class` dan `filled/SchoolKt.class` ada).

## 4. Sudah ada vs benar-benar baru (bukti kode)

**S-6 BENAR-BENAR baru — tidak ada yang sudah jadi.** Grep
`flashcard|deck|sm-2|sm2|spaced` di `app/src/main` sebelum implementasi
hanya menemukan "deck" di konteks lain (mis. `CardDeck` di UI yang tidak
berhubungan) — tanpa entitas, tanpa DAO, tanpa layar, tanpa algoritma:

- `ToolGroup` hanya punya 8 entri (termasuk `PRODUKTIVITAS` dari G2-I) —
  `ToolModels.kt:23`.
- `AppDatabase` v7 dengan 10 entitas; tidak ada tabel
  `flashcard_decks`/`flashcards`.
- Pola yang **dipakai ulang** (bukan dibangun baru): `DedicatedTool`
  (G2-E CORE-28, G2-I PRD-01), `UtilityScreenScaffold` +
  `UtilitySectionCard` (`DuplicateFinderScreen.kt`, `NotesTodosScreen.kt`),
  pola test migrasi `NotesRoomMigrationTest.kt`, pola repository +
  `suspend fun …Now()` + pembungkus `viewModelScope`
  (`NotesTodosViewModel.kt`), share berkas via `FileStorageManager`
  (`buildShareIntent` / `contentUriForFile` + FileProvider `cache-path`).

## 5. Yang dikerjakan

### 5.1 Data lokal — Room v8 (`core/flashcards/` + `core/data/AppDatabase.kt`)

- `FlashcardsData.kt` (132 baris): `FlashcardDeckEntity` (id, name,
  description, createdAt, updatedAt; indeks
  `index_flashcard_decks_updatedAt`) + `FlashcardEntity` (id, deckId,
  front, back, cloze nullable, easeFactor REAL default 2.5,
  intervalDays 0, repetitions 0, dueAt, lastReviewedAt nullable,
  createdAt, updatedAt; indeks `index_flashcards_deckId_dueAt`,
  `index_flashcards_dueAt`) + `FlashcardDecksDao` / `FlashcardsDao`
  (observe Flow terurut, getById, insert/insertAll, update, deleteById,
  deleteByDeckId, countByDeck, countDue, countByFront; `observeDue`
  mengurutkan `dueAt ASC, easeFactor ASC` — kartu yang paling lama jatuh
  tempo dulu, lalu yang tersulit dulu).
- `AppDatabase.kt`: version 7→8, 10→12 entitas, `MIGRATION_7_8` aditif
  (2 tabel + 3 indeks, tanpa perubahan 10 tabel lama), `addMigrations`
  ditambah `MIGRATION_7_8`. **Tanpa foreign key** (mengikuti G2-I):
  hapus deck menghapus kartunya di repository lewat `withTransaction`
  (room-ktx, pola `WorkspaceRepository`).
- `FlashcardsSm2.kt` (86 baris): SM-2 murni + helper cloze.
  `sm2Review` — q<3: repetitions 0 + interval 1 hari; q>=3: interval 1
  (review pertama), 6 (kedua), lalu interval sebelumnya × easeFactor
  (dibulatkan, minimal 1 hari); EF lantai 1.3. Pemetaan tombol
  (didokumentasikan di file): Lagi=2, Sulit=3, Bagus=4, Mudah=5; kualitas
  0/1 tidak diekspos di UI. `isClozeText` / `stripClozeMarkup` /
  `firstClozeAnswer` untuk `{{cN::jawaban}}` dan
  `{{cN::jawaban::petunjuk}}`.
- `FlashcardsAnkiCsv.kt` (151 baris): parser CSV titik-koma dikutip
  (state machine: `""` di dalam kutip, `;`/newline di dalam kutip, `\r\n`,
  BOM) + builder Basic/Cloze. Aturan impor: header `Front;Back` /
  `Text;Extra` dilewati (tanpa peduli huruf besar); baris kosong, baris
  < 2 kolom, dan depan kosong dilewati dan dihitung; duplikat dalam satu
  berkas (depan sama persis) hanya diambil yang pertama; kolom ke-3+
  diabaikan (tag Anki); kartu cloze dikenali dari markup `{{cN::...}}`
  di kolom pertama — berlaku juga untuk baris Basic yang depannya
  mengandung cloze.
- `FlashcardsRepository.kt` (204 baris): repository + aturan yang
  ditegakkan di sini (bukan di layar): nama deck / depan kartu tidak
  boleh kosong; kartu cloze wajib mengandung markup `{{cN::...}}`;
  kartu hanya ke deck yang ada; hapus deck = hapus kartunya (transaksi);
  `reviewCard` menerapkan SM-2 dan mengembalikan kartu yang diperbarui
  (null bila kartu hilang); `importCsv` — dedup terhadap isi deck,
  dibatasi 500 kartu/panggilan (skill anki-import: impor berkelompok
  200–500), mengembalikan `ImportResult(added, skippedDuplicate,
  skippedEmpty)`; `exportCsvFiles` — satu berkas per jenis catatan yang
  ada (`<deck>_basic.csv` dan/atau `<deck>_cloze.csv`), karena Basic dan
  Cloze adalah jenis catatan Anki yang berbeda dan tidak boleh dicampur
  dalam satu berkas; deck kosong → daftar kosong.

### 5.2 UI (`feature/studios/FlashcardsScreen.kt` 726 baris + `FlashcardsViewModel.kt` 153 baris)

- ViewModel: deck diamati dari Room via `stateIn(WhileSubscribed(5_000))`;
  kartu per deck lewat `cardsFlow(deckId)`; `suspend fun …Now()` untuk
  test (pola `NotesTodosViewModel`) + pembungkus `viewModelScope` untuk
  layar (error → `UiState.errorMessage`, info → `UiState.infoMessage`).
- Layar: tiga mode dalam satu layar — daftar deck (jumlah kartu + jumlah
  jatuh tempo per deck, dihitung di `LaunchedEffect`), isi deck (daftar
  kartu + tombol Belajar/Impor/Ekspor + ubah/hapus deck), dan sesi belajar
  (kartu jatuh tempo yang tersulit dulu; kartu cloze menampilkan jawaban
  sebagai `________` sebelum dibuka; 4 tombol nilai Lagi/Sulit/Bagus/Mudah;
  layar selesai menampilkan jumlah benar). Dialog tambah/ubah deck dan
  kartu (field cloze opsional + contoh `{{c1::Paris}}`; bila hanya cloze
  yang diisi, depan otomatis diisi teks cloze); dialog konfirmasi hapus
  deck (menyebut kartunya ikut terhapus) dan kartu; dialog impor (tempel
  teks CSV + pilih berkas via SAF `OpenDocument`, isi berkas dimuat ke
  field teks agar pengguna bisa memeriksa sebelum mengimpor; hasil impor
  dilaporkan jujur "N ditambahkan, M duplikat dilewati, K baris dilewati");
  ekspor menulis berkas ke `cacheDir/flashcards/` lalu membagikan lewat
  share sheet (`ACTION_SEND` satu berkas, `ACTION_SEND_MULTIPLE` dua
  berkas, URI FileProvider `cache-path`).
- Navigasi: `FlashcardsRoute` serializable + pemetaan
  `DedicatedScreenRoute.FLASHCARDS` + composable
  `FlashcardsScreen(container, settings.isEnglish) { popBackStack() }`
  (`MainActivity.kt`). Grup tampil otomatis di Home/Katalog/Favorit via
  `ToolGroup.entries`; `when (group)` di `MainActivity:459` punya `else` →
  grup baru jatuh ke `CatalogRoute(group.name)` tanpa studio khusus.

### 5.3 Count-lock (202→203, 8→9 grup) — dikerjakan DI DEPAN (pelajaran G2-I fix #1)

| Berkas | Perubahan |
|---|---|
| `ToolRegistryTest.kt` | nama test + assert 202→203 (3 assert), `BELAJAR` = 1, `expectedIds` + `"BEL-01"` |
| `VideoForgeBatch2AndEditorTest.kt:140`, `NusantaraPhase2Test.kt:271`, `AudioForgeBatch1Test.kt:90`, `AudioForgeBatch2Test.kt:90`, `MediaEngineTest.kt:416`, `VideoForgeBatch1Test.kt:193` | `assertEquals(202, …)` → 203 |
| `HomeCatalogDiscoveryTest.kt` | 202→203 (2 assert), `sections.size` 8→9, komentar + teks "202"→"203" (teks dihitung dinamis dari subtitle "203 tools") |
| `VideoToolbarAndTimelineTest.kt:100` | komentar "(202 tool)"→"(203 tool)" |
| `ComponentPreviews.kt:117` | subtitle preview "202 tools"→"203 tools" |
| `SecurityConsentPolicyTest.kt` | `"BEL-01"` masuk daftar opt-out (lokal, tanpa data keluar) |
| `Tokens.kt` + `DesignStatusAndCards.kt` | token baru `HariMuColors.GroupBelajar = #3B82F6` (Biru) + cabang `BELAJAR` di `accentColor()` (`GroupBelajar`) dan `icon()` (`Icons.Filled.School`) — **dikerjakan di fase ini, bukan setelah CI merah** (pelajaran G2-I fix #1). Test `everyGroupHasDistinctAccentColorAndIcon` sudah iterasi dinamis atas `ToolGroup.entries` — tanpa perubahan, akan menguji 9 grup. |
| `JobCenterAndMigrationTest.kt:155`, `Phase7RoomMigrationTest.kt:68`, `Phase13RoomMigrationTest.kt:99`, `NotesRoomMigrationTest.kt:117` | rantai `addMigrations` dilengkapi `MIGRATION_7_8` (pelajaran G2-I fix #3 — semua situs yang membangun AppDatabase dengan migrasi parsial harus sampai v8) |

### 5.4 Dokumen

- `02-KATALOG-FITUR.md`: §9 Belajar baru + baris BEL-01 + Ringkasan
  beban (Belajar 1, Total **203** — 192 unik; 11 alias).
- `SKILL.md`: frontmatter 202→203, §1 (9 grup, 203 entri, Belajar 1).
- `docs/DESIGN-SYSTEM.md`: 3 situs 8→9 Group Accents/Domain Cards,
  202→203 tool.
- `docs/DECISIONS.md`: butir **61**.
- Laporan ini: `docs/feature-gaps/G2-J-IMPLEMENTATION.md`.

## 6. Validasi

### 6.1 Test baru (37)

| Berkas | @Test | Isi |
|---|---|---|
| `FlashcardsTest.kt` | 34 | 8 SM-2 murni (interval 1→6→15, EF 2.5→2.6/2.36/2.18, lantai 1.3, kualitas di luar 0..5 melempar), 1 cloze helper (deteksi + strip + jawaban pertama), 7 parser/builder CSV (Basic + header, cloze, `;`/newline dalam kutip, baris pendek + depan kosong, dedup dalam berkas, round-trip, builder pisah Basic/Cloze), 15 repository (CRUD deck/kartu, validasi nama/depan/cloze/deck-hilang, hapus deck hapus kartu, review terapkan SM-2 + kartu hilang null, due terurut tersulit dulu + yang akan datang dikecualikan, impor + hitung lewati, impor cloze, impor >500 melempar, ekspor pisah 2 berkas, ekspor deck kosong), 2 ViewModel (`…Now()` + nama kosong melempar), 1 registrasi BEL-01 (grup, rute, tanpa consent, tanpa jaringan) |
| `FlashcardsRoomMigrationTest.kt` | 3 | migrasi 7→8 (indeks baru + data legacy `history`/`notes` utuh + DAO baru bisa dipakai), `8.json` cocok (versi 8, 12 entitas, field + indeks deck/kartu), fresh v8 in-memory |
| **Total** | **37** | @Test 924 → **961** (dihitung dari disk: `grep -rho '@Test' app/src/test --include='*.kt' \| wc -l`) |

Strings: ID **1551** / EN **1551** — paritas persis (hitung atribut
`name="..."` unik, bukan `grep -c "<string "`). 44 kunci baru:
`group_belajar` + 43 `flashcards_*` (semuanya terpakai di kode — dicek
script: 42 dipakai langsung di berkas flashcards/layar, `group_belajar`
dipakai `ToolModels.kt`, `flashcards_delete_deck` dipakai tombol hapus
di daftar deck).

### 6.2 Bukti `8.json` + verifikasi API silang (bukan sekadar klaim)

- **Kompilasi Gradle lokal TIDAK dicoba** (infra Gradle lokal rusak —
  preseden G2-I §6.3; dua percobaan G2-I sama-sama gagal Connection reset
  saat unduh plugin AGP via proxy MITM, sebelum kompilasi Kotlin dimulai).
  **CI adalah verdict** (koordinator push + pantau).
- **`8.json` ditulis tangan** dari `7.json` + definisi entitas (generator
  `/tmp/gen8.py`, tidak disimpan di repo), lalu **diverifikasi script
  Python terhadap sumber Kotlin** (`/tmp/verify8.py`, tidak disimpan
  persisten — dijalankan inline, hasilnya di bawah):
  - 5 pernyataan SQL `MIGRATION_7_8` == `createSql` + indeks di `8.json`;
  - field `flashcard_decks` (5 kolom) + `flashcards` (12 kolom) ==
    deklarasi `FlashcardDeckEntity`/`FlashcardEntity` (nama, affinity,
    nullability — `cloze` dan `lastReviewedAt` nullable, sisanya non-null);
  - indeks == anotasi `@Entity(indices = …)` (termasuk konvensi nama
    `index_<tabel>_<kolom>_<kolom>`).
  - `identityHash` di `8.json` adalah **placeholder deterministik**
    (SHA-1 atas serialisasi database tanpa hash/setupQueries — metode
    yang sama dengan G2-I; 4 hipotesis replikasi algoritma Room 2.7.0
    sudah diuji G2-I pada `6.json` dan tidak ada yang cocok dengan hash
    asli, jadi hash Room tidak dapat direproduksi dari luar). Annotation
    processor Room **menimpa file ini** saat kompilasi CI; test migrasi
    tidak mengasert hash; validasi runtime Room memakai hash dari kode
    yang digenerate, bukan dari file ini. Dicatat jujur di sini agar
    koordinator tahu file ini akan berubah di kompilasi CI pertama.
  - Verifikasi ini juga menangkap dan memperbaiki 2 bug script-nya
    sendiri (regex berhenti di `)`/`]` bersarang) — bukan bug produk:
    hasil akhirnya `ALL 8.json CHECKS PASSED`.
- **Verifikasi API silang** (script Python `/tmp/verify_api_g2j.py`):
  semua pemanggilan `repository.*` / `viewModel.*` /
  `flashcardsDao().*` / `flashcardDecksDao().*` di kedua file test
  dicocokkan dengan metode yang ada di sumber + semua
  `R.string.flashcards_*`/`group_belajar` dicocokkan dengan
  `strings.xml` ID/EN + semua fungsi top-level flashcard dicocokkan
  dengan definisinya: **OK, 0 masalah** — tidak ada kesalahan panggil
  yang perlu diperbaiki (berbeda dengan G2-I §9.3 yang menemukan 11).
  Verifikasi ini juga menemukan 2 kunci strings yang didefinisikan
  tetapi belum dipakai (`flashcards_delete_deck`, `group_belajar`) —
  yang pertama diperbaiki dengan memakainya di tombol hapus daftar deck,
  yang kedua ternyata dipakai `ToolModels.kt` (di luar cakupan script).
- **Ikon diverifikasi dua cara:** `Icons.Filled.Style` dan
  `Icons.Filled.School` ada sebagai `filled/StyleKt.class` dan
  `filled/SchoolKt.class` di `classes.jar` dalam
  `material-icons-extended-release.aar` 1.7.8 (Gradle cache lokal).

### 6.3 ktlint + check-secrets

- Lint pertama pada 30 berkas yang diubah: **exit 1, 115 pelanggaran**
  (function-signature 46, argument-list-wrapping 26, statement-wrapping
  12, function-literal 8, max-line-length 6, class-signature 5, wrapping 4,
  binary-expression-wrapping 3, condition-wrapping 2, import-ordering 2,
  no-unused-imports 1). `ktlint --format` memperbaiki semuanya;
  **lint ulang: exit 0** pada semua berkas yang diubah.
- `bash scripts/check-secrets.sh`: **OK** (tidak ada pola secret / bypass /
  host terlarang / cleartext).

## 7. Batas & risiko — jujur

- **Tanpa verifikasi runtime di device/emulator.** Tidak ada `/dev/kvm`,
  Gradle lokal mati (lihat §6.2). Layar, sesi belajar, impor/ekspor CSV
  belum pernah dilihat/dijalankan di perangkat nyata.
- **Tanpa tutor percakapan AI.** Sesuai brief (fase kedua). Pengguna yang
  mengharapkan "belajar bahasa dengan AI" hanya mendapat flashcard.
- **Tanpa tautan OCR/kamus.** Kartu dibuat manual atau dari CSV — tidak
  ada tombol "buat kartu dari kamus/OCR". Tindak lanjut, bukan dipaksakan.
- **Tanpa pengingat belajar.** Tidak ada alarm/notifikasi saat kartu jatuh
  tempo — pengguna harus membuka deck dan melihat jumlah jatuh tempo.
- **Tanpa widget.** Tindak lanjut (Glance sudah ada dari G2-C).
- **Tanpa sinkronisasi.** Data hanya di `harimu.db` perangkat; ganti
  perangkat = hilang (kecuali Workspace Backup, yang tidak mencakup tabel
  flashcard — backup tidak diperluas di fase ini).
- **Impor dibatasi 500 kartu/panggilan.** Berkas lebih besar ditolak
  dengan pesan jelas (bukan diam-diam dipotong) — pengguna bisa membagi
  berkasnya. Batas ini mengikuti panduan skill anki-import (kelompok
  200–500).
- **Ekspor deck campuran menghasilkan 2 berkas.** Anki tidak bisa
  mengimpor Basic dan Cloze dari satu berkas (jenis catatan berbeda) —
  pengguna mengimpor kedua berkas secara terpisah. Dicatat di layar?
  Tidak — hanya di laporan ini dan di KDoc `exportCsvFiles`. (Risiko
  kecil: pengguna mungkin bingung kenapa ada dua berkas.)
- **`8.json` akan berubah di CI** (identityHash placeholder, §6.2) —
  perubahan itu diharapkan dan bukan regresi.
- **Risiko tipe residual:** kompilasi penuh belum pernah jalan lokal
  (§6.2). Yang sudah diverifikasi: sintaks (ktlint, §9.4), semua nama
  metode/properti/kunci strings (verifikasi silang §6.2), SQL migrasi
  (verifikasi §6.2), ikon (AAR), dan pola API yang sama dengan kode yang
  sudah hijau di CI (DedicatedTool, scaffold, Room, FileProvider). Sisa
  risiko adalah kesalahan tipe yang hanya compiler yang menangkap (mis.
  overload Compose yang ambigu) — CI yang akan memastikannya.

## 8. Berkas diubah

Baru (10, termasuk laporan ini):

| Berkas | Baris |
|---|---|
| `app/src/main/java/com/harimu/app/core/flashcards/FlashcardsData.kt` | 132 |
| `app/src/main/java/com/harimu/app/core/flashcards/FlashcardsSm2.kt` | 86 |
| `app/src/main/java/com/harimu/app/core/flashcards/FlashcardsAnkiCsv.kt` | 151 |
| `app/src/main/java/com/harimu/app/core/flashcards/FlashcardsRepository.kt` | 204 |
| `app/src/main/java/com/harimu/app/feature/studios/FlashcardsViewModel.kt` | 153 |
| `app/src/main/java/com/harimu/app/feature/studios/FlashcardsScreen.kt` | 726 |
| `app/src/test/java/com/harimu/app/FlashcardsTest.kt` | 425 |
| `app/src/test/java/com/harimu/app/FlashcardsRoomMigrationTest.kt` | 268 |
| `app/schemas/com.harimu.app.core.data.AppDatabase/8.json` | 915 |
| `docs/feature-gaps/G2-J-IMPLEMENTATION.md` | (laporan ini) |

Diubah (main + test + dokumen):

| Berkas | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/toolapi/ToolModels.kt` | entri enum `BELAJAR` + rute `FLASHCARDS` |
| `app/src/main/java/com/harimu/app/core/data/AppDatabase.kt` | version 7→8, entitas + DAO baru, `MIGRATION_7_8` |
| `app/src/main/java/com/harimu/app/HariMuApp.kt` | `container.flashcards` (lazy) + import |
| `app/src/main/java/com/harimu/app/feature/tools/GapWave2Tools.kt` | entri BEL-01 + header dokumen G2-J |
| `app/src/main/java/com/harimu/app/MainActivity.kt` | import + `FlashcardsRoute` + pemetaan rute + composable |
| `app/src/main/java/com/harimu/app/core/design/Tokens.kt` | token `GroupBelajar` |
| `app/src/main/java/com/harimu/app/core/design/DesignStatusAndCards.kt` | cabang `BELAJAR` di `accentColor()` + `icon()` + import `School` |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | "202 tools"→"203 tools" |
| `app/src/main/res/values/strings.xml` | `group_belajar` + 43 kunci `flashcards_*` |
| `app/src/main/res/values-en/strings.xml` | sama, EN |
| `app/src/test/java/com/harimu/app/ToolRegistryTest.kt` | count-lock 202→203 + `expectedIds` BEL-01 |
| `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/MediaEngineTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt` | count-lock + sections 8→9 |
| `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt` | komentar count |
| `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt` | BEL-01 di daftar opt-out |
| `app/src/test/java/com/harimu/app/JobCenterAndMigrationTest.kt` | rantai migrasi + `MIGRATION_7_8` |
| `app/src/test/java/com/harimu/app/Phase7RoomMigrationTest.kt` | rantai migrasi + `MIGRATION_7_8` |
| `app/src/test/java/com/harimu/app/Phase13RoomMigrationTest.kt` | rantai migrasi + `MIGRATION_7_8` |
| `app/src/test/java/com/harimu/app/NotesRoomMigrationTest.kt` | rantai migrasi + `MIGRATION_7_8` |
| `02-KATALOG-FITUR.md` | §9 Belajar + BEL-01 + total 202→203 |
| `SKILL.md` | frontmatter + §1 (9 grup, 203 entri) |
| `docs/DESIGN-SYSTEM.md` | 3 situs 8→9 grup, 202→203 tool |
| `docs/DECISIONS.md` | butir 61 |

**Tidak disentuh:** Gelombang 3 (HELD), Keuangan Pribadi (fase terpisah),
`~/MEMORY.md`, CI (koordinator yang push + pantau), gateway
(`backend/ai-gateway/` — tanpa rute baru, vitest tetap 69).

## 9. Perbaikan saat implementasi (pra-push, tanpa CI)

### 9.1 `deleteDeck`: `runInTransaction` → `withTransaction`

Draf pertama repository memakai `database.runInTransaction { … }` untuk
menghapus kartu + deck — **tidak bisa dikompilasi**: lambda
`runInTransaction` adalah `Runnable` biasa, sedangkan pemanggilan DAO di
dalamnya adalah `suspend`. Diganti `database.withTransaction { … }`
(room-ktx, sudah menjadi dependensi; pola yang sama dipakai
`WorkspaceRepository.kt:78`). Tertangkap saat menulis kode, sebelum test
apa pun — bukan dari CI.

### 9.2 Dialog kartu: depan yang diketik tidak lagi ditimpa cloze

Draf pertama `CardDialog.onSave` mengganti `front` dengan teks cloze
bila cloze terisi — isian field Depan pengguna hilang diam-diam bila
kedua field terisi. Diubah: depan = yang diketik (bila kosong dan cloze
terisi, depan diisi teks cloze); KDoc `FlashcardEntity` diperbarui
(depan pada kartu cloze boleh berupa label pendek; layar belajar selalu
memakai `cloze`, bukan `front`).

### 9.3 Kunci strings tak terpakai → dipakai

Verifikasi API silang (§6.2) menemukan `flashcards_delete_deck`
didefinisikan tetapi belum dipakai (tombol hapus daftar deck memakai
`action_delete` generik). Diperbaiki: tombol hapus deck memakai kunci
spesifik itu. (`group_belajar` yang juga dilaporkan ternyata dipakai
`ToolModels.kt` — di luar cakupan script, bukan masalah.)

### 9.4 ktlint — 115 pelanggaran di kode baru, diperbaiki sebelum selesai

Lint pertama pada 30 berkas: exit 1 (46 function-signature, 26
argument-list-wrapping, 12 statement-wrapping, 8 function-literal, 6
max-line-length, 5 class-signature, 4 wrapping, 3
binary-expression-wrapping, 2 condition-wrapping, 2 import-ordering, 1
unused-import — `IconButton` di `FlashcardsScreen.kt`).
`ktlint --format` memperbaiki semuanya; lint ulang: **exit 0**.
`bash scripts/check-secrets.sh`: **OK**.

### 9.5 Penulisan berkas test terpotong dua kali — diperbaiki, diverifikasi

Dua penulisan berkas test terpotong di tengah (alat tulis memotong konten
panjang dan penanda `...[truncated …]` ikut tertulis ke berkas).
Diperbaiki dengan memotong berkas di penanda lalu menulis ulang sisanya
dalam potongan kecil; verifikasi akhir: 0 kemunculan `truncated` di kedua
berkas test dan @Test terhitung 34 di `FlashcardsTest.kt` (bukan 31 yang
sempat saya catat dari rencana — 3 test cloze yang direncanakan
digabungkan menjadi 1 test, sementara 2 test repository tambahan
tertulis; angka 34 adalah hitungan dari disk).

### 9.6 Script verifikasi menangkap bug-nya sendiri

Script verifikasi `8.json` gagal dua kali bukan karena produk, melainkan
karena regex script berhenti di `)`/`]` bersarang (`@PrimaryKey(...)` di
badan data class, `["updatedAt"]` di anotasi `@Entity`). Diperbaiki
dengan penghitung kedalaman kurung; hasil akhir `ALL 8.json CHECKS
PASSED`. Pelajaran yang dicatat: verifikasi skema harus mem-parse
struktur, bukan regex dangkal.

## 10. Fix #1 — CI MERAH TOTAL=961 FAILURES=2 (test-only, 2 titik)

### 10.1 Verdict CI (bukti log)

- Unit Tests run 47648082407 FAILURE — log
  `g2j-unit-Android-unit-tests-(JVM)-log.txt:2911`
  `TOTAL=961 FAILURES=2 ERRORS=0 SKIPPED=0`; BUILD FAILED 24m 34s
  (:2874).
- android-ci run 47648082389 FAILURE — job build: ktlint ✓,
  check-secrets ✓, debug APK BUILD SUCCESSFUL 3m 25s, lalu Run unit
  tests FAILURE; log build :1736 `961 tests completed, 2 failed`; :1750
  BUILD FAILED 26m 58s. Instrumented success, gateway vitest 69/69.
- Kumpulan kegagalan IDENTIK di kedua run → deterministik, bukan flake.
- Risiko `8.json` identityHash: **TERTUTUP** — 0 penyebutan di kedua
  log; migrasi v7→v8 lolos (kegagalan bukan migrasi).

### 10.2 Kegagalan 1 — `FlashcardsTest.kt:168` (test salah, produksi benar)

- Bukti: log unit :530 `FlashcardsTest >
  csv_clozeHeaderProducesClozeCards FAILED`; laporan HTML
  `ComparisonFailure: expected:<...Prancis adalah Paris[.]> but
  was:<...Prancis adalah Paris[]>`.
- Input test :165 adalah `Ibu kota Prancis adalah {{c1::Paris}}`
  (TANPA titik di akhir); `stripClozeMarkup`
  (`FlashcardsSm2.kt:69-71`) hanya mengganti markup cloze dengan
  jawabannya — tidak menambah tanda baca — jadi hasil benar `…Paris`
  tanpa titik. Asersi :166 (size 1) dan :167 (field cloze) LOLOS.
- Perbaikan: hapus `.` dari string ekspektasi di :168; input dibiarkan
  apa adanya; **kode produksi tidak diubah**. Konsisten dengan test
  tetangga `cloze_detectsMarkupAndStripsIt` (input BERTITIK →
  titik dipertahankan).

### 10.3 Kegagalan 2 — `HariMuUiAndNavigationTest.kt:416` (helper scroll rapuh, bukan bug produksi)

- Bukti: log unit :2604 `HariMuUiAndNavigationTest >
  groupEntryKeepsRouteParameterAndBackReturnsHome FAILED`;
  `AssertionError: Expected group_card_IMAGE on Home` di :416. Test ini
  LOLOS di head 63b7dbdb (G2-I TOTAL=924/0); test sibling :153 yang
  memakai tag yang sama terhadap komposisi `HomeScreen` mandiri LOLOS
  di run ini.
- Fakta terverifikasi dari kode (bukan asumsi):
  - Berkas test + `HomeScreen.kt` IDENTIK dengan head G2-I (keduanya
    tidak ada di delta G2-J); satu-satunya perubahan produksi yang
    memengaruhi geometri Home adalah grup ke-9 → baris grid ke-5
    (BELAJAR), menambah tinggi konten total ~satu baris (~140dp
    termasuk `spacing.md`).
  - Tepat SATU scrollable vertikal di seluruh pohon Home: LazyColumn
    utama (`HomeScreen.kt:288`). `home_new_list` adalah LazyRow
    horizontal; tidak ada `verticalScroll`/LazyColumn bersarang di
    home/shell. Jadi seleksi `lastOrNull` di helper BUKAN penyebabnya.
  - Home di MainActivity memakai top bar shell (`HariMuTopBar`, M3
    TopAppBar ~64dp; HOME `providesOwnTopBar=false`) + bottom
    NavigationBar (80dp) → viewport ≈ 640−64−80 ≈ 496px pada
    density 1.0 (default Robolectric).
  - `scrollUntilTag` menggulir 900px per iterasi: jendela
    ter-composed yang berurutan menyisakan pita buta ~404px yang
    tidak pernah ter-composed. Jendela antara (offset 0, 900, 1800, …)
    IDENTIK di kedua head; hanya jendela scroll-maksimum terakhir
    (terjepit di H−V) yang berbeda — bergeser ke bawah ~satu baris di
    G2-J.
  - Deduksi: `group_card_IMAGE` (baris ke-2 grid, posisi tetap) di
    G2-I hanya terjangkau lewat jendela terjepit terakhir itu; di G2-J
    jendela itu bergeser ke bawah melewati kartu → helper menghabiskan
    25 iterasi di scroll maksimum dan mengembalikan null.
  - Bukan bug produksi: pengguna nyata menggulir kontinu dan bisa
    mencapai kartu; cacatnya ada pada ketahanan helper test. Test
    sibling lolos karena `HomeScreen` mandiri (`setTestContent`) tanpa
    chrome shell → viewport 640px dan penjepitan berbeda.
  - Catatan jujur: tinggi piksel persis (V≈496px, baris≈140dp, posisi
    IMAGE) dihitung dari kode/token, BUKAN diukur lewat eksekusi
    (Gradle lokal mati; CI adalah verdict). Rantai deduksi
    (jendela antara identik + hanya jendela terjepit yang berbeda +
    satu-satunya perubahan tinggi adalah +1 baris) berlaku di atas
    fakta-fakta yang terverifikasi di atas.
- Perbaikan (test-only, `HariMuUiAndNavigationTest.kt:548-575`):
  langkah scroll 900f→**300f** (di bawah viewport, sehingga jendela
  yang berurutan selalu bertumpang-tindih dan tidak ada posisi kartu
  yang bisa lolos ke pita buta) dan anggaran `repeat(25)`→**60**
  (menutup tinggi konten penuh pada langkah sekecil ini; loop berhenti
  dini begitu tag ditemukan, jadi test yang lolos tidak membayar
  anggaran penuh). Logika seleksi scrollable tidak diubah (terverifikasi
  benar). Loop gulir-ke-atas di test yang sama (10× −900f menuju
  `home_search_input` di puncak konten) tidak diubah: ia terjepit di
  offset 0, di mana puncak selalu terlihat penuh.
- Asersi :416 TIDAK dilemahkan/dihapus — makna test (kartu grup harus
  bisa dicapai lewat scroll, lalu membuka katalog dengan parameter
  grup) dipertahankan penuh.

### 10.4 Validasi fix #1

- ktlint exit 0 pada 2 berkas yang diubah
  (`FlashcardsTest.kt`, `HariMuUiAndNavigationTest.kt`);
  `bash scripts/check-secrets.sh`: OK.
- @Test tetap **961**, strings tetap **1551/1551** (fix test-only,
  tidak ada test ditambah/dihapus).
- Kompilasi Gradle lokal TIDAK dicoba (infra mati — preseden G2-I).
  **CI adalah verdict.**

### 10.5 Risiko sisa

- Bila CI masih gagal pada test scroll, estimasi geometri (V≈496px)
  perlu diukur — mis. test diagnostik yang mencetak
  `listState.layoutInfo` — tetapi langkah 300f berada di bawah viewport
  terkecil yang masuk akal di berkas ini (~496px), sehingga kelas
  pita-buta tertutup apa pun nilai V persisnya.
- Anggaran 60 iterasi × 300f = 18.000px ≫ tinggi konten (beberapa ribu
  px), jadi penjepitan maksimum pasti tercapai bila tag tidak ditemukan
  lebih dulu.

# G3-A — Keuangan Pribadi (S-7): KEU-01 "Keuangan Pribadi" — GRUP BARU "Keuangan"

> Item **pertama Gelombang 3** (S-7 laporan kesenjangan fitur). Implementasi
> selesai di disk 2026-12-06 ~23:30 WIB.
> **BELUM push** — koordinator memverifikasi + push. **BELUM ada verdict CI.**

## 1. Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 203 tool | **204 tool** |
| Grup | 9 | **10** (KEUANGAN baru, 1 tool) |
| Implementasi unik | 192 | **193** |
| @Test unit | 961 | **1011** (+50) |
| strings ID / EN | 1551 / 1551 | **1592 / 1592** (+41, paritas persis) |
| Gateway vitest | 69 | **69** (tidak berubah — tanpa rute gateway) |
| Dependensi baru | — | **0** (Room sudah ada) |

Tool baru **KEU-01 "Keuangan Pribadi"**: anggaran per kategori dengan
peringatan **75%/90%** + pelacak pengeluaran bulanan + ekspor CSV,
tersimpan **100% lokal** (Room v9) — tanpa akun, tanpa kunci, tanpa
jaringan wajib. Satu tool dengan layar tiga tab (Ringkasan / Transaksi /
Anggaran), bukan tiga tool: ringkasan menghitung status anggaran dan laju
harian dari transaksi bulan yang sama.

Keputusan owner yang membuka fase ini (2026-12-06 10:15 WIB): **BUAT GRUP
BARU (Produktivitas / Belajar / Keuangan)** — menjawab pertanyaan F3-G-01
yang tertunda sejak 5 Des dan **MENGESAMPINGKAN catatan Fase 4 yang melarang
grup baru**. Perintah owner 2026-12-06 22:12 WIB atas fase ini: **"KERJAKAN"**
— kerjakan sampai selesai di disk.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan gap §S-7 (baris 137-139) meminta: anggaran + pelacak pengeluaran,
100% lokal (Room, tanpa akun); buku besar lokal + anggaran per kategori +
peringatan 75%/90% (dari skill budget-tracker); **mulai dari anggaran /
pengeluaran MANUAL dulu; impor struk OCR (PDF-15) adalah FASE KEDUA, BUKAN
inti fase ini**; usaha sedang–besar.

Yang dikerjakan persis itu — plus keputusan scope yang dicatat:

- **Manual dulu, OCR TIDAK dibangun.** Impor struk OCR (PDF-15) adalah
  fase kedua dan tidak ada satu baris pun kodenya di sini.
- **Hanya budgeting + pelacak pengeluaran** (skill `afrexai-personal-finance`
  dipakai sebatas itu). Debt payoff, investing, tax, dan net worth di
  skill itu DI LUAR scope fase ini — tidak dibangun.
- **Tanpa tujuan tabungan** (savings goals di skill `afrexai-budget-tracker`
  tidak diambil — kategori "Tabungan" ada sebagai kategori biasa, bukan
  sebagai fitur target).
- **Tanpa impor CSV** — hanya ekspor CSV bulanan (`keuangan_YYYY-MM.csv`).
  Impor adalah tindak lanjut.
- **Layar hanya IDR.** Skema menyimpan kode mata uang per transaksi
  (default "IDR", repository menerima kode 3 huruf apa pun — dites dengan
  USD), tapi UI tambah/ubah transaksi memakai IDR saja. Tautan konversi
  kurs ke CORE-13 **tidak** dihubungkan — menambah risiko gateway tanpa
  manfaat inti; dicatat sebagai tindak lanjut di §7.
- **Tanpa widget, tanpa sinkronisasi, tanpa tutor/AI.**

## 3. GATE LISENSI — lokal, tanpa provider

Tidak ada provider, API, kunci, atau dataset pihak ketiga. Semua yang
dipakai adalah standar platform / library yang sudah ada di repo:

- Room 2.7.0 (sudah ada) — penyimpanan lokal.
- `java.time` (API 26+, minSdk 26) — bulan, rentang, laju harian.
- `java.text.NumberFormat` + `java.util.Currency` — format mata uang.
- `androidx.compose.material.icons.filled.AccountBalance` /
  `AccountBalanceWallet` — **terverifikasi ada** di
  `material-icons-extended-release.aar` 1.7.8 (Gradle cache
  `~/workspace/gradle-home/.../material-icons-extended-android/1.7.8/...`,
  dicek via `unzip -l classes.jar`: `filled/AccountBalanceKt.class` +
  `filled/AccountBalanceWalletKt.class`).
- Skill pendukung yang dibaca (bukan dipakai sebagai kode):
  `afrexai-budget-tracker` (ambang 75%/90%, laju, 10 kategori),
  `afrexai-personal-finance` (hanya budgeting/pelacak),
  `receipt-expense-sorter` (referensi fase kedua saja).

Tidak ada lisensi baru yang perlu dicatat di `docs/LICENSES.md`.

## 4. Sudah ada vs benar-benar baru (bukti kode)

- **S-7 BENAR-BENAR baru — tidak ada yang sudah jadi.** Grep
  `finance|keuangan|anggaran|budget` di `app/src/main` sebelum fase ini
  hanya menemukan `ArchiveEngine.Budget` — pembatas byte untuk ekstraksi
  zip (batas 512 MB), bukan uang — dan file-file G3-A sendiri. Tidak ada
  tool keuangan, tabel keuangan, atau layar anggaran di repo.
- **Yang sudah ada dan dipakai ulang:** CORE-13 Konversi Mata Uang
  (tidak dihubungkan — lihat §2); pola `DedicatedTool` + `stateIn` +
  `suspend fun …Now()` (G2-I/G2-J); `UtilityScreenScaffold` +
  `UtilitySectionCard`; share sheet FileProvider dari `cacheDir/`
  (pola `FlashcardsScreen.shareExport`); `ToolGroup.entries` di
  Home/Katalog/Favorit (grup baru tampil otomatis).
- **ID tool KEU-01** mengikuti pola prefix grup baru: PRD-01
  (Produktivitas, G2-I) dan BEL-01 (Belajar, G2-J).

## 5. Yang dikerjakan

### 5.1 Data lokal — Room v9 (`core/finance/` + `core/data/AppDatabase.kt`)

- **Tabel baru `finance_categories`** (id, name, budgetLimitMinor,
  createdAt, updatedAt; indeks unik `index_finance_categories_name`) +
  **`finance_transactions`** (id, type "EXPENSE"/"INCOME", amountMinor,
  currency default "IDR", categoryId, description, occurredAt,
  createdAt, updatedAt; indeks
  `index_finance_transactions_categoryId_occurredAt`,
  `index_finance_transactions_occurredAt`) + **`MIGRATION_8_9`** aditif
  (tanpa perubahan 12 tabel lama; tanpa foreign key — hapus kategori
  diblokir bila ada transaksi, ditegakkan di repository lewat
  `withTransaction`).
- **`FinanceBudget.kt`** (129 baris, logika murni seperti
  `FlashcardsSm2.kt`): status anggaran AMAN <75% / PERINGATAN 75–<90% /
  KRITIS 90–100% / LEWAT >100% / TANPA_ANGGARAN bila anggaran 0; laju
  harian `(anggaran−terpakai)/hari-tersisa` (boleh negatif — layar
  menampilkan "lewat", bukan menyembunyikan); proyeksi akhir bulan
  `terpakai × hari-dalam-bulan / hari-berlalu`; `monthKey`/`monthRange`
  dengan `ZoneId` eksplisit (test memakai UTC); nominal sebagai **minor
  units (Long) + kode mata uang** — IDR skala 0 (1 unit = Rp1), mata uang
  lain skala 2; `formatMinorAmount` via `BigDecimal` + `NumberFormat`
  (tanpa kehilangan sen karena pembulatan biner Double); 10 kategori
  default Indonesia (Tempat Tinggal, Makanan, Transportasi, Tagihan,
  Kesehatan, Hiburan, Belanja, Pendidikan, Tabungan, Lainnya) dengan
  anggaran awal 0 = tanpa batas (angka default dari skill TIDAK dipakai —
  penghasilan tiap orang berbeda).
- **`FinanceData.kt`** (140 baris): entitas + DAO (observasi per bulan
  `BETWEEN start AND end`, jumlah per jenis/kategori/bulan, `getByMonth`
  kronologis menaik untuk ekspor).
- **`FinanceRepository.kt`** (262 baris): aturan ditegakkan di sini,
  bukan di UI — nominal > 0, kategori harus ada, deskripsi tidak kosong,
  kode mata uang 3 huruf (dinormalisasi ke huruf besar), nama kategori
  unik persis, hapus kategori hanya bila `countByCategory == 0`;
  `ensureDefaultCategories()` seed sekali (aman balapan via
  `insertIgnore`, lihat §9.3); `monthlySummary()` (total pemasukan /
  pengeluaran / selisih + belanja per kategori dengan status + laju);
  `exportCsv()` — CSV titik-koma gaya id-ID, header
  `Tanggal;Jenis;Jumlah (minor);Mata Uang;Kategori;Deskripsi`, tanggal
  ISO, deskripsi dikutip bila mengandung `;`/`"`/baris baru, nama berkas
  `keuangan_YYYY-MM.csv`.
- **`9.json`** (1.055 baris): ditulis tangan dari `8.json` + definisi
  entitas (generator `/tmp/gen9.py`), diverifikasi script
  `/tmp/verify9.py` — lihat §6.2. `identityHash` placeholder
  deterministik `0000…` yang akan ditimpa annotation processor Room
  saat kompilasi CI (preseden G2-J).

### 5.2 UI (`feature/studios/FinanceScreen.kt` 806 baris + `FinanceViewModel.kt` 214 baris)

- `FinanceViewModel` mengikuti pola `FlashcardsViewModel`: kategori
  diamati via `stateIn(WhileSubscribed(5_000))`, transaksi bulan
  terpilih via `transactionsFlow`, ringkasan dihitung ulang tiap bulan
  berubah (`selectMonth`), `suspend fun …Now()` untuk test +
  pembungkus `viewModelScope` yang menampung pesan error.
- `FinanceScreen`: 3 tab — **Ringkasan** (total pemasukan/pengeluaran/
  selisih + kartu per kategori: progress bar, "Terpakai RpX dari RpY",
  status, "Sisa harian … · Proyeksi akhir bulan …"), **Transaksi**
  (daftar bulan terpilih + tambah/ubah/hapus + ekspor CSV via share
  sheet FileProvider dari `cacheDir/finance/`), **Anggaran** (daftar
  kategori + ubah batas + tambah/hapus kategori); navigasi bulan
  prev/next; dialog tambah/ubah transaksi (FilterChip
  Pengeluaran/Pemasukan, nominal digit saja, dropdown kategori,
  deskripsi, DatePickerDialog); dialog kategori/anggaran; dialog
  konfirmasi hapus (tidak pernah otomatis). State kosong jujur
  ("Belum ada transaksi bulan ini.").
- `HariMuApp.container.finance` (lazy) + `FinanceRoute` di `MainActivity`
  (route + mapping `FINANCE` + composable).

### 5.3 Count-lock (203→204, 9→10 grup) — dikerjakan DI DEPAN (pelajaran G2-I fix #1)

- `ToolGroup.KEUANGAN` + `DedicatedScreenRoute.FINANCE` + tool KEU-01
  di **`feature/tools/GapWave3Tools.kt`** baru (bukan menumpang
  `GapWave2Tools.kt` — Gelombang 3 punya berkas sendiri) + wiring di
  `ToolRegistry`.
- `HariMuColors.GroupKeuangan = #84CC16` (**Lime** — hijau "uang/tumbuh";
  hijau murni `#22C55E` ditolak: terlalu dekat dengan Emerald Converter
  `#10B981`, hue 145° vs 160°; Lime hue ~84° berjarak 46° dari Amber
  Produktivitas dan 76° dari Emerald) + cabang `KEUANGAN` di
  `accentColor()`/`icon()` (`Icons.Filled.AccountBalance`) **sejak awal** —
  satu-satunya dua `when` exhaustive atas ToolGroup di repo (disapu:
  `MainActivity:467 when (group)` punya `else` → KEUANGAN jatuh ke
  `CatalogRoute`; `navigateToStudio` exhaustive atas
  `DedicatedScreenRoute` — cabang `FINANCE` ditambahkan).
- Test count-lock diperbarui: `ToolRegistryTest` (204, 10 grup,
  `KEUANGAN` = 1, `expectedIds` + `"KEU-01"`), 6 berkas
  `assertEquals(203, …)` → 204, `HomeCatalogDiscoveryTest` (204, 10
  section, teks "204" dinamis dari `catalog_all_count`),
  `VideoToolbarAndTimelineTest` komentar, `ComponentPreviews` subtitle,
  `SecurityConsentPolicyTest` opt-out + `"KEU-01"`.
- **Rantai migrasi lengkap:** produksi `AppDatabase.create()` 4_5+5_6+
  6_7+7_8+**8_9** (v9); kelima situs `addMigrations` di test dilengkapi
  `MIGRATION_8_9` (Flashcards 7_8+8_9, JobCenter 4_5…8_9, Phase7 5_6…
  8_9, Phase13 5_6…8_9, Notes 6_7…8_9) + situs baru Finance (8_9).

### 5.4 Dokumen

- `02-KATALOG-FITUR.md`: §10 Keuangan (baris KEU-01) + baris ringkasan
  Keuangan 1 + Total 203→204 (192→193 unik). **Catatan:** baris
  per-grup lama di ringkasan sudah usang sebelum G3-A (Core 28 vs 30,
  Audio 28 vs 29 di test) — TIDAK disentuh fase ini, dicatat di §7.
- `SKILL.md`: frontmatter 203→204 tool; §1: 10 grup, 204 entri +
  baris Keuangan.
- `docs/DESIGN-SYSTEM.md`: 9→10 Group Accents / Domain Cards, 203→204
  tool.
- `docs/DECISIONS.md`: butir 62.
- Laporan ini: `docs/feature-gaps/G3-A-IMPLEMENTATION.md`.

## 6. Validasi

### 6.1 Test baru (50)

| Berkas | Jumlah | Isi |
|---|---|---|
| `FinanceTest` | 47 | 16 logika anggaran murni (ambang 75/90/100, zona UTC vs WIB, rentang Jan 2026, laju harian + proyeksi, skala/format mata uang, `csvCell`, kategori default) + 11 repository kategori (seed idempotent, CRUD, validasi nama/anggaran, hapus diblokir bila dipakai) + 10 repository transaksi (CRUD, validasi nominal/kategori/deskripsi/mata uang, normalisasi `usd`→`USD`) + 5 ringkasan/ekspor (total + per-kategori + status/laju + bulan lain dikecualikan + CSV header/baris/quoting) + 3 ViewModel (`…Now()`) + 2 registrasi KEU-01 |
| `FinanceRoomMigrationTest` | 3 | migrasi 8→9 (indeks + data legacy utuh + DAO baru + indeks unik menolak nama ganda) + `9.json` cocok + fresh v9 |
| **Total @Test** | **961 → 1011** | target CI |

### 6.2 Bukti `9.json` + verifikasi API silang (bukan sekadar klaim)

- `/tmp/verify9.py` — **ALL CHECKS PASSED**: 9.json v9, 14 entitas,
  hash placeholder; kelima statement SQL `MIGRATION_8_9` sama persis
  (normalisasi spasi) dengan `createSql` + `createSql` indeks di 9.json;
  semua field cocok dengan deklarasi Kotlin (nama + afinitas);
  semua indeks cocok dengan anotasi `@Entity`.
- `/tmp/crosscheck_g3a.py` — **ALL CHECKS PASSED**: 50 kunci
  strings yang dipakai kode main ada di ID dan EN; semua metode
  repository/ViewModel/DAO yang dipanggil test ada di produksi;
  semua konstruksi entitas berargumen-nama cocok dengan deklarasi;
  `ToolRegistry` + `container.finance` + `FinanceRoute` ada; tanpa
  komentar TODO/FIXME di berkas baru.
- Hitung ulang dari disk: @Test **1011** (`grep -c '@Test'`,
  dijumlahkan per berkas), strings unik ID **1592** / EN **1592**
  (atribut `name="..."` unik, paritas persis via `diff`), gateway
  vitest **69** (63 `gateway.test.ts` + 6 `quota-order.test.ts` —
  tidak disentuh G3-A).
- **Kompilasi Gradle lokal TIDAK dicoba** (infra lokal mati — preseden
  G2-I: Connection reset unduh plugin AGP via proxy MITM). **CI adalah
  verdict.**

### 6.3 ktlint + check-secrets

- ktlint 1.5.0 pada 31 berkas yang diubah: pelanggaran awal diperbaiki
  `ktlint --format` (urutan import `MainActivity`, 1 import tak terpakai
  `Flow` di `FinanceViewModel`, baris >120 karakter, pemisah statement
  `;` di lambda layar) — **re-check exit 0, 0 pelanggaran**.
- `bash scripts/check-secrets.sh` — **OK** (exit 0, tidak ada pola
  secret / bypass / host terlarang / cleartext).
- Dependensi baru: **0**.

## 7. Batas & risiko — jujur

- **Tanpa impor struk OCR** (fase kedua, PDF-15); **tanpa impor CSV**
  (hanya ekspor); **layar hanya IDR** (skema siap multi-mata uang,
  tanpa konversi kurs — tautan CORE-13 tidak dihubungkan);
  **tanpa tujuan tabungan**; **tanpa widget**; **tanpa sinkronisasi**;
  **tanpa tutor/AI**.
- **`9.json` identityHash placeholder** (`0000…` 40 digit) — akan
  ditimpa annotation processor Room saat kompilasi CI (preseden G2-J);
  test migrasi tidak mengasert hash.
- **Tanpa verifikasi runtime di device/emulator** (widget belum teruji
  di launcher nyata — tidak ada widget di fase ini; layar belum dilihat
  owner; ekspor CSV belum dibuka di aplikasi spreadsheet nyata).
- **Ringkasan katalog sudah usang sebelum G3-A:** baris per-grup
  `02-KATALOG-FITUR.md` §Ringkasan beban menyebut Core 28 dan Audio 28,
  sementara test registry menyebut 30 dan 29 — ketidakcocokan lama
  (G2-H/G2-G tidak memperbarui tabel itu), TIDAK diperbaiki fase ini
  supaya diff tetap milik G3-A; Total 204 (193 unik) sudah benar.
- **Home kini 5 baris grid grup (2 kolom):** LazyColumn Home makin
  tinggi — anggaran scroll 300f/repeat 60 dari G2-J fix #1 sudah
  mencakup; tidak ada test navigasi yang menyentuh KEU-01.
- **Seed kategori balapan:** `FinanceViewModel.init` dan pemanggil
  langsung bisa berlomba memanggil `ensureDefaultCategories()` —
  dibuat aman via `insertIgnore` + indeks unik (lihat §9.3); bukan
  asumsi, melainkan pertahanan di DAO.
- **Hapus kategori bersifat memblokir, bukan kaskade:** pengguna harus
  menghapus/memindahkan transaksinya dulu — sengaja, karena data uang
  tidak boleh kehilangan kategorinya diam-diam.

## 8. Berkas diubah

**Baru (7 berkas + 1 skema):**

| Berkas | Baris | Isi |
|---|---|---|
| `app/src/main/java/com/harimu/app/core/finance/FinanceBudget.kt` | 129 | Logika murni: status anggaran, laju, bulan, format minor units, 10 kategori default |
| `app/src/main/java/com/harimu/app/core/finance/FinanceData.kt` | 140 | Entitas + DAO `finance_categories` / `finance_transactions` |
| `app/src/main/java/com/harimu/app/core/finance/FinanceRepository.kt` | 262 | Aturan, ringkasan bulanan, ekspor CSV |
| `app/src/main/java/com/harimu/app/feature/studios/FinanceViewModel.kt` | 214 | `stateIn` + `…Now()` + pembungkus `viewModelScope` |
| `app/src/main/java/com/harimu/app/feature/studios/FinanceScreen.kt` | 806 | 3 tab + dialog + ekspor share |
| `app/src/main/java/com/harimu/app/feature/tools/GapWave3Tools.kt` | 41 | Tool KEU-01 |
| `app/src/test/java/com/harimu/app/FinanceTest.kt` | 561 | 47 test |
| `app/src/test/java/com/harimu/app/FinanceRoomMigrationTest.kt` | 342 | 3 test migrasi |
| `app/schemas/com.harimu.app.core.data.AppDatabase/9.json` | 1.055 | Skema Room v9 (14 entitas) |

**Diubah (produksi):** `core/data/AppDatabase.kt` (v8→9, entitas + DAO +
`MIGRATION_8_9` + rantai), `core/toolapi/ToolModels.kt` (KEUANGAN +
FINANCE), `core/toolapi/ToolRegistry.kt` (wire `gapWave3Tools()`),
`core/design/Tokens.kt` (`GroupKeuangan #84CC16`),
`core/design/DesignStatusAndCards.kt` (cabang KEUANGAN + import
`AccountBalance`), `core/design/ComponentPreviews.kt` (subtitle 204),
`HariMuApp.kt` (`container.finance`), `MainActivity.kt`
(`FinanceRoute` + mapping + composable + urutan import),
`app/src/main/res/values/strings.xml` (+41 kunci),
`app/src/main/res/values-en/strings.xml` (+41 kunci).

**Diubah (test):** `ToolRegistryTest.kt`,
`VideoForgeBatch2AndEditorTest.kt`, `NusantaraPhase2Test.kt`,
`AudioForgeBatch1Test.kt`, `AudioForgeBatch2Test.kt`,
`MediaEngineTest.kt`, `VideoForgeBatch1Test.kt`,
`HomeCatalogDiscoveryTest.kt`, `VideoToolbarAndTimelineTest.kt`,
`SecurityConsentPolicyTest.kt`, `FlashcardsRoomMigrationTest.kt`,
`JobCenterAndMigrationTest.kt`, `Phase7RoomMigrationTest.kt`,
`Phase13RoomMigrationTest.kt`, `NotesRoomMigrationTest.kt`
(semua: 203→204 / 9→10 grup / `MIGRATION_8_9`).

**Diubah (dokumen):** `02-KATALOG-FITUR.md`, `SKILL.md`,
`docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md` (butir 62), laporan ini.

## 9. Perbaikan saat implementasi (pra-push, tanpa CI)

### 9.1 `collect()` pada Flow Room tidak pernah kembali → `first()`

Draf pertama `FinanceRepository` membaca daftar kategori sekali dengan
`observeAll().let { flow -> flow.collect { result = it } }`. Itu
menggantung selamanya: Flow query Room memancarkan nilai kini lalu
**tetap terbuka** — `collect()` tidak pernah kembali. Diperbaiki ke
`observeAll().first()` di ketiga tempat (`ensureDefaultCategories`,
`monthlySummary`, `exportCsv`) **sebelum** test ditulis — jebakan ini
tidak sempat menjadi CI merah. (Pelajaran AGENTS.md butir 8: bukti harus
mengeksekusi jalur nyata — `first()` dipakai di semua jalur baca
sekali.)

### 9.2 Ekspektasi test salah: 1 Feb 2026 tersisa 27 hari, bukan 28

`daysRemainingInMonth(LocalDate.of(2026, 2, 1))` saya tulis 28 di test —
salah hitung: Februari 2026 punya 28 hari, hari ke-1 berarti tersisa
28−1 = **27**. Kode produksi benar, ekspektasi test yang salah —
diperbaiki dengan bukti aritmetika (preseden G2-J fix #1: koreksi
ekspektasi yang terbukti salah secara faktual BOLEH, dengan bukti
eksplisit).

### 9.3 Seed kategori dibuat aman terhadap balapan (`insertIgnore`)

`ensureDefaultCategories()` memeriksa `count() == 0` lalu menyisipkan
10 baris — dua pemanggil bersamaan (init ViewModel di `Dispatchers.IO`
+ pemanggil langsung) bisa sama-sama melihat 0 dan menyisipkan nama
yang sama, sehingga yang kedua menabrak indeks unik. Diperbaiki dengan
DAO `insertIgnore` (`OnConflictStrategy.IGNORE`) untuk seed — nama yang
sudah ada diabaikan; `addCategory()` tetap memakai insert biasa + cek
`getByName` sehingga duplikat dari UI tetap melempar
`IllegalArgumentException` yang jelas.

### 9.4 ktlint --format (bukan perbaikan perilaku)

Urutan import `MainActivity` (`FinanceScreen` sebelum
`FlashcardsScreen` — "Fin" < "Fla" leksikografis), 1 import tak terpakai
(`Flow` di `FinanceViewModel`), baris >120 karakter di
`FinanceRepository`/`FinanceScreen`/test migrasi, dan pemisah `;` di
lambda satu-baris layar — semua diformat ulang, 0 pelanggaran pada
re-check.

## 10. Perbaikan pasca-CI #1 (test-only, 6 Des 2026 ~23:2x WIB)

**Verdict CI implementasi (`009af4de`): RED.** Unit Tests run
47669146267: `TOTAL=1011 FAILURES=2`; android-ci run 47669146308:
`1011 tests completed, 1 failed`. Gateway 69/69, instrumented OK,
ktlint OK, check-secrets OK, debug APK OK; lint + release APK tidak
jalan (job berhenti di test gagal).

**Kegagalan 1 — deterministik, di dalam delta G3-A (gagal identik di
kedua workflow):** `FinanceTest > deleteCategory_withTransactionsThrows`.
Test (`FinanceTest.kt:301`) menangkap `IllegalStateException`, tetapi
produksi (`FinanceRepository.kt:103`) memakai `require(...)` yang
melempar `IllegalArgumentException` — `catch` tidak menangkapnya.
`require()` adalah idiom Kotlin untuk pelanggaran prekondisi, dan
ekspektasi test terbukti salah secara faktual. **Perbaikan: test
menangkap `IllegalArgumentException`** (pesan AssertionError ikut
dikoreksi). Ini BUKAN melemahkan test — perilaku yang diuji (blokir
hapus kategori yang masih dipakai transaksi, pesan "masih dipakai",
kategori tetap ada) tetap diuji penuh (preseden G2-I fix #2/#3,
G2-J fix #1).

**Kegagalan 2 — flake, di luar delta:** `DuplicateFinderViewModelTest
> clearTempCacheNow_freesTempBytes` gagal di Unit Tests tetapi lolos di
android-ci pada head identik; sudah terbukti flaky sejak G2-J fix #1
attempt #1. Tidak diperbaiki — akan dibuktikan lolos pada run
berikutnya.

## 11. Perbaikan pasca-CI #2 (produksi, 1 baris, 7 Des 2026 ~00:2x WIB)

**Verdict CI fix #1 (`3bc38367`): Unit Tests SUCCESS —
`TOTAL=1011 FAILURES=0`, `BUILD SUCCESSFUL in 28m 40s`; fix #1
lolos penuh (target `deleteCategory_withTransactionsThrows` 0 gagal),
flake DuplicateFinder lolos di kedua workflow. android-ci FAILURE —
bukan test: `testDebugUnitTest` BUILD SUCCESSFUL 26m 44s, 0 test
gagal; `lintDebug` FAILED — `Lint found 1 error, 377 warnings and
12 hints`.** Satu-satunya error (log CI baris 794/802/855):
`FinanceRepository.kt:211: Error: Call requires API level 34, or core
library desugaring (current min is 26): java.time.LocalDate#ofInstant
[NewApi]`.

**Akar:** `exportCsv` memakai `LocalDate.ofInstant(Instant, ZoneId)`
— API 34, minSdk 26, tanpa desugaring. Lint gagal deterministik di
setiap run sampai diperbaiki; re-run tidak membantu. **Perbaikan:
`Instant.ofEpochMilli(row.occurredAt).atZone(zone).toLocalDate()`**
— `Instant.atZone` dan `ZonedDateTime.toLocalDate` keduanya API 26;
preseden repo `WidgetState.kt:116` memakai
`LocalDateTime.ofInstant`. Desugaring TIDAK diaktifkan (perubahan
dependensi, di luar scope fix). Import `LocalDate` tetap dipakai
(`LocalDate.now` di `monthRange`, ekstensi `yearMonth`), jadi tidak
ada import menganggur. Perilaku identik: tanggal yang sama di zona
yang sama.

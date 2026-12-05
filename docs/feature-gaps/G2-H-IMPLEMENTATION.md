# G2-H — Data Negara (S-10 / A-15): CORE-30 "Data Negara"

> Item **TERAKHIR Gelombang 2**. Implementasi selesai di disk 2026-12-06 ~06:00 WIB.
> **BELUM push** — koordinator memverifikasi + push. **BELUM ada verdict CI.**

## 1. Ringkasan

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 200 tool | **201 tool** |
| Grup CORE | 29 | **30** (CORE-30 baru) |
| Implementasi unik | 189 | **190** |
| @Test unit | 875 | **892** (+17) |
| strings ID / EN | 1478 / 1478 | **1478 / 1478** (diff 0) |
| Gateway vitest | 63 | **69** (+6) |
| Dependensi baru | — | **0** |

Tool baru **CORE-30 "Data Negara"**: profil negara + 6 indikator World
Development Indicators (populasi, PDB, PDB per kapita, harapan hidup,
populasi perkotaan, pengangguran) dari **World Bank API** — gratis, tanpa
kunci, data **CC BY 4.0** (pemakaian komersial diizinkan dengan atribusi,
K1). Rute gateway baru `POST /v1/country-data` + fallback langsung
`api.worldbank.org/v2` lewat `ProviderChain` yang benar. Deret 5 tahun
terbaru per indikator + grafik batang teks di keluaran txt.

## 2. Scope laporan vs brief — perbedaan yang dicatat

Laporan gap §S-10 meminta "beberapa indikator + grafik/tampilan sederhana,
sesuai usaha sedang (kecil bila hanya beberapa indikator)". Yang dibangun
persis itu: **6 indikator** (bukan semua WDI) + **grafik batang teks**
(maks 20 blok) di dalam keluaran txt — **tanpa grafik gambar** (tidak ada
chart library, tidak ada layar baru; tool mengikuti pola `grammarTool()`
dan `musicSearchTool()` yang juga txt-only).

Satu perbedaan dari F3-A-15: laporan Fase 3 menyebut REST Countries sebagai
pengganti parsial World Bank. **REST Countries DITOLAK sebagai jalur utama**
— v1–v4 dimatikan, v5 butuh kunci. Metadata negara (ibu kota, kawasan,
tingkat pendapatan) diambil dari endpoint `/v2/country` Bank Dunia sendiri,
jadi REST Countries tidak diperlukan sama sekali. Lihat §3.3.

## 3. GATE LISENSI — diputuskan dari sumber resmi SEBELUM menulis kode

### 3.1 World Bank Data Catalog: CC BY 4.0 — LOLOS untuk komersial

Sumber resmi `datacatalog.worldbank.org/public-licenses`:

> Dataset Bank Dunia berlisensi CC-BY 4.0 — *"allows users to copy, modify
> and distribute data in any format for any purpose, including commercial
> use"*.

### 3.2 Summary Terms of Use: API eksplisit diizinkan — LOLOS

Sumber resmi `data.worldbank.org/summary-terms-of-use`:

> *"you are free to copy, distribute, adapt, display or include the data
> in other products for commercial or noncommercial purposes at no cost
> under a Creative Commons Attribution 4.0 International License"*

> *"You may use our application programming interfaces ("APIs") to
> facilitate access to the Datasets, whether through a separate Web site
> or through another type of software application."*

K1 (owner, 2026-12-01): HariMu komersial. CC BY 4.0 **mengizinkan**
pemakaian komersial — syaratnya atribusi (*"The World Bank: Dataset
name: Data source (if known)"*) + tanpa endorsement. Tool menulis
`"Sumber: World Bank, World Development Indicators (CC BY 4.0)"` +
tautan Summary Terms of Use di **setiap** hasil (gateway maupun langsung).

**Catatan batas lisensi:** sebagian dataset pihak ketiga di katalog Bank
Dunia bisa berlisensi lain — 6 indikator WDI yang dipakai adalah data
Bank Dunia sendiri (CC BY 4.0). Bila suatu hari indikator ditambah dari
sumber pihak ketiga, lisensinya harus dicek ulang.

### 3.3 REST Countries: DITOLAK sebagai jalur utama

REST Countries v1–v4 dimatikan; **v5 butuh kunci** (F3-A-15 mencatatnya
sebagai "pengganti parsial" — tetapi kunci berarti kredensial di APK atau
gateway, di luar usaha "sedang"). Tidak dipakai sama sekali: endpoint
`/v2/country/{code}` Bank Dunia sendiri sudah mengembalikan nama, ibu
kota, kawasan, tingkat pendapatan, dan koordinat.

### 3.4 Verifikasi live World Bank (2026-12-06)

Egress langsung VM mati saat itu (`browser.open` ke
`api.worldbank.org/v2/country/ID/indicator/SP.POP.TOTL?format=json&per_page=3`
gagal DNS/timeout — **kegagalan fetch, BUKAN bukti API mati**; tidak
diulang). Verifikasi lewat hasil pencarian yang mengembalikan **isi
respons live API verbatim**:

```json
{"indicator":{"id":"SP.POP.TOTL","value":"Population, total"},
 "country":{"id":"ID","value":"Indonesia"},"countryiso3code":"IDN",
 "date":"2025","value":285721236,...},
{"date":"2024","value":283487931}
```

- Endpoint berbentuk amplop `[meta, baris]`; field baris:
  `indicator{id,value}`, `country{id,value}`, `countryiso3code`,
  `date`, `value`, `unit`, `obs_status`, `decimal`.
- Populasi Indonesia **2025: 285.721.236**, **2024: 283.487.931** —
  dua baris ini dipakai **verbatim** sebagai fixture test parser
  (`CountryDataJsonTest`, `CountryToolTest`).
- Nilai sekunder (mengutip World Bank, bukan respons mentah): PDB 2024
  US$1.396,3 miliar; PDB per kapita 2024 US$4.925,43; harapan hidup 2024
  71,3 tahun; populasi perkotaan 2024 58,8%; pengangguran 2025 3,2%.

## 4. Sudah ada vs benar-benar baru (bukti kode)

**S-10 BENAR-BENAR baru — tidak ada yang sudah jadi.** Sebelum G2-H:

- Grep `worldbank|WorldBank|Data Negara|countryData` di `app/src/main`
  = 0 berkas; `backend/ai-gateway/src` tanpa `country.ts`, tanpa rute
  `/v1/country-data`.
- Yang sudah ada dan **dipakai ulang** (bukan dibangun ulang):
  `AiClient` (seam `authed` + `readJsonObject` + helper
  `string/int/long/boolean` — ditambah helper `double` satu baris),
  `ProviderChain` (API nyata `run` + `applyOverride` +
  `FallbackStep(providerId, displayName, fetch)` + `ChainOutcome.value`),
  `ensureConsent`, `ToolRegistry`/`ToolContract` (interface TIDAK berubah),
  `HarimuHttp` (`get` + `decode` + `HttpProfile.TEXT`), `NetworkPolicy`
  (throttle per-host), `ProviderFunctions` (override), `ComponentPreviews`.

## 5. Yang dikerjakan

### 5.1 Gateway (`backend/ai-gateway/`)

- **Baru** `src/providers/country.ts` (309 baris): `fetchCountryData`
  (meta `/v2/country/{code}` + indikator `/v2/country/{code}/indicator/{id}`
  paralel, deret 5 tahun terbaru), mock `ID` (populasi 2025: 285.721.236
  verbatim — hanya dipakai bila `MOCK_AI=true`), `validateCountryCode`
  (2 huruf A–Z), `validateIndicators` (allowlist 6 kode WDI).
- `src/index.ts`: rute `POST /v1/country-data` — validasi **SEBELUM**
  kuota (400 tidak menghabiskan kuota), kuota `country: 1`, mock tanpa
  kuota, `countryData` di health (mock + `COUNTRY_BASE_URL`).
- `src/config.ts`: `WORLDBANK_BASE_URL?` (default
  `https://api.worldbank.org/v2`).
- `src/limits.ts`: `country: 1`.
- `test/gateway.test.ts`: +6 test (rute sukses ID + 6 indikator, mock,
  kode tidak valid, indikator tidak valid, kuota habis, `?per_page=5`
  di URL upstream) — total gateway **63 → 69**.

6 indikator WDI (kode, nama ID/EN, satuan):

| Kode | Nama | Satuan |
|---|---|---|
| `SP.POP.TOTL` | Populasi | jiwa (grouping) |
| `NY.GDP.MKTP.CD` | PDB | US$ (triliun/miliar) |
| `NY.GDP.PCAP.CD` | PDB per kapita | US$ |
| `SP.DYN.LE00.IN` | Harapan hidup | tahun |
| `SP.URB.TOTL.IN.ZS` | Populasi perkotaan | % |
| `SL.UEM.TOTL.ZS` | Pengangguran | % |

### 5.2 Android

- **Baru** `core/ai/CountryDataApi.kt` (266 baris): konstanta
  (`COUNTRY_INDICATORS` 6 definisi bilingual + satuan,
  `COUNTRY_INDICATOR_OPTIONS` = `"all"` + 6 kode,
  `COUNTRY_DEFAULT_CODE = "ID"`, `COUNTRY_MAX_YEARS = 5`,
  `COUNTRY_CHART_MAX_WIDTH = 20`); interface `CountryDataApi`;
  `GatewayCountryDataApi` (via `AiClient.countryData()`); adapter
  langsung `HttpDirectWorldBankApi` (PROVIDER_ID
  `worldbank-direct`, SERVICE `"World Bank"`, 2 panggilan HTTP:
  meta + indikator); parser `DirectWorldBankJson` (amplop
  `[meta, baris]` via `List<JsonElement>` — lihat §9.1 mengapa bukan
  DTO); formatter murni JVM `CountryDataFormatter` (grouping locale,
  US$ triliun/miliar 1 desimal, `barChart` maks 20 blok, null dilewati).
- `AiClient.kt`: data class `AiCountryMeta`,
  `AiCountryIndicatorValue`, `AiCountryIndicator`,
  `AiCountryDataResult` + method `countryData(country, indicators)`
  (cermin `musicSearch()`, `authed` + `readJsonObject`) + helper privat
  `JsonObject.double`.
- `NetworkPolicy.kt`: throttle `api.worldbank.org` maxPerMinute **60**
  — batas sopan sisi klien; provider **tidak mendokumentasikan** batas
  laju (bukan batas provider).
- `ProviderFunctions.kt`: entri override CORE-30
  (`gateway-country` / `worldbank-direct`).
- `AiCloudTools.kt`: tool CORE-30 `countryDataTool()` + masuk
  `utilityApiTools()` (cermin `grammarTool()` CORE-29 persis):
  input teks kode negara (sampel `ID`), param dropdown `indicator`
  (`all` + 6 kode); validasi kode 2 huruf + indikator **sebelum**
  jaringan; rantai gateway → langsung
  (`allowNotConfiguredFallback = true`, override F-11 dihormati,
  `NOT_FOUND` tidak di-fallback — lihat §7); `ensureConsent` di langkah
  gateway; `getOrElse` dengan `NO_NETWORK` dilempar ulang; output txt
  via `createOutputFile("AI_COUNTRY_DATA", "txt")` berisi profil +
  per indikator (nilai terbaru + grafik batang teks) + atribusi
  CC BY 4.0 + catatan "data tahunan". Ikon `Icons.Filled.Public`
  — **diverifikasi ada di AAR** material-icons-extended 1.7.8
  (`PublicKt.class`, bukan sekadar asumsi — pelajaran G2-F fix #1).
- `ComponentPreviews.kt:117`: `"200 tools"` → `"201 tools"`.

### 5.3 Count-lock (200→201, CORE 29→30)

| Berkas | Perubahan |
|---|---|
| `ToolRegistryTest.kt` | 200→201 (nama test, 2 assert, `(1..29)`→`(1..30)`, `expectedIds` 200→201), CORE 29→30 |
| `VideoForgeBatch2AndEditorTest.kt:140-141` | 200→201, CORE 29→30 |
| `NusantaraPhase2Test.kt:271` | 200→201 |
| `AudioForgeBatch1Test.kt:90` | 200→201 (AUDIO tetap 29) |
| `AudioForgeBatch2Test.kt:90` | 200→201 (AUDIO tetap 29) |
| `MediaEngineTest.kt:416` | 200→201 |
| `VideoForgeBatch1Test.kt:193` | 200→201 |
| `HomeCatalogDiscoveryTest.kt:64/:68/:301/:305` | 200→201 (2 assert + komentar + `contains("200")`→`"201"`) |
| `VideoToolbarAndTimelineTest.kt:100` | komentar "(200 tool)"→"(201 tool)" |
| `SecurityConsentPolicyTest.kt:101-107` | CORE-30 masuk daftar tool gateway wajib consent (bukan test baru) |

Sweep akhir: tidak ada lagi `200` count-lock di `app/src/test` (sisa
hanya HTTP 200 / angka tak terkait) dan tidak ada lagi `200 tools` di
`app/src/main`.

### 5.4 Dokumen

- `02-KATALOG-FITUR.md`: baris CORE-30 + total **200→201**
  (189→190 unik).
- `SKILL.md`: frontmatter + §1 (200→201 entri, Core 29→30 +
  "Data Negara (World Bank)").
- `docs/DESIGN-SYSTEM.md`: 6 situs "200"→"201" (:13, :21, :156,
  :170, :345, :354).
- `docs/DECISIONS.md`: butir **59**.
- `docs/LICENSES.md`: baris World Bank API (CC BY 4.0 + atribusi +
  verifikasi live + penolakan REST Countries).

## 6. Validasi

| Cek | Hasil |
|---|---|
| Gateway vitest | **69/69 PASS** (63→69) |
| `npx tsc --noEmit` | **exit 0** |
| ktlint (18 berkas diubah, `--relative`, `$?` langsung) | **0** setelah `--format` + 1 perbaikan manual (lihat §9.2) |
| check-secrets | **OK** (exit 0) |
| @Test dari disk | **892** (875→892, +17) |
| strings ID / EN | **1478 / 1478**, diff 0 (paritas OK) |
| Bukti kotlinc (formatter) + kontrol negatif | **PASS** — lihat §6.2 |

### 6.1 Test baru (17)

- `CountryDataJsonTest` (12, Robolectric): parser meta (field
  terverifikasi Fase 3: IDN/Indonesia/Jakarta), parser populasi dari
  **fixture live verbatim** (2025: 285.721.236, 2024: 283.487.931),
  null dipertahankan (bukan 0) + urut menurun, baris kosong → nilai
  kosong, amplop `message` → NOT_FOUND, baris kosong meta → NOT_FOUND,
  JSON rusak → INVALID_RESPONSE, formatter populasi/GDP/persen/tahun,
  skala grafik batang (10 vs 20 blok, null dilewati), konstanta
  (6 kode unik, options = `all` + 6, default `ID`, maks 5 tahun).
- `CountryToolTest` (5, Robolectric — pola `MusicToolTest`): gateway
  (1 output txt; memuat Indonesia/Jakarta/Populasi/285.721.236/
  grafik `2025 |`/atribusi CC BY 4.0/sisa kuota 4), fallback langsung
  saat gateway 429 (`retryable:false`, tanpa retry AiClient),
  negara tak dikenal → "tidak ditemukan", kode 3 huruf ditolak
  sebelum jaringan ("2 huruf"), indikator tunggal (memuat Populasi,
  TIDAK memuat PDB, ringkasan "1 indikator").
- `SecurityConsentPolicyTest`: 1 test dimodifikasi (CORE-30 masuk
  daftar consent gateway) — **bukan** test baru.

### 6.2 Bukti kotlinc — formatter dieksekusi, bukan sekadar kompilasi

Ekstrak mekanis dari sumber asli (`CountryDataFormatter` +
`AiCountryIndicatorValue` + `COUNTRY_CHART_MAX_WIDTH`, tanpa
perubahan logika) dikompilasi dengan
`kotlin-compiler-embeddable-2.2.21.jar` + stdlib/reflect/
script-runtime/annotations/coroutines:

- **Varian baru: kompilasi exit 0, eksekusi exit 0** — 11 cek
  formatter (populasi ID/EN, PDB triliun/miliar, PDB per kapita,
  harapan hidup, persen) + lebar grafik batang (2023 = 10 blok,
  2025 = 20 blok, null dilewati) — `ALL PROOF CHECKS PASSED`.
- **Kontrol negatif: kompilasi exit 0, eksekusi exit 1** — satu
  ekspektasi sengaja disalahkan (`"US$1,40 triliun"`, dua desimal —
  kesalahan yang nyaris dibuat saat menulis test):
  `FAIL gdp-triliun-id: expected=<US$1,40 triliun> actual=<US$1,4 triliun>`.
  Bukti harness benar-benar mengeksekusi formatter, bukan lolos hampa.

Parser (`DirectWorldBankJson`) TIDAK tercakup bukti kotlinc — ia
bergantung pada `HarimuHttp.decode` (Android) — tetapi tercakup 7 test
parser `CountryDataJsonTest` (fixture live verbatim) yang akan dieksekusi
CI. Sama seperti G2-G (bukti kotlinc hanya scorer).

## 7. Batas & risiko — jujur

- **Tanpa sidik jari / sumber lain** — hanya World Bank. Scope S-10
  memang "data negara", bukan verifikasi dokumen.
- **Data tahunan; tahun terbaru berbeda per indikator** (populasi 2025,
  PDB 2024, dst.) — tool menulis catatan ini di setiap hasil.
- **Nilai null = tahun tanpa data** — ditampilkan sebagai celah di
  grafik, bukan 0. Keputusan sadar: 0 akan menyesatkan (mis. PDB 0).
- **Batas laju provider tidak terdokumentasi** — 60/menit adalah batas
  sopan klien; per-IP vs global tidak dapat diverifikasi dari satu VM.
  Gateway 429 diteruskan apa adanya; tool tidak me-retry diam-diam.
- **NOT_FOUND tidak di-fallback** — itu perilaku `ProviderChain`
  (`NOT_FOUND` bukan `isFallbackable()`): kode negara yang salah
  gagal cepat di gateway tanpa mencoba langsung (langsung pun akan 404).
  Bukan bug — sengaja dipertahankan.
- **Fixture parser memakai 2 baris populasi live verbatim** — field
  metadata negara (IDN, Indonesia, Jakarta) terverifikasi Fase 3;
  klasifikasi kawasan/pendapatan adalah klasifikasi standar Bank Dunia.
- **Tidak ada verifikasi runtime di device/emulator** (pola semua G2).
- **Tidak ada layar baru / grafik gambar** — keluaran txt + grafik
  batang teks saja (sesuai usaha "sedang").

## 8. Berkas diubah

Baru (5):

| Berkas | Baris |
|---|---|
| `backend/ai-gateway/src/providers/country.ts` | 309 |
| `app/src/main/java/com/harimu/app/core/ai/CountryDataApi.kt` | 266 |
| `app/src/test/java/com/harimu/app/CountryDataJsonTest.kt` | 205 |
| `app/src/test/java/com/harimu/app/CountryToolTest.kt` | 280 |
| `docs/feature-gaps/G2-H-IMPLEMENTATION.md` | (laporan ini) |

Diubah (24):

| Berkas | Perubahan |
|---|---|
| `backend/ai-gateway/src/index.ts` | rute `POST /v1/country-data` + health |
| `backend/ai-gateway/src/config.ts` | `WORLDBANK_BASE_URL?` |
| `backend/ai-gateway/src/limits.ts` | `country: 1` |
| `backend/ai-gateway/test/gateway.test.ts` | +6 test (63→69) |
| `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` | 4 data class + `countryData()` + helper `double` |
| `app/src/main/java/com/harimu/app/core/network/NetworkPolicy.kt` | throttle `api.worldbank.org` 60/menit |
| `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt` | entri override CORE-30 |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | "200 tools"→"201 tools" |
| `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt` | `countryDataTool()` + `utilityApiTools()` + import |
| `app/src/test/java/com/harimu/app/ToolRegistryTest.kt` | count-lock 200→201, CORE 29→30 |
| `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/MediaEngineTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt` | count-lock |
| `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt` | count-lock |
| `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt` | komentar count |
| `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt` | CORE-30 di daftar consent |
| `02-KATALOG-FITUR.md` | baris CORE-30 + total 200→201 |
| `SKILL.md` | frontmatter + §1 (200→201, Core 29→30) |
| `docs/DESIGN-SYSTEM.md` | 6 situs 200→201 |
| `docs/DECISIONS.md` | butir 59 |
| `docs/LICENSES.md` | baris World Bank API |

**Tidak disentuh:** Gelombang 3 (HELD), Catatan & Todo Lokal +
Flashcard (gate F3-G-01), fase lain, `~/MEMORY.md`, CI (dilarang
disentuh — koordinator yang push + pantau).

## 9. Perbaikan saat implementasi (pra-push, tanpa CI)

### 9.1 Bug `unwrapRows` — amplop `[meta, baris]` bukan daftar objek

Draf pertama `DirectWorldBankJson.unwrapRows` mendekode
`List<WorldBankEnvelopeDto>` — **salah**: elemen kedua amplop adalah
**array baris**, bukan objek; DTO daftar akan gagal mendekodekannya
(atau salah memetakan). Diperbaiki sebelum validasi: dekode sebagai
`List<JsonElement>`, elemen pertama diperiksa `message` (→ NOT_FOUND),
elemen kedua diparse manual sebagai `JsonArray`/`JsonNull`. DTO
`WorldBankEnvelopeDto`/`WorldBankRowDto`/`WorldBankValueDto` dihapus —
parser memakai `JsonObject.string/double/obj` langsung. Pelajaran yang
dicatat: bentuk respons World Bank adalah `[meta, rows]` — dua elemen
dengan tipe berbeda — jadi DTO `@Serializable` per elemen tidak cocok.

### 9.2 ktlint — 33 pelanggaran di kode baru, diperbaiki sebelum selesai

Lint pertama pada 18 berkas: exit 1 (24 argument-list-wrapping,
5 max-line-length, 3 class-signature, 1 import-ordering) — semuanya
di kode baru G2-H, bukan pre-existing. `ktlint --format` memperbaiki
semuanya kecuali satu baris (string JSON `SL.UEM.TOTL.ZS` 140 karakter
di `CountryToolTest.kt`, dilaporkan 2×) yang dipecah manual menjadi
2 konkatenasi. Lint ulang: **exit 0**. Selama perbaikan ini ditemukan dan diperbaiki
juga ekspektasi test yang salah: formatter PDB memakai **satu**
desimal (`"US$1,4 triliun"`), bukan dua (`"US$1,40 triliun"`) —
koreksi ekspektasi dengan bukti kode (preseden G2-F fix #2), dan
kontrol negatif kotlinc §6.2 membuktikan formatter memang
mengembalikan satu desimal.

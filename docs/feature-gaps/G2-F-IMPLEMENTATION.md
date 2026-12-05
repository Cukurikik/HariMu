# Fase G2-F — Cek Tata Bahasa (CORE-29, S-8 / A-11)

**Scope:** S-8 laporan kesenjangan fitur (§2.1) + F3-A-11 dokumen Fase 3 — tool baru grup CORE, provider LanguageTool `/v2/check`, via gateway seperti tool AI lain, tanpa kunci di APK. Keputusan K3 (2026-12-01) mengizinkan *uji* POST; aktivasi penuh tetap butuh verifikasi batas tier gratis/self-host — hasil verifikasi itu ada di §1.3 dan §6, dan **aktivasi penuh TIDAK diklaim** di laporan ini.

## 1. Verifikasi dari kode dulu (bukan dari dokumen)

### 1.1 Yang sudah ada: hanya throttle tanpa pemakai

Grep `grammar|LanguageTool|tata bahasa` di `app/src/main` (2026-12-05):

- `app/src/main/java/com/harimu/app/core/network/NetworkPolicy.kt:180` — satu-satunya temuan:
  ` "api.languagetool.org" to HostThrottleRule(maxPerMinute = 20)`. Aturan throttle disiapkan Fase 2, **tanpa satu pun pemakai** — tidak ada tool, API, `AiClient` method, atau UI cek tata bahasa.
- Katalog `02-KATALOG-FITUR.md`: tidak ada baris A-11/CORE-29.
- `grep -ri "grammar" backend/ai-gateway/src` sebelum G2-F: 0.

**Kesimpulan: S-8 BENAR-BENAR baru** — bukan item "sudah jadi" seperti 4 dari 5 item G1-B atau sebagian S-4/G2-D. Semua yang di §2 dibangun dari nol.

### 1.2 Pola yang dipakai ulang (bukan ditemukan ulang)

- `dictionaryTool()` CORE-14 (`AiCloudTools.kt`): `AiClient` + `readJsonObject`, ProviderChain gateway → langsung, `allowNotConfiguredFallback = true`, consent gateway default, `ensureConsent` di langkah gateway, output txt, `Icons.Filled.*` (`material-icons-extended` sudah diimplementasikan di `app/build.gradle.kts:156`).
- `DirectDictionaryApi.kt` / `DirectLanguageToolApi.kt`: parser JSON mentah provider → skema ternormalisasi yang sama dengan gateway.
- `HarimuHttp.getText` / `getBytes`: pre-check offline, retry, throttle, cap 2 MB — `postForm` adalah cerminan POST-nya (tidak ada method POST di `HarimuHttp` sebelum G2-F).
- `ProviderChain` + `OVERRIDE_FUNCTIONS` (F-11, C-12): override provider dari Settings, label fallback jujur.

### 1.3 Verifikasi batas tier gratis LanguageTool — LIVE, bukan dari ingatan

Uji POST diizinkan K3. Semua panggilan ke `https://api.languagetool.org` dari VM ini, 2026-12-05 ~16:21 WIB (fixture mentah tersimpan di `/tmp/lt-*.json` — **/tmp dihapus saat restart VM; isi yang dipakai test sudah disalin verbatim ke dalam berkas test**, §3):

| Uji | Hasil |
|---|---|
| `GET /v2/languages` | 200, 3.425 B, **62 bahasa** — identik dengan fixture Fase 2 (`docs/public-api-expansion/_work/02-raw/P02-languagetool.body`) |
| `POST /v2/check`, en-US, teks berisi kesalahan | 200, **5 match**: THIS_NNS, PLURAL_VERB_AFTER_THIS, BASE_FORM, THEIR_IS, MANY_NN |
| `POST /v2/check`, `language=id` | **400** — `"'id' is not a language code known to LanguageTool"` |
| `POST /v2/check`, `language=auto`, teks Indonesia | 200, tetapi terdeteksi **Esperanto (eo, confidence 0,99)** dengan **10 match HUNSPELL_RULE palsu** berbahasa Esperanto |
| `POST /v2/check`, `language=auto`, teks Inggris | 200, terdeteksi en-US (0,9999), 2 match — auto bekerja bila teksnya memang Inggris |
| `POST /v2/check`, teks 20.001 karakter | **413** — `"Your text exceeds the limit of 20000 characters"` |

Tier gratis (dari dokumentasi + perilaku teramati): **20 req/menit, 75.000 karakter/menit, 20.000 karakter/request**. Apakah batas itu per-IP atau global **tidak dapat diverifikasi dari satu VM** — dicatat sebagai ketidakpastian, bukan diklaim.

**Konsekuensi desain yang diambil dari hasil ini (bukan dari asumsi):**

1. `id` **tidak ditawarkan** — tool menolaknya sendiri (`require` sebelum ada panggilan jaringan) dan gateway menolaknya dengan 400 sebagai pertahanan kedua.
2. Default bahasa adalah **`en-US` eksplisit, bukan `auto`** — `auto` tersedia di dropdown tetapi bukan default, karena auto pada teks Indonesia menghasilkan pemeriksaan palsu.
3. Teks dipecah per 20.000 karakter (batas 413) dengan total maks 100.000 karakter (5 chunk) agar satu tempelan tidak menghabiskan kuota.
4. Throttle `api.languagetool.org` 20/menit di `NetworkPolicy.kt:180` sudah ada dan langsung berlaku untuk adapter langsung (ditegakkan `HarimuHttp` lewat factory klien).

## 2. Yang dikerjakan

### 2.1 Gateway — `backend/ai-gateway/src/providers/grammar.ts` (266 baris, baru)

- `checkGrammar(text, language)`: `POST {base}/v2/check` (form `text` + `language`), memetakan respons mentah ke skema ternormalisasi yang sama dengan Android (`language`/`detectedLanguage`/`matches[]`/`totalMatches`/`truncated`/`mock`/`quotaRemaining`); maks 100 match (`MAX_MATCHES=100`, `truncated=true` bila dipotong).
- `GRAMMAR_MAX_TEXT_CHARS = 20000`; `SUPPORTED_GRAMMAR_LANGUAGES` = auto + en-US/en-GB/de-DE/fr-FR/es-ES/pt-BR/nl-NL/it-IT/ja-JP/zh-CN/ru-RU/ar (13 — kurasi dari 62 bahasa yang didukung, diverifikasi §1.3); `GRAMMAR_BASE_URL` env override untuk self-host di masa depan (tanpa mengubah kode).
- Cabang mock: menandai literal `"teh"` → `"the"` sebagai `MOCK_TEH` (hanya smoke test; bukan data nyata — lihat §6).
- `src/index.ts`: rute `POST /v1/grammar-check`; **validasi SEBELUM kuota** sehingga 400 (teks kosong / >20.000 karakter / bahasa tidak didukung) tidak menghabiskan kuota; `readJson` 131072; `requireString(text, 20000)`.
- `src/config.ts`: `+GRAMMAR_BASE_URL`; `src/limits.ts`: `+grammar: 1` (1 kredit per chunk).
- `test/gateway.test.ts`: describe `"grammar check"` — 6 test (mock match + kuota, teks bersih, teks kosong 400, >20.000 karakter 400 + kuota 0, bahasa `id` 400, tanpa token 401).

### 2.2 Android — klien + adapter + tool

**`AiClient.kt`** (+data class + method, mengikuti `dictionary()` persis):

- `AiGrammarLanguage` / `AiGrammarMatch` / `AiGrammarResult` — bentuk ternormalisasi yang sama dipakai kedua adapter agar UI tidak membedakan sumber.
- `grammarCheck(text, language = "en-US")`: `POST /v1/grammar-check` via `authed()` + `readJsonObject` (cap JSON seperti semua method gateway lain). Satu panggilan = satu teks (maks 20.000 karakter — pemecahan dilakukan adapter, bukan klien).

**`core/ai/GrammarCheckApi.kt` (144 baris, baru):**

- `GRAMMAR_SUPPORTED_LANGUAGES` / `GRAMMAR_DEFAULT_LANGUAGE = "en-US"` / `GRAMMAR_MAX_TEXT_CHARS = 20000` / `GRAMMAR_MAX_TOTAL_CHARS = 100000`.
- `interface GrammarCheckApi` + `GatewayGrammarCheckApi(client: AiClient)`: pecah → kirim per chunk → gabung.
- `GrammarCheckChunker` (murni JVM): `split()` memotong pada **batas kalimat terakhir** dalam jendela (`. ` / `! ` / `? ` / baris baru) agar kalimat tidak terbelah; bila satu kalimat sendiri melebihi batas, potong keras. Offset **tidak pernah diubah** (chunk berikutnya dimulai tepat setelah karakter terakhir chunk sebelumnya, termasuk spasi). `merge()` menggeser offset tiap temuan sejauh posisi awal chunk-nya, menjumlah `totalMatches`, `truncated` bila ada yang terpotong, `mock` hanya bila SEMUA chunk mock, `quotaRemaining` dari hasil terakhir.

**`core/ai/DirectLanguageToolApi.kt` (147 baris, baru):**

- `HttpDirectLanguageToolApi` (`PROVIDER_ID = "languagetool-direct"`): `POST https://api.languagetool.org/v2/check` via `HarimuHttp.postForm` baru; chunking + merge yang sama dengan adapter gateway.
- `DirectLanguageToolJson.parse()`: DTO `@Serializable` (hanya field yang dipakai; `ignoreUnknownKeys = true`) → `AiGrammarResult`. `shortMessage` kosong (`""`) dipetakan ke `null`; saran dibatasi 3 per temuan.

**`core/network/HarimuHttp.kt`** (`+postForm`): POST form-urlencoded — cerminan `getText` (pre-check offline → `NO_NETWORK`, retry, throttle, cap 2 MB, `mapHttpStatus`/`mapIoException` yang sama). Tanpa ini tidak ada adapter langsung yang mungkin.

**`core/network/ProviderFunctions.kt`**: entri override CORE-29 (`gateway-grammar` / `languagetool-direct`).

**`feature/tools/AiCloudTools.kt`** — `grammarTool()` (CORE-29) + `utilityApiTools()` kini `listOf(exchangeRateTool(), dictionaryTool(), grammarTool())`:

- `engineLabel = "CL"`, ikon `Icons.Filled.Spellcheck`, `InputSpec.TextInput` (sample `"This are a test."`), dropdown `lang` (13 bahasa, default `en-US`), `requiresNetwork = true`.
- Validasi sebelum jaringan: teks kosong ditolak; teks >100.000 karakter ditolak; bahasa di luar daftar ditolak (pesan menyebut Bahasa Indonesia belum didukung provider).
- Rantai `ProviderChain.run` gateway → langsung, `allowNotConfiguredFallback = true` (tool tetap berfungsi tanpa gateway), override dari Settings, `ensureConsent` di langkah gateway. **Penolakan consent gateway jatuh ke langsung (bukan cloud)** — preseden CORE-13/14, komentar di `AiCloudTools.kt:710` berlaku sama.
- Kegagalan dipetakan ramah berdasarkan jenis: `RATE_LIMITED` → "Batas pemakaian LanguageTool tercapai"; `PAYLOAD_TOO_LARGE` → "Teks terlalu panjang…"; `NO_NETWORK` diteruskan apa adanya (pesan offline yang bicara); selain itu "Gateway dan LanguageTool sama-sama tidak terjangkau".
- Hasil: teks bilingual (judul + jumlah temuan + tiap temuan: potongan teks asli pada offset-nya, pesan aturan, saran, ID aturan; catatan bila dipotong) + **sumber + catatan "Bahasa Indonesia belum didukung LanguageTool"** di setiap hasil + file output txt `AI_GRAMMAR_CHECK`. Ringkasan: `"N masalah • <bahasa> • sisa kuota: X"` (gateway) / `"N masalah • <bahasa> • langsung: LanguageTool"` (fallback) / `"Cek tata bahasa MOCK, bukan pemeriksaan sungguhan"` (mock).
- Consent (S-6): `requiresUploadConsent` default **true**, `consentDestination` default **null** — sama seperti CORE-13/14: tool gateway tidak meng-hardcode destinasi; gate U-01 menampilkan host gateway + label fallback dari `OVERRIDE_FUNCTIONS`. Dijepit test §3.

### 2.3 Strings + dokumen

- **Strings tetap 1478/1478, diff 0** — judul/deskripsi/param inline bilingual seperti semua tool AI; tanpa entri `strings.xml` (dihitung dari atribut `name=` unik, bukan `grep -c "<string "`).
- Katalog `02-KATALOG-FITUR.md`: baris CORE-29 (setelah CORE-28) + total **198 → 199** (188 implementasi unik; 11 alias tidak berubah).
- `SKILL.md` §1: "198 tool" → "199 tool", "(198 entri di katalog)" → "(199 entri)", Core 28 → **29 tool** (+ "Cek Tata Bahasa (LanguageTool)" di daftar).
- `docs/DESIGN-SYSTEM.md`: 6 situs "198" → "199" (:13, :21, :156, :170, :345, :354).
- `docs/DECISIONS.md`: butir **57** (G2-F).
- `ComponentPreviews.kt:117`: `"199 tools • On-device"`.

## 3. Test baru — 14 test

| Berkas | Jumlah | Isi |
|---|---|---|
| `GrammarCheckJsonTest.kt` (baru, 230 baris) | 8 | Parser langsung dari **fixture live verbatim** (`/tmp/lt-check-en.json`, 4.248 B — disalin ke dalam test sebagai 46 chunk raw-string yang bila digabung **byte-identik** dengan fixture asli, diverifikasi skrip); chunker (utuh / batas kalimat / potong keras / merge offset); daftar bahasa (tanpa `id`, default `en-US`) |
| `GrammarToolTest.kt` (baru, 234 baris) | 5 | Tool-level Robolectric mengikuti `GapWave1DictionaryAudioTest` (FakeSettings + OkHttp palsu yang sama di `AiClient` dan `HarimuHttp`): gateway merender match + saran + sumber + kuota; fallback ke langsung saat gateway 429 (`retryable:false` eksplisit supaya `AiClient` tidak me-retry); teks bersih 0 masalah; tolak bahasa `id`; tolak teks kosong |
| `SecurityConsentPolicyTest.kt` | 1 | Consent gateway CORE-13/14/29: wajib consent + destinasi null (ditampilkan gate, bukan hardcode) |
| `test/gateway.test.ts` | 6 | Rute grammar-check (mock, bersih, kosong 400, >20.000 karakter 400 + kuota 0, `id` 400, tanpa token 401) |
| **Total** | **14 Android + 6 gateway** | |

Count-lock registry 198 → 199 diperbarui di 9 file: `ToolRegistryTest` (nama test, 2 assert, CORE 28→29, `(1..28)`→`(1..29)`), `AudioForgeBatch1Test:90`, `AudioForgeBatch2Test:90`, `HomeCatalogDiscoveryTest:64/68/301/305` (termasuk teks UI "199" di CatalogScreen), `MediaEngineTest:416`, `NusantaraPhase2Test:271`, `VideoForgeBatch1Test:193`, `VideoForgeBatch2AndEditorTest:140`, `VideoToolbarAndTimelineTest:100` (komentar). `NusantaraTest.kt:75/77` TIDAK disentuh ("1981"/"1980" adalah tahun lahir, bukan hitungan tool). Tidak ada test yang dilemahkan/dihapus/`@Ignore`.

## 4. Angka

| Ukuran | Sebelum | Sesudah |
|---|---|---|
| Registry (`ToolRegistry.allTools`) | 198 | **199** |
| Grup CORE | 28 | **29** |
| Implementasi unik | 187 | **188** |
| Alias | 11 | 11 (tidak berubah) |
| @Test (dihitung dari anotasi `@Test` di `app/src/test`) | 844 (target CI G2-E) | **858** (target CI; +14) |
| Strings ID / EN (unique `name=`) | 1478 / 1478 | **1478 / 1478, diff 0** |
| Test gateway (vitest) | 51 | **57** |
| Dependensi baru | — | **tidak ada** (LanguageTool via HTTP form, tanpa library) |

## 5. Validasi

- **vitest gateway 57/57 PASS** (`npx vitest run`, 5,81 dtk): `gateway.test.ts` 51 test + `quota-order.test.ts` 6 test. Sebelum G2-F total 51.
- **ktlint 0** pada 19 berkas Kotlin yang diubah (`--relative`, `$?` langsung): `--format` memperbaiki 16 pelanggaran (class-signature, argument-list-wrapping, condition-wrapping, unused import); 5 baris >120 diperbaiki manual — termasuk fixture live di `GrammarCheckJsonTest.kt:183` yang dipecah jadi 46 chunk raw-string (gabungan diverifikasi byte-identik dengan `/tmp/lt-check-en.json`, 4.248 B).
- **check-secrets OK** (`scripts/check-secrets.sh`, exit 0): tidak ada pola secret / bypass / host terlarang / cleartext.
- **Bukti kotlinc — runtime, 32/32 PASS** (bukan sekadar kompilasi): berkas ASLI `GrammarCheckApi.kt` + `DirectLanguageToolApi.kt` dikompilasi dengan kotlinc 2.2.10 (compiler + plugin serialisasi 2.2.10 dari cache Gradle; kompilasi bersih **exit 0**) melawan stub setia — data class `AiGrammar*` disalin verbatim dari `AiClient.kt`, `HarimuHttp.json` + `decode` memakai kode yang sama persis dengan `HarimuHttp.kt` — lalu harness `/tmp/g2f-proof/ProofMain.kt` mengeksekusi: chunker (utuh / batas kalimat / potong keras / merge offset), parser dari **fixture live** (`lt-check-en.json`: 5 match, rule ID + offset + saran; `lt-check-auto-id.json`: Esperanto `eo` + 10 match; `lt-check-auto.json`: en-US + 2 match; teks bersih; `{}`), dan 4 kontrol negatif (split `maxChars=0`, merge kosong, JSON rusak → `INVALID_RESPONSE`, body error 400 `id` → `INVALID_RESPONSE`, bukan hasil kosong yang menyesatkan).
- **Yang TIDAK terverifikasi lokal (jujur):** kompilasi Gradle penuh + test Robolectric/Compose **tidak pernah jalan lokal** — CI adalah verdict (target TOTAL=858 FAILURES=0). Ukuran APK dicatat dari CI setelah push. `AiClient.grammarCheck()` dan `grammarTool()` sendiri hanya tercakup test Robolectric (CI); yang terbukti kotlinc lokal adalah chunker + parser langsung (§5, 32 cek) — keduanya berkas yang benar-benar berisiko logika murni.

## 6. Risiko jujur / yang TIDAK dilakukan

1. **Bahasa Indonesia TIDAK didukung provider** (400 live, §1.3). Tool menolak `id` sebelum jaringan dan setiap hasil mencantumkan catatan itu. Ini batasan provider, bukan bug implementasi — jangan diklaim sebaliknya.
2. **`auto` bukan default karena alasan yang terbukti** (Esperanto 0,99 + 10 match palsu pada teks Indonesia, §1.3). Pengguna yang memilih `auto` secara eksplisit tetap bisa mendapat deteksi salah — label bahasa terdeteksi ditampilkan di hasil supaya kesalahan itu terlihat, bukan disembunyikan.
3. **Aktivasi penuh BELUM diklaim.** Tier gratis 20 req/menit, 75.000 karakter/menit, 20.000 karakter/request; per-IP vs global tidak terverifikasi dari satu VM. Bila pemakaian nyata melampaui tier gratis, opsinya: (a) self-host LanguageTool — `GRAMMAR_BASE_URL` sudah disiapkan di gateway, tanpa mengubah kode; (b) tetap fallback langsung (tanpa kuota gateway, tetapi tetap kena batas tier gratis yang sama). Keputusan itu **belum diputuskan** — dicatat di sini, bukan diputuskan diam-diam.
4. **Potong keras kalimat >20.000 karakter** bisa menghasilkan positif palsu di tepi potongan (kalimat terbelah di tengah). Dicatat sebagai batasan; total teks dibatasi 100.000 karakter (5 chunk = 5 kredit gateway per pemeriksaan — kuota yang besar untuk satu tempelan).
5. **Mock gateway** (`"teh"` → `"the"`, `MOCK_TEH`) hanya untuk smoke test; ringkasan hasil mock berkata jujur "bukan pemeriksaan sungguhan". Mock tidak pernah dipakai sebagai bukti kualitas.
6. **Tidak ada layar dedicated dan tidak ada koreksi otomatis** — tool menghasilkan berkas txt berisi temuan + saran (seperti kamus CORE-14); pengguna menerapkan saran sendiri. Tidak ada penerapan otomatis ke teks pengguna.
7. **Tidak ada runtime verification di device/emulator** — widget/layar tidak ada yang baru di G2-F (tool hasil txt memakai layar hasil yang sudah ada); perilaku di device nyata baru terbukti lewat CI + pemakaian.

## 7. Berkas baru / diubah (29 berkas)

**Baru (6):**

- `backend/ai-gateway/src/providers/grammar.ts` (266 baris)
- `app/src/main/java/com/harimu/app/core/ai/GrammarCheckApi.kt` (144 baris)
- `app/src/main/java/com/harimu/app/core/ai/DirectLanguageToolApi.kt` (147 baris)
- `app/src/test/java/com/harimu/app/GrammarCheckJsonTest.kt` (230 baris)
- `app/src/test/java/com/harimu/app/GrammarToolTest.kt` (234 baris)
- `docs/feature-gaps/G2-F-IMPLEMENTATION.md` (laporan ini)

**Diubah (23):**

- Gateway: `backend/ai-gateway/src/index.ts` (rute `/v1/grammar-check`), `src/config.ts` (`GRAMMAR_BASE_URL`), `src/limits.ts` (`grammar: 1`), `test/gateway.test.ts` (+6 test).
- Android main: `app/src/main/java/com/harimu/app/core/network/HarimuHttp.kt` (`postForm`), `app/src/main/java/com/harimu/app/core/ai/AiClient.kt` (data class + `grammarCheck()`), `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt` (entri CORE-29), `app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt` (`grammarTool()` + `utilityApiTools()`), `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` (199 tools).
- Dokumen: `02-KATALOG-FITUR.md`, `SKILL.md`, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md` (butir 57).
- Test count-lock + consent (10): `ToolRegistryTest.kt`, `SecurityConsentPolicyTest.kt`, `AudioForgeBatch1Test.kt`, `AudioForgeBatch2Test.kt`, `HomeCatalogDiscoveryTest.kt`, `MediaEngineTest.kt`, `NusantaraPhase2Test.kt`, `VideoForgeBatch1Test.kt`, `VideoForgeBatch2AndEditorTest.kt`, `VideoToolbarAndTimelineTest.kt`.

**Tidak disentuh:** fase lain, Gelombang 3, `~/MEMORY.md`, `docs/LICENSES.md` (tidak ada dependensi baru), `NusantaraTest.kt` (tahun lahir, bukan count-lock).

## 8. Fix #1 — CI MERAH: `Unresolved reference 'Spellcheck'` (1 baris import hilang)

**CI G2-F MERAH (head `4af5f417`, unit-tests run 47548037638, android-ci run 47548037557): TOTAL=0 FAILURES=0 — 0 test jalan, kompilasi main gagal. Gateway job SUCCESS (vitest 57/57) — sisi gateway tidak bermasalah. Tepat 1 error, deterministik, identik di 3 job Android (unit log :283; android-ci build :348; instrumented :632):**

```
AiCloudTools.kt:1036:38 Unresolved reference 'Spellcheck'.
```

### Akar masalah (dengan bukti kode/baris)

**Bukan dependensi yang hilang dan bukan ikon yang tidak ada — hanya 1 baris import yang lupa ditulis.** Bukti:

1. `material-icons-extended` **sudah** dideklarasikan proyek: `gradle/libs.versions.toml:54` (`androidx-material-icons-extended`, grup `androidx.compose.material`) + `app/build.gradle.kts:156` (`implementation(libs.androidx.material.icons.extended)`).
2. `Spellcheck` **ada** di artefak itu: `SpellcheckKt.class` (`androidx/compose/material/icons/filled/`) di dalam `material-icons-extended-release.aar` **1.7.8** (versi yang di-resolve Compose BOM 2025.05.00, `libs.versions.toml:8`) — diverifikasi dari `classes.jar` AAR di Gradle cache (2.084 ikon filled; `AutoAwesome` yang dipakai berkas yang sama juga ada di sana). `Spellcheck` memang **tidak ada** di `material-icons-core` (dicek, 0 hasil) — jadi klaim laporan §1.2 bahwa ikon ini butuh extended adalah benar.
3. Yang hilang hanya importnya: `AiCloudTools.kt` memakai `Icons.Filled.Spellcheck` di :1036 (`grammarTool()`, CORE-29) tetapi daftar import :4–:17 mencantumkan **13** ikon filled lain (`AutoAwesome`, `Brush`, `Cloud`, `Colorize`, `CurrencyExchange`, `FaceRetouchingNatural`, `ImageSearch`, `Landscape`, `MenuBook`, `MovieCreation`, `Palette`, `RemoveCircleOutline`, `Star`) — **tanpa** `Spellcheck`. Setiap `Icons.Filled.*` di berkas ini butuh import eksplisit per-ikon (konvensi yang sama di seluruh `app/src/main`); tanpa itu compiler tidak dapat me-resolve `Spellcheck`. Kolom :38 adalah posisi tepat awal kata `Spellcheck` setelah `Icons.Filled.` — cocok dengan log CI.
4. `Spellcheck` adalah satu-satunya kemunculan di seluruh `app/src/main` (grep) — tidak ada berkas lain yang terdampak.

### Perbaikan (1 berkas, +1/−0, tanpa perubahan logika)

`app/src/main/java/com/harimu/app/feature/tools/AiCloudTools.kt` — tambah 1 baris import pada posisi alfabetis yang benar menurut ktlint (di antara `RemoveCircleOutline` :16 dan `Star` :17):

```kotlin
import androidx.compose.material.icons.filled.Spellcheck
```

Tanpa dependensi baru, tanpa mengubah ID/grup/consent/logika tool. Pemakaian bergeser :1036 → :1037 (hanya karena 1 baris import baru di atasnya).

### Angka (tetap — fix ini tidak menambah apa pun)

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 199 | **199** |
| @Test | 858 | **858** (dihitung ulang dari disk) |
| Strings ID / EN | 1478 / 1478 | **1478 / 1478** (dihitung ulang dari disk) |
| Dependensi baru | — | **tidak ada** |

### Validasi

- **ktlint: 0** pada berkas yang diubah (`--relative`, `$?` langsung).
- **check-secrets: OK.**
- **Bukti kotlinc atas `AiCloudTools.kt` itu sendiri — LOLOS, dengan kontrol negatif.** Bukti persisten di `~/workspace/harimu-local-logs/kotlinc-proof-g2f-fix1/` (`compile.sh`, `compile-old.log`, `compile-new.log`, `old/` = berkas persis sebelum fix, `new/` = sesudah fix, `real/` = `ToolModels.kt` + `ProviderChain.kt` + `GrammarCheckApi.kt` asli, `stubs/` = 6 berkas stub bertanda STUB, `libs/` = `classes.jar` asli dari AAR `material-icons-extended`/`material-icons-core`/`ui-graphics`/`ui`/`runtime` + `android.jar` 36):
  - Compiler `kotlin-compiler-embeddable-2.2.10` + plugin Compose `kotlin-compose-compiler-plugin-embeddable-2.2.10` (pasangan cocok, sesuai Kotlin 2.2.10 proyek) + coroutines 1.10.2. (Launcher butuh `kotlinx-coroutines-core-jvm` di `java -cp`, tanpa itu mati `NoClassDefFoundError: kotlinx/coroutines/CoroutineScope` — pelajaran G2-E fix #1.)
  - **Kontrol negatif (varian `old`): exit 1, TEPAT 1 error** — `AiCloudTools.kt:1036:38: error: unresolved reference 'Spellcheck'.` — baris/kolom/pesan identik dengan log CI (beda hanya framing: Gradle `e: file://` vs kotlinc CLI `path:line:col: error:`, dan kapital huruf pertama "Unresolved" vs "unresolved" di rendering — isi sama). Tidak ada error lain: seluruh closure ter-resolve.
  - **Varian `new`: exit 0, 0 error**, kelas ter-emit; `javap` memastikan `AiCloudToolsKt$grammarTool$1` memanggil `SpellcheckKt.getSpellcheck(...)` — referensi ikon terkompilasi sebagai panggilan nyata ke AAR extended.
  - Catatan jujur: varian `new` memunculkan **1 warning deprecation yang sudah ada sebelumnya** (`Icons.Filled.MenuBook` di :881, `dictionaryTool()` CORE-14 dari Fase 7B — "Use the AutoMirrored version") — bukan dari fix ini, tidak disentuh, dan warning tidak menggagalkan build CI.

### Sisa risiko (jujur)

- Eksekusi test Robolectric/Compose tetap tidak pernah jalan lokal — **CI adalah verdict, target TOTAL=858 FAILURES=0**.

## 9. Fix #2 — CI MERAH: 1 test gagal, count-lock CORE 28→29 terlewat

**CI G2-F fix #1 MERAH (head `6fa809bd`, unit-tests run 47551146062, android-ci run 47551145978): TOTAL=858 FAILURES=1 ERRORS=0 SKIPPED=0 — 857/858 lolos. Build + instrumented + gateway sukses, check-secrets OK, 0 `e: file://` — fix #1 import `Spellcheck` TERBUKTI benar. Tepat 1 test gagal, deterministik, identik di kedua workflow — bukan flake (unit log :936):**

```
VideoForgeBatch2AndEditorTest > registryHasCore01AndAllBatch2VideoToolsAndLeavesVid07Stub FAILED
    java.lang.AssertionError at VideoForgeBatch2AndEditorTest.kt:141
```

### Akar masalah (dengan bukti kode/baris)

**Satu count-lock terlewat: agen G2-F mengubah berkas ini +1/−1 (total registry 198→199) tapi tidak memperbarui hitungan grup CORE 28→29.** Bukti:

1. `VideoForgeBatch2AndEditorTest.kt:141` menegaskan `assertEquals(28, ToolRegistry.countByGroup(ToolGroup.CORE))`, sedangkan CORE kini **29** setelah G2-F menambah CORE-29. Baris 140 (`assertEquals(199, ToolRegistry.allTools.size)`) **lolos** di CI — registry-nya benar, ekspektasi test-nya yang basi.
2. `ToolRegistryTest.kt:18` sudah mengharapkan 29 untuk CORE — dan test itu **lolos** di run CI yang sama, melawan registry yang sama: nilai runtime `countByGroup(CORE)` memang 29.
3. CORE-29 memang terdaftar: `AiCloudTools.kt:1034` (`override val id = "CORE-29"`, `grammarTool()`) + `ProviderFunctions.kt:91`.
4. Grep seluruh `countByGroup(ToolGroup.*)` di `app/src/test`: hanya dua kemunculan CORE (ToolRegistryTest.kt:18 sudah 29; VideoForgeBatch2AndEditorTest.kt:141 ini) — tidak ada count-lock stale lain. `:142 VIDEO=30` masih benar (G2-F tidak menambah tool VIDEO; ToolRegistryTest.kt:19 juga 30).

Ini memperbaiki ekspektasi test yang salah dengan bukti kode (CORE-29 memang terdaftar) — **BUKAN melemahkan test**: tidak ada assertion yang dihapus/dilemahkan, tidak ada produksi yang diubah.

### Perbaikan (1 berkas test, +1/−1, tanpa perubahan logika/produksi)

`app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt:141`:

```kotlin
assertEquals(29, ToolRegistry.countByGroup(ToolGroup.CORE))
```

### Angka (tetap — fix ini tidak menambah apa pun)

| | Sebelum | Sesudah |
|---|---|---|
| Registry | 199 | **199** |
| @Test | 858 | **858** (dihitung ulang dari disk) |
| Strings ID / EN | 1478 / 1478 | **1478 / 1478** (dihitung ulang dari disk) |
| Dependensi baru | — | **tidak ada** |

### Validasi

- **ktlint: 0** pada berkas yang diubah (`--relative`, `$?` langsung).
- **check-secrets: OK.**
- **Gradle lokal: GAGAL dengan sebab infrastruktur yang sudah dikenal (bukan kode).** Single-test `:app:testDebugUnitTest --tests "...registryHasCore01AndAllBatch2VideoToolsAndLeavesVid07Stub"` mati di `:app:processDebugNavigationResources` setelah 2m 29s — `Could not resolve androidx.glance:glance-appwidget:1.2.0`, `Could not HEAD .../com.android.application.gradle.plugin-9.1.1.jar` → `Connection reset` (GRADLE_EXIT=1). MITM proxy lokal sudah dihidupkan dulu (127.0.0.1:18080 UP); ini pola kegagalan egress Gradle lokal yang sama seperti fase-fase sebelumnya.
- **Bukti kotlinc — test yang gagal DIEKSEKUSI langsung, dengan kontrol negatif.** Bukti persisten di `~/workspace/harimu-local-logs/kotlinc-proof-g2f-fix2/` (`compile.sh`, `compile.log`, `run-old.log`, `run-new.log`, `extract-tools.py`, `tools.json`, `fn-provider.json`, `gen-providers.py`, `gen/`, `real/`, `stubs/`, `harness/`, `libs/`):
  - **Ekstraksi mekanis dari sumber ASLI** (`extract-tools.py`): 5 pola definisi tool (`object : Tool`, `DedicatedTool(`, `PdfVaultTool(`, `AliasTool(`, `StubTool(`) + 1 factory (`cloudImageTool`, 7 tool IMAGE IMG-13..18,20 — id dari argumen call site, grup dari badan factory). Validasi ekstraktor: **199 tool, 0 masalah parse, 0 duplikat id, 0 terbuang**; per grup **AUDIO 28 / CONVERTER 29 / CORE 29 / IMAGE 48 / NUSANTARA 13 / PDF 22 / VIDEO 30** — persis sama dengan count-lock `ToolRegistryTest.kt:18-24` yang lolos di CI. Tidak ada `isStub=true` di registry mana pun (VID-07 sudah diimplementasi Fase 11).
  - **Kompilasi kotlinc 2.2.10, exit 0**: `ToolModels.kt` + `ToolRegistry.kt` **ASLI** + `ProvidersGenerated.kt` (dibangkitkan dari `tools.json` — id/grup/isStub/route dari sumber asli, sisanya konstanta stub) + stub `InternalMediaTestTool` (id `DEV-REMUX` verbatim, fallback tidak pernah terpicu) + stub permukaan impor ToolModels (dipinjam dari bukti fix #1) + `GrammarCheckApi.kt` asli. Kelas Compose runtime dari AAR asli (`material-icons-core/extended`, `ui`, `ui-graphics`, `runtime`, `ui-unit` 1.8.1 + `ui-util` + `ui-geometry` — `ui-unit` ditambah karena `StarKt.getStar` butuh `Dp` saat runtime).
  - **Kontrol negatif (ekspektasi lama 28): exit 1** — `registry: total=199 CORE=29 VIDEO=30 AUDIO=28 IMAGE=48 PDF=22 CONVERTER=29 NUSANTARA=13 duplicates=[]`, lalu `AssertionError: expected:<28> but was:<29>` — pesan dan nilai identik dengan kegagalan CI di `:141`.
  - **Varian baru (ekspektasi 29): exit 0, `SEMUA ASSERTION LOLOS`** — seluruh isi metode test yang gagal (total 199, CORE, VIDEO, CORE-01 + `dedicatedRoute=VIDEO_EDITOR`, 12 VID batch-2, VID-07) + seluruh count-lock grup lain + `duplicateIds()` kosong.
  - Catatan jujur: yang dieksekusi adalah **logika registry + assertion test yang sama**, dengan daftar tool yang diekstrak mekanis dari sumber asli — bukan kompilasi seluruh aplikasi (closure provider penuh butuh engine Media3/Room/FFmpeg dan tidak muat di RAM VM ini). Nilai runtime yang diukur harness (CORE=29) sama persis dengan nilai yang diukur CI pada run 47551146062.

### Sisa risiko (jujur)

- Eksekusi test Robolectric/Compose tetap tidak pernah jalan lokal — **CI adalah verdict, target TOTAL=858 FAILURES=0**.


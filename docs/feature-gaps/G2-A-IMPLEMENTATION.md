# G2-A — Implementasi Gelombang 2 (Lirik Lagu A-02 = CORE-27)

Tanggal: 2026-12-05. Gelombang 1 SELESAI PENUH (G1-A + G1-B, TOTAL=762 FAILURES=0,
registry 195 tool, remote HEAD `e148590`). Gelombang 2 item pertama: **Lirik Lagu A-02**.

Keputusan owner yang mengikat: **K4 (2026-12-01 20:12 WIB): D — terapkan lirik apa adanya**
(melawan rekomendasi A Fase 11; risiko diterima dengan sadar). Provider: **azharimm primer +
Lyrics.ovh fallback (E-12)**. Minimum **H-08 (wajib)**: atribusi provider + judul + artis di
SETIAP tampilan lirik; lirik TIDAK PERNAH disimpan ke file output; tidak ada redistribusi.

## Ringkasan

- **CORE-27 Lirik Lagu — BARU, bukan perbaikan.** Verifikasi dari kode dulu (peringatan G1-B):
  grep `lirik|lyric|azharimm|lyrics.ovh` di `app/src` hanya menemukan `FootballApi.kt:23,44`
  (API sepak bola azharimm — produk berbeda) + KDoc `GapWave1Tools.kt` yang mencatat CORE-27
  sebagai cadangan. **Belum ada implementasi lirik apa pun di repo** — A-02 benar-benar baru.
- Pola yang diikuti: tool Discovery (wikipedia CORE-17, kamus CORE-14) — `object : Tool` di
  `DiscoveryTools.kt`, adapter di `DiscoveryApis.kt`, transport `HarimuHttp` (profil TEXT),
  rantai fallback `ProviderChain` (C-06), parser `*Json` terpisah agar dapat diuji dari fixture.
- **Registry 195 → 196 tool** (CORE 26→27; 185 implementasi unik, 11 alias tidak berubah).
  **@Test 762 → 775 (+13). Strings 1440/1440, diff 0** (judul/deskripsi/param inline bilingual
  seperti semua tool Discovery — tanpa entri strings.xml).
- **0 dependensi baru.** **ktlint 0** (21 berkas, run koordinator — lihat §5).
  **check-secrets OK.** Kompilasi/test lokal TIDAK terverifikasi (Gradle VM bermasalah — CI
  adalah verdict; pola yang sama dengan G1-A/G1-B).

## 1. A-02 — Lirik Lagu (CORE-27)

**Adapter** — `core/discovery/DiscoveryApis.kt` (§ baru, +187 baris, adapter ke-10):

- `AzharimmLyricsApi` / `HttpAzharimmLyricsApi` (`GET /search?q=` + `GET /lyrics/{songId}`,
  `baseUrl` default `https://song-lyrics-api-azharimm.vercel.app`, `SERVICE = "azharimm"`).
- `LyricsOvhApi` / `HttpLyricsOvhApi` (`GET /v1/{artist}/{title}`,
  `https://api.lyrics.ovh`, `SERVICE = "Lyrics.ovh"`).
- `AzharimmLyricsJson.parseSearch/parseLyrics` + `LyricsOvhJson.parse` (DTO `@Serializable`
  privat; `status:false` / data kosong → daftar kosong; lirik kosong → `INVALID_RESPONSE`).
- `cleanArtist()` — hasil search azharimm mengawali artis dengan "· " (bukti Fase 2:
  "· Chrisye", sedangkan detail mengembalikan "Chrisye" bersih); dibersihkan sebelum dipakai
  sebagai input Lyrics.ovh (yang butuh artis persis) dan sebelum ditampilkan sebagai atribusi.

**Tool** — `feature/tools/DiscoveryTools.kt`, `lyricsTool()` + `buildLyricsText()` (+226 baris):

- `InputSpec.TextInput` = judul lagu (contoh "Kala Cinta Menggoda"); parameter opsional `artist`
  + `title` (untuk fallback langsung ke Lyrics.ovh); `requiresNetwork = true`;
  `requiresUploadConsent` default `true` (S-6: kueri dikirim ke provider luar) +
  `consentDestination = "song-lyrics-api-azharimm.vercel.app"`.
- **Rantai fallback `ProviderChain` (C-06), bukan rantai manual.** Langkah ber-id host yang
  SAMA dengan `OVERRIDE_FUNCTIONS` (C-12): `song-lyrics-api-azharimm.vercel.app` ("azharimm")
  + `api.lyrics.ovh` ("Lyrics.ovh") — override provider di Settings, kartu diagnostik F-11,
  aksi "coba provider lain" G-04, dan label fallback dialog consent U-06 ("Lyrics.ovh")
  semuanya jalan. Langkah 2 mengambil artis/judul dari parameter BILA diisi, kalau tidak dari
  hasil search langkah 1 (bila search berhasil tapi detail gagal). **Jebakan C-06 §2:**
  `NOT_FOUND` TIDAK dapat di-fallback — langkah 1 mengubah NOT_FOUND azharimm menjadi
  `IllegalStateException` (INVALID_RESPONSE, dapat di-fallback) agar Lyrics.ovh tetap dicoba.
  `applyOverride(steps, ctx.settings?.providerOverride("CORE-27").orEmpty())`,
  `health = ctx.providerHealth`. Kegagalan akhir: offline → pesan offline; selain itu pesan
  ramah "tidak ditemukan" (sebutkan kueri + kolom artis/judul).
- **H-08 diikat di kode:** teks hasil = judul + artis + baris `Sumber: <provider>` + lirik +
  catatan hak cipta ("Lirik © pemilik hak cipta masing-masing. Ditampilkan sebagai kutipan —
  jangan disebarluaskan.") + daftar "Lagu terkait" (maks. 5 hasil search lain); bila lewat
  fallback ada penanda "(lewat provider fallback)". **`outputs = emptyList()` — lirik TIDAK
  PERNAH ditulis ke berkas output** (tidak ada `ToolOutputFile`, tidak ada tombol bagikan/ekspor
  lirik). Ringkasan = `"<judul> — <artis>"`.

**Registrasi** — `lyricsTool()` ditambahkan ke daftar `discoveryTools()` (registry sudah
memuat `discoveryTools()` di `ToolRegistry.kt:31`); `OVERRIDE_FUNCTIONS` di
`core/network/ProviderFunctions.kt` + entri CORE-27 (lihat §2).

## 2. Lisensi provider — BELUM TERVERIFIKASI (jujur)

Dicek langsung 2026-12-05 via browser.open (bukan klaim):

- **azharimm** — repo `github.com/azharimm/song-lyrics-api` (publik, 21 bintang, dibuat
  2021-01-12, HEAD `7b9063e`, README mendokumentasikan `/hot`, `/lyrics/:id`,
  `/search?q={query}` di host herokuapp lama; host live adalah vercel.app). **TIDAK ADA file
  LICENSE** di root (hanya src, .gitignore, README.md, index.js, package-lock.json,
  package.json, vercel.json).
- **Lyrics.ovh** — situs hanya menulis "Only the lyrics". **Tidak ada lisensi/ketentuan
  yang dinyatakan.**

Pemakaian API tidak menyalin kode dari kedua repo; risiko konten lirik adalah risiko yang
diterima owner lewat K4. **Jangan klaim lisensi apa pun sebelum diverifikasi.** Tidak ada
entri baru di `docs/LICENSES.md` karena tidak ada dependensi/kode baru yang dilisensikan.

## 3. Test baru (13 test)

- **`DiscoveryApiTest.kt` (+8):** parser dari fixture respons nyata Fase 2 (probe P03,
  `02-raw/`) yang dipangkas ke baris-baris yang didokumentasikan — search 1 hasil
  (songId + "· Chrisye" + judul), search kosong/`status:false` → kosong, `cleanArtist`
  (3 kasus), detail (2 baris lirik pertama), detail lirik kosong → `INVALID_RESPONSE`,
  Lyrics.ovh "Yellow" (2 baris pertama), ovh kosong → `INVALID_RESPONSE`, registrasi
  CORE-27 (grup CORE, butuh jaringan, wajib consent + destinasi azharimm, judul/deskripsi
  ID+EN tidak kosong).
- **`LyricsToolTest.kt` (BARU, +5, Robolectric):** HTTP dipalsukan lewat satu OkHttpClient
  ke `HarimuHttp.setClientForTest` (pola `GapWave1DictionaryAudioTest`); settings null →
  override kosong → semua langkah rantai dicoba. (1) Jalur azharimm: atribusi lengkap
  (judul + artis + "Sumber: azharimm" + catatan hak cipta + "Lagu terkait: Anak Sekolah"),
  ringkasan "Kala Cinta Menggoda — Chrisye", **`outputs` kosong (H-08)**, URL detail memuat
  songId dengan `+` utuh, URL search membawa `q=`. (2) Fallback saat detail 500: lirik
  tampil dari Lyrics.ovh + "Sumber: Lyrics.ovh" + penanda fallback + `outputs` kosong +
  URL ovh memakai artis/judul hasil search. (3) Fallback saat search kosong + parameter
  artis/judul diisi: ovh langsung. (4) Gagal ramah saat tidak ditemukan (pesan mengandung
  "tidak ditemukan"; ovh TIDAK dipanggil tanpa artis+judul). (5) URL search ter-encode
  (`q=Kala%20Cinta%20Menggoda`). **Catatan kejujuran fixture:** hasil search kedua di
  `LyricsToolTest` ("Anak Sekolah") SINTETIS dan ditandai begitu di komentar — hanya untuk
  mengunci daftar "Lagu terkait"; hasil pertama + detail + ovh adalah bodi nyata Fase 2.
- **`SecurityConsentPolicyTest.kt`:** CORE-27 ditambahkan ke peta tool wajib consent
  (destinasi host azharimm) — S-6 dijepit, bukan hanya didokumentasikan.
- **Count-lock 195→196 (9 berkas):** `ToolRegistryTest` (nama + 2 assert + CORE 26→27 +
  `(1..26)`→`(1..27)` + assert 196), `VideoForgeBatch2AndEditorTest` (196 + CORE 27),
  `NusantaraPhase2Test`, `AudioForgeBatch1Test`, `AudioForgeBatch2Test`, `MediaEngineTest`,
  `VideoForgeBatch1Test` (masing-masing `assertEquals(196, …size)`),
  `HomeCatalogDiscoveryTest` (2 assert + komentar + `contains("196")` — ringkasan katalog
  dinamis), `VideoToolbarAndTimelineTest` (komentar). `TriviaViewModelTest` TIDAK disentuh
  ("1945"/"1944"/"1946"/"1950" adalah jawaban kuis). `ImageForgeAndMatrixTest` tidak menyebut
  195/194 — tidak ada yang dilewatkan seperti G1-B.

## 4. Keputusan desain (dicatat di `docs/DECISIONS.md` butir 52)

- **CORE-27, bukan CORE-25** (QR mengambil CORE-25, Password CORE-26 — butir 49).
- **Rantai `ProviderChain`, bukan manual** — agar override/diagnostik/"coba provider lain"/
  label fallback consent jalan lewat satu sumber kebenaran (`OVERRIDE_FUNCTIONS`).
- **Id provider = host** (pola CORE-16) — agar `fallbackDestinationLabels` memfilter destinasi
  utama dengan benar (id provider muncul di `consentDestination`).
- **Tidak ada string baru** — judul/deskripsi/param inline bilingual seperti semua tool
  Discovery; parity strings tetap 1440/1440.
- **Nuansa H-08 yang dicatat jujur (bukan dibangun diam-diam):** `textOutput` tetap dipersist
  ke riwayat lokal Room oleh `JobManager.completeInProcessJob` seperti hasil semua tool —
  H-08 sebagaimana ditulis owner ("berkas output") adalah soal file output, bukan riwayat
  lokal; mengeluarkan lirik dari riwayat butuh flag baru di ToolContract (di luar scope G2-A,
  dicatat sebagai tindak lanjut).

## 5. Validasi

- **ktlint 0** pada 16 berkas Kotlin yang disentuh (run agen G2-A; riwayat perbaikan:
  run pertama exit 1 — 22 pelanggaran, SEMUANYA di kode baru G2-A: 16 `class-signature`
  (DTO lirik multi-baris yang muat satu baris ≤120 kolom), 1 `import-ordering`
  (blok import `core.network` terselip di antara `core.discovery`), 2
  `argument-list-wrapping` + 2 `max-line-length`, 1 `function-signature` — diperbaiki
  `ktlint --format` pada 4 berkas + 1 belah string manual (`LyricsToolTest.kt:203`),
  run ulang exit 0).
- **check-secrets OK** (run agen G2-A; riwayat: run pertama FAIL — literal cleartext
  `http://` di KDoc bukti Fase 2 `DiscoveryApis.kt:1095` (field `songLyrics` hasil search
  memang berisi URL http dari provider); diperbaiki dengan menulis ulang komentar tanpa
  literal (URL itu tidak pernah di-fetch aplikasi — aplikasi membangun URL https sendiri
  dari `songId`), run ulang OK).
- **Kompilasi/test lokal TIDAK terverifikasi** — Gradle VM bermasalah (daemon/AGP download),
  pola yang sama dengan G1-A/G1-B; **CI adalah verdict**. Target CI: **TOTAL=775 FAILURES=0**.
- Strings ID+EN parity: **1440/1440, diff 0** (hitung unique `name="..."`).
- Registry: **196 tool** (CORE 27, VIDEO 30, AUDIO 28, IMAGE 48, PDF 21, CONVERTER 29,
  NUSANTARA 13 — dijepit `ToolRegistryTest`).

## 6. Yang TIDAK selesai + alasannya

- **Lisensi provider belum terverifikasi** (§2) — bukan karena tidak dicoba (repo + situs
  dibuka langsung); memang tidak ada lisensi yang dinyatakan di kedua sumber. Tindak lanjut:
  bila owner butuh kepastian hukum, hubungi pemilik azharimm / Lyrics.ovh atau ganti provider.
- **Lirik dari riwayat lokal Room** — lihat §4 (butuh flag ToolContract baru; di luar scope).
- **APK tidak terukur** (tidak ada APK lokal; `assembleDebug` mustahil karena daemon mati) —
  tanpa dependensi baru, ukuran diharapkan tidak berubah material; dicatat dari CI setelah push.
- **Verifikasi live kedua provider dari VM tidak mungkin** (egress mati; bukti yang dipakai
  adalah respons nyata Fase 2 yang tersimpan di `02-raw/`).

## 7. Berkas untuk manifest push koordinator (19 diubah + 2 baru = 21 berkas)

Diubah:

- `app/src/main/java/com/harimu/app/core/discovery/DiscoveryApis.kt` (adapter lirik, +187 baris)
- `app/src/main/java/com/harimu/app/core/network/ProviderFunctions.kt` (entri CORE-27)
- `app/src/main/java/com/harimu/app/feature/tools/DiscoveryTools.kt` (`lyricsTool()` + helper, +226 baris)
- `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` (subtitle "195 tools" → "196 tools")
- `app/src/test/java/com/harimu/app/ToolRegistryTest.kt` (count-lock 196 + CORE 27)
- `app/src/test/java/com/harimu/app/VideoForgeBatch2AndEditorTest.kt` (count-lock 196 + CORE 27)
- `app/src/test/java/com/harimu/app/NusantaraPhase2Test.kt` (count-lock 196)
- `app/src/test/java/com/harimu/app/AudioForgeBatch1Test.kt` (count-lock 196)
- `app/src/test/java/com/harimu/app/AudioForgeBatch2Test.kt` (count-lock 196)
- `app/src/test/java/com/harimu/app/MediaEngineTest.kt` (count-lock 196)
- `app/src/test/java/com/harimu/app/VideoForgeBatch1Test.kt` (count-lock 196)
- `app/src/test/java/com/harimu/app/HomeCatalogDiscoveryTest.kt` (count-lock 196 + komentar)
- `app/src/test/java/com/harimu/app/VideoToolbarAndTimelineTest.kt` (komentar 196)
- `app/src/test/java/com/harimu/app/SecurityConsentPolicyTest.kt` (CORE-27 wajib consent)
- `app/src/test/java/com/harimu/app/DiscoveryApiTest.kt` (+8 test parser + registrasi CORE-27)
- `02-KATALOG-FITUR.md` (baris CORE-27 + Core 26→27 + total 195→196, 184→185 unik)
- `SKILL.md` (§1: 195→196, Core 26→27 + "Lirik Lagu (azharimm + Lyrics.ovh)")
- `docs/DESIGN-SYSTEM.md` (6× 195→196; `196.dp` di baris 177 adalah dimensi, bukan hitungan tool — tidak diubah)
- `docs/DECISIONS.md` (butir baru 52)

Baru:

- `app/src/test/java/com/harimu/app/LyricsToolTest.kt` (5 test Robolectric jalur azharimm + fallback + gagal ramah + URL)
- `docs/feature-gaps/G2-A-IMPLEMENTATION.md` (laporan ini)

## 8. Dokumen yang diperbarui

- `02-KATALOG-FITUR.md`, `SKILL.md`, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md` (butir 52),
  laporan ini. Tidak ada perubahan `docs/LICENSES.md` (0 dependensi baru; lisensi provider
  belum terverifikasi — lihat §2).

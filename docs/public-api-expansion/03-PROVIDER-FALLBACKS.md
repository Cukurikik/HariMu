# 03 — Provider Fallback (Fase 3, Agent 3)

> **Status:** Analisis selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (2026-12-01), `00-BASELINE.md` (kode repo, commit `4d6995f`).
> **Katalog kanonik:** `03-FEATURE-OPPORTUNITIES.md` (kategori E, proposal F3-E-01..16).
> Teks proposal di dokumen ini sama verbatim dengan katalog; bila terjadi selisih,
> katalog yang berlaku.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> Urutan mengikuti rekomendasi Fase 2 §12 ("fallback murah" dulu). Semua fallback di
> sini memakai provider **VERIFIED / VERIFIED_WITH_LIMITATIONS**; tidak satu pun
> memakai UNAVAILABLE / AUTH_REQUIRED / REJECTED.

## Ringkasan — urutan fallback per fungsi

| Fungsi | Kanonik (tetap) | Fallback 1 | Fallback 2 | Fallback 3 |
|---|---|---|---|---|
| Kurs (CORE-13) | Frankfurter via gateway | **Frankfurter langsung** (E-01) | Currency-api (E-02) | EuroRates, EUR saja (E-14) |
| Kamus (CORE-14) | Free Dictionary via gateway | **Free Dictionary langsung** (E-03) | Wiktionary (E-04) | — |
| Qur'an (NUS-10) | quran-api-id | Quran-api / fawazahmed0 (E-05) | Quran Cloud (E-06) | firebaseio bachors (E-07) |
| Geocode (CORE-12) | Open-Meteo geocode via gateway | Nominatim (E-08) | BigDataCloud reverse (E-09) | — |
| Sekolah (NUS-07) | api-sekolah-indonesia | devapi.id (E-10) | — | — |
| Kode pos (CORE-16) | thecloudalert | vanmason (E-11) | — | — |
| Lirik (A-02, baru) | azharimm | Lyrics.ovh (E-12) | — | — |
| Sholat (CORE-15) | MyQuran | statically / lakuapik, cadangan luring (E-13) | — | — |
| Terjemah (CORE-11) | LibreTranslate via gateway | LibreTranslate langsung (E-15) | — | — |
| Cuaca (CORE-12) | Open-Meteo via gateway | Open-Meteo langsung, non-komersial saja (E-16) | — | — |

**Keputusan kanonik** mengikuti Fase 2 §10 (tidak diubah Fase 3).

---

## F3-E-01 — Frankfurter (langsung) → CORE-13 Kurs

- **Masalah/Peluang:** CORE-13 mati bila gateway belum dikonfigurasi, padahal kurs
  Frankfurter gratis **termasuk komersial** dan tanpa kunci.
- **Provider/API:** Frankfurter (`api.frankfurter.dev/v1/latest`) — **VERIFIED** (200,
  EUR→USD 1,0894, 30 Nov 2026; v1 hidup, v2 tersedia; data ECB hari kerja).
  Batasan: tidak ada yang material.
- **Ukuran:** kecil (1 repository langsung + pemilih sumber gateway/langsung; reuse UI
  CORE-13).
- **Risiko:** rendah (provider paling bersih di shortlist; gratis komersial pula).
- **Nilai bagi pengguna:** tinggi — kurs berfungsi tanpa gateway; fallback termurah
  di seluruh inisiatif (prioritas #1 Fase 2).

## F3-E-02 — Currency-api (langsung) → CORE-13 Kurs (fallback kedua)

- **Masalah/Peluang:** Satu fallback saja masih satu titik kegagalan (Frankfurter down
  = kurs mati). Currency-api memberi 150+ mata uang (Frankfurter memakai ECB — cakupan
  mata uang perlu dicek per pasangan).
- **Provider/API:** Currency-api (`cdn.jsdelivr.net/npm/@fawazahmed0/currency-api@latest/…`)
  — **VERIFIED_WITH_LIMITATIONS** (200 via curl, data 30 Nov 2026 segar). Batasan:
  repo bermigrasi ke `exchange-api` (F3-D-03); **flakiness CDN** (urllib timeout 20 dtk
  pada percobaan pertama; curl 200 dalam 0,74 dtk) — klien wajib retry + timeout
  (F3-F-03); klaim katalog "No Rate Limits" **tidak terbukti**.
- **Ukuran:** kecil (repository kedua + urutan fallback Frankfurter → Currency-api).
- **Risiko:** rendah–sedang (flakiness CDN; mitigasi: retry + timeout).
- **Nilai bagi pengguna:** sedang — ketahanan kurs + cakupan mata uang lebih luas.

## F3-E-03 — Free Dictionary (langsung) → CORE-14 Kamus

- **Masalah/Peluang:** Sama dengan F3-E-01 untuk kamus: CORE-14 mati tanpa gateway,
  padahal Free Dictionary gratis selamanya dan tanpa kunci.
- **Provider/API:** Free Dictionary (`api.dictionaryapi.dev/api/v2/entries/en/hello`) —
  **VERIFIED** (200, definisi + phonetics/meanings/synonyms, 2.007 B). Batasan:
  "is—and always will be—free", tanpa kunci; tidak ada.
- **Ukuran:** kecil (1 repository langsung; reuse UI CORE-14 + peningkatan F3-B-02).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** tinggi — kamus berfungsi tanpa gateway; fallback termurah
  kedua (prioritas #1 Fase 2).

## F3-E-04 — Wiktionary (langsung) → CORE-14 Kamus (fallback kedua)

- **Masalah/Peluang:** Free Dictionary tidak punya entri untuk semua kata/bahasa.
  Wiktionary (MediaWiki) adalah kamus kolaboratif terbesar — fallback alami.
- **Provider/API:** Wiktionary (`en.wiktionary.org/w/api.php`) — **VERIFIED_WITH_LIMITATIONS**
  (200, hasil pencarian "hello", 661 B). Batasan: **UA deskriptif wajib**, serial,
  error `ratelimited` bila dibatasi, cache hasil; konten CC BY-SA.
- **Ukuran:** kecil–sedang (repository kedua + mapping respons MediaWiki yang berbeda
  format dari Free Dictionary).
- **Risiko:** rendah–sedang (format respons berbeda; UA wajib — F3-F-07).
- **Nilai bagi pengguna:** sedang — menutup kata yang tidak ada di Free Dictionary.

## F3-E-05 — Quran-api / fawazahmed0 (langsung) → NUS-10 Al-Qur'an

- **Masalah/Peluang:** NUS-10 bergantung pada satu host Vercel perseorangan
  (`quran-api-id.vercel.app`). Bila host itu mati (pola umum: 19/102 mati di sapuan
  2026-11-26), tool Qur'an mati total.
- **Provider/API:** Quran-api (`cdn.jsdelivr.net/gh/fawazahmed0/quran-api@1/editions.json`)
  — **VERIFIED** (200, 239.987 B, 90+ bahasa / 440+ terjemahan). Batasan: file JSON
  statis per edisi (bukan REST dinamis); **pin versi `@1`**; katalog `https=no` salah.
  Bonus: fallback ini sekaligus memberi 440+ terjemahan (F3-B-03).
- **Ukuran:** kecil–sedang (repository kedua + pemilih edisi; cache edisi — F3-F-02).
- **Risiko:** rendah (jsDelivr CDN stabil; file statis tidak bisa "mati sebagian").
- **Nilai bagi pengguna:** tinggi — ketahanan tool Qur'an + terjemahan terbanyak.

## F3-E-06 — Quran Cloud (langsung) → NUS-10 Al-Qur'an (fallback kedua)

- **Masalah/Peluang:** Lapisan fallback kedua untuk Qur'an (bila quran-api-id dan
  Quran-api sama-sama bermasalah).
- **Provider/API:** Quran Cloud (`api.alquran.cloud/v1/surah/1`) — **VERIFIED** (200,
  Al-Fatihah, 1.845 B). Batasan: lisensi/ketentuan tidak dapat diekstrak dari halaman
  docs (Fase 11 menilai sebelum promosi sebagai sumber utama — sebagai fallback
  darurat dapat diterima dengan atribusi).
- **Ukuran:** kecil (repository ketiga; format edisi/surah berbeda — mapping terpisah).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan berlapis untuk tool harian terpenting.

## F3-E-07 — Alquran firebaseio / bachors → NUS-10 (fallback ketiga, data tertua)

- **Masalah/Peluang:** Lapisan terakhir bila semua di atas gagal. Data tertua, tetapi
  tetap 114 surah lengkap.
- **Provider/API:** `al-quran-8d642.firebaseio.com/data.json` — **VERIFIED** (200,
  85.519 B, 114 surah: arti, asma, audio, jumlah ayat). Batasan: **data lebih tua
  dari NUS-10**; Firebase Realtime DB publik milik perseorangan.
- **Ukuran:** kecil (repository keempat; prioritas terakhir).
- **Risiko:** rendah (hanya dipakai bila 3 di atas gagal).
- **Nilai bagi pengguna:** rendah–sedang — ketahanan ekstrem; nilai nyata hanya saat
  darurat.

## F3-E-08 — Nominatim (langsung) → geocode gateway (CORE-12 `weatherAtPlace`)

- **Masalah/Peluang:** CORE-12 memakai geocode gateway untuk nama kota. Bila gateway
  mati/belum dikonfigurasi, pengguna hanya bisa memasukkan koordinat manual.
- **Provider/API:** Nominatim (`nominatim.openstreetmap.org/search`) —
  **VERIFIED_WITH_LIMITATIONS** (200, geocode Jakarta, 463 B). Batasan: **maks
  1 req/detik**; **UA/Referer wajib**; atribusi OSM; ODbL; **larang autocomplete,
  query sistematis, scraping detail, jual hasil**; aplikasi harus bisa ganti layanan
  tanpa update + proxy/cache disarankan.
- **Ukuran:** kecil–sedang (repository geocode langsung + throttle 1 req/detik +
  atribusi OSM di UI).
- **Risiko:** sedang (pelanggaran usage policy = diblokir; mitigasi: throttle ketat +
  cache + jangan pakai untuk autocomplete — ketik lalu cari, bukan per-karakter).
- **Nilai bagi pengguna:** tinggi — nama kota berfungsi tanpa gateway; prasyarat
  F3-C-07.

## F3-E-09 — BigDataCloud (langsung) → geocode client-side (reverse-geocode)

- **Masalah/Peluang:** Reverse-geocode (koordinat → nama tempat) tanpa kunci untuk
  pelengkap Nominatim; berguna bila Nominatim dibatasi.
- **Provider/API:** BigDataCloud (`api.bigdatacloud.net/data/reverse-geocode-client`) —
  **VERIFIED_WITH_LIMITATIONS** (200, reverse-geocode Jakarta, 2.773 B). Batasan:
  URL docs lama 404 (dokumentasi pindah); batas/lisensi UNVERIFIED.
- **Ukuran:** kecil (endpoint reverse saja; tanpa autocomplete).
- **Risiko:** rendah–sedang (batas/lisensi belum terverifikasi — Fase 11 menilai
  sebelum promosi luas).
- **Nilai bagi pengguna:** rendah–sedang — pelengkap geocode; nilai mandiri kecil.

## F3-E-10 — Sekolah devapi.id (langsung) → NUS-07 Cari Sekolah

- **Masalah/Peluang:** NUS-07 bergantung pada satu host Vercel
  (`api-sekolah-indonesia.vercel.app`). Duplikat sekolah sudah terverifikasi hidup.
- **Provider/API:** API Data Sekolah Seluruh Indonesia (`sekolah.devapi.id/sekolah`) —
  **VERIFIED** (200, 12.423 B, `data[]` sekolah negeri/swasta). Batasan: paginasi
  tidak terdokumentasi pada respons uji; pola paging perlu dicek sebelum dipakai.
- **Ukuran:** kecil (repository kedua + mapping `data[]`; paging dicek dulu).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan pencarian sekolah; keputusan kanonik
  (NUS-07 tetap kanonik — Fase 2 §10; fallback hanya bila kanonik gagal).

## F3-E-11 — Kode Pos vanmason (langsung) → CORE-16 Kode Pos & Wilayah

- **Masalah/Peluang:** CORE-16 bergantung pada satu host (`alamat.thecloudalert.com`).
  Vanmason memberi arah sebaliknya: kode pos → kelurahan/kecamatan.
- **Provider/API:** Kode Pos vanmason (`nbc.vanmason.web.id/service/kodepos/42173`) —
  **VERIFIED** (200, 655 B, kelurahan + kecamatan per kode pos). Batasan: host
  perseorangan (web.id), tanpa SLA.
- **Ukuran:** kecil (repository kedua; arah pencarian berbeda — kode pos sebagai input).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — ketahanan + arah pencarian baru (dari kode pos,
  bukan hanya dari nama).

## F3-E-12 — Lyrics.ovh (langsung) → Lirik azharimm (F3-A-02)

- **Masalah/Peluang:** Lirik azharimm adalah provider tunggal berisiko (4 deployment
  saudara mati). Tanpa fallback, fitur lirik mati bersama providernya.
- **Provider/API:** Lyrics.ovh (`api.lyrics.ovh/v1/{artist}/{title}`) — **VERIFIED**
  (200, lirik "Yellow"). Batasan: butuh artis + judul persis (tanpa pencarian) —
  alurnya: search azharimm dulu (memberi artis+judul) → bila detail gagal, coba
  Lyrics.ovh dengan artis+judul yang sama; batas/lisensi UNVERIFIED.
- **Ukuran:** kecil (bagian dari F3-A-02; dicatat terpisah agar urutan fallback eksplisit).
- **Risiko:** rendah (mekanisme sudah didefinisikan).
- **Nilai bagi pengguna:** sedang — ketahanan fitur lirik.

## F3-E-13 — Jadwal Sholat statically / lakuapik → CORE-15 (cadangan luring saja)

- **Masalah/Peluang:** Satu-satunya fallback sholat + satu-satunya kandidat offline-cache.
  Lihat F3-C-02 untuk detail (file Desember 2026 masih 404).
- **Provider/API:** `cdn.statically.io/gh/lakuapik/jadwalsholatorg/…` —
  **VERIFIED_WITH_LIMITATIONS**. Batasan: file bulanan tidak terjamin terbit;
  cakupan kota mengikuti isi repo.
- **Ukuran:** sedang (bagian dari F3-C-02).
- **Risiko:** sedang (tidak layak sumber utama).
- **Nilai bagi pengguna:** tinggi sebagai cadangan luring — tetapi jujur: nilainya
  terbatas bila file bulan berjalan belum terbit.

## F3-E-14 — EuroRates (langsung) → CORE-13 Kurs (opsional, pasangan EUR saja)

- **Masalah/Peluang:** Lapisan ketiga kurs, khusus pasangan EUR.
- **Provider/API:** EuroRates (`euroratesapi.dev/exchange-rate`) — **VERIFIED** (200,
  kurs EUR lengkap, 29.973 B). Batasan: **hanya pasangan EUR**; dokumentasi minimal
  (halaman docs tidak memuat ketentuan); batas/lisensi UNVERIFIED.
- **Ukuran:** kecil.
- **Risiko:** rendah (opsional; hanya dipakai untuk pasangan EUR bila dua di atas gagal).
- **Nilai bagi pengguna:** rendah — nilai marjinal kecil; **boleh di-skip bila Fase 4
  menilai 2 fallback kurs sudah cukup**.

## F3-E-15 — LibreTranslate langsung → CORE-11 Terjemah (bila gateway mati)

- **Masalah/Peluang:** CORE-11 mati tanpa gateway. Instansi publik LibreTranslate dapat
  dipanggil langsung — tetapi `/translate` (POST) **belum diuji live** di Fase 2.
- **Provider/API:** LibreTranslate (`libretranslate.de`) — **VERIFIED_WITH_LIMITATIONS**
  (hanya GET `/languages` diuji live, 200, 20.936 B). Batasan: `/translate` POST
  tidak diuji — **wajib uji di Fase 13 sebelum dipakai**; instansi publik dapat berubah
  kebijakan; AGPL-3.0; teks pengguna dikirim ke pihak ketiga (privasi — F3-H-03).
- **Ukuran:** sedang (repository langsung + uji POST + consent).
- **Risiko:** sedang–tinggi (endpoint inti belum teruji; jangan jadikan fallback
  "otomatis" sebelum uji lolos).
- **Nilai bagi pengguna:** sedang — terjemahan tanpa gateway; nilai tertunda sampai uji
  POST lolos.

## F3-E-16 — Open-Meteo langsung → CORE-12 Cuaca (HANYA bila non-komersial)

- **Masalah/Peluang:** Cuaca langsung tanpa gateway — tetapi **terikat keputusan
  komersial** (F3-D-01).
- **Provider/API:** Open-Meteo (`api.open-meteo.com/v1/forecast`) —
  **VERIFIED_WITH_LIMITATIONS** (200, 25,6 °C/92% Jakarta). Batasan: **non-komersial
  saja + CC BY 4.0 + <10.000/hari, 5.000/jam, 600/menit**; aplikasi berlangganan/
  beriklan = komersial → wajib langganan berbayar; atribusi wajib.
- **Ukuran:** kecil (repository langsung + guard komersial di kode: jangan panggil
  langsung bila flag monetisasi aktif).
- **Risiko:** tinggi bila keputusan komersial belum diambil (pelanggaran lisensi);
  rendah bila keputusan sudah ada dan guard diterapkan.
- **Nilai bagi pengguna:** tinggi bila non-komersial (cuaca tanpa gateway); **dilarang
  bila monetisasi** — keputusan Fase 4/11 adalah prasyarat.

---

## Catatan implementasi (untuk Fase 6)

- Fallback **bukan** "coba semua sekaligus": urutan per fungsi pada tabel di atas adalah
  kontrak (kanonik → fallback 1 → 2 → 3), dengan penanda sumber di hasil
  ("via gateway" / "langsung: {provider}").
- Fallback otomatis memerlukan registry + health tracking (F3-F-04); sebelum itu ada,
  fallback dapat berupa tombol "coba sumber lain" (F3-G-04) — jangan membangun
  otomatisasi di atas arsitektur yang belum ada.
- E-14 boleh di-skip; E-07 hanya untuk darurat; E-15/E-16 tertunda sampai prasyarat
  (uji POST / keputusan komersial) dipenuhi.

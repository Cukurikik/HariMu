# 03 — Peluang UX (Fase 3, Agent 3)

> **Status:** Analisis selesai, 2026-12-01.
> **Sumber bukti:** `02-API-VERIFICATION.md` + `02-API-VERIFICATION-RESULTS.json`
> (2026-12-01), `00-BASELINE.md` §2.3, §7, §8 (navigasi, settings, design system).
> **Katalog kanonik:** `03-FEATURE-OPPORTUNITIES.md` (kategori G, proposal F3-G-01..09).
> Teks proposal di dokumen ini sama verbatim dengan katalog; bila terjadi selisih,
> katalog yang berlaku.
> **Lingkup:** analisis + dokumentasi saja. Tidak ada file aplikasi yang diubah.
> Desain rinci adalah pekerjaan Fase 12 (Agent 12); dokumen ini mencatat peluang
> yang ditemukan dari sisi API, bukan audit UX umum (itu Fase 5/12).

## Ringkasan

| ID | Peluang UX | Terkait | Ukuran | Risiko | Nilai |
|---|---|---|---|---|---|
| F3-G-01 | Penempatan tool baru (tanpa grup baru) | 17 fitur A | sedang | rendah | sedang |
| F3-G-02 | Sorotan "Baru" + pencarian | 17 fitur A | kecil | rendah | sedang |
| F3-G-03 | Kesegaran data di UI | Semua API | kecil–sedang | rendah | sedang–tinggi |
| F3-G-04 | Error state + "coba provider lain" | Semua API | sedang | rendah–sedang | sedang–tinggi |
| F3-G-05 | Onboarding gateway + mode tanpa-gateway | 26 tool cloud | sedang | rendah–sedang | tinggi |
| F3-G-06 | Penanda bahasa + terjemahkan hasil | Konten EN | kecil–sedang | rendah | sedang |
| F3-G-07 | Loading/empty/retry konsisten | Tool baru | kecil | rendah | sedang |
| F3-G-08 | Aksesibilitas hasil API | Tool baru | kecil | rendah | sedang |
| F3-G-09 | Diagnostik provider di Pengaturan | Semua API | sedang | rendah | sedang |

**Konteks navigasi existing** (baseline §2.3): 5 tab — Beranda, Katalog, Favorit,
Riwayat, Pengaturan. Nusantara **bukan** tab (dibuka dari kartu grup di Beranda).
`HariMuAppShell`: `NavigationBar` portrait, `NavigationRail` untuk lebar ≥600dp /
landscape. Pola eksekusi UI ada 3 grammar: A — Quick Tool (`ToolScreen`), B — Workbench
Studio, C — Async Job (`ProgressSheet` + `ToolResultCard`). Tool API baru memakai
grammar A (Quick Tool) kecuali bila ada alasan kuat — sama seperti 12 tool NUS.

---

## F3-G-01 — Penempatan tool baru (grup CORE/NUSANTARA; tanpa grup baru)

- **Masalah/Peluang:** 17 fitur baru (kategori A) harus ditempatkan tanpa mengacaukan
  navigasi (5 tab: Beranda, Katalog, Favorit, Riwayat, Pengaturan; Nusantara bukan tab).
  Grup baru tanpa justifikasi dilarang (direktif).
- **Provider/API:** — (keputusan IA, bukan provider).
- **Usulan penempatan:** CORE: Wikipedia (A-01), Kuis Trivia (A-03), Matahari (A-04),
  Info Pangan (A-05), Inspirasi Harian (A-14), Data Negara (A-15), Elevasi (A-17);
  NUSANTARA: Gempa Global (A-06), Hasil Liga (A-07), Data F1 (A-08);
  AUDIO: Lirik (A-02), Radio (A-09), Metadata Musik (A-10), Cek Tata Bahasa (A-11,
  berbasis teks — atau CORE; putuskan di Fase 12);
  CORE (cuaca): Radar (A-13 — bila diputuskan), Data Penerbangan (A-12 — atau grup
  baru? tidak — CORE).
- **Ukuran:** sedang (keputusan Fase 12; implementasi mengikuti tiap tool).
- **Risiko:** rendah (keputusan, bukan kode).
- **Nilai bagi pengguna:** sedang — tool baru yang tidak ditemukan = tool yang tidak ada.

## F3-G-02 — Sorotan "Baru" di Beranda + pencarian (discoverability)

- **Masalah/Peluang:** 182 tool sudah sulit ditemukan; 17 tool baru akan tenggelam
  tanpa sorotan. Pencarian registry sudah ada (tokenisasi + peringkat 0–4) — tetapi
  tidak ada cara melihat "apa yang baru".
- **Provider/API:** —.
- **Ukuran:** kecil (badge "Baru" + seksi sorotan di Beranda + indeks pencarian
  mencakup tool baru sejak hari pertama).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — tool baru langsung terlihat; nilai turun bila
  badge tidak pernah dicabut (atur kedaluwarsa badge, mis. 2 rilis).

## F3-G-03 — Kesegaran data di UI (tanggal + sumber di setiap hasil API)

- **Masalah/Peluang:** Hasil API tidak selalu menampilkan kapan datanya diambil.
  Kurs menampilkan tanggal (CORE-13 sudah); cuaca/gempa/kamus tidak selalu. Data basi
  (mis. C04 bulan lalu, cache lama) harus terlihat sebagai basi — Aturan 4.
- **Provider/API:** semua (penanda "data per {tanggal/waktu} • sumber {provider}").
- **Ukuran:** kecil–sedang (komponen hasil bersama + field waktu di repository).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang–tinggi — kejujuran data adalah kepercayaan; tanpa
  ini, cache (F3-F-02) menjadi sumber kebingungan.

## F3-G-04 — Error state yang membedakan penyebab + tombol "coba provider lain"

- **Masalah/Peluang:** Layar Nusantara sudah punya kartu error + tombol coba lagi —
  tetapi tidak membedakan "tidak ada internet" vs "provider mati" vs "rate limit".
  Pengguna menekan "coba lagi" berulang kali untuk provider yang mati.
- **Provider/API:** semua (memakai pemetaan F3-F-09 + registry F3-F-04).
- **Ukuran:** sedang (3 varian error + aksi kontekstual: "coba cadangan" bila fallback
  tersedia; "periksa koneksi" bila offline; "coba lagi nanti" bila 429).
- **Risiko:** rendah–sedang.
- **Nilai bagi pengguna:** sedang–tinggi — error yang dapat ditindaklanjuti mengubah
  frustrasi menjadi "oh, pakai cadangan saja".

## F3-G-05 — Onboarding gateway + mode tanpa-gateway untuk tool ber-fallback

- **Masalah/Peluang:** 26 tool cloud mati dengan `ai_not_configured` bila gateway belum
  disiapkan; tidak ada panduan di aplikasi untuk menyiapkan gateway (URL ditempel
  manual di Pengaturan → AI Gateway). Pengguna baru melihat 4 tool utilitas
  (CORE-11/12/13/14) mati tanpa tahu mengapa.
- **Provider/API:** gateway + fallback langsung (F3-E-01/E-03/E-15/E-16).
- **Ukuran:** sedang (kartu penyiapan gateway di Beranda/Pengaturan + penjelasan
  "tool ini bekerja tanpa gateway" bila fallback tersedia + tautan ke panduan).
- **Risiko:** rendah–sedang (jangan memaksa pengguna menyiapkan gateway untuk tool
  yang punya fallback — urutan: fallback dulu, gateway sebagai peningkatan).
- **Nilai bagi pengguna:** tinggi — aktivasi: dari "4 tool mati" menjadi "4 tool
  berfungsi, 22 tool cloud menunggu penyiapan".

## F3-G-06 — Penanda bahasa + terjemahkan hasil (konten Inggris)

- **Masalah/Peluang:** Open Trivia, Wikipedia EN, JokeAPI, dan sebagian kamus
  mengembalikan konten Inggris. Pengguna Indonesia mendapat konten yang tidak
  dipahami tanpa penanda.
- **Provider/API:** Open Trivia, Wikipedia EN, JokeAPI (semua VERIFIED) + CORE-11
  (terjemah) sebagai aksi lanjutan.
- **Ukuran:** kecil–sedang (badge bahasa di hasil + tombol "terjemahkan" yang
  memanggil CORE-11; tanpa terjemahan otomatis — pengguna memilih).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — konten Inggris menjadi dapat dipakai, bukan
  diabaikan.

## F3-G-07 — Loading / empty / retry konsisten untuk tool API baru

- **Masalah/Peluang:** Pola Nusantara sudah benar (loading, kartu error + coba lagi,
  teks id/en, catatan sumber) — tetapi setiap tool baru berisiko mengulang dari nol
  atau menyimpang. Aturan design system sudah ada (tanpa angka/progres palsu).
- **Provider/API:** semua tool baru.
- **Ukuran:** kecil (checklist pola + reuse komponen `ToolScreen`/`ToolResultCard`;
  tanpa komponen baru bila reuse disiplin).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — konsistensi adalah kepercayaan; loading palsu
  adalah pelanggaran Aturan 4.

## F3-G-08 — Aksesibilitas hasil API (TalkBack, ukuran teks, kontras)

- **Masalah/Peluang:** Hasil API adalah teks dinamis (daftar, definisi, lirik) —
  berisiko tidak terbaca TalkBack bila memakai komponen kustom tanpa `semantics`.
  Aturan design system sudah mewajibkan target sentuh ≥48dp dan
  `collectAsStateWithLifecycle()` (beberapa layar masih memakai `collectAsState()` —
  baseline §8).
- **Provider/API:** semua tool baru.
- **Ukuran:** kecil (audit aksesibilitas per layar baru; tanpa perubahan arsitektur).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — pengguna TalkBack mendapat hasil yang sama
  dengan pengguna lain.

## F3-G-09 — Diagnostik provider di Pengaturan (kesehatan, terakhir dicek)

- **Masalah/Peluang:** Sama dengan F3-F-10 dari sisi pengguna: pengguna tidak tahu
  provider mana yang mati dan sejak kapan. Lihat F3-F-10 (implementasi) — di sini
  dicatat sebagai kebutuhan UX: layar yang jujur dan dapat dibaca pengguna biasa,
  bukan log teknis.
- **Provider/API:** semua.
- **Ukuran:** sedang (bagian dari F3-F-10).
- **Risiko:** rendah.
- **Nilai bagi pengguna:** sedang — transparansi + jalan keluar.

---

## Catatan untuk Fase 12

- Grammar UI: tool API baru memakai **grammar A (Quick Tool)** — sama seperti
  12 tool NUS. Grammar B (Workbench Studio) hanya bila ada canvas/editor; grammar C
  (Async Job) hanya bila job berat/lama (radio streaming bukan job — pemutar, bukan
  `ToolJobWorker`).
- Aturan keras design system berlaku untuk semua layar baru: tanpa gradien/blur/
  glassmorphism; tanpa kartu-dalam-kartu; tanpa emoji di judul/badge; tanpa string
  hardcode (wajib `strings.xml` id+en); target sentuh ≥48dp; `LazyColumn`/`LazyRow`
  wajib `key` + `contentType`; tanpa I/O sinkron di komposisi.
- F3-G-05 adalah UX dengan dampak aktivasi terbesar; F3-G-04 adalah UX dengan
  dampak retensi terbesar saat provider mati (dan provider komunitas *akan* mati —
  19/102 di sapuan 2026-11-26).

# FASE 11 — PRIVACY REVIEW

**Tanggal:** 2026-12-01 · **Agen:** Agent 11 (Security Engineer) · **Ruang lingkup:** semua integrasi API baru dan yang diubah di Fase 7–10 — data apa yang keluar dari perangkat, ke mana, atas dasar apa, dan berapa lama disimpan.

**Ringkasan satu baris:** sebelum Fase 11, 3 tool langsung mengirim data pengguna (teks pencarian, koordinat presisi, barcode) tanpa consent dan dialog consent menampilkan host yang salah; keduanya diperbaiki. Tidak ada pengumpulan data baru, tidak ada izin baru, tidak ada pengiriman log ke pihak ketiga.

## 1. Prinsip yang dipakai

1. **Consent mengikuti data, bukan jalur.** Tool yang mengirim data pengguna ke luar perangkat wajib meminta consent — ke gateway maupun ke API langsung. (Perubahan doktrin Fase 7B, lihat §3.)
2. **Destinasi harus jujur.** Dialog consent menampilkan provider yang benar-benar menerima data, bukan host gateway bila data tidak ke gateway.
3. **Minimal.** Tool hanya mengirim data yang diperlukan untuk fungsinya; tidak ada identifikasi perangkat yang dikirim ke provider langsung (tidak ada install ID, tidak ada token) — kecuali gateway, yang memakai token instal sebagai identitas + kuota.
4. **Lokal dulu.** Consent, cache, dan riwayat tersimpan lokal; tidak ada analitik pihak ketiga.

## 2. Data yang dikirim per tool (Fase 7–10)

### 2.1 Tool baru Fase 7B/7C/8 — dengan consent

| Tool | Data yang dikirim | Destinasi | Consent | Alasan |
|---|---|---|---|---|
| CORE-17 Wikipedia | Teks pencarian + bahasa | `wikipedia.org` | **Wajib (baru, S-6)** | Kueri adalah input pengguna |
| CORE-19 Matahari Terbit/Terbenam | Lintang + bujur presisi | `api.sunrise-sunset.org` | **Wajib (baru, S-6)** | Koordinat presisi = data lokasi sensitif |
| CORE-20 Info Produk Pangan | Barcode produk | `world.openfoodfacts.org` | **Wajib (baru, S-6)** | Barcode adalah input pengguna |
| CORE-13 Kurs, CORE-14 Kamus | Kueri (via gateway atau langsung Frankfurter / Free Dictionary) | Gateway atau provider fallback | Wajib (sudah ada) | Kueri pengguna |
| CORE-15 Sholat, CORE-16 Kode Pos | Nama kota / kata kunci alamat | `api.myquran.com`, `alamat.thecloudalert.com` (+ fallback) | Wajib (sudah ada) | Input pengguna |

### 2.2 Tool baru Fase 7B/7C — tanpa consent (tidak ada data pengguna)

| Tool | Data yang dikirim | Destinasi | Consent | Alasan |
|---|---|---|---|---|
| CORE-18 Trivia | Tidak ada (hanya parameter kategori/kesulitan/jumlah soal dari pilihan katalog) | `opentdb.com` | Tidak perlu (S-6, eksplisit) | Hanya membaca soal publik; pilihan katalog bukan data pribadi |
| CORE-21 Inspirasi Harian | Tidak ada | `icanhazdadjoke` (via `/slack`) | Tidak perlu | Hanya membaca konten publik |
| NUS-13 Gempa Global (USGS) | Tidak ada | `earthquake.usgs.gov` | Tidak perlu | Hanya membaca data publik |
| CORE-22 Sepak Bola Jerman | Tidak ada (liga/musim dari katalog) | OpenLigaDB | Tidak perlu | Hanya membaca data publik |
| CORE-23 Formula 1 | Tidak ada (musim dari katalog) | Jolpica | Tidak perlu | Hanya membaca data publik |
| CORE-24 Radio Internet | Tidak ada (pilihan stasiun dari katalog) | Radio Browser (mirror de1/de2/nl1) | Tidak perlu | Streaming langsung; tidak ada unduhan |

### 2.3 Tool gateway (CORE-11/12 dan semua tool AI)

Prompt + berkas pilihan pengguna dikirim ke AI Gateway yang dikonfigurasi, dengan token instal sebagai header `Authorization: Bearer`. Consent sudah wajib sebelum Fase 11 dan tidak berubah. Gateway tidak menerima data dari tool langsung — pemisahan ini ditegakkan oleh `ToolWorkspaceValidator` dan `AiToolGatewayCard` (kartu gateway tidak ditampilkan untuk tool langsung, §3).

## 3. Consent (S-6) — apa yang berubah

### Masalah (dibuktikan)

1. **Tiga tool mengirim data pengguna tanpa consent.** `DiscoveryTools.kt` memberi `requiresUploadConsent = false` untuk CORE-17 (teks pencarian), CORE-19 (koordinat presisi), CORE-20 (barcode). Doktrin Fase 7B di `ToolModels.kt` membenarkan ini ("tool API langsung tidak pernah menyentuh gateway, jadi false") — doktrin itu salah secara privasi: consent melindungi data pengguna yang keluar dari perangkat, bukan melindungi gateway.
2. **Pola terbalik.** CORE-18 Trivia tidak mengirim data apa pun tetapi justru wajib consent (default `true`), sementara tiga tool di atas yang mengirim data tidak wajib consent.
3. **Dialog menampilkan destinasi yang salah.** `ToolScreen.kt` selalu memanggil `UploadConsentDialog` dengan `gatewayUrl = settings.aiGatewayUrl`, sehingga untuk tool langsung dialog menampilkan "Host: <gateway>" padahal data pergi ke Wikipedia / sunrise-sunset.org / Open Food Facts. Body dialog versi ID juga jauh lebih samar ("Setujui unggahan ke cloud?") daripada versi EN.

### Perbaikan

- **Doktrin baru** di `ToolModels.kt`: consent wajib bila tool mengirim data pengguna ke provider mana pun; opt-out (`false`) hanya bila tool tidak mengirim data pengguna. Default tetap `true`.
- **Properti baru** `Tool.consentDestination: String?` (default null = gateway). Diisi untuk CORE-17 (`wikipedia.org`), CORE-19 (`api.sunrise-sunset.org`), CORE-20 (`world.openfoodfacts.org`).
- **CORE-18** kini opt-out eksplisit lewat parameter baru `DedicatedTool.requiresUploadConsent = false` (dengan komentar alasan).
- **Dialog jujur:** `UploadConsentDialog` menerima `directDestination`; bila diisi, menampilkan destinasi itu + body khusus direct ("Data yang Anda masukkan akan dikirim ke penyedia di atas." / EN "The data you enter will be sent to the provider above."). `ToolScreen` meneruskan `tool.consentDestination`.
- **Kartu gateway** (`AiToolGatewayCard`) tidak lagi ditampilkan untuk tool langsung dengan `consentDestination` — sebelumnya kartu itu muncul untuk CORE-17/19/20 setelah mereka menjadi wajib-consent, padahal mereka tidak memakai gateway.
- **Body dialog gateway versi ID** diperbaiki agar setara EN: "Prompt atau berkas pilihan Anda akan dikirim ke gateway AI Cloudflare yang Anda konfigurasikan."
- **Penegakan:** gate tetap di `ToolWorkspaceValidator.kt:491` (`requiresNetwork && requiresUploadConsent && !hasUploadConsent`) + tombol Run di `ToolWorkspaceSections.kt:579` memeriksa `AiClient.hasUploadConsent()` sebelum eksekusi. Tidak ada jalur eksekusi tool lain yang melewati gate ini.
- **Regression test:** `SecurityConsentPolicyTest` (tabel consent + invarian "destinasi ⇒ wajib consent" untuk semua 191 tool + validasi state OAuth).

### Yang TIDAK berubah

- Consent adalah satu flag perangkat (`ai_upload_consent`), bukan per provider — pengguna menyetujui "pengiriman data ke luar perangkat" secara umum, dengan destinasi ditampilkan per tool saat dialog muncul. Pemisahan consent per provider adalah pekerjaan Fase 12 bila pemilik menginginkannya.
- Nilai consent tidak ikut backup/restore (sengaja — perangkat baru harus meminta ulang).

## 4. Retensi data

| Data | Disimpan di mana | Retensi | Catatan |
|---|---|---|---|
| Token instal (tersegel) | DataStore `ai_install_token_sealed` | Sampai logout/401/clear, TTL 30 hari | S-1: tersegel SecretBox; tidak ikut backup |
| Consent | DataStore `ai_upload_consent` | Sampai diubah pengguna | Tidak ikut backup |
| Cache API | Room `api_cache` | TTL per kelas: STATIC 30 hari, DAILY 24 jam, RATES 12 jam, DICTIONARY 7 hari, GEOCODE 30 hari, SHORT 15 menit; maks 1 MB/entri, 50 MB total, LRU | Entri kedaluwarsa dipertahankan untuk penyajian luring (C-05 §5); "hapus cache API" tersedia di diagnostik (dengan konfirmasi) |
| Riwayat tool | Room `history` (+ berkas output di storage aplikasi) | Sampai pengguna menghapus | `textOutput` dapat berisi teks pengguna (terjemahan, teks AI) — plaintext, sama seperti berkas outputnya. Alasan SQLCipher ditolak, lihat Security Review §1 S-2 |
| Favorit / kota terakhir | DataStore + Room | Sampai diubah/dihapus | Data minim (nama kota, ID tool) |
| Kredensial cloud | `credentials.bin` tersegel SecretBox | Sampai diputus pengguna | Tidak pernah dicatat di log; tidak ikut backup `.omni` |
| Log jaringan | Logcat debug saja | Tidak persisten | Tanpa query string, tanpa header, tanpa token, tanpa body input pengguna (C-14) |
| Diagnostik API | Layar Pengaturan (read-only) | Tidak dikirim ke mana pun | Tanpa aksi destruktif kecuali hapus cache |

## 5. Privasi provider pihak ketiga

Provider langsung tidak menerima identitas perangkat, token, atau data lain selain yang tercantum di §2. Yang perlu dicatat:

| Provider | Kebijakan privasi / lisensi yang relevan |
|---|---|
| Wikipedia (Wikimedia) | Konten CC BY-SA; kueri pencarian tidak memerlukan akun; tidak ada data pribadi yang dikirim selain kueri itu sendiri |
| Open Food Facts | Data produk ODbL; barcode dikirim sebagai kueri |
| sunrise-sunset.org | Layanan gratis tanpa kunci; koordinat dikirim sebagai parameter kueri (terlihat di URL — tetapi `RedactedLoggingInterceptor` tidak mencatat query string) |
| Nominatim (OSM) | ODbL; maks 1 req/detik; User-Agent `HariMu/1.0` dikirim (identifikasi aplikasi, bukan pengguna) |
| Open-Meteo (hanya via gateway, geocoding default) | Lisensi gratis non-komersial — tindak lanjut K1, lihat Security Review §7 |
| AI Gateway (Cloudflare Worker, milik pemilik) | Prompt + berkas + token instal; rate limit 30/menit + kuota harian 20 per instal; token dapat dicabut server-side |
| Lyrics.ovh / azharimm | **Diizinkan (K4 = D, 2026-12-01)** — belum diimplementasikan; penjadwalan oleh Agent 0 / fase berikutnya; syarat H-08 berlaku saat implementasi (atribusi, tanpa simpan ke berkas, tanpa redistribusi). Risiko takedown/klaim diterima pemilik — lihat rekomendasi K4 di Security Review §6 |

**Atribusi:** semua tool langsung menampilkan sumber datanya di hasil (H-07, diterapkan Fase 7B); CORE-13/14 menandai sumber ("Sumber: via gateway" / "Sumber: langsung, …").

## 6. Hal terbuka (serahan ke Fase 12)

1. **Label destinasi dialog consent untuk tool langsung lama** (NUS-01..12, CORE-15/16): masih menampilkan host gateway. Mereka sudah wajib consent (default `true`); yang kurang hanya label destinasi per tool (`consentDestination`). Perlu pengisian per tool + uji.
2. **Consent per provider** (bukan satu flag perangkat) — bila pemilik menginginkan granularitas lebih, ini pekerjaan desain Fase 12.
3. **K4 diputuskan D (2026-12-01 20:12 WIB)** — A-02/E-12 diizinkan, penjadwalan implementasi oleh Agent 0 / fase berikutnya; syarat H-08 wajib saat implementasi.
4. **K2** menunggu (kunci API berbayar P2; terkait opsi Musixmatch bila pemilik memilihnya).

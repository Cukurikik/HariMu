# 02 — Katalog Fitur HariMu

**Legenda engine:** `M3` Media3/MediaCodec · `FF` FFmpeg · `NAT` API Android native · `LIB` library pihak ketiga · `ML` model on-device (unduhan) · `CL` cloud via Cloudflare Worker
**Fase:** lihat kolom Fase per baris (P0–P19)
**Status:** ⬜ belum · 🟨 sedang · ✅ selesai (agent wajib memperbarui kolom ini)
**Risiko:** 🟢 rendah · 🟡 sedang · 🔴 tinggi/perlu keputusan
**Widget layar utama (G2-C, bukan tool — registry tidak berubah oleh G2-C):** Sholat Berikutnya + Job Berjalan (Glance 1.2.0), lihat `docs/feature-gaps/G2-C-IMPLEMENTATION.md`.

---

## 1. Core Engines, AI, Perekam & Utilitas

| ID | Tool | Engine | Fase | Risiko | Status | Catatan |
|---|---|---|---|---|---|---|
| CORE-01 | Pro Video Editor | M3+FF | P5 | 🟡 | ✅ | Timeline: susun klip, trim, kecepatan, rotasi, gabung; simpan ke Room |
| CORE-02 | Prompt Video Gen | CL | P11 | 🟡 | ✅ (cloud, butuh gateway+kunci) | Job async, polling, biaya & kuota |
| CORE-03 | Generate Speech (TTS) | CL | P11 | 🟢 | ✅ (perangkat + 5 suara cloud) | 5 suara, output WAV |
| CORE-04 | Analyze Images | CL | P11 | 🟢 | ✅ (cloud, butuh gateway+kunci) | Gambar + pertanyaan → jawaban |
| CORE-05 | Screen Recorder | NAT | P14 | 🟡 | ✅ | MediaProjection + FGS `mediaProjection`; resolusi/fps/bitrate; MP4(H.264/AAC) default, WebM(VP8/Opus) API 29+; audio mic/internal(AudioPlaybackCapture)/keduanya; notifikasi jeda/stop + overlay opsional; persetujuan per sesi (Android 14+). Batas: tanpa multipart/fallback codec; audio internal tergantung izin aplikasi sumber |
| CORE-06 | Voice Recorder | NAT | P14 | 🟢 | ✅ | AudioRecord 44,1/48 kHz + FFT 40 pita live; jeda/lanjut; WAV streaming, AAC(M4A), Opus(WebM API 29+); FGS `microphone`; fokus audio otomatis menjeda. Batas: deteksi panggilan lewat fokus audio (bukan READ_PHONE_STATE) |
| CORE-07 | Key Vault | NAT | P14 | 🟡 | ✅ | AES 128/256 AndroidKeyStore non-ekspor; RSA 2048/3072/4096 & ECDSA P-256/384/521 dengan private key disegel kunci master Keystore; ekspor PEM digerbangi kredensial perangkat; enkripsi/dekripsi berkas AES-GCM; tanda tangan SHA256withRSA/ECDSA + verifikasi. Batas: gerbang di UI, bukan `setUserAuthenticationRequired` |
| CORE-08 | Workspace Backup (.omni) | NAT | P14 | 🟢 | ✅ | ZIP + `manifest.json` skema 2; setelan/favorit/riwayat (+ metadata kunci); enkripsi `OMNIENC2` AES-GCM, PBKDF2-HMAC-SHA256 310k; impor menerima `OMNIENC1` & ZIP v1 lalu migrasi. Batas: private key tidak diekspor; maks 500 riwayat |
| CORE-09 | Settings & Cloud Connections | LIB | P2 (UI) / P14 (cloud) | 🟡 | ✅ | S3/R2 SigV4 PUT (path-style), Drive OAuth PKCE scope `drive.file`, Dropbox OAuth PKCE, REST kustom; kredensial disegel SecretBox (AES-256-GCM Keystore); tes koneksi; antrean unggah persisten + retry 2s/8s/30s (3×); tombol “Unggah ke cloud” di ResultCard. Batas: tanpa multipart >5 GB, tanpa resumable Drive, token refresh manual-trigger |
| CORE-10 | AI Chat | CL | P15 | 🟢 | ✅ (butuh gateway) | Sebelumnya ID `CORE-05` bertabrakan dengan Screen Recorder sehingga tool tidak pernah terdaftar; ID dipindah di Fase 15 |
| CORE-11 | AI Translate | CL | P15 | 🟢 | ⛔ DIBLOKIR | Sebelumnya `CORE-06` (bentrok Voice Recorder). Provider: LibreTranslate-compatible/LLM di gateway; hasil MOCK ditandai. **DIBLOKIR sejak Fase 13 (2026-12-02): LibreTranslate publik kini wajib API key (POST tanpa key → 400) dan gateway `/v1/translate` produksi menjawab 501 `provider_not_configured`; translate tetap mati sampai owner memutuskan langkah (A) — ditunda owner 2026-12-02, lihat `docs/public-api-expansion/00-OWNER-DECISIONS.md` (K3). Jangan klaim translate berfungsi.** |
| CORE-12 | AI Weather | CL | P15 | 🟢 | ✅ (butuh gateway) | Sebelumnya `CORE-07` (bentrok Key Vault). Menerima nama kota (geocoding Open-Meteo) atau `lat,lon`; atribusi CC BY 4.0. **Catatan lisensi (2026-12-01): API gratis Open-Meteo hanya non-komersial; owner memutuskan HariMu komersial (K1), jadi geocoding default gateway (`geocoding-api.open-meteo.com`) TIDAK berlisensi untuk pemakaian ini sampai owner memilih: langganan berbayar / ganti provider / self-host — keputusan masih menunggu, lihat `docs/public-api-expansion/00-OWNER-DECISIONS.md`.** |
| CORE-13 | Konversi Mata Uang | CL | P15 | 🟢 | ✅ (butuh gateway) | Kurs referensi Frankfurter (bank sentral) + tanggal; cache 12 jam di Worker. Bukan kurs live |
| CORE-14 | Kamus | CL | P15 | 🟢 | ✅ (butuh gateway) | dictionaryapi.dev/Wiktionary (CC BY-SA), 12 bahasa, cache 7 hari; kegagalan provider ditampilkan sebagai kegagalan |
| CORE-15 | Jadwal Sholat | REST | P16 | 🟢 | ✅ | Quran API ID (`api.myquran.com`, tanpa kunci) — cari kota/kabupaten lalu tampilkan jadwal hari ini; entri katalog `docs/DATA_PUBLIC_API_INDONESIA_NONE.json` ("Quran API ID"). Batas: jadwal mengikuti tanggal perangkat, butuh internet |
| CORE-16 | Cari Kode Pos & Wilayah | REST | P17 | 🟢 | ✅ | Indonesian Address Provider API (`alamat.thecloudalert.com`, tanpa kunci, MIT) — satu pencarian kata kunci mengembalikan desa/kelurahan + kecamatan + kab/kota + provinsi + kode pos; entri katalog `docs/DATA_PUBLIC_API_INDONESIA_NONE.json` ("API alamat Desa Kelurahan, kecamatan, kabkota, dan kodepos"). Hasil kosong ditampilkan sebagai "tidak ditemukan", bukan error |
| CORE-17 | Wikipedia | REST | 7B | 🟢 | ✅ | Wikipedia id/en (tanpa kunci): Action API untuk pencarian + REST `page/summary` untuk ringkasan artikel; atribusi CC BY-SA 4.0. Batas: ringkasan bisa kosong untuk sebagian artikel |
| CORE-18 | Kuis Trivia | REST | 7B | 🟢 | ✅ | Open Trivia DB (`opentdb.com`, tanpa kunci); layar khusus: kategori/kesulitan/jumlah 5-20, jawaban diacak, skor. Batas: soal bahasa Inggris |
| CORE-19 | Matahari Terbit/Terbenam | REST | 7B | 🟢 | ✅ | `api.sunrise-sunset.org` (tanpa kunci); koordinat via param, default Jakarta; waktu UTC dikonversi ke zona perangkat. Batas: tanggal hari ini saja |
| CORE-20 | Info Produk Pangan | REST | 7B | 🟢 | ✅ | Open Food Facts v3 (`world.openfoodfacts.org`, tanpa kunci); lookup barcode 8-14 digit; nutrisi/100 g, Nutri-/Eco-Score, NOVA, alergen; atribusi ODbL + peringatan periksa kemasan. Batas: tanpa pencarian (endpoint v3 search 503 saat verifikasi), tanpa pemindai |
| CORE-21 | Inspirasi Harian | REST | 7B | 🟢 | ✅ | Bundle 6 provider tanpa kunci (Advice Slip, Zen Quotes, JokeAPI safe-mode, icanhazdadjoke, Cat Facts, Dog Facts); gagal 1 provider lalu coba 1 lagi. Batas: tanpa Quotable/Official Joke (UNAVAILABLE) |
| CORE-22 | Sepak Bola Jerman | REST | 7C | 🟢 | ✅ | OpenLigaDB (`api.openligadb.de`, tanpa kunci); hasil Bundesliga/2. Bundesliga/3. Liga per pekan (1-34) per musim; skor akhir dari "Endergebnis". Batas: khusus liga Jerman (cakupan liga lain tidak diverifikasi) |
| CORE-23 | Formula 1 | REST | 7C | 🟢 | ✅ | Jolpica (`api.jolpi.ca`, tanpa kunci, data format Ergast — Ergast asli sudah tutup); jadwal musim + hasil per seri (1-24): posisi, pembalap, konstruktor, grid, lap, status, poin. Batas: tanpa kualifikasi/lap tercepat |
| CORE-24 | Radio Internet | REST | 7C | 🟢 | ✅ | Radio Browser (`de1/de2/nl1.api.radio-browser.info`, tanpa kunci); stasiun terpopuler + cari nama, putar stream langsung via ExoPlayer (tanpa unduhan). Batas: host `www` mengembalikan HTML SPA — tidak dipakai; kualitas stream tergantung stasiun |
| CORE-25 | QR Code Generator & Scanner | LIB | G1-A | 🟢 | ✅ | ZXing core 3.5.4 + CameraX 1.7.0, on-device; generate QR teks/URL/Wi-Fi, scan kamera/galeri; simpan PNG, bagikan. Peringatan Wi-Fi QR: kata sandi ikut terbagi |
| CORE-26 | Password Generator | NAT | G1-A | 🟢 | ✅ | SecureRandom; panjang 4–128, kelas karakter, passphrase Bahasa Indonesia (64 kata), cek kekuatan + entropi. Kata sandi hanya di memori + clipboard — tidak pernah disimpan |
| CORE-27 | Lirik Lagu | REST | G2-A | 🟢 | ✅ | azharimm (primer) + Lyrics.ovh (fallback E-12); cari lirik lagu, atribusi provider+judul+artis di setiap tampilan, lirik tidak pernah disimpan ke berkas output (H-08, keputusan K4: terapkan apa adanya). Batas: azharimm deployment tunggal (fallback wajib); Lyrics.ovh butuh artis + judul persis |
| CORE-28 | Pencari Duplikat | NAT | G2-E | 🟢 | ✅ | SHA-256 streaming on-device; pindai outputs + recordings, kelompokkan berkas ber-hash sama, hapus salinan hanya setelah konfirmasi (default: semua kecuali yang tertua); berkas job aktif/antrean unggah dilindungi; ringkasan ukuran per grup tool + cache temp. Batas: tidak memindai cache temp untuk duplikat (hanya dilaporkan ukurannya); tidak menyentuh MediaStore/SAF |
| CORE-29 | Cek Tata Bahasa | CL | G2-F | 🟡 | ✅ | LanguageTool via AI Gateway (`POST /v1/grammar-check`, kuota 1/chunk) + fallback langsung `api.languagetool.org/v2/check` (tanpa kunci); 13 bahasa (default `en-US` eksplisit, `auto` tersedia); teks dipecah per 20.000 karakter (maks total 100.000); hasil txt + saran per aturan. Batas: Bahasa Indonesia TIDAK didukung provider (400 live); `auto` pada teks Indonesia salah deteksi Esperanto; tier gratis 20 req/menit, 75.000 karakter/menit — aktivasi penuh butuh verifikasi batas/self-host (lihat `docs/feature-gaps/G2-F-IMPLEMENTATION.md`) |
| CORE-30 | Data Negara | CL | G2-H | 🟢 | ✅ | World Bank API via AI Gateway (`POST /v1/country-data`, kuota 1/permintaan) + fallback langsung `api.worldbank.org/v2` (tanpa kunci); profil negara (ibu kota, kawasan, tingkat pendapatan) + 6 indikator WDI (populasi, PDB, PDB per kapita, harapan hidup, populasi perkotaan, pengangguran); deret 5 tahun + grafik batang teks; hasil txt + atribusi CC BY 4.0. Batas: tanpa sidik jari/sumber lain — hanya World Bank (REST Countries DITOLAK, v5 butuh kunci); data tahunan, tahun terbaru berbeda per indikator; provider tidak mendokumentasikan batas laju (batas sopan klien 60/menit) (lihat `docs/feature-gaps/G2-H-IMPLEMENTATION.md`) |
| CORE-31 | Radar Cuaca | CL | G3-B | 🟢 | ✅ | RainViewer via AI Gateway (`POST /v1/radar-frames`, kuota 1/permintaan) + fallback langsung `api.rainviewer.com/public/weather-maps.json` (tanpa kunci); overlay raster tile frame 10 menitan (slider/step) di atas peta MapLibre + style vector CARTO Voyager; atribusi "Weather data by RainViewer" wajib. Batas: tanpa prakiraan nowcast di layar (data ada, belum ditampilkan); gratis personal/komunitas kecil, BUKAN komersial bervolume tinggi, tanpa SLA (lihat `docs/feature-gaps/G3-B-IMPLEMENTATION.md`) |
| CORE-32 | Data Penerbangan | REST | G3-B | 🟢 | ✅ | OpenSky langsung (`GET /states/all` + bbox Indonesia, anonim 400 kredit/hari, 4 kredit/panggilan) + fallback gateway (`POST /v1/flight-states`, kuota 1/permintaan); marker callsign + daftar pesawat (ketinggian, kecepatan) di atas peta MapLibre + style vector CARTO Voyager; atribusi OpenSky Network. Batas: tanpa detail pesawat per ketukan; tanpa riwayat/lintasan; syarat OpenSky riset/non-komersial — pemakaian komersial butuh perjanjian tertulis (risiko tercatat, DECISIONS 63) (lihat `docs/feature-gaps/G3-B-IMPLEMENTATION.md`) |

## 2. Video Forge

| ID | Tool | Engine | Fase | Risiko | Status |
|---|---|---|---|---|---|
| VID-01 | Trim Video | M3 | P4 | 🟢 | ✅ |
| VID-02 | Merge Video | M3 | P4 | 🟡 | ✅ |
| VID-03 | Crop Video (1:1, 16:9, 9:16) | M3 | P4 | 🟢 | ✅ |
| VID-04 | Resize Video (1080/720/480/360p) | M3 | P4 | 🟢 | ✅ |
| VID-05 | Change Video Speed | M3/FF | P4 | 🟡 | ✅ |
| VID-06 | Video to GIF | FF | P4 | 🟡 | ✅ |
| VID-07 | Video Upscaler (1.5x–2x) | M3/FF | P11 | 🔴 | ✅ Media3 H.264 (encoder perangkat, ≤60 dtk, input ≤1080p, hasil ≤2160p); ketajaman >0 memakai jalur FFmpeg `mpeg4`+`unsharp` dengan guard `FfmpegCapabilities` — **Ditulis, belum diuji di perangkat** |
| VID-08 | Video to Audio (MP3) | FF | P4 | 🟢 | ✅ |
| VID-09 | Rotate Video | M3 | P4 | 🟢 | ✅ |
| VID-10 | Flip Video | M3/FF | P4 | 🟢 | ✅ |
| VID-11 | Stabilize Video | FF (deshake LGPL) | P5 | 🔴 | ✅ |
| VID-12 | Loop Video | FF | P4 | 🟢 | ✅ |
| VID-13 | Change Video Volume | M3/FF | P4 | 🟢 | ✅ |
| VID-14 | Remove Logo (blur) | FF | P5 | 🟡 | ✅ |
| VID-15 | Add Text to Video | M3/FF | P5 | 🟡 | ✅ |
| VID-16 | Add Audio to Video | FF | P5 | 🟢 | ✅ |
| VID-17 | Add Image to Video | M3/FF | P5 | 🟡 | ✅ |
| VID-18 | Video Converter (MP4/WebM/AVI/MKV) | FF | P4 | 🟡 | ✅ |
| VID-19 | Reverse Video | FF | P4 | 🟡 | ✅ |
| VID-20 | Video Compressor | M3/FF | P4 | 🟢 | ✅ |
| VID-21 | Video Splitter | M3/FF | P4 | 🟢 | ✅ |
| VID-22 | Extract Frames | NAT | P4 | 🟢 | ✅ |
| VID-23 | Add Subtitles (SRT) | FF | P5 | 🟡 | ✅ |
| VID-24 | Remove Audio | M3/FF | P4 | 🟢 | ✅ |
| VID-25 | Blur Faces | ML | P5 | 🔴 | ✅ |
| VID-26 | Color Grading | M3 (efek) | P5 | 🟡 | ✅ |
| VID-27 | Video Transitions | M3/FF | P5 | 🟡 | ✅ |
| VID-28 | Green Screen (Chroma Key) | FF/GL | P5 | 🟡 | ✅ |
| VID-29 | Stop Motion | FF | P5 | 🟢 | ✅ |
| VID-30 | Time Lapse | FF | P5 | 🟢 | ✅ |

## 3. Audio Forge & Audio Studio

| ID | Tool | Engine | Fase | Risiko | Status |
|---|---|---|---|---|---|
| AUD-01 | Mastering Hub | FF | P7 | 🟡 | ✅ |
| AUD-02 | Pro Equalizer 10-band (live + ekspor) | NAT/FF | P7 | 🟡 | ✅ |
| AUD-03 | AI Noise Reduction | FF/ML | P7 | 🟡 | ✅ |
| AUD-04 | Vocal Remover | FF / ML | P7 | 🟡 | ✅ (FFmpeg + mode DSP lokal) |
| AUD-05 | 8D Audio Engine | FF | P7 | 🟡 | ✅ |
| AUD-06 | Change Audio Pitch | FF | P6 | 🟡 | ✅ |
| AUD-07 | Change Audio Speed | FF | P6 | 🟢 | ✅ |
| AUD-08 | Change Audio Volume | FF | P6 | 🟢 | ✅ |
| AUD-09 | Trim Audio | FF/M3 | P6 | 🟢 | ✅ |
| AUD-10 | Merge Audio (urut / mix) | FF | P6 | 🟢 | ✅ |
| AUD-11 | Audio Compressor (32k–320k) | FF | P6 | 🟢 | ✅ |
| AUD-12 | Loudness Normalizer (-16 LUFS) | FF (loudnorm 2-pass) | P6 | 🟢 | ✅ |
| AUD-13 | Audio Converter (MP3/WAV/OGG/FLAC) | FF | P6 | 🟢 | ✅ |
| AUD-14 | Audio Resampler (8–96 kHz) | FF | P6 | 🟢 | ✅ |
| AUD-15 | Audio Channel Manipulator | FF | P6 | 🟢 | ✅ |
| AUD-16 | Audio Silence Remover | FF | P6 | 🟢 | ✅ |
| AUD-17 | Reverse Audio | FF | P6 | 🟢 | ✅ |
| AUD-18 | Audio Metadata Editor (ID3) | LIB | P6 | 🟡 | ✅ |
| AUD-19 | Audio Watermark | FF | P7 | 🟢 | ✅ |
| AUD-20 | AI Stem Splitter (4 track) | ML/CL | P7 (kontrak) / P11 (inferensi) | 🔴 | ✅ (2 jalur mid/side DSP, bukan Demucs) |
| AUD-21 | Audio Studio Pro (DAW multitrack) | NAT+FF | P8 | 🔴 | ✅ |
| AUD-22 | Audio Enhancer | FF/ML | P7 | 🟡 | ✅ |
| AUD-23 | Audio Splitter | FF | P6 | 🟢 | ✅ |
| AUD-24 | Add Echo | FF | P7 | 🟢 | ✅ |
| AUD-25 | Add Reverb | FF | P7 | 🟡 | ✅ |
| AUD-26 | Audio Fade | FF | P6 | 🟢 | ✅ |
| AUD-27 | Speech to Text | ML/CL | P11 | 🟡 | ✅ (cloud Whisper-compatible, butuh gateway) |
| AUD-28 | Audio Visualizer (video gelombang) | FF/Canvas | P7 | 🟡 | ✅ |
| AUD-29 | Cari Metadata Musik | CL | G2-G | 🟢 | ✅ (iTunes Search API via gateway → langsung; hanya metadata teks, tanpa artwork/preview; MusicBrainz DITOLAK — non-komersial) |

## 4. Image Forge & Image Matrix

| ID | Tool | Engine | Fase | Risiko | Status |
|---|---|---|---|---|---|
| IMG-01 | Image Cropper Pro | NAT | P9 | 🟢 | ✅ |
| IMG-02 | Smart Image Resizer | NAT | P9 | 🟢 | ✅ |
| IMG-03 | Image Rotator | NAT | P9 | 🟢 | ✅ |
| IMG-04 | Image Flipper | NAT | P9 | 🟢 | ✅ |
| IMG-05 | Canvas Expander | NAT | P9 | 🟢 | ✅ |
| IMG-06 | Perspective Corrector | NAT (Matrix.setPolyToPoly) | P9 | 🟡 | ✅ |
| IMG-07 | Image Straightener | NAT | P9 | 🟢 | ✅ |
| IMG-08 | Smart Auto-Crop | ML | P9 | 🟡 | ✅ |
| IMG-09 | Image Alignment | NAT | P9 | 🟢 | ✅ |
| IMG-10 | Multi-layer Crop | NAT | P9 | 🟡 | ✅ |
| IMG-11 | AI Image Upscaler / Super Resolution | ML | P11 | 🔴 | ✅ (heuristik unsharp, bukan model) |
| IMG-12 | AI Background Remover | ML/NAT | P11/K7a | 🟡 | ✅ Penuh (ML Kit Subject Segmentation) + Dasar (flood fill tepi, fallback otomatis); terhubung ke IMG-43 & IMG-47 — terkompilasi & unit-test fallback lulus; ML Kit BELUM dijalankan di perangkat |
| IMG-13 | AI Object Remover | ML/CL | P11 | 🔴 | ✅ (cloud, butuh gateway+kunci) |
| IMG-14 | AI Photo Enhancer | ML/CL | P11 | 🟡 | ✅ (cloud, butuh gateway+kunci) |
| IMG-15 | AI Face Restorer | ML/CL | P11 | 🔴 | ✅ (cloud, butuh gateway+kunci) |
| IMG-16 | AI Style Transfer | ML/CL | P11 | 🟡 | ✅ (cloud, butuh gateway+kunci) |
| IMG-17 | AI Image Colorizer | ML/CL | P11 | 🟡 | ✅ (cloud, butuh gateway+kunci) |
| IMG-18 | AI Sky Replacement | ML/CL | P11 | 🔴 | ✅ (cloud, butuh gateway+kunci) |
| IMG-19 | AI Portrait Bokeh | ML | P11 | 🟡 | ✅ (bokeh radial, bukan depth map) |
| IMG-20 | AI Cartoonizer | ML/CL | P11 | 🟡 | ✅ (cloud, butuh gateway+kunci) |
| IMG-21 | AI Image Generator | CL | P11 | 🟢 | ✅ (cloud, butuh gateway+kunci) |
| IMG-22 | AI Image Denoiser | ML/LIB | P11 | 🟡 | ✅ (smart blur, bukan denoiser neural) |
| IMG-23 | Image Format Converter (JPG/PNG/HEIC/WebP/AVIF/SVG/RAW/TIFF/BMP/PSD/PDF) | NAT+LIB | P9 | 🔴 | ✅ |
| IMG-24 | Icon Generator | NAT | P9 | 🟢 | ✅ |
| IMG-25 | Base64 Encoder/Decoder | NAT | P9 | 🟢 | ✅ |
| IMG-26 | Smart Image Compressor | NAT | P9 | 🟢 | ✅ |
| IMG-27 | Web Image Optimizer | NAT+LIB | P9 | 🟡 | ✅ |
| IMG-28 | Color Palette Extractor (K-Means) | NAT | P9 | 🟢 | ✅ |
| IMG-29 | Image Metadata Stripper & EXIF Editor | NAT | P9 | 🟢 | ✅ |
| IMG-30 | Image File Size Analyzer | NAT | P9 | 🟢 | ✅ |
| IMG-31 | Watermark Inserter | NAT | P10 | 🟢 | ✅ |
| IMG-32 | Image Overlay / Blender | NAT | P10 | 🟢 | ✅ |
| IMG-33 | Advanced Filters (Grayscale/Sepia/Invert/Blur/Contrast) | GL/NAT | P10 | 🟡 | ✅ |
| IMG-34 | Border & Frame Generator | NAT | P10 | 🟢 | ✅ |
| IMG-35 | Text-to-Image Typography | NAT | P10 | 🟢 | ✅ |
| IMG-36 | Gradient Overlay Generator | NAT | P10 | 🟢 | ✅ |
| IMG-37 | Shadow & Glow Effects | NAT | P10 | 🟡 | ✅ |
| IMG-38 | Sticker / Emoji Overlay | NAT | P10 | 🟢 | ✅ |
| IMG-39 | LUT Color Filter Import (.cube/.png) | NAT/LUT | P10 | 🟡 | ✅ |
| IMG-40 | Vintage / Film Simulation | GL/NAT | P10 | 🟢 | ✅ |
| IMG-41 | Lens Flare Generator | NAT | P10 | 🟡 | ✅ |
| IMG-42 | Reflection / Mirror Effects | NAT | P10 | 🟢 | ✅ |
| IMG-43 | Batch Processing | NAT/BATCH | P10/K7a | 🟡 | ✅ (Hapus Latar memakai IMG-12 Penuh + fallback Dasar) |
| IMG-44 | Sprite Sheet Generator | NAT | P10 | 🟢 | ✅ |
| IMG-45 | Animated GIF Maker | NAT/GIF | P10 | 🟡 | ✅ |
| IMG-46 | Video Frame Extractor | NAT | P10 | 🟢 | ✅ | (alias VID-22) |
| IMG-47 | Image Matrix AI (kanvas editor multifungsi) | NAT/ML | P10/K7a | 🔴 | ✅ (Hapus latar layer memakai IMG-12 Penuh + tombol Dasar; fitur AI lain di P11) |
| IMG-48 | Pas Foto (ID Photo 3×4/4×6, ganti latar, watermark) | ML/NAT | G1-B | 🟢 | ✅ (Crop rasio 3:4/2:3 → segmentasi latar IMG-12 → skala 354×472 / 472×709 px @300 DPI → watermark opsional; on-device, tanpa jaringan) |

## 5. PDF Vault

| ID | Tool | Engine | Fase | Risiko | Status |
|---|---|---|---|---|---|
| PDF-01 | Merge PDF | LIB | P12 | 🟢 | ✅ (objek asli via PDFBox, kualitas teks utuh) |
| PDF-02 | Split PDF (.zip) | LIB | P12 | 🟢 | ✅ (ZIP per N halaman, objek asli) |
| PDF-03 | Rotate PDF | LIB | P12 | 🟢 | ✅ (atribut rotasi halaman, rentang opsional) |
| PDF-04 | Reorder Pages | LIB | P12 | 🟢 | ✅ (seret thumbnail di kartu pratinjau + kolom urutan) |
| PDF-05 | Extract Pages | LIB | P12 | 🟢 | ✅ (rentang halaman, objek asli) |
| PDF-06 | PDF to Word/Excel/PowerPoint | CL / LIB terbatas | P12 | 🔴 | ✅ Dasar (teks DOCX/XLSX; PPTX gambar/halaman; tata letak asli tidak dijaga; antarmuka siap cloud) |
| PDF-07 | Word to PDF | CL | P12 | 🔴 | ✅ Dasar (paragraf .docx → PDF; gambar/tabel bergaya/header tidak ikut) |
| PDF-08 | Image to PDF | LIB | P12 | 🟢 | ✅ (ukuran gambar, A4, Letter) |
| PDF-09 | Compress PDF | LIB | P12 | 🟡 | ✅ (rasterisasi + kualitas JPEG; teks menjadi gambar; ukuran sebelum/sesudah ditampilkan) |
| PDF-10 | Encrypt PDF (AES-256/128, RC4-128) | LIB | P12 | 🟡 | ✅ (AES-256/AES-128/RC4-128 via PDFBox; RC4-40 tidak ditawarkan) |
| PDF-11 | Decrypt PDF | LIB | P12 | 🟢 | ✅ (password pengguna/pemilik) |
| PDF-12 | Add Watermark | LIB | P12 | 🟢 | ✅ (teks & gambar; gambar dipilih di kolom kedua) |
| PDF-13 | Remove Watermark | LIB | P12 | 🔴 | ✅ Dasar (hanya anotasi/OCG terpisah; watermark menyatu ke konten TIDAK bisa dihapus) |
| PDF-14 | Redact Content (permanen) | LIB | P12 | 🔴 | ✅ (halaman diratakan + kotak hitam; verifikasi ekstraksi teks pada hasil) |
| PDF-15 | Scan PDF to Text (OCR) | ML/LIB | P12 | 🟡 | ✅ (OCR on-device 8 bahasa; traineddata diunduh saat pertama dipakai) |
| PDF-16 | Image to Searchable PDF (OCR 8 bahasa) | LIB | P12 | 🟡 | ✅ (lapisan teks tak terlihat; posisi baris perkiraan, bukan per kata) |
| PDF-17 | AI Document Recognition | CL/ML | P12 | 🔴 | ✅ (via AI Gateway; tanpa kredensial gagal dengan pesan jelas; hasil mock ditandai) |
| PDF-18 | Page Numbering | LIB | P12 | 🟢 | ✅ (pola {n}/{total}, 4 posisi) |
| PDF-19 | Metadata Editor | LIB | P12 | 🟢 | ✅ (judul/penulis/subjek/kata kunci) |
| PDF-20 | Document Comparison | LIB+NAT | P12 | 🟡 | ✅ (diff baris + gambar diff visual per halaman) |
| PDF-21 | Form Filler (AcroForm) | LIB | P12 | 🟡 | ✅ (AcroForm teks; XFA tidak didukung) |
| PDF-22 | Tanda Tangan Digital PDF | LIB | G2-B | 🟢 | ✅ (CMS/PKCS#7 detached via PDFBox + BouncyCastle; kunci RSA/ECDSA Key Vault + sertifikat X.509 self-signed 10 tahun; verifikasi digest + tanda tangan + sertifikat dari berkas; tampilan visual opsional default menyala di halaman terakhir — kotak 200×60 pt + nama/tanggal id-ID/alasan/lokasi, tanpa gambar tanda tangan) |

## 6. Universal Converter

*Beberapa entri adalah alias dari tool grup lain (satu implementasi, dua pintu masuk).*

| ID | Tool | Engine | Fase | Alias / Catatan |
|---|---|---|---|---|
| CNV-01 | Universal Video Transcoder | FF | P13 | ✅ alias VID-18 (MP4/WebM/AVI/MKV) |
| CNV-02 | Video to Animated GIF | FF | P13 | ✅ alias VID-06 (palet 2-pass) |
| CNV-03 | Video to Audio Extractor (MP3/WAV/FLAC/AAC) | FF | P13 | ✅ perluasan VID-08 (4 format; WAV/FLAC hanya wadah lossless dari audio terdekode) |
| CNV-04 | Video Upscaler (AI) 2x | ML | P13 | ✅ alias VID-07 (Media3 H.264; ketajaman opsional via FFmpeg `mpeg4`+`unsharp`; bukan model neural) — **Ditulis, belum diuji di perangkat** |
| CNV-05 | Universal Audio Transcoder | FF | P13 | ✅ alias AUD-13 (MP3/WAV/OGG/FLAC/M4A/OPUS) |
| CNV-06 | Hi-Res Lossless Converter | FF | P13 | ✅ FLAC/WAV 24-bit hingga 96 kHz (upsampling tidak menambah detail) |
| CNV-07 | Voice to Text Converter | ML/CL | P13 | ✅ alias AUD-27 (butuh AI Gateway; tanpa kredensial gagal jelas) |
| CNV-08 | 8D / Spatial Audio Generator | FF | P13 | ✅ alias AUD-05 |
| CNV-09 | Universal Image Converter (PNG/JPG/WebP/AVIF) | NAT | P13 | ✅ alias IMG-23 (AVIF/HEIC tergantung dukungan perangkat) |
| CNV-10 | SVG to Raster (PNG/JPG) | SVG | P13 | ✅ AndroidSVG 1.4; filter efek/teks font sistem/animasi tidak dirender; maks 4096 px |
| CNV-11 | Icon Asset Generator (+favicon) | NAT | P13 | ✅ alias IMG-24 |
| CNV-12 | Base64 Image Encoder | NAT | P13 | ✅ alias IMG-25 |
| CNV-13 | PDF to Word / Word to PDF | LIB | P13 | ✅ router ke PDF-06 (.pdf) / PDF-07 (.docx); konversi "Dasar" |
| CNV-14 | PDF to Image Matrix | NAT | P13 | ✅ PdfRenderer → ZIP PNG/JPG (skala 1–3x) |
| CNV-15 | OCR Document Scanner → .txt | ML/LIB | P13 | ✅ alias PDF-15 (OCR 8 bahasa, data bahasa diunduh saat dipakai) |
| CNV-16 | Universal Archive Extractor (.zip) | LIB | P13 | ✅ daftar isi + ekstrak; nama entri disanitasi (zip-slip), batas 128 MB/entri & 512 MB total, rasio 200x (zip bomb) |
| CNV-17 | Cross-Archive Converter (ZIP/RAR/7Z/TAR.GZ) | LIB | P13 | ✅ ZIP/TAR.GZ/7Z/RAR → ZIP; **RAR hanya dibaca**, tulis RAR tidak didukung |
| CNV-18 | AES-256 Encrypted Archive | LIB | P13 | ✅ ZIP AES-256 standar via zip4j (kompatibel 7-Zip/WinRAR); kata sandi tidak disimpan; .hzm lama masih bisa dibuka |
| CNV-19 | EPUB Converter | LIB | P13 | ✅ EPUB → TXT/HTML/PDF berdasarkan spine; teks saja, gambar/CSS/DRM tidak didukung |
| CNV-20 | Comic Book Converter (CBZ/CBR → PDF/EPUB) | LIB | P13 | ✅ CBZ (ZIP) & CBR (RAR baca-saja); urutan halaman natural; EPUB keluaran minimal |
| CNV-21 | Universal Font Converter (TTF/OTF/WOFF/WOFF2) | LIB | P13 | ✅ TTF/OTF ⇄ WOFF 1.0. **WOFF2 ditolak** (butuh Brotli + transformasi glyf). OTF(CFF) ⇄ TTF ditolak (konversi outline tidak tersedia) |
| CNV-22 | Web-Font Optimizer (subsetting) | LIB | P13 | ✅ subset TrueType per karakter + ekspor WOFF; tabel hinting/tata letak dibuang; font CFF & WOFF2 ditolak |
| CNV-23 | JSON ⇄ XML | NAT | P13 | ✅ dua arah; nama elemen disanitasi, array/null didukung |
| CNV-24 | CSV ⇄ TSV | NAT | P13 | ✅ RFC-4180 (kutip ganda, `""`, baris baru dalam sel, CRLF) |
| CNV-25 | Code Formatter (JSON/kode) | NAT | P13 | ✅ pretty/minify JSON + pretty CSS |
| CNV-26 | Markdown to HTML | NAT | P13 | ✅ heading, list, blockquote, hr, kode berpagar, tautan; URL `javascript:`/`data:` ditolak |
| CNV-27 | GeoJSON to KML | NAT | P13 | ✅ Point/LineString/Polygon (termasuk lubang), Multi*, GeometryCollection |
| CNV-28 | STL to OBJ | NAT | P13 | ✅ ASCII + binary (deteksi ukuran `84+50n`), normal diabaikan |
| CNV-29 | Konverter Satuan | NAT | G1-A | ✅ Panjang, berat, suhu, volume, data, kecepatan, area — termasuk satuan Indonesia (ons, kuintal, are, hektar); rumus/faktor ditampilkan di UI |

## 7. Nusantara (data publik Indonesia)

Semua tool di grup ini memakai API publik Indonesia tanpa autentikasi dari `docs/DATA_PUBLIC_API_INDONESIA_NONE.json`, tersusun atas data source → repository → ViewModel → layar Compose.

| ID | Tool | Tipe | Fase | Status | Terverifikasi | Catatan |
|---|---|---|---|---|---|---|
| NUS-01 | Gempa Terkini | REST | P18 | 🟢 | ✅ | BMKG `data.bmkg.go.id` (`autogempa.json` + `gempaterkini.json`, tanpa kunci). Kartu gempa terbaru tetap tampil bila feed daftar gagal. Bukan pengganti peringatan resmi BMKG |
| NUS-02 | Cuaca BMKG | REST | P18 | 🟢 | ✅ | `api.bmkg.go.id/publik/prakiraan-cuaca?adm4=…`; pemilih provinsi→kab/kota→kecamatan→desa memakai data emsifa. Slot 3 jam, suhu, kelembapan, ikon BMKG (Coil) |
| NUS-03 | Wilayah Indonesia | STATIC | P18 | 🟢 | ✅ | emsifa `api-wilayah-indonesia` (statis). Daftar desa dimuat bertahap dengan Paging; kode adm4 bisa disalin |
| NUS-04 | Pahlawan Nasional | STATIC | P18 | 🟢 | ✅ | `indonesia-public-static-api/api/heroes`; pencarian lokal, tahun lahir/wafat/penetapan |
| NUS-05 | Gunung Berapi Indonesia | STATIC | P18 | 🟢 | ✅ | `indonesia-public-static-api/api/volcanoes`; bentuk, tinggi, letusan terakhir, koordinat |
| NUS-06 | Doa Harian | REST | P18 | 🟢 | ✅ | `doa-doa-api-ahmadramadhan.fly.dev/api`; daftar + pencarian, teks Arab/latin/arti |
| NUS-07 | Cari Sekolah | REST | P19 | 🟢 | ✅ | `api-sekolah-indonesia.vercel.app/sekolah?nama=…&page=…`; paging per 5 baris + "Muat lagi", NPSN, jenjang, status negeri/swasta, alamat, kecamatan–provinsi, koordinat |
| NUS-08 | Kamus Basa Sunda | REST | P19 | 🟢 | ✅ | `hibersunda.vercel.app/undakusukbasa/{kata}`; lima tingkat (sorangan, batur, loma, Indonesia, Inggris). Hasil kosong ditampilkan sebagai "belum ada", bukan error |
| NUS-09 | Bantu TTS | REST | P19 | 🟢 | ✅ | `kunci-tts-api.vercel.app/api/answers?question=…`; kata jawaban + bintang kecocokan (dibaca toleran dari angka atau teks) |
| NUS-10 | Al-Qur'an | REST | P19 | 🟢 | ✅ | `quran-api-id.vercel.app/surah` dan `/surah/{n}`; 114 surah, teks Arab, transliterasi, terjemahan id/en, audio per ayat. Peringatan mencocokkan dengan mushaf. G2-D (2026-12-05): daftar surah kanonik di-cache STATIC 30 hari; pemilih 14 edisi terjemahan (6 id + 8 en) dipersistensikan di DataStore dan dipulihkan antar-surah (sebelumnya pilihan hilang saat navigasi). |
| NUS-11 | Klasemen Sepak Bola | REST | P19 | 🟢 | ✅ | `football-standings-api-azharimm.vercel.app/leagues` + `/leagues/{id}/standings?season=`; pilih liga, musim 2026/2025/2024, statistik main–menang–seri–kalah–SG–poin |
| NUS-12 | Data Pesantren | REST | P19 | 🟢 | ✅ | `api-pesantren-indonesia.vercel.app/provinsi.json` → `/kabupaten/{id}.json` → `/pesantren/{id}.json`; nama, NSPP, alamat, kiai, dengan penyaring lokal |
| NUS-13 | Gempa Global (USGS) | REST | 7B | 🟢 | ✅ | USGS FDSN GeoJSON (`earthquake.usgs.gov`, tanpa kunci); 30 hari terakhir, M≥4.5 default, limit 5-30; peringatan tsunami + alert USGS. Data domain publik |

Status sweep seluruh 102 entri katalog ada di `docs/PUBLIC_API_STATUS.md`.

---

## 8. Produktivitas

| ID | Tool | Engine | Fase | Risiko | Status | Catatan |
|---|---|---|---|---|---|---|
| PRD-01 | Catatan & Todo | NAT | G2-I | 🟢 | ✅ | Room v7 (tabel `notes` + `todos`) + WorkManager untuk pengingat; 100% lokal, tanpa akun/kunci/jaringan; layar dua tab (Catatan/Todo), prioritas, tenggat + pengingat, sematkan catatan. Batas: tanpa widget, tanpa sinkronisasi/ekspor; pengingat WorkManager bukan exact (Doze bisa menunda); notifikasi butuh izin API 33+ (lihat `docs/feature-gaps/G2-I-IMPLEMENTATION.md`) |

---

## 9. Belajar

| ID | Tool | Engine | Fase | Risiko | Status | Catatan |
|---|---|---|---|---|---|---|
| BEL-01 | Flashcard | NAT | G2-J | 🟢 | ✅ | Room v8 (tabel `flashcard_decks` + `flashcards`) + algoritma SM-2 + impor/ekspor CSV Anki (Q&A Basic + cloze); 100% lokal, tanpa akun/kunci/jaringan; deck + sesi belajar (kartu jatuh tempo, yang tersulit dulu). Batas: tanpa tutor AI (fase kedua); tanpa tautan OCR/kamus; tanpa widget; tanpa sinkronisasi (lihat `docs/feature-gaps/G2-J-IMPLEMENTATION.md`) |

---

## 10. Keuangan

| ID | Tool | Engine | Fase | Risiko | Status | Catatan |
|---|---|---|---|---|---|---|
| KEU-01 | Keuangan Pribadi | NAT | G3-A | 🟢 | ✅ | Room v9 (tabel `finance_categories` + `finance_transactions`) + anggaran per kategori dengan peringatan 75%/90% + pelacak pengeluaran + ekspor CSV bulanan; 100% lokal, tanpa akun/kunci/jaringan; 10 kategori default, nominal minor units + kode mata uang (default IDR). Batas: tanpa impor struk OCR (fase kedua, PDF-15); tanpa impor CSV; tanpa multi-mata uang di layar (skema siap); tanpa tujuan tabungan; tanpa widget; tanpa sinkronisasi (lihat `docs/feature-gaps/G3-A-IMPLEMENTATION.md`) |

---

## Ringkasan beban

| Grup | Jumlah tool | Fase |
|---|---|---|
| Core | 32 | P2, P5, P11, P14, P15, P16, P17, 7B, 7C, G1-A, G2-A, G2-E, G2-F, G2-H, G3-B |
| Video Forge | 30 | P4, P5, P11 |
| Audio Forge/Studio | 29 | P6, P7, P8, P11, G2-G |
| Image Forge/Matrix | 48 | P9, P10, P11, G1-B |
| PDF Vault | 22 | P12, G2-B |
| Universal Converter | 29 | P13, G1-A |
| Nusantara | 13 | P18, P19, 7B |
| Produktivitas | 1 | G2-I |
| Belajar | 1 | G2-J |
| Keuangan | 1 | G3-A |
| **Total entri** | **206** (195 implementasi unik; 11 alias: 10 `AliasTool` CNV-01/02/04/05/07/08/09/11/12/15 + IMG-46 alias VID-22) | |

## Item yang butuh keputusan Andikaa sebelum dikerjakan

1. **PDF↔Word/Excel/PPT, Word→PDF** — pakai layanan cloud/Container (LibreOffice) atau versi on-device terbatas?
2. **Provider AI** untuk TTS, video generation, analisis gambar, dan gambar generatif (kunci disimpan di Worker).
3. **FFmpeg** — wrapper mana yang dipakai dan apakah menerima lisensi GPL (atau tetap LGPL + MediaCodec)?
4. **Stem Splitter & Upscaler video** — unduh model besar di perangkat, atau jalankan via cloud?
5. **Font converter** — cukup WOFF/WOFF2 saja, atau wajib OTF↔TTF?
6. **Screen Recorder** — default MP4 atau WebM?

---

## Referensi: Katalog Public API

**File patokan:** `docs/DATA_PUBLIC_API.json` (sumber: `public-apis-complete.json`, 3542 entri dari publicapis.dev & publicapi.dev).

File ini adalah **referensi tunggal** untuk setiap fitur baru yang berhubungan dengan Public API (mis. browser katalog, tool AI baru yang memanggil API publik tertentu, integrasi provider). Sebelum menambahkan fitur terkait, baca file ini untuk:
- Memilih API kandidat (nama, kategori, deskripsi, link, auth/https/cors).
- Menghindari duplikasi dengan entri yang sudah ada.
- Menjaga konsistensi penamaan dan kategori.

Tidak ada kode runtime yang membaca file ini; ini murni dokumentasi/referensi.

**File patokan (API publik yang memerlukan autentikasi/AUTH):** `docs/DATA_PUBLIC_API_AUTH.json` dan dokumen `docs/PUBLIC_API_AUTH.md` — 2100 entri (auth ≠ none) dari publicapis.dev (1036) & publicapi.dev (1064), dikelompokkan per jenis autentikasi (API Key, OAuth, Bearer Token, API Key + Bearer, Header). Gunakan saat memilih API yang butuh kunci/token.

**File patokan (API lokal Indonesia, tanpa autentikasi/NONE):** `docs/DATA_PUBLIC_API_INDONESIA_NONE.json` — hasil koleksi dari https://farizdotid.github.io/DAFTAR-API-LOKAL-INDONESIA/#/ (102 entri, filter `authentication == false`). Gunakan sebagai referensi untuk fitur yang memanfaatkan API lokal Indonesia tanpa kunci.

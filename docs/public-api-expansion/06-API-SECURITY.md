# 06 — API Security Design (Fase 6, Agent 6)

> **Fase:** Phase 6 (direktif) — API Architecture Design.
> **Tanggal:** 2026-12-01.
> **Arsitek:** Agent 6 — API Architecture Engineer.
> **Sifat dokumen:** **desain keamanan + masukan untuk Fase 11** (Security
> Engineer). Dokumen ini **merancang opsi** dan **merekomendasikan**, tetapi
> **tidak memutuskan** dua hal: (1) migrasi token instal ke SecretBox
> (ADR-06-08) dan (2) SQLCipher untuk Room (ADR-06-14). Keputusan final
> kedua hal itu milik Fase 11 dengan persetujuan pemilik.
> **Dokumen pendamping:** `06-API-ARCHITECTURE.md`, `06-ARCHITECTURE-DECISIONS.md`,
> `06-INTEGRATION-CONTRACTS.md` (C-12, C-14).
> **Dokumen acuan:** `00-BASELINE.md` §5.4/§6, `05-EXISTING-FEATURE-AUDIT.md`
> §3.5/§4.5, `05-TECHNICAL-DEBT.md` D05, `05-REPAIR-PLAN.md` P-05/R-20/R-21,
> `04-PRIORITY-SCORE.md` §6 K1–K5, `docs/DECISIONS.md` §18/§22,
> `docs/LICENSES.md`.
> **Aturan yang tidak boleh dilanggar (direktif Aturan 6 + Fase 11):**
> tanpa hardcode kredensial; tanpa menonaktifkan validasi sertifikat;
> tanpa mengekspos secret backend; tanpa mencatat kredensial.

---

## 1. Model ancaman (yang dirancang untuk dihadapi)

| # | Ancaman | Permukaan | Dampak bila terjadi |
|---|---|---|---|
| T-1 | Perangkat di-root → token instal AI dibaca dari DataStore plaintext | `SettingsRepository` (`ai_install_token`) | Penyalahgunaan kuota gateway (20/hari/instalasi) + biaya provider AI |
| T-2 | Perangkat di-root → riwayat/favorit dibaca dari `harimu.db` plaintext | Room tanpa SQLCipher | Privasi pengguna (riwayat tool + output) terbaca |
| T-3 | Token instal bocor lewat log / crash report / URL | Logging, pesan exception | Sama seperti T-1, tanpa perlu root |
| T-4 | MITM / jaringan hostile | HTTP keluar (14 host + gateway) | Intersepsi / modifikasi respons (termasuk injeksi konten) |
| T-5 | Respons provider malformed / jahat | Parser JSON (13 parser) | Crash, OOM (payload raksasa), atau data palsu yang ditampilkan sebagai data nyata |
| T-6 | Provider komunitas disusupi / berubah kebijakan | 13 dari 14 host langsung tanpa SLA | Data salah / berbahaya; pelanggaran lisensi |
| T-7 | Penyalahgunaan kuota / rate limit oleh klien sendiri | Throttle tidak ditegakkan | IP diblokir (Nominatim/MusicBrainz) atau 429 massal |
| T-8 | Kredensial cloud (Drive/Dropbox/S3) bocor | `CloudCredentialStore` | Akses ke cloud pengguna |
| T-9 | API key provider AI bocor dari APK | Build / distribusi APK | Tagihan provider AI + penyalahgunaan |
| T-10 | Data pengguna terkirim ke pihak ketiga tanpa sadar | Tool API (teks, lokasi, judul lagu) | Pelanggaran privasi + lisensi |
| T-11 | Unduhan model dari URL tanpa verifikasi | `ModelManager` (URL kosong saat ini) | Model jahat dieksekusi on-device |
| T-12 | Deep link OAuth disalahgunakan | `harimu://oauth` + `state` | Pembajakan sesi OAuth |

Ancaman yang **sengaja tidak** dirancang di sini (di luar lingkup / ditolak
dengan alasan): Play Integrity attestation (§8 — dievaluasi, tidak
direkomendasikan sekarang); certificate pinning untuk host komunitas (§5 —
ditolak dengan alasan); enkripsi end-to-end hasil tool (di luar lingkup
inisiatif ini).

---

## 2. Keadaan keamanan saat ini (terverifikasi dari kode)

| Area | Keadaan | Penilaian |
|---|---|---|
| Kunci provider AI | **Tidak ada di APK** — hanya sebagai `wrangler secret` di Worker | ✅ Sudah benar (Aturan 6 dipatuhi) |
| Kredensial cloud | `SecretBox` (AES-256-GCM, Keystore) → `filesDir/cloud/credentials.bin` | ✅ Sudah benar — pola acuan untuk token |
| OAuth PKCE | Drive + Dropbox, tanpa client secret, `state` diverifikasi, redirect `harimu://oauth`, refresh token otomatis | ✅ Sudah benar |
| SigV4 | PUT path-style; vektor test AWS | ✅ Sudah benar (tanpa presigned URL / multipart — batas yang didokumentasi) |
| Token instal AI | **Plaintext di DataStore** (`ai_install_token`, TTL 30 hari) | ⚠️ Permukaan serangan (T-1) — opsi di §4 |
| Room `harimu.db` | **Tanpa SQLCipher**; riwayat/favorit plaintext | ⚠️ Permukaan serangan (T-2) — opsi di §6 |
| Network security | Cleartext **dilarang** global; pengecualian hanya `localhost`, `10.0.2.2`, `127.0.0.1` (main `network_security_config.xml`, terverifikasi) | ✅ Sudah benar |
| HTTPS | Semua provider langsung + gateway memakai HTTPS | ✅ Sudah benar |
| Logging | Tanpa logging request terpusat saat ini (jadi tanpa kebocoran log — tetapi juga tanpa visibilitas) | ⚠️ Aturan redaksi wajib saat logging ditambahkan (C-14) |
| Validasi sertifikat | Default sistem (tidak ada bypass di kode — grep `TrustManager`/`HostnameVerifier` = 0 di main, diverifikasi 2026-12-01) | ✅ Sudah benar — **jangan pernah** ditambahkan bypass |
| Consent | `ai_upload_consent` (sekali, DataStore) untuk tool `requiresNetwork` | ⚠️ Perlu diperluas ke tool REST langsung (F3-H-03, §7) |
| Private key vault | Tersegel Keystore (`VaultCryptoEngine`); ekspor PEM digerbangi kredensial perangkat (`KeyguardManager`) | ✅ Sudah benar |

---

## 3. Kebijakan kredensial (normatif — berlaku untuk semua fase)

1. **Kunci API provider tidak pernah ada di APK.** (F3-H-02, skor 4,10.)
   Kunci provider AI hanya sebagai `wrangler secret`. Bila suatu hari
   provider berkunci ditambahkan sebagai tool langsung, kuncinya berasal
   dari **pengguna** (dimasukkan sendiri, disimpan SecretBox) atau dari
   **gateway** (server-side) — tidak pernah hardcode, tidak pernah di
   `gradle.properties` yang ter-commit, tidak pernah di fixture test.
2. **Guard otomatis.** Fase 11/16 menambahkan pemeriksaan (grep/CI) untuk
   pola kunci di kode (`api_key`, `sk-`, `Bearer ` hardcode, dsb.) —
   diusulkan di sini, diterapkan Fase 11/17.
3. **Secret server-side** (`INSTALL_TOKEN_SECRET`, `DOWNLOAD_SIGNING_SECRET`,
   `REPLICATE_API_TOKEN`, dsb.) hanya via `wrangler secret put`; tidak
   pernah di repo, tidak pernah di log deploy.
4. **Rotasi:** token instal dapat dicabut server dengan mengganti
   `INSTALL_TOKEN_SECRET` (sudah dirancang di sisi server); klien menangani
   401 dengan `install` ulang (sudah ada di `AiClient`).
5. **Tidak ada kredensial di URL** (kecuali token unduhan bertanda tangan
   HMAC yang memang dirancang sebagai URL — TTL 10 menit, sekali pakai
   secara praktis).

---

## 4. Token instal AI — opsi migrasi ke SecretBox (keputusan: Fase 11)

### 4.1 Keadaan saat ini

- Penyimpanan: `SettingsRepository` — `AI_TOKEN = "ai_install_token"`
  (plaintext) + `AI_TOKEN_EXPIRES` (`SettingsRepository.kt:49-50,124-139`).
- Siklus: `AiClient.ensureToken()` — baca DataStore → bila kedaluwarsa,
  `POST /v1/install` dengan `installId` (UUID) → simpan token + `expiresAt`
  (server: TTL 30 hari, `TOKEN_TTL_SEC` 2592000). Token di-cache juga di
  memori `AiClient` (`cachedToken`, `cachedTokenExpiresAt`).
- Revokasi: server dapat mencabut dengan mengganti `INSTALL_TOKEN_SECRET`;
  klien menangani 401 dengan refresh sekali.

### 4.2 Opsi 1 — Migrasi ke SecretBox (direkomendasikan fase ini)

**Desain:**

```kotlin
// SettingsRepository.saveAiToken(token, expiresAt):
//   SEBELUM: it[Keys.AI_TOKEN] = token
//   SESUDAH: it[Keys.AI_TOKEN] = SecretBox.seal(token)   // "sb1:…"
// AiClient / SettingsRepository.aiToken():
//   val stored = prefs[Keys.AI_TOKEN] ?: ""
//   val token = if (SecretBox.isSealed(stored)) SecretBox.unseal(stored) else stored
//   // + migrasi satu kali jalan: bila tidak tersegel, segel lalu tulis kembali.
```

- **Yang berubah:** hanya `SettingsRepository` (2 fungsi) — `AiClient`
  tidak berubah (ia tetap memanggil `settings.aiToken()`).
- **Kunci DataStore tidak berubah** (nama kunci sama; isinya berubah dari
  plaintext menjadi `sb1:…`).
- **Kunci master:** `harimu_secretbox_master_v1` (sudah ada, dipakai
  `CloudCredentialStore`) — tanpa alias baru.
- **Bila Keystore di-reset / `unseal` gagal:** tangkap, hapus token
  tersimpan, lakukan `install` ulang otomatis (perilaku sama seperti token
  kedaluwarsa — pengguna tidak melihat error).
- **Biaya:** ~1 hari (R-20) + uji migrasi (Fase 13: token lama plaintext →
  token tersegel → token tetap valid).
- **Sisa risiko:** SecretBox melindungi dari baca file mentah (root yang
  membaca `harimu_settings` tanpa menjalankan kode aplikasi), tetapi
  **tidak** melindungi dari aplikasi yang berjalan di perangkat root yang
  dapat memanggil `unseal` (kunci Keystore dapat dipakai oleh proses
  aplikasi). Ini adalah batas yang jujur dari enkripsi berbasis Keystore
  tanpa `setUserAuthenticationRequired` — dicatat, bukan disembunyikan.

### 4.3 Opsi 2 — Tetap plaintext + andalkan revokasi server

- Biaya nol. Permukaan serangan tetap (T-1). Hanya dapat diterima bila
  Fase 11 menilai risiko perangkat root rendah **dan** revokasi server
  dinilai cukup cepat. Fase ini **tidak** merekomendasikan opsi ini.

### 4.4 Opsi 3 — Token di Keystore langsung (tanpa SecretBox)

- Lebih rumit dari opsi 1 tanpa manfaat tambahan (SecretBox sudah
  membungkus Keystore dengan benar). Ditolak sebagai opsi utama; dicatat
  agar Fase 11 tidak mengulang evaluasi dari nol.

### 4.5 Opsi 4 — Token per sesi (tanpa penyimpanan)

- Memaksa `POST /v1/install` tiap buka aplikasi: boros kuota install
  (10/menit + 40/hari/IP) dan memperlambat startup. Ditolak.

### 4.6 Yang harus diputuskan Fase 11

- Pilihan opsi (rekomendasi fase ini: opsi 1).
- Jadwal migrasi (bersamaan dengan R-20 atau ditunda).
- Uji migrasi yang disyaratkan (Fase 13).

---

## 5. HTTPS, network security, dan certificate pinning

### 5.1 Keadaan yang dipertahankan

- Cleartext dilarang global (`network_security_config.xml` main); pengecualian
  hanya `localhost`, `10.0.2.2`, `127.0.0.1` (emulator/dev). **Tanpa
  pengecualian baru** — usulan "Universities List" yang butuh cleartext
  tetap **ditolak** (F3-H-06, skor 3,85).
- Semua provider langsung + gateway memakai HTTPS (terverifikasi Fase 2:
  kolom `https = yes` untuk semua provider yang diintegrasikan).
- Validasi sertifikat default sistem; **tanpa bypass** (tidak ada
  `TrustManager` kustom di main — diverifikasi 2026-12-01).

### 5.2 Certificate pinning — dievaluasi, tidak direkomendasikan sekarang

| Opsi | Penilaian |
|---|---|
| Pinning untuk gateway (`workers.dev`) | Manfaat nyata (MITM pada jalur token/kuota), biaya operasional sedang (rotasi sertifikat Cloudflare dapat mematikan semua tool cloud bila pin kedaluwarsa). **Ditunda** — diputuskan Fase 11 bila ancaman MITM dinilai nyata. |
| Pinning untuk host komunitas (Vercel/Fly.io/dsb.) | **Ditolak** — host tanpa SLA merotasi sertifikat tanpa pemberitahuan; pin yang kedaluwarsa mematikan tool tanpa jalan pemulihan. |
| Tanpa pinning (status quo) | Diterima untuk fase ini — validasi sistem + HTTPS sudah memberi perlindungan dasar. |

### 5.3 Keamanan transport gateway

- Token instal dikirim sebagai header `Authorization: Bearer` (bukan di URL).
- Unduhan artefak memakai URL bertanda tangan HMAC (TTL 10 menit) **tanpa**
  header auth — by design (URL itu sendiri adalah kredensial sementara;
  TTL pendek membatasi dampak bocor).
- `POST /v1/install` memakai `installId` UUID per perangkat; rate
  10/menit + 40/hari/IP membatasi enumerasi.

---

## 6. SQLCipher untuk Room — opsi evaluasi (keputusan: Fase 11)

### 6.1 Keadaan saat ini

- `AppDatabase` v5 → v6 (rencana fase ini): 6 entitas + 2 tabel baru
  (`api_cache`, `provider_health`); tanpa SQLCipher; riwayat/favorit
  plaintext di disk; hanya private key vault yang tersegel Keystore.

### 6.2 Opsi yang dirancang (untuk Fase 11)

| Opsi | Manfaat | Biaya / risiko |
|---|---|---|
| **A. SQLCipher untuk seluruh `harimu.db`** (`SupportFactory` + passphrase di Keystore/SecretBox) | Perlindungan penuh data di perangkat root | Ukuran APK bertambah (library SQLCipher — wajib diukur, F3-I-07); overhead baca/tulis; migrasi database terenkripsi (export + re-encrypt) berisiko bila gagal di tengah jalan |
| **B. Enkripsi selektif kolom sensitif** (mis. `textOutput`/`errorMessage` bila mengandung data sensitif) | Biaya lebih kecil | Cakupan parsial; kompleksitas query meningkat; definisi "sensitif" harus diputuskan per kolom |
| **C. Tetap plaintext + dokumentasikan alasan** | Biaya nol | Data riwayat/favorit tetap terbaca di perangkat root |

### 6.3 Yang harus dilakukan Fase 11 sebelum memutuskan (R-21)

1. Ukur: ukuran APK sebelum/sesudah SQLCipher; overhead baca/tulis
   (macrobenchmark layar Riwayat); keberhasilan migrasi di perangkat uji.
2. Rancang jalur migrasi: cadangan `.omni` sebelum migrasi + tes pemulihan
   bila migrasi gagal di tengah jalan.
3. Putuskan + dokumentasikan di `docs/DECISIONS.md` (bila "tidak", alasannya
   ditulis — bukan diam-diam).
4. Estimasi: 2–3 hari termasuk pengukuran (R-21).

### 6.4 Catatan desain

- Keputusan SQLCipher **tidak** memengaruhi pekerjaan Fase 7: tidak ada
  pekerjaan Fase 7 yang boleh mengasumsikan Room terenkripsi atau tidak.
- Bila SQLCipher diputuskan, `api_cache` + `provider_health` ikut
  terenkripsi secara otomatis (satu database) — tanpa pekerjaan tambahan.

---

## 7. Privasi — aliran data ke pihak ketiga

### 7.1 Tabel aliran data (yang dikirim, ke mana, atas dasar apa)

| Tool / fungsi | Data yang dikirim | Ke | Dasar / catatan |
|---|---|---|---|
| NUS-01…12 (langsung) | Query publik (nama kota, kata, dsb.) — tanpa identitas pengguna | Host komunitas (BMKG, emsifa, Vercel, Fly.io, dsb.) | Data publik; tanpa data pribadi |
| CORE-15 Sholat | Nama kota | `api.myquran.com` (+ fallback statically) | Tanpa identitas; kota adalah data yang diminta pengguna |
| CORE-16 Kode pos | Kata kunci alamat | `alamat.thecloudalert.com` (+ vanmason) | Tanpa identitas |
| CORE-12 Cuaca (gateway) | Koordinat / nama tempat | Gateway → Open-Meteo | Lokasi pengguna — **butuh consent** (F3-H-03) |
| CORE-12 Geocode fallback | Nama tempat / koordinat | Nominatim / BigDataCloud langsung | Lokasi — consent + atribusi OSM |
| CORE-11 Terjemah | Teks pengguna | Gateway → LibreTranslate (+ fallback langsung) | Teks pengguna ke pihak ketiga — **consent** |
| CORE-14 Kamus | Kata yang dicari | Gateway → Free Dictionary (+ fallback langsung) | Kata tunggal; risiko rendah |
| CORE-13 Kurs | Kode mata uang | Gateway → Frankfurter (+ fallback langsung) | Tanpa data pribadi |
| CORE-10 Chat / CORE-04 Analyze / AUD-27 STT / CORE-03 TTS | Teks / gambar / audio pengguna | Gateway → Workers AI / provider AI | **Consent sudah ada** (`ai_upload_consent`); data paling sensitif di inisiatif ini |
| CORE-02 Video generate | Prompt pengguna | Gateway → Replicate | Prompt ke pihak ketiga — consent |
| Cloud upload | Berkas hasil tool | Drive / Dropbox / S3-R2 (pilihan pengguna) | Kredensial tersegel; pengguna memilih provider |
| Lirik (A-02, baru) | Judul lagu / artis | azharimm → Lyrics.ovh | Judul lagu — risiko rendah; hak cipta dinilai Fase 11 (K4) |

### 7.2 Consent — perluasan pola yang sudah ada

- Pola existing: tool `requiresNetwork` menampilkan lencana + dialog izin
  sekali (`ai_upload_consent`, DataStore) — **hanya untuk tool gateway**.
- Perluasan yang dirancang (F3-H-03, skor 3,80): pola consent yang sama
  diperluas ke **tool REST langsung** yang mengirim data pengguna
  (khususnya lokasi + teks). Bentuknya: dialog sekali per kategori data
  (lokasi / teks / media), bukan per tool — agar tidak ada kelelahan dialog.
- Consent **tidak** diperlukan untuk query publik tanpa data pribadi
  (mis. daftar pahlawan, surah Qur'an) — membedakan ini adalah bagian
  desain (bukan semua tool API butuh consent).
- Data yang dikirim **tidak** disimpan oleh HariMu di luar cache yang
  sudah dirancang (C-05) — retensi = TTL cache; tanpa pengiriman ke
  analitik pihak ketiga (tidak ada analitik di repo — diverifikasi).

### 7.3 Lisensi data (ringkas — detail di `docs/LICENSES.md`, Agent 14)

- Open-Meteo: CC BY 4.0, **non-komersial saja** (<10.000/hari) — **blocker
  komersialisasi CORE-12** bila HariMu dimonetisasi (keputusan K1 belum ada;
  guard monetisasi wajib di C-06).
- Frankfurter: gratis termasuk komersial.
- Wiktionary / Wikipedia: CC BY-SA (atribusi wajib).
- Nominatim / OpenStreetMap: ODbL (atribusi wajib).
- MusicBrainz: non-komersial + 1 req/detik.
- LibreTranslate: AGPL-3.0 (instansi publik; teks pengguna ke pihak ketiga).
- BMKG/emsifa/pesantren/dll.: data publik tanpa SLA; atribusi ditampilkan
  di ringkasan hasil.

---

## 8. Yang dievaluasi dan tidak direkomendasikan

| Item | Penilaian |
|---|---|
| **Play Integrity attestation** | Dievaluasi, **tidak direkomendasikan sekarang**: biaya integrasi + kompleksitas; tidak melindungi provider komunitas (mereka tidak memeriksa attestation); mitigasi yang sudah ada (token + revokasi + rate/kuota server) dinilai cukup untuk skala saat ini. Diputuskan ulang bila ada bukti penyalahgunaan kuota. |
| **Certificate pinning host komunitas** | Ditolak (§5.2). |
| **Enkripsi end-to-end hasil tool** | Di luar lingkup inisiatif ini. |
| **Hapus `heavyBackground` / kontrak dorman** | Dibekukan (ADR-06-11), bukan dihapus — churn tanpa manfaat. |
| **Bypass validasi sertifikat untuk debugging** | **Dilarang keras** — tidak pernah, termasuk di build debug (pengecualian cleartext emulator sudah cukup untuk dev). |

---

## 9. Daftar keputusan yang diserahkan ke Fase 11 (checklist serah terima)

| # | Keputusan | Opsi dirancang di | Rekomendasi fase ini | Pemilik |
|---|---|---|---|---|
| S-1 | Token instal → SecretBox? | §4 (ADR-06-08) | Ya — opsi 1 (migrasi satu kali jalan, ~1 hari) | Fase 11 |
| S-2 | SQLCipher untuk Room? | §6 (ADR-06-14) | Ukur dulu (R-21, 2–3 hari), lalu putuskan | Fase 11 |
| S-3 | Certificate pinning gateway? | §5.2 | Ditunda — putuskan bila ancaman MITM dinilai nyata | Fase 11 |
| S-4 | Penilaian hak cipta lirik (K4) | §7.1 | — (bukan keamanan teknis; dicatat agar tidak hilang) | Fase 11 |
| S-5 | Keputusan komersial Open-Meteo (K1) | §7.3 | — (keputusan pemilik; guard monetisasi sudah dirancang di C-06) | Pemilik + Fase 11 |
| S-6 | Perluasan consent ke tool REST langsung (F3-H-03) | §7.2 | Ya — dialog sekali per kategori data | Fase 11 + Fase 12 |
| S-7 | Guard otomatis pola kunci di CI | §3 butir 2 | Ya — grep/CI untuk pola kunci | Fase 11 + Fase 17 |

Fase 11 **tidak boleh** menganggap dokumen ini sebagai persetujuan atas
S-1/S-2 — dokumen ini adalah masukan. Keputusan dicatat di
`11-SECURITY-REVIEW.md` + `docs/DECISIONS.md` (butir bernomor lanjut).

---

## 10. Serangan yang tidak ditangani desain ini (dicatat jujur)

1. **Perangkat root yang menjalankan kode aplikasi** dapat memanggil
   `SecretBox.unseal` (kunci Keystore dapat dipakai proses aplikasi) —
   SecretBox melindungi dari baca file mentah, bukan dari root aktif.
2. **Provider komunitas yang disusupi** dapat mengembalikan data salah —
   mitigasi: validasi respons (C-13) + fallback + penanda sumber; bukan
   jaminan kebenaran konten.
3. **Jaringan hostile yang memalsukan DNS** untuk host komunitas —
   mitigasi: HTTPS + validasi sistem; tanpa pinning, perlindungan terbatas
   pada otoritas sertifikat sistem.
4. **Penyalahgunaan kuota oleh pengguna yang sah** (bukan penyerang) —
   mitigasi: kuota server 20/hari; bukan pencegahan, melainkan pembatasan
   dampak.

---

*Dokumen ini adalah hasil Fase 6 (Agent 6) sebagai masukan Fase 11.
Keputusan final S-1…S-7 milik Fase 11 + pemilik; dokumen ini tidak
memutuskan satu pun dari ketujuhnya.*

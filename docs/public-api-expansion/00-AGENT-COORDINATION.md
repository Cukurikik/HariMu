# 00 — Koordinasi Antar-Agent (Fase 0, Agent 0)

> **Berlaku untuk:** seluruh inisiatif "HariMu Public API Intelligence, Feature Expansion &
> Multi-Agent Engineering" (Phase 0–18 direktif).
> **Dokumen pendamping:** `00-BASELINE.md` (fakta), `00-IMPLEMENTATION-ROADMAP.md` (urutan +
> kriteria), `00-OWNERSHIP-MATRIX.md` (pemilik file/fitur).
> **Prinsip:** satu sumber kebenaran, satu pemilik per file pada satu waktu, bukti sebelum klaim.

---

## 1. Peran dan rantai komando

| Agent | Peran | Fase |
|---|---|---|
| **Agent 0** | Chief Architect & Project Coordinator — memimpin, menyetujui rencana, meninjau perubahan arsitektur, laporan akhir | 0, 18 (+ pengawasan semua fase) |
| Agent 1 | Public API Data Analyst — inventaris katalog | 1 |
| Agent 2 | API Verification Engineer — verifikasi endpoint | 2 |
| Agent 3 | Product & Feature Discovery Engineer — peluang fitur | 3 |
| Agent 4 | Product Strategy & Technical Prioritization — skor & prioritas | 4 |
| Agent 5 | Application Feature Auditor — audit fitur existing | 5 |
| Agent 6 | API Architecture Engineer — desain arsitektur integrasi | 6 |
| Agent 7A/7B/7C | Feature Implementation Teams — implementasi fitur baru | 7 |
| Agent 8 | Feature Improvement Engineer — perbaikan fitur existing | 8 |
| Agent 9 | Bug Repair Engineer — perbaikan bug | 9 |
| Agent 10 | Network Reliability Engineer — keandalan network/API | 10 |
| Agent 11 | Security Engineer — keamanan & privasi | 11 |
| Agent 12 | UI/UX Engineer — integrasi UX | 12 |
| Agent 13 | Quality Engineer — pengujian | 13 |
| Agent 14 | Documentation Engineer — konsistensi dokumentasi & registry | 14 |
| Agent 15 | Integration Engineer — review integrasi | 15 |
| Agent 16 | Senior Code Reviewer — review independen | 16 |
| Agent 17 | Build Engineer — validasi build & rilis | 17 |

**Rantai keputusan:**

1. Agent 0 adalah satu-satunya yang menyetujui: perubahan arsitektur, penambahan dependency,
   perubahan file bersama (§5), dan dimulainya tiap fase implementasi.
2. Agent 6 mendesain arsitektur (Fase 6); Agent 0 menyetujui. Tanpa persetujuan tertulis
   (dokumen `06-ARCHITECTURE-DECISIONS.md`), Fase 7 **tidak boleh** dimulai.
3. Agent 16 independen dari implementasi — tidak boleh mereview pekerjaannya sendiri.
4. Konflik antar-agent diputuskan Agent 0. Bila Agent 0 tidak dapat memutuskan (butuh
   keputusan produk), eskalasi ke pemilik (Andikaa) dengan opsi + rekomendasi tertulis —
   jangan diam-diam memilih sendiri.

---

## 2. Aturan kerja bersama

### 2.1 Baca dulu, ubah kemudian (Rule 1 direktif)

- Sebelum menyentuh area apa pun: baca `00-BASELINE.md`, file kode aslinya, dan dokumen
  terkait (`01-ARSITEKTUR.md`, `02-KATALOG-FITUR.md`, `docs/DECISIONS.md`).
- Jangan berasumsi dokumentasi mencerminkan implementasi — drift terverifikasi ada
  (`00-BASELINE.md` §13). Bila dokumen dan kode bertentangan, **kode menang**; laporkan
  drift ke Agent 14.
- Setiap klaim faktual dalam laporan agent wajib menyebut file + baris (atau ID run/log).
  Klaim tanpa bukti ditolak Agent 0.

### 2.2 Larangan keras (Rule 3, 4, 6 direktif)

- **Tidak ada implementasi palsu:** tanpa mock yang disajikan sebagai data nyata, tanpa
  hasil hardcode yang disajikan sebagai live, tanpa status kesehatan provider yang
  direkayasa, tanpa klaim "terverifikasi" untuk endpoint yang hanya dibaca dokumentasinya.
  Mock hanya di lingkungan test terisolasi dan harus diberi label eksplisit.
- **Tidak ada API key/secret di kode, resource, test fixture, log, atau riwayat git.**
  Semua kredensial provider hanya lewat Cloudflare Worker secret atau SecretBox; kunci
  pengguna hanya lewat input pengguna + SecretBox/Keystore.
- **Tidak ada integrasi API hanya karena API itu ada** (Rule 3). Setiap kandidat harus lolos
  evaluasi Agent 1 → verifikasi Agent 2 → skor Agent 4 sebelum masuk implementasi.
- **Jangan melemahkan test** (`@Ignore`, hapus assertion, `ignoreFailures`, filter, dsb.)
  untuk membuat build hijau. Ini aturan turunan dari riwayat CI-fix repo ini.
- **Tanpa force-push, tanpa ubah default branch, tanpa hapus riwayat.**

### 2.3 Ownership dan file bersama

- Matriks lengkap: `00-OWNERSHIP-MATRIX.md`. Ringkasnya:
  - Setiap file/fitur punya **satu pemilik** per fase.
  - File bersama (daftar di `00-BASELINE.md` §14) hanya diubah pemilik yang ditunjuk, atau
    lewat proposal tertulis yang disetujui Agent 0.
  - Dua agent **dilarang** mengubah file yang sama dalam fase yang sama tanpa koordinasi
    eksplisit yang dicatat di dokumen fase masing-masing.
- Bila sebuah agent menemukan bug di luar ownership-nya: **jangan perbaiki diam-diam**.
  Catat di dokumen fase dengan file + baris + bukti, dan teruskan ke pemilik (Agent 5/9
  untuk bug; Agent 0 untuk konflik ownership).

### 2.4 Duplikasi

- Sebelum menulis implementasi baru, cari dulu di registry (`ToolRegistry`), engine
  (`core/engines`, `core/media`, `core/pdf`), dan dokumen fase sebelumnya.
- Aturan repo (SKILL.md §8): jangan membuat tiga implementasi untuk fitur yang sama; alias
  (`AliasTool`) adalah pola yang disetujui untuk dua pintu masuk satu implementasi.
- Agent 3 dan Agent 15 secara eksplisit memeriksa duplikasi; temuan duplikasi dicatat,
  bukan dihapus diam-diam.

### 2.5 Bahasa dan penamaan

- Dokumen inisiatif: **Indonesia** dengan istilah teknis Inggris (mengikuti repo).
- **Bahaya penomoran:** repo memakai "Fase P0–P19" (riwayat internal: P0–K8, Fase 15–17);
  inisiatif ini memakai "Phase 0–18". Selalu kualifikasi: tulis "Phase N (direktif)" untuk
  inisiatif ini dan "Fase Pxx" untuk riwayat internal. Jangan pernah menulis "Fase 5" tanpa
  kualifikasi.
- ID tool memakai format `XXX-NN` yang sudah ada (CORE/VID/AUD/IMG/PDF/CNV/NUS). ID baru
  hanya diberikan Agent 0/14 setelah registry diperiksa (tidak ada tabrakan).
- Semua string UI baru wajib id + en di `values/strings.xml` dan `values-en/strings.xml`.

---

## 3. Protokol handoff antar-fase

Setiap fase berakhir dengan **laporan fase** (format SKILL.md §9) + dokumen yang ditentukan
direktif, disimpan di `docs/public-api-expansion/`:

```
## Laporan Fase N (direktif)
- Selesai: <daftar + bukti>
- File yang diubah/dibuat: <jalur lengkap per item>
- Build/test: <perintah + hasil>
- Keputusan teknis: <ringkas, rujuk docs/DECISIONS.md bila ada>
- Asumsi: <daftar eksplisit>
- Blocker: <daftar + pemilik penyelesaian>
- Belum selesai / risiko: <jujur>
- Rekomendasi fase berikutnya
```

**Aturan handoff:**

1. Fase berikutnya **tidak dimulai** sebelum kriteria keluar fase sebelumnya terpenuhi
   (`00-IMPLEMENTATION-ROADMAP.md`) dan Agent 0 mencatat persetujuan.
2. Dokumen fase adalah kontrak: fase berikut bekerja dari dokumen itu, bukan dari ingatan
   atau ringkasan chat.
3. Bila fase berikut menemukan dokumen sebelumnya salah/tidak lengkap: catat sebagai
   "temuan koreksi" di dokumennya sendiri + beri tahu Agent 0; **jangan** mengedit dokumen
   fase sebelumnya secara diam-diam (koreksi lewat adendum yang ditandatangani Agent 0).
4. Setiap fase yang mengubah kode wajib mencantumkan hasil build/test yang sebenarnya
   dijalankan (perintah + angka), bukan "seharusnya hijau".

---

## 4. Paralelisasi

Agent boleh bekerja paralel **hanya bila** semua kondisi ini terpenuhi (direktif, Execution Order):

- Pekerjaan sudah disetujui Agent 0.
- Batas ownership jelas (matriks).
- Dependensi terpenuhi (roadmap).
- File bersama tidak diubah bersamaan.
- Perubahan kompatibel dengan arsitektur yang disetujui.

**Peta paralel yang diizinkan (setelah gate masing-masing):**

| Blok | Fase yang boleh paralel | Syarat |
|---|---|---|
| Investigasi | 1, 5 (setelah Fase 0) | 1 membaca dataset; 5 membaca kode existing; tidak ada file bersama yang diubah |
| Desain | 3, 4 (setelah Fase 2) | 3 menemukan peluang; 4 menilai — keduanya hanya menulis dokumen sendiri |
| Implementasi | 7A, 7B, 7C (setelah Fase 6 disetujui) | Batch fitur berbeda, ownership file berbeda (matriks) |
| Perbaikan | 8, 9, 10 (setelah Fase 7 batch pertama) | Area berbeda; 10 hanya menyentuh network setelah kontrak Fase 6 |
| Jaminan mutu | 11, 12, 13 | Audit/UX/test atas hasil implementasi; tidak mengubah implementasi langsung — temuan kembali ke pemilik |

**Tidak pernah paralel:** dua agent mengubah `ToolRegistry.kt`, `ToolModels.kt`,
`AppDatabase.kt`/`Entities.kt`, `app/build.gradle.kts`, `libs.versions.toml`, `AiClient.kt`,
`NusantaraHttp.kt`, `index.ts` gateway, atau `02-KATALOG-FITUR.md` pada saat yang sama.

---

## 5. File bersama — protokol perubahan

Untuk file di `00-BASELINE.md` §14:

1. Agent yang butuh mengubah file bersama menulis **proposal perubahan** (1 paragraf: apa,
   mengapa, file + baris, dampak) di dokumen fasenya.
2. Agent 0 menyetujui/menolak; bila disetujui, Agent 0 mencatatnya di
   `00-OWNERSHIP-MATRIX.md` (kolom "Perubahan disetujui").
3. Perubahan dilakukan dalam satu langkah kecil yang dapat di-review (bukan refactor besar).
4. Setelah perubahan, pemilik file menjalankan build + test terkait dan mencatat hasilnya.
5. Bila dua proposal bertabrakan, Agent 0 mengurutkan (satu dulu, satu sesudah) — tidak ada
   penggabungan paksa.

---

## 6. Standar bukti

| Jenis klaim | Bukti minimum |
|---|---|
| "Fitur X ada di kode" | Jalur file + nama class/fungsi + baris |
| "Tool Y terdaftar" | ID di `ToolRegistry` (grep) + file definisi |
| "API Z hidup" | Tanggal uji + metode + status HTTP + cuplikan respons (Fase 2) |
| "Test lulus" | Perintah + TOTAL/FAILURES/ERRORS/SKIPPED + ID run CI |
| "Build hijau" | Perintah + hasil + commit yang diuji |
| "Dependency versi V" | `gradle/libs.versions.toml` (bukan dokumen lain) |
| "Dokumen D benar" | Verifikasi silang terhadap kode (catat drift bila ada) |

**Dilarang:** mengutip status tanggal lama sebagai kondisi saat ini; mengutip angka dari
dokumen lain tanpa memeriksa sumbernya; mengklaim "terverifikasi" dari dokumentasi saja.

---

## 7. Eskalasi dan keputusan pemilik

Hal yang **wajib** eskalasi ke pemilik (bukan diputuskan agent sendiri):

- Menambah dependency baru (termasuk library API client).
- Mengubah `minSdk`/`targetSdk`, toolchain, atau struktur modul.
- Memakai provider berbayar / butuh kunci yang harus dibeli.
- Mengintegrasikan API dengan lisensi yang membatasi distribusi komersial.
- Menghapus/mengganti tool existing.
- Mengubah skema Room (versi naik) — perlu Migration (keputusan teknis, tetapi pemilik
  harus tahu dampaknya pada pengguna existing).
- Men-deploy gateway / mengisi secret produksi.
- Menambah izin Android baru.

Eskalasi disampaikan sebagai opsi + rekomendasi + konsekuensi, bukan pertanyaan terbuka.

---

## 8. Ritme kerja

- **Fase 0 selesai** → Agent 0 menyerahkan baseline + roadmap + matriks ini.
- Setiap fase: kerjakan → tulis dokumen → laporkan → Agent 0 verifikasi kriteria keluar →
  fase berikut.
- Tidak ada "selesai" yang dideklarasikan tanpa bukti (build/test/verifikasi) — mengikuti
  Final Directive: "Do not declare success without evidence."
- Bila sebuah fase menemukan blocker yang menghentikan seluruh inisiatif (mis. dataset
  katalog tidak dapat dibaca, gateway tidak dapat diverifikasi sama sekali), agent
  melaporkan ke Agent 0 **segera**, bukan di akhir fase.

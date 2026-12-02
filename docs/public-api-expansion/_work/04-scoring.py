# -*- coding: utf-8 -*-
"""Fase 4 — skoring 89 proposal F3 (Agent 4).

Sumber skor: 03-FEATURE-OPPORTUNITIES.md (katalog kanonik) +
02-API-VERIFICATION-RESULTS.json (status Fase 2, 2026-12-01).
Skala tiap kriteria 1-5. Bobot direktif:
  UV 25% | TF 20% | REL 15% | AQ 15% | UX 10% | MNT 10% | PS 5%
Jalankan: python3 04-scoring.py  -> mencetak tabel terurut + ringkasan,
dan menulis 04-PRIORITY-SCORE-table.md (tabel lengkap untuk disisipkan).
"""
import json

W = {"UV": 0.25, "TF": 0.20, "REL": 0.15, "AQ": 0.15, "UX": 0.10, "MNT": 0.10, "PS": 0.05}

# (id, judul singkat, UV, TF, REL, AQ, UX, MNT, PS, kelas, catatan skor)
S = [
 # ---- A. New Features (17) ----
 ("F3-A-01", "Ensiklopedia Wikipedia", 5, 4, 5, 4, 4, 4, 5, "A", "VERIFIED; Wikimedia stabil; UA wajib + CC BY-SA -> AQ 4"),
 ("F3-A-02", "Lirik Lagu (+fallback Lyrics.ovh)", 5, 4, 3, 3, 4, 4, 4, "A", "VERIFIED berantai; risiko azharimm (4 deployment saudara mati); hak cipta -> Fase 11"),
 ("F3-A-03", "Kuis Trivia", 4, 5, 4, 4, 4, 5, 5, "A", "VERIFIED; 1 req/5 dtk; konten EN"),
 ("F3-A-04", "Matahari Terbit & Terbenam", 3, 5, 4, 4, 3, 5, 4, "A", "VWL; atribusi wajib; koordinat dikirim -> PS 4"),
 ("F3-A-05", "Info Produk Pangan (Open Food Facts v3)", 4, 4, 4, 3, 3, 4, 5, "A", "VWL; v2 deprecated; akurasi data tak dijamin; tanpa pemindai v1"),
 ("F3-A-06", "Gempa Global (USGS)", 3, 5, 5, 5, 3, 5, 5, "A", "VERIFIED; lembaga pemerintah AS; reuse pola NUS-01"),
 ("F3-A-07", "Hasil Pertandingan Liga (OpenLigaDB)", 3, 4, 4, 3, 3, 4, 5, "A", "VERIFIED; fokus Bundesliga; cakupan liga lain belum teruji"),
 ("F3-A-08", "Data Formula 1 (Jolpica)", 3, 4, 4, 4, 3, 4, 5, "A", "VERIFIED; pengganti komunitas Ergast (mati)"),
 ("F3-A-09", "Radio Internet (Radio Browser)", 4, 4, 3, 3, 4, 3, 5, "A", "VWL; jalur mirror/DNS belum terkonfirmasi; stasiun bisa mati"),
 ("F3-A-10", "Metadata Musik (MusicBrainz + iTunes)", 3, 4, 3, 3, 3, 4, 5, "A", "VWL; MusicBrainz non-komersial + 1 req/dtk; iTunes batas UNVERIFIED"),
 ("F3-A-11", "Cek Tata Bahasa (LanguageTool)", 3, 3, 2, 2, 3, 4, 3, "A", "VWL; POST /v2/check BELUM diuji; dukungan id belum dicek -> DITAHAN"),
 ("F3-A-12", "Data Penerbangan (OpenSky, daftar saja)", 2, 3, 3, 3, 2, 4, 4, "A", "VWL; anonim 400 kredit/hari; tanpa peta nilainya rendah -> DITAHAN (peta)"),
 ("F3-A-13", "Radar Cuaca (RainViewer)", 4, 2, 3, 3, 4, 2, 4, "A", "VWL; butuh komponen peta/tile baru (besar); batas komersial -> DITAHAN"),
 ("F3-A-14", "Inspirasi Harian (bundle 6 provider)", 2, 5, 5, 4, 3, 5, 5, "A", "6 provider VERIFIED independen; JokeAPI safe-mode; icanhazdadjoke butuh header JSON"),
 ("F3-A-15", "Data Negara (World Bank)", 2, 5, 5, 5, 2, 5, 5, "A", "VERIFIED; institusi stabil; referensi, bukan alat harian"),
 ("F3-A-16", "Berita Antariksa (Spaceflight News)", 2, 5, 4, 4, 2, 5, 5, "A", "VERIFIED; niche"),
 ("F3-A-17", "Elevasi / Ketinggian (Open Topo Data)", 2, 5, 3, 3, 2, 4, 4, "A", "VWL; 1.000 call/hari ketat; koordinat dikirim"),
 # ---- B. Existing Feature Improvements (9) ----
 ("F3-B-01", "CORE-13 Kurs: riwayat + time-series (Frankfurter v2)", 4, 4, 3, 3, 4, 4, 5, "B", "v1 VERIFIED; endpoint time-series v2 BELUM diuji -> syarat uji dulu"),
 ("F3-B-02", "CORE-14 Kamus: sinonim, contoh, audio pelafalan", 3, 5, 5, 5, 4, 5, 5, "B", "Data sudah diterima gateway, hanya belum dirender"),
 ("F3-B-03", "NUS-10 Qur'an: terjemahan multi-bahasa + edisi", 5, 4, 4, 4, 4, 4, 5, "B", "Quran-api VERIFIED (440+ terjemahan, file statis); Quran Cloud VERIFIED"),
 ("F3-B-04", "CORE-15 Sholat: hitung mundur", 4, 5, 5, 5, 4, 5, 5, "B", "Client-side murni; tanpa panggilan baru"),
 ("F3-B-05", "NUS-04/05: pencarian client-side", 3, 5, 5, 5, 3, 5, 5, "B", "Data sudah diunduh penuh; tanpa panggilan baru"),
 ("F3-B-06", "CORE-12 Cuaca: prakiraan per jam + harian", 5, 4, 3, 3, 5, 4, 4, "B", "hourly/daily BELUM diuji; terikat keputusan komersial Open-Meteo -> DITAHAN"),
 ("F3-B-07", "NUS-11 Klasemen: pilih musim", 3, 5, 4, 4, 3, 5, 5, "B", "Parameter didukung provider; cek Fase 5 apakah sudah ada di UI"),
 ("F3-B-08", "CORE-12 Cuaca: kota favorit + lokasi terakhir", 3, 5, 5, 5, 4, 5, 5, "B", "DataStore saja; tanpa panggilan baru; tanpa izin lokasi"),
 ("F3-B-09", "NUS-07 Sekolah: filter negeri/swasta + jenjang", 3, 5, 4, 4, 3, 5, 5, "B", "Batal aman bila field filter tidak ada di respons (cek Fase 5)"),
 # ---- C. Existing Feature Repair (7) ----
 ("F3-C-01", "NUS-01 Gempa: pakai feed gempadirasakan.json", 4, 5, 5, 5, 4, 5, 5, "C", "VERIFIED; feed sama/host sama; 0 pemakaian di kode saat ini"),
 ("F3-C-02", "CORE-15 Sholat: fallback + cache (C04)", 5, 3, 3, 3, 4, 3, 5, "C", "MyQuran VERIFIED; lakuapik VWL tapi file Des 2026 404"),
 ("F3-C-03", "CORE-16 Kode Pos: paging + debounce (503 KB)", 4, 5, 5, 5, 4, 5, 5, "C", "Perubahan klien saja; provider VERIFIED"),
 ("F3-C-04", "CORE-14 Kamus: perbaiki deskripsi (Wiktionary)", 1, 5, 5, 5, 1, 5, 5, "C", "Perbaiki string saja; nilai rendah tapi biaya nol"),
 ("F3-C-05", "Uji route gateway ber-auth (26 tool cloud)", 5, 4, 3, 3, 2, 5, 4, "C", "Pekerjaan pengujian, bukan fitur; health saja VERIFIED; DITAHAN uji"),
 ("F3-C-06", "NUS-10 Qur'an: cache surah (349 KB diunduh ulang)", 4, 3, 5, 5, 3, 3, 5, "C", "Data statis; bagian dari F-02; dicatat sbg perbaikan perilaku"),
 ("F3-C-07", "CORE-11/12/13/14: berfungsi tanpa gateway", 5, 3, 3, 3, 5, 3, 4, "C", "Bergantung E-01/E-03/E-15/E-16; POST + komersial belum diputuskan"),
 # ---- D. Provider Replacement (6) ----
 ("F3-D-01", "Cuaca komersial: Open-Meteo -> P2 berkunci", 2, 2, 1, 1, 1, 3, 4, "D", "P2 DOCUMENTATION_ONLY; butuh kunci + keputusan monetisasi -> DITUNDA"),
 ("F3-D-02", "F1: Ergast (mati) -> Jolpica", 2, 5, 4, 4, 1, 5, 5, "D", "Keputusan provider saja; tanpa pekerjaan terpisah (masuk A-08)"),
 ("F3-D-03", "Currency-api: migrasi URL repo lama -> baru", 1, 5, 4, 3, 1, 4, 5, "D", "Dilipat ke E-02; bukan pekerjaan mandiri"),
 ("F3-D-04", "Berita: tidak ada pengganti keyless (Inshorts mati)", 2, 1, 1, 1, 2, 5, 5, "D", "P2 berkunci saja; tidak ada jalan keyless -> DITUNDA"),
 ("F3-D-05", "Kualitas udara: Juhe DITOLAK; OpenAQ/IQAir P2", 2, 1, 1, 1, 2, 5, 5, "D", "Juhe AUTH_REQUIRED + failing; pengganti P2 berkunci -> DITUNDA"),
 ("F3-D-06", "Terjemahan: kontinjensi bila libretranslate.de berubah", 2, 4, 2, 3, 1, 4, 3, "D", "Rencana kontinjensi untuk Fase 6, bukan eksekusi"),
 # ---- E. Provider Fallback (16) ----
 ("F3-E-01", "Frankfurter (langsung) -> CORE-13 Kurs", 5, 5, 5, 5, 4, 5, 5, "E", "VERIFIED; gratis termasuk komersial; tanpa kunci"),
 ("F3-E-02", "Currency-api (langsung) -> CORE-13 (fallback ke-2)", 3, 5, 3, 3, 3, 4, 5, "E", "VWL; flakiness CDN (timeout 20 dtk sekali); klaim 'no rate limit' tak terbukti"),
 ("F3-E-03", "Free Dictionary (langsung) -> CORE-14 Kamus", 5, 5, 5, 5, 4, 5, 5, "E", "VERIFIED; 'gratis selamanya'; tanpa kunci"),
 ("F3-E-04", "Wiktionary (langsung) -> CORE-14 (fallback ke-2)", 3, 4, 4, 4, 3, 4, 5, "E", "VWL; UA wajib; format respons berbeda"),
 ("F3-E-05", "Quran-api (langsung) -> NUS-10 Qur'an", 5, 4, 5, 4, 4, 4, 5, "E", "VERIFIED; file statis via jsDelivr; 440+ terjemahan (juga B-03)"),
 ("F3-E-06", "Quran Cloud (langsung) -> NUS-10 (fallback ke-2)", 3, 5, 4, 3, 3, 4, 5, "E", "VERIFIED; lisensi tidak terekstrak -> Fase 11"),
 ("F3-E-07", "firebaseio bachors -> NUS-10 (fallback ke-3)", 2, 5, 3, 3, 2, 4, 5, "E", "VERIFIED; data tertua; Firebase milik perseorangan"),
 ("F3-E-08", "Nominatim (langsung) -> geocode gateway", 4, 4, 4, 3, 4, 4, 3, "E", "VWL; 1 req/dtk; UA wajib; larang autocomplete; prasyarat C-07"),
 ("F3-E-09", "BigDataCloud -> reverse-geocode", 2, 5, 3, 3, 2, 4, 3, "E", "VWL; batas/lisensi UNVERIFIED; docs lama 404"),
 ("F3-E-10", "Sekolah devapi.id -> NUS-07", 3, 4, 4, 4, 3, 4, 5, "E", "VERIFIED; paginasi tak terdokumentasi -> cek dulu"),
 ("F3-E-11", "Kode Pos vanmason -> CORE-16", 3, 5, 3, 4, 3, 4, 5, "E", "VERIFIED; host perseorangan (web.id), tanpa SLA"),
 ("F3-E-12", "Lyrics.ovh -> Lirik azharimm", 3, 5, 4, 3, 3, 4, 4, "E", "VERIFIED; butuh artis+judul persis; batas/lisensi UNVERIFIED; dilipat ke A-02"),
 ("F3-E-13", "statically/lakuapik -> CORE-15 (cadangan luring)", 3, 3, 2, 3, 3, 3, 5, "E", "VWL; file Des 2026 404; dilipat ke C-02"),
 ("F3-E-14", "EuroRates -> CORE-13 (opsional, EUR saja)", 1, 5, 4, 3, 1, 4, 5, "E", "VERIFIED; hanya pasangan EUR; docs minimal -> DITOLAK (skip)"),
 ("F3-E-15", "LibreTranslate langsung -> CORE-11", 3, 3, 2, 2, 3, 4, 3, "E", "VWL; POST /translate BELUM diuji -> DITAHAN"),
 ("F3-E-16", "Open-Meteo langsung -> CORE-12", 4, 5, 4, 4, 4, 3, 4, "E", "VWL; HANYA bila non-komersial + guard; keputusan komersial -> DITAHAN"),
 # ---- F. Architecture Improvements (10) ----
 ("F3-F-01", "Lapisan HTTP bersama", 4, 2, 4, 4, 3, 5, 4, "F", "Besar; migrasi 4 klien bertahap; fondasi semua tool API"),
 ("F3-F-02", "Cache respons API (Room/OkHttp + TTL)", 4, 2, 4, 4, 4, 3, 5, "F", "Besar; Room baru + Migration; TTL per provider"),
 ("F3-F-03", "Retry + backoff terpadu", 4, 4, 4, 4, 3, 4, 5, "F", "Sedang; pola AiClient terbukti; terbaik di dalam F-01"),
 ("F3-F-04", "Provider registry + health tracking + fallback otomatis", 4, 2, 4, 3, 4, 2, 5, "F", "Besar; awas over-engineering (direktif); Fase 6 merancang sederhana"),
 ("F3-F-05", "Offline-cache data statis", 4, 3, 4, 5, 4, 3, 5, "F", "Sedang; bagian dari F-02 (prioritas data statis)"),
 ("F3-F-06", "Rate-limit client-side (throttle per provider)", 3, 4, 4, 4, 2, 4, 5, "F", "Sedang; batas Fase 2 sudah dipetakan; throttle hanya menunda"),
 ("F3-F-07", "User-Agent + atribusi terpusat", 2, 5, 4, 4, 1, 5, 5, "F", "Kecil-sedang; mencegah blokir + memenuhi lisensi"),
 ("F3-F-08", "Pagination terpadu", 3, 4, 4, 4, 3, 4, 5, "F", "Sedang; pola NUS-03/NUS-07 sudah ada"),
 ("F3-F-09", "Validasi respons + error mapping terpadu", 3, 4, 4, 4, 4, 4, 5, "F", "Sedang; menangkap 200 berisi payload error (REST Countries)"),
 ("F3-F-10", "Pengaturan provider + diagnostik API (Settings)", 3, 4, 3, 4, 3, 4, 4, "F", "Sedang; diagnostik read-only; pemilih provider opt-in"),
 # ---- G. User Experience Improvements (9) ----
 ("F3-G-01", "Penempatan tool baru (tanpa grup baru)", 3, 4, 5, 5, 4, 4, 5, "G", "Keputusan IA Fase 12; tanpa kode mandiri"),
 ("F3-G-02", "Sorotan 'Baru' di Beranda + pencarian", 3, 5, 5, 5, 4, 4, 5, "G", "Kecil; badge butuh kedaluwarsa (mis. 2 rilis)"),
 ("F3-G-03", "Kesegaran data di UI (tanggal + sumber)", 4, 4, 5, 5, 4, 4, 5, "G", "Kecil-sedang; prasyarat kejujuran cache F-02"),
 ("F3-G-04", "Error state membedakan penyebab + 'coba provider lain'", 4, 4, 4, 4, 5, 4, 5, "G", "Sedang; butuh F-09 + F-04"),
 ("F3-G-05", "Onboarding gateway + mode tanpa-gateway", 4, 4, 4, 4, 5, 4, 4, "G", "Sedang; pasangan C-07; fallback dulu, gateway sbg peningkatan"),
 ("F3-G-06", "Penanda bahasa + terjemahkan hasil (konten EN)", 3, 4, 4, 4, 3, 4, 4, "G", "Kecil-sedang; pasangan A-03/A-14; via CORE-11"),
 ("F3-G-07", "Loading/empty/retry konsisten (checklist + reuse)", 3, 5, 5, 5, 4, 5, 5, "G", "Kecil; checklist pola + reuse ToolScreen; tanpa komponen baru"),
 ("F3-G-08", "Aksesibilitas hasil API (TalkBack dsb.)", 3, 5, 5, 5, 4, 5, 5, "G", "Kecil; audit per layar baru"),
 ("F3-G-09", "Diagnostik provider di Pengaturan (sisi UX)", 3, 4, 3, 4, 3, 4, 4, "G", "Sedang; duplikat F-10 dari sisi UX -> dilipat ke F-10"),
 # ---- H. Security and Privacy Improvements (8) ----
 ("F3-H-01", "Token instal AI DataStore plaintext -> SecretBox", 3, 3, 4, 5, 1, 4, 5, "H", "Sedang; migrasi kredensial (uji migrasi Fase 13); satu-satunya kredensial plaintext"),
 ("F3-H-02", "Kunci API tidak pernah di APK (kebijakan + guard)", 3, 5, 5, 5, 1, 5, 5, "H", "Kecil; kebijakan + tinjau Fase 11/16; mencegah kebocoran massal"),
 ("F3-H-03", "Consent + pengungkapan pengiriman data ke pihak ketiga", 3, 3, 5, 5, 3, 4, 5, "H", "Sedang; perluas pola consent ke tool REST langsung; prasyarat E-15/E-16/A-11"),
 ("F3-H-04", "User-Agent identifikasi wajib", 2, 5, 4, 4, 1, 5, 5, "H", "Kecil; duplikat F-07 dari sisi keamanan -> dilipat ke F-07"),
 ("F3-H-05", "Batas ukuran respons + parse aman", 3, 4, 4, 4, 2, 4, 5, "H", "Kecil-sedang; batas di lapisan bersama + uji payload besar"),
 ("F3-H-06", "Tanpa pengecualian cleartext (Universities List tetap ditolak)", 2, 5, 5, 5, 1, 5, 5, "H", "Keputusan dipertahankan; tanpa pekerjaan"),
 ("F3-H-07", "Atribusi + lisensi di UI dan docs/LICENSES.md", 2, 5, 4, 4, 1, 5, 5, "H", "Kecil; komponen atribusi + LICENSES.md (Agent 14)"),
 ("F3-H-08", "Hak cipta lirik (kutipan + atribusi)", 2, 5, 4, 3, 1, 5, 4, "H", "Kecil; prasyarat Fase 11; dilipat ke A-02"),
 # ---- I. Performance Improvements (7) ----
 ("F3-I-01", "Cache sebagai efisiensi jaringan", 4, 2, 4, 4, 4, 3, 5, "I", "Besar; duplikat F-02 dari sisi kinerja -> dilipat ke F-02"),
 ("F3-I-02", "Paging CORE-16 (503 KB -> halaman kecil)", 4, 5, 5, 5, 4, 5, 5, "I", "Kecil; duplikat C-03 dari sisi kinerja -> dilipat ke C-03"),
 ("F3-I-03", "Parse streaming / lazy-load payload besar", 3, 3, 4, 4, 3, 3, 5, "I", "Sedang; tunda sesudah F-02"),
 ("F3-I-04", "Debounce pencarian (semua tool pencarian API)", 3, 5, 4, 4, 3, 5, 5, "I", "Kecil; 300-500 ms; Nominatim larang autocomplete"),
 ("F3-I-05", "Rate-limit / backoff client-side", 3, 4, 4, 4, 2, 4, 5, "I", "Sedang; duplikat F-06 -> dilipat ke F-06"),
 ("F3-I-06", "Cache tile radar (dengan A-13)", 2, 2, 3, 3, 3, 3, 5, "I", "Sedang; tanpa komponen peta tidak berlaku -> dilipat ke A-13"),
 ("F3-I-07", "Tanpa dependency baru (ukur APK tiap rilis)", 3, 5, 5, 5, 2, 5, 5, "I", "Kebijakan + gerbang ukur Fase 17"),
]

def total(s):
    vals = s[2:9]
    return sum(v * w for v, w in zip(vals, W.values()))

rows = []
for s in S:
    t = total(s)
    rows.append((s[0], s[1], s[2], s[3], s[4], s[5], s[6], s[7], s[8], round(t, 2), s[9], s[10]))

assert len(rows) == 89, len(rows)
rows.sort(key=lambda r: (-r[9], r[0]))

print(f"Jumlah proposal: {len(rows)}")
print(f"Skor tertinggi: {rows[0][9]}  terendah: {rows[-1][9]}")
print(f"Rata-rata: {sum(r[9] for r in rows)/len(rows):.2f}")
print()
print("=== 10 BESAR ===")
for i, r in enumerate(rows[:10], 1):
    print(f"{i:2}. {r[9]:.2f}  {r[0]} — {r[1]}")
print()
print("=== 10 TERENDAH ===")
for r in rows[-10:]:
    print(f"{r[9]:.2f}  {r[0]} — {r[1]}")
print()
print("=== DISTRIBUSI SKOR ===")
import collections
buckets = collections.Counter()
for r in rows:
    if r[9] >= 4.30: buckets["≥4.30"] += 1
    elif r[9] >= 4.00: buckets["4.00–4.29"] += 1
    elif r[9] >= 3.50: buckets["3.50–3.99"] += 1
    elif r[9] >= 3.00: buckets["3.00–3.49"] += 1
    else: buckets["<3.00"] += 1
for k in ["≥4.30", "4.00–4.29", "3.50–3.99", "3.00–3.49", "<3.00"]:
    print(f"{k}: {buckets[k]}")
print()
print("=== PER KATEGORI (rata-rata) ===")
for cat in "ABCDEFGHI":
    cs = [r[9] for r in rows if r[10] == cat]
    print(f"{cat}: n={len(cs)} rata-rata {sum(cs)/len(cs):.2f} maks {max(cs):.2f}")

# Tulis tabel lengkap (terurut) sebagai markdown
lines = []
lines.append("| # | ID | Proposal | UV 25% | TF 20% | REL 15% | AQ 15% | UX 10% | MNT 10% | PS 5% | **Total** | Catatan skor |")
lines.append("|---:|---|---|---:|---:|---:|---:|---:|---:|---:|---:|---|")
for i, r in enumerate(rows, 1):
    lines.append(f"| {i} | {r[0]} | {r[1]} | {r[2]} | {r[3]} | {r[4]} | {r[5]} | {r[6]} | {r[7]} | {r[8]} | **{r[9]:.2f}** | {r[11]} |")
open("04-PRIORITY-SCORE-table.md", "w").write("\n".join(lines) + "\n")

# Tabel per kategori (urutan ID) untuk lampiran
lines2 = []
lines2.append("| ID | Proposal | UV | TF | REL | AQ | UX | MNT | PS | **Total** |")
lines2.append("|---|---|---:|---:|---:|---:|---:|---:|---:|---:|")
for s in S:
    t = total(s)
    lines2.append(f"| {s[0]} | {s[1]} | {s[2]} | {s[3]} | {s[4]} | {s[5]} | {s[6]} | {s[7]} | {s[8]} | **{t:.2f}** |")
open("04-PRIORITY-SCORE-table-by-id.md", "w").write("\n".join(lines2) + "\n")

# JSON ringkas untuk audit
json.dump([{"id": r[0], "title": r[1], "UV": r[2], "TF": r[3], "REL": r[4],
            "AQ": r[5], "UX": r[6], "MNT": r[7], "PS": r[8], "total": r[9],
            "category": r[10], "note": r[11]} for r in rows],
          open("04-scoring.json", "w"), indent=1, ensure_ascii=False)
print("\nTabel ditulis: 04-PRIORITY-SCORE-table.md, 04-PRIORITY-SCORE-table-by-id.md, 04-scoring.json")

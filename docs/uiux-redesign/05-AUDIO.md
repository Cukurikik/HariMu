# Fase 5 — AUDIO Analog Tape Deck (UI/UX Redesign)

> Arah v4 #01 yang di-keep pemilik 2026-12-03: VU meter berjarum, rol pita berputar, kenop chunky, tombol REC fisik (ref. Teenage Engineering OP-1 / Walkman / Marantz). Target: 28 tools audio. Rencana: `docs/uiux-redesign/00-IMPLEMENTATION-PLAN.md` §3.5; desain sistem: `docs/DESIGN-SYSTEM.md` §8.6; keputusan: `docs/DECISIONS.md` butir 42.

## 1. Ringkasan hasil

- **Panel Tape Deck baru** di atas pane timeline `AudioStudioScreen`: strip kayu, baris rol–VU–VU–rol, strip label kaset (judul proyek + klip aktif + timecode — semua data nyata).
- **Jarum VU HANYA dari data nyata** — amplitudo waveform klip pada posisi playhead (`TapeDeckMath.vuStereoLevelsAtPlayhead`): puncak waveform (72 per klip, sudah ada di state VM) × gain efektif nyata (gain klip × volume track × volume master, aturan mute/solo sama dengan engine preview) → split kiri/kanan hukum pan constant-power dari `pan` track yang sebenarnya. Dijeda / tanpa klip pada playhead → level 0, jarum diam di kiri. **Tidak ada level dari ExoPlayer** (tidak ada API-nya di jalur preview) dan tidak ada angka acak/sinus.
- **Rol pita HANYA dari playhead nyata** — sudut = fungsi murni `playheadPositionMs` (supply 0,4 rps, take-up 0,55 rps — stilasi tetap yang terdokumentasi; dijeda membeku, seek melonjak konsisten).
- **Bottom bar dibangun ulang sebagai transport deck:** REC merah (→ Voice Recorder CORE-06 lewat callback) + rewind + play/pause + **STOP baru** + toggle mixer + kenop putar Volume / Pan / Gain (menggantikan Slider volume master).
- **Aksen Tape Deck di komponen lama:** playhead + waktu ruler `ElectricOrange` → `TapeVuOrange`; slider gain inspector → `TapeVuOrange`; strip kayu di header track, kartu inspector, kartu hero hub, header kategori; baris dialog proyek berstrip kayu; hub mendapat subtitle jumlah tool nyata.
- **@Test: 629 → 637** (8 test murni baru, 0 @Ignore). **Strings: 1273 → 1282** ID/EN, parity penuh (terverifikasi dari disk, nol perbedaan nama).
- **ktlint 0** pada 9 file Kotlin yang diubah/ditambah. **check-secrets OK.** Compile lokal `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin`: lihat §7 (menunggu hasil saat laporan ditulis / hasil di bawah).
- **Tidak ada perubahan ToolRegistry/ToolContract, tidak ada dependensi baru, tidak ada test lama yang dilemahkan/dihapus.**

## 2. File yang diubah / dibuat

| File | Perubahan |
|---|---|
| `app/src/main/java/com/harimu/app/core/design/audio/AnalogTapeComponents.kt` | **BARU.** `TapeDeckMath` (objek murni) + `VuMeter` + `TapeReel` + `RotaryKnob` + `TransportButton` + `TapeDeckPanel`. |
| `app/src/test/java/com/harimu/app/AnalogTapeComponentsTest.kt` | **BARU.** 8 test murni (Robolectric runner, pola Fase 4). |
| `app/src/main/java/com/harimu/app/feature/studios/AudioStudioScreen.kt` | Panel `TapeDeckPanel` di atas pane timeline (level VU dihitung dari `state.clipWaveforms` + playhead nyata); bottom bar → transport deck; param opsional `onOpenVoiceRecorder`; strip kayu pada baris dialog proyek. |
| `app/src/main/java/com/harimu/app/core/design/audio/AudioTimelineTrack.kt` | Playhead + waktu ruler `ElectricOrange` → `TapeVuOrange`; strip kayu 3 dp di header track. |
| `app/src/main/java/com/harimu/app/core/design/audio/AudioClipInspector.kt` | Slider gain `ElectricOrange` → `TapeVuOrange`; strip kayu 4 dp di atas kartu. |
| `app/src/main/java/com/harimu/app/core/design/audio/AudioToolLauncherCard.kt` | Strip kayu di kartu hero hub + header kategori. |
| `app/src/main/java/com/harimu/app/feature/studios/AudioForgeScreen.kt` | Subtitle jumlah tool nyata (`tool_count_badge`, cerminan header VideoForge), disembunyikan saat mencari. |
| `app/src/main/java/com/harimu/app/MainActivity.kt` | `AudioStudioRoute` menyambung `onOpenVoiceRecorder = { navController.navigate(VoiceRecorderRoute) }` (1 baris). |
| `app/src/main/java/com/harimu/app/core/design/ComponentPreviews.kt` | `PreviewAnalogTapeDeck` (terang + gelap). |
| `app/src/main/res/values/strings.xml`, `app/src/main/res/values-en/strings.xml` | String batch 5: 9 butir baru (lihat §4). |
| `docs/DESIGN-SYSTEM.md` | §8.6 baru (Komponen Audio Fase 5). |
| `docs/DECISIONS.md` | Butir 42 baru. |
| `docs/uiux-redesign/05-AUDIO.md` | Laporan ini. |

File Fase 4 tidak disentuh (kecuali `ComponentPreviews.kt` yang memang tempat preview bersama — hanya penambahan di akhir file).

## 3. Kontrak kejujuran — apa yang bergerak dan dari data apa

| Elemen bergerak | Sumber data nyata | Bukti |
|---|---|---|
| Jarum VU kiri/kanan | Puncak waveform klip yang menutupi playhead × gain efektif (klip × track × master, mute/solo) → split pan constant-power | `TapeDeckMath.vuStereoLevelsAtPlayhead`, diuji 4 test (§5) |
| Sudut rol kiri/kanan | `playheadPositionMs` (murni; 0,4 / 0,55 rps stilasi tetap) | `TapeDeckMath.reelAngleDegrees`, diuji |
| Sudut jarum | Level → dB (−20..+3) → sudut (−42°..+42°), zona merah ≥ 0 dB | `vuLevelToDb` / `vuDbToAngle`, diuji |
| Kenop Volume/Pan/Gain | `state.masterVolume`, `pan` track terpilih, `gainDb` klip terpilih (semua parameter yang benar-benar ada) | `RotaryKnob` + `TapeDeckMath.knob*`, diuji |
| Titik merah "memutar" di panel | `state.isPlaying` | `TapeDeckPanel` |
| Timecode panel | `state.playheadPositionMs` (format yang sama dengan ruler) | `TapeDeckPanel` |

Yang **tidak** dibuat (dan alasannya ada di §6): level audio dari ExoPlayer (tidak ada API-nya di jalur preview), kenop Kecepatan/Pitch (tidak ada parameternya di studio), rak kaset (tidak ada sumber datanya di hub).

## 4. String (batch 5)

9 butir baru di kedua file (paritas **1282/1282**, nol perbedaan nama — terverifikasi dari disk):

| Nama | ID | EN |
|---|---|---|
| `tape_deck_panel_label` | Analog Tape Deck | Analog Tape Deck |
| `tape_knob_gain` | Gain | Gain |
| `tape_knob_pan` | Pan | Pan |
| `tape_knob_volume` | Volume | Volume |
| `tape_transport_rec` | Rekam | Record |
| `tape_transport_stop` | Berhenti | Stop |
| `tape_vu_left` | Kiri | Left |
| `tape_vu_right` | Kanan | Right |
| `tape_vu_level_cd` | Meter VU %1$s, %2$s dB | %1$s VU meter, %2$s dB |

Dipakai ulang (tanpa string baru): `tool_count_badge` ("%1$d tool"), `audio_cd_play_pause`, `audio_studio_rewind`, `audio_studio_pan_center`. Tanpa penghapusan yatim.

## 5. Test

**Baru: `AnalogTapeComponentsTest` — 8 test murni** (`@RunWith(RobolectricTestRunner::class)`, `@Config(sdk = [36], application = Application::class)`, pola Fase 4; tanpa Compose UI test — repo nol `createComposeRule`):

1. `vuStereoLevelsFollowWaveformAtPlayhead` — level mengikuti puncak waveform pada playhead (0 di awal klip, ~0,31 di tengah, 0 di luar klip, 0 tanpa waveform).
2. `vuStereoLevelsRespectMuteSoloAndMasterVolume` — track ter-mute → 0; solo di track lain (tanpa klip) membisukan track ini; track yang di-solo tetap terdengar; master 0 → 0; master 0,5 → setengah level.
3. `vuStereoLevelsSplitByPan` — pan −1 → kiri penuh/kanan 0; pan +1 → sebaliknya; pan 0 → kiri == kanan (0,7071, constant-power).
4. `vuStereoLevelsRespectClipTrimWindow` — playhead memakai posisi sumber setelah trim (awal trim 2.000 ms → ~0,079; akhir trim 8.000 ms → ~0,55).
5. `vuLevelToDbAndAngleMapsScale` — 1,0 → 0 dB; 0,0 → −20 dB; 0,5 → −6,02 dB; sudut min/maks di −20/+3 dB; monoton naik; zona merah tepat di 0 dB; jepit di luar rentang.
6. `reelAngleIsPureFunctionOfPlayhead` — 0 ms → 0°; deterministik; satu putaran penuh (2.500 ms @ 0,4 rps) kembali ke 0°; laju berbeda → sudut berbeda.
7. `knobMappingRoundTrips` — nilai ↔ fraksi ↔ sudut bolak-balik (−135°..+135°); jepit di luar rentang.
8. `knobValueAfterDragMovesAndClamps` — seret ke atas menaikkan, ke bawah menurunkan; 180 px = satu rentang penuh; jepit di batas (termasuk rentang negatif gain/pan).

**Total @Test: 629 → 637** (dihitung dari disk: `grep -rho "@Test"` = 637; **0 @Ignore**). **Test lama yang diperbarui: tidak ada.** Semua `testTag` audio lama dipertahankan (`audio_studio_play_pause_btn`, `audio_studio_mixer_toggle`, `audio_studio_time_ruler`, `audio_clip_inspector`, `audio_inspector_gain_slider`, `audio_tool_card_*`, `audio_forge_*`).

**Koreksi asersi saat penulisan (bukan pelemahan — hitungan saya sendiri yang salah, diperbaiki sebelum verifikasi):** solo harus diuji dengan track solo *tanpa klip* (track solo berklip justru terdengar); level awal trim = 0,0786 (bukan ~0,16); level 0 → sudut minimum −42° (bukan 0°); drag +90 px dari −12 dB pada rentang −24..+24 = +12 dB (bukan 0).

## 6. Keputusan teknis (dicatat juga di `docs/DECISIONS.md` butir 42)

- **Gerbang VU (§2.5): opsi (a) DIPILIH.** Jarum dari amplitudo waveform klip pada posisi playhead. Opsi (b) DITOLAK: tidak ada API level ExoPlayer di jalur preview (grep: tidak ada `AudioProcessor`/`Visualizer`/`audioSessionId`; hanya `SonicAudioProcessor` di engine ekspor); `Visualizer` butuh audio session + izin tambahan dan mengukur output campuran; tap `AudioProcessor` kustom adalah pekerjaan engine — di luar restyle.
- **REC: `ToolRoute("CORE-06")` SALAH — tidak dipakai.** `ToolScreen` tidak punya penanganan rute dedicated; navigasi ke sana akan me-render Voice Recorder sebagai layar generik yang rusak. Solusi: callback opsional `onOpenVoiceRecorder` (pola yang sama dengan `onOpenAudioStudio`/`onOpenEqualizer`), disambung di `MainActivity` ke `VoiceRecorderRoute` (rute ada: `MainActivity.kt:122`). REC hanya tampil bila callback != null.
- **Kenop menyimpang dari rencana: tidak ada kenop Kecepatan/Pitch.** Tidak ada parameter playback-speed/pitch di studio (grep 0; hanya `VideoPreview.kt:183` yang memakai). Menambahnya = perilaku engine baru. Kenop mengikat parameter nyata: Volume master (0..2), Pan track terpilih (−1..1), Gain klip terpilih (−24..+24 dB). Slider inspector dipertahankan — tidak ada slider vertikal yang digantikan.
- **"Rak kaset" menyimpang dari rencana: tidak diimplementasikan.** Tidak ada daftar rekaman di `AudioForgeScreen` (tidak ada sumber datanya); proyek tersimpan tetap di dialog proyek studio (barisnya berstrip kayu).
- **Sudut rol = stilasi tetap, gerakan 1:1 dengan playback nyata.** Laju 0,4/0,55 rps terdokumentasi sebagai stilasi; yang dijaga adalah sudut sebagai fungsi murni playhead (dijeda membeku, seek konsisten).
- **STOP baru** memakai perilaku akhir-timeline yang sudah ada (`seekPlayhead(0)` + `setPlaying(false)` + `pauseAll()` + `seekTo`) — bukan perilaku baru.
- **Aksesibilitas kenop:** semantics `progressBarRangeInfo` + aksi `setProgress` (TalkBack) + tombol panah keyboard (langkah = rentang/20). VU meter punya `contentDescription` ("Meter VU Kiri, +3 dB"). Tombol transport 56 dp (≥ 48 dp).

## 7. Verifikasi lokal

- **Strings:** ID 1282, EN 1282, `comm` nama string = nol perbedaan. 9 string `tape_*` di kedua file.
- **@Test:** 637 total (629 + 8), 0 @Ignore — dihitung dari disk.
- **ktlint:** 0 pelanggaran pada 9 file Kotlin yang diubah/ditambah (awalnya 10 pelanggaran format di `AnalogTapeComponents.kt` — signature multi-baris + expression body — diperbaiki dengan `ktlint --format`, lalu 0).
- **check-secrets:** `check-secrets: OK (tidak ada pola secret / bypass / host terlarang / cleartext)` — exit 0.
- **Compile lokal: BUILD SUCCESSFUL.** `:app:compileDebugKotlin` + `:app:compileDebugUnitTestKotlin` — **BUILD SUCCESSFUL in 13m 16s, exit 0** (log: `~/workspace/harimu-local-logs/05-compile2.txt`, baris 272). Catatan: percobaan pertama GAGAL (4m 30s) dengan 5 error kompilasi nyata — import `fillMaxSize` yang hilang di `AnalogTapeComponents.kt` (3 lokasi), konten `Surface` di `AudioToolLauncherCard.kt` bukan `BoxScope` (`.align(Alignment.TopCenter)` tidak berlaku — diperbaiki dengan membungkus isi Surface dalam `Column`), dan `AudioTimelineMath.formatPan` butuh argumen `centerLabel` kedua (diisi `stringResource(R.string.audio_studio_pan_center)` yang sudah ada). Ketiganya diperbaiki, ktlint 0 lagi, compile kedua sukses. Satu percobaan compile gagal instan (exit 127) karena bug precedence shell saya sendiri (`&` membuat rantai export ikut ter-background) — bukan masalah kode; dijalankan ulang dengan benar. Peringatan di log: 19 warning, semuanya pra-ada (mis. `Phase13RoomMigrationTest.kt:136` — pembuatan `Json` redundan), nol dari file Fase 5. Daemon Kotlin sempat gagal konek 2× (pesan "Failed connecting to the daemon", fallback "Compile without Kotlin daemon") — catatan infrastruktur, build tetap sukses tanpa daemon.
- **Eksekusi test lokal TIDAK dicoba** (pola baku: Gradle Test Executor timeout di VM ini; verifikasi penuh lewat CI setelah push).

## 8. Yang belum terverifikasi (untuk CI setelah push)

- Total @Test di CI diharapkan **637, FAILURES=0** (629 Fase 4 + 8 baru).
- Tidak ada perubahan perilaku test lama yang diharapkan (semua `testTag` dipertahankan; satu-satunya perubahan perilaku: Slider volume master → kenop; play/pause kini tombol transport netral, bukan `FilledIconButton` ungu — tidak ada test yang mengasert warna tombol).
- Perlu dicek di CI: `AudioForgeAndStudioTest` (harness ActivityController + pengumpulan semantics manual — sama seperti Fase 2) dan `AudioAuditB7Test` tetap hijau; bila ada test yang mengasert Slider volume master di bottom bar, itu akan terlihat di log CI (grep lokal: tidak ada test yang menyentuh Slider itu).

## 9. Catatan untuk koordinator (push)

- **JANGAN push sebelum CI Fase 4 (commit `b625407`) hijau.** Fase 5 ini dibangun di atas `b625407`.
- Manifest push (vs `b625407`, harap diverifikasi ulang dengan `compare_remote_13.py` sebelum push): 14 file — 2 file baru (`AnalogTapeComponents.kt`, `AnalogTapeComponentsTest.kt`), 7 file Kotlin diubah (`AudioStudioScreen.kt`, `AudioTimelineTrack.kt`, `AudioClipInspector.kt`, `AudioToolLauncherCard.kt`, `AudioForgeScreen.kt`, `MainActivity.kt`, `ComponentPreviews.kt`), 2 file strings, `docs/DESIGN-SYSTEM.md`, `docs/DECISIONS.md`, dan laporan ini (`docs/uiux-redesign/05-AUDIO.md`).
- **Perhatian:** working tree berisi BANYAK file dari fase-fase Big Task yang belum ter-commit secara lokal (HEAD lokal masih `6092ac6`) — push HANYA 13 file di atas lewat manifest NUL, jangan seluruh delta.
- Setelah push: spawn monitor CI (harapkan TOTAL=637 FAILURES=0), lalu delegasikan **Fase 6 — CONVERTER+CORE Pipeline Factory** (rencana §3.6).

## 10. Rekomendasi fase berikutnya (Fase 6 — CONVERTER+CORE Pipeline Factory)

- Baca rencana §3.6 + laporan Fase 1–5 sebelum mulai; pola yang sama: audit dulu, restyle tanpa mengubah perilaku, test murni untuk logika baru, tanpa Compose UI test.
- Perhatian khusus: 52 tools (Converter + Core) — area terbesar; antrean batch adalah inti arah Pipeline Factory; pastikan setiap indikator antrean membaca `UploadQueue`/status job yang sebenarnya (aturan kejujuran §0.1 no. 2 — jangan ulangi kesalahan Kantor Agent).

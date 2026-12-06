package com.harimu.app.core.network

import com.harimu.app.core.toolapi.ProviderAlternative
import com.harimu.app.core.toolapi.ToolFailureAction

/**
 * Fungsi API yang punya lebih dari satu provider (F-11/G-04, C-12).
 *
 * SATU sumber kebenaran untuk daftar ini — dipakai kartu diagnostik
 * ([ApiDiagnosticsCard]) DAN aksi "coba provider lain" saat tool gagal
 * (G-04). Id provider di sini HARUS sama dengan id langkah
 * [FallbackStep.providerId] di rantai masing-masing fungsi (C-06):
 * override yang tidak cocok dengan langkah mana pun diabaikan oleh
 * [ProviderChain.applyOverride], jadi id yang salah di sini membuat tombol
 * "coba provider lain" tidak berpengaruh.
 */
data class OverrideFunction(
    val functionId: String,
    val labelId: String,
    val labelEn: String,
    val providers: List<ProviderAlternative>
)

val OVERRIDE_FUNCTIONS = listOf(
    OverrideFunction(
        "NUS-07",
        "Sekolah",
        "Schools",
        listOf(
            ProviderAlternative("api-sekolah-indonesia", "API Sekolah Indonesia"),
            ProviderAlternative("devapi-id", "devapi.id")
        )
    ),
    OverrideFunction(
        "CORE-16",
        "Kode pos",
        "Postal codes",
        listOf(
            ProviderAlternative("alamat.thecloudalert.com", "thecloudalert"),
            ProviderAlternative("vanmason", "vanmason")
        )
    ),
    OverrideFunction(
        "CORE-15",
        "Jadwal sholat",
        "Prayer times",
        listOf(
            ProviderAlternative("myquran", "MyQuran"),
            ProviderAlternative("c04-statically", "jadwalsholatorg")
        )
    ),
    OverrideFunction(
        "CORE-12",
        "Cuaca / geocode",
        "Weather / geocode",
        listOf(
            ProviderAlternative("gateway-geocode", "AI Gateway"),
            ProviderAlternative("nominatim", "Nominatim")
        )
    ),
    OverrideFunction(
        "CORE-13",
        "Kurs",
        "Currency",
        listOf(
            ProviderAlternative("gateway-rates", "AI Gateway"),
            ProviderAlternative("frankfurter-direct", "Frankfurter"),
            ProviderAlternative("currency-api-direct", "Currency-api")
        )
    ),
    OverrideFunction(
        "CORE-14",
        "Kamus",
        "Dictionary",
        listOf(
            ProviderAlternative("gateway-dictionary", "AI Gateway"),
            ProviderAlternative("free-dictionary-direct", "Free Dictionary"),
            ProviderAlternative("wiktionary-direct", "Wiktionary")
        )
    ),
    OverrideFunction(
        "CORE-27",
        "Lirik lagu",
        "Song lyrics",
        listOf(
            ProviderAlternative("song-lyrics-api-azharimm.vercel.app", "azharimm"),
            ProviderAlternative("api.lyrics.ovh", "Lyrics.ovh")
        )
    ),
    OverrideFunction(
        "CORE-29",
        "Cek Tata Bahasa",
        "Grammar check",
        listOf(
            ProviderAlternative("gateway-grammar", "AI Gateway"),
            ProviderAlternative("languagetool-direct", "LanguageTool langsung")
        )
    ),
    OverrideFunction(
        "AUD-29",
        "Cari Metadata Musik",
        "Music metadata search",
        listOf(
            ProviderAlternative("gateway-music", "AI Gateway"),
            ProviderAlternative("itunes-direct", "iTunes langsung")
        )
    ),
    OverrideFunction(
        "CORE-30",
        "Data Negara",
        "Country data",
        listOf(
            ProviderAlternative("gateway-country", "AI Gateway"),
            ProviderAlternative("worldbank-direct", "World Bank langsung")
        )
    ),
    OverrideFunction(
        "CORE-31",
        "Radar Cuaca",
        "Weather radar",
        listOf(
            ProviderAlternative("gateway-radar", "AI Gateway"),
            ProviderAlternative("rainviewer-direct", "RainViewer langsung")
        )
    ),
    OverrideFunction(
        "CORE-32",
        "Data Penerbangan",
        "Flight data",
        listOf(
            ProviderAlternative("opensky-direct", "OpenSky langsung"),
            ProviderAlternative("gateway-flights", "AI Gateway")
        )
    ),
    OverrideFunction(
        "NUS-10",
        "Al-Qur'an",
        "Quran",
        listOf(
            ProviderAlternative("quran-api-id", "Quran API"),
            ProviderAlternative("quran-api-jsdelivr", "jsDelivr"),
            ProviderAlternative("quran-cloud", "Quran Cloud"),
            ProviderAlternative("quran-firebaseio", "Firebase")
        )
    )
)

/**
 * Aksi terstruktur untuk kegagalan tool berantai provider (G-04).
 * Mengembalikan null bila tool tidak punya provider alternatif (bukan tool
 * rantai) — pemanggil menampilkan kartu gagal biasa tanpa tombol
 * "coba provider lain". Override yang tidak cocok dengan provider mana pun
 * dinormalisasi ke null (otomatis), sama seperti [ProviderChain.applyOverride].
 */
fun failureActionFor(toolId: String, currentOverrideProviderId: String?): ToolFailureAction? {
    val fn = OVERRIDE_FUNCTIONS.firstOrNull { it.functionId == toolId } ?: return null
    val current = currentOverrideProviderId.orEmpty()
        .takeIf { wanted -> fn.providers.any { it.providerId == wanted } }
    return ToolFailureAction.TryOtherProvider(
        functionId = fn.functionId,
        alternatives = fn.providers,
        currentOverrideProviderId = current
    )
}

/**
 * Label provider fallback untuk dialog consent (Fase 13, U-06).
 *
 * Masalah U-06: dialog consent CORE-13/14 menampilkan host gateway padahal
 * data bisa pergi langsung (fallback Frankfurter / Free Dictionary) — dan
 * sebaliknya, tool langsung (NUS-07, CORE-15, CORE-16) menampilkan host
 * utama padahal ada fallback langsung kedua. Destinasi yang "efektif" tidak
 * bisa diketahui saat consent (provider dipilih ProviderChain saat
 * eksekusi, setelah consent diberikan), jadi dialog yang jujur harus
 * menyebut SEMUA destinasi yang mungkin menerima data.
 *
 * Mengembalikan displayName provider dari katalog yang sama dengan kartu
 * diagnostik + "coba provider lain" (C-12), dikurangi entri yang sudah
 * ditampilkan sebagai destinasi utama: entri `gateway-*` (gateway adalah
 * destinasi utama CORE-12/13/14) dan entri yang id-nya muncul di
 * [consentDestination] (host utama tool langsung). Fungsi tanpa rantai
 * mengembalikan list kosong.
 */
fun fallbackDestinationLabels(functionId: String, consentDestination: String?): List<String> {
    val fn = OVERRIDE_FUNCTIONS.firstOrNull { it.functionId == functionId } ?: return emptyList()
    val primaryHost = consentDestination?.trim().orEmpty()
    return fn.providers
        .filter { alt ->
            !alt.providerId.startsWith("gateway-") &&
                (primaryHost.isBlank() || !primaryHost.contains(alt.providerId))
        }
        .map { it.displayName }
}

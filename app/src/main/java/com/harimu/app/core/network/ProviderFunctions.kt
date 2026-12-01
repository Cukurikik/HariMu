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

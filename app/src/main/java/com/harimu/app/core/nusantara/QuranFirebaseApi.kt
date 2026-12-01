package com.harimu.app.core.nusantara

import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Data source daftar surah via Firebase Realtime Database (E-07, C-06) —
 * langkah keempat/terakhir rantai daftar NUS-10, hanya darurat bila tiga
 * langkah sebelumnya gagal.
 *
 * Endpoint terverifikasi Fase 2 + live 2026-12-01 (200, 85.519 B, 114 surah):
 * `GET https://al-quran-8d642.firebaseio.com/data.json`
 * → `[{"nomor": "1", "nama": "Al Fatihah", "asma": "الفاتحة",
 * "arti": "Pembukaan", "ayat": 7, "type": "mekah", ...}, ...]`
 *
 * Batasan yang didokumentasikan (bukan ditebak):
 * - HANYA data tingkat surah — tidak ada teks ayat. Adapter ini tidak
 *   dipakai untuk rincian surah (`surah()`); bila rincian gagal di tiga
 *   langkah sebelumnya, error asli yang ditampilkan.
 * - `nomor` berupa string ("2") dan `type` huruf kecil ("mekah" /
 *   "madinah") — dinormalisasi ke konvensi aplikasi ("Makkiyyah" /
 *   "Madaniyyah") agar konsisten dengan jalur lain.
 * - Tidak ada nama Inggris — `translationEn` diisi nama transliterasi
 *   (`nama`, mis. "Al Fatihah"), sama seperti penamaan yang dipakai
 *   sumber Inggris untuk surah.
 * - Data tertua di antara semua provider Qur'an (arsip statis) — dipakai
 *   hanya sebagai penyelamat terakhir daftar surah.
 */
interface QuranFirebaseApi {
    suspend fun surahs(): List<QuranSurah>
}

class HttpQuranFirebaseApi(private val cache: ApiCache? = null, private val baseUrl: String = DEFAULT_BASE_URL) :
    QuranFirebaseApi {

    override suspend fun surahs(): List<QuranSurah> {
        val body = if (cache != null) {
            cache.getOrFetch(
                key = cache.key("NUS-10", "quran-firebase", "surahs"),
                functionId = "NUS-10",
                providerId = PROVIDER_ID,
                ttl = CacheTtlClass.STATIC,
                parse = { it },
                fetchRaw = { HarimuHttp.getText("$baseUrl/data.json", SERVICE, HttpProfile.TEXT_SLOW) }
            ).value
        } else {
            HarimuHttp.getText("$baseUrl/data.json", SERVICE, HttpProfile.TEXT_SLOW)
        }
        return QuranFirebaseJson.parse(body)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://al-quran-8d642.firebaseio.com"
        const val SERVICE = "Quran Firebase"
        const val PROVIDER_ID = "quran-firebaseio"
    }
}

/** Pemetaan JSON firebaseio → daftar [QuranSurah]. */
object QuranFirebaseJson {

    fun parse(body: String): List<QuranSurah> {
        val items = HarimuHttp.decode<List<QuranFirebaseSurahDto>>(body, HttpQuranFirebaseApi.SERVICE)
        if (items.isEmpty()) {
            throw IllegalStateException("Firebase tidak mengembalikan daftar surah")
        }
        return items.mapNotNull { item ->
            val number = item.number?.toIntOrNull() ?: return@mapNotNull null
            QuranSurah(
                number = number,
                name = item.arabicName.orEmpty().trim(),
                translationId = item.meaning.orEmpty().trim(),
                translationEn = item.name.orEmpty().trim(),
                verseCount = item.verseCount ?: 0,
                revelationId = when (item.type?.trim()?.lowercase()) {
                    "madinah" -> "Madaniyyah"
                    "mekah" -> "Makkiyyah"
                    else -> item.type.orEmpty()
                }
            )
        }.sortedBy { it.number }
    }
}

@Serializable
private data class QuranFirebaseSurahDto(
    @SerialName("nomor") val number: String? = null,
    @SerialName("nama") val name: String? = null,
    @SerialName("asma") val arabicName: String? = null,
    @SerialName("arti") val meaning: String? = null,
    @SerialName("ayat") val verseCount: Int? = null,
    @SerialName("type") val type: String? = null
)

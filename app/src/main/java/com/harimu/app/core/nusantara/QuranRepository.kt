package com.harimu.app.core.nusantara

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder

/**
 * Repository Al-Qur'an: daftar surah dan rincian ayat per surah.
 * Rantai fallback (E-05/E-06/E-07, C-06): kanonik quran-api-id → Quran-api
 * fawazahmed0 via jsDelivr (edisi statis, pin `@1`) → Quran Cloud →
 * firebaseio (daftar saja, E-07 tidak punya teks ayat). Penanda sumber
 * dibawa lewat [lastSourceProviderId] agar UI dapat jujur soal asal data
 * (C-06 §3). Override provider (F-11, C-12) dibaca dari [settings].
 */
class QuranRepository(
    private val api: QuranApi = HttpQuranApi(),
    private val fallbackApi: QuranFallbackApi? = null,
    private val cloudApi: QuranCloudApi? = null,
    private val firebaseApi: QuranFirebaseApi? = null,
    private val health: ProviderHealthRecorder? = null,
    private val settings: SettingsRepository? = null
) {

    /** Provider yang terakhir berhasil melayani. */
    @Volatile
    var lastSourceProviderId: String = HttpQuranApi.SERVICE
        private set

    suspend fun surahs(): Result<List<QuranSurah>> = NusantaraHttp.run(SERVICE) {
        val steps = buildList {
            add(FallbackStep<List<QuranSurah>>("quran-api-id", "Quran API ID") { api.surahs() })
            fallbackApi?.let { fallback ->
                add(
                    FallbackStep("quran-api-jsdelivr", "Quran-api (jsDelivr)") { fallback.surahs() }
                )
            }
            cloudApi?.let { cloud ->
                add(FallbackStep("quran-cloud", "Quran Cloud") { cloud.surahs() })
            }
            firebaseApi?.let { firebase ->
                add(FallbackStep("quran-firebaseio", "Quran Firebase") { firebase.surahs() })
            }
        }
        val outcome = ProviderChain.run(
            "NUS-10",
            ProviderChain.applyOverride(steps, settings?.providerOverride(FUNCTION_ID).orEmpty()),
            health
        ).getOrThrow()
        lastSourceProviderId = outcome.providerId
        outcome.value
    }

    suspend fun surah(number: Int): Result<QuranSurahDetail> = NusantaraHttp.run(SERVICE) {
        val steps = buildList {
            add(FallbackStep<QuranSurahDetail>("quran-api-id", "Quran API ID") { api.surah(number) })
            fallbackApi?.let { fallback ->
                add(
                    FallbackStep("quran-api-jsdelivr", "Quran-api (jsDelivr)") { fallback.surah(number) }
                )
            }
            cloudApi?.let { cloud ->
                add(FallbackStep("quran-cloud", "Quran Cloud") { cloud.surah(number) })
            }
        }
        val outcome = ProviderChain.run(
            "NUS-10",
            ProviderChain.applyOverride(steps, settings?.providerOverride(FUNCTION_ID).orEmpty()),
            health
        ).getOrThrow()
        lastSourceProviderId = outcome.providerId
        outcome.value
    }

    /**
     * Daftar edisi terjemahan kurasi (B-03) — hanya dari katalog fallback
     * jsDelivr; tanpa fallbackApi, gagal (bukan daftar karangan).
     */
    suspend fun translationEditions(): Result<List<QuranTranslationEdition>> = runCatching {
        fallbackApi?.translationEditions()
            ?: throw IllegalStateException("Katalog edisi tidak tersedia")
    }

    /**
     * Rincian surah dengan edisi terjemahan pilihan (B-03). Edisi hanya
     * berlaku di jalur fallback jsDelivr — langkah lain tidak mengenal
     * edisi — jadi rantai di sini hanya berisi langkah itu. Bila jalur
     * fallback tidak tersedia, gagal dengan jujur (bukan diam-diam memakai
     * edisi bawaan).
     */
    suspend fun surahWithEdition(number: Int, edition: QuranTranslationEdition): Result<QuranSurahDetail> =
        NusantaraHttp.run(SERVICE) {
            val fallback = fallbackApi
                ?: throw IllegalStateException("Edisi terjemahan tidak tersedia")
            val outcome = ProviderChain.run(
                "NUS-10",
                listOf(
                    FallbackStep<QuranSurahDetail>("quran-api-jsdelivr", "Quran-api (jsDelivr)") {
                        fallback.surahWithEdition(number, edition)
                    }
                ),
                health
            ).getOrThrow()
            lastSourceProviderId = outcome.providerId
            outcome.value
        }

    companion object {
        private const val SERVICE = HttpQuranApi.SERVICE
        const val FUNCTION_ID = "NUS-10"
    }
}

internal fun List<QuranSurah>.filterSurahs(query: String): List<QuranSurah> {
    val q = query.trim()
    if (q.isEmpty()) return this
    val asNumber = q.toIntOrNull()
    if (asNumber != null) return filter { it.number == asNumber }
    return filter {
        it.name.contains(q, ignoreCase = true) ||
            it.translationId.contains(q, ignoreCase = true) ||
            it.translationEn.contains(q, ignoreCase = true)
    }
}

package com.harimu.app.core.area

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder
import java.io.IOException
import kotlinx.coroutines.CancellationException
import kotlinx.serialization.SerializationException

/**
 * Repository pencarian wilayah & kode pos: satu request ke `api/cari/index/`, lalu hasilnya
 * dibersihkan (baris kembar dibuang, jumlah dibatasi) dan setiap kegagalan diubah menjadi
 * [AreaLookupException] dengan pesan yang bisa ditampilkan. Hasil kosong bukan error —
 * artinya memang tidak ada wilayah yang cocok.
 *
 * Rantai fallback (E-11, C-06): kanonik alamat.thecloudalert.com → vanmason,
 * tetapi vanmason hanya dipakai bila kueri berupa kode pos 5 digit.
 * Override provider per fungsi (F-11/G-04) dibaca dari [SettingsRepository].
 */
class AreaLookupRepository(
    private val api: AreaLookupApi = HttpAreaLookupApi(),
    private val fallbackApi: AreaLookupApi? = null,
    private val health: ProviderHealthRecorder? = null,
    private val settings: SettingsRepository? = null
) {

    suspend fun load(keyword: String): Result<List<AreaEntry>> {
        val query = keyword.trim()
        if (query.isEmpty()) {
            return Result.failure(AreaLookupException(AreaErrorKind.EMPTY_QUERY))
        }
        if (query.length < MIN_QUERY_LENGTH) {
            return Result.failure(AreaLookupException(AreaErrorKind.TOO_SHORT))
        }
        return try {
            val steps = buildList {
                add(
                    FallbackStep<List<AreaEntry>>(HttpAreaLookupApi.SERVICE, "Alamat TheCloudAlert") {
                        api.search(query)
                    }
                )
                if (query.matches(Regex("\\d{5}"))) {
                    fallbackApi?.let { fallback ->
                        add(
                            FallbackStep(HttpVanmasonAreaApi.PROVIDER_ID, "Vanmason") {
                                fallback.search(query)
                            }
                        )
                    }
                }
            }
            val override = settings?.providerOverride(FUNCTION_ID).orEmpty()
            val outcome = ProviderChain.run(
                FUNCTION_ID,
                ProviderChain.applyOverride(steps, override),
                health
            ).getOrThrow()
            Result.success(outcome.value.dedupeEntries().take(MAX_RESULTS))
        } catch (cancelled: CancellationException) {
            throw cancelled
        } catch (t: Exception) {
            Result.failure(t as? AreaLookupException ?: AreaLookupException(kindOf(t), cause = t))
        }
    }

    private fun kindOf(t: Throwable): AreaErrorKind = when (t) {
        is IOException -> AreaErrorKind.NETWORK
        is SerializationException -> AreaErrorKind.INVALID_RESPONSE
        else -> AreaErrorKind.INVALID_RESPONSE
    }

    companion object {
        const val FUNCTION_ID = "CORE-16"

        const val MIN_QUERY_LENGTH = 2

        /** Batas baris yang diambil dari API; API bisa mengembalikan ratusan baris untuk kata kunci umum. */
        const val MAX_RESULTS = 200

        /** Jumlah baris per halaman yang ditampilkan (C-03); sisanya dimuat lewat "Muat lebih banyak". */
        const val PAGE_SIZE = 50
    }
}

/** Buang baris yang benar-benar sama (desa/kecamatan/kabkota/provinsi/kodepos identik). */
internal fun List<AreaEntry>.dedupeEntries(): List<AreaEntry> = distinctBy {
    listOf(it.negara, it.provinsi, it.kabkota, it.kecamatan, it.desakel, it.kodepos)
}

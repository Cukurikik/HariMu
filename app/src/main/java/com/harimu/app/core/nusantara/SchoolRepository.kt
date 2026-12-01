package com.harimu.app.core.nusantara

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder

/**
 * Repository sekolah: pencarian per nama dengan paging dari layanan.
 * Rantai fallback (E-10, C-06): kanonik api-sekolah-indonesia → devapi.id
 * (hanya `page == 1`, karena devapi mengabaikan parameter `page`).
 * Override provider per fungsi (F-11/G-04) dibaca dari [SettingsRepository].
 */
class SchoolRepository(
    private val api: SchoolApi = HttpSchoolApi(),
    private val fallbackApi: SchoolApi? = null,
    private val health: ProviderHealthRecorder? = null,
    private val settings: SettingsRepository? = null
) {

    suspend fun search(query: String, page: Int = 1): Result<SchoolPage> = NusantaraHttp.run(SERVICE) {
        val pageNumber = page.coerceAtLeast(1)
        val steps = buildList {
            add(
                FallbackStep<SchoolPage>(HttpSchoolApi.SERVICE, "Sekolah Indonesia") {
                    api.search(query.trim(), pageNumber)
                }
            )
            if (pageNumber == 1) {
                fallbackApi?.let { fallback ->
                    add(
                        FallbackStep(HttpDevapiSchoolApi.PROVIDER_ID, "devapi.id") {
                            fallback.search(query.trim(), pageNumber)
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
        outcome.value
    }

    companion object {
        private const val SERVICE = HttpSchoolApi.SERVICE
        const val FUNCTION_ID = "NUS-07"
    }
}

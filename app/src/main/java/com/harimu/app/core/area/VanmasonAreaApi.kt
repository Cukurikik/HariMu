package com.harimu.app.core.area

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.Serializable

/**
 * Data source fallback kode pos (E-11, C-06): vanmason —
 * `nbc.vanmason.web.id` (tanpa kunci). Dipakai bila kanonik
 * alamat.thecloudalert.com gagal DAN kueri berupa kode pos 5 digit
 * (endpoint ini hanya menerima kode pos, bukan kata kunci).
 *
 * Batas jujur (diverifikasi live 2026-12-01): respons hanya membawa
 * kelurahan + kecamatan per kode pos (tanpa provinsi/kabupaten/kota);
 * host adalah web.id personal tanpa SLA.
 */
class HttpVanmasonAreaApi(private val baseUrl: String = DEFAULT_BASE_URL) : AreaLookupApi {

    private val rootUrl = baseUrl.trimEnd('/')

    override suspend fun search(keyword: String): List<AreaEntry> {
        val code = keyword.trim()
        val url = "$rootUrl/service/kodepos/$code"
        return try {
            VanmasonAreaJson.parse(HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT), code)
        } catch (error: HarimuHttpException) {
            throw error.toAreaLookupException()
        }
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://nbc.vanmason.web.id"
        const val SERVICE = "nbc.vanmason.web.id"
        const val PROVIDER_ID = "vanmason"
    }
}

/** Pemetaan JSON vanmason; dipisah agar bisa diuji tanpa jaringan. */
object VanmasonAreaJson {

    fun parse(body: String, kodepos: String): List<AreaEntry> {
        val response = try {
            HarimuHttp.decode<VanmasonResponse>(body, HttpVanmasonAreaApi.SERVICE)
        } catch (error: HarimuHttpException) {
            throw error.toAreaLookupException()
        }
        return response.kodepos.mapNotNull { dto ->
            val desakel = dto.kelurahan.trim()
            val kecamatan = dto.kecamatan.trim()
            if (desakel.isBlank() && kecamatan.isBlank()) {
                null
            } else {
                AreaEntry(
                    negara = "Indonesia",
                    provinsi = "",
                    kabkota = "",
                    kecamatan = kecamatan,
                    desakel = desakel,
                    kodepos = kodepos.trim()
                )
            }
        }
    }
}

@Serializable
private data class VanmasonResponse(val kodepos: List<VanmasonDto> = emptyList())

@Serializable
private data class VanmasonDto(val kelurahan: String = "", val kecamatan: String = "")

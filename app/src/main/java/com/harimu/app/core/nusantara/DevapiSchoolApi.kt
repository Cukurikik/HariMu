package com.harimu.app.core.nusantara

import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable
import kotlinx.serialization.json.JsonPrimitive
import kotlinx.serialization.json.intOrNull

/**
 * Data source fallback daftar sekolah (E-10, C-06): devapi.id —
 * `sekolah.devapi.id` (tanpa kunci). Dipakai bila kanonik
 * api-sekolah-indonesia gagal.
 *
 * Batas jujur (diverifikasi live 2026-12-01):
 * - Parameter `page` diabaikan server: selalu halaman 1, 10 entri. Karena itu
 *   rantai hanya memakai devapi untuk `page == 1`.
 * - Respons tidak membawa total: `hasMore` selalu false (satu halaman).
 * - Status memakai kata penuh ("SWASTA"/"NEGERI") — dinormalisasi ke "S"/"N"
 *   agar [School.statusKind] tetap berlaku.
 * - Koordinat ada di `lokasi.lintang`/`lokasi.bujur`.
 */
class HttpDevapiSchoolApi(private val baseUrl: String = DEFAULT_BASE_URL) : SchoolApi {

    override suspend fun search(query: String, page: Int): SchoolPage {
        val url = NusantaraHttp.url(baseUrl, "sekolah").newBuilder()
            .addQueryParameter("nama", query.trim())
            .build()
        return DevapiSchoolJson.parse(NusantaraHttp.getText(url.toString(), SERVICE))
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://sekolah.devapi.id"
        const val SERVICE = "devapi-id"
        const val PROVIDER_ID = "devapi-id"
    }
}

/** Pemetaan JSON devapi.id; dipisah agar bisa diuji tanpa jaringan. */
object DevapiSchoolJson {

    fun parse(body: String): SchoolPage {
        val dto = decodeNusantara<DevapiSchoolPageDto>(body, HttpDevapiSchoolApi.SERVICE)
        if (dto.success != true) {
            throw NusantaraException(NusantaraErrorKind.INVALID_RESPONSE, HttpDevapiSchoolApi.SERVICE)
        }
        val schools = dto.data.orEmpty().mapNotNull { item ->
            val name = item.name.orEmpty().trim()
            if (name.isBlank()) return@mapNotNull null
            val address = item.alamat
            School(
                npsn = item.npsn.orEmpty().trim(),
                name = name,
                form = item.form.orEmpty().trim(),
                status = if (item.status.equals("SWASTA", ignoreCase = true)) "S" else "N",
                address = address?.street.orEmpty().trim(),
                province = address?.province.orEmpty().trim(),
                regency = address?.regency.orEmpty().trim(),
                district = address?.district.orEmpty().trim(),
                latitude = item.lokasi?.lintang?.toString().orEmpty(),
                longitude = item.lokasi?.bujur?.toString().orEmpty()
            )
        }
        val perPage = (dto.limit?.intOrNull ?: schools.size).coerceAtLeast(1)
        return SchoolPage(schools = schools, page = 1, perPage = perPage, total = schools.size)
    }
}

@Serializable
private data class DevapiSchoolPageDto(
    val success: Boolean? = null,
    val data: List<DevapiSchoolDto>? = null,
    val limit: JsonPrimitive? = null,
    val page: JsonPrimitive? = null
)

@Serializable
private data class DevapiSchoolDto(
    val npsn: String? = null,
    @SerialName("nama") val name: String? = null,
    @SerialName("bentukPendidikan") val form: String? = null,
    @SerialName("statusSatuanPendidikan") val status: String? = null,
    val alamat: DevapiAddressDto? = null,
    val lokasi: DevapiLocationDto? = null
)

@Serializable
private data class DevapiAddressDto(
    @SerialName("jalan") val street: String? = null,
    @SerialName("nama_provinsi") val province: String? = null,
    @SerialName("nama_kabupaten") val regency: String? = null,
    @SerialName("nama_kecamatan") val district: String? = null
)

@Serializable
private data class DevapiLocationDto(val lintang: Double? = null, val bujur: Double? = null)

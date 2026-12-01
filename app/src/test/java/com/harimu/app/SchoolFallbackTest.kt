package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.data.ProviderHealthDao
import com.harimu.app.core.data.ProviderHealthEntity
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderHealthRecorder
import com.harimu.app.core.nusantara.DevapiSchoolJson
import com.harimu.app.core.nusantara.HttpDevapiSchoolApi
import com.harimu.app.core.nusantara.School
import com.harimu.app.core.nusantara.SchoolApi
import com.harimu.app.core.nusantara.SchoolPage
import com.harimu.app.core.nusantara.SchoolRepository
import com.harimu.app.core.nusantara.SchoolStatus
import com.harimu.app.core.nusantara.statusKind
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test fallback sekolah E-10 (devapi.id): parser fixture dari respons live
 * 2026-12-01 + rantai kanonik → devapi (hanya page 1) + override provider.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class SchoolFallbackTest {

    private class FakeHealthDao : ProviderHealthDao {
        val map = LinkedHashMap<String, ProviderHealthEntity>()
        override suspend fun getById(providerId: String): ProviderHealthEntity? = map[providerId]
        override suspend fun getAll(): List<ProviderHealthEntity> = map.values.toList()
        override suspend fun upsert(entity: ProviderHealthEntity) {
            map[entity.providerId] = entity
        }
    }

    private class FixedSchoolApi(private val page: SchoolPage) : SchoolApi {
        var calls = 0
        override suspend fun search(query: String, page: Int): SchoolPage {
            calls++
            return this.page
        }
    }

    private class FailingSchoolApi : SchoolApi {
        var calls = 0
        override suspend fun search(query: String, page: Int): SchoolPage {
            calls++
            throw HarimuHttpException(ApiErrorKind.PROVIDER_DOWN, "api-sekolah-indonesia")
        }
    }

    private fun sampleSchool(npsn: String = "P9954313", name: String = "PKBM INSAN MADANI") = School(
        npsn = npsn,
        name = name,
        form = "PKBM",
        status = "S",
        address = "DUSUN SUNGAI BAUNG",
        province = "KALIMANTAN BARAT",
        regency = "KAB. BENGKAYANG",
        district = "SUNGAI RAYA KEPULAUAN",
        latitude = "0.7142",
        longitude = "108.903"
    )

    private val devapiFixture = """
        {"success": true, "message": "Get Data Success", "developer": "sayaturu",
         "data": [
           {"npsn": "P9954313", "nama": "PKBM INSAN MADANI", "bentukPendidikan": "PKBM",
            "jalurPendidikan": "NON FORMAL", "statusSatuanPendidikan": "SWASTA",
            "alamat": {"jalan": "DUSUN SUNGAI BAUNG RT 03/ RW 03", "nama_desa": "SUNGAI RAYA",
             "nama_kecamatan": "SUNGAI RAYA KEPULAUAN", "nama_kabupaten": "KAB. BENGKAYANG",
             "nama_provinsi": "KALIMANTAN BARAT"},
            "lokasi": {"koordinat": [0.7142, 108.903], "lintang": 0.7142, "bujur": 108.903}},
           {"npsn": "12345678", "nama": "SD NEGERI MADANI", "bentukPendidikan": "SD",
            "statusSatuanPendidikan": "NEGERI",
            "alamat": {"jalan": "JL. MERDEKA 1", "nama_kecamatan": "BANDUNG",
             "nama_kabupaten": "KOTA BANDUNG", "nama_provinsi": "JAWA BARAT"},
            "lokasi": {"lintang": -6.9, "bujur": 107.6}}
         ], "limit": 10, "page": 1}
    """.trimIndent()

    @Test
    fun devapiParserMapsLiveResponse() {
        val page = DevapiSchoolJson.parse(devapiFixture)
        assertEquals(2, page.schools.size)
        assertEquals(1, page.page)
        assertEquals(10, page.perPage)
        assertEquals(2, page.total)
        assertFalse(page.hasMore)

        val first = page.schools[0]
        assertEquals("P9954313", first.npsn)
        assertEquals("PKBM INSAN MADANI", first.name)
        assertEquals("PKBM", first.form)
        assertEquals("S", first.status)
        assertEquals(SchoolStatus.PRIVATE, first.statusKind())
        assertEquals("DUSUN SUNGAI BAUNG RT 03/ RW 03", first.address)
        assertEquals("KALIMANTAN BARAT", first.province)
        assertEquals("KAB. BENGKAYANG", first.regency)
        assertEquals("SUNGAI RAYA KEPULAUAN", first.district)
        assertEquals("0.7142", first.latitude)
        assertEquals("108.903", first.longitude)

        val second = page.schools[1]
        assertEquals("N", second.status)
        assertEquals(SchoolStatus.PUBLIC, second.statusKind())
    }

    @Test
    fun canonicalFailureFallsBackToDevapi() = runBlocking {
        val dao = FakeHealthDao()
        val health = ProviderHealthRecorder(dao)
        val canonical = FailingSchoolApi()
        val fallback = FixedSchoolApi(SchoolPage(listOf(sampleSchool()), 1, 10, 1))
        val repo = SchoolRepository(
            api = canonical,
            fallbackApi = fallback,
            health = health
        )
        val result = repo.search("madani", 1)
        assertTrue(result.isSuccess)
        assertEquals("PKBM INSAN MADANI", result.getOrThrow().schools.first().name)
        assertEquals(1, canonical.calls)
        assertEquals(1, fallback.calls)
        assertEquals(1, dao.getById("api-sekolah-indonesia")?.totalFailure)
        assertEquals(1, dao.getById(HttpDevapiSchoolApi.PROVIDER_ID)?.totalSuccess)
    }

    @Test
    fun canonicalSuccessDoesNotCallFallback() = runBlocking {
        val canonical = FixedSchoolApi(SchoolPage(listOf(sampleSchool()), 1, 10, 1))
        val fallback = FixedSchoolApi(SchoolPage(emptyList(), 1, 10, 0))
        val repo = SchoolRepository(api = canonical, fallbackApi = fallback)
        val result = repo.search("madani", 1)
        assertTrue(result.isSuccess)
        assertEquals(1, canonical.calls)
        assertEquals(0, fallback.calls)
    }

    @Test
    fun fallbackNotUsedBeyondPageOne() = runBlocking {
        val canonical = FailingSchoolApi()
        val fallback = FixedSchoolApi(SchoolPage(listOf(sampleSchool()), 1, 10, 1))
        val repo = SchoolRepository(api = canonical, fallbackApi = fallback)
        val result = repo.search("madani", 2)
        assertTrue(result.isFailure)
        assertEquals(1, canonical.calls)
        assertEquals(0, fallback.calls)
    }

    @Test
    fun overrideForcesDevapiWithoutTryingCanonical() = runBlocking {
        val settings = SettingsRepository(ApplicationProvider.getApplicationContext())
        settings.setProviderOverride(SchoolRepository.FUNCTION_ID, HttpDevapiSchoolApi.PROVIDER_ID)
        val canonical = FailingSchoolApi()
        val fallback = FixedSchoolApi(SchoolPage(listOf(sampleSchool()), 1, 10, 1))
        val repo = SchoolRepository(api = canonical, fallbackApi = fallback, settings = settings)
        val result = repo.search("madani", 1)
        assertTrue(result.isSuccess)
        assertEquals(0, canonical.calls)
        assertEquals(1, fallback.calls)
        settings.clearProviderOverride(SchoolRepository.FUNCTION_ID)
    }
}

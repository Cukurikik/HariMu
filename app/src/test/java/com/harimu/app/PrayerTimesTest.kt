package com.harimu.app

import com.harimu.app.core.prayer.C04Day
import com.harimu.app.core.prayer.HttpPrayerTimesApi
import com.harimu.app.core.prayer.PrayerC04Api
import com.harimu.app.core.prayer.PrayerC04Json
import com.harimu.app.core.prayer.PrayerCity
import com.harimu.app.core.prayer.PrayerErrorKind
import com.harimu.app.core.prayer.PrayerSchedule
import com.harimu.app.core.prayer.PrayerTimesApi
import com.harimu.app.core.prayer.PrayerTimesException
import com.harimu.app.core.prayer.PrayerTimesJson
import com.harimu.app.core.prayer.PrayerTimesRepository
import com.harimu.app.core.prayer.pickC04Day
import com.harimu.app.core.prayer.pickCity
import com.harimu.app.core.prayer.toC04Slug
import com.harimu.app.core.prayer.userMessage
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import java.io.IOException
import java.time.LocalDate
import kotlinx.coroutines.runBlocking
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

class PrayerTimesTest {

    // Respons asli api.myquran.com (diambil 2026-11-25), disimpan sebagai fixture.
    private val citiesFixture = """
        {"status":true,"request":{"path":"/sholat/kota/cari/yogyakarta"},"keyword":"yogyakarta",
         "data":[{"id":"1505","lokasi":"KOTA YOGYAKARTA"}]}
    """.trimIndent()

    private val scheduleFixture = """
        {"status":true,"request":{"path":"/sholat/jadwal/1206/2026-11-25","year":"2026","month":"11","date":"25"},
         "data":{"id":1206,"lokasi":"KAB. CIANJUR","daerah":"JAWA BARAT","jadwal":{
           "tanggal":"Rabu, 25/11/2026","imsak":"03:53","subuh":"04:03","terbit":"05:21","dhuha":"05:50",
           "dzuhur":"11:42","ashar":"15:05","maghrib":"17:56","isya":"19:10","date":"2026-11-25"}}}
    """.trimIndent()

    @Test
    fun parsesCitySearchResponse() {
        val cities = PrayerTimesJson.parseCities(citiesFixture)
        assertEquals(1, cities.size)
        assertEquals(PrayerCity(id = "1505", name = "KOTA YOGYAKARTA"), cities.first())
    }

    @Test
    fun parsesScheduleResponseIntoEveryField() {
        val schedule = PrayerTimesJson.parseSchedule(scheduleFixture)
        assertEquals("1206", schedule.cityId)
        assertEquals("KAB. CIANJUR", schedule.city)
        assertEquals("JAWA BARAT", schedule.region)
        assertEquals("Rabu, 25/11/2026", schedule.dateLabel)
        assertEquals("2026-11-25", schedule.isoDate)
        assertEquals("03:53", schedule.imsak)
        assertEquals("04:03", schedule.subuh)
        assertEquals("17:56", schedule.maghrib)
        assertEquals("19:10", schedule.isya)
    }

    @Test
    fun rejectsUnsuccessfulOrUnreadablePayloads() {
        val statusFalse = """{"status":false,"data":null}"""
        val broken = "<html>not json</html>"
        assertEquals(
            PrayerErrorKind.INVALID_RESPONSE,
            runCatching { PrayerTimesJson.parseSchedule(statusFalse) }.exceptionOrNull()
                .let { (it as PrayerTimesException).kind }
        )
        assertEquals(
            PrayerErrorKind.INVALID_RESPONSE,
            runCatching { PrayerTimesJson.parseCities(broken) }.exceptionOrNull()
                .let { (it as PrayerTimesException).kind }
        )
    }

    @Test
    fun repositoryLoadsScheduleForMatchingCity() = runBlocking {
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1505", "KOTA YOGYAKARTA")),
            schedule = fakeSchedule("1505", "KOTA YOGYAKARTA")
        )
        val result = PrayerTimesRepository(api).load("  yogyakarta ", LocalDate.of(2026, 11, 25))
        assertTrue(result.isSuccess)
        val schedule = result.getOrThrow()
        assertEquals("KOTA YOGYAKARTA", schedule.city)
        assertEquals(LocalDate.of(2026, 11, 25), api.requestedDate)
    }

    @Test
    fun repositoryRejectsBlankQueryBeforeCallingNetwork() = runBlocking {
        val api = FakePrayerTimesApi(cities = listOf(PrayerCity("1", "JAKARTA")))
        val result = PrayerTimesRepository(api).load("   ", LocalDate.of(2026, 11, 25))
        assertEquals(PrayerErrorKind.EMPTY_QUERY, (result.exceptionOrNull() as PrayerTimesException).kind)
        assertEquals(0, api.cityCalls)
    }

    @Test
    fun repositoryReportsUnknownCityAndNetworkFailure() = runBlocking {
        val empty = FakePrayerTimesApi(cities = emptyList())
        val notFound = PrayerTimesRepository(empty).load("nowhere", LocalDate.of(2026, 11, 25))
        assertEquals(PrayerErrorKind.CITY_NOT_FOUND, (notFound.exceptionOrNull() as PrayerTimesException).kind)

        val offline = FakePrayerTimesApi(cities = listOf(PrayerCity("1", "JAKARTA")), failure = IOException("offline"))
        val network = PrayerTimesRepository(offline).load("jakarta", LocalDate.of(2026, 11, 25))
        val error = network.exceptionOrNull() as PrayerTimesException
        assertEquals(PrayerErrorKind.NETWORK, error.kind)
        assertTrue(error.userMessage(isEnglish = false).contains("koneksi"))
        assertTrue(error.userMessage(isEnglish = true).contains("internet"))
    }

    @Test
    fun pickCityPrefersNameMatchThenFirstResult() {
        val cities = listOf(PrayerCity("1", "KAB. BANDUNG"), PrayerCity("2", "KOTA BANDUNG"))
        assertEquals("2", pickCity(cities, "kota bandung")?.id)
        assertEquals("1", pickCity(cities, "bandung")?.id)
        assertEquals(null, pickCity(emptyList(), "bandung"))
    }

    @Test
    fun core15IsRegisteredAsADedicatedNetworkTool() {
        val registered = ToolRegistry.findById("CORE-15")
        assertNotNull("CORE-15 must be registered", registered)
        val tool = requireNotNull(registered)
        assertFalse(tool.isStub)
        assertEquals(ToolGroup.CORE, tool.group)
        assertTrue("Prayer times needs internet", tool.requiresNetwork)
        assertEquals(DedicatedScreenRoute.PRAYER_TIMES, tool.dedicatedRoute)
        listOf(false, true).forEach { english ->
            assertTrue(tool.title(english).isNotBlank())
            assertTrue(tool.description(english).isNotBlank())
        }
    }

    @Test
    fun httpApiUsesTheDocumentedPublicBaseUrl() {
        assertEquals("https://api.myquran.com", HttpPrayerTimesApi.DEFAULT_BASE_URL)
    }

    // Berkas bulanan C04 asli adzan/semarang/2026/11.json (diambil 2026-12-01, 3 hari pertama).
    private val c04Fixture = """
        [{"tanggal": "2026-11-01", "imsyak": "03:43", "shubuh": "03:53", "terbit": "05:09",
          "dhuha": "05:33", "dzuhur": "11:24", "ashr": "14:39", "magrib": "17:34", "isya": "18:46"},
         {"tanggal": "2026-11-02", "imsyak": "03:43", "shubuh": "03:53", "terbit": "05:09",
          "dhuha": "05:33", "dzuhur": "11:24", "ashr": "14:39", "magrib": "17:34", "isya": "18:46"},
         {"tanggal": "2026-11-03", "imsyak": "03:42", "shubuh": "03:52", "terbit": "05:09",
          "dhuha": "05:33", "dzuhur": "11:24", "ashr": "14:40", "magrib": "17:35", "isya": "18:47"}]
    """.trimIndent()

    private fun c04Day(date: String) = C04Day(
        date = LocalDate.parse(date),
        imsak = "03:43",
        subuh = "03:53",
        terbit = "05:09",
        dhuha = "05:33",
        dzuhur = "11:24",
        ashar = "14:39",
        maghrib = "17:34",
        isya = "18:46"
    )

    @Test
    fun c04ParserMapsLiveMonthlyFile() {
        val days = PrayerC04Json.parseMonthly(c04Fixture)
        assertEquals(3, days.size)
        val first = days.first()
        assertEquals(LocalDate.of(2026, 11, 1), first.date)
        assertEquals("03:43", first.imsak)
        assertEquals("03:53", first.subuh)
        assertEquals("05:09", first.terbit)
        assertEquals("11:24", first.dzuhur)
        assertEquals("14:39", first.ashar)
        assertEquals("17:34", first.maghrib)
        assertEquals("18:46", first.isya)
        assertEquals(LocalDate.of(2026, 11, 3), days.last().date)
        assertEquals("03:42", days.last().imsak)
    }

    @Test
    fun c04SlugDerivationStripsPrefixOnlyAsWholeWord() {
        assertEquals("jakarta", toC04Slug("KOTA JAKARTA"))
        assertEquals("bengkayang", toC04Slug("KAB. BENGKAYANG"))
        assertEquals("bandung", toC04Slug("Kota Bandung"))
        assertEquals("yogyakarta", toC04Slug("Yogyakarta"))
        assertEquals("kabanjahe", toC04Slug("Kabanjahe"))
        assertEquals("semarang", toC04Slug("SEMARANG"))
    }

    @Test
    fun pickC04DayPrefersSameDayThenLastDayOfFileMonth() {
        val november = (1..30).map { day -> c04Day("2026-11-%02d".format(day)) }
        assertEquals(LocalDate.of(2026, 11, 15), pickC04Day(november, LocalDate.of(2026, 11, 15))?.date)
        assertEquals(LocalDate.of(2026, 11, 1), pickC04Day(november, LocalDate.of(2026, 12, 1))?.date)
        assertEquals(LocalDate.of(2026, 11, 30), pickC04Day(november, LocalDate.of(2026, 12, 31))?.date)
        assertEquals(null, pickC04Day(emptyList(), LocalDate.of(2026, 12, 1)))
    }

    @Test
    fun myquranFailureFallsBackToC04CurrentMonth() = runBlocking {
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1301", "SEMARANG")),
            scheduleFailure = IOException("myquran down")
        )
        val november = (1..30).map { day -> c04Day("2026-11-%02d".format(day)) }
        val c04 = FakeC04Api(months = mapOf(Triple("semarang", 2026, 11) to november))
        val repo = PrayerTimesRepository(api, fallbackApi = c04)
        val result = repo.loadDetailed("semarang", LocalDate.of(2026, 11, 15))
        assertTrue(result.isSuccess)
        val cached = result.getOrThrow()
        assertEquals("2026-11-15", cached.value.isoDate)
        assertEquals("c04-statically", cached.sourceProviderId)
        assertEquals(listOf(Triple("semarang", 2026, 11)), c04.requested)
    }

    @Test
    fun previousMonthFileUsedWhenCurrentMonthMissing() = runBlocking {
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1301", "SEMARANG")),
            scheduleFailure = IOException("myquran down")
        )
        val november = (1..30).map { day -> c04Day("2026-11-%02d".format(day)) }
        val c04 = FakeC04Api(months = mapOf(Triple("semarang", 2026, 11) to november))
        val repo = PrayerTimesRepository(api, fallbackApi = c04)
        val result = repo.loadDetailed("semarang", LocalDate.of(2026, 12, 1))
        assertTrue(result.isSuccess)
        val cached = result.getOrThrow()
        // Data bulan lalu: tanggal data (1 Nov) berbeda bulan dari yang diminta (1 Des).
        assertEquals("2026-11-01", cached.value.isoDate)
        assertEquals("c04-statically", cached.sourceProviderId)
        assertEquals(
            listOf(Triple("semarang", 2026, 12), Triple("semarang", 2026, 11)),
            c04.requested
        )
    }

    @Test
    fun myquranFailureAndC04MissingSurfacesOriginalError() = runBlocking {
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1301", "SEMARANG")),
            scheduleFailure = IOException("myquran down")
        )
        val c04 = FakeC04Api()
        val repo = PrayerTimesRepository(api, fallbackApi = c04)
        val result = repo.loadDetailed("semarang", LocalDate.of(2026, 12, 1))
        assertTrue(result.isFailure)
        assertEquals(PrayerErrorKind.NETWORK, (result.exceptionOrNull() as PrayerTimesException).kind)
    }

    @Test
    fun myquranSuccessDoesNotCallC04() = runBlocking {
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1505", "KOTA YOGYAKARTA")),
            schedule = fakeSchedule("1505", "KOTA YOGYAKARTA")
        )
        val c04 = FakeC04Api()
        val repo = PrayerTimesRepository(api, fallbackApi = c04)
        val result = repo.loadDetailed("yogyakarta", LocalDate.of(2026, 11, 25))
        assertTrue(result.isSuccess)
        assertEquals("myquran", result.getOrThrow().sourceProviderId)
        assertEquals(0, c04.calls)
    }

    @Test
    fun loadPropagatesErrorsInsteadOfWrappingThem() {
        // A5-B20: Error (bukan Exception) tidak boleh dibungkus jadi
        // PrayerTimesException — ia harus merambat apa adanya.
        val api = FakePrayerTimesApi(
            cities = listOf(PrayerCity("1505", "KOTA YOGYAKARTA")),
            failure = OutOfMemoryError("boom")
        )
        val repo = PrayerTimesRepository(api)
        assertThrows(OutOfMemoryError::class.java) {
            runBlocking { repo.load("yogyakarta", LocalDate.of(2026, 11, 25)) }
        }
    }

    private fun fakeSchedule(id: String, name: String) = PrayerSchedule(
        cityId = id,
        city = name,
        region = "DI YOGYAKARTA",
        dateLabel = "Rabu, 25/11/2026",
        isoDate = "2026-11-25",
        imsak = "04:00",
        subuh = "04:10",
        terbit = "05:25",
        dhuha = "05:55",
        dzuhur = "11:35",
        ashar = "15:00",
        maghrib = "17:50",
        isya = "19:05"
    )

    private class FakePrayerTimesApi(
        private val cities: List<PrayerCity>,
        private val schedule: PrayerSchedule? = null,
        private val failure: Throwable? = null,
        private val scheduleFailure: Throwable? = null
    ) : PrayerTimesApi {
        var cityCalls = 0
        var requestedDate: LocalDate? = null

        override suspend fun findCities(keyword: String): List<PrayerCity> {
            cityCalls++
            failure?.let { throw it }
            return cities
        }

        override suspend fun schedule(cityId: String, date: LocalDate): PrayerSchedule {
            requestedDate = date
            scheduleFailure?.let { throw it }
            failure?.let { throw it }
            return schedule ?: throw IOException("no schedule")
        }
    }

    private class FakeC04Api(private val months: Map<Triple<String, Int, Int>, List<C04Day>> = emptyMap()) :
        PrayerC04Api {
        var calls = 0
        val requested = mutableListOf<Triple<String, Int, Int>>()

        override suspend fun monthlySchedule(slug: String, year: Int, month: Int): List<C04Day> {
            calls++
            val key = Triple(slug, year, month)
            requested.add(key)
            return months[key] ?: throw PrayerTimesException(PrayerErrorKind.HTTP, httpCode = 404)
        }

        override fun monthlyUrl(slug: String, year: Int, month: Int): String =
            "https://example.invalid/adzan/$slug/$year/${"%02d".format(month)}.json"
    }
}

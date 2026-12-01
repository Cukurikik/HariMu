package com.harimu.app.core.prayer

import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.network.ApiCache
import com.harimu.app.core.network.CacheOutcome
import com.harimu.app.core.network.CacheTtlClass
import com.harimu.app.core.network.CachedResult
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.ProviderHealthRecorder
import java.io.IOException
import java.time.LocalDate
import java.time.YearMonth
import kotlinx.serialization.SerializationException

/**
 * Repository jadwal sholat: cari kota lalu ambil jadwalnya, dan ubah setiap kegagalan
 * (input kosong, kota tidak dikenal, HTTP error, JSON rusak, jaringan putus) menjadi
 * [PrayerTimesException] dengan pesan yang bisa ditampilkan. Tidak ada jadwal karangan.
 *
 * Cache (F-6): jadwal di-cache per kota+tanggal dengan TTL DAILY. [loadDetailed]
 * mengembalikan [CachedResult] agar UI bisa menampilkan penanda "data per {waktu}"
 * / "luring" (C-05 §3). Tanpa cache (atau API palsu di test) jalurnya sama
 * dengan [load].
 *
 * Fallback C04 (E-13/R-14, C-06): bila jadwal MyQuran gagal, dipakai arsip
 * bulanan lakuapik/jadwalsholatorg — bulan berjalan dulu, lalu bulan lalu
 * dengan penanda eksplisit (P-07). Bila arsip juga tidak ada (slug kota tidak
 * dikenal), error MyQuran asli yang ditampilkan, bukan 404 arsip.
 */
class PrayerTimesRepository(
    private val api: PrayerTimesApi = HttpPrayerTimesApi(),
    private val cache: ApiCache? = null,
    private val fallbackApi: PrayerC04Api? = null,
    private val health: ProviderHealthRecorder? = null,
    private val settings: SettingsRepository? = null
) {

    suspend fun load(cityQuery: String, date: LocalDate): Result<PrayerSchedule> {
        val keyword = cityQuery.trim()
        if (keyword.isEmpty()) {
            return Result.failure(PrayerTimesException(PrayerErrorKind.EMPTY_QUERY))
        }
        return try {
            val city = pickCity(api.findCities(keyword), keyword)
                ?: throw PrayerTimesException(PrayerErrorKind.CITY_NOT_FOUND)
            Result.success(api.schedule(city.id, date))
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (t: Exception) {
            Result.failure(t as? PrayerTimesException ?: PrayerTimesException(kindOf(t), cause = t))
        }
    }

    /**
     * Seperti [load] tetapi dengan cache DAILY dan metadata kesegaran.
     * Pencarian kota JUGA di-cache per kata kunci (DAILY) — tanpa itu,
     * luring dingin tidak pernah mencapai cache jadwal karena `findCities`
     * gagal lebih dulu (R-13). Jadwal di-cache per kota+tanggal.
     */
    suspend fun loadDetailed(cityQuery: String, date: LocalDate): Result<CachedResult<PrayerSchedule>> {
        val keyword = cityQuery.trim()
        if (keyword.isEmpty()) {
            return Result.failure(PrayerTimesException(PrayerErrorKind.EMPTY_QUERY))
        }
        return try {
            val httpApi = api as? HttpPrayerTimesApi
            val cities = if (cache == null || httpApi == null) {
                api.findCities(keyword)
            } else {
                val citiesKey = cache.key("CORE-15", "cities", keyword.lowercase())
                cache.getOrFetch(
                    key = citiesKey,
                    functionId = "CORE-15",
                    providerId = "myquran",
                    ttl = CacheTtlClass.DAILY,
                    parse = { PrayerTimesJson.parseCities(it) },
                    fetchRaw = {
                        HarimuHttp.getText(
                            httpApi.scheduleUrl("v2", "sholat", "kota", "cari", keyword),
                            HttpPrayerTimesApi.SERVICE,
                            HttpProfile.TEXT
                        )
                    }
                ).value
            }
            val city = pickCity(cities, keyword)
                ?: throw PrayerTimesException(PrayerErrorKind.CITY_NOT_FOUND)
            Result.success(loadSchedule(city, date, httpApi))
        } catch (cancelled: kotlinx.coroutines.CancellationException) {
            throw cancelled
        } catch (t: Exception) {
            Result.failure(mapError(t))
        }
    }

    /**
     * Jadwal MyQuran dulu; bila gagal, fallback C04 (E-13). Urutan ini manual
     * (bukan [ProviderChain]) karena kedua jalur memakai cache dan parser yang
     * berbeda, plus logika bulan-lalu. Override provider (F-11/G-04):
     * "c04-statically" → langsung C04; "myquran" → tanpa fallback.
     */
    private suspend fun loadSchedule(
        city: PrayerCity,
        date: LocalDate,
        httpApi: HttpPrayerTimesApi?
    ): CachedResult<PrayerSchedule> {
        val override = settings?.providerOverride(FUNCTION_ID).orEmpty()
        if (override != HttpPrayerC04Api.PROVIDER_ID) {
            val myQuranError = try {
                return loadScheduleMyQuran(city, date, httpApi)
            } catch (cancelled: kotlinx.coroutines.CancellationException) {
                throw cancelled
            } catch (t: Exception) {
                health?.recordFailure("myquran", FUNCTION_ID, ProviderChain.kindOf(t))
                t
            }
            if (override == "myquran") throw myQuranError
            val c04 = loadScheduleC04(city, date)
            if (c04 != null) return c04
            throw myQuranError
        }
        return loadScheduleC04(city, date)
            ?: throw PrayerTimesException(PrayerErrorKind.CITY_NOT_FOUND)
    }

    private suspend fun loadScheduleMyQuran(
        city: PrayerCity,
        date: LocalDate,
        httpApi: HttpPrayerTimesApi?
    ): CachedResult<PrayerSchedule> {
        if (cache == null || httpApi == null) {
            return CachedResult(api.schedule(city.id, date), System.currentTimeMillis(), false, false, "myquran")
        }
        val key = cache.key("CORE-15", "schedule", city.id, date.toString())
        val outcome = cache.getOrFetch(
            key = key,
            functionId = "CORE-15",
            providerId = "myquran",
            ttl = CacheTtlClass.DAILY,
            parse = { PrayerTimesJson.parseSchedule(it) },
            fetchRaw = {
                HarimuHttp.getText(
                    httpApi.scheduleUrl(
                        "v2",
                        "sholat",
                        "jadwal",
                        city.id,
                        date.format(java.time.format.DateTimeFormatter.ISO_LOCAL_DATE)
                    ),
                    HttpPrayerTimesApi.SERVICE,
                    HttpProfile.TEXT
                )
            }
        )
        return CachedResult(
            value = outcome.value,
            fetchedAtMillis = outcome.fetchedAtMillis,
            fromCache = outcome is CacheOutcome.Fresh && outcome.fromCache || outcome is CacheOutcome.Stale,
            isStale = outcome is CacheOutcome.Stale,
            sourceProviderId = outcome.sourceProviderId
        )
    }

    /**
     * Jadwal dari arsip C04: bulan berjalan dulu, lalu bulan lalu (P-07).
     * Mengembalikan null bila arsip tidak ada / tidak bisa dibaca — pemanggil
     * menampilkan error MyQuran asli. `isoDate` jadwal adalah tanggal data
     * sebenarnya, sehingga UI dapat menurunkan penanda "data bulan lalu".
     */
    private suspend fun loadScheduleC04(city: PrayerCity, date: LocalDate): CachedResult<PrayerSchedule>? {
        val api = fallbackApi ?: return null
        val slug = toC04Slug(city.name)
        if (slug.isBlank()) return null
        val currentMonth = YearMonth.from(date)
        val days = fetchC04Month(api, slug, currentMonth)
            ?: fetchC04Month(api, slug, currentMonth.minusMonths(1))
            ?: return null
        val day = pickC04Day(days, date) ?: return null
        health?.recordSuccess(HttpPrayerC04Api.PROVIDER_ID, FUNCTION_ID)
        val schedule = PrayerSchedule(
            cityId = city.id,
            city = city.name,
            region = "",
            dateLabel = day.date.toString(),
            isoDate = day.date.toString(),
            imsak = day.imsak,
            subuh = day.subuh,
            terbit = day.terbit,
            dhuha = day.dhuha,
            dzuhur = day.dzuhur,
            ashar = day.ashar,
            maghrib = day.maghrib,
            isya = day.isya
        )
        return CachedResult(
            value = schedule,
            fetchedAtMillis = System.currentTimeMillis(),
            fromCache = false,
            isStale = false,
            sourceProviderId = HttpPrayerC04Api.PROVIDER_ID
        )
    }

    /** Satu berkas bulanan C04 (cache STATIC — berkas bulanan tidak berubah). */
    private suspend fun fetchC04Month(api: PrayerC04Api, slug: String, month: YearMonth): List<C04Day>? = try {
        if (cache == null) {
            api.monthlySchedule(slug, month.year, month.monthValue)
        } else {
            val key = cache.key(
                "CORE-15",
                "schedule-c04",
                slug,
                month.year.toString(),
                "%02d".format(month.monthValue)
            )
            cache.getOrFetch(
                key = key,
                functionId = "CORE-15",
                providerId = HttpPrayerC04Api.PROVIDER_ID,
                ttl = CacheTtlClass.STATIC,
                parse = { PrayerC04Json.parseMonthly(it) },
                fetchRaw = {
                    HarimuHttp.getText(
                        api.monthlyUrl(slug, month.year, month.monthValue),
                        HttpPrayerC04Api.SERVICE,
                        HttpProfile.TEXT
                    )
                }
            ).value
        }
    } catch (cancelled: kotlinx.coroutines.CancellationException) {
        throw cancelled
    } catch (t: Exception) {
        null
    }

    private fun mapError(t: Throwable): PrayerTimesException = t as? PrayerTimesException
        ?: (t as? HarimuHttpException)?.toPrayerTimesException()
        ?: PrayerTimesException(kindOf(t), cause = t)

    private fun kindOf(t: Throwable): PrayerErrorKind = when (t) {
        is IOException -> PrayerErrorKind.NETWORK
        is SerializationException -> PrayerErrorKind.INVALID_RESPONSE
        else -> PrayerErrorKind.INVALID_RESPONSE
    }

    companion object {
        const val FUNCTION_ID = "CORE-15"
    }
}

/**
 * Pilih kota yang paling cocok: utamakan yang namanya memuat kata kunci, lalu hasil pertama —
 * API sudah mengurutkan hasil pencarian berdasarkan relevansi.
 */
internal fun pickCity(cities: List<PrayerCity>, keyword: String): PrayerCity? =
    cities.firstOrNull { it.name.contains(keyword, ignoreCase = true) } ?: cities.firstOrNull()

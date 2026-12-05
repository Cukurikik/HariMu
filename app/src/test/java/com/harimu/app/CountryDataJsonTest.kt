package com.harimu.app

import com.harimu.app.core.ai.COUNTRY_DEFAULT_CODE
import com.harimu.app.core.ai.COUNTRY_INDICATORS
import com.harimu.app.core.ai.COUNTRY_INDICATOR_OPTIONS
import com.harimu.app.core.ai.COUNTRY_MAX_YEARS
import com.harimu.app.core.ai.CountryDataFormatter
import com.harimu.app.core.ai.DirectWorldBankJson
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import java.util.Locale
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser + formatter data negara (G2-H, S-10) — tanpa jaringan nyata.
 *
 * Fixture populasi memakai DUA BARIS LIVE VERBATIM dari
 * `api.worldbank.org` (respons `GET /v2/country/ID/indicator/SP.POP.TOTL`,
 * diverifikasi G2-H 2026-12-06): 2025 → 285.721.236 dan 2024 →
 * 283.487.931. Fixture metadata negara memakai field yang terverifikasi
 * Fase 3 (IDN, Indonesia, ibu kota Jakarta) + klasifikasi standar Bank
 * Dunia (kawasan East Asia & Pacific, Upper middle income).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class CountryDataJsonTest {

    @Test
    fun parseCountryMetaMapsVerifiedFields() {
        val meta = DirectWorldBankJson.parseCountryMeta(COUNTRY_META_JSON, "ID")
        assertEquals("ID", meta.code)
        assertEquals("Indonesia", meta.name)
        assertEquals("IDN", meta.iso3)
        assertEquals("East Asia & Pacific", meta.region)
        assertEquals("Upper middle income", meta.incomeLevel)
        assertEquals("Jakarta", meta.capital)
        assertEquals(113.9213, meta.longitude!!, 0.0001)
        assertEquals(-0.7893, meta.latitude!!, 0.0001)
    }

    @Test
    fun parseIndicatorMapsLivePopulationRowsVerbatim() {
        val indicator = DirectWorldBankJson.parseIndicator(POPULATION_JSON, "SP.POP.TOTL")
        assertEquals("SP.POP.TOTL", indicator.code)
        assertEquals("Population, total", indicator.name)
        assertEquals(2, indicator.values.size)
        assertEquals(2025, indicator.values[0].year)
        assertEquals(285721236.0, indicator.values[0].value!!, 0.0)
        assertEquals(2024, indicator.values[1].year)
        assertEquals(283487931.0, indicator.values[1].value!!, 0.0)
    }

    @Test
    fun parseIndicatorKeepsNullValuesAndSortsDescending() {
        val indicator = DirectWorldBankJson.parseIndicator(NULL_VALUE_JSON, "NY.GDP.PCAP.CD")
        assertEquals(3, indicator.values.size)
        assertEquals(2024, indicator.values[0].year)
        assertEquals(4925.43, indicator.values[0].value!!, 0.001)
        assertEquals(2023, indicator.values[1].year)
        assertNull("Tahun tanpa data harus bernilai null, bukan 0", indicator.values[1].value)
        assertEquals(2022, indicator.values[2].year)
    }

    @Test
    fun parseIndicatorEmptyRowsReturnsEmptyValues() {
        val indicator = DirectWorldBankJson.parseIndicator(EMPTY_JSON, "SP.POP.TOTL")
        assertTrue(indicator.values.isEmpty())
    }

    @Test
    fun parseCountryMetaEmptyRowsThrowsNotFound() {
        try {
            DirectWorldBankJson.parseCountryMeta(EMPTY_JSON, "XX")
            fail("Negara tanpa baris harus gagal NOT_FOUND")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.NOT_FOUND, error.kind)
            assertEquals("World Bank", error.service)
        }
    }

    @Test
    fun parseCountryMetaMessageEnvelopeThrowsNotFound() {
        try {
            DirectWorldBankJson.parseCountryMeta(MESSAGE_JSON, "XX")
            fail("Amplop message harus gagal NOT_FOUND")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.NOT_FOUND, error.kind)
        }
    }

    @Test
    fun parseIndicatorInvalidJsonThrowsInvalidResponse() {
        try {
            DirectWorldBankJson.parseIndicator("{bukan json", "SP.POP.TOTL")
            fail("JSON rusak harus gagal INVALID_RESPONSE")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun formatterPopulationGroupsByLocale() {
        assertEquals("285.721.236", CountryDataFormatter.formatValue("SP.POP.TOTL", 285721236.0, false))
        assertEquals("285,721,236", CountryDataFormatter.formatValue("SP.POP.TOTL", 285721236.0, true))
    }

    @Test
    fun formatterGdpCompactsToTrillionsAndBillions() {
        assertEquals("US$1,4 triliun", CountryDataFormatter.formatValue("NY.GDP.MKTP.CD", 1396300000000.0, false))
        assertEquals("US$1.4 trillion", CountryDataFormatter.formatValue("NY.GDP.MKTP.CD", 1396300000000.0, true))
        assertEquals("US$46,4 miliar", CountryDataFormatter.formatValue("NY.GDP.MKTP.CD", 46400000000.0, false))
    }

    @Test
    fun formatterPercentYearsAndPerCapita() {
        assertEquals("US$4.925", CountryDataFormatter.formatValue("NY.GDP.PCAP.CD", 4925.43, false))
        assertEquals("US$4,925", CountryDataFormatter.formatValue("NY.GDP.PCAP.CD", 4925.43, true))
        assertEquals("71,3 tahun", CountryDataFormatter.formatValue("SP.DYN.LE00.IN", 71.3, false))
        assertEquals("71.3 years", CountryDataFormatter.formatValue("SP.DYN.LE00.IN", 71.3, true))
        assertEquals("58,8%", CountryDataFormatter.formatValue("SP.URB.TOTL.IN.ZS", 58.8, false))
        assertEquals("58.8%", CountryDataFormatter.formatValue("SP.URB.TOTL.IN.ZS", 58.8, true))
    }

    @Test
    fun barChartScalesToMaxAndSkipsNulls() {
        val points = listOf(
            com.harimu.app.core.ai.AiCountryIndicatorValue(2023, 50.0),
            com.harimu.app.core.ai.AiCountryIndicatorValue(2024, null),
            com.harimu.app.core.ai.AiCountryIndicatorValue(2025, 100.0)
        )
        val chart = CountryDataFormatter.barChart(points) { value ->
            CountryDataFormatter.grouping(value, 0, Locale("id", "ID"))
        }
        assertEquals(2, chart.size)
        assertTrue("Baris 2023 harus ada", chart[0].startsWith("2023 | "))
        assertTrue("Baris 2025 harus ada", chart[1].startsWith("2025 | "))
        val bar2023 = chart[0].substringAfter("| ").substringBefore(" ")
        val bar2025 = chart[1].substringAfter("| ").substringBefore(" ")
        assertEquals("Nilai setengah maksimum = setengah lebar (10 blok)", 10, bar2023.length)
        assertEquals("Nilai maksimum = lebar penuh (20 blok)", 20, bar2025.length)
        assertTrue(
            "Grafik kosong bila semua null",
            CountryDataFormatter.barChart(
                listOf(com.harimu.app.core.ai.AiCountryIndicatorValue(2025, null))
            ) { "x" }.isEmpty()
        )
    }

    @Test
    fun indicatorConstantsAreSixUniqueCodesWithAllOption() {
        assertEquals(6, COUNTRY_INDICATORS.size)
        assertEquals(6, COUNTRY_INDICATORS.map { it.code }.toSet().size)
        assertTrue(COUNTRY_INDICATORS.any { it.code == "SP.POP.TOTL" })
        assertTrue(COUNTRY_INDICATORS.any { it.code == "SL.UEM.TOTL.ZS" })
        assertEquals(listOf("all") + COUNTRY_INDICATORS.map { it.code }, COUNTRY_INDICATOR_OPTIONS)
        assertEquals("ID", COUNTRY_DEFAULT_CODE)
        assertEquals(5, COUNTRY_MAX_YEARS)
    }

    companion object {
        // Metadata negara Indonesia — field IDN/nama/ibu kota terverifikasi
        // Fase 3 (F3-A-15); kawasan + tingkat pendapatan adalah klasifikasi
        // standar Bank Dunia untuk Indonesia.
        private const val COUNTRY_META_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":50,\"total\":1}," +
            "[{\"id\":\"IDN\",\"iso2Code\":\"ID\",\"name\":\"Indonesia\"," +
            "\"region\":{\"id\":\"EAP\",\"value\":\"East Asia & Pacific\"}," +
            "\"adminregion\":{\"id\":\"EAP\",\"value\":\"East Asia & Pacific\"}," +
            "\"incomeLevel\":{\"id\":\"UMC\",\"value\":\"Upper middle income\"}," +
            "\"lendingType\":{\"id\":\"IBD\",\"value\":\"IBRD\"}," +
            "\"capitalCity\":\"Jakarta\",\"longitude\":\"113.9213\",\"latitude\":\"-0.7893\"}]]"

        // Dua baris populasi LIVE VERBATIM (api.worldbank.org, G2-H).
        private const val POPULATION_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":5,\"total\":2," +
            "\"lastupdated\":\"2026-11-11\"}," +
            "[{\"indicator\":{\"id\":\"SP.POP.TOTL\",\"value\":\"Population, total\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2025\",\"value\":285721236,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}," +
            "{\"indicator\":{\"id\":\"SP.POP.TOTL\",\"value\":\"Population, total\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2024\",\"value\":283487931,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}]]"

        private const val NULL_VALUE_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":5,\"total\":3}," +
            "[{\"indicator\":{\"id\":\"NY.GDP.PCAP.CD\",\"value\":\"GDP per capita (current US$)\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2022\",\"value\":4788.0,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}," +
            "{\"indicator\":{\"id\":\"NY.GDP.PCAP.CD\",\"value\":\"GDP per capita (current US$)\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2023\",\"value\":null,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}," +
            "{\"indicator\":{\"id\":\"NY.GDP.PCAP.CD\",\"value\":\"GDP per capita (current US$)\"}," +
            "\"country\":{\"id\":\"ID\",\"value\":\"Indonesia\"},\"countryiso3code\":\"IDN\"," +
            "\"date\":\"2024\",\"value\":4925.43,\"unit\":\"\",\"obs_status\":\"\",\"decimal\":0}]]"

        private const val EMPTY_JSON = "[{\"page\":1,\"pages\":1,\"per_page\":50,\"total\":0},[]]"

        private const val MESSAGE_JSON = "[{\"message\":[{\"id\":\"120\",\"key\":\"Invalid value\"," +
            "\"value\":\"The provided parameter value is not valid\"}]}]"
    }
}

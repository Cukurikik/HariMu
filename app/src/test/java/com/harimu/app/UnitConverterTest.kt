package com.harimu.app

import com.harimu.app.core.converter.UnitConverter
import com.harimu.app.core.converter.UnitConverter.Category
import org.junit.Assert.assertEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test murni JVM (CNV-29): faktor konversi, suhu non-linier, satuan
 * Indonesia (ons, kuintal, are, hektar), rumus transparan, validasi.
 */
class UnitConverterTest {

    private fun check(
        category: Category,
        from: String,
        to: String,
        value: Double,
        expected: Double,
        delta: Double = 1e-9
    ) {
        assertEquals(expected, UnitConverter.convert(category, from, to, value), delta)
    }

    @Test
    fun panjang_kmKeMeter_danCmKeMeter() {
        check(Category.LENGTH, "km", "m", 1.0, 1_000.0)
        check(Category.LENGTH, "cm", "m", 250.0, 2.5)
        check(Category.LENGTH, "mile", "km", 1.0, 1.609344, 1e-9)
        check(Category.LENGTH, "m", "mm", 1.0, 1_000.0)
    }

    @Test
    fun berat_satuanIndonesia_onsKuintal() {
        check(Category.WEIGHT, "ons", "kg", 1.0, 0.1)
        check(Category.WEIGHT, "ons", "g", 10.0, 1_000.0)
        check(Category.WEIGHT, "kuintal", "kg", 2.0, 200.0)
        check(Category.WEIGHT, "kuintal", "ton", 10.0, 1.0)
        check(Category.WEIGHT, "kg", "pound", 1.0, 2.2046226218487757, 1e-9)
    }

    @Test
    fun area_satuanIndonesia_areHektar() {
        check(Category.AREA, "are", "m2", 1.0, 100.0)
        check(Category.AREA, "hektar", "m2", 1.0, 10_000.0)
        check(Category.AREA, "hektar", "are", 1.0, 100.0)
        check(Category.AREA, "acre", "m2", 1.0, 4_046.8564224, 1e-6)
    }

    @Test
    fun suhu_celsiusFahrenheitKelvinReamur() {
        check(Category.TEMPERATURE, "celsius", "fahrenheit", 0.0, 32.0)
        check(Category.TEMPERATURE, "celsius", "fahrenheit", 100.0, 212.0)
        check(Category.TEMPERATURE, "fahrenheit", "celsius", 32.0, 0.0)
        check(Category.TEMPERATURE, "celsius", "kelvin", 0.0, 273.15)
        check(Category.TEMPERATURE, "kelvin", "celsius", 273.15, 0.0)
        check(Category.TEMPERATURE, "celsius", "reamur", 100.0, 80.0)
        check(Category.TEMPERATURE, "reamur", "celsius", 80.0, 100.0)
        check(Category.TEMPERATURE, "fahrenheit", "kelvin", 32.0, 273.15)
    }

    @Test
    fun data_biner1024() {
        check(Category.DATA, "mb", "kb", 1.0, 1_024.0)
        check(Category.DATA, "gb", "mb", 1.0, 1_024.0)
        check(Category.DATA, "bit", "byte", 8.0, 1.0)
        check(Category.DATA, "tb", "gb", 1.0, 1_024.0)
    }

    @Test
    fun kecepatan_kmJamKeMeterDetik() {
        check(Category.SPEED, "kmph", "mps", 36.0, 10.0)
        check(Category.SPEED, "knot", "mps", 1.0, 0.514444, 1e-9)
        check(Category.SPEED, "mph", "kmph", 60.0, 96.56064, 1e-9)
    }

    @Test
    fun volume_galonDanMili() {
        check(Category.VOLUME, "ml", "liter", 1_000.0, 1.0)
        check(Category.VOLUME, "gallon_us", "liter", 1.0, 3.78541, 1e-9)
        check(Category.VOLUME, "m3", "liter", 1.0, 1_000.0)
    }

    @Test
    fun rumus_transparan_kmKeMeter() {
        val result = UnitConverter.convertWithFormula(Category.LENGTH, "km", "m", 1.0)
        assertEquals(1_000.0, result.value, 1e-9)
        assertEquals("1 km = 1.000 m", result.factorText)
        assertTrue(result.formula.contains("km"))
        assertTrue(result.formula.contains("1.000 m"))
    }

    @Test
    fun rumus_suhu_menampilkanRumus() {
        val result = UnitConverter.convertWithFormula(
            Category.TEMPERATURE,
            "celsius",
            "fahrenheit",
            100.0
        )
        assertEquals(212.0, result.value, 1e-9)
        assertEquals("°F = °C × 9/5 + 32", result.formula)
    }

    @Test
    fun satuanTidakDikenal_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            UnitConverter.convert(Category.LENGTH, "km", "parsec", 1.0)
        }
    }

    @Test
    fun nilaiTidakHingga_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            UnitConverter.convert(Category.LENGTH, "km", "m", Double.NaN)
        }
    }

    @Test
    fun suhuDiBawahNolMutlak_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            UnitConverter.convert(Category.TEMPERATURE, "celsius", "kelvin", -300.0)
        }
    }

    @Test
    fun formatNumber_gayaIndonesia() {
        assertEquals("0", UnitConverter.formatNumber(0.0))
        assertEquals("1,5", UnitConverter.formatNumber(1.5))
        assertEquals("1.000", UnitConverter.formatNumber(1_000.0))
        assertEquals("1.500.000", UnitConverter.formatNumber(1_500_000.0))
    }

    @Test
    fun unitIds_memuatSemuaKategori() {
        assertTrue(UnitConverter.unitIds(Category.LENGTH).containsAll(listOf("mm", "km", "m")))
        assertTrue(
            UnitConverter.unitIds(Category.TEMPERATURE)
                .containsAll(listOf("celsius", "fahrenheit", "kelvin", "reamur"))
        )
        assertTrue(UnitConverter.unitIds(Category.WEIGHT).containsAll(listOf("ons", "kuintal")))
    }
}

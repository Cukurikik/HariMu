package com.harimu.app.core.converter

/**
 * Konverter satuan murni matematika (CNV-29), tanpa jaringan.
 *
 * Pola dari skill pendukung (medical-unit-converter): tabel faktor ke
 * satuan dasar + transparansi rumus — setiap hasil disertai rumus/faktor
 * yang dipakai, ditampilkan di UI.
 *
 * Kategori linier memakai faktor ke satuan dasar; suhu memakai rumus
 * eksplisit via Celsius karena tidak linier. Satuan Indonesia yang
 * relevan disertakan: ons (100 g), kuintal (100 kg), are (100 m²),
 * hektar (10.000 m²).
 */
object UnitConverter {

    enum class Category(val baseUnitId: String) {
        LENGTH("m"),
        WEIGHT("kg"),
        TEMPERATURE("celsius"),
        VOLUME("liter"),
        DATA("byte"),
        SPEED("mps"),
        AREA("m2")
    }

    data class UnitDefinition(
        val id: String,
        /** Simbol universal yang tampil di UI (mis. "km", "ons", "kuintal", "°C"). */
        val symbol: String,
        /** Faktor pengali ke satuan dasar kategori. Suhu: tidak dipakai (0.0). */
        val factorToBase: Double
    )

    data class ConversionResult(
        val value: Double,
        /** Rumus yang dipakai, mis. "1 km × 1.000 = 1.000 m". */
        val formula: String,
        /** Faktor konversi langsung, mis. "1 km = 1.000 m". */
        val factorText: String
    )

    val UNITS: Map<Category, List<UnitDefinition>> = mapOf(
        Category.LENGTH to listOf(
            UnitDefinition("mm", "mm", 0.001),
            UnitDefinition("cm", "cm", 0.01),
            UnitDefinition("m", "m", 1.0),
            UnitDefinition("km", "km", 1_000.0),
            UnitDefinition("inch", "inci", 0.0254),
            UnitDefinition("foot", "kaki", 0.3048),
            UnitDefinition("yard", "yard", 0.9144),
            UnitDefinition("mile", "mil", 1_609.344),
            UnitDefinition("nautical_mile", "mil laut", 1_852.0)
        ),
        Category.WEIGHT to listOf(
            UnitDefinition("mg", "mg", 0.000001),
            UnitDefinition("g", "g", 0.001),
            UnitDefinition("ons", "ons", 0.1),
            UnitDefinition("kg", "kg", 1.0),
            UnitDefinition("kuintal", "kuintal", 100.0),
            UnitDefinition("ton", "ton", 1_000.0),
            UnitDefinition("pound", "pon", 0.45359237),
            UnitDefinition("ounce", "ons troy", 0.028349523125)
        ),
        Category.TEMPERATURE to listOf(
            UnitDefinition("celsius", "°C", 0.0),
            UnitDefinition("fahrenheit", "°F", 0.0),
            UnitDefinition("kelvin", "K", 0.0),
            UnitDefinition("reamur", "°Ré", 0.0)
        ),
        Category.VOLUME to listOf(
            UnitDefinition("ml", "mL", 0.001),
            UnitDefinition("liter", "L", 1.0),
            UnitDefinition("m3", "m³", 1_000.0),
            UnitDefinition("gallon_us", "galon", 3.78541),
            UnitDefinition("tsp", "sdt", 0.00492892),
            UnitDefinition("tbsp", "sdm", 0.0147868),
            UnitDefinition("cup_us", "cangkir", 0.236588)
        ),
        Category.DATA to listOf(
            UnitDefinition("bit", "bit", 0.125),
            UnitDefinition("byte", "B", 1.0),
            UnitDefinition("kb", "KB", 1_024.0),
            UnitDefinition("mb", "MB", 1_048_576.0),
            UnitDefinition("gb", "GB", 1_073_741_824.0),
            UnitDefinition("tb", "TB", 1_099_511_627_776.0)
        ),
        Category.SPEED to listOf(
            UnitDefinition("mps", "m/dtk", 1.0),
            UnitDefinition("kmph", "km/jam", 1.0 / 3.6),
            UnitDefinition("mph", "mil/jam", 0.44704),
            UnitDefinition("knot", "knot", 0.514444)
        ),
        Category.AREA to listOf(
            UnitDefinition("cm2", "cm²", 0.0001),
            UnitDefinition("m2", "m²", 1.0),
            UnitDefinition("are", "are", 100.0),
            UnitDefinition("hektar", "hektar", 10_000.0),
            UnitDefinition("km2", "km²", 1_000_000.0),
            UnitDefinition("acre", "acre", 4_046.8564224),
            UnitDefinition("sqft", "kaki²", 0.09290304)
        )
    )

    /** Semua id satuan dalam satu kategori, untuk validasi & UI. */
    fun unitIds(category: Category): List<String> = UNITS.getValue(category).map { it.id }

    fun symbolOf(category: Category, unitId: String): String = definition(category, unitId).symbol

    private fun definition(category: Category, unitId: String): UnitDefinition =
        UNITS.getValue(category).firstOrNull { it.id == unitId }
            ?: throw IllegalArgumentException("Satuan '$unitId' tidak dikenal di $category")

    /**
     * Konversi [value] dari [fromId] ke [toId] dalam [category].
     * Melempar [IllegalArgumentException] untuk satuan tak dikenal, nilai
     * bukan-angka/tak-hingga, atau suhu di bawah nol mutlak.
     */
    fun convert(category: Category, fromId: String, toId: String, value: Double): Double =
        convertWithFormula(category, fromId, toId, value).value

    fun convertWithFormula(category: Category, fromId: String, toId: String, value: Double): ConversionResult {
        require(value.isFinite()) { "Nilai harus angka hingga" }
        val from = definition(category, fromId)
        val to = definition(category, toId)
        if (category == Category.TEMPERATURE) {
            return convertTemperature(fromId, toId, value)
        }
        val inBase = value * from.factorToBase
        val result = inBase / to.factorToBase
        val ratio = from.factorToBase / to.factorToBase
        val formula = "${formatNumber(value)} ${from.symbol} × ${formatNumber(ratio)} = " +
            "${formatNumber(result)} ${to.symbol}"
        val factorText = "1 ${from.symbol} = ${formatNumber(ratio)} ${to.symbol}"
        return ConversionResult(result, formula, factorText)
    }

    private fun convertTemperature(fromId: String, toId: String, value: Double): ConversionResult {
        val celsius = when (fromId) {
            "celsius" -> value
            "fahrenheit" -> (value - 32.0) * 5.0 / 9.0
            "kelvin" -> value - 273.15
            "reamur" -> value * 5.0 / 4.0
            else -> throw IllegalArgumentException("Satuan suhu '$fromId' tidak dikenal")
        }
        require(celsius >= -273.15) { "Suhu di bawah nol mutlak (-273,15 °C)" }
        val result = when (toId) {
            "celsius" -> celsius
            "fahrenheit" -> celsius * 9.0 / 5.0 + 32.0
            "kelvin" -> celsius + 273.15
            "reamur" -> celsius * 4.0 / 5.0
            else -> throw IllegalArgumentException("Satuan suhu '$toId' tidak dikenal")
        }
        val fromSymbol = symbolOf(Category.TEMPERATURE, fromId)
        val toSymbol = symbolOf(Category.TEMPERATURE, toId)
        val formula = when {
            fromId == toId -> "${formatNumber(value)} $fromSymbol = ${formatNumber(result)} $toSymbol"
            fromId == "celsius" && toId == "fahrenheit" -> "°F = °C × 9/5 + 32"
            fromId == "fahrenheit" && toId == "celsius" -> "°C = (°F − 32) × 5/9"
            fromId == "celsius" && toId == "kelvin" -> "K = °C + 273,15"
            fromId == "kelvin" && toId == "celsius" -> "°C = K − 273,15"
            fromId == "celsius" && toId == "reamur" -> "°Ré = °C × 4/5"
            fromId == "reamur" && toId == "celsius" -> "°C = °Ré × 5/4"
            else -> "via °C: ${formatNumber(
                value
            )} $fromSymbol → ${formatNumber(celsius)} °C → ${formatNumber(result)} $toSymbol"
        }
        val factorText = "${formatNumber(value)} $fromSymbol = ${formatNumber(result)} $toSymbol"
        return ConversionResult(result, formula, factorText)
    }

    /** Format angka gaya Indonesia (koma desimal, titik ribuan), maks 6 desimal. */
    fun formatNumber(value: Double): String {
        if (value == 0.0) return "0"
        val abs = kotlin.math.abs(value)
        val decimals = when {
            abs >= 1_000_000 -> 2
            abs >= 1 -> 4
            else -> 6
        }
        val raw = "%.${decimals}f".format(java.util.Locale.US, value)
            .trimEnd('0').trimEnd('.')
        val parts = raw.split(".")
        val intPart = parts[0].let {
            val negative = it.startsWith("-")
            val digits = it.removePrefix("-")
            val grouped = digits.reversed().chunked(3).joinToString(".").reversed()
            (if (negative) "-" else "") + grouped
        }
        return if (parts.size > 1) "$intPart,${parts[1]}" else intPart
    }
}

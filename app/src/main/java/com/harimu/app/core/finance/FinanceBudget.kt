package com.harimu.app.core.finance

import java.math.BigDecimal
import java.text.NumberFormat
import java.time.Instant
import java.time.LocalDate
import java.time.YearMonth
import java.time.ZoneId
import java.util.Currency
import java.util.Locale

/** Mata uang default: rupiah (lihat [minorUnitScale]). */
const val FINANCE_CURRENCY_DEFAULT = "IDR"

/** Jenis transaksi keuangan — disimpan di kolom `type` sebagai kode String. */
enum class FinanceType(val code: String) {
    EXPENSE("EXPENSE"),
    INCOME("INCOME")
}

/** Kode String → [FinanceType]; null bila kode tidak dikenal. */
fun financeTypeFrom(code: String): FinanceType? = FinanceType.entries.firstOrNull { it.code == code }

/**
 * Status anggaran satu kategori dalam satu bulan (skill
 * `afrexai-budget-tracker`: peringatan 75%, kritis 90%).
 *
 * Ambang memakai rasio terpakai = terpakai / anggaran:
 * - [TANPA_ANGGARAN]: anggaran 0 atau negatif (kategori tanpa batas).
 * - [AMAN]: rasio < 0,75.
 * - [PERINGATAN]: 0,75 ≤ rasio < 0,90.
 * - [KRITIS]: 0,90 ≤ rasio ≤ 1,00.
 * - [LEWAT]: rasio > 1,00.
 */
enum class BudgetStatus {
    TANPA_ANGGARAN,
    AMAN,
    PERINGATAN,
    KRITIS,
    LEWAT
}

fun budgetStatus(spentMinor: Long, budgetMinor: Long): BudgetStatus {
    if (budgetMinor <= 0) return BudgetStatus.TANPA_ANGGARAN
    val ratio = spentMinor.toDouble() / budgetMinor.toDouble()
    return when {
        ratio < 0.75 -> BudgetStatus.AMAN
        ratio < 0.90 -> BudgetStatus.PERINGATAN
        ratio <= 1.0 -> BudgetStatus.KRITIS
        else -> BudgetStatus.LEWAT
    }
}

/** Bulan (tahun-bulan) dari epoch-millis pada zona yang diberikan. */
fun monthKey(epochMillis: Long, zone: ZoneId = ZoneId.systemDefault()): YearMonth =
    YearMonth.from(Instant.ofEpochMilli(epochMillis).atZone(zone))

/** Rentang [start, end) epoch-millis untuk satu bulan pada zona yang diberikan. */
fun monthRange(yearMonth: YearMonth, zone: ZoneId = ZoneId.systemDefault()): Pair<Long, Long> {
    val start = yearMonth.atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    val end = yearMonth.plusMonths(1).atDay(1).atStartOfDay(zone).toInstant().toEpochMilli()
    return start to end
}

/** Jumlah hari yang sudah berlalu dalam bulan `today` (termasuk hari ini). */
fun daysElapsedInMonth(today: LocalDate): Int = today.dayOfMonth

/** Jumlah hari tersisa dalam bulan `today` (tidak termasuk hari ini). */
fun daysRemainingInMonth(today: LocalDate): Int = today.lengthOfMonth() - today.dayOfMonth

/**
 * Sisa anggaran harian yang berkelanjutan: (anggaran − terpakai) / hari
 * tersisa. Boleh negatif bila sudah lewat anggaran — layar menampilkan
 * "lewat" dari nilai itu, bukan menyembunyikannya.
 */
fun dailyRemainingBudget(spentMinor: Long, budgetMinor: Long, daysRemaining: Int): Long =
    (budgetMinor - spentMinor) / maxOf(daysRemaining, 1)

/**
 * Proyeksi total akhir bulan bila laju belanja hari ini berlanjut:
 * terpakai × hari-dalam-bulan / hari-yang-sudah-berlalu.
 */
fun projectedMonthEnd(spentMinor: Long, daysElapsed: Int, daysInMonth: Int): Long =
    spentMinor * daysInMonth / maxOf(daysElapsed, 1)

/**
 * Skala unit minor per mata uang: rupiah tidak memakai sen dalam praktik
 * sehari-hari, jadi 1 unit minor IDR = Rp1 (skala 0); mata uang lain
 * memakai 100 unit minor per unit mayor (skala 2). Skala ini yang dipakai
 * [formatMinorAmount]; nominal SELALU disimpan sebagai minor units (Long)
 * + kode mata uang di database.
 */
fun minorUnitScale(currencyCode: String): Int = if (currencyCode.uppercase() == "IDR") 0 else 2

/**
 * Format nominal minor units menjadi teks mata uang, mis. 45000 IDR →
 * "Rp45.000" (locale id-ID) dan 4567 USD → "$45.67" (locale en-US).
 * `BigDecimal` dipakai agar pembagian skala 2 tidak kehilangan sen karena
 * pembulatan biner Double.
 */
fun formatMinorAmount(amountMinor: Long, currencyCode: String, locale: Locale = Locale("id", "ID")): String {
    val scale = minorUnitScale(currencyCode)
    val value = BigDecimal.valueOf(amountMinor).movePointLeft(scale)
    val format = NumberFormat.getCurrencyInstance(locale)
    format.currency = Currency.getInstance(currencyCode.uppercase())
    format.maximumFractionDigits = scale
    format.minimumFractionDigits = scale
    return format.format(value)
}

/**
 * Kategori default yang di-seed saat tabel kategori pertama kali kosong
 * (diadaptasi dari skill `afrexai-budget-tracker`: 10 kategori rumah
 * tangga). Anggaran awal 0 = tanpa batas — pengguna yang menetapkan
 * anggarannya sendiri; angka default dari skill TIDAK dipakai karena
 * penghasilan tiap orang berbeda.
 */
fun defaultCategories(): List<String> = listOf(
    "Tempat Tinggal",
    "Makanan",
    "Transportasi",
    "Tagihan",
    "Kesehatan",
    "Hiburan",
    "Belanja",
    "Pendidikan",
    "Tabungan",
    "Lainnya"
)

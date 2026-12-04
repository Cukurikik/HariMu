package com.harimu.app.core.security

import java.security.SecureRandom
import kotlin.math.log2
import kotlin.random.Random
import kotlin.random.asKotlinRandom

/**
 * Generator kata sandi on-device (CORE-26, pendamping CORE-07 Key Vault).
 *
 * Keamanan by-design: kata sandi HANYA hidup di memori ViewModel dan
 * clipboard sekali pakai. TIDAK PERNAH ditulis ke file, Room, log, atau
 * `Tool.run()`/textOutput (riwayat tool dipersist ke Room). Pola skill
 * pendukung yang menyimpan hasil ke `memory/passwords.md` plaintext
 * adalah ANTI-POLA dan sengaja tidak ditiru.
 *
 * Randomness: [SecureRandom] di produksi; parameter [random] bertipe
 * [Random] agar test bisa memakai seed deterministik.
 */
object PasswordGenerator {

    const val MIN_LENGTH = 4
    const val MAX_LENGTH = 128
    const val DEFAULT_LENGTH = 16
    const val DEFAULT_PASSPHRASE_WORDS = 5

    const val LOWERCASE = "abcdefghijklmnopqrstuvwxyz"
    const val UPPERCASE = "ABCDEFGHIJKLMNOPQRSTUVWXYZ"
    const val DIGITS = "0123456789"
    const val SYMBOLS = "!@#\$%^&*()-_=+[]{};:,.<>?"

    /** Karakter yang mudah tertukar dan dibuang bila `excludeAmbiguous` aktif. */
    const val AMBIGUOUS = "Il1O0"

    /**
     * Daftar kata Bahasa Indonesia untuk passphrase (64 kata, semua huruf
     * kecil, tanpa imbuhan yang membingungkan). 64 kata = 6 bit entropi
     * per kata; 5 kata ≈ 30 bit — cocok sebagai kata sandi yang mudah
     * diingat, bukan pengganti kata sandi acak panjang.
     */
    val PASSPHRASE_WORDS: List<String> = listOf(
        "apel", "buku", "cahaya", "danau", "elang", "fajar", "gajah", "hujan",
        "ikan", "jembatan", "kuda", "langit", "matahari", "naga", "ombak", "pelangi",
        "qalam", "rusa", "sungai", "taman", "udara", "vas", "waktu", "xenia",
        "yatim", "zebra", "kopi", "teh", "roti", "susu", "gula", "garam",
        "batu", "pasir", "awan", "angin", "api", "air", "tanah", "daun",
        "bunga", "pohon", "rumah", "pintu", "jendela", "meja", "kursi", "lampu",
        "jalan", "kota", "desa", "gunung", "laut", "pantai", "pulau", "hutan",
        "bulan", "bintang", "salju", "senja", "pagi", "malam", "siang", "sore"
    ).distinct()

    data class PasswordOptions(
        val length: Int = DEFAULT_LENGTH,
        val includeUppercase: Boolean = true,
        val includeLowercase: Boolean = true,
        val includeDigits: Boolean = true,
        val includeSymbols: Boolean = true,
        val excludeAmbiguous: Boolean = false,
        /** Bila true, tiap kelas yang dipilih dijamin muncul minimal 1x. */
        val requireEachClass: Boolean = true
    )

    enum class StrengthLevel { WEAK, FAIR, GOOD, STRONG }

    /** Alasan kekuatan — dipetakan UI ke string resource, bukan string mentah. */
    enum class StrengthFeedback {
        TOO_SHORT,
        ADD_UPPERCASE,
        ADD_LOWERCASE,
        ADD_DIGITS,
        ADD_SYMBOLS,
        LOW_VARIETY,
        GOOD
    }

    data class StrengthResult(val entropyBits: Double, val level: StrengthLevel, val feedback: List<StrengthFeedback>)

    private fun poolFor(options: PasswordOptions): List<String> {
        val pools = mutableListOf<String>()
        if (options.includeLowercase) pools += LOWERCASE
        if (options.includeUppercase) pools += UPPERCASE
        if (options.includeDigits) pools += DIGITS
        if (options.includeSymbols) pools += SYMBOLS
        return pools.map { pool ->
            if (options.excludeAmbiguous) pool.filterNot { AMBIGUOUS.contains(it) } else pool
        }.filter { it.isNotEmpty() }
    }

    /**
     * Generate kata sandi acak. Melempar [IllegalArgumentException] bila
     * panjang di luar [MIN_LENGTH]..[MAX_LENGTH], tidak ada kelas karakter
     * yang dipilih, atau panjang < jumlah kelas saat [PasswordOptions.requireEachClass].
     */
    fun generatePassword(options: PasswordOptions, random: Random = SecureRandom().asKotlinRandom()): String {
        require(options.length in MIN_LENGTH..MAX_LENGTH) {
            "Panjang kata sandi harus $MIN_LENGTH..$MAX_LENGTH"
        }
        val pools = poolFor(options)
        require(pools.isNotEmpty()) { "Pilih minimal satu kelas karakter" }
        if (options.requireEachClass) {
            require(options.length >= pools.size) {
                "Panjang minimal ${pools.size} untuk ${pools.size} kelas karakter"
            }
        }
        val allChars = pools.joinToString("")
        val chars = CharArray(options.length)
        var index = 0
        if (options.requireEachClass) {
            for (pool in pools) {
                chars[index++] = pool[random.nextInt(pool.length)]
            }
        }
        while (index < options.length) {
            chars[index++] = allChars[random.nextInt(allChars.length)]
        }
        // Fisher-Yates agar karakter kelas-wajib tidak selalu di depan.
        for (i in chars.size - 1 downTo 1) {
            val j = random.nextInt(i + 1)
            val tmp = chars[i]
            chars[i] = chars[j]
            chars[j] = tmp
        }
        return chars.concatToString()
    }

    /** Generate passphrase `kata-kata-kata` dari [PASSPHRASE_WORDS]. */
    fun generatePassphrase(
        wordCount: Int = DEFAULT_PASSPHRASE_WORDS,
        separator: String = "-",
        random: Random = SecureRandom().asKotlinRandom()
    ): String {
        require(wordCount in 3..10) { "Jumlah kata passphrase harus 3..10" }
        return (1..wordCount)
            .map { PASSPHRASE_WORDS[random.nextInt(PASSPHRASE_WORDS.size)] }
            .joinToString(separator)
    }

    /** Estimasi kekuatan: entropi = panjang × log2(ukuran pool karakter yang terdeteksi). */
    fun estimateStrength(password: String): StrengthResult {
        val hasLower = password.any { it in LOWERCASE }
        val hasUpper = password.any { it in UPPERCASE }
        val hasDigit = password.any { it in DIGITS }
        val hasSymbol = password.any { it !in LOWERCASE && it !in UPPERCASE && it !in DIGITS }
        var poolSize = 0
        if (hasLower) poolSize += LOWERCASE.length
        if (hasUpper) poolSize += UPPERCASE.length
        if (hasDigit) poolSize += DIGITS.length
        if (hasSymbol) poolSize += SYMBOLS.length
        val entropy = if (poolSize > 0) password.length * log2(poolSize.toDouble()) else 0.0
        val feedback = mutableListOf<StrengthFeedback>()
        if (password.length < 12) feedback += StrengthFeedback.TOO_SHORT
        if (!hasUpper) feedback += StrengthFeedback.ADD_UPPERCASE
        if (!hasLower) feedback += StrengthFeedback.ADD_LOWERCASE
        if (!hasDigit) feedback += StrengthFeedback.ADD_DIGITS
        if (!hasSymbol) feedback += StrengthFeedback.ADD_SYMBOLS
        if (password.toSet().size < password.length / 2) feedback += StrengthFeedback.LOW_VARIETY
        if (feedback.isEmpty()) feedback += StrengthFeedback.GOOD
        val level = when {
            entropy < 40 -> StrengthLevel.WEAK
            entropy < 60 -> StrengthLevel.FAIR
            entropy < 80 -> StrengthLevel.GOOD
            else -> StrengthLevel.STRONG
        }
        return StrengthResult(entropyBits = entropy, level = level, feedback = feedback)
    }
}

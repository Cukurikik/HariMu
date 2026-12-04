package com.harimu.app

import com.harimu.app.core.security.PasswordGenerator
import com.harimu.app.core.security.PasswordGenerator.StrengthFeedback
import com.harimu.app.core.security.PasswordGenerator.StrengthLevel
import kotlin.random.Random
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertThrows
import org.junit.Assert.assertTrue
import org.junit.Test

/**
 * Test murni JVM (CORE-26): generator SecureRandom, passphrase, dan
 * estimasi kekuatan. Tanpa Robolectric, tanpa penyimpanan apa pun.
 */
class PasswordGeneratorTest {

    private val allClasses = PasswordGenerator.PasswordOptions(
        length = 32,
        includeUppercase = true,
        includeLowercase = true,
        includeDigits = true,
        includeSymbols = true
    )

    @Test
    fun generatePassword_panjangDanKelasTerjamin() {
        val password = PasswordGenerator.generatePassword(allClasses, Random(7))
        assertEquals(32, password.length)
        assertTrue(password.any { it in PasswordGenerator.UPPERCASE })
        assertTrue(password.any { it in PasswordGenerator.LOWERCASE })
        assertTrue(password.any { it in PasswordGenerator.DIGITS })
        assertTrue(password.any { it in PasswordGenerator.SYMBOLS })
    }

    @Test
    fun generatePassword_seedSama_hasilSama() {
        val first = PasswordGenerator.generatePassword(allClasses, Random(42))
        val second = PasswordGenerator.generatePassword(allClasses, Random(42))
        assertEquals(first, second)
    }

    @Test
    fun generatePassword_secureRandom_hasilBerbeda() {
        val first = PasswordGenerator.generatePassword(allClasses)
        val second = PasswordGenerator.generatePassword(allClasses)
        assertNotEquals(first, second)
    }

    @Test
    fun generatePassword_hanyaHurufKecil() {
        val options = PasswordGenerator.PasswordOptions(
            length = 20,
            includeUppercase = false,
            includeLowercase = true,
            includeDigits = false,
            includeSymbols = false
        )
        val password = PasswordGenerator.generatePassword(options, Random(3))
        assertEquals(20, password.length)
        assertTrue(password.all { it in PasswordGenerator.LOWERCASE })
    }

    @Test
    fun generatePassword_hindariAmbigu_tanpaIl1O0() {
        val options = allClasses.copy(length = 64, excludeAmbiguous = true)
        val password = PasswordGenerator.generatePassword(options, Random(11))
        assertTrue(password.none { it in PasswordGenerator.AMBIGUOUS })
    }

    @Test
    fun generatePassword_panjangTidakValid_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generatePassword(allClasses.copy(length = 3))
        }
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generatePassword(allClasses.copy(length = 129))
        }
    }

    @Test
    fun generatePassword_tanpaKelas_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generatePassword(
                PasswordGenerator.PasswordOptions(
                    includeUppercase = false,
                    includeLowercase = false,
                    includeDigits = false,
                    includeSymbols = false
                )
            )
        }
    }

    @Test
    fun generatePassword_panjangKurangDariJumlahKelas_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generatePassword(allClasses.copy(length = 3, requireEachClass = true))
        }
    }

    @Test
    fun generatePassphrase_jumlahDanDaftarKata() {
        val phrase = PasswordGenerator.generatePassphrase(wordCount = 5, random = Random(5))
        val words = phrase.split("-")
        assertEquals(5, words.size)
        assertTrue(words.all { it in PasswordGenerator.PASSPHRASE_WORDS })
    }

    @Test
    fun generatePassphrase_jumlahTidakValid_ditolak() {
        assertThrows(IllegalArgumentException::class.java) {
            PasswordGenerator.generatePassphrase(wordCount = 2)
        }
    }

    @Test
    fun passphraseWords_64kataUnikHurufKecil() {
        val words = PasswordGenerator.PASSPHRASE_WORDS
        assertEquals(64, words.size)
        assertEquals(64, words.toSet().size)
        assertTrue(words.all { it.all { ch -> ch in 'a'..'z' } })
    }

    @Test
    fun estimateStrength_satuKarakter_lemah() {
        val result = PasswordGenerator.estimateStrength("a")
        assertEquals(StrengthLevel.WEAK, result.level)
        assertTrue(result.feedback.contains(StrengthFeedback.TOO_SHORT))
    }

    @Test
    fun estimateStrength_16karakterCampuran_kuat() {
        val result = PasswordGenerator.estimateStrength("Xk9#mQ2\$vL8@nR4z")
        assertEquals(StrengthLevel.STRONG, result.level)
        assertTrue(result.entropyBits > 80.0)
        assertTrue(result.feedback.contains(StrengthFeedback.GOOD))
    }

    @Test
    fun estimateStrength_hurufKecilSaja_mintaKelasLain() {
        val result = PasswordGenerator.estimateStrength("abcdefghijkl")
        assertTrue(result.feedback.contains(StrengthFeedback.ADD_UPPERCASE))
        assertTrue(result.feedback.contains(StrengthFeedback.ADD_DIGITS))
        assertTrue(result.feedback.contains(StrengthFeedback.ADD_SYMBOLS))
    }
}

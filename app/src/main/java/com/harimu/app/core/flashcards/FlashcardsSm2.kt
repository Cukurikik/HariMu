package com.harimu.app.core.flashcards

import kotlin.math.roundToInt

/**
 * Algoritma SM-2 (SuperMemo 2) murni — tanpa Android, tanpa Room, tanpa
 * jam dinding tersembunyi (G2-J, S-6; skill pendukung `flashcard-forge` /
 * `flashcard` hanya menjelaskan spaced repetition, bukan rumus ini — rumus
 * di bawah adalah SM-2 klasik Wozniak 1987).
 *
 * Kualitas 0..5. Aturan klasik:
 * - q < 3: kartu "lupa" — repetitions kembali 0, interval kembali 1 hari.
 * - q >= 3: interval 1 hari (review pertama), 6 hari (kedua), lalu
 *   interval sebelumnya × easeFactor (dibulatkan, minimal 1 hari).
 * - Ease factor: EF + (0.1 − (5−q) × (0.08 + (5−q) × 0.02)), lantai 1.3.
 *
 * Pemetaan nilai di layar belajar (didokumentasikan, bukan ditebak):
 * Lagi → 2 (gagal, ulang besok), Sulit → 3, Bagus → 4, Mudah → 5.
 * Kualitas 0/1 tidak diekspos di UI — hanya lewat API ini untuk test.
 */
const val SM2_MIN_EASE_FACTOR = 1.3
const val SM2_INITIAL_EASE_FACTOR = 2.5
const val SM2_DAY_MILLIS = 86_400_000L

/** Nilai yang dipakai layar belajar — satu-satunya pemetaan kualitas ke tombol. */
enum class ReviewGrade(val quality: Int) {
    AGAIN(2),
    HARD(3),
    GOOD(4),
    EASY(5)
}

data class Sm2Result(val easeFactor: Double, val intervalDays: Int, val repetitions: Int, val dueAtMillis: Long)

fun sm2Review(easeFactor: Double, intervalDays: Int, repetitions: Int, quality: Int, nowMillis: Long): Sm2Result {
    require(quality in 0..5) { "Kualitas SM-2 harus 0..5" }
    val q = quality.toDouble()
    val newEaseFactor = (
        easeFactor + (0.1 - (5.0 - q) * (0.08 + (5.0 - q) * 0.02))
        ).coerceAtLeast(SM2_MIN_EASE_FACTOR)
    val (newIntervalDays, newRepetitions) = if (quality < 3) {
        1 to 0
    } else {
        val interval = when (repetitions) {
            0 -> 1
            1 -> 6
            else -> maxOf(1, (intervalDays * easeFactor).roundToInt())
        }
        interval to repetitions + 1
    }
    return Sm2Result(
        easeFactor = newEaseFactor,
        intervalDays = newIntervalDays,
        repetitions = newRepetitions,
        dueAtMillis = nowMillis + newIntervalDays * SM2_DAY_MILLIS
    )
}

/** `{{c1::jawaban}}` atau `{{c1::jawaban::petunjuk}}` — satu nomor cloze. */
private val CLOZE_PATTERN = Regex("\\{\\{c\\d+::(.*?)\\}\\}")

/** True bila teks mengandung setidaknya satu penghapusan cloze Anki. */
fun isClozeText(text: String): Boolean = CLOZE_PATTERN.containsMatchIn(text)

/**
 * Teks lengkap cloze tanpa markup: `{{c1::mitokondria}}` → `mitokondria`,
 * `{{c1::DNA::singkatan}}` → `DNA` (petunjuk setelah `::` kedua dibuang).
 */
fun stripClozeMarkup(text: String): String = CLOZE_PATTERN.replace(text) {
    it.groupValues[1].substringBefore("::")
}

/** Jawaban dari penghapusan cloze pertama, atau null bila bukan cloze. */
fun firstClozeAnswer(text: String): String? = CLOZE_PATTERN.find(text)?.groupValues?.get(1)?.substringBefore("::")

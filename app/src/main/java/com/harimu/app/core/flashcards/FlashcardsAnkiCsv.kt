package com.harimu.app.core.flashcards

/**
 * Impor/ekspor CSV Anki (G2-J, S-6; format dari skill `flashcard-forge`,
 * `references/anki-import.md` — diverifikasi dari file skill, bukan ingatan).
 *
 * - Pemisah: titik koma (`;`); field dikutip (kutip ganda digandakan).
 * - Q&A (Basic): header `Front;Back`, kolom 1 depan, kolom 2 belakang.
 * - Cloze: header `Text;Extra`, kolom 1 teks `{{c1::...}}`, kolom 2 Extra.
 * - UTF-8; baris boleh mengandung `;`, koma, dan newline di dalam kutip.
 *
 * Aturan impor (jujur, dihitung dan dilaporkan ke pengguna):
 * - Baris header (`Front;Back` / `Text;Extra`, tanpa peduli huruf besar)
 *   dilewati; baris kosong dilewati; baris < 2 kolom dilewati.
 * - Baris dengan depan kosong dilewati (Anki menolak field pertama kosong).
 * - Duplikat dalam satu berkas (depan sama persis) hanya diambil yang
 *   pertama; duplikat terhadap isi deck ditangani repository.
 * - Kartu cloze dikenali dari markup `{{cN::...}}` di kolom pertama —
 *   berlaku juga untuk baris Basic yang depannya mengandung cloze.
 * - Kolom ke-3 dan seterusnya diabaikan (Anki memakai kolom ke-3 untuk tag).
 */
data class AnkiCard(val front: String, val back: String, val cloze: String? = null)

data class ParsedAnkiCsv(val cards: List<AnkiCard>, val skippedRows: Int)

/** Batas impor per panggilan (skill anki-import: impor berkelompok 200–500 kartu). */
const val ANKI_IMPORT_MAX_CARDS = 500

/**
 * Parser CSV titik-koma dengan dukungan field dikutip (RFC 4180 dengan
 * pemisah `;`). Menangani `""` di dalam kutip, `;` di dalam kutip, newline
 * di dalam kutip, dan akhir baris `\n` maupun `\r\n`.
 */
fun parseAnkiCsvRows(text: String): List<List<String>> {
    val clean = text.removePrefix("\uFEFF")
    val rows = mutableListOf<List<String>>()
    val row = mutableListOf<String>()
    val field = StringBuilder()
    var inQuotes = false
    var i = 0
    while (i < clean.length) {
        val c = clean[i]
        when {
            inQuotes && c == '"' && i + 1 < clean.length && clean[i + 1] == '"' -> {
                field.append('"')
                i += 2
            }
            inQuotes && c == '"' -> {
                inQuotes = false
                i++
            }
            !inQuotes && c == '"' && field.isEmpty() -> {
                inQuotes = true
                i++
            }
            !inQuotes && c == ';' -> {
                row.add(field.toString())
                field.clear()
                i++
            }
            !inQuotes && (c == '\n' || c == '\r') -> {
                row.add(field.toString())
                field.clear()
                rows.add(row.toList())
                row.clear()
                if (c == '\r' && i + 1 < clean.length && clean[i + 1] == '\n') i++
                i++
            }
            else -> {
                field.append(c)
                i++
            }
        }
    }
    if (field.isNotEmpty() || row.isNotEmpty()) {
        row.add(field.toString())
        rows.add(row.toList())
    }
    return rows
}

private fun isHeaderRow(row: List<String>): Boolean {
    val first = row.getOrNull(0)?.trim()?.lowercase() ?: return false
    val second = row.getOrNull(1)?.trim()?.lowercase() ?: return false
    return (first == "front" && second == "back") || (first == "text" && second == "extra")
}

fun parseAnkiCsv(text: String): ParsedAnkiCsv {
    val cards = mutableListOf<AnkiCard>()
    val seenFronts = mutableSetOf<String>()
    var skipped = 0
    for (row in parseAnkiCsvRows(text)) {
        if (row.all { it.isBlank() }) continue
        if (isHeaderRow(row)) continue
        if (row.size < 2) {
            skipped++
            continue
        }
        val front = row[0].trim()
        val second = row[1]
        if (front.isEmpty()) {
            skipped++
            continue
        }
        if (!seenFronts.add(front)) {
            skipped++
            continue
        }
        if (isClozeText(front)) {
            cards.add(AnkiCard(front = front, back = second.trim(), cloze = front))
        } else {
            cards.add(AnkiCard(front = front, back = second.trim(), cloze = null))
        }
    }
    return ParsedAnkiCsv(cards = cards, skippedRows = skipped)
}

private fun csvField(value: String): String {
    val needsQuotes = value.contains(';') ||
        value.contains('"') ||
        value.contains('\n') ||
        value.contains('\r')
    val escaped = value.replace("\"", "\"\"")
    return if (needsQuotes) "\"$escaped\"" else escaped
}

/** Kartu Q&A → CSV Basic (`Front;Back`). Kartu cloze tidak ikut di sini. */
fun buildBasicCsv(cards: List<FlashcardEntity>): String {
    val basic = cards.filter { it.cloze == null }
    return buildString {
        append("Front;Back\n")
        for (card in basic) {
            append(csvField(card.front))
            append(';')
            append(csvField(card.back))
            append('\n')
        }
    }
}

/** Kartu cloze → CSV Cloze (`Text;Extra`). Kartu Q&A tidak ikut di sini. */
fun buildClozeCsv(cards: List<FlashcardEntity>): String {
    val clozeCards = cards.filter { it.cloze != null }
    return buildString {
        append("Text;Extra\n")
        for (card in clozeCards) {
            append(csvField(card.cloze ?: card.front))
            append(';')
            append(csvField(card.back))
            append('\n')
        }
    }
}

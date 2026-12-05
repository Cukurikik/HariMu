package com.harimu.app.core.ai

/**
 * Kontrak cek tata bahasa (G2-F, S-8, A-11) — satu interface untuk dua
 * sumber yang mengembalikan bentuk ternormalisasi yang sama
 * ([AiGrammarResult]) agar tool tidak perlu membedakan sumber:
 * gateway ([GatewayGrammarCheckApi]) dan LanguageTool langsung
 * ([HttpDirectLanguageToolApi]).
 *
 * Bahasa yang ditawarkan (kurasi dari 62 bahasa yang didukung LanguageTool
 * — diverifikasi dari `/v2/languages` live, G2-F 2026-12-05): `auto` =
 * deteksi otomatis; default `en-US` eksplisit. `id` SENGAJA tidak ada —
 * provider menolaknya dengan 400 ("'id' is not a language code known to
 * LanguageTool"), dan `auto` pada teks Indonesia malah terdeteksi sebagai
 * Esperanto (confidence 0,99) dengan match palsu — karena itu `auto` tidak
 * boleh jadi default.
 */
val GRAMMAR_SUPPORTED_LANGUAGES = listOf(
    "auto",
    "en-US",
    "en-GB",
    "de-DE",
    "fr-FR",
    "es-ES",
    "pt-BR",
    "nl-NL",
    "it-IT",
    "ja-JP",
    "zh-CN",
    "ru-RU",
    "ar"
)

/** Bahasa default: eksplisit, bukan auto (lihat catatan di atas). */
const val GRAMMAR_DEFAULT_LANGUAGE = "en-US"

/**
 * Batas karakter per request LanguageTool (diverifikasi live: 20.001
 * karakter → 413 "exceeds the limit of 20000 characters").
 */
const val GRAMMAR_MAX_TEXT_CHARS = 20_000

/**
 * Batas total teks per pemeriksaan (5 chunk). Tanpa batas ini, tempelan
 * raksasa akan menghabiskan kuota gateway (1 kredit per chunk) tanpa ujung.
 */
const val GRAMMAR_MAX_TOTAL_CHARS = 100_000

interface GrammarCheckApi {
    suspend fun check(text: String, language: String = GRAMMAR_DEFAULT_LANGUAGE): AiGrammarResult
}

/**
 * Adapter gateway (G2-F): satu teks dipecah menjadi chunk
 * ([GrammarCheckChunker.split]) lalu tiap chunk dikirim lewat
 * [AiClient.grammarCheck]; hasil digabung dengan offset yang dikoreksi
 * ([GrammarCheckChunker.merge]) sehingga posisi temuan tetap mengacu ke
 * teks asli.
 */
class GatewayGrammarCheckApi(private val client: AiClient) : GrammarCheckApi {

    override suspend fun check(text: String, language: String): AiGrammarResult {
        val chunks = GrammarCheckChunker.split(text, GRAMMAR_MAX_TEXT_CHARS)
        if (chunks.size == 1) return client.grammarCheck(chunks[0].text, language)
        val results = chunks.map { chunk ->
            client.grammarCheck(chunk.text, language) to chunk.startOffset
        }
        return GrammarCheckChunker.merge(results)
    }
}

/** Satu potongan teks + posisi awalnya di teks asli. */
data class GrammarTextChunk(val text: String, val startOffset: Int)

/**
 * Pemecah teks + penggabung hasil (G2-F, F3-A-11: "teks panjang harus
 * dipecah"). Murni JVM — dapat dibuktikan dengan kotlinc langsung.
 *
 * Pemecahan: potong pada batas kalimat terakhir dalam jendela (`. `/`! `/`?
 * /baris baru) agar kalimat tidak terbelah di tengah; bila satu kalimat
 * sendiri melebihi batas, potong keras di batas (temuan di tepi potongan
 * bisa mengandung positif palsu — dicatat sebagai batasan, bukan
 * disembunyikan). Offset tidak pernah diubah: chunk berikutnya dimulai
 * tepat setelah karakter terakhir chunk sebelumnya (termasuk spasi).
 */
object GrammarCheckChunker {

    fun split(text: String, maxChars: Int = GRAMMAR_MAX_TEXT_CHARS): List<GrammarTextChunk> {
        require(maxChars > 0) { "maxChars harus positif" }
        if (text.length <= maxChars) return listOf(GrammarTextChunk(text, 0))
        val chunks = mutableListOf<GrammarTextChunk>()
        var start = 0
        while (start < text.length) {
            val end = minOf(start + maxChars, text.length)
            if (end == text.length) {
                chunks.add(GrammarTextChunk(text.substring(start, end), start))
                break
            }
            var splitAt = -1
            var i = end - 1
            while (i > start) {
                val c = text[i]
                if ((c == '.' || c == '!' || c == '?') &&
                    i + 1 < end &&
                    (text[i + 1] == ' ' || text[i + 1] == '\n')
                ) {
                    splitAt = i + 1
                    break
                }
                if (c == '\n') {
                    splitAt = i + 1
                    break
                }
                i--
            }
            if (splitAt <= start) splitAt = end
            chunks.add(GrammarTextChunk(text.substring(start, splitAt), start))
            start = splitAt
        }
        return chunks
    }

    /**
     * Gabung hasil per chunk: offset tiap temuan digeser sejauh posisi awal
     * chunk-nya; bahasa diambil dari hasil pertama; kuota tersisa dari hasil
     * terakhir (yang paling baru); `mock` hanya true bila SEMUA chunk mock.
     */
    fun merge(results: List<Pair<AiGrammarResult, Int>>): AiGrammarResult {
        require(results.isNotEmpty()) { "Tidak ada hasil untuk digabung" }
        val first = results.first().first
        val mergedMatches = results.flatMap { (result, chunkOffset) ->
            result.matches.map { match -> match.copy(offset = match.offset + chunkOffset) }
        }
        return AiGrammarResult(
            language = first.language,
            detectedLanguage = first.detectedLanguage,
            matches = mergedMatches,
            totalMatches = results.sumOf { it.first.totalMatches },
            truncated = results.any { it.first.truncated },
            mock = results.all { it.first.mock },
            quotaRemaining = results.last().first.quotaRemaining
        )
    }
}

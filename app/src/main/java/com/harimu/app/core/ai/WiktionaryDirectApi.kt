package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter kamus langsung Wiktionary (E-04, C-06) — langkah ketiga rantai
 * CORE-14 (gateway → Free Dictionary → Wiktionary), hanya darurat bila
 * dua langkah sebelumnya gagal.
 *
 * Endpoint terverifikasi live 2026-12-01 (200, "hello"):
 * `GET https://en.wiktionary.org/api/rest_v1/page/definition/{word}`
 * → `{"en": [{"partOfSpeech": "Interjection", "language": "English",
 * "definitions": [{"definition": "<span ...>A greeting ...</span>"}]}]}`
 *
 * Batasan yang didokumentasikan (bukan ditebak):
 * - Definisi mengandung markup HTML — tag dilucuti dan entitas umum
 *   didekode sebelum ditampilkan; bila tersisa markup aneh, itulah
 *   isi asli Wiktionary, bukan teks yang difabrikasi.
 * - Respons dikunci per bahasa entri ("en", "id", ...): entri bahasa
 *   yang diminta diutamakan, lalu "en", lalu entri pertama yang ada.
 *   Kata Indonesia tetap dicari di en.wiktionary.org (Wiktionary
 *   bahasa Inggris memuat entri bahasa lain).
 * - Tidak ada fonetik/audio — `phonetic`/`audioUrl` null; UI sudah
 *   menangani null itu di jalur Free Dictionary yang juga bisa null.
 * - User-Agent wajib (kebijakan Wiktionary) — dipenuhi User-Agent
 *   terpusat pabrik HTTP bersama, bukan header per-adapter.
 */
class HttpWiktionaryDirectApi(private val baseUrl: String = DEFAULT_BASE_URL) {

    suspend fun lookup(word: String, language: String = "en"): AiDictionaryResult {
        val query = word.trim()
        require(query.isNotEmpty()) { "Kata tidak boleh kosong" }
        val url = HarimuHttp.url(baseUrl, "api", "rest_v1", "page", "definition", query).toString()
        val body = HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT)
        return WiktionaryDirectJson.parse(body, query, language.trim().lowercase())
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://en.wiktionary.org"
        const val SERVICE = "Wiktionary"
        const val PROVIDER_ID = "wiktionary-direct"
    }
}

/** Pemetaan JSON Wiktionary → [AiDictionaryResult]. */
object WiktionaryDirectJson {

    fun parse(body: String, word: String, language: String): AiDictionaryResult {
        val entries = HarimuHttp.decode<Map<String, List<WiktionaryEntryDto>>>(
            body,
            HttpWiktionaryDirectApi.SERVICE
        )
        val chosen = entries[language] ?: entries["en"] ?: entries.values.firstOrNull()
            ?: throw IllegalStateException("Wiktionary tidak mengembalikan entri untuk '$word'")
        var totalDefinitions = 0
        val meanings = chosen.map { entry ->
            val definitions = entry.definitions.orEmpty().mapNotNull { definition ->
                totalDefinitions++
                val text = stripHtml(definition.definition.orEmpty()).trim()
                if (text.isBlank()) null else AiDictionaryDefinition(definition = text, example = null)
            }.take(3)
            AiDictionaryMeaning(
                partOfSpeech = entry.partOfSpeech.orEmpty(),
                definitions = definitions,
                synonyms = emptyList(),
                antonyms = emptyList()
            )
        }.filter { it.definitions.isNotEmpty() }.take(4)
        if (meanings.isEmpty()) {
            throw IllegalStateException("Kata '$word' tidak punya definisi yang bisa ditampilkan")
        }
        val shownDefinitions = meanings.sumOf { it.definitions.size }
        return AiDictionaryResult(
            word = word,
            phonetic = null,
            audioUrl = null,
            meanings = meanings,
            source = "Wiktionary (en.wiktionary.org, CC BY-SA)",
            totalDefinitions = totalDefinitions,
            truncated = totalDefinitions > shownDefinitions,
            mock = false,
            quotaRemaining = null
        )
    }

    /** Lucuti tag HTML + dekode entitas umum dari definisi Wiktionary. */
    fun stripHtml(raw: String): String {
        var text = raw.replace(Regex("<[^>]*>"), "")
        for ((entity, replacement) in HTML_ENTITIES) {
            text = text.replace(entity, replacement)
        }
        return text.replace(Regex("\\s+"), " ")
    }

    private val HTML_ENTITIES = mapOf(
        "&amp;" to "&",
        "&lt;" to "<",
        "&gt;" to ">",
        "&quot;" to "\"",
        "&#39;" to "'",
        "&apos;" to "'",
        "&nbsp;" to " "
    )
}

@Serializable
private data class WiktionaryEntryDto(
    @SerialName("partOfSpeech") val partOfSpeech: String? = null,
    @SerialName("language") val language: String? = null,
    @SerialName("definitions") val definitions: List<WiktionaryDefinitionDto>? = null
)

@Serializable
private data class WiktionaryDefinitionDto(@SerialName("definition") val definition: String? = null)

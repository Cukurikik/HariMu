package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter kamus langsung Free Dictionary API (E-03, C-06/C-09) — fallback
 * kanonik CORE-14 bila gateway tidak terkonfigurasi atau mati. Memetakan
 * respons mentah ke skema v2 yang sama dengan gateway (definisi berisi
 * contoh, sinonim/antonim per makna, URL audio, penanda pemotongan) agar
 * UI tidak perlu membedakan sumber.
 *
 * Endpoint terverifikasi Fase 2 (200, "hello" 2.007 B, sinonim + phonetics,
 * 2026-12-01): `GET https://api.dictionaryapi.dev/api/v2/entries/{lang}/{word}`
 * Bentuk respons mentah diverifikasi ulang 2026-12-01 (sinonim/antonim
 * berada di level makna, bukan level definisi).
 */
class HttpDirectDictionaryApi(private val baseUrl: String = DEFAULT_BASE_URL) {

    suspend fun lookup(word: String, language: String = "en"): AiDictionaryResult {
        val query = word.trim()
        require(query.isNotEmpty()) { "Kata tidak boleh kosong" }
        val url = HarimuHttp.url(baseUrl, "api", "v2", "entries", language.trim(), query).toString()
        val body = HarimuHttp.getText(url, SERVICE, HttpProfile.TEXT)
        return DirectDictionaryJson.parse(body)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.dictionaryapi.dev"
        const val SERVICE = "Free Dictionary API"
        const val PROVIDER_ID = "free-dictionary-direct"
    }
}

/** Pemetaan JSON mentah Free Dictionary → [AiDictionaryResult] v2. */
object DirectDictionaryJson {

    fun parse(body: String): AiDictionaryResult {
        val entries = HarimuHttp.decode<List<FreeDictionaryEntryDto>>(
            body,
            HttpDirectDictionaryApi.SERVICE
        )
        val entry = entries.firstOrNull()
            ?: throw IllegalStateException("Kamus tidak mengembalikan entri")
        var totalDefinitions = 0
        val meanings = entry.meanings.orEmpty().map { meaning ->
            val definitions = meaning.definitions.orEmpty().mapNotNull { definition ->
                totalDefinitions++
                val text = definition.definition.orEmpty().trim()
                if (text.isBlank()) {
                    null
                } else {
                    AiDictionaryDefinition(
                        definition = text,
                        example = definition.example?.trim()?.ifBlank { null }
                    )
                }
            }.take(3)
            AiDictionaryMeaning(
                partOfSpeech = meaning.partOfSpeech.orEmpty(),
                definitions = definitions,
                synonyms = meaning.synonyms.orEmpty().take(10),
                antonyms = meaning.antonyms.orEmpty().take(10)
            )
        }.filter { it.definitions.isNotEmpty() }.take(4)
        if (meanings.isEmpty()) {
            throw IllegalStateException("Kata '${entry.word}' tidak punya definisi yang bisa ditampilkan")
        }
        val phonetic = entry.phonetic?.trim()?.ifBlank { null }
            ?: entry.phonetics.orEmpty().firstOrNull { !it.text.isNullOrBlank() }?.text?.trim()
        val audioUrl = entry.phonetics.orEmpty()
            .firstOrNull { !it.audio.isNullOrBlank() }?.audio?.trim()
        val shownDefinitions = meanings.sumOf { it.definitions.size }
        return AiDictionaryResult(
            word = entry.word.orEmpty().ifBlank { "" },
            phonetic = phonetic,
            audioUrl = audioUrl,
            meanings = meanings,
            source = "Free Dictionary API (data Wiktionary, CC BY-SA)",
            totalDefinitions = totalDefinitions,
            truncated = totalDefinitions > shownDefinitions,
            mock = false,
            quotaRemaining = null
        )
    }
}

@Serializable
private data class FreeDictionaryEntryDto(
    @SerialName("word") val word: String? = null,
    @SerialName("phonetic") val phonetic: String? = null,
    @SerialName("phonetics") val phonetics: List<FreeDictionaryPhoneticDto>? = null,
    @SerialName("meanings") val meanings: List<FreeDictionaryMeaningDto>? = null
)

@Serializable
private data class FreeDictionaryPhoneticDto(
    @SerialName("text") val text: String? = null,
    @SerialName("audio") val audio: String? = null
)

@Serializable
private data class FreeDictionaryMeaningDto(
    @SerialName("partOfSpeech") val partOfSpeech: String? = null,
    @SerialName("definitions") val definitions: List<FreeDictionaryDefinitionDto>? = null,
    @SerialName("synonyms") val synonyms: List<String>? = null,
    @SerialName("antonyms") val antonyms: List<String>? = null
)

@Serializable
private data class FreeDictionaryDefinitionDto(
    @SerialName("definition") val definition: String? = null,
    @SerialName("example") val example: String? = null,
    @SerialName("synonyms") val synonyms: List<String>? = null,
    @SerialName("antonyms") val antonyms: List<String>? = null
)

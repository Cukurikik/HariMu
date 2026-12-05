package com.harimu.app.core.ai

import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import kotlinx.serialization.SerialName
import kotlinx.serialization.Serializable

/**
 * Adapter cek tata bahasa langsung LanguageTool (G2-F, C-06) — fallback
 * kanonik CORE-29 bila gateway tidak terkonfigurasi atau mati. Memetakan
 * respons mentah `/v2/check` ke skema ternormalisasi yang sama dengan
 * gateway ([AiGrammarResult]) agar UI tidak perlu membedakan sumber.
 *
 * Endpoint terverifikasi live (G2-F, 2026-12-05, uji POST diizinkan K3):
 * `POST https://api.languagetool.org/v2/check` (form: `text`, `language`).
 * - en-US "This are a test. I has a book, and their is many mistake." → 200,
 *   5 match (THIS_NNS, PLURAL_VERB_AFTER_THIS, BASE_FORM, THEIR_IS,
 *   MANY_NN) — fixture respons ini dipakai test parser.
 * - language=`id` → 400 "'id' is not a language code known to LanguageTool"
 *   (Bahasa Indonesia TIDAK didukung — `id` tidak ditawarkan tool).
 * - teks 20.001 karakter → 413 (batas per request 20.000 — teks dipecah
 *   [GrammarCheckChunker.split] sebelum dikirim, seperti adapter gateway).
 * - language=`auto` pada teks Indonesia → 200 tetapi terdeteksi Esperanto
 *   (confidence 0,99) dengan match palsu — `auto` bukan default.
 *
 * Throttle per host sudah ada di `NetworkPolicy` (api.languagetool.org:
 * maks 20/menit) dan ditegakkan `HarimuHttp` lewat factory klien.
 */
class HttpDirectLanguageToolApi(private val baseUrl: String = DEFAULT_BASE_URL) : GrammarCheckApi {

    override suspend fun check(text: String, language: String): AiGrammarResult {
        val chunks = GrammarCheckChunker.split(text, GRAMMAR_MAX_TEXT_CHARS)
        if (chunks.size == 1) return checkOne(chunks[0].text, language)
        val results = chunks.map { chunk ->
            checkOne(chunk.text, language) to chunk.startOffset
        }
        return GrammarCheckChunker.merge(results)
    }

    private suspend fun checkOne(chunk: String, language: String): AiGrammarResult {
        val body = HarimuHttp.postForm(
            url = HarimuHttp.url(baseUrl, "v2", "check").toString(),
            formParams = mapOf("text" to chunk, "language" to language),
            service = SERVICE,
            profile = HttpProfile.TEXT
        )
        return DirectLanguageToolJson.parse(body)
    }

    companion object {
        const val DEFAULT_BASE_URL = "https://api.languagetool.org"
        const val SERVICE = "LanguageTool"
        const val PROVIDER_ID = "languagetool-direct"
    }
}

/** Pemetaan JSON mentah LanguageTool `/v2/check` → [AiGrammarResult]. */
object DirectLanguageToolJson {

    fun parse(body: String): AiGrammarResult {
        val response = HarimuHttp.decode<LanguageToolResponseDto>(
            body,
            HttpDirectLanguageToolApi.SERVICE
        )
        val matches = response.matches.orEmpty().map { match ->
            AiGrammarMatch(
                ruleId = match.rule?.id.orEmpty(),
                message = match.message.orEmpty(),
                shortMessage = match.shortMessage?.trim()?.ifBlank { null },
                replacements = match.replacements.orEmpty()
                    .mapNotNull { it.value?.trim() }
                    .filter { it.isNotBlank() }
                    .take(3),
                offset = match.offset ?: 0,
                length = match.length ?: 0,
                context = match.context?.text.orEmpty(),
                contextOffset = match.context?.offset ?: 0,
                sentence = match.sentence?.trim()?.ifBlank { null }
            )
        }
        val language = response.language
        return AiGrammarResult(
            language = AiGrammarLanguage(
                name = language?.name.orEmpty(),
                code = language?.code.orEmpty()
            ),
            detectedLanguage = language?.detectedLanguage?.takeIf {
                !it.name.isNullOrBlank() && !it.code.isNullOrBlank()
            }?.let {
                AiGrammarLanguage(
                    name = it.name.orEmpty(),
                    code = it.code.orEmpty(),
                    confidence = it.confidence
                )
            },
            matches = matches,
            totalMatches = matches.size,
            truncated = false,
            mock = false,
            quotaRemaining = null
        )
    }
}

@Serializable
private data class LanguageToolResponseDto(
    @SerialName("language") val language: LanguageToolLanguageDto? = null,
    @SerialName("matches") val matches: List<LanguageToolMatchDto>? = null
)

@Serializable
private data class LanguageToolLanguageDto(
    @SerialName("name") val name: String? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("detectedLanguage") val detectedLanguage: LanguageToolDetectedDto? = null
)

@Serializable
private data class LanguageToolDetectedDto(
    @SerialName("name") val name: String? = null,
    @SerialName("code") val code: String? = null,
    @SerialName("confidence") val confidence: Double? = null
)

@Serializable
private data class LanguageToolMatchDto(
    @SerialName("rule") val rule: LanguageToolRuleDto? = null,
    @SerialName("message") val message: String? = null,
    @SerialName("shortMessage") val shortMessage: String? = null,
    @SerialName("replacements") val replacements: List<LanguageToolReplacementDto>? = null,
    @SerialName("offset") val offset: Int? = null,
    @SerialName("length") val length: Int? = null,
    @SerialName("context") val context: LanguageToolContextDto? = null,
    @SerialName("sentence") val sentence: String? = null
)

@Serializable
private data class LanguageToolRuleDto(@SerialName("id") val id: String? = null)

@Serializable
private data class LanguageToolReplacementDto(@SerialName("value") val value: String? = null)

@Serializable
private data class LanguageToolContextDto(
    @SerialName("text") val text: String? = null,
    @SerialName("offset") val offset: Int? = null
)

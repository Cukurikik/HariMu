package com.harimu.app

import com.harimu.app.core.ai.AiGrammarLanguage
import com.harimu.app.core.ai.AiGrammarMatch
import com.harimu.app.core.ai.AiGrammarResult
import com.harimu.app.core.ai.DirectLanguageToolJson
import com.harimu.app.core.ai.GRAMMAR_DEFAULT_LANGUAGE
import com.harimu.app.core.ai.GRAMMAR_SUPPORTED_LANGUAGES
import com.harimu.app.core.ai.GrammarCheckChunker
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser + chunker cek tata bahasa (G2-F, S-8) dari fixture berbentuk
 * respons nyata provider — tanpa jaringan.
 *
 * Fixture utama diambil verbatim dari LanguageTool live (`POST /v2/check`
 * ke `api.languagetool.org`, teks "This are a test. I has a book, and
 * their is many mistake.", 2026-12-05): 5 match THIS_NNS,
 * PLURAL_VERB_AFTER_THIS, BASE_FORM, THEIR_IS, MANY_NN.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class GrammarCheckJsonTest {

    @Test
    fun directParserMapsRealLiveResponse() {
        val result = DirectLanguageToolJson.parse(LIVE_CHECK_EN_JSON)
        assertEquals(5, result.matches.size)
        assertEquals(5, result.totalMatches)
        assertFalse(result.mock)
        assertEquals("English (US)", result.language.name)
        assertEquals("en-US", result.language.code)
        assertEquals("en-US", result.detectedLanguage?.code)
        assertEquals(0.99, result.detectedLanguage?.confidence ?: 0.0, 0.001)

        assertEquals(
            listOf("THIS_NNS", "PLURAL_VERB_AFTER_THIS", "BASE_FORM", "THEIR_IS", "MANY_NN"),
            result.matches.map { it.ruleId }
        )
        assertEquals(listOf(0, 5, 19, 35, 44), result.matches.map { it.offset })
        assertEquals(
            listOf("These", "is", "have", "there", "many mistakes"),
            result.matches.map { it.replacements.firstOrNull() }
        )
        // shortMessage kosong ("") pada BASE_FORM dipetakan ke null.
        assertEquals("Grammatical problem: use ‘these’", result.matches[0].shortMessage)
        assertNull(result.matches[2].shortMessage)
        assertEquals("This are a test.", result.matches[0].sentence)
        assertEquals("I has a book, and their is many mistake.", result.matches[4].sentence)
        // Konteks punya offset sendiri (prefix "..." menggesernya 1).
        assertEquals(43, result.matches[4].contextOffset)
        assertEquals(12, result.matches[4].length)
        assertTrue(result.matches[0].message.contains("demonstrative pronoun"))
    }

    @Test
    fun directParserHandlesCleanText() {
        val body = """{"language":{"name":"English (US)","code":"en-US"},"matches":[]}"""
        val result = DirectLanguageToolJson.parse(body)
        assertEquals(0, result.matches.size)
        assertEquals(0, result.totalMatches)
        assertFalse(result.truncated)
        assertFalse(result.mock)
        assertEquals("en-US", result.language.code)
    }

    @Test
    fun directParserToleratesMissingFields() {
        val result = DirectLanguageToolJson.parse("{}")
        assertEquals(0, result.matches.size)
        assertEquals("", result.language.name)
        assertEquals("", result.language.code)
        assertNull(result.detectedLanguage)
    }

    @Test
    fun chunkerKeepsShortTextWhole() {
        val chunks = GrammarCheckChunker.split("This are a test.", 20_000)
        assertEquals(1, chunks.size)
        assertEquals("This are a test.", chunks[0].text)
        assertEquals(0, chunks[0].startOffset)
    }

    @Test
    fun chunkerSplitsAtSentenceBoundaryAndPreservesText() {
        val text = "First sentence here. Second sentence here! Third one? Fourth line.\nFifth line."
        val chunks = GrammarCheckChunker.split(text, 30)
        assertTrue("Harus terpecah jadi beberapa chunk", chunks.size > 1)
        // Gabungan chunk = teks asli persis (offset tidak pernah diubah).
        assertEquals(text, chunks.joinToString("") { it.text })
        chunks.forEachIndexed { index, chunk ->
            assertEquals(text.indexOf(chunk.text, chunk.startOffset), chunk.startOffset)
            assertTrue("Chunk $index tidak boleh kosong", chunk.text.isNotEmpty())
            assertTrue("Chunk $index melebihi batas", chunk.text.length <= 30)
        }
        // Chunk pertama berakhir tepat setelah titik kalimat pertama.
        assertEquals("First sentence here.", chunks[0].text)
    }

    @Test
    fun chunkerHardSplitsSingleLongSentence() {
        val text = "a".repeat(50)
        val chunks = GrammarCheckChunker.split(text, 20)
        assertEquals(3, chunks.size)
        assertEquals(text, chunks.joinToString("") { it.text })
        assertEquals(listOf(0, 20, 40), chunks.map { it.startOffset })
    }

    @Test
    fun chunkerMergeCorrectsOffsets() {
        val first = AiGrammarResult(
            language = AiGrammarLanguage("English (US)", "en-US"),
            detectedLanguage = null,
            matches = listOf(
                AiGrammarMatch(
                    ruleId = "THIS_NNS",
                    message = "m1",
                    shortMessage = null,
                    replacements = listOf("These"),
                    offset = 0,
                    length = 4,
                    context = "This are.",
                    contextOffset = 0,
                    sentence = "This are."
                )
            ),
            totalMatches = 1,
            truncated = false,
            mock = false,
            quotaRemaining = 4
        )
        val second = AiGrammarResult(
            language = AiGrammarLanguage("English (US)", "en-US"),
            detectedLanguage = null,
            matches = listOf(
                AiGrammarMatch(
                    ruleId = "BASE_FORM",
                    message = "m2",
                    shortMessage = null,
                    replacements = listOf("have"),
                    offset = 3,
                    length = 3,
                    context = "I has.",
                    contextOffset = 0,
                    sentence = "I has."
                )
            ),
            totalMatches = 1,
            truncated = true,
            mock = false,
            quotaRemaining = 3
        )
        val merged = GrammarCheckChunker.merge(listOf(first to 0, second to 100))
        assertEquals(2, merged.matches.size)
        assertEquals(0, merged.matches[0].offset)
        assertEquals(103, merged.matches[1].offset)
        assertEquals(2, merged.totalMatches)
        assertTrue(merged.truncated)
        assertFalse(merged.mock)
        assertEquals(3, merged.quotaRemaining)
    }

    @Test
    fun supportedLanguagesExcludeIndonesianAndDefaultIsExplicitEnglish() {
        assertEquals("en-US", GRAMMAR_DEFAULT_LANGUAGE)
        assertTrue(GRAMMAR_SUPPORTED_LANGUAGES.contains("en-US"))
        assertTrue(GRAMMAR_SUPPORTED_LANGUAGES.contains("auto"))
        assertFalse(
            "Bahasa Indonesia tidak didukung provider (400 live, 2026-12-05)",
            GRAMMAR_SUPPORTED_LANGUAGES.contains("id")
        )
    }

    companion object {
        // Respons mentah LanguageTool live — verbatim, 2026-12-05.
        private const val LIVE_CHECK_EN_JSON = """{"software":{"name":"LanguageTool","version":"6.9-SNAPSHOT","buil""" +
            """dDate":"2026-09-01 15:16:00 +0000","apiVersion":1,"premium":true,"premiumHint":"You might be mi""" +
            """ssing errors only the Premium version can find. Contact us at support<at>languagetoolplus.com."""" +
            ""","status":""},"warnings":{"incompleteResults":false},"language":{"name":"English (US)","code":"""" +
            """en-US","detectedLanguage":{"name":"English (US)","code":"en-US","confidence":0.99,"source":"fas""" +
            """ttext"}},"matches":[{"message":"The singular demonstrative pronoun ‘this’ does not agree with t""" +
            """he plural verb ‘are’. Did you mean “these”?","shortMessage":"Grammatical problem: use ‘these’",""" +
            """"replacements":[{"value":"These"}],"offset":0,"length":4,"context":{"text":"This are a test. I """ +
            """has a book, and their is ...","offset":0,"length":4},"sentence":"This are a test.","type":{"typ""" +
            """eName":"Other"},"rule":{"id":"THIS_NNS","subId":"5","sourceFile":"grammar.xml","description":"'""" +
            """this' vs. 'these'","issueType":"grammar","category":{"id":"GRAMMAR","name":"Grammar"},"isPremiu""" +
            """m":false,"confidence":0.64},"ignoreForIncompleteSentence":false,"contextForSureMatch":1},{"mess""" +
            """age":"The verb ‘are’ is plural. Did you mean: “is”? Did you use a verb instead of a noun?","sho""" +
            """rtMessage":"Grammar error","replacements":[{"value":"is"}],"offset":5,"length":3,"context":{"te""" +
            """xt":"This are a test. I has a book, and their is many...","offset":5,"length":3},"sentence":"Th""" +
            """is are a test.","type":{"typeName":"Other"},"rule":{"id":"PLURAL_VERB_AFTER_THIS","subId":"2","""" +
            """sourceFile":"grammar.xml","description":"Plural verb after 'this' or 'that'","issueType":"gramm""" +
            """ar","category":{"id":"GRAMMAR","name":"Grammar"},"isPremium":false,"confidence":0.58},"ignoreFo""" +
            """rIncompleteSentence":true,"contextForSureMatch":-1},{"message":"Possible agreement error — use """ +
            """the base form here.","shortMessage":"","replacements":[{"value":"have"}],"offset":19,"length":3""" +
            ""","context":{"text":"This are a test. I has a book, and their is many mistake.","offset":19,"len""" +
            """gth":3},"sentence":"I has a book, and their is many mistake.","type":{"typeName":"Other"},"rule""" +
            """":{"id":"BASE_FORM","subId":"2","sourceFile":"grammar.xml","description":"base form after I/you""" +
            """/we/they","issueType":"grammar","urls":[{"value":"https://languagetool.org/insights/post/gramma""" +
            """r-subject-verb-agreement/#1-singular-subjects-must-go-with-singular-verbs-and-plural-subjects-w""" +
            """ith-plural-verbs"}],"category":{"id":"GRAMMAR","name":"Grammar"},"isPremium":false,"confidence"""" +
            """:0.57},"ignoreForIncompleteSentence":true,"contextForSureMatch":4},{"message":"Did you mean “th""" +
            """ere”?","shortMessage":"Possible typo","replacements":[{"value":"there","shortDescription":"as i""" +
            """n 'Is there an answer?'"}],"offset":35,"length":5,"context":{"text":"This are a test. I has a b""" +
            """ook, and their is many mistake.","offset":35,"length":5},"sentence":"I has a book, and their is""" +
            """ many mistake.","type":{"typeName":"Other"},"rule":{"id":"THEIR_IS","subId":"1","sourceFile":"g""" +
            """rammar.xml","description":"their/they're (there) is/are","issueType":"misspelling","urls":[{"va""" +
            """lue":"https://languagetool.org/insights/post/there-their-theyre/"}],"category":{"id":"CONFUSED_""" +
            """WORDS","name":"Commonly Confused Words"},"isPremium":false,"confidence":0.61},"ignoreForIncompl""" +
            """eteSentence":true,"contextForSureMatch":4},{"message":"Possible agreement error. The noun ‘mist""" +
            """ake’ seems to be countable; consider using: “many mistakes”.","shortMessage":"Grammatical probl""" +
            """em","replacements":[{"value":"many mistakes"}],"offset":44,"length":12,"context":{"text":"... a""" +
            """re a test. I has a book, and their is many mistake.","offset":43,"length":12},"sentence":"I has""" +
            """ a book, and their is many mistake.","type":{"typeName":"Other"},"rule":{"id":"MANY_NN","subId"""" +
            """:"1","sourceFile":"grammar.xml","description":"Possible agreement error: 'many/several/few' + s""" +
            """ingular countable noun","issueType":"grammar","urls":[{"value":"https://languagetool.org/insigh""" +
            """ts/post/word-choice-many-vs-much/"}],"category":{"id":"GRAMMAR","name":"Grammar"},"isPremium":f""" +
            """alse,"confidence":0.61},"ignoreForIncompleteSentence":true,"contextForSureMatch":17}],"sentence""" +
            """Ranges":[[0,16],[17,57]],"extendedSentenceRanges":[{"from":0,"to":16,"detectedLanguages":[{"lan""" +
            """guage":"en","rate":1.0}]},{"from":17,"to":57,"detectedLanguages":[{"language":"en","rate":1.0}]""" +
            """}]}"""
    }
}

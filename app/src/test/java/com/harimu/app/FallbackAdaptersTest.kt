package com.harimu.app

import com.harimu.app.core.ai.CurrencyApiDirectJson
import com.harimu.app.core.ai.DirectDictionaryJson
import com.harimu.app.core.ai.FrankfurterDirectJson
import com.harimu.app.core.ai.WiktionaryDirectJson
import com.harimu.app.core.nusantara.QuranCloudJson
import com.harimu.app.core.nusantara.QuranEditionsJson
import com.harimu.app.core.nusantara.QuranFirebaseJson
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test parser adapter fallback E-01/E-03 dari fixture berbentuk respons
 * nyata provider (Fase 2 + verifikasi langsung Agen 7B). Tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class FallbackAdaptersTest {

    @Test
    fun frankfurterParsesRealLatestResponse() {
        val body = """{"amount":1.0,"base":"EUR","date":"2026-12-01","rates":{"USD":1.0894}}"""
        val result = FrankfurterDirectJson.parse(body, "EUR")
        assertEquals("EUR", result.base)
        assertEquals("2026-12-01", result.date)
        assertEquals(1.0894, result.rates["USD"]!!, 0.0001)
        assertFalse(result.mock)
        assertEquals("Frankfurter langsung (api.frankfurter.dev)", result.source)
        assertEquals(null, result.quotaRemaining)
    }

    @Test
    fun frankfurterFallsBackToRequestedBaseWhenMissing() {
        val body = """{"date":"2026-12-01","rates":{"EUR":0.918}}"""
        val result = FrankfurterDirectJson.parse(body, "USD")
        assertEquals("USD", result.base)
        assertEquals(0.918, result.rates["EUR"]!!, 0.001)
    }

    @Test
    fun directDictionaryMapsMeaningLevelSynonymsAndAudio() {
        val body = """
            [{"word":"hello","phonetic":"həˈləʊ",
              "phonetics":[{"text":"həˈləʊ","audio":"https://api.dictionaryapi.dev/media/pronunciations/en/hello-au.mp3","sourceUrl":"https://commons.wikimedia.org/w/index.php?title=File:en-au-hello.ogg","license":{"name":"BY-SA 4.0","url":"https://creativecommons.org/licenses/by-sa/4.0"}}],
              "meanings":[
                {"partOfSpeech":"noun",
                 "definitions":[{"definition":"\"Hello!\" or an equivalent greeting.","synonyms":[],"antonyms":[],"example":"Hello, everyone."}],
                 "synonyms":["greeting","hello","hi"],"antonyms":[]},
                {"partOfSpeech":"verb",
                 "definitions":[{"definition":"To greet with \"hello\".","synonyms":[],"antonyms":[]}],
                 "synonyms":[],"antonyms":[]}],
              "license":{"name":"CC BY-SA 3.0","url":"https://creativecommons.org/licenses/by-sa/3.0"},
              "sourceUrls":["https://en.wiktionary.org/wiki/hello"]}]
        """.trimIndent()
        val result = DirectDictionaryJson.parse(body)
        assertEquals("hello", result.word)
        assertEquals("həˈləʊ", result.phonetic)
        assertEquals(
            "https://api.dictionaryapi.dev/media/pronunciations/en/hello-au.mp3",
            result.audioUrl
        )
        assertEquals(2, result.meanings.size)
        val noun = result.meanings[0]
        assertEquals("noun", noun.partOfSpeech)
        assertEquals("\"Hello!\" or an equivalent greeting.", noun.definitions[0].definition)
        assertEquals("Hello, everyone.", noun.definitions[0].example)
        assertEquals(listOf("greeting", "hello", "hi"), noun.synonyms)
        assertTrue(noun.antonyms.isEmpty())
        assertEquals("Free Dictionary API (data Wiktionary, CC BY-SA)", result.source)
        assertEquals(2, result.totalDefinitions)
        assertFalse(result.truncated)
        assertFalse(result.mock)
    }

    @Test
    fun directDictionaryTruncatesToThreeDefinitionsPerMeaning() {
        val definitions = (1..5).joinToString(",") { n ->
            """{"definition":"Definisi $n.","synonyms":[],"antonyms":[]}"""
        }
        val body = """
            [{"word":"test","phonetic":"test","phonetics":[],
              "meanings":[{"partOfSpeech":"noun","definitions":[$definitions],"synonyms":[],"antonyms":[]}],
              "license":{"name":"CC BY-SA 3.0","url":""},"sourceUrls":[]}]
        """.trimIndent()
        val result = DirectDictionaryJson.parse(body)
        assertEquals(3, result.meanings[0].definitions.size)
        assertEquals(5, result.totalDefinitions)
        assertTrue(result.truncated)
    }

    @Test
    fun directDictionaryEmptyMeaningsThrowsInsteadOfInventing() {
        var thrown: Throwable? = null
        try {
            DirectDictionaryJson.parse(
                """[{"word":"xyzzy","phonetic":"","phonetics":[],"meanings":[],"license":{},"sourceUrls":[]}]"""
            )
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is IllegalStateException)
    }

    @Test
    fun currencyApiParsesRealResponseForRequestedTargetsOnly() {
        val body = """{"date":"2026-11-30","usd":{"idr":16500.5,"eur":0.92,"jpy":150.25}}"""
        val result = CurrencyApiDirectJson.parse(body, "usd", listOf("idr", "eur"))
        assertEquals("USD", result.base)
        assertEquals("2026-11-30", result.date)
        assertEquals(16500.5, result.rates["IDR"]!!, 0.001)
        assertEquals(0.92, result.rates["EUR"]!!, 0.0001)
        assertFalse(result.rates.containsKey("JPY"))
        assertFalse(result.mock)
        assertEquals("Currency-api langsung (cdn.jsdelivr.net)", result.source)
    }

    @Test
    fun currencyApiMissingTargetThrowsInsteadOfInventing() {
        var thrown: Throwable? = null
        try {
            CurrencyApiDirectJson.parse(
                """{"date":"2026-11-30","usd":{"eur":0.92}}""",
                "usd",
                listOf("idr")
            )
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is IllegalStateException)
    }

    @Test
    fun wiktionaryParsesRealResponseStrippingHtml() {
        val body = """
            {"en":[{"partOfSpeech":"Interjection","language":"English",
              "definitions":[{"definition":"<span class=\"use-with-mention\">A <a href=\"/wiki/greeting\">greeting</a> said when meeting someone.</span>"}]}]}
        """.trimIndent()
        val result = WiktionaryDirectJson.parse(body, "hello", "en")
        assertEquals("hello", result.word)
        assertEquals(null, result.phonetic)
        assertEquals(null, result.audioUrl)
        assertEquals(1, result.meanings.size)
        assertEquals("Interjection", result.meanings[0].partOfSpeech)
        assertEquals("A greeting said when meeting someone.", result.meanings[0].definitions[0].definition)
        assertEquals("Wiktionary (en.wiktionary.org, CC BY-SA)", result.source)
        assertFalse(result.truncated)
        assertFalse(result.mock)
    }

    @Test
    fun wiktionaryPrefersRequestedLanguageEntry() {
        val body = """
            {"en":[{"partOfSpeech":"Noun","language":"English",
              "definitions":[{"definition":"English sense."}]}],
             "id":[{"partOfSpeech":"Nomina","language":"Indonesian",
              "definitions":[{"definition":"Makna bahasa Indonesia."}]}]}
        """.trimIndent()
        val result = WiktionaryDirectJson.parse(body, "selamat", "id")
        assertEquals("Nomina", result.meanings[0].partOfSpeech)
        assertEquals("Makna bahasa Indonesia.", result.meanings[0].definitions[0].definition)
    }

    @Test
    fun quranCloudParsesMultiEditionResponse() {
        val body = """
            {"code":200,"status":"OK","data":[
              {"edition":{"identifier":"quran-uthmani"},"ayahs":[
                {"number":1,"text":"﻿بِسْمِ ٱللَّهِ","numberInSurah":1},
                {"number":2,"text":"ٱلْحَمْدُ لِلَّهِ","numberInSurah":2}]},
              {"edition":{"identifier":"id.indonesian"},"ayahs":[
                {"number":1,"text":"Dengan menyebut nama Allah.","numberInSurah":1},
                {"number":2,"text":"Segala puji bagi Allah.","numberInSurah":2}]},
              {"edition":{"identifier":"en.sahih"},"ayahs":[
                {"number":1,"text":"In the name of Allah.","numberInSurah":1},
                {"number":2,"text":"All praise is due to Allah.","numberInSurah":2}]}]}
        """.trimIndent()
        val detail = QuranCloudJson.parseSurah(body, 1)
        assertEquals(1, detail.surah.number)
        assertEquals("Al-Fatihah", detail.surah.name)
        assertEquals("Pembukaan", detail.surah.translationId)
        assertEquals(2, detail.verses.size)
        val first = detail.verses[0]
        assertFalse(first.arabic.startsWith("﻿"))
        assertEquals("بِسْمِ ٱللَّهِ", first.arabic)
        assertEquals("Dengan menyebut nama Allah.", first.translationId)
        assertEquals("In the name of Allah.", first.translationEn)
        assertEquals("", first.latin)
        assertEquals("", first.audioUrl)
    }

    @Test
    fun quranCloudRejectsSilentlySubstitutedEdition() {
        // Perilaku nyata API: edisi tak dikenal diganti diam-diam dengan
        // edisi Arab lain — adapter harus gagal, bukan menampilkan Arab
        // sebagai terjemahan Inggris.
        val body = """
            {"code":200,"status":"OK","data":[
              {"edition":{"identifier":"quran-uthmani"},"ayahs":[
                {"number":1,"text":"بِسْمِ ٱللَّهِ","numberInSurah":1}]},
              {"edition":{"identifier":"id.indonesian"},"ayahs":[
                {"number":1,"text":"Dengan menyebut nama Allah.","numberInSurah":1}]},
              {"edition":{"identifier":"quran-uthmani-quran-academy"},"ayahs":[
                {"number":1,"text":"بِسۡمِ ٱللَّهِ","numberInSurah":1}]}]}
        """.trimIndent()
        var thrown: Throwable? = null
        try {
            QuranCloudJson.parseSurah(body, 1)
        } catch (error: Throwable) {
            thrown = error
        }
        assertTrue(thrown is IllegalStateException)
    }

    @Test
    fun quranFirebaseParsesRealListNormalizingTypes() {
        val body = """
            [{"nomor":"1","nama":"Al Fatihah","asma":"الفاتحة","arti":"Pembukaan","ayat":7,"type":"mekah"},
             {"nomor":"2","nama":"Al Baqarah","asma":"البقرة","arti":"Sapi Betina","ayat":286,"type":"madinah"}]
        """.trimIndent()
        val surahs = QuranFirebaseJson.parse(body)
        assertEquals(2, surahs.size)
        val first = surahs[0]
        assertEquals(1, first.number)
        assertEquals("الفاتحة", first.name)
        assertEquals("Pembukaan", first.translationId)
        assertEquals("Al Fatihah", first.translationEn)
        assertEquals(7, first.verseCount)
        assertEquals("Makkiyyah", first.revelationId)
        assertEquals("Madaniyyah", surahs[1].revelationId)
        assertEquals(286, surahs[1].verseCount)
    }

    @Test
    fun quranEditionsIndexParsesCuratedListOnly() {
        // Bentuk nyata editions.json: kunci garis bawah, `language` nama
        // penuh ("Indonesian"/"English"), `name` nama berkas (tanda hubung).
        val body = """
            {"ind_indonesianislam":{"name":"ind-indonesianislam","author":"Indonesian Islamic Affairs Ministry","language":"Indonesian"},
             "eng_abdelhaleem":{"name":"eng-abdelhaleem","author":"Abdel Haleem","language":"English"},
             "eng_abdullahyusufal":{"name":"eng-abdullahyusufal","author":"Abdullah Yusuf Ali","language":"English"},
             "ara_quranuthmanihaf":{"name":"ara-quranuthmanihaf","author":"King Fahd Complex","language":"Arabic"},
             "fra_hamidullah":{"name":"fra-hamidullah","author":"Hamidullah","language":"French"}}
        """.trimIndent()
        val editions = QuranEditionsJson.parse(body)
        // Hanya edisi kurasi yang lolos — Arab dan Prancis tidak masuk daftar.
        assertEquals(3, editions.size)
        val kemenag = editions[0]
        assertEquals("ind_indonesianislam", kemenag.id)
        assertEquals("ind-indonesianislam.json", kemenag.fileName)
        assertEquals("Indonesian Islamic Affairs Ministry", kemenag.author)
        assertEquals("id", kemenag.language)
        assertEquals("eng-abdelhaleem.json", editions[1].fileName)
        assertEquals("en", editions[1].language)
        assertEquals("eng_abdullahyusufal", editions[2].id)
    }
}

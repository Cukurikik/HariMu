package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolRegistry
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Pengunci A-02 (Gelombang 2-A, CORE-27): lirik via azharimm (primer) +
 * Lyrics.ovh (fallback E-12), atribusi H-08 di teks hasil, dan lirik TIDAK
 * PERNAH ditulis ke berkas output (`outputs` selalu kosong).
 *
 * HTTP dipalsukan lewat satu OkHttpClient yang diinjeksi ke [HarimuHttp]
 * (seam `setClientForTest` Fase 17) — tanpa jaringan nyata. Pola
 * `setConnectivityForTest(null)` + `resetForTest()` mengikuti
 * `GapWave1DictionaryAudioTest`. Tool tidak memakai AiClient maupun
 * SettingsRepository di sini (settings null → override kosong → semua
 * langkah rantai dicoba).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class LyricsToolTest {

    private lateinit var app: HariMuApp

    /** Respons search azharimm per tes (default: 2 hasil). */
    private var searchBody: String = SEARCH_TWO_RESULTS

    /** Status + bodi detail azharimm per tes (default: 200 + lirik nyata). */
    private var detailCode: Int = 200
    private var detailBody: String = DETAIL_JSON

    /** Status + bodi Lyrics.ovh per tes (default: 200 + lirik nyata). */
    private var ovhCode: Int = 200
    private var ovhBody: String = OVH_JSON

    /** URL yang benar-benar diminta klien palsu (untuk pengunci URL). */
    private val requestedUrls = mutableListOf<String>()

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        HarimuHttp.setConnectivityForTest(null)
    }

    @After
    fun tearDown() {
        HarimuHttp.resetForTest()
    }

    private fun fakeLyricsClient(): OkHttpClient = OkHttpClient.Builder().addInterceptor { chain ->
        val request = chain.request()
        val url = request.url.toString()
        requestedUrls += url
        fun ok(body: String): Response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(200)
            .message("OK")
            .body(body.toResponseBody("application/json".toMediaTypeOrNull()))
            .build()
        fun error(code: Int): Response = Response.Builder()
            .request(request)
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Error")
            .body("".toResponseBody(null))
            .build()
        when {
            url.contains("song-lyrics-api-azharimm.vercel.app/search") -> ok(searchBody)
            url.contains("song-lyrics-api-azharimm.vercel.app/lyrics/") ->
                if (detailCode == 200) ok(detailBody) else error(detailCode)
            url.contains("api.lyrics.ovh") ->
                if (ovhCode == 200) ok(ovhBody) else error(ovhCode)
            else -> error(404)
        }
    }.build()

    private fun runLyrics(query: String, params: Map<String, Any> = emptyMap()): ToolProgress.Done = runBlocking {
        HarimuHttp.setClientForTest(HttpProfile.TEXT, fakeLyricsClient())
        val tool = ToolRegistry.allTools.first { it.id == "CORE-27" }
        val ctx = ToolContext(appContext = app, storage = app.container.storage, isEnglish = false)
        val progress = tool.run(ctx, ToolInput(textInput = query, params = params)).toList()
        progress.filterIsInstance<ToolProgress.Done>().single()
    }

    @Test
    fun lyricsToolViaAzharimmRendersLyricsWithAttributionAndNoOutputFile() {
        val done = runLyrics("Kala Cinta Menggoda")
        val text = done.result.textOutput.orEmpty()

        assertTrue("Teks hasil harus memuat judul lagu", text.contains("Kala Cinta Menggoda"))
        assertTrue("Teks hasil harus memuat artis", text.contains("Chrisye"))
        assertTrue("Teks hasil harus memuat lirik", text.contains("Sejak jumpa kita pertama"))
        assertTrue("Atribusi H-08: baris sumber harus menyebut azharimm", text.contains("Sumber: azharimm"))
        assertTrue("Atribusi H-08: catatan hak cipta harus tampil", text.contains("jangan disebarluaskan"))
        assertTrue("Hasil search kedua harus didaftar sebagai lagu terkait", text.contains("Lagu terkait:"))
        assertTrue("Lagu terkait harus menyebut Anak Sekolah", text.contains("Anak Sekolah"))
        assertEquals("Ringkasan harus berupa judul — artis", "Kala Cinta Menggoda — Chrisye", done.result.summary)

        // H-08: lirik TIDAK PERNAH ditulis ke berkas output.
        assertTrue("CORE-27 tidak boleh menghasilkan berkas output apa pun", done.result.outputs.isEmpty())

        val detailUrl = requestedUrls.single { it.contains("/lyrics/") }
        assertTrue(
            "songId azharimm (dengan '+') harus utuh di URL detail",
            detailUrl.contains("-c-chrisye-kala+cinta+menggoda_20227653")
        )
        assertTrue(
            "URL search harus membawa kueri",
            requestedUrls.any { it.contains("/search?") && it.contains("q=") }
        )
    }

    @Test
    fun lyricsToolFallsBackToLyricsOvhWhenAzharimmDetailFails() {
        detailCode = 500
        // Bodi ovh palsu memakai lirik lagu yang sama (dari detail azharimm)
        // agar isi lirik konsisten dengan artis + judul yang diminta fallback.
        ovhBody = """{"lyrics":"Sejak jumpa kita pertama\nKulangsung jatuh cinta"}"""
        val done = runLyrics("Kala Cinta Menggoda")
        val text = done.result.textOutput.orEmpty()

        assertTrue("Fallback harus menampilkan lirik lagu yang dicari", text.contains("Sejak jumpa kita pertama"))
        assertTrue("Atribusi H-08: baris sumber harus menyebut Lyrics.ovh", text.contains("Sumber: Lyrics.ovh"))
        assertTrue("Teks hasil harus menandai jalur fallback", text.contains("lewat provider fallback"))
        assertEquals(
            "Ringkasan fallback harus berupa judul — artis dari hasil search",
            "Kala Cinta Menggoda — Chrisye",
            done.result.summary
        )
        assertTrue("Fallback pun tidak boleh menghasilkan berkas output", done.result.outputs.isEmpty())
        assertTrue(
            "Lyrics.ovh harus dipanggil dengan artis + judul dari hasil search",
            requestedUrls.any { it.contains("api.lyrics.ovh/v1/Chrisye/Kala%20Cinta%20Menggoda") }
        )
    }

    @Test
    fun lyricsToolFallsBackToLyricsOvhWhenSearchEmptyAndParamsGiven() {
        searchBody = """{"status":true,"data":[]}"""
        val done = runLyrics("Yellow", mapOf("artist" to "Coldplay", "title" to "Yellow"))
        val text = done.result.textOutput.orEmpty()

        assertTrue("Fallback langsung harus menampilkan lirik ovh", text.contains("Look at the stars"))
        assertTrue("Atribusi harus menyebut Lyrics.ovh", text.contains("Sumber: Lyrics.ovh"))
        assertTrue("Tidak boleh ada berkas output", done.result.outputs.isEmpty())
    }

    @Test
    fun lyricsToolFailsWithFriendlyMessageWhenNothingFound() {
        searchBody = """{"status":true,"data":[]}"""
        try {
            runLyrics("Lagu Yang Tidak Ada")
            fail("Pencarian kosong tanpa parameter fallback harus gagal")
        } catch (error: IllegalStateException) {
            assertTrue(
                "Pesan gagal harus ramah dan menyebut tidak ditemukan",
                error.message.orEmpty().contains("tidak ditemukan")
            )
        }
        // Search azharimm dipanggil, Lyrics.ovh TIDAK dipanggil (tidak ada
        // artis + judul untuk fallback).
        assertTrue(requestedUrls.any { it.contains("/search?") })
        assertTrue(requestedUrls.none { it.contains("api.lyrics.ovh") })
    }

    @Test
    fun lyricsToolSearchesAzharimmWithExactQueryParam() {
        runLyrics("Kala Cinta Menggoda")
        val searchUrl = requestedUrls.single { it.contains("/search?") }
        assertTrue("Kueri harus ter-encode di parameter q", searchUrl.contains("q=Kala%20Cinta%20Menggoda"))
    }

    companion object {
        // Respons search azharimm: hasil pertama = bodi nyata Fase 2 (probe
        // P03); hasil kedua SINTETIS (hanya untuk mengunci daftar "Lagu
        // terkait" — songId-nya dibuat-buat, bukan klaim respons nyata).
        private const val SEARCH_TWO_RESULTS = "{" +
            "\"status\":true,\"data\":[" +
            "{\"songId\":\"-c-chrisye-kala+cinta+menggoda_20227653\"," +
            "\"artist\":\"· Chrisye\",\"songTitle\":\"Kala Cinta Menggoda\"," +
            "\"songLyrics\":\"http://song-lyrics-api-azharimm.vercel.app/lyrics/" +
            "-c-chrisye-kala+cinta+menggoda_20227653\"}," +
            "{\"songId\":\"-c-chrisye-anak+sekolah_20227654\"," +
            "\"artist\":\"· Chrisye\",\"songTitle\":\"Anak Sekolah\"," +
            "\"songLyrics\":\"http://song-lyrics-api-azharimm.vercel.app/lyrics/-c-chrisye-anak+sekolah_20227654\"}" +
            "]}"

        // Respons detail azharimm: bodi nyata Fase 2 dipangkas ke dua baris
        // lirik pertama yang didokumentasikan.
        private const val DETAIL_JSON = "{" +
            "\"status\":true,\"data\":{\"artist\":\"Chrisye\"," +
            "\"songTitle\":\"Kala Cinta Menggoda\"," +
            "\"songLyrics\":\"Sejak jumpa kita pertama\\nKulangsung jatuh cinta\"," +
            "\"songLyricsArr\":[\"Sejak jumpa kita pertama\",\"Kulangsung jatuh cinta\"]}}"

        // Respons Lyrics.ovh: bodi nyata Fase 2 ("Yellow", 978 B) dipangkas
        // ke dua baris lirik pertama yang didokumentasikan.
        private const val OVH_JSON = "{\"lyrics\":\"Look at the stars\\nLook how they shine for you\"}"
    }
}

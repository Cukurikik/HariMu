package com.harimu.app

import android.content.Context
import android.media.MediaFormat
import android.media.MediaMetadataRetriever
import android.net.Uri
import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.ai.AiClient
import com.harimu.app.core.data.AppSettings
import com.harimu.app.core.data.SettingsRepository
import com.harimu.app.core.media.Id3Metadata
import com.harimu.app.core.media.Id3TagHelper
import com.harimu.app.core.network.HarimuHttp
import com.harimu.app.core.network.HttpProfile
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolRegistry
import java.io.File
import kotlinx.coroutines.flow.toList
import kotlinx.coroutines.runBlocking
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.After
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Before
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config
import org.robolectric.shadows.ShadowMediaExtractor
import org.robolectric.shadows.ShadowMediaMetadataRetriever
import org.robolectric.shadows.ShadowStatFs
import org.robolectric.shadows.util.DataSource

/**
 * Tool AUD-29 Cari Metadata Musik (G2-G, S-9) — jalur gateway + fallback
 * langsung, tanpa jaringan nyata. Pola FakeSettings + klien OkHttp palsu
 * yang sama mengikuti `GrammarToolTest`: klien itu diinjeksi ke [AiClient]
 * (seam konstruktor Fase 13) dan ke [HarimuHttp] (seam `setClientForTest`
 * Fase 17). Berkas mp3 masukan adalah dummy 1 KB (bukan mp3 valid) +
 * `registerShadowAudio` (pola `AudioForgeBatch1Test`) supaya
 * `MediaProbe` menganggapnya trek audio 269.208 ms — cukup untuk jalur
 * tulis ID3v2.3, yang tidak mem-parsing frame audio.
 *
 * Gateway 429 dipalsukan dengan body `{"code":"rate_limited",...,
 * "retryable":false}` supaya [AiClient] TIDAK me-retry dan rantai fallback
 * langsung ke iTunes.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class MusicToolTest {

    private class FakeSettings(context: Context) : SettingsRepository(context) {
        override suspend fun current(): AppSettings = AppSettings(aiGatewayUrl = "https://gateway.test")

        override suspend fun aiToken(): Pair<String, Long> = "fake-token" to (System.currentTimeMillis() / 1000 + 3600)

        override suspend fun aiInstallId(): String = "test-install-id"
    }

    private lateinit var app: HariMuApp
    private lateinit var settings: FakeSettings

    @Before
    fun setUp() {
        app = ApplicationProvider.getApplicationContext()
        settings = FakeSettings(app)
        HarimuHttp.setConnectivityForTest(null)
        ShadowStatFs.registerStats(
            app.container.storage.outputsDir.absolutePath,
            2 * 1024 * 1024,
            1024 * 1024,
            1024 * 1024
        )
    }

    @After
    fun tearDown() {
        HarimuHttp.resetForTest()
    }

    private fun fakeMusicClient(gatewayCode: Int, gatewayBody: String): OkHttpClient =
        OkHttpClient.Builder().addInterceptor { chain ->
            val request = chain.request()
            val url = request.url.toString()
            when {
                url.contains("/v1/music-search") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(gatewayCode)
                    .message(if (gatewayCode == 200) "OK" else "Too Many Requests")
                    .body(gatewayBody.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                url.startsWith("https://itunes.apple.com/search") -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(200)
                    .message("OK")
                    .body(DIRECT_JSON.toResponseBody("application/json".toMediaTypeOrNull()))
                    .build()
                else -> Response.Builder()
                    .request(request)
                    .protocol(Protocol.HTTP_1_1)
                    .code(404)
                    .message("Not Found")
                    .body("".toResponseBody(null))
                    .build()
            }
        }.build()

    private fun createDummyMp3(name: String = "yellow_test.mp3"): File =
        File(app.cacheDir, name).apply { writeBytes(ByteArray(1024)) }

    private fun registerShadowAudio(uri: Uri, durationMs: Long = 269_208L) {
        val ds = DataSource.toDataSource(app, uri)
        ShadowMediaMetadataRetriever.addMetadata(
            ds,
            MediaMetadataRetriever.METADATA_KEY_DURATION,
            durationMs.toString()
        )
        ShadowMediaMetadataRetriever.addMetadata(ds, MediaMetadataRetriever.METADATA_KEY_BITRATE, "192000")
        val fmt = MediaFormat.createAudioFormat("audio/mpeg", 44_100, 2).apply {
            setLong(MediaFormat.KEY_DURATION, durationMs * 1000L)
        }
        ShadowMediaExtractor.addTrack(ds, fmt, ByteArray(0))
    }

    private fun runMusicTool(
        inputFile: File,
        params: Map<String, Any> = mapOf("artist" to "Coldplay", "title" to "Yellow", "country" to "US"),
        gatewayCode: Int = 200,
        gatewayBody: String = GATEWAY_JSON
    ): ToolProgress.Done = runBlocking {
        settings.setAiUploadConsent(true)
        val uri = Uri.fromFile(inputFile)
        registerShadowAudio(uri)
        val fakeClient = fakeMusicClient(gatewayCode, gatewayBody)
        val aiClient = AiClient(settings, textClient = fakeClient)
        HarimuHttp.setClientForTest(HttpProfile.TEXT, fakeClient)

        val tool = ToolRegistry.allTools.first { it.id == "AUD-29" }
        val ctx = ToolContext(appContext = app, storage = app.container.storage, isEnglish = false, ai = aiClient)
        val input = ToolInput(uris = listOf(uri), params = params)
        val progress = tool.run(ctx, input).toList()
        progress.filterIsInstance<ToolProgress.Done>().single()
    }

    @Test
    fun musicToolTagsMp3ViaGateway() {
        val done = runMusicTool(createDummyMp3())
        assertEquals("Harus ada 2 keluaran (audio + ringkasan txt)", 2, done.result.outputs.size)

        val audio = done.result.outputs.firstOrNull { it.mimeType == "audio/mpeg" }
        assertNotNull("Keluaran audio harus ada", audio)
        assertTrue("Berkas audio keluaran harus ada di penyimpanan", audio!!.file.exists())
        assertTrue("Berkas audio keluaran tidak boleh kosong", audio.file.length() > 0)

        val tags = Id3TagHelper.readTags(audio.file)
        assertEquals("Yellow", tags.title)
        assertEquals("Coldplay", tags.artist)
        assertEquals("Parachutes", tags.album)
        assertEquals("2000", tags.year)
        assertEquals("Alternative", tags.genre)

        val textFile = done.result.outputs.firstOrNull { it.mimeType == "text/plain" }
        assertNotNull("Ringkasan txt harus ada", textFile)
        val text = textFile!!.file.readText()
        assertTrue("Ringkasan harus memuat judul", text.contains("Yellow"))
        assertTrue("Ringkasan harus memuat artis", text.contains("Coldplay"))
        assertTrue("Ringkasan harus menyebut sumber gateway", text.contains("Sumber: iTunes via gateway"))
        assertTrue("Ringkasan harus memuat skor kecocokan", text.contains("Skor kecocokan"))
        assertTrue("Ringkasan harus memuat catatan lisensi", text.contains("TIDAK dipakai"))
        assertTrue("Ringkasan harus menyebut judul+artis", done.result.summary.contains("Yellow — Coldplay"))
        assertTrue("Ringkasan harus menyebut album", done.result.summary.contains("Parachutes"))
    }

    @Test
    fun musicToolFallsBackToDirectWhenGatewayRateLimited() {
        val done = runMusicTool(
            createDummyMp3("yellow_direct.mp3"),
            gatewayCode = 429,
            gatewayBody = """{"code":"rate_limited","message":"Batas pemakaian tercapai","retryable":false}"""
        )
        val text = done.result.textOutput.orEmpty()
        assertTrue("Fallback harus menyebut iTunes langsung", text.contains("Sumber: iTunes langsung"))
        assertTrue("Fallback harus memuat judul dari respons langsung", text.contains("Yellow"))
        assertTrue("Ringkasan fallback harus menyebut iTunes langsung", done.result.summary.contains("iTunes langsung"))

        val audio = done.result.outputs.firstOrNull { it.mimeType == "audio/mpeg" }
        assertNotNull("Keluaran audio fallback harus ada", audio)
        assertEquals("Yellow", Id3TagHelper.readTags(audio!!.file).title)
    }

    @Test
    fun musicToolFailsWhenNoMatchFound() {
        try {
            runMusicTool(
                createDummyMp3("yellow_none.mp3"),
                gatewayBody = """{"term":"Coldplay Yellow","country":"US","tracks":[],""" +
                    """"totalResults":0,"truncated":false,"mock":false,"quotaRemaining":4}"""
            )
            fail("Tanpa kecocokan tool harus gagal")
        } catch (error: IllegalStateException) {
            assertTrue(
                "Pesan harus menjelaskan tidak ada kecocokan",
                error.message.orEmpty().contains("Tidak ditemukan kecocokan")
            )
        }
    }

    @Test
    fun musicToolFailsWhenNeitherArtistNorTitleGiven() {
        try {
            runMusicTool(
                createDummyMp3("yellow_blank.mp3"),
                params = mapOf("artist" to "", "title" to "", "album" to "", "country" to "US")
            )
            fail("Tanpa artis dan judul tool harus gagal sebelum jaringan")
        } catch (error: IllegalStateException) {
            assertTrue(
                "Pesan harus meminta artis atau judul",
                error.message.orEmpty().contains("Isi artis atau judul")
            )
        }
    }

    @Test
    fun musicToolUsesExistingTagsWhenParamsBlank() {
        val dummy = createDummyMp3("yellow_tagged.mp3")
        val tagged = File(app.cacheDir, "yellow_tagged_in.mp3")
        Id3TagHelper.writeId3v23Mp3(
            dummy,
            tagged,
            Id3Metadata(title = "Yellow", artist = "Coldplay", album = "", year = "", genre = "")
        )
        val done = runMusicTool(
            tagged,
            params = mapOf("artist" to "", "title" to "", "album" to "", "country" to "US")
        )
        val text = done.result.textOutput.orEmpty()
        assertTrue("Pencarian dari tag lama harus menemukan Yellow", text.contains("Yellow"))
        assertTrue("Pencarian dari tag lama harus menemukan Coldplay", text.contains("Coldplay"))
    }

    companion object {
        // Respons gateway kontrak G2-G (bentuk ternormalisasi AiMusicSearchResult).
        private const val GATEWAY_JSON = "{" +
            "\"term\":\"Coldplay Yellow\",\"country\":\"US\"," +
            "\"tracks\":[{" +
            "\"trackName\":\"Yellow\",\"artistName\":\"Coldplay\",\"collectionName\":\"Parachutes\"," +
            "\"genre\":\"Alternative\",\"releaseYear\":2000,\"trackNumber\":5,\"trackCount\":10," +
            "\"discNumber\":1,\"discCount\":1,\"durationMs\":269208," +
            "\"trackId\":1122782283,\"collectionId\":1122782080}]," +
            "\"totalResults\":1,\"truncated\":false,\"mock\":false,\"quotaRemaining\":4" +
            "}"

        // Respons mentah iTunes (bentuk /search) — 1 trek Yellow.
        private const val DIRECT_JSON = "{" +
            "\"resultCount\":1,\"results\":[{" +
            "\"trackName\":\"Yellow\",\"artistName\":\"Coldplay\",\"collectionName\":\"Parachutes\"," +
            "\"primaryGenreName\":\"Alternative\",\"releaseDate\":\"2000-06-26T07:00:00Z\"," +
            "\"trackNumber\":5,\"trackCount\":10,\"discNumber\":1,\"discCount\":1,\"trackTimeMillis\":269208," +
            "\"trackId\":1122782283,\"collectionId\":1122782080}]}"
    }
}

package com.harimu.app

import com.harimu.app.core.ai.AiMusicTrack
import com.harimu.app.core.ai.DirectItunesJson
import com.harimu.app.core.ai.MUSIC_DEFAULT_COUNTRY
import com.harimu.app.core.ai.MUSIC_MIN_SCORE
import com.harimu.app.core.ai.MusicMatchScorer
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Assert.fail
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Parser + penilai kecocokan pencarian metadata musik (G2-G, S-9) — tanpa
 * jaringan.
 *
 * Fixture utama direkonstruksi dari field live yang terverifikasi
 * (`GET /search?term=coldplay+yellow&media=music&entity=song&limit=3` ke
 * `itunes.apple.com`, 2026-12-06, via fetch peramban — egress langsung VM
 * mati saat itu): `resultCount: 3`; trek 1 Coldplay "Yellow", album
 * "Parachutes", genre "Alternative", releaseDate 2000-06-26, trek 5/10,
 * disk 1/1, 269.208 ms; trek 2 "Yellow (Live)", album "Live 2012",
 * 2012-11-19; trek 3 "Yellow", album "Yellow - Single", trek 1/3.
 * Hanya field yang nilainya terverifikasi yang ditulis di fixture; field
 * lain (harga, artworkUrl, previewUrl, artistId) sengaja TIDAK ditulis —
 * parser harus mengabaikannya (diuji terpisah dengan JSON sintetis).
 * ID trek/koleksi trek 1 sesuai yang tercatat di brief G2-G.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class MusicSearchJsonTest {

    @Test
    fun directParserMapsLiveFixture() {
        val result = DirectItunesJson.parse(LIVE_SEARCH_JSON, "coldplay yellow", "US")
        assertEquals(3, result.tracks.size)
        assertEquals(3, result.totalResults)
        assertFalse(result.truncated)
        assertFalse(result.mock)
        assertEquals("coldplay yellow", result.term)
        assertEquals("US", result.country)
        assertNull(result.quotaRemaining)

        val first = result.tracks[0]
        assertEquals("Yellow", first.trackName)
        assertEquals("Coldplay", first.artistName)
        assertEquals("Parachutes", first.collectionName)
        assertEquals("Alternative", first.genre)
        assertEquals(2000, first.releaseYear)
        assertEquals(5, first.trackNumber)
        assertEquals(10, first.trackCount)
        assertEquals(1, first.discNumber)
        assertEquals(1, first.discCount)
        assertEquals(269208L, first.durationMs)
        assertEquals(1122782283L, first.trackId)
        assertEquals(1122782080L, first.collectionId)

        assertEquals("Yellow (Live)", result.tracks[1].trackName)
        assertEquals("Live 2012", result.tracks[1].collectionName)
        assertEquals(2012, result.tracks[1].releaseYear)

        assertEquals("Yellow", result.tracks[2].trackName)
        assertEquals("Yellow - Single", result.tracks[2].collectionName)
        assertEquals(1, result.tracks[2].trackNumber)
        assertEquals(3, result.tracks[2].trackCount)
    }

    @Test
    fun directParserIgnoresArtworkAndPreviewFields() {
        // Field promosi Apple (artworkUrl/previewUrl) + field tak dikenal
        // harus diabaikan parser — tool hanya memakai metadata teks.
        val body = """{"resultCount":1,"results":[{""" +
            """"trackName":"Yellow","artistName":"Coldplay","collectionName":"Parachutes",""" +
            """"primaryGenreName":"Alternative","releaseDate":"2000-06-26T07:00:00Z",""" +
            """"trackNumber":5,"trackCount":10,"discNumber":1,"discCount":1,"trackTimeMillis":269208,""" +
            """"trackId":1122782283,"collectionId":1122782080,""" +
            """"artworkUrl100":"https://example.invalid/100x100.jpg",""" +
            """"previewUrl":"https://example.invalid/preview.m4a","trackPrice":1.29,"unknownField":"x"}]}"""
        val result = DirectItunesJson.parse(body, "yellow", "US")
        assertEquals(1, result.tracks.size)
        assertEquals("Yellow", result.tracks[0].trackName)
        assertEquals("Coldplay", result.tracks[0].artistName)
        assertEquals(2000, result.tracks[0].releaseYear)
    }

    @Test
    fun directParserHandlesEmptyResults() {
        val result = DirectItunesJson.parse("""{"resultCount":0,"results":[]}""", "zzqqxx", "US")
        assertEquals(0, result.tracks.size)
        assertEquals(0, result.totalResults)
        assertFalse(result.truncated)
        assertFalse(result.mock)
    }

    @Test
    fun directParserToleratesMissingFields() {
        val result = DirectItunesJson.parse("{}", "yellow", "US")
        assertEquals(0, result.tracks.size)
        assertEquals(0, result.totalResults)
    }

    @Test
    fun directParserRejectsInvalidJson() {
        try {
            DirectItunesJson.parse("bukan json", "yellow", "US")
            fail("JSON tidak valid harus ditolak")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
            assertEquals("iTunes", error.service)
        }
    }

    @Test
    fun scorerExactMatchScoresOne() {
        val track = yellowTrack()
        val score = MusicMatchScorer.scoreTrack(track, "Yellow", "Coldplay", 269208L)
        assertEquals(1.0, score, 0.001)
    }

    @Test
    fun scorerIgnoresLiveSuffixAndCase() {
        val track = yellowTrack()
        val score = MusicMatchScorer.scoreTrack(track, "yellow (live)", "COLDPLAY", null)
        assertTrue("Skor harus >= 0,9, got $score", score >= 0.9)
    }

    @Test
    fun scorerRejectsDifferentSong() {
        val track = yellowTrack()
        val best = MusicMatchScorer.pickBest(
            listOf(track),
            title = "Blue",
            artist = "Coldplay",
            durationMs = 269208L
        )
        assertNull("Lagu yang judulnya sama sekali berbeda tidak boleh lolos", best)
    }

    @Test
    fun scorerPicksStudioOverLiveWhenDurationMatches() {
        val live = yellowTrack().copy(
            trackName = "Yellow (Live)",
            durationMs = 300_000L,
            trackId = 999L
        )
        val unrelated = yellowTrack().copy(trackName = "Blue", trackId = 998L)
        val best = MusicMatchScorer.pickBest(
            listOf(unrelated, live, yellowTrack()),
            title = "Yellow",
            artist = "Coldplay",
            durationMs = 269208L
        )
        assertEquals("Versi studio harus menang (durasi cocok)", 1122782283L, best?.trackId)
    }

    @Test
    fun scorerRequiresTitle() {
        assertNull(MusicMatchScorer.pickBest(listOf(yellowTrack()), "", "Coldplay", null))
        assertNull(MusicMatchScorer.pickBest(listOf(yellowTrack()), "   ", "", null))
    }

    @Test
    fun scorerNeutralWithoutArtistOrDuration() {
        val track = yellowTrack()
        val score = MusicMatchScorer.scoreTrack(track, "Yellow", "", null)
        // 0,55*1 + 0,35*0,5 + 0,10*0,5 = 0,775 — di atas ambang 0,60.
        assertEquals(0.775, score, 0.001)
        assertTrue(score >= MUSIC_MIN_SCORE)
        assertEquals("Yellow", MusicMatchScorer.pickBest(listOf(track), "Yellow", "", null)?.trackName)
    }

    @Test
    fun normalizeStripsDiacriticsAndFeat() {
        assertEquals("beyonce", MusicMatchScorer.normalize("Beyoncé (feat. Jay-Z)"))
        assertEquals("yellow", MusicMatchScorer.normalize("Yellow (Remastered 2000)"))
        assertEquals(
            1.0,
            MusicMatchScorer.fieldSimilarity("Yellow feat. Someone", "Yellow"),
            0.001
        )
        assertEquals("US", MUSIC_DEFAULT_COUNTRY)
    }

    private fun yellowTrack() = AiMusicTrack(
        trackName = "Yellow",
        artistName = "Coldplay",
        collectionName = "Parachutes",
        genre = "Alternative",
        releaseYear = 2000,
        trackNumber = 5,
        trackCount = 10,
        discNumber = 1,
        discCount = 1,
        durationMs = 269208L,
        trackId = 1122782283L,
        collectionId = 1122782080L
    )

    companion object {
        // Fixture live (rekonstruksi dari field terverifikasi, 2026-12-06).
        private const val LIVE_SEARCH_JSON = """{"resultCount":3,"results":[""" +
            """{"trackName":"Yellow","artistName":"Coldplay","collectionName":"Parachutes",""" +
            """"primaryGenreName":"Alternative","releaseDate":"2000-06-26T07:00:00Z",""" +
            """"trackNumber":5,"trackCount":10,"discNumber":1,"discCount":1,"trackTimeMillis":269208,""" +
            """"trackId":1122782283,"collectionId":1122782080},""" +
            """{"trackName":"Yellow (Live)","artistName":"Coldplay","collectionName":"Live 2012",""" +
            """"releaseDate":"2012-11-19T08:00:00Z"},""" +
            """{"trackName":"Yellow","artistName":"Coldplay","collectionName":"Yellow - Single",""" +
            """"trackNumber":1,"trackCount":3}]}"""
    }
}

package com.harimu.app

import com.harimu.app.core.discovery.AzharimmLyricsJson
import com.harimu.app.core.discovery.FoodFactsJson
import com.harimu.app.core.discovery.JolpicaJson
import com.harimu.app.core.discovery.LyricsOvhJson
import com.harimu.app.core.discovery.OpenLigaDbJson
import com.harimu.app.core.discovery.RadioBrowserJson
import com.harimu.app.core.discovery.SunriseJson
import com.harimu.app.core.discovery.TriviaJson
import com.harimu.app.core.discovery.UsgsJson
import com.harimu.app.core.discovery.WikipediaJson
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolRegistry
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test parser adapter penemuan (Fase 7B) dari fixture berbentuk respons
 * nyata provider (bukti Fase 2 + verifikasi langsung Agen 7B). Tanpa
 * jaringan: parser dipisah agar dapat diuji dari teks.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class DiscoveryApiTest {

    // -- Wikipedia (A-01) ---------------------------------------------------

    @Test
    fun wikipediaSearchStripsHtmlFromSnippet() {
        val body = """
            {"batchcomplete":"","query":{"search":[
              {"ns":0,"title":"Jakarta","pageid":12345,"size":100000,"wordcount":10000,
               "snippet":"<span class=\"searchmatch\">Jakarta</span> adalah ibu kota &amp; kota terbesar Indonesia.",
               "timestamp":"2026-11-30T00:00:00Z"},
              {"ns":0,"title":"Jakarta (disambiguasi)","pageid":678,"size":1000,"wordcount":100,
               "snippet":"<span class=\"searchmatch\">Jakarta</span> dapat merujuk ke:","timestamp":"2026-11-30T00:00:00Z"}
            ]}}
        """.trimIndent()
        val results = WikipediaJson.parseSearch(body)
        assertEquals(2, results.size)
        assertEquals("Jakarta", results[0].title)
        assertEquals(12345L, results[0].pageId)
        assertEquals("Jakarta adalah ibu kota & kota terbesar Indonesia.", results[0].snippet)
        assertTrue(!results[0].snippet.contains("<"))
    }

    @Test
    fun wikipediaSearchEmptyQueryReturnsEmptyList() {
        val results = WikipediaJson.parseSearch("""{"batchcomplete":"","query":{"search":[]}}""")
        assertTrue(results.isEmpty())
    }

    @Test
    fun wikipediaSummaryParsesRestShape() {
        val body = """
            {"type":"standard","title":"Jakarta","displaytitle":"Jakarta",
             "description":"Ibu kota Indonesia",
             "extract":"Jakarta adalah ibu kota negara Indonesia.",
             "thumbnail":{"source":"https://upload.wikimedia.org/wikipedia/commons/thumb/jakarta.jpg","width":320,"height":200},
             "content_urls":{"desktop":{"page":"https://id.wikipedia.org/wiki/Jakarta"}}}
        """.trimIndent()
        val summary = WikipediaJson.parseSummary(body)
        assertEquals("Jakarta", summary.title)
        assertEquals("Jakarta adalah ibu kota negara Indonesia.", summary.extract)
        assertEquals("Ibu kota Indonesia", summary.description)
        assertTrue(summary.thumbnailUrl!!.startsWith("https://upload.wikimedia.org/"))
        assertEquals("https://id.wikipedia.org/wiki/Jakarta", summary.pageUrl)
    }

    @Test
    fun wikipediaSummaryEmptyExtractIsKeptNotInvented() {
        val body = """{"type":"standard","title":"Jakarta","extract":""}"""
        val summary = WikipediaJson.parseSummary(body)
        assertEquals("", summary.extract)
        assertNull(summary.description)
    }

    // -- Trivia (A-03) ------------------------------------------------------

    @Test
    fun triviaParsesUrl3986EncodedQuestions() {
        val body = """
            {"response_code":0,"results":[
              {"category":"General%20Knowledge","type":"multiple","difficulty":"easy",
               "question":"What%20is%20the%20capital%20of%20Indonesia%3F",
               "correct_answer":"Jakarta",
               "incorrect_answers":["Bandung","Surabaya","Medan"]},
              {"category":"Science%20%26%20Nature","type":"boolean","difficulty":"medium",
               "question":"Water%20boils%20at%20100%C2%B0C%20at%20sea%20level.",
               "correct_answer":"True","incorrect_answers":["False"]}
            ]}
        """.trimIndent()
        val questions = TriviaJson.parse(body)
        assertEquals(2, questions.size)
        assertEquals("What is the capital of Indonesia?", questions[0].question)
        assertEquals("Jakarta", questions[0].correctAnswer)
        assertEquals(listOf("Bandung", "Surabaya", "Medan"), questions[0].incorrectAnswers)
        assertEquals("Science & Nature", questions[1].category)
        assertEquals("boolean", questions[1].type)
        assertEquals("True", questions[1].correctAnswer)
    }

    @Test
    fun triviaResponseCode1MeansEmptyList() {
        val questions = TriviaJson.parse("""{"response_code":1,"results":[]}""")
        assertTrue(questions.isEmpty())
    }

    @Test
    fun triviaResponseCode5MapsToRateLimited() {
        var thrown: Throwable? = null
        try {
            TriviaJson.parse("""{"response_code":5,"results":[]}""")
        } catch (error: Throwable) {
            thrown = error
        }
        val http = thrown as HarimuHttpException
        assertEquals(ApiErrorKind.RATE_LIMITED, http.kind)
    }

    // -- Sunrise-Sunset (A-04) ----------------------------------------------

    @Test
    fun sunriseParsesIsoUtcAndConvertsToLocalTime() {
        val body = """
            {"results":{"sunrise":"2026-12-01T22:47:00+00:00","sunset":"2026-12-02T10:52:00+00:00",
             "solar_noon":"2026-12-02T04:49:30+00:00","day_length":43500,
             "civil_twilight_begin":"2026-12-01T22:25:00+00:00","civil_twilight_end":"2026-12-02T11:14:00+00:00",
             "nautical_twilight_begin":"2026-12-01T22:00:00+00:00","nautical_twilight_end":"2026-12-02T11:39:00+00:00",
             "astronomical_twilight_begin":"2026-12-01T21:35:00+00:00","astronomical_twilight_end":"2026-12-02T12:04:00+00:00"},
             "status":"OK"}
        """.trimIndent()
        val times = SunriseJson.parse(body)
        // Format "HH:mm" zona perangkat — yang diuji: ter-parse dan berupa jam.
        assertTrue(times.sunriseLocal.matches(Regex("\\d{2}:\\d{2}")))
        assertTrue(times.sunsetLocal.matches(Regex("\\d{2}:\\d{2}")))
        assertEquals(725L, times.dayLengthMinutes)
    }

    @Test
    fun sunriseNonOkStatusIsInvalidResponse() {
        var thrown: Throwable? = null
        try {
            SunriseJson.parse("""{"results":null,"status":"INVALID_REQUEST"}""")
        } catch (error: Throwable) {
            thrown = error
        }
        assertEquals(ApiErrorKind.INVALID_RESPONSE, (thrown as HarimuHttpException).kind)
    }

    // -- Open Food Facts (A-05) ----------------------------------------------

    @Test
    fun foodFactsParsesV3Product() {
        val body = """
            {"code":"8991001001110",
             "product":{"product_name":"Indomie Goreng","product_name_id":"Indomie Goreng",
              "brands":"Indofood","categories":"Makanan, Mie instan","nutriscore_grade":"d","nova_group":4,
              "nutriments":{"energy_kcal_100g":420.0,"proteins_100g":8.5,"carbohydrates_100g":60.0,
               "sugars_100g":3.0,"fat_100g":17.0,"saturated_fat_100g":8.0,"fiber_100g":2.5,"salt_100g":1.6},
              "ingredients_text_id":"Tepung terigu, minyak sawit, garam","allergens":"gluten",
              "image_url":"https://images.openfoodfacts.org/images/products/899/100/100/1110/front.jpg"},
             "status":1,"status_verbose":"product found"}
        """.trimIndent()
        val product = FoodFactsJson.parse("8991001001110", body)
        assertEquals("Indomie Goreng", product.name)
        assertEquals("Indofood", product.brands)
        assertEquals("D", product.nutriscoreGrade)
        assertEquals(4, product.novaGroup)
        assertEquals(420.0, product.energyKcal100g!!, 0.001)
        assertEquals("Tepung terigu, minyak sawit, garam", product.ingredientsText)
        assertEquals("gluten", product.allergens)
    }

    @Test
    fun foodFactsUnknownBarcodeIsNotFound() {
        var thrown: Throwable? = null
        try {
            FoodFactsJson.parse(
                "0000000000000",
                """{"code":"0000000000000","status":0,"status_verbose":"product not found"}"""
            )
        } catch (error: Throwable) {
            thrown = error
        }
        assertEquals(ApiErrorKind.NOT_FOUND, (thrown as HarimuHttpException).kind)
    }

    // -- USGS (A-06) ----------------------------------------------------------

    @Test
    fun usgsParsesGeoJsonFeatures() {
        val body = """
            {"type":"FeatureCollection","metadata":{"count":2},"features":[
              {"type":"Feature","id":"us7000xyz",
               "properties":{"mag":5.2,"place":"Selatan Jawa, Indonesia","time":1764547200000,
                "url":"https://earthquake.usgs.gov/earthquakes/eventpage/us7000xyz","tsunami":0,"alert":"green"},
               "geometry":{"type":"Point","coordinates":[110.5,-8.2,10.0]}},
              {"type":"Feature","id":"us7000abc",
               "properties":{"mag":6.1,"place":"Off the coast of Japan","time":1764540000000,
                "url":"https://earthquake.usgs.gov/earthquakes/eventpage/us7000abc","tsunami":1,"alert":"orange"},
               "geometry":{"type":"Point","coordinates":[142.0,38.5,25.0]}}
            ]}
        """.trimIndent()
        val quakes = UsgsJson.parse(body)
        assertEquals(2, quakes.size)
        assertEquals(5.2, quakes[0].magnitude!!, 0.001)
        assertEquals("Selatan Jawa, Indonesia", quakes[0].place)
        assertEquals(-8.2, quakes[0].latitude!!, 0.001)
        assertEquals(110.5, quakes[0].longitude!!, 0.001)
        assertEquals(10.0, quakes[0].depthKm!!, 0.001)
        assertEquals(false, quakes[0].tsunami)
        assertEquals(true, quakes[1].tsunami)
        assertEquals("orange", quakes[1].alert)
    }

    @Test
    fun usgsSkipsFeaturesWithoutPlaceOrTime() {
        val body = """
            {"type":"FeatureCollection","features":[
              {"type":"Feature","id":"x1","properties":{"mag":4.5,"place":"","time":0},
               "geometry":{"type":"Point","coordinates":[0.0,0.0,0.0]}},
              {"type":"Feature","id":"x2","properties":{"mag":4.5,"place":"Bali, Indonesia","time":1764547200000},
               "geometry":{"type":"Point","coordinates":[115.0,-8.5,5.0]}}
            ]}
        """.trimIndent()
        val quakes = UsgsJson.parse(body)
        assertEquals(1, quakes.size)
        assertEquals("x2", quakes[0].id)
    }

    // -- OpenLigaDB (A-07) --------------------------------------------------

    @Test
    fun openLigaDbParsesRealMatchday() {
        // Bentuk nyata api.openligadb.de/getmatchdata/bl1/2024/1 (2026-12-01).
        val body = """
            [{"matchID":1,"matchDateTime":"2024-08-24T15:30:00","leagueName":"Bundesliga",
              "leagueSeason":2024,"group":{"groupName":"1. Spieltag","groupOrderID":1},
              "team1":{"teamId":95,"teamName":"FC Augsburg","shortName":"Augsburg"},
              "team2":{"teamId":134,"teamName":"SV Werder Bremen","shortName":"Bremen"},
              "matchIsFinished":true,
              "matchResults":[
                {"resultName":"Halbzeitergebnis","pointsTeam1":2,"pointsTeam2":1,"resultOrderID":1},
                {"resultName":"Endergebnis","pointsTeam1":2,"pointsTeam2":2,"resultOrderID":2}]},
             {"matchID":2,"matchDateTime":"2024-08-25T17:30:00","leagueName":"Bundesliga",
              "leagueSeason":2024,"group":{"groupName":"1. Spieltag","groupOrderID":1},
              "team1":{"teamId":1,"teamName":"Borussia Dortmund","shortName":"Dortmund"},
              "team2":{"teamId":2,"teamName":"Eintracht Frankfurt","shortName":"Frankfurt"},
              "matchIsFinished":false,"matchResults":[]}]
        """.trimIndent()
        val matches = OpenLigaDbJson.parse(body)
        assertEquals(2, matches.size)
        val first = matches[0]
        assertEquals("FC Augsburg", first.homeTeam)
        assertEquals("SV Werder Bremen", first.awayTeam)
        // Skor akhir diambil dari "Endergebnis", bukan babak pertama.
        assertEquals(2, first.homeScore)
        assertEquals(2, first.awayScore)
        assertTrue(first.isFinished)
        assertEquals("1. Spieltag", first.groupName)
        assertEquals("Bundesliga", first.leagueName)
        val second = matches[1]
        assertEquals(null, second.homeScore)
        assertEquals(null, second.awayScore)
        assertFalse(second.isFinished)
    }

    // -- Jolpica (A-08) -----------------------------------------------------

    @Test
    fun jolpicaParsesSchedule() {
        // Bentuk nyata api.jolpi.ca/ergast/f1/2024.json (2026-12-01, 2 seri pertama).
        val body = """
            {"MRData":{"series":"f1","limit":"30","offset":"0","total":"24",
             "RaceTable":{"season":"2024","Races":[
              {"season":"2024","round":"1","raceName":"Bahrain Grand Prix",
               "Circuit":{"circuitId":"bahrain","circuitName":"Bahrain International Circuit",
                "Location":{"lat":"26.0325","long":"50.5106","locality":"Sakhir","country":"Bahrain"}},
               "date":"2024-03-02","time":"15:00:00Z"},
              {"season":"2024","round":"2","raceName":"Saudi Arabian Grand Prix",
               "Circuit":{"circuitId":"jeddah","circuitName":"Jeddah Corniche Circuit",
                "Location":{"lat":"21.6319","long":"39.1044","locality":"Jeddah","country":"Saudi Arabia"}},
               "date":"2024-03-09","time":"17:00:00Z"}]}}}
        """.trimIndent()
        val races = JolpicaJson.parseSchedule(body)
        assertEquals(2, races.size)
        assertEquals(1, races[0].round)
        assertEquals("Bahrain Grand Prix", races[0].raceName)
        assertEquals("2024-03-02", races[0].date)
        assertEquals("15:00:00Z", races[0].time)
        assertEquals("Bahrain International Circuit", races[0].circuitName)
        assertEquals("Sakhir", races[0].locality)
        assertEquals("Bahrain", races[0].country)
        assertEquals(2, races[1].round)
    }

    @Test
    fun jolpicaParsesResults() {
        // Bentuk nyata api.jolpi.ca/ergast/f1/2024/1/results.json (2026-12-01).
        val body = """
            {"MRData":{"series":"f1","limit":"30","offset":"0","total":"20",
             "RaceTable":{"season":"2024","round":"1","Races":[
              {"season":"2024","round":"1","raceName":"Bahrain Grand Prix",
               "Circuit":{"circuitId":"bahrain","circuitName":"Bahrain International Circuit",
                "Location":{"lat":"26.0325","long":"50.5106","locality":"Sakhir","country":"Bahrain"}},
               "date":"2024-03-02","time":"15:00:00Z",
               "Results":[
                {"number":"1","position":"1","positionText":"1","points":"26",
                 "Driver":{"driverId":"max_verstappen","code":"VER","givenName":"Max","familyName":"Verstappen"},
                 "Constructor":{"constructorId":"red_bull","name":"Red Bull"},
                 "grid":"1","laps":"57","status":"Finished"},
                {"number":"11","position":"2","positionText":"2","points":"18",
                 "Driver":{"driverId":"perez","code":"PER","givenName":"Sergio","familyName":"Pérez"},
                 "Constructor":{"constructorId":"red_bull","name":"Red Bull"},
                 "grid":"5","laps":"57","status":"Finished"}]}]}}}
        """.trimIndent()
        val (race, results) = JolpicaJson.parseResults(body)
        assertEquals("Bahrain Grand Prix", race.raceName)
        assertEquals(1, race.round)
        assertEquals(2, results.size)
        val winner = results[0]
        assertEquals("1", winner.position)
        assertEquals("Max Verstappen", winner.driverName)
        assertEquals("VER", winner.driverCode)
        assertEquals("Red Bull", winner.constructorName)
        assertEquals("1", winner.grid)
        assertEquals("57", winner.laps)
        assertEquals("Finished", winner.status)
        assertEquals("26", winner.points)
        assertEquals("Sergio Pérez", results[1].driverName)
    }

    @Test
    fun core22AndCore23AreRegistered() {
        listOf("CORE-22", "CORE-23").forEach { id ->
            val registered = ToolRegistry.findById(id)
            assertNotNull("$id must be registered", registered)
            val tool = requireNotNull(registered)
            assertFalse(tool.isStub)
            assertEquals(ToolGroup.CORE, tool.group)
            assertTrue("$id needs internet", tool.requiresNetwork)
            listOf(false, true).forEach { english ->
                assertTrue(tool.title(english).isNotBlank())
                assertTrue(tool.description(english).isNotBlank())
            }
        }
    }

    // -- Radio Browser (A-09) -----------------------------------------------

    @Test
    fun radioBrowserParsesRealTopVotedResponse() {
        // Bentuk nyata de1.api.radio-browser.info/json/stations/topvote/2 (2026-12-01).
        val body = """
            [{"stationuuid":"uuid-1","name":"Prambors FM","url":"http://stream.pramborsfm.com:8000/live",
              "url_resolved":"https://stream.pramborsfm.com/live","homepage":"https://www.pramborsfm.com",
              "favicon":"https://www.pramborsfm.com/favicon.ico","tags":"pop,indonesian",
              "country":"Indonesia","language":"Indonesian","votes":120,"bitrate":128,
              "codec":"MP3","clickcount":5000},
             {"stationuuid":"uuid-2","name":"Stasiun Rusak","url":"","url_resolved":"",
              "homepage":"","favicon":"","tags":"","country":"Indonesia","language":"",
              "votes":10,"bitrate":0,"codec":"","clickcount":0}]
        """.trimIndent()
        val stations = RadioBrowserJson.parse(body)
        // Stasiun tanpa url_resolved dilewati — tidak bisa diputar.
        assertEquals(1, stations.size)
        val station = stations[0]
        assertEquals("uuid-1", station.stationUuid)
        assertEquals("Prambors FM", station.name)
        assertEquals("https://stream.pramborsfm.com/live", station.streamUrl)
        assertEquals("https://www.pramborsfm.com", station.homepage)
        assertEquals("pop,indonesian", station.tags)
        assertEquals("Indonesia", station.country)
        assertEquals("Indonesian", station.language)
        assertEquals(120, station.votes)
        assertEquals(128, station.bitrate)
        assertEquals("MP3", station.codec)
        assertEquals(5000, station.clickCount)
    }

    @Test
    fun core24IsRegistered() {
        val registered = ToolRegistry.findById("CORE-24")
        assertNotNull("CORE-24 must be registered", registered)
        val tool = requireNotNull(registered)
        assertFalse(tool.isStub)
        assertEquals(ToolGroup.CORE, tool.group)
        assertTrue("CORE-24 needs internet", tool.requiresNetwork)
        listOf(false, true).forEach { english ->
            assertTrue(tool.title(english).isNotBlank())
            assertTrue(tool.description(english).isNotBlank())
        }
    }

    // -- Lirik Lagu (A-02, G2-A) ---------------------------------------------
    // Fixture = respons nyata Fase 2 (02-raw/, probe P03) yang dipangkas ke
    // baris-baris yang didokumentasikan — bukan karangan: search "Kala Cinta
    // Menggoda" mengembalikan songId + artist berawalan "· " + judul persis
    // seperti di bawah; detail mengembalikan dua baris lirik pertama persis
    // seperti di bawah; Lyrics.ovh "Yellow" mengembalikan dua baris pertama
    // persis seperti di bawah.

    @Test
    fun azharimmSearchParsesRealProbeBody() {
        val body = """
            {"status":true,"data":[
              {"songId":"-c-chrisye-kala+cinta+menggoda_20227653",
               "artist":"· Chrisye","songTitle":"Kala Cinta Menggoda",
               "songLyrics":"http://song-lyrics-api-azharimm.vercel.app/lyrics/-c-chrisye-kala+cinta+menggoda_20227653"}
            ]}
        """.trimIndent()
        val results = AzharimmLyricsJson.parseSearch(body)
        assertEquals(1, results.size)
        assertEquals("-c-chrisye-kala+cinta+menggoda_20227653", results[0].songId)
        assertEquals("· Chrisye", results[0].artist)
        assertEquals("Kala Cinta Menggoda", results[0].songTitle)
        assertTrue(results[0].lyricsUrl!!.startsWith("http://song-lyrics-api-azharimm.vercel.app/lyrics/"))
    }

    @Test
    fun azharimmSearchEmptyOrFailedStatusReturnsEmptyList() {
        assertTrue(AzharimmLyricsJson.parseSearch("""{"status":true,"data":[]}""").isEmpty())
        assertTrue(AzharimmLyricsJson.parseSearch("""{"status":false,"data":null}""").isEmpty())
    }

    @Test
    fun azharimmCleanArtistStripsLeadingMiddleDot() {
        assertEquals("Chrisye", AzharimmLyricsJson.cleanArtist("· Chrisye"))
        assertEquals("Chrisye", AzharimmLyricsJson.cleanArtist("Chrisye"))
        assertEquals("", AzharimmLyricsJson.cleanArtist("· "))
    }

    @Test
    fun azharimmDetailParsesRealProbeBody() {
        val body = """
            {"status":true,"data":{"artist":"Chrisye","songTitle":"Kala Cinta Menggoda",
             "songLyrics":"Sejak jumpa kita pertama\nKulangsung jatuh cinta",
             "songLyricsArr":["Sejak jumpa kita pertama","Kulangsung jatuh cinta"]}}
        """.trimIndent()
        val detail = AzharimmLyricsJson.parseLyrics(body)
        assertEquals("Chrisye", detail.artist)
        assertEquals("Kala Cinta Menggoda", detail.songTitle)
        assertTrue(detail.lyrics.contains("Sejak jumpa kita pertama"))
        assertTrue(detail.lyrics.contains("Kulangsung jatuh cinta"))
        assertEquals("azharimm", detail.source)
    }

    @Test
    fun azharimmDetailBlankLyricsThrowsInvalidResponse() {
        try {
            AzharimmLyricsJson.parseLyrics(
                """{"status":true,"data":{"artist":"X","songTitle":"Y","songLyrics":"  "}}"""
            )
            org.junit.Assert.fail("Lirik kosong harus melempar INVALID_RESPONSE")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun lyricsOvhParsesRealProbeBody() {
        val body = """{"lyrics":"Look at the stars\nLook how they shine for you"}"""
        val detail = LyricsOvhJson.parse(body, "Coldplay", "Yellow")
        assertEquals("Coldplay", detail.artist)
        assertEquals("Yellow", detail.songTitle)
        assertTrue(detail.lyrics.contains("Look at the stars"))
        assertTrue(detail.lyrics.contains("Look how they shine for you"))
        assertEquals("Lyrics.ovh", detail.source)
    }

    @Test
    fun lyricsOvhBlankLyricsThrowsInvalidResponse() {
        try {
            LyricsOvhJson.parse("""{"error":"No lyrics found"}""", "Coldplay", "Yellow")
            org.junit.Assert.fail("Lirik kosong harus melempar INVALID_RESPONSE")
        } catch (error: HarimuHttpException) {
            assertEquals(ApiErrorKind.INVALID_RESPONSE, error.kind)
        }
    }

    @Test
    fun core27IsRegistered() {
        val registered = ToolRegistry.findById("CORE-27")
        assertNotNull("CORE-27 must be registered", registered)
        val tool = requireNotNull(registered)
        assertFalse(tool.isStub)
        assertEquals(ToolGroup.CORE, tool.group)
        assertTrue("CORE-27 needs internet", tool.requiresNetwork)
        // S-6: kueri lirik dikirim ke provider luar — wajib consent + destinasi jujur.
        assertTrue("CORE-27 mengirim data pengguna — wajib consent", tool.requiresUploadConsent)
        assertEquals(
            "song-lyrics-api-azharimm.vercel.app",
            tool.consentDestination
        )
        listOf(false, true).forEach { english ->
            assertTrue(tool.title(english).isNotBlank())
            assertTrue(tool.description(english).isNotBlank())
        }
    }
}

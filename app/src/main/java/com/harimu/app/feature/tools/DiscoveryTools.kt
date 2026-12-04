package com.harimu.app.feature.tools

import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Article
import androidx.compose.material.icons.filled.EmojiObjects
import androidx.compose.material.icons.filled.Fastfood
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material.icons.filled.Public
import androidx.compose.material.icons.filled.Quiz
import androidx.compose.material.icons.filled.Radio
import androidx.compose.material.icons.filled.Speed
import androidx.compose.material.icons.filled.SportsSoccer
import androidx.compose.material.icons.filled.WbSunny
import com.harimu.app.core.discovery.AzharimmLyricsJson
import com.harimu.app.core.discovery.FoodProduct
import com.harimu.app.core.discovery.HttpAzharimmLyricsApi
import com.harimu.app.core.discovery.HttpFoodFactsApi
import com.harimu.app.core.discovery.HttpInspirationApi
import com.harimu.app.core.discovery.HttpJolpicaApi
import com.harimu.app.core.discovery.HttpLyricsOvhApi
import com.harimu.app.core.discovery.HttpOpenLigaDbApi
import com.harimu.app.core.discovery.HttpSunriseApi
import com.harimu.app.core.discovery.HttpUsgsApi
import com.harimu.app.core.discovery.HttpWikipediaApi
import com.harimu.app.core.discovery.InspirationKind
import com.harimu.app.core.discovery.LyricsDetail
import com.harimu.app.core.discovery.LyricsSearchResult
import com.harimu.app.core.network.ApiErrorKind
import com.harimu.app.core.network.FallbackStep
import com.harimu.app.core.network.HarimuHttpException
import com.harimu.app.core.network.ProviderChain
import com.harimu.app.core.network.userMessage
import com.harimu.app.core.toolapi.DedicatedScreenRoute
import com.harimu.app.core.toolapi.InputSpec
import com.harimu.app.core.toolapi.Tool
import com.harimu.app.core.toolapi.ToolContext
import com.harimu.app.core.toolapi.ToolGroup
import com.harimu.app.core.toolapi.ToolInput
import com.harimu.app.core.toolapi.ToolOutputFile
import com.harimu.app.core.toolapi.ToolParam
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.core.toolapi.ToolResult
import java.text.SimpleDateFormat
import java.time.LocalDate
import java.util.Date
import java.util.Locale
import kotlinx.coroutines.CancellationException
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flow
import kotlinx.coroutines.flow.flowOn

/**
 * Tool penemuan (Gelombang 1, Fase 7B; A-07/A-08/A-09 Fase 7C; A-02 Fase G2-A):
 * CORE-17..24 + CORE-27 + NUS-13.
 *
 * Semua tool memakai provider tanpa kunci yang VERIFIED Fase 2; tidak ada
 * secret di APK (H-02). Setiap hasil membawa penanda sumber provider (G-03)
 * dan atribusi lisensi bila diwajibkan (H-07). Tidak ada hasil karangan:
 * provider kosong → pesan "tidak ditemukan"; provider error → pesan error
 * yang bisa dibaca + retry lewat ToolScreen (G-07).
 *
 * I-04 (debounce): tool biasa di sini disubmit lewat tombol (bukan live
 * search), jadi debounce tidak relevan — tidak ada request per ketikan.
 * I-07: tidak ada dependency baru.
 */
fun discoveryTools(): List<Tool> = listOf(
    wikipediaTool(),
    triviaTool(),
    sunriseTool(),
    foodFactsTool(),
    inspirationTool(),
    globalQuakeTool(),
    footballTool(),
    formula1Tool(),
    radioTool(),
    lyricsTool()
)

/**
 * Jalankan blok API dan ubah kegagalan jaringan menjadi pesan siap tampil.
 * `CancellationException` selalu diteruskan (pembatalan bukan error).
 */
private suspend fun <T> runDiscovery(isEnglish: Boolean, block: suspend () -> T): T = try {
    block()
} catch (cancelled: CancellationException) {
    throw cancelled
} catch (error: HarimuHttpException) {
    throw IllegalStateException(error.userMessage(isEnglish))
} catch (error: IllegalArgumentException) {
    throw error
} catch (error: Exception) {
    throw IllegalStateException(
        error.localizedMessage ?: if (isEnglish) "Could not load the data." else "Gagal memuat data."
    )
}

private fun sourceLine(isEnglish: Boolean, source: String): String =
    if (isEnglish) "Source: $source" else "Sumber: $source"

/**
 * Penanda bahasa konten (G-06): konten berbahasa Inggris ditandai dengan
 * jujur + rujukan ke tool Terjemah AI (CORE-11). Tidak ada terjemahan
 * otomatis — pengguna yang memilih. Hanya ditampilkan bila bahasa UI
 * bukan Inggris (bila UI sudah Inggris, penanda tidak berguna).
 */
private fun englishContentMarker(isEnglish: Boolean): String? = if (isEnglish) {
    null
} else {
    "Konten berbahasa Inggris (EN). Terjemahkan dengan tool Terjemah AI (CORE-11)."
}

// ---------------------------------------------------------------------------
// CORE-17 Wikipedia (A-01)
// ---------------------------------------------------------------------------

private fun wikipediaTool(): Tool = object : Tool {
    override val id = "CORE-17"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.Article
    override val inputSpec = InputSpec.TextInput(
        hintId = "Topik, contoh: Jakarta",
        hintEn = "Topic, e.g. Jakarta",
        sample = "Jakarta"
    )
    override val requiresNetwork = true

    /** Fase 11, S-6: kueri pencarian dikirim ke Wikipedia — wajib consent. */
    override val consentDestination = "wikipedia.org"
    override val params = listOf(
        ToolParam.DropdownParam("lang", "Bahasa", "Language", listOf("id", "en"), "id")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Wikipedia" else "Wikipedia"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Search Wikipedia articles and read the summary of the best match (Indonesian or English)."
    } else {
        "Cari artikel Wikipedia dan baca ringkasan hasil terbaik (Indonesia atau Inggris)."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val query = input.textInput.trim()
        require(query.isNotEmpty()) {
            if (ctx.isEnglish) "Type a topic to search" else "Tulis topik yang ingin dicari"
        }
        val language = input.getString("lang", "id")
        val api = HttpWikipediaApi()
        emit(ToolProgress.Running(20, "Mencari \"$query\" di Wikipedia…"))
        val results = runDiscovery(ctx.isEnglish) { api.search(query, language) }
        if (results.isEmpty()) {
            val emptyText = if (ctx.isEnglish) {
                "No Wikipedia article was found for \"$query\".\nTry another keyword."
            } else {
                "Tidak ada artikel Wikipedia untuk \"$query\".\nCoba kata kunci lain."
            }
            emit(
                ToolProgress.Done(
                    ToolResult(
                        outputs = emptyList(),
                        textOutput = emptyText,
                        summary = emptyText.lineSequence().first()
                    )
                )
            )
            return@flow
        }
        emit(ToolProgress.Running(60, "Membaca ringkasan \"${results.first().title}\"…"))
        val summary = runDiscovery(ctx.isEnglish) { api.summary(results.first().title, language) }
        val domain = if (language == "en") "en.wikipedia.org" else "id.wikipedia.org"
        val text = buildString {
            appendLine(summary.title)
            appendLine()
            if (summary.extract.isNotBlank()) {
                appendLine(summary.extract)
            } else {
                appendLine(
                    if (ctx.isEnglish) {
                        "No summary is available for this article."
                    } else {
                        "Ringkasan tidak tersedia untuk artikel ini."
                    }
                )
            }
            if (results.size > 1) {
                appendLine()
                appendLine(if (ctx.isEnglish) "Related articles:" else "Artikel terkait:")
                results.drop(1).take(5).forEach { appendLine("• ${it.title}") }
            }
            appendLine()
            appendLine(
                if (ctx.isEnglish) {
                    "Wikipedia content is licensed CC BY-SA 4.0."
                } else {
                    "Konten Wikipedia berlisensi CC BY-SA 4.0."
                }
            )
            if (language == "en") {
                englishContentMarker(ctx.isEnglish)?.let { appendLine(it) }
            }
            append(sourceLine(ctx.isEnglish, "Wikipedia ($domain)"))
        }.trim()
        val dest = ctx.storage.createOutputFile("WIKIPEDIA", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = summary.title
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------------------
// CORE-18 Trivia (A-03) — layar khusus (TriviaScreen).
// ---------------------------------------------------------------------------

private fun triviaTool(): Tool = DedicatedTool(
    id = "CORE-18",
    group = ToolGroup.CORE,
    engineLabel = "WEB",
    icon = Icons.Filled.Quiz,
    dedicatedRoute = DedicatedScreenRoute.TRIVIA,
    requiresNetwork = true,
    // Fase 11, S-6: Trivia hanya membaca soal publik Open Trivia DB — tidak ada
    // data pengguna yang dikirim, jadi tidak perlu consent unggah.
    requiresUploadConsent = false,
    titleId = "Kuis Trivia",
    titleEn = "Trivia Quiz",
    descId = "Kuis pilihan ganda dari Open Trivia DB: pilih kategori, tingkat kesulitan, dan jumlah soal.",
    descEn = "Multiple-choice quiz from Open Trivia DB: pick a category, difficulty, and question count."
)

// ---------------------------------------------------------------------------
// CORE-19 Matahari Terbit/Terbenam (A-04)
// ---------------------------------------------------------------------------

private fun sunriseTool(): Tool = object : Tool {
    override val id = "CORE-19"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.WbSunny
    override val inputSpec = InputSpec.None
    override val requiresNetwork = true

    /** Fase 11, S-6: koordinat presisi dikirim ke api.sunrise-sunset.org — wajib consent. */
    override val consentDestination = "api.sunrise-sunset.org"
    override val params = listOf(
        ToolParam.TextParam("lat", "Lintang", "Latitude", "-6.2088", "Contoh: -6.2088", "Example: -6.2088"),
        ToolParam.TextParam("lng", "Bujur", "Longitude", "106.8456", "Contoh: 106.8456", "Example: 106.8456")
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Sunrise & Sunset" else "Matahari Terbit & Terbenam"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Sunrise, sunset, solar noon and day length for any coordinates, today."
    } else {
        "Waktu terbit, terbenam, tengah hari, dan panjang hari untuk koordinat mana pun, hari ini."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val latitude = input.getString("lat", "-6.2088").trim().replace(",", ".").toDoubleOrNull()
            ?: throw IllegalArgumentException(
                if (ctx.isEnglish) {
                    "Latitude must be a number, e.g. -6.2088"
                } else {
                    "Lintang harus berupa angka, contoh: -6.2088"
                }
            )
        val longitude = input.getString("lng", "106.8456").trim().replace(",", ".").toDoubleOrNull()
            ?: throw IllegalArgumentException(
                if (ctx.isEnglish) {
                    "Longitude must be a number, e.g. 106.8456"
                } else {
                    "Bujur harus berupa angka, contoh: 106.8456"
                }
            )
        require(latitude in -90.0..90.0) {
            if (ctx.isEnglish) "Latitude must be between -90 and 90" else "Lintang harus antara -90 dan 90"
        }
        require(longitude in -180.0..180.0) {
            if (ctx.isEnglish) "Longitude must be between -180 and 180" else "Bujur harus antara -180 dan 180"
        }
        val today = LocalDate.now()
        emit(ToolProgress.Running(30, "Menghitung matahari untuk $latitude, $longitude…"))
        val times = runDiscovery(ctx.isEnglish) { HttpSunriseApi().sunTimes(latitude, longitude, today) }
        val hours = times.dayLengthMinutes / 60
        val minutes = times.dayLengthMinutes % 60
        val dayLength = if (ctx.isEnglish) "$hours h $minutes min" else "$hours j $minutes mnt"
        val text = buildString {
            appendLine(if (ctx.isEnglish) "Sunrise: ${times.sunriseLocal}" else "Terbit: ${times.sunriseLocal}")
            appendLine(if (ctx.isEnglish) "Sunset: ${times.sunsetLocal}" else "Terbenam: ${times.sunsetLocal}")
            appendLine(
                if (ctx.isEnglish) "Solar noon: ${times.solarNoonLocal}" else "Tengah hari: ${times.solarNoonLocal}"
            )
            appendLine(if (ctx.isEnglish) "Day length: $dayLength" else "Panjang hari: $dayLength")
            appendLine(
                if (ctx.isEnglish) {
                    "Civil twilight: ${times.civilTwilightBeginLocal} – ${times.civilTwilightEndLocal}"
                } else {
                    "Fajar sipil: ${times.civilTwilightBeginLocal} – ${times.civilTwilightEndLocal}"
                }
            )
            appendLine("Koordinat: $latitude, $longitude • $today")
            append(sourceLine(ctx.isEnglish, "Sunrise-Sunset (sunrise-sunset.org)"))
        }.trim()
        val dest = ctx.storage.createOutputFile("SUNRISE", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = if (ctx.isEnglish) {
                        "Sunrise ${times.sunriseLocal} • Sunset ${times.sunsetLocal}"
                    } else {
                        "Terbit ${times.sunriseLocal} • Terbenam ${times.sunsetLocal}"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------------------
// CORE-20 Info Produk Pangan (A-05)
// ---------------------------------------------------------------------------

private fun foodFactsTool(): Tool = object : Tool {
    override val id = "CORE-20"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.Fastfood
    override val inputSpec = InputSpec.TextInput(
        hintId = "Barcode, contoh: 8991001001110",
        hintEn = "Barcode, e.g. 8991001001110",
        sample = ""
    )
    override val requiresNetwork = true

    /** Fase 11, S-6: barcode dikirim ke Open Food Facts — wajib consent. */
    override val consentDestination = "world.openfoodfacts.org"

    override fun title(isEnglish: Boolean) = if (isEnglish) "Food Product Info" else "Info Produk Pangan"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Scan a barcode to see nutrition facts, Nutri-Score, Eco-Score and allergens from Open Food Facts."
    } else {
        "Pindai barcode untuk melihat fakta gizi, Nutri-Score, Eco-Score, dan alergen dari Open Food Facts."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val barcode = input.textInput.trim()
        require(barcode.isNotEmpty()) {
            if (ctx.isEnglish) "Type or scan a barcode" else "Tulis atau pindai barcode"
        }
        require(barcode.length in 8..14 && barcode.all { it.isDigit() }) {
            if (ctx.isEnglish) {
                "A barcode is 8–14 digits"
            } else {
                "Barcode terdiri dari 8–14 digit angka"
            }
        }
        emit(ToolProgress.Running(30, "Mencari produk $barcode…"))
        val product = runDiscovery(ctx.isEnglish) { HttpFoodFactsApi().productByBarcode(barcode) }
        val text = buildFoodText(product, ctx.isEnglish)
        val dest = ctx.storage.createOutputFile("FOOD_PRODUCT", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = product.name
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

private fun buildFoodText(product: FoodProduct, isEnglish: Boolean): String = buildString {
    appendLine(product.name)
    product.brands?.let { appendLine(if (isEnglish) "Brand: $it" else "Merek: $it") }
    product.categories?.let { appendLine(if (isEnglish) "Categories: $it" else "Kategori: $it") }
    val scores = listOfNotNull(
        product.nutriscoreGrade?.let { if (isEnglish) "Nutri-Score $it" else "Nutri-Score $it" },
        product.ecoscoreGrade?.let { "Eco-Score $it" },
        product.novaGroup?.let { "NOVA $it" }
    )
    if (scores.isNotEmpty()) appendLine(scores.joinToString(" • "))
    val per100 = listOfNotNull(
        product.energyKcal100g?.let {
            if (isEnglish) "Energy ${formatAmount(it)} kcal" else "Energi ${formatAmount(it)} kkal"
        },
        product.proteins100g?.let {
            if (isEnglish) "Protein ${formatAmount(it)} g" else "Protein ${formatAmount(it)} g"
        },
        product.carbohydrates100g?.let {
            if (isEnglish) "Carbs ${formatAmount(it)} g" else "Karbohidrat ${formatAmount(it)} g"
        },
        product.sugars100g?.let { if (isEnglish) "Sugars ${formatAmount(it)} g" else "Gula ${formatAmount(it)} g" },
        product.fat100g?.let { if (isEnglish) "Fat ${formatAmount(it)} g" else "Lemak ${formatAmount(it)} g" },
        product.saturatedFat100g?.let {
            if (isEnglish) "Saturated fat ${formatAmount(it)} g" else "Lemak jenuh ${formatAmount(it)} g"
        },
        product.fiber100g?.let { if (isEnglish) "Fiber ${formatAmount(it)} g" else "Serat ${formatAmount(it)} g" },
        product.salt100g?.let { if (isEnglish) "Salt ${formatAmount(it)} g" else "Garam ${formatAmount(it)} g" }
    )
    if (per100.isNotEmpty()) {
        appendLine()
        appendLine(if (isEnglish) "Per 100 g:" else "Per 100 g:")
        per100.forEach { appendLine("• $it") }
    }
    product.ingredientsText?.let {
        appendLine()
        appendLine(if (isEnglish) "Ingredients: $it" else "Bahan: $it")
    }
    product.allergens?.let {
        appendLine(if (isEnglish) "Allergens: $it" else "Alergen: $it")
    }
    appendLine()
    appendLine(
        if (isEnglish) {
            "Data comes from Open Food Facts user contributions (ODbL). Check the package for definitive allergen and nutrition information."
        } else {
            "Data berasal dari kontribusi pengguna Open Food Facts (ODbL). Periksa kemasan untuk info alergen dan gizi yang pasti."
        }
    )
    append(sourceLine(isEnglish, "Open Food Facts (world.openfoodfacts.org)"))
}.trim()

private fun formatAmount(value: Double): String =
    if (value == value.toLong().toDouble()) value.toLong().toString() else String.format(Locale.US, "%.1f", value)

// ---------------------------------------------------------------------------
// CORE-21 Inspirasi Harian (A-14)
// ---------------------------------------------------------------------------

private fun inspirationTool(): Tool = object : Tool {
    override val id = "CORE-21"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.EmojiObjects
    override val inputSpec = InputSpec.None
    override val requiresNetwork = true
    override val requiresUploadConsent = false
    override val params = listOf(
        ToolParam.DropdownParam(
            "kind",
            "Jenis",
            "Kind",
            listOf("campuran", "nasihat", "kutipan", "lelucon", "fakta"),
            "campuran"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Daily Inspiration" else "Inspirasi Harian"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "A random advice, quote, joke or fact from free public providers. Run again for another one."
    } else {
        "Satu nasihat, kutipan, lelucon, atau fakta acak dari provider publik gratis. Jalankan lagi untuk yang lain."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val kind = when (input.getString("kind", "campuran")) {
            "nasihat" -> InspirationKind.ADVICE
            "kutipan" -> InspirationKind.QUOTE
            "lelucon" -> InspirationKind.JOKE
            "fakta" -> InspirationKind.FACT
            else -> null
        }
        emit(ToolProgress.Running(30, "Mencari inspirasi…"))
        val inspiration = runDiscovery(ctx.isEnglish) { HttpInspirationApi().random(kind) }
        val text = buildString {
            appendLine("“${inspiration.text}”")
            inspiration.author?.let { appendLine(if (ctx.isEnglish) "by $it" else "oleh $it") }
            appendLine()
            // G-06: semua sumber inspirasi berbahasa Inggris.
            englishContentMarker(ctx.isEnglish)?.let { appendLine(it) }
            append(sourceLine(ctx.isEnglish, inspiration.source))
        }.trim()
        val dest = ctx.storage.createOutputFile("INSPIRATION", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = inspiration.text.take(80)
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------------------
// NUS-13 Gempa Global USGS (A-06)
// ---------------------------------------------------------------------------

private fun globalQuakeTool(): Tool = object : Tool {
    override val id = "NUS-13"
    override val group = ToolGroup.NUSANTARA
    override val engineLabel = "USGS"
    override val icon = Icons.Filled.Public
    override val inputSpec = InputSpec.None
    override val requiresNetwork = true
    override val requiresUploadConsent = false
    override val params = listOf(
        ToolParam.DropdownParam(
            "minMagnitude",
            "Magnitudo minimum",
            "Minimum magnitude",
            listOf("4.5", "5.0", "5.5", "6.0"),
            "4.5"
        ),
        ToolParam.SliderParam("limit", "Jumlah", "Count", 5f, 30f, 20f, 5f)
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Global Quakes (USGS)" else "Gempa Global (USGS)"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "The strongest recent earthquakes worldwide from the USGS, last 30 days."
    } else {
        "Gempa terkuat terbaru di seluruh dunia dari USGS, 30 hari terakhir."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val minMagnitude = input.getString("minMagnitude", "4.5").toDoubleOrNull() ?: 4.5
        val limit = input.getFloat("limit", 20f).toInt().coerceIn(5, 30)
        emit(ToolProgress.Running(30, "Mengambil gempa global M≥$minMagnitude…"))
        val quakes = runDiscovery(ctx.isEnglish) { HttpUsgsApi().recentQuakes(minMagnitude, limit) }
        val dateFormat = SimpleDateFormat(
            "d MMM yyyy HH:mm",
            if (ctx.isEnglish) Locale.ENGLISH else Locale("id", "ID")
        )
        val text = if (quakes.isEmpty()) {
            if (ctx.isEnglish) {
                "No earthquakes of magnitude $minMagnitude or higher were recorded in the last 30 days."
            } else {
                "Tidak ada gempa magnitudo $minMagnitude atau lebih dalam 30 hari terakhir."
            }
        } else {
            buildString {
                quakes.forEach { quake ->
                    val mag = quake.magnitude?.let { "M${String.format(Locale.US, "%.1f", it)}" } ?: "M?"
                    val whenText = dateFormat.format(Date(quake.timeMillis))
                    appendLine("$mag, ${quake.place}")
                    val detail = buildString {
                        append(whenText)
                        quake.depthKm?.let {
                            append(" • ${if (ctx.isEnglish) "depth" else "kedalaman"} ${formatAmount(it)} km")
                        }
                        if (quake.tsunami) append(if (ctx.isEnglish) " • TSUNAMI WARNING" else " • PERINGATAN TSUNAMI")
                        quake.alert?.let { append(" • ${it.uppercase()}") }
                    }
                    appendLine(detail)
                    appendLine()
                }
                append(
                    sourceLine(
                        ctx.isEnglish,
                        // Fase 12, U-05: sumber USGS per bahasa (sebelumnya
                        // "data domain publik" juga di mode EN).
                        if (ctx.isEnglish) {
                            "USGS (earthquake.usgs.gov), public domain data"
                        } else {
                            "USGS (earthquake.usgs.gov), data domain publik"
                        }
                    )
                )
            }.trim()
        }
        val dest = ctx.storage.createOutputFile("GLOBAL_QUAKES", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = if (quakes.isEmpty()) {
                        if (ctx.isEnglish) "No quakes M≥$minMagnitude" else "Tidak ada gempa M≥$minMagnitude"
                    } else if (ctx.isEnglish) {
                        "${quakes.size} quakes M≥$minMagnitude • last 30 days"
                    } else {
                        "${quakes.size} gempa M≥$minMagnitude • 30 hari terakhir"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------------------
// CORE-22 Sepak Bola Jerman (A-07) — OpenLigaDB, tanpa kunci.
// ---------------------------------------------------------------------------

private fun footballTool(): Tool = object : Tool {
    override val id = "CORE-22"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.SportsSoccer
    override val inputSpec = InputSpec.None
    override val requiresNetwork = true
    override val requiresUploadConsent = false
    override val params = listOf(
        ToolParam.DropdownParam("league", "Liga", "League", listOf("bl1", "bl2", "bl3"), "bl1"),
        ToolParam.DropdownParam("season", "Musim", "Season", listOf("2023", "2024", "2025"), "2025"),
        ToolParam.SliderParam("matchday", "Pekan", "Matchday", 1f, 34f, 1f, 1f)
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "German Football" else "Sepak Bola Jerman"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Bundesliga, 2. Bundesliga and 3. Liga results by matchday from OpenLigaDB. German leagues only."
    } else {
        "Hasil Bundesliga, 2. Bundesliga, dan 3. Liga per pekan dari OpenLigaDB. Khusus liga Jerman."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val league = input.getString("league", "bl1")
        val season = input.getString("season", "2025").toIntOrNull() ?: 2025
        val matchday = input.getInt("matchday", 1).coerceIn(1, 34)
        emit(ToolProgress.Running(20, "Mengambil hasil pekan $matchday…"))
        val matches = runDiscovery(ctx.isEnglish) {
            HttpOpenLigaDbApi().matches(league, season, matchday)
        }
        val leagueLabel = when (league) {
            "bl2" -> "2. Bundesliga"
            "bl3" -> "3. Liga"
            else -> "Bundesliga"
        }
        val text = if (matches.isEmpty()) {
            if (ctx.isEnglish) {
                "No matches found for $leagueLabel $season matchday $matchday."
            } else {
                "Tidak ada pertandingan $leagueLabel musim $season pekan $matchday."
            }
        } else {
            buildString {
                appendLine("$leagueLabel $season • ${matches.firstOrNull()?.groupName.orEmpty()}")
                appendLine()
                matches.forEach { match ->
                    val score = if (match.homeScore != null && match.awayScore != null) {
                        "${match.homeScore}–${match.awayScore}"
                    } else if (ctx.isEnglish) {
                        "vs"
                    } else {
                        "vs"
                    }
                    val whenText = formatMatchDateTime(match.matchDateTime)
                    appendLine("${match.homeTeam} $score ${match.awayTeam}")
                    val detail = buildString {
                        if (whenText.isNotBlank()) append(whenText)
                        if (match.isFinished) {
                            if (isNotBlank()) append(" • ")
                            append(if (ctx.isEnglish) "finished" else "selesai")
                        }
                    }
                    if (detail.isNotBlank()) appendLine(detail)
                    appendLine()
                }
                append(sourceLine(ctx.isEnglish, "OpenLigaDB (api.openligadb.de, ODbL)"))
            }.trim()
        }
        val dest = ctx.storage.createOutputFile("FOOTBALL", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = if (matches.isEmpty()) {
                        if (ctx.isEnglish) "No matches" else "Tidak ada pertandingan"
                    } else if (ctx.isEnglish) {
                        "${matches.size} matches • $leagueLabel $season MD$matchday"
                    } else {
                        "${matches.size} pertandingan • $leagueLabel $season pekan $matchday"
                    }
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

/** "2024-08-24T15:30:00" → "24 Agu 2024 15:30" (atau mentah bila tak dikenali). */
private fun formatMatchDateTime(raw: String): String {
    val datePart = raw.substringBefore("T").trim()
    val timePart = raw.substringAfter("T", "").trim().take(5)
    val parsed = runCatching { LocalDate.parse(datePart) }.getOrNull() ?: return raw.trim()
    val month = arrayOf(
        "Jan", "Feb", "Mar", "Apr", "Mei", "Jun", "Jul", "Agu", "Sep", "Okt", "Nov", "Des"
    )[parsed.monthValue - 1]
    return if (timePart.length == 5) {
        "${parsed.dayOfMonth} $month ${parsed.year} $timePart"
    } else {
        "${parsed.dayOfMonth} $month ${parsed.year}"
    }
}

// ---------------------------------------------------------------------------
// CORE-23 Formula 1 (A-08) — Jolpica (pengganti Ergast), tanpa kunci.
// ---------------------------------------------------------------------------

private fun formula1Tool(): Tool = object : Tool {
    override val id = "CORE-23"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.Speed
    override val inputSpec = InputSpec.None
    override val requiresNetwork = true
    override val requiresUploadConsent = false
    override val params = listOf(
        ToolParam.DropdownParam("season", "Musim", "Season", listOf("2023", "2024", "2025"), "2025"),
        ToolParam.DropdownParam(
            "round",
            "Seri",
            "Round",
            listOf("all") + (1..24).map { it.toString() },
            "all"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Formula 1" else "Formula 1"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "F1 season schedule and race results from Jolpica (Ergast-compatible data). Pick a round for full results, or all rounds for the schedule."
    } else {
        "Jadwal musim dan hasil balapan F1 dari Jolpica (data format Ergast). Pilih satu seri untuk hasil lengkap, atau semua seri untuk jadwal."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val season = input.getString("season", "2025").toIntOrNull() ?: 2025
        val roundRaw = input.getString("round", "all")
        val api = HttpJolpicaApi()
        val text: String
        val summary: String
        if (roundRaw == "all") {
            emit(ToolProgress.Running(20, "Mengambil jadwal F1 $season…"))
            val races = runDiscovery(ctx.isEnglish) { api.schedule(season) }
            if (races.isEmpty()) {
                text = if (ctx.isEnglish) {
                    "No F1 schedule found for $season."
                } else {
                    "Tidak ada jadwal F1 musim $season."
                }
                summary = text.lineSequence().first()
            } else {
                text = buildString {
                    val scheduleTitle = if (ctx.isEnglish) {
                        "Formula 1 $season • ${races.size} rounds"
                    } else {
                        "Formula 1 $season • ${races.size} seri"
                    }
                    appendLine(scheduleTitle)
                    appendLine()
                    races.forEach { race ->
                        appendLine("${race.round}. ${race.raceName} — ${race.date}")
                        val place = listOf(race.circuitName, race.locality, race.country)
                            .filter { it.isNotBlank() }.joinToString(", ")
                        if (place.isNotBlank()) appendLine(place)
                        appendLine()
                    }
                    append(sourceLine(ctx.isEnglish, "Jolpica (api.jolpi.ca, Ergast-compatible)"))
                }.trim()
                summary = if (ctx.isEnglish) {
                    "F1 $season • ${races.size} rounds"
                } else {
                    "F1 $season • ${races.size} seri"
                }
            }
        } else {
            val round = roundRaw.toIntOrNull()?.coerceIn(1, 24) ?: 1
            emit(ToolProgress.Running(20, "Mengambil hasil F1 seri $round…"))
            val (race, results) = runDiscovery(ctx.isEnglish) { api.results(season, round) }
            text = if (results.isEmpty()) {
                if (ctx.isEnglish) {
                    "${race.raceName} ($season) has no results yet."
                } else {
                    "${race.raceName} ($season) belum ada hasil."
                }
            } else {
                buildString {
                    appendLine("${race.raceName} • $season • ${race.date}")
                    val place = listOf(race.circuitName, race.locality, race.country)
                        .filter { it.isNotBlank() }.joinToString(", ")
                    if (place.isNotBlank()) appendLine(place)
                    appendLine()
                    results.forEach { result ->
                        val code = result.driverCode?.let { " $it" }.orEmpty()
                        appendLine(
                            "${result.position}.$code ${result.driverName} (${result.constructorName}) — ${result.points} pts"
                        )
                        val detail = buildString {
                            if (result.grid.isNotBlank()) append("grid ${result.grid}")
                            if (result.laps.isNotBlank()) {
                                if (isNotBlank()) append(" • ")
                                append("${result.laps} laps")
                            }
                            if (result.status.isNotBlank()) {
                                if (isNotBlank()) append(" • ")
                                append(result.status)
                            }
                        }
                        if (detail.isNotBlank()) appendLine(detail)
                    }
                    appendLine()
                    append(sourceLine(ctx.isEnglish, "Jolpica (api.jolpi.ca, Ergast-compatible)"))
                }.trim()
            }
            summary = if (results.isEmpty()) {
                "${race.raceName} • ${if (ctx.isEnglish) "no results yet" else "belum ada hasil"}"
            } else {
                "${race.raceName} • ${results.firstOrNull()?.driverName.orEmpty()}"
            }
        }
        val dest = ctx.storage.createOutputFile("FORMULA1", "txt")
        dest.writeText(text)
        emit(
            ToolProgress.Done(
                ToolResult(
                    outputs = listOf(ToolOutputFile(dest, "text/plain", dest.name)),
                    textOutput = text,
                    summary = summary
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

// ---------------------------------------------------------------------------
// CORE-24 Radio Internet (A-09) — layar khusus (RadioScreen).
// ---------------------------------------------------------------------------

private fun radioTool(): Tool = DedicatedTool(
    id = "CORE-24",
    group = ToolGroup.CORE,
    engineLabel = "WEB",
    icon = Icons.Filled.Radio,
    dedicatedRoute = DedicatedScreenRoute.RADIO,
    requiresNetwork = true,
    consentDestination = "de1.api.radio-browser.info",
    titleId = "Radio Internet",
    titleEn = "Internet Radio",
    descId = "Dengarkan ribuan stasiun radio dunia (Radio Browser): terpopuler, cari, lalu putar stream langsung.",
    descEn = "Listen to thousands of radio stations worldwide (Radio Browser): most voted, search, then stream live."
)

// ---------------------------------------------------------------------------
// CORE-27 Lirik Lagu (A-02, Gelombang 2) — azharimm primer + Lyrics.ovh fallback.
// Keputusan owner K4 (2026-12-01): D — terapkan lirik apa adanya. Minimum
// H-08 (wajib, diikat di sini):
// - Atribusi provider + judul + artis di SETIAP tampilan lirik (header teks
//   hasil + baris sumber + catatan hak cipta).
// - Lirik TIDAK PERNAH ditulis ke berkas output: `outputs = emptyList()` —
//   TIDAK ADA ToolOutputFile (beda dari wikipedia/kamus yang menulis .txt).
//   Lirik hanya hidup di `textOutput` (tampilan + riwayat lokal Room seperti
//   hasil tool lain; "berkas output" dalam H-08 adalah file output, bukan
//   riwayat lokal — lihat DECISIONS butir 52; tidak ada redistribusi).
// - Tidak ada redistribusi: tidak ada tombol bagikan/ekspor lirik dari tool ini.
// Rantai fallback memakai [ProviderChain] (C-06) dengan langkah ber-id host
// yang SAMA dengan OVERRIDE_FUNCTIONS (C-12) — jadi override provider di
// Settings, kartu diagnostik F-11, aksi "coba provider lain" G-04, dan label
// fallback dialog consent U-06 semuanya jalan. Dua langkah butuh input yang
// berbeda (azharimm: kueri bebas; Lyrics.ovh: artis + judul persis) — karena
// itu langkah 2 mengambil artis/judul dari parameter BILA diisi, kalau tidak
// dari hasil search langkah 1 (bila search berhasil tapi detail gagal).
// Perhatian C-06 §2: NOT_FOUND TIDAK dapat di-fallback — karena itu langkah 1
// mengubah NOT_FOUND azharimm menjadi IllegalStateException (INVALID_RESPONSE,
// dapat di-fallback) agar Lyrics.ovh tetap dicoba.
// ---------------------------------------------------------------------------

private fun lyricsTool(): Tool = object : Tool {
    override val id = "CORE-27"
    override val group = ToolGroup.CORE
    override val engineLabel = "WEB"
    override val icon = Icons.Filled.MusicNote
    override val inputSpec = InputSpec.TextInput(
        hintId = "Judul lagu, contoh: Kala Cinta Menggoda",
        hintEn = "Song title, e.g. Kala Cinta Menggoda",
        sample = "Kala Cinta Menggoda"
    )
    override val requiresNetwork = true

    /** Fase 11, S-6: kueri lirik dikirim ke azharimm (fallback Lyrics.ovh) — wajib consent. */
    override val consentDestination = "song-lyrics-api-azharimm.vercel.app"
    override val params = listOf(
        ToolParam.TextParam(
            "artist",
            "Artis (opsional, untuk fallback)",
            "Artist (optional, for fallback)",
            placeholderId = "cth: Chrisye",
            placeholderEn = "e.g. Chrisye"
        ),
        ToolParam.TextParam(
            "title",
            "Judul lagu (opsional, untuk fallback)",
            "Song title (optional, for fallback)",
            placeholderId = "cth: Kala Cinta Menggoda",
            placeholderEn = "e.g. Kala Cinta Menggoda"
        )
    )

    override fun title(isEnglish: Boolean) = if (isEnglish) "Song Lyrics" else "Lirik Lagu"
    override fun description(isEnglish: Boolean) = if (isEnglish) {
        "Search song lyrics (azharimm, Lyrics.ovh fallback). Lyrics are shown as a quotation with attribution and are never saved to a file."
    } else {
        "Cari lirik lagu (azharimm, fallback Lyrics.ovh). Lirik ditampilkan sebagai kutipan dengan atribusi dan tidak pernah disimpan ke berkas."
    }

    override suspend fun run(ctx: ToolContext, input: ToolInput): Flow<ToolProgress> = flow {
        val query = input.textInput.trim()
        require(query.isNotEmpty()) {
            if (ctx.isEnglish) "Type a song title to search" else "Tulis judul lagu yang ingin dicari"
        }
        val artistParam = input.getString("artist", "").trim()
        val titleParam = input.getString("title", "").trim()
        val azharimm = HttpAzharimmLyricsApi()
        val ovh = HttpLyricsOvhApi()
        // Hasil search langkah 1 — dipakai langkah 2 bila detail gagal, dan
        // untuk daftar "Lagu terkait" di teks hasil.
        var searchResults: List<LyricsSearchResult> = emptyList()

        emit(ToolProgress.Running(20, "Mencari lirik…"))
        val outcome = runDiscovery(ctx.isEnglish) {
            ProviderChain.run(
                functionId = "CORE-27",
                steps = ProviderChain.applyOverride(
                    listOf(
                        FallbackStep(HttpAzharimmLyricsApi.PROVIDER_ID, "azharimm") {
                            val results = try {
                                azharimm.search(query)
                            } catch (error: HarimuHttpException) {
                                // NOT_FOUND tidak dapat di-fallback (C-06 §2) —
                                // ubah jadi INVALID_RESPONSE agar Lyrics.ovh
                                // tetap dicoba.
                                if (error.kind == ApiErrorKind.NOT_FOUND) {
                                    throw IllegalStateException("azharimm: $query tidak ditemukan")
                                } else {
                                    throw error
                                }
                            }
                            searchResults = results
                            val first = results.firstOrNull()
                                ?: throw IllegalStateException("azharimm: $query tidak ditemukan")
                            try {
                                azharimm.lyrics(first.songId)
                            } catch (error: HarimuHttpException) {
                                if (error.kind == ApiErrorKind.NOT_FOUND) {
                                    throw IllegalStateException(
                                        "azharimm: lirik ${first.songId} tidak ditemukan"
                                    )
                                } else {
                                    throw error
                                }
                            }
                        },
                        FallbackStep(HttpLyricsOvhApi.PROVIDER_ID, "Lyrics.ovh") {
                            val artist = when {
                                artistParam.isNotBlank() -> artistParam
                                searchResults.isNotEmpty() ->
                                    AzharimmLyricsJson.cleanArtist(searchResults.first().artist)
                                else -> ""
                            }
                            val title = when {
                                titleParam.isNotBlank() -> titleParam
                                searchResults.isNotEmpty() -> searchResults.first().songTitle
                                else -> ""
                            }
                            require(artist.isNotBlank() && title.isNotBlank()) {
                                "Lyrics.ovh butuh artis + judul persis"
                            }
                            ovh.lyrics(artist, title)
                        }
                    ),
                    ctx.settings?.providerOverride("CORE-27").orEmpty()
                ),
                health = ctx.providerHealth
            ).getOrElse { failure ->
                // Offline menjelaskan segalanya — biarkan pesan offline yang
                // bicara; selain itu beri pesan "tidak ditemukan" yang ramah.
                if (ProviderChain.kindOf(failure) == ApiErrorKind.NO_NETWORK) throw failure
                throw IllegalStateException(
                    if (ctx.isEnglish) {
                        "No lyrics were found for \"$query\". Try the exact song title, " +
                            "or fill in the artist and title fields to search Lyrics.ovh directly."
                    } else {
                        "Lirik untuk \"$query\" tidak ditemukan. Coba judul lagu yang lebih tepat, " +
                            "atau isi kolom artis dan judul untuk mencari langsung di Lyrics.ovh."
                    }
                )
            }
        }
        val detail = outcome.value
        emit(ToolProgress.Running(90, "Menyusun lirik…"))
        val text = buildLyricsText(ctx.isEnglish, detail, searchResults, outcome.fromFallback)
        emit(
            ToolProgress.Done(
                // H-08: outputs SELALU kosong — lirik tidak pernah ditulis
                // ke berkas output.
                ToolResult(
                    outputs = emptyList(),
                    textOutput = text,
                    summary = "${detail.songTitle} — ${detail.artist}"
                )
            )
        )
    }.flowOn(Dispatchers.IO)
}

/**
 * Teks hasil lirik (H-08): judul + artis + baris sumber provider di awal,
 * lalu lirik, lalu catatan hak cipta. Bila berhasil lewat fallback, baris
 * sumber menyebut provider yang dipakai; bila search azharimm mengembalikan
 * lebih dari satu lagu, sisanya didaftar sebagai "Lagu terkait".
 */
private fun buildLyricsText(
    isEnglish: Boolean,
    detail: LyricsDetail,
    searchResults: List<LyricsSearchResult>,
    fromFallback: Boolean
): String = buildString {
    appendLine(if (isEnglish) "Lyrics" else "Lirik")
    appendLine()
    appendLine(detail.songTitle)
    appendLine(detail.artist)
    appendLine(sourceLine(isEnglish, detail.source))
    if (fromFallback) {
        appendLine(
            if (isEnglish) {
                "(via fallback provider)"
            } else {
                "(lewat provider fallback)"
            }
        )
    }
    appendLine()
    appendLine(detail.lyrics)
    appendLine()
    appendLine(
        if (isEnglish) {
            "Lyrics © their respective copyright holders. Shown as a quotation — do not redistribute."
        } else {
            "Lirik © pemilik hak cipta masing-masing. Ditampilkan sebagai kutipan — jangan disebarluaskan."
        }
    )
    val related = searchResults.drop(1).take(5)
    if (related.isNotEmpty()) {
        appendLine()
        appendLine(if (isEnglish) "Related songs:" else "Lagu terkait:")
        related.forEach { result ->
            val artist = AzharimmLyricsJson.cleanArtist(result.artist)
            appendLine(
                if (artist.isBlank()) {
                    "- ${result.songTitle}"
                } else {
                    "- ${result.songTitle} — $artist"
                }
            )
        }
    }
}

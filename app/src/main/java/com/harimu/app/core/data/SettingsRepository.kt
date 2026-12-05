package com.harimu.app.core.data

import android.content.Context
import androidx.datastore.core.DataStore
import androidx.datastore.preferences.core.Preferences
import androidx.datastore.preferences.core.booleanPreferencesKey
import androidx.datastore.preferences.core.edit
import androidx.datastore.preferences.core.stringPreferencesKey
import androidx.datastore.preferences.core.stringSetPreferencesKey
import androidx.datastore.preferences.preferencesDataStore
import com.harimu.app.core.design.ThemeMode
import com.harimu.app.core.security.SecretBox
import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.map
import kotlinx.serialization.Serializable

private val Context.dataStore: DataStore<Preferences> by preferencesDataStore(name = "harimu_settings")

@Serializable
data class AppSettings(
    val themeMode: String = ThemeMode.DARK.name,
    val dynamicColor: Boolean = false,
    val isEnglish: Boolean = false,
    val outputQuality: Int = 90,
    val autoCleanTemp: Boolean = true,
    val outputFolderUri: String = "",
    val outputFolderLabel: String = "",
    val cloudEndpointUrl: String = "",
    val cloudBucketName: String = "",
    val aiGatewayUrl: String = "",
    val aiUploadConsent: Boolean = false,
    /** Kota favorit cuaca (B-08, kunci C-12 `api_favorite_cities`): entri "adm4|nama". */
    val favoriteCities: List<String> = emptyList(),
    /** Kota terakhir yang prakiraannya dimuat (B-08, kunci C-12 `api_last_city`): "adm4|nama". */
    val lastCity: String = "",
    /** Kota sholat terakhir (A5-B13, kunci `prayer_last_city`): nama kota apa adanya. */
    val prayerLastCity: String = "",
    /** Edisi terjemahan Qur'an terakhir (G2-D, kunci `quran_last_edition_id`): kunci `editions.json`, "" bila bawaan. */
    val quranLastEditionId: String = "",
    /** Cache klien API aktif (F-11, kunci C-12 `api_cache_enabled`). */
    val apiCacheEnabled: Boolean = true,
    /** Layar Diagnostik API ditampilkan di Pengaturan (F-11, kunci C-12 `api_diagnostics_enabled`). */
    val apiDiagnosticsEnabled: Boolean = false
) {
    fun resolvedThemeMode(): ThemeMode = ThemeMode.entries.firstOrNull { it.name == themeMode } ?: ThemeMode.DARK
}

/** `open` agar test bisa memakai fake in-memory (A9-B02, lihat prayerLastCity). */
open class SettingsRepository(private val context: Context) {

    private object Keys {
        val THEME_MODE = stringPreferencesKey("theme_mode")
        val DYNAMIC_COLOR = booleanPreferencesKey("dynamic_color")
        val IS_ENGLISH = booleanPreferencesKey("is_english")
        val OUTPUT_QUALITY = stringPreferencesKey("output_quality")
        val AUTO_CLEAN_TEMP = booleanPreferencesKey("auto_clean_temp")
        val OUTPUT_FOLDER_URI = stringPreferencesKey("output_folder_uri")
        val OUTPUT_FOLDER_LABEL = stringPreferencesKey("output_folder_label")
        val CLOUD_ENDPOINT = stringPreferencesKey("cloud_endpoint")
        val CLOUD_BUCKET = stringPreferencesKey("cloud_bucket")
        val AI_GATEWAY = stringPreferencesKey("ai_gateway_url")
        val AI_INSTALL_ID = stringPreferencesKey("ai_install_id")
        val AI_TOKEN = stringPreferencesKey("ai_install_token")

        /** Token instal tersegel SecretBox (Fase 11, S-1): nilai "sb1:…", bukan plaintext. */
        val AI_TOKEN_SEALED = stringPreferencesKey("ai_install_token_sealed")
        val AI_TOKEN_EXPIRES = stringPreferencesKey("ai_install_token_expires")
        val AI_UPLOAD_CONSENT = booleanPreferencesKey("ai_upload_consent")
        val API_FAVORITE_CITIES = stringSetPreferencesKey("api_favorite_cities")
        val API_LAST_CITY = stringPreferencesKey("api_last_city")
        val PRAYER_LAST_CITY = stringPreferencesKey("prayer_last_city")
        val QURAN_LAST_EDITION_ID = stringPreferencesKey("quran_last_edition_id")
        val API_CACHE_ENABLED = booleanPreferencesKey("api_cache_enabled")
        val API_DIAGNOSTICS_ENABLED = booleanPreferencesKey("api_diagnostics_enabled")
    }

    val settingsFlow: Flow<AppSettings> = context.dataStore.data.map { prefs ->
        AppSettings(
            themeMode = prefs[Keys.THEME_MODE] ?: ThemeMode.DARK.name,
            dynamicColor = prefs[Keys.DYNAMIC_COLOR] ?: false,
            isEnglish = prefs[Keys.IS_ENGLISH] ?: false,
            outputQuality = prefs[Keys.OUTPUT_QUALITY]?.toIntOrNull() ?: 90,
            autoCleanTemp = prefs[Keys.AUTO_CLEAN_TEMP] ?: true,
            outputFolderUri = prefs[Keys.OUTPUT_FOLDER_URI] ?: "",
            outputFolderLabel = prefs[Keys.OUTPUT_FOLDER_LABEL] ?: "",
            cloudEndpointUrl = prefs[Keys.CLOUD_ENDPOINT] ?: "",
            cloudBucketName = prefs[Keys.CLOUD_BUCKET] ?: "",
            aiGatewayUrl = prefs[Keys.AI_GATEWAY] ?: "",
            aiUploadConsent = prefs[Keys.AI_UPLOAD_CONSENT] ?: false,
            favoriteCities = prefs[Keys.API_FAVORITE_CITIES]?.sorted().orEmpty(),
            lastCity = prefs[Keys.API_LAST_CITY] ?: "",
            prayerLastCity = prefs[Keys.PRAYER_LAST_CITY] ?: "",
            quranLastEditionId = prefs[Keys.QURAN_LAST_EDITION_ID] ?: "",
            apiCacheEnabled = prefs[Keys.API_CACHE_ENABLED] ?: true,
            apiDiagnosticsEnabled = prefs[Keys.API_DIAGNOSTICS_ENABLED] ?: false
        )
    }

    /** `open` agar test AiClient bisa memakai fake in-memory (Fase 13; pola sama dengan A9-B02). */
    open suspend fun current(): AppSettings = settingsFlow.first()

    suspend fun setThemeMode(mode: ThemeMode) {
        context.dataStore.edit { it[Keys.THEME_MODE] = mode.name }
    }

    suspend fun setDynamicColor(enabled: Boolean) {
        context.dataStore.edit { it[Keys.DYNAMIC_COLOR] = enabled }
    }

    suspend fun setEnglish(enabled: Boolean) {
        context.dataStore.edit { it[Keys.IS_ENGLISH] = enabled }
    }

    suspend fun setOutputQuality(quality: Int) {
        context.dataStore.edit { it[Keys.OUTPUT_QUALITY] = quality.coerceIn(30, 100).toString() }
    }

    suspend fun setAutoCleanTemp(enabled: Boolean) {
        context.dataStore.edit { it[Keys.AUTO_CLEAN_TEMP] = enabled }
    }

    suspend fun setOutputFolder(uri: String, label: String) {
        context.dataStore.edit {
            it[Keys.OUTPUT_FOLDER_URI] = uri.trim()
            it[Keys.OUTPUT_FOLDER_LABEL] = label.trim()
        }
    }

    suspend fun setCloudConnection(endpoint: String, bucket: String) {
        context.dataStore.edit {
            it[Keys.CLOUD_ENDPOINT] = endpoint.trim()
            it[Keys.CLOUD_BUCKET] = bucket.trim()
        }
    }

    suspend fun setAiGatewayUrl(url: String) {
        context.dataStore.edit { it[Keys.AI_GATEWAY] = url.trim().trimEnd('/') }
    }

    /**
     * ID instalasi AI: pengenal perangkat acak (bukan secret). Ia hanya identitas perangkat
     * yang bisa dicabut dari sisi Worker dengan mengganti INSTALL_TOKEN_SECRET. Token instal
     * itu sendiri TIDAK disimpan di sini — lihat [aiToken]: token disimpan tersegel
     * dengan SecretBox (Fase 11, S-1).
     */
    /** `open` agar test AiClient bisa memakai fake in-memory (Fase 13; pola sama dengan A9-B02). */
    open suspend fun aiInstallId(): String {
        val existing = context.dataStore.data.first()[Keys.AI_INSTALL_ID]
        if (!existing.isNullOrBlank()) return existing
        val generated = java.util.UUID.randomUUID().toString().replace("-", "")
        context.dataStore.edit { it[Keys.AI_INSTALL_ID] = generated }
        return generated
    }

    /**
     * Token instal AI (Fase 11, S-1 — menutup A5-B04).
     *
     * Disimpan **tersegel** dengan [SecretBox] (AES-256-GCM, kunci master AndroidKeyStore) di kunci
     * `ai_install_token_sealed`. Kunci lama `ai_install_token` (plaintext) hanya dibaca untuk
     * migrasi sekali jalan: bila masih ada nilainya, nilai itu disegel, kunci lama dihapus, dan
     * token lama tetap dikembalikan sekali ini — instalasi yang sudah ada tidak perlu install
     * ulang. Bila unseal gagal (kunci Keystore hilang / data rusak), kembalikan "" agar
     * [com.harimu.app.core.ai.AiClient] install ulang otomatis; token kedaluwarsa (`expires`)
     * tetap dikembalikan apa adanya.
     */
    /** `open` agar test AiClient bisa memakai fake in-memory (Fase 13; pola sama dengan A9-B02). */
    open suspend fun aiToken(): Pair<String, Long> {
        val prefs = context.dataStore.data.first()
        val expires = prefs[Keys.AI_TOKEN_EXPIRES]?.toLongOrNull() ?: 0L
        val sealed = prefs[Keys.AI_TOKEN_SEALED]
        if (!sealed.isNullOrBlank()) {
            if (!SecretBox.isSealed(sealed)) return "" to expires
            return runCatching { SecretBox.unseal(sealed) }.getOrElse { "" } to expires
        }
        val legacy = prefs[Keys.AI_TOKEN]
        if (legacy.isNullOrBlank()) return "" to expires
        runCatching { SecretBox.seal(legacy) }.onSuccess { migrated ->
            context.dataStore.edit {
                it[Keys.AI_TOKEN_SEALED] = migrated
                it.remove(Keys.AI_TOKEN)
            }
        }
        return legacy to expires
    }

    /** `open` agar test AiClient bisa memakai fake in-memory (Fase 13; pola sama dengan A9-B02). */
    open suspend fun saveAiToken(token: String, expiresAtEpochSec: Long) {
        val sealed = runCatching { SecretBox.seal(token) }.getOrNull()
        context.dataStore.edit {
            if (sealed != null) {
                it[Keys.AI_TOKEN_SEALED] = sealed
                it.remove(Keys.AI_TOKEN)
            } else {
                // Keystore tidak tersedia (mis. perangkat tanpa Keystore): jangan brick
                // instalasi — simpan plaintext sebagai fallback; pembacaan berikutnya
                // memigrasikannya begitu SecretBox bisa dipakai lagi.
                it[Keys.AI_TOKEN] = token
            }
            it[Keys.AI_TOKEN_EXPIRES] = expiresAtEpochSec.toString()
        }
    }

    suspend fun clearAiToken() {
        context.dataStore.edit {
            it.remove(Keys.AI_TOKEN)
            it.remove(Keys.AI_TOKEN_SEALED)
            it.remove(Keys.AI_TOKEN_EXPIRES)
        }
    }

    suspend fun aiUploadConsent(): Boolean = context.dataStore.data.first()[Keys.AI_UPLOAD_CONSENT] ?: false

    suspend fun setAiUploadConsent(granted: Boolean) {
        context.dataStore.edit { it[Keys.AI_UPLOAD_CONSENT] = granted }
    }

    /** Kota favorit cuaca (B-08): maks 10, nama kosong dibuang, duplikat dihapus. */
    suspend fun favoriteCities(): List<String> =
        context.dataStore.data.first()[Keys.API_FAVORITE_CITIES]?.sorted().orEmpty()

    suspend fun setFavoriteCities(cities: List<String>) {
        val clean = cities.map { it.trim() }.filter { it.isNotBlank() }.distinct().take(10)
        context.dataStore.edit { it[Keys.API_FAVORITE_CITIES] = clean.toSet() }
    }

    /** Kota terakhir (B-08): "adm4|nama", "" bila belum ada. */
    suspend fun lastCity(): String = context.dataStore.data.first()[Keys.API_LAST_CITY] ?: ""

    suspend fun setLastCity(city: String) {
        context.dataStore.edit { it[Keys.API_LAST_CITY] = city.trim() }
    }

    /**
     * Kota sholat terakhir (A5-B13): nama kota, "" bila belum ada.
     * `open` agar PrayerTimesLastCityTest bisa memakai fake in-memory
     * (A9-B02): DataStore asli hang di Robolectric bila edit pertama dari
     * runBlocking di main thread balapan dengan init DataStore oleh appScope
     * di HariMuApp.onCreate; mekanisme persistensi-nya sendiri sama dengan
     * setLastCity yang sudah terbukti di Phase7QuickWinsTest.
     */
    open suspend fun prayerLastCity(): String = context.dataStore.data.first()[Keys.PRAYER_LAST_CITY] ?: ""

    open suspend fun setPrayerLastCity(city: String) {
        context.dataStore.edit { it[Keys.PRAYER_LAST_CITY] = city.trim() }
    }

    /**
     * Edisi terjemahan Qur'an terakhir (G2-D): kunci `editions.json`
     * (mis. `eng_abdullahyusufal`), "" bila edisi bawaan. `open` agar
     * QuranViewModelTest bisa memakai fake in-memory (pola A9-B02).
     */
    open suspend fun quranLastEditionId(): String = context.dataStore.data.first()[Keys.QURAN_LAST_EDITION_ID] ?: ""

    open suspend fun setQuranLastEditionId(id: String) {
        context.dataStore.edit { it[Keys.QURAN_LAST_EDITION_ID] = id.trim() }
    }

    /** Cache klien API aktif (F-11, C-12): default true. */
    suspend fun apiCacheEnabled(): Boolean = context.dataStore.data.first()[Keys.API_CACHE_ENABLED] ?: true

    suspend fun setApiCacheEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.API_CACHE_ENABLED] = enabled }
    }

    /** Layar Diagnostik API ditampilkan (F-11, C-12): default false. */
    suspend fun apiDiagnosticsEnabled(): Boolean = context.dataStore.data.first()[Keys.API_DIAGNOSTICS_ENABLED] ?: false

    suspend fun setApiDiagnosticsEnabled(enabled: Boolean) {
        context.dataStore.edit { it[Keys.API_DIAGNOSTICS_ENABLED] = enabled }
    }

    /**
     * Override provider per fungsi (F-11/G-04, C-12 `api_provider_override_{function}`):
     * "" berarti kanonik. Kunci dibuat dinamis per functionId; override bersifat
     * opt-in dan per fungsi, tanpa mode global.
     */
    suspend fun providerOverride(functionId: String): String {
        val key = stringPreferencesKey("api_provider_override_${functionId.trim()}")
        return context.dataStore.data.first()[key].orEmpty()
    }

    suspend fun setProviderOverride(functionId: String, providerId: String) {
        val key = stringPreferencesKey("api_provider_override_${functionId.trim()}")
        context.dataStore.edit { it[key] = providerId.trim() }
    }

    suspend fun clearProviderOverride(functionId: String) {
        val key = stringPreferencesKey("api_provider_override_${functionId.trim()}")
        context.dataStore.edit { it.remove(key) }
    }

    suspend fun applyImported(imported: AppSettings) {
        context.dataStore.edit {
            it[Keys.THEME_MODE] = imported.resolvedThemeMode().name
            it[Keys.DYNAMIC_COLOR] = imported.dynamicColor
            it[Keys.IS_ENGLISH] = imported.isEnglish
            it[Keys.OUTPUT_QUALITY] = imported.outputQuality.coerceIn(30, 100).toString()
            it[Keys.AUTO_CLEAN_TEMP] = imported.autoCleanTemp
            it[Keys.OUTPUT_FOLDER_URI] = imported.outputFolderUri.trim()
            it[Keys.OUTPUT_FOLDER_LABEL] = imported.outputFolderLabel.trim()
            it[Keys.CLOUD_ENDPOINT] = imported.cloudEndpointUrl.trim()
            it[Keys.CLOUD_BUCKET] = imported.cloudBucketName.trim()
            it[Keys.AI_GATEWAY] = imported.aiGatewayUrl.trim().trimEnd('/')
            it[Keys.API_FAVORITE_CITIES] = imported.favoriteCities.map { c -> c.trim() }
                .filter { c -> c.isNotBlank() }.distinct().take(10).toSet()
            it[Keys.API_LAST_CITY] = imported.lastCity.trim()
            it[Keys.PRAYER_LAST_CITY] = imported.prayerLastCity.trim()
            it[Keys.QURAN_LAST_EDITION_ID] = imported.quranLastEditionId.trim()
            it[Keys.API_CACHE_ENABLED] = imported.apiCacheEnabled
            it[Keys.API_DIAGNOSTICS_ENABLED] = imported.apiDiagnosticsEnabled
        }
    }
}

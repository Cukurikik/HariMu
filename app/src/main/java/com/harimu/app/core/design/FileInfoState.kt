package com.harimu.app.core.design

import androidx.compose.runtime.Composable
import androidx.compose.runtime.State
import androidx.compose.runtime.produceState
import java.io.File
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.withContext

/**
 * Status satu berkas hasil (R-10, A5-B10): dipakai kartu hasil/job untuk
 * memutuskan apakah berkas masih ada dan berapa ukurannya — tanpa `stat()`
 * saat komposisi.
 */
data class FileInfo(val file: File, val exists: Boolean, val sizeBytes: Long)

/** Hasil baca status sekumpulan berkas; [loaded] false sampai baca IO pertama selesai. */
data class FilesInfoResult(val infos: List<FileInfo>, val loaded: Boolean)

/**
 * Baca status satu berkas. Fungsi murni (tanpa Compose) — panggil dari
 * `Dispatchers.IO`, bukan saat komposisi. Mengembalikan `exists to sizeBytes`
 * (0 bila tidak ada).
 */
fun readFileInfo(file: File?): Pair<Boolean, Long> {
    val exists = file?.exists() ?: false
    return exists to if (exists) file.length() else 0L
}

/**
 * Baca status sekumpulan berkas di IO (R-10): `File.exists()`/`length()`
 * tidak boleh dipanggil saat komposisi (I/O blokir di UI thread, `stat()`
 * di setiap rekomposisi). Muat ulang bila daftar path berubah atau
 * [refreshKey] berubah.
 *
 * [refreshKey] adalah sinyal refresh eksplisit dari data yang SUDAH ada di
 * komposisi tanpa I/O (mis. `job.updatedAt` — berubah saat baris job
 * diperbarui, termasuk saat selesai sehingga berkas hasil yang baru muncul
 * ikut terbaca). JANGAN pakai `File.lastModified()` sebagai kunci: itu
 * adalah I/O saat komposisi, dan pada berkas yang sedang ditulis
 * (konversi berjalan) nilainya berubah tiap rekomposisi sehingga
 * produceState restart tanpa henti (A9-B03 — teramati sebagai
 * pelambatan ekstrem UniversalConverterTest di full suite).
 * Sampai baca pertama selesai, [FilesInfoResult.loaded] false dan [infos]
 * kosong — pemanggil TIDAK boleh menyimpulkan "berkas hilang" dari daftar
 * kosong sebelum `loaded` true.
 */
@Composable
internal fun filesInfoState(files: List<File>, refreshKey: Any? = null): State<FilesInfoResult> = produceState(
    initialValue = FilesInfoResult(emptyList(), loaded = false),
    key1 = files.map { it.absolutePath },
    key2 = refreshKey
) {
    value = withContext(Dispatchers.IO) {
        FilesInfoResult(
            infos = files.map { file ->
                val (exists, size) = readFileInfo(file)
                FileInfo(file, exists, size)
            },
            loaded = true
        )
    }
}

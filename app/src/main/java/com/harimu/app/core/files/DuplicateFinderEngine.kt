package com.harimu.app.core.files

import java.io.File
import java.io.FileInputStream
import java.nio.file.Files
import java.security.MessageDigest
import kotlinx.coroutines.currentCoroutineContext
import kotlinx.coroutines.ensureActive

/**
 * Mesin Pencari Duplikat (CORE-28, Gelombang 2-E laporan kesenjangan fitur,
 * S-5 — lihat `docs/feature-gaps/G2-E-IMPLEMENTATION.md`).
 *
 * Murni JVM (tanpa dependensi Android): hash SHA-256 streaming, pengelompokan
 * dua tahap (ukuran dulu, hash hanya untuk ukuran yang bertabrakan), dan
 * penghapusan aman. Skill pendukung `file-manager` (openclaw-easy) memakai
 * pola yang sama — deteksi berbasis hash konten + dry-run/preview + konfirmasi
 * sebelum hapus; pola itu diikuti di sini, BUKAN dihapus-otomatis.
 *
 * Yang TIDAK dilakukan mesin ini (sengaja, demi keamanan):
 * - tidak pernah menghapus direktori, hanya berkas;
 * - tidak pernah menghapus berkas di luar `allowedRoots` (cek canonical path);
 * - tidak pernah menghapus berkas yang ada di `protectedPaths`
 *   (job aktif / antrean unggah — dipasok pemanggil dari JobManager +
 *   UploadQueue, mesin tidak membaca Room/queue sendiri);
 * - tidak pernah menghapus tanpa dipanggil eksplisit (pindai = baca saja).
 */
object DuplicateFinderEngine {

    /** Satu berkas yang dipindai, beserta ukuran saat pemindaian dan ID tool pemilik. */
    data class ScannedFile(
        val file: File,
        val sizeBytes: Long,
        /** ID tool dari nama keluaran `HariMu_<TAG>_...`; null bila bukan keluaran HariMu. */
        val toolId: String?
    )

    /** Kelompok berkas dengan konten byte-identik (hash SHA-256 sama). */
    data class DuplicateGroup(
        val hash: String,
        val sizeBytes: Long,
        /** Diurutkan tertua dulu (lastModified, lalu path) — elemen pertama adalah yang dipertahankan. */
        val files: List<ScannedFile>
    ) {
        /** Byte yang bisa dibebaskan bila semua berkas kecuali yang pertama dihapus. */
        val reclaimableBytes: Long get() = sizeBytes * (files.size - 1).coerceAtLeast(0)
    }

    /** Pemakaian penyimpanan untuk satu grup tool (`groupName` = nama enum ToolGroup, null = Lainnya). */
    data class GroupUsage(val groupName: String?, val fileCount: Int, val totalBytes: Long)

    data class StorageSummary(
        val totalFiles: Int,
        val totalBytes: Long,
        /** Diurutkan ukuran menurun; entri `groupName = null` adalah berkas non-HariMu. */
        val byGroup: List<GroupUsage>,
        val tempBytes: Long,
        val freeBytes: Long
    )

    data class ScanResult(
        val groups: List<DuplicateGroup>,
        val summary: StorageSummary,
        val scannedFiles: Int,
        /** Total byte yang bisa dibebaskan (jumlah reclaimable semua kelompok). */
        val duplicateBytes: Long
    )

    data class DeleteResult(
        val deletedCount: Int,
        val freedBytes: Long,
        val skippedProtected: Int,
        /** Path yang gagal dihapus (bukan karena dilindungi): hilang, di luar root, atau delete() false. */
        val failedPaths: List<String>,
        /** Path canonical yang berhasil dihapus — pemanggil memakainya untuk memperbarui hasil pindai. */
        val deletedPaths: List<String>
    )

    /**
     * Ambil ID tool dari nama keluaran HariMu `HariMu_<TAG>_<yyyyMMdd_HHmmss>.<ext>`.
     * TAG boleh mengandung `_` (cleanTag mengganti karakter lain menjadi `_`),
     * jadi akhiran stempel `_\d{8}_\d{6}` yang dipakai sebagai jangkar, bukan
     * underscore pertama. Null bila bukan nama keluaran HariMu.
     */
    fun toolIdOf(fileName: String): String? {
        if (!fileName.startsWith("HariMu_")) return null
        val withoutExt = fileName.substringBeforeLast('.', fileName)
        val body = withoutExt.removePrefix("HariMu_")
        val stamp = Regex("_\\d{8}_\\d{6}$").find(body) ?: return null
        val tag = body.substring(0, stamp.range.first).trim('_')
        return tag.ifBlank { null }
    }

    /** SHA-256 streaming (buffer 8 KB) — berkas besar tidak pernah dimuat utuh ke memori. */
    fun sha256Hex(file: File): String {
        val digest = MessageDigest.getInstance("SHA-256")
        FileInputStream(file).use { input ->
            val buffer = ByteArray(8 * 1024)
            while (true) {
                val read = input.read(buffer)
                if (read <= 0) break
                digest.update(buffer, 0, read)
            }
        }
        return digest.digest().joinToString("") { "%02x".format(it) }
    }

    /** Ukuran rekursif sebuah direktori/berkas (0 bila tidak ada); dipakai untuk cache temp. */
    fun dirSizeBytes(file: File): Long {
        if (!file.exists()) return 0L
        if (file.isFile) return file.length()
        val children = file.listFiles() ?: return 0L
        var total = 0L
        for (child in children) {
            total += dirSizeBytes(child)
        }
        return total
    }

    /** Path yang dihapus secara default: semua berkas kecuali yang tertua di tiap kelompok. */
    fun defaultDeletePaths(groups: List<DuplicateGroup>): Set<String> =
        groups.flatMap { group -> group.files.drop(1).map { it.file.absolutePath } }.toSet()

    /**
     * Pindai [roots] (hanya berkas reguler; symlink dilewati — aturan skill
     * file-manager, mencegah rekursi tak berujung). Dua tahap: kelompokkan
     * berdasarkan ukuran, hash hanya ukuran yang bertabrakan (≥2 berkas).
     * [groupOfToolId] memetakan ID tool → nama grup (null = Lainnya);
     * [onProgress] dipanggil per berkas yang dikunjungi (0..total).
     * Membatalkan coroutine di tengah jalan meninggalkan hasil sebagian
     * yang dibuang pemanggil — tidak ada efek samping ke disk.
     */
    suspend fun scan(
        roots: List<File>,
        tempDir: File?,
        freeBytes: Long,
        groupOfToolId: (String?) -> String?,
        onProgress: (scanned: Int, total: Int) -> Unit = { _, _ -> }
    ): ScanResult {
        val collected = ArrayList<Pair<File, Long>>()
        for (root in roots) {
            if (root.exists()) collectFiles(root, collected)
            currentCoroutineContext().ensureActive()
        }
        val total = collected.size
        onProgress(0, total)

        val sizeCounts = collected.groupingBy { it.second }.eachCount()
        val byHash = LinkedHashMap<String, MutableList<ScannedFile>>()
        var scanned = 0
        for ((file, size) in collected) {
            currentCoroutineContext().ensureActive()
            if ((sizeCounts[size] ?: 0) > 1) {
                runCatching { sha256Hex(file) }.onSuccess { hash ->
                    byHash.getOrPut(hash) { ArrayList() }
                        .add(ScannedFile(file, size, toolIdOf(file.name)))
                }
            }
            scanned++
            onProgress(scanned, total)
        }

        val groups = byHash.entries
            .filter { it.value.size > 1 }
            .map { (hash, files) ->
                DuplicateGroup(
                    hash = hash,
                    sizeBytes = files.first().sizeBytes,
                    files = files.sortedWith(
                        compareBy({ it.file.lastModified() }, { it.file.absolutePath })
                    )
                )
            }
            .sortedByDescending { it.reclaimableBytes }

        val byGroup = collected
            .groupBy(
                keySelector = { (file, _) -> groupOfToolId(toolIdOf(file.name)) },
                valueTransform = { (_, size) -> size }
            ).map { (groupName, sizes) ->
                GroupUsage(groupName, sizes.size, sizes.sum())
            }.sortedByDescending { it.totalBytes }

        val summary = StorageSummary(
            totalFiles = total,
            totalBytes = collected.sumOf { it.second },
            byGroup = byGroup,
            tempBytes = tempDir?.let { dirSizeBytes(it) } ?: 0L,
            freeBytes = freeBytes
        )
        return ScanResult(
            groups = groups,
            summary = summary,
            scannedFiles = total,
            duplicateBytes = groups.sumOf { it.reclaimableBytes }
        )
    }

    /**
     * Hapus [files] dengan aman. Menolak (tanpa melempar): path yang ada di
     * [protectedPaths] (dibandingkan canonical), berkas di luar [allowedRoots],
     * direktori, dan berkas yang hilang sebelum dihapus. Ukuran dibaca SEBELUM
     * delete agar `freedBytes` akurat.
     */
    fun deleteFiles(files: List<File>, protectedPaths: Set<String>, allowedRoots: List<File>): DeleteResult {
        val canonicalRoots = allowedRoots.mapNotNull {
            runCatching { it.canonicalFile }.getOrNull()
        }
        val canonicalProtected = protectedPaths.mapNotNull {
            runCatching { File(it).canonicalPath }.getOrNull()
        }.toSet()
        var deleted = 0
        var freed = 0L
        var skipped = 0
        val failed = ArrayList<String>()
        val deletedPaths = ArrayList<String>()
        for (file in files) {
            val canonical = runCatching { file.canonicalFile }.getOrNull()
            if (canonical == null || !canonical.isFile) {
                failed.add(file.absolutePath)
                continue
            }
            if (canonical.path in canonicalProtected) {
                skipped++
                continue
            }
            val insideRoot = canonicalRoots.any { root ->
                canonical.path.startsWith(root.path + File.separator)
            }
            if (!insideRoot) {
                failed.add(file.absolutePath)
                continue
            }
            val size = canonical.length()
            if (runCatching { canonical.delete() }.getOrDefault(false)) {
                deleted++
                freed += size
                deletedPaths.add(canonical.path)
            } else {
                failed.add(file.absolutePath)
            }
        }
        return DeleteResult(deleted, freed, skipped, failed, deletedPaths)
    }

    private fun collectFiles(dir: File, out: MutableList<Pair<File, Long>>) {
        if (Files.isSymbolicLink(dir.toPath())) return
        if (dir.isFile) {
            out.add(dir to dir.length())
            return
        }
        val children = dir.listFiles() ?: return
        for (child in children) {
            if (Files.isSymbolicLink(child.toPath())) continue
            if (child.isDirectory) {
                collectFiles(child, out)
            } else if (child.isFile) {
                out.add(child to child.length())
            }
        }
    }
}

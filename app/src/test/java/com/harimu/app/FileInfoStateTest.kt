package com.harimu.app

import com.harimu.app.core.design.readFileInfo
import java.io.File
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Rule
import org.junit.Test
import org.junit.rules.TemporaryFolder

/**
 * Test regresi A5-B10 (R-10): baca status berkas untuk info hasil dibaca di
 * `Dispatchers.IO`, bukan saat komposisi — `readFileInfo` adalah fungsi murni
 * yang dipakai `filesInfoState` (dan `fileInfoState`).
 */
class FileInfoStateTest {

    @get:Rule
    val tempFolder = TemporaryFolder()

    @Test
    fun readFileInfoReturnsExistsAndSizeForExistingFile() {
        val file = tempFolder.newFile("hasil.txt")
        file.writeText("halo")
        val (exists, size) = readFileInfo(file)
        assertTrue(exists)
        assertEquals(4L, size)
    }

    @Test
    fun readFileInfoReturnsMissingForAbsentFile() {
        val missing = File(tempFolder.root, "tidak-ada.bin")
        val (exists, size) = readFileInfo(missing)
        assertFalse(exists)
        assertEquals(0L, size)
    }

    @Test
    fun readFileInfoReturnsMissingForNullFile() {
        val (exists, size) = readFileInfo(null)
        assertFalse(exists)
        assertEquals(0L, size)
    }

    @Test
    fun readFileInfoReturnsZeroSizeForEmptyFile() {
        val file = tempFolder.newFile("kosong.txt")
        val (exists, size) = readFileInfo(file)
        assertTrue(exists)
        assertEquals(0L, size)
    }
}

package com.harimu.app

import android.app.Application
import com.harimu.app.core.data.JobEntity
import com.harimu.app.core.design.pdf.VaultStamp
import com.harimu.app.core.design.pdf.stampForPdfTool
import com.harimu.app.feature.studios.PdfVaultCategory
import com.harimu.app.feature.studios.vaultDocumentsByCategory
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNotEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test murni pemetaan stempel Vault (Fase 7): `toolId` → [VaultStamp] terverifikasi
 * terhadap `feature/tools/PdfVaultTools.kt`, plus pengelompokan dokumen job PDF
 * per laci. Tanpa Compose UI test — repo nol `createComposeRule` (pola Fase 4–6).
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = Application::class)
class VaultStampMappingTest {

    private fun job(
        jobId: String,
        toolId: String,
        groupName: String = "PDF",
        status: String = "SUCCEEDED",
        updatedAt: Long = 1_000L
    ) = JobEntity(
        jobId = jobId,
        workRequestId = "00000000-0000-0000-0000-000000000001",
        toolId = toolId,
        toolTitle = "Tool $toolId",
        groupName = groupName,
        isDummy = false,
        status = status,
        updatedAt = updatedAt
    )

    @Test
    fun stampForPdfToolMapsCompressAndEncrypt() {
        assertEquals(VaultStamp.COMPRESSED, stampForPdfTool("PDF-09"))
        assertEquals(VaultStamp.ENCRYPTED, stampForPdfTool("PDF-10"))
    }

    @Test
    fun stampForPdfToolMapsDecryptWatermarkRedactionToOriginal() {
        // PDF-11 mendekripsi (hasilnya TANPA enkripsi), PDF-12 menambah watermark
        // (bukan tanda tangan), PDF-13/14 bukan enkripsi — semuanya ASLI.
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool("PDF-11"))
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool("PDF-12"))
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool("PDF-13"))
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool("PDF-14"))
    }

    @Test
    fun stampForPdfToolReturnsSignedOnlyForPdf22() {
        // G2-B: PDF-22 "Tanda Tangan Digital PDF" adalah satu-satunya tool PDF
        // yang menandatangani dokumen secara kriptografis — semua tool lain
        // (termasuk PDF-12 watermark, yang BUKAN tanda tangan) tetap ASLI.
        assertEquals(VaultStamp.SIGNED, stampForPdfTool("PDF-22"))
        (1..22).forEach { number ->
            val id = "PDF-%02d".format(number)
            if (id != "PDF-22") {
                assertNotEquals("Tool $id tidak boleh dicap DITANDATANGANI", VaultStamp.SIGNED, stampForPdfTool(id))
            }
        }
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool("PDF-99"))
        assertEquals(VaultStamp.ORIGINAL, stampForPdfTool(""))
    }

    @Test
    fun vaultDocumentsByCategoryKeepsOnlyPdfSucceeded() {
        val jobs = listOf(
            job("j1", "PDF-01", updatedAt = 3_000L),
            job("j2", "PDF-01", updatedAt = 1_000L),
            job("j3", "PDF-01", status = "RUNNING"),
            job("j4", "PDF-01", status = "FAILED"),
            job("j5", "CNV-01", groupName = "CNV"),
            job("j6", "PDF-10", updatedAt = 2_000L)
        )
        val grouped = vaultDocumentsByCategory(jobs)
        // Hanya 2 job PDF SUCCEEDED di PAGES_ORGANIZE (j1, j2) + 1 di SECURITY_PRIVACY (j6).
        assertEquals(listOf("j1", "j2"), grouped[PdfVaultCategory.PAGES_ORGANIZE]?.map { it.jobId })
        assertEquals(listOf("j6"), grouped[PdfVaultCategory.SECURITY_PRIVACY]?.map { it.jobId })
        assertTrue(grouped[PdfVaultCategory.OCR_AI].isNullOrEmpty())
        assertTrue(grouped[PdfVaultCategory.CONVERT_COMPRESS].isNullOrEmpty())
        assertTrue(grouped[PdfVaultCategory.FORMS_FINISHING].isNullOrEmpty())
    }

    @Test
    fun vaultDocumentsByCategoryGroupsByToolCategory() {
        val jobs = listOf(
            job("a", "PDF-01"),
            job("b", "PDF-10"),
            job("c", "PDF-09"),
            job("d", "PDF-15"),
            job("e", "PDF-21")
        )
        val grouped = vaultDocumentsByCategory(jobs)
        assertEquals(listOf("a"), grouped[PdfVaultCategory.PAGES_ORGANIZE]?.map { it.jobId })
        assertEquals(listOf("b"), grouped[PdfVaultCategory.SECURITY_PRIVACY]?.map { it.jobId })
        assertEquals(listOf("c"), grouped[PdfVaultCategory.CONVERT_COMPRESS]?.map { it.jobId })
        assertEquals(listOf("d"), grouped[PdfVaultCategory.OCR_AI]?.map { it.jobId })
        assertEquals(listOf("e"), grouped[PdfVaultCategory.FORMS_FINISHING]?.map { it.jobId })
    }

    @Test
    fun vaultDocumentsByCategoryEmptyWhenNoJobs() {
        assertTrue(vaultDocumentsByCategory(emptyList()).isEmpty())
        assertTrue(vaultDocumentsByCategory(listOf(job("x", "PDF-01", status = "QUEUED"))).isEmpty())
    }
}

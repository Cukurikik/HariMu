package com.harimu.app

import androidx.test.core.app.ApplicationProvider
import com.harimu.app.core.image.ImageOperation
import com.harimu.app.core.toolapi.ToolProgress
import com.harimu.app.feature.studios.ImageOperationStackViewModel
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertNotNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test Fase 9 UI/UX — mutasi tumpukan operasi di [ImageOperationStackViewModel].
 * Semua mutasi mengubah state secara sinkron; render pratinjau berjalan
 * asinkron (debounce 300 ms) dan TIDAK diuji di sini — CI yang memverifikasi
 * jalur asinkronnya.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ImageOperationStackViewModelTest {

    private fun createVm(): ImageOperationStackViewModel {
        val app = ApplicationProvider.getApplicationContext<HariMuApp>()
        return ImageOperationStackViewModel(app.container, app)
    }

    @Test
    fun addOperationAppendsInOrder() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Crop(id = "c1", ratioLabel = "1:1"))
        vm.addOperation(ImageOperation.Resize(id = "r1", scalePercent = 50))
        val ops = vm.state.value.stack.operations
        assertEquals(2, ops.size)
        assertEquals("c1", ops[0].id)
        assertEquals("r1", ops[1].id)
    }

    @Test
    fun toggleOperationExcludesFromApplyOrder() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Crop(id = "c1", ratioLabel = "1:1"))
        vm.addOperation(ImageOperation.Resize(id = "r1", scalePercent = 50))
        vm.toggleOperation("c1")
        val applied = vm.state.value.stack.applyOrder()
        assertEquals(1, applied.size)
        assertEquals("r1", applied[0].id)
        // Operasi yang dimatikan tetap ada di tumpukan (bisa dinyalakan lagi).
        assertEquals(2, vm.state.value.stack.operations.size)
    }

    @Test
    fun moveOperationReorders() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Crop(id = "c1", ratioLabel = "1:1"))
        vm.addOperation(ImageOperation.Resize(id = "r1", scalePercent = 50))
        vm.addOperation(ImageOperation.Rotate(id = "rot1", degrees = 90f))
        vm.moveOperation("rot1", -2)
        assertEquals(
            listOf("rot1", "c1", "r1"),
            vm.state.value.stack.operations.map { it.id }
        )
    }

    @Test
    fun removeOperationDropsById() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Crop(id = "c1", ratioLabel = "1:1"))
        vm.addOperation(ImageOperation.Resize(id = "r1", scalePercent = 50))
        vm.removeOperation("c1")
        assertEquals(listOf("r1"), vm.state.value.stack.operations.map { it.id })
    }

    @Test
    fun effectiveFormatUsesLastEnabledCompress() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Compress(id = "k1", format = "JPG", quality = 85))
        vm.addOperation(ImageOperation.Compress(id = "k2", format = "WEBP", quality = 70))
        assertEquals("WEBP", vm.state.value.stack.effectiveFormat())
        assertEquals(70, vm.state.value.stack.effectiveQuality())
        vm.toggleOperation("k2")
        assertEquals("JPG", vm.state.value.stack.effectiveFormat())
        assertEquals(85, vm.state.value.stack.effectiveQuality())
    }

    @Test
    fun setStackEnabledFalseEmptiesApplyOrderButKeepsOperations() {
        val vm = createVm()
        vm.addOperation(ImageOperation.Crop(id = "c1", ratioLabel = "1:1"))
        vm.addOperation(ImageOperation.Resize(id = "r1", scalePercent = 50))
        vm.setStackEnabled(false)
        assertFalse(vm.state.value.stack.stackEnabled)
        assertTrue(vm.state.value.stack.applyOrder().isEmpty())
        assertEquals(2, vm.state.value.stack.operations.size)
    }

    @Test
    fun exportWithoutSourceFailsHonestly() {
        val vm = createVm()
        var doneMessage: String? = null
        vm.export(format = "JPG", quality = 90) { _, msg -> doneMessage = msg }
        assertNotNull(doneMessage)
        assertTrue(vm.state.value.exportProgress is ToolProgress.Failed)
    }
}

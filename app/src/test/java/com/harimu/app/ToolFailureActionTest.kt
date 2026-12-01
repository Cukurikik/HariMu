package com.harimu.app

import com.harimu.app.core.design.ToolProgressState
import com.harimu.app.core.design.toProgressState
import com.harimu.app.core.network.OVERRIDE_FUNCTIONS
import com.harimu.app.core.network.failureActionFor
import com.harimu.app.core.toolapi.ToolFailureAction
import com.harimu.app.core.toolapi.ToolProgress
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test
import org.junit.runner.RunWith
import org.robolectric.RobolectricTestRunner
import org.robolectric.annotation.Config

/**
 * Test aksi terstruktur kegagalan provider (G-04): katalog fungsi → provider
 * (satu sumber kebenaran dengan kartu diagnostik F-11) dan pemetaan
 * `ToolProgress.Failed` → `ToolProgressState.Failed`. Tanpa jaringan.
 */
@RunWith(RobolectricTestRunner::class)
@Config(sdk = [36], application = HariMuApp::class)
class ToolFailureActionTest {

    @Test
    fun overrideCatalogHasAtLeastTwoProvidersPerFunction() {
        assertTrue(OVERRIDE_FUNCTIONS.isNotEmpty())
        OVERRIDE_FUNCTIONS.forEach { fn ->
            assertTrue("Fungsi ${fn.functionId} butuh minimal 2 provider", fn.providers.size >= 2)
            val ids = fn.providers.map { it.providerId }
            assertEquals("Id provider duplikat di ${fn.functionId}", ids.size, ids.distinct().size)
            fn.providers.forEach { provider ->
                assertTrue("Nama tampil provider kosong di ${fn.functionId}", provider.displayName.isNotBlank())
            }
        }
    }

    @Test
    fun failureActionForCurrencyWithoutOverride() {
        val action = failureActionFor("CORE-13", null)
        assertTrue(action is ToolFailureAction.TryOtherProvider)
        val tryOther = action as ToolFailureAction.TryOtherProvider
        assertEquals("CORE-13", tryOther.functionId)
        assertEquals(
            listOf("gateway-rates", "frankfurter-direct", "currency-api-direct"),
            tryOther.alternatives.map { it.providerId }
        )
        assertNull(tryOther.currentOverrideProviderId)
    }

    @Test
    fun failureActionForCurrencyWithForcedProvider() {
        val action = failureActionFor("CORE-13", "frankfurter-direct") as ToolFailureAction.TryOtherProvider
        assertEquals("frankfurter-direct", action.currentOverrideProviderId)
    }

    @Test
    fun failureActionIgnoresUnknownOverride() {
        val action = failureActionFor("CORE-13", "provider-tidak-ada") as ToolFailureAction.TryOtherProvider
        assertNull(action.currentOverrideProviderId)
    }

    @Test
    fun failureActionForNonChainToolIsNull() {
        assertNull(failureActionFor("VID-01", null))
        assertNull(failureActionFor("CORE-99", null))
    }

    @Test
    fun failedProgressPreservesActionToUiState() {
        val action = failureActionFor("CORE-14", null)
        val uiState = ToolProgress.Failed("Kamus gagal", action).toProgressState()
        assertTrue(uiState is ToolProgressState.Failed)
        val failed = uiState as ToolProgressState.Failed
        assertEquals("Kamus gagal", failed.error)
        assertEquals(action, failed.action)
    }

    @Test
    fun failedProgressWithoutActionStaysNull() {
        val uiState = ToolProgress.Failed("Gagal").toProgressState()
        assertTrue(uiState is ToolProgressState.Failed)
        assertNull((uiState as ToolProgressState.Failed).action)
    }
}

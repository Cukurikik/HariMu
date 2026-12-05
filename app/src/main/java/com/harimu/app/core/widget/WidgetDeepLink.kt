package com.harimu.app.core.widget

import kotlinx.coroutines.flow.MutableSharedFlow
import kotlinx.coroutines.flow.SharedFlow
import kotlinx.coroutines.flow.asSharedFlow

/** Tujuan navigasi yang bisa dibuka dari widget (tap header / jalan pintas tool). */
sealed interface WidgetDestination {
    data object Prayer : WidgetDestination
    data object Jobs : WidgetDestination
    data class Tool(val toolId: String) : WidgetDestination
}

/** Deep link widget → MainActivity (extra Intent) + bus sekali-pakai ke NavHost. */
object WidgetDeepLink {
    /** Nama extra Intent — SAMA dengan nama `ActionParameters.Key` di widget, karena Glance menaruh parameter aksi ke extra intent dengan nama key-nya. */
    const val EXTRA_DESTINATION = "com.harimu.app.widget.DESTINATION"
    const val DEST_PRAYER = "prayer"
    const val DEST_JOBS = "jobs"

    fun toolDestination(toolId: String) = "tool:$toolId"

    /** Parse nilai extra; null = bukan deep link widget (abaikan). */
    fun parse(raw: String?): WidgetDestination? = when {
        raw == null -> null
        raw == DEST_PRAYER -> WidgetDestination.Prayer
        raw == DEST_JOBS -> WidgetDestination.Jobs
        raw.startsWith("tool:") -> raw.removePrefix("tool:").takeIf { it.isNotBlank() }
            ?.let { WidgetDestination.Tool(it) }

        else -> null
    }
}

/**
 * Bus sekali-pakai MainActivity → HariMuRoot (pola yang sama dengan
 * `OAuthCallbackBus`): Activity hanya mem-publish, NavHost yang menavigasi
 * (supaya gate consent U-01 di `openTool` tetap berlaku untuk jalan pintas tool).
 */
object WidgetDeepLinkBus {
    private val pending = MutableSharedFlow<WidgetDestination>(extraBufferCapacity = 1)
    val flow: SharedFlow<WidgetDestination> = pending.asSharedFlow()

    fun publish(destination: WidgetDestination) {
        pending.tryEmit(destination)
    }
}

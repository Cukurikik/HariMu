package com.harimu.app.feature.widget

import android.content.Context
import androidx.glance.GlanceId
import androidx.glance.action.ActionParameters
import androidx.glance.appwidget.action.ActionCallback
import com.harimu.app.core.widget.WidgetSync

/**
 * Tombol "Muat Ulang" di widget. Konstruktor TANPA argumen (wajib: Glance
 * membuat instans lewat refleksi `Class.getDeclaredConstructor().newInstance()`;
 * `<init>()` dijaga R8 di `proguard-rules.pro`).
 */
class RefreshWidgetAction : ActionCallback {
    override suspend fun onAction(context: Context, glanceId: GlanceId, parameters: ActionParameters) {
        WidgetSync.request(context)
    }
}

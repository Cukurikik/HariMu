package com.harimu.app.feature.widget

import android.content.Context
import android.content.res.Configuration
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.sp
import androidx.glance.action.ActionParameters
import androidx.glance.text.FontWeight
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.harimu.app.core.widget.WidgetDeepLink

/**
 * ColorProvider siang/malam. Glance 1.2.0 hanya punya `ColorProvider(color)` /
 * `ColorProvider(resId)` (terbukti dari AAR `glance-1.2.0`, tanpa overload
 * day/night), jadi pasangan siang/malam diimplementasikan langsung dari
 * interface `ColorProvider` (satu metode abstrak `getColor(Context): Color`).
 */
private fun dayNightColorProvider(day: Color, night: Color): ColorProvider = object : ColorProvider {
    override fun getColor(context: Context): Color {
        val nightMode = context.resources.configuration.uiMode and
            Configuration.UI_MODE_NIGHT_MASK == Configuration.UI_MODE_NIGHT_YES
        return if (nightMode) night else day
    }
}

/** Warna widget — token HariMu (Vermilion aksen), siang/malam eksplisit (tanpa glance-material3). */
internal val widgetBackground = dayNightColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF12141A))
internal val widgetText = dayNightColorProvider(day = Color(0xFF1A1C1E), night = Color(0xFFE8EAED))
internal val widgetSecondary = dayNightColorProvider(day = Color(0xFF5F6368), night = Color(0xFF9AA0A6))
internal val widgetAccent = ColorProvider(Color(0xFFFF6B2C))

internal val widgetTitleStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = widgetText)
internal val widgetBigStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = widgetText)
internal val widgetAccentStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = widgetAccent)
internal val widgetBodyStyle = TextStyle(fontSize = 12.sp, color = widgetText)
internal val widgetSmallStyle = TextStyle(fontSize = 11.sp, color = widgetSecondary)

/** Key parameter deep link widget — namanya = nama extra Intent yang dibaca MainActivity. */
internal val DEST_KEY = ActionParameters.Key<String>(WidgetDeepLink.EXTRA_DESTINATION)

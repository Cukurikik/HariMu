package com.harimu.app.feature.widget

import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import androidx.glance.action.ActionParameters
import androidx.glance.text.TextStyle
import androidx.glance.unit.ColorProvider
import com.harimu.app.core.widget.WidgetDeepLink

/** Warna widget — token HariMu (Vermilion aksen), siang/malam eksplisit (tanpa glance-material3). */
internal val widgetBackground = ColorProvider(day = Color(0xFFFFFFFF), night = Color(0xFF12141A))
internal val widgetText = ColorProvider(day = Color(0xFF1A1C1E), night = Color(0xFFE8EAED))
internal val widgetSecondary = ColorProvider(day = Color(0xFF5F6368), night = Color(0xFF9AA0A6))
internal val widgetAccent = ColorProvider(Color(0xFFFF6B2C))

internal val widgetTitleStyle = TextStyle(fontSize = 13.sp, fontWeight = FontWeight.Bold, color = widgetText)
internal val widgetBigStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = widgetText)
internal val widgetAccentStyle = TextStyle(fontSize = 20.sp, fontWeight = FontWeight.Bold, color = widgetAccent)
internal val widgetBodyStyle = TextStyle(fontSize = 12.sp, color = widgetText)
internal val widgetSmallStyle = TextStyle(fontSize = 11.sp, color = widgetSecondary)

/** Key parameter deep link widget — namanya = nama extra Intent yang dibaca MainActivity. */
internal val DEST_KEY = ActionParameters.Key<String>(WidgetDeepLink.EXTRA_DESTINATION)

package com.harimu.app.feature.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import android.widget.RemoteViews
import androidx.compose.runtime.Composable
import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalSize
import androidx.glance.action.actionParametersOf
import androidx.glance.action.clickable
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.action.actionRunCallback
import androidx.glance.appwidget.action.actionStartActivity
import androidx.glance.appwidget.provideContent
import androidx.glance.background
import androidx.glance.currentState
import androidx.glance.layout.Alignment
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.harimu.app.MainActivity
import com.harimu.app.R
import com.harimu.app.core.widget.PrayerWidgetState
import com.harimu.app.core.widget.WidgetDeepLink
import com.harimu.app.core.widget.WidgetKeys
import com.harimu.app.core.widget.WidgetSync
import com.harimu.app.core.widget.countdownText
import com.harimu.app.core.widget.formatUpdatedAt
import com.harimu.app.core.widget.prayerSlotLabel
import com.harimu.app.core.widget.prayerTimeText
import com.harimu.app.core.widget.readWidgetMap
import com.harimu.app.core.widget.toPrayerWidgetState

/**
 * Widget "Sholat Berikutnya" (2x1 sel, Glance, G2-C): slot sholat berikutnya
 * + jam + hitung mundur + kota. Data NYATA dari cache jadwal sholat (Fase 8)
 * yang disinkronkan `WidgetSync` tiap 15 menit; hitung mundur dihitung SAAT
 * komposisi dari epoch yang tersimpan, jadi segar di setiap update widget.
 *
 * Tap judul → layar Jadwal Sholat (`PrayerTimesRoute`). Tombol "Muat Ulang"
 * → sinkronisasi segera. `updatePeriodMillis = 0`: timer sistem MATI —
 * pembaruan digerakkan WorkManager + hook job, bukan polling per menit.
 */
class PrayerWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(180.dp, 110.dp), DpSize(250.dp, 110.dp), DpSize(250.dp, 180.dp))
    )

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val size = LocalSize.current
            val state = currentState<androidx.datastore.preferences.core.Preferences>()
                .readWidgetMap(
                    listOf(
                        WidgetKeys.PRAYER_SLOT,
                        WidgetKeys.PRAYER_EPOCH,
                        WidgetKeys.PRAYER_TOMORROW,
                        WidgetKeys.PRAYER_CITY,
                        WidgetKeys.PRAYER_UPDATED_AT
                    )
                )
                .toPrayerWidgetState(context.resources.configuration.locales[0].language == "en")
            PrayerContent(context, state, size)
        }
    }

    @Composable
    private fun PrayerContent(context: Context, state: PrayerWidgetState?, size: DpSize) {
        val openPrayer = actionStartActivity(
            Intent(context, MainActivity::class.java),
            actionParametersOf(DEST_KEY to WidgetDeepLink.DEST_PRAYER)
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().background(widgetBackground).padding(12.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.widget_prayer_title),
                    style = widgetTitleStyle,
                    modifier = GlanceModifier.defaultWeight().clickable(openPrayer)
                )
                androidx.glance.Button(
                    text = context.getString(R.string.utility_refresh_btn),
                    onClick = actionRunCallback<RefreshWidgetAction>()
                )
            }
            if (state == null) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(
                    text = context.getString(R.string.widget_prayer_empty),
                    style = widgetBodyStyle
                )
            } else {
                Spacer(modifier = GlanceModifier.height(6.dp))
                Row(verticalAlignment = Alignment.Vertical.CenterVertically) {
                    Text(
                        text = prayerSlotLabel(state.slot, state.isEnglish),
                        style = widgetAccentStyle
                    )
                    Spacer(modifier = GlanceModifier.width(6.dp))
                    Text(text = prayerTimeText(state), style = widgetBigStyle)
                }
                val countdown = countdownText(state)
                val tomorrow = if (state.isTomorrow) {
                    " \u2022 ${context.getString(R.string.widget_prayer_tomorrow)}"
                } else {
                    ""
                }
                Text(text = "$countdown$tomorrow", style = widgetBodyStyle)
                if (size.height >= 140.dp) {
                    Spacer(modifier = GlanceModifier.height(6.dp))
                    Text(text = state.city, style = widgetSmallStyle)
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(
                        text = context.getString(
                            R.string.widget_updated_at,
                            formatUpdatedAt(state.updatedAtMillis)
                        ),
                        style = widgetSmallStyle
                    )
                }
            }
        }
    }

    override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
        val remoteViews = RemoteViews(context.packageName, android.R.layout.simple_list_item_1)
        remoteViews.setTextViewText(android.R.id.text1, context.getString(R.string.widget_error))
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, remoteViews)
    }
}

/** Receiver widget Sholat — `onEnabled` memicu satu sinkronisasi agar widget terisi dalam hitungan detik setelah dipasang. */
class PrayerWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = PrayerWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSync.request(context)
    }
}

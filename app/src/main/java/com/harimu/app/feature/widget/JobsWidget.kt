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
import androidx.glance.appwidget.LinearProgressIndicator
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
import androidx.glance.state.GlanceStateDefinition
import androidx.glance.state.PreferencesGlanceStateDefinition
import androidx.glance.text.Text
import com.harimu.app.MainActivity
import com.harimu.app.R
import com.harimu.app.core.widget.JobsWidgetState
import com.harimu.app.core.widget.WidgetDeepLink
import com.harimu.app.core.widget.WidgetKeys
import com.harimu.app.core.widget.WidgetSync
import com.harimu.app.core.widget.formatUpdatedAt
import com.harimu.app.core.widget.jobStatusLabel
import com.harimu.app.core.widget.readWidgetMap
import com.harimu.app.core.widget.toJobsWidgetState

/**
 * Widget "Job Berjalan" (2x2 sel, Glance, G2-C): job aktif + progres nyata
 * (dari `JobEntity.progressPercent`) + job terakhir selesai + jalan pintas
 * tool favorit (maks. 4, 2 per baris, hanya bila lebar >= 250dp).
 *
 * Tap judul → pusat Job (`HistoryRoute`). Tap jalan pintas → tool itu
 * (lewat `WidgetDeepLinkBus`, gate consent U-01 tetap berlaku). Tombol
 * "Muat Ulang" → sinkronisasi segera. `updatePeriodMillis = 0`: timer
 * sistem MATI — pembaruan digerakkan WorkManager + hook `JobManager`.
 */
class JobsWidget : GlanceAppWidget() {
    override val sizeMode: SizeMode = SizeMode.Responsive(
        setOf(DpSize(180.dp, 180.dp), DpSize(250.dp, 180.dp), DpSize(250.dp, 250.dp))
    )

    override val stateDefinition: GlanceStateDefinition<*> = PreferencesGlanceStateDefinition

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        provideContent {
            val size = LocalSize.current
            val state = currentState<androidx.datastore.preferences.core.Preferences>()
                .readWidgetMap(
                    listOf(
                        WidgetKeys.JOBS_ACTIVE_COUNT,
                        WidgetKeys.JOBS_ACTIVE_TITLE,
                        WidgetKeys.JOBS_ACTIVE_PROGRESS,
                        WidgetKeys.JOBS_ACTIVE_STATUS,
                        WidgetKeys.JOBS_LAST_TITLE,
                        WidgetKeys.JOBS_LAST_STATUS,
                        WidgetKeys.JOBS_FAVORITES,
                        WidgetKeys.JOBS_UPDATED_AT
                    )
                )
                .toJobsWidgetState(context.resources.configuration.locales[0].language == "en")
            JobsContent(context, state, size)
        }
    }

    @Composable
    private fun JobsContent(context: Context, state: JobsWidgetState, size: DpSize) {
        val openJobs = actionStartActivity(
            Intent(context, MainActivity::class.java),
            actionParametersOf(DEST_KEY to WidgetDeepLink.DEST_JOBS)
        )
        Column(
            modifier = GlanceModifier.fillMaxSize().background(widgetBackground).padding(12.dp)
        ) {
            Row(
                modifier = GlanceModifier.fillMaxWidth(),
                verticalAlignment = Alignment.Vertical.CenterVertically
            ) {
                Text(
                    text = context.getString(R.string.widget_jobs_title),
                    style = widgetTitleStyle,
                    modifier = GlanceModifier.defaultWeight().clickable(openJobs)
                )
                androidx.glance.Button(
                    text = context.getString(R.string.utility_refresh_btn),
                    onClick = actionRunCallback<RefreshWidgetAction>()
                )
            }
            Spacer(modifier = GlanceModifier.height(6.dp))
            when {
                state.activeTitle != null && state.activeStatus != null -> {
                    Text(
                        text = "${jobStatusLabel(state.activeStatus, state.isEnglish)} \u2022 ${state.activeTitle}",
                        style = widgetBodyStyle,
                        maxLines = 1
                    )
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    LinearProgressIndicator(
                        progress = (state.activeProgress / 100f).coerceIn(0f, 1f),
                        modifier = GlanceModifier.fillMaxWidth(),
                        color = widgetAccent,
                        backgroundColor = widgetSecondary
                    )
                    Spacer(modifier = GlanceModifier.height(2.dp))
                    Text(text = "${state.activeProgress}%", style = widgetSmallStyle)
                    if (state.activeCount > 1) {
                        Text(
                            text = context.getString(R.string.widget_jobs_more, state.activeCount - 1),
                            style = widgetSmallStyle
                        )
                    }
                }

                state.lastFinishedTitle != null && state.lastFinishedStatus != null -> {
                    Text(
                        text = context.getString(
                            R.string.widget_jobs_last,
                            state.lastFinishedTitle,
                            jobStatusLabel(state.lastFinishedStatus, state.isEnglish)
                        ),
                        style = widgetBodyStyle,
                        maxLines = 2
                    )
                }

                else -> {
                    Text(text = context.getString(R.string.widget_jobs_empty), style = widgetBodyStyle)
                }
            }
            if (size.width >= 250.dp && state.favorites.isNotEmpty()) {
                Spacer(modifier = GlanceModifier.height(8.dp))
                Text(text = context.getString(R.string.nav_favorites), style = widgetSmallStyle)
                Spacer(modifier = GlanceModifier.height(4.dp))
                Row(modifier = GlanceModifier.fillMaxWidth()) {
                    state.favorites.take(2).forEach { shortcut ->
                        androidx.glance.Button(
                            text = shortcut.title,
                            onClick = actionStartActivity(
                                Intent(context, MainActivity::class.java),
                                actionParametersOf(DEST_KEY to WidgetDeepLink.toolDestination(shortcut.toolId))
                            )
                        )
                    }
                }
                if (size.height >= 240.dp && state.favorites.size > 2) {
                    Spacer(modifier = GlanceModifier.height(4.dp))
                    Row(modifier = GlanceModifier.fillMaxWidth()) {
                        state.favorites.drop(2).take(2).forEach { shortcut ->
                            androidx.glance.Button(
                                text = shortcut.title,
                                onClick = actionStartActivity(
                                    Intent(context, MainActivity::class.java),
                                    actionParametersOf(DEST_KEY to WidgetDeepLink.toolDestination(shortcut.toolId))
                                )
                            )
                        }
                    }
                }
            }
            if (size.height >= 140.dp) {
                Spacer(modifier = GlanceModifier.height(6.dp))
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

    override fun onCompositionError(context: Context, glanceId: GlanceId, appWidgetId: Int, throwable: Throwable) {
        val remoteViews = RemoteViews(context.packageName, android.R.layout.simple_list_item_1)
        remoteViews.setTextViewText(android.R.id.text1, context.getString(R.string.widget_error))
        AppWidgetManager.getInstance(context).updateAppWidget(appWidgetId, remoteViews)
    }
}

/** Receiver widget Job — `onEnabled` memicu satu sinkronisasi agar widget terisi dalam hitungan detik setelah dipasang. */
class JobsWidgetReceiver : GlanceAppWidgetReceiver() {
    override val glanceAppWidget: GlanceAppWidget = JobsWidget()

    override fun onEnabled(context: Context) {
        super.onEnabled(context)
        WidgetSync.request(context)
    }
}

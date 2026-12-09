package com.jesusom.pulso.widget

import android.content.Context
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
import androidx.glance.layout.fillMaxHeight
import androidx.glance.layout.fillMaxSize
import androidx.glance.layout.fillMaxWidth
import androidx.glance.layout.height
import androidx.glance.layout.padding
import androidx.glance.layout.width
import androidx.glance.semantics.contentDescription
import androidx.glance.semantics.semantics
import androidx.glance.text.Text
import com.jesusom.pulso.PulsoApplication
import com.jesusom.pulso.R
import com.jesusom.pulso.core.Provider
import com.jesusom.pulso.core.ProviderStyle
import com.jesusom.pulso.core.SummaryProviderReading
import com.jesusom.pulso.core.SummaryQuotaValue
import com.jesusom.pulso.core.SummaryWidgetState
import com.jesusom.pulso.core.UsageWindow
import com.jesusom.pulso.core.countdownText
import com.jesusom.pulso.core.creditAmount
import com.jesusom.pulso.core.shortTime
import java.time.Instant

/** Codex, Copilot and Claude in one widget: rows when small, columns when wide, detail when tall. */
class SummaryWidget : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val services = (context.applicationContext as PulsoApplication).services
        provideContent {
            val (state, now) = rememberWidgetReading {
                SummaryWidgetState(services.cache.load(), services.cache.quotaDisplay, services.cache.summaryProviders) to Instant.now()
            }
            Content(state, now)
        }
    }

    @Composable
    private fun Content(state: SummaryWidgetState, now: Instant) {
        val context = LocalContext.current
        val size = LocalSize.current
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val layout = SummaryWidgetLayout.forSize(size, fontScale)
        val compact = layout == SummaryWidgetLayout.COMPACT
        val tight = compact && size.height / fontScale < 65.dp
        val codex = ProviderStyle.widgetAccent(Provider.CODEX)
        Box(
            modifier = when {
                tight -> widgetCard(context).padding(start = 8.dp, end = 8.dp, top = 6.dp, bottom = 8.dp)
                compact -> widgetCard(context).padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 12.dp)
                else -> widgetCard(context).padding(14.dp)
            },
        ) {
            Column(modifier = GlanceModifier.fillMaxSize()) {
                Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                    if (tight) {
                        Spacer(GlanceModifier.defaultWeight())
                    } else {
                        Text("PULSO", style = style(10f, codex, bold = true), modifier = GlanceModifier.defaultWeight())
                    }
                    RefreshButton("summary", codex, if (compact) null else context.getString(R.string.s_actualizar))
                }
                if (!tight) Spacer(GlanceModifier.height(if (compact) 2.dp else 6.dp))
                if (state.readings.isEmpty()) {
                    EmptyPanels(compact)
                } else {
                    when (layout) {
                        SummaryWidgetLayout.COMPACT -> CompactRows(state, now)
                        SummaryWidgetLayout.COLUMNS -> Columns(state, now)
                        SummaryWidgetLayout.DETAILED -> DetailedRows(state, now)
                    }
                }
            }
        }
    }

    /** Every panel is hidden in the app; the accounts and readings are untouched. */
    @Composable
    private fun EmptyPanels(compact: Boolean) {
        val context = LocalContext.current
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Text(context.getString(R.string.s_sin_paneles_visibles), style = style(12f, Color.White, bold = true))
            if (!compact) {
                Text(context.getString(R.string.s_tus_cuentas_siguen_conectadas_elige_que_pane), style = style(10f, Secondary))
            }
        }
    }

    private fun valueString(context: Context, value: SummaryQuotaValue) = when (value) {
        is SummaryQuotaValue.Percent -> "${value.value}%"
        is SummaryQuotaValue.Amount -> creditAmount(value.value)
        SummaryQuotaValue.Unavailable -> context.getString(R.string.s_sin_datos)
    }

    @Composable
    private fun ReadingDate(reading: SummaryProviderReading, now: Instant) {
        val context = LocalContext.current
        val updatedAt = reading.updatedAt
        if (updatedAt == null) {
            Text(context.getString(R.string.s_sin_lectura), style = style(10f, Secondary), maxLines = 1)
            return
        }
        val stale = reading.isStale(now)
        val prefix = context.getString(if (stale) R.string.s_sin_actualizar else R.string.s_lectura) + " "
        Text(prefix + shortTime(context, updatedAt), style = style(10f, if (stale) Warning else Secondary), maxLines = 1)
    }

    @Composable
    private fun CompactRows(state: SummaryWidgetState, now: Instant) {
        val context = LocalContext.current
        val size = LocalSize.current
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val showNames = size.width / fontScale >= 100.dp
        val fontSize = if (size.height / fontScale < 80.dp) 10f else 13f
        val noData = context.getString(R.string.s_sin_datos)
        Column(modifier = GlanceModifier.fillMaxSize()) {
            for (reading in state.readings) {
                val accent = ProviderStyle.widgetAccent(reading.provider)
                val value = reading.value(reading.windows.firstOrNull(), state.display)
                val unavailable = value == SummaryQuotaValue.Unavailable
                Row(
                    modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                    verticalAlignment = Alignment.CenterVertically,
                ) {
                    ProviderLogoImage(reading.provider, accent, description = if (showNames) null else reading.provider.title)
                    Spacer(GlanceModifier.width(5.dp))
                    if (showNames) {
                        Text(reading.provider.shortWidgetTitle, style = style(11f, Color.White, bold = true), maxLines = 1,
                            modifier = GlanceModifier.defaultWeight())
                    } else {
                        Spacer(GlanceModifier.defaultWeight())
                    }
                    Text(
                        if (unavailable) "—" else valueString(context, value),
                        style = style(fontSize, if (unavailable) Secondary else if (reading.isStale(now)) Warning else accent, bold = true),
                        modifier = if (unavailable) GlanceModifier.semantics { contentDescription = noData } else GlanceModifier,
                        maxLines = 1,
                    )
                }
            }
        }
    }

    @Composable
    private fun ResetLabel(window: UsageWindow, accent: Color, now: Instant, detailed: Boolean) {
        val context = LocalContext.current
        val reset = window.resetsAt
        when {
            reset == null -> Text(context.getString(R.string.s_sin_fecha_de_renovacion), style = style(10f, Secondary), maxLines = 1)
            reset <= now -> Text(context.getString(R.string.s_renovacion_pendiente), style = style(10f, Warning), maxLines = 1)
            else -> {
                Text("↻ " + countdownText(now, reset), style = style(10f, accent), maxLines = 1)
                if (detailed) Text(com.jesusom.pulso.core.dateAndTime(context, reset), style = style(10f, Secondary), maxLines = 1)
            }
        }
    }

    @Composable
    private fun Columns(state: SummaryWidgetState, now: Instant) {
        val context = LocalContext.current
        Row(modifier = GlanceModifier.fillMaxSize()) {
            for (reading in state.readings) {
                val accent = ProviderStyle.widgetAccent(reading.provider)
                val window = reading.windows.firstOrNull()
                Column(modifier = GlanceModifier.defaultWeight().fillMaxHeight().padding(end = 6.dp)) {
                    Row(verticalAlignment = Alignment.CenterVertically) {
                        ProviderLogoImage(reading.provider, accent)
                        Spacer(GlanceModifier.width(4.dp))
                        Text(reading.provider.shortWidgetTitle, style = style(11f, accent, bold = true), maxLines = 1)
                    }
                    Text(valueString(context, reading.value(window, state.display)), style = style(20f, Color.White, bold = true), maxLines = 1)
                    Text(window?.localizedTitle(context) ?: context.getString(R.string.s_sin_lectura), style = style(10f, Secondary), maxLines = 1)
                    if (window != null) ResetLabel(window, accent, now, detailed = false)
                    Spacer(GlanceModifier.defaultWeight())
                    ReadingDate(reading, now)
                }
            }
        }
    }

    @Composable
    private fun DetailedRows(state: SummaryWidgetState, now: Instant) {
        val context = LocalContext.current
        Column(modifier = GlanceModifier.fillMaxSize()) {
            for (reading in state.readings) {
                val accent = ProviderStyle.widgetAccent(reading.provider)
                Column(modifier = GlanceModifier.defaultWeight().fillMaxWidth()) {
                    Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                        ProviderLogoImage(reading.provider, accent, 16)
                        Spacer(GlanceModifier.width(6.dp))
                        Text(reading.provider.title, style = style(13f, accent, bold = true), maxLines = 1, modifier = GlanceModifier.defaultWeight())
                        ReadingDate(reading, now)
                    }
                    if (reading.windows.isEmpty()) {
                        Text(context.getString(R.string.s_sin_lectura_abre_pulso_para_consultar), style = style(11f, Secondary))
                    } else {
                        Row(modifier = GlanceModifier.fillMaxWidth()) {
                            for (window in reading.windows.take(2)) {
                                Column(modifier = GlanceModifier.defaultWeight()) {
                                    Text(window.localizedTitle(context), style = style(10f, Secondary), maxLines = 1)
                                    Text(
                                        valueString(context, reading.value(window, state.display)),
                                        style = style(16f, accent, bold = true), maxLines = 1,
                                    )
                                    window.complementPercent(state.display)?.let {
                                        Text("$it% ${state.display.complementNoun(context)}", style = style(10f, Secondary), maxLines = 1)
                                    }
                                    ResetLabel(window, accent, now, detailed = false)
                                }
                            }
                        }
                        reading.windows.firstOrNull { it.id == "copilot_credits" }?.let { credits ->
                            Text(
                                context.getString(
                                    R.string.s_usados_de_limite, amount(credits.used), amount(credits.limit),
                                ), style = style(10f, Secondary), maxLines = 1,
                            )
                            Text(
                                context.getString(R.string.s_restantes, amount(credits.remaining)) +
                                    (credits.reportedRemainingPercent?.takeIf { it in 0.0..100.0 }
                                        ?.let { " · " + context.getString(R.string.s_disponible_3, creditAmount(it)) } ?: ""),
                                style = style(10f, Secondary), maxLines = 1,
                            )
                        }
                    }
                }
                Spacer(GlanceModifier.height(6.dp))
            }
        }
    }

    private fun amount(value: Double?) = value?.takeIf { it.isFinite() && it >= 0 }?.let { creditAmount(it) } ?: "—"
}

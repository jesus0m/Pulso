package com.jesusom.pulso.widget

import android.appwidget.AppWidgetManager
import android.content.Context
import android.content.Intent
import androidx.compose.runtime.Composable
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.glance.GlanceId
import androidx.glance.GlanceModifier
import androidx.glance.LocalContext
import androidx.glance.LocalSize
import androidx.glance.appwidget.LinearProgressIndicator
import androidx.glance.appwidget.GlanceAppWidget
import androidx.glance.appwidget.GlanceAppWidgetReceiver
import androidx.glance.appwidget.SizeMode
import androidx.glance.appwidget.provideContent
import androidx.glance.layout.Alignment
import androidx.glance.layout.Box
import androidx.glance.layout.Column
import androidx.glance.layout.Row
import androidx.glance.layout.Spacer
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
import com.jesusom.pulso.core.QuotaDisplay
import com.jesusom.pulso.core.UsageSnapshot
import com.jesusom.pulso.core.UsageWindow
import com.jesusom.pulso.core.countdownText
import com.jesusom.pulso.core.creditAmount
import com.jesusom.pulso.core.dateAndTime
import com.jesusom.pulso.core.isStale
import com.jesusom.pulso.core.plainAmount
import com.jesusom.pulso.core.shortTime
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.launch
import java.time.Instant

internal class ProviderWidget(private val provider: Provider) : GlanceAppWidget() {
    override val sizeMode = SizeMode.Exact

    override suspend fun provideGlance(context: Context, id: GlanceId) {
        val services = (context.applicationContext as PulsoApplication).services
        provideContent {
            val (snapshot, display, now) = rememberWidgetReading {
                Triple(services.cache.load().firstOrNull { it.provider == provider }, services.cache.quotaDisplay, Instant.now())
            }
            Content(snapshot, display, now)
        }
    }

    @Composable
    private fun Content(snapshot: UsageSnapshot?, display: QuotaDisplay, now: Instant) {
        val context = LocalContext.current
        val size = LocalSize.current
        val fontScale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val layout = ProviderWidgetLayout.forSize(size, fontScale)
        val accent = ProviderStyle.widgetAccent(provider)
        val window = snapshot?.windows?.firstOrNull()
        val quota = ProviderWidgetQuota.from(window, display, now)
        val renewalPending = quota.renewalPending
        val stale = snapshot == null || isStale(snapshot, now)

        val amount = quota.percent?.let { "$it%" } ?: quota.amount?.let(::creditAmount) ?: "—"
        val detail = when {
            renewalPending -> context.getString(R.string.s_renovacion_pendiente)
            window == null || amount == "—" -> context.getString(R.string.s_cuota_desconocida)
            else -> window.complementPercent(display)?.let {
                context.getString(R.string.s_s, display.headlineNoun(context), it, display.complementNoun(context))
            } ?: "${quota.mode.headlineNoun(context)} · ${window.localizedTitle(context)}"
        }
        Box(
            modifier = when (layout) {
                ProviderWidgetLayout.SHORT -> widgetCard(context)
                ProviderWidgetLayout.COMPACT -> widgetCard(context).padding(start = 12.dp, end = 12.dp, top = 9.dp, bottom = 12.dp)
                else -> widgetCard(context).padding(14.dp)
            },
        ) {
            when (layout) {
                ProviderWidgetLayout.SHORT -> Short(snapshot, window, quota, amount, accent, stale, now)
                ProviderWidgetLayout.COMPACT -> Compact(snapshot, window, quota, amount, accent, stale, now)
                ProviderWidgetLayout.STANDARD -> Primary(snapshot, window, amount, detail, accent, stale, renewalPending, now)
                ProviderWidgetLayout.WIDE -> if (window == null) {
                    Compact(snapshot, window, quota, amount, accent, stale, now)
                } else {
                    Row(modifier = GlanceModifier.fillMaxSize()) {
                        Box(GlanceModifier.defaultWeight()) { Primary(snapshot, window, amount, detail, accent, stale, renewalPending, now) }
                        Spacer(GlanceModifier.width(12.dp))
                        Box(GlanceModifier.defaultWeight()) { Details(snapshot, window, display, accent, now, limit = 1) }
                    }
                }
                ProviderWidgetLayout.TALL -> Column(modifier = GlanceModifier.fillMaxSize()) {
                    Box(GlanceModifier.fillMaxWidth().height(150.dp * fontScale)) {
                        Primary(snapshot, window, amount, detail, accent, stale, renewalPending, now)
                    }
                    Spacer(GlanceModifier.height(10.dp))
                    Details(snapshot, window, display, accent, now, limit = ((size.height.value / fontScale - 190) / 56).toInt().coerceIn(1, 5))
                }
            }
        }
    }

    @Composable
    private fun Short(
        snapshot: UsageSnapshot?, window: UsageWindow?, quota: ProviderWidgetQuota,
        amount: String, accent: Color, stale: Boolean, now: Instant,
    ) {
        val context = LocalContext.current
        val size = LocalSize.current
        val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val details = ShortWidgetDetails.forSize(size, scale)
        val spaced = details == ShortWidgetDetails.SPACED
        val inset = if (spaced) 14.dp else 11.dp
        val bottom = when {
            spaced -> 13.dp
            size.height < 72.dp -> 6.dp
            else -> 9.dp
        }
        val status = when {
            quota.renewalPending -> context.getString(R.string.s_renovacion_pendiente)
            amount == "—" -> context.getString(R.string.s_sin_datos)
            else -> null
        }
        Column(
            modifier = GlanceModifier.fillMaxSize().padding(
                start = inset, end = inset, top = if (spaced) 8.dp else 5.dp, bottom = bottom,
            ),
        ) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (size.width / scale >= 125.dp) {
                    ProviderLogoImage(provider, accent, 12)
                    Spacer(GlanceModifier.width(4.dp))
                }
                Text(provider.shortWidgetTitle, style = style(10f, accent, bold = true), maxLines = 1,
                    modifier = GlanceModifier.defaultWeight())
                RefreshButton(provider.raw, accent)
            }
            Box(modifier = GlanceModifier.fillMaxWidth().defaultWeight(), contentAlignment = Alignment.CenterStart) {
                if (status != null) {
                    Text(status, style = style(10f, if (quota.renewalPending) Warning else Secondary), maxLines = 1)
                } else {
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        Row(verticalAlignment = Alignment.CenterVertically) {
                            val label = quota.mode.headlineNoun(context)
                            Text(amount, style = style(if (amount.length > 6) 13f else 16f,
                                if (stale) Warning else Color.White, bold = true), maxLines = 1)
                            Spacer(GlanceModifier.width(if (spaced) 5.dp else 4.dp))
                            Text(label, style = style(9f, Secondary), maxLines = 1)
                        }
                        if (details != ShortWidgetDetails.ESSENTIAL) {
                            quota.percent?.let { QuotaBar(it, accent, stale, slim = true) }
                            CreditLine(window, short = true, topGap = if (spaced) 3.dp else 0.dp)
                            if (snapshot != null) {
                                if (spaced) Spacer(GlanceModifier.height(4.dp))
                                ShortReadingTime(snapshot, window, now, accent, stale)
                            }
                        }
                    }
                }
            }
        }
    }

    @Composable
    private fun ShortReadingTime(snapshot: UsageSnapshot, window: UsageWindow?, now: Instant, accent: Color, stale: Boolean) {
        val context = LocalContext.current
        val reset = window?.resetsAt?.takeIf { it > now }
        if (reset == null) {
            ReadingTime(snapshot, stale)
        } else {
            val countdown = countdownText(now, reset)
            val resetLabel = "${context.getString(R.string.s_renueva_en)} $countdown"
            val time = shortTime(context, snapshot.updatedAt)
            val readingLabel = readingTimeLabel(context, time, stale)
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                Text(if (LocalSize.current.width / context.resources.configuration.fontScale >= 155.dp) resetLabel else "↻ $countdown",
                    style = style(9f, accent), maxLines = 1,
                    modifier = GlanceModifier.defaultWeight().semantics { contentDescription = resetLabel })
                Spacer(GlanceModifier.width(3.dp))
                Text(time, style = style(9f, if (stale) Warning else Secondary), maxLines = 1,
                    modifier = GlanceModifier.semantics { contentDescription = readingLabel })
            }
        }
    }

    @Composable
    private fun Compact(
        snapshot: UsageSnapshot?, window: UsageWindow?, quota: ProviderWidgetQuota,
        amount: String, accent: Color, stale: Boolean, now: Instant,
    ) {
        val context = LocalContext.current
        val size = LocalSize.current
        val scale = context.resources.configuration.fontScale.coerceAtLeast(1f)
        val textWidth = size.width / scale
        val textHeight = size.height / scale
        val status = when {
            quota.renewalPending -> context.getString(R.string.s_renovacion_pendiente)
            amount == "—" -> context.getString(R.string.s_sin_datos)
            else -> null
        }
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                if (textWidth >= 110.dp) {
                    ProviderLogoImage(provider, accent)
                    Spacer(GlanceModifier.width(4.dp))
                }
                Text(provider.shortWidgetTitle, style = style(11f, accent, bold = true), maxLines = 1,
                    modifier = GlanceModifier.defaultWeight())
                RefreshButton(provider.raw, accent)
            }
            Box(
                modifier = GlanceModifier.fillMaxWidth().defaultWeight(),
                contentAlignment = Alignment.CenterStart,
            ) {
                if (status != null) {
                    Text(status, style = style(12f, if (quota.renewalPending) Warning else Secondary), maxLines = 2)
                } else {
                    Column(modifier = GlanceModifier.fillMaxWidth()) {
                        val fontSize = if (textWidth < 85.dp || textHeight < 75.dp || amount.length > 6) 16f else 27f
                        Text(amount, style = style(fontSize, if (stale) Warning else Color.White, bold = true), maxLines = 1)
                        Text(quota.mode.headlineNoun(context), style = style(10f, Secondary), maxLines = 1)
                        if (textHeight >= 100.dp) {
                            quota.percent?.let { QuotaBar(it, accent, stale) }
                            Spacer(GlanceModifier.height(5.dp))
                            if (textHeight >= 120.dp && textWidth >= 110.dp) {
                                CreditLine(window, short = textWidth < 150.dp)
                            }
                            window?.resetsAt?.takeIf { it > now }?.let { reset ->
                                val countdown = countdownText(now, reset)
                                val prefix = if (textWidth >= 120.dp) context.getString(R.string.s_renueva_en) else "↻"
                                Text("$prefix $countdown", style = style(10f, accent), maxLines = 1)
                            }
                        }
                    }
                }
            }
            if (snapshot != null && textHeight >= 155.dp) ReadingTime(snapshot, stale)
        }
    }

    @Composable
    private fun QuotaBar(percent: Int, accent: Color, stale: Boolean, slim: Boolean = false) {
        Spacer(GlanceModifier.height(if (slim) 2.dp else 5.dp))
        LinearProgressIndicator(
            progress = percent / 100f,
            modifier = GlanceModifier.fillMaxWidth().height(if (slim) 3.dp else 4.dp),
            color = cp(if (stale) Warning else accent),
            backgroundColor = cp(accent.copy(alpha = 0.18f)),
        )
    }

    @Composable
    private fun CreditLine(window: UsageWindow?, short: Boolean, topGap: Dp = 0.dp) {
        if (window?.id == "copilot_credits") {
            val used = window.used.validQuotaAmount()?.let(::creditAmount)
            val limit = window.limit.validQuotaAmount()?.let(::creditAmount)
            if (used != null && limit != null) {
                val context = LocalContext.current
                val label = context.getString(R.string.s_usados_de_limite, used, limit)
                val ratio = "$used / $limit"
                val shortLabel = if (LocalSize.current.width / context.resources.configuration.fontScale >= 140.dp) {
                    context.getString(R.string.s_consumidos_3, ratio)
                } else ratio
                if (topGap > 0.dp) Spacer(GlanceModifier.height(topGap))
                Text(
                    if (short) shortLabel else label,
                    style = style(if (short) 9f else 10f, Secondary), maxLines = 1,
                    modifier = if (short) GlanceModifier.semantics { contentDescription = label } else GlanceModifier,
                )
            }
        }
    }

    private fun readingTimeLabel(context: Context, time: String, stale: Boolean): String =
        "${context.getString(if (stale) R.string.s_sin_actualizar else R.string.s_actualizado)} $time"

    @Composable
    private fun ReadingTime(snapshot: UsageSnapshot, stale: Boolean) {
        val context = LocalContext.current
        Text(readingTimeLabel(context, shortTime(context, snapshot.updatedAt), stale),
            style = style(10f, if (stale) Warning else Secondary), maxLines = 1)
    }

    @Composable
    private fun Primary(
        snapshot: UsageSnapshot?, window: UsageWindow?, amount: String, detail: String, accent: Color,
        stale: Boolean, renewalPending: Boolean, now: Instant,
    ) {
        val context = LocalContext.current
        Column(modifier = GlanceModifier.fillMaxSize()) {
            Row(modifier = GlanceModifier.fillMaxWidth(), verticalAlignment = Alignment.CenterVertically) {
                ProviderLogoImage(provider, accent)
                Spacer(GlanceModifier.width(4.dp))
                Text(provider.shortWidgetTitle, style = style(11f, accent, bold = true), maxLines = 1,
                    modifier = GlanceModifier.defaultWeight())
                RefreshButton(provider.raw, accent)
            }
            Spacer(GlanceModifier.defaultWeight())
            Text(amount, style = style(36f, Color.White, bold = true), maxLines = 1)
            Text(detail, style = style(11f, Secondary), maxLines = 2)
            val reset = window?.resetsAt
            if (reset != null) {
                if (reset > now && !renewalPending) {
                    Text(
                        context.getString(R.string.s_renueva_en) + " " + countdownText(now, reset),
                        style = style(10f, accent), maxLines = 1,
                    )
                }
                Text(
                    (if (renewalPending) context.getString(R.string.s_renovacion_prevista) else context.getString(R.string.s_renovacion_2)) +
                        ": " + dateAndTime(context, reset),
                    style = style(9f, Secondary), maxLines = 1,
                )
            }
            Spacer(GlanceModifier.defaultWeight())
            if (snapshot != null) {
                ReadingTime(snapshot, stale)
            } else {
                Text(context.getString(R.string.s_sin_datos), style = style(11f, Secondary))
            }
        }
    }

    @Composable
    private fun Details(
        snapshot: UsageSnapshot?, window: UsageWindow?, display: QuotaDisplay,
        accent: Color, now: Instant, limit: Int,
    ) {
        val context = LocalContext.current
        Column(modifier = GlanceModifier.fillMaxSize()) {
            if (window != null && window.id == "copilot_credits" && window.resetsAt?.let { it <= now } != true) {
                Text(context.getString(R.string.s_creditos_del_mes_2), style = style(10f, accent, bold = true))
                window.used.validQuotaAmount()?.let { Text(context.getString(R.string.s_consumidos_3, creditAmount(it)), style = style(11f, Color.White)) }
                window.limit.validQuotaAmount()?.let { Text(context.getString(R.string.s_de_limite, creditAmount(it)), style = style(11f, Color.White)) }
                window.remaining.validQuotaAmount()?.let { Text(context.getString(R.string.s_restantes, creditAmount(it)), style = style(11f, Color.White)) }
                window.reportedRemainingPercent?.takeIf { it in 0.0..100.0 }?.let {
                    Text(context.getString(R.string.s_disponible_3, plainAmount(it, 1)), style = style(10f, accent))
                }
                Spacer(GlanceModifier.height(6.dp))
            }
            for (extra in snapshot?.windows.orEmpty().drop(1).take(limit)) {
                Column(modifier = GlanceModifier.padding(bottom = 6.dp)) {
                    Text(extra.localizedTitle(context), style = style(11f, Color.White, bold = true), maxLines = 1)
                    if (extra.resetsAt?.let { it <= now } == true) {
                        Text(context.getString(R.string.s_renovacion_pendiente), style = style(10f, Warning))
                    } else {
                        Text(
                            extra.displayedPercent(display)?.let { "$it% ${display.headlineNoun(context)}" }
                                ?: context.getString(R.string.s_cuota_desconocida),
                            style = style(14f, accent, bold = true), maxLines = 1,
                        )
                        extra.complementPercent(display)?.let {
                            Text("$it% ${display.complementNoun(context)}", style = style(10f, Secondary))
                        }
                        extra.resetsAt?.let { Text(countdownText(now, it), style = style(10f, Secondary)) }
                    }
                }
            }
            if (snapshot?.windows?.size == 1 && window?.id != "copilot_credits") {
                Text(window?.localizedTitle(context) ?: context.getString(R.string.s_ultima_lectura), style = style(11f, Secondary))
            }
        }
    }
}

/** Refreshes from the providers when the system asks for an update, then redraws. */
abstract class PulsoWidgetReceiver : GlanceAppWidgetReceiver() {
    override fun onUpdate(context: Context, appWidgetManager: AppWidgetManager, appWidgetIds: IntArray) {
        super.onUpdate(context, appWidgetManager, appWidgetIds)
        // goAsync() is null when Glance already handles this broadcast asynchronously.
        val pending = goAsync()
        CoroutineScope(Dispatchers.Default).launch {
            try {
                (context.applicationContext as PulsoApplication).services.widgetRefresh.refresh()
                PulsoWidgets.updateNow(context)
            } catch (e: kotlinx.coroutines.CancellationException) {
                throw e
            } catch (_: Exception) {
                // A failed refresh keeps the stored reading; the widget is redrawn from the cache.
            } finally {
                pending?.finish()
            }
        }
    }

    override fun onReceive(context: Context, intent: Intent) = super.onReceive(context, intent)
}

class CodexWidgetReceiver : PulsoWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ProviderWidget(Provider.CODEX) }
class CopilotWidgetReceiver : PulsoWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ProviderWidget(Provider.COPILOT) }
class ClaudeWidgetReceiver : PulsoWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = ProviderWidget(Provider.CLAUDE) }
class SummaryWidgetReceiver : PulsoWidgetReceiver() { override val glanceAppWidget: GlanceAppWidget = SummaryWidget() }

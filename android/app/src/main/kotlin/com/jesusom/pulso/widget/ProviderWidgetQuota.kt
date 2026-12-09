package com.jesusom.pulso.widget

import com.jesusom.pulso.core.QuotaDisplay
import com.jesusom.pulso.core.UsageWindow
import java.time.Instant

internal data class ProviderWidgetQuota(
    val mode: QuotaDisplay,
    val percent: Int? = null,
    val amount: Double? = null,
    val renewalPending: Boolean = false,
) {
    companion object {
        fun from(window: UsageWindow?, mode: QuotaDisplay, now: Instant): ProviderWidgetQuota {
            if (window == null) return ProviderWidgetQuota(mode)
            if (window.resetsAt?.let { it <= now } == true) return ProviderWidgetQuota(mode, renewalPending = true)
            window.displayedPercent(mode)?.let { return ProviderWidgetQuota(mode, percent = it) }
            if (mode == QuotaDisplay.REMAINING) {
                window.remaining.validQuotaAmount()?.let { return ProviderWidgetQuota(mode, amount = it) }
            }
            return ProviderWidgetQuota(QuotaDisplay.USED, amount = window.used.validQuotaAmount())
        }
    }
}

internal fun Double?.validQuotaAmount(): Double? = this?.takeIf { it.isFinite() && it >= 0 }

package com.jesusom.pulso

import com.jesusom.pulso.core.QuotaDisplay
import com.jesusom.pulso.core.UsageWindow
import com.jesusom.pulso.widget.ProviderWidgetQuota
import java.time.Instant
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Assert.assertTrue
import org.junit.Test

class ProviderWidgetQuotaTests {
    private val now = Instant.parse("2026-11-28T16:00:00Z")
    private val credits = UsageWindow("copilot_credits", "Créditos del mes", 28.0, 100.0, now.plusSeconds(3600))

    @Test fun creditPercentageKeepsTheSelectedMeaning() {
        assertEquals(ProviderWidgetQuota(QuotaDisplay.REMAINING, percent = 72),
            ProviderWidgetQuota.from(credits, QuotaDisplay.REMAINING, now))
        assertEquals(ProviderWidgetQuota(QuotaDisplay.USED, percent = 28),
            ProviderWidgetQuota.from(credits, QuotaDisplay.USED, now))
    }

    @Test fun amountsWithoutAPercentageKeepTheirActualMeaning() {
        val noLimit = credits.copy(limit = null, remaining = 72.0)
        assertEquals(ProviderWidgetQuota(QuotaDisplay.REMAINING, amount = 72.0),
            ProviderWidgetQuota.from(noLimit, QuotaDisplay.REMAINING, now))
        assertEquals(ProviderWidgetQuota(QuotaDisplay.USED, amount = 28.0),
            ProviderWidgetQuota.from(noLimit.copy(remaining = null), QuotaDisplay.REMAINING, now))
        assertNull(ProviderWidgetQuota.from(noLimit.copy(used = Double.NaN, remaining = null), QuotaDisplay.REMAINING, now).amount)
    }

    @Test fun expiredQuotaIsPendingNotZeroOrAnOldPercentage() {
        val expired = ProviderWidgetQuota.from(credits.copy(resetsAt = now), QuotaDisplay.REMAINING, now)
        assertTrue(expired.renewalPending)
        assertNull(expired.percent)
        assertNull(expired.amount)
    }
}

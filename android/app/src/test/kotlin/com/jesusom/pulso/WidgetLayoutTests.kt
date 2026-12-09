package com.jesusom.pulso

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp
import com.jesusom.pulso.widget.ProviderWidgetLayout
import com.jesusom.pulso.widget.ShortWidgetDetails
import com.jesusom.pulso.widget.SummaryWidgetLayout
import org.junit.Assert.assertEquals
import org.junit.Test

class WidgetLayoutTests {
    @Test fun smallWidgetsUseCompactLayouts() {
        val compact = DpSize(172.dp, 224.dp)
        assertEquals(ProviderWidgetLayout.COMPACT, ProviderWidgetLayout.forSize(compact, 1f))
        for (size in listOf(DpSize(110.dp, 110.dp), compact, DpSize(250.dp, 110.dp))) {
            assertEquals(SummaryWidgetLayout.COMPACT, SummaryWidgetLayout.forSize(size, 1f))
        }
    }

    @Test fun aLargerFontUsesCompactLayoutsWhenDetailsWouldNotFit() {
        val size = DpSize(260.dp, 220.dp)
        assertEquals(ProviderWidgetLayout.WIDE, ProviderWidgetLayout.forSize(size, 1f))
        assertEquals(SummaryWidgetLayout.COLUMNS, SummaryWidgetLayout.forSize(size, 1f))
        assertEquals(ProviderWidgetLayout.SHORT, ProviderWidgetLayout.forSize(size, 2f))
        assertEquals(SummaryWidgetLayout.COMPACT, SummaryWidgetLayout.forSize(size, 2f))
    }

    @Test fun oneRowProviderWidgetsPreserveDetailsAtTheirMinimumSize() {
        val size = DpSize(110.dp, 84.dp)
        assertEquals(ProviderWidgetLayout.SHORT, ProviderWidgetLayout.forSize(size, 1f))
        assertEquals(ProviderWidgetLayout.SHORT, ProviderWidgetLayout.forSize(DpSize(172.dp, 114.dp), 1f))
        assertEquals(ShortWidgetDetails.FULL, ShortWidgetDetails.forSize(size, 1f))
        assertEquals(ShortWidgetDetails.ESSENTIAL, ShortWidgetDetails.forSize(size, 2f))
        assertEquals(ShortWidgetDetails.ESSENTIAL, ShortWidgetDetails.forSize(DpSize(110.dp, 83.dp), 1f))
    }

    @Test fun oneRowProviderWidgetsAddSpacingOnlyWhenTheTextFits() {
        val size = DpSize(172.dp, 114.dp)
        assertEquals(ShortWidgetDetails.SPACED, ShortWidgetDetails.forSize(size, 1f))
        assertEquals(ShortWidgetDetails.SPACED, ShortWidgetDetails.forSize(DpSize(140.dp, 100.dp), 1f))
        assertEquals(ShortWidgetDetails.FULL, ShortWidgetDetails.forSize(DpSize(139.dp, 100.dp), 1f))
        assertEquals(ShortWidgetDetails.FULL, ShortWidgetDetails.forSize(DpSize(140.dp, 99.dp), 1f))
        assertEquals(ShortWidgetDetails.FULL, ShortWidgetDetails.forSize(size, 1.15f))
    }

    @Test fun largerWidgetsKeepTheirDetailedLayouts() {
        assertEquals(ProviderWidgetLayout.STANDARD, ProviderWidgetLayout.forSize(DpSize(172.dp, 320.dp), 1f))
        val large = DpSize(260.dp, 320.dp)
        assertEquals(ProviderWidgetLayout.TALL, ProviderWidgetLayout.forSize(large, 1f))
        assertEquals(SummaryWidgetLayout.DETAILED, SummaryWidgetLayout.forSize(large, 1f))
    }
}

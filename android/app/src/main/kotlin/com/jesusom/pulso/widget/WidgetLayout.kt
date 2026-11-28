package com.jesusom.pulso.widget

import androidx.compose.ui.unit.DpSize
import androidx.compose.ui.unit.dp

internal enum class ProviderWidgetLayout {
    SHORT, COMPACT, STANDARD, WIDE, TALL;

    companion object {
        fun forSize(size: DpSize, fontScale: Float): ProviderWidgetLayout {
            val textHeight = size.height / fontScale.coerceAtLeast(1f)
            return when {
                textHeight < 125.dp -> SHORT
                size.width < 150.dp || textHeight < 150.dp -> COMPACT
                size.width < 180.dp && textHeight < 250.dp -> COMPACT
                size.width >= 240.dp && textHeight >= 250.dp -> TALL
                size.width >= 240.dp -> WIDE
                else -> STANDARD
            }
        }
    }
}

internal enum class ShortWidgetDetails {
    ESSENTIAL, FULL, SPACED;

    companion object {
        fun forSize(size: DpSize, fontScale: Float): ShortWidgetDetails {
            val scale = fontScale.coerceAtLeast(1f)
            val textHeight = size.height / scale
            val textWidth = size.width / scale
            return when {
                textHeight < 84.dp || textWidth < 110.dp -> ESSENTIAL
                textHeight >= 100.dp && textWidth >= 140.dp -> SPACED
                else -> FULL
            }
        }
    }
}

internal enum class SummaryWidgetLayout {
    COMPACT, COLUMNS, DETAILED;

    companion object {
        fun forSize(size: DpSize, fontScale: Float): SummaryWidgetLayout {
            val scale = fontScale.coerceAtLeast(1f)
            return when {
                size.width / scale >= 240.dp && size.height / scale >= 320.dp -> DETAILED
                size.width / scale >= 250.dp && size.height / scale >= 150.dp -> COLUMNS
                else -> COMPACT
            }
        }
    }
}

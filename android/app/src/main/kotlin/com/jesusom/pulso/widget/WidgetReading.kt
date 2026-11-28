package com.jesusom.pulso.widget

import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.datastore.preferences.core.longPreferencesKey
import androidx.glance.currentState

internal val widgetReadingRevision = longPreferencesKey("readingRevision")

@Composable
internal fun <T> rememberWidgetReading(read: () -> T): T {
    val revision = currentState(widgetReadingRevision)
    return remember(revision) { read() }
}

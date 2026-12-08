package com.example.dayowl.ui.components

import android.os.SystemClock
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableLongStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import kotlinx.coroutines.delay
import java.util.Locale

/** elapsedRealtime(), refreshed every [intervalMs]: for durations and "last heard" checks. */
@Composable
fun rememberNow(intervalMs: Long = 1000): Long {
    var now by remember { mutableLongStateOf(SystemClock.elapsedRealtime()) }
    LaunchedEffect(intervalMs) {
        while (true) {
            now = SystemClock.elapsedRealtime()
            delay(intervalMs)
        }
    }
    return now
}

/** "hh:mm:ss" since [startedAt] (an elapsedRealtime() value), ticking once a second. */
@Composable
fun rememberElapsed(startedAt: Long?): String {
    val now = rememberNow()
    return formatElapsed(if (startedAt == null) 0 else now - startedAt)
}

fun formatElapsed(millis: Long): String {
    val s = (millis / 1000).coerceAtLeast(0)
    return String.format(Locale.ROOT, "%02d:%02d:%02d", s / 3600, s / 60 % 60, s % 60)
}

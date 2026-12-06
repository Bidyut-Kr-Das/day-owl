package com.example.dayowl.ui.join

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.sin

/**
 * Expanding sonar rings plus a slow orbiting dot around [content]. Shown only while discovery is
 * actually running; it does not represent any host that has been found.
 */
@Composable
fun RadarSearchingView(
    modifier: Modifier = Modifier,
    waveColor: Color = MaterialTheme.colorScheme.primary,
    baseSize: Dp = 260.dp,
    content: @Composable BoxScope.() -> Unit = {}
) {
    val transition = rememberInfiniteTransition(label = "Radar")
    val waves = (0 until 3).map { i ->
        transition.animateFloat(
            initialValue = 0f,
            targetValue = 1f,
            animationSpec = infiniteRepeatable(tween(2400, delayMillis = i * 800, easing = LinearEasing)),
            label = "Wave$i"
        )
    }
    val orbit by transition.animateFloat(
        initialValue = 0f,
        targetValue = 1f,
        animationSpec = infiniteRepeatable(tween(6000, easing = LinearEasing)),
        label = "Orbit"
    )

    Box(modifier.size(baseSize), contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val maxR = size.minDimension / 2
            drawCircle(waveColor.copy(alpha = 0.18f), maxR * 0.92f, style = Stroke(1.dp.toPx()))
            waves.forEach { w ->
                val p = w.value
                drawCircle(waveColor, maxR * (0.35f + 0.65f * p), alpha = (1f - p) * 0.6f, style = Stroke(2.dp.toPx()))
            }
            val a = orbit * 2 * PI
            drawCircle(
                waveColor,
                4.dp.toPx(),
                Offset(center.x + maxR * 0.92f * cos(a).toFloat(), center.y + maxR * 0.92f * sin(a).toFloat())
            )
        }
        content()
    }
}

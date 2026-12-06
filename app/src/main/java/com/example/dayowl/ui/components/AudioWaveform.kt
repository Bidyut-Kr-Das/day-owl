package com.example.dayowl.ui.components

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.semantics.clearAndSetSemantics
import kotlin.math.PI
import kotlin.math.sin

/**
 * Decorative equaliser bars. They are NOT driven by the audio and must never sit next to anything
 * that would make them read as a level meter. [active] only settles them flat when audio stops
 * arriving, which the caller knows from real state.
 */
@Composable
fun AudioWaveform(
    modifier: Modifier = Modifier,
    active: Boolean = true,
    color: Color = MaterialTheme.colorScheme.primary,
    bars: Int = 40
) {
    val t by rememberInfiniteTransition(label = "Wave").animateFloat(
        0f, 1f, infiniteRepeatable(tween(1800, easing = LinearEasing)), label = "WavePhase"
    )
    val energy by animateFloatAsState(if (active) 1f else 0f, tween(600), label = "WaveEnergy")
    Canvas(modifier.clearAndSetSemantics {}) {
        val step = size.width / bars
        val barW = step * 0.45f
        for (i in 0 until bars) {
            val envelope = sin(PI * (i + 0.5) / bars).toFloat()
            val motion = 0.5f + 0.25f * sin(2 * PI * (t + i * 0.07)).toFloat() +
                0.25f * sin(2 * PI * (2 * t + i * 0.13)).toFloat()
            val h = size.height * (0.12f + 0.88f * envelope * motion * energy)
            drawRoundRect(
                color.copy(alpha = 0.5f + 0.5f * envelope),
                Offset(i * step + (step - barW) / 2, (size.height - h) / 2),
                Size(barW, h),
                CornerRadius(barW / 2)
            )
        }
    }
}

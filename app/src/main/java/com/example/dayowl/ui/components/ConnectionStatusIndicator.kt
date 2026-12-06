package com.example.dayowl.ui.components

import androidx.compose.animation.animateColorAsState
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.draw.drawBehind
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.unit.dp
import com.example.dayowl.ui.theme.Live
import com.example.dayowl.ui.theme.Spacing

/**
 * LIVE: streaming now. PENDING: connecting or searching. WARNING: late heartbeat or reconnecting.
 * ERROR: failed or disconnected. IDLE: nothing running. Callers choose the tone from real state only.
 */
enum class StatusTone { LIVE, PENDING, WARNING, ERROR, IDLE }

@Composable
fun StatusTone.color(): Color = when (this) {
    StatusTone.LIVE -> Live
    StatusTone.PENDING -> MaterialTheme.colorScheme.primary
    StatusTone.WARNING -> MaterialTheme.colorScheme.tertiary
    StatusTone.ERROR -> MaterialTheme.colorScheme.error
    StatusTone.IDLE -> MaterialTheme.colorScheme.onSurfaceVariant
}

/** A glowing status dot. Pulses for every tone except IDLE and ERROR, which are at rest. */
@Composable
fun StatusDot(tone: StatusTone, modifier: Modifier = Modifier) {
    val color by animateColorAsState(tone.color(), label = "StatusColor")
    val pulsing = tone != StatusTone.IDLE && tone != StatusTone.ERROR
    val pulse by rememberInfiniteTransition(label = "StatusPulse").animateFloat(
        1f, 0.35f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "Pulse"
    )
    val glow = if (pulsing) pulse else 0.6f
    Box(
        modifier
            .size(8.dp)
            .drawBehind {
                drawCircle(
                    Brush.radialGradient(listOf(color.copy(alpha = 0.55f * glow), Color.Transparent)),
                    radius = size.minDimension * 1.6f
                )
            }
            .clip(CircleShape)
            .background(color.copy(alpha = if (pulsing) 0.5f + 0.5f * pulse else 1f))
    )
}

@Composable
fun ConnectionStatusIndicator(
    text: String,
    tone: StatusTone,
    modifier: Modifier = Modifier,
    chip: Boolean = false
) {
    Row(
        modifier = modifier.then(
            if (chip) Modifier
                .clip(CircleShape)
                .background(MaterialTheme.colorScheme.surfaceContainerHigh.copy(alpha = 0.92f))
                .padding(horizontal = 12.dp, vertical = 6.dp)
            else Modifier
        ),
        verticalAlignment = Alignment.CenterVertically,
        horizontalArrangement = Arrangement.spacedBy(Spacing.sm)
    ) {
        if (tone != StatusTone.IDLE) StatusDot(tone)
        Text(
            text,
            style = MaterialTheme.typography.labelLarge,
            color = if (chip || tone == StatusTone.IDLE) MaterialTheme.colorScheme.onSurface else tone.color()
        )
    }
}

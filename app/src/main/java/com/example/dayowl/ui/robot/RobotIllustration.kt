package com.example.dayowl.ui.robot

import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.keyframes
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.CornerRadius
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.geometry.Size
import androidx.compose.ui.graphics.Brush
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// An asset, not a themed surface: identical on either scheme, and matched to the GLB's materials.
private val Shell = Color(0xFF3B3F50)
private val ShellDark = Color(0xFF1C1E27)
private val Visor = Color(0xFF07080B)
private val Eye = Color(0xFFE8F0FF)
private val EyeGlow = Color(0xFF7FA8FF)

/**
 * The 2D robot: the fallback when no GLB is bundled or 3D cannot start. Every state it shows is
 * actually drawn (the arm really waves, the eyes really close), so it never claims a motion it
 * does not perform.
 */
@Composable
internal fun RobotIllustration(state: RobotAnimationState, prop: RobotProp, size: Dp, modifier: Modifier = Modifier) {
    val transition = rememberInfiniteTransition(label = "Robot2D")
    val t by transition.animateFloat(0f, 1f, infiniteRepeatable(tween(4000, easing = LinearEasing)), label = "Clock")
    val naturalBlink by transition.animateFloat(
        1f, 1f,
        infiniteRepeatable(keyframes { durationMillis = 4200; 1f at 3900; 0.1f at 4000; 1f at 4100 }),
        label = "Blink"
    )
    val glow = MaterialTheme.colorScheme.primary
    val blink = if (state == RobotAnimationState.BLINK) 0.1f else naturalBlink

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension
            drawStage(glow)
            when (prop) {
                RobotProp.SPEAKER -> {
                    drawSpeaker(t)
                    translate(top = -w * 0.17f) { scale(0.72f) { drawRobot(state, t, blink, headphones = true) } }
                }
                RobotProp.TRANSMITTER -> {
                    translate(left = -w * 0.12f) { scale(0.85f) { drawRobot(state, t, blink) } }
                    drawTransmitter(glow, t)
                }
                RobotProp.BINOCULARS -> drawRobot(state, t, blink, binoculars = true)
                RobotProp.HEADPHONES -> drawRobot(state, t, blink, headphones = true)
                RobotProp.NONE -> drawRobot(state, t, blink)
            }
        }
        if (state == RobotAnimationState.THINKING) {
            Text(
                "?",
                fontSize = (size.value * 0.2f).sp,
                color = MaterialTheme.colorScheme.onSurface,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = -size * 0.08f)
            )
        }
    }
}

private fun DrawScope.drawStage(glow: Color) {
    val w = size.minDimension
    drawCircle(Brush.radialGradient(listOf(glow.copy(alpha = 0.26f), Color.Transparent), center, w * 0.55f), w * 0.55f)
    drawOval(Color.Black.copy(alpha = 0.35f), Offset(center.x - w * 0.24f, w * 0.90f), Size(w * 0.48f, w * 0.05f))
}

private fun DrawScope.drawRobot(
    state: RobotAnimationState,
    t: Float,
    blink: Float,
    headphones: Boolean = false,
    binoculars: Boolean = false
) {
    fun wave(hz: Float) = sin(t * 4f * hz * 2 * PI).toFloat() // t spans 4 s
    val w = size.minDimension
    val cx = center.x
    val shell = Brush.verticalGradient(listOf(Shell, ShellDark))

    val bob = w * when (state) {
        RobotAnimationState.WALK -> 0.025f * abs(wave(1.6f))
        RobotAnimationState.DANCE -> 0.04f * abs(wave(2f))
        RobotAnimationState.HOSTING, RobotAnimationState.SEARCHING -> 0.01f * wave(0.5f)
        else -> 0.02f * wave(0.3f)
    }
    val lean = when (state) {
        RobotAnimationState.DANCE -> 8f * wave(1f)
        RobotAnimationState.WALK -> 3f * wave(0.8f)
        else -> 0f
    }
    val nod = if (state == RobotAnimationState.CONNECTED) w * 0.025f * wave(1.2f) else 0f
    val tilt = if (state == RobotAnimationState.THINKING) 10f else 0f
    val look = when (state) {
        RobotAnimationState.LOOK_AROUND -> wave(0.4f)
        RobotAnimationState.SEARCHING -> wave(0.25f)
        else -> 0f
    }
    val waving = state == RobotAnimationState.WAVE || state == RobotAnimationState.WELCOME || state == RobotAnimationState.GOODBYE

    rotate(lean, pivot = Offset(cx, w * 0.9f)) {
        // Legs: alternate while walking.
        val legW = w * 0.08f
        val stride = if (state == RobotAnimationState.WALK) w * 0.03f * wave(1.6f) else 0f
        val legTop = w * 0.80f + bob
        drawRoundRect(ShellDark, Offset(cx - w * 0.12f, legTop), Size(legW, w * 0.09f + stride), CornerRadius(legW / 2))
        drawRoundRect(ShellDark, Offset(cx + w * 0.04f, legTop), Size(legW, w * 0.09f - stride), CornerRadius(legW / 2))

        // Body and arms.
        val bodyW = w * 0.40f
        val bodyTop = w * 0.56f + bob
        val armW = w * 0.09f
        val armH = w * 0.22f
        val leftShoulder = Offset(cx - bodyW / 2 - armW * 0.4f, bodyTop + w * 0.03f)
        val rightShoulder = Offset(cx + bodyW / 2 - armW * 0.6f, bodyTop + w * 0.03f)
        drawRoundRect(shell, leftShoulder, Size(armW, armH), CornerRadius(armW / 2))
        val armAngle = if (waving) -150f + 14f * wave(1f) else 0f
        rotate(armAngle, pivot = rightShoulder + Offset(armW / 2, armW / 2)) {
            drawRoundRect(shell, rightShoulder, Size(armW, armH), CornerRadius(armW / 2))
        }
        drawRoundRect(shell, Offset(cx - bodyW / 2, bodyTop), Size(bodyW, w * 0.26f), CornerRadius(w * 0.09f))
        drawCircle(EyeGlow.copy(alpha = 0.8f), w * 0.022f, Offset(cx, bodyTop + w * 0.10f))

        // Head, nodding or tilting about the neck.
        val headW = w * 0.58f
        val headH = w * 0.42f
        val headTop = w * 0.14f + bob + nod
        rotate(tilt, pivot = Offset(cx, headTop + headH)) {
            drawRoundRect(shell, Offset(cx - headW / 2, headTop), Size(headW, headH), CornerRadius(w * 0.16f))
            val visorW = headW * 0.80f
            val visorH = headH * 0.62f
            val visorTop = headTop + (headH - visorH) / 2
            drawRoundRect(Visor, Offset(cx - visorW / 2, visorTop), Size(visorW, visorH), CornerRadius(w * 0.11f))
            drawEyes(cx + look * visorW * 0.08f, visorTop + visorH / 2, visorW, blink, binoculars)
            if (headphones) drawHeadphones(cx, headTop, headW, headH)
        }
    }
}

private fun DrawScope.drawEyes(cx: Float, eyeY: Float, visorW: Float, blink: Float, binoculars: Boolean) {
    val w = size.minDimension
    val xs = listOf(cx - visorW * 0.22f, cx + visorW * 0.22f)
    if (binoculars) {
        val r = w * 0.085f
        drawRoundRect(ShellDark, Offset(xs[0], eyeY - r * 0.4f), Size(xs[1] - xs[0], r * 0.8f))
        xs.forEach { x ->
            val c = Offset(x, eyeY)
            drawCircle(ShellDark, r, c)
            drawCircle(Shell, r, c, style = Stroke(w * 0.012f))
            drawCircle(EyeGlow.copy(alpha = 0.5f), r * 0.55f, c)
        }
        return
    }
    val eyeR = w * 0.055f
    xs.forEach { x ->
        val c = Offset(x, eyeY)
        drawCircle(Brush.radialGradient(listOf(EyeGlow.copy(alpha = 0.55f), Color.Transparent), c, eyeR * 2.4f), eyeR * 2.4f, c)
        scale(scaleX = 1f, scaleY = blink, pivot = c) { drawCircle(Eye, eyeR, c) }
    }
}

private fun DrawScope.drawHeadphones(cx: Float, headTop: Float, headW: Float, headH: Float) {
    val w = size.minDimension
    val cupW = w * 0.09f
    val cupH = w * 0.20f
    val cupTop = headTop + headH / 2 - cupH / 2
    drawRoundRect(ShellDark, Offset(cx - headW / 2 - cupW * 0.6f, cupTop), Size(cupW, cupH), CornerRadius(cupW / 2))
    drawRoundRect(ShellDark, Offset(cx + headW / 2 - cupW * 0.4f, cupTop), Size(cupW, cupH), CornerRadius(cupW / 2))
    drawArc(
        ShellDark, 180f, 180f, false,
        topLeft = Offset(cx - headW / 2 - cupW * 0.1f, headTop - w * 0.06f),
        size = Size(headW + cupW * 0.2f, headH),
        style = Stroke(w * 0.035f)
    )
}

private fun DrawScope.drawTransmitter(glow: Color, t: Float) {
    val w = size.minDimension
    val boxW = w * 0.30f
    val boxH = w * 0.13f
    val left = center.x + w * 0.12f
    val top = w * 0.74f
    drawLine(ShellDark, Offset(left + boxW * 0.2f, top), Offset(left + boxW * 0.12f, top - w * 0.16f), w * 0.018f)
    drawLine(ShellDark, Offset(left + boxW * 0.8f, top), Offset(left + boxW * 0.88f, top - w * 0.16f), w * 0.018f)
    drawRoundRect(Brush.verticalGradient(listOf(Shell, ShellDark)), Offset(left, top), Size(boxW, boxH), CornerRadius(w * 0.03f))
    for (i in 0..2) drawCircle(glow, w * 0.012f, Offset(left + boxW * (0.62f + i * 0.1f), top + boxH / 2))
    val arcCenter = Offset(left + boxW / 2, top - w * 0.06f)
    for (i in 1..3) {
        val r = w * 0.05f * i
        val a = ((sin((t * 8 - i * 0.25f) * 2 * PI).toFloat() + 1f) / 2f) * 0.7f + 0.2f
        drawArc(glow.copy(alpha = a), 225f, 90f, false, topLeft = arcCenter - Offset(r, r), size = Size(r * 2, r * 2), style = Stroke(w * 0.016f))
    }
}

private fun DrawScope.drawSpeaker(t: Float) {
    val w = size.minDimension
    val boxW = w * 0.56f
    val boxH = w * 0.34f
    val top = w * 0.56f
    drawRoundRect(Brush.verticalGradient(listOf(Shell, ShellDark)), Offset(center.x - boxW / 2, top), Size(boxW, boxH), CornerRadius(w * 0.05f))
    val c = Offset(center.x, top + boxH * 0.55f)
    val breathe = 1f + 0.03f * sin(t * 16 * PI).toFloat()
    drawCircle(Visor, w * 0.12f * breathe, c)
    drawCircle(Shell, w * 0.12f * breathe, c, style = Stroke(w * 0.012f))
    drawCircle(ShellDark, w * 0.045f, c)
}

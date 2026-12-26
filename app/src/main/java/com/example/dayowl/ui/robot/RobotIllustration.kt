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
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.drawscope.Stroke
import androidx.compose.ui.graphics.drawscope.rotate
import androidx.compose.ui.graphics.drawscope.scale
import androidx.compose.ui.graphics.drawscope.translate
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.sp
import kotlin.math.PI
import kotlin.math.abs
import kotlin.math.sin

// An asset, not a themed surface: identical on either scheme. Matte "vinyl toy" palette.
private val ShellHi = Color(0xFF4A5164)
private val Shell = Color(0xFF343A4A)
private val ShellDark = Color(0xFF232836)
private val EarCap = Color(0xFF2A2F3D)
private val Visor = Color(0xFF0B0D12)
private val Eye = Color(0xFFF2F6FF)
private val EyeGlow = Color(0xFF6FA8FF)
private val Rim = Color(0xFF7C9CFF).copy(alpha = 0.4f)
private val Accent = Color(0xFF7C9CFF)
private val StageGlow = Color(0xFF5B8CFF)

/**
 * The robot, drawn in code. Every state it shows is actually drawn (the arm really waves, the
 * eyes really close), so it never claims a motion it does not perform.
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
    val blink = if (state == RobotAnimationState.BLINK) 0.1f else naturalBlink

    Box(modifier, contentAlignment = Alignment.Center) {
        Canvas(Modifier.fillMaxSize()) {
            val w = this.size.minDimension
            drawStage()
            when (prop) {
                RobotProp.SPEAKER -> {
                    drawSpeaker(t)
                    translate(top = -w * 0.17f) { scale(0.72f) { drawRobot(state, t, blink, headphones = true) } }
                }
                RobotProp.TRANSMITTER -> {
                    translate(left = -w * 0.12f) { scale(0.85f) { drawRobot(state, t, blink) } }
                    drawTransmitter(t)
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
                fontWeight = FontWeight.Bold,
                color = Accent,
                modifier = Modifier.align(Alignment.TopEnd).offset(x = -size * 0.08f)
            )
        }
    }
}

private fun DrawScope.drawStage() {
    val w = size.minDimension
    drawCircle(Brush.radialGradient(listOf(StageGlow.copy(alpha = 0.18f), Color.Transparent), center, w * 0.55f), w * 0.55f)
    val shadow = Offset(center.x - w * 0.22f, w * 0.88f)
    drawOval(
        Brush.radialGradient(listOf(Color.Black.copy(alpha = 0.55f), Color.Transparent), Offset(center.x, w * 0.905f), w * 0.22f),
        shadow, Size(w * 0.44f, w * 0.05f)
    )
}

/** A rounded shell part: diagonal highlight-to-shadow fill plus a cool rim light on the left edge. */
private fun DrawScope.shellRect(topLeft: Offset, sz: Size, radius: Float) {
    val w = size.minDimension
    drawRoundRect(
        Brush.linearGradient(listOf(ShellHi, Shell, ShellDark), topLeft, topLeft + Offset(sz.width, sz.height)),
        topLeft, sz, CornerRadius(radius)
    )
    drawRoundRect(
        Brush.horizontalGradient(0f to Rim, 0.4f to Color.Transparent, startX = topLeft.x, endX = topLeft.x + sz.width),
        topLeft, sz, CornerRadius(radius), style = Stroke(w * 0.01f)
    )
}

/** A sphere-shaded ball: joints, hands, knobs. */
private fun DrawScope.ball(c: Offset, r: Float, dark: Boolean = false) {
    val colors = if (dark) listOf(Shell, EarCap, ShellDark) else listOf(ShellHi, Shell, ShellDark)
    drawCircle(Brush.radialGradient(colors, c + Offset(-r * 0.35f, -r * 0.35f), r * 1.5f), r, c)
    drawArc(Rim, 120f, 120f, false, c - Offset(r, r), Size(r * 2, r * 2), style = Stroke(r * 0.16f))
}

/** A chunky limb segment, shaded across its width. */
private fun DrawScope.limb(from: Offset, to: Offset, width: Float) {
    val left = minOf(from.x, to.x) - width / 2
    val right = maxOf(from.x, to.x) + width / 2
    drawLine(Brush.horizontalGradient(listOf(ShellHi, Shell, ShellDark), left, right), from, to, width, StrokeCap.Round)
    val rim = Offset(width * 0.36f, 0f)
    drawLine(Rim.copy(alpha = 0.25f), from - rim, to - rim, width * 0.16f, StrokeCap.Round)
}

/** A plain rounded arm hanging from [shoulder], splayed slightly outward; [out] is -1 left, +1 right. */
private fun DrawScope.arm(shoulder: Offset, out: Float) {
    val w = size.minDimension
    val armW = w * 0.075f
    rotate(-out * 8f, pivot = shoulder) {
        shellRect(shoulder - Offset(armW / 2, armW / 2), Size(armW, w * 0.19f), armW / 2)
    }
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
    val happy = state == RobotAnimationState.CONNECTED || state == RobotAnimationState.DANCE

    rotate(lean, pivot = Offset(cx, w * 0.9f)) {
        // Legs: plain stubby pills that alternate while walking.
        val legW = w * 0.085f
        val stride = if (state == RobotAnimationState.WALK) w * 0.03f * wave(1.6f) else 0f
        listOf(-1f to stride, 1f to -stride).forEach { (side, s) ->
            shellRect(Offset(cx + side * w * 0.07f - legW / 2, w * 0.64f + bob), Size(legW, w * 0.24f + s), legW / 2)
        }

        // Torso: narrower than the head, seam and chest button.
        val bodyW = w * 0.30f
        val bodyH = w * 0.21f
        val bodyTop = w * 0.47f + bob
        shellRect(Offset(cx - bodyW / 2, bodyTop), Size(bodyW, bodyH), w * 0.08f)
        drawLine(ShellDark, Offset(cx - bodyW * 0.42f, bodyTop + bodyH * 0.62f), Offset(cx + bodyW * 0.42f, bodyTop + bodyH * 0.62f), w * 0.006f)
        val button = Offset(cx, bodyTop + bodyH * 0.36f)
        ball(button, w * 0.02f, dark = true)
        drawCircle(EyeGlow.copy(alpha = 0.6f), w * 0.007f, button)

        // Arms: ball shoulders on the torso's sides; the right one swings up to wave.
        arm(Offset(cx - bodyW / 2 - w * 0.01f, bodyTop + w * 0.045f), -1f)
        val rightShoulder = Offset(cx + bodyW / 2 + w * 0.01f, bodyTop + w * 0.045f)
        val armAngle = if (waving) -150f + 14f * wave(1f) else 0f
        if (!waving) arm(rightShoulder, 1f)

        // Head, nodding or tilting about the neck: a wide pillow-shaped TV head.
        val headW = w * 0.50f
        val headH = w * 0.36f
        val headTop = w * 0.12f + bob + nod
        rotate(tilt, pivot = Offset(cx, headTop + headH)) {
            val earY = headTop + headH * 0.52f
            listOf(-1f, 1f).forEach { side -> drawEarCap(Offset(cx + side * (headW / 2 + w * 0.006f), earY)) }
            shellRect(Offset(cx - headW / 2, headTop), Size(headW, headH), w * 0.13f)
            val visorW = headW * 0.84f
            val visorH = headH * 0.72f
            val visorTl = Offset(cx - visorW / 2, headTop + (headH - visorH) / 2)
            drawVisor(visorTl, Size(visorW, visorH))
            drawEyes(cx + look * visorW * 0.08f, visorTl.y + visorH * 0.47f, visorW, blink, binoculars, happy)
            if (headphones) drawHeadphones(cx, headTop, headW, headH)
        }
        // The raised arm passes in front of the wide head.
        if (waving) rotate(armAngle, pivot = rightShoulder) { arm(rightShoulder, 1f) }
    }
}

private fun DrawScope.drawEarCap(c: Offset) {
    val r = size.minDimension * 0.05f
    ball(c, r, dark = true)
    drawCircle(ShellHi.copy(alpha = 0.8f), r * 0.68f, c, style = Stroke(r * 0.12f))
}

/** Glossy black visor: raised bezel, then a faint diagonal reflection at the top left. */
private fun DrawScope.drawVisor(tl: Offset, sz: Size) {
    val w = size.minDimension
    val radius = CornerRadius(w * 0.09f)
    val bezel = w * 0.012f
    drawRoundRect(
        Brush.linearGradient(listOf(ShellHi, ShellDark), tl, tl + Offset(sz.width, sz.height)),
        tl - Offset(bezel, bezel), Size(sz.width + bezel * 2, sz.height + bezel * 2), CornerRadius(radius.x + bezel)
    )
    drawRoundRect(Visor, tl, sz, radius)
    drawRoundRect(
        Brush.linearGradient(
            0f to Color.White.copy(alpha = 0.10f), 0.32f to Color.White.copy(alpha = 0.04f), 0.33f to Color.Transparent,
            start = tl, end = tl + Offset(sz.width, sz.height)
        ),
        tl, sz, radius
    )
}

private fun DrawScope.drawEyes(cx: Float, eyeY: Float, visorW: Float, blink: Float, binoculars: Boolean, happy: Boolean) {
    val w = size.minDimension
    val eyeR = visorW * 0.11f // 22% of the visor wide; gap about one eye
    val xs = listOf(cx - eyeR * 2f, cx + eyeR * 2f)
    if (binoculars) {
        val r = w * 0.085f
        shellRect(Offset(xs[0], eyeY - r * 0.45f), Size(xs[1] - xs[0], r * 0.9f), r * 0.3f)
        xs.forEach { x ->
            val c = Offset(x, eyeY)
            ball(c, r)
            drawCircle(Visor, r * 0.66f, c)
            drawCircle(Brush.radialGradient(listOf(EyeGlow.copy(alpha = 0.55f), Color.Transparent), c, r * 0.6f), r * 0.6f, c)
            drawCircle(Eye.copy(alpha = 0.7f), r * 0.1f, c + Offset(-r * 0.25f, -r * 0.25f))
        }
        return
    }
    xs.forEach { x ->
        val c = Offset(x, eyeY)
        drawCircle(Brush.radialGradient(listOf(EyeGlow.copy(alpha = 0.6f), EyeGlow.copy(alpha = 0.18f), Color.Transparent), c, eyeR * 2.2f), eyeR * 2.2f, c)
        if (happy) {
            val arc = Size(eyeR * 1.7f, eyeR * 1.5f)
            val tl = c - Offset(arc.width / 2, arc.height * 0.35f)
            drawArc(EyeGlow.copy(alpha = 0.45f), 200f, 140f, false, tl, arc, style = Stroke(eyeR * 0.9f, cap = StrokeCap.Round))
            drawArc(Eye, 200f, 140f, false, tl, arc, style = Stroke(eyeR * 0.5f, cap = StrokeCap.Round))
        } else {
            scale(scaleX = 1f, scaleY = blink, pivot = c) { drawCircle(Eye, eyeR, c) }
        }
    }
}

private fun DrawScope.drawHeadphones(cx: Float, headTop: Float, headW: Float, headH: Float) {
    val w = size.minDimension
    val band = w * 0.032f
    val bandTl = Offset(cx - headW / 2 - w * 0.01f, headTop - w * 0.055f)
    val bandSz = Size(headW + w * 0.02f, headH)
    drawArc(Brush.verticalGradient(listOf(ShellHi, ShellDark), bandTl.y, bandTl.y + headH / 2), 180f, 180f, false, bandTl, bandSz, style = Stroke(band, cap = StrokeCap.Round))
    drawArc(Rim, 190f, 50f, false, bandTl, bandSz, style = Stroke(band * 0.25f))
    val cupW = w * 0.10f
    val cupH = w * 0.19f
    val cupTop = headTop + headH / 2 - cupH / 2
    listOf(-1f, 1f).forEach { side ->
        val left = cx + side * headW / 2 - cupW / 2 + side * w * 0.01f
        shellRect(Offset(left, cupTop), Size(cupW, cupH), cupW / 2)
        val c = Offset(left + cupW / 2, cupTop + cupH / 2)
        drawCircle(EyeGlow.copy(alpha = 0.5f), cupW * 0.22f, c, style = Stroke(w * 0.006f))
    }
}

private fun DrawScope.drawTransmitter(t: Float) {
    val w = size.minDimension
    val boxW = w * 0.30f
    val boxH = w * 0.13f
    val left = center.x + w * 0.12f
    val top = w * 0.74f
    listOf(0.2f to 0.12f, 0.8f to 0.88f).forEach { (base, tip) ->
        val tipAt = Offset(left + boxW * tip, top - w * 0.16f)
        limb(Offset(left + boxW * base, top), tipAt, w * 0.02f)
        ball(tipAt, w * 0.016f)
    }
    shellRect(Offset(left, top), Size(boxW, boxH), w * 0.03f)
    for (i in 0..2) {
        val c = Offset(left + boxW * (0.62f + i * 0.1f), top + boxH / 2)
        drawCircle(Brush.radialGradient(listOf(EyeGlow.copy(alpha = 0.5f), Color.Transparent), c, w * 0.03f), w * 0.03f, c)
        drawCircle(Eye, w * 0.01f, c)
    }
    val arcCenter = Offset(left + boxW / 2, top - w * 0.06f)
    for (i in 1..3) {
        val r = w * 0.05f * i
        val a = ((sin((t * 8 - i * 0.25f) * 2 * PI).toFloat() + 1f) / 2f) * 0.7f + 0.2f
        drawArc(Accent.copy(alpha = a), 225f, 90f, false, topLeft = arcCenter - Offset(r, r), size = Size(r * 2, r * 2), style = Stroke(w * 0.016f, cap = StrokeCap.Round))
    }
}

private fun DrawScope.drawSpeaker(t: Float) {
    val w = size.minDimension
    val boxW = w * 0.56f
    val boxH = w * 0.34f
    val top = w * 0.56f
    shellRect(Offset(center.x - boxW / 2, top), Size(boxW, boxH), w * 0.05f)
    val c = Offset(center.x, top + boxH * 0.55f)
    val r = w * 0.12f * (1f + 0.03f * sin(t * 16 * PI).toFloat())
    ball(c, r * 1.12f, dark = true)
    drawCircle(Brush.radialGradient(listOf(ShellDark, Visor), c, r), r, c)
    ball(c, w * 0.045f, dark = true)
    for (i in 0..1) drawCircle(EyeGlow, w * 0.008f, Offset(center.x + boxW * (0.36f + i * 0.06f), top + boxH * 0.14f))
}

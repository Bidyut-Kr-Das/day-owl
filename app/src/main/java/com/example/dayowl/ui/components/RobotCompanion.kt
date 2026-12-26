package com.example.dayowl.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.FastOutSlowInEasing
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.Spring
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.clickable
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.size
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import com.example.dayowl.ui.robot.RobotAnimationController
import com.example.dayowl.ui.robot.RobotAnimationState
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotIllustration
import com.example.dayowl.ui.robot.RobotProp
import kotlinx.coroutines.launch
import kotlin.random.Random

/** A controller that already shows [initial]'s first state on the first frame. */
@Composable
fun rememberRobotController(initial: RobotEvent): RobotAnimationController {
    val scope = rememberCoroutineScope()
    return remember(initial) { RobotAnimationController(scope).also { it.onEvent(initial) } }
}

/**
 * The robot companion, living inside a layout slot (the [modifier] bounds).
 *
 * All screen-space movement (walk-in, entry, drifting) is clipped to that slot, so the robot can
 * never be drawn over buttons or labels outside it.  Purely decorative: no semantics.
 */
@Composable
fun RobotCompanion(
    controller: RobotAnimationController,
    modifier: Modifier = Modifier,
    prop: RobotProp = RobotProp.NONE,
    size: Dp = 200.dp
) {
    val state by controller.state.collectAsState()

    BoxWithConstraints(
        modifier
            .clipToBounds()
            .clearAndSetSemantics {},
        contentAlignment = Alignment.Center
    ) {
        val density = LocalDensity.current
        // Walk in from just outside the slot's left edge whenever WALK is the opening state.
        val startX = with(density) { -(maxWidth / 2 + size / 2).toPx() }
        val walkX = remember { Animatable(if (state == RobotAnimationState.WALK) startX else 0f) }
        LaunchedEffect(state) {
            if (state == RobotAnimationState.WALK && walkX.value != 0f) {
                walkX.animateTo(0f, tween(1400, easing = LinearOutSlowInEasing))
            } else if (walkX.value != 0f) {
                walkX.snapTo(0f)
            }
        }
        val entry = remember { Animatable(0f) }
        LaunchedEffect(Unit) { entry.animateTo(1f, tween(450)) }
        val hop = remember { Animatable(0f) }
        val scope = rememberCoroutineScope()
        val jumpPx = with(density) { (size * 0.15f).toPx() }

        Box(
            Modifier
                .size(size)
                .clickable(remember { MutableInteractionSource() }, indication = null) {
                    if (Random.nextBoolean()) controller.wave()
                    else scope.launch {
                        hop.animateTo(1f, tween(180, easing = FastOutSlowInEasing))
                        hop.animateTo(0f, spring(dampingRatio = Spring.DampingRatioMediumBouncy))
                    }
                }
                .graphicsLayer {
                    translationX = walkX.value
                    translationY = -hop.value * jumpPx
                    alpha = entry.value
                    val s = 0.85f + 0.15f * entry.value
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            RobotIllustration(state, prop, size, Modifier.fillMaxSize())
        }
    }
}

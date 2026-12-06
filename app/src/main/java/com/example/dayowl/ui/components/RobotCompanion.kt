package com.example.dayowl.ui.components

import androidx.compose.animation.core.Animatable
import androidx.compose.animation.core.LinearOutSlowInEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.tween
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.offset
import androidx.compose.foundation.layout.size
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.MusicNote
import androidx.compose.material3.Icon
import androidx.compose.material3.MaterialTheme
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberCoroutineScope
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.alpha
import androidx.compose.ui.draw.clipToBounds
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.dp
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleEventObserver
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.compose.LocalLifecycleOwner
import com.example.dayowl.ui.robot.LocalRobotRuntime
import com.example.dayowl.ui.robot.Robot3D
import com.example.dayowl.ui.robot.RobotAnimationController
import com.example.dayowl.ui.robot.RobotAnimationState
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotIllustration
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.robot.RobotRuntimeState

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
 * never be drawn over buttons or labels outside it. Inside, the GLB renders through SceneView when
 * bundled and supported; otherwise the 2D robot is drawn. Purely decorative: no semantics.
 */
@Composable
fun RobotCompanion(
    controller: RobotAnimationController,
    modifier: Modifier = Modifier,
    prop: RobotProp = RobotProp.NONE,
    size: Dp = 200.dp,
    notes: Boolean = false
) {
    val state by controller.state.collectAsState()
    var visible by remember { mutableStateOf(false) }

    BoxWithConstraints(
        modifier
            .clipToBounds()
            .clearAndSetSemantics {}
            .onGloballyPositioned { coords -> visible = coords.boundsInWindow().let { it.width > 0f && it.height > 0f } },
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

        Box(
            Modifier
                .size(size)
                .graphicsLayer {
                    translationX = walkX.value
                    alpha = entry.value
                    val s = 0.85f + 0.15f * entry.value
                    scaleX = s
                    scaleY = s
                },
            contentAlignment = Alignment.Center
        ) {
            RobotRenderer(state, prop, size, visible)
            if (notes) FloatingNotes(size)
        }
    }
}

@Composable
private fun RobotRenderer(state: RobotAnimationState, prop: RobotProp, size: Dp, visible: Boolean) {
    val runtime = LocalRobotRuntime.current
    var failed3D by remember { mutableStateOf(false) }
    if (runtime is RobotRuntimeState.Ready && !failed3D) {
        Robot3D(
            runtime = runtime.runtime,
            state = state,
            prop = prop,
            lifecycle = rememberGatedLifecycle(visible),
            onUnavailable = { failed3D = true },
            modifier = Modifier.fillMaxSize()
        )
    } else {
        RobotIllustration(state, prop, size, Modifier.fillMaxSize())
    }
}

/**
 * The host lifecycle, held at STARTED while the robot is off screen. SceneView renders only while
 * RESUMED, so a robot scrolled away or behind another screen stops using the GPU.
 */
@Composable
private fun rememberGatedLifecycle(visible: Boolean): Lifecycle {
    val parent = LocalLifecycleOwner.current.lifecycle
    val owner = remember {
        object : LifecycleOwner {
            val registry = LifecycleRegistry(this)
            override val lifecycle: Lifecycle get() = registry
        }
    }
    DisposableEffect(parent, visible) {
        fun sync() {
            val target = parent.currentState.let {
                if (!visible && it.isAtLeast(Lifecycle.State.RESUMED)) Lifecycle.State.STARTED else it
            }
            val registry = owner.registry
            // A registry cannot leave DESTROYED, nor go straight from INITIALIZED to DESTROYED.
            if (registry.currentState == Lifecycle.State.DESTROYED) return
            if (target == Lifecycle.State.DESTROYED && registry.currentState == Lifecycle.State.INITIALIZED) return
            registry.currentState = target
        }
        val observer = LifecycleEventObserver { _, _ -> sync() }
        parent.addObserver(observer)
        sync()
        onDispose { parent.removeObserver(observer) }
    }
    return owner.registry
}

@Composable
private fun FloatingNotes(size: Dp) {
    val t by rememberInfiniteTransition(label = "Notes").animateFloat(
        0f, 1f, infiniteRepeatable(tween(2600), RepeatMode.Reverse), label = "NoteDrift"
    )
    val tint = MaterialTheme.colorScheme.primary
    listOf(-0.42f to -0.20f, 0.40f to -0.30f, 0.38f to 0.18f, -0.40f to 0.22f).forEachIndexed { i, (x, y) ->
        val phase = if (i % 2 == 0) t else 1f - t
        Icon(
            Icons.Default.MusicNote, null, tint = tint,
            modifier = Modifier
                .size(size * 0.12f)
                .offset(x = size * x, y = size * y - size * 0.04f * phase)
                .alpha(0.45f + 0.45f * phase)
        )
    }
}

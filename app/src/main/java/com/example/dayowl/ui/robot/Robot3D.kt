package com.example.dayowl.ui.robot

import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.SideEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.runtime.rememberUpdatedState
import androidx.compose.ui.Modifier
import androidx.compose.ui.input.pointer.pointerInput
import androidx.lifecycle.Lifecycle
import io.github.sceneview.RenderQuality
import io.github.sceneview.SceneView
import io.github.sceneview.SurfaceType
import io.github.sceneview.math.Position
import io.github.sceneview.math.Rotation
import io.github.sceneview.node.ModelNode
import io.github.sceneview.node.Node
import kotlin.math.PI
import kotlin.math.sin

/** Node references the frame callback mutates; plain holders so updating them never recomposes. */
private class SceneRefs {
    var body: Node? = null
    var model: ModelNode? = null
    var appliedProp: RobotProp? = null
}

/**
 * The GLB robot in a transparent, inline SceneView.
 *
 * - A clip for [state] plays via ModelNode's own animationName switching.
 * - With no clip, states in [PROCEDURAL_3D] move the whole body from the frame callback.
 * - Anything else holds still. No skeleton is posed by hand.
 *
 * [onUnavailable] is called if this model instance cannot be created, so the caller can fall
 * back to the 2D robot.
 */
@Composable
internal fun Robot3D(
    runtime: RobotRuntime,
    state: RobotAnimationState,
    prop: RobotProp,
    lifecycle: Lifecycle,
    onUnavailable: () -> Unit,
    modifier: Modifier = Modifier
) {
    val loader = runtime.modelLoader
    val instance = remember(runtime) { runCatching { loader.createModelInstance(runtime.glbBytes()) }.getOrNull() }
    // Declared before SceneView, so SceneView (and the node using it) is disposed first.
    DisposableEffect(instance) {
        onDispose { instance?.let { loader.destroyModel(it.asset) } }
    }
    if (instance == null) {
        SideEffect { onUnavailable() }
        return
    }

    val clips = remember(instance) {
        val animator = instance.animator
        (0 until animator.animationCount).map { animator.getAnimationName(it) }
    }
    LaunchedEffect(clips) { runtime.clipNames.value = clips }

    val clip = resolveClip(state, clips)
    val procedural = if (clip == null && state in PROCEDURAL_3D) state else null
    val currentProcedural by rememberUpdatedState(procedural)
    val currentProp by rememberUpdatedState(prop)
    val refs = remember { SceneRefs() }

    // SceneView's TextureView consumes every touch. The robot is decorative, so a non-consuming
    // layer on top takes the hit test instead and gestures (scrolling) reach the parents.
    Box(modifier) {
        SceneView(
            modifier = Modifier.fillMaxSize(),
            // TextureView: renders inline and blends over the app background.
            surfaceType = SurfaceType.TextureSurface,
            engine = runtime.engine,
            modelLoader = loader,
            isOpaque = false,
            renderQuality = RenderQuality.Performance,
            cameraManipulator = null,
            onGestureListener = null,
            lifecycle = lifecycle,
            onFrame = { nanos ->
                refs.body?.let { applyProcedural(it, currentProcedural, nanos / 1e9f) }
                refs.model?.let { model ->
                    if (refs.appliedProp != currentProp) {
                        showAccessories(model, currentProp)
                        refs.appliedProp = currentProp
                    }
                }
            }
        ) {
            Node(apply = { refs.body = this }) {
                ModelNode(
                    modelInstance = instance,
                    autoAnimate = false,
                    animationName = clip,
                    animationLoop = state.loops,
                    scaleToUnits = 1f,
                    centerOrigin = Position(0f, 0f, 0f),
                    apply = { refs.model = this }
                )
            }
        }
        Box(Modifier.matchParentSize().pointerInput(Unit) { awaitPointerEventScope { while (true) awaitPointerEvent() } })
    }
}

/** Whole-body motion only: what a model without the clip can honestly show. */
private fun applyProcedural(body: Node, state: RobotAnimationState?, t: Float) {
    fun wave(hz: Float, phase: Float = 0f) = sin((t * hz + phase) * 2 * PI).toFloat()
    val (y, rotation) = when (state) {
        RobotAnimationState.IDLE, RobotAnimationState.HOSTING -> 0.02f * wave(0.3f) to Rotation(0f, 0f, 0f)
        RobotAnimationState.LOOK_AROUND -> 0f to Rotation(0f, 25f * wave(0.4f), 0f)
        RobotAnimationState.SEARCHING -> 0.01f * wave(0.5f) to Rotation(0f, 30f * wave(0.25f), 0f)
        RobotAnimationState.WALK -> 0.03f * kotlin.math.abs(wave(1.6f)) to Rotation(0f, 0f, 4f * wave(0.8f))
        RobotAnimationState.CONNECTED -> 0f to Rotation(8f * wave(1.2f), 0f, 0f)
        RobotAnimationState.DANCE -> 0.04f * kotlin.math.abs(wave(2f)) to Rotation(0f, 15f * wave(1f), 6f * wave(2f))
        RobotAnimationState.THINKING -> 0f to Rotation(0f, 8f * wave(0.2f), 10f)
        else -> 0f to Rotation(0f, 0f, 0f)
    }
    body.position = Position(0f, y, 0f)
    body.rotation = rotation
}

/** Accessory meshes follow the screen's prop; a model without them simply shows none. */
private fun showAccessories(model: ModelNode, prop: RobotProp) {
    model.nodes.forEach { node ->
        val name = node.name ?: return@forEach
        RobotProp.entries.filter { it != RobotProp.NONE }.forEach { p ->
            if (name.startsWith(accessoryPrefix(p))) node.isVisible = p == prop
        }
    }
}

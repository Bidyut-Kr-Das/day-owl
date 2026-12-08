package com.example.dayowl.ui.robot

import android.opengl.EGLContext
import android.util.Log
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.produceState
import androidx.compose.runtime.remember
import androidx.compose.runtime.staticCompositionLocalOf
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalInspectionMode
import com.google.android.filament.Engine
import io.github.sceneview.createEglContext
import io.github.sceneview.createEngine
import io.github.sceneview.loaders.ModelLoader
import io.github.sceneview.safeDestroy
import io.github.sceneview.safeDestroyModelLoader
import io.github.sceneview.utils.destroy
import io.github.sceneview.utils.readBuffer
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.withContext
import java.nio.ByteBuffer

const val ROBOT_MODEL_PATH = "models/day_owl_robot.glb"
private const val TAG = "RobotRuntime"

/**
 * One Filament engine and model loader for the whole app, so moving between screens never rebuilds
 * them. Each robot still owns, and destroys, its own model instance.
 */
class RobotRuntime internal constructor(
    val engine: Engine,
    val modelLoader: ModelLoader,
    private val glb: ByteBuffer
) {
    /** A fresh view of the GLB bytes; Filament reads from the buffer's position. */
    fun glbBytes(): ByteBuffer = glb.duplicate().apply { rewind() }

    /** Animation clip names found in the model, once a robot has loaded it. For the Debug screen. */
    val clipNames = MutableStateFlow<List<String>?>(null)
}

sealed interface RobotRuntimeState {
    data object Loading : RobotRuntimeState
    /** No GLB bundled: the 2D placeholder is used and Filament is never started. */
    data object ModelMissing : RobotRuntimeState
    /** The GLB exists but the device could not start the 3D engine. */
    data object RendererFailed : RobotRuntimeState
    data class Ready(val runtime: RobotRuntime) : RobotRuntimeState
}

val LocalRobotRuntime = staticCompositionLocalOf<RobotRuntimeState> { RobotRuntimeState.ModelMissing }

/** Wrap the app once. Previews (no Filament JNI in layoutlib) always get the placeholder. */
@Composable
fun ProvideRobotRuntime(content: @Composable () -> Unit) {
    if (LocalInspectionMode.current) {
        CompositionLocalProvider(LocalRobotRuntime provides RobotRuntimeState.ModelMissing, content = content)
        return
    }
    val context = LocalContext.current
    // null = still reading; Result failure = not bundled.
    val glb by produceState<Result<ByteBuffer>?>(null) {
        value = withContext(Dispatchers.IO) { runCatching { context.assets.readBuffer(ROBOT_MODEL_PATH) } }
    }

    val gl: Pair<EGLContext, Engine>? = remember(glb?.isSuccess) {
        if (glb?.isSuccess != true) return@remember null
        // runCatching catches Throwable, so a missing native library (UnsatisfiedLinkError) lands here too.
        runCatching { createEglContext().let { it to createEngine(it) } }
            .onFailure { Log.e(TAG, "3D engine unavailable, using the 2D robot", it) }
            .getOrNull()
    }
    DisposableEffect(gl) {
        onDispose { gl?.let { it.second.safeDestroy(); it.first.destroy() } }
    }
    // Declared after the engine, so it is disposed before it.
    val loader = remember(gl) { gl?.let { runCatching { ModelLoader(it.second, context) }.getOrNull() } }
    DisposableEffect(loader) {
        onDispose { if (gl != null && loader != null) gl.second.safeDestroyModelLoader(loader) }
    }

    val state = remember(glb, gl, loader) {
        val bytes = glb
        when {
            bytes == null -> RobotRuntimeState.Loading
            bytes.isFailure -> RobotRuntimeState.ModelMissing
            gl == null || loader == null -> RobotRuntimeState.RendererFailed
            else -> RobotRuntimeState.Ready(RobotRuntime(gl.second, loader, bytes.getOrThrow()))
        }
    }
    CompositionLocalProvider(LocalRobotRuntime provides state, content = content)
}

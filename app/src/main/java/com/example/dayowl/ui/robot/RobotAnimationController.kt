package com.example.dayowl.ui.robot

import com.example.dayowl.ui.robot.RobotAnimationState.BLINK
import com.example.dayowl.ui.robot.RobotAnimationState.CONNECTED
import com.example.dayowl.ui.robot.RobotAnimationState.DANCE
import com.example.dayowl.ui.robot.RobotAnimationState.GOODBYE
import com.example.dayowl.ui.robot.RobotAnimationState.HOSTING
import com.example.dayowl.ui.robot.RobotAnimationState.IDLE
import com.example.dayowl.ui.robot.RobotAnimationState.LOOK_AROUND
import com.example.dayowl.ui.robot.RobotAnimationState.SEARCHING
import com.example.dayowl.ui.robot.RobotAnimationState.THINKING
import com.example.dayowl.ui.robot.RobotAnimationState.WALK
import com.example.dayowl.ui.robot.RobotAnimationState.WAVE
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Job
import kotlinx.coroutines.delay
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlin.random.Random

/** A short sequence of timed states, then a state to rest in until the next event. */
data class RobotScript(val steps: List<Pair<RobotAnimationState, Long>>, val rest: RobotAnimationState)

private fun script(vararg steps: Pair<RobotAnimationState, Long>, rest: RobotAnimationState) = RobotScript(steps.toList(), rest)

fun scriptFor(event: RobotEvent): RobotScript = when (event) {
    RobotEvent.HOME -> script(WALK to 1400, WAVE to 1600, rest = IDLE)
    RobotEvent.HOST_SETUP -> script(LOOK_AROUND to 1600, rest = IDLE)
    RobotEvent.HOSTING_STARTED -> script(DANCE to 1200, rest = HOSTING)
    RobotEvent.HOSTING -> script(rest = HOSTING)
    RobotEvent.DISCOVERY -> script(LOOK_AROUND to 1500, rest = SEARCHING)
    RobotEvent.HOST_FOUND -> script(WAVE to 1200, rest = SEARCHING)
    RobotEvent.CONNECTED -> script(CONNECTED to 1600, DANCE to 1200, rest = CONNECTED)
    RobotEvent.RECONNECTING -> script(rest = LOOK_AROUND)
    // A quick startled glance, then puzzling it out.
    RobotEvent.DISCONNECTED, RobotEvent.NOTHING_FOUND -> script(LOOK_AROUND to 700, rest = THINKING)
    RobotEvent.SESSION_ENDED -> script(GOODBYE to 2000, rest = IDLE)
    RobotEvent.IDLE -> script(rest = IDLE)
}

/**
 * Maps app events to robot states. Pure coroutines, no Android: the renderer (3D or 2D) only
 * observes [state]. While resting in IDLE it blinks now and then and occasionally looks around.
 */
class RobotAnimationController(
    private val scope: CoroutineScope,
    private val timeScale: Float = 1f,
    private val ambient: Boolean = true,
    private val random: Random = Random.Default,
    /** Test hook: every state entered, in order, including ones a StateFlow would conflate. */
    private val onEnter: (RobotAnimationState) -> Unit = {}
) {
    private val _state = MutableStateFlow(IDLE)
    val state: StateFlow<RobotAnimationState> = _state.asStateFlow()
    private var job: Job? = null
    private var rest = IDLE

    /** The first state is set synchronously so the very first frame already shows it. */
    fun onEvent(event: RobotEvent) = play(scriptFor(event))

    /** A tap: wave once, then go back to whatever the screen had it resting in. */
    fun wave() = play(RobotScript(listOf(WAVE to 1500L), rest))

    private fun play(s: RobotScript) {
        rest = s.rest
        job?.cancel()
        _state.value = s.steps.firstOrNull()?.first ?: s.rest // run() reports it via onEnter
        job = scope.launch { run(s) }
    }

    internal suspend fun run(script: RobotScript) {
        script.steps.forEach { (state, ms) ->
            enter(state)
            pause(ms)
        }
        enter(script.rest)
        if (script.rest == IDLE && ambient) idleLife()
    }

    private suspend fun idleLife() {
        var n = 0
        while (true) {
            pause(random.nextLong(4000, 7000))
            val (gesture, ms) = if (++n % 3 == 0) LOOK_AROUND to 1800L else BLINK to 250L
            enter(gesture)
            pause(ms)
            enter(IDLE)
        }
    }

    private fun enter(state: RobotAnimationState) {
        _state.value = state
        onEnter(state)
    }

    private suspend fun pause(ms: Long) = delay((ms * timeScale).toLong())
}

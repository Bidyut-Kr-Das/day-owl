package com.example.dayowl.ui.robot

/** What the robot is doing. One state at a time; [RobotAnimationController] decides which. */
enum class RobotAnimationState {
    WELCOME, IDLE, BLINK, LOOK_AROUND, WALK, WAVE, HOSTING, SEARCHING, CONNECTED, DANCE, THINKING, GOODBYE;

    /** One-shot gestures play once; everything else loops until the state changes. */
    val loops: Boolean get() = this !in setOf(WELCOME, BLINK, WAVE, GOODBYE)
}

/** Scene dressing that belongs to a screen, independent of the animation state. */
enum class RobotProp { NONE, TRANSMITTER, SPEAKER, BINOCULARS, HEADPHONES }

/** App moments the robot reacts to. Screens report these; they never pick states directly. */
enum class RobotEvent {
    HOME, HOST_SETUP, HOSTING_STARTED, HOSTING, DISCOVERY, HOST_FOUND,
    CONNECTED, RECONNECTING, DISCONNECTED, NOTHING_FOUND, SESSION_ENDED, IDLE
}

/** How a 3D model can show a state: its own clip, whole-body procedural motion, or not at all. */
enum class RobotMotion { CLIP, PROCEDURAL, NONE }

/**
 * GLB asset contract (models/day_owl_robot.glb).
 *
 * Clips: for each state, the first of these glTF animation names present in the file is played
 * (case-insensitive). Accessories: meshes whose glTF node name starts with "Accessory_<Prop>"
 * (e.g. "Accessory_Headphones") are shown only while that prop is active.
 */
val CLIP_CANDIDATES: Map<RobotAnimationState, List<String>> = mapOf(
    RobotAnimationState.WELCOME to listOf("Welcome", "Wave"),
    RobotAnimationState.IDLE to listOf("Idle"),
    RobotAnimationState.BLINK to listOf("Blink"),
    RobotAnimationState.LOOK_AROUND to listOf("LookAround", "Look_Around", "Look"),
    RobotAnimationState.WALK to listOf("Walk"),
    RobotAnimationState.WAVE to listOf("Wave"),
    RobotAnimationState.HOSTING to listOf("Hosting", "Sit"),
    RobotAnimationState.SEARCHING to listOf("Searching", "Search"),
    RobotAnimationState.CONNECTED to listOf("Connected", "Nod"),
    RobotAnimationState.DANCE to listOf("Dance", "Celebrate"),
    RobotAnimationState.THINKING to listOf("Thinking", "Think"),
    RobotAnimationState.GOODBYE to listOf("Goodbye", "Wave")
)

fun resolveClip(state: RobotAnimationState, available: List<String>): String? =
    CLIP_CANDIDATES[state].orEmpty().firstNotNullOfOrNull { want -> available.firstOrNull { it.equals(want, ignoreCase = true) } }

/**
 * States a model WITHOUT the clip can still show by moving the whole body (bob, turn, tilt, nod).
 * Waving, blinking and the like need limbs or eyes, so without a clip they are NONE: the model
 * stays idle rather than pretending.
 */
val PROCEDURAL_3D = setOf(
    RobotAnimationState.IDLE, RobotAnimationState.LOOK_AROUND, RobotAnimationState.WALK,
    RobotAnimationState.HOSTING, RobotAnimationState.SEARCHING, RobotAnimationState.CONNECTED,
    RobotAnimationState.DANCE, RobotAnimationState.THINKING
)

fun motionFor3D(state: RobotAnimationState, available: List<String>): RobotMotion = when {
    resolveClip(state, available) != null -> RobotMotion.CLIP
    state in PROCEDURAL_3D -> RobotMotion.PROCEDURAL
    else -> RobotMotion.NONE
}

fun accessoryPrefix(prop: RobotProp): String =
    "Accessory_" + prop.name.lowercase().replaceFirstChar { it.uppercase() }

package com.example.dayowl

import com.example.dayowl.ui.robot.RobotAnimationController
import com.example.dayowl.ui.robot.RobotAnimationState
import com.example.dayowl.ui.robot.RobotAnimationState.CONNECTED
import com.example.dayowl.ui.robot.RobotAnimationState.DANCE
import com.example.dayowl.ui.robot.RobotAnimationState.IDLE
import com.example.dayowl.ui.robot.RobotAnimationState.LOOK_AROUND
import com.example.dayowl.ui.robot.RobotAnimationState.THINKING
import com.example.dayowl.ui.robot.RobotAnimationState.WALK
import com.example.dayowl.ui.robot.RobotAnimationState.WAVE
import com.example.dayowl.ui.robot.RobotEvent
import com.example.dayowl.ui.robot.RobotMotion
import com.example.dayowl.ui.robot.RobotProp
import com.example.dayowl.ui.robot.accessoryPrefix
import com.example.dayowl.ui.robot.motionFor3D
import com.example.dayowl.ui.robot.resolveClip
import com.example.dayowl.ui.robot.scriptFor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class RobotAnimationTest {

    @Test
    fun homeWalksInWavesThenRests() = runBlocking {
        val seen = mutableListOf<RobotAnimationState>()
        val c = RobotAnimationController(this, timeScale = 0f, ambient = false, onEnter = { seen += it })
        c.onEvent(RobotEvent.HOME)
        assertEquals(WALK, c.state.value) // set before any coroutine runs
        while (c.state.value != IDLE) yield()
        assertEquals(listOf(WALK, WAVE, IDLE), seen)
    }

    @Test
    fun scriptsRestWhereTheScreenNeedsThem() {
        assertEquals(CONNECTED, scriptFor(RobotEvent.CONNECTED).rest)
        assertEquals(listOf(CONNECTED, DANCE), scriptFor(RobotEvent.CONNECTED).steps.map { it.first })
        assertEquals(THINKING, scriptFor(RobotEvent.DISCONNECTED).rest)
        assertEquals(LOOK_AROUND, scriptFor(RobotEvent.DISCONNECTED).steps.single().first)
    }

    @Test
    fun clipsResolveCaseInsensitivelyWithFallbacks() {
        val clips = listOf("idle", "WAVE", "Walk")
        assertEquals("idle", resolveClip(IDLE, clips))
        assertEquals("WAVE", resolveClip(RobotAnimationState.GOODBYE, clips)) // falls back to Wave
        assertNull(resolveClip(RobotAnimationState.DANCE, clips))
    }

    @Test
    fun missingClipsAreNeverFaked() {
        // No limbs or eyes to move without a clip: reported as NONE, not procedural.
        assertEquals(RobotMotion.NONE, motionFor3D(WAVE, emptyList()))
        assertEquals(RobotMotion.NONE, motionFor3D(RobotAnimationState.BLINK, emptyList()))
        // Whole-body motion is possible without a clip.
        assertEquals(RobotMotion.PROCEDURAL, motionFor3D(LOOK_AROUND, emptyList()))
        assertEquals(RobotMotion.CLIP, motionFor3D(WAVE, listOf("Wave")))
    }

    @Test
    fun accessoryNodeNames() {
        assertEquals("Accessory_Headphones", accessoryPrefix(RobotProp.HEADPHONES))
    }
}

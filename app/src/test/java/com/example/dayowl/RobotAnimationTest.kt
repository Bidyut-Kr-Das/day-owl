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
import com.example.dayowl.ui.robot.scriptFor
import kotlinx.coroutines.runBlocking
import kotlinx.coroutines.yield
import org.junit.Assert.assertEquals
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
    fun tapWaveReturnsToTheScreensRestState() = runBlocking {
        val c = RobotAnimationController(this, timeScale = 0f, ambient = false)
        c.onEvent(RobotEvent.DISCONNECTED)
        while (c.state.value != THINKING) yield()
        c.wave()
        assertEquals(WAVE, c.state.value)
        while (c.state.value != THINKING) yield()
    }

    @Test
    fun scriptsRestWhereTheScreenNeedsThem() {
        assertEquals(CONNECTED, scriptFor(RobotEvent.CONNECTED).rest)
        assertEquals(listOf(CONNECTED, DANCE), scriptFor(RobotEvent.CONNECTED).steps.map { it.first })
        assertEquals(THINKING, scriptFor(RobotEvent.DISCONNECTED).rest)
        assertEquals(LOOK_AROUND, scriptFor(RobotEvent.DISCONNECTED).steps.single().first)
    }
}

package com.example.dayowl

import com.example.dayowl.audio.StreamQuality
import com.example.dayowl.audio.StreamStats
import com.example.dayowl.audio.quality
import com.example.dayowl.network.Control
import com.example.dayowl.network.PacketType
import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class StreamQualityTest {

    @Test
    fun thresholds() {
        assertEquals(StreamQuality.STABLE, StreamStats(0, 100, 10).quality())
        assertEquals(StreamQuality.STABLE, StreamStats(1, 100, 10).quality())
        assertEquals(StreamQuality.FAIR, StreamStats(2, 100, 10).quality())
        assertEquals(StreamQuality.FAIR, StreamStats(5, 100, 10).quality())
        assertEquals(StreamQuality.POOR, StreamStats(6, 100, 10).quality())
    }

    @Test
    fun silenceWinsAndTooLittleDataIsUnknown() {
        assertEquals(StreamQuality.NO_AUDIO, StreamStats(0, 100, 2000).quality())
        assertNull(StreamStats(0, 0, 10).quality())
    }

    @Test
    fun listenerCountRoundTripsAndIsOptional() {
        assertEquals(3, Control.decode(Control.encode(PacketType.JOIN_ACCEPT, listeners = 3))?.listeners)
        // An older host sends no count; it must decode as unknown, not zero.
        assertNull(Control.decode(Control.encode(PacketType.HOST_INFO, "Kim's Session"))?.listeners)
    }
}

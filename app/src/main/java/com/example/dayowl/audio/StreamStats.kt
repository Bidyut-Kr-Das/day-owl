package com.example.dayowl.audio

/** One second of play-out, as counted by the jitter buffer. Pure JVM so it is unit-testable. */
data class StreamStats(
    /** Frames Opus had to conceal because neither the packet nor its successor's copy arrived. */
    val concealed: Long,
    /** Frames played in that second; ~100 at 10 ms frames. */
    val frames: Long,
    /** Time since the last audio packet arrived. */
    val silentMs: Long
)

enum class StreamQuality { STABLE, FAIR, POOR, NO_AUDIO }

/**
 * The listener-facing label. Thresholds: up to 1% concealed is inaudible, up to 5% is the
 * occasional soft dropout, beyond that it is audibly broken. Null while there is too little
 * play-out to judge (the first second, or still priming).
 */
fun StreamStats.quality(): StreamQuality? = when {
    silentMs >= 2000 -> StreamQuality.NO_AUDIO
    frames < 10 -> null
    concealed * 100 <= frames -> StreamQuality.STABLE
    concealed * 100 <= frames * 5 -> StreamQuality.FAIR
    else -> StreamQuality.POOR
}

package com.pruebas.posetracker.pose

import kotlin.math.roundToInt

data class FrameStats(val fps: Int, val inferenceMs: Int)

/** Averages speed over short windows, so the numbers on screen stay readable. */
class FrameMeter(private val windowMs: Long = 1_000) {
    private var windowStart = -1L
    private var frames = 0
    private var totalInferenceMs = 0L

    /** Counts a frame finished at [nowMs]. Returns the averages each time a window ends. */
    fun onFrame(nowMs: Long, inferenceMs: Long): FrameStats? {
        if (windowStart < 0) {
            windowStart = nowMs
            return null
        }
        frames++
        totalInferenceMs += inferenceMs
        val elapsed = nowMs - windowStart
        if (elapsed < windowMs) return null

        val stats = FrameStats(
            fps = (frames * 1_000f / elapsed).roundToInt(),
            inferenceMs = (totalInferenceMs.toFloat() / frames).roundToInt(),
        )
        windowStart = nowMs
        frames = 0
        totalInferenceMs = 0
        return stats
    }

    fun reset() {
        windowStart = -1
        frames = 0
        totalInferenceMs = 0
    }
}

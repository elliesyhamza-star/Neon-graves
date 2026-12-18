package com.example.gl

/**
 * Deterministic 30 FPS frame pacer compatible with 60 Hz, 90 Hz, and 120 Hz displays.
 * Using a 28 ms threshold guarantees:
 * - 60 Hz (16.67 ms vsyncs): skips odd frames, triggers every 33.33 ms (30 FPS)
 * - 90 Hz (11.11 ms vsyncs): skips 2 frames, triggers every 33.33 ms (30 FPS)
 * - 120 Hz (8.33 ms vsyncs): skips 3 frames, triggers every 33.33 ms (30 FPS)
 */
class FramePacer(
    val targetFps: Int = DEFAULT_TARGET_FPS
) {
    private val minIntervalNs: Long = if (targetFps == 30) {
        28_000_000L
    } else {
        ((1_000_000_000L / targetFps.coerceAtLeast(1)) * 0.84).toLong()
    }

    private var lastRenderRequestNs: Long = 0L

    fun shouldRenderFrame(vsyncTimeNs: Long): Boolean {
        if (lastRenderRequestNs == 0L || vsyncTimeNs - lastRenderRequestNs >= minIntervalNs) {
            lastRenderRequestNs = vsyncTimeNs
            return true
        }
        return false
    }

    fun reset() {
        lastRenderRequestNs = 0L
    }

    companion object {
        const val DEFAULT_TARGET_FPS = 30
        const val TARGET_FRAME_DT_SEC = 1f / 30f
    }
}

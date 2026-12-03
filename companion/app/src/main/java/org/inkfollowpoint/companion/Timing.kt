package org.inkfollowpoint.companion

/**
 * How much earlier or later the reader marks the text than Storyteller's player says. The reader knows nothing
 * of it: the app sends a position moved by this much, so the messages stay what they are (docs/protocol.md).
 */
object Timing {
    const val STEP_MS = 100
    const val MAX_MS = 2000

    /** Slider positions: 0 is the earliest mark, STEPS the latest, the middle changes nothing. */
    const val STEPS = 2 * MAX_MS / STEP_MS

    /** The position to send. laterMs above 0: the mark comes later than the player says; below 0: earlier. */
    fun shifted(positionMs: Long, laterMs: Int): Long = (positionMs - clamp(laterMs)).coerceAtLeast(0)

    fun clamp(laterMs: Int): Int = laterMs.coerceIn(-MAX_MS, MAX_MS)

    fun fromSlider(progress: Int): Int = (progress.coerceIn(0, STEPS) - STEPS / 2) * STEP_MS

    fun toSlider(laterMs: Int): Int = Math.floorDiv(clamp(laterMs) + MAX_MS + STEP_MS / 2, STEP_MS)
}

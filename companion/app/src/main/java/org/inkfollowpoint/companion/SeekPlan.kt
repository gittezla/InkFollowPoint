package org.inkfollowpoint.companion

/**
 * Where a jump of some seconds lands. An audiobook is a list of audio files, so a jump back near the start of
 * one file ends in the file before it, and a jump forward near the end in the next one.
 */
object SeekPlan {

    /** itemOffset: -1 the file before, 0 the current file, 1 the next file. */
    data class Target(val itemOffset: Int, val positionMs: Long)

    /**
     * durationMs and previousDurationMs are 0 or negative when unknown; previousDurationMs also when there is no
     * file before this one.
     */
    fun plan(
        positionMs: Long,
        deltaMs: Long,
        durationMs: Long,
        previousDurationMs: Long,
        hasNext: Boolean,
    ): Target {
        val target = positionMs + deltaMs
        return when {
            target < 0 && previousDurationMs > 0 -> Target(-1, (previousDurationMs + target).coerceAtLeast(0))
            target < 0 -> Target(0, 0)
            durationMs > 0 && target >= durationMs && hasNext -> Target(1, target - durationMs)
            // The last file: stop just before its end instead of jumping past it.
            durationMs > 0 && target >= durationMs -> Target(0, (durationMs - 1).coerceAtLeast(0))
            else -> Target(0, target)
        }
    }
}

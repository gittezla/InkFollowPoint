package org.inkfollowpoint.companion

/**
 * Pauses the audiobook after some minutes, or when the audio file that is playing ends. An audiobook is a list of
 * audio files; in most books one file is one chapter, but the player does not say so, hence "audio file".
 * No Android in here: FollowService asks it once a second and on every player event.
 */
class SleepTimer {
    private var deadlineMs = 0L
    private var fileAtStart: String? = null

    val active: Boolean get() = deadlineMs != 0L || fileAtStart != null
    val atFileEnd: Boolean get() = fileAtStart != null

    fun clear() {
        deadlineMs = 0L
        fileAtStart = null
    }

    /** nowMs: any clock that only runs forward, the same one for due() and remainingMs(). */
    fun stopAfter(nowMs: Long, minutes: Int) {
        clear()
        if (minutes > 0) deadlineMs = (nowMs + minutes * 60_000L).coerceAtLeast(1)
    }

    /** Without a loaded audio file there is no end to wait for: false, and the timer stays off. */
    fun stopAtFileEnd(mediaId: String?): Boolean {
        clear()
        fileAtStart = mediaId
        return mediaId != null
    }

    /**
     * The listener jumped (a seek, perhaps into another audio file): the end to wait for is the end of the file
     * they are in now. Without this, 15 seconds back across a file's start would count as "the file ended".
     */
    fun listenerJumped(mediaId: String?) {
        if (fileAtStart != null && mediaId != null) fileAtStart = mediaId
    }

    /** Milliseconds until the pause, or -1 when the timer does not go by time. */
    fun remainingMs(nowMs: Long): Long = if (deadlineMs == 0L) -1 else (deadlineMs - nowMs).coerceAtLeast(0)

    /** True exactly once: now is the moment to pause. The timer is off afterwards. */
    fun due(nowMs: Long, mediaId: String?): Boolean {
        val start = fileAtStart
        val hit = when {
            deadlineMs != 0L -> nowMs >= deadlineMs
            start != null -> mediaId != null && mediaId != start
            else -> false
        }
        if (hit) clear()
        return hit
    }

    companion object {
        /** Whole minutes left, rounded up: "1 min" until the moment it happens. */
        fun minutesLeft(remainingMs: Long): Int = ((remainingMs + 59_999) / 60_000).toInt()
    }
}

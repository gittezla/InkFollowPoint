package org.inkfollowpoint.companion

import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class SleepTimerTest {

    private val minute = 60_000L

    @Test
    fun offUntilSet() {
        val timer = SleepTimer()
        assertFalse(timer.active)
        assertFalse(timer.due(10 * minute, "a.mp3"))
        assertEquals(-1L, timer.remainingMs(0))
    }

    @Test
    fun pausesOnceWhenTheTimeIsUp() {
        val timer = SleepTimer()
        timer.stopAfter(1_000, 15)
        assertTrue(timer.active)
        assertFalse(timer.atFileEnd)
        assertEquals(15 * minute, timer.remainingMs(1_000))
        assertFalse(timer.due(1_000 + 15 * minute - 1, "a.mp3"))
        assertTrue(timer.due(1_000 + 15 * minute, "a.mp3"))
        assertFalse(timer.active)
        assertFalse(timer.due(1_000 + 16 * minute, "a.mp3"))
    }

    @Test
    fun aNewAudioFileDoesNotEndATimerThatGoesByTime() {
        val timer = SleepTimer()
        timer.stopAfter(0, 30)
        assertFalse(timer.due(10 * minute, "b.mp3"))
        assertEquals(20 * minute, timer.remainingMs(10 * minute))
    }

    @Test
    fun remainingTimeStopsAtZero() {
        val timer = SleepTimer()
        timer.stopAfter(0, 15)
        assertEquals(0L, timer.remainingMs(20 * minute))
    }

    @Test
    fun zeroMinutesSwitchesItOff() {
        val timer = SleepTimer()
        timer.stopAfter(0, 15)
        timer.stopAfter(5_000, 0)
        assertFalse(timer.active)
        assertFalse(timer.due(60 * minute, "a.mp3"))
    }

    @Test
    fun pausesWhenTheNextAudioFileBegins() {
        val timer = SleepTimer()
        assertTrue(timer.stopAtFileEnd("a.mp3"))
        assertTrue(timer.atFileEnd)
        assertEquals(-1L, timer.remainingMs(0))
        assertFalse(timer.due(90 * minute, "a.mp3"))
        // Between two files the player may report none for a moment.
        assertFalse(timer.due(90 * minute, null))
        assertTrue(timer.due(90 * minute, "b.mp3"))
        assertFalse(timer.active)
    }

    @Test
    fun withoutAnAudioFileThereIsNoEndToWaitFor() {
        val timer = SleepTimer()
        assertFalse(timer.stopAtFileEnd(null))
        assertFalse(timer.active)
    }

    @Test
    fun aJumpIntoAnotherFileIsNotItsEnd() {
        val timer = SleepTimer()
        timer.stopAtFileEnd("b.mp3")
        // 15 seconds back across the start of b: the listener is in a now and wants its end.
        timer.listenerJumped("a.mp3")
        assertFalse(timer.due(0, "a.mp3"))
        assertTrue(timer.due(0, "b.mp3"))
    }

    @Test
    fun aJumpChangesNothingForATimerThatGoesByTime() {
        val timer = SleepTimer()
        timer.stopAfter(0, 15)
        timer.listenerJumped("b.mp3")
        assertFalse(timer.atFileEnd)
        assertTrue(timer.due(15 * minute, "b.mp3"))
    }

    @Test
    fun theLastChoiceCounts() {
        val timer = SleepTimer()
        timer.stopAfter(0, 15)
        timer.stopAtFileEnd("a.mp3")
        assertFalse(timer.due(60 * minute, "a.mp3"))
        timer.stopAfter(0, 30)
        assertFalse(timer.atFileEnd)
        assertFalse(timer.due(0, "b.mp3"))
    }

    @Test
    fun minutesLeftAreRoundedUp() {
        assertEquals(15, SleepTimer.minutesLeft(15 * minute))
        assertEquals(15, SleepTimer.minutesLeft(14 * minute + 1))
        assertEquals(1, SleepTimer.minutesLeft(1))
        assertEquals(0, SleepTimer.minutesLeft(0))
    }
}

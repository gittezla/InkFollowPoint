package org.inkfollowpoint.companion

import org.junit.Assert.assertEquals
import org.junit.Test

class SeekPlanTest {

    private val minute = 60_000L

    @Test
    fun staysInTheFile() {
        assertEquals(SeekPlan.Target(0, 45_000), SeekPlan.plan(30_000, 15_000, 10 * minute, 5 * minute, true))
        assertEquals(SeekPlan.Target(0, 15_000), SeekPlan.plan(30_000, -15_000, 10 * minute, 5 * minute, true))
    }

    @Test
    fun backNearTheStartEndsInTheFileBefore() {
        assertEquals(SeekPlan.Target(-1, 5 * minute - 10_000), SeekPlan.plan(5_000, -15_000, 10 * minute, 5 * minute, true))
    }

    @Test
    fun backInTheFirstFileStopsAtItsStart() {
        assertEquals(SeekPlan.Target(0, 0), SeekPlan.plan(5_000, -15_000, 10 * minute, 0, true))
    }

    @Test
    fun backIntoAVeryShortFileStopsAtItsStart() {
        assertEquals(SeekPlan.Target(-1, 0), SeekPlan.plan(2_000, -15_000, 10 * minute, 4_000, true))
    }

    @Test
    fun forwardNearTheEndContinuesInTheNextFile() {
        assertEquals(SeekPlan.Target(1, 10_000), SeekPlan.plan(10 * minute - 5_000, 15_000, 10 * minute, 5 * minute, true))
    }

    @Test
    fun forwardInTheLastFileStopsBeforeItsEnd() {
        assertEquals(SeekPlan.Target(0, 10 * minute - 1), SeekPlan.plan(10 * minute - 5_000, 15_000, 10 * minute, 5 * minute, false))
    }

    @Test
    fun unknownDurationIsNotClamped() {
        assertEquals(SeekPlan.Target(0, 45_000), SeekPlan.plan(30_000, 15_000, Long.MIN_VALUE + 1, 0, false))
    }
}

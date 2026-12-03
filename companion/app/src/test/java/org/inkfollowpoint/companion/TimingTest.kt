package org.inkfollowpoint.companion

import org.junit.Assert.assertEquals
import org.junit.Test

class TimingTest {

    @Test
    fun theMiddleOfTheSliderChangesNothing() {
        assertEquals(0, Timing.fromSlider(Timing.STEPS / 2))
        assertEquals(123_456L, Timing.shifted(123_456, 0))
    }

    @Test
    fun laterSendsAnEarlierPositionAndEarlierALaterOne() {
        // The reader marks what belongs to the position it is told: told less, it marks later.
        assertEquals(59_500L, Timing.shifted(60_000, 500))
        assertEquals(60_500L, Timing.shifted(60_000, -500))
    }

    @Test
    fun thePositionNeverGoesBelowTheStartOfTheFile() {
        assertEquals(0L, Timing.shifted(300, 500))
        assertEquals(0L, Timing.shifted(0, Timing.MAX_MS))
    }

    @Test
    fun theSliderCoversTwoSecondsEachWay() {
        assertEquals(-Timing.MAX_MS, Timing.fromSlider(0))
        assertEquals(Timing.MAX_MS, Timing.fromSlider(Timing.STEPS))
        assertEquals(-Timing.STEP_MS, Timing.fromSlider(Timing.STEPS / 2 - 1))
        assertEquals(Timing.STEP_MS, Timing.fromSlider(Timing.STEPS / 2 + 1))
    }

    @Test
    fun sliderAndValueAgreeInBothDirections() {
        for (progress in 0..Timing.STEPS) {
            assertEquals(progress, Timing.toSlider(Timing.fromSlider(progress)))
        }
    }

    @Test
    fun valuesFromOutsideAreBroughtIntoRange() {
        assertEquals(0, Timing.fromSlider(-5) + Timing.MAX_MS)
        assertEquals(Timing.MAX_MS, Timing.fromSlider(1000))
        assertEquals(Timing.MAX_MS, Timing.clamp(50_000))
        assertEquals(-Timing.MAX_MS, Timing.clamp(-50_000))
        assertEquals(Timing.STEPS, Timing.toSlider(50_000))
        assertEquals(0, Timing.toSlider(-50_000))
        // A stored value that is no whole step lands on the nearest one.
        assertEquals(Timing.STEPS / 2 + 1, Timing.toSlider(120))
        assertEquals(Timing.STEPS / 2 - 1, Timing.toSlider(-120))
        // And is clamped before it shifts a position.
        assertEquals(60_000L - Timing.MAX_MS, Timing.shifted(60_000, 50_000))
    }
}

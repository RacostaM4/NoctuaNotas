package com.noctuasilens.notas.data.security

import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class AntiPeepingEvaluatorTest {

    @Test
    fun `single face stays false`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(0, 100L))
        assertFalse(evaluator.onFaceCount(1, 200L))
        assertFalse(evaluator.onFaceCount(1, 300L))
        assertFalse(evaluator.isPeeping)
    }

    @Test
    fun `single transient frame of 2 faces stays false`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertFalse(evaluator.onFaceCount(1, 200L))
        assertFalse(evaluator.onFaceCount(2, 300L))
        assertFalse(evaluator.onFaceCount(0, 400L))
        assertFalse(evaluator.isPeeping)
    }

    @Test
    fun `two consecutive frames of at least 2 faces triggers true`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertTrue(evaluator.onFaceCount(3, 200L))
        assertTrue(evaluator.isPeeping)
    }

    @Test
    fun `drops back to false only after clearDelayMs of at most 1 face`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertTrue(evaluator.onFaceCount(2, 200L))

        assertTrue(evaluator.onFaceCount(1, 1_000L))
        assertTrue(evaluator.onFaceCount(1, 2_499L))
        assertFalse(evaluator.onFaceCount(1, 2_500L))
        assertFalse(evaluator.isPeeping)
    }

    @Test
    fun `returning to 2 faces before clearDelayMs keeps true and restarts clear timer`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertTrue(evaluator.onFaceCount(2, 200L))

        assertTrue(evaluator.onFaceCount(1, 1_000L))
        assertTrue(evaluator.onFaceCount(2, 2_000L))
        assertTrue(evaluator.onFaceCount(1, 2_200L))
        assertTrue(evaluator.onFaceCount(1, 3_699L))
        assertFalse(evaluator.onFaceCount(1, 3_700L))
    }

    @Test
    fun `negative clock skew during clear window does not clear prematurely`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertTrue(evaluator.onFaceCount(2, 200L))

        assertTrue(evaluator.onFaceCount(1, 5_000L))
        assertTrue(evaluator.onFaceCount(1, 3_000L))
        assertTrue(evaluator.onFaceCount(1, 4_499L))
        assertFalse(evaluator.onFaceCount(1, 4_500L))
    }

    @Test
    fun `reset clears peeping state and counters`() {
        val evaluator = AntiPeepingEvaluator(triggerConsecutiveFrames = 2, clearDelayMs = 1_500L)

        assertFalse(evaluator.onFaceCount(2, 100L))
        assertTrue(evaluator.onFaceCount(2, 200L))
        assertTrue(evaluator.isPeeping)

        evaluator.reset()

        assertFalse(evaluator.isPeeping)
        assertFalse(evaluator.onFaceCount(2, 300L))
        assertTrue(evaluator.onFaceCount(2, 400L))
    }
}

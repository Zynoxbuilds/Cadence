package com.example

import com.example.domain.SensoryAudioMath
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs

class SensoryAudioMathTest {

    @Test
    fun fadeEnvelopeConvergesMonotonicallyBothWays() {
        val fadeInStep = SensoryAudioMath.computeFadeStep(900L, 22_050)
        var env = 0f
        var prev = env
        val stepsIn = (22_050 * 0.9f).toInt() + 10
        repeat(stepsIn) {
            env = SensoryAudioMath.advanceEnvelope(env, 1f, fadeInStep)
            assertTrue("Fade-in should be monotonic", env >= prev)
            prev = env
        }
        assertEquals(1f, env, 0.0001f)

        val fadeOutStep = SensoryAudioMath.computeFadeStep(650L, 22_050)
        val stepsOut = (22_050 * 0.65f).toInt() + 10
        prev = env
        repeat(stepsOut) {
            env = SensoryAudioMath.advanceEnvelope(env, 0f, fadeOutStep)
            assertTrue("Fade-out should be monotonic", env <= prev)
            prev = env
        }
        assertEquals(0f, env, 0.0001f)
    }

    @Test
    fun singingBowlHasSoftOnsetHeadroomAndCleanTail() {
        val pcm = SensoryAudioMath.synthesizeSingingBowlPcm(
            sampleRate = 22_050,
            durationSeconds = 3.4f,
            gain = 0.72f
        )
        assertTrue(pcm.size > 60_000)

        // First sample must start at zero (no click on onset)
        assertEquals(0, pcm.first().toInt())

        // Last sample should settle smoothly to silence
        assertTrue("Expected quiet tail, got ${pcm.last()}", abs(pcm.last().toInt()) < 50)

        // Verify audible resonant peak stays well inside 16-bit headroom (zero clipping)
        val peak = pcm.maxOf { abs(it.toInt()) }
        assertTrue("Expected audible bowl peak > 5000, got $peak", peak > 5_000)
        assertTrue("Expected safe headroom < 32000, got $peak", peak < 32_000)
    }
}

package com.example

import com.example.domain.RitualSoundCue
import com.example.domain.RitualSoundPack
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test
import kotlin.math.abs
import kotlin.math.sqrt

class RitualSoundPackTest {

    @Test
    fun allThirteenCuesSynthesizeValidNonEmptyWaveforms() {
        assertEquals(13, RitualSoundCue.entries.size)
        for (cue in RitualSoundCue.entries) {
            val pcm = RitualSoundPack.synthesize(cue)
            assertTrue("Expected non-empty PCM for $cue", pcm.size > 400)

            var sumSquares = 0.0
            var maxAmp = 0
            for (sample in pcm) {
                val v = sample.toInt()
                assertTrue("Sample out of bounds for $cue: $v", v in Short.MIN_VALUE..Short.MAX_VALUE)
                sumSquares += (v.toDouble() * v.toDouble())
                val a = abs(v)
                if (a > maxAmp) maxAmp = a
            }
            val rms = sqrt(sumSquares / pcm.size)
            assertTrue("Expected audible RMS energy for $cue, got $rms", rms > 100.0)
            assertTrue("Expected peak below hard clipping ceiling for $cue, got $maxAmp", maxAmp < 32_700)
        }
    }

    @Test
    fun waveformsStartAndEndNearZeroToPreventClicks() {
        for (cue in RitualSoundCue.entries) {
            val pcm = RitualSoundPack.synthesize(cue)
            val startAmp = abs(pcm.first().toInt())
            val endAmp = abs(pcm.last().toInt())
            assertTrue("Expected smooth start for $cue, got $startAmp", startAmp < 600)
            assertTrue("Expected smooth tail for $cue, got $endAmp", endAmp < 600)
        }
    }

    @Test
    fun whisperSoftDefaultGainIsCalibratedQuietly() {
        assertEquals(40, RitualSoundPack.DEFAULT_UI_VOLUME_PERCENT)
        val tickGain = RitualSoundPack.effectiveGain(40, RitualSoundCue.DIAL_TICK)
        val startGain = RitualSoundPack.effectiveGain(40, RitualSoundCue.FOCUS_START)
        val maxGain = RitualSoundPack.effectiveGain(100, RitualSoundCue.QUALIFYING_COMPLETE)

        assertTrue("Expected dial tick to stay whisper-soft, got $tickGain", tickGain in 0.01f..0.12f)
        assertTrue("Expected start cue softer than max bowl, got $startGain", startGain < maxGain)
        assertTrue("Expected zero gain at 0%", RitualSoundPack.effectiveGain(0, RitualSoundCue.FOCUS_START) == 0f)
        assertTrue("Expected clamped ceiling <= 0.85", maxGain <= 0.85f)
    }

    @Test
    fun dialTickEnforcesThrottleCooldown() {
        val cue = RitualSoundCue.DIAL_TICK
        assertEquals(65L, cue.cooldownMs)
        assertTrue(cue.shouldAllow(lastPlayedMs = 0L, nowMs = 100L))
        assertFalse(cue.shouldAllow(lastPlayedMs = 1_000L, nowMs = 1_040L))
        assertFalse(cue.shouldAllow(lastPlayedMs = 1_000L, nowMs = 1_064L))
        assertTrue(cue.shouldAllow(lastPlayedMs = 1_000L, nowMs = 1_065L))
    }

    @Test
    fun warmupCueIsMuchShorterThanQualifyingSingingBowl() {
        val warmup = RitualSoundPack.synthesize(RitualSoundCue.WARMUP_COMPLETE)
        val qualifying = RitualSoundPack.synthesize(RitualSoundCue.QUALIFYING_COMPLETE)
        assertTrue(
            "Warm-up pluck (${warmup.size}) should be much shorter than singing bowl (${qualifying.size})",
            warmup.size * 3 < qualifying.size
        )
    }
}

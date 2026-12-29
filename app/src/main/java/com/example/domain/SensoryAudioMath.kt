package com.example.domain

import kotlin.math.PI
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Pure Kotlin DSP math for smooth ambient fade envelopes and Cadence's offline
 * warm singing bowl completion chime. Zero Android dependencies for JVM testing.
 */
object SensoryAudioMath {
    const val DEFAULT_FADE_IN_MS: Long = 900L
    const val DEFAULT_FADE_OUT_MS: Long = 650L
    const val CHIME_DURATION_SECONDS: Float = 3.4f
    const val CHIME_SAMPLE_RATE: Int = 22_050

    /** Linear per-sample step size to traverse 0.0 -> 1.0 in [durationMs]. */
    fun computeFadeStep(durationMs: Long, sampleRate: Int): Float {
        val safeRate = sampleRate.coerceAtLeast(1)
        val safeMs = durationMs.coerceAtLeast(1L)
        val samples = (safeRate * (safeMs / 1000.0)).coerceAtLeast(1.0)
        return (1.0 / samples).toFloat()
    }

    /** Moves [current] monotonically toward [target] by at most [step], clamped to [0f, 1f]. */
    fun advanceEnvelope(current: Float, target: Float, step: Float): Float {
        val safeStep = step.coerceAtLeast(0f)
        val next = when {
            current < target -> (current + safeStep).coerceAtMost(target)
            current > target -> (current - safeStep).coerceAtLeast(target)
            else -> target
        }
        return next.coerceIn(0f, 1f)
    }

    /**
     * Synthesizes a warm Tibetan-inspired singing bowl chime with a soft 40ms strike onset,
     * resonant 220 Hz core, subtle detuned harmonic shimmer, and frequency-dependent natural decay.
     */
    fun synthesizeSingingBowlPcm(
        sampleRate: Int = CHIME_SAMPLE_RATE,
        durationSeconds: Float = CHIME_DURATION_SECONDS,
        gain: Float = 0.72f
    ): ShortArray {
        val safeRate = sampleRate.coerceAtLeast(8_000)
        val totalFrames = (safeRate * durationSeconds.coerceIn(0.5f, 6.0f)).toInt()
        val safeGain = gain.coerceIn(0.05f, 1.0f)
        val pcm = ShortArray(totalFrames)

        val attackSeconds = 0.040
        val fadeOutTailStart = (durationSeconds - 0.30f).coerceAtLeast(0.2f).toDouble()

        for (i in 0 until totalFrames) {
            val t = i.toDouble() / safeRate.toDouble()
            val attack = if (t < attackSeconds) {
                // Smooth half-cosine onset prevents any audible strike click
                0.5 * (1.0 - kotlin.math.cos(PI * (t / attackSeconds)))
            } else {
                1.0
            }
            val tailFade = if (t > fadeOutTailStart) {
                val frac = ((t - fadeOutTailStart) / (durationSeconds - fadeOutTailStart)).coerceIn(0.0, 1.0)
                1.0 - frac
            } else {
                1.0
            }

            // Fundamental A3 (220 Hz) + warm shimmering fifth & detuned octave partials
            val core = sin(2.0 * PI * 220.0 * t) * exp(-t * 0.95) * 0.56
            val shimmerA = sin(2.0 * PI * 440.7 * t) * exp(-t * 1.45) * 0.24
            val shimmerB = sin(2.0 * PI * 439.3 * t) * exp(-t * 1.55) * 0.12
            val airyTop = sin(2.0 * PI * 659.5 * t) * exp(-t * 2.35) * 0.13

            val raw = (core + shimmerA + shimmerB + airyTop) * attack * tailFade
            val warm = tanh(raw * 1.2) * safeGain
            pcm[i] = (warm * Short.MAX_VALUE * 0.90).toInt()
                .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
                .toShort()
        }
        return pcm
    }
}

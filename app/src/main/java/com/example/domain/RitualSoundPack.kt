package com.example.domain

import kotlin.math.PI
import kotlin.math.cos
import kotlin.math.exp
import kotlin.math.sin
import kotlin.math.tanh

/**
 * Complete catalog of Cadence's whisper-soft procedural ritual and UI sound cues.
 * Anchored harmonically around A3 / D4 / A4 so every cue blends naturally with
 * the existing 220 Hz singing bowl completion chime.
 */
enum class RitualSoundCue(
    val gainMultiplier: Float,
    val cooldownMs: Long
) {
    // 1. Focus Session Rituals
    FOCUS_START(gainMultiplier = 0.72f, cooldownMs = 150L),
    FOCUS_PAUSE(gainMultiplier = 0.56f, cooldownMs = 120L),
    FOCUS_RESUME(gainMultiplier = 0.60f, cooldownMs = 120L),
    BREAK_START(gainMultiplier = 0.68f, cooldownMs = 200L),
    WARMUP_COMPLETE(gainMultiplier = 0.62f, cooldownMs = 250L),
    QUALIFYING_COMPLETE(gainMultiplier = 0.90f, cooldownMs = 500L),

    // 2. Botanical & Milestone Moments
    MILESTONE_BLOOM(gainMultiplier = 0.78f, cooldownMs = 600L),
    STAMP_SEAL(gainMultiplier = 0.70f, cooldownMs = 180L),
    TASK_COMPLETE(gainMultiplier = 0.52f, cooldownMs = 100L),

    // 3. Calm Shield & UI Micro-Touches
    SHIELD_INTERCEPT(gainMultiplier = 0.66f, cooldownMs = 1500L),
    URGE_RESISTED(gainMultiplier = 0.68f, cooldownMs = 300L),
    DIAL_TICK(gainMultiplier = 0.30f, cooldownMs = 65L),
    GLASS_PING(gainMultiplier = 0.44f, cooldownMs = 120L);

    fun shouldAllow(lastPlayedMs: Long, nowMs: Long): Boolean {
        if (lastPlayedMs <= 0L) return true
        return (nowMs - lastPlayedMs) >= cooldownMs
    }
}

/**
 * Pure Kotlin DSP synthesizer for Cadence's ritual and tactile UI sound pack.
 * Every waveform uses half-cosine attack ramps, gentle exponential decay,
 * zero-crossing tail fades, and soft-clip headroom so cues never click or clip.
 */
object RitualSoundPack {
    const val SAMPLE_RATE: Int = SensoryAudioMath.CHIME_SAMPLE_RATE
    const val DEFAULT_UI_VOLUME_PERCENT: Int = 40
    const val MIN_UI_VOLUME_PERCENT: Int = 10
    const val MAX_UI_VOLUME_PERCENT: Int = 100

    fun effectiveGain(volumePercent: Int, cue: RitualSoundCue): Float {
        val norm = (volumePercent.coerceIn(0, 100) / 100f)
        // Perceptual curve keeps 40% genuinely whisper-soft and calm
        val curved = norm * norm * 0.55f + norm * 0.45f
        return (curved * cue.gainMultiplier * 0.78f).coerceIn(0f, 0.85f)
    }

    fun synthesize(
        cue: RitualSoundCue,
        sampleRate: Int = SAMPLE_RATE
    ): ShortArray {
        val rate = sampleRate.coerceAtLeast(8_000)
        return when (cue) {
            RitualSoundCue.FOCUS_START -> synthesizeMarimbaSequence(
                rate = rate,
                durationSec = 0.44f,
                notes = listOf(
                    NoteSpec(freq = 293.66, startSec = 0.00, decay = 7.5, amp = 0.65), // D4
                    NoteSpec(freq = 440.00, startSec = 0.11, decay = 6.2, amp = 0.72)  // A4
                )
            )
            RitualSoundCue.FOCUS_PAUSE -> synthesizeToneGlide(
                rate = rate,
                durationSec = 0.26f,
                startFreq = 329.63, // E4
                endFreq = 277.18,   // C#4
                decay = 8.0,
                amp = 0.62
            )
            RitualSoundCue.FOCUS_RESUME -> synthesizeToneGlide(
                rate = rate,
                durationSec = 0.24f,
                startFreq = 277.18, // C#4
                endFreq = 329.63,   // E4
                decay = 8.2,
                amp = 0.64
            )
            RitualSoundCue.BREAK_START -> synthesizeAiryBellSequence(
                rate = rate,
                durationSec = 0.72f,
                notes = listOf(
                    NoteSpec(freq = 440.00, startSec = 0.00, decay = 4.5, amp = 0.52), // A4
                    NoteSpec(freq = 739.99, startSec = 0.14, decay = 3.8, amp = 0.48)  // F#5
                )
            )
            RitualSoundCue.WARMUP_COMPLETE -> synthesizeMarimbaSequence(
                rate = rate,
                durationSec = 0.48f,
                notes = listOf(
                    NoteSpec(freq = 293.66, startSec = 0.00, decay = 5.4, amp = 0.62)  // D4 single muted pluck
                )
            )
            RitualSoundCue.QUALIFYING_COMPLETE -> SensoryAudioMath.synthesizeSingingBowlPcm(
                sampleRate = rate,
                durationSeconds = SensoryAudioMath.CHIME_DURATION_SECONDS,
                gain = 0.85f
            )
            RitualSoundCue.MILESTONE_BLOOM -> synthesizeHarpChord(
                rate = rate,
                durationSec = 1.45f,
                notes = listOf(
                    NoteSpec(freq = 293.66, startSec = 0.00, decay = 2.6, amp = 0.44), // D4
                    NoteSpec(freq = 440.00, startSec = 0.10, decay = 2.4, amp = 0.40), // A4
                    NoteSpec(freq = 739.99, startSec = 0.21, decay = 2.1, amp = 0.36)  // F#5
                )
            )
            RitualSoundCue.STAMP_SEAL -> synthesizeStampThump(rate = rate, durationSec = 0.17f)
            RitualSoundCue.TASK_COMPLETE -> synthesizeCeramicTaskPop(rate = rate, durationSec = 0.20f)
            RitualSoundCue.SHIELD_INTERCEPT -> synthesizeGroundingTone(rate = rate, durationSec = 0.40f)
            RitualSoundCue.URGE_RESISTED -> synthesizeHarpChord(
                rate = rate,
                durationSec = 0.56f,
                notes = listOf(
                    NoteSpec(freq = 293.66, startSec = 0.00, decay = 5.2, amp = 0.38), // D4
                    NoteSpec(freq = 369.99, startSec = 0.03, decay = 5.0, amp = 0.34), // F#4
                    NoteSpec(freq = 440.00, startSec = 0.06, decay = 4.6, amp = 0.32)  // A4
                )
            )
            RitualSoundCue.DIAL_TICK -> synthesizeWoodTick(rate = rate, durationSec = 0.030f)
            RitualSoundCue.GLASS_PING -> synthesizeGlassPing(rate = rate, durationSec = 0.26f)
        }
    }

    private data class NoteSpec(
        val freq: Double,
        val startSec: Double,
        val decay: Double,
        val amp: Double
    )

    private fun synthesizeMarimbaSequence(
        rate: Int,
        durationSec: Float,
        notes: List<NoteSpec>
    ): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            var sum = 0.0
            for (n in notes) {
                val lt = t - n.startSec
                if (lt < 0.0) continue
                val attack = halfCosineAttack(lt, 0.008)
                val body = sin(2.0 * PI * n.freq * lt) * exp(-lt * n.decay)
                // Soft wooden marimba 4th harmonic transient
                val wood = sin(2.0 * PI * n.freq * 4.0 * lt) * exp(-lt * 42.0) * 0.20
                sum += (body + wood) * attack * n.amp
            }
            out[i] = finalizeSample(sum, t, durationSec.toDouble(), tailSec = 0.03)
        }
        return out
    }

    private fun synthesizeAiryBellSequence(
        rate: Int,
        durationSec: Float,
        notes: List<NoteSpec>
    ): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            var sum = 0.0
            for (n in notes) {
                val lt = t - n.startSec
                if (lt < 0.0) continue
                val attack = halfCosineAttack(lt, 0.015)
                val core = sin(2.0 * PI * n.freq * lt) * exp(-lt * n.decay)
                val shimmer = sin(2.0 * PI * (n.freq * 2.004) * lt) * exp(-lt * (n.decay * 1.45)) * 0.24
                sum += (core + shimmer) * attack * n.amp
            }
            out[i] = finalizeSample(sum, t, durationSec.toDouble(), tailSec = 0.05)
        }
        return out
    }

    private fun synthesizeHarpChord(
        rate: Int,
        durationSec: Float,
        notes: List<NoteSpec>
    ): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            var sum = 0.0
            for (n in notes) {
                val lt = t - n.startSec
                if (lt < 0.0) continue
                val attack = halfCosineAttack(lt, 0.012)
                val fund = sin(2.0 * PI * n.freq * lt) * exp(-lt * n.decay)
                val oct = sin(2.0 * PI * (n.freq * 2.0) * lt) * exp(-lt * (n.decay * 1.8)) * 0.22
                val airy = sin(2.0 * PI * (n.freq * 3.005) * lt) * exp(-lt * (n.decay * 2.5)) * 0.08
                sum += (fund + oct + airy) * attack * n.amp
            }
            out[i] = finalizeSample(sum, t, durationSec.toDouble(), tailSec = 0.08)
        }
        return out
    }

    private fun synthesizeToneGlide(
        rate: Int,
        durationSec: Float,
        startFreq: Double,
        endFreq: Double,
        decay: Double,
        amp: Double
    ): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        var phase = 0.0
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            val frac = (t / durationSec).coerceIn(0.0, 1.0)
            // Smooth cosine interpolation between start and end frequency
            val smooth = 0.5 * (1.0 - cos(PI * frac))
            val freq = startFreq + (endFreq - startFreq) * smooth
            phase += 2.0 * PI * freq / rate
            val attack = halfCosineAttack(t, 0.016)
            val env = exp(-t * decay) * attack
            val raw = (sin(phase) + 0.18 * sin(phase * 2.0)) * env * amp
            out[i] = finalizeSample(raw, t, durationSec.toDouble(), tailSec = 0.03)
        }
        return out
    }

    private fun synthesizeStampThump(rate: Int, durationSec: Float): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        var phase = 0.0
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            val freq = 148.0 * exp(-t * 14.0) + 64.0
            phase += 2.0 * PI * freq / rate
            val attack = halfCosineAttack(t, 0.004)
            val body = sin(phase) * exp(-t * 22.0) * 0.78
            val thud = sin(2.0 * PI * 92.0 * t) * exp(-t * 36.0) * 0.25
            out[i] = finalizeSample((body + thud) * attack, t, durationSec.toDouble(), tailSec = 0.025)
        }
        return out
    }

    private fun synthesizeCeramicTaskPop(rate: Int, durationSec: Float): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            // Whisper-quiet ceramic click
            val tick = sin(2.0 * PI * 1480.0 * t) * exp(-t * 110.0) * halfCosineAttack(t, 0.002) * 0.34
            // Tiny ascending warm pop
            val pt = t - 0.042
            val pop = if (pt >= 0.0) {
                val pFreq = 440.0 + pt * 1900.0
                sin(2.0 * PI * pFreq * pt) * exp(-pt * 28.0) * halfCosineAttack(pt, 0.004) * 0.44
            } else {
                0.0
            }
            out[i] = finalizeSample(tick + pop, t, durationSec.toDouble(), tailSec = 0.025)
        }
        return out
    }

    private fun synthesizeGroundingTone(rate: Int, durationSec: Float): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            val attack = halfCosineAttack(t, 0.022)
            val lowA = sin(2.0 * PI * 110.0 * t) * exp(-t * 4.5) * 0.56  // A2
            val fifthE = sin(2.0 * PI * 164.81 * t) * exp(-t * 5.2) * 0.28 // E3
            out[i] = finalizeSample((lowA + fifthE) * attack, t, durationSec.toDouble(), tailSec = 0.06)
        }
        return out
    }

    private fun synthesizeWoodTick(rate: Int, durationSec: Float): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            val attack = halfCosineAttack(t, 0.0015)
            val raw = (sin(2.0 * PI * 860.0 * t) * 0.62 + sin(2.0 * PI * 1320.0 * t) * 0.22) *
                exp(-t * 145.0) * attack
            out[i] = finalizeSample(raw, t, durationSec.toDouble(), tailSec = 0.006)
        }
        return out
    }

    private fun synthesizeGlassPing(rate: Int, durationSec: Float): ShortArray {
        val totalFrames = (rate * durationSec).toInt().coerceAtLeast(1)
        val out = ShortArray(totalFrames)
        for (i in 0 until totalFrames) {
            val t = i.toDouble() / rate
            val attack = halfCosineAttack(t, 0.004)
            val raw = (sin(2.0 * PI * 1174.66 * t) * exp(-t * 11.5) * 0.52 + // D6 warm glass
                sin(2.0 * PI * 2349.32 * t) * exp(-t * 18.0) * 0.16) * attack
            out[i] = finalizeSample(raw, t, durationSec.toDouble(), tailSec = 0.03)
        }
        return out
    }

    private fun halfCosineAttack(t: Double, attackSec: Double): Double =
        if (t < attackSec) 0.5 * (1.0 - cos(PI * (t / attackSec))) else 1.0

    private fun finalizeSample(
        raw: Double,
        t: Double,
        durationSec: Double,
        tailSec: Double
    ): Short {
        val tailStart = (durationSec - tailSec).coerceAtLeast(0.0)
        val tailFade = if (t > tailStart && tailSec > 0.0) {
            val frac = ((t - tailStart) / tailSec).coerceIn(0.0, 1.0)
            0.5 * (1.0 + cos(PI * frac))
        } else {
            1.0
        }
        val warm = tanh(raw * 1.15) * tailFade
        return (warm * Short.MAX_VALUE * 0.88).toInt()
            .coerceIn(Short.MIN_VALUE.toInt(), Short.MAX_VALUE.toInt())
            .toShort()
    }
}

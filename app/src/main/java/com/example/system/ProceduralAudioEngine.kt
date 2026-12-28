package com.example.system

import android.content.Context
import android.media.AudioAttributes
import android.media.AudioFormat
import android.media.AudioManager
import android.media.AudioTrack
import android.media.MediaPlayer
import android.net.Uri
import android.os.SystemClock
import android.util.Log
import com.example.data.AmbientPreset
import com.example.domain.AmbientMixEngine
import com.example.domain.AmbientMixState
import com.example.domain.RitualSoundCue
import com.example.domain.RitualSoundPack
import com.example.domain.SensoryAudioMath
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.delay
import kotlinx.coroutines.isActive
import kotlinx.coroutines.launch
import java.util.concurrent.ConcurrentHashMap
import java.util.concurrent.atomic.AtomicInteger
import kotlin.math.PI
import kotlin.math.sin
import kotlin.math.tanh
import kotlin.random.Random

private const val AUDIO_TAG = "ProceduralAudioEngine"
private const val SAMPLE_RATE = 22050
private const val BUFFER_FRAMES = 4096
private const val HEARING_CEILING = 0.62f

/**
 * Copyright-free offline polyphonic focus ambience engine.
 * Blends up to 7 synthesized layers inside a single AudioTrack loop with soft-clip
 * headroom, smooth fade-in / fade-out envelopes, custom audio ramping, and a warm
 * procedurally synthesized singing bowl completion chime.
 */
class ProceduralAudioEngine(private val context: Context) {

    private val scope = CoroutineScope(SupervisorJob() + Dispatchers.IO)
    private var synthJob: Job? = null
    private var audioTrack: AudioTrack? = null
    private var mediaPlayer: MediaPlayer? = null
    private var customFadeJob: Job? = null
    private var chimeJob: Job? = null

    private val audioManager: AudioManager? =
        runCatching { context.getSystemService(AudioManager::class.java) }.getOrNull()
    private val cuePcmCache = ConcurrentHashMap<RitualSoundCue, ShortArray>()
    private val lastCuePlayedMs = ConcurrentHashMap<RitualSoundCue, Long>()
    private val streamGen = AtomicInteger(0)

    @Volatile private var masterGain: Float = 0.55f * HEARING_CEILING
    @Volatile private var envelopeTarget: Float = 0f
    @Volatile private var targetWeights: FloatArray = FloatArray(AmbientPreset.entries.size)
    @Volatile private var activeCustomUri: String = ""
    @Volatile private var customLayerGain: Float = 0f
    @Volatile private var customEnvelope: Float = 0f
    @Volatile private var desiredPlaying: Boolean = false

    fun start(preset: AmbientPreset, volumePercent: Int, customUri: String = "") {
        startMix(AmbientMixEngine.fromSinglePreset(preset), volumePercent, customUri)
    }

    fun startMix(mix: AmbientMixState, masterVolumePercent: Int, customUri: String = "") {
        masterGain = (masterVolumePercent.coerceIn(5, 100) / 100f) * HEARING_CEILING
        updateTargetWeights(mix)

        val wantsSynth = mix.activeSynthLayers.isNotEmpty()
        val wantsCustom = mix.customActive && customUri.isNotBlank()

        if (!wantsSynth && !wantsCustom) {
            stop()
            return
        }

        desiredPlaying = true
        envelopeTarget = 1f

        if (wantsSynth) {
            if (synthJob?.isActive != true) {
                startPolyphonicSynth()
            } else {
                runCatching { audioTrack?.setVolume(masterGain) }
            }
        } else {
            stopSynthImmediate()
        }

        if (wantsCustom) {
            if (mediaPlayer == null || activeCustomUri != customUri || mediaPlayer?.isPlaying != true) {
                stopCustomImmediate()
                activeCustomUri = customUri
                startCustomAudio(customUri)
            } else {
                rampCustomEnvelope(target = 1f, durationMs = SensoryAudioMath.DEFAULT_FADE_IN_MS)
            }
        } else {
            fadeOutCustomAndStop()
        }
    }

    /** Updates per-layer blend live while playing without restarting the audio stream. */
    fun updateMixLive(mix: AmbientMixState, masterVolumePercent: Int, customUri: String = "") {
        masterGain = (masterVolumePercent.coerceIn(5, 100) / 100f) * HEARING_CEILING
        updateTargetWeights(mix)
        if (desiredPlaying) {
            val wantsSynth = mix.activeSynthLayers.isNotEmpty()
            val wantsCustom = mix.customActive && customUri.isNotBlank()
            envelopeTarget = if (wantsSynth || wantsCustom) 1f else 0f
            if (wantsSynth && synthJob?.isActive != true) {
                startPolyphonicSynth()
            } else if (!wantsSynth) {
                fadeOutSynthOnly()
            } else {
                runCatching { audioTrack?.setVolume(masterGain) }
            }

            if (wantsCustom) {
                if (mediaPlayer == null || activeCustomUri != customUri) {
                    stopCustomImmediate()
                    activeCustomUri = customUri
                    startCustomAudio(customUri)
                } else {
                    applyCustomVolume()
                }
            } else {
                fadeOutCustomAndStop()
            }
        }
    }

    fun setVolume(volumePercent: Int) {
        masterGain = (volumePercent.coerceIn(5, 100) / 100f) * HEARING_CEILING
        runCatching { audioTrack?.setVolume(masterGain) }
        applyCustomVolume()
    }

    fun isPlaying(): Boolean = desiredPlaying && (synthJob?.isActive == true || mediaPlayer?.isPlaying == true)

    /** Smoothly fades out active ambient layers over ~650ms before releasing audio resources. */
    fun stop() {
        desiredPlaying = false
        envelopeTarget = 0f
        fadeOutCustomAndStop()
        // synthJob detects envelopeTarget == 0f, ramps smoothly down to silence, and releases cleanly.
    }

    /** Returns true when device ringer mode is normal (not silent or vibrate). */
    private fun isRingerNormal(): Boolean {
        val manager = audioManager ?: return true
        return runCatching { manager.ringerMode == AudioManager.RINGER_MODE_NORMAL }.getOrDefault(true)
    }

    /**
     * Plays a whisper-soft synthesized ritual or UI micro-cue without interrupting ambient layers.
     * Cues are cached as normalized PCM arrays and scaled via AudioTrack.setVolume so rapid ticks
     * stay lightweight and click-free.
     */
    fun playCue(
        cue: RitualSoundCue,
        volumePercent: Int = RitualSoundPack.DEFAULT_UI_VOLUME_PERCENT,
        respectRingerMode: Boolean = true
    ) {
        if (respectRingerMode && !isRingerNormal()) return
        val nowMs = SystemClock.elapsedRealtime()
        val lastMs = lastCuePlayedMs[cue] ?: 0L
        if (!cue.shouldAllow(lastMs, nowMs)) return
        lastCuePlayedMs[cue] = nowMs

        val gain = RitualSoundPack.effectiveGain(volumePercent, cue)
        if (gain <= 0.001f) return

        scope.launch {
            val pcm = cuePcmCache.getOrPut(cue) {
                RitualSoundPack.synthesize(cue, sampleRate = SAMPLE_RATE)
            }
            val durationMs = ((pcm.size.toLong() * 1000L) / SAMPLE_RATE.toLong()).coerceAtLeast(30L)
            val usage = if (cue == RitualSoundCue.QUALIFYING_COMPLETE || cue == RitualSoundCue.WARMUP_COMPLETE) {
                AudioAttributes.USAGE_NOTIFICATION
            } else {
                AudioAttributes.USAGE_ASSISTANCE_SONIFICATION
            }
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(usage)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(pcm.size * 2)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                track.write(pcm, 0, pcm.size)
                runCatching { track.setVolume(gain) }
                track.play()
                delay(durationMs + 80L)
            } catch (_: Throwable) {
                // Safe cancellation on rapid cues or teardown
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    /** Plays Cadence's offline warm singing bowl completion chime without interrupting ambience. */
    fun playCompletionChime(volumePercent: Int = 72, respectRingerMode: Boolean = false) {
        if (respectRingerMode && !isRingerNormal()) return
        chimeJob?.cancel()
        val gain = ((volumePercent.coerceIn(20, 100) / 100f) * 0.78f).coerceIn(0.15f, 0.78f)
        chimeJob = scope.launch {
            val pcm = SensoryAudioMath.synthesizeSingingBowlPcm(
                sampleRate = SAMPLE_RATE,
                durationSeconds = SensoryAudioMath.CHIME_DURATION_SECONDS,
                gain = gain
            )
            val bufferBytes = pcm.size * 2
            val track = runCatching {
                AudioTrack.Builder()
                    .setAudioAttributes(
                        AudioAttributes.Builder()
                            .setUsage(AudioAttributes.USAGE_NOTIFICATION)
                            .setContentType(AudioAttributes.CONTENT_TYPE_SONIFICATION)
                            .build()
                    )
                    .setAudioFormat(
                        AudioFormat.Builder()
                            .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                            .setSampleRate(SAMPLE_RATE)
                            .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                            .build()
                    )
                    .setBufferSizeInBytes(bufferBytes)
                    .setTransferMode(AudioTrack.MODE_STATIC)
                    .build()
            }.getOrNull() ?: return@launch

            try {
                track.write(pcm, 0, pcm.size)
                track.play()
                delay((SensoryAudioMath.CHIME_DURATION_SECONDS * 1000L).toLong() + 120L)
            } catch (_: Throwable) {
                // Safe cancellation on rapid previews or teardown
            } finally {
                runCatching {
                    track.stop()
                    track.release()
                }
            }
        }
    }

    private fun fadeOutSynthOnly() {
        if (synthJob?.isActive == true) {
            envelopeTarget = 0f
        }
    }

    private fun stopSynthImmediate() {
        streamGen.incrementAndGet()
        synthJob?.cancel()
        synthJob = null
        runCatching {
            audioTrack?.pause()
            audioTrack?.flush()
            audioTrack?.release()
        }
        audioTrack = null
    }

    private fun fadeOutCustomAndStop() {
        if (mediaPlayer == null) {
            customEnvelope = 0f
            return
        }
        rampCustomEnvelope(target = 0f, durationMs = SensoryAudioMath.DEFAULT_FADE_OUT_MS, stopAtZero = true)
    }

    private fun stopCustomImmediate() {
        customFadeJob?.cancel()
        customFadeJob = null
        customEnvelope = 0f
        runCatching {
            mediaPlayer?.stop()
            mediaPlayer?.release()
        }
        mediaPlayer = null
        activeCustomUri = ""
    }

    private fun rampCustomEnvelope(target: Float, durationMs: Long, stopAtZero: Boolean = false) {
        customFadeJob?.cancel()
        val start = customEnvelope
        val steps = (durationMs / 25L).coerceAtLeast(1L).toInt()
        customFadeJob = scope.launch {
            for (s in 1..steps) {
                val frac = s.toFloat() / steps.toFloat()
                customEnvelope = start + (target - start) * frac
                applyCustomVolume()
                delay(25L)
            }
            customEnvelope = target
            applyCustomVolume()
            if (stopAtZero && target == 0f) {
                runCatching {
                    mediaPlayer?.stop()
                    mediaPlayer?.release()
                }
                mediaPlayer = null
                activeCustomUri = ""
            }
        }
    }

    private fun updateTargetWeights(mix: AmbientMixState) {
        val next = FloatArray(AmbientPreset.entries.size)
        val synthNorms = mutableListOf<Float>()
        AmbientMixEngine.synthLayers.forEach { preset ->
            val v = (mix.volumeFor(preset) / 100f).coerceIn(0f, 1f)
            next[preset.ordinal] = v
            if (v > 0f) synthNorms.add(v)
        }
        val scale = AmbientMixEngine.headroomScale(synthNorms)
        for (i in next.indices) {
            next[i] *= scale
        }
        targetWeights = next
        customLayerGain = (mix.volumeFor(AmbientPreset.CUSTOM) / 100f).coerceIn(0f, 1f)
    }

    private fun applyCustomVolume() {
        val gain = (masterGain * customLayerGain * customEnvelope).coerceIn(0f, HEARING_CEILING)
        runCatching { mediaPlayer?.setVolume(gain, gain) }
    }

    private fun startCustomAudio(uriString: String) {
        if (uriString.isBlank()) return
        runCatching {
            customEnvelope = 0f
            val mp = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(context, Uri.parse(uriString))
                isLooping = true
                setVolume(0f, 0f)
                prepare()
                start()
            }
            mediaPlayer = mp
            rampCustomEnvelope(target = 1f, durationMs = SensoryAudioMath.DEFAULT_FADE_IN_MS)
        }.onFailure {
            Log.e(AUDIO_TAG, "Custom audio playback failed", it)
            stopCustomImmediate()
        }
    }

    private fun startPolyphonicSynth() {
        val myGen = streamGen.incrementAndGet()
        val minBuf = AudioTrack.getMinBufferSize(
            SAMPLE_RATE,
            AudioFormat.CHANNEL_OUT_MONO,
            AudioFormat.ENCODING_PCM_16BIT
        ).coerceAtLeast(BUFFER_FRAMES * 2)

        val track = runCatching {
            AudioTrack.Builder()
                .setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                .setAudioFormat(
                    AudioFormat.Builder()
                        .setEncoding(AudioFormat.ENCODING_PCM_16BIT)
                        .setSampleRate(SAMPLE_RATE)
                        .setChannelMask(AudioFormat.CHANNEL_OUT_MONO)
                        .build()
                )
                .setBufferSizeInBytes(minBuf)
                .setTransferMode(AudioTrack.MODE_STREAM)
                .build()
        }.getOrNull() ?: return

        audioTrack = track
        track.setVolume(masterGain)
        runCatching { track.play() }.onFailure {
            track.release()
            audioTrack = null
            return
        }

        val iWhite = AmbientPreset.WHITE_NOISE.ordinal
        val iBrown = AmbientPreset.BROWN_NOISE.ordinal
        val iPink = AmbientPreset.PINK_NOISE.ordinal
        val iRain = AmbientPreset.RAIN.ordinal
        val iSpace = AmbientPreset.DEEP_SPACE.ordinal
        val iLofi = AmbientPreset.LOFI_CHORD.ordinal
        val iPad = AmbientPreset.SOFT_PAD.ordinal

        val fadeInStep = SensoryAudioMath.computeFadeStep(SensoryAudioMath.DEFAULT_FADE_IN_MS, SAMPLE_RATE)
        val fadeOutStep = SensoryAudioMath.computeFadeStep(SensoryAudioMath.DEFAULT_FADE_OUT_MS, SAMPLE_RATE)

        synthJob = scope.launch {
            val pcm = ShortArray(BUFFER_FRAMES)
            val rng = Random(System.currentTimeMillis())
            val smoothWeights = FloatArray(AmbientPreset.entries.size)
            var envelope = 0f

            // Filter & oscillator states (independent per channel so blends never interfere)
            var brown = 0.0
            var pinkB0 = 0.0; var pinkB1 = 0.0; var pinkB2 = 0.0
            var rainB0 = 0.0; var rainLp = 0.0; var subRoll = 0.0; var dropletAmp = 0.0
            var spLfo = 0.0; var spSlow = 0.0; var spP1 = 0.0; var spP2 = 0.0; var spP3 = 0.0; var spBrown = 0.0
            var lfLfo = 0.0; var lfSlow = 0.0; var lfP1 = 0.0; var lfP2 = 0.0; var lfP3 = 0.0; var lfP4 = 0.0
            var pdLfo = 0.0; var pdP1 = 0.0; var pdP2 = 0.0; var pdP3 = 0.0

            try {
                while (isActive && streamGen.get() == myGen) {
                    val targets = targetWeights
                    val envTarget = envelopeTarget
                    val step = if (envTarget > envelope) fadeInStep else fadeOutStep

                    for (i in pcm.indices) {
                        envelope = SensoryAudioMath.advanceEnvelope(envelope, envTarget, step)

                        // Smooth per-sample ramp eliminates zipper noise during live slider drags
                        for (k in smoothWeights.indices) {
                            smoothWeights[k] += (targets[k] - smoothWeights[k]) * 0.0025f
                        }

                        val white = rng.nextDouble(-1.0, 1.0)
                        var mix = 0.0

                        val wWhite = smoothWeights[iWhite]
                        if (wWhite > 0.001f) {
                            mix += (white * 0.36) * wWhite
                        }

                        val wBrown = smoothWeights[iBrown]
                        if (wBrown > 0.001f) {
                            brown = (brown + 0.02 * white) / 1.02
                            mix += (brown * 3.0) * wBrown
                        }

                        val wPink = smoothWeights[iPink]
                        if (wPink > 0.001f) {
                            pinkB0 = 0.997 * pinkB0 + white * 0.029
                            pinkB1 = 0.985 * pinkB1 + white * 0.032
                            pinkB2 = 0.950 * pinkB2 + white * 0.048
                            mix += ((pinkB0 + pinkB1 + pinkB2 + white * 0.08) * 1.05) * wPink
                        }

                        val wRain = smoothWeights[iRain]
                        if (wRain > 0.001f) {
                            rainB0 = 0.992 * rainB0 + white * 0.04
                            rainLp = rainLp * 0.85 + (rainB0 + white * 0.25) * 0.15
                            subRoll = subRoll * 0.9985 + white * 0.0015
                            if (rng.nextInt(750) == 0) dropletAmp = rng.nextDouble(0.18, 0.44)
                            dropletAmp *= 0.994
                            val drop = if (dropletAmp > 0.01) white * dropletAmp else 0.0
                            mix += (rainLp * 1.25 + subRoll * 2.1 + drop * 0.34) * wRain
                        }

                        val wSpace = smoothWeights[iSpace]
                        if (wSpace > 0.001f) {
                            spLfo += (2.0 * PI * 0.04) / SAMPLE_RATE
                            spSlow += (2.0 * PI * 0.013) / SAMPLE_RATE
                            val swell = 0.65 + 0.35 * sin(spLfo)
                            spP1 += (2.0 * PI * 65.41) / SAMPLE_RATE
                            spP2 += (2.0 * PI * 98.00) / SAMPLE_RATE
                            spP3 += (2.0 * PI * 131.05) / SAMPLE_RATE
                            spBrown = (spBrown + 0.015 * white) / 1.015
                            val drone = (sin(spP1) * 0.40 + sin(spP2) * 0.22 + sin(spP3) * 0.12) * swell
                            mix += (drone * 0.56 + spBrown * 0.85 + sin(spSlow) * 0.03) * wSpace
                        }

                        val wLofi = smoothWeights[iLofi]
                        if (wLofi > 0.001f) {
                            lfLfo += (2.0 * PI * 0.09) / SAMPLE_RATE
                            lfSlow += (2.0 * PI * 0.025) / SAMPLE_RATE
                            val gate = 0.55 + 0.45 * sin(lfLfo)
                            val rootShift = if (sin(lfSlow) >= 0.0) 1.0 else 0.8909
                            lfP1 += (2.0 * PI * 174.61 * rootShift) / SAMPLE_RATE
                            lfP2 += (2.0 * PI * 220.00 * rootShift) / SAMPLE_RATE
                            lfP3 += (2.0 * PI * 261.63 * rootShift) / SAMPLE_RATE
                            lfP4 += (2.0 * PI * 329.63 * rootShift) / SAMPLE_RATE
                            val tone = (
                                sin(lfP1) * 0.30 +
                                    sin(lfP2) * 0.22 +
                                    sin(lfP3) * 0.18 +
                                    sin(lfP4) * 0.12
                                ) * gate
                            mix += (tone * 0.50 + white * 0.016) * wLofi
                        }

                        val wPad = smoothWeights[iPad]
                        if (wPad > 0.001f) {
                            pdLfo += (2.0 * PI * 0.07) / SAMPLE_RATE
                            val mod = 0.72 + 0.28 * sin(pdLfo)
                            pdP1 += (2.0 * PI * 130.81) / SAMPLE_RATE
                            pdP2 += (2.0 * PI * 196.00) / SAMPLE_RATE
                            pdP3 += (2.0 * PI * 246.94) / SAMPLE_RATE
                            val chord = (sin(pdP1) * 0.34 + sin(pdP2) * 0.24 + sin(pdP3) * 0.14) * mod
                            mix += (chord * 0.52 + white * 0.01) * wPad
                        }

                        // Squared envelope curve delivers natural perceptual fade-in / fade-out
                        val shapedEnv = envelope * envelope
                        val limited = tanh(mix * 1.1) * shapedEnv
                        pcm[i] = (limited * Short.MAX_VALUE * 0.92).toInt().toShort()
                    }
                    val written = runCatching { track.write(pcm, 0, pcm.size) }.getOrDefault(-1)
                    if (written < 0) break

                    if (envelopeTarget == 0f && envelope <= 0.0005f) {
                        break
                    }
                }
            } finally {
                if (streamGen.get() == myGen) {
                    runCatching {
                        track.pause()
                        track.flush()
                        track.release()
                    }
                    if (audioTrack === track) audioTrack = null
                    synthJob = null
                } else {
                    runCatching { track.release() }
                }
            }
        }
    }
}

package com.example.domain

import com.example.data.AmbientPreset
import kotlin.math.sqrt

enum class AmbientMixRecipe(
    val label: String,
    val subtitle: String,
    val weights: Map<AmbientPreset, Int>
) {
    RAINY_LIBRARY(
        label = "Rainy Library",
        subtitle = "Rain + soft brown wash",
        weights = mapOf(
            AmbientPreset.RAIN to 68,
            AmbientPreset.BROWN_NOISE to 34
        )
    ),
    MIDNIGHT_CODING(
        label = "Midnight Coding",
        subtitle = "Rhodes + cosmic drift",
        weights = mapOf(
            AmbientPreset.LOFI_CHORD to 56,
            AmbientPreset.DEEP_SPACE to 38,
            AmbientPreset.PINK_NOISE to 18
        )
    ),
    DEEP_READING(
        label = "Deep Reading",
        subtitle = "Brown rumble + warm pad",
        weights = mapOf(
            AmbientPreset.BROWN_NOISE to 60,
            AmbientPreset.SOFT_PAD to 35
        )
    ),
    QUIET_CONSERVATORY(
        label = "Conservatory",
        subtitle = "Soft rain + gentle pad",
        weights = mapOf(
            AmbientPreset.RAIN to 52,
            AmbientPreset.SOFT_PAD to 44,
            AmbientPreset.PINK_NOISE to 20
        )
    );

    companion object {
        fun matching(layerVolumes: Map<AmbientPreset, Int>): AmbientMixRecipe? {
            val active = layerVolumes.filterValues { it > 0 }
            if (active.isEmpty()) return null
            return entries.firstOrNull { recipe ->
                recipe.weights.size == active.size &&
                    recipe.weights.all { (preset, w) -> active[preset] == w }
            }
        }
    }
}

data class AmbientMixState(
    val layerVolumes: Map<AmbientPreset, Int> = emptyMap()
) {
    val activeLayers: Map<AmbientPreset, Int>
        get() = layerVolumes.filterValues { it > 0 }

    val activeSynthLayers: Map<AmbientPreset, Int>
        get() = activeLayers.filterKeys { it in AmbientMixEngine.synthLayers }

    val activeRecipe: AmbientMixRecipe?
        get() = AmbientMixRecipe.matching(activeSynthLayers)

    val customActive: Boolean
        get() = (layerVolumes[AmbientPreset.CUSTOM] ?: 0) > 0

    val isSilent: Boolean
        get() = activeLayers.isEmpty()

    val activeCount: Int
        get() = activeLayers.size

    val primaryPreset: AmbientPreset
        get() = activeLayers.maxByOrNull { it.value }?.key ?: AmbientPreset.SILENT

    val summaryLabel: String
        get() {
            val recipe = activeRecipe
            return when {
                isSilent -> "Silent"
                recipe != null && !customActive -> recipe.label
                activeCount == 1 -> activeLayers.keys.first().label
                else -> "$activeCount layers blended"
            }
        }

    val shortPillLabel: String
        get() {
            val recipe = activeRecipe
            return when {
                isSilent -> "Sound"
                recipe != null && !customActive -> recipe.label.substringBefore(" ")
                activeCount == 1 -> activeLayers.keys.first().label.substringBefore(" ")
                else -> "$activeCount layers"
            }
        }

    fun volumeFor(preset: AmbientPreset): Int = (layerVolumes[preset] ?: 0).coerceIn(0, 100)
}

/**
 * Pure Kotlin engine for multi-layer focus audio mixing, recipe presets,
 * backward-compatible DataStore serialization, and soft headroom gain scaling.
 */
object AmbientMixEngine {
    const val DEFAULT_TOGGLE_VOLUME = 45

    val synthLayers: List<AmbientPreset> = listOf(
        AmbientPreset.RAIN,
        AmbientPreset.BROWN_NOISE,
        AmbientPreset.PINK_NOISE,
        AmbientPreset.WHITE_NOISE,
        AmbientPreset.LOFI_CHORD,
        AmbientPreset.SOFT_PAD,
        AmbientPreset.DEEP_SPACE
    )

    val mixableLayers: List<AmbientPreset> = synthLayers + AmbientPreset.CUSTOM

    fun applyRecipe(recipe: AmbientMixRecipe, preserveCustomVolume: Int = 0): AmbientMixState {
        val next = mutableMapOf<AmbientPreset, Int>()
        recipe.weights.forEach { (preset, vol) ->
            next[preset] = vol.coerceIn(0, 100)
        }
        if (preserveCustomVolume > 0) {
            next[AmbientPreset.CUSTOM] = preserveCustomVolume.coerceIn(0, 100)
        }
        return AmbientMixState(next)
    }

    fun setLayerVolume(state: AmbientMixState, preset: AmbientPreset, volume: Int): AmbientMixState {
        if (preset == AmbientPreset.SILENT) return AmbientMixState()
        val clamped = volume.coerceIn(0, 100)
        val next = state.layerVolumes.toMutableMap()
        if (clamped == 0) {
            next.remove(preset)
        } else {
            next[preset] = clamped
        }
        return AmbientMixState(next)
    }

    fun toggleLayer(state: AmbientMixState, preset: AmbientPreset): AmbientMixState {
        val current = state.volumeFor(preset)
        return setLayerVolume(state, preset, if (current > 0) 0 else DEFAULT_TOGGLE_VOLUME)
    }

    fun fromSinglePreset(preset: AmbientPreset): AmbientMixState {
        return if (preset == AmbientPreset.SILENT) AmbientMixState()
        else AmbientMixState(mapOf(preset to 70))
    }

    /**
     * Gentle square-root headroom scaling so blending 2–4 layers feels rich and warm
     * without becoming abruptly louder than a single layer.
     */
    fun headroomScale(normalizedWeights: Collection<Float>): Float {
        val energy = normalizedWeights.sumOf { (it * it).toDouble() }.toFloat()
        if (energy <= 0.0001f) return 0f
        val sum = normalizedWeights.sum().coerceAtLeast(0.0001f)
        // Smooth blend between peak sum and RMS so single channels stay full and multi-layer stays balanced.
        return (sqrt(energy) / sum).coerceIn(0.35f, 1.0f)
    }

    fun serializeMix(state: AmbientMixState): String {
        return state.activeLayers.entries
            .sortedBy { it.key.ordinal }
            .joinToString(",") { (preset, vol) -> "${preset.name}:${vol.coerceIn(1, 100)}" }
    }

    fun deserializeMix(raw: String?, fallbackPreset: AmbientPreset = AmbientPreset.SILENT): AmbientMixState {
        if (raw == null) return fromSinglePreset(fallbackPreset)
        if (raw.isBlank()) return AmbientMixState()
        val parsed = mutableMapOf<AmbientPreset, Int>()
        raw.split(",").forEach { token ->
            val parts = token.split(":")
            if (parts.size == 2) {
                val preset = AmbientPreset.entries.firstOrNull { it.name == parts[0].trim() }
                val vol = parts[1].trim().toIntOrNull()
                if (preset != null && preset != AmbientPreset.SILENT && vol != null && vol > 0) {
                    parsed[preset] = vol.coerceIn(1, 100)
                }
            }
        }
        return AmbientMixState(parsed)
    }
}
